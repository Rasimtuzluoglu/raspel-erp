import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'
import ResmiIk from '../ResmiIk.vue'

const api = vi.hoisted(() => ({
  resmiIkAPI: {
    ayarGetir: vi.fn(),
    ayarKaydet: vi.fn(),
    ozet: vi.fn(),
    bildirimler: vi.fn(),
    bildirimOlustur: vi.fn(),
    bildirimGuncelle: vi.fn(),
    bildirimSil: vi.fn(),
    durumGuncelle: vi.fn(),
    dosyaYukle: vi.fn(),
    dosyaIndir: vi.fn(),
    taslaklariTamamla: vi.fn(),
    ebildirgeMutabakat: vi.fn(),
    ebildirgeOlustur: vi.fn(),
    ebildirgeDisaAktar: vi.fn()
  },
  personelAPI: {
    filtreli: vi.fn()
  }
}))

vi.mock('../../api/index.js', () => api)

vi.mock('vue-router', async (orijinal) => {
  const gercek = await orijinal()
  return { ...gercek, useRoute: () => ({ query: {} }) }
})

const ButtonStub = {
  name: 'Button',
  props: ['label', 'loading', 'disabled'],
  emits: ['click'],
  template: '<button type="button" :disabled="loading || disabled" @click="$emit(\'click\')">{{ label }}</button>'
}
const InputTextStub = {
  name: 'InputText',
  props: ['modelValue'],
  emits: ['update:modelValue', 'input'],
  template:
    '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value); $emit(\'input\', $event)">'
}
const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="number" :value="modelValue" @input="$emit(\'update:modelValue\', Number($event.target.value))">'
}
const TextareaStub = {
  name: 'Textarea',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
const AppSelectStub = {
  name: 'AppSelect',
  props: ['modelValue', 'options', 'id', 'placeholder'],
  emits: ['update:modelValue', 'change'],
  template: `<select :value="modelValue" @change="$emit('update:modelValue', normalize($event.target.value)); $emit('change', $event)">
    <option v-for="o in options || []" :key="o.value ?? o" :value="o.value ?? o">{{ o.label ?? o }}</option>
  </select>`,
  methods: {
    normalize(deger) {
      return /^\d+$/.test(deger) ? Number(deger) : deger
    }
  }
}
const AppDatePickerStub = {
  name: 'AppDatePicker',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="text" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)">'
}
const AppSegmentStub = {
  name: 'AppSegment',
  props: ['modelValue', 'options'],
  emits: ['update:modelValue', 'change'],
  template: `<div class="segment-stub"><button v-for="o in options" :key="o.value" type="button" :data-seg="o.value" @click="$emit('update:modelValue', o.value); $emit('change', o.value)">{{ o.label }}</button></div>`
}
const AppDialogStub = {
  name: 'AppDialog',
  props: ['visible', 'header'],
  emits: ['update:visible'],
  template: '<div v-if="visible" class="dialog-stub"><slot /><slot name="footer" /></div>'
}
const KpiKartStub = {
  name: 'KpiKart',
  props: ['baslik', 'deger'],
  template: '<div class="kpi-stub">{{ baslik }}: {{ deger }}</div>'
}
const PageHeaderStub = {
  name: 'PageHeader',
  props: ['title'],
  template: '<h1>{{ title }}</h1>'
}

const bildirimOrnegi = () => ({
  id: 1,
  personelId: 5,
  personelAdSoyad: 'Ali Veli',
  personelTcKimlik: '10000000146',
  meslekKodu: '12345',
  tur: 'ISEGIRIS',
  altTur: null,
  donem: '2026-03',
  islemTarihi: '2026-03-05',
  durum: 'TASLAK',
  primGunSayisi: null,
  kazanc: null,
  referansNo: null,
  gonderimTarihi: null,
  notlar: null,
  dosyaAdi: null,
  dosyaVar: false,
  olusturmaTarihi: '2026-03-01T10:00:00'
})

