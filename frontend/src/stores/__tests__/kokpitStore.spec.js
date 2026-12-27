import { setActivePinia, createPinia } from 'pinia'
import { useKokpitStore, KOKPIT_BOLUMLERI } from '../kokpitStore.js'
import { dashboardAPI } from '../../api/index.js'
import { vi, describe, it, expect, beforeEach } from 'vitest'

vi.mock('../../api/index.js', () => ({
  dashboardAPI: {
    kokpit: vi.fn(),
    tercihGetir: vi.fn(),
    tercihKaydet: vi.fn(),
    akis: vi.fn(),
    gorevler: vi.fn(),
    grafikler: vi.fn()
  }
}))

describe('kokpitStore', () => {
  let store

  beforeEach(() => {
    setActivePinia(createPinia())
    sessionStorage.clear()
    store = useKokpitStore()
    vi.clearAllMocks()
  })

  it('varsayilanBolumlerKurali', () => {
    expect(store.donem).toBe('BU_AY')
    expect(store.gorunurBolumler).toEqual(KOKPIT_BOLUMLERI)
    expect(store.yukleniyor).toBe(false)
    expect(store.hata).toBeNull()
  })

  it('kaydedilen snapshot farkli kullanici veya sirket icin okunmaz', async () => {
    const veri = { ozet: [{ anahtar: 'netNakit', deger: 100 }] }
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })
    await store.getKokpit('BU_AY')
    expect(sessionStorage.length).toBeGreaterThan(0)

    // Yeni store ayni kullaniciyla onceki saniyede gosterir.
    setActivePinia(createPinia())
    const yeni = useKokpitStore()
    dashboardAPI.kokpit.mockResolvedValue({ data: { ozet: [{ anahtar: 'netNakit', deger: 200 }] } })
    await yeni.getKokpit('BU_AY')
    expect(yeni.kokpit.ozet[0].deger).toBe(200)
  })

  it('kokpitApiDonemleCagirir', async () => {
    const veri = { ozet: [{ anahtar: 'netNakit' }] }
    dashboardAPI.kokpit.mockResolvedValue({ data: veri })

    const sonuc = await store.getKokpit('GECEN_AY')

    expect(dashboardAPI.kokpit).toHaveBeenCalledWith({ donem: 'GECEN_AY' })
    expect(store.kokpit).toEqual(veri)
    expect(sonuc).toEqual(veri)
    expect(store.sonGuncelleme).toBeInstanceOf(Date)
    expect(store.yukleniyor).toBe(false)
  })

  it('donemDegistirYeniIstekAtar', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: { ozet: [] } })

    await store.donemDegistir('BU_YIL')

    expect(store.donem).toBe('BU_YIL')
    expect(dashboardAPI.kokpit).toHaveBeenCalledWith({ donem: 'BU_YIL' })
  })

  it('apiHatasiHataMesajiBirakir', async () => {
    dashboardAPI.kokpit.mockResolvedValueOnce({ data: { ozet: [{ anahtar: 'netNakit' }] } })
    await store.getKokpit('BU_AY')
    const onceki = store.kokpit

    dashboardAPI.kokpit.mockRejectedValueOnce(new Error('API down'))
    await store.getKokpit('GECEN_AY')

    expect(store.hata).toBe('API down')
    expect(store.kokpit).toEqual(onceki)
    expect(store.yukleniyor).toBe(false)
  })

  it('bolumGorunurlukDegistirTercihiGunceller', async () => {
    dashboardAPI.tercihKaydet.mockResolvedValue({ data: { duzen: {} } })

    store.bolumGorunurlukDegistir('karMarj', false)
    expect(store.gorunurBolumler).not.toContain('karMarj')

    await store.tercihKaydet()

    expect(dashboardAPI.tercihKaydet).toHaveBeenCalledWith({
      duzen: {
        bolumSirasi: ['nakit', 'alacakVerecek', 'faturaSiparis'],
        gorunurBolumler: ['nakit', 'alacakVerecek', 'faturaSiparis']
      }
    })
  })

  it('enAzBirBolumKalmali', () => {
    store.bolumGorunurlukDegistir('nakit', false)
    store.bolumGorunurlukDegistir('alacakVerecek', false)
    store.bolumGorunurlukDegistir('faturaSiparis', false)
    expect(store.gorunurBolumler).toEqual(['karMarj'])

    store.bolumGorunurlukDegistir('karMarj', false)
    expect(store.gorunurBolumler).toEqual(['karMarj'])
  })

  it('tercihYukleKayitliSirayiGeriYukler', async () => {
    dashboardAPI.tercihGetir.mockResolvedValue({
      data: { duzen: { bolumSirasi: ['faturaSiparis', 'nakit', 'gecersiz'] } }
    })

    await store.tercihYukle()

    expect(store.gorunurBolumler).toEqual(['faturaSiparis', 'nakit'])
    expect(store.tercihYukleniyor).toBe(false)
  })

  it('tercihYukleKayitYoksaVarsayilanaDoner', async () => {
    dashboardAPI.tercihGetir.mockResolvedValue({ data: { duzen: null } })

    await store.tercihYukle()

    expect(store.gorunurBolumler).toEqual(KOKPIT_BOLUMLERI)
  })

  it('tercihiSifirlaVarsayilanDuzeneDoner', async () => {
    dashboardAPI.tercihKaydet.mockResolvedValue({ data: { duzen: {} } })
    store.bolumGorunurlukDegistir('nakit', false)

    await store.tercihiSifirla()

    expect(store.gorunurBolumler).toEqual(KOKPIT_BOLUMLERI)
    expect(dashboardAPI.tercihKaydet).toHaveBeenCalledWith({
      duzen: {
        bolumSirasi: KOKPIT_BOLUMLERI,
        gorunurBolumler: KOKPIT_BOLUMLERI
      }
    })
  })

  it('akisYukleLimitGonderirVeListeyiSinirlar', async () => {
    const olaylar = Array.from({ length: 12 }, (_, i) => ({ tur: 'FATURA', baslik: `F-${i}` }))
    dashboardAPI.akis.mockResolvedValue({ data: olaylar })

    const sonuc = await store.akisYukle(8)

    expect(dashboardAPI.akis).toHaveBeenCalledWith({ limit: 8 })
    expect(store.akis).toHaveLength(8)
    expect(sonuc).toHaveLength(8)
    expect(store.akisYukleniyor).toBe(false)
    expect(store.akisHata).toBeNull()
  })

  it('akisYukleLimitUstSiniriUygular', async () => {
    dashboardAPI.akis.mockResolvedValue({ data: [] })

    await store.akisYukle(500)
    expect(dashboardAPI.akis).toHaveBeenLastCalledWith({ limit: 50 })

    await store.akisYukle(-5)
    expect(dashboardAPI.akis).toHaveBeenLastCalledWith({ limit: 1 })
  })

  it('akisHatasiKokpitiBozmaz', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: { ozet: [{ anahtar: 'ciro' }] } })
    await store.getKokpit('BU_AY')
    dashboardAPI.akis.mockRejectedValueOnce(new Error('akis kapali'))

    await store.akisYukle(8)

    expect(store.akis).toEqual([])
    expect(store.akisHata).toBe('akis kapali')
    expect(store.akisYukleniyor).toBe(false)
    // Kokpit verisi korunur.
    expect(store.kokpit.ozet).toHaveLength(1)
    expect(store.hata).toBeNull()
  })

  it('gorevlerYukleListeyiDoldurur', async () => {
    dashboardAPI.gorevler.mockResolvedValue({
      data: [
        { tur: 'ONAY_IZIN', adet: 2, oncelik: 90, route: '/onaylar?tur=IZIN' },
        { tur: 'KRITIK_STOK', adet: 0, oncelik: 70, route: '/stoklar?kritik=1' }
      ]
    })

    const sonuc = await store.gorevlerYukle()

    expect(dashboardAPI.gorevler).toHaveBeenCalled()
    expect(store.gorevler).toHaveLength(2)
    expect(sonuc).toHaveLength(2)
    expect(store.gorevlerHata).toBeNull()
    expect(store.gorevlerYukleniyor).toBe(false)
  })

  it('gorevlerHatasiAkisiBozmaz', async () => {
    dashboardAPI.gorevler.mockRejectedValueOnce(new Error('gorevler yok'))

    await store.gorevlerYukle()

    expect(store.gorevler).toEqual([])
    expect(store.gorevlerHata).toBe('gorevler yok')
    expect(store.gorevlerYukleniyor).toBe(false)
  })

  it('grafiklerYukleVeriyiDoldurur', async () => {
    const veri = { kategoriSatislari: [{ kategori: 'Gıda', tutar: 100 }], aylikGelirGider: [] }
    dashboardAPI.grafikler.mockResolvedValue({ data: veri })

    const sonuc = await store.grafiklerYukle()

    expect(dashboardAPI.grafikler).toHaveBeenCalledWith({ donem: 'BU_AY' })
    expect(store.grafikler).toEqual(veri)
    expect(sonuc).toEqual(veri)
    expect(store.grafiklerYukleniyor).toBe(false)
    expect(store.grafiklerHata).toBeNull()
  })

  it('grafiklerYukle verilen donemi grafik ucuna gonderir', async () => {
    dashboardAPI.grafikler.mockResolvedValue({ data: { kategoriSatislari: [] } })

    await store.grafiklerYukle('GECEN_AY')

    expect(dashboardAPI.grafikler).toHaveBeenCalledWith({ donem: 'GECEN_AY' })
  })

  it('donemDegistir grafikler yuklendiyse yeni donemle tazeler', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: { ozet: [] } })
    dashboardAPI.grafikler.mockResolvedValueOnce({ data: { kategoriSatislari: [{ kategori: 'Eski', tutar: 1 }] } })
    await store.getKokpit('BU_AY')
    await store.grafiklerYukle('BU_AY')

    dashboardAPI.grafikler.mockClear()
    dashboardAPI.grafikler.mockResolvedValueOnce({ data: { kategoriSatislari: [{ kategori: 'Yeni', tutar: 2 }] } })
    await store.donemDegistir('GECEN_AY')

    expect(dashboardAPI.kokpit).toHaveBeenLastCalledWith({ donem: 'GECEN_AY' })
    expect(dashboardAPI.grafikler).toHaveBeenCalledWith({ donem: 'GECEN_AY' })
    expect(store.grafikler.kategoriSatislari[0].kategori).toBe('Yeni')
  })

  it('donemDegistir grafikler hic yuklenmediyse grafik istegi atmaz', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: { ozet: [] } })

    await store.donemDegistir('BU_YIL')

    expect(dashboardAPI.grafikler).not.toHaveBeenCalled()
  })

  it('donemDegistir sirasinda eski grafik verisi hemen temizlenir', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: { ozet: [] } })
    dashboardAPI.grafikler.mockResolvedValueOnce({ data: { kategoriSatislari: [{ kategori: 'Eski', tutar: 1 }] } })
    await store.grafiklerYukle('BU_AY')

    let cozGrafik
    dashboardAPI.grafikler.mockImplementationOnce(() => new Promise((resolve) => { cozGrafik = resolve }))
    const istek = store.donemDegistir('GECEN_AY')
    await Promise.resolve()
    await Promise.resolve()

    // Yeni donem yuklenirken iskelet gorunur; eski donem verisi yeni etiketle kalmaz.
    expect(store.grafikler).toBeNull()
    expect(store.grafiklerYukleniyor).toBe(true)
    expect(dashboardAPI.grafikler).toHaveBeenLastCalledWith({ donem: 'GECEN_AY' })

    cozGrafik({ data: { kategoriSatislari: [] } })
    await istek
    expect(store.grafiklerYukleniyor).toBe(false)
    expect(store.grafikler).toEqual({ kategoriSatislari: [] })
  })

  it('ust uste binen grafik isteklerinde eski yanit yeni veriyi ezmez', async () => {
    let eskiCoz
    let yeniCoz
    dashboardAPI.grafikler
      .mockImplementationOnce(() => new Promise((resolve) => { eskiCoz = resolve }))
      .mockImplementationOnce(() => new Promise((resolve) => { yeniCoz = resolve }))

    const eskiIstek = store.grafiklerYukle('BU_AY')
    const yeniIstek = store.grafiklerYukle('GECEN_AY')

    yeniCoz({ data: { donem: 'GECEN_AY' } })
    await yeniIstek
    eskiCoz({ data: { donem: 'BU_AY' } })
    await eskiIstek

    expect(store.grafikler).toEqual({ donem: 'GECEN_AY' })
    expect(store.grafiklerYukleniyor).toBe(false)
  })

  it('grafiklerHatasiKayitliVeriyiVeKokpitiBozmaz', async () => {
    dashboardAPI.kokpit.mockResolvedValue({ data: { ozet: [] } })
    await store.getKokpit('BU_AY')
    const onceki = { kategoriSatislari: [{ kategori: 'Gıda', tutar: 100 }] }
    dashboardAPI.grafikler.mockResolvedValueOnce({ data: onceki })
    await store.grafiklerYukle()

    dashboardAPI.grafikler.mockRejectedValueOnce(new Error('grafik yok'))
    await store.grafiklerYukle()

    expect(store.grafiklerHata).toBe('grafik yok')
    expect(store.grafikler).toEqual(onceki)
    expect(store.grafiklerYukleniyor).toBe(false)
    expect(store.hata).toBeNull()
  })
})
