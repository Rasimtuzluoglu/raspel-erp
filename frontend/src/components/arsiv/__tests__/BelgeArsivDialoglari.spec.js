import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ToastService from 'primevue/toastservice'
import i18n from '../../../i18n.js'

const api = vi.hoisted(() => ({
  belge: vi.fn(),
  onizleme: vi.fn(),
  indir: vi.fn(),
  belgeGuncelle: vi.fn(),
  belgeArsivle: vi.fn(),
  belgeGeriAl: vi.fn(),
  belgeSil: vi.fn(),
  notEkle: vi.fn(),
  notGuncelle: vi.fn(),
  notSil: vi.fn(),
  baglantiEkle: vi.fn(),
  baglantiKarar: vi.fn(),
  baglantiSil: vi.fn(),
  butunlukDogrula: vi.fn(),
  indirmeler: vi.fn(),
  surumEkle: vi.fn(),
  surumGeriYukle: vi.fn(),
  onayla: vi.fn(),
  reddet: vi.fn(),
  onayaGonder: vi.fn(),
  belgeYetkileri: vi.fn(),
  belgeYetkiKaydet: vi.fn(),
  belgeYukle: vi.fn(),
  etiketKaydet: vi.fn(),
  klasorler: vi.fn(),
  etiketler: vi.fn(),
  kullanicilar: vi.fn(),
  departmanlar: vi.fn(),
  ben: vi.fn(),
  cariBelgeler: vi.fn()
}))

vi.mock('../../../api/index.js', () => ({ arsivAPI: api }))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() })
}))

const confirmRequire = vi.fn((secenekler) => {
  if (secenekler?.accept) secenekler.accept()
})
vi.mock('primevue/useconfirm', () => ({
  useConfirm: () => ({ require: confirmRequire })
}))

const stubs = {
  AppDialog: {
    props: ['visible'],
    template: '<div class="dialog-stub"><slot /><slot name="header" /><slot name="footer" /></div>'
  },
  Button: true,
  InputText: true,
  Select: true,
  MultiSelect: true,
  Checkbox: true,
  Textarea: true,
  Tag: { props: ['value'], template: '<span class="tag-stub">{{ value }}</span>' }
}

const detayVerisi = () => ({
  id: 5,
  arsivNo: 'ARS-5',
  dosyaAdi: 'sozlesme.pdf',
  mimeTipi: 'application/pdf',
  tur: 'SOZLESME',
  gizlilik: 'GIZLI',
  aciklama: 'Aciklama',
  dahiliNot: 'Gizli not',
  boyut: 2048,
  sha256: 'a'.repeat(64),
  klasorId: 10,
  etiketler: [{ id: 1, ad: 'VIP' }],
  olusturanKullaniciId: 9,
  olusturanAd: 'Yukleyen',
  olusturmaTarihi: '2026-01-01T10:00:00',
  guncellemeTarihi: '2026-01-02T10:00:00',
  guncelSurumId: 21,
  onayGerekli: true,
  hatirlatmaGunleri: '30,15',
  hatirlatmaAktif: true,
  sorumluKullaniciId: 2,
  sorumluDepartmanId: 3,
  surumler: [
    {
      id: 21,
      surumNo: 2,
      orijinalAd: 'sozlesme.pdf',
      mimeTipi: 'application/pdf',
      boyut: 2048,
      sha256: 'a'.repeat(64),
      degisiklikNotu: 'Revizyon',
      yukleyenAd: 'Admin',
      guncel: true,
      onayDurumu: 'ONAYLANDI',
      olusturmaTarihi: '2026-01-02T10:00:00'
    },
    {
      id: 20,
      surumNo: 1,
      orijinalAd: 'eski.pdf',
      mimeTipi: 'application/pdf',
      boyut: 1024,
      sha256: 'b'.repeat(64),
      yukleyenAd: 'Admin',
      guncel: false,
      olusturmaTarihi: '2026-01-01T10:00:00'
    }
  ],
  yetkiler: { okuma: true, yazma: true, onay: true, yonetim: true, silme: true },
  baglantilar: [
    {
      id: 31,
      varlikTuru: 'FATURA',
      varlikId: 9,
      url: '/faturalar/9',
      durum: 'ONERI',
      kaynak: 'OTOMATIK',
      guvenSkoru: 0.92,
      aciklama: 'Benzer tutar'
    },
    { id: 32, varlikTuru: 'CARI_HESAP', varlikId: 7, durum: 'ONAYLANDI', url: '/cari-hesaplar/7' }
  ],
  notlar: [
    {
      id: 41,
      kullaniciId: 1,
      kullaniciAd: 'Admin',
      icerik: 'Ilk not',
      dahili: false,
      olusturmaTarihi: '2026-01-01T10:00:00'
    }
  ],
  onaylar: [
    {
      id: 51,
      surumId: 21,
      adimNo: 1,
      toplamAdim: 2,
      onaylayiciKullaniciId: 1,
      onaylayiciAd: 'Admin',
      durum: 'BEKLIYOR',
      talepEdenKullaniciId: 9,
      talepTarihi: '2026-01-02T10:00:00'
    },
    {
      id: 52,
      surumId: 21,
      adimNo: 2,
      toplamAdim: 2,
      onaylayiciKullaniciId: 2,
      onaylayiciAd: 'Ali',
      durum: 'BEKLIYOR'
    }
  ],
  butunlukKontrolleri: [
    {
      id: 61,
      surumId: 21,
      surumNo: 2,
      beklenenSha256: 'a'.repeat(64),
      bulunanSha256: 'a'.repeat(64),
      durum: 'OK',
      kontrolTarihi: '2026-01-03T10:00:00'
    }
  ]
})

