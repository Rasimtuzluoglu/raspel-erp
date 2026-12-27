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
import { iseAlimAPI } from '../modules/iseAlim.js'
import { performansAPI } from '../modules/performans.js'
import { ozlukAPI } from '../modules/ozluk.js'
import { filoAPI } from '../modules/filo.js'

describe('iseAlimAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, ilan, basvuru, mulakat, teklif ve ise alma uclarini dogru yollara baglar', async () => {
    await iseAlimAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/ise-alim/ozet')

    await iseAlimAPI.ilanlar({ durum: 'YAYINDA', q: 'dev', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/ise-alim/ilanlar', {
      params: { durum: 'YAYINDA', q: 'dev', sayfa: 0, boyut: 20 }
    })

    await iseAlimAPI.ilan(3)
    expect(apiClient.get).toHaveBeenCalledWith('/ise-alim/ilanlar/3')

    await iseAlimAPI.ilanOlustur({ baslik: 'Satış Temsilcisi' })
    expect(apiClient.post).toHaveBeenCalledWith('/ise-alim/ilanlar', { baslik: 'Satış Temsilcisi' })

    await iseAlimAPI.ilanGuncelle(3, { baslik: 'Satış Uzmanı' })
    expect(apiClient.put).toHaveBeenCalledWith('/ise-alim/ilanlar/3', { baslik: 'Satış Uzmanı' })

    await iseAlimAPI.ilanDurumGuncelle(3, { durum: 'YAYINDA' })
    expect(apiClient.patch).toHaveBeenCalledWith('/ise-alim/ilanlar/3/durum', { durum: 'YAYINDA' })

    await iseAlimAPI.ilanSil(3)
    expect(apiClient.delete).toHaveBeenCalledWith('/ise-alim/ilanlar/3')

    await iseAlimAPI.basvurular({ ilanId: 3, durum: 'YENI', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/ise-alim/basvurular', {
      params: { ilanId: 3, durum: 'YENI', sayfa: 0, boyut: 20 }
    })

    await iseAlimAPI.basvuru(11)
    expect(apiClient.get).toHaveBeenCalledWith('/ise-alim/basvurular/11')

    await iseAlimAPI.basvuruOlustur({ ilanId: 3, adayAd: 'Ali', adaySoyad: 'Veli', email: 'ali@ornek.com' })
    expect(apiClient.post).toHaveBeenCalledWith('/ise-alim/basvurular', {
      ilanId: 3,
      adayAd: 'Ali',
      adaySoyad: 'Veli',
      email: 'ali@ornek.com'
    })

    await iseAlimAPI.basvuruGuncelle(11, { adayAd: 'Ali' })
    expect(apiClient.put).toHaveBeenCalledWith('/ise-alim/basvurular/11', { adayAd: 'Ali' })

    await iseAlimAPI.basvuruDurumGuncelle(11, { durum: 'MULAKAT' })
    expect(apiClient.patch).toHaveBeenCalledWith('/ise-alim/basvurular/11/durum', { durum: 'MULAKAT' })

    await iseAlimAPI.mulakatOlustur(11, { tur: 'YUZYUZE', planlananTarih: '2027-01-10T10:00:00' })
    expect(apiClient.post).toHaveBeenCalledWith('/ise-alim/basvurular/11/mulakatlar', {
      tur: 'YUZYUZE',
      planlananTarih: '2027-01-10T10:00:00'
    })

    await iseAlimAPI.mulakatGuncelle(5, { durum: 'TAMAMLANDI' })
    expect(apiClient.patch).toHaveBeenCalledWith('/ise-alim/mulakatlar/5', { durum: 'TAMAMLANDI' })

    await iseAlimAPI.mulakatSil(5)
    expect(apiClient.delete).toHaveBeenCalledWith('/ise-alim/mulakatlar/5')

    await iseAlimAPI.teklifOlustur(11, { maas: 50000 })
    expect(apiClient.post).toHaveBeenCalledWith('/ise-alim/basvurular/11/teklif', { maas: 50000 })

    await iseAlimAPI.teklifGuncelle(7, { maas: 55000 })
    expect(apiClient.put).toHaveBeenCalledWith('/ise-alim/teklifler/7', { maas: 55000 })

    await iseAlimAPI.teklifDurumGuncelle(7, { durum: 'GONDERILDI' })
    expect(apiClient.patch).toHaveBeenCalledWith('/ise-alim/teklifler/7/durum', { durum: 'GONDERILDI' })

    await iseAlimAPI.iseAl(11, { rol: 'USER' })
    expect(apiClient.post).toHaveBeenCalledWith('/ise-alim/basvurular/11/ise-al', { rol: 'USER' })

    await iseAlimAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/ise-alim/kullanicilar')
  })
})

