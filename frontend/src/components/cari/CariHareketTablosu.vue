<template>
  <div
    v-if="yukleniyor"
    class="loading"
  >
    <p><i class="pi pi-spin pi-spinner" /> {{ t('cariHesaplar.hareketlerYukleniyor') }}</p>
  </div>

  <div
    v-else
    class="table-container"
  >
    <AppDataTable
      :value="bakiye"
      striped-rows
      :rows="10"
      :paginator="true"
      size="small"
    >
      <Column
        field="hareketTarihi"
        :header="t('common.date')"
        style="width: 120px"
      >
        <template #body="slotProps">
          {{ formatDate(slotProps.data.hareketTarihi) }}
        </template>
      </Column>
      <Column
        field="tur"
        :header="t('cariHesaplar.tur')"
        style="width: 100px"
      >
        <template #body="slotProps">
          <span :class="['badge', cariRozetSinifi(slotProps.data.tur)]">
            {{ hareketTuruEtiketi(slotProps.data.tur) }}
          </span>
        </template>
      </Column>
      <Column
        field="tutar"
        :header="t('common.amount')"
        style="width: 120px"
      >
        <template #body="slotProps">
          <span :class="cariTutarSinifi(slotProps.data.tur)">
            {{ cariTutarIsareti(slotProps.data.tur) }}{{ formatCurrency(slotProps.data.tutar) }}
          </span>
        </template>
      </Column>
      <Column
        field="aciklama"
        :header="t('common.description')"
      />
      <Column
        field="bakiye"
        :header="t('cariHesaplar.bakiye')"
        style="width: 130px"
      >
        <template #body="slotProps">
          <span :class="bakiyeSinifi(slotProps.data.bakiye)">
            {{ formatCariBakiye(slotProps.data.bakiye) }}
          </span>
        </template>
      </Column>
      <template #empty>
        <EmptyState
          v-if="hareketler && hareketler.length === 0"
          :message="t('cariHesaplar.hareketYok')"
          icon="pi pi-list"
        />
      </template>
    </AppDataTable>

    <!-- Sekmeler (faturalar, özel fiyatlar, ürün geçmişi, notlar) parent'tan gelir. -->
    <slot />
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { formatCurrency, formatDate } from '../../utils/format.js'
import { cariBakiyeYonu, formatCariBakiye } from '../../utils/cariBakiye.js'
import {
  CARI_TUR_ANAHTARLARI,
  cariRozetSinifi,
  cariTurKodu,
  cariTutarIsareti,
  cariTutarSinifi
} from '../../utils/cariDefter.js'

/**
 * Cari hareket tablosu (bakiye yürüyen sütunu dâhil) + yükleme durumu.
 * Sekmeler `slot` ile parent'tan verilir; bileşen veri çekmez.
 */
defineProps({
  hareketler: { type: Array, default: () => [] },
  bakiye: { type: Array, default: () => [] },
  yukleniyor: { type: Boolean, default: false }
})

const { t } = useI18n()

/** Bakiye rengi: negatif kirmizi, pozitif yesil, sifir notr. */
const bakiyeSinifi = (bakiye) => {
  const yon = cariBakiyeYonu(bakiye)
  if (yon === 'negatif') return 'negative'
  if (yon === 'pozitif') return 'positive'
  return 'notr'
}

// Etiket/yön eşlemesi ortak yardımcıdan gelir: ALACAK, SATIS_FATURA, ALIS_IADE
// gibi defter türleri de doğru yönde gösterilir.
const hareketTuruEtiketi = (tur) => {
  const kod = cariTurKodu(tur)
  const anahtar = CARI_TUR_ANAHTARLARI[kod]
  return anahtar ? t(`cariHesaplar.${anahtar}`) : kod || '-'
}
</script>

<style scoped>
.loading {
  text-align: center;
  padding: 40px;
  color: var(--text-muted);
  font-size: var(--font-16);
}

.table-container {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 14px;
}

.badge {
  padding: 4px 12px;
  border-radius: var(--radius-20);
  font-size: var(--font-xs);
  font-weight: bold;
}

.positive {
  color: var(--success-text);
  font-weight: bold;
}

.negative {
  color: var(--danger-text);
  font-weight: bold;
}

.notr {
  color: var(--text-muted);
  font-weight: bold;
}
</style>
