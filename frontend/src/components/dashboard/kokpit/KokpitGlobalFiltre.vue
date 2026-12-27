<template>
  <header
    class="kokpit-filtre"
    data-test="kokpit-global-filtre"
  >
    <TooltipProvider :delay-duration="300">
      <div class="kokpit-filtre-baslik">
        <h1 class="kokpit-baslik">
          {{ t('dashboard.kokpitBaslik') }}
        </h1>
      </div>

      <div class="kokpit-kontroller">
        <ToggleGroup
          type="single"
          class="kokpit-donem gap-0"
          :model-value="donem"
          :aria-label="t('dashboard.kokpitDonem')"
          @update:model-value="donemSec"
        >
          <ToggleGroupItem
            v-for="secenek in DONEMLER"
            :key="secenek.kod"
            :value="secenek.kod"
            class="kokpit-donem-buton h-auto min-w-0 gap-0 focus-visible:ring-0"
            :class="{ 'kokpit-donem-buton--aktif': donem === secenek.kod }"
            :data-test="`donem-${secenek.kod}`"
          >
            {{ t(secenek.anahtar) }}
          </ToggleGroupItem>
        </ToggleGroup>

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

        <Button
          type="button"
          variant="outline"
          size="sm"
          class="kokpit-canli h-auto focus-visible:ring-0"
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
        </Button>

        <Tooltip>
          <TooltipTrigger as-child>
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              class="kokpit-ikon-buton focus-visible:ring-0"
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
            </Button>
          </TooltipTrigger>
          <TooltipContent class="z-[var(--z-tooltip)]">
            {{ yogunluk === 'ferah' ? t('dashboard.yogunlukKompakt') : t('dashboard.yogunlukFerah') }}
          </TooltipContent>
        </Tooltip>

        <span
          v-if="sonGuncelleme"
          class="kokpit-guncelleme"
          :class="{ 'kokpit-guncelleme--bayat': bayat }"
          data-test="son-guncelleme"
        >
          <i
            v-if="bayat"
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          {{
            bayat
              ? t('dashboard.kokpitGuncellemeBayat', { zaman: formatDateTime(sonGuncelleme) })
              : t('dashboard.kokpitSonGuncelleme', { zaman: formatDateTime(sonGuncelleme) })
          }}
        </span>

        <Separator
          orientation="vertical"
          class="kokpit-ayirici"
        />

        <div class="kokpit-islemler">
          <Button
            type="button"
            variant="ghost"
            size="sm"
            class="kokpit-duzenle h-7 px-2 focus-visible:ring-0"
            data-test="kokpit-duzenle"
            :aria-label="t('dashboard.duzenle')"
            :title="t('dashboard.duzenle')"
            @click="emit('ozellestir')"
          >
            <i
              class="pi pi-sliders-h"
              aria-hidden="true"
            />
            <span class="kokpit-duzenle-metin">{{ t('dashboard.duzenle') }}</span>
          </Button>
          <Tooltip>
            <TooltipTrigger as-child>
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                class="kokpit-ikon-buton focus-visible:ring-0"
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
              </Button>
            </TooltipTrigger>
            <TooltipContent class="z-[var(--z-tooltip)]">
              {{ t('dashboard.kokpitYenile') }}
            </TooltipContent>
          </Tooltip>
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
              <Button
                type="button"
                variant="ghost"
                size="sm"
                class="kokpit-menu-oge h-auto w-full justify-start focus-visible:ring-0"
                :aria-label="t('dashboard.kokpitExcel')"
                data-test="kokpit-excel"
                @click="menuIslem('excel')"
              >
                <i
                  class="pi pi-file-excel"
                  aria-hidden="true"
                />
                {{ t('dashboard.kokpitExcel') }}
              </Button>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                class="kokpit-menu-oge h-auto w-full justify-start focus-visible:ring-0"
                :aria-label="t('dashboard.kokpitPdf')"
                data-test="kokpit-pdf"
                @click="menuIslem('pdf')"
              >
                <i
                  class="pi pi-file-pdf"
                  aria-hidden="true"
                />
                {{ t('dashboard.kokpitPdf') }}
              </Button>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                class="kokpit-menu-oge h-auto w-full justify-start focus-visible:ring-0"
                :aria-label="t('dashboard.kokpitOzellestir')"
                data-test="kokpit-ozellestir"
                @click="menuIslem('ozellestir')"
              >
                <i
                  class="pi pi-sliders-h"
                  aria-hidden="true"
                />
                {{ t('dashboard.kokpitOzellestir') }}
              </Button>
            </div>
          </details>
        </div>
      </div>
    </TooltipProvider>
  </header>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { Button } from '@/components/ui/button'
