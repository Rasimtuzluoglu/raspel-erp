import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    tedarikAPI: {
      cariler: f(),
      rfqOzet: f(),
      rfqListe: f(),
      rfqOlustur: f(),
      rfqDetay: f(),
      rfqGuncelle: f(),
      rfqSil: f(),
      rfqGonder: f(),
      rfqIptal: f(),
      rfqTeklifSec: f(),
      rfqSipariseDonustur: f(),
      publicTeklif: f(),
      publicTeklifGonder: f(),
      cerceveAnlasmalar: f(),
      cerceveAnlasmaOlustur: f(),
      cerceveAnlasma: f(),
      cerceveAnlasmaGuncelle: f(),
      cerceveAnlasmaSil: f(),
      cerceveKullanimEkle: f(),
      eslesmeOzet: f(),
      eslesmeler: f(),
      tedarikciler: f(),
      tedarikciPuanlari: f(),
      tedarikciPuanOlustur: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Tedarik from '../Tedarik.vue'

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
const RouterLinkStub = {
  props: ['to'],
  template: '<a :href="typeof to === \'string\' ? to : \'\'"><slot /></a>'
}

const kur = async () => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: 'ADMIN' }
  const wrapper = mount(Tedarik, {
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
        Dialog: DialogStub,
        RouterLink: RouterLinkStub
      }
    }
  })
  await flushPromises()
  return wrapper
}

const RFQ_OZET = {
  taslak: 1,
  teklifToplaniyor: 2,
  degerlendirme: 1,
  sipariseDonustu: 0,
  iptal: 0,
  toplam: 4
}

const RFQ = {
  id: 1,
  rfqNo: 'RFQ-1001',
  baslik: 'Ofis malzemeleri',
  durum: 'TASLAK',
  sonTeklifTarihi: '2099-01-10T10:00:00',
  tedarikciSayisi: 2,
  teklifSayisi: 1,
  enIyiToplam: 15000,
  olusturmaTarihi: '2026-12-01T09:00:00'
}

const CARILER = [
  { id: 5, ad: 'Acme Ltd.', email: 'acme@ornek.com', telefon: '02120000000' },
  { id: 6, ad: 'Beta A.S.', email: 'beta@ornek.com', telefon: '02120000001' }
]

const TEKLIF_ACME = {
  id: 31,
  rfqTedarikciId: 21,
  cariId: 5,
  cariAd: 'Acme Ltd.',
  paraBirimi: 'TRY',
  gecerlilikTarihi: '2099-02-01',
  teslimSuresiGun: 5,
  genelToplam: 360,
  notlar: null,
  durum: 'VERILDI',
  kalemler: [
    { id: 41, rfqKalemId: 11, birimFiyat: 100, miktar: 2, kdvOrani: 20, toplam: 240, markaModel: 'A1', teslimSuresiGun: 5 },
    { id: 42, rfqKalemId: 12, birimFiyat: 100, miktar: 1, kdvOrani: 20, toplam: 120, markaModel: 'B1', teslimSuresiGun: 5 }
  ]
}

const TEKLIF_BETA = {
  id: 32,
  rfqTedarikciId: 22,
  cariId: 6,
  cariAd: 'Beta A.S.',
  paraBirimi: 'TRY',
  gecerlilikTarihi: '2099-02-10',
  teslimSuresiGun: 7,
  genelToplam: 322,
  notlar: null,
  durum: 'VERILDI',
  kalemler: [
    { id: 43, rfqKalemId: 11, birimFiyat: 80, miktar: 2, kdvOrani: 20, toplam: 192, markaModel: 'X2', teslimSuresiGun: 7 },
    { id: 44, rfqKalemId: 12, birimFiyat: 108, miktar: 1, kdvOrani: 20, toplam: 130, markaModel: 'Y2', teslimSuresiGun: 7 }
  ]
}