const kurApi = () => {
  api.belge.mockResolvedValue({ data: detayVerisi() })
  api.onizleme.mockResolvedValue({ data: new Blob(['pdf'], { type: 'application/pdf' }) })
  api.indir.mockResolvedValue({ data: new Blob(['pdf'], { type: 'application/pdf' }) })
  api.belgeGuncelle.mockResolvedValue({ data: {} })
  api.belgeArsivle.mockResolvedValue({ data: {} })
  api.belgeGeriAl.mockResolvedValue({ data: {} })
  api.belgeSil.mockResolvedValue({ data: {} })
  api.notEkle.mockResolvedValue({ data: { id: 42 } })
  api.notGuncelle.mockResolvedValue({ data: {} })
  api.notSil.mockResolvedValue({ data: {} })
  api.baglantiEkle.mockResolvedValue({ data: {} })
  api.baglantiKarar.mockResolvedValue({ data: {} })
  api.baglantiSil.mockResolvedValue({ data: {} })
  api.butunlukDogrula.mockResolvedValue({
    data: {
      id: 62,
      surumId: 21,
      surumNo: 2,
      beklenenSha256: 'a'.repeat(64),
      bulunanSha256: 'a'.repeat(64),
      durum: 'OK',
      kontrolTarihi: '2026-01-04T10:00:00'
    }
  })
  api.indirmeler.mockResolvedValue({ data: [] })
  api.surumEkle.mockResolvedValue({ data: {} })
  api.surumGeriYukle.mockResolvedValue({ data: {} })
  api.onayla.mockResolvedValue({ data: {} })
  api.reddet.mockResolvedValue({ data: {} })
  api.onayaGonder.mockResolvedValue({ data: {} })
  api.belgeYetkileri.mockResolvedValue({ data: { yetkiler: [] } })
  api.belgeYetkiKaydet.mockResolvedValue({ data: {} })
  api.belgeYukle.mockResolvedValue({ data: { id: 99 } })
  api.etiketKaydet.mockResolvedValue({ data: { id: 9, ad: 'Yeni', renk: null } })
  api.klasorler.mockResolvedValue({ data: [{ id: 10, ad: 'Sozlesmeler' }] })
  api.etiketler.mockResolvedValue({ data: [{ id: 1, ad: 'VIP' }] })
  api.kullanicilar.mockResolvedValue({
    data: [{ id: 1, displayName: 'Admin' }, { id: 2, displayName: 'Ali' }]
  })
  api.departmanlar.mockResolvedValue({ data: [{ id: 3, ad: 'Finans' }] })
  api.ben.mockResolvedValue({ data: { id: 1, displayName: 'Admin', admin: true, arsivAdmin: true } })
  api.cariBelgeler.mockResolvedValue({
    data: [
      {
        id: 100,
        dosyaAdi: 'cari-sozlesme.pdf',
        arsivNo: 'ARS-100',
        tur: 'SOZLESME',
        iliski: 'Cari Hesap',
        olusturmaTarihi: '2026-01-05T10:00:00'
      }
    ]
  })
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

describe('BelgeDetayDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    globalThis.URL.createObjectURL = vi.fn(() => 'blob:test')
    globalThis.URL.revokeObjectURL = vi.fn()
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    kurApi()
  })

  const mountDetay = async () => {
    const BelgeDetayDialog = (await import('../BelgeDetayDialog.vue')).default
    const w = mount(BelgeDetayDialog, {
      props: {
        visible: true,
        belgeId: 5,
        klasorler: [{ id: 10, ad: 'Sozlesmeler' }],
        etiketler: [{ id: 1, ad: 'VIP' }],
        kullanicilar: [{ id: 1, displayName: 'Admin' }, { id: 2, displayName: 'Ali' }],
        departmanlar: [{ id: 3, ad: 'Finans' }],
        ben: ben()
      },
      global: { stubs, plugins: [ToastService, i18n] }
    })
    await flushPromises()
    return w
  }

  it('detayi yukler, metaformu doldurur ve PDF onizlemesini blob ile acar', async () => {
    const w = await mountDetay()
    expect(api.belge).toHaveBeenCalledWith(5)
    expect(w.vm.detay.id).toBe(5)
    expect(w.vm.metaForm.dosyaAdi).toBe('sozlesme.pdf')
    expect(w.vm.metaForm.tur).toBe('SOZLESME')
    expect(w.vm.metaForm.etiketIdleri).toEqual([1])
    expect(w.vm.metaForm.hatirlatmaAktif).toBe(true)
    expect(w.vm.seciliSurumId).toBe(21)
    expect(api.onizleme).toHaveBeenCalledWith(5, 21)
    expect(w.vm.onizlemeUrl).toBe('blob:test')
    expect(w.text()).toContain('sozlesme.pdf')
    await w.setProps({ visible: false })
    expect(globalThis.URL.revokeObjectURL).toHaveBeenCalledWith('blob:test')
  })

  it('metadata kaydi PUT govdesini dogru olusturur', async () => {
    const w = await mountDetay()
    w.vm.metaForm.dosyaAdi = 'yeni.pdf'
    w.vm.metaForm.tur = 'FATURA'
    w.vm.metaForm.etiketIdleri = [1, 2]
    w.vm.metaForm.sonKullanmaTarihi = ''
    w.vm.metaForm.onayGerekli = true
    w.vm.metaForm.sorumluKullaniciId = 2
    await w.vm.metaKaydet()
    expect(api.belgeGuncelle).toHaveBeenCalledWith(5, {
      dosyaAdi: 'yeni.pdf',
      aciklama: 'Aciklama',
      dahiliNot: 'Gizli not',
      tur: 'FATURA',
      gizlilik: 'GIZLI',
      klasorId: 10,
      sonKullanmaTarihi: null,
      sozlesmeBaslangic: null,
      sozlesmeBitis: null,
      hatirlatmaGunleri: '30,15',
      hatirlatmaAktif: true,
      sorumluKullaniciId: 2,
      sorumluDepartmanId: 3,
      onayGerekli: true,
      etiketIdleri: [1, 2]
    })
    expect(w.emitted('guncellendi')).toBeTruthy()
  })

  it('indirme istegi ve blob indirme akisi calisir', async () => {
    const w = await mountDetay()
    await w.vm.indir(21)
    expect(api.indir).toHaveBeenCalledWith(5, 21)
    expect(globalThis.URL.createObjectURL).toHaveBeenCalled()
  })

  it('surum yukleme ve geri yukleme akislari', async () => {
    const w = await mountDetay()
    await w.vm.surumYukle()
    expect(api.surumEkle).not.toHaveBeenCalled()
    const dosya = new File(['v3'], 'v3.pdf', { type: 'application/pdf' })
    w.vm.yeniSurumDosyasi = dosya
    w.vm.yeniSurumNotu = 'Ucuncu surum'
    await w.vm.surumYukle()
    expect(api.surumEkle).toHaveBeenCalledWith(5, dosya, 'Ucuncu surum')
    api.surumGeriYukle.mockClear()
    w.vm.surumGeriYukle(detayVerisi().surumler[1])
    await flushPromises()
    expect(confirmRequire).toHaveBeenCalled()
    expect(api.surumGeriYukle).toHaveBeenCalledWith(5, 20)
  })

  it('baglanti ekleme, karar verme ve url cozme', async () => {
    const w = await mountDetay()
    await w.vm.baglantiEkle()
    expect(api.baglantiEkle).not.toHaveBeenCalled()
    w.vm.yeniBaglanti.varlikTuru = 'FATURA'
    w.vm.yeniBaglanti.varlikId = 9
    await w.vm.baglantiEkle()
    expect(api.baglantiEkle).toHaveBeenCalledWith(5, { varlikTuru: 'FATURA', varlikId: 9 })

    await w.vm.baglantiKarar({ id: 31 }, false)
    expect(api.baglantiKarar).toHaveBeenCalledWith(5, 31, false)
    expect(w.vm.baglantiUrl({ varlikTuru: 'FATURA', varlikId: 9, url: '/faturalar/9' })).toBe('/faturalar/9')
    expect(w.vm.baglantiUrl({ varlikTuru: 'CARI_HESAP', varlikId: 7 })).toBe('/cari-hesaplar/7')
  })

  it('not ekleme, duzenleme ve silme', async () => {
    const w = await mountDetay()
    w.vm.yeniNot.icerik = 'Yeni not'
    w.vm.yeniNot.dahili = true
    await w.vm.notEkle()
    expect(api.notEkle).toHaveBeenCalledWith(5, { icerik: 'Yeni not', dahili: true })

    w.vm.notDuzenleAc(detayVerisi().notlar[0])
    expect(w.vm.notDuzenleId).toBe(41)
    w.vm.notDuzenleIcerik = 'Guncel not'
    await w.vm.notGuncelle(detayVerisi().notlar[0])
    expect(api.notGuncelle).toHaveBeenCalledWith(5, 41, { icerik: 'Guncel not' })

    w.vm.notSil(detayVerisi().notlar[0])
    await flushPromises()
    expect(api.notSil).toHaveBeenCalledWith(5, 41)
  })

  it('butunluk dogrulama sonucu listeye eklenir', async () => {
    const w = await mountDetay()
    expect(w.vm.sonKontrol.id).toBe(61)
    await w.vm.butunlukDogrula()
    expect(api.butunlukDogrula).toHaveBeenCalledWith(5, 21)
    expect(w.vm.detay.butunlukKontrolleri[0].id).toBe(62)
  })

  it('onay akisi: onayla, gerekcesiz red engeli, gerekceli red ve onaya gonderme', async () => {
    const w = await mountDetay()
    expect(w.vm.onayBekleyenAdim.id).toBe(51)
    await w.vm.onaylaOnay()
    await flushPromises()
    expect(api.onayla).toHaveBeenCalledWith(51, '')

    api.reddet.mockClear()
    w.vm.redGerekce = 'xx'
    await w.vm.reddetGonder()
    expect(api.reddet).not.toHaveBeenCalled()
    w.vm.redGerekce = 'Belge eksik'
    await w.vm.reddetGonder()
    expect(api.reddet).toHaveBeenCalledWith(51, 'Belge eksik')

    w.vm.onayaGonderAc()
    expect(w.vm.gonderDialog).toBe(true)
    w.vm.secilecekOnaylayici = 1
    w.vm.onaylayiciEkle()
    expect(w.vm.gonderListesi).toEqual([])
    w.vm.secilecekOnaylayici = 2
    w.vm.onaylayiciEkle()
    expect(w.vm.gonderListesi).toEqual([2])
    await w.vm.onayaGonder()
    expect(api.onayaGonder).toHaveBeenCalledWith(5, [2])
  })

  it('arsivle, geri al ve kalici sil aksiyonlari', async () => {
    const w = await mountDetay()
    await w.vm.arsivle()
    await flushPromises()
    expect(api.belgeArsivle).toHaveBeenCalledWith(5)
    await w.vm.geriAl()
    await flushPromises()
    expect(api.belgeGeriAl).toHaveBeenCalledWith(5)
    w.vm.kaliciSil()
    await flushPromises()
    expect(api.belgeSil).toHaveBeenCalledWith(5, true)
    expect(w.emitted('silindi')).toBeTruthy()
  })
})

