<template>
  <div class="fgr-container">
    <PageHeader
      :title="t('faturaGecmisRapor.title')"
      icon="pi pi-history"
    />
    <div class="fgr-filtre-cubugu">
      <div class="filtreler">
        <DatePicker
          v-model="baslangic"
          date-format="dd.mm.yy"
          :placeholder="t('faturaGecmisRapor.baslangic')"
          class="tarih-girdi"
        />
        <DatePicker
          v-model="bitis"
          date-format="dd.mm.yy"
          :placeholder="t('faturaGecmisRapor.bitis')"
          class="tarih-girdi"
        />
        <AppSegment
          v-model="tur"
          :options="turSecenekleri"
          :aria-etiketi="t('common.gorunum')"
          @change="filtrele"
        />
        <Dropdown
          v-model="olay"
          :options="olaySecenekleri"
          option-label="label"
          option-value="value"
          size="small"
          class="olay-sec"
          @change="filtrele"
        />
        <!-- REDTEAM/Faz3.3: `p-input-icon-left` PrimeVue 4'te kaldirildi. -->
        <IconField class="arama">
          <InputIcon class="pi pi-search" />
          <InputText
            v-model="arama"
            :placeholder="t('faturaGecmisRapor.arama')"
            @keyup.enter="filtrele"
          />
        </IconField>
        <Button
          icon="pi pi-refresh"
          :aria-label="$t('common.refresh')"
          :loading="yukleniyor"
          @click="filtrele"
        />
        <Button
          icon="pi pi-file-pdf"
          class="p-button-danger"
          :disabled="!kayitlar.length"
          :title="t('faturaGecmisRapor.pdf')"
          @click="pdfIndir"
        />
        <Button
          icon="pi pi-file-excel"
          class="p-button-outlined"
          :disabled="!kayitlar.length"
          :title="t('faturaGecmisRapor.excel')"
          @click="excelIndir"
        />
      </div>
    </div>

    <div class="ozet-grid">
      <div class="ozet-kart">
        <span>{{ t('faturaGecmisRapor.toplam') }}</span>
        <strong>{{ toplamKayit }}</strong>
      </div>
      <div class="ozet-kart">
        <span>{{ t('faturaGecmisRapor.olusturma') }}</span>
        <strong>{{ sayim('OLUSTUR') }}</strong>
      </div>
      <div class="ozet-kart">
        <span>{{ t('faturaGecmisRapor.duzenleme') }}</span>
        <strong>{{ sayim('GUNCELLE') + sayim('DURUM') }}</strong>
      </div>
      <div class="ozet-kart">
        <span>{{ t('faturaGecmisRapor.yazdirma') }}</span>
        <strong>{{ sayim('YAZDIR') }}</strong>
      </div>
    </div>

    <Card class="grafik-kart">
      <template #content>
        <Bar
          :data="olayData"
          :options="barOptions"
        />
      </template>
    </Card>

    <Card class="tablo-kart">
      <template #content>
        <DataTable
          :value="kayitlar"
          :loading="yukleniyor"
          lazy
          :total-records="toplamKayit"
          :rows="sayfaBoyutu"
          :first="sayfa * sayfaBoyutu"
          paginator
          striped-rows
          size="small"
          scrollable
          class="gecmis-tablo"
          @page="sayfaDegisti"
          @row-click="faturaGecmisiAc($event.data)"
        >
          <template #empty>
            <EmptyState />
          </template>
          <Column
            field="tarih"
            :header="t('faturaGecmisRapor.tarih')"
            style="width: 160px"
          >
            <template #body="{ data }">
              {{ formatDateTime(data.tarih) }}
            </template>
          </Column>
          <Column
            field="faturaNumarasi"
            :header="t('faturaGecmisRapor.faturaNo')"
            style="width: 140px"
          />
          <Column
            field="faturaTur"
            :header="t('faturaGecmisRapor.tur')"
            style="width: 90px"
          />
          <Column
            field="cariHesapAd"
            :header="t('faturaGecmisRapor.cari')"
            style="width: 170px"
          >
            <template #body="{ data }">
              {{ data.cariHesapAd || '-' }}
            </template>
          </Column>
          <Column
            field="olay"
            :header="t('faturaGecmisRapor.olay')"
            style="width: 120px"
          >
            <template #body="{ data }">
              <span :class="['olay-badge', data.olay.toLowerCase()]">{{ olayEtiket(data.olay) }}</span>
            </template>
          </Column>
          <Column
            field="kullaniciAdi"
            :header="t('faturaGecmisRapor.kullanici')"
            style="width: 130px"
          >
            <template #body="{ data }">
              {{ data.kullaniciAdi || '-' }}
            </template>
          </Column>
          <Column
            field="yazdirmaFormat"
            :header="t('faturaGecmisRapor.bicim')"
            style="width: 110px"
          >
            <template #body="{ data }">
              {{ data.yazdirmaFormat || '-' }}
            </template>
          </Column>
          <Column
            field="yaziciAdi"
            :header="t('faturaGecmisRapor.yazici')"
            style="width: 150px"
          >
            <template #body="{ data }">
              {{ data.yaziciAdi || '-' }}
            </template>
          </Column>
          <Column
            field="kopyaNo"
            :header="t('faturaGecmisRapor.kopya')"
            style="width: 80px"
          >
            <template #body="{ data }">
              {{ data.kopyaNo || '-' }}
            </template>
          </Column>
          <Column
            field="aciklama"
            :header="t('faturaGecmisRapor.aciklama')"
          />
        </DataTable>
      </template>
    </Card>

    <FaturaGecmisDialog
      v-model:visible="gecmisDialog"
      :fatura="seciliFatura"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { raporAPI } from '../api/index.js'
