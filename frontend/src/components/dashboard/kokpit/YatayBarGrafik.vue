<template>
  <div
    class="yatay-bar-grafik"
    :data-test="dataTest"
  >
    <p
      v-if="gorunur.length === 0"
      class="yatay-bar-bos"
      data-test="yatay-bar-bos"
    >
      {{ bosMetin }}
    </p>

    <ol
      v-else
      class="yatay-bar-liste"
      role="list"
      :aria-label="ariaLabel"
    >
      <li
        v-for="(oge, index) in gorunur"
        :key="oge.anahtar"
        class="yatay-bar-satir"
        :class="{ 'yatay-bar-satir--ilk': index === 0 }"
        tabindex="0"
        :aria-label="ogeAria(oge)"
      >
        <span
          class="yatay-bar-rozet"
          :class="{ 'yatay-bar-rozet--ilk': index === 0 }"
        >{{ index + 1 }}</span>
        <span class="yatay-bar-ad">
          <span class="yatay-bar-etiket">{{ oge.etiket }}</span>
          <span
            v-if="oge.altEtiket"
            class="yatay-bar-alt"
          >{{ oge.altEtiket }}</span>
        </span>
        <span
          class="yatay-bar-iz"
          aria-hidden="true"
        >
          <span
            class="yatay-bar-dolgu"
            :style="{ '--bar-oran': oge.oran }"
          />
        </span>
        <strong class="yatay-bar-deger">
          {{ bicimDeger(oge.deger) }}<small
            v-if="birimEtiketi"
            class="yatay-bar-birim"
          > {{ birimEtiketi }}</small>
        </strong>

        <span
          class="yatay-bar-ipucu"
          aria-hidden="true"
        >
          <strong>{{ oge.etiket }}</strong>
          <span v-if="oge.altEtiket">{{ oge.altEtiket }}</span>
          <span>
            {{ bicimDeger(oge.deger) }}<template v-if="birimEtiketi"> {{ birimEtiketi }}</template>
            · {{ bicimPay(oge.pay) }}
          </span>
          <span v-if="oge.ikinciEtiket">{{ oge.ikinciEtiket }}</span>
        </span>
      </li>
    </ol>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { formatPara } from '../../../utils/format.js'

const props = defineProps({
  ogeler: { type: Array, default: () => [] },
  degerBicimi: {
    type: String,
    default: 'sayi',
    validator: (deger) => ['sayi', 'para'].includes(deger)
  },
  paraBirimi: { type: String, default: 'TRY' },
  birimEtiketi: { type: String, default: '' },
  limit: { type: Number, default: 6 },
  bosMetin: { type: String, default: '' },
  ariaLabel: { type: String, default: '' },
  dataTest: { type: String, default: 'yatay-bar-grafik' }
})

const sayi = (deger) => {
  const n = Number(deger)
  return Number.isFinite(n) && n > 0 ? n : 0
}

const sirali = computed(() => (
  (Array.isArray(props.ogeler) ? props.ogeler : [])
    .map((oge, index) => ({
      anahtar: oge?.anahtar ?? `oge-${index}`,
      etiket: oge?.etiket || '',
      altEtiket: oge?.altEtiket || '',
      ikinciEtiket: oge?.ikinciEtiket || '',
      deger: sayi(oge?.deger)
    }))
    .filter((oge) => oge.deger > 0)
    .sort((a, b) => b.deger - a.deger)
))

const toplam = computed(() => sirali.value.reduce((acc, oge) => acc + oge.deger, 0))
const enBuyuk = computed(() => sirali.value.reduce((maks, oge) => Math.max(maks, oge.deger), 0))

const gorunur = computed(() => {
  const adet = Math.max(1, Number(props.limit) || 6)
  return sirali.value.slice(0, adet).map((oge) => ({
    ...oge,
    oran: enBuyuk.value > 0 ? Number((oge.deger / enBuyuk.value).toFixed(4)) : 0,
    pay: toplam.value > 0 ? (oge.deger / toplam.value) * 100 : 0
  }))
})

const bicimDeger = (deger) => (
  props.degerBicimi === 'para'
    ? formatPara(deger, props.paraBirimi)
    : new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 0 }).format(deger)
)

