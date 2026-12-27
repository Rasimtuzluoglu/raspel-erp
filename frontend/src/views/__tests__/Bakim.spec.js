import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    bakimAPI: {
      ozet: f(),
      ekipmanlar: f(),
      ekipmanOlustur: f(),
      ekipman: f(),
      ekipmanGuncelle: f(),
      ekipmanSil: f(),
      emirler: f(),
      emirOlustur: f(),
      emir: f(),
      emirDurumGuncelle: f(),
      emirKalemEkle: f(),
      emirKalemSil: f(),
      arizalar: f(),
      arizaOlustur: f(),
      ariza: f(),
      arizaDurumGuncelle: f(),
      arizaBakimEmriOlustur: f(),
      kullanicilar: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Bakim from '../Bakim.vue'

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
  const wrapper = mount(Bakim, {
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
  ekipmanSayisi: 5,
  aktifEkipman: 4,
  acikEmir: 2,
  gecikmisEmir: 1,
  arizaliEkipman: 1,
  buHaftaBakim: 3,
  toplamMaliyet: 12500
}

const EKIPMAN = {
  id: 3,
  ekipmanKodu: 'EKP-001',
  ad: 'CNC Torna',
  kategori: 'Tezgah',
  marka: 'Mazak',
  model: 'QT-200',
  seriNo: 'SN-1',
  lokasyon: 'Üretim A',
  durum: 'AKTIF',
  periyodikGun: 30,
  sonBakimTarihi: '2026-11-01',
  sonrakiBakimTarihi: '2026-12-01',
  bakimGecikti: true,
  sorumluKullaniciId: 2
}

const EMIR = {
  id: 10,
  emirNo: 'BE-1001',
  ekipmanId: 3,
  ekipmanAd: 'CNC Torna',
  tur: 'PERIYODIK',
  baslik: 'Aylık bakım',
  durum: 'ACIK',
  oncelik: 'NORMAL',
  planlananTarih: '2026-12-10',
  atananKullaniciId: 2,
  atananAd: 'Mehmet Usta',
  maliyet: 0,
  olusturmaTarihi: '2026-12-01T09:00:00'
}

const ARIZA = {
  id: 20,
  ekipmanId: 3,
  ekipmanAd: 'CNC Torna',
  baslik: 'Titreşim',
  oncelik: 'YUKSEK',
  durum: 'ACIK',
  bildiren: 'Operatör',
  atananKullaniciId: 2,
  atananAd: 'Mehmet Usta',
  baslangicTarihi: '2026-12-05T08:00:00',
  cozumTarihi: null,
  bakimEmriId: null
}

const EKIPMAN_DETAY = {
  ekipman: { ...EKIPMAN, aciklama: 'Tezgah notu' },
  emirler: [EMIR],
  arizalar: [ARIZA]
}

const EMIR_DETAY = {
  emir: { ...EMIR, aciklama: 'Bakım detayı' },
  kalemler: [{ id: 1, tur: 'ISGUCU', aciklama: 'Bakım işçiliği', miktar: 2, birimFiyat: 500, toplam: 1000 }],
  ekipman: {
    id: 3,
    ekipmanKodu: 'EKP-001',
    ad: 'CNC Torna',
    seriNo: 'SN-1',
    lokasyon: 'Üretim A',
    durum: 'AKTIF',
    periyodikGun: 30,
    sonBakimTarihi: '2026-11-01',
    sonrakiBakimTarihi: '2026-12-01'
  }
}

const EMIR_DETAY_KALEMLI = {
  ...EMIR_DETAY,
  kalemler: [
    ...EMIR_DETAY.kalemler,
    { id: 2, tur: 'PARCA', aciklama: 'Rulman', miktar: 1, birimFiyat: 250, toplam: 250 }
  ]
}

const ARIZA_DETAY = {
  ariza: { ...ARIZA, aciklama: 'Ses geliyor' },
  ekipman: { id: 3, ekipmanKodu: 'EKP-001', ad: 'CNC Torna', lokasyon: 'Üretim A', durum: 'ARIZALI' },
  bakimEmri: null
}

const KULLANICILAR = [{ id: 2, ad: 'Mehmet Usta' }]

describe('Bakim sayfasi (ekipmanlar, bakim emirleri, arizalar)', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.bakimAPI.ozet.mockResolvedValue({ data: OZET })
    api.bakimAPI.ekipmanlar.mockResolvedValue({
      data: { content: [EKIPMAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.bakimAPI.ekipman.mockResolvedValue({ data: EKIPMAN_DETAY })
    api.bakimAPI.ekipmanOlustur.mockResolvedValue({
      data: { ekipman: { ...EKIPMAN, id: 4, ad: 'Kompresör' }, emirler: [], arizalar: [] }
    })
    api.bakimAPI.ekipmanGuncelle.mockResolvedValue({ data: EKIPMAN_DETAY })
    api.bakimAPI.ekipmanSil.mockResolvedValue({ data: { durum: 'HURDA' } })
    api.bakimAPI.emirler.mockResolvedValue({
      data: { content: [EMIR], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.bakimAPI.emir.mockResolvedValue({ data: EMIR_DETAY })
    api.bakimAPI.emirOlustur.mockResolvedValue({
      data: { emir: { ...EMIR, id: 11, emirNo: 'BE-1002' }, kalemler: [], ekipman: { id: 3, ekipmanKodu: 'EKP-001', ad: 'CNC Torna' } }
    })
    api.bakimAPI.emirDurumGuncelle.mockImplementation(async (_id, body) => ({
      data: { ...EMIR_DETAY, emir: { ...EMIR_DETAY.emir, durum: body.durum } }
    }))
    api.bakimAPI.emirKalemEkle.mockResolvedValue({ data: EMIR_DETAY_KALEMLI })
    api.bakimAPI.emirKalemSil.mockResolvedValue({ data: EMIR_DETAY })
    api.bakimAPI.arizalar.mockResolvedValue({
      data: { content: [ARIZA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.bakimAPI.ariza.mockResolvedValue({ data: ARIZA_DETAY })
    api.bakimAPI.arizaOlustur.mockResolvedValue({ data: { ...ARIZA, id: 21, baslik: 'Yağ kaçağı' } })
    api.bakimAPI.arizaDurumGuncelle.mockImplementation(async (_id, body) => ({
      data: {
        ...ARIZA_DETAY,
        ariza: { ...ARIZA_DETAY.ariza, durum: body.durum, cozum: body.cozum || null }
      }
    }))
    api.bakimAPI.arizaBakimEmriOlustur.mockResolvedValue({ data: { emirId: 12, emirNo: 'BE-1003' } })
    api.bakimAPI.kullanicilar.mockResolvedValue({ data: KULLANICILAR })
  })

  it('ozet KPI, ekipman listesi, filtre ve hurda onayi', async () => {
    const w = await kur()
    expect(api.bakimAPI.ozet).toHaveBeenCalled()
    expect(api.bakimAPI.ekipmanlar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })

    const kpi = w.get('[data-test="bakim-kpi"]')
    expect(kpi.text()).toContain('Ekipman')
    expect(kpi.text()).toContain('Gecikmiş Emir')
    expect(kpi.text()).toContain('Toplam Maliyet')

    const satir = w.get('[data-test="ekipman-satir-3"]')
    expect(satir.text()).toContain('EKP-001')
    expect(satir.text()).toContain('CNC Torna')
    expect(satir.text()).toContain('Aktif')
    expect(satir.text()).toContain('Gecikmiş')
    expect(satir.text()).toContain('30 gün')
    expect(satir.text()).toContain('Mehmet Usta')

    await w.get('[data-test="ekipman-filtre-durum"]').setValue('ARIZALI')
    await flushPromises()
    expect(api.bakimAPI.ekipmanlar).toHaveBeenLastCalledWith({
      sayfa: 0,
      boyut: 20,
      durum: 'ARIZALI'
    })

    await w.get('[data-test="ekipman-sil-3"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.bakimAPI.ekipmanSil).not.toHaveBeenCalled()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.ekipmanSil).toHaveBeenCalledWith(3)
    expect(toast.basarili).toHaveBeenCalledWith('Ekipman hurdaya ayrıldı.')
    w.unmount()
  })

  it('ekipman olusturur, duzenler ve detayi gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="bakim-yeni-ekipman"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="ekipman-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.ekipmanOlustur).not.toHaveBeenCalled()
    expect(w.get('[data-test="ekipman-form"]').text()).toContain('Ad zorunludur.')

    await w.get('[data-test="ekipman-ad"]').setValue('Kompresör')
    await w.get('[data-test="ekipman-kategori"]').setValue('Yardımcı')
    await w.get('[data-test="ekipman-marka"]').setValue('Atlas')
    await w.get('[data-test="ekipman-model"]').setValue('GA30')
    await w.get('[data-test="ekipman-seri"]').setValue('SN-9')
    await w.get('[data-test="ekipman-lokasyon"]').setValue('Kompresör Odası')
    await w.get('[data-test="ekipman-sorumlu"]').setValue('2')
    await w.get('[data-test="ekipman-alis"]').setValue('2026-01-10')
    await w.get('[data-test="ekipman-garanti"]').setValue('2027-01-10')
    await w.get('[data-test="ekipman-periyodik"]').setValue('90')
    await w.get('[data-test="ekipman-aciklama"]').setValue('Yeni ekipman')
    await w.get('[data-test="ekipman-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.bakimAPI.ekipmanOlustur).toHaveBeenCalledWith({
      ad: 'Kompresör',
      kategori: 'Yardımcı',
      marka: 'Atlas',
      model: 'GA30',
      seriNo: 'SN-9',
      lokasyon: 'Kompresör Odası',
      sorumluKullaniciId: 2,
      alisTarihi: '2026-01-10',
      garantiBitis: '2027-01-10',
      periyodikGun: 90,
      aciklama: 'Yeni ekipman'
    })
    expect(toast.basarili).toHaveBeenCalledWith('Ekipman oluşturuldu.')

    await w.get('[data-test="ekipman-detay-3"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.ekipman).toHaveBeenCalledWith(3)
    const detay = w.get('[data-test="ekipman-detay-dialog"]')
    expect(detay.text()).toContain('EKP-001')
    expect(detay.text()).toContain('CNC Torna')
    expect(w.get('[data-test="ekipman-emirler"]').text()).toContain('BE-1001')
    expect(w.get('[data-test="ekipman-arizalar"]').text()).toContain('Titreşim')

    await w.get('[data-test="ekipman-duzenle-3"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="ekipman-ad"]').element.value).toBe('CNC Torna')
    await w.get('[data-test="ekipman-ad"]').setValue('CNC Torna 2')
    await w.get('[data-test="ekipman-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.ekipmanGuncelle).toHaveBeenCalledWith(3, expect.objectContaining({ ad: 'CNC Torna 2' }))
    expect(toast.basarili).toHaveBeenCalledWith('Ekipman güncellendi.')
    w.unmount()
  })

  it('bakim emri olusturur, detayi acar, kalem ekler/siler ve durum gecislerini uygular', async () => {
    const w = await kur()
    await w.get('[data-test="bakim-tab-emirler"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.emirler).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const emirSatir = w.get('[data-test="emir-satir-10"]')
    expect(emirSatir.text()).toContain('BE-1001')
    expect(emirSatir.text()).toContain('Aylık bakım')
    expect(emirSatir.text()).toContain('Açık')
    expect(emirSatir.text()).toContain('Periyodik')

    await w.get('[data-test="bakim-yeni-emir"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="emir-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.emirOlustur).not.toHaveBeenCalled()
    const emirForm = w.get('[data-test="emir-form"]')
    expect(emirForm.text()).toContain('Ekipman zorunludur.')
    expect(emirForm.text()).toContain('Başlık zorunludur.')

    await w.get('[data-test="emir-ekipman"]').setValue('3')
    await w.get('[data-test="emir-tur"]').setValue('ARIZA')
    await w.get('[data-test="emir-baslik"]').setValue('Rulman değişimi')
    await w.get('[data-test="emir-aciklama"]').setValue('Detay')
    await w.get('[data-test="emir-oncelik"]').setValue('YUKSEK')
    await w.get('[data-test="emir-planlanan"]').setValue('2026-12-15')
    await w.get('[data-test="emir-atanan"]').setValue('2')
    await w.get('[data-test="emir-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.emirOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        ekipmanId: 3,
        tur: 'ARIZA',
        baslik: 'Rulman değişimi',
        aciklama: 'Detay',
        oncelik: 'YUKSEK',
        planlananTarih: '2026-12-15',
        atananKullaniciId: 2
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Bakım emri oluşturuldu.')

    await w.get('[data-test="emir-detay-10"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.emir).toHaveBeenCalledWith(10)
    const detay = w.get('[data-test="emir-detay-dialog"]')
    expect(detay.text()).toContain('BE-1001')
    expect(detay.text()).toContain('Aylık bakım')
    expect(w.get('[data-test="emir-kalemler"]').text()).toContain('Bakım işçiliği')
    expect(w.get('[data-test="emir-toplam"]').text()).toContain('1.000')

    await w.get('[data-test="emir-kalem-form"]').trigger('submit')
    await flushPromises()
    expect(api.bakimAPI.emirKalemEkle).not.toHaveBeenCalled()
    expect(w.find('[data-test="emir-kalem-hata"]').exists()).toBe(true)

    await w.get('[data-test="emir-kalem-tur"]').setValue('PARCA')
    await w.get('[data-test="emir-kalem-aciklama"]').setValue('Rulman')
    await w.get('[data-test="emir-kalem-miktar"]').setValue('1')
    await w.get('[data-test="emir-kalem-fiyat"]').setValue('250')
    await w.get('[data-test="emir-kalem-form"]').trigger('submit')
    await flushPromises()
    expect(api.bakimAPI.emirKalemEkle).toHaveBeenCalledWith(10, {
      tur: 'PARCA',
      aciklama: 'Rulman',
      miktar: 1,
      birimFiyat: 250
    })
    expect(toast.basarili).toHaveBeenCalledWith('Kalem eklendi.')
    expect(w.get('[data-test="emir-kalemler"]').text()).toContain('Rulman')

    await w.get('[data-test="emir-kalem-sil-2"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.emirKalemSil).toHaveBeenCalledWith(10, 2)
    expect(toast.basarili).toHaveBeenCalledWith('Kalem silindi.')

    await w.get('[data-test="emir-durum-PLANLANDI"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.emirDurumGuncelle).toHaveBeenCalledWith(10, { durum: 'PLANLANDI' })
    expect(toast.basarili).toHaveBeenCalledWith('Bakım emri durumu güncellendi.')

    await w.get('[data-test="emir-durum-DEVAM_EDEN"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.emirDurumGuncelle).toHaveBeenCalledWith(10, { durum: 'DEVAM_EDEN' })

    await w.get('[data-test="emir-durum-TAMAMLANDI"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.bakimAPI.emirDurumGuncelle).toHaveBeenCalledTimes(2)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.emirDurumGuncelle).toHaveBeenLastCalledWith(10, { durum: 'TAMAMLANDI' })
    w.unmount()
  })

  it('ariza bildirir, cozum zorunlulugu uygular ve bakim emri olusturur', async () => {
    const w = await kur()
    await w.get('[data-test="bakim-tab-arizalar"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.arizalar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(w.get('[data-test="ariza-satir-20"]').text()).toContain('Titreşim')
    expect(w.get('[data-test="ariza-satir-20"]').text()).toContain('Yüksek')
    expect(w.get('[data-test="ariza-satir-20"]').text()).toContain('Açık')

    await w.get('[data-test="bakim-yeni-ariza"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="ariza-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.arizaOlustur).not.toHaveBeenCalled()
    const form = w.get('[data-test="ariza-form"]')
    expect(form.text()).toContain('Ekipman zorunludur.')
    expect(form.text()).toContain('Başlık zorunludur.')

    await w.get('[data-test="ariza-ekipman"]').setValue('3')
    await w.get('[data-test="ariza-baslik"]').setValue('Yağ kaçağı')
    await w.get('[data-test="ariza-aciklama"]').setValue('Zemine damlıyor')
    await w.get('[data-test="ariza-oncelik"]').setValue('ACIL')
    await w.get('[data-test="ariza-bildiren"]').setValue('Ali')
    await w.get('[data-test="ariza-atanan"]').setValue('2')
    await w.get('[data-test="ariza-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.arizaOlustur).toHaveBeenCalledWith({
      ekipmanId: 3,
      baslik: 'Yağ kaçağı',
      aciklama: 'Zemine damlıyor',
      oncelik: 'ACIL',
      bildiren: 'Ali',
      atananKullaniciId: 2
    })
    expect(toast.basarili).toHaveBeenCalledWith('Arıza bildirildi.')

    await w.get('[data-test="ariza-detay-20"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.ariza).toHaveBeenCalledWith(20)
    const detay = w.get('[data-test="ariza-detay-dialog"]')
    expect(detay.text()).toContain('Titreşim')
    expect(detay.text()).toContain('Ses geliyor')
    expect(w.get('[data-test="ariza-bakim-emri-bilgi"]').text()).toContain('-')

    // Bakima al dogrudan uygulanir.
    await w.get('[data-test="ariza-durum-BAKIMDA"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.arizaDurumGuncelle).toHaveBeenCalledWith(20, { durum: 'BAKIMDA' })

    // Iptal onayi ister, vazgecince cagri yapilmaz.
    await w.get('[data-test="ariza-durum-IPTAL"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    expect(api.bakimAPI.arizaDurumGuncelle).toHaveBeenCalledTimes(1)
    await w.get('[data-test="onay-vazgec"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.arizaDurumGuncelle).toHaveBeenCalledTimes(1)

    // Cozuldu icin cozum metni zorunlu.
    await w.get('[data-test="ariza-durum-COZULDU"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.arizaDurumGuncelle).toHaveBeenCalledTimes(1)
    expect(w.get('[data-test="ariza-detay-dialog"]').text()).toContain('Çözüm açıklaması zorunludur.')
    expect(toast.uyari).toHaveBeenCalledWith('Çözüm açıklaması zorunludur.')

    await w.get('[data-test="ariza-cozum"]').setValue('Rulman değiştirildi')
    await w.get('[data-test="ariza-durum-COZULDU"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.arizaDurumGuncelle).toHaveBeenLastCalledWith(20, {
      durum: 'COZULDU',
      cozum: 'Rulman değiştirildi'
    })
    expect(toast.basarili).toHaveBeenCalledWith('Arıza durumu güncellendi.')

    // Bakim emri olusturur ve emir no detayda gorunur.
    await w.get('[data-test="ariza-bakim-emri"]').trigger('click')
    await flushPromises()
    expect(api.bakimAPI.arizaBakimEmriOlustur).toHaveBeenCalledWith(20)
    expect(toast.basarili).toHaveBeenCalledWith('Bakım emri oluşturuldu: BE-1003')
    expect(w.get('[data-test="ariza-bakim-emri-bilgi"]').text()).toContain('BE-1003')
    w.unmount()
  })
})
