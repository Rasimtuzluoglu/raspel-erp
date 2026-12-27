<template>
  <div
    class="buyuk-grafik"
    :data-test="dataTest"
    :style="grafikStili"
    role="img"
    :aria-label="ariaLabel"
    tabindex="0"
    @focus="klavyeOdak"
    @blur="aktifIndex = null"
    @keydown.left.prevent="klavyeGezin(-1)"
    @keydown.right.prevent="klavyeGezin(1)"
    @keydown.home.prevent="klavyeBas"
    @keydown.end.prevent="klavyeSon"
  >
    <div
      v-if="seriler.length > 1"
      class="buyuk-grafik-legend"
      aria-hidden="true"
    >
      <span
        v-for="seri in seriler"
        :key="seri.ad"
        class="buyuk-grafik-legend-oge"
      >
        <i :style="{ background: seri.renk }" /> {{ seri.ad }}
      </span>
    </div>

    <div class="buyuk-grafik-govde">
      <div
        class="buyuk-grafik-y"
        aria-hidden="true"
      >
        <span
          v-for="(tik, index) in yTikleri"
          :key="`y-${index}`"
          class="buyuk-grafik-y-etiket"
        >{{ yEtiketi(tik) }}</span>
      </div>

      <div
        class="buyuk-grafik-cizim"
        @mouseleave="aktifIndex = null"
      >
        <svg
          viewBox="0 0 100 100"
          preserveAspectRatio="none"
          aria-hidden="true"
        >
          <defs>
            <linearGradient
              v-for="(seri, seriIndex) in seriler"
              :id="gradyanId(seriIndex)"
              :key="`grad-${seriIndex}`"
              x1="0"
              y1="0"
              x2="0"
              y2="1"
            >
              <stop
                offset="0%"
                class="buyuk-grafik-grad-bas"
                :style="{ stopColor: seri.renk }"
              />
              <stop
                offset="100%"
                class="buyuk-grafik-grad-son"
                :style="{ stopColor: seri.renk }"
              />
            </linearGradient>
          </defs>
          <line
            v-for="(tik, index) in yTikleri"
            :key="`grid-${index}`"
            x1="0"
            x2="100"
            :y1="yOrani(tik)"
            :y2="yOrani(tik)"
            class="buyuk-grafik-grid"
            vector-effect="non-scaling-stroke"
          />

          <rect
            v-if="hedefBand"
            x="0"
            width="100"
            :y="yOrani(hedefBand.ust)"
            :height="Math.abs(yOrani(hedefBand.alt) - yOrani(hedefBand.ust))"
            class="buyuk-grafik-bant"
          />

          <line
            v-if="sifirCizgisi && sifirGorunur"
            x1="0"
            x2="100"
            :y1="yOrani(0)"
            :y2="yOrani(0)"
            class="buyuk-grafik-sifir"
            vector-effect="non-scaling-stroke"
          />

          <g
            v-for="(seri, seriIndex) in seriler"
            :key="`seri-${seri.ad}`"
            :style="{ color: seri.renk }"
          >
            <template v-if="tip === 'bar'">
              <rect
                v-for="(deger, index) in seri.degerler"
                :key="`bar-${seriIndex}-${index}`"
                class="buyuk-grafik-bar"
                :x="barX(index, seriIndex)"
                :y="Math.min(yOrani(deger), yOrani(0))"
                :width="barGenislik"
                :height="Math.abs(yOrani(deger) - yOrani(0))"
                rx="0.9"
                fill="currentColor"
              />
            </template>
            <template v-else>
              <polygon
                v-if="seri.dolgu"
                :points="alanNoktalari(seri.degerler)"
                :fill="`url(#${gradyanId(seriIndex)})`"
              />
              <polyline
                class="buyuk-grafik-cizgi"
                :points="cizgiNoktalari(seri.degerler)"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
                vector-effect="non-scaling-stroke"
              />
            </template>
          </g>

          <rect
            v-for="(_, index) in etiketler"
            :key="`hit-${index}`"
            :x="(index * 100) / Math.max(1, etiketler.length)"
            :width="100 / Math.max(1, etiketler.length)"
            y="0"
            height="100"
            fill="transparent"
            @mouseenter="aktifIndex = index"
          />
        </svg>

        <template v-if="sonEtiket && sonDegerVar">
          <span
            class="buyuk-grafik-son-nokta"
            :style="{ top: `${yOrani(sonDeger)}%`, background: sonRenk }"
            aria-hidden="true"
          />
          <span
            class="buyuk-grafik-son-etiket"
            :class="{ 'buyuk-grafik-son-etiket--risk': sonEtiketRiskli }"
            :style="{ top: `${sonEtiketY}%` }"
            aria-hidden="true"
          >{{ formatDeger(sonDeger) }}</span>
        </template>

        <div
          v-if="aktifIndex !== null"
          class="buyuk-grafik-ipucu"
          :class="`buyuk-grafik-ipucu--${ipucuYon}`"
          :style="{ left: ipucuKonum }"
          aria-hidden="true"
        >
          <strong>{{ etiketler[aktifIndex] }}</strong>
          <span
            v-for="seri in seriler"
            :key="`ipucu-${seri.ad}`"
          >
            <i :style="{ background: seri.renk }" />
            {{ seri.ad }}: {{ formatDeger(seri.degerler[aktifIndex]) }}
          </span>
        </div>
      </div>
    </div>

    <div class="buyuk-grafik-x">
      <span
        v-for="(etiket, index) in etiketler"
        :key="`x-${index}`"
        :style="{ left: xKonumu(index) }"
        :class="{
          'buyuk-grafik-x--gizli': !etiketGoster(index),
          'buyuk-grafik-x--ilk': index === 0,
          'buyuk-grafik-x--son': index === etiketler.length - 1
        }"
      >{{ etiket }}</span>
    </div>
  </div>
