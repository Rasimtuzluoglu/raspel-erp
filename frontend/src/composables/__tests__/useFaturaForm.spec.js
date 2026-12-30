import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { defineComponent, nextTick } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import { useRoute, useRouter } from 'vue-router'
import { useFaturaForm } from '../useFaturaForm.js'

const mocks = vi.hoisted(() => {
  const toast = {
    basarili: vi.fn(),
    uyari: vi.fn(),
    hata: vi.fn(),
    bilgi: vi.fn()
  }
  const confirm = { require: vi.fn() }
  const faturaStore = {
    addFatura: vi.fn(),
    updateFatura: vi.fn(),
    updateDurum: vi.fn(),
    getFaturaById: vi.fn()
  }
  const auth = { kullanici: { id: 7 }, sirketId: 3 }
  const cari = {
    ara: vi.fn(),
    hemenAra: vi.fn(() => Promise.resolve()),
    oneriler: { value: [] },
    yukleniyor: { value: false }
  }
  const cariHesapCoz = vi.fn(async (id, ad) => (id ? { id, ad: ad || 'Cari' } : null))
  const api = {
    faturaAPI: { cariSonFatura: vi.fn(), gonderEmail: vi.fn() },
    depoAPI: { getAll: vi.fn() },
    personelAPI: { getAll: vi.fn() },
    teslimatAPI: { suruculer: vi.fn(), olustur: vi.fn() },
    siparisAPI: { getAll: vi.fn(), getById: vi.fn() },
    irsaliyeAPI: { filtreli: vi.fn(), getById: vi.fn() },
    teklifAPI: { getAll: vi.fn(), getById: vi.fn() },
    projeAPI: { getAll: vi.fn() },
    stokAPI: { getById: vi.fn() },
    pdfAPI: { fatura: vi.fn(), faturaOnizleme: vi.fn() },
    eFaturaAPI: {
      faturaIleGetir: vi.fn(),
      olustur: vi.fn(),
      gibGonder: vi.fn(),
      durumSorgula: vi.fn(),
      xmlIndir: vi.fn()
    }
  }
  return { toast, confirm, faturaStore, auth, cari, cariHesapCoz, api }
})

vi.mock('vue-router', async () => {
  const { reactive } = await import('vue')
  const route = reactive({ params: {}, query: {} })
  const router = { replace: vi.fn(), push: vi.fn() }
  return { useRoute: () => route, useRouter: () => router }
})

vi.mock('vue-i18n', () => ({
  useI18n: () => ({ t: (k) => k })
}))

vi.mock('primevue/useconfirm', () => ({
  useConfirm: () => mocks.confirm
}))

vi.mock('../useToastBildirim.js', () => ({
  useToastBildirim: () => mocks.toast
}))

vi.mock('../useCariOnerileri.js', () => ({
  useCariOnerileri: () => mocks.cari,
  cariHesapCoz: mocks.cariHesapCoz
}))

vi.mock('../../stores/faturaStore.js', () => ({
  useFaturaStore: () => mocks.faturaStore
}))

vi.mock('../../stores/cariHesapStore.js', () => ({
  useCariHesapStore: () => ({ cariHesaplar: [] })
}))

vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => mocks.auth
}))

vi.mock('../../api/index.js', () => mocks.api)

const route = useRoute()
const router = useRouter()

const YENI_ANAHTAR = 'raspel_taslak_fatura_yeni_s3_u7'

const dtoUret = (id, data) => ({
  id,
  faturaNumarasi: `FTR-${id}`,
  durum: data.durum,
  cariHesapId: data.cariHesapId,
  cariHesapAd: 'Acme Ltd.',
  tur: data.tur,
  tarih: data.tarih,
  paraBirimi: data.paraBirimi || 'TRY',
  odemeDurumu: 'ODENMEDI',
  odenenTutar: 0,
  kalanTutar: 120,
  kalemler: data.kalemler
})

const formDoldur = (form) => {
  form.value.tur = 'SATIS'
  form.value.cariHesapId = 3
  form.value.tarih = new Date('2026-08-20')
  form.value.kalemler = [
    { stokId: 10, aciklama: 'Kalem A', adet: 1, birimFiyat: 100, iskontoOrani: null, kdvOrani: 20 }
  ]
}

