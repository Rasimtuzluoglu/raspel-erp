import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'
import SahaPortali from '../SahaPortali.vue'

const toastAdd = vi.hoisted(() => vi.fn())

const api = vi.hoisted(() => ({
  sahaAPI: { ozet: vi.fn(), konumGonder: vi.fn() },
  teslimatAPI: {
    teslimatlar: vi.fn(),
    teslimEt: vi.fn(),
    teslimEtSiparis: vi.fn(),
    durumGuncelle: vi.fn(),
    fotoYukle: vi.fn()
  },
  notAPI: { getAll: vi.fn(), create: vi.fn() },
  personelIzinAPI: { getAll: vi.fn(), create: vi.fn() },
  personelMasrafTalepAPI: { getKullaniciTalepleri: vi.fn(), create: vi.fn() },
  tahsilatAPI: { gir: vi.fn(), ozet: vi.fn() },
  cariHesapAPI: { search: vi.fn(), getAll: vi.fn() },
  stokAPI: { ara: vi.fn(), getAll: vi.fn() },
  kasaAPI: { getAll: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  siparisAPI: { create: vi.fn(), getAll: vi.fn(), durumGuncelle: vi.fn() },
  belgeAPI: { yukle: vi.fn() }
}))

vi.mock('../../api/index.js', () => api)

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => ({
    kullanici: { id: 9, displayName: 'Ali Sürücü', role: 'USER' }
  })
}))

vi.mock('primevue/usetoast', () => ({
  useToast: () => ({ add: toastAdd })
}))

const ozet = {
  tarih: '2026-11-17',
  teslimat: { bekleyen: 1, yolda: 1, bugunTeslimEdilen: 0, geciken: 0 },
  ziyaret: { bugun: 0, sonZiyaretTarihi: null },
  talepler: { bekleyenIzin: 0, bekleyenMasraf: 0 }
}

const teslimatlar = [
  {
    id: 5,
    faturaNumarasi: 'FTR-0005',
    teslimatAdresi: 'Kadıköy / İstanbul',
    musteriAdi: 'Yılmaz Ticaret',
    musteriTelefon: '05001112233',
    durum: 'BEKLEMEDE',
    gecikti: false
  },
  {
    id: 6,
    faturaNumarasi: 'FTR-0006',
    teslimatAdresi: 'Bostancı / İstanbul',
    musteriAdi: 'Demir Gıda',
    musteriTelefon: '05001112244',
    durum: 'YOLDA',
    gecikti: false
  }
]

const DialogStub = {
  name: 'Dialog',
  props: ['visible'],
  template: '<div v-if="visible"><slot /><slot name="footer" /></div>'
}

const AppDialogStub = {
  name: 'AppDialog',
  props: ['visible'],
  template: '<div v-if="visible"><slot /><slot name="footer" /></div>'
}

const ButtonStub = {
  name: 'Button',
  props: ['label', 'disabled', 'loading'],
  emits: ['click'],
  template: '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\')">{{ label }}</button>'
}

const DropdownStub = {
  name: 'Dropdown',
  props: ['modelValue', 'options'],
  emits: ['update:modelValue'],
  template:
    '<select :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value)">' +
    '<option v-for="(o, i) in (options || [])" :key="i" :value="o && typeof o === \'object\' ? o.value : o">{{ o && typeof o === \'object\' ? o.label : o }}</option>' +
    '</select>'
}

const ImzaPadStub = {
  name: 'ImzaPad',
  emits: ['imza-degisti'],
  template:
    '<button type="button" data-test="test-imza-ciz" @click="$emit(\'imza-degisti\', \'data:image/png;base64,IMZA\')">ciz</button>'
}

const stubs = {
  Dialog: DialogStub,
  AppDialog: AppDialogStub,
  Button: ButtonStub,
  ImzaPad: ImzaPadStub,
  Dropdown: DropdownStub,
  InputText: true,
  Textarea: true,
  Tag: true,
  Toast: true,
  GorevNotPaneli: true
}

const orijinalGeo = Object.getOwnPropertyDescriptor(navigator, 'geolocation')
let gorunurluk = 'visible'

