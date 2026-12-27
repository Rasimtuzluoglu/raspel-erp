import { defineStore } from 'pinia'
import { ref } from 'vue'
import { dashboardAPI } from '../api/index.js'
import { useAuthStore } from './authStore.js'

const SNAPSHOT_ONEK = 'raspel_kokpit_snapshot:'

/** Tenant/kullanici/donem bazli guvenli oturum snapshot anahtari. */
function snapshotAnahtari(kod) {
  try {
    const auth = useAuthStore()
    const sirket = auth?.sirketId ?? '0'
    const kullanici = auth?.kullanici?.id ?? auth?.kullanici?.username ?? '0'
    return `${SNAPSHOT_ONEK}${sirket}:${kullanici}:${kod || 'BU_AY'}`
  } catch {
    return null
  }
}

function snapshotOku(kod) {
  const anahtar = snapshotAnahtari(kod)
  if (!anahtar || typeof sessionStorage === 'undefined') return null
  try {
    const ham = sessionStorage.getItem(anahtar)
    if (!ham) return null
    const veri = JSON.parse(ham)
    return veri && typeof veri === 'object' && Array.isArray(veri.ozet) ? veri : null
  } catch {
    return null
  }
}

function snapshotYaz(kod, veri) {
  const anahtar = snapshotAnahtari(kod)
  if (!anahtar || !veri || typeof sessionStorage === 'undefined') return
  try {
    sessionStorage.setItem(anahtar, JSON.stringify(veri))
  } catch {
    /* kota/ozel mod: snapshot opsiyonel */
  }
}

/** Kokpit bölümlerinin küratörlü varsayılan sırası. */
export const KOKPIT_BOLUMLERI = ['nakit', 'alacakVerecek', 'karMarj', 'faturaSiparis']

/**
 * Finans kokpiti durumu.
 *
 * Tek `GET /api/dashboard/kokpit` yanıtını tutar; dönem değişiminde yeniden
 * istek atar. Tercih (bölüm görünürlüğü + sıra) mevcut
 * `/api/dashboard/tercihler` sözleşmesi üzerinden saklanır.
 */
