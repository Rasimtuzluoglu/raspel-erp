<template>
  <section
    class="panel-kart"
    :class="[
      `panel-kart--${boyut}`,
      {
        'panel-kart--sakin': azaltHareket,
        'panel-kart--hata': !!hata,
        'panel-kart--kompakt-baslik': kompaktBaslik
      }
    ]"
    :data-test="dataTest"
  >
    <header
      v-if="baslikVar"
      class="panel-kart-ust"
    >
      <div class="panel-kart-baslik-grubu">
        <span
          v-if="ikon"
          class="panel-kart-ikon"
          aria-hidden="true"
        >
          <i :class="ikon" />
        </span>
        <div class="panel-kart-metin">
          <slot name="baslik">
            <h2 class="panel-kart-baslik">
              {{ baslik }}
            </h2>
          </slot>
          <p
            v-if="altBaslik"
            class="panel-kart-alt-baslik"
          >
            {{ altBaslik }}
          </p>
        </div>
      </div>
      <div
        v-if="$slots.ust"
        class="panel-kart-sag"
      >
        <slot name="ust" />
      </div>
    </header>

    <div
      v-if="hata"
      class="panel-kart-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ hata }}</span>
    </div>

    <div
      v-else-if="yukleniyor"
      class="panel-kart-iskelet"
      aria-hidden="true"
    >
      <span class="panel-iskelet-satir panel-iskelet-satir--genis" />
      <span class="panel-iskelet-satir" />
      <span class="panel-iskelet-satir panel-iskelet-satir--kisa" />
    </div>

    <div
      v-else
      class="panel-kart-govde"
    >
      <slot />
    </div>

    <footer
      v-if="$slots.alt && !yukleniyor && !hata"
      class="panel-kart-alt"
    >
      <slot name="alt" />
    </footer>
  </section>
</template>

<script setup>
import { computed, useSlots } from 'vue'
import { useHareketAzaltma } from '../composables/useHareketAzaltma.js'

const props = defineProps({
  baslik: { type: String, default: '' },
  altBaslik: { type: String, default: '' },
  ikon: { type: String, default: '' },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: String, default: null },
  dataTest: { type: String, default: 'panel-kart' },
  /** `kompakt`: dashboard akis/liste kartlari (10/12px dolgu, basliklar ustte). */
  boyut: {
    type: String,
    default: 'standart',
    validator: (deger) => ['standart', 'kompakt'].includes(deger)
  },
  kompaktBaslik: { type: Boolean, default: false }
})

const slots = useSlots()
const { azaltHareket } = useHareketAzaltma()
const baslikVar = computed(() => !!(props.baslik || slots.baslik || slots.ust))
</script>

<style scoped>
.panel-kart {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  height: 100%;
  min-width: 0;
  padding: var(--space-6);
  border: 1px solid var(--surface-border, var(--border));
  border-radius: var(--radius-panel);
  background: var(--surface-bg, var(--bg-card));
  box-shadow: var(--surface-shadow);
  isolation: isolate;
  transition:
    border-color var(--dur-base) var(--ease-standard),
    box-shadow var(--dur-base) var(--ease-standard),
    transform var(--dur-base) var(--ease-standard);
}
.panel-kart::before {
  content: '';
  position: absolute;
  inset: 0 0 auto 0;
  height: 1px;
  background: var(--surface-top-line);
  opacity: 0.6;
  pointer-events: none;
}
.panel-kart:hover {
  border-color: var(--border-strong, var(--border));
  box-shadow: var(--surface-shadow);
  transform: none;
}
.panel-kart--kompakt {
  gap: var(--space-3);
  padding: var(--space-4) var(--space-5);
}
.panel-kart--kompakt:hover {
  transform: none;
  box-shadow: var(--surface-shadow);
}
.panel-kart--hata {
  border-color: var(--danger-border);
}
.panel-kart-ust {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  min-height: 24px;
}
.panel-kart--kompakt .panel-kart-ust,
.panel-kart--kompakt-baslik .panel-kart-ust {
  align-items: center;
  min-height: 0;
}
.panel-kart-baslik-grubu {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.panel-kart-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  border-radius: var(--radius-md);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
}
.panel-kart-metin {
  min-width: 0;
}
.panel-kart-baslik {
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xl);
  font-weight: 700;
  line-height: 1.2;
  color: var(--text-primary);
}
.panel-kart--kompakt-baslik .panel-kart-baslik {
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--text-muted);
  text-transform: uppercase;
}
.panel-kart-alt-baslik {
  margin: 2px 0 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xs);
  line-height: 1.3;
  color: var(--text-muted);
}
.panel-kart-sag {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-left: auto;
  flex-shrink: 0;
}
/* Kompakt basliklarda canli nokta / sayac rozeti baslik metninin hemen yaninda kalir. */
.panel-kart--kompakt-baslik .panel-kart-sag {
  margin-left: 0;
}
.panel-kart-govde {
  flex: 1 1 auto;
  min-width: 0;
}
.panel-kart--kompakt .panel-kart-govde {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.panel-kart-alt {
  display: flex;
  justify-content: flex-end;
  margin-top: auto;
  min-width: 0;
}
.panel-kart-hata {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-xs);
}
.panel-kart-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-1) 0;
}
.panel-iskelet-satir {
  display: block;
  width: 72%;
  height: 12px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  animation: panel-pulse 1.4s ease-in-out infinite;
}
.panel-iskelet-satir--genis {
  width: 100%;
  height: 56px;
  border-radius: var(--radius-sm);
}
.panel-iskelet-satir--kisa {
  width: 44%;
}
@keyframes panel-pulse {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.9;
  }
}
.panel-kart--sakin .panel-iskelet-satir {
  animation: none;
}
@media (prefers-reduced-motion: reduce) {
  .panel-iskelet-satir {
    animation: none;
  }
  .panel-kart {
    transition: none;
  }
  .panel-kart:hover {
    transform: none;
  }
}
@media (max-width: 600px) {
  .panel-kart:not(.panel-kart--kompakt) {
    padding: var(--space-5);
  }
}
</style>
