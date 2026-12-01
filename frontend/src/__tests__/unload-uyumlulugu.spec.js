import { describe, it, expect, vi, afterEach } from 'vitest'
import { unloadDinleyicileriniKapat } from '../utils/unloadUyumlulugu.js'

const GERCEK_EKLE = window.addEventListener

afterEach(() => {
  window.addEventListener = GERCEK_EKLE
  delete window.__raspelUnloadYamasi
})

describe('unloadUyumlulugu', () => {
  it('yalnız unload kaydını yutar, diğer olayları geçirir', () => {
    const cagrilar = []
    window.addEventListener = vi.fn((tur) => cagrilar.push(tur))
    delete window.__raspelUnloadYamasi

    unloadDinleyicileriniKapat()
    window.addEventListener('unload', () => {})
    window.addEventListener('pagehide', () => {})

    expect(cagrilar).toEqual(['pagehide'])
    expect(window.__raspelUnloadYamasi).toBe(true)
  })

  it('ikinci çağrıda yeniden yamalamaz', () => {
    delete window.__raspelUnloadYamasi
    unloadDinleyicileriniKapat()
    const yamali = window.addEventListener

    unloadDinleyicileriniKapat()

    expect(window.addEventListener).toBe(yamali)
  })
})