</template>

<script>
/** Birden çok BuyukGrafik örneğinde gradyan kimlikleri çakışmasın. */
let sayac = 0
</script>

<script setup>
import { computed, ref } from 'vue'
import { formatPara, formatCompactPara } from '../../../utils/format.js'

const props = defineProps({
  etiketler: { type: Array, default: () => [] },
  seriler: { type: Array, default: () => [] },
  tip: { type: String, default: 'line', validator: (d) => ['line', 'bar'].includes(d) },
  yukseklik: { type: Number, default: 190 },
  /** Y ekseni çizgi/etiket sayısı. Kompakt (ör. 66px) grafiklerde 3'e düşürülür. */
  yTikSayisi: { type: Number, default: 5 },
  /** Y ekseni etiket sütunu genişliği (px). Verilmezse duyarlı varsayılan kullanılır. */
  yEtiketGenisligi: { type: Number, default: 0 },
  paraBirimi: { type: String, default: 'TRY' },
  hedefBand: { type: Object, default: null },
  sifirCizgisi: { type: Boolean, default: false },
  /** X ekseni etiket adımı; 0 = otomatik (<=12 noktada tümü). */
  etiketAdimi: { type: Number, default: 0 },
  /** Son noktada değer etiketi + nokta göster. */
  sonEtiket: { type: Boolean, default: false },
  sonEtiketRiskli: { type: Boolean, default: false },
  ariaLabel: { type: String, default: '' },
  dataTest: { type: String, default: 'buyuk-grafik' }
})

const aktifIndex = ref(null)

const klavyeOdak = () => {
  if (aktifIndex.value === null && props.etiketler.length > 0) aktifIndex.value = 0
}
const klavyeGezin = (adim) => {
  const adet = props.etiketler.length
  if (adet <= 0) return
  if (aktifIndex.value === null) {
    aktifIndex.value = adim > 0 ? 0 : adet - 1
  } else {
    aktifIndex.value = (aktifIndex.value + adim + adet) % adet
  }
}
const klavyeBas = () => {
  if (props.etiketler.length > 0) aktifIndex.value = 0
}
const klavyeSon = () => {
  if (props.etiketler.length > 0) aktifIndex.value = props.etiketler.length - 1
}

const grafikTaban = `buyuk-grafik-${++sayac}`
const gradyanId = (index) => `${grafikTaban}-${index}`

