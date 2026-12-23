<template>
  <AppDialog
    :visible="visible"
    :header="t('sohbet.dosyaMerkezi')"
    size="lg"
    @update:visible="emit('update:visible', $event)"
  >
    <form
      class="dosya-filtre"
      @submit.prevent="ara(false)"
    >
      <div class="dosya-filtre-satir">
        <div class="dosya-alan dosya-alan--genis">
          <label for="dosya-arama">{{ t('sohbet.aramaMetin') }}</label>
          <InputText
            id="dosya-arama"
            v-model="filtre.q"
            :placeholder="t('sohbet.aramaMetin')"
            maxlength="200"
            class="w-full"
            @keyup.enter="ara(false)"
          />
        </div>
        <div class="dosya-alan">
          <label for="dosya-tur">{{ t('sohbet.dosyaTuru') }}</label>
          <Dropdown
            id="dosya-tur"
            v-model="filtre.tur"
            :options="turSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            @change="ara(false)"
          />
        </div>
        <div class="dosya-alan">
          <label for="dosya-arsiv">{{ t('sohbet.dosyaArsiv') }}</label>
          <Dropdown
            id="dosya-arsiv"
            v-model="filtre.arsiv"
            :options="arsivSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            @change="ara(false)"
          />
        </div>
      </div>
      <div class="dosya-filtre-satir">
        <div class="dosya-alan">
          <label for="dosya-kapsam">{{ t('sohbet.aramaKapsam') }}</label>
          <Dropdown
            id="dosya-kapsam"
            v-model="filtre.kapsam"
            :options="kapsamSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            @change="ara(false)"
          />
        </div>
        <div
          v-if="filtre.kapsam === 'oda'"
          class="dosya-alan"
        >
          <label for="dosya-oda">{{ t('sohbet.dosyaOda') }}</label>
          <Dropdown
            id="dosya-oda"
            v-model="filtre.odaId"
            :options="odaSecenekleri"
            option-label="label"
            option-value="value"
            filter
            class="w-full"
            @change="ara(false)"
          />
        </div>
        <div class="dosya-gonder">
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
      v-if="yukleniyor && !dosyalar.length"
      class="dosya-durum"
      role="status"
      :aria-label="t('common.loading')"
    >
      <i class="pi pi-spin pi-spinner" />
      {{ t('common.loading') }}
    </div>
    <EmptyState
      v-else-if="arandi && !dosyalar.length"
      kompakt
      icon="pi pi-folder-open"
      :message="t('sohbet.dosyaYok')"
    />
    <ul
      v-else-if="dosyalar.length"
      class="dosya-liste"
    >
      <li
        v-for="d in dosyalar"
        :key="d.id"
        class="dosya-kart"
        :class="{ 'dosya-kart--arsiv': d.arsivli }"
      >
        <i
          :class="dosyaIkonu(d.tur, d.mimeTipi)"
          class="dosya-ikon"
          aria-hidden="true"
        />
        <div class="dosya-bilgi">
          <span class="dosya-ad">{{ d.dosyaAdi || t('sohbet.dosya') }}</span>
          <span class="dosya-meta">
            {{ turEtiketi(d.tur) }} · {{ formatBoyut(d.boyut) }} ·
            {{ d.yukleyenKullaniciAd || t('sohbet.bilinmeyen') }} ·
            {{ formatZaman(d.olusturmaTarihi) }} · {{ kanalAdi(d) }}
          </span>
          <span
            v-if="d.arsivli"
            class="dosya-arsiv-etiket"
          >{{ t('sohbet.dosyaArsivli') }}</span>
        </div>
        <div class="dosya-aksiyon">
          <a
            v-if="guvenliDosyaUrl(d.dosyaUrl)"
            :href="guvenliDosyaUrl(d.dosyaUrl)"
            target="_blank"
            rel="noopener noreferrer"
            class="dosya-ac"
            :aria-label="`${t('sohbet.dosyaAc')}: ${d.dosyaAdi || ''}`"
            :title="t('sohbet.dosyaAc')"
          >
            <i
              class="pi pi-external-link"
              aria-hidden="true"
            />
          </a>
          <Button
            icon="pi pi-box"
            class="p-button-text p-button-sm dosya-arsiv-btn"
            :label="d.arsivli ? t('sohbet.dosyaArsivdenCikar') : t('sohbet.dosyaArsivle')"
            :aria-label="d.arsivli ? t('sohbet.dosyaArsivdenCikar') : t('sohbet.dosyaArsivle')"
            :loading="islemdeId === d.id"
            @click="arsivDegistir(d)"
          />
        </div>
      </li>
    </ul>
    <div
      v-if="dahaVar"
      class="dosya-daha"
    >
      <Button
        :label="t('sohbet.dosyaDahaFazla')"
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
import EmptyState from '../EmptyState.vue'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { sohbetEkAPI } from '../../api/index.js'
import { guvenliDosyaUrl, formatBoyut, dosyaIkonu } from './sohbetYardimci.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  odalar: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:visible'])
const { t, locale } = useI18n()
const toastBildirim = useToastBildirim()

