<template>
  <div
    class="stok-kart"
    :class="{ 'dusuk-stok': stok.minMiktar && stok.miktar <= stok.minMiktar }"
    @click="$emit('sec', stok)"
  >
    <div
      class="kart-gorsel"
      :class="{ 'gorsel-yok': !(stok.fotoThumbUrl || stok.fotoUrl) }"
    >
      <img
        v-if="stok.fotoThumbUrl || stok.fotoUrl"
        :src="stok.fotoThumbUrl || stok.fotoUrl"
        :alt="stok.ad"
        loading="lazy"
        decoding="async"
      >
      <span
        v-else
        class="kart-gorsel-harf"
        aria-hidden="true"
      >{{ basHarfler }}</span>
    </div>
    <div class="kart-ust">
      <div
        v-if="stok.stokKodu"
        class="stok-kod"
      >
        {{ stok.stokKodu }}
      </div>
      <span
        v-if="stok.stokGrubu"
        class="grup-eti"
      >{{ stok.stokGrubu }}</span>
      <span
        v-if="stok.ustStokId"
        class="varyant-eti"
      >{{ t('stoklar.varyantRozeti') }}<template v-if="stok.varyantOzellikleri"> · {{ stok.varyantOzellikleri }}</template></span>
      <span
        v-if="stok.teraziTipi"
        class="terazi-eti"
      >{{ t('stoklar.teraziRozeti') }}<template v-if="stok.pluKodu"> · {{ stok.pluKodu }}</template></span>
      <span
        v-if="stok.minMiktar && stok.miktar <= stok.minMiktar"
        class="uyari-eti"
      ><i class="pi pi-exclamation-triangle" /> {{ t('stoklar.colKritik') }}</span>
    </div>
    <h2>{{ stok.ad }}</h2>
    <div class="kart-bilgi">
      <div class="bilgi-item">
        <span class="bilgi-label">{{ t('stoklar.colMiktar') }}</span>
        <span
          class="bilgi-deger"
          :class="stok.miktar <= (stok.minMiktar || 0) ? 'kritik' : 'normal'"
        >
          {{ stok.miktar }} {{ stok.birim || '' }}
        </span>
      </div>
      <div class="bilgi-item">
        <span class="bilgi-label">{{ t('stoklar.alisFiyati') }}</span>
        <span class="bilgi-deger fiyat">{{ formatCurrency(stok.fiyat) }}</span>
      </div>
      <div class="bilgi-item">
        <span class="bilgi-label">{{ t('stoklar.satisFiyati') }}</span>
        <span class="bilgi-deger fiyat">{{ stok.satisFiyati ? formatCurrency(stok.satisFiyati) : '-' }}</span>
      </div>
    </div>
    <div class="kart-alt-bilgi">
      <span
        v-if="marj != null"
        class="marj-eti"
        :class="marj < 0 ? 'negatif' : 'pozitif'"
      >{{ t('stoklar.karMarji') }}: %{{ marj }}</span>
      <span
        v-if="stok.tedarikciAd"
        class="tedarikci-eti"
      ><i class="pi pi-building" /> {{ stok.tedarikciAd }}</span>
    </div>
    <div class="kart-islem">
      <Button
        icon="pi pi-pencil"
        class="p-button-rounded p-button-info p-button-sm"
        :aria-label="$t('common.edit')"
        :title="$t('common.edit')"
        @click.stop="$emit('duzenle', stok)"
      />
      <Button
        icon="pi pi-trash"
        class="p-button-rounded p-button-danger p-button-sm"
        :aria-label="$t('common.delete')"
        :title="$t('common.delete')"
        @click.stop="$emit('sil', stok.id)"
      />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../utils/format.js'

const props = defineProps({
  stok: { type: Object, required: true }
})
defineEmits(['sec', 'duzenle', 'sil'])
const { t } = useI18n()

