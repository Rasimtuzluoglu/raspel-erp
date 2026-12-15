<template>
  <section
    class="kokpit-grafikler"
    data-test="kokpit-grafikler"
    :aria-busy="yukleniyor && !veriVar ? 'true' : undefined"
  >
    <FinansKarti
      :baslik="t('dashboard.kokpitSatisKategorileri')"
      ikon="pi pi-chart-pie"
      data-test="grafik-kategori-karti"
    >
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-kategori-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <button
          type="button"
          class="grafik-yenile"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </button>
      </p>
      <p
        v-else-if="kategoriDilimleri.length === 0"
        class="grafik-mesaj"
        data-test="grafik-kategori-bos"
      >
        <i
          class="pi pi-chart-pie"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <div
        v-else
        class="kategori-donut"
      >
        <DonutHalka
          :dilimler="kategoriDilimleri"
          deger-bicimi="para"
          :para-birimi="paraBirimi"
          :merkez-etiket="t('dashboard.kokpitSatisKategorileriToplam')"
          :bos-metin="t('dashboard.kokpitGrafikBos')"
          data-test="satis-kategorileri-donut"
        />
      </div>
    </FinansKarti>

    <FinansKarti
      :baslik="t('dashboard.kokpitAylikGelirGider')"
      ikon="pi pi-chart-bar"
      data-test="grafik-gelir-gider-karti"
    >
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-gelir-gider-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <button
          type="button"
          class="grafik-yenile"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </button>
      </p>
      <p
        v-else-if="!gelirGiderVar"
        class="grafik-mesaj"
        data-test="grafik-gelir-gider-bos"
      >
        <i
          class="pi pi-chart-bar"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <div
        v-else
        class="gelir-gider-grafik"
      >
        <BuyukGrafik
          tip="bar"
          :etiketler="ayEtiketleri"
          :seriler="gelirGiderSerileri"
          :yukseklik="grafikYukseklik"
          :y-tik-sayisi="4"
          :para-birimi="paraBirimi"
          :aria-label="t('dashboard.kokpitAylikGelirGider')"
          data-test="gelir-gider-grafik"
        />
        <div class="grafik-toplam">
          <span>
            {{ t('dashboard.kokpitGelir') }}:
            <strong class="gizli-veri">{{ formatPara(toplamGelir, paraBirimi) }}</strong>
          </span>
          <span>
            {{ t('dashboard.kokpitGider') }}:
            <strong class="gizli-veri">{{ formatPara(toplamGider, paraBirimi) }}</strong>
          </span>
        </div>
      </div>
    </FinansKarti>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import FinansKarti from './FinansKarti.vue'
import DonutHalka from './DonutHalka.vue'
import BuyukGrafik from './BuyukGrafik.vue'
import { formatPara } from '../../../utils/format.js'
import { useMobilEkran } from '../../../composables/useMobilEkran.js'

const props = defineProps({
  grafikler: { type: Object, default: null },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: String, default: null },
  paraBirimi: { type: String, default: 'TRY' }
})

const emit = defineEmits(['yenile'])

const { t, locale } = useI18n()
const mobil = useMobilEkran('(max-width: 900px)')

const KATEGORI_TONLARI = ['ana', 'bilgi', 'mor', 'uyari', 'olumlu', 'notr']
const EN_FAZLA_KATEGORI = 6

const veriVar = computed(() => !!props.grafikler)

const sayi = (deger) => {
  const n = Number(deger)
  return Number.isFinite(n) && n > 0 ? n : 0
}

/** Kategori satışları (gerçek veri): pozitif tutarlar, büyükten küçüğe. */
const kategoriler = computed(() => {
  const liste = Array.isArray(props.grafikler?.kategoriSatislari)
    ? props.grafikler.kategoriSatislari
    : []
  return liste
    .map((kalem, index) => ({
      etiket: kalem?.kategori || `#${index + 1}`,
      deger: sayi(kalem?.tutar)
    }))
    .filter((kalem) => kalem.deger > 0)
    .sort((a, b) => b.deger - a.deger)
})