const acikWrapperlar = []

const kur = async () => {
  let sonuc = null
  const Bilesen = defineComponent({
    setup() {
      sonuc = useFaturaForm()
      return () => null
    }
  })
  const wrapper = mount(Bilesen)
  acikWrapperlar.push(wrapper)
  await nextTick()
  return { ...sonuc, wrapper }
}

beforeEach(() => {
  vi.clearAllMocks()
  localStorage.clear()
  route.params = {}
  route.query = {}
  router.replace = vi.fn(async () => {})
  router.push = vi.fn(async () => {})
  mocks.confirm.require = vi.fn((opts) => opts.accept?.())
  mocks.auth.kullanici = { id: 7 }
  mocks.auth.sirketId = 3
  mocks.cariHesapCoz.mockImplementation(async (id, ad) => (id ? { id, ad: ad || 'Cari' } : null))
  mocks.api.depoAPI.getAll.mockResolvedValue({ data: [] })
  mocks.api.personelAPI.getAll.mockResolvedValue({ data: [] })
  mocks.api.teslimatAPI.suruculer.mockResolvedValue({ data: [] })
  mocks.api.teslimatAPI.olustur.mockResolvedValue({ data: { id: 1 } })
  mocks.api.projeAPI.getAll.mockResolvedValue({ data: [] })
  mocks.api.faturaAPI.cariSonFatura.mockResolvedValue({ data: null })
})

afterEach(() => {
  while (acikWrapperlar.length) acikWrapperlar.pop().unmount()
  vi.useRealTimers()
})

describe('useFaturaForm — yeni fatura idempotency', () => {
  it('ağ hatası sonrası tekrar aynı anahtarı kullanır, başarıdan sonraki yeni fatura farklı anahtar alır', async () => {
    let sayac = 0
    mocks.faturaStore.addFatura.mockImplementation(async (data) => {
      sayac += 1
      if (sayac === 1) {
        const hata = new Error('Ağ hatası')
        throw hata
      }
      return dtoUret(sayac === 2 ? 55 : 56, data)
    })
    const api = await kur()
    await api.hazirla()
    formDoldur(api.form)

    const ilk = await api.taslakKaydet()
    expect(ilk).toBe(false)
    expect(mocks.faturaStore.addFatura).toHaveBeenCalledTimes(1)
    const ilkAnahtar = mocks.faturaStore.addFatura.mock.calls[0][1]
    expect(typeof ilkAnahtar).toBe('string')
    expect(ilkAnahtar.length).toBeGreaterThan(0)

    // Ayni kayit denemesi: anahtar AYNI.
    const ikinci = await api.taslakKaydet()
    expect(ikinci).toBe(true)
    expect(mocks.faturaStore.addFatura).toHaveBeenCalledTimes(2)
    expect(mocks.faturaStore.addFatura.mock.calls[1][1]).toBe(ilkAnahtar)

    // Route yeni kaydin id'sine gecer (izleyici GET atmadan hazir kalir),
    // sonra yeni fatura formuna donulur: anahtar yenilenmeli.
    route.params.id = '55'
    await nextTick()
    await nextTick()
    route.params.id = undefined
    await nextTick()
    await nextTick()
    formDoldur(api.form)
    await api.taslakKaydet()
    expect(mocks.faturaStore.addFatura).toHaveBeenCalledTimes(3)
    const ucuncuAnahtar = mocks.faturaStore.addFatura.mock.calls[2][1]
    expect(ucuncuAnahtar).toBeTruthy()
    expect(ucuncuAnahtar).not.toBe(ilkAnahtar)
  })

  it('kredi limiti onaylı tekrar da aynı kayıt anahtarını kullanır', async () => {
    const krediHatasi = Object.assign(new Error('Kredi limiti aşıldı'), {
      response: { data: { kod: 'KREDI_LIMITI', message: 'Kredi limiti aşıldı' } }
    })
    mocks.faturaStore.addFatura
      .mockRejectedValueOnce(krediHatasi)
      .mockImplementationOnce(async (data) => dtoUret(91, data))
    let onay = null
    mocks.confirm.require.mockImplementation((opts) => {
      onay = opts
    })
    const api = await kur()
    await api.hazirla()
    formDoldur(api.form)

    const ilk = await api.kaydetVeKes()
    expect(ilk).toBe(false)
    expect(onay).toBeTruthy()
    expect(onay.acceptLabel).toBe('faturalar.krediLimitiOnayla')
    const ilkAnahtar = mocks.faturaStore.addFatura.mock.calls[0][1]

    onay.accept()
    await nextTick()
    expect(mocks.faturaStore.addFatura).toHaveBeenCalledTimes(2)
    expect(mocks.faturaStore.addFatura.mock.calls[1][1]).toBe(ilkAnahtar)
  })

  it('addFatura ikinci argümanı faturaAPI.create\'e iletir', async () => {
    // Bu davranis gercek store testinde (faturaStore.spec.js) dogrulanir;
    // burada yalnizca kullanici niyeti basina anahtar uretildigini sabitleriz.
    mocks.faturaStore.addFatura.mockResolvedValue({
      id: 1,
      faturaNumarasi: 'FTR-1',
      durum: 'TASLAK',
      cariHesapId: 3,
      tur: 'SATIS',
      kalemler: []
    })
    const api = await kur()
    await api.hazirla()
    formDoldur(api.form)
    await api.taslakKaydet()
    expect(mocks.faturaStore.addFatura).toHaveBeenCalledWith(expect.any(Object), expect.any(String))
  })
})

