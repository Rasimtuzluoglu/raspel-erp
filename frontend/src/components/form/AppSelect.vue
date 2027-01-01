<template>
  <Select
    :model-value="seciliDeger"
    :options="normalizeSecenekler"
    option-label="label"
    option-value="value"
    option-disabled="disabled"
    :placeholder="placeholder"
    :disabled="disabled"
    :invalid="invalid"
    :loading="loading"
    :filter="filter"
    :filter-placeholder="filterPlaceholder"
    :show-clear="showClear"
    :checkmark="checkmark"
    :name="name || undefined"
    :label-id="labelId || id || undefined"
    :aria-label="ariaLabel || undefined"
    :aria-labelledby="ariaLabelledby || undefined"
    :size="size"
    :fluid="fluid"
    :scroll-height="scrollHeight"
    :append-to="appendTo"
    :panel-class="panelSiniflari"
    :empty-message="emptyMessage || undefined"
    :empty-filter-message="emptyFilterMessage || undefined"
    :pt="ptAyarlari"
    class="app-select"
    :class="{ 'app-select--kompakt': compact }"
    @update:model-value="degerDegisti"
    @change="degisti"
    @focus="emit('focus', $event)"
    @blur="emit('blur', $event)"
    @show="emit('show')"
    @hide="emit('hide')"
    @filter="emit('filter', $event)"
  />
</template>

<script setup>
/**
 * AppSelect — native select yerine kullanilan ortak secim kutusu.
 *
 * PrimeVue 4 `Select` bilesenini sarar ve native select API'sine yakin tek bir
 * sozlesme sunar:
 *   - `options`: string/primitive dizisi ya da `{ label, value }` nesneleri
 *     (farkli alan adlari icin `option-label` / `option-value` verilebilir).
 *   - `null` / `undefined` degerli secenekler guvenli sekilde secilebilir;
 *     PrimeVue bunlari "bos" sayip placeholder'a dusurmesin diye dahili bir
 *     sentinel deger kullanilir ve disari her zaman gercek `null` cikar.
 *   - `@update:modelValue` secilen degeri, `@change` secilen deger + tarayici
 *     olayini yayar (native select'e yakin davranis).
 * Panel `body`'ye teleport edilir (`append-to="body"`) ve `app-select-panel`
 * sinifini alir; boylece sidebar/dialog icinde kirpilmaz. Stillerin renk ve
 * olculeri `app.css` token'larindan gelir (ham deger yok).
 */
import { computed } from 'vue'
import Select from 'primevue/select'

/**
 * `null`/`undefined` degerli secenekler icin dahili sentinel oneki. Bu deger
 * PrimeVue'ya gonderilir; model degeri olarak disari cikmaz (bkz. cozDeger).
 */
const BOS_ONEK = '__app_select_bos__'

