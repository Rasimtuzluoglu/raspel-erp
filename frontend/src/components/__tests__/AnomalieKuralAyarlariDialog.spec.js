import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'
import AnomalieKuralAyarlariDialog from '../anomali/AnomalieKuralAyarlariDialog.vue'

const apiMocks = vi.hoisted(() => ({
  kuralAyarlari: vi.fn(),
  kuralAyarlariKaydet: vi.fn(),
  kuralAyarlariDryRun: vi.fn()
}))

vi.mock('../../api/index.js', () => ({
  anomaliAPI: {
    kuralAyarlari: apiMocks.kuralAyarlari,
    kuralAyarlariKaydet: apiMocks.kuralAyarlariKaydet,
    kuralAyarlariDryRun: apiMocks.kuralAyarlariDryRun
  }
}))

const t = (anahtar, parametreler) => i18n.global.t(anahtar, parametreler)

const DialogStub = {
  props: ['visible', 'header'],
  emits: ['update:visible'],
  template: '<div v-if="visible" role="dialog"><h2>{{ header }}</h2><slot /><slot name="footer" /></div>'
}

const ButtonStub = {
  props: ['label', 'disabled', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\')">{{ label }}<slot /></button>'
}

const globalAyarlar = {
  plugins: [i18n],
  stubs: { Dialog: DialogStub, Button: ButtonStub }
}

const ayar = () => ({
  yuksekTutarEsik: 500000,
  varsayilanYuksekTutarEsik: 500000
})

const dryRun = () => ({
  yuksekTutarEsik: 400000,
  mevcutEsik: 500000,
  yuksekTutarAdet: 3,
  toplamAdet: 8,
  ornekler: Array.from({ length: 5 }, (_, i) => ({
    id: `o${i + 1}`,
    baslik: `Örnek bulgu ${i + 1}`,
    kayitNo: `FTR-${i + 1}`,
    tutar: 450000 + i * 1000
  }))
})

const kur = async (props = {}) => {
  const wrapper = mount(AnomalieKuralAyarlariDialog, {
    global: globalAyarlar,
    props: { visible: true, ...props }
  })
  await flushPromises()
  return wrapper
}

describe('AnomalieKuralAyarlariDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    apiMocks.kuralAyarlari.mockResolvedValue({ data: ayar() })
    apiMocks.kuralAyarlariKaydet.mockResolvedValue({ data: ayar() })
    apiMocks.kuralAyarlariDryRun.mockResolvedValue({ data: dryRun() })
  })

  it('açılışta mevcut ve varsayılan eşiği yükler', async () => {
    const wrapper = await kur()

    expect(apiMocks.kuralAyarlari).toHaveBeenCalledTimes(1)
    expect(wrapper.get('[data-test="anomali-kural-mevcut"]').text()).toContain('500.000,00')
    expect(wrapper.get('[data-test="anomali-kural-varsayilan"]').text()).toContain('500.000,00')
    expect(wrapper.get('[data-test="anomali-esik-input"]').element.value).toBe('500000')
  })

  it('önizleme dry-run gövdesini gönderir ve sonucu gösterir', async () => {
    const wrapper = await kur()

    await wrapper.get('[data-test="anomali-esik-input"]').setValue('400000')
    await wrapper.get('[data-test="anomali-kural-onizle"]').trigger('click')
    await flushPromises()

    expect(apiMocks.kuralAyarlariDryRun).toHaveBeenCalledWith(400000)
    expect(wrapper.get('[data-test="anomali-kural-onizleme-sonuc"]').text())
      .toContain('3 yüksek tutar sinyali')
      .and.toContain('500.000,00')
    expect(wrapper.findAll('[data-test="anomali-kural-ornek"]')).toHaveLength(5)
    expect(wrapper.get('[data-test="anomali-kural-ornek"]').text())
      .toContain('Örnek bulgu 1')
      .and.toContain('FTR-1')
      .and.toContain('450.000,00')
  })

  it('kaydet PUT çağrısı yapar ve kaydedildi olaylarını yayar', async () => {
    const wrapper = await kur()

    await wrapper.get('[data-test="anomali-esik-input"]').setValue('450000')
    await wrapper.get('[data-test="anomali-kural-kaydet"]').trigger('click')
    await flushPromises()

    expect(apiMocks.kuralAyarlariKaydet).toHaveBeenCalledWith(450000)
    expect(wrapper.emitted('kaydedildi')).toHaveLength(1)
    expect(wrapper.emitted('update:visible')).toEqual([[false]])
  })

  it('sıfır veya boş eşikte butonları kapatır ve hata gösterir', async () => {
    const wrapper = await kur()
    const input = wrapper.get('[data-test="anomali-esik-input"]')

    await input.setValue('0')

    expect(wrapper.get('[data-test="anomali-kural-onizle"]').attributes('disabled')).toBeDefined()
    expect(wrapper.get('[data-test="anomali-kural-kaydet"]').attributes('disabled')).toBeDefined()
    expect(wrapper.get('[data-test="anomali-esik-hata"]').text()).toBe(t('anomaliler.kuralEsikGecersiz'))

    await input.setValue('')
    expect(wrapper.get('[data-test="anomali-kural-kaydet"]').attributes('disabled')).toBeDefined()
  })

  it('dry-run hatasında backend mesajını gösterir', async () => {
    apiMocks.kuralAyarlariDryRun.mockRejectedValueOnce({
      response: { data: { message: 'Eşik çok büyük' } }
    })
    const wrapper = await kur()

    await wrapper.get('[data-test="anomali-esik-input"]').setValue('400000')
    await wrapper.get('[data-test="anomali-kural-onizle"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-test="anomali-kural-hata"]').text()).toContain('Eşik çok büyük')
  })

  it('ayar yüklenemezse hata ve tekrar dene gösterir', async () => {
    apiMocks.kuralAyarlari.mockRejectedValueOnce({
      response: { data: { message: 'Ayar okunamadı' } }
    })
    const wrapper = await kur()

    expect(wrapper.get('[role="alert"]').text()).toContain('Ayar okunamadı')
    expect(wrapper.text()).toContain(t('common.tekrarDene'))
  })
})
