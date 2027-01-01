import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  tedarikAPI: {
    publicTeklif: vi.fn(),
    publicTeklifGonder: vi.fn()
  }
}))

vi.mock('../../api/index.js', () => api)
vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal()
  return { ...actual, useRoute: () => ({ params: { token: 'tok-1' }, query: {} }) }
})

import TedarikTeklif from '../TedarikTeklif.vue'
import AppDatePicker from '../../components/form/AppDatePicker.vue'

const ButtonStub = {
  props: ['label', 'disabled', 'loading', 'type'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\', $event)">{{ label }}<slot /></button>'
}
const InputTextStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)">'
}
const TextareaStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)"></textarea>'
}
const SelectStub = {
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'placeholder'],
  emits: ['update:modelValue', 'change'],
  methods: {
    sec(e) {
      const opsiyonlar = this.options || []
      const degerOf = (o) => (o && typeof o === 'object' ? o[this.optionValue] ?? o.value ?? o : o)
      const secili = opsiyonlar.find((o) => String(degerOf(o)) === e.target.value)
      const deger = secili === undefined ? e.target.value : degerOf(secili)
      this.$emit('update:modelValue', deger)
      this.$emit('change', deger)
    }
  },
  template: `<select :value="modelValue == null ? '' : String(modelValue)" @change="sec">
    <option v-if="placeholder && modelValue == null" value="" disabled>{{ placeholder }}</option>
    <option v-for="(o, i) in (options || [])" :key="i" :value="String(o && typeof o === 'object' ? (o[optionValue] ?? o.value ?? o) : o)">{{ o[optionLabel] ?? o.label ?? o }}</option>
  </select>`
}
const InputNumberStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="number" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))">'
}

const kur = async () => {
  const wrapper = mount(TedarikTeklif, {
    global: {
      plugins: [PrimeVue, i18n],
      stubs: {
        Button: ButtonStub,
        InputText: InputTextStub,
        Textarea: TextareaStub,
        Select: SelectStub,
        InputNumber: InputNumberStub,
        teleport: true
      }
    }
  })
  await flushPromises()
  return wrapper
}

const VERI = {
  rfq: {
    baslik: 'Ofis malzemeleri',
    aciklama: 'Aylik ofis ihtiyaclari',
    sonTeklifTarihi: '2099-01-10T10:00:00',
    durum: 'TEKLIF_TOPLANIYOR'
  },
  tedarikci: { cariAd: 'Acme Ltd.' },
  kalemler: [{ id: 11, aciklama: 'Kalem A', miktar: 2, birim: 'Adet', hedefFiyat: 100 }],
  teklif: null,
  teklifVerilebilir: true,
  durumMesaji: null
}

