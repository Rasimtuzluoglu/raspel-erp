<template>
  <div
    class="donut-halka"
    :class="{ 'donut-halka--aktif': aktifAnahtar !== null }"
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
            <defs>
              <linearGradient
                v-for="(dilim, index) in gorunurDilimler"
                :id="gradyanId(index)"
                :key="`grad-${dilim.anahtar}`"
                :class="`donut-ton--${dilim.ton}`"
                x1="0"
                y1="0"
                x2="1"
                y2="1"
              >
                <stop
                  offset="0%"
                  class="donut-grad-bas"
                />
                <stop
                  offset="100%"
                  class="donut-grad-son"
                />
              </linearGradient>
            </defs>
            <circle
              class="donut-iz"
              cx="60"
              cy="60"
              :r="YARICAP"
              fill="none"
              stroke-width="16"
            />
            <circle
              v-for="(dilim, index) in gorunurDilimler"
              :key="`donut-${dilim.anahtar}`"
              class="donut-segment"
              :class="[
                `donut-ton--${dilim.ton}`,
                { 'donut-segment--aktif': aktifAnahtar === dilim.anahtar }
              ]"
              cx="60"
              cy="60"
              :r="YARICAP"
              fill="none"
              stroke-width="16"
              :stroke-dasharray="`${dilim.uzunluk.toFixed(2)} ${dilim.bosluk.toFixed(2)}`"
              :stroke-dashoffset="dilim.offset.toFixed(2)"
              :style="dilimStili(dilim, index)"
              :title="`${dilim.etiket}: ${bicimDeger(dilim.deger)} (${bicimPay(dilim.pay)})`"
              transform="rotate(-90 60 60)"
              @mouseenter="aktifAnahtar = dilim.anahtar"
              @mouseleave="aktifAnahtar = null"
            />
          </svg>
          <div
            class="donut-merkez"
            aria-hidden="true"
          >
            <strong class="donut-merkez-deger">{{ aktifDilim ? bicimMerkez(aktifDilim.deger) : bicimMerkez(toplam) }}</strong>
            <span
              v-if="aktifDilim"
              class="donut-merkez-etiket"
            >{{ aktifDilim.etiket }} · {{ bicimPay(aktifDilim.pay) }}</span>
            <span
              v-else-if="merkezEtiket"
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
          >
            <button
              type="button"
              class="donut-lejant-oge"
              :class="{ 'donut-lejant-oge--aktif': aktifAnahtar === dilim.anahtar }"
              :aria-pressed="aktifAnahtar === dilim.anahtar"
              :title="`${dilim.etiket}: ${bicimDeger(dilim.deger)} (${bicimPay(dilim.pay)})`"
              :data-test="`donut-lejant-${dilim.anahtar}`"
              @mouseenter="aktifAnahtar = dilim.anahtar"
              @mouseleave="aktifAnahtar = null"
              @focus="aktifAnahtar = dilim.anahtar"
              @blur="aktifAnahtar = null"
              @click="secimDegistir(dilim.anahtar)"
            >
              <i
                class="donut-nokta"
                :class="`donut-ton--${dilim.ton}`"
                aria-hidden="true"
              />
              <span class="donut-lejant-metin">
                <span class="donut-lejant-etiket">{{ dilim.etiket }}</span>
                <span class="donut-lejant-pay">{{ bicimPay(dilim.pay) }}<template v-if="dilim.altMetin"> · {{ dilim.altMetin }}</template></span>
              </span>
              <strong class="donut-lejant-deger">{{ bicimDeger(dilim.deger) }}</strong>
            </button>
          </li>
        </ul>
      </div>
    </template>
  </div>
</template>

<script>
/** Birden çok DonutHalka örneğinde gradyan kimlikleri çakışmasın. */
let sayac = 0
</script>

<script setup>
import { computed, ref } from 'vue'
import { formatPara, formatCompactPara } from '../../../utils/format.js'

