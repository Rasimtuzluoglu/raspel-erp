import { ref, computed } from 'vue'
import i18n from '../i18n.js'
import { kullaniciAPI } from '../api/index.js'
import { safeGet, safeSet } from '../utils/safeStorage.js'

/**
 * Bildirim tercihleri için tek kaynak.
 *
 * Tercih tipleri, etiket anahtarları, sunucu yükleme/kaydetme ve zil için
 * iyimser otomatik kaydetme burada tutulur. Ayarlar ekranı (toplu kaydetme)
 * ve BildirimZili (hızlı erişim, anlık kayıt) aynı reaktif durumu paylaşır.
 */

const TERCIH_ANAHTAR = 'raspel_bildirim_tercihleri'

export const BILDIRIM_TIPLERI = [
  { tur: 'STOK', labelKey: 'hesapAyarlari.bildirimStok' },
  { tur: 'SIPARIS', labelKey: 'hesapAyarlari.bildirimSiparis' },
  { tur: 'TEKLIF', labelKey: 'hesapAyarlari.bildirimTeklif' },
  { tur: 'TESLIMAT', labelKey: 'hesapAyarlari.bildirimTeslimat' },
  { tur: 'FATURA', labelKey: 'hesapAyarlari.bildirimFatura' },
  { tur: 'VADE', labelKey: 'hesapAyarlari.bildirimVade' },
  { tur: 'TAKSILAT', labelKey: 'hesapAyarlari.bildirimTahsilat' },
  { tur: 'ODEME', labelKey: 'hesapAyarlari.bildirimOdeme' },
  { tur: 'MASRAF_TALEBI', labelKey: 'hesapAyarlari.bildirimMasraf' },
  // Bildirim zili ile ayni liste (AJANDA dahil) — tek kaynak.
  { tur: 'AJANDA', labelKey: 'hesapAyarlari.bildirimAjanda' }
]

const varsayilanHarita = () =>
  Object.fromEntries(BILDIRIM_TIPLERI.map((tip) => [tip.tur, true]))

const haritayiKopyala = (harita) =>
  Object.fromEntries(BILDIRIM_TIPLERI.map((tip) => [tip.tur, harita[tip.tur] !== false]))

const listedenHarita = (liste) => {
  const harita = varsayilanHarita()
  if (Array.isArray(liste) && liste.length) {
    for (const tip of BILDIRIM_TIPLERI) {
      harita[tip.tur] = liste.includes(tip.tur)
    }
  }
  return harita
}

const haritadanListe = (harita) =>
  BILDIRIM_TIPLERI.filter((tip) => harita[tip.tur] !== false).map((tip) => tip.tur)

// Modul seviyesinde paylasilan reaktif durum: iki bilesen de ayni kaynagi gorur.
const tercihler = ref(varsayilanHarita())
const kayitliTercihler = ref(varsayilanHarita())
const yukleniyor = ref(false)
const yuklendi = ref(false)
const hata = ref('')
const kaydediliyor = ref(false)
const kayitHata = ref('')
let yuklemeSozu = null

const dirty = computed(() =>
  BILDIRIM_TIPLERI.some(
    (tip) => (tercihler.value[tip.tur] !== false) !== (kayitliTercihler.value[tip.tur] !== false)
  )
)
const pasif = computed(() => !dirty.value)

// Onceki oturumdan/cevrimdisi kullanimdan kalan yerel onbellek varsa uygula.
const yerelOnbellekOku = () => {
  const kayit = safeGet(TERCIH_ANAHTAR, null)
  if (kayit && typeof kayit === 'object' && !Array.isArray(kayit)) {
    const harita = varsayilanHarita()
    for (const tip of BILDIRIM_TIPLERI) {
      if (typeof kayit[tip.tur] === 'boolean') harita[tip.tur] = kayit[tip.tur]
    }
    tercihler.value = harita
  }
}
yerelOnbellekOku()

const yerelOnbellekYaz = () => {
  safeSet(TERCIH_ANAHTAR, haritayiKopyala(tercihler.value))
}