export const useKokpitStore = defineStore('kokpit', () => {
  const kokpit = ref(null)
  const donem = ref('BU_AY')
  const paraBirimi = ref('TRY')
  const yukleniyor = ref(false)
  const hata = ref(null)
  const sonGuncelleme = ref(null)

  const tercih = ref(null)
  const tercihYukleniyor = ref(false)
  const tercihKaydediliyor = ref(false)
  const tercihHata = ref(null)
  /** Görünür bölümler, kullanıcının sırasıyla. */
  const gorunurBolumler = ref([...KOKPIT_BOLUMLERI])

  const hataMesaji = (err) => (err?.message ? String(err.message) : 'Bilinmeyen hata')

  // Son işlem akışı: `GET /api/dashboard/akis` (tek istek, limit ile).
  // Kokpit yanıtından bağımsızdır; hata olsa bile sayfanın geri kalanı çizilir.
  const akis = ref([])
  const akisYukleniyor = ref(false)
  const akisHata = ref(null)

  const akisYukle = async (limit = 20) => {
    const adet = Math.max(1, Math.min(Number(limit) || 20, 50))
    akisYukleniyor.value = true
    akisHata.value = null
    try {
      const response = await dashboardAPI.akis({ limit: adet })
      akis.value = Array.isArray(response.data) ? response.data.slice(0, adet) : []
      return akis.value
    } catch (err) {
      akisHata.value = hataMesaji(err)
      akis.value = []
      console.error('Islem akisi yuklenemedi:', err)
      return []
    } finally {
      akisYukleniyor.value = false
    }
  }

  // Bekleyen işler: `/api/dashboard/gorevler` (izin, masraf, satın alma,
  // sipariş, vadesi geçen, kritik stok, bekleyen teslimat).
  const gorevler = ref([])
  const gorevlerYukleniyor = ref(false)
  const gorevlerHata = ref(null)

  const gorevlerYukle = async () => {
    gorevlerYukleniyor.value = true
    gorevlerHata.value = null
    try {
      const response = await dashboardAPI.gorevler()
      gorevler.value = Array.isArray(response.data) ? response.data : []
      return gorevler.value
    } catch (err) {
      gorevlerHata.value = hataMesaji(err)
      gorevler.value = []
      console.error('Bekleyen gorevler yuklenemedi:', err)
      return []
    } finally {
      gorevlerYukleniyor.value = false
    }
  }

  // Genişletilmiş grafik verileri: `GET /api/dashboard/grafikler` (kategori
  // satışları, aylık gelir/gider, en çok satanlar...). Ana ekranda görünür
  // olunca lazy yüklenir; hata diğer bölümleri etkilemez.
  const grafikler = ref(null)
  const grafiklerYukleniyor = ref(false)
  const grafiklerHata = ref(null)
  // Donem degisiminde ust uste binen isteklerde eski yanitin yeni veriyi
  // ezmesini onler; yalniz son istek sonucu yazilir.
  let grafikIsteSira = 0

  const grafiklerYukle = async (donemKodu = donem.value) => {
    const sira = ++grafikIsteSira
    grafiklerYukleniyor.value = true
    grafiklerHata.value = null
    try {
      const response = await dashboardAPI.grafikler({ donem: donemKodu })
      if (sira !== grafikIsteSira) return grafikler.value
      grafikler.value = response?.data || null
      return grafikler.value
    } catch (err) {
      if (sira !== grafikIsteSira) return null
      grafiklerHata.value = hataMesaji(err)
      console.error('Dashboard grafikleri yuklenemedi:', err)
      return null
    } finally {
      if (sira === grafikIsteSira) grafiklerYukleniyor.value = false
    }
  }

  const gecerliBolumler = (liste) =>
    Array.isArray(liste) ? liste.filter((anahtar, index) =>
      KOKPIT_BOLUMLERI.includes(anahtar) && liste.indexOf(anahtar) === index) : []

  const getKokpit = async (kod = donem.value, { arkaPlan = false } = {}) => {
    const anahtarKod = kod || donem.value
    // Ilk açılışta onceki oturumun ayni kullanici/sirket/donem ozetini aninda
    // goster; arka planda taze veri cekilip sessizce gunceller.
    if (!kokpit.value && !arkaPlan) {
      const anlik = snapshotOku(anahtarKod)
      if (anlik) {
        kokpit.value = anlik
        if (Array.isArray(anlik.gorevler)) gorevler.value = anlik.gorevler
      }
    }
    if (!arkaPlan) {
      yukleniyor.value = true
      hata.value = null
    }
    try {
      const response = await dashboardAPI.kokpit({ donem: kod })
      kokpit.value = response.data || null
      // /kokpit yanıtı gorevleri de taşır (backend'de aynı hesaplama zaten
      // kritik durum için yapılıyor); ikinci /dashboard/gorevler isteğine gerek kalmasın.
      if (Array.isArray(kokpit.value?.gorevler)) gorevler.value = kokpit.value.gorevler
      sonGuncelleme.value = new Date()
      if (kokpit.value) snapshotYaz(anahtarKod, kokpit.value)
      return kokpit.value
    } catch (err) {
      hata.value = hataMesaji(err)
      // Hata durumunda son basarili veri (veya snapshot) korunur; ekran bosalmaz.
      console.error('Kokpit verileri yuklenemedi:', err)
      return null
    } finally {
      if (!arkaPlan) yukleniyor.value = false
    }
  }

  const donemDegistir = async (kod) => {
    donem.value = kod || 'BU_AY'
    // Grafikler daha once yuklendiyse (veya yukleniyorsa) yeni donemle tazelenir.
    // Onceki veri hemen temizlenir: yeni donem yuklenirken iskelet, hata olursa
    // hata durumu gorunur; baska donemin verisi yeni etiketle gosterilmez.
    // Kokpit ve grafik istekleri paralel gider.
    let grafikIstegi = Promise.resolve()
    if (grafikler.value !== null || grafiklerYukleniyor.value) {
      grafikler.value = null
      grafikIstegi = grafiklerYukle(donem.value)
    }
    const [sonuc] = await Promise.all([getKokpit(donem.value), grafikIstegi])
    return sonuc
  }

  const paraBirimiDegistir = (kod) => {
    paraBirimi.value = kod || 'TRY'
  }

  /** Kayıtlı düzeni yükler; kayıt yoksa küratörlü varsayılana döner. */
  const tercihYukle = async () => {
    tercihYukleniyor.value = true
    tercihHata.value = null
    try {
      const response = await dashboardAPI.tercihGetir()
      tercih.value = response.data || null
      const duzen = tercih.value?.duzen
      const kayitli = gecerliBolumler(duzen?.bolumSirasi ?? duzen?.gorunurBolumler)
      gorunurBolumler.value = kayitli.length > 0 ? kayitli : [...KOKPIT_BOLUMLERI]
      return tercih.value
    } catch (err) {
      tercihHata.value = hataMesaji(err)
      console.error('Kokpit tercihi okunamadi:', err)
      return null
    } finally {
      tercihYukleniyor.value = false
    }
  }

  const tercihKaydet = async (duzen) => {
    const kayit = duzen || {
      bolumSirasi: [...gorunurBolumler.value],
      gorunurBolumler: [...gorunurBolumler.value]
    }
    tercihKaydediliyor.value = true
    tercihHata.value = null
    try {
      const response = await dashboardAPI.tercihKaydet({ duzen: kayit })
      tercih.value = response.data || { duzen: kayit }
      return tercih.value
    } catch (err) {
      tercihHata.value = hataMesaji(err)
      console.error('Kokpit tercihi kaydedilemedi:', err)
      throw err
    } finally {
      tercihKaydediliyor.value = false
    }
  }

  const bolumSirala = (sira) => {
    const gecerli = gecerliBolumler(sira)
    if (gecerli.length > 0) {
      gorunurBolumler.value = gecerli
    }
    return [...gorunurBolumler.value]
  }

  const bolumGorunurlukDegistir = (anahtar, gorunur) => {
    if (!KOKPIT_BOLUMLERI.includes(anahtar)) {
      return [...gorunurBolumler.value]
    }
    const mevcut = gorunurBolumler.value
    if (gorunur) {
      if (!mevcut.includes(anahtar)) {
        gorunurBolumler.value = [...mevcut, anahtar]
      }
    } else if (mevcut.includes(anahtar) && mevcut.length > 1) {
      // En az bir bölüm görünür kalmalı.
      gorunurBolumler.value = mevcut.filter((anahtarDegeri) => anahtarDegeri !== anahtar)
    }
    return [...gorunurBolumler.value]
  }

  const tercihiSifirla = async () => {
    gorunurBolumler.value = [...KOKPIT_BOLUMLERI]
    return tercihKaydet({
      bolumSirasi: [...KOKPIT_BOLUMLERI],
      gorunurBolumler: [...KOKPIT_BOLUMLERI]
    })
  }

  return {
    kokpit,
    donem,
    paraBirimi,
    yukleniyor,
    hata,
    sonGuncelleme,
    tercih,
    tercihYukleniyor,
    tercihKaydediliyor,
    tercihHata,
    gorunurBolumler,
    akis,
    akisYukleniyor,
    akisHata,
    akisYukle,
    gorevler,
    gorevlerYukleniyor,
    gorevlerHata,
    gorevlerYukle,
    grafikler,
    grafiklerYukleniyor,
    grafiklerHata,
    grafiklerYukle,
    getKokpit,
    donemDegistir,
    paraBirimiDegistir,
    tercihYukle,
    tercihKaydet,
    bolumSirala,
    bolumGorunurlukDegistir,
    tercihiSifirla
  }
})
