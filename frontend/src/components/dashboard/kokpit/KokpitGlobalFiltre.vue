<template>
  <header
    class="kokpit-filtre"
    data-test="kokpit-global-filtre"
  >
    <div class="kokpit-filtre-baslik">
      <h1 class="kokpit-baslik">
        {{ t('dashboard.kokpitBaslik') }}
      </h1>
    </div>

    <div class="kokpit-kontroller">
      <div
        class="kokpit-donem"
        role="group"
        :aria-label="t('dashboard.kokpitDonem')"
      >
        <button
          v-for="secenek in DONEMLER"
          :key="secenek.kod"
          type="button"
          class="kokpit-donem-buton"
          :class="{ 'kokpit-donem-buton--aktif': donem === secenek.kod }"
          :aria-pressed="donem === secenek.kod"
          :data-test="`donem-${secenek.kod}`"
          @click="emit('update:donem', secenek.kod)"
        >
          {{ t(secenek.anahtar) }}
        </button>
      </div>

      <label class="kokpit-para">
        <span class="sr-only">{{ t('dashboard.kokpitParaBirimi') }}</span>
        <select
          class="kokpit-para-secim"
          name="paraBirimi"
          :value="paraBirimi"
          :aria-label="t('dashboard.kokpitParaBirimi')"
          data-test="para-birimi"
          @change="emit('update:paraBirimi', $event.target.value)"
        >
          <option
            v-for="birim in PARA_BIRIMLERI"
            :key="birim"
            :value="birim"
          >
            {{ birim }}
          </option>
        </select>
      </label>

      <button
        type="button"
        class="kokpit-canli"
        :class="{
          'kokpit-canli--kapali': !canli,
          'kokpit-canli--bekliyor': canli && !bagli
        }"
        :aria-pressed="canli"
        :aria-label="canliDurumEtiketi"
        :title="canliDurumBasligi"
        data-test="canli-durum"
        @click="emit('canli-degistir')"
      >
        <span
          class="kokpit-canli-nokta"
          aria-hidden="true"
        />
        {{ t('dashboard.kokpitCanli') }}
      </button>

      <button
        type="button"
        class="kokpit-ikon-buton"
        :aria-label="`${t('dashboard.yogunluk')}: ${yogunluk === 'ferah' ? t('dashboard.yogunlukFerah') : t('dashboard.yogunlukKompakt')}`"
        :title="yogunluk === 'ferah' ? t('dashboard.yogunlukKompakt') : t('dashboard.yogunlukFerah')"
        :aria-pressed="yogunluk === 'ferah'"
        data-test="kokpit-yogunluk"
        @click="emit('update:yogunluk', yogunluk === 'ferah' ? 'kompakt' : 'ferah')"
      >
        <i
          class="pi"
          :class="yogunluk === 'ferah' ? 'pi-align-justify' : 'pi-arrows-alt'"
          aria-hidden="true"
        />
      </button>

      <span
        v-if="sonGuncelleme"
        class="kokpit-guncelleme"
        data-test="son-guncelleme"
      >
        {{ t('dashboard.kokpitSonGuncelleme', { zaman: formatDateTime(sonGuncelleme) }) }}
      </span>

      <div class="kokpit-islemler">
        <button
          type="button"
          class="kokpit-ikon-buton"
          :aria-label="t('dashboard.kokpitYenile')"
          :title="t('dashboard.kokpitYenile')"
          data-test="kokpit-yenile"
          @click="emit('yenile')"
        >
          <i
            class="pi pi-refresh"
            :class="{ 'pi-spin': yukleniyor }"
            aria-hidden="true"
          />
        </button>
        <details
          ref="menuRef"
          class="kokpit-menu"
          @keydown.esc.stop="menuyeKapat"
        >
          <summary
            class="kokpit-ikon-buton kokpit-menu-ozet"
            :aria-label="t('dashboard.kokpitMenu')"
            :title="t('dashboard.kokpitMenu')"
            data-test="kokpit-menu"
          >
            <i
              class="pi pi-ellipsis-h"
              aria-hidden="true"
            />
          </summary>
          <div class="kokpit-menu-panel">
            <button
              type="button"
              class="kokpit-menu-oge"
              :aria-label="t('dashboard.kokpitExcel')"
              data-test="kokpit-excel"
              @click="menuIslem('excel')"
            >
              <i
                class="pi pi-file-excel"
                aria-hidden="true"
              />
              {{ t('dashboard.kokpitExcel') }}
            </button>
            <button
              type="button"
              class="kokpit-menu-oge"
              :aria-label="t('dashboard.kokpitPdf')"
              data-test="kokpit-pdf"
              @click="menuIslem('pdf')"
            >
              <i
                class="pi pi-file-pdf"
                aria-hidden="true"
              />
              {{ t('dashboard.kokpitPdf') }}
            </button>
            <button
              type="button"
              class="kokpit-menu-oge"
              :aria-label="t('dashboard.kokpitOzellestir')"
              data-test="kokpit-ozellestir"
              @click="menuIslem('ozellestir')"
            >
              <i
                class="pi pi-sliders-h"
                aria-hidden="true"
              />
              {{ t('dashboard.kokpitOzellestir') }}
            </button>
          </div>
        </details>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatDateTime } from '../../../utils/format.js'

