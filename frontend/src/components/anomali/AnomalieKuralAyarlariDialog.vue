<template>
  <Dialog
    :visible="visible"
    :header="t('anomaliler.kuralBaslik')"
    :modal="true"
    :style="{ width: '560px' }"
    :breakpoints="{ '620px': '94vw' }"
    @update:visible="emit('update:visible', $event)"
  >
    <div
      class="kural-dialog"
      :aria-busy="yukleniyor ? 'true' : 'false'"
      data-test="anomali-kural-dialog"
    >
      <p class="kural-aciklama">
        {{ t('anomaliler.kuralAciklama') }}
      </p>

      <div
        v-if="yukleniyor"
        class="kural-durum"
        role="status"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        <span>{{ t('common.loading') }}</span>
      </div>

      <div
        v-else-if="yuklemeHatasi"
        class="kural-hata"
        role="alert"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ yuklemeHatasi }}</span>
        <Button
          :label="t('common.tekrarDene')"
          text
          size="small"
          type="button"
          @click="yukle"
        />
      </div>

      <template v-else>
        <dl class="kural-bilgi">
          <div>
            <dt>{{ t('anomaliler.kuralMevcutEsik') }}</dt>
            <dd data-test="anomali-kural-mevcut">
              {{ formatPara(mevcutEsik) }}
            </dd>
          </div>
          <div>
            <dt>{{ t('anomaliler.kuralVarsayilanEsik') }}</dt>
            <dd data-test="anomali-kural-varsayilan">
              {{ formatPara(varsayilanEsik) }}
            </dd>
          </div>
        </dl>

        <form
          class="kural-form"
          novalidate
          @submit.prevent="kaydet"
        >
          <label
            class="kural-etiket"
            for="anomali-esik"
          >
            {{ t('anomaliler.kuralEsik') }}
          </label>
          <input
            id="anomali-esik"
            ref="esikInput"
            v-model="esikMetin"
            class="kural-input"
            :class="{ 'kural-input--hata': esikHatasiGoster }"
            type="number"
            min="1"
            step="1000"
            inputmode="numeric"
            autocomplete="off"
            autofocus
            :aria-invalid="esikHatasiGoster ? 'true' : 'false'"
            :aria-describedby="esikHatasiGoster ? 'anomali-esik-hata' : 'anomali-esik-ipucu'"
            data-test="anomali-esik-input"
            @input="dokunuldu = true"
          >
          <p
            id="anomali-esik-ipucu"
            class="kural-ipucu"
          >
            {{ t('anomaliler.kuralEsikIpucu') }}
          </p>
          <p
            v-if="esikHatasiGoster"
            id="anomali-esik-hata"
            class="kural-hata-metin"
            role="alert"
            data-test="anomali-esik-hata"
          >
            {{ t('anomaliler.kuralEsikGecersiz') }}
          </p>

          <div class="kural-aksiyonlar">
            <Button
              :label="t('anomaliler.kuralOnizle')"
              icon="pi pi-search"
              outlined
              size="small"
              type="button"
              :disabled="!gecerliEsik || onizleniyor"
              :loading="onizleniyor"
              data-test="anomali-kural-onizle"
              @click="onizle"
            />
            <Button
              :label="t('anomaliler.kuralKaydet')"
              icon="pi pi-check"
              size="small"
              type="button"
              class="kural-kaydet"
              :disabled="!gecerliEsik || kaydediliyor"
              :loading="kaydediliyor"
              data-test="anomali-kural-kaydet"
              @click="kaydet"
            />
          </div>
        </form>

        <p
          v-if="islemHatasi"
          class="kural-hata"
          role="alert"
          data-test="anomali-kural-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ islemHatasi }}</span>
        </p>

        <section
          v-if="onizleme"
          class="kural-onizleme"
          aria-live="polite"
          data-test="anomali-kural-onizleme"
        >
          <h3 class="kural-onizleme-baslik">
            {{ t('anomaliler.kuralOnizlemeBaslik') }}
          </h3>
          <p
            class="kural-onizleme-sonuc"
            data-test="anomali-kural-onizleme-sonuc"
          >
            {{ t('anomaliler.kuralOnizlemeSonuc', {
              n: onizleme.yuksekTutarAdet,
              mevcut: formatPara(onizleme.mevcutEsik ?? mevcutEsik)
            }) }}
          </p>

          <ul
            v-if="ornekler.length"
            class="kural-ornekler"
          >
            <li
              v-for="ornek in ornekler"
              :key="ornek.id"
              class="kural-ornek"
              data-test="anomali-kural-ornek"
            >
              <span class="kural-ornek-baslik">{{ ornek.baslik }}</span>
              <span class="kural-ornek-meta">
                <span class="sr-only">{{ t('anomaliler.kuralOrnekKayit') }}: </span>
                {{ ornek.kayitNo || '—' }}
              </span>
              <span class="kural-ornek-tutar">
                <span class="sr-only">{{ t('anomaliler.kuralOrnekTutar') }}: </span>
                {{ formatPara(ornek.tutar) }}
              </span>
            </li>
          </ul>
          <p
            v-else
            class="kural-bos"
          >
            {{ t('anomaliler.kuralOnizlemeBos') }}
          </p>
        </section>
      </template>
    </div>

    <template #footer>
      <Button
        :label="t('common.vazgec')"
        text
        size="small"
        type="button"
        class="kural-kapat"
        @click="kapat"
      />
    </template>
  </Dialog>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { anomaliAPI } from '../../api/index.js'
