import { describe, it, expect, afterEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount } from '@vue/test-utils'
import i18n from '../../i18n.js'
import FinansOzetBandi from '../dashboard/kokpit/FinansOzetBandi.vue'

const RouterLinkStub = {
  props: ['to'],
  template: '<a><slot /></a>'
}

const kpi = [
  { anahtar: 'netNakit', deger: 1000, hedef: { route: '/kasa', query: {} } },
  { anahtar: 'alacak', deger: 2000, hedef: { route: '/cari-hesaplar', query: {} } },
  { anahtar: 'verecek', deger: 500, hedef: { route: '/cari-hesaplar', query: {} } },
  { anahtar: 'netCalismaSermayesi', deger: 1500 },
  { anahtar: 'ciro', deger: 3000, degisimYuzde: 10 },
  { anahtar: 'brutKar', deger: 900, degisimYuzde: 4 },
  { anahtar: 'marj', deger: 30, degisimYuzde: 2 },
  { anahtar: 'vadesiGecen', deger: 300, kritik: true }
]

const mountBant = (props = {}) => mount(FinansOzetBandi, {
  global: {
    plugins: [i18n],
    stubs: { 'router-link': RouterLinkStub }
  },
  props: { kpi: [], yukleniyor: false, paraBirimi: 'TRY', ...props }
})

