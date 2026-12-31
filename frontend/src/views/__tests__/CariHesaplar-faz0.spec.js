import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import CariHesaplar from '../CariHesaplar.vue'
import { cariHesapAPI } from '../../api/index.js'

const { filtreliMock } = vi.hoisted(() => ({
  filtreliMock: vi.fn()
}))

vi.mock('../../api/index.js', () => ({
  cariHesapAPI: {
    getAll: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    create: vi.fn(),
    update: vi.fn(),
    delete: vi.fn(),
    search: vi.fn(),
    filtreli: filtreliMock,
    ozet: vi.fn().mockResolvedValue({ data: { toplamKayit: 2, alacakli: 1800, borclu: 939737.5 } }),
    riskliCariler: vi.fn().mockResolvedValue({ data: [] }),
    etiketler: vi.fn().mockResolvedValue({ data: ['vip', 'bayi'] }),
    adresler: vi.fn().mockResolvedValue({ data: [] }),
    topluGuncelle: vi.fn(),
    topluSil: vi.fn()
  },
  hareketAPI: { getByCariHesap: vi.fn().mockResolvedValue({ data: [] }) },
  notAPI: { cariNotlari: vi.fn().mockResolvedValue({ data: [] }) },
  excelAPI: { cariHesaplar: vi.fn(), stoklar: vi.fn() },
  faturaAPI: { getByCariHesap: vi.fn().mockResolvedValue({ data: [] }), cariFaturalari: vi.fn().mockResolvedValue({ data: [] }) },
  stokAPI: { getAll: vi.fn().mockResolvedValue({ data: [] }) },
  kullaniciAPI: { getAll: vi.fn().mockResolvedValue({ data: { content: [] } }) },
  sadakatAPI: { ekstre: vi.fn().mockResolvedValue({ data: { hareketler: { content: [] } } }) },
  degisimKrediAPI: { liste: vi.fn().mockResolvedValue({ data: [] }) },
  raporAPI: {},
  uploadAPI: { yukle: vi.fn() }
}))

const stubs = {
  PageHeader: { props: ['title'], template: '<header class="ph">{{ title }}<slot name="actions" /></header>' },
  KpiKart: { props: ['baslik', 'deger'], template: '<div class="kpi">{{ baslik }}:<slot name="deger">{{ deger }}</slot></div>' },
  Menu: { template: '<div class="islem-menu" />' },
  Paginator: true,
  IlkZiyaretIpuclari: true,
  TabloAyarlari: true,
  SatirEylemleri: true,
  EmptyState: true,
  DataTable: { template: '<div class="tablo"><slot /></div>' },
  Column: true,
  Dialog: { template: '<div><slot /></div>' },
  AutoComplete: true,
  Button: { template: '<button><slot /></button>' },
  Dropdown: true,
  InputText: true,
  InputNumber: true,
  InputSwitch: true,
  IconField: { template: '<span class="iconfield"><slot /></span>' },
  InputIcon: true,
  DatePicker: true,
  Textarea: true,
  Checkbox: true,
  Message: true,
  SelectButton: true,
  Tag: true,
  Skeleton: true,
  TabView: { template: '<div><slot /></div>' },
  TabPanel: { template: '<div><slot /></div>' }
}

const kur = () =>
  mount(CariHesaplar, {
    global: {
      plugins: [createPinia(), PrimeVue, ToastService, ConfirmationService, i18n],
      stubs
    }
  })

