import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  crmZekaAPI: {
    anketPublic: vi.fn(),
    anketCevapla: vi.fn()
  }
}))
vi.mock('../../api/index.js', () => api)

import CrmAnketDoldur from '../CrmAnketDoldur.vue'

const kur = async (token = 'tok123') => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/anket/:token', name: 'CrmAnketDoldur', component: { template: '<div />' } }]
  })
  await router.push(`/anket/${token}`)
  await router.isReady()
  const wrapper = mount(CrmAnketDoldur, {
    global: {
      plugins: [PrimeVue, i18n, router]
    }
  })
  await flushPromises()
  return wrapper
}

const NPS_ANKET = {
  baslik: 'Genel Memnuniyet',
  aciklama: 'Kısa bir geri bildirim',
  tur: 'NPS',
  durum: 'AKTIF',
  zatenCevaplandi: false
}

describe('CrmAnketDoldur public sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.crmZekaAPI.anketPublic.mockResolvedValue({ data: { ...NPS_ANKET } })
    api.crmZekaAPI.anketCevapla.mockResolvedValue({ data: { basarili: true } })
  })

  it('NPS anketini yukler, puan zorunludur ve puan + yorumu gonderir', async () => {
    const w = await kur('tok123')
    expect(api.crmZekaAPI.anketPublic).toHaveBeenCalledWith('tok123')
    expect(w.text()).toContain('Genel Memnuniyet')
    expect(w.text()).toContain('Kısa bir geri bildirim')
    expect(w.findAll('.puan-buton')).toHaveLength(11)

    await w.get('[data-test="anket-form"]').trigger('submit')
    expect(api.crmZekaAPI.anketCevapla).not.toHaveBeenCalled()
    expect(w.get('[data-test="anket-hata"]').text()).toContain('Lütfen puan seçin')

    await w.get('[data-test="anket-puan-9"]').trigger('click')
    expect(w.get('[data-test="anket-puan-9"]').attributes('aria-pressed')).toBe('true')
    await w.get('[data-test="anket-yorum"]').setValue('Harika hizmet')
    await w.get('[data-test="anket-form"]').trigger('submit')
    await flushPromises()

    expect(api.crmZekaAPI.anketCevapla).toHaveBeenCalledWith('tok123', { puan: 9, yorum: 'Harika hizmet' })
    expect(w.find('[data-test="anket-tesekkur"]').exists()).toBe(true)
    expect(w.find('[data-test="anket-form"]').exists()).toBe(false)
  })

  it('CSAT anketinde 5 yildiz secenegi sunar ve gonderir', async () => {
    api.crmZekaAPI.anketPublic.mockResolvedValue({
      data: { ...NPS_ANKET, baslik: 'Hizmet Değerlendirme', tur: 'CSAT' }
    })
    const w = await kur('csat-token')
    expect(w.findAll('.csat-buton')).toHaveLength(5)
    await w.get('[data-test="anket-puan-5"]').trigger('click')
    await w.get('[data-test="anket-form"]').trigger('submit')
    await flushPromises()
    expect(api.crmZekaAPI.anketCevapla).toHaveBeenCalledWith('csat-token', { puan: 5, yorum: '' })
    expect(w.find('[data-test="anket-tesekkur"]').exists()).toBe(true)
  })

  it('zaten cevaplanmis anketi bilgi durumuyla gosterir', async () => {
    api.crmZekaAPI.anketPublic.mockResolvedValue({
      data: { ...NPS_ANKET, zatenCevaplandi: true }
    })
    const w = await kur()
    expect(w.find('[data-test="anket-zaten"]').exists()).toBe(true)
    expect(w.find('[data-test="anket-form"]').exists()).toBe(false)
  })

  it('gecersiz veya suresi dolmus token icin gecersiz ekrani gosterir', async () => {
    api.crmZekaAPI.anketPublic.mockResolvedValue({ data: { ...NPS_ANKET, durum: 'GECERSIZ' } })
    const w = await kur('eski')
    expect(w.find('[data-test="anket-gecersiz"]').exists()).toBe(true)

    api.crmZekaAPI.anketPublic.mockRejectedValueOnce({ response: { status: 404, data: { message: 'Bulunamadı' } } })
    const w2 = await kur('yok')
    expect(w2.find('[data-test="anket-gecersiz"]').exists()).toBe(true)
  })

  it('sunucu hatasinda yukleme hatasi ve tekrar dene gosterir', async () => {
    api.crmZekaAPI.anketPublic.mockRejectedValueOnce(new Error('ag'))
    const w = await kur()
    expect(w.find('[data-test="anket-yukleme-hatasi"]').exists()).toBe(true)
    await w.get('[data-test="anket-tekrar-dene"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.anketPublic).toHaveBeenCalledTimes(2)
    expect(w.find('[data-test="anket-form"]').exists()).toBe(true)
  })

  it('gonderim hatasinda sunucu mesajini gosterir ve formda kalir', async () => {
    api.crmZekaAPI.anketCevapla.mockRejectedValueOnce({
      response: { status: 400, data: { message: 'Bu anket zaten cevaplandı' } }
    })
    const w = await kur()
    await w.get('[data-test="anket-puan-7"]').trigger('click')
    await w.get('[data-test="anket-form"]').trigger('submit')
    await flushPromises()
    expect(w.get('[data-test="anket-hata"]').text()).toBe('Bu anket zaten cevaplandı')
    expect(w.find('[data-test="anket-form"]').exists()).toBe(true)
    expect(w.find('[data-test="anket-tesekkur"]').exists()).toBe(false)
  })
})