import { Separator } from '@/components/ui/separator'
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group'
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip'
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
  yukleniyor: { type: Boolean, default: false },
  /** Manuel yenileme basarisiz olduysa "Son güncelleme" bayat isaretlenir. */
  bayat: { type: Boolean, default: false }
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

// ToggleGroup tek seçimde aktif öğeye tekrar tıklanınca boş değer yayar;
// dönem her zaman seçili kalmalı (boş değer yok sayılır).
const donemSec = (deger) => {
  const kod = Array.isArray(deger) ? deger[0] : deger
  if (!kod || kod === props.donem) return
  emit('update:donem', kod)
}

const PARA_BIRIMLERI = ['TRY', 'USD', 'EUR']
</script>

<style scoped>
/* Sakin baslik + arac cubugu: kart gorunumu yok, tek satir ritim. */
.kokpit-filtre {
  position: relative;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3) var(--space-6);
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}
.kokpit-filtre-baslik {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
/* `.main-content h1` genel kuralını bastırmak için yeterli özgüllük. */
.kokpit-filtre .kokpit-filtre-baslik .kokpit-baslik {
  margin: 0;
  font-size: var(--text-page-title, var(--font-3xl));
  font-weight: var(--weight-semibold);
  line-height: 1.15;
  letter-spacing: var(--tracking-title, -0.02em);
  color: var(--text-primary);
}
.kokpit-kontroller {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin-left: auto;
  min-width: 0;
}
.kokpit-donem {
  display: inline-flex;
  padding: 3px;
  border: 1px solid var(--line-hairline, var(--border));
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.kokpit-donem :deep(.kokpit-donem-buton) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 28px;
  padding: 0 12px;
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-sm);
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-out),
    color var(--dur-fast) var(--ease-out),
    box-shadow var(--dur-fast) var(--ease-out);
}
.kokpit-donem :deep(.kokpit-donem-buton:hover) {
  background: transparent;
  color: var(--text-primary);
}
.kokpit-donem :deep(.kokpit-donem-buton:focus-visible) {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.kokpit-donem :deep(.kokpit-donem-buton--aktif),
.kokpit-donem :deep(.kokpit-donem-buton[data-state='on']) {
  background: var(--bg-card);
  color: var(--text-primary);
  font-weight: 600;
  box-shadow: var(--shadow-surface, var(--elev-1));
}
.kokpit-donem :deep(.kokpit-donem-buton--aktif:hover),
.kokpit-donem :deep(.kokpit-donem-buton[data-state='on']:hover) {
  background: var(--bg-card);
  color: var(--text-primary);
}
.kokpit-para {
  display: inline-flex;
  align-items: center;
}
.kokpit-para-secim {
  height: 32px;
  padding: 0 8px;
  border: 1px solid var(--line-hairline, var(--border));
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-sm);
  font-weight: 600;
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-out),
    color var(--dur-fast) var(--ease-out);
}
.kokpit-para-secim:hover,
.kokpit-para-secim:focus-visible {
  border-color: var(--line-strong, var(--border-strong));
  color: var(--text-primary);
}
.kokpit-para-secim:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
/* Canli gostergesi: pill degil sakin metin + durum noktasi. */
.kokpit-canli {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-width: 0;
  height: 32px;
  padding: 0 10px;
  border: 0;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-sm);
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-out),
    color var(--dur-fast) var(--ease-out);
}
.kokpit-canli:hover,
.kokpit-canli:focus-visible {
  background: var(--bg-muted);
  color: var(--text-primary);
}
.kokpit-canli:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.kokpit-canli--kapali {
  color: var(--text-muted);
}
.kokpit-canli--bekliyor {
  color: var(--warning-text);
}
.kokpit-canli-nokta {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--success);
  animation: kokpit-nabiz 2.4s ease-in-out infinite;
}
.kokpit-canli--kapali .kokpit-canli-nokta {
  background: var(--text-muted);
  animation: none;
}
.kokpit-canli--bekliyor .kokpit-canli-nokta {
  background: var(--warning);
  animation: none;
}
.kokpit-guncelleme {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: var(--font-sm);
  color: var(--text-muted);
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}
.kokpit-guncelleme--bayat {
  color: var(--warning-text);
  font-weight: 600;
}
.kokpit-guncelleme i {
  font-size: var(--font-sm);
}
.kokpit-ayirici {
  flex-shrink: 0;
  height: var(--space-7);
  align-self: center;
  background: var(--line-hairline, var(--border));
}
.kokpit-islemler {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.kokpit-duzenle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 10px;
  border: 0;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-sm);
  font-weight: 500;
}
.kokpit-duzenle:hover,
.kokpit-duzenle:focus-visible {
  background: var(--bg-muted);
  color: var(--accent-text);
}
.kokpit-duzenle i {
  font-size: var(--font-sm);
}
.kokpit-menu {
  position: relative;
}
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
  border: 1px solid var(--line, var(--border));
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  box-shadow: var(--shadow-raised, var(--elev-2));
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
  font-size: var(--font-md);
  text-align: left;
  cursor: pointer;
}
.kokpit-menu-oge:hover,
.kokpit-menu-oge:focus-visible {
  background: var(--bg-muted);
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
  width: 32px;
  height: 32px;
  border: 0;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-out),
    color var(--dur-fast) var(--ease-out);
}
.kokpit-ikon-buton:hover,
.kokpit-ikon-buton:focus-visible {
  background: var(--bg-muted);
  color: var(--text-primary);
}
.kokpit-ikon-buton:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
@keyframes kokpit-nabiz {
  0%,
  100% {
    opacity: 0.55;
  }
  50% {
    opacity: 1;
  }
}
@media (prefers-reduced-motion: reduce) {
  .kokpit-canli-nokta {
    animation: none;
  }
  .kokpit-donem :deep(.kokpit-donem-buton),
  .kokpit-para-secim,
  .kokpit-canli,
  .kokpit-ikon-buton {
    transition: none;
  }
}
@media (max-width: 1200px) {
  .kokpit-guncelleme {
    display: none;
  }
}
@media (max-width: 900px) {
  .kokpit-filtre {
    position: static;
  }
  .kokpit-kontroller {
    width: 100%;
    margin-left: 0;
  }
  .kokpit-ayirici {
    display: none;
  }
  .kokpit-duzenle-metin {
    display: none;
  }
  .kokpit-donem {
    width: 100%;
    justify-content: space-between;
    overflow-x: auto;
  }
  .kokpit-donem :deep(.kokpit-donem-buton) {
    flex: 1;
    text-align: center;
  }
  .kokpit-ikon-buton {
    width: 44px;
    height: 44px;
  }
}
@media (max-width: 600px) {
  .kokpit-filtre {
    gap: var(--space-3);
  }
  .kokpit-filtre .kokpit-filtre-baslik .kokpit-baslik {
    font-size: var(--font-2xl);
  }
  .kokpit-donem :deep(.kokpit-donem-buton) {
    min-height: 36px;
  }
}
@media (max-width: 380px) {
  .kokpit-donem {
    overflow-x: visible;
  }
  .kokpit-donem :deep(.kokpit-donem-buton) {
    padding: 0 4px;
    font-size: var(--font-2xs);
  }
}
/* Dokunmatik isaretci: ust bar kontrolleri 44 px hedefe cikar. */
@media (pointer: coarse) {
  .kokpit-donem :deep(.kokpit-donem-buton) {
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
  .kokpit-duzenle {
    min-height: 44px;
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