describe('CariHesaplar — Faz0 doğruluk', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    i18n.global.locale.value = 'tr'
    filtreliMock.mockReset()
    filtreliMock.mockResolvedValue({
      data: {
        content: [
          { id: 4, ad: 'Pozitif Cari', bakiye: 939737.5, tur: 'Musteri', aktif: true },
          { id: 8, ad: 'Negatif Cari', bakiye: -3280, tur: 'Musteri', aktif: true }
        ],
        totalElements: 2
      }
    })
  })

  it('varsayılan sunucu sıralamasını ad,asc olarak gönderir', async () => {
    kur()
    await new Promise((r) => setTimeout(r, 80))

    expect(filtreliMock).toHaveBeenCalledWith(expect.objectContaining({
      page: 0,
      size: 10,
      sort: 'ad,asc'
    }))
  })

  it('negatif bakiye bize borçlu (kırmızı), pozitif bakiye biz borçluyuz (yeşil) gösterilir', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 80))

    const kartlar = w.findAll('.cari-kart')
    expect(kartlar).toHaveLength(2)

    const pozitif = kartlar[0].find('.bakiye-rozet')
    expect(pozitif.classes()).toContain('bakiye-rozet--pozitif')
    expect(pozitif.attributes('title')).toBe('Biz Borçluyuz')
    expect(pozitif.attributes('aria-label')).toBe('Biz Borçluyuz')
    expect(pozitif.find('i').exists()).toBe(false)
    expect(pozitif.text()).toContain('+939.737,50 ₺')

    const negatif = kartlar[1].find('.bakiye-rozet')
    expect(negatif.classes()).toContain('bakiye-rozet--negatif')
    expect(negatif.attributes('title')).toBe('Bize Borçlu')
    expect(negatif.attributes('aria-label')).toBe('Bize Borçlu')
    expect(negatif.find('i').exists()).toBe(false)
    expect(negatif.text()).toContain('-3.280,00 ₺')
  })

  it('sıfır bakiye nötr "Bakiye yok" rozeti gösterir, ikon taşımaz', async () => {
    filtreliMock.mockResolvedValue({
      data: {
        content: [
          { id: 4, ad: 'Pozitif Cari', bakiye: 939737.5, tur: 'Musteri', aktif: true },
          { id: 8, ad: 'Negatif Cari', bakiye: -3280, tur: 'Musteri', aktif: true },
          { id: 9, ad: 'Sıfır Cari', bakiye: 0, tur: 'Musteri', aktif: true }
        ],
        totalElements: 3
      }
    })
    const w = kur()
    await new Promise((r) => setTimeout(r, 80))

    const kartlar = w.findAll('.cari-kart')
    expect(kartlar).toHaveLength(3)

    const notr = kartlar[2].find('.bakiye-rozet')
    expect(notr.classes()).toContain('bakiye-rozet--notr')
    expect(notr.find('i').exists()).toBe(false)
    expect(notr.attributes('title')).toBe('Bakiye yok')
    expect(notr.text()).toContain('0,00 ₺')
    expect(notr.text()).not.toContain('+')
    expect(notr.text()).not.toContain('-')
  })

  it('KPI ve filtreler yön etiketlerini kullanır; satır rozetlerinde görünür etiket yoktur', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 80))

    const metin = w.text()
    expect(metin).toContain('Bize Borçlu')
    expect(metin).toContain('Biz Borçluyuz')
    expect(metin).toContain('-1.800,00 ₺')
    expect(metin).toContain('+939.737,50 ₺')
    expect(metin).not.toContain('Tahsil Edilecek')
    expect(metin).not.toContain('Ödenecek')
    expect(metin).not.toContain('Bize Alacaklı')

    const rozetler = w.findAll('.cari-kart .bakiye-rozet')
    expect(rozetler).toHaveLength(2)
    expect(rozetler[0].text()).not.toContain('Biz Borçluyuz')
    expect(rozetler[1].text()).not.toContain('Bize Borçlu')
    // Erişilebilirlik için yön bilgisi title/aria-label ile korunur.
    expect(rozetler[0].attributes('title')).toBe('Biz Borçluyuz')
    expect(rozetler[1].attributes('title')).toBe('Bize Borçlu')
  })

  it('form etiketleri anahtar adı yerine okunabilir Türkçe metin gösterir', () => {
    expect(i18n.global.t('cariHesaplar.krediLimitiTL')).toBe('Kredi Limiti (TL)')
    expect(i18n.global.t('cariHesaplar.odemeVadesiGun')).toBe('Ödeme Vadesi (Gün)')
  })

  it('KPI kartına tıklamak bakiye filtresini uygular ve aktif filtre çipini gösterir', async () => {
    const w = kur()
    await new Promise((r) => setTimeout(r, 80))
    filtreliMock.mockClear()

    await w.get('[data-test="kpi-alacak"]').trigger('click')
    await new Promise((r) => setTimeout(r, 40))

    expect(filtreliMock).toHaveBeenCalledWith(expect.objectContaining({
      bakiyeYonu: 'alacak',
      page: 0
    }))
    expect(w.get('[data-test="cari-aktif-filtreler"]').text()).toContain('Bize Borçlu')

    await w.get('.cari-filtre-cip').trigger('click')
    await new Promise((r) => setTimeout(r, 40))
    expect(w.find('[data-test="cari-aktif-filtreler"]').exists()).toBe(false)
  })

  it('şirket etiketlerini autocomplete için yükler', async () => {
    kur()
    await new Promise((r) => setTimeout(r, 80))
    expect(cariHesapAPI.etiketler).toHaveBeenCalled()
  })
})
