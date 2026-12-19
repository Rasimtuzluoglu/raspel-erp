<template>
  <div
    v-if="gorunur"
    class="sube-secici"
  >
    <label
      class="sube-secici-etiket"
      for="sube-secici-select"
    >{{ t('app.subeSeciciEtiket') }}</label>
    <div class="sube-secici-kutu">
      <i
        class="pi pi-shop"
        aria-hidden="true"
      />
      <select
        id="sube-secici-select"
        class="sube-secici-select"
        :value="seciliDeger"
        :aria-label="t('app.subeSeciciEtiket')"
        @change="degistir"
      >
        <option
          v-if="subeStore.tumSubelerGorunur"
          value="TUMU"
        >
          {{ t('app.tumSubeler') }}
        </option>
        <option
          v-for="s in subeStore.erisilebilirSubeler"
          :key="s.id"
          :value="String(s.id)"
        >
          {{ s.ad }}
        </option>
      </select>
      <i
        class="pi pi-chevron-down sube-secici-ok"
        aria-hidden="true"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useSubeStore } from '../stores/subeStore.js'

const { t } = useI18n()
const subeStore = useSubeStore()

const gorunur = computed(() => subeStore.seciciGorunur)
const seciliDeger = computed(() => (subeStore.tumSubeler ? 'TUMU' : String(subeStore.aktifSubeId ?? '')))

const degistir = (event) => {
  subeStore.subeDegistir(event?.target?.value)
}
</script>

<style scoped>
.sube-secici {
  display: flex;
  flex-direction: column;
  gap: var(--space-1, 0.25rem);
  width: 100%;
}

.sube-secici-etiket {
  font-size: var(--font-xs, 0.75rem);
  font-weight: var(--weight-medium, 500);
  color: var(--text-secondary);
}

.sube-secici-kutu {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--space-2, 0.5rem);
  min-height: var(--dokunma-hedef, 2.75rem);
  padding: 0 var(--space-2, 0.5rem);
  border: 1px solid var(--border);
  border-radius: var(--radius-md, 0.5rem);
  background: var(--bg-secondary);
  color: var(--text-primary);
  transition:
    border-color var(--dur-fast, 150ms) ease,
    background-color var(--dur-fast, 150ms) ease;
}

.sube-secici-kutu:focus-within {
  border-color: var(--accent);
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}

.sube-secici-select {
  flex: 1;
  min-width: 0;
  min-height: var(--dokunma-hedef, 2.75rem);
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-sm, 0.875rem);
  font-weight: var(--weight-medium, 500);
  appearance: none;
  cursor: pointer;
}

.sube-secici-select option {
  background: var(--bg-secondary);
  color: var(--text-primary);
}

.sube-secici-kutu > .pi-shop,
.sube-secici-ok {
  color: var(--text-secondary);
  font-size: var(--font-sm, 0.875rem);
  pointer-events: none;
}

@media (pointer: coarse) {
  .sube-secici-kutu,
  .sube-secici-select {
    min-height: var(--dokunma-hedef, 2.75rem);
  }
}
</style>
