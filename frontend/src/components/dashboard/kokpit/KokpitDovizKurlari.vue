<template>
  <PanelKart
    class="doviz-kart"
    data-test="kokpit-doviz-kurlari"
    boyut="kompakt"
    :baslik="t('dashboard.kokpitDovizKurlari')"
    :aria-label="t('dashboard.kokpitDovizKurlari')"
    :aria-busy="iskelet ? 'true' : undefined"
  >
    <template #ust>
      <Button
        type="button"
        variant="outline"
        size="sm"
        class="doviz-kart-btn shadow-none focus-visible:ring-0"
        data-test="kokpit-doviz-cevirici"
        :title="t('dashboard.kokpitDovizCevirici')"
        :aria-label="t('dashboard.kokpitDovizCevirici')"
        @click="emit('cevirici')"
      >
        <i
          class="pi pi-calculator"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitDovizCevirici') }}</span>
      </Button>
      <Button
        v-if="yenileyebilir"
        type="button"
        variant="outline"
        size="sm"
        class="doviz-kart-btn shadow-none focus-visible:ring-0"
        data-test="kokpit-doviz-yenile"
        :disabled="dovizStore.loading"
        :aria-busy="dovizStore.loading ? 'true' : undefined"
        :title="t('dashboard.kokpitDovizYenile')"
        :aria-label="t('dashboard.kokpitDovizYenile')"
        @click="kurlariYenile"
      >
        <i
          class="pi pi-refresh"
          :class="{ 'pi-spin': dovizStore.loading }"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitDovizYenile') }}</span>
      </Button>
    </template>

    <div
      v-if="iskelet"
      class="doviz-grid"
      aria-hidden="true"
      data-test="kokpit-doviz-iskelet"
    >
      <Skeleton
        v-for="n in 4"
        :key="`doviz-iskelet-${n}`"
        class="doviz-iskelet"
      />
    </div>

    <p
      v-else-if="satirlar.length === 0"
      class="doviz-bos"
      role="status"
      data-test="kokpit-doviz-bos"
    >
      <i
        class="pi pi-info-circle"
        aria-hidden="true"
      />
      {{ bayat ? t('dashboard.kokpitDovizHata') : t('dashboard.kokpitDovizBos') }}
    </p>

    <template v-else>
      <div class="doviz-grid">
        <article
          v-for="satir in satirlar"
          :key="satir.kod"
          class="doviz-satir"
          :data-test="`kokpit-doviz-${satir.kod}`"
        >
          <header class="doviz-satir-ust">
            <span class="doviz-kod">{{ satir.kod }}</span>
            <span
              class="doviz-ad"
              :title="satir.ad"
            >{{ satir.ad }}</span>
          </header>
          <dl class="doviz-kurlar">
            <div class="doviz-kur">
              <dt>{{ t('dashboard.kokpitDovizAlis') }}</dt>
              <dd>{{ formatPara(satir.alis, 'TRY') }}</dd>
            </div>
            <div class="doviz-kur">
              <dt>{{ t('dashboard.kokpitDovizSatis') }}</dt>
              <dd>{{ formatPara(satir.satis, 'TRY') }}</dd>
            </div>
          </dl>
        </article>
      </div>
    </template>

    <div
      v-if="bayat && !iskelet"
      class="doviz-bayat"
      role="status"
      data-test="kokpit-doviz-bayat"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ t('cmp.dovizBayat') }}</span>
    </div>

    <!-- Kaynak tek yerde (TCMB) + son güncelleme; her kur kutusunda tekrarlanmaz. -->
    <p
      v-if="!iskelet && (satirlar.length > 0 || bayat)"
      class="doviz-guncelleme"
    >
      <Badge
        variant="outline"
        class="doviz-kaynak"
        data-test="kokpit-doviz-kaynak"
      >
        {{ t('dashboard.kokpitDovizKaynak') }}
      </Badge>
      <template v-if="guncellemeMetni">
        <span aria-hidden="true">·</span>
        <span data-test="kokpit-doviz-guncelleme">
          {{ t('dashboard.kokpitDovizSonGuncelleme', { tarih: guncellemeMetni }) }}
        </span>
      </template>
    </p>
  </PanelKart>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import PanelKart from '../../PanelKart.vue'
import { useDovizStore } from '../../../stores/dovizStore.js'
import { useToastBildirim } from '../../../composables/useToastBildirim.js'
import { formatDate, formatDateTime, formatPara } from '../../../utils/format.js'

/**
 * Anasayfa "Doviz Kurlari" karti.
 *
 * Kaynak `dovizStore.kurlar`: API `dovizKodu/dovizAdi/alisKuru/satisKuru`
 * dondurur, eski/onbellek kayitlari `kod/ad/alisFiyati/satisFiyati` kullanir.
 * Iki bicim de desteklenir. Sifir/gecersiz kurlar gosterilmez.
 */
const ONCU_KODLAR = ['USD', 'EUR', 'GBP', 'GAU']

defineProps({
  /** Yenile butonu yalniz ADMIN/MUHASEBE rollerinde gorunur. */
  yenileyebilir: { type: Boolean, default: false }
})
const emit = defineEmits(['cevirici'])

const { t } = useI18n()
const dovizStore = useDovizStore()
const toast = useToastBildirim()

const kodAl = (kur) => String(kur?.dovizKodu || kur?.kod || '').toUpperCase()

