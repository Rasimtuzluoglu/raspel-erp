<template>
  <div class="page-header">
    <div class="page-header-main">
      <div class="page-header-content">
        <div class="page-header-title">
          <i
            v-if="icon"
            :class="icon"
            class="page-header-icon"
          />
          <h1 class="page-header-heading">
            {{ title }}
          </h1>
        </div>
        <p
          v-if="headerDesc"
          class="page-header-desc"
        >
          {{ headerDesc }}
        </p>
      </div>
      <div
        v-if="$slots.actions || $slots.default"
        class="page-header-actions"
      >
        <slot name="actions" />
        <slot />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  title: { type: String, required: true },
  icon: { type: String, default: null },
  description: { type: String, default: null },
  subtitle: { type: String, default: null }
})

const headerDesc = computed(() => props.description || props.subtitle || null)
</script>

<style scoped>
.page-header {
  margin-bottom: 16px;
  max-width: 100%;
}
.page-header-main {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  flex-wrap: wrap;
  min-width: 0;
}
.page-header-content {
  flex: 1 1 220px;
  min-width: 0;
}
.page-header-title {
  display: flex;
  align-items: center;
  gap: 10px;
  line-height: 1.2;
}
.page-header-icon {
  font-size: 24px;
  line-height: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: var(--primary-color, var(--accent));
}
.page-header-heading {
  font-size: 20px;
  font-weight: 600;
  margin: 0;
  color: var(--text-primary, #f1f5f9);
  overflow: hidden;
  text-overflow: ellipsis;
  word-break: break-word;
}
.page-header-desc {
  margin: 4px 0 0 0;
  font-size: 13.5px;
  color: var(--text-secondary, #94a3b8);
  overflow-wrap: anywhere;
}
.page-header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  min-width: 0;
  max-width: 100%;
}
/* Mobil: aksiyonlar tek satirlik yatay kaydirilabilir arac cubuguna iner.
   Masaustu sarmalama davranisi ve DOM sirasi degismez. */
@media (max-width: 640px) {
  .page-header-main {
    align-items: stretch;
    gap: var(--space-3);
  }
  .page-header-actions {
    flex-wrap: nowrap;
    width: 100%;
    overflow-x: auto;
    padding-bottom: 2px;
    scrollbar-width: thin;
    -webkit-overflow-scrolling: touch;
  }
  .page-header-actions > :deep(*) {
    flex: 0 0 auto;
  }
  .page-header-actions :deep(.tarih-hizli) {
    flex-wrap: nowrap;
    flex-shrink: 0;
  }
  .page-header-actions :deep(.p-button) {
    min-height: var(--dokunma-hedef);
    white-space: nowrap;
  }
}
/* Dokunmatik: yatay kaydirilabilir aksiyon cubugunda tarayici scrollbar'i
   gizlenir; kesilen son oge kaydirilabilirlik ipucu olarak kalir. */
@media (max-width: 640px) and (hover: none) and (pointer: coarse) {
  .page-header-actions {
    scrollbar-width: none;
  }
  .page-header-actions::-webkit-scrollbar {
    display: none;
  }
}
</style>
