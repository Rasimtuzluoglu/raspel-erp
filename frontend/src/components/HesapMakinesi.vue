<template>
  <Teleport to="body">
    <div
      v-if="visible"
      ref="panelEl"
      class="hesap-makinesi"
      role="dialog"
      aria-modal="false"
      :aria-label="baslik"
      tabindex="-1"
      :style="panelStili"
      data-test="hesap-makinesi"
      @keydown="klavyeTusu"
      @pointerdown="panelTiklandi"
    >
      <div
        class="calc-baslik"
        @pointerdown="surukleBasla"
      >
        <span class="calc-baslik-metin">{{ baslik }}</span>
        <button
          type="button"
          class="calc-kapat"
          data-panel-action
          data-test="hm-kapat"
          :aria-label="t('common.close')"
          :title="t('common.close')"
          @click="kapat"
        >
          <i
            class="pi pi-times"
            aria-hidden="true"
          />
        </button>
      </div>
      <div class="calc-display">
        <div class="calc-display-ust">
          <div class="calc-gecmis">
            {{ gecmis }}
          </div>
          <button
            type="button"
            class="calc-kopyala"
            data-panel-action
            data-test="hm-kopyala"
            :title="t('common.copy')"
            :aria-label="t('common.copy')"
            @click="kopyala"
          >
            <i
              class="pi pi-copy"
              aria-hidden="true"
            />
          </button>
        </div>
        <div
          class="calc-sonuc"
          data-test="hm-sonuc"
        >
          {{ display }}
        </div>
      </div>
      <div class="calc-keypad">
        <button
          type="button"
          class="calc-btn clear"
          data-test="hm-c"
          @click="temizle"
        >
          C
        </button>
        <button
          type="button"
          class="calc-btn clear"
          data-test="hm-ce"
          @click="sil"
        >
          CE
        </button>
        <button
          type="button"
          class="calc-btn operator"
          data-test="hm-yuzde"
          @click="yuzde"
        >
          %
        </button>
        <button
          type="button"
          class="calc-btn operator"
          data-test="hm-bol"
          @click="islem('/')"
        >
          &divide;
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-7"
          @click="rakam('7')"
        >
          7
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-8"
          @click="rakam('8')"
        >
          8
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-9"
          @click="rakam('9')"
        >
          9
        </button>
        <button
          type="button"
          class="calc-btn operator"
          data-test="hm-carp"
          @click="islem('*')"
        >
          &times;
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-4"
          @click="rakam('4')"
        >
          4
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-5"
          @click="rakam('5')"
        >
          5
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-6"
          @click="rakam('6')"
        >
          6
        </button>
        <button
          type="button"
          class="calc-btn operator"
          data-test="hm-eksi"
          @click="islem('-')"
        >
          &minus;
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-1"
          @click="rakam('1')"
        >
          1
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-2"
          @click="rakam('2')"
        >
          2
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-3"
          @click="rakam('3')"
        >
          3
        </button>
        <button
          type="button"
          class="calc-btn operator"
          data-test="hm-arti"
          @click="islem('+')"
        >
          +
        </button>
        <button
          type="button"
          class="calc-btn calc-sifir"
          data-test="hm-0"
          @click="rakam('0')"
        >
          0
        </button>
        <button
          type="button"
          class="calc-btn"
          data-test="hm-nokta"
          @click="rakam('.')"
        >
          .
        </button>
        <button
          type="button"
          class="calc-btn equals"
          data-test="hm-esittir"
          @click="hesapla"
        >
          =
        </button>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'

const props = defineProps({ visible: Boolean })
const emit = defineEmits(['update:visible'])
const { t } = useI18n()

const baslik = computed(() => t('nav.hesapMakinesi'))

const panelEl = ref(null)

// Konum: viewport koordinatlarinda px. localStorage'da yalnizca son konum
// tutulur; gizli mod/iframe gibi ortamlarda erisim hata verebilir, sessizce yut.
const KONUM_ANAHTARI = 'raspel_hesap_makinesi_konum'
const KENAR_BOSLUK = 16
const VARSAYILAN_GENISLIK = 320
const VARSAYILAN_YUKSEKLIK = 420

