<template>
  <section
    class="finans-ozet-bandi"
    :class="{ 'finans-ozet-bandi--guncelleniyor': guncelleniyor }"
    data-test="finans-ozet-bandi"
    role="group"
    :aria-label="t('dashboard.finansalOzet')"
    :aria-busy="guncelleniyor ? 'true' : undefined"
  >
    <template v-if="yukleniyor && kpi.length === 0">
      <!-- Yüklenirken de yüklü düzenle aynı odaklı ızgara: kolon genişlikleri oynamaz. -->
      <div
        class="finans-ust finans-ust--odakli"
        data-test="finans-ust"
      >
        <div
          v-for="n in 4"
          :key="`kpi-iskelet-${n}`"
          class="metrik-iskelet"
          :class="{ 'metrik-iskelet--buyuk': n === 1 }"
          aria-hidden="true"
        >
          <Skeleton class="metrik-iskelet-etiket" />
          <Skeleton class="metrik-iskelet-deger" />
          <Skeleton class="metrik-iskelet-alt" />
        </div>
      </div>
      <div
        class="finans-ikincil"
        aria-hidden="true"
      >
        <Skeleton
          v-for="n in 3"
          :key="`kpi-alt-iskelet-${n}`"
          class="ikincil-iskelet"
        />
      </div>
    </template>

    <template v-else>
      <!-- Öncelikli 4 metrik: ciro, marj, alacak, verecek -->
      <div
        class="finans-ust"
        :class="{ 'finans-ust--odakli': birincil.length > 0 }"
        data-test="finans-ust"
      >
        <KpiKart
          v-for="(oge, index) in birincil"
          :key="oge.anahtar"
          varyant="premium"
          :boyut="index === 0 ? 'buyuk' : 'normal'"
          :grafik-tip="index === 0 ? 'alan' : 'sparkline'"
          :sparkline-yukseklik="index === 0 ? 44 : 28"
          :baslik="etiket(oge)"
          :deger="oge.deger"
          :degisim-yuzde="oge.degisimYuzde"
          :sparkline="sparklineGecerli(oge) ? oge.sparkline : []"
          :kritik="oge.kritik === true"
          :ton="metrikTonu(oge, index)"
          :ikon="metrikIkonu(oge)"
          :to="hedef(oge)"
          :bicim="bicim(oge)"
          :para-birimi="paraBirimi"
          :alt-etiket="t('dashboard.kokpitDegisim')"
          :kritik-etiket="t('dashboard.kokpitKritik')"
          :degisim-etiketi="t('dashboard.kokpitDegisim')"
          :karsilastirma="karsilastirmaMetni(oge)"
          :karsilastirma-test="karsilastirmaMetni(oge) ? `donem-karsilastirma-${oge.anahtar}` : null"
          :data-test="`kpi-${oge.anahtar}`"
        />
      </div>

      <!-- İkincil metrikler: görsel ağırlığı düşük, hâlâ erişilebilir -->
      <div
        v-if="ikincil.length > 0 || guncelleniyor"
        class="finans-ikincil"
        data-test="finans-ikincil"
      >
        <component
          :is="hedef(oge) ? 'router-link' : 'span'"
          v-for="oge in ikincil"
          :key="oge.anahtar"
          class="ikincil-cip"
          :to="hedef(oge) || undefined"
          :data-test="`kpi-alt-${oge.anahtar}`"
        >
          <span class="ikincil-etiket">{{ etiket(oge) }}</span>
          <strong class="ikincil-deger">{{ degerMetni(oge) }}</strong>
          <span
            v-if="karsilastirmaMetni(oge)"
            class="ikincil-karsilastirma"
            :data-test="`donem-karsilastirma-${oge.anahtar}`"
          >
            <span
              v-if="oncekiMetni(oge)"
              class="ikincil-onceki"
            >{{ oncekiMetni(oge) }}</span>
            <template v-if="oncekiMetni(oge) && degisimYuzdeVar(oge)">
              <span aria-hidden="true">·</span>
            </template>
            <span
              v-if="degisimYuzdeVar(oge)"
              class="ikincil-degisim"
              :class="trendSinifi(oge.degisimYuzde)"
            >{{ bicimliDegisim(oge.degisimYuzde) }}</span>
          </span>
        </component>
        <span
          v-if="guncelleniyor"
          class="finans-durum"
          role="status"
          data-test="finans-guncelleniyor"
        >
          <i
            class="pi pi-spinner pi-spin"
            aria-hidden="true"
          />
          {{ t('dashboard.kokpitGuncelleniyor') }}
        </span>
      </div>

      <!-- Boş dönem: ciro ve marj 0 ise kullanıcıya nedenini söyle. -->
      <p
        v-if="bosVeri && !guncelleniyor"
        class="finans-bos-donem"
        role="status"
        data-test="finans-bos-donem"
      >
        <i
          class="pi pi-info-circle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitDonemVeriYok') }}</span>
      </p>
    </template>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import KpiKart from '../../KpiKart.vue'
