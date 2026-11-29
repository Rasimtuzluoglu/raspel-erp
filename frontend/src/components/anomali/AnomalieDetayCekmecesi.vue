<template>
  <Drawer
    :visible="visible"
    position="right"
    :modal="true"
    :block-scroll="true"
    :style="drawerStil"
    @update:visible="emit('update:visible', $event)"
  >
    <template #header>
      <div
        v-if="anomalie"
        class="anomali-detay-baslik"
        data-test="anomali-detay-baslik"
      >
        <span class="anomali-detay-eyebrow">{{ turEtiketi }}</span>
        <h2 class="anomali-detay-ad">
          {{ anomalie.baslik }}
        </h2>
        <div class="anomali-detay-rozetler">
          <span
            class="anomali-rozet"
            :class="`anomali-rozet--${seviyeSinifi}`"
          >
            <span
              class="anomali-rozet-nokta"
              aria-hidden="true"
            />
            {{ seviyeEtiketi }}
          </span>
          <span
            class="anomali-durum"
            :class="`anomali-durum--${durumSinifi}`"
            data-test="anomali-detay-durum"
          >
            {{ durumEtiketi }}
          </span>
          <span
            v-if="ertelendi"
            class="anomali-durum anomali-durum--ertelendi"
            data-test="anomali-detay-ertelendi"
          >
            {{ t('anomaliler.durumErtelendi') }}
          </span>
        </div>
      </div>
    </template>

    <div
      v-if="anomalie"
      class="anomali-detay-govde"
      data-test="anomali-detay"
    >
      <section class="anomali-detay-bolum">
        <h3 class="anomali-detay-bolum-baslik">
          {{ t('anomaliler.bulguOzeti') }}
        </h3>
        <dl class="anomali-meta">
          <div class="anomali-meta-satir">
            <dt>{{ t('anomaliler.tespitTarihi') }}</dt>
            <dd>{{ tarihMetni }}</dd>
          </div>
          <div class="anomali-meta-satir">
            <dt>{{ t('anomaliler.kaynakNo') }}</dt>
            <dd>{{ anomalie.ilgiliKayitNo || '—' }}</dd>
          </div>
          <div class="anomali-meta-satir">
            <dt>{{ t('anomaliler.seviye') }}</dt>
            <dd>{{ seviyeEtiketi }}</dd>
          </div>
          <div
            v-if="ertelendi"
            class="anomali-meta-satir"
          >
            <dt>{{ t('anomaliler.erteleme') }}</dt>
            <dd>{{ ertelemeTarihi }}</dd>
          </div>
        </dl>
      </section>

      <section class="anomali-detay-bolum">
        <h3 class="anomali-detay-bolum-baslik">
          {{ t('anomaliler.sorumlu') }}
        </h3>
        <select
          class="anomali-sorumlu-sec"
          :value="anomalie.sorumluId ?? ''"
          :disabled="atamaIslemde"
          :aria-label="t('anomaliler.sorumluSec')"
          data-test="anomali-sorumlu-sec"
          @change="sorumluSec"
        >
          <option value="">
            {{ t('anomaliler.atanmamis') }}
          </option>
          <option
            v-if="anomalie.sorumluId && !sorumlular.some((s) => String(s.id) === String(anomalie.sorumluId))"
            :value="anomalie.sorumluId"
          >
            {{ anomalie.sorumluAd || t('anomaliler.sorumlu') }}
          </option>
          <option
            v-for="s in sorumlular"
            :key="s.id"
            :value="s.id"
          >
            {{ s.ad }}
          </option>
        </select>
        <p
          v-if="!sorumlular.length"
          class="anomali-detay-metin anomali-detay-metin--muted"
        >
          {{ t('anomaliler.sorumluYok') }}
        </p>
      </section>

      <section class="anomali-detay-bolum">
        <h3 class="anomali-detay-bolum-baslik">
          {{ t('anomaliler.aciklama') }}
        </h3>
        <p class="anomali-detay-metin">
          {{ anomalie.aciklama || '—' }}
        </p>
      </section>

      <section
        v-if="anomalie.oneri"
        class="anomali-detay-bolum"
      >
        <h3 class="anomali-detay-bolum-baslik">
          {{ t('anomaliler.oneri') }}
        </h3>
        <p class="anomali-oneri">
          <i
            class="pi pi-lightbulb"
            aria-hidden="true"
          />
          {{ anomalie.oneri }}
        </p>
      </section>

      <section
        v-if="anomalie.durumSebebi"
        class="anomali-detay-bolum"
      >
        <h3 class="anomali-detay-bolum-baslik">
          {{ t('anomaliler.durumSebebi') }}
        </h3>
        <p
          class="anomali-detay-metin anomali-detay-metin--sebep"
          data-test="anomali-durum-sebebi"
        >
          {{ anomalie.durumSebebi }}
        </p>
      </section>

      <section class="anomali-detay-bolum">
        <h3 class="anomali-detay-bolum-baslik">
          {{ t('anomaliler.kaynak') }}
        </h3>
        <Button
          v-if="anomalie.ilgiliKayitNo"
          :label="t('anomaliler.faturayiAc')"
          icon="pi pi-external-link"
          text
          class="anomali-kaynak-buton"
          data-test="anomali-kaynak"
          @click="emit('kaynak-git', anomalie)"
        />
        <p
          v-else
          class="anomali-detay-metin anomali-detay-metin--muted"
          data-test="anomali-kaynak-yok"
        >
          {{ t('anomaliler.kaynakYok') }}
        </p>
      </section>
    </div>

    <template #footer>
      <div
        v-if="anomalie"
        class="anomali-detay-aksiyonlar"
      >
        <Button
          v-if="durum !== 'INCELENDI'"
          :label="t('anomaliler.incelendi')"
          icon="pi pi-eye"
          outlined
          size="small"
          :loading="islemde"
          data-test="anomali-incelendi"
          @click="emit('incelendi', anomalie)"
        />
        <Button
          v-if="durum !== 'YOK_SAYILDI'"
          :label="t('anomaliler.yokSay')"
          icon="pi pi-eye-slash"
          severity="danger"
          outlined
          size="small"
          :disabled="islemde"
          data-test="anomali-yoksay"
          @click="emit('yoksay', anomalie)"
        />
        <Button
          v-if="durum !== 'ACIK'"
          :label="t('anomaliler.geriAl')"
          icon="pi pi-undo"
          text
          size="small"
          :disabled="islemde"
          data-test="anomali-geri-al"
          @click="emit('geri-al', anomalie)"
        />
        <Button
          :label="t('anomaliler.ertele')"
          icon="pi pi-clock"
          outlined
          size="small"
          :disabled="islemde"
          data-test="anomali-ertele"
          @click="emit('ertele', anomalie)"
        />
        <Button
          :label="t('common.close')"
          text
          size="small"
          class="anomali-detay-kapat"
          @click="emit('update:visible', false)"
        />
      </div>
    </template>
  </Drawer>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatTarihSaat } from '../../utils/format.js'
