import { describe, it, expect, vi, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { masrafAPI, projeAPI } from '../../api/index.js'
import Masraflar from '../Masraflar.vue'

vi.mock('../../api/index.js', () => ({
  masrafAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: [] } })),
    filtreli: vi.fn(() =>
      Promise.resolve({
        data: {
          content: [{
            id: 1,
            tarih: '2026-10-01',
            kategori: 'OFIS',
            aciklama: 'Kırtasiye',
            tutar: 750,
            masrafMerkezi: 'Merkez A',
            projeId: 5
          }],
          totalElements: 1
        }
      })
    ),
    ozet: vi.fn(() =>
      Promise.resolve({
        data: { buAyToplam: 1500, buYilToplam: 9000, buYilKdv: 1800, toplamKayit: 14 }
      })
    ),
    masrafMerkeziRaporu: vi.fn(() =>
      Promise.resolve({
        data: {
          satirlar: [
            { masrafMerkezi: 'ATANMAMIS', adet: 2, tutar: 1200, matrah: 1000, kdvTutar: 200 },
            { masrafMerkezi: 'Merkez A', adet: 1, tutar: 600, matrah: 500, kdvTutar: 100 }
          ],
          toplamAdet: 3,
          toplamTutar: 1800,
          toplamMatrah: 1500,
          toplamKdv: 300
        }
      })
    ),
    create: vi.fn(() => Promise.resolve({ data: {} })),
    update: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn()
  },
  projeAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: [{ id: 5, ad: 'Proje Alfa' }] } }))
  },
  kasaAPI: {
    getAllKasalar: vi.fn(() => Promise.resolve({ data: { content: [] } }))
  },
  bankaAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: [] } }))
  },
  cariHesapAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: [] } }))
  },
  excelAPI: {
    masraflar: vi.fn(() => Promise.resolve({ data: new Blob([]) }))
  }
}))

