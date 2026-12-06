<template>
  <section
    class="saha-ozet"
    data-test="saha-ozet-kartlari"
    :aria-label="t('sahaPortali.bugun')"
  >
    <h2 class="saha-ozet-baslik">
      {{ t('sahaPortali.bugun') }}
    </h2>

    <div
      v-if="yukleniyor && !ozet"
      class="saha-ozet-izgara"
      aria-hidden="true"
    >
      <span
        v-for="n in 4"
        :key="`saha-ozet-iskelet-${n}`"
        class="saha-ozet-iskelet"
      />
    </div>

    <div
      v-else
      class="saha-ozet-izgara"
    >
      <button
        type="button"
        class="saha-ozet-kart"
        data-test="saha-ozet-teslimat"
        @click="emit('sec', 'teslimat')"
      >
        <span class="saha-ozet-ust">
          <span
            class="saha-ozet-ikon"
            aria-hidden="true"
          >
            <i class="pi pi-truck" />
          </span>
          {{ t('sahaPortali.bugunTeslimat') }}
        </span>
        <strong class="saha-ozet-deger">{{ teslimatAktif }}</strong>
        <span class="saha-ozet-alt">
          {{ t('sahaPortali.bugunTeslimEdilen', { n: teslimEdilen }) }}
          <template v-if="geciken > 0">
            · <span class="saha-ozet-kritik">{{ t('sahaPortali.bugunGeciken', { n: geciken }) }}</span>
          </template>
        </span>
      </button>

      <button
        type="button"
        class="saha-ozet-kart"
        data-test="saha-ozet-ziyaret"
        @click="emit('sec', 'ziyaret')"
      >
        <span class="saha-ozet-ust">
          <span
            class="saha-ozet-ikon"
            aria-hidden="true"
          >
            <i class="pi pi-map-marker" />
          </span>
          {{ t('sahaPortali.bugunZiyaret') }}
        </span>
        <strong class="saha-ozet-deger">{{ ziyaret }}</strong>
        <span class="saha-ozet-alt">{{ sonZiyaret }}</span>
      </button>

      <button
        type="button"
        class="saha-ozet-kart"
        data-test="saha-ozet-talepler"
        @click="emit('sec', 'talepler')"
      >
        <span class="saha-ozet-ust">
          <span
            class="saha-ozet-ikon"
            aria-hidden="true"
          >
            <i class="pi pi-inbox" />
          </span>
          {{ t('sahaPortali.bugunTalepler') }}
        </span>
        <strong class="saha-ozet-deger">{{ talepToplam }}</strong>
        <span class="saha-ozet-alt">
          {{ t('sahaPortali.bugunBekleyenIzin', { n: bekleyenIzin }) }}
          · {{ t('sahaPortali.bugunBekleyenMasraf', { n: bekleyenMasraf }) }}
        </span>
      </button>

      <button
        type="button"
        class="saha-ozet-kart"
        data-test="saha-ozet-tahsilat"
        @click="emit('sec', 'tahsilat')"
      >
        <span class="saha-ozet-ust">
          <span
            class="saha-ozet-ikon"
            aria-hidden="true"
          >
            <i class="pi pi-money-bill" />
          </span>
          {{ t('sahaPortali.tahsilat') }}
        </span>
        <strong
          class="saha-ozet-deger saha-ozet-deger--para"
          :title="formatPara(tahsilat)"
        >{{
          formatPara(tahsilat)
        }}</strong>
        <span class="saha-ozet-alt">{{ t('sahaPortali.buOturum') }}</span>
      </button>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatPara, formatTarih } from '../../utils/format.js'

const props = defineProps({
  ozet: { type: Object, default: null },
  yukleniyor: { type: Boolean, default: false },
  /** Bu oturumda sahada alınan tahsilat toplamı (yalnız yerel sayaç). */
  tahsilat: { type: Number, default: 0 }
})

const emit = defineEmits(['sec'])
const { t } = useI18n()

const teslimat = computed(() => props.ozet?.teslimat || {})
const teslimatAktif = computed(() => Number(teslimat.value.bekleyen || 0) + Number(teslimat.value.yolda || 0))
const teslimEdilen = computed(() => Number(teslimat.value.bugunTeslimEdilen || 0))
const geciken = computed(() => Number(teslimat.value.geciken || 0))
const ziyaret = computed(() => Number(props.ozet?.ziyaret?.bugun || 0))
const bekleyenIzin = computed(() => Number(props.ozet?.talepler?.bekleyenIzin || 0))
const bekleyenMasraf = computed(() => Number(props.ozet?.talepler?.bekleyenMasraf || 0))
const talepToplam = computed(() => bekleyenIzin.value + bekleyenMasraf.value)

/** Son ziyaret tarihi; kayıt yoksa kart ipucusu boş kalmaz. */
const sonZiyaret = computed(() => {
  const ham = props.ozet?.ziyaret?.sonZiyaretTarihi
  if (!ham) return t('sahaPortali.bugun')
  return t('sahaPortali.sonZiyaretTarihi', { tarih: formatTarih(ham) })
})
</script>

<style scoped>
.saha-ozet {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.saha-ozet-baslik {
  margin: 0;
  padding: 0 var(--space-1);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--text-muted);
}
.saha-ozet-izgara {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  min-width: 0;
}
.saha-ozet-kart {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-height: 78px;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard);
}
.saha-ozet-kart:hover {
  border-color: var(--accent-border);
  background: var(--bg-muted);
}
.saha-ozet-kart:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.saha-ozet-ust {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.saha-ozet-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  width: 22px;
  height: 22px;
  border-radius: var(--radius-sm);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
}
.saha-ozet-deger {
  font-size: var(--font-2xl);
  font-weight: var(--weight-bold);
  line-height: 1.15;
  font-variant-numeric: tabular-nums;
  color: var(--text-primary);
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.saha-ozet-deger--para {
  font-size: var(--font-xl);
}
.saha-ozet-alt {
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.saha-ozet-kritik {
  color: var(--danger-text);
  font-weight: var(--weight-bold);
}
.saha-ozet-iskelet {
  height: 78px;
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
  animation: saha-ozet-nabiz 1.4s ease-in-out infinite;
}
@keyframes saha-ozet-nabiz {
  0%,
  100% {
    opacity: 0.55;
  }
  50% {
    opacity: 0.9;
  }
}
@media (max-width: 400px) {
  .saha-ozet-alt {
    white-space: normal;
    overflow: visible;
    text-overflow: clip;
    line-height: 1.3;
  }
}
@media (min-width: 900px) {
  .saha-ozet-izgara {
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: var(--space-4);
  }
}
@media (prefers-reduced-motion: reduce) {
  .saha-ozet-iskelet {
    animation: none;
  }
  .saha-ozet-kart {
    transition: none;
  }
}
</style>
