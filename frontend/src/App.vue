<template>
  <div class="app-container">
    <a
      href="#main"
      class="skip-link"
    >{{ $t('common.skipToContent') }}</a>

    <!-- Oturum acikken agir kabuk (sidebar, arama, araclar) tembel yuklenir.
         Basit duzenli public sayfalar (or. anket) oturum acik olsa bile kabuksuz kalir.
         Giris rotasinda oturum henuz kurulsa bile router.push tamamlanana kadar
         giris duzeni korunur; aksi halde kabuk icindeki router-view giris
         formunu tekrar render ederdi. -->
    <AppKabuk v-if="authStore.isLoggedIn && !basitDuzen && !girisRotasinda" />

    <main
      v-else
      id="main"
      class="main-content giris-sayfasi"
    >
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
          <span>{{ $t('app.cevrimdisiSonVeriler') }}</span>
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
            type="button"
            class="offline-tekrar-dene"
            @click="sayfayiYenile"
          >
            <i class="pi pi-refresh" /> {{ $t('app.tekrarBaglan') }}
          </button>
        </div>
      </transition>
      <router-view v-slot="{ Component }">
        <transition
          name="sayfa-gecis"
          mode="out-in"
        >
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup>
import {
  computed,
  defineAsyncComponent,
  defineComponent,
  getCurrentInstance,
  h,
  ref,
  onMounted,
  onUnmounted
} from 'vue'
import { useAuthStore } from './stores/authStore.js'
import { networkStatus } from './api/client.js'
import { useI18n } from 'vue-i18n'

const authStore = useAuthStore()
const { t } = useI18n()

// Kabuk chunk'i indirilirken bos ekran yerine hafif bir durum gosterilir;
// normalde giris ekraninda onden yuklendigi icin bu an neredeyse gorunmez.
const KabukYukleniyor = defineComponent({
  name: 'KabukYukleniyor',
  setup() {
    return () =>
      h('div', { class: 'kabuk-yukleniyor', role: 'status', 'aria-live': 'polite' }, [
        h('i', { class: 'pi pi-spin pi-spinner', 'aria-hidden': 'true' }),
        h('span', { class: 'kabuk-yukleniyor-metin' }, t('common.loading'))
      ])
  }
})

const AppKabuk = defineAsyncComponent({
  loader: () => import('./components/AppKabuk.vue'),
  loadingComponent: KabukYukleniyor,
  delay: 0
})

// Template'te `window` Vue 3 global izin listesinde degildir; baglanti
// kurtarma dugmesi script fonksiyonu uzerinden yeniler.
const sayfayiYenile = () => window.location.reload()

// Router disi (izole test) mount'larda $route tanimsiz olabilir.
const globalProps = getCurrentInstance()?.appContext?.config?.globalProperties
const mevcutRota = computed(() => globalProps?.$route)
const basitDuzen = computed(() => mevcutRota.value?.meta?.basitDuzen === true)
// Giris rota adi/path'i: oturum kurulsa bile hedefe gecis tamamlanmadan
// giris duzeni ekranda kalmali.
const girisRotasinda = computed(() => {
  const r = mevcutRota.value
  if (!r) return false
  if (r.name === 'Giris') return true
  return typeof r.path === 'string' && r.path.startsWith('/giris')
})

// Tarayici cevrimici durumu; ortak composable yerine kucuk yerel dinleyici
// entry chunk'ini hafif tutar (oturum acikken AppKabuk zaten ayni sinyali kullanir).
const cevrimici = ref(typeof navigator === 'undefined' ? true : navigator.onLine !== false)
const cevrimiciGuncelle = () => {
  cevrimici.value = typeof navigator === 'undefined' ? true : navigator.onLine !== false
}
onMounted(() => {
  cevrimiciGuncelle()
  window.addEventListener('online', cevrimiciGuncelle)
  window.addEventListener('offline', cevrimiciGuncelle)
})
onUnmounted(() => {
  window.removeEventListener('online', cevrimiciGuncelle)
  window.removeEventListener('offline', cevrimiciGuncelle)
})

const offlineBannerVisible = computed(() => networkStatus.showBanner && (!networkStatus.online || networkStatus.sunucuyaUlasilamiyor))
const cevrimdisiMesaji = computed(() => networkStatus.sunucuyaUlasilamiyor && networkStatus.online
  ? t('app.sunucuyaUlasilamiyor')
  : t('app.cevrimdisiMod'))
