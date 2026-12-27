<template>
  <Card class="ayar-kart">
    <template #title>
      <h3 class="baslik-ic">
        <i
          class="pi pi-print"
          aria-hidden="true"
        />{{ t('hesapAyarlari.fisYazdirmaAyarlari') }}
      </h3>
    </template>
    <template #content>
      <p class="fis-aciklama">
        {{ t('hesapAyarlari.fisAciklama') }}
      </p>
      <SkeletonLoader
        v-if="fisYukleniyor && !fisYuklendi"
        :count="3"
        height="40px"
      />
      <template v-else>
        <div class="fis-ayar-satir">
          <label for="fis-alt-notu">{{ t('hesapAyarlari.fisAltNotu') }}</label>
          <InputText
            id="fis-alt-notu"
            v-model="fisAltNotu"
            :placeholder="t('hesapAyarlari.fisAltiMesajPlaceholder')"
            class="w-full"
          />
        </div>
        <div class="fis-ayar-satir">
          <label>{{ t('hesapAyarlari.fisteFiyatGoster') }}</label>
          <AppSegment
            v-model="fisFiyatli"
            :options="fisSecenekleri"
            boyut="md"
            allow-empty
            :aria-etiketi="t('hesapAyarlari.fisteFiyatGoster')"
          />
        </div>
        <div class="fis-ayar-satir">
          <label>{{ t('hesapAyarlari.fisGenisligi') }}</label>
          <AppSegment
            v-model="fisGenislik"
            :options="fisGenislikSecenekleri"
            boyut="md"
            allow-empty
            :aria-etiketi="t('hesapAyarlari.fisGenisligi')"
          />
        </div>
      </template>
      <div
        v-if="fisYuklemeHata"
        class="fis-hata"
        role="alert"
        data-test="fis-yukleme-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ fisYuklemeHata }}</span>
        <Button
          :label="t('common.retry')"
          icon="pi pi-refresh"
          size="small"
          text
          @click="fisAyarlariYukle(true)"
        />
      </div>
      <div
        v-else-if="fisKayitHata"
        class="fis-hata"
        role="alert"
        data-test="fis-kayit-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ fisKayitHata }}</span>
        <Button
          :label="t('common.retry')"
          icon="pi pi-refresh"
          size="small"
          text
          @click="fisAyarlariKaydet"
        />
      </div>
      <p
        v-else
        class="fis-durum"
        role="status"
        aria-live="polite"
        data-test="fis-durum"
      >
        <template v-if="fisKaydediliyor">
          {{ t('hesapAyarlari.fisOtomatikKaydediliyor') }}
        </template>
        <template v-else-if="fisKaydedildi">
          {{ t('hesapAyarlari.fisOtomatikKaydedildi') }}
        </template>
        <template v-else>
          {{ t('hesapAyarlari.fisOtomatikKayitNotu') }}
        </template>
      </p>
    </template>
  </Card>
</template>