const konum = ref({ x: 0, y: 0 })

const panelStili = computed(() => ({
  left: `${konum.value.x}px`,
  top: `${konum.value.y}px`
}))

const panelOlculeri = () => {
  const kutu = panelEl.value?.getBoundingClientRect?.()
  return {
    genislik: kutu && kutu.width > 0 ? kutu.width : VARSAYILAN_GENISLIK,
    yukseklik: kutu && kutu.height > 0 ? kutu.height : VARSAYILAN_YUKSEKLIK
  }
}

const sinirla = (x, y) => {
  const vw = window.innerWidth || 1024
  const vh = window.innerHeight || 768
  const { genislik, yukseklik } = panelOlculeri()
  const enBuyukX = Math.max(KENAR_BOSLUK, vw - genislik - KENAR_BOSLUK)
  const enBuyukY = Math.max(KENAR_BOSLUK, vh - yukseklik - KENAR_BOSLUK)
  return {
    x: Math.min(Math.max(x, KENAR_BOSLUK), enBuyukX),
    y: Math.min(Math.max(y, KENAR_BOSLUK), enBuyukY)
  }
}

const kayitliKonumOku = () => {
  try {
    const ham = localStorage.getItem(KONUM_ANAHTARI)
    if (!ham) return null
    const k = JSON.parse(ham)
    if (!k || !Number.isFinite(k.x) || !Number.isFinite(k.y)) return null
    return { x: k.x, y: k.y }
  } catch {
    return null
  }
}

const kayitliKonumYaz = () => {
  try {
    localStorage.setItem(KONUM_ANAHTARI, JSON.stringify(konum.value))
  } catch {
    /* depolama kapali olabilir */
  }
}

const baslangicKonumu = () => {
  const vw = window.innerWidth || 1024
  const vh = window.innerHeight || 768
  const { genislik, yukseklik } = panelOlculeri()
  return sinirla(vw - genislik - KENAR_BOSLUK, vh - yukseklik - KENAR_BOSLUK)
}

const konumAyarla = () => {
  const kayitli = kayitliKonumOku()
  konum.value = kayitli ? sinirla(kayitli.x, kayitli.y) : baslangicKonumu()
}

const yenidenBoyutlandir = () => {
  konum.value = sinirla(konum.value.x, konum.value.y)
}

// Surukleme: basliktan pointer (fare + dokunma) ile tasima.
let surukleme = null

const surukleBasla = (e) => {
  if (e.button !== undefined && e.button !== 0) return
  if (e.target?.closest?.('[data-drag-ignore]')) return
  surukleme = {
    baslangicX: e.clientX,
    baslangicY: e.clientY,
    x: konum.value.x,
    y: konum.value.y,
    pointerId: e.pointerId
  }
  window.addEventListener('pointermove', surukleHareket)
  window.addEventListener('pointerup', surukleBitir)
  window.addEventListener('pointercancel', surukleBitir)
  e.preventDefault?.()
}

const surukleHareket = (e) => {
  if (!surukleme) return
  if (surukleme.pointerId != null && e.pointerId != null && e.pointerId !== surukleme.pointerId) return
  konum.value = sinirla(
    surukleme.x + (e.clientX - surukleme.baslangicX),
    surukleme.y + (e.clientY - surukleme.baslangicY)
  )
}

const surukleBitir = (e) => {
  if (!surukleme) return
  if (surukleme.pointerId != null && e.pointerId != null && e.pointerId !== surukleme.pointerId) return
  surukleme = null
  window.removeEventListener('pointermove', surukleHareket)
  window.removeEventListener('pointerup', surukleBitir)
  window.removeEventListener('pointercancel', surukleBitir)
  kayitliKonumYaz()
}

