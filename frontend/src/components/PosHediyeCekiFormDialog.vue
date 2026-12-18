<template>
  <AppDialog
    :visible="visible"
    :header="duzenlemeMi ? t('posKampanyalar.hediyeCekiDuzenle') : t('posKampanyalar.yeniHediyeCeki')"
    modal
    size="sm"
    :breakpoints="{ '640px': '94vw' }"
    :closable="!kaydediliyor"
    @update:visible="gorunurlukDegisti"
  >
    <p
      v-if="hata"
      class="form-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      {{ hata }}
    </p>

    <div class="hediye-form-grid">
      <template v-if="duzenlemeMi">
        <div class="hediye-bilgi">
          <span class="hediye-bilgi-etiket">{{ t('posKampanyalar.hediyeCekiKodu') }}</span>
          <strong class="hediye-bilgi-deger">{{ form.kod }}</strong>
        </div>
        <div class="hediye-bilgi">
          <span class="hediye-bilgi-etiket">{{ t('posKampanyalar.tutar') }}</span>
          <strong class="hediye-bilgi-deger">{{ formatCurrency(hediyeCeki?.tutar) }}</strong>
        </div>
        <div class="hediye-bilgi">
          <span class="hediye-bilgi-etiket">{{ t('posKampanyalar.kalanTutar') }}</span>
          <strong class="hediye-bilgi-deger">{{ formatCurrency(hediyeCeki?.kalanTutar) }}</strong>
        </div>
      </template>

      <FormField
        v-if="!duzenlemeMi"
        class="tam"
        :label="t('posKampanyalar.hediyeCekiKodu')"
        :hint="t('posKampanyalar.kodIpucu')"
        :error="hatalar.kod"
      >
        <template #default="{ id, hatali }">
          <InputText
            :id="id"
            v-model="form.kod"
            data-test="hediye-kod"
            class="w-full"
            maxlength="50"
            autocomplete="off"
            autocapitalize="characters"
            spellcheck="false"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        v-if="!duzenlemeMi"
        class="tam"
        :label="t('posKampanyalar.tutar')"
        required
        :error="hatalar.tutar"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.tutar"
            :input-id="id"
            data-test="hediye-tutar"
            :min="0"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.gecerliBaslangic')"
        :error="hatalar.tarih"
      >
        <template #default="{ id, hatali }">
          <DatePicker
            v-model="form.gecerliBaslangic"
            :input-id="id"
            date-format="dd.mm.yy"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.gecerliBitis')"
        :error="hatalar.tarih"
      >
        <template #default="{ id, hatali }">
          <DatePicker
            v-model="form.gecerliBitis"
            :input-id="id"
            date-format="dd.mm.yy"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        class="tam"
        :label="t('posKampanyalar.aciklama')"
        :error="hatalar.aciklama"
      >
        <template #default="{ id, hatali }">
          <Textarea
            :id="id"
            v-model="form.aciklama"
            rows="2"
            maxlength="500"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        class="tam"
        :label="t('posKampanyalar.aktif')"
        group
      >
        <template #default="{ etiketId }">
          <label class="anahtar-satir">
            <InputSwitch
              v-model="form.aktif"
              :aria-labelledby="etiketId"
            />
            <span>{{ t('posKampanyalar.aktifAciklama') }}</span>
          </label>
        </template>
      </FormField>
    </div>

    <template #footer>
      <Button
        :label="t('common.cancel')"
        severity="secondary"
        text
        :disabled="kaydediliyor"
        @click="kapat"
      />
      <Button
        :label="t('posKampanyalar.kaydet')"
        icon="pi pi-check"
        :loading="kaydediliyor"
        data-test="pos-hediye-ceki-kaydet"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import FormField from './FormField.vue'
import { formatCurrency, getLocalDateString } from '../utils/format.js'
import { kurusYuvarla } from '../utils/posKampanya.js'

/**
 * Hediye ceki olusturma / duzenleme formu.
 *
 * Olusturma: kod opsiyoneldir (bos birakilirsa backend otomatik uretir),
 * tutar > 0 zorunludur. Duzenleme: tutar ve kalan bakiye degistirilemez;
 * yalnizca aktiflik, aciklama ve gecerlilik tarihleri guncellenir.
 */
