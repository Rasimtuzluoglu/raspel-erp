import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    plmAPI: {
      ozet: f(),
      urunler: f(),
      revizyonlar: f(),
      revizyonOlustur: f(),
      revizyon: f(),
      revizyonGuncelle: f(),
      revizyonDurumGuncelle: f(),
      talepler: f(),
      talepOlustur: f(),
      talep: f(),
      talepGuncelle: f(),
      talepDurumGuncelle: f(),
      dokumanlar: f(),
      dokumanOlustur: f(),
      dokuman: f(),
      dokumanGuncelle: f(),
      dokumanDurumGuncelle: f(),
      dokumanYeniVersiyon: f(),
      dokumanGecmis: f(),
      dokumanSil: f(),
      kullanicilar: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Plm from '../Plm.vue'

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
  emits: ['update:modelValue', 'change', 'filter'],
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
  const wrapper = mount(Plm, {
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
  revizyonSayisi: 3,
  aktifRevizyon: 1,
  talepAcik: 2,
  talepOnayda: 1,
  talepToplam: 5,
  dokumanSayisi: 4,
  yayindaDokuman: 2
}

const URUNLER = [
  { id: 1, ad: 'Redüktör', kod: 'URN-001' },
  { id: 2, ad: 'Pompa', kod: 'URN-002' }
]

const REVIZYON = {
  id: 1,
  urunId: 1,
  urunAd: 'Redüktör',
  revizyonKodu: 'REV-A',
  ad: 'İlk revizyon',
  durum: 'TASLAK',
  gecerlilikTarihi: '2027-01-01',
  kalemSayisi: 2,
  olusturmaTarihi: '2026-12-01T09:00:00'
}

const REVIZYON_2 = {
  ...REVIZYON,
  id: 2,
  revizyonKodu: 'REV-B',
  ad: 'İkinci revizyon'
}

const REVIZYON_DETAY = {
  revizyon: { ...REVIZYON },
  kalemler: [
    {
      id: 11,
      hammaddeId: 5,
      hammaddeAd: 'Çelik',
      aciklama: 'Gövde',
      miktar: 2,
      birim: 'kg',
      fireOrani: 5,
      sira: 1
    }
  ]
}

const TALEP = {
  id: 30,
  talepNo: 'ECR-001',
  baslik: 'Motor değişimi',
  durum: 'ONAYLANDI',
  oncelik: 'YUKSEK',
  kaynak: 'MUHENDISLIK',
  urunId: 1,
  urunAd: 'Redüktör',
  hedefTarih: '2027-02-01',
  olusturmaTarihi: '2026-12-03T09:00:00'
}

const TALEP_DETAY = {
  ...TALEP,
  aciklama: 'Talep açıklaması',
  mevcutRevizyonId: 1,
  hedefRevizyonId: 2,
  gerekce: 'Verimlilik artışı',
  etkiAnalizi: 'Üretim hattı etkilenir',
  sorumluKullaniciId: 2
}

const DOKUMAN = {
  id: 40,
  urunId: 1,
  urunAd: 'Redüktör',
  kod: 'DOK-001',
  ad: 'Montaj resmi',
  tip: 'TEKNIK_RESIM',
  versiyon: 1,
  durum: 'TASLAK',
  revizyonId: 1,
  belgeId: 100,
  oncekiDokumanId: null,
  aciklama: 'Montaj çizimi',
  olusturmaTarihi: '2026-12-04T09:00:00'
}

const DOKUMAN_V2 = {
  ...DOKUMAN,
  id: 41,
  versiyon: 2,
  ad: 'Montaj resmi v2',
  durum: 'TASLAK',
  oncekiDokumanId: 40
}

const GECMIS = [
  { ...DOKUMAN_V2, olusturmaTarihi: '2026-12-06T09:00:00' },
  { ...DOKUMAN }
]

const KULLANICILAR = [{ id: 2, ad: 'Mehmet Mühendis' }]

describe('PLM sayfasi (revizyonlar, degisiklik talepleri, dokumanlar)', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.plmAPI.ozet.mockResolvedValue({ data: OZET })
    api.plmAPI.urunler.mockResolvedValue({ data: URUNLER })
    api.plmAPI.revizyonlar.mockResolvedValue({
      data: { content: [REVIZYON, REVIZYON_2], totalElements: 2, totalPages: 1, number: 0, size: 20 }
    })
    api.plmAPI.revizyon.mockResolvedValue({ data: REVIZYON_DETAY })
    api.plmAPI.revizyonOlustur.mockResolvedValue({
      data: { revizyon: { ...REVIZYON, id: 3, revizyonKodu: 'REV-B' }, kalemler: [] }
    })
    api.plmAPI.revizyonGuncelle.mockResolvedValue({ data: REVIZYON_DETAY })
    api.plmAPI.revizyonDurumGuncelle.mockImplementation(async (_id, body) => ({
      data: { revizyon: { ...REVIZYON, durum: body.durum }, kalemler: REVIZYON_DETAY.kalemler }
    }))
    api.plmAPI.talepler.mockResolvedValue({
      data: { content: [TALEP], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.plmAPI.talep.mockResolvedValue({ data: TALEP_DETAY })
    api.plmAPI.talepOlustur.mockResolvedValue({ data: { ...TALEP_DETAY, id: 31, talepNo: 'ECR-002', durum: 'ACIK' } })
    api.plmAPI.talepGuncelle.mockResolvedValue({ data: TALEP_DETAY })
    api.plmAPI.talepDurumGuncelle.mockImplementation(async (_id, body) => ({
      data: { ...TALEP_DETAY, durum: body.durum }
    }))
    api.plmAPI.dokumanlar.mockResolvedValue({
      data: { content: [DOKUMAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.plmAPI.dokuman.mockResolvedValue({ data: DOKUMAN })
    api.plmAPI.dokumanGuncelle.mockResolvedValue({ data: DOKUMAN })
    api.plmAPI.dokumanDurumGuncelle.mockImplementation(async (_id, body) => ({
      data: { ...DOKUMAN, durum: body.durum }
    }))
    api.plmAPI.dokumanYeniVersiyon.mockResolvedValue({ data: DOKUMAN_V2 })
    api.plmAPI.dokumanGecmis.mockResolvedValue({ data: GECMIS })
    api.plmAPI.dokumanSil.mockResolvedValue({ data: { durum: 'SILINDI' } })
    api.plmAPI.kullanicilar.mockResolvedValue({ data: KULLANICILAR })
  })

  it('KPI, revizyon listesi ve yeni revizyon olusturma (BOM kalemleri)', async () => {
    const w = await kur()
    expect(api.plmAPI.ozet).toHaveBeenCalled()
    expect(api.plmAPI.revizyonlar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(api.plmAPI.urunler).toHaveBeenCalled()

    const kpi = w.get('[data-test="plm-kpi"]')
    expect(kpi.text()).toContain('Revizyon')
    expect(kpi.text()).toContain('Açık Talep')
    expect(kpi.text()).toContain('Yayında Doküman')

    const satir = w.get('[data-test="revizyon-satir-1"]')
    expect(satir.text()).toContain('REV-A')
    expect(satir.text()).toContain('Redüktör')
    expect(satir.text()).toContain('Taslak')
    expect(satir.text()).toContain('2 kalem')

    await w.get('[data-test="plm-yeni-revizyon"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="revizyon-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.revizyonOlustur).not.toHaveBeenCalled()
    const form = w.get('[data-test="revizyon-form"]')
    expect(form.text()).toContain('Ürün zorunludur.')
    expect(form.text()).toContain('Revizyon kodu zorunludur.')
    expect(form.text()).toContain('Ad zorunludur.')

    await w.get('[data-test="revizyon-urun"]').setValue('1')
    await w.get('[data-test="revizyon-kod"]').setValue('REV-B')
    await w.get('[data-test="revizyon-ad"]').setValue('İkinci revizyon')
    await w.get('[data-test="revizyon-gecerlilik"]').setValue('2027-03-01')
    await w.get('[data-test="revizyon-aciklama"]').setValue('BOM güncellendi')
    await w.get('[data-test="revizyon-kalem-hammadde-0"]').setValue('5')
    await w.get('[data-test="revizyon-kalem-aciklama-0"]').setValue('Gövde')
    await w.get('[data-test="revizyon-kalem-miktar-0"]').setValue('2')
    await w.get('[data-test="revizyon-kalem-birim-0"]').setValue('kg')
    await w.get('[data-test="revizyon-kalem-fire-0"]').setValue('5')
    await w.get('[data-test="revizyon-kalem-sira-0"]').setValue('1')

    await w.get('[data-test="revizyon-kalem-ekle"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="revizyon-kalem-aciklama-1"]').setValue('Kapak')
    await w.get('[data-test="revizyon-kalem-miktar-1"]').setValue('1')

    await w.get('[data-test="revizyon-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.revizyonOlustur).toHaveBeenCalledWith({
      urunId: 1,
      revizyonKodu: 'REV-B',
      ad: 'İkinci revizyon',
      aciklama: 'BOM güncellendi',
      gecerlilikTarihi: '2027-03-01',
      kalemler: [
        { hammaddeId: 5, aciklama: 'Gövde', miktar: 2, birim: 'kg', fireOrani: 5, sira: 1 },
        { hammaddeId: null, aciklama: 'Kapak', miktar: 1, birim: null, fireOrani: 0, sira: 2 }
      ]
    })
    expect(toast.basarili).toHaveBeenCalledWith('Revizyon oluşturuldu.')
    w.unmount()
  })

  it('revizyon detayini acar ve durum gecislerini onayla uygular', async () => {
    const w = await kur()
    await w.get('[data-test="revizyon-detay-1"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.revizyon).toHaveBeenCalledWith(1)
    const detay = w.get('[data-test="revizyon-detay-dialog"]')
    expect(detay.text()).toContain('REV-A')
    expect(detay.text()).toContain('Redüktör')
    expect(w.get('[data-test="revizyon-bom"]').text()).toContain('Çelik')
    expect(w.get('[data-test="revizyon-bom"]').text()).toContain('Gövde')

    await w.get('[data-test="revizyon-durum-ONAYDA"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.revizyonDurumGuncelle).toHaveBeenCalledWith(1, { durum: 'ONAYDA' })
    expect(toast.basarili).toHaveBeenCalledWith('Revizyon durumu güncellendi.')

    await w.get('[data-test="revizyon-durum-AKTIF"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.plmAPI.revizyonDurumGuncelle).toHaveBeenCalledTimes(1)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.revizyonDurumGuncelle).toHaveBeenLastCalledWith(1, { durum: 'AKTIF' })

    await w.get('[data-test="revizyon-durum-ARSIV"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.revizyonDurumGuncelle).toHaveBeenLastCalledWith(1, { durum: 'ARSIV' })
    expect(w.find('[data-test="revizyon-durum-ARSIV"]').exists()).toBe(false)
    w.unmount()
  })

  it('yeni talep formu urune gore revizyon listeler ve talep olusturur', async () => {
    const w = await kur()
    await w.get('[data-test="plm-tab-talepler"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.talepler).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(w.get('[data-test="talep-satir-30"]').text()).toContain('ECR-001')
    expect(w.get('[data-test="talep-satir-30"]').text()).toContain('Motor değişimi')

    await w.get('[data-test="plm-yeni-talep"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="talep-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.talepOlustur).not.toHaveBeenCalled()
    expect(w.get('[data-test="talep-form"]').text()).toContain('Başlık zorunludur.')

    await w.get('[data-test="talep-baslik"]').setValue('Rulman değişimi')
    await w.get('[data-test="talep-kaynak"]').setValue('URETIM')
    await w.get('[data-test="talep-urun"]').setValue('1')
    await flushPromises()
    expect(api.plmAPI.revizyonlar).toHaveBeenLastCalledWith({ urunId: 1, sayfa: 0, boyut: 100 })
    await w.get('[data-test="talep-mevcut-revizyon"]').setValue('1')
    await w.get('[data-test="talep-hedef-revizyon"]').setValue('2')
    await w.get('[data-test="talep-gerekce"]').setValue('Ömür artışı')
    await w.get('[data-test="talep-etki"]').setValue('Montaj hattı')
    await w.get('[data-test="talep-oncelik"]').setValue('YUKSEK')
    await w.get('[data-test="talep-sorumlu"]').setValue('2')
    await w.get('[data-test="talep-hedef-tarih"]').setValue('2027-02-15')
    await w.get('[data-test="talep-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.talepOlustur).toHaveBeenCalledWith({
      baslik: 'Rulman değişimi',
      aciklama: null,
      kaynak: 'URETIM',
      urunId: 1,
      mevcutRevizyonId: 1,
      hedefRevizyonId: 2,
      gerekce: 'Ömür artışı',
      etkiAnalizi: 'Montaj hattı',
      oncelik: 'YUKSEK',
      sorumluKullaniciId: 2,
      hedefTarih: '2027-02-15'
    })
    expect(toast.basarili).toHaveBeenCalledWith('Değişiklik talebi oluşturuldu.')
    w.unmount()
  })

  it('talep detayinda Uygula onayla calisir; hedef revizyon yoksa backend hatasi toast gosterilir', async () => {
    const w = await kur()
    await w.get('[data-test="plm-tab-talepler"]').trigger('click')
    await flushPromises()

    await w.get('[data-test="talep-detay-30"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.talep).toHaveBeenCalledWith(30)
    const detay = w.get('[data-test="talep-detay-dialog"]')
    expect(detay.text()).toContain('ECR-001')
    expect(detay.text()).toContain('Motor değişimi')
    expect(detay.text()).toContain('Verimlilik artışı')
    expect(detay.text()).toContain('Üretim hattı etkilenir')

    await w.get('[data-test="talep-durum-UYGULANDI"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.plmAPI.talepDurumGuncelle).not.toHaveBeenCalled()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.talepDurumGuncelle).toHaveBeenCalledWith(30, { durum: 'UYGULANDI' })
    expect(toast.basarili).toHaveBeenCalledWith('Talep durumu güncellendi.')
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(false)
    w.unmount()

    // Hedef revizyon yoksa backend 400 mesaji toast olarak gosterilir.
    api.plmAPI.talepDurumGuncelle.mockRejectedValueOnce({
      response: { data: { message: 'Hedef revizyon zorunludur.' } }
    })
    const w2 = await kur()
    await w2.get('[data-test="plm-tab-talepler"]').trigger('click')
    await flushPromises()
    await w2.get('[data-test="talep-detay-30"]').trigger('click')
    await flushPromises()
    await w2.get('[data-test="talep-durum-UYGULANDI"]').trigger('click')
    await flushPromises()
    await w2.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(toast.hata).toHaveBeenCalledWith('Hedef revizyon zorunludur.')
    expect(w2.find('[data-test="onay-dialog"]').exists()).toBe(false)
    w2.unmount()
  })

  it('dokuman detayi, yayinlama, yeni versiyon, gecmis ve taslak silme akisini yonetir', async () => {
    const w = await kur()
    await w.get('[data-test="plm-tab-dokumanlar"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.dokumanlar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const satir = w.get('[data-test="dokuman-satir-40"]')
    expect(satir.text()).toContain('DOK-001')
    expect(satir.text()).toContain('Montaj resmi')
    expect(satir.text()).toContain('Teknik Resim')
    expect(satir.text()).toContain('Taslak')

    await w.get('[data-test="dokuman-detay-40"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.dokuman).toHaveBeenCalledWith(40)
    expect(api.plmAPI.dokumanGecmis).toHaveBeenCalledWith(40)
    const detay = w.get('[data-test="dokuman-detay-dialog"]')
    expect(detay.text()).toContain('DOK-001')
    expect(detay.text()).toContain('Montaj resmi')
    const gecmis = w.get('[data-test="dokuman-gecmis"]')
    expect(gecmis.text()).toContain('Montaj resmi v2')
    expect(gecmis.text()).toContain('2')

    await w.get('[data-test="dokuman-yayinla"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.plmAPI.dokumanDurumGuncelle).not.toHaveBeenCalled()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.dokumanDurumGuncelle).toHaveBeenCalledWith(40, { durum: 'YAYINDA' })
    expect(toast.basarili).toHaveBeenCalledWith('Doküman durumu güncellendi.')

    await w.get('[data-test="dokuman-yeni-versiyon"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="versiyon-form"]').exists()).toBe(true)
    await w.get('[data-test="versiyon-ad"]').setValue('')
    await w.get('[data-test="versiyon-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.dokumanYeniVersiyon).not.toHaveBeenCalled()
    expect(w.get('[data-test="versiyon-form"]').text()).toContain('Ad zorunludur.')

    await w.get('[data-test="versiyon-ad"]').setValue('Montaj resmi v2')
    await w.get('[data-test="versiyon-tip"]').setValue('TEST_RAPORU')
    await w.get('[data-test="versiyon-belge"]').setValue('101')
    await w.get('[data-test="versiyon-aciklama"]').setValue('Revize edildi')
    await w.get('[data-test="versiyon-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.dokumanYeniVersiyon).toHaveBeenCalledWith(40, {
      ad: 'Montaj resmi v2',
      tip: 'TEST_RAPORU',
      belgeId: 101,
      aciklama: 'Revize edildi'
    })
    expect(toast.basarili).toHaveBeenCalledWith('Yeni versiyon oluşturuldu.')
    expect(api.plmAPI.dokumanGecmis).toHaveBeenLastCalledWith(41)
    expect(w.get('[data-test="dokuman-detay-dialog"]').text()).toContain('Montaj resmi v2')

    await w.get('[data-test="dokuman-sil"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.plmAPI.dokumanSil).not.toHaveBeenCalled()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.plmAPI.dokumanSil).toHaveBeenCalledWith(41)
    expect(toast.basarili).toHaveBeenCalledWith('Doküman silindi.')
    expect(w.find('[data-test="dokuman-detay-dialog"]').exists()).toBe(false)
    w.unmount()
  })
})
