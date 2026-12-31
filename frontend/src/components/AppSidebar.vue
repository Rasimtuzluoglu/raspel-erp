<template>
  <aside
    ref="asideRef"
    class="sidebar"
    :class="{ 'mobil-acik': mobilMenuAcik }"
    @keydown="cekmeceKlavye"
  >
    <div class="sidebar-ust">
      <router-link
        to="/"
        class="brand"
      >
        <span class="brand-logolar">
          <img
            :src="URUN_LOGO_ICON"
            class="brand-raspel"
            alt="RasPel"
            loading="lazy"
          >
          <img
            v-if="sirketLogosu"
            :src="sirketLogosu"
            class="brand-logo"
            alt="logo"
            loading="lazy"
          >
        </span>
        <div class="brand-text">
          <span class="brand-title">RasPel</span>
          <span
            v-if="authStore.sirketAdi"
            class="brand-company"
          >{{ authStore.sirketAdi }}</span>
        </div>
      </router-link>
      <div class="sidebar-top-actions">
        <button
          ref="hamburgerBtn"
          type="button"
          class="hamburger-btn"
          :title="mobilMenuAcik ? $t('nav.menuKapat') : $t('nav.menuAc')"
          :aria-label="mobilMenuAcik ? $t('nav.menuKapat') : $t('nav.menuAc')"
          :aria-expanded="mobilMenuAcik"
          aria-controls="sidebar-menu"
          @click="mobilMenuAcik = !mobilMenuAcik"
        >
          <i
            :class="mobilMenuAcik ? 'pi pi-times' : 'pi pi-bars'"
            aria-hidden="true"
          />
        </button>
      </div>
    </div>

    <div
      id="sidebar-menu"
      ref="sidebarMenuEl"
      class="sidebar-menu"
    >
      <div
        v-if="favoriMenuler && favoriMenuler.length"
        class="menu-grup"
      >
        {{ $t('common.favorites') }}
      </div>
      <div
        v-for="m in favoriMenuler"
        :key="`favori-${m.path}`"
        class="menu-satir"
      >
        <router-link
          :to="m.path"
          :class="{ active: menuAktif(m.path) }"
          :title="$t(m.labelKey)"
        >
          <i
            :class="m.icon"
            aria-hidden="true"
          /><span>{{ $t(m.labelKey) }}</span>
        </router-link>
        <button
          type="button"
          class="pi pi-star menu-favori"
          :class="{ favori: isFav(m.path) }"
          :aria-label="isFav(m.path) ? $t('nav.favoridenCikar', { ad: $t(m.labelKey) }) : $t('nav.favoriEkle', { ad: $t(m.labelKey) })"
          :aria-pressed="isFav(m.path)"
          @click.prevent.stop="toggleFav(m.path)"
        />
      </div>

      <router-link
        v-if="!authStore.isDriver"
        to="/"
        :class="{ active: menuAktif('/') }"
        :title="$t('nav.dashboard')"
      >
        <i
          class="pi pi-home"
          aria-hidden="true"
        /><span>{{ $t('nav.dashboard') }}</span>
      </router-link>

      <button
        type="button"
        class="menu-grup gelismis-mod-btn"
        :aria-expanded="gelismisMod"
        @click="toggleGelismisMod"
      >
        <template v-if="gelismisMod">
          {{ $t('nav.temelMod') }} <i
            class="pi pi-chevron-up"
            aria-hidden="true"
          />
        </template>
        <template v-else>
          {{ $t('nav.gelismisMod') }} <i
            class="pi pi-chevron-down"
            aria-hidden="true"
          />
        </template>
      </button>

      <template
        v-for="(m, i) in gorunenMenuler"
        :key="m.path"
      >
        <button
          v-if="(!i || m.group !== gorunenMenuler[i - 1].group) && m.group"
          type="button"
          class="menu-grup menu-grup-toggle"
          :aria-expanded="!grupKapali(m.group)"
          @click="toggleGrup(m.group)"
        >
          {{ grupBasligi(m.group) }}
          <i
            class="pi menu-grup-ok"
            :class="grupKapali(m.group) ? 'pi-chevron-down' : 'pi-chevron-up'"
            aria-hidden="true"
          />
        </button>
        <div
          v-else-if="!i || m.group !== gorunenMenuler[i - 1].group"
          class="menu-grup"
          aria-hidden="true"
        />
        <div
          v-show="!grupKapali(m.group)"
          class="menu-satir"
        >
          <router-link
            :to="m.path"
            :class="{ active: menuAktif(m.path) }"
            :title="$t(m.labelKey)"
          >
            <i
              :class="m.icon"
              aria-hidden="true"
            /><span>{{ $t(m.labelKey) }}</span>
            <span
              v-if="m.path === '/onaylar' && onaySayisi"
              class="menu-sayac"
            >{{ onaySayisi }}</span>
            <span
              v-if="m.path === '/sohbet' && sohbetOkunmamis"
              class="menu-sayac"
            >{{ sohbetOkunmamis }}</span>
            <span
              v-if="m.path === '/ajanda' && ajandaGorevSayisi"
              class="menu-sayac"
            >{{ ajandaGorevSayisi }}</span>
            <!-- Suresi dolan/yaklasan sifre kasasi kayitlari icin uyari rozeti. -->
            <span
              v-if="m.path === '/sifre-kasasi' && sifreUyariSayisi"
              class="menu-sayac"
            >{{ sifreUyariSayisi }}</span>
          </router-link>
          <button
            type="button"
            class="pi pi-star menu-favori"
            :class="{ favori: isFav(m.path) }"
            :aria-label="isFav(m.path) ? $t('nav.favoridenCikar', { ad: $t(m.labelKey) }) : $t('nav.favoriEkle', { ad: $t(m.labelKey) })"
            :aria-pressed="isFav(m.path)"
            @click.prevent.stop="toggleFav(m.path)"
          />
        </div>
      </template>
    </div>

    <div class="sidebar-alt">
      <button
        type="button"
        class="sidebar-arama"
        :title="$t('common.search') + ' (Ctrl+K)'"
        aria-keyshortcuts="Control+K Meta+K"
        @click="$emit('open-search')"
      >
        <i
          class="pi pi-search"
          aria-hidden="true"
        />
        <span>{{ $t('common.search') }}</span>
        <kbd>Ctrl+K</kbd>
      </button>

      <div class="admin-card">
        <button
          v-if="authStore.sirketAdi || authStore.companyName"
          class="firma-secici"
          :title="$t('nav.sirketDegistirBaslik')"
          @click="sirketDegistirAc"
        >
          <i class="pi pi-building" />
          <span class="firma-secici-ad">{{ authStore.sirketAdi || authStore.companyName }}</span>
          <i class="pi pi-chevron-down firma-secici-ok" />
        </button>

        <SubeSecici class="sidebar-sube-secici" />

        <div class="admin-profile">
          <div class="admin-avatar">
            <img
              v-if="authStore?.kullanici?.avatarUrl"
              :src="authStore?.kullanici?.avatarUrl"
              :alt="authStore?.kullanici?.displayName"
              loading="lazy"
            >
            <span
              v-else
              class="avatar-fallback"
            >{{ authStore?.kullanici?.displayName?.charAt(0) || 'U' }}</span>
          </div>
          <div class="admin-info">
            <span class="admin-name">{{
              authStore?.kullanici?.displayName || authStore?.kullanici?.username || $t('nav.user')
            }}</span>
            <span class="admin-role">{{ authStore?.kullanici?.role || 'USER' }}</span>
          </div>
          <button
            class="icon-action-btn logout-icon-btn"
            :title="$t('auth.logout')"
            :aria-label="$t('auth.logout')"
            @click="cikis"
          >
            <i class="pi pi-sign-out" />
          </button>
        </div>

        <div class="admin-actions">
          <BildirimZili class="bildirim-zili-kapsayici" />
          <ThemeSwitcher />
          <button
            class="icon-action-btn"
            :class="{ 'sunum-acik': sunumAktif }"
            :title="sunumAktif ? $t('sunumModu.kapat') : $t('sunumModu.ac')"
            :aria-label="sunumAktif ? $t('sunumModu.kapat') : $t('sunumModu.ac')"
            :aria-pressed="sunumAktif"
            @click="sunumDegistir()"
          >
            <i :class="sunumAktif ? 'pi pi-eye-slash' : 'pi pi-eye'" />
          </button>
          <span
            v-if="sunumAktif"
            class="sunum-rozet"
            :title="$t('sunumModu.ipucu')"
          >
            <i class="pi pi-eye-slash" /> {{ $t('sunumModu.aktif') }}
          </span>
          <button
            class="icon-action-btn"
            :title="$t('nav.sifreDegistir')"
            :aria-label="$t('nav.sifreDegistir')"
            @click="$emit('open-password-modal')"
          >
            <i class="pi pi-lock" />
          </button>
          <button
            class="icon-action-btn"
            :title="$t('nav.hesapMakinesi')"
            :aria-label="$t('nav.hesapMakinesi')"
            @click="$emit('open-calculator')"
          >
            <i class="pi pi-calculator" />
          </button>
          <button
            class="icon-action-btn"
            :title="$t('nav.doviz')"
            :aria-label="$t('nav.doviz')"
            @click="$emit('open-currency')"
          >
            <i class="pi pi-money-bill" />
          </button>
          <button
            class="icon-action-btn"
            :title="$t('nav.araclar')"
            :aria-label="$t('nav.araclar')"
            :aria-expanded="aracAcik"
            @click="aracAcik = !aracAcik"
          >
            <i class="pi pi-ellipsis-h" />
          </button>
        </div>
        <div
          v-if="aracAcik"
          class="admin-tools"
        >
          <button
            class="icon-action-btn"
            :title="$t('nav.kdv')"
            @click="$emit('open-kdv')"
          >
            <i class="pi pi-percentage" />
          </button>
          <button
            class="icon-action-btn"
            :title="$t('nav.ibanDogrula')"
            :aria-label="$t('nav.ibanDogrula')"
            @click="$emit('open-iban')"
          >
            <i class="pi pi-credit-card" />
          </button>
          <button
            class="icon-action-btn"
            :title="$t('nav.taksit')"
            @click="$emit('open-taksit')"
          >
            <i class="pi pi-calendar" />
          </button>
          <button
            class="icon-action-btn"
            :title="$t('nav.karMarji')"
            @click="$emit('open-marj')"
          >
            <i class="pi pi-chart-line" />
          </button>
        </div>
      </div>

      <div class="sidebar-credit">
        RasPel Co.
      </div>
    </div>

    <AppDialog
      v-model:visible="sirketDialogAcik"
      :header="$t('nav.sirketDegistir')"
      :modal="true"
      :closable="!sirketDegistiriliyor"
      size="xs"
    >
      <div
        v-if="sirketSecenekleri.length === 0"
        class="sirket-degistir-bos"
      >
        <i class="pi pi-building" />
        <p>{{ $t('nav.sirketListesiYuklenemedi') }}</p>
      </div>
      <div
        v-else-if="sirketDegistiriliyor"
        class="sirket-degistir-bos"
      >
        <i class="pi pi-spin pi-spinner" />
        <p>{{ $t('nav.sirketDegistiriliyor') }}</p>
      </div>
      <div class="sirket-degistir-liste">
        <button
          v-for="s in sirketSecenekleri"
          :key="s.id"
          class="sirket-degistir-kart"
          :class="{ aktif: s.id === authStore.sirketId }"
          :disabled="sirketDegistiriliyor"
          @click="sirketDegistir(s)"
        >
          <div class="sirket-degistir-bilgi">
            <i class="pi pi-building" />
            <div>
              <span class="sirket-degistir-ad">{{ s.ad }}</span>
              <span
                v-if="s.vergiNo"
                class="sirket-degistir-vkn"
              >{{ $t('nav.vkn') }}: {{ s.vergiNo }}</span>
            </div>
          </div>
          <i
            v-if="s.id === authStore.sirketId"
            class="pi pi-check-circle sirket-degistir-aktif"
          />
          <i
            v-else
            class="pi pi-arrow-right"
          />
        </button>
      </div>
    </AppDialog>
  </aside>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/authStore.js'
