import { describe, it, expect, vi, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import PanelKart from '../PanelKart.vue'
import KpiKart from '../KpiKart.vue'
import MiniTablo from '../dashboard/kokpit/MiniTablo.vue'
import MikroGrafik from '../dashboard/kokpit/MikroGrafik.vue'

describe('kokpit çekirdek görselleri', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('panelKartBaslikVeHataGosterir', () => {
    const wrapper = mount(PanelKart, {
      props: { baslik: 'Nakit', hata: 'Veri alınamadı' },
      slots: { default: '<p>içerik</p>' }
    })

    expect(wrapper.text()).toContain('Nakit')
    expect(wrapper.find('.panel-kart-hata').attributes('role')).toBe('alert')
    expect(wrapper.text()).toContain('Veri alınamadı')
    expect(wrapper.find('.panel-kart-govde').exists()).toBe(false)
  })

  it('panelKartYukleniyorDurumundaIskeletGosterir', () => {
    const wrapper = mount(PanelKart, {
      props: { baslik: 'Nakit', yukleniyor: true },
      slots: { default: '<p>içerik</p>' }
    })

    expect(wrapper.find('.panel-kart-iskelet').exists()).toBe(true)
    expect(wrapper.find('.panel-kart-govde').exists()).toBe(false)
  })

  it('panelKart baslik seviyesi ve cok satir sinifini destekler', () => {
    const varsayilan = mount(PanelKart, { props: { baslik: 'Nakit' } })
    expect(varsayilan.find('.panel-kart-baslik').element.tagName).toBe('H2')

    const altSeviye = mount(PanelKart, {
      props: { baslik: 'Nakit & Likidite', headingLevel: 3, baslikCokSatir: true }
    })
    expect(altSeviye.find('.panel-kart-baslik').element.tagName).toBe('H3')
    // Kök shadcn Card bileşeni; sınıflar Card'ın kök elemanında birleşir.
    expect(altSeviye.find('.panel-kart').classes()).toContain('panel-kart--baslik-cok-satir')
    expect(altSeviye.find('.panel-kart').classes()).toContain('panel-kart--standart')
  })

  it('kpiKartPremiumDegisimVeKritikTasiyor', () => {
    const wrapper = mount(KpiKart, {
      props: {
        varyant: 'premium',
        baslik: 'Net Nakit',
        deger: 1234.5,
        degisimYuzde: 12.3,
        kritik: true,
        sparkline: [1, 2, 3],
        paraBirimi: 'TRY',
        bicim: 'para'
      }
    })

    expect(wrapper.text()).toContain('1.234,50')
    expect(wrapper.text()).toContain('+12,3%')
    expect(wrapper.classes()).toContain('kpi-kart--kritik')
    expect(wrapper.find('.kpi-kritik').exists()).toBe(true)
    expect(wrapper.findComponent(MikroGrafik).exists()).toBe(true)
  })

  it('kpiKartPremiumTersYondeRenkDegistirir', () => {
    const wrapper = mount(KpiKart, {
      props: {
        varyant: 'premium',
        baslik: 'Vadesi Geçen',
        deger: 500,
        degisimYuzde: 10,
        ters: true
      }
    })

    expect(wrapper.find('.kpi-trend').classes())
      .toContain('kpi-trend--kotu')
  })

  it('miniTabloSatirSecmeOlayiYayar', async () => {
    const satirlar = [
      { id: 1, ad: 'Müşteri A', tutar: 100 },
      { id: 2, ad: 'Müşteri B', tutar: 200 }
    ]
    const wrapper = mount(MiniTablo, {
      props: {
        kolonlar: [
          { anahtar: 'ad', etiket: 'Ad' },
          { anahtar: 'tutar', etiket: 'Tutar', hiza: 'sag', bicim: 'para' }
        ],
        satirlar
      }
    })

    expect(wrapper.findAll('tbody tr')).toHaveLength(2)
    expect(wrapper.text()).toContain('100,00')
    await wrapper.find('tbody tr').trigger('click')
    expect(wrapper.emitted('satir-sec')[0][0]).toEqual(satirlar[0])
    expect(wrapper.find('tbody tr').attributes('tabindex')).toBe('0')
  })

  it('miniTabloBosBaslikIcinErisilebilirEtiketKullanir', () => {
    const wrapper = mount(MiniTablo, {
      props: {
        kolonlar: [
          { anahtar: 'ad', etiket: 'Ad' },
          { anahtar: 'islem', etiket: '', erisilebilirEtiket: 'İşlem' }
        ],
        satirlar: [{ id: 1, ad: 'Müşteri A', islem: 'Git' }]
      }
    })

    const basliklar = wrapper.findAll('th')
    expect(basliklar).toHaveLength(2)
    expect(basliklar[1].find('.mini-tablo-gizli-metin').text()).toBe('İşlem')
    expect(basliklar[1].attributes('scope')).toBe('col')
  })

  it('miniTabloBosMetinGosterir', () => {
    const wrapper = mount(MiniTablo, {
      props: { kolonlar: [], satirlar: [], bosMetin: 'Kayıt yok' }
    })

    expect(wrapper.find('[data-test="mini-tablo-bos"]').text()).toBe('Kayıt yok')
  })

  it('mikroGrafikBosVerideCizmez', () => {
    const wrapper = mount(MikroGrafik, { props: { seriler: [] } })

    expect(wrapper.find('svg').exists()).toBe(false)
    expect(wrapper.find('.mikro-grafik-bos').exists()).toBe(true)
  })

  it('mikroGrafikSeriCizer', () => {
    const wrapper = mount(MikroGrafik, { props: { seriler: [1, 2, 3, 4] } })

    expect(wrapper.find('svg').exists()).toBe(true)
    expect(wrapper.find('polyline').attributes('points')).toBeTruthy()
    expect(wrapper.find('polygon').exists()).toBe(true)
  })

  it('mikroGrafikBarTipiCizer', () => {
    const wrapper = mount(MikroGrafik, {
      props: { tip: 'bar', seriler: [1, 2, 3] }
    })

    expect(wrapper.findAll('rect')).toHaveLength(3)
  })

  it('reducedMotionIleAnimasyonKapali', () => {
    vi.spyOn(window, 'matchMedia').mockImplementation((query) => ({
      matches: query.includes('prefers-reduced-motion'),
      media: query,
      onchange: null,
      addListener: vi.fn(),
      removeListener: vi.fn(),
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
      dispatchEvent: vi.fn()
    }))

    const wrapper = mount(PanelKart, {
      props: { baslik: 'Nakit', yukleniyor: true }
    })

    expect(wrapper.find('.panel-kart').classes()).toContain('panel-kart--sakin')
  })
})
