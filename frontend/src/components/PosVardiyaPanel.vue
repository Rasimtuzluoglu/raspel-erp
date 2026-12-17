<template>
  <AppDialog
    :visible="visible"
    :header="baslik"
    modal
    size="md"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="vardiya-panel">
      <!-- AKTIF VARDIYA (yalniz POS modu) -->
      <template v-if="mode === 'pos'">
        <div
          v-if="!kasaId"
          class="vardiya-bos"
        >
          <EmptyState
            icon="pi pi-wallet"
            :message="t('posVardiya.kasaSecin')"
          />
        </div>

        <template v-else>
          <div
            v-if="yukleniyor && !aktif"
            class="vardiya-yukleniyor"
            role="status"
          >
            {{ t('common.loading') }}
          </div>

          <template v-else-if="aktif">
            <div class="vardiya-kart">
              <div class="vardiya-kart-ust">
                <div class="vardiya-kart-kim">
                  <strong>{{ aktif.kasaAd || kasaAdMetni || '—' }}</strong>
                  <small v-if="aktif.kullaniciAd">
                    {{ t('posVardiya.kasiyer') }}: {{ aktif.kullaniciAd }}
                  </small>
                </div>
                <Tag
                  :value="t('posVardiya.acik')"
                  severity="success"
                />
              </div>
              <div class="vardiya-satir">
                <span>{{ t('posVardiya.acilisZamani') }}</span>
                <strong>{{ formatDateTime(aktif.acilisZamani, '—') }}</strong>
              </div>
              <div
                v-if="aktif.acilisSayim !== null && aktif.acilisSayim !== undefined"
                class="vardiya-satir"
              >
                <span>{{ t('posVardiya.acilisSayim') }}</span>
                <strong>{{ formatCurrency(aktif.acilisSayim) }}</strong>
              </div>
              <div
                v-if="aktif.beklenenNakit !== null && aktif.beklenenNakit !== undefined"
                class="vardiya-satir vardiya-vurgu"
              >
                <span>{{ t('posVardiya.beklenenNakit') }}</span>
                <strong>{{ formatCurrency(aktif.beklenenNakit) }}</strong>
              </div>
              <p
                v-if="aktif.aciklama"
                class="vardiya-not"
              >
                {{ aktif.aciklama }}
              </p>
            </div>

            <div class="vardiya-aksiyonlar">
              <Button
                :label="t('posVardiya.nakitEkle')"
                icon="pi pi-plus-circle"
                severity="secondary"
                outlined
                @click="nakitDialogAc('GELIR')"
              />
              <Button
                :label="t('posVardiya.xRaporu')"
                icon="pi pi-file"
                severity="secondary"
                outlined
                @click="xRaporuAc"
              />
              <Button
                :label="t('posVardiya.vardiyaKapat')"
                icon="pi pi-lock"
                :loading="islemde"
                @click="kapatDialogAc"
              />
            </div>
          </template>

          <template v-else>
            <div class="vardiya-bos">
              <EmptyState
                icon="pi pi-clock"
                :message="t('posVardiya.vardiyaYok')"
                :sub-message="kasaAdMetni"
              />
            </div>
            <Button
              :label="t('posVardiya.vardiyaAc')"
              icon="pi pi-play"
              class="vardiya-ac-btn"
              @click="baslatAcik = true"
            />
          </template>
        </template>
      </template>

      <!-- GECMIS / SON VARDIYALAR -->
      <section
        v-if="mode === 'gecmis' || kasaId"
        class="vardiya-gecmis"
      >
        <h3 class="vardiya-bolum-baslik">
          {{ mode === 'gecmis' ? t('posVardiya.gecmisVardiyalar') : t('posVardiya.sonVardiyalar') }}
        </h3>
        <div
          v-if="gecmisYukleniyor && !gecmis.length"
          class="vardiya-yukleniyor"
          role="status"
        >
          {{ t('common.loading') }}
        </div>
        <p
          v-else-if="!gecmis.length"
          class="vardiya-bos-metin"
        >
          {{ t('posVardiya.gecmisYok') }}
        </p>
        <template v-else>
          <button
            v-for="v in gecmis"
            :key="v.id"
            type="button"
            class="vardiya-gecmis-satir"
            @click="gecmisAc(v)"
          >
            <span class="vardiya-gecmis-sol">
              <strong>{{ formatDateTime(v.acilisZamani, '—') }}</strong>
              <small>
                {{ v.kullaniciAd || '—' }}
                <template v-if="v.kapanisZamani">
                  · {{ formatDateTime(v.kapanisZamani, '—') }}
                </template>
              </small>
            </span>
            <span class="vardiya-gecmis-sag">
              <Tag
                :value="v.durum === 'ACIK' ? t('posVardiya.acik') : t('posVardiya.kapali')"
                :severity="v.durum === 'ACIK' ? 'success' : 'secondary'"
              />
              <strong
                v-if="v.durum === 'KAPALI' && v.fark !== null && v.fark !== undefined"
                class="vardiya-gecmis-fark"
                :class="gecmisFarkSinifi(v.fark)"
              >{{ formatCurrency(v.fark) }}</strong>
            </span>
          </button>
        </template>
      </section>
    </div>
  </AppDialog>

  <PosVardiyaBaslatDialog
    v-model:visible="baslatAcik"
    :kasalar="kasalar"
    :kasa-id="kasaId"
    @acildi="acildi"
  />

  <PosVardiyaKapatDialog
    v-model:visible="kapatAcik"
    :vardiya="kapatilacakVardiya"
    @kapatildi="kapatildi"
  />

  <PosVardiyaRaporDialog
    v-model:visible="raporAcik"
    :vardiya="raporVardiya"
    :tur="raporTur"
    :hazir-rapor="raporHazir"
  />

  <AppDialog
    v-model:visible="nakitAcik"
    :header="t('posVardiya.nakitHareket')"
    modal
    size="xs"
  >
    <div class="vardiya-form">
      <AppSegment
        v-model="nakitTur"
        :options="nakitTurSecenekleri"
        tam-genislik
        :aria-etiketi="t('posVardiya.nakitHareket')"
      />
      <FormField
        :label="t('posVardiya.tutar')"
        required
      >
        <template #default="{ id }">
          <InputNumber
            v-model="nakitTutar"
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
            v-model="nakitAciklama"
            rows="2"
            :placeholder="t('posVardiya.aciklamaOpsiyonel')"
            class="w-full"
          />
        </template>
      </FormField>
      <p
        v-if="nakitHata"
        class="vardiya-hata"
        role="alert"
      >
        {{ nakitHata }}
      </p>
    </div>
    <template #footer>
      <Button
        :label="t('common.cancel')"
        severity="secondary"
        text
        @click="nakitAcik = false"
      />
      <Button
        :label="t('posVardiya.nakitEkle')"
        icon="pi pi-check"
        :loading="nakitIslemde"
        :disabled="!nakitGecerli"
        @click="nakitKaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { posVardiyaAPI } from '../api/index.js'
