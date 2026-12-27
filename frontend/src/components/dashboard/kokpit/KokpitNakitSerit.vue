<template>
  <section
    v-if="gorunur"
    class="nakit-serit"
    data-test="kokpit-nakit-serit"
    :aria-labelledby="baslikId"
    :aria-busy="iskelet ? 'true' : undefined"
  >
    <template v-if="iskelet">
      <div
        class="nakit-serit-metin"
        aria-hidden="true"
      >
        <Skeleton class="nakit-serit-iskelet nakit-serit-iskelet--kisa" />
        <Skeleton class="nakit-serit-iskelet nakit-serit-iskelet--deger" />
        <Skeleton class="nakit-serit-iskelet nakit-serit-iskelet--durum" />
        <Skeleton class="nakit-serit-iskelet nakit-serit-iskelet--meta" />
        <Skeleton class="nakit-serit-iskelet nakit-serit-iskelet--band" />
        <Skeleton class="nakit-serit-iskelet nakit-serit-iskelet--link" />
      </div>
      <div
        class="nakit-serit-grafik"
        aria-hidden="true"
      >
        <Skeleton class="nakit-serit-iskelet nakit-serit-iskelet--grafik" />
      </div>
    </template>

    <template v-else>
      <div class="nakit-serit-metin">
        <h2
          :id="baslikId"
          class="nakit-serit-baslik"
        >
          {{ t('dashboard.kokpitNakitSeritBaslik') }}
        </h2>
        <strong class="nakit-serit-deger gizli-veri">{{ formatPara(gosterilenBitis ?? tahminiBitis, paraBirimi) }}</strong>
        <p
          class="nakit-serit-durum"
          :class="durum.sinif"
        >
          <i
            class="pi nakit-serit-durum-ikon"
            :class="durum.ikon"
            aria-hidden="true"
          />
          <span>{{ durumMetni }}</span>
        </p>

        <p class="nakit-serit-meta">
          <span>
            {{ t('dashboard.kokpitNakitSeritBaslangic') }}
            <strong class="gizli-veri">{{ formatPara(baslangic, paraBirimi) }}</strong>
          </span>
          <span>
            {{ t('dashboard.kokpitNakitBeklenenGiris') }}
            <strong class="gizli-veri">{{ formatPara(beklenenGiris, paraBirimi) }}</strong>
          </span>
          <span>
            {{ t('dashboard.kokpitNakitBeklenenCikis') }}
            <strong class="gizli-veri">{{ formatPara(beklenenCikis, paraBirimi) }}</strong>
          </span>
        </p>
        <p class="nakit-serit-meta nakit-serit-meta--band">
          {{ t('dashboard.kokpitNakitHedefBand') }}:
          {{ formatPara(hedefBand.alt, paraBirimi) }} – {{ formatPara(hedefBand.ust, paraBirimi) }}
        </p>

        <div
          v-if="negatifProjeksiyon"
          class="nakit-serit-negatif"
          data-test="nakit-projeksiyon-uyari"
        >
          <i
            class="pi pi-exclamation-triangle nakit-serit-negatif-ikon"
            aria-hidden="true"
          />
          <p class="nakit-serit-negatif-not">
            {{ t('dashboard.kokpitNakitNegatifNot') }}
          </p>
          <Button
            as-child
            variant="outline"
            size="sm"
            class="nakit-serit-link nakit-serit-tahsilat-cta h-auto focus-visible:ring-0"
          >
            <router-link
              to="/tahsilat"
              data-test="nakit-projeksiyon-tahsilat-cta"
            >
              {{ t('dashboard.kokpitNakitTahsilatCta') }}
              <i
                class="pi pi-arrow-right"
                aria-hidden="true"
              />
            </router-link>
          </Button>
        </div>

        <router-link
          to="/kasa"
          class="nakit-serit-link"
          data-test="kokpit-nakit-serit-detay"
        >
          {{ t('dashboard.kokpitNakitSeritDetay') }}
          <i
            class="pi pi-arrow-right"
            aria-hidden="true"
          />
        </router-link>
      </div>

      <div class="nakit-serit-grafik">
        <BuyukGrafik
          tip="line"
          :etiketler="etiketler"
          :seriler="seriler"
          :yukseklik="grafikYukseklik"
          :y-tik-sayisi="3"
          :y-etiket-genisligi="56"
          :para-birimi="paraBirimi"
          :hedef-band="hedefBand"
          sifir-cizgisi
          son-etiket
          :son-etiket-riskli="riskli"
          :aria-label="t('dashboard.kokpitNakitSeritGrafikAria')"
          data-test="kokpit-nakit-serit-grafik"
        />
      </div>
    </template>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import BuyukGrafik from './BuyukGrafik.vue'
import { formatPara } from '../../../utils/format.js'
import { NAKIT_GUVENLI_BANT } from '../../../utils/nakitSabitleri.js'
import { useMobilEkran } from '../../../composables/useMobilEkran.js'
import { useSayacSayi } from '../../../composables/useSayac.js'

