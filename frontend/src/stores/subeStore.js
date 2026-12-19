import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { subeAPI } from '../api/index.js'
import { useAuthStore } from './authStore.js'
import { subeBasligiAyarla } from '../api/subeBaglami.js'

/**
 * Sube kapsami store'u.
 *
 * - ADMIN veya kullanici-sube uyeligi olmayan kullanicilar "Tum Subeler" (X-Sube-Id yok)
 *   veya tek bir sube secebilir.
 * - Acik uyeligi olan kullanicilar yalniz atanmis subeler arasindan secer; secim yoksa
 *   varsayilan sube (yoksa ilk yetkili sube) kullanilir.
 * - Secim localStorage'da sirket + kullanici bazinda saklanir; kullanici/sirket
 *   degisince anahtar degisir ve secim otomatik sifirlanir.
 */
export const useSubeStore = defineStore('sube', () => {
  const subeler = ref([])
  const aktifSubeId = ref(null)
  const tumSubeler = ref(true)
  const yuklendi = ref(false)
  const yukleniyor = ref(false)
  /** Sube degisim sayaci: listeler/raporlar bu degisimde yenilenir. */
  const surum = ref(0)

  let yuklemeIstegi = null
  let yuklenenAnahtar = ''

  const depolamaAnahtari = () => {
    const auth = useAuthStore()
    const sirket = auth.sirketId ?? 'yok'
    const kullanici = auth.kullanici?.id ?? 'anonim'
    return `raspel_erp_sube_${sirket}_${kullanici}`
  }

  const erisilebilirSubeler = computed(() => subeler.value)

  const aktifSube = computed(() =>
    aktifSubeId.value == null
      ? null
      : subeler.value.find((s) => s.id === aktifSubeId.value) || null
  )

  /**
   * "Tum Subeler" modu: ADMIN veya uyeligi olmayan (legacy sirket geneli) kullanici.
   * Uyeligi olan kullanici icin false; her zaman bir sube secili kalir.
   */
  const tumSubelerGorunur = computed(() => {
    const auth = useAuthStore()
    if (!auth.isLoggedIn) return false
    const k = auth.kullanici || {}
    if (k.role === 'ADMIN') return true
    if (k.tumSubeler === true) return true
    if (k.tumSubeler === false) return false
    if (Array.isArray(k.subeIds) && k.subeIds.length > 0) return false
    return true
  })

  const seciciGorunur = computed(() => {
    const auth = useAuthStore()
    if (!auth.isLoggedIn || !yuklendi.value) return false
    if (subeler.value.length === 0) return false
    if (subeler.value.length > 1) return true
    return auth.isAdmin === true && tumSubelerGorunur.value
  })

  const aktifSubeBasligi = computed(() => {
    if (!yuklendi.value) return null
    if (tumSubeler.value) return null
    if (aktifSubeId.value != null) return String(aktifSubeId.value)
    const ilk = subeler.value[0]?.id
    return ilk != null ? String(ilk) : null
  })

  function kaydet() {
    try {
      localStorage.setItem(depolamaAnahtari(), JSON.stringify({
        subeId: aktifSubeId.value,
        tumu: tumSubeler.value
      }))
    } catch {
      /* depolama kapali: secim yalniz bu oturumda gecerli */
    }
  }

  function kayitOku() {
    try {
      const ham = localStorage.getItem(depolamaAnahtari())
      if (!ham) return null
      const veri = JSON.parse(ham)
      return veri && typeof veri === 'object' ? veri : null
    } catch {
      return null
    }
  }

  function basligiUygula() {
    subeBasligiAyarla(aktifSubeBasligi.value)
  }

  function subeSifirla() {
    subeler.value = []
    aktifSubeId.value = null
    tumSubeler.value = true
    yuklendi.value = false
    yukleniyor.value = false
    yuklenenAnahtar = ''
    yuklemeIstegi = null
    subeBasligiAyarla(null)
  }

  /**
   * Erisilebilir subeleri sunucudan yukler ve kayitli secimi uygular.
   * Ayni oturum icin tekrar cagrildiginda ayni Promise'i dondurur.
   */
  const subeYukle = ({ zorla = false } = {}) => {
    const auth = useAuthStore()
    if (!auth.isLoggedIn) {
      subeSifirla()
      return Promise.resolve([])
    }
    const anahtar = depolamaAnahtari()
    if (!zorla && yuklendi.value && yuklenenAnahtar === anahtar) return Promise.resolve(subeler.value)
    if (!zorla && yuklemeIstegi && yuklemeIstegi.anahtar === anahtar) return yuklemeIstegi.soz

    const istekAnahtar = anahtar
    const istek = { anahtar, soz: null }
    yuklemeIstegi = istek
    yukleniyor.value = true
    const soz = (async () => {
      try {
        const r = await subeAPI.getAktif({ meta: { sessiz: true } })
        // Yanit geldiginde oturum/sirket degismisse eski yaniti yazma.
        if (depolamaAnahtari() !== istekAnahtar) return subeler.value
        const liste = (Array.isArray(r?.data) ? r.data : [])
          .filter((s) => s && s.id != null && s.aktif !== false)
          .map((s) => ({ id: Number(s.id), ad: s.ad || '', aktif: s.aktif !== false }))
        subeler.value = liste
        const kisitli = Array.isArray(auth.kullanici?.subeIds) && auth.kullanici.subeIds.length > 0
          && auth.kullanici?.role !== 'ADMIN'
        const kayit = kayitOku()
        const kayitliId = kayit?.subeId != null ? Number(kayit.subeId) : null
        const kayitliSube = kayitliId != null && liste.some((s) => s.id === kayitliId) ? kayitliId : null
        if (kisitli) {
          const varsayilanId = auth.kullanici?.varsayilanSubeId != null
            ? Number(auth.kullanici.varsayilanSubeId)
            : null
          const varsayilan = varsayilanId != null && liste.some((s) => s.id === varsayilanId)
            ? varsayilanId
            : null
          aktifSubeId.value = kayitliSube ?? varsayilan ?? liste[0]?.id ?? null
          tumSubeler.value = false
        } else if (kayit && kayit.tumu === false && kayitliSube != null) {
          aktifSubeId.value = kayitliSube
          tumSubeler.value = false
        } else {
          aktifSubeId.value = null
          tumSubeler.value = true
        }
        yuklenenAnahtar = istekAnahtar
        yuklendi.value = true
        basligiUygula()
        return subeler.value
      } catch {
        // Sube listesi alinamazsa mevcut oturum akisini bozma: varsayilan sirket geneli.
        if (depolamaAnahtari() === istekAnahtar) {
          subeler.value = []
          aktifSubeId.value = null
          tumSubeler.value = true
          yuklenenAnahtar = istekAnahtar
          yuklendi.value = false
          subeBasligiAyarla(null)
        }
        return subeler.value
      } finally {
        if (yuklemeIstegi === istek) {
          yuklemeIstegi = null
          yukleniyor.value = false
        }
      }
    })()
    istek.soz = soz
    return soz
  }

  /** 'TUMU' veya sube id'si ile secim yapar; erisilemeyen hedefi yoksayar. */
  const subeDegistir = (hedef) => {
    if (hedef === 'TUMU' || hedef === null || hedef === undefined) {
      if (!tumSubelerGorunur.value) return false
      tumSubeler.value = true
      aktifSubeId.value = null
    } else {
      const id = Number(hedef)
      const bulunan = subeler.value.find((s) => s.id === id)
      if (!bulunan) return false
      aktifSubeId.value = id
      tumSubeler.value = false
    }
    kaydet()
    basligiUygula()
    surum.value += 1
    return true
  }

  return {
    subeler,
    aktifSubeId,
    tumSubeler,
    yuklendi,
    yukleniyor,
    surum,
    erisilebilirSubeler,
    aktifSube,
    tumSubelerGorunur,
    seciciGorunur,
    aktifSubeBasligi,
    subeYukle,
    subeDegistir,
    subeSifirla
  }
})
