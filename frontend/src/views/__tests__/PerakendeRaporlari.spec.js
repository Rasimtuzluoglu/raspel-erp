import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  zRaporu: vi.fn(),
  subePerformansi: vi.fn(),
  stokDevir: vi.fn(),
  kampanyaSadakat: vi.fn(),
  kasiyerPerformansi: vi.fn()
}))
vi.mock('../../api/index.js', () => ({ perakendeRaporAPI: api }))

import PerakendeRaporlari from '../PerakendeRaporlari.vue'

const stubs = {
  PageHeader: { props: ['title'], template: '<header><h1>{{ title }}</h1><slot name="actions" /></header>' },
  Button: { props: ['label'], template: '<button>{{ label }}</button>' }
}

describe('PerakendeRaporlari', () => {
  beforeEach(() => {
    Object.values(api).forEach((f) => f.mockReset())
    api.zRaporu.mockResolvedValue({
      data: {
        toplamSatis: 1250, satisAdedi: 5, nakit: 700, kart: 400, veresiye: 100, diger: 50,
        iade: 20, iptal: 10, nakitFark: -5, vardiyaSayisi: 2, acikVardiyaSayisi: 1,
        vardiyalar: [{
          vardiyaId: 1, kasaAd: 'Kasa 1', subeAd: 'Merkez', kasiyerAd: 'Ayşe',
          acilisZamani: '2026-12-19T08:00:00', kapanisZamani: null, satisToplam: 900, nakit: 500, fark: -5
        }]
      }
    })
    api.subePerformansi.mockResolvedValue({
      data: [{ subeId: 1, subeAd: 'Merkez', satisAdedi: 3, ciro: 1000, ortalamaSepet: 333.33, maliyet: 600, brutKar: 400, marjYuzde: 40, iadeTutari: 10, iptalAdedi: 1 }]
    })
    api.stokDevir.mockResolvedValue({ data: [{ stokId: 1, stokKodu: 'S1', ad: 'Un', birim: 'Kg', mevcut: 10, donemCikis: 30, gunlukTuketim: 1, devirGun: 10, hasarMiktar: 2, hasarOrani: 16.7 }] })
    api.kampanyaSadakat.mockResolvedValue({ data: { toplamCiro: 1000, faturaSayisi: 4, kampanyaIndirimi: 50, hediyeCekiTutari: 10, sadakatKullanilanPuan: 5, sadakatKazanilanPuan: 12, degisimKredisiTutari: 3, etkilenenFaturaSayisi: 2, indirimOrani: 6.8, kampanyaEtkiliCiro: 500, netEtki: 932 } })
    api.kasiyerPerformansi.mockResolvedValue({ data: [{ kullaniciId: 7, kullaniciAd: 'Ayşe', vardiyaSayisi: 2, satisAdedi: 3, satisToplam: 1000, ortalamaSepet: 333.33, nakitFark: -5, iptalAdedi: 1 }] })
  })

  it('Z raporunu yukler, KPI ve vardiyalari gosterir', async () => {
    const w = mount(PerakendeRaporlari, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    expect(api.zRaporu).toHaveBeenCalledWith(expect.objectContaining({ baslangic: expect.any(String), bitis: expect.any(String) }))
    expect(w.text()).toContain('1.250,00 ₺')
    expect(w.text()).toContain('Kasa 1')
    expect(w.text()).toContain('Merkez')
  })

  it('sekme degisince ilgili rapor API cagrilir ve tablo gosterilir', async () => {
    const w = mount(PerakendeRaporlari, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    await w.vm.sekmeSec('sube')
    await flushPromises()
    expect(api.subePerformansi).toHaveBeenCalled()
    expect(w.text()).toContain('%40')

    await w.vm.sekmeSec('stok')
    await flushPromises()
    expect(w.text()).toContain('Un')
    expect(w.text()).toContain('%16,7')

    await w.vm.sekmeSec('kampanya')
    await flushPromises()
    expect(w.text()).toContain('932,00 ₺')

    await w.vm.sekmeSec('kasiyer')
    await flushPromises()
    expect(w.text()).toContain('Ayşe')
  })

  it('hata durumunda uyari gosterir', async () => {
    api.zRaporu.mockRejectedValue({ response: { data: { message: 'Yetki yok' } } })
    const w = mount(PerakendeRaporlari, { global: { plugins: [i18n], stubs } })
    await flushPromises()
    expect(w.text()).toContain('Yetki yok')
  })
})
