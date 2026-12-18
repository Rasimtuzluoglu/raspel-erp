import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { stokSayimAPI, depoAPI } from '../../api/index.js'
import StokSayim from '../StokSayim.vue'

/**
 * StokSayim - tarama deposu secimi + terazi/PLU bilgisi.
 */

vi.mock('../../api/index.js', () => ({
  stokSayimAPI: {
    filtreli: vi.fn(() => Promise.resolve({ data: { content: [], totalElements: 0 } })),
    ozet: vi.fn(() => Promise.resolve({ data: { toplam: 0, taslak: 0, tamamlanan: 0, iptal: 0, farkli: 0, bugun: 0 } })),
    tara: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    durumGuncelle: vi.fn(),
    delete: vi.fn()
  },
  stokAPI: {
    ara: vi.fn(() => Promise.resolve({ data: { content: [] } }))
  },
  depoAPI: {
    getAll: vi.fn(() =>
      Promise.resolve({
        data: {
          content: [
            { id: 1, ad: 'Merkez Depo', aktif: true },
            { id: 2, ad: 'Kapanan Depo', aktif: false }
          ]
        }
      })
    )
  },
  excelAPI: { stokSayim: vi.fn(() => Promise.resolve({ data: new Blob([]) })) }
}))

const SelectStub = {
  name: 'Select',
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'inputId'],
  emits: ['update:modelValue'],
  template: `
    <select class="select-stub" :value="modelValue" @change="degisti">
      <option value="">-</option>
      <option v-for="o in (options || [])" :key="o[optionValue]" :value="o[optionValue]">{{ o[optionLabel] }}</option>
    </select>
  `,
  methods: {
    degisti(e) {
      const ham = e.target.value
      this.$emit('update:modelValue', ham === '' ? null : Number(ham))
    }
  }
}

const stubs = {
  PageHeader: { props: ['title', 'subtitle', 'icon'], template: '<div class="ph">{{ title }}<slot name="actions" /></div>' },
  KpiKart: { props: ['baslik', 'deger'], template: '<div class="kpi">{{ baslik }}:{{ deger }}</div>' },
  AppDataTable: { props: ['value'], template: '<div class="tbl"><slot /></div>' },
  Column: true,
  Button: { template: '<button><slot /></button>' },
  InputNumber: true,
  InputText: true,
  IconField: { template: '<div><slot /></div>' },
  InputIcon: true,
  Dialog: { template: '<div><slot /><slot name="header" /><slot name="footer" /></div>' },
  DatePicker: true,
  Dropdown: true,
  Select: SelectStub,
  FormField: {
    props: ['label', 'hint'],
    template: '<div class="ff"><span>{{ label }}</span><slot v-bind="{ id: \'ff-x\', etiketId: \'ff-x-etiket\', ipucuId: \'ff-x-ipucu\' }" /></div>'
  },
  Textarea: true,
  Tag: { props: ['value', 'severity'], template: '<span class="tag">{{ value }}</span>' },
  SatirEylemleri: true,
  StokSayimDetayDrawer: true,
  SkeletonLoader: true,
  EmptyState: true,
  BarcodeScannerModal: { name: 'BarcodeScannerModal', template: '<div class="scanner-stub" />' }
}

const kur = async () => {
  const wrapper = mount(StokSayim, {
    global: {
      plugins: [createPinia(), ToastService, ConfirmationService, i18n],
      stubs
    }
  })
  await flushPromises()
  return wrapper
}

describe('StokSayim - tarama deposu ve terazi bilgisi', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    depoAPI.getAll.mockImplementation(() =>
      Promise.resolve({
        data: {
          content: [
            { id: 1, ad: 'Merkez Depo', aktif: true },
            { id: 2, ad: 'Kapanan Depo', aktif: false }
          ]
        }
      })
    )
    stokSayimAPI.filtreli.mockResolvedValue({ data: { content: [], totalElements: 0 } })
  })

  it('depo seçici aktif depoları gösterir; seçili depo tarama isteğine eklenir', async () => {
    stokSayimAPI.tara.mockResolvedValue({
      data: { stokAdi: 'Elma', sayilanMiktar: 0.234, depoId: 1, terazi: true, pluKodu: '12345' }
    })
    const wrapper = await kur()

    const secici = wrapper.find('.tarama-depo-select')
    expect(secici.exists()).toBe(true)
    const secenekMetinleri = secici.findAll('option').map((o) => o.text())
    expect(secenekMetinleri).toContain('Merkez Depo')
    expect(secenekMetinleri).not.toContain('Kapanan Depo')

    await secici.setValue('1')
    wrapper.findComponent({ name: 'BarcodeScannerModal' }).vm.$emit('scan', '2123450234002')
    await flushPromises()

    expect(stokSayimAPI.tara).toHaveBeenCalledWith({
      barkod: '2123450234002',
      adet: 1,
      depoId: 1
    })
    const panel = wrapper.find('.tarama-paneli')
    expect(panel.exists()).toBe(true)
    expect(panel.text()).toContain('Elma')
    expect(panel.text()).toContain('12345')
    expect(panel.text()).toContain('Merkez Depo')
    expect(panel.text()).toContain(i18n.global.t('stokSayim.teraziRozeti'))
  })

  it('depo seçilmezse istekte depoId gönderilmez, panel tüm depolar der', async () => {
    stokSayimAPI.tara.mockResolvedValue({
      data: { stokAdi: 'Masa', sayilanMiktar: 5, terazi: false, pluKodu: null }
    })
    const wrapper = await kur()
    wrapper.findComponent({ name: 'BarcodeScannerModal' }).vm.$emit('scan', '8690001')
    await flushPromises()

    expect(stokSayimAPI.tara).toHaveBeenCalledWith({ barkod: '8690001', adet: 1 })
    expect(wrapper.find('.tarama-paneli').text()).toContain(i18n.global.t('stokSayim.tumDepolar'))
  })
})