const yukle = async ({ zorla = false } = {}) => {
  if (!zorla && yuklendi.value) return true
  // Ayarlar'da kaydedilmemis degisiklik varken zilin arka plan tazelemesi
  // kullanicinin yerel tercihlerini ezmesin.
  if (zorla && yuklendi.value && dirty.value) return true
  if (yuklemeSozu) return yuklemeSozu
  yukleniyor.value = true
  hata.value = ''
  yuklemeSozu = (async () => {
    try {
      const r = await kullaniciAPI.bildirimTercihleriGetir()
      const harita = listedenHarita(r.data)
      tercihler.value = harita
      kayitliTercihler.value = haritayiKopyala(harita)
      yerelOnbellekYaz()
      yuklendi.value = true
      return true
    } catch (err) {
      // Ilk yukleme basarisizsa hata durumu goster; zaten yuklenmis veri varken
      // arka plan tazelemesi basarisiz olursa paylasilan son durum korunur.
      if (!yuklendi.value) {
        hata.value = err?.response?.data?.message || i18n.global.t('hesapAyarlari.tercihlerYuklenemedi')
        yuklendi.value = false
      }
      return false
    } finally {
      yukleniyor.value = false
      yuklemeSozu = null
    }
  })()
  return yuklemeSozu
}

const tipler = computed(() =>
  BILDIRIM_TIPLERI.map((tip) => ({
    tur: tip.tur,
    labelKey: tip.labelKey,
    label: i18n.global.t(tip.labelKey),
    secili: tercihler.value[tip.tur] !== false
  }))
)

/** Ayarlar ekranı: yalnızca yerel paylaşılan durumu günceller (kaydet sticky). */
const tercihAyarla = (tur, secili) => {
  if (!BILDIRIM_TIPLERI.some((tip) => tip.tur === tur)) return
  tercihler.value = { ...tercihler.value, [tur]: !!secili }
  yerelOnbellekYaz()
  kayitHata.value = ''
}

/** Ayarlar ekranı: toplu kaydetme. Başarılıysa true döner. */
const kaydet = async () => {
  if (!dirty.value || kaydediliyor.value) return false
  kaydediliyor.value = true
  kayitHata.value = ''
  try {
    const liste = haritadanListe(tercihler.value)
    await kullaniciAPI.bildirimTercihleriGuncelle(liste)
    kayitliTercihler.value = haritayiKopyala(tercihler.value)
    yerelOnbellekYaz()
    return true
  } catch (err) {
    kayitHata.value = err?.response?.data?.message || i18n.global.t('hesapAyarlari.tercihlerKaydedilemedi')
    return false
  } finally {
    kaydediliyor.value = false
  }
}

/** Zil hızlı erişim: iyimser güncelle + anında kaydet; hata olursa geri al. */
const otomatikKaydet = async (tur, secili) => {
  const onceki = tercihler.value[tur] !== false
  tercihAyarla(tur, secili)
  try {
    const liste = haritadanListe(tercihler.value)
    await kullaniciAPI.bildirimTercihleriGuncelle(liste)
    kayitliTercihler.value = haritayiKopyala(tercihler.value)
    return true
  } catch (err) {
    tercihler.value = { ...tercihler.value, [tur]: onceki }
    yerelOnbellekYaz()
    kayitHata.value = err?.response?.data?.message || i18n.global.t('hesapAyarlari.tercihlerKaydedilemedi')
    return false
  }
}

export function useBildirimTercihleri() {
  return {
    tipler,
    tercihler,
    dirty,
    pasif,
    yukleniyor,
    yuklendi,
    hata,
    kaydediliyor,
    kayitHata,
    yukle,
    kaydet,
    tercihAyarla,
    otomatikKaydet,
    haritadanListe
  }
}

/**
 * Yalnızca testler / oturum değişimi için paylaşılan durumu başlangıca döndürür.
 * (localStorage temizliği çağırana bırakılır.)
 */
export function bildirimTercihleriniSifirla({ onbellekSil = true } = {}) {
  tercihler.value = varsayilanHarita()
  kayitliTercihler.value = varsayilanHarita()
  yukleniyor.value = false
  yuklendi.value = false
  hata.value = ''
  kaydediliyor.value = false
  kayitHata.value = ''
  yuklemeSozu = null
  if (onbellekSil) {
    try {
      localStorage.removeItem(TERCIH_ANAHTAR)
    } catch {
      /* depolama kapalı olabilir */
    }
  }
}
