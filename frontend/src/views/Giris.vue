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
          ref="formKarti"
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
import { useTheme } from '../composables/useTheme.js'
import GirisAcilis from '../components/GirisAcilis.vue'
import GirisMarkaPaneli from '../components/GirisMarkaPaneli.vue'
import GirisFormKarti from '../components/GirisFormKarti.vue'
import GirisAltBilgi from '../components/GirisAltBilgi.vue'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const { sirketPaletiUygula } = useTheme()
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
const formKarti = ref(null)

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
  try {
    const sonuc = await router.push(hedefYol())
    // Yonlendirme tamamlanmadiysa (iptal/hata) form butonu kilitli kalmasin;
    // hedefe gidildiginde bilesen zaten unmount olur.
    if (sonuc && typeof sonuc === 'object' && 'type' in sonuc) {
      formKarti.value?.girisDurumunuSifirla?.()
    }
  } catch {
    formKarti.value?.girisDurumunuSifirla?.()
  }
}

// Giris ekranindayken oturum sonrasi acilacak kabuk ve Dashboard chunk'larini
// bos zamanda onden indir; boylece ilk yonlendirme chunk beklemez.
const sonrakiEkranlariOnYukle = () => {
  import('../components/AppKabuk.vue').catch(() => {})
  import('./Dashboard.vue').catch(() => {})
}

const bosaZamandaOnYukle = () => {
  if (typeof window === 'undefined') return
  if (typeof window.requestIdleCallback === 'function') {
    window.requestIdleCallback(() => sonrakiEkranlariOnYukle(), { timeout: 3000 })
  } else {
    setTimeout(sonrakiEkranlariOnYukle, 800)
  }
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

  // Son girilen sirketin paletini hemen uygula; kullanici acikca renk
  // sectiyse sirketPaletiUygula ona dokunmaz.
  const sonSirketId = localStorage.getItem('raspel_erp_son_sirket')
  if (sonSirketId != null && sonSirketId !== '') {
    sirketPaletiUygula(sonSirketId)
  }

  if (authStore.isLoggedIn) {
    acilisAktif.value = false
    router.push(hedefYol())
    return
  }

  bosaZamandaOnYukle()
})
</script>