describe('useFaturaForm — yeni faturada ek GET yok', () => {
  it('addFatura yanıtındaki DTO doğrudan ekrana yazılır ve getById çağrılmaz', async () => {
    const dto = {
      id: 77,
      faturaNumarasi: 'FTR-77',
      durum: 'TASLAK',
      cariHesapId: 3,
      cariHesapAd: 'Acme Ltd.',
      tur: 'SATIS',
      tarih: '2026-08-20',
      paraBirimi: 'TRY',
      odemeDurumu: 'ODENMEDI',
      odenenTutar: 0,
      kalanTutar: 120,
      kalemler: [
        { id: 9, stokId: 10, aciklama: 'Kalem A', adet: 1, birimFiyat: 100, iskontoOrani: null, kdvOrani: 20 }
      ]
    }
    mocks.faturaStore.addFatura.mockResolvedValue(dto)
    mocks.faturaStore.getFaturaById.mockResolvedValue(dto)
    const api = await kur()
    await api.hazirla()
    formDoldur(api.form)

    const oldu = await api.taslakKaydet()
    expect(oldu).toBe(true)
    expect(mocks.faturaStore.getFaturaById).not.toHaveBeenCalled()
    expect(router.replace).toHaveBeenCalledWith({ name: 'FaturaDuzenle', params: { id: 77 } })
    expect(api.mevcutFatura.value.id).toBe(77)
    expect(api.duzenlemeMi.value).toBe(true)
    expect(api.aktifFaturaId.value).toBe(77)
    expect(api.kaydedildi.value).toBe(true)
    expect(api.kirli.value).toBe(false)
    expect(api.form.value.kalemler[0].id).toBe(9)

    // Route izleyicisi ayni id ile tetiklense bile ikinci GET atilmaz.
    route.params.id = '77'
    await nextTick()
    await nextTick()
    expect(mocks.faturaStore.getFaturaById).not.toHaveBeenCalled()
    expect(api.hazir.value).toBe(true)
  })

  it('düzenleme akışı getById + updateFatura ile aynen çalışır', async () => {
    route.params.id = '12'
    const mevcut = {
      id: 12,
      faturaNumarasi: 'FTR-12',
      durum: 'TASLAK',
      cariHesapId: 3,
      cariHesapAd: 'Acme Ltd.',
      tur: 'SATIS',
      tarih: '2026-08-20',
      paraBirimi: 'TRY',
      kalemler: [{ id: 1, aciklama: 'Eski', adet: 1, birimFiyat: 50, kdvOrani: 20 }]
    }
    mocks.faturaStore.getFaturaById.mockResolvedValue(mevcut)
    mocks.faturaStore.updateFatura.mockResolvedValue({ ...mevcut, kalemler: [] })
    const api = await kur()
    await api.hazirla()
    expect(mocks.faturaStore.getFaturaById).toHaveBeenCalledWith(12)
    expect(api.duzenlemeMi.value).toBe(true)
    await api.taslakKaydet()
    expect(mocks.faturaStore.updateFatura).toHaveBeenCalled()
    expect(mocks.faturaStore.addFatura).not.toHaveBeenCalled()
    expect(mocks.faturaStore.getFaturaById).toHaveBeenCalledTimes(2)
  })
})

