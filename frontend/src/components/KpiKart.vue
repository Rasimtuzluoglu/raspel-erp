<template>
  <component
    :is="to ? 'router-link' : 'div'"
    :to="to || undefined"
    class="kpi-kart"
    :class="[
      `kpi-kart--${varyant}`,
      {
        'kpi-kart--kompakt': compact && !premium,
        'kpi-kart--buyuk': premium && boyut === 'buyuk',
        'kpi-kart--kritik': premium && kritik,
        'kpi-kart--link': premium && !!to
      },
      ton ? `kpi-kart--${ton}` : null
    ]"
    :data-test="dataTest || undefined"
  >
    <div class="kpi-ust">
      <template v-if="premium">
        <span class="kpi-baslik">{{ baslik }}</span>
        <i
          v-if="kritik"
          class="pi pi-exclamation-triangle kpi-kritik"
          :title="kritikEtiketMetni"
          :aria-label="kritikEtiketMetni"
          role="img"
        />
        <span
          v-if="ikon"
          class="kpi-ikon"
          aria-hidden="true"
        >
          <i :class="ikon" />
        </span>
      </template>
      <template v-else>
        <span
          v-if="ikon"
          class="kpi-ikon"
          :style="ikonStili"
        >
          <i :class="ikon" />
        </span>
        <span class="kpi-baslik">{{ baslik }}</span>
        <span
          v-if="trendVar"
          class="kpi-trend"
          :class="trendIyiMi ? 'yukselis' : 'dusus'"
          :title="$t('dashboard.gecenAyaGore')"
        >
          <i :class="trendDegeri >= 0 ? 'pi pi-arrow-up-right' : 'pi pi-arrow-down-right'" />
          {{ formatYuzde(Math.abs(trendDegeri), { minimumBasamak: 1, maksimumBasamak: 1 }) }}
        </span>
      </template>
    </div>

    <div class="kpi-deger gizli-veri">
      <slot name="deger">
        {{ bicimliDeger }}
      </slot>
    </div>

    <template v-if="premium">
      <MikroGrafik
        v-if="sparklineVar"
        :tip="grafikTip"
        :seriler="sparkline"
        :renk="sparklineRengi"
        :yukseklik="sparklineYukseklik"
        aria-hidden="true"
        class="kpi-sparkline"
      />
      <div
        v-if="premiumAltVar"
        class="kpi-alt kpi-alt--premium"
      >
        <template v-if="degisimVar">
          <span
            class="kpi-trend"
            :class="degisimSinifi"
          >
            <i
              :class="degisimIkonu"
              aria-hidden="true"
            />
            {{ degisimMetni }}
          </span>
          <span
            v-if="altEtiket"
            class="kpi-alt-etiket"
          >{{ altEtiket }}</span>
        </template>
        <slot name="alt" />
        <span
          v-if="karsilastirma"
          class="kpi-karsilastirma"
          :data-test="karsilastirmaTest || undefined"
        >{{ karsilastirma }}</span>
      </div>
    </template>

    <template v-else>
      <SparkLine
        v-if="sparklineVar"
        :veriler="sparkline"
        :renk="renk"
        class="kpi-sparkline gizli-veri"
      />
      <div class="kpi-alt">
        <slot name="alt" />
      </div>
    </template>
  </component>
</template>

<script setup>
import { computed, defineAsyncComponent, useSlots } from 'vue'
// SparkLine, vue-chartjs'in ~180 KB'lik chart-vendor chunk'ini getirir. KPI
// karti her zaman gorunur ama sparkline cogu zaman bos olur (v-if), yani
// grafik kodu hic kullanilmiyor. Asenkron yukleme sayesinde bu chunk yalnizca
// sparkline gercekten cizildiginde indirilir. Premium varyant hafif SVG
// MikroGrafik kullanir; chart-vendor chunk'ina ihtiyac duymaz.
const SparkLine = defineAsyncComponent(() => import('./SparkLine.vue'))
import MikroGrafik from './dashboard/kokpit/MikroGrafik.vue'
import { useSayacSayi } from '../composables/useSayac.js'
import { formatCurrency, formatPara, formatSayi, formatYuzde } from '../utils/format.js'
import i18n from '../i18n.js'

