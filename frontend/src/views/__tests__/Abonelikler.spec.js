import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    abonelikAPI: {
      ozet: f(),
      planlar: f(),
      planOlustur: f(),
      planGuncelle: f(),
      planSil: f(),
      liste: f(),
      detay: f(),
      olustur: f(),
      guncelle: f(),
      duraklat: f(),
      devam: f(),
      iptal: f(),
      faturaUret: f(),
      cariler: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Abonelikler from '../Abonelikler.vue'

const ButtonStub = {
  props: ['label', 'disabled', 'loading'],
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
const CheckboxStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :checked="modelValue === true" @change="$emit(\'update:modelValue\', $event.target.checked)">'
}
const DatePickerStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="date">'
}
const TagStub = {
  props: ['value', 'severity'],
  template: '<span class="tag-stub">{{ value }}</span>'
}
const KpiKartStub = {
  props: ['baslik', 'deger'],
  template: '<div class="kpi-stub"><span>{{ baslik }}</span><strong>{{ deger }}</strong></div>'
}
const EmptyStateStub = {
  props: ['message', 'subMessage'],
  template: '<div class="empty-stub">{{ message }} {{ subMessage }}</div>'
}
const DialogStub = {
  props: ['visible', 'header'],
  emits: ['update:visible'],
  template: '<div v-if="visible" class="dialog-stub"><slot /><slot name="footer" /></div>'
}

const kur = async () => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: 'ADMIN' }
  const wrapper = mount(Abonelikler, {
    global: {
      plugins: [pinia, PrimeVue, i18n],
      stubs: {
        Button: ButtonStub,
        InputText: InputTextStub,
        Textarea: TextareaStub,
        Select: SelectStub,
        InputNumber: InputNumberStub,
        Checkbox: CheckboxStub,
        DatePicker: DatePickerStub,
        Tag: TagStub,
        KpiKart: KpiKartStub,
        EmptyState: EmptyStateStub,
        SkeletonLoader: true,
        AppDialog: DialogStub,
        Dialog: DialogStub
      }
    }
  })
  await flushPromises()
  return wrapper
}

const OZET = {
  aktif: 12,
  duraklatilan: 1,
  iptal: 2,
  planSayisi: 2,
  mrr: 45000,
  yillikGelir: 540000,
  yaklasan30: 5,
  buAyFatura: 4,
  buAyTutar: 38000
}

const PLAN = {
  id: 1,
  ad: 'Pro Plan',
  aciklama: 'Profesyonel paket',
  tutar: 1500,
  paraBirimi: 'TRY',
  periyot: 'AYLIK',
  kdvOrani: 20,
  aktif: true,
  aboneSayisi: 8
}

const ABONELIK = {
  id: 10,
  aboneNo: 'AB-1001',
  cariId: 5,
  cariAd: 'Acme Ltd.',
  planId: 1,
  planAd: 'Pro Plan',
  baslangicTarihi: '2026-01-01',
  bitisTarihi: null,
  sonrakiFaturaTarihi: '2027-01-01',
  durum: 'AKTIF',
  otomatikYenile: true,
  fiyat: 1500,
  periyot: 'AYLIK',
  kdvOrani: 20,
  paraBirimi: 'TRY',
  notlar: 'Yillik anlasma',
  olusturmaTarihi: '2026-01-01T09:00:00'
}

