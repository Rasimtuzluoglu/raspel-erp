import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import { virmanAPI, cariHesapAPI, bankaAPI, kasaAPI, dovizAPI } from '../../api/index.js'
import { formatCurrency } from '../../utils/format.js'
import { ortakStublar } from './modulTestYardimci.js'

vi.mock('../../api/index.js', () => ({
  apiClient: {},
  kullaniciAPI: {},
  sirketAPI: {},
  virmanAPI: {
    liste: vi.fn(),
    ozet: vi.fn(),
    olustur: vi.fn(),
    iptal: vi.fn()
  },
  cariHesapAPI: { getAll: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  kasaAPI: { getAll: vi.fn() },
  dovizAPI: { getKurlar: vi.fn() }
}))

import Virman from '../Virman.vue'

const cariler = [
  { id: 1, ad: 'Acme Ltd.', bakiye: 1000 },
  { id: 2, ad: 'Beta A.Ş.', bakiye: 2000 }
]

const bankalar = [
  { id: 10, ad: 'Ziraat Vadesiz', bakiye: 5000 },
  { id: 11, ad: 'İş Bankası', bakiye: 3000 }
]

const kasalar = [{ id: 20, ad: 'Merkez Kasa', bakiye: 800 }]

const liste = [
  {
    id: 1,
    virmanNo: 'VRM-1001',
    tur: 'CARI_CARI',
    kaynakTur: 'CARI',
    kaynakId: 1,
    kaynakAd: 'Acme Ltd.',
    hedefTur: 'CARI',
    hedefId: 2,
    hedefAd: 'Beta A.Ş.',
    tutar: 1500,
    paraBirimi: 'TRY',
    tarih: '2026-01-10',
    valorTarihi: '2026-01-10',
    aciklama: 'Mahsup',
    durum: 'TAMAMLANDI',
    kaynakHareketId: 11,
    hedefHareketId: 12,
    olusturanId: 5,
    olusturmaTarihi: '2026-01-10T10:00:00'
  },
  {
    id: 2,
    virmanNo: 'VRM-1002',
    tur: 'BANKA_BANKA',
    kaynakTur: 'BANKA',
    kaynakId: 10,
    kaynakAd: 'Ziraat Vadesiz',
    hedefTur: 'BANKA',
    hedefId: 11,
    hedefAd: 'İş Bankası',
    tutar: 5000,
    paraBirimi: 'TRY',
    tarih: '2026-01-11',
    valorTarihi: '2026-01-11',
    aciklama: '',
    durum: 'TAMAMLANDI',
    kaynakHareketId: 21,
    hedefHareketId: 22,
    olusturanId: 5,
    olusturmaTarihi: '2026-01-11T10:00:00'
  },
  {
    id: 3,
    virmanNo: 'VRM-1003',
    tur: 'CARI_BANKA',
    kaynakTur: 'CARI',
    kaynakId: 1,
    kaynakAd: 'Acme Ltd.',
    hedefTur: 'BANKA',
    hedefId: 10,
    hedefAd: 'Ziraat Vadesiz',
    tutar: 250,
    paraBirimi: 'TRY',
    tarih: '2026-01-12',
    valorTarihi: '2026-01-12',
    aciklama: '',
    durum: 'IPTAL',
    iptalEdenId: 3,
    iptalTarihi: '2026-01-12T12:00:00',
    iptalNedeni: 'Mükerrer kayıt',
    olusturanId: 5,
    olusturmaTarihi: '2026-01-12T09:00:00'
  }
]

const ozet = {
  toplamAdet: 12,
  toplamTutar: 45000,
  bugunAdet: 3,
  bugunTutar: 7500,
  onayBekleyenAdet: 2,
  iptalAdet: 1,
  turDagilimi: { CARI_CARI: { adet: 5, tutar: 10000 } }
}

const DialogStub = {
  props: ['visible', 'header', 'size'],
  emits: ['update:visible'],
  template:
    '<div v-if="visible" class="dialog-stub"><span class="dialog-baslik">{{ header }}</span><slot /><slot name="footer" /></div>'
}

const stubs = {
  ...ortakStublar,
  AppDialog: DialogStub,
  AppDataTable: {
    props: ['value', 'totalRecords', 'rows', 'loading', 'lazy'],
    emits: ['page', 'sort', 'row-click'],
    template: '<div class="tablo-stub"><slot name="empty" /><slot /></div>'
  },
  Column: true,
  ListeDurumu: {
    props: ['hata', 'yenidenDene'],
    template: '<div class="liste-durumu-stub">{{ hata }}</div>'
  },
  IconField: { template: '<div><slot /></div>' },
  InputIcon: true
}

const varsayilanMocklar = () => {
  virmanAPI.liste.mockResolvedValue({
    data: { content: liste, totalElements: liste.length, totalPages: 1, number: 0, size: 25 }
  })
  virmanAPI.ozet.mockResolvedValue({ data: ozet })
  virmanAPI.olustur.mockResolvedValue({ data: { id: 4, durum: 'TAMAMLANDI' } })
  virmanAPI.iptal.mockResolvedValue({ data: { id: 1, durum: 'IPTAL' } })
  cariHesapAPI.getAll.mockResolvedValue({ data: cariler })
  bankaAPI.getAll.mockResolvedValue({ data: { content: bankalar } })
  kasaAPI.getAll.mockResolvedValue({ data: { content: kasalar } })
  dovizAPI.getKurlar.mockResolvedValue({ data: [] })
}

const kur = async ({ admin = true, yetkiler = admin ? [] : ['FINANS_READ'] } = {}) => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: admin ? 'ADMIN' : 'USER' }
  auth.yetkiYuklendi = true
  auth.yetkiler = yetkiler
  const w = mount(Virman, {
    global: {
      plugins: [pinia, PrimeVue, ToastService, ConfirmationService, i18n],
      stubs
    }
  })
  await flushPromises()
  return w
}

