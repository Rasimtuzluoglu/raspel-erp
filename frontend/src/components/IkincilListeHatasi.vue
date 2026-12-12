<template>
  <p
    v-if="hata"
    class="ikincil-liste-hata"
    role="alert"
  >
    <i
      class="pi pi-exclamation-triangle"
      aria-hidden="true"
    />
    {{ t('common.yuklenemedi') }}
    <button
      type="button"
      class="ikincil-liste-tekrar"
      @click="$emit('tekrar')"
    >
      {{ t('common.tekrarDene') }}
    </button>
  </p>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

defineProps({ hata: { type: Boolean, default: false } })
defineEmits(['tekrar'])

const { t } = useI18n()
</script>

<style scoped>
.ikincil-liste-hata {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin: 4px 0 0;
  color: var(--danger-text);
  font-size: var(--font-md);
  line-height: 1.4;
}
.ikincil-liste-tekrar {
  background: none;
  border: none;
  padding: 0;
  color: var(--accent-text);
  font: inherit;
  font-weight: 600;
  cursor: pointer;
  text-decoration: underline;
}
</style>
