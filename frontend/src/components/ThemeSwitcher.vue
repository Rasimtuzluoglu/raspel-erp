<template>
  <div
    ref="wrapperRef"
    class="theme-switcher-wrapper"
  >
    <button
      ref="toggleRef"
      type="button"
      class="theme-toggle-btn"
      :title="$t('theme.settings')"
      :aria-label="$t('theme.settings')"
      aria-haspopup="dialog"
      :aria-expanded="menuAcik"
      :aria-controls="menuAcik ? 'theme-menu' : undefined"
      @click="menuAc"
    >
      <i
        :class="isDark ? 'pi pi-moon' : 'pi pi-sun'"
        class="theme-icon"
        aria-hidden="true"
      />
    </button>

    <!-- body'ye teleport: fixed konumlama, transform/backdrop-filter'li atalardan etkilenmez -->
    <Teleport to="body">
      <div
        v-if="menuAcik"
        id="theme-menu"
        ref="menuRef"
        class="theme-menu"
        role="dialog"
        :aria-label="$t('theme.settings')"
        :style="menuStil"
        @click.stop
      >
        <div class="menu-header">
          <span>{{ $t('theme.settings') }}</span>
          <button
            type="button"
            class="close-btn"
            :aria-label="$t('common.close')"
            @click="menuKapat()"
          >
            <i
              class="pi pi-times"
              aria-hidden="true"
            />
          </button>
        </div>

        <div class="menu-section">
          <label class="section-label">{{ $t('theme.mode') }}</label>
          <div class="mode-toggle-group">
            <button
              type="button"
              class="mode-btn"
              :class="{ active: !isDark && mode !== 'system' }"
              :aria-pressed="!isDark && mode !== 'system'"
              @click="applyMode('light')"
            >
              <i
                class="pi pi-sun"
                aria-hidden="true"
              /> {{ $t('theme.lightShort') }}
            </button>
            <button
              type="button"
              class="mode-btn"
              :class="{ active: isDark && mode !== 'system' }"
              :aria-pressed="isDark && mode !== 'system'"
              @click="applyMode('dark')"
            >
              <i
                class="pi pi-moon"
                aria-hidden="true"
              /> {{ $t('theme.darkShort') }}
            </button>
            <button
              type="button"
              class="mode-btn"
              :class="{ active: mode === 'system' }"
              :aria-pressed="mode === 'system'"
              :title="$t('theme.systemHint')"
              @click="applyMode('system')"
            >
              <i
                class="pi pi-desktop"
                aria-hidden="true"
              /> {{ $t('theme.systemShort') }}
            </button>
          </div>
        </div>

        <div class="menu-section">
          <label class="section-label">{{ $t('theme.accent') }}</label>
          <div class="color-options">
            <button
              v-for="p in paletler"
              :key="p.id"
              type="button"
              class="color-dot"
              :class="{ active: ayniRenk(etkinAksan, p.accent) }"
              :style="{ background: p.accent }"
              :title="p.label"
              :aria-label="p.label"
              :aria-pressed="ayniRenk(etkinAksan, p.accent)"
              @click="applyColor(p.accent)"
            />
            <label
              class="color-dot custom"
              :title="$t('theme.customColor')"
            >
              <input
                type="color"
                :value="etkinAksan"
                :aria-label="$t('theme.customColor')"
                @input="applyColor($event.target.value)"
              >
            </label>
          </div>
        </div>

        <div class="menu-section">
          <label class="section-label">{{ $t('theme.language') }}</label>
          <div class="mode-toggle-group">
            <button
              type="button"
              class="mode-btn"
              :class="{ active: aktifDil === 'tr' }"
              :aria-pressed="aktifDil === 'tr'"
              @click="dilDegistir('tr')"
            >
              {{ $t('hesapAyarlari.turkce') }}
            </button>
            <button
              type="button"
              class="mode-btn"
              :class="{ active: aktifDil === 'en' }"
              :aria-pressed="aktifDil === 'en'"
              @click="dilDegistir('en')"
            >
              English
            </button>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useTheme, TEMA_PALETLERI } from '../composables/useTheme.js'
import { useLocale } from '../composables/useLocale.js'

const { t } = useI18n()
const menuAcik = ref(false)
const wrapperRef = ref(null)
const toggleRef = ref(null)
const menuRef = ref(null)
const menuStil = ref({})
const { isDark, mode, etkinAksan, applyMode, applyColor, initTheme, disposeTheme } = useTheme()
const { aktifDil, dilDegistir } = useLocale()

const paletler = computed(() =>
  TEMA_PALETLERI.map((palet) => ({ ...palet, label: t(palet.labelKey) }))
)

const ayniRenk = (a, b) => String(a || '').toLowerCase() === String(b || '').toLowerCase()