describe('performansAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, sablon, donem, degerlendirme, hedef ve secim uclarini dogru yollara baglar', async () => {
    await performansAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/performans/ozet')

    await performansAPI.sablonlar({ durum: 'AKTIF', q: 'yil', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/performans/sablonlar', {
      params: { durum: 'AKTIF', q: 'yil', sayfa: 0, boyut: 20 }
    })
    await performansAPI.sablon(2)
    expect(apiClient.get).toHaveBeenCalledWith('/performans/sablonlar/2')
    await performansAPI.sablonOlustur({ ad: 'Şablon' })
    expect(apiClient.post).toHaveBeenCalledWith('/performans/sablonlar', { ad: 'Şablon' })
    await performansAPI.sablonGuncelle(2, { ad: 'Şablon 2' })
    expect(apiClient.put).toHaveBeenCalledWith('/performans/sablonlar/2', { ad: 'Şablon 2' })
    await performansAPI.sablonSil(2)
    expect(apiClient.delete).toHaveBeenCalledWith('/performans/sablonlar/2')

    await performansAPI.donemler({ durum: 'ACIK', q: '2026', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/performans/donemler', {
      params: { durum: 'ACIK', q: '2026', sayfa: 0, boyut: 20 }
    })
    await performansAPI.donem(4)
    expect(apiClient.get).toHaveBeenCalledWith('/performans/donemler/4')
    await performansAPI.donemOlustur({ ad: '2026 Q1' })
    expect(apiClient.post).toHaveBeenCalledWith('/performans/donemler', { ad: '2026 Q1' })
    await performansAPI.donemGuncelle(4, { ad: '2026 Q2' })
    expect(apiClient.put).toHaveBeenCalledWith('/performans/donemler/4', { ad: '2026 Q2' })
    await performansAPI.donemDurumGuncelle(4, { durum: 'ACIK' })
    expect(apiClient.patch).toHaveBeenCalledWith('/performans/donemler/4/durum', { durum: 'ACIK' })
    await performansAPI.donemSil(4)
    expect(apiClient.delete).toHaveBeenCalledWith('/performans/donemler/4')

    await performansAPI.degerlendirmeOlustur(4, { personelId: 8 })
    expect(apiClient.post).toHaveBeenCalledWith('/performans/donemler/4/degerlendirmeler', { personelId: 8 })
    await performansAPI.degerlendirme(9)
    expect(apiClient.get).toHaveBeenCalledWith('/performans/degerlendirmeler/9')
    await performansAPI.degerlendirmeGuncelle(9, { genelYorum: 'İyi' })
    expect(apiClient.put).toHaveBeenCalledWith('/performans/degerlendirmeler/9', { genelYorum: 'İyi' })
    await performansAPI.degerlendirmeDurumGuncelle(9, { durum: 'TAMAMLANDI' })
    expect(apiClient.patch).toHaveBeenCalledWith('/performans/degerlendirmeler/9/durum', { durum: 'TAMAMLANDI' })
    await performansAPI.degerlendirmeSil(9)
    expect(apiClient.delete).toHaveBeenCalledWith('/performans/degerlendirmeler/9')

    await performansAPI.hedefler({ personelId: 8, donemId: 4, durum: 'ACIK', q: 'satis', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/performans/hedefler', {
      params: { personelId: 8, donemId: 4, durum: 'ACIK', q: 'satis', sayfa: 0, boyut: 20 }
    })
    await performansAPI.hedef(12)
    expect(apiClient.get).toHaveBeenCalledWith('/performans/hedefler/12')
    await performansAPI.hedefOlustur({ baslik: 'Satış hedefi' })
    expect(apiClient.post).toHaveBeenCalledWith('/performans/hedefler', { baslik: 'Satış hedefi' })
    await performansAPI.hedefGuncelle(12, { hedefDeger: 100 })
    expect(apiClient.put).toHaveBeenCalledWith('/performans/hedefler/12', { hedefDeger: 100 })
    await performansAPI.hedefDurumGuncelle(12, { durum: 'TAMAMLANDI' })
    expect(apiClient.patch).toHaveBeenCalledWith('/performans/hedefler/12/durum', { durum: 'TAMAMLANDI' })
    await performansAPI.hedefSil(12)
    expect(apiClient.delete).toHaveBeenCalledWith('/performans/hedefler/12')

    await performansAPI.personeller({ q: 'Ali' })
    expect(apiClient.get).toHaveBeenCalledWith('/performans/personeller', { params: { q: 'Ali' } })
    await performansAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/performans/kullanicilar')
  })
})

