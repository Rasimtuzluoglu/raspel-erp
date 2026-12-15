<template>
  <component
    :is="to ? 'router-link' : 'div'"
    :to="to || undefined"
    class="metrik-kutu"
    :class="[
      `metrik-kutu--${ton}`,
      {
        'metrik-kutu--kritik': kritik,
        'metrik-kutu--link': !!to,
        'metrik-kutu--buyuk': boyut === 'buyuk'
      }
    ]"
    :data-test="dataTest"
  >
    <div class="metrik-kutu-ust">
      <span class="metrik-kutu-etiket">{{ etiket }}</span>
      <i
        v-if="kritik"
        class="pi pi-exclamation-triangle metrik-kutu-kritik"
        :title="kritikEtiket"
        :aria-label="kritikEtiket"
        role="img"
      />
      <span
        v-if="ikon"
        class="metrik-kutu-ikon"
        :class="ikon"
        aria-hidden="true"
      />
    </div>

    <strong class="metrik-kutu-deger gizli-veri">{{ bicimliDeger }}</strong>

    <div
      v-if="degisimVar"
      class="metrik-kutu-alt"
    >
      <span
        class="metrik-kutu-degisim"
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
        class="metrik-kutu-alt-etiket"
      >{{ altEtiket }}</span>
    </div>

    <MikroGrafik
      v-if="sparklineVar"
      :tip="grafikTip"
      :seriler="sparkline"
      :renk="sparklineRengi"
      :yukseklik="sparklineYukseklik"
      aria-hidden="true"
      class="metrik-kutu-sparkline"
    />
  </component>
</template>

<script setup>
import { computed } from 'vue'
import { formatPara } from '../../../utils/format.js'
import MikroGrafik from './MikroGrafik.vue'
import { useSayacSayi } from './useSayacSayi.js'

const props = defineProps({
  etiket: { type: String, required: true },
  deger: { type: [Number, String], default: null },
  degisimYuzde: { type: [Number, String], default: null },
  sparkline: { type: Array, default: () => [] },
  kritik: { type: Boolean, default: false },
  ters: { type: Boolean, default: false },
  to: { type: [Object, String], default: null },
  bicim: { type: String, default: 'para' },
  paraBirimi: { type: String, default: 'TRY' },
  altEtiket: { type: String, default: '' },
  kritikEtiket: { type: String, default: 'Kritik' },
  degisimEtiketi: { type: String, default: '' },
  dataTest: { type: String, default: 'metrik-kutu' },
  boyut: {
    type: String,
    default: 'normal',
    validator: (deger) => ['normal', 'buyuk'].includes(deger)
  },
  sparklineYukseklik: { type: Number, default: 32 },
  grafikTip: { type: String, default: 'sparkline' },
  ikon: { type: String, default: '' },
  ton: {
    type: String,
    default: 'notr',
    validator: (deger) => ['notr', 'vurgu', 'bilgi'].includes(deger)
  }
})

const sparklineRengi = computed(() => (props.ton === 'bilgi' ? 'var(--info)' : 'var(--accent)'))

const sayisalDeger = computed(() => {
  if (props.deger === null || props.deger === undefined || props.deger === '') return null
  const sayi = Number(props.deger)
  return Number.isFinite(sayi) ? sayi : null
})

const { gorunen: gosterilenDeger } = useSayacSayi(sayisalDeger)

const bicimliDeger = computed(() => {
  const deger = gosterilenDeger.value
  if (deger === null || deger === undefined) return '—'
  if (props.bicim === 'yuzde') {
    return `${deger.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}%`
  }
  if (props.bicim === 'sayi') {
    return deger.toLocaleString('tr-TR', { maximumFractionDigits: 0 })
  }
  return formatPara(deger, props.paraBirimi)
})

const degisimSayisi = computed(() => {
  if (props.degisimYuzde === null || props.degisimYuzde === undefined) return null
  const sayi = Number(props.degisimYuzde)
  return Number.isFinite(sayi) ? sayi : null
})

const degisimVar = computed(() => degisimSayisi.value !== null)

const degisimMetni = computed(() => {
  if (degisimSayisi.value === null) return ''
  const isaret = degisimSayisi.value > 0 ? '+' : ''
  return `${isaret}${degisimSayisi.value.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}%`
})