const grafikStili = computed(() => {
  const stil = { '--grafik-yukseklik': `${props.yukseklik}px` }
  if (props.yEtiketGenisligi > 0) stil['--y-etiket-genislik'] = `${props.yEtiketGenisligi}px`
  return stil
})

const serilerDuz = computed(() => (Array.isArray(props.seriler) ? props.seriler.filter((s) => s && Array.isArray(s.degerler)) : []))

const tumDegerler = computed(() => {
  const degerler = serilerDuz.value.flatMap((seri) => seri.degerler.map(Number).filter(Number.isFinite))
  if (props.hedefBand) {
    degerler.push(Number(props.hedefBand.alt) || 0, Number(props.hedefBand.ust) || 0)
  }
  if (props.sifirCizgisi || props.tip === 'bar') degerler.push(0)
  return degerler.length > 0 ? degerler : [0, 1]
})

const altSinir = computed(() => Math.min(...tumDegerler.value))
const ustSinir = computed(() => Math.max(...tumDegerler.value))
const aralik = computed(() => (ustSinir.value === altSinir.value ? 1 : ustSinir.value - altSinir.value))

const yOrani = (deger) => {
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return 50
  return Math.max(0, Math.min(100, 100 - ((sayi - altSinir.value) / aralik.value) * 100))
}

const yTikleri = computed(() => {
  const adet = Math.max(2, Math.min(10, Math.round(Number(props.yTikSayisi) || 5)))
  return Array.from({ length: adet }, (_, i) => ustSinir.value - (aralik.value * i) / (adet - 1))
})

const sifirGorunur = computed(() => altSinir.value < 0 && ustSinir.value > 0)

const noktaX = (index, adet) => {
  if (adet <= 1) return 50
  return (index / (adet - 1)) * 100
}

const cizgiNoktalari = (degerler) => {
  const adet = degerler.length
  return degerler
    .map((deger, index) => `${noktaX(index, adet).toFixed(2)},${yOrani(deger).toFixed(2)}`)
    .join(' ')
}

const alanNoktalari = (degerler) => {
  const adet = degerler.length
  if (adet < 2) return ''
  // Dolgu daima grafik tabanına iner; negatif serilerde sıfır çizgisine
  // doldurmak tüm alanı kaplayan bir blok üretiyordu.
  const taban = 100
  return `0,${taban.toFixed(2)} ${cizgiNoktalari(degerler)} 100,${taban.toFixed(2)}`
}

const barGenislik = computed(() => {
  const adet = Math.max(1, props.etiketler.length)
  const seriSayisi = Math.max(1, serilerDuz.value.length)
  return (100 / adet) * 0.72 / seriSayisi
})

const barX = (index, seriIndex) => {
  const adet = Math.max(1, props.etiketler.length)
  const grup = 100 / adet
  return index * grup + grup * 0.14 + seriIndex * barGenislik.value
}

const xKonumu = (index) => {
  const adet = Math.max(1, props.etiketler.length)
  if (props.tip === 'bar') {
    return `${((index + 0.5) / adet) * 100}%`
  }
  return adet <= 1 ? '50%' : `${(index / (adet - 1)) * 100}%`
}

const etiketGoster = (index) => {
  const adet = props.etiketler.length
  const ozelAdim = Math.round(Number(props.etiketAdimi) || 0)
  if (ozelAdim > 1) {
    // Seyrek mod (ör. mobilde 30 noktalı trend): yalnız adım katları + son nokta.
    if (index === adet - 1) return true
    return index % ozelAdim === 0 && (adet - 1 - index) >= Math.max(1, Math.floor(ozelAdim / 2))
  }
  if (adet <= 12) return true
  if (index === adet - 1) return true
  const adim = Math.ceil(adet / 6)
  // Son etikete çok yakın kalan ara tikleri gizle (ör. 32 noktada 30 ve 31 çakışıyordu).
  return index % adim === 0 && (adet - 1 - index) >= Math.max(1, Math.floor(adim / 2))
}