const props = defineProps({
  donem: { type: String, default: 'BU_AY' },
  paraBirimi: { type: String, default: 'TRY' },
  /** Canli mod kullanicinin tercihi (acik/kapali). */
  canli: { type: Boolean, default: true },
  /** Canli mod acikken STOMP baglantisi kuruldu mu (uc durumlu gosterge). */
  bagli: { type: Boolean, default: true },
  yogunluk: { type: String, default: 'kompakt' },
  sonGuncelleme: { type: [Date, String], default: null },
  yukleniyor: { type: Boolean, default: false }
})

const emit = defineEmits([
  'update:donem',
  'update:paraBirimi',
  'update:yogunluk',
  'canli-degistir',
  'yenile',
  'excel',
  'pdf',
  'ozellestir'
])

const { t } = useI18n()

// Uc durum: acik+bagli / acik+bekliyor / kapali. Gorunen etiket her zaman
// "Canli" kalir; durum aria-label, title ve nokta rengiyle bildirilir.
const canliDurumEtiketi = computed(() => {
  if (!props.canli) return `${t('dashboard.kokpitCanli')} — ${t('dashboard.kokpitCanliKapatildi')}`
  if (!props.bagli) return `${t('dashboard.kokpitCanli')} — ${t('dashboard.kokpitCanliKapali')}`
  return t('dashboard.kokpitCanli')
})
const canliDurumBasligi = computed(() => {
  if (!props.canli) return t('dashboard.kokpitCanliKapatildi')
  if (!props.bagli) return t('dashboard.kokpitCanliBekliyor')
  return t('dashboard.kokpitCanli')
})

// "..." menusu (<details>): disari tiklamada, Escape'te ve bir islem
// secildiginde kapanir.
const menuRef = ref(null)

const menuyeKapat = () => {
  if (menuRef.value) menuRef.value.open = false
}

const menuIslem = (olay) => {
  menuyeKapat()
  emit(olay)
}

const disariTiklandi = (olay) => {
  const menu = menuRef.value
  if (!menu || !menu.open) return
  if (olay?.target instanceof Node && menu.contains(olay.target)) return
  menu.open = false
}

const disariTuslandi = (olay) => {
  if (olay?.key === 'Escape') menuyeKapat()
}

onMounted(() => {
  if (typeof document !== 'undefined') {
    document.addEventListener('pointerdown', disariTiklandi)
    document.addEventListener('keydown', disariTuslandi)
  }
})

onBeforeUnmount(() => {
  if (typeof document !== 'undefined') {
    document.removeEventListener('pointerdown', disariTiklandi)
    document.removeEventListener('keydown', disariTuslandi)
  }
})

const DONEMLER = [
  { kod: 'BU_AY', anahtar: 'dashboard.donemBuAy' },
  { kod: 'GECEN_AY', anahtar: 'dashboard.donemGecenAy' },
  { kod: 'BU_CEYREK', anahtar: 'dashboard.donemBuCeyrek' },
  { kod: 'BU_YIL', anahtar: 'dashboard.donemBuYil' }
]

const PARA_BIRIMLERI = ['TRY', 'USD', 'EUR']
</script>

<style scoped>
.kokpit-filtre {
  /* Sayfa akışıyla kayar (sticky değil). Kart görünümü (zemin, kenarlık,
     gölge, radius) aynı kalır; backdrop-filter sticky olmadığı için kaldırıldı. */
  position: relative;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3) var(--space-5);
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-header);
  box-shadow: var(--elev-1);
}
.kokpit-filtre-baslik {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}
/* `.main-content h1` genel kuralını (24px, alt boşluk) bastırmak için
   yeterli özgüllük: üst bar başlığı kompakt kalır. */
