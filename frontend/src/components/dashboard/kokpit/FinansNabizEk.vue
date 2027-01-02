<template>
  <section
    v-if="gorunur"
    class="finans-ek"
    data-test="finans-nabiz-ek"
    :aria-label="t('dashboard.kokpitFinansOzetEk')"
  >
    <div class="finans-ek-izgara">
      <!-- Kasa / Banka dagilimi -->
      <div
        v-if="dagilimGorunur"
        class="finans-ek-hucre"
        data-test="finans-ek-dagilim"
      >
        <span class="finans-ek-etiket">{{ t('dashboard.kokpitKasaBanka') }}</span>
        <div
          class="finans-ek-bar"
          role="img"
          :aria-label="dagilimEtiketi"
        >
          <span
            class="finans-ek-bar-kasa"
            :style="{ width: `${kasaYuzde}%` }"
          />
          <span
            class="finans-ek-bar-banka"
            :style="{ width: `${bankaYuzde}%` }"
          />
        </div>
        <p class="finans-ek-lejant">
          <span class="finans-ek-lejant-oge">
            <i
              class="finans-ek-nokta finans-ek-nokta--kasa"
              aria-hidden="true"
            />
            <span>{{ t('dashboard.kokpitNakitKasa') }}</span>
            <strong class="finans-ek-lejant-deger">{{ formatPara(kasa, paraBirimi) }}</strong>
          </span>
          <span class="finans-ek-lejant-oge">
            <i
              class="finans-ek-nokta finans-ek-nokta--banka"
              aria-hidden="true"
            />
            <span>{{ t('dashboard.kokpitNakitBanka') }}</span>
            <strong class="finans-ek-lejant-deger">{{ formatPara(banka, paraBirimi) }}</strong>
          </span>
        </p>
      </div>

      <!-- Tahsilat orani -->
      <div
        v-if="tahsilatGorunur"
        class="finans-ek-hucre"
        data-test="finans-ek-tahsilat"
      >
        <span class="finans-ek-etiket">{{ t('dashboard.kokpitAlacakVerecekTahsilatOrani') }}</span>
        <div
          class="finans-ek-ilerleme"
          role="progressbar"
          :aria-label="t('dashboard.kokpitAlacakVerecekTahsilatOrani')"
          :aria-valuemin="0"
          :aria-valuemax="100"
          :aria-valuenow="tahsilatGecerli ? tahsilatOraniDegeri : undefined"
        >
          <span
            class="finans-ek-ilerleme-dolgu"
            :style="{ width: `${tahsilatYuzde}%` }"
          />
        </div>
        <strong
          class="finans-ek-deger"
          data-test="finans-ek-tahsilat-deger"
        >{{ tahsilatMetni }}</strong>
      </div>

      <!-- Cari net bakiye -->
      <div
        v-if="netGorunur"
        class="finans-ek-hucre"
        data-test="finans-ek-net"
      >
        <span class="finans-ek-etiket">{{ t('dashboard.kokpitCariNetBakiye') }}</span>
        <strong
          class="finans-ek-deger"
          :class="netSinifi"
          data-test="finans-ek-net-deger"
        >{{ formatPara(net, paraBirimi) }}</strong>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatPara, formatYuzde } from '../../../utils/format.js'

const props = defineProps({
  /** Kokpit nakit ozeti: { kasa, banka, toplam }. */
  nakit: { type: Object, default: null },
  /** Cari ozeti: { net, tahsilatOrani, alacakToplam, verecekToplam }. */
  alacakVerecek: { type: Object, default: null },
  paraBirimi: { type: String, default: 'TRY' }
})

const { t } = useI18n()

/** Null/undefined/'' disindaki gecerli sayiyi dondurur; degilse null. */
const sayi = (deger) => {
  if (deger === null || deger === undefined || deger === '') return null
  const sonuc = Number(deger)
  return Number.isFinite(sonuc) ? sonuc : null
}

const nakitVeri = computed(() => (
  props.nakit && typeof props.nakit === 'object' ? props.nakit : null
))
const cariVeri = computed(() => (
  props.alacakVerecek && typeof props.alacakVerecek === 'object' ? props.alacakVerecek : null
))