const props = defineProps({
  dilimler: { type: Array, default: () => [] },
  merkezEtiket: { type: String, default: '' },
  bosMetin: { type: String, default: '' },
  ariaLabel: { type: String, default: '' },
  lejantGoster: { type: Boolean, default: true },
  /** 'sayi': adet vb.; 'para': tutar (para birimiyle biçimlenir). */
  degerBicimi: {
    type: String,
    default: 'sayi',
    validator: (deger) => ['sayi', 'para'].includes(deger)
  },
  paraBirimi: { type: String, default: 'TRY' },
  dataTest: { type: String, default: 'donut-halka' }
})

const YARICAP = 46
const CEVRE = 2 * Math.PI * YARICAP
/** Çok dilimli halkada dilimler arası ince boşluk (çevre birimi). */
const DILIM_BOSLUK = 2.4

const GECERLI_TONLAR = ['ana', 'olumlu', 'kritik', 'uyari', 'bilgi', 'mor', 'notr']

const gradyanTaban = `donut-grad-${++sayac}`
const gradyanId = (index) => `${gradyanTaban}-${index}`

const aktifAnahtar = ref(null)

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
      ton: GECERLI_TONLAR.includes(dilim?.ton) ? dilim.ton : 'ana',
      // Istege bagli ikincil bilgi (or. "12 adet"); lejantta payin yaninda yazar.
      altMetin: typeof dilim?.altMetin === 'string' ? dilim.altMetin : ''
    }))
    .filter((dilim) => dilim.deger > 0)
  const toplamDeger = gecerli.reduce((acc, dilim) => acc + dilim.deger, 0)
  const bosluk = gecerli.length > 1 ? DILIM_BOSLUK : 0
  let baslangic = 0
  return gecerli.map((dilim) => {
    const oran = toplamDeger > 0 ? dilim.deger / toplamDeger : 0
    const yay = oran * CEVRE
    const uzunluk = Math.max(0.5, yay - bosluk)
    const sonuc = {
      ...dilim,
      pay: oran * 100,
      uzunluk,
      bosluk: Math.max(0, CEVRE - uzunluk),
      offset: -baslangic
    }
    baslangic += yay
    return sonuc
  })
})

const toplam = computed(() => gorunurDilimler.value.reduce((acc, dilim) => acc + dilim.deger, 0))

const aktifDilim = computed(() =>
  gorunurDilimler.value.find((dilim) => dilim.anahtar === aktifAnahtar.value) || null
)

const dilimStili = (dilim, index) => ({
  stroke: `url(#${gradyanId(index)})`,
  '--donut-cevre': CEVRE.toFixed(2),
  '--donut-offset': dilim.offset.toFixed(2)
})

const bicimSayi = (deger) => new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 0 }).format(deger)

const bicimDeger = (deger) => (
  props.degerBicimi === 'para' ? formatPara(deger, props.paraBirimi) : bicimSayi(deger)
)

const bicimMerkez = (deger) => {
  if (props.degerBicimi !== 'para') return bicimSayi(deger)
  return formatCompactPara(deger, props.paraBirimi)
}

const bicimPay = (pay) => {
  const sayisal = Number(pay)
  if (!Number.isFinite(sayisal)) return '%0'
  return `%${sayisal.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}`
}

const ozetEtiket = computed(() => {
  if (props.ariaLabel) return props.ariaLabel
  return gorunurDilimler.value
    .map((dilim) => (
      `${dilim.etiket}: ${bicimDeger(dilim.deger)} (${bicimPay(dilim.pay)}${dilim.altMetin ? `, ${dilim.altMetin}` : ''})`
    ))
    .join(', ')
})

const secimDegistir = (anahtar) => {
  aktifAnahtar.value = aktifAnahtar.value === anahtar ? null : anahtar
}
</script>

