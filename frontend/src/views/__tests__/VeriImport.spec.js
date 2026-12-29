import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import trVeriImport from '../../locales/tr/veriImport.json'

const api = vi.hoisted(() => ({
  importAPI: {
    stok: vi.fn(),
    cari: vi.fn(),
    alisFatura: vi.fn(),
    hareket: vi.fn()
  }
}))
const toastBildirim = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))
const toast = vi.hoisted(() => ({ add: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toastBildirim }))
vi.mock('primevue/usetoast', () => ({ useToast: () => toast }))

import VeriImport from '../VeriImport.vue'

const CardStub = { template: '<div class="card-stub"><slot name="title" /><slot name="content" /></div>' }
const ButtonStub = {
  props: ['label', 'icon', 'loading', 'disabled'],
  emits: ['click'],
  template:
    '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\')">{{ label }}</button>'
}
const MessageStub = { template: '<div class="message-stub"><slot /></div>' }
const PageHeaderStub = { template: '<div class="page-header-stub" />' }

const kur = () => {
  i18n.global.locale.value = 'tr'
  i18n.global.mergeLocaleMessage('tr', trVeriImport)
  return mount(VeriImport, {
    global: {
      plugins: [PrimeVue, i18n],
      stubs: {
        PageHeader: PageHeaderStub,
        Card: CardStub,
        Button: ButtonStub,
        Message: MessageStub,
        teleport: true
      }
    }
  })
}

const dosyaSec = async (w, ad = 'raspel_stok.csv', boyut = 50790) => {
  const input = w.find('input[type="file"]')
  const file = new File(['x'.repeat(boyut)], ad, { type: 'text/csv' })
  Object.defineProperty(input.element, 'files', { value: [file], configurable: true })
  await input.trigger('change')
}

describe('Veri Import sayfasi', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.importAPI.stok.mockResolvedValue({ data: { basarili: 1, hatalar: [], mesaj: 'Tamam' } })
  })

  it('dosya secilince ad ve okunur boyut gosterilir', async () => {
    const w = kur()
    expect(w.text()).toContain('CSV dosyasını seçin')
    await dosyaSec(w)
    expect(w.text()).toContain('raspel_stok.csv · 49,6 KB')
    expect(w.find('button').exists()).toBe(true)
    w.unmount()
  })

  it('Aktar tiklaninca importAPI.stok bir kez cagrilir', async () => {
    const w = kur()
    await dosyaSec(w)
    await w.get('button').trigger('click')
    await flushPromises()
    expect(api.importAPI.stok).toHaveBeenCalledTimes(1)
    w.unmount()
  })

  it('yuklenirken ikinci tiklama ikinci istek atmaz', async () => {
    let coz
    api.importAPI.stok.mockImplementation(
      () =>
        new Promise((r) => {
          coz = r
        })
    )
    const w = kur()
    await dosyaSec(w)
    const btn = w.get('button')
    await btn.trigger('click')
    expect(w.text()).toContain('Aktarılıyor...')
    expect(w.text()).toContain('lütfen sayfayı kapatmayın')
    await btn.trigger('click')
    expect(api.importAPI.stok).toHaveBeenCalledTimes(1)
    coz({ data: { basarili: 1, hatalar: [], mesaj: 'Tamam' } })
    await flushPromises()
    w.unmount()
  })

  it('basarili yanitta ozet ve mesaj gosterilir', async () => {
    api.importAPI.stok.mockResolvedValue({
      data: { basarili: 5, hatalar: [], mesaj: '5 kayıt başarıyla aktarıldı' }
    })
    const w = kur()
    await dosyaSec(w)
    await w.get('button').trigger('click')
    await flushPromises()
    expect(w.find('.message-stub').text()).toContain('5')
    expect(w.find('.import-sonuc-mesaj').text()).toContain('5 kayıt başarıyla aktarıldı')
    expect(toast.add).toHaveBeenCalled()
    w.unmount()
  })

  it('hata mesaji toast bildirimine gider', async () => {
    api.importAPI.stok.mockRejectedValue({ response: { data: { message: 'Dosya bozuk' } } })
    const w = kur()
    await dosyaSec(w)
    await w.get('button').trigger('click')
    await flushPromises()
    expect(toastBildirim.hata).toHaveBeenCalledWith('Dosya bozuk')
    expect(w.find('.import-sonuc').exists()).toBe(false)
    w.unmount()
  })

  it('dosya secilince kabul filtresi csv ve text/csv icerir', async () => {
    const w = kur()
    const input = w.find('input[type="file"]')
    expect(input.attributes('accept')).toBe('.csv,text/csv')
    w.unmount()
  })
})
