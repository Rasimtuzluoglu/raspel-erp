<template>
  <div
    class="yaslanma-kovalari"
    data-test="yaslanma-kovalari"
  >
    <div
      v-if="kovalar.length === 0"
      class="kova-bos"
      data-test="kova-bos"
    >
      <i
        class="pi pi-chart-bar"
        aria-hidden="true"
      />
      <span>{{ bosMetin || '—' }}</span>
    </div>

    <div
      v-else
      class="kovalar-liste"
      role="group"
      :aria-label="barEtiketi"
    >
      <button
        v-for="kova in kovalar"
        :key="kova.anahtar"
        type="button"
        class="kova-satir"
        :class="{ 'kova-satir--sifir': tutar(kova) === 0 }"
        :data-test="`yaslanma-kova-${kova.anahtar}`"
        @click="emit('kova-sec', kova)"
      >
        <span class="kova-cip-ust">
          <span
            class="kova-cip-nokta"
            :class="kovaRengi(kova.anahtar)"
            aria-hidden="true"
          />
          <span class="kova-cip-etiket">{{ kova.etiket }}</span>
        </span>
        <span
          class="kovalar-bar"
          aria-hidden="true"
        >
          <span
            class="kovalar-bar-segment"
            :class="[kovaRengi(kova.anahtar), { 'kovalar-bar-segment--sifir': tutar(kova) === 0 }]"
            :style="{ width: `${oran(kova)}%` }"
          />
        </span>
        <strong class="kova-cip-tutar gizli-veri">{{ formatPara(tutar(kova), paraBirimi) }}</strong>
        <span
          v-if="kova.adet !== null && kova.adet !== undefined"
          class="kova-cip-adet"
        >{{ kova.adet }} {{ adetEtiketi }}</span>
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { formatPara } from '../../../utils/format.js'

const props = defineProps({
  kovalar: { type: Array, default: () => [] },
  paraBirimi: { type: String, default: 'TRY' },
  bosMetin: { type: String, default: '' },
  adetEtiketi: { type: String, default: 'adet' }
})

const emit = defineEmits(['kova-sec'])

const tutar = (kova) => {
  const sayi = Number(kova?.tutar)
  return Number.isFinite(sayi) ? sayi : 0
}

/** Çubuk ölçeği: en büyük kovaya göre oran (yatay bar uzunluğu). */
const enBuyuk = computed(() =>
  props.kovalar.reduce((maks, kova) => Math.max(maks, Math.abs(tutar(kova))), 0)
)

const oran = (kova) => {
  if (enBuyuk.value <= 0) return 0
  return (Math.abs(tutar(kova)) / enBuyuk.value) * 100
}

const kovaRengi = (anahtar) => {
  switch (anahtar) {
    case 'GUN_90_PLUS':
      return 'kova-renk--kritik-koyu'
    case 'GUN_61_90':
      return 'kova-renk--kritik'
    case 'GUN_31_60':
      return 'kova-renk--uyari'
    case 'GUN_0_30':
      return 'kova-renk--bilgi'
    default:
      return 'kova-renk--olumlu'
  }
}

const barEtiketi = computed(() =>
  props.kovalar
    .map((kova) => `${kova.etiket}: ${formatPara(tutar(kova), props.paraBirimi)}`)
    .join(', ')
)
</script>

<style scoped>
.yaslanma-kovalari {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.kovalar-liste {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.kova-satir {
  display: grid;
  grid-template-columns: minmax(96px, 1.1fr) minmax(72px, 2.2fr) minmax(88px, auto) auto;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  min-width: 0;
  padding: 6px 8px;
  border: 0;
  border-bottom: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-standard);
}
.kovalar-liste .kova-satir:last-child {
  border-bottom: 0;
}
.kova-satir:hover,
.kova-satir:focus-visible {
  background: var(--bg-muted);
}
.kova-satir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.kova-satir--sifir {
  opacity: 0.55;
}
.kova-cip-ust {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.kova-cip-nokta {
  flex-shrink: 0;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent);
}
.kova-cip-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.kovalar-bar {
  position: relative;
  display: block;
  width: 100%;
  height: 8px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-secondary);
}
.kovalar-bar-segment {
  display: block;
  height: 100%;
  min-width: 2px;
  border-radius: var(--radius-pill);
  transition: width var(--dur-base) var(--ease-standard);
}
.kovalar-bar-segment--sifir {
  min-width: 0;
}
.kova-cip-tutar {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: right;
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.kova-cip-adet {
  font-size: var(--font-xs);
  color: var(--text-muted);
  white-space: nowrap;
}
.kova-bos {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 12px 8px;
  border: 1px dashed var(--border);
  border-radius: var(--radius-sm);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kova-renk--olumlu {
  background: var(--accent);
}
.kova-renk--bilgi {
  background: var(--info);
}
.kova-renk--uyari {
  background: var(--warning);
}
.kova-renk--kritik {
  background: var(--danger);
}
.kova-renk--kritik-koyu {
  background: color-mix(in srgb, var(--danger) 70%, var(--bg-primary));
}
@media (max-width: 520px) {
  .kova-satir {
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 4px 8px;
    padding: 8px 6px;
  }
  .kova-cip-ust {
    grid-column: 1;
    grid-row: 1;
  }
  .kova-cip-tutar {
    grid-column: 2;
    grid-row: 1;
  }
  .kovalar-bar {
    grid-column: 1 / -1;
    grid-row: 2;
  }
  .kova-cip-adet {
    display: none;
  }
}
@media (pointer: coarse) {
  .kova-satir {
    min-height: 44px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .kovalar-bar-segment,
  .kova-satir {
    transition: none;
  }
}
</style>
