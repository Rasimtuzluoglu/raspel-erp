/**
 * Sunucu hatalarini METNE gore degil KODA gore tanimaya yarayan yardimcilar.
 *
 * KUSUR (K3): kredi limiti akisi `response.data.message` icindeki Turkce
 * "Kredi limiti" metnine bagliydi. Arayuz Ingilizceyken ya da backend mesaji
 * degistiginde onay diyalogu hic acilmiyor, satis sessizce basarisiz oluyordu.
 * Backend `kod` alani dondurmedigi surece eski metin kontrolu geri uyumluluk
 * icin korunur.
 */

/** Sunucunun dondurdugu makine-okunur hata kodu (yoksa null). */
export function hataKodu(hata) {
  const kod = hata?.response?.data?.kod
  return typeof kod === 'string' && kod ? kod : null
}

/** Sunucunun dondurdugu kullaniciya gosterilebilir mesaj (yoksa bos string). */
export function hataMesaji(hata) {
  const mesaj = hata?.response?.data?.message
  return typeof mesaj === 'string' ? mesaj : ''
}

/**
 * Hata "kredi limiti asildi" mi?
 * Once `kod` (KREDI_LIMITI), yoksa Turkce mesaj (geri uyumluluk).
 */
export function krediLimitiHatasiMi(hata) {
  if (hataKodu(hata) === 'KREDI_LIMITI') return true
  const mesaj = hataMesaji(hata)
  return mesaj.includes('Kredi limiti') || mesaj.toLowerCase().includes('credit limit')
}
