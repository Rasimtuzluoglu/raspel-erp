<template>
  <div class="yonetici-kokpiti-sayfasi">
    <!-- Üst Başlık ve Filtreleme -->
    <div class="kokpit-header-card">
      <div class="kokpit-header-content">
        <div>
          <h1 class="page-title">
            <i class="pi pi-bolt text-amber-400 mr-2" />
            {{ t('yoneticiKokpiti.title') }}
          </h1>
          <p class="page-subtitle">
            {{ t('yoneticiKokpiti.subtitle') }}
          </p>
        </div>

        <div class="filter-controls">
          <Dropdown
            v-model="seciliAy"
            :options="aySecenekleri"
            option-label="ad"
            option-value="deger"
            class="filter-dropdown ay-select"
            @change="verileriYukle"
          />
          <Dropdown
            v-model="seciliYil"
            :options="yilSecenekleri"
            class="filter-dropdown yil-select"
            @change="verileriYukle"
          />
          <Button
            :label="t('yoneticiKokpiti.hedefBelirle')"
            icon="pi pi-bullseye"
            class="p-button-warning p-button-sm font-semibold"
            @click="hedefModalAc"
          />
          <Button
            :label="t('yoneticiKokpiti.raporAl')"
            icon="pi pi-print"
            class="p-button-outlined p-button-sm"
            @click="raporYazdir"
          />
          <Button
            icon="pi pi-refresh"
            :aria-label="$t('common.refresh')"
            class="p-button-outlined p-button-sm"
            :loading="yukleniyor"
            @click="verileriYukle"
          />
        </div>
      </div>
    </div>

    <!-- AI FİNANSAL ZEKA & İÇGÖRÜ KARTI (tek kart: yerel analiz + AI Yönetici Özeti) -->
    <div class="ai-insight-box">
      <div class="ai-insight-ust">
        <div class="ai-insight-ic">
          <div class="ai-insight-icon">
            <i class="pi pi-sparkles ai-insight-icon-i" />
          </div>
          <div>
            <div class="ai-insight-baslik">
              <h2 class="ai-insight-title">
                {{ t('yoneticiKokpiti.aiBaslik') }}
              </h2>
              <span class="ai-insight-rozet">{{ t('yoneticiKokpiti.aiRozet') }}</span>
            </div>
            <p class="ai-insight-yorum">
              {{ aiYorum }}
            </p>
          </div>
        </div>
        <Button
          icon="pi pi-sync"
          class="p-button-rounded p-button-text ai-insight-btn p-button-sm flex-shrink-0"
          :title="t('yoneticiKokpiti.yenidenDegerlendir')"
          @click="aiYorumOlustur"
        />
      </div>

      <div class="ai-insight-ayrac" />

      <!-- Dashboard'dan taşındı (eskiden anasayfada ayrı karttı). -->
      <AiOzetKarti />
    </div>

    <!-- 1. TEMEL 4 FİNANSAL KPI KARTI -->
    <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 mb-5">
      <!-- Ciro & Hedef -->
      <div class="kpi-card">
        <div class="kpi-card-header">
          <span class="kpi-card-title">{{ t('yoneticiKokpiti.aylikCiroGerceklesme') }}</span>
          <span
            class="badge-pill"
            :style="{ backgroundColor: `color-mix(in srgb, ${progressRenk} 18%, transparent)`, color: progressRenk }"
          >
            %{{ (kokpit?.ciroIlerlemeYuzdesi || 0).toFixed(1) }}
          </span>
        </div>
        <div class="kpi-card-value text-primary">
          {{ formatPara(kokpit?.gerceklesenCiro || 0) }}
        </div>
        <div class="progress-track my-2">
          <div
            class="progress-fill"
            :style="{ width: Math.min(100, kokpit?.ciroIlerlemeYuzdesi || 0) + '%', backgroundColor: progressRenk }"
          />
        </div>
        <div class="kpi-card-footer">
          <span>{{ t('yoneticiKokpiti.hedef') }} {{ formatPara(kokpit?.hedefCiro || 0) }}</span>
          <span class="font-medium text-muted">{{ t('yoneticiKokpiti.gunKaldi', { n: kokpit?.kalanGun || 0 }) }}</span>
        </div>
      </div>

      <!-- Net Kâr -->
      <div class="kpi-card">
        <div class="kpi-card-header">
          <span class="kpi-card-title">{{ t('yoneticiKokpiti.donemNetKari') }}</span>
          <span class="badge-pill rozet-basari">
            %{{ (kokpit?.netKarMarji || 0).toFixed(1) }} {{ t('yoneticiKokpiti.marj') }}
          </span>
        </div>
        <div class="kpi-card-value metin-basari">
          {{ formatPara(kokpit?.gerceklesenKar || 0) }}
        </div>
        <div class="kpi-card-footer mt-4 pt-2 border-t">
          <span>{{ t('yoneticiKokpiti.maliyet') }} {{ formatPara(kokpit?.toplamAlisMaliyeti || 0) }}</span>
          <span>{{ t('yoneticiKokpiti.gider') }} {{ formatPara(kokpit?.toplamMasraflar || 0) }}</span>
        </div>
      </div>

      <!-- Likidite -->
      <div class="kpi-card">
        <div class="kpi-card-header">
          <span class="kpi-card-title">{{ t('yoneticiKokpiti.kasaBankaLikidite') }}</span>
          <div class="w-8 h-8 rounded-lg bg-blue-50 dark:bg-blue-900/30 flex items-center justify-center text-accent">
            <i class="pi pi-wallet" />
          </div>
        </div>
        <div class="kpi-card-value text-primary dark:text-gray-100">
          {{ formatPara(kokpit?.kasaBankaToplam || 0) }}
        </div>
        <div class="kpi-card-footer mt-4 pt-2 border-t">
          <span>{{ t('yoneticiKokpiti.piyasaAlacagi') }}</span>
          <strong class="metin-aksan">{{ formatPara(kokpit?.toplamAlacak || 0) }}</strong>
        </div>
      </div>

      <!-- Riskli Alacaklar -->
      <div class="kpi-card">
        <div class="kpi-card-header">
          <span class="kpi-card-title metin-tehlike">{{ t('yoneticiKokpiti.gecikenRiskliAlacak') }}</span>
          <span class="badge-pill rozet-tehlike">
            {{ t('yoneticiKokpiti.faturaAdet', { n: kokpit?.kritikAlacaklar?.length || 0 }) }}
          </span>
        </div>
        <div class="kpi-card-value metin-tehlike">
          {{ formatPara(kokpit?.vadesiGecenAlacak || 0) }}
        </div>
        <div class="kpi-card-footer mt-4 pt-2 border-t">
          <span>{{ t('yoneticiKokpiti.tedarikciBorcu') }}</span>
          <span>{{ formatPara(kokpit?.toplamBorc || 0) }}</span>
        </div>
      </div>
    </div>

    <!-- 2. GRAFİK BÖLÜMÜ: 2 KOLON (SATIŞ TRENDİ + GELİR/GİDER DAĞILIMI) -->
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-5 mb-5">
      <!-- Günlük Satış Trendi (Bar Chart - 2 Kolon) -->
      <div class="section-card lg:col-span-2">
        <div class="section-card-header">
          <div>
            <h3 class="section-card-title">
              <i class="pi pi-chart-bar text-primary mr-2" />
              {{ t('yoneticiKokpiti.gunlukCiroTrendi') }}
            </h3>
            <p class="text-xs text-muted">
              {{ t('yoneticiKokpiti.gunlukSatisDagilimi') }}
            </p>
          </div>
          <span class="badge-pill rozet-aksan font-bold">
            {{ t('yoneticiKokpiti.toplam') }} {{ formatPara(kokpit?.gerceklesenCiro || 0) }}
          </span>
        </div>
        <div
          class="chart-container"
          style="height: 260px;"
        >
          <Bar
            v-if="trendVerisi?.labels?.length"
            :data="trendVerisi"
            :options="barChartOptions"
          />
          <div
            v-else
            class="empty-chart"
          >
            <i class="pi pi-chart-bar text-3xl text-gray-300 mb-2 block" />
            <span>{{ t('yoneticiKokpiti.satisHareketiYok') }}</span>
          </div>
        </div>
      </div>

      <!-- Gelir & Gider Dağılımı (Doughnut Chart - 1 Kolon) -->
      <div class="section-card">
        <div class="section-card-header">
          <div>
            <h3 class="section-card-title">
              <i class="pi pi-chart-pie text-emerald-500 mr-2" />
              {{ t('yoneticiKokpiti.finansalDagilim') }}
            </h3>
            <p class="text-xs text-muted">
              {{ t('yoneticiKokpiti.ciroMaliyetGiderOranlari') }}
            </p>
          </div>
        </div>
        <div
          class="chart-container flex items-center justify-center"
          style="height: 260px;"
        >
          <Doughnut
            v-if="dagilimVerisi?.datasets?.[0]?.data?.some(v => v > 0)"
            :data="dagilimVerisi"
            :options="doughnutOptions"
          />
          <div
            v-else
            class="empty-chart"
          >
            <i class="pi pi-chart-pie text-3xl text-gray-300 mb-2 block" />
            <span>{{ t('yoneticiKokpiti.dagilimVerisiYok') }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 3. NAKİT AKIŞI PROJEKSİYONU (30-60-90 GÜN TAHMİNİ ÇİZGİ GRAFİK) -->
    <div class="section-card mb-5">
      <div class="section-card-header">
        <div>
          <h3 class="section-card-title">
            <i class="pi pi-chart-line text-emerald-500 mr-2" />
            {{ t('yoneticiKokpiti.nakitAkisiProjeksiyonu') }}
          </h3>
          <p class="text-xs text-muted">
            {{ t('yoneticiKokpiti.nakitAkisiAciklama') }}
          </p>
        </div>
        <div class="flex items-center gap-3">
          <span class="text-xs font-semibold metin-basari flex items-center gap-1">
            <i class="pi pi-circle-fill text-[8px]" /> {{ t('yoneticiKokpiti.tahminiNetLikidite') }}
          </span>
        </div>
      </div>
      <div
        class="chart-container"
        style="height: 220px;"
      >
        <Line
          :data="nakitAkisVerisi"
          :options="lineChartOptions"
        />
      </div>
    </div>

    <!-- 3. ALT 2 DETAY PANELİ: EN İYİ MÜŞTERİLER & VADESİ GEÇENLER -->
    <div class="grid grid-cols-1 lg:grid-cols-2 gap-5 mb-5">
      <!-- En Çok Kazandıran 5 Müşteri -->
      <div class="section-card">
        <div class="section-card-header">
          <div>
            <h3 class="section-card-title">
              <i class="pi pi-trophy text-amber-500 mr-2" />
              {{ t('yoneticiKokpiti.enCokCiro5') }}
            </h3>
            <p class="text-xs text-muted">
              {{ t('yoneticiKokpiti.enYuksekHacimli') }}
            </p>
          </div>
        </div>
        <div
          v-if="kokpit?.topMusteriler?.length"
          class="space-y-2.5"
        >
          <div
            v-for="(m, idx) in kokpit.topMusteriler"
            :key="idx"
            class="customer-row"
          >
            <div class="flex items-center gap-3">
              <span class="rank-badge">{{ idx + 1 }}</span>
              <div>
                <strong class="text-sm text-primary dark:text-gray-100 block">{{ m?.cariAdi || m?.unvan || t('yoneticiKokpiti.musteri') }}</strong>
                <span class="text-xs text-muted">{{ t('yoneticiKokpiti.faturaAdet', { n: m?.faturaSayisi || 0 }) }}</span>
              </div>
            </div>
            <div class="text-right font-bold text-sm text-primary">
              {{ formatPara(m?.toplamCiro || 0) }}
            </div>
          </div>
        </div>
        <div
          v-else
          class="empty-list"
        >
          <i class="pi pi-users text-3xl text-gray-300 mb-2 block" />
          <span>{{ t('yoneticiKokpiti.musteriVerisiYok') }}</span>
        </div>
      </div>

      <!-- Vadesi Geçen Kritik Alacaklar -->
      <div class="section-card">
        <div class="section-card-header">
          <div>
            <h3 class="section-card-title metin-tehlike">
              <i class="pi pi-exclamation-circle mr-2" />
              {{ t('yoneticiKokpiti.vadesiGecenKritik') }}
            </h3>
            <p class="text-xs text-muted">
              {{ t('yoneticiKokpiti.tahsilatTakibi') }}
            </p>
          </div>
          <span class="badge-pill rozet-tehlike font-bold">
            {{ t('yoneticiKokpiti.faturaAdet', { n: kokpit?.kritikAlacaklar?.length || 0 }) }}
          </span>
        </div>
        <div
          v-if="kokpit?.kritikAlacaklar?.length"
          class="space-y-2.5"
        >
          <div
            v-for="(a, idx) in kokpit.kritikAlacaklar"
            :key="idx"
            class="risk-row"
          >
            <div>
              <strong class="text-sm text-primary dark:text-gray-100 block">{{ a?.cariAdi || a?.unvan || t('yoneticiKokpiti.cariHesap') }}</strong>
              <div class="text-xs text-muted flex items-center gap-2 mt-0.5">
                <span>{{ t('yoneticiKokpiti.vade') }} {{ a?.vadeTarihi || '-' }}</span>
                <span class="metin-tehlike font-bold">({{ t('yoneticiKokpiti.gunGecikti', { n: a?.gecikmeGunu || 0 }) }})</span>
              </div>
            </div>
            <div class="flex items-center gap-3">
              <span class="font-bold text-sm metin-tehlike">{{ formatPara(a?.kalanTutar || a?.bakiye || 0) }}</span>
              <Button
                v-if="a?.telefon"
                icon="pi pi-whatsapp"
                class="p-button-rounded p-button-sm"
                :title="t('yoneticiKokpiti.whatsappHatirlatma')"
                @click="hatirlatWhatsApp(a)"
              />
            </div>
          </div>
        </div>
        <div
          v-else
          class="empty-list metin-basari"
        >
          <i class="pi pi-check-circle text-3xl text-emerald-400 mb-2 block" />
          <span>{{ t('yoneticiKokpiti.riskliAlacakYok') }}</span>
        </div>
      </div>
    </div>

    <!-- HEDEF BELİRLEME MODALI -->
    <Dialog
      v-model:visible="hedefModal"
      :modal="true"
      :header="t('yoneticiKokpiti.hedefModalBaslik')"
      :style="{ width: '90%', maxWidth: '480px' }"
    >
      <div class="space-y-4 pt-2">
        <div class="period-indicator">
          <span class="text-xs text-muted block">{{ t('yoneticiKokpiti.hedefDonemi') }}</span>
          <strong class="text-base text-primary">{{ seciliYil }} - {{ ayAdi(seciliAy) }}</strong>
        </div>

        <div>
          <label class="block text-sm font-semibold mb-1 text-secondary dark:text-gray-300">{{ t('yoneticiKokpiti.aylikCiroHedefi') }}</label>
          <input
            v-model.number="hedefForm.hedefCiro"
            type="number"
            min="0"
            step="1000"
            class="p-inputtext w-full"
            :placeholder="t('yoneticiKokpiti.ornekCiroPlaceholder')"
          >
        </div>

        <div>
          <label class="block text-sm font-semibold mb-1 text-secondary dark:text-gray-300">{{ t('yoneticiKokpiti.aylikNetKarHedefi') }}</label>
          <input
            v-model.number="hedefForm.hedefKar"
            type="number"
            min="0"
            step="1000"
            class="p-inputtext w-full"
            :placeholder="t('yoneticiKokpiti.ornekKarPlaceholder')"
          >
        </div>

        <div class="grid grid-cols-2 gap-3">
          <div>
            <label class="block text-sm font-semibold mb-1 text-secondary dark:text-gray-300">{{ t('yoneticiKokpiti.yeniMusteriHedefi') }}</label>
            <input
              v-model.number="hedefForm.hedefYeniMusteri"
              type="number"
              min="0"
              class="p-inputtext w-full"
              :placeholder="t('yoneticiKokpiti.ornekMusteriPlaceholder')"
            >
          </div>
          <div>
            <label class="block text-sm font-semibold mb-1 text-secondary dark:text-gray-300">{{ t('yoneticiKokpiti.satisAdediHedefi') }}</label>
            <input
              v-model.number="hedefForm.hedefSatisAdedi"
              type="number"
              min="0"
              class="p-inputtext w-full"
              :placeholder="t('yoneticiKokpiti.ornekSatisPlaceholder')"
            >
          </div>
        </div>

        <div>
          <label class="block text-sm font-semibold mb-1 text-secondary dark:text-gray-300">{{ t('yoneticiKokpiti.aylikStratejiNotu') }}</label>
          <Textarea
            v-model="hedefForm.notlar"
            rows="3"
            :placeholder="t('yoneticiKokpiti.stratejiPlaceholder')"
            class="w-full"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          class="p-button-text"
          @click="hedefModal = false"
        />
        <Button
          :label="t('yoneticiKokpiti.hedefleriKaydet')"
          icon="pi pi-check"
          class="p-button-primary font-bold"
          :loading="hedefKaydediliyor"
          @click="hedefKaydet"
        />
      </template>
    </Dialog>

    <Card class="mt-4 karlilik-kart">
      <template #title>
        <div class="flex items-center justify-between">
          <span>{{ t('yoneticiKokpiti.karlilikAnalizi') }}</span>
          <Button
            :label="t('yoneticiKokpiti.detayGor')"
            icon="pi pi-arrow-right"
            icon-pos="right"
            class="p-button-text p-button-sm"
            @click="$router.push('/raporlar/karlilik-analizi')"
          />
        </div>
      </template>
      <template #content>
        <div
          v-if="karlilik && karlilik.ozet"
          class="karlilik-mini-grid"
        >
          <div class="ko-mini">
            <span>{{ t('karlilik.ciro') }}</span>
            <strong>{{ formatPara(karlilik.ozet.ciro) }}</strong>
          </div>
          <div class="ko-mini">
            <span>{{ t('karlilik.brutKar') }}</span>
            <strong :class="karlilik.ozet.brutKar < 0 ? 'metin-tehlike' : 'metin-basari'">{{ formatPara(karlilik.ozet.brutKar) }}</strong>
          </div>
          <div class="ko-mini">
            <span>{{ t('karlilik.brutKarMarji') }}</span>
            <strong>%{{ karlilik.ozet.brutKarMarji }}</strong>
          </div>
          <div class="ko-mini">
            <span>{{ t('karlilik.negatifMarj') }}</span>
            <strong>{{ karlilik.ozet.negatifMarjliAdet }}</strong>
          </div>
        </div>
        <div
          v-if="karlilik && karlilik.aylikTrend && karlilik.aylikTrend.length"
          style="height: 240px"
        >
          <Line
            :data="karlilikTrend"
            :options="karlilikLineOptions"
          />
        </div>
      </template>
    </Card>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { yoneticiKokpitAPI } from '../api/index.js'
import { useToast } from 'primevue/usetoast'
import AiOzetKarti from '../components/AiOzetKarti.vue'
import { Bar, Doughnut, Line } from 'vue-chartjs'
import {
  Chart as ChartJS,
  Title,
  Tooltip,
  Legend,
  BarElement,
  CategoryScale,
  LinearScale,
  ArcElement,
  PointElement,
  LineElement
} from 'chart.js'

ChartJS.register(Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale, ArcElement, PointElement, LineElement)

const toast = useToast()
const { t, locale } = useI18n()
const intlLocale = computed(() => (locale.value === 'en' ? 'en-US' : 'tr-TR'))

const kokpit = ref(null)
const karlilik = ref(null)
const yukleniyor = ref(false)
const hedefModal = ref(false)
const hedefKaydediliyor = ref(false)

const bugun = new Date()
const seciliYil = ref(bugun.getFullYear())
const seciliAy = ref(bugun.getMonth() + 1)

// 2024'ten bugüne +5 yıl ileriye kadar dinamik yıl listesi
const yilSecenekleri = Array.from(
  { length: (bugun.getFullYear() + 5) - 2024 + 1 },
  (_, i) => 2024 + i
)
const aySecenekleri = computed(() => {
  const fmt = new Intl.DateTimeFormat(intlLocale.value, { month: 'long' })
  return Array.from({ length: 12 }, (_, i) => {
    const ad = fmt.format(new Date(2024, i, 1))
    return { ad: ad.charAt(0).toUpperCase() + ad.slice(1), deger: i + 1 }
  })
})

const hedefForm = ref({
  hedefCiro: 0,
  hedefKar: 0,
  hedefYeniMusteri: 0,
  hedefSatisAdedi: 0,
  notlar: ''
})

// Güvenli formatlayıcılar
const formatPara = (v) => {
  if (v == null || isNaN(v)) return '0,00 ₺'
  return new Intl.NumberFormat(intlLocale.value, { style: 'currency', currency: 'TRY' }).format(v)
}

onMounted(async () => {
  await verileriYukle()
  await karlilikYukle()
})

const karlilikYukle = async () => {
  try {
    const yil = seciliYil.value || new Date().getFullYear()
    const res = await yoneticiKokpitAPI.karlilikAnalizi({
      baslangic: `${yil}-01-01`,
      bitis: `${yil}-12-31`,
      grup: 'KATEGORI'
    })
    karlilik.value = res?.data || null
  } catch {
    karlilik.value = null
  }
}

const karlilikTrend = computed(() => {
  const tr = karlilik.value?.aylikTrend || []
  return {
    labels: tr.map((x) => x.ay),
    datasets: [
      { label: t('karlilik.brutKar'), data: tr.map((x) => x.brutKar), borderColor: '#10b981', backgroundColor: 'rgba(16,185,129,.15)', fill: true, tension: 0.3 }
    ]
  }
})

const karlilikLineOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: { legend: { display: false } },
  scales: { y: { ticks: { callback: (v) => formatPara(v) } } }
}

