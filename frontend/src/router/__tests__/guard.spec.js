import { setActivePinia, createPinia } from 'pinia'
import { vi, describe, it, expect, beforeEach } from 'vitest'

/**
 * Router guard davranış testleri (Y2 / Y3 / Y4).
 *
 * Guard, `rotaKorumasi(to)` olarak dışa açıktır: karar fonksiyonu doğrudan
 * çağrılır. `router.resolve(path)` gerçek meta'yı (registry birleştirmesi
 * dahil) verdiği için testler üretimdeki rota tablosunu doğrular.
 */

vi.mock('../../api/index.js', () => ({
  apiClient: { get: vi.fn(), post: vi.fn(), put: vi.fn() },
  sirketAPI: { getById: vi.fn() },
  kullaniciAPI: {
    giris: vi.fn(),
    girisSirket: vi.fn(),
    giris2fa: vi.fn(),
    ben: vi.fn(),
    getAll: vi.fn(),
    getById: vi.fn(),
    cikis: vi.fn(),
    oturumUzat: vi.fn(),
    sirketlerim: vi.fn(),
    sirketDegistir: vi.fn()
  }
}))

import router, { rotaKorumasi } from '../index.js'
import { useAuthStore } from '../../stores/authStore.js'
import { apiClient, kullaniciAPI } from '../../api/index.js'

const hedef = (path) => router.resolve(path)

/** Depoya oturum yazıp taze bir store döndürür; `ben` ve roller mock'lanır. */
function oturumKur(kullanici, yetkiler = []) {
  localStorage.setItem('raspel_erp_auth', JSON.stringify({ kullanici, yetkiler }))
  kullaniciAPI.ben.mockResolvedValue({ data: kullanici })
  apiClient.get.mockResolvedValue({
    data: [{ ad: kullanici.role, yetkiler: yetkiler.map((kod) => ({ kod })) }]
  })
  setActivePinia(createPinia())
  return useAuthStore()
}