import { onaySayilariAPI, sohbetAPI, sohbetOdaAPI, ajandaAPI, sifreKasaAPI } from '../api/index.js'
import { useMarka } from '../composables/useMarka.js'
import AppDialog from './AppDialog.vue'
import SubeSecici from './SubeSecici.vue'
import BildirimZili from './BildirimZili.vue'
import ThemeSwitcher from './ThemeSwitcher.vue'
import { safeGet, safeSet } from '../utils/safeStorage.js'
import { sidebarOgeleri, grupEtiketi } from '../config/navigasyon.js'
import { useTheme } from '../composables/useTheme.js'
import { useSunumModu } from '../composables/useSunumModu.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useI18n } from 'vue-i18n'

defineEmits([
  'open-search',
  'open-password-modal',
  'open-calculator',
  'open-currency',
  'open-kdv',
  'open-taksit',
  'open-marj',
  'open-iban',
  'open-tc'
])

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const { aktif: sunumAktif, degistir: sunumDegistir } = useSunumModu()
const toastBildirim = useToastBildirim()
const { t } = useI18n()

const { sirketLogosu, URUN_LOGO_ICON, yukle: markaYukle } = useMarka()

const mobilMenuAcik = ref(false)
const asideRef = ref(null)
const hamburgerBtn = ref(null)
const aracAcik = ref(false)
const gelismisMod = ref(safeGet('raspel_erp_gelismis_mod', false))
const sirketDialogAcik = ref(false)
const sirketSecenekleri = ref([])
const sirketDegistiriliyor = ref(false)