import { formatPara } from '../../utils/format.js'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:visible', 'kaydedildi'])

const { t } = useI18n()

const mevcutEsik = ref(0)
const varsayilanEsik = ref(0)
const esikMetin = ref('')
const dokunuldu = ref(false)
const yukleniyor = ref(false)
const yuklemeHatasi = ref('')
const onizleniyor = ref(false)
const kaydediliyor = ref(false)
const onizleme = ref(null)
const islemHatasi = ref('')
const esikInput = ref(null)

let yuklemeSayaci = 0
let onizlemeSayaci = 0

const esikSayi = computed(() => {
  const ham = String(esikMetin.value ?? '').trim().replace(/\s/g, '').replace(',', '.')
  if (!ham) return Number.NaN
  const sayi = Number(ham)
  return Number.isFinite(sayi) ? sayi : Number.NaN
})

const gecerliEsik = computed(() => Number.isFinite(esikSayi.value) && esikSayi.value > 0)
const esikHatasiGoster = computed(() => dokunuldu.value && !gecerliEsik.value)
const ornekler = computed(() => (Array.isArray(onizleme.value?.ornekler)
  ? onizleme.value.ornekler.slice(0, 5)
  : []))

const hataMesaji = (err, varsayilan) => (
  err?.response?.data?.message || varsayilan
)

const yukle = async () => {
  const istek = ++yuklemeSayaci
  yukleniyor.value = true
  yuklemeHatasi.value = ''
  islemHatasi.value = ''
  onizleme.value = null
  try {
    const res = await anomaliAPI.kuralAyarlari()
    if (istek !== yuklemeSayaci) return
    const veri = res?.data && typeof res.data === 'object' ? res.data : {}
    mevcutEsik.value = Number(veri.yuksekTutarEsik) || 0
    varsayilanEsik.value = Number(veri.varsayilanYuksekTutarEsik) || 0
    esikMetin.value = mevcutEsik.value > 0 ? String(mevcutEsik.value) : ''
    dokunuldu.value = false
    await nextTick()
    esikInput.value?.focus()
  } catch (err) {
    if (istek !== yuklemeSayaci) return
    yuklemeHatasi.value = hataMesaji(err, t('anomaliler.kuralYuklenemedi'))
  } finally {
    if (istek === yuklemeSayaci) yukleniyor.value = false
  }
}

