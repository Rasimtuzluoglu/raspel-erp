<template>
  <AppSidebar
    @open-search="quickSearchVisible = true"
    @open-password-modal="sifreDialog = true"
    @open-calculator="hesapMakinesiAcik = true"
    @open-currency="dovizCeviriciAcik = true"
    @open-kdv="kdvAcik = true"
    @open-taksit="taksitAcik = true"
    @open-marj="marjAcik = true"
    @open-iban="ibanAcik = true"
    @open-tc="tcAcik = true"
  />
  <div class="sidebar-spacer" />

  <OturumSayaci
    class="oturum-sayaci-sabit"
  />

  <main
    id="main"
    class="main-content"
  >
    <PwaKurulum v-if="altMenuGoster" />
    <transition name="slide-down">
      <div
        v-if="!cevrimici && !offlineBannerVisible"
        class="cevrimdisi-serit"
        role="status"
        aria-live="polite"
        data-test="cevrimdisi-serit"
      >
        <i
          class="pi pi-wifi"
          aria-hidden="true"
        />
        <span>{{ t('app.cevrimdisiSonVeriler') }}</span>
      </div>
    </transition>
    <transition name="slide-down">
      <div
        v-if="offlineBannerVisible"
        class="offline-banner"
      >
        <i class="pi pi-wifi" />
        <span>{{ cevrimdisiMesaji }}</span>
        <button
          class="offline-tekrar-dene"
          @click="window.location.reload()"
        >
          <i class="pi pi-refresh" /> {{ t('app.tekrarBaglan') }}
        </button>
      </div>
    </transition>
    <transition name="slide-down">
      <div
        v-if="bekleyenSatis > 0"
        class="offline-banner bekleyen-satis-banner"
      >
        <i class="pi pi-cloud-upload" />
        <span>{{ t('app.bekleyenSatis', { sayi: bekleyenSatis }) }}</span>
        <button
          class="offline-tekrar-dene"
          :disabled="kuyrukGonderiliyor"
          @click="kuyruguGonder"
        >
          <i
            class="pi pi-refresh"
            :class="{ 'pi-spin': kuyrukGonderiliyor }"
          /> {{ t('app.simdiGonder') }}
        </button>
      </div>
    </transition>
    <transition name="slide-down">
      <div
        v-if="sunumAktif"
        class="sunum-banner"
      >
        <i class="pi pi-eye-slash" />
        <span class="sunum-banner-metin">{{ t('sunumModu.serit') }}</span>
        <span class="sunum-banner-maske">
          <button
            type="button"
            :class="{ aktif: sunumMaske === 'bulanik' }"
            @click="sunumMaskeAyarla('bulanik')"
          >
            {{ t('sunumModu.bulanik') }}
          </button>
          <button
            type="button"
            :class="{ aktif: sunumMaske === 'gizle' }"
            @click="sunumMaskeAyarla('gizle')"
          >
            {{ t('sunumModu.gizle') }}
          </button>
        </span>
        <button
          type="button"
          class="sunum-banner-kapat"
          @click="sunumDegistir()"
        >
          <i class="pi pi-times" /> {{ t('sunumModu.kapat') }}
        </button>
      </div>
    </transition>
    <AppBreadcrumb />
    <ErrorBoundary :key="errorBoundaryKey">
      <router-view v-slot="{ Component }">
        <transition
          name="sayfa-gecis"
          mode="out-in"
        >
          <component :is="Component" />
        </transition>
      </router-view>
    </ErrorBoundary>
  </main>

  <QuickSearch
    :visible="quickSearchVisible"
    @update:visible="quickSearchVisible = $event"
  />
  <PasswordChangeModal
    v-if="sifreDialog"
    :visible="sifreDialog"
    @update:visible="sifreDialog = $event"
  />
  <GuncellemeNotlari />
  <GeriAlToast />
  <KisayolRehberi />
  <HesapMakinesi
    v-if="hesapMakinesiAcik"
    :visible="hesapMakinesiAcik"
    @update:visible="hesapMakinesiAcik = $event"
  />
  <DovizCevirici
    v-if="dovizCeviriciAcik"
    :visible="dovizCeviriciAcik"
    @update:visible="dovizCeviriciAcik = $event"
  />
  <KdvHesaplayici
    v-if="kdvAcik"
    :visible="kdvAcik"
    @update:visible="kdvAcik = $event"
  />
  <TaksitHesaplayici
    v-if="taksitAcik"
    :visible="taksitAcik"
    @update:visible="taksitAcik = $event"
  />
  <KarMarjiHesaplayici
    v-if="marjAcik"
    :visible="marjAcik"
    @update:visible="marjAcik = $event"
  />
  <IbanDogrulayici
    v-if="ibanAcik"
    :visible="ibanAcik"
    @update:visible="ibanAcik = $event"
  />
  <TcKimlikDogrulayici
    v-if="tcAcik"
    :visible="tcAcik"
    @update:visible="tcAcik = $event"
  />

  <MobilAltMenu v-if="altMenuGoster" />

  <Toast
    position="top-right"
    :life="5000"
  />
  <ConfirmDialog />
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted, defineAsyncComponent } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../stores/authStore.js'
import { useSubeStore } from '../stores/subeStore.js'
import { networkStatus } from '../api/index.js'
import { faturaAPI, teslimatAPI } from '../api/index.js'
import { useOfflineSatisKuyrugu } from '../composables/useOfflineSatisKuyrugu.js'
import { useSunumModu } from '../composables/useSunumModu.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useCevrimici } from '../composables/useCevrimici.js'
import { useTheme, SIRKET_PALETLERI } from '../composables/useTheme.js'
import { useI18n } from 'vue-i18n'
import { useMagicKeys } from '@vueuse/core'

