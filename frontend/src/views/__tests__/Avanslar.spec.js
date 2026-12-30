import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import { avansAPI, cariHesapAPI, faturaAPI } from '../../api/index.js'
import { formatCurrency } from '../../utils/format.js'
import { ortakStublar } from './modulTestYardimci.js'

const confirmMock = vi.hoisted(() => ({ require: vi.fn() }))

vi.mock('primevue/useconfirm', () => ({
  useConfirm: () => confirmMock
}))

vi.mock('../../api/index.js', () => ({
  apiClient: {},
  kullaniciAPI: {},
  sirketAPI: {},
  avansAPI: {
    ozet: vi.fn(),
    mahsuplar: vi.fn(),
    mahsupEt: vi.fn(),
    mahsupIptal: vi.fn()
  },
  cariHesapAPI: { getAll: vi.fn() },
  faturaAPI: { getAll: vi.fn() }
}))

import Avanslar from '../Avanslar.vue'

const cariler = [
  { id: 1, ad: 'Acme Ltd.' },
  { id: 2, ad: 'Beta A.Ş.' }
]

const avanslar = [
  {
    hareketId: 100,
    cariId: 1,
    cariAd: 'Acme Ltd.',
    tur: 'TAHSILAT',
    tarih: '2026-02-01',
    tutar: 1000,
    kullanilan: 200,
    kalan: 800,
    aciklama: 'Müşteri avansı',
    odemeYontemi: 'HAVALE'
  },
  {
    hareketId: 200,
    cariId: 2,
    cariAd: 'Beta A.Ş.',
    tur: 'ODEME',
    tarih: '2026-02-02',
    tutar: 500,
    kullanilan: 500,
    kalan: 0,
    aciklama: null,
    odemeYontemi: 'NAKIT'
  }
]

const mahsuplar = [
  {
    id: 7,
    avansHareketId: 100,
    faturaId: 11,
    faturaNo: 'SF-2026-001',
    faturaTuru: 'SATIS',
    cariId: 1,
    cariAd: 'Acme Ltd.',
    tutar: 200,
    tarih: '2026-02-10',
    aciklama: 'Mahsup',
    olusturanId: 1,
    olusturmaTarihi: '2026-02-10T10:00:00'
  }
]

const faturalar = [
  { id: 11, faturaNumarasi: 'SF-2026-001', cariHesapId: 1, tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'ODENMEDI', kalanTutar: 1500 },
  { id: 12, faturaNumarasi: 'SF-ODENDI', cariHesapId: 1, tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'ODENDI', kalanTutar: 0 },
  { id: 13, faturaNumarasi: 'SF-2026-003', cariHesapId: 1, tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'ODENMEDI', kalanTutar: 100 },
  { id: 14, faturaNumarasi: 'SF-TASLAK', cariHesapId: 1, tur: 'SATIS', durum: 'TASLAK', odemeDurumu: 'ODENMEDI', kalanTutar: 100 },
  { id: 15, faturaNumarasi: 'AF-2026-001', cariHesapId: 1, tur: 'ALIS', durum: 'KESILDI', odemeDurumu: 'ODENMEDI', kalanTutar: 500 },
  { id: 16, faturaNumarasi: 'SF-OTHER', cariHesapId: 3, tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'ODENMEDI', kalanTutar: 500 },
  { id: 17, faturaNumarasi: 'SF-IPTAL', cariHesapId: 1, tur: 'SATIS', durum: 'KESILDI', odemeDurumu: 'IPTAL', kalanTutar: 50 },
  { id: 18, faturaNumarasi: 'AF-2026-002', cariHesapId: 2, tur: 'ALIS', durum: 'KESILDI', odemeDurumu: 'KISMI', kalanTutar: 300 }
]

const ozet = {
  toplamAdet: 2,
  toplamKalan: 800,
  musteriAvansi: 1000,
  tedarikciAvansi: 500
}