const LIMIT = 40
const filtre = ref({ q: '', tur: '', arsiv: 'aktif', kapsam: 'tumu', odaId: null })
const dosyalar = ref([])
const cursor = ref(null)
const dahaVar = ref(false)
const yukleniyor = ref(false)
const arandi = ref(false)
const islemdeId = ref(null)

const turSecenekleri = computed(() => [
  { label: t('sohbet.dosyaTuruTumu'), value: '' },
  { label: t('sohbet.dosyaTuruGorsel'), value: 'GORSEL' },
  { label: t('sohbet.dosyaTuruSesli'), value: 'SESLI' },
  { label: t('sohbet.dosyaTuruPdf'), value: 'PDF' },
  { label: t('sohbet.dosyaTuruBelge'), value: 'BELGE' },
  { label: t('sohbet.dosyaTuruDiger'), value: 'DIGER' }
])

const arsivSecenekleri = computed(() => [
  { label: t('sohbet.dosyaAktif'), value: 'aktif' },
  { label: t('sohbet.dosyaArsivli'), value: 'arsiv' },
  { label: t('sohbet.aramaTumu'), value: 'tumu' }
])

const kapsamSecenekleri = computed(() => [
  { label: t('sohbet.aramaKapsamTumu'), value: 'tumu' },
  { label: t('sohbet.aramaKapsamGenel'), value: 'genel' },
  { label: t('sohbet.dosyaOda'), value: 'oda' }
])

const odaSecenekleri = computed(() => [
  { label: t('sohbet.genelSohbet'), value: null },
  ...props.odalar.map((o) => ({ label: o.ad || `#${o.id}`, value: o.id }))
])

const turEtiketi = (tur) => {
  const t2 = String(tur || '').toUpperCase()
  if (t2 === 'GORSEL') return t('sohbet.dosyaTuruGorsel')
  if (t2 === 'SESLI') return t('sohbet.dosyaTuruSesli')
  if (t2 === 'PDF') return t('sohbet.dosyaTuruPdf')
  if (t2 === 'BELGE') return t('sohbet.dosyaTuruBelge')
  return t('sohbet.dosyaTuruDiger')
}

const kanalAdi = (dosya) => {
  if (dosya?.odaId == null) return t('sohbet.genelKanal')
  const oda = props.odalar.find((o) => Number(o.id) === Number(dosya.odaId))
  return oda?.ad || `#${dosya.odaId}`
}

const parametreler = (devam) => {
  const params = { limit: LIMIT }
  if (filtre.value.q.trim()) params.q = filtre.value.q.trim()
  if (filtre.value.tur) params.tur = filtre.value.tur
  if (filtre.value.arsiv === 'aktif') params.arsivli = false
  else if (filtre.value.arsiv === 'arsiv') params.arsivli = true
  if (filtre.value.kapsam === 'genel') params.genelOnly = true
  else if (filtre.value.kapsam === 'oda') {
    if (filtre.value.odaId == null) params.genelOnly = true
    else params.odaId = filtre.value.odaId
  }
  if (devam && cursor.value != null) params.cursor = cursor.value
  return params
}

