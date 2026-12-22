<template>
  <div class="fiyat-gecmisi-panel">
    <div class="fiyat-gecmisi-ust">
      <i class="pi pi-chart-line" />
      <span>{{ $t('faturalar.alisFiyatGecmisi') }}</span>
      <span :class="['trend-rozet', (fiyatGecmisi.trend || '').toLowerCase()]">{{
        trendLabel(fiyatGecmisi.trend)
      }}</span>
    </div>
    <div class="fiyat-gecmisi-liste">
      <div
        v-for="(kayit, i) in fiyatGecmisi.gecmis"
        :key="i"
        class="fiyat-gecmisi-item"
      >
        <span class="fg-tarih">{{ formatDate(kayit.tarih) }}</span>
        <span class="fg-fatura">{{ kayit.faturaNumarasi }}</span>
        <span class="fg-fiyat">{{ formatCurrency(kayit.birimFiyat) }}</span>
      </div>
    </div>
    <div
      v-if="fiyatGecmisi.guncelFiyat"
      class="fiyat-gecmisi-guncel"
    >
      {{ $t('faturalar.guncelSatisFiyati') }}: <strong>{{ formatCurrency(fiyatGecmisi.guncelFiyat) }}</strong>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../utils/format.js'

defineProps({
  fiyatGecmisi: { type: Object, default: null }
})

import { formatTarih as formatDate } from '../utils/format.js'

const { t } = useI18n()

const trendLabel = (trend) =>
  ({
    ARTIS: t('faturalar.trendYukseliyor'),
    AZALIS: t('faturalar.trendDusuyor'),
    STABIL: t('faturalar.trendSabit')
  })[trend] || '-'
</script>

<style scoped>
.fiyat-gecmisi-panel {
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: 12px 14px;
  margin-bottom: 15px;
}
.fiyat-gecmisi-ust {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--accent-text);
  margin-bottom: 8px;
}
.fiyat-gecmisi-liste {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.fiyat-gecmisi-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.fg-tarih {
  width: 80px;
  flex-shrink: 0;
}
.fg-fatura {
  flex: 1;
}
.fg-fiyat {
  font-weight: 600;
  color: var(--text-primary);
}
.fiyat-gecmisi-guncel {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid var(--border);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.trend-rozet {
  margin-left: auto;
  padding: 1px 8px;
  border-radius: var(--radius-20);
  font-size: var(--font-xs);
  font-weight: 600;
}
.trend-rozet.artis {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.trend-rozet.azalis {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.trend-rozet.stabil {
  background: var(--bg-muted);
  color: var(--text-muted);
}
</style>
