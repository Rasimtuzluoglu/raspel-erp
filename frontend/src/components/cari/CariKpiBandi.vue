<template>
  <div
    v-if="!yukleniyor"
    class="cari-kpi"
  >
    <button
      type="button"
      class="cari-kpi-tikla"
      data-test="kpi-toplam"
      :title="t('cariHesaplar.toplamCari')"
      @click="emit('temizle')"
    >
      <KpiKart
        :baslik="t('cariHesaplar.toplamCari')"
        :deger="toplamDeger"
        :para-birimi="false"
        ikon="pi pi-users"
        ton="bilgi"
        :compact="mobil"
      />
    </button>
    <button
      type="button"
      class="cari-kpi-tikla"
      :class="{ 'cari-kpi-tikla--aktif': filtreBakiye === 'alacak' }"
      data-test="kpi-alacak"
      :aria-pressed="filtreBakiye === 'alacak' ? 'true' : 'false'"
      :title="t('cariHesaplar.bizeBorclu')"
      @click="bakiyeSec('alacak')"
    >
      <KpiKart
        :baslik="t('cariHesaplar.bizeBorclu')"
        :deger="cariOzet.alacakli ?? 0"
        ikon="pi pi-arrow-down-left"
        ton="tehlike"
        :compact="mobil"
      >
        <template #deger>
          {{ formatCariBakiye(-Math.abs(Number(cariOzet.alacakli || 0))) }}
        </template>
      </KpiKart>
    </button>
    <button
      type="button"
      class="cari-kpi-tikla"
      :class="{ 'cari-kpi-tikla--aktif': filtreBakiye === 'borc' }"
      data-test="kpi-borc"
      :aria-pressed="filtreBakiye === 'borc' ? 'true' : 'false'"
      :title="t('cariHesaplar.bizBorcluyuz')"
      @click="bakiyeSec('borc')"
    >
      <KpiKart
        :baslik="t('cariHesaplar.bizBorcluyuz')"
        :deger="cariOzet.borclu ?? 0"
        ikon="pi pi-arrow-up-right"
        ton="basari"
        :compact="mobil"
      >
        <template #deger>
          {{ formatCariBakiye(Number(cariOzet.borclu || 0)) }}
        </template>
      </KpiKart>
    </button>
  </div>

  <p
    v-if="!yukleniyor && aktifFiltreler.length > 0"
    class="cari-kpi-not"
  >
    {{ t('cariHesaplar.kpiTumCariNotu') }}
  </p>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import KpiKart from '../KpiKart.vue'
import { useMobilEkran } from '../../composables/useMobilEkran.js'
import { formatCariBakiye } from '../../utils/cariBakiye.js'

const props = defineProps({
  cariOzet: { type: Object, default: () => ({}) },
  toplamKayit: { type: [Number, String], default: 0 },
  filtreBakiye: { type: String, default: null },
  yukleniyor: { type: Boolean, default: false },
  aktifFiltreler: { type: Array, default: () => [] }
})

const emit = defineEmits(['temizle', 'bakiye-filtre'])
const { t } = useI18n()
// Mobil/tablet (<=768px): 2 sutun + son kart tam satir, kompakt KpiKart.
const mobil = useMobilEkran('(max-width: 768px)')

const toplamDeger = computed(() => props.cariOzet.toplamKayit ?? props.toplamKayit)
const bakiyeSec = (yon) => emit('bakiye-filtre', yon)
</script>

<style scoped>
.cari-kpi {
  display: grid;
  /* Masaustu: 3 kart yan yana. */
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-5);
  margin-bottom: var(--space-6);
}
/* Mobil/tablet: 2 sutun + son kart tam satir; kartlar kompakt kalir. */
@media (max-width: 768px) {
  .cari-kpi {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-3);
    margin-bottom: var(--space-5);
  }
  .cari-kpi > .cari-kpi-tikla:last-child {
    grid-column: 1 / -1;
  }
}
.cari-kpi-tikla {
  display: block;
  width: 100%;
  min-width: 0;
  padding: 0;
  border: 0;
  border-radius: var(--radius-card);
  background: transparent;
  font: inherit;
  text-align: left;
  cursor: pointer;
}
.cari-kpi-tikla:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.cari-kpi-tikla--aktif {
  box-shadow: 0 0 0 2px var(--accent);
  border-radius: var(--radius-card);
}
.cari-kpi-not {
  margin: -8px 0 10px;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
</style>
