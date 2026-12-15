import { onBeforeUnmount, ref, watch } from 'vue'

const testOrtami = typeof import.meta !== 'undefined' && import.meta.env?.MODE === 'test'

const hareketAzaltmaAcik = () => (
  typeof window !== 'undefined' &&
  typeof window.matchMedia === 'function' &&
  window.matchMedia('(prefers-reduced-motion: reduce)').matches
)

/**
 * KPI / hero sayıları için yumuşak sayı sayma (count-up).
 *
 * - Varsayılan süre 500 ms, easeOutCubic.
 * - `prefers-reduced-motion` veya test ortamında anında hedef değere gider
 *   (deterministik testler).
 * - `aninda` seçeneği açıkça verilirse o kullanılır.
 * - Kaynak değişince mevcut görünen değerden yeni hedefe akar.
 */
export function useSayacSayi(kaynak, { sure = 500, aninda = null } = {}) {
  const gorunen = ref(null)
  let rafId = null
  let baslangicZamani = null
  let baslangicDeger = 0
  let hedefDeger = null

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
    const anlik = aninda !== null ? aninda : (testOrtami || hareketAzaltmaAcik())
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
