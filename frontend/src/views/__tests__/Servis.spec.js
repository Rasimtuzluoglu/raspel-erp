import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    servisAPI: {
      ozet: f(),
      isEmirleri: f(),
      isEmriOlustur: f(),
      isEmri: f(),
      isEmriGuncelle: f(),
      durumGuncelle: f(),
      kalemEkle: f(),
      kalemSil: f(),
      kullanicilar: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Servis from '../Servis.vue'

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
  const wrapper = mount(Servis, {
    global: {
      plugins: [pinia, PrimeVue, i18n],
      stubs: {
        Button: ButtonStub,
        InputText: InputTextStub,
        Textarea: TextareaStub,
        Select: SelectStub,
        InputNumber: InputNumberStub,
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
  acik: 3,
  planlanan: 2,
  yolda: 1,
  sahada: 1,
  tamamlanan: 5,
  gecikmis: 1,
  bugun: 2,
  toplam: 10
}

const IS_EMRI = {
  id: 10,
  isEmriNo: 'SE-1001',
  baslik: 'Klima arizasi',
  durum: 'YENI',
  oncelik: 'YUKSEK',
  musteriAd: 'Acme Ltd.',
  cihazAdi: 'Klima',
  atananKullaniciId: 2,
  atananAd: 'Mehmet Usta',
  randevuBaslangic: '2099-01-02T10:00:00',
  randevuBitis: '2099-01-02T12:00:00',
  slaHedef: '2099-01-03T10:00:00',
  gecikmis: false,
  ucret: 1500,
  olusturmaTarihi: '2026-12-01T09:00:00'
}

const DETAY = {
  isEmri: {
    ...IS_EMRI,
    aciklama: 'Detay aciklama',
    iletisimTelefon: '05551112233',
    adres: 'Ornek Mah. 1',
    cihazSeriNo: 'SN-1',
    garantiBitis: '2099-12-31',
    slaDakika: 240,
    notlar: 'Notlar',
    cariId: null,
    olusturanAd: 'Admin',
    guncellemeTarihi: '2026-12-01T09:30:00',
    tamamlanmaTarihi: null
  },
  kalemler: [
    {
      id: 1,
      tur: 'HIZMET',
      stokId: null,
      aciklama: 'Bakim',
      adet: 1,
      birimFiyat: 500,
      kdvOrani: 20,
      toplam: 600,
      stokDusuldu: false
    }
  ],
  olaylar: [
    {
      id: 1,
      tur: 'OLUSTURULDU',
      aciklama: 'Is emri olusturuldu',
      kullaniciAd: 'Admin',
      olusturmaTarihi: '2026-12-01T09:00:00'
    }
  ]
}

const KULLANICILAR = [{ id: 2, ad: 'Mehmet Usta' }]

describe('Servis sayfasi (teknik servis is emirleri)', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.servisAPI.ozet.mockResolvedValue({ data: OZET })
    api.servisAPI.isEmirleri.mockResolvedValue({
      data: { content: [IS_EMRI], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.servisAPI.kullanicilar.mockResolvedValue({ data: KULLANICILAR })
    api.servisAPI.isEmri.mockResolvedValue({ data: DETAY })
    api.servisAPI.isEmriOlustur.mockResolvedValue({
      data: { ...DETAY, isEmri: { ...DETAY.isEmri, id: 11, isEmriNo: 'SE-1002' } }
    })
    api.servisAPI.isEmriGuncelle.mockResolvedValue({ data: DETAY })
    api.servisAPI.durumGuncelle.mockImplementation(async (_id, body) => ({
      data: { ...DETAY, isEmri: { ...DETAY.isEmri, durum: body.durum } }
    }))
    api.servisAPI.kalemEkle.mockResolvedValue({
      data: {
        ...DETAY,
        kalemler: [
          ...DETAY.kalemler,
          {
            id: 2,
            tur: 'PARCA',
            stokId: null,
            aciklama: 'Filtre',
            adet: 2,
            birimFiyat: 250,
            kdvOrani: 20,
            toplam: 600,
            stokDusuldu: false
          }
        ]
      }
    })
    api.servisAPI.kalemSil.mockResolvedValue({ data: DETAY })
  })

  it('ozet KPI, is emri listesi ve kullanicilari yukler; filtre uygular', async () => {
    const w = await kur()
    expect(api.servisAPI.ozet).toHaveBeenCalled()
    expect(api.servisAPI.isEmirleri).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(api.servisAPI.kullanicilar).toHaveBeenCalled()

    const kpi = w.get('[data-test="servis-kpi"]')
    expect(kpi.text()).toContain('Açık')
    expect(kpi.text()).toContain('Gecikmiş')
    expect(kpi.text()).toContain('Bugün')

    const satir = w.get('[data-test="servis-satir-10"]')
    expect(satir.text()).toContain('SE-1001')
    expect(satir.text()).toContain('Klima arizasi')
    expect(satir.text()).toContain('Acme Ltd.')
    expect(satir.text()).toContain('Mehmet Usta')
    expect(satir.text()).toContain('Yüksek')
    expect(satir.text()).toContain('Yeni')

    await w.get('[data-test="servis-filtre-durum"]').setValue('YENI')
    await flushPromises()
    expect(api.servisAPI.isEmirleri).toHaveBeenLastCalledWith({ sayfa: 0, boyut: 20, durum: 'YENI' })
    w.unmount()
  })

  it('yeni is emri olusturur ve dogrulama yapar', async () => {
    const w = await kur()
    await w.get('[data-test="servis-yeni"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="servis-form"]').exists()).toBe(true)

    await w.get('[data-test="servis-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.isEmriOlustur).not.toHaveBeenCalled()
    expect(w.find('[data-test="servis-form"]').text()).toContain('Başlık zorunludur.')

    await w.get('[data-test="servis-baslik"]').setValue('Yeni is emri')
    await w.get('[data-test="servis-musteri"]').setValue('Beta A.S.')
    await w.get('[data-test="servis-cihaz"]').setValue('Kombi')
    await w.get('[data-test="servis-oncelik"]').setValue('ACIL')
    await w.get('[data-test="servis-atanan"]').setValue('2')
    await w.get('[data-test="servis-randevu-baslangic"]').setValue('2099-02-01T09:00')
    await w.get('[data-test="servis-randevu-bitis"]').setValue('2099-02-01T11:00')
    await w.get('[data-test="servis-sla"]').setValue('180')
    await w.get('[data-test="servis-notlar"]').setValue('Kapida bekleme')
    await w.get('[data-test="servis-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.servisAPI.isEmriOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        baslik: 'Yeni is emri',
        musteriAd: 'Beta A.S.',
        cihazAdi: 'Kombi',
        oncelik: 'ACIL',
        atananKullaniciId: 2,
        randevuBaslangic: '2099-02-01T09:00:00',
        randevuBitis: '2099-02-01T11:00:00',
        slaDakika: 180,
        notlar: 'Kapida bekleme'
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('İş emri oluşturuldu.')
    expect(w.find('[data-test="servis-form-dialog"]').exists()).toBe(false)
    w.unmount()
  })

  it('detayi acar, durum gecislerini ve onayli tamamlamayi uygular', async () => {
    const w = await kur()
    await w.get('[data-test="servis-detay-10"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.isEmri).toHaveBeenCalledWith(10)
    const detay = w.get('[data-test="servis-detay-dialog"]')
    expect(detay.text()).toContain('SE-1001')
    expect(detay.text()).toContain('Detay aciklama')
    expect(w.get('[data-test="servis-kalemler"]').text()).toContain('Bakim')
    expect(w.get('[data-test="servis-olaylar"]').text()).toContain('Is emri olusturuldu')

    await w.get('[data-test="servis-durum-PLANLANDI"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.durumGuncelle).toHaveBeenCalledWith(10, { durum: 'PLANLANDI' })
    expect(toast.basarili).toHaveBeenCalledWith('Durum güncellendi.')

    await w.get('[data-test="servis-durum-YOLDA"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="servis-durum-SAHADA"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.durumGuncelle).toHaveBeenLastCalledWith(10, { durum: 'SAHADA' })

    await w.get('[data-test="servis-durum-TAMAMLANDI"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.servisAPI.durumGuncelle).toHaveBeenCalledTimes(3)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.durumGuncelle).toHaveBeenLastCalledWith(10, { durum: 'TAMAMLANDI' })
    w.unmount()
  })

  it('iptal onayi ister ve kalem ekleme/silme akisini yonetir', async () => {
    const w = await kur()
    await w.get('[data-test="servis-detay-10"]').trigger('click')
    await flushPromises()

    await w.get('[data-test="servis-durum-IPTAL"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.durumGuncelle).not.toHaveBeenCalled()
    await w.get('[data-test="onay-vazgec"]').trigger('click')
    await flushPromises()

    await w.get('[data-test="servis-kalem-form"]').trigger('submit')
    await flushPromises()
    expect(api.servisAPI.kalemEkle).not.toHaveBeenCalled()
    expect(w.find('[data-test="servis-kalem-hata"]').exists()).toBe(true)

    await w.get('[data-test="servis-kalem-tur"]').setValue('PARCA')
    await w.get('[data-test="servis-kalem-aciklama"]').setValue('Filtre')
    await w.get('[data-test="servis-kalem-adet"]').setValue('2')
    await w.get('[data-test="servis-kalem-fiyat"]').setValue('250')
    await w.get('[data-test="servis-kalem-kdv"]').setValue('20')
    await w.get('[data-test="servis-kalem-form"]').trigger('submit')
    await flushPromises()
    expect(api.servisAPI.kalemEkle).toHaveBeenCalledWith(10, {
      tur: 'PARCA',
      stokId: null,
      aciklama: 'Filtre',
      adet: 2,
      birimFiyat: 250,
      kdvOrani: 20
    })
    expect(toast.basarili).toHaveBeenCalledWith('Kalem eklendi.')
    expect(w.get('[data-test="servis-kalemler"]').text()).toContain('Filtre')

    await w.get('[data-test="servis-kalem-sil-2"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.kalemSil).toHaveBeenCalledWith(10, 2)
    expect(toast.basarili).toHaveBeenCalledWith('Kalem silindi.')
    w.unmount()
  })

  it('listeden duzenleme acar ve guncelleme gonderir', async () => {
    const w = await kur()
    await w.get('[data-test="servis-duzenle-10"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.isEmri).toHaveBeenCalledWith(10)
    expect(w.find('[data-test="servis-form"]').exists()).toBe(true)
    expect(w.get('[data-test="servis-baslik"]').element.value).toBe('Klima arizasi')

    await w.get('[data-test="servis-baslik"]').setValue('Guncel baslik')
    await w.get('[data-test="servis-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.servisAPI.isEmriGuncelle).toHaveBeenCalledWith(
      10,
      expect.objectContaining({ baslik: 'Guncel baslik', musteriAd: 'Acme Ltd.', oncelik: 'YUKSEK' })
    )
    expect(toast.basarili).toHaveBeenCalledWith('İş emri güncellendi.')
    w.unmount()
  })
})
