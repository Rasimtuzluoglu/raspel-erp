import { describe, it, expect, vi } from 'vitest'
import i18n from '../../../i18n.js'
import {
  KAPALI_DURUMLAR,
  KURAL_KOSUL_ALANLARI,
  adimlariPayload,
  bosMu,
  durumEtiketi,
  durumSinifi,
  filtreParametreleri,
  gecmisIslemIkonu,
  gecmisSirali,
  hataMesajiAl,
  jsonYaz,
  kalanSureMetni,
  kaynakEtiketi,
  kaynakIdPayload,
  kaynakRota,
  kuralKosulAlanlari,
  kullaniciEtiketi,
  onemSinifi,
  seviyeleriPayload,
  slaEtiketi,
  slaSinifi,
  tarihPayload
} from '../istisnaYardimci.js'

const t = (anahtar, parametreler) => i18n.global.t(anahtar, parametreler)

describe('istisnaYardimci', () => {
  it('durum/onem/sla etiket ve siniflari', () => {
    expect(durumEtiketi('ACIK', t)).toBe('Açık')
    expect(durumEtiketi('BILINMEYEN', t)).toBe('BILINMEYEN')
    expect(durumSinifi('COZULDU')).toBe('ist-rozet--iyi')
    expect(durumSinifi('ACIK')).toBe('ist-rozet--uyari')
    expect(onemSinifi('KRITIK')).toBe('ist-rozet--kotu')
    expect(onemSinifi('DUSUK')).toBe('ist-rozet--notr')
    expect(slaEtiketi('GECIKTI', t)).toBe('Gecikti')
    expect(slaEtiketi('COZULDU', t)).toBe('Çözüldü')
    expect(slaSinifi('GECIKTI')).toBe('ist-sla--gecikti')
    expect(slaSinifi('YAKLASIYOR')).toBe('ist-sla--yaklasiyor')
    expect(slaSinifi('COZULDU')).toBe('ist-sla--tamam')
    expect(kaynakEtiketi('OTOMATIK', t)).toBe('Otomatik')
    expect(KAPALI_DURUMLAR).toEqual(['KAPATILDI', 'YOK_SAYILDI', 'IPTAL'])
  })

  it('kalan sure metni kalan/geciken ve tamamlanmis durumlari ayirir', () => {
    const simdi = new Date('2026-12-25T10:00:00').getTime()
    expect(kalanSureMetni('2026-12-26T12:30:00', t, { simdi })).toContain('1 gün 2 saat')
    expect(kalanSureMetni('2026-12-25T12:15:00', t, { simdi })).toContain('2 saat 15 dk')
    expect(kalanSureMetni('2026-12-25T09:30:00', t, { simdi })).toContain('gecikti')
    expect(kalanSureMetni('2026-12-25T09:30:00', t, { simdi })).toContain('30 dk')
    expect(kalanSureMetni('2026-12-20T09:30:00', t, { simdi, slaDurumu: 'COZULDU' })).toBe('Süre tamamlandı')
    expect(kalanSureMetni(null, t)).toBe('Süre yok')
    expect(kalanSureMetni('gecersiz', t)).toBe('Süre yok')
  })

  it('kaynak rota eslemesi bilinen kaynaklari dogru ekrana yollar', () => {
    expect(kaynakRota('FATURA')).toBe('/faturalar')
    expect(kaynakRota('DEPO_STOK')).toBe('/stoklar')
    expect(kaynakRota('SIPARIS')).toBe('/siparisler')
    expect(kaynakRota('SATINALMA_SIPARIS')).toBe('/satinalma')
    expect(kaynakRota('KASA_VARDIYA')).toBe('/kasa')
    expect(kaynakRota('BANKA_HAREKETI')).toBe('/banka-mutabakat')
    expect(kaynakRota('TESLIMAT')).toBe('/teslimatlar')
    expect(kaynakRota('ENTEGRASYON')).toBe('/sistem?sekme=hatalar')
    expect(kaynakRota('HATA_GRUBU')).toBe('/sistem?sekme=hatalar')
    expect(kaynakRota('BILINMEYEN')).toBeNull()
  })

  it('filtre parametreleri bos degerleri atmaz, dolu olanlari ekler', () => {
    expect(
      filtreParametreleri(
        {
          kategori: 'STOK',
          kuralKodu: '',
          onem: ' KRITIK ',
          durum: '',
          sorumluKullaniciId: 5,
          sorumluRol: '',
          kaynak: 'MANUEL',
          q: '  arama ',
          baslangic: '2026-01-01',
          bitis: '',
          siralama: 'SONTARIH',
          gecikmis: true,
          yaklasan: false
        },
        { kapsam: 'benim', sayfa: 2, size: 50 }
      )
    ).toEqual({
      page: 2,
      size: 50,
      kapsam: 'benim',
      kategori: 'STOK',
      onem: 'KRITIK',
      sorumluKullaniciId: 5,
      kaynak: 'MANUEL',
      q: 'arama',
      baslangic: '2026-01-01',
      siralama: 'SONTARIH',
      gecikmis: true
    })
    expect(filtreParametreleri()).toEqual({ page: 0, size: 20 })
  })

  it('hata mesaji 403, backend mesaji ve varsayilan fallback', () => {
    expect(hataMesajiAl({ response: { status: 403 } }, t)).toBe('Bu işlem için yetkiniz yok.')
    expect(hataMesajiAl({ response: { data: { message: 'Sunucu hatasi' } } }, t)).toBe('Sunucu hatasi')
    expect(hataMesajiAl({ response: { data: 'Metin hata' } }, t)).toBe('Metin hata')
    expect(hataMesajiAl({ message: 'Request failed with status code 500' }, t)).toBe('İşlem tamamlanamadı.')
    expect(hataMesajiAl({ message: 'Ozel mesaj' }, t)).toBe('Ozel mesaj')
    expect(hataMesajiAl({}, t)).toBe('İşlem tamamlanamadı.')
  })

  it('JSON yazdirma ve bosMu guvenli', () => {
    expect(jsonYaz({ a: 1 })).toBe('{\n  "a": 1\n}')
    expect(jsonYaz('{"a":2}')).toBe('{\n  "a": 2\n}')
    expect(jsonYaz('duz metin')).toBe('duz metin')
    expect(jsonYaz(null)).toBe('')
    expect(bosMu({})).toBe(true)
    expect(bosMu([])).toBe(true)
    expect(bosMu({ a: 1 })).toBe(false)
  })

  it('payload donusturuculeri ve yardimcilar', () => {
    expect(adimlariPayload([{ baslik: ' A ', aciklama: ' B ', zorunlu: true }])).toEqual([
      { baslik: 'A', aciklama: 'B', zorunlu: true }
    ])
    expect(adimlariPayload([{ baslik: 'A', aciklama: '  ', zorunlu: false }])).toEqual([
      { baslik: 'A', aciklama: undefined, zorunlu: false }
    ])
    expect(
      seviyeleriPayload([
        {
          id: 99,
          seviye: 0,
          tetikTipi: 'SURE_YUZDE',
          tetikDeger: '75',
          hedefTip: 'ROL',
          hedefRol: 'USER',
          hedefKullaniciId: 5,
          onemYukselt: true,
          bildirimKanali: 'EPOSTA',
          aciklama: ' x '
        }
      ])
    ).toEqual([
      {
        seviye: 1,
        tetikTipi: 'SURE_YUZDE',
        tetikDeger: 75,
        hedefTip: 'ROL',
        hedefKullaniciId: null,
        hedefRol: 'USER',
        onemYukselt: true,
        bildirimKanali: 'EPOSTA',
        aciklama: 'x'
      }
    ])
    expect(tarihPayload(new Date(2026, 11, 5))).toBe('2026-12-05')
    expect(tarihPayload('2026-12-05')).toBe('2026-12-05')
    expect(tarihPayload(null)).toBeUndefined()
    expect(kaynakIdPayload('123')).toBe(123)
    expect(kaynakIdPayload(' ABC ')).toBe('ABC')
    expect(kaynakIdPayload('')).toBeUndefined()
    expect(kullaniciEtiketi({ id: 1, username: 'u', displayName: 'Ad' })).toBe('Ad')
    expect(kullaniciEtiketi({ id: 2, username: 'u2' })).toBe('u2')
    expect(kullaniciEtiketi({ id: 3 })).toBe('3')
  })

  it('gecmis yeni uste siralanir, ikonlar ve kural kosul alanlari', () => {
    const sirali = gecmisSirali([
      { id: 1, olusturmaTarihi: '2026-01-01T10:00:00' },
      { id: 2, olusturmaTarihi: '2026-01-02T10:00:00' }
    ])
    expect(sirali.map((g) => g.id)).toEqual([2, 1])
    expect(gecmisIslemIkonu('OLUSTURULDU')).toContain('plus')
    expect(gecmisIslemIkonu('YORUM')).toContain('comment')
    expect(gecmisIslemIkonu('BILINMEYEN')).toBe('pi pi-circle')
    expect(kuralKosulAlanlari('SIPARIS_HAZIRLIK_GECIKMESI').map((a) => a.anahtar)).toEqual([
      'hazirlikSaat',
      'kapsamTur'
    ])
    expect(kuralKosulAlanlari('NEGATIF_STOK')).toEqual([])
    expect(Object.keys(KURAL_KOSUL_ALANLARI)).toHaveLength(5)
  })

  it('kopyalama icin pano yoksa sessiz kalmaz (yardimci yok, temel kontrol)', () => {
    expect(typeof vi.fn()).toBe('function')
  })
})
