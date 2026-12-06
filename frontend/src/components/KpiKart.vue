<template>
  <div
    class="kpi-kart"
    :class="[{ 'kpi-kart--kompakt': compact }, ton ? `kpi-kart--${ton}` : null]"
  >
    <div class="kpi-ust">
      <span
        class="kpi-ikon"
        :style="ikonStili"
      >
        <i :class="ikon" />
      </span>
      <span class="kpi-baslik">{{ baslik }}</span>
      <span
        v-if="trend !== null && trend !== undefined"
        class="kpi-trend gizli-veri"
        :class="trendIyiMi ? 'yukselis' : 'dusus'"
        :title="$t('dashboard.gecenAyaGore')"
      >
        <i :class="trend >= 0 ? 'pi pi-arrow-up-right' : 'pi pi-arrow-down-right'" />
        {{ Math.abs(trend).toFixed(1) }}%
      </span>
    </div>

    <div class="kpi-deger gizli-veri">
      <slot name="deger">
        {{ bicimliDeger }}
      </slot>
    </div>

    <SparkLine
      v-if="sparkline && sparkline.length > 1"
      :veriler="sparkline"
      :renk="renk"
      class="kpi-sparkline gizli-veri"
    />

    <div class="kpi-alt">
      <slot name="alt" />
    </div>
  </div>
</template>

<script setup>
import { computed, defineAsyncComponent } from 'vue'
// SparkLine, vue-chartjs'in ~180 KB'lik chart-vendor chunk'ini getirir. KPI
// karti her zaman gorunur ama sparkline cogu zaman bos olur (v-if), yani
// grafik kodu hic kullanilmiyor. Asenkron yukleme sayesinde bu chunk yalnizca
// sparkline gercekten cizildiginde indirilir.
const SparkLine = defineAsyncComponent(() => import('./SparkLine.vue'))
import { useSayac } from '../composables/useSayac.js'
import { formatCurrency } from '../utils/format.js'

const props = defineProps({
  baslik: { type: String, default: '' },
  deger: { type: [Number, String], default: 0 },
  ikon: { type: String, default: 'pi pi-chart-line' },
  renk: { type: String, default: 'var(--accent)' },
  /**
   * Semantik ton: ham hex yerine tema tokenini kullanir.
   * 'bilgi' | 'basari' | 'uyari' | 'tehlike'
   */
  ton: {
    type: String,
    default: null,
    validator: (v) => v === null || ['bilgi', 'basari', 'uyari', 'tehlike'].includes(v)
  },
  /** Yogun varyant: mobilde 3 kart yan yana sigacak kadar kompakt. */
  compact: { type: Boolean, default: false },
  trend: { type: Number, default: null },
  sparkline: { type: Array, default: () => [] },
  paraBirimi: { type: Boolean, default: true },
  // Trend rengi icin "iyi" yonu: maliyet/gecikme gibi metriklerde artis kotudur.
  trendIyiYonu: { type: String, default: 'yukari' } // 'yukari' | 'asagi'
})

/** Trend degeri iyi mi? Artis iyiyse trend>=0, dusus iyiyse trend<0 iyidir. */
const trendIyiMi = computed(() =>
  props.trendIyiYonu === 'asagi' ? props.trend < 0 : props.trend >= 0
)

const sayisalDeger = computed(() => Number(props.deger) || 0)
const { gosterilen } = useSayac(sayisalDeger)

/**
 * Ikon rengi: semantik `ton` varsa stil uygulanmaz (CSS tokenlari devrede).
 * Ham `renk` verildiginde (eski kullanim) ayni gorunum korunur.
 */
const ikonStili = computed(() => {
  if (props.ton) return null
  const renk = props.renk || 'var(--accent)'
  return {
    background: renk.startsWith('#')
      ? `${renk}22`
      : `color-mix(in srgb, ${renk} 15%, transparent)`,
    color: renk
  }
})