const kategoriDilimleri = computed(() => {
  const liste = kategoriler.value
  if (liste.length === 0) return []
  if (liste.length <= EN_FAZLA_KATEGORI) {
    return liste.map((kalem, index) => ({
      anahtar: `kategori-${index}`,
      etiket: kalem.etiket,
      deger: kalem.deger,
      ton: KATEGORI_TONLARI[index % KATEGORI_TONLARI.length]
    }))
  }
  const ilk = liste.slice(0, EN_FAZLA_KATEGORI - 1).map((kalem, index) => ({
    anahtar: `kategori-${index}`,
    etiket: kalem.etiket,
    deger: kalem.deger,
    ton: KATEGORI_TONLARI[index % KATEGORI_TONLARI.length]
  }))
  const diger = liste.slice(EN_FAZLA_KATEGORI - 1).reduce((acc, kalem) => acc + kalem.deger, 0)
  return [
    ...ilk,
    {
      anahtar: 'diger',
      etiket: t('dashboard.kokpitDiger'),
      deger: diger,
      ton: KATEGORI_TONLARI[KATEGORI_TONLARI.length - 1]
    }
  ]
})

const ayEtiketi = (ay) => {
  const [yil, ayNo] = String(ay || '').split('-').map(Number)
  if (!yil || !ayNo) return ay || ''
  return new Date(yil, ayNo - 1, 1).toLocaleDateString(locale.value || 'tr-TR', { month: 'short' })
}

const aylik = computed(() => {
  const liste = Array.isArray(props.grafikler?.aylikGelirGider)
    ? props.grafikler.aylikGelirGider
    : []
  return [...liste].sort((a, b) => String(a?.ay || '').localeCompare(String(b?.ay || '')))
})

const ayEtiketleri = computed(() => aylik.value.map((satir) => ayEtiketi(satir?.ay)))

const gelirSerisi = computed(() => aylik.value.map((satir) => Number(satir?.gelir) || 0))
const giderSerisi = computed(() => aylik.value.map((satir) => Number(satir?.gider) || 0))

const gelirGiderVar = computed(() =>
  aylik.value.length > 0 &&
  (gelirSerisi.value.some((deger) => deger > 0) || giderSerisi.value.some((deger) => deger > 0))
)

const gelirGiderSerileri = computed(() => [
  {
    ad: t('dashboard.kokpitGelir'),
    degerler: gelirSerisi.value,
    renk: 'var(--accent)'
  },
  {
    ad: t('dashboard.kokpitGider'),
    degerler: giderSerisi.value,
    renk: 'var(--danger)'
  }
])

const toplamGelir = computed(() => gelirSerisi.value.reduce((acc, deger) => acc + deger, 0))
const toplamGider = computed(() => giderSerisi.value.reduce((acc, deger) => acc + deger, 0))

const grafikYukseklik = computed(() => (mobil.value ? 172 : 196))
</script>

<style scoped>
.kokpit-grafikler {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.15fr);
  align-items: stretch;
  gap: var(--kokpit-bosluk, var(--space-6));
  min-width: 0;
}
.kokpit-grafikler > * {
  min-width: 0;
}
.kategori-donut {
  display: flex;
  align-items: center;
  width: 100%;
  min-height: 184px;
  min-width: 0;
}
.gelir-gider-grafik {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-3);
  min-height: 184px;
  min-width: 0;
}
.grafik-iskelet {
  width: 100%;
  min-height: 184px;
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  animation: grafik-nabiz 1.4s ease-in-out infinite;
}
.grafik-mesaj {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  margin: 0;
  min-height: 184px;
  padding: var(--space-5);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-align: center;
}
.grafik-mesaj--hata {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
}
.grafik-yenile {
  padding: var(--space-1) var(--space-3);
  border: 1px solid currentColor;
  border-radius: var(--radius-sm);
  background: transparent;
  color: inherit;
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
  transition: opacity var(--dur-fast) var(--ease-standard);
}
.grafik-yenile:hover {
  opacity: 0.8;
}
.grafik-yenile:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.grafik-toplam {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-5);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.grafik-toplam strong {
  font-weight: 600;
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
@keyframes grafik-nabiz {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.9;
  }
}
@media (max-width: 1100px) {
  .kokpit-grafikler {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (prefers-reduced-motion: reduce) {
  .grafik-iskelet {
    animation: none;
  }
  .grafik-yenile {
    transition: none;
  }
}
</style>
