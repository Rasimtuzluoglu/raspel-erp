import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { stokSayimAPI, depoAPI } from '../../api/index.js'
import StokSayim from '../StokSayim.vue'

vi.mock('../../api/index.js', () => ({
  stokSayimAPI: {
    filtreli: vi.fn(() =>
      Promise.resolve({
        data: {
          content: [
            {
              id: 1,
              tarih: '2026-10-01',
              stokAdi: 'Masa',
              beklenenMiktar: 10,
              sayilanMiktar: 8,
              fark: -2,
              durum: 'TAMAMLANDI'
            },
            {
              id: 2,
              tarih: '2026-10-02',
              stokAdi: 'Sandalye',
              beklenenMiktar: 5,
              sayilanMiktar: 5,
              fark: 0,
              durum: 'TASLAK'
            }
          ],
          totalElements: 2
        }
      })
    ),
    ozet: vi.fn(() =>
      Promise.resolve({ data: { toplam: 2, taslak: 1, tamamlanan: 1, iptal: 0, farkli: 1, bugun: 0 } })
    ),
    tara: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    durumGuncelle: vi.fn(),
    delete: vi.fn()
  },
  stokAPI: {
    ara: vi.fn(() => Promise.resolve({ data: { content: [] } }))
  },
  depoAPI: {
    getAll: vi.fn(() =>
      Promise.resolve({
        data: {
          content: [
            { id: 1, ad: 'Merkez Depo', aktif: true },
            { id: 2, ad: 'Kapanan Depo', aktif: false }
          ]
        }
      })
    )
  },
  excelAPI: {
    stokSayim: vi.fn(() => Promise.resolve({ data: new Blob([]) }))
  }
}))

const stubs = {
  PageHeader: { props: ['title', 'subtitle', 'icon'], template: '<div class="ph">{{ title }}<slot name="actions" /></div>' },
  KpiKart: { props: ['baslik', 'deger'], template: '<div class="kpi">{{ baslik }}:{{ deger }}<slot name="deger" /></div>' },
  AppDataTable: { props: ['value'], template: '<div class="tbl"><slot /></div>' },
  Column: true,
  Button: { template: '<button><slot /></button>' },
  InputNumber: true,
  InputText: true,
  IconField: { template: '<div><slot /></div>' },
  InputIcon: true,
  Dialog: { template: '<div><slot /><slot name="header" /><slot name="footer" /></div>' },
  DatePicker: true,
  Dropdown: true,
  Select: true,
  FormField: {
    props: ['label', 'hint'],
    template: '<div class="ff"><span>{{ label }}</span><span class="ff-hint">{{ hint }}</span><slot v-bind="{ id: `ff-x`, etiketId: `ff-x-etiket`, ipucuId: `ff-x-ipucu` }" /></div>'
  },
  Textarea: true,
  Tag: { props: ['value', 'severity'], template: '<span class="tag">{{ value }}</span>' },
  SatirEylemleri: true,
  StokSayimDetayDrawer: true,
  SkeletonLoader: true,
  EmptyState: true,
  BarcodeScannerModal: true
}

const kur = () =>
  mount(StokSayim, {
    global: {
      plugins: [createPinia(), ToastService, ConfirmationService, i18n],
      stubs
    }
  })

describe('StokSayim.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('liste ve KPI özetini yükler', async () => {
    const w = kur()
    await flushPromises()
    expect(stokSayimAPI.filtreli).toHaveBeenCalledTimes(1)
    expect(stokSayimAPI.ozet).toHaveBeenCalledTimes(1)
    expect(w.text()).toContain('Toplam Sayım')
  })

  // Depo seçimi opsiyonel: depo yoksa satırlar "Tüm depolar" gösterir ve depo
  // listesi sayfa açılışında bir kez çekilir.
  it('depo listesini bir kez yükler ve deposuz sayımı "Tüm depolar" gösterir', async () => {
    const w = kur()
    await flushPromises()
    expect(depoAPI.getAll).toHaveBeenCalledTimes(1)
    expect(w.text()).toContain('Tüm depolar')
  })

  it('mobil kart Enter/Space ile detayı açar', async () => {
    const w = kur()
    await flushPromises()
    const kart = w.find('.sayim-mobil-kart')
    expect(kart.exists()).toBe(true)
    expect(kart.attributes('role')).toBe('button')
    expect(kart.attributes('tabindex')).toBe('0')
    await kart.trigger('keydown', { key: 'Enter' })
    expect(w.findComponent({ name: 'StokSayimDetayDrawer' }).props('visible')).toBe(true)
  })

  it('liste yüklenemezse boş durum yerine hata + Tekrar Dene gösterir', async () => {
    stokSayimAPI.filtreli.mockRejectedValueOnce({ response: { data: { message: 'Sunucu hatasi' } } })
    const w = kur()
    await flushPromises()
    expect(w.find('[data-test="stok-sayim-hata"]').exists()).toBe(true)
    expect(w.find('[data-test="stok-sayim-hata"]').text()).toContain('Sunucu hatasi')
    expect(w.find('[data-test="stok-sayim-mobil-hata"]').exists()).toBe(true)

    // Retry başarılı olduğunda hata kalkar, iskelet/boş durum yerine liste gelir.
    stokSayimAPI.filtreli.mockResolvedValueOnce({
      data: { content: [{ id: 9, tarih: '2026-10-05', stokAdi: 'Kalem', beklenenMiktar: 1, sayilanMiktar: 1, fark: 0, durum: 'TASLAK' }], totalElements: 1 }
    })
    const tekrarBtn = w.find('[data-test="stok-sayim-hata"]').find('button')
    expect(tekrarBtn.exists()).toBe(true)
    await tekrarBtn.trigger('click')
    await flushPromises()
    expect(w.find('[data-test="stok-sayim-hata"]').exists()).toBe(false)
    expect(w.text()).toContain('Kalem')
  })
})
