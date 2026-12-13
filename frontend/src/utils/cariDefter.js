/**
 * Cari defter satırı yardımcıları — yön ve etiket eşlemesinin TEK kaynağı.
 *
 * Yön kuralı backend'den gelir: `Hareket.bakiyeArtirir()` yalnızca TAHSILAT ve
 * ALACAK için true döner; ODEME/BORC bakiyeyi azaltır. Cari ekstre ucu aynı
 * defteri kaynak belgeye göre daha ayrıntılı tür adlarıyla sunar
 * (kaynakTip FATURA → SATIS_FATURA / ALIS_FATURA, IADE → SATIS_IADE /
 * ALIS_IADE). İki sözlük burada birlikte eşlenir; yön hesabı view'larda
 * tekrarlanmaz.
 */

/** Bakiyeyi artıran (alacak yönlü) türler. */
const ALACAK_YONLU = new Set(['TAHSILAT', 'ALACAK', 'ALIS_FATURA', 'SATIS_IADE'])

/** Bakiyeyi azaltan (borç yönlü) türler. */
const BORC_YONLU = new Set(['ODEME', 'BORC', 'SATIS_FATURA', 'ALIS_IADE'])

/** Tür değerini (string / dropdown nesnesi / null) ASCII koda çevirir. */
export const cariTurKodu = (tur) => {
  if (tur == null) return ''
  const ham = typeof tur === 'object' ? (tur.value ?? tur.tur ?? '') : tur
  return String(ham).trim().toUpperCase()
}

/** Satır alacak yönünde mi? (TAHSILAT / ALACAK / ALIS_FATURA / SATIS_IADE) */
export const cariAlacakYonlu = (tur) => ALACAK_YONLU.has(cariTurKodu(tur))

/** Satır borç yönünde mi? (ODEME / BORC / SATIS_FATURA / ALIS_IADE) */
export const cariBorcYonlu = (tur) => BORC_YONLU.has(cariTurKodu(tur))

/**
 * Tutar sütununun işareti: alacak yönünde `+`, borç yönünde `-`.
 * Tanınmayan türde (DEVIR/KAPANIS gibi sentetik satırlar) işaret uydurulmaz.
 */
export const cariTutarIsareti = (tur) => (cariAlacakYonlu(tur) ? '+' : cariBorcYonlu(tur) ? '-' : '')

/** Pozitif/negatif metin sınıfı (tema token'larıyla renklenir). */
export const cariTutarSinifi = (tur) => (cariAlacakYonlu(tur) ? 'positive' : cariBorcYonlu(tur) ? 'negative' : '')

/** Rozet sınıfı: alacak yönü `tahsilat`, borç yönü `odeme`. */
export const cariRozetSinifi = (tur) => (cariAlacakYonlu(tur) ? 'tahsilat' : 'odeme')

/**
 * Tür → i18n anahtar soneki. View'lar kendi önekiyle birleştirir
 * (`cariHesaplar.`, `raporlar.`). Eski anahtar adlarını korumak için
 * çağıran taraf kendi eşlemesini üstüne yayabilir.
 */
export const CARI_TUR_ANAHTARLARI = {
  TAHSILAT: 'tahsilat',
  ODEME: 'odeme',
  BORC: 'borclandirma',
  ALACAK: 'alacaklandirma',
  SATIS_FATURA: 'satisFatura',
  ALIS_FATURA: 'alisFatura',
  SATIS_IADE: 'satisIade',
  ALIS_IADE: 'alisIade',
  DEVIR: 'devir',
  KAPANIS: 'kapanis'
}

/**
 * Kaynak belgeden (fatura/iade/tahsilat) otomatik üretilmiş defter satırı mı?
 * Bu satırlar backend'de elle düzenlenemez/silinemez.
 */
export const otomatikHareket = (hareket) => !!(hareket && String(hareket.kaynakTip || '').trim())
