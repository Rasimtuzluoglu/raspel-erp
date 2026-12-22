<template>
  <div class="son-urunler-panel">
    <div class="son-urunler-ust">
      <i class="pi pi-history" />
      <span>{{ $t('faturaKalemleri.sonUrunlerBaslik') }}</span>
      <button
        type="button"
        class="son-urunler-kapat"
        :title="$t('faturaKalemleri.gizle')"
        @click="$emit('gizle')"
      >
        <i class="pi pi-times" />
      </button>
    </div>
    <div class="son-urunler-liste">
      <button
        v-for="(u, idx) in (urunler || [])"
        :key="u?.stokId || idx"
        type="button"
        class="son-urun-item"
        @click="$emit('ekle', u)"
      >
        <span class="son-urun-ad">{{ u?.stokAd || (u?.stokId ? $t('faturaKalemleri.urunNo', { id: u.stokId }) : $t('faturaKalemleri.urun')) }}</span>
        <span class="son-urun-bilgi">{{ u?.sonAlisTarihi || '' }} · {{ $t('faturaKalemleri.adet', { n: u?.adet || 1 }) }}</span>
        <span class="son-urun-fiyat">{{ formatCurrency(u?.sonBirimFiyat || 0) }}</span>
        <i class="pi pi-plus son-urun-ekle" />
      </button>
    </div>
  </div>
</template>

<script setup>
import { formatCurrency } from '../utils/format.js'

defineProps({
  urunler: { type: Array, default: () => [] }
})

defineEmits(['ekle', 'gizle'])
</script>

<style scoped>
.son-urunler-panel {
  background: color-mix(in srgb, var(--emerald-500) 6%, transparent);
  border: 1px solid color-mix(in srgb, var(--emerald-500) 25%, transparent);
  border-radius: var(--radius-lg);
  padding: 12px 14px;
  margin-bottom: 15px;
}
.son-urunler-ust {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--emerald-400);
  margin-bottom: 10px;
}
.son-urunler-kapat {
  margin-left: auto;
  background: none;
  border: none;
  color: var(--slate-400);
  cursor: pointer;
  font-size: var(--font-md);
  padding: 2px 4px;
}
.son-urunler-kapat:hover {
  color: var(--red-400);
}
.son-urunler-liste {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.son-urun-item {
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--bg-card);
  border: 1px solid color-mix(in srgb, var(--emerald-500) 20%, transparent);
  border-radius: var(--radius-md);
  padding: 8px 12px;
  cursor: pointer;
  transition: all 0.2s;
  color: var(--text-primary);
}
.son-urun-item:hover {
  border-color: var(--emerald-500);
  background: color-mix(in srgb, var(--emerald-500) 10%, transparent);
  transform: translateY(-1px);
}
.son-urun-ad {
  font-size: var(--font-md);
  font-weight: 600;
}
.son-urun-bilgi {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.son-urun-fiyat {
  font-size: var(--font-xs);
  color: var(--emerald-400);
  font-weight: 600;
}
.son-urun-ekle {
  font-size: var(--font-xs);
  color: var(--emerald-500);
}
</style>
