<template>
  <AppDialog
    v-model:visible="visible"
    :modal="true"
    size="sm"
  >
    <template #header>
      <div class="dialog-baslik">
        <i class="pi pi-barcode" />
        <span>{{ t('stoklar.ekBarkodlar') }}</span>
      </div>
    </template>

    <div class="barkod-yonetim">
      <p
        v-if="stok?.ad"
        class="barkod-urun-ad"
      >
        {{ stok.ad }}
      </p>

      <form
        class="barkod-ekle-form"
        @submit.prevent="barkodKaydet"
      >
        <div class="form-grup">
          <label for="ek-barkod-input">{{ t('stoklar.barkod') }}</label>
          <InputText
            id="ek-barkod-input"
            ref="barkodInputRef"
            v-model="form.barkod"
            :placeholder="t('stoklar.ekBarkodPlaceholder')"
            class="w-full"
            :class="{ 'p-invalid': hataMesaji }"
            :disabled="ekleniyor"
            autocomplete="off"
          />
        </div>
        <div class="barkod-form-satir">
          <div class="form-grup">
            <label for="ek-barkod-tip">{{ t('stoklar.ekBarkodTipi') }}</label>
            <Select
              id="ek-barkod-tip"
              v-model="form.tip"
              :options="tipSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              :disabled="ekleniyor"
            />
          </div>
          <div class="form-grup">
            <label for="ek-barkod-aciklama">{{ t('stoklar.ekBarkodAciklama') }}</label>
            <InputText
              id="ek-barkod-aciklama"
              v-model="form.aciklama"
              class="w-full"
              :disabled="ekleniyor"
              autocomplete="off"
            />
          </div>
        </div>
        <small
          v-if="hataMesaji"
          class="p-error"
          role="alert"
        >{{ hataMesaji }}</small>
        <Button
          type="submit"
          :label="t('stoklar.ekBarkodEkle')"
          icon="pi pi-plus"
          class="barkod-ekle-btn"
          :loading="ekleniyor"
        />
      </form>

      <div
        v-if="yukleniyor"
        class="barkod-durum"
        role="status"
      >
        <i class="pi pi-spin pi-spinner" />
      </div>
      <div
        v-else-if="yuklemeHatasi"
        class="barkod-durum barkod-hata"
        role="alert"
      >
        {{ t('stoklar.ekBarkodlarYuklenemedi') }}
      </div>
      <p
        v-else-if="!liste.length"
        class="barkod-durum"
      >
        {{ t('stoklar.ekBarkodYok') }}
      </p>
      <ul
        v-else
        class="barkod-liste"
      >
        <li
          v-for="b in liste"
          :key="b.id || b.barkod"
          class="barkod-satir"
        >
          <div class="barkod-bilgi">
            <span class="barkod-deger">{{ b.barkod }}</span>
            <span class="barkod-meta">
              <span class="barkod-tip">{{ tipEtiketi(b.tip) }}</span>
              <template v-if="b.aciklama"> · {{ b.aciklama }}</template>
            </span>
          </div>
          <template v-if="silinecekId === b.id">
            <Button
              :label="t('common.delete')"
              icon="pi pi-check"
              class="p-button-sm p-button-danger"
              :loading="siliniyorId === b.id"
              :aria-label="t('stoklar.ekBarkodSilOnay', { barkod: b.barkod })"
              @click="barkodSil(b)"
            />
            <Button
              :label="t('common.cancel')"
              icon="pi pi-times"
              class="p-button-sm p-button-text"
              :aria-label="t('common.cancel')"
              @click="silinecekId = null"
            />
          </template>
          <Button
            v-else
            icon="pi pi-trash"
            class="p-button-rounded p-button-text p-button-danger barkod-sil-btn"
            :title="t('common.delete')"
            :aria-label="`${t('common.delete')} ${b.barkod}`"
            @click="silinecekId = b.id"
          />
        </li>
      </ul>
    </div>

    <template #footer>
      <Button
        :label="t('stoklar.kapat')"
        icon="pi pi-times"
        class="p-button-text"
        @click="visible = false"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { stokAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'

const { t } = useI18n()
const bildir = useToastBildirim()

const visible = defineModel('visible', { type: Boolean, default: false })
const props = defineProps({
  stok: { type: Object, default: null }
})
const emit = defineEmits(['degisti'])

const liste = ref([])
const yukleniyor = ref(false)
const yuklemeHatasi = ref(false)
const ekleniyor = ref(false)
const hataMesaji = ref('')
const silinecekId = ref(null)
const siliniyorId = ref(null)
const barkodInputRef = ref(null)

const form = ref({ barkod: '', tip: 'PERAKENDE', aciklama: '' })

const tipSecenekleri = computed(() => [
  { value: 'PERAKENDE', label: t('stoklar.tipPerakende') },
  { value: 'TEDARIKCI', label: t('stoklar.tipTedarikci') },
  { value: 'TERAZI', label: t('stoklar.tipTerazi') },
  { value: 'DIGER', label: t('stoklar.tipDiger') }
])
const tipEtiketi = (tip) =>
  tipSecenekleri.value.find((s) => s.value === tip)?.label || tip || '-'

const yukle = async () => {
  const id = props.stok?.id
  if (!id) return
  yukleniyor.value = true
  yuklemeHatasi.value = false
  silinecekId.value = null
  try {
    const r = await stokAPI.barkodlar(id)
    liste.value = unwrapList(r)
  } catch {
    liste.value = []
    yuklemeHatasi.value = true
  } finally {
    yukleniyor.value = false
  }
}

watch(
  () => [visible.value, props.stok?.id],
  async ([acik]) => {
    if (!acik) return
    hataMesaji.value = ''
    form.value = { barkod: '', tip: 'PERAKENDE', aciklama: '' }
    await yukle()
    await nextTick()
    barkodInputRef.value?.$el?.focus?.() || barkodInputRef.value?.focus?.()
  },
  { immediate: true }
)

const barkodKaydet = async () => {
  const kod = form.value.barkod.trim()
  if (!kod) {
    hataMesaji.value = t('stoklar.ekBarkodPlaceholder')
    return
  }
  if (!props.stok?.id) return
  hataMesaji.value = ''
  ekleniyor.value = true
  try {
    const r = await stokAPI.barkodEkle(props.stok.id, {
      barkod: kod,
      tip: form.value.tip || 'PERAKENDE',
      aciklama: form.value.aciklama.trim() || null
    })
    const yeni = r?.data
    if (yeni?.id || yeni?.barkod) liste.value.push(yeni)
    else await yukle()
    bildir.basarili(t('stoklar.ekBarkodEklendi'))
    emit('degisti')
    form.value.barkod = ''
    form.value.aciklama = ''
    await nextTick()
    barkodInputRef.value?.$el?.focus?.() || barkodInputRef.value?.focus?.()
  } catch (err) {
    hataMesaji.value = err?.response?.data?.message || t('stoklar.ekBarkodHata')
  } finally {
    ekleniyor.value = false
  }
}

const barkodSil = async (b) => {
  if (!b?.id) return
  siliniyorId.value = b.id
  try {
    await stokAPI.barkodSil(b.id)
    liste.value = liste.value.filter((x) => x.id !== b.id)
    silinecekId.value = null
    bildir.basarili(t('stoklar.ekBarkodSilindi'))
    emit('degisti')
  } catch (err) {
    bildir.hata(err?.response?.data?.message || t('stoklar.ekBarkodHata'))
  } finally {
    siliniyorId.value = null
  }
}
</script>

<style scoped>
.dialog-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-weight: var(--weight-bold);
  font-size: var(--font-md);
}
.dialog-baslik i {
  color: var(--accent-text);
}
.barkod-yonetim {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.barkod-urun-ad {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.barkod-ekle-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.barkod-form-satir {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: var(--space-3);
}
@media (max-width: 520px) {
  .barkod-form-satir {
    grid-template-columns: minmax(0, 1fr);
  }
}
.barkod-ekle-btn {
  min-height: var(--dokunma-hedef);
  align-self: flex-start;
}
.barkod-durum {
  margin: 0;
  padding: var(--space-4);
  text-align: center;
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.barkod-hata {
  color: var(--danger-text);
}
.barkod-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  max-height: 280px;
  overflow-y: auto;
}
.barkod-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.barkod-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1 1 auto;
}
.barkod-deger {
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.barkod-meta {
  color: var(--text-muted);
  font-size: var(--font-xs);
  overflow-wrap: anywhere;
}
.barkod-tip {
  color: var(--accent-text);
}
.barkod-sil-btn {
  flex: 0 0 auto;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
}
.barkod-satir :deep(.p-button) {
  min-height: var(--dokunma-hedef);
}
</style>