describe('useFaturaForm — taslak otomatik kaydetme ve geri yükleme sorusu', () => {
  it('uyumlu ve dolu taslak varsa kullanıcıya sorar; devam edince form geri yüklenir', async () => {
    localStorage.setItem(
      YENI_ANAHTAR,
      JSON.stringify({
        cariHesapId: 3,
        tur: 'SATIS',
        tarih: new Date('2026-08-20').toISOString(),
        aciklama: 'Yarım kalan fatura',
        paraBirimi: 'TRY',
        kalemler: [],
        teslimEden: '',
        depoId: null
      })
    )
    mocks.confirm.require.mockImplementation((opts) => opts.accept?.())
    const api = await kur()
    await api.hazirla()
    expect(mocks.confirm.require).toHaveBeenCalledWith(
      expect.objectContaining({
        header: 'faturalar.taslakBaslik',
        acceptLabel: 'faturalar.taslakDevamEt',
        rejectLabel: 'faturalar.taslakYeniBasla'
      })
    )
    expect(api.form.value.aciklama).toBe('Yarım kalan fatura')
    expect(api.form.value.tarih).toBeInstanceOf(Date)
    expect(api.taslakGeriYuklendi.value).toBe(true)
    expect(api.kirli.value).toBe(true)
    expect(mocks.toast.bilgi).toHaveBeenCalledWith('faturalar.taslakGeriYuklendi')
  })

  it('"Yeni Başla" seçilince taslak temizlenir ve boş form açılır', async () => {
    localStorage.setItem(
      YENI_ANAHTAR,
      JSON.stringify({ cariHesapId: 3, tur: 'SATIS', aciklama: 'Eski taslak', kalemler: [] })
    )
    mocks.confirm.require.mockImplementation((opts) => opts.reject?.())
    const api = await kur()
    await api.hazirla()
    expect(api.form.value.aciklama).not.toBe('Eski taslak')
    expect(api.form.value.cariHesapId).toBeNull()
    expect(localStorage.getItem(YENI_ANAHTAR)).toBeNull()
    expect(mocks.toast.bilgi).not.toHaveBeenCalledWith('faturalar.taslakGeriYuklendi')
  })

  it('boş veya uyumsuz taslak için kullanıcıya sorulmaz', async () => {
    localStorage.setItem(
      YENI_ANAHTAR,
      JSON.stringify({ cariHesapId: null, tur: '', aciklama: '', kalemler: [], paraBirimi: 'TRY' })
    )
    const api = await kur()
    await api.hazirla()
    expect(mocks.confirm.require).not.toHaveBeenCalled()
    expect(api.taslakGeriYuklendi.value).toBe(false)
  })

  it('farklı kullanıcı/şirket taslağı bu hesapla karışmaz', async () => {
    // Kullanıcı 7 / şirket 3 kapsamındaki taslak; şimdi kullanıcı 8 / şirket 4.
    localStorage.setItem(
      YENI_ANAHTAR,
      JSON.stringify({ cariHesapId: 3, tur: 'SATIS', aciklama: 'Başka kullanıcı', kalemler: [] })
    )
    mocks.auth.kullanici = { id: 8 }
    mocks.auth.sirketId = 4
    const api = await kur()
    await api.hazirla()
    expect(mocks.confirm.require).not.toHaveBeenCalled()
    expect(api.form.value.aciklama).not.toBe('Başka kullanıcı')
  })

  it('değişiklikler 900 ms debounce ile yazılır', async () => {
    vi.useFakeTimers()
    const api = await kur()
    await api.hazirla()
    api.form.value.aciklama = 'Debounce testi'
    await nextTick()
    vi.advanceTimersByTime(899)
    expect(localStorage.getItem(YENI_ANAHTAR)).toBeNull()
    vi.advanceTimersByTime(1)
    const kayit = JSON.parse(localStorage.getItem(YENI_ANAHTAR))
    expect(kayit.aciklama).toBe('Debounce testi')
  })

  it('başarılı kayıt taslağı temizler ve tekrar yazılmaz', async () => {
    vi.useFakeTimers()
    mocks.faturaStore.addFatura.mockImplementation(async (data) => dtoUret(88, data))
    const api = await kur()
    await api.hazirla()
    formDoldur(api.form)
    await nextTick()
    vi.advanceTimersByTime(900)
    expect(localStorage.getItem(YENI_ANAHTAR)).not.toBeNull()

    await api.taslakKaydet()
    expect(localStorage.getItem(YENI_ANAHTAR)).toBeNull()
    await nextTick()
    vi.advanceTimersByTime(1500)
    expect(localStorage.getItem(YENI_ANAHTAR)).toBeNull()
  })

  it('açıkça vazgeç taslağı temizler', async () => {
    const api = await kur()
    await api.hazirla()
    api.form.value.aciklama = 'Vazgecilecek'
    await nextTick()
    localStorage.setItem(YENI_ANAHTAR, JSON.stringify({ aciklama: 'Vazgecilecek' }))
    api.taslagiBirak()
    expect(localStorage.getItem(YENI_ANAHTAR)).toBeNull()
  })
})

describe('useFaturaForm — proje ve masraf merkezi', () => {
  it('proje listesini yükler ve yeni faturada projeId/masrafMerkezi payloada eklenir', async () => {
    mocks.api.projeAPI.getAll.mockResolvedValue({
      data: { content: [{ id: 4, ad: 'Proje Alfa' }] }
    })
    mocks.faturaStore.addFatura.mockImplementation(async (data) => dtoUret(61, data))
    const api = await kur()
    await api.hazirla()
    await flushPromises()
    expect(mocks.api.projeAPI.getAll).toHaveBeenCalledWith({ size: 500 })
    expect(api.projeler.value).toEqual([{ id: 4, ad: 'Proje Alfa' }])
    formDoldur(api.form)
    api.form.value.projeId = 4
    api.form.value.masrafMerkezi = '  Merkez A  '
    await api.taslakKaydet()
    expect(mocks.faturaStore.addFatura).toHaveBeenCalledTimes(1)
    expect(mocks.faturaStore.addFatura.mock.calls[0][0]).toMatchObject({
      projeId: 4,
      masrafMerkezi: 'Merkez A'
    })
  })

  it('boş masraf merkezi null, projeId null gider', async () => {
    mocks.faturaStore.addFatura.mockImplementation(async (data) => dtoUret(62, data))
    const api = await kur()
    await api.hazirla()
    formDoldur(api.form)
    await api.taslakKaydet()
    const payload = mocks.faturaStore.addFatura.mock.calls[0][0]
    expect(payload.projeId).toBeNull()
    expect(payload.masrafMerkezi).toBeNull()
  })

  it('düzenlemede mevcut proje/masraf merkezi yüklenir ve güncellemede korunur', async () => {
    route.params.id = '12'
    const mevcut = {
      id: 12,
      faturaNumarasi: 'FTR-12',
      durum: 'TASLAK',
      cariHesapId: 3,
      cariHesapAd: 'Acme Ltd.',
      tur: 'SATIS',
      tarih: '2026-08-20',
      paraBirimi: 'TRY',
      projeId: 9,
      masrafMerkezi: 'Merkez B',
      kalemler: [{ id: 1, aciklama: 'Eski', adet: 1, birimFiyat: 50, kdvOrani: 20 }]
    }
    mocks.faturaStore.getFaturaById.mockResolvedValue(mevcut)
    mocks.faturaStore.updateFatura.mockResolvedValue({ ...mevcut, kalemler: [] })
    const api = await kur()
    await api.hazirla()
    expect(api.form.value.projeId).toBe(9)
    expect(api.form.value.masrafMerkezi).toBe('Merkez B')
    await api.taslakKaydet()
    expect(mocks.faturaStore.updateFatura).toHaveBeenCalledWith(
      12,
      expect.objectContaining({ projeId: 9, masrafMerkezi: 'Merkez B' })
    )
  })
})
