<template>
  <div
    v-if="favoriler.length"
    class="favori-section"
    data-test="favori-section"
  >
    <div class="favori-baslik">
      <i class="pi pi-star-fill" /> {{ t('hizliSatis.favoriler') }}
      <small class="favori-ipucu">{{ t('hizliSatis.favoriIpucu') }}</small>
    </div>
    <div class="favori-grid">
      <div
        v-for="(f, idx) in favoriler"
        :key="f.id"
        class="favori-chip"
        data-test="favori-chip"
      >
        <button
          type="button"
          class="favori-sec"
          :title="f.stokKodu ? `${f.stokKodu} - ${f.ad}` : f.ad"
          @click="$emit('sec', f)"
        >
          <span
            v-if="idx < 9"
            class="favori-tus"
          >Alt+{{ idx + 1 }}</span>
          <span class="favori-ad">{{ f.ad }}</span>
          <span class="favori-fiyat">{{ formatCurrency(f.satisFiyati ?? f.fiyat ?? 0) }}</span>
        </button>
        <button
          type="button"
          class="favori-cikar"
          :aria-label="t('hizliSatis.favoriCikar', { ad: f.ad })"
          :title="t('hizliSatis.favoriCikar', { ad: f.ad })"
          data-test="favori-cikar"
          @click="$emit('cikar', f.id)"
        >
          <i class="pi pi-times" />
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../utils/format.js'

defineProps({
  favoriler: { type: Array, default: () => [] }
})
defineEmits(['sec', 'cikar'])

const { t } = useI18n()
</script>

<style scoped>
.favori-section {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;
}
.favori-baslik {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--font-sm);
  font-weight: 700;
  color: var(--text-primary);
}
.favori-ipucu {
  font-weight: 500;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.favori-grid {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 4px;
  scrollbar-width: thin;
}
.favori-chip {
  display: inline-flex;
  align-items: stretch;
  flex: 0 0 auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  overflow: hidden;
}
.favori-sec {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-height: 44px;
  padding: 6px 10px;
  border: 0;
  background: transparent;
  color: var(--text-primary);
  cursor: pointer;
  max-width: 240px;
}
.favori-sec:hover {
  background: var(--accent-soft);
}
.favori-tus {
  font-size: var(--font-2xs);
  font-weight: 700;
  padding: 1px 5px;
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-muted);
  white-space: nowrap;
}
.favori-ad {
  font-size: var(--font-sm);
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.favori-fiyat {
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.favori-cikar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  border: 0;
  border-left: 1px solid var(--border);
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
}
.favori-cikar:hover {
  color: var(--danger);
  background: var(--danger-soft);
}
@media (pointer: coarse) {
  .favori-cikar {
    min-width: var(--dokunma-hedef);
  }
}
</style>
