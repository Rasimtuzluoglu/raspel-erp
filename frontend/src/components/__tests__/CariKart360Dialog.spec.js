import { describe, it, expect, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import TabView from 'primevue/tabview'
import TabPanel from 'primevue/tabpanel'
import i18n from '../../i18n.js'
import CariKart360Dialog from '../CariKart360Dialog.vue'
import { cariHesapAPI } from '../../api/index.js'

/**
 * FAZ 3 — Cari 360 penceresi kullanislilik sozlesmesi.
 *
 * 360 penceresi tek detay merkezidir: kimlik karti (avatar/ad/tur) + 5 KPI
 * hucresi + Tahsilat/Fatura/Ekstre/Adresler aksiyonlari (ana bilesene event yayar).
 */

vi.mock('../../api/index.js', () => ({
  cariHesapAPI: {
    kart: vi.fn().mockResolvedValue({
      data: {
        cariId: 1,
        cariAd: 'ACME Ltd',
        tur: 'Musteri',
        aktif: true,
        telefon: '0555 111 22 33',
        email: 'info@acme.com',
        temsilciAd: 'Ali Veli',
        kredi: { krediLimiti: 10000, bakiye: 2500, kullanilabilirKredi: 7500, riskOrani: 25, limitAsimi: false },
        ozet: {},
        notSayisi: 1,
        firsatSayisi: 0,
        ozelFiyatSayisi: 0,
        taksitSayisi: 0,
        sonFaturalar: [],
        sonSiparisler: [],
        sonIadeler: [],
        firsatlar: [],
        notlar: [],
        ozelFiyatlar: [],
        taksitler: [],
        sonHareketler: []
      }
    }),
    kartNotlar: vi.fn().mockResolvedValue({
      data: { content: [{ id: 1, baslik: 'Görüşme', icerik: 'Detay' }], totalElements: 1, number: 0 }
    }),
    kartFirsatlar: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0, number: 0 } }),
    kartFiyatlar: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0, number: 0 } }),
    kartTaksitler: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0, number: 0 } })
  }
}))

const stubs = {
  Dialog: { template: '<div><slot /></div>' },
  Button: { props: ['label'], template: '<button>{{ label }}<slot /></button>' },
  Tag: { props: ['value'], template: '<span class="tag">{{ value }}</span>' },
  AppDataTable: { template: '<div><slot /></div>' },
  Column: true,
  TabView: { template: '<div><slot /></div>' },
  TabPanel: { template: '<div><slot /></div>' }
}

const kartCevabi = (bakiye, tur = 'Musteri') => ({
  data: {
    cariId: 1,
    cariAd: 'ACME Ltd',
    tur,
    aktif: true,
    kredi: { krediLimiti: 10000, bakiye, kullanilabilirKredi: 0, riskOrani: 25, limitAsimi: false },
    ozet: {},
    notSayisi: 0,
    firsatSayisi: 0,
    ozelFiyatSayisi: 0,
    taksitSayisi: 0,
    sonFaturalar: [],
    sonSiparisler: [],
    sonIadeler: [],
    firsatlar: [],
    notlar: [],
    ozelFiyatlar: [],
    taksitler: [],
    sonHareketler: []
  }
})

const kur = async (ekstraProps = {}) => {
  const w = mount(CariKart360Dialog, {
    props: { visible: false, cariId: 1, cari: { fotoThumbUrl: 'http://x/a.png' }, ...ekstraProps },
    global: { plugins: [PrimeVue, ToastService, i18n], stubs }
  })
  await w.setProps({ visible: true })
  await new Promise((r) => setTimeout(r, 20))
  return w
}

const kurGercekSekmeler = async () => {
  const w = mount(CariKart360Dialog, {
    props: { visible: false, cariId: 1, cari: { fotoThumbUrl: 'http://x/a.png' } },
    global: {
      plugins: [PrimeVue, ToastService, i18n],
      components: { TabView, TabPanel },
      stubs: {
        Dialog: { template: '<div><slot /></div>' },
        Button: { props: ['label'], template: '<button>{{ label }}<slot /></button>' },
        Tag: { props: ['value'], template: '<span class="tag">{{ value }}</span>' },
        AppDataTable: { template: '<div class="tablo"><slot /></div>' }
      }
    }
  })
  await w.setProps({ visible: true })
  await flushPromises()
  return w
}

