import { describe, it, expect, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import ToastService from 'primevue/toastservice'
import i18n from '../i18n.js'

describe('App.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.removeItem('raspel_erp_auth')
  })

  const commonStubs = {
    'router-link': true,
    'router-view': true,
    Button: true,
    Toast: true,
    ConfirmDialog: true,
    Dialog: true,
    InputText: true,
    Tag: true,
    QuickSearch: true,
    PasswordChangeModal: true,
    HesapMakinesi: true,
    DovizCevirici: true,
    KdvHesaplayici: true,
    TaksitHesaplayici: true,
    KarMarjiHesaplayici: true,
    IbanDogrulayici: true,
    TcKimlikDogrulayici: true
  }

  it('can be mounted without errors', async () => {
    const App = (await import('../App.vue')).default
    const wrapper = mount(App, {
      global: {
        stubs: commonStubs,
        plugins: [createPinia(), ToastService, i18n]
      }
    })
    expect(wrapper.exists()).toBe(true)
    expect(wrapper.find('.app-container').exists()).toBe(true)
    await flushPromises()
  }, 15000)

  it('renders login page without sidebar when not logged in', async () => {
    const App = (await import('../App.vue')).default
    const wrapper = mount(App, {
      global: {
        stubs: commonStubs,
        plugins: [createPinia(), ToastService, i18n]
      }
    })
    expect(wrapper.find('.sidebar').exists()).toBe(false)
    expect(wrapper.find('.giris-sayfasi').exists()).toBe(true)
    await flushPromises()
  })

  it('çevrimdışıyken ince amber bandı gösterir, online olunca gizler', async () => {
    const onceki = Object.getOwnPropertyDescriptor(navigator, 'onLine')
    window.dispatchEvent(new Event('online'))
    Object.defineProperty(navigator, 'onLine', { configurable: true, get: () => false })

    const App = (await import('../App.vue')).default
    const wrapper = mount(App, {
      global: {
        stubs: commonStubs,
        plugins: [createPinia(), ToastService, i18n]
      }
    })
    await flushPromises()

    const serit = wrapper.find('[data-test="cevrimdisi-serit"]')
    expect(serit.exists()).toBe(true)
    expect(serit.attributes('aria-live')).toBe('polite')
    expect(serit.text()).toContain(i18n.global.t('app.cevrimdisiSonVeriler'))

    Object.defineProperty(navigator, 'onLine', { configurable: true, get: () => true })
    window.dispatchEvent(new Event('online'))
    await nextTick()

    expect(wrapper.find('[data-test="cevrimdisi-serit"]').exists()).toBe(false)
    wrapper.unmount()
    if (onceki) Object.defineProperty(navigator, 'onLine', onceki)
  })

  it('oturum açıksa bile /giris rotasında kabuk render edilmez, hedefe geçince gelir', async () => {
    const App = (await import('../App.vue')).default
    const { useAuthStore } = await import('../stores/authStore.js')
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/giris', name: 'Giris', component: { template: '<div class="giris-sahte" />' } },
        { path: '/', name: 'Dashboard', component: { template: '<div class="dashboard-sahte" />' } }
      ]
    })
    await router.push('/giris')
    await router.isReady()

    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.kullanici = { id: 1, username: 'admin', role: 'ADMIN' }

    const wrapper = mount(App, {
      global: {
        stubs: {
          ...commonStubs,
          AppKabuk: { template: '<aside class="sidebar" />' },
          AsyncComponentWrapper: { template: '<aside class="sidebar" />' }
        },
        plugins: [pinia, router, ToastService, i18n]
      }
    })
    await flushPromises()

    // Giriş tamamlanıp router.push bitene kadar giriş düzeni ekranda kalmalı.
    expect(wrapper.find('.sidebar').exists()).toBe(false)
    expect(wrapper.find('.giris-sayfasi').exists()).toBe(true)

    await router.push('/')
    await flushPromises()

    expect(wrapper.find('.sidebar').exists()).toBe(true)
    expect(wrapper.find('.giris-sayfasi').exists()).toBe(false)
    wrapper.unmount()
  })

  it('çevrimdışı banner yenileme düğmesi şablon yerine script fonksiyonunu kullanır', () => {
    // Vue 3 şablonlarında `window` global izinli değildir; `@click="window.location.reload()"`
    // derlemede `_ctx.window` üretip tıklamada TypeError veriyordu.
    const appKaynak = readFileSync(join(process.cwd(), 'src', 'App.vue'), 'utf8')
    const kabukKaynak = readFileSync(join(process.cwd(), 'src', 'components', 'AppKabuk.vue'), 'utf8')
    for (const kaynak of [appKaynak, kabukKaynak]) {
      expect(kaynak).not.toMatch(/@click="window\./)
      expect(kaynak).toContain('@click="sayfayiYenile"')
      expect(kaynak).toContain('const sayfayiYenile = () => window.location.reload()')
    }
    // Ctrl+K sahipligi QuickSearch'te tek yerde; AppKabuk'ta ikinci dinleyici yok.
    expect(kabukKaynak).not.toContain('ctrl_k')
    expect(kabukKaynak).not.toContain('cmd_k')
  })
})
