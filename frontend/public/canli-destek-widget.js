/*
 * RasPel Canli Destek gomme widget'i.
 * Kullanim: <script src="https://erp.ornek.com/canli-destek-widget.js" data-key="WIDGET_ANAHTARI"></script>
 * Harici kaynak/font kullanmaz; yalnizca sag altta yuzen bir dugme ekler ve
 * tiklaninca sohbet penceresini popup olarak acar (iframe/X-Frame-Options sorunu yok).
 * Birden fazla kez yuklenirse tekrar dugme olusturmaz (idempotent).
 */
;(function () {
  if (window.__raspelCanliDestekWidgetKuruldu) return
  window.__raspelCanliDestekWidgetKuruldu = true

  var DUGME_ID = 'raspel-canli-destek-dugme'

  function scriptBul() {
    var mevcut = document.currentScript
    if (mevcut && mevcut.getAttribute && mevcut.getAttribute('data-key')) return mevcut
    var adaylar = document.querySelectorAll('script[data-key][src*="canli-destek-widget"]')
    return adaylar.length ? adaylar[adaylar.length - 1] : null
  }

  function kokenAl(script) {
    try {
      if (script && script.src) return new URL(script.src, window.location.href).origin
    } catch (e) {
      /* yoksay */
    }
    return window.location.origin
  }

  function pencereAc(script) {
    var key = String(script.getAttribute('data-key') || '').trim()
    if (!key) return
    var url = kokenAl(script) + '/canli-destek?key=' + encodeURIComponent(key)
    var genislik = 400
    var yukseklik = 620
    var sol = Math.max(0, (window.screen ? window.screen.width : genislik) - genislik - 24)
    var ust = Math.max(0, (window.screen ? window.screen.height : yukseklik) - yukseklik - 40)
    var ozellikler = [
      'width=' + genislik,
      'height=' + yukseklik,
      'left=' + sol,
      'top=' + ust,
      'menubar=no',
      'toolbar=no',
      'location=no',
      'status=no',
      'resizable=yes',
      'scrollbars=yes'
    ].join(',')
    var acilan = window.open(url, 'raspel_canli_destek', ozellikler)
    if (acilan && typeof acilan.focus === 'function') {
      try {
        acilan.focus()
      } catch (e) {
        /* yoksay */
      }
    }
  }

  function dugmeOlustur(script) {
    if (!document.body) return
    if (document.getElementById(DUGME_ID)) return

    var dugme = document.createElement('button')
    dugme.id = DUGME_ID
    dugme.type = 'button'
    dugme.setAttribute('aria-label', 'Canli Destek')
    dugme.title = 'Canli Destek'

    var s = dugme.style
    s.position = 'fixed'
    s.right = '20px'
    s.bottom = '20px'
    s.zIndex = '2147482000'
    s.display = 'inline-flex'
    s.alignItems = 'center'
    s.gap = '8px'
    s.padding = '12px 16px'
    s.border = '0'
    s.borderRadius = '999px'
    s.background = '#0f766e'
    s.color = '#ffffff'
    s.fontFamily = 'system-ui, -apple-system, Segoe UI, Roboto, sans-serif'
    s.fontSize = '14px'
    s.fontWeight = '600'
    s.lineHeight = '1.2'
    s.cursor = 'pointer'
    s.boxShadow = '0 8px 24px rgba(0, 0, 0, 0.22)'

    var ikon = document.createElementNS('http://www.w3.org/2000/svg', 'svg')
    ikon.setAttribute('width', '18')
    ikon.setAttribute('height', '18')
    ikon.setAttribute('viewBox', '0 0 24 24')
    ikon.setAttribute('fill', 'none')
    ikon.setAttribute('stroke', 'currentColor')
    ikon.setAttribute('stroke-width', '2')
    ikon.setAttribute('stroke-linecap', 'round')
    ikon.setAttribute('stroke-linejoin', 'round')
    ikon.setAttribute('aria-hidden', 'true')
    var yol = document.createElementNS('http://www.w3.org/2000/svg', 'path')
    yol.setAttribute('d', 'M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z')
    ikon.appendChild(yol)
    dugme.appendChild(ikon)

    var etiket = document.createElement('span')
    etiket.textContent = 'Canli Destek'
    dugme.appendChild(etiket)

    dugme.addEventListener('click', function (olay) {
      olay.preventDefault()
      pencereAc(script)
    })
    dugme.addEventListener('mouseenter', function () {
      dugme.style.background = '#0b665f'
    })
    dugme.addEventListener('mouseleave', function () {
      dugme.style.background = '#0f766e'
    })

    document.body.appendChild(dugme)
  }

  function baslat() {
    var script = scriptBul()
    if (!script) return
    var key = String(script.getAttribute('data-key') || '').trim()
    if (!key) return
    dugmeOlustur(script)
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', baslat)
  } else {
    baslat()
  }
})()
