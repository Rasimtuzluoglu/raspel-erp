<template>
  <AppDialog
    :visible="visible"
    :header="t('posVardiya.vardiyaAc')"
    modal
    size="sm"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="vardiya-form">
      <FormField
        :label="t('posVardiya.kasaSecin')"
        required
        :error="kasaHatasi"
      >
        <template #default="{ id, etiketId, hataId }">
          <Select
            :model-value="kasaSecili"
            :input-id="id"
            :aria-labelledby="etiketId"
            :aria-describedby="kasaHatasi ? hataId : undefined"
            :options="kasalar"
            option-label="ad"
            option-value="id"
            :placeholder="t('posVardiya.kasaSecin')"
            :invalid="!!kasaHatasi"
            class="w-full"
            @update:model-value="kasaSecili = $event"
          />
        </template>
      </FormField>

      <div class="vardiya-alan">
        <span class="vardiya-alan-etiket">{{ t('posVardiya.sayimYontemi') }}</span>
        <AppSegment
          v-model="yontem"
          :options="yontemSecenekleri"
          tam-genislik
          :aria-etiketi="t('posVardiya.sayimYontemi')"
        />
      </div>

      <PosKupurSayimGrid
        v-if="yontem === 'kupur'"
        v-model="kupurModel"
        :etiket="t('posVardiya.kupurSayim')"
        :disabled="islemde"
      />

      <FormField
        v-else
        :label="t('posVardiya.toplam')"
      >
        <template #default="{ id }">
          <InputNumber
            v-model="toplamGirdi"
            :input-id="id"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            :min="0"
            class="w-full"
          />
        </template>
      </FormField>

      <FormField :label="t('posVardiya.aciklama')">
        <template #default="{ id }">
          <Textarea
            :id="id"
            v-model="aciklama"
            rows="2"
            :placeholder="t('posVardiya.aciklamaOpsiyonel')"
            class="w-full"
          />
        </template>
      </FormField>

      <p
        v-if="hata"
        class="vardiya-hata"
        role="alert"
      >
        {{ hata }}
      </p>
    </div>

    <template #footer>
      <Button
        :label="t('common.cancel')"
        severity="secondary"
        text
        @click="$emit('update:visible', false)"
      />
      <Button
        :label="t('posVardiya.vardiyaAc')"
        icon="pi pi-check"
        :loading="islemde"
        :disabled="!gecerli"
        @click="gonder"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { posVardiyaAPI } from '../api/index.js'
import AppDialog from './AppDialog.vue'
import AppSegment from './AppSegment.vue'
import FormField from './FormField.vue'
import PosKupurSayimGrid from './PosKupurSayimGrid.vue'
import { bosKupurModeli, kupurPayload, kupurToplam } from '../utils/posKupur.js'
import { hataMesaji } from '../utils/hataKodu.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  /** Kasa listesi [{ id, ad }]. */
  kasalar: { type: Array, default: () => [] },
  /** Varsayilan kasa (HizliSatis'te secili kasa). */
  kasaId: { type: [Number, String], default: null }
})

const emit = defineEmits(['update:visible', 'acildi'])

const { t } = useI18n()

const kasaSecili = ref(null)
const yontem = ref('kupur')
const kupurModel = ref(bosKupurModeli())
const toplamGirdi = ref(null)
const aciklama = ref('')
const islemde = ref(false)
const denendi = ref(false)
const hata = ref('')

const yontemSecenekleri = computed(() => [
  { value: 'kupur', label: t('posVardiya.kupurle') },
  { value: 'toplam', label: t('posVardiya.toplamGir') }
])

const kasaHatasi = computed(() =>
  denendi.value && !kasaSecili.value ? t('posVardiya.kasaZorunlu') : ''
)

// Kasa zorunlu; sayim 0 olabilir (kasada nakit yoksa vardiya acilabilir).
const gecerli = computed(() => !!kasaSecili.value && !islemde.value)

const sifirla = () => {
  kasaSecili.value = props.kasaId ?? null
  yontem.value = 'kupur'
  kupurModel.value = bosKupurModeli()
  toplamGirdi.value = null
  aciklama.value = ''
  islemde.value = false
  denendi.value = false
  hata.value = ''
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) sifirla()
  },
  { immediate: true }
)

const gonder = async () => {
  if (islemde.value) return
  denendi.value = true
  if (!kasaSecili.value) return
  islemde.value = true
  hata.value = ''
  try {
    const payload = { kasaId: kasaSecili.value }
    if (yontem.value === 'kupur') {
      payload.acilisSayim = kupurToplam(kupurModel.value)
      const kalemler = kupurPayload(kupurModel.value)
      if (kalemler) payload.kupurler = kalemler
    } else if (
      toplamGirdi.value !== null &&
      toplamGirdi.value !== undefined &&
      toplamGirdi.value !== '' &&
      Number.isFinite(Number(toplamGirdi.value))
    ) {
      payload.acilisSayim = Math.round(Number(toplamGirdi.value) * 100) / 100
    }
    const not = aciklama.value.trim()
    if (not) payload.aciklama = not
    const r = await posVardiyaAPI.ac(payload)
    emit('update:visible', false)
    emit('acildi', r?.data ?? null)
  } catch (e) {
    hata.value = hataMesaji(e) || t('posVardiya.islemBasarisiz')
  } finally {
    islemde.value = false
  }
}
</script>

<style scoped>
.vardiya-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.vardiya-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.vardiya-alan-etiket {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-secondary);
}

.vardiya-hata {
  margin: 0;
  font-size: var(--font-md);
  color: var(--danger-text);
}

.w-full {
  width: 100%;
}
</style>