<style scoped>
.giris-sayfasi {
  /* Giriş ekranı görsel dil tokenları — koyu ve açık tema buradan beslenir. */
  /* Aksan tokenlari runtime'daki --accent ailesine baglanir: kullanici rengi
     veya sirket paleti giris ekraninda da ayni sekilde gorunur. */
  --giris-aksan: var(--accent, var(--teal-700));
  --giris-aksan-parlak: var(--accent-text, var(--teal-300));
  --giris-aksan-koyu: var(--accent-hover, var(--teal-750));
  --giris-aksan-yumusak: var(--accent-soft, color-mix(in srgb, var(--accent, var(--teal-700)) 18%, transparent));
  --giris-aksan-yumusak-2: var(--accent-soft-strong, color-mix(in srgb, var(--accent, var(--teal-700)) 28%, transparent));
  --giris-aksan-kenar: var(--accent-border, color-mix(in srgb, var(--accent, var(--teal-700)) 40%, transparent));
  --giris-aksan-kenar-2: color-mix(in srgb, var(--accent, var(--teal-700)) 55%, transparent);
  --giris-aksan-halka: color-mix(in srgb, var(--accent, var(--teal-700)) 25%, transparent);
  --giris-buton-1: var(--accent, var(--teal-700));
  --giris-buton-2: var(--accent-hover, var(--teal-750));
  --giris-buton-metin: var(--accent-contrast, var(--white));
  --giris-tint-14: color-mix(in srgb, var(--accent) 14%, transparent);
  --giris-tint-16: color-mix(in srgb, var(--accent) 16%, transparent);
  --giris-tint-18: color-mix(in srgb, var(--accent) 18%, transparent);
  --giris-tint-25: color-mix(in srgb, var(--accent) 25%, transparent);
  --giris-tint-28: color-mix(in srgb, var(--accent) 28%, transparent);
  --giris-tint-30: color-mix(in srgb, var(--accent) 30%, transparent);
  --giris-tint-40: color-mix(in srgb, var(--accent) 40%, transparent);
  --giris-tint-50: color-mix(in srgb, var(--accent) 50%, transparent);
  --giris-tint-55: color-mix(in srgb, var(--accent) 55%, transparent);
  --giris-zemin-1: var(--ink-875);
  --giris-zemin-2: var(--slate-900);
  --giris-yuzey: color-mix(in srgb, var(--navy-900) 88%, transparent);
  --giris-yuzey-2: var(--navy-900);
  --giris-yuzey-3: var(--slate-875);
  --giris-yuzey-4: var(--navy-900);
  --giris-kenar: color-mix(in srgb, var(--slate-400) 16%, transparent);
  --giris-kenar-2: color-mix(in srgb, var(--slate-400) 22%, transparent);
  --giris-kenar-3: color-mix(in srgb, var(--slate-400) 32%, transparent);
  --giris-kenar-4: color-mix(in srgb, var(--slate-400) 24%, transparent);
  --giris-hover: color-mix(in srgb, var(--slate-400) 10%, transparent);
  --giris-metin: var(--slate-100);
  --giris-metin-2: var(--slate-300);
  --giris-metin-3: var(--slate-400);
  --giris-vurgu: color-mix(in srgb, var(--white) 3%, transparent);
  --giris-vurgu-2: color-mix(in srgb, var(--white) 6%, transparent);
  --giris-golge-renk: color-mix(in srgb, var(--black) 42%, transparent);
  --giris-hata-metin: var(--coral-300);
  --giris-hata-yumusak: color-mix(in srgb, var(--coral-400) 14%, transparent);
  --giris-hata-kenar: color-mix(in srgb, var(--coral-400) 36%, transparent);
  --giris-uyari: var(--amber-300);
  --giris-uyari-yumusak: color-mix(in srgb, var(--amber-400) 14%, transparent);
  --giris-uyari-kenar: color-mix(in srgb, var(--amber-400) 30%, transparent);
  --giris-basari: var(--emerald-300);
  --giris-radius: 16px;

  --text-primary: var(--giris-metin);
  --text-secondary: var(--giris-metin-2);
  --text-muted: var(--giris-metin-3);
  --bg-primary: var(--giris-zemin-2);
  --bg-card: var(--navy-900);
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
  /* Aksan/buton tokenlari tabandan (--accent) miras alinir; yalnizca
     yuzey/metin renkleri acik temaya uyarlanir. */
  --giris-zemin-1: var(--slate-25);
  --giris-zemin-2: var(--slate-60);
  --giris-yuzey: var(--white);
  --giris-yuzey-2: var(--white);
  --giris-yuzey-3: var(--slate-35);
  --giris-yuzey-4: var(--slate-45);
  --giris-kenar: color-mix(in srgb, var(--gray-925) 10%, transparent);
  --giris-kenar-2: var(--slate-150);
  --giris-kenar-3: color-mix(in srgb, var(--gray-925) 20%, transparent);
  --giris-kenar-4: color-mix(in srgb, var(--gray-925) 16%, transparent);
  --giris-hover: color-mix(in srgb, var(--gray-925) 5%, transparent);
  --giris-metin: var(--gray-925);
  --giris-metin-2: var(--slate-625);
  --giris-metin-3: var(--slate-525);
  --giris-vurgu: color-mix(in srgb, var(--white) 70%, transparent);
  --giris-vurgu-2: color-mix(in srgb, var(--white) 90%, transparent);
  --giris-golge-renk: color-mix(in srgb, var(--gray-925) 8%, transparent);
  --giris-hata-metin: var(--red-850);
  --giris-hata-yumusak: color-mix(in srgb, var(--red-750) 8%, transparent);
  --giris-hata-kenar: color-mix(in srgb, var(--red-750) 30%, transparent);
  --giris-uyari: var(--amber-850);
  --giris-uyari-yumusak: color-mix(in srgb, var(--amber-750) 10%, transparent);
  --giris-uyari-kenar: color-mix(in srgb, var(--amber-750) 28%, transparent);
  --giris-basari: var(--emerald-650);

  --text-primary: var(--giris-metin);
  --text-secondary: var(--giris-metin-2);
  --text-muted: var(--giris-metin-3);
  --bg-primary: var(--giris-zemin-2);
  --bg-card: var(--white);
  --border: var(--giris-kenar-2);
  --primary-color: var(--giris-aksan);
}

[data-theme='light'] .giris-mesh {
  background:
    radial-gradient(38% 44% at 20% 18%, color-mix(in srgb, var(--accent) 6%, transparent), transparent 70%),
    radial-gradient(42% 46% at 82% 24%, color-mix(in srgb, var(--gray-925) 3%, transparent), transparent 72%);
}

[data-theme='light'] .giris-grid {
  background-image:
    linear-gradient(color-mix(in srgb, var(--gray-925) 4%, transparent) 1px, transparent 1px),
    linear-gradient(90deg, color-mix(in srgb, var(--gray-925) 4%, transparent) 1px, transparent 1px);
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
    radial-gradient(38% 44% at 20% 18%, color-mix(in srgb, var(--accent) 12%, transparent), transparent 70%),
    radial-gradient(42% 46% at 82% 24%, color-mix(in srgb, var(--slate-400) 5%, transparent), transparent 72%);
}

.giris-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(color-mix(in srgb, var(--slate-400) 5%, transparent) 1px, transparent 1px),
    linear-gradient(90deg, color-mix(in srgb, var(--slate-400) 5%, transparent) 1px, transparent 1px);
  background-size: 52px 52px;
  -webkit-mask-image: radial-gradient(circle at 50% 42%, var(--black) 0%, transparent 78%);
  mask-image: radial-gradient(circle at 50% 42%, var(--black) 0%, transparent 78%);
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
  font-size: var(--font-16);
  font-weight: 800;
  letter-spacing: -0.02em;
  color: var(--giris-metin);
}

.giris-mobil-vaat {
  margin: 0;
  font-size: var(--font-xs);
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
