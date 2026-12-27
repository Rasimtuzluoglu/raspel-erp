<template>
  <PanelKart
    class="kokpit-bekleyen"
    data-test="kokpit-bekleyen-isler"
    boyut="kompakt"
    :baslik="t('dashboard.bekleyenIsler')"
    :aria-label="t('dashboard.bekleyenIsler')"
    :heading-level="3"
  >
    <template #ust>
      <span
        v-if="ogeSayisi > 0"
        class="bekleyen-rozet"
      >{{ ogeSayisi }}</span>
    </template>

    <div
      v-if="yukleniyor && ogeler.length === 0"
      class="bekleyen-iskeletler"
      aria-hidden="true"
    >
      <Skeleton
        v-for="n in 3"
        :key="`bekleyen-iskelet-${n}`"
        class="bekleyen-iskelet"
      />
    </div>

    <p
      v-else-if="ogeler.length === 0"
      class="bekleyen-bos"
      data-test="kokpit-bekleyen-bos"
    >
      <i
        class="pi pi-check-circle"
        aria-hidden="true"
      />
      {{ t('dashboard.bekleyenIsYok') }}
    </p>

    <ul
      v-else
      class="bekleyen-liste"
    >
      <li
        v-for="oge in gorunen"
        :key="oge.anahtar"
      >
        <button
          type="button"
          class="bekleyen-satir"
          :data-test="`bekleyen-oge-${oge.anahtar}`"
          @click="emit('oge-sec', oge)"
        >
          <span
            class="bekleyen-ikon"
            :class="seviyeSinifi(oge.seviye)"
            :data-test="`bekleyen-ikon-${oge.anahtar}`"
            aria-hidden="true"
          >
            <i :class="seviyeIkonu(oge.seviye)" />
          </span>
          <span class="sr-only">{{ seviyeEtiketi(oge.seviye) }}</span>
          <span class="bekleyen-metin">{{ etiket(oge) }}</span>
          <strong class="bekleyen-deger">{{ degerMetni(oge) }}</strong>
          <i
            class="pi pi-angle-right bekleyen-ok"
            aria-hidden="true"
          />
        </button>
      </li>
    </ul>

    <Button
      v-if="gizliSayi > 0"
      type="button"
      variant="outline"
      size="sm"
      class="bekleyen-tumu no-print h-auto focus-visible:ring-0"
      data-test="bekleyen-tumunu-gor"
      :aria-expanded="genisletildi"
      @click="genisletildi = !genisletildi"
    >
      <template v-if="genisletildi">
        {{ t('dashboard.akisDahaAz') }}
      </template>
      <template v-else>
        {{ t('dashboard.akisTumunuGor', { n: gizliSayi }) }}
      </template>
    </Button>

    <Button
      v-if="onayGorebilir"
      type="button"
      variant="outline"
      size="sm"
      class="bekleyen-alt no-print h-auto focus-visible:ring-0"
      data-test="bekleyen-onay-merkezi"
      @click="emit('onaylar')"
    >
      {{ t('dashboard.onayMerkezi') }}
      <i
        class="pi pi-arrow-right"
        aria-hidden="true"
      />
    </Button>
  </PanelKart>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import PanelKart from '../../PanelKart.vue'
import { formatPara } from '../../../utils/format.js'
import { useMobilEkran } from '../../../composables/useMobilEkran.js'

const props = defineProps({
  ogeler: { type: Array, default: () => [] },
  yukleniyor: { type: Boolean, default: false },
  paraBirimi: { type: String, default: 'TRY' },
  onayGorebilir: { type: Boolean, default: false }
})

const emit = defineEmits(['oge-sec', 'onaylar'])
const { t, te } = useI18n()

const ANAHTARLAR = {
  vadesiGecen: 'dashboard.kokpitKritikSeritVadesiGecen',
  kritikStok: 'dashboard.kokpitKritikSeritKritikStok',
  bekleyenOnay: 'dashboard.kokpitKritikSeritBekleyenOnay',
  // /api/dashboard/gorevler türleri (Bekleyen İşler kartı).
  VADESI_GECEN: 'dashboard.gorevTuruVadesiGecen',
  KRITIK_STOK: 'dashboard.gorevTuruKritikStok',
  ONAY_IZIN: 'dashboard.gorevTuruOnayIzin',
  ONAY_MASRAF: 'dashboard.gorevTuruOnayMasraf',
  ONAY_SATINALMA: 'dashboard.gorevTuruOnaySatinalma',
  ONAY_SIPARIS: 'dashboard.gorevTuruOnaySiparis',
  BEKLEYEN_TESLIMAT: 'dashboard.gorevTuruBekleyenTeslimat'
}

const mobil = useMobilEkran()
const genisletildi = ref(false)

const ogeSayisi = computed(() => props.ogeler.length)

/** Mobilde ilk 3 kalem; "Tümünü gör" ile tamamı. */
const gorunen = computed(() => (
  mobil.value && !genisletildi.value ? props.ogeler.slice(0, 3) : props.ogeler
))
const gizliSayi = computed(() => props.ogeler.length - gorunen.value.length)

