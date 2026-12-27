import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import Dialog from 'primevue/dialog'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    destekAPI: {
      ozet: f(),
      talepler: f(),
      talep: f(),
      talepOlustur: f(),
      talepGuncelle: f(),
      mesajGonder: f(),
      kullanicilar: f(),
      slaAyarlari: f(),
      slaGuncelle: f(),
      hazirYanitlar: f(),
      hazirYanitOlustur: f(),
      hazirYanitSil: f(),
      portalTalep: f(),
      portalMesajGonder: f()
    },
    canliDestekAPI: {
      oturumlar: f(),
      oturum: f(),
      mesajGonder: f(),
      kapat: f(),
      ayar: f(),
      ayarGuncelle: f(),
      anahtarYenile: f(),
      oturumBaslat: f(),
      oturumDurum: f(),
      publicMesajGonder: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Destek from '../Destek.vue'

const OZET = {
  acik: 4,
  yeni: 1,
  beklemede: 2,
  cozuldu: 10,
  kapali: 3,
  gecikmis: 2,
  banaAtanan: 1,
  toplam: 20
}

const TALEP = {
  id: 5,
  talepNo: 'DST-1005',
  konu: 'Fatura yazdirma sorunu',
  durum: 'ACIK',
  oncelik: 'YUKSEK',
  kategori: 'Fatura',
  kanal: 'WEB',
  kisiAd: 'Ayse Yilmaz',
  kisiEposta: 'ayse@ornek.com',
  kisiTelefon: '05551112233',
  atananKullaniciId: 2,
  atananAd: 'Mehmet Kaya',
  etiketler: ['fatura', 'acil'],
  sonMesajTarihi: '2026-12-01T10:00:00',
  olusturmaTarihi: '2026-12-01T09:00:00',
  ilkYanitGecikti: true,
  cozumGecikti: false
}

const DETAY = {
  talep: {
    ...TALEP,
    aciklama: 'Fatura PDF acilmiyor.',
    portalToken: 'tok-abc',
    ilkYanitHedef: '2026-12-01T12:00:00',
    cozumHedef: '2026-12-02T12:00:00'
  },
  mesajlar: [
    {
      id: 1,
      yon: 'MUSTERI',
      icerik: 'Merhaba, faturami indiremiyorum.',
      kullaniciId: null,
      gonderenAd: 'Ayse Yilmaz',
      olusturmaTarihi: '2026-12-01T09:05:00'
    },
    {
      id: 2,
      yon: 'IC_NOT',
      icerik: 'Log kaydini kontrol et.',
      kullaniciId: 2,
      gonderenAd: 'Mehmet Kaya',
      olusturmaTarihi: '2026-12-01T09:10:00'
    }
  ]
}

const kur = async () => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = { id: 1, role: 'ADMIN' }
  const wrapper = mount(Destek, {
    global: {
      plugins: [pinia, PrimeVue, i18n],
      components: { Dialog },
      stubs: { teleport: true }
    }
  })
  await flushPromises()
  return wrapper
}

