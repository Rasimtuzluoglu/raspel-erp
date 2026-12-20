<template>
  <div
    class="tender-liste"
    data-test="tender-liste"
  >
    <div class="tender-baslik-satir">
      <span class="tender-baslik">
        <i class="pi pi-credit-card" />
        {{ t('hizliSatis.karmaOdeme') }}
      </span>
      <button
        type="button"
        class="tender-ekle-btn"
        data-test="tender-ekle"
        @click="$emit('ekle')"
      >
        <i class="pi pi-plus" /> {{ t('hizliSatis.tenderEkle') }}
      </button>
    </div>

    <p
      v-if="tenderler.length === 0"
      class="tender-bos"
    >
      {{ t('hizliSatis.tenderBos') }}
    </p>

    <div
      v-for="(satir, idx) in tenderler"
      :key="satir.id"
      class="tender-satir"
      data-test="tender-satir"
    >
      <div class="tender-satir-ust">
        <span class="tender-sira">{{ idx + 1 }}</span>
        <Dropdown
          :model-value="satir.odemeYontemi"
          :options="yontemSecenekleri"
          option-label="label"
          option-value="value"
          class="tender-yontem"
          :aria-label="t('hizliSatis.odemeYontemi')"
          data-test="tender-yontem"
          @update:model-value="$emit('yontem-degistir', satir.id, $event)"
        />
        <InputNumber
          :model-value="satir.tutar"
          :min="0"
          :max="hedefToplam"
          mode="currency"
          currency="TRY"
          locale="tr-TR"
          class="tender-tutar"
          :aria-label="t('hizliSatis.tenderTutar')"
          data-test="tender-tutar"
          @update:model-value="$emit('guncelle', satir.id, { tutar: $event })"
        />
        <button
          type="button"
          class="tender-sil-btn"
          :aria-label="t('hizliSatis.tenderSil')"
          :title="t('hizliSatis.tenderSil')"
          data-test="tender-sil"
          @click="$emit('sil', satir.id)"
        >
          <i class="pi pi-trash" />
        </button>
      </div>

      <div class="tender-satir-hesap">
        <Dropdown
          v-if="satir.odemeYontemi === 'NAKIT' || satir.odemeYontemi === 'TAKSIT'"
          :model-value="satir.kasaId"
          :options="kasalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('hizliSatis.kasaSecin')"
          show-clear
          class="tender-hesap-secim"
          @update:model-value="$emit('guncelle', satir.id, { kasaId: $event })"
        />
        <Dropdown
          v-if="satir.odemeYontemi === 'HAVALE' || satir.odemeYontemi === 'KART'"
          :model-value="satir.bankaId"
          :options="bankalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('hizliSatis.bankaSecin')"
          show-clear
          class="tender-hesap-secim"
          @update:model-value="$emit('guncelle', satir.id, { bankaId: $event })"
        />
        <Dropdown
          v-if="satir.odemeYontemi === 'KART' || satir.odemeYontemi === 'TAKSIT'"
          :model-value="satir.posTerminaliId"
          :options="posTerminalleri"
          option-label="ad"
          option-value="id"
          :placeholder="t('hizliSatis.posSecin')"
          show-clear
          class="tender-hesap-secim"
          @update:model-value="$emit('guncelle', satir.id, { posTerminaliId: $event })"
        />
        <InputNumber
          v-if="satir.odemeYontemi === 'TAKSIT'"
          :model-value="satir.taksitSayisi || 1"
          :min="1"
          :max="60"
          show-buttons
          class="tender-taksit-sayi"
          :placeholder="t('hizliSatis.taksitSayisi')"
          @update:model-value="$emit('guncelle', satir.id, { taksitSayisi: $event })"
        />
        <button
          v-if="kalan > 0"
          type="button"
          class="tender-kalan-btn"
          data-test="tender-kalan-aktar"
          @click="$emit('kalan-aktar', satir.id)"
        >
          <i class="pi pi-arrow-down" /> {{ t('hizliSatis.tenderKalanAktar') }}
        </button>
      </div>
    </div>

    <div class="tender-durum">
      <span>
        {{ t('hizliSatis.tenderToplam') }}:
        <strong>{{ formatCurrency(tenderToplam) }}</strong>
      </span>
      <span
        v-if="kalan > 0"
        class="tender-durum-kalan"
        data-test="tender-kalan"
      >
        {{ t('hizliSatis.kalan') }}: <strong>{{ formatCurrency(kalan) }}</strong>
      </span>
      <span
        v-if="fazla > 0"
        class="tender-durum-fazla"
        data-test="tender-fazla"
      >
        {{ t('hizliSatis.tenderFazla') }}: <strong>{{ formatCurrency(fazla) }}</strong>
      </span>
      <span
        v-if="fazla === 0 && kalan === 0 && tenderler.length > 0"
        class="tender-durum-tamam"
      >
        <i class="pi pi-check-circle" /> {{ t('hizliSatis.tenderTamam') }}
      </span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../utils/format.js'