const props = defineProps({
  /** v-model degeri. `null`/`undefined` bos kabul edilir. */
  modelValue: {
    type: [String, Number, Boolean, Object],
    default: null
  },
  /** string/primitive dizisi ya da nesne dizisi (`optionLabel`/`optionValue`). */
  options: {
    type: Array,
    default: () => []
  },
  optionLabel: {
    type: [String, Function],
    default: ''
  },
  optionValue: {
    type: [String, Function],
    default: ''
  },
  placeholder: { type: String, default: '' },
  disabled: { type: Boolean, default: false },
  invalid: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
  filter: { type: Boolean, default: false },
  filterPlaceholder: { type: String, default: '' },
  showClear: { type: Boolean, default: false },
  /** Secili secenekte onay (check) ikonu gosterilsin mi. */
  checkmark: { type: Boolean, default: true },
  /** Kompakt (32px) tetikleyici: yogun araç cubuklari icin. */
  compact: { type: Boolean, default: false },
  fluid: { type: Boolean, default: false },
  name: { type: String, default: '' },
  /** Kontrolun DOM id'si (label[for] bu id'ye isaret eder). */
  id: { type: String, default: '' },
  /** PrimeVue `labelId` karsiligi; verilmezse `id` kullanilir. */
  labelId: { type: String, default: '' },
  ariaLabel: { type: String, default: '' },
  ariaLabelledby: { type: String, default: '' },
  size: { type: String, default: null },
  panelClass: { type: [String, Object, Array], default: '' },
  scrollHeight: { type: String, default: '18rem' },
  appendTo: { type: [String, Object], default: 'body' },
  emptyMessage: { type: String, default: '' },
  emptyFilterMessage: { type: String, default: '' },
  /** Vue `v-model.number` / `.trim` gibi modifier'lari (derleyici saglar). */
  modelModifiers: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['update:modelValue', 'change', 'focus', 'blur', 'show', 'hide', 'filter'])

/** PrimeVue odak tuzagi `aria-hidden` + `tabindex=0` ihlalini onler (axe). */
const ptAyarlari = {
  hiddenFirstFocusableEl: { 'aria-hidden': 'false' },
  hiddenLastFocusableEl: { 'aria-hidden': 'false' },
  listContainer: { tabindex: '0' }
}

const panelSiniflari = computed(() => ['app-select-panel', props.panelClass].filter(Boolean))

function etiketAl(secenek) {
  if (typeof props.optionLabel === 'function') return props.optionLabel(secenek)
  if (props.optionLabel) return secenek[props.optionLabel]
  if (secenek.label !== undefined) return secenek.label
  if (secenek.ad !== undefined && secenek.value === undefined) return secenek.ad
  return secenek.value
}

function degerAl(secenek) {
  if (typeof props.optionValue === 'function') return props.optionValue(secenek)
  if (props.optionValue) return secenek[props.optionValue]
  if (secenek.value !== undefined) return secenek.value
  if (secenek.id !== undefined) return secenek.id
  return undefined
}

const normalizeSecenekler = computed(() =>
  (props.options || []).map((secenek, sira) => {
    // Bos (null/undefined) secenek: etiketi korunur, degeri sentinel olur.
    if (secenek === null || secenek === undefined) {
      return { label: '', value: `${BOS_ONEK}${sira}`, disabled: false, bos: true }
    }
    if (typeof secenek === 'object') {
      const hamEtiket = etiketAl(secenek)
      const hamDeger = degerAl(secenek)
      const bosMu = hamDeger === null || hamDeger === undefined
      return {
        label: hamEtiket === null || hamEtiket === undefined ? '' : String(hamEtiket),
        value: bosMu ? `${BOS_ONEK}${sira}` : hamDeger,
        disabled: !!secenek.disabled,
        bos: bosMu
      }
    }
    return { label: String(secenek), value: secenek, disabled: false, bos: false }
  })
)

const bosSentinel = computed(() => normalizeSecenekler.value.find((s) => s.bos)?.value ?? null)

const seciliDeger = computed(() => {
  if (props.modelValue === null || props.modelValue === undefined) return bosSentinel.value
  return props.modelValue
})

const cozDeger = (deger) => {
  let sonuc = typeof deger === 'string' && deger.startsWith(BOS_ONEK) ? null : deger
  if (sonuc !== null && sonuc !== undefined) {
    if (props.modelModifiers?.number) {
      const sayi = Number(sonuc)
      if (!Number.isNaN(sayi)) sonuc = sayi
    }
    if (props.modelModifiers?.trim && typeof sonuc === 'string') sonuc = sonuc.trim()
  }
  return sonuc
}

const degerDegisti = (deger) => {
  emit('update:modelValue', cozDeger(deger))
}

const degisti = (olay) => {
  emit('change', cozDeger(olay?.value), olay?.originalEvent)
}

defineExpose({ focus: () => {}, blur: () => {} })
</script>

<style scoped>
.app-select {
  max-width: 100%;
  min-width: 0;
}
</style>
