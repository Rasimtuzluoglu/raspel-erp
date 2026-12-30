<template>
  <section
    class="mm-rapor"
    aria-labelledby="mm-rapor-baslik"
    data-test="masraf-merkezi-raporu"
  >
    <div class="mm-rapor-ust">
      <h2
        id="mm-rapor-baslik"
        class="mm-rapor-baslik"
      >
        <i
          class="pi pi-chart-pie"
          aria-hidden="true"
        />
        {{ t('masraflar.raporBaslik') }}
      </h2>

      <div class="mm-rapor-filtre">
        <div class="field">
          <label for="mm-rapor-baslangic-girdi">{{ t('masraflar.raporBaslangic') }}</label>
          <DatePicker
            v-model="baslangic"
            input-id="mm-rapor-baslangic-girdi"
            date-format="dd.mm.yy"
            class="mm-rapor-tarih"
            data-test="mm-rapor-baslangic"
          />
        </div>
        <div class="field">
          <label for="mm-rapor-bitis-girdi">{{ t('masraflar.raporBitis') }}</label>
          <DatePicker
            v-model="bitis"
            input-id="mm-rapor-bitis-girdi"
            date-format="dd.mm.yy"
            class="mm-rapor-tarih"
            data-test="mm-rapor-bitis"
          />
        </div>
        <Button
          :label="t('masraflar.raporla')"
          icon="pi pi-search"
          :loading="yukleniyor"
          class="mm-rapor-buton"
          data-test="mm-rapor-getir"
          @click="yukle"
        />
      </div>
    </div>

    <Message
      v-if="tarihHatasi"
      severity="warn"
      :closable="false"
      :text="t('masraflar.raporTarihHatasi')"
      data-test="mm-rapor-tarih-uyari"
    />

    <ListeDurumu
      :yukleniyor="yukleniyor && !rapor"
      :hata="hata"
      :bos="!yukleniyor && !hata && !!rapor && satirlar.length === 0"
      :bos-mesaj="t('masraflar.raporBos')"
      ikon="pi pi-chart-pie"
      :yeniden-dene="yukle"
    />

    <template v-if="rapor && satirlar.length">
      <div class="mm-rapor-kpi">
        <KpiKart
          :baslik="t('masraflar.raporToplamAdet')"
          :deger="toplamAdet"
          ikon="pi pi-hashtag"
          :para-birimi="false"
          ton="bilgi"
        />
        <KpiKart
          :baslik="t('masraflar.raporToplamTutar')"
          :deger="toplamTutar"
          ikon="pi pi-wallet"
          ton="vurgu"
        />
        <KpiKart
          :baslik="t('masraflar.raporToplamMatrah')"
          :deger="toplamMatrah"
          ikon="pi pi-calculator"
          ton="uyari"
        />
        <KpiKart
          :baslik="t('masraflar.raporToplamKdv')"
          :deger="toplamKdv"
          ikon="pi pi-percentage"
          ton="notr"
        />
      </div>

      <div
        class="mm-rapor-kaydir"
        tabindex="0"
        :aria-label="t('masraflar.raporBaslik')"
      >
        <table
          class="mm-rapor-tablo"
          data-test="mm-rapor-tablo"
        >
          <caption class="sr-only">
            {{ t('masraflar.raporBaslik') }}
          </caption>
          <thead>
            <tr>
              <th scope="col">
                {{ t('masraflar.masrafMerkezi') }}
              </th>
              <th
                scope="col"
                class="sayisal"
              >
                {{ t('masraflar.raporAdet') }}
              </th>
              <th
                scope="col"
                class="sayisal"
              >
                {{ t('masraflar.raporMatrah') }}
              </th>
              <th
                scope="col"
                class="sayisal"
              >
                {{ t('masraflar.raporKdv') }}
              </th>
              <th
                scope="col"
                class="sayisal"
              >
                {{ t('masraflar.raporToplam') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="(s, i) in satirlar"
              :key="s.masrafMerkezi || i"
            >
              <td>{{ merkezAdi(s.masrafMerkezi) }}</td>
              <td class="sayisal">
                {{ formatSayi(s.adet ?? 0, { maximumFractionDigits: 0 }) }}
              </td>
              <td class="sayisal">
                {{ formatCurrency(s.matrah) }}
              </td>
              <td class="sayisal">
                {{ formatCurrency(s.kdvTutar) }}
              </td>
              <td class="sayisal">
                <strong>{{ formatCurrency(s.tutar) }}</strong>
              </td>
            </tr>
          </tbody>
          <tfoot>
            <tr>
              <th scope="row">
                {{ t('masraflar.raporToplam') }}
              </th>
              <td class="sayisal">
                {{ formatSayi(toplamAdet, { maximumFractionDigits: 0 }) }}
              </td>
              <td class="sayisal">
                {{ formatCurrency(toplamMatrah) }}
              </td>
              <td class="sayisal">
                {{ formatCurrency(toplamKdv) }}
              </td>
              <td class="sayisal">
                <strong>{{ formatCurrency(toplamTutar) }}</strong>
              </td>
            </tr>
          </tfoot>
        </table>
      </div>
    </template>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { masrafAPI } from '../api/index.js'
import KpiKart from './KpiKart.vue'
import ListeDurumu from './ListeDurumu.vue'
import { formatCurrency, formatSayi, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()

const bugun = new Date()
const baslangic = ref(new Date(bugun.getFullYear(), 0, 1))
const bitis = ref(bugun)
const rapor = ref(null)
const yukleniyor = ref(false)
const hata = ref('')

const satirlar = computed(() => rapor.value?.satirlar || [])

const tarihHatasi = computed(() => {
  if (!baslangic.value || !bitis.value) return false
  const b1 = new Date(baslangic.value).setHours(0, 0, 0, 0)
  const b2 = new Date(bitis.value).setHours(0, 0, 0, 0)
  return b1 > b2
})

const satirToplam = (alan) =>
  satirlar.value.reduce((toplam, s) => toplam + Number(s?.[alan] || 0), 0)

const toplamAdet = computed(() => rapor.value?.toplamAdet ?? satirToplam('adet'))
const toplamTutar = computed(() => rapor.value?.toplamTutar ?? satirToplam('tutar'))
const toplamMatrah = computed(() => rapor.value?.toplamMatrah ?? satirToplam('matrah'))
const toplamKdv = computed(() => rapor.value?.toplamKdv ?? satirToplam('kdvTutar'))

// Backend atanmamis masraflar icin "ATANMAMIS" gonderir; kullaniciya cevirisi gosterilir.
const merkezAdi = (deger) => {
  const ad = String(deger || '').trim()
  if (!ad || ad.toUpperCase() === 'ATANMAMIS') return t('masraflar.atanmamis')
  return ad
}

const yukle = async () => {
  if (tarihHatasi.value) return
  yukleniyor.value = true
  hata.value = ''
  try {
    const r = await masrafAPI.masrafMerkeziRaporu({
      baslangic: getLocalDateString(baslangic.value),
      bitis: getLocalDateString(bitis.value)
    })
    rapor.value = r?.data || { baslangic: null, bitis: null, satirlar: [] }
  } catch (err) {
    hata.value = err?.response?.data?.message || t('masraflar.raporHata')
    rapor.value = null
  } finally {
    yukleniyor.value = false
  }
}

onMounted(yukle)
</script>

<style scoped>
.mm-rapor {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  margin-top: var(--space-6);
  padding: var(--space-5);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}
.mm-rapor-ust {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
}
.mm-rapor-baslik {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  letter-spacing: -0.02em;
}
.mm-rapor-baslik i {
  color: var(--accent-text);
}
.mm-rapor-filtre {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-3);
}
.field {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.field label {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.mm-rapor-tarih {
  min-width: 160px;
}
.mm-rapor-kpi {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: var(--space-5);
}
.mm-rapor-kaydir {
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}
.mm-rapor-kaydir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.mm-rapor-tablo {
  width: 100%;
  min-width: 560px;
  border-collapse: collapse;
  font-size: var(--font-md);
  color: var(--text-primary);
}
.mm-rapor-tablo th,
.mm-rapor-tablo td {
  padding: var(--space-3) var(--space-4);
  text-align: left;
  border-bottom: 1px solid var(--border);
}
.mm-rapor-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  text-transform: uppercase;
  letter-spacing: 0.03em;
  color: var(--text-muted);
  background: var(--bg-muted);
}
.mm-rapor-tablo tbody tr:last-child td {
  border-bottom: none;
}
.mm-rapor-tablo tfoot th,
.mm-rapor-tablo tfoot td {
  border-top: 1px solid var(--border-strong);
  border-bottom: none;
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  background: var(--bg-muted);
}
.mm-rapor-tablo .sayisal {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
@media (max-width: 640px) {
  .mm-rapor {
    padding: var(--space-4);
  }
  .mm-rapor-filtre {
    width: 100%;
  }
  .field {
    flex: 1 1 140px;
  }
  .mm-rapor-tarih {
    width: 100%;
    min-width: 0;
  }
}
</style>
