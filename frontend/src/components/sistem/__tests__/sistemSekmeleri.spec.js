import { describe, it, expect, vi, beforeEach } from 'vitest'
import { reactive } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import i18n from '../../../i18n.js'

const api = vi.hoisted(() => ({
  sistemAuditAPI: {
    olaylar: vi.fn(),
    olay: vi.fn(),
    iz: vi.fn(),
    kayit: vi.fn(),
    degisiklikler: vi.fn(),
    zincirDogrula: vi.fn(),
    kullanicilar: vi.fn(),
    islemTipleri: vi.fn(),
    entityListesi: vi.fn()
  },
  sistemGuvenlikAPI: {
    oturumlar: vi.fn(),
    oturumSonlandir: vi.fn(),
    cihazlar: vi.fn(),
    cihazGuncelle: vi.fn(),
    ipGecmisi: vi.fn(),
    yetkiSimulasyonu: vi.fn()
  },
  islemOnayAPI: {
    politikalar: vi.fn(),
    politikaKaydet: vi.fn(),
    politikaSil: vi.fn(),
    talepler: vi.fn(),
    benimBekleyenler: vi.fn(),
    talepOlustur: vi.fn(),
    onayla: vi.fn(),
    reddet: vi.fn(),
    iptal: vi.fn()
  },
  sistemRiskAPI: {
    kurallar: vi.fn(),
    kuralKaydet: vi.fn(),
    uyarilar: vi.fn(),
    uyariGuncelle: vi.fn(),
    tara: vi.fn(),
    ozet: vi.fn()
  },
  sistemSaglikAPI: { durum: vi.fn(), gecmis: vi.fn(), snapshot: vi.fn() },
  sistemHataAPI: { liste: vi.fn(), ozet: vi.fn(), detay: vi.fn(), guncelle: vi.fn() },
  sistemYedeklemeAPI: {
    ozet: vi.fn(),
    gecmis: vi.fn(),
    manuel: vi.fn(),
    dogrula: vi.fn(),
    tatbikat: vi.fn(),
    restore: vi.fn(),
    sil: vi.fn(),
    indir: vi.fn(),
    cloudConfig: vi.fn(),
    cloudConfigKaydet: vi.fn(),
    cloudSync: vi.fn()
  },
  sistemGuncellemeAPI: { surumGecmisi: vi.fn(), guncelleme: vi.fn() },
  dosyaYedekAPI: {
    durum: vi.fn(),
    kaydet: vi.fn(),
    testEt: vi.fn(),
    calistir: vi.fn()
  }
}))

vi.mock('../../../api/index.js', () => api)

vi.mock('../../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({
    basarili: vi.fn(),
    hata: vi.fn(),
    uyari: vi.fn(),
    bilgi: vi.fn()
  })
}))

const replaceMock = vi.hoisted(() => vi.fn())
const routerMock = vi.hoisted(() => ({ route: { query: {} } }))
vi.mock('vue-router', () => ({
  useRoute: () => routerMock.route,
  useRouter: () => ({ replace: replaceMock })
}))

const yedekMock = vi.hoisted(() => ({ state: null }))
vi.mock('../../../composables/useYedekKlasoru.js', async () => {
  const { ref } = await import('vue')
  const state = {
    destekleniyor: true,
    klasorAdi: ref(''),
    klasorSec: vi.fn(),
    klasoruYukle: vi.fn(),
    klasoruUnut: vi.fn(),
    yaz: vi.fn()
  }
  yedekMock.state = state
  return { useYedekKlasoru: () => state }
})

import DenetimSekmesi from '../DenetimSekmesi.vue'
import SaglikSekmesi from '../SaglikSekmesi.vue'
import YedeklemeSekmesi from '../YedeklemeSekmesi.vue'
import YetkiSimulasyonuSekmesi from '../YetkiSimulasyonuSekmesi.vue'
import SistemMerkezi from '../../../views/SistemMerkezi.vue'

