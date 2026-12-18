/**
 * Terazi barkodu (EAN-13) cozumunden sepete eklenecek parametreleri uretir.
 *
 * Backend `GET /stoklar/barkod-cozumle/{kod}` yaniti:
 *   `{ barkod, terazi, stok, miktar, birimFiyat, pluKodu }`
 *   - FIYAT: miktar = 1 (adet), birimFiyat = gomulu fiyat (kurus/100)
 *   - AGIRLIK: miktar = gomulu gram/1000 (kg), birimFiyat = urun fiyati
 *
 * Saf fonksiyon: view'dan bagimsiz test edilebilir.
 */
export function teraziTipiBelirle(cozum) {
  const urun = cozum?.stok
  if (!urun) return null
  if (urun.teraziTipi === 'AGIRLIK' || urun.teraziTipi === 'FIYAT') return urun.teraziTipi
  // teraziTipi yoksa: gomulu miktar 1'den farkliysa agirlik tartimi kabul edilir.
  const miktar = Number(cozum?.miktar)
  if (Number.isFinite(miktar) && miktar !== 1) return 'AGIRLIK'
  return 'FIYAT'
}

/**
 * @param {object} cozum BarkodCozumDTO
 * @param {number} adet Komuttan gelen adet (`N*barkod`); FIYAT'ta gecerlidir
 * @param {(k: string, p?: object) => string} t Ceviri fonksiyonu
 * @returns {{ urun: object, adet: number, secenekler: object } | null}
 */
export function teraziSepetParametreleri(cozum, adet, t) {
  const urun = cozum?.stok
  if (!urun) return null
  const tip = teraziTipiBelirle(cozum)
  const agirlik = tip === 'AGIRLIK'
  const gomuluFiyat =
    cozum.birimFiyat != null
      ? Number(cozum.birimFiyat)
      : Number(urun.satisFiyati || urun.fiyat || 0)
  const secenekler = {
    terazi: true,
    tip,
    plu: cozum.pluKodu || urun.pluKodu || '',
    birimFiyat: gomuluFiyat,
    birim: agirlik ? 'kg' : 'adet',
    fiyatTipi: t('hizliSatis.fiyatTerazi')
  }
  if (agirlik) secenekler.sabitMiktar = Number(cozum.miktar) || 0
  return {
    urun,
    adet: agirlik ? 1 : Number(adet) > 0 ? Number(adet) : 1,
    secenekler
  }
}
