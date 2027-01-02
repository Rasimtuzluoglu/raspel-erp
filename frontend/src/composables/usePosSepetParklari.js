import { ref, computed } from 'vue'

/**
 * POS sepet parklari - birden fazla sepeti askiya alma (park) ve geri alma.
 *
 * Gercek kasa akisinda cok yaygin: musteri "kartini birakti, sonra devam"
 * der, kasiyer mevcut sepeti BIRAKIP yeni musteriye gecer, sonra doner.
 * Tek aktif sepet bunu engelliyordu (sepeti temizlemek zorunda kaliyordu).
 *
 * Bu composable SIRSIZ, SAF bir liste tutar: park edilen sepetlerin KOPYASI
 * saklanir (referans paylasilmaz), boylece parktan sonra aktif sepet
 * degistirilse bile parklanan icerik bozulmaz.
 *
 * Kalicilik (v1.49): `depo` verilirse (IndexedDB / bellek adaptoru) parklar
 * sayfa yenilenmesinde de korunur. Depo verilmezse eski bellek-ici davranis
 * aynen korunur (mevcut testler senkron calismaya devam eder).
 */

/** Guvenli derin kopya: sepet satirlari duz nesnelerdir (Date/fonksiyon yok). */
const kopyala = (v) => (v == null ? v : JSON.parse(JSON.stringify(v)))

export function usePosSepetParklari({ maks = 5, depo = null } = {}) {
  const parklar = ref([])
  /** Devam eden depo islemleri (testte ve kapanista beklenebilir). */
  const bekleyen = new Set()
  // Ilk yukleme tamamlanmadan kullanici park ederse/silerse gec gelen depo
  // yaniti yerel degisikligi ezmesin (acilis yarisi).
  let dokunuldu = false
  let temizlendi = false
  const silinenler = new Set()
  const izle = (soz) => {
    if (!soz || typeof soz.then !== 'function') return soz
    const p = soz.catch(() => {}).finally(() => bekleyen.delete(p))
    bekleyen.add(p)
    return p
  }

  const parklariNormalle = (liste) =>
    liste
      .filter((k) => k && k.id)
      .map((k) => ({ ...k, sepet: kopyala(k.sepet || []), musteri: kopyala(k.musteri || null) }))
      .sort((a, b) => String(a.tarih || '').localeCompare(String(b.tarih || '')))

  /**
   * Depodaki parklari yukler (sayfa acilisinda bir kez). Depo yoksa veya
   * okuma basarisizsa mevcut liste korunur.
   */
  const yukle = async () => {
    if (!depo) return parklar.value
    try {
      const liste = await depo.liste()
      if (Array.isArray(liste)) {
        const yuklenen = parklariNormalle(liste)
        if (!dokunuldu) {
          parklar.value = yuklenen
        } else if (!temizlendi) {
          const mevcutIdler = new Set(parklar.value.map((p) => p.id))
          const eklenecek = yuklenen.filter(
            (p) => !mevcutIdler.has(p.id) && !silinenler.has(p.id)
          )
          parklar.value = [...parklar.value, ...eklenecek]
            .sort((a, b) => String(a.tarih || '').localeCompare(String(b.tarih || '')))
            .slice(0, maks)
        }
      }
    } catch {
      /* depo okunamadi: bos liste ile devam */
    }
    return parklar.value
  }

  /**
   * Aktif sepeti park eder.
   * @param {{baslik?: string, sepet: Array, musteri?: object|null}} veri
   * @returns {object|null} Park kaydi veya limit dolduysa null
   */
  const parkEt = (veri = {}) => {
    if (parklar.value.length >= maks) return null
    dokunuldu = true
    const kayit = {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
      tarih: new Date().toISOString(),
      baslik: veri.baslik || '',
      sepet: kopyala(veri.sepet || []),
      musteri: kopyala(veri.musteri || null)
    }
    parklar.value.push(kayit)
    if (depo) izle(depo.koy({ ...kayit }))
    return kayit
  }

  /**
   * Parklanan sepeti geri alir ve listeden cikarir.
   * @returns {object|null}
   */
  const devamEt = (id) => {
    const idx = parklar.value.findIndex((p) => p.id === id)
    if (idx < 0) return null
    dokunuldu = true
    silinenler.add(id)
    const [kayit] = parklar.value.splice(idx, 1)
    if (depo) izle(depo.sil(id))
    return kayit
  }

  /**
   * Parktan cikarilan kaydi (orn. degistirme sirasinda parkEt basarisiz
   * olursa) ayni id ile listeye geri koyar. Slot yoksa veya kayit zaten
   * listedeyse dokunmaz.
   * @returns {boolean}
   */
  const geriKoy = (kayit) => {
    if (!kayit || !kayit.id) return false
    if (parklar.value.some((p) => p.id === kayit.id)) return false
    if (parklar.value.length >= maks) return false
    dokunuldu = true
    silinenler.delete(kayit.id)
    const kopya = {
      ...kayit,
      sepet: kopyala(kayit.sepet || []),
      musteri: kopyala(kayit.musteri || null)
    }
    parklar.value.push(kopya)
    parklar.value.sort((a, b) => String(a.tarih || '').localeCompare(String(b.tarih || '')))
    if (depo) izle(depo.koy({ ...kopya }))
    return true
  }

  /**
   * Aktif sepeti park edip hedef parktaki sepeti geri alir (veri kaybi yok).
   *
   * Akis: once hedef `devamEt` ile listeden cikarilir (limit dolu olsa bile
   * bir slot acilir), sonra aktif sepet `parkEt` ile kaydedilir. `parkEt`
   * basarisiz olursa hedef `geriKoy` ile listeye geri konur ve islem iptal
   * edilir; aktif sepet hicbir zaman degistirilmez.
   *
   * @param {{id: string, baslik?: string, sepet?: Array, musteri?: object|null}} veri
   * @returns {{durum: 'yok'|'geriAlindi'|'degistirildi'|'hata', kayit?: object, parkEdilen?: object}}
   */
  const parkDegistir = ({ id, baslik = '', sepet = [], musteri = null } = {}) => {
    const aktifDolu = Array.isArray(sepet) && sepet.length > 0
    if (!aktifDolu) {
      const kayit = devamEt(id)
      return kayit ? { durum: 'geriAlindi', kayit } : { durum: 'yok' }
    }
    const hedef = devamEt(id)
    if (!hedef) return { durum: 'yok' }
    const parkEdilen = parkEt({ baslik, sepet, musteri })
    if (!parkEdilen) {
      geriKoy(hedef)
      return { durum: 'hata', kayit: hedef }
    }
    return { durum: 'degistirildi', kayit: hedef, parkEdilen }
  }

  const sil = (id) => {
    dokunuldu = true
    silinenler.add(id)
    parklar.value = parklar.value.filter((p) => p.id !== id)
    if (depo) izle(depo.sil(id))
  }

  const temizle = () => {
    dokunuldu = true
    temizlendi = true
    silinenler.clear()
    parklar.value = []
    if (depo) izle(depo.temizle())
  }

  /** Devam eden depo yazmalarinin tamamlanmasini bekler. */
  const kaydetmeleriBekle = async () => {
    await Promise.all(Array.from(bekleyen))
  }

  const doluMu = computed(() => parklar.value.length >= maks)

  return { parklar, parkEt, devamEt, parkDegistir, sil, temizle, doluMu, yukle, kaydetmeleriBekle }
}
