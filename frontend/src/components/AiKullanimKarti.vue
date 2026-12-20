<template>
  <PanelKart
    class="ai-kullanim-kart"
    :baslik="t('aiKullanim.baslik')"
    :alt-baslik="t('aiKullanim.altBaslik')"
    ikon="pi pi-gauge"
    :yukleniyor="yukleniyor"
    data-test="ai-kullanim-kart"
  >
    <template #ust>
      <Button
        icon="pi pi-refresh"
        class="p-button-rounded p-button-text p-button-sm no-print"
        :aria-label="t('aiKullanim.yenile')"
        :loading="yukleniyor"
        data-test="ai-kullanim-yenile"
        @click="yukle"
      />
    </template>

    <div
      v-if="hata"
      class="ai-kullanim-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ hata }}</span>
      <Button
        :label="t('common.retry')"
        icon="pi pi-refresh"
        size="small"
        text
        @click="yukle"
      />
    </div>

    <div
      v-else
      class="ai-kullanim-govde"
    >
      <div class="ai-kullanim-ozet">
        <div class="ai-kullanim-oge">
          <span>{{ t('aiKullanim.gunlukSorgu') }}</span>
          <strong data-test="ai-gunluk">{{ gunlukKullanim }} / {{ gunlukLimit }}</strong>
        </div>
        <div class="ai-kullanim-oge">
          <span>{{ t('aiKullanim.aylikMaliyet') }}</span>
          <strong data-test="ai-maliyet">{{ formatPara(aylikMaliyet) }}</strong>
          <small>{{ t('aiKullanim.butceDegeri', { tutar: formatPara(aylikButce) }) }}</small>
        </div>
        <div class="ai-kullanim-oge">
          <span>{{ t('aiKullanim.kalanButce') }}</span>
          <strong data-test="ai-kalan">{{ formatPara(kalanButce) }}</strong>
        </div>
      </div>

      <div class="ai-kullanim-bar-alan">
        <div class="ai-kullanim-bar-ust">
          <span>{{ t('aiKullanim.butceKullanimi') }}</span>
          <strong data-test="ai-oran">%{{ yuzde }}</strong>
        </div>
        <div
          class="ai-kullanim-bar"
          role="progressbar"
          :aria-label="t('aiKullanim.butceKullanimi')"
          :aria-valuenow="yuzde"
          aria-valuemin="0"
          aria-valuemax="100"
        >
          <div
            class="ai-kullanim-bar-dolgu"
            :class="barSinifi"
            :style="{ width: `${yuzde}%` }"
          />
        </div>
      </div>

      <p
        v-if="limitAsildi"
        class="ai-kullanim-uyari"
        role="status"
        data-test="ai-limit-uyari"
      >
        <i
          class="pi pi-exclamation-circle"
          aria-hidden="true"
        /> {{ t('aiKullanim.limitAsildi') }}
      </p>
      <p
        v-else-if="yuzde >= 80"
        class="ai-kullanim-uyari"
        role="status"
        data-test="ai-butce-uyari"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        /> {{ t('aiKullanim.butceUyarisi') }}
      </p>

      <small class="ai-kullanim-son">{{ t('aiKullanim.sonKullanim') }}: {{ sonKullanim }}</small>
    </div>
  </PanelKart>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import PanelKart from './PanelKart.vue'
import { raporAPI } from '../api/index.js'
import { formatPara, formatTarihSaat } from '../utils/format.js'

const { t } = useI18n()
const veri = ref(null)
const yukleniyor = ref(false)
const hata = ref('')

const gunlukKullanim = computed(() => Number(veri.value?.gunlukKullanim) || 0)
const gunlukLimit = computed(() => Number(veri.value?.gunlukLimit) || 0)
const aylikMaliyet = computed(() => Number(veri.value?.aylikMaliyet) || 0)
const aylikButce = computed(() => Number(veri.value?.aylikButce) || 0)
const kalanButce = computed(() => Number(veri.value?.kalanButce) || 0)
const limitAsildi = computed(() => Boolean(veri.value?.limitAsildi))
const yuzde = computed(() => {
  const oran = Number(veri.value?.butceKullanimOrani)
  if (!Number.isFinite(oran)) return 0
  return Math.min(100, Math.max(0, Math.round(oran * 100)))
})
const barSinifi = computed(() => {
  if (limitAsildi.value || yuzde.value >= 95) return 'tehlike'
  if (yuzde.value >= 80) return 'uyari'
  return 'iyi'
})
const sonKullanim = computed(() =>
  veri.value?.sonKullanim ? formatTarihSaat(veri.value.sonKullanim, '-') : t('aiKullanim.hicKullanilmadi')
)

const yukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  try {
    const r = await raporAPI.aiKullanim()
    veri.value = r.data || {}
  } catch {
    hata.value = t('aiKullanim.yuklenemedi')
  } finally {
    yukleniyor.value = false
  }
}

onMounted(yukle)
defineExpose({ yukle })
</script>

<style scoped>
.ai-kullanim-kart {
  margin-bottom: var(--space-6);
}
.ai-kullanim-govde {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.ai-kullanim-ozet {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(150px, 100%), 1fr));
  gap: var(--space-4);
}
.ai-kullanim-oge {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.ai-kullanim-oge span {
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
.ai-kullanim-oge strong {
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
}
.ai-kullanim-oge small {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.ai-kullanim-bar-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.ai-kullanim-bar-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.ai-kullanim-bar-ust strong {
  color: var(--text-primary);
}
.ai-kullanim-bar {
  width: 100%;
  height: var(--space-3);
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.ai-kullanim-bar-dolgu {
  height: 100%;
  border-radius: var(--radius-pill);
  transition: width var(--dur-base) var(--ease-standard);
}
.ai-kullanim-bar-dolgu.iyi {
  background: var(--success);
}
.ai-kullanim-bar-dolgu.uyari {
  background: var(--warning);
}
.ai-kullanim-bar-dolgu.tehlike {
  background: var(--danger);
}
.ai-kullanim-uyari {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--warning-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-sm);
}
.ai-kullanim-son {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.ai-kullanim-hata {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--danger-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
@media (prefers-reduced-motion: reduce) {
  .ai-kullanim-bar-dolgu {
    transition: none;
  }
}
</style>
