<template>
  <AppDialog
    :visible="visible"
    :header="t('sohbet.gelismisArama')"
    size="lg"
    @update:visible="emit('update:visible', $event)"
  >
    <form
      class="arama-form"
      @submit.prevent="ara(false)"
    >
      <div class="arama-satir">
        <div class="arama-alan arama-alan--genis">
          <label for="sohbet-arama-metin">{{ t('sohbet.aramaMetin') }} *</label>
          <InputText
            id="sohbet-arama-metin"
            v-model="filtre.q"
            :placeholder="t('sohbet.aramaMetin')"
            maxlength="200"
            class="w-full"
            @keyup.enter="ara(false)"
          />
        </div>
        <div class="arama-alan">
          <label for="sohbet-arama-kapsam">{{ t('sohbet.aramaKapsam') }}</label>
          <Dropdown
            id="sohbet-arama-kapsam"
            v-model="filtre.kapsam"
            :options="kapsamSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
      </div>
      <div class="arama-satir">
        <div class="arama-alan">
          <label for="sohbet-arama-gonderen">{{ t('sohbet.aramaGonderen') }}</label>
          <Dropdown
            id="sohbet-arama-gonderen"
            v-model="filtre.gonderenId"
            :options="gonderenSecenekleri"
            option-label="label"
            option-value="value"
            filter
            class="w-full"
          />
        </div>
        <div class="arama-alan">
          <label for="sohbet-arama-tur">{{ t('sohbet.aramaTur') }}</label>
          <Dropdown
            id="sohbet-arama-tur"
            v-model="filtre.tur"
            :options="turSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div class="arama-alan">
          <label for="sohbet-arama-icnot">{{ t('sohbet.aramaIcNot') }}</label>
          <Dropdown
            id="sohbet-arama-icnot"
            v-model="filtre.icNot"
            :options="icNotSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
      </div>
      <div class="arama-satir">
        <div class="arama-alan">
          <label for="sohbet-arama-baslangic">{{ t('sohbet.aramaBaslangic') }}</label>
          <AppDatePicker
            id="sohbet-arama-baslangic"
            v-model="filtre.baslangic"
            class="w-full"
          />
        </div>
        <div class="arama-alan">
          <label for="sohbet-arama-bitis">{{ t('sohbet.aramaBitis') }}</label>
          <AppDatePicker
            id="sohbet-arama-bitis"
            v-model="filtre.bitis"
            class="w-full"
          />
        </div>
        <div class="arama-gonder">
          <Button
            type="submit"
            icon="pi pi-search"
            :label="t('sohbet.arama')"
            :loading="yukleniyor"
          />
        </div>
      </div>
    </form>

    <div
      v-if="yukleniyor && !sonuclar.length"
      class="arama-durum"
      role="status"
      :aria-label="t('common.loading')"
    >
      <i class="pi pi-spin pi-spinner" />
      {{ t('common.loading') }}
    </div>
    <EmptyState
      v-else-if="arandi && !sonuclar.length"
      kompakt
      icon="pi pi-search"
      :message="t('sohbet.aramaSonucYok')"
    />
    <ul
      v-else-if="sonuclar.length"
      class="arama-sonuclar"
      :aria-label="t('sohbet.aramaSonuclari')"
    >
      <li
        v-for="s in sonuclar"
        :key="s.id"
      >
        <button
          type="button"
          class="arama-sonuc"
          :aria-label="`${t('sohbet.aramaSonucuAc')}: ${s.mesaj || s.dosyaUrl || ''}`"
          @click="sonucSec(s)"
        >
          <span class="arama-sonuc-ust">
            <span class="arama-kanal">
              <i
                :class="s.odaId ? 'pi pi-hashtag' : 'pi pi-users'"
                aria-hidden="true"
              />
              {{ s.odaId ? (s.odaAd || `#${s.odaId}`) : t('sohbet.genelSohbet') }}
            </span>
            <span class="arama-gonderen">{{ s.kullaniciAd || t('sohbet.bilinmeyen') }}</span>
            <span class="arama-zaman">{{ formatZaman(s.olusturmaTarihi) }}</span>
          </span>
          <span class="arama-ozet">
            <i
              v-if="s.tur === 'SESLI'"
              class="pi pi-microphone"
              aria-hidden="true"
            />
            <i
              v-else-if="s.dosyaUrl"
              class="pi pi-paperclip"
              aria-hidden="true"
            />
            {{ s.mesaj || s.dosyaUrl || t('sohbet.dosya') }}
          </span>
          <span
            v-if="s.icNot"
            class="arama-etiket arama-etiket--ic"
          >
            <i
              class="pi pi-lock"
              aria-hidden="true"
            /> {{ t('sohbet.icNot') }}
          </span>
        </button>
      </li>
    </ul>
    <div
      v-if="dahaVar"
      class="arama-daha"
    >
      <Button
        :label="t('sohbet.aramaDahaFazla')"
        icon="pi pi-angle-down"
        class="p-button-sm p-button-text"
        :loading="yukleniyor"
        @click="ara(true)"
      />
    </div>
  </AppDialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import AppDatePicker from '../form/AppDatePicker.vue'
import EmptyState from '../EmptyState.vue'
import { sohbetEkAPI } from '../../api/index.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  odaId: { type: [Number, String], default: null },
  kullanicilar: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:visible', 'sec', 'hata'])
const { t, locale } = useI18n()

const LIMIT = 30
const filtre = ref({
  q: '',
  kapsam: 'genel',
  gonderenId: null,
  baslangic: '',
  bitis: '',
  tur: '',
  icNot: ''
})
const sonuclar = ref([])
const cursor = ref(null)
const dahaVar = ref(false)
const yukleniyor = ref(false)
const arandi = ref(false)

