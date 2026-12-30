/**
 * Hibrit doviz modeli yardimcilari.
 *
 * Banka/kasa hesaplarinda `paraBirimi` hesabin kendi para birimidir
 * (varsayilan TRY). `dovizliMi(hesap)` hesabin TL disi olup olmadigini
 * soyler; TL akislarinda bu hesaplar kullanilamaz ve seceneklerden filtrelenir.
 */
export const PARA_BIRIMLERI = ['TRY', 'USD', 'EUR', 'GBP']
export const VARSAYILAN_PARA_BIRIMI = 'TRY'

export const paraBirimiNormalize = (paraBirimi) => {
  const kod = String(paraBirimi ?? '').trim().toUpperCase()
  return kod || VARSAYILAN_PARA_BIRIMI
}

export const dovizliMi = (hesap) => paraBirimiNormalize(hesap?.paraBirimi) !== VARSAYILAN_PARA_BIRIMI

export const tlHesapMi = (hesap) => !dovizliMi(hesap)
