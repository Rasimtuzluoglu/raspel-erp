import { describe, it, expect, vi, beforeEach } from 'vitest'
import { gorunumKur, flushPromises } from './modulTestYardimci.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    ozelAlanlarAPI: {
      ozet: f(),
      varlikTurleri: f(),
      alanlar: f(),
      alanOlustur: f(),
      alanGuncelle: f(),
      alanSil: f(),
      degerler: f(),
      degerlerKaydet: f(),
      formDuzeni: f(),
      formDuzeniKaydet: f(),
      formDuzeniSifirla: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import OzelAlanlar from '../OzelAlanlar.vue'

const VARLIK_TURLERI = [
  { kod: 'CARI', ad: 'Cari Hesap' },
  { kod: 'STOK', ad: 'Stok' },
  { kod: 'FATURA', ad: 'Fatura' },
  { kod: 'PERSONEL', ad: 'Personel' },
  { kod: 'PROJE', ad: 'Proje' },
  { kod: 'SIPARIS', ad: 'Sipariş' },
  { kod: 'GOREV', ad: 'Görev' }
]
const OZET = {
  varlikTuruSayisi: 7,
  alanSayisi: 3,
  aktifAlan: 2,
  degerSayisi: 5,
  formDuzeniSayisi: 1
}
const ALAN_1 = {
  id: 1,
  varlikTuru: 'CARI',
  alanKodu: 'vergi_no',
  etiket: 'Vergi No',
  alanTipi: 'METIN',
  zorunlu: true,
  varsayilanDeger: null,
  secenekler: null,
  dogrulama: { min: 5 },
  sira: 1,
  aktif: true
}
const ALAN_2 = {
  id: 2,
  varlikTuru: 'CARI',
  alanKodu: 'etiketler',
  etiket: 'Etiketler',
  alanTipi: 'COKLU_SECIM',
  zorunlu: false,
  varsayilanDeger: null,
  secenekler: ['A', 'B'],
  dogrulama: null,
  sira: 2,
  aktif: true
}
const DEGER_YANIT = {
  varlikTuru: 'CARI',
  kayitId: 42,
  alanlar: [
    {
      alanId: 1,
      alanKodu: 'vergi_no',
      etiket: 'Vergi No',
      alanTipi: 'METIN',
      zorunlu: true,
      secenekler: null,
      dogrulama: { min: 5 },
      deger: '12345'
    },
    {
      alanId: 2,
      alanKodu: 'etiketler',
      etiket: 'Etiketler',
      alanTipi: 'COKLU_SECIM',
      zorunlu: false,
      secenekler: ['A', 'B'],
      dogrulama: null,
      deger: '["A"]'
    },
    {
      alanId: 3,
      alanKodu: 'aktif',
      etiket: 'Aktif',
      alanTipi: 'BOOLEAN',
      zorunlu: false,
      secenekler: null,
      dogrulama: null,
      deger: true
    }
  ]
}

const kurulum = () => {
  api.ozelAlanlarAPI.ozet.mockResolvedValue({ data: OZET })
  api.ozelAlanlarAPI.varlikTurleri.mockResolvedValue({ data: VARLIK_TURLERI })
  api.ozelAlanlarAPI.alanlar.mockResolvedValue({ data: [ALAN_1, ALAN_2] })
  api.ozelAlanlarAPI.alanOlustur.mockResolvedValue({ data: { ...ALAN_1, id: 9 } })
  api.ozelAlanlarAPI.alanGuncelle.mockResolvedValue({ data: { ...ALAN_1, etiket: 'Vergi No Güncel' } })
  api.ozelAlanlarAPI.alanSil.mockResolvedValue({ data: { durum: 'SILINDI' } })
  api.ozelAlanlarAPI.degerler.mockResolvedValue({ data: DEGER_YANIT })
  api.ozelAlanlarAPI.degerlerKaydet.mockResolvedValue({ data: DEGER_YANIT })
  api.ozelAlanlarAPI.formDuzeni.mockResolvedValue({
    data: { varlikTuru: 'CARI', bolumler: [], varsayilan: true }
  })
  api.ozelAlanlarAPI.formDuzeniKaydet.mockResolvedValue({
    data: {
      varlikTuru: 'CARI',
      bolumler: [{ baslik: 'Vergi', alanKodlari: ['vergi_no'] }],
      varsayilan: false
    }
  })
  api.ozelAlanlarAPI.formDuzeniSifirla.mockResolvedValue({
    data: { varlikTuru: 'CARI', bolumler: [], varsayilan: true }
  })
}

