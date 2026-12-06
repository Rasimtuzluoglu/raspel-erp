<template>
  <div class="cari-filtreler filtre-kart">
    <IconField class="cari-arama">
      <InputIcon class="pi pi-search" />
      <InputText
        ref="aramaGirdiRef"
        :model-value="arama"
        :placeholder="t('cariHesaplar.aramaPlaceholder')"
        @update:model-value="aramaGuncelle"
      />
    </IconField>

    <!-- Masaustu: tur + bakiye her zaman gorunur (tek satir filtre cubugu). -->
    <div class="cari-hizli-filtreler">
      <Dropdown
        :model-value="tur"
        :options="cariTurSecenekleri"
        option-label="label"
        option-value="value"
        :placeholder="t('cariHesaplar.tur')"
        class="filtre-select"
        show-clear
        @update:model-value="turGuncelle"
        @change="filtreDegistiEmit"
      />
      <Dropdown
        :model-value="bakiye"
        :options="bakiyeFiltreleri"
        option-label="label"
        option-value="value"
        :placeholder="t('cariHesaplar.bakiye')"
        class="filtre-select"
        show-clear
        @update:model-value="bakiyeGuncelle"
        @change="filtreDegistiEmit"
      />
    </div>

    <!-- Tek giris noktasi: masaustunde etiket/riskli icin popover, mobilde tum filtreler icin sheet. -->
    <Button
      class="cari-filtreler-ac"
      icon="pi pi-filter"
      :label="filtreButonEtiketi"
      size="small"
      :class="{ 'p-button-outlined': aktifFiltreSayisi === 0 }"
      :aria-haspopup="mobil ? 'dialog' : 'true'"
      :aria-expanded="mobil ? undefined : popoverAcik ? 'true' : 'false'"
      data-test="cari-filtreler-ac"
      @click="filtrePaneliAc"
    />

    <Button
      v-if="temizleGoster"
      :label="t('cariHesaplar.temizle')"
      icon="pi pi-times"
      size="small"
      class="p-button-outlined cari-temizle"
      @click="temizleEmit"
    />

    <div class="cari-filtre-sag">
      <TabloAyarlari
        tablo-key="cari"
        :kolonlar="kolonlar"
        @update:kolonlar="kolonGuncelleEmit"
        @update:yogunluk="yogunlukGuncelleEmit"
      />
    </div>

    <!-- Masaustu popover: etiket filtresi + riskli cariler -->
    <Popover
      ref="filtrePopover"
      @show="popoverAcik = true"
      @hide="popoverAcik = false"
    >
      <div class="filtre-panel">
        <div class="filtre-alan">
          <label
            for="cari-popover-etiket"
            class="filtre-alan-baslik"
          >{{ t('cariHesaplar.etiketFiltre') }}</label>
          <AutoComplete
            :model-value="etiket"
            :suggestions="etiketOnerileri"
            input-id="cari-popover-etiket"
            :placeholder="t('cariHesaplar.etiketFiltre')"
            input-class="w-full"
            dropdown
            data-test="cari-etiket-filtre"
            :pt="{ dropdown: { 'aria-label': t('cariHesaplar.etiketFiltre') } }"
            @update:model-value="etiketGuncelle"
            @complete="etiketOnerEmit"
            @focus="etiketOnerOdak"
            @item-select="etiketAraEmit"
            @keyup.enter="etiketAraEmit"
            @blur="etiketAraEmit"
          />
        </div>
        <Button
          v-if="riskGorebilir"
          :label="t('cariHesaplar.riskliFiltre')"
          icon="pi pi-exclamation-triangle"
          size="small"
          class="p-button-outlined p-button-danger cari-riskli-btn"
          data-test="cari-riskli"
          @click="popoverRiskli"
        />
      </div>
    </Popover>

    <!-- Mobil sheet: tum filtreler tek yerde -->
    <Dialog
      v-model:visible="sheetAcik"
      :header="t('cariHesaplar.filtreler')"
      position="bottom"
      :modal="true"
      class="cari-filtre-sheet"
      :style="{ width: '100%' }"
      :breakpoints="{ '768px': '100vw' }"
      data-test="cari-filtre-sheet"
    >
      <div class="filtre-panel filtre-panel--dikey">
        <div class="filtre-alan">
          <span
            id="cari-sheet-tur"
            class="filtre-alan-baslik"
          >{{ t('cariHesaplar.tur') }}</span>
          <Dropdown
            v-model="taslak.tur"
            :options="cariTurSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('cariHesaplar.tur')"
            show-clear
            class="w-full"
            aria-labelledby="cari-sheet-tur"
          />
        </div>
        <div class="filtre-alan">
          <span
            id="cari-sheet-bakiye"
            class="filtre-alan-baslik"
          >{{ t('cariHesaplar.bakiye') }}</span>
          <Dropdown
            v-model="taslak.bakiye"
            :options="bakiyeFiltreleri"
            option-label="label"
            option-value="value"
            :placeholder="t('cariHesaplar.bakiye')"
            show-clear
            class="w-full"
            aria-labelledby="cari-sheet-bakiye"
          />
        </div>
        <div class="filtre-alan">
          <label
            for="cari-sheet-etiket"
            class="filtre-alan-baslik"
          >{{ t('cariHesaplar.etiketFiltre') }}</label>
          <AutoComplete
            v-model="taslak.etiket"
            :suggestions="etiketOnerileri"
            input-id="cari-sheet-etiket"
            :placeholder="t('cariHesaplar.etiketFiltre')"
            input-class="w-full"
            dropdown
            class="w-full"
            data-test="cari-etiket-filtre-sheet"
            :pt="{ dropdown: { 'aria-label': t('cariHesaplar.etiketFiltre') } }"
            @complete="etiketOnerEmit"
            @focus="etiketOnerOdak"
          />
        </div>
        <Button
          v-if="riskGorebilir"
          :label="t('cariHesaplar.riskliFiltre')"
          icon="pi pi-exclamation-triangle"
          size="small"
          class="p-button-outlined p-button-danger cari-riskli-btn"
          data-test="cari-riskli-sheet"
          @click="sheetRiskli"
        />
      </div>
      <template #footer>
        <Button
          :label="t('cariHesaplar.temizle')"
          class="p-button-text"
          @click="sheetTemizle"
        />
        <Button
          :label="t('common.apply')"
          icon="pi pi-check"
          @click="sheetUygula"
        />
      </template>
    </Dialog>
  </div>

  <div
    v-if="aktifFiltreler.length > 0"
    class="cari-aktif-filtreler"
    data-test="cari-aktif-filtreler"
  >
    <span class="cari-aktif-etiket">{{ t('cariHesaplar.aktifFiltreler') }}</span>
    <button
      v-for="f in aktifFiltreler"
      :key="f.tip"
      type="button"
      class="cari-filtre-cip"
      :aria-label="`${f.etiket} — ${t('cariHesaplar.filtreKaldir')}`"
      @click="cipKaldirEmit(f.tip)"
    >
      {{ f.etiket }}
      <i
        class="pi pi-times"
        aria-hidden="true"
      />
    </button>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import TabloAyarlari from '../TabloAyarlari.vue'