const RFQ_DETAY = {
  rfq: { ...RFQ, durum: 'TEKLIF_TOPLANIYOR', aciklama: 'Aylik ofis ihtiyaclari' },
  kalemler: [
    { id: 11, stokId: null, aciklama: 'Kalem A', miktar: 2, birim: 'Adet', hedefFiyat: 100 },
    { id: 12, stokId: null, aciklama: 'Kalem B', miktar: 1, birim: 'Adet', hedefFiyat: 50 }
  ],
  tedarikciler: [
    {
      id: 21,
      cariId: 5,
      cariAd: 'Acme Ltd.',
      durum: 'TEKLIF_VERILDI',
      teklifLinki: '/tedarik/teklif/tok-acme',
      gonderimTarihi: '2026-12-01T10:00:00',
      teklifVermeTarihi: '2026-12-02T10:00:00'
    },
    {
      id: 22,
      cariId: 6,
      cariAd: 'Beta A.S.',
      durum: 'DAVET_EDILDI',
      teklifLinki: '/tedarik/teklif/tok-beta',
      gonderimTarihi: '2026-12-01T10:00:00',
      teklifVermeTarihi: null
    }
  ],
  teklifler: [TEKLIF_ACME, TEKLIF_BETA]
}

const RFQ_DETAY_SECILDI = {
  ...RFQ_DETAY,
  rfq: { ...RFQ_DETAY.rfq, durum: 'DEGERLENDIRME' },
  teklifler: [
    { ...TEKLIF_ACME, durum: 'KAYBETTI' },
    { ...TEKLIF_BETA, durum: 'KAZANDI' }
  ]
}

const ANLASMA = {
  id: 2,
  anlasmaNo: 'CA-2026-01',
  cariId: 5,
  cariAd: 'Acme Ltd.',
  baslik: 'Yillik anlasma',
  baslangicTarihi: '2026-01-01',
  bitisTarihi: '2026-12-31',
  paraBirimi: 'TRY',
  limitTutar: 100000,
  durum: 'AKTIF',
  kalemSayisi: 1,
  kullanilanTutar: 1000
}

const CERCEVE_DETAY = {
  anlasma: ANLASMA,
  kalemler: [
    {
      id: 51,
      stokId: null,
      aciklama: 'Kalem A',
      birim: 'Adet',
      birimFiyat: 100,
      kdvOrani: 20,
      miktarLimiti: 50,
      kullanilanMiktar: 10,
      aktif: true
    }
  ]
}

const ESLESME_OZET = { bekliyor: 2, kismi: 1, eslesti: 3, farkli: 1, toplam: 7 }

const ESLESME = {
  siparisId: 100,
  siparisNo: 'SIP-100',
  cariId: 5,
  cariAd: 'Acme Ltd.',
  siparisTarihi: '2026-12-01',
  beklenenTeslimTarihi: '2026-12-10',
  siparisTutar: 1000,
  teslimTutar: 1000,
  teslimDurumu: 'TAM',
  faturaTutar: 1200,
  faturaSayisi: 1,
  faturalar: [{ id: 1, faturaNumarasi: 'FT-2026-001', tarih: '2026-12-05', genelToplam: 1200 }],
  fark: 200,
  durum: 'FARKLI'
}

const TEDARIKCILER = [
  {
    cariId: 5,
    ad: 'Acme Ltd.',
    rfqSayisi: 2,
    kazanilanRfq: 1,
    siparisSayisi: 3,
    ortalamaPuan: 4.5,
    puanSayisi: 2
  }
]

const PUAN = {
  id: 1,
  cariId: 5,
  cariAd: 'Acme Ltd.',
  rfqId: 1,
  rfqNo: 'RFQ-1001',
  puan: 4,
  not: 'Iyi',
  olusturanAd: 'Admin',
  olusturmaTarihi: '2026-12-01T10:00:00'
}