import { Skeleton } from '@/components/ui/skeleton'
import { formatPara, formatYuzde } from '../../../utils/format.js'

const props = defineProps({
  kpi: { type: Array, default: () => [] },
  yukleniyor: { type: Boolean, default: false },
  paraBirimi: { type: String, default: 'TRY' },
  /** Dönem değişimi gibi arka plan tazelemesi sürerken KPI bandı soluklaşır. */
  guncelleniyor: { type: Boolean, default: false }
})

const { t, te } = useI18n()

const ANAHTARLAR = {
  netNakit: 'dashboard.kokpitNetNakit',
  alacak: 'dashboard.kokpitAlacak',
  verecek: 'dashboard.kokpitVerecek',
  netCalismaSermayesi: 'dashboard.kokpitNetCalismaSermayesi',
  // Fatura bazlı ciro; "Gelir (tahsilat)" ile karışmaması için açık etiket.
  ciro: 'dashboard.kokpitDonemCirosuFatura',
  brutKar: 'dashboard.kokpitBrutKar',
  marj: 'dashboard.kokpitMarj',
  vadesiGecen: 'dashboard.kokpitVadesiGecen'
}

/** İlk ekranda öne çıkacak metrikler (kullanıcı önceliği). */
const ONCELIK = ['ciro', 'marj', 'alacak', 'verecek']

const birincil = computed(() => {
  const harita = new Map(props.kpi.map((oge) => [oge.anahtar, oge]))
  const secili = ONCELIK.map((anahtar) => harita.get(anahtar)).filter(Boolean)
  for (const oge of props.kpi) {
    if (secili.length >= 4) break
    if (!secili.includes(oge)) secili.push(oge)
  }
  return secili.slice(0, 4)
})

// Vadesi Geçen, hero'daki kritik durum şeridinde gösterilir; özet şeridinde tekrar edilmez.
const ikincil = computed(() => props.kpi.filter(
  (oge) => !birincil.value.includes(oge) && oge.anahtar !== 'vadesiGecen'
))

// Seçili dönemde satış faturası yoksa ciro ve marj 0 gelir; kullanıcıya nedeni söylenir.
const bosVeri = computed(() => {
  if (!Array.isArray(props.kpi) || props.kpi.length === 0) return false
  const harita = new Map(props.kpi.map((oge) => [oge.anahtar, Number(oge?.deger) || 0]))
  if (!harita.has('ciro') || !harita.has('marj')) return false
  return harita.get('ciro') === 0 && harita.get('marj') === 0
})

const etiket = (oge) => {
  const anahtar = ANAHTARLAR[oge?.anahtar]
  return anahtar && te(anahtar) ? t(anahtar) : oge?.etiket || ''
}

const hedef = (oge) => {
  const route = oge?.hedef?.route
  if (!route) return null
  return { path: route, query: oge.hedef.query || {} }
}

const bicim = (oge) => (oge?.anahtar === 'marj' ? 'yuzde' : 'para')

/**
 * Sabit (duz) sparkline serileri dikeyde anlamsiz dolgu bloklari olarak
 * gorunur; yalnizca gercekten degisen serilerde mikro grafik cizilir.
 */
const sparklineGecerli = (oge) => {
  const dizi = Array.isArray(oge?.sparkline) ? oge.sparkline.map(Number).filter(Number.isFinite) : []
  if (dizi.length < 2) return false
  const enKucuk = Math.min(...dizi)
  const enBuyuk = Math.max(...dizi)
  return enBuyuk - enKucuk > 1e-9
}

/**
 * KPI kartı tonu: hero'daki tek aksan birincil eylemde (Tahsilat) kalır.
 * Kartlar nötr yüzey kullanır; hiyerarşi kart boyutuyla (odak kartı) kurulur.
 */
