<template>
  <div
    v-if="gorunur"
    class="ipucu-balon"
    :class="{
      'ipucu-balon--kompakt': compact,
      'ipucu-balon--acik': acik
    }"
  >
    <i
      class="pi pi-lightbulb ipucu-ikon"
      aria-hidden="true"
    />
    <div class="ipucu-icerik">
      <div class="ipucu-ust">
        <strong>{{ baslik || $t('common.tip') }}</strong>
        <!-- Kompakt (mobil) varyantta ac/kapa; masaustunde govde zaten acik. -->
        <button
          v-if="compact"
          type="button"
          class="ipucu-ac-kapa"
          :aria-expanded="acik ? 'true' : 'false'"
          :aria-controls="icerikId"
          @click="acik = !acik"
        >
          <i
            class="pi"
            :class="acik ? 'pi-chevron-up' : 'pi-chevron-down'"
            aria-hidden="true"
          />
          <span class="sr-only">{{ acik ? $t('common.hide') : $t('common.show') }}</span>
        </button>
      </div>
      <p :id="icerikId">
        {{ metin }}
      </p>
    </div>
    <button
      class="ipucu-kapat"
      type="button"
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
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'

const props = defineProps({
  anahtar: { type: String, required: true },
  baslik: { type: String, default: '' },
  metin: { type: String, default: '' },
  /**
   * Kompakt varyant: mobilde tek satir ozet + ac/kapa, masaustunde mevcut
   * gorunum. Varsayilan false; diger kullanimlar etkilenmez.
   */
  compact: { type: Boolean, default: false }
})

const gorunur = ref(false)
// Kompakt varyantta govde varsayilan olarak kapali gelir.
const acik = ref(false)
const icerikId = computed(() => `ipucu-icerik-${props.anahtar}`)
const STORE_KEY = 'raspel_gosterilen_ipuclari'

onMounted(() => {
  try {
    const gosterilenler = JSON.parse(localStorage.getItem(STORE_KEY) || '[]')
    if (!gosterilenler.includes(props.anahtar) && !window.location.href.includes('yeni=0')) {
      gorunur.value = true
    }
  } catch {
    gorunur.value = true
  }
})

const kapat = () => {
  gorunur.value = false
  try {
    const gosterilenler = JSON.parse(localStorage.getItem(STORE_KEY) || '[]')
    if (!gosterilenler.includes(props.anahtar)) {
      gosterilenler.push(props.anahtar)
      localStorage.setItem(STORE_KEY, JSON.stringify(gosterilenler))
    }
  } catch {
    /* empty */
  }
}
</script>

<style scoped>
.ipucu-balon {
  display: flex;
  align-items: flex-start;
  gap: var(--space-4);
  padding: var(--space-5);
  margin-bottom: var(--space-6);
  background: var(--purple-soft);
  border: 1px solid var(--purple-border);
  border-radius: var(--radius-md);
  color: var(--text-primary);
}
.ipucu-ikon {
  color: var(--purple-on-soft);
  font-size: var(--font-lg);
  margin-top: 2px;
  flex-shrink: 0;
}
.ipucu-icerik {
  flex: 1;
  min-width: 0;
}
.ipucu-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}
.ipucu-icerik strong {
  font-size: var(--font-md);
  display: block;
  margin-bottom: 2px;
}
.ipucu-icerik p {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-secondary);
  line-height: 1.5;
}
.ipucu-kapat {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  margin: calc(-1 * var(--space-1)) calc(-1 * var(--space-2)) calc(-1 * var(--space-1)) 0;
  background: none;
  border: none;
  color: var(--text-muted);
  cursor: pointer;
  font-size: var(--font-xs);
  padding: 0;
  flex-shrink: 0;
  border-radius: var(--radius-pill);
}
.ipucu-kapat:hover {
  color: var(--text-primary);
}
.ipucu-kapat:focus-visible,
.ipucu-ac-kapa:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
/* Ac/kapa yalnizca kompakt varyantin mobil gorunumunde gorunur. */
.ipucu-ac-kapa {
  display: none;
  align-items: center;
  justify-content: center;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  margin-left: auto;
  padding: 0;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
}
.ipucu-ac-kapa:hover {
  color: var(--text-primary);
  border-color: var(--accent-border);
}
/* Acilis animasyonu yok: gorunurluk ilk boyamada kesin olsun (CLS/opacity riski). */
@media (max-width: 768px) {
  .ipucu-balon--kompakt {
    /* Ekranin yarisini kaplamasin: tek satir ozet + 44px dokunma hedefi. */
    padding: var(--space-3) var(--space-4);
    margin-bottom: var(--space-4);
    align-items: center;
  }
  .ipucu-balon--kompakt .ipucu-ikon {
    margin-top: 0;
  }
  .ipucu-balon--kompakt .ipucu-icerik strong {
    margin-bottom: 0;
  }
  .ipucu-balon--kompakt .ipucu-ac-kapa {
    display: inline-flex;
  }
  .ipucu-balon--kompakt .ipucu-icerik p {
    display: none;
    margin-top: var(--space-2);
  }
  .ipucu-balon--kompakt.ipucu-balon--acik .ipucu-icerik p {
    display: block;
  }
}
</style>
