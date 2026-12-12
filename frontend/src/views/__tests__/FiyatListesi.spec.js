import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import { fiyatListesiAPI, stokAPI } from '../../api/index.js'
import FiyatListesi from '../FiyatListesi.vue'

const fiyatlar = [
  {
    id: 1,
    stokId: 101,
    stokAdi: 'Un 50 kg',
    alisFiyat: 100,
    satisFiyat: 120,
    gecerliBaslangic: '2026-01-01',
    gecerliBitis: null
  }
]

vi.mock('../../api/index.js', () => ({
  fiyatListesiAPI: {
    getAll: vi.fn(() => Promise.resolve({ data: { content: fiyatlar, totalElements: fiyatlar.length } })),
    create: vi.fn(() => Promise.resolve({ data: {} })),
    update: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  },
  stokAPI: {
    ara: vi.fn(() => Promise.resolve({ data: [] })),
    getAll: vi.fn(() => Promise.resolve({ data: { content: [] } }))
  }
}))

const stubs = {
  AppDataTable: { props: ['value'], template: '<div class="tablo"><slot /></div>' },
  Column: true,
  Button: { template: '<button class="btn" />' },
  Dropdown: { props: ['options', 'modelValue'], template: '<div class="dropdown" />' },
  InputNumber: true,
  DatePicker: true,
  Textarea: true,
  AppDialog: {
    props: ['visible', 'header'],
    template: '<div class="dialog"><slot /><slot name="footer" /></div>'
  }
}

const kur = () =>
  mount(FiyatListesi, {
    global: { plugins: [ToastService, ConfirmationService, i18n], stubs }
  })

// Onceden `stokAPI.getAll()` tek istekte yalniz ilk 50 stogu getiriyordu;
// 50. stoktan sonrasi secilemiyordu. Artik urun secici sunucu aramali.
describe('FiyatListesi.vue urun secici', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('urun secici icin tum katalog yerine sunucu aramasi kullanilir', async () => {
    kur()
    await flushPromises()

    expect(stokAPI.getAll).not.toHaveBeenCalled()
    expect(stokAPI.ara).toHaveBeenCalled()
  })

  it('50+ stok arama sonucu seceneklerde gorunur (eski 50 tavan yok)', async () => {
    vi.useFakeTimers()
    try {
      const cokStok = Array.from({ length: 60 }, (_, i) => ({ id: i + 1, ad: `Stok ${i + 1}`, stokKodu: `K${i}` }))
      stokAPI.ara.mockResolvedValue({ data: cokStok })

      const w = kur()
      await flushPromises()

      expect(w.vm.stokSecenekleri).toHaveLength(60)

      // Katalogun sonundaki bir urun de aramayla bulunabilir (eski davranista
      // ilk 50 disindaki urun hic gelmiyordu).
      stokAPI.ara.mockResolvedValue({ data: [{ id: 5000, ad: 'Katalog sonu urun' }] })
      // PrimeVue 4 Select/Dropdown filtre olayi `{ originalEvent, value }` yayar.
      w.vm.stokFiltrele({ originalEvent: {}, value: 'katalog sonu' })
      await vi.advanceTimersByTimeAsync(300)

      expect(stokAPI.ara).toHaveBeenLastCalledWith('katalog sonu')
      expect(w.vm.stokSecenekleri.map((s) => s.id)).toContain(5000)
    } finally {
      vi.useRealTimers()
    }
  })

  it('secili urun arama sonucunda yoksa etiketiyle listede kalir', async () => {
    stokAPI.ara.mockResolvedValue({ data: [{ id: 5, ad: 'Un' }] })

    const w = kur()
    await flushPromises()

    w.vm.dialogAc({ ...fiyatlar[0], stokId: 999, stokAdi: 'Listede olmayan urun' })

    expect(w.vm.stokSecenekleri[0]).toMatchObject({ id: 999, ad: 'Listede olmayan urun' })
    expect(w.vm.stokSecenekleri).toHaveLength(2)
  })

  it('secimi korur ve duzenlemede mevcut stok etiketini gosterir', async () => {
    stokAPI.ara.mockResolvedValue({ data: [{ id: 101, ad: 'Un 50 kg' }] })
    const w = kur()
    await flushPromises()

    w.vm.dialogAc(fiyatlar[0])
    expect(w.vm.seciliStok).toMatchObject({ id: 101, ad: 'Un 50 kg' })
    expect(w.vm.form.stokId).toBe(101)

    w.vm.stokSecildi(null)
    expect(w.vm.seciliStok).toBeNull()
  })

  it('liste kirpilirsa sessiz kalmaz (log)', async () => {
    const uyari = vi.spyOn(console, 'warn').mockImplementation(() => {})
    fiyatListesiAPI.getAll.mockResolvedValueOnce({
      data: { content: fiyatlar, totalElements: 250 }
    })

    const w = kur()
    await flushPromises()

    expect(w.vm.list).toHaveLength(1)
    expect(uyari).toHaveBeenCalledTimes(1)
    expect(uyari.mock.calls[0][0]).toContain('1/250')
  })

  // Kaydetme sozlesmesi: backend `FiyatListesiDTO` alan adlari
  // (stokAdi/alisFiyat/satisFiyat/gecerliBaslangic/gecerliBitis). Eskiden
  // `satisFiyati` gonderiliyordu ve her kayit 400 "Satis fiyati zorunludur"
  // ile reddediliyordu.
  it('kaydetme payload’i DTO alan adlariyla gonderilir', async () => {
    const w = kur()
    await flushPromises()

    w.vm.form.stokId = 101
    w.vm.form.alisFiyat = 100
    w.vm.form.satisFiyat = 130

    await w.vm.kaydet()

    expect(fiyatListesiAPI.create).toHaveBeenCalledTimes(1)
    const payload = fiyatListesiAPI.create.mock.calls[0][0]
    expect(payload).toMatchObject({ stokId: 101, alisFiyat: 100, satisFiyat: 130 })
    expect(payload.satisFiyati).toBeUndefined()
    expect(payload.gecerlilikBaslangic).toBeUndefined()
    expect(typeof payload.gecerliBaslangic).toBe('string')
  })
})
