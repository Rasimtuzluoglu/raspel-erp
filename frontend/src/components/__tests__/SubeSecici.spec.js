import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'

vi.mock('../../api/index.js', () => ({
  subeAPI: { getAktif: vi.fn() },
  kullaniciAPI: { ben: vi.fn(), cikis: vi.fn(), sirketDegistir: vi.fn() },
  sirketAPI: { getById: vi.fn() },
  apiClient: { get: vi.fn(), post: vi.fn() }
}))

import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import { useSubeStore } from '../../stores/subeStore.js'
import { subeBasligiOku, subeBasligiSifirla } from '../../api/subeBaglami.js'
import SubeSecici from '../SubeSecici.vue'

const aciklar = []

const kur = async ({ kullanici, subeler, aktifSubeId, tumSubeler }) => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = kullanici
  auth.sirketId = 1
  const store = useSubeStore()
  store.subeler = subeler
  store.aktifSubeId = aktifSubeId
  store.tumSubeler = tumSubeler
  // yuklendi ref'i setup store'da ref oldugu icin store uzerinden atanabilir
  store.yuklendi = true
  const wrapper = mount(SubeSecici, {
    attachTo: document.body,
    global: { plugins: [pinia, i18n, PrimeVue] }
  })
  aciklar.push(wrapper)
  await flushPromises()
  return { wrapper, store }
}

const panelAc = async (wrapper) => {
  if (!wrapper.find('.p-select').exists()) return
  const vm = wrapper.findComponent({ name: 'Select' }).vm
  if (!vm.overlayVisible) {
    await wrapper.find('.p-select-label').trigger('click')
  }
  await nextTick()
  await flushPromises()
}

const secenekler = () =>
  [...document.querySelectorAll('.sube-secici-panel .p-select-option')]

const secenekMetinleri = () =>
  secenekler().map((el) => el.textContent.trim())

const secenekSec = async (metin) => {
  const hedef = secenekler().find((el) => el.textContent.trim() === metin)
  expect(hedef, `"${metin}" secenegi panelde bulunamadi`).toBeTruthy()
  hedef.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true }))
  await nextTick()
  await flushPromises()
}