describe('ozlukAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, dosya, belge, gorev, ayrilik, hatirlatma ve secim uclarini dogru yollara baglar', async () => {
    await ozlukAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/ozluk/ozet')

    await ozlukAPI.dosyalar({ durum: 'AKTIF', q: 'Ali', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/ozluk/dosyalar', {
      params: { durum: 'AKTIF', q: 'Ali', sayfa: 0, boyut: 20 }
    })
    await ozlukAPI.dosya(5)
    expect(apiClient.get).toHaveBeenCalledWith('/ozluk/dosyalar/5')
    await ozlukAPI.dosyaOlustur({ personelId: 8 })
    expect(apiClient.post).toHaveBeenCalledWith('/ozluk/dosyalar', { personelId: 8 })
    await ozlukAPI.dosyaGuncelle(5, { notlar: 'Not' })
    expect(apiClient.put).toHaveBeenCalledWith('/ozluk/dosyalar/5', { notlar: 'Not' })

    await ozlukAPI.belgeEkle(5, { tur: 'KIMLIK', ad: 'Kimlik' })
    expect(apiClient.post).toHaveBeenCalledWith('/ozluk/dosyalar/5/belgeler', { tur: 'KIMLIK', ad: 'Kimlik' })
    await ozlukAPI.belgeGuncelle(7, { ad: 'Kimlik 2' })
    expect(apiClient.put).toHaveBeenCalledWith('/ozluk/belgeler/7', { ad: 'Kimlik 2' })
    await ozlukAPI.belgeSil(7)
    expect(apiClient.delete).toHaveBeenCalledWith('/ozluk/belgeler/7')

    await ozlukAPI.gorevEkle(5, { baslik: 'Oryantasyon' })
    expect(apiClient.post).toHaveBeenCalledWith('/ozluk/dosyalar/5/gorevler', { baslik: 'Oryantasyon' })
    await ozlukAPI.gorevDurumGuncelle(9, { durum: 'TAMAMLANDI' })
    expect(apiClient.patch).toHaveBeenCalledWith('/ozluk/gorevler/9/durum', { durum: 'TAMAMLANDI' })
    await ozlukAPI.gorevSil(9)
    expect(apiClient.delete).toHaveBeenCalledWith('/ozluk/gorevler/9')

    await ozlukAPI.ayrilik(5, { cikisTarihi: '2027-01-01' })
    expect(apiClient.post).toHaveBeenCalledWith('/ozluk/dosyalar/5/ayrilik', { cikisTarihi: '2027-01-01' })

    await ozlukAPI.hatirlatmalar()
    expect(apiClient.get).toHaveBeenCalledWith('/ozluk/hatirlatmalar')
    await ozlukAPI.personeller({ q: 'Ali' })
    expect(apiClient.get).toHaveBeenCalledWith('/ozluk/personeller', { params: { q: 'Ali' } })
    await ozlukAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/ozluk/kullanicilar')
  })
})