</script>

<style>
/* Ince cevrimdisi bandi: navigator.onLine anlik sinyali. Sunucuya
   ulasilamadiginda daha kapsamli .offline-banner devreye girer; ikisi ayni
   anda gosterilmez (bkz. App.vue sablonu). */
.cevrimdisi-serit {
  position: sticky;
  top: 0;
  z-index: var(--z-sticky, 900);
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  padding: 6px 12px;
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-lg);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-xs);
  font-weight: 600;
}
.cevrimdisi-serit i {
  flex-shrink: 0;
  font-size: var(--font-lg);
}
.cevrimdisi-serit span {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
@media (max-width: 900px) {
  /* Mobilde ust bar sabit; ince bant onun altinda kalsin (offline-banner ile ayni). */
  .cevrimdisi-serit {
    top: 56px;
    z-index: var(--z-sticky);
  }
}
@media print {
  .cevrimdisi-serit {
    display: none !important;
  }
}
.offline-banner {
  position: sticky;
  top: 0;
  z-index: 999;
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  padding: 10px 16px;
  font-size: var(--font-md);
  font-weight: 500;
  border-bottom: 1px solid var(--warning-border);
  border-radius: var(--radius-lg);
  margin-bottom: 12px;
  flex-wrap: wrap;
}
/* Bekleyen çevrimdışı satışlar: bilgi tonunda (mavi) ikinci şerit. */
.bekleyen-satis-banner {
  background: var(--info-soft);
  color: var(--info-on-soft);
  border-bottom-color: var(--info-border);
}
.bekleyen-satis-banner .offline-tekrar-dene:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.offline-banner i {
  font-size: var(--font-16);
  flex-shrink: 0;
}
.offline-banner span {
  flex: 1;
  min-width: 0;
}
.offline-tekrar-dene {
  margin-left: auto;
  flex-shrink: 0;
  /* Turuncu zemin uzerinde beyaz metin 2.14:1 kaliyordu (WCAG AA alti).
     Kart yuzeyi + metin token'i her iki temada da yeterli kontrast verir. */
  background: var(--bg-card);
  color: var(--text-primary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: 6px 14px;
  font-size: var(--font-md);
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
}
.offline-tekrar-dene:hover {
  background: var(--bg-muted);
  border-color: var(--accent-border);
}
@media (max-width: 900px) {
  /* Mobilde ust bar sabit konumda; cevrimdisi banner onun altinda kalsin */
  .offline-banner {
    top: 56px;
    /* REDTEAM/Faz2.5: 1001 idi ve PrimeVue overlay'inin (varsayilan 1000,
       artik 1200) USTUNDEYDI. POS'ta cevrimdisi satis kuyrugu banner'i
       acildiginda urun arama sonuclari ve dropdown'lar banner'in ALTINDA
       kalip gorunmez oluyordu.
       Sidebar (--z-sidebar: 1000) drawer'i bunun ustunde kalmali; icerik
       ve sticky basliklar altinda kalmali. */
    z-index: var(--z-sticky);
  }
}
.slide-down-enter-active,
.slide-down-leave-active {
  transition: all 0.3s ease;
}
.slide-down-enter-from,
.slide-down-leave-to {
  transform: translateY(-100%);
  opacity: 0;
}
.sayfa-gecis-enter-active,
.sayfa-gecis-leave-active {
  transition:
    opacity var(--dur-gecis, 0.12s) var(--ease-out, ease),
    transform var(--dur-gecis, 0.12s) var(--ease-out, ease);
}
.sayfa-gecis-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.sayfa-gecis-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
.kabuk-yukleniyor {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 100vh;
  color: var(--text-secondary);
  font-size: var(--font-md);
}
.kabuk-yukleniyor i {
  font-size: var(--font-xl);
}
.oturum-uyari {
  text-align: center;
}
.oturum-ikon {
  font-size: var(--font-r-2500);
  color: var(--warning);
  margin-bottom: 0.75rem;
}
.oturum-uyari p {
  margin: 0 0 0.5rem;
  color: var(--text-secondary);
}
.oturum-ipucu {
  font-size: var(--font-r-0850);
  color: var(--text-muted);
}
</style>
