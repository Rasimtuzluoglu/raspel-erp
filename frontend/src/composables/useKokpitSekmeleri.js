import { computed, nextTick, ref, watch } from 'vue'
import { KOKPIT_BOLUMLERI } from '../stores/kokpitStore.js'

const BOLUM_ETIKET_ANAHTARLARI = {
  nakit: 'dashboard.kokpitNakitBaslik',
  alacakVerecek: 'dashboard.kokpitAlacakVerecekBaslik',
  karMarj: 'dashboard.kokpitKarMarjBaslik',
  faturaSiparis: 'dashboard.kokpitFaturaSiparisBaslik'
}

/**
 * Kokpit "Detaylı analiz" sekmelerinin durumu: görünür bölüm sırası, aktif
 * sekme, etiket çözümü, klavye gezinmesi (ok/Home/End) ve özelleştirme listesi.
 *
 * `kokpit` bir computed/ref (kokpit yanıtı) olmalıdır; yetkisiz rolde
 * `karMarj === null` geldiğinde sekme hiç oluşturulmaz.
 */
export function useKokpitSekmeleri({ kokpitStore, kokpit, t }) {
  const aktifBolum = ref('nakit')

  const gorunurBolumler = computed(() => {
    const liste = Array.isArray(kokpitStore.gorunurBolumler) ? kokpitStore.gorunurBolumler : []
    // Yetkisiz rollerde kâr/marj bölümü hiç gösterilmez.
    if (kokpit.value && kokpit.value.karMarj === null) {
      const gorunen = liste.filter((anahtar) => anahtar !== 'karMarj')
      return gorunen.length > 0 ? gorunen : ['nakit']
    }
    return liste
  })

  // Açık sekme gizlenirse (özelleştirme / rol değişimi) ilk görünür sekmeye dön.
  watch(
    gorunurBolumler,
    (liste) => {
      if (!Array.isArray(liste) || liste.length === 0) return
      if (!liste.includes(aktifBolum.value)) aktifBolum.value = liste[0]
    },
    { immediate: true }
  )

  const bolumEtiketi = (anahtar) => {
    const cozumleme = BOLUM_ETIKET_ANAHTARLARI[anahtar]
    return cozumleme ? t(cozumleme) : anahtar
  }

  const sekmeKlavye = (olay, anahtar) => {
    const liste = gorunurBolumler.value
    const index = liste.indexOf(anahtar)
    if (index < 0) return
    let hedefIndex = null
    if (olay.key === 'ArrowRight') hedefIndex = (index + 1) % liste.length
    else if (olay.key === 'ArrowLeft') hedefIndex = (index - 1 + liste.length) % liste.length
    else if (olay.key === 'Home') hedefIndex = 0
    else if (olay.key === 'End') hedefIndex = liste.length - 1
    if (hedefIndex === null) return
    olay.preventDefault()
    const hedef = liste[hedefIndex]
    aktifBolum.value = hedef
    nextTick(() => {
      const dugum = document.getElementById(`kokpit-sekme-${hedef}`)
      if (dugum && typeof dugum.focus === 'function') dugum.focus()
    })
  }

  const ozellestirmeBolumleri = computed(() => {
    if (kokpit.value && kokpit.value.karMarj === null) {
      return KOKPIT_BOLUMLERI.filter((anahtar) => anahtar !== 'karMarj')
    }
    return KOKPIT_BOLUMLERI
  })

  return { aktifBolum, gorunurBolumler, bolumEtiketi, sekmeKlavye, ozellestirmeBolumleri }
}
