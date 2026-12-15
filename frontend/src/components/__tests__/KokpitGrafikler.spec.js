import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import i18n from '../../i18n.js'
import KokpitGrafikler from '../dashboard/kokpit/KokpitGrafikler.vue'
import BuyukGrafik from '../dashboard/kokpit/BuyukGrafik.vue'

const mountGrafikler = (props = {}) => mount(KokpitGrafikler, {
  global: { plugins: [i18n] },
  props: {
    grafikler: null,
    yukleniyor: false,
    hata: null,
    paraBirimi: 'TRY',
    ...props
  }
})

const grafikVerisi = () => ({
  kategoriSatislari: [
    { kategori: 'Gıda', tutar: 1000 },
    { kategori: 'Ambalaj', tutar: 500 },
    { kategori: 'Yapı', tutar: 300 },
    { kategori: 'Kategorisiz', tutar: 200 },
    { kategori: 'Kırtasiye', tutar: 100 },
    { kategori: 'Temizlik', tutar: 50 },
    { kategori: 'Diğer İş', tutar: 50 }
  ],
  aylikGelirGider: [
    { ay: '2026-12', gelir: 1500, gider: 0 },
    { ay: '2026-11', gelir: 1000, gider: 400 }
  ]
})

describe('KokpitGrafikler', () => {
  it('kategori donutunu (ilk 5 + diger) ve aylik gelir/gider grafigini gosterir', () => {
    const wrapper = mountGrafikler({ grafikler: grafikVerisi() })

    const donut = wrapper.find('[data-test="satis-kategorileri-donut"]')
    expect(donut.exists()).toBe(true)
    expect(donut.findAll('.donut-segment')).toHaveLength(6)
    expect(donut.findAll('.donut-lejant-oge')).toHaveLength(6)
    expect(donut.text()).toContain('Gıda')
    expect(donut.text()).toContain('Diğer')
    expect(donut.text()).toContain('%45,5')
    expect(donut.find('.donut-lejant-deger').text()).toContain('1.000,00')
    expect(donut.find('.donut-gorsel').attributes('role')).toBe('img')

    const grafik = wrapper.findComponent(BuyukGrafik)
    expect(grafik.exists()).toBe(true)
    const etiketler = grafik.props('etiketler')
    expect(etiketler).toHaveLength(2)
    const seriler = grafik.props('seriler')
    expect(seriler).toHaveLength(2)
    // Aylar kronolojik sıralanır; gelir/gider gerçek veriden gelir.
    expect(seriler[0].degerler).toEqual([1000, 1500])
    expect(seriler[1].degerler).toEqual([400, 0])
    expect(seriler[0].renk).toBe('var(--accent)')
    expect(seriler[1].renk).toBe('var(--danger)')
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').text()).toContain('Gelir')
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').text()).toContain('Gider')
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').text()).toContain('2.500,00')
  })

  it('tek kategoride yuzde yuz dilim ve merkez toplam gosterir', () => {
    const wrapper = mountGrafikler({
      grafikler: {
        kategoriSatislari: [{ kategori: 'Kategorisiz', tutar: 500 }],
        aylikGelirGider: []
      }
    })

    const donut = wrapper.find('[data-test="satis-kategorileri-donut"]')
    expect(donut.findAll('.donut-segment')).toHaveLength(1)
    expect(donut.text()).toContain('Kategorisiz')
    expect(donut.find('.donut-lejant-pay').text()).toBe('%100')
  })

  it('yuklenirken iskelet gosterir', () => {
    const wrapper = mountGrafikler({ yukleniyor: true })

    expect(wrapper.find('[data-test="kokpit-grafikler"]').attributes('aria-busy')).toBe('true')
    expect(wrapper.findAll('.grafik-iskelet')).toHaveLength(2)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)
  })

  it('bos veya sifir veride bos durum gosterir', () => {
    const wrapper = mountGrafikler({
      grafikler: {
        kategoriSatislari: [{ kategori: 'Gıda', tutar: 0 }],
        aylikGelirGider: [{ ay: '2026-12', gelir: 0, gider: 0 }]
      }
    })

    expect(wrapper.find('[data-test="grafik-kategori-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-gelir-gider-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)
    expect(wrapper.findComponent(BuyukGrafik).exists()).toBe(false)
  })

  it('hata durumunda zarif hata gosterir ve yenile olayi yayar', async () => {
    const wrapper = mountGrafikler({ hata: 'grafik yok' })

    const hata = wrapper.find('[data-test="grafik-kategori-hata"]')
    expect(hata.exists()).toBe(true)
    expect(hata.attributes('role')).toBe('alert')
    expect(wrapper.find('[data-test="grafik-gelir-gider-hata"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)

    await hata.find('.grafik-yenile').trigger('click')
    expect(wrapper.emitted('yenile')).toHaveLength(1)
  })
})
