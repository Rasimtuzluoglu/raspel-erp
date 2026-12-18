<template>
  <AppDialog
    :visible="visible"
    :header="t('iadeler.iadeFisiOnizleme')"
    modal
    size="sm"
    @update:visible="emit('update:visible', $event)"
  >
    <div
      v-if="iade"
      class="iade-fis-onizleme"
    >
      <div class="iade-fis-kagit">
        <div class="fis-ust">
          <div>
            <div class="fis-firma">
              {{ sirketAdi || 'RASPEL ERP' }}
            </div>
          </div>
          <div class="fis-ust-sag">
            <div class="fis-tur">
              {{ t('iadeler.iadeFisi') }}
            </div>
            <div class="fis-no">
              {{ t('iadeler.iadeFisNo') }}: {{ iade.iadeFisNo || '—' }}
            </div>
          </div>
        </div>
        <div class="fis-bilgi">
          <div class="fis-bilgi-satir">
            <span class="fis-etiket">{{ t('common.date') }}:</span>
            <span>{{ formatDate(iade.tarih) }}</span>
          </div>
          <div class="fis-bilgi-satir">
            <span class="fis-etiket">{{ t('iadeler.cariHesap') }}:</span>
            <span>{{ iade.cariHesapAd || (iade.cariHesapId ? '#' + iade.cariHesapId : '-') }}</span>
          </div>
          <div class="fis-bilgi-satir">
            <span class="fis-etiket">{{ t('iadeler.neden') }}:</span>
            <span>{{ nedenEtiketi || iade.nedenKodu || '-' }}</span>
          </div>
          <div
            v-if="iade.nedenAciklama"
            class="fis-bilgi-satir fis-aciklama"
          >
            <span class="fis-etiket">{{ t('iadeler.nedenAciklama') }}:</span>
            <span>{{ iade.nedenAciklama }}</span>
          </div>
        </div>
        <div class="fis-kalemler">
          <div
            v-for="(k, idx) in iade.kalemler || []"
            :key="k.id ?? idx"
            class="fis-kalem"
          >
            <div class="fis-kalem-ust">
              <span class="fis-kalem-ad">{{ k.stokAd || k.aciklama || '-' }}</span>
              <span class="fis-kalem-tutar">{{ formatCurrency(kalemTutari(k)) }}</span>
            </div>
            <div class="fis-kalem-alt">
              <span>{{ k.miktar }}{{ k.birim ? ' ' + k.birim : '' }} × {{ formatCurrency(k.birimFiyat) }}</span>
              <Tag
                :value="k.stokDurumu === 'HASARLI' ? t('iadeler.hasarli') : t('iadeler.satilabilir')"
                :severity="k.stokDurumu === 'HASARLI' ? 'danger' : 'success'"
              />
            </div>
            <div
              v-if="k.stokDurumu === 'HASARLI' && k.hasarAciklama"
              class="fis-hasar-not"
            >
              {{ t('iadeler.hasarAciklama') }}: {{ k.hasarAciklama }}
            </div>
          </div>
        </div>
        <div class="fis-toplam">
          <span>{{ t('iadeler.toplam') }}</span>
          <strong>{{ formatCurrency(toplamTutar) }}</strong>
        </div>
        <div
          v-if="iade.yoneticiOnaylayanId != null || iade.yoneticiOnayTarihi"
          class="fis-onay"
        >
          <div v-if="iade.yoneticiOnaylayanId != null">
            {{ t('iadeler.yoneticiOnaylayan') }}: {{ iade.yoneticiOnaylayanId }}
          </div>
          <div v-if="iade.yoneticiOnayTarihi">
            {{ t('iadeler.yoneticiOnayTarihi') }}: {{ iade.yoneticiOnayTarihi }}
          </div>
        </div>
      </div>
    </div>
    <template #footer>
      <Button
        :label="t('common.close')"
        severity="secondary"
        text
        @click="emit('update:visible', false)"
      />
      <Button
        :label="t('iadeler.iadeFisiYazdir')"
        icon="pi pi-print"
        data-test="iade-fis-yazdir"
        @click="emit('yazdir')"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import { formatCurrency, formatDate } from '../utils/format.js'

const { t } = useI18n()

const props = defineProps({
  visible: { type: Boolean, default: false },
  iade: { type: Object, default: null },
  nedenEtiketi: { type: String, default: '' },
  sirketAdi: { type: String, default: '' }
})

const emit = defineEmits(['update:visible', 'yazdir'])

const kalemTutari = (k) =>
  k.tutar != null ? Number(k.tutar) : Number(k.miktar || 0) * Number(k.birimFiyat || 0)

const toplamTutar = computed(() => {
  if (!props.iade) return 0
  if (props.iade.tutar != null) return Number(props.iade.tutar)
  return (props.iade.kalemler || []).reduce((top, k) => top + kalemTutari(k), 0)
})
</script>

<style scoped>
.iade-fis-onizleme {
  display: flex;
  justify-content: center;
}
.iade-fis-kagit {
  width: min(100%, 32em);
  padding: var(--space-6);
  background: white;
  color: black;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  font-size: 0.85em;
  line-height: 1.45;
}
.fis-ust {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: var(--space-4);
  padding-bottom: var(--space-4);
  border-bottom: 2px solid black;
}
.fis-firma {
  font-size: 1.1em;
  font-weight: var(--weight-bold);
}
.fis-ust-sag {
  text-align: right;
}
.fis-tur {
  font-size: 1.15em;
  font-weight: var(--weight-bold);
}
.fis-no {
  font-size: 0.9em;
  margin-top: var(--space-1);
}
.fis-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  margin: var(--space-4) 0;
}
.fis-bilgi-satir {
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
  overflow-wrap: anywhere;
}
.fis-etiket {
  font-weight: var(--weight-semibold);
}
.fis-aciklama {
  color: dimgray;
}
.fis-kalemler {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.fis-kalem {
  padding-bottom: var(--space-3);
  border-bottom: 1px solid lightgray;
}
.fis-kalem-ust {
  display: flex;
  justify-content: space-between;
  gap: var(--space-3);
}
.fis-kalem-ad {
  flex: 1 1 auto;
  min-width: 0;
  overflow-wrap: anywhere;
  font-weight: var(--weight-semibold);
}
.fis-kalem-tutar {
  flex: 0 0 auto;
  white-space: nowrap;
}
.fis-kalem-alt {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-2);
  margin-top: var(--space-1);
  font-size: 0.92em;
  color: dimgray;
}
.fis-hasar-not {
  margin-top: var(--space-1);
  font-size: 0.9em;
  color: firebrick;
  overflow-wrap: anywhere;
}
.fis-toplam {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-3);
  margin-top: var(--space-4);
  padding-top: var(--space-3);
  border-top: 2px solid black;
  font-size: 1.1em;
  font-weight: var(--weight-bold);
}
.fis-onay {
  margin-top: var(--space-4);
  padding-top: var(--space-3);
  border-top: 1px solid lightgray;
  font-size: 0.9em;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
</style>
