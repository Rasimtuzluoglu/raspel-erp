<template>
  <div class="saha-fade gorev-not-grid">
    <div class="saha-form-kart">
      <div class="saha-form-baslik">
        <h3><i class="pi pi-check-square saha-baslik-ikon" />{{ t('sahaPortali.gorevEkle') }}</h3>
      </div>
      <div class="saha-form-govde">
        <div class="saha-alan">
          <label for="saha-gorev-baslik">{{ t('sahaPortali.gorevBasligi') }}</label>
          <InputText
            id="saha-gorev-baslik"
            v-model="gorevForm.baslik"
            class="w-full"
          />
        </div>
        <div class="saha-satir-2">
          <div class="saha-alan">
            <label for="saha-gorev-bitis">{{ t('sahaPortali.bitisTarihi') }}</label>
            <AppDatePicker
              id="saha-gorev-bitis"
              v-model="gorevForm.bitisTarihi"
              class="w-full"
            />
          </div>
          <div class="saha-alan">
            <label for="saha-gorev-oncelik">{{ t('sahaPortali.oncelik') }}</label>
            <Dropdown
              v-model="gorevForm.oncelik"
              input-id="saha-gorev-oncelik"
              :options="oncelikSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
            />
          </div>
        </div>
        <div class="saha-alan">
          <label for="saha-gorev-aciklama">{{ t('common.description') }}</label>
          <Textarea
            id="saha-gorev-aciklama"
            v-model="gorevForm.aciklama"
            rows="2"
            class="w-full"
          />
        </div>
        <Button
          :label="t('sahaPortali.gorevKaydet')"
          icon="pi pi-plus"
          class="p-button-primary w-full"
          :loading="gorevGonderiliyor"
          @click="gorevKaydet"
        />
      </div>
    </div>

    <div class="saha-form-kart">
      <div class="saha-form-baslik">
        <h3><i class="pi pi-pen-to-square saha-baslik-ikon" />{{ t('sahaPortali.hizliNot') }}</h3>
      </div>
      <div class="saha-form-govde">
        <div class="saha-alan">
          <label for="saha-not-baslik">{{ t('sahaPortali.notBasligi') }}</label>
          <InputText
            id="saha-not-baslik"
            v-model="notForm.baslik"
            class="w-full"
          />
        </div>
        <div class="saha-alan">
          <label for="saha-not-icerik">{{ t('common.description') }}</label>
          <Textarea
            id="saha-not-icerik"
            v-model="notForm.icerik"
            rows="3"
            class="w-full"
          />
        </div>
        <Button
          :label="t('sahaPortali.notKaydet')"
          icon="pi pi-save"
          class="p-button-primary w-full"
          :loading="notGonderiliyor"
          @click="notKaydet"
        />
      </div>
    </div>

    <div class="saha-form-kart gorev-liste">
      <div class="saha-form-baslik">
        <h3><i class="pi pi-list saha-baslik-ikon" />{{ t('sahaPortali.gorevlerim') }}</h3>
      </div>
      <div v-if="gorevler.length">
        <div
          v-for="g in gorevler"
          :key="g.id"
          class="gorev-satir"
        >
          <Checkbox
            :model-value="g.durum === 'TAMAMLANDI'"
            :binary="true"
            :aria-label="g.baslik"
            @update:model-value="gorevTamamla(g)"
          />
          <span :class="{ tamam: g.durum === 'TAMAMLANDI' }">{{ g.baslik }}</span>
          <small v-if="g.bitisTarihi">{{ formatTarih(g.bitisTarihi) }}</small>
        </div>
      </div>
      <EmptyState
        v-else
        icon="pi pi-check-square"
        :message="t('sahaPortali.gorevYok')"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useToast } from 'primevue/usetoast'
