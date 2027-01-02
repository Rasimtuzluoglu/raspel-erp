<template>
  <AppDialog
    :visible="visible"
    :header="t('hizliSatis.bugunkuSatislar', { n: satislar.length })"
    :modal="true"
    size="xs"
    @update:visible="emit('update:visible', $event)"
  >
    <div class="gunluk-liste">
      <div class="gunluk-arama">
        <IconField class="gunluk-arama-kutu">
          <InputIcon class="pi pi-search" />
          <InputText
            v-model="arama"
            :placeholder="t('hizliSatis.fisAraYer')"
            class="w-full"
            data-test="gunluk-arama"
            :aria-label="t('hizliSatis.fisAraYer')"
          />
        </IconField>
      </div>
      <div
        v-if="filtreliSatislar.length === 0"
        class="sepet-bos"
      >
        {{ arama.trim() ? t('hizliSatis.fisAraYok') : t('hizliSatis.bugunSatisYok') }}
      </div>
      <template v-else>
        <div class="gunluk-toplam">
          <span>{{ t('hizliSatis.bugunkuSatislar', { n: filtreliSatislar.length }) }}</span>
          <strong>{{ formatCurrency(toplam) }}</strong>
        </div>
        <div
          v-for="s in filtreliSatislar"
          :key="s.id"
          class="gunluk-satis-satir"
        >
          <div class="gunluk-satis-bilgi">
            <span class="gunluk-satis-no">{{ s.faturaNumarasi }}</span>
            <span class="gunluk-satis-cari">{{ s.cariHesapAd || t('hizliSatis.anlik') }}</span>
          </div>
          <span class="gunluk-satis-tutar">{{ formatCurrency(s.genelToplam) }}</span>
          <button
            type="button"
            class="gunluk-satis-goruntule"
            :title="t('satis.goruntule')"
            :aria-label="t('satis.goruntule')"
            @click="emit('goruntule', s)"
          >
            <i class="pi pi-eye" />
          </button>
          <button
            type="button"
            class="gunluk-satis-iade"
            :title="t('hizliSatis.iadeDegisimBaslik')"
            :aria-label="`${t('hizliSatis.iadeDegisimBaslik')} - ${s.faturaNumarasi}`"
            data-test="gunluk-iade-degisim"
            @click="emit('iade-degisim', s)"
          >
            <i class="pi pi-replay" />
          </button>
        </div>
      </template>
    </div>
    <template #footer>
      <Button
        :label="t('common.refresh')"
        icon="pi pi-refresh"
        class="p-button-text"
        @click="emit('yenile')"
      />
      <Button
        :label="t('common.close')"
        icon="pi pi-times"
        class="p-button-text"
        @click="emit('update:visible', false)"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../utils/format.js'
import AppDialog from './AppDialog.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  satislar: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:visible', 'yenile', 'goruntule', 'iade-degisim'])
const { t } = useI18n()

/** Fis no / cari adi / kalem adi-stok kodu ile gunluk satis aramasi. */
const arama = ref('')
const filtreliSatislar = computed(() => {
  const q = arama.value.trim().toLocaleLowerCase('tr-TR')
  if (!q) return props.satislar
  return props.satislar.filter((s) => {
    const alanlar = [s.faturaNumarasi, s.cariHesapAd, s.aciklama]
    for (const k of s.kalemler || []) {
      alanlar.push(k.stokAd, k.stokKodu, k.aciklama)
    }
    return alanlar.some((v) => String(v || '').toLocaleLowerCase('tr-TR').includes(q))
  })
})

const toplam = computed(() =>
  filtreliSatislar.value.reduce((acc, s) => acc + (Number(s.genelToplam) || 0), 0)
)
</script>

<style scoped>
.gunluk-liste {
  display: flex;
  flex-direction: column;
}
.sepet-bos {
  text-align: center;
  padding: 20px;
  color: var(--text-muted);
  font-size: var(--font-md);
}
.gunluk-toplam {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px 12px;
  margin-bottom: 6px;
  border-radius: var(--radius-lg);
  background: var(--bg-muted, color-mix(in srgb, var(--slate-400) 8%, transparent));
  border: 1px solid var(--border);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.gunluk-toplam strong {
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.gunluk-satis-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 8px 0;
  border-bottom: 1px solid var(--border);
}
.gunluk-satis-bilgi {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}
.gunluk-satis-no {
  font-size: var(--font-xs);
  font-weight: 600;
}
.gunluk-satis-cari {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.gunluk-satis-tutar {
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.gunluk-satis-goruntule {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border-radius: var(--radius-md);
  border: 1px solid var(--border);
  background: var(--bg-card);
  color: var(--text-secondary);
  cursor: pointer;
}
.gunluk-satis-goruntule:hover {
  color: var(--accent-text);
  border-color: var(--accent-border);
}
.gunluk-satis-iade {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border-radius: var(--radius-md);
  border: 1px solid var(--border);
  background: var(--bg-card);
  color: var(--text-secondary);
  cursor: pointer;
}
.gunluk-satis-iade:hover {
  color: var(--warning-text);
  border-color: var(--warning-border);
}
.gunluk-arama {
  margin-bottom: var(--space-2);
}
.gunluk-arama-kutu {
  width: 100%;
}
@media (pointer: coarse) {
  .gunluk-satis-goruntule,
  .gunluk-satis-iade {
    width: var(--dokunma-hedef);
    height: var(--dokunma-hedef);
  }
}
</style>
