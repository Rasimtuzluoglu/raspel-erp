import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../../i18n.js'
import { stubs, authKur, roller, ornekKural } from './testYardimci.js'

const api = vi.hoisted(() => ({
  istisnaKuraliAPI: { liste: vi.fn(), guncelle: vi.fn() },
  istisnaEskalasyonAPI: { liste: vi.fn() }
}))
const toastMocks = vi.hoisted(() => ({
  basarili: vi.fn(),
  hata: vi.fn(),
  uyari: vi.fn(),
  bilgi: vi.fn()
}))

vi.mock('../../../api/index.js', () => api)
vi.mock('../../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toastMocks
}))

import IstisnaKurallari from '../IstisnaKurallari.vue'

const kur = (yetki = { role: 'ADMIN' }, ek = {}) => {
  authKur(yetki)
  return mount(IstisnaKurallari, {
    props: { roller },
    global: { plugins: [i18n], stubs },
    ...ek
  })
}

describe('IstisnaKurallari', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.istisnaKuraliAPI.liste.mockResolvedValue({ data: [ornekKural()] })
    api.istisnaKuraliAPI.guncelle.mockResolvedValue({ data: ornekKural() })
    api.istisnaEskalasyonAPI.liste.mockResolvedValue({
      data: [
        { id: 10, ad: 'Standart' },
        { id: 11, ad: 'Siki' }
      ]
    })
  })

  it('kurallari kart olarak gosterir, durum ve adim bilgisini yazar', async () => {
    const w = kur()
    await flushPromises()
    const kart = w.find('[data-test="istisna-kural-1"]')
    expect(kart.exists()).toBe(true)
    expect(kart.text()).toContain('Sipariş hazırlık gecikmesi')
    expect(kart.text()).toContain('SIPARIS_HAZIRLIK_GECIKMESI')
    expect(kart.text()).toContain('Sipariş')
    expect(kart.text()).toContain('Yüksek')
    expect(kart.text()).toContain('240 dk')
    expect(kart.text()).toContain('Standart')
    expect(kart.text()).toContain('Otomatik kapat')
    expect(kart.text()).toContain('Aktif')
    expect(w.find('[data-test="istisna-kural-toggle-1"]').attributes('disabled')).toBeUndefined()
    expect(w.find('[data-test="istisna-kural-duzenle-1"]').exists()).toBe(true)
  })

  it('403 durumunda bolumu gizler ve erisim-yok olayi yayar', async () => {
    api.istisnaKuraliAPI.liste.mockRejectedValue({ response: { status: 403 } })
    const w = kur()
    await flushPromises()
    expect(w.emitted('erisim-yok')).toHaveLength(1)
    expect(w.find('.ist-icerik').exists()).toBe(false)
  })

  it('diger hata durumunda hata kutusu ve yenile gosterir', async () => {
    api.istisnaKuraliAPI.liste.mockRejectedValueOnce({
      response: { status: 500, data: { message: 'Kural servisi kapali' } }
    })
    const w = kur()
    await flushPromises()
    const kutu = w.find('[data-test="istisna-kural-hata"]')
    expect(kutu.exists()).toBe(true)
    expect(kutu.text()).toContain('Kural servisi kapali')
    await kutu.find('button').trigger('click')
    await flushPromises()
    expect(api.istisnaKuraliAPI.liste).toHaveBeenCalledTimes(2)
    expect(w.find('[data-test="istisna-kural-1"]').exists()).toBe(true)
  })

  it('bos kural listesinde bos durum gosterir', async () => {
    api.istisnaKuraliAPI.liste.mockResolvedValue({ data: [] })
    const w = kur()
    await flushPromises()
    expect(w.find('[data-test="istisna-kural-bos"]').exists()).toBe(true)
  })

  it('ISTISNA_READ kullanicisi salt okunur gorur', async () => {
    const w = kur({ role: 'USER', yetkiler: ['ISTISNA_READ'] })
    await flushPromises()
    expect(w.find('[data-test="istisna-kural-duzenle-1"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-kural-toggle-1"]').attributes('disabled')).toBeDefined()
  })

  it('aktif/pasif anahtari PUT gonderir ve 403 hatasini toast gosterir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-kural-toggle-1"]').trigger('click')
    await flushPromises()
    expect(api.istisnaKuraliAPI.guncelle).toHaveBeenCalledWith(1, { aktif: false })
    expect(toastMocks.basarili).toHaveBeenCalledWith('Kural durumu güncellendi.')

    api.istisnaKuraliAPI.guncelle.mockRejectedValueOnce({ response: { status: 403 } })
    await w.find('[data-test="istisna-kural-toggle-1"]').trigger('click')
    await flushPromises()
    expect(toastMocks.hata).toHaveBeenCalledWith('Bu işlem için yetkiniz yok.')
  })

  it('duzenleme dialogu kosul alanlarini, bilinmeyen anahtari ve adim editörünü yonetir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-kural-duzenle-1"]').trigger('click')
    expect(w.find('.dialog-stub').exists()).toBe(true)
    expect(w.find('#istisna-kural-ad').element.value).toBe('Sipariş hazırlık gecikmesi')
    expect(w.find('#istisna-kural-kosul-hazirlikSaat').element.value).toBe('24')
    expect(w.find('#istisna-kural-kosul-kapsamTur').element.value).toBe('SATIS')
    expect(w.find('.dialog-stub').text()).toContain('ozelAlan')

    await w.find('#istisna-kural-ad').setValue('Yeni kural adi')
    await w.find('#istisna-kural-varsayilan-onem').setValue('DUSUK')
    await w.find('#istisna-kural-sla').setValue('60')
    await w.find('#istisna-kural-ilk-rol').setValue('FINANS')
    await w.find('#istisna-kural-politika').setValue('11')
    await w.find('#istisna-kural-tekrar-birlestir').setValue(true)
    await w.find('#istisna-kural-kosul-hazirlikSaat').setValue('12')
    await w.find('#istisna-kural-kosul-kapsamTur').setValue('ALIS')

    await w.find('[data-test="istisna-kural-adim-ekle"]').trigger('click')
    const satirlar = w.findAll('.ist-adim-satiri')
    expect(satirlar).toHaveLength(2)
    await satirlar[1].findAll('input.input-stub')[0].setValue('Yeni adim')
    await satirlar[1].find('input[type="checkbox"]').setValue(true)

    await w.find('[data-test="istisna-kural-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.istisnaKuraliAPI.guncelle).toHaveBeenCalledTimes(1)
    const [id, govde] = api.istisnaKuraliAPI.guncelle.mock.calls[0]
    expect(id).toBe(1)
    expect(govde).toMatchObject({
      ad: 'Yeni kural adi',
      aciklama: 'Hazırlık süresi geçen siparişler',
      varsayilanOnem: 'DUSUK',
      slaDakika: 60,
      ilkSorumluRol: 'FINANS',
      eskalasyonPolitikasiId: 11,
      otomatikKapat: true,
      tekrarBirlestir: true,
      kosul: { hazirlikSaat: 12, kapsamTur: 'ALIS', ozelAlan: 'koru' }
    })
    expect(govde.adimlar).toEqual([
      { baslik: 'Siparişi hazırla', aciklama: 'Kontrol et', zorunlu: true },
      { baslik: 'Yeni adim', aciklama: undefined, zorunlu: true }
    ])
    expect(toastMocks.basarili).toHaveBeenCalledWith('Kural güncellendi.')
    expect(w.find('.dialog-stub').exists()).toBe(false)
  })

  it('duzenlemede ad bos ise ve adim basliksiz ise kaydetmez', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-kural-duzenle-1"]').trigger('click')
    await w.find('#istisna-kural-ad').setValue('   ')
    await w.find('[data-test="istisna-kural-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Kural adı zorunludur.')
    expect(api.istisnaKuraliAPI.guncelle).not.toHaveBeenCalled()

    await w.find('#istisna-kural-ad').setValue('Gecerli')
    await w.find('[data-test="istisna-kural-adim-ekle"]').trigger('click')
    const satirlar = w.findAll('.ist-adim-satiri')
    await satirlar[1].findAll('input.input-stub')[1].setValue('Aciklama var')
    await w.find('[data-test="istisna-kural-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Adım başlığı zorunludur.')
    expect(api.istisnaKuraliAPI.guncelle).not.toHaveBeenCalled()
  })

  it('kaydetme hatasini toast gosterir', async () => {
    api.istisnaKuraliAPI.guncelle.mockRejectedValueOnce({
      response: { status: 400, data: { message: 'Gecersiz kural' } }
    })
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-kural-duzenle-1"]').trigger('click')
    await w.find('[data-test="istisna-kural-kaydet"]').trigger('click')
    await flushPromises()
    expect(toastMocks.hata).toHaveBeenCalledWith('Gecersiz kural')
  })
})