// --- Kasa / Banka dagilimi -----------------------------------------------------
const kasaHam = computed(() => sayi(nakitVeri.value?.kasa))
const bankaHam = computed(() => sayi(nakitVeri.value?.banka))
const dagilimGorunur = computed(() => kasaHam.value !== null || bankaHam.value !== null)
const kasa = computed(() => kasaHam.value ?? 0)
const banka = computed(() => bankaHam.value ?? 0)
// Negatif bakiye cubugu bozmaz: cubuk yalniz pozitif payi temsil eder.
const kasaPozitif = computed(() => Math.max(0, kasa.value))
const bankaPozitif = computed(() => Math.max(0, banka.value))
const dagilimToplam = computed(() => kasaPozitif.value + bankaPozitif.value)
const kasaYuzde = computed(() => {
  if (dagilimToplam.value <= 0) return 0
  return Math.max(0, Math.min(100, (kasaPozitif.value / dagilimToplam.value) * 100))
})
const bankaYuzde = computed(() => (
  dagilimToplam.value <= 0 ? 0 : Math.max(0, 100 - kasaYuzde.value)
))
const dagilimEtiketi = computed(() => [
  `${t('dashboard.kokpitNakitKasa')} ${formatPara(kasa.value, props.paraBirimi)} (${formatYuzde(kasaYuzde.value, { maksimumBasamak: 0 })})`,
  `${t('dashboard.kokpitNakitBanka')} ${formatPara(banka.value, props.paraBirimi)} (${formatYuzde(bankaYuzde.value, { maksimumBasamak: 0 })})`
].join(', '))

// --- Tahsilat orani ------------------------------------------------------------
/** Cari ozetinde en az bir anlamli sayisal alan var mi? Bos nesne serit acmaz. */
const cariAnlamli = computed(() => {
  const veri = cariVeri.value
  if (!veri) return false
  return ['net', 'alacakToplam', 'verecekToplam', 'tahsilatOrani']
    .some((alan) => sayi(veri[alan]) !== null)
})
const tahsilatGorunur = computed(() => cariAnlamli.value)
const tahsilatHam = computed(() => sayi(cariVeri.value?.tahsilatOrani))
const tahsilatGecerli = computed(() => tahsilatHam.value !== null)
const tahsilatOraniDegeri = computed(() => (
  tahsilatHam.value === null ? 0 : Math.max(0, Math.min(100, tahsilatHam.value))
))
const tahsilatYuzde = computed(() => (tahsilatGecerli.value ? tahsilatOraniDegeri.value : 0))
const tahsilatMetni = computed(() => (
  tahsilatGecerli.value ? formatYuzde(tahsilatOraniDegeri.value, { maksimumBasamak: 1 }) : '—'
))

// --- Cari net bakiye -----------------------------------------------------------
const net = computed(() => {
  const veri = cariVeri.value
  if (!veri) return null
  const dogrudan = sayi(veri.net)
  if (dogrudan !== null) return dogrudan
  const alacak = sayi(veri.alacakToplam)
  const verecek = sayi(veri.verecekToplam)
  if (alacak === null || verecek === null) return null
  return alacak - verecek
})
const netGorunur = computed(() => net.value !== null)
const netSinifi = computed(() => {
  if (net.value === null || net.value === 0) return ''
  return net.value < 0 ? 'finans-ek-deger--negatif' : 'finans-ek-deger--pozitif'
})

const gorunur = computed(() => dagilimGorunur.value || tahsilatGorunur.value || netGorunur.value)
</script>

<style scoped>
/* Finansal Nabiz kartinin alt seridi: kritik durum satirlarinin altinda sac teli
   cizgiyle ayrilir, kartta kalan yuksekligi doldurur ve icerigi dikeyde ortalar. */
.finans-ek {
  display: flex;
  flex: 1 1 auto;
  align-items: center;
  min-width: 0;
  padding-top: var(--space-4);
  border-top: 1px solid var(--line-hairline, var(--border));
}
.finans-ek-izgara {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: var(--space-4) var(--space-6);
  width: 100%;
  min-width: 0;
}
.finans-ek-hucre {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.finans-ek-etiket {
  font-size: var(--font-xs);
  font-weight: 500;
  line-height: 1.35;
  color: var(--text-muted);
}
.finans-ek-bar,
.finans-ek-ilerleme {
  display: flex;
  width: 100%;
  height: 8px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.finans-ek-bar-kasa {
  background: var(--accent);
}
/* Banka notr ton: gelir/gider semantiginden ayrisir (NakitBolumu ile ayni). */
.finans-ek-bar-banka {
  background: var(--text-muted);
}
.finans-ek-ilerleme-dolgu {
  background: var(--accent);
}
.finans-ek-lejant {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-1) var(--space-4);
  margin: 0;
  font-size: var(--font-xs);
  line-height: 1.4;
  color: var(--text-muted);
}
.finans-ek-lejant-oge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.finans-ek-nokta {
  flex-shrink: 0;
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.finans-ek-nokta--kasa {
  background: var(--accent);
}
.finans-ek-nokta--banka {
  background: var(--text-muted);
}
.finans-ek-lejant-deger {
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.finans-ek-deger {
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  line-height: 1.2;
  letter-spacing: var(--tracking-title, -0.02em);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.finans-ek-deger--negatif {
  color: var(--danger-text);
}
.finans-ek-deger--pozitif {
  color: var(--success-text);
}
@media (max-width: 600px) {
  .finans-ek-izgara {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
