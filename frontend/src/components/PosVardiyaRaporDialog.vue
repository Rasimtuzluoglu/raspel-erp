<template>
  <AppDialog
    :visible="visible"
    :header="baslik"
    modal
    size="lg"
    @update:visible="$emit('update:visible', $event)"
  >
    <div
      v-if="yukleniyor"
      class="vardiya-rapor-durum"
      role="status"
    >
      {{ t('common.loading') }}
    </div>

    <EmptyState
      v-else-if="hata || !rapor"
      icon="pi pi-file"
      :message="t('posVardiya.raporYuklenemedi')"
    />

    <div
      v-else
      class="vardiya-rapor"
    >
      <section class="vardiya-rapor-bolum">
        <h3 class="vardiya-rapor-baslik">
          {{ t('posVardiya.ozet') }}
        </h3>
        <div class="vardiya-rapor-grid">
          <div class="vardiya-rapor-satir">
            <span>{{ t('posVardiya.kasiyer') }}</span>
            <strong>{{ rapor.kullaniciAd || '—' }}</strong>
          </div>
          <div class="vardiya-rapor-satir">
            <span>{{ t('posVardiya.acilisZamani') }}</span>
            <strong>{{ formatDateTime(rapor.acilisZamani, '—') }}</strong>
          </div>
          <div
            v-if="kapanisVar"
            class="vardiya-rapor-satir"
          >
            <span>{{ t('posVardiya.kapanisZamani') }}</span>
            <strong>{{ formatDateTime(rapor.kapanisZamani, '—') }}</strong>
          </div>
          <div class="vardiya-rapor-satir">
            <span>{{ t('posVardiya.satisAdedi') }}</span>
            <strong>{{ rapor.satisAdedi ?? 0 }}</strong>
          </div>
          <div class="vardiya-rapor-satir">
            <span>{{ t('posVardiya.satisToplam') }}</span>
            <strong>{{ formatCurrency(rapor.satisToplam) }}</strong>
          </div>
          <div
            v-if="rapor.acilisSayim !== null && rapor.acilisSayim !== undefined"
            class="vardiya-rapor-satir"
          >
            <span>{{ t('posVardiya.acilisSayim') }}</span>
            <strong>{{ formatCurrency(rapor.acilisSayim) }}</strong>
          </div>
          <div class="vardiya-rapor-satir">
            <span>{{ t('posVardiya.nakitGiris') }}</span>
            <strong :class="girisSinifi">{{ girisIsaret }}{{ formatCurrency(rapor.nakitGiris) }}</strong>
          </div>
          <div class="vardiya-rapor-satir">
            <span>{{ t('posVardiya.nakitCikis') }}</span>
            <strong :class="cikisSinifi">{{ cikisIsaret }}{{ formatCurrency(rapor.nakitCikis) }}</strong>
          </div>
          <div class="vardiya-rapor-satir vardiya-rapor-vurgu">
            <span>{{ t('posVardiya.beklenenNakit') }}</span>
            <strong>{{ formatCurrency(rapor.beklenenNakit) }}</strong>
          </div>
          <div
            v-if="kapanisVar && rapor.kapanisSayim !== null && rapor.kapanisSayim !== undefined"
            class="vardiya-rapor-satir"
          >
            <span>{{ t('posVardiya.kapanisSayim') }}</span>
            <strong>{{ formatCurrency(rapor.kapanisSayim) }}</strong>
          </div>
          <div
            v-if="kapanisVar && rapor.fark !== null && rapor.fark !== undefined"
            class="vardiya-rapor-satir vardiya-rapor-vurgu"
            :class="farkSinifi"
          >
            <span class="vardiya-fark-etiket">
              {{ t('posVardiya.fark') }}
              <small
                v-if="farkEtiketi"
                class="vardiya-fark-durum"
              >{{ farkEtiketi }}</small>
            </span>
            <strong>{{ formatCurrency(rapor.fark) }}</strong>
          </div>
        </div>
        <p
          v-if="kapanisVar && rapor.farkAciklama"
          class="vardiya-rapor-not"
        >
          <span>{{ t('posVardiya.farkAciklama') }}:</span> {{ rapor.farkAciklama }}
        </p>
        <p
          v-if="rapor.aciklama"
          class="vardiya-rapor-not"
        >
          <span>{{ t('posVardiya.aciklama') }}:</span> {{ rapor.aciklama }}
        </p>
      </section>

      <section
        v-if="kupurSatirlariRapor.length"
        class="vardiya-rapor-bolum"
      >
        <h3 class="vardiya-rapor-baslik">
          {{ t('posVardiya.kupurSayim') }}
        </h3>
        <div class="vardiya-rapor-kupur">
          <div
            class="vardiya-rapor-kupur-baslik"
            aria-hidden="true"
          >
            <span>{{ t('posVardiya.kupur') }}</span>
            <span>{{ t('posVardiya.acilisSayim') }}</span>
            <span>{{ t('posVardiya.kapanisSayim') }}</span>
          </div>
          <div
            v-for="k in kupurSatirlariRapor"
            :key="k.kupur"
            class="vardiya-rapor-kupur-satir"
          >
            <span class="vardiya-rapor-kupur-ad">{{ kupurEtiketi(k.kupur) }}</span>
            <span>{{ k.acilis }}</span>
            <span>{{ kapanisVar ? k.kapanis : '—' }}</span>
          </div>
        </div>
      </section>

      <section class="vardiya-rapor-bolum">
        <h3 class="vardiya-rapor-baslik">
          {{ t('posVardiya.hareketler') }} ({{ hareketler.length }})
        </h3>
        <p
          v-if="!hareketler.length"
          class="vardiya-rapor-bos"
        >
          {{ t('posVardiya.hareketYok') }}
        </p>
        <div
          v-for="h in hareketler"
          :key="h.id"
          class="vardiya-rapor-satir"
        >
          <span class="vardiya-hareket-aciklama">
            {{ h.aciklama || (h.tur === 'GELIR' ? t('posVardiya.gelir') : t('posVardiya.gider')) }}
            <small class="vardiya-hareket-zaman">{{ formatDateTime(h.hareketTarihi || h.olusturmaTarihi, '—') }}</small>
          </span>
          <strong :class="hareketSinifi(h)">
            {{ hareketIsaret(h) }}{{ formatCurrency(h.tutar) }}
          </strong>
        </div>
      </section>
    </div>

    <template #footer>
      <Button
        :label="t('common.close')"
        icon="pi pi-times"
        severity="secondary"
        text
        @click="$emit('update:visible', false)"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { posVardiyaAPI } from '../api/index.js'