const props = defineProps({
  tenderler: { type: Array, default: () => [] },
  kasalar: { type: Array, default: () => [] },
  bankalar: { type: Array, default: () => [] },
  posTerminalleri: { type: Array, default: () => [] },
  musteriVar: { type: Boolean, default: false },
  hedefToplam: { type: Number, default: 0 },
  kalan: { type: Number, default: 0 },
  fazla: { type: Number, default: 0 },
  yontemler: { type: Array, default: () => ['NAKIT', 'KART', 'HAVALE', 'TAKSIT', 'VERESIYE'] }
})

defineEmits(['ekle', 'guncelle', 'sil', 'kalan-aktar', 'yontem-degistir'])

const { t } = useI18n()

const ETIKET_ANAHTARI = {
  NAKIT: 'hizliSatis.nakit',
  KART: 'hizliSatis.kart',
  HAVALE: 'hizliSatis.havale',
  TAKSIT: 'hizliSatis.taksit',
  VERESIYE: 'hizliSatis.veresiye'
}

const yontemSecenekleri = computed(() =>
  props.yontemler
    .filter((y) => y !== 'VERESIYE' || props.musteriVar)
    .map((y) => ({ label: t(ETIKET_ANAHTARI[y] || y), value: y }))
)

const tenderToplam = computed(() =>
  Math.round(
    props.tenderler.reduce((top, s) => top + (Number(s.tutar) || 0), 0) * 100
  ) / 100
)
</script>

<style scoped>
.tender-liste {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-primary);
}
.tender-baslik-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}
.tender-baslik {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--font-sm);
  font-weight: 700;
  color: var(--text-primary);
}
.tender-ekle-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 36px;
  padding: 0 12px;
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-md);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-sm);
  font-weight: 600;
  cursor: pointer;
}
.tender-ekle-btn:hover {
  background: var(--accent);
  color: var(--accent-contrast);
}
.tender-bos {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.tender-satir {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.tender-satir-ust {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.tender-sira {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 700;
  flex-shrink: 0;
}
.tender-yontem {
  width: 140px;
}
.tender-tutar {
  flex: 1 1 140px;
  min-width: 120px;
}
.tender-sil-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-md);
  border: 1px solid var(--border);
  background: var(--bg-card);
  color: var(--danger);
  cursor: pointer;
}
.tender-sil-btn:hover {
  border-color: var(--danger);
  background: var(--danger-soft);
}
.tender-satir-hesap {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.tender-hesap-secim {
  flex: 1 1 160px;
  min-width: 140px;
}
.tender-taksit-sayi {
  width: 120px;
}
.tender-kalan-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-height: 32px;
  padding: 0 10px;
  border: 1px dashed var(--accent-border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
}
.tender-durum {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.tender-durum strong {
  font-variant-numeric: tabular-nums;
  color: var(--text-primary);
}
.tender-durum-kalan strong {
  color: var(--danger);
}
.tender-durum-fazla strong {
  color: var(--warning-text);
}
.tender-durum-tamam {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--success-text);
  font-weight: 600;
}
</style>
