<template>
  <div
    ref="wrapperRef"
    class="theme-switcher-wrapper"
  >
    <button
      class="theme-toggle-btn"
      :title="$t('theme.settings')"
      :aria-label="$t('theme.settings')"
      aria-haspopup="true"
      :aria-expanded="menuAcik"
      @click="menuAc"
    >
      <i
        :class="isDark ? 'pi pi-moon' : 'pi pi-sun'"
        class="theme-icon"
      />
    </button>

    <!-- body'ye teleport: fixed konumlama, transform/backdrop-filter'li atalardan etkilenmez -->
    <Teleport to="body">
      <div
        v-if="menuAcik"
        ref="menuRef"
        class="theme-menu"
        :style="menuStil"
        @click.stop
      >
        <div class="menu-header">
          <span>{{ $t('theme.settings') }}</span>
          <i
            class="pi pi-times close-btn"
            @click="menuAcik = false"
          />
        </div>

        <div class="menu-section">
          <label class="section-label">{{ $t('theme.mode') }}</label>
          <div class="mode-toggle-group">
            <button
              class="mode-btn"
              :class="{ active: !isDark && mode !== 'system' }"
              @click="applyMode('light')"
            >
              <i class="pi pi-sun" /> {{ $t('theme.lightShort') }}
            </button>
            <button
              class="mode-btn"
              :class="{ active: isDark && mode !== 'system' }"
              @click="applyMode('dark')"
            >
              <i class="pi pi-moon" /> {{ $t('theme.darkShort') }}
            </button>
            <button
              class="mode-btn"
              :class="{ active: mode === 'system' }"
              :title="$t('theme.systemHint')"
              @click="applyMode('system')"
            >
              <i class="pi pi-desktop" /> {{ $t('theme.systemShort') }}
            </button>
          </div>
        </div>

        <div class="menu-section">
          <label class="section-label">{{ $t('theme.accent') }}</label>
          <div class="color-options">
            <button
              v-for="c in colors"
              :key="c.name"
              class="color-dot"
              :class="{ active: accentColor === c.value }"
              :style="{ background: c.value }"
              :title="c.name"
              :aria-label="c.name"
              @click="applyColor(c.value)"
            />
            <label
              class="color-dot custom"
              :title="$t('theme.customColor')"
            >
              <input
                type="color"
                :value="accentColor"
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
              class="mode-btn"
              :class="{ active: aktifDil === 'tr' }"
              @click="dilDegistir('tr')"
            >
              Türkçe
            </button>
            <button
              class="mode-btn"
              :class="{ active: aktifDil === 'en' }"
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
import { useTheme } from '../composables/useTheme.js'
import { useLocale } from '../composables/useLocale.js'

const { t } = useI18n()
const menuAcik = ref(false)
const wrapperRef = ref(null)
const menuRef = ref(null)
const menuStil = ref({})
const { isDark, mode, accentColor, applyMode, applyColor, initTheme, disposeTheme } = useTheme()
const { aktifDil, dilDegistir } = useLocale()

const colors = computed(() => [
  { name: t('hesapAyarlari.renkPetrol'), value: '#0f766e' },
  { name: t('hesapAyarlari.renkOkyanus'), value: '#3b82f6' },
  { name: t('hesapAyarlari.renkZumrut'), value: '#10b981' },
  { name: t('hesapAyarlari.renkAsilMor'), value: '#8b5cf6' },
  { name: t('hesapAyarlari.renkAmber'), value: '#f59e0b' }
])

const menuAc = () => {
  menuAcik.value = !menuAcik.value
  if (menuAcik.value) {
    nextTick(() => {
      const rect = wrapperRef.value?.getBoundingClientRect()
      if (!rect) return
      const mh = menuRef.value ? menuRef.value.offsetHeight : 220
      const mw = menuRef.value ? menuRef.value.offsetWidth : 240
      menuStil.value = {
        position: 'fixed',
        top: Math.max(8, rect.top - mh - 8) + 'px',
        left: Math.min(Math.max(8, rect.left), Math.max(8, window.innerWidth - mw - 8)) + 'px',
        bottom: 'auto'
      }
    })
  }
}

const disTiklaKapat = (e) => {
  if (!e.target.closest('.theme-switcher-wrapper')) {
    menuAcik.value = false
  }
}

onMounted(() => {
  initTheme()
  window.addEventListener('click', disTiklaKapat)
})

onUnmounted(() => {
  window.removeEventListener('click', disTiklaKapat)
  disposeTheme()
})
</script>

<style scoped>
.theme-switcher-wrapper {
  position: relative;
  display: inline-block;
}

.theme-toggle-btn {
  background: rgba(148, 163, 184, 0.08);
  border: 1px solid rgba(148, 163, 184, 0.15);
  color: var(--text-secondary, #cbd5e1);
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.theme-toggle-btn:hover {
  background: var(--accent-soft-strong);
  border-color: var(--accent-text);
}

.theme-icon {
  font-size: 16px;
  color: #f59e0b;
}

.theme-menu {
  width: min(240px, calc(100vw - 16px));
  background: var(--bg-card, #1e293b);
  border: 1px solid var(--border, rgba(255, 255, 255, 0.15));
  border-radius: 12px;
  padding: 12px 16px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.4);
  z-index: 99999;
}

.menu-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border, rgba(255, 255, 255, 0.1));
}

.close-btn {
  cursor: pointer;
  font-size: 12px;
  opacity: 0.6;
}

.close-btn:hover {
  opacity: 1;
}

.menu-section {
  margin-bottom: 12px;
}

.section-label {
  display: block;
  font-size: var(--font-xs);
  font-weight: 600;
  text-transform: uppercase;
  color: var(--text-secondary, #94a3b8);
  margin-bottom: 6px;
}

.mode-toggle-group {
  display: flex;
  gap: 6px;
  background: rgba(0, 0, 0, 0.2);
  padding: 4px;
  border-radius: 8px;
  flex-wrap: wrap;
}

.mode-btn {
  flex: 1;
  padding: 6px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  transition: all 0.15s;
}

.mode-btn.active {
  background: var(--accent, var(--accent));
  color: #ffffff;
}

.color-options {
  display: flex;
  gap: 10px;
  justify-content: space-between;
  padding-top: 4px;
}

.color-dot {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 2px solid transparent;
  cursor: pointer;
  transition: all 0.15s;
}

.color-dot:hover {
  transform: scale(1.15);
}

.color-dot.active {
  border-color: #ffffff;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.4);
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
</style>
