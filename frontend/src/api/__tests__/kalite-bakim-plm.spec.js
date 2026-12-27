import { describe, it, expect, vi, beforeEach } from 'vitest'

vi.mock('../client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    patch: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../client.js'
import { kaliteAPI } from '../modules/kalite.js'
import { bakimAPI } from '../modules/bakim.js'
import { plmAPI } from '../modules/plm.js'

describe('kaliteAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, plan, kayit, ncr ve kullanici uclarini dogru yollara baglar', async () => {
    await kaliteAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/kalite/ozet')

    await kaliteAPI.planlar({ durum: 'AKTIF', q: 'KP', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/kalite/planlar', {
      params: { durum: 'AKTIF', q: 'KP', sayfa: 0, boyut: 20 }
    })

    await kaliteAPI.planOlustur({ ad: 'Plan', noktalar: [] })
    expect(apiClient.post).toHaveBeenCalledWith('/kalite/planlar', { ad: 'Plan', noktalar: [] })

    await kaliteAPI.plan(3)
    expect(apiClient.get).toHaveBeenCalledWith('/kalite/planlar/3')

    await kaliteAPI.planGuncelle(3, { ad: 'Plan 2' })
    expect(apiClient.put).toHaveBeenCalledWith('/kalite/planlar/3', { ad: 'Plan 2' })

    await kaliteAPI.planSil(3)
    expect(apiClient.delete).toHaveBeenCalledWith('/kalite/planlar/3')

    await kaliteAPI.kayitlar({ planId: 3, sonuc: 'UYGUN', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/kalite/kayitlar', {
      params: { planId: 3, sonuc: 'UYGUN', sayfa: 0, boyut: 20 }
    })

    await kaliteAPI.kayitOlustur({ planId: 3, noktaId: 11, lotNo: 'L-1' })
    expect(apiClient.post).toHaveBeenCalledWith('/kalite/kayitlar', { planId: 3, noktaId: 11, lotNo: 'L-1' })

    await kaliteAPI.kayitSil(9)
    expect(apiClient.delete).toHaveBeenCalledWith('/kalite/kayitlar/9')

    await kaliteAPI.ncrListe({ durum: 'ACIK', q: 'NCR', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/kalite/ncr', {
      params: { durum: 'ACIK', q: 'NCR', sayfa: 0, boyut: 20 }
    })

    await kaliteAPI.ncrOlustur({ baslik: 'NCR' })
    expect(apiClient.post).toHaveBeenCalledWith('/kalite/ncr', { baslik: 'NCR' })

    await kaliteAPI.ncr(5)
    expect(apiClient.get).toHaveBeenCalledWith('/kalite/ncr/5')

    await kaliteAPI.ncrGuncelle(5, { baslik: 'NCR 2' })
    expect(apiClient.put).toHaveBeenCalledWith('/kalite/ncr/5', { baslik: 'NCR 2' })

    await kaliteAPI.ncrDurumGuncelle(5, { durum: 'INCELEME' })
    expect(apiClient.patch).toHaveBeenCalledWith('/kalite/ncr/5/durum', { durum: 'INCELEME' })

    await kaliteAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/kalite/kullanicilar')
  })
})

describe('bakimAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, ekipman, emir, ariza ve kullanici uclarini dogru yollara baglar', async () => {
    await bakimAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/bakim/ozet')

    await bakimAPI.ekipmanlar({ durum: 'AKTIF', q: 'CNC', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/bakim/ekipmanlar', {
      params: { durum: 'AKTIF', q: 'CNC', sayfa: 0, boyut: 20 }
    })

    await bakimAPI.ekipmanOlustur({ ad: 'Torna' })
    expect(apiClient.post).toHaveBeenCalledWith('/bakim/ekipmanlar', { ad: 'Torna' })

    await bakimAPI.ekipman(4)
    expect(apiClient.get).toHaveBeenCalledWith('/bakim/ekipmanlar/4')

    await bakimAPI.ekipmanGuncelle(4, { ad: 'Torna 2' })
    expect(apiClient.put).toHaveBeenCalledWith('/bakim/ekipmanlar/4', { ad: 'Torna 2' })

    await bakimAPI.ekipmanSil(4)
    expect(apiClient.delete).toHaveBeenCalledWith('/bakim/ekipmanlar/4')

    await bakimAPI.emirler({ durum: 'ACIK', tur: 'ARIZA', q: 'BE', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/bakim/emirler', {
      params: { durum: 'ACIK', tur: 'ARIZA', q: 'BE', sayfa: 0, boyut: 20 }
    })

    await bakimAPI.emirOlustur({ ekipmanId: 4, baslik: 'Bakım' })
    expect(apiClient.post).toHaveBeenCalledWith('/bakim/emirler', { ekipmanId: 4, baslik: 'Bakım' })

    await bakimAPI.emir(7)
    expect(apiClient.get).toHaveBeenCalledWith('/bakim/emirler/7')

    await bakimAPI.emirDurumGuncelle(7, { durum: 'PLANLANDI' })
    expect(apiClient.patch).toHaveBeenCalledWith('/bakim/emirler/7/durum', { durum: 'PLANLANDI' })

    await bakimAPI.emirKalemEkle(7, { tur: 'PARCA', aciklama: 'Rulman', miktar: 1, birimFiyat: 250 })
    expect(apiClient.post).toHaveBeenCalledWith('/bakim/emirler/7/kalemler', {
      tur: 'PARCA',
      aciklama: 'Rulman',
      miktar: 1,
      birimFiyat: 250
    })

    await bakimAPI.emirKalemSil(7, 2)
    expect(apiClient.delete).toHaveBeenCalledWith('/bakim/emirler/7/kalemler/2')

    await bakimAPI.arizalar({ durum: 'ACIK', q: 'tit', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/bakim/arizalar', {
      params: { durum: 'ACIK', q: 'tit', sayfa: 0, boyut: 20 }
    })

    await bakimAPI.arizaOlustur({ ekipmanId: 4, baslik: 'Arıza' })
    expect(apiClient.post).toHaveBeenCalledWith('/bakim/arizalar', { ekipmanId: 4, baslik: 'Arıza' })

    await bakimAPI.ariza(8)
    expect(apiClient.get).toHaveBeenCalledWith('/bakim/arizalar/8')

    await bakimAPI.arizaDurumGuncelle(8, { durum: 'COZULDU', cozum: 'Tamam' })
    expect(apiClient.patch).toHaveBeenCalledWith('/bakim/arizalar/8/durum', { durum: 'COZULDU', cozum: 'Tamam' })

    await bakimAPI.arizaBakimEmriOlustur(8)
    expect(apiClient.post).toHaveBeenCalledWith('/bakim/arizalar/8/bakim-emri')

    await bakimAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/bakim/kullanicilar')
  })
})