import { unwrap } from '../api/utils/unwrap.js'
import { usePosVardiya } from '../composables/usePosVardiya.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import AppDialog from './AppDialog.vue'
import AppSegment from './AppSegment.vue'
import EmptyState from './EmptyState.vue'
import FormField from './FormField.vue'
import PosVardiyaBaslatDialog from './PosVardiyaBaslatDialog.vue'
import PosVardiyaKapatDialog from './PosVardiyaKapatDialog.vue'
import PosVardiyaRaporDialog from './PosVardiyaRaporDialog.vue'
import { formatCurrency, formatDateTime } from '../utils/format.js'
import { farkDurumu } from '../utils/posKupur.js'
import { hataMesaji } from '../utils/hataKodu.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  /** 'pos': aktif vardiya + aksiyonlar; 'gecmis': yalniz vardiya gecmisi. */
  mode: {
    type: String,
    default: 'pos',
    validator: (v) => ['pos', 'gecmis'].includes(v)
  },
  kasaId: { type: [Number, String], default: null },
  /** POS modunda kasa secimi icin [{ id, ad }]. */
  kasalar: { type: Array, default: () => [] },
  /** Baslikta gosterilecek kasa adi (gecmis modunda karttan gelir). */
  kasaAd: { type: String, default: '' }
})

