<template>
  <div
    class="giris-sayfasi"
    :class="{ 'pwa-modu': pwaModu }"
  >
    <!-- Sakin, statik sahne: CSS mesh + ince grid (blur/canvas yok) -->
    <div
      class="giris-sahne"
      aria-hidden="true"
    >
      <span class="giris-mesh" />
      <span class="giris-grid" />
    </div>

    <!-- Marka açılışı: her ziyarette, atlanabilir -->
    <GirisAcilis
      v-if="acilisAktif"
      @bitti="acilisBitti"
    />

    <div
      class="giris-yerlesim"
      :inert="acilisAktif || undefined"
    >
      <!-- Masaüstü: statik marka paneli -->
      <GirisMarkaPaneli class="giris-marka-alani" />

      <main class="giris-icerik">
        <!-- Mobil/tablet: kompakt marka -->
        <div class="giris-mobil-marka">
          <img
            :src="markaLogo"
            alt=""
            class="giris-mobil-logo"
            width="38"
            height="38"
          >
          <div class="giris-mobil-metin">
            <span class="giris-mobil-ad">RasPel ERP</span>
            <p class="giris-mobil-vaat">
              {{ t('giris.mobileTagline') }}
            </p>
          </div>
        </div>

        <GirisFormKarti
          :sirket-logo="sirketLogo"
          :son-sirket-ad="sonSirketAd"
          @giris-basarili="girisBasarili"
        />

        <GirisAltBilgi />
      </main>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../stores/authStore.js'
import GirisAcilis from '../components/GirisAcilis.vue'
import GirisMarkaPaneli from '../components/GirisMarkaPaneli.vue'
import GirisFormKarti from '../components/GirisFormKarti.vue'
import GirisAltBilgi from '../components/GirisAltBilgi.vue'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const { t } = useI18n()

const SW_YENILEME_ANAHTARI = 'raspel_sw_yenileme'
const swYenilemesi = (() => {
  try {
    const ham = sessionStorage.getItem(SW_YENILEME_ANAHTARI)
    if (ham) sessionStorage.removeItem(SW_YENILEME_ANAHTARI)
    if (!ham) return false
    if (ham === '1') return true
    const zaman = Number(ham)
    return Number.isFinite(zaman) && Date.now() - zaman < 15000
  } catch {
    return false
  }
})()

// Marka acilisi ilk ziyarette gosterilir; ayni oturumdaki sonraki girislerde
// form dogrudan acilir (algilanan hiz). SW yenilemesinde de tekrar gosterilmez.
const acilisDahaOnceGoruldu = (() => {
  try {
    if (sessionStorage.getItem('raspel_giris_acilis_goruldu') === '1') return true
    sessionStorage.setItem('raspel_giris_acilis_goruldu', '1')
    return false
  } catch {
    return false
  }
})()
const acilisAktif = ref(!swYenilemesi && !acilisDahaOnceGoruldu)
const pwaModu = ref(false)
const sirketLogo = ref('')
const sonSirketAd = ref('')
const markaLogo = '/logo-icon.png'

const acilisBitti = async () => {
  acilisAktif.value = false
  await nextTick()
  try {
    const alan = document.querySelector('[data-test="giris-username"]')
    if (alan && !alan.value) alan.focus()
  } catch {
    /* yoksay */
  }
}

const hedefYol = () => {
  const hedef = route.query.redirect
  if (typeof hedef === 'string' && hedef.startsWith('/') && !hedef.startsWith('//')) {
    return hedef
  }
  return '/'
}

const girisBasarili = async () => {
  await router.push(hedefYol())
}

onMounted(() => {
  // PWA (yüklenmiş uygulama) modunda mı? Safe-area boşlukları buna göre ayarlanır.
  try {
    pwaModu.value = window.matchMedia('(display-mode: standalone)').matches
      || window.matchMedia('(display-mode: fullscreen)').matches
      || window.navigator.standalone === true
  } catch {
    pwaModu.value = false
  }

  sonSirketAd.value = localStorage.getItem('raspel_erp_son_sirket_ad') || ''
  sirketLogo.value = localStorage.getItem('raspel_erp_son_sirket_logo') || ''

  if (authStore.isLoggedIn) {
    acilisAktif.value = false
    router.push(hedefYol())
    return
  }

  // Giris ekraninda route chunk'indaki Dashboard onden yuklenmez; Dashboard
  // oturum sonrasi router'in idle prefetch'i tarafindan istenirse gelir.
})
</script>

