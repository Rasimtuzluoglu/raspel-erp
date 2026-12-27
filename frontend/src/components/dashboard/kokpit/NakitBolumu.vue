<template>
  <PanelKart
    :baslik="t('dashboard.kokpitNakitBaslik')"
    ikon="pi pi-wallet"
    :yukleniyor="yukleniyor"
    :hata="hata"
    :heading-level="3"
    data-test="nakit-bolumu"
  >
    <template #ust>
      <span
        class="nakit-trend"
        :class="trendSinifi"
      >
        <i
          :class="trendIkonu"
          aria-hidden="true"
        />
        {{ trendMetni }}
      </span>
      <router-link
        to="/kasa"
        class="bolum-hizli-link"
        data-test="nakit-kasa-link"
      >
        {{ t('dashboard.kokpitNakitKasa') }}
        <i
          class="pi pi-arrow-up-right"
          aria-hidden="true"
        />
      </router-link>
    </template>

    <div class="nakit-ozet">
      <div class="nakit-stat nakit-stat--ana">
        <span class="nakit-stat-etiket">{{ t('dashboard.kokpitNakitToplam') }}</span>
        <strong class="nakit-stat-deger gizli-veri">{{ formatPara(toplam, paraBirimi) }}</strong>
        <MikroGrafik
          v-if="sparkline.length > 1"
          tip="alan"
          :seriler="sparkline"
          :yukseklik="40"
          :aria-label="`${t('dashboard.kokpitNakitToplam')} trend`"
          data-test="nakit-sparkline"
        />
      </div>
      <div class="nakit-stat">
        <span class="nakit-stat-etiket">{{ t('dashboard.kokpitNakitKasa') }}</span>
        <strong class="nakit-stat-deger gizli-veri">{{ formatPara(kasa, paraBirimi) }}</strong>
      </div>
      <div class="nakit-stat">
        <span class="nakit-stat-etiket">{{ t('dashboard.kokpitNakitBanka') }}</span>
        <strong class="nakit-stat-deger gizli-veri">{{ formatPara(banka, paraBirimi) }}</strong>
      </div>
    </div>

    <div class="nakit-dagilim">
      <div
        class="nakit-dagilim-bar"
        role="img"
        :aria-label="dagitimEtiketi"
      >
        <span
          class="nakit-dagilim-kasa"
          :style="{ width: `${kasaOrani}%` }"
        />
        <span
          class="nakit-dagilim-banka"
          :style="{ width: `${100 - kasaOrani}%` }"
        />
      </div>
      <div class="nakit-dagilim-etiketler">
        <span>
          <i
            class="pi pi-wallet"
            aria-hidden="true"
          /> {{ t('dashboard.kokpitNakitKasa') }} · {{ yuzdeMetni(kasaOrani) }}
        </span>
        <span>
          <i
            class="pi pi-building"
            aria-hidden="true"
          /> {{ t('dashboard.kokpitNakitBanka') }} · {{ yuzdeMetni(100 - kasaOrani) }}
        </span>
      </div>
    </div>

    <div
      class="nakit-saglik"
      :class="{ 'nakit-saglik--risk': projeksiyonRiskli }"
      data-test="nakit-saglik"
    >
      <span class="nakit-saglik-rozet">
        <i
          :class="projeksiyonRiskli ? 'pi pi-exclamation-triangle' : 'pi pi-check-circle'"
          aria-hidden="true"
        />
        {{ projeksiyonRiskli ? t('dashboard.kokpitNakitRisk') : t('dashboard.kokpitNakitSaglikli') }}
      </span>
      <span class="nakit-saglik-metin">
        {{ t('dashboard.kokpitNakitNet30') }}:
        <strong :class="{ 'negatif': net30 < 0 }">{{ formatPara(net30, paraBirimi) }}</strong>
      </span>
      <span class="nakit-saglik-metin">
        {{ t('dashboard.kokpitNakitTahminiKapanis') }}:
        <strong :class="{ 'negatif': tahminiBitis < 0 }">{{ formatPara(tahminiBitis, paraBirimi) }}</strong>
      </span>
    </div>

    <div
      class="nakit-runway"
      :class="runwaySinifi"
      data-test="nakit-runway"
    >
      <div class="nakit-runway-ust">
        <span>{{ t('dashboard.kokpitNakitRunway') }}</span>
        <span class="nakit-runway-durum">{{ runwayEtiketi }}</span>
      </div>
      <div class="nakit-runway-deger">
        <strong>{{ runwayGun === null ? '—' : t('dashboard.kokpitNakitRunwayGun', { n: runwayGun }) }}</strong>
        <span>{{ t('dashboard.kokpitNakitRunwayAlt') }}</span>
      </div>
      <div class="nakit-runway-bar">
        <span :style="{ width: `${runwayOrani}%` }" />
      </div>
    </div>

    <div class="nakit-grafik-ust">
      <span class="nakit-grafik-baslik">{{ t('dashboard.kokpitNakitGunlukAkis') }}</span>
      <span
        class="nakit-net"
        :class="{ 'nakit-net--negatif': gunlukNet < 0 }"
      >
        {{ t('dashboard.kokpitNakitNet') }}: {{ formatPara(gunlukNet, paraBirimi) }}
      </span>
    </div>

    <div
      v-if="gunlukAkis.length > 1"
      class="nakit-buyuk-grafik"
    >
      <BuyukGrafik
        tip="bar"
        :etiketler="barEtiketleri"
        :seriler="barSerileri"
        :yukseklik="130"
        :y-tik-sayisi="4"
        :para-birimi="paraBirimi"
        :aria-label="t('dashboard.kokpitNakitGunlukAkis')"
        data-test="nakit-gunluk-grafik"
      />
    </div>

    <div
      v-else-if="gunlukAkis.length === 1"
      class="nakit-az-veri"
      data-test="nakit-az-veri"
    >
      <span class="nakit-az-veri-baslik">{{ t('dashboard.kokpitNakitAzVeri') }}</span>
      <span class="nakit-az-veri-tarih">{{ gunEtiketi(gunlukAkis[0]?.tarih) }}</span>
      <span class="nakit-az-veri-deger">
        {{ t('dashboard.kokpitNakitGiris') }}: <strong>{{ formatPara(Number(gunlukAkis[0]?.giris) || 0, paraBirimi) }}</strong>
      </span>
      <span class="nakit-az-veri-deger">
        {{ t('dashboard.kokpitNakitCikis') }}: <strong>{{ formatPara(Number(gunlukAkis[0]?.cikis) || 0, paraBirimi) }}</strong>
      </span>
      <span class="nakit-az-veri-deger">
        {{ t('dashboard.kokpitNakitNet') }}: <strong>{{ formatPara(Number(gunlukAkis[0]?.net) || 0, paraBirimi) }}</strong>
      </span>
    </div>

    <p
      v-else
      class="nakit-bos"
      data-test="nakit-bos"
    >
      {{ t('dashboard.kokpitNakitBos') }}
    </p>

    <template #alt>
      <button
        type="button"
        class="finans-detay-buton"
        data-test="nakit-detay"
        @click="emit('detay', hedef)"
      >
        {{ t('dashboard.kokpitTumunuGor') }}
        <i
          class="pi pi-arrow-right"
          aria-hidden="true"
        />
      </button>
    </template>
  </PanelKart>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import PanelKart from '../../PanelKart.vue'
