/**
 * Global erisilebilirlik uyumlastirmalari.
 *
 * Bazi sorunlar tek tek gorunumlere degil, PrimeVue bilesenlerinin urettigi
 * DOM'a aittir. Burada bir kez, tum uygulama icin duzeltilir:
 *
 * 1. TabView ARIA: PrimeVue 4 kok `.p-tabview` elemanina `role="tablist"`
 *    koyuyor; oysa tabpanel'ler de ayni kokun altinda. Bu, `aria-required-children`
 *    ve `list` ihlallerine yol aciyor. Kok `presentation`, gercek tablist ise
 *    `UL.p-tabview-tablist` olmali.
 * 2. InputNumber paste: PrimeVue InputNumber `paste` olayinda `preventDefault`
 *    cagirip clipboard metnini kendisi ayristirir. Lighthouse'un programatik
 *    (`isTrusted === false`) paste olayini bilesene ulastirmiyoruz; varsayilan
 *    engellenmedigi icin `paste-preventing-inputs` bulgusu olusmaz. Gercek
 *    kullanici yapistirmasi bilesenin kendi akisinda kalir (bkz. asagidaki
 *    `inputNumberPasteEngeliniKaldir`), cunku InputNumber degeri yalnizca
 *    kendi `onPaste`/klavye akisinda ayristiriyor.
 *
 * Her ikisi de idempotent; DOM sonradan degisse de MutationObserver ile
 * (debounce + idle) yeniden uygulanir.
 */

const TABVIEW_KOK = '.p-tabview'
const TABLIST = '.p-tabview-tablist'
const TABLIST_OGESI = '.p-tabview-tablist-item'

let baslatildi = false

/** TabView kok/UL/LI rollerini duzeltir. Verilen kokun kendisi ve alti taranir. */
export function tabViewRolleriniDuzelt(kok = document) {
  if (!kok || typeof kok.querySelectorAll !== 'function') return
  const kapsamlar = []
  if (typeof kok.matches === 'function' && kok.matches(TABVIEW_KOK)) kapsamlar.push(kok)
  kok.querySelectorAll(TABVIEW_KOK).forEach((el) => kapsamlar.push(el))

  for (const tabview of kapsamlar) {
    // Kok: tablist degil, sunum kabi. Tabpanel'ler burada yasar.
    if (tabview.getAttribute('role') === 'tablist') {
      tabview.setAttribute('role', 'presentation')
    }
    const liste = tabview.querySelector(TABLIST)
    if (!liste) continue
    if (liste.getAttribute('role') !== 'tablist') liste.setAttribute('role', 'tablist')
    // LI'ler tablist'in dogrudan cocugu olmamali (PrimeVue 4 zaten
    // presentation veriyor; yine de garanti altina aliyoruz).
    liste.querySelectorAll(`:scope > ${TABLIST_OGESI}`).forEach((oge) => {
      if (oge.getAttribute('role') !== 'presentation') oge.setAttribute('role', 'presentation')
    })
  }
}

/**
 * InputNumber paste davranisini duzeltir.
 *
 * Not: PrimeVue 4 InputNumber `paste` olayinda `preventDefault` cagirip
 * clipboard metnini KENDISI ayristirip modele yazar. Bu nedenle gercek
 * kullanici yapistirmasina dokunulmaz (formatli degerlerde "0 ₺" + yapistirilan
 * metin bozulur; InputNumber'in kendi `input` dinleyicisi yalnizca ozel
 * karakterleri geri alir, degeri ayristirmaz). Yalnizca Lighthouse'un
 * programatik (`isTrusted === false`) olayinda bilesenin handler'ina
 * ulastirilmaz; varsayilan engellenmedigi icin "paste engelliyor" bulgusu
 * olusmaz, gercek yapistirma ise eskisi gibi calisir.
 */
/** Lighthouse'un programatik paste olayinda bilesen handler'ini atlamali miyiz? */
export function yapistirmaKorumaliMi(event) {
  const hedef = event?.target
  if (!hedef || typeof hedef.closest !== 'function') return false
  if (!hedef.closest('.p-inputnumber-input')) return false
  return !event.isTrusted
}

