import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'

export const ButtonStub = {
  props: ['label', 'disabled', 'loading', 'type', 'icon', 'severity', 'outlined', 'text', 'size'],
  emits: ['click'],
  template:
    '<button type="button" :disabled="disabled || loading" @click="$emit(\'click\', $event)">{{ label }}<slot /></button>'
}
export const InputTextStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template:
    '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />'
}
export const TextareaStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template:
    '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)"></textarea>'
}
export const SelectStub = {
  props: ['modelValue', 'options', 'optionLabel', 'optionValue', 'placeholder', 'disabled'],
  emits: ['update:modelValue', 'change', 'filter'],
  methods: {
    sec(e) {
      const opsiyonlar = this.options || []
      const degerOf = (o) => (o && typeof o === 'object' ? o[this.optionValue] ?? o.value ?? o : o)
      const secili = opsiyonlar.find((o) => String(degerOf(o)) === e.target.value)
      const deger = secili === undefined ? e.target.value : degerOf(secili)
      this.$emit('update:modelValue', deger)
      this.$emit('change', deger)
    }
  },
  template: `<select :value="modelValue == null ? '' : String(modelValue)" :disabled="disabled" @change="sec">
    <option v-if="placeholder && modelValue == null" value="" disabled>{{ placeholder }}</option>
    <option v-for="(o, i) in (options || [])" :key="i" :value="String(o && typeof o === 'object' ? (o[optionValue] ?? o.value ?? o) : o)">{{ o[optionLabel] ?? o.label ?? o }}</option>
  </select>`
}
export const InputNumberStub = {
  props: ['modelValue', 'disabled'],
  emits: ['update:modelValue'],
  template:
    '<input type="number" :disabled="disabled" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value === \'\' ? null : Number($event.target.value))" />'
}
export const DatePickerStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  methods: {
    degisti(e) {
      const v = e.target.value
      if (!v) {
        this.$emit('update:modelValue', null)
        return
      }
      const d = /^\d{4}-\d{2}-\d{2}$/.test(v)
        ? new Date(Number(v.slice(0, 4)), Number(v.slice(5, 7)) - 1, Number(v.slice(8, 10)))
        : new Date(v)
      this.$emit('update:modelValue', d)
    }
  },
  template:
    '<input type="text" :value="modelValue instanceof Date ? modelValue.toISOString().slice(0, 16) : \'\'" @input="degisti" />'
}
export const ToggleSwitchStub = {
  props: ['modelValue'],
  emits: ['update:modelValue'],
  template:
    '<input type="checkbox" :checked="!!modelValue" @change="$emit(\'update:modelValue\', $event.target.checked)" />'
}
export const TagStub = {
  props: ['value', 'severity'],
  template: '<span class="tag-stub">{{ value }}</span>'
}
export const KpiKartStub = {
  props: ['baslik', 'deger'],
  template:
    '<div class="kpi-stub"><span>{{ baslik }}</span><strong><slot name="deger">{{ deger }}</slot></strong><slot name="alt" /></div>'
}
export const EmptyStateStub = {
  props: ['message', 'subMessage'],
  template: '<div class="empty-stub">{{ message }} {{ subMessage }}</div>'
}
export const DialogStub = {
  props: ['visible', 'header'],
  emits: ['update:visible'],
  template: '<div v-if="visible" class="dialog-stub"><slot /><slot name="footer" /></div>'
}
export const PageHeaderStub = {
  props: ['title', 'description', 'icon'],
  template:
    '<header class="ph-stub"><h1>{{ title }}</h1><p>{{ description }}</p><slot name="actions" /></header>'
}
export const FormFieldStub = {
  props: ['label', 'required', 'error', 'hint'],
  template:
    '<div class="ff-stub"><span class="ff-label">{{ label }}</span><slot id="ff-id" etiket-id="ff-label" hata-id="ff-hata" hint-id="ff-hint" :hatali="Boolean(error)" /><span v-if="error" class="ff-error">{{ error }}</span></div>'
}

export const ortakStublar = {
  PageHeader: PageHeaderStub,
  Button: ButtonStub,
  InputText: InputTextStub,
  Textarea: TextareaStub,
  Select: SelectStub,
  InputNumber: InputNumberStub,
  DatePicker: DatePickerStub,
  ToggleSwitch: ToggleSwitchStub,
  Tag: TagStub,
  KpiKart: KpiKartStub,
  EmptyState: EmptyStateStub,
  SkeletonLoader: true,
  AppDialog: DialogStub,
  Dialog: DialogStub,
  FormField: FormFieldStub
}

export async function gorunumKur(Bilesen, { admin = true } = {}) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.kullanici = admin ? { id: 1, role: 'ADMIN' } : { id: 2, role: 'USER' }
  const wrapper = mount(Bilesen, {
    global: {
      plugins: [pinia, PrimeVue, i18n],
      stubs: ortakStublar
    }
  })
  await flushPromises()
  return wrapper
}

export { flushPromises }
