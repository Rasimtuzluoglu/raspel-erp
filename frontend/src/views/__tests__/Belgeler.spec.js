import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  ben: vi.fn(),
  ozet: vi.fn(),
  klasorler: vi.fn(),
  etiketler: vi.fn(),
  kullanicilar: vi.fn(),
  departmanlar: vi.fn(),
  belgeler: vi.fn(),
  belge: vi.fn(),
  onizleme: vi.fn(),
  indir: vi.fn(),
  belgeArsivle: vi.fn(),
  belgeGeriAl: vi.fn(),
  belgeSil: vi.fn(),
  klasorOlustur: vi.fn(),
  klasorGuncelle: vi.fn(),
  klasorSil: vi.fn(),
  onaylar: vi.fn(),
  suresiYaklasanlar: vi.fn(),
  butunlukRaporu: vi.fn(),
  klasorYetkileri: vi.fn(),
  etiketKaydet: vi.fn(),
  kullanici: vi.fn()
}))

vi.mock('../../api/index.js', () => ({ arsivAPI: api }))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() })
}))

const confirmRequire = vi.fn((secenekler) => {
  if (secenekler?.accept) secenekler.accept()
  if (secenekler?.reject) secenekler.reject
})
vi.mock('primevue/useconfirm', () => ({
  useConfirm: () => ({ require: confirmRequire })
}))

const stubs = {
  PageHeader: { props: ['title'], template: '<header><h1>{{ title }}</h1><slot name="actions" /></header>' },
  SkeletonLoader: true,
  AppDialog: { template: '<div class="dialog-stub"><slot /><slot name="footer" /></div>' },
  Button: true,
  InputText: true,
  Select: true,
  MultiSelect: true,
  Checkbox: true,
  Tag: { props: ['value'], template: '<span class="tag-stub">{{ value }}</span>' },
  Textarea: true,
  Dialog: true
}

const belge = () => ({
  id: 100,
  dosyaAdi: 'sozlesme.pdf',
  tur: 'SOZLESME',
  arsivNo: 'ARS-2026-001',
  klasorId: 10,
  klasorAd: 'Sözleşmeler',
  etiketler: [{ id: 1, ad: 'VIP' }],
  sorumluAd: 'Ali Veli',
  olusturmaTarihi: '2026-01-05T10:00:00',
  sonKullanmaTarihi: '2026-01-20T00:00:00',
  kalanGun: 15,
  onayGerekli: true,
  onayDurumu: 'ONAYLANDI',
  butunlukDurumu: 'OK',
  surumSayisi: 2,
  arsivlendi: false
})

const klasor = (over = {}) => ({
  id: 10,
  ad: 'Sözleşmeler',
  ustKlasorId: null,
  aciklama: 'Sözleşme klasörü',
  renk: null,
  sistemKlasoru: false,
  herkeseAcik: true,
  belgeSayisi: 2,
  duzenleyebilir: true,
  silebilir: true,
  yazabilir: true,
  ...over
})

const kurApi = () => {
  api.ben.mockResolvedValue({
    data: {
      id: 1,
      username: 'admin',
      displayName: 'Admin',
      role: 'ADMIN',
      admin: true,
      arsivAdmin: true,
      yazmaYetkisi: true,
      onayYetkisi: true
    }
  })
  api.ozet.mockResolvedValue({
    data: {
      toplam: 5,
      aktif: 4,
      arsivli: 1,
      onayBekleyen: 2,
      suresiYaklasan: 1,
      suresiDolmus: 1,
      butunlukHata: 0,
      bekleyenOnayim: 1
    }
  })
  api.klasorler.mockResolvedValue({ data: [klasor()] })
  api.etiketler.mockResolvedValue({ data: [{ id: 1, ad: 'VIP' }] })
  api.kullanicilar.mockResolvedValue({ data: [{ id: 1, displayName: 'Admin' }, { id: 2, displayName: 'Ali Veli' }] })
  api.departmanlar.mockResolvedValue({ data: [{ id: 3, ad: 'Finans' }] })
  api.belgeler.mockResolvedValue({ data: [belge()] })
  api.belge.mockResolvedValue({
    data: {
      id: 100,
      dosyaAdi: 'sozlesme.pdf',
      mimeTipi: 'application/pdf',
      tur: 'SOZLESME',
      yetkiler: { okuma: true, yazma: true, onay: true, yonetim: true, silme: true },
      surumler: [],
      baglantilar: [],
      notlar: [],
      onaylar: [],
      butunlukKontrolleri: []
    }
  })
  api.onizleme.mockResolvedValue({ data: new Blob(['pdf'], { type: 'application/pdf' }) })
  api.indir.mockResolvedValue({ data: new Blob(['pdf'], { type: 'application/pdf' }) })
  api.belgeArsivle.mockResolvedValue({ data: {} })
  api.belgeGeriAl.mockResolvedValue({ data: {} })
  api.belgeSil.mockResolvedValue({ data: {} })
  api.klasorOlustur.mockResolvedValue({ data: { id: 11 } })
  api.klasorGuncelle.mockResolvedValue({ data: {} })
  api.klasorSil.mockResolvedValue({ data: {} })
  api.onaylar.mockResolvedValue({ data: [] })
  api.suresiYaklasanlar.mockResolvedValue({ data: [] })
  api.butunlukRaporu.mockResolvedValue({ data: { toplamBelge: 5, hataliBelge: 0, hatalar: [] } })
  api.klasorYetkileri.mockResolvedValue({ data: { yetkiler: [] } })
  api.etiketKaydet.mockResolvedValue({ data: { id: 9, ad: 'Yeni' } })
}

