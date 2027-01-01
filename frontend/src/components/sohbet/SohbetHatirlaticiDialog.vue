<template>
  <AppDialog
    :visible="visible"
    :header="t('sohbet.hatirlaticiOlustur')"
    size="sm"
    @update:visible="emit('update:visible', $event)"
  >
    <form
      class="sohbet-form"
      @submit.prevent="kaydet"
    >
      <p
        v-if="mesajOzet"
        class="sohbet-form-ozet"
      >
        {{ mesajOzet }}
      </p>
      <div class="sohbet-form-alan">
        <label for="hatirlatici-baslik">{{ t('sohbet.hatirlaticiBaslik') }} *</label>
        <InputText
          id="hatirlatici-baslik"
          v-model="form.baslik"
          maxlength="200"
          class="w-full"
          :disabled="kaydediliyor"
        />
      </div>
      <div class="sohbet-form-alan">
        <label for="hatirlatici-tarih">{{ t('sohbet.hatirlaticiZaman') }}</label>
        <div class="sohbet-form-satir">
          <AppDatePicker
            id="hatirlatici-tarih"
            v-model="form.tarih"
            class="w-full"
            :aria-label="t('sohbet.hatirlaticiTarih')"
            :disabled="kaydediliyor"
          />
          <input
            v-model="form.saat"
            type="time"
            class="sohbet-tarih"
            :aria-label="t('sohbet.hatirlaticiSaat')"
            :disabled="kaydediliyor"
          >
        </div>
      </div>
    </form>
    <template #footer>
      <Button
        :label="t('common.cancel')"
        class="p-button-text"
        @click="emit('update:visible', false)"
      />
      <Button
        :label="t('sohbet.hatirlaticiOlustur')"
        icon="pi pi-check"
        :loading="kaydediliyor"
        :disabled="!form.baslik.trim()"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import AppDatePicker from '../form/AppDatePicker.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  mesaj: { type: Object, default: null },
  kullaniciId: { type: [Number, String], default: null },
  kaydediliyor: { type: Boolean, default: false }
})
const emit = defineEmits(['update:visible', 'kaydet'])
const { t } = useI18n()

const yerelTarih = (d) => {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const g = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${g}`
}
const yerelSaat = (d) => {
  const s = String(d.getHours()).padStart(2, '0')
  const dk = String(d.getMinutes()).padStart(2, '0')
  return `${s}:${dk}`
}

const varsayilanZaman = () => {
  const d = new Date(Date.now() + 60 * 60 * 1000)
  d.setMinutes(0, 0, 0)
  return d
}

const form = ref({ baslik: '', tarih: '', saat: '' })
const mesajOzet = computed(() => {
  const metin = String(props.mesaj?.mesaj || '').trim()
  if (!metin) return ''
  return metin.length > 160 ? `${metin.slice(0, 157)}...` : metin
})

const formuDoldur = () => {
  const metin = String(props.mesaj?.mesaj || '').trim()
  const d = varsayilanZaman()
  form.value = {
    baslik: metin ? metin.slice(0, 120) : props.mesaj?.dosyaUrl ? t('sohbet.dosya') : '',
    tarih: yerelTarih(d),
    saat: yerelSaat(d)
  }
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) formuDoldur()
  },
  { immediate: true }
)

const kaydet = () => {
  if (!form.value.baslik.trim() || props.kaydediliyor) return
  emit('kaydet', {
    baslik: form.value.baslik.trim(),
    tarih: form.value.tarih,
    saat: form.value.saat,
    hatirlatmaZamani: `${form.value.tarih}T${form.value.saat}:00`,
    kullaniciId: props.kullaniciId ?? null
  })
}
</script>

<style scoped>
.sohbet-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.sohbet-form-ozet {
  margin: 0;
  padding: var(--space-3) var(--space-5);
  border-left: 3px solid var(--accent-border);
  background: var(--bg-muted);
  border-radius: var(--radius-sm);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  overflow-wrap: anywhere;
}
.sohbet-form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.sohbet-form-alan label {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.sohbet-form-satir {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: var(--space-4);
}
.sohbet-form-alan .w-full {
  width: 100%;
}
.sohbet-tarih {
  width: 100%;
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--text-primary);
  font-family: inherit;
  font-size: var(--font-md);
  color-scheme: inherit;
}
.sohbet-tarih:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 1px;
}
</style>
