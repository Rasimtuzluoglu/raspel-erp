<template>
  <div class="vergi-container">
    <PageHeader
      :title="t('vergiRaporlari.title')"
      icon="pi pi-file-check"
    >
      <template #actions>
        <IlkZiyaretIpuclari
          anahtar="vergi-raporlari"
          :baslik="t('vergiRaporlari.ipucuBaslik')"
          :metin="t('vergiRaporlari.ipucuMetin')"
        />
      </template>
    </PageHeader>

    <div class="donem-secim">
      <label for="vergi-donem">{{ t('vergiRaporlari.donemAy') }}</label>
      <input
        id="vergi-donem"
        v-model="donem"
        type="month"
        class="p-inputtext donem-input"
      >
      <Button
        icon="pi pi-search"
        :label="t('vergiRaporlari.getir')"
        @click="yukle"
      />
    </div>

    <div
      v-if="kdvBeyanname"
      class="vergi-seksiyon"
    >
      <h2 class="seksiyon-baslik">
        <i class="pi pi-file-edit" /> {{ t('vergiRaporlari.kdvBeyannamesi') }} — {{ kdvBeyanname.donem }}
        <Button
          icon="pi pi-file-excel"
          :label="t('vergiRaporlari.excelIndir')"
          class="p-button-sm p-button-outlined seksiyon-excel"
          @click="excelIndir('kdv')"
        />
      </h2>
      <div class="kdv-ozet">
        <div class="ozet-kutu">
          <span>{{ t('vergiRaporlari.hesaplananKdv') }}</span><strong><span class="gizli-veri">{{ formatCurrency(kdvBeyanname.toplamHesaplananKdv) }}</span></strong>
        </div>
        <div class="ozet-kutu">
          <span>{{ t('vergiRaporlari.indirilecekKdv') }}</span><strong><span class="gizli-veri">{{ formatCurrency(kdvBeyanname.toplamIndirilecekKdv) }}</span></strong>
        </div>
        <div
          class="ozet-kutu"
          :class="kdvBeyanname.odenecekKdv > 0 ? 'odenecek' : 'devreden'"
        >
          <span>{{ kdvBeyanname.odenecekKdv > 0 ? t('vergiRaporlari.odenecekKdv') : t('vergiRaporlari.devredenKdv') }}</span>
          <strong><span class="gizli-veri">{{ formatCurrency(kdvBeyanname.odenecekKdv > 0 ? kdvBeyanname.odenecekKdv : kdvBeyanname.devredenKdv) }}</span></strong>
        </div>
      </div>

      <div class="kdv-tablolar">
        <div class="kdv-tablo">
          <h3>{{ t('vergiRaporlari.tablo12') }}</h3>
          <DataTable
            :value="kdvBeyanname.satislar"
            striped-rows
          >
            <template #empty>
              <EmptyState />
            </template>
            <Column
              field="kdvOrani"
              :header="$t('vergiRaporlari.kdvOrani')"
            >
              <template #body="{ data }">
                %{{ data.kdvOrani }}
              </template>
            </Column>
            <Column
              field="matrah"
              :header="t('vergiRaporlari.matrah')"
            >
              <template #body="{ data }">
                <span class="gizli-veri">{{ formatCurrency(data.matrah) }}</span>
              </template>
            </Column>
            <Column
              field="kdv"
              :header="t('vergiRaporlari.kdv')"
            >
              <template #body="{ data }">
                <span class="gizli-veri">{{ formatCurrency(data.kdv) }}</span>
              </template>
            </Column>
          </DataTable>
        </div>
        <div class="kdv-tablo">
          <h3>{{ t('vergiRaporlari.tablo1920') }}</h3>
          <DataTable
            :value="kdvBeyanname.alislar"
            striped-rows
          >
            <template #empty>
              <EmptyState />
            </template>
            <Column
              field="kdvOrani"
              :header="$t('vergiRaporlari.kdvOrani')"
            >
              <template #body="{ data }">
                %{{ data.kdvOrani }}
              </template>
            </Column>
            <Column
              field="matrah"
              :header="t('vergiRaporlari.matrah')"
            >
              <template #body="{ data }">
                <span class="gizli-veri">{{ formatCurrency(data.matrah) }}</span>
              </template>
            </Column>
            <Column
              field="kdv"
              :header="t('vergiRaporlari.kdv')"
            >
              <template #body="{ data }">
                <span class="gizli-veri">{{ formatCurrency(data.kdv) }}</span>
              </template>
            </Column>
          </DataTable>
        </div>
      </div>
    </div>

    <div
      v-if="bsRapor || baRapor"
      class="vergi-seksiyon"
    >
      <h2 class="seksiyon-baslik">
        <i class="pi pi-chart-bar" /> {{ t('vergiRaporlari.baBsForm') }} ({{ t('vergiRaporlari.esik') }}: <span class="gizli-veri">{{ formatCurrency(bsRapor?.esik || baRapor?.esik) }}</span>)
        <Button
          icon="pi pi-file-excel"
          :label="t('vergiRaporlari.excelIndir')"
          class="p-button-sm p-button-outlined seksiyon-excel"
          @click="excelIndir('babs')"
        />
      </h2>
      <div class="ba-bs-secim">
        <AppSegment
          v-model="aktifBs"
          :options="[
            { label: t('vergiRaporlari.bsSatis'), value: true },
            { label: t('vergiRaporlari.baAlis'), value: false }
          ]"
          boyut="md"
          allow-empty
          :aria-etiketi="t('vergiRaporlari.baBsForm')"
        />
      </div>
      <DataTable
        :value="aktifBs ? bsRapor?.kayitlar || [] : baRapor?.kayitlar || []"
        striped-rows
      >
        <Column
          field="faturaNo"
          :header="t('vergiRaporlari.faturaNo')"
        />
        <Column
          field="tarih"
          :header="t('common.date')"
        >
          <template #body="{ data }">
            {{ formatDate(data.tarih) }}
          </template>
        </Column>
        <Column
          field="cariAd"
          :header="t('vergiRaporlari.cari')"
        />
        <Column
          field="cariVkn"
          :header="t('vergiRaporlari.vknTckn')"
        />
        <Column
          field="matrah"
          :header="t('vergiRaporlari.matrah')"
        >
          <template #body="{ data }">
            <span class="gizli-veri">{{ formatCurrency(data.matrah) }}</span>
          </template>
        </Column>
        <Column
          field="kdv"
          :header="t('vergiRaporlari.kdv')"
        >
          <template #body="{ data }">
            <span class="gizli-veri">{{ formatCurrency(data.kdv) }}</span>
          </template>
        </Column>
        <Column
          field="tutar"
          :header="t('common.amount')"
        >
          <template #body="{ data }">
            <strong><span class="gizli-veri">{{ formatCurrency(data.tutar) }}</span></strong>
          </template>
        </Column>
      </DataTable>
      <div
        v-if="aktifBs ? bsRapor?.kayitlar?.length : baRapor?.kayitlar?.length"
        class="ba-bs-toplam"
      >
        {{ t('vergiRaporlari.toplamTutar') }} <strong><span class="gizli-veri">{{ formatCurrency(aktifBs ? bsRapor?.toplamTutar : baRapor?.toplamTutar) }}</span></strong>
      </div>
      <EmptyState
        v-if="!(aktifBs ? bsRapor?.kayitlar?.length : baRapor?.kayitlar?.length)"
        :message="t('vergiRaporlari.esikUstuKayitYok')"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { raporAPI, excelAPI } from '../api/index.js'
