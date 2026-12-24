<template>
  <div class="onay-panel">
    <div class="onay-panel-baslik">
      <h3>{{ t('arsiv.onay_listeBaslik') }}</h3>
      <Button
        icon="pi pi-refresh"
        text
        size="small"
        :aria-label="t('arsiv.yenile')"
        :title="t('arsiv.yenile')"
        :loading="yukleniyor"
        @click="yukle"
      />
    </div>

    <div
      v-if="yukleniyor && !liste.length"
      class="onay-iskelet"
      role="status"
    >
      <i
        class="pi pi-spin pi-spinner"
        aria-hidden="true"
      /> {{ t('arsiv.yukleniyor') }}
    </div>

    <p
      v-else-if="!liste.length"
      class="onay-bos"
    >
      {{ t('arsiv.onay_listeYok') }}
    </p>

    <ul
      v-else
      class="onay-kartlar"
    >
      <li
        v-for="o in liste"
        :key="o.onayId"
        class="onay-kart"
      >
        <div class="onay-sol">
          <button
            type="button"
            class="onay-belge-link"
            @click="emit('belge-ac', o.belgeId)"
          >
            <i
              class="pi pi-file"
              aria-hidden="true"
            />
            {{ o.dosyaAdi }}
          </button>
          <div class="onay-meta">
            <span v-if="o.arsivNo">{{ o.arsivNo }}</span>
            <Tag
              v-if="o.tur"
              severity="secondary"
              :value="t(`arsiv.tur_${o.tur}`)"
            />
            <Tag
              severity="warning"
              :value="t('arsiv.onay_adim', { no: o.adimNo, toplam: o.toplamAdim })"
            />
          </div>
          <div class="onay-meta">
            <span v-if="o.talepEdenAd">{{ t('arsiv.onay_talepEden') }}: {{ o.talepEdenAd }}</span>
            <span v-if="o.talepTarihi">{{ t('arsiv.onay_talepTarihi') }}: {{ formatTarihSaat(o.talepTarihi) }}</span>
            <span v-if="o.benimAdimim">{{ o.benimAdimim }}</span>
          </div>
        </div>
        <div class="onay-aksiyonlar">
          <Button
            :label="t('arsiv.onay_onayla')"
            icon="pi pi-check"
            severity="success"
            size="small"
            :loading="islemdeId === o.onayId"
            @click="onayla(o)"
          />
          <Button
            :label="t('arsiv.onay_reddet')"
            icon="pi pi-times"
            severity="danger"
            outlined
            size="small"
            :loading="islemdeId === o.onayId"
            @click="redAc(o)"
          />
        </div>
      </li>
    </ul>

    <AppDialog
      v-model:visible="redDialog"
      :header="t('arsiv.onay_redBaslik')"
      modal
      size="sm"
    >
      <p class="red-aciklama">
        {{ t('arsiv.onay_redAciklama') }}
      </p>
      <div class="form-alan">
        <label for="panel-red-gerekce">{{ t('arsiv.onay_redGerekce') }}</label>
        <Textarea
          id="panel-red-gerekce"
          v-model="redGerekce"
          rows="3"
          auto-resize
          :placeholder="t('arsiv.onay_redGerekcePlaceholder')"
          class="w-full"
        />
        <small
          v-if="redHata"
          class="alan-hata"
          role="alert"
        >{{ redHata }}</small>
      </div>
      <template #footer>
        <Button
          :label="t('arsiv.iptal')"
          icon="pi pi-times"
          text
          @click="redDialog = false"
        />
        <Button
          :label="t('arsiv.onay_reddet')"
          icon="pi pi-times"
          severity="danger"
          :loading="reddediliyor"
          @click="redGonder"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useConfirm } from 'primevue/useconfirm'
import AppDialog from '../AppDialog.vue'
import { arsivAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'

const emit = defineEmits(['belge-ac', 'yenilendi'])
const { t } = useI18n()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()

const liste = ref([])
const yukleniyor = ref(false)
const islemdeId = ref(null)
const redDialog = ref(false)
const redHedef = ref(null)
const redGerekce = ref('')
const redHata = ref('')
const reddediliyor = ref(false)

const yukle = async () => {
  yukleniyor.value = true
  try {
    const yanit = await arsivAPI.onaylar()
    const veri = yanit?.data
    liste.value = Array.isArray(veri) ? veri : veri?.content || []
  } catch {
    liste.value = []
    toastBildirim.hata(t('arsiv.onay_listeYuklenemedi'))
  } finally {
    yukleniyor.value = false
  }
}

const onayla = (onay) => {
  confirm.require({
    message: t('arsiv.onay_onaylaOnay'),
    header: t('arsiv.onay_onaylaBaslik'),
    icon: 'pi pi-check-circle',
    acceptLabel: t('arsiv.onay_onayla'),
    rejectLabel: t('arsiv.vazgec'),
    accept: async () => {
      islemdeId.value = onay.onayId
      try {
        await arsivAPI.onayla(onay.onayId, '')
        toastBildirim.basarili(t('arsiv.onay_onaylandiBildir'))
        emit('yenilendi')
        await yukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('arsiv.onay_islemHatasi'))
      } finally {
        islemdeId.value = null
      }
    },
    reject: () => {}
  })
}

const redAc = (onay) => {
  redHedef.value = onay
  redGerekce.value = ''
  redHata.value = ''
  redDialog.value = true
}

const redGonder = async () => {
  if (!redHedef.value || reddediliyor.value) return
  if (String(redGerekce.value || '').trim().length < 3) {
    redHata.value = t('arsiv.onay_redGerekceZorunlu')
    return
  }
  reddediliyor.value = true
  redHata.value = ''
  islemdeId.value = redHedef.value.onayId
  try {
    await arsivAPI.reddet(redHedef.value.onayId, redGerekce.value.trim())
    redDialog.value = false
    toastBildirim.basarili(t('arsiv.onay_reddedildiBildir'))
    emit('yenilendi')
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.onay_islemHatasi'))
  } finally {
    reddediliyor.value = false
    islemdeId.value = null
  }
}

onMounted(yukle)

defineExpose({ yukle, onayla, redAc, redGonder, liste, redGerekce })
</script>

<style scoped>
.onay-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.onay-panel-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.onay-panel-baslik h3 {
  margin: 0;
  font-size: var(--font-xl);
}
.onay-iskelet,
.onay-bos {
  padding: var(--space-8);
  text-align: center;
  color: var(--text-muted);
  border: 1px dashed var(--border);
  border-radius: var(--radius-lg);
}
.onay-kartlar {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.onay-kart {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.onay-sol {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1;
}
.onay-belge-link {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  border: none;
  background: transparent;
  padding: 0;
  color: var(--accent-text, var(--accent));
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  text-align: left;
  cursor: pointer;
}
.onay-belge-link:hover {
  text-decoration: underline;
}
.onay-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.onay-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.red-aciklama {
  margin: 0 0 var(--space-3);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.form-alan label {
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.alan-hata {
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.w-full {
  width: 100%;
}
@media (max-width: 640px) {
  .onay-kart {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
