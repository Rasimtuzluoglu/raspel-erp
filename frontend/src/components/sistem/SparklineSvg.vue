<template>
  <div
    class="sm-sparkline"
    role="img"
    :aria-label="etiket"
  >
    <svg
      v-if="noktalar"
      viewBox="0 0 100 32"
      preserveAspectRatio="none"
      aria-hidden="true"
    >
      <polyline
        :points="noktalar"
        fill="none"
        stroke="var(--accent)"
        stroke-width="1.5"
        vector-effect="non-scaling-stroke"
        stroke-linejoin="round"
        stroke-linecap="round"
      />
    </svg>
    <span
      v-else
      class="sm-sparkline-bos"
    >-</span>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  veriler: { type: Array, default: () => [] },
  etiket: { type: String, default: '' }
})

const noktalar = computed(() => {
  const sayilar = (props.veriler || []).map((v) => Number(v)).filter((v) => Number.isFinite(v))
  if (sayilar.length < 2) return ''
  const enKucuk = Math.min(...sayilar)
  const enBuyuk = Math.max(...sayilar)
  const aralik = enBuyuk - enKucuk || 1
  return sayilar
    .map((v, i) => {
      const x = (i / (sayilar.length - 1)) * 100
      const y = 30 - ((v - enKucuk) / aralik) * 28
      return `${x.toFixed(1)},${y.toFixed(1)}`
    })
    .join(' ')
})
</script>