import AppSidebar from './AppSidebar.vue'
import OturumSayaci from './OturumSayaci.vue'
import ErrorBoundary from './ErrorBoundary.vue'
import GuncellemeNotlari from './GuncellemeNotlari.vue'
import QuickSearch from './QuickSearch.vue'
import GeriAlToast from './GeriAlToast.vue'
import AppBreadcrumb from './AppBreadcrumb.vue'
import MobilAltMenu from './MobilAltMenu.vue'
import PwaKurulum from './PwaKurulum.vue'
import KisayolRehberi from './KisayolRehberi.vue'

// Nadiren kullanilan araclar/modallar: yalnizca acildiklarinda yuklenir.
const HesapMakinesi = defineAsyncComponent(() => import('./HesapMakinesi.vue'))
const DovizCevirici = defineAsyncComponent(() => import('./DovizCevirici.vue'))
const KdvHesaplayici = defineAsyncComponent(() => import('./KdvHesaplayici.vue'))
const TaksitHesaplayici = defineAsyncComponent(() => import('./TaksitHesaplayici.vue'))
const KarMarjiHesaplayici = defineAsyncComponent(() => import('./KarMarjiHesaplayici.vue'))
const IbanDogrulayici = defineAsyncComponent(() => import('./IbanDogrulayici.vue'))
const TcKimlikDogrulayici = defineAsyncComponent(() => import('./TcKimlikDogrulayici.vue'))
const PasswordChangeModal = defineAsyncComponent(() => import('./PasswordChangeModal.vue'))

const authStore = useAuthStore()
const subeStore = useSubeStore()
const router = useRouter()
const route = useRoute()
// POS/hizli satis tam ekran calisma alanidir; sabit alt menu gosterilmez.
const altMenuGoster = computed(() => !route.path.startsWith('/hizli-satis'))
const errorBoundaryKey = computed(() => `${route?.path || 'app'}:${subeStore.surum}`)
const toastBildirim = useToastBildirim()
const { t } = useI18n()
const { aktif: sunumAktif, maske: sunumMaske, degistir: sunumDegistir, maskeAyarla: sunumMaskeAyarla } = useSunumModu()
const { cevrimici } = useCevrimici()
const { applySirketPaleti } = useTheme()
const { ctrl_k, cmd_k, escape } = useMagicKeys()

const quickSearchVisible = ref(false)
const sifreDialog = ref(false)
const hesapMakinesiAcik = ref(false)
const dovizCeviriciAcik = ref(false)
const kdvAcik = ref(false)
const taksitAcik = ref(false)
const marjAcik = ref(false)
const ibanAcik = ref(false)
const tcAcik = ref(false)
const offlineBannerVisible = computed(() => networkStatus.showBanner && (!networkStatus.online || networkStatus.sunucuyaUlasilamiyor))
const cevrimdisiMesaji = computed(() => networkStatus.sunucuyaUlasilamiyor && networkStatus.online
  ? t('app.sunucuyaUlasilamiyor')
  : t('app.cevrimdisiMod'))