const sirketDegistirAc = async () => {
  sirketSecenekleri.value = await authStore.sirketlerim()
  sirketDialogAcik.value = true
}

// Sirket degisiminde API okuma onbellegi eski sirketin listelerini kisa sure
// gosterebiliyor (SW NetworkFirst, 5 dk). Tam yenilemeden ONCE SW'ye temizlik
// mesaji gonderilir ve yanit beklenir; boylece yeni sirket verisi ile eski
// yanit karismaz.
const apiOnbellegiTemizle = () =>
  new Promise((coz) => {
    if (typeof navigator === 'undefined' || !navigator.serviceWorker?.controller) {
      coz()
      return
    }
    const kanal = new MessageChannel()
    const bitir = () => coz()
    kanal.port1.onmessage = bitir
    try {
      navigator.serviceWorker.controller.postMessage({ type: 'CLEAR_API_CACHE' }, [kanal.port2])
    } catch {
      bitir()
    }
    // SW yanit vermezse yenilemeyi kilitleme.
    setTimeout(bitir, 800)
  })

const sirketDegistir = async (sirket) => {
  if (sirket.id === authStore.sirketId) {
    sirketDialogAcik.value = false
    return
  }
  sirketDegistiriliyor.value = true
  try {
    await authStore.sirketDegistir(sirket.id)
    sirketDialogAcik.value = false
    await apiOnbellegiTemizle()
    // Aktif şirket değişti; verilerin tazelenmesi için tam yenileme
    window.location.reload()
  } catch (err) {
    const mesaj = err?.response?.data?.message || err?.message || t('nav.sirketDegistirilemedi')
    toastBildirim.hata(mesaj)
  } finally {
    sirketDegistiriliyor.value = false
  }
}