describe('TedarikTeklif (public tedarikci teklif sayfasi)', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.tedarikAPI.publicTeklif.mockResolvedValue({ data: VERI })
    api.tedarikAPI.publicTeklifGonder.mockResolvedValue({
      data: { teklifId: 9, genelToplam: 288, durum: 'VERILDI' }
    })
  })

  it('RFQ bilgisini ve teklif formunu gosterir; dogrulama yapar ve teklifi gonderir', async () => {
    const w = await kur()
    expect(api.tedarikAPI.publicTeklif).toHaveBeenCalledWith('tok-1')
    const sayfa = w.get('[data-test="tt-sayfa"]')
    expect(sayfa.text()).toContain('Tedarikçi Teklifi')
    expect(sayfa.text()).toContain('Ofis malzemeleri')
    expect(sayfa.text()).toContain('Aylik ofis ihtiyaclari')
    expect(w.get('[data-test="tt-tedarikci"]').text()).toContain('Acme Ltd.')
    expect(w.find('[data-test="tt-form"]').exists()).toBe(true)
    expect(w.get('[data-test="tt-fiyat-11"]').element.value).toBe('')

    await w.get('[data-test="tt-form"]').trigger('submit')
    await flushPromises()
    expect(api.tedarikAPI.publicTeklifGonder).not.toHaveBeenCalled()
    expect(w.find('[data-test="tt-hata-metin"]').text()).toContain('Tüm kalemler için birim fiyat girilmelidir.')

    await w.get('[data-test="tt-fiyat-11"]').setValue('120')
    await w.get('[data-test="tt-kdv-11"]').setValue('20')
    await w.get('[data-test="tt-marka-11"]').setValue('Marka X')
    const gecerlilik = w.getComponent(AppDatePicker)
    gecerlilik.vm.$emit('update:modelValue', '2099-02-01')
    await w.vm.$nextTick()
    await w.get('[data-test="tt-teslim-gun"]').setValue('5')
    await w.get('[data-test="tt-notlar"]').setValue('Sevkiyat dahil')
    await flushPromises()
    expect(w.get('[data-test="tt-satir-toplam-11"]').text()).toContain('288,00')
    expect(w.get('[data-test="tt-genel-toplam"]').text()).toContain('288,00')

    await w.get('[data-test="tt-form"]').trigger('submit')
    await flushPromises()
    expect(api.tedarikAPI.publicTeklifGonder).toHaveBeenCalledWith('tok-1', {
      paraBirimi: 'TRY',
      gecerlilikTarihi: '2099-02-01',
      teslimSuresiGun: 5,
      notlar: 'Sevkiyat dahil',
      kalemler: [
        {
          rfqKalemId: 11,
          birimFiyat: 120,
          kdvOrani: 20,
          markaModel: 'Marka X',
          teslimSuresiGun: null
        }
      ]
    })

    const basarili = w.get('[data-test="tt-basarili"]')
    expect(basarili.text()).toContain('Teklifiniz Alındı')
    expect(w.get('[data-test="tt-basarili-teklif-id"]').text()).toContain('9')
    expect(w.get('[data-test="tt-basarili-toplam"]').text()).toContain('288,00')

    await w.get('[data-test="tt-guncelle"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="tt-form"]').exists()).toBe(true)
    expect(w.get('[data-test="tt-fiyat-11"]').element.value).toBe('120')
    w.unmount()
  })

  it('mevcut teklif varsa alanlari dolu getirir', async () => {
    api.tedarikAPI.publicTeklif.mockResolvedValue({
      data: {
        ...VERI,
        teklif: {
          id: 9,
          paraBirimi: 'USD',
          gecerlilikTarihi: '2099-03-01',
          teslimSuresiGun: 4,
          genelToplam: 220,
          notlar: 'Mevcut not',
          kalemler: [
            {
              rfqKalemId: 11,
              birimFiyat: 100,
              kdvOrani: 10,
              markaModel: 'M1',
              teslimSuresiGun: 3
            }
          ]
        }
      }
    })
    const w = await kur()
    expect(w.get('[data-test="tt-para-birimi"]').element.value).toBe('USD')
    expect(w.get('[data-test="tt-fiyat-11"]').element.value).toBe('100')
    expect(w.get('[data-test="tt-kdv-11"]').element.value).toBe('10')
    expect(w.get('[data-test="tt-marka-11"]').element.value).toBe('M1')
    expect(w.get('[data-test="tt-kalem-teslim-11"]').element.value).toBe('3')
    expect(w.getComponent(AppDatePicker).props('modelValue')).toBe('2099-03-01')
    expect(w.get('[data-test="tt-teslim-gun"]').element.value).toBe('4')
    expect(w.get('[data-test="tt-notlar"]').element.value).toBe('Mevcut not')
    expect(w.get('[data-test="tt-genel-toplam"]').text()).toContain('220,00')
    w.unmount()
  })

  it('teklif verilemiyorsa durum mesajini, kalem ozetini ve mevcut teklifi gosterir', async () => {
    api.tedarikAPI.publicTeklif.mockResolvedValue({
      data: {
        ...VERI,
        teklifVerilebilir: false,
        durumMesaji: 'Teklif süresi doldu.',
        teklif: {
          id: 9,
          paraBirimi: 'TRY',
          gecerlilikTarihi: '2099-03-01',
          teslimSuresiGun: 4,
          genelToplam: 240,
          notlar: 'Not',
          kalemler: []
        }
      }
    })
    const w = await kur()
    expect(w.get('[data-test="tt-durum-mesaji"]').text()).toContain('Teklif süresi doldu.')
    expect(w.find('[data-test="tt-form"]').exists()).toBe(false)
    expect(w.get('[data-test="tt-kalem-ozet"]').text()).toContain('Kalem A')
    expect(w.get('[data-test="tt-mevcut-teklif"]').text()).toContain('240,00')
    w.unmount()
  })

  it('gecersiz token icin hata ekrani gosterir', async () => {
    api.tedarikAPI.publicTeklif.mockRejectedValueOnce({ response: { status: 404, data: {} } })
    const w = await kur()
    expect(w.find('[data-test="tt-gecersiz"]').exists()).toBe(true)
    expect(w.find('[data-test="tt-form"]').exists()).toBe(false)
    w.unmount()
  })
})
