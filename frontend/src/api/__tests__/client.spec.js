import { vi, describe, it, expect, beforeEach } from 'vitest'

const { requestHandlers, responseHandlers } = vi.hoisted(() => ({
  requestHandlers: [],
  responseHandlers: []
}))

vi.mock('axios', () => {
  const instance = vi.fn(async (config) => ({ data: 'yeniden', config }))
  instance.get = vi.fn()
  instance.post = vi.fn()
  instance.put = vi.fn()
  instance.delete = vi.fn()
  instance.interceptors = {
    request: { use: (f, r) => requestHandlers.push({ fulfilled: f, rejected: r }) },
    response: { use: (f, r) => responseHandlers.push({ fulfilled: f, rejected: r }) }
  }
  return { default: { create: () => instance }, create: () => instance }
})


const cikisYap = vi.fn()
vi.mock('../../stores/authStore.js', () => ({
  useAuthStore: () => ({ token: 'tok123', cikisYap })
}))

const push = vi.fn()
vi.mock('../../router/index.js', () => ({
  default: { push, currentRoute: { value: { fullPath: '/faturalar' } } }
}))

const flush = () => new Promise((r) => setTimeout(r, 0))

// Ilk yanit interceptor'u idempotent istek tekraridir; is mantigi (hata bildirimi,
// 401/403 yonlendirmesi, blob cozumu) ondan sonra gelen ana isleyicidedir.
const anaYanit = () => responseHandlers[responseHandlers.length - 1]