const props = defineProps({
  baslik: { type: String, default: '' },
  deger: { type: [Number, String], default: 0 },
  ikon: { type: String, default: 'pi pi-chart-line' },
  renk: { type: String, default: 'var(--accent)' },
  /**
   * Semantik ton: ham hex yerine tema tokenini kullanir.
   * Standart + premium ortak tonlar: 'vurgu' | 'bilgi' | 'basari' | 'uyari' | 'tehlike' | 'notr'
   */
  ton: {
    type: String,
    default: null,
    validator: (v) => v === null || ['bilgi', 'basari', 'uyari', 'tehlike', 'vurgu', 'notr'].includes(v)
  },
  /** Yogun varyant: mobilde 3 kart yan yana sigacak kadar kompakt. */
  compact: { type: Boolean, default: false },
  /**
   * Görünüm: `standart` mevcut KpiKart düzeni (29 sayfa); `premium`
   * dashboard KPI düzeni (tonlu yüzey, büyük değer, delta çipi, SVG sparkline).
   */
  varyant: {
    type: String,
    default: 'standart',
    validator: (v) => ['standart', 'premium'].includes(v)
  },
  boyut: {
    type: String,
    default: 'normal',
    validator: (v) => ['normal', 'buyuk'].includes(v)
  },
  trend: { type: Number, default: null },
  degisimYuzde: { type: [Number, String], default: null },
  ters: { type: Boolean, default: false },
  kritik: { type: Boolean, default: false },
  kritikEtiket: { type: String, default: '' },
  sparkline: { type: Array, default: () => [] },
  sparklineYukseklik: { type: Number, default: 32 },
  grafikTip: { type: String, default: 'sparkline' },
  /** Eski API: boolean (TRUE -> formatCurrency, FALSE -> tam sayi). Dashboard string kod gonderir. */
  paraBirimi: { type: [Boolean, String], default: true },
  /** Premium dashboard bicimi: 'para' | 'yuzde' | 'sayi'. Bosken eski davranis korunur. */
  bicim: { type: String, default: null },
  altEtiket: { type: String, default: '' },
  degisimEtiketi: { type: String, default: '' },
  /** Donem karsilastirma satiri (or. "Önceki dönem: 8.000,00 ₺ · +%29,6"). */
  karsilastirma: { type: String, default: '' },
  /** Karsilastirma satirinin data-test degeri (kart basina). */
  karsilastirmaTest: { type: String, default: null },
  to: { type: [Object, String], default: null },
  dataTest: { type: String, default: null },
  // Trend rengi icin "iyi" yonu: maliyet/gecikme gibi metriklerde artis kotudur.
  trendIyiYonu: { type: String, default: 'yukari' } // 'yukari' | 'asagi'
})

const slots = useSlots()
const premium = computed(() => props.varyant === 'premium')

const kritikEtiketMetni = computed(() =>
  props.kritikEtiket || i18n.global.t('common.kritik')
)

const degerSayisi = computed(() => {
  if (props.deger === null || props.deger === undefined || props.deger === '') {
    return premium.value ? null : 0
  }
  const sayi = Number(props.deger)
  return Number.isFinite(sayi) ? sayi : (premium.value ? null : 0)
})
// Canli yenilemede sayac her seferinde bastan akmasin: yalnizca ilk deger animasyonlu.
const { gorunen } = useSayacSayi(degerSayisi, { sadeceIlkAnimasyon: true })

const paraKodu = computed(() => (typeof props.paraBirimi === 'string' ? props.paraBirimi : 'TRY'))

const bicim = computed(() => {
  if (props.bicim) return props.bicim
  if (typeof props.paraBirimi === 'string') return 'para'
  return props.paraBirimi ? 'legacyPara' : 'sayi'
})

const bicimliDeger = computed(() => {
  const deger = gorunen.value
  if (deger === null || deger === undefined) return '—'
  if (bicim.value === 'yuzde') {
    return formatYuzde(deger, { maksimumBasamak: 1 })
  }
  if (bicim.value === 'sayi') {
    return formatSayi(Math.round(deger), { maximumFractionDigits: 0 })
  }
  if (bicim.value === 'para') {
    return formatPara(deger, paraKodu.value)
  }
  return formatCurrency(deger)
})

const trendVar = computed(() => props.trend !== null && props.trend !== undefined)
const trendDegeri = computed(() => Number(props.trend) || 0)

/** Trend degeri iyi mi? Artis iyiyse trend>=0, dusus iyiyse trend<0 iyidir. */
const trendIyiMi = computed(() =>
  props.trendIyiYonu === 'asagi' ? props.trend < 0 : props.trend >= 0
)

