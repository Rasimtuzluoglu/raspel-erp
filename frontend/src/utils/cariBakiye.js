import { formatCurrency } from './format.js'

/**
 * Cari bakiye isaret kurali (firma merkezli):
 *  < 0: cari bize borclu (bizden mal aldi / tahsil edilecek) -> negatif
 *  > 0: biz cariye borcluyuz (avans / odenecek) -> pozitif
 *  = 0: notr
 */
export const cariBakiyeYonu = (bakiye) => {
  const deger = Number(bakiye || 0)
  if (!Number.isFinite(deger) || deger === 0) return 'notr'
  return deger < 0 ? 'negatif' : 'pozitif'
}

/**
 * Cari bakiyeyi isaretli para metni olarak bicimlendirir:
 * negatif "-1.250,00 ₺", pozitif "+1.250,00 ₺", sifir "0,00 ₺".
 * `-0` uretmez; aktif dile (tr/en) gore bicimlenir.
 */
export const formatCariBakiye = (bakiye) => {
  const ham = Number(bakiye || 0)
  const deger = Number.isFinite(ham) ? ham : 0
  const yon = cariBakiyeYonu(deger)
  if (yon === 'notr') return formatCurrency(0)
  const isaret = yon === 'negatif' ? '-' : '+'
  return `${isaret}${formatCurrency(Math.abs(deger))}`
}

/** Bakiye yonu icin tooltip / aria-label metni (gorunur etiket degil). */
export const cariBakiyeEtiketi = (bakiye, t) => {
  const yon = cariBakiyeYonu(bakiye)
  if (yon === 'negatif') return t('cariHesaplar.bizeBorclu')
  if (yon === 'pozitif') return t('cariHesaplar.bizBorcluyuz')
  return t('cariHesaplar.bakiyeNotr')
}

/**
 * Bakiye yonune gore birincil finans aksiyonu:
 *  < 0 cari bize borclu -> tahsilat; > 0 biz cariye borcluyuz -> odeme.
 *  = 0 / null ise cari turu varsayilani: Tedarikci -> odeme, digerleri -> tahsilat.
 */
export const cariAksiyonYonu = (cari) => {
  const bakiye = Number(cari?.bakiye || 0)
  if (bakiye < 0) return 'tahsil'
  if (bakiye > 0) return 'odeme'
  return cari?.tur === 'Tedarikci' ? 'odeme' : 'tahsil'
}