import IlkZiyaretIpuclari from '../components/IlkZiyaretIpuclari.vue'
import AppSegment from '../components/AppSegment.vue'
import { formatCurrency } from '../utils/format.js'
import { useI18n } from 'vue-i18n'

const toastBildirim = useToastBildirim()
const { t } = useI18n()

const _bugun = new Date()
const donem = ref(`${_bugun.getFullYear()}-${String(_bugun.getMonth() + 1).padStart(2, '0')}`)
const kdvBeyanname = ref(null)
const bsRapor = ref(null)
const baRapor = ref(null)
const aktifBs = ref(true)

import { formatTarih as formatDate } from '../utils/format.js'

const yukle = async () => {
  if (!/^\d{4}-\d{2}$/.test(donem.value)) {
    toastBildirim.uyari(t('vergiRaporlari.donemFormatUyari'))
    return
  }
  // Üç rapor bağımsız yüklenir; biri hata verse bile diğerleri gösterilir.
  const [kdv, bs, ba] = await Promise.allSettled([
    raporAPI.kdvBeyanname(donem.value),
    raporAPI.baBs({ donem: donem.value, tur: 'BS' }),
    raporAPI.baBs({ donem: donem.value, tur: 'BA' })
  ])
  kdvBeyanname.value = kdv.status === 'fulfilled' ? kdv.value.data : null
  bsRapor.value = bs.status === 'fulfilled' ? bs.value.data : null
  baRapor.value = ba.status === 'fulfilled' ? ba.value.data : null
  const hata = [kdv, bs, ba].find((r) => r.status === 'rejected')
  if (hata) {
    toastBildirim.hata(hata.reason?.response?.data?.message || t('vergiRaporlari.hataRapor'))
  }
}