// Panel govdesine (buton disina) tiklaninca odak panelde kalsin; boylece
// klavyeyle rakam girmeye devam edilebilir.
const panelTiklandi = (e) => {
  if (e.target?.closest?.('button')) return
  panelEl.value?.focus?.({ preventScroll: true })
}

let oncekiOdak = null
const acilisHazirla = () => {
  oncekiOdak = document.activeElement instanceof HTMLElement ? document.activeElement : null
  konumAyarla()
  nextTick(() => {
    konumAyarla()
    panelEl.value?.focus?.({ preventScroll: true })
  })
}

const odagiGeriVer = () => {
  const aktif = document.activeElement
  const odakPanelde = panelEl.value && aktif && panelEl.value.contains(aktif)
  if ((odakPanelde || aktif === document.body || aktif == null) && oncekiOdak?.isConnected) {
    try {
      oncekiOdak.focus?.({ preventScroll: true })
    } catch {
      /* ignore */
    }
  }
}

watch(
  () => props.visible,
  (v) => {
    if (v) acilisHazirla()
  }
)

onMounted(() => {
  window.addEventListener('resize', yenidenBoyutlandir)
  if (props.visible) {
    acilisHazirla()
  } else {
    konumAyarla()
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', yenidenBoyutlandir)
  window.removeEventListener('pointermove', surukleHareket)
  window.removeEventListener('pointerup', surukleBitir)
  window.removeEventListener('pointercancel', surukleBitir)
  surukleme = null
  odagiGeriVer()
})

const display = ref('0')
const gecmis = ref('')
let current = ''
let previous = ''
let op = ''
let yeniSayi = true

const rakam = (n) => {
  if (yeniSayi) {
    current = n
    yeniSayi = false
  } else {
    current += n
  }
  display.value = current
}

const islem = (o) => {
  if (op && !yeniSayi) hesapla()
  previous = current
  op = o
  yeniSayi = true
  gecmis.value = previous + ' ' + op
}

const hesapla = () => {
  if (!op || !previous) return
  const a = parseFloat(previous)
  const b = parseFloat(current || previous)
  let sonuc = 0
  if (op === '+') sonuc = a + b
  else if (op === '-') sonuc = a - b
  else if (op === '*') sonuc = a * b
  else if (op === '/') sonuc = b !== 0 ? a / b : 0
  gecmis.value = previous + ' ' + op + ' ' + (current || previous) + ' ='
  display.value = String(Number(sonuc.toFixed(10)))
  current = display.value
  previous = ''
  op = ''
  yeniSayi = true
}

const temizle = () => {
  current = ''
  previous = ''
  op = ''
  display.value = '0'
  gecmis.value = ''
  yeniSayi = true
}
const sil = () => {
  if (!yeniSayi && current.length > 1) current = current.slice(0, -1)
  else {
    current = ''
    display.value = '0'
  }
  display.value = current || '0'
}
const yuzde = () => {
  if (current) {
    display.value = String(parseFloat(current) / 100)
    current = display.value
  }
}

const kopyala = async () => {
  try {
    await navigator.clipboard.writeText(display.value)
  } catch {
    /* ignore */
  }
}

const kapat = () => {
  emit('update:visible', false)
}

// Klavye yalnizca panel odakliyken (panel veya panel ici bir ogede odak
// varken) calisir. Document seviyesinde capture dinleyici YOKTUR; arka
// plandaki input/select/textarea/contenteditable'a yazmayi hicbir sekilde
// engellemez.
const klavyeTusu = (e) => {
  if (!props.visible) return
  const k = e.key
  const hedefAksiyon = e.target?.closest?.('[data-panel-action]')
  if (hedefAksiyon && (k === 'Enter' || k === ' ')) return
  if (k === 'Escape') {
    e.stopPropagation()
    kapat()
    return
  }
  let islendi = true
  if (k >= '0' && k <= '9') {
    e.preventDefault()
    rakam(k)
  } else if (k === '.') {
    e.preventDefault()
    rakam('.')
  } else if (k === '+') {
    e.preventDefault()
    islem('+')
  } else if (k === '-') {
    e.preventDefault()
    islem('-')
  } else if (k === '*') {
    e.preventDefault()
    islem('*')
  } else if (k === '/') {
    e.preventDefault()
    islem('/')
  } else if (k === 'Enter' || k === '=') {
    e.preventDefault()
    hesapla()
  } else if (k === 'Backspace') {
    e.preventDefault()
    sil()
  } else if (k === 'c' || k === 'C') {
    e.preventDefault()
    temizle()
  } else if (k === '%') {
    e.preventDefault()
    yuzde()
  } else {
    islendi = false
  }
  // Islenen tuslarda global kisayollara (orn. sayfa arama) sizmasini engelle.
  if (islendi) e.stopPropagation()
}
</script>

<style scoped>
.hesap-makinesi {
  position: fixed;
  z-index: var(--z-overlay);
  width: min(320px, calc(100vw - var(--space-8) - var(--space-3)));
  max-height: calc(100vh - var(--space-8) - var(--space-3));
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding: var(--space-5);
  background: var(--bg-card);
  color: var(--text-primary);
  border: 1px solid var(--border);
  border-radius: var(--radius-panel);
  box-shadow: var(--surface-shadow-lg);
  overflow: auto;
  pointer-events: auto;
}
.hesap-makinesi:focus {
  outline: none;
}
.hesap-makinesi:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.calc-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  min-height: var(--dokunma-hedef);
  cursor: grab;
  user-select: none;
  touch-action: none;
}
.calc-baslik:active {
  cursor: grabbing;
}
.calc-baslik-metin {
  font-size: var(--font-lg);
  font-weight: 600;
  letter-spacing: -0.01em;
  color: var(--text-secondary);
}
.calc-kapat {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  background: transparent;
  border: none;
  border-radius: var(--radius-md);
  color: var(--text-muted);
  cursor: pointer;
  font-size: var(--font-lg);
  transition: background-color 0.15s ease-out, color 0.15s ease-out;
}
.calc-kapat:hover {
  background: color-mix(in srgb, var(--slate-400) 12%, transparent);
  color: var(--text-primary);
}
.calc-display {
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-5) var(--space-6);
  text-align: right;
  margin-bottom: var(--space-5);
  min-height: 64px;
}
.calc-display-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}
.calc-gecmis {
  font-size: var(--font-xs);
  color: var(--text-muted);
  min-height: 18px;
  flex: 1;
}
.calc-kopyala {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  background: transparent;
  border: none;
  border-radius: var(--radius-md);
  color: var(--text-muted);
  cursor: pointer;
  padding: var(--space-1);
  font-size: var(--font-lg);
  transition: color 0.15s ease-out, background-color 0.15s ease-out;
}
.calc-kopyala:hover {
  color: var(--accent-text);
  background: color-mix(in srgb, var(--slate-400) 12%, transparent);
}
.calc-sonuc {
  font-size: var(--font-3xl);
  font-weight: 700;
  font-family: monospace;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.calc-keypad {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-2);
}
.calc-btn {
  min-height: var(--dokunma-hedef);
  padding: var(--space-5) var(--space-3);
  font-size: var(--font-16);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
  color: var(--text-primary);
  cursor: pointer;
  font-weight: 600;
  transition: background-color 0.15s ease-out, border-color 0.15s ease-out;
}
.calc-btn:hover {
  background: color-mix(in srgb, var(--slate-400) 12%, transparent);
}
.calc-btn.operator {
  background: var(--accent-soft-strong);
  color: var(--accent-text);
  border-color: var(--accent-border);
}
.calc-btn.operator:hover {
  background: var(--accent-soft-strong);
}
.calc-btn.equals {
  background: var(--accent);
  color: var(--accent-contrast);
  border-color: var(--accent);
}
.calc-btn.equals:hover {
  background: var(--accent-hover);
}
.calc-btn.clear {
  background: var(--bg-secondary);
  color: var(--text-muted);
}
.calc-sifir {
  grid-column: span 2;
}
</style>
