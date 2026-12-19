<template>
  <div class="app-container">
    <a
      href="#main"
      class="skip-link"
    >{{ $t('common.skipToContent') }}</a>
    <template v-if="authStore.isLoggedIn">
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
    </template>

    <OturumSayaci
      v-if="authStore.isLoggedIn"
      class="oturum-sayaci-sabit"
    />

    <main
      id="main"
      class="main-content"
      :class="{ 'giris-sayfasi': !authStore.isLoggedIn }"
    >
      <!-- PWA kurulum karti: akista, icerigin uzerine binmez (yalnizca mobil). -->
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
            class="offline-tekrar-dene"
            @click="window.location.reload()"
          >
            <i class="pi pi-refresh" /> {{ $t('app.tekrarBaglan') }}
          </button>
        </div>
      </transition>
      <!-- Çevrimdışı alınan ve henüz gönderilemeyen satışlar: kaybolmasın, görünür olsun. -->
      <transition name="slide-down">
        <div
          v-if="bekleyenSatis > 0"
          class="offline-banner bekleyen-satis-banner"
        >
          <i class="pi pi-cloud-upload" />
          <span>{{ $t('app.bekleyenSatis', { sayi: bekleyenSatis }) }}</span>
          <button
            class="offline-tekrar-dene"
            :disabled="kuyrukGonderiliyor"
            @click="kuyruguGonder"
          >
            <i
              class="pi pi-refresh"
              :class="{ 'pi-spin': kuyrukGonderiliyor }"
            /> {{ $t('app.simdiGonder') }}
          </button>
        </div>
      </transition>
      <transition name="slide-down">
        <div
          v-if="authStore.isLoggedIn && sunumAktif"
          class="sunum-banner"
        >
          <i class="pi pi-eye-slash" />
          <span class="sunum-banner-metin">{{ $t('sunumModu.serit') }}</span>
          <span class="sunum-banner-maske">
            <button
              type="button"
              :class="{ aktif: sunumMaske === 'bulanik' }"
              @click="sunumMaskeAyarla('bulanik')"
            >
              {{ $t('sunumModu.bulanik') }}
            </button>
            <button
              type="button"
              :class="{ aktif: sunumMaske === 'gizle' }"
              @click="sunumMaskeAyarla('gizle')"
            >
              {{ $t('sunumModu.gizle') }}
            </button>
          </span>
          <button
            type="button"
            class="sunum-banner-kapat"
            @click="sunumDegistir()"
          >
            <i class="pi pi-times" /> {{ $t('sunumModu.kapat') }}
          </button>
        </div>
      </transition>
      <AppBreadcrumb v-if="authStore.isLoggedIn" />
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
    <GuncellemeNotlari v-if="authStore.isLoggedIn" />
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
    <Toast
      position="top-right"
      :life="5000"
    />
    <ConfirmDialog />

    <MobilAltMenu v-if="altMenuGoster" />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted, defineAsyncComponent } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from './stores/authStore.js'
import { useSubeStore } from './stores/subeStore.js'
import { networkStatus } from './api/index.js'
import { faturaAPI, teslimatAPI } from './api/index.js'
import { useOfflineSatisKuyrugu } from './composables/useOfflineSatisKuyrugu.js'
import { useSunumModu } from './composables/useSunumModu.js'
import { useToastBildirim } from './composables/useToastBildirim.js'
import { useCevrimici } from './composables/useCevrimici.js'
import { useTheme, SIRKET_PALETLERI } from './composables/useTheme.js'
import { useI18n } from 'vue-i18n'
import { useMagicKeys } from '@vueuse/core'

import AppSidebar from './components/AppSidebar.vue'
import OturumSayaci from './components/OturumSayaci.vue'
import ErrorBoundary from './components/ErrorBoundary.vue'
import GuncellemeNotlari from './components/GuncellemeNotlari.vue'
import QuickSearch from './components/QuickSearch.vue'
import GeriAlToast from './components/GeriAlToast.vue'
import AppBreadcrumb from './components/AppBreadcrumb.vue'
import MobilAltMenu from './components/MobilAltMenu.vue'
import PwaKurulum from './components/PwaKurulum.vue'
import KisayolRehberi from './components/KisayolRehberi.vue'

// Nadiren kullanilan araclar/modallar: yalnizca acildiklarinda yuklenir
// (entry chunk kuculur, ilk yukleme hizlanir).
const HesapMakinesi = defineAsyncComponent(() => import('./components/HesapMakinesi.vue'))
const DovizCevirici = defineAsyncComponent(() => import('./components/DovizCevirici.vue'))
const KdvHesaplayici = defineAsyncComponent(() => import('./components/KdvHesaplayici.vue'))
const TaksitHesaplayici = defineAsyncComponent(() => import('./components/TaksitHesaplayici.vue'))
const KarMarjiHesaplayici = defineAsyncComponent(() => import('./components/KarMarjiHesaplayici.vue'))
const IbanDogrulayici = defineAsyncComponent(() => import('./components/IbanDogrulayici.vue'))
const TcKimlikDogrulayici = defineAsyncComponent(() => import('./components/TcKimlikDogrulayici.vue'))
const PasswordChangeModal = defineAsyncComponent(() => import('./components/PasswordChangeModal.vue'))