describe('OzelAlanlar gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurulum()
  })

  it('KPI ve alan listesini gosterir; varlik turu degisince alanlari yeniden yukler', async () => {
    const w = await gorunumKur(OzelAlanlar)
    expect(api.ozelAlanlarAPI.ozet).toHaveBeenCalled()
    expect(api.ozelAlanlarAPI.varlikTurleri).toHaveBeenCalled()
    expect(api.ozelAlanlarAPI.alanlar).toHaveBeenCalledWith({ varlikTuru: 'CARI' })

    const kpi = w.get('[data-test="ozel-alan-kpi"]')
    expect(kpi.text()).toContain('Alan Sayısı')
    expect(kpi.text()).toContain('Aktif Alan')

    const satir = w.get('[data-test="ozel-alan-satir-1"]')
    expect(satir.text()).toContain('Vergi No')
    expect(satir.text()).toContain('vergi_no')
    expect(satir.text()).toContain('Zorunlu')

    await w.get('[data-test="ozel-alan-varlik-turu"]').setValue('STOK')
    await flushPromises()
    expect(api.ozelAlanlarAPI.alanlar).toHaveBeenLastCalledWith({ varlikTuru: 'STOK' })
    w.unmount()
  })

  it('etiketten otomatik alan kodu turetir ve yeni alan olusturur', async () => {
    const w = await gorunumKur(OzelAlanlar)
    await w.get('[data-test="ozel-alan-yeni"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="alan-etiket"]').setValue('Vergi Numarası')
    await flushPromises()
    expect(w.get('[data-test="alan-kodu"]').element.value).toBe('vergi_numarasi')
    await w.get('[data-test="alan-tipi"]').setValue('SECIM')
    await flushPromises()
    await w.get('[data-test="alan-secenek-0"]').setValue('A')
    await w.get('[data-test="alan-zorunlu"]').setValue(true)
    await w.get('[data-test="ozel-alan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.ozelAlanlarAPI.alanOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        varlikTuru: 'CARI',
        alanKodu: 'vergi_numarasi',
        etiket: 'Vergi Numarası',
        alanTipi: 'SECIM',
        zorunlu: true,
        secenekler: ['A']
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Alan oluşturuldu.')
    w.unmount()
  })

  it('alani duzenler; alan kodu kilitli kalir ve PUT gonderilir', async () => {
    const w = await gorunumKur(OzelAlanlar)
    await w.get('[data-test="ozel-alan-duzenle-1"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="alan-etiket"]').element.value).toBe('Vergi No')
    expect(w.get('[data-test="alan-kodu"]').attributes('disabled')).toBeDefined()
    await w.get('[data-test="alan-etiket"]').setValue('Vergi No Güncel')
    await w.get('[data-test="ozel-alan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.ozelAlanlarAPI.alanGuncelle).toHaveBeenCalledWith(
      1,
      expect.objectContaining({ alanKodu: 'vergi_no', etiket: 'Vergi No Güncel' })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Alan güncellendi.')
    w.unmount()
  })

  it('alan silme onayinda backend 400 mesajini toast ile gosterir', async () => {
    api.ozelAlanlarAPI.alanSil.mockRejectedValueOnce({
      response: { data: { message: 'Bu alana ait degerler bulundugu icin silinemez.' } }
    })
    const w = await gorunumKur(OzelAlanlar)
    await w.get('[data-test="ozel-alan-sil-1"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.ozelAlanlarAPI.alanSil).toHaveBeenCalledWith(1)
    expect(toast.hata).toHaveBeenCalledWith('Bu alana ait degerler bulundugu icin silinemez.')
    w.unmount()
  })

  it('form duzeni bolum ekler, kaydeder ve varsayilana dondurur', async () => {
    const w = await gorunumKur(OzelAlanlar)
    await w.get('[data-test="ozel-alan-tab-formDuzeni"]').trigger('click')
    await flushPromises()
    expect(api.ozelAlanlarAPI.formDuzeni).toHaveBeenCalledWith({ varlikTuru: 'CARI' })
    expect(w.find('[data-test="form-duzeni-varsayilan-not"]').exists()).toBe(true)

    await w.get('[data-test="form-bolum-ekle"]').trigger('click')
    await w.get('[data-test="form-bolum-baslik-0"]').setValue('Vergi')
    await w.get('[data-test="form-bolum-secim-0"]').setValue('vergi_no')
    await flushPromises()
    await w.get('[data-test="form-bolum-alan-ekle-0"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="form-bolum-alan-0-vergi_no"]').exists()).toBe(true)

    await w.get('[data-test="form-duzeni-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.ozelAlanlarAPI.formDuzeniKaydet).toHaveBeenCalledWith({
      varlikTuru: 'CARI',
      bolumler: [{ baslik: 'Vergi', alanKodlari: ['vergi_no'] }]
    })
    expect(toast.basarili).toHaveBeenCalledWith('Form düzeni kaydedildi.')
    expect(w.find('[data-test="form-duzeni-varsayilan-not"]').exists()).toBe(false)

    await w.get('[data-test="form-duzeni-sifirla"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.ozelAlanlarAPI.formDuzeniSifirla).toHaveBeenCalledWith('CARI')
    expect(toast.basarili).toHaveBeenCalledWith('Varsayılan düzene dönüldü.')
    w.unmount()
  })

  it('degerleri getirir, formu doldurur ve kaydeder; 400 hatasini toast ile gosterir', async () => {
    const w = await gorunumKur(OzelAlanlar)
    await w.get('[data-test="ozel-alan-tab-degerler"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="deger-getir"]').attributes('disabled')).toBeDefined()

    await w.get('[data-test="deger-kayit-id"]').setValue('42')
    await flushPromises()
    await w.get('[data-test="deger-getir"]').trigger('click')
    await flushPromises()
    expect(api.ozelAlanlarAPI.degerler).toHaveBeenCalledWith({ varlikTuru: 'CARI', kayitId: '42' })
    expect(w.get('[data-test="deger-vergi_no"]').element.value).toBe('12345')
    expect(w.get('[data-test="deger-etiketler-A"]').element.checked).toBe(true)

    await w.get('[data-test="deger-vergi_no"]').setValue('99999')
    await w.get('[data-test="deger-etiketler-B"]').setValue(true)
    await w.get('[data-test="deger-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.ozelAlanlarAPI.degerlerKaydet).toHaveBeenCalledWith({
      varlikTuru: 'CARI',
      kayitId: '42',
      degerler: { vergi_no: '99999', etiketler: ['A', 'B'], aktif: true }
    })
    expect(toast.basarili).toHaveBeenCalledWith('Değerler kaydedildi.')

    api.ozelAlanlarAPI.degerlerKaydet.mockRejectedValueOnce({
      response: { data: { message: 'Zorunlu alan eksik.' } }
    })
    await w.get('[data-test="deger-kaydet"]').trigger('click')
    await flushPromises()
    expect(toast.hata).toHaveBeenCalledWith('Zorunlu alan eksik.')
    w.unmount()
  })

  it('deger getirme hatasinda toast ve satir ici hata gosterir', async () => {
    api.ozelAlanlarAPI.degerler.mockRejectedValueOnce({
      response: { data: { message: 'Kayit bulunamadi.' } }
    })
    const w = await gorunumKur(OzelAlanlar)
    await w.get('[data-test="ozel-alan-tab-degerler"]').trigger('click')
    await w.get('[data-test="deger-kayit-id"]').setValue('99')
    await flushPromises()
    await w.get('[data-test="deger-getir"]').trigger('click')
    await flushPromises()
    expect(toast.hata).toHaveBeenCalledWith('Kayit bulunamadi.')
    expect(w.get('[data-test="deger-hata"]').text()).toContain('Kayit bulunamadi.')
    w.unmount()
  })
})
