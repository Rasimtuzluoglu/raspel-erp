import { computed, onBeforeUnmount, ref, watch } from 'vue'

const testOrtami = typeof import.meta !== 'undefined' && import.meta.env?.MODE === 'test'

const hareketAzaltmaAcik = () =>
  typeof window !== 'undefined' &&
  typeof window.matchMedia === 'function' &&
  window.matchMedia('(prefers-reduced-motion: reduce)').matches

/**
 * Sayisal bir kaynagi (ref/computed/getter) hedef degere yumusakca sayar.
 *
 * - Varsayilan sure 500 ms, easeOutCubic.
 * - `prefers-reduced-motion` veya test ortaminda aninda hedefe gider.
 * - `aninda` acikca verilirse o kullanilir (false: testte bile animasyon).
 * - Kaynak degisince mevcut gorunen degerden yeni hedefe akar.
 * - `sadeceIlkAnimasyon: true` ise yalnizca ilk sayisal hedef animasyonla
 *   yazilir; sonraki guncellemeler (canli yenileme) aninda deger gosterir.
 * - null/undefined/sayisal olmayan degerde `gorunen` null kalir.
 */
export function useSayacSayi(kaynak, { sure = 500, aninda = null, sadeceIlkAnimasyon = false } = {}) {
  const gorunen = ref(null)
  let rafId = null
  let baslangicZamani = null
  let baslangicDeger = 0
  let hedefDeger = null
  let ilkHedefUygulandi = false

  const durdur = () => {
    if (rafId !== null && typeof window !== 'undefined' && typeof window.cancelAnimationFrame === 'function') {
      window.cancelAnimationFrame(rafId)
    }
    rafId = null
    baslangicZamani = null
  }

  const ayarla = (deger) => {
    durdur()
    if (deger === null || deger === undefined || deger === '') {
      gorunen.value = null
      hedefDeger = null
      return
    }
    const hedef = Number(deger)
    if (!Number.isFinite(hedef)) {
      gorunen.value = null
      hedefDeger = null
      return
    }
    hedefDeger = hedef
    const ilkAnimasyon = !sadeceIlkAnimasyon || !ilkHedefUygulandi
    ilkHedefUygulandi = true
    // sadeceIlkAnimasyon sonraki guncellemelerde aninda gecisi garanti eder.
    const anlik = !ilkAnimasyon || (aninda !== null ? aninda : (testOrtami || hareketAzaltmaAcik()))
    const rafVar = typeof window !== 'undefined' && typeof window.requestAnimationFrame === 'function'
    if (anlik || sure <= 0 || !rafVar) {
      gorunen.value = hedef
      return
    }
    baslangicDeger = gorunen.value !== null && Number.isFinite(gorunen.value) ? gorunen.value : 0
    gorunen.value = baslangicDeger
    baslangicZamani = null
    const adim = (zaman) => {
      if (baslangicZamani === null) baslangicZamani = zaman
      const oran = Math.min(1, Math.max(0, (zaman - baslangicZamani) / sure))
      const yumusak = 1 - Math.pow(1 - oran, 3)
      if (oran >= 1) {
        gorunen.value = hedefDeger
        rafId = null
        return
      }
      gorunen.value = baslangicDeger + (hedefDeger - baslangicDeger) * yumusak
      rafId = window.requestAnimationFrame(adim)
    }
    rafId = window.requestAnimationFrame(adim)
  }

  watch(kaynak, (yeni) => ayarla(yeni), { immediate: true })
  onBeforeUnmount(durdur)

  return { gorunen }
}

/**
 * Eski KpiKart API'siyle geriye uyumlu sarmalayici: `hedef` ref/computed/sayi
 * kabul eder, `gosterilen` adiyla ayni sayaci dondurur.
 */
export function useSayac(hedef, { sure = 800, aninda = null, sadeceIlkAnimasyon = false } = {}) {
  const kaynak = computed(() => {
    const ham = hedef && typeof hedef === 'object' && 'value' in hedef ? hedef.value : hedef
    return ham
  })
  const { gorunen } = useSayacSayi(kaynak, { sure, aninda, sadeceIlkAnimasyon })
  return { gosterilen: gorunen }
}
