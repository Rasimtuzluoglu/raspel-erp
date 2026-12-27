<template>
  <div
    ref="ziliRef"
    class="bildirim-zili"
  >
    <Button
      ref="zilBtnRef"
      icon="pi pi-bell"
      class="p-button-rounded p-button-text p-button-sm"
      :title="$t('bildirim.baslik')"
      :aria-label="zilAriaEtiketi"
      aria-haspopup="dialog"
      :aria-expanded="panelAcik"
      @click.stop="panelAcikDegistir"
    />
    <span
      v-if="okunmamis"
      class="zil-sayac"
    >{{ okunmamis }}</span>

    <transition name="panel">
      <div
        v-if="panelAcik"
        ref="panelRef"
        class="bildirim-panel"
        :style="panelStil"
        role="dialog"
        :aria-label="$t('bildirim.baslik')"
        tabindex="-1"
        @click.stop
      >
        <span
          class="panel-ok"
          aria-hidden="true"
        />
        <div class="panel-baslik">
          <div class="panel-baslik-sol">
            <strong>{{ $t('bildirim.baslik') }}</strong>
            <span
              v-if="okunmamis > 0"
              class="panel-sayi"
              data-test="bildirim-panel-sayi"
            >{{ okunmamis }}</span>
          </div>
          <div class="panel-ayarlar">
            <Button
              icon="pi pi-sliders-h"
              class="p-button-sm p-button-text"
              :title="$t('bildirim.tercihler')"
              :aria-label="$t('bildirim.tercihler')"
              :aria-expanded="tercihPaneli"
              @click="tercihPaneli = !tercihPaneli"
            />
            <Button
              icon="pi pi-check"
              class="p-button-sm p-button-text"
              :title="$t('bildirim.temizle')"
              :aria-label="$t('bildirim.temizle')"
              @click="temizle"
            />
          </div>
        </div>
        <div class="panel-kaydir">
          <div
            v-if="tercihPaneli"
            class="tercih-paneli"
            data-test="zil-hizli-tercihler"
          >
            <div class="tercih-baslik">
              {{ $t('bildirim.hizliTercih') }}
            </div>
            <p
              v-if="tercihYukleniyor && !tercihYuklendi"
              class="tercih-bilgi"
              role="status"
            >
              {{ $t('common.loading') }}
            </p>
            <p
              v-else-if="tercihHata"
              class="tercih-hata"
              role="alert"
            >
              {{ tercihHata }}
            </p>
            <BildirimTercihListesi
              v-else
              varyant="zil"
              :otomatik-kaydet="true"
            />
            <p
              v-if="tercihKayitHata"
              class="tercih-hata"
              role="alert"
            >
              {{ tercihKayitHata }}
            </p>
          </div>
          <p
            v-if="temizleHata"
            class="panel-hata"
            role="alert"
            data-test="bildirim-temizle-hata"
          >
            {{ temizleHata }}
          </p>
          <div
            v-if="filtrelenmisBildirimler && filtrelenmisBildirimler.length === 0 && !tercihPaneli"
            class="panel-bos"
          >
            <span
              class="panel-bos-ikon"
              aria-hidden="true"
            >
              <i class="pi pi-inbox" />
            </span>
            <p>{{ $t('bildirim.yok') }}</p>
          </div>
          <div
            v-else-if="!tercihPaneli"
            class="panel-liste"
          >
            <button
              v-for="(b, i) in filtrelenmisBildirimler"
              :key="i"
              type="button"
              class="panel-item"
              @click="bildirimTikla(b)"
            >
              <span
                class="item-ikon"
                :class="ikonSinifi(b.tur)"
              >
                <i
                  :class="ikonSinifi(b.tur)"
                  aria-hidden="true"
                />
              </span>
              <span class="item-icerik">
                <strong>{{ b.baslik }}</strong>
                <span class="item-mesaj">{{ b.mesaj }}</span>
                <small>
                  <span
                    v-if="b.kullaniciAdi"
                    class="kullanici-adi"
                  >{{ b.kullaniciAdi }} · </span>
                  {{ formatTarih(b.tarih || b.olusturmaTarihi) }}
                </small>
              </span>
            </button>
          </div>
        </div>
        <div class="panel-alt">
          <Button
            :label="$t('bildirim.tumAyarlar')"
            icon="pi pi-cog"
            size="small"
            text
            class="p-button-sm"
            data-test="bildirim-tum-ayarlar"
            @click="tumAyarlaraGit"
          />
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { useWebSocket } from '../composables/useWebSocket.js'
import { useMasaustuBildirim } from '../composables/useMasaustuBildirim.js'
import { useBildirimTercihleri } from '../composables/useBildirimTercihleri.js'
import BildirimTercihListesi from './BildirimTercihListesi.vue'
import { useAuthStore } from '../stores/authStore.js'
import { bildirimAPI } from '../api/index.js'
import { formatGunSaat as formatTarih } from '../utils/format.js'