describe('Virman.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    varsayilanMocklar()
    localStorage.clear()
    i18n.global.locale.value = 'tr'
  })

  it('ilk yüklemede özet, liste ve hesap listelerini çağırır', async () => {
    const w = await kur()

    expect(virmanAPI.ozet).toHaveBeenCalledTimes(1)
    expect(virmanAPI.liste).toHaveBeenCalledWith({ page: 0, size: 25 })
    expect(cariHesapAPI.getAll).toHaveBeenCalledWith({ size: 500 })
    expect(bankaAPI.getAll).toHaveBeenCalled()
    expect(kasaAPI.getAll).toHaveBeenCalled()

    expect(w.vm.list).toHaveLength(3)
    expect(w.vm.cariler).toHaveLength(2)
    expect(w.vm.bankalar).toHaveLength(2)
    expect(w.vm.kasalar).toHaveLength(1)
    expect(w.vm.ozet.bugunAdet).toBe(3)
    expect(w.vm.ozet.onayBekleyenAdet).toBe(2)
  })

  it('KPI değerlerini ve liste satırlarını render eder', async () => {
    const w = await kur()
    const metin = w.text()

    expect(metin).toContain(i18n.global.t('virman.kpiBugunAdet'))
    expect(metin).toContain(i18n.global.t('virman.kpiBugunHacim'))
    expect(metin).toContain(i18n.global.t('virman.kpiOnayBekleyen'))
    expect(metin).toContain(i18n.global.t('virman.kpiToplam'))
    expect(metin).toContain(formatCurrency(7500))
    expect(metin).toContain(formatCurrency(45000))

    const kartlar = w.findAll('[data-test="virman-mobil-kart"]')
    expect(kartlar).toHaveLength(3)
    const ilkKart = kartlar[0].text()
    expect(ilkKart).toContain('VRM-1001')
    expect(ilkKart).toContain('Acme Ltd.')
    expect(ilkKart).toContain('Beta A.Ş.')
    expect(ilkKart).toContain(formatCurrency(1500))
    expect(ilkKart).toContain(i18n.global.t('virman.turCariCari'))
    expect(ilkKart).toContain(i18n.global.t('virman.durumTamamlandi'))
  })

  it('filtre değişince liste doğru parametrelerle çağrılır ve temizleme sıfırlar', async () => {
    const w = await kur()
    vi.clearAllMocks()

    w.vm.q = 'Acme'
    w.vm.tur = 'CARI_BANKA'
    w.vm.durum = 'TAMAMLANDI'
    w.vm.baslangic = new Date(2026, 0, 1)
    w.vm.bitis = new Date(2026, 0, 31)
    w.vm.filtreDegisti()
    await flushPromises()

    expect(virmanAPI.liste).toHaveBeenLastCalledWith({
      q: 'Acme',
      tur: 'CARI_BANKA',
      durum: 'TAMAMLANDI',
      baslangic: '2026-01-01',
      bitis: '2026-01-31',
      page: 0,
      size: 25
    })

    vi.clearAllMocks()
    w.vm.filtreTemizle()
    await flushPromises()
    expect(virmanAPI.liste).toHaveBeenLastCalledWith({ page: 0, size: 25 })
  })

  it('yeni virman dialogunda aynı hesap engellenir ve hedef listesinden çıkarılır', async () => {
    const w = await kur()
    w.vm.yeniAc()
    await nextTick()
    expect(w.vm.yeniDialog).toBe(true)

    w.vm.form.kaynakTur = 'CARI'
    w.vm.form.hedefTur = 'CARI'
    await nextTick()
    w.vm.form.kaynakId = 1
    await nextTick()

    const hedefSecenekleri = w.vm.hedefHesapSecenekleri.map((o) => o.value)
    expect(hedefSecenekleri).not.toContain(1)
    expect(hedefSecenekleri).toContain(2)

    // UI'yi atlayip ayni hesabi zorla: dogrulama yine engeller.
    w.vm.form.hedefId = 1
    await nextTick()
    expect(w.vm.ayniHesap).toBe(true)

    await w.vm.olustur()
    expect(virmanAPI.olustur).not.toHaveBeenCalled()
    expect(w.vm.formHatalar.hedef).toBe(i18n.global.t('virman.ayniHesapHata'))
  })

  it('CARI_CARI ve CARI_BANKA için bakiye etkisi önizlemesini hesaplar', async () => {
    const w = await kur()
    w.vm.yeniAc()
    await nextTick()

    // CARI_CARI: kaynak -, hedef +
    w.vm.form.hedefTur = 'CARI'
    await nextTick()
    w.vm.form.kaynakId = 1
    w.vm.form.hedefId = 2
    w.vm.form.tutar = 300
    await nextTick()

    expect(w.vm.kaynakSonrasi).toBe(700)
    expect(w.vm.hedefSonrasi).toBe(2300)
    expect(w.vm.yonBilgisi).toBe(i18n.global.t('virman.yonMahsup'))
    expect(w.find('[data-test="virman-kaynak-sonraki"]').text()).toContain(formatCurrency(700))
    expect(w.find('[data-test="virman-hedef-sonraki"]').text()).toContain(formatCurrency(2300))

    // CARI_BANKA: cari +, banka +
    w.vm.form.hedefTur = 'BANKA'
    await nextTick()
    w.vm.form.kaynakId = 1
    w.vm.form.hedefId = 10
    w.vm.form.tutar = 250
    await nextTick()

    expect(w.vm.kaynakSonrasi).toBe(1250)
    expect(w.vm.hedefSonrasi).toBe(5250)
    expect(w.vm.yonBilgisi).toBe(i18n.global.t('virman.yonTahsilat'))
  })

  it('banka/kasa kaynaklı çıkışta yetersiz bakiye uyarır ve submit engellenir', async () => {
    const w = await kur()
    w.vm.yeniAc()
    await nextTick()

    w.vm.form.kaynakTur = 'BANKA'
    await nextTick()
    w.vm.form.kaynakId = 10
    w.vm.form.hedefTur = 'CARI'
    await nextTick()
    w.vm.form.hedefId = 1
    w.vm.form.tutar = 6000
    await nextTick()

    expect(w.vm.yetersizBakiye).toBe(true)
    expect(w.find('[data-test="virman-yetersiz-bakiye"]').exists()).toBe(true)
    expect(w.find('[data-test="virman-olustur"]').attributes('disabled')).toBeDefined()

    await w.vm.olustur()
    expect(virmanAPI.olustur).not.toHaveBeenCalled()
  })

  it('başarılı oluşturmada doğru payload gönderir, dialogu kapatır ve verileri yeniler', async () => {
    const w = await kur()
    w.vm.yeniAc()
    await nextTick()

    w.vm.form.kaynakTur = 'CARI'
    w.vm.form.hedefTur = 'BANKA'
    await nextTick()
    w.vm.form.kaynakId = 1
    w.vm.form.hedefId = 10
    w.vm.form.tutar = 250.5
    w.vm.form.tarih = new Date(2026, 0, 15)
    w.vm.form.valorTarihi = null
    w.vm.form.aciklama = '  Kasa devri  '
    await nextTick()

    vi.clearAllMocks()
    virmanAPI.olustur.mockResolvedValue({ data: { id: 4, durum: 'TAMAMLANDI' } })
    await w.vm.olustur()

    expect(virmanAPI.olustur).toHaveBeenCalledWith({
      kaynakTur: 'CARI',
      kaynakId: 1,
      hedefTur: 'BANKA',
      hedefId: 10,
      tutar: 250.5,
      tarih: '2026-01-15',
      valorTarihi: '2026-01-15',
      aciklama: 'Kasa devri'
    })
    expect(w.vm.yeniDialog).toBe(false)
    expect(virmanAPI.liste).toHaveBeenCalled()
    expect(virmanAPI.ozet).toHaveBeenCalled()
  })

  it('backend hatasını inline ve toast ile gösterir, dialogu açık tutar', async () => {
    const w = await kur()
    w.vm.yeniAc()
    await nextTick()
    w.vm.form.kaynakId = 1
    w.vm.form.hedefId = 10
    w.vm.form.tutar = 100
    await nextTick()

    virmanAPI.olustur.mockRejectedValueOnce({
      response: { data: { message: 'Sunucu reddetti' } }
    })
    await w.vm.olustur()

    expect(w.vm.yeniDialog).toBe(true)
    expect(w.vm.formGenelHata).toBe('Sunucu reddetti')
    expect(w.find('[data-test="virman-form-hata"]').text()).toContain('Sunucu reddetti')
    expect(w.vm.olusturuluyor).toBe(false)
  })

  it('iptal dialogu gerekçeyi doğrular ve iptal ucunu çağırır', async () => {
    const w = await kur()
    const kayit = w.vm.list[0]
    w.vm.iptalAc(kayit)
    await nextTick()
    expect(w.vm.iptalDialog).toBe(true)

    w.vm.iptalGerekce = 'ab'
    await w.vm.iptalKaydet()
    expect(virmanAPI.iptal).not.toHaveBeenCalled()
    expect(w.vm.iptalHata).toBe(i18n.global.t('virman.iptalGerekceKisa'))
    expect(w.text()).toContain(i18n.global.t('virman.iptalGerekceKisa'))

    w.vm.iptalGerekce = 'Hatali kayit'
    vi.clearAllMocks()
    await w.vm.iptalKaydet()

    expect(virmanAPI.iptal).toHaveBeenCalledWith(1, { gerekce: 'Hatali kayit' })
    expect(w.vm.iptalDialog).toBe(false)
    expect(virmanAPI.liste).toHaveBeenCalled()
    expect(virmanAPI.ozet).toHaveBeenCalled()
  })

  it('BANKA_BANKA için onay notunu ve tamamlanmış kayıtta iptal engelini gösterir', async () => {
    const w = await kur()

    // Form: BANKA -> BANKA onay notu
    w.vm.yeniAc()
    await nextTick()
    w.vm.form.kaynakTur = 'BANKA'
    await nextTick()
    w.vm.form.hedefTur = 'BANKA'
    await nextTick()
    expect(w.find('[data-test="virman-yon-notu"]').text()).toContain(
      i18n.global.t('virman.bankaBankaOnayNotu')
    )

    // Tamamlanmış banka-banka kaydında iptal butonu devre dışı + ipucu
    const bankaBanka = w.vm.list.find((k) => k.id === 2)
    expect(w.vm.iptalEdilebilir(bankaBanka)).toBe(false)
    const iptalButonlari = w.findAll('[data-test="virman-mobil-iptal"]')
    expect(iptalButonlari).toHaveLength(2)
    expect(iptalButonlari[1].attributes('disabled')).toBeDefined()
    expect(iptalButonlari[1].attributes('title')).toBe(
      i18n.global.t('virman.iptalBankaBankaIpucu')
    )

    // IPTAL durumundaki kayıtta iptal yok
    const iptalKayit = w.vm.list.find((k) => k.durum === 'IPTAL')
    expect(w.vm.iptalEdilebilir(iptalKayit)).toBe(false)
    w.vm.iptalAc(iptalKayit)
    expect(w.vm.iptalDialog).toBe(false)

    // Detay dialogunda tüm bilgiler ve ipucu
    w.vm.detayAc(bankaBanka)
    await nextTick()
    const detayMetni = w.find('.dialog-stub').text()
    expect(detayMetni).toContain('VRM-1002')
    expect(detayMetni).toContain('Ziraat Vadesiz')
    expect(detayMetni).toContain('İş Bankası')
    expect(detayMetni).toContain(formatCurrency(5000))
    expect(detayMetni).toContain(i18n.global.t('virman.iptalBankaBankaIpucu'))
  })

  it('yazma yetkisi olmayan kullanıcıya yeni virman ve iptal aksiyonlarını gizler', async () => {
    const w = await kur({ admin: false, yetkiler: ['FINANS_READ'] })
    expect(w.find('[data-test="virman-yeni"]').exists()).toBe(false)
    expect(w.findAll('[data-test="virman-iptal"]')).toHaveLength(0)
    expect(w.findAll('[data-test="virman-mobil-iptal"]')).toHaveLength(0)
  })

  describe('dovizli hesaplar', () => {
    const dovizBanka = { id: 12, ad: 'Dolar Banka', bakiye: 3450, paraBirimi: 'USD', dovizBakiye: 100 }
    const dovizKasa = { id: 21, ad: 'Dolar Kasa', bakiye: 1725, paraBirimi: 'USD', dovizBakiye: 50 }

    const dovizliKur = () => {
      dovizAPI.getKurlar.mockResolvedValue({
        data: [{ dovizKodu: 'USD', satisKuru: 34.5 }]
      })
    }

    it('dovizli hesap secenek etiketi para birimi, doviz bakiyesi ve TL karsiligi icerir', async () => {
      const w = await kur()
      w.vm.bankalar.push(dovizBanka)
      w.vm.yeniAc()
      w.vm.form.kaynakTur = 'BANKA'
      await nextTick()

      const option = w.vm.kaynakHesapSecenekleri.find((o) => o.value === 12)
      expect(option.label).toContain('Dolar Banka (USD)')
      expect(option.label).toContain('100,00 USD')
      expect(option.label).toContain(formatCurrency(3450))

      // TRY hesap etiketi korunur.
      const tryOption = w.vm.kaynakHesapSecenekleri.find((o) => o.value === 10)
      expect(tryOption.label).toBe(`Ziraat Vadesiz · ${formatCurrency(5000)}`)
    })

    it('dovizli tarafta bilgi notu ve kurla doviz karsiligi onizlemesi gosterir', async () => {
      dovizliKur()
      const w = await kur()
      w.vm.bankalar.push(dovizBanka)
      w.vm.yeniAc()
      w.vm.form.kaynakTur = 'BANKA'
      await nextTick()
      w.vm.form.kaynakId = 12
      w.vm.form.hedefTur = 'CARI'
      await nextTick()
      w.vm.form.hedefId = 1
      w.vm.form.tutar = 345
      await flushPromises()
      await nextTick()

      expect(w.find('[data-test="virman-doviz-notu"]').text()).toContain(
        i18n.global.t('virman.dovizNotu')
      )
      const karsilik = w.find('[data-test="virman-kaynak-doviz"]')
      expect(karsilik.exists()).toBe(true)
      expect(karsilik.text()).toContain('≈ 10,00 USD')
      // Dovizli kaynakta client-side yetersiz bakiye engeli yok.
      expect(w.vm.yetersizBakiye).toBe(false)
    })

    it('BANKA_BANKA dovizli transferi engeller ve submit etmez', async () => {
      const w = await kur()
      w.vm.bankalar.push(dovizBanka)
      w.vm.yeniAc()
      w.vm.form.kaynakTur = 'BANKA'
      w.vm.form.hedefTur = 'BANKA'
      await nextTick()
      w.vm.form.kaynakId = 12
      w.vm.form.hedefId = 10
      w.vm.form.tutar = 100
      await nextTick()

      expect(w.vm.dovizEngelMetni).toBe(i18n.global.t('virman.bankaBankaDovizDesteklenmiyor'))
      const uyari = w.find('[data-test="virman-doviz-engel"]')
      expect(uyari.exists()).toBe(true)
      expect(uyari.text()).toContain(i18n.global.t('virman.bankaBankaDovizDesteklenmiyor'))
      expect(w.find('[data-test="virman-olustur"]').attributes('disabled')).toBeDefined()

      await w.vm.olustur()
      expect(virmanAPI.olustur).not.toHaveBeenCalled()
    })

    it('farkli para birimli iki hesap arasi transferi engeller, ayni para birimine izin verir', async () => {
      const w = await kur()
      w.vm.bankalar.push(dovizBanka)
      w.vm.kasalar.push(dovizKasa)
      w.vm.yeniAc()
      w.vm.form.kaynakTur = 'BANKA'
      w.vm.form.hedefTur = 'KASA'
      await nextTick()
      w.vm.form.kaynakId = 12 // USD
      w.vm.form.hedefId = 20 // TRY kasa
      w.vm.form.tutar = 100
      await nextTick()

      expect(w.vm.dovizEngelMetni).toBe(i18n.global.t('virman.farkliParaBirimiDesteklenmiyor'))
      expect(w.find('[data-test="virman-doviz-engel"]').exists()).toBe(true)
      await w.vm.olustur()
      expect(virmanAPI.olustur).not.toHaveBeenCalled()

      // Ayni para birimi (USD banka -> USD kasa) serbest.
      w.vm.form.hedefId = 21
      await nextTick()
      expect(w.vm.dovizEngelMetni).toBe('')
    })

    it('liste ve detayda doviz karsiligini (dovizTutar @ kur) gosterir', async () => {
      const w = await kur()
      const dovizKayit = {
        id: 9,
        virmanNo: 'VRM-1009',
        tur: 'CARI_BANKA',
        kaynakTur: 'CARI',
        kaynakId: 1,
        kaynakAd: 'Acme Ltd.',
        hedefTur: 'BANKA',
        hedefId: 12,
        hedefAd: 'Dolar Banka',
        tutar: 3450,
        paraBirimi: 'USD',
        dovizTutar: 100,
        kur: 34.5,
        tarih: '2026-01-15',
        valorTarihi: '2026-01-15',
        aciklama: '',
        durum: 'TAMAMLANDI',
        olusturanId: 5,
        olusturmaTarihi: '2026-01-15T10:00:00'
      }
      w.vm.list = [...w.vm.list, dovizKayit]
      await nextTick()

      const altlar = w.findAll('[data-test="virman-doviz-alt"]')
      expect(altlar.length).toBeGreaterThan(0)
      expect(altlar.some((a) => a.text().includes('100,00 USD @ 34,50'))).toBe(true)

      w.vm.detayAc(dovizKayit)
      await nextTick()
      const detayDoviz = w.find('[data-test="virman-detay-doviz"]')
      expect(detayDoviz.exists()).toBe(true)
      expect(detayDoviz.text()).toContain('100,00 USD @ 34,50')
    })
  })
})