import { snoozeAktifMi } from '../../utils/anomaliGelenKutusu.js'
import { useMobilEkran } from '../../composables/useMobilEkran.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  anomalie: { type: Object, default: null },
  sorumlular: { type: Array, default: () => [] },
  islemde: { type: Boolean, default: false },
  atamaIslemde: { type: Boolean, default: false }
})

const emit = defineEmits([
  'update:visible', 'kaynak-git', 'incelendi', 'yoksay', 'geri-al', 'sorumlu-sec', 'ertele'
])
const { t } = useI18n()

// Mobilde tam genişlik: `vw` zoom'dan etkilenmediği için 1/zoom ile telafi edilir.
const mobil = useMobilEkran('(max-width: 600px)')
const drawerStil = computed(() => ({
  width: mobil.value ? 'calc(100vw / var(--uyg-olcek))' : '420px'
}))

const durum = computed(() => props.anomalie?.durum || 'ACIK')
const durumSinifi = computed(() => {
  if (durum.value === 'INCELENDI') return 'incelendi'
  if (durum.value === 'YOK_SAYILDI') return 'gizlendi'
  return 'acik'
})
const durumEtiketi = computed(() => {
  if (durum.value === 'INCELENDI') return t('anomaliler.durumIncelendi')
  if (durum.value === 'YOK_SAYILDI') return t('anomaliler.durumYokSayildi')
  return t('anomaliler.durumAcik')
})

const seviyeSinifi = computed(() => (props.anomalie?.seviye || 'DUSUK').toLocaleLowerCase('tr-TR'))
const seviyeEtiketi = computed(() => {
  const anahtarlar = {
    KRITIK: 'anomaliler.seviyeKritik',
    YUKSEK: 'anomaliler.seviyeYuksek',
    ORTA: 'anomaliler.seviyeOrta',
    DUSUK: 'anomaliler.seviyeDusuk'
  }
  const anahtar = anahtarlar[props.anomalie?.seviye]
  return anahtar ? t(anahtar) : (props.anomalie?.seviye || '—')
})