const props = defineProps({
  projeksiyon: { type: Object, default: null },
  /** Başlangıç bakiyesi projeksiyonda yoksa kullanılacak yedek (nakit.toplam). */
  nakitToplam: { type: [Number, String], default: null },
  paraBirimi: { type: String, default: 'TRY' },
  yukleniyor: { type: Boolean, default: false }
})

const { t, locale } = useI18n()

const baslikId = 'kokpit-nakit-serit-baslik'
const mobil = useMobilEkran('(max-width: 900px)')

const gunluk = computed(() => (
  Array.isArray(props.projeksiyon?.gunluk) ? props.projeksiyon.gunluk : []
))
const veriVar = computed(() => gunluk.value.length > 1)
const iskelet = computed(() => props.yukleniyor && !veriVar.value)
const gorunur = computed(() => veriVar.value || iskelet.value)
const tahminiBitis = computed(() => Number(props.projeksiyon?.tahminiBitisBakiyesi) || 0)
// Ilk yuklemede sayim animasyonu; canli guncellemelerde dogrudan yeni deger.
const { gorunen: gosterilenBitis } = useSayacSayi(tahminiBitis, { sadeceIlkAnimasyon: true })
const gecerliSayi = (deger) => {
  if (deger === null || deger === undefined || deger === '') return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}
const baslangic = computed(() => {
  const projeksiyonBaslangic = gecerliSayi(props.projeksiyon?.baslangicBakiyesi)
  if (projeksiyonBaslangic !== null) return projeksiyonBaslangic
  const toplam = gecerliSayi(props.nakitToplam)
  if (toplam !== null) return toplam
  const ilk = gecerliSayi(gunluk.value[0]?.kumulatif)
  return ilk ?? 0
})
const beklenenGiris = computed(() => Number(props.projeksiyon?.toplamBeklenenGiris) || 0)
const beklenenCikis = computed(() => Number(props.projeksiyon?.toplamBeklenenCikis) || 0)

/**
 * Güvenli bant: detay kartındaki `hedefBand` ile aynı semantik — 0 ile
 * `NAKIT_GUVENLI_BANT` arası "bantta". Altına düşen bakiye risk, bandın üstü
 * de güvenli kabul edilir (risk değil). Eşik tek kaynaktan gelir.
 */
const DURUMLAR = {
  altinda: {
    anahtar: 'dashboard.kokpitNakitSeritAltinda',
    sinif: 'nakit-serit-durum--risk',
    ikon: 'pi-exclamation-triangle'
  },
  bantta: {
    anahtar: 'dashboard.kokpitNakitSeritBantta',
    sinif: 'nakit-serit-durum--iyi',
    ikon: 'pi-check-circle'
  },
  ustunde: {
    anahtar: 'dashboard.kokpitNakitSeritUstunde',
    sinif: 'nakit-serit-durum--iyi',
    ikon: 'pi-check-circle'
  }
}
const durum = computed(() => {
  if (tahminiBitis.value < 0) return DURUMLAR.altinda
  if (tahminiBitis.value > NAKIT_GUVENLI_BANT) return DURUMLAR.ustunde
  return DURUMLAR.bantta
})
const durumMetni = computed(() => t(durum.value.anahtar))
const riskli = computed(() => durum.value === DURUMLAR.altinda)
const negatifProjeksiyon = computed(() => veriVar.value && tahminiBitis.value < 0)
const hedefBand = computed(() => ({ alt: 0, ust: NAKIT_GUVENLI_BANT }))
const grafikYukseklik = computed(() => (mobil.value ? 168 : 210))

const gunEtiketi = (tarih) => {
  const zaman = new Date(tarih)
  if (Number.isNaN(zaman.getTime())) return ''
  return zaman.toLocaleDateString(locale.value || 'tr-TR', { day: '2-digit', month: '2-digit' })
}

// İlk nokta "Bugün" = gerçek başlangıç bakiyesi; ardından günlük kümülatifler.
// İki dizi her zaman aynı uzunlukta (gunluk.length + 1).
const etiketler = computed(() => [
  t('dashboard.kokpitNakitBugun'),
  ...gunluk.value.map((gun) => gunEtiketi(gun?.tarih))
])
const seriler = computed(() => [{
  ad: t('dashboard.kokpitNakitProjeksiyon'),
  degerler: [baslangic.value, ...gunluk.value.map((gun) => Number(gun?.kumulatif) || 0)],
  renk: riskli.value ? 'var(--danger)' : 'var(--accent)',
  dolgu: true
}])
</script>

