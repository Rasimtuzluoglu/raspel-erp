<template>
  <div
    class="gauge-halka"
    :data-test="dataTest"
  >
    <div
      class="gauge-gorsel"
      role="img"
      :aria-label="ozetEtiket"
    >
      <svg
        viewBox="0 0 120 120"
        aria-hidden="true"
        focusable="false"
      >
        <circle
          class="gauge-iz"
          cx="60"
          cy="60"
          :r="YARICAP"
          fill="none"
          stroke-width="12"
        />
        <circle
          class="gauge-dolgu"
          :class="`gauge-ton--${ton}`"
          cx="60"
          cy="60"
          :r="YARICAP"
          fill="none"
          stroke-width="12"
          stroke-linecap="round"
          :stroke-dasharray="CEVRE.toFixed(2)"
          :stroke-dashoffset="offset.toFixed(2)"
          :style="dolguStili"
          transform="rotate(-90 60 60)"
        />
      </svg>
      <div
        class="gauge-merkez"
        aria-hidden="true"
      >
        <strong class="gauge-merkez-deger">{{ yuzdeMetni }}</strong>
        <span
          v-if="etiket"
          class="gauge-merkez-etiket"
        >{{ etiket }}</span>
      </div>
    </div>

    <p
      v-if="degerMetni || hedefMetni"
      class="gauge-alt"
    >
      <strong v-if="degerMetni">{{ degerMetni }}</strong>
      <span v-if="hedefMetni">{{ hedefMetni }}</span>
    </p>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  yuzde: { type: [Number, String], default: 0 },
  etiket: { type: String, default: '' },
  degerMetni: { type: String, default: '' },
  hedefMetni: { type: String, default: '' },
  ton: {
    type: String,
    default: 'vurgu',
    validator: (deger) => ['vurgu', 'bilgi', 'olumlu', 'kritik'].includes(deger)
  },
  dataTest: { type: String, default: 'gauge-halka' }
})

const YARICAP = 46
const CEVRE = 2 * Math.PI * YARICAP

const oran = computed(() => {
  const sayi = Number(props.yuzde)
  if (!Number.isFinite(sayi)) return 0
  return Math.min(100, Math.max(0, sayi))
})

const offset = computed(() => CEVRE * (1 - oran.value / 100))

const dolguStili = computed(() => ({
  '--gauge-cevre': CEVRE.toFixed(2),
  '--gauge-offset': offset.value.toFixed(2)
}))

const yuzdeMetni = computed(() => (
  `%${oran.value.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}`
))

const ozetEtiket = computed(() => {
  const parcalar = []
  if (props.etiket) parcalar.push(props.etiket)
  parcalar.push(yuzdeMetni.value)
  if (props.degerMetni) parcalar.push(props.degerMetni)
  if (props.hedefMetni) parcalar.push(props.hedefMetni)
  return parcalar.join(', ')
})
</script>

<style scoped>
.gauge-halka {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
}
.gauge-gorsel {
  position: relative;
  width: 112px;
  max-width: 100%;
  aspect-ratio: 1;
}
.gauge-gorsel svg {
  display: block;
  width: 100%;
  height: 100%;
}
.gauge-iz {
  stroke: var(--bg-muted);
}
.gauge-dolgu {
  stroke: var(--gauge-renk, var(--accent));
  stroke-dashoffset: var(--gauge-offset, 0);
  animation: gauge-dolum 560ms var(--ease-emphasized) both;
}
.gauge-ton--vurgu {
  --gauge-renk: var(--chart-1, var(--accent));
}
.gauge-ton--bilgi {
  --gauge-renk: var(--chart-3, var(--info));
}
.gauge-ton--olumlu {
  --gauge-renk: var(--chart-5, var(--success));
}
.gauge-ton--kritik {
  --gauge-renk: var(--chart-6, var(--danger));
}
.gauge-merkez {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
  padding: 20px;
  text-align: center;
  pointer-events: none;
}
.gauge-merkez-deger {
  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
  line-height: 1.1;
  letter-spacing: var(--tracking-title, -0.02em);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.gauge-merkez-etiket {
  overflow: hidden;
  max-width: 100%;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-2xs);
  color: var(--text-muted);
}
.gauge-alt {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1px;
  margin: 0;
  text-align: center;
  font-size: var(--font-2xs);
  color: var(--text-muted);
}
.gauge-alt strong {
  font-weight: 600;
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
@keyframes gauge-dolum {
  from {
    stroke-dashoffset: var(--gauge-cevre, 0);
  }
  to {
    stroke-dashoffset: var(--gauge-offset, 0);
  }
}
@media (prefers-reduced-motion: reduce) {
  .gauge-dolgu {
    animation: none;
    stroke-dashoffset: var(--gauge-offset, 0);
  }
}
</style>
