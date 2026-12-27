import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import i18n from '../../i18n.js'
import KokpitHizliIslemler from '../dashboard/kokpit/KokpitHizliIslemler.vue'

const { durum } = vi.hoisted(() => ({ durum: { store: null } }))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => durum.store
}))

const RouterLinkStub = {
  props: ['to'],
  template: '<a :data-to="JSON.stringify(to)"><slot /></a>'
}

const storeKur = ({ role = 'USER', perms = [], admin = false, saha = false, driver = false } = {}) => {
  durum.store = {
    kullanici: { id: 1, role },
    isAdmin: admin,
    isSaha: saha,
    isDriver: driver,
    yetkiler: perms,
    yetkiYuklendi: true,
    hasPermission: (kod) => admin || role === 'ADMIN' || perms.includes(kod)
  }
}

const mountBar = (props = {}) =>
  mount(KokpitHizliIslemler, {
    global: {
      plugins: [i18n],
      stubs: { 'router-link': RouterLinkStub }
    },
    props: {
      bekleyenOnay: 0,
      onayGorebilir: true,
      ...props
    }
  })

describe('KokpitHizliIslemler — izin bilincli aksiyonlar', () => {
  beforeEach(() => {
    durum.store = null
  })

  it('ADMIN tum hizli islemleri gorur', () => {
    storeKur({ role: 'ADMIN', admin: true })
    const wrapper = mountBar({ bekleyenOnay: 2 })
    for (const secici of [
      '[data-test="hizli-tahsilat"]',
      '[data-test="hizli-odeme"]',
      '[data-test="hizli-yeni-fatura"]',
      '[data-test="hizli-masraf"]',
      '[data-test="hizli-onaylar"]'
    ]) {
      expect(wrapper.find(secici).exists(), secici).toBe(true)
    }
    expect(wrapper.find('[data-test="hizli-yetki-yok"]').exists()).toBe(false)
  })

  it('yetkisiz kullanici olu CTA görmez; açıklayıcı not gösterilir', () => {
    storeKur({ role: 'USER', perms: [] })
    const wrapper = mountBar({ onayGorebilir: false })
    for (const secici of [
      '[data-test="hizli-tahsilat"]',
      '[data-test="hizli-odeme"]',
      '[data-test="hizli-yeni-fatura"]',
      '[data-test="hizli-masraf"]',
      '[data-test="hizli-onaylar"]'
    ]) {
      expect(wrapper.find(secici).exists(), secici).toBe(false)
    }
    const not = wrapper.find('[data-test="hizli-yetki-yok"]')
    expect(not.exists()).toBe(true)
    expect(not.text()).toContain(i18n.global.t('dashboard.hizliIslemYetkiYok'))
  })

  it('fatura yazma izni olan kullanici yalniz fatura aksiyonunu gorur ve o aksiyon birincil olur', () => {
    storeKur({ role: 'USER', perms: ['FATURA_READ', 'FATURA_WRITE'] })
    const wrapper = mountBar({ onayGorebilir: false })
    expect(wrapper.find('[data-test="hizli-yeni-fatura"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hizli-yeni-fatura"]').classes()).toContain('hizli-islem--birincil')
    expect(wrapper.find('[data-test="hizli-onaylar"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="hizli-tahsilat"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="hizli-odeme"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="hizli-masraf"]').exists()).toBe(false)
  })

  it('onay yetkisi olan ama finans yazamayan kullanici fatura ve onaylari gorur; fatura birincil olmaz', () => {
    storeKur({ role: 'USER', perms: ['FATURA_READ', 'FATURA_WRITE'] })
    const wrapper = mountBar({ onayGorebilir: true })
    expect(wrapper.find('[data-test="hizli-yeni-fatura"]').classes()).not.toContain('hizli-islem--birincil')
    expect(wrapper.find('[data-test="hizli-onaylar"]').exists()).toBe(true)
    expect(wrapper.findAll('.hizli-islem').length).toBe(2)
  })

  it('MUHASEBE rolunde finans aksiyonlari gorunur', () => {
    storeKur({ role: 'MUHASEBE', perms: ['FINANS_READ', 'FATURA_READ', 'FATURA_WRITE'] })
    const wrapper = mountBar({ onayGorebilir: true })
    expect(wrapper.find('[data-test="hizli-tahsilat"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hizli-odeme"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hizli-yeni-fatura"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hizli-masraf"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hizli-onaylar"]').exists()).toBe(true)
  })

  it('saha kullanicisi dashboard hizli islemlerinde yetkisiz hedefler görmez', () => {
    storeKur({ role: 'USER', perms: [], saha: true })
    const wrapper = mountBar({ onayGorebilir: false })
    expect(wrapper.find('.hizli-islem').exists()).toBe(false)
    expect(wrapper.find('[data-test="hizli-yetki-yok"]').exists()).toBe(true)
  })
})
