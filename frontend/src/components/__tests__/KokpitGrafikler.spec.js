import { describe, it, expect } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import i18n from '../../i18n.js'
import KokpitGrafikler from '../dashboard/kokpit/KokpitGrafikler.vue'
import BuyukGrafik from '../dashboard/kokpit/BuyukGrafik.vue'
import DonutHalka from '../dashboard/kokpit/DonutHalka.vue'
import { formatGunAy, formatPara } from '../../utils/format.js'

const mountGrafikler = (props = {}) => mount(KokpitGrafikler, {
  global: {
    plugins: [i18n],
    stubs: { 'router-link': RouterLinkStub }
  },
  props: {
    grafikler: null,
    yukleniyor: false,
    hata: null,
    paraBirimi: 'TRY',
    ...props
  }
})

// "Tüm grafikler" arkasındaki ikincil kartları açar.
const tumGrafikleriAc = async (wrapper) => {
  await wrapper.find('[data-test="kokpit-tum-grafikler"]').trigger('click')
  return wrapper
}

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

  it('yuklenirken iskelet gosterir', async () => {
    const wrapper = mountGrafikler({ yukleniyor: true })

    expect(wrapper.find('[data-test="kokpit-grafikler"]').attributes('aria-busy')).toBe('true')
    // Varsayılan görünüm: gelir/gider, kategori, trend, kârlılık = 4 kart iskeleti.
    expect(wrapper.findAll('.grafik-iskelet')).toHaveLength(4)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="gunluk-satis-trendi-grafik"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="odeme-yontemi-donut"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kategori-karliligi-liste"]').exists()).toBe(false)

    // "Tüm grafikler" açılınca kalan 4 kartın iskeleti de gelir (toplam 8).
    await tumGrafikleriAc(wrapper)
    expect(wrapper.findAll('.grafik-iskelet')).toHaveLength(8)
  })

  it('bos veya sifir veride bos durum gosterir; hedef/butce kartlarini gizler', async () => {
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
    expect(wrapper.find('[data-test="grafik-trend-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-kategori-karlilik-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-en-cok-satan-bos"]').exists()).toBe(false)

    await tumGrafikleriAc(wrapper)

    expect(wrapper.find('[data-test="grafik-en-cok-satan-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-kasa-banka-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-stok-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-odeme-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="gunluk-satis-trendi-grafik"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="odeme-yontemi-donut"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kategori-karliligi-liste"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)
    expect(wrapper.findComponent(BuyukGrafik).exists()).toBe(false)
    expect(wrapper.find('[data-test="grafik-hedef-karti"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="grafik-butce-karti"]').exists()).toBe(false)
    // Kasa/Banka (4) + Stok (8) son satırı tamamlar.
    expect(wrapper.find('[data-test="grafik-stok-karti"]').classes()).toContain('grafik-kart--8')
  })

  it('en cok satan, kasa/banka, stok, hedef ve butce kartlarini gercek alanlarla gosterir', async () => {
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
    await tumGrafikleriAc(wrapper)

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
    // Kasa/Banka (4) + Stok (8) satırı tamamlar; hedef ve bütçe 6+6.
    expect(stokKarti.classes()).toContain('grafik-kart--8')
    expect(wrapper.find('[data-test="grafik-hedef-karti"]').classes()).toContain('grafik-kart--6')

    expect(wrapper.find('[data-test="hedef-ciro-gauge"]').text()).toContain('%45')
    expect(wrapper.find('[data-test="hedef-kar-gauge"]').text()).toContain('%40')
    const butce = wrapper.find('[data-test="grafik-butce-karti"]')
    expect(butce.exists()).toBe(true)
    expect(butce.classes()).toContain('grafik-kart--6')
    expect(butce.findAll('.butce-satir')).toHaveLength(1)
    expect(butce.text()).toContain('Pazarlama')
    // Bütçe çubuğu shadcn Progress (role=progressbar) ile çizilir; aşım kırmızı sınıfla işaretlenir.
    expect(butce.find('.butce-iz--asiri').exists()).toBe(true)
    expect(butce.find('[role="progressbar"]').exists()).toBe(true)
  })

  it('ortak grafik renk sozlugu: kasa accent, banka notr; gelir accent, gider danger', async () => {
    const wrapper = mountGrafikler({
      grafikler: {
        ...grafikVerisi(),
        kasaBanka: { kasa: 600, banka: 400 }
      }
    })
    await tumGrafikleriAc(wrapper)

    const kasaBanka = wrapper.findComponent({ name: 'DonutHalka' })
    // İlk DonutHalka satış kategorileri; kasa/banka donutunu data-test ile bul.
    const kasaDonut = wrapper.find('[data-test="kasa-banka-donut"]')
    expect(kasaDonut.exists()).toBe(true)
    expect(kasaBanka.exists()).toBe(true)
    const dilimler = wrapper.findAllComponents(DonutHalka)
      .map((c) => c.props('dilimler'))
      .find((liste) => Array.isArray(liste) && liste.some((d) => d.etiket === 'Kasa'))
    expect(dilimler.map((d) => d.ton)).toEqual(['ana', 'notr'])

    const gelirGider = wrapper.find('[data-test="grafik-gelir-gider-karti"]')
    expect(gelirGider.text()).toContain(i18n.global.t('dashboard.kokpitGelirTahsilat'))
    expect(gelirGider.text()).toContain(i18n.global.t('dashboard.kokpitGiderOdeme'))
  })

  it('hata durumunda zarif hata gosterir ve yenile olayi yayar', async () => {
    const wrapper = mountGrafikler({ hata: 'grafik yok' })

    const hata = wrapper.find('[data-test="grafik-kategori-hata"]')
    expect(hata.exists()).toBe(true)
    expect(hata.attributes('role')).toBe('alert')
    expect(wrapper.find('[data-test="grafik-gelir-gider-hata"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-trend-hata"]').attributes('role')).toBe('alert')
    expect(wrapper.find('[data-test="grafik-kategori-karlilik-hata"]').attributes('role')).toBe('alert')
    expect(wrapper.find('[data-test="odeme-yontemi-donut"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="satis-kategorileri-donut"]').exists()).toBe(false)

    await tumGrafikleriAc(wrapper)
    expect(wrapper.find('[data-test="grafik-odeme-hata"]').attributes('role')).toBe('alert')

    await hata.find('.grafik-yenile').trigger('click')
    expect(wrapper.emitted('yenile')).toHaveLength(1)
  })

  it('son 30 gun satis trendini tarihe gore siralayip toplam ve gunluk ortalama ozetiyle gosterir', () => {
    const wrapper = mountGrafikler({
      grafikler: {
        ...grafikVerisi(),
        gunlukSatisTrendi: [
          { tarih: '2026-11-03', tutar: 3000, adet: 3 },
          { tarih: '2026-11-01', tutar: 1000, adet: 1 },
          { tarih: '2026-11-02', tutar: 0, adet: 0 }
        ]
      }
    })

    const kart = wrapper.find('[data-test="grafik-trend-karti"]')
    expect(kart.exists()).toBe(true)
    expect(kart.text()).toContain(i18n.global.t('dashboard.kokpitGunlukSatisTrendi'))

    const grafik = wrapper.find('[data-test="gunluk-satis-trendi-grafik"]')
    expect(grafik.exists()).toBe(true)
    const bilesen = wrapper.findAllComponents(BuyukGrafik).find((b) => b.attributes('data-test') === 'gunluk-satis-trendi-grafik')
    // Trend günlük BAR grafiği olarak çizilir; tek seri accent renktedir.
    expect(bilesen.props('tip')).toBe('bar')
    expect(bilesen.props('seriler')).toHaveLength(1)
    expect(bilesen.props('seriler')[0].degerler).toEqual([1000, 0, 3000])
    expect(bilesen.props('seriler')[0].renk).toBe('var(--accent)')
    expect(bilesen.props('seriler')[0].dolgu).toBeFalsy()
    // Tarih etiketleri kronolojik ve gün/ay biçiminde.
    expect(bilesen.props('etiketler')).toEqual([
      formatGunAy('2026-11-01'),
      formatGunAy('2026-11-02'),
      formatGunAy('2026-11-03')
    ])
    // Tooltip için tam tarihler ve fatura adedi açıklamaları aktarılır.
    expect(bilesen.props('tamEtiketler')).toHaveLength(3)
    expect(bilesen.props('tamEtiketler')[0]).toContain('2026')
    expect(bilesen.props('aciklamalar')).toEqual([1, 0, 3].map((n) => (
      i18n.global.t('dashboard.kokpitTrendFaturaAdet', { n })
    )))
    expect(bilesen.props('yEtiketGenisligi')).toBe(56)
    // Toplam 4.000, günlük ortalama 1.333,33 (3 gün üzerinden).
    expect(kart.text()).toContain(formatPara(4000, 'TRY'))
    expect(kart.text()).toContain(formatPara(4000 / 3, 'TRY'))
    expect(kart.text()).toContain(i18n.global.t('dashboard.kokpitTrendGunlukOrtalama'))
    // Genişletilmiş özet: satış olan gün sayısı ve en yüksek gün (tutarıyla).
    expect(kart.text()).toContain(i18n.global.t('dashboard.kokpitTrendSatisGun'))
    expect(kart.text()).toContain('2/3')
    expect(kart.text()).toContain(i18n.global.t('dashboard.kokpitTrendEnYuksekGun'))
    expect(kart.text()).toContain(formatGunAy('2026-11-03'))
    expect(kart.text()).toContain(formatPara(3000, 'TRY'))
    // Erişilebilir ad özeti toplam/ortalama bilgisini de taşır.
    const aria = grafik.attributes('aria-label')
    expect(aria).toContain(i18n.global.t('dashboard.kokpitGunlukSatisTrendiAria'))
    expect(aria).toContain(formatPara(4000, 'TRY'))
    expect(aria).toContain('2/3')
    // Mobilde seyrek etiket adımı (30 nokta) uygulanır; masaüstünde otomatik.
    expect(bilesen.props('etiketAdimi')).toBe(0)
  })

  it('trend verisi bos dizi veya tamamen sifirsa bos durum gosterir', () => {
    const bos = mountGrafikler({ grafikler: { ...grafikVerisi(), gunlukSatisTrendi: [] } })
    expect(bos.find('[data-test="grafik-trend-bos"]').exists()).toBe(true)
    expect(bos.find('[data-test="gunluk-satis-trendi-grafik"]').exists()).toBe(false)

    const sifir = mountGrafikler({
      grafikler: { ...grafikVerisi(), gunlukSatisTrendi: [{ tarih: '2026-11-01', tutar: 0, adet: 0 }] }
    })
    expect(sifir.find('[data-test="grafik-trend-bos"]').exists()).toBe(true)
  })

  it('kategori karliligini ciro bari, kar/marj etiketi ve negatif karda danger tonuyla gosterir', () => {
    const wrapper = mountGrafikler({
      grafikler: {
        ...grafikVerisi(),
        kategoriKarliligi: [
          { kategori: 'Gıda', ciro: 1000, maliyet: 600, kar: 400, marj: 40, adet: 4 },
          { kategori: 'Ambalaj', ciro: 500, maliyet: 700, kar: -200, marj: -40, adet: 2 }
        ]
      }
    })

    const kart = wrapper.find('[data-test="grafik-kategori-karlilik-karti"]')
    expect(kart.exists()).toBe(true)
    expect(kart.text()).toContain(i18n.global.t('dashboard.kokpitKategoriKarliligi'))
    expect(kart.text()).toContain(formatPara(1500, 'TRY'))
    const liste = wrapper.find('[data-test="kategori-karliligi-liste"]')
    expect(liste.exists()).toBe(true)
    const satirlar = wrapper.findAll('[data-test="kategori-karliligi-satir"]')
    expect(satirlar).toHaveLength(2)
    expect(satirlar[0].text()).toContain('Gıda')
    expect(satirlar[0].text()).toContain('%40')
    expect(satirlar[0].text()).toContain(formatPara(400, 'TRY'))
    expect(satirlar[0].find('.karlilik-dolgu--ciro').exists()).toBe(true)
    expect(satirlar[0].find('.karlilik-dolgu--kar').exists()).toBe(true)
    expect(satirlar[0].find('.karlilik-marj--negatif').exists()).toBe(false)
    // Satır gerçek bir bağlantıdır: kategori detayına götürür; erişilebilir ad görünür metinden gelir.
    expect(satirlar[0].classes()).toContain('karlilik-satir-link')
    expect(satirlar[0].attributes('tabindex')).toBeUndefined()
    expect(satirlar[0].attributes('aria-label')).toBeUndefined()
    expect(satirlar[0].findComponent(RouterLinkStub).props('to')).toEqual({
      path: '/raporlar/karlilik-analizi',
      query: { kategori: 'Gıda' }
    })
    expect(satirlar[0].text()).toContain(`Ciro: ${formatPara(1000, 'TRY')}`)
    expect(satirlar[0].text()).toContain(`Kâr: ${formatPara(400, 'TRY')}`)
    expect(satirlar[0].text()).toContain('%40')

    // Negatif kâr: danger tonu (marj rozeti, iz ve tutar).
    expect(satirlar[1].find('.karlilik-marj--negatif').exists()).toBe(true)
    expect(satirlar[1].find('.karlilik-iz--negatif').exists()).toBe(true)
    expect(satirlar[1].find('.karlilik-dolgu--negatif').exists()).toBe(true)
    expect(satirlar[1].find('strong.karlilik-negatif').text()).toContain(formatPara(-200, 'TRY'))
    const satirListesi = liste.find('ol.karlilik-satirlar')
    expect(satirListesi.attributes('role')).toBe('list')
    expect(satirListesi.attributes('aria-label')).toBe(i18n.global.t('dashboard.kokpitKategoriKarliligiAria'))
  })

  it('kategori karliligini en fazla 6 kalemle sinirlar, bos ve yetkisiz durumu ayirir', () => {
    const coklu = Array.from({ length: 8 }, (_, i) => ({
      kategori: `Kategori ${i + 1}`,
      ciro: 1000 - i * 50,
      maliyet: 500,
      kar: 500 - i * 50,
      marj: 50,
      adet: 1
    }))
    const sinirli = mountGrafikler({ grafikler: { ...grafikVerisi(), kategoriKarliligi: coklu } })
    expect(sinirli.findAll('[data-test="kategori-karliligi-satir"]')).toHaveLength(6)

    const bos = mountGrafikler({ grafikler: { ...grafikVerisi(), kategoriKarliligi: [] } })
    const bosMesaj = bos.find('[data-test="grafik-kategori-karlilik-bos"]')
    expect(bosMesaj.exists()).toBe(true)
    expect(bosMesaj.text()).toBe(i18n.global.t('dashboard.kokpitGrafikBos'))
    expect(bos.find('[data-test="kategori-karliligi-liste"]').exists()).toBe(false)

    // Yetkisiz rol: veri gelse bile liste cizilmez, yetki notu gosterilir.
    const yetkisiz = mountGrafikler({
      karGorebilir: false,
      grafikler: {
        ...grafikVerisi(),
        kategoriKarliligi: [{ kategori: 'Gıda', ciro: 1000, maliyet: 600, kar: 400, marj: 40, adet: 4 }]
      }
    })
    const yetkiMesaj = yetkisiz.find('[data-test="grafik-kategori-karlilik-bos"]')
    expect(yetkiMesaj.text()).toBe(i18n.global.t('dashboard.kokpitKarMarjYetkisiz'))
    expect(yetkisiz.find('[data-test="kategori-karliligi-liste"]').exists()).toBe(false)
  })

  it('odeme yontemi dagilimini i18n etiketleri, tutar ve adetle donut olarak gosterir', async () => {
    const wrapper = mountGrafikler({
      grafikler: {
        ...grafikVerisi(),
        odemeYontemiDagilimi: [
          { yontem: 'NAKIT', tutar: 600, adet: 3 },
          { yontem: 'KART', tutar: 400, adet: 2 },
          { yontem: 'BILINMEYEN', tutar: 200, adet: 1 },
          { yontem: 'BELIRTILMEMIS', tutar: 100, adet: 1 },
          { yontem: 'HAVALE', tutar: 0, adet: 0 }
        ]
      }
    })
    await tumGrafikleriAc(wrapper)

    const kart = wrapper.find('[data-test="grafik-odeme-karti"]')
    expect(kart.exists()).toBe(true)
    expect(kart.text()).toContain(i18n.global.t('dashboard.kokpitOdemeYontemiDagilimi'))
    // En büyük yöntem özeti: Nakit · %46,2
    expect(kart.text()).toContain(i18n.global.t('dashboard.kokpitOdemeNakit'))
    expect(kart.text()).toContain('%46,2')

    const donut = wrapper.find('[data-test="odeme-yontemi-donut"]')
    expect(donut.exists()).toBe(true)
    expect(donut.findAll('.donut-segment')).toHaveLength(4)
    const metin = donut.text()
    expect(metin).toContain('Nakit')
    expect(metin).toContain('Kart')
    expect(metin).toContain(i18n.global.t('dashboard.kokpitOdemeBelirtilmemis'))
    // Bilinmeyen kod ham gösterilir; sıfır tutarlı HAVALE dilime girmez.
    expect(metin).toContain('BILINMEYEN')
    expect(metin).not.toContain('Havale')
    // Lejantta pay · adet ve tutar birlikte.
    const ilkLejant = donut.find('[data-test="donut-lejant-NAKIT-0"]')
    expect(ilkLejant.text()).toContain('%46,2')
    expect(ilkLejant.text()).toContain('3 adet')
    expect(ilkLejant.text()).toContain(formatPara(600, 'TRY'))
    expect(donut.find('.donut-merkez-etiket').text()).toBe(i18n.global.t('dashboard.kokpitOdemeYontemiToplam'))
    // Özet aria-label adet bilgisini de taşır.
    expect(donut.find('.donut-gorsel').attributes('aria-label')).toContain('3 adet')
    expect(donut.findComponent(DonutHalka).props('dilimler')[0].deger).toBe(600)
  })

  it('odeme yontemi verisi yoksa bos durum gosterir', async () => {
    const wrapper = mountGrafikler({ grafikler: { ...grafikVerisi(), odemeYontemiDagilimi: [] } })
    await tumGrafikleriAc(wrapper)
    expect(wrapper.find('[data-test="grafik-odeme-bos"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="odeme-yontemi-donut"]').exists()).toBe(false)
  })

  it('varsayilan gorunumde 4 yuksek sinyal karti vardir; kalanlar dugmeyle acilir', async () => {
    const wrapper = mountGrafikler({
      grafikler: {
        ...grafikVerisi(),
        gunlukSatisTrendi: [{ tarih: '2026-12-01', tutar: 100, adet: 1 }],
        kategoriKarliligi: [{ kategori: 'Gıda', ciro: 1000, maliyet: 600, kar: 400, marj: 40, adet: 4 }]
      }
    })

    // Varsayilan 4 kart: gelir/gider, satis kategorileri, trend, kategori karliligi.
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-kategori-karti"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-trend-karti"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="grafik-kategori-karlilik-karti"]').exists()).toBe(true)
    for (const secici of [
      'grafik-odeme-karti',
      'grafik-en-cok-satan-karti',
      'grafik-kasa-banka-karti',
      'grafik-stok-karti'
    ]) {
      expect(wrapper.find(`[data-test="${secici}"]`).exists(), secici).toBe(false)
    }

    const dugme = wrapper.find('[data-test="kokpit-tum-grafikler"]')
    expect(dugme.exists()).toBe(true)
    expect(dugme.attributes('aria-expanded')).toBe('false')
    expect(dugme.text()).toContain(i18n.global.t('dashboard.kokpitTumGrafikler', { n: 4 }))

    await dugme.trigger('click')

    expect(dugme.attributes('aria-expanded')).toBe('true')
    expect(dugme.text()).toContain(i18n.global.t('dashboard.kokpitDahaAzGrafik'))
    for (const secici of [
      'grafik-odeme-karti',
      'grafik-en-cok-satan-karti',
      'grafik-kasa-banka-karti',
      'grafik-stok-karti'
    ]) {
      expect(wrapper.find(`[data-test="${secici}"]`).exists(), secici).toBe(true)
    }

    await dugme.trigger('click')
    expect(dugme.attributes('aria-expanded')).toBe('false')
    expect(wrapper.find('[data-test="grafik-odeme-karti"]').exists()).toBe(false)
  })

  it('doneme bagli kartlarda secili donem, rolling kartlarda sabit etiket gosterir', async () => {
    const wrapper = mountGrafikler({
      donemKodu: 'GECEN_AY',
      donemEtiketi: 'Geçen Ay',
      grafikler: {
        ...grafikVerisi(),
        gunlukSatisTrendi: [{ tarih: '2026-12-01', tutar: 100, adet: 1 }],
        kategoriKarliligi: [{ kategori: 'Gıda', ciro: 1000, maliyet: 600, kar: 400, marj: 40, adet: 4 }],
        enCokSatanlar: [{ stokAd: 'Ürün', stokKodu: 'X', satisMiktari: 5 }],
        kasaBanka: { kasa: 100, banka: 50 },
        stokDegeri: { toplamDeger: 500, kritikAdet: 0, kategoriler: [{ kategori: 'Gıda', deger: 500, adet: 1 }] },
        hedef: { ciro: 1000, gerceklesen: 500, kar: 100, hedefKar: 200 },
        butceGerceklesen: [{ kategori: 'Pazarlama', butce: 100, gerceklesen: 50 }]
      }
    })
    await tumGrafikleriAc(wrapper)

    // Doneme bagli 4 kart: secili donem etiketi.
    for (const secici of [
      'grafik-kategori-karti',
      'grafik-kategori-karlilik-karti',
      'grafik-odeme-karti',
      'grafik-en-cok-satan-karti'
    ]) {
      expect(wrapper.find(`[data-test="${secici}"] .panel-kart-baslik`).text(), secici).toContain('Geçen Ay')
    }
    // Rolling / snapshot kartlar: sabit etiketler.
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"] .panel-kart-baslik').text())
      .toContain(i18n.global.t('dashboard.kokpitGrafikSon12Ay'))
    expect(wrapper.find('[data-test="grafik-gelir-gider-karti"] .panel-kart-baslik').text()).not.toContain('Geçen Ay')
    expect(wrapper.find('[data-test="grafik-trend-karti"] .panel-kart-baslik').text())
      .toContain(i18n.global.t('dashboard.kokpitGunlukSatisTrendi'))
    expect(wrapper.find('[data-test="grafik-trend-karti"] .panel-kart-baslik').text()).not.toContain('Geçen Ay')
    expect(wrapper.find('[data-test="grafik-kasa-banka-karti"] .panel-kart-baslik').text())
      .toContain(i18n.global.t('dashboard.kokpitGrafikGuncel'))
    expect(wrapper.find('[data-test="grafik-stok-karti"] .panel-kart-baslik').text())
      .toContain(i18n.global.t('dashboard.kokpitGrafikGuncel'))
    expect(wrapper.find('[data-test="grafik-hedef-karti"] .panel-kart-baslik').text())
      .toContain(i18n.global.t('dashboard.donemBuAy'))
    expect(wrapper.find('[data-test="grafik-hedef-karti"] .panel-kart-baslik').text()).not.toContain('Geçen Ay')
  })

  it('grafik kart basliklari h3 seviyesindedir (bolum h2 altinda)', () => {
    const wrapper = mountGrafikler({ grafikler: grafikVerisi() })
    const baslik = wrapper.find('[data-test="grafik-gelir-gider-karti"] .panel-kart-baslik')
    expect(baslik.element.tagName).toBe('H3')
    expect(baslik.classes()).toContain('panel-kart-baslik')
  })
})