const degisimSinifi = computed(() => {
  if (degisimSayisi.value === null || degisimSayisi.value === 0) return 'metrik-kutu-degisim--notr'
  const olumlu = props.ters ? degisimSayisi.value < 0 : degisimSayisi.value > 0
  return olumlu ? 'metrik-kutu-degisim--iyi' : 'metrik-kutu-degisim--kotu'
})

const degisimIkonu = computed(() => {
  if (degisimSayisi.value === null || degisimSayisi.value === 0) return 'pi pi-minus'
  return degisimSayisi.value > 0 ? 'pi pi-arrow-up' : 'pi pi-arrow-down'
})

const sparklineVar = computed(() =>
  Array.isArray(props.sparkline) && props.sparkline.length > 1
)
</script>

<style scoped>
.metrik-kutu {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
  height: 100%;
  padding: var(--space-5);
  border: 1px solid var(--kokpit-kenar, var(--border));
  border-radius: var(--radius-lg);
  background: var(--kokpit-kpi-notr-bg, var(--bg-card));
  box-shadow: var(--kokpit-kart-golge);
  color: inherit;
  text-decoration: none;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    box-shadow var(--dur-fast) var(--ease-standard),
    transform var(--dur-fast) var(--ease-standard);
}
.metrik-kutu--vurgu {
  border-color: var(--kokpit-kpi-vurgu-kenar, var(--border));
  background: var(--kokpit-kpi-vurgu-bg, var(--bg-card));
}
.metrik-kutu--bilgi {
  border-color: var(--kokpit-kpi-bilgi-kenar, var(--border));
  background: var(--kokpit-kpi-bilgi-bg, var(--bg-card));
}
.metrik-kutu--link:hover,
.metrik-kutu--link:focus-visible {
  border-color: var(--accent-border);
  box-shadow: var(--elev-2);
  transform: translateY(-1px);
}
.metrik-kutu--link:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.metrik-kutu--kritik {
  border-color: var(--danger-border);
}
.metrik-kutu--kritik::before {
  content: '';
  position: absolute;
  inset: 0 auto 0 0;
  width: 2px;
  border-radius: var(--radius-md) 0 0 var(--radius-md);
  background: var(--danger);
}
.metrik-kutu-ust {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.metrik-kutu-ikon {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  margin-left: auto;
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.metrik-kutu--vurgu .metrik-kutu-ikon {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.metrik-kutu--bilgi .metrik-kutu-ikon {
  background: var(--info-soft);
  color: var(--info-text);
}
.metrik-kutu-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--kokpit-etiket);
  font-weight: 600;
  letter-spacing: 0.01em;
  color: var(--text-muted);
}
.metrik-kutu-kritik {
  flex-shrink: 0;
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.metrik-kutu-deger {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--kokpit-deger);
  font-weight: 700;
  line-height: 1.15;
  letter-spacing: -0.02em;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.metrik-kutu--buyuk {
  padding: var(--space-5) var(--space-6);
}
.metrik-kutu--buyuk .metrik-kutu-etiket {
  font-size: var(--font-xs);
}
.metrik-kutu--buyuk .metrik-kutu-deger {
  font-size: var(--kokpit-deger-buyuk);
  letter-spacing: -0.03em;
}
.metrik-kutu-alt {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  min-height: 16px;
}
.metrik-kutu-degisim {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  flex-shrink: 0;
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  font-size: var(--font-2xs);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.metrik-kutu-degisim i {
  font-size: var(--font-xs);
}
.metrik-kutu-degisim--iyi {
  background: var(--success-soft);
  color: var(--success-text);
}
.metrik-kutu-degisim--kotu {
  background: var(--danger-soft);
  color: var(--danger-text);
}
.metrik-kutu-degisim--notr {
  color: var(--text-muted);
}
.metrik-kutu-alt-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.metrik-kutu-sparkline {
  margin-top: auto;
  opacity: 1;
}
@media (max-width: 600px) {
  .metrik-kutu {
    padding: 10px 12px;
    gap: 4px;
  }
  .metrik-kutu-deger {
    font-size: var(--kokpit-deger);
  }
}
@media (prefers-reduced-motion: reduce) {
  .metrik-kutu {
    transition: none;
  }
  .metrik-kutu--link:hover,
  .metrik-kutu--link:focus-visible {
    transform: none;
  }
}
</style>
