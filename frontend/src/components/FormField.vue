<template>
  <div
    class="form-field"
    :class="{ 'has-error': hatali }"
  >
    <!--
      Etiket kontrole baglanir: `for` yalnizca kendi urettigimiz/verilen id'ye
      isaret eder (onceden hicbir cagiran `input-id` vermedigi icin `for=""`
      kaliyordu, etiket hicbir kontrole baglanmiyordu).
      Grup alanlarinda (renk secici, odeme yontemi gibi) baglanacak tek bir
      kontrol yoktur; `group` ile etiket `<span>` olarak render edilir, slot'a
      `etiket-id` verilir ve grup `role="group" aria-labelledby` ile baglanir.
      PrimeVue Select/Dropdown gibi gorunur etiketi span olan bilesenler
      `etiket-id`'yi `aria-labelledby` olarak kullanir.
    -->
    <label
      v-if="label && !group"
      :id="etiketId"
      :for="kontrolId"
      class="form-label"
    >
      {{ label }}
      <span
        v-if="required"
        class="required-star"
        aria-hidden="true"
      >*</span>
    </label>
    <span
      v-else-if="label"
      :id="etiketId"
      class="form-label"
    >
      {{ label }}
      <span
        v-if="required"
        class="required-star"
        aria-hidden="true"
      >*</span>
    </span>

    <slot
      :id="kontrolId"
      :etiket-id="etiketId"
      :hata-id="hataId"
      :hint-id="ipucuId"
      :hatali="hatali"
    />

    <small
      v-if="hatali"
      :id="hataId"
      class="form-error"
      role="alert"
    >{{ error }}</small>
    <small
      v-else-if="hint"
      :id="ipucuId"
      class="form-hint"
    >{{ hint }}</small>
  </div>
</template>

<script setup>
import { computed, useId } from 'vue'

const props = defineProps({
  label: { type: String, default: '' },
  required: { type: Boolean, default: false },
  error: { type: String, default: '' },
  hint: { type: String, default: '' },
  /** Kontrol id'si. Verilmezse bilesen kendi id'sini uretir. */
  inputId: { type: String, default: '' },
  /** Etiketin baglanacagi tek kontrol yoksa (buton grubu) true verin. */
  group: { type: Boolean, default: false }
})

// Bilesen basina benzersiz id: ayni sayfada 20+ alan olsa da cakismaz.
const uid = useId()
const kontrolId = computed(() => props.inputId || `ff-${uid}`)
const etiketId = computed(() => `${kontrolId.value}-etiket`)
const hataId = computed(() => `${kontrolId.value}-hata`)
const ipucuId = computed(() => `${kontrolId.value}-ipucu`)
const hatali = computed(() => !!props.error)
</script>

<style scoped>
.form-field {
  margin-bottom: var(--space-6);
}
.form-label {
  display: block;
  margin-bottom: var(--space-2);
  font-weight: 600;
  font-size: var(--font-md);
  line-height: 1.4;
  color: var(--text-secondary);
}
.required-star {
  color: var(--danger-text);
  margin-left: 2px;
}
.form-error {
  display: block;
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  line-height: 1.4;
  color: var(--danger-text);
}
.form-hint {
  display: block;
  margin-top: var(--space-1);
  font-size: var(--font-xs);
  line-height: 1.4;
  color: var(--text-muted);
}
/* PrimeVue kontrolu kendi `invalid` prop'uyla isaretlenmediginde de
   (native input/textarea) hata durumu gorsel olarak ayni olsun. */
.has-error :deep(.p-inputtext),
.has-error :deep(.p-select),
.has-error :deep(.p-dropdown),
.has-error :deep(.p-textarea),
.has-error :deep(.p-multiselect),
.has-error :deep(.p-inputnumber),
.has-error :deep(.p-datepicker) {
  border-color: var(--danger-border) !important;
}
.has-error :deep(.p-inputtext:focus),
.has-error :deep(.p-select:focus),
.has-error :deep(.p-dropdown:focus),
.has-error :deep(.p-textarea:focus) {
  box-shadow: 0 0 0 3px var(--danger-soft) !important;
}
</style>