.kokpit-filtre .kokpit-filtre-baslik .kokpit-baslik {
  margin: 0;
  font-size: var(--font-2xl);
  font-weight: 700;
  line-height: 1.15;
  letter-spacing: -0.025em;
  color: var(--text-primary);
}
.kokpit-kontroller {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
  margin-left: auto;
  min-width: 0;
}
.kokpit-donem {
  display: inline-flex;
  padding: 3px;
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.kokpit-donem-buton {
  min-height: 30px;
  padding: 0 12px;
  border: 0;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.kokpit-donem-buton:hover {
  color: var(--text-primary);
}
.kokpit-donem-buton:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.kokpit-donem-buton--aktif {
  background: var(--accent-soft);
  color: var(--accent-text);
  box-shadow: none;
}
.kokpit-para {
  display: inline-flex;
  align-items: center;
}
.kokpit-para-secim {
  height: 28px;
  padding: 0 7px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
}
.kokpit-para-secim:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.kokpit-canli {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  /* Gorunen etiket her zaman "Canli"; baglanti durumu nokta rengi, aria-label
     ve baslik ile verilir. Metin degisseydi mobilde ust bar bir satir kayardi. */
  min-width: 68px;
  white-space: nowrap;
  gap: 5px;
  padding: 4px 8px;
  border: 1px solid var(--success-border);
  border-radius: var(--radius-pill);
  background: var(--success-soft);
  color: var(--success-text);
  font-size: var(--font-xs);
  font-weight: 700;
  cursor: pointer;
}
.kokpit-canli--kapali {
  border-color: var(--border);
  background: var(--bg-muted);
  color: var(--text-muted);
}
.kokpit-canli--bekliyor {
  border-color: var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
}
.kokpit-canli-nokta {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  animation: kokpit-nabiz 1.8s ease-in-out infinite;
}
.kokpit-canli--kapali .kokpit-canli-nokta,
.kokpit-canli--bekliyor .kokpit-canli-nokta {
  animation: none;
}
.kokpit-guncelleme {
  font-size: var(--font-xs);
  color: var(--text-muted);
  white-space: nowrap;
}
.kokpit-islemler {
  display: inline-flex;
  gap: 3px;
}
/* Excel/PDF/özelleştirme tek "⋯" menüsünde: üst bar sade kalır. */
.kokpit-menu {
  position: relative;
}
/* Kapali <details> icerigi bazi tarayicilarda display ile acik kalabiliyor;
   panel kapaliyken DOM'da gorunur/odaklanabilir kalmasin. */
.kokpit-menu:not([open]) > .kokpit-menu-panel {
  display: none;
}
.kokpit-menu-ozet {
  list-style: none;
}
.kokpit-menu-ozet::-webkit-details-marker {
  display: none;
}
.kokpit-menu-panel {
  position: absolute;
  right: 0;
  top: calc(100% + 6px);
  z-index: var(--z-menu, 1250);
  display: flex;
  flex-direction: column;
  min-width: 190px;
  padding: 6px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  box-shadow: var(--elev-2);
}
.kokpit-menu-oge {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  text-align: left;
  cursor: pointer;
}
.kokpit-menu-oge:hover,
.kokpit-menu-oge:focus-visible {
  background: var(--bg-secondary);
  color: var(--accent-text);
}
.kokpit-menu-oge:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.kokpit-ikon-buton {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  cursor: pointer;
}
.kokpit-ikon-buton:hover,
.kokpit-ikon-buton:focus-visible {
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.kokpit-ikon-buton:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
@keyframes kokpit-nabiz {
  0%,
  100% {
    opacity: 0.5;
  }
  50% {
    opacity: 1;
  }
}
@media (prefers-reduced-motion: reduce) {
  .kokpit-canli-nokta {
    animation: none;
  }
}
@media (max-width: 1200px) {
  .kokpit-guncelleme {
    display: none;
  }
}
/* Kabuk 900 px'te sabit mobil üst bara geçiyor; üst bar mobilde statik kalır
   (masaüstünde de akıştadır; sticky yok). */
@media (max-width: 900px) {
  .kokpit-filtre {
    position: static;
  }
  .kokpit-kontroller {
    width: 100%;
    margin-left: 0;
  }
  .kokpit-donem {
    width: 100%;
    justify-content: space-between;
    overflow-x: auto;
  }
  .kokpit-donem-buton {
    flex: 1;
    text-align: center;
  }
  .kokpit-ikon-buton {
    width: 44px;
    height: 44px;
  }
}
/* Mobil: başlık kartı kompakt; kontroller taşmadan tek satırlara sarılır. */
@media (max-width: 600px) {
  .kokpit-filtre {
    gap: var(--space-3);
    padding: var(--space-3) var(--space-4);
  }
  .kokpit-filtre .kokpit-filtre-baslik .kokpit-baslik {
    font-size: var(--font-xl);
  }
  .kokpit-kontroller {
    gap: var(--space-2);
  }
  .kokpit-donem-buton {
    min-height: 36px;
  }
}
/* 320-380 px: dort donem secenegi tek satira sigsin (yatay kaydirma olmasin). */
@media (max-width: 380px) {
  .kokpit-donem {
    overflow-x: visible;
  }
  .kokpit-donem-buton {
    padding: 0 4px;
    font-size: var(--font-2xs);
  }
}
/* Dokunmatik isaretci: ust bar kontrolleri 44 px hedefe cikar.
   Masaustu/ince isaretci boyutlari degismez. */
@media (pointer: coarse) {
  .kokpit-donem-buton {
    min-height: 44px;
  }
  .kokpit-para-secim {
    height: 44px;
  }
  .kokpit-ikon-buton {
    width: 44px;
    height: 44px;
  }
  .kokpit-canli {
    min-height: 44px;
    padding: 4px 12px;
  }
  .kokpit-menu-oge {
    min-height: 44px;
    padding: 8px 12px;
  }
}
@media print {
  .kokpit-kontroller {
    display: none !important;
  }
}
</style>