const metrikTonu = () => 'notr'

const IKONLAR = {
  ciro: 'pi pi-chart-line',
  marj: 'pi pi-percentage',
  alacak: 'pi pi-users',
  verecek: 'pi pi-credit-card',
  netNakit: 'pi pi-wallet',
  netCalismaSermayesi: 'pi pi-briefcase',
  brutKar: 'pi pi-chart-line',
  vadesiGecen: 'pi pi-exclamation-circle'
}

const metrikIkonu = (oge) => IKONLAR[oge?.anahtar] || ''

const degerMetni = (oge) => {
  if (oge?.anahtar === 'marj') {
    const sayi = Number(oge?.deger)
    return Number.isFinite(sayi)
      ? formatYuzde(sayi, { onek: true, maksimumBasamak: 1, minimumBasamak: 1, bos: '—' })
      : '—'
  }
  return formatPara(oge?.deger, props.paraBirimi)
}

const bicimliDegisim = (yuzde) => {
  const sayi = Number(yuzde)
  if (!Number.isFinite(sayi)) return ''
  return formatYuzde(sayi, { isaret: true, maksimumBasamak: 1 })
}

/** Karsilastirma satirinda TR'de yuzde isareti sayidan once kullanilir (or. +%29,6). */
const karsilastirmaYuzdeMetni = (yuzde) => {
  const sayi = Number(yuzde)
  if (!Number.isFinite(sayi)) return ''
  return formatYuzde(sayi, { onek: true, isaret: true, maksimumBasamak: 1 })
}

const degisimYuzdeVar = (oge) => {
  const ham = oge?.degisimYuzde
  if (ham === null || ham === undefined || ham === '') return false
  return Number.isFinite(Number(ham))
}

/** Onceki donem tutari (marj yuzde olarak bicimlenir). Veri yoksa ''. */
const oncekiMetni = (oge) => {
  const ham = oge?.onceki
  if (ham === null || ham === undefined || ham === '') return ''
  const sayi = Number(ham)
  if (!Number.isFinite(sayi)) return ''
  // Sifir onceki donem tek basina anlamsiz bir "0,00 TL" satiri uretiyordu;
  // yalnizca anlamli bir degisim yuzdesi varsa baglam olarak korunur.
  if (sayi === 0 && !degisimYuzdeVar(oge)) return ''
  const bicim = oge.anahtar === 'marj'
    ? formatYuzde(sayi, { onek: true, maksimumBasamak: 1 })
    : formatPara(sayi, props.paraBirimi)
  return `${t('dashboard.kokpitOncekiDonem')}: ${bicim}`
}

/** Ciro/kar kartlarindaki donem karsilastirma satiri; veri yoksa gizlenir. */
const karsilastirmaMetni = (oge) => {
  const parcalar = []
  const onceki = oncekiMetni(oge)
  if (onceki) parcalar.push(onceki)
  if (degisimYuzdeVar(oge)) {
    const yuzde = karsilastirmaYuzdeMetni(oge.degisimYuzde)
    parcalar.push(onceki ? yuzde : `${t('dashboard.kokpitDegisim')}: ${yuzde}`)
  }
  return parcalar.join(' · ')
}

const trendSinifi = (yuzde) => {
  const sayi = Number(yuzde)
  if (!Number.isFinite(sayi) || sayi === 0) return 'ikincil-degisim--notr'
  return sayi < 0 ? 'ikincil-degisim--dusus' : 'ikincil-degisim--yukseis'
}
</script>

<style scoped>
.finans-ozet-bandi {
  /* İskelet ve yüklü KPI kartı aynı minimum yüksekliği paylaşır (CLS = 0). */
  --kpi-iskelet-yukseklik: calc(var(--space-8) * 3 + var(--space-4));
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
}
.finans-ozet-bandi--guncelleniyor .finans-ust {
  opacity: 0.55;
  transition: opacity var(--dur-fast) var(--ease-standard);
}
@media (prefers-reduced-motion: reduce) {
  .finans-ozet-bandi--guncelleniyor .finans-ust {
    transition: none;
  }
}
/* Tek yuzeyde entegre metrik hucreleri: odak metrik tum satiri alir
   (display olcek + genis sparkline), altinda saç teli ayiricili 3 hucre. */