const mountView = async () => {
  const Belgeler = (await import('../Belgeler.vue')).default
  const w = mount(Belgeler, {
    global: { stubs, plugins: [ToastService, i18n] }
  })
  await flushPromises()
  return w
}

describe('Belgeler.vue (Belge Arşivi)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    globalThis.URL.createObjectURL = vi.fn(() => 'blob:test')
    globalThis.URL.revokeObjectURL = vi.fn()
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    kurApi()
  })

  it('acilista kimlik, ozet, klasor, etiket, kullanici ve belgeleri yukler', async () => {
    const w = await mountView()
    expect(api.ben).toHaveBeenCalled()
    expect(api.ozet).toHaveBeenCalled()
    expect(api.klasorler).toHaveBeenCalled()
    expect(api.etiketler).toHaveBeenCalled()
    expect(api.belgeler).toHaveBeenCalledWith(expect.objectContaining({ limit: 200, arsivli: false }))
    expect(w.text()).toContain('sozlesme.pdf')
    expect(w.text()).toContain('ARS-2026-001')
    expect(w.text()).toContain('Sözleşmeler')
    expect(w.text()).toContain('VIP')
    expect(w.text()).toContain('Ali Veli')
    expect(w.vm.belgeler).toHaveLength(1)
    expect(w.vm.sekmeler.map((s) => s.key)).toContain('butunluk')
  })

  it('veri yuklenemediginde bos liste kalir ve hata durumunu korur', async () => {
    api.belgeler.mockRejectedValueOnce({ response: { data: { message: 'Sunucu hatasi' } } })
    const w = await mountView()
    expect(w.vm.belgeler).toEqual([])
  })

  it('klasor secildigi zaman alt klasorler dahil parametresi gonderilir', async () => {
    const w = await mountView()
    api.belgeler.mockClear()
    w.vm.klasorSec(10)
    await flushPromises()
    expect(w.vm.seciliKlasorId).toBe(10)
    expect(api.belgeler).toHaveBeenCalledWith(
      expect.objectContaining({ klasorId: 10, altKlasorlerDahil: true, limit: 200 })
    )
  })

  it('filtreler istege eklenir ve temizlenir', async () => {
    const w = await mountView()
    api.belgeler.mockClear()
    w.vm.filtre.q = 'sozlesme'
    w.vm.filtre.tur = 'FATURA'
    w.vm.filtre.onayDurumu = 'BEKLIYOR'
    w.vm.filtre.etiketId = 1
    w.vm.filtre.sorumluKullaniciId = 2
    w.vm.filtre.baslangic = '2026-01-01'
    w.vm.filtre.bitis = '2026-12-31'
    w.vm.filtre.sadeceArsivli = true
    await w.vm.belgeleriYukle()
    expect(api.belgeler).toHaveBeenLastCalledWith({
      limit: 200,
      q: 'sozlesme',
      tur: 'FATURA',
      onayDurumu: 'BEKLIYOR',
      etiketId: 1,
      sorumluKullaniciId: 2,
      baslangic: '2026-01-01',
      bitis: '2026-12-31',
      arsivli: true
    })
    api.belgeler.mockClear()
    w.vm.filtreTemizle()
    await flushPromises()
    expect(w.vm.filtre).toEqual({
      q: '',
      tur: null,
      onayDurumu: null,
      etiketId: null,
      sorumluKullaniciId: null,
      baslangic: '',
      bitis: '',
      sadeceArsivli: false
    })
    expect(api.belgeler).toHaveBeenCalledWith(expect.objectContaining({ arsivli: false }))
  })

  it('KPI tiklamalari sekmeye ve filtreye yonlendirir', async () => {
    const w = await mountView()
    const onayKpi = w.vm.kpiKartlari.find((k) => k.key === 'onayBekleyen')
    w.vm.kpiTikla(onayKpi)
    await flushPromises()
    expect(w.vm.aktifSekme).toBe('onaylar')
    expect(api.onaylar).toHaveBeenCalled()

    api.belgeler.mockClear()
    const arsivliKpi = w.vm.kpiKartlari.find((k) => k.key === 'arsivli')
    w.vm.kpiTikla(arsivliKpi)
    await flushPromises()
    expect(w.vm.aktifSekme).toBe('belgeler')
    expect(w.vm.filtre.sadeceArsivli).toBe(true)
    expect(api.belgeler).toHaveBeenCalledWith(expect.objectContaining({ arsivli: true }))

    w.vm.kpiTikla(w.vm.kpiKartlari.find((k) => k.key === 'yaklasan'))
    await flushPromises()
    expect(w.vm.aktifSekme).toBe('yaklasan')
    expect(api.suresiYaklasanlar).toHaveBeenCalledWith(30)

    w.vm.kpiTikla(w.vm.kpiKartlari.find((k) => k.key === 'butunlukHata'))
    await flushPromises()
    expect(w.vm.aktifSekme).toBe('butunluk')
    expect(api.butunlukRaporu).toHaveBeenCalled()
  })

  it('arsivAdmin olmayan kullanici butunluk sekmesini goremez', async () => {
    api.ben.mockResolvedValueOnce({ data: { id: 2, admin: false, arsivAdmin: false } })
    const w = await mountView()
    expect(w.vm.sekmeler.map((s) => s.key)).not.toContain('butunluk')
    w.vm.sekmeSec('butunluk')
    expect(w.vm.aktifSekme).toBe('belgeler')
  })

  it('klasor ekleme dogrulama ve kaydetme akisi', async () => {
    const w = await mountView()
    w.vm.klasorEkleAc(10)
    expect(w.vm.klasorDialog).toBe(true)
    expect(w.vm.klasorForm.ustKlasorId).toBe(10)
    w.vm.klasorForm.ad = '   '
    await w.vm.klasorKaydet()
    expect(api.klasorOlustur).not.toHaveBeenCalled()
    w.vm.klasorForm.ad = 'Yeni Klasor'
    await w.vm.klasorKaydet()
    expect(api.klasorOlustur).toHaveBeenCalledWith({
      ad: 'Yeni Klasor',
      ustKlasorId: 10,
      aciklama: null,
      renk: null,
      herkeseAcik: true
    })
    expect(w.vm.klasorDialog).toBe(false)
  })

  it('klasor duzenleme mevcut degeri gunceller', async () => {
    const w = await mountView()
    w.vm.klasorDuzenleAc(klasor({ id: 10, ad: 'Eski', aciklama: 'Aciklama', herkeseAcik: false }))
    expect(w.vm.klasorForm.id).toBe(10)
    w.vm.klasorForm.ad = 'Yeni'
    await w.vm.klasorKaydet()
    expect(api.klasorGuncelle).toHaveBeenCalledWith(10, expect.objectContaining({ ad: 'Yeni', herkeseAcik: false }))
  })

  it('klasor silme onay sonrasi secili klasoru temizler', async () => {
    const w = await mountView()
    w.vm.seciliKlasorId = 10
    w.vm.klasorSil(klasor())
    await flushPromises()
    expect(api.klasorSil).toHaveBeenCalledWith(10)
    expect(w.vm.seciliKlasorId).toBeNull()
  })

  it('klasor izinleri dialogunu acar', async () => {
    const w = await mountView()
    w.vm.klasorYetkileriAc(klasor())
    expect(w.vm.klasorYetki).toEqual({ visible: true, hedefId: 10 })
  })

  it('belge indirme, arsivleme ve detay acma akislari', async () => {
    const w = await mountView()
    globalThis.URL.createObjectURL = vi.fn(() => 'blob:test')
    await w.vm.belgeIndir(belge())
    expect(api.indir).toHaveBeenCalledWith(100)
    expect(globalThis.URL.createObjectURL).toHaveBeenCalled()

    await w.vm.belgeArsivle(belge())
    await flushPromises()
    expect(api.belgeArsivle).toHaveBeenCalledWith(100)

    w.vm.detayiAc(100)
    await flushPromises()
    expect(w.vm.detayDialog).toBe(true)
    expect(w.vm.seciliBelgeId).toBe(100)
    expect(api.belge).toHaveBeenCalledWith(100)
  })

  it('yukleme dialogu acilir', async () => {
    const w = await mountView()
    w.vm.yukleDialoguAc()
    expect(w.vm.yukleDialog).toBe(true)
  })

  it('mobil klasor secimi klasor filtresini uygular', async () => {
    const w = await mountView()
    api.belgeler.mockClear()
    w.vm.klasorSec(10)
    await flushPromises()
    expect(api.belgeler).toHaveBeenCalledWith(expect.objectContaining({ klasorId: 10 }))
  })
})
