import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import i18n from '../../i18n.js'
import SahaTakip from '../SahaTakip.vue'

const api = vi.hoisted(() => ({
  sahaAPI: { konumlar: vi.fn() }
}))

vi.mock('../../api/index.js', () => api)

vi.mock('../../components/saha/SahaHarita.vue', () => ({
  __esModule: true,
  default: {
    name: 'SahaHarita',
    props: ['noktalar', 'seciliId'],
    emits: ['sec'],
    template: '<div data-test="saha-harita-stub" :data-secili="seciliId ?? \'\'" />'
  }
}))

const ButtonStub = {
  name: 'Button',
  props: ['label', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="loading" @click="$emit(\'click\')">{{ label }}</button>'
}

const simdi = Date.now()

const ornekPersoneller = () => [
  {
    personelId: 1,
    adSoyad: 'Ali Veli',
    telefon: '0500 111 22 33',
    rol: 'SOFOR',
    kullaniciId: 11,
    aracPlaka: '34 ABC 123',
    sonKonum: {
      enlem: 41.0082,
      boylam: 28.9784,
      dogruluk: 10,
      hiz: 3.2,
      yon: 90,
      kaynak: 'PERIYODIK',
      teslimatId: 5,
      olusturmaTarihi: new Date(simdi - 10_000).toISOString()
    },
    aktifTeslimat: { id: 5, faturaNumarasi: 'FTR-1', durum: 'YOLDA', musteriAdi: 'Acme' }
  },
  {
    personelId: 2,
    adSoyad: 'Ayşe Kaya',
    telefon: '0500 222 33 44',
    rol: 'SAHA',
    kullaniciId: 12,
    aracPlaka: null,
    sonKonum: {
      enlem: 41.01,
      boylam: 28.98,
      hiz: 0,
      olusturmaTarihi: new Date(simdi - 20_000).toISOString()
    },
    aktifTeslimat: null
  },
  {
    personelId: 3,
    adSoyad: 'Mehmet Demir',
    telefon: '0500 333 44 55',
    rol: 'SOFOR',
    kullaniciId: 13,
    aracPlaka: '06 XYZ 99',
    sonKonum: {
      enlem: 39.9,
      boylam: 32.8,
      hiz: 5,
      olusturmaTarihi: new Date(simdi - 10 * 60_000).toISOString()
    },
    aktifTeslimat: null
  },
  {
    personelId: 4,
    adSoyad: 'Zeynep Ak',
    telefon: null,
    rol: 'SAHA',
    kullaniciId: 14,
    aracPlaka: null,
    sonKonum: null,
    aktifTeslimat: null
  }
]

const kur = async () => {
  const wrapper = mount(SahaTakip, {
    global: { plugins: [i18n], stubs: { Button: ButtonStub } }
  })
  await flushPromises()
  await nextTick()
  await flushPromises()
  return wrapper
}

let wrapper = null
let gorunurluk = 'visible'
let intervalCagrilari = []
let intervalSayac = 0
let clearIntervalSpy = null

beforeEach(() => {
  localStorage.clear()
  api.sahaAPI.konumlar.mockReset()
  api.sahaAPI.konumlar.mockResolvedValue({ data: ornekPersoneller() })
  vi.spyOn(navigator, 'onLine', 'get').mockReturnValue(true)
  gorunurluk = 'visible'
  Object.defineProperty(document, 'visibilityState', {
    configurable: true,
    get: () => gorunurluk
  })
  intervalCagrilari = []
  intervalSayac = 0
  vi.spyOn(globalThis, 'setInterval').mockImplementation((cb, ms) => {
    intervalSayac += 1
    intervalCagrilari.push({ id: intervalSayac, cb, ms })
    return intervalSayac
  })
  clearIntervalSpy = vi.spyOn(globalThis, 'clearInterval').mockImplementation(() => {})
})

afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  delete document.visibilityState
  vi.restoreAllMocks()
})

const gorunurlukDegistir = (deger) => {
  gorunurluk = deger
  document.dispatchEvent(new Event('visibilitychange'))
}

