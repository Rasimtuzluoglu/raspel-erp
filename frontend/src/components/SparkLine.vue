<template>
  <div
    class="sparkline"
    :style="{ height: `${yukseklik}px` }"
  >
    <Line
      :data="veri"
      :options="secenekler"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Line } from 'vue-chartjs'
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Filler
} from 'chart.js'

ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement, Filler)

const props = defineProps({
  veriler: { type: Array, default: () => [] },
  renk: { type: String, default: '#3b82f6' },
  yukseklik: { type: Number, default: 36 }
})

// Chart.js canvas'i CSS degiskenini cozemez; `renk` prop'u token
// (`var(--blue-500)`) olarak gelebildigi icin gercek renk degerine cevir.
const cozulenRenk = computed(() => {
  const ham = props.renk || ''
  const eslesme = ham.match(/^var\(\s*(--[\w-]+)/)
  if (eslesme && typeof document !== 'undefined' && typeof getComputedStyle === 'function') {
    const deger = getComputedStyle(document.documentElement).getPropertyValue(eslesme[1]).trim()
    if (deger) return deger
  }
  return ham
})

// Saydam dolgu: hex renkte alfa soneki, rgb()'de rgba()'ya cevir.
const saydamRenk = (renk) => {
  if (/^#[0-9a-fA-F]{6}$/.test(renk)) return `${renk}26`
  if (/^#[0-9a-fA-F]{3}$/.test(renk)) {
    return `#${renk[1]}${renk[1]}${renk[2]}${renk[2]}${renk[3]}${renk[3]}26`
  }
  const rgb = renk.match(/^rgba?\(\s*([0-9.]+)[,\s]+([0-9.]+)[,\s]+([0-9.]+)/)
  if (rgb) return `rgba(${rgb[1]}, ${rgb[2]}, ${rgb[3]}, 0.15)`
  return renk
}

const veri = computed(() => ({
  labels: props.veriler.map((_, i) => i),
  datasets: [
    {
      data: props.veriler,
      borderColor: cozulenRenk.value,
      backgroundColor: saydamRenk(cozulenRenk.value),
      borderWidth: 2,
      fill: true,
      tension: 0.4,
      pointRadius: 0,
      pointHoverRadius: 0
    }
  ]
}))

const secenekler = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: { legend: { display: false }, tooltip: { enabled: false } },
  scales: { x: { display: false }, y: { display: false } },
  animation: { duration: 400 },
  elements: { line: { borderCapStyle: 'round' } }
}
</script>

<style scoped>
.sparkline {
  width: 100%;
  min-width: 0;
}
</style>
