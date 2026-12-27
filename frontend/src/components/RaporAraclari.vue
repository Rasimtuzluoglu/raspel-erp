<template>
  <!-- Dışa aktarma çubuğu: rapor başlığının altında yapışkan tek satır.
       İşlem yoksa (PDF/Excel/e-posta tanımlı değilse) boş çubuk çizilmez. -->
  <div
    v-if="pdf || excel || eposta"
    class="rapor-araclari"
    role="toolbar"
    :aria-label="t('raporlar.raporAraclari')"
  >
    <span class="rapor-araclari-baslik">
      <i
        class="pi pi-download"
        aria-hidden="true"
      />{{ t('raporlar.raporAraclari') }}
    </span>
    <span class="arac-bosluk" />
    <Button
      v-if="pdf"
      icon="pi pi-file-pdf"
      :label="t('raporlar.pdf')"
      size="small"
      outlined
      @click="pdf()"
    />
    <Button
      v-if="excel"
      icon="pi pi-file-excel"
      :label="t('raporlar.excelIndir')"
      size="small"
      outlined
      @click="excel()"
    />
    <Button
      v-if="eposta"
      icon="pi pi-envelope"
      :label="t('raporlar.epostaGonder')"
      size="small"
      outlined
      @click="eposta()"
    />
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

defineProps({
  pdf: { type: Function, default: null },
  excel: { type: Function, default: null },
  eposta: { type: Function, default: null }
})
</script>

<style scoped>
.rapor-araclari {
  position: sticky;
  top: var(--space-3);
  z-index: 5;
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3) var(--space-4);
  margin-bottom: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.rapor-araclari-baslik {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.04em;
}
.rapor-araclari-baslik i {
  color: var(--accent-text);
}
.arac-bosluk {
  flex: 1 1 auto;
}
@media (max-width: 640px) {
  .rapor-araclari {
    gap: var(--space-2);
    padding: var(--space-2) var(--space-3);
  }
  /* Etiket gizlenir: üç dışa aktarma düğmesi tek satıra sığsın.
     Araç çubuğunun erişilebilir adı role/aria-label'da kalır. */
  .rapor-araclari-baslik,
  .arac-bosluk {
    display: none;
  }
  /* Mobilde ikon yerine etiket yeterli: üç işlem tek satıra sığar. */
  .rapor-araclari :deep(.p-button-icon) {
    display: none;
  }
  .rapor-araclari :deep(.p-button) {
    min-height: 44px;
    flex: 0 1 auto;
  }
}
</style>