describe('filoAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, arac, surucu, bakim, yakit, masraf, sigorta, rapor ve personel uclarini dogru yollara baglar', async () => {
    await filoAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/filo/ozet')

    await filoAPI.araclar({ durum: 'AKTIF', tur: 'OTOMOBIL', q: '34', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/filo/araclar', {
      params: { durum: 'AKTIF', tur: 'OTOMOBIL', q: '34', sayfa: 0, boyut: 20 }
    })
    await filoAPI.arac(3)
    expect(apiClient.get).toHaveBeenCalledWith('/filo/araclar/3')
    await filoAPI.aracOlustur({ plaka: '34 ABC 123' })
    expect(apiClient.post).toHaveBeenCalledWith('/filo/araclar', { plaka: '34 ABC 123' })
    await filoAPI.aracGuncelle(3, { marka: 'Ford' })
    expect(apiClient.put).toHaveBeenCalledWith('/filo/araclar/3', { marka: 'Ford' })
    await filoAPI.aracDurumGuncelle(3, { durum: 'BAKIMDA' })
    expect(apiClient.patch).toHaveBeenCalledWith('/filo/araclar/3/durum', { durum: 'BAKIMDA' })
    await filoAPI.aracSil(3)
    expect(apiClient.delete).toHaveBeenCalledWith('/filo/araclar/3')

    await filoAPI.suruculer({ q: 'Ali', aktif: true })
    expect(apiClient.get).toHaveBeenCalledWith('/filo/suruculer', { params: { q: 'Ali', aktif: true } })
    await filoAPI.surucuOlustur({ ad: 'Ali' })
    expect(apiClient.post).toHaveBeenCalledWith('/filo/suruculer', { ad: 'Ali' })
    await filoAPI.surucuGuncelle(4, { ad: 'Veli' })
    expect(apiClient.put).toHaveBeenCalledWith('/filo/suruculer/4', { ad: 'Veli' })
    await filoAPI.surucuSil(4)
    expect(apiClient.delete).toHaveBeenCalledWith('/filo/suruculer/4')

    await filoAPI.bakimlar({ aracId: 3, sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/filo/bakimlar', {
      params: { aracId: 3, sayfa: 0, boyut: 20 }
    })
    await filoAPI.bakimOlustur({ aracId: 3, tur: 'PERIYODIK' })
    expect(apiClient.post).toHaveBeenCalledWith('/filo/bakimlar', { aracId: 3, tur: 'PERIYODIK' })
    await filoAPI.bakimGuncelle(5, { tutar: 1000 })
    expect(apiClient.put).toHaveBeenCalledWith('/filo/bakimlar/5', { tutar: 1000 })
    await filoAPI.bakimSil(5)
    expect(apiClient.delete).toHaveBeenCalledWith('/filo/bakimlar/5')

    await filoAPI.yakitlar({ aracId: 3, sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/filo/yakitlar', {
      params: { aracId: 3, sayfa: 0, boyut: 20 }
    })
    await filoAPI.yakitOlustur({ aracId: 3, km: 1000, litre: 40 })
    expect(apiClient.post).toHaveBeenCalledWith('/filo/yakitlar', { aracId: 3, km: 1000, litre: 40 })
    await filoAPI.yakitGuncelle(6, { tutar: 1500 })
    expect(apiClient.put).toHaveBeenCalledWith('/filo/yakitlar/6', { tutar: 1500 })
    await filoAPI.yakitSil(6)
    expect(apiClient.delete).toHaveBeenCalledWith('/filo/yakitlar/6')

    await filoAPI.masraflar({ aracId: 3, tur: 'CEZA', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/filo/masraflar', {
      params: { aracId: 3, tur: 'CEZA', sayfa: 0, boyut: 20 }
    })
    await filoAPI.masrafOlustur({ aracId: 3, tutar: 250 })
    expect(apiClient.post).toHaveBeenCalledWith('/filo/masraflar', { aracId: 3, tutar: 250 })
    await filoAPI.masrafGuncelle(7, { tutar: 300 })
    expect(apiClient.put).toHaveBeenCalledWith('/filo/masraflar/7', { tutar: 300 })
    await filoAPI.masrafSil(7)
    expect(apiClient.delete).toHaveBeenCalledWith('/filo/masraflar/7')

    await filoAPI.sigortalar({ aracId: 3, sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/filo/sigortalar', {
      params: { aracId: 3, sayfa: 0, boyut: 20 }
    })
    await filoAPI.sigortaOlustur({ aracId: 3, tur: 'KASKO' })
    expect(apiClient.post).toHaveBeenCalledWith('/filo/sigortalar', { aracId: 3, tur: 'KASKO' })
    await filoAPI.sigortaGuncelle(8, { tutar: 5000 })
    expect(apiClient.put).toHaveBeenCalledWith('/filo/sigortalar/8', { tutar: 5000 })
    await filoAPI.sigortaSil(8)
    expect(apiClient.delete).toHaveBeenCalledWith('/filo/sigortalar/8')

    await filoAPI.raporlar({ baslangic: '2026-01-01', bitis: '2026-12-31' })
    expect(apiClient.get).toHaveBeenCalledWith('/filo/raporlar', {
      params: { baslangic: '2026-01-01', bitis: '2026-12-31' }
    })
    await filoAPI.personeller({ q: 'Ali' })
    expect(apiClient.get).toHaveBeenCalledWith('/filo/personeller', { params: { q: 'Ali' } })
  })
})