.finans-ust {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0;
  min-width: 0;
  align-items: stretch;
}
.finans-ust > :deep(.kpi-kart) {
  min-width: 0;
  height: auto;
  padding: 0 0 0 var(--space-6);
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}
.finans-ust > :deep(.kpi-kart + .kpi-kart) {
  border-left: 1px solid var(--line-hairline, var(--line));
}
.finans-ust > :deep(.kpi-kart:first-child) {
  grid-column: 1 / -1;
  padding: 0 0 var(--space-3);
  border-left: 0;
  border-bottom: 1px solid var(--line-hairline, var(--line));
}
/* Odak metrik: deger solda, trend micro-chart sagda (editorial hero). */
.finans-ust > :deep(.kpi-kart.kpi-kart--buyuk) {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(140px, 40%);
  grid-template-areas:
    'ust spark'
    'deger spark'
    'alt spark';
  align-items: center;
  column-gap: var(--space-8);
  row-gap: var(--space-1);
}
.finans-ust > :deep(.kpi-kart--buyuk:not(:has(.kpi-sparkline))) {
  grid-template-columns: minmax(0, 1fr);
  grid-template-areas:
    'ust'
    'deger'
    'alt';
}
.finans-ust > :deep(.kpi-kart--buyuk .kpi-ust) {
  grid-area: ust;
}
.finans-ust > :deep(.kpi-kart--buyuk .kpi-deger) {
  grid-area: deger;
}
.finans-ust > :deep(.kpi-kart--buyuk .kpi-sparkline) {
  grid-area: spark;
  align-self: center;
  margin-top: 0;
}
.finans-ust > :deep(.kpi-kart--buyuk .kpi-alt) {
  grid-area: alt;
}
@media (max-width: 600px) {
  .finans-ust > :deep(.kpi-kart.kpi-kart--buyuk) {
    grid-template-columns: minmax(0, 1fr);
    grid-template-areas:
      'ust'
      'deger'
      'spark'
      'alt';
    row-gap: var(--space-2);
  }
}
.finans-ust--odakli {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}
/* Masaüstünde ikincil KPI değerleri 24-28px ölçeğinde; odak metriği
   40-52px display ölçeğiyle ayrışır. */
@media (min-width: 901px) {
  .finans-ust :deep(.kpi-kart--premium:not(.kpi-kart--buyuk) .kpi-deger) {
    font-size: var(--text-metric, var(--font-2xl));
    letter-spacing: var(--tracking-title, -0.02em);
  }
}
/* Yukseklik yuklu KpiKart premium ile ayni paylasilan token'dan gelir; veri
   gelince izgara buyumez/kuculmez (CLS). */
