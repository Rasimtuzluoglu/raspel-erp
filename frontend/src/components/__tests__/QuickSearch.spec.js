import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import QuickSearch from '../QuickSearch.vue'

vi.mock('../../api/index.js', () => {
  const bos = () => vi.fn(() => Promise.resolve({ data: [] }))
  return {
    apiClient: {},
    sirketAPI: {},
    kullaniciAPI: {},
    cariHesapAPI: { search: bos() },
    stokAPI: { ara: bos() },
    faturaAPI: { getAll: bos() },
    personelAPI: { getAll: bos() },
    projeAPI: { getAll: bos() },
    siparisAPI: { getAll: bos() },
    notAPI: { getAll: bos() },
    bankaAPI: { getAll: bos() },
    kasaAPI: { getAll: bos() },
    depoAPI: { getAll: bos() },
    subeAPI: { getAll: bos() },
    belgeAPI: { tumBelgeler: bos() }
  }
})

const BosSayfa = { template: '<div />' }
let wrapper
let router

const kur = async (rol = 'USER', yetkiler = ['SISTEM_READ']) => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, username: 'kullanici', role: rol, displayName: 'Test' }
  auth.yetkiler = yetkiler
  auth.yetkiYuklendi = true
  router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:pathMatch(.*)*', component: BosSayfa }]
  })
  await router.push('/')
  await router.isReady()
  wrapper = mount(QuickSearch, {
    props: { visible: true },
    global: {
      stubs: { Tag: true },
      plugins: [pinia, router, i18n]
    }
  })
  await flushPromises()
}

const ara = async (q) => {
  await wrapper.find('.qs-input').setValue(q)
  await vi.advanceTimersByTimeAsync(300)
  await flushPromises()
  await wrapper.vm.$nextTick()
}

const sonucBasliklari = () => wrapper.findAll('.qs-item-title').map((el) => el.text())

describe('QuickSearch — Ayarlar ve yönetim keşfi', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    i18n.global.locale.value = 'tr'
    localStorage.clear()
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = undefined
    vi.useRealTimers()
  })

  it('Ayarlar alt bölümleri aranabilir; tıklayınca ?bolum= query’siyle gider', async () => {
    await kur('USER', ['SISTEM_READ'])

    // Açılış ipuçlarında Ayarlar hızlı komutu var.
    expect(wrapper.text()).toContain(i18n.global.t('nav.hesapAyarlari'))

    await ara('bildirim')
    expect(sonucBasliklari()).toContain(
      `${i18n.global.t('nav.hesapAyarlari')}: ${i18n.global.t('hesapAyarlari.bildirimler')}`
    )
    await wrapper.find('.qs-item').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')
    expect(router.currentRoute.value.query.bolum).toBe('bildirimler')
  })

  it('admin olmayan kullanıcıya Entegrasyonlar alt bölümü sonuçlarda gösterilmez', async () => {
    await kur('USER', ['SISTEM_READ'])
    await ara('entegrasyon')
    expect(sonucBasliklari()).not.toContain(
      `${i18n.global.t('nav.hesapAyarlari')}: ${i18n.global.t('hesapAyarlari.entegrasyonlar')}`
    )
    expect(wrapper.find('.qs-empty').exists()).toBe(true)

    wrapper.unmount()
    await kur('ADMIN', [])
    await ara('entegrasyon')
    expect(sonucBasliklari()).toContain(
      `${i18n.global.t('nav.hesapAyarlari')}: ${i18n.global.t('hesapAyarlari.entegrasyonlar')}`
    )
  })

  it('yönetim sayfaları admin ve izin kurallarına göre aranır', async () => {
    await kur('USER', ['SISTEM_READ'])
    await ara('yetki')
    expect(sonucBasliklari()).not.toContain(i18n.global.t('nav.yetkiler'))

    await ara('anomali')
    expect(sonucBasliklari()).not.toContain(i18n.global.t('hesapAyarlari.anomaliKurallari'))

    wrapper.unmount()
    // RAPOR_READ eklenince Anomali Kuralları görünür ve tıklanabilir.
    await kur('USER', ['SISTEM_READ', 'RAPOR_READ'])
    await ara('anomali')
    expect(sonucBasliklari()).toContain(i18n.global.t('hesapAyarlari.anomaliKurallari'))
    const anomaliItem = wrapper
      .findAll('.qs-item')
      .find((item) => item.text().includes(i18n.global.t('hesapAyarlari.anomaliKurallari')))
    await anomaliItem.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/anomaliler')

    wrapper.unmount()
    await kur('ADMIN', [])
    await ara('yetki')
    expect(sonucBasliklari()).toContain(i18n.global.t('nav.yetkiler'))
    await ara('sistem durumu')
    expect(sonucBasliklari()).toContain(i18n.global.t('nav.sistemDurum'))
  })
})