const router = useRouter()
const { t } = useI18n()
const authStore = useAuthStore()
const panelAcik = ref(false)
const tercihPaneli = ref(false)
const bildirimler = ref([])
const okunmamis = ref(0)
const temizleHata = ref('')
const ziliRef = ref(null)
const panelRef = ref(null)
const zilBtnRef = ref(null)
const panelStil = ref({})

const sinirla = (deger, min, max) => Math.max(min, Math.min(deger, max))

/**
 * Paneli zilin 10px ustune, zile bagli bir popover gibi konumlandirir.
 * Degerler CSS degiskeni olarak panele yazilir; CSS tarafi fallback tasir.
 */
const konumHesapla = () => {
  const dugme = zilDugmesi()
  if (!dugme?.getBoundingClientRect) return
  const vw = window.innerWidth
  const vh = window.innerHeight
  const bell = dugme.getBoundingClientRect()
  const sidebar = dugme.closest?.('.sidebar')
  const sidebarSol = sidebar?.getBoundingClientRect?.().left ?? 0
  const genislik = Math.min(360, vw - 24)
  const sol = Math.round(sinirla(sidebarSol + 12, 12, vw - genislik - 12))
  const alt = Math.round(Math.max(12, vh - bell.top + 10))
  const yukseklik = Math.round(Math.min(440, Math.max(180, bell.top - 10 - 12)))
  const okX = Math.round(
    sinirla(bell.left + bell.width / 2 - sol, 20, Math.max(20, genislik - 20))
  )
  panelStil.value = {
    '--panel-left': `${sol}px`,
    '--panel-bottom': `${alt}px`,
    '--panel-max-h': `${yukseklik}px`,
    '--panel-ok-x': `${okX}px`
  }
}

const panelYenidenKonumla = () => {
  if (panelAcik.value) konumHesapla()
}

const zilAriaEtiketi = computed(() =>
  okunmamis.value > 0
    ? t('bildirim.zilAria', { n: okunmamis.value })
    : t('common.notifications')
)

const zilDugmesi = () => zilBtnRef.value?.$el || zilBtnRef.value

const { sonBildirim } = useWebSocket()
const masaustu = useMasaustuBildirim()
const {
  tercihler,
  yukleniyor: tercihYukleniyor,
  yuklendi: tercihYuklendi,
  hata: tercihHata,
  kayitHata: tercihKayitHata,
  yukle: tercihleriYukle
} = useBildirimTercihleri()

const listeVerisiAl = (veri) => {
  if (Array.isArray(veri)) return veri
  if (Array.isArray(veri?.content)) return veri.content
  return []
}

const yukle = async () => {
  try {
    const [r, c] = await Promise.all([
      bildirimAPI.liste(),
      bildirimAPI.okunmamis()
    ])
    bildirimler.value = listeVerisiAl(r.data)
    okunmamis.value = c.data?.adet || 0
  } catch {
    /* empty */
  }
}

const panelKapat = (odagiGeriVer = false) => {
  panelAcik.value = false
  tercihPaneli.value = false
  if (odagiGeriVer) {
    nextTick(() => zilDugmesi()?.focus?.())
  }
}

const panelAcikDegistir = () => {
  if (panelAcik.value) {
    panelKapat()
    return
  }
  temizleHata.value = ''
  // Konum panel DOM'a girmeden once hesaplanir; ilk render'da ziplama olmaz.
  konumHesapla()
  panelAcik.value = true
  // Zil her acilista guncel tercihleri gostersin; hata olursa paylasilan
  // son durum korunur.
  tercihleriYukle({ zorla: true })
}

watch(panelAcik, async (acik) => {
  if (!acik) return
  await nextTick()
  panelRef.value?.focus?.()
})

const tumAyarlaraGit = () => {
  panelKapat()
  router.push({ path: '/hesap-ayarlari', query: { bolum: 'bildirimler' } })
}

const disariTiklamaHandler = (e) => {
  if (panelAcik.value && ziliRef.value && !ziliRef.value.contains(e.target)) {
    panelKapat()
  }
}

const panelTusHandler = (e) => {
  if (e.key === 'Escape' && panelAcik.value) {
    e.preventDefault()
    panelKapat(true)
  }
}

onMounted(() => {
  document.addEventListener('click', disariTiklamaHandler)
  document.addEventListener('keydown', panelTusHandler)
  window.addEventListener('resize', panelYenidenKonumla)
  yukle()
  tercihleriYukle({ zorla: true })
})

