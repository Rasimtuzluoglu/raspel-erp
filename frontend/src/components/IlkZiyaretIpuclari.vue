<template>
  <span
    ref="kokEl"
    class="ipucu-yardim"
  >
    <button
      ref="tetikEl"
      type="button"
      class="ipucu-tetik"
      :class="{ 'ipucu-tetik--yeni': yeniMi, 'ipucu-tetik--acik': acik }"
      :aria-expanded="acik ? 'true' : 'false'"
      :aria-controls="icerikId"
      :aria-label="baslik || $t('common.tip')"
      :title="baslik || $t('common.tip')"
      data-test="ilk-ziyaret-ipucu"
      @click.stop="acToggle"
    >
      <i
        class="pi pi-question-circle"
        aria-hidden="true"
      />
    </button>

    <!-- body'ye teleport: PageHeader mobil aksiyon cubugunun yatay
         kaydirmasi popover'i kirpmasin. -->
    <Teleport to="body">
      <transition name="ipucu-fade">
        <div
          v-if="acik"
          :id="icerikId"
          ref="panelEl"
          class="ipucu-panel"
          :class="{ 'ipucu-panel--kompakt': compact }"
          role="dialog"
          :aria-label="baslik || $t('common.tip')"
          tabindex="-1"
          :style="panelStil"
          @click.stop
          @keydown.esc.stop="kapat"
        >
          <div class="ipucu-ust">
            <span class="ipucu-ikon-alan">
              <i
                class="pi pi-lightbulb ipucu-ikon"
                aria-hidden="true"
              />
            </span>
            <strong class="ipucu-baslik">{{ baslik || $t('common.tip') }}</strong>
            <button
              type="button"
              class="ipucu-kapat"
              :title="$t('common.close')"
              :aria-label="$t('common.close')"
              @click="kapat"
            >
              <i
                class="pi pi-times"
                aria-hidden="true"
              />
            </button>
          </div>
          <p class="ipucu-metin">
            {{ metin }}
          </p>
        </div>
      </transition>
    </Teleport>
  </span>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({
  anahtar: { type: String, required: true },
  baslik: { type: String, default: '' },
  metin: { type: String, default: '' },
  /**
   * Geriye uyumluluk: eski bant varyantindan gelen `compact` prop'u korunur.
   * Yeni yardim popover'i her ekranda ayni kompakt tetikleyiciyi kullanir.
   */
  compact: { type: Boolean, default: false }
})

const STORE_KEY = 'raspel_gosterilen_ipuclari'
const goruldu = ref(true)
const acik = ref(false)
const kokEl = ref(null)
const tetikEl = ref(null)
const panelEl = ref(null)
const panelStil = ref({ position: 'fixed', left: '-9999px', top: '0', visibility: 'hidden' })
const icerikId = computed(() => `ipucu-icerik-${props.anahtar}`)
const yeniMi = computed(() => !goruldu.value)

const gorulenleriOku = () => {
  try {
    const liste = JSON.parse(localStorage.getItem(STORE_KEY) || '[]')
    return Array.isArray(liste) ? liste : []
  } catch {
    return []
  }
}

const gorulduIsaretle = () => {
  goruldu.value = true
  try {
    const liste = gorulenleriOku()
    if (!liste.includes(props.anahtar)) {
      liste.push(props.anahtar)
      localStorage.setItem(STORE_KEY, JSON.stringify(liste))
    }
  } catch {
    /* depolama kapaliysa popover yine acilir, isaret kalici olmaz */
  }
}

onMounted(() => {
  goruldu.value = gorulenleriOku().includes(props.anahtar)
})

const konumlandir = () => {
  const tetik = tetikEl.value?.getBoundingClientRect?.()
  if (!tetik) return
  const bosluk = 8
  const genislik = Math.min(340, window.innerWidth - bosluk * 2)
  const yukseklik = panelEl.value?.offsetHeight || 140
  let left = tetik.right - genislik
  left = Math.max(bosluk, Math.min(left, window.innerWidth - genislik - bosluk))
  const altBosluk = window.innerHeight - tetik.bottom - bosluk
  const ustBosluk = tetik.top - bosluk
  const asagi = altBosluk >= yukseklik || altBosluk >= ustBosluk
  const top = asagi ? tetik.bottom + bosluk : Math.max(bosluk, tetik.top - yukseklik - bosluk)
  panelStil.value = {
    position: 'fixed',
    left: `${Math.round(left)}px`,
    top: `${Math.round(top)}px`,
    width: `${Math.round(genislik)}px`,
    visibility: 'visible'
  }
}

const disariTiklandi = (olay) => {
  if (!acik.value) return
  if (kokEl.value?.contains?.(olay.target)) return
  if (panelEl.value?.contains?.(olay.target)) return
  kapat()
}

