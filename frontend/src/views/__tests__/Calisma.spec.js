import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'
import { crmZekaStubs } from '../../__tests__/crmZekaStubs.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    calismaAPI: {
      ben: f(),
      kullanicilar: f(),
      departmanlar: f(),
      departmanOlustur: f(),
      departmanGuncelle: f(),
      departmanSil: f(),
      gorevler: f(),
      gorev: f(),
      gorevOlustur: f(),
      topluGorevOlustur: f(),
      gorevGuncelle: f(),
      gorevSil: f(),
      durumDegistir: f(),
      onayaGonder: f(),
      onayla: f(),
      reddet: f(),
      yenidenAc: f(),
      atamaGuncelle: f(),
      altGorevOlustur: f(),
      onaylar: f(),
      kontrolMaddeleri: f(),
      kontrolMaddesiEkle: f(),
      kontrolMaddesiGuncelle: f(),
      kontrolMaddesiSil: f(),
      bagimlilikEkle: f(),
      bagimlilikSil: f(),
      yorumlar: f(),
      yorumEkle: f(),
      yorumGuncelle: f(),
      yorumSil: f(),
      ekler: f(),
      ekYukle: f(),
      ekIndir: f(),
      ekSil: f(),
      gecmis: f(),
      ozet: f(),
      kanban: f(),
      takvim: f(),
      gantt: f(),
      isYuku: f(),
      performans: f(),
      sohbettenGorev: f(),
      gorevSohbetOdasi: f()
    }
  }
})

vi.mock('../../api/index.js', () => api)

import Calisma from '../Calisma.vue'

const GOREV1 = {
  id: 1,
  baslik: 'Siparis hazirla',
  aciklama: 'Musteri siparisi paketlenecek',
  durum: 'YAPILACAK',
  oncelik: 'YUKSEK',
  ilerlemeYuzde: 20,
  departmanId: 1,
  departmanAd: 'Satis',
  sorumluKullaniciId: 2,
  sorumluAd: 'Ali Veli',
  baslangicTarihi: '2026-12-20',
  sonTeslimTarihi: '2026-12-25',
  gecikti: false,
  gecikmeGun: 0,
  altGorevSayisi: 2,
  kontrolToplam: 3,
  kontrolTamam: 1,
  atananlar: [{ kullaniciId: 3, ad: 'Ayse', rol: 'UYE' }]
}

const GOREV2 = {
  ...GOREV1,
  id: 2,
  baslik: 'Stok sayimi',
  durum: 'DEVAM_EDIYOR',
  oncelik: 'ACIL',
  ilerlemeYuzde: 60,
  sonTeslimTarihi: '2026-12-18',
  gecikti: true,
  gecikmeGun: 2
}

const OZET = {
  toplam: 20,
  acik: 12,
  geciken: 3,
  bugunBitecek: 2,
  benim: 4,
  onayBekleyen: 1,
  tamamlananBuAy: 7,
  durumDagilimi: {
    YAPILACAK: 5,
    DEVAM_EDIYOR: 4,
    BEKLEMEDE: 1,
    ONAY_BEKLIYOR: 1,
    TAMAMLANDI: 7,
    IPTAL: 2
  },
  oncelikDagilimi: { DUSUK: 4, ORTA: 6, YUKSEK: 2, ACIL: 0 }
}

const DEPARTMAN = {
  id: 1,
  ad: 'Satis',
  kod: 'SATIS',
  aciklama: 'Satis ekibi',
  renk: '#0f766e',
  aktif: true,
  yoneticiKullaniciId: 1,
  yoneticiAd: 'Admin Kullanici',
  kullaniciSayisi: 5,
  acikGorevSayisi: 4
}

const DetayStub = {
  name: 'CalismaDetayDrawer',
  props: ['visible', 'gorevId', 'ben', 'kullanicilar', 'yenileAnahtar'],
  emits: ['update:visible', 'degisti', 'gorev-sec', 'duzenle', 'silindi'],
  template:
    '<div v-if="visible" class="detay-stub" :data-gorev-id="gorevId"><slot name="default" /></div>'
}

const GorevDialogStub = {
  name: 'CalismaGorevDialog',
  props: ['visible', 'gorev', 'kullanicilar', 'departmanlar', 'kaydediliyor'],
  emits: ['update:visible', 'kaydet'],
  template: '<div v-if="visible" class="gorev-dialog-stub" />'
}

const TakvimStub = {
  name: 'CalismaTakvim',
  props: ['ay', 'gorevler', 'seciliGun'],
  emits: ['ay-degistir', 'gun-sec', 'gorev-sec', 'gorev-olustur'],
  template: '<div class="takvim-stub" />'
}