const emit = defineEmits(['update:visible', 'degisti'])

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const {
  aktif,
  gecmis,
  yukleniyor,
  gecmisYukleniyor,
  aktifYukle,
  gecmisYukle
} = usePosVardiya()

const islemde = ref(false)
const baslatAcik = ref(false)
const kapatAcik = ref(false)
const kapatilacakVardiya = ref(null)
const raporAcik = ref(false)
const raporTur = ref('Z')
const raporVardiya = ref(null)
const raporHazir = ref(null)

const nakitAcik = ref(false)
const nakitTur = ref('GELIR')
const nakitTutar = ref(null)
const nakitAciklama = ref('')
const nakitIslemde = ref(false)
const nakitHata = ref('')

const kasaAdMetni = computed(() => props.kasaAd || aktif.value?.kasaAd || gecmis.value[0]?.kasaAd || '')

const baslik = computed(() => {
  if (props.mode === 'gecmis') {
    return kasaAdMetni.value
      ? `${t('posVardiya.gecmisVardiyalar')} — ${kasaAdMetni.value}`
      : t('posVardiya.gecmisVardiyalar')
  }
  return t('posVardiya.baslik')
})

const nakitTurSecenekleri = computed(() => [
  { value: 'GELIR', label: t('posVardiya.gelir') },
  { value: 'GIDER', label: t('posVardiya.gider') }
])

const nakitGecerli = computed(() => {
  const tutar = Number(nakitTutar.value)
  return !nakitIslemde.value && Number.isFinite(tutar) && tutar > 0
})

const gecmisFarkSinifi = (fark) => {
  const durum = farkDurumu(fark)
  return {
    'vardiya-fark--sifir': durum === 'sifir',
    'vardiya-fark--eksik': durum === 'eksik',
    'vardiya-fark--fazla': durum === 'fazla'
  }
}

const yenile = async () => {
  if (!props.kasaId) {
    aktif.value = null
    gecmis.value = []
    return
  }
  if (props.mode === 'gecmis') {
    await gecmisYukle(props.kasaId)
    return
  }
  await Promise.all([aktifYukle(props.kasaId), gecmisYukle(props.kasaId)])
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) {
      islemde.value = false
      yenile()
    }
  },
  { immediate: true }
)

const acildi = async (veri) => {
  toastBildirim.basarili(t('posVardiya.acildi'))
  if (veri && veri.id) aktif.value = veri
  emit('degisti')
  await yenile()
}

const kapatDialogAc = async () => {
  if (!aktif.value?.id || islemde.value) return
  islemde.value = true
  try {
    const r = await posVardiyaAPI.getById(aktif.value.id)
    const veri = unwrap(r, null)
    kapatilacakVardiya.value = veri && veri.id ? veri : aktif.value
  } catch {
    kapatilacakVardiya.value = aktif.value
  } finally {
    islemde.value = false
  }
  kapatAcik.value = true
}

const kapatildi = async (veri) => {
  const kapatilan = veri || kapatilacakVardiya.value || aktif.value
  kapatilacakVardiya.value = null
  aktif.value = null
  toastBildirim.basarili(t('posVardiya.kapatildi'))
  emit('degisti')
  await yenile()
  await zRaporunuAc(kapatilan?.id)
}

/**
 * Kapanis sonrasi Z raporu otomatik acilir. Rapor alinamazsa sessizce gecilir
 * (kapatma zaten basarili; kullaniciya ikinci bir hata toast'i gosterilmez).
 */
const zRaporunuAc = async (id) => {
  if (!id) return
  try {
    const r = await posVardiyaAPI.zRaporu(id)
    const rapor = unwrap(r, null)
    if (!rapor) return
    raporTur.value = 'Z'
    raporVardiya.value = rapor
    raporHazir.value = rapor
    raporAcik.value = true
  } catch {
    /* sessiz */
  }
}