import { useMobilEkran } from '../../composables/useMobilEkran.js'

const props = defineProps({
  arama: { type: String, default: '' },
  tur: { type: String, default: null },
  bakiye: { type: String, default: null },
  etiket: { type: String, default: '' },
  etiketOnerileri: { type: Array, default: () => [] },
  cariTurSecenekleri: { type: Array, default: () => [] },
  bakiyeFiltreleri: { type: Array, default: () => [] },
  aktifFiltreler: { type: Array, default: () => [] },
  riskGorebilir: { type: Boolean, default: false },
  kolonlar: { type: Array, default: () => [] }
})

const emit = defineEmits([
  'update:arama',
  'update:tur',
  'update:bakiye',
  'update:etiket',
  'update:kolonlar',
  'update:yogunluk',
  'ara',
  'filtre-degisti',
  'etiket-oner',
  'etiket-ara',
  'filtreleri-temizle',
  'cip-kaldir',
  'riskli'
])

const { t } = useI18n()
const aramaGirdiRef = ref(null)
const filtrePopover = ref(null)
const popoverAcik = ref(false)
const sheetAcik = ref(false)
// Sheet'te biriken taslak: "Uygula"ya kadar parent state degismez.
const taslak = ref({ tur: null, bakiye: null, etiket: '' })
const mobil = useMobilEkran('(max-width: 768px)')

const temizleGoster = computed(() => Boolean(props.tur || props.bakiye || props.etiket))
const aktifFiltreSayisi = computed(() => props.aktifFiltreler.length)
const filtreButonEtiketi = computed(() =>
  aktifFiltreSayisi.value
    ? `${t('cariHesaplar.filtreler')} (${aktifFiltreSayisi.value})`
    : t('cariHesaplar.filtreler')
)

const odakla = () => {
  const el = aramaGirdiRef.value?.$el || aramaGirdiRef.value
  el?.focus?.()
  el?.select?.()
}

