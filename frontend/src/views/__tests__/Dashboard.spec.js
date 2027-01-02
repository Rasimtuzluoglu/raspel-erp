import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { nextTick } from 'vue'
import i18n from '../../i18n.js'
import Dashboard from '../Dashboard.vue'
import AppSelect from '../../components/form/AppSelect.vue'
import { dashboardAPI, excelAPI, dovizAPI, ajandaAPI } from '../../api/index.js'
import { formatPara } from '../../utils/format.js'
import { __sonOlay, __bagli, __aktif } from '../../composables/useDashboardCanli.js'

const { routerPush } = vi.hoisted(() => ({ routerPush: vi.fn() }))

vi.mock('../../api/index.js', () => ({
  dashboardAPI: {
    kokpit: vi.fn(),
    tercihGetir: vi.fn(),
    tercihKaydet: vi.fn(),
    akis: vi.fn(),
    gorevler: vi.fn(),
    grafikler: vi.fn()
  },
  excelAPI: {
    dashboard: vi.fn()
  },
  dovizAPI: {
    getKurlar: vi.fn().mockResolvedValue({ data: [] }),
    guncelle: vi.fn().mockResolvedValue({ data: [] })
  },
  hareketAPI: {
    create: vi.fn().mockResolvedValue({ data: {} })
  },
  onaylarAPI: {
    bekleyen: vi.fn().mockResolvedValue({ data: { content: [] } }),
    karar: vi.fn().mockResolvedValue({ data: {} })
  },
  cariHesapAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: [] }),
    getById: vi.fn().mockResolvedValue({ data: null })
  },
  ajandaAPI: {
    yaklasan: vi.fn()
  }
}))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => ({
    sirketId: 1,
    isAdmin: true,
    kullanici: { id: 1, displayName: 'Test Kullanıcı', role: 'ADMIN' }
  })
}))

vi.mock('../../composables/useDashboardCanli.js', async () => {
  const { ref } = await import('vue')
  const sonOlay = ref(null)
  const bagli = ref(true)
  const aktif = ref(true)
  return {
    CANLI_YENILEME_GECIKME_MS: 2000,
    __sonOlay: sonOlay,
    __bagli: bagli,
    __aktif: aktif,
    useDashboardCanli: () => ({
      aktif,
      bagli,
      sonOlay,
      yenidenBaglandi: ref(0),
      ayarla: vi.fn()
    })
  }
})

const { toast } = vi.hoisted(() => ({
  toast: { basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toast
}))

/** Tembel (defineAsyncComponent) bileşenlerin çözülmesini bekler. */
const asyncBekle = async () => {
  await flushPromises()
  await vi.dynamicImportSettled()
  await nextTick()
  await flushPromises()
  await nextTick()
}

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush }),
  useRoute: () => ({ path: '/' })
}))

const RouterLinkStub = {
  props: ['to'],
  template: '<a :data-to="JSON.stringify(to)"><slot /></a>'
}

const kpiListesi = [
  ['netNakit', 'Net Nakit', 120000],
  ['alacak', 'Alacak', 90000],
  ['verecek', 'Verecek', 40000],
  ['netCalismaSermayesi', 'Net Çalışma Sermayesi', 170000],
  ['ciro', 'Dönem Cirosu', 300000],
  ['brutKar', 'Dönem Kârı', 80000],
  ['marj', 'Kâr Marjı', 26.6],
  ['vadesiGecen', 'Vadesi Geçen', 15000]
].map(([anahtar, etiket, deger]) => ({
  anahtar,
  etiket,
  deger,
  sparkline: [],
  kritik: anahtar === 'vadesiGecen',
  hedef: { route: '/kasa', query: {} }
}))

const kokpitVerisi = () => ({
  donem: { kod: 'BU_AY', etiket: 'Bu Ay' },
  ozet: kpiListesi,
  kritikDurum: [
    { anahtar: 'vadesiGecen', etiket: 'Vadesi Geçen', seviye: 'KRITIK', tutar: 15000, adet: 3, hedef: { route: '/tahsilat', query: {} } }
  ],
  nakit: {
    kasa: 20000,
    banka: 100000,
    toplam: 120000,
    trendYuzde: 4.2,
    sparkline: [1, 2, 3],
    gunlukAkis: [{ net: 100 }],
    projeksiyon: { tahminiBitisBakiyesi: 140000, toplamBeklenenGiris: 5000, toplamBeklenenCikis: 3000, gunSayisi: 30, gunluk: [{ tarih: '2026-11-06', giris: 100, cikis: 50, net: 50, kumulatif: 120000 }, { tarih: '2026-11-07', giris: 0, cikis: 0, net: 0, kumulatif: 120000 }] },
    hedef: { route: '/kasa', query: {} }
  },
  alacakVerecek: {
    alacakToplam: 60000,
    verecekToplam: 20000,
    net: 40000,
    tahsilatOrani: 70,
    yaslanma: [],
    borclular: [],
    tedarikciler: [],
    hedef: { route: '/cari-hesaplar', query: {} }
  },
  takvim: {
    toplamGiris: 100,
    toplamCikis: 50,
    net: 50,
    gunler: [
      { tarih: '2026-11-06', giris: 100, cikis: 50, net: 50, kumulatif: 50, girisAdet: 1, cikisAdet: 1 },
      { tarih: '2026-11-07', giris: 0, cikis: 0, net: 0, kumulatif: 50, girisAdet: 0, cikisAdet: 0 }
    ]
  },
  karMarj: {
    ciro: 100000,
    maliyet: 70000,
    kar: 30000,
    marj: 30,
    trend: [],
    urunler: [],
    cariler: [],
    maliyetsizKalem: 0,
    hedef: { route: '/raporlar', query: {} }
  },
  faturaSiparis: {
    durumlar: [],
    vadesiGecenTutar: 15000,
    vadesiGecenAdet: 3,
    vadesiGecenFaturalar: [],
    tahsilatOrani: 70,
    siparisDurumlari: [],
    hedef: { route: '/tahsilat', query: {} }
  },
  icgoruler: [
    {
      seviye: 'WARN',
      baslik: 'Vadesi geçen faturalar var',
      mesaj: '3 faturanın vadesi geçmiş; tahsilat önerilir.',
      route: '/tahsilat',
      ikon: 'pi pi-exclamation-triangle'
    }
  ]
})

const bosKokpitVerisi = () => {
  const veri = kokpitVerisi()
  veri.ozet = veri.ozet.map((oge) => ({ ...oge, deger: 0 }))
  veri.kritikDurum = []
  return veri
}

const mountEdilenler = []

