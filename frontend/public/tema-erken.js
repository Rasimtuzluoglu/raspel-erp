// Erken tema scripti (CSP uyumlu harici dosya; script-src 'self').
//
// Neden: useTheme modulu (ve ilk Vue render'i) yuklenene kadar <html> uzerinde
// data-theme yoktu; CSS koyu varsayilanla boyuyor, ardindan acik temaya
// geciliyordu. Sonuc ilk karede tema sicramasi (flash) ve yanlis arka plan.
// Bu script senkron olarak <head>'de calisir, boyamadan ONCE dogru temayi
// isaretler. useTheme ayni karari tekrar uygular; cift yazim zararsizdir.
//
// localStorage korumali okunur: gizli mod / "site verilerini engelle" ayarinda
// getItem SecurityError firlatir ve tema hic uygulanmazdi.
;(function () {
  var MODE_KEY = 'raspel_erp_theme'
  var KOYU = 'dark'
  var ACIK = 'light'

  function oku() {
    try {
      return localStorage.getItem(MODE_KEY)
    } catch (e) {
      return null
    }
  }

  function sistemKoyu() {
    try {
      return !!(window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches)
    } catch (e) {
      return true
    }
  }

  var kayitli = oku()
  var tema = ACIK
  if (kayitli === ACIK) tema = ACIK
  else if (kayitli === KOYU) tema = KOYU
  else if (kayitli === 'system') tema = sistemKoyu() ? KOYU : ACIK
  else tema = ACIK // useTheme varsayilani: acik tema

  var kok = document.documentElement
  kok.setAttribute('data-theme', tema)
  if (tema === KOYU) kok.classList.add('p-dark')
  kok.style.colorScheme = tema === KOYU ? 'dark' : 'light'

  // Mobil tarayici cercevesi (adres cubugu) ve yukleme ekrani ilk karede
  // dogru zeminde olsun; useTheme meta etiketini sonra senkron tutar.
  try {
    var meta = document.querySelector('meta[name="theme-color"]')
    if (meta) meta.setAttribute('content', tema === KOYU ? '#0f172a' : '#f5f7fa')
  } catch (e) { /* yoksay */ }
})()