const toggleGelismisMod = () => {
  gelismisMod.value = !gelismisMod.value
  safeSet('raspel_erp_gelismis_mod', gelismisMod.value)
}

// Rota değiştiğinde mobil menüyü kapat
watch(
  () => router.currentRoute.value.path,
  () => {
    mobilMenuAcik.value = false
  }
)

const { initTheme } = useTheme()

const favoriDeposu = safeGet('raspel_erp_favorites', [])
const favoriler = ref(Array.isArray(favoriDeposu) ? favoriDeposu : [])
watch(favoriler, (f) => safeSet('raspel_erp_favorites', f), { deep: true })

const toggleFav = (path) => {
  const idx = favoriler.value.indexOf(path)
  if (idx > -1) favoriler.value.splice(idx, 1)
  else favoriler.value.push(path)
}
const isFav = (path) => favoriler.value.includes(path)

const tumMenuler = sidebarOgeleri()

const gorunenMenuler = computed(() => {
  return tumMenuler.filter((m) => {
    if (m.path === '/') return false

    // Modül yetkisi: kullanıcının rolünde ilgili *_READ yetkisi yoksa menü
    // gösterilmez. (Yetkiler henüz yüklenmediyse hasPermission true döner.)
    if (m.permission && !authStore.hasPermission(m.permission)) return false

    if (authStore.isDriver) {
      const driverErisilebilir = ['/teslimatlar', '/saha-portali', '/sohbet', '/notlar', '/belgeler', '/hesap-ayarlari']
      if (!driverErisilebilir.includes(m.path)) return false
    }

    if (authStore.isSaha) {
      const sahaErisilebilir = [
        '/saha-portali',
        '/stoklar',
        '/sohbet',
        '/ajanda',
        '/belgeler',
        '/notlar',
        '/hesap-ayarlari'
      ]
      if (!sahaErisilebilir.includes(m.path)) return false
    }

    if (!gelismisMod.value && m.advanced) return false
    if (m.admin && !authStore.isAdmin) return false
    // Rolla sınırlı menüler (ör. bordro: ADMIN veya MUHASEBE).
    if (m.roller && !m.roller.includes(authStore?.kullanici?.role)) return false
    return true
  })
})

