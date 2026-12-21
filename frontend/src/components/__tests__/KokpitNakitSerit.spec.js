import { describe, it, expect } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import i18n from '../../i18n.js'
import KokpitNakitSerit from '../dashboard/kokpit/KokpitNakitSerit.vue'
import BuyukGrafik from '../dashboard/kokpit/BuyukGrafik.vue'

const t = (anahtar) => i18n.global.t(anahtar)

const projeksiyon = (bitis = 140000) => ({
  baslangicBakiyesi: 120000,
  toplamBeklenenGiris: 5000,
  toplamBeklenenCikis: 3000,
  tahminiBitisBakiyesi: bitis,
  gunSayisi: 30,
  gunluk: [
    { tarih: '2026-11-27', kumulatif: 120000 },
    { tarih: '2026-11-28', kumulatif: 130000 },
    { tarih: '2026-11-29', kumulatif: bitis }
  ]
})

const mountSerit = (props = {}) => mount(KokpitNakitSerit, {
  global: {
    plugins: [i18n],
    stubs: { 'router-link': RouterLinkStub }
  },
  props: {
    projeksiyon: projeksiyon(),
    paraBirimi: 'TRY',
    ...props
  }
})

describe('KokpitNakitSerit', () => {
  it('baslik, deger, grafik ve detay linkini gosterir', () => {
    const wrapper = mountSerit()

    expect(wrapper.find('[data-test="kokpit-nakit-serit"]').exists()).toBe(true)
    expect(wrapper.find('.nakit-serit-baslik').text()).toBe(t('dashboard.kokpitNakitSeritBaslik'))
    expect(wrapper.find('.nakit-serit-deger').text()).toContain('140.000,00')
    expect(wrapper.find('[data-test="kokpit-nakit-serit-grafik"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-nakit-serit-detay"]').exists()).toBe(true)
    expect(wrapper.findComponent(RouterLinkStub).props('to')).toBe('/kasa')
  })

  it('guvenli bant icinde yesil tonu uygular', () => {
    const wrapper = mountSerit({ projeksiyon: projeksiyon(30000) })

    const durum = wrapper.find('.nakit-serit-durum')
    expect(durum.text()).toBe(t('dashboard.kokpitNakitSeritBantta'))
    expect(durum.classes()).toContain('nakit-serit-durum--iyi')
    expect(durum.find('.pi-check-circle').exists()).toBe(true)
  })

  it('guvenli bant ustunde yesil tonu uygular (risk degil)', () => {
    const wrapper = mountSerit({ projeksiyon: projeksiyon(80000) })

    const durum = wrapper.find('.nakit-serit-durum')
    expect(durum.text()).toBe(t('dashboard.kokpitNakitSeritUstunde'))
    expect(durum.classes()).toContain('nakit-serit-durum--iyi')
    expect(durum.find('.pi-check-circle').exists()).toBe(true)
  })

  it('sifirin altinda uyari tonunu uygular', () => {
    const wrapper = mountSerit({ projeksiyon: projeksiyon(-10000) })

    const durum = wrapper.find('.nakit-serit-durum')
    expect(durum.text()).toBe(t('dashboard.kokpitNakitSeritAltinda'))
    expect(durum.classes()).toContain('nakit-serit-durum--risk')
    expect(durum.find('.pi-exclamation-triangle').exists()).toBe(true)
  })

  it('negatif projeksiyonda aciklayici not ve Tahsilat Merkezine Git CTA gosterir', () => {
    const wrapper = mountSerit({ projeksiyon: projeksiyon(-10000) })

    const uyari = wrapper.find('[data-test="nakit-projeksiyon-uyari"]')
    expect(uyari.exists()).toBe(true)
    expect(uyari.text()).toContain(t('dashboard.kokpitNakitNegatifNot'))
    const cta = wrapper.find('[data-test="nakit-projeksiyon-tahsilat-cta"]')
    expect(cta.exists()).toBe(true)
    expect(cta.text()).toContain(t('dashboard.kokpitNakitTahsilatCta'))
    expect(cta.findComponent(RouterLinkStub).props('to')).toBe('/tahsilat')
  })

  it('pozitif projeksiyonda negatif Uyari CTA gosterilmez', () => {
    const wrapper = mountSerit({ projeksiyon: projeksiyon(140000) })
    expect(wrapper.find('[data-test="nakit-projeksiyon-uyari"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="nakit-projeksiyon-tahsilat-cta"]').exists()).toBe(false)
  })

  it('para birimini degere yansitir', () => {
    const wrapper = mountSerit({ paraBirimi: 'USD' })

    expect(wrapper.find('.nakit-serit-deger').text()).toContain('$')
  })

  it('grafigi uc y ekseni tikiyle cizer', () => {
    const wrapper = mountSerit()
    const grafik = wrapper.find('[data-test="kokpit-nakit-serit-grafik"]')

    expect(grafik.attributes('aria-label')).toBe(t('dashboard.kokpitNakitSeritGrafikAria'))
    expect(grafik.findAll('.buyuk-grafik-y-etiket')).toHaveLength(3)
  })

  it('buyuk projeksiyon grafigini guvenli bant ve sifir cizgisiyle cizer', () => {
    const wrapper = mountSerit({ projeksiyon: projeksiyon(-10000) })
    const grafik = wrapper.find('[data-test="kokpit-nakit-serit-grafik"]')

    expect(grafik.attributes('style')).toContain('240px')
    expect(grafik.find('.buyuk-grafik-bant').exists()).toBe(true)
    expect(grafik.find('.buyuk-grafik-sifir').exists()).toBe(true)
    expect(wrapper.find('.nakit-serit-meta').text()).toContain('120.000,00')
    // Risk durumunda semantik kirmizi ton + uc deger etiketi.
    expect(wrapper.findComponent(BuyukGrafik).props('seriler')[0].renk).toBe('var(--danger)')
    expect(wrapper.find('.buyuk-grafik-son-etiket').exists()).toBe(true)
    expect(wrapper.find('.buyuk-grafik-son-etiket').classes()).toContain('buyuk-grafik-son-etiket--risk')
  })

  it('grafik serisine Bugun noktasi olarak baslangicBakiyesi eklenir', () => {
    const wrapper = mountSerit()
    const grafik = wrapper.findComponent(BuyukGrafik)
    const etiketler = grafik.props('etiketler')
    const seri = grafik.props('seriler')[0]

    expect(etiketler[0]).toBe(t('dashboard.kokpitNakitBugun'))
    expect(etiketler).toHaveLength(4)
    expect(seri.degerler).toHaveLength(4)
    expect(etiketler).toHaveLength(seri.degerler.length)
    expect(seri.degerler[0]).toBe(120000)
    expect(seri.degerler.slice(1)).toEqual([120000, 130000, 140000])
    expect(seri.degerler.at(-1)).toBe(140000)
  })

  it('baslangicBakiyesi yoksa nakitToplam, o da yoksa ilk kumulatif kullanilir', () => {
    const yedekli = projeksiyon(140000)
    delete yedekli.baslangicBakiyesi
    const wrapper = mountSerit({ projeksiyon: yedekli, nakitToplam: 98765 })
    expect(wrapper.findComponent(BuyukGrafik).props('seriler')[0].degerler[0]).toBe(98765)

    const wrapper2 = mountSerit({ projeksiyon: yedekli })
    expect(wrapper2.findComponent(BuyukGrafik).props('seriler')[0].degerler[0]).toBe(120000)
  })

  it('yetersiz projeksiyon verisinde render edilmez', () => {
    const wrapper = mountSerit({
      projeksiyon: { tahminiBitisBakiyesi: 1, gunluk: [{ kumulatif: 1 }] }
    })

    expect(wrapper.find('[data-test="kokpit-nakit-serit"]').exists()).toBe(false)
  })

  it('yuklenirken ayni yukseklikte iskelet gosterir', () => {
    const wrapper = mountSerit({ projeksiyon: null, yukleniyor: true })

    const serit = wrapper.find('[data-test="kokpit-nakit-serit"]')
    expect(serit.exists()).toBe(true)
    expect(serit.attributes('aria-busy')).toBe('true')
    expect(wrapper.find('.nakit-serit-iskelet').exists()).toBe(true)
    expect(wrapper.find('[data-test="kokpit-nakit-serit-grafik"]').exists()).toBe(false)
    // Iskelet gercek metin sutununun tum satirlarini rezerve eder (CLS).
    for (const parca of ['durum', 'meta', 'band', 'link']) {
      expect(wrapper.find(`.nakit-serit-iskelet--${parca}`).exists(), parca).toBe(true)
    }
  })
})