function geoKur(overrides = {}) {
  const geo = {
    watchPosition: vi.fn(() => 77),
    clearWatch: vi.fn(),
    getCurrentPosition: vi.fn(),
    ...overrides
  }
  Object.defineProperty(navigator, 'geolocation', { configurable: true, value: geo })
  return geo
}

function gorunurlukAyarla(deger) {
  gorunurluk = deger
}

const kur = async () => {
  const wrapper = mount(SahaPortali, {
    global: { plugins: [i18n], stubs }
  })
  await flushPromises()
  await nextTick()
  return wrapper
}

let wrapper = null

beforeEach(() => {
  setActivePinia(createPinia())
  localStorage.clear()
  toastAdd.mockReset()
  Object.values(api).forEach((mod) => Object.values(mod).forEach((fn) => fn.mockReset()))
  api.sahaAPI.ozet.mockResolvedValue({ data: ozet })
  api.sahaAPI.konumGonder.mockResolvedValue({ data: { id: 1 } })
  api.teslimatAPI.teslimatlar.mockResolvedValue({ data: JSON.parse(JSON.stringify(teslimatlar)) })
  api.teslimatAPI.durumGuncelle.mockResolvedValue({ data: {} })
  api.teslimatAPI.teslimEt.mockResolvedValue({ data: {} })
  api.notAPI.getAll.mockResolvedValue({ data: { content: [] } })
  api.personelIzinAPI.getAll.mockResolvedValue({ data: { content: [] } })
  api.personelMasrafTalepAPI.getKullaniciTalepleri.mockResolvedValue({ data: [] })
  api.kasaAPI.getAll.mockResolvedValue({ data: [] })
  api.bankaAPI.getAll.mockResolvedValue({ data: [] })
  vi.spyOn(navigator, 'onLine', 'get').mockReturnValue(true)
  gorunurluk = 'visible'
  Object.defineProperty(document, 'visibilityState', {
    configurable: true,
    get: () => gorunurluk
  })
})

afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  delete document.visibilityState
  if (orijinalGeo) Object.defineProperty(navigator, 'geolocation', orijinalGeo)
  else delete navigator.geolocation
  vi.restoreAllMocks()
})

