<template>
  <div
    class="tercih-liste"
    :class="`tercih-liste--${varyant}`"
  >
    <template
      v-for="tip in tipler"
      :key="tip.tur"
    >
      <label
        v-if="varyant === 'zil'"
        class="tercih-satir tercih-satir--zil"
      >
        <Checkbox
          :model-value="tip.secili"
          :binary="true"
          @update:model-value="degistir(tip.tur, $event)"
        />
        <span>{{ tip.label }}</span>
      </label>
      <div
        v-else
        class="tercih-satir tercih-satir--ayarlar"
      >
        <label :for="`${idOnek}-${tip.tur}`">{{ tip.label }}</label>
        <ToggleSwitch
          :model-value="tip.secili"
          :input-id="`${idOnek}-${tip.tur}`"
          @update:model-value="degistir(tip.tur, $event)"
        />
      </div>
    </template>
  </div>
</template>

<script setup>
import { useBildirimTercihleri } from '../composables/useBildirimTercihleri.js'

const props = defineProps({
  varyant: {
    type: String,
    default: 'ayarlar',
    validator: (deger) => ['ayarlar', 'zil'].includes(deger)
  },
  otomatikKaydet: { type: Boolean, default: false },
  idOnek: { type: String, default: 'bildirim' }
})

const { tipler, tercihAyarla, otomatikKaydet: tercihiOtomatikKaydet } = useBildirimTercihleri()

const degistir = (tur, deger) => {
  if (props.otomatikKaydet) {
    tercihiOtomatikKaydet(tur, deger)
    return
  }
  tercihAyarla(tur, deger)
}
</script>

<style scoped>
.tercih-liste {
  display: flex;
  flex-direction: column;
}
.tercih-liste--ayarlar {
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 0 var(--space-6);
  background: var(--bg-secondary);
}
.tercih-satir {
  display: flex;
  align-items: center;
  font-size: var(--font-md);
}
.tercih-satir--ayarlar {
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-5) 0;
  border-bottom: 1px solid var(--border);
  font-size: var(--font-lg);
}
.tercih-satir--ayarlar:last-child {
  border-bottom: none;
}
.tercih-satir--ayarlar label {
  cursor: pointer;
}
.tercih-satir--zil {
  gap: var(--space-3);
  padding: var(--space-1) 0;
  cursor: pointer;
}
</style>