describe('api/client.js interceptors', () => {
  let client

  beforeEach(async () => {
    requestHandlers.length = 0
    responseHandlers.length = 0
    cikisYap.mockClear()
    push.mockClear()
    localStorage.clear()
    sessionStorage.clear()
    window.history.replaceState({}, '', '/faturalar')
    vi.resetModules()
    client = await import('../client.js')
  })

  it('istek: Accept-Language aktif dile gore eklenir', () => {
    const handler = requestHandlers[0].fulfilled
    const cfgTr = handler({ headers: {} })
    expect(cfgTr.headers['Accept-Language']).toBe('tr')

    localStorage.setItem('lang', 'en')
    const cfgEn = handler({ headers: {} })
    expect(cfgEn.headers['Accept-Language']).toBe('en')
  })

  it('istek: X-Sube-Id yalnızca seçili şube varsa eklenir, muaf uçlarda eklenmez', async () => {
    const { subeBasligiAyarla, subeBasligiSifirla } = await import('../subeBaglami.js')
    const handler = requestHandlers[1].fulfilled
    subeBasligiAyarla('7')
    expect(handler({ url: '/faturalar', headers: {} }).headers['X-Sube-Id']).toBe('7')
    expect(handler({ url: '/stoklar/hareketler/tum', headers: {} }).headers['X-Sube-Id']).toBe('7')
    expect(handler({ url: '/subeler/aktif', headers: {} }).headers['X-Sube-Id']).toBeUndefined()
    expect(handler({ url: '/kullanicilar/giris', headers: {} }).headers['X-Sube-Id']).toBeUndefined()
    subeBasligiSifirla()
    expect(handler({ url: '/faturalar', headers: {} }).headers['X-Sube-Id']).toBeUndefined()
  })

  it('istek: bellek icindeki token Authorization olarak eklenir', () => {
    const handler = requestHandlers[1].fulfilled
    const cfg = handler({ headers: {} })
    expect(cfg.headers.Authorization).toBe('Bearer tok123')
  })

  /**
   * Rapor/Excel/PDF üretimi sunucuda senkron ve veri hacmine göre yavaştır.
   * 30 sn'lik global timeout istemcide iptal ediyor, sunucu ise çalışmaya
   * devam ediyordu. Bu uçlara daha uzun süre tanınır.
   */
  it('istek: export/rapor uclarina uzun timeout uygulanir', () => {
    const handler = requestHandlers[0].fulfilled
    expect(handler({ url: '/exports/faturalar', timeout: 30000 }).timeout).toBe(180000)
    expect(handler({ url: '/rapor/fatura/5', timeout: 30000 }).timeout).toBe(180000)
    expect(handler({ url: '/backups/download/x.sql.gz', timeout: 30000 }).timeout).toBe(180000)
    expect(handler({ url: '/belge/indir', timeout: 30000 }).timeout).toBe(180000)
  })

  it('istek: import uclarina bes dakikalik timeout uygulanir', () => {
    const handler = requestHandlers[0].fulfilled
    expect(handler({ url: '/import/stok', timeout: 30000 }).timeout).toBe(300000)
    expect(handler({ url: '/import/cari', timeout: 30000 }).timeout).toBe(300000)
    expect(handler({ url: '/import/alis-fatura', timeout: 30000 }).timeout).toBe(300000)
    expect(handler({ url: '/import/hareket', timeout: 30000 }).timeout).toBe(300000)
  })

  it('istek: import ucunda cagiranin ozel timeout degeri korunur', () => {
    const handler = requestHandlers[0].fulfilled
    expect(handler({ url: '/import/stok', timeout: 5000 }).timeout).toBe(5000)
  })

  it('istek: normal uclar varsayilan 30 saniyede kalir', () => {
    const handler = requestHandlers[0].fulfilled
    const cfg = handler({ url: '/stoklar', timeout: 30000 })
    expect(cfg.timeout).toBe(30000)
  })

  it('istek: FormData govdesinde Content-Type multipart/form-data yapilir', () => {
    const handler = requestHandlers[0].fulfilled
    const formData = new FormData()
    formData.append('file', new File(['icerik'], 'veri.csv', { type: 'text/csv' }))
    const cfg = handler({
      url: '/import/stok',
      method: 'post',
      data: formData,
      headers: { 'Content-Type': 'application/json' }
    })
    expect(cfg.headers['Content-Type']).toBe('multipart/form-data')
  })

  it('istek: JSON govdesinin Content-Type degeri degistirilmez', () => {
    const handler = requestHandlers[0].fulfilled
    const cfg = handler({
      url: '/stoklar',
      method: 'post',
      data: { ad: 'Urun' },
      headers: { 'Content-Type': 'application/json' }
    })
    expect(cfg.headers['Content-Type']).toBe('application/json')
  })

  it('istek: cagiran kendi timeout degerini verirse dokunulmaz', () => {
    const handler = requestHandlers[0].fulfilled
    expect(handler({ url: '/exports/faturalar', timeout: 5000 }).timeout).toBe(5000)
    expect(handler({ url: '/exports/faturalar', timeout: 0 }).timeout).toBe(0)
  })

  it('yanit: basarili yanit gecer', () => {
    const response = { data: 'ok' }
    expect(anaYanit().fulfilled(response)).toEqual(response)
  })

  it('yanit: ag hatasinda banner gosterilir', async () => {
    const error = { response: undefined }
    await expect(anaYanit().rejected(error)).rejects.toEqual(error)
    expect(client.networkStatus.showBanner).toBe(true)
  })

  it('yanit: sunucuya ulasilamayan ag hatasinda hem banner hem api-error', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = { code: 'ERR_NETWORK', config: { url: '/stoklar' }, response: undefined }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(client.networkStatus.sunucuyaUlasilamiyor).toBe(true)
    expect(client.networkStatus.showBanner).toBe(true)
    expect(dinleyici).toHaveBeenCalledTimes(1)
    expect(dinleyici.mock.calls[0][0].detail).toEqual({ status: 0, anahtar: 'common.baglantiHatasi' })
    window.removeEventListener('api-error', dinleyici)
  })

  it('yanit: zaman asimi banner gostermez, sadece bilgilendirir', async () => {
    const error = { code: 'ECONNABORTED', config: { url: '/rapor/xyz' }, response: undefined }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(client.networkStatus.sunucuyaUlasilamiyor).toBe(false)
    expect(client.networkStatus.showBanner).toBe(false)
  })

  it('yanit: basarisiz yanit sonrasi sunucu erisilebilirlik bayragi temizlenir', () => {
    client.networkStatus.sunucuyaUlasilamiyor = true
    client.networkStatus.showBanner = true
    const before = anaYanit().fulfilled
    before({ data: 'ok' })
    expect(client.networkStatus.sunucuyaUlasilamiyor).toBe(false)
    expect(client.networkStatus.showBanner).toBe(false)
  })

  it('yanit: 500 bos govdeli hata yerellestirilmis anahtarla bildirilir', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = { response: { status: 500, data: '' }, config: { url: '/faturalar' } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(dinleyici).toHaveBeenCalledTimes(1)
    expect(dinleyici.mock.calls[0][0].detail).toEqual({ status: 500, anahtar: 'common.sunucuHatasi' })
    window.removeEventListener('api-error', dinleyici)
  })

  it('yanit: 502 HTML govdeli gateway hatasinda bildirim yine cikar', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = { response: { status: 502, data: '<html>502 Bad Gateway</html>' }, config: { url: '/' } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(dinleyici).toHaveBeenCalledTimes(1)
    expect(dinleyici.mock.calls[0][0].detail.anahtar).toBe('common.sunucuHatasi')
    window.removeEventListener('api-error', dinleyici)
  })

  it('yanit: 404 sunucu mesaji yoksa global bildirim uretmez (yerel catch yeter)', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = { response: { status: 404, data: {} }, config: { url: '/stok/9' } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(dinleyici).not.toHaveBeenCalled()
    window.removeEventListener('api-error', dinleyici)
  })

  it('yanit: sunucu mesaji varsa o onceliklidir', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = { response: { status: 503, data: { message: 'Yetersiz stok!' } }, config: { url: '/faturalar' } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(dinleyici.mock.calls[0][0].detail).toEqual({ status: 503, message: 'Yetersiz stok!' })
    window.removeEventListener('api-error', dinleyici)
  })

  it('yanit: 400 mesajli hatada api-error event tetiklenir', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = { response: { status: 400, data: { message: 'Gecersiz' } } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(dinleyici).toHaveBeenCalledTimes(1)
    expect(dinleyici.mock.calls[0][0].detail).toEqual({ status: 400, message: 'Gecersiz' })
    window.removeEventListener('api-error', dinleyici)
  })

  // Backend dogrulama hatasi `{ message, errors: { alan: mesaj } }` doner.
  // Eskiden yalniz `data.message` gosteriliyordu ("Dogrulama hatasi"); kullanici
  // hangi alanin hatali oldugunu goremiyordu.
  it('yanit: 400 alan hatalarini tek mesajda birlestirir', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = {
      config: { url: '/kullanicilar' },
      response: {
        status: 400,
        data: {
          message: 'Doğrulama hatası',
          errors: { username: 'Kullanıcı adı boş olamaz', email: 'Geçerli bir e-posta giriniz' }
        }
      }
    }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    const mesaj = dinleyici.mock.calls[0][0].detail.message
    expect(mesaj).toContain('Kullanıcı adı boş olamaz')
    expect(mesaj).toContain('Geçerli bir e-posta giriniz')
    expect(mesaj).not.toBe('Doğrulama hatası')
    window.removeEventListener('api-error', dinleyici)
  })

  it('yanit: 422 alan hatalarinda ilk 3 alan gosterilir, kalani ozetlenir', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = {
      config: { url: '/cari-hesaplar' },
      response: {
        status: 422,
        data: {
          message: 'Doğrulama hatası',
          errors: { ad: 'Ad zorunlu', telefon: 'Telefon zorunlu', adres: 'Adres zorunlu', email: 'E-posta hatalı' }
        }
      }
    }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    const mesaj = dinleyici.mock.calls[0][0].detail.message
    expect(mesaj).toContain('Ad zorunlu')
    expect(mesaj).toContain('Telefon zorunlu')
    expect(mesaj).toContain('Adres zorunlu')
    expect(mesaj).not.toContain('E-posta hatalı')
    expect(mesaj).toContain('…')
    window.removeEventListener('api-error', dinleyici)
  })

  it('yanit: 400 disindaki durumlarda alan birlestirmesi uygulanmaz', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const error = {
      config: { url: '/faturalar' },
      response: { status: 409, data: { message: 'Çakışma', errors: { ad: 'Ad zorunlu' } } }
    }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(dinleyici.mock.calls[0][0].detail.message).toBe('Çakışma')
    window.removeEventListener('api-error', dinleyici)
  })

  it('dogrulamaMesaji alan etiketlerini i18n cevirisinden cozer', async () => {
    const { default: i18n } = await import('../../i18n.js')
    i18n.global.setLocaleMessage('tr', {
      common: { alan: { cariHesapId: 'Cari hesap' }, alanFazlasi: '… ve {n} alan daha' }
    })

    expect(client.dogrulamaMesaji({ cariHesapId: 'zorunlu' })).toBe('Cari hesap: zorunlu')
    // Sunucu mesaji etiketle basliyorsa etiket tekrarlanmaz (aksansiz yazim da eslesir).
    expect(client.dogrulamaMesaji({ cariHesapId: 'Cari hesap zorunludur' })).toBe('Cari hesap zorunludur')
    expect(client.dogrulamaMesaji({ satisFiyat: 'Satış fiyatı zorunludur' })).toBe('Satış fiyatı zorunludur')
    // Alan yoksa bos doner (mevcut davranis korunur).
    expect(client.dogrulamaMesaji(null)).toBe('')
    expect(client.dogrulamaMesaji({})).toBe('')
  })

  it('yanit: ayni URL icin tekrar eden hatalarda tek api-error yayilir', async () => {
    const dinleyici = vi.fn()
    window.addEventListener('api-error', dinleyici)
    const hata = () => ({ config: { url: '/stoklar' }, response: { status: 500, data: { message: 'Sunucu hatasi' } } })

    await expect(anaYanit().rejected(hata())).rejects.toBeDefined()
    await expect(anaYanit().rejected(hata())).rejects.toBeDefined()

    expect(dinleyici).toHaveBeenCalledTimes(1)
    window.removeEventListener('api-error', dinleyici)
  })

  it('yanit: 401 oturumu kapatir ve giris sayfasina yonlendirir', async () => {
    const error = { response: { status: 401, data: {} } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)
    await flush()

    expect(cikisYap).toHaveBeenCalledTimes(1)
    expect(push).toHaveBeenCalledWith(expect.objectContaining({ name: 'Giris' }))
  })

  it('yanit: 401 /giris sayfasinda yonlendirme yapmaz', async () => {
    window.history.replaceState({}, '', '/giris')
    const error = { response: { status: 401, data: {} } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)
    await flush()

    expect(cikisYap).not.toHaveBeenCalled()
    expect(push).not.toHaveBeenCalled()
  })

  it('yanit: 403 token suresi dolmussa oturumu kapatir', async () => {
    localStorage.setItem('raspel_erp_auth', JSON.stringify({ tokenExpiresAt: Date.now() - 1000 }))
    const error = { response: { status: 403, data: {} } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)
    await flush()

    expect(cikisYap).toHaveBeenCalledTimes(1)
  })

  it('yanit: 403 token gecerliyse (rol kaynakli) oturumu kapatmaz', async () => {
    localStorage.setItem('raspel_erp_auth', JSON.stringify({ tokenExpiresAt: Date.now() + 100000 }))
    const error = { response: { status: 403, data: {} } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)
    await flush()

    expect(cikisYap).not.toHaveBeenCalled()
    expect(push).not.toHaveBeenCalled()
  })

  it('yanit: blob hata govdesi JSON olarak cozulur', async () => {
    const blob = new Blob(['placeholder'], { type: 'application/json' })
    // jsdom Blob'unda text() olmayabilir; gercek axios blob'u gibi davrandir.
    blob.text = vi.fn().mockResolvedValue(JSON.stringify({ message: 'BlobHata' }))
    const error = { response: { status: 400, data: blob } }

    await expect(anaYanit().rejected(error)).rejects.toEqual(error)

    expect(error.response.data).toEqual({ message: 'BlobHata' })
  })

  describe('idempotent istek tekrari (axios-retry yerine yerel uygulama)', () => {
    it('GET istegi 5xx hatasinda artan gecikmeyle yeniden denenir', async () => {
      vi.useFakeTimers()
      try {
        const { default: axios } = await import('axios')
        const instance = axios.create()
        instance.mockClear()
        const error = { config: { method: 'get', url: '/stoklar' }, response: { status: 503, data: {} } }
        const sonuc = responseHandlers[0].rejected(error)
        await vi.advanceTimersByTimeAsync(1000)
        const yanit = await sonuc
        expect(instance).toHaveBeenCalledTimes(1)
        expect(yanit.data).toBe('yeniden')
      } finally {
        vi.useRealTimers()
      }
    })

    it('en fazla 2 tekrar denenir', async () => {
      const tukenen = { config: { method: 'get', url: '/stoklar', __tekrarSayisi: 2 }, response: { status: 500, data: {} } }
      await expect(responseHandlers[0].rejected(tukenen)).rejects.toBe(tukenen)
    })

    it('POST ve 4xx hatalari yeniden denenmez', async () => {
      const postHatasi = { config: { method: 'post', url: '/faturalar' }, response: { status: 500, data: {} } }
      await expect(responseHandlers[0].rejected(postHatasi)).rejects.toBe(postHatasi)
      const badRequest = { config: { method: 'get', url: '/stoklar' }, response: { status: 400, data: {} } }
      await expect(responseHandlers[0].rejected(badRequest)).rejects.toBe(badRequest)
    })
  })

  describe('cihaz kimligi ve 5xx telemetri', () => {
    it('istek: kalici cihaz kimligi ve okunur cihaz adi header olarak eklenir', () => {
      const handler = requestHandlers[0].fulfilled
      const ilk = handler({ url: '/stoklar', headers: {} })
      expect(ilk.headers['X-Device-Id']).toBeTruthy()
      expect(ilk.headers['X-Device-Name']).toBeTruthy()
      expect(localStorage.getItem('raspel_device_id')).toBe(ilk.headers['X-Device-Id'])
      expect(localStorage.getItem('raspel_device_name')).toBe(ilk.headers['X-Device-Name'])

      const ikinci = handler({ url: '/faturalar', headers: {} })
      expect(ikinci.headers['X-Device-Id']).toBe(ilk.headers['X-Device-Id'])
      expect(ikinci.headers['X-Device-Name']).toBe(ilk.headers['X-Device-Name'])
    })

    it('cihazAdiTuret tarayici ve isletim sistemini okunur turetir', () => {
      expect(client.cihazAdiTuret('Mozilla/5.0 (Windows NT 10.0) Chrome/120.0')).toBe('Chrome / Windows')
      expect(client.cihazAdiTuret('Mozilla/5.0 (Macintosh; Mac OS X) Firefox/120.0')).toBe('Firefox / macOS')
      expect(client.cihazAdiTuret('')).toBe('Tarayici / Diger')
    })

    it('yanit: 5xx hatasi telemetri kancasina en fazla bir kez raporlanir, telemetri istegi raporlanmaz', async () => {
      const rapor = vi.fn()
      const kanca = await import('../../utils/hataRaporlamaKancasi.js')
      kanca.hataRaporlayiciAyarla({ hataYakala: rapor })

      const hata = () => ({
        config: { method: 'get', url: '/stoklar' },
        response: { status: 500, data: { message: 'Sunucu hatasi' } }
      })
      await expect(anaYanit().rejected(hata())).rejects.toBeDefined()
      await expect(anaYanit().rejected(hata())).rejects.toBeDefined()
      expect(rapor).toHaveBeenCalledTimes(1)
      expect(rapor.mock.calls[0][0]).toMatchObject({ tur: 'js' })

      const telemetri = {
        config: { method: 'post', url: '/telemetri/hata' },
        response: { status: 500, data: {} }
      }
      await expect(anaYanit().rejected(telemetri)).rejects.toBeDefined()
      expect(rapor).toHaveBeenCalledTimes(1)
      kanca.hataRaporlayiciAyarla(null)
    })
  })
})