import { unwrap } from '../api/utils/unwrap.js'
import AppDialog from './AppDialog.vue'
import EmptyState from './EmptyState.vue'
import { formatCurrency, formatDateTime } from '../utils/format.js'
import { farkDurumu, kupurEtiketi, kupurRaporSatirlari } from '../utils/posKupur.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  /** Vardiya ozeti (en az id) ya da hazir raporun kendisi. */
  vardiya: { type: Object, default: null },
  /** 'X' | 'Z' */
  tur: {
    type: String,
    default: 'Z',
    validator: (v) => ['X', 'Z'].includes(v)
  },
  /** Panel tarafindan onceden cekilmis rapor (tekrar istek atilmaz). */
  hazirRapor: { type: Object, default: null }
})

defineEmits(['update:visible'])

const { t } = useI18n()

const rapor = ref(null)
const yukleniyor = ref(false)
const hata = ref(false)

const baslik = computed(() => {
  const ad = props.tur === 'Z' ? t('posVardiya.zRaporu') : t('posVardiya.xRaporu')
  const kasaAd = rapor.value?.kasaAd || props.vardiya?.kasaAd || ''
  return kasaAd ? `${ad} — ${kasaAd}` : ad
})

const kapanisVar = computed(() => {
  const r = rapor.value
  if (!r) return false
  return r.durum === 'KAPALI' || r.kapanisZamani !== null && r.kapanisZamani !== undefined
})

const hareketler = computed(() => (Array.isArray(rapor.value?.hareketler) ? rapor.value.hareketler : []))

const kupurSatirlariRapor = computed(() => {
  const r = rapor.value
  if (!r) return []
  return kupurRaporSatirlari(r.acilisKupurler, kapanisVar.value ? r.kapanisKupurler : null)
})

const farkDurum = computed(() => farkDurumu(rapor.value?.fark))

const farkSinifi = computed(() => ({
  'vardiya-fark--sifir': farkDurum.value === 'sifir',
  'vardiya-fark--eksik': farkDurum.value === 'eksik',
  'vardiya-fark--fazla': farkDurum.value === 'fazla'
}))

const farkEtiketi = computed(() => {
  if (farkDurum.value === 'sifir') return t('posVardiya.farkYok')
  if (farkDurum.value === 'eksik') return t('posVardiya.farkEksik')
  if (farkDurum.value === 'fazla') return t('posVardiya.farkFazla')
  return ''
})