const turEtiketi = computed(() => {
  const anahtarlar = {
    MUKERRER_FATURA: 'anomaliler.turMukerrerFatura',
    MUKERRER_ODEME: 'anomaliler.turMukerrerOdeme',
    YUKSEK_TUTAR: 'anomaliler.turYuksekTutar'
  }
  const anahtar = anahtarlar[props.anomalie?.tur]
  return anahtar ? t(anahtar) : (props.anomalie?.tur || '—')
})

const tarihMetni = computed(() => formatTarihSaat(props.anomalie?.tespitTarihi))
const ertelendi = computed(() => snoozeAktifMi(props.anomalie))
const ertelemeTarihi = computed(() => formatTarihSaat(props.anomalie?.snoozeUntil))

const sorumluSec = (event) => {
  const ham = event?.target?.value
  const sorumluId = ham === '' || ham == null ? null : Number(ham)
  emit('sorumlu-sec', {
    anomalie: props.anomalie,
    sorumluId: Number.isNaN(sorumluId) ? null : sorumluId
  })
}
</script>

<style scoped>
.anomali-detay-baslik {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}
.anomali-detay-eyebrow {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  letter-spacing: 0.02em;
  color: var(--text-muted);
  text-transform: uppercase;
}
.anomali-detay-ad {
  margin: 0;
  font-size: 19px;
  line-height: 1.35;
  letter-spacing: -0.01em;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.anomali-detay-rozetler {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 2px;
}
.anomali-rozet,
.anomali-durum {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 24px;
  padding: 3px 9px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  line-height: 1.2;
  white-space: nowrap;
}
.anomali-rozet-nokta {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: currentColor;
}
.anomali-rozet--yuksek {
  color: var(--danger-on-soft);
  background: var(--danger-soft);
  border-color: var(--danger-border);
}
.anomali-rozet--orta {
  color: var(--warning-on-soft);
  background: var(--warning-soft);
  border-color: var(--warning-border);
}
.anomali-rozet--dusuk {
  color: var(--info-on-soft);
  background: var(--info-soft);
  border-color: var(--info-border);
}
.anomali-durum--acik {
  color: var(--warning-on-soft);
  background: var(--warning-soft);
  border-color: var(--warning-border);
}
.anomali-durum--incelendi {
  color: var(--info-on-soft);
  background: var(--info-soft);
  border-color: var(--info-border);
}
.anomali-durum--gizlendi {
  color: var(--text-secondary);
  background: var(--bg-muted);
}
.anomali-durum--ertelendi {
  color: var(--accent-text);
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.anomali-detay-govde {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.anomali-detay-bolum {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.anomali-detay-bolum-baslik {
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.03em;
}
.anomali-meta {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: 0;
}
.anomali-meta-satir {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: var(--font-lg);
}
.anomali-meta-satir dt {
  color: var(--text-muted);
}
.anomali-meta-satir dd {
  margin: 0;
  color: var(--text-primary);
  text-align: right;
  overflow-wrap: anywhere;
}
.anomali-detay-metin {
  margin: 0;
  font-size: var(--font-lg);
  line-height: 1.6;
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.anomali-detay-metin--muted {
  color: var(--text-muted);
}
.anomali-detay-metin--sebep {
  padding: 10px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-primary);
}
.anomali-sorumlu-sec {
  width: 100%;
  min-height: calc(44px / var(--uyg-olcek));
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font: inherit;
  font-size: var(--font-lg);
}
.anomali-sorumlu-sec:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-sorumlu-sec:disabled {
  opacity: 0.65;
}
.anomali-oneri {
  display: flex;
  gap: 8px;
  margin: 0;
  padding: 10px 12px;
  border: 1px solid var(--info-border);
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--text-primary);
  font-size: var(--font-lg);
  line-height: 1.5;
}
.anomali-oneri i {
  color: var(--info-on-soft);
  margin-top: 2px;
}
.anomali-kaynak-buton {
  align-self: flex-start;
  min-height: 44px;
}
.anomali-detay-aksiyonlar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}
.anomali-detay-aksiyonlar :deep(.p-button) {
  min-height: 44px;
}
.anomali-detay-kapat {
  margin-left: auto;
}
@media (max-width: 600px) {
  .anomali-detay-aksiyonlar {
    display: grid;
    grid-template-columns: 1fr 1fr;
  }
  .anomali-detay-kapat {
    grid-column: 1 / -1;
    margin-left: 0;
  }
}
</style>
