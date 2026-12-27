<template>
  <AppDialog
    :visible="visible"
    modal
    :header="$t('cariHesaplar.borcEkle')"
    size="sm"
    :dismissable-mask="false"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="borclandirma-form">
      <div
        v-if="seciliCari"
        class="etki-bandi etki-negatif"
      >
        <span class="etki-ikon"><i class="pi pi-arrow-up-right" /></span>
        <div class="etki-icerik">
          <strong>{{ $t('cariHesaplar.etkiArtar') }}</strong>
          <div
            v-if="bakiyeOnizleme"
            class="etki-bakiye"
          >
            <span>{{ formatCurrency(mevcutBakiye) }}</span>
            <i class="pi pi-arrow-right" />
            <strong>{{ formatCurrency(sonrakiBakiye) }}</strong>
          </div>
        </div>
      </div>

      <div class="form-panel">
        <div class="form-section-title">
          <i class="pi pi-user" /> {{ $t('cariHesaplar.cari') }}
        </div>
        <FormField :label="$t('cariHesaplar.cari')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="form.cariHesapId"
              :input-id="id"
              :aria-labelledby="etiketId"
              :options="efektifCariler"
              option-label="ad"
              option-value="id"
              :filter="true"
              :disabled="!!props.cari"
              :placeholder="$t('cariHesaplar.cariSecin')"
              class="w-full"
            />
          </template>
        </FormField>
      </div>

      <div class="form-panel">
        <div class="form-section-title">
          <i class="pi pi-plus-circle" /> {{ $t('cariHesaplar.borclandirmaBilgisi') }}
        </div>
        <div class="form-grid-2">
          <FormField :label="$t('cariHesaplar.borcTutari')">
            <template #default="{ id }">
              <InputNumber
                v-model="form.tutar"
                :input-id="id"
                :min="0"
                :min-fraction-digits="2"
                :max-fraction-digits="2"
                :disabled="!form.cariHesapId"
                :placeholder="$t('common.amount')"
                class="w-full"
              />
            </template>
          </FormField>
          <FormField :label="$t('cariHesaplar.borcTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="form.hareketTarihi"
                :input-id="id"
                show-icon
                date-format="dd.mm.yy"
                class="w-full"
              />
            </template>
          </FormField>
        </div>
        <FormField :label="$t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="form.aciklama"
              rows="2"
              :placeholder="$t('cariHesaplar.borclandirmaNotPlaceholder')"
              class="w-full"
            />
          </template>
        </FormField>
        <Message
          severity="info"
          :closable="false"
          class="bilgi-notu"
        >
          {{ $t('cariHesaplar.borclandirmaAciklama') }}
        </Message>
      </div>
    </div>

    <template #footer>
      <Button
        :label="$t('common.cancel')"
        icon="pi pi-times"
        class="p-button-text"
        @click="$emit('update:visible', false)"
      />
      <Button
        :label="$t('common.save')"
        icon="pi pi-check"
        class="p-button-success"
        :loading="kaydediliyor"
        :disabled="!gecerli"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { hareketAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatCurrency } from '../utils/format.js'
import FormField from './FormField.vue'
import AppDialog from './AppDialog.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  /** Cari detayından geçilirse tutar için kullanılır (cari seçimi sabitlenir) */
  cari: { type: Object, default: null },
  /** Cari listesi (opsiyonel) */
  cariler: { type: Array, default: () => [] }
})

const emit = defineEmits(['update:visible', 'kaydedildi'])

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const efektifCariler = computed(() => {
  const liste = props.cariler.map((c) => ({ ...c, ad: c.ad || c.cariAd }))
  if (props.cari && !liste.find((c) => c.id === props.cari.id)) {
    liste.unshift(props.cari)
  }
  return liste
})

const form = ref({
  cariHesapId: props.cari?.id || null,
  tutar: null,
  hareketTarihi: new Date(),
  aciklama: ''
})

const kaydediliyor = ref(false)

const gecerli = computed(() => !!(form.value.cariHesapId && form.value.tutar && form.value.tutar > 0))

// Etki onizlemesi: borclandirma cari bakiyesini AZALTIR (borcu artirir).
const seciliCari = computed(
  () => efektifCariler.value.find((c) => c.id === form.value.cariHesapId) || null
)
const mevcutBakiye = computed(() => {
  const b = seciliCari.value?.bakiye
  return b == null || b === '' ? null : Number(b)
})
const sonrakiBakiye = computed(() =>
  mevcutBakiye.value == null ? null : mevcutBakiye.value - Number(form.value.tutar || 0)
)
const bakiyeOnizleme = computed(
  () => mevcutBakiye.value != null && Number(form.value.tutar || 0) > 0
)

const temizle = () => {
  form.value = {
    cariHesapId: props.cari?.id || null,
    tutar: null,
    hareketTarihi: new Date(),
    aciklama: ''
  }
}

watch(
  () => props.visible,
  (open) => {
    if (open) {
      temizle()
    }
  }
)

const kaydet = async () => {
  if (!gecerli.value) return
  kaydediliyor.value = true
  try {
    await hareketAPI.create({
      cariHesapId: form.value.cariHesapId,
      tur: 'BORC',
      tutar: form.value.tutar,
      hareketTarihi: form.value.hareketTarihi ? form.value.hareketTarihi.toISOString().slice(0, 10) : null,
      aciklama: form.value.aciklama || null
    })
    toastBildirim.basarili(t('cariHesaplar.borclandirmaKaydedildi'))
    emit('kaydedildi')
    emit('update:visible', false)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('cariHesaplar.borclandirmaKaydedilemedi'))
  } finally {
    kaydediliyor.value = false
  }
}
</script>

<style scoped>
.borclandirma-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.etki-bandi {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  background: var(--bg-secondary);
}
.etki-bandi.etki-negatif {
  border-color: var(--danger-border, color-mix(in srgb, var(--red-500) 40%, transparent));
  background: var(--danger-soft, color-mix(in srgb, var(--red-500) 12%, transparent));
}
.etki-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: var(--radius-lg);
  background: var(--danger-soft, color-mix(in srgb, var(--red-500) 15%, transparent));
  color: var(--danger, var(--red-500));
  font-size: var(--font-16);
  flex-shrink: 0;
}
.etki-icerik {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.etki-icerik strong {
  font-size: var(--font-md);
  color: var(--text-primary);
}
.etki-bakiye {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.etki-bakiye > i {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.etki-bakiye > strong {
  color: var(--danger, var(--red-500));
}
.form-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.form-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.4px;
  color: var(--text-secondary);
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border);
}
.form-section-title i {
  color: var(--accent-text);
}
.form-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}
.w-full {
  width: 100%;
}
.bilgi-notu {
  font-size: var(--font-xs);
}
@media (max-width: 480px) {
  .form-grid-2 {
    grid-template-columns: 1fr;
  }
}
</style>
