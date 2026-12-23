/**
 * CRM Zekasi testleri icin hafif PrimeVue/App bilesen stub'lari.
 * Gercek PrimeVue Select/DatePicker/InputNumber etkilesimini jsdom'da
 * karmasiklastirmamak icin native kontrollere indirger.
 */

export const SelectStub = {
  name: 'Select',
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'placeholder', 'showClear', 'filter', 'inputId'],
  emits: ['update:modelValue', 'change'],
  computed: {
    secenekler() {
      return (this.options || []).map((o) => ({
        deger: this.optionValue ? o?.[this.optionValue] : o,
        etiket: this.optionLabel ? o?.[this.optionLabel] : o
      }))
    }
  },
  methods: {
    secimDegisti(e) {
      const ham = e.target.value
      const bulunan = this.secenekler.find((s) => String(s.deger) === ham)
      const deger = bulunan ? bulunan.deger : (ham === '' ? null : ham)
      this.$emit('update:modelValue', deger)
      this.$emit('change', { value: deger })
    }
  },
  template: `<select class="select-stub" :value="modelValue == null ? '' : String(modelValue)" @change="secimDegisti">
    <option v-if="placeholder || showClear" value="">{{ placeholder || '' }}</option>
    <option v-for="(s, i) in secenekler" :key="i" :value="String(s.deger)">{{ s.etiket }}</option>
  </select>`
}

export const InputNumberStub = {
  name: 'InputNumber',
  props: ['modelValue', 'min', 'max', 'placeholder', 'inputId'],
  emits: ['update:modelValue'],
  template: `<input
    type="number"
    :id="inputId"
    :value="modelValue ?? ''"
    :min="min"
    :max="max"
    :placeholder="placeholder"
    @input="$emit('update:modelValue', $event.target.value === '' ? null : Number($event.target.value))"
  >`
}

export const DatePickerStub = {
  name: 'DatePicker',
  props: ['modelValue', 'placeholder', 'inputId', 'showTime', 'dateFormat', 'hourFormat'],
  emits: ['update:modelValue'],
  template: `<input
    type="text"
    class="datepicker-stub"
    :id="inputId"
    :placeholder="placeholder"
    :value="modelValue instanceof Date ? modelValue.toISOString().slice(0, 10) : ''"
  >`
}

export const ToggleSwitchStub = {
  name: 'ToggleSwitch',
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template: `<button type="button" role="switch" :aria-checked="modelValue ? 'true' : 'false'" @click="$emit('update:modelValue', !modelValue)"><slot /></button>`
}

export const AppDialogStub = {
  name: 'AppDialog',
  props: ['visible', 'header', 'size', 'modal'],
  emits: ['update:visible'],
  template: `<div v-if="visible" class="dialog-stub" role="dialog" :aria-label="header">
    <h2 class="dialog-baslik">{{ header }}</h2>
    <slot />
    <slot name="footer" />
  </div>`
}

export const PageHeaderStub = {
  name: 'PageHeader',
  props: ['title', 'subtitle', 'icon'],
  template: '<header class="page-header-stub"><h1>{{ title }}</h1><p v-if="subtitle">{{ subtitle }}</p><slot name="actions" /></header>'
}

export const KpiKartStub = {
  name: 'KpiKart',
  props: ['baslik', 'deger'],
  template: '<div class="kpi-stub"><span class="kpi-baslik">{{ baslik }}</span><span class="kpi-deger"><slot name="deger">{{ deger }}</slot></span></div>'
}

export const EmptyStateStub = {
  name: 'EmptyState',
  props: ['message', 'icon'],
  template: '<div class="empty-stub">{{ message }}</div>'
}

export const SkeletonLoaderStub = {
  name: 'SkeletonLoader',
  template: '<div class="skeleton-stub" />'
}

export const TarihAraligiUyarisiStub = {
  name: 'TarihAraligiUyarisi',
  template: '<div class="tarih-uyari-stub" />'
}

export function crmZekaStubs(extra = {}) {
  return {
    AppDialog: AppDialogStub,
    PageHeader: PageHeaderStub,
    KpiKart: KpiKartStub,
    EmptyState: EmptyStateStub,
    SkeletonLoader: SkeletonLoaderStub,
    TarihAraligiUyarisi: TarihAraligiUyarisiStub,
    Select: SelectStub,
    InputNumber: InputNumberStub,
    DatePicker: DatePickerStub,
    ToggleSwitch: ToggleSwitchStub,
    ...extra
  }
}
