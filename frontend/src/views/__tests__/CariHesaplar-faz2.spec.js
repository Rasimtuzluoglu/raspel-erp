import { describe, it, expect, vi, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import CariHesaplar from '../CariHesaplar.vue'

/**
 * FAZ 2 — Yeni/Duzenle cari formu: 3 sekmeli sadelesmis duzen.
 *
 * Sozlesme: form govdesi PrimeVue TabView ile uc sekmeye ayrilir
 * (Temel Bilgiler / Adres & Finans / Ticari & Ek); bes mantiksal bolum
 * (`.form-section` + `--temel/--adres/--finans/--ticari/--ek`) sekmeler
 * altinda gruplanir, panel alani sabit yukseklikte kendi icinde kayar.
 * Alan adlari, id'ler ve davranis degismedi.
 */

vi.mock('../../api/index.js', () => ({
  cariHesapAPI: {
    getAll: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    create: vi.fn(),
    update: vi.fn(),
    delete: vi.fn(),
    search: vi.fn(),
    filtreli: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    ozet: vi.fn().mockResolvedValue({ data: { toplamKayit: 0, alacakli: 0, borclu: 0 } }),
    riskliCariler: vi.fn().mockResolvedValue({ data: [] }),
    adresler: vi.fn().mockResolvedValue({ data: [] }),
    topluGuncelle: vi.fn(),
    topluSil: vi.fn()
  },
  hareketAPI: { getByCariHesap: vi.fn().mockResolvedValue({ data: [] }) },
  notAPI: { cariNotlari: vi.fn().mockResolvedValue({ data: [] }) },
  excelAPI: { cariHesaplar: vi.fn(), stoklar: vi.fn() },
  faturaAPI: { getByCariHesap: vi.fn().mockResolvedValue({ data: [] }) },
  stokAPI: { getAll: vi.fn().mockResolvedValue({ data: [] }) },
  kullaniciAPI: { getAll: vi.fn().mockResolvedValue({ data: { content: [] } }) },
  sadakatAPI: { ekstre: vi.fn().mockResolvedValue({ data: { hareketler: { content: [] } } }) },
  degisimKrediAPI: { liste: vi.fn().mockResolvedValue({ data: [] }) },
  raporAPI: {},
  uploadAPI: { yukle: vi.fn() }
}))

const stubs = {
  PageHeader: { props: ['title'], template: '<header class="ph">{{ title }}<slot name="actions" /></header>' },
  KpiKart: true,
  Menu: true,
  Paginator: true,
  IlkZiyaretIpuclari: true,
  TabloAyarlari: true,
  SatirEylemleri: true,
  EmptyState: true,
  DataTable: { template: '<div><slot /></div>' },
  Column: true,
  Dialog: { template: '<div><slot /><slot name="footer" /></div>' },
  AutoComplete: true,
  Button: { template: '<button><slot /></button>' },
  Dropdown: true,
  InputText: true,
  InputNumber: true,
  InputSwitch: true,
  IconField: { template: '<span><slot /></span>' },
  InputIcon: true,
  DatePicker: true,
  Textarea: true,
  Checkbox: true,
  Message: true,
  SelectButton: true,
  Tag: true,
  Skeleton: true,
  // TabView/TabPanel stub'i iki slota da yer verir: testte tum sekmelerin
  // icerigi DOM'a basilir (gercek TabView da pasif paneli DOM'da tutar).
  TabView: { template: '<div class="p-tabview"><slot /></div>' },
  TabPanel: { template: '<div class="p-tabview-panel"><slot name="header" /><slot /></div>' }
}

const kur = () =>
  mount(CariHesaplar, {
    global: {
      plugins: [createPinia(), PrimeVue, ToastService, ConfirmationService, i18n],
      stubs
    }
  })

const formKaynagi = () => readFileSync(
  join(process.cwd(), 'src/components/cari/CariHesapFormDialog.vue'),
  'utf8'
)

describe('CariHesaplar — Faz2 form duzeni', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('form uc sekmeli TabView duzenine sahiptir', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 60))

    expect(w.findAll('.dialog-form .p-tabview-panel')).toHaveLength(3)
    const kaynak = formKaynagi()
    expect(kaynak).toMatch(/<TabView[\s\S]*?class="form-sekmeler"/)
    expect(kaynak.match(/<TabPanel/g) || []).toHaveLength(3)
    expect(kaynak).toContain('v-model:active-index="aktifSekme"')
  })

  it('bes mantiksal bolum sekmeler altinda gruplanir (5 bolum, 3 sekme)', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 60))
    const bolumler = w.findAll('.dialog-form .form-section')
    expect(bolumler).toHaveLength(5)
    for (const sinif of ['temel', 'adres', 'finans', 'ticari', 'ek']) {
      expect(w.find(`.dialog-form .form-section--${sinif}`).exists(), sinif).toBe(true)
    }
    // Sekme ici iki kolon grid (eski tek-ekran grid-template-areas kaldirildi).
    const kaynak = formKaynagi()
    expect(kaynak).toMatch(
      /\.form-sekme-kolonlar\s*\{[^}]*grid-template-columns:\s*repeat\(2,\s*minmax\(0,\s*1fr\)\)/
    )
    expect(kaynak).not.toMatch(/grid-template-areas/)
  })

  it('panel alani sabit yukseklikte ve kendi icinde kayar (sekmeler arasi ziplama yok)', () => {
    const kaynak = formKaynagi()
    const panelKurali = kaynak.match(/\.form-sekmeler :deep\(\.p-tabview-panels\)\s*\{([^}]*)\}/)
    expect(panelKurali).toBeTruthy()
    expect(panelKurali[1]).toMatch(/height:\s*clamp\(/)
    expect(panelKurali[1]).toMatch(/overflow-y:\s*auto/)
  })

  it('temel alanlar korunur (ad, iban, kredi, temsilci)', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 60))
    const html = w.find('.dialog-form').html()
    expect(html).toContain('id="ad"')
    expect(html).toContain('id="iban"')
    expect(html).toContain('input-id="krediLimiti"')
    expect(html).toContain('id="temsilciId"')
  })
})