const ipucuKonum = computed(() => {
  if (aktifIndex.value === null) return '0%'
  const adet = Math.max(1, props.etiketler.length)
  const oran = props.tip === 'bar'
    ? (aktifIndex.value + 0.5) / adet
    : (adet <= 1 ? 0.5 : aktifIndex.value / (adet - 1))
  return `${Math.max(6, Math.min(94, oran * 100))}%`
})

const formatDeger = (deger) => {
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? formatPara(sayi, props.paraBirimi) : '—'
}

const yEtiketi = (deger) => {
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return ''
  return formatCompactPara(sayi, props.paraBirimi, { sembol: false })
}

const ilkSeri = computed(() => serilerDuz.value[0] || null)
const sonDeger = computed(() => {
  const seri = ilkSeri.value
  if (!seri || seri.degerler.length === 0) return 0
  const sayi = Number(seri.degerler[seri.degerler.length - 1])
  return Number.isFinite(sayi) ? sayi : 0
})
const sonDegerVar = computed(() =>
  !!ilkSeri.value &&
  ilkSeri.value.degerler.length > 0 &&
  Number.isFinite(Number(ilkSeri.value.degerler[ilkSeri.value.degerler.length - 1]))
)
const sonRenk = computed(() => ilkSeri.value?.renk || 'var(--accent)')

/** Son nokta etiketi ust/alt kenarda kirpilmaz; %8-92 bandinda tutulur. */
const sonEtiketY = computed(() => (
  Number.isFinite(yOrani(sonDeger.value))
    ? Math.max(8, Math.min(92, yOrani(sonDeger.value)))
    : 50
))

/** Ipucu kutusu grafik kenarina yakin noktalarda disari tasmasin. */
const ipucuYon = computed(() => {
  if (aktifIndex.value === null) return 'orta'
  const adet = Math.max(1, props.etiketler.length)
  const oran = props.tip === 'bar'
    ? (aktifIndex.value + 0.5) / adet
    : (adet <= 1 ? 0.5 : aktifIndex.value / (adet - 1))
  if (oran > 0.72) return 'sag'
  if (oran < 0.28) return 'sol'
  return 'orta'
})
</script>