const hamDegisim = computed(() => {
  const ham = props.degisimYuzde !== null && props.degisimYuzde !== undefined ? props.degisimYuzde : props.trend
  if (ham === null || ham === undefined || ham === '') return null
  const sayi = Number(ham)
  return Number.isFinite(sayi) ? sayi : null
})
const degisimVar = computed(() => hamDegisim.value !== null)

const degisimMetni = computed(() => {
  const sayi = hamDegisim.value
  if (sayi === null) return ''
  return formatYuzde(sayi, { isaret: true, maksimumBasamak: 1 })
})

const degisimSinifi = computed(() => {
  const sayi = hamDegisim.value
  if (sayi === null || sayi === 0) return 'kpi-trend--notr'
  const olumlu = props.ters ? sayi < 0 : sayi > 0
  return olumlu ? 'kpi-trend--iyi' : 'kpi-trend--kotu'
})

const degisimIkonu = computed(() => {
  const sayi = hamDegisim.value
  if (sayi === null || sayi === 0) return 'pi pi-minus'
  return sayi > 0 ? 'pi pi-arrow-up' : 'pi pi-arrow-down'
})

const sparklineVar = computed(() => Array.isArray(props.sparkline) && props.sparkline.length > 1)
const sparklineRengi = computed(() => {
  if (!premium.value) return props.renk
  return props.ton === 'bilgi' ? 'var(--info)' : props.renk
})

/**
 * Ikon rengi: semantik `ton` varsa stil uygulanmaz (CSS tokenlari devrede).
 * Ham `renk` verildiginde (eski kullanim) ayni gorunum korunur.
 */
const ikonStili = computed(() => {
  if (props.ton || premium.value) return null
  const renk = props.renk || 'var(--accent)'
  return {
    background: renk.startsWith('#')
      ? `${renk}22`
      : `color-mix(in srgb, ${renk} 15%, transparent)`,
    color: renk
  }
})

const premiumAltVar = computed(() => degisimVar.value || !!props.karsilastirma || !!slots.alt)
</script>

<style scoped>
.kpi-kart {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-5) var(--space-5);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  border: 1px solid var(--border);
  box-shadow: var(--shadow-kart);
  color: inherit;
  text-decoration: none;
  transition: box-shadow var(--dur-base) var(--ease-standard), border-color var(--dur-base) var(--ease-standard);
  overflow: hidden;
}
.kpi-kart:hover {
  transform: none;
  box-shadow: var(--shadow-kart);
  border-color: var(--border-strong, var(--border));
}
/* Semantik tonlar: ham hex yerine tema tokenlari. */
.kpi-kart--vurgu {
  --kpi-ton: var(--accent-text);
  --kpi-ton-zemin: var(--accent-soft);
}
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
.kpi-kart--notr {
  --kpi-ton: var(--text-secondary);
  --kpi-ton-zemin: var(--bg-muted);
}
.kpi-kart--vurgu .kpi-ikon,
.kpi-kart--bilgi .kpi-ikon,
.kpi-kart--basari .kpi-ikon,
.kpi-kart--uyari .kpi-ikon,
.kpi-kart--tehlike .kpi-ikon,
.kpi-kart--notr .kpi-ikon {
  background: var(--kpi-ton-zemin);
  color: var(--kpi-ton);
}

