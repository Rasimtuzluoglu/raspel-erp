<template>
  <PanelKart
    class="doviz-kart"
    data-test="kokpit-doviz-kurlari"
    boyut="kompakt"
    kompakt-baslik
    ikon="pi pi-dollar"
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
  min-height: 32px;
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard);
}
.doviz-kart-btn:focus-visible {
  border-color: var(--accent-border);
  color: var(--accent-text);
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.doviz-kart-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
/* 2×2 kompakt düzen: 1440'ta 357px kartta da 1920'de de döviz adları kırpılmaz. */
.doviz-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-content: center;
  flex: 1 1 auto;
  gap: var(--space-3);
  min-width: 0;
}
.doviz-satir {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-2);
  min-width: 0;
  padding: var(--space-3);
  border: 1px solid var(--surface-border, var(--border));
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.doviz-satir-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
}
.doviz-kod {
  flex: 0 0 auto;
  padding: 2px var(--space-2);
  border-radius: var(--radius-sm);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.02em;
}
.doviz-ad {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-secondary);
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  font-weight: 600;
}
/* Her kur kutusunda alis/satis etiket-deger satirlari alt alta: 2×2
   izgarada daralan kolonda uzun tutarlar (or. GAU) kesilmeden okunur. */
.doviz-kurlar {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  margin: 0;
}
.doviz-kur {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-2);
  min-width: 0;
}
.doviz-kur dt {
  flex: 0 0 auto;
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-weight: 600;
}
.doviz-kur dd {
  min-width: 0;
  margin: 0;
  white-space: nowrap;
  text-align: right;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.doviz-bayat {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin-top: var(--space-3);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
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
  padding: 1px var(--space-2);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-weight: 600;
}
.doviz-iskelet {
  display: block;
  height: 86px;
  border-radius: var(--radius-md);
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