const ara = async (devam = false) => {
  if (yukleniyor.value) return
  if (!devam) {
    dosyalar.value = []
    cursor.value = null
    dahaVar.value = false
  }
  yukleniyor.value = true
  try {
    const r = await sohbetEkAPI.dosyalar(parametreler(devam))
    const liste = Array.isArray(r?.data) ? r.data : []
    if (devam) {
      const mevcut = new Set(dosyalar.value.map((x) => x.id))
      dosyalar.value = [...dosyalar.value, ...liste.filter((x) => !mevcut.has(x.id))]
    } else {
      dosyalar.value = liste
    }
    cursor.value = liste.length ? liste[liste.length - 1].id : cursor.value
    dahaVar.value = liste.length >= LIMIT
    arandi.value = true
  } catch {
    if (!devam) dosyalar.value = []
    toastBildirim.hata(t('sohbet.dosyaListesiYuklenemedi'))
  } finally {
    yukleniyor.value = false
  }
}

const arsivDegistir = async (dosya) => {
  if (!dosya?.id || islemdeId.value) return
  islemdeId.value = dosya.id
  try {
    const yeniDurum = !dosya.arsivli
    const r = await sohbetEkAPI.dosyaArsivle(dosya.id, yeniDurum)
    const guncel = r?.data && typeof r.data === 'object' ? r.data : { ...dosya, arsivli: yeniDurum }
    const idx = dosyalar.value.findIndex((x) => x.id === dosya.id)
    if (idx >= 0) dosyalar.value[idx] = { ...dosyalar.value[idx], ...guncel }
    toastBildirim.basarili(
      yeniDurum ? t('sohbet.dosyaArsivlendi') : t('sohbet.dosyaArsivdenCikarildi')
    )
  } catch {
    toastBildirim.hata(t('sohbet.dosyaArsivlenemedi'))
  } finally {
    islemdeId.value = null
  }
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) ara(false)
  },
  { immediate: true }
)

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
.dosya-filtre {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.dosya-filtre-satir {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-4);
}
.dosya-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 140px;
  flex: 1 1 140px;
}
.dosya-alan--genis {
  flex: 2 1 220px;
}
.dosya-alan label {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.dosya-alan .w-full {
  width: 100%;
}
.dosya-gonder {
  display: flex;
  align-items: flex-end;
  flex: 0 0 auto;
}
.dosya-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.dosya-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.dosya-kart {
  display: flex;
  align-items: flex-start;
  gap: var(--space-4);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  min-width: 0;
}
.dosya-kart--arsiv {
  opacity: 0.78;
}
.dosya-ikon {
  font-size: var(--font-xl);
  color: var(--accent-text);
  margin-top: var(--space-1);
  flex-shrink: 0;
}
.dosya-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  flex: 1;
  min-width: 0;
}
.dosya-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.dosya-meta {
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.dosya-arsiv-etiket {
  align-self: flex-start;
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-pill);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
}
.dosya-aksiyon {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-shrink: 0;
  flex-wrap: wrap;
  justify-content: flex-end;
}
.dosya-ac {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  color: var(--accent-text);
  text-decoration: none;
}
.dosya-ac:hover {
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.dosya-ac:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: 1px;
}
.dosya-daha {
  display: flex;
  justify-content: center;
}
@media (max-width: 640px) {
  .dosya-filtre-satir {
    flex-direction: column;
    align-items: stretch;
  }
  .dosya-alan,
  .dosya-alan--genis {
    flex: 1 1 auto;
    min-width: 0;
  }
  .dosya-gonder :deep(.p-button) {
    width: 100%;
  }
  .dosya-kart {
    flex-wrap: wrap;
  }
  .dosya-aksiyon {
    width: 100%;
    justify-content: flex-start;
  }
}
</style>
