/**
 * Calisma Yonetimi yardimcilari: sabitler, etiket anahtarlari ve tarih islemleri.
 * Tum gorunur metinler i18n anahtari olarak doner; burada ham Turkce metin yoktur.
 */

export const DURUMLAR = ['YAPILACAK', 'DEVAM_EDIYOR', 'BEKLEMEDE', 'ONAY_BEKLIYOR', 'TAMAMLANDI', 'IPTAL']
export const KANBAN_KOLONLARI = ['YAPILACAK', 'DEVAM_EDIYOR', 'BEKLEMEDE', 'ONAY_BEKLIYOR', 'TAMAMLANDI']
export const ONCELIKLER = ['DUSUK', 'ORTA', 'YUKSEK', 'ACIL']
export const GORUNURLUKLER = ['DEPARTMAN', 'KISISEL', 'SIRKET']
export const TEKRAR_TIPLERI = ['YOK', 'GUNLUK', 'HAFTALIK', 'AYLIK', 'YILLIK', 'ISGUNU']
export const HAFTA_GUNLERI = [1, 2, 3, 4, 5, 6, 7]

const DURUM_ANAHTARLARI = {
  YAPILACAK: 'calisma.durumYAPILACAK',
  DEVAM_EDIYOR: 'calisma.durumDEVAM_EDIYOR',
  BEKLEMEDE: 'calisma.durumBEKLEMEDE',
  ONAY_BEKLIYOR: 'calisma.durumONAY_BEKLIYOR',
  TAMAMLANDI: 'calisma.durumTAMAMLANDI',
  IPTAL: 'calisma.durumIPTAL'
}

const ONCELIK_ANAHTARLARI = {
  DUSUK: 'calisma.oncelikDUSUK',
  ORTA: 'calisma.oncelikORTA',
  YUKSEK: 'calisma.oncelikYUKSEK',
  ACIL: 'calisma.oncelikACIL'
}

const GORUNURLUK_ANAHTARLARI = {
  DEPARTMAN: 'calisma.gorunurlukDEPARTMAN',
  KISISEL: 'calisma.gorunurlukKISISEL',
  SIRKET: 'calisma.gorunurlukSIRKET'
}

const TEKRAR_ANAHTARLARI = {
  YOK: 'calisma.tekrarYOK',
  GUNLUK: 'calisma.tekrarGUNLUK',
  HAFTALIK: 'calisma.tekrarHAFTALIK',
  AYLIK: 'calisma.tekrarAYLIK',
  YILLIK: 'calisma.tekrarYILLIK',
  ISGUNU: 'calisma.tekrarISGUNU'
}

const ONAY_ANAHTARLARI = {
  YOK: 'calisma.onayDurumuYOK',
  BEKLIYOR: 'calisma.onayDurumuBEKLIYOR',
  ONAYLANDI: 'calisma.onayDurumuONAYLANDI',
  REDDEDILDI: 'calisma.onayDurumuREDDEDILDI'
}

export const durumEtiketi = (t, durum) => t(DURUM_ANAHTARLARI[durum] || DURUM_ANAHTARLARI.YAPILACAK)
export const oncelikEtiketi = (t, oncelik) => t(ONCELIK_ANAHTARLARI[oncelik] || ONCELIK_ANAHTARLARI.ORTA)
export const gorunurlukEtiketi = (t, gorunurluk) =>
  t(GORUNURLUK_ANAHTARLARI[gorunurluk] || GORUNURLUK_ANAHTARLARI.DEPARTMAN)
export const tekrarEtiketi = (t, tip) => t(TEKRAR_ANAHTARLARI[tip] || TEKRAR_ANAHTARLARI.YOK)
export const onayDurumuEtiketi = (t, durum) => t(ONAY_ANAHTARLARI[durum] || ONAY_ANAHTARLARI.YOK)

export const durumSinifi = (durum) => {
  const map = {
    YAPILACAK: 'cg-durum--yapilacak',
    DEVAM_EDIYOR: 'cg-durum--devam',
    BEKLEMEDE: 'cg-durum--beklemede',
    ONAY_BEKLIYOR: 'cg-durum--onay',
    TAMAMLANDI: 'cg-durum--tamam',
    IPTAL: 'cg-durum--iptal'
  }
  return map[durum] || 'cg-durum--yapilacak'
}

export const oncelikSinifi = (oncelik) => {
  const map = {
    DUSUK: 'cg-oncelik--dusuk',
    ORTA: 'cg-oncelik--orta',
    YUKSEK: 'cg-oncelik--yuksek',
    ACIL: 'cg-oncelik--acil'
  }
  return map[oncelik] || 'cg-oncelik--orta'
}

export const kullaniciAdi = (k) => k?.displayName || k?.ad || k?.username || (k?.id != null ? `#${k.id}` : '')

export const sayi = (v) => {
  const n = Number(v)
  return Number.isFinite(n) ? n : 0
}

export const isoGun = (d) => {
  if (!d || Number.isNaN(d.getTime?.())) return ''
  const yil = d.getFullYear()
  const ay = String(d.getMonth() + 1).padStart(2, '0')
  const gun = String(d.getDate()).padStart(2, '0')
  return `${yil}-${ay}-${gun}`
}

export const bugunIso = () => isoGun(new Date())

export const ayristirIso = (iso) => {
  if (!iso) return null
  const parca = String(iso).slice(0, 10).split('-').map(Number)
  if (parca.length !== 3 || parca.some((n) => !Number.isFinite(n))) return null
  const [yil, ay, gun] = parca
  const d = new Date(yil, ay - 1, gun)
  return Number.isNaN(d.getTime()) ? null : d
}

export const gunEkle = (iso, adet) => {
  const d = ayristirIso(iso)
  if (!d) return ''
  d.setDate(d.getDate() + adet)
  return isoGun(d)
}

export const gunFarki = (a, b) => {
  const da = ayristirIso(a)
  const db = ayristirIso(b)
  if (!da || !db) return 0
  return Math.round((db.getTime() - da.getTime()) / 86400000)
}

export const ayBaslangicIso = (ay) => `${ay}-01`

export const ayBitisIso = (ay) => {
  const [yil, ayNo] = String(ay).split('-').map(Number)
  if (!yil || !ayNo) return ''
  const d = new Date(yil, ayNo, 0)
  return isoGun(d)
}

export const ayKaydir = (ay, delta) => {
  const [yil, ayNo] = String(ay).split('-').map(Number)
  if (!yil || !ayNo) return ay
  const d = new Date(yil, ayNo - 1 + delta, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

export const icindeAy = (tarih) => String(tarih || '').slice(0, 7)

export const dosyaBoyutu = (boyut) => {
  const n = Number(boyut)
  if (!Number.isFinite(n) || n < 0) return ''
  if (n < 1024) return `${n} B`
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`
  return `${(n / (1024 * 1024)).toFixed(1)} MB`
}