const verileriYukle = async () => {
  yukleniyor.value = true
  try {
    const res = await yoneticiKokpitAPI.getVeriler({
      yil: seciliYil.value,
      ay: seciliAy.value
    })
    kokpit.value = res?.data || null
  } catch (err) {
    toast.add({ severity: 'error', summary: t('yoneticiKokpiti.hata'), detail: t('yoneticiKokpiti.kokpitVerileriAlinamadi') + (err?.message || ''), life: 3000 })
  } finally {
    yukleniyor.value = false
  }
}

const ayAdi = (ay) => {
  return aySecenekleri.value.find(a => a.deger === ay)?.ad || ay
}

const progressRenk = computed(() => {
  const y = kokpit.value?.ciroIlerlemeYuzdesi || 0
  if (y >= 100) return 'var(--success-on-soft)'
  if (y >= 70) return 'var(--info-on-soft)'
  if (y >= 40) return 'var(--warning-on-soft)'
  return 'var(--danger-on-soft)'
})

// Bar Chart Verisi (Günlük Trend)
const trendVerisi = computed(() => {
  const trend = kokpit.value?.gunlukCiroTrendi || []
  return {
    labels: trend.map(t => t?.tarih || ''),
    datasets: [
      {
        label: t('yoneticiKokpiti.gunlukCiroLabel'),
        backgroundColor: '#3b82f6',
        borderRadius: 4,
        data: trend.map(t => t?.ciro || 0)
      }
    ]
  }
})

const barChartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: { display: false },
    tooltip: {
      callbacks: {
        label: (ctx) => formatPara(ctx.raw || 0)
      }
    }
  },
  scales: {
    y: {
      beginAtZero: true,
      grid: { color: 'rgba(0,0,0,0.05)' },
      ticks: {
        callback: (v) => formatPara(v)
      }
    },
    x: {
      grid: { display: false }
    }
  }
}

// Doughnut Chart Verisi (Finansal Dağılım)
const dagilimVerisi = computed(() => {
  const maliyet = kokpit.value?.toplamAlisMaliyeti || 0
  const masraflar = kokpit.value?.toplamMasraflar || 0
  const netKar = kokpit.value?.gerceklesenKar || 0

  return {
    labels: [t('yoneticiKokpiti.netKar'), t('yoneticiKokpiti.alisMaliyeti'), t('yoneticiKokpiti.genelGiderler')],
    datasets: [
      {
        data: [Math.max(0, netKar), maliyet, masraflar],
        backgroundColor: ['#10b981', '#f59e0b', '#ef4444'],
        borderWidth: 0
      }
    ]
  }
})

const doughnutOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: {
      position: 'bottom',
      labels: { boxWidth: 12, font: { size: 11 } }
    },
    tooltip: {
      callbacks: {
        label: (ctx) => ` ${ctx.label}: ${formatPara(ctx.raw || 0)}`
      }
    }
  }
}