// Yon isareti (+/-) ve pozitif/negatif renk yalnizca tutar > 0 iken uygulanir;
// sifir hareketler notr gorunur ("+0,00 ₺" / "-0,00 ₺" gibi gurultu olmaz).
const pozitifMi = (deger) => Number(deger) > 0

const girisIsaret = computed(() => (pozitifMi(rapor.value?.nakitGiris) ? '+' : ''))
const girisSinifi = computed(() => (pozitifMi(rapor.value?.nakitGiris) ? 'vardiya-pozitif' : null))
const cikisIsaret = computed(() => (pozitifMi(rapor.value?.nakitCikis) ? '-' : ''))
const cikisSinifi = computed(() => (pozitifMi(rapor.value?.nakitCikis) ? 'vardiya-negatif' : null))

const hareketIsaret = (h) => {
  if (!pozitifMi(h?.tutar)) return ''
  return h?.tur === 'GELIR' ? '+' : '-'
}

const hareketSinifi = (h) => {
  if (!pozitifMi(h?.tutar)) return null
  return h?.tur === 'GELIR' ? 'vardiya-pozitif' : 'vardiya-negatif'
}

watch(
  () => props.visible,
  async (acik) => {
    if (!acik) return
    hata.value = false
    if (props.hazirRapor) {
      rapor.value = props.hazirRapor
      yukleniyor.value = false
      return
    }
    rapor.value = null
    const id = props.vardiya?.id
    if (!id) {
      hata.value = true
      return
    }
    yukleniyor.value = true
    try {
      const r = props.tur === 'Z' ? await posVardiyaAPI.zRaporu(id) : await posVardiyaAPI.xRaporu(id)
      const veri = unwrap(r, null)
      rapor.value = veri
      hata.value = !veri
    } catch {
      rapor.value = null
      hata.value = true
    } finally {
      yukleniyor.value = false
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.vardiya-rapor {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.vardiya-rapor-durum {
  padding: var(--space-8) 0;
  text-align: center;
  font-size: var(--font-lg);
  color: var(--text-muted);
}

.vardiya-rapor-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.vardiya-rapor-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: 700;
  color: var(--text-primary);
}

.vardiya-rapor-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 var(--space-6);
}

.vardiya-rapor-satir {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: var(--space-3);
  padding-block: var(--space-3);
  border-bottom: 1px solid var(--border);
  font-size: var(--font-lg);
}

.vardiya-rapor-satir > span {
  color: var(--text-secondary);
  min-width: 0;
}

.vardiya-rapor-satir > strong {
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.vardiya-rapor-vurgu > strong {
  font-size: var(--font-xl);
}

.vardiya-fark-etiket {
  display: inline-flex;
  align-items: baseline;
  gap: var(--space-2);
}

.vardiya-fark-durum {
  font-size: var(--font-sm);
  font-weight: 600;
  color: inherit;
}

.vardiya-fark--sifir > span,
.vardiya-fark--sifir > strong {
  color: var(--success-on-soft);
}

.vardiya-fark--eksik > span,
.vardiya-fark--eksik > strong {
  color: var(--danger-on-soft);
}

.vardiya-fark--fazla > span,
.vardiya-fark--fazla > strong {
  color: var(--warning-on-soft);
}

.vardiya-pozitif {
  color: var(--success-text);
}

.vardiya-negatif {
  color: var(--danger-text);
}

.vardiya-rapor-not {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
}

.vardiya-rapor-not span {
  font-weight: 600;
  color: var(--text-primary);
}

.vardiya-rapor-kupur {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}

.vardiya-rapor-kupur-baslik,
.vardiya-rapor-kupur-satir {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(4rem, auto) minmax(4rem, auto);
  align-items: center;
  column-gap: var(--space-4);
  font-variant-numeric: tabular-nums;
}

.vardiya-rapor-kupur-baslik {
  font-size: var(--font-xs);
  color: var(--text-muted);
  padding-bottom: var(--space-2);
  border-bottom: 1px solid var(--border);
}

.vardiya-rapor-kupur-baslik span:not(:first-child),
.vardiya-rapor-kupur-satir span:not(:first-child) {
  text-align: right;
}

.vardiya-rapor-kupur-satir {
  padding-block: var(--space-2);
  font-size: var(--font-md);
  color: var(--text-secondary);
}

.vardiya-rapor-kupur-ad {
  font-weight: 600;
  color: var(--text-primary);
}

.vardiya-rapor-bos {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-muted);
}

.vardiya-hareket-aciklama {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.vardiya-hareket-zaman {
  font-size: var(--font-xs);
  color: var(--text-muted);
}

@media (max-width: 640px) {
  .vardiya-rapor-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
