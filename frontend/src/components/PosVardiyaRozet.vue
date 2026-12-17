<template>
  <button
    type="button"
    class="vardiya-rozet"
    :class="{ 'vardiya-rozet--acik': !!aktif, 'vardiya-rozet--yukleniyor': yukleniyor }"
    :title="baslik"
    :disabled="yukleniyor"
    @click="$emit('ac')"
  >
    <i
      class="pi pi-clock vardiya-rozet-ikon"
      aria-hidden="true"
    />
    <span class="vardiya-rozet-metin">{{ etiket }}</span>
  </button>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

/**
 * Erisilebilir ad gorunur metinden gelir (aria-label ile ezilmez):
 * "Vardiya acik" / "Vardiya kapali". Dar ekranda metin gorsel olarak
 * gizlenir ama ekran okuyucuya kalir.
 */
const props = defineProps({
  /** Acik vardiya (null ise kapali). */
  aktif: { type: Object, default: null },
  yukleniyor: { type: Boolean, default: false }
})

defineEmits(['ac'])

const { t } = useI18n()

const etiket = computed(() =>
  props.aktif ? t('posVardiya.vardiyaAcik') : t('posVardiya.vardiyaKapali')
)

const baslik = computed(() => {
  if (props.aktif) {
    return t('posVardiya.rozetBaslikAcik', { kasiyer: props.aktif.kullaniciAd || '—' })
  }
  return t('posVardiya.rozetBaslikKapali')
})
</script>

<style scoped>
.vardiya-rozet {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  height: 34px;
  min-width: 34px;
  padding-inline: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
  cursor: pointer;
  transition: background 0.15s ease-out, border-color 0.15s ease-out, color 0.15s ease-out;
}

.vardiya-rozet:hover:not(:disabled) {
  background: var(--bg-primary);
  color: var(--text-primary);
}

.vardiya-rozet:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}

.vardiya-rozet:disabled {
  cursor: progress;
  opacity: 0.7;
}

.vardiya-rozet-ikon {
  font-size: var(--font-xs);
}

.vardiya-rozet--acik {
  background: var(--success-soft);
  border-color: var(--success-border);
  color: var(--success-on-soft);
}

.vardiya-rozet--acik:hover:not(:disabled) {
  background: var(--success-soft);
  color: var(--success-on-soft);
  border-color: var(--success-text);
}

@media (max-width: 640px) {
  .vardiya-rozet {
    width: var(--dokunma-hedef);
    height: var(--dokunma-hedef);
    padding-inline: 0;
  }

  .vardiya-rozet-metin {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
  }
}

@media (pointer: coarse) {
  .vardiya-rozet {
    min-width: var(--dokunma-hedef);
    min-height: var(--dokunma-hedef);
  }
}
</style>