const onizle = async () => {
  islemHatasi.value = ''
  if (!gecerliEsik.value) {
    dokunuldu.value = true
    return
  }
  const istek = ++onizlemeSayaci
  onizleniyor.value = true
  try {
    const res = await anomaliAPI.kuralAyarlariDryRun(esikSayi.value)
    if (istek !== onizlemeSayaci) return
    onizleme.value = res?.data && typeof res.data === 'object' ? res.data : null
  } catch (err) {
    if (istek !== onizlemeSayaci) return
    onizleme.value = null
    islemHatasi.value = hataMesaji(err, t('anomaliler.kuralOnizlemeHata'))
  } finally {
    if (istek === onizlemeSayaci) onizleniyor.value = false
  }
}

const kaydet = async () => {
  islemHatasi.value = ''
  if (!gecerliEsik.value) {
    dokunuldu.value = true
    return
  }
  kaydediliyor.value = true
  try {
    await anomaliAPI.kuralAyarlariKaydet(esikSayi.value)
    emit('kaydedildi')
    emit('update:visible', false)
  } catch (err) {
    islemHatasi.value = hataMesaji(err, t('anomaliler.kuralKaydetHata'))
  } finally {
    kaydediliyor.value = false
  }
}

const kapat = () => {
  emit('update:visible', false)
}

watch(() => props.visible, (acik) => {
  if (acik) yukle()
}, { immediate: true })

watch(esikMetin, () => {
  onizlemeSayaci += 1
  onizleme.value = null
  islemHatasi.value = ''
})
</script>

<style scoped>
.kural-dialog {
  --kural-dokunma: calc(44px / var(--uyg-olcek));
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-height: 70vh;
  overflow-y: auto;
  padding-right: 2px;
}
.kural-aciklama {
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.5;
  color: var(--text-secondary);
}
.kural-durum {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: var(--kural-dokunma);
  padding: 8px 0;
  font-size: var(--font-md);
  color: var(--text-muted);
}
.kural-bilgi {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 16px;
  margin: 0;
  padding: 10px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.kural-bilgi div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}
.kural-bilgi dt {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  letter-spacing: 0.02em;
  color: var(--text-muted);
}
.kural-bilgi dd {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.kural-form {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.kural-etiket {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.kural-input {
  width: 100%;
  min-height: var(--kural-dokunma);
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font: inherit;
  font-size: var(--font-lg);
}
.kural-input:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 1px;
}
.kural-input--hata {
  border-color: var(--danger-border);
}
.kural-ipucu {
  margin: 0;
  font-size: var(--font-xs);
  line-height: 1.4;
  color: var(--text-muted);
}
.kural-hata-metin {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--danger-on-soft);
}
.kural-aksiyonlar {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 4px;
}
.kural-aksiyonlar :deep(.p-button) {
  min-height: var(--kural-dokunma);
}
.kural-kaydet {
  background: #115e59 !important;
  border-color: #115e59 !important;
  color: var(--white) !important;
}
.kural-kaydet:hover {
  background: #0b4f4a !important;
  border-color: #0b4f4a !important;
}
.kural-kaydet:disabled {
  background: var(--bg-muted) !important;
  border-color: var(--border) !important;
  color: var(--text-muted) !important;
  opacity: 1;
}
.kural-kapat {
  min-height: calc(44px / var(--uyg-olcek));
}
.kural-hata {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin: 0;
  padding: 8px 10px;
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
  line-height: 1.4;
}
.kural-onizleme {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid var(--border);
}
.kural-onizleme-baslik {
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.kural-onizleme-sonuc {
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.45;
  color: var(--text-primary);
}
.kural-ornekler {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.kural-ornek {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 2px 12px;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.kural-ornek-baslik {
  overflow: hidden;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.kural-ornek-meta {
  overflow: hidden;
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.kural-ornek-tutar {
  grid-column: 2;
  grid-row: 1 / span 2;
  align-self: center;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  white-space: nowrap;
}
.kural-bos {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
@media (max-width: 575px) {
  .kural-bilgi {
    grid-template-columns: 1fr;
    gap: 8px;
  }
  .kural-aksiyonlar {
    flex-direction: column;
  }
  .kural-aksiyonlar :deep(.p-button) {
    width: 100%;
    justify-content: center;
  }
}
@media (prefers-reduced-motion: reduce) {
  .kural-input {
    transition: none;
  }
}
</style>