describe('SubeSecici', () => {
  beforeEach(() => {
    localStorage.clear()
    subeBasligiSifirla()
  })

  afterEach(() => {
    while (aciklar.length) aciklar.pop().unmount()
    document.body.innerHTML = ''
  })

  it('ADMIN icin Tum Subeler secenegi ve subeleri listeler, degisince kapsam guncellenir', async () => {
    const { wrapper, store } = await kur({
      kullanici: { id: 1, role: 'ADMIN', subeIds: [] },
      subeler: [{ id: 2, ad: 'Merkez', aktif: true }, { id: 3, ad: 'Depo', aktif: true }],
      aktifSubeId: null,
      tumSubeler: true
    })
    expect(wrapper.find('.sube-secici').exists()).toBe(true)
    expect(wrapper.find('label').attributes('for')).toBe('sube-secici-select')

    const tetikleyici = wrapper.find('[role="combobox"]')
    expect(tetikleyici.attributes('id')).toBe('sube-secici-select')
    expect(tetikleyici.text()).toContain('Tüm Şubeler')

    await panelAc(wrapper)
    const panel = document.body.querySelector('.sube-secici-panel')
    expect(panel).not.toBeNull()
    expect(panel.classList.contains('sube-secici-panel--tumu')).toBe(true)
    // Teleport: panel sidebar/wrapper icinde degil, dogrudan body altinda.
    expect(wrapper.element.querySelector('.sube-secici-panel')).toBeNull()

    expect(secenekMetinleri()).toEqual(['Tüm Şubeler', 'Merkez', 'Depo'])
    expect(secenekler()[0].classList.contains('p-select-option-selected')).toBe(true)
    // Kaydirilabilir liste kapsayici klavyeyle odaklanabilir (axe) ve odak
    // tuzagi span'leri aria-hidden-focus ihlali uretmez.
    expect(panel.querySelector('.p-select-list-container').getAttribute('tabindex')).toBe('0')
    for (const gizli of panel.querySelectorAll('.p-hidden-focusable')) {
      expect(gizli.getAttribute('aria-hidden')).toBe('false')
    }

    await secenekSec('Depo')
    expect(store.aktifSubeId).toBe(3)
    expect(store.tumSubeler).toBe(false)
    expect(subeBasligiOku()).toBe('3')
    expect(wrapper.find('.sube-secici-ad').text()).toBe('Depo')

    await panelAc(wrapper)
    expect(secenekMetinleri()).toEqual(['Tüm Şubeler', 'Merkez', 'Depo'])
    expect(
      secenekler().find((el) => el.textContent.trim() === 'Depo')
        .classList.contains('p-select-option-selected')
    ).toBe(true)

    await secenekSec('Tüm Şubeler')
    expect(store.tumSubeler).toBe(true)
    expect(store.aktifSubeId).toBeNull()
    expect(subeBasligiOku()).toBeNull()
    expect(wrapper.find('.sube-secici-ad').text()).toBe('Tüm Şubeler')
  })

  it('tek subeli kisitli kullanicida gizlenir', async () => {
    const { wrapper } = await kur({
      kullanici: { id: 7, role: 'USER', subeIds: [2], varsayilanSubeId: 2, tumSubeler: false },
      subeler: [{ id: 2, ad: 'Merkez', aktif: true }],
      aktifSubeId: 2,
      tumSubeler: false
    })
    expect(wrapper.find('.sube-secici').exists()).toBe(false)
    expect(wrapper.find('.p-select').exists()).toBe(false)
  })

  it('kisitli kullanici Tum Subeler secenegi gormez', async () => {
    const { wrapper } = await kur({
      kullanici: { id: 7, role: 'USER', subeIds: [2, 3], varsayilanSubeId: 3, tumSubeler: false },
      subeler: [{ id: 2, ad: 'Merkez', aktif: true }, { id: 3, ad: 'Depo', aktif: true }],
      aktifSubeId: 3,
      tumSubeler: false
    })
    expect(wrapper.find('.sube-secici-ad').text()).toBe('Depo')

    await panelAc(wrapper)
    const panel = document.body.querySelector('.sube-secici-panel')
    expect(panel).not.toBeNull()
    expect(panel.classList.contains('sube-secici-panel--tumu')).toBe(false)
    expect(secenekMetinleri()).toEqual(['Merkez', 'Depo'])
    expect(
      secenekler().find((el) => el.textContent.trim() === 'Depo')
        .classList.contains('p-select-option-selected')
    ).toBe(true)
  })
})

describe('SubeSecici kaynak sozlesmesi', () => {
  const kaynak = readFileSync(
    join(process.cwd(), 'src', 'components', 'SubeSecici.vue'),
    'utf8'
  )

  it('native <select>/<option> kullanmaz, PrimeVue Select kullanir', () => {
    expect(kaynak).not.toMatch(/<select[\s>]/)
    expect(kaynak).not.toMatch(/<option[\s>]/)
    expect(kaynak).toMatch(/<Select[\s>]/)
    expect(kaynak).toMatch(/from 'primevue\/select'/)
    expect(kaynak).toMatch(/append-to="body"/)
    expect(kaynak).toMatch(/label-id="sube-secici-select"/)
    expect(kaynak).toMatch(/checkmark/)
  })

  it('panel ve secili secenek kurallari tema tokenlariyla tanimlidir', () => {
    const panelKurali = kaynak.match(
      /:global\(body \.sube-secici-panel\.p-select-overlay\)\s*\{([^}]*)\}/
    )
    expect(panelKurali).not.toBeNull()
    expect(panelKurali[1]).toMatch(/background:\s*var\(--bg-card\)/)
    expect(panelKurali[1]).toMatch(/border:\s*1px solid var\(--border\)/)
    expect(panelKurali[1]).toMatch(/border-radius:\s*var\(--radius-md\)/)
    expect(panelKurali[1]).toMatch(/box-shadow:\s*var\(--elev-2\)/)

    const seciliKurali = kaynak.match(
      /:global\(body \.sube-secici-panel \.p-select-option\.p-select-option-selected\)\s*\{([^}]*)\}/
    )
    expect(seciliKurali).not.toBeNull()
    expect(seciliKurali[1]).toMatch(/background:\s*var\(--accent-soft\)/)
    expect(seciliKurali[1]).toMatch(/color:\s*var\(--accent-text\)/)
    expect(kaynak).toMatch(/\.p-select-option-check-icon\)\s*\{[^}]*var\(--accent-text\)/)
    expect(kaynak).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
  })
})