describe('SahaPortali — konum paylaşımı', () => {
  it('geolocation yoksa bir kez uyarır; teslimatlar çalışmaya devam eder', async () => {
    Object.defineProperty(navigator, 'geolocation', { configurable: true, value: undefined })
    wrapper = await kur()

    expect(toastAdd).toHaveBeenCalledTimes(1)
    expect(toastAdd.mock.calls[0][0]).toEqual(expect.objectContaining({ severity: 'warn' }))
    expect(wrapper.findAll('[data-test="saha-teslimat-karti"]')).toHaveLength(2)
  })

  it('izin reddedilirse bir kez uyarır, watchPosition tekrar denenmez ve akış kilitlenmez', async () => {
    const geo = geoKur({
      watchPosition: vi.fn((ok, hata) => {
        hata({ code: 1, message: 'PERMISSION_DENIED' })
        return 31
      })
    })
    wrapper = await kur()

    expect(geo.watchPosition).toHaveBeenCalledTimes(1)
    expect(geo.clearWatch).toHaveBeenCalledWith(31)
    expect(toastAdd).toHaveBeenCalledTimes(1)
    expect(toastAdd.mock.calls[0][0]).toEqual(expect.objectContaining({ severity: 'warn' }))
    expect(String(toastAdd.mock.calls[0][0].detail)).toContain('Konum izni verilmedi')

    // Görünürlük değişse de izin reddi sonrası yeniden izin istenmez / toast tekrarlanmaz.
    gorunurlukAyarla('hidden')
    document.dispatchEvent(new Event('visibilitychange'))
    gorunurlukAyarla('visible')
    document.dispatchEvent(new Event('visibilitychange'))
    await nextTick()
    expect(geo.watchPosition).toHaveBeenCalledTimes(1)
    expect(toastAdd).toHaveBeenCalledTimes(1)

    // Teslimat durum modalı hâlâ açılabiliyor (akış bloklanmadı).
    await wrapper.findAll('[data-test="saha-teslimat-durum"]')[0].trigger('click')
    await nextTick()
    expect(wrapper.find('[data-test="saha-teslimat-karti"]').exists()).toBe(true)
  })

  it('YOLDA teslimatı varken izleme başlar ve ilk konumu PERIYODIK olarak gönderir', async () => {
    let basarili = null
    const geo = geoKur({
      watchPosition: vi.fn((ok) => {
        basarili = ok
        return 44
      })
    })
    wrapper = await kur()

    expect(geo.watchPosition).toHaveBeenCalledTimes(1)
    expect(geo.watchPosition.mock.calls[0][2]).toEqual(
      expect.objectContaining({ enableHighAccuracy: true })
    )
    basarili({
      coords: { latitude: 41.0082, longitude: 28.9784, accuracy: 12.5, speed: 1.2, heading: 180 }
    })
    await flushPromises()

    expect(api.sahaAPI.konumGonder).toHaveBeenCalledWith({
      enlem: 41.0082,
      boylam: 28.9784,
      dogruluk: 12.5,
      hiz: 1.2,
      yon: 180,
      kaynak: 'PERIYODIK',
      teslimatId: 6
    })
  })

  it('sayfa gizlenince izlemeyi durdurur, görünür olunca YOLDA varsa yeniden başlatır', async () => {
    const geo = geoKur({ watchPosition: vi.fn(() => 55) })
    wrapper = await kur()
    expect(geo.watchPosition).toHaveBeenCalledTimes(1)

    gorunurlukAyarla('hidden')
    document.dispatchEvent(new Event('visibilitychange'))
    expect(geo.clearWatch).toHaveBeenCalledWith(55)

    gorunurlukAyarla('visible')
    document.dispatchEvent(new Event('visibilitychange'))
    expect(geo.watchPosition).toHaveBeenCalledTimes(2)
  })

  it('unmount olunca watch temizlenir ve izleyici kaldırılır', async () => {
    const geo = geoKur({ watchPosition: vi.fn(() => 66) })
    wrapper = await kur()
    expect(geo.watchPosition).toHaveBeenCalledTimes(1)

    wrapper.unmount()
    wrapper = null
    expect(geo.clearWatch).toHaveBeenCalledWith(66)

    gorunurlukAyarla('visible')
    document.dispatchEvent(new Event('visibilitychange'))
    expect(geo.watchPosition).toHaveBeenCalledTimes(1)
  })

  it('teslimat durumu YOLDA yapılınca konumu hemen PERIYODIK gönderir ve izlemeyi başlatır', async () => {
    const geo = geoKur({
      watchPosition: vi.fn(() => 88),
      getCurrentPosition: vi.fn((ok) =>
        ok({ coords: { latitude: 40.99, longitude: 29.02, accuracy: 9, speed: 0, heading: null } })
      )
    })
    wrapper = await kur()
    // Zaten YOLDA olan 6 numaralı teslimat için izleme açık.
    expect(geo.watchPosition).toHaveBeenCalledTimes(1)

    await wrapper.findAll('[data-test="saha-teslimat-durum"]')[0].trigger('click')
    await nextTick()
    await wrapper.get('select').setValue('YOLDA')
    const kaydet = wrapper.findAll('button').find((b) => b.text().trim() === 'Kaydet')
    expect(kaydet).toBeTruthy()
    await kaydet.trigger('click')
    await flushPromises()

    expect(api.teslimatAPI.durumGuncelle).toHaveBeenCalledWith(5, 'YOLDA')
    expect(api.sahaAPI.konumGonder).toHaveBeenCalledWith({
      enlem: 40.99,
      boylam: 29.02,
      dogruluk: 9,
      hiz: 0,
      kaynak: 'PERIYODIK',
      teslimatId: 5
    })
  })

  it('teslimat IPTAL edilince izlemeyi durdurur', async () => {
    const geo = geoKur({ watchPosition: vi.fn(() => 99) })
    wrapper = await kur()
    expect(geo.watchPosition).toHaveBeenCalledTimes(1)

    await wrapper.findAll('[data-test="saha-teslimat-durum"]')[0].trigger('click')
    await nextTick()
    await wrapper.get('select').setValue('IPTAL')
    const kaydet = wrapper.findAll('button').find((b) => b.text().trim() === 'Kaydet')
    await kaydet.trigger('click')
    await flushPromises()

    expect(api.teslimatAPI.durumGuncelle).toHaveBeenCalledWith(5, 'IPTAL')
    expect(geo.clearWatch).toHaveBeenCalledWith(99)
  })

  it('imzalı teslim tamamlanınca konumu TESLIMAT kaydıyla bir kez gönderir, izleme durur', async () => {
    const geo = geoKur({
      watchPosition: vi.fn(() => 100),
      getCurrentPosition: vi.fn((ok) =>
        ok({ coords: { latitude: 40.95, longitude: 29.05, accuracy: 7, speed: 0, heading: null } })
      )
    })
    wrapper = await kur()

    // İmza sheet'i 5 numaralı BEKLEMEDE teslimat için aç.
    await wrapper.get('[data-test="saha-teslimat-karti"] [data-test="saha-teslimat-imza"]').trigger('click')
    await nextTick()
    await wrapper.get('[data-test="saha-imza-ad"]').setValue('Ali Veli')
    await wrapper.get('[data-test="test-imza-ciz"]').trigger('click')
    await wrapper.get('[data-test="saha-imza-gonder"]').trigger('click')
    await flushPromises()

    expect(api.teslimatAPI.teslimEt).toHaveBeenCalledTimes(1)
    expect(api.sahaAPI.konumGonder).toHaveBeenCalledWith({
      enlem: 40.95,
      boylam: 29.05,
      dogruluk: 7,
      hiz: 0,
      kaynak: 'TESLIMAT',
      teslimatId: 5
    })
    expect(geo.clearWatch).toHaveBeenCalledWith(100)
  })

  it('teslim API hatası olsa bile konum gönderilmez ve akış bozulmaz', async () => {
    geoKur({
      watchPosition: vi.fn(() => 101),
      getCurrentPosition: vi.fn((ok) =>
        ok({ coords: { latitude: 40.95, longitude: 29.05, accuracy: 7, speed: 0, heading: null } })
      )
    })
    api.teslimatAPI.teslimEt.mockRejectedValueOnce(new Error('sunucu hatasi'))
    wrapper = await kur()

    await wrapper.get('[data-test="saha-teslimat-karti"] [data-test="saha-teslimat-imza"]').trigger('click')
    await nextTick()
    await wrapper.get('[data-test="saha-imza-ad"]').setValue('Ali Veli')
    await wrapper.get('[data-test="test-imza-ciz"]').trigger('click')
    await wrapper.get('[data-test="saha-imza-gonder"]').trigger('click')
    await flushPromises()

    expect(api.teslimatAPI.teslimEt).toHaveBeenCalledTimes(1)
    expect(api.sahaAPI.konumGonder).not.toHaveBeenCalled()
    expect(wrapper.find('[data-test="saha-imza-sheet"]').exists()).toBe(true)
  })

  it('ziyaret konumu alınınca metin korunur ve konum ZIYARET kaynağıyla sayısal gönderilir', async () => {
    api.teslimatAPI.teslimatlar.mockResolvedValue({ data: [JSON.parse(JSON.stringify(teslimatlar[0]))] })
    const geo = geoKur({
      getCurrentPosition: vi.fn((ok) =>
        ok({ coords: { latitude: 41.0123456, longitude: 29.0123456, accuracy: 15, speed: null, heading: null } })
      )
    })
    wrapper = await kur()

    await wrapper.get('[data-test="saha-sekme-ziyaret"]').trigger('click')
    await flushPromises()
    const konumAl = wrapper.findAll('button').find((b) => b.text().trim() === 'Konum Al')
    expect(konumAl).toBeTruthy()
    await konumAl.trigger('click')
    await flushPromises()

    expect(geo.getCurrentPosition).toHaveBeenCalled()
    expect(api.sahaAPI.konumGonder).toHaveBeenCalledWith({
      enlem: 41.0123456,
      boylam: 29.0123456,
      dogruluk: 15,
      kaynak: 'ZIYARET'
    })
    expect(wrapper.text()).toContain('Enlem: 41.01235')
  })
})
