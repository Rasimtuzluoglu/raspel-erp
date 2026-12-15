import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import i18n from '../../i18n.js'
import {
  useBildirimTercihleri,
  bildirimTercihleriniSifirla
} from '../../composables/useBildirimTercihleri.js'

const { listeMock, okunmamisMock, getMock, updateMock } = vi.hoisted(() => ({
  listeMock: vi.fn(),
  okunmamisMock: vi.fn(),
  getMock: vi.fn(),
  updateMock: vi.fn()
}))

vi.mock('../../api/index.js', () => ({
  apiClient: {},
  sirketAPI: {},
  kullaniciAPI: {
    bildirimTercihleriGetir: getMock,
    bildirimTercihleriGuncelle: updateMock
  },
  bildirimAPI: {
    liste: listeMock,
    okunmamis: okunmamisMock,
    okundu: vi.fn(() => Promise.resolve({ data: {} })),
    tumuOkundu: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

vi.mock('../../composables/useWebSocket.js', async () => {
  const { ref } = await import('vue')
  return {
    useWebSocket: () => ({ sonBildirim: ref(null) })
  }
})

vi.mock('../../composables/useMasaustuBildirim.js', async () => {
  const { ref } = await import('vue')
  return {
    useMasaustuBildirim: () => ({
      izinli: ref(false),
      istekYapildi: ref(false),
      izinIste: vi.fn(),
      goster: vi.fn()
    })
  }
})

const buttonStub = {
  props: ['label', 'icon', 'size', 'text'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\', $event)">{{ label }}<slot /></button>'
}

const checkboxStub = {
  props: ['modelValue', 'binary'],
  emits: ['update:modelValue'],
  template: '<input type="checkbox" :checked="modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)">'
}

const BosSayfa = { template: '<div />' }

let wrapper

const kur = async () => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const { useAuthStore } = await import('../../stores/authStore.js')
  const auth = useAuthStore()
  auth.kullanici = { id: 1, username: 'admin', role: 'ADMIN' }
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/hesap-ayarlari', component: BosSayfa },
      { path: '/', component: BosSayfa }
    ]
  })
  await router.push('/')
  await router.isReady()
  const BildirimZili = (await import('../BildirimZili.vue')).default
  wrapper = mount(BildirimZili, {
    global: {
      stubs: { Button: buttonStub, Checkbox: checkboxStub },
      plugins: [pinia, router, i18n]
    }
  })
  await flushPromises()
  return { router }
}

describe('BildirimZili — hızlı erişim', () => {
  beforeEach(() => {
    listeMock.mockReset()
    okunmamisMock.mockReset()
    getMock.mockReset()
    updateMock.mockReset()
    localStorage.clear()
    bildirimTercihleriniSifirla()
    listeMock.mockResolvedValue({
      data: [
        { id: 1, tur: 'STOK', baslik: 'Stok uyarısı', mesaj: 'Az kaldı' },
        { id: 2, tur: 'FATURA', baslik: 'Fatura', mesaj: 'Kesildi' }
      ]
    })
    okunmamisMock.mockResolvedValue({ data: { adet: 2 } })
    getMock.mockResolvedValue({ data: ['STOK'] })
    updateMock.mockResolvedValue({ data: {} })
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = undefined
  })

  it('ortak tercih listesini gösterir; masaüstü/push yönetimi kopyası içermez', async () => {
    await kur()
    expect(getMock).toHaveBeenCalledTimes(1)

    await wrapper.find('.bildirim-zili > button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    // Panel açılışında güncel tercihler tazelenir.
    expect(getMock).toHaveBeenCalledTimes(2)
    expect(wrapper.findAll('.panel-item')).toHaveLength(1)
    expect(wrapper.text()).toContain('Stok uyarısı')

    const tercihBtn = wrapper.find(`[aria-label="${i18n.global.t('bildirim.tercihler')}"]`)
    await tercihBtn.trigger('click')
    await wrapper.vm.$nextTick()

    const hizli = wrapper.find('[data-test="zil-hizli-tercihler"]')
    expect(hizli.exists()).toBe(true)
    expect(hizli.findAll('.tercih-satir')).toHaveLength(10)
    expect(hizli.findAll('input[type="checkbox"]')).toHaveLength(10)
    expect(wrapper.find('[data-test="bildirim-kanallari"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain(i18n.global.t('bildirim.masaustuBaslik'))
    expect(wrapper.text()).not.toContain(i18n.global.t('bildirim.pushBaslik'))
  })

  it('hızlı tercih değişimi paylaşılan durumu günceller ve otomatik kaydeder', async () => {
    await kur()
    await wrapper.find('.bildirim-zili > button').trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    await wrapper.find(`[aria-label="${i18n.global.t('bildirim.tercihler')}"]`).trigger('click')
    await wrapper.vm.$nextTick()

    const ilkKutu = wrapper.find('[data-test="zil-hizli-tercihler"] input[type="checkbox"]')
    await ilkKutu.setValue(false)
    await flushPromises()

    expect(updateMock).toHaveBeenCalledTimes(1)
    expect(updateMock.mock.calls[0][0]).not.toContain('STOK')
    expect(useBildirimTercihleri().tipler.value.find((t) => t.tur === 'STOK').secili).toBe(false)
  })

  it('tüm bildirim ayarları bağlantısı /hesap-ayarlari?bolum=bildirimler adresine gider', async () => {
    const { router } = await kur()
    await wrapper.find('.bildirim-zili > button').trigger('click')
    await flushPromises()

    const baglanti = wrapper.find('[data-test="bildirim-tum-ayarlar"]')
    expect(baglanti.exists()).toBe(true)
    await baglanti.trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')
    expect(router.currentRoute.value.query.bolum).toBe('bildirimler')
  })
})
