import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import TabView from 'primevue/tabview'
import TabPanel from 'primevue/tabpanel'
import i18n from '../../i18n.js'
import Stoklar from '../Stoklar.vue'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * FAZ 1 — Stoklar liste ekrani kullanislilik sozlesmesi.
 * PageHeader (ikonlu) + "Islemler" menusu + 4 KPI karti (backend ozet).
 */

vi.mock('../../api/index.js', () => ({
  stokAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    getAll: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    ozet: vi.fn().mockResolvedValue({
      data: { toplamUrun: 42, kritikSayi: 3, toplamDeger: 1234, kategoriSayisi: 5 }
    }),
    gruplamaDagilimi: vi.fn().mockResolvedValue({ data: { kategoriler: [], stokGruplari: [] } }),
    getHareketler: vi.fn().mockResolvedValue({ data: [] }),
    barkodOnerisi: vi.fn().mockResolvedValue({ data: {} }),
    barkodUret: vi.fn().mockResolvedValue({ data: { uretildi: 0 } })
  },
  cariHesapAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: { content: [] } }),
    getAllCariHesaplar: vi.fn().mockResolvedValue({ data: [] })
  },
  depoAPI: {
    getAll: vi.fn().mockResolvedValue({ data: [] }),
    stokDagilimi: vi.fn().mockResolvedValue({ data: [] })
  },
  raporAPI: {
    stokDegerleme: vi.fn().mockResolvedValue({ data: null }),
    siparisOnerisi: vi.fn().mockResolvedValue({ data: [] })
  },
  excelAPI: { stoklar: vi.fn().mockResolvedValue({ data: new Blob() }) },
  uploadAPI: { yukle: vi.fn() }
}))

const stubs = {
  PageHeader: { props: ['title'], template: '<header class="ph">{{ title }}<slot name="actions" /></header>' },
  KpiKart: {
    props: ['baslik', 'deger', 'compact', 'ton'],
    template: '<div class="kpi" :data-compact="compact ? \'true\' : \'false\'" :data-ton="ton">{{ baslik }}|{{ deger }}</div>'
  },
  Menu: { template: '<div class="islem-menu" />' },
  IlkZiyaretIpuclari: true,
  ListeDurumu: true,
  EmptyState: true,
  Toolbar: { template: '<div><slot name="start" /><slot name="end" /></div>' },
  DataTable: { template: '<div><slot /></div>' },
  Column: true,
  Dialog: { template: '<div><slot /><slot name="footer" /></div>' },
  AutoComplete: true,
  Select: true,
  Dropdown: true,
  InputText: true,
  InputNumber: true,
  IconField: { template: '<span><slot /></span>' },
  InputIcon: true,
  Button: { template: '<button><slot /></button>' },
  Message: true,
  Divider: true,
  Checkbox: true,
  Tag: true,
  ToggleSwitch: true
}

const kur = () =>
  mount(Stoklar, {
    global: {
      plugins: [createPinia(), PrimeVue, ToastService, ConfirmationService, i18n],
      stubs,
      components: { TabView, TabPanel }
    }
  })

describe('Stoklar — Faz1 liste ekrani', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('PageHeader basligi ve islem menuesu gosterilir', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 80))
    expect(w.find('.ph').exists()).toBe(true)
    expect(w.find('.ph').text()).toContain('Stok')
    expect(w.find('.stok-islem-tetik').exists()).toBe(true)
    expect(w.find('.islem-menu').exists()).toBe(true)
  })

  it('dort KPI karti render edilir ve ozet degerleri basilir', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 80))
    const kartlar = w.findAll('.stok-kpi .kpi')
    expect(kartlar).toHaveLength(4)
    expect(w.find('.stok-kpi').text()).toContain('42')
  })

  it('mobilde 4 KPI semantik tonla compact render edilir', async () => {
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
      const w = kur()
      await new Promise((r) => setTimeout(r, 80))
      const kartlar = w.findAll('.stok-kpi .kpi')
      expect(kartlar).toHaveLength(4)
      expect(kartlar.map((k) => k.attributes('data-ton'))).toEqual(['vurgu', 'tehlike', 'basari', 'bilgi'])
      expect(kartlar.every((k) => k.attributes('data-compact') === 'true')).toBe(true)
      expect(kartlar.every((k) => k.attributes('renk') === undefined)).toBe(true)
    } finally {
      window.matchMedia = orijinal
    }

    const kaynak = readFileSync(join(process.cwd(), 'src/views/Stoklar.vue'), 'utf8')
    expect(kaynak).toContain("useMobilEkran('(max-width: 768px)')")
    expect(kaynak).toMatch(/@media \(max-width: 768px\)\s*\{\s*\.stok-kpi\s*\{[^}]*grid-template-columns:\s*repeat\(2/)
  })
})

describe('Stoklar — Faz2 form duzeni (sekmeli dialog)', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('form dialogu AppDialog icinde dort sekmeli yapi kullanir', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 60))
    expect(w.find('.stok-form-dialog').exists()).toBe(true)
    expect(w.findAll('.stok-form-dialog .p-tabview-tab-header')).toHaveLength(4)
    // Eski tek ekranlik bolum kartlari (column-count: 2 masonry) kaldirildi.
    expect(w.find('.stok-form-dialog .p-tabview-panels').exists()).toBe(true)
  })

  it('sekme paneli sabit yukseklikte ve kendi icinde kayar (scoped :deep kurali)', () => {
    // TabView ic DOM'u bu bilesenin scope kimligini tasimaz; panel kabi kurali
    // `:deep()` ile yazilmali. Yukseklik clamp ile viewport'a baglanir, boylece
    // sekmeler arasi geciste dialog yuksekligi ziplamaz ve dis dialog kendi
    // icinde ikinci bir kaydirma uretmez.
    const kaynak = readFileSync(join(process.cwd(), 'src/views/Stoklar.vue'), 'utf8')
    const scopedBlok = kaynak.split('<style scoped>').pop().split('</style>')[0]
    const panelKurali = scopedBlok.match(/\.form-sekmeler :deep\(\.p-tabview-panels\)\s*\{([^}]*)\}/)
    expect(panelKurali).toBeTruthy()
    expect(panelKurali[1]).toMatch(/height:\s*clamp\(/)
    expect(panelKurali[1]).toMatch(/overflow-y:\s*auto/)
    expect(panelKurali[1]).toMatch(/overscroll-behavior:\s*contain/)
    expect(panelKurali[1]).toMatch(/scrollbar-gutter:\s*stable/)
    expect(panelKurali[1]).not.toMatch(/^\s*max-height:/m)
    // Dar ekranda viewport'un yarisina bagli kompakt sabit yukseklik.
    expect(scopedBlok).toMatch(
      /@media \(max-width: 700px\)\s*\{[\s\S]*?\.form-sekmeler :deep\(\.p-tabview-panels\)\s*\{[^}]*height:\s*clamp\(/
    )
    // Masonry iki kolon kurali (dialog icinde ikinci akis) artik yok.
    expect(kaynak).not.toMatch(/column-count:\s*2/)
    // Eski global blok tamamen kaldirildi; scoped dosyaya sizmis kopya yok.
    expect(kaynak).not.toMatch(/<style>\s*\n/)
    const scopedCss = readFileSync(join(process.cwd(), 'src/assets/stoklar.css'), 'utf8')
    expect(scopedCss).not.toMatch(/\.stok-form-dialog \.p-dialog-content\s*\{/)
  })
})