<style scoped>
.buyuk-grafik {
  display: flex;
  flex-direction: column;
  gap: 6px;
  width: 100%;
  height: var(--grafik-yukseklik);
  min-width: 0;
  border-radius: var(--radius-sm);
  outline: none;
}
.buyuk-grafik:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.buyuk-grafik-legend {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  font-size: var(--text-overline, var(--font-xs));
  color: var(--text-muted);
}
.buyuk-grafik-legend-oge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
.buyuk-grafik-legend-oge i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.buyuk-grafik-govde {
  display: flex;
  flex: 1;
  min-height: 0;
  gap: 6px;
}
.buyuk-grafik-y {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  width: var(--y-etiket-genislik, 44px);
  flex-shrink: 0;
  padding: 0;
  text-align: right;
  font-size: var(--text-overline, var(--font-xs));
  line-height: 1;
  color: var(--chart-axis, var(--text-muted));
  font-variant-numeric: tabular-nums;
  /* Sabit genislikte "417,5 B" gibi kisa etiketler iki satira bolunmesin. */
  white-space: nowrap;
}
.buyuk-grafik-y-etiket {
  display: block;
  overflow: visible;
}
.buyuk-grafik-cizim {
  position: relative;
  flex: 1;
  min-width: 0;
  min-height: 0;
}
.buyuk-grafik-cizim svg {
  display: block;
  width: 100%;
  height: 100%;
  overflow: hidden;
}
.buyuk-grafik-grid {
  stroke: var(--chart-grid-line, var(--chart-grid, var(--border)));
  stroke-opacity: 1;
  stroke-width: 1;
  stroke-dasharray: 3 4;
}
.buyuk-grafik-cizgi {
  /* vector-effect: non-scaling-stroke ile dash değerleri ekran px'idir;
     yeterince büyük sabit dash çizgiyi kesintisiz tutar, offset 0'a akar. */
  stroke-dasharray: 5000px;
  stroke-dashoffset: 0;
  animation: buyuk-cizgi 600ms var(--ease-emphasized) both;
}
.buyuk-grafik-bar {
  transform-box: fill-box;
  transform-origin: bottom center;
  animation: buyuk-bar-buyu 520ms var(--ease-emphasized) both;
}
@keyframes buyuk-cizgi {
  from {
    stroke-dashoffset: 5000px;
  }
  to {
    stroke-dashoffset: 0;
  }
}
@keyframes buyuk-bar-buyu {
  from {
    transform: scaleY(0);
  }
  to {
    transform: scaleY(1);
  }
}
.buyuk-grafik-grad-bas {
  stop-opacity: var(--chart-area-opacity, 0.1);
}
.buyuk-grafik-grad-son {
  stop-opacity: 0;
}
.buyuk-grafik-bant {
  fill: var(--success-soft);
  opacity: 0.55;
}
.buyuk-grafik-sifir {
  stroke: var(--text-muted);
  stroke-opacity: 0.7;
  stroke-width: 1;
  stroke-dasharray: 4 3;
}
.buyuk-grafik-son-nokta {
  position: absolute;
  right: 0;
  z-index: 1;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  box-shadow: 0 0 0 2px var(--bg-card);
  transform: translate(50%, -50%);
  pointer-events: none;
}
.buyuk-grafik-son-etiket {
  position: absolute;
  right: 8px;
  z-index: 2;
  padding: 2px var(--space-2);
  border: 1px solid var(--line, var(--border));
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--text-primary);
  box-shadow: var(--shadow-surface, var(--elev-1));
  font-size: var(--text-overline, var(--font-xs));
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  pointer-events: none;
  transform: translateY(-50%);
}
.buyuk-grafik-son-etiket--risk {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.buyuk-grafik-ipucu {
  position: absolute;
  top: 2px;
  z-index: 2;
  display: flex;
  flex-direction: column;
  gap: 2px;
  max-width: 80%;
  padding: 6px var(--space-3);
  border: 1px solid var(--line, var(--border));
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  box-shadow: var(--shadow-raised, var(--elev-2));
  font-size: var(--text-overline, var(--font-xs));
  line-height: 1.35;
  pointer-events: none;
  white-space: nowrap;
  transition: opacity var(--dur-fast) var(--ease-out);
}
.buyuk-grafik-ipucu--sol {
  transform: translateX(0);
}
.buyuk-grafik-ipucu--orta {
  transform: translateX(-50%);
}
.buyuk-grafik-ipucu--sag {
  transform: translateX(-100%);
}
.buyuk-grafik-ipucu strong {
  color: var(--text-primary);
  font-weight: 600;
  font-size: var(--font-xs);
}
.buyuk-grafik-ipucu span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.buyuk-grafik-ipucu i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.buyuk-grafik-x {
  position: relative;
  height: 18px;
  margin-left: calc(var(--y-etiket-genislik, 44px) + 8px);
  margin-right: 4px;
  flex-shrink: 0;
}
.buyuk-grafik-x span {
  position: absolute;
  top: 2px;
  transform: translateX(-50%);
  font-size: var(--text-overline, var(--font-xs));
  color: var(--chart-axis, var(--text-muted));
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.buyuk-grafik-x--gizli {
  opacity: 0;
}
.buyuk-grafik-x span.buyuk-grafik-x--ilk {
  transform: none;
}
.buyuk-grafik-x span.buyuk-grafik-x--son {
  transform: translateX(-100%);
}
@media (max-width: 640px) {
  .buyuk-grafik-y {
    width: var(--y-etiket-genislik, 34px);
    font-size: var(--font-xs);
  }
  .buyuk-grafik-x {
    margin-left: calc(var(--y-etiket-genislik, 34px) + 8px);
  }
}
@media (prefers-reduced-motion: reduce) {
  .buyuk-grafik-ipucu {
    transition: none;
  }
  .buyuk-grafik-cizgi {
    animation: none;
    stroke-dasharray: none;
    stroke-dashoffset: 0;
  }
  .buyuk-grafik-bar {
    animation: none;
    transform: none;
  }
}
</style>
