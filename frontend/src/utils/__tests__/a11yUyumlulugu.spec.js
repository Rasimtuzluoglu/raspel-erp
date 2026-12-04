import { describe, it, expect, beforeEach, afterEach } from 'vitest'
import {
  tabViewRolleriniDuzelt,
  inputNumberPasteEngeliniKaldir,
  yapistirmaKorumaliMi
} from '../a11yUyumlulugu.js'

/** PrimeVue 4 TabView kok/UL/LI yapisini taklit eder. */
function tabViewOlustur() {
  const kok = document.createElement('div')
  kok.className = 'p-tabview p-component'
  kok.setAttribute('role', 'tablist')
  kok.innerHTML = `
    <div class="p-tabview-tablist-container">
      <div class="p-tabview-tablist-scroll-container">
        <ul class="p-tabview-tablist">
          <li class="p-tabview-tablist-item p-tabview-tablist-item-active">
            <a role="tab" aria-selected="true">Bir</a>
          </li>
          <li class="p-tabview-tablist-item"><a role="tab" aria-selected="false">Iki</a></li>
          <li class="p-tabview-ink-bar"></li>
        </ul>
      </div>
    </div>
    <div class="p-tabview-panels">
      <div class="p-tabview-panel" role="tabpanel">Panel</div>
    </div>
  `
  document.body.appendChild(kok)
  return kok
}

describe('tabViewRolleriniDuzelt', () => {
  afterEach(() => {
    document.body.innerHTML = ''
  })

  it('koku presentation, UL\'yi tablist, LI\'leri presentation yapar', () => {
    const kok = tabViewOlustur()
    tabViewRolleriniDuzelt(document)

    expect(kok.getAttribute('role')).toBe('presentation')
    const liste = kok.querySelector('.p-tabview-tablist')
    expect(liste.getAttribute('role')).toBe('tablist')
    const ogeler = [...liste.querySelectorAll(':scope > .p-tabview-tablist-item')]
    expect(ogeler).toHaveLength(2)
    for (const oge of ogeler) expect(oge.getAttribute('role')).toBe('presentation')
    // Tablar tablist'in torunu olarak kalir; rol degismez.
    expect(liste.querySelector('a[role="tab"]')).not.toBeNull()
  })

  it('tabpanel kokun dogrudan altinda kalir (role sahibi kok artik tablist degil)', () => {
    const kok = tabViewOlustur()
    tabViewRolleriniDuzelt(document)
    expect(kok.querySelector('[role="tablist"]')).toBe(kok.querySelector('.p-tabview-tablist'))
    expect(kok.querySelector('[role="tabpanel"]')).not.toBeNull()
  })

  it('idempotent: iki kez cagirmak rolleri bozmaz', () => {
    const kok = tabViewOlustur()
    tabViewRolleriniDuzelt(document)
    tabViewRolleriniDuzelt(document)
    expect(kok.getAttribute('role')).toBe('presentation')
    expect(kok.querySelector('.p-tabview-tablist').getAttribute('role')).toBe('tablist')
    expect(document.querySelectorAll('[role="tablist"]')).toHaveLength(1)
  })

  it('verilen alt kok icinde de calisir (mutation ile eklenen parca)', () => {
    const disKapsam = document.createElement('div')
    document.body.appendChild(disKapsam)
    const kok = tabViewOlustur()
    disKapsam.appendChild(kok)
    tabViewRolleriniDuzelt(kok)
    expect(kok.getAttribute('role')).toBe('presentation')
  })

  it('TabView yoksa hata vermez', () => {
    expect(() => tabViewRolleriniDuzelt(document)).not.toThrow()
  })
})

describe('inputNumberPasteEngeliniKaldir', () => {
  let kapsam
  beforeEach(() => {
    kapsam = document.createElement('div')
    document.body.appendChild(kapsam)
  })
  afterEach(() => {
    document.body.innerHTML = ''
  })

  it('programatik paste olayini bilesene ulastirmaz, varsayilani engellemez', () => {
    inputNumberPasteEngeliniKaldir(kapsam)

    const input = document.createElement('input')
    input.className = 'p-inputtext p-inputnumber-input'
    kapsam.appendChild(input)

    // PrimeVue'nun InputNumber handler'i: her paste'te preventDefault eder.
    let bilesenCalisti = false
    input.addEventListener('paste', (event) => {
      bilesenCalisti = true
      event.preventDefault()
    })

    const olay = new Event('paste', { bubbles: true, cancelable: true })
    input.dispatchEvent(olay)

    expect(bilesenCalisti).toBe(false)
    expect(olay.defaultPrevented).toBe(false)
  })

  it('gercek (trusted) yapistirmada bilesenin kendi handler\'i calisir', () => {
    // jsdom'da isTrusted degistirilemez; karar fonksiyonu dogrudan test edilir.
    const input = document.createElement('input')
    input.className = 'p-inputtext p-inputnumber-input'
    kapsam.appendChild(input)

    expect(yapistirmaKorumaliMi({ target: input, isTrusted: true })).toBe(false)
    expect(yapistirmaKorumaliMi({ target: input, isTrusted: false })).toBe(true)
  })

  it('diger inputlarda paste akisi degismez', () => {
    inputNumberPasteEngeliniKaldir(kapsam)

    const input = document.createElement('input')
    input.className = 'p-inputtext'
    kapsam.appendChild(input)

    let calisti = false
    input.addEventListener('paste', (event) => {
      calisti = true
      event.preventDefault()
    })

    const olay = new Event('paste', { bubbles: true, cancelable: true })
    input.dispatchEvent(olay)

    expect(calisti).toBe(true)
    expect(olay.defaultPrevented).toBe(true)
  })

  it('InputNumber altindaki ikon/span hedeflerinde de korur', () => {
    inputNumberPasteEngeliniKaldir(kapsam)

    const sarmal = document.createElement('span')
    sarmal.className = 'p-inputnumber'
    const input = document.createElement('input')
    input.className = 'p-inputnumber-input'
    sarmal.appendChild(input)
    kapsam.appendChild(sarmal)

    let calisti = false
    input.addEventListener('paste', () => {
      calisti = true
    })
    const olay = new Event('paste', { bubbles: true, cancelable: true })
    input.dispatchEvent(olay)
    expect(calisti).toBe(false)
    expect(olay.defaultPrevented).toBe(false)
  })
})