<style scoped>
.giris-sayfasi {
  /* Giriş ekranı görsel dil tokenları — koyu ve açık tema buradan beslenir. */
  --giris-aksan: var(--accent, #0f766e);
  --giris-aksan-parlak: #5eead4;
  --giris-aksan-koyu: #0b665f;
  --giris-aksan-yumusak: rgba(15, 118, 110, 0.18);
  --giris-aksan-yumusak-2: rgba(15, 118, 110, 0.28);
  --giris-aksan-kenar: rgba(20, 184, 166, 0.4);
  --giris-aksan-kenar-2: rgba(20, 184, 166, 0.55);
  --giris-aksan-halka: rgba(20, 184, 166, 0.25);
  --giris-buton-1: #0f766e;
  --giris-buton-2: #0b665f;
  --giris-buton-metin: #ffffff;
  --giris-zemin-1: #0b1220;
  --giris-zemin-2: #0f172a;
  --giris-yuzey: rgba(22, 32, 51, 0.88);
  --giris-yuzey-2: #162033;
  --giris-yuzey-3: #1b2538;
  --giris-yuzey-4: #162033;
  --giris-kenar: rgba(148, 163, 184, 0.16);
  --giris-kenar-2: rgba(148, 163, 184, 0.22);
  --giris-kenar-3: rgba(148, 163, 184, 0.32);
  --giris-kenar-4: rgba(148, 163, 184, 0.24);
  --giris-hover: rgba(148, 163, 184, 0.1);
  --giris-metin: #f1f5f9;
  --giris-metin-2: #cbd5e1;
  --giris-metin-3: #94a3b8;
  --giris-vurgu: rgba(255, 255, 255, 0.03);
  --giris-vurgu-2: rgba(255, 255, 255, 0.06);
  --giris-golge-renk: rgba(0, 0, 0, 0.42);
  --giris-hata-metin: #fda29b;
  --giris-hata-yumusak: rgba(249, 112, 102, 0.14);
  --giris-hata-kenar: rgba(249, 112, 102, 0.36);
  --giris-uyari: #fcd34d;
  --giris-uyari-yumusak: rgba(251, 191, 36, 0.14);
  --giris-uyari-kenar: rgba(251, 191, 36, 0.3);
  --giris-basari: #6ee7b7;
  --giris-radius: 16px;

  --text-primary: var(--giris-metin);
  --text-secondary: var(--giris-metin-2);
  --text-muted: var(--giris-metin-3);
  --bg-primary: var(--giris-zemin-2);
  --bg-card: #162033;
  --border: var(--giris-kenar-2);
  --primary-color: var(--giris-aksan);

  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  max-width: 100%;
  min-height: 100vh;
  min-height: 100dvh;
  padding:
    calc(24px + env(safe-area-inset-top))
    calc(20px + env(safe-area-inset-right))
    calc(24px + env(safe-area-inset-bottom))
    calc(20px + env(safe-area-inset-left));
  background: linear-gradient(180deg, var(--giris-zemin-1) 0%, var(--giris-zemin-2) 100%);
  color: var(--giris-metin);
  overflow-x: hidden;
  overflow-y: auto;
  overscroll-behavior: none;
  -webkit-tap-highlight-color: transparent;
}

[data-theme='light'] .giris-sayfasi {
  --giris-aksan: #0f766e;
  --giris-aksan-parlak: #0f766e;
  --giris-aksan-koyu: #0b665f;
  --giris-aksan-yumusak: rgba(15, 118, 110, 0.08);
  --giris-aksan-yumusak-2: rgba(15, 118, 110, 0.12);
  --giris-aksan-kenar: rgba(15, 118, 110, 0.25);
  --giris-aksan-kenar-2: rgba(15, 118, 110, 0.4);
  --giris-aksan-halka: rgba(15, 118, 110, 0.18);
  --giris-buton-1: #0f766e;
  --giris-buton-2: #0b665f;
  --giris-buton-metin: #ffffff;
  --giris-zemin-1: #f5f7fa;
  --giris-zemin-2: #eef2f7;
  --giris-yuzey: #ffffff;
  --giris-yuzey-2: #ffffff;
  --giris-yuzey-3: #f7f8fa;
  --giris-yuzey-4: #f2f4f7;
  --giris-kenar: rgba(16, 24, 40, 0.1);
  --giris-kenar-2: #e4e7ec;
  --giris-kenar-3: rgba(16, 24, 40, 0.2);
  --giris-kenar-4: rgba(16, 24, 40, 0.16);
  --giris-hover: rgba(16, 24, 40, 0.05);
  --giris-metin: #101828;
  --giris-metin-2: #475467;
  --giris-metin-3: #5b6b80;
  --giris-vurgu: rgba(255, 255, 255, 0.7);
  --giris-vurgu-2: rgba(255, 255, 255, 0.9);
  --giris-golge-renk: rgba(16, 24, 40, 0.08);
  --giris-hata-metin: #912018;
  --giris-hata-yumusak: rgba(180, 35, 24, 0.08);
  --giris-hata-kenar: rgba(180, 35, 24, 0.3);
  --giris-uyari: #93370d;
  --giris-uyari-yumusak: rgba(181, 71, 8, 0.1);
  --giris-uyari-kenar: rgba(181, 71, 8, 0.28);
  --giris-basari: #067647;

  --text-primary: var(--giris-metin);
  --text-secondary: var(--giris-metin-2);
  --text-muted: var(--giris-metin-3);
  --bg-primary: var(--giris-zemin-2);
  --bg-card: #ffffff;
  --border: var(--giris-kenar-2);
  --primary-color: var(--giris-aksan);
}

[data-theme='light'] .giris-mesh {
  background:
    radial-gradient(38% 44% at 20% 18%, rgba(15, 118, 110, 0.06), transparent 70%),
    radial-gradient(42% 46% at 82% 24%, rgba(16, 24, 40, 0.03), transparent 72%);
}

[data-theme='light'] .giris-grid {
  background-image:
    linear-gradient(rgba(16, 24, 40, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(16, 24, 40, 0.04) 1px, transparent 1px);
}

.giris-sahne {
  position: absolute;
  inset: 0;
  pointer-events: none;
  z-index: 0;
  overflow: hidden;
}

.giris-mesh {
  position: absolute;
  inset: -18%;
  background:
    radial-gradient(38% 44% at 20% 18%, rgba(15, 118, 110, 0.12), transparent 70%),
    radial-gradient(42% 46% at 82% 24%, rgba(148, 163, 184, 0.05), transparent 72%);
}

.giris-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(148, 163, 184, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.05) 1px, transparent 1px);
  background-size: 52px 52px;
  -webkit-mask-image: radial-gradient(circle at 50% 42%, #000 0%, transparent 78%);
  mask-image: radial-gradient(circle at 50% 42%, #000 0%, transparent 78%);
  opacity: 0.7;
}

.giris-yerlesim {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(360px, 420px);
  align-items: center;
  gap: clamp(32px, 5vw, 64px);
  width: 100%;
  max-width: 1120px;
  min-width: 0;
}

.giris-marka-alani {
  min-width: 0;
}

.giris-icerik {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-self: end;
  width: 100%;
  max-width: 420px;
  min-width: 0;
}

.giris-mobil-marka {
  display: none;
  align-items: center;
  gap: 10px;
  width: 100%;
  margin-bottom: 16px;
}

.giris-mobil-logo {
  width: 38px;
  height: 38px;
  object-fit: contain;
  flex-shrink: 0;
}

.giris-mobil-metin {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.giris-mobil-ad {
  font-size: 16px;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: var(--giris-metin);
}

.giris-mobil-vaat {
  margin: 0;
  font-size: 12px;
  line-height: 1.4;
  color: var(--giris-metin-2);
}

/* <960px: tek kolon; marka paneli yerine kompakt logo + vaat */
@media (max-width: 960px) {
  .giris-yerlesim {
    grid-template-columns: minmax(0, 1fr);
    max-width: 440px;
    gap: 0;
  }
  .giris-marka-alani {
    display: none;
  }
  .giris-icerik {
    justify-self: center;
  }
  .giris-mobil-marka {
    display: flex;
  }
  .giris-sayfasi {
    align-items: flex-start;
    padding-top: calc(20px + env(safe-area-inset-top));
  }
}

@media (max-width: 480px) {
  .giris-sayfasi {
    padding:
      calc(16px + env(safe-area-inset-top))
      calc(14px + env(safe-area-inset-right))
      calc(20px + env(safe-area-inset-bottom))
      calc(14px + env(safe-area-inset-left));
  }
}

/* Yüklenmiş PWA: durum çubuğu/notch için ek boşluk */
.giris-sayfasi.pwa-modu {
  padding-top: calc(12px + env(safe-area-inset-top));
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
}
</style>
