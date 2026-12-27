<template>
  <AppDialog
    :visible="visible"
    :header="$t('cmp.kdvHeader')"
    :modal="false"
    size="xs"
    :draggable="true"
    :closable="true"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="kdv-form">
      <div class="yon-secim">
        <button
          class="yon-btn"
          :class="{ aktif: yon === 'haric' }"
          @click="yon = 'haric'"
        >
          {{ $t('cmp.kdvHarictan') }}
        </button>
        <button
          class="yon-btn"
          :class="{ aktif: yon === 'dahil' }"
          @click="yon = 'dahil'"
        >
          {{ $t('cmp.kdvDahilden') }}
        </button>
      </div>

      <div class="form-satir">
        <label>{{ yon === 'haric' ? $t('cmp.kdvHaricTutar') : $t('cmp.kdvDahilTutar') }}</label>
        <InputNumber
          v-model="tutar"
          :min="0"
          class="w-full"
        />
      </div>

      <div class="form-satir">
        <label>{{ $t('cmp.kdvOrani') }}</label>
        <Select
          v-model="oran"
          :options="oranlar"
          class="w-full"
        />
      </div>

      <div class="kdv-sonuc">
        <div class="sonuc-satir ana">
          <span>{{ yon === 'haric' ? $t('cmp.kdvDahilToplam') : $t('cmp.kdvHaricTutar') }}</span>
          <strong>{{ format(anaSonuc) }}</strong>
        </div>
        <div class="sonuc-satir">
          <span>{{ $t('cmp.kdvTutari') }}</span>
          <strong>{{ format(kdvTutari) }}</strong>
        </div>
        <div class="sonuc-satir">
          <span>{{ yon === 'haric' ? $t('cmp.kdvHaric') : $t('cmp.kdvDahil') }}</span>
          <strong>{{ format(tutar || 0) }}</strong>
        </div>
      </div>
    </div>
  </AppDialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import AppDialog from './AppDialog.vue'
defineProps({ visible: Boolean })
defineEmits(['update:visible'])

const tutar = ref(1000)
const oran = ref(20)
const yon = ref('haric')
const oranlar = [1, 8, 10, 18, 20]

const kdvTutari = computed(() => {
  const t = tutar.value || 0
  const r = oran.value / 100
  return yon.value === 'haric' ? t * r : t - t / (1 + r)
})

const anaSonuc = computed(() => {
  const t = tutar.value || 0
  return yon.value === 'haric' ? t + kdvTutari.value : t - kdvTutari.value
})

const format = (v) => new Intl.NumberFormat('tr-TR', { style: 'currency', currency: 'TRY' }).format(v)
</script>

<style scoped>
.kdv-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.yon-secim {
  display: flex;
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 3px;
  gap: 3px;
}
.yon-btn {
  flex: 1;
  padding: 8px;
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
}
.yon-btn.aktif {
  background: var(--accent);
  color: var(--white);
}
.form-satir label {
  display: block;
  font-size: var(--font-md);
  color: var(--text-secondary);
  margin-bottom: 4px;
}
.kdv-sonuc {
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 14px 16px;
}
.sonuc-satir {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px solid var(--border);
  font-size: var(--font-lg);
  color: var(--text-secondary);
}
.sonuc-satir:last-child {
  border-bottom: none;
}
.sonuc-satir strong {
  color: var(--text-primary);
  font-family: monospace;
}
.sonuc-satir.ana strong {
  color: var(--accent-text);
  font-size: var(--font-16);
}
</style>