// Görseli olmayan kartlarda bos kutu yerine tutarli bas harf fallback'i.
const basHarfler = computed(() => {
  const temiz = String(props.stok?.ad || '').trim()
  if (!temiz) return '?'
  const kelimeler = temiz.split(/\s+/).filter(Boolean)
  if (kelimeler.length > 1) return (kelimeler[0][0] + kelimeler[1][0]).toLocaleUpperCase('tr-TR')
  return temiz.slice(0, 2).toLocaleUpperCase('tr-TR')
})

// Satış - alış üzerinden kâr marjı (%)
const marj = computed(() => {
  const alis = Number(props.stok?.fiyat || 0)
  const satis = Number(props.stok?.satisFiyati || 0)
  if (!alis || !satis) return null
  return Math.round(((satis - alis) / alis) * 1000) / 10
})
</script>

<style scoped>
.stok-kart {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-7);
  cursor: pointer;
  box-shadow: var(--elev-1);
  transition:
    transform var(--dur-base) var(--ease-standard),
    box-shadow var(--dur-base) var(--ease-standard),
    border-color var(--dur-base) var(--ease-standard);
}
.stok-kart:hover {
  box-shadow: var(--elev-2);
  border-color: var(--accent-soft-strong);
}
@media (hover: hover) and (pointer: fine) {
  .stok-kart:hover {
    transform: translateY(-2px);
  }
}
.stok-kart:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.stok-kart.dusuk-stok {
  border-color: var(--danger-border);
}
@media (hover: hover) and (pointer: fine) {
  .stok-kart.dusuk-stok:hover {
    border-color: var(--danger-text);
  }
}
.kart-gorsel {
  height: 120px;
  margin: -6px -4px var(--space-5);
  border-radius: var(--radius-md);
  overflow: hidden;
  background: var(--bg-muted, color-mix(in srgb, var(--slate-400) 8%, transparent));
}
.kart-gorsel img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.kart-gorsel.gorsel-yok {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--accent-text);
  background: var(--accent-soft);
  border: 1px solid var(--accent-border);
}
.kart-gorsel-harf {
  font-size: var(--font-3xl);
  font-weight: var(--weight-bold);
  letter-spacing: 0.02em;
  line-height: 1;
  user-select: none;
}
.kart-ust {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-4);
}
.stok-kod {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-weight: var(--weight-semibold);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.uyari-eti {
  font-size: var(--font-xs);
  color: var(--danger-on-soft);
  background: var(--danger-soft);
  padding: 2px var(--space-3);
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  gap: 3px;
}
.varyant-eti,
.terazi-eti {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  padding: 2px var(--space-3);
  border-radius: var(--radius-sm);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 140px;
}
.grup-eti {
  font-size: var(--font-xs);
  color: var(--accent-text);
  background: var(--accent-soft);
  border: 1px solid var(--accent-border);
  padding: 2px var(--space-3);
  border-radius: var(--radius-sm);
  margin-right: auto;
}
.kart-alt-bilgi {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin-bottom: var(--space-4);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.marj-eti.negatif {
  color: var(--danger-text);
  font-weight: 600;
}
.marj-eti.pozitif {
  color: var(--success-text);
  font-weight: 600;
}
.tedarikci-eti {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 60%;
}
.bilgi-deger.fiyat {
  font-size: var(--font-lg);
}
.stok-kart h2 {
  margin: 0 0 var(--space-5);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.kart-bilgi {
  display: flex;
  gap: var(--space-6);
  margin-bottom: var(--space-5);
}
.bilgi-item {
  flex: 1;
}
.bilgi-label {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  margin-bottom: 3px;
  text-transform: uppercase;
}
.bilgi-deger {
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  font-variant-numeric: tabular-nums;
}
.bilgi-deger.normal {
  color: var(--success-text);
}
.bilgi-deger.kritik {
  color: var(--danger-text);
}
.kart-islem {
  display: flex;
  gap: var(--space-3);
  justify-content: flex-end;
  padding-top: var(--space-5);
  border-top: 1px solid var(--border);
}
@media (prefers-reduced-motion: reduce) {
  .stok-kart {
    transition: none;
  }
  .stok-kart:hover {
    transform: none;
  }
}
</style>