const stubs = {
  AppDialog: {
    props: ['visible', 'header'],
    template: '<div v-if="visible" class="dialog-stub"><slot /><slot name="footer" /></div>'
  },
  Button: {
    props: ['label'],
    template: '<button class="btn-stub" type="button" @click="$emit(\'click\')">{{ label }}</button>'
  },
  Select: {
    props: ['modelValue', 'options'],
    template:
      '<select class="select-stub" :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value)"><option v-for="o in options" :key="o.value" :value="o.value">{{ o.label }}</option></select>'
  },
  InputText: {
    props: ['modelValue'],
    template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  InputNumber: {
    props: ['modelValue'],
    template: '<input type="number" :value="modelValue" @input="$emit(\'update:modelValue\', Number($event.target.value))" />'
  },
  Checkbox: {
    props: ['modelValue'],
    template: '<input type="checkbox" :checked="modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
  },
  ToggleSwitch: {
    props: ['modelValue'],
    template: '<button class="toggle-stub" type="button" @click="$emit(\'update:modelValue\', !modelValue)" />'
  },
  Textarea: {
    props: ['modelValue'],
    template: '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  Password: {
    props: ['modelValue'],
    template: '<input type="password" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
  },
  ProgressBar: {
    props: ['value'],
    template: '<div class="progress-stub" :data-value="value" />'
  }
}

const kur = (bilesen, secenekler = {}) =>
  mount(bilesen, {
    global: { plugins: [i18n], stubs: { ...stubs, ...(secenekler.stubs || {}) } },
    ...secenekler
  })

const OLAYLAR = [
  {
    id: 1,
    kullaniciId: 2,
    kullaniciAd: 'ali',
    islem: 'UPDATE',
    entityAdi: 'CariHesap',
    entityId: 42,
    aciklama: 'Cari guncellendi',
    tarih: '2026-12-24T10:00:00',
    correlationId: 'corr-1',
    riskSkoru: 80,
    basarili: true
  },
  {
    id: 2,
    kullaniciId: 3,
    kullaniciAd: 'veli',
    islem: 'DELETE',
    entityAdi: 'Fatura',
    entityId: 7,
    aciklama: 'Fatura silindi',
    tarih: '2026-12-24T11:00:00',
    correlationId: 'corr-2',
    riskSkoru: 10,
    basarili: false
  }
]

const DEGISIKLIK = {
  id: 5,
  varlikTuru: 'CariHesap',
  varlikId: 42,
  islem: 'UPDATE',
  olusturmaTarihi: '2026-12-24T10:00:05',
  eskiDeger: { ad: 'Ali', vergiNo: '123' },
  yeniDeger: { ad: 'Veli', vergiNo: '123' },
  degisenAlanlar: ['ad'],
  correlationId: 'corr-1'
}

describe('DenetimSekmesi (Audit Explorer)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.sistemAuditAPI.olaylar.mockResolvedValue({
      data: { content: OLAYLAR, totalElements: 2, totalPages: 1 }
    })
    api.sistemAuditAPI.olay.mockResolvedValue({
      data: { ...OLAYLAR[0], degisiklikler: [DEGISIKLIK], ilgiliHatalar: [{ id: 9, tur: 'ERROR', mesaj: 'boom' }] }
    })
    api.sistemAuditAPI.iz.mockResolvedValue({
      data: {
        correlationId: 'corr-1',
        olaylar: [OLAYLAR[0]],
        degisiklikler: [DEGISIKLIK],
        erisimler: [{ id: 1, tarih: '2026-12-24T10:00:02', method: 'PUT', path: '/api/cari/42' }],
        ilgiliHatalar: [{ id: 3, mesaj: 'hata', olusturmaTarihi: '2026-12-24T10:00:03' }]
      }
    })
    api.sistemAuditAPI.kayit.mockResolvedValue({
      data: { varlikTuru: 'CariHesap', varlikId: 42, degisiklikler: [DEGISIKLIK], olaylar: [OLAYLAR[0]] }
    })
    api.sistemAuditAPI.zincirDogrula.mockResolvedValue({
      data: { gecerli: true, kontrolEdilen: 10, bozukKayitId: null, neden: null }
    })
    api.sistemAuditAPI.kullanicilar.mockResolvedValue({
      data: [{ id: 2, username: 'ali', displayName: 'Ali', role: 'ADMIN' }]
    })
    api.sistemAuditAPI.islemTipleri.mockResolvedValue({ data: ['UPDATE', 'DELETE'] })
    api.sistemAuditAPI.entityListesi.mockResolvedValue({ data: ['CariHesap', 'Fatura'] })
  })

  it('olaylari yukler, riskli satiri vurgular ve filtreleri gonderir', async () => {
    const w = kur(DenetimSekmesi)
    await flushPromises()

    expect(api.sistemAuditAPI.olaylar).toHaveBeenCalledWith({ page: 0, size: 50 })
    expect(w.vm.olaylar).toHaveLength(2)
    expect(w.html()).toContain('sm-satir-riskli')
    expect(w.text()).toContain('Cari guncellendi')

    w.vm.filtre.kullaniciId = 2
    w.vm.filtre.islem = 'UPDATE'
    w.vm.filtre.riskli = true
    w.vm.filtre.q = 'cari'
    await w.vm.sayfaSifirlaVeYukle()
    await flushPromises()

    expect(api.sistemAuditAPI.olaylar).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 0, size: 50, kullaniciId: 2, islem: 'UPDATE', riskli: true, q: 'cari' })
    )
  })

  it('olay detayinda degisiklik diffini ve ilgili hatalari gosterir', async () => {
    const w = kur(DenetimSekmesi)
    await flushPromises()

    await w.vm.olayAc(OLAYLAR[0])
    await flushPromises()

    expect(api.sistemAuditAPI.olay).toHaveBeenCalledWith(1)
    expect(w.vm.detayDegisiklikleri).toHaveLength(1)
    expect(w.vm.detayHatalari).toHaveLength(1)
    expect(w.text()).toContain('Veli')
    expect(w.text()).toContain('boom')
  })

  it('islem izini kronolojik birlestirir ve kayit gecmisini acar', async () => {
    const w = kur(DenetimSekmesi)
    await flushPromises()

    await w.vm.isiAc('corr-1')
    await flushPromises()

    expect(api.sistemAuditAPI.iz).toHaveBeenCalledWith('corr-1')
    expect(w.vm.izZamanCizelgesi.map((o) => o.tur)).toEqual(['olay', 'erisim', 'hata', 'degisiklik'])
    expect(w.find('[data-test="audit-iz-zaman-cizelgesi"]').exists()).toBe(true)

    await w.vm.kayitAc('CariHesap', 42)
    await flushPromises()
    expect(api.sistemAuditAPI.kayit).toHaveBeenCalledWith('CariHesap', '42')
    expect(w.vm.kayitDegisiklikleri).toHaveLength(1)
    expect(w.vm.kayitOlaylari).toHaveLength(1)
  })

  it('hash zinciri dogrulama sonucunu gosterir', async () => {
    const w = kur(DenetimSekmesi)
    await flushPromises()

    await w.vm.zincirDogrula()
    await flushPromises()

    expect(api.sistemAuditAPI.zincirDogrula).toHaveBeenCalled()
    expect(w.vm.zincirSonuc.gecerli).toBe(true)
    expect(w.text()).toContain('Zincir')
  })

  it('baslangic izi propu ile iz otomatik yuklenir', async () => {
    const w = kur(DenetimSekmesi, { props: { baslangicIzi: 'corr-1' } })
    await flushPromises()

    expect(api.sistemAuditAPI.iz).toHaveBeenCalledWith('corr-1')
    expect(w.vm.aktifAlt).toBe('iz')
  })
})

