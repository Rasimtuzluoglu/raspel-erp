<template>
  <AppDialog
    :visible="visible"
    :header="t('degisimKredi.baslik')"
    modal
    size="lg"
    :breakpoints="{ '640px': '96vw' }"
    @update:visible="kapatIstegi"
  >
    <div
      v-if="cariHesapAd"
      class="dk-musteri"
    >
      <i
        class="pi pi-user"
        aria-hidden="true"
      /> {{ cariHesapAd }}
    </div>

    <div
      v-if="hata"
      class="dk-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      /> {{ hata }}
    </div>
    <div
      v-else-if="yukleniyor && !krediler"
      class="dk-bos"
      role="status"
    >
      {{ t('degisimKredi.yukleniyor') }}
    </div>
    <template v-else>
      <div
        v-if="ozet"
        class="dk-ozet"
      >
        <div class="dk-kpi vurgu">
          <span>{{ t('degisimKredi.acikKalan') }}</span>
          <strong data-test="dk-acik-kalan">{{ formatCurrency(ozet.acikKalan) }}</strong>
        </div>
        <div class="dk-kpi">
          <span>{{ t('degisimKredi.toplamTutar') }}</span>
          <strong>{{ formatCurrency(ozet.toplamTutar) }}</strong>
        </div>
        <div class="dk-kpi">
          <span>{{ t('degisimKredi.kullanilan') }}</span>
          <strong class="kullanilan">{{ formatCurrency(ozet.kullanilan) }}</strong>
        </div>
        <div class="dk-kpi">
          <span>{{ t('degisimKredi.kayitSayisi') }}</span>
          <strong>{{ krediler?.length || 0 }}</strong>
        </div>
      </div>

      <div
        v-if="!krediler || krediler.length === 0"
        class="dk-bos"
      >
        <i
          class="pi pi-credit-card"
          aria-hidden="true"
        /> {{ t('degisimKredi.bos') }}
      </div>
      <div
        v-else
        class="dk-tablo-kapsam"
      >
        <table class="dk-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('degisimKredi.tarih') }}
              </th>
              <th
                scope="col"
                class="sayi"
              >
                {{ t('degisimKredi.tutar') }}
              </th>
              <th
                scope="col"
                class="sayi"
              >
                {{ t('degisimKredi.kullanilan') }}
              </th>
              <th
                scope="col"
                class="sayi"
              >
                {{ t('degisimKredi.kalan') }}
              </th>
              <th scope="col">
                {{ t('degisimKredi.durum') }}
              </th>
              <th scope="col">
                {{ t('degisimKredi.kaynakIade') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="k in krediler"
              :key="k.id"
            >
              <td>{{ formatTarihSaat(k.olusturmaTarihi, '-') }}</td>
              <td class="sayi">
                {{ formatCurrency(k.tutar) }}
              </td>
              <td class="sayi">
                {{ formatCurrency(k.kullanilanTutar) }}
              </td>
              <td
                class="sayi"
                :class="{ 'kalan-pozitif': Number(k.kalanTutar) > 0 }"
              >
                {{ formatCurrency(k.kalanTutar) }}
              </td>
              <td>
                <span
                  class="dk-durum"
                  :class="durumSinifi(k.durum)"
                >{{ durumEtiketi(k.durum) }}</span>
              </td>
              <td>
                <span v-if="k.iadeId">#{{ k.iadeId }}</span>
                <span v-else>-</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import { degisimKrediAPI } from '../api/index.js'
import { formatCurrency, formatTarihSaat } from '../utils/format.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  cariHesapId: { type: [Number, String, null], default: null },
  cariHesapAd: { type: String, default: '' }
})
const emit = defineEmits(['update:visible'])
const { t } = useI18n()

const krediler = ref(null)
const yukleniyor = ref(false)
const hata = ref('')

const nz = (v) => Number(v) || 0

const ozet = computed(() => {
  if (!krediler.value) return null
  return krediler.value.reduce(
    (acc, k) => {
      const kalan = nz(k.kalanTutar)
      acc.toplamTutar += nz(k.tutar)
      acc.kullanilan += nz(k.kullanilanTutar)
      if (k.durum === 'ACIK') acc.acikKalan += kalan
      return acc
    },
    { acikKalan: 0, toplamTutar: 0, kullanilan: 0 }
  )
})

const durumEtiketi = (durum) => {
  const anahtar = {
    ACIK: 'degisimKredi.durumAcik',
    KAPALI: 'degisimKredi.durumKapali',
    IPTAL: 'degisimKredi.durumIptal'
  }[durum]
  return anahtar ? t(anahtar) : (durum || '-')
}
const durumSinifi = (durum) => {
  if (durum === 'ACIK') return 'durum-acik'
  if (durum === 'IPTAL') return 'durum-iptal'
  return 'durum-kapali'
}

const yukle = async () => {
  if (props.cariHesapId == null) return
  yukleniyor.value = true
  hata.value = ''
  try {
    const r = await degisimKrediAPI.liste(props.cariHesapId)
    krediler.value = Array.isArray(r.data) ? r.data : []
  } catch {
    hata.value = t('degisimKredi.yuklemeHatasi')
  } finally {
    yukleniyor.value = false
  }
}

const kapatIstegi = (deger) => emit('update:visible', deger)

watch(
  () => [props.visible, props.cariHesapId],
  ([acik, id]) => {
    if (acik && id != null) {
      krediler.value = null
      yukle()
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.dk-musteri {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-bottom: var(--space-3);
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
}
.dk-ozet {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr));
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}
.dk-kpi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.dk-kpi span {
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
.dk-kpi strong {
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-variant-numeric: tabular-nums;
}
.dk-kpi.vurgu strong {
  color: var(--accent-text);
}
.dk-kpi strong.kullanilan {
  color: var(--danger);
}
.dk-bos,
.dk-hata {
  padding: var(--space-4);
  text-align: center;
  color: var(--text-secondary);
}
.dk-hata {
  color: var(--danger);
}
.dk-tablo-kapsam {
  overflow-x: auto;
}
.dk-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.dk-tablo th,
.dk-tablo td {
  padding: var(--space-2);
  border-bottom: 1px solid var(--border);
  text-align: left;
  color: var(--text-primary);
}
.dk-tablo th {
  color: var(--text-secondary);
  font-weight: var(--weight-medium);
}
.dk-tablo .sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.dk-tablo .kalan-pozitif {
  color: var(--success);
  font-weight: var(--weight-semibold);
}
.dk-durum {
  display: inline-block;
  padding: var(--space-1) var(--space-2);
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.durum-acik {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.durum-kapali {
  background: var(--info-soft);
  color: var(--info-on-soft);
}
.durum-iptal {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
</style>