// 30 - 60 - 90 Günlük Nakit Akışı Projeksiyonu
const nakitAkisVerisi = computed(() => {
  const likidite = kokpit.value?.kasaBankaToplam || 0
  const alacak = kokpit.value?.toplamAlacak || 0
  const borc = kokpit.value?.toplamBorc || 0

  // 30, 60, 90 gün projeksiyon hesaplama
  const gun30 = likidite + (alacak * 0.45) - (borc * 0.40)
  const gun60 = gun30 + (alacak * 0.35) - (borc * 0.35)
  const gun90 = gun60 + (alacak * 0.20) - (borc * 0.25)

  return {
    labels: [
      t('yoneticiKokpiti.mevcutKasa'),
      t('yoneticiKokpiti.gun30Tahmin'),
      t('yoneticiKokpiti.gun60Tahmin'),
      t('yoneticiKokpiti.gun90Tahmin')
    ],
    datasets: [
      {
        label: t('yoneticiKokpiti.netNakitPozisyonu'),
        borderColor: '#10b981',
        backgroundColor: 'rgba(16, 185, 129, 0.1)',
        fill: true,
        tension: 0.35,
        pointRadius: 4,
        pointBackgroundColor: '#10b981',
        data: [likidite, Math.round(gun30), Math.round(gun60), Math.round(gun90)]
      }
    ]
  }
})

const lineChartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: { display: false },
    tooltip: {
      callbacks: {
        label: (ctx) => ` ${t('yoneticiKokpiti.tahminiLikidite')} ${formatPara(ctx.raw || 0)}`
      }
    }
  },
  scales: {
    y: {
      grid: { color: 'rgba(0,0,0,0.05)' },
      ticks: {
        callback: (v) => formatPara(v)
      }
    },
    x: {
      grid: { display: false }
    }
  }
}

// AI Zeka Özeti
const aiYorum = ref('')
const aiYorumOlustur = () => {
  const yuzde = kokpit.value?.ciroIlerlemeYuzdesi || 0
  const marj = kokpit.value?.netKarMarji || 0
  const risk = kokpit.value?.vadesiGecenAlacak || 0
  const likidite = kokpit.value?.kasaBankaToplam || 0

  let metin = t('yoneticiKokpiti.aiOzet1', { yuzde: yuzde.toFixed(1), marj: marj.toFixed(1) })
  if (risk > 0) {
    metin += t('yoneticiKokpiti.aiOzetRisk', { tutar: formatPara(risk) })
  } else if (likidite > 0) {
    metin += t('yoneticiKokpiti.aiOzetLikidite', { tutar: formatPara(likidite) })
  } else {
    metin += t('yoneticiKokpiti.aiOzetDengeli')
  }
  aiYorum.value = metin
}

