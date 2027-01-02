import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount } from '@vue/test-utils'
import PosUrunKarti from '../PosUrunKarti.vue'
import i18n from '../../i18n.js'

/**
 * POS URUN KARTI — sozlesme ve is kurali testleri.
 *
 * Katalog ızgarasinin tek kart tipi. Iki sorumlulugu var:
 *   1) Bilgi: ad, kod, stok durumu, fiyat, KDV.
 *   2) Etkilesim: tikla -> `sec` (1 adet), sag tikla -> `adet-ist` (N adet).
 *
 * Stok rozetindeki renk esigi bir is kuralidir (0 = yok, minMiktar alti veya
 * <=10 = kritik, disi normal). Kasa operatoru stogu karttan okuyup karar
 * verdiği icin bu esik testle sabitleniyor.
 */

const stubs = {
  Button: { props: ['label', 'icon'], template: '<button><slot />{{ label }}</button>' }
}

const kur = (props = {}) =>
  mount(PosUrunKarti, { props: { urun: { ...urun() }, ...props }, global: { plugins: [i18n], stubs } })

const urun = (ek = {}) => ({
  id: 1,
  ad: 'Vida M8',
  stokKodu: 'V-001',
  barkod: '8690000000001',
  satisFiyati: 12.5,
  fiyat: 12.5,
  miktar: 100,
  minMiktar: 20,
  birim: 'adet',
  kdvOrani: 20,
  ...ek
})

describe('PosUrunKarti — bilgi gosterimi', () => {
  it('urun adi ve fiyati gosterir; barkod gorselde degil kart ipucunda tasinir', () => {
    const w = kur()
    expect(w.text()).toContain('Vida M8')
    expect(w.find('.product-kod').exists()).toBe(false)
    expect(w.text()).not.toContain('8690000000001')
    expect(w.find('.product-card').attributes('title')).toContain('8690000000001')
    expect(w.find('.product-price').text()).toContain('12,50')
  })

  it('barkod yoksa stok kodu kart ipucunda gosterilir', () => {
    const w = kur({ urun: urun({ barkod: null }) })
    expect(w.find('.product-kod').exists()).toBe(false)
    expect(w.find('.product-card').attributes('title')).toContain('V-001')
  })

  it('urun adi en fazla 2 satira kirpilir ve kart yuksekligi esitlenir', () => {
    const w = kur()
    expect(w.find('.product-name').text()).toBe('Vida M8')
    const kaynak = readFileSync(join(process.cwd(), 'src/components/PosUrunKarti.vue'), 'utf8')
    expect(kaynak).toMatch(/\.product-name\s*\{[^}]*-webkit-line-clamp:\s*2/)
    expect(kaynak).toMatch(/\.product-card\s*\{[^}]*height:\s*100%/)
    const izgara = readFileSync(join(process.cwd(), 'src/assets/pos-hizli-satis.css'), 'utf8')
    expect(izgara).toMatch(/\.product-grid\s*\{[^}]*align-items:\s*stretch/)
  })

  it('stok adedi ve birimi rozet icinde gorunur', () => {
    const w = kur()
    const rozet = w.find('.product-stok-satir')
    expect(rozet.text()).toContain('100')
    expect(rozet.text()).toContain('adet')
  })

  it('KDV orani tanimliysa yuzde olarak gosterilir', () => {
    const w = kur()
    expect(w.text()).toContain('20')
  })

  it('KDV orani tanimsizsa "KDV dahil" yazar', () => {
    const w = kur({ urun: urun({ kdvOrani: null }) })
    expect(w.text()).toMatch(/KDV d[aâ]hil/i)
  })

  it('sepetteki adet rozet olarak gorunur', () => {
    const w = kur({ sepetteAdet: 5 })
    expect(w.text()).toContain('5')
  })
})

describe('PosUrunKarti — stok durumu renkleri', () => {
  it('stok sifirsa "stok yok" ve yok sinifi', () => {
    const w = kur({ urun: urun({ miktar: 0 }) })
    expect(w.find('.product-card').classes()).toContain('stok-yok')
    expect(w.text()).toMatch(/stok yok/i)
  })

  it('stok minMiktar altindaysa kritik', () => {
    const w = kur({ urun: urun({ miktar: 5, minMiktar: 20 }) })
    expect(w.find('.product-stok-satir').classes()).toContain('kritik')
  })

  it('stok 10 veya altindaysa (minMiktar olmasa da) kritik', () => {
    const w = kur({ urun: urun({ miktar: 10, minMiktar: null }) })
    expect(w.find('.product-stok-satir').classes()).toContain('kritik')
  })

  it('stok yeterliyse normal', () => {
    const w = kur({ urun: urun({ miktar: 100, minMiktar: 20 }) })
    expect(w.find('.product-stok-satir').classes()).toContain('normal')
  })

  it('stokta olmayan urun aria-disabled ile duyurulur; sec olayi ust katmanda uyariya cevrilir', async () => {
    const w = kur({ urun: urun({ miktar: 0 }) })
    const kart = w.find('.product-card')
    expect(kart.attributes('aria-disabled')).toBe('true')
    await kart.trigger('click')
    await kart.trigger('keydown', { key: 'Enter' })
    expect(w.emitted('sec')).toBeTruthy()
  })
})