const GanttStub = {
  name: 'CalismaGantt',
  props: ['gorevler', 'baslangic', 'bitis'],
  emits: ['gorev-sec'],
  template: '<div class="gantt-stub" />'
}

const stubs = () => ({
  ...crmZekaStubs(),
  CalismaDetayDrawer: DetayStub,
  CalismaGorevDialog: GorevDialogStub,
  CalismaTakvim: TakvimStub,
  CalismaGantt: GanttStub,
  Drawer: {
    props: ['visible', 'header'],
    emits: ['update:visible'],
    template: '<div v-if="visible"><slot /><slot name="footer" /></div>'
  }
})

const mountCalisma = async () => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const wrapper = mount(Calisma, {
    global: {
      plugins: [pinia, PrimeVue, ToastService, ConfirmationService, i18n],
      stubs: stubs()
    }
  })
  await flushPromises()
  return wrapper
}

const varsayilanMocklar = () => {
  api.calismaAPI.ben.mockResolvedValue({
    data: { id: 1, username: 'admin', displayName: 'Admin Kullanici', role: 'ADMIN', admin: true }
  })
  api.calismaAPI.kullanicilar.mockResolvedValue({
    data: [
      { id: 1, username: 'admin', displayName: 'Admin Kullanici' },
      { id: 2, username: 'ali', displayName: 'Ali Veli' },
      { id: 3, username: 'ayse', displayName: 'Ayse' }
    ]
  })
  api.calismaAPI.departmanlar.mockResolvedValue({ data: [DEPARTMAN] })
  api.calismaAPI.ozet.mockResolvedValue({ data: OZET })
  api.calismaAPI.gorevler.mockImplementation((params = {}) => {
    if (params.benim) return Promise.resolve({ data: [GOREV1] })
    if (params.geciken) return Promise.resolve({ data: [GOREV2] })
    if (params.q === 'siparis') return Promise.resolve({ data: [GOREV1] })
    return Promise.resolve({ data: [GOREV1, GOREV2] })
  })
  api.calismaAPI.kanban.mockResolvedValue({
    data: {
      kolonlar: {
        YAPILACAK: [GOREV1],
        DEVAM_EDIYOR: [GOREV2],
        BEKLEMEDE: [],
        ONAY_BEKLIYOR: [],
        TAMAMLANDI: []
      },
      toplam: 2
    }
  })
  api.calismaAPI.takvim.mockResolvedValue({ data: [GOREV1] })
  api.calismaAPI.gantt.mockResolvedValue({ data: [GOREV1, GOREV2] })
  api.calismaAPI.isYuku.mockResolvedValue({
    data: {
      satirlar: [
        {
          kullaniciId: 2,
          ad: 'Ali Veli',
          acikGorev: 3,
          agirlikliYuk: 10,
          geciken: 1,
          buHaftaBitecek: 2,
          devamEden: 1,
          onayBekleyen: 0,
          son30Tamamlanan: 4
        }
      ],
      toplamAcik: 3,
      toplamAgirlik: 10
    }
  })
  api.calismaAPI.performans.mockResolvedValue({
    data: {
      baslangic: '2026-12-01',
      bitis: '2026-12-24',
      toplamTamamlanan: 9,
      toplamZamaninda: 8,
      zamanindaYuzde: 88.5,
      toplamGecikenAcik: 2,
      toplamAcik: 5,
      satirlar: [
        {
          kullaniciId: 2,
          ad: 'Ali Veli',
          tamamlanan: 9,
          zamanindaTamamlanan: 8,
          zamanindaYuzde: 88.5,
          gecikenAcik: 1,
          devamEden: 2,
          toplamAcik: 3,
          ortalamaTamamlamaGun: 1.5
        }
      ]
    }
  })
  api.calismaAPI.onaylar.mockResolvedValue({
    data: [{ ...GOREV1, id: 9, durum: 'ONAY_BEKLIYOR', baslik: 'Onay bekleyen gorev' }]
  })
  api.calismaAPI.durumDegistir.mockResolvedValue({ data: {} })
  api.calismaAPI.onayla.mockResolvedValue({ data: {} })
  api.calismaAPI.reddet.mockResolvedValue({ data: {} })
  api.calismaAPI.gorevOlustur.mockResolvedValue({ data: { ...GOREV1, id: 21 } })
  api.calismaAPI.topluGorevOlustur.mockResolvedValue({ data: { ...GOREV1, id: 22 } })
  api.calismaAPI.gorevGuncelle.mockResolvedValue({ data: { ...GOREV1, id: 1 } })
  api.calismaAPI.departmanOlustur.mockResolvedValue({ data: { ...DEPARTMAN, id: 3 } })
  api.calismaAPI.departmanGuncelle.mockResolvedValue({ data: { ...DEPARTMAN } })
}

