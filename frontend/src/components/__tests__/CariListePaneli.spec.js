import { describe, it, expect, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { h, inject, provide } from 'vue'
import { mount } from '@vue/test-utils'
import i18n from '../../i18n.js'
import CariListePaneli from '../cari/CariListePaneli.vue'

const cariler = [
  {
    id: 1,
    ad: 'Pozitif Cari',
    tur: 'Tedarikci',
    telefon: '0555 111 22 33',
    yetkiliKisi: 'Ali',
    temsilciAd: 'Temsilci A',
    bakiye: 1000,
    etiketler: 'vip'
  },
  {
    id: 2,
    ad: 'Negatif Cari',
    tur: 'Tedarikci',
    bakiye: -500,
    etiketler: ''
  }
]

const stubs = {
  AppDataTable: {
    template: '<div><slot /><slot name="empty" /><slot name="batch-actions" /></div>'
  },
  DataTable: { template: '<div><slot /></div>' },
  Column: true,
  Tag: true,
  Button: {
    props: ['label', 'icon'],
    emits: ['click'],
    template: '<button class="test-button" @click="$emit(\'click\')">{{ label }}</button>'
  },
  EmptyState: {
    props: ['actionLabel'],
    emits: ['action'],
    template: '<button class="empty-action" @click="$emit(\'action\')">{{ actionLabel }}</button>'
  },
  SatirEylemleri: true,
  Paginator: true
}

const mountPanel = (props = {}, ekStubs = {}) => mount(CariListePaneli, {
  global: { plugins: [i18n], stubs: { ...stubs, ...ekStubs } },
  props: {
    cariHesaplar: cariler,
    toplamKayit: 2,
    secili: [],
    yukleniyor: false,
    ilkYukleme: false,
    yogunluk: 'comfortable',
    sayfa: 0,
    sayfaBoyutu: 10,
    siralama: { field: 'ad', order: 1 },
    kolonlar: Array.from({ length: 10 }, () => ({ visible: true })),
    isAdmin: true,
    eylemler: () => [],
    kopyala: vi.fn(),
    ...props
  }
})

/** Masaustu tablo sutunlarini (Column #body slotlari) gercekten render eden stub. */
const tabloStubs = () => {
  const SatirKapsayici = {
    props: { satir: { type: Object, required: true } },
    setup(props, { slots }) {
      provide('testSatir', props.satir)
      return () => h('div', { class: 'test-tablo-satir' }, slots.default?.())
    }
  }
  const TabloStub = {
    props: { value: { type: Array, default: () => [] } },
    setup(props, { slots }) {
      return () => h(
        'div',
        { class: 'test-tablo' },
        (props.value || []).map((satir) => h(
          SatirKapsayici,
          { satir, key: satir.id },
          { default: () => slots.default?.() }
        ))
      )
    }
  }
  const KolonStub = {
    setup(_, { slots }) {
      const satir = inject('testSatir', null)
      return () => (satir && slots.body ? slots.body({ data: satir }) : null)
    }
  }
  return { AppDataTable: TabloStub, Column: KolonStub }
}

describe('CariListePaneli', () => {
  it('mobil kartlarda cari bilgilerini ve bakiye rozetlerini gosterir', () => {
    const wrapper = mountPanel()

    expect(wrapper.findAll('.cari-kart')).toHaveLength(2)
    expect(wrapper.findAll('.bakiye-rozet')).toHaveLength(2)
    const rozetler = wrapper.findAll('.bakiye-rozet')
    expect(rozetler[0].classes()).toContain('bakiye-rozet--pozitif')
    expect(rozetler[0].attributes('title')).toBe('Biz Borçluyuz')
    expect(rozetler[0].attributes('aria-label')).toBe('Biz Borçluyuz')
    expect(rozetler[0].text()).toContain('+1.000,00 ₺')
    expect(rozetler[0].find('i').exists()).toBe(false)
    expect(rozetler[1].classes()).toContain('bakiye-rozet--negatif')
    expect(rozetler[1].attributes('title')).toBe('Bize Borçlu')
    expect(rozetler[1].attributes('aria-label')).toBe('Bize Borçlu')
    expect(rozetler[1].text()).toContain('-500,00 ₺')
    expect(rozetler[1].find('i').exists()).toBe(false)
    expect(rozetler[1].text()).not.toContain('Bize Borçlu')
    expect(wrapper.text()).toContain('Pozitif Cari')
  })

  it('sifir bakiyede notr rozet gosterir; ikon yok ve baslik "Bakiye yok"', () => {
    const sifirli = {
      id: 3,
      ad: 'Sifir Cari',
      tur: 'Musteri',
      bakiye: 0,
      etiketler: ''
    }
    const wrapper = mountPanel({
      cariHesaplar: [...cariler, sifirli],
      toplamKayit: 3
    })

    const rozetler = wrapper.findAll('.cari-kart .bakiye-rozet')
    expect(rozetler).toHaveLength(3)

    const pozitif = rozetler[0]
    expect(pozitif.classes()).toContain('bakiye-rozet--pozitif')
    expect(pozitif.find('i').exists()).toBe(false)
    expect(pozitif.attributes('title')).toBe('Biz Borçluyuz')
    expect(pozitif.attributes('aria-label')).toBe('Biz Borçluyuz')
    expect(pozitif.text()).toContain('+1.000,00 ₺')

    const negatif = rozetler[1]
    expect(negatif.classes()).toContain('bakiye-rozet--negatif')
    expect(negatif.find('i').exists()).toBe(false)
    expect(negatif.attributes('title')).toBe('Bize Borçlu')
    expect(negatif.attributes('aria-label')).toBe('Bize Borçlu')
    expect(negatif.text()).toContain('-500,00 ₺')

    const notr = rozetler[2]
    expect(notr.classes()).toContain('bakiye-rozet--notr')
    expect(notr.find('i').exists()).toBe(false)
    expect(notr.attributes('title')).toBe('Bakiye yok')
    expect(notr.text()).toContain('0,00 ₺')
    expect(notr.text()).not.toContain('-')
    expect(notr.text()).not.toContain('+')
  })

  it('masaustu tablo sutununda uc bakiye durumunu ayni kuralla rozetler', () => {
    const sifirli = {
      id: 3,
      ad: 'Sifir Cari',
      tur: 'Musteri',
      bakiye: 0,
      etiketler: ''
    }
    const wrapper = mountPanel(
      { cariHesaplar: [...cariler, sifirli], toplamKayit: 3 },
      tabloStubs()
    )

    const satirlar = wrapper.findAll('.test-tablo-satir')
    expect(satirlar).toHaveLength(3)

    const pozitif = satirlar[0].find('.bakiye-rozet')
    expect(pozitif.classes()).toContain('gizli-veri')
    expect(pozitif.classes()).toContain('bakiye-rozet--pozitif')
    expect(pozitif.find('i').exists()).toBe(false)
    expect(pozitif.attributes('title')).toBe('Biz Borçluyuz')
    expect(pozitif.attributes('aria-label')).toBe('Biz Borçluyuz')
    expect(pozitif.text()).toContain('+1.000,00 ₺')

    const negatif = satirlar[1].find('.bakiye-rozet')
    expect(negatif.classes()).toContain('bakiye-rozet--negatif')
    expect(negatif.find('i').exists()).toBe(false)
    expect(negatif.attributes('title')).toBe('Bize Borçlu')
    expect(negatif.attributes('aria-label')).toBe('Bize Borçlu')
    expect(negatif.text()).toContain('-500,00 ₺')

    const notr = satirlar[2].find('.bakiye-rozet')
    expect(notr.classes()).toContain('bakiye-rozet--notr')
    expect(notr.find('i').exists()).toBe(false)
    expect(notr.attributes('title')).toBe('Bakiye yok')
    expect(notr.text()).toContain('0,00 ₺')
  })

  it('telefon kopyalama ve mobil kartta bakiye yonune gore aksiyon olaylarini yayar', async () => {
    const kopyala = vi.fn()
    const wrapper = mountPanel({ kopyala })

    await wrapper.find('.cari-kart-alt .kopyalanabilir').trigger('click')
    expect(kopyala).toHaveBeenCalledWith('0555 111 22 33', expect.any(String))

    // Pozitif bakiye (Tedarikci): biz cariye borcluyuz -> Odeme Yap.
    const pozitifKart = wrapper.findAll('.cari-kart')[0]
    const odeme = pozitifKart.find('[data-test="cari-odeme"]')
    expect(odeme.exists()).toBe(true)
    expect(odeme.attributes('title')).toBe('Ödeme Yap')
    expect(odeme.attributes('aria-label')).toBe('Ödeme Yap')
    expect(pozitifKart.find('[data-test="cari-tahsilat"]').exists()).toBe(false)
    await odeme.trigger('click')
    expect(wrapper.emitted('odeme')[0][0].id).toBe(1)

    // Negatif bakiye (Tedarikci): cari bize borclu -> Tahsilat Al.
    const negatifKart = wrapper.findAll('.cari-kart')[1]
    const tahsilat = negatifKart.find('[data-test="cari-tahsilat"]')
    expect(tahsilat.exists()).toBe(true)
    expect(tahsilat.attributes('title')).toBe('Tahsilat Al')
    expect(tahsilat.attributes('aria-label')).toBe('Tahsilat Al')
    expect(negatifKart.find('[data-test="cari-odeme"]').exists()).toBe(false)
    await tahsilat.trigger('click')
    expect(wrapper.emitted('tahsilat')[0][0].id).toBe(2)
  })

  it('masaustu tablo slotunda bakiye yonune gore tek birincil buton gosterir', async () => {
    const wrapper = mountPanel({}, tabloStubs())
    const satirlar = wrapper.findAll('.test-tablo-satir')
    expect(satirlar).toHaveLength(2)

    const pozitif = satirlar[0]
    const odeme = pozitif.find('[data-test="cari-odeme"]')
    expect(odeme.exists()).toBe(true)
    expect(odeme.attributes('title')).toBe('Ödeme Yap')
    expect(pozitif.find('[data-test="cari-tahsilat"]').exists()).toBe(false)
    await odeme.trigger('click')
    expect(wrapper.emitted('odeme')[0][0].id).toBe(1)

    const negatif = satirlar[1]
    const tahsilat = negatif.find('[data-test="cari-tahsilat"]')
    expect(tahsilat.exists()).toBe(true)
    expect(tahsilat.attributes('title')).toBe('Tahsilat Al')
    expect(negatif.find('[data-test="cari-odeme"]').exists()).toBe(false)
    await tahsilat.trigger('click')
    expect(wrapper.emitted('tahsilat')[0][0].id).toBe(2)
  })

  it('sifir bakiyede aksiyon cari turu varsayilanina gore secilir (masaustu + mobil)', () => {
    const sifirli = [
      { id: 3, ad: 'Sifir Musteri', tur: 'Musteri', bakiye: 0, etiketler: '' },
      { id: 4, ad: 'Sifir Tedarikci', tur: 'Tedarikci', bakiye: 0, etiketler: '' }
    ]
    const wrapper = mountPanel(
      { cariHesaplar: sifirli, toplamKayit: 2 },
      tabloStubs()
    )

    const tabloSatirlari = wrapper.findAll('.test-tablo-satir')
    expect(tabloSatirlari[0].find('[data-test="cari-tahsilat"]').attributes('title')).toBe('Tahsilat Al')
    expect(tabloSatirlari[0].find('[data-test="cari-odeme"]').exists()).toBe(false)
    expect(tabloSatirlari[1].find('[data-test="cari-odeme"]').attributes('title')).toBe('Ödeme Yap')
    expect(tabloSatirlari[1].find('[data-test="cari-tahsilat"]').exists()).toBe(false)

    const kartlar = wrapper.findAll('.cari-kart')
    expect(kartlar[0].find('[data-test="cari-tahsilat"]').attributes('title')).toBe('Tahsilat Al')
    expect(kartlar[0].find('[data-test="cari-odeme"]').exists()).toBe(false)
    expect(kartlar[1].find('[data-test="cari-odeme"]').attributes('title')).toBe('Ödeme Yap')
    expect(kartlar[1].find('[data-test="cari-tahsilat"]').exists()).toBe(false)
  })

  it('tur/bakiye kombinasyonlarinda her caride tek aksiyon butonu gorunur (musteri/her ikisi/bos -> tahsilat)', () => {
    const kayitlar = [
      { id: 10, ad: 'Pozitif Musteri', tur: 'Musteri', bakiye: 1000, etiketler: '' },
      { id: 11, ad: 'Pozitif Her Ikisi', tur: 'Her Ikisi', bakiye: 1000, etiketler: '' },
      { id: 12, ad: 'Negatif Musteri', tur: 'Musteri', bakiye: -500, etiketler: '' },
      { id: 13, ad: 'Pozitif Tedarikci', tur: 'Tedarikci', bakiye: 1000, etiketler: '' },
      { id: 14, ad: 'Sifir Tedarikci', tur: 'Tedarikci', bakiye: 0, etiketler: '' },
      { id: 15, ad: 'Negatif Tedarikci', tur: 'Tedarikci', bakiye: -500, etiketler: '' },
      { id: 16, ad: 'Turu Bos Pozitif', tur: '', bakiye: 1000, etiketler: '' }
    ]
    const wrapper = mountPanel({ cariHesaplar: kayitlar, toplamKayit: 7 }, tabloStubs())

    // Beklenen birincil aksiyon: 'tahsil' | 'odeme'.
    const beklenen = ['tahsil', 'tahsil', 'tahsil', 'odeme', 'odeme', 'tahsil', 'tahsil']

    // Masaustu tablo.
    const satirlar = wrapper.findAll('.test-tablo-satir')
    expect(satirlar).toHaveLength(7)
    satirlar.forEach((satir, i) => {
      const tur = beklenen[i]
      expect(satir.find('[data-test="cari-odeme"]').exists(), `satir ${i} odeme`).toBe(tur === 'odeme')
      expect(satir.find('[data-test="cari-tahsilat"]').exists(), `satir ${i} tahsilat`).toBe(tur === 'tahsil')
    })

    // Mobil kart ayni kurali uygular.
    const kartlar = wrapper.findAll('.cari-kart')
    expect(kartlar).toHaveLength(7)
    kartlar.forEach((kart, i) => {
      const tur = beklenen[i]
      expect(kart.find('[data-test="cari-odeme"]').exists(), `kart ${i} odeme`).toBe(tur === 'odeme')
      expect(kart.find('[data-test="cari-tahsilat"]').exists(), `kart ${i} tahsilat`).toBe(tur === 'tahsil')
    })
  })

  it('musteri pozitif bakiyede Tahsilat Al butonu odeme yerine gorunur ve tahsilat olayi yayar', async () => {
    const kayitlar = [
      { id: 20, ad: 'Pozitif Musteri', tur: 'Musteri', bakiye: 1000, etiketler: '' },
      { id: 21, ad: 'Pozitif Her Ikisi', tur: 'Her Ikisi', bakiye: 1000, etiketler: '' }
    ]
    const wrapper = mountPanel({ cariHesaplar: kayitlar, toplamKayit: 2 }, tabloStubs())

    const satirlar = wrapper.findAll('.test-tablo-satir')
    for (const satir of satirlar) {
      const tahsilat = satir.find('[data-test="cari-tahsilat"]')
      expect(tahsilat.exists()).toBe(true)
      expect(tahsilat.attributes('title')).toBe('Tahsilat Al')
      expect(satir.find('[data-test="cari-odeme"]').exists()).toBe(false)
    }
    await satirlar[0].find('[data-test="cari-tahsilat"]').trigger('click')
    expect(wrapper.emitted('tahsilat')[0][0].id).toBe(20)
  })

  it('batch aksiyonlarini yukari iletir', async () => {
    const wrapper = mountPanel()

    const butonlar = wrapper.findAll('.test-button')
    const eposta = butonlar.find((b) => b.text().includes('Toplu E-posta'))
    const sil = butonlar.find((b) => b.text().includes('Toplu Sil'))
    const csv = butonlar.find((b) => b.text().includes('CSV'))

    await eposta.trigger('click')
    await sil.trigger('click')
    await csv.trigger('click')

    expect(wrapper.emitted('toplu-email')).toHaveLength(1)
    expect(wrapper.emitted('toplu-sil')).toHaveLength(1)
    expect(wrapper.emitted('csv')).toHaveLength(1)
  })

  it('bos durumda yeni cari olayini yayar', async () => {
    const wrapper = mountPanel({ cariHesaplar: [], toplamKayit: 0 })

    await wrapper.find('.empty-action').trigger('click')
    expect(wrapper.emitted('yeni')).toHaveLength(1)
  })

  it('cari turu ham API degerini yerellesir; vade 0 ise Pesin gosterir', () => {
    const TagStub = {
      props: ['value', 'severity'],
      template: '<span class="tag-stub">{{ value }}</span>'
    }
    const kayitlar = [
      { id: 1, ad: 'A', tur: 'Musteri', bakiye: 0, etiketler: '', odemeVadesi: 0 },
      { id: 2, ad: 'B', tur: 'Tedarikci', bakiye: 0, etiketler: '', odemeVadesi: 30 },
      { id: 3, ad: 'C', tur: 'Her Ikisi', bakiye: 0, etiketler: '', odemeVadesi: null },
      { id: 4, ad: 'D', tur: null, bakiye: 0, etiketler: '', odemeVadesi: 15 }
    ]
    const wrapper = mountPanel(
      { cariHesaplar: kayitlar, toplamKayit: 4 },
      { ...tabloStubs(), Tag: TagStub }
    )
    const satirlar = wrapper.findAll('.test-tablo-satir')
    expect(satirlar).toHaveLength(4)

    const etiket = (i18nAnahtar) => i18n.global.t(i18nAnahtar)
    expect(satirlar[0].text()).toContain(etiket('cariTur.musteri'))
    expect(satirlar[0].text()).toContain(etiket('cariHesaplar.pesin'))
    expect(satirlar[1].text()).toContain(etiket('cariTur.tedarikci'))
    expect(satirlar[1].text()).toContain('30')
    expect(satirlar[2].text()).toContain(etiket('cariTur.herIkisi'))
    expect(satirlar[3].find('.tag-stub').text()).toBe('-')

    // Mobil kartta da ayni yerel etiket ve Pesin kurali uygulanir.
    const kartlar = wrapper.findAll('.cari-kart')
    expect(kartlar[0].text()).toContain(etiket('cariTur.musteri'))
    expect(kartlar[1].text()).toContain(etiket('cariTur.tedarikci'))
    expect(kartlar[2].text()).toContain(etiket('cariTur.herIkisi'))
    expect(kartlar[0].find('.cari-vade').text()).toContain(etiket('cariHesaplar.pesin'))
    expect(kartlar[1].find('.cari-vade').text()).toContain('30')
  })

  it('ilk yuklemede liste govdesini gostermez', () => {
    const wrapper = mountPanel({ ilkYukleme: true })

    expect(wrapper.find('.table-container').exists()).toBe(false)
    expect(wrapper.find('.cari-kart-liste').exists()).toBe(false)
  })

  it('secili cariler varken net bakiye ozetini gosterir, secim yoksa gizler', () => {
    const bos = mountPanel({ secili: [] })
    expect(bos.find('[data-test="cari-secili-toplam"]').exists()).toBe(false)

    const secili = mountPanel({ secili: [cariler[0], cariler[1]] })
    const ozet = secili.find('[data-test="cari-secili-toplam"]')
    expect(ozet.exists()).toBe(true)
    expect(ozet.text()).toContain(i18n.global.t('cariHesaplar.nSecili', { n: 2 }))
    expect(ozet.text()).toContain('Net bakiye:')
    // 1000 + (-500) = 500 isaretli toplam (pozitif = biz borcluyuz).
    expect(ozet.text()).toContain('+500,00')
    expect(secili.vm.seciliNetBakiye).toBe(500)
  })

  it('tablo basligi sticky ve kaydirma kaplamasi genis ekranda dikey kaydirilir', () => {
    const kaynak = readFileSync(join(process.cwd(), 'src/components/cari/CariListePaneli.vue'), 'utf8')
    expect(kaynak).toMatch(/\.table-container :deep\(\.p-datatable-thead > tr > th\)\s*\{[^}]*position:\s*sticky/)
    expect(kaynak).toMatch(/\.table-container :deep\(\.p-datatable-thead > tr > th\)\s*\{[^}]*background:\s*var\(--bg-card\)/)
    expect(kaynak).toMatch(/@media \(min-width: 769px\)\s*\{[\s\S]*?\.table-container :deep\(\.p-datatable-wrapper\)\s*\{[^}]*max-height:/)
    // Mobilde tablo gizlenip kart listesi gosterilir; kart gorunumu etkilenmez.
    expect(kaynak).toMatch(/@media \(max-width: 768px\)\s*\{[\s\S]*?\.table-container\s*\{[^}]*display:\s*none/)
  })
})