const etiket = (oge) => {
  const anahtar = ANAHTARLAR[oge?.anahtar]
  return anahtar && te(anahtar) ? t(anahtar) : oge?.etiket || ''
}

const seviyeSinifi = (seviye) => {
  if (seviye === 'KRITIK') return 'bekleyen-ikon--kritik'
  if (seviye === 'WARN') return 'bekleyen-ikon--uyari'
  return 'bekleyen-ikon--bilgi'
}

const seviyeIkonu = (seviye) => {
  if (seviye === 'KRITIK') return 'pi pi-exclamation-circle'
  if (seviye === 'WARN') return 'pi pi-exclamation-triangle'
  return 'pi pi-info-circle'
}

const seviyeEtiketi = (seviye) => {
  if (seviye === 'KRITIK') return t('dashboard.bekleyenSeviyeKritik')
  if (seviye === 'WARN') return t('dashboard.bekleyenSeviyeUyari')
  return t('dashboard.bekleyenSeviyeBilgi')
}

const degerMetni = (oge) => {
  const adet = Number(oge?.adet)
  if (Number.isFinite(adet) && adet > 0) return String(adet)
  if (oge?.tutar !== null && oge?.tutar !== undefined) {
    return formatPara(oge.tutar, props.paraBirimi)
  }
  return '—'
}
</script>

<style scoped>
.kokpit-bekleyen.panel-kart {
  min-width: 0;
  height: auto;
  /* PanelKart kompakt karti ici boslugu (10px) kokpitte bir kademe siki. */
  gap: var(--space-3);
}
.bekleyen-rozet {
  min-width: 20px;
  padding: 1px 6px;
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-xs);
  font-weight: 600;
  text-align: center;
  font-variant-numeric: tabular-nums;
}
.bekleyen-liste {
  display: flex;
  flex-direction: column;
  flex: 0 1 auto;
  margin: 0;
  padding: 0;
  list-style: none;
}
.bekleyen-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  min-height: 44px;
  padding: 8px 6px;
  border: none;
  border-bottom: 1px solid var(--line-hairline, var(--border));
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
  border-radius: 0;
  transition: background var(--dur-fast) var(--ease-out);
}
.bekleyen-liste li:last-child .bekleyen-satir {
  border-bottom: none;
}
.bekleyen-satir:hover,
.bekleyen-satir:focus-visible {
  background: var(--surface-row-hover, var(--bg-muted));
  border-radius: var(--radius-md);
}
.bekleyen-satir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.bekleyen-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  border-radius: var(--radius-md);
  font-size: var(--font-md);
}
.bekleyen-ikon--kritik {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.bekleyen-ikon--uyari {
  background: var(--warning-soft);
  color: var(--warning-text);
}
.bekleyen-ikon--bilgi {
  background: var(--info-soft);
  color: var(--info-text);
}
.bekleyen-metin {
  flex: 1;
  min-width: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bekleyen-deger {
  font-size: var(--font-md);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  color: var(--text-primary);
}
.bekleyen-ok {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.bekleyen-bos {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 6px 2px;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.bekleyen-alt {
  display: inline-flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  width: 100%;
  min-height: 36px;
  margin-top: auto;
  padding: var(--space-2) 2px;
  border: 0;
  border-top: 1px solid var(--line-hairline, var(--border));
  border-radius: 0;
  background: transparent;
  box-shadow: none;
  color: var(--accent-text);
  font-size: var(--font-md);
  font-weight: 500;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-out);
}
.bekleyen-tumu {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  min-height: 36px;
  padding: var(--space-2) var(--space-3);
  border: 0;
  border-top: 1px solid var(--line-hairline, var(--border));
  border-radius: 0;
  background: transparent;
  box-shadow: none;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: 500;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-out);
}
.bekleyen-tumu:hover,
.bekleyen-tumu:focus-visible {
  color: var(--accent-text);
}
.bekleyen-alt:hover,
.bekleyen-alt:focus-visible {
  color: var(--accent-text);
  text-decoration: underline;
}
.bekleyen-tumu:focus-visible,
.bekleyen-alt:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.bekleyen-iskeletler {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.bekleyen-iskelet {
  height: 46px;
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  animation: bekleyen-nabiz 1.4s ease-in-out infinite;
}
@keyframes bekleyen-nabiz {
  0%,
  100% {
    opacity: 0.55;
  }
  50% {
    opacity: 0.9;
  }
}
/* Dokunmatik isaretci: satirlar, "Tumunu gor" ve onay merkezi 44px hedefe cikar. */
@media (pointer: coarse) {
  .bekleyen-satir,
  .bekleyen-tumu,
  .bekleyen-alt {
    min-height: 44px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .bekleyen-iskelet {
    animation: none;
  }
  .bekleyen-satir {
    transition: none;
  }
}
</style>
