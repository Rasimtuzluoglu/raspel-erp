import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import i18n from '../../i18n.js'
import KokpitOzellestirme from '../dashboard/kokpit/KokpitOzellestirme.vue'

const BOLUMLER = ['nakit', 'alacakVerecek', 'karMarj', 'faturaSiparis']

const mountPanel = (props = {}) => mount(KokpitOzellestirme, {
  global: { plugins: [i18n] },
  props: {
    bolumler: BOLUMLER,
    gorunurBolumler: [...BOLUMLER],
    kaydediliyor: false,
    ...props
  }
})

describe('KokpitOzellestirme', () => {
  it('bolumGorunurluguDegistirir', async () => {
    const wrapper = mountPanel()

    await wrapper.find('[data-test="ozellestirme-gorunurluk-karMarj"]').setValue(false)

    expect(wrapper.emitted('gorunurluk-degistir')[0]).toEqual(['karMarj', false])
  })

  it('bolumSirasiniGunceller', async () => {
    const wrapper = mountPanel()

    await wrapper.find('[data-test="ozellestirme-asagi-nakit"]').trigger('click')

    expect(wrapper.emitted('sira-degistir')[0][0]).toEqual([
      'alacakVerecek',
      'nakit',
      'karMarj',
      'faturaSiparis'
    ])
  })

  it('sifirlaVarsayilanDuzeneDoner', async () => {
    const wrapper = mountPanel({ gorunurBolumler: ['nakit', 'faturaSiparis'] })

    await wrapper.find('[data-test="ozellestirme-sifirla"]').trigger('click')

    expect(wrapper.emitted('sifirla')).toHaveLength(1)
  })

  it('enAzBirBolumKalmali', () => {
    const wrapper = mountPanel({ gorunurBolumler: ['nakit'] })

    const onay = wrapper.find('[data-test="ozellestirme-gorunurluk-nakit"]')
    expect(onay.attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-test="ozellestirme-en-az-bir"]').exists()).toBe(true)
  })

  it('kaydetButonuOlayYayar', async () => {
    const wrapper = mountPanel()

    await wrapper.find('[data-test="ozellestirme-kaydet"]').trigger('click')

    expect(wrapper.emitted('kaydet')).toHaveLength(1)
  })

  it('klavyeIlePanelKapanir', () => {
    const wrapper = mountPanel()

    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }))

    expect(wrapper.emitted('kapat')).toHaveLength(1)
  })

  it('odak panel icine tasinir, Tab dongude kalir ve kapaninca geri doner', async () => {
    const acan = document.createElement('button')
    document.body.appendChild(acan)
    acan.focus()
    expect(document.activeElement).toBe(acan)

    const wrapper = mount(KokpitOzellestirme, {
      attachTo: document.body,
      global: { plugins: [i18n] },
      props: {
        bolumler: BOLUMLER,
        gorunurBolumler: [...BOLUMLER],
        kaydediliyor: false
      }
    })
    await nextTick()
    await nextTick()

    const panel = wrapper.find('.ozellestirme-panel').element
    expect(panel.getAttribute('role')).toBe('dialog')
    expect(panel.contains(document.activeElement)).toBe(true)

    const odaklar = Array.from(panel.querySelectorAll('button:not([disabled]), input:not([disabled])'))
    expect(odaklar.length).toBeGreaterThan(1)
    const ilk = odaklar[0]
    const son = odaklar[odaklar.length - 1]

    son.focus()
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab' }))
    expect(document.activeElement).toBe(ilk)

    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab', shiftKey: true }))
    expect(document.activeElement).toBe(son)

    // Panel disina odaklanmis olsa bile Tab geri panel icine ceker.
    acan.focus()
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab' }))
    expect(document.activeElement).toBe(ilk)

    wrapper.unmount()
    expect(document.activeElement).toBe(acan)
    acan.remove()
  })
})