describe('CariKart360Dialog — Faz3', () => {
  it('kimlik karti ve 5 KPI hucresi gosterilir', async () => {
    const w = await kur()
    expect(w.find('.kart-kimlik-kart').exists()).toBe(true)
    expect(w.find('.kart-kimlik-kart').text()).toContain('ACME Ltd')
    expect(w.find('.kart-avatar').exists()).toBe(true)
    expect(w.findAll('.kart-kpi .kpi-hucre')).toHaveLength(5)
  })

  it('bakiye hucresi isaretli tutar, yon rengi ve tooltip gosterir', async () => {
    const w = await kur()
    const bakiyeHucre = w.findAll('.kart-kpi .kpi-hucre')[1]
    const deger = bakiyeHucre.find('strong')
    expect(deger.text()).toBe('+2.500,00 ₺')
    expect(deger.classes()).toContain('bakiye-pozitif')
    expect(deger.classes()).not.toContain('bakiye-negatif')
    expect(deger.attributes('title')).toBe(i18n.global.t('cariHesaplar.bizBorcluyuz'))
    expect(deger.attributes('aria-label')).toBe(i18n.global.t('cariHesaplar.bizBorcluyuz'))

    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(-500, 'Musteri'))
    const neg = await kur()
    const negDeger = neg.findAll('.kart-kpi .kpi-hucre')[1].find('strong')
    expect(negDeger.text()).toBe('-500,00 ₺')
    expect(negDeger.classes()).toContain('bakiye-negatif')
    expect(negDeger.classes()).not.toContain('bakiye-pozitif')
    expect(negDeger.attributes('title')).toBe(i18n.global.t('cariHesaplar.bizeBorclu'))
    expect(negDeger.attributes('aria-label')).toBe(i18n.global.t('cariHesaplar.bizeBorclu'))

    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(0, 'Musteri'))
    const sifir = await kur()
    const sifirDeger = sifir.findAll('.kart-kpi .kpi-hucre')[1].find('strong')
    expect(sifirDeger.text()).toBe('0,00 ₺')
    expect(sifirDeger.classes()).not.toContain('bakiye-negatif')
    expect(sifirDeger.classes()).not.toContain('bakiye-pozitif')
    expect(sifirDeger.attributes('title')).toBe(i18n.global.t('cariHesaplar.bakiyeNotr'))
  })

  it('tedarikci pozitif bakiyede Odeme Yap butonu odeme olayi yayar', async () => {
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(2500, 'Tedarikci'))
    const w = await kur()
    const btn = w.find('[data-test="cari-360-odeme"]')
    expect(btn.exists()).toBe(true)
    expect(btn.text()).toContain(i18n.global.t('cariHesaplar.odemeYap'))
    expect(w.find('[data-test="cari-360-tahsilat"]').exists()).toBe(false)
    await btn.trigger('click')
    expect(w.emitted('odeme')).toBeTruthy()
  })

  it('musteri/her ikisi/bos tur pozitif bakiyede Odeme Yap yerine Tahsilat Al gosterir', async () => {
    // Varsayilan kart cevabi: Musteri + pozitif bakiye -> Tahsilat Al.
    const w = await kur()
    expect(w.find('[data-test="cari-360-odeme"]').exists()).toBe(false)
    expect(w.find('[data-test="cari-360-tahsilat"]').exists()).toBe(true)

    // 'Her Ikisi' turunde de odeme aksiyonu acilmaz; tahsilat gorunur.
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(2500, 'Her Ikisi'))
    const herIkisi = await kur()
    expect(herIkisi.find('[data-test="cari-360-odeme"]').exists()).toBe(false)
    expect(herIkisi.find('[data-test="cari-360-tahsilat"]').exists()).toBe(true)

    // Kart turu bos gelirse liste satirindaki Musteri turu kullanilir -> tahsilat.
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(2500, null))
    const listedenMusteri = await kur({ cari: { tur: 'Musteri' } })
    expect(listedenMusteri.find('[data-test="cari-360-odeme"]').exists()).toBe(false)
    expect(listedenMusteri.find('[data-test="cari-360-tahsilat"]').exists()).toBe(true)

    // Liste satiri turu de bos gelirse yine tahsilat (butonsuz kalmaz).
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(2500, null))
    const turuBos = await kur({ cari: { tur: '' } })
    expect(turuBos.find('[data-test="cari-360-odeme"]').exists()).toBe(false)
    expect(turuBos.find('[data-test="cari-360-tahsilat"]').exists()).toBe(true)
  })

  it('tedarikci sifir bakiyede Odeme Yap, negatif bakiyede Tahsilat Al gosterir', async () => {
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(0, 'Tedarikci'))
    const sifir = await kur()
    expect(sifir.find('[data-test="cari-360-odeme"]').exists()).toBe(true)
    expect(sifir.find('[data-test="cari-360-tahsilat"]').exists()).toBe(false)

    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(-500, 'Tedarikci'))
    const negatif = await kur()
    expect(negatif.find('[data-test="cari-360-tahsilat"]').exists()).toBe(true)
    expect(negatif.find('[data-test="cari-360-odeme"]').exists()).toBe(false)
  })

  it('musteri negatif bakiyede Tahsilat Al butonu gosterilir', async () => {
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(-500, 'Musteri'))
    const w = await kur()
    expect(w.find('[data-test="cari-360-tahsilat"]').exists()).toBe(true)
    expect(w.find('[data-test="cari-360-odeme"]').exists()).toBe(false)
  })

  it('negatif bakiyede Tahsilat Al butonu tahsilat olayi yayar', async () => {
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(-500, 'Musteri'))
    const w = await kur()
    const btn = w.find('[data-test="cari-360-tahsilat"]')
    expect(btn.exists()).toBe(true)
    expect(btn.text()).toContain(i18n.global.t('cariHesaplar.tahsilatAl'))
    expect(w.find('[data-test="cari-360-odeme"]').exists()).toBe(false)
    await btn.trigger('click')
    expect(w.emitted('tahsilat')).toBeTruthy()
  })

  it('sifir bakiyede cari turu varsayilanina gore buton secer', async () => {
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(0, 'Musteri'))
    const musteri = await kur()
    expect(musteri.find('[data-test="cari-360-tahsilat"]').exists()).toBe(true)
    expect(musteri.find('[data-test="cari-360-odeme"]').exists()).toBe(false)

    // Kart turu bos gelirse listeden gelen cari.tur kullanilir.
    cariHesapAPI.kart.mockResolvedValueOnce(kartCevabi(0, null))
    const tedarikci = await kur({ cari: { fotoThumbUrl: 'http://x/a.png', tur: 'Tedarikci' } })
    expect(tedarikci.find('[data-test="cari-360-odeme"]').exists()).toBe(true)
    expect(tedarikci.find('[data-test="cari-360-tahsilat"]').exists()).toBe(false)
  })

  it('Yeni Fatura butonu fatura olayi yayar', async () => {
    const w = await kur()
    const btn = w.findAll('button').find((b) => b.text().includes(i18n.global.t('cariHesaplar.yeniFatura')))
    expect(btn).toBeTruthy()
    await btn.trigger('click')
    expect(w.emitted('fatura')).toBeTruthy()
  })

  it('Ekstre butonu ekstre olayi yayar', async () => {
    const w = await kur()
    const btn = w.findAll('button').find((b) => b.text().includes(i18n.global.t('cariHesaplar.ekstreYazdir')))
    expect(btn).toBeTruthy()
    await btn.trigger('click')
    expect(w.emitted('ekstre')).toBeTruthy()
  })

  it('Adresler butonu adresler olayi yayar', async () => {
    const w = await kur()
    const btn = w.findAll('button').find((b) => b.text().includes(i18n.global.t('cariHesaplar.adresler')))
    expect(btn).toBeTruthy()
    await btn.trigger('click')
    expect(w.emitted('adresler')).toBeTruthy()
  })

  it('aksiyon cubugu dialog iceriginde sticky ust zonasinda kalir', async () => {
    const w = await kur()
    const kaynak = readFileSync(join(process.cwd(), 'src/components/CariKart360Dialog.vue'), 'utf8')
    expect(kaynak).toMatch(/\.kart-islemler\s*\{[^}]*position:\s*sticky/)
    expect(kaynak).toMatch(/\.kart-islemler\s*\{[^}]*top:\s*0/)
    expect(kaynak).toMatch(/\.kart-islemler\s*\{[^}]*z-index:\s*var\(--z-sticky/)
    expect(kaynak).toMatch(/\.kart-islemler\s*\{[^}]*background:\s*var\(--bg-card\)/)
    // Aksiyon cubugu kimlik kartinin icinde degil, kaydirilan kok icerigin dogrudan cocugu.
    expect(w.find('.kart-kimlik-kart .kart-islemler').exists()).toBe(false)
    expect(w.find('.kart-islemler').exists()).toBe(true)
  })

  it('Notlar sekmesi açılınca sayfalı istek atar', async () => {
    const w = await kurGercekSekmeler()

    const notlarSekmesi = w.findAll('.p-tabview-tab-header')
      .find((a) => a.text().includes(i18n.global.t('cariKart.notlar')))
    expect(notlarSekmesi).toBeTruthy()

    await notlarSekmesi.trigger('click')
    await flushPromises()

    expect(cariHesapAPI.kartNotlar).toHaveBeenCalledWith(1, { page: 0, size: 10 })
  })

  it('sekmeler arasi yukseklik sabit: panel alani sabit yukseklikte ve kendi icinde kayar', async () => {
    const kaynak = readFileSync(join(process.cwd(), 'src/components/CariKart360Dialog.vue'), 'utf8')
    // PrimeVue TabView panel kabi sabit yukseklik alir (icerik kisa olsa bile
    // alan buyumez/kuculmez) ve yalnizca aktif panel icerigi kayar.
    const panelKurali = kaynak.match(/\.kart-sekmeler :deep\(\.p-tabview-panels\)\s*\{([^}]*)\}/)
    expect(panelKurali).toBeTruthy()
    expect(panelKurali[1]).toMatch(/height:\s*clamp\(/)
    expect(panelKurali[1]).toMatch(/overflow-y:\s*auto/)
    expect(panelKurali[1]).not.toMatch(/^\s*max-height:/m)
    // Mobilde daha kompakt sabit yukseklik.
    expect(kaynak).toMatch(
      /@media \(max-width: 700px\)\s*\{[\s\S]*?\.kart-sekmeler :deep\(\.p-tabview-panels\)\s*\{[^}]*height:\s*clamp\(/
    )
    // TabView bileseni bu sinifi tasir; scoped :deep dogru sinifla hedeflenir.
    const w = await kurGercekSekmeler()
    expect(w.find('.p-tabview').classes()).toContain('kart-sekmeler')
  })
})