/* --- Premium (dashboard) varyanti ------------------------------------------ */
.kpi-kart--premium {
  height: 100%;
  min-width: 0;
  gap: var(--space-3);
  border-color: var(--surface-border, var(--border));
  background: var(--kpi-notr-bg, var(--bg-card));
  box-shadow: var(--surface-shadow);
}
.kpi-kart--premium:hover {
  transform: none;
  border-color: var(--surface-border, var(--border));
  box-shadow: var(--surface-shadow);
}
.kpi-kart--premium.kpi-kart--vurgu {
  border-color: var(--kpi-vurgu-kenar, var(--border));
  background: var(--kpi-vurgu-bg, var(--bg-card));
}
.kpi-kart--premium.kpi-kart--bilgi {
  border-color: var(--kpi-bilgi-kenar, var(--border));
  background: var(--kpi-bilgi-bg, var(--bg-card));
}
.kpi-kart--premium.kpi-kart--notr {
  border-color: var(--surface-border, var(--border));
  background: var(--kpi-notr-bg, var(--bg-card));
}
.kpi-kart--premium.kpi-kart--link:hover,
.kpi-kart--premium.kpi-kart--link:focus-visible {
  border-color: var(--border-strong, var(--border));
  box-shadow: var(--surface-shadow);
  transform: none;
}
.kpi-kart--premium:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.kpi-kart--premium.kpi-kart--kritik {
  border-color: var(--danger-border);
}
.kpi-kart--premium.kpi-kart--kritik::before {
  content: '';
  position: absolute;
  inset: 0 auto 0 0;
  width: 2px;
  border-radius: var(--radius-md) 0 0 var(--radius-md);
  background: var(--danger);
}
.kpi-kart--premium.kpi-kart--buyuk {
  padding: var(--space-5) var(--space-6);
}
.kpi-kart--premium .kpi-ust {
  gap: var(--space-2);
}
.kpi-kart--premium .kpi-baslik {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  min-width: 0;
  font-size: var(--kpi-label);
  font-weight: 600;
  letter-spacing: 0.01em;
  color: var(--text-muted);
}
.kpi-kart--premium .kpi-ikon {
  width: 24px;
  height: 24px;
  margin-left: auto;
  flex-shrink: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-muted);
  font-size: var(--font-md);
}
.kpi-kart--premium.kpi-kart--vurgu .kpi-ikon {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.kpi-kart--premium.kpi-kart--bilgi .kpi-ikon {
  background: var(--info-soft);
  color: var(--info-text);
}
.kpi-kart--premium.kpi-kart--notr .kpi-ikon {
  background: var(--bg-muted);
  color: var(--text-secondary);
}
.kpi-kritik {
  flex-shrink: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.kpi-kart--premium .kpi-deger {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--kpi-value);
  font-weight: var(--weight-semibold);
  line-height: 1.1;
  letter-spacing: var(--tracking-title, -0.02em);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.kpi-kart--premium.kpi-kart--buyuk .kpi-deger {
  font-size: var(--kpi-value-hero);
  letter-spacing: var(--tracking-display, -0.03em);
}
.kpi-kart--premium .kpi-alt {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  min-height: 16px;
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kpi-kart--premium .kpi-trend {
  gap: var(--space-1);
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  font-size: var(--font-2xs);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.kpi-kart--premium .kpi-trend i {
  font-size: var(--font-xs);
}
.kpi-kart--premium .kpi-trend--iyi {
  background: var(--success-soft);
  color: var(--success-text);
}
.kpi-kart--premium .kpi-trend--kotu {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.kpi-kart--premium .kpi-trend--notr {
  background: var(--bg-muted);
  color: var(--text-muted);
}
.kpi-alt-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kpi-karsilastirma {
  flex-basis: 100%;
  min-width: 0;
  font-size: var(--font-xs);
  line-height: 1.35;
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.kpi-kart--premium .kpi-sparkline {
  margin-top: auto;
  opacity: 1;
}

/* Kompakt (mobil 2 sutun): ikon yok, etiket ustte, deger altta.
   Baslik alani iki satira rezerve edilir; tek/iki satirli basliklarda deger
   ayni hizada kalir. Deger tasarsa kesilir, kart disina cikmaz. */
.kpi-kart--kompakt {
  padding: var(--space-4);
  gap: var(--space-1);
  min-height: var(--kpi-kompakt-yukseklik);
  justify-content: center;
}
.kpi-kart--kompakt:hover {
  transform: none;
}
.kpi-kart--kompakt .kpi-ust {
  align-items: flex-start;
  min-height: calc(var(--font-xs) * 2.5);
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
  overflow-wrap: anywhere;
}
.kpi-kart--kompakt .kpi-deger {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--kpi-kompakt-deger);
  font-weight: var(--weight-bold);
  line-height: 1.15;
}
.kpi-kart--kompakt .kpi-alt {
  display: none;
}
/* 320-359 px: iki sutunlu gridde uzun tutarlar (or. "1.021.950,50 ₺")
   16px'te tasmasin; yalnizca bu dar bantta bir kademe kucultulur. */
@media (max-width: 359px) {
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
@media (max-width: 600px) {
  .kpi-kart--premium {
    padding: var(--space-4) var(--space-5);
    gap: var(--space-1);
  }
  .kpi-kart--premium .kpi-deger {
    font-size: var(--kpi-value);
  }
  .kpi-kart--premium.kpi-kart--buyuk .kpi-deger {
    font-size: var(--text-kpi-lg, var(--font-2xl));
  }
}
@media (prefers-reduced-motion: reduce) {
  .kpi-kart,
  .kpi-kart:hover,
  .kpi-kart--premium.kpi-kart--link:hover,
  .kpi-kart--premium.kpi-kart--link:focus-visible {
    transition: none;
    transform: none;
  }
}
</style>
