<template>
  <!--
    Ust uc durumu: yukleniyor / hata / bos liste.
    DataTable'in `empty` slot'unun gorsel olarak data ile ayni
    yukseklikte gorunmesini saglar; boylece "kayit yok" ile
    "yukleniyor" birbirine karismaz.
  -->
  <div
    class="liste-durumu"
    role="status"
    aria-live="polite"
  >
    <div
      v-if="yukleniyor"
      class="liste-durumu__iskelet"
      :aria-label="$t('common.loading')"
    >
      <SkeletonLoader
        :count="iskeletSatir"
        height="44px"
      />
    </div>

    <div
      v-else-if="hata"
      class="liste-durumu__hata"
      role="alert"
    >
      <i class="pi pi-exclamation-triangle" />
      <div class="liste-durumu__metin">
        <strong>{{ $t('common.yuklenemedi') }}</strong>
        <span v-if="hataMetni">{{ hataMetni }}</span>
      </div>
      <Button
        v-if="yenidenDene"
        :label="$t('common.tekrarDene')"
        icon="pi pi-refresh"
        class="p-button-sm p-button-outlined"
        @click="yenidenDene"
      />
    </div>

    <div
      v-else-if="bos"
      class="liste-durumu__bos"
    >
      <i
        :class="ikon"
        class="liste-durumu__ikon"
      />
      <div class="liste-durumu__metin">
        <strong>{{ bosMesaj }}</strong>
        <span v-if="bosIpucu">{{ bosIpucu }}</span>
      </div>
      <Button
        v-if="eylemEtiketi"
        :label="eylemEtiketi"
        icon="pi pi-plus"
        class="p-button-sm"
        @click="$emit('eylem')"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import Button from 'primevue/button'
import SkeletonLoader from './SkeletonLoader.vue'

const props = defineProps({
  yukleniyor: { type: Boolean, default: false },
  hata: { type: [String, Error], default: null },
  bos: { type: Boolean, default: false },
  bosMesaj: { type: String, default: '' },
  bosIpucu: { type: String, default: '' },
  eylemEtiketi: { type: String, default: '' },
  iskeletSatir: { type: Number, default: 6 },
  /** Boş durum ikonu (PrimeIcons sınıfı). */
  ikon: { type: String, default: 'pi pi-inbox' },
  yenidenDene: { type: Function, default: null }
})

defineEmits(['eylem'])

const hataMesaji = (h) => {
  if (!h) return ''
  if (typeof h === 'string') return h
  return h.message || ''
}

const hataMetni = computed(() => hataMesaji(props.hata))
</script>

<style scoped>
.liste-durumu {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.liste-durumu__bos,
.liste-durumu__hata {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-4);
  padding: var(--space-8) var(--space-6);
  text-align: center;
}

.liste-durumu__hata {
  color: var(--danger-text, #ef4444);
}

.liste-durumu__ikon {
  font-size: var(--ikon-hero);
  color: var(--text-muted, #94a3b8);
}

.liste-durumu__metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}

.liste-durumu__metin span {
  color: var(--text-secondary, #64748b);
  font-size: var(--font-md);
}
</style>