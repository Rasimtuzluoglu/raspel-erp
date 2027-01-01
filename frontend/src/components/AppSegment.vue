<template>
  <!--
    Segment = tek secimli, kucuk bir gorunum/mod secici.

    PrimeVue `SelectButton`'i sarar ve tek bir sozlesme sunar:
    `options` -> [{ value, label, kisa?, icon? }].

    Neden sarmalayici: ayni gorunumun (kanban/tablo, AI/ekip, durum filtreleri)
    her sayfada `option-label`/`option-value` ve kirilgan `#option` slot/CSS
    tekrari ile kurulmasi farkli davranislara yol aciyordu. Burada:
      - secili segment tek otorite (`aria-pressed` PrimeVue'dan),
      - `kisa` etiket yalnizca dar ekranda devreye girer (uzun ad DOM'da ve
        erisilebilir ad olarak korunur),
      - mobilde 44px dokunma hedefi.
    Renk/olcu tokenlari `app.css`'ten gelir; burada ham deger yok.
  -->
  <SelectButton
    v-model="seciliDeger"
    :options="options"
    option-label="label"
    option-value="value"
    :allow-empty="allowEmpty"
    :size="primeBoyut"
    class="app-segment"
    :class="kokSiniflar"
    :aria-label="ariaEtiketi || undefined"
    @change="degisti"
  >
    <template #option="{ option }">
      <span class="segment-etiket segment-etiket--uzun">
        <i
          v-if="option.icon"
          :class="option.icon"
          aria-hidden="true"
        />
        {{ option.label }}
      </span>
      <span
        v-if="option.kisa"
        class="segment-etiket segment-etiket--kisa"
        aria-hidden="true"
      >{{ option.kisa }}</span>
    </template>
  </SelectButton>
</template>

<script setup>
import { computed } from 'vue'
import SelectButton from 'primevue/selectbutton'

const props = defineProps({
  /** Aktif segmentin degeri (v-model). */
  modelValue: {
    type: [String, Number, Boolean],
    default: null
  },
  /** [{ value, label, kisa?, icon? }] — sira ekrandaki siradir. */
  options: {
    type: Array,
    default: () => []
  },
  /** sm | md — md, PrimeVue'nun varsayilan (buyuk) olcusudur. */
  boyut: {
    type: String,
    default: 'sm',
    validator: (deger) => ['sm', 'md'].includes(deger)
  },
  /** true: segmentler kapsayici genisligine esit dagilir. */
  tamGenislik: { type: Boolean, default: false },
  /** Gurubun erisilebilir adi (role=group uzerine yazilir). */
  ariaEtiketi: { type: String, default: '' },
  /**
   * true: aktif segmente tiklamak secimi temizler.
   * false (varsayilan): secim her zaman dolu kalir — filtre/gorunum
   * secicilerinde bos duruma dusmek anlamsizdir.
   */
  allowEmpty: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'change'])

const seciliDeger = computed({
  get: () => props.modelValue,
  set: (deger) => emit('update:modelValue', deger)
})

/** PrimeVue olcek adi: yalnizca `small` tanimli; md icin prop verilmez. */
const primeBoyut = computed(() => (props.boyut === 'sm' ? 'small' : null))

/** Kisa etiket varsa <=380px'te uzun ad gizlenir, yoksa uzun ad ellipsis'e duser. */
const kisaEtiketVar = computed(() => props.options.some((secenek) => !!secenek?.kisa))

const kokSiniflar = computed(() => ({
  'app-segment--tam': props.tamGenislik,
  'app-segment--kisa-var': kisaEtiketVar.value,
  'app-segment--md': props.boyut === 'md'
}))

/** PrimeVue `change` olayini ({ originalEvent, value }) oldugu gibi iletir. */
const degisti = (olay) => emit('change', olay)
</script>

<style scoped>
.app-segment {
  /* Baslik aksiyon satiri darsa segment kuculmesin (etiketler gereksiz
     kirpilmasin); sigmayan icerik `max-width` ile sinirlanir ve satir icinde
     sarilir. */
  flex-shrink: 0;
  max-width: 100%;
  min-width: 0;
}

/* Kisa etiketli segment (orn. Sohbet modu) tek satirda kalir: dar ekranda
   zaten kisa ada dustugu icin sarmasi gerekmez. app.css mobilde (<=600px)
   .p-selectbutton'a flex-wrap:wrap verdigi icin `!important` gerekir. */
.app-segment--kisa-var {
  flex-wrap: nowrap !important;
}

.app-segment--tam {
  display: flex;
  width: 100%;
}

.app-segment--tam :deep(.p-togglebutton) {
  flex: 1 1 0;
}

/* md olcek genel sm'den bir kademe yuksektir (dokunma hedefi ayri). */
.app-segment--md :deep(.p-togglebutton) {
  min-height: var(--cip-yukseklik-md);
}

/* Etiket: uzun ad (tam ad) her zaman DOM'da. Tek satir; sigmazsa uc nokta.
   `max-width` verilmez: flex kabinda yuzde cozumu dongusel olup metni
   gereksiz kirpiyordu. Daralma zaten flex-shrink + min-width:0 ile olur. */
.segment-etiket {
  display: block;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.segment-etiket--kisa {
  display: none;
}

/* Ikon etiketin onunde kalir; metin tasarsa uc noktaya duser. */
.segment-etiket--uzun .pi {
  margin-right: var(--space-1);
  font-size: var(--font-md);
}

.app-segment :deep(.p-togglebutton),
.app-segment :deep(.p-togglebutton-content) {
  min-width: 0;
}

.app-segment :deep(.p-togglebutton-content) {
  overflow: hidden;
}

/* Mobil: segment yuksekligi dokunma hedefi (44px token) olur. Inline dolgu
   daralir; boylece 3-4 secenekli segmentler 390px'te tek satira sigar.
   Kapsayici genisletildiginde (orn. Sohbet basligi) segmentler bosluk
   birakmadan oransal paylasir. */
@media (max-width: 640px) {
  .app-segment :deep(.p-togglebutton),
  .app-segment--md :deep(.p-togglebutton) {
    min-height: var(--cip-yukseklik-dokunma) !important;
    flex: 1 1 auto;
    min-width: 0;
    padding-inline: var(--space-3) !important;
  }
}

/* Cok dar ekran: kisa etiketi olan segmentler kisa ada duser. Uzun ad
   `clip` ile gorsel olarak gizlenir ama erisilebilir ad olarak kalir
   (ekran okuyucu tam adi okumaya devam eder). */
@media (max-width: 380px) {
  .app-segment--kisa-var .segment-etiket--uzun {
    position: absolute;
    width: 1px;
    height: 1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
  }

  .app-segment--kisa-var .segment-etiket--kisa {
    display: block;
  }
}
</style>
