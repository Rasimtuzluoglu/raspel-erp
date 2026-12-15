<template>
  <div
    class="donut-halka"
    :data-test="dataTest"
  >
    <p
      v-if="toplam <= 0"
      class="donut-bos"
      data-test="donut-bos"
    >
      {{ bosMetin }}
    </p>

    <template v-else>
      <div class="donut-govde">
        <div
          class="donut-gorsel"
          role="img"
          :aria-label="ozetEtiket"
        >
          <svg
            viewBox="0 0 120 120"
            aria-hidden="true"
            focusable="false"
          >
            <circle
              class="donut-iz"
              cx="60"
              cy="60"
              :r="YARICAP"
              fill="none"
              stroke-width="16"
            />
            <circle
              v-for="dilim in gorunurDilimler"
              :key="`donut-${dilim.anahtar}`"
              class="donut-segment"
              :class="`donut-ton--${dilim.ton}`"
              cx="60"
              cy="60"
              :r="YARICAP"
              fill="none"
              stroke-width="16"
              :stroke-dasharray="`${dilim.uzunluk.toFixed(2)} ${dilim.bosluk.toFixed(2)}`"
              :stroke-dashoffset="dilim.offset.toFixed(2)"
              transform="rotate(-90 60 60)"
            />
          </svg>
          <div
            class="donut-merkez"
            aria-hidden="true"
          >
            <strong class="donut-merkez-deger">{{ bicimSayi(toplam) }}</strong>
            <span
              v-if="merkezEtiket"
              class="donut-merkez-etiket"
            >{{ merkezEtiket }}</span>
          </div>
        </div>

        <ul
          v-if="lejantGoster"
          class="donut-lejant"
        >
          <li
            v-for="dilim in gorunurDilimler"
            :key="`lejant-${dilim.anahtar}`"
            class="donut-lejant-oge"
          >
            <i
              class="donut-nokta"
              :class="`donut-ton--${dilim.ton}`"
              aria-hidden="true"
            />
            <span class="donut-lejant-etiket">{{ dilim.etiket }}</span>
            <strong class="donut-lejant-deger">{{ bicimSayi(dilim.deger) }}</strong>
          </li>
        </ul>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  dilimler: { type: Array, default: () => [] },
  merkezEtiket: { type: String, default: '' },
  bosMetin: { type: String, default: '' },
  ariaLabel: { type: String, default: '' },
  lejantGoster: { type: Boolean, default: true },
  dataTest: { type: String, default: 'donut-halka' }
})

const YARICAP = 46
const CEVRE = 2 * Math.PI * YARICAP

const GECERLI_TONLAR = ['ana', 'olumlu', 'kritik', 'uyari', 'bilgi', 'notr']

const sayi = (deger) => {
  const n = Number(deger)
  return Number.isFinite(n) && n > 0 ? n : 0
}

const gorunurDilimler = computed(() => {
  const gecerli = (Array.isArray(props.dilimler) ? props.dilimler : [])
    .map((dilim, index) => ({
      anahtar: dilim?.anahtar ?? `dilim-${index}`,
      etiket: dilim?.etiket || '',
      deger: sayi(dilim?.deger),
      ton: GECERLI_TONLAR.includes(dilim?.ton) ? dilim.ton : 'ana'
    }))
    .filter((dilim) => dilim.deger > 0)
  const toplam = gecerli.reduce((acc, dilim) => acc + dilim.deger, 0)
  let baslangic = 0
  return gecerli.map((dilim) => {
    const uzunluk = toplam > 0 ? (dilim.deger / toplam) * CEVRE : 0
    const sonuc = {
      ...dilim,
      uzunluk,
      bosluk: Math.max(0, CEVRE - uzunluk),
      offset: -baslangic
    }
    baslangic += uzunluk
    return sonuc
  })
})

const toplam = computed(() => gorunurDilimler.value.reduce((acc, dilim) => acc + dilim.deger, 0))

const bicimSayi = (deger) => new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 0 }).format(deger)

const ozetEtiket = computed(() => {
  if (props.ariaLabel) return props.ariaLabel
  return gorunurDilimler.value
    .map((dilim) => `${dilim.etiket}: ${bicimSayi(dilim.deger)}`)
    .join(', ')
})
</script>

<style scoped>
.donut-halka {
  min-width: 0;
}
.donut-govde {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  min-width: 0;
}
.donut-gorsel {
  position: relative;
  flex-shrink: 0;
  width: 128px;
  max-width: 100%;
  aspect-ratio: 1;
}
.donut-gorsel svg {
  display: block;
  width: 100%;
  height: 100%;
}
.donut-iz {
  stroke: var(--bg-muted);
}
.donut-segment {
  stroke: var(--donut-renk, var(--accent));
  transition: stroke-dasharray var(--dur-base) var(--ease-standard);
}
.donut-ton--ana {
  --donut-renk: var(--accent);
}
.donut-ton--olumlu {
  --donut-renk: var(--success);
}
.donut-ton--kritik {
  --donut-renk: var(--danger);
}
.donut-ton--uyari {
  --donut-renk: var(--warning);
}
.donut-ton--bilgi {
  --donut-renk: var(--info);
}
.donut-ton--notr {
  --donut-renk: var(--text-muted);
}
.donut-merkez {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
  padding: 22px;
  text-align: center;
  pointer-events: none;
}
.donut-merkez-deger {
  font-size: var(--font-xl);
  font-weight: 700;
  line-height: 1.1;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.donut-merkez-etiket {
  overflow: hidden;
  max-width: 100%;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-2xs);
  color: var(--text-muted);
}
.donut-lejant {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
  margin: 0;
  padding: 0;
  list-style: none;
}
.donut-lejant-oge {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.donut-nokta {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--donut-renk, var(--accent));
}
.donut-lejant-etiket {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.donut-lejant-deger {
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.donut-bos {
  margin: 0;
  padding: 12px 8px;
  border: 1px dashed var(--border);
  border-radius: var(--radius-sm);
  text-align: center;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
@media (max-width: 600px) {
  .donut-govde {
    flex-direction: column;
    gap: var(--space-3);
  }
  .donut-gorsel {
    width: 112px;
  }
  .donut-lejant {
    width: 100%;
  }
}
@media (prefers-reduced-motion: reduce) {
  .donut-segment {
    transition: none;
  }
}
</style>
