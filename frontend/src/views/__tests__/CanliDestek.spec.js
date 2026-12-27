import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  canliDestekAPI: {
    oturumBaslat: vi.fn(),
    oturumDurum: vi.fn(),
    publicMesajGonder: vi.fn()
  }
}))

vi.mock('../../api/index.js', () => api)
vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal()
  return { ...actual, useRoute: () => ({ query: { key: 'wk-1' }, params: {} }) }
})

import CanliDestek from '../CanliDestek.vue'

const kur = async () => {
  const wrapper = mount(CanliDestek, {
    global: {
      plugins: [PrimeVue, i18n],
      stubs: { teleport: true }
    }
  })
  await flushPromises()
  return wrapper
}

describe('CanliDestek (public sohbet penceresi)', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    try {
      sessionStorage.clear()
    } catch {
      /* yoksay */
    }
    api.canliDestekAPI.oturumBaslat.mockResolvedValue({ data: { token: 't-1', durum: 'AKTIF' } })
    api.canliDestekAPI.oturumDurum.mockResolvedValue({
      data: {
        durum: 'AKTIF',
        mesajlar: [
          { id: 1, gonderen: 'SISTEM', gonderenAd: 'Sistem', icerik: 'Hos geldiniz.', olusturmaTarihi: '2026-12-01T12:00:00' }
        ]
      }
    })
    api.canliDestekAPI.publicMesajGonder.mockResolvedValue({
      data: {
        durum: 'AKTIF',
        mesajlar: [
          { id: 1, gonderen: 'SISTEM', gonderenAd: 'Sistem', icerik: 'Hos geldiniz.', olusturmaTarihi: '2026-12-01T12:00:00' },
          { id: 2, gonderen: 'ZIYARETCI', gonderenAd: 'Ali', icerik: 'Merhaba', olusturmaTarihi: '2026-12-01T12:01:00' },
          { id: 3, gonderen: 'AJAN', gonderenAd: 'Temsilci', icerik: 'Buyurun.', olusturmaTarihi: '2026-12-01T12:01:30' }
        ]
      }
    })
  })

  afterEach(() => {
    vi.clearAllTimers()
  })

  it('form dogrulamasi yapar, sohbeti baslatir ve mesaj gonderir', async () => {
    const w = await kur()
    expect(w.find('[data-test="cd-form"]').exists()).toBe(true)

    await w.get('[data-test="cd-form"]').trigger('submit')
    await flushPromises()
    expect(api.canliDestekAPI.oturumBaslat).not.toHaveBeenCalled()
    expect(w.find('[data-test="cd-kvkk-hata"]').exists()).toBe(true)

    await w.get('[data-test="cd-ad"]').setValue('Ali Veli')
    await w.get('[data-test="cd-eposta"]').setValue('ali@ornek.com')
    await w.get('[data-test="cd-kvkk"]').setValue(true)
    await w.get('[data-test="cd-form"]').trigger('submit')
    await flushPromises()

    expect(api.canliDestekAPI.oturumBaslat).toHaveBeenCalledWith({
      widgetKey: 'wk-1',
      ad: 'Ali Veli',
      eposta: 'ali@ornek.com',
      kvkkOnay: true
    })
    expect(api.canliDestekAPI.oturumDurum).toHaveBeenCalledWith('t-1')
    expect(w.find('[data-test="cd-mesajlar"]').text()).toContain('Hos geldiniz.')

    await w.get('[data-test="cd-mesaj"]').setValue('Merhaba')
    await w.get('[data-test="cd-gonder-form"]').trigger('submit')
    await flushPromises()
    expect(api.canliDestekAPI.publicMesajGonder).toHaveBeenCalledWith('t-1', 'Merhaba')
    expect(w.find('[data-test="cd-mesajlar"]').text()).toContain('Buyurun.')
    w.unmount()
  })

  it('gecersiz widget anahtarinda form hatasi gosterir', async () => {
    api.canliDestekAPI.oturumBaslat.mockRejectedValueOnce({ response: { status: 400, data: {} } })
    const w = await kur()
    await w.get('[data-test="cd-ad"]').setValue('Ali Veli')
    await w.get('[data-test="cd-eposta"]').setValue('ali@ornek.com')
    await w.get('[data-test="cd-kvkk"]').setValue(true)
    await w.get('[data-test="cd-form"]').trigger('submit')
    await flushPromises()
    expect(w.find('[data-test="cd-form-hata"]').exists()).toBe(true)
    expect(w.find('[data-test="cd-form"]').exists()).toBe(true)
    w.unmount()
  })
})