describe('Abonelikler sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.abonelikAPI.ozet.mockResolvedValue({ data: OZET })
    api.abonelikAPI.planlar.mockResolvedValue({ data: [PLAN] })
    api.abonelikAPI.liste.mockResolvedValue({
      data: { content: [ABONELIK], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.abonelikAPI.detay.mockResolvedValue({
      data: {
        abonelik: ABONELIK,
        faturalar: [
          {
            id: 1,
            faturaId: 100,
            faturaNumarasi: 'FT-2026-0001',
            donemBaslangic: '2026-12-01',
            donemBitis: '2026-12-31',
            tutar: 1500,
            durum: 'OLUSTURULDU',
            hataMesaji: null,
            olusturmaTarihi: '2026-12-01T10:00:00'
          }
        ],
        olaylar: [
          { id: 1, tur: 'OLUSTURULDU', aciklama: 'Abonelik olusturuldu', olusturmaTarihi: '2026-01-01T09:00:00' }
        ]
      }
    })
    api.abonelikAPI.faturaUret.mockResolvedValue({
      data: {
        faturaId: 101,
        faturaNumarasi: 'FT-NEW-0002',
        tutar: 1500,
        donemBaslangic: '2027-01-01',
        donemBitis: '2027-01-31',
        sonrakiFaturaTarihi: '2027-02-01'
      }
    })
    api.abonelikAPI.olustur.mockResolvedValue({ data: { ...ABONELIK, id: 11, aboneNo: 'AB-1002' } })
    api.abonelikAPI.planOlustur.mockResolvedValue({ data: { ...PLAN, id: 2, ad: 'Yeni Plan' } })
    api.abonelikAPI.cariler.mockResolvedValue({
      data: [{ id: 5, ad: 'Acme Ltd.', email: 'acme@ornek.com', telefon: '02120000000', bakiye: 0 }]
    })
  })

  it('ozet KPI seridini, abonelik listesini ve plan sekmesini yukler', async () => {
    const w = await kur()
    expect(api.abonelikAPI.ozet).toHaveBeenCalled()
    expect(api.abonelikAPI.planlar).toHaveBeenCalled()
    expect(api.abonelikAPI.liste).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })

    const kpi = w.get('[data-test="abonelik-kpi"]')
    expect(kpi.text()).toContain('Aktif Abonelik')
    expect(kpi.text()).toContain('12')
    expect(kpi.text()).toContain('45000')

    const satir = w.get('[data-test="abonelik-satir-10"]')
    expect(satir.text()).toContain('AB-1001')
    expect(satir.text()).toContain('Acme Ltd.')
    expect(satir.text()).toContain('Pro Plan')
    expect(satir.text()).toContain('Aktif')

    await w.get('[data-test="abonelik-tab-planlar"]').trigger('click')
    await flushPromises()
    const planKart = w.get('[data-test="plan-kart-1"]')
    expect(planKart.text()).toContain('Pro Plan')
    expect(planKart.text()).toContain('1.500,00')
    expect(planKart.text()).toContain('%20')
    w.unmount()
  })

  it('abonelik detayini acar ve fatura uretir', async () => {
    const w = await kur()
    await w.get('[data-test="abonelik-detay-10"]').trigger('click')
    await flushPromises()
    expect(api.abonelikAPI.detay).toHaveBeenCalledWith(10)
    expect(w.find('[data-test="abonelik-detay-faturalar"]').text()).toContain('FT-2026-0001')
    expect(w.find('[data-test="abonelik-detay-olaylar"]').text()).toContain('Abonelik olusturuldu')

    await w.get('[data-test="abonelik-fatura-uret-10"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.abonelikAPI.faturaUret).toHaveBeenCalledWith(10)
    expect(toast.basarili).toHaveBeenCalledWith('Fatura üretildi: FT-NEW-0002')
    w.unmount()
  })

  it('yeni abonelik formu dogrulama yapar ve abonelik olusturur', async () => {
    const w = await kur()
    await w.get('[data-test="abonelik-yeni"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="abonelik-yeni-form"]').exists()).toBe(true)

    await w.get('[data-test="abonelik-yeni-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.abonelikAPI.olustur).not.toHaveBeenCalled()

    await w.get('[data-test="abonelik-cari-arama"]').setValue('Ac')
    await w.get('[data-test="abonelik-cari-ara"]').trigger('click')
    await flushPromises()
    expect(api.abonelikAPI.cariler).toHaveBeenCalledWith({ q: 'Ac' })

    await w.get('[data-test="abonelik-cari-sec"]').setValue('5')
    await w.get('[data-test="abonelik-plan-sec"]').setValue('1')
    await flushPromises()
    expect(w.get('[data-test="abonelik-fiyat"]').element.value).toBe('1500')
    await w.get('[data-test="abonelik-notlar"]').setValue('Ilk ay indirimli')
    await w.get('[data-test="abonelik-yeni-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.abonelikAPI.olustur).toHaveBeenCalledWith(
      expect.objectContaining({
        cariId: 5,
        planId: 1,
        otomatikYenile: true,
        fiyat: 1500,
        notlar: 'Ilk ay indirimli'
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Abonelik oluşturuldu.')
    w.unmount()
  })

  it('plan olusturur ve abonesi olan plani silerken backend hatasini gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="abonelik-yeni-plan"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="plan-ad"]').setValue('Yeni Plan')
    await w.get('[data-test="plan-tutar"]').setValue('499')
    await w.get('[data-test="plan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.abonelikAPI.planOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        ad: 'Yeni Plan',
        tutar: 499,
        paraBirimi: 'TRY',
        periyot: 'AYLIK',
        kdvOrani: 20,
        aktif: true
      })
    )

    await w.get('[data-test="abonelik-tab-planlar"]').trigger('click')
    await flushPromises()
    api.abonelikAPI.planSil.mockRejectedValueOnce({
      response: { data: { message: 'Plana bağlı abonelikler olduğu için silinemez' } }
    })
    await w.get('[data-test="plan-sil-1"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.abonelikAPI.planSil).toHaveBeenCalledWith(1)
    expect(toast.hata).toHaveBeenCalledWith('Plana bağlı abonelikler olduğu için silinemez')
    w.unmount()
  })
})