const authStore = useAuthStore()
const subeStore = useSubeStore()
const router = useRouter()
const route = useRoute()
// POS/hizli satis tam ekran calisma alanidir; sabit alt menü fiş önizleme ve
// yazdırma butonlarinin uzerine biniyor. Bu route'ta alt menüyü gostermeyiz.
const altMenuGoster = computed(() => authStore.isLoggedIn && !route.path.startsWith('/hizli-satis'))
// ErrorBoundary'yi rota basina yeniden olusturur; hata durumu boylece sifirlanir.
// Query degisimi (filtre/sayfa) ayni ekranda kaldigi icin remount tetiklemez.
// route izole test ortaminda tanimsiz olabildigi icin guvenli erisim.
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

// Çevrimdışı satış kuyruğu: bekleyen sayısı görünür ve elle gönderilebilir.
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
      // Kuyruktaki sofor atamasi, fatura olustuktan sonra teslimat kaydina donusur.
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
// Sekmeler arasi senkron: baska sekmede kuyruk degisirse sayaci tazele.
const kuyrukDepoDinleyici = (e) => {
  if (e.key === 'raspel_offline_satis_kuyrugu' || e.key === 'raspel_pos_kuyruk_sinyali') kuyrukYenile()
}
let kuyrukKanali = null
watch(
  () => [authStore.isLoggedIn, authStore.sirketId, authStore.kullanici?.id],
  async ([giris]) => {
    if (giris) {
      await subeStore.subeYukle({ zorla: true })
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
  if ((ctrl || cmd) && authStore.isLoggedIn) {
    quickSearchVisible.value = true
  }
})

// Anasayfadaki "Ara / komut" butonu bu olayi yayar; Ctrl+K davranisi korunur.
const hizliAraDinleyici = () => {
  if (authStore.isLoggedIn) quickSearchVisible.value = true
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

// Global API Hata Bildirimleri (yedek katman).
// View'lerin çoğu kendi catch bloğunda daha bağlamsal bir mesaj gösterir.
// Aynı hatanın iki kez görünmemesi için global bildirim bir sonraki tura
// ertelenir (view toast'ı önce çıkar) ve paylaşımlı dedupe devreye girer.
const handleApiError = (e) => {
  const d = e.detail || {}
  // Sunucu mesaji varsa o (is kuralina ozgu, yerellestirilmis); yoksa hata
  // kodundan turetilen sabit mesaj.
  const mesaj = d.anahtar ? t(d.anahtar) : d.message
  if (!mesaj) return
  setTimeout(() => {
    toastBildirim.hata(mesaj, t('common.islemBasarisiz'))
  }, 0)
}

// Form alaninda yazarken global F2/F4 gezinmesi tetiklenmesin: kullanici
// tutar/tarih/aciklama yazarken sayfa degisirse girdi kaybolur.
const girdiAlanindaMi = (e) => {
  const hedef = e?.target
  if (!hedef || hedef.nodeType !== 1) return false
  const etiket = hedef.tagName
  return etiket === 'INPUT' || etiket === 'TEXTAREA' || etiket === 'SELECT' || hedef.isContentEditable === true
}

const handleGlobalShortcuts = (e) => {
  if (!authStore.isLoggedIn) return
  // Sunum (musteri) modu: Ctrl/⌘ + Shift + H
  if ((e.ctrlKey || e.metaKey) && e.shiftKey && e.key.toLowerCase() === 'h') {
    e.preventDefault()
    sunumDegistir()
    return
  }
  // Form alaninda yazarken (veya sayfa ozel kisayolu islediyse) fallback'i tetikleme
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
  // Giris oncesi kuyrukta bekleyen satis olabilir (onceki oturumdan); sayaci tazele.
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
  // Kullanici rengi yalnizca acikca sectiyse sirket paletini ez.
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
  border: 1px solid #f59e0b;
  border-radius: 10px;
  background: #fef3c7;
  color: #92400e;
  font-size: 12px;
  font-weight: 600;
}
[data-theme='dark'] .cevrimdisi-serit {
  background: rgba(245, 158, 11, 0.15);
  color: #fbbf24;
  border-color: rgba(245, 158, 11, 0.3);
}
.cevrimdisi-serit i {
  flex-shrink: 0;
  font-size: 14px;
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
  background: #fef3c7;
  color: #92400e;
  padding: 10px 16px;
  font-size: 13px;
  font-weight: 500;
  border-bottom: 1px solid #f59e0b;
  border-radius: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
/* Bekleyen çevrimdışı satışlar: bilgi tonunda (mavi) ikinci şerit. */
.bekleyen-satis-banner {
  background: #e0f2fe;
  color: #075985;
  border-bottom-color: #0ea5e9;
}
[data-theme='dark'] .bekleyen-satis-banner {
  background: rgba(14, 165, 233, 0.15);
  color: #7dd3fc;
  border-bottom-color: rgba(14, 165, 233, 0.3);
}
.bekleyen-satis-banner .offline-tekrar-dene:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
[data-theme='dark'] .offline-banner {
  background: rgba(245, 158, 11, 0.15);
  color: #fbbf24;
  border-bottom-color: rgba(245, 158, 11, 0.3);
}
.offline-banner i {
  font-size: 16px;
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
  font-size: 13px;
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
    opacity 0.2s ease,
    transform 0.2s ease;
}
.sayfa-gecis-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.sayfa-gecis-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
.oturum-uyari {
  text-align: center;
}
.oturum-ikon {
  font-size: 2.5rem;
  color: #f59e0b;
  margin-bottom: 0.75rem;
}
.oturum-uyari p {
  margin: 0 0 0.5rem;
  color: var(--text-secondary);
}
.oturum-ipucu {
  font-size: 0.85rem;
  color: var(--text-muted);
}
</style>