describe('SistemMerkezi sekmeleri', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routerMock.route = reactive({ query: {} })
    if (yedekMock.state) {
      yedekMock.state.klasorAdi.value = ''
      yedekMock.state.klasorSec.mockReset()
      yedekMock.state.klasoruYukle.mockReset()
      yedekMock.state.klasoruUnut.mockReset()
      yedekMock.state.yaz.mockReset()
    }
    api.sistemSaglikAPI.durum.mockResolvedValue({
      data: {
        durum: 'UP',
        surum: '2.10.0',
        uptimeMs: 3600000,
        bilesenler: { db: 'UP', redis: 'UP' },
        cpu: { islemYuzde: 42, sistemYuzde: 10, loadOrtalama: 0.5 },
        bellek: { kullanilan: 100, toplam: 200, max: 200, yuzde: 50 },
        sistemRam: { kullanilan: 400, toplam: 800, yuzde: 50 },
        disk: { toplam: 1000, kullanilan: 300, kullanilabilir: 700, yuzde: 30 },
        db: { durum: 'UP', poolAktif: 2, poolBos: 3, poolBekleyen: 0 },
        redis: { durum: 'UP' },
        rabbit: { durum: 'UP' },
        hata24Saat: 1,
        istek24Saat: 100,
        hataOrani: 1,
        aktifOturum: 4,
        sirketAktifOturum: 2,
        zaman: '2026-12-24T10:00:00'
      }
    })
    api.sistemSaglikAPI.gecmis.mockResolvedValue({
      data: [
        { olusturmaTarihi: '2026-12-24T09:00:00', cpuYuzde: 30, heapKullanilan: 100, heapMax: 200, hataOrani: 1 },
        { olusturmaTarihi: '2026-12-24T10:00:00', cpuYuzde: 40, heapKullanilan: 120, heapMax: 200, hataOrani: 2 }
      ]
    })
    api.sistemSaglikAPI.snapshot.mockResolvedValue({ data: {} })

    api.sistemYedeklemeAPI.ozet.mockResolvedValue({
      data: {
        yedekler: [{ filename: 'b1.sql.gz', tur: 'DAILY', boyut: 1024, tarih: '2026-12-24T10:00:00' }],
        zamanlama: {
          gunluk: '02:00',
          counts: { DAILY: 2, WEEKLY: 1, MONTHLY: 0, YEARLY: 0 },
          retention: { DAILY: 30, WEEKLY: 180, MONTHLY: 365, YEARLY: 3650 }
        },
        gecmis: []
      }
    })
    api.sistemYedeklemeAPI.gecmis.mockResolvedValue({
      data: [
        {
          id: 1,
          islem: 'YEDEK',
          dosyaAdi: 'b1.sql.gz',
          durum: 'BASARILI',
          baslangicTarihi: '2026-12-24T10:00:00'
        }
      ]
    })
    api.sistemYedeklemeAPI.cloudConfig.mockResolvedValue({ data: {} })
    api.sistemYedeklemeAPI.manuel.mockResolvedValue({ data: {} })
    api.dosyaYedekAPI.durum.mockResolvedValue({
      data: {
        aktif: false,
        remote: '',
        hedefKlasor: 'RasPel/Yedek',
        gunlukSaat: '03:10',
        sonDurum: 'HIC',
        calisiyor: false,
        sonBaslama: null,
        sonBitis: null,
        sonBasari: null,
        sonHata: null,
        sonNesneSayisi: 0,
        sonBoyut: 0,
        surumSaklamaGun: 30,
        remotes: [],
        rcloneHata: null,
        rcloneSurum: null,
        sonOtomatikTarih: null
      }
    })
    api.dosyaYedekAPI.kaydet.mockResolvedValue({ data: {} })
    api.dosyaYedekAPI.testEt.mockResolvedValue({ data: { basarili: true, mesaj: 'ok' } })
    api.dosyaYedekAPI.calistir.mockResolvedValue({ data: { baslatildi: true, mesaj: 'ok' } })

    api.sistemGuvenlikAPI.yetkiSimulasyonu.mockResolvedValue({
      data: {
        rol: 'ADMIN',
        kullaniciAd: null,
        admin: true,
        yetkiSayisi: 2,
        moduller: { sistem: ['SISTEM_READ', 'SISTEM_AUDIT_READ'] },
        not: 'Bilgi'
      }
    })
    api.sistemAuditAPI.kullanicilar.mockResolvedValue({
      data: [{ id: 1, username: 'admin', displayName: 'Admin', role: 'ADMIN' }]
    })
  })

  it('12 sekme gosterir ve ilk sekme denetimdir', async () => {
    const w = kur(SistemMerkezi, {
      stubs: {
        DenetimSekmesi: { template: '<div class="denetim-stub" />' },
        DegisiklikSekmesi: { template: '<div class="degisiklik-stub" />' },
        OturumlarSekmesi: true,
        CihazlarSekmesi: true,
        IpGecmisiSekmesi: true,
        YetkiSimulasyonuSekmesi: true,
        IslemOnaylariSekmesi: true,
        SupheliIslemlerSekmesi: true,
        SaglikSekmesi: { template: '<div class="saglik-stub" />' },
        HataMerkeziSekmesi: true,
        YedeklemeSekmesi: true,
        GuncellemelerSekmesi: true
      }
    })
    await flushPromises()
    expect(w.findAll('[data-test^="sm-tab-"]')).toHaveLength(12)
    expect(w.vm.aktifSekme).toBe('denetim')
    expect(w.find('.denetim-stub').exists()).toBe(true)

    await w.find('[data-test="sm-tab-saglik"]').trigger('click')
    expect(w.vm.aktifSekme).toBe('saglik')
    expect(w.find('.saglik-stub').exists()).toBe(true)
    expect(replaceMock).toHaveBeenCalled()
  })

  it('initialTab propu ile istenen sekme acilir', async () => {
    const w = kur(SistemMerkezi, {
      props: { initialTab: 'saglik' },
      stubs: {
        DenetimSekmesi: true,
        DegisiklikSekmesi: true,
        OturumlarSekmesi: true,
        CihazlarSekmesi: true,
        IpGecmisiSekmesi: true,
        YetkiSimulasyonuSekmesi: true,
        IslemOnaylariSekmesi: true,
        SupheliIslemlerSekmesi: true,
        SaglikSekmesi: { template: '<div class="saglik-stub" />' },
        HataMerkeziSekmesi: true,
        YedeklemeSekmesi: true,
        GuncellemelerSekmesi: true
      }
    })
    await flushPromises()
    expect(w.vm.aktifSekme).toBe('saglik')
    expect(w.find('.saglik-stub').exists()).toBe(true)
  })

  it('route.query.sekme degisince aktif sekme guncellenir; replace dongusu olusturmaz', async () => {
    routerMock.route = reactive({ query: { sekme: 'saglik' } })
    const w = kur(SistemMerkezi, {
      stubs: {
        DenetimSekmesi: true,
        DegisiklikSekmesi: true,
        OturumlarSekmesi: true,
        CihazlarSekmesi: true,
        IpGecmisiSekmesi: true,
        YetkiSimulasyonuSekmesi: true,
        IslemOnaylariSekmesi: true,
        SupheliIslemlerSekmesi: true,
        SaglikSekmesi: { template: '<div class="saglik-stub" />' },
        HataMerkeziSekmesi: true,
        YedeklemeSekmesi: true,
        GuncellemelerSekmesi: true
      }
    })
    await flushPromises()
    expect(w.vm.aktifSekme).toBe('saglik')
    replaceMock.mockClear()

    routerMock.route.query = { sekme: 'yedekleme' }
    await flushPromises()
    expect(w.vm.aktifSekme).toBe('yedekleme')
    expect(replaceMock).not.toHaveBeenCalled()

    routerMock.route.query = { sekme: 'denetim' }
    await flushPromises()
    expect(w.vm.aktifSekme).toBe('denetim')
    expect(replaceMock).not.toHaveBeenCalled()
  })

  it('SaglikSekmesi KPI, bilesen ve snapshot islemlerini gosterir', async () => {
    const w = kur(SaglikSekmesi)
    await flushPromises()

    expect(api.sistemSaglikAPI.durum).toHaveBeenCalled()
    expect(api.sistemSaglikAPI.gecmis).toHaveBeenCalledWith(24)
    expect(w.text()).toContain('2.10.0')
    expect(w.text()).toContain('db')
    expect(w.find('.progress-stub').attributes('data-value')).toBe('42')

    await w.vm.snapshotAl()
    await flushPromises()
    expect(api.sistemSaglikAPI.snapshot).toHaveBeenCalled()
  })

  it('YedeklemeSekmesi 403 durumunda aciklayici uyari gosterir ve aksiyonlari gizler', async () => {
    const hata = { response: { status: 403 } }
    api.sistemYedeklemeAPI.ozet.mockRejectedValue(hata)
    api.sistemYedeklemeAPI.gecmis.mockRejectedValue(hata)
    api.sistemYedeklemeAPI.cloudConfig.mockRejectedValue(hata)

    const w = kur(YedeklemeSekmesi)
    await flushPromises()

    expect(w.vm.yetkisiz).toBe(true)
    expect(w.find('[data-test="yedek-yetkisiz"]').exists()).toBe(true)
    expect(w.text()).not.toContain('Manuel Yedek Al')
  })

  it('YedeklemeSekmesi normal yuklemede yedekleri listeler ve manuel yedek alir', async () => {
    const w = kur(YedeklemeSekmesi)
    await flushPromises()

    expect(w.vm.yetkisiz).toBe(false)
    expect(w.vm.yedekler).toHaveLength(1)
    expect(w.text()).toContain('b1.sql.gz')
    expect(w.text()).toContain('1 KB')

    await w.vm.manuelAl()
    await flushPromises()
    expect(api.sistemYedeklemeAPI.manuel).toHaveBeenCalledWith('DAILY')
  })

  it('YedeklemeSekmesi zamanlama ozet kartlarini ve klasore kaydetme akisini gosterir', async () => {
    yedekMock.state.klasorAdi.value = 'Yedeklerim'
    api.sistemYedeklemeAPI.indir.mockResolvedValue({ data: new Blob(['x']) })
    const w = kur(YedeklemeSekmesi)
    await flushPromises()

    expect(w.find('[data-test="yedek-zamanlama"]').exists()).toBe(true)
    expect(w.find('[data-test="yedek-zamanlama-DAILY"]').text()).toContain('2')
    expect(w.find('[data-test="yedek-zamanlama-DAILY"]').text()).toContain('30')
    expect(w.find('[data-test="yedek-zamanlama-WEEKLY"]').text()).toContain('180')
    expect(w.find('[data-test="yedek-klasor-adi"]').text()).toContain('Yedeklerim')
    expect(yedekMock.state.klasoruYukle).toHaveBeenCalled()

    await w.vm.bilgisayaraKaydet('b1.sql.gz')
    await flushPromises()
    expect(api.sistemYedeklemeAPI.indir).toHaveBeenCalledWith('b1.sql.gz')
    expect(yedekMock.state.yaz).toHaveBeenCalledWith('b1.sql.gz', expect.any(Blob))
  })

  it('YedeklemeSekmesi manuel yedegi secili klasore de kaydeder', async () => {
    yedekMock.state.klasorAdi.value = 'Yedeklerim'
    api.sistemYedeklemeAPI.manuel.mockResolvedValue({ data: { filename: 'b2.sql.gz' } })
    api.sistemYedeklemeAPI.indir.mockResolvedValue({ data: new Blob(['x']) })
    const w = kur(YedeklemeSekmesi)
    await flushPromises()

    await w.vm.manuelAl()
    await flushPromises()
    expect(api.sistemYedeklemeAPI.manuel).toHaveBeenCalledWith('DAILY')
    expect(yedekMock.state.yaz).toHaveBeenCalledWith('b2.sql.gz', expect.any(Blob))
  })

  it('YedeklemeSekmesi klasor secimi useYedekKlasoru uzerinden yapar', async () => {
    yedekMock.state.klasorSec.mockImplementation(async () => {
      yedekMock.state.klasorAdi.value = 'Yedeklerim'
    })
    const w = kur(YedeklemeSekmesi)
    await flushPromises()
    expect(w.find('[data-test="yedek-klasor-sec"]').exists()).toBe(true)
    await w.vm.klasorSecHandler()
    await flushPromises()
    expect(yedekMock.state.klasorSec).toHaveBeenCalled()
    expect(w.find('[data-test="yedek-klasor-adi"]').text()).toContain('Yedeklerim')
  })

  it('YetkiSimulasyonuSekmesi rol bazli sonucu gosterir ve okunur not verir', async () => {
    const w = kur(YetkiSimulasyonuSekmesi)
    await flushPromises()

    w.vm.mod = 'rol'
    w.vm.rol = 'ADMIN'
    await w.vm.calistir()
    await flushPromises()

    expect(api.sistemGuvenlikAPI.yetkiSimulasyonu).toHaveBeenCalledWith({ rol: 'ADMIN' })
    expect(w.find('[data-test="yetki-sonuc"]').exists()).toBe(true)
    expect(w.text()).toContain('SISTEM_AUDIT_READ')
    expect(w.text()).toContain('görüntüleme')
  })
})