const mutabakatOrnegi = () => ({
  donem: '2026-03',
  altTur: 'ASIL',
  personelSayisi: 1,
  taslakSayisi: 0,
  gonderilenSayisi: 0,
  eksikSayisi: 1,
  satirlar: [
    {
      personelId: 5,
      adSoyad: 'Ali Veli',
      tcKimlik: '10000000146',
      meslekKodu: '12345',
      primGunSayisi: 30,
      kazanc: 30000,
      bildirimId: null,
      durum: null,
      referansNo: null,
      gonderimTarihi: null
    }
  ]
})

const stubs = {
  Button: ButtonStub,
  InputText: InputTextStub,
  InputNumber: InputNumberStub,
  Textarea: TextareaStub,
  AppSelect: AppSelectStub,
  AppDatePicker: AppDatePickerStub,
  AppSegment: AppSegmentStub,
  AppDialog: AppDialogStub,
  KpiKart: KpiKartStub,
  PageHeader: PageHeaderStub
}

const kur = async () => {
  const wrapper = mount(ResmiIk, {
    global: { plugins: [ToastService, i18n], stubs }
  })
  await flushPromises()
  return wrapper
}

let wrapper

beforeEach(() => {
  vi.clearAllMocks()
  api.resmiIkAPI.ozet.mockResolvedValue({
    data: { taslak: 1, hazir: 0, gonderilen: 2, onaylanan: 3, reddedilen: 0, iptal: 0, toplam: 6 }
  })
  api.resmiIkAPI.ayarGetir.mockResolvedValue({
    data: { isyeriSicilNo: '1234567', isyeriAdi: 'RasPel', isverenUnvan: 'RasPel Ltd.' }
  })
  api.resmiIkAPI.ayarKaydet.mockImplementation((d) => Promise.resolve({ data: d }))
  api.resmiIkAPI.bildirimler.mockResolvedValue({ data: [bildirimOrnegi()] })
  api.resmiIkAPI.bildirimOlustur.mockResolvedValue({ data: { ...bildirimOrnegi(), id: 99 } })
  api.resmiIkAPI.bildirimGuncelle.mockResolvedValue({ data: bildirimOrnegi() })
  api.resmiIkAPI.bildirimSil.mockResolvedValue({ data: null })
  api.resmiIkAPI.durumGuncelle.mockResolvedValue({ data: { ...bildirimOrnegi(), durum: 'HAZIR' } })
  api.resmiIkAPI.taslaklariTamamla.mockResolvedValue({ data: { olusturulan: 2 } })
  api.resmiIkAPI.ebildirgeMutabakat.mockResolvedValue({ data: mutabakatOrnegi() })
  api.resmiIkAPI.ebildirgeOlustur.mockResolvedValue({
    data: { olusturulan: 1, guncellenen: 0, atlanan: 0 }
  })
  api.resmiIkAPI.ebildirgeDisaAktar.mockResolvedValue({ data: new Blob(['a;b']) })
  api.personelAPI.filtreli.mockResolvedValue({
    data: { content: [{ id: 5, ad: 'Ali', soyad: 'Veli' }], totalElements: 1 }
  })
})

