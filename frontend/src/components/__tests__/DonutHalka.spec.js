import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import DonutHalka from '../dashboard/kokpit/DonutHalka.vue'

const dilimler = [
  { anahtar: 'KESILDI', etiket: 'Kesildi', deger: 22, ton: 'ana' },
  { anahtar: 'VADESI_GECEN', etiket: 'Vadesi Geçen', deger: 10, ton: 'kritik' },
  { anahtar: 'TAHSIL_EDILDI', etiket: 'Tahsil Edildi', deger: 12, ton: 'olumlu' },
  { anahtar: 'TEKLIF', etiket: 'Teklif', deger: 0, ton: 'bilgi' }
]

describe('DonutHalka', () => {
  it('pozitif dilimleri halka olarak cizer ve sifirlari atlar', () => {
    const wrapper = mount(DonutHalka, {
      props: { dilimler, merkezEtiket: 'fatura' }
    })

    expect(wrapper.find('svg').exists()).toBe(true)
    const segmentler = wrapper.findAll('.donut-segment')
    expect(segmentler).toHaveLength(3)
    expect(wrapper.findAll('.donut-iz')).toHaveLength(1)
    expect(segmentler[0].classes()).toContain('donut-ton--ana')
    expect(segmentler[1].classes()).toContain('donut-ton--kritik')
    expect(wrapper.find('.donut-ton--bilgi').exists()).toBe(false)
    // Tüm dilimlerin toplamı merkezde ve lejantta görünür.
    expect(wrapper.find('.donut-merkez-deger').text()).toBe('44')
    expect(wrapper.find('.donut-merkez-etiket').text()).toBe('fatura')
    expect(wrapper.text()).toContain('Kesildi')
    expect(wrapper.text()).toContain('22')
    expect(wrapper.findAll('.donut-lejant-oge')).toHaveLength(3)
  })

  it('erisilebilirlik icin ozet aria-label uretir', () => {
    const wrapper = mount(DonutHalka, { props: { dilimler } })
    const gorsel = wrapper.find('.donut-gorsel')

    expect(gorsel.attributes('role')).toBe('img')
    expect(gorsel.attributes('aria-label')).toContain('Kesildi: 22')
    expect(gorsel.attributes('aria-label')).toContain('Vadesi Geçen: 10')
    expect(wrapper.find('svg').attributes('aria-hidden')).toBe('true')
  })

  it('ozel aria-label verilirse onu kullanir', () => {
    const wrapper = mount(DonutHalka, {
      props: { dilimler, ariaLabel: 'Fatura durum dağılımı' }
    })
    expect(wrapper.find('.donut-gorsel').attributes('aria-label')).toBe('Fatura durum dağılımı')
  })

  it('bilinmeyen tonu ana tonuna duser', () => {
    const wrapper = mount(DonutHalka, {
      props: { dilimler: [{ anahtar: 'X', etiket: 'X', deger: 5, ton: 'yok' }] }
    })
    expect(wrapper.find('.donut-segment').classes()).toContain('donut-ton--ana')
  })

  it('dilim altMetin tasirsa lejantta payin yaninda ve ozet aria-labelinde gosterir', () => {
    const wrapper = mount(DonutHalka, {
      props: {
        dilimler: [
          { anahtar: 'NAKIT', etiket: 'Nakit', deger: 600, ton: 'ana', altMetin: '3 adet' },
          { anahtar: 'KART', etiket: 'Kart', deger: 400, ton: 'bilgi' }
        ]
      }
    })

    expect(wrapper.find('[data-test="donut-lejant-NAKIT"] .donut-lejant-pay').text()).toBe('%60 · 3 adet')
    expect(wrapper.find('[data-test="donut-lejant-KART"] .donut-lejant-pay').text()).toBe('%40')
    expect(wrapper.find('.donut-gorsel').attributes('aria-label')).toContain('Nakit: 600 (%60, 3 adet)')
    expect(wrapper.find('.donut-gorsel').attributes('aria-label')).toContain('Kart: 400 (%40)')
  })

  it('lejant gosterilmeden de ozet ve halka kalir', () => {
    const wrapper = mount(DonutHalka, {
      props: { dilimler, lejantGoster: false }
    })
    expect(wrapper.find('.donut-lejant').exists()).toBe(false)
    expect(wrapper.findAll('.donut-segment')).toHaveLength(3)
    expect(wrapper.find('[data-test="donut-halka"]').exists()).toBe(true)
  })

  it('veri yoksa veya tum degerler sifirsa bos durum gosterir', () => {
    const bos = mount(DonutHalka, { props: { dilimler: [], bosMetin: 'Veri yok' } })
    expect(bos.find('[data-test="donut-bos"]').text()).toBe('Veri yok')
    expect(bos.find('svg').exists()).toBe(false)

    const sifir = mount(DonutHalka, {
      props: { dilimler: [{ anahtar: 'A', etiket: 'A', deger: 0 }], bosMetin: 'Kayıt yok' }
    })
    expect(sifir.find('[data-test="donut-bos"]').exists()).toBe(true)
    expect(sifir.find('.donut-lejant').exists()).toBe(false)
  })

  it('tek dilimde halkayi tam cevre olarak cizer', () => {
    const wrapper = mount(DonutHalka, {
      props: { dilimler: [{ anahtar: 'TEK', etiket: 'Tek', deger: 4, ton: 'ana' }] }
    })
    const segment = wrapper.find('.donut-segment')
    expect(segment.exists()).toBe(true)
    const [uzunluk, bosluk] = segment.attributes('stroke-dasharray').split(' ').map(Number)
    expect(uzunluk).toBeGreaterThan(0)
    expect(bosluk).toBe(0)
    expect(segment.attributes('stroke-dashoffset')).toBe('0.00')
    expect(wrapper.find('.donut-lejant-pay').text()).toBe('%100')
  })

  it('para biciminde tutar, yuzde ve gradyan tanimlari uretir', () => {
    const wrapper = mount(DonutHalka, {
      props: { dilimler, degerBicimi: 'para', paraBirimi: 'TRY', merkezEtiket: 'Toplam' }
    })

    // Her görünür dilim için ayrı gradyan tanımı (3 pozitif dilim).
    expect(wrapper.findAll('linearGradient')).toHaveLength(3)
    expect(wrapper.findAll('.donut-segment').every((s) => s.attributes('style').includes('url(#'))).toBe(true)
    const lejant = wrapper.find('.donut-lejant')
    expect(lejant.text()).toContain('%')
    expect(lejant.text()).toContain('₺')
    expect(wrapper.find('.donut-gorsel').attributes('aria-label')).toContain('%50')
    expect(wrapper.find('.donut-merkez-etiket').text()).toBe('Toplam')
  })

  it('lejant uzerine gelince/odaklaninca dilimi one cikarir', async () => {
    const wrapper = mount(DonutHalka, { props: { dilimler } })
    const ilkLejant = wrapper.find('[data-test="donut-lejant-KESILDI"]')

    await ilkLejant.trigger('mouseenter')
    expect(wrapper.find('.donut-halka').classes()).toContain('donut-halka--aktif')
    expect(wrapper.findAll('.donut-segment')[0].classes()).toContain('donut-segment--aktif')
    expect(ilkLejant.attributes('aria-pressed')).toBe('true')
    // Aktif dilim merkezde kendi tutarı + yüzdesiyle gösterilir.
    expect(wrapper.find('.donut-merkez-deger').text()).toBe('22')
    expect(wrapper.find('.donut-merkez-etiket').text()).toContain('Kesildi')
    expect(wrapper.find('.donut-merkez-etiket').text()).toContain('%50')

    await ilkLejant.trigger('mouseleave')
    expect(wrapper.find('.donut-halka').classes()).not.toContain('donut-halka--aktif')
    expect(wrapper.find('.donut-merkez-deger').text()).toBe('44')

    await ilkLejant.trigger('click')
    expect(ilkLejant.attributes('aria-pressed')).toBe('true')
    await ilkLejant.trigger('click')
    expect(ilkLejant.attributes('aria-pressed')).toBe('false')
  })
})
