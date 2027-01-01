<template>
  <div
    v-if="gorunur"
    class="sube-secici"
  >
    <label
      id="sube-secici-etiket"
      class="sube-secici-etiket"
      for="sube-secici-select"
    >{{ t('app.subeSeciciEtiket') }}</label>
    <Select
      class="sube-secici-kutu"
      :model-value="seciliDeger"
      label-id="sube-secici-select"
      :aria-label="t('app.subeSeciciEtiket')"
      aria-labelledby="sube-secici-etiket"
      :title="seciliSubeAdi || undefined"
      :options="secenekler"
      option-label="ad"
      option-value="deger"
      append-to="body"
      :panel-class="panelSinifi"
      :pt="ptAyarlari"
      scroll-height="min(18rem, 50vh)"
      checkmark
      @update:model-value="degistir"
    >
      <template #value>
        <span class="sube-secici-deger">
          <i
            class="pi pi-shop sube-secici-ikon"
            aria-hidden="true"
          />
          <span class="sube-secici-ad">{{ seciliSubeAdi }}</span>
        </span>
      </template>
      <template #dropdownicon>
        <i
          class="pi pi-chevron-down sube-secici-ok"
          aria-hidden="true"
        />
      </template>
    </Select>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import Select from 'primevue/select'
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

const secenekler = computed(() => {
  const subeler = subeStore.erisilebilirSubeler.map((s) => ({
    deger: String(s.id),
    ad: s.ad
  }))
  return subeStore.tumSubelerGorunur
    ? [{ deger: 'TUMU', ad: t('app.tumSubeler') }, ...subeler]
    : subeler
})

const panelSinifi = computed(() => ({
  'sube-secici-panel': true,
  'sube-secici-panel--tumu': subeStore.tumSubelerGorunur
}))

// PrimeVue odak tuzagi span'leri `aria-hidden="true"` + `tabindex="0"` ile
// gelir; axe `aria-hidden-focus` ihlali uretir. `role="presentation"` zaten
// ekran okuyucudan gizler, bu yuzden aria-hidden kaldirilir (false yapilir).
const ptAyarlari = {
  hiddenFirstFocusableEl: { 'aria-hidden': 'false' },
  hiddenLastFocusableEl: { 'aria-hidden': 'false' },
  // Uzun sube listesinde panel kendi icinde kayar; klavyeyle de erisilebilir
  // olmasi icin kaydirilabilir kapsayici odaklanabilir olmali (axe).
  listContainer: { tabindex: '0' }
}

const degistir = (deger) => {
  subeStore.subeDegistir(deger)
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

.sube-secici .sube-secici-kutu {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  width: 100%;
  padding: 0 var(--space-3);
  color: var(--text-primary);
  outline: none;
  transition:
    border-color var(--dur-fast) var(--ease-out),
    background-color var(--dur-fast) var(--ease-out),
    box-shadow var(--dur-fast) var(--ease-out);
}

.sube-secici .sube-secici-kutu :deep(.p-select-label) {
  display: flex;
  align-items: center;
  flex: 1 1 auto;
  width: auto;
  min-width: 0;
  line-height: 1.3;
  outline: none;
}

.sube-secici .sube-secici-kutu :deep(.p-select-dropdown) {
  padding: 0;
  background: transparent;
  color: var(--text-muted);
}

.sube-secici-deger {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  width: 100%;
  min-width: 0;
}

.sube-secici-ikon {
  flex-shrink: 0;
  color: var(--accent-text);
  font-size: var(--font-lg);
}

.sube-secici-ad {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sube-secici-ok {
  color: var(--text-muted);
  font-size: var(--font-xs);
}

/* Acilan panel body'ye teleport edilir; scoped secici bu yuzden :global kullanir. */
:global(body .sube-secici-panel .p-select-list-container) {
  width: 0;
  min-width: 100%;
  overflow-x: hidden;
}

:global(body .sube-secici-panel .p-select-list) {
  gap: var(--space-1);
  padding: 0;
}

:global(body .sube-secici-panel .p-select-option) {
  gap: var(--space-2);
  border-radius: var(--radius-md);
  line-height: 1.4;
}

:global(body .sube-secici-panel .p-select-option-label) {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* Yalnizca "Tum Subeler" gorunurken ilk secenegin altina ince ayirici cizgi. */
:global(body .sube-secici-panel--tumu .p-select-option:first-child) {
  margin-bottom: var(--space-2);
  overflow: visible;
}

:global(body .sube-secici-panel--tumu .p-select-option:first-child::after) {
  content: '';
  position: absolute;
  right: var(--space-1);
  bottom: calc(var(--space-2) / -2);
  left: var(--space-1);
  height: 1px;
  background: var(--border-strong);
}

/* app.css `@layer app` icinde !important ile yuklenir; ayni katmanda ve daha
   yuksek ozgullukle yazarak PrimeVue + app.css kurallarini ezeriz. */
@layer app {
  .sube-secici .sube-secici-kutu {
    min-height: var(--sidebar-kontrol-h) !important;
    border: 1px solid var(--border) !important;
    border-radius: var(--radius-md) !important;
    background: var(--bg-muted) !important;
    color: var(--text-primary) !important;
    box-shadow: none !important;
  }

  .sube-secici .sube-secici-kutu:hover {
    border-color: var(--accent-border) !important;
  }

  .sube-secici .sube-secici-kutu:focus-within {
    border-color: var(--accent) !important;
    box-shadow: var(--focus-ring) !important;
    outline: none !important;
  }

  .sube-secici .sube-secici-kutu :deep(.p-select-label) {
    padding: 0 !important;
    color: var(--text-primary) !important;
    font-size: var(--font-md) !important;
    font-weight: var(--weight-semibold) !important;
  }

  .sube-secici .sube-secici-kutu :deep(.p-select-dropdown) {
    width: auto !important;
    padding: 0 !important;
  }

  :global(body .sube-secici-panel.p-select-overlay) {
    overflow: hidden;
    padding: var(--space-1) !important;
    border: 1px solid var(--border) !important;
    border-radius: var(--radius-md) !important;
    background: var(--bg-card) !important;
    box-shadow: var(--elev-2) !important;
    color: var(--text-primary) !important;
  }

  :global(body .sube-secici-panel .p-select-option) {
    padding: var(--space-2) var(--space-3) !important;
    color: var(--text-primary) !important;
    font-size: var(--font-md) !important;
  }

  :global(body .sube-secici-panel .p-select-option:hover),
  :global(body .sube-secici-panel .p-select-option.p-focus:not(.p-select-option-selected)) {
    background: var(--bg-muted) !important;
    color: var(--text-primary) !important;
  }

  :global(body .sube-secici-panel .p-select-option.p-select-option-selected) {
    background: var(--accent-soft) !important;
    color: var(--accent-text) !important;
    font-weight: var(--weight-semibold);
  }

  :global(body .sube-secici-panel .p-select-option.p-select-option-selected.p-focus) {
    background: var(--accent-soft-strong) !important;
    color: var(--accent-text) !important;
  }

  :global(body .sube-secici-panel .p-select-option-check-icon) {
    color: var(--accent-text) !important;
  }

  @media (pointer: coarse) {
    .sube-secici .sube-secici-kutu {
      min-height: var(--dokunma-hedef) !important;
    }

    :global(body .sube-secici-panel .p-select-option) {
      min-height: var(--dokunma-hedef) !important;
    }
  }
}

@media (prefers-reduced-motion: reduce) {
  .sube-secici .sube-secici-kutu {
    transition: none;
  }
}
</style>