const stubs = {
  ...ortakStublar,
  AppDataTable: {
    props: ['value', 'loading', 'emptyMessage'],
    template: '<div class="tablo-stub"><slot name="empty" /><slot /></div>'
  },
  Column: true,
  ListeDurumu: {
    props: ['hata', 'yenidenDene'],
    template: '<div class="liste-durumu-stub">{{ hata }}</div>'
  },
  IconField: { template: '<div><slot /></div>' },
  InputIcon: true,
  TabView: { template: '<div class="tabs"><slot /></div>' },
  TabPanel: { props: ['header'], template: '<section class="tab"><slot /></section>' }
}

const varsayilanMocklar = () => {
  avansAPI.ozet.mockResolvedValue({
    data: { avanslar, ...ozet }
  })
  avansAPI.mahsuplar.mockResolvedValue({ data: mahsuplar })
  avansAPI.mahsupEt.mockResolvedValue({ data: { id: 8 } })
  avansAPI.mahsupIptal.mockResolvedValue({ data: null })
  cariHesapAPI.getAll.mockResolvedValue({ data: cariler })
  faturaAPI.getAll.mockResolvedValue({ data: faturalar })
}

const kur = async ({ admin = true, yetkiler = admin ? [] : ['FINANS_READ'] } = {}) => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: admin ? 'ADMIN' : 'USER' }
  auth.yetkiYuklendi = true
  auth.yetkiler = yetkiler
  const w = mount(Avanslar, {
    global: {
      plugins: [pinia, PrimeVue, ToastService, i18n],
      stubs
    }
  })
  await flushPromises()
  return w
}