const props = defineProps({
  visible: { type: Boolean, default: false },
  hediyeCeki: { type: Object, default: null },
  kaydediliyor: { type: Boolean, default: false },
  hata: { type: String, default: '' }
})

const emit = defineEmits(['update:visible', 'kaydet'])
const { t } = useI18n()

const duzenlemeMi = computed(() => Boolean(props.hediyeCeki?.id))

const bosForm = () => ({
  kod: '',
  tutar: null,
  aciklama: '',
  gecerliBaslangic: null,
  gecerliBitis: null,
  aktif: true
})

const form = ref(bosForm())
const hatalar = ref({})

const tarihDegeri = (v) => {
  if (!v) return null
  const s = String(v).slice(0, 10)
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s)
  if (!m) return null
  return new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]))
}

const formuDoldur = () => {
  const h = props.hediyeCeki
  if (!h) {
    form.value = bosForm()
  } else {
    form.value = {
      ...bosForm(),
      kod: h.kod || '',
      tutar: h.tutar != null ? Number(h.tutar) : null,
      aciklama: h.aciklama || '',
      gecerliBaslangic: tarihDegeri(h.gecerliBaslangic),
      gecerliBitis: tarihDegeri(h.gecerliBitis),
      aktif: h.aktif !== false
    }
  }
  hatalar.value = {}
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) formuDoldur()
  },
  { immediate: true }
)

const dogrula = () => {
  const h = {}
  if (!duzenlemeMi.value) {
    const tutar = Number(form.value.tutar)
    if (!(tutar > 0)) h.tutar = t('posKampanyalar.dogrulamaTutar')
    const kod = String(form.value.kod || '').trim()
    if (kod.length > 50) h.kod = t('posKampanyalar.dogrulamaKod')
  }
  const aciklama = String(form.value.aciklama || '').trim()
  if (aciklama.length > 500) h.aciklama = t('posKampanyalar.dogrulamaAciklama')
  const bas = getLocalDateString(form.value.gecerliBaslangic)
  const bit = getLocalDateString(form.value.gecerliBitis)
  if (bas && bit && bas > bit) h.tarih = t('posKampanyalar.dogrulamaTarih')
  hatalar.value = h
  return Object.keys(h).length === 0
}

const kaydet = () => {
  if (props.kaydediliyor) return
  if (!dogrula()) return
  const aciklama = String(form.value.aciklama || '').trim()
  const bas = getLocalDateString(form.value.gecerliBaslangic) || null
  const bit = getLocalDateString(form.value.gecerliBitis) || null
  if (duzenlemeMi.value) {
    // Guncellemede tutar/kod/kalan gonderilmez (backend degistirmez).
    emit('kaydet', {
      aktif: Boolean(form.value.aktif),
      aciklama,
      gecerliBaslangic: bas,
      gecerliBitis: bit
    })
  } else {
    const kod = String(form.value.kod || '').trim().toUpperCase()
    emit('kaydet', {
      kod: kod || null,
      tutar: kurusYuvarla(form.value.tutar),
      gecerliBaslangic: bas,
      gecerliBitis: bit,
      aciklama: aciklama || null,
      aktif: Boolean(form.value.aktif)
    })
  }
}

const kapat = () => {
  if (props.kaydediliyor) return
  emit('update:visible', false)
}

const gorunurlukDegisti = (v) => {
  if (props.kaydediliyor) return
  emit('update:visible', v)
}
</script>

<style scoped>
.hediye-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}
.hediye-form-grid :deep(.form-field) {
  margin-bottom: 0;
  min-width: 0;
}
.hediye-form-grid .tam {
  grid-column: 1 / -1;
}
.hediye-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  min-width: 0;
}
.hediye-bilgi-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.hediye-bilgi-deger {
  font-size: var(--font-lg);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.anahtar-satir {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  min-height: var(--dokunma-hedef);
  font-size: var(--font-sm);
  color: var(--text-secondary);
  cursor: pointer;
}
.form-hata {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0 0 var(--space-4);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  line-height: 1.45;
}
@media (max-width: 640px) {
  .hediye-form-grid {
    grid-template-columns: 1fr;
  }
  .hediye-form-grid .tam {
    grid-column: auto;
  }
}
</style>
