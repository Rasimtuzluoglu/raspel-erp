import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import Onboarding from '../Onboarding.vue'
import i18n from '../../i18n.js'

const { routerPush, durum } = vi.hoisted(() => ({
  routerPush: vi.fn(),
  durum: { store: null }
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush })
}))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => durum.store
}))

const ButtonStub = {
  props: ['label'],
  emits: ['click'],
  template: '<button data-test="onboarding-adim-buton" @click="$emit(\'click\')">{{ label }}</button>'
}

const storeKur = ({ role = 'USER', perms = [], admin = false } = {}) => {
  durum.store = {
    kullanici: { id: 1, role },
    isAdmin: admin,
    isSaha: false,
    isDriver: false,
    yetkiler: perms,
    yetkiYuklendi: true,
    hasPermission: (kod) => admin || role === 'ADMIN' || perms.includes(kod)
  }
}

const mountOnboarding = () =>
  mount(Onboarding, {
    global: {
      plugins: [i18n],
      stubs: { Button: ButtonStub }
    }
  })

describe('Onboarding — izin bilincli adimlar', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.clearAllMocks()
    durum.store = null
  })

  it('ADMIN dort adimi da gorur', () => {
    storeKur({ role: 'ADMIN', admin: true })
    const wrapper = mountOnboarding()
    expect(wrapper.findAll('[data-test="onboarding-adim"]')).toHaveLength(4)
    wrapper.unmount()
  })

  it('yalniz cari izni olan kullanici sadece cari adimini gorur', async () => {
    storeKur({ perms: ['CARI_READ'] })
    const wrapper = mountOnboarding()
    expect(wrapper.findAll('[data-test="onboarding-adim"]')).toHaveLength(1)
    const butonlar = wrapper.findAll('[data-test="onboarding-adim-buton"]')
    expect(butonlar[0].text()).toBe(i18n.global.t('onboarding.adim2Buton'))
    await butonlar[0].trigger('click')
    expect(routerPush).toHaveBeenLastCalledWith('/cari-hesaplar')
    wrapper.unmount()
  })

  it('erişilebilir adimi olmayan kullaniciya onboarding hiç gosterilmez', () => {
    storeKur({ perms: [] })
    const wrapper = mountOnboarding()
    expect(wrapper.find('[data-test="onboarding"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('saha kullanicisi yalniz stok adimini gorur', () => {
    durum.store = {
      kullanici: { id: 1, role: 'USER' },
      isAdmin: false,
      isSaha: true,
      isDriver: false,
      yetkiler: [],
      yetkiYuklendi: true,
      hasPermission: () => false
    }
    const wrapper = mountOnboarding()
    expect(wrapper.findAll('[data-test="onboarding-adim"]')).toHaveLength(1)
    expect(wrapper.find('[data-test="onboarding-adim-buton"]').text()).toBe(
      i18n.global.t('onboarding.adim3Buton')
    )
    wrapper.unmount()
  })
})