const bicimPay = (pay) => (
  `%${Number.isFinite(Number(pay)) ? Number(pay).toLocaleString('tr-TR', { maximumFractionDigits: 1 }) : '0'}`
)

const ogeAria = (oge) => {
  const parcalar = [`${oge.etiket}${oge.altEtiket ? ` (${oge.altEtiket})` : ''}`, `${bicimDeger(oge.deger)}${props.birimEtiketi ? ` ${props.birimEtiketi}` : ''}`, bicimPay(oge.pay)]
  if (oge.ikinciEtiket) parcalar.push(oge.ikinciEtiket)
  return parcalar.join(', ')
}
</script>

<style scoped>
.yatay-bar-grafik {
  min-width: 0;
}
.yatay-bar-liste {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.yatay-bar-satir {
  position: relative;
  display: grid;
  grid-template-columns: 24px minmax(88px, 1.35fr) minmax(64px, 2fr) minmax(84px, auto);
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-2);
  border-radius: var(--radius-sm);
  outline: none;
  transition: background var(--dur-fast) var(--ease-standard);
}
.yatay-bar-satir:hover,
.yatay-bar-satir:focus-visible {
  background: var(--kokpit-satir-hover, var(--bg-muted));
}
.yatay-bar-satir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.yatay-bar-rozet {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-2xs);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.yatay-bar-rozet--ilk {
  background: var(--accent);
  color: var(--accent-contrast);
}
.yatay-bar-ad {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}
.yatay-bar-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-primary);
}
.yatay-bar-alt {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-2xs);
  color: var(--text-muted);
}
.yatay-bar-iz {
  display: block;
  height: 8px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.yatay-bar-dolgu {
  display: block;
  width: 100%;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, color-mix(in srgb, var(--accent) 55%, transparent), var(--accent));
  transform: scaleX(var(--bar-oran, 0));
  transform-origin: left center;
  animation: yatay-bar-buyu 520ms var(--ease-emphasized) both;
}
.yatay-bar-satir:not(.yatay-bar-satir--ilk) .yatay-bar-dolgu {
  opacity: 0.7;
}
.yatay-bar-deger {
  text-align: right;
  white-space: nowrap;
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.yatay-bar-birim {
  margin-left: var(--space-1);
  font-size: var(--font-2xs);
  font-weight: 600;
  color: var(--text-muted);
}
.yatay-bar-ipucu {
  position: absolute;
  top: calc(100% + 2px);
  left: 32px;
  z-index: var(--z-menu, 1250);
  display: flex;
  flex-direction: column;
  gap: 2px;
  max-width: 260px;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--text-secondary);
  box-shadow: var(--elev-2);
  font-size: var(--font-xs);
  line-height: 1.35;
  white-space: normal;
  visibility: hidden;
  opacity: 0;
  pointer-events: none;
  transform: translateY(-2px);
  transition:
    opacity var(--dur-fast) var(--ease-standard),
    transform var(--dur-fast) var(--ease-standard);
}
.yatay-bar-ipucu strong {
  color: var(--text-primary);
}
.yatay-bar-satir:hover .yatay-bar-ipucu,
.yatay-bar-satir:focus-visible .yatay-bar-ipucu {
  visibility: visible;
  opacity: 1;
  transform: translateY(0);
}
.yatay-bar-bos {
  margin: 0;
  padding: var(--space-5) var(--space-3);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  text-align: center;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
@keyframes yatay-bar-buyu {
  from {
    transform: scaleX(0);
  }
  to {
    transform: scaleX(var(--bar-oran, 0));
  }
}
@media (max-width: 520px) {
  .yatay-bar-satir {
    grid-template-columns: 24px minmax(0, 1fr) auto;
    gap: var(--space-2);
  }
  .yatay-bar-iz {
    grid-column: 2 / -1;
    grid-row: 2;
  }
  .yatay-bar-deger {
    grid-column: 3;
    grid-row: 1;
  }
}
@media (prefers-reduced-motion: reduce) {
  .yatay-bar-dolgu {
    animation: none;
    transform: scaleX(var(--bar-oran, 0));
  }
  .yatay-bar-satir,
  .yatay-bar-ipucu {
    transition: none;
  }
}
</style>
