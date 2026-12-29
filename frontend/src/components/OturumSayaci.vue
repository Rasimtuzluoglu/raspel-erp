<template>
  <div
    v-if="gorunur"
    class="oturum-sayaci"
    :class="{ kritik }"
    role="complementary"
    :aria-label="$t('auth.sessionTimer')"
  >
    <i
      class="pi pi-clock"
      aria-hidden="true"
    />
    <span
      class="oturum-sure"
      :aria-label="`${$t('auth.sessionTimer')}: ${kalanMetin}`"
      :title="$t('auth.sessionTimer')"
    >{{ kalanMetin }}</span>
    <button
      v-if="kritik"
      type="button"
      class="oturum-uzat-btn"
      :disabled="yukleniyor"
      :title="$t('auth.extendTooltip')"
      :aria-label="`${$t('auth.extend30')} — ${$t('auth.extendTooltip')}`"
      @click="uzat"
    >
      <i
        class="pi pi-plus"
        aria-hidden="true"
      />
      {{ $t('auth.extend30') }}
    </button>
    <!--
      Ekran okuyucu her saniye konusmasin: gorunen sayac artik canli bolge
      DEGIL. Yalnizca 10/5/1 dakika esiklerinde tek seferlik duyuru yapilir.
    -->
    <span
      class="sr-only"
      role="status"
    >{{ duyuru }}</span>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../stores/authStore.js'
import { oturumKalanHesapla, oturumKalanMetni } from '../utils/oturumSayaci.js'

const { t } = useI18n()
const authStore = useAuthStore()

const simdi = ref(Date.now())
const yukleniyor = ref(false)
let interval = null
let cikisYapildi = false

// Istemci saatiyle hesaplanmis yerel bitis varsa o kullanilir (sunucu saati
// sapmasindan etkilenmez); eski backend yanitlarinda `tokenExpiresAt`a dusulur.
const bitis = computed(() => authStore.oturumBitisYerel ?? authStore.tokenExpiresAt ?? null)
const hesap = computed(() => oturumKalanHesapla(bitis.value, simdi.value))
const kalanMs = computed(() => hesap.value.kalanMs)
const gorunur = computed(() => authStore.isLoggedIn && !!bitis.value && hesap.value.gecerli)
// Son 10 dakikada sayac kirmiziya doner.
const kritik = computed(() => kalanMs.value > 0 && kalanMs.value <= 10 * 60 * 1000)

const kalanMetin = computed(() => oturumKalanMetni(kalanMs.value))

// --- Esik duyurulari -------------------------------------------------------
// Kucukten buyuge; her esik yalnizca bir kez duyurulur. Daha kucuk bir esik
// atlanmissa (or. sayfa 4 dk kala acildi) yalnizca o esik duyurulur, ustundeki
// esikler "gecmis" sayilir.
const ESIKLER = [60, 300, 600]
const duyurulanEsik = new Set()
const duyuru = ref('')

const esikDuyur = () => {
  const kalanSn = Math.ceil(kalanMs.value / 1000)
  if (kalanSn <= 0) return
  const esik = ESIKLER.find((e) => kalanSn <= e && !duyurulanEsik.has(e))
  if (!esik) return
  ESIKLER.filter((e) => e >= esik).forEach((e) => duyurulanEsik.add(e))
  duyuru.value = t('auth.sessionExpiringIn', { n: Math.round(esik / 60) })
}

const duyurulariSifirla = () => {
  duyurulanEsik.clear()
  duyuru.value = ''
}

const uzat = async () => {
  if (yukleniyor.value) return
  yukleniyor.value = true
  try {
    await authStore.oturumUzat()
    simdi.value = Date.now()
    cikisYapildi = false
    duyurulariSifirla()
  } catch {
    /* hata global toast ile bildirilir */
  } finally {
    yukleniyor.value = false
  }
}

const tik = () => {
  simdi.value = Date.now()
  if (authStore.isLoggedIn && bitis.value && hesap.value.gecerli && kalanMs.value <= 0 && !cikisYapildi) {
    cikisYapildi = true
    authStore.cikisYap()
    if (!window.location.pathname.startsWith('/giris')) window.location.href = '/giris'
    return
  }
  esikDuyur()
}

// Oturum uzatildiginda/yeniden girildiginde esikler bastan sayilir.
watch(bitis, duyurulariSifirla)

onMounted(() => {
  interval = setInterval(tik, 1000)
})
onUnmounted(() => {
  if (interval) clearInterval(interval)
})
</script>

<style scoped>
.oturum-sayaci {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.oturum-sayaci .pi-clock {
  font-size: var(--font-xs);
}
.oturum-sure {
  /* Format degisiminde (23:59:59 <-> 6g 23sa) kapsul genisligi ziplamasin. */
  display: inline-block;
  min-width: 7ch;
  font-weight: 600;
  letter-spacing: 0.3px;
  text-align: right;
}
/* Kritik durumda sayac sabit konumda oldugu icin yari saydam zemin
   arkasindaki gradyanla karisinca kontrast denetimi guvenilir olmuyordu;
   opak yuzey + kirmizi kenarlik/metin hem okunur hem AA kontrastlidir. */
.oturum-sayaci.kritik {
  color: var(--danger-on-soft);
  background: var(--bg-card);
  border-color: var(--danger-border);
}
.oturum-uzat-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  border: 1px solid currentColor;
  background: transparent;
  color: inherit;
  border-radius: var(--radius-sm);
  padding: 1px 6px;
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
  line-height: 1.6;
}
.oturum-uzat-btn:hover:not(:disabled) {
  background: var(--bg-muted);
}
.oturum-uzat-btn:disabled {
  opacity: 0.5;
  cursor: default;
}
/* Dokunma hedefi: sayac mobilde alta indigi icin uzat butonu en az 44px. */
@media (max-width: 900px) {
  .oturum-uzat-btn {
    min-height: 44px;
    padding: 0 12px;
  }
}
</style>
