import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import YatayBarGrafik from '../dashboard/kokpit/YatayBarGrafik.vue'

const ogeler = [
  { anahtar: 'A', etiket: 'Karton Kutu', altEtiket: 'KTN-30', deger: 222, ikinciEtiket: '3 adet' },
  { anahtar: 'B', etiket: 'MDF Lam 18mm', altEtiket: 'MDF-18', deger: 255, ikinciEtiket: '5 adet' },
  { anahtar: 'C', etiket: 'Sunta 16mm', altEtiket: 'SUNTA-16', deger: 80 }
]

describe('YatayBarGrafik', () => {
  it('ogeleri buyukten kucuge siralar, ilk sirayi vurgular ve oranlari hesaplar', () => {
    const wrapper = mount(YatayBarGrafik, {
      props: { ogeler, birimEtiketi: 'adet' }
    })

    const satirlar = wrapper.findAll('.yatay-bar-satir')
    expect(satirlar).toHaveLength(3)
    expect(satirlar[0].text()).toContain('MDF Lam 18mm')
    expect(satirlar[0].find('.yatay-bar-rozet').text()).toBe('1')
    expect(satirlar[0].classes()).toContain('yatay-bar-satir--ilk')
    expect(satirlar[0].find('.yatay-bar-rozet').classes()).toContain('yatay-bar-rozet--ilk')
    expect(satirlar[1].find('.yatay-bar-rozet').text()).toBe('2')
    expect(satirlar[0].attributes('tabindex')).toBe('0')
    // İlk bar en büyük değere göre tam genişlik (oran 1).
    expect(satirlar[0].find('.yatay-bar-dolgu').attributes('style')).toContain('--bar-oran: 1')
    expect(wrapper.text()).toContain('255')
    expect(wrapper.text()).toContain('adet')
  })

  it('ipucu ve aria-label tutar, yuzde ve ikinci degeri icerir', () => {
    const wrapper = mount(YatayBarGrafik, { props: { ogeler, birimEtiketi: 'adet' } })
    const ilk = wrapper.findAll('.yatay-bar-satir')[0]

    expect(ilk.find('.yatay-bar-ipucu').text()).toContain('MDF Lam 18mm')
    expect(ilk.find('.yatay-bar-ipucu').text()).toContain('%45,8')
    expect(ilk.find('.yatay-bar-ipucu').text()).toContain('5 adet')
    const aria = ilk.attributes('aria-label')
    expect(aria).toContain('MDF Lam 18mm (MDF-18)')
    expect(aria).toContain('255 adet')
    expect(aria).toContain('%45,8')
  })

  it('para biciminde tutarlari para birimiyle gosterir ve limit uygular', () => {
    const wrapper = mount(YatayBarGrafik, {
      props: {
        ogeler: [
          { anahtar: '1', etiket: 'Gıda', deger: 95080 },
          { anahtar: '2', etiket: 'Ambalaj', deger: 20535 }
        ],
        degerBicimi: 'para',
        paraBirimi: 'TRY',
        limit: 1
      }
    })

    expect(wrapper.findAll('.yatay-bar-satir')).toHaveLength(1)
    expect(wrapper.find('.yatay-bar-deger').text()).toContain('95.080,00')
    expect(wrapper.find('.yatay-bar-deger').text()).toContain('₺')
  })

  it('bos veride bos durum gosterir', () => {
    const wrapper = mount(YatayBarGrafik, { props: { ogeler: [], bosMetin: 'Veri yok' } })
    expect(wrapper.find('[data-test="yatay-bar-bos"]').text()).toBe('Veri yok')
    expect(wrapper.find('.yatay-bar-satir').exists()).toBe(false)
  })
})