<style scoped>
.donut-halka {
  width: 100%;
  min-width: 0;
}
.donut-govde {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-5);
  min-width: 0;
}
.donut-gorsel {
  position: relative;
  flex-shrink: 0;
  width: 140px;
  max-width: 100%;
  aspect-ratio: 1;
}
.donut-gorsel svg {
  display: block;
  width: 100%;
  height: 100%;
  overflow: visible;
}
.donut-iz {
  stroke: var(--bg-muted);
}
.donut-segment {
  cursor: pointer;
  stroke-dashoffset: var(--donut-offset, 0);
  animation: donut-dolum 540ms var(--ease-emphasized) both;
  transition:
    opacity var(--dur-base) var(--ease-standard),
    stroke-width var(--dur-base) var(--ease-standard);
}
@keyframes donut-dolum {
  from {
    stroke-dashoffset: var(--donut-cevre, 0);
  }
  to {
    stroke-dashoffset: var(--donut-offset, 0);
  }
}
.donut-halka--aktif .donut-segment:not(.donut-segment--aktif) {
  opacity: 0.35;
}
.donut-segment--aktif {
  stroke-width: 17.5;
}
.donut-grad-bas {
  stop-color: var(--donut-renk, var(--chart-1));
  stop-opacity: 1;
}
.donut-grad-son {
  stop-color: var(--donut-renk, var(--chart-1));
  stop-opacity: 1;
}
.donut-ton--ana {
  --donut-renk: var(--chart-1, var(--accent));
}
.donut-ton--olumlu {
  --donut-renk: var(--chart-5, var(--success));
}
.donut-ton--kritik {
  --donut-renk: var(--chart-6, var(--danger));
}
.donut-ton--uyari {
  --donut-renk: var(--chart-4, var(--warning));
}
.donut-ton--bilgi {
  --donut-renk: var(--chart-3, var(--info));
}
.donut-ton--mor {
  --donut-renk: var(--purple, var(--info));
}
.donut-ton--notr {
  --donut-renk: var(--chart-2, var(--text-muted));
}
.donut-merkez {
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
.donut-merkez-deger {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
  line-height: 1.1;
  letter-spacing: var(--tracking-title, -0.02em);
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
  gap: 2px;
  min-width: 0;
  margin: 0;
  padding: 0;
  list-style: none;
}
.donut-lejant li {
  min-width: 0;
}
.donut-lejant-oge {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  min-width: 0;
  padding: var(--space-1) var(--space-2);
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font: inherit;
  font-size: var(--font-xs);
  text-align: left;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.donut-lejant-oge:hover,
.donut-lejant-oge--aktif {
  background: var(--bg-muted);
}
.donut-lejant-oge:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.donut-nokta {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--donut-renk, var(--accent));
}
.donut-lejant-metin {
  display: flex;
  flex-direction: column;
  gap: 1px;
  flex: 1;
  min-width: 0;
}
.donut-lejant-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-secondary);
}
.donut-lejant-oge--aktif .donut-lejant-etiket {
  color: var(--text-primary);
}
.donut-lejant-pay {
  font-size: var(--font-2xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.donut-lejant-deger {
  flex-shrink: 0;
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.donut-bos {
  margin: 0;
  padding: var(--space-5) var(--space-3);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  text-align: center;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
/* Dokunmatik isaretci: lejant ogeleri secilebilir buton; 44px hedefe cikar. */
@media (pointer: coarse) {
  .donut-lejant-oge {
    min-height: 44px;
  }
}
@media (max-width: 600px) {
  .donut-govde {
    flex-direction: column;
    gap: var(--space-3);
  }
  .donut-gorsel {
    width: 128px;
  }
  .donut-merkez {
    padding: 18px;
  }
  .donut-merkez-deger {
    font-size: var(--font-lg);
  }
  .donut-lejant {
    width: 100%;
  }
}
@media (prefers-reduced-motion: reduce) {
  .donut-segment {
    animation: none;
    stroke-dashoffset: var(--donut-offset, 0);
  }
  .donut-segment,
  .donut-lejant-oge {
    transition: none;
  }
}
</style>
