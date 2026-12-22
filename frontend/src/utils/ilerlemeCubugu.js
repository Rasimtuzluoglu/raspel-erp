/**
 * Hafif ilerleme çubuğu (NProgress yerine).
 *
 * Yalnızca ihtiyaç anında DOM oluşturur; harici bağımlılık ve CSS getirmez.
 * `#nprogress .bar` seçicileri mevcut tema/test sözleşmesiyle uyumludur.
 */
import i18n from '../i18n.js'

let cubuk = null
let ilerleme = 0
let artisZamanlayici = null
let gizlemeZamanlayici = null

function cubuguOlustur() {
  if (typeof document === 'undefined' || !document.body) return null
  if (cubuk && cubuk.isConnected) return cubuk
  const kap = document.createElement('div')
  kap.id = 'nprogress'
  kap.setAttribute('aria-hidden', 'true')
  const bar = document.createElement('div')
  bar.className = 'bar'
  bar.setAttribute('role', 'progressbar')
  bar.setAttribute('aria-valuemin', '0')
  bar.setAttribute('aria-valuemax', '100')
  try {
    const etiket = i18n.global.te('common.loading') ? i18n.global.t('common.loading') : ''
    if (etiket) bar.setAttribute('aria-label', etiket)
  } catch {
    /* i18n hazir degilse etiketsiz devam et */
  }
  kap.appendChild(bar)
  document.body.appendChild(kap)
  cubuk = bar
  return cubuk
}

function genislikAyarla(deger) {
  if (!cubuk) return
  ilerleme = deger
  cubuk.style.width = `${deger}%`
  cubuk.parentElement?.setAttribute('aria-valuenow', String(Math.round(deger)))
}

const NProgress = {
  configure() {},
  start() {
    const bar = cubuguOlustur()
    if (!bar) return
    if (artisZamanlayici) clearTimeout(artisZamanlayici)
    if (gizlemeZamanlayici) clearTimeout(gizlemeZamanlayici)
    bar.parentElement.style.display = 'block'
    bar.style.opacity = '1'
    if (ilerleme === 0) genislikAyarla(12)
    artisZamanlayici = setTimeout(() => {
      artisZamanlayici = null
      if (ilerleme > 0 && ilerleme < 80) genislikAyarla(Math.min(80, ilerleme + 18))
    }, 150)
  },
  done() {
    if (!cubuk) return
    if (artisZamanlayici) {
      clearTimeout(artisZamanlayici)
      artisZamanlayici = null
    }
    genislikAyarla(100)
    if (gizlemeZamanlayici) clearTimeout(gizlemeZamanlayici)
    gizlemeZamanlayici = setTimeout(() => {
      gizlemeZamanlayici = null
      if (cubuk?.parentElement) cubuk.parentElement.style.display = 'none'
      ilerleme = 0
    }, 220)
  }
}

export default NProgress
