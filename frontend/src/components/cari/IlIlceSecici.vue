<template>
  <div class="il-ilce-secici">
    <div class="il-ilce-alan">
      <label
        :id="`${idPrefix}-il-etiket`"
        class="il-ilce-etiket"
        :for="`${idPrefix}-il`"
      >
        {{ ilEtiket }}
        <span
          v-if="required"
          class="required"
          aria-hidden="true"
        >*</span>
      </label>
      <Dropdown
        :model-value="ilDegeri"
        :options="ilSecenekleri"
        :placeholder="ilYerTutucu"
        :disabled="disabled"
        :label-id="`${idPrefix}-il`"
        :aria-labelledby="`${idPrefix}-il-etiket`"
        :data-test="ilDataTest || undefined"
        class="w-full"
        filter
        show-clear
        @update:model-value="ilSecildi"
      />
    </div>

    <div class="il-ilce-alan">
      <label
        :id="`${idPrefix}-ilce-etiket`"
        class="il-ilce-etiket"
        :for="`${idPrefix}-ilce`"
      >
        {{ ilceEtiket }}
        <span
          v-if="required"
          class="required"
          aria-hidden="true"
        >*</span>
      </label>
      <Dropdown
        :model-value="ilceDegeri"
        :options="ilceSecenekleri"
        :placeholder="ilceYerTutucuMetni"
        :disabled="disabled || !ilDegeri"
        :label-id="`${idPrefix}-ilce`"
        :aria-labelledby="`${idPrefix}-ilce-etiket`"
        :data-test="ilceDataTest || undefined"
        class="w-full"
        filter
        show-clear
        @update:model-value="ilceSecildi"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { IL_ADLARI, ilceListesi } from '../../data/ilIlce.js'

/**
 * Bagli (cascading) Il / Ilce secici.
 *
 * Veri kaynagi `src/data/ilIlce.js` (81 il + 973 ilce, statik). Backend'de
 * alanlar String oldugu icin secilen ad aynen kaydedilir. Eski kayitlardan
 * gelen listede olmayan bir deger varsa kaybolmasin diye seceneklere eklenir.
 */
const props = defineProps({
  il: { type: String, default: '' },
  ilce: { type: String, default: '' },
  idPrefix: { type: String, default: 'il-ilce' },
  disabled: { type: Boolean, default: false },
  required: { type: Boolean, default: false },
  ilEtiket: { type: String, default: '' },
  ilceEtiket: { type: String, default: '' },
  ilYerTutucu: { type: String, default: '' },
  ilceYerTutucu: { type: String, default: '' },
  ilceOnceIlMetni: { type: String, default: '' },
  ilDataTest: { type: String, default: '' },
  ilceDataTest: { type: String, default: '' }
})

const emit = defineEmits(['update:il', 'update:ilce'])

const ilDegeri = computed(() => props.il || '')
const ilceDegeri = computed(() => props.ilce || '')

const ilSecenekleri = computed(() => {
  if (!ilDegeri.value || IL_ADLARI.includes(ilDegeri.value)) return IL_ADLARI
  return [...IL_ADLARI, ilDegeri.value]
})

const ilceSecenekleri = computed(() => {
  const liste = ilceListesi(ilDegeri.value)
  if (!ilceDegeri.value || liste.includes(ilceDegeri.value)) return liste
  return [...liste, ilceDegeri.value]
})

const ilceYerTutucuMetni = computed(() => (
  ilDegeri.value ? props.ilceYerTutucu : (props.ilceOnceIlMetni || props.ilceYerTutucu)
))

const ilSecildi = (deger) => {
  const yeniIl = deger || ''
  if (yeniIl === ilDegeri.value) return
  emit('update:il', yeniIl)
  // Il degisince eski ilin ilcesi gecersiz kalir; her zaman temizlenir.
  emit('update:ilce', '')
}

const ilceSecildi = (deger) => {
  emit('update:ilce', deger || '')
}
</script>

<style scoped>
.il-ilce-secici {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
  min-width: 0;
}
.il-ilce-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.il-ilce-etiket {
  display: block;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  line-height: 1.3;
  color: var(--text-primary);
}
.il-ilce-etiket .required {
  color: var(--danger-text);
  margin-left: 2px;
}
@media (max-width: 640px) {
  .il-ilce-secici {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
