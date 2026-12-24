/**
 * Frontend hata raporlayici ile API katmani arasinda kopru.
 *
 * `main.js` baslangicta hata raporlayiciyi buraya kaydeder; `api/client.js`
 * 5xx yanitlarini ve diger moduller (or. global hata yakalayicilar) bu kanca
 * uzerinden tek noktadan raporlar. Boylece client.js agir telemetri modulune
 * dogrudan bagimli olmaz.
 */
let raporlayici = null

export function hataRaporlayiciAyarla(raporlayiciOrnegi) {
  raporlayici = raporlayiciOrnegi || null
}

export function hataRaporla(veri) {
  try {
    if (!raporlayici) return false
    raporlayici.hataYakala(veri)
    return true
  } catch {
    return false
  }
}
