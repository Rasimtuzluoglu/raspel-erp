import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  destekAPI: {
    portalTalep: vi.fn(),
    portalMesajGonder: vi.fn()
  }
}))

vi.mock('../../api/index.js', () => api)
vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal()
  return { ...actual, useRoute: () => ({ params: { token: 'tok123' }, query: {} }) }
})

import DestekPortal from '../DestekPortal.vue'

const TALEP = {
  talepNo: 'DST-77',
  konu: 'Kargo gecikmesi',
  durum: 'ACIK',
  oncelik: 'YUKSEK',
  olusturmaTarihi: '2026-12-01T10:00:00',
  sonMesajTarihi: '2026-12-01T11:00:00'
}

const VERI = {
  talep: TALEP,
  mesajlar: [
    { id: 1, yon: 'AJAN', icerik: 'Merhaba, kontrol ediyoruz.', olusturmaTarihi: '2026-12-01T10:30:00' },
    { id: 2, yon: 'IC_NOT', icerik: 'gizli ic not', olusturmaTarihi: '2026-12-01T10:35:00' },
    { id: 3, yon: 'MUSTERI', icerik: 'Tesekkurler.', olusturmaTarihi: '2026-12-01T11:00:00' }
  ]
}

const kur = async () => {
  const wrapper = mount(DestekPortal, {
    global: {
      plugins: [PrimeVue, i18n],
      stubs: { teleport: true }
    }
  })
  await flushPromises()
  return wrapper
}

describe('DestekPortal (public musteri portali)', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.destekAPI.portalTalep.mockResolvedValue({ data: VERI })
    api.destekAPI.portalMesajGonder.mockResolvedValue({
      data: {
        talep: TALEP,
        mesajlar: [
          ...VERI.mesajlar,
          { id: 4, yon: 'MUSTERI', icerik: 'Ne zaman gelir?', olusturmaTarihi: '2026-12-01T11:05:00' }
        ]
      }
    })
  })

  it('talep bilgisini ve musteriye gorunen mesajlari gosterir, ic notu gizler', async () => {
    const w = await kur()
    expect(api.destekAPI.portalTalep).toHaveBeenCalledWith('tok123')
    expect(w.find('[data-test="destek-portal"]').text()).toContain('DST-77')
    expect(w.find('[data-test="destek-portal"]').text()).toContain('Kargo gecikmesi')
    const mesajlar = w.find('[data-test="portal-mesajlar"]')
    expect(mesajlar.text()).toContain('Merhaba, kontrol ediyoruz.')
    expect(mesajlar.text()).toContain('Tesekkurler.')
    expect(mesajlar.text()).not.toContain('gizli ic not')
    w.unmount()
  })

  it('bos yanit gondermez, dolu yaniti gonderir ve yeni mesaji listeler', async () => {
    const w = await kur()
    await w.get('[data-test="portal-yanit-form"]').trigger('submit')
    await flushPromises()
    expect(api.destekAPI.portalMesajGonder).not.toHaveBeenCalled()
    expect(w.find('[data-test="portal-yanit-hata"]').exists()).toBe(true)

    await w.get('[data-test="portal-yanit"]').setValue('Ne zaman gelir?')
    await w.get('[data-test="portal-yanit-form"]').trigger('submit')
    await flushPromises()
    expect(api.destekAPI.portalMesajGonder).toHaveBeenCalledWith('tok123', 'Ne zaman gelir?')
    expect(w.find('[data-test="portal-mesajlar"]').text()).toContain('Ne zaman gelir?')
    expect(w.find('[data-test="portal-yanit-basarili"]').exists()).toBe(true)
    w.unmount()
  })

  it('gecersiz token icin hata ekrani gosterir', async () => {
    api.destekAPI.portalTalep.mockRejectedValueOnce({ response: { status: 404, data: {} } })
    const w = await kur()
    expect(w.find('[data-test="portal-gecersiz"]').exists()).toBe(true)
    expect(w.find('[data-test="portal-yanit-form"]').exists()).toBe(false)
    w.unmount()
  })
})