const aramaGuncelle = (deger) => {
  emit('update:arama', deger)
  emit('ara')
}

const turGuncelle = (deger) => emit('update:tur', deger)
const bakiyeGuncelle = (deger) => emit('update:bakiye', deger)
const etiketGuncelle = (deger) => emit('update:etiket', deger)
const etiketOnerEmit = (event) => emit('etiket-oner', event)
const etiketOnerOdak = () => emit('etiket-oner', { query: props.etiket })
const etiketAraEmit = () => emit('etiket-ara')
const filtreDegistiEmit = () => emit('filtre-degisti')
const temizleEmit = () => emit('filtreleri-temizle')
const cipKaldirEmit = (tip) => emit('cip-kaldir', tip)
const kolonGuncelleEmit = (kolonlar) => emit('update:kolonlar', kolonlar)
const yogunlukGuncelleEmit = (yogunluk) => emit('update:yogunluk', yogunluk)

/** Filtreler tetigi: mobilde sheet, masaustunde popover (tetikleyen olayla acilir). */
const filtrePaneliAc = (olay) => {
  if (mobil.value) {
    taslak.value = { tur: props.tur, bakiye: props.bakiye, etiket: props.etiket || '' }
    sheetAcik.value = true
    return
  }
  filtrePopover.value?.toggle?.(olay)
}

const popoverRiskli = () => {
  popoverAcik.value = false
  filtrePopover.value?.hide?.()
  emit('riskli')
}

const sheetRiskli = () => {
  sheetAcik.value = false
  emit('riskli')
}

/** Sheet'te biriken filtreleri tek seferde uygular (tek yeniden yukleme). */
const sheetUygula = () => {
  sheetAcik.value = false
  emit('update:tur', taslak.value.tur)
  emit('update:bakiye', taslak.value.bakiye)
  emit('update:etiket', taslak.value.etiket)
  emit('filtre-degisti')
}

const sheetTemizle = () => {
  sheetAcik.value = false
  emit('filtreleri-temizle')
}

defineExpose({ odakla })
</script>

<style scoped>
.cari-filtreler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  margin-bottom: var(--space-5);
  align-items: center;
}
.cari-arama {
  flex: 1 1 240px;
  min-width: 200px;
  max-width: 360px;
}
.cari-arama :deep(.p-inputtext) {
  width: 100%;
}
/* Masaustunde tur/bakiye dogrudan satirda; mobilde sheet'e tasinir. */
.cari-hizli-filtreler {
  display: contents;
}
.cari-filtre-sag {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: var(--space-3);
}
.filtre-select {
  width: 200px;
}
.cari-filtreler-ac {
  flex-shrink: 0;
}
.cari-filtreler :deep(.p-autocomplete) {
  width: 200px;
}
.cari-filtreler :deep(.p-autocomplete input) {
  width: 100%;
}
.cari-filtreler :deep(.p-autocomplete-dropdown) {
  width: 2.25rem;
  border: 1px solid var(--border);
  border-left: 0;
  background: var(--bg-card);
  color: var(--text-muted);
}
.cari-filtreler :deep(.p-autocomplete-dropdown:hover) {
  background: var(--bg-muted);
  color: var(--text-primary);
}
.filtre-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 260px;
}
.filtre-panel--dikey {
  min-width: 0;
  gap: var(--space-5);
}
.filtre-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.filtre-alan-baslik {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.filtre-panel :deep(.p-autocomplete) {
  width: 100%;
}
.filtre-panel :deep(.p-autocomplete input) {
  width: 100%;
}
.cari-aktif-filtreler {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin: calc(var(--space-2) * -1) 0 var(--space-5);
}
.cari-aktif-etiket {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.cari-filtre-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: 32px;
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-pill);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard);
}
.cari-filtre-cip:hover {
  background: var(--accent-soft-strong);
}
.cari-filtre-cip i {
  font-size: var(--font-xs);
}
.cari-filtre-cip:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
@media (max-width: 768px) {
  /* Mobil: yalnizca arama + "Filtreler (n)"; kalani sheet icinde. */
  .cari-arama {
    max-width: none;
    flex: 1 1 100%;
    min-height: 44px;
  }
  .cari-hizli-filtreler {
    display: none;
  }
  .cari-filtre-sag {
    display: none;
  }
  .cari-filtreler-ac {
    flex: 1 1 auto;
    min-height: 44px;
    justify-content: center;
  }
  .cari-temizle {
    min-height: 44px;
  }
  .cari-filtre-cip {
    min-height: 40px;
  }
}
</style>