describe('Calisma.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    varsayilanMocklar()
  })

  it('acilista ozet KPI, dagilim ve hizli listeleri yukler', async () => {
    const wrapper = await mountCalisma()
    expect(wrapper.text()).toContain('Çalışma Yönetimi')
    expect(api.calismaAPI.ozet).toHaveBeenCalled()
    expect(api.calismaAPI.ben).toHaveBeenCalled()
    const kpi = wrapper.find('[data-test="cl-kpi-grid"]')
    expect(kpi.exists()).toBe(true)
    expect(kpi.text()).toContain('Açık Görev')
    expect(kpi.text()).toContain('12')
    expect(wrapper.find('[data-test="cl-panel-ozet"]').text()).toContain('Siparis hazirla')
    expect(wrapper.find('[data-test="cl-panel-ozet"]').text()).toContain('Stok sayimi')
    expect(wrapper.findAll('[role="tab"]')).toHaveLength(9)
  })

  it('liste sekmesinde filtre uygular, satirlari gosterir ve hizli durum degistirir', async () => {
    const wrapper = await mountCalisma()
    await wrapper.find('[data-test="cl-tab-liste"]').trigger('click')
    await flushPromises()
    expect(api.calismaAPI.gorevler).toHaveBeenCalledWith({})
    expect(wrapper.findAll('[data-test="cl-liste-tablo"] tbody tr')).toHaveLength(2)

    const state = wrapper.vm.$.setupState
    state.listeFiltre.q = 'siparis'
    state.listeFiltre.benim = true
    await state.listeyiYukle()
    await flushPromises()
    expect(api.calismaAPI.gorevler).toHaveBeenLastCalledWith({ q: 'siparis', benim: true })

    await state.hizliDurumDegistir(GOREV1, 'DEVAM_EDIYOR')
    expect(api.calismaAPI.durumDegistir).toHaveBeenCalledWith(1, 'DEVAM_EDIYOR')

    await wrapper.find('.cl-baslik-link').trigger('click')
    await flushPromises()
    const detay = wrapper.find('.detay-stub')
    expect(detay.exists()).toBe(true)
    expect(detay.attributes('data-gorev-id')).toBe('1')
  })

  it('kanban sekmesi kolonlari yukler ve durum degisikligini API ye gonderir', async () => {
    const wrapper = await mountCalisma()
    await wrapper.find('[data-test="cl-tab-kanban"]').trigger('click')
    await flushPromises()
    expect(api.calismaAPI.kanban).toHaveBeenCalled()
    expect(wrapper.find('[data-test="ck-kolon-YAPILACAK"]').text()).toContain('Siparis hazirla')
    expect(wrapper.find('[data-test="ck-kolon-DEVAM_EDIYOR"]').text()).toContain('Stok sayimi')

    const state = wrapper.vm.$.setupState
    await state.kanbanDurumDegistir(1, 'DEVAM_EDIYOR')
    expect(api.calismaAPI.durumDegistir).toHaveBeenCalledWith(1, 'DEVAM_EDIYOR')
    expect(api.calismaAPI.kanban.mock.calls.length).toBeGreaterThanOrEqual(2)
  })

  it('gorev olusturma normal ve toplu modda dogru uclara gider', async () => {
    const wrapper = await mountCalisma()
    const state = wrapper.vm.$.setupState
    const temel = {
      baslik: 'Yeni gorev',
      aciklama: 'Detay',
      departmanId: 1,
      sorumluKullaniciId: 2,
      atananKullaniciIdleri: [3],
      oncelik: 'YUKSEK',
      baslangicTarihi: '2026-12-24',
      sonTeslimTarihi: '2026-12-28',
      onayGerekli: true,
      gorunurluk: 'DEPARTMAN',
      tekrarTip: 'YOK',
      tekrarAralik: null,
      tekrarHaftaGunleri: null,
      tekrarBitisTarihi: null,
      kontrolMaddeleri: [{ baslik: 'Kontrol 1' }],
      toplu: false,
      altGorevler: []
    }
    await state.gorevKaydet(temel)
    expect(api.calismaAPI.gorevOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        baslik: 'Yeni gorev',
        sorumluKullaniciId: 2,
        atananKullaniciIdleri: [3],
        kontrolMaddeleri: [{ baslik: 'Kontrol 1' }]
      })
    )
    expect(api.calismaAPI.topluGorevOlustur).not.toHaveBeenCalled()

    await state.gorevKaydet({
      ...temel,
      baslik: '12 siparis hazirla',
      toplu: true,
      altGorevler: [
        { baslik: 'Siparis 1', sorumluKullaniciId: 2, sonTeslimTarihi: null },
        { baslik: 'Siparis 2', sorumluKullaniciId: null, sonTeslimTarihi: '2026-12-29' }
      ]
    })
    expect(api.calismaAPI.topluGorevOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        baslik: '12 siparis hazirla',
        altGorevler: [
          { baslik: 'Siparis 1', sorumluKullaniciId: 2, sonTeslimTarihi: null },
          { baslik: 'Siparis 2', sorumluKullaniciId: null, sonTeslimTarihi: '2026-12-29' }
        ]
      })
    )
  })

  it('onaylar sekmesinde reddetme gerekce ister, onaylama API yi cagirir', async () => {
    const wrapper = await mountCalisma()
    await wrapper.find('[data-test="cl-tab-onaylar"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-test="cl-onaylar-tablo"]').text()).toContain('Onay bekleyen gorev')

    const state = wrapper.vm.$.setupState
    state.onayKararAc({ id: 9, baslik: 'Onay bekleyen gorev' }, 'reddet')
    state.onayKararGerekce = ''
    await state.onayKararUygula()
    expect(api.calismaAPI.reddet).not.toHaveBeenCalled()
    expect(state.onayKararHata).toBe('Gerekçe zorunludur.')

    state.onayKararGerekce = 'Butce uygun degil'
    await state.onayKararUygula()
    expect(api.calismaAPI.reddet).toHaveBeenCalledWith(9, 'Butce uygun degil')

    state.onayKararAc({ id: 9, baslik: 'Onay bekleyen gorev' }, 'onayla')
    await state.onayKararUygula()
    expect(api.calismaAPI.onayla).toHaveBeenCalledWith(9, '')
  })

  it('departmanlar sekmesi admin icin ekleme, pasiflestirme yapar; digerlerinde salt okunur', async () => {
    const wrapper = await mountCalisma()
    await wrapper.find('[data-test="cl-tab-departmanlar"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-test="cl-dept-tablo"]').text()).toContain('Satis')
    expect(wrapper.find('[data-test="cl-dept-yeni"]').exists()).toBe(true)

    const state = wrapper.vm.$.setupState
    state.departmanDialogAc()
    state.departmanForm.ad = 'Depo'
    state.departmanForm.kod = 'DEPO'
    state.departmanForm.aciklama = 'Depo ekibi'
    state.departmanForm.yoneticiKullaniciId = 1
    await state.departmanKaydet()
    expect(api.calismaAPI.departmanOlustur).toHaveBeenCalledWith(
      expect.objectContaining({ ad: 'Depo', kod: 'DEPO', aktif: true, yoneticiKullaniciId: 1 })
    )

    await state.departmanDurumDegistir(DEPARTMAN)
    expect(api.calismaAPI.departmanGuncelle).toHaveBeenCalledWith(
      1,
      expect.objectContaining({ id: 1, aktif: false })
    )

    api.calismaAPI.ben.mockResolvedValueOnce({
      data: { id: 5, username: 'kullanici', displayName: 'Kullanici', role: 'USER', admin: false }
    })
    const salt = await mountCalisma()
    await salt.find('[data-test="cl-tab-departmanlar"]').trigger('click')
    await flushPromises()
    expect(salt.find('[data-test="cl-dept-yeni"]').exists()).toBe(false)
  })

  it('takvim, gantt, is yuku ve performans sekmeleri ilgili API leri cagirir', async () => {
    const wrapper = await mountCalisma()
    await wrapper.find('[data-test="cl-tab-takvim"]').trigger('click')
    await flushPromises()
    expect(api.calismaAPI.takvim).toHaveBeenCalledWith(
      expect.objectContaining({ baslangic: expect.any(String), bitis: expect.any(String) })
    )

    await wrapper.find('[data-test="cl-tab-gantt"]').trigger('click')
    await flushPromises()
    expect(api.calismaAPI.gantt).toHaveBeenCalledWith(
      expect.objectContaining({ baslangic: expect.any(String), bitis: expect.any(String) })
    )

    await wrapper.find('[data-test="cl-tab-isYuku"]').trigger('click')
    await flushPromises()
    expect(api.calismaAPI.isYuku).toHaveBeenCalled()
    expect(wrapper.find('[data-test="cl-panel-is-yuku"]').text()).toContain('Ali Veli')

    await wrapper.find('[data-test="cl-tab-performans"]').trigger('click')
    await flushPromises()
    expect(api.calismaAPI.performans).toHaveBeenCalledWith(
      expect.objectContaining({ baslangic: expect.any(String), bitis: expect.any(String) })
    )
    expect(wrapper.find('[data-test="cl-performans-tablo"]').text()).toContain('Ali Veli')
  })
})