describe('SahaTakip — canlı saha haritası ekranı', () => {
  it('personel listesini, durumları ve aktif teslimatı gösterir; haritaya yalnızca konumlu noktalar gider', async () => {
    wrapper = await kur()

    expect(api.sahaAPI.konumlar).toHaveBeenCalledTimes(1)
    const kartlar = wrapper.findAll('[data-test="saha-takip-kart"]')
    expect(kartlar).toHaveLength(4)
    const durumlar = wrapper.findAll('[data-test="saha-takip-kart-durum"]').map((el) => el.text().trim())
    expect(durumlar[0]).toContain('Hareket ediyor')
    expect(durumlar[1]).toContain('Durdu')
    expect(durumlar[2]).toContain('Sinyal yok')
    expect(durumlar[3]).toContain('Konum yok')

    const metin = kartlar[0].text()
    expect(metin).toContain('Ali Veli')
    expect(metin).toContain('34 ABC 123')
    expect(metin).toContain('0500 111 22 33')
    expect(metin).toContain('FTR-1')
    expect(metin).toContain('Acme')
    expect(wrapper.find('[data-test="saha-takip-kart-teslimat"]').exists()).toBe(true)

    const harita = wrapper.findComponent({ name: 'SahaHarita' })
    expect(harita.exists()).toBe(true)
    expect(harita.props('noktalar')).toHaveLength(3)
    expect(harita.props('noktalar')[0]).toEqual(
      expect.objectContaining({
        id: 1,
        adSoyad: 'Ali Veli',
        enlem: 41.0082,
        boylam: 28.9784,
        durum: 'hareket'
      })
    )
    expect(harita.props('noktalar').some((n) => n.id === 4)).toBe(false)
  })

  it('durum filtresi ve arama birlikte çalışır; sonuç yoksa temizleme sunulur', async () => {
    wrapper = await kur()

    await wrapper.get('[data-test="saha-takip-filtre-hareket"]').trigger('click')
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(1)
    expect(wrapper.get('[data-test="saha-takip-kart"]').text()).toContain('Ali Veli')

    await wrapper.get('[data-test="saha-takip-filtre-durdu"]').trigger('click')
    expect(wrapper.get('[data-test="saha-takip-kart"]').text()).toContain('Ayşe Kaya')

    await wrapper.get('[data-test="saha-takip-filtre-sinyalYok"]').trigger('click')
    expect(wrapper.get('[data-test="saha-takip-kart"]').text()).toContain('Mehmet Demir')

    await wrapper.get('[data-test="saha-takip-filtre-konumYok"]').trigger('click')
    expect(wrapper.get('[data-test="saha-takip-kart"]').text()).toContain('Zeynep Ak')

    await wrapper.get('[data-test="saha-takip-filtre-tumu"]').trigger('click')
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(4)

    const arama = wrapper.get('[data-test="saha-takip-arama"]')
    await arama.setValue('34 abc')
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(1)
    expect(wrapper.get('[data-test="saha-takip-kart"]').text()).toContain('Ali Veli')

    await arama.setValue('xyz')
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(1)
    expect(wrapper.get('[data-test="saha-takip-kart"]').text()).toContain('Mehmet Demir')

    await arama.setValue('bulunamaz')
    expect(wrapper.find('[data-test="saha-takip-filtre-bos"]').exists()).toBe(true)
    const temizle = wrapper.findAll('button').find((b) => b.text().trim() === 'Filtreleri temizle')
    expect(temizle).toBeTruthy()
    await temizle.trigger('click')
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(4)
  })

  it('kart seçimi haritaya yansır; haritadan gelen seçim kartı seçili yapar', async () => {
    wrapper = await kur()
    const harita = wrapper.findComponent({ name: 'SahaHarita' })

    await wrapper.findAll('[data-test="saha-takip-kart"]')[1].trigger('click')
    expect(harita.props('seciliId')).toBe(2)
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')[1].attributes('aria-pressed')).toBe('true')

    harita.vm.$emit('sec', 3)
    await nextTick()
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')[2].attributes('aria-pressed')).toBe('true')
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')[1].attributes('aria-pressed')).toBe('false')
  })

  it('boş liste yönlendirici durum gösterir', async () => {
    api.sahaAPI.konumlar.mockResolvedValue({ data: [] })
    wrapper = await kur()
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(0)
    expect(wrapper.text()).toContain('Aktif saha personeli bulunamadı')
    expect(wrapper.get('[data-test="saha-takip-harita-durum"]').text()).toContain('Aktif saha personeli bulunamadı')
  })

  it('ilk yükleme sırasında yükleniyor durumu ve harita katmanı gösterilir', async () => {
    let coz
    api.sahaAPI.konumlar.mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          coz = resolve
        })
    )
    wrapper = mount(SahaTakip, {
      global: { plugins: [i18n], stubs: { Button: ButtonStub } }
    })
    await nextTick()
    await nextTick()
    expect(wrapper.find('[data-test="saha-takip-yukleniyor"]').exists()).toBe(true)
    expect(wrapper.get('[data-test="saha-takip-harita-durum"]').text()).toContain('Harita yükleniyor')
    coz({ data: ornekPersoneller() })
    await flushPromises()
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(4)
  })

  it('yükleme hatasında tekrar dene gösterir; başarılı tekrarda liste gelir', async () => {
    api.sahaAPI.konumlar.mockRejectedValueOnce(new Error('ağ hatası'))
    wrapper = await kur()
    expect(wrapper.find('[data-test="saha-takip-hata"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="saha-takip-tekrar"]').exists()).toBe(true)
    expect(wrapper.get('[data-test="saha-takip-harita-durum"]').text()).toContain('yüklenemedi')

    api.sahaAPI.konumlar.mockResolvedValueOnce({ data: ornekPersoneller() })
    await wrapper.get('[data-test="saha-takip-tekrar"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-test="saha-takip-hata"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(4)
  })

  it('yenileme hatasında eski veriyi korur ve uyarı gösterir', async () => {
    wrapper = await kur()
    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(4)

    api.sahaAPI.konumlar.mockRejectedValueOnce(new Error('ağ hatası'))
    await wrapper.get('[data-test="saha-takip-yenile"]').trigger('click')
    await flushPromises()

    expect(wrapper.findAll('[data-test="saha-takip-kart"]')).toHaveLength(4)
    expect(wrapper.find('[data-test="saha-takip-uyari"]').exists()).toBe(true)
    expect(api.sahaAPI.konumlar).toHaveBeenCalledTimes(2)
  })

  it('görünürken 12 saniyede bir yeniler; gizlenince durur, görünür olunca hemen yeniler', async () => {
    wrapper = await kur()
    expect(api.sahaAPI.konumlar).toHaveBeenCalledTimes(1)
    const yenileme = intervalCagrilari.find((i) => i.ms === 12000)
    expect(yenileme).toBeTruthy()
    expect(intervalCagrilari.some((i) => i.ms === 20000)).toBe(true)

    yenileme.cb()
    await flushPromises()
    expect(api.sahaAPI.konumlar).toHaveBeenCalledTimes(2)

    gorunurlukDegistir('hidden')
    expect(clearIntervalSpy).toHaveBeenCalled()
    const gizliSonrasiCagri = api.sahaAPI.konumlar.mock.calls.length
    expect(gizliSonrasiCagri).toBe(2)

    const oncekiIntervalSayisi = intervalCagrilari.length
    gorunurlukDegistir('visible')
    await flushPromises()
    expect(api.sahaAPI.konumlar).toHaveBeenCalledTimes(3)
    expect(intervalCagrilari.length).toBeGreaterThan(oncekiIntervalSayisi)
    expect(intervalCagrilari.filter((i) => i.ms === 12000).length).toBe(2)

    wrapper.unmount()
    wrapper = null
    gorunurlukDegistir('visible')
    await flushPromises()
    expect(api.sahaAPI.konumlar).toHaveBeenCalledTimes(3)
  })
})
