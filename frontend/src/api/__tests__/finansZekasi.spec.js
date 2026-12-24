import { vi, describe, it, expect, beforeEach } from 'vitest'

vi.mock('../client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../client.js'
import { finansZekasiAPI } from '../modules/finansZekasi.js'

describe('finansZekasiAPI', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('pozisyon ve projeksiyon parametreleriyle GET atar', () => {
    finansZekasiAPI.pozisyon({ gun: 30 })
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/pozisyon', { params: { gun: 30 } })

    finansZekasiAPI.projeksiyon({ gun: 90, senaryo: 'IYIMSER' })
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/projeksiyon', {
      params: { gun: 90, senaryo: 'IYIMSER' }
    })
  })

  it('tahsilat skorlari, risk ozeti ve musteri performansi dogru yollara gider', () => {
    finansZekasiAPI.tahsilatSkorlari()
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/tahsilat-skorlari')

    finansZekasiAPI.riskOzeti()
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/risk-ozeti')

    finansZekasiAPI.musteriPerformansi(42)
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/musteri-performansi/42')
  })

  it('transfer islemleri durum filtresi, olusturma, karar ve iptal uclarini cagirir', () => {
    finansZekasiAPI.transferler('ONAY_BEKLIYOR')
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/transferler', {
      params: { durum: 'ONAY_BEKLIYOR' }
    })
    finansZekasiAPI.transferler()
    expect(apiClient.get).toHaveBeenLastCalledWith('/finans-zekasi/transferler', { params: {} })

    const govde = { kaynakBankaId: 1, hedefBankaId: 2, tutar: 100 }
    finansZekasiAPI.transferOlustur(govde)
    expect(apiClient.post).toHaveBeenCalledWith('/finans-zekasi/transferler', govde)

    finansZekasiAPI.transferKarar(5, { onay: true, gerekce: '' })
    expect(apiClient.post).toHaveBeenCalledWith('/finans-zekasi/transferler/5/karar', {
      onay: true,
      gerekce: ''
    })

    finansZekasiAPI.transferIptal(5)
    expect(apiClient.post).toHaveBeenCalledWith('/finans-zekasi/transferler/5/iptal')
  })

  it('POS komisyon kurallari ve hesaplama uclarini cagirir', () => {
    finansZekasiAPI.posKurallari()
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/pos-kurallari')

    const kural = { bankaId: 1, kartMarka: 'VISA', komisyonOrani: 1.5 }
    finansZekasiAPI.posKuraliKaydet(kural)
    expect(apiClient.post).toHaveBeenCalledWith('/finans-zekasi/pos-kurallari', kural)

    finansZekasiAPI.posKuraliSil(7)
    expect(apiClient.delete).toHaveBeenCalledWith('/finans-zekasi/pos-kurallari/7')

    const hesap = { tutar: 1000, posId: 3, taksitSayisi: 1 }
    finansZekasiAPI.posKomisyonHesapla(hesap)
    expect(apiClient.post).toHaveBeenCalledWith('/finans-zekasi/pos-komisyon-hesapla', hesap)
  })

  it('plan kalemleri, butce, kredi ve mutabakat uclarini cagirir', () => {
    finansZekasiAPI.planKalemleri()
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/plan-kalemleri')

    const kalem = { tur: 'GIDER', aciklama: 'Kira', tutar: 100 }
    finansZekasiAPI.planKalemiKaydet(kalem)
    expect(apiClient.post).toHaveBeenCalledWith('/finans-zekasi/plan-kalemleri', kalem)

    finansZekasiAPI.planKalemiSil(11)
    expect(apiClient.delete).toHaveBeenCalledWith('/finans-zekasi/plan-kalemleri/11')

    finansZekasiAPI.butceKarsilastirma({ yil: 2026, ay: 12 })
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/butce-karsilastirma', {
      params: { yil: 2026, ay: 12 }
    })

    finansZekasiAPI.krediDurumu(10)
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/kredi-durumu/10')

    finansZekasiAPI.krediIstekleri('BEKLIYOR')
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/kredi-istekleri', {
      params: { durum: 'BEKLIYOR' }
    })
    finansZekasiAPI.krediIstekleri()
    expect(apiClient.get).toHaveBeenLastCalledWith('/finans-zekasi/kredi-istekleri', { params: {} })

    const talep = { cariId: 10, tutar: 500, islemTur: 'FATURA' }
    finansZekasiAPI.krediIstegiOlustur(talep)
    expect(apiClient.post).toHaveBeenCalledWith('/finans-zekasi/kredi-istekleri', talep)

    finansZekasiAPI.krediIstegiKarar(9, { onay: false, gerekce: 'Riskli' })
    expect(apiClient.post).toHaveBeenCalledWith('/finans-zekasi/kredi-istekleri/9/karar', {
      onay: false,
      gerekce: 'Riskli'
    })

    finansZekasiAPI.mutabakatOzeti(1)
    expect(apiClient.get).toHaveBeenCalledWith('/finans-zekasi/mutabakat-ozeti', {
      params: { bankaId: 1 }
    })
  })
})
