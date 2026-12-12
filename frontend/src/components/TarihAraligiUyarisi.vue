<template>
  <p
    v-if="gecersiz"
    class="tarih-araligi-uyari"
    role="alert"
    data-test="tarih-araligi-uyari"
  >
    <i
      class="pi pi-exclamation-triangle"
      aria-hidden="true"
    />
    {{ t('common.tarihAraligiGecersiz') }}
  </p>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { tarihAraligiGecersiz } from '../utils/tarihAraligi.js'

const props = defineProps({
  baslangic: { type: [Date, String, Number], default: null },
  bitis: { type: [Date, String, Number], default: null }
})

const { t } = useI18n()
const gecersiz = computed(() => tarihAraligiGecersiz(props.baslangic, props.bitis))
</script>

<style scoped>
.tarih-araligi-uyari {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 6px 0 0;
  padding: 6px 10px;
  border: 1px solid var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-text);
  border-radius: var(--radius-sm);
  font-size: var(--font-md);
  line-height: 1.4;
}
</style>