const xRaporuAc = () => {
  if (!aktif.value?.id) return
  raporTur.value = 'X'
  raporVardiya.value = aktif.value
  raporHazir.value = null
  raporAcik.value = true
}

const gecmisAc = (vardiya) => {
  if (!vardiya?.id) return
  raporTur.value = vardiya.durum === 'ACIK' ? 'X' : 'Z'
  raporVardiya.value = vardiya
  raporHazir.value = null
  raporAcik.value = true
}

const nakitDialogAc = (tur) => {
  nakitTur.value = tur
  nakitTutar.value = null
  nakitAciklama.value = ''
  nakitHata.value = ''
  nakitAcik.value = true
}

const nakitKaydet = async () => {
  if (nakitIslemde.value) return
  const tutar = Number(nakitTutar.value)
  if (!aktif.value?.id || !Number.isFinite(tutar) || tutar <= 0) {
    nakitHata.value = t('posVardiya.tutarGecersiz')
    return
  }
  nakitIslemde.value = true
  nakitHata.value = ''
  try {
    const payload = { tur: nakitTur.value, tutar: Math.round(tutar * 100) / 100 }
    const not = nakitAciklama.value.trim()
    if (not) payload.aciklama = not
    await posVardiyaAPI.nakitHareket(aktif.value.id, payload)
    nakitAcik.value = false
    toastBildirim.basarili(t('posVardiya.nakitEklendi'))
    emit('degisti')
    await yenile()
  } catch (e) {
    nakitHata.value = hataMesaji(e) || t('posVardiya.islemBasarisiz')
  } finally {
    nakitIslemde.value = false
  }
}
</script>

<style scoped>
.vardiya-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.vardiya-bos {
  padding-block: var(--space-2);
}

.vardiya-yukleniyor {
  padding: var(--space-8) 0;
  text-align: center;
  font-size: var(--font-lg);
  color: var(--text-muted);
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
  align-items: flex-start;
  gap: var(--space-3);
  margin-bottom: var(--space-2);
}

.vardiya-kart-kim {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}

.vardiya-kart-kim strong {
  font-size: var(--font-lg);
  color: var(--text-primary);
}

.vardiya-kart-kim small {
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
  white-space: nowrap;
}

.vardiya-vurgu strong {
  font-size: var(--font-xl);
}

.vardiya-not {
  margin: var(--space-2) 0 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
}

.vardiya-aksiyonlar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.vardiya-aksiyonlar > * {
  flex: 1 1 auto;
}

.vardiya-ac-btn {
  align-self: stretch;
}

.vardiya-gecmis {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.vardiya-bolum-baslik {
  margin: 0 0 var(--space-2);
  font-size: var(--font-lg);
  font-weight: 700;
  color: var(--text-primary);
}

.vardiya-bos-metin {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-muted);
}

.vardiya-gecmis-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  padding: var(--space-4) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  text-align: left;
  cursor: pointer;
  transition: border-color 0.15s ease-out, background 0.15s ease-out;
}

.vardiya-gecmis-satir:hover {
  border-color: var(--accent-border);
  background: var(--surface-row-hover);
}

.vardiya-gecmis-satir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}

.vardiya-gecmis-sol {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}

.vardiya-gecmis-sol strong {
  font-size: var(--font-md);
  font-variant-numeric: tabular-nums;
}

.vardiya-gecmis-sol small {
  font-size: var(--font-sm);
  color: var(--text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.vardiya-gecmis-sag {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  flex: 0 0 auto;
}

.vardiya-gecmis-fark {
  font-size: var(--font-md);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.vardiya-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.vardiya-hata {
  margin: 0;
  font-size: var(--font-md);
  color: var(--danger-text);
}

.vardiya-fark--sifir {
  color: var(--success-text);
}

.vardiya-fark--eksik {
  color: var(--danger-text);
}

.vardiya-fark--fazla {
  color: var(--warning-text);
}

.w-full {
  width: 100%;
}

@media (pointer: coarse) {
  .vardiya-gecmis-satir {
    min-height: var(--dokunma-hedef);
  }
}

@media (max-width: 520px) {
  .vardiya-aksiyonlar > * {
    flex-basis: 100%;
  }
}
</style>