<script setup>
import { ref, watch, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import AppSegment from './AppSegment.vue'
import SkeletonLoader from './SkeletonLoader.vue'
import { useAuthStore } from '../stores/authStore.js'
import { sirketAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'

const { t } = useI18n()
const authStore = useAuthStore()
const toastBildirim = useToastBildirim()

// Fiş yazdırma ayarları (sunucuda saklanır; localStorage hızlı önbellek)
const fisAltNotu = ref(localStorage.getItem('raspel_fis_notu') || t('hesapAyarlari.fisVarsayilanNot'))
const fisFiyatli = ref(localStorage.getItem('raspel_fis_fiyatli') !== 'false')
const fisGenislik = ref(localStorage.getItem('raspel_fis_genislik') || '80')
const fisSecenekleri = [
  { label: t('hesapAyarlari.fiyatli'), value: true },
  { label: t('hesapAyarlari.fiyatsiz'), value: false }
]
const fisGenislikSecenekleri = [
  { label: '80mm', value: '80' },
  { label: '58mm', value: '58' }
]

const fisYukleniyor = ref(false)
const fisYuklendi = ref(false)
const fisYuklemeHata = ref('')
const fisKaydediliyor = ref(false)
const fisKaydedildi = ref(false)
const fisKayitHata = ref('')
let kayitZamanlayici = null

const anlikAyarlar = () => ({
  fisAltNotu: fisAltNotu.value || '',
  fisFiyatli: fisFiyatli.value,
  fisGenislik: fisGenislik.value
})
const ayarlariJsonla = (ayarlar) => JSON.stringify({
  fisAltNotu: ayarlar.fisAltNotu || '',
  fisFiyatli: ayarlar.fisFiyatli,
  fisGenislik: String(ayarlar.fisGenislik)
})
// Sunucudan yüklenen değerler "kirli" sayılmasın diye karşılaştırma tabanı.
const fisBaseline = ref(ayarlariJsonla(anlikAyarlar()))

const yerelOnbellekYaz = (ayarlar) => {
  try {
    localStorage.setItem('raspel_fis_notu', ayarlar.fisAltNotu)
    localStorage.setItem('raspel_fis_fiyatli', String(ayarlar.fisFiyatli))
    localStorage.setItem('raspel_fis_genislik', String(ayarlar.fisGenislik))
  } catch {
    /* depolama kapalı olabilir */
  }
}

const fisAyarlariYukle = async (zorla = false) => {
  if (fisYukleniyor.value) return
  if (fisYuklendi.value && !zorla) return
  const sirketId = authStore?.sirketId
  if (!sirketId) {
    fisYuklendi.value = true
    return
  }
  fisYukleniyor.value = true
  fisYuklemeHata.value = ''
  try {
    const res = await sirketAPI.getPosFisAyarlari(sirketId)
    if (res.data?.ayarlar) {
      const a = JSON.parse(res.data.ayarlar)
      if (a.fisAltNotu != null) fisAltNotu.value = a.fisAltNotu
      if (a.fisFiyatli != null) fisFiyatli.value = a.fisFiyatli
      if (a.fisGenislik != null) fisGenislik.value = String(a.fisGenislik)
      const ayarlar = anlikAyarlar()
      yerelOnbellekYaz(ayarlar)
      fisBaseline.value = ayarlariJsonla(ayarlar)
    }
    fisYuklendi.value = true
  } catch (err) {
    fisYuklemeHata.value = err?.response?.data?.message || t('hesapAyarlari.fisAyarlariYuklenemedi')
  } finally {
    fisYukleniyor.value = false
  }
}

const fisAyarlariKaydet = async () => {
  if (fisKaydediliyor.value) return
  const ayarlar = anlikAyarlar()
  const json = ayarlariJsonla(ayarlar)
  yerelOnbellekYaz(ayarlar)
  const sirketId = authStore?.sirketId
  if (!sirketId) {
    fisBaseline.value = json
    fisKaydedildi.value = true
    return
  }
  fisKaydediliyor.value = true
  fisKayitHata.value = ''
  try {
    await sirketAPI.savePosFisAyarlari(sirketId, json)
    fisBaseline.value = json
    fisKaydedildi.value = true
  } catch (err) {
    const mesaj = err?.response?.data?.message || t('hesapAyarlari.fisKaydetmeHatasi')
    fisKayitHata.value = mesaj
    fisKaydedildi.value = false
    toastBildirim.hata(mesaj)
  } finally {
    fisKaydediliyor.value = false
  }
}

const fisKayitZamanla = () => {
  fisKaydedildi.value = false
  fisKayitHata.value = ''
  if (kayitZamanlayici) clearTimeout(kayitZamanlayici)
  kayitZamanlayici = setTimeout(() => {
    kayitZamanlayici = null
    fisAyarlariKaydet()
  }, 400)
}

watch([fisAltNotu, fisFiyatli, fisGenislik], () => {
  const ayarlar = anlikAyarlar()
  if (ayarlariJsonla(ayarlar) === fisBaseline.value) return
  yerelOnbellekYaz(ayarlar)
  fisKayitZamanla()
})

const fisAyariDinleyici = (e) => {
  if (e.key === 'raspel_fis_fiyatli' && e.newValue !== null) {
    fisFiyatli.value = e.newValue !== 'false'
  } else if (e.key === 'raspel_fis_notu' && e.newValue !== null) {
    fisAltNotu.value = e.newValue
  } else if (e.key === 'raspel_fis_genislik' && e.newValue !== null) {
    fisGenislik.value = e.newValue
  }
}
onMounted(() => {
  window.addEventListener('storage', fisAyariDinleyici)
  fisAyarlariYukle()
})
onUnmounted(() => {
  window.removeEventListener('storage', fisAyariDinleyici)
  if (kayitZamanlayici) clearTimeout(kayitZamanlayici)
})
</script>

<style scoped>
/* Kart yuzey/kart basligi duzeni Hesap Ayarlari'ndaki ortak .ayar-kart
   kurallarindan gelir (ayni DOM'da ust bilesen tarafindan saglanir). */
.baslik-ic {
  display: inline-flex;
  align-items: center;
  margin: 0;
  color: inherit;
  font: inherit;
}
.baslik-ic i {
  margin-right: var(--space-3);
}
.fis-aciklama {
  color: var(--text-secondary);
  margin: 0 0 var(--space-3);
  max-width: 68ch;
  font-size: var(--font-md);
  line-height: 1.5;
}
.fis-ayar-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin-bottom: var(--space-6);
}
/* Fis segmentleri: AppSegment genel gorunumunu degistirmeden yalniz bu
   kartta seceneklere yatay dolgu + ayirici ekle; aksi halde etiketler
   birbirine yapisiyor ("FiyatliFiyatsiz"). */
.fis-ayar-satir :deep(.app-segment) {
  display: flex;
  align-items: stretch;
  gap: 0;
}
.fis-ayar-satir :deep(.app-segment .p-togglebutton) {
  min-width: calc(var(--dokunma-hedef) * 2);
  padding: var(--space-2) var(--space-5);
  border-left: 1px solid var(--border) !important;
}
.fis-ayar-satir :deep(.app-segment .p-togglebutton:first-child) {
  border-left: none !important;
}
.fis-ayar-satir :deep(.app-segment .p-togglebutton-content) {
  justify-content: center;
  gap: 0;
}
.fis-ayar-satir:last-of-type {
  margin-bottom: var(--space-4);
}
.fis-ayar-satir label {
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.fis-durum {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-md);
}
.fis-hata {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-md);
}
.fis-hata i {
  color: var(--danger-text);
}
</style>
