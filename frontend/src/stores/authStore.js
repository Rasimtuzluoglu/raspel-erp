import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { kullaniciAPI, apiClient, sirketAPI } from '../api/index.js'

/**
 * Sunucudan gelen goreceli kalan sure (`expiresInMs`) varsa istemci saatiyle
 * yerel bitis zamanina cevirir. Alan yoksa (eski backend) null doner; sayac
 * bu durumda `tokenExpiresAt`a duser.
 */
const yerelBitisHesapla = (data) => {
  const kalan = Number(data?.expiresInMs)
  return Number.isFinite(kalan) && kalan > 0 ? Date.now() + kalan : null
}

export const useAuthStore = defineStore('auth', () => {
  const kullanici = ref(null)
  const token = ref('')
  const companyName = ref('')
  const sirketId = ref(null)
  const sirketAdi = ref('')
  const sirketLogo = ref('')
  const yetkiler = ref([])
  // Rol yetkileri sunucudan okundu mu? `hasPermission` bu bayrağa bakar:
  // yüklenene kadar hiçbir şey gizlenmez (menü boş görünmez).
  const yetkiYuklendi = ref(false)
  const loading = ref(false)
  const tokenExpiresAt = ref(null)
  // Istemci saatiyle hesaplanmis yerel oturum bitisi (epoch ms). Sunucu
  // `expiresInMs` gonderdiyse doldurulur; saat sapmasindan bagimsiz sayim.
  const oturumBitisYerel = ref(null)

  const isLoggedIn = computed(() => !!kullanici.value)
  const isAdmin = computed(() => kullanici.value?.role === 'ADMIN')
  const isSaha = computed(() => kullanici.value?.sahaKullanici === true)
  const isDriver = computed(() => kullanici.value?.role === 'DRIVER')

  /**
   * Yetki kontrolü. ADMIN her zaman geçer. Yetkiler henüz yüklenmediyse
   * gizleme YAPILMAZ (eski davranış): aksi halde menü/route koruması geçici
   * olarak yanlış kapanır. `yetkiYuklendi` bayrağı yüklenmeyi netleştirir.
   */
  const hasPermission = (permissionCode) => {
    if (!kullanici.value) return false
    if (kullanici.value.role === 'ADMIN') return true
    if (!permissionCode) return true
    if (!yetkiYuklendi.value) return true
    return yetkiler.value.includes(permissionCode)
  }

  // Aynı anda birden fazla çağrı (store kurulumu + router guard'ı) tek istekte
  // birleşir; guard'ın `await` ettiği söz, uçuştaki yüklemenin kendisidir.
  let yetkiSozu = null

  const yetkileriYukle = () => {
    if (yetkiSozu) return yetkiSozu
    yetkiSozu = (async () => {
      if (!kullanici.value?.role) {
        yetkiYuklendi.value = true
        return
      }
      if (kullanici.value.role === 'ADMIN') {
        yetkiler.value = ['*']
        yetkiYuklendi.value = true
        return
      }
      try {
        // Sessiz: yetki listesi arka plan istegi; 403 durumunda kullaniciya
        // global hata toast'i firlatilmaz.
        const res = await apiClient.get('/yetkiler/roller', { meta: { sessiz: true } })
        const roller = res.data || []
        // Rol eşleşmesi önce `role` alanı, olmazsa `ad` üzerinden yapılır;
        // backend roller için `ad` döner, `role` eşleşmesi ileri uyumludur.
        const userRol = roller.find((r) => r.ad === kullanici.value.role || r.role === kullanici.value.role)
        if (userRol?.yetkiler) {
          yetkiler.value = userRol.yetkiler.map((y) => (typeof y === 'string' ? y : y.kod)).filter(Boolean)
        } else {
          // Rol tanımı yoksa: rol satırı eksik demektir. Saha/şoför akışları
          // bu durumda kırılmasın diye yetkisiz sayılır, menü koruması uygulanır.
          yetkiler.value = []
        }
      } catch {
        // Ağ/5xx hatasında son bilinen yetkiler KORUNUR: çevrimdışı (PWA)
        // kullanıcının çalışan yetkileri bir hata yüzünden silinmesin.
        // Hiç yetki yoksa sonuç zaten [] kalır (fail-closed).
      } finally {
        yetkiYuklendi.value = true
      }
    })().finally(() => {
      // Yükleme bitince kilit açılır: sonraki tazeleme yeni istek atar.
      yetkiSozu = null
    })
    return yetkiSozu
  }

  const AUTH_ANAHTAR = 'raspel_erp_auth'
  const authDeposu = (hatirla) => (hatirla ? localStorage : sessionStorage)
  const authOku = () => localStorage.getItem(AUTH_ANAHTAR) || sessionStorage.getItem(AUTH_ANAHTAR)
  const authTemizle = () => {
    localStorage.removeItem(AUTH_ANAHTAR)
    sessionStorage.removeItem(AUTH_ANAHTAR)
  }
  const authKaydet = (hatirla) => {
    const veri = JSON.stringify({
      kullanici: kullanici.value,
      companyName: companyName.value,
      sirketId: sirketId.value,
      sirketAdi: sirketAdi.value,
      yetkiler: yetkiler.value,
      tokenExpiresAt: tokenExpiresAt.value,
      oturumBitisYerel: oturumBitisYerel.value
    })
    authDeposu(hatirla).setItem(AUTH_ANAHTAR, veri)
    // Diğer depodaki eski kaydı temizle
    ;(hatirla ? sessionStorage : localStorage).removeItem(AUTH_ANAHTAR)
  }

  /**
   * Oturum geri yükleme. JWT yalnızca httpOnly cookie'de saklanır; tarayıcı
   * deposunda yalnızca kullanıcı bilgisi tutulur. "Beni hatırla" seçilmediyse
   * kayıt sessionStorage'da tutulur ve sekme kapanınca cookie ile birlikte kaybolur.
   *
   * Dönen söz TEKİLLEŞTİRİLMİŞTİR: store kurulurken başlatılan geri yükleme ile
   * router guard'ının `await authStore.init()` çağrısı aynı iştir. Guard bu sözü
   * beklediği için sert yenilemede (F5) yetkiler yüklenmeden rota kararı verilmez.
   */
  let initSozu = null
  const init = () => {
    if (initSozu) return initSozu
    initSozu = (async () => {
      try {
        const stored = authOku()
        if (stored) {
          const data = JSON.parse(stored)
          kullanici.value = data.kullanici
          token.value = '' // token asla depodan geri yüklenmez (httpOnly cookie)
          companyName.value = data.companyName || ''
          sirketId.value = data.sirketId || null
          sirketAdi.value = data.sirketAdi || ''
          sirketLogo.value = data.sirketLogo || ''
          yetkiler.value = data.yetkiler || []
          tokenExpiresAt.value = data.tokenExpiresAt || null
          const kayitliBitis = data.oturumBitisYerel == null ? NaN : Number(data.oturumBitisYerel)
          oturumBitisYerel.value = Number.isFinite(kayitliBitis) && kayitliBitis > 0 ? kayitliBitis : null
          if (kullanici.value) {
            // Rol yetkileri sunucudan her oturumda tazelenir: yönetici bir rolden
            // yetki kaldırdığında açık oturumlar da bir sonraki istekte güncellenir.
            await yetkileriYukle()
            await kullaniciGuncelle()
          }
        }
      } catch {
        authTemizle()
      }
    })()
    return initSozu
  }

  const girisYap = async (username, password, rememberMe, sirketKodu) => {
    loading.value = true
    try {
      const kod = typeof sirketKodu === 'string' ? sirketKodu.trim() : ''
      const res = await kullaniciAPI.giris({
        username,
        password,
        rememberMe: rememberMe === true,
        // Boş kod gönderilmez; backend kod yoksa tüm üyelikleri döndürür.
        sirketKodu: kod || undefined
      })
      return res.data
    } catch (err) {
      // K1: kimlik doğrulama hatası cihazdaki iş verilerini silmez.
      cikisYap({ temizle: false })
      throw err
    } finally {
      loading.value = false
    }
  }

  const girisSirket = async (girisToken, sirketId, rememberMe) => {
    loading.value = true
    try {
      const res = await kullaniciAPI.girisSirket({ girisToken, sirketId, rememberMe: rememberMe === true })
      oturumKur(res.data, rememberMe === true)
      return res.data
    } catch (err) {
      // K1: kimlik doğrulama hatası cihazdaki iş verilerini silmez.
      cikisYap({ temizle: false })
      throw err
    } finally {
      loading.value = false
    }
  }

  // Oturum açıkken şirket değiştir
  const sirketDegistir = async (sirketId) => {
    loading.value = true
    try {
      const hatirla = localStorage.getItem(AUTH_ANAHTAR) != null
      const res = await kullaniciAPI.sirketDegistir(sirketId, hatirla)
      oturumKur(res.data, hatirla)
      localStorage.setItem('raspel_erp_son_sirket', sirketId)
      return res.data
    } finally {
      loading.value = false
    }
  }

  // Oturum açmış kullanıcının erişebileceği şirketler
  const sirketlerim = async () => {
    try {
      const res = await kullaniciAPI.sirketlerim()
      return res.data || []
    } catch {
      return []
    }
  }

  const giris2fa = async (girisToken, code, rememberMe) => {
    loading.value = true
    try {
      const res = await kullaniciAPI.giris2fa({ girisToken, code, rememberMe: rememberMe === true })
      return res.data
    } catch (err) {
      // K1: kimlik doğrulama hatası cihazdaki iş verilerini silmez.
      cikisYap({ temizle: false })
      throw err
    } finally {
      loading.value = false
    }
  }

  const oturumKur = (data, rememberMe) => {
    kullanici.value = {
      id: data.id,
      username: data.username,
      displayName: data.displayName,
      avatarUrl: data.avatarUrl,
      companyName: data.companyName,
      role: data.role,
      sahaKullanici: data.sahaKullanici === true,
      personelId: data.personelId ?? null
    }
    token.value = data.token || ''
    companyName.value = data.companyName || ''
    sirketId.value = data.sirketId || null
    sirketAdi.value = data.sirketAdi || ''
    sirketLogo.value = data.logoUrl || data.sirketLogo || ''
    tokenExpiresAt.value = data.tokenExpiresAt || null
    oturumBitisYerel.value = yerelBitisHesapla(data)

    authKaydet(rememberMe === true)
    yetkileriYukle()
  }

  /**
   * Şirket logosunu (yoksa) bir kez yükler; tek kaynak olarak store'da tutar.
   * Varsayılan olarak hatayı yutar (mevcut çağıranlar); `{ hataFirlat: true }`
   * verildiğinde hata çağırana iletilir (ör. ayarlar ekranında hata durumu).
   */
  const sirketLogosunuYukle = async ({ hataFirlat = false } = {}) => {
    if (!sirketId.value) return ''
    if (sirketLogo.value) return sirketLogo.value
    try {
      const r = await sirketAPI.getById(sirketId.value)
      sirketLogo.value = r.data?.logoUrl || ''
    } catch (err) {
      sirketLogo.value = ''
      if (hataFirlat) throw err
    }
    return sirketLogo.value
  }

  const sirketLogosunuAyarla = (url) => {
    sirketLogo.value = url || ''
  }

  /**
   * Oturumu kapatır.
   *
   * @param {{ temizle?: boolean }} [secenekler]
   *   `temizle: false` → cihazdaki iş verileri (canlı POS sepeti,
   *   `raspel_taslak_*` fatura/teklif taslakları) ve servis çalışan önbelleği
   *   KORUNUR. Kimlik doğrulama HATALARINDA ve oturum süresi dolduğunda
   *   kullanılır: yanlış parola yazan kullanıcı henüz girilmemiş sepetini
   *   kaybetmemelidir.
   *   Varsayılan (`temizle: true`) kullanıcının kendi "Çıkış" eylemidir.
   */
  const cikisYap = ({ temizle = true } = {}) => {
    // Sunucu tarafında cookie'yi temizle ve oturumu iptal et (hata olsa da yerel temizlik yapılır).
    try {
      kullaniciAPI.cikis().catch(() => {})
    } catch {
      /* yoksay */
    }
    kullanici.value = null
    token.value = ''
    companyName.value = ''
    sirketId.value = null
    sirketAdi.value = ''
    sirketLogo.value = ''
    yetkiler.value = []
    yetkiYuklendi.value = false
    tokenExpiresAt.value = null
    oturumBitisYerel.value = null
    authTemizle()
    if (temizle) hassasYerelVerileriTemizle()
  }

  /** Çıkışta cihazda kalan hassas iş verilerini ve servis çalışan önbelleğini temizler. */
  const hassasYerelVerileriTemizle = () => {
    try {
      // Cevrimdisi SATIS KUYRUGU is verisidir; cikista silinmez (senkronize edilmemis
      // satislar kaybolmasin). Kuyruk, terminalde tekrar giris yapildiginda gonderilir.
      localStorage.removeItem('raspel_kayitli_sepet')
      // Anahtarlar `key(i)` ile toplanir: `Object.keys(localStorage)` bazi
      // ortamlarda (or. test kosucusu yer tutucusu) bos doner ve taslaklar
      // sessizce kalirdi. Once liste alinir, sonra silinir.
      const taslaklar = []
      for (let i = 0; i < localStorage.length; i += 1) {
        const anahtar = localStorage.key(i)
        if (anahtar && anahtar.startsWith('raspel_taslak_')) taslaklar.push(anahtar)
      }
      taslaklar.forEach((anahtar) => localStorage.removeItem(anahtar))
    } catch {
      /* yoksay */
    }
    try {
      if (window.caches && caches.keys) {
        caches.keys().then((anahtarlar) => Promise.all(anahtarlar.map((k) => caches.delete(k)))).catch(() => {})
      }
      if (navigator.serviceWorker && navigator.serviceWorker.controller) {
        navigator.serviceWorker.controller.postMessage({ type: 'CLEAR_CACHES' })
      }
    } catch {
      /* yoksay */
    }
  }

  const kullaniciGuncelle = async () => {
    if (!kullanici.value?.id) return
    try {
      const r = await kullaniciAPI.ben()
      // Boş/bozuk yanıt (ör. araya giren yanlış mock veya proxy) oturumu
      // düşürmemeli: geçerli kullanıcı kimliği yoksa mevcut oturum korunur.
      // Gerçek oturum kaybı 401/403 ile aşağıdaki catch'te ele alınır.
      if (!r?.data || !r.data.id) return
      const oncekiPersonelId = kullanici.value?.personelId ?? null
      kullanici.value = { ...r.data, personelId: r.data?.personelId ?? oncekiPersonelId }
      companyName.value = r.data.companyName || companyName.value
      await yetkileriYukle()
      authKaydet(localStorage.getItem(AUTH_ANAHTAR) != null)
    } catch (err) {
      // Oturum gecersizse (401) sessizce cikis yap; gecici sunucu hatalarinda (5xx)
      // veya rol kaynakli 403'te (or. backend'in kisitladigi bir alt uc) oturumu
      // kapatma. QA-02: 403 kullaniciyi giris ekranina atip yetkilerini yok etmemeli.
      if (err?.response?.status === 401) {
        cikisYap({ temizle: false })
      }
    }
  }

  /** Oturumun bitişine 30 dakika ekler (sunucu yeni token üretip cookie'yi yeniler). */
  const oturumUzat = async () => {
    const r = await kullaniciAPI.oturumUzat()
    const data = r.data || {}
    if (data.tokenExpiresAt) tokenExpiresAt.value = data.tokenExpiresAt
    const kalan = Number(data.expiresInMs)
    if (Number.isFinite(kalan) && kalan > 0) oturumBitisYerel.value = Date.now() + kalan
    if (data.token) token.value = data.token
    authKaydet(localStorage.getItem(AUTH_ANAHTAR) != null)
    return data
  }

  // Tek seferlik gecis: eski surumde isaretli kalan "beni hatirla" tercihini ve
  // kalici oturum kaydini sifirla. Boylece varsayilan olarak her sekme/browser
  // acilisinda giris istenir; kullanici isterse yeniden isaretleyebilir.
  ;(function oturumPolitikasiGecisi() {
    try {
      const MARKER = 'raspel_erp_session_politika_v2'
      if (!localStorage.getItem(MARKER)) {
        localStorage.removeItem('raspel_erp_beni_hatirla')
        localStorage.removeItem(AUTH_ANAHTAR)
        localStorage.setItem(MARKER, '1')
      }
    } catch {
      /* yoksay */
    }
  })()

  init()

  return {
    kullanici,
    token,
    companyName,
    sirketId,
    sirketAdi,
    sirketLogo,
    yetkiler,
    yetkiYuklendi,
    tokenExpiresAt,
    oturumBitisYerel,
    loading,
    isLoggedIn,
    isAdmin,
    isSaha,
    isDriver,
    hasPermission,
    girisYap,
    girisSirket,
    giris2fa,
    sirketDegistir,
    sirketlerim,
    sirketLogosunuYukle,
    sirketLogosunuAyarla,
    cikisYap,
    kullaniciGuncelle,
    yetkileriYukle,
    oturumUzat,
    init
  }
})
