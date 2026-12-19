import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'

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
  const wrapper = mount(SubeSecici, { global: { plugins: [pinia, i18n] } })
  await flushPromises()
  return { wrapper, store }
}

describe('SubeSecici', () => {
  beforeEach(() => {
    localStorage.clear()
    subeBasligiSifirla()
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
    const secenekler = wrapper.findAll('option').map((o) => o.text())
    expect(secenekler).toEqual(['Tüm Şubeler', 'Merkez', 'Depo'])
    expect(wrapper.find('select').element.value).toBe('TUMU')

    await wrapper.find('select').setValue('3')
    expect(store.aktifSubeId).toBe(3)
    expect(store.tumSubeler).toBe(false)
    expect(subeBasligiOku()).toBe('3')

    await wrapper.find('select').setValue('TUMU')
    expect(store.tumSubeler).toBe(true)
    expect(subeBasligiOku()).toBeNull()
  })

  it('tek subeli kisitli kullanicida gizlenir', async () => {
    const { wrapper } = await kur({
      kullanici: { id: 7, role: 'USER', subeIds: [2], varsayilanSubeId: 2, tumSubeler: false },
      subeler: [{ id: 2, ad: 'Merkez', aktif: true }],
      aktifSubeId: 2,
      tumSubeler: false
    })
    expect(wrapper.find('.sube-secici').exists()).toBe(false)
  })

  it('kisitli kullanici Tum Subeler secenegi gormez', async () => {
    const { wrapper } = await kur({
      kullanici: { id: 7, role: 'USER', subeIds: [2, 3], varsayilanSubeId: 3, tumSubeler: false },
      subeler: [{ id: 2, ad: 'Merkez', aktif: true }, { id: 3, ad: 'Depo', aktif: true }],
      aktifSubeId: 3,
      tumSubeler: false
    })
    const secenekler = wrapper.findAll('option').map((o) => o.text())
    expect(secenekler).toEqual(['Merkez', 'Depo'])
    expect(wrapper.find('select').element.value).toBe('3')
  })
})