const bicimliDeger = computed(() =>
  props.paraBirimi
    ? formatCurrency(gosterilen.value)
    : Math.round(gosterilen.value).toLocaleString('tr-TR')
)
</script>

<style scoped>
.kpi-kart {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-5) var(--space-5);
  border-radius: var(--radius-lg);
  background:
    linear-gradient(180deg, var(--bg-muted), transparent 60%),
    var(--bg-card);
  border: 1px solid var(--border);
  box-shadow: var(--elev-1);
  transition: transform var(--dur-base) var(--ease-standard),
    box-shadow var(--dur-base) var(--ease-standard), border-color var(--dur-base) var(--ease-standard);
  overflow: hidden;
}
.kpi-kart:hover {
  transform: translateY(-3px);
  box-shadow: var(--elev-2);
  border-color: var(--accent-border);
}
/* Semantik tonlar: ham hex yerine tema tokenlari. */
.kpi-kart--bilgi {
  --kpi-ton: var(--info-text);
  --kpi-ton-zemin: var(--info-soft);
}
.kpi-kart--basari {
  --kpi-ton: var(--success-text);
  --kpi-ton-zemin: var(--success-soft);
}
.kpi-kart--uyari {
  --kpi-ton: var(--warning-text);
  --kpi-ton-zemin: var(--warning-soft);
}
.kpi-kart--tehlike {
  --kpi-ton: var(--danger-text);
  --kpi-ton-zemin: var(--danger-soft);
}
.kpi-kart--bilgi .kpi-ikon,
.kpi-kart--basari .kpi-ikon,
.kpi-kart--uyari .kpi-ikon,
.kpi-kart--tehlike .kpi-ikon {
  background: var(--kpi-ton-zemin);
  color: var(--kpi-ton);
}
/* Kompakt (mobil yogunluk): ikon yok, etiket ustte, deger altta. */
.kpi-kart--kompakt {
  padding: var(--space-4);
  gap: var(--space-1);
  min-height: var(--kpi-kompakt-yukseklik);
  justify-content: center;
}
.kpi-kart--kompakt:hover {
  transform: none;
}
.kpi-kart--kompakt .kpi-ikon {
  display: none;
}
.kpi-kart--kompakt .kpi-baslik {
  font-size: var(--font-xs);
  white-space: normal;
  line-height: 1.25;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.kpi-kart--kompakt .kpi-deger {
  font-size: var(--kpi-kompakt-deger);
  font-weight: var(--weight-bold);
}
.kpi-kart--kompakt .kpi-alt {
  display: none;
}
/* 381-460 px: uc kart yan yana kalir ama deger 16px'te sigmiyor (ornek
   "₺1.024.830,50"); yalnizca bu dar bantta bir kademe kucultulur. */
@media (min-width: 381px) and (max-width: 460px) {
  .kpi-kart--kompakt .kpi-deger {
    font-size: var(--kpi-kompakt-deger-dar);
  }
}
.kpi-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}
.kpi-ikon {
  width: 30px;
  height: 30px;
  border-radius: var(--radius-md);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-lg);
  flex-shrink: 0;
}
.kpi-baslik {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.kpi-trend {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  padding: 2px var(--space-2);
  border-radius: var(--radius-pill);
  flex-shrink: 0;
}
.kpi-trend.yukselis {
  color: var(--success-on-soft);
  background: var(--success-soft);
}
.kpi-trend.dusus {
  color: var(--danger-on-soft);
  background: var(--danger-soft);
}
.kpi-trend i {
  font-size: var(--font-xs);
}
.kpi-deger {
  font-size: var(--kpi-deger);
  font-weight: var(--weight-bold);
  letter-spacing: -0.02em;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.kpi-sparkline {
  margin-top: var(--space-1);
}
.kpi-alt {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
@media (prefers-reduced-motion: reduce) {
  .kpi-kart,
  .kpi-kart:hover {
    transition: none;
    transform: none;
  }
}
</style>
