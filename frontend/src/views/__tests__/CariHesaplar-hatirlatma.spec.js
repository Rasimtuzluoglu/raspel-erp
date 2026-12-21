import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import CariHesaplar from '../CariHesaplar.vue'
import CariListePaneli from '../../components/cari/CariListePaneli.vue'
import { formatCurrency } from '../../utils/format.js'

const { toastMock, hatirlatMock, filtreliMock } = vi.hoisted(() => ({
  toastMock: { basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() },
  hatirlatMock: vi.fn(),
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
  tahsilatAPI: { hatirlat: hatirlatMock },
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

const borclu = {
  id: 8,
  ad: 'Borclu Cari',
  bakiye: -3280,
  tur: 'Musteri',
  telefon: '0555 111 22 33',
  email: 'borclu@ornek.com',
  aktif: true
}
const alacakli = {
  id: 4,
  ad: 'Alacakli Cari',
  bakiye: 1000,
  tur: 'Musteri',
  telefon: '0555 999 88 77',
  email: 'alacakli@ornek.com',
  aktif: true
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

const eylemBul = (liste, etiket) => liste.find((item) => item.etiket === etiket)

describe('CariHesaplar - cari satirindan odeme hatirlatmasi', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    filtreliMock.mockResolvedValue({
      data: { content: [alacakli, borclu], totalElements: 2 }
    })
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('borclu caride e-posta ve WhatsApp hatirlatma aksiyonlari finans grubunda bulunur', async () => {
    const w = await kur()
    expect(filtreliMock).toHaveBeenCalled()
    const borcluEylemleri = eylemListesi(w, borclu)
    const finansGrubu = borcluEylemleri.findIndex((item) => item.grup === i18n.global.t('cariHesaplar.grupFinans'))
    const eposta = borcluEylemleri.findIndex((item) => item.etiket === i18n.global.t('cariHesaplar.epostaHatirlat'))
    const whatsapp = borcluEylemleri.findIndex((item) => item.etiket === i18n.global.t('cariHesaplar.whatsappHatirlat'))
    expect(finansGrubu).toBeGreaterThanOrEqual(0)
    expect(eposta).toBeGreaterThan(finansGrubu)
    expect(whatsapp).toBeGreaterThan(eposta)

    const alacakliEylemleri = eylemListesi(w, alacakli)
    expect(eylemBul(alacakliEylemleri, i18n.global.t('cariHesaplar.epostaHatirlat'))).toBeUndefined()
    expect(eylemBul(alacakliEylemleri, i18n.global.t('cariHesaplar.whatsappHatirlat'))).toBeUndefined()
  })

  it('e-posta hatirlatmasi tahsilatAPI.hatirlat cagirir ve basari toasti gosterir', async () => {
    hatirlatMock.mockResolvedValueOnce({ data: { gonderilen: 2 } })
    const w = await kur()
    const eposta = eylemBul(eylemListesi(w, borclu), i18n.global.t('cariHesaplar.epostaHatirlat'))

    await eposta.islem()
    await flushPromises()

    expect(hatirlatMock).toHaveBeenCalledWith(8)
    expect(toastMock.basarili).toHaveBeenCalledWith(
      i18n.global.t('tahsilat.hatirlatmaGonderildi', { ad: 'Borclu Cari', n: 2 })
    )
  })

  it('e-posta hatirlatmasi hata verirse hata toasti gosterir', async () => {
    hatirlatMock.mockRejectedValueOnce({ response: { data: { message: 'Yetki yok' } } })
    const w = await kur()
    const eposta = eylemBul(eylemListesi(w, borclu), i18n.global.t('cariHesaplar.epostaHatirlat'))

    await eposta.islem()
    await flushPromises()

    expect(toastMock.hata).toHaveBeenCalledWith('Yetki yok')

    hatirlatMock.mockRejectedValueOnce(new Error('ag'))
    await eposta.islem()
    expect(toastMock.hata).toHaveBeenCalledWith(i18n.global.t('tahsilat.hatirlatmaGonderilemedi'))
  })

  it('WhatsApp hatirlatmasi telefonu 90 ile normalleyip tahsilat sablonuyla wa.me acar', async () => {
    const openSpy = vi.spyOn(window, 'open').mockImplementation(() => null)
    const w = await kur()
    const whatsapp = eylemBul(eylemListesi(w, borclu), i18n.global.t('cariHesaplar.whatsappHatirlat'))

    await whatsapp.islem()

    expect(openSpy).toHaveBeenCalledTimes(1)
    const [url, hedef] = openSpy.mock.calls[0]
    expect(hedef).toBe('_blank')
    expect(url.startsWith('https://wa.me/905551112233?text=')).toBe(true)
    const mesaj = decodeURIComponent(url.split('?text=')[1])
    expect(mesaj).toBe(
      i18n.global.t('tahsilat.whatsappMesaj', {
        ad: 'Borclu Cari',
        tutar: formatCurrency(3280)
      })
    )
  })

  it('telefonu olmayan borclu caride WhatsApp hatirlatmasi uyari verir ve pencere acmaz', async () => {
    const openSpy = vi.spyOn(window, 'open').mockImplementation(() => null)
    const w = await kur()
    const telefonsuz = { ...borclu, id: 9, ad: 'Telefonsuz Cari', telefon: '' }
    const whatsapp = eylemBul(eylemListesi(w, telefonsuz), i18n.global.t('cariHesaplar.whatsappHatirlat'))

    await whatsapp.islem()

    expect(toastMock.uyari).toHaveBeenCalledWith(i18n.global.t('cariHesaplar.telefonYok'))
    expect(openSpy).not.toHaveBeenCalled()
  })
})