describe('BelgeYukleDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurApi()
  })

  const mountYukle = async () => {
    const BelgeYukleDialog = (await import('../BelgeYukleDialog.vue')).default
    const w = mount(BelgeYukleDialog, {
      props: {
        visible: true,
        klasorler: [{ id: 10, ad: 'Sozlesmeler' }],
        etiketler: [{ id: 1, ad: 'VIP' }],
        kullanicilar: [{ id: 1, displayName: 'Admin' }],
        departmanlar: [{ id: 3, ad: 'Finans' }],
        baslangicKlasorId: 10,
        baslangicBaglantilar: [{ varlikTuru: 'CARI_HESAP', varlikId: 5 }]
      },
      global: { stubs, plugins: [ToastService, i18n] }
    })
    await flushPromises()
    return w
  }

  it('baslangic klasor ve baglanti degerlerini uygular, gecersiz dosyalari engeller', async () => {
    const w = await mountYukle()
    expect(w.vm.form.klasorId).toBe(10)
    expect(w.vm.baglantilar).toEqual([{ varlikTuru: 'CARI_HESAP', varlikId: 5 }])

    await w.vm.yukle()
    expect(api.belgeYukle).not.toHaveBeenCalled()

    w.vm.dosya = { name: 'virus.exe', size: 10, type: 'application/x-msdownload' }
    await w.vm.yukle()
    expect(api.belgeYukle).not.toHaveBeenCalled()

    w.vm.dosya = { name: 'buyuk.pdf', size: 50 * 1024 * 1024 + 1, type: 'application/pdf' }
    await w.vm.yukle()
    expect(api.belgeYukle).not.toHaveBeenCalled()
  })

  it('gecerli dosya ve alanlarla multipart yukleme cagirir', async () => {
    const w = await mountYukle()
    const dosya = new File(['x'], 'yeni.pdf', { type: 'application/pdf' })
    w.vm.dosya = dosya
    w.vm.form.tur = 'SOZLESME'
    w.vm.form.etiketIdleri = [1]
    w.vm.form.gizlilik = 'GIZLI'
    w.vm.form.onayGerekli = true
    w.vm.form.sonKullanmaTarihi = '2026-12-31'
    w.vm.form.hatirlatmaAktif = true
    w.vm.form.hatirlatmaGunleri = '30,15'
    await w.vm.yukle()
    expect(api.belgeYukle).toHaveBeenCalledWith(dosya, {
      tur: 'SOZLESME',
      klasorId: 10,
      aciklama: '',
      dahiliNot: '',
      gizlilik: 'GIZLI',
      onayGerekli: 'true',
      sonKullanmaTarihi: '2026-12-31',
      sozlesmeBaslangic: '',
      sozlesmeBitis: '',
      hatirlatmaGunleri: '30,15',
      hatirlatmaAktif: 'true',
      sorumluKullaniciId: null,
      sorumluDepartmanId: null,
      etiketIdleri: [1],
      baglantilar: ['CARI_HESAP:5'],
      degisiklikNotu: ''
    })
    expect(w.emitted('yuklendi')).toBeTruthy()
  })

  it('yeni etiket olusturur ve baglanti ekler', async () => {
    const w = await mountYukle()
    w.vm.yeniEtiket.ad = 'Yeni'
    await w.vm.etiketEkle()
    expect(api.etiketKaydet).toHaveBeenCalledWith({ ad: 'Yeni', renk: undefined })
    expect(w.vm.etiketListesi.some((e) => e.id === 9)).toBe(true)
    expect(w.vm.form.etiketIdleri).toContain(9)

    w.vm.yeniBaglanti.varlikTuru = 'FATURA'
    w.vm.yeniBaglanti.varlikId = 9
    w.vm.baglantiEkle()
    expect(w.vm.baglantilar).toContainEqual({ varlikTuru: 'FATURA', varlikId: 9 })
  })
})

