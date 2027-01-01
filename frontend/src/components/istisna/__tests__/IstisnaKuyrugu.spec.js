import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../../i18n.js'
import { stubs, kullanicilar, roller, ornekVaka } from './testYardimci.js'

const api = vi.hoisted(() => ({
  istisnaAPI: {
    liste: vi.fn(),
    ozet: vi.fn(),
    kullanicilar: vi.fn(),
    roller: vi.fn()
  },
  istisnaKuraliAPI: { liste: vi.fn() },
  istisnaEskalasyonAPI: { liste: vi.fn(), olustur: vi.fn(), guncelle: vi.fn(), sil: vi.fn() }
}))

vi.mock('../../../api/index.js', () => api)

import IstisnaKuyrugu from '../IstisnaKuyrugu.vue'
import AppDatePicker from '../../form/AppDatePicker.vue'

const kur = (ek = {}) =>
  mount(IstisnaKuyrugu, {
    props: { kullanicilar, roller },
    global: { plugins: [i18n], stubs },
    ...ek
  })

const sayfaYanit = (icerik, ek = {}) => ({
  data: {
    content: icerik,
    totalElements: icerik.length,
    totalPages: 1,
    number: 0,
    size: 20,
    ...ek
  }
})

describe('IstisnaKuyrugu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.istisnaAPI.ozet.mockResolvedValue({
      data: {
        acik: 5,
        geciken: 2,
        yaklasan: 1,
        kritik: 3,
        eskalasyonda: 1,
        banaAtanan: 2,
        rolumde: 4,
        dogrulamaBekleyen: 1,
        bugunKapanan: 3,
        toplam: 10
      }
    })
    api.istisnaAPI.liste.mockResolvedValue(
      sayfaYanit([
        ornekVaka(),
        ornekVaka({ id: 43, vakaNo: 'IST-2026-0043', baslik: 'İkinci vaka', durum: 'ATANDI', sorumluKullaniciId: 5, sorumluKullaniciAd: 'Ayşe Yönetici', sorumluRol: null, onem: 'KRITIK', kaynak: 'MANUEL', tekrarSayisi: 1 })
      ])
    )
    api.istisnaKuraliAPI.liste.mockResolvedValue({
      data: [{ id: 1, kod: 'NEGATIF_STOK', ad: 'Negatif Stok' }]
    })
  })

  it('KPI kartlari, ozet degerleri ve vaka satirlarini gosterir', async () => {
    const w = kur()
    await flushPromises()
    expect(api.istisnaKuraliAPI.liste).toHaveBeenCalledWith({ meta: { sessiz: true } })
    expect(w.find('[data-test="istisna-kpi-acik"]').text()).toContain('5')
    expect(w.find('[data-test="istisna-kpi-geciken"]').text()).toContain('2')
    expect(w.find('[data-test="istisna-kpi-banaAtanan"]').text()).toContain('2')
    expect(w.findAll('[data-test^="istisna-satir-"]')).toHaveLength(2)
    expect(w.text()).toContain('IST-2026-0042')
    expect(w.text()).toContain('Negatif stok tespiti')
    expect(w.text()).toContain('3 tekrar')
    expect(w.text()).toContain('Rol: FINANS')
    expect(w.text()).toContain('Ayşe Yönetici')
    expect(w.text()).toContain('Otomatik')
    expect(w.text()).toContain('Manuel')
    expect(w.find('[data-test="istisna-satir-43"]').text()).toContain('Kritik')
  })

  it('vaka satirindaki Ac butonu vaka-ac olayi yayar', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-ac-42"]').trigger('click')
    const olay = w.emitted('vaka-ac')
    expect(olay).toHaveLength(1)
    expect(olay[0][0].id).toBe(42)
  })

  it('KPI tiklamasi ilgili kapsam/onem filtresini uygular', async () => {
    const w = kur()
    await flushPromises()
    api.istisnaAPI.liste.mockClear()
    await w.find('[data-test="istisna-kpi-geciken"]').trigger('click')
    await flushPromises()
    let params = api.istisnaAPI.liste.mock.calls[0][0]
    expect(params.kapsam).toBe('geciken')
    expect(params.page).toBe(0)
    expect(params.size).toBe(20)
    expect(params.siralama).toBe('SONTARIH')

    api.istisnaAPI.liste.mockClear()
    await w.find('[data-test="istisna-kpi-kritik"]').trigger('click')
    await flushPromises()
    params = api.istisnaAPI.liste.mock.calls[0][0]
    expect(params.onem).toBe('KRITIK')
    expect(params.kapsam).toBeUndefined()
    expect(w.find('[data-test="istisna-kpi-kritik"]').attributes('aria-pressed')).toBe('true')
  })

  it('hizli kapsam sekmeleri kapsam parametresini degistirir', async () => {
    const w = kur()
    await flushPromises()
    api.istisnaAPI.liste.mockClear()
    await w.find('[data-test="istisna-kapsam-rolum"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.liste.mock.calls[0][0].kapsam).toBe('rolum')
    expect(w.find('[data-test="istisna-kapsam-rolum"]').attributes('aria-pressed')).toBe('true')
    api.istisnaAPI.liste.mockClear()
    await w.find('[data-test="istisna-kapsam-hepsi"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.liste.mock.calls[0][0].kapsam).toBeUndefined()
  })

  it('filtre alanlarini uygular ve temizler', async () => {
    const w = kur()
    await flushPromises()
    api.istisnaAPI.liste.mockClear()
    await w.find('#istisna-filtre-kategori').setValue('STOK')
    await w.find('#istisna-filtre-kural').setValue('NEGATIF_STOK')
    await w.find('#istisna-filtre-onem').setValue('YUKSEK')
    await w.find('#istisna-filtre-durum').setValue('ACIK')
    await w.find('#istisna-filtre-sorumlu').setValue('5')
    await w.find('#istisna-filtre-rol').setValue('FINANS')
    await w.find('#istisna-filtre-kaynak').setValue('OTOMATIK')
    const tarihSeciciler = w.findAllComponents(AppDatePicker)
    tarihSeciciler.find((c) => c.props('id') === 'istisna-filtre-baslangic').vm.$emit('update:modelValue', '2026-12-01')
    tarihSeciciler.find((c) => c.props('id') === 'istisna-filtre-bitis').vm.$emit('update:modelValue', '2026-12-31')
    await w.vm.$nextTick()
    await w.find('#istisna-filtre-arama').setValue('stok')
    await w.find('#istisna-filtre-siralama').setValue('TEKRAR')
    await w.find('[data-test="istisna-filtre-uygula"]').trigger('click')
    await flushPromises()
    const params = api.istisnaAPI.liste.mock.calls[0][0]
    expect(params).toMatchObject({
      page: 0,
      size: 20,
      kategori: 'STOK',
      kuralKodu: 'NEGATIF_STOK',
      onem: 'YUKSEK',
      durum: 'ACIK',
      sorumluKullaniciId: 5,
      sorumluRol: 'FINANS',
      kaynak: 'OTOMATIK',
      baslangic: '2026-12-01',
      bitis: '2026-12-31',
      q: 'stok',
      siralama: 'TEKRAR'
    })

    api.istisnaAPI.liste.mockClear()
    await w.find('[data-test="istisna-filtre-temizle"]').trigger('click')
    await flushPromises()
    const temizParams = api.istisnaAPI.liste.mock.calls[0][0]
    expect(temizParams).toEqual({ page: 0, size: 20, siralama: 'SONTARIH' })
  })

  it('sayfalama onceki/sonraki sayfa parametresini gonderir', async () => {
    api.istisnaAPI.liste.mockImplementation((params) =>
      Promise.resolve(sayfaYanit([ornekVaka()], { totalElements: 45, totalPages: 3, number: params.page }))
    )
    const w = kur()
    await flushPromises()
    const ilk = w.find('[data-test="istisna-onceki"]')
    expect(ilk.attributes('disabled')).toBeDefined()
    await w.find('[data-test="istisna-sonraki"]').trigger('click')
    await flushPromises()
    const sonCagri = api.istisnaAPI.liste.mock.calls.at(-1)[0]
    expect(sonCagri.page).toBe(1)
    expect(w.text()).toContain('Sayfa 2 / 3')
    expect(w.find('[data-test="istisna-sonraki"]').attributes('disabled')).toBeUndefined()
    await w.find('[data-test="istisna-onceki"]').trigger('click')
    await flushPromises()
    expect(api.istisnaAPI.liste.mock.calls.at(-1)[0].page).toBe(0)
  })

  it('bos durumda bilgilendirici mesaj gosterir', async () => {
    api.istisnaAPI.liste.mockResolvedValue(sayfaYanit([]))
    const w = kur()
    await flushPromises()
    expect(w.find('[data-test="istisna-bos"]').exists()).toBe(true)
    expect(w.text()).toContain('Gösterilecek istisna vakası yok.')
  })

  it('hata durumunda role=alert kutusu ve yenile butonu gosterir', async () => {
    api.istisnaAPI.liste.mockRejectedValueOnce({ response: { status: 500, data: { message: 'Sunucu patladi' } } })
    const w = kur()
    await flushPromises()
    const hata = w.find('[data-test="istisna-hata"]')
    expect(hata.exists()).toBe(true)
    expect(hata.attributes('role')).toBe('alert')
    expect(hata.text()).toContain('Sunucu patladi')
    api.istisnaAPI.liste.mockResolvedValue(sayfaYanit([ornekVaka()]))
    await hata.find('button').trigger('click')
    await flushPromises()
    expect(w.findAll('[data-test^="istisna-satir-"]')).toHaveLength(1)
  })

  it('yuklenirken iskelet, kurallar 403 olsa bile ekran calisir', async () => {
    let coz
    api.istisnaAPI.liste.mockReturnValue(new Promise((resolve) => { coz = resolve }))
    api.istisnaKuraliAPI.liste.mockRejectedValue({ response: { status: 403 } })
    const w = kur()
    await w.vm.$nextTick()
    expect(w.find('[data-test="istisna-yukleniyor"]').exists()).toBe(true)
    coz(sayfaYanit([ornekVaka()]))
    await flushPromises()
    expect(w.findAll('[data-test^="istisna-satir-"]')).toHaveLength(1)
  })

  it('disa acilan yenile metodu listeyi ve ozeti tekrar yukler', async () => {
    const w = kur()
    await flushPromises()
    api.istisnaAPI.liste.mockClear()
    api.istisnaAPI.ozet.mockClear()
    await w.vm.yenile()
    expect(api.istisnaAPI.liste).toHaveBeenCalledTimes(1)
    expect(api.istisnaAPI.ozet).toHaveBeenCalledTimes(1)
  })
})
