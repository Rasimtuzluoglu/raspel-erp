import { describe, it, expect, beforeEach, afterEach } from 'vitest'
import { nextTick } from 'vue'
import { mount } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import ThemeSwitcher from '../ThemeSwitcher.vue'
import { useTheme, TEMA_PALETLERI } from '../../composables/useTheme.js'

let wrapper

const kur = () =>
  mount(ThemeSwitcher, {
    attachTo: document.body,
    global: { plugins: [PrimeVue, i18n] }
  })

const menu = () => document.getElementById('theme-menu')

const ac = async () => {
  await wrapper.find('.theme-toggle-btn').trigger('click')
  await nextTick()
}

describe('ThemeSwitcher', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    localStorage.clear()
    const { applyColor, applyMode } = useTheme()
    applyColor('#0f766e')
    applyMode('dark')
    localStorage.clear()
  })

  afterEach(() => {
    wrapper?.unmount()
    wrapper = undefined
    document.body.innerHTML = ''
  })

  it('tema paletlerini tek kaynaktan (TEMA_PALETLERI) 6 seçenek olarak sunar', async () => {
    wrapper = kur()
    await ac()

    const noktalar = menu().querySelectorAll('button.color-dot')
    expect(noktalar).toHaveLength(6)
    const etiketler = Array.from(noktalar).map((n) => n.getAttribute('aria-label'))
    expect(etiketler).toContain(i18n.global.t('hesapAyarlari.renkPembe'))
    expect(etiketler).toContain(i18n.global.t('hesapAyarlari.renkTurkuaz'))

    noktalar[4].click()
    await nextTick()
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe(TEMA_PALETLERI[4].accent)
    expect(localStorage.getItem('raspel_primary_color')).toBe(TEMA_PALETLERI[4].accent)
    expect(menu().querySelectorAll('button.color-dot')[4].getAttribute('aria-pressed')).toBe('true')
  })

  it('kapatma düğmesi gerçek button ve aria-label taşır; Escape kapatır ve odağı tetikleyiciye verir', async () => {
    wrapper = kur()
    const tetik = wrapper.find('.theme-toggle-btn')
    expect(tetik.attributes('aria-expanded')).toBe('false')

    await ac()
    expect(tetik.attributes('aria-expanded')).toBe('true')
    expect(menu()).not.toBeNull()
    expect(menu().getAttribute('role')).toBe('dialog')

    // Açılınca odak menü içindeki ilk kontrole taşınır.
    expect(document.activeElement?.classList.contains('mode-btn')).toBe(true)

    const kapat = menu().querySelector('.close-btn')
    expect(kapat.tagName).toBe('BUTTON')
    expect(kapat.getAttribute('aria-label')).toBe(i18n.global.t('common.close'))

    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }))
    await nextTick()
    expect(menu()).toBeNull()
    expect(document.activeElement).toBe(tetik.element)

    await ac()
    menu().querySelector('.close-btn').click()
    await nextTick()
    expect(menu()).toBeNull()
  })

  it('tema modu ve dil seçimi işlevini korur', async () => {
    wrapper = kur()
    await ac()

    const modlar = menu().querySelectorAll('.mode-toggle-group')[0].querySelectorAll('.mode-btn')
    expect(modlar).toHaveLength(3)
    modlar[0].click()
    await nextTick()
    expect(document.documentElement.getAttribute('data-theme')).toBe('light')
    expect(localStorage.getItem('raspel_erp_theme')).toBe('light')
    const guncelModlar = menu().querySelectorAll('.mode-toggle-group')[0].querySelectorAll('.mode-btn')
    expect(guncelModlar[0].getAttribute('aria-pressed')).toBe('true')

    const dilButonlari = menu().querySelectorAll('.mode-toggle-group')[1].querySelectorAll('.mode-btn')
    expect(dilButonlari).toHaveLength(2)
    expect(dilButonlari[1].textContent.trim()).toBe('English')
  })
})
