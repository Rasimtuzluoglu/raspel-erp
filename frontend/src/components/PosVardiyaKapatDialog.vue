<template>
  <AppDialog
    :visible="visible"
    :header="t('posVardiya.vardiyaKapat')"
    modal
    size="sm"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="vardiya-form">
      <div class="vardiya-kart">
        <div class="vardiya-kart-ust">
          <strong>{{ guncel?.kasaAd || '—' }}</strong>
          <small v-if="guncel?.kullaniciAd">{{ guncel.kullaniciAd }}</small>
        </div>
        <div class="vardiya-satir vardiya-vurgu">
          <span>{{ t('posVardiya.beklenenNakit') }}</span>
          <strong>{{ formatCurrency(beklenenNakit) }}</strong>
        </div>
      </div>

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
        :label="t('posVardiya.kapanisSayim')"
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

      <div
        class="vardiya-fark"
        :class="farkSinifi"
        aria-live="polite"
      >
        <span class="vardiya-fark-etiket">
          {{ t('posVardiya.fark') }}
          <small
            v-if="farkEtiketi"
            class="vardiya-fark-durum"
          >{{ farkEtiketi }}</small>
        </span>
        <strong
          v-if="fark !== null"
          class="vardiya-fark-deger"
        >{{ formatCurrency(fark) }}</strong>
        <strong
          v-else
          class="vardiya-fark-deger"
        >—</strong>
      </div>

      <FormField
        v-if="farkAciklamaGerekli"
        :label="t('posVardiya.farkAciklama')"
        required
        :error="farkAciklamaHata"
      >
        <template #default="{ id, hataId }">
          <Textarea
            :id="id"
            v-model="farkAciklama"
            rows="2"
            :placeholder="t('posVardiya.farkAciklamaPlaceholder')"
            :aria-describedby="farkAciklamaHata ? hataId : undefined"
            :aria-invalid="!!farkAciklamaHata"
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
        :label="t('posVardiya.vardiyaKapat')"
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
import { unwrap } from '../api/utils/unwrap.js'
import AppDialog from './AppDialog.vue'
import AppSegment from './AppSegment.vue'
import FormField from './FormField.vue'
import PosKupurSayimGrid from './PosKupurSayimGrid.vue'
import { formatCurrency } from '../utils/format.js'
import {
  bosKupurModeli,
  farkAciklamaGecerli,
  farkDurumu,
  farkHesapla,
  kupurPayload,
  kupurToplam
} from '../utils/posKupur.js'
import { hataMesaji } from '../utils/hataKodu.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  /** Acik vardiya ozeti (id, kasaAd, kullaniciAd, beklenenNakit...). */
  vardiya: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'kapatildi'])

const { t } = useI18n()

const guncel = ref(props.vardiya)
const yontem = ref('kupur')
const kupurModel = ref(bosKupurModeli())
const toplamGirdi = ref(null)
const farkAciklama = ref('')
const islemde = ref(false)
const hata = ref('')

const yontemSecenekleri = computed(() => [
  { value: 'kupur', label: t('posVardiya.kupurle') },
  { value: 'toplam', label: t('posVardiya.toplamGir') }
])

const beklenenNakit = computed(() => Number(guncel.value?.beklenenNakit) || 0)

/** Kupur modunda her zaman sayilmis sayilir; toplam modunda bos ise null. */
const sayilan = computed(() => {
  if (yontem.value === 'kupur') return kupurToplam(kupurModel.value)
  const ham = toplamGirdi.value
  if (ham === null || ham === undefined || ham === '') return null
  const n = Number(ham)
  return Number.isFinite(n) ? Math.round(n * 100) / 100 : null
})

const fark = computed(() =>
  sayilan.value === null ? null : farkHesapla(sayilan.value, beklenenNakit.value)
)

const farkDurum = computed(() => farkDurumu(fark.value))

const farkSinifi = computed(() => ({
  'vardiya-fark--sifir': farkDurum.value === 'sifir',
  'vardiya-fark--eksik': farkDurum.value === 'eksik',
  'vardiya-fark--fazla': farkDurum.value === 'fazla'
}))

