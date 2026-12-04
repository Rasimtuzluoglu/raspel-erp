<template>
  <FinansKarti
    :baslik="t('dashboard.kokpitNakitBaslik')"
    :alt-baslik="t('dashboard.kokpitNakitAltBaslik')"
    ikon="pi pi-wallet"
    :yukleniyor="yukleniyor"
    :hata="hata"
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
        :class="{ 'nakit-net--negatif': seciliNet < 0 }"
      >
        {{ t('dashboard.kokpitNakitNet') }}: {{ formatPara(seciliNet, paraBirimi) }}
      </span>
    </div>
    <div
      v-if="barEtiketleri.length > 0"
      class="nakit-buyuk-grafik"
    >
      <div
        class="nakit-grafik-secim"
        role="group"
        :aria-label="t('dashboard.kokpitNakitGunlukAkis')"
      >
        <button
          type="button"
          class="nakit-grafik-secim-buton"
          :class="{ 'nakit-grafik-secim-buton--aktif': grafikGun === 7 }"
          :aria-pressed="grafikGun === 7"
          data-test="nakit-grafik-7"
          @click="grafikGun = 7"
        >
          {{ t('dashboard.kokpitGrafik7Gun') }}
        </button>
        <button
          type="button"
          class="nakit-grafik-secim-buton"
          :class="{ 'nakit-grafik-secim-buton--aktif': grafikGun === 30 }"
          :aria-pressed="grafikGun === 30"
          data-test="nakit-grafik-30"
          @click="grafikGun = 30"
        >
          {{ t('dashboard.kokpitGrafik30Gun') }}
        </button>
      </div>
      <BuyukGrafik
        tip="bar"
        :etiketler="barEtiketleri"
        :seriler="barSerileri"
        :yukseklik="176"
        :para-birimi="paraBirimi"
        :aria-label="t('dashboard.kokpitNakitGunlukAkis')"
        data-test="nakit-gunluk-grafik"
      />
    </div>
    <p
      v-else
      class="nakit-bos"
    >
      {{ t('dashboard.kokpitNakitBos') }}
    </p>

    <div
      class="nakit-projeksiyon"
      data-test="nakit-projeksiyon"
    >
      <div class="nakit-projeksiyon-ust">
        <span class="nakit-grafik-baslik">{{ t('dashboard.kokpitNakitProjeksiyon') }}</span>
        <strong class="nakit-projeksiyon-bitis gizli-veri">
          {{ formatPara(projeksiyon.tahminiBitisBakiyesi, paraBirimi) }}
        </strong>
      </div>
      <div class="nakit-projeksiyon-detay">
        <span>{{ t('dashboard.kokpitNakitBeklenenGiris') }} <strong class="gizli-veri">{{ formatPara(projeksiyon.toplamBeklenenGiris, paraBirimi) }}</strong></span>
        <span>{{ t('dashboard.kokpitNakitBeklenenCikis') }} <strong class="gizli-veri">{{ formatPara(projeksiyon.toplamBeklenenCikis, paraBirimi) }}</strong></span>
      </div>
      <BuyukGrafik
        v-if="projeksiyonSeri.length > 1"
        :etiketler="projeksiyonEtiketleri"
        :seriler="[{ ad: t('dashboard.kokpitNakitProjeksiyon'), degerler: projeksiyonSeri, renk: 'var(--info)', dolgu: true }]"
        :yukseklik="190"
        :para-birimi="paraBirimi"
        :hedef-band="hedefBand"
        sifir-cizgisi
        :aria-label="t('dashboard.kokpitNakitProjeksiyon')"
        data-test="nakit-projeksiyon-grafik"
      />
      <p class="nakit-hedef-band-not">
        {{ t('dashboard.kokpitNakitHedefBand') }}:
        {{ formatPara(hedefBand.alt, paraBirimi) }} – {{ formatPara(hedefBand.ust, paraBirimi) }}
      </p>
    </div>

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
  </FinansKarti>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import FinansKarti from './FinansKarti.vue'
import MikroGrafik from './MikroGrafik.vue'
import BuyukGrafik from './BuyukGrafik.vue'
import { formatPara } from '../../../utils/format.js'
import { NAKIT_GUVENLI_BANT } from '../../../utils/nakitSabitleri.js'

const props = defineProps({
  veri: { type: Object, default: null },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: String, default: null },
  paraBirimi: { type: String, default: 'TRY' }
})

const emit = defineEmits(['detay'])
const { t, locale } = useI18n()

const grafikGun = ref(7)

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
const gunlukSeri = computed(() => gunlukAkis.value.map((gun) => Number(gun.net) || 0))
const gunlukNet = computed(() => gunlukSeri.value.reduce((toplamDeger, deger) => toplamDeger + deger, 0))
const projeksiyon = computed(() => nakit.value.projeksiyon || {})
const seciliNet = computed(() => {
  if (grafikGun.value !== 30) return gunlukNet.value
  const giris = Number(projeksiyon.value.toplamBeklenenGiris) || 0
  const cikis = Number(projeksiyon.value.toplamBeklenenCikis) || 0
  return giris - cikis
})
const projeksiyonSeri = computed(() => {
  const gunler = Array.isArray(projeksiyon.value.gunluk) ? projeksiyon.value.gunluk : []
  return gunler.map((gun) => Number(gun.kumulatif) || 0)
})