describe('PosUrunKarti — etkilesim', () => {
  it('tiklama 1 adet sec olayi yayar', async () => {
    const w = kur()
    await w.find('.product-card').trigger('click')
    expect(w.emitted('sec')).toBeTruthy()
  })

  it('sag tiklama adet-ist olayi yayar (hizli adet penceresi)', async () => {
    const w = kur()
    await w.find('.product-card').trigger('contextmenu')
    expect(w.emitted('adet-ist')).toBeTruthy()
  })

  it('cariye ozel fiyat varsa ayri rozet gosterilir', () => {
    const w = kur({ cariFiyat: 9.5 })
    expect(w.text()).toContain('9,50')
  })

  it('cariye ozel fiyat yoksa o rozet gorunmez', () => {
    const w = kur({ cariFiyat: null })
    expect(w.find('.product-cari-fiyat').exists()).toBe(false)
  })
})

describe('PosUrunKarti — stok yok kart okunabilirligi (kontrast regresyonu)', () => {
  const kartKaynak = () => readFileSync(join(process.cwd(), 'src/components/PosUrunKarti.vue'), 'utf8')
  const posCss = () => readFileSync(join(process.cwd(), 'src/assets/pos-hizli-satis.css'), 'utf8')

  it('.product-card.stok-yok kurali opacity kullanmaz (metin kontrasti korunur)', () => {
    const kaynak = kartKaynak()
    const kural = kaynak.match(/\.product-card\.stok-yok\s*\{[^}]*\}/)
    expect(kural).toBeTruthy()
    expect(kural[0]).not.toMatch(/opacity\s*:/)
  })

  it('.product-card.stok-yok zemin + kesikli kenar ile ayristirilir', () => {
    const kaynak = kartKaynak()
    const kural = kaynak.match(/\.product-card\.stok-yok\s*\{[^}]*\}/)
    expect(kural).toBeTruthy()
    expect(kural[0]).toMatch(/background:\s*var\(--bg-muted\)/)
    expect(kural[0]).toMatch(/border-style:\s*dashed/)
    expect(kural[0]).toMatch(/border-color:\s*var\(--border-strong\)/)
  })

  it('.kdv-not ikincil metin rengiyle okunur kalir', () => {
    const kaynak = kartKaynak()
    const kural = kaynak.match(/\.kdv-not\s*\{[^}]*\}/)
    expect(kural).toBeTruthy()
    expect(kural[0]).toMatch(/color:\s*var\(--text-secondary\)/)
    expect(kural[0]).toMatch(/white-space:\s*nowrap/)
  })

  it('.cok-satan-chip.stok-yok kurali opacity kullanmaz ve zemin ile ayristirilir', () => {
    const css = posCss()
    const kural = css.match(/\.cok-satan-chip\.stok-yok\s*\{[^}]*\}/)
    expect(kural).toBeTruthy()
    expect(kural[0]).not.toMatch(/opacity\s*:/)
    expect(kural[0]).toMatch(/background:\s*var\(--bg-muted\)/)
    expect(kural[0]).toMatch(/border-style:\s*dashed/)
  })
})

describe('PosUrunKarti — klavye odagi', () => {
  it('kart role=button ile duyurulur; aria-selected kullanmaz, odakli sinifiyla vurgulanir', () => {
    const odaksiz = kur({ odakli: false, tabindex: -1 })
    const odaksizKart = odaksiz.find('.product-card')
    expect(odaksizKart.attributes('role')).toBe('button')
    expect(odaksizKart.attributes('aria-selected')).toBeUndefined()
    expect(odaksizKart.classes()).not.toContain('izgara-odakli')

    const odakli = kur({ odakli: true, tabindex: 0 })
    const odakliKart = odakli.find('.product-card')
    expect(odakliKart.attributes('role')).toBe('button')
    expect(odakliKart.attributes('aria-selected')).toBeUndefined()
    expect(odakliKart.classes()).toContain('izgara-odakli')
  })

  it('gizli grid semantigi yok: kart role=option veya aria-selected tasimaz', () => {
    const w = kur({ odakli: true, tabindex: 0 })
    const kart = w.find('.product-card')
    expect(kart.attributes('role')).not.toBe('option')
    expect(kart.attributes('aria-selected')).toBeUndefined()
    expect(w.find('[role="listbox"]').exists()).toBe(false)
  })

  it('odakli kart tabindex 0 alir (ok tuslari icinde gezinir)', () => {
    const w = kur({ odakli: true, tabindex: 0 })
    expect(w.find('.product-card').attributes('tabindex')).toBe('0')
  })

  it('odakli olmayan kart tabindex -1 alir', () => {
    const w = kur({ odakli: false, tabindex: -1 })
    expect(w.find('.product-card').attributes('tabindex')).toBe('-1')
  })

  it('domId verildiginde kart o id ile isaretlenir', () => {
    const w = kur({ domId: 'pos-urun-kart-3' })
    expect(w.find('.product-card').attributes('id')).toBe('pos-urun-kart-3')
  })
})

