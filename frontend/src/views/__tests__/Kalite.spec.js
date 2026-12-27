import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    kaliteAPI: {
      ozet: f(),
      planlar: f(),
      planOlustur: f(),
      plan: f(),
      planGuncelle: f(),
      planSil: f(),
      kayitlar: f(),
      kayitOlustur: f(),
      kayitSil: f(),
      ncrListe: f(),
      ncrOlustur: f(),
      ncr: f(),
      ncrGuncelle: f(),
      ncrDurumGuncelle: f(),
      kullanicilar: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Kalite from '../Kalite.vue'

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
const DatePickerStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  methods: {
    degisti(e) {
      const v = e.target.value
      if (!v) {
        this.$emit('update:modelValue', null)
        return
      }
      const d = /^\d{4}-\d{2}-\d{2}$/.test(v)
        ? new Date(Number(v.slice(0, 4)), Number(v.slice(5, 7)) - 1, Number(v.slice(8, 10)))
        : new Date(v)
      this.$emit('update:modelValue', d)
    }
  },
  template: `<input type="text" :value="modelValue instanceof Date ? modelValue.toISOString().slice(0, 16) : ''" @input="degisti">`
}
const ToggleSwitchStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :checked="!!modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)">'
}
const TagStub = {
  props: ['value', 'severity'],
  template: '<span class="tag-stub">{{ value }}</span>'
}
const KpiKartStub = {
  props: ['baslik', 'deger'],
  template: '<div class="kpi-stub"><span>{{ baslik }}</span><strong><slot name="deger">{{ deger }}</slot></strong><slot name="alt" /></div>'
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
  const wrapper = mount(Kalite, {
    global: {
      plugins: [pinia, PrimeVue, i18n],
      stubs: {
        Button: ButtonStub,
        InputText: InputTextStub,
        Textarea: TextareaStub,
        Select: SelectStub,
        InputNumber: InputNumberStub,
        DatePicker: DatePickerStub,
        ToggleSwitch: ToggleSwitchStub,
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
  planSayisi: 4,
  aktifPlan: 3,
  kayitSayisi: 12,
  uygunsuzKayit: 2,
  ncrAcik: 1,
  ncrToplam: 3,
  uygunOran: 83.3
}

const PLAN = {
  id: 1,
  planNo: 'KP-001',
  ad: 'Gelen Kalite Kontrol',
  aciklama: 'Giriş kontrolü',
  urunId: null,
  receteId: null,
  durum: 'AKTIF',
  noktaSayisi: 2,
  kayitSayisi: 5,
  olusturmaTarihi: '2026-12-01T10:00:00'
}

const NOKTALAR = [
  {
    id: 11,
    sira: 1,
    ad: 'Görsel kontrol',
    aciklama: 'Yüzey',
    kontrolTuru: 'GORSEL',
    hedefDeger: null,
    toleransMin: null,
    toleransMax: null,
    birim: null,
    zorunlu: true
  },
  {
    id: 12,
    sira: 2,
    ad: 'Çap',
    aciklama: null,
    kontrolTuru: 'OLCUM',
    hedefDeger: '10',
    toleransMin: 9.5,
    toleransMax: 10.5,
    birim: 'mm',
    zorunlu: true
  }
]

const PLAN_DETAY = { plan: PLAN, noktalar: NOKTALAR }

const KAYIT = {
  id: 5,
  planId: 1,
  planAd: 'Gelen Kalite Kontrol',
  noktaId: 12,
  noktaAd: 'Çap',
  uretimEmriId: null,
  lotNo: 'LOT-1',
  ornekAdet: 5,
  olcumDeger: 10.1,
  sonuc: 'UYGUN',
  aciklama: null,
  kaydedenAd: 'Admin',
  olusturmaTarihi: '2026-12-02T10:00:00'
}

const NCR = {
  id: 7,
  ncrNo: 'NCR-001',
  baslik: 'Yüzey çiziği',
  durum: 'ACIK',
  kaynak: 'URETIM',
  sorumluKullaniciId: 2,
  sorumluAd: 'Mehmet Usta',
  hedefTarih: '2026-12-20',
  kapanmaTarihi: null,
  olusturmaTarihi: '2026-12-05T09:00:00'
}

const NCR_DETAY = {
  ...NCR,
  aciklama: 'Detay açıklama',
  kokNeden: 'Kök neden metni',
  duzelticiFaaliyet: 'Düzeltici faaliyet metni',
  onleyiciFaaliyet: 'Önleyici faaliyet metni',
  uretimEmriId: 44,
  urunId: null,
  cariId: null
}

const KULLANICILAR = [{ id: 2, ad: 'Mehmet Usta' }]

describe('Kalite sayfasi (kontrol planlari, kayitlar, NCR)', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.kaliteAPI.ozet.mockResolvedValue({ data: OZET })
    api.kaliteAPI.planlar.mockResolvedValue({
      data: { content: [PLAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.kaliteAPI.plan.mockResolvedValue({ data: PLAN_DETAY })
    api.kaliteAPI.planOlustur.mockResolvedValue({ data: { plan: { ...PLAN, id: 2 }, noktalar: [] } })
    api.kaliteAPI.planGuncelle.mockResolvedValue({ data: PLAN_DETAY })
    api.kaliteAPI.planSil.mockResolvedValue({ data: { durum: 'SILINDI' } })
    api.kaliteAPI.kayitlar.mockResolvedValue({
      data: { content: [KAYIT], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.kaliteAPI.kayitOlustur.mockResolvedValue({ data: KAYIT })
    api.kaliteAPI.kayitSil.mockResolvedValue({ data: { durum: 'SILINDI' } })
    api.kaliteAPI.ncrListe.mockResolvedValue({
      data: { content: [NCR], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.kaliteAPI.ncr.mockResolvedValue({ data: NCR_DETAY })
    api.kaliteAPI.ncrOlustur.mockResolvedValue({ data: NCR_DETAY })
    api.kaliteAPI.ncrGuncelle.mockResolvedValue({ data: NCR_DETAY })
    api.kaliteAPI.ncrDurumGuncelle.mockImplementation(async (_id, body) => ({
      data: { ...NCR_DETAY, durum: body.durum }
    }))
    api.kaliteAPI.kullanicilar.mockResolvedValue({ data: KULLANICILAR })
  })

  it('ozet KPI, plan listesi ve desteklenen durumlari yukler', async () => {
    const w = await kur()
    expect(api.kaliteAPI.ozet).toHaveBeenCalled()
    expect(api.kaliteAPI.planlar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })

    const kpi = w.get('[data-test="kalite-kpi"]')
    expect(kpi.text()).toContain('Plan')
    expect(kpi.text()).toContain('Uygunluk Oranı')
    expect(kpi.text()).toContain('83,3%')
    expect(kpi.text()).toContain('Açık NCR')

    const satir = w.get('[data-test="plan-satir-1"]')
    expect(satir.text()).toContain('KP-001')
    expect(satir.text()).toContain('Gelen Kalite Kontrol')
    expect(satir.text()).toContain('Aktif')
    expect(satir.text()).toContain('2 nokta')
    expect(satir.text()).toContain('5 kayıt')
    w.unmount()
  })

  it('plan olusturur, dogrulama yapar ve duzenlemede nokta id lerini korur', async () => {
    const w = await kur()
    await w.get('[data-test="kalite-yeni-plan"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="plan-form"]').exists()).toBe(true)

    await w.get('[data-test="plan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.planOlustur).not.toHaveBeenCalled()
    expect(w.find('[data-test="plan-form"]').text()).toContain('Plan adı zorunludur.')

    await w.get('[data-test="plan-ad"]').setValue('Yeni Plan')
    await w.get('[data-test="nokta-ad-0"]').setValue('Ölçüm')
    await w.get('[data-test="nokta-tur-0"]').setValue('OLCUM')
    await w.get('[data-test="nokta-hedef-0"]').setValue('10')
    await w.get('[data-test="nokta-min-0"]').setValue('9.5')
    await w.get('[data-test="nokta-maks-0"]').setValue('10.5')
    await w.get('[data-test="nokta-birim-0"]').setValue('mm')
    await w.get('[data-test="nokta-zorunlu-0"]').setValue(true)

    await w.get('[data-test="nokta-ekle"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="nokta-ad-1"]').setValue('Görsel kontrol')
    await w.get('[data-test="nokta-tur-1"]').setValue('GORSEL')

    await w.get('[data-test="plan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.planOlustur).toHaveBeenCalledWith({
      ad: 'Yeni Plan',
      aciklama: null,
      urunId: null,
      receteId: null,
      noktalar: [
        {
          ad: 'Ölçüm',
          aciklama: null,
          kontrolTuru: 'OLCUM',
          hedefDeger: '10',
          toleransMin: 9.5,
          toleransMax: 10.5,
          birim: 'mm',
          zorunlu: true
        },
        {
          ad: 'Görsel kontrol',
          aciklama: null,
          kontrolTuru: 'GORSEL',
          hedefDeger: null,
          toleransMin: null,
          toleransMax: null,
          birim: null,
          zorunlu: false
        }
      ]
    })
    expect(toast.basarili).toHaveBeenCalledWith('Kontrol planı oluşturuldu.')
    expect(w.find('[data-test="plan-form-dialog"]').exists()).toBe(false)

    // Duzenleme: mevcut nokta id'leri govdede korunur.
    await w.get('[data-test="plan-duzenle-1"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.plan).toHaveBeenCalledWith(1)
    expect(w.get('[data-test="plan-ad"]').element.value).toBe('Gelen Kalite Kontrol')
    await w.get('[data-test="nokta-ekle"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="nokta-ad-2"]').setValue('Ek kontrol')
    await w.get('[data-test="plan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.planGuncelle).toHaveBeenCalled()
    const [guncelleId, govde] = api.kaliteAPI.planGuncelle.mock.calls.at(-1)
    expect(guncelleId).toBe(1)
    expect(govde.noktalar).toHaveLength(3)
    expect(govde.noktalar[0].id).toBe(11)
    expect(govde.noktalar[1].id).toBe(12)
    expect(govde.noktalar[2].id).toBeUndefined()
    expect(govde.noktalar[2].ad).toBe('Ek kontrol')
    expect(toast.basarili).toHaveBeenCalledWith('Kontrol planı güncellendi.')
    w.unmount()
  })

  it('plan detayini acar, kayit ekler, filtreler ve siler', async () => {
    const w = await kur()
    await w.get('[data-test="plan-detay-1"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.plan).toHaveBeenCalledWith(1)
    expect(api.kaliteAPI.kayitlar).toHaveBeenCalledWith({ planId: 1, sayfa: 0, boyut: 20 })
    const detay = w.get('[data-test="plan-detay-dialog"]')
    expect(detay.text()).toContain('Gelen Kalite Kontrol')
    expect(detay.text()).toContain('Çap')
    expect(detay.text()).toContain('9.5 – 10.5')
    expect(w.get('[data-test="plan-noktalar"]').text()).toContain('Görsel kontrol')
    expect(w.get('[data-test="plan-kayitlar"]').text()).toContain('LOT-1')
    expect(w.get('[data-test="plan-kayitlar"]').text()).toContain('Uygun')

    await w.get('[data-test="kalite-tab-kayitlar"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.kayitlar).toHaveBeenLastCalledWith({ sayfa: 0, boyut: 20 })
    expect(w.get('[data-test="kayit-satir-5"]').text()).toContain('LOT-1')
    expect(w.get('[data-test="kayit-satir-5"]').text()).toContain('Uygun')

    await w.get('[data-test="kayit-filtre-sonuc"]').setValue('UYGUN')
    await flushPromises()
    expect(api.kaliteAPI.kayitlar).toHaveBeenLastCalledWith({ sayfa: 0, boyut: 20, sonuc: 'UYGUN' })

    await w.get('[data-test="kalite-yeni-kayit"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="kayit-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.kayitOlustur).not.toHaveBeenCalled()
    expect(w.get('[data-test="kayit-form"]').text()).toContain('Plan zorunludur.')

    await w.get('[data-test="kayit-plan"]').setValue('1')
    await flushPromises()
    await w.get('[data-test="kayit-nokta"]').setValue('12')
    await flushPromises()
    expect(w.get('[data-test="kayit-form"]').text()).toContain('Hedef: 10 mm')
    expect(w.get('[data-test="kayit-form"]').text()).toContain('Tolerans: 9.5 – 10.5')

    await w.get('[data-test="kayit-lot"]').setValue('LOT-9')
    await w.get('[data-test="kayit-ornek"]').setValue('3')
    await w.get('[data-test="kayit-olcum"]').setValue('10.2')
    await w.get('[data-test="kayit-sonuc"]').setValue('UYGUN')
    await w.get('[data-test="kayit-aciklama"]').setValue('Kontrol tamam')
    await w.get('[data-test="kayit-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.kayitOlustur).toHaveBeenCalledWith({
      planId: 1,
      noktaId: 12,
      uretimEmriId: null,
      lotNo: 'LOT-9',
      ornekAdet: 3,
      olcumDeger: 10.2,
      sonuc: 'UYGUN',
      aciklama: 'Kontrol tamam'
    })
    expect(toast.basarili).toHaveBeenCalledWith('Kontrol kaydı oluşturuldu.')

    await w.get('[data-test="kayit-sil-5"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.kaliteAPI.kayitSil).not.toHaveBeenCalled()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.kayitSil).toHaveBeenCalledWith(5)
    expect(toast.basarili).toHaveBeenCalledWith('Kayıt silindi.')
    w.unmount()
  })

  it('NCR olusturur, detayi acar, iptal onayi ister ve durum gecislerini uygular', async () => {
    const w = await kur()
    await w.get('[data-test="kalite-tab-ncr"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.ncrListe).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(w.get('[data-test="ncr-satir-7"]').text()).toContain('NCR-001')
    expect(w.get('[data-test="ncr-satir-7"]').text()).toContain('Yüzey çiziği')

    await w.get('[data-test="ncr-filtre-durum"]').setValue('ACIK')
    await flushPromises()
    expect(api.kaliteAPI.ncrListe).toHaveBeenLastCalledWith({ sayfa: 0, boyut: 20, durum: 'ACIK' })

    await w.get('[data-test="kalite-yeni-ncr"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="ncr-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.ncrOlustur).not.toHaveBeenCalled()
    expect(w.get('[data-test="ncr-form"]').text()).toContain('Başlık zorunludur.')

    await w.get('[data-test="ncr-baslik"]').setValue('Yüzey çiziği 2')
    await w.get('[data-test="ncr-kaynak"]').setValue('KALITE')
    await w.get('[data-test="ncr-sorumlu"]').setValue('2')
    await w.get('[data-test="ncr-kok-neden"]').setValue('Takım aşınması')
    await w.get('[data-test="ncr-duzeltici"]').setValue('Takım değişimi')
    await w.get('[data-test="ncr-hedef-tarih"]').setValue('2026-12-25')
    await w.get('[data-test="ncr-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.ncrOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        baslik: 'Yüzey çiziği 2',
        kaynak: 'KALITE',
        sorumluKullaniciId: 2,
        kokNeden: 'Takım aşınması',
        duzelticiFaaliyet: 'Takım değişimi',
        hedefTarih: '2026-12-25'
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('NCR oluşturuldu.')

    await w.get('[data-test="ncr-detay-7"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.ncr).toHaveBeenCalledWith(7)
    const detay = w.get('[data-test="ncr-detay-dialog"]')
    expect(detay.text()).toContain('NCR-001')
    expect(detay.text()).toContain('Yüzey çiziği')
    expect(detay.text()).toContain('Kök neden metni')
    expect(detay.text()).toContain('Düzeltici faaliyet metni')

    // Iptal onayi ister, vazgecince cagri yapilmaz.
    await w.get('[data-test="ncr-durum-IPTAL"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.kaliteAPI.ncrDurumGuncelle).not.toHaveBeenCalled()
    await w.get('[data-test="onay-vazgec"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.ncrDurumGuncelle).not.toHaveBeenCalled()

    await w.get('[data-test="ncr-durum-INCELEME"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.ncrDurumGuncelle).toHaveBeenCalledWith(7, { durum: 'INCELEME' })
    expect(toast.basarili).toHaveBeenCalledWith('NCR durumu güncellendi.')

    await w.get('[data-test="ncr-durum-DUZELTME"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.ncrDurumGuncelle).toHaveBeenLastCalledWith(7, { durum: 'DUZELTME' })

    await w.get('[data-test="ncr-durum-KAPALI"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.kaliteAPI.ncrDurumGuncelle).toHaveBeenCalledTimes(2)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.kaliteAPI.ncrDurumGuncelle).toHaveBeenLastCalledWith(7, { durum: 'KAPALI' })
    expect(w.get('[data-test="ncr-detay-dialog"]').text()).toContain('Kapatılan veya iptal edilen NCR düzenlenemez.')
    expect(w.find('[data-test="ncr-durum-IPTAL"]').exists()).toBe(false)
    w.unmount()
  })
})
