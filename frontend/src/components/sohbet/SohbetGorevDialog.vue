<template>
  <AppDialog
    :visible="visible"
    :header="t('sohbet.gorevOlustur')"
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
        <label for="gorev-baslik">{{ t('sohbet.gorevBaslik') }} *</label>
        <InputText
          id="gorev-baslik"
          v-model="form.baslik"
          maxlength="200"
          class="w-full"
          :disabled="kaydediliyor"
        />
      </div>
      <div class="sohbet-form-alan">
        <label for="gorev-aciklama">{{ t('sohbet.gorevAciklama') }}</label>
        <Textarea
          id="gorev-aciklama"
          v-model="form.aciklama"
          rows="3"
          maxlength="1000"
          class="w-full"
          :disabled="kaydediliyor"
        />
      </div>
      <div class="sohbet-form-satir">
        <div class="sohbet-form-alan">
          <label for="gorev-tarih">{{ t('sohbet.gorevSonTarih') }}</label>
          <AppDatePicker
            id="gorev-tarih"
            v-model="form.bitisTarihi"
            class="w-full"
            :disabled="kaydediliyor"
          />
        </div>
        <div class="sohbet-form-alan">
          <label for="gorev-oncelik">{{ t('sohbet.gorevOncelik') }}</label>
          <Dropdown
            id="gorev-oncelik"
            v-model="form.oncelik"
            :options="oncelikSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :disabled="kaydediliyor"
          />
        </div>
      </div>
      <div class="sohbet-form-alan">
        <label for="gorev-atanan">{{ t('sohbet.gorevAtanan') }}</label>
        <Dropdown
          id="gorev-atanan"
          v-model="form.kullaniciId"
          :options="kullaniciSecenekleri"
          option-label="label"
          option-value="value"
          filter
          :placeholder="t('sohbet.gorevAtanmadi')"
          class="w-full"
          :disabled="kaydediliyor"
        />
      </div>
    </form>
    <template #footer>
      <Button
        :label="t('common.cancel')"
        class="p-button-text"
        @click="emit('update:visible', false)"
      />
      <Button
        :label="t('sohbet.gorevOlustur')"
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
  kullanicilar: { type: Array, default: () => [] },
  kullaniciId: { type: [Number, String], default: null },
  kaydediliyor: { type: Boolean, default: false },
  baslangicTarihi: { type: String, default: '' }
})
const emit = defineEmits(['update:visible', 'kaydet'])
const { t } = useI18n()

const bosForm = () => ({
  baslik: '',
  aciklama: '',
  bitisTarihi: '',
  oncelik: 'ORTA',
  kullaniciId: props.kullaniciId ?? null
})
const form = ref(bosForm())

const oncelikSecenekleri = computed(() => [
  { label: t('sohbet.oncelikDusuk'), value: 'DUSUK' },
  { label: t('sohbet.oncelikOrta'), value: 'ORTA' },
  { label: t('sohbet.oncelikYuksek'), value: 'YUKSEK' }
])

const kullaniciSecenekleri = computed(() => [
  { label: t('sohbet.gorevAtanmadi'), value: null },
  ...props.kullanicilar.map((k) => ({
    label: k.displayName || k.ad || k.username || `#${k.id}`,
    value: k.id
  }))
])

const mesajOzet = computed(() => {
  const metin = String(props.mesaj?.mesaj || '').trim()
  if (!metin) return ''
  return metin.length > 160 ? `${metin.slice(0, 157)}...` : metin
})

const formuDoldur = () => {
  const metin = String(props.mesaj?.mesaj || '').trim()
  form.value = {
    ...bosForm(),
    baslik: metin ? metin.slice(0, 120) : props.mesaj?.dosyaUrl ? t('sohbet.dosya') : '',
    bitisTarihi: props.baslangicTarihi || '',
    kullaniciId: props.kullaniciId ?? null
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
    aciklama: form.value.aciklama?.trim() || '',
    bitisTarihi: form.value.bitisTarihi || null,
    oncelik: form.value.oncelik || 'ORTA',
    kullaniciId: form.value.kullaniciId ?? null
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
@media (max-width: 480px) {
  .sohbet-form-satir {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