describe('Avanslar.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    varsayilanMocklar()
    confirmMock.require.mockImplementation((opts) => {
      opts.accept?.()
    })
    localStorage.clear()
    i18n.global.locale.value = 'tr'
  })

  it('ilk yüklemede özet, mahsuplar, cariler ve faturaları çağırır', async () => {
    const w = await kur()

    expect(avansAPI.ozet).toHaveBeenCalledWith({})
    expect(avansAPI.mahsuplar).toHaveBeenCalledWith({})
    expect(cariHesapAPI.getAll).toHaveBeenCalledWith({ size: 500 })
    expect(faturaAPI.getAll).toHaveBeenCalledWith({ size: 500 })

    expect(w.vm.avanslar).toHaveLength(2)
    expect(w.vm.mahsuplar).toHaveLength(1)
    expect(w.vm.ozet.toplamAdet).toBe(2)
    expect(w.vm.ozet.toplamKalan).toBe(800)
    expect(w.vm.ozet.musteriAvansi).toBe(1000)
    expect(w.vm.ozet.tedarikciAvansi).toBe(500)
    expect(w.vm.cariler).toHaveLength(2)
    expect(w.vm.faturalar).toHaveLength(8)
  })

  it('KPI değerlerini, açık avans ve mahsup geçmişi kartlarını render eder', async () => {
    const w = await kur()
    const metin = w.text()

    expect(metin).toContain(i18n.global.t('avanslar.kpiToplam'))
    expect(metin).toContain(i18n.global.t('avanslar.kpiMusteriAvansi'))
    expect(metin).toContain(i18n.global.t('avanslar.kpiTedarikciAvansi'))
    expect(metin).toContain(i18n.global.t('avanslar.kpiKullanilabilir'))
    expect(metin).toContain(formatCurrency(1000))
    expect(metin).toContain(formatCurrency(500))
    expect(metin).toContain(formatCurrency(800))

    const avansKartlari = w.findAll('[data-test="avans-mobil-kart"]')
    expect(avansKartlari).toHaveLength(2)
    const ilkKart = avansKartlari[0].text()
    expect(ilkKart).toContain('Acme Ltd.')
    expect(ilkKart).toContain(i18n.global.t('avanslar.turMusteri'))
    expect(ilkKart).toContain(formatCurrency(1000))
    expect(ilkKart).toContain(formatCurrency(200))
    expect(ilkKart).toContain(formatCurrency(800))

    const mahsupKartlari = w.findAll('[data-test="mahsup-mobil-kart"]')
    expect(mahsupKartlari).toHaveLength(1)
    const mahsupKart = mahsupKartlari[0].text()
    expect(mahsupKart).toContain('SF-2026-001')
    expect(mahsupKart).toContain(i18n.global.t('avanslar.faturaTuruSatis'))
    expect(mahsupKart).toContain(formatCurrency(200))
  })

  it('filtre değişince ozet ve mahsuplar doğru parametrelerle çağrılır, temizleme sıfırlar', async () => {
    const w = await kur()
    vi.clearAllMocks()

    w.vm.q = 'Acme'
    w.vm.cariId = 1
    w.vm.filtreDegisti()
    await flushPromises()

    expect(avansAPI.ozet).toHaveBeenLastCalledWith({ q: 'Acme', cariId: 1 })
    expect(avansAPI.mahsuplar).toHaveBeenLastCalledWith({ cariId: 1 })

    vi.clearAllMocks()
    w.vm.filtreTemizle()
    await flushPromises()
    expect(avansAPI.ozet).toHaveBeenLastCalledWith({})
    expect(avansAPI.mahsuplar).toHaveBeenLastCalledWith({})
  })

  it('mahsup dialogunda fatura seçeneklerini cari, tür ve açıklık kurallarına göre filtreler', async () => {
    const w = await kur()
    w.vm.mahsupAc(avanslar[0])
    await nextTick()

    expect(w.vm.mahsupDialog).toBe(true)
    const ids = w.vm.faturaSecenekleri.map((o) => o.value)
    expect(ids).toEqual([11, 13])
    expect(w.vm.faturaSecenekleri[0].label).toContain('SF-2026-001')
    expect(w.vm.faturaSecenekleri[0].label).toContain(formatCurrency(1500))
    expect(ids).not.toContain(12)
    expect(ids).not.toContain(14)
    expect(ids).not.toContain(15)
    expect(ids).not.toContain(16)
    expect(ids).not.toContain(17)

    // ODEME avansı yalnızca ALIŞ faturasına mahsup edilir.
    w.vm.mahsupAc(avanslar[1])
    await nextTick()
    // kalan 0 olan avans için mahsup başlatılmaz
    expect(w.vm.mahsupAvans?.hareketId).toBe(100)

    w.vm.mahsupAvans = avanslar[1]
    await nextTick()
    const alisIds = w.vm.faturaSecenekleri.map((o) => o.value)
    expect(alisIds).toEqual([18])
  })

  it('fatura seçilince tutarı min(avans kalanı, fatura kalanı) olarak varsayılan yapar', async () => {
    const w = await kur()
    w.vm.mahsupAc(avanslar[0])
    await nextTick()

    w.vm.mahsupForm.faturaId = 11
    await nextTick()
    expect(w.vm.mahsupForm.tutar).toBe(800)

    w.vm.mahsupForm.faturaId = 13
    await nextTick()
    expect(w.vm.mahsupForm.tutar).toBe(100)
  })

  it('tutar avans veya fatura kalanını aşarsa inline hata verir ve gönderimi engeller', async () => {
    const w = await kur()
    w.vm.mahsupAc(avanslar[0])
    await nextTick()
    w.vm.mahsupForm.faturaId = 11
    await nextTick()

    w.vm.mahsupForm.tutar = 900
    await nextTick()
    expect(w.vm.avansAsimi).toBe(true)
    expect(w.vm.tutarHatasi).toBe(i18n.global.t('avanslar.tutarAvansAsim'))
    expect(w.find('[data-test="avans-mahsup-gonder"]').attributes('disabled')).toBeDefined()
    expect(w.text()).toContain(i18n.global.t('avanslar.tutarAvansAsim'))
    await w.vm.mahsupKaydet()
    expect(avansAPI.mahsupEt).not.toHaveBeenCalled()

    w.vm.mahsupForm.faturaId = 13
    await nextTick()
    w.vm.mahsupForm.tutar = 150
    await nextTick()
    expect(w.vm.faturaAsimi).toBe(true)
    expect(w.vm.tutarHatasi).toBe(i18n.global.t('avanslar.tutarFaturaAsim'))
    await w.vm.mahsupKaydet()
    expect(avansAPI.mahsupEt).not.toHaveBeenCalled()
  })

  it('canlı önizlemede avans ve fatura kalanını tutar kadar azaltır', async () => {
    const w = await kur()
    w.vm.mahsupAc(avanslar[0])
    await nextTick()
    w.vm.mahsupForm.faturaId = 11
    await nextTick()
    w.vm.mahsupForm.tutar = 300
    await nextTick()

    expect(w.vm.avansSonrasi).toBe(500)
    expect(w.vm.faturaSonrasi).toBe(1200)
    expect(w.find('[data-test="avans-onizleme-avans-kalan"]').text()).toContain(formatCurrency(500))
    expect(w.find('[data-test="avans-onizleme-fatura-kalan"]').text()).toContain(formatCurrency(1200))
  })

  it('başarılı mahsupta doğru payload gönderir, dialogu kapatır ve verileri yeniler', async () => {
    const w = await kur()
    w.vm.mahsupAc(avanslar[0])
    await nextTick()
    w.vm.mahsupForm.faturaId = 11
    await nextTick()
    w.vm.mahsupForm.tutar = 300
    w.vm.mahsupForm.tarih = new Date(2026, 1, 15)
    w.vm.mahsupForm.aciklama = '  Kısmi mahsup  '
    await nextTick()

    vi.clearAllMocks()
    await w.vm.mahsupKaydet()

    expect(avansAPI.mahsupEt).toHaveBeenCalledWith({
      avansHareketId: 100,
      faturaId: 11,
      tutar: 300,
      tarih: '2026-02-15',
      aciklama: 'Kısmi mahsup'
    })
    expect(w.vm.mahsupDialog).toBe(false)
    expect(avansAPI.ozet).toHaveBeenCalled()
    expect(avansAPI.mahsuplar).toHaveBeenCalled()
  })

  it('backend hatasını inline ve toast ile gösterir, dialogu açık tutar', async () => {
    const w = await kur()
    w.vm.mahsupAc(avanslar[0])
    await nextTick()
    w.vm.mahsupForm.faturaId = 11
    await nextTick()

    avansAPI.mahsupEt.mockRejectedValueOnce({
      response: { data: { message: 'Sunucu reddetti' } }
    })
    await w.vm.mahsupKaydet()

    expect(w.vm.mahsupDialog).toBe(true)
    expect(w.vm.mahsupGenelHata).toBe('Sunucu reddetti')
    expect(w.find('[data-test="avans-mahsup-hata"]').text()).toContain('Sunucu reddetti')
    expect(w.vm.mahsupEdiliyor).toBe(false)
  })

  it('mahsup iptali onay ister, mahsupIptal ucunu çağırır ve verileri yeniler', async () => {
    const w = await kur()
    vi.clearAllMocks()

    w.vm.mahsupIptalAc(mahsuplar[0])
    await flushPromises()

    expect(confirmMock.require).toHaveBeenCalledTimes(1)
    const secenekler = confirmMock.require.mock.calls[0][0]
    expect(secenekler.header).toBe(i18n.global.t('avanslar.iptalBaslik'))
    expect(secenekler.message).toBe(i18n.global.t('avanslar.iptalOnay'))
    expect(avansAPI.mahsupIptal).toHaveBeenCalledWith(7)
    expect(avansAPI.ozet).toHaveBeenCalled()
    expect(avansAPI.mahsuplar).toHaveBeenCalled()
  })

  it('yazma yetkisi olmayan kullanıcıya mahsup ve iptal aksiyonlarını gizler', async () => {
    const w = await kur({ admin: false, yetkiler: ['FINANS_READ'] })
    expect(w.findAll('[data-test="avans-mahsup-et"]')).toHaveLength(0)
    expect(w.findAll('[data-test="avans-mobil-mahsup"]')).toHaveLength(0)
    expect(w.findAll('[data-test="mahsup-iptal"]')).toHaveLength(0)
    expect(w.findAll('[data-test="mahsup-mobil-iptal"]')).toHaveLength(0)
  })
})