const stubs = {
  PageHeader: {
    props: ['title', 'subtitle', 'icon'],
    template: '<div class="ph">{{ title }}<slot name="actions" /></div>'
  },
  KpiKart: {
    props: ['baslik', 'deger'],
    template: '<div class="kpi">{{ baslik }}:{{ deger }}</div>'
  },
  AppDataTable: { props: ['value'], template: '<div class="tbl"><slot /></div>' },
  Column: true,
  EmptyState: true,
  Button: { template: '<button type="button"><slot /></button>' },
  Dialog: { template: '<div><slot /><slot name="footer" /></div>' },
  AppDialog: { props: ['visible'], template: '<div v-if="visible"><slot /><slot name="footer" /></div>' },
  InputText: true,
  InputNumber: true,
  Textarea: true,
  Dropdown: true,
  Select: true,
  DatePicker: true,
  Message: true,
  SatirEylemleri: true,
  MasrafDetayDrawer: true,
  SkeletonLoader: true,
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
  mount(Masraflar, {
    global: {
      plugins: [createPinia(), ToastService, ConfirmationService, i18n],
      stubs
    }
  })

describe('Masraflar.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('listeyi ve KPI özetini yükler', async () => {
    const w = kur()
    await flushPromises()
    expect(masrafAPI.filtreli).toHaveBeenCalledTimes(1)
    expect(masrafAPI.ozet).toHaveBeenCalledTimes(1)
    expect(w.text()).toContain('Bu Ay Toplam:1500')
    expect(w.text()).toContain('Bu Yıl Toplam:9000')
    expect(w.text()).toContain('Bu Yıl KDV:1800')
    expect(w.text()).toContain('Kayıt Sayısı:14')
  })

  it('proje listesini yükler ve mobil kartta masraf merkezi/proje adını gösterir', async () => {
    const w = kur()
    await flushPromises()
    expect(projeAPI.getAll).toHaveBeenCalledWith({ size: 500 })
    expect(w.vm.projeAdi(5)).toBe('Proje Alfa')
    expect(w.vm.projeAdi(99)).toBe('-')
    expect(w.text()).toContain('Merkez A')
    expect(w.text()).toContain('Proje Alfa')
  })

  it('yeni masrafta masraf merkezi ve proje payloada eklenir', async () => {
    const w = kur()
    await flushPromises()
    w.vm.dialogAc()
    w.vm.form.kategori = 'YAKIT'
    w.vm.form.tutar = 120
    w.vm.form.masrafMerkezi = '  Merkez B  '
    w.vm.form.projeId = 5
    await w.vm.$nextTick()
    await w.vm.kaydet()
    await flushPromises()
    expect(masrafAPI.create).toHaveBeenCalledTimes(1)
    expect(masrafAPI.create.mock.calls[0][0]).toMatchObject({
      kategori: 'YAKIT',
      tutar: 120,
      masrafMerkezi: 'Merkez B',
      projeId: 5
    })
  })

  it('düzenlemede yeni alanlar ön doldurulur ve boş masraf merkezi null gider', async () => {
    const w = kur()
    await flushPromises()
    w.vm.dialogAc({
      id: 7,
      tarih: '2026-01-15',
      kategori: 'YEMEK',
      tutar: 100,
      masrafMerkezi: 'Merkez B',
      projeId: 5
    })
    expect(w.vm.form.masrafMerkezi).toBe('Merkez B')
    expect(w.vm.form.projeId).toBe(5)
    w.vm.form.masrafMerkezi = '   '
    await w.vm.$nextTick()
    await w.vm.kaydet()
    await flushPromises()
    expect(masrafAPI.update).toHaveBeenCalledWith(
      7,
      expect.objectContaining({ masrafMerkezi: null, projeId: 5 })
    )
  })

  it('filtre çubuğu projeId ve masrafMerkezi parametrelerini gönderir, temizle sıfırlar', async () => {
    const w = kur()
    await flushPromises()
    w.vm.projeFiltre = 5
    w.vm.masrafMerkeziFiltre = 'Merkez A'
    w.vm.filtreDegisti()
    await flushPromises()
    expect(masrafAPI.filtreli).toHaveBeenLastCalledWith(
      expect.objectContaining({ projeId: 5, masrafMerkezi: 'Merkez A' })
    )
    w.vm.filtreTemizle()
    await flushPromises()
    const sonParametre = masrafAPI.filtreli.mock.calls.at(-1)[0]
    expect(sonParametre.projeId).toBeUndefined()
    expect(sonParametre.masrafMerkezi).toBeUndefined()
  })

  it('masraf merkezi raporunu varsayılan yıl aralığıyla yükler ve ATANMAMIS çevirisini kullanır', async () => {
    const w = kur()
    await flushPromises()
    const yil = new Date().getFullYear()
    expect(masrafAPI.masrafMerkeziRaporu).toHaveBeenCalledTimes(1)
    expect(masrafAPI.masrafMerkeziRaporu).toHaveBeenCalledWith({
      baslangic: `${yil}-01-01`,
      bitis: expect.stringMatching(/^\d{4}-\d{2}-\d{2}$/)
    })
    const metin = w.text()
    expect(metin).toContain('Masraf Merkezi Raporu')
    expect(metin).toContain('Atanmamış')
    expect(metin).toContain('Merkez A')
    expect(metin).toContain('Toplam Adet:3')
    expect(metin).toContain('Toplam Tutar:1800')
    expect(metin).toContain('Toplam Matrah:1500')
    expect(metin).toContain('Toplam KDV:300')
    expect(w.find('[data-test="mm-rapor-tablo"]').exists()).toBe(true)
  })

  it('rapor hata verdiğinde hata mesajı ve tekrar dene gösterir', async () => {
    masrafAPI.masrafMerkeziRaporu.mockRejectedValueOnce(new Error('sunucu hatası'))
    const w = kur()
    await flushPromises()
    expect(w.text()).toContain('Rapor yüklenemedi')
    const tekrar = w.find('.ld-hata button')
    expect(tekrar.exists()).toBe(true)
    await tekrar.trigger('click')
    await flushPromises()
    expect(masrafAPI.masrafMerkeziRaporu).toHaveBeenCalledTimes(2)
    expect(w.find('[data-test="mm-rapor-tablo"]').exists()).toBe(true)
  })

  it('rapor boş döndüğünde boş durum mesajı gösterir', async () => {
    masrafAPI.masrafMerkeziRaporu.mockResolvedValueOnce({
      data: { satirlar: [], toplamAdet: 0, toplamTutar: 0, toplamMatrah: 0, toplamKdv: 0 }
    })
    const w = kur()
    await flushPromises()
    expect(w.text()).toContain('Seçilen aralıkta masraf bulunamadı')
    expect(w.find('[data-test="mm-rapor-tablo"]').exists()).toBe(false)
  })

  it('rapor tarih alanları label ile input-id üzerinden ilişkilendirilir', () => {
    const kaynak = readFileSync(join(process.cwd(), 'src/components/MasrafMerkeziRaporu.vue'), 'utf8')
    expect(kaynak).toContain('for="mm-rapor-baslangic-girdi"')
    expect(kaynak).toContain('input-id="mm-rapor-baslangic-girdi"')
    expect(kaynak).toContain('for="mm-rapor-bitis-girdi"')
    expect(kaynak).toContain('input-id="mm-rapor-bitis-girdi"')
    // DatePicker kök span'ine id verilmez; label doğrudan input'a bağlanır.
    expect(kaynak).not.toContain(' id="mm-rapor-baslangic"')
    expect(kaynak).not.toContain(' id="mm-rapor-bitis"')
    // data-test kancaları korunur.
    expect(kaynak).toContain('data-test="mm-rapor-baslangic"')
    expect(kaynak).toContain('data-test="mm-rapor-bitis"')
  })
})