onUnmounted(() => {
  document.removeEventListener('click', disariTiklamaHandler)
  document.removeEventListener('keydown', panelTusHandler)
  window.removeEventListener('resize', panelYenidenKonumla)
})

const filtrelenmisBildirimler = computed(() =>
  listeVerisiAl(bildirimler.value).filter((b) => tercihler.value[b.tur] !== false)
)

watch(sonBildirim, (yeni) => {
  if (!yeni) return
  // Kişisel bildirim (kullaniciId > 0) yalnızca ilgili kullanıcıya gösterilir.
  const hedefKullanici = Number(yeni.kullaniciId) || 0
  const mevcutKullanici = Number(authStore.kullanici?.id) || 0
  if (hedefKullanici > 0 && hedefKullanici !== mevcutKullanici) return
  bildirimler.value.unshift(yeni)
  okunmamis.value++
  if (tercihler.value[yeni.tur] !== false) {
    masaustu.goster(yeni.baslik || t('bildirim.baslik'), yeni.mesaj || '')
  }
})

const ikonSinifi = (tur) => {
  const ikonlar = {
    STOK: 'pi pi-box',
    SIPARIS: 'pi pi-receipt',
    FATURA: 'pi pi-file',
    ODEME: 'pi pi-credit-card',
    TAKSILAT: 'pi pi-arrow-down',
    UYARI: 'pi pi-exclamation-triangle',
    INFO: 'pi pi-info-circle'
  }
  return ikonlar[tur] || ikonlar.INFO
}

const bildirimTikla = async (b) => {
  if (b.id) {
    try {
      await bildirimAPI.okundu(b.id)
      if (okunmamis.value > 0) okunmamis.value--
    } catch {
      /* empty */
    }
  }
  if (b.yonlendirme) router.push(b.yonlendirme)
  panelAcik.value = false
}

const temizle = async () => {
  temizleHata.value = ''
  try {
    await bildirimAPI.tumuOkundu()
  } catch (err) {
    // API basarisizsa yerel liste/sayi korunur; kullaniciya hata gosterilir.
    temizleHata.value = err?.response?.data?.message || t('bildirim.temizleHata')
    return
  }
  bildirimler.value = []
  okunmamis.value = 0
}
</script>

<style scoped>
.bildirim-zili {
  position: relative;
  display: inline-flex;
  align-items: center;
}
/* Yalnizca dogrudan tetikleyici (zil) butonu; panel icindeki butonlar kendi
   olculerini asagida tanimlar. */