describe('FinansOzetBandi', () => {
  afterEach(() => {
    i18n.global.locale.value = 'tr'
  })

  it('EN yerelinde yüzde ve para ayırıcıları İngilizce biçimlenir', () => {
    i18n.global.locale.value = 'en'
    const veri = [
      { anahtar: 'ciro', deger: 10368, onceki: 8000, degisimYuzde: 29.6 },
      { anahtar: 'marj', deger: 30, degisimYuzde: 2 },
      { anahtar: 'alacak', deger: 2000 },
      { anahtar: 'verecek', deger: 500 },
      { anahtar: 'netNakit', deger: 1000, degisimYuzde: 3.45 }
    ]
    const wrapper = mountBant({ kpi: veri })

    expect(wrapper.find('[data-test="kpi-marj"]').text()).toContain('30%')
    expect(wrapper.find('[data-test="kpi-alt-netNakit"] .ikincil-degisim').text()).toContain('+3.5%')
    const karsilastirma = wrapper.find('[data-test="donem-karsilastirma-ciro"]')
    expect(karsilastirma.text()).toContain('8,000.00 ₺')
    expect(karsilastirma.text()).toContain('+29.6%')
    expect(karsilastirma.text()).not.toContain('+%29.6')
  })

  it('oncelikli dort metrigi buyuk kartlarda gosterir', () => {
    const wrapper = mountBant({ kpi })

    for (const anahtar of ['ciro', 'marj', 'alacak', 'verecek']) {
      expect(wrapper.find(`[data-test="kpi-${anahtar}"]`).exists()).toBe(true)
    }
    // İkincil metrikler üst ızgarada büyük kart olarak yer almaz.
    expect(wrapper.find('[data-test="kpi-netNakit"]').exists()).toBe(false)
  })

  it('kalan metrikleri kompakt cip olarak korur', () => {
    const wrapper = mountBant({ kpi })

    const ikincil = wrapper.find('[data-test="finans-ikincil"]')
    expect(ikincil.exists()).toBe(true)
    for (const anahtar of ['netNakit', 'brutKar', 'netCalismaSermayesi']) {
      expect(ikincil.find(`[data-test="kpi-alt-${anahtar}"]`).exists()).toBe(true)
    }
    // Vadesi Geçen kritik durum şeridinde kalır; özet şeridinde tekrarlanmaz.
    expect(ikincil.find('[data-test="kpi-alt-vadesiGecen"]').exists()).toBe(false)
  })

  it('marj yoksa dorduncu kart diger metrikle tamamlanir', () => {
    const eksik = kpi.filter((oge) => oge.anahtar !== 'marj')
    const wrapper = mountBant({ kpi: eksik })

    const buyukler = wrapper.findAll('.finans-ust > *')
    expect(buyukler).toHaveLength(4)
    expect(wrapper.find('[data-test="kpi-netNakit"]').exists()).toBe(true)
  })

  it('yuklenirken iskelet gosterir', () => {
    const wrapper = mountBant({ yukleniyor: true })

    expect(wrapper.find('[data-test="finans-ust"]').findAll('.metrik-iskelet')).toHaveLength(4)
    expect(wrapper.findAll('.ikincil-iskelet')).toHaveLength(3)
    // Odak (buyuk) kartin iskeleti de bir kademe yuksek rezerve edilir.
    expect(wrapper.findAll('.metrik-iskelet--buyuk')).toHaveLength(1)
  })

  it('marj degerini yuzde olarak bicimler', () => {
    const wrapper = mountBant({ kpi: [kpi[6]] })

    expect(wrapper.find('[data-test="kpi-marj"]').text()).toContain('30%')
  })

  it('ilk metrigi buyuk odak karti olarak isaretler', () => {
    const wrapper = mountBant({ kpi })
    const ciro = wrapper.find('[data-test="kpi-ciro"]')
    expect(ciro.classes()).toContain('kpi-kart--buyuk')
    expect(wrapper.find('[data-test="finans-ust"]').classes()).toContain('finans-ust--odakli')
  })

  it('dort buyuk metrik ve kompakt serit korunur', () => {
    const wrapper = mountBant({ kpi })
    expect(wrapper.findAll('.finans-ust > *')).toHaveLength(4)
    expect(wrapper.find('[data-test="finans-ikincil"]').exists()).toBe(true)
  })

  it('degisim yuzdesi yoksa bos degisim satiri gostermez', () => {
    const wrapper = mountBant({ kpi: [{ anahtar: 'ciro', deger: 0 }] })
    const kart = wrapper.find('[data-test="kpi-ciro"]')
    expect(kart.text()).toContain('0,00')
    expect(kart.find('.kpi-trend').exists()).toBe(false)
    expect(kart.find('.kpi-alt').exists()).toBe(false)
    expect(kart.text()).not.toContain('—')
    expect(kart.text()).not.toContain('-100')
  })

  it('tam olarak tek buyuk karti ve 44/28 px sparkline hiyerarsisini korur', () => {
    const sparkline = [1, 2, 3, 4]
    const veri = kpi.map((oge) => (
      ['ciro', 'alacak'].includes(oge.anahtar) ? { ...oge, sparkline } : oge
    ))
    const wrapper = mountBant({ kpi: veri })

    expect(wrapper.findAll('.kpi-kart--buyuk')).toHaveLength(1)

    const kartlar = wrapper.findAll('.finans-ust > *')
    expect(kartlar[0].find('.mikro-grafik').element.style.height).toBe('44px')
    const destek = kartlar.slice(1).find((kart) => kart.find('.mikro-grafik').exists())
    expect(destek.find('.mikro-grafik').element.style.height).toBe('28px')
  })

  it('duz (sabit) sparkline serisini mikro grafik olarak cizmez', () => {
    const wrapper = mountBant({
      kpi: kpi.map((oge) => (
        ['ciro', 'marj'].includes(oge.anahtar) ? { ...oge, sparkline: [18.5, 18.5, 18.5] } : oge
      ))
    })

    expect(wrapper.findAll('.mikro-grafik')).toHaveLength(0)
  })

  it('gercek degisim yuzdesinde yonlu rozet gosterir', () => {
    const artan = mountBant({ kpi: [{ anahtar: 'ciro', deger: 100, degisimYuzde: 12 }] })
    expect(artan.find('[data-test="kpi-ciro"] .kpi-trend--iyi').exists()).toBe(true)
    expect(artan.find('[data-test="kpi-ciro"]').text()).toContain('+12')

    const azalan = mountBant({ kpi: [{ anahtar: 'ciro', deger: 100, degisimYuzde: -7.5 }] })
    expect(azalan.find('[data-test="kpi-ciro"] .kpi-trend--kotu').exists()).toBe(true)
    expect(azalan.find('[data-test="kpi-ciro"]').text()).toContain('-7,5')
  })

  it('ikincil degisimde tr-TR virgul kullanir ve sifiri notr isaretler', () => {
    const veri = kpi.map((oge) => {
      if (oge.anahtar === 'netNakit') return { ...oge, degisimYuzde: 3.45 }
      if (oge.anahtar === 'brutKar') return { ...oge, degisimYuzde: 0 }
      return oge
    })
    const wrapper = mountBant({ kpi: veri })

    const netNakit = wrapper.find('[data-test="kpi-alt-netNakit"] .ikincil-degisim')
    expect(netNakit.text()).toContain('+3,5%')
    expect(netNakit.classes()).toContain('ikincil-degisim--yukseis')

    const brutKar = wrapper.find('[data-test="kpi-alt-brutKar"] .ikincil-degisim')
    expect(brutKar.classes()).toContain('ikincil-degisim--notr')
    expect(brutKar.classes()).not.toContain('ikincil-degisim--yukseis')
  })

  it('ciro ve kar kartlarinda onceki donem karsilastirmasini acikca gosterir', () => {
    const veri = [
      { anahtar: 'ciro', deger: 10368, onceki: 8000, degisimYuzde: 29.6 },
      { anahtar: 'brutKar', deger: 1800, onceki: 1500, degisimYuzde: -7.5 }
    ]
    const wrapper = mountBant({ kpi: veri })

    const ciro = wrapper.find('[data-test="donem-karsilastirma-ciro"]')
    expect(ciro.exists()).toBe(true)
    expect(ciro.text()).toBe('Önceki dönem: 8.000,00 ₺ · +%29,6')
    expect(wrapper.find('[data-test="kpi-ciro"]').text()).toContain('Önceki dönem: 8.000,00 ₺')

    const kar = wrapper.find('[data-test="donem-karsilastirma-brutKar"]')
    expect(kar.exists()).toBe(true)
    expect(kar.text()).toBe('Önceki dönem: 1.500,00 ₺ · -%7,5')
  })

  it('karsilastirma verisi yoksa satir gizlenir; yalnizca degisim varsa etiketli gosterilir', () => {
    const bos = mountBant({ kpi: [{ anahtar: 'ciro', deger: 1000 }] })
    expect(bos.find('[data-test="donem-karsilastirma-ciro"]').exists()).toBe(false)
    expect(bos.find('[data-test="kpi-ciro"] .kpi-alt').exists()).toBe(false)

    const sadeceDegisim = mountBant({ kpi: [{ anahtar: 'ciro', deger: 1000, degisimYuzde: 12 }] })
    const satir = sadeceDegisim.find('[data-test="donem-karsilastirma-ciro"]')
    expect(satir.exists()).toBe(true)
    expect(satir.text()).toBe('Değişim: +%12')
  })

  it('sifir onceki donem ve degisim yoksa karsilastirma satirini gizler', () => {
    const veri = [
      { anahtar: 'ciro', deger: 1000, onceki: 0 },
      { anahtar: 'brutKar', deger: 500, onceki: 0 },
      { anahtar: 'marj', deger: 30, onceki: 0 }
    ]
    const wrapper = mountBant({ kpi: veri })
    expect(wrapper.find('[data-test="donem-karsilastirma-ciro"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kpi-ciro"] .kpi-alt').exists()).toBe(false)
    expect(wrapper.find('[data-test="donem-karsilastirma-brutKar"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="kpi-marj"]').text()).not.toContain('Önceki dönem')
  })

  it('sifir onceki donem ama anlamli degisim varsa satiri korur', () => {
    const wrapper = mountBant({ kpi: [{ anahtar: 'ciro', deger: 1000, onceki: 0, degisimYuzde: 12 }] })
    const satir = wrapper.find('[data-test="donem-karsilastirma-ciro"]')
    expect(satir.exists()).toBe(true)
    expect(satir.text()).toContain('+%12')
  })

  it('ikincil serit cirosu ve kari da onceki donem bilgisini tasir', () => {
    const veri = kpi.map((oge) => {
      if (oge.anahtar === 'brutKar') return { ...oge, onceki: 750, degisimYuzde: 20 }
      return oge
    })
    const wrapper = mountBant({ kpi: veri })
    const satir = wrapper.find('[data-test="kpi-alt-brutKar"] [data-test="donem-karsilastirma-brutKar"]')
    expect(satir.exists()).toBe(true)
    expect(satir.text()).toContain('Önceki dönem: 750,00 ₺')
    expect(satir.text()).toContain('+20%')
    // Mevcut ikincil degisim gosterimi korunur.
    expect(wrapper.find('[data-test="kpi-alt-brutKar"] .ikincil-degisim').exists()).toBe(true)
  })

  it('Dashboard para birimi donusumu onceki alanini kaybetmez', () => {
    const dashboard = readFileSync(join(process.cwd(), 'src/views/Dashboard.vue'), 'utf8')
    // Kokpit gövde dönüşümü useKokpitParaBirimi composable'ında yaşar.
    const paraBirimi = readFileSync(join(process.cwd(), 'src/composables/useKokpitParaBirimi.js'), 'utf8')
    expect(paraBirimi).toContain('onceki: para(oge.onceki)')
    expect(dashboard).toContain("from '../composables/useKokpitParaBirimi.js'")
    expect(dashboard).toContain('const kpi = computed(() => (Array.isArray(gosterilenKokpit.value?.ozet)')
  })
})