const mountDashboard = () => {
  const wrapper = mount(Dashboard, {
    global: {
      plugins: [i18n],
      stubs: { 'router-link': RouterLinkStub }
    }
  })
  mountEdilenler.push(wrapper)
  return wrapper
}

describe('Dashboard kokpiti', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    sessionStorage.clear()
    vi.clearAllMocks()
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    __sonOlay.value = null
    __bagli.value = true
    __aktif.value = true
    dashboardAPI.kokpit.mockResolvedValue({ data: kokpitVerisi() })
    dovizAPI.getKurlar.mockResolvedValue({
      data: [
        { dovizKodu: 'USD', dovizAdi: 'ABD Dolari', alisKuru: 51.3744, satisKuru: 51.467, tarih: '2026-12-22' },
        { dovizKodu: 'EUR', dovizAdi: 'Euro', alisKuru: 55.1, satisKuru: 55.2, tarih: '2026-12-22' },
        { dovizKodu: 'GBP', dovizAdi: 'Ingiliz Sterlini', alisKuru: 64.1, satisKuru: 64.3, tarih: '2026-12-22' },
        { dovizKodu: 'GAU', dovizAdi: 'Gram Altin', alisKuru: 4300, satisKuru: 4330, tarih: '2026-12-22' }
      ]
    })
    dashboardAPI.tercihGetir.mockResolvedValue({ data: { duzen: null } })
    dashboardAPI.tercihKaydet.mockResolvedValue({ data: { duzen: null } })
    dashboardAPI.akis.mockResolvedValue({
      data: [
        { tur: 'TAHSILAT', baslik: 'Tahsilat: Müşteri A', tutar: 1500, tarih: new Date().toISOString(), route: '/faturalar', ikon: 'pi pi-wallet', renk: '#10b981' }
      ]
    })
    dashboardAPI.gorevler.mockResolvedValue({
      data: [
        { tur: 'ONAY_IZIN', baslik: 'İzin onayı bekliyor', adet: 2, tutar: null, oncelik: 90, route: '/onaylar?tur=IZIN' },
        { tur: 'VADESI_GECEN', baslik: 'Vadesi geçen fatura', adet: 3, tutar: 15000, oncelik: 95, route: '/tahsilat' }
      ]
    })
    dashboardAPI.grafikler.mockResolvedValue({
      data: {
        kategoriSatislari: [
          { kategori: 'Gıda', tutar: 12000 },
          { kategori: 'Ambalaj', tutar: 4000 }
        ],
        aylikGelirGider: [
          { ay: '2026-11', gelir: 9000, gider: 3000 },
          { ay: '2026-12', gelir: 12000, gider: 4000 }
        ],
        enCokSatanlar: [
          { stokAd: 'MDF Lam 18mm', stokKodu: 'MDF-18', satisMiktari: 255 },
          { stokAd: 'Karton Kutu 30x20', stokKodu: 'KTN-30', satisMiktari: 222 }
        ],
        kasaBanka: { kasa: 80110.5, banka: 48777 },
        stokDegeri: {
          toplamDeger: 177535,
          kritikAdet: 2,
          kategoriler: [{ kategori: 'Gıda', deger: 95080, adet: 5 }]
        },
        hedef: { ciro: 0, gerceklesen: 0, kar: 0, hedefKar: 0 },
        butceGerceklesen: [],
        gunlukSatisTrendi: [
          { tarih: '2026-11-01', tutar: 1000, adet: 1 },
          { tarih: '2026-11-02', tutar: 3000, adet: 2 }
        ],
        kategoriKarliligi: [
          { kategori: 'Gıda', ciro: 4000, maliyet: 2500, kar: 1500, marj: 37.5, adet: 3 }
        ],
        odemeYontemiDagilimi: [
          { yontem: 'NAKIT', tutar: 3000, adet: 2 },
          { yontem: 'KART', tutar: 1000, adet: 1 }
        ]
      }
    })
    excelAPI.dashboard.mockResolvedValue({ data: new Blob(['x']) })
    ajandaAPI.yaklasan.mockResolvedValue({ data: [] })
  })

  afterEach(() => {
    mountEdilenler.splice(0).forEach((wrapper) => wrapper.unmount())
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('dashboardKokpitStoreIleYuklenir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    expect(dashboardAPI.kokpit).toHaveBeenCalledWith({ donem: 'BU_AY' })
    expect(wrapper.find('[data-test="finans-ozet-bandi"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kritik-durum-seridi"]').exists()).toBe(true)
    // Detay sekmeleri lazy mount: yalnız aktif sekme DOM'da; sekmelerin tamamı görünür.
    expect(wrapper.find('[data-test="kokpit-bolum-nakit"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-bolum-alacakVerecek"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kokpit-bolum-karMarj"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kokpit-bolum-faturaSiparis"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-test="kokpit-sekmeler"] [role="tab"]')).toHaveLength(4)
    expect(wrapper.find('[data-test="nakit-bolumu"]').exists()).toBe(true)
    // Ciro (fatura) ile Gelir (tahsilat) ayrimi KPI basliginda acik.
    expect(wrapper.find('[data-test="kpi-ciro"]').text()).toContain('Fatura')
    // Akış ve bekleyen işler ilk ekranda; nakit takvimi varsayılan kapalı.
    expect(wrapper.find('[data-test="kokpit-akis"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-bekleyen-isler"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-takvim-ac"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="nakit-takvimi"]').exists()).toBe(false)
  })

  it('akisYuklenirVeParaBirimiIleBicimlenir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    expect(dashboardAPI.akis).toHaveBeenCalledWith({ limit: 20 })
    const satir = wrapper.find('[data-test="akis-oge-0"]')
    expect(satir.exists()).toBe(true)
    expect(satir.text()).toContain('Tahsilat: Müşteri A')
    expect(satir.text()).toContain('1.500')
  })

  it('akisHatasiSayfayiBozmaz', async () => {
    dashboardAPI.akis.mockRejectedValueOnce(new Error('akis yok'))
    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-akis-hata"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="finans-ozet-bandi"]').exists()).toBe(true)
  })

  it('bekleyenIslerGorevlerUcundanGelir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    expect(dashboardAPI.gorevler).toHaveBeenCalled()
    const izin = wrapper.find('[data-test="bekleyen-oge-ONAY_IZIN"]')
    expect(izin.exists()).toBe(true)
    expect(izin.text()).toContain('2')
  })

  it('bekleyenIsler kritik seritle ayni satirlari tekrarlamaz', async () => {
    dashboardAPI.gorevler.mockResolvedValue({
      data: [
        { tur: 'VADESI_GECEN', baslik: 'Vadesi geçen fatura', adet: 3, tutar: 15000, oncelik: 95, route: '/tahsilat' },
        { tur: 'KRITIK_STOK', baslik: 'Kritik stok', adet: 4, tutar: null, oncelik: 70, route: '/stoklar?kritik=1' },
        { tur: 'ONAY_IZIN', baslik: 'İzin onayı bekliyor', adet: 2, tutar: null, oncelik: 90, route: '/onaylar?tur=IZIN' },
        { tur: 'BEKLEYEN_TESLIMAT', baslik: 'Bekleyen teslimat', adet: 1, tutar: null, oncelik: 60, route: '/teslimatlar' }
      ]
    })
    const wrapper = mountDashboard()
    await flushPromises()

    // Kritik şeritte gösterilen iki kalem kartta yok; aksiyon görevleri kalır.
    expect(wrapper.find('[data-test="bekleyen-oge-VADESI_GECEN"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="bekleyen-oge-KRITIK_STOK"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="bekleyen-oge-ONAY_IZIN"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="bekleyen-oge-BEKLEYEN_TESLIMAT"]').exists()).toBe(true)
  })

  it('bekleyenIsRouteSorgusuylaYonlendirir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="bekleyen-oge-ONAY_IZIN"]').trigger('click')

    expect(routerPush).toHaveBeenCalledWith({ path: '/onaylar', query: { tur: 'IZIN' } })
  })

  it('yogunluk dugmesi kaldirildi ve kok sayfa sinifi notr kalir', async () => {
    // Eski tercih localStorage'da duruyorsa bile gorunumu etkilememeli.
    localStorage.setItem('raspel_dashboard_yogunluk', 'ferah')
    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-yogunluk"]').exists()).toBe(false)
    const siniflar = wrapper.find('[data-test="dashboard-kokpit"]').classes()
    expect(siniflar).toContain('kokpit-sayfa')
    expect(siniflar.filter((s) => s.startsWith('kokpit-sayfa--'))).toEqual([])
    expect(localStorage.getItem('raspel_dashboard_yogunluk')).toBe('ferah')
  })

  it('nakitTakvimiTiklayincaAcilir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="kokpit-takvim-ac"]').trigger('click')
    await asyncBekle()

    expect(wrapper.find('[data-test="nakit-takvimi"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-takvim-ac"]').attributes('aria-expanded')).toBe('true')
  })

  it('donemDegisinceYeniIstekGider', async () => {
    const wrapper = mountDashboard()
    await flushPromises()
    dashboardAPI.kokpit.mockClear()
    dashboardAPI.grafikler.mockClear()

    await wrapper.find('[data-test="donem-GECEN_AY"]').trigger('click')
    await flushPromises()

    expect(dashboardAPI.kokpit).toHaveBeenCalledWith({ donem: 'GECEN_AY' })
    // Yüklü grafikler de yeni dönemle tazelenir.
    expect(dashboardAPI.grafikler).toHaveBeenCalledWith({ donem: 'GECEN_AY' })
    expect(localStorage.getItem('raspel_dashboard_donem')).toBe('GECEN_AY')
    // ToggleGroup tek-seçim davranışı: aria-pressed aktif dönemi bildirir.
    expect(wrapper.find('[data-test="donem-GECEN_AY"]').attributes('aria-pressed')).toBe('true')
    expect(wrapper.find('[data-test="donem-BU_AY"]').attributes('aria-pressed')).toBe('false')
  })

  it('donem degisirken KPI bandi guncelleniyor durumu gosterir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()
    let coz
    dashboardAPI.kokpit.mockReturnValueOnce(new Promise((resolve) => { coz = resolve }))

    await wrapper.find('[data-test="donem-GECEN_AY"]').trigger('click')
    await nextTick()

    expect(wrapper.find('[data-test="finans-ozet-bandi"]').attributes('aria-busy')).toBe('true')
    const durum = wrapper.find('[data-test="finans-guncelleniyor"]')
    expect(durum.exists()).toBe(true)
    expect(durum.text()).toContain(i18n.global.t('dashboard.kokpitGuncelleniyor'))

    coz({ data: kokpitVerisi() })
    await flushPromises()
    expect(wrapper.find('[data-test="finans-guncelleniyor"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="finans-ozet-bandi"]').attributes('aria-busy')).toBeUndefined()
  })

  it('bos donemde KPI bandinda aciklayici mikro-metin gosterilir', async () => {
    const veri = kokpitVerisi()
    veri.ozet = veri.ozet.map((oge) => (
      oge.anahtar === 'ciro' || oge.anahtar === 'marj' ? { ...oge, deger: 0 } : oge
    ))
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })
    const wrapper = mountDashboard()
    await flushPromises()

    const not = wrapper.find('[data-test="finans-bos-donem"]')
    expect(not.exists()).toBe(true)
    expect(not.text()).toContain(i18n.global.t('dashboard.kokpitDonemVeriYok'))
  })

  it('donem etiketi grafik kartlarina yansir; rolling kartlar sabit etiket tasir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="grafik-kategori-karti"]').text()).toContain('Bu Ay')
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').text())
      .toContain(i18n.global.t('dashboard.kokpitGrafikSon12Ay'))
    expect(wrapper.find('[data-test="grafik-trend-karti"]').text())
      .toContain(i18n.global.t('dashboard.kokpitGunlukSatisTrendi'))

    await wrapper.find('[data-test="donem-GECEN_AY"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-test="grafik-kategori-karti"]').text()).toContain('Geçen Ay')
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').text())
      .toContain(i18n.global.t('dashboard.kokpitGrafikSon12Ay'))
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').text()).not.toContain('Geçen Ay')
  })

  it('bolumDetayRouterPushCagirir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="nakit-detay"]').trigger('click')

    expect(routerPush).toHaveBeenCalledWith({ path: '/kasa', query: {} })
  })

  it('bolumHataTekBolumuBozmaz', async () => {
    const veri = kokpitVerisi()
    veri.nakit = null
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })

    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-bolum-nakit"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="nakit-bolumu"]').text()).toContain('0,00')

    await wrapper.find('[data-test="kokpit-tab-karMarj"]').trigger('click')

    expect(wrapper.find('[data-test="kokpit-bolum-karMarj"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kar-marj-bolumu"]').exists()).toBe(true)
  })

  it('yetkisizKarBolumuGizlenir', async () => {
    const veri = kokpitVerisi()
    veri.karMarj = null
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })

    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-bolum-karMarj"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kokpit-bolum-nakit"]').exists()).toBe(true)
  })

  it('veriHatasiKokpitHatasiniGosterir', async () => {
    dashboardAPI.kokpit.mockRejectedValueOnce(new Error('API down'))

    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-hata"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('API down')
  })

  it('excelIndirApiyiCagirir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="kokpit-excel"]').trigger('click')
    await flushPromises()

    expect(excelAPI.dashboard).toHaveBeenCalledWith({ donem: 'BU_AY' })
  })

  it('ozellestirmePaneliBolumGizlerVeKaydeder', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="kokpit-duzenle"]').trigger('click')
    await asyncBekle()
    expect(wrapper.find('[data-test="kokpit-ozellestirme"]').exists()).toBe(true)

    await wrapper.find('[data-test="ozellestirme-gorunurluk-karMarj"]').setValue(false)
    expect(wrapper.find('[data-test="kokpit-tab-karMarj"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kokpit-bolum-karMarj"]').exists()).toBe(false)

    await wrapper.find('[data-test="ozellestirme-kaydet"]').trigger('click')
    await flushPromises()

    expect(dashboardAPI.tercihKaydet).toHaveBeenCalled()
    expect(wrapper.find('[data-test="kokpit-ozellestirme"]').exists()).toBe(false)
  })

  it('filtre cubugundaki Duzenle dugmesi ozellestirme cekmecesini acar', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const dugme = wrapper.find('[data-test="kokpit-duzenle"]')
    expect(dugme.exists()).toBe(true)
    await dugme.trigger('click')
    await asyncBekle()

    expect(wrapper.find('[data-test="kokpit-ozellestirme"]').exists()).toBe(true)
  })

  it('ozellestirmenin tek giris noktasi gorunur Duzenle dugmesidir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    // Üç nokta menüsünde özelleştirme öğesi yok; menüde yalnız dışa aktarma kalır.
    expect(wrapper.find('[data-test="kokpit-ozellestir"]').exists()).toBe(false)
    expect(wrapper.findAll('.kokpit-menu-oge')).toHaveLength(2)
    expect(wrapper.find('[data-test="kokpit-excel"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-pdf"]').exists()).toBe(true)

    // Menü açıldığında da özelleştirme öğesi eklenmez.
    await wrapper.find('[data-test="kokpit-menu"]').trigger('click')
    expect(wrapper.find('[data-test="kokpit-ozellestir"]').exists()).toBe(false)

    // Görünür Düzenle düğmesi paneli açar; kapatıldığında tekrar açılabilir.
    await wrapper.find('[data-test="kokpit-duzenle"]').trigger('click')
    await asyncBekle()
    expect(wrapper.find('[data-test="kokpit-ozellestirme"]').exists()).toBe(true)
  })

  it('stompOlayiKokpitiYeniler', async () => {
    vi.useFakeTimers()
    mountDashboard()
    await flushPromises()
    dashboardAPI.kokpit.mockClear()

    __sonOlay.value = { tur: 'FATURA', mesaj: 'Yeni fatura', zaman: new Date().toISOString() }
    await nextTick()
    await vi.advanceTimersByTimeAsync(2000)

    expect(dashboardAPI.kokpit).toHaveBeenCalledTimes(1)
  })

  it('kisaArdisikOlaylarTekIstekAtar', async () => {
    vi.useFakeTimers()
    mountDashboard()
    await flushPromises()
    dashboardAPI.kokpit.mockClear()

    __sonOlay.value = { tur: 'FATURA' }
    await nextTick()
    __sonOlay.value = { tur: 'SIPARIS' }
    await nextTick()
    __sonOlay.value = { tur: 'TAHSILAT' }
    await nextTick()
    await vi.advanceTimersByTimeAsync(2000)

    expect(dashboardAPI.kokpit).toHaveBeenCalledTimes(1)
  })

  it('baglantiKopukkenKokpitHataVermez', async () => {
    const wrapper = mountDashboard()
    await flushPromises()
    __bagli.value = false
    await nextTick()

    const canli = wrapper.find('[data-test="canli-durum"]')
    // Gorunen etiket sabit ("Canli"); baglanti durumu aria-label ile bildirilir.
    expect(canli.text()).toContain('Canlı')
    expect(canli.attributes('aria-label')).toContain('Bağlantı yok')
    expect(wrapper.find('[data-test="nakit-bolumu"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-hata"]').exists()).toBe(false)
  })

  it('paraBirimiDegisinceTutarlarDonusturulur', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const paraSec = wrapper
      .findAllComponents(AppSelect)
      .find((c) => c.element.getAttribute('data-test') === 'para-birimi')
    paraSec.vm.$emit('change', 'USD')
    await nextTick()

    expect(localStorage.getItem('raspel_dashboard_para_birimi')).toBe('USD')
    expect(wrapper.find('[data-test="finans-ozet-bandi"]').text()).toContain('$')
  })

  it('hizliIslemBarindanTahsilatDialogAcar', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="hizli-tahsilat"]').trigger('click')
    await asyncBekle()
    expect(wrapper.find('[data-test="hizli-tahsilat-katman"]').exists()).toBe(true)
  })

  it('kritikOgeHedefRotayaYonlendirir (gorevSec ile ayni kural)', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="kritik-oge-vadesiGecen"]').trigger('click')
    expect(routerPush).toHaveBeenCalledWith({ path: '/tahsilat', query: {} })
    expect(wrapper.find('[data-test="hizli-tahsilat-katman"]').exists()).toBe(false)
  })

  it('hedef rotasi olmayan kritik oge tahsilat dialogunu acar', async () => {
    const veri = kokpitVerisi()
    delete veri.kritikDurum[0].hedef
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })
    const wrapper = mountDashboard()
    await flushPromises()
    routerPush.mockClear()

    await wrapper.find('[data-test="kritik-oge-vadesiGecen"]').trigger('click')
    await asyncBekle()
    expect(routerPush).not.toHaveBeenCalled()
    expect(wrapper.find('[data-test="hizli-tahsilat-katman"]').exists()).toBe(true)
  })

  it('hizliOnayDialogAcar', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="hizli-onaylar"]').trigger('click')
    await asyncBekle()
    expect(wrapper.find('[data-test="kokpit-onay-katman"]').exists()).toBe(true)
  })

  it('yonetici icgoruleri varsayilan gorunumde tekrar olarak render edilmez', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    // Kritik şerit + Bugün bölümü ile birleştiği için ayrı içgörü bölümü yok.
    expect(wrapper.find('[data-test="kokpit-icgoruler"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kritik-durum-seridi"]').text()).toContain('Vadesi Geçen')
  })

  it('bugun bolumu grafiklerden once, grafikler detay sekmelerinden once gelir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()
    const html = wrapper.html()
    const bugun = html.indexOf('data-test="kokpit-akis"')
    const grafikler = html.indexOf('data-test="kokpit-grafikler"')
    const sekmeler = html.indexOf('data-test="kokpit-sekmeler"')
    expect(bugun).toBeGreaterThan(-1)
    expect(grafikler).toBeGreaterThan(bugun)
    expect(sekmeler).toBeGreaterThan(grafikler)
    expect(wrapper.find('.kokpit-bugun h2').text()).toBe(i18n.global.t('dashboard.kokpitBugunBaslik'))
    expect(wrapper.find('.kokpit-analiz h2').text()).toBe(i18n.global.t('dashboard.kokpitAnalizBaslik'))
  })

  it('detay bolumleri sekme olarak sunulur ve varsayilan sekme nakit olur', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const sekmeler = wrapper.find('[data-test="kokpit-sekmeler"]')
    expect(sekmeler.exists()).toBe(true)
    expect(sekmeler.findAll('[role="tab"]')).toHaveLength(4)
    const nakitTab = wrapper.find('[data-test="kokpit-tab-nakit"]')
    expect(nakitTab.attributes('aria-selected')).toBe('true')
    expect(wrapper.find('[data-test="kokpit-bolum-nakit"]').exists()).toBe(true)
    // Lazy mount: pasif paneller DOM'da yok.
    expect(wrapper.find('[data-test="kokpit-bolum-alacakVerecek"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kokpit-bolum-karMarj"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kokpit-bolum-faturaSiparis"]').exists()).toBe(false)
    // Nakit takvimi Nakit sekmesinin içinde açılır.
    expect(wrapper.find('[data-test="kokpit-bolum-nakit"] [data-test="kokpit-takvim-ac"]').exists()).toBe(true)
  })

  it('sekme degisimi paneli ve aria-selected durumunu gunceller', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="kokpit-tab-alacakVerecek"]').trigger('click')

    expect(wrapper.find('[data-test="kokpit-tab-alacakVerecek"]').attributes('aria-selected')).toBe('true')
    expect(wrapper.find('[data-test="kokpit-tab-nakit"]').attributes('aria-selected')).toBe('false')
    expect(wrapper.find('[data-test="kokpit-bolum-alacakVerecek"]').exists()).toBe(true)
    // Pasif panel DOM'dan kalkar (KeepAlive yalnız bellekte tutar).
    expect(wrapper.find('[data-test="kokpit-bolum-nakit"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-test="kokpit-bolumler"] > *')).toHaveLength(1)
    const panel = wrapper.find('[data-test="kokpit-bolum-alacakVerecek"]')
    expect(panel.attributes('role')).toBe('tabpanel')
    expect(panel.attributes('aria-labelledby')).toBe('kokpit-sekme-alacakVerecek')

    // Geri dönüşte nakit paneli yeniden mount edilir.
    await wrapper.find('[data-test="kokpit-tab-nakit"]').trigger('click')
    expect(wrapper.find('[data-test="kokpit-bolum-nakit"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-bolum-alacakVerecek"]').exists()).toBe(false)
  })

  it('klavye ok tuslari sekmeler arasinda gezinir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    await wrapper.find('[data-test="kokpit-tab-nakit"]').trigger('keydown', { key: 'ArrowRight' })

    expect(wrapper.find('[data-test="kokpit-tab-alacakVerecek"]').attributes('aria-selected')).toBe('true')
    expect(wrapper.find('[data-test="kokpit-bolum-alacakVerecek"]').isVisible()).toBe(true)
  })

  it('USER rolunde kar sekmeleri hic olusturulmaz ve nakit acik kalir', async () => {
    const veri = kokpitVerisi()
    veri.karMarj = null
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })
    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-tab-karMarj"]').exists()).toBe(false)
    expect(wrapper.findAll('[role="tab"]')).toHaveLength(3)
    expect(wrapper.find('[data-test="kokpit-bolum-nakit"]').isVisible()).toBe(true)
  })

  it('grafikler lazy yuklenir; varsayilan 4 yuksek sinyal karti gorunur', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    expect(dashboardAPI.grafikler).toHaveBeenCalled()
    expect(wrapper.find('[data-test="kokpit-grafikler"]').exists()).toBe(true)
    const donut = wrapper.find('[data-test="satis-kategorileri-donut"]')
    expect(donut.exists()).toBe(true)
    expect(donut.text()).toContain('Gıda')
    expect(donut.text()).toContain('%75')
    expect(donut.findAll('.donut-segment')).toHaveLength(2)
    const gelirGider = wrapper.find('[data-test="gelir-gider-grafik"]')
    expect(gelirGider.exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').text()).toContain('Gelir')
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').text()).toContain('Gider')
    expect(wrapper.find('[data-test="grafik-trend-karti"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="gunluk-satis-trendi-grafik"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-kategori-karlilik-karti"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kategori-karliligi-liste"]').exists()).toBe(true)
    // İkincil kartlar varsayılan kapalı.
    for (const secici of [
      'grafik-odeme-karti',
      'grafik-en-cok-satan-karti',
      'grafik-kasa-banka-karti',
      'grafik-stok-karti',
      'grafik-hedef-karti',
      'grafik-butce-karti'
    ]) {
      expect(wrapper.find(`[data-test="${secici}"]`).exists(), secici).toBe(false)
    }
  })

  it('tum grafikler dugmesi ikincil kartlari acar ve aria-expanded gunceller', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const dugme = wrapper.find('[data-test="kokpit-tum-grafikler"]')
    expect(dugme.exists()).toBe(true)
    expect(dugme.attributes('aria-expanded')).toBe('false')
    expect(dugme.text()).toContain(i18n.global.t('dashboard.kokpitTumGrafikler', { n: 4 }))

    await dugme.trigger('click')

    expect(dugme.attributes('aria-expanded')).toBe('true')
    expect(dugme.text()).toContain(i18n.global.t('dashboard.kokpitDahaAzGrafik'))
    expect(wrapper.find('[data-test="grafik-odeme-karti"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="odeme-yontemi-donut"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="en-cok-satanlar-grafik"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kasa-banka-donut"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="stok-deger-grafik"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-hedef-karti"]').exists()).toBe(false)

    await dugme.trigger('click')
    expect(dugme.attributes('aria-expanded')).toBe('false')
    expect(wrapper.find('[data-test="grafik-odeme-karti"]').exists()).toBe(false)
  })

  it('yeni grafik alanlarinin tutarlari secili para birimine cevrilir; marj yuzde kalir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const paraSec2 = wrapper
      .findAllComponents(AppSelect)
      .find((c) => c.element.getAttribute('data-test') === 'para-birimi')
    paraSec2.vm.$emit('change', 'USD')
    await nextTick()
    await wrapper.find('[data-test="kokpit-tum-grafikler"]').trigger('click')

    for (const secici of [
      '[data-test="grafik-trend-karti"]',
      '[data-test="grafik-odeme-karti"]',
      '[data-test="grafik-kategori-karlilik-karti"]'
    ]) {
      const kart = wrapper.find(secici)
      expect(kart.text(), secici).toContain('$')
      expect(kart.text(), secici).not.toContain('₺')
    }
    // Marj yüzdedir; kur dönüşümünden etkilenmez.
    expect(wrapper.find('[data-test="grafik-kategori-karlilik-karti"]').text()).toContain('%37,5')
  })

  it('kategori karliligi yetkisiz rolde veri yerine yetki notu gosterir', async () => {
    // Varsayılan test kullanıcısı ADMIN; bileşenin yetkisiz dalı KokpitGrafikler
    // testinde karGorebilir=false ile doğrulanır, burada prop'un bağlandığı kontrol edilir.
    const wrapper = mountDashboard()
    await flushPromises()
    expect(wrapper.find('[data-test="kategori-karliligi-liste"]').exists()).toBe(true)
    // Auth mock'u sabit ADMIN döndürdüğü için kart yetkili kullanıcıda görünür kalır.
    expect(wrapper.find('[data-test="grafik-kategori-karlilik-bos"]').exists()).toBe(false)
  })

  it('akis rotasindaki sorgu parametresini ayristirir', async () => {
    dashboardAPI.akis.mockResolvedValue({
      data: [
        { tur: 'FATURA', baslik: 'Fatura kesildi', tutar: 200, tarih: new Date().toISOString(), route: '/faturalar?yeni=1', ikon: 'pi pi-file' }
      ]
    })
    const wrapper = mountDashboard()
    await flushPromises()
    routerPush.mockClear()

    await wrapper.find('[data-test="akis-oge-0"]').trigger('click')

    expect(routerPush).toHaveBeenCalledWith({ path: '/faturalar', query: { yeni: '1' } })
  })

  it('gozlemciler veri isteklerini beklemeden kurulur; grafikler istegi beklemez', async () => {
    let coz
    dashboardAPI.kokpit.mockReturnValue(new Promise((resolve) => { coz = resolve }))
    const wrapper = mountDashboard()
    await nextTick()
    await Promise.resolve()

    // Kokpit istegi hala beklerken bolge gozlemcisi kurulmus ve gorunurdeki
    // grafik bolgesi icin veri istegi tetiklenmis olmali.
    expect(dashboardAPI.grafikler).toHaveBeenCalled()

    coz({ data: kokpitVerisi() })
    await flushPromises()
    expect(wrapper.find('[data-test="finans-ozet-bandi"]').exists()).toBe(true)
  })

  it('grafik bolgesi gorunur olmadan KokpitGrafikler yuklenmez; yerinde iskelet durur', async () => {
    /** Bolgeyi viewport disinda gosteren gozlemci: callback testte tetiklenir. */
    const gozlemciler = []
    class SahteIntersectionObserver {
      constructor(callback, secenekler) {
        this.callback = callback
        this.secenekler = secenekler
        this.gozlenenler = []
        this.birakildi = false
        gozlemciler.push(this)
      }
      observe(eleman) { this.gozlenenler.push(eleman) }
      unobserve() {}
      disconnect() { this.birakildi = true }
    }
    const oncekiGozlemci = globalThis.IntersectionObserver
    globalThis.IntersectionObserver = SahteIntersectionObserver
    vi.spyOn(HTMLElement.prototype, 'getBoundingClientRect').mockReturnValue({
      height: 400,
      top: 5000,
      bottom: 5400,
      left: 0,
      right: 0,
      width: 0,
      x: 0,
      y: 5000,
      toJSON: () => ({})
    })

    try {
      const wrapper = mountDashboard()
      await flushPromises()

      // Bolge gorunur degil: ne istek ne async bilesen; yerinde hafif iskelet.
      expect(gozlemciler).toHaveLength(1)
      expect(dashboardAPI.grafikler).not.toHaveBeenCalled()
      expect(wrapper.find('[data-test="kokpit-grafikler"]').exists()).toBe(false)
      expect(wrapper.findComponent({ name: 'KokpitGrafikler' }).exists()).toBe(false)
      const iskelet = wrapper.find('[data-test="kokpit-grafikler-iskelet"]')
      expect(iskelet.exists()).toBe(true)
      expect(iskelet.attributes('role')).toBe('status')
      expect(iskelet.findAll('.kokpit-grafik-iskelet-kart')).toHaveLength(4)
      expect(iskelet.text()).toContain(i18n.global.t('dashboard.kokpitYukleniyor'))

      // Bolge gorunur olunca istek atilir, iskelet grafige doner.
      gozlemciler[0].callback([{ isIntersecting: true }])
      await nextTick()
      await asyncBekle()

      expect(dashboardAPI.grafikler).toHaveBeenCalledWith({ donem: 'BU_AY' })
      expect(gozlemciler[0].birakildi).toBe(true)
      expect(wrapper.find('[data-test="kokpit-grafikler-iskelet"]').exists()).toBe(false)
      expect(wrapper.find('[data-test="kokpit-grafikler"]').exists()).toBe(true)
      expect(wrapper.findComponent({ name: 'KokpitGrafikler' }).exists()).toBe(true)
      expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(true)
    } finally {
      globalThis.IntersectionObserver = oncekiGozlemci
    }
  })

  it('IntersectionObserver yoksa grafik bileseni hemen yuklenir, iskelet gorunmez', async () => {
    const oncekiGozlemci = globalThis.IntersectionObserver
    globalThis.IntersectionObserver = undefined
    try {
      const wrapper = mountDashboard()
      await asyncBekle()

      expect(dashboardAPI.grafikler).toHaveBeenCalledWith({ donem: 'BU_AY' })
      expect(wrapper.find('[data-test="kokpit-grafikler-iskelet"]').exists()).toBe(false)
      expect(wrapper.find('[data-test="kokpit-grafikler"]').exists()).toBe(true)
    } finally {
      globalThis.IntersectionObserver = oncekiGozlemci
    }
  })

  it('grafik istegi basladiginda bolge gorunmese de grafik bileseni render edilir', async () => {
    // Donem degisimi gibi bir tetikleyici grafik istegini baslattiysa iskelet
    // kalici olmaz: bileşen gorunur kabul edilir.
    const wrapper = mountDashboard()
    await flushPromises()
    expect(wrapper.find('[data-test="kokpit-grafikler"]').exists()).toBe(true)
    // Yeniden dene dugmesi de ayni yolu kullanir (grafikleriYukle).
    dashboardAPI.grafikler.mockRejectedValueOnce(new Error('grafik yok'))
    await wrapper.find('[data-test="donem-GECEN_AY"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-test="grafik-kategori-hata"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-grafikler-iskelet"]').exists()).toBe(false)
  })

  it('canli dugmesi uc durumludur: acik+bekliyor ve kapali', async () => {
    const wrapper = mountDashboard()
    await flushPromises()
    const dugme = wrapper.find('[data-test="canli-durum"]')

    expect(dugme.attributes('aria-pressed')).toBe('true')
    expect(dugme.classes()).not.toContain('kokpit-canli--bekliyor')

    __bagli.value = false
    await nextTick()
    expect(dugme.attributes('aria-pressed')).toBe('true')
    expect(dugme.classes()).toContain('kokpit-canli--bekliyor')
    expect(dugme.attributes('aria-label')).toContain('Bağlantı yok')

    __aktif.value = false
    await nextTick()
    expect(dugme.attributes('aria-pressed')).toBe('false')
    expect(dugme.classes()).toContain('kokpit-canli--kapali')
    expect(dugme.classes()).not.toContain('kokpit-canli--bekliyor')
    expect(dugme.attributes('aria-label')).toContain('Canlı kapalı')
  })

  it('grafik hatasi zarif hata gosterir ve yeniden dener', async () => {
    dashboardAPI.grafikler.mockRejectedValueOnce(new Error('grafik yok'))
    const wrapper = mountDashboard()
    await flushPromises()

    const hata = wrapper.find('[data-test="grafik-kategori-hata"]')
    expect(hata.exists()).toBe(true)
    expect(hata.attributes('role')).toBe('alert')
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)

    await hata.find('.grafik-yenile').trigger('click')
    await flushPromises()

    expect(dashboardAPI.grafikler).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(true)
  })

  it('doviz kurlari karti gorunur ve cevirici dugmesi diyalogu acar', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-doviz-kurlari"]').exists()).toBe(true)
    const usd = wrapper.find('[data-test="kokpit-doviz-USD"]')
    expect(usd.exists()).toBe(true)
    // Varsayilan 47,35 degil API'den gelen guncel kur gorunur.
    expect(usd.text()).toContain('51,37')
    expect(usd.text()).not.toContain('47,35')
    expect(dovizAPI.getKurlar).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[data-test="kokpit-doviz-bayat"]').exists()).toBe(false)
    // DovizCevirici yalniz acildiginda tembel yuklenir; diger kosullu bilesenler
    // (diyaloglar vb.) ayri async sarmalayicilardir.
    const asyncOnce = wrapper.findAllComponents({ name: 'AsyncComponentWrapper' }).length

    await wrapper.find('[data-test="kokpit-doviz-cevirici"]').trigger('click')
    await asyncBekle()
    // Tembel yuklenen DovizCevirici diyalogu acilir (v-model:visible=true).
    const asyncSonra = wrapper.findAllComponents({ name: 'AsyncComponentWrapper' }).length
    expect(asyncSonra).toBeGreaterThan(asyncOnce)
  })

  it('veri dolu ve localStorage bosken onboarding yanlis gorunmez', async () => {
    // Canli bulgu: 24 fatura varken yeni tarayicida "sistem bos" karti aciliyordu.
    const wrapper = mountDashboard()
    await flushPromises()
    expect(wrapper.find('[data-test="onboarding"]').exists()).toBe(false)
  })

  it('sistem bossa onboarding gorunur, atla kalici olarak gizler', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: bosKokpitVerisi() })
    const ilk = mountDashboard()
    await asyncBekle()
    expect(ilk.find('[data-test="onboarding"]').exists()).toBe(true)

    await ilk.find('[data-test="onboarding-atla"]').trigger('click')
    expect(ilk.find('[data-test="onboarding"]').exists()).toBe(false)
    expect(localStorage.getItem('raspel_onboarding_tamam')).toBe('1')
    ilk.unmount()
    mountEdilenler.splice(mountEdilenler.indexOf(ilk), 1)

    const ikinci = mountDashboard()
    await flushPromises()
    expect(ikinci.find('[data-test="onboarding"]').exists()).toBe(false)
  })

  it('onboarding tamam anahtari varsa bos sistemde de gizlenir', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: bosKokpitVerisi() })
    localStorage.setItem('raspel_onboarding_tamam', '1')
    const wrapper = mountDashboard()
    await flushPromises()
    expect(wrapper.find('[data-test="onboarding"]').exists()).toBe(false)
  })

  it('kokpit yuklenmeden once onboarding gorunmez', async () => {
    let coz
    dashboardAPI.kokpit.mockReturnValue(new Promise((resolve) => { coz = resolve }))
    const wrapper = mountDashboard()
    await nextTick()
    expect(wrapper.find('[data-test="onboarding"]').exists()).toBe(false)

    coz({ data: bosKokpitVerisi() })
    await asyncBekle()
    expect(wrapper.find('[data-test="onboarding"]').exists()).toBe(true)
  })

  it('onboarding adim butonu ilgili rotaya yonlendirir', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: bosKokpitVerisi() })
    const wrapper = mountDashboard()
    await asyncBekle()
    routerPush.mockClear()
    await wrapper.find('[data-test="onboarding-adim-buton"]').trigger('click')
    expect(routerPush).toHaveBeenCalledWith('/sirketler')
  })

  it('onboarding localStorage okunamazsa da hata vermez', async () => {
    const hata = vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('depolama kapali')
    })
    const wrapper = mountDashboard()
    await flushPromises()
    expect(wrapper.find('[data-test="dashboard-kokpit"]').exists()).toBe(true)
    hata.mockRestore()
  })

  it('veri varken yenileme hatasi toast ve bayat isareti gosterir; sonraki basarida temizlenir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()
    expect(wrapper.find('[data-test="son-guncelleme"]').classes()).not.toContain('kokpit-guncelleme--bayat')

    dashboardAPI.kokpit.mockRejectedValueOnce(new Error('API down'))
    await wrapper.find('[data-test="kokpit-yenile"]').trigger('click')
    await flushPromises()

    // Eski veri ekranda kalir ama hata sessiz kalmaz: toast + "Son güncelleme" bayat.
    expect(wrapper.find('[data-test="finans-ozet-bandi"]').text()).toContain('300.000')
    expect(toast.hata).toHaveBeenCalledWith(i18n.global.t('dashboard.kokpitYenileHatasi'))
    const guncelleme = wrapper.find('[data-test="son-guncelleme"]')
    expect(guncelleme.classes()).toContain('kokpit-guncelleme--bayat')
    expect(guncelleme.text()).toContain('Güncellenemedi')

    // Sonraki basarili yenilemede bayat isareti kalkar.
    await wrapper.find('[data-test="kokpit-yenile"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-test="son-guncelleme"]').classes()).not.toContain('kokpit-guncelleme--bayat')
  })

  it('karsilama seridi sayfanin en ustunde selam, tarih ve gunun ozetini gosterir', async () => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date(2027, 0, 1, 9, 0))
    const wrapper = mountDashboard()
    await flushPromises()

    const serit = wrapper.find('[data-test="dashboard-karsilama"]')
    expect(serit.exists()).toBe(true)
    // Onboarding ve filtre cubugunun onunde gelir.
    const html = wrapper.html()
    expect(html.indexOf('data-test="dashboard-karsilama"'))
      .toBeLessThan(html.indexOf('data-test="kokpit-global-filtre"'))

    const selam = wrapper.find('[data-test="dashboard-selam"]')
    expect(selam.text()).toContain(i18n.global.t('dashboard.gunaydin'))
    expect(selam.text()).toContain('Test Kullanıcı')

    const tarih = wrapper.find('[data-test="dashboard-tarih"]')
    expect(tarih.text()).toContain(i18n.global.t('dashboard.karsilamaSayfa'))
    expect(tarih.text()).toContain('Ocak')
    expect(tarih.text()).toContain('2027')

    const ozet = wrapper.find('[data-test="dashboard-gun-ozeti"]')
    expect(ozet.text()).toContain(i18n.global.t('dashboard.karsilamaKalemVadesiGecen', { sayi: 3 }))
  })

  it('gunun ozeti adedi sifirdan buyuk kritik kalemleri sayar, digerlerini disarir', async () => {
    const veri = kokpitVerisi()
    veri.kritikDurum = [
      { anahtar: 'vadesiGecen', etiket: 'Vadesi Geçen', seviye: 'KRITIK', tutar: 15000, adet: 3 },
      { anahtar: 'bekleyenOnay', etiket: 'Bekleyen Onay', seviye: 'WARN', tutar: null, adet: 2 },
      { anahtar: 'kritikStok', etiket: 'Kritik Stok', seviye: 'BILGI', tutar: null, adet: 0 },
      { anahtar: 'likiditeTrendi', etiket: 'Likidite Trendi', seviye: 'WARN', tutar: -4.2, adet: null }
    ]
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })
    const wrapper = mountDashboard()
    await flushPromises()

    const metin = wrapper.find('[data-test="dashboard-gun-ozeti"]').text()
    expect(metin).toContain(i18n.global.t('dashboard.karsilamaKalemVadesiGecen', { sayi: 3 }))
    expect(metin).toContain(i18n.global.t('dashboard.karsilamaKalemBekleyenOnay', { sayi: 2 }))
    expect(metin).toContain(i18n.global.t('dashboard.karsilamaOzetVe'))
    expect(metin).not.toContain(i18n.global.t('dashboard.karsilamaKalemKritikStok', { sayi: 0 }))
    expect(metin).not.toContain('Likidite')
  })

  it('kritik kalem yoksa gunun ozeti sakin mesaj verir', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: bosKokpitVerisi() })
    const wrapper = mountDashboard()
    await flushPromises()

    const metin = wrapper.find('[data-test="dashboard-gun-ozeti"]').text()
    expect(metin).toContain(i18n.global.t('dashboard.karsilamaOzetTemiz'))
  })

  it('finans nabiz eki kritik durum seridinin altinda dagilim, tahsilat ve net bakiyeyi gosterir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const nabiz = wrapper.find('.kokpit-nabiz')
    const ek = nabiz.find('[data-test="finans-nabiz-ek"]')
    expect(ek.exists()).toBe(true)
    // Kritik durum seridinden sonra, ayni kart icinde.
    const html = nabiz.html()
    const ozet = html.indexOf('data-test="finans-ozet-bandi"')
    const kritik = html.indexOf('data-test="kritik-durum-seridi"')
    const ekin = html.indexOf('data-test="finans-nabiz-ek"')
    expect(ozet).toBeGreaterThan(-1)
    expect(kritik).toBeGreaterThan(ozet)
    expect(ekin).toBeGreaterThan(kritik)

    const metin = ek.text()
    expect(metin).toContain(formatPara(20000, 'TRY'))
    expect(metin).toContain(formatPara(100000, 'TRY'))
    expect(ek.find('[data-test="finans-ek-tahsilat-deger"]').text()).toBe('70%')
    expect(ek.find('[data-test="finans-ek-net-deger"]').text()).toBe(formatPara(40000, 'TRY'))
    expect(ek.find('[data-test="finans-ek-net-deger"]').classes()).toContain('finans-ek-deger--pozitif')
  })

  it('finans nabiz eki veri yokken gorunmez ve karti bosaltmaz', async () => {
    const veri = kokpitVerisi()
    veri.nakit = null
    veri.alacakVerecek = null
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })
    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-test="finans-nabiz-ek"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="finans-ozet-bandi"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kritik-durum-seridi"]').exists()).toBe(true)
  })

  it('finans nabiz eki secili para birimini kullanir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const paraSec = wrapper
      .findAllComponents(AppSelect)
      .find((c) => c.element.getAttribute('data-test') === 'para-birimi')
    paraSec.vm.$emit('change', 'USD')
    await nextTick()

    const ek = wrapper.find('[data-test="finans-nabiz-ek"]')
    expect(ek.exists()).toBe(true)
    expect(ek.text()).toContain('$')
  })

  it('yaklasanlar karti hero sag rayinda hizli islemlerin altindadir', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const sagRay = wrapper.find('.kokpit-hero-sag')
    expect(sagRay.exists()).toBe(true)
    const hizli = sagRay.find('[data-test="kokpit-hizli-islemler"]')
    const yaklasan = sagRay.find('[data-test="kokpit-yaklasanlar"]')
    expect(hizli.exists()).toBe(true)
    expect(yaklasan.exists()).toBe(true)
    const html = sagRay.html()
    expect(html.indexOf('data-test="kokpit-hizli-islemler"'))
      .toBeLessThan(html.indexOf('data-test="kokpit-yaklasanlar"'))
  })
})