watch(() => kokpit.value, () => {
  if (kokpit.value) aiYorumOlustur()
}, { immediate: true })

const raporYazdir = () => {
  window.print()
}

const hedefModalAc = () => {
  hedefForm.value = {
    hedefCiro: kokpit.value?.hedefCiro || 0,
    hedefKar: kokpit.value?.hedefKar || 0,
    hedefYeniMusteri: kokpit.value?.hedefYeniMusteri || 0,
    hedefSatisAdedi: kokpit.value?.hedefSatisAdedi || 0,
    notlar: kokpit.value?.notlar || ''
  }
  hedefModal.value = true
}

const hedefKaydet = async () => {
  hedefKaydediliyor.value = true
  try {
    await yoneticiKokpitAPI.hedefKaydet({
      yil: seciliYil.value,
      ay: seciliAy.value,
      ...hedefForm.value
    })
    toast.add({ severity: 'success', summary: t('yoneticiKokpiti.hedefKaydedildi'), detail: t('yoneticiKokpiti.hedeflerGuncellendi'), life: 3000 })
    hedefModal.value = false
    await verileriYukle()
  } catch (err) {
    toast.add({ severity: 'error', summary: t('yoneticiKokpiti.hata'), detail: err?.message || t('yoneticiKokpiti.hedefKaydedilemedi'), life: 3000 })
  } finally {
    hedefKaydediliyor.value = false
  }
}