const sayisalKur = (...adaylar) => {
  for (const aday of adaylar) {
    if (aday === null || aday === undefined || aday === '') continue
    const sayi = Number(aday)
    if (Number.isFinite(sayi) && sayi > 0) return sayi
  }
  return null
}

const hamKurlar = computed(() => (Array.isArray(dovizStore.kurlar) ? dovizStore.kurlar : []))

const satirlar = computed(() => {
  const sonuc = []
  for (const kod of ONCU_KODLAR) {
    const ham = hamKurlar.value.find((k) => kodAl(k) === kod)
    if (!ham) continue
    const alis = sayisalKur(ham.alisKuru, ham.alisFiyati)
    const satis = sayisalKur(ham.satisKuru, ham.satisFiyati)
    if (alis === null || satis === null) continue
    sonuc.push({
      kod,
      ad: ham.ad || ham.dovizAdi || kod,
      alis,
      satis
    })
  }
  return sonuc
})

const iskelet = computed(() => dovizStore.loading && !dovizStore.yuklendi)
const bayat = computed(() => Boolean(dovizStore.bayat))

const guncellemeMetni = computed(() => {
  const kayitliTarih = hamKurlar.value.find((k) => k?.tarih || k?.sonGuncelleme)
  if (kayitliTarih?.tarih) return formatDate(kayitliTarih.tarih)
  if (kayitliTarih?.sonGuncelleme) return formatDateTime(kayitliTarih.sonGuncelleme)
  return dovizStore.sonGuncelleme ? formatDateTime(dovizStore.sonGuncelleme) : ''
})

const kurlariYenile = async () => {
  if (dovizStore.loading) return
  try {
    await dovizStore.kurlariGuncelle()
  } catch {
    toast.hata(t('dashboard.kokpitDovizGuncellenemedi'))
    return
  }
  if (dovizStore.bayat) toast.hata(t('dashboard.kokpitDovizGuncellenemedi'))
  else toast.basarili(t('dashboard.kokpitDovizGuncellendi'))
}
</script>

<style scoped>
.doviz-kart {
  min-width: 0;
}
/* PanelKart basligi + aksiyon dugmeleri dar ekranda alt satira sarar. */
.doviz-kart :deep(.panel-kart-ust) {
  flex-wrap: wrap;
  row-gap: var(--space-2);
}
.doviz-kart :deep(.panel-kart-sag) {
  flex-wrap: wrap;
  row-gap: var(--space-2);
}
.doviz-kart-btn {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: 30px;
  padding: 0 var(--space-3);
  border: 0;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-sm);
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-out),
    color var(--dur-fast) var(--ease-out);
}
.doviz-kart-btn:hover,
.doviz-kart-btn:focus-visible {
  background: var(--bg-muted);
  color: var(--accent-text);
}
.doviz-kart-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
/* Sakin kur listesi: 2x2 kutu yerine sac teli satirlar. */
.doviz-grid {
  display: flex;
  flex-direction: column;
  justify-content: center;
  flex: 1 1 auto;
  gap: 0;
  min-width: 0;
}
.doviz-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  min-width: 0;
  padding: 9px 0;
  border: 0;
  border-bottom: 1px solid var(--line-hairline, var(--border));
  border-radius: 0;
  background: transparent;
}
.doviz-satir:last-child {
  border-bottom: 0;
}
.doviz-satir-ust {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 1px;
  min-width: 0;
}
.doviz-kod {
  flex: 0 0 auto;
  padding: 0;
  border-radius: 0;
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: 600;
  letter-spacing: 0;
}
.doviz-ad {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-weight: 500;
}
.doviz-kurlar {
  display: flex;
  flex-direction: row;
  gap: var(--space-5);
  margin: 0;
}
.doviz-kur {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 1px;
  min-width: 0;
}
.doviz-kur dt {
  flex: 0 0 auto;
  margin: 0;
  color: var(--text-muted);
  font-size: var(--text-overline, var(--font-2xs));
  font-weight: 500;
}
.doviz-kur dd {
  min-width: 0;
  margin: 0;
  white-space: nowrap;
  text-align: right;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.doviz-bayat {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-top: var(--space-2);
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: var(--warning-text);
  font-size: var(--font-xs);
  line-height: 1.4;
}
.doviz-bayat i {
  flex-shrink: 0;
  margin-top: 1px;
}
.doviz-bos {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.doviz-guncelleme {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin: var(--space-2) 0 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.doviz-kaynak {
  display: inline-flex;
  align-items: center;
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: var(--text-muted);
  font-size: var(--text-overline, var(--font-2xs));
  font-weight: 600;
  letter-spacing: var(--tracking-overline, 0.06em);
  text-transform: uppercase;
}
.doviz-iskelet {
  display: block;
  height: 38px;
  margin-bottom: 12px;
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  animation: doviz-nabiz 1.4s ease-in-out infinite;
}
@keyframes doviz-nabiz {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.9;
  }
}
@media (hover: hover) and (pointer: fine) {
  .doviz-kart-btn:hover {
    border-color: var(--accent-border);
    color: var(--accent-text);
  }
}
@media (pointer: coarse) {
  .doviz-kart-btn {
    min-height: var(--dokunma-hedef);
  }
}
@media (prefers-reduced-motion: reduce) {
  .doviz-kart-btn {
    transition: none;
  }
  .doviz-iskelet {
    animation: none;
  }
}
</style>