describe('ResmiIk ekranı', () => {
  it('açılışta özet, ayar, personel ve bildirimleri yükler; satırları gösterir', async () => {
    wrapper = await kur()

    expect(api.resmiIkAPI.ozet).toHaveBeenCalled()
    expect(api.resmiIkAPI.ayarGetir).toHaveBeenCalled()
    expect(api.personelAPI.filtreli).toHaveBeenCalledWith({ page: 0, size: 500, sort: 'ad,asc' })
    expect(api.resmiIkAPI.bildirimler).toHaveBeenCalledWith({})
    expect(wrapper.find('[data-test="resmi-ik-satir-1"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('Ali Veli')
    expect(wrapper.findAll('.kpi-stub').length).toBe(5)
  })

  it('Aylık e-Bildirge sekmesi mutabakatı getirir, taslak oluşturur ve CSVsini indirir', async () => {
    wrapper = await kur()
    globalThis.URL.createObjectURL = vi.fn(() => 'blob:x')
    globalThis.URL.revokeObjectURL = vi.fn()
    const tiklamaSpy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})

    await wrapper.find('[data-seg="ebildirge"]').trigger('click')
    await flushPromises()
    expect(api.resmiIkAPI.ebildirgeMutabakat).toHaveBeenCalledWith(expect.any(String), 'ASIL')
    expect(wrapper.text()).toContain('Ali Veli')

    await wrapper.find('[data-test="resmi-ik-eb-olustur"]').trigger('click')
    await flushPromises()
    expect(api.resmiIkAPI.ebildirgeOlustur).toHaveBeenCalledWith(expect.any(String), 'ASIL')
    expect(api.resmiIkAPI.ebildirgeMutabakat.mock.calls.length).toBeGreaterThanOrEqual(2)

    await wrapper.find('[data-test="resmi-ik-eb-csv"]').trigger('click')
    await flushPromises()
    expect(api.resmiIkAPI.ebildirgeDisaAktar).toHaveBeenCalledWith(expect.any(String), 'ASIL', 'csv')
    expect(tiklamaSpy).toHaveBeenCalled()
    tiklamaSpy.mockRestore()
  })

  it('yeni bildirim dialogundan taslak kaydı oluşturur', async () => {
    wrapper = await kur()
    await wrapper.find('[data-test="resmi-ik-yeni"]').trigger('click')

    const secimler = wrapper.findAll('.dialog-stub select')
    // sıra: tür, personel
    await secimler[0].setValue('ISEGIRIS')
    await secimler[1].setValue('5')

    await wrapper.find('[data-test="resmi-ik-form-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.resmiIkAPI.bildirimOlustur).toHaveBeenCalledWith(
      expect.objectContaining({ personelId: 5, tur: 'ISEGIRIS' })
    )
    expect(api.resmiIkAPI.bildirimler.mock.calls.length).toBeGreaterThanOrEqual(2)
  })

  it('durum güncelleme çağrısı yapar', async () => {
    wrapper = await kur()
    await wrapper.find('[data-test="resmi-ik-durum-1"]').trigger('click')
    await wrapper.find('[data-test="resmi-ik-durum-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.resmiIkAPI.durumGuncelle).toHaveBeenCalledWith(
      1,
      expect.objectContaining({ durum: 'TASLAK' })
    )
  })

  it('taslak bildirimi onayla siler', async () => {
    wrapper = await kur()
    await wrapper.find('[data-test="resmi-ik-sil-1"]').trigger('click')
    await wrapper.find('[data-test="resmi-ik-sil-onay"]').trigger('click')
    await flushPromises()

    expect(api.resmiIkAPI.bildirimSil).toHaveBeenCalledWith(1)
  })

  it('eksik taslakları tamamlar', async () => {
    wrapper = await kur()
    await wrapper.find('[data-test="resmi-ik-taslak-tamamla"]').trigger('click')
    await flushPromises()

    expect(api.resmiIkAPI.taslaklariTamamla).toHaveBeenCalled()
    expect(api.resmiIkAPI.ozet.mock.calls.length).toBeGreaterThanOrEqual(2)
  })

  it('ayarlar sekmesinden işyeri bilgilerini kaydeder', async () => {
    wrapper = await kur()
    await wrapper.find('[data-seg="ayarlar"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="resmi-ik-ayar-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.resmiIkAPI.ayarKaydet).toHaveBeenCalledWith({
      isyeriSicilNo: '1234567',
      isyeriAdi: 'RasPel',
      isverenUnvan: 'RasPel Ltd.'
    })
  })

  it('İŞKUR sekmesi yalnızca ISKUR türü bildirimleri ister', async () => {
    wrapper = await kur()
    await wrapper.find('[data-seg="iskur"]').trigger('click')
    await flushPromises()

    expect(api.resmiIkAPI.bildirimler).toHaveBeenLastCalledWith({ tur: 'ISKUR' })
  })

  it('yazdırma önizlemesi açıldığında body sınıfı eklenir ve kapanınca kaldırılır', async () => {
    wrapper = await kur()
    await wrapper.find('[data-test="resmi-ik-yazdir-1"]').trigger('click')
    await flushPromises()
    expect(document.body.classList.contains('resmi-ik-yazdirma-acik')).toBe(true)

    wrapper.unmount()
    expect(document.body.classList.contains('resmi-ik-yazdirma-acik')).toBe(false)
    wrapper = null
  })
})