describe('router guard', () => {
  beforeEach(() => {
    localStorage.clear()
    sessionStorage.clear()
    // authStore, tek seferlik oturum politikası geçişinde (marker yoksa) kayıtlı
    // oturumu siler. Testlerde bu geçiş bir kez "yapılmış" sayılır; aksi halde
    // kurulan oturum store ilk oluşturulurken silinirdi.
    localStorage.setItem('raspel_erp_session_politika_v2', '1')
    kullaniciAPI.ben.mockReset()
    kullaniciAPI.cikis.mockReset()
    apiClient.get.mockReset()
  })

  describe('Y2 — yetkiler yüklenmeden izin verilmez', () => {
    it('yetkiler yüklenene kadar karar beklemede kalır', async () => {
      let coz
      let cagri = 0
      apiClient.get.mockImplementation((url) => {
        if (url === '/yetkiler/roller') {
          cagri += 1
          if (cagri === 1) return new Promise((resolve) => { coz = resolve })
          return Promise.resolve({ data: [{ ad: 'USER', yetkiler: [{ kod: 'STOK_READ' }] }] })
        }
        return Promise.resolve({ data: [] })
      })
      kullaniciAPI.ben.mockResolvedValue({ data: { id: 2, username: 'user', role: 'USER' } })
      localStorage.setItem('raspel_erp_auth', JSON.stringify({ kullanici: { id: 2, role: 'USER' } }))
      setActivePinia(createPinia())
      const auth = useAuthStore()
      expect(auth.yetkiYuklendi).toBe(false)

      const karar = rotaKorumasi(hedef('/faturalar'))
      await Promise.resolve()
      // Yetkiler henüz gelmedi: karar verilmedi (izin de red de yok).
      expect(auth.yetkiYuklendi).toBe(false)

      coz({ data: [{ ad: 'USER', yetkiler: [{ kod: 'STOK_READ' }] }] })
      await expect(karar).resolves.toBe('/yetki-reddi')
    })

    it('sert yenilemede yetkisiz kullanıcı /faturalar yerine /yetki-reddi alır', async () => {
      const auth = oturumKur({ id: 2, role: 'USER' }, ['STOK_READ'])
      await auth.init()
      expect(auth.yetkiYuklendi).toBe(true)
      await expect(rotaKorumasi(hedef('/faturalar'))).resolves.toBe('/yetki-reddi')
    })

    it('yetkili kullanıcı akışı bozulmaz', async () => {
      const auth = oturumKur({ id: 3, role: 'USER' }, ['FATURA_READ', 'STOK_READ'])
      await auth.init()
      await expect(rotaKorumasi(hedef('/faturalar'))).resolves.toBe(true)
      await expect(rotaKorumasi(hedef('/stoklar'))).resolves.toBe(true)
    })

    it('oturum yoksa girişe yönlendirir', async () => {
      setActivePinia(createPinia())
      useAuthStore()
      await expect(rotaKorumasi(hedef('/faturalar'))).resolves.toEqual({
        name: 'Giris',
        query: { redirect: '/faturalar' }
      })
    })

    it('ADMIN tüm izinli rotalardan geçer', async () => {
      const auth = oturumKur({ id: 1, role: 'ADMIN' }, [])
      await auth.init()
      await expect(rotaKorumasi(hedef('/faturalar'))).resolves.toBe(true)
      await expect(rotaKorumasi(hedef('/kullanicilar'))).resolves.toBe(true)
      await expect(rotaKorumasi(hedef('/onay-ayarlari'))).resolves.toBe(true)
    })

    it('süresi dolmuş token korumalı rotada girişe yönlendirir', async () => {
      const auth = oturumKur({ id: 1, role: 'ADMIN' }, [])
      await auth.init()
      auth.tokenExpiresAt = Date.now() - 1000
      await expect(rotaKorumasi(hedef('/faturalar'))).resolves.toEqual({
        name: 'Giris',
        query: { redirect: '/faturalar' }
      })
      // Oturum kapatılır; kullanıcı artık giriş yapmış sayılmaz.
      expect(auth.isLoggedIn).toBe(false)
    })

    it('geçerli token korumalı rotadan geçer', async () => {
      const auth = oturumKur({ id: 1, role: 'ADMIN' }, [])
      await auth.init()
      auth.tokenExpiresAt = Date.now() + 60000
      await expect(rotaKorumasi(hedef('/faturalar'))).resolves.toBe(true)
    })
  })

  describe('Y3 — saha/şoför beyaz listesi izinden önce', () => {
    it('şoför /teslimatlar yerine saha portalına gider (özel yama genel kuralda)', async () => {
      const auth = oturumKur({ id: 7, role: 'DRIVER', sahaKullanici: true }, [])
      await auth.init()
      // `/teslimatlar` router'da SIPARIS_READ ister; şoförde bu yetki yoktur
      // ama beyaz liste önce değerlendirildiği için yetki-reddi'ne düşmez.
      await expect(rotaKorumasi(hedef('/teslimatlar'))).resolves.toBe('/saha-portali')
    })

    it('şoför kök yolu saha portalına yönlendirilir', async () => {
      const auth = oturumKur({ id: 7, role: 'DRIVER', sahaKullanici: true }, [])
      await auth.init()
      await expect(rotaKorumasi(hedef('/'))).resolves.toBe('/saha-portali')
      await expect(rotaKorumasi(hedef('/saha-portali'))).resolves.toBe(true)
    })

    it('şoför beyaz liste dışındaki modüle giremez', async () => {
      const auth = oturumKur({ id: 7, role: 'DRIVER', sahaKullanici: true }, ['STOK_READ'])
      await auth.init()
      await expect(rotaKorumasi(hedef('/stoklar'))).resolves.toBe('/yetki-reddi')
    })

    it('saha kullanıcısı stok görebilir, finans ekranına giremez', async () => {
      const auth = oturumKur({ id: 8, role: 'SAHA', sahaKullanici: true }, ['STOK_READ', 'FINANS_READ'])
      await auth.init()
      await expect(rotaKorumasi(hedef('/stoklar'))).resolves.toBe(true)
      // FINANS_READ yetkisi olsa bile beyaz liste kapalıdır (izin önce değil, liste önce).
      await expect(rotaKorumasi(hedef('/masraflar'))).resolves.toBe('/yetki-reddi')
    })
  })

  describe('Faz 1 — /profil yönlendirmesi', () => {
    it('/profil, /hesap-ayarlari?bolum=profil adresine yönlendirir', async () => {
      const auth = oturumKur({ id: 1, role: 'ADMIN' }, [])
      await auth.init()
      await router.push('/profil')
      expect(router.currentRoute.value.path).toBe('/hesap-ayarlari')
      expect(router.currentRoute.value.query.bolum).toBe('profil')
    })

    it('hesap-ayarlari ve onay-ayarlari rotaları korunur', () => {
      const hesap = hedef('/hesap-ayarlari')
      expect(hesap.name).toBe('HesapAyarlari')
      expect(hesap.query.bolum).toBeUndefined()
      expect(hedef('/onay-ayarlari').name).toBe('OnayAyarlari')
    })
  })

  describe('Y4 — menü ↔ router izin paritesi', () => {
    it('menüde izin isteyen rotalar router meta iznini eşitler', () => {
      const ciftler = {
        '/crm': 'SIPARIS_READ',
        '/crm-merkezi': 'SIPARIS_READ',
        '/adres-defteri': 'CARI_READ',
        '/e-fatura': 'FATURA_READ',
        '/teslimatlar': 'SIPARIS_READ',
        '/maas-bordro': 'IK_READ',
        '/onay-ayarlari': 'SISTEM_READ',
        '/masraflar': 'FINANS_READ',
        '/kritik-stok': 'STOK_READ'
      }
      for (const [path, izin] of Object.entries(ciftler)) {
        expect(hedef(path).meta.permission, path).toBe(izin)
      }
    })

    it('eski sapma: menü izni olmayan rotalar artık izin istemiyor mu?', () => {
      // `/onay-ayarlari`, `/masraflar`, `/kritik-stok` hassas ekranlardır (K2):
      // yetkisiz kullanıcı giremez.
      for (const path of ['/onay-ayarlari', '/masraflar', '/kritik-stok']) {
        expect(hedef(path).meta.permission, path).toBeTruthy()
      }
    })
  })
})
