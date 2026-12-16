import { describe, it, expect } from 'vitest'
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
  it('yönetim sayfasında Ayarlar bağlantısı gösterir ve /hesap-ayarlari adresine gider', async () => {
    i18n.global.locale.value = 'tr'
    const { wrapper, router } = await kur('/sirketler')
    const btn = wrapper.find('[data-test="page-header-ayarlar"]')
    expect(btn.exists()).toBe(true)
    expect(btn.text()).toContain(i18n.global.t('nav.hesapAyarlari'))
    expect(btn.find('.pi-arrow-left').exists()).toBe(true)
    await btn.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')
    expect(wrapper.find('[data-test="page-header-ayarlar"]').exists()).toBe(false)
    wrapper.unmount()
  })

  it('Ayarlar ve yönetim dışı sayfalarda görünmez', async () => {
    for (const path of ['/hesap-ayarlari', '/faturalar', '/anomaliler']) {
      const { wrapper } = await kur(path)
      expect(wrapper.find('[data-test="page-header-ayarlar"]').exists(), path).toBe(false)
      wrapper.unmount()
    }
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
