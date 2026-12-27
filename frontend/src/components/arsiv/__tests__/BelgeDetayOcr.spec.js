import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ToastService from 'primevue/toastservice'
import i18n from '../../../i18n.js'

const api = vi.hoisted(() => ({
  arsivAPI: {
    belge: vi.fn(),
    onizleme: vi.fn(),
    indir: vi.fn(),
    indirmeler: vi.fn(),
    belgeGuncelle: vi.fn(),
    ocr: vi.fn(),
    ocrTaslak: vi.fn()
  },
  cariHesapAPI: {
    getAll: vi.fn()
  }
}))

vi.mock('../../../api/index.js', () => api)

const push = vi.hoisted(() => vi.fn())
vi.mock('vue-router', () => ({
  useRouter: () => ({ push }),
  useRoute: () => ({ params: {}, query: {} })
}))

vi.mock('primevue/useconfirm', () => ({
  useConfirm: () => ({ require: vi.fn() })
}))

const ButtonStub = {
  props: ['label', 'disabled', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\', $event)">{{ label }}<slot /></button>'
}

const stubs = {
  AppDialog: {
    props: ['visible'],
    template: '<div class="dialog-stub"><slot /><slot name="header" /><slot name="footer" /></div>'
  },
  Button: ButtonStub,
  InputText: { props: ['modelValue'], template: '<input :value="modelValue">' },
  Select: { props: ['modelValue', 'options', 'optionLabel', 'optionValue'], template: '<select><slot /></select>' },
  MultiSelect: true,
  Checkbox: true,
  Textarea: { props: ['modelValue'], template: '<textarea :value="modelValue"></textarea>' },
  Tag: { props: ['value'], template: '<span class="tag-stub">{{ value }}</span>' },
  'router-link': { props: ['to'], template: '<a :href="String(to)"><slot /></a>' }
}

const detayVerisi = (ek = {}) => ({
  id: 5,
  arsivNo: 'ARS-5',
  dosyaAdi: 'fatura.pdf',
  mimeTipi: 'application/pdf',
  tur: 'FATURA',
  gizlilik: 'NORMAL',
  aciklama: 'Fatura belgesi',
  boyut: 2048,
  sha256: 'a'.repeat(64),
  klasorId: 10,
  etiketler: [],
  olusturmaTarihi: '2026-01-01T10:00:00',
  guncelSurumId: 21,
  surumler: [
    {
      id: 21,
      surumNo: 1,
      orijinalAd: 'fatura.pdf',
      mimeTipi: 'application/pdf',
      boyut: 2048,
      guncel: true
    }
  ],
  yetkiler: { okuma: true, yazma: true, onay: true, yonetim: true },
  baglantilar: [],
  notlar: [],
  onaylar: [],
  butunlukKontrolleri: [],
  ocr: null,
  ...ek
})

const OCR_OK = {
  durum: 'OK',
  faturaNo: 'FT-2026-0001',
  tarih: '2026-12-01',
  cari: 'Acme Ltd.',
  genelToplam: 2400,
  kalemler: [
    { ad: 'Yakit', adet: 2, birimFiyat: 1000, kdv: 20 }
  ],
  hataMesaji: null,
  guncellemeTarihi: '2026-12-02T10:00:00'
}

const ben = () => ({
  id: 1,
  username: 'admin',
  displayName: 'Admin',
  role: 'ADMIN',
  admin: true,
  arsivAdmin: true,
  yazmaYetkisi: true,
  onayYetkisi: true
})

const mountDialog = async () => {
  const BelgeDetayDialog = (await import('../BelgeDetayDialog.vue')).default
  const w = mount(BelgeDetayDialog, {
    props: {
      visible: true,
      belgeId: 5,
      klasorler: [],
      etiketler: [],
      kullanicilar: [],
      departmanlar: [],
      ben: ben()
    },
    global: { stubs, plugins: [ToastService, i18n] }
  })
  await flushPromises()
  return w
}

describe('BelgeDetayDialog OCR ve e-posta kaynagi', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    globalThis.URL.createObjectURL = vi.fn(() => 'blob:test')
    globalThis.URL.revokeObjectURL = vi.fn()
    api.arsivAPI.belge.mockResolvedValue({ data: detayVerisi() })
    api.arsivAPI.onizleme.mockResolvedValue({ data: new Blob(['pdf'], { type: 'application/pdf' }) })
    api.arsivAPI.indirmeler.mockResolvedValue({ data: [] })
    api.arsivAPI.ocr.mockResolvedValue({ data: OCR_OK })
    api.arsivAPI.ocrTaslak.mockResolvedValue({
      data: { tur: 'MASRAF', id: 77, url: '/masraflar', mesaj: 'Masraf taslagi olusturuldu' }
    })
    api.cariHesapAPI.getAll.mockResolvedValue({
      data: {
        content: [
          { id: 7, ad: 'Acme Ltd.' },
          { id: 8, ad: 'Beta A.S.' }
        ]
      }
    })
  })

  it('OCR sekmesi bos durumda "OCR ile Oku" gosterir ve OCR sonucunu ozet + kalemlerle acar', async () => {
    const w = await mountDialog()
    await w.get('#belge-sekme-ocr').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="ocr-bos"]').exists()).toBe(true)

    await w.get('[data-test="ocr-oku"]').trigger('click')
    await flushPromises()
    expect(api.arsivAPI.ocr).toHaveBeenCalledWith(5)

    const ozet = w.get('[data-test="ocr-ozet"]')
    expect(ozet.text()).toContain('FT-2026-0001')
    expect(ozet.text()).toContain('Acme Ltd.')
    expect(ozet.text()).toContain('2400')
    const kalemler = w.get('[data-test="ocr-kalemler"]')
    expect(kalemler.text()).toContain('Yakit')
    expect(kalemler.text()).toContain('1000')
    expect(api.cariHesapAPI.getAll).toHaveBeenCalledWith({ size: 200 })
    w.unmount()
  })

  it('OCR hatasinda backend mesajini gosterir ve tekrar dener', async () => {
    api.arsivAPI.ocr.mockRejectedValueOnce({
      response: { status: 400, data: { message: 'AI yapilandirmasi bulunamadi' } }
    })
    const w = await mountDialog()
    await w.get('#belge-sekme-ocr').trigger('click')
    await flushPromises()
    await w.get('[data-test="ocr-oku"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="ocr-hata"]').text()).toContain('AI yapilandirmasi bulunamadi')

    await w.get('[data-test="ocr-tekrar-dene"]').trigger('click')
    await flushPromises()
    expect(api.arsivAPI.ocr).toHaveBeenCalledTimes(2)
    expect(w.find('[data-test="ocr-ozet"]').exists()).toBe(true)
    w.unmount()
  })

  it('OCR durum HATA dondugunde hata mesajini ve tekrar dene butonunu gosterir', async () => {
    api.arsivAPI.belge.mockResolvedValue({
      data: detayVerisi({
        ocr: { durum: 'HATA', hataMesaji: 'Belge okunamadi', kalemler: [] }
      })
    })
    const w = await mountDialog()
    await w.get('#belge-sekme-ocr').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="ocr-hata-sonuc"]').text()).toContain('Belge okunamadi')
    expect(w.find('[data-test="ocr-tekrar-dene"]').exists()).toBe(true)
    w.unmount()
  })

  it('masraf ve fatura taslagi olusturur, secimleri govdeye ekler ve baglanti gosterir', async () => {
    const w = await mountDialog()
    await w.get('#belge-sekme-ocr').trigger('click')
    await flushPromises()
    await w.get('[data-test="ocr-oku"]').trigger('click')
    await flushPromises()

    w.vm.masrafKategori = 'YAKIT'
    await w.get('[data-test="ocr-masraf-taslak"]').trigger('click')
    await flushPromises()
    expect(api.arsivAPI.ocrTaslak).toHaveBeenCalledWith(5, { tur: 'MASRAF', kategori: 'YAKIT' })
    expect(w.get('[data-test="ocr-taslak-sonuc"]').text()).toContain('Masraf taslagi olusturuldu')
    expect(w.get('[data-test="ocr-taslak-baglanti"]').attributes('href')).toBe('/masraflar')

    api.arsivAPI.ocrTaslak.mockClear()
    api.arsivAPI.ocrTaslak.mockResolvedValueOnce({
      data: { tur: 'FATURA', id: 55, url: '/faturalar/55', mesaj: 'Fatura taslagi olusturuldu' }
    })
    w.vm.faturaCariId = 7
    await w.get('[data-test="ocr-fatura-taslak"]').trigger('click')
    await flushPromises()
    expect(api.arsivAPI.ocrTaslak).toHaveBeenCalledWith(5, { tur: 'FATURA', cariId: 7 })
    expect(w.get('[data-test="ocr-taslak-baglanti"]').attributes('href')).toBe('/faturalar/55')
    expect(w.vm.cariSecenekleri.map((c) => c.label)).toEqual(['Acme Ltd.', 'Beta A.S.'])
    w.unmount()
  })

  it('e-posta kaynakli belgede gonderen ve konu satirlarini gosterir', async () => {
    api.arsivAPI.belge.mockResolvedValue({
      data: detayVerisi({
        kaynak: 'EPOSTA',
        epostaGonderen: 'tedarikci@ornek.com',
        epostaKonu: 'Aralik faturasi'
      })
    })
    const w = await mountDialog()
    const kaynak = w.get('[data-test="detay-kaynak"]')
    expect(kaynak.text()).toContain('E-posta eki')
    expect(kaynak.text()).toContain('tedarikci@ornek.com')
    expect(kaynak.text()).toContain('Aralik faturasi')
    w.unmount()
  })

  it('manuel kaynakli belgede e-posta kaynak satiri gosterilmez', async () => {
    const w = await mountDialog()
    expect(w.find('[data-test="detay-kaynak"]').exists()).toBe(false)
    w.unmount()
  })

  it('Imzaya Gonder aksiyonu /imzalar rotasina belgeId query ile yonlendirir', async () => {
    const w = await mountDialog()
    await w.get('[data-test="belge-imzaya-gonder"]').trigger('click')
    expect(push).toHaveBeenCalledWith({ path: '/imzalar', query: { belgeId: 5 } })
    w.unmount()
  })
})
