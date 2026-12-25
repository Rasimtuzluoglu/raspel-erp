import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../../i18n.js'
import { stubs, authKur, kullanicilar, roller, ornekPolitika } from './testYardimci.js'

const api = vi.hoisted(() => ({
  istisnaEskalasyonAPI: {
    liste: vi.fn(),
    olustur: vi.fn(),
    guncelle: vi.fn(),
    sil: vi.fn()
  }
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

import IstisnaEskalasyon from '../IstisnaEskalasyon.vue'

const kur = (yetki = { role: 'ADMIN' }) => {
  authKur(yetki)
  return mount(IstisnaEskalasyon, {
    props: { kullanicilar, roller },
    global: { plugins: [i18n], stubs }
  })
}

const ikinciPolitika = () =>
  ornekPolitika({
    id: 11,
    ad: 'Siki Politika',
    varsayilan: false,
    aciklama: 'Ikinci',
    seviyeler: [
      { id: 502, seviye: 1, tetikTipi: 'GECIKME_DAKIKA', tetikDeger: 60, hedefTip: 'ADMIN', onemYukselt: false, bildirimKanali: 'PUSH' },
      { id: 503, seviye: 2, tetikTipi: 'SURE_YUZDE', tetikDeger: 100, hedefTip: 'ROL', hedefRol: 'USER', onemYukselt: true, bildirimKanali: 'TUMU' }
    ]
  })

describe('IstisnaEskalasyon', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.istisnaEskalasyonAPI.liste.mockResolvedValue({ data: [ornekPolitika(), ikinciPolitika()] })
    api.istisnaEskalasyonAPI.olustur.mockResolvedValue({ data: { id: 12 } })
    api.istisnaEskalasyonAPI.guncelle.mockResolvedValue({ data: {} })
    api.istisnaEskalasyonAPI.sil.mockResolvedValue({ data: {} })
  })

  it('ADMIN politikaları listeler; varsayılan politikada sil butonu yoktur', async () => {
    const w = kur()
    await flushPromises()
    expect(api.istisnaEskalasyonAPI.liste).toHaveBeenCalled()
    const varsayilan = w.find('[data-test="istisna-eskalasyon-10"]')
    expect(varsayilan.text()).toContain('Standart')
    expect(varsayilan.text()).toContain('Varsayılan')
    expect(varsayilan.text()).toContain('1 seviye')
    expect(w.find('[data-test="istisna-eskalasyon-sil-10"]').exists()).toBe(false)
    expect(w.find('[data-test="istisna-eskalasyon-sil-11"]').exists()).toBe(true)
    const ikinci = w.find('[data-test="istisna-eskalasyon-11"]')
    expect(ikinci.text()).toContain('2 seviye')
    expect(ikinci.text()).toContain('Gecikme (dakika) (60)')
    expect(w.find('[data-test="istisna-eskalasyon-duzenle-10"]').exists()).toBe(true)
  })

  it('yetkisiz kullanici icin uyari gosterir ve API cagirmaz', async () => {
    const w = kur({ role: 'USER', yetkiler: ['ISTISNA_READ'] })
    await flushPromises()
    expect(w.find('[data-test="istisna-eskalasyon-yetki"]').exists()).toBe(true)
    expect(w.text()).toContain('yönetici yetkisi')
    expect(api.istisnaEskalasyonAPI.liste).not.toHaveBeenCalled()
  })

  it('hata ve bos durumlari gosterir', async () => {
    api.istisnaEskalasyonAPI.liste.mockRejectedValueOnce({
      response: { data: { message: 'Politika servisi hatasi' } }
    })
    const w = kur()
    await flushPromises()
    expect(w.find('[data-test="istisna-eskalasyon-hata"]').text()).toContain('Politika servisi hatasi')
    api.istisnaEskalasyonAPI.liste.mockResolvedValue({ data: [] })
    await w.find('[data-test="istisna-eskalasyon-hata"] button').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="istisna-eskalasyon-bos"]').exists()).toBe(true)
  })

  it('yeni politika olustururken seviye id gondermez ve KULLANICI hedefini zorunlu tutar', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-eskalasyon-yeni"]').trigger('click')
    expect(w.findAll('.ist-esk-seviye')).toHaveLength(1)
    await w.find('#istisna-eskalasyon-ad').setValue('Yeni politika')
    await w.find('#istisna-esk-seviye-0').setValue('2')
    await w.find('#istisna-esk-tetik-tipi-0').setValue('GECIKME_DAKIKA')
    await w.find('#istisna-esk-tetik-deger-0').setValue('75')
    await w.find('#istisna-esk-hedef-tip-0').setValue('KULLANICI')
    await w.vm.$nextTick()
    expect(w.find('#istisna-esk-hedef-kullanici-0').exists()).toBe(true)
    await w.find('[data-test="istisna-eskalasyon-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('KULLANICI hedefi için kullanıcı seçin.')
    expect(api.istisnaEskalasyonAPI.olustur).not.toHaveBeenCalled()

    await w.find('#istisna-esk-hedef-kullanici-0').setValue('5')
    await w.find('#istisna-esk-kanal-0').setValue('EPOSTA')
    await w.find('#istisna-esk-onem-0').setValue(true)
    await w.find('#istisna-esk-aciklama-0').setValue(' Gecikme uyarisi ')
    await w.find('[data-test="istisna-eskalasyon-kaydet"]').trigger('click')
    await flushPromises()
    const govde = api.istisnaEskalasyonAPI.olustur.mock.calls[0][0]
    expect(govde).toEqual({
      ad: 'Yeni politika',
      aciklama: '',
      varsayilan: false,
      aktif: true,
      seviyeler: [
        {
          seviye: 2,
          tetikTipi: 'GECIKME_DAKIKA',
          tetikDeger: 75,
          hedefTip: 'KULLANICI',
          hedefKullaniciId: 5,
          hedefRol: null,
          onemYukselt: true,
          bildirimKanali: 'EPOSTA',
          aciklama: 'Gecikme uyarisi'
        }
      ]
    })
    expect(govde.seviyeler[0]).not.toHaveProperty('id')
    expect(toastMocks.basarili).toHaveBeenCalledWith('Politika kaydedildi.')
  })

  it('ROL hedefi rol secimini zorunlu tutar', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-eskalasyon-yeni"]').trigger('click')
    await w.find('#istisna-eskalasyon-ad').setValue('Rol politikasi')
    await w.find('#istisna-esk-hedef-tip-0').setValue('ROL')
    await w.vm.$nextTick()
    await w.find('[data-test="istisna-eskalasyon-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('ROL hedefi için rol seçin.')
    await w.find('#istisna-esk-hedef-rol-0').setValue('FINANS')
    await w.find('[data-test="istisna-eskalasyon-kaydet"]').trigger('click')
    await flushPromises()
    const seviye = api.istisnaEskalasyonAPI.olustur.mock.calls[0][0].seviyeler[0]
    expect(seviye.hedefTip).toBe('ROL')
    expect(seviye.hedefRol).toBe('FINANS')
    expect(seviye.hedefKullaniciId).toBeNull()
  })

  it('ad ve en az bir seviye dogrulamasi yapar, seviye ekleyip silebilir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-eskalasyon-yeni"]').trigger('click')
    await w.find('[data-test="istisna-eskalasyon-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('Politika adı zorunludur.')
    await w.find('#istisna-eskalasyon-ad').setValue('P')
    await w.find('.ist-esk-seviye-ust .btn-stub').trigger('click')
    expect(w.findAll('.ist-esk-seviye')).toHaveLength(0)
    await w.find('[data-test="istisna-eskalasyon-kaydet"]').trigger('click')
    expect(toastMocks.uyari).toHaveBeenCalledWith('En az bir seviye ekleyin.')
    await w.find('[data-test="istisna-eskalasyon-seviye-ekle"]').trigger('click')
    expect(w.findAll('.ist-esk-seviye')).toHaveLength(1)
  })

  it('mevcut politikayi duzenlerken id alanlarini gondermeden PUT yapar', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-eskalasyon-duzenle-10"]').trigger('click')
    expect(w.find('#istisna-eskalasyon-ad').element.value).toBe('Standart')
    expect(w.find('#istisna-esk-seviye-0').element.value).toBe('1')
    expect(w.find('#istisna-esk-tetik-tipi-0').element.value).toBe('SURE_YUZDE')
    await w.find('#istisna-eskalasyon-ad').setValue('Standart Guncel')
    await w.find('[data-test="istisna-eskalasyon-kaydet"]').trigger('click')
    await flushPromises()
    const [id, govde] = api.istisnaEskalasyonAPI.guncelle.mock.calls[0]
    expect(id).toBe(10)
    expect(govde.ad).toBe('Standart Guncel')
    expect(govde.varsayilan).toBe(true)
    expect(govde.seviyeler).toHaveLength(1)
    expect(govde.seviyeler[0]).not.toHaveProperty('id')
    expect(govde.seviyeler[0]).toMatchObject({
      seviye: 1,
      tetikTipi: 'SURE_YUZDE',
      tetikDeger: 50,
      hedefTip: 'SORUMLU',
      bildirimKanali: 'UYGULAMA'
    })
  })

  it('silme onayi ister ve backend hatasini toast gosterir', async () => {
    const w = kur()
    await flushPromises()
    await w.find('[data-test="istisna-eskalasyon-sil-11"]').trigger('click')
    expect(w.find('.dialog-stub').text()).toContain('Siki Politika')
    await w.find('[data-test="istisna-eskalasyon-sil-onay"]').trigger('click')
    await flushPromises()
    expect(api.istisnaEskalasyonAPI.sil).toHaveBeenCalledWith(11)
    expect(toastMocks.basarili).toHaveBeenCalledWith('Politika silindi.')

    api.istisnaEskalasyonAPI.sil.mockRejectedValueOnce({
      response: { status: 400, data: { message: 'Politika bir kural tarafindan kullaniliyor' } }
    })
    await w.find('[data-test="istisna-eskalasyon-sil-11"]').trigger('click')
    await w.find('[data-test="istisna-eskalasyon-sil-onay"]').trigger('click')
    await flushPromises()
    expect(toastMocks.hata).toHaveBeenCalledWith('Politika bir kural tarafindan kullaniliyor')
  })
})
