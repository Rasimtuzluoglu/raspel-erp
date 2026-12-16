import { computed } from 'vue'
import { useTheme } from './useTheme.js'
import { temaGrafikPaleti } from '../utils/grafikRenkleri.js'

/**
 * Grafik (Chart.js) renklerini uygulama temasından (CSS değişkenleri) türetir.
 * Açık/koyu tema değişince grafik eksen/lejant/ızgara renkleri de uyum sağlar.
 */
function cssDegisken(ad, varsayilan) {
  if (typeof document === 'undefined') return varsayilan
  const v = getComputedStyle(document.documentElement).getPropertyValue(ad)
  return (v && v.trim()) || varsayilan
}

export function useChartTema() {
  const { isDark, accentColor } = useTheme()

  const palet = computed(() => {
    // isDark'a bağımlılık: tema değişince yeniden hesaplanır
    void isDark.value
    return {
      metin: cssDegisken('--text-secondary', '#94a3b8'),
      izgara: cssDegisken('--border', 'rgba(148, 163, 184, 0.2)'),
      vurgu: accentColor.value || '#10b981'
    }
  })

  const lejant = () => ({
    position: 'bottom',
    labels: { color: palet.value.metin, usePointStyle: true, boxWidth: 8, padding: 14 }
  })

  // Rapor grafikleri icin CSS degiskenlerinden turetilmis tam palet.
  // isDark'a bagimlidir: tema degisince seri/durum renkleri yeniden okunur.
  const tema = computed(() => {
    void isDark.value
    return temaGrafikPaleti()
  })
  const renkler = computed(() => tema.value.renkler)
  const seri = computed(() => tema.value.seri)
  const durumRenkleri = computed(() => tema.value.durum)

  return { palet, lejant, renkler, seri, durumRenkleri }
}