const konumHesapla = () => {
  const rect = wrapperRef.value?.getBoundingClientRect()
  if (!rect) return
  const mh = menuRef.value ? menuRef.value.offsetHeight : 260
  const mw = menuRef.value ? menuRef.value.offsetWidth : 280
  menuStil.value = {
    position: 'fixed',
    top: Math.max(8, rect.top - mh - 8) + 'px',
    left: Math.min(Math.max(8, rect.left), Math.max(8, window.innerWidth - mw - 8)) + 'px',
    bottom: 'auto'
  }
}

const odakIlkKontrole = () => {
  const hedef = menuRef.value?.querySelector('.mode-btn') || menuRef.value?.querySelector('button, input')
  // preventScroll: odak, tarayicinin sayfayi odaklanan ogeye kaydirmasini engeller.
  hedef?.focus?.({ preventScroll: true })
}

const menuKapat = ({ odagaDon = false } = {}) => {
  if (!menuAcik.value) return
  menuAcik.value = false
  if (odagaDon) {
    nextTick(() => toggleRef.value?.focus?.({ preventScroll: true }))
  }
}

const menuAc = () => {
  if (menuAcik.value) {
    menuKapat()
    return
  }
  menuAcik.value = true
  // 1) Menu DOM'a eklenir; 2) konumHesapla'nin fixed stil degisikligi DOM'a
  // uygulanir; 3) ancak ondan sonra odak verilir. Aksi halde body sonundaki
  // menu normal akista odaklanip sayfayi sona kaydiriyordu.
  nextTick(() => {
    konumHesapla()
    nextTick(odakIlkKontrole)
  })
}

const disTiklaKapat = (e) => {
  const hedef = e.target
  if (hedef?.closest?.('.theme-switcher-wrapper') || hedef?.closest?.('.theme-menu')) return
  menuKapat()
}

const tusHandler = (e) => {
  if (e.key !== 'Escape' || !menuAcik.value) return
  e.preventDefault()
  e.stopPropagation()
  menuKapat({ odagaDon: true })
}

onMounted(() => {
  initTheme()
  window.addEventListener('click', disTiklaKapat)
  window.addEventListener('keydown', tusHandler)
})

onUnmounted(() => {
  window.removeEventListener('click', disTiklaKapat)
  window.removeEventListener('keydown', tusHandler)
  disposeTheme()
})
</script>

<style scoped>
.theme-switcher-wrapper {
  position: relative;
  display: inline-block;
}

.theme-toggle-btn {
  background: var(--bg-muted);
  border: 1px solid var(--border);
  color: var(--text-secondary);
  width: 44px;
  height: 44px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard);
}

.theme-toggle-btn:hover {
  background: var(--accent-soft-strong);
  border-color: var(--accent-text);
}

.theme-toggle-btn:focus-visible,
.close-btn:focus-visible,
.mode-btn:focus-visible,
.color-dot:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.color-dot.custom:focus-within {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}

.theme-icon {
  font-size: var(--font-xl);
  color: var(--warning-text);
}

.theme-menu {
  width: min(280px, calc(100vw - 16px));
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-5) var(--space-6);
  box-shadow: var(--elev-3);
  z-index: var(--z-menu);
}

.menu-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--font-md);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  margin-bottom: var(--space-5);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--border);
}

.close-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  min-height: 44px;
  padding: 0;
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
  opacity: 0.7;
}

.close-btn:hover {
  opacity: 1;
  background: var(--bg-muted);
}

.close-btn i {
  font-size: var(--font-md);
}

.menu-section {
  margin-bottom: var(--space-5);
}

.menu-section:last-child {
  margin-bottom: 0;
}

.section-label {
  display: block;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  text-transform: uppercase;
  color: var(--text-secondary);
  margin-bottom: var(--space-2);
}

.mode-toggle-group {
  display: flex;
  gap: var(--space-2);
  background: var(--bg-muted);
  padding: var(--space-1);
  border-radius: var(--radius-md);
  flex-wrap: wrap;
}

.mode-btn {
  flex: 1;
  min-height: 44px;
  padding: var(--space-2) var(--space-3);
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  transition:
    background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}

.mode-btn.active {
  background: var(--accent);
  color: var(--accent-contrast);
}

.color-options {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  padding-top: var(--space-1);
}

.color-dot {
  width: 44px;
  height: 44px;
  border-radius: var(--radius-pill);
  border: 2px solid transparent;
  cursor: pointer;
  transition:
    transform var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard);
}

.color-dot:hover {
  transform: scale(1.08);
}

.color-dot.active {
  border-color: var(--text-primary);
  box-shadow: 0 0 0 3px var(--accent-border);
}

.color-dot.custom {
  overflow: hidden;
  border-color: var(--border);
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.color-dot.custom input {
  width: 200%;
  height: 200%;
  margin: -25%;
  border: none;
  padding: 0;
  cursor: pointer;
  background: none;
}

@media (prefers-reduced-motion: reduce) {
  .theme-toggle-btn,
  .mode-btn,
  .color-dot {
    transition: none;
  }
  .color-dot:hover {
    transform: none;
  }
}
</style>