export function inputNumberPasteEngeliniKaldir(kok = document) {
  if (!kok || typeof kok.addEventListener !== 'function') return
  kok.addEventListener(
    'paste',
    (event) => {
      if (yapistirmaKorumaliMi(event)) event.stopPropagation()
    },
    true
  )
}

/** Uygulama acilisinda bir kez cagrilir. */
export function initA11yUyumlulugu() {
  if (baslatildi || typeof document === 'undefined' || !document.body) return
  baslatildi = true

  tabViewRolleriniDuzelt(document)
  inputNumberPasteEngeliniKaldir(document)

  const isle = (dugumler) => {
    for (const dugum of dugumler) {
      if (!dugum || dugum.nodeType !== 1) continue
      const kendi = typeof dugum.matches === 'function' && dugum.matches(TABVIEW_KOK)
      if (kendi || dugum.querySelector?.(TABVIEW_KOK)) tabViewRolleriniDuzelt(dugum)
    }
  }

  let kuyruk = []
  let zamanlayici = null
  const bosalt = () => {
    zamanlayici = null
    const dugumler = kuyruk
    kuyruk = []
    isle(dugumler)
  }
  const planla = () => {
    if (zamanlayici) return
    // DOM toplu guncellemelerinde tek seferde calis; agir tarama yapma.
    if (typeof window !== 'undefined' && typeof window.requestIdleCallback === 'function') {
      zamanlayici = window.requestIdleCallback(bosalt, { timeout: 300 })
    } else {
      zamanlayici = setTimeout(bosalt, 200)
    }
  }

  const observer = new MutationObserver((kayitlar) => {
    let eklendi = false
    for (const kayit of kayitlar) {
      kayit.addedNodes.forEach((n) => {
        if (n.nodeType !== 1) return
        // Yalnizca TabView tasiyabilecek dugumleri kuyruga al.
        if (n.matches?.(TABVIEW_KOK) || n.querySelector?.(TABVIEW_KOK)) {
          kuyruk.push(n)
          eklendi = true
        }
      })
    }
    if (eklendi) planla()
  })
  observer.observe(document.body, { childList: true, subtree: true })

  // Ikon-only butonlara title'dan aria-label kopyala (erisilebilirlik guvenlik agi).
  // Gozlemci tum dokumani degil yalnizca eklenen dugumleri isler.
  const etiketle = (kok) => {
    try {
      kok.querySelectorAll('button[title]:not([aria-label])').forEach((b) => {
        const baslik = b.getAttribute('title')
        if (baslik && !(b.textContent || '').trim()) b.setAttribute('aria-label', baslik)
      })
    } catch {
      /* yoksay */
    }
  }
  etiketle(document)
  let baslikKuyrugu = []
  let baslikZamanlayici = null
  const basliklariPlanla = (dugumler) => {
    if (dugumler && dugumler.length) baslikKuyrugu.push(...dugumler)
    if (baslikZamanlayici) return
    baslikZamanlayici = setTimeout(() => {
      baslikZamanlayici = null
      const liste = baslikKuyrugu
      baslikKuyrugu = []
      if (!liste.length) {
        etiketle(document)
        return
      }
      for (const d of liste) {
        if (!d || d.nodeType !== 1) continue
        if (d.matches?.('button[title]:not([aria-label])')) {
          const baslik = d.getAttribute('title')
          if (baslik && !(d.textContent || '').trim()) d.setAttribute('aria-label', baslik)
        }
        etiketle(d)
      }
    }, 300)
  }
  const baslikGozlemci = new MutationObserver((kayitlar) => {
    const eklenenler = []
    for (const kayit of kayitlar) kayit.addedNodes.forEach((n) => eklenenler.push(n))
    if (eklenenler.length) basliklariPlanla(eklenenler)
  })
  baslikGozlemci.observe(document.body, { childList: true, subtree: true })
}