const favoriMenuler = computed(() =>
  tumMenuler.filter((m) =>
    favoriler.value.includes(m.path) &&
    (!m.admin || authStore?.kullanici?.role === 'ADMIN') &&
    (!m.permission || authStore.hasPermission(m.permission))
  )
)

// Menu kalabaligini azaltmak icin grup basliklari katlanabilir (tercih kalici).
const sidebarMenuEl = ref(null)
const kapaliGruplar = ref(safeGet('raspel_erp_kapali_gruplar', []))
const grupKapali = (k) => !!k && kapaliGruplar.value.includes(k)
// Grupsuz menu ogeleri icin grup anahtari yoktur; bos anahtarla t('')
// cagirmak vue-i18n'in "Not found '' key" uyarisini basiyordu. Bos baslik
// dondurerek uyariyi onler, DOM yapisini (bos .menu-grup ayirici) koruruz.
const grupBasligi = (grup) => {
  const anahtar = grupEtiketi(grup)
  return anahtar ? t(anahtar) : ''
}
const toggleGrup = (k) => {
  if (!k) return
  const idx = kapaliGruplar.value.indexOf(k)
  if (idx === -1) kapaliGruplar.value.push(k)
  else kapaliGruplar.value.splice(idx, 1)
  safeSet('raspel_erp_kapali_gruplar', kapaliGruplar.value)
  // Katlaninca icerik kisalir; kalan scroll konumu bos alan/scrollbar birakmasin.
  nextTick(() => {
    const el = sidebarMenuEl.value
    if (!el) return
    if (el.scrollHeight <= el.clientHeight) el.scrollTop = 0
    else if (el.scrollTop > el.scrollHeight - el.clientHeight) {
      el.scrollTop = Math.max(0, el.scrollHeight - el.clientHeight)
    }
  })
}

/**
 * Aktif menüyü en uzun yol eşleşmesine göre belirler. Böylece
 * /raporlar/karlilik-analizi açıkken /raporlar da aktif görünmez.
 */
const aktifYol = computed(() => {
  const yol = route.path
  let enIyi = yol === '/' ? '/' : ''
  for (const m of tumMenuler) {
    if (m.path !== '/' && (yol === m.path || yol.startsWith(m.path + '/')) && m.path.length > enIyi.length) {
      enIyi = m.path
    }
  }
  return enIyi
})

const menuAktif = (path) => aktifYol.value === path

const cikis = () => {
  authStore.cikisYap()
  router.push({ name: 'Giris' })
}

onMounted(() => {
  initTheme()
  // Şirket logosu (varsa) store üzerinden bir kez yüklenir.
  markaYukle()
  // Onay sayaçları yalnızca ofis kullanıcıları için anlamlıdır; şoför/saha
  // kullanıcılarında bu uçlar 403 döndürdüğü için hiç çağrılmaz.
  if (!authStore.isDriver && !authStore.isSaha) {
    onaySayisiniYukle()
    sifreUyariYukle()
  }
  // Faz 3.4: sohbet okunmamış ve ajanda görev rozetleri.
  rozetleriYukle()
  // Faz 8: başka odalarda gelen mesaj için rozet canlı kalsın (30 sn yoklama
  // + sohbet sayfasının gönderdiği olay). Böylece menüde bayat sayı kalmaz.
  rozetZamanlayici = setInterval(rozetleriYukle, 30000)
  window.addEventListener('raspel:sohbet-guncelle', rozetleriYukle)
  // Ajanda'da görev eklenip/güncellenip/silindiğinde rozet anında tazelensin.
  window.addEventListener('raspel:ajanda-guncelle', rozetleriYukle)
  // Mobil alt menüdeki "Daha fazla" öğesi menü çekmecesini bu olayla açar.
  window.addEventListener('raspel:menu-ac', menuCekmecesiniAc)
})