const hatirlatWhatsApp = (cari) => {
  if (!cari) return
  const metin = t('yoneticiKokpiti.whatsappMesaj', {
    ad: cari.unvan || cari.cariAdi,
    tutar: formatPara(cari.bakiye || cari.kalanTutar)
  })
  window.open(`https://wa.me/${(cari.telefon || '').replace(/[^0-9]/g, '')}?text=${encodeURIComponent(metin)}`, '_blank')
}
</script>

<style scoped>
.yonetici-kokpiti-sayfasi {
  padding-bottom: 40px;
}

.ai-insight-box {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  padding: 1rem 1.25rem;
  border-radius: 0.75rem;
  margin-bottom: 1.25rem;
  background: var(--bg-card);
  border: 1px solid var(--border);
  box-shadow: var(--shadow);
}
.ai-insight-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
  /* Metin uzayinca buton alt satira dusup karti buyutuyordu (CLS). */
  flex-wrap: nowrap;
}
.ai-insight-ayrac {
  height: 1px;
  background: var(--border);
}
.ai-insight-ic {
  display: flex;
  align-items: flex-start;
  gap: 0.75rem;
  min-width: 0;
  flex: 1 1 auto;
}
.ai-insight-ic > div:last-child {
  min-width: 0;
}
.ai-insight-icon {
  width: 2.5rem;
  height: 2.5rem;
  border-radius: 0.5rem;
  background: var(--accent-soft-strong);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 0.125rem;
}
.ai-insight-icon-i {
  color: var(--accent);
  font-size: 1.25rem;
}
.ai-insight-baslik {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
}
.ai-insight-title {
  font-weight: 700;
  font-size: 0.875rem;
  color: var(--text-primary);
  margin: 0;
}
.ai-insight-rozet {
  font-size: var(--font-xs);
  background: var(--accent-soft-strong);
  color: var(--accent-text);
  padding: 0.125rem 0.5rem;
  border-radius: 9999px;
  font-family: monospace;
}
.ai-insight-yorum {
  font-size: 0.75rem;
  color: var(--text-secondary);
  margin-top: 0.25rem;
  line-height: 1.6;
  /* Yorum metni sonradan gelince kartin boyu degismesin (CLS). */
  min-height: calc(1.6em * 2);
}
.ai-insight-btn {
  color: var(--text-secondary);
  flex-shrink: 0;
}