const gunEtiketi = (tarih) => {
  const zaman = new Date(tarih)
  if (Number.isNaN(zaman.getTime())) return ''
  return zaman.toLocaleDateString(locale.value || 'tr-TR', { day: '2-digit', month: '2-digit' })
}
const barKaynagi = computed(() =>
  grafikGun.value === 30
    ? (Array.isArray(projeksiyon.value.gunluk) ? projeksiyon.value.gunluk : [])
    : gunlukAkis.value
)
const barEtiketleri = computed(() => barKaynagi.value.map((gun) => gunEtiketi(gun.tarih)))
const barSerileri = computed(() => [
  {
    ad: t('dashboard.kokpitNakitGiris'),
    degerler: barKaynagi.value.map((gun) => Number(gun.giris) || 0),
    renk: 'var(--success)'
  },
  {
    ad: t('dashboard.kokpitNakitCikis'),
    degerler: barKaynagi.value.map((gun) => Number(gun.cikis) || 0),
    renk: 'var(--danger)'
  }
])
const projeksiyonEtiketleri = computed(() =>
  (Array.isArray(projeksiyon.value.gunluk) ? projeksiyon.value.gunluk : [])
    .map((gun) => gunEtiketi(gun.tarih))
)
const hedefBand = computed(() => ({ alt: 0, ust: NAKIT_GUVENLI_BANT }))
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
  font-size: 12px;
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
  font-size: 12px;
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
  gap: 6px;
}
.nakit-stat {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
  padding: 7px 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
}
.nakit-stat--ana {
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.nakit-stat-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-muted);
}
.nakit-stat-deger {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.nakit-stat--ana .nakit-stat-deger {
  font-size: 19px;
}
.nakit-stat-deger + .mikro-grafik {
  margin-top: 3px;
}
.nakit-dagilim {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.nakit-dagilim-bar {
  display: flex;
  width: 100%;
  height: 7px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.nakit-dagilim-kasa {
  background: var(--accent);
}
.nakit-dagilim-banka {
  background: var(--info);
}
.nakit-dagilim-etiketler {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  color: var(--text-muted);
}
.nakit-dagilim-etiketler i {
  font-size: 12px;
}
.nakit-saglik {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 5px 10px;
  padding: 7px 8px;
  border: 1px solid var(--success-border);
  border-radius: var(--radius-sm);
  background: var(--success-soft);
}
.nakit-saglik--risk {
  border-color: var(--danger-border);
  background: var(--danger-soft);
}
.nakit-saglik-rozet {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 700;
  color: var(--success-text);
}
.nakit-saglik--risk .nakit-saglik-rozet {
  color: var(--danger-text);
}
.nakit-saglik-metin {
  font-size: 12px;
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
  gap: 5px;
  padding: 7px 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
}
.nakit-runway-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  color: var(--text-muted);
}
.nakit-runway-durum {
  padding: 1px 5px;
  border-radius: var(--radius-pill);
  font-size: 12px;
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
  gap: 6px;
}
.nakit-runway-deger strong {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.nakit-runway-deger span {
  font-size: 12px;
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
  gap: 8px;
}
.nakit-grafik-baslik {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-muted);
}
.nakit-net {
  font-size: 12px;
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
  gap: 4px;
  min-width: 0;
}
.nakit-grafik-secim {
  display: inline-flex;
  align-self: flex-end;
  padding: 2px;
  border: 1px solid var(--border);
  border-radius: 999px;
  background: var(--bg-muted);
}
.nakit-grafik-secim-buton {
  padding: 3px 9px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: var(--text-muted);
  font-family: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}
.nakit-grafik-secim-buton--aktif {
  background: var(--bg-card);
  color: var(--accent-text);
  box-shadow: var(--elev-1);
}
.nakit-grafik-secim-buton:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.nakit-hedef-band-not {
  margin: 0;
  font-size: 12px;
  color: var(--text-muted);
}
.nakit-bos {
  margin: 0;
  padding: 10px 6px;
  text-align: center;
  font-size: 12px;
  color: var(--text-muted);
}
.nakit-projeksiyon {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 8px 9px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
}
.nakit-projeksiyon-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.nakit-projeksiyon-bitis {
  font-size: 14px;
  font-weight: 700;
  color: var(--info-text);
  font-variant-numeric: tabular-nums;
}
.nakit-projeksiyon-detay {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  font-size: 12px;
  color: var(--text-muted);
}
.nakit-projeksiyon-detay strong {
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.finans-detay-buton {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  align-self: flex-end;
  width: auto;
  padding: 4px 2px;
  border: 0;
  background: transparent;
  color: var(--accent-text);
  font-size: 12px;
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
  font-size: 12px;
}
@media (max-width: 600px) {
  .finans-detay-buton {
    width: 100%;
    min-height: 44px;
    justify-content: center;
  }
  .nakit-ozet {
    grid-template-columns: 1fr 1fr;
  }
  .nakit-stat--ana {
    grid-column: 1 / -1;
  }
}
</style>