onUnmounted(() => {
  window.removeEventListener('raspel:menu-ac', menuCekmecesiniAc)
  window.removeEventListener('raspel:sohbet-guncelle', rozetleriYukle)
  window.removeEventListener('raspel:ajanda-guncelle', rozetleriYukle)
  if (rozetZamanlayici) {
    clearInterval(rozetZamanlayici)
    rozetZamanlayici = null
  }
})

const menuCekmecesiniAc = () => {
  mobilMenuAcik.value = true
}

// --- Mobil menu cekmecesi odak yonetimi ---
const gorunurEsya = (el) => {
  let dugum = el
  while (dugum && dugum.nodeType === 1) {
    if (dugum.hidden) return false
    if (dugum.style && (dugum.style.display === 'none' || dugum.style.visibility === 'hidden')) return false
    dugum = dugum.parentElement
  }
  return true
}

const cekmeceOdaklanabilirleri = () => {
  if (!asideRef.value) return []
  return Array.from(
    asideRef.value.querySelectorAll(
      'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'
    )
  ).filter(gorunurEsya)
}

const cekmeceKlavye = (e) => {
  if (!mobilMenuAcik.value) return
  if (e.key === 'Escape') {
    e.preventDefault()
    e.stopPropagation()
    mobilMenuAcik.value = false
    return
  }
  if (e.key !== 'Tab') return
  const odaklar = cekmeceOdaklanabilirleri()
  if (!odaklar.length) return
  const ilk = odaklar[0]
  const son = odaklar[odaklar.length - 1]
  const aktif = document.activeElement
  if (e.shiftKey) {
    if (aktif === ilk || !odaklar.includes(aktif)) {
      e.preventDefault()
      son.focus()
    }
  } else if (aktif === son || !odaklar.includes(aktif)) {
    e.preventDefault()
    ilk.focus()
  }
}

// Cekmece acilinca ilk gorunur menu ogesine, kapaninca hamburger dugmesine odaklan.
watch(mobilMenuAcik, async (acik, onceki) => {
  if (acik) {
    await nextTick()
    const ilk = Array.from(
      sidebarMenuEl.value?.querySelectorAll('a[href], button:not([disabled])') || []
    ).find(gorunurEsya)
    ;(ilk || hamburgerBtn.value)?.focus?.()
  } else if (onceki) {
    hamburgerBtn.value?.focus?.()
  }
})

const onaySayisi = ref(0)
const sohbetOkunmamis = ref(0)
const ajandaGorevSayisi = ref(0)
// Suresi dolan / yaklasan sifre kasasi kayitlari (uyari rozeti).
const sifreUyariSayisi = ref(0)
// Rozet uclari arka plan istekleridir; hata global toast firlatmasin.
const SESSIZ_ISTEK = { meta: { sessiz: true } }

const onaySayisiniYukle = async () => {
  try {
    const r = await onaySayilariAPI.get(SESSIZ_ISTEK)
    const d = r.data || {}
    onaySayisi.value = (d.izin || 0) + (d.satinalma || 0) + (d.siparis || 0)
  } catch {
    onaySayisi.value = 0
  }
}

// Sifre kasasi uyari rozeti. SAHA/DRIVER uc 403 alacagi icin
// cagrilmaz (onay sayaci ile ayni koruma).
const sifreUyariYukle = async () => {
  try {
    const r = await sifreKasaAPI.ozet(SESSIZ_ISTEK)
    sifreUyariSayisi.value = r.data?.uyari || 0
  } catch {
    sifreUyariSayisi.value = 0
  }
}

// Faz 3.4: sohbet okunmamış toplamı + ajanda açık görev sayısı.
// Faz 8/9: genel sohbet de sayılır; okuma işareti sunucuda tutulur ve rozet canlı tazelenir.
let rozetZamanlayici = null