import MikroGrafik from './MikroGrafik.vue'
import BuyukGrafik from './BuyukGrafik.vue'
import { formatPara } from '../../../utils/format.js'

const props = defineProps({
  veri: { type: Object, default: null },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: String, default: null },
  paraBirimi: { type: String, default: 'TRY' }
})

const emit = defineEmits(['detay'])
const { t, locale } = useI18n()

const nakit = computed(() => props.veri || {})
const kasa = computed(() => Number(nakit.value.kasa) || 0)
const banka = computed(() => Number(nakit.value.banka) || 0)
const toplam = computed(() => {
  const deger = Number(nakit.value.toplam)
  return Number.isFinite(deger) ? deger : kasa.value + banka.value
})
const trendYuzde = computed(() => {
  const deger = Number(nakit.value.trendYuzde)
  return Number.isFinite(deger) ? deger : null
})
const sparkline = computed(() =>
  Array.isArray(nakit.value.sparkline) ? nakit.value.sparkline.map(Number) : []
)
const gunlukAkis = computed(() =>
  Array.isArray(nakit.value.gunlukAkis) ? nakit.value.gunlukAkis : []
)
const gunlukNet = computed(() =>
  gunlukAkis.value.reduce((acc, gun) => acc + (Number(gun?.net) || 0), 0)
)
const projeksiyon = computed(() => nakit.value.projeksiyon || {})

const gunEtiketi = (tarih) => {
  if (!tarih) return ''
  const zaman = new Date(tarih)
  if (Number.isNaN(zaman.getTime())) return ''
  return zaman.toLocaleDateString(locale.value || 'tr-TR', { day: '2-digit', month: '2-digit' })
}

