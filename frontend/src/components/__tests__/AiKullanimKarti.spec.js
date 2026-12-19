import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'

const aiKullanim = vi.hoisted(() => vi.fn())
vi.mock('../../api/index.js', () => ({ raporAPI: { aiKullanim } }))

import AiKullanimKarti from '../AiKullanimKarti.vue'

const PanelKartStub = {
  props: ['baslik', 'altBaslik', 'ikon', 'yukleniyor'],
  template: '<section class="panel"><h2>{{ baslik }}</h2><slot name="ust" /><slot /></section>'
}
const ButtonStub = {
  props: ['label', 'icon', 'loading'],
  emits: ['click'],
  template: '<button @click="$emit(\'click\')">{{ label }}</button>'
}

describe('AiKullanimKarti', () => {
  beforeEach(() => {
    aiKullanim.mockReset()
  })

  it('gunluk/aylik AI kullanimini ve butce oranini gosterir', async () => {
    aiKullanim.mockResolvedValue({
      data: {
        gunlukKullanim: 12,
        gunlukLimit: 50,
        aylikMaliyet: 42.5,
        aylikButce: 50,
        butceKullanimOrani: 0.85,
        kalanButce: 7.5,
        limitAsildi: false,
        sonKullanim: '2026-12-19T10:15:00'
      }
    })
    const w = mount(AiKullanimKarti, {
      global: { plugins: [i18n], stubs: { PanelKart: PanelKartStub, Button: ButtonStub } }
    })
    await flushPromises()

    expect(w.find('[data-test="ai-gunluk"]').text()).toBe('12 / 50')
    expect(w.find('[data-test="ai-maliyet"]').text()).toContain('42,50')
    expect(w.find('[data-test="ai-kalan"]').text()).toContain('7,50')
    expect(w.find('[data-test="ai-oran"]').text()).toBe('%85')
    expect(w.find('[data-test="ai-butce-uyari"]').exists()).toBe(true)
    expect(w.find('[data-test="ai-limit-uyari"]').exists()).toBe(false)
  })

  it('limit asilinca uyari ve tehlike rengi gosterir', async () => {
    aiKullanim.mockResolvedValue({
      data: {
        gunlukKullanim: 50,
        gunlukLimit: 50,
        aylikMaliyet: 50,
        aylikButce: 50,
        butceKullanimOrani: 1,
        kalanButce: 0,
        limitAsildi: true,
        sonKullanim: null
      }
    })
    const w = mount(AiKullanimKarti, {
      global: { plugins: [i18n], stubs: { PanelKart: PanelKartStub, Button: ButtonStub } }
    })
    await flushPromises()

    expect(w.find('[data-test="ai-oran"]').text()).toBe('%100')
    expect(w.find('[data-test="ai-limit-uyari"]').exists()).toBe(true)
    expect(w.find('.ai-kullanim-bar-dolgu').classes()).toContain('tehlike')
  })

  it('istek basarisiz olursa hata ve yeniden dene gosterir', async () => {
    aiKullanim.mockRejectedValue(new Error('ag'))
    const w = mount(AiKullanimKarti, {
      global: { plugins: [i18n], stubs: { PanelKart: PanelKartStub, Button: ButtonStub } }
    })
    await flushPromises()

    expect(w.find('.ai-kullanim-hata').text()).toContain(i18n.global.t('aiKullanim.yuklenemedi'))
  })
})