// API bazi uclarda Page objesi ({content, totalElements}) dondurebilir;
// rozet hesaplari her iki sekilde de guvenli kalsin.
const veriDizisiAl = (veri) => {
  if (Array.isArray(veri)) return veri
  if (Array.isArray(veri?.content)) return veri.content
  return []
}

const rozetleriYukle = async () => {
  // Sekme arka plandayken periyodik yoklamayi atla (gereksiz istek yok).
  if (typeof document !== 'undefined' && document.hidden) return
  try {
    // Uc bagimsiz rozet istegi paralel; menude sirali uc tur bekleme olmasin.
    const [odaSonuc, genelSonuc, ajandaSonuc] = await Promise.allSettled([
      sohbetOdaAPI.odalar(SESSIZ_ISTEK),
      sohbetAPI.okunmamis(SESSIZ_ISTEK),
      ajandaAPI.gorevler(SESSIZ_ISTEK)
    ])
    let odaOkunmamis = 0
    if (odaSonuc.status === 'fulfilled') {
      const odalar = veriDizisiAl(odaSonuc.value?.data)
      odaOkunmamis = odalar.reduce((t, o) => t + (Number(o?.okunmamisSayisi) || 0), 0)
    }
    let genelOkunmamis = 0
    if (genelSonuc.status === 'fulfilled') {
      genelOkunmamis = Number(genelSonuc.value?.data?.okunmamis || 0)
    }
    sohbetOkunmamis.value = odaOkunmamis + genelOkunmamis
    if (ajandaSonuc.status === 'fulfilled') {
      const gorevler = veriDizisiAl(ajandaSonuc.value?.data)
      // Backend `durum` alanini dondurur (BEKLIYOR | TAMAMLANDI | IPTAL);
      // `tamamlandi` yoktur. Yalnizca acik gorevler rozete sayilir.
      ajandaGorevSayisi.value = gorevler.filter((g) =>
        g?.durum ? g.durum === 'BEKLIYOR' : g?.tamamlandi !== true
      ).length
    } else {
      ajandaGorevSayisi.value = 0
    }
  } catch {
    // Rozet yukleme hatasi sayfayi veya konsolu unhandled rejection ile bozmasin.
  }
}
</script>

<style scoped>
.menu-sayac {
  margin-left: auto;
  background: var(--red-700);
  color: var(--white);
  border-radius: var(--radius-pill);
  min-width: 20px;
  height: 20px;
  font-size: var(--font-xs);
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0 6px;
}

.firma-secici {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  width: 100%;
  min-height: var(--sidebar-kontrol-h);
  padding: 0 var(--space-3);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  transition:
    background-color var(--dur-fast) ease,
    border-color var(--dur-fast) ease;
}
.firma-secici:hover {
  background: var(--bg-card);
  border-color: var(--border-strong, var(--border));
}
.firma-secici i:first-child {
  color: var(--accent-text);
  font-size: var(--font-lg);
}
.firma-secici-ad {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: left;
}
.firma-secici-ok {
  font-size: var(--font-xs);
  color: var(--text-muted);
}

.sirket-degistir-liste {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.sirket-degistir-kart {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  width: 100%;
  padding: 12px;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-primary);
  cursor: pointer;
  transition: all 0.15s;
}
.sirket-degistir-kart:hover {
  border-color: var(--accent);
}
.sirket-degistir-kart.aktif {
  border-color: var(--accent);
  background: var(--accent-soft);
}
.sirket-degistir-bilgi {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.sirket-degistir-bilgi > i {
  color: var(--accent-text);
  font-size: var(--font-16);
}
.sirket-degistir-bilgi > div {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.sirket-degistir-ad {
  font-size: var(--font-13-5);
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.sirket-degistir-vkn {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.sirket-degistir-aktif {
  color: var(--success-text);
  font-size: var(--font-16);
}
.sirket-degistir-bos {
  text-align: center;
  padding: 24px;
  color: var(--text-muted);
}
.sirket-degistir-bos i {
  font-size: var(--font-3xl);
  display: block;
  margin-bottom: 8px;
}
@media (pointer: coarse) {
  .firma-secici {
    min-height: var(--dokunma-hedef);
  }
}
</style>
