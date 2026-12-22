import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import Onboarding from '../Onboarding.vue'
import i18n from '../../i18n.js'

const { routerPush } = vi.hoisted(() => ({ routerPush: vi.fn() }))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush })
}))

const ButtonStub = {
  props: ['label'],
  emits: ['click'],
  template: '<button data-test="onboarding-adim-buton" @click="$emit(\'click\')">{{ label }}</button>'
}

const mountOnboarding = () =>
  mount(Onboarding, {
    global: {
      plugins: [i18n],
      stubs: { Button: ButtonStub }
    }
  })

describe('Onboarding checklist', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.clearAllMocks()
  })

  it('dort adimi ve atla dugmesini gosterir', () => {
    const wrapper = mountOnboarding()
    expect(wrapper.find('[data-test="onboarding"]').exists()).toBe(true)
    expect(wrapper.findAll('[data-test="onboarding-adim"]')).toHaveLength(4)
    expect(wrapper.find('[data-test="onboarding-atla"]').text()).toContain('Atla')
    wrapper.unmount()
  })

  it('adim butonlari ilgili rotaya yonlendirir', async () => {
    const wrapper = mountOnboarding()
    const butonlar = wrapper.findAll('[data-test="onboarding-adim-buton"]')
    await butonlar[0].trigger('click')
    expect(routerPush).toHaveBeenLastCalledWith('/sirketler')
    await butonlar[1].trigger('click')
    expect(routerPush).toHaveBeenLastCalledWith('/cari-hesaplar')
    await butonlar[2].trigger('click')
    expect(routerPush).toHaveBeenLastCalledWith('/stoklar')
    await butonlar[3].trigger('click')
    expect(routerPush).toHaveBeenLastCalledWith('/faturalar')
    wrapper.unmount()
  })

  it('atla olayi yayar ve kalici anahtarlari yazar', async () => {
    const wrapper = mountOnboarding()
    await wrapper.find('[data-test="onboarding-atla"]').trigger('click')
    expect(wrapper.emitted('atla')).toHaveLength(1)
    expect(localStorage.getItem('raspel_onboarding_tamam')).toBe('1')
    expect(localStorage.getItem('raspel_erp_onboarding_atlandi')).toBe('1')
    wrapper.unmount()
  })

  it('depolama yazilamazsa atla yine de calisir', async () => {
    const hata = vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('depolama kapali')
    })
    const wrapper = mountOnboarding()
    await wrapper.find('[data-test="onboarding-atla"]').trigger('click')
    expect(wrapper.emitted('atla')).toHaveLength(1)
    hata.mockRestore()
    wrapper.unmount()
  })
})