describe('Tedarik Merkezi sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.tedarikAPI.rfqOzet.mockResolvedValue({ data: RFQ_OZET })
    api.tedarikAPI.rfqListe.mockResolvedValue({
      data: { content: [RFQ], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.tedarikAPI.cariler.mockResolvedValue({ data: CARILER })
    api.tedarikAPI.rfqDetay.mockResolvedValue({ data: RFQ_DETAY })
    api.tedarikAPI.rfqOlustur.mockResolvedValue({ data: { ...RFQ, id: 2 } })
    api.tedarikAPI.rfqGonder.mockResolvedValue({ data: { ...RFQ, durum: 'TEKLIF_TOPLANIYOR' } })
    api.tedarikAPI.rfqIptal.mockResolvedValue({ data: { ...RFQ, durum: 'IPTAL' } })
    api.tedarikAPI.rfqSil.mockResolvedValue({ data: {} })
    api.tedarikAPI.rfqTeklifSec.mockResolvedValue({ data: RFQ_DETAY_SECILDI })
    api.tedarikAPI.rfqSipariseDonustur.mockResolvedValue({
      data: { siparisId: 77, siparisNo: 'SIP-2026-0007' }
    })
    api.tedarikAPI.cerceveAnlasmalar.mockResolvedValue({
      data: { content: [ANLASMA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.tedarikAPI.cerceveAnlasma.mockResolvedValue({ data: CERCEVE_DETAY })
    api.tedarikAPI.cerceveAnlasmaOlustur.mockResolvedValue({ data: { ...ANLASMA, id: 3 } })
    api.tedarikAPI.cerceveAnlasmaGuncelle.mockResolvedValue({ data: ANLASMA })
    api.tedarikAPI.cerceveAnlasmaSil.mockResolvedValue({ data: {} })
    api.tedarikAPI.cerceveKullanimEkle.mockResolvedValue({
      data: {
        anlasma: { ...ANLASMA, kullanilanTutar: 1300 },
        kalemler: [{ ...CERCEVE_DETAY.kalemler[0], kullanilanMiktar: 13 }]
      }
    })
    api.tedarikAPI.eslesmeOzet.mockResolvedValue({ data: ESLESME_OZET })
    api.tedarikAPI.eslesmeler.mockResolvedValue({
      data: { content: [ESLESME], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.tedarikAPI.tedarikciler.mockResolvedValue({ data: TEDARIKCILER })
    api.tedarikAPI.tedarikciPuanlari.mockResolvedValue({
      data: { content: [PUAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.tedarikAPI.tedarikciPuanOlustur.mockResolvedValue({ data: { id: 9 } })
  })

  it('RFQ ozeti ve listesini yukler; yeni RFQ olusturur', async () => {
    const w = await kur()
    expect(api.tedarikAPI.rfqOzet).toHaveBeenCalled()
    expect(api.tedarikAPI.rfqListe).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })

    const kpi = w.get('[data-test="rfq-kpi"]')
    expect(kpi.text()).toContain('Taslak')
    expect(kpi.text()).toContain('Teklif Toplanıyor')

    const satir = w.get('[data-test="rfq-satir-1"]')
    expect(satir.text()).toContain('RFQ-1001')
    expect(satir.text()).toContain('Ofis malzemeleri')
    expect(satir.text()).toContain('Tedarikçi: 2')
    expect(satir.text()).toContain('Teklif: 1')

    await w.get('[data-test="rfq-yeni"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.cariler).toHaveBeenCalledWith({})

    await w.get('[data-test="rfq-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.rfqOlustur).not.toHaveBeenCalled()
    const form = w.get('[data-test="rfq-form"]')
    expect(form.text()).toContain('Başlık zorunludur.')
    expect(form.text()).toContain('En az bir tedarikçi seçin.')

    await w.get('[data-test="rfq-baslik"]').setValue('Yeni RFQ')
    await w.get('[data-test="rfq-son-teklif"]').setValue('2099-01-10T10:00')
    await w.get('[data-test="rfq-kalem-aciklama-0"]').setValue('Kalem X')
    await w.get('[data-test="rfq-kalem-miktar-0"]').setValue('3')
    await w.get('[data-test="rfq-kalem-birim-0"]').setValue('Adet')
    await w.get('[data-test="rfq-kalem-hedef-0"]').setValue('50')
    await w.get('[data-test="rfq-cari-ekle-5"]').trigger('click')
    await w.get('[data-test="rfq-cari-ekle-6"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="rfq-secili-tedarikciler"]').text()).toContain('Acme Ltd.')
    expect(w.get('[data-test="rfq-secili-tedarikciler"]').text()).toContain('Beta A.S.')

    await w.get('[data-test="rfq-cari-arama"]').setValue('Bet')
    await w.get('[data-test="rfq-cari-ara"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.cariler).toHaveBeenLastCalledWith({ q: 'Bet' })

    await w.get('[data-test="rfq-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.rfqOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        baslik: 'Yeni RFQ',
        sonTeklifTarihi: '2099-01-10T10:00:00',
        kalemler: [{ stokId: null, aciklama: 'Kalem X', miktar: 3, birim: 'Adet', hedefFiyat: 50 }],
        tedarikciler: [5, 6]
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('RFQ oluşturuldu.')
    expect(w.find('[data-test="rfq-form-dialog"]').exists()).toBe(false)
    w.unmount()
  })

  it('RFQ detayinda linkleri, teklif matrisini gosterir; kazanan secer ve siparise donusturur', async () => {
    const w = await kur()
    await w.get('[data-test="rfq-detay-1"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.rfqDetay).toHaveBeenCalledWith(1)

    const linkler = w.get('[data-test="rfq-linkler"]')
    expect(linkler.text()).toContain(`${window.location.origin}/tedarik/teklif/tok-acme`)
    expect(linkler.text()).toContain('/tedarik/teklif/tok-beta')

    await w.get('[data-test="rfq-link-kopyala-21"]').trigger('click')
    await flushPromises()
    expect(navigator.clipboard.writeText).toHaveBeenCalledWith(
      `${window.location.origin}/tedarik/teklif/tok-acme`
    )
    expect(toast.basarili).toHaveBeenCalledWith('Bağlantı kopyalandı.')

    const matris = w.get('[data-test="rfq-matris"]')
    expect(matris.text()).toContain('Kalem A')
    expect(matris.text()).toContain('Kalem B')
    expect(matris.text()).toContain('Acme Ltd.')
    expect(matris.text()).toContain('Beta A.S.')
    expect(matris.text()).toContain('En iyi fiyat')
    expect(w.findAll('.td-matris-en-iyi')).toHaveLength(2)
    expect(w.find('[data-test="rfq-siparise-donustur"]').exists()).toBe(false)

    await w.get('[data-test="rfq-teklif-sec-32"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.rfqTeklifSec).toHaveBeenCalledWith(1, { teklifId: 32 })
    expect(toast.basarili).toHaveBeenCalledWith('Kazanan teklif seçildi.')

    await w.get('[data-test="rfq-siparise-donustur"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.rfqSipariseDonustur).toHaveBeenCalledWith(1, { teklifId: 32 })
    expect(toast.basarili).toHaveBeenCalledWith('Sipariş oluşturuldu: SIP-2026-0007')
    expect(w.get('[data-test="rfq-siparis-basarili"]').text()).toContain('SIP-2026-0007')
    expect(w.get('[data-test="rfq-satinalma-link"]').attributes('href')).toBe('/satinalma')
    w.unmount()
  })

  it('RFQ gonder, iptal ve sil onaylarini uygular', async () => {
    const w = await kur()
    await w.get('[data-test="rfq-gonder-1"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.rfqGonder).toHaveBeenCalledWith(1)
    expect(toast.basarili).toHaveBeenCalledWith('RFQ tedarikçilere gönderildi.')

    await w.get('[data-test="rfq-iptal-1"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.rfqIptal).toHaveBeenCalledWith(1)
    expect(toast.basarili).toHaveBeenCalledWith('RFQ iptal edildi.')

    await w.get('[data-test="rfq-sil-1"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.rfqSil).toHaveBeenCalledWith(1)
    expect(toast.basarili).toHaveBeenCalledWith('RFQ silindi.')
    w.unmount()
  })

  it('cerceve anlasma olusturur, kullanim ekler ve limit hatasini gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="tedarik-tab-cerceve"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.cerceveAnlasmalar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const satir = w.get('[data-test="cerceve-satir-2"]')
    expect(satir.text()).toContain('CA-2026-01')
    expect(satir.text()).toContain('Acme Ltd.')
    expect(satir.text()).toContain('Yillik anlasma')

    await w.get('[data-test="cerceve-yeni"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="cerceve-cari"]').setValue('5')
    await w.get('[data-test="cerceve-baslik"]').setValue('Yeni anlasma')
    await w.get('[data-test="cerceve-baslangic"]').setValue('2026-01-01')
    await w.get('[data-test="cerceve-bitis"]').setValue('2026-12-31')
    await w.get('[data-test="cerceve-limit"]').setValue('50000')
    await w.get('[data-test="cerceve-kalem-aciklama-0"]').setValue('Kalem Y')
    await w.get('[data-test="cerceve-kalem-fiyat-0"]').setValue('250')
    await w.get('[data-test="cerceve-kalem-limit-0"]').setValue('100')
    await w.get('[data-test="cerceve-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.cerceveAnlasmaOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        cariId: 5,
        baslik: 'Yeni anlasma',
        paraBirimi: 'TRY',
        limitTutar: 50000,
        kalemler: [
          {
            stokId: null,
            aciklama: 'Kalem Y',
            birim: 'Adet',
            birimFiyat: 250,
            kdvOrani: 20,
            miktarLimiti: 100
          }
        ]
      })
    )
    const govde = api.tedarikAPI.cerceveAnlasmaOlustur.mock.calls[0][0]
    expect(govde.baslangicTarihi).toMatch(/^2026-01-0[12]$/)
    expect(govde.bitisTarihi).toMatch(/^2026-12-3[01]$/)
    expect(toast.basarili).toHaveBeenCalledWith('Çerçeve anlaşma oluşturuldu.')

    await w.get('[data-test="cerceve-detay-2"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.cerceveAnlasma).toHaveBeenCalledWith(2)
    expect(w.get('[data-test="cerceve-kalemler"]').text()).toContain('Kalem A')

    await w.get('[data-test="cerceve-kullanim-miktar-51"]').setValue('3')
    await w.get('[data-test="cerceve-kullanim-ekle-51"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.cerceveKullanimEkle).toHaveBeenCalledWith(2, 51, { miktar: 3 })
    expect(toast.basarili).toHaveBeenCalledWith('Kullanım eklendi.')

    api.tedarikAPI.cerceveKullanimEkle.mockRejectedValueOnce({
      response: { data: { message: 'Miktar limiti aşıldı' } }
    })
    await w.get('[data-test="cerceve-kullanim-miktar-51"]').setValue('8')
    await w.get('[data-test="cerceve-kullanim-ekle-51"]').trigger('click')
    await flushPromises()
    expect(toast.hata).toHaveBeenCalledWith('Miktar limiti aşıldı')
    expect(w.get('[data-test="cerceve-kullanim-hata"]').text()).toContain('Miktar limiti aşıldı')

    await w.get('[data-test="cerceve-sil-2"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.cerceveAnlasmaSil).toHaveBeenCalledWith(2)
    expect(toast.basarili).toHaveBeenCalledWith('Çerçeve anlaşma silindi.')
    w.unmount()
  })

  it('3lu eslestirme KPI, listesi ve fatura detayini gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="tedarik-tab-eslesme"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.eslesmeOzet).toHaveBeenCalled()
    expect(api.tedarikAPI.eslesmeler).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })

    const kpi = w.get('[data-test="eslesme-kpi"]')
    expect(kpi.text()).toContain('Eşleşti')
    expect(kpi.text()).toContain('Farklı')

    const satir = w.get('[data-test="eslesme-satir-100"]')
    expect(satir.text()).toContain('SIP-100')
    expect(satir.text()).toContain('Acme Ltd.')
    expect(satir.text()).toContain('Tam Teslim')
    expect(satir.text()).toContain('Farklı')

    expect(w.find('[data-test="eslesme-fatura-detay-100"]').exists()).toBe(false)
    await w.get('[data-test="eslesme-fatura-100"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="eslesme-fatura-detay-100"]').text()).toContain('FT-2026-001')
    await w.get('[data-test="eslesme-fatura-100"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="eslesme-fatura-detay-100"]').exists()).toBe(false)
    w.unmount()
  })

  it('tedarikci puanlarini listeler, puan verir ve gecmisi gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="tedarik-tab-puanlar"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.tedarikciler).toHaveBeenCalledWith({})
    expect(api.tedarikAPI.rfqListe).toHaveBeenCalledWith({ sayfa: 0, boyut: 100 })

    const satir = w.get('[data-test="puan-satir-5"]')
    expect(satir.text()).toContain('Acme Ltd.')
    expect(satir.text()).toContain('4,5 / 5')
    expect(satir.text()).toContain('Puan Sayısı: 2')

    await w.get('[data-test="puan-ver-5"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="puan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.tedarikciPuanOlustur).not.toHaveBeenCalled()
    expect(w.find('[data-test="puan-form"]').text()).toContain('1 ile 5 arasında bir puan seçin.')

    await w.get('[data-test="puan-deger"]').setValue('5')
    await w.get('[data-test="puan-not"]').setValue('Hizli teslim')
    await w.get('[data-test="puan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.tedarikciPuanOlustur).toHaveBeenCalledWith({
      cariId: 5,
      rfqId: null,
      puan: 5,
      not: 'Hizli teslim'
    })
    expect(toast.basarili).toHaveBeenCalledWith('Puan kaydedildi.')

    await w.get('[data-test="puan-gecmis-5"]').trigger('click')
    await flushPromises()
    expect(api.tedarikAPI.tedarikciPuanlari).toHaveBeenCalledWith({ cariId: 5, sayfa: 0, boyut: 20 })
    const gecmis = w.get('[data-test="puan-gecmis-liste"]')
    expect(gecmis.text()).toContain('RFQ-1001')
    expect(gecmis.text()).toContain('Iyi')
    expect(gecmis.text()).toContain('4 / 5')
    w.unmount()
  })
})
