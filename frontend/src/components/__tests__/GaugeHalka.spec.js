import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import GaugeHalka from '../dashboard/kokpit/GaugeHalka.vue'

describe('GaugeHalka', () => {
  it('yuzde degerini, etiketi ve alt metinleri gosterir', () => {
    const wrapper = mount(GaugeHalka, {
      props: {
        yuzde: 45,
        etiket: 'Ciro',
        degerMetni: '45.000,00 ₺',
        hedefMetni: '/ 100.000,00 ₺',
        ton: 'bilgi'
      }
    })

    expect(wrapper.find('.gauge-merkez-deger').text()).toBe('%45')
    expect(wrapper.find('.gauge-merkez-etiket').text()).toBe('Ciro')
    expect(wrapper.find('.gauge-alt').text()).toContain('45.000,00')
    expect(wrapper.find('.gauge-alt').text()).toContain('/ 100.000,00')
    expect(wrapper.find('.gauge-dolgu').classes()).toContain('gauge-ton--bilgi')
    expect(wrapper.find('.gauge-gorsel').attributes('role')).toBe('img')
    expect(wrapper.find('.gauge-gorsel').attributes('aria-label')).toContain('Ciro')
    expect(wrapper.find('.gauge-gorsel').attributes('aria-label')).toContain('%45')
  })

  it('yuzdeyi 0-100 araligina sinirlar', () => {
    const ust = mount(GaugeHalka, { props: { yuzde: 140 } })
    expect(ust.find('.gauge-merkez-deger').text()).toBe('%100')
    const alt = mount(GaugeHalka, { props: { yuzde: -20 } })
    expect(alt.find('.gauge-merkez-deger').text()).toBe('%0')
    const bozuk = mount(GaugeHalka, { props: { yuzde: 'gecersiz' } })
    expect(bozuk.find('.gauge-merkez-deger').text()).toBe('%0')
  })

  it('dolgu stilini CSS degiskenleriyle verir', () => {
    const wrapper = mount(GaugeHalka, { props: { yuzde: 50 } })
    const stil = wrapper.find('.gauge-dolgu').attributes('style')
    expect(stil).toContain('--gauge-cevre')
    expect(stil).toContain('--gauge-offset')
    expect(wrapper.find('.gauge-alt').exists()).toBe(false)
  })
})
