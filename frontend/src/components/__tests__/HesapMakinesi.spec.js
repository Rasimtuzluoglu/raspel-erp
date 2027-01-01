import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import i18n from '../../i18n.js'
import HesapMakinesi from '../HesapMakinesi.vue'

const KONUM_ANAHTARI = 'raspel_hesap_makinesi_konum'

const monteEt = (props = {}) =>
  mount(HesapMakinesi, {
    props: { visible: true, ...props },
    attachTo: document.body,
    global: { plugins: [i18n] }
  })

const panel = () => document.querySelector('[data-test="hesap-makinesi"]')
const baslik = () => document.querySelector('.calc-baslik')
const sonuc = () => document.querySelector('[data-test="hm-sonuc"]').textContent.trim()

const tusaBas = (hedef, key) => {
  const olay = new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true })
  hedef.dispatchEvent(olay)
  return olay
}

describe('HesapMakinesi (non-modal yuzduzen panel)', () => {
  let wrapper

  beforeEach(() => {
    localStorage.clear()
    Object.defineProperty(window, 'innerWidth', { configurable: true, writable: true, value: 1024 })
    Object.defineProperty(window, 'innerHeight', { configurable: true, writable: true, value: 768 })
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = null
    document.body.innerHTML = ''
    localStorage.clear()
  })

  it('modal dialog/mask/overlay olusturmaz; role=dialog non-modal panel render eder', async () => {
    wrapper = monteEt()
    await nextTick()
    expect(document.querySelector('.p-dialog-mask')).toBeNull()
    expect(document.querySelector('.p-dialog')).toBeNull()
    expect(document.querySelector('[data-test="hesap-makinesi"]')).not.toBeNull()
    const p = panel()
    expect(p.getAttribute('role')).toBe('dialog')
    expect(p.getAttribute('aria-modal')).toBe('false')
    expect(p.getAttribute('aria-label')).toBe(i18n.global.t('nav.hesapMakinesi'))
    expect(p.classList.contains('hesap-makinesi')).toBe(true)
    // Gorunur oldugunda odak panelde olur ki ilk tuslar dogru yere gitsin.
    expect(document.activeElement).toBe(p)
  })

  it('visible=false iken hicbir sey render etmez', async () => {
    wrapper = monteEt({ visible: false })
    await nextTick()
    expect(panel()).toBeNull()
    expect(document.querySelector('.p-dialog-mask')).toBeNull()
  })

  it('arka plandaki input odaktayken rakam/operator/Backspace/Enter tuslarina mudahale etmez', async () => {
    wrapper = monteEt()
    await nextTick()
    const input = document.createElement('input')
    document.body.appendChild(input)
    input.focus()
    expect(document.activeElement).toBe(input)

    for (const key of ['5', '+', 'Backspace', 'Enter', 'C', '%']) {
      const olay = tusaBas(input, key)
      expect(olay.defaultPrevented).toBe(false)
      expect(olay.cancelable && olay.defaultPrevented).toBe(false)
    }
    // Panel klavye dinleyicisi document seviyesinde degil; arka plan tuslari
    // makineyi degistirmez.
    await nextTick()
    expect(sonuc()).toBe('0')
    expect(input.value).toBe('')
  })

  it('panel odakliyken klavye ile sayi girisi, dort islem, yuzde, C/CE ve Enter calisir', async () => {
    wrapper = monteEt()
    await nextTick()
    for (const key of ['7', '+', '5', 'Enter']) tusaBas(panel(), key)
    await nextTick()
    expect(sonuc()).toBe('12')
    expect(document.querySelector('.calc-gecmis').textContent).toContain('7 + 5 =')

    // Yeni hesaplama: C temizler, CE son hane siler.
    tusaBas(panel(), 'c')
    await nextTick()
    expect(sonuc()).toBe('0')
    for (const key of ['1', '2', '3']) tusaBas(panel(), key)
    await nextTick()
    expect(sonuc()).toBe('123')
    tusaBas(panel(), 'Backspace')
    await nextTick()
    expect(sonuc()).toBe('12')
    tusaBas(panel(), 'C')
    await nextTick()
    expect(sonuc()).toBe('0')

    // Yuzde ve ondalik.
    for (const key of ['5', '0', '%']) tusaBas(panel(), key)
    await nextTick()
    expect(sonuc()).toBe('0.5')
    tusaBas(panel(), 'C')

    // Klavye tusu islenince global kisayollara sizmamali.
    const islenen = tusaBas(panel(), '9')
    await nextTick()
    expect(islenen.defaultPrevented).toBe(true)
    expect(sonuc()).toBe('9')
  })

  it('Escape yalnizca panel odakliyken kapatir; arka plandaki Escape kapatmaz', async () => {
    wrapper = monteEt()
    await nextTick()

    const input = document.createElement('input')
    document.body.appendChild(input)
    input.focus()
    tusaBas(input, 'Escape')
    expect(wrapper.emitted('update:visible')).toBeFalsy()

    panel().focus()
    tusaBas(panel(), 'Escape')
    expect(wrapper.emitted('update:visible')).toEqual([[false]])
  })

  it('kapatma ve kopyala butonlari erisilebilir isimlere sahip ve dogru calisir', async () => {
    wrapper = monteEt()
    await nextTick()
    for (const key of ['4', '2']) tusaBas(panel(), key)

    const kopyala = document.querySelector('[data-test="hm-kopyala"]')
    expect(kopyala.getAttribute('aria-label')).toBe(i18n.global.t('common.copy'))
    const yazma = vi.spyOn(navigator.clipboard, 'writeText')
    kopyala.click()
    await nextTick()
    expect(yazma).toHaveBeenCalledWith('42')
    yazma.mockRestore()

    const kapat = document.querySelector('[data-test="hm-kapat"]')
    expect(kapat.getAttribute('aria-label')).toBe(i18n.global.t('common.close'))
    kapat.click()
    expect(wrapper.emitted('update:visible')).toEqual([[false]])
  })

  it('fare/tikla ile hesap makinesi butonlari ayni islem mantigini korur', async () => {
    wrapper = monteEt()
    await nextTick()
    document.querySelector('[data-test="hm-8"]').click()
    document.querySelector('[data-test="hm-carp"]').click()
    document.querySelector('[data-test="hm-6"]').click()
    document.querySelector('[data-test="hm-esittir"]').click()
    await nextTick()
    expect(sonuc()).toBe('48')
    // Sonuc sonrasi yeni sayi beklenir; CE gostergeyi sifirlar (mevcut davranis).
    document.querySelector('[data-test="hm-ce"]').click()
    await nextTick()
    expect(sonuc()).toBe('0')
  })

  it('baslangicta sag alt kosede, viewport icinde konumlanir', async () => {
    wrapper = monteEt()
    await nextTick()
    await nextTick()
    const p = panel()
    expect(p.style.left).toBe('688px')
    expect(p.style.top).toBe('332px')
  })

  it('basliktan surukleme konumu gunceller, viewport disina tasmaz ve localStorage yazar', async () => {
    wrapper = monteEt()
    await nextTick()
    await nextTick()
    const p = panel()

    const baslangic = new MouseEvent('pointerdown', {
      bubbles: true,
      cancelable: true,
      button: 0,
      clientX: 700,
      clientY: 340
    })
    baslik().dispatchEvent(baslangic)
    window.dispatchEvent(new MouseEvent('pointermove', { clientX: 600, clientY: 300 }))
    await nextTick()
    expect(p.style.left).toBe('588px')
    expect(p.style.top).toBe('292px')

    // Cok sola/yukari: kenar boslugunda kalir.
    window.dispatchEvent(new MouseEvent('pointermove', { clientX: -5000, clientY: -5000 }))
    await nextTick()
    expect(p.style.left).toBe('16px')
    expect(p.style.top).toBe('16px')

    // Cok saga/asagi: panel genislik/yuksekligi kadar iceride kalir.
    window.dispatchEvent(new MouseEvent('pointermove', { clientX: 5000, clientY: 5000 }))
    await nextTick()
    expect(p.style.left).toBe('688px')
    expect(p.style.top).toBe('332px')

    window.dispatchEvent(new MouseEvent('pointerup', { clientX: 5000, clientY: 5000 }))
    expect(JSON.parse(localStorage.getItem(KONUM_ANAHTARI))).toEqual({ x: 688, y: 332 })
  })

  it('pencere yeniden boyutlaninca panel gorunur alanda kalir', async () => {
    wrapper = monteEt()
    await nextTick()
    await nextTick()
    const p = panel()
    expect(p.style.left).toBe('688px')
    expect(p.style.top).toBe('332px')

    Object.defineProperty(window, 'innerWidth', { configurable: true, writable: true, value: 400 })
    Object.defineProperty(window, 'innerHeight', { configurable: true, writable: true, value: 500 })
    window.dispatchEvent(new Event('resize'))
    await nextTick()

    // 400 - 320 - 16 = 64 ; 500 - 420 - 16 = 64
    expect(p.style.left).toBe('64px')
    expect(p.style.top).toBe('64px')
  })

  it('bozuk localStorage degeri mount hatasi olusturmaz', async () => {
    localStorage.setItem(KONUM_ANAHTARI, '{bozuk-json')
    wrapper = monteEt()
    await nextTick()
    await nextTick()
    expect(panel()).not.toBeNull()
    expect(panel().style.left).toBe('688px')
    expect(panel().style.top).toBe('332px')
  })

  it('kayitli gecerli konumu yukler ve viewport icine sinirlar', async () => {
    localStorage.setItem(KONUM_ANAHTARI, JSON.stringify({ x: 99999, y: -50 }))
    wrapper = monteEt()
    await nextTick()
    await nextTick()
    expect(panel().style.left).toBe('688px')
    expect(panel().style.top).toBe('16px')
  })
})
