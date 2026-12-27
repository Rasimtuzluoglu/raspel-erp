<template>
  <AppDialog
    :visible="visible"
    :header="$t('sifre.title')"
    modal
    size="xs"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="form-grid">
      <div class="field">
        <label>{{ $t('sifre.mevcut') }}</label>
        <InputText
          v-model="sifreForm.mevcutSifre"
          type="password"
          class="w-full"
        />
      </div>
      <div class="field">
        <label>{{ $t('sifre.yeni') }}</label>
        <InputText
          v-model="sifreForm.yeniSifre"
          type="password"
          class="w-full"
        />
        <div
          v-if="sifreForm.yeniSifre"
          class="sifre-guc"
        >
          <div class="guc-cubuk">
            <div
              class="guc-dolgu"
              :class="gucSinif"
              :style="{ width: gucYuzde + '%' }"
            />
          </div>
          <span
            class="guc-etiket"
            :class="gucSinif"
          >{{ gucEtiket }}</span>
        </div>
      </div>
      <div class="field">
        <label>{{ $t('sifre.yeniTekrar') }}</label>
        <InputText
          v-model="sifreForm.yeniSifreTekrar"
          type="password"
          class="w-full"
        />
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
        :label="$t('sifre.degistir')"
        icon="pi pi-check"
        :loading="sifreDegistiriliyor"
        @click="sifreDegistir"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { kullaniciAPI } from '../api/index.js'

defineProps({
  visible: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:visible'])

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const sifreDegistiriliyor = ref(false)
const sifreForm = ref({ mevcutSifre: '', yeniSifre: '', yeniSifreTekrar: '' })

const gucHesapla = (sifre) => {
  let puan = 0
  if (!sifre) return 0
  if (sifre.length >= 8) puan += 25
  else if (sifre.length >= 5) puan += 15
  if (/[a-z]/.test(sifre) && /[A-Z]/.test(sifre)) puan += 25
  else if (/[a-zA-Z]/.test(sifre)) puan += 10
  if (/\d/.test(sifre)) puan += 25
  if (/[^a-zA-Z0-9]/.test(sifre)) puan += 25
  return Math.min(100, puan)
}

const gucYuzde = computed(() => gucHesapla(sifreForm.value.yeniSifre))

const gucSinif = computed(() => {
  const p = gucYuzde.value
  if (p < 25) return 'zayif'
  if (p < 50) return 'orta'
  if (p < 80) return 'iyi'
  return 'guclu'
})

const gucEtiket = computed(() => {
  const p = gucYuzde.value
  if (!sifreForm.value.yeniSifre) return ''
  if (p < 25) return t('sifre.zayif')
  if (p < 50) return t('sifre.orta')
  if (p < 80) return t('sifre.iyi')
  return t('sifre.guclu')
})

const sifreDegistir = async () => {
  if (!sifreForm.value.yeniSifre || sifreForm.value.yeniSifre.length < 3) {
    toastBildirim.uyari(t('sifre.minUzunluk'))
    return
  }
  if (sifreForm.value.yeniSifre !== sifreForm.value.yeniSifreTekrar) {
    toastBildirim.uyari(t('sifre.eslesmiyor'))
    return
  }
  sifreDegistiriliyor.value = true
  try {
    await kullaniciAPI.sifreDegistir(sifreForm.value)
    toastBildirim.basarili(t('sifre.degistirildi'))
    sifreForm.value = { mevcutSifre: '', yeniSifre: '', yeniSifreTekrar: '' }
    emit('update:visible', false)
  } catch (e) {
    toastBildirim.hata(e.response?.data?.message || t('sifre.degistirilemedi'))
  } finally {
    sifreDegistiriliyor.value = false
  }
}
</script>

<style scoped>
.field {
  margin-bottom: 1rem;
}
.field label {
  display: block;
  font-weight: 500;
  margin-bottom: 0.35rem;
  font-size: var(--font-r-0875);
}
.w-full {
  width: 100%;
}
.sifre-guc {
  margin-top: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.guc-cubuk {
  flex: 1;
  height: 6px;
  background: color-mix(in srgb, var(--slate-400) 15%, transparent);
  border-radius: var(--radius-3);
  overflow: hidden;
}
.guc-dolgu {
  height: 100%;
  border-radius: var(--radius-3);
  transition:
    width 0.3s ease,
    background 0.3s ease;
}
.guc-dolgu.zayif {
  background: var(--red-500);
}
.guc-dolgu.orta {
  background: var(--amber-500);
}
.guc-dolgu.iyi {
  background: var(--accent);
}
.guc-dolgu.guclu {
  background: var(--green-500);
}
.guc-etiket {
  font-size: var(--font-xs);
  font-weight: 600;
  white-space: nowrap;
}
.guc-etiket.zayif {
  color: var(--red-500);
}
.guc-etiket.orta {
  color: var(--amber-500);
}
.guc-etiket.iyi {
  color: var(--accent-text);
}
.guc-etiket.guclu {
  color: var(--green-400);
}
</style>
