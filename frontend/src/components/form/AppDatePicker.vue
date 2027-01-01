<template>
  <DatePicker
    v-model="seciliTarih"
    :date-format="dateFormat"
    :show-time="zamanVar"
    hour-format="24"
    :show-seconds="false"
    :show-icon="showIcon"
    :show-clear="showClear"
    :placeholder="placeholder"
    :disabled="disabled"
    :invalid="invalid"
    :required="required"
    :name="name || undefined"
    :input-id="id || undefined"
    :aria-label="ariaLabel || undefined"
    :aria-labelledby="ariaLabelledby || undefined"
    :size="size"
    :fluid="fluid"
    :min-date="minDate"
    :max-date="maxDate"
    :append-to="appendTo"
    :panel-class="panelSiniflari"
    class="app-datepicker"
    :class="{ 'app-datepicker--zaman': zamanVar }"
    @focus="emit('focus', $event)"
    @blur="emit('blur', $event)"
    @show="emit('show')"
    @hide="emit('hide')"
    @clear-click="emit('clear')"
  />
</template>

<script setup>
/**
 * AppDatePicker — native date / datetime-local inputu yerine kullanilan ortak
 * tarih secici.
 *
 * Model degeri her zaman ISO benzeri yerel string kalir:
 *   - `mode="date"`     -> `yyyy-MM-dd`
 *   - `mode="datetime"` (veya `show-time`) -> `yyyy-MM-ddTHH:mm`
 * PrimeVue `DatePicker` Date nesneleriyle calisir; donusum BURADA yerel saat
 * dilimiyle yapilir (UTC `toISOString()` kaymasi olmaz). Bos deger `''`
 * olarak yayilir (native input ile ayni davranis).
 */
import { computed } from 'vue'
import DatePicker from 'primevue/datepicker'

const ISO_TARIH = /^(\d{4})-(\d{2})-(\d{2})$/
const ISO_TARIH_SAAT = /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::(\d{2}))?$/

const props = defineProps({
  /** `yyyy-MM-dd` veya `yyyy-MM-ddTHH:mm` (ya da Date). Bos: ''/null. */
  modelValue: {
    type: [String, Date],
    default: ''
  },
  /** 'date' | 'datetime' */
  mode: {
    type: String,
    default: 'date',
    validator: (deger) => ['date', 'datetime'].includes(deger)
  },
  /** true ise saat/dakika secimi acilir (mode=datetime esdegeri). */
  showTime: { type: Boolean, default: false },
  id: { type: String, default: '' },
  name: { type: String, default: '' },
  ariaLabel: { type: String, default: '' },
  ariaLabelledby: { type: String, default: '' },
  disabled: { type: Boolean, default: false },
  invalid: { type: Boolean, default: false },
  required: { type: Boolean, default: false },
  fluid: { type: Boolean, default: false },
  placeholder: { type: String, default: '' },
  dateFormat: { type: String, default: 'dd.mm.yy' },
  showIcon: { type: Boolean, default: true },
  showClear: { type: Boolean, default: false },
  /** ISO string ya da Date. */
  min: { type: [String, Date], default: null },
  max: { type: [String, Date], default: null },
  size: { type: String, default: null },
  appendTo: { type: [String, Object], default: 'body' },
  panelClass: { type: [String, Object, Array], default: '' }
})

const emit = defineEmits(['update:modelValue', 'change', 'focus', 'blur', 'show', 'hide', 'clear'])

const pad = (sayi) => String(sayi).padStart(2, '0')

/** Yerel saat diliminde Date uretir; UTC kaymasi olmaz. Gecersizse null. */
function tariheCevir(deger) {
  if (deger === null || deger === undefined || deger === '') return null
  if (deger instanceof Date) return Number.isNaN(deger.getTime()) ? null : deger
  const metin = String(deger).trim()
  const saatEslesme = ISO_TARIH_SAAT.exec(metin)
  if (saatEslesme) {
    return new Date(
      Number(saatEslesme[1]),
      Number(saatEslesme[2]) - 1,
      Number(saatEslesme[3]),
      Number(saatEslesme[4]),
      Number(saatEslesme[5]),
      Number(saatEslesme[6] || 0)
    )
  }
  const tarihEslesme = ISO_TARIH.exec(metin)
  if (tarihEslesme) {
    return new Date(Number(tarihEslesme[1]), Number(tarihEslesme[2]) - 1, Number(tarihEslesme[3]))
  }
  return null
}

const zamanVar = computed(() => props.mode === 'datetime' || props.showTime)

/** Date -> yerel ISO string. Bos/gecersiz deger ''. */
function metneCevir(tarih) {
  if (!(tarih instanceof Date) || Number.isNaN(tarih.getTime())) return ''
  const gun = `${tarih.getFullYear()}-${pad(tarih.getMonth() + 1)}-${pad(tarih.getDate())}`
  if (!zamanVar.value) return gun
  return `${gun}T${pad(tarih.getHours())}:${pad(tarih.getMinutes())}`
}

const seciliTarih = computed({
  get: () => tariheCevir(props.modelValue),
  set: (deger) => {
    const metin = deger ? metneCevir(deger) : ''
    emit('update:modelValue', metin)
    emit('change', metin)
  }
})

const minDate = computed(() => tariheCevir(props.min) || undefined)
const maxDate = computed(() => tariheCevir(props.max) || undefined)

const panelSiniflari = computed(() => ['app-datepicker-panel', props.panelClass].filter(Boolean))
</script>

<style scoped>
.app-datepicker {
  max-width: 100%;
  min-width: 0;
}
</style>
