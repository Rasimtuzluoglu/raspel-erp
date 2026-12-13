<template>
  <div
    class="asama"
    :class="{ 'asama--iptal': iptal, 'asama--etiketli': etiketli }"
    role="img"
    :aria-label="ozet"
  >
    <span
      class="asama-ray"
      aria-hidden="true"
    >
      <span
        v-for="(adim, i) in adimlar"
        :key="adim.anahtar"
        class="asama-adim"
      >
        <span
          class="asama-nokta"
          :class="`asama-nokta--${adim.durum}`"
          :title="adim.etiket"
        >
          <!-- Bekleyen adim bos halka kalir: icon "yapilabilir" degil "bekliyor" okunur. -->
          <i
            v-if="adim.durum !== 'bekliyor'"
            :class="adim.durum === 'tamam' ? 'pi pi-check' : adim.ikon"
          />
        </span>
        <span
          v-if="i < adimlar.length - 1"
          class="asama-cizgi"
          :class="{ 'asama-cizgi--tamam': adim.durum === 'tamam' }"
        />
      </span>
    </span>
    <span
      v-if="etiketli && etiketMetni"
      class="asama-metin"
    >{{ etiketMetni }}</span>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const props = defineProps({
  /** [{ anahtar, etiket, ikon, durum: 'tamam' | 'aktif' | 'bekliyor' }] */
  adimlar: { type: Array, default: () => [] },
  /** Iptal edilen kayitlarda tum adimlar notr/kirmizi gosterilir. */
  iptal: { type: Boolean, default: false },
  /** Aktif adimin adini noktalarin yaninda yazar (mobil kartlar). */
  etiketli: { type: Boolean, default: false },
  /** Hicbir adim tamamlanmadan gosterilecek metin (orn. "Taslak"). */
  bosEtiket: { type: String, default: '' }
})

const { t } = useI18n()

const tamamSayisi = computed(() => props.adimlar.filter((a) => a.durum === 'tamam').length)
const sonTamamlanan = computed(() => {
  const tamam = props.adimlar.filter((a) => a.durum === 'tamam')
  return tamam[tamam.length - 1] || null
})
const aktifAdim = computed(() => {
  const aktif = props.adimlar.find((a) => a.durum === 'aktif')
  return aktif || props.adimlar[props.adimlar.length - 1] || null
})

/**
 * Mobil etiket son TAMAMLANAN asamayi yazar; hicbiri tamamlanmadiysa notr
 * metne duser. "Siradaki adim" yazmak durum etiketiyle celisiyordu.
 */
const etiketMetni = computed(() => {
  if (props.iptal) return t('irsaliyeler.durumIptal')
  return sonTamamlanan.value?.etiket || props.bosEtiket
})

const ozet = computed(() => {
  if (props.iptal) return t('irsaliyeler.asamaIptal')
  if (!props.adimlar.length) return ''
  return t('irsaliyeler.asamaIlerleme', {
    sira: tamamSayisi.value,
    toplam: props.adimlar.length,
    adim: aktifAdim.value?.etiket || etiketMetni.value
  })
})
</script>

<style scoped>
.asama {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  max-width: 100%;
}
.asama-ray {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
  flex: 0 1 auto;
}
.asama-adim {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
}
.asama-nokta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  flex-shrink: 0;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  background: var(--bg-muted);
  color: var(--text-muted);
  font-size: var(--font-2xs);
  transition:
    background var(--dur-base) var(--ease-standard),
    color var(--dur-base) var(--ease-standard),
    border-color var(--dur-base) var(--ease-standard);
}
.asama-nokta i {
  line-height: 1;
}
/* Tamamlanan adim: yesil dolgu. */
.asama-nokta--tamam {
  background: var(--success-soft);
  border-color: var(--success-border);
  color: var(--success-on-soft);
}
/* Sıradaki adım: vurgu rengi + ince halka; goz once buraya gider. */
.asama-nokta--aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
  box-shadow: 0 0 0 2px var(--accent-soft);
}
.asama-cizgi {
  width: 8px;
  height: 2px;
  flex-shrink: 0;
  border-radius: var(--radius-pill);
  background: var(--border);
  transition: background var(--dur-base) var(--ease-standard);
}
.asama-cizgi--tamam {
  background: var(--success-border);
}
.asama-metin {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  min-width: 0;
}
/* Iptal: akis durdu; noktalar kirmizi tonda, cizgiler notr. */
.asama--iptal .asama-nokta {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-on-soft);
  box-shadow: none;
}
.asama--iptal .asama-cizgi {
  background: var(--danger-border);
}
.asama--iptal .asama-metin {
  color: var(--danger-text);
}
@media (prefers-reduced-motion: reduce) {
  .asama-nokta,
  .asama-cizgi {
    transition: none;
  }
}
</style>