describe('Destek (Yardim Masasi) sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.destekAPI.ozet.mockResolvedValue({ data: OZET })
    api.destekAPI.talepler.mockResolvedValue({
      data: { content: [TALEP], totalElements: 1, totalPages: 1, number: 0, size: 20 }
    })
    api.destekAPI.kullanicilar.mockResolvedValue({ data: [{ id: 2, ad: 'Mehmet Kaya' }] })
    api.destekAPI.hazirYanitlar.mockResolvedValue({ data: [] })
    api.destekAPI.talep.mockResolvedValue({ data: DETAY })
    api.destekAPI.talepGuncelle.mockResolvedValue({ data: DETAY })
    api.destekAPI.mesajGonder.mockResolvedValue({
      data: {
        talep: DETAY.talep,
        mesajlar: [
          ...DETAY.mesajlar,
          {
            id: 3,
            yon: 'AJAN',
            icerik: 'Merhaba, hemen bakiyorum.',
            kullaniciId: 1,
            gonderenAd: 'Admin',
            olusturmaTarihi: '2026-12-01T09:15:00'
          }
        ]
      }
    })
    api.destekAPI.talepOlustur.mockResolvedValue({
      data: {
        talep: { ...DETAY.talep, id: 9, talepNo: 'DST-1009', konu: 'Yeni konu' },
        mesajlar: []
      }
    })
    api.canliDestekAPI.oturumlar.mockResolvedValue({
      data: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 }
    })
    api.canliDestekAPI.ayar.mockResolvedValue({
      data: { id: 1, widgetAnahtari: 'wid-123', aktif: true, karsilamaMesaji: 'Merhaba' }
    })
  })

  it('ozet KPI seridini ve talep listesini yukler', async () => {
    const w = await kur()
    expect(api.destekAPI.ozet).toHaveBeenCalled()
    expect(api.destekAPI.talepler).toHaveBeenCalledWith(expect.objectContaining({ sayfa: 0, boyut: 20 }))
    expect(w.find('[data-test="destek-kpi"]').exists()).toBe(true)
    expect(w.find('[data-test="destek-kpi"]').text()).toContain('Gecikmiş')
    const satir = w.find('[data-test="talep-satir-5"]')
    expect(satir.exists()).toBe(true)
    expect(satir.text()).toContain('DST-1005')
    expect(satir.text()).toContain('Fatura yazdirma sorunu')
    expect(satir.text()).toContain('Ayse Yilmaz')
    w.unmount()
  })

  it('talep detayini acar, mesajlari gosterir, yanit gonderir ve portal linkini kopyalar', async () => {
    const w = await kur()
    await w.get('[data-test="talep-satir-5"]').trigger('click')
    await flushPromises()
    expect(api.destekAPI.talep).toHaveBeenCalledWith(5)
    const mesajlar = w.find('[data-test="talep-mesajlari"]')
    expect(mesajlar.exists()).toBe(true)
    expect(mesajlar.text()).toContain('Merhaba, faturami indiremiyorum.')
    expect(mesajlar.text()).toContain('Log kaydini kontrol et.')
    expect(w.find('[data-test="destek-yeni-talep"]').exists()).toBe(true)

    await w.get('[data-test="detay-yanit-gonder"]').trigger('click')
    expect(api.destekAPI.mesajGonder).not.toHaveBeenCalled()
    expect(w.find('[data-test="detay-yanit-hata"]').exists()).toBe(true)

    await w.get('[data-test="detay-yanit"]').setValue('Merhaba, hemen bakiyorum.')
    await w.get('[data-test="detay-yanit-gonder"]').trigger('click')
    await flushPromises()
    expect(api.destekAPI.mesajGonder).toHaveBeenCalledWith(5, {
      icerik: 'Merhaba, hemen bakiyorum.',
      yon: 'AJAN'
    })
    expect(w.find('[data-test="talep-mesajlari"]').text()).toContain('Merhaba, hemen bakiyorum.')
    expect(toast.basarili).toHaveBeenCalled()

    await w.get('[data-test="talep-portal-kopyala"]').trigger('click')
    await flushPromises()
    expect(navigator.clipboard.writeText).toHaveBeenCalledWith(
      `${window.location.origin}/destek/talep/tok-abc`
    )
    w.unmount()
  })

  it('durum guncellemesi PATCH atar', async () => {
    const w = await kur()
    await w.get('[data-test="talep-satir-5"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="talep-cozuldu"]').trigger('click')
    await flushPromises()
    expect(api.destekAPI.talepGuncelle).toHaveBeenCalledWith(5, { durum: 'COZULDU' })
    w.unmount()
  })

  it('yeni talep formu dogrulama yapar ve talebi olusturur', async () => {
    const w = await kur()
    await w.get('[data-test="destek-yeni-talep"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="yeni-talep-form"]').exists()).toBe(true)

    await w.get('[data-test="yeni-talep-gonder"]').trigger('click')
    await flushPromises()
    expect(api.destekAPI.talepOlustur).not.toHaveBeenCalled()

    await w.get('[data-test="yeni-talep-konu"]').setValue('Yeni konu')
    await w.get('[data-test="yeni-talep-aciklama"]').setValue('Detayli aciklama')
    await w.get('[data-test="yeni-talep-gonder"]').trigger('click')
    await flushPromises()

    expect(api.destekAPI.talepOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        konu: 'Yeni konu',
        aciklama: 'Detayli aciklama',
        oncelik: 'NORMAL',
        kanal: 'WEB',
        etiketler: []
      })
    )
    expect(toast.basarili).toHaveBeenCalled()
    w.unmount()
  })

  it('canli destek sekmesi oturumlari listeler ve mesaj gonderir', async () => {
    api.canliDestekAPI.oturumlar.mockResolvedValue({
      data: {
        content: [
          {
            id: 7,
            ziyaretciAd: 'Ziyaretci Bir',
            ziyaretciEposta: 'z@ornek.com',
            durum: 'AKTIF',
            atananKullaniciId: 1,
            atananAd: 'Admin',
            sonMesaj: 'Merhaba',
            sonMesajTarihi: '2026-12-01T11:00:00',
            olusturmaTarihi: '2026-12-01T10:55:00'
          }
        ],
        totalElements: 1,
        totalPages: 1,
        number: 0,
        size: 20
      }
    })
    api.canliDestekAPI.oturum.mockResolvedValue({
      data: {
        oturum: {
          id: 7,
          ziyaretciAd: 'Ziyaretci Bir',
          ziyaretciEposta: 'z@ornek.com',
          durum: 'AKTIF',
          atananKullaniciId: 1,
          atananAd: 'Admin',
          olusturmaTarihi: '2026-12-01T10:55:00',
          sonMesajTarihi: '2026-12-01T11:00:00'
        },
        mesajlar: [
          {
            id: 1,
            gonderen: 'ZIYARETCI',
            gonderenAd: 'Ziyaretci Bir',
            icerik: 'Merhaba',
            okundu: false,
            olusturmaTarihi: '2026-12-01T11:00:00'
          }
        ]
      }
    })
    api.canliDestekAPI.mesajGonder.mockResolvedValue({
      data: {
        oturum: {
          id: 7,
          ziyaretciAd: 'Ziyaretci Bir',
          ziyaretciEposta: 'z@ornek.com',
          durum: 'AKTIF'
        },
        mesajlar: [
          { id: 1, gonderen: 'ZIYARETCI', gonderenAd: 'Ziyaretci Bir', icerik: 'Merhaba', olusturmaTarihi: '2026-12-01T11:00:00' },
          { id: 2, gonderen: 'AJAN', gonderenAd: 'Admin', icerik: 'Size nasil yardimci olabilirim?', olusturmaTarihi: '2026-12-01T11:01:00' }
        ]
      }
    })

    const w = await kur()
    await w.get('[data-test="destek-tab-canli"]').trigger('click')
    await flushPromises()
    expect(api.canliDestekAPI.oturumlar).toHaveBeenCalled()
    expect(api.canliDestekAPI.ayar).toHaveBeenCalled()
    expect(w.find('[data-test="widget-embed"]').text()).toContain('/canli-destek-widget.js')
    expect(w.find('[data-test="widget-embed"]').text()).toContain('data-key="wid-123"')

    await w.get('[data-test="canli-oturum-7"]').trigger('click')
    await flushPromises()
    expect(api.canliDestekAPI.oturum).toHaveBeenCalledWith(7)
    expect(w.find('[data-test="canli-mesajlar"]').text()).toContain('Merhaba')

    await w.get('[data-test="canli-yanit"]').setValue('Size nasil yardimci olabilirim?')
    await w.get('[data-test="canli-gonder-form"]').trigger('submit')
    await flushPromises()
    expect(api.canliDestekAPI.mesajGonder).toHaveBeenCalledWith(7, 'Size nasil yardimci olabilirim?')
    w.unmount()
  })
})
