<template>
  <div
    class="kupur-grid"
    role="group"
    :aria-labelledby="grupId"
  >
    <span
      :id="grupId"
      class="sr-only"
    >{{ etiket }}</span>
    <div
      class="kupur-baslik-satir"
      aria-hidden="true"
    >
      <span>{{ t('posVardiya.kupur') }}</span>
      <span class="kupur-adet-baslik">{{ t('posVardiya.adet') }}</span>
      <span class="kupur-tutar-baslik">{{ t('posVardiya.tutar') }}</span>
    </div>
    <div
      v-for="(satir, i) in satirlar"
      :key="satir.kupur"
      class="kupur-satir"
    >
      <label
        :for="girdiId(i)"
        class="kupur-etiket"
      >{{ kupurEtiketi(satir.kupur) }}</label>
      <InputNumber
        :input-id="girdiId(i)"
        :model-value="satir.adet"
        :min="0"
        :max-fraction-digits="0"
        :use-grouping="false"
        :disabled="disabled"
        :aria-label="t('posVardiya.kupurAdetEtiketi', { kupur: kupurEtiketi(satir.kupur) })"
        class="kupur-girdi"
        @update:model-value="adetDegisti(satir.kupur, $event)"
      />
      <span
        class="kupur-tutar"
        :class="{ 'kupur-tutar--sifir': !satir.tutar }"
      >{{ formatCurrency(satir.tutar) }}</span>
    </div>
    <div
      class="kupur-toplam"
      aria-live="polite"
    >
      <span>{{ t('posVardiya.toplam') }}</span>
      <strong>{{ formatCurrency(toplam) }}</strong>
    </div>
  </div>
</template>

<script setup>
import { computed, useId } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../utils/format.js'
import {
  KUPURLER,
  bosKupurModeli,
  kupurEtiketi,
  kupurModeliNormalize,
  kupurSatirlari,
  kupurToplam
} from '../utils/posKupur.js'

const props = defineProps({
  /** [{ kupur, adet }] — eksik birimler 0 adetle tamamlanir. */
  modelValue: { type: Array, default: () => bosKupurModeli() },
  kupurler: { type: Array, default: () => KUPURLER },
  /** Grup icin erisilebilir baslik (ekran okuyucu). */
  etiket: { type: String, default: '' },
  disabled: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'update:toplam'])

const { t } = useI18n()
const uid = useId()

const girdiId = (i) => `kupur-adet-${uid}-${i}`

const satirlar = computed(() =>
  kupurSatirlari(kupurModeliNormalize(props.modelValue, props.kupurler))
)

const toplam = computed(() => kupurToplam(satirlar.value))

const adetDegisti = (kupur, deger) => {
  const ham = Number(deger)
  const guvenli = Number.isFinite(ham) && ham > 0 ? Math.floor(ham) : 0
  const yeni = satirlar.value.map((s) => ({
    kupur: s.kupur,
    adet: s.kupur === kupur ? guvenli : s.adet
  }))
  emit('update:modelValue', yeni)
  emit('update:toplam', kupurToplam(yeni))
}
</script>

<style scoped>
.kupur-grid {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.kupur-baslik-satir,
.kupur-satir {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 6.5rem minmax(4.5rem, auto);
  align-items: center;
  column-gap: var(--space-3);
}

.kupur-baslik-satir {
  font-size: var(--font-xs);
  color: var(--text-muted);
  padding-inline: var(--space-1);
}

.kupur-adet-baslik {
  text-align: center;
}

.kupur-tutar-baslik {
  text-align: right;
}

.kupur-satir {
  padding-block: var(--space-1);
  border-bottom: 1px solid var(--border);
}

.kupur-etiket {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-primary);
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.kupur-girdi {
  width: 100%;
}

.kupur-girdi :deep(.p-inputnumber-input) {
  width: 100%;
  text-align: center;
  font-variant-numeric: tabular-nums;
}

.kupur-tutar {
  text-align: right;
  font-size: var(--font-md);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.kupur-tutar--sifir {
  color: var(--text-muted);
}

.kupur-toplam {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-top: var(--space-2);
  padding-top: var(--space-3);
  border-top: 1px solid var(--border);
}

.kupur-toplam span {
  font-size: var(--font-md);
  color: var(--text-secondary);
}

.kupur-toplam strong {
  font-size: var(--font-xl);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
</style>
