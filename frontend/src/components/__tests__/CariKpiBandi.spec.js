import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import i18n from '../../i18n.js'
import CariKpiBandi from '../cari/CariKpiBandi.vue'

const stubs = {
  KpiKart: {
    props: ['baslik', 'deger', 'compact', 'ton'],
    template: '<div class="kpi" :data-compact="compact ? \'true\' : \'false\'" :data-ton="ton" :data-deger="deger">{{ baslik }}:<slot name="deger">{{ deger }}</slot></div>'
  }
}

const mountBandi = (props = {}) => mount(CariKpiBandi, {
  global: { plugins: [i18n], stubs },
  props: {
    cariOzet: { toplamKayit: 2, alacakli: 1800, borclu: 939737.5 },
    toplamKayit: 99,
    filtreBakiye: null,
    yukleniyor: false,
    aktifFiltreler: [],
    ...props
  }
})

describe('CariKpiBandi', () => {
  it('uc KPI kartini ve ozet degerlerini gosterir', () => {
    const wrapper = mountBandi()

    expect(wrapper.findAll('.cari-kpi-tikla')).toHaveLength(3)
    expect(wrapper.get('[data-test="kpi-toplam"]').text()).toContain('2')
    expect(wrapper.get('[data-test="kpi-alacak"]').text()).toContain('Bize Borçlu')
    expect(wrapper.get('[data-test="kpi-alacak"]').text()).toContain('-1.800,00 ₺')
    expect(wrapper.get('[data-test="kpi-alacak"]').attributes('title')).toBe('Bize Borçlu')
    expect(wrapper.get('[data-test="kpi-alacak"] .kpi').attributes('data-deger')).toBe('1800')
    expect(wrapper.get('[data-test="kpi-alacak"] .kpi').attributes('data-ton')).toBe('tehlike')
    expect(wrapper.get('[data-test="kpi-borc"]').text()).toContain('Biz Borçluyuz')
    expect(wrapper.get('[data-test="kpi-borc"]').text()).toContain('+939.737,50 ₺')
    expect(wrapper.get('[data-test="kpi-borc"]').attributes('title')).toBe('Biz Borçluyuz')
    expect(wrapper.get('[data-test="kpi-borc"] .kpi').attributes('data-deger')).toBe('939737.5')
    expect(wrapper.get('[data-test="kpi-borc"] .kpi').attributes('data-ton')).toBe('basari')
  })

  it('toplam kayit yoksa store toplamini kullanir', () => {
    const wrapper = mountBandi({ cariOzet: {}, toplamKayit: 99 })

    expect(wrapper.get('[data-test="kpi-toplam"]').text()).toContain('99')
  })

  it('bakiye kartina tiklayinca filtre olayini yayar ve aktif sinifi alir', async () => {
    const wrapper = mountBandi({ filtreBakiye: 'alacak' })

    const alacak = wrapper.get('[data-test="kpi-alacak"]')
    expect(alacak.classes()).toContain('cari-kpi-tikla--aktif')
    expect(alacak.attributes('aria-pressed')).toBe('true')

    await alacak.trigger('click')
    expect(wrapper.emitted('bakiye-filtre')[0]).toEqual(['alacak'])
  })

  it('toplam kartina tiklayinca temizle olayini yayar', async () => {
    const wrapper = mountBandi()

    await wrapper.get('[data-test="kpi-toplam"]').trigger('click')

    expect(wrapper.emitted('temizle')).toHaveLength(1)
  })

  it('aktif filtre varken bilgi notunu gosterir', () => {
    const wrapper = mountBandi({ aktifFiltreler: [{ tip: 'tur', etiket: 'Müşteri' }] })

    expect(wrapper.find('.cari-kpi-not').exists()).toBe(true)
  })

  it('yuklenirken KPI kartlarini gostermez', () => {
    const wrapper = mountBandi({ yukleniyor: true })

    expect(wrapper.find('.cari-kpi').exists()).toBe(false)
    expect(wrapper.find('.cari-kpi-not').exists()).toBe(false)
  })

  it('semantik tonlari kullanir; 768px altinda 3 kart compact kalir', async () => {
    const masaustu = mountBandi()
    expect(masaustu.findAll('.kpi').map((k) => k.attributes('data-ton'))).toEqual(['bilgi', 'tehlike', 'basari'])
    expect(masaustu.findAll('.kpi').every((k) => k.attributes('data-compact') === 'false')).toBe(true)

    const orijinal = window.matchMedia
    window.matchMedia = vi.fn().mockImplementation((query) => ({
      matches: query.includes('max-width: 768px'),
      media: query,
      onchange: null,
      addListener: vi.fn(),
      removeListener: vi.fn(),
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
      dispatchEvent: vi.fn()
    }))
    try {
      const mobil = mountBandi()
      await new Promise((r) => setTimeout(r, 0))
      expect(mobil.findAll('.kpi')).toHaveLength(3)
      expect(mobil.findAll('.kpi').every((k) => k.attributes('data-compact') === 'true')).toBe(true)
    } finally {
      window.matchMedia = orijinal
    }

    const kaynak = readFileSync(join(process.cwd(), 'src/components/cari/CariKpiBandi.vue'), 'utf8')
    expect(kaynak).toContain("useMobilEkran('(max-width: 768px)')")
    expect(kaynak).toMatch(/@media \(max-width: 768px\)\s*\{\s*\.cari-kpi\s*\{[^}]*grid-template-columns:\s*repeat\(2/)
    expect(kaynak).toContain('grid-column: 1 / -1')
    expect(kaynak).toContain('var(--radius-card)')
  })
})
