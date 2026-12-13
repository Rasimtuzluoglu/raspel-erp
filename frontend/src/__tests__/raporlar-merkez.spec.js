import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import i18n from '../i18n.js'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import Raporlar from '../views/Raporlar.vue'

/**
 * Rapor Merkezi / Genel Bakış katmanı (davranış testleri):
 * - varsayılan açılış genel bakış, rapor içeriği kapalı,
 * - arama genel bakış kartlarını da filtreler,
 * - kartla rapor açma + son kullanılanların localStorage'a yazılması,
 * - boş durumdan modüle geçiş (router.push),
 * - genel bakış kartındaki tek favori yıldızı.
 */

const push = vi.fn()

vi.mock('vue-router', () => ({
  useRouter: () => ({ push })
}))

vi.mock('../api/index.js', () => ({
  raporAPI: {
    cariEkstre: vi.fn().mockResolvedValue({ data: null }),
    gelirGider: vi.fn().mockResolvedValue({ data: null }),
    // KDV boş: toplamlar sıfır -> "bu dönemde KDV kaydı yok" boş durumu.
    kdv: vi.fn().mockResolvedValue({ data: { toplamKdvCikis: 0, toplamKdvGiris: 0, kdvFarki: 0 } }),
    yaslandirma: vi.fn().mockResolvedValue({ data: { satirlar: [] } }),
    cariKarlilik: vi.fn().mockResolvedValue({ data: { satirlar: [] } }),
    epostaGonderPdf: vi.fn().mockResolvedValue({ data: {} })
  },
  cariHesapAPI: {
    filtreli: vi.fn().mockResolvedValue({ data: [] }),
    getById: vi.fn().mockResolvedValue({ data: null })
  },
  dovizAPI: {
    getKurlar: vi.fn().mockResolvedValue({ data: [] }),
    guncelle: vi.fn().mockResolvedValue({ data: [] })
  }
}))

vi.mock('vue-chartjs', () => ({
  Bar: { name: 'Bar', template: '<div />' },
  Doughnut: { name: 'Doughnut', template: '<div />' }
}))

// PrimeVue bileşenleri ana uygulamada global; testte minimal karşılıkları.
const ButtonStub = {
  name: 'Button',
  props: ['label', 'icon'],
  emits: ['click'],
  template: '<button type="button" @click="$emit(\'click\')">{{ label }}</button>'
}

const InputTextStub = {
  name: 'InputText',
  props: ['modelValue', 'placeholder'],
  emits: ['update:modelValue'],
  template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}

const bosBilesen = { template: '<div><slot /></div>' }

const STUBLAR = {
  Button: ButtonStub,
  InputText: InputTextStub,
  Dropdown: true,
  Select: true,
  DatePicker: true,
  DataTable: bosBilesen,
  Column: true,
  Message: true,
  TabView: bosBilesen,
  TabPanel: bosBilesen,
  RaporAraclari: true,
  PivotRaporTab: true,
  RaporTedarikciUrunler: true,
  RaporUrunKarlilik: true,
  RaporNakitAkisi: true,
  RaporTemsilci: true,
  AppDialog: true
}

const mountEt = () => mount(Raporlar, {
  global: {
    plugins: [createPinia(), i18n, ToastService],
    components: { EmptyState, SkeletonLoader, Button: ButtonStub },
    stubs: STUBLAR
  }
})

const butonMetni = (wrapper, metin) =>
  wrapper.findAll('button').find((b) => (b.text() || '').trim() === metin)

describe('Rapor Merkezi — genel bakış', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    push.mockClear()
    i18n.global.locale.value = 'tr'
  })

  it('varsayılan açılışta genel bakış gösterilir, rapor içeriği kapalıdır', async () => {
    const w = mountEt()
    await flushPromises()

    expect(w.find('.merkez').exists()).toBe(true)
    expect(w.find('.rapor-baslik').exists()).toBe(false)
    // 4 durum kartı: favori, son kullanılan, tarih aralığı, para birimi.
    expect(w.findAll('.merkez-durum')).toHaveLength(4)
    // Kategori kartları: 10 raporun tamamı listelenir.
    expect(w.findAll('.merkez-kart')).toHaveLength(10)
    // Son kullanılan yoksa boş durum metni.
    expect(w.text()).toContain('Henüz rapor açmadınız')
    expect(w.find('.merkez-son-oge').exists()).toBe(false)
    w.unmount()
  })

  it('arama genel bakış kartlarını filtreler, eşleşme yoksa mesaj gösterir', async () => {
    const w = mountEt()
    await flushPromises()

    const arama = w.findAll('.rapor-arama-girdi')[0]
    await arama.setValue('kdv')
    expect(w.findAll('.merkez-kart')).toHaveLength(1)
    expect(w.text()).toContain('KDV Raporu')

    await arama.setValue('yok-boyle-rapor')
    expect(w.findAll('.merkez-kart')).toHaveLength(0)
    expect(w.find('.merkez-bos--orta').exists()).toBe(true)
    w.unmount()
  })

  it('kartla rapor açar ve son kullanılanlar listesini günceller', async () => {
    const w = mountEt()
    await flushPromises()

    // 3. kart: KDV Raporu (finans grubu sırası).
    await w.findAll('.merkez-kart-govde')[2].trigger('click')
    await flushPromises()

    expect(w.find('.merkez').exists()).toBe(false)
    expect(w.find('.rapor-baslik').exists()).toBe(true)
    expect(w.text()).toContain('KDV Raporu')

    const kayitli = JSON.parse(localStorage.getItem('raspel_son_raporlar'))
    expect(kayitli).toEqual(['kdv'])

    // Genel bakışa dönünce chip olarak görünür.
    await w.find('.raporlar-nav-oge--merkez').trigger('click')
    await flushPromises()
    expect(w.find('.merkez-son-oge').exists()).toBe(true)
    expect(w.find('.merkez-son-oge').text()).toContain('KDV Raporu')
    w.unmount()
  })

  it('boş durumdaki ikincil CTA modüle yönlendirir, filtre temizleme korunur', async () => {
    const w = mountEt()
    await flushPromises()

    // KDV raporu boş döner -> boş durum + "Fatura oluştur" CTA'sı.
    await w.findAll('.merkez-kart-govde')[2].trigger('click')
    await flushPromises()
    expect(w.text()).toContain('Filtreleri temizle')

    const cta = butonMetni(w, 'Fatura oluştur')
    expect(cta).toBeTruthy()
    await cta.trigger('click')
    expect(push).toHaveBeenCalledWith('/faturalar/yeni')
    w.unmount()
  })

  it('kart yıldızı tek kontrol: favori sayısını ve kaydı günceller', async () => {
    const w = mountEt()
    await flushPromises()

    const yildiz = w.findAll('.merkez-kart-favori')[0]
    expect(yildiz.attributes('aria-pressed')).toBe('false')
    await yildiz.trigger('click')

    expect(w.findAll('.merkez-kart-favori')[0].attributes('aria-pressed')).toBe('true')
    expect(w.findAll('.merkez-durum')[0].text()).toContain('1')
    const favoriler = JSON.parse(localStorage.getItem('raspel_favori_raporlar'))
    expect(favoriler.map((f) => f.key)).toEqual(['cariEkstre'])
    w.unmount()
  })
})