describe('PosUrunKarti — favori yildizi konumu', () => {
  const kaynak = () => readFileSync(join(process.cwd(), 'src/components/PosUrunKarti.vue'), 'utf8')

  it('yildiz body\'ye teleport edilmez; kart sarmalayicisinin icinde kalir', () => {
    const kod = kaynak()
    expect(kod).not.toMatch(/<Teleport/)
    expect(kod).not.toMatch(/position:\s*fixed/)
    expect(kod).not.toMatch(/favoriStil|sarmalEl|ResizeObserver|getBoundingClientRect/)
  })

  it('sarmalayici relative, yildiz absolute konumlanir', () => {
    const kod = kaynak()
    expect(kod).toMatch(/\.product-kart-sarmal\s*\{[^}]*position:\s*relative/)
    const yildiz = kod.match(/\.favori-yildiz\s*\{[^}]*\}/)
    expect(yildiz).toBeTruthy()
    expect(yildiz[0]).toMatch(/position:\s*absolute/)
    expect(yildiz[0]).toMatch(/top:\s*var\(--favori-konum\)/)
    expect(yildiz[0]).toMatch(/right:\s*var\(--favori-konum\)/)
  })

  it('uzun urun adi yildizin altina girmeden sag bosluk birakir', () => {
    const adKurali = kaynak().match(/\n\.product-name\s*\{[^}]*\}/)
    expect(adKurali).toBeTruthy()
    expect(adKurali[0]).toMatch(/padding-right:\s*24px/)
  })

  it('sepette rozeti yildizla cakismamasi icin sol uste alinir', () => {
    const rozet = kaynak().match(/\.sepette-rozet\s*\{[^}]*\}/)
    expect(rozet).toBeTruthy()
    expect(rozet[0]).toMatch(/left:\s*8px/)
    expect(rozet[0]).not.toMatch(/right:\s*8px/)
  })

  it('yildiz kartin kardesi ayri bir butondur; kart butonunun icine gomulmez', () => {
    const w = kur()
    const sarmal = w.find('.product-kart-sarmal')
    expect(sarmal.exists()).toBe(true)
    // Kart role=button, favori yildizi da ayri bir button; ic ice etkilesimli
    // ogeler olmamasi icin yildiz kartin kardesi olarak durur. Sarmalayici
    // group icinde buton + buton kardesligi gecerlidir.
    expect(sarmal.attributes('role')).toBe('group')
    const kart = sarmal.find('.product-card')
    expect(kart.exists()).toBe(true)
    expect(kart.attributes('role')).toBe('button')
    expect(kart.attributes('aria-selected')).toBeUndefined()
    const yildiz = sarmal.find('[data-test="favori-yildiz"]')
    expect(yildiz.exists()).toBe(true)
    expect(yildiz.element.tagName).toBe('BUTTON')
    expect(yildiz.attributes('type')).toBe('button')
    expect(w.find('.product-card [data-test="favori-yildiz"]').exists()).toBe(false)
  })

  it('yildiza tiklamak favori-toggle yayar, sec tetiklemez', async () => {
    const w = kur({ favori: false })
    const yildiz = w.find('[data-test="favori-yildiz"]')
    expect(yildiz.attributes('aria-pressed')).toBe('false')
    expect(yildiz.attributes('title')).toBeTruthy()
    expect(yildiz.attributes('aria-label')).toBeTruthy()
    await yildiz.trigger('click')
    expect(w.emitted('favori-toggle')).toHaveLength(1)
    expect(w.emitted('sec')).toBeFalsy()
  })

  it('favori durumu aria-pressed ve dolu yildiz simgesiyle yansir; hover gorunur kilar', async () => {
    const w = kur({ favori: true })
    const yildiz = w.find('[data-test="favori-yildiz"]')
    expect(yildiz.attributes('aria-pressed')).toBe('true')
    expect(yildiz.classes()).toContain('aktif')
    expect(yildiz.find('.pi-star-fill').exists()).toBe(true)

    const pasif = kur({ favori: false })
    const pasifYildiz = pasif.find('[data-test="favori-yildiz"]')
    expect(pasifYildiz.classes()).not.toContain('gorunur')
    await pasif.find('.product-card').trigger('mouseenter')
    expect(pasifYildiz.classes()).toContain('gorunur')
  })
})