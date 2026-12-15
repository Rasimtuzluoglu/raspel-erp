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
    // Kategori, gelir/gider, en çok satanlar, kasa/banka, stok = 5 kart iskeleti.
    expect(wrapper.findAll('.grafik-iskelet')).toHaveLength(5)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)
  })

  it('bos veya sifir veride bos durum gosterir; hedef/butce kartlarini gizler', () => {
    const wrapper = mountGrafikler({
      grafikler: {
        kategoriSatislari: [{ kategori: 'Gıda', tutar: 0 }],
        aylikGelirGider: [{ ay: '2026-12', gelir: 0, gider: 0 }],
        enCokSatanlar: [{ stokAd: 'Ürün', stokKodu: 'X', satisMiktari: 0 }],
        kasaBanka: { kasa: 0, banka: 0 },
        stokDegeri: { toplamDeger: 0, kritikAdet: 0, kategoriler: [] },
        hedef: { ciro: 0, gerceklesen: 0, kar: 0, hedefKar: 0 },
        butceGerceklesen: []
      }
    })

    expect(wrapper.find('[data-test="grafik-kategori-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-gelir-gider-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-en-cok-satan-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-kasa-banka-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-stok-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)
    expect(wrapper.findComponent(BuyukGrafik).exists()).toBe(false)
    expect(wrapper.find('[data-test="grafik-hedef-karti"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="grafik-butce-karti"]').exists()).toBe(false)
    // Tek başına kalan stok kartı 12 kolonu kaplar.
    expect(wrapper.find('[data-test="grafik-stok-karti"]').classes()).toContain('grafik-kart--12')
  })

  it('en cok satan, kasa/banka, stok, hedef ve butce kartlarini gercek alanlarla gosterir', () => {
    const wrapper = mountGrafikler({
      grafikler: {
        ...grafikVerisi(),
        enCokSatanlar: [
          { stokAd: 'MDF Lam 18mm', stokKodu: 'MDF-18', satisMiktari: 255 },
          { stokAd: 'Karton Kutu 30x20', stokKodu: 'KTN-30', satisMiktari: 222 }
        ],
        kasaBanka: { kasa: 80110.5, banka: 48777 },
        stokDegeri: {
          toplamDeger: 177535,
          kritikAdet: 2,
          kategoriler: [
            { kategori: 'Gıda', deger: 95080, adet: 5 },
            { kategori: 'Ambalaj', deger: 20535, adet: 3 }
          ]
        },
        hedef: { ciro: 100000, gerceklesen: 45000, kar: 20000, hedefKar: 50000 },
        butceGerceklesen: [{ kategori: 'Pazarlama', butce: 10000, gerceklesen: 12000 }]
      }
    })

    const enCok = wrapper.find('[data-test="en-cok-satanlar-grafik"]')
    expect(enCok.exists()).toBe(true)
    expect(enCok.findAll('.yatay-bar-satir')).toHaveLength(2)
    expect(enCok.find('.yatay-bar-rozet--ilk').text()).toBe('1')
    expect(enCok.text()).toContain('MDF Lam 18mm')
    expect(enCok.text()).toContain('MDF-18')
    expect(enCok.text()).toContain('255')
    expect(wrapper.find('[data-test="grafik-en-cok-satan-karti"]').text()).toContain('477')

    const kasa = wrapper.find('[data-test="kasa-banka-donut"]')
    expect(kasa.exists()).toBe(true)
    expect(kasa.findAll('.donut-segment')).toHaveLength(2)
    expect(kasa.text()).toContain('Kasa')
    expect(kasa.text()).toContain('Banka')
    expect(kasa.text()).toContain('%62,2')

    const stok = wrapper.find('[data-test="stok-deger-grafik"]')
    expect(stok.exists()).toBe(true)
    expect(stok.findAll('.yatay-bar-satir')).toHaveLength(2)
    expect(stok.text()).toContain('Gıda')
    const stokKarti = wrapper.find('[data-test="grafik-stok-karti"]')
    expect(stokKarti.text()).toContain('177.535,00')
    expect(stokKarti.text()).toContain('2 kritik kalem')
    // Son satırda 3 kart var → her biri 4 kolon.
    expect(stokKarti.classes()).toContain('grafik-kart--4')

    expect(wrapper.find('[data-test="hedef-ciro-gauge"]').text()).toContain('%45')
    expect(wrapper.find('[data-test="hedef-kar-gauge"]').text()).toContain('%40')
    const butce = wrapper.find('[data-test="grafik-butce-karti"]')
    expect(butce.exists()).toBe(true)
    expect(butce.findAll('.butce-satir')).toHaveLength(1)
    expect(butce.text()).toContain('Pazarlama')
    expect(butce.find('.butce-dolgu--asiri').exists()).toBe(true)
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
