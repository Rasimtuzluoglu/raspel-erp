<template>
  <div
    v-if="sabitler.length"
    class="sabit-bar"
    role="region"
    :aria-label="t('sohbet.sabitler')"
  >
    <span class="sabit-bar-baslik">
      <i
        class="pi pi-thumbtack"
        aria-hidden="true"
      />
      {{ t('sohbet.sabitler') }}
    </span>
    <div class="sabit-ray">
      <button
        v-for="s in sabitler"
        :key="s.id || s.mesajId"
        type="button"
        class="sabit-oge"
        :title="s.mesaj || t('sohbet.dosya')"
        :aria-label="`${t('sohbet.sabitler')}: ${s.mesaj || t('sohbet.dosya')}`"
        @click="emit('sec', s)"
      >
        <span class="sabit-metin">{{ s.mesaj || s.dosyaUrl || t('sohbet.dosya') }}</span>
        <span
          v-if="s.sabitleyenAd"
          class="sabit-ekleyen"
        >{{ s.sabitleyenAd }}</span>
      </button>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

defineProps({
  sabitler: { type: Array, default: () => [] }
})
const emit = defineEmits(['sec'])
const { t } = useI18n()
</script>

<style scoped>
.sabit-bar {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-5);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-md);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  flex-shrink: 0;
  min-width: 0;
}
.sabit-bar-baslik {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
  flex-shrink: 0;
}
.sabit-ray {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  overflow-x: auto;
  overflow-y: hidden;
  scrollbar-width: thin;
}
.sabit-oge {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex: 0 0 auto;
  max-width: 42ch;
  padding: var(--space-1) var(--space-4);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-primary);
  font-family: inherit;
  font-size: var(--font-xs);
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-out),
    border-color var(--dur-fast) var(--ease-out);
}
.sabit-oge:hover {
  background: var(--warning-soft);
}
.sabit-oge:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 2px;
}
.sabit-metin {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 30ch;
}
.sabit-ekleyen {
  color: var(--text-muted);
  white-space: nowrap;
  flex-shrink: 0;
}
</style>