const offlineKuyruk = useOfflineSatisKuyrugu({
  baglam: () => ({
    sirketId: authStore.sirketId ?? null,
    subeId: subeStore.aktifSubeId ?? null,
    kullaniciId: authStore.kullanici?.id ?? null
  })
})
const { bekleyen: bekleyenSatis, senkronizeEt: kuyrukSenkronizeEt, yenile: kuyrukYenile } = offlineKuyruk
const kuyrukGonderiliyor = ref(false)
const kuyruguGonder = async () => {
  if (kuyrukGonderiliyor.value) return
  kuyrukGonderiliyor.value = true
  try {
    const gonderilen = await kuyrukSenkronizeEt(
      (s, anahtar) => faturaAPI.create(s, anahtar),
      (meta, yanit) => teslimatAPI.olustur({ faturaId: yanit?.data?.id, ...meta })
    )
    if (gonderilen > 0) {
      toastBildirim.basarili(t('app.bekleyenSatisGonderildi', { sayi: gonderilen }))
    }
  } catch {
    toastBildirim.hata(t('app.bekleyenSatisGonderilemedi'))
  } finally {
    kuyrukGonderiliyor.value = false
  }
}
const kuyrukDepoDinleyici = (e) => {
  if (e.key === 'raspel_offline_satis_kuyrugu' || e.key === 'raspel_pos_kuyruk_sinyali') kuyrukYenile()
}
let kuyrukKanali = null
watch(
  () => [authStore.isLoggedIn, authStore.sirketId, authStore.kullanici?.id],
  async ([giris]) => {
    if (giris) {
      // Router guard zaten ayni oturum icin subeYukle baslatmis olabilir;
      // store in-flight istegi paylasir, zorla ikinci istek acmayiz.
      await subeStore.subeYukle()
    } else {
      subeStore.subeSifirla()
    }
    kuyrukYenile()
  }
)
watch(
  () => [subeStore.aktifSubeId, subeStore.tumSubeler],
  () => {
    kuyrukYenile()
  }
)

// Klavye Kisayollari (Ctrl+K / Cmd+K aramayi acar)
watch([ctrl_k, cmd_k], ([ctrl, cmd]) => {
  if (ctrl || cmd) quickSearchVisible.value = true
})

const hizliAraDinleyici = () => {
  quickSearchVisible.value = true
}

// Esc tusu ile acik olan tum araclari kapatir
watch(escape, (v) => {
  if (v) {
    quickSearchVisible.value = false
    hesapMakinesiAcik.value = false
    dovizCeviriciAcik.value = false
    kdvAcik.value = false
    taksitAcik.value = false
    marjAcik.value = false
    ibanAcik.value = false
    tcAcik.value = false
  }
})

const handleApiError = (e) => {
  const d = e.detail || {}
  const mesaj = d.anahtar ? t(d.anahtar) : d.message
  if (!mesaj) return
  setTimeout(() => {
    toastBildirim.hata(mesaj, t('common.islemBasarisiz'))
  }, 0)
}

const girdiAlanindaMi = (e) => {
  const hedef = e?.target
  if (!hedef || hedef.nodeType !== 1) return false
  const etiket = hedef.tagName
  return etiket === 'INPUT' || etiket === 'TEXTAREA' || etiket === 'SELECT' || hedef.isContentEditable === true
}

const handleGlobalShortcuts = (e) => {
  if ((e.ctrlKey || e.metaKey) && e.shiftKey && e.key.toLowerCase() === 'h') {
    e.preventDefault()
    sunumDegistir()
    return
  }
  if (e.defaultPrevented || girdiAlanindaMi(e)) return
  if (e.key === 'F2') {
    e.preventDefault()
    router.push({ name: 'HizliSatis' })
  } else if (e.key === 'F4') {
    e.preventDefault()
    router.push({ name: 'Stoklar' })
  }
}

onMounted(() => {
  window.addEventListener('api-error', handleApiError)
  window.addEventListener('keydown', handleGlobalShortcuts)
  window.addEventListener('storage', kuyrukDepoDinleyici)
  window.addEventListener('raspel:hizli-ara', hizliAraDinleyici)
  if (typeof BroadcastChannel !== 'undefined') {
    kuyrukKanali = new BroadcastChannel('raspel-pos-kuyruk')
    kuyrukKanali.onmessage = (e) => {
      if (e.data?.tur === 'kuyruk-degisti') kuyrukYenile()
    }
  }
  if (authStore.isLoggedIn) subeStore.subeYukle()
  kuyrukYenile()
})

onUnmounted(() => {
  window.removeEventListener('api-error', handleApiError)
  window.removeEventListener('keydown', handleGlobalShortcuts)
  window.removeEventListener('storage', kuyrukDepoDinleyici)
  window.removeEventListener('raspel:hizli-ara', hizliAraDinleyici)
  kuyrukKanali?.close?.()
  kuyrukKanali = null
})

const sirketTemasiniUygula = (sirketId) => {
  if (sirketId == null) return
  if (localStorage.getItem('raspel_primary_color_user') === '1') return
  const sayi = Number(sirketId)
  const indeks = Number.isFinite(sayi)
    ? Math.abs(Math.trunc(sayi)) % SIRKET_PALETLERI.length
    : 0
  const palet = SIRKET_PALETLERI[indeks]
  applySirketPaleti(palet.accent, palet.accentHover)
}

watch(
  () => authStore.sirketId,
  (yeni) => {
    sirketTemasiniUygula(yeni)
  },
  { immediate: true }
)
</script>
