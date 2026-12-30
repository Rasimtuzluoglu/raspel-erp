import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { projeAPI } from '../../api/index.js'
import Projeler from '../Projeler.vue'

vi.mock('../../api/index.js', () => ({
  projeAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: [] } })),
    karlilik: vi.fn(() =>
      Promise.resolve({
        data: {
          baslangic: '2026-01-01',
          bitis: '2026-12-31',
          projeler: [
            {
              projeId: 1,
              projeAd: 'Proje Alfa',
              durum: 'DEVAM_EDIYOR',
              gelir: 10000,
              gider: 4000,
              masraf: 1000,
              netKar: 5000,
              karMarji: 50
            },
            {
              projeId: 2,
              projeAd: 'Proje Beta',
              durum: 'TAMAMLANDI',
              gelir: 0,
              gider: 200,
              masraf: 100,
              netKar: -300,
              karMarji: null
            }
          ],
          toplamGelir: 10000,
          toplamGider: 4200,
          toplamMasraf: 1100,
          toplamNetKar: 4700
        }
      })
    ),
    create: vi.fn(),
    durumGuncelle: vi.fn(),
    gorevEkle: vi.fn(),
    gorevDurumGuncelle: vi.fn(),
    delete: vi.fn()
  }
}))

const stubs = {
  Toast: true,
  PageHeader: {
    props: ['title'],
    template: '<div class="ph">{{ title }}<slot name="actions" /></div>'
  },
  TabView: { template: '<div class="tab-view"><slot /></div>' },
  TabPanel: {
    props: ['header'],
    template: '<section class="tab-panel"><h2>{{ header }}</h2><slot /></section>'
  },
  DataTable: { template: '<div class="data-table"><slot /></div>' },
  Column: true,
  Tag: {
    props: ['value'],
    template: '<span class="tag">{{ value }}</span>'
  },
  Button: { template: '<button type="button"><slot /></button>' },
  EmptyState: true,
  AppDialog: { props: ['visible'], template: '<div v-if="visible"><slot /><slot name="footer" /></div>' },
  InputText: true,
  Textarea: true,
  DatePicker: true,
  Message: {
    props: ['text'],
    template: '<div class="message">{{ text }}</div>'
  },
  KpiKart: {
    props: ['baslik', 'deger', 'ton'],
    template: '<div class="kpi" :data-ton="ton">{{ baslik }}:<slot name="deger">{{ deger }}</slot></div>'
  },
  ListeDurumu: {
    props: ['yukleniyor', 'hata', 'bos', 'bosMesaj', 'yenidenDene'],
    template: `<div class="liste-durumu-stub">
      <span v-if="yukleniyor" class="ld-yukleniyor">loading</span>
      <span v-if="hata" class="ld-hata">{{ hata }}<button v-if="yenidenDene" type="button" @click="yenidenDene()">retry</button></span>
      <span v-if="bos" class="ld-bos">{{ bosMesaj }}</span>
    </div>`
  }
}

const kur = () =>
  mount(Projeler, {
    global: {
      plugins: [createPinia(), ToastService, ConfirmationService, i18n],
      stubs
    }
  })

describe('Projeler.vue — Kârlılık paneli', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    i18n.global.locale.value = 'tr'
  })

  it('proje listesi ve kârlılık raporunu varsayılan yıl aralığıyla yükler', async () => {
    const w = kur()
    await flushPromises()
    const yil = new Date().getFullYear()
    expect(projeAPI.getAll).toHaveBeenCalledTimes(1)
    expect(projeAPI.karlilik).toHaveBeenCalledTimes(1)
    expect(projeAPI.karlilik).toHaveBeenCalledWith({
      baslangic: `${yil}-01-01`,
      bitis: expect.stringMatching(/^\d{4}-\d{2}-\d{2}$/)
    })
    const metin = w.text()
    expect(metin).toContain('Projeler')
    expect(metin).toContain('Kârlılık')
    expect(metin).toContain('Toplam Gelir:10000')
    expect(metin).toContain('Toplam Gider:4200')
    expect(metin).toContain('Toplam Masraf:1100')
  })

  it('tabloda proje satırlarını, net kâr rengini ve kâr marjını gösterir', async () => {
    const w = kur()
    await flushPromises()
    const satirlar = w.findAll('[data-test="karlilik-tablo"] tbody tr')
    expect(satirlar).toHaveLength(2)
    expect(satirlar[0].text()).toContain('Proje Alfa')
    expect(satirlar[0].text()).toContain('Devam Ediyor')
    expect(satirlar[0].text()).toContain('%50')
    expect(satirlar[0].find('.net-kar-pozitif').exists()).toBe(true)
    expect(satirlar[1].text()).toContain('Proje Beta')
    expect(satirlar[1].text()).toContain('—')
    expect(satirlar[1].find('.net-kar-negatif').exists()).toBe(true)

    const netKar = w.find('[data-test="karlilik-net-kar"]')
    expect(netKar.classes()).toContain('net-kar-pozitif')
    expect(netKar.text()).toContain('4.700')
  })

  it('toplam net kâr negatifse kırmızı sınıf uygular', async () => {
    projeAPI.karlilik.mockResolvedValueOnce({
      data: {
        projeler: [
          {
            projeId: 3,
            projeAd: 'Zarar Projesi',
            durum: 'IPTAL',
            gelir: 100,
            gider: 250,
            masraf: 50,
            netKar: -200,
            karMarji: -200
          }
        ],
        toplamGelir: 100,
        toplamGider: 250,
        toplamMasraf: 50,
        toplamNetKar: -200
      }
    })
    const w = kur()
    await flushPromises()
    const netKar = w.find('[data-test="karlilik-net-kar"]')
    expect(netKar.classes()).toContain('net-kar-negatif')
  })

  it('seçilen tarih aralığını rapor isteğine gönderir', async () => {
    const w = kur()
    await flushPromises()
    w.vm.karlilikBaslangic = new Date(2026, 0, 1)
    w.vm.karlilikBitis = new Date(2026, 2, 31)
    await w.find('[data-test="karlilik-getir"]').trigger('click')
    await flushPromises()
    expect(projeAPI.karlilik).toHaveBeenLastCalledWith({
      baslangic: '2026-01-01',
      bitis: '2026-03-31'
    })
  })

  it('boş kârlılık verisinde boş durum mesajı gösterir', async () => {
    projeAPI.karlilik.mockResolvedValueOnce({
      data: { projeler: [], toplamGelir: 0, toplamGider: 0, toplamMasraf: 0, toplamNetKar: 0 }
    })
    const w = kur()
    await flushPromises()
    expect(w.text()).toContain('Seçilen aralıkta proje kârlılık verisi bulunamadı')
    expect(w.find('[data-test="karlilik-tablo"]').exists()).toBe(false)
    expect(w.find('[data-test="karlilik-kpi"]').exists()).toBe(false)
  })

  it('kârlılık hatasında hata ve tekrar dene gösterir, tekrar denemede yükler', async () => {
    projeAPI.karlilik.mockRejectedValueOnce(new Error('sunucu hatası'))
    const w = kur()
    await flushPromises()
    expect(w.text()).toContain('Kârlılık raporu yüklenemedi')
    const tekrar = w.find('.ld-hata button')
    expect(tekrar.exists()).toBe(true)
    await tekrar.trigger('click')
    await flushPromises()
    expect(projeAPI.karlilik).toHaveBeenCalledTimes(2)
    expect(w.find('[data-test="karlilik-tablo"]').exists()).toBe(true)
  })
})
