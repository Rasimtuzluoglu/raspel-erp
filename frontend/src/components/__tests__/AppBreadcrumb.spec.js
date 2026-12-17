import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import i18n from '../../i18n.js'
import AppBreadcrumb from '../AppBreadcrumb.vue'

const Bos = { template: '<div />' }

const kur = async (path) => {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: Bos },
      { path: '/faturalar', component: Bos },
      { path: '/faturalar/yeni', name: 'FaturaYeni', component: Bos },
      { path: '/faturalar/:id/duzenle', name: 'FaturaDuzenle', component: Bos },
      { path: '/faturalar/:id', name: 'FaturaDetay', component: Bos },
      { path: '/:pathMatch(.*)*', name: 'NotFound', component: Bos }
    ]
  })
  await router.push(path)
  await router.isReady()
  const wrapper = mount(AppBreadcrumb, {
    global: { plugins: [router, i18n] }
  })
  await wrapper.vm.$nextTick()
  return wrapper
}

describe('AppBreadcrumb — dinamik rota ve 404 kirintilari', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
  })

  it('yeni faturada Ana Sayfa > Faturalar > Yeni Fatura gosterir', async () => {
    const w = await kur('/faturalar/yeni')
    const etiketler = w.findAll('.breadcrumb-item').map((el) => el.text().trim())
    expect(etiketler).toEqual([
      i18n.global.t('nav.dashboard'),
      i18n.global.t('nav.faturalar'),
      i18n.global.t('rotaBasliklari.yeniFatura')
    ])
    expect(w.text()).not.toContain('Faturalar/Yeni')
  })

  it('fatura duzenlemede ID/duzenle ham yolunu degil Fatura Duzenle gosterir', async () => {
    const w = await kur('/faturalar/112265/duzenle')
    const etiketler = w.findAll('.breadcrumb-item').map((el) => el.text().trim())
    expect(etiketler).toEqual([
      i18n.global.t('nav.dashboard'),
      i18n.global.t('nav.faturalar'),
      i18n.global.t('rotaBasliklari.faturaDuzenle')
    ])
    expect(etiketler.join(' ')).not.toContain('112265')
    expect(etiketler.join(' ')).not.toContain('Duzenle')
  })

  it('fatura detayinda ID yerine Fatura Detayi gosterir', async () => {
    const w = await kur('/faturalar/112265')
    const etiketler = w.findAll('.breadcrumb-item').map((el) => el.text().trim())
    expect(etiketler).toEqual([
      i18n.global.t('nav.dashboard'),
      i18n.global.t('nav.faturalar'),
      i18n.global.t('rotaBasliklari.faturaDetayi')
    ])
    expect(etiketler.join(' ')).not.toContain('112265')
  })

  it('404 sayfasinda ham yol yerine sade Sayfa Bulunamadi kirintisi gosterir', async () => {
    const w = await kur('/olmayan-sayfa-xyz')
    const etiketler = w.findAll('.breadcrumb-item').map((el) => el.text().trim())
    expect(etiketler).toEqual([
      i18n.global.t('nav.dashboard'),
      i18n.global.t('rotaBasliklari.sayfaBulunamadi')
    ])
    expect(etiketler.join(' ')).not.toContain('Olmayan')
  })

  it('EN dilde dinamik basliklar cevrili gelir', async () => {
    i18n.global.locale.value = 'en'
    const w = await kur('/faturalar/5/duzenle')
    const etiketler = w.findAll('.breadcrumb-item').map((el) => el.text().trim())
    expect(etiketler).toEqual([i18n.global.t('nav.dashboard'), i18n.global.t('nav.faturalar'), i18n.global.t('rotaBasliklari.faturaDuzenle')])
    expect(etiketler[2]).toBe('Edit Invoice')
  })
})
