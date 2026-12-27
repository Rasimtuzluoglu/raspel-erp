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
import { ozelAlanlarAPI } from '../modules/ozelAlanlar.js'
import { otomasyonAPI } from '../modules/otomasyon.js'

describe('ozelAlanlarAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, varlik turleri, alan, deger ve form duzeni uclarini dogru yollara baglar', async () => {
    await ozelAlanlarAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/ozel-alanlar/ozet')

    await ozelAlanlarAPI.varlikTurleri()
    expect(apiClient.get).toHaveBeenCalledWith('/ozel-alanlar/varlik-turleri')

    await ozelAlanlarAPI.alanlar({ varlikTuru: 'CARI', q: 'vergi', aktif: 'true' })
    expect(apiClient.get).toHaveBeenCalledWith('/ozel-alanlar/alanlar', {
      params: { varlikTuru: 'CARI', q: 'vergi', aktif: 'true' }
    })

    await ozelAlanlarAPI.alanOlustur({ varlikTuru: 'CARI', alanKodu: 'vergi_no', etiket: 'Vergi No' })
    expect(apiClient.post).toHaveBeenCalledWith('/ozel-alanlar/alanlar', {
      varlikTuru: 'CARI',
      alanKodu: 'vergi_no',
      etiket: 'Vergi No'
    })

    await ozelAlanlarAPI.alanGuncelle(4, { etiket: 'Vergi Numarası' })
    expect(apiClient.put).toHaveBeenCalledWith('/ozel-alanlar/alanlar/4', { etiket: 'Vergi Numarası' })

    await ozelAlanlarAPI.alanSil(4)
    expect(apiClient.delete).toHaveBeenCalledWith('/ozel-alanlar/alanlar/4')

    await ozelAlanlarAPI.degerler({ varlikTuru: 'CARI', kayitId: '12' })
    expect(apiClient.get).toHaveBeenCalledWith('/ozel-alanlar/degerler', {
      params: { varlikTuru: 'CARI', kayitId: '12' }
    })

    await ozelAlanlarAPI.degerlerKaydet({ varlikTuru: 'CARI', kayitId: '12', degerler: { vergi_no: '123' } })
    expect(apiClient.put).toHaveBeenCalledWith('/ozel-alanlar/degerler', {
      varlikTuru: 'CARI',
      kayitId: '12',
      degerler: { vergi_no: '123' }
    })

    await ozelAlanlarAPI.formDuzeni({ varlikTuru: 'STOK' })
    expect(apiClient.get).toHaveBeenCalledWith('/ozel-alanlar/form-duzeni', {
      params: { varlikTuru: 'STOK' }
    })

    const bolumler = [{ baslik: 'Genel', alanKodlari: ['vergi_no'] }]
    await ozelAlanlarAPI.formDuzeniKaydet({ varlikTuru: 'STOK', bolumler })
    expect(apiClient.put).toHaveBeenCalledWith('/ozel-alanlar/form-duzeni', {
      varlikTuru: 'STOK',
      bolumler
    })

    await ozelAlanlarAPI.formDuzeniSifirla('STOK')
    expect(apiClient.delete).toHaveBeenCalledWith('/ozel-alanlar/form-duzeni', {
      params: { varlikTuru: 'STOK' }
    })
  })
})

describe('otomasyonAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, kural, dry-run, olay, calisma ve kullanici uclarini dogru yollara baglar', async () => {
    await otomasyonAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/otomasyon/ozet')

    await otomasyonAPI.kurallar({ durum: 'AKTIF', varlikTuru: 'FATURA', q: 'vade', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/otomasyon/kurallar', {
      params: { durum: 'AKTIF', varlikTuru: 'FATURA', q: 'vade', sayfa: 0, boyut: 20 }
    })

    await otomasyonAPI.kural(7)
    expect(apiClient.get).toHaveBeenCalledWith('/otomasyon/kurallar/7')

    const kural = { ad: 'Vadesi geçen', varlikTuru: 'FATURA', olay: 'GUNCELLENDI', aksiyonlar: [{ tip: 'BILDIRIM_OLUSTUR' }] }
    await otomasyonAPI.kuralOlustur(kural)
    expect(apiClient.post).toHaveBeenCalledWith('/otomasyon/kurallar', kural)

    await otomasyonAPI.kuralGuncelle(7, { ad: 'Yeni' })
    expect(apiClient.put).toHaveBeenCalledWith('/otomasyon/kurallar/7', { ad: 'Yeni' })

    await otomasyonAPI.kuralDurumGuncelle(7, { durum: 'PASIF' })
    expect(apiClient.patch).toHaveBeenCalledWith('/otomasyon/kurallar/7/durum', { durum: 'PASIF' })

    await otomasyonAPI.kuralSil(7)
    expect(apiClient.delete).toHaveBeenCalledWith('/otomasyon/kurallar/7')

    await otomasyonAPI.kuralDene(7, { kayitId: '5', veri: { tutar: 100 } })
    expect(apiClient.post).toHaveBeenCalledWith('/otomasyon/kurallar/7/dene', {
      kayitId: '5',
      veri: { tutar: 100 }
    })

    await otomasyonAPI.olaylar({ durum: 'HATA', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/otomasyon/olaylar', {
      params: { durum: 'HATA', sayfa: 0, boyut: 20 }
    })

    await otomasyonAPI.olay(9)
    expect(apiClient.get).toHaveBeenCalledWith('/otomasyon/olaylar/9')

    await otomasyonAPI.olayYayinla({ varlikTuru: 'FATURA', kayitId: '5', olay: 'GUNCELLENDI' })
    expect(apiClient.post).toHaveBeenCalledWith('/otomasyon/olaylar', {
      varlikTuru: 'FATURA',
      kayitId: '5',
      olay: 'GUNCELLENDI'
    })

    await otomasyonAPI.olaylariIsle({ limit: 10 })
    expect(apiClient.post).toHaveBeenCalledWith('/otomasyon/olaylar/isle', { limit: 10 })

    await otomasyonAPI.calismalar({ kuralId: 7, mod: 'DRY_RUN', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/otomasyon/calismalar', {
      params: { kuralId: 7, mod: 'DRY_RUN', sayfa: 0, boyut: 20 }
    })

    await otomasyonAPI.calisma(15)
    expect(apiClient.get).toHaveBeenCalledWith('/otomasyon/calismalar/15')

    await otomasyonAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/otomasyon/kullanicilar')
  })
})
