import { describe, it, expect, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import i18n from '../../i18n.js'
import PageHeader from '../PageHeader.vue'

const Bos = { template: '<div />' }

const kur = async (baslangic = '/sirketler') => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/sirketler', component: Bos },
      { path: '/kullanicilar', component: Bos },
      { path: '/sistem', component: Bos },
      { path: '/hesap-ayarlari', component: Bos },
      { path: '/faturalar', component: Bos },
      { path: '/anomaliler', component: Bos }
    ]
  })
  await router.push(baslangic)
  await router.isReady()
  const wrapper = mount(PageHeader, {
    props: { title: 'Başlık' },
    global: { plugins: [router, i18n] }
  })
  return { wrapper, router }
}

describe('PageHeader — merkezî Ayarlar dönüşü', () => {
  beforeEach(() => {
    window.history.replaceState(null, '')
  })

  afterEach(() => {
    window.history.replaceState(null, '')
  })

  it('yönetim sayfasında Ayarlar bağlantısı gösterir ve /hesap-ayarlari adresine gider', async () => {
    i18n.global.locale.value = 'tr'
    const { wrapper, router } = await kur('/sirketler')
    const btn = wrapper.find('[data-test="page-header-ayarlar"]')
    expect(btn.exists()).toBe(true)
    expect(btn.element.tagName).toBe('A')
    expect(btn.attributes('href')).toBe('/hesap-ayarlari')
    expect(btn.text()).toContain(i18n.global.t('nav.hesapAyarlari'))
    expect(btn.find('.pi-arrow-left').exists()).toBe(true)
    await btn.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')
    expect(wrapper.find('[data-test="page-header-ayarlar"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('Ayarlar bölümünden gelindiyse önceki bölüm URL’ine (query dahil) döner', async () => {
    window.history.replaceState({ back: '/hesap-ayarlari?bolum=guvenlik' }, '')
    const { wrapper, router } = await kur('/kullanicilar')
    const btn = wrapper.find('[data-test="page-header-ayarlar"]')
    expect(btn.attributes('href')).toBe('/hesap-ayarlari?bolum=guvenlik')
    await btn.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/hesap-ayarlari?bolum=guvenlik')
    wrapper.unmount()
  })

  it('dış origin veya geçersiz geri adresini kabul etmez, güvenli fallback kullanır', async () => {
    for (const kotu of [
      'https://evil.example/hesap-ayarlari',
      '//evil.example/hesap-ayarlari',
      'javascript:alert(1)',
      '/hesap-ayarlari-sahte?bolum=guvenlik'
    ]) {
      window.history.replaceState({ back: kotu }, '')
      const { wrapper, router } = await kur('/sirketler')
      const btn = wrapper.find('[data-test="page-header-ayarlar"]')
      expect(btn.attributes('href'), kotu).toBe('/hesap-ayarlari')
      await btn.trigger('click')
      await flushPromises()
      expect(router.currentRoute.value.fullPath, kotu).toBe('/hesap-ayarlari')
      wrapper.unmount()
    }
  })

  it('Ayarlar ve yönetim dışı sayfalarda görünmez', async () => {
    for (const path of ['/hesap-ayarlari', '/faturalar', '/anomaliler']) {
      const { wrapper } = await kur(path)
      expect(wrapper.find('[data-test="page-header-ayarlar"]').exists(), path).toBe(false)
      wrapper.unmount()
    }
  })

  it('Sistem Merkezi kendi sidebar girişi olduğu için Ayarlar dönüş bağlantısı göstermez', async () => {
    const { wrapper } = await kur('/sistem')
    expect(wrapper.find('[data-test="page-header-ayarlar"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('aksiyon slotu olmayan yönetim sayfasında da aksiyon çubuğu oluşturur', async () => {
    const { wrapper } = await kur('/sirketler')
    expect(wrapper.find('.page-header-actions').exists()).toBe(true)
    wrapper.unmount()
  })

  it('router veya i18n eklentisi olmadan güvenli mount edilir', () => {
    const wrapper = mount(PageHeader, { props: { title: 'Yalın' } })
    expect(wrapper.text()).toContain('Yalın')
    expect(wrapper.find('[data-test="page-header-ayarlar"]').exists()).toBe(false)
    wrapper.unmount()
  })
})