describe('plmAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, urun, revizyon, talep, dokuman ve kullanici uclarini dogru yollara baglar', async () => {
    await plmAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/plm/ozet')

    await plmAPI.urunler({ q: 'Red' })
    expect(apiClient.get).toHaveBeenCalledWith('/plm/urunler', { params: { q: 'Red' } })

    await plmAPI.revizyonlar({ urunId: 1, durum: 'TASLAK', q: 'REV', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/plm/revizyonlar', {
      params: { urunId: 1, durum: 'TASLAK', q: 'REV', sayfa: 0, boyut: 20 }
    })

    await plmAPI.revizyonOlustur({ urunId: 1, revizyonKodu: 'REV-A', ad: 'Rev', kalemler: [] })
    expect(apiClient.post).toHaveBeenCalledWith('/plm/revizyonlar', {
      urunId: 1,
      revizyonKodu: 'REV-A',
      ad: 'Rev',
      kalemler: []
    })

    await plmAPI.revizyon(2)
    expect(apiClient.get).toHaveBeenCalledWith('/plm/revizyonlar/2')

    await plmAPI.revizyonGuncelle(2, { ad: 'Rev 2' })
    expect(apiClient.put).toHaveBeenCalledWith('/plm/revizyonlar/2', { ad: 'Rev 2' })

    await plmAPI.revizyonDurumGuncelle(2, { durum: 'ONAYDA' })
    expect(apiClient.patch).toHaveBeenCalledWith('/plm/revizyonlar/2/durum', { durum: 'ONAYDA' })

    await plmAPI.talepler({ durum: 'ACIK', q: 'ECR', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/plm/talepler', {
      params: { durum: 'ACIK', q: 'ECR', sayfa: 0, boyut: 20 }
    })

    await plmAPI.talepOlustur({ baslik: 'Talep' })
    expect(apiClient.post).toHaveBeenCalledWith('/plm/talepler', { baslik: 'Talep' })

    await plmAPI.talep(3)
    expect(apiClient.get).toHaveBeenCalledWith('/plm/talepler/3')

    await plmAPI.talepGuncelle(3, { baslik: 'Talep 2' })
    expect(apiClient.put).toHaveBeenCalledWith('/plm/talepler/3', { baslik: 'Talep 2' })

    await plmAPI.talepDurumGuncelle(3, { durum: 'UYGULANDI' })
    expect(apiClient.patch).toHaveBeenCalledWith('/plm/talepler/3/durum', { durum: 'UYGULANDI' })

    await plmAPI.dokumanlar({ urunId: 1, tip: 'SEME', durum: 'TASLAK', q: 'DOK', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/plm/dokumanlar', {
      params: { urunId: 1, tip: 'SEME', durum: 'TASLAK', q: 'DOK', sayfa: 0, boyut: 20 }
    })

    await plmAPI.dokumanOlustur({ urunId: 1, kod: 'DOK-1', ad: 'Doküman' })
    expect(apiClient.post).toHaveBeenCalledWith('/plm/dokumanlar', { urunId: 1, kod: 'DOK-1', ad: 'Doküman' })

    await plmAPI.dokuman(4)
    expect(apiClient.get).toHaveBeenCalledWith('/plm/dokumanlar/4')

    await plmAPI.dokumanGuncelle(4, { ad: 'Doküman 2' })
    expect(apiClient.put).toHaveBeenCalledWith('/plm/dokumanlar/4', { ad: 'Doküman 2' })

    await plmAPI.dokumanDurumGuncelle(4, { durum: 'YAYINDA' })
    expect(apiClient.patch).toHaveBeenCalledWith('/plm/dokumanlar/4/durum', { durum: 'YAYINDA' })

    await plmAPI.dokumanYeniVersiyon(4, { ad: 'Doküman v2' })
    expect(apiClient.post).toHaveBeenCalledWith('/plm/dokumanlar/4/yeni-versiyon', { ad: 'Doküman v2' })

    await plmAPI.dokumanGecmis(4)
    expect(apiClient.get).toHaveBeenCalledWith('/plm/dokumanlar/4/gecmis')

    await plmAPI.dokumanSil(4)
    expect(apiClient.delete).toHaveBeenCalledWith('/plm/dokumanlar/4')

    await plmAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/plm/kullanicilar')
  })
})
