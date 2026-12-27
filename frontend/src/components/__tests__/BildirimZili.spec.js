import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import i18n from '../../i18n.js'
import {
  useBildirimTercihleri,
  bildirimTercihleriniSifirla
} from '../../composables/useBildirimTercihleri.js'

const { listeMock, okunmamisMock, getMock, updateMock, tumuOkunduMock, okunduMock } = vi.hoisted(() => ({
  listeMock: vi.fn(),
  okunmamisMock: vi.fn(),
  getMock: vi.fn(),
  updateMock: vi.fn(),
  tumuOkunduMock: vi.fn(),
  okunduMock: vi.fn()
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
    okundu: okunduMock,
    tumuOkundu: tumuOkunduMock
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
      { path: '/stoklar', component: BosSayfa },
      { path: '/', component: BosSayfa }
    ]
  })
  await router.push('/')
  await router.isReady()
  const BildirimZili = (await import('../BildirimZili.vue')).default
  wrapper = mount(BildirimZili, {
    attachTo: document.body,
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
    tumuOkunduMock.mockReset()
    okunduMock.mockReset()
    tumuOkunduMock.mockResolvedValue({ data: {} })
    okunduMock.mockResolvedValue({ data: {} })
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
    expect(baglanti.text()).toContain(i18n.global.t('bildirim.tumAyarlar'))
    await baglanti.trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')
    expect(router.currentRoute.value.query.bolum).toBe('bildirimler')
  })

  it('zil butonu okunmamış sayıyı erişilebilir adında taşır', async () => {
    await kur()
    const zil = wrapper.find('.bildirim-zili > button')
    expect(zil.attributes('aria-label')).toBe(
      i18n.global.t('bildirim.zilAria', { n: 2 })
    )
    expect(zil.attributes('aria-label')).toContain('2')

    okunmamisMock.mockResolvedValue({ data: { adet: 0 } })
    await wrapper.unmount()
    await kur()
    expect(wrapper.find('.bildirim-zili > button').attributes('aria-label')).toBe(
      i18n.global.t('common.notifications')
    )
  })

  it('bildirim öğeleri gerçek butondur; tıklayınca okundu işaretler ve yönlendirmeye gider', async () => {
    listeMock.mockResolvedValue({
      data: [{ id: 5, tur: 'STOK', baslik: 'Stok', mesaj: 'Detay', yonlendirme: '/stoklar' }]
    })
    okunmamisMock.mockResolvedValue({ data: { adet: 1 } })
    const { router } = await kur()
    await wrapper.find('.bildirim-zili > button').trigger('click')
    await flushPromises()

    const oge = wrapper.find('.panel-item')
    expect(oge.element.tagName).toBe('BUTTON')
    expect(oge.attributes('type')).toBe('button')
    await oge.trigger('click')
    await flushPromises()
    expect(okunduMock).toHaveBeenCalledWith(5)
    expect(router.currentRoute.value.path).toBe('/stoklar')
  })

  it('panel açılınca odak panele gelir; Escape kapatır ve odağı zile döndürür', async () => {
    await kur()
    const zil = wrapper.find('.bildirim-zili > button')
    await zil.trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()
    const panel = wrapper.find('.bildirim-panel')
    expect(panel.exists()).toBe(true)
    expect(panel.attributes('role')).toBe('dialog')
    expect(document.activeElement).toBe(panel.element)

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true, cancelable: true }))
    await flushPromises()
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.bildirim-panel').exists()).toBe(false)
    expect(document.activeElement).toBe(zil.element)
  })

  it('boş listede de tüm ayarlar butonu etiketiyle görünür', async () => {
    listeMock.mockResolvedValue({ data: [] })
    okunmamisMock.mockResolvedValue({ data: { adet: 0 } })
    await kur()
    await wrapper.find('.bildirim-zili > button').trigger('click')
    await flushPromises()

    expect(wrapper.find('.panel-bos').exists()).toBe(true)
    const btn = wrapper.find('[data-test="bildirim-tum-ayarlar"]')
    expect(btn.exists()).toBe(true)
    expect(btn.text()).toContain(i18n.global.t('bildirim.tumAyarlar'))
  })

  it('temizle API hatasında listeyi ve sayacı korur, hata gösterir', async () => {
    await kur()
    await wrapper.find('.bildirim-zili > button').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('.panel-item').length).toBeGreaterThan(0)
    tumuOkunduMock.mockRejectedValue({ response: { data: { message: 'Sunucu hatası' } } })

    await wrapper.find(`[aria-label="${i18n.global.t('bildirim.temizle')}"]`).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-test="bildirim-temizle-hata"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="bildirim-temizle-hata"]').text()).toContain('Sunucu hatası')
    expect(wrapper.findAll('.panel-item')).toHaveLength(1)
    expect(wrapper.find('.zil-sayac').text()).toBe('2')
  })

  it('panel zilin 10px üstüne zile bağlı konumlanır (inline CSS değişkenleri)', async () => {
    await kur()
    const eskiGenislik = window.innerWidth
    const eskiYukseklik = window.innerHeight
    const sidebar = document.createElement('aside')
    sidebar.className = 'sidebar'
    document.body.appendChild(sidebar)
    sidebar.appendChild(wrapper.element)
    const rect = (deger) => () => ({
      left: 0, top: 0, width: 0, height: 0, right: 0, bottom: 0, x: 0, y: 0, ...deger, toJSON: () => ({})
    })
    const zil = wrapper.find('.bildirim-zili > button')
    sidebar.getBoundingClientRect = rect({ left: 0, right: 216, width: 216 })
    zil.element.getBoundingClientRect = rect({ left: 22, top: 793, width: 28, height: 28, right: 50, bottom: 821 })

    try {
      Object.defineProperty(window, 'innerWidth', { configurable: true, writable: true, value: 1440 })
      Object.defineProperty(window, 'innerHeight', { configurable: true, writable: true, value: 900 })
      await zil.trigger('click')
      await flushPromises()
      await wrapper.vm.$nextTick()

      const panel = wrapper.find('.bildirim-panel')
      expect(panel.exists()).toBe(true)
      expect(panel.element.style.getPropertyValue('--panel-left')).toBe('12px')
      expect(panel.element.style.getPropertyValue('--panel-bottom')).toBe('117px')
      expect(panel.element.style.getPropertyValue('--panel-max-h')).toBe('440px')
      expect(panel.element.style.getPropertyValue('--panel-ok-x')).toBe('24px')

      // Yapı: ok/çentik ilk çocuk, orta içerik kaydırma sarmalayıcısında.
      const cocuklar = Array.from(panel.element.children)
      expect(cocuklar[0].classList.contains('panel-ok')).toBe(true)
      expect(cocuklar[0].getAttribute('aria-hidden')).toBe('true')
      expect(panel.find('.panel-kaydir').exists()).toBe(true)

      // Panel açıkken resize yeniden konumlandırır.
      zil.element.getBoundingClientRect = rect({ left: 22, top: 553, width: 28, height: 28, right: 50, bottom: 581 })
      window.dispatchEvent(new Event('resize'))
      await wrapper.vm.$nextTick()
      expect(panel.element.style.getPropertyValue('--panel-bottom')).toBe('357px')
      expect(panel.element.style.getPropertyValue('--panel-max-h')).toBe('440px')
    } finally {
      Object.defineProperty(window, 'innerWidth', { configurable: true, writable: true, value: eskiGenislik })
      Object.defineProperty(window, 'innerHeight', { configurable: true, writable: true, value: eskiYukseklik })
      sidebar.remove()
    }
  })
})