onMounted(yukle)

// KDV beyannamesi ve BA/BS formunu Excel (.xlsx) olarak indirir.
const excelIndir = async (tip) => {
  try {
    const res = tip === 'kdv'
      ? await excelAPI.kdvBeyannameExcel(donem.value)
      : await excelAPI.baBsExcel({ donem: donem.value, tur: aktifBs.value ? 'BS' : 'BA' })
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const link = document.createElement('a')
    link.href = url
    link.download = tip === 'kdv'
      ? `KDV-Beyanname-${donem.value}.xlsx`
      : `BA-BS-${aktifBs.value ? 'BS' : 'BA'}-${donem.value}.xlsx`
    link.click()
    window.URL.revokeObjectURL(url)
  } catch {
    toastBildirim.hata(t('vergiRaporlari.excelHata'))
  }
}
</script>

<style scoped>
.vergi-container {
  padding: 0;
}
.sayfa-baslik {
  margin-bottom: 20px;
}
.donem-secim {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}
.donem-secim label {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 6px;
  display: block;
}
.donem-input {
  width: 140px;
}
.vergi-seksiyon {
  margin-bottom: 28px;
}
.seksiyon-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-18);
  margin-bottom: 16px;
  color: var(--text-primary);
}
.seksiyon-excel {
  margin-left: auto;
}
.seksiyon-baslik i {
  color: var(--accent-text);
}
.kdv-ozet {
  display: flex;
  gap: 14px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}
.ozet-kutu {
  flex: 1;
  min-width: min(180px, 100%);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.ozet-kutu span {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-weight: 600;
  text-transform: uppercase;
}
.ozet-kutu strong {
  font-size: var(--font-2xl);
}
.ozet-kutu.odenecek strong {
  color: var(--red-500);
}
.ozet-kutu.devreden strong {
  color: var(--emerald-500);
}
.kdv-tablolar {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}
.kdv-tablo h3 {
  font-size: var(--font-lg);
  color: var(--text-secondary);
  margin: 0 0 10px;
}
.ba-bs-secim {
  margin-bottom: 12px;
}
.ba-bs-toplam {
  margin-top: 12px;
  padding: 10px 14px;
  background: color-mix(in srgb, var(--blue-500) 8%, transparent);
  border-radius: var(--radius-md);
  font-size: var(--font-md);
}
@media (max-width: 900px) {
  .kdv-tablolar {
    grid-template-columns: 1fr;
  }
}
</style>
