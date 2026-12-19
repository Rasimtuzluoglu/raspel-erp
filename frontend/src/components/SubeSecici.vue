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
        :title="seciliSubeAdi || undefined"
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
const seciliSubeAdi = computed(() => {
  if (subeStore.tumSubeler) return t('app.tumSubeler')
  const sube = subeStore.erisilebilirSubeler.find((s) => String(s.id) === String(subeStore.aktifSubeId))
  return sube?.ad || ''
})

const degistir = (event) => {
  subeStore.subeDegistir(event?.target?.value)
}
</script>

<style scoped>
.sube-secici {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  width: 100%;
}

.sube-secici-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  line-height: 1.3;
  color: var(--text-secondary);
}

.sube-secici-kutu {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--sidebar-kontrol-h);
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-primary);
  transition:
    border-color var(--dur-fast) ease,
    background-color var(--dur-fast) ease,
    box-shadow var(--dur-fast) ease;
}

.sube-secici-kutu:hover {
  border-color: var(--accent-border);
}

.sube-secici-kutu:focus-within {
  border-color: var(--accent);
  box-shadow: var(--focus-ring);
}

.sube-secici-select {
  flex: 1;
  min-width: 0;
  min-height: calc(var(--sidebar-kontrol-h) - 2px);
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  appearance: none;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
}

.sube-secici-select:focus-visible {
  outline: none;
}

.sube-secici-select option {
  background: var(--bg-card);
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
}

.sube-secici-kutu > .pi-shop {
  color: var(--accent-text);
  font-size: var(--font-lg);
  pointer-events: none;
}

.sube-secici-ok {
  color: var(--text-muted);
  font-size: var(--font-xs);
  pointer-events: none;
}

@media (pointer: coarse) {
  .sube-secici-kutu {
    min-height: var(--dokunma-hedef);
  }
  .sube-secici-select {
    min-height: calc(var(--dokunma-hedef) - 2px);
  }
}

@media (prefers-reduced-motion: reduce) {
  .sube-secici-kutu {
    transition: none;
  }
}
</style>
