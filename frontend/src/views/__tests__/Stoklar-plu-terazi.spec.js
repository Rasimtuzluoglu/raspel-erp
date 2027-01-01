import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import TabView from 'primevue/tabview'
import TabPanel from 'primevue/tabpanel'
import i18n from '../../i18n.js'
import { stokAPI } from '../../api/index.js'
import Stoklar from '../Stoklar.vue'

/**
 * Stoklar formu - PLU kodu + terazi tipi alanlari ve dogrulama.
 */

vi.mock('../../api/index.js', () => ({
  stokAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    getAll: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    ozet: vi.fn().mockResolvedValue({ data: { toplamUrun: 0, kritikSayi: 0, toplamDeger: 0, kategoriSayisi: 0 } }),
    gruplamaDagilimi: vi.fn().mockResolvedValue({ data: { kategoriler: [], stokGruplari: [] } }),
    getHareketler: vi.fn().mockResolvedValue({ data: [] }),
    barkodOnerisi: vi.fn().mockResolvedValue({ data: {} }),
    barkodUret: vi.fn().mockResolvedValue({ data: { uretildi: 0 } }),
    create: vi.fn().mockResolvedValue({ data: { id: 99 } }),
    update: vi.fn().mockResolvedValue({ data: { id: 7 } }),
    fiyatEkle: vi.fn().mockResolvedValue({ data: {} }),
    barkodlar: vi.fn().mockResolvedValue({ data: [] }),
    varyantlar: vi.fn().mockResolvedValue({ data: [] })
  },
  cariHesapAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: { content: [] } }),
    getAllCariHesaplar: vi.fn().mockResolvedValue({ data: [] })
  },
  depoAPI: {
    getAll: vi.fn().mockResolvedValue({ data: [] }),
    stokDagilimi: vi.fn().mockResolvedValue({ data: [] })
  },
  raporAPI: {
    stokDegerleme: vi.fn().mockResolvedValue({ data: null }),
    siparisOnerisi: vi.fn().mockResolvedValue({ data: [] })
  },
  excelAPI: { stoklar: vi.fn().mockResolvedValue({ data: new Blob() }) },
  uploadAPI: { yukle: vi.fn() }
}))

const SelectStub = {
  name: 'Select',
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'inputId', 'disabled'],
  emits: ['update:modelValue'],
  template: `
    <select :id="inputId" class="select-stub" :value="modelValue" @change="$emit('update:modelValue', $event.target.value)">
      <option v-for="o in (options || [])" :key="String(o[optionValue])" :value="o[optionValue]">{{ o[optionLabel] }}</option>
    </select>
  `
}

const stubs = {
  AppDataTable: { template: '<div><slot /><slot name="empty" /></div>' },
  PageHeader: { props: ['title'], template: '<header class="ph">{{ title }}<slot name="actions" /></header>' },
  KpiKart: { props: ['baslik', 'deger'], template: '<div class="kpi">{{ baslik }}|{{ deger }}</div>' },
  Menu: { template: '<div class="islem-menu" />' },
  IlkZiyaretIpuclari: true,
  ListeDurumu: true,
  EmptyState: true,
  Toolbar: { template: '<div><slot name="start" /><slot name="end" /></div>' },
  DataTable: { template: '<div><slot /></div>' },
  Column: true,
  Dialog: { template: '<div class="dialog-stub"><slot /><slot name="footer" /></div>' },
  AutoComplete: true,
  Select: SelectStub,
  Dropdown: {
    props: ['modelValue', 'options'],
    emits: ['update:modelValue'],
    template: '<select class="dropdown-stub"><option v-for="o in (options || [])" :key="String(o)" :value="o">{{ o }}</option></select>'
  },
  InputText: {
    props: ['modelValue'],
    emits: ['update:modelValue', 'input'],
    template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  InputNumber: true,
  IconField: { template: '<span><slot /></span>' },
  InputIcon: true,
  Button: {
    props: ['label'],
    emits: ['click'],
    template: '<button class="btn-stub" @click="$emit(\'click\')">{{ label }}</button>'
  },
  Message: true,
  Divider: true,
  Checkbox: true,
  Tag: true,
  ToggleSwitch: true,
  Textarea: true,
  StokKart: true,
  BarkodEtiketDialog: true,
  StokBarkodYonetimi: true,
  StokVaryantDialog: true,
  StokHareketDialog: true,
  StokTopluFiyatDialog: true,
  StokDetayDialog: true,
  StokRaporDialoglari: true
}

const kur = async () => {
  const wrapper = mount(Stoklar, {
    global: {
      plugins: [createPinia(), PrimeVue, ToastService, ConfirmationService, i18n],
      stubs,
      // Sekmeler gercek PrimeVue TabView/TabPanel ile render edilir: PLU alani
      // Ek / Perakende sekmesinde yer alir ve hata olusunca o sekmeye gecilir.
      components: { TabView, TabPanel }
    }
  })
  await flushPromises()
  return wrapper
}

const formuAc = async (wrapper) => {
  const yeni = wrapper.findAll('button').find((b) => b.text() === i18n.global.t('stoklar.yeniUrun'))
  expect(yeni).toBeTruthy()
  await yeni.trigger('click')
  await flushPromises()
}

const kaydetTikla = async (wrapper) => {
  const kaydet = wrapper.findAll('button').find((b) => b.text() === i18n.global.t('common.save'))
  expect(kaydet).toBeTruthy()
  await kaydet.trigger('click')
  await flushPromises()
}

describe('Stoklar formu - PLU ve terazi alanlari', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    stokAPI.create.mockResolvedValue({ data: { id: 99 } })
    stokAPI.filtreli.mockResolvedValue({ data: { content: [], totalElements: 0 } })
    stokAPI.ozet.mockResolvedValue({ data: { toplamUrun: 0, kritikSayi: 0, toplamDeger: 0, kategoriSayisi: 0 } })
  })

  it('gecersiz PLU (1-5 hane disi) kaydi engeller', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)
    await wrapper.find('.stok-form-dialog input').setValue('Test Urun')
    await wrapper.find('#stok-plu-kodu').setValue('12a')
    await kaydetTikla(wrapper)
    expect(stokAPI.create).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain(i18n.global.t('stoklar.pluGecersiz'))
    // Hata Ek / Perakende sekmesindeki PLU alaninda: form o sekmeye gecer.
    expect(wrapper.vm.aktifSekme).toBe(3)
  })

  it('terazi tipi seciliyken PLU bos ise kaydi engeller', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)
    await wrapper.find('.stok-form-dialog input').setValue('Test Urun')
    await wrapper.find('#stok-terazi-tipi').setValue('AGIRLIK')
    await kaydetTikla(wrapper)
    expect(stokAPI.create).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain(i18n.global.t('stoklar.teraziPluZorunlu'))
    expect(wrapper.vm.aktifSekme).toBe(3)
  })

  it('gecerli PLU ve terazi tipi payload icine yazilir', async () => {
    const wrapper = await kur()
    await formuAc(wrapper)
    await wrapper.find('.stok-form-dialog input').setValue('Tartili Elma')
    await wrapper.find('#stok-plu-kodu').setValue('12345')
    await wrapper.find('#stok-terazi-tipi').setValue('AGIRLIK')
    await kaydetTikla(wrapper)

    expect(stokAPI.create).toHaveBeenCalledTimes(1)
    const payload = stokAPI.create.mock.calls[0][0]
    expect(payload).toMatchObject({
      ad: 'Tartili Elma',
      pluKodu: '12345',
      teraziTipi: 'AGIRLIK',
      varyantOzellikleri: null
    })
  })
})
