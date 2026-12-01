/**
 * Chrome `unload` olayını kaldırdı (Permissions Policy). SockJS gibi üçüncü
 * taraf istemciler hâlâ `window.addEventListener('unload', ...)` çağırdığı için
 * konsolda hata üretiyor; Lighthouse bunu "errors-in-console" olarak işaretliyor.
 *
 * Uygulama kapanış temizliğinde `beforeunload`/`pagehide` kullanır. Bu yama
 * yalnızca `unload` kayıtlarını sessizce yok sayar; diğer olaylar etkilenmez.
 * Bir kez kurulur ve idempotenttir.
 */
const YAMA_ANAHTARI = '__raspelUnloadYamasi'

export function unloadDinleyicileriniKapat() {
  if (typeof window === 'undefined' || window[YAMA_ANAHTARI]) return
  const ekle = window.addEventListener
  if (typeof ekle !== 'function') return

  window.addEventListener = function (tur, ...gerisi) {
    if (tur === 'unload') return
    return ekle.call(this, tur, ...gerisi)
  }
  window[YAMA_ANAHTARI] = true
}