const barEtiketleri = computed(() => gunlukAkis.value.map((gun) => gunEtiketi(gun.tarih)))
// Ortak grafik renk sozlugu: giris = accent (gelir), cikis = danger (gider).
const barSerileri = computed(() => [
  {
    ad: t('dashboard.kokpitNakitGiris'),
    degerler: gunlukAkis.value.map((gun) => Number(gun.giris) || 0),
    renk: 'var(--accent)'
  },
  {
    ad: t('dashboard.kokpitNakitCikis'),
    degerler: gunlukAkis.value.map((gun) => Number(gun.cikis) || 0),
    renk: 'var(--danger)'
  }
])

const tahminiBitis = computed(() => Number(projeksiyon.value.tahminiBitisBakiyesi) || 0)
const net30 = computed(() =>
  (Number(projeksiyon.value.toplamBeklenenGiris) || 0) -
  (Number(projeksiyon.value.toplamBeklenenCikis) || 0)
)
const projeksiyonRiskli = computed(() => tahminiBitis.value < 0)
const ortalamaGunlukCikis = computed(() => {
  const gunSayisi = Number(projeksiyon.value.gunSayisi) || 30
  const toplamCikis = Number(projeksiyon.value.toplamBeklenenCikis) || 0
  return gunSayisi > 0 ? toplamCikis / gunSayisi : 0
})
const runwayGun = computed(() => {
  if (ortalamaGunlukCikis.value <= 0) return null
  return Math.max(0, Math.round(toplam.value / ortalamaGunlukCikis.value))
})
const runwaySinifi = computed(() => {
  if (runwayGun.value === null) return 'nakit-runway--notr'
  if (runwayGun.value <= 15) return 'nakit-runway--risk'
  if (runwayGun.value <= 30) return 'nakit-runway--uyari'
  return 'nakit-runway--iyi'
})
const runwayEtiketi = computed(() => {
  if (runwayGun.value === null) return t('dashboard.kokpitNakitRunwayBelirsiz')
  if (runwayGun.value <= 15) return t('dashboard.kokpitNakitRunwayRisk')
  if (runwayGun.value <= 30) return t('dashboard.kokpitNakitRunwayUyari')
  return t('dashboard.kokpitNakitRunwaySaglikli')
})
const runwayOrani = computed(() => {
  if (runwayGun.value === null) return 0
  return Math.min(100, (runwayGun.value / 60) * 100)
})
const hedef = computed(() => nakit.value.hedef || { route: '/kasa', query: {} })

const kasaOrani = computed(() => {
  if (toplam.value <= 0) return 0
  return Math.min(100, Math.max(0, (kasa.value / toplam.value) * 100))
})

const yuzdeMetni = (deger) => `${deger.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}%`

const trendMetni = computed(() => {
  if (trendYuzde.value === null) return '—'
  const isaret = trendYuzde.value > 0 ? '+' : ''
  return `${isaret}${trendYuzde.value.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}%`
})
const trendSinifi = computed(() => {
  if (trendYuzde.value === null || trendYuzde.value === 0) return 'nakit-trend--notr'
  return trendYuzde.value > 0 ? 'nakit-trend--iyi' : 'nakit-trend--kotu'
})
const trendIkonu = computed(() => {
  if (trendYuzde.value === null || trendYuzde.value === 0) return 'pi pi-minus'
  return trendYuzde.value > 0 ? 'pi pi-arrow-up' : 'pi pi-arrow-down'
})
const dagitimEtiketi = computed(() =>
  `${t('dashboard.kokpitNakitKasa')} ${yuzdeMetni(kasaOrani.value)}, ${t('dashboard.kokpitNakitBanka')} ${yuzdeMetni(100 - kasaOrani.value)}`
)
</script>

