import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import CariHesaplar from '../CariHesaplar.vue'
import CariListePaneli from '../../components/cari/CariListePaneli.vue'

/**
 * Cari satir ⋮ menusu finans eylemleri: "Odeme Yap" yalnizca tedarikci
 * carilerde listelenir, "Tahsilat Al" her caride kalir.
 */

const { toastMock, filtreliMock } = vi.hoisted(() => ({
  toastMock: { basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() },
  filtreliMock: vi.fn()
}))

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => toastMock
}))

vi.mock('../../api/index.js', () => ({
  cariHesapAPI: {
    getAll: vi.fn().mockResolvedValue({ data: { content: [], totalElements: 0 } }),
    create: vi.fn(),
    update: vi.fn(),
    delete: vi.fn(),
    search: vi.fn(),
    filtreli: filtreliMock,
    ozet: vi.fn().mockResolvedValue({ data: { toplamKayit: 2, alacakli: 1000, borclu: 3280 } }),
    riskliCariler: vi.fn().mockResolvedValue({ data: [] }),
    etiketler: vi.fn().mockResolvedValue({ data: [] }),
    adresler: vi.fn().mockResolvedValue({ data: [] }),
    topluGuncelle: vi.fn(),
    topluSil: vi.fn()
  },
  tahsilatAPI: { hatirlat: vi.fn() },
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
  KpiKart: { props: ['baslik', 'deger'], template: '<div class="kpi">{{ baslik }}:{{ deger }}</div>' },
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

const kur = async () => {
  const wrapper = mount(CariHesaplar, {
    global: {
      plugins: [createPinia(), PrimeVue, ToastService, ConfirmationService, i18n],
      stubs
    }
  })
  await flushPromises()
  return wrapper
}

const eylemListesi = (wrapper, cari) =>
  wrapper.findComponent(CariListePaneli).props('eylemler')(cari)

const finansEtiketleri = (wrapper, cari) => {
  const liste = eylemListesi(wrapper, cari)
  const baslangic = liste.findIndex((item) => item.grup === i18n.global.t('cariHesaplar.grupFinans'))
  const bitis = liste.findIndex((item) => item.etiket === i18n.global.t('cariHesaplar.borcEkle'))
  return liste.slice(baslangic + 1, bitis).map((item) => item.etiket)
}

const odemeYap = i18n.global.t('cariHesaplar.odemeYap')
const tahsilatAl = i18n.global.t('cariHesaplar.tahsilatAl')

describe('CariHesaplar - satir menusu finans eylemleri', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    filtreliMock.mockResolvedValue({ data: { content: [], totalElements: 0 } })
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('musteri pozitif bakiyede Odeme Yap listelenmez, Tahsilat Al kalir', async () => {
    const w = await kur()
    const musteriAlacakli = { id: 4, ad: 'Musteri Alacakli', bakiye: 1000, tur: 'Musteri' }
    const etiketler = finansEtiketleri(w, musteriAlacakli)

    expect(etiketler).toContain(tahsilatAl)
    expect(etiketler).not.toContain(odemeYap)
  })

  it('Her Ikisi turunde pozitif bakiyede de Odeme Yap listelenmez', async () => {
    const w = await kur()
    const herIkisi = { id: 5, ad: 'Her Ikisi Cari', bakiye: 1000, tur: 'Her Ikisi' }
    const etiketler = finansEtiketleri(w, herIkisi)

    expect(etiketler).toContain(tahsilatAl)
    expect(etiketler).not.toContain(odemeYap)
  })

  it('tedarikci pozitif bakiyede Odeme Yap onerilen aksiyon olarak uste gelir', async () => {
    const w = await kur()
    const tedarikciAlacakli = { id: 6, ad: 'Tedarikci Alacakli', bakiye: 1000, tur: 'Tedarikci' }
    const etiketler = finansEtiketleri(w, tedarikciAlacakli)

    expect(etiketler).toEqual([odemeYap, tahsilatAl])
  })

  it('tedarikci borclu bakiyede Tahsilat Al onerilir, Odeme Yap menude kalir', async () => {
    const w = await kur()
    const tedarikciBorclu = { id: 7, ad: 'Tedarikci Borclu', bakiye: -500, tur: 'Tedarikci' }
    const etiketler = finansEtiketleri(w, tedarikciBorclu)

    expect(etiketler).toContain(odemeYap)
    expect(etiketler.indexOf(tahsilatAl)).toBeLessThan(etiketler.indexOf(odemeYap))
    expect(etiketler.indexOf(tahsilatAl)).toBe(0)
  })

  it('musteri ve Her Ikisi turlarinde Odeme Yap hicbir bakiyede listelenmez', async () => {
    const w = await kur()
    const musteriler = [
      { id: 8, ad: 'Musteri Borclu', bakiye: -3280, tur: 'Musteri' },
      { id: 9, ad: 'Musteri Notr', bakiye: 0, tur: 'Musteri' },
      { id: 10, ad: 'Her Ikisi Borclu', bakiye: -500, tur: 'Her Ikisi' }
    ]
    musteriler.forEach((cari) => {
      const etiketler = finansEtiketleri(w, cari)
      expect(etiketler).toContain(tahsilatAl)
      expect(etiketler).not.toContain(odemeYap)
    })
  })
})