const tusBasildi = (olay) => {
  if (olay.key === 'Escape' && acik.value) kapat()
}

const pencereDegisti = (olay) => {
  if (!acik.value) return
  // Yatay aksiyon cubugunun kendi kaydirmasi popover'i kapatmasin; tetikleyici
  // hala gorunurdeyse popover yeni konuma tasinir.
  if (olay?.type === 'resize') {
    kapat()
    return
  }
  const tetik = tetikEl.value?.getBoundingClientRect?.()
  if (!tetik || tetik.bottom < 0 || tetik.top > window.innerHeight) {
    kapat()
    return
  }
  konumlandir()
}

onMounted(() => {
  document.addEventListener('pointerdown', disariTiklandi, true)
  document.addEventListener('keydown', tusBasildi)
  window.addEventListener('resize', pencereDegisti)
  window.addEventListener('scroll', pencereDegisti, true)
})

onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', disariTiklandi, true)
  document.removeEventListener('keydown', tusBasildi)
  window.removeEventListener('resize', pencereDegisti)
  window.removeEventListener('scroll', pencereDegisti, true)
})

const acToggle = async () => {
  if (acik.value) {
    kapat()
    return
  }
  acik.value = true
  gorulduIsaretle()
  await nextTick()
  konumlandir()
  panelEl.value?.focus?.({ preventScroll: true })
}

const kapat = () => {
  if (!acik.value) return
  acik.value = false
  tetikEl.value?.focus?.()
}
</script>

<style scoped>
.ipucu-yardim {
  position: relative;
  display: inline-flex;
  flex: 0 0 auto;
}
/* Tetikleyici PageHeader aksiyon cubugunda duran kompakt yardim dugmesi:
   yukseklik diger aksiyonlarla, hedef alani 44px. */
.ipucu-tetik {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  padding: 0;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-lg);
  cursor: pointer;
  transition:
    color var(--dur-fast) var(--ease-out),
    background var(--dur-fast) var(--ease-out),
    border-color var(--dur-fast) var(--ease-out);
}
@media (hover: hover) and (pointer: fine) {
  .ipucu-tetik:hover {
    background: var(--bg-secondary);
    border-color: var(--accent-border);
    color: var(--accent-text);
  }
}
.ipucu-tetik--acik {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.ipucu-tetik:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
/* Ilk ziyaret isareti: yardim bir kez acilana kadar kucuk aksan noktasi. */
.ipucu-tetik--yeni::after {
  content: '';
  position: absolute;
  top: 7px;
  right: 7px;
  width: 6px;
  height: 6px;
  border-radius: var(--radius-pill);
  background: var(--accent);
  box-shadow: 0 0 0 2px var(--bg-primary);
}
.ipucu-panel {
  z-index: var(--z-menu);
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  max-width: calc(100vw - 16px);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  color: var(--text-primary);
  box-shadow: var(--elev-2);
  outline: none;
}
.ipucu-panel:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.ipucu-panel--kompakt {
  gap: var(--space-2);
}
.ipucu-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.ipucu-ikon-alan {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  flex: 0 0 auto;
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--info-text);
}
.ipucu-ikon {
  font-size: var(--font-sm);
}
.ipucu-baslik {
  flex: 1 1 auto;
  min-width: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  line-height: 1.3;
  overflow-wrap: anywhere;
}
.ipucu-metin {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.55;
  color: var(--text-secondary);
}
.ipucu-kapat {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  margin: calc(-1 * var(--space-2)) calc(-1 * var(--space-2)) calc(-1 * var(--space-2)) 0;
  padding: 0;
  background: none;
  border: none;
  border-radius: var(--radius-pill);
  color: var(--text-muted);
  font-size: var(--font-xs);
  cursor: pointer;
  flex-shrink: 0;
  transition: color var(--dur-fast) var(--ease-out);
}
@media (hover: hover) and (pointer: fine) {
  .ipucu-kapat:hover {
    color: var(--text-primary);
    background: var(--bg-muted);
  }
}
.ipucu-kapat:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.ipucu-fade-enter-active,
.ipucu-fade-leave-active {
  transition:
    opacity var(--dur-fast) var(--ease-out),
    transform var(--dur-fast) var(--ease-out);
}
.ipucu-fade-enter-from,
.ipucu-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
@media (max-width: 640px) {
  .ipucu-panel {
    padding: var(--space-4);
  }
}
@media (prefers-reduced-motion: reduce) {
  .ipucu-tetik,
  .ipucu-kapat {
    transition: none;
  }
  .ipucu-fade-enter-active,
  .ipucu-fade-leave-active {
    transition: none;
  }
  .ipucu-fade-enter-from,
  .ipucu-fade-leave-to {
    transform: none;
  }
}
</style>