const kapsamSecenekleri = computed(() => {
  const secenekler = []
  if (props.odaId != null) {
    secenekler.push({ label: t('sohbet.aramaKapsamKanal'), value: 'kanal' })
  }
  secenekler.push({ label: t('sohbet.aramaKapsamGenel'), value: 'genel' })
  secenekler.push({ label: t('sohbet.aramaKapsamTumu'), value: 'tumu' })
  return secenekler
})

const gonderenSecenekleri = computed(() => [
  { label: t('sohbet.aramaTumu'), value: null },
  ...props.kullanicilar.map((k) => ({
    label: k.displayName || k.ad || k.username || `#${k.id}`,
    value: k.id
  }))
])

const turSecenekleri = computed(() => [
  { label: t('sohbet.aramaTumu'), value: '' },
  { label: t('sohbet.aramaTurMetin'), value: 'METIN' },
  { label: t('sohbet.aramaTurSesli'), value: 'SESLI' }
])

const icNotSecenekleri = computed(() => [
  { label: t('sohbet.aramaIcNotHepsi'), value: '' },
  { label: t('sohbet.icNot'), value: 'ic' },
  { label: t('sohbet.aramaIcNotHaric'), value: 'haric' }
])

const varsayilanKapsam = () => {
  if (props.odaId != null) return 'kanal'
  return 'genel'
}

watch(
  () => props.visible,
  (acik) => {
    if (!acik) return
    filtre.value.kapsam = varsayilanKapsam()
    sonuclar.value = []
    cursor.value = null
    dahaVar.value = false
    arandi.value = false
  },
  { immediate: true }
)

const parametreler = (devam) => {
  const params = { q: filtre.value.q.trim(), limit: LIMIT }
  if (filtre.value.kapsam === 'kanal' && props.odaId != null) params.odaId = props.odaId
  else if (filtre.value.kapsam === 'genel') params.genelOnly = true
  if (filtre.value.gonderenId != null) params.gonderenId = filtre.value.gonderenId
  if (filtre.value.baslangic) params.baslangic = filtre.value.baslangic
  if (filtre.value.bitis) params.bitis = filtre.value.bitis
  if (filtre.value.tur) params.tur = filtre.value.tur
  if (filtre.value.icNot === 'ic') params.icNot = true
  else if (filtre.value.icNot === 'haric') params.icNot = false
  if (devam && cursor.value != null) params.cursor = cursor.value
  return params
}

const ara = async (devam = false) => {
  if (!filtre.value.q.trim()) {
    emit('hata', t('sohbet.aramaMetinZorunlu'))
    return
  }
  if (yukleniyor.value) return
  if (!devam) {
    sonuclar.value = []
    cursor.value = null
    dahaVar.value = false
  }
  yukleniyor.value = true
  try {
    const r = await sohbetEkAPI.ara(parametreler(devam))
    const liste = Array.isArray(r?.data) ? r.data : []
    if (devam) {
      const mevcut = new Set(sonuclar.value.map((x) => x.id))
      sonuclar.value = [...sonuclar.value, ...liste.filter((x) => !mevcut.has(x.id))]
    } else {
      sonuclar.value = liste
    }
    cursor.value = liste.length ? liste[liste.length - 1].id : cursor.value
    dahaVar.value = liste.length >= LIMIT
    arandi.value = true
  } catch {
    if (!devam) sonuclar.value = []
    emit('hata', t('sohbet.aramaYapilamadi'))
  } finally {
    yukleniyor.value = false
  }
}

const sonucSec = (sonuc) => {
  emit('sec', sonuc)
  emit('update:visible', false)
}

const formatZaman = (deger) => {
  if (!deger) return ''
  const d = new Date(deger)
  if (Number.isNaN(d.getTime())) return ''
  return d.toLocaleString(locale.value === 'en' ? 'en-GB' : 'tr-TR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}
</script>

<style scoped>
.arama-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.arama-satir {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-4);
}
.arama-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 140px;
  flex: 1 1 140px;
}
.arama-alan--genis {
  flex: 2 1 220px;
}
.arama-alan label {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.arama-alan .w-full {
  width: 100%;
}
.arama-tarih {
  width: 100%;
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--text-primary);
  font-family: inherit;
  font-size: var(--font-md);
  color-scheme: inherit;
}
.arama-tarih:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 1px;
}
.arama-gonder {
  display: flex;
  align-items: flex-end;
  flex: 0 0 auto;
}
.arama-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.arama-sonuclar {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.arama-sonuc {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  text-align: left;
  padding: var(--space-3) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--text-primary);
  font-family: inherit;
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-out),
    border-color var(--dur-fast) var(--ease-out);
}
.arama-sonuc:hover {
  background: var(--bg-primary);
  border-color: var(--accent-border);
}
.arama-sonuc:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 1px;
}
.arama-sonuc-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.arama-kanal {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
}
.arama-gonderen {
  color: var(--text-secondary);
  font-weight: var(--weight-medium);
}
.arama-zaman {
  margin-left: auto;
}
.arama-ozet {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  font-size: var(--font-md);
  overflow-wrap: anywhere;
}
.arama-etiket {
  align-self: flex-start;
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-3);
  border-radius: var(--radius-pill);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
}
.arama-etiket--ic {
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  border: 1px solid var(--warning-border);
}
.arama-daha {
  display: flex;
  justify-content: center;
}
@media (max-width: 560px) {
  .arama-satir {
    flex-direction: column;
    align-items: stretch;
  }
  .arama-alan,
  .arama-alan--genis {
    flex: 1 1 auto;
    min-width: 0;
  }
  .arama-gonder :deep(.p-button) {
    width: 100%;
  }
}
</style>
