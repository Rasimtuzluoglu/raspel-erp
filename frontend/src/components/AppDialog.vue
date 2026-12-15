<template>
  <Dialog
    :visible="visible"
    :header="header"
    :modal="modal"
    :closable="closable"
    :close-on-escape="closeOnEscape"
    :draggable="draggable"
    class="app-dialog"
    :style="dialogStili"
    :breakpoints="{ '640px': '94vw' }"
    @update:visible="emit('update:visible', $event)"
  >
    <template
      v-if="$slots.header"
      #header
    >
      <slot name="header" />
    </template>
    <div class="app-dialog-icerik">
      <slot />
    </div>
    <template
      v-if="$slots.footer"
      #footer
    >
      <slot name="footer" />
    </template>
  </Dialog>
</template>

<script setup>
import { computed } from 'vue'

/** Standart diyalog genislikleri. */
const BOYUTLAR = {
  xs: '420px',
  sm: '520px',
  md: '680px',
  lg: '820px',
  xl: '1040px',
  full: '96vw'
}

const props = defineProps({
  visible: { type: Boolean, default: false },
  header: { type: String, default: '' },
  /** xs | sm | md | lg | xl | full */
  size: {
    type: String,
    default: 'md',
    validator: (v) => ['xs', 'sm', 'md', 'lg', 'xl', 'full'].includes(v)
  },
  /**
   * @deprecated Standart boyut icin `size` kullanin. Geriye uyumluluk icin
   * verilirse bu deger size'i ezer.
   */
  width: { type: String, default: null },
  maxWidth: { type: String, default: '96vw' },
  /**
   * Icerik alaninin ust yuksekligi (scroll bu alanda). Varsayilan `none`:
   * dis `.p-dialog` zaten `max-height: calc(100vh - 48px)` + flex column,
   * icerik `flex: 1; min-height: 0; overflow-y: auto` (app.css) oldugu icin
   * kaydirma ve sabit footer kendiliginden calisir. Verilirse gercekten uygulanir.
   */
  contentMaxHeight: { type: String, default: 'none' },
  modal: { type: Boolean, default: true },
  closable: { type: Boolean, default: true },
  /** Esc ile kapanma. Formlarda yanlislikla veri kaybini onlemek icin kapatilabilir. */
  closeOnEscape: { type: Boolean, default: true },
  /**
   * Basliktan surukleyerek tasima. PrimeVue varsayilani `true`; form
   * diyaloglarinda yanlislikla kaymayi onlemek icin kapatilabilir.
   * (Onceden `$attrs` ile PrimeVue'ya siziyordu; acik prop yapiyoruz.)
   */
  draggable: { type: Boolean, default: true }
})
const emit = defineEmits(['update:visible'])

const etkinGenislik = computed(() => props.width || BOYUTLAR[props.size] || BOYUTLAR.md)
const dialogStili = computed(() => ({
  width: etkinGenislik.value,
  maxWidth: props.maxWidth,
  '--app-dialog-ch': props.contentMaxHeight
}))
</script>

<style scoped>
/* ICERIK KAYDIRMASI KRITIK: once yalnizca `max-height` veriliyordu ama
   `overflow` tanimli degildi. PrimeVue `.p-dialog-content` varsayilaninda da
   `overflow` yok; sonuc: yuksekligi asan icerik KAYDIRILAMIYOR, KIRPILIYORDU
   ("pencere kucuk, sigmiyor" sikayetinin teknik koku).

   NEDEN `:global`: PrimeVue Dialog govdesini teleport eder; `.p-dialog-content`
   bu bilesenin scope kimligini tasimaz, dolayisiyla `.app-dialog :deep(...)`
   derlenen `[data-v-*]` secicisi HIC eslesmiyordu (olcum: `max-height: none`).
   Kural global yazilir; `.app-dialog` sinifi `.p-dialog` kokunde oldugu icin
   baska diyaloglara sizmaz. `--app-dialog-ch` kokte inline tanimlanir. */
:global(.app-dialog .p-dialog-content) {
  max-height: var(--app-dialog-ch, none);
  overflow-y: auto;
  overscroll-behavior: contain;
}
/* Diyalog alt aksiyonlari ve form kontrolleri de en az 44px dokunma hedefi
   (kapatma dugmesi zaten 44px). PrimeVue kucuk/kompakt boyutlari masaustunde
   hedefi dusuruyordu. */
:global(.app-dialog .p-dialog-footer .p-button) {
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
}
:global(.app-dialog .p-inputtext) {
  min-height: var(--dokunma-hedef);
}
:global(.app-dialog .p-togglebutton) {
  min-height: var(--dokunma-hedef);
}
:global(.app-dialog .p-select),
:global(.app-dialog .p-dropdown),
:global(.app-dialog .p-inputnumber) {
  min-height: var(--dokunma-hedef) !important;
}
:global(.app-dialog .p-toggleswitch) {
  display: inline-flex;
  align-items: center;
  min-height: var(--dokunma-hedef);
}
:global(.app-dialog .p-toggleswitch .p-toggleswitch-slider) {
  height: calc(var(--space-8) + var(--space-1));
}
.app-dialog-icerik {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.app-dialog :deep(.p-dialog-footer) {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
.app-dialog :deep(.p-dialog-footer) button {
  min-width: 120px;
}
</style>