import { ajandaAPI, notAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { formatTarih } from '../utils/format.js'
import EmptyState from './EmptyState.vue'
import AppDatePicker from './form/AppDatePicker.vue'

const { t } = useI18n()
const toast = useToast()
const emit = defineEmits(['not-kaydedildi', 'gorev-sayisi'])

const gorevForm = ref({ baslik: '', bitisTarihi: '', oncelik: 'ORTA', aciklama: '' })
const gorevler = ref([])
const gorevGonderiliyor = ref(false)
const oncelikSecenekleri = computed(() => [
  { label: t('sahaPortali.oncelikDusuk'), value: 'DUSUK' },
  { label: t('sahaPortali.oncelikOrta'), value: 'ORTA' },
  { label: t('sahaPortali.oncelikYuksek'), value: 'YUKSEK' }
])
const notForm = ref({ baslik: '', icerik: '' })
const notGonderiliyor = ref(false)

const gorevleriYukle = async () => {
  try {
    gorevler.value = unwrapList(await ajandaAPI.gorevler())
  } catch { /* yoksay */ }
  // Ust bilesendeki sekme rozeti icin bekleyen gorev sayisini bildir.
  emit('gorev-sayisi', gorevler.value.filter((g) => g?.durum !== 'TAMAMLANDI').length)
}

const gorevKaydet = async () => {
  if (!gorevForm.value.baslik?.trim()) {
    toast.add({ severity: 'warn', summary: t('sahaPortali.eksikBilgi'), detail: t('sahaPortali.gorevBasligiZorunlu'), life: 3000 })
    return
  }
  gorevGonderiliyor.value = true
  try {
    await ajandaAPI.gorevOlustur({
      baslik: gorevForm.value.baslik.trim(),
      bitisTarihi: gorevForm.value.bitisTarihi || null,
      oncelik: gorevForm.value.oncelik,
      aciklama: gorevForm.value.aciklama
    })
    toast.add({ severity: 'success', summary: t('sahaPortali.basarili'), detail: t('sahaPortali.gorevKaydedildi'), life: 3000 })
    gorevForm.value = { baslik: '', bitisTarihi: '', oncelik: 'ORTA', aciklama: '' }
    await gorevleriYukle()
  } catch (err) {
    toast.add({ severity: 'error', summary: t('sahaPortali.hata'), detail: err?.response?.data?.message || err.message, life: 3000 })
  } finally {
    gorevGonderiliyor.value = false
  }
}

const gorevTamamla = async (g) => {
  if (!g?.id) return
  try {
    if (g.durum === 'TAMAMLANDI') {
      await ajandaAPI.gorevGuncelle(g.id, { ...g, durum: 'BEKLIYOR' })
      g.durum = 'BEKLIYOR'
    } else {
      await ajandaAPI.gorevTamamla(g.id)
      g.durum = 'TAMAMLANDI'
    }
    emit('gorev-sayisi', gorevler.value.filter((x) => x?.durum !== 'TAMAMLANDI').length)
  } catch (err) {
    toast.add({ severity: 'error', summary: t('sahaPortali.hata'), detail: err?.response?.data?.message || err.message, life: 3000 })
  }
}

const notKaydet = async () => {
  if (!notForm.value.baslik?.trim() || !notForm.value.icerik?.trim()) {
    toast.add({ severity: 'warn', summary: t('sahaPortali.eksikBilgi'), detail: t('sahaPortali.notZorunlu'), life: 3000 })
    return
  }
  notGonderiliyor.value = true
  try {
    await notAPI.create({ baslik: notForm.value.baslik.trim(), icerik: notForm.value.icerik.trim(), kategori: 'SAHA_NOT' })
    toast.add({ severity: 'success', summary: t('sahaPortali.basarili'), detail: t('sahaPortali.notKaydedildi'), life: 3000 })
    notForm.value = { baslik: '', icerik: '' }
    emit('not-kaydedildi')
  } catch (err) {
    toast.add({ severity: 'error', summary: t('sahaPortali.hata'), detail: err?.response?.data?.message || err.message, life: 3000 })
  } finally {
    notGonderiliyor.value = false
  }
}

onMounted(() => gorevleriYukle())
</script>

<style scoped>
.gorev-not-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(320px, 100%), 1fr));
  gap: 1rem;
  align-items: start;
}
.gorev-liste .gorev-satir {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 44px;
  padding: 8px 4px;
  border-bottom: 1px solid var(--border);
  font-size: var(--font-r-0850);
}
.gorev-liste .gorev-satir:last-child {
  border-bottom: none;
}
.gorev-liste .gorev-satir span {
  flex: 1;
  min-width: 0;
}
.gorev-liste .gorev-satir .tamam {
  text-decoration: line-through;
  color: var(--text-muted);
}
.gorev-liste .gorev-satir small {
  color: var(--text-muted);
  white-space: nowrap;
}
</style>
