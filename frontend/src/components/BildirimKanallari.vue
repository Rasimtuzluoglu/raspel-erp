<template>
  <div
    class="kanallar"
    data-test="bildirim-kanallari"
  >
    <div class="kanal-bolum">
      <h4 class="kanal-baslik">
        {{ t('bildirim.masaustuBaslik') }}
      </h4>
      <div
        v-if="masaustuIzinli"
        class="kanal-satir"
        data-test="kanal-masaustu-acik"
      >
        <i
          class="pi pi-check-circle kanal-ikon kanal-ikon--ok"
          aria-hidden="true"
        />
        <span>{{ t('bildirim.masaustuAcik') }}</span>
      </div>
      <div
        v-else
        class="kanal-satir"
      >
        <i
          class="pi pi-exclamation-triangle kanal-ikon kanal-ikon--uyari"
          aria-hidden="true"
        />
        <span>{{ t('bildirim.tarayiciIzni') }}</span>
        <Button
          :label="t('bildirim.izinVer')"
          size="small"
          class="p-button-outlined"
          @click="masaustuIzinIste"
        />
      </div>
    </div>

    <div class="kanal-bolum">
      <h4 class="kanal-baslik">
        {{ t('bildirim.pushBaslik') }}
      </h4>
      <div
        v-if="!pushDestek"
        class="kanal-satir"
      >
        <i
          class="pi pi-times-circle kanal-ikon kanal-ikon--notr"
          aria-hidden="true"
        />
        <span>{{ t('bildirim.pushDesteklenmiyor') }}</span>
      </div>
      <div
        v-else-if="pushAktif"
        class="kanal-satir"
        data-test="kanal-push-acik"
      >
        <i
          class="pi pi-check-circle kanal-ikon kanal-ikon--ok"
          aria-hidden="true"
        />
        <span>{{ t('bildirim.pushAcik') }}</span>
        <Button
          :label="t('bildirim.kapat')"
          size="small"
          class="p-button-outlined"
          @click="pushKapat"
        />
      </div>
      <div
        v-else
        class="kanal-satir"
      >
        <i
          class="pi pi-mobile kanal-ikon kanal-ikon--uyari"
          aria-hidden="true"
        />
        <span>{{ t('bildirim.pushKapali') }}</span>
        <Button
          :label="t('bildirim.ac')"
          size="small"
          class="p-button-outlined"
          @click="pushIzinIste"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useMasaustuBildirim } from '../composables/useMasaustuBildirim.js'
import { usePushBildirim } from '../composables/usePushBildirim.js'

const { t } = useI18n()
const { izinli: masaustuIzinli, izinIste: masaustuIzinIste } = useMasaustuBildirim()
const {
  destek: pushDestek,
  aktif: pushAktif,
  izinIste: pushIzinIste,
  aboneKaldir: pushKapat,
  durumYenile: pushDurumYenile
} = usePushBildirim()

onMounted(() => {
  pushDurumYenile()
})
</script>

<style scoped>
.kanallar {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  margin-top: var(--space-6);
  padding-top: var(--space-6);
  border-top: 1px solid var(--border);
}
.kanal-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.kanal-baslik {
  margin: 0;
  font-size: var(--font-sm);
  font-weight: var(--weight-bold);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-muted);
}
.kanal-satir {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.kanal-satir :deep(.p-button) {
  margin-left: auto;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
}
.kanal-ikon {
  font-size: var(--font-lg);
}
.kanal-ikon--ok {
  color: var(--success-text);
}
.kanal-ikon--uyari {
  color: var(--warning-text);
}
.kanal-ikon--notr {
  color: var(--text-muted);
}
</style>