describe('CariBelgelerSekmesi', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurApi()
  })

  const yukleStub = {
    name: 'BelgeYukleDialog',
    props: ['visible', 'baslangicBaglantilar'],
    template: '<div class="yukle-stub" />'
  }
  const detayStub = {
    name: 'BelgeDetayDialog',
    props: ['visible', 'belgeId'],
    template: '<div class="detay-stub" />'
  }
  const cariStubs = { ...stubs, BelgeYukleDialog: yukleStub, BelgeDetayDialog: detayStub }

  it('cariye bagli belgeleri iliski etiketiyle listeler', async () => {
    const CariBelgelerSekmesi = (await import('../CariBelgelerSekmesi.vue')).default
    const w = mount(CariBelgelerSekmesi, {
      props: { cariId: 5, cariAd: 'Alici A.S.' },
      global: { stubs: cariStubs, plugins: [ToastService, i18n] }
    })
    await flushPromises()
    expect(api.cariBelgeler).toHaveBeenCalledWith(5)
    expect(w.text()).toContain('cari-sozlesme.pdf')
    expect(w.text()).toContain('Cari Hesap')
    expect(w.text()).toContain('ARS-100')
  })

  it('map seklindeki yaniti listeye cevirir', async () => {
    api.cariBelgeler.mockResolvedValueOnce({
      data: { 12: { id: 12, dosyaAdi: 'map-belge.pdf', iliski: 'Fatura 3', tur: 'FATURA' } }
    })
    const CariBelgelerSekmesi = (await import('../CariBelgelerSekmesi.vue')).default
    const w = mount(CariBelgelerSekmesi, {
      props: { cariId: 5 },
      global: { stubs: cariStubs, plugins: [ToastService, i18n] }
    })
    await flushPromises()
    expect(w.vm.liste).toHaveLength(1)
    expect(w.text()).toContain('map-belge.pdf')
    expect(w.text()).toContain('Fatura 3')
  })

  it('yukleme dialogu CARI_HESAP baglantisiyla acilir, detay acilir', async () => {
    const CariBelgelerSekmesi = (await import('../CariBelgelerSekmesi.vue')).default
    const w = mount(CariBelgelerSekmesi, {
      props: { cariId: 5 },
      global: { stubs: cariStubs, plugins: [ToastService, i18n] }
    })
    await flushPromises()
    expect(w.vm.baslangicBaglantilar).toEqual([{ varlikTuru: 'CARI_HESAP', varlikId: 5 }])
    await w.vm.yukleAc()
    await flushPromises()
    expect(w.vm.yukleDialog).toBe(true)
    expect(api.klasorler).toHaveBeenCalled()
    const yukle = w.findComponent({ name: 'BelgeYukleDialog' })
    expect(yukle.props('visible')).toBe(true)
    expect(yukle.props('baslangicBaglantilar')).toEqual([{ varlikTuru: 'CARI_HESAP', varlikId: 5 }])

    await w.vm.detayAc(100)
    await flushPromises()
    expect(w.vm.detayDialog).toBe(true)
    expect(w.vm.seciliBelgeId).toBe(100)
    const detay = w.findComponent({ name: 'BelgeDetayDialog' })
    expect(detay.props('belgeId')).toBe(100)
  })
})