describe('BildirimZili — zil CSS kapsamı', () => {
  const SRC = join(process.cwd(), 'src')
  const appCss = readFileSync(join(SRC, 'assets/app.css'), 'utf8')
  const bilesen = readFileSync(join(SRC, 'components/BildirimZili.vue'), 'utf8')

  it('app.css zil butonu kuralları yalnızca doğrudan tetikleyiciyi hedefler', () => {
    expect(appCss).toMatch(/\.sidebar-alt\s+\.bildirim-zili-kapsayici\s*>\s*\.p-button\b/)
    expect(appCss).toMatch(/\[data-theme='dark'\]\s+\.bildirim-zili-kapsayici\s*>\s*\.p-button\b/)
    // Eski torun hedefli seçici (arada '>' olmadan) kalmamalı.
    expect(appCss).not.toMatch(/\.bildirim-zili-kapsayici\s+\.p-button\b/)
  })

  it('bileşen scoped stili tetikleyici için doğrudan çocuk :deep kullanır', () => {
    expect(bilesen).toMatch(/\.bildirim-zili\s*>\s*:deep\(\.p-button\)/)
    expect(bilesen).not.toMatch(/\.bildirim-zili\s+:deep\(\.p-button\)/)
  })

  it('panel alt butonu etiketi tek satırda tam gösterir ve panel butonları tetikleyiciden ayrıdır', () => {
    expect(bilesen).toMatch(/\.panel-alt\s+:deep\(\.p-button\)/)
    expect(bilesen).toMatch(/\.panel-alt\s+:deep\(\.p-button-label\)/)
    expect(bilesen).toMatch(/white-space:\s*nowrap/)
    expect(bilesen).toMatch(/\.panel-ayarlar\s+:deep\(\.p-button\)/)
  })
})