<style scoped>
.nakit-trend {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.nakit-trend i {
  font-size: var(--font-xs);
}
.nakit-trend--iyi {
  color: var(--success-text);
}
.nakit-trend--kotu {
  color: var(--danger-text);
}
.nakit-trend--notr {
  color: var(--text-muted);
}
.bolum-hizli-link {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  min-height: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--accent-text);
  text-decoration: none;
  white-space: nowrap;
}
.bolum-hizli-link:hover,
.bolum-hizli-link:focus-visible {
  color: var(--accent-text);
  text-decoration: underline;
}
.bolum-hizli-link:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.bolum-hizli-link i {
  font-size: var(--font-xs);
}
.nakit-ozet {
  display: grid;
  grid-template-columns: 1.4fr 1fr 1fr;
  gap: 0;
}
.nakit-stat {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
  padding: 0 var(--space-6);
  border: 0;
  border-left: 1px solid var(--line-hairline, var(--border));
  border-radius: 0;
  background: transparent;
}
.nakit-stat:first-child {
  padding-left: 0;
  border-left: 0;
}
.nakit-stat--ana {
  background: transparent;
  border-color: var(--line-hairline, var(--border));
}
.nakit-stat-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-sm);
  font-weight: 500;
  color: var(--text-muted);
}
.nakit-stat-deger {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  letter-spacing: var(--tracking-title, -0.02em);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.nakit-stat--ana .nakit-stat-deger {
  font-size: var(--text-metric, var(--font-2xl));
}
.nakit-stat-deger + .mikro-grafik {
  margin-top: 3px;
}
.nakit-dagilim {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.nakit-dagilim-bar {
  display: flex;
  width: 100%;
  height: 8px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.nakit-dagilim-kasa {
  background: var(--accent);
}
/* Banka notr tondur; gelir/gider semantiginden ayrisir. */
.nakit-dagilim-banka {
  background: var(--text-muted);
}
.nakit-dagilim-etiketler {
  display: flex;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  color: var(--text-muted);
}
.nakit-dagilim-etiketler i {
  font-size: var(--font-xs);
}
.nakit-saglik {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-4);
  padding: var(--space-2) 0;
  border: 0;
  border-top: 1px solid var(--line-hairline, var(--border));
  border-radius: 0;
  background: transparent;
}
.nakit-saglik--risk {
  border-color: var(--line-hairline, var(--border));
  background: transparent;
}
.nakit-saglik-rozet {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--success-text);
}
.nakit-saglik--risk .nakit-saglik-rozet {
  color: var(--danger-text);
}
.nakit-saglik-metin {
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  color: var(--text-muted);
}
.nakit-saglik-metin strong {
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.nakit-saglik-metin strong.negatif {
  color: var(--danger-text);
}
.nakit-runway {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-2) 0;
  border: 0;
  border-top: 1px solid var(--line-hairline, var(--border));
  border-radius: 0;
  background: transparent;
}
.nakit-runway-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.nakit-runway-durum {
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  font-size: var(--font-2xs);
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}
.nakit-runway--iyi .nakit-runway-durum {
  background: var(--success-soft);
  color: var(--success-text);
}
.nakit-runway--uyari .nakit-runway-durum {
  background: var(--warning-soft);
  color: var(--warning-text);
}
.nakit-runway--risk .nakit-runway-durum {
  background: var(--danger-soft);
  color: var(--danger-text);
}
.nakit-runway--notr .nakit-runway-durum {
  background: var(--bg-secondary);
  color: var(--text-muted);
}
.nakit-runway-deger {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.nakit-runway-deger strong {
  font-size: var(--font-xl);
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.nakit-runway-deger span {
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  color: var(--text-muted);
}
.nakit-runway-bar {
  width: 100%;
  height: 6px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-secondary);
}
.nakit-runway-bar span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--success);
  transition: width var(--dur-base) var(--ease-standard);
}
.nakit-runway--uyari .nakit-runway-bar span {
  background: var(--warning);
}
.nakit-runway--risk .nakit-runway-bar span {
  background: var(--danger);
}
.nakit-runway--notr .nakit-runway-bar span {
  background: var(--text-muted);
}
.nakit-grafik-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}
.nakit-grafik-baslik {
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  font-weight: 600;
  color: var(--text-muted);
}
.nakit-net {
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  font-weight: 600;
  color: var(--success-text);
  font-variant-numeric: tabular-nums;
}
.nakit-net--negatif {
  color: var(--danger-text);
}
.nakit-buyuk-grafik {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.nakit-az-veri {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2) var(--space-5);
  padding: var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.nakit-az-veri-baslik {
  font-weight: 700;
  color: var(--text-secondary);
}
.nakit-az-veri-tarih {
  font-variant-numeric: tabular-nums;
}
.nakit-az-veri-deger strong {
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.nakit-bos {
  margin: 0;
  padding: var(--space-4) var(--space-3);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  text-align: center;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.finans-detay-buton {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  align-self: flex-end;
  width: auto;
  min-height: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  padding: 0 2px;
  border: 0;
  background: transparent;
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: 700;
  cursor: pointer;
}
.finans-detay-buton:hover,
.finans-detay-buton:focus-visible {
  color: var(--accent-text);
  text-decoration: underline;
}
.finans-detay-buton:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.finans-detay-buton i {
  font-size: var(--font-xs);
}
@media (max-width: 600px) {
  .finans-detay-buton {
    width: 100%;
    min-height: 44px;
    justify-content: center;
  }
  .nakit-ozet {
    grid-template-columns: 1fr 1fr;
    row-gap: var(--space-5);
  }
  .nakit-stat--ana {
    grid-column: 1 / -1;
  }
}
@media (prefers-reduced-motion: reduce) {
  .nakit-runway-bar span {
    transition: none;
  }
}
</style>
