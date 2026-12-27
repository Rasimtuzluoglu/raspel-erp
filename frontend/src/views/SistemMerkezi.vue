<template>
  <div class="sm-sayfa">
    <PageHeader
      :title="t('sistem.title')"
      :subtitle="t('sistem.subtitle')"
      icon="pi pi-shield"
    />

    <div
      class="sm-sekmeler"
      role="tablist"
      :aria-label="t('sistem.sekmelerAria')"
    >
      <button
        v-for="sekme in sekmeler"
        :id="`sm-tab-${sekme.id}`"
        :key="sekme.id"
        type="button"
        role="tab"
        class="sm-sekme"
        :class="{ 'sm-sekme--aktif': aktifSekme === sekme.id }"
        :aria-selected="aktifSekme === sekme.id ? 'true' : 'false'"
        :aria-controls="`sm-panel-${sekme.id}`"
        :tabindex="aktifSekme === sekme.id ? 0 : -1"
        :data-test="`sm-tab-${sekme.id}`"
        @click="sekmeSec(sekme.id)"
        @keydown.right.prevent="sekmeKaydir(1)"
        @keydown.left.prevent="sekmeKaydir(-1)"
      >
        <i
          :class="sekme.icon"
          aria-hidden="true"
        />
        <span>{{ sekme.label }}</span>
      </button>
    </div>

    <section
      :id="`sm-panel-${aktifSekme}`"
      class="sm-panel"
      role="tabpanel"
      :aria-labelledby="`sm-tab-${aktifSekme}`"
    >
      <DenetimSekmesi
        v-if="aktifSekme === 'denetim'"
        :baslangic-izi="odakIzi"
        :baslangic-kayit="odakKayit"
      />
      <DegisiklikSekmesi
        v-else-if="aktifSekme === 'degisiklikler'"
        @iz-ac="izAc"
        @kayit-ac="kayitAc"
      />
      <OturumlarSekmesi v-else-if="aktifSekme === 'oturumlar'" />
      <CihazlarSekmesi v-else-if="aktifSekme === 'cihazlar'" />
      <IpGecmisiSekmesi
        v-else-if="aktifSekme === 'ipGecmisi'"
        @iz-ac="izAc"
      />
      <YetkiSimulasyonuSekmesi v-else-if="aktifSekme === 'yetkiSimulasyonu'" />
      <IslemOnaylariSekmesi v-else-if="aktifSekme === 'islemOnaylari'" />
      <SupheliIslemlerSekmesi
        v-else-if="aktifSekme === 'supheli'"
        @iz-ac="izAc"
      />
      <SaglikSekmesi v-else-if="aktifSekme === 'saglik'" />
      <HataMerkeziSekmesi
        v-else-if="aktifSekme === 'hataMerkezi'"
        @iz-ac="izAc"
      />
      <YedeklemeSekmesi v-else-if="aktifSekme === 'yedekleme'" />
      <GuncellemelerSekmesi v-else-if="aktifSekme === 'guncellemeler'" />
    </section>
  </div>
</template>