<style scoped>
.nakit-serit {
  display: grid;
  grid-template-columns: minmax(240px, 320px) minmax(0, 1fr);
  align-items: center;
  gap: var(--space-5);
  min-width: 0;
  padding: var(--space-5) var(--space-6);
  border: 1px solid var(--surface-border, var(--line));
  border-radius: var(--radius-panel);
  background: var(--surface-bg, var(--bg-card));
  box-shadow: var(--shadow-surface, var(--surface-shadow));
  transition:
    border-color var(--dur-base) var(--ease-out),
    box-shadow var(--dur-base) var(--ease-out);
}
.nakit-serit:hover {
  border-color: var(--line-strong, var(--border-strong));
  box-shadow: var(--shadow-surface, var(--surface-shadow));
}
.nakit-serit-metin {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  gap: var(--space-2);
  min-width: 0;
}
.nakit-serit-baslik {
  margin: 0;
  font-size: var(--text-card-title, var(--font-lg));
  font-weight: var(--weight-semibold);
  letter-spacing: -0.01em;
  color: var(--text-primary);
}
.nakit-serit-deger {
  max-width: 100%;
  font-size: var(--text-kpi-lg, var(--font-3xl));
  font-weight: var(--weight-semibold);
  line-height: 1.1;
  letter-spacing: var(--tracking-title, -0.02em);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.nakit-serit-durum {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 100%;
  margin: 0;
  font-size: var(--font-md);
  font-weight: 500;
  line-height: 1.3;
}
.nakit-serit-durum span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.nakit-serit-durum-ikon {
  flex-shrink: 0;
  font-size: var(--font-xs);
}
.nakit-serit-durum--risk {
  color: var(--danger-text);
}
.nakit-serit-durum--iyi {
  color: var(--success-text);
}
.nakit-serit-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 2px 12px;
  margin: 0;
  font-size: var(--font-xs);
  line-height: 1.4;
  color: var(--text-muted);
}
.nakit-serit-meta strong {
  font-weight: 600;
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.nakit-serit-meta--band {
  color: var(--text-muted);
}
.nakit-serit-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-height: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  margin-top: 2px;
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: 600;
  text-decoration: none;
}
.nakit-serit-negatif {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-1) var(--space-3);
  margin-top: var(--space-1);
  padding-top: var(--space-3);
  border-top: 1px solid var(--line-hairline, var(--border));
}
.nakit-serit-negatif-ikon {
  flex-shrink: 0;
  font-size: var(--font-md);
  color: var(--danger-text);
}
.nakit-serit-negatif-not {
  flex: 1 1 200px;
  min-width: 0;
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.45;
  color: var(--danger-text);
}
/* İkincil CTA: ekrandaki tek solid aksan Hızlı İşlemler'deki "Tahsilat" kalır. */
.nakit-serit-tahsilat-cta {
  margin-top: 0;
  padding: 0 var(--space-4);
  min-height: 32px;
  border: 1px solid var(--accent-border, var(--accent));
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--accent-text);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
}
.nakit-serit-link:focus-visible {
  color: var(--accent-text);
  text-decoration: underline;
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
@media (hover: hover) and (pointer: fine) {
  .nakit-serit-link:hover {
    color: var(--accent-text);
    text-decoration: underline;
  }
  .nakit-serit-tahsilat-cta:hover,
  .nakit-serit-tahsilat-cta:focus-visible {
    color: var(--accent-text);
    border-color: var(--accent-border, var(--accent));
    background: var(--accent-soft);
    text-decoration: none;
  }
}
.nakit-serit-grafik {
  min-width: 0;
}
.nakit-serit-iskelet {
  display: block;
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  animation: nakit-serit-nabiz 1.4s ease-in-out infinite;
}
/* Iskelet gercek metin sutununun satirlarini birebir rezerve eder: baslik,
   deger, durum, meta (2 satir), hedef bant ve detay linki (CLS onlenir). */
.nakit-serit-iskelet--kisa {
  width: 120px;
  max-width: 100%;
  height: 12px;
}
.nakit-serit-iskelet--deger {
  width: 180px;
  max-width: 100%;
  height: 38px;
}
.nakit-serit-iskelet--durum {
  width: 140px;
  max-width: 100%;
  height: 16px;
}
.nakit-serit-iskelet--meta {
  width: 100%;
  height: 34px;
}
.nakit-serit-iskelet--band {
  width: 72%;
  max-width: 100%;
  height: 16px;
}
.nakit-serit-iskelet--link {
  width: 92px;
  max-width: 100%;
  height: 18px;
}
.nakit-serit-iskelet--grafik {
  width: 100%;
  height: 210px;
  border-radius: var(--radius-md);
}
@keyframes nakit-serit-nabiz {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.9;
  }
}
@media (prefers-reduced-motion: reduce) {
  .nakit-serit-iskelet {
    animation: none;
  }
  .nakit-serit {
    transition: none;
  }
  .nakit-serit:hover {
    transform: none;
  }
}
/* Mobil: tek kolon, metin + kompakt grafik alt alta. */
@media (max-width: 900px) {
  .nakit-serit {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-3);
    padding: var(--space-5);
  }
  .nakit-serit-deger {
    font-size: var(--font-2xl);
  }
  .nakit-serit-iskelet--deger {
    height: 22px;
  }
  .nakit-serit-iskelet--grafik {
    height: 168px;
  }
}
/* Dokunmatik: detay linki 44px hedefe çıkar. */
@media (hover: none) and (pointer: coarse) {
  .nakit-serit-link {
    min-height: 44px;
    align-items: center;
  }
  .nakit-serit-iskelet--link {
    height: 44px;
  }
}
</style>