/* Tailwind renk yardimcilari yerine tema token'lari (iki temada AA). */
.metin-basari {
  color: var(--success-on-soft);
}
.metin-tehlike {
  color: var(--danger-on-soft);
}
.rozet-basari {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.rozet-tehlike {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.rozet-aksan {
  background: var(--accent-soft-strong);
  color: var(--accent-text);
}
.metin-aksan {
  color: var(--accent-text);
}
.badge-pill.metin-basari,
.badge-pill.metin-tehlike,
.badge-pill.rozet-basari,
.badge-pill.rozet-tehlike,
.badge-pill.rozet-aksan {
  border: 0;
}

.kokpit-header-card {
  background: var(--bg-card);
  color: var(--text-primary);
  padding: 1.25rem 1.5rem;
  border-radius: 1rem;
  margin-bottom: 1.25rem;
  border: 1px solid var(--border);
  box-shadow: var(--shadow);
}

.kokpit-header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 1rem;
}

.page-title {
  font-size: 1.25rem;
  font-weight: 800;
  margin: 0 0 0.2rem 0;
  letter-spacing: -0.02em;
  color: var(--text-primary);
}

.page-subtitle {
  font-size: 0.8rem;
  color: var(--text-muted);
  margin: 0;
}

.filter-controls {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
}

.ay-select {
  width: 130px;
}

.yil-select {
  width: 100px;
}

.kpi-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: 1rem;
  padding: 1.25rem;
  box-shadow: 0 2px 8px rgba(0,0,0,0.03);
}

.kpi-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.5rem;
}

.kpi-card-title {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--text-secondary);
}

.badge-pill {
  font-size: 0.75rem;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 9999px;
}

.kpi-card-value {
  font-size: 1.5rem;
  font-weight: 800;
  letter-spacing: -0.02em;
  overflow: hidden;
  text-overflow: ellipsis;
}

.progress-track {
  width: 100%;
  height: 6px;
  border-radius: 9999px;
  background: var(--bg-muted, rgba(0,0,0,0.06));
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 9999px;
  transition: width 0.4s ease;
}

.kpi-card-footer {
  display: flex;
  justify-content: space-between;
  font-size: 0.75rem;
  color: var(--text-secondary);
}

.section-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: 1rem;
  padding: 1.25rem;
  box-shadow: 0 2px 8px rgba(0,0,0,0.03);
}

.section-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
  padding-bottom: 0.75rem;
  border-bottom: 1px solid var(--border);
}

.section-card-title {
  font-size: 0.95rem;
  font-weight: 700;
  margin: 0;
  color: var(--text-primary);
}

.empty-chart, .empty-list {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 2rem;
  color: var(--text-secondary);
  font-size: 0.8rem;
  text-align: center;
}

.customer-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.75rem 1rem;
  background: var(--bg-muted, rgba(0,0,0,0.02));
  border: 1px solid var(--border);
  border-radius: 0.75rem;
}

.rank-badge {
  width: 24px;
  height: 24px;
  border-radius: 6px;
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: 0.75rem;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.risk-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.75rem 1rem;
  background: rgba(239, 68, 68, 0.04);
  border: 1px solid rgba(239, 68, 68, 0.2);
  border-radius: 0.75rem;
}

.period-indicator {
  background: var(--bg-muted, rgba(0,0,0,0.03));
  padding: 0.75rem;
  border-radius: 0.5rem;
}
.karlilik-kart :deep(.p-card-body) {
  min-height: 300px;
}
.karlilik-mini-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}
.ko-mini {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--bg-muted, rgba(0, 0, 0, 0.03));
}
.ko-mini span {
  font-size: 0.78rem;
  color: var(--text-secondary);
}
.ko-mini strong {
  font-size: 1.05rem;
  color: var(--text-primary);
}
</style>
