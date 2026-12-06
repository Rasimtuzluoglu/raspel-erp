<template>
  <section
    v-if="toplam > 0"
    class="saha-kuyruk"
    data-test="saha-kuyruk-cubugu"
    role="status"
    aria-live="polite"
  >
    <div class="saha-kuyruk-bilgi">
      <i
        class="pi pi-cloud-upload saha-kuyruk-ikon"
        aria-hidden="true"
      />
      <div class="saha-kuyruk-metin">
        <span class="saha-kuyruk-baslik">
          {{ t('sahaPortali.kuyrukBaslik', { n: toplam }) }}
        </span>
        <span class="saha-kuyruk-kirilim">{{ kirilim }}</span>
        <span
          v-if="hataSayisi > 0"
          class="saha-kuyruk-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          {{ t('sahaPortali.kuyrukHata', { n: hataSayisi }) }}
          <template v-if="sonHata"> · {{ t('sahaPortali.kuyrukSonHata', { mesaj: sonHata }) }} </template>
        </span>
      </div>
    </div>

    <div class="saha-kuyruk-eylem">
      <button
        v-for="kayit in hataliKayitlar"
        :key="`sil-${kayit.id}`"
        type="button"
        class="saha-kuyruk-sil"
        data-test="saha-kuyruk-sil"
        :aria-label="t('sahaPortali.kuyrukSil')"
        :title="t('sahaPortali.kuyrukSil')"
        @click="emit('sil', kayit.id)"
      >
        <i
          class="pi pi-trash"
          aria-hidden="true"
        />
      </button>
      <button
        type="button"
        class="saha-kuyruk-gonder"
        data-test="saha-kuyruk-gonder"
        :disabled="senkronizeEdiliyor"
        :aria-busy="senkronizeEdiliyor ? 'true' : 'false'"
        @click="emit('gonder')"
      >
        <i
          :class="senkronizeEdiliyor ? 'pi pi-spin pi-spinner' : 'pi pi-send'"
          aria-hidden="true"
        />
        <span>
          {{ senkronizeEdiliyor ? t('sahaPortali.kuyrukGonderiliyor') : t('sahaPortali.kuyrukSimdiGonder') }}
        </span>
      </button>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const props = defineProps({
  kuyruk: { type: Array, default: () => [] },
  senkronizeEdiliyor: { type: Boolean, default: false }
})

const emit = defineEmits(['gonder', 'sil'])
const { t } = useI18n()

const TUR_ANAHTAR = {
  TESLIMAT: 'sahaPortali.kuyrukTeslimat',
  ZIYARET: 'sahaPortali.kuyrukZiyaret',
  MASRAF: 'sahaPortali.kuyrukMasraf',
  IZIN: 'sahaPortali.kuyrukIzin',
  TAHSILAT: 'sahaPortali.kuyrukTahsilat'
}

const toplam = computed(() => props.kuyruk.length)

const hataliKayitlar = computed(() => props.kuyruk.filter((k) => k.durum === 'HATA'))
const hataSayisi = computed(() => hataliKayitlar.value.length)

const sonHata = computed(() => {
  const kayit = [...hataliKayitlar.value].reverse().find((k) => k.sonHata)
  return kayit?.sonHata || ''
})

const kirilim = computed(() => {
  const sayilar = props.kuyruk.reduce((acc, k) => {
    acc[k.tur] = (acc[k.tur] || 0) + 1
    return acc
  }, {})
  return Object.entries(TUR_ANAHTAR)
    .filter(([tur]) => sayilar[tur])
    .map(([tur, anahtar]) => t(anahtar, { n: sayilar[tur] }))
    .join(' · ')
})
</script>

<style scoped>
.saha-kuyruk {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2) var(--space-4);
  padding: var(--space-2) var(--space-4);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-md);
  background: var(--warning-soft);
  min-width: 0;
}
.saha-kuyruk-bilgi {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
  flex: 1 1 220px;
}
.saha-kuyruk-ikon {
  color: var(--warning-text);
  font-size: var(--font-lg);
  flex: 0 0 auto;
}
.saha-kuyruk-metin {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
  font-size: var(--font-xs);
  line-height: 1.4;
}
.saha-kuyruk-baslik {
  font-weight: var(--weight-bold);
  color: var(--text-primary);
}
.saha-kuyruk-kirilim {
  color: var(--text-secondary);
}
.saha-kuyruk-hata {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
  overflow-wrap: anywhere;
}
.saha-kuyruk-eylem {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex: 0 0 auto;
}
.saha-kuyruk-gonder,
.saha-kuyruk-sil {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  min-height: 44px;
  min-width: 44px;
  padding: 0 var(--space-4);
  border-radius: var(--radius-sm);
  border: 1px solid var(--accent);
  background: var(--accent);
  color: var(--accent-contrast);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-standard);
}
.saha-kuyruk-sil {
  padding: 0;
  background: transparent;
  color: var(--danger-text);
  border-color: var(--danger-border);
}
.saha-kuyruk-gonder:hover:not(:disabled) {
  background: var(--accent-hover);
}
.saha-kuyruk-sil:hover {
  background: var(--danger-soft);
}
.saha-kuyruk-gonder:disabled {
  opacity: 0.65;
  cursor: progress;
}
.saha-kuyruk-gonder:focus-visible,
.saha-kuyruk-sil:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
@media (max-width: 520px) {
  .saha-kuyruk {
    padding: var(--space-3);
  }
  .saha-kuyruk-eylem {
    width: 100%;
    justify-content: flex-end;
  }
}
@media (prefers-reduced-motion: reduce) {
  .saha-kuyruk-gonder {
    transition: none;
  }
}
</style>
