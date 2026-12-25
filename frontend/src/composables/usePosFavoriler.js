import { computed, ref } from 'vue'

/**
 * POS favori urun tuslari - Alt+1..9 kisayolu ve kalici favori listesi.
 *
 * Urunun tam kopyasi degil, sepete eklemek icin gereken minimum snapshot
 * saklanir (fiyat/KDV anlik katalogdan gelir; snapshot yalnizca katalog
 * yuklenmeden once gosterim icin yedektir). Kalicilik `depo` (IndexedDB /
 * bellek adaptoru) uzerinden yapilir; depo yoksa bellek-ici calisir.
 */

const kopyala = (v) => (v == null ? v : JSON.parse(JSON.stringify(v)))

/** Urunu favori kaydina indirger. */
export function favoriSnapshottu(u = {}) {
  return {
    id: u.id ?? u.stokId ?? null,
    ad: u.ad || '',
    stokKodu: u.stokKodu || '',
    barkod: u.barkod || '',
    fiyat: Number(u.fiyat ?? u.satisFiyati ?? 0) || 0,
    satisFiyati: Number(u.satisFiyati ?? u.fiyat ?? 0) || 0,
    kdvOrani: Number(u.kdvOrani ?? 0) || 0,
    birim: u.birim || ''
  }
}

export function usePosFavoriler({ depo = null, maks = 24 } = {}) {
  const favoriler = ref([])
  const bekleyen = new Set()
  // Yukleme tamamlanmadan kullanici ekleme/cikarma yaparsa depodan gelen
  // gec yanit yerel degisikligi ezmesin (acilis yarisi).
  let dokunuldu = false
  let temizlendi = false
  const silinenler = new Set()
  const izle = (soz) => {
    if (!soz || typeof soz.then !== 'function') return soz
    const p = soz.catch(() => {}).finally(() => bekleyen.delete(p))
    bekleyen.add(p)
    return p
  }

  const yukle = async () => {
    if (!depo) return favoriler.value
    try {
      const liste = await depo.liste()
      if (Array.isArray(liste)) {
        const yuklenen = liste
          .filter((f) => f && f.id != null)
          .slice(0, maks)
          .map((f) => kopyala(f))
        if (!dokunuldu) {
          favoriler.value = yuklenen
        } else if (!temizlendi) {
          const mevcutIdler = new Set(favoriler.value.map((f) => f.id))
          const eklenecek = yuklenen.filter(
            (f) => !mevcutIdler.has(f.id) && !silinenler.has(f.id)
          )
          favoriler.value = [...favoriler.value, ...eklenecek].slice(0, maks)
        }
      }
    } catch {
      /* okuma hatasi: bos listeyle devam */
    }
    return favoriler.value
  }

  const favoriMi = (id) => favoriler.value.some((f) => f.id === id)

  const ekle = (urun) => {
    if (!urun || urun.id == null) return null
    if (favoriMi(urun.id)) return favoriler.value.find((f) => f.id === urun.id)
    if (favoriler.value.length >= maks) return null
    dokunuldu = true
    const kayit = favoriSnapshottu(urun)
    favoriler.value.push(kayit)
    if (depo) izle(depo.koy({ ...kayit }))
    return kayit
  }

  const cikar = (id) => {
    dokunuldu = true
    silinenler.add(id)
    favoriler.value = favoriler.value.filter((f) => f.id !== id)
    if (depo) izle(depo.sil(id))
  }

  const degistir = (urun) => {
    if (!urun || urun.id == null) return false
    if (favoriMi(urun.id)) {
      cikar(urun.id)
      return false
    }
    ekle(urun)
    return true
  }

  const temizle = () => {
    dokunuldu = true
    temizlendi = true
    silinenler.clear()
    favoriler.value = []
    if (depo) izle(depo.temizle())
  }

  const kaydetmeleriBekle = async () => {
    await Promise.all(Array.from(bekleyen))
  }

  const favoriSayisi = computed(() => favoriler.value.length)

  return {
    favoriler,
    favoriSayisi,
    yukle,
    favoriMi,
    ekle,
    cikar,
    degistir,
    temizle,
    kaydetmeleriBekle
  }
}
