import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '../authStore.js'
import { kullaniciAPI, apiClient } from '../../api/index.js'
import { vi, describe, it, expect, beforeEach } from 'vitest'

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
    oturumUzat: vi.fn()
  }
}))

const mockUser = {
  id: 1,
  username: 'test',
  displayName: 'Test User',
  avatarUrl: null,
  companyName: 'Test Co',
  role: 'ADMIN',
  token: 'abc123',
  sirketId: 1,
  sirketAdi: 'Test Sirket'
}

describe('authStore', () => {
  let store

  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    sessionStorage.clear()
    apiClient.get.mockReset()
    kullaniciAPI.ben.mockReset()
    kullaniciAPI.ben.mockResolvedValue({ data: { id: 1, username: 'test', role: 'ADMIN' } })
    store = useAuthStore()
  })

  it('initializes with default state', () => {
    expect(store.kullanici).toBeNull()
    expect(store.token).toBe('')
    expect(store.loading).toBe(false)
    expect(store.isLoggedIn).toBe(false)
  })

  it('restores auth from localStorage (token haric — httpOnly cookie)', async () => {
    const authData = {
      kullanici: { id: 1, username: 'test' },
      token: 'xyz',
      companyName: 'Co',
      sirketId: 1,
      sirketAdi: 'Sirket',
      tokenExpiresAt: 9999999999999
    }
    localStorage.setItem('raspel_erp_auth', JSON.stringify(authData))
    kullaniciAPI.ben.mockResolvedValue({ data: { id: 1, username: 'test', role: 'USER' } })
    setActivePinia(createPinia())
    const yeniStore = useAuthStore()
    await yeniStore.init()
    expect(yeniStore.kullanici).toMatchObject(authData.kullanici)
    expect(yeniStore.token).toBe('') // token localStorage'dan geri yüklenmez (XSS koruması)
    expect(yeniStore.tokenExpiresAt).toBe(9999999999999)
    expect(yeniStore.isLoggedIn).toBe(true)
  })

  it('init bos/bozuk /ben yanitinda oturumu dusurmez', async () => {
    const authData = {
      kullanici: { id: 1, username: 'test', role: 'ADMIN' },
      sirketId: 1,
      sirketAdi: 'Sirket',
      tokenExpiresAt: 9999999999999
    }
    localStorage.setItem('raspel_erp_auth', JSON.stringify(authData))
    // Araya giren yanlış mock / proxy `[]` döndürürse kullanıcı silinmemeli.
    kullaniciAPI.ben.mockResolvedValue({ data: [] })
    setActivePinia(createPinia())
    const yeniStore = useAuthStore()
    await yeniStore.init()
    expect(yeniStore.kullanici).toMatchObject(authData.kullanici)
    expect(yeniStore.isLoggedIn).toBe(true)
  })

  it('oturumKur tokeni depoya yazmaz (beni hatirla yoksa sessionStorage)', async () => {
    kullaniciAPI.girisSirket.mockResolvedValue({ data: { ...mockUser, tokenExpiresAt: 1234567890123 } })
    await store.girisSirket('pending-token', 1)
    expect(store.isLoggedIn).toBe(true)
    expect(store.token).toBe('abc123')
    const kayitli = JSON.parse(sessionStorage.getItem('raspel_erp_auth'))
    expect(kayitli.token).toBeUndefined()
    expect(kayitli.tokenExpiresAt).toBe(1234567890123)
    expect(localStorage.getItem('raspel_erp_auth')).toBeNull()
  })

  it('oturumKur expiresInMs varsa yerel bitis hesaplar ve depoya yazar', async () => {
    const simdi = vi.spyOn(Date, 'now').mockReturnValue(1_700_000_000_000)
    try {
      kullaniciAPI.girisSirket.mockResolvedValue({
        data: { ...mockUser, tokenExpiresAt: 1_700_003_600_000, expiresInMs: 1_800_000 }
      })
      await store.girisSirket('pending-token', 1, true)
      expect(store.oturumBitisYerel).toBe(1_700_000_000_000 + 1_800_000)
      // tokenExpiresAt davranisi degismedi.
      expect(store.tokenExpiresAt).toBe(1_700_003_600_000)
      const kayitli = JSON.parse(localStorage.getItem('raspel_erp_auth'))
      expect(kayitli.oturumBitisYerel).toBe(1_700_000_000_000 + 1_800_000)
    } finally {
      simdi.mockRestore()
    }
  })

  it('eski yanitta expiresInMs yoksa oturumBitisYerel null kalir, tokenExpiresAt kullanilir', async () => {
    kullaniciAPI.girisSirket.mockResolvedValue({
      data: { ...mockUser, tokenExpiresAt: 1_700_003_600_000 }
    })
    await store.girisSirket('pending-token', 1)
    expect(store.oturumBitisYerel).toBeNull()
    expect(store.tokenExpiresAt).toBe(1_700_003_600_000)
    const kayitli = JSON.parse(sessionStorage.getItem('raspel_erp_auth'))
    expect(kayitli.oturumBitisYerel).toBeNull()
  })

  it('init oturumBitisYerel degerini geri yukler, yoksa null birakir', async () => {
    const authData = {
      kullanici: { id: 1, username: 'test', role: 'ADMIN' },
      sirketId: 1,
      sirketAdi: 'Sirket',
      tokenExpiresAt: 1_700_003_600_000,
      oturumBitisYerel: 1_700_001_800_000
    }
    localStorage.setItem('raspel_erp_auth', JSON.stringify(authData))
    setActivePinia(createPinia())
    const yeniStore = useAuthStore()
    await yeniStore.init()
    expect(yeniStore.oturumBitisYerel).toBe(1_700_001_800_000)
  })

  it('init oturumBitisYerel alani olmayan eski kayitta null birakir', async () => {
    localStorage.setItem(
      'raspel_erp_auth',
      JSON.stringify({ kullanici: { id: 1, role: 'ADMIN' }, tokenExpiresAt: 1_700_003_600_000 })
    )
    setActivePinia(createPinia())
    const yeniStore = useAuthStore()
    await yeniStore.init()
    expect(yeniStore.oturumBitisYerel).toBeNull()
    expect(yeniStore.tokenExpiresAt).toBe(1_700_003_600_000)
  })

  it('cikisYap oturumBitisYerel degerini temizler', async () => {
    kullaniciAPI.girisSirket.mockResolvedValue({ data: { ...mockUser, expiresInMs: 60_000 } })
    await store.girisSirket('pending-token', 1)
    expect(store.oturumBitisYerel).not.toBeNull()
    store.cikisYap()
    expect(store.oturumBitisYerel).toBeNull()
  })

  it('oturumUzat expiresInMs varsa yerel bitisi gunceller, yoksa mevcut degeri korur', async () => {
    const simdi = vi.spyOn(Date, 'now').mockReturnValue(1_700_000_000_000)
    try {
      kullaniciAPI.girisSirket.mockResolvedValue({
        data: { ...mockUser, tokenExpiresAt: 1_700_001_800_000, expiresInMs: 1_800_000 }
      })
      await store.girisSirket('pending-token', 1, true)
      expect(store.oturumBitisYerel).toBe(1_700_001_800_000)

      // expiresInMs yok: yerel bitis korunur.
      kullaniciAPI.oturumUzat.mockResolvedValue({ data: { tokenExpiresAt: 1_700_003_600_000 } })
      await store.oturumUzat()
      expect(store.oturumBitisYerel).toBe(1_700_001_800_000)
      expect(store.tokenExpiresAt).toBe(1_700_003_600_000)

      // expiresInMs var: yeni bitis simdi + sure.
      simdi.mockReturnValue(1_700_002_000_000)
      kullaniciAPI.oturumUzat.mockResolvedValue({
        data: { tokenExpiresAt: 1_700_003_800_000, expiresInMs: 1_800_000 }
      })
      await store.oturumUzat()
      expect(store.oturumBitisYerel).toBe(1_700_002_000_000 + 1_800_000)
      const kayitli = JSON.parse(localStorage.getItem('raspel_erp_auth'))
      expect(kayitli.oturumBitisYerel).toBe(1_700_002_000_000 + 1_800_000)
    } finally {
      simdi.mockRestore()
    }
  })

  it('girisYap returns user without setting session (sirket secimi beklenir)', async () => {
    kullaniciAPI.giris.mockResolvedValue({ data: mockUser })
    const result = await store.girisYap('test', 'pass')
    expect(store.kullanici).toBeNull()
    expect(store.token).toBe('')
    expect(store.isLoggedIn).toBe(false)
    expect(store.loading).toBe(false)
    expect(result).toEqual(mockUser)
  })

  it('girisYap handles error', async () => {
    kullaniciAPI.giris.mockRejectedValue(new Error('API Error'))
    await expect(store.girisYap('test', 'wrong')).rejects.toThrow('API Error')
    expect(store.loading).toBe(false)
    expect(store.isLoggedIn).toBe(false)
  })

  it('girisYap returns 2FA flow without setting session', async () => {
    kullaniciAPI.giris.mockResolvedValue({ data: { twoFactorGerekli: true, girisToken: 'pending-token' } })
    const result = await store.girisYap('test', 'pass')
    expect(result.twoFactorGerekli).toBe(true)
    expect(store.isLoggedIn).toBe(false)
    expect(store.token).toBe('')
  })

  it('girisSirket completes login and sets session', async () => {
    kullaniciAPI.girisSirket.mockResolvedValue({ data: mockUser })
    await store.girisSirket('pending-token', 1)
    expect(store.isLoggedIn).toBe(true)
    expect(store.token).toBe('abc123')
    expect(store.kullanici.username).toBe('test')
  })

  it('giris2fa returns company list without setting session', async () => {
    kullaniciAPI.giris2fa.mockResolvedValue({ data: mockUser })
    const result = await store.giris2fa('pending-token', '123456')
    expect(store.isLoggedIn).toBe(false)
    expect(store.token).toBe('')
    expect(result).toEqual(mockUser)
  })

  it('cikisYap clears state', () => {
    localStorage.setItem('raspel_erp_auth', JSON.stringify({ kullanici: { id: 1 }, token: 'x' }))
    store.init()
    store.cikisYap()
    expect(store.kullanici).toBeNull()
    expect(store.token).toBe('')
    expect(store.isLoggedIn).toBe(false)
    expect(localStorage.getItem('raspel_erp_auth')).toBeNull()
  })

  describe('K1 — başarısız giriş yerel iş verilerini silmez', () => {
    const SEPET = 'raspel_kayitli_sepet'
    const TASLAK = 'raspel_taslak_fatura'

    beforeEach(() => {
      localStorage.setItem(SEPET, JSON.stringify([{ stokId: 7, adet: 2 }]))
      localStorage.setItem(TASLAK, JSON.stringify({ cariId: 3 }))
    })

    it('yanlış parola sonrası canlı POS sepeti ve taslak korunur', async () => {
      kullaniciAPI.giris.mockRejectedValue({ response: { status: 401 } })
      await expect(store.girisYap('test', 'wrong')).rejects.toBeTruthy()
      expect(localStorage.getItem(SEPET)).not.toBeNull()
      expect(localStorage.getItem(TASLAK)).not.toBeNull()
      expect(store.isLoggedIn).toBe(false)
    })

    it('girisSirket hata yolunda da yerel veriler korunur', async () => {
      kullaniciAPI.girisSirket.mockRejectedValue({ response: { status: 400 } })
      await expect(store.girisSirket('pending', 1)).rejects.toBeTruthy()
      expect(localStorage.getItem(SEPET)).not.toBeNull()
      expect(localStorage.getItem(TASLAK)).not.toBeNull()
    })

    it('giris2fa hata yolunda da yerel veriler korunur', async () => {
      kullaniciAPI.giris2fa.mockRejectedValue({ response: { status: 401 } })
      await expect(store.giris2fa('pending', '000000')).rejects.toBeTruthy()
      expect(localStorage.getItem(SEPET)).not.toBeNull()
    })

    it('oturum süresi dolduğunda (401) yerel veriler korunur', async () => {
      store.kullanici = { id: 2, role: 'USER' }
      kullaniciAPI.ben.mockRejectedValue({ response: { status: 401 } })
      await store.kullaniciGuncelle()
      expect(store.isLoggedIn).toBe(false)
      expect(localStorage.getItem(SEPET)).not.toBeNull()
    })

    it('rol kaynakli 403 aldiginda oturum kapatilmaz (QA-02)', async () => {
      store.kullanici = { id: 2, role: 'MUHASEBE' }
      kullaniciAPI.ben.mockRejectedValue({ response: { status: 403 } })
      await store.kullaniciGuncelle()
      expect(store.isLoggedIn).toBe(true)
    })

    it('kullanıcının kendi "Çıkış" eylemi yerel verileri siler', () => {
      store.cikisYap()
      expect(localStorage.getItem(SEPET)).toBeNull()
      expect(localStorage.getItem(TASLAK)).toBeNull()
    })

    it('açık temizle:false kimlik verisini siler, iş verisine dokunmaz', async () => {
      localStorage.setItem('raspel_erp_auth', JSON.stringify({ kullanici: { id: 1, role: 'ADMIN' } }))
      setActivePinia(createPinia())
      const yeniStore = useAuthStore()
      await yeniStore.init()
      expect(yeniStore.isLoggedIn).toBe(true)
      yeniStore.cikisYap({ temizle: false })
      expect(localStorage.getItem('raspel_erp_auth')).toBeNull()
      expect(yeniStore.kullanici).toBeNull()
      expect(localStorage.getItem(SEPET)).not.toBeNull()
      expect(localStorage.getItem(TASLAK)).not.toBeNull()
    })
  })

  describe('Y2 — init tekilleştirilmiş söz', () => {
    it('eşzamanlı init çağrıları tek geri yükleme işi paylaşır', async () => {
      localStorage.setItem('raspel_erp_auth', JSON.stringify({ kullanici: { id: 9, role: 'USER' } }))
      kullaniciAPI.ben.mockResolvedValue({ data: { id: 9, username: 'u', role: 'USER' } })
      apiClient.get.mockResolvedValue({ data: [{ ad: 'USER', yetkiler: ['STOK_READ'] }] })
      setActivePinia(createPinia())
      const yeniStore = useAuthStore()
      await Promise.all([yeniStore.init(), yeniStore.init(), yeniStore.init()])
      // `/ben` yalnızca bir kez çağrılır: uçuştaki geri yükleme paylaşıldı.
      expect(kullaniciAPI.ben).toHaveBeenCalledTimes(1)
      expect(yeniStore.yetkiYuklendi).toBe(true)
      expect(yeniStore.hasPermission('STOK_READ')).toBe(true)
      expect(yeniStore.hasPermission('FATURA_READ')).toBe(false)
    })

    it('init sırasında yetkiler yüklenir, yetkiYuklendi true olur', async () => {
      localStorage.setItem('raspel_erp_auth', JSON.stringify({ kullanici: { id: 9, role: 'USER' } }))
      kullaniciAPI.ben.mockResolvedValue({ data: { id: 9, username: 'u', role: 'USER' } })
      apiClient.get.mockResolvedValue({ data: [{ ad: 'USER', yetkiler: ['STOK_READ'] }] })
      setActivePinia(createPinia())
      const yeniStore = useAuthStore()
      await yeniStore.init()
      expect(yeniStore.yetkiYuklendi).toBe(true)
      expect(yeniStore.hasPermission('STOK_READ')).toBe(true)
      expect(yeniStore.hasPermission('FATURA_READ')).toBe(false)
    })
  })

  describe('hasPermission', () => {
    it('ADMIN her zaman geçer', () => {
      store.kullanici = { role: 'ADMIN' }
      expect(store.hasPermission('STOK_DELETE')).toBe(true)
    })

    it('giriş yapılmamışken false döner', () => {
      expect(store.hasPermission('STOK_READ')).toBe(false)
    })

    it('yetkiler yüklenene kadar hiçbir şeyi gizlemez', () => {
      store.kullanici = { role: 'USER' }
      store.yetkiYuklendi = false
      store.yetkiler = []
      expect(store.hasPermission('STOK_DELETE')).toBe(true)
    })

    it('yüklenmiş yetkiler arasında varsa true', () => {
      store.kullanici = { role: 'USER' }
      store.yetkiler = ['STOK_READ', 'STOK_WRITE']
      store.yetkiYuklendi = true
      expect(store.hasPermission('STOK_WRITE')).toBe(true)
      expect(store.hasPermission('STOK_DELETE')).toBe(false)
    })
  })

  describe('yetkileriYukle', () => {
    it('ADMIN için joker yetki atar', async () => {
      store.kullanici = { role: 'ADMIN' }
      await store.yetkileriYukle()
      expect(store.yetkiler).toEqual(['*'])
      expect(store.yetkiYuklendi).toBe(true)
    })

    it('rolü ad alanından eşleştirip kodları alır', async () => {
      store.kullanici = { role: 'USER' }
      apiClient.get.mockResolvedValue({
        data: [{ ad: 'USER', yetkiler: [{ kod: 'STOK_READ' }, { kod: 'STOK_WRITE' }] }]
      })
      await store.yetkileriYukle()
      expect(store.yetkiler).toEqual(['STOK_READ', 'STOK_WRITE'])
      expect(store.yetkiYuklendi).toBe(true)
    })

    it('yetkileri string olarak da kabul eder', async () => {
      store.kullanici = { role: 'USER' }
      apiClient.get.mockResolvedValue({ data: [{ ad: 'USER', yetkiler: ['CARI_READ'] }] })
      await store.yetkileriYukle()
      expect(store.yetkiler).toEqual(['CARI_READ'])
    })

    it('rol tanımı yoksa yetkisiz sayar ama bayrağı yüklü yapar', async () => {
      store.kullanici = { role: 'DRIVER' }
      apiClient.get.mockResolvedValue({ data: [{ ad: 'USER', yetkiler: [] }] })
      await store.yetkileriYukle()
      expect(store.yetkiler).toEqual([])
      expect(store.yetkiYuklendi).toBe(true)
      expect(store.hasPermission('SIPARIS_READ')).toBe(false)
    })

    it('istek hatasında gizleme yapılmaz', async () => {
      store.kullanici = { role: 'USER' }
      apiClient.get.mockRejectedValue(new Error('network'))
      await store.yetkileriYukle()
      expect(store.yetkiYuklendi).toBe(true)
      expect(store.hasPermission('SIPARIS_READ')).toBe(false)
    })
  })
})