<script setup>
import { computed, defineAsyncComponent, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import '../components/sistem/sistem.css'

// Sekme panelleri v-else-if ile tek tek render edilir; her biri yalnizca
// acildiginda yuklenir. Boylece /sistem chunk'i tum sekmeleri tasimaz.
const DenetimSekmesi = defineAsyncComponent(() => import('../components/sistem/DenetimSekmesi.vue'))
const DegisiklikSekmesi = defineAsyncComponent(() => import('../components/sistem/DegisiklikSekmesi.vue'))
const OturumlarSekmesi = defineAsyncComponent(() => import('../components/sistem/OturumlarSekmesi.vue'))
const CihazlarSekmesi = defineAsyncComponent(() => import('../components/sistem/CihazlarSekmesi.vue'))
const IpGecmisiSekmesi = defineAsyncComponent(() => import('../components/sistem/IpGecmisiSekmesi.vue'))
const YetkiSimulasyonuSekmesi = defineAsyncComponent(() => import('../components/sistem/YetkiSimulasyonuSekmesi.vue'))
const IslemOnaylariSekmesi = defineAsyncComponent(() => import('../components/sistem/IslemOnaylariSekmesi.vue'))
const SupheliIslemlerSekmesi = defineAsyncComponent(() => import('../components/sistem/SupheliIslemlerSekmesi.vue'))
const SaglikSekmesi = defineAsyncComponent(() => import('../components/sistem/SaglikSekmesi.vue'))
const HataMerkeziSekmesi = defineAsyncComponent(() => import('../components/sistem/HataMerkeziSekmesi.vue'))
const YedeklemeSekmesi = defineAsyncComponent(() => import('../components/sistem/YedeklemeSekmesi.vue'))
const GuncellemelerSekmesi = defineAsyncComponent(() => import('../components/sistem/GuncellemelerSekmesi.vue'))

const props = defineProps({
  initialTab: { type: String, default: '' }
})

const { t } = useI18n()

const SEKME_IDLERI = [
  'denetim',
  'degisiklikler',
  'oturumlar',
  'cihazlar',
  'ipGecmisi',
  'yetkiSimulasyonu',
  'islemOnaylari',
  'supheli',
  'saglik',
  'hataMerkezi',
  'yedekleme',
  'guncellemeler'
]

const SEKME_IKONLARI = {
  denetim: 'pi pi-shield',
  degisiklikler: 'pi pi-history',
  oturumlar: 'pi pi-users',
  cihazlar: 'pi pi-mobile',
  ipGecmisi: 'pi pi-globe',
  yetkiSimulasyonu: 'pi pi-key',
  islemOnaylari: 'pi pi-check-square',
  supheli: 'pi pi-exclamation-triangle',
  saglik: 'pi pi-heart',
  hataMerkezi: 'pi pi-bug',
  yedekleme: 'pi pi-save',
  guncellemeler: 'pi pi-upload'
}

const sekmeler = computed(() =>
  SEKME_IDLERI.map((id) => ({
    id,
    icon: SEKME_IKONLARI[id] || 'pi pi-circle',
    label: t(`sistem.tabs.${id}`)
  }))
)

let route = null
let router = null
try {
  route = useRoute()
  router = useRouter()
} catch {
  /* router olmadan izole test */
}

const gecerliSekme = (id) => (SEKME_IDLERI.includes(id) ? id : null)

const aktifSekme = ref('denetim')
const odakIzi = ref('')
const odakKayit = ref(null)

const sorguSekmesi = () => {
  const sorgu = route?.query?.sekme
  return Array.isArray(sorgu) ? sorgu[0] : sorgu
}

const ilkSekmeBelirle = () => {
  const aday = gecerliSekme(sorguSekmesi()) || gecerliSekme(props.initialTab) || 'denetim'
  aktifSekme.value = aday
}

const sorguyuGuncelle = (id) => {
  if (!router) return
  try {
    router.replace({ query: { ...(route?.query || {}), sekme: id } })
  } catch {
    /* yoksay */
  }
}

const sekmeSec = (id) => {
  if (!gecerliSekme(id)) return
  if (id !== 'denetim' || aktifSekme.value !== 'denetim') {
    odakIzi.value = ''
    odakKayit.value = null
  }
  aktifSekme.value = id
  sorguyuGuncelle(id)
}

// Dis link, QuickSearch veya geri/ileri gezinmesi URL query'sini degistirdiginde
// aktif sekmeyi senkronlar; burada router.replace cagrilmaz (dongu olmaz).
watch(
  () => route?.query?.sekme,
  (yeni) => {
    const ham = Array.isArray(yeni) ? yeni[0] : yeni
    const id = gecerliSekme(ham) || 'denetim'
    if (id === aktifSekme.value) return
    if (id !== 'denetim' || aktifSekme.value !== 'denetim') {
      odakIzi.value = ''
      odakKayit.value = null
    }
    aktifSekme.value = id
  }
)

const sekmeKaydir = (yon) => {
  const indeks = SEKME_IDLERI.indexOf(aktifSekme.value)
  const yeni = (indeks + yon + SEKME_IDLERI.length) % SEKME_IDLERI.length
  sekmeSec(SEKME_IDLERI[yeni])
}

const izAc = (correlationId) => {
  if (!correlationId) return
  odakKayit.value = null
  odakIzi.value = ''
  aktifSekme.value = 'denetim'
  // Ayni degeri tekrar tetiklemek icin bir sonraki tick'te ata.
  setTimeout(() => {
    odakIzi.value = String(correlationId)
  }, 0)
  sorguyuGuncelle('denetim')
}

const kayitAc = (kayit) => {
  if (!kayit?.varlikTuru) return
  odakIzi.value = ''
  odakKayit.value = null
  aktifSekme.value = 'denetim'
  setTimeout(() => {
    odakKayit.value = { ...kayit }
  }, 0)
  sorguyuGuncelle('denetim')
}

// denetim sekmesi icinden kayit/iz akislari kendi icinde yonetilir.

onMounted(ilkSekmeBelirle)
</script>

<style scoped>
.sm-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  min-width: 0;
}

.sm-sekmeler {
  display: flex;
  gap: var(--space-2);
  overflow-x: auto;
  padding-bottom: var(--space-2);
  border-bottom: 1px solid var(--border);
  scrollbar-width: thin;
}

.sm-sekme {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex: 0 0 auto;
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  border: 1px solid transparent;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  cursor: pointer;
  white-space: nowrap;
  transition: background var(--dur-fast) var(--ease-out), color var(--dur-fast) var(--ease-out);
}

.sm-sekme:hover {
  background: var(--surface-row-hover);
  color: var(--text-primary);
}

.sm-sekme:focus-visible {
  outline: var(--focus-ring);
  outline-offset: 2px;
}

.sm-sekme--aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
}

.sm-panel {
  min-width: 0;
}

@media (prefers-reduced-motion: reduce) {
  .sm-sekme {
    transition: none;
  }
}
</style>