import { useToast } from 'primevue/usetoast'
import { Bar } from 'vue-chartjs'
import { Chart as ChartJS, Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale } from 'chart.js'
import { formatDateTime } from '../utils/format.js'
import AppSegment from '../components/AppSegment.vue'

ChartJS.register(Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale)

const { t } = useI18n()
const toast = useToast()

const bugun = new Date()
const kayitlar = ref([])
const yukleniyor = ref(false)
// Varsayilan aralik yil basi: gecmis olaylar bos gorunmesin.
const baslangic = ref(new Date(bugun.getFullYear(), 0, 1))
const bitis = ref(bugun)
const tur = ref('TUM')
const olay = ref('TUM')
const arama = ref('')
const sayfa = ref(0)
const sayfaBoyutu = ref(20)
const toplamKayit = ref(0)

// Satıra tıklayınca belgenin tam zaman çizelgesi (durum değişiklikleri, yazdırmalar) açılır.
const gecmisDialog = ref(false)
const seciliFatura = ref(null)
const faturaGecmisiAc = (satir) => {
  if (!satir?.faturaId) return
  seciliFatura.value = { id: satir.faturaId, faturaNumarasi: satir.faturaNumarasi }
  gecmisDialog.value = true
}

const turSecenekleri = computed(() => [
  { label: t('faturaGecmisRapor.tumTur'), value: 'TUM' },
  { label: t('faturaGecmisRapor.satis'), value: 'SATIS' },
  { label: t('faturaGecmisRapor.alis'), value: 'ALIS' }
])
const olaySecenekleri = computed(() => [
  { label: t('faturaGecmisRapor.tumOlay'), value: 'TUM' },
  { label: t('faturaGecmis.olay.olustur'), value: 'OLUSTUR' },
  { label: t('faturaGecmis.olay.guncelle'), value: 'GUNCELLE' },
  { label: t('faturaGecmis.olay.durumDegisikligi'), value: 'DURUM' },
  { label: t('faturaGecmis.olay.sil'), value: 'SIL' },
  { label: t('faturaGecmis.olay.yazdir'), value: 'YAZDIR' }
])

const iso = (d) => {
  if (!d) return null
  const x = new Date(d)
  return `${x.getFullYear()}-${String(x.getMonth() + 1).padStart(2, '0')}-${String(x.getDate()).padStart(2, '0')}`
}

const params = (ekstra = {}) => ({
  baslangic: iso(baslangic.value),
  bitis: iso(bitis.value),
  tur: tur.value === 'TUM' ? undefined : tur.value,
  olay: olay.value === 'TUM' ? undefined : olay.value,
  q: arama.value || undefined,
  ...ekstra
})