const farkEtiketi = computed(() => {
  if (farkDurum.value === 'sifir') return t('posVardiya.farkYok')
  if (farkDurum.value === 'eksik') return t('posVardiya.farkEksik')
  if (farkDurum.value === 'fazla') return t('posVardiya.farkFazla')
  return ''
})

const farkAciklamaGerekli = computed(() => fark.value !== null && fark.value !== 0)

const farkAciklamaHata = computed(() => {
  if (!farkAciklamaGerekli.value) return ''
  if (farkAciklama.value.trim().length === 0) return t('posVardiya.farkAciklamaZorunlu')
  if (!farkAciklamaGecerli(farkAciklama.value)) return t('posVardiya.farkAciklamaKisa')
  return ''
})

const gecerli = computed(() =>
  !islemde.value &&
  !!guncel.value?.id &&
  sayilan.value !== null &&
  (!farkAciklamaGerekli.value || farkAciklamaGecerli(farkAciklama.value))
)

const sifirla = () => {
  guncel.value = props.vardiya
  yontem.value = 'kupur'
  kupurModel.value = bosKupurModeli()
  toplamGirdi.value = null
  farkAciklama.value = ''
  islemde.value = false
  hata.value = ''
}

watch(
  () => props.visible,
  async (acik) => {
    if (!acik) return
    sifirla()
    // Beklenen nakit, kapanis anindaki guncel degerle gelmeli (acikken nakit
    // hareketi eklenmis olabilir). Hata olursa panelden gelen ozetle devam et.
    if (!props.vardiya?.id) return
    try {
      const r = await posVardiyaAPI.getById(props.vardiya.id)
      const veri = unwrap(r, null)
      if (veri && veri.id && props.visible) guncel.value = veri
    } catch {
      /* mevcut ozetle devam */
    }
  },
  { immediate: true }
)

const gonder = async () => {
  if (islemde.value || !gecerli.value) return
  islemde.value = true
  hata.value = ''
  try {
    const id = guncel.value.id
    const payload = {}
    if (yontem.value === 'kupur') {
      payload.kapanisSayim = kupurToplam(kupurModel.value)
      const kalemler = kupurPayload(kupurModel.value)
      if (kalemler) payload.kupurler = kalemler
    } else {
      payload.kapanisSayim = sayilan.value
    }
    if (farkAciklamaGerekli.value) payload.farkAciklama = farkAciklama.value.trim()
    const r = await posVardiyaAPI.kapat(id, payload)
    emit('update:visible', false)
    emit('kapatildi', r?.data ?? null)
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

.vardiya-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}

.vardiya-kart-ust {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: var(--space-3);
  margin-bottom: var(--space-2);
}

.vardiya-kart-ust strong {
  font-size: var(--font-lg);
  color: var(--text-primary);
}

.vardiya-kart-ust small {
  font-size: var(--font-sm);
  color: var(--text-muted);
}

.vardiya-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--font-lg);
}

.vardiya-satir span {
  color: var(--text-secondary);
}

.vardiya-satir strong {
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}

.vardiya-vurgu strong {
  font-size: var(--font-xl);
}

.vardiya-fark {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}

.vardiya-fark-etiket {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
  font-size: var(--font-lg);
  font-weight: 600;
  color: var(--text-primary);
}

.vardiya-fark-durum {
  font-size: var(--font-sm);
  font-weight: 600;
  color: inherit;
}

.vardiya-fark-deger {
  font-size: var(--font-xl);
  font-variant-numeric: tabular-nums;
  color: var(--text-primary);
}

.vardiya-fark--sifir {
  border-color: var(--success-border);
  background: var(--success-soft);
  color: var(--success-on-soft);
}

.vardiya-fark--sifir .vardiya-fark-deger {
  color: var(--success-on-soft);
}

.vardiya-fark--eksik {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}

.vardiya-fark--eksik .vardiya-fark-deger {
  color: var(--danger-on-soft);
}

.vardiya-fark--fazla {
  border-color: var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
}

.vardiya-fark--fazla .vardiya-fark-deger {
  color: var(--warning-on-soft);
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