.bildirim-zili > :deep(.p-button) {
  color: var(--text-primary);
}
.bildirim-zili > :deep(.p-button .p-button-icon) {
  color: var(--text-primary);
  font-size: var(--font-lg);
}
.zil-sayac {
  position: absolute;
  top: calc(-1 * var(--space-1));
  right: calc(-1 * var(--space-1));
  /* Kontrast: zemin `--danger-text`, metin `--bg-primary`; iki temada da AA. */
  background: var(--danger-text);
  color: var(--bg-primary);
  border-radius: var(--radius-pill);
  min-width: 18px;
  height: 18px;
  font-size: var(--font-xs);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: var(--weight-bold);
  padding: 0 var(--space-1);
  z-index: 3;
  border: 2px solid var(--bg-primary);
  animation: zil-sallanma 2.4s ease-in-out infinite;
  transform-origin: top center;
  pointer-events: none;
}
@keyframes zil-sallanma {
  0%,
  88%,
  100% {
    transform: rotate(0);
  }
  90% {
    transform: rotate(8deg);
  }
  93% {
    transform: rotate(-8deg);
  }
  96% {
    transform: rotate(4deg);
  }
  98% {
    transform: rotate(-4deg);
  }
}
.bildirim-panel {
  position: fixed;
  left: var(--panel-left, 12px);
  bottom: var(--panel-bottom, 70px);
  top: auto;
  z-index: var(--z-overlay);
  width: min(360px, calc(100vw - 24px));
  max-height: var(--panel-max-h, min(440px, calc(100vh - 90px)));
  /* Ust/alt sabit kalir, yalniz orta bolum kayar; centik disari tasabilsin. */
  display: flex;
  flex-direction: column;
  overflow: visible;
  background: var(--bg-card);
  border: 1px solid var(--line, var(--border));
  border-radius: var(--radius-panel);
  box-shadow: var(--elev-3);
  transform-origin: var(--panel-ok-x, 24px) 100%;
}
/* Zile bakan centik: elmasin alt yarisi gorunur, ust yarisi kart zeminine karisir. */
.panel-ok {
  position: absolute;
  left: var(--panel-ok-x, 24px);
  bottom: -6px;
  width: 12px;
  height: 12px;
  transform: translateX(-50%) rotate(45deg);
  background: var(--bg-card);
  border-right: 1px solid var(--line, var(--border));
  border-bottom: 1px solid var(--line, var(--border));
  border-bottom-right-radius: var(--radius-xs);
  pointer-events: none;
}
.panel-kaydir {
  flex: 0 1 auto;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
}
.panel-hata {
  margin: 0;
  padding: var(--space-3) var(--space-6);
  border-bottom: 1px solid var(--border);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-sm);
}
.panel-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-5) var(--space-6);
  border-bottom: 1px solid var(--border);
  flex-shrink: 0;
}
.panel-baslik-sol {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.panel-sayi {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 20px;
  height: 18px;
  padding: 0 var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
  line-height: 1;
}
.panel-ayarlar {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex-shrink: 0;
}
/* app.css `@layer app` icinde ve `!important` kullaniyor; scoped stiller
   unlayered oldugu icin katmanli `!important` karsisinda kaybeder. Panel
   butonlarini ayni katmana yazip app.css'teki genel `.p-button` dolgu
   kurallarini ozgullukle ezeriz. */
@layer app {
  /* Panel basligindaki ikon butonlari kompakt ama okunur kalsin. */
  .bildirim-panel .panel-ayarlar :deep(.p-button) {
    width: 30px !important;
    height: 30px !important;
    padding: 0 !important;
    display: inline-flex !important;
    align-items: center !important;
    justify-content: center !important;
    flex-shrink: 0;
  }
  .bildirim-panel .panel-ayarlar :deep(.p-button .p-button-icon) {
    font-size: var(--font-md) !important;
  }
  @media (pointer: coarse) {
    .bildirim-panel .panel-ayarlar :deep(.p-button) {
      width: var(--dokunma-hedef) !important;
      height: var(--dokunma-hedef) !important;
    }
  }
}
.tercih-paneli {
  padding: var(--space-5) var(--space-6);
}
.tercih-baslik {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-muted);
  margin-bottom: var(--space-3);
}
.tercih-hata {
  margin: var(--space-3) 0 0;
  color: var(--danger-text);
  font-size: var(--font-sm);
}
.tercih-bilgi {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.panel-baslik strong {
  font-size: var(--font-lg);
}
.panel-bos {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-4);
  text-align: center;
  padding: var(--space-7) var(--space-6);
  color: var(--text-secondary);
}
.panel-bos-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-muted);
}
.panel-bos-ikon i {
  font-size: var(--font-xl);
}
.panel-bos p {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.panel-liste {
  padding: var(--space-1) 0;
}
.panel-item {
  display: flex;
  gap: var(--space-5);
  width: 100%;
  padding: var(--space-4) var(--space-6);
  border: 0;
  border-bottom: 1px solid var(--border);
  background: transparent;
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-standard);
}
.panel-item:last-child {
  border-bottom: none;
}
.panel-item:hover {
  background: var(--bg-muted);
}
.panel-item:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.item-ikon {
  width: 34px;
  height: 34px;
  border-radius: var(--radius-md);
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-lg);
  color: var(--accent-text);
  background: var(--accent-soft-strong);
}
.item-ikon.pi-exclamation-triangle {
  color: var(--warning-text);
  background: var(--warning-soft);
}
.item-icerik {
  flex: 1;
  min-width: 0;
}
.item-icerik {
  display: block;
}
.item-icerik strong {
  display: block;
  font-size: var(--font-md);
}
.item-icerik .item-mesaj {
  display: block;
  margin: var(--space-1) 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.item-icerik small {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kullanici-adi {
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
}
.panel-alt {
  display: flex;
  justify-content: flex-end;
  flex-shrink: 0;
  padding: var(--space-3) var(--space-5);
  border-top: 1px solid var(--border);
}
/* Alt metin butonu icerige gore boyutlanir; etiket tek satirda tam gorunur. */
@layer app {
  .bildirim-panel .panel-alt :deep(.p-button) {
    width: auto !important;
    max-width: 100% !important;
    height: auto !important;
    min-height: 32px !important;
    padding: 6px 10px !important;
    display: inline-flex !important;
    align-items: center !important;
    gap: var(--space-1) !important;
  }
  .bildirim-panel .panel-alt :deep(.p-button-label) {
    white-space: nowrap !important;
    overflow: visible !important;
    text-overflow: clip !important;
    flex: 0 1 auto !important;
  }
}
.panel-enter-active,
.panel-leave-active {
  transition:
    opacity var(--dur-base) var(--ease-out),
    transform var(--dur-base) var(--ease-out);
}
.panel-enter-from,
.panel-leave-to {
  opacity: 0;
  transform: translateY(6px) scale(0.98);
}
@media (prefers-reduced-motion: reduce) {
  .zil-sayac {
    animation: none;
  }
  .panel-enter-active,
  .panel-leave-active {
    transition: none;
  }
}
</style>