const yukle = async (s = sayfa.value, boyut = sayfaBoyutu.value) => {
  yukleniyor.value = true
  try {
    const r = await raporAPI.faturaGecmis(params({ page: s, size: boyut }))
    // Spring Page donusu: { content, totalElements }
    const veri = r.data || {}
    kayitlar.value = veri.content || []
    toplamKayit.value = veri.totalElements ?? kayitlar.value.length
  } catch (err) {
    toast.add({ severity: 'error', summary: t('common.unexpectedError'), detail: err?.response?.data?.message || t('faturaGecmisRapor.hata'), life: 4000 })
  } finally {
    yukleniyor.value = false
  }
}

const sayfaDegisti = (e) => {
  sayfa.value = e.page
  sayfaBoyutu.value = e.rows
  yukle(e.page, e.rows)
}

// Filtre degisince ilk sayfaya don.
const filtrele = () => {
  sayfa.value = 0
  yukle(0, sayfaBoyutu.value)
}

const sayim = (o) => kayitlar.value.filter((k) => k.olay === o).length

const olayEtiket = (o) => t(`faturaGecmis.olay.${({ OLUSTUR: 'olustur', GUNCELLE: 'guncelle', DURUM: 'durumDegisikligi', SIL: 'sil', YAZDIR: 'yazdir' }[o]) || 'diger'}`)

const olayData = computed(() => {
  const etiketler = ['OLUSTUR', 'GUNCELLE', 'DURUM', 'SIL', 'YAZDIR']
  return {
    labels: etiketler.map((e) => olayEtiket(e)),
    datasets: [{
      label: t('faturaGecmisRapor.toplam'),
      data: etiketler.map((e) => sayim(e)),
      backgroundColor: ['#3b82f6', '#f59e0b', '#8b5cf6', '#ef4444', '#10b981']
    }]
  }
})

const barOptions = {
  responsive: true,
  maintainAspectRatio: false,
  animation: { duration: 300 },
  plugins: { legend: { display: false } },
  scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
}

const indir = (blob, ad) => {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = ad
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
}

const pdfIndir = async () => {
  try {
    const r = await raporAPI.faturaGecmisPdf(params())
    indir(new Blob([r.data], { type: 'application/pdf' }), 'fatura-gecmis.pdf')
  } catch {
    toast.add({ severity: 'error', summary: t('common.unexpectedError'), detail: t('faturaGecmisRapor.hata'), life: 4000 })
  }
}

const excelIndir = async () => {
  try {
    const r = await raporAPI.faturaGecmisExcel(params())
    indir(new Blob([r.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }), 'fatura-gecmis.xlsx')
  } catch {
    toast.add({ severity: 'error', summary: t('common.unexpectedError'), detail: t('faturaGecmisRapor.hata'), life: 4000 })
  }
}

onMounted(yukle)
</script>

<style scoped>
.gecmis-tablo :deep(.p-datatable-tbody > tr) {
  cursor: pointer;
}
.gecmis-tablo :deep(.p-datatable-tbody > tr:hover) {
  background: var(--surface-hover, color-mix(in srgb, var(--slate-400) 12%, transparent));
}
.fgr-container {
  padding: 0;
}
.sayfa-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
}
.page-title {
  margin: 0;
  font-size: var(--font-22);
  font-weight: 700;
  color: var(--text-primary);
}
.fgr-filtre-cubugu {
  margin-bottom: 16px;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  background: var(--bg-card);
}
.filtreler {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.tarih-girdi {
  width: 150px;
}
.olay-sec {
  width: 170px;
}
.arama :deep(input) {
  width: 200px;
}
.ozet-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}
.ozet-kart {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 16px;
  border-radius: var(--radius-xl);
  background: var(--bg-card);
  border: 1px solid var(--border);
}
.ozet-kart span {
  font-size: var(--font-r-0780);
  color: var(--text-secondary);
}
.ozet-kart strong {
  font-size: var(--font-r-1400);
  color: var(--text-primary);
}
.grafik-kart {
  margin-bottom: 18px;
}
.grafik-kart :deep(canvas) {
  max-height: 220px;
}
.olay-badge {
  padding: 2px 8px;
  border-radius: var(--radius-lg);
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-secondary);
  background: var(--bg-muted);
}
.olay-badge.olustur {
  background: var(--accent-soft-strong);
  color: var(--accent-text);
}
.olay-badge.guncelle {
  background: var(--warning-soft);
  color: var(--warning-on-soft);
}
.olay-badge.durum {
  background: var(--purple-soft);
  color: var(--purple-on-soft);
}
.olay-badge.sil {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.olay-badge.yazdir {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
</style>
