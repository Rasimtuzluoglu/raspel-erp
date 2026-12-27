import { describe, it, expect, vi, afterEach } from 'vitest'
import { defineComponent } from 'vue'
import { mount } from '@vue/test-utils'
import { useKisayollar } from '../useKisayollar.js'

/** useKisayollar'in window'a bagladigi sayfa kisayollarini mount ile kurar. */
const kur = (secenek) => {
  const Bilesen = defineComponent({
    setup() {
      useKisayollar(secenek)
      return () => null
    }
  })
  return mount(Bilesen)
}

const tus = (key, ek = {}) => {
  const olay = new KeyboardEvent('keydown', {
    key,
    bubbles: true,
    cancelable: true,
    ...ek
  })
  window.dispatchEvent(olay)
  return olay
}

afterEach(() => {
  document.body.innerHTML = ''
})

describe('useKisayollar — yeni sayfa kisayollari', () => {
  it('F4 cariOdak, F2/F3 urunOdak, Ctrl+Shift+Enter kaydetVeKes calistirir', () => {
    const cariOdak = vi.fn()
    const urunOdak = vi.fn()
    const kaydetVeKes = vi.fn()
    const w = kur({ cariOdak, urunOdak, kaydetVeKes })
    tus('F4')
    tus('F2')
    tus('F3')
    tus('Enter', { ctrlKey: true, shiftKey: true })
    expect(cariOdak).toHaveBeenCalledTimes(1)
    expect(urunOdak).toHaveBeenCalledTimes(2)
    expect(kaydetVeKes).toHaveBeenCalledTimes(1)
    w.unmount()
  })

  it('F2 icin urunOdak yoksa eski yeni davranisi korunur', () => {
    const yeni = vi.fn()
    const w = kur({ yeni })
    tus('F2')
    expect(yeni).toHaveBeenCalledTimes(1)
    w.unmount()
  })

  it('F2 icin urunOdak verilmisse yeni cagrilmaz (sayfa hedefi oncelikli)', () => {
    const yeni = vi.fn()
    const urunOdak = vi.fn()
    const w = kur({ yeni, urunOdak })
    tus('F2')
    expect(urunOdak).toHaveBeenCalledTimes(1)
    expect(yeni).not.toHaveBeenCalled()
    w.unmount()
  })

  it('girdi alanindayken de F4/F2/F3/Ctrl+Shift+Enter calisir', () => {
    const cariOdak = vi.fn()
    const urunOdak = vi.fn()
    const kaydetVeKes = vi.fn()
    const w = kur({ cariOdak, urunOdak, kaydetVeKes })
    const input = document.createElement('input')
    document.body.appendChild(input)
    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'F4', bubbles: true, cancelable: true }))
    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'F2', bubbles: true, cancelable: true }))
    input.dispatchEvent(
      new KeyboardEvent('keydown', {
        key: 'Enter',
        ctrlKey: true,
        shiftKey: true,
        bubbles: true,
        cancelable: true
      })
    )
    expect(cariOdak).toHaveBeenCalledTimes(1)
    expect(urunOdak).toHaveBeenCalledTimes(1)
    expect(kaydetVeKes).toHaveBeenCalledTimes(1)
    w.unmount()
  })

  it('Ctrl+K sayfa kisayolu degildir; global aramaya (QuickSearch) aittir', () => {
    const ara = vi.fn()
    const w = kur({ ara })
    const olay = tus('k', { ctrlKey: true })
    expect(ara).not.toHaveBeenCalled()
    expect(olay.defaultPrevented).toBe(false)
    w.unmount()
  })

  it('unmount olunca kaydedilen yeni kisayollar da kaldirilir', () => {
    const cariOdak = vi.fn()
    const urunOdak = vi.fn()
    const kaydetVeKes = vi.fn()
    const w = kur({ cariOdak, urunOdak, kaydetVeKes })
    w.unmount()
    tus('F4')
    tus('F2')
    tus('F3')
    tus('Enter', { ctrlKey: true, shiftKey: true })
    expect(cariOdak).not.toHaveBeenCalled()
    expect(urunOdak).not.toHaveBeenCalled()
    expect(kaydetVeKes).not.toHaveBeenCalled()
  })
})