.metrik-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-height: var(--kpi-iskelet-yukseklik);
  padding: 0 0 0 var(--space-6);
  border: 0;
  border-left: 1px solid var(--line-hairline, var(--line));
  border-radius: 0;
  background: transparent;
}
.metrik-iskelet:first-child {
  grid-column: 1 / -1;
  min-height: calc(var(--kpi-iskelet-yukseklik) + var(--space-2));
  padding: 0 0 var(--space-3);
  border-left: 0;
  border-bottom: 1px solid var(--line-hairline, var(--line));
}
.metrik-iskelet-etiket,
.metrik-iskelet-deger,
.metrik-iskelet-alt {
  display: block;
  height: 10px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  animation: metrik-pulse 1.4s ease-in-out infinite;
}
.metrik-iskelet-deger {
  width: 360px;
  max-width: 70%;
  height: 28px;
}
.metrik-iskelet-alt {
  width: 240px;
  max-width: 45%;
}
.metrik-iskelet:not(:first-child) .metrik-iskelet-deger {
  width: 72%;
  height: 22px;
}
@media (min-width: 521px) {
  .finans-ust :deep(.kpi-kart--premium) {
    min-height: var(--kpi-iskelet-yukseklik);
  }
  .finans-ust :deep(.kpi-kart--premium.kpi-kart--buyuk) {
    min-height: calc(var(--kpi-iskelet-yukseklik) + var(--space-2));
  }
}
.finans-ikincil {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 2px 0;
  min-width: 0;
  padding-top: var(--space-4);
  border-top: 1px solid var(--line-hairline, var(--line));
}
.ikincil-cip {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
  min-height: 24px;
  padding: 2px var(--space-5);
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-sm);
  text-decoration: none;
  white-space: nowrap;
  transition: color var(--dur-fast) var(--ease-out);
}
.ikincil-cip:first-child {
  padding-left: 0;
}
.ikincil-cip + .ikincil-cip {
  border-left: 1px solid var(--line-hairline, var(--line));
}
.ikincil-cip:hover,
.ikincil-cip:focus-visible {
  color: var(--accent-text);
}
.ikincil-cip:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.ikincil-etiket {
  color: var(--text-muted);
}
.ikincil-deger {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
  color: var(--text-primary);
}
.ikincil-karsilastirma {
  display: inline-flex;
  align-items: baseline;
  gap: var(--space-1);
  min-width: 0;
  font-size: var(--font-xs);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.ikincil-degisim {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.ikincil-degisim--yukseis {
  color: var(--success-text);
}
.ikincil-degisim--dusus {
  color: var(--danger-text);
}
.ikincil-degisim--notr {
  color: var(--text-muted);
}
.ikincil-iskelet {
  width: 118px;
  height: 14px;
  margin-right: var(--space-5);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  animation: metrik-pulse 1.4s ease-in-out infinite;
}
.finans-durum {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 24px;
  padding: 2px var(--space-3) 2px var(--space-4);
  color: var(--text-muted);
  font-size: var(--font-sm);
  font-weight: 500;
}
.finans-durum i {
  font-size: var(--font-sm);
}
.finans-bos-donem {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  color: var(--text-muted);
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  line-height: 1.4;
}
.finans-bos-donem i {
  flex-shrink: 0;
  font-size: var(--font-xs);
}
/* Dokunmatik işaretçide çipler 44 px hedefe çıkar. */
@media (hover: none) and (pointer: coarse) {
  .ikincil-cip {
    min-height: 44px;
    align-items: center;
  }
}
@keyframes metrik-pulse {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.9;
  }
}
@media (prefers-reduced-motion: reduce) {
  .metrik-iskelet-etiket,
  .metrik-iskelet-deger,
  .metrik-iskelet-alt,
  .ikincil-iskelet {
    animation: none;
  }
}
/* Orta genislik (<=1300px): daralan hero kolonunda 3 metrik hucre sikisir;
   hero tam satir kalir, altindaki hucreler 2 kolona iner. */
@media (max-width: 1300px) {
  .finans-ust,
  .finans-ust--odakli {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .finans-ust > :deep(.kpi-kart:nth-child(2)) {
    padding-left: 0;
    border-left: 0;
  }
  .finans-ust > :deep(.kpi-kart:nth-child(4)) {
    padding-top: var(--space-5);
    padding-left: 0;
    border-top: 1px solid var(--line-hairline, var(--line));
    border-left: 0;
  }
  .metrik-iskelet:nth-child(2) {
    padding-left: 0;
    border-left: 0;
  }
  .metrik-iskelet:nth-child(4) {
    padding-top: var(--space-5);
    padding-left: 0;
    border-top: 1px solid var(--line-hairline, var(--line));
    border-left: 0;
  }
}
@media (max-width: 600px) {
  /* Mobilde iki kolonlu hucrelerde tutarlar kirpilmaz. */
  .finans-ust :deep(.kpi-kart--premium:not(.kpi-kart--buyuk) .kpi-deger) {
    font-size: var(--font-xl);
  }
}
@media (max-width: 380px) {
  .finans-ust :deep(.kpi-kart--premium:not(.kpi-kart--buyuk) .kpi-deger) {
    font-size: var(--font-lg);
  }
}
@media (max-width: 520px) {
  .metrik-iskelet:not(:first-child) {
    min-height: 121px;
  }
  .finans-ikincil {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 2px 12px;
    padding-top: var(--space-3);
  }
  .ikincil-cip {
    min-width: 0;
    min-height: 32px;
    padding: 2px 0;
    white-space: normal;
    flex-wrap: wrap;
  }
  .ikincil-cip:first-child {
    padding-left: 0;
  }
  .ikincil-cip + .ikincil-cip {
    border-left: 0;
  }
  .ikincil-etiket {
    line-height: 1.2;
  }
  .ikincil-iskelet {
    width: auto;
    height: 12px;
    margin-right: 0;
  }
}
@media (max-width: 520px) and (hover: none) and (pointer: coarse) {
  .ikincil-iskelet {
    height: 44px;
  }
  .ikincil-cip {
    min-height: 44px;
    align-items: center;
  }
}
</style>
