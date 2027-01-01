import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { nextTick } from 'vue'
import i18n from '../../i18n.js'
import KokpitYaklasanlar from '../dashboard/kokpit/KokpitYaklasanlar.vue'
import { ajandaAPI } from '../../api/index.js'
import { useKokpitStore } from '../../stores/kokpitStore.js'

const { durum } = vi.hoisted(() => ({ durum: { store: null } }))

vi.mock('../../api/index.js', () => ({
  ajandaAPI: {
    yaklasan: vi.fn()
  }
}))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => durum.store
}))

const RouterLinkStub = {
  props: ['to'],
  template: '<a :data-to="typeof to === \'string\' ? to : JSON.stringify(to)"><slot /></a>'
}

const storeKur = ({ role = 'ADMIN', admin = true, driver = false, perms = [] } = {}) => {
  durum.store = {
    kullanici: { id: 1, role },
    isAdmin: admin,
    isSaha: false,
    isDriver: driver,
    yetkiler: perms,
    hasPermission: (kod) => admin || perms.includes(kod)
  }
}

const mountEdilenler = []

const mountKart = () => {
  const wrapper = mount(KokpitYaklasanlar, {
    global: {
      plugins: [i18n],
      stubs: { 'router-link': RouterLinkStub }
    }
  })
  mountEdilenler.push(wrapper)
  return wrapper
}

const gun = (fark = 0) => {
  const simdi = new Date()
  const d = new Date(simdi.getFullYear(), simdi.getMonth(), simdi.getDate() + fark)
  const ay = String(d.getMonth() + 1).padStart(2, '0')
  const gunNo = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${ay}-${gunNo}`
}

const olay = (gunFarki, baslik, ek = {}) => ({
  tarih: gun(gunFarki),
  tip: 'VADE',
  baslik,
  aciklama: null,
  kaynakId: Math.round(Math.random() * 1000),
  kaynakTip: 'FATURA',
  kaynakNo: null,
  ...ek
})

describe('KokpitYaklasanlar', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    storeKur()
    ajandaAPI.yaklasan.mockResolvedValue({ data: [] })
  })

  afterEach(() => {
    mountEdilenler.splice(0).forEach((wrapper) => wrapper.unmount())
    vi.restoreAllMocks()
  })

  it('ilk 3 kaydi tarihe gore sirali gosterir; tarih etiketleri Bugun/Yarin olur', async () => {
    ajandaAPI.yaklasan.mockResolvedValue({
      data: [
        olay(5, 'Bes gun sonraki', { tip: 'HATIRLATICI', kaynakNo: 'H-1' }),
        olay(0, 'Bugunku vade', { tip: 'VADE', kaynakNo: 'FTR-2026-001' }),
        olay(2, 'Iki gun sonraki', { tip: 'GOREV' }),
        olay(1, 'Yarinki gorev', { tip: 'KISISEL_GOREV' })
      ]
    })
    const wrapper = mountKart()
    await flushPromises()

    expect(ajandaAPI.yaklasan).toHaveBeenCalledWith(7)
    const satirlar = wrapper.findAll('[data-test="yaklasan-satir"]')
    expect(satirlar).toHaveLength(3)
    expect(satirlar[0].text()).toContain('Bugunku vade')
    expect(satirlar[0].text()).toContain(i18n.global.t('dashboard.yaklasanlarBugun'))
    expect(satirlar[0].text()).toContain('FTR-2026-001')
    expect(satirlar[1].text()).toContain('Yarinki gorev')
    expect(satirlar[1].text()).toContain(i18n.global.t('dashboard.yaklasanlarYarin'))
    expect(satirlar[2].text()).toContain('Iki gun sonraki')
    // 5 gun sonraki 4. kayit limit disi kalir.
    expect(wrapper.text()).not.toContain('Bes gun sonraki')
  })

  it('bos veride "Yaklasan is yok" durumunu gosterir', async () => {
    const wrapper = mountKart()
    await flushPromises()

    const bos = wrapper.find('[data-test="yaklasan-bos"]')
    expect(bos.exists()).toBe(true)
    expect(bos.text()).toContain(i18n.global.t('dashboard.yaklasanlarBos'))
    expect(wrapper.find('[data-test="kokpit-yaklasanlar"]').exists()).toBe(true)
  })

  it('hata durumunda sessiz kisa mesaj gosterir, kart kaybolmaz', async () => {
    ajandaAPI.yaklasan.mockRejectedValueOnce(new Error('ag hatasi'))
    const wrapper = mountKart()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-yaklasanlar"]').exists()).toBe(true)
    const hata = wrapper.find('[data-test="yaklasan-hata"]')
    expect(hata.exists()).toBe(true)
    expect(hata.text()).toContain(i18n.global.t('dashboard.yaklasanlarHata'))
  })

  it('ajanda rotasina erisimi olmayan kullanicida hic render edilmez ve istek atmaz', async () => {
    storeKur({ role: 'DRIVER', admin: false, driver: true })
    const wrapper = mountKart()
    await flushPromises()

    expect(wrapper.find('[data-test="kokpit-yaklasanlar"]').exists()).toBe(false)
    expect(ajandaAPI.yaklasan).not.toHaveBeenCalled()
  })

  it('basliktaki ve satirlardaki baglantilar /ajanda adresine gider', async () => {
    ajandaAPI.yaklasan.mockResolvedValue({ data: [olay(0, 'Vadeli fatura')] })
    const wrapper = mountKart()
    await flushPromises()

    const tumu = wrapper.find('[data-test="yaklasan-ajanda-link"]')
    expect(tumu.exists()).toBe(true)
    expect(tumu.text()).toContain(i18n.global.t('dashboard.yaklasanlarAjandaGit'))
    expect(tumu.attributes('data-to')).toBe('/ajanda')
    expect(wrapper.find('[data-test="yaklasan-satir"]').attributes('data-to')).toBe('/ajanda')
  })

  it('raspel:ajanda-guncelle olayi ve kokpit yenilemesi veriyi tazeler', async () => {
    mountKart()
    await flushPromises()
    expect(ajandaAPI.yaklasan).toHaveBeenCalledTimes(1)

    window.dispatchEvent(new Event('raspel:ajanda-guncelle'))
    await flushPromises()
    expect(ajandaAPI.yaklasan).toHaveBeenCalledTimes(2)

    const kokpit = useKokpitStore()
    kokpit.sonGuncelleme = new Date()
    await nextTick()
    await flushPromises()
    expect(ajandaAPI.yaklasan).toHaveBeenCalledTimes(3)
  })

  it('istek surerken gelen tazeleme istekleri tek istege indirgenir', async () => {
    let coz
    ajandaAPI.yaklasan.mockReturnValueOnce(new Promise((resolve) => { coz = resolve }))
    mountKart()
    await nextTick()

    expect(ajandaAPI.yaklasan).toHaveBeenCalledTimes(1)
    window.dispatchEvent(new Event('raspel:ajanda-guncelle'))
    window.dispatchEvent(new Event('raspel:ajanda-guncelle'))
    await nextTick()
    // Ayni anda ikinci istek atilmaz.
    expect(ajandaAPI.yaklasan).toHaveBeenCalledTimes(1)

    coz({ data: [] })
    await flushPromises()
    // Bekleyen tek tazeleme istegi sirayla calisir.
    expect(ajandaAPI.yaklasan).toHaveBeenCalledTimes(2)
  })
})
