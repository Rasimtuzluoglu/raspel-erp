<template>
  <div class="yonetici-kokpiti-sayfasi">
    <PageHeader
      :title="t('yoneticiKokpiti.title')"
      :description="t('yoneticiKokpiti.subtitle')"
      icon="pi pi-chart-line"
    >
      <template #actions>
        <Dropdown
          v-model="seciliAy"
          :options="aySecenekleri"
          option-label="ad"
          option-value="deger"
          class="yk-secim yk-secim--ay"
          :aria-label="t('yoneticiKokpiti.hedefDonemi')"
          data-test="yonetici-ay-secim"
          @change="verileriYukle"
        />
        <Dropdown
          v-model="seciliYil"
          :options="yilSecenekleri"
          class="yk-secim yk-secim--yil"
          :aria-label="t('yoneticiKokpiti.hedefDonemi')"
          data-test="yonetici-yil-secim"
          @change="verileriYukle"
        />
        <Button
          :label="t('yoneticiKokpiti.hedefBelirle')"
          icon="pi pi-bullseye"
          data-test="yonetici-hedef-belirle"
          @click="hedefModalAc"
        />
        <Button
          :label="t('yoneticiKokpiti.raporAl')"
          icon="pi pi-print"
          class="p-button-outlined p-button-sm"
          data-test="yonetici-rapor-al"
          @click="raporYazdir"
        />
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          class="p-button-outlined p-button-sm"
          :loading="yukleniyor"
          data-test="yonetici-yenile"
          @click="verileriYukle"
        />
      </template>
    </PageHeader>

    <!-- AI finansal degerlendirme + AI yonetici ozeti -->
    <PanelKart
      class="yk-ai-panel"
      data-test="yonetici-ai-panel"
      :boyut="mobil ? 'kompakt' : 'standart'"
      ikon="pi pi-sparkles"
    >
      <template #baslik>
        <div class="yk-ai-baslik-satir">
          <h2 class="yk-ai-baslik">
            {{ t('yoneticiKokpiti.aiBaslik') }}
          </h2>
          <span
            v-if="!mobil"
            class="yk-rozet yk-rozet--vurgu"
          >{{ t('yoneticiKokpiti.aiRozet') }}</span>
        </div>
      </template>
      <template #ust>
        <Button
          v-if="!mobil"
          icon="pi pi-sync"
          class="p-button-rounded p-button-text p-button-sm yk-ai-yenile no-print"
          :title="t('yoneticiKokpiti.yenidenDegerlendir')"
          :aria-label="t('yoneticiKokpiti.yenidenDegerlendir')"
          data-test="yonetici-ai-yenile"
          @click="aiYorumOlustur"
        />
        <button
          v-else
          type="button"
          class="yk-ai-ac no-print"
          :aria-expanded="aiAcik"
          :title="aiAcik ? t('common.hide') : t('common.show')"
          aria-controls="yk-ai-icerik"
          data-test="yonetici-ai-ac"
          @click="aiAcik = !aiAcik"
        >
          <i
            class="pi"
            :class="aiAcik ? 'pi-chevron-up' : 'pi-chevron-down'"
            aria-hidden="true"
          />
          <span class="sr-only">{{ aiAcik ? t('common.hide') : t('common.show') }}</span>
        </button>
      </template>

      <div
        v-show="aiAcik"
        id="yk-ai-icerik"
        class="yk-ai-icerik"
      >
        <span
          v-if="mobil"
          class="yk-rozet yk-rozet--vurgu yk-ai-rozet"
        >{{ t('yoneticiKokpiti.aiRozet') }}</span>
        <p class="yk-ai-yorum">
          {{ aiYorum }}
        </p>
        <div class="yk-ai-ayrac" />
        <!-- Dashboard'dan taşındı (eskiden anasayfada ayrı karttı). -->
        <AiOzetKarti />
        <Button
          v-if="mobil"
          icon="pi pi-sync"
          :label="t('yoneticiKokpiti.yenidenDegerlendir')"
          class="p-button-outlined p-button-sm yk-ai-yenile-mobil no-print"
          @click="aiYorumOlustur"
        />
      </div>
    </PanelKart>

    <!-- 1. TEMEL 4 FINANSAL KPI KARTI -->
    <div class="yk-kpi-grid">
      <KpiKart
        varyant="premium"
        boyut="buyuk"
        ton="vurgu"
        para-birimi="TRY"
        bicim="para"
        ikon="pi pi-bullseye"
        :baslik="t('yoneticiKokpiti.aylikCiroGerceklesme')"
        :deger="kokpit?.gerceklesenCiro || 0"
        data-test="yonetici-kpi-ciro"
      >
        <template #alt>
          <div class="yk-kpi-ek">
            <div class="yk-kpi-ust-satir">
              <span
                v-if="ciroHedefiVar"
                class="yk-rozet"
                :class="`yk-rozet--${progressDurumu}`"
              >%{{ (kokpit?.ciroIlerlemeYuzdesi || 0).toFixed(1) }}</span>
              <span
                v-else
                class="yk-rozet yk-rozet--bilgi"
              >{{ t('yoneticiKokpiti.hedefYokRozet') }}</span>
              <span class="yk-kpi-not">{{ t('yoneticiKokpiti.gunKaldi', { n: kokpit?.kalanGun || 0 }) }}</span>
            </div>
            <div
              class="yk-ilerleme"
              :class="{ 'yk-ilerleme--hedefsiz': !ciroHedefiVar }"
              role="progressbar"
              :aria-label="t('yoneticiKokpiti.aylikCiroGerceklesme')"
              :aria-valuenow="ciroHedefiVar ? Math.round(ciroIlerleme) : 0"
              aria-valuemin="0"
              aria-valuemax="100"
            >
              <div
                v-if="ciroHedefiVar"
                class="yk-ilerleme-dolgu"
                :class="`yk-ilerleme-dolgu--${progressDurumu}`"
                :style="{ width: `${ciroIlerleme}%` }"
              />
            </div>
            <div class="yk-kpi-alt-satir">
              <span v-if="ciroHedefiVar">{{ t('yoneticiKokpiti.hedef') }} {{ formatPara(kokpit?.hedefCiro || 0) }}</span>
              <span v-else>{{ t('yoneticiKokpiti.hedefBelirlenmediIpucu') }}</span>
            </div>
          </div>
        </template>
      </KpiKart>

      <KpiKart
        varyant="premium"
        ton="bilgi"
        para-birimi="TRY"
        bicim="para"
        ikon="pi pi-chart-line"
        :baslik="t('yoneticiKokpiti.donemNetKari')"
        :deger="kokpit?.gerceklesenKar || 0"
        data-test="yonetici-kpi-kar"
      >
        <template #alt>
          <div class="yk-kpi-ek">
            <div class="yk-kpi-ust-satir">
              <span class="yk-rozet yk-rozet--bilgi">
                %{{ (kokpit?.netKarMarji || 0).toFixed(1) }} {{ t('yoneticiKokpiti.marj') }}
              </span>
            </div>
            <div class="yk-kpi-alt-satir yk-kpi-alt-satir--ayrik">
              <span>{{ t('yoneticiKokpiti.maliyet') }} {{ formatPara(kokpit?.toplamAlisMaliyeti || 0) }}</span>
              <span>{{ t('yoneticiKokpiti.gider') }} {{ formatPara(kokpit?.toplamMasraflar || 0) }}</span>
            </div>
          </div>
        </template>
      </KpiKart>

      <KpiKart
        varyant="premium"
        ton="notr"
        para-birimi="TRY"
        bicim="para"
        ikon="pi pi-wallet"
        :baslik="t('yoneticiKokpiti.kasaBankaLikidite')"
        :deger="kokpit?.kasaBankaToplam || 0"
        data-test="yonetici-kpi-likidite"
      >
        <template #alt>
          <div class="yk-kpi-ek">
            <div class="yk-kpi-alt-satir yk-kpi-alt-satir--ayrik">
              <span>{{ t('yoneticiKokpiti.piyasaAlacagi') }}</span>
              <strong>{{ formatPara(kokpit?.toplamAlacak || 0) }}</strong>
            </div>
          </div>
        </template>
      </KpiKart>

      <KpiKart
        varyant="premium"
        ton="notr"
        para-birimi="TRY"
        bicim="para"
        ikon="pi pi-exclamation-circle"
        :baslik="t('yoneticiKokpiti.gecikenRiskliAlacak')"
        :deger="kokpit?.vadesiGecenAlacak || 0"
        data-test="yonetici-kpi-risk"
      >
        <template #alt>
          <div class="yk-kpi-ek">
            <div class="yk-kpi-ust-satir">
              <span class="yk-rozet yk-rozet--tehlike">
                {{ t('yoneticiKokpiti.faturaAdet', { n: kokpit?.kritikAlacaklar?.length || 0 }) }}
              </span>
            </div>
            <div class="yk-kpi-alt-satir yk-kpi-alt-satir--ayrik">
              <span>{{ t('yoneticiKokpiti.tedarikciBorcu') }}</span>
              <strong>{{ formatPara(kokpit?.toplamBorc || 0) }}</strong>
            </div>
          </div>
        </template>
      </KpiKart>
    </div>

    <!-- 2. GRAFIK BOLUMU: GUNLUK CIRO TRENDI + FINANSAL DAGILIM -->
    <div class="yk-grid-yan">
      <PanelKart
        :baslik="t('yoneticiKokpiti.gunlukCiroTrendi')"
        :alt-baslik="t('yoneticiKokpiti.gunlukSatisDagilimi')"
        ikon="pi pi-chart-bar"
        data-test="yonetici-grafik-trend"
      >
        <template #ust>
          <span class="yk-rozet yk-rozet--vurgu">
            {{ t('yoneticiKokpiti.toplam') }} {{ formatPara(kokpit?.gerceklesenCiro || 0) }}
          </span>
        </template>
        <div class="yk-chart-wrap">
          <Bar
            v-if="trendVerisi?.labels?.length"
            :data="trendVerisi"
            :options="barChartOptions"
          />
          <EmptyState
            v-else
            class="yk-bos"
            kompakt
            icon="pi pi-chart-bar"
            :message="t('yoneticiKokpiti.satisHareketiYok')"
          />
        </div>
      </PanelKart>

      <PanelKart
        :baslik="t('yoneticiKokpiti.finansalDagilim')"
        :alt-baslik="t('yoneticiKokpiti.ciroMaliyetGiderOranlari')"
        ikon="pi pi-chart-pie"
        data-test="yonetici-grafik-dagilim"
      >
        <div class="yk-chart-wrap yk-chart-wrap--donut">
          <Doughnut
            v-if="dagilimVerisi?.datasets?.[0]?.data?.some((v) => v > 0)"
            :data="dagilimVerisi"
            :options="doughnutOptions"
          />
          <EmptyState
            v-else
            class="yk-bos"
            kompakt
            icon="pi pi-chart-pie"
            :message="t('yoneticiKokpiti.dagilimVerisiYok')"
          />
        </div>
      </PanelKart>
    </div>

    <!-- 3. NAKIT AKISI PROJEKSIYONU (30-60-90 GUN TAHMINI) -->
    <PanelKart
      :baslik="t('yoneticiKokpiti.nakitAkisiProjeksiyonu')"
      :alt-baslik="t('yoneticiKokpiti.nakitAkisiAciklama')"
      ikon="pi pi-chart-line"
      data-test="yonetici-grafik-nakit"
    >
      <template #ust>
        <span class="yk-lejant">
          <span
            class="yk-lejant-nokta"
            aria-hidden="true"
          />
          {{ t('yoneticiKokpiti.tahminiNetLikidite') }}
        </span>
      </template>
      <div class="yk-chart-wrap yk-chart-wrap--nakit">
        <Line
          :data="nakitAkisVerisi"
          :options="lineChartOptions"
        />
      </div>
    </PanelKart>

    <!-- 4. ALT 2 DETAY PANELI: EN IYI MUSTERILER & VADESI GECENLER -->
    <div class="yk-grid-iki">
      <PanelKart
        :baslik="t('yoneticiKokpiti.enCokCiro5')"
        :alt-baslik="t('yoneticiKokpiti.enYuksekHacimli')"
        ikon="pi pi-trophy"
        data-test="yonetici-en-cok-musteri"
      >
        <div
          v-if="kokpit?.topMusteriler?.length"
          class="yk-liste"
        >
          <div
            v-for="(m, idx) in kokpit.topMusteriler"
            :key="idx"
            class="yk-satir"
          >
            <div class="yk-satir-sol">
              <span class="yk-rank">{{ idx + 1 }}</span>
              <div class="yk-satir-metin">
                <strong class="yk-satir-ad">{{ m?.cariAdi || m?.unvan || t('yoneticiKokpiti.musteri') }}</strong>
                <span class="yk-satir-alt">{{ t('yoneticiKokpiti.faturaAdet', { n: m?.faturaSayisi || 0 }) }}</span>
              </div>
            </div>
            <span class="yk-satir-tutar">{{ formatPara(m?.toplamCiro || 0) }}</span>
          </div>
        </div>
        <EmptyState
          v-else
          class="yk-bos"
          kompakt
          icon="pi pi-users"
          :message="t('yoneticiKokpiti.musteriVerisiYok')"
        />
      </PanelKart>

      <PanelKart
        :baslik="t('yoneticiKokpiti.vadesiGecenKritik')"
        :alt-baslik="t('yoneticiKokpiti.tahsilatTakibi')"
        ikon="pi pi-exclamation-circle"
        data-test="yonetici-riskli-alacaklar"
      >
        <template #ust>
          <span class="yk-rozet yk-rozet--tehlike">
            {{ t('yoneticiKokpiti.faturaAdet', { n: kokpit?.kritikAlacaklar?.length || 0 }) }}
          </span>
        </template>
        <div
          v-if="kokpit?.kritikAlacaklar?.length"
          class="yk-liste"
        >
          <div
            v-for="(a, idx) in kokpit.kritikAlacaklar"
            :key="idx"
            class="yk-satir yk-satir--risk"
          >
            <div class="yk-satir-metin">
              <strong class="yk-satir-ad">{{ a?.cariAdi || a?.unvan || t('yoneticiKokpiti.cariHesap') }}</strong>
              <span class="yk-satir-alt">
                {{ t('yoneticiKokpiti.vade') }} {{ a?.vadeTarihi || '-' }}
                <span class="yk-satir-gecikme">({{ t('yoneticiKokpiti.gunGecikti', { n: a?.gecikmeGunu || 0 }) }})</span>
              </span>
            </div>
            <div class="yk-satir-sag">
              <span class="yk-satir-tutar yk-satir-tutar--tehlike">{{ formatPara(a?.kalanTutar || a?.bakiye || 0) }}</span>
              <Button
                v-if="a?.telefon"
                icon="pi pi-whatsapp"
                class="p-button-rounded p-button-sm"
                :title="t('yoneticiKokpiti.whatsappHatirlatma')"
                :aria-label="t('yoneticiKokpiti.whatsappHatirlatma')"
                @click="hatirlatWhatsApp(a)"
              />
            </div>
          </div>
        </div>
        <EmptyState
          v-else
          class="yk-basari"
          kompakt
          icon="pi pi-check-circle"
          :message="t('yoneticiKokpiti.riskliAlacakYok')"
        />
      </PanelKart>
    </div>

    <!-- KARLILIK OZETI -->
    <PanelKart
      :baslik="t('yoneticiKokpiti.karlilikAnalizi')"
      ikon="pi pi-chart-line"
      data-test="yonetici-karlilik-paneli"
    >
      <template #ust>
        <Button
          :label="t('yoneticiKokpiti.detayGor')"
          icon="pi pi-arrow-right"
          icon-pos="right"
          class="p-button-text p-button-sm"
          data-test="yonetici-karlilik-detay"
          @click="$router.push('/raporlar/karlilik-analizi')"
        />
      </template>
      <div
        v-if="karlilik && karlilik.ozet"
        class="yk-mini-grid"
      >
        <div class="yk-mini">
          <span class="yk-mini-etiket">{{ t('karlilik.ciro') }}</span>
          <strong class="yk-mini-deger">{{ formatPara(karlilik.ozet.ciro) }}</strong>
        </div>
        <div class="yk-mini">
          <span class="yk-mini-etiket">{{ t('karlilik.brutKar') }}</span>
          <strong
            class="yk-mini-deger"
            :class="{ 'yk-mini-deger--olumsuz': karlilik.ozet.brutKar < 0 }"
          >{{ formatPara(karlilik.ozet.brutKar) }}</strong>
        </div>
        <div class="yk-mini">
          <span class="yk-mini-etiket">{{ t('karlilik.brutKarMarji') }}</span>
          <strong class="yk-mini-deger">%{{ karlilik.ozet.brutKarMarji }}</strong>
        </div>
        <div class="yk-mini">
          <span class="yk-mini-etiket">{{ t('karlilik.negatifMarj') }}</span>
          <strong class="yk-mini-deger">{{ karlilik.ozet.negatifMarjliAdet }}</strong>
        </div>
      </div>
      <div
        v-if="karlilik && karlilik.ozet && (karlilik.ozet.maliyetsizKalem || 0) > 0"
        class="yk-maliyet-uyari"
        role="status"
        data-test="yonetici-maliyet-uyari"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('karlilik.maliyetVerisiUyarisi', { n: karlilik.ozet.maliyetsizKalem }) }}</span>
      </div>
      <div
        v-if="karlilik && karlilik.aylikTrend && karlilik.aylikTrend.length"
        class="yk-chart-wrap yk-chart-wrap--karlilik"
      >
        <Line
          :data="karlilikTrend"
          :options="karlilikLineOptions"
        />
      </div>
      <EmptyState
        v-else
        class="yk-bos"
        kompakt
        icon="pi pi-chart-line"
        :message="t('yoneticiKokpiti.dagilimVerisiYok')"
      />
    </PanelKart>

    <!-- Ikincil konum: AI kullanim ve butce ozeti ana KPI/grafiklerin altinda. -->
    <AiKullanimKarti />

    <!-- HEDEF BELIRLEME MODALI -->
    <AppDialog
      v-model:visible="hedefModal"
      modal
      :header="t('yoneticiKokpiti.hedefModalBaslik')"
      size="sm"
    >
      <div class="yk-form">
        <div class="yk-donem-bilgi">
          <span class="yk-form-etiket">{{ t('yoneticiKokpiti.hedefDonemi') }}</span>
          <strong class="yk-donem-deger">{{ seciliYil }} - {{ ayAdi(seciliAy) }}</strong>
        </div>

        <div class="yk-form-alan">
          <label
            class="yk-form-etiket"
            for="yk-hedef-ciro"
          >{{ t('yoneticiKokpiti.aylikCiroHedefi') }}</label>
          <input
            id="yk-hedef-ciro"
            v-model.number="hedefForm.hedefCiro"
            type="number"
            min="0"
            step="1000"
            class="p-inputtext yk-input"
            :placeholder="t('yoneticiKokpiti.ornekCiroPlaceholder')"
          >
        </div>

        <div class="yk-form-alan">
          <label
            class="yk-form-etiket"
            for="yk-hedef-kar"
          >{{ t('yoneticiKokpiti.aylikNetKarHedefi') }}</label>
          <input
            id="yk-hedef-kar"
            v-model.number="hedefForm.hedefKar"
            type="number"
            min="0"
            step="1000"
            class="p-inputtext yk-input"
            :placeholder="t('yoneticiKokpiti.ornekKarPlaceholder')"
          >
        </div>

        <div class="yk-form-satir">
          <div class="yk-form-alan">
            <label
              class="yk-form-etiket"
              for="yk-hedef-musteri"
            >{{ t('yoneticiKokpiti.yeniMusteriHedefi') }}</label>
            <input
              id="yk-hedef-musteri"
              v-model.number="hedefForm.hedefYeniMusteri"
              type="number"
              min="0"
              class="p-inputtext yk-input"
              :placeholder="t('yoneticiKokpiti.ornekMusteriPlaceholder')"
            >
          </div>
          <div class="yk-form-alan">
            <label
              class="yk-form-etiket"
              for="yk-hedef-satis"
            >{{ t('yoneticiKokpiti.satisAdediHedefi') }}</label>
            <input
              id="yk-hedef-satis"
              v-model.number="hedefForm.hedefSatisAdedi"
              type="number"
              min="0"
              class="p-inputtext yk-input"
              :placeholder="t('yoneticiKokpiti.ornekSatisPlaceholder')"
            >
          </div>
        </div>

        <div class="yk-form-alan">
          <label
            class="yk-form-etiket"
            for="yk-hedef-not"
          >{{ t('yoneticiKokpiti.aylikStratejiNotu') }}</label>
          <Textarea
            id="yk-hedef-not"
            v-model="hedefForm.notlar"
            rows="3"
            class="yk-textarea"
            :placeholder="t('yoneticiKokpiti.stratejiPlaceholder')"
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
          class="p-button-primary"
          :loading="hedefKaydediliyor"
          data-test="yonetici-hedef-kaydet"
          @click="hedefKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { yoneticiKokpitAPI } from '../api/index.js'
import { useToast } from 'primevue/usetoast'
import AiOzetKarti from '../components/AiOzetKarti.vue'
import AiKullanimKarti from '../components/AiKullanimKarti.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import PageHeader from '../components/PageHeader.vue'
import PanelKart from '../components/PanelKart.vue'
import KpiKart from '../components/KpiKart.vue'
import { useChartTema } from '../composables/useChartTema.js'
import { useMobilEkran } from '../composables/useMobilEkran.js'
import { formatPara, formatCompactPara } from '../utils/format.js'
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
  LineElement,
  Filler
} from 'chart.js'

ChartJS.register(Title, Tooltip, Legend, BarElement, CategoryScale, LinearScale, ArcElement, PointElement, LineElement, Filler)

const toast = useToast()
const { t, locale } = useI18n()
const { palet, lejant, renkler } = useChartTema()
const mobil = useMobilEkran('(max-width: 640px)')

const intlLocale = computed(() => (locale.value === 'en' ? 'en-US' : 'tr-TR'))

const kokpit = ref(null)
const karlilik = ref(null)
const yukleniyor = ref(false)
const hedefModal = ref(false)
const hedefKaydediliyor = ref(false)
const aiAcik = ref(true)

// Mobilde AI karti kapali baslar; ilk ekranda KPI'lar gorunur kalir.
watch(mobil, (mobilMi) => {
  aiAcik.value = !mobilMi
}, { immediate: true })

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

const ayAdi = (ay) => aySecenekleri.value.find((a) => a.deger === ay)?.ad || ay

const ciroHedefiVar = computed(() => Number(kokpit.value?.hedefCiro) > 0)

const ciroIlerleme = computed(() => {
  const y = Number(kokpit.value?.ciroIlerlemeYuzdesi)
  if (!Number.isFinite(y) || !ciroHedefiVar.value) return 0
  return Math.min(100, Math.max(0, y))
})

const progressDurumu = computed(() => {
  if (!ciroHedefiVar.value) return 'bilgi'
  const y = Number(kokpit.value?.ciroIlerlemeYuzdesi) || 0
  if (y >= 100) return 'iyi'
  if (y >= 70) return 'bilgi'
  if (y >= 40) return 'uyari'
  return 'tehlike'
})

/** Chart.js tooltip'i tema yuzeyi/metni ile iki temada okunur kalir. */
const tooltipAyarlari = (paletDeger, labelCallback) => ({
  backgroundColor: paletDeger.yuzey,
  titleColor: paletDeger.metinBirincil,
  bodyColor: paletDeger.metin,
  borderColor: paletDeger.izgara,
  borderWidth: 1,
  padding: 10,
  callbacks: { label: labelCallback }
})

/** Eksen tiklerinde tam tutar yerine kisa sayi ("1,3 Mn"). */
const eksenEtiketi = (deger) => formatCompactPara(deger, 'TRY', { sembol: false })

// Bar Chart Verisi (Gunluk Trend)
const trendVerisi = computed(() => {
  const trend = kokpit.value?.gunlukCiroTrendi || []
  return {
    labels: trend.map((tItem) => tItem?.tarih || ''),
    datasets: [
      {
        label: t('yoneticiKokpiti.gunlukCiroLabel'),
        backgroundColor: renkler.value.teal,
        hoverBackgroundColor: renkler.value.teal,
        borderRadius: 4,
        data: trend.map((tItem) => tItem?.ciro || 0)
      }
    ]
  }
})

const barChartOptions = computed(() => {
  const paletDeger = palet.value
  return {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: tooltipAyarlari(paletDeger, (ctx) => formatPara(ctx.raw || 0))
    },
    scales: {
      y: {
        beginAtZero: true,
        grid: { color: paletDeger.izgara },
        ticks: {
          color: paletDeger.metin,
          callback: (v) => eksenEtiketi(v)
        }
      },
      x: {
        grid: { display: false },
        ticks: { color: paletDeger.metin }
      }
    }
  }
})

// Doughnut Chart Verisi (Finansal Dagilim)
const dagilimVerisi = computed(() => {
  const maliyet = kokpit.value?.toplamAlisMaliyeti || 0
  const masraflar = kokpit.value?.toplamMasraflar || 0
  const netKar = kokpit.value?.gerceklesenKar || 0

  return {
    labels: [t('yoneticiKokpiti.netKar'), t('yoneticiKokpiti.alisMaliyeti'), t('yoneticiKokpiti.genelGiderler')],
    datasets: [
      {
        data: [Math.max(0, netKar), maliyet, masraflar],
        backgroundColor: [renkler.value.yesil, renkler.value.amber, renkler.value.kirmizi],
        borderWidth: 0
      }
    ]
  }
})

const doughnutOptions = computed(() => ({
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: lejant(),
    tooltip: tooltipAyarlari(palet.value, (ctx) => ` ${ctx.label}: ${formatPara(ctx.raw || 0)}`)
  }
}))

// 30 - 60 - 90 Gunluk Nakit Akisi Projeksiyonu
const nakitAkisVerisi = computed(() => {
  const likidite = kokpit.value?.kasaBankaToplam || 0
  const alacak = kokpit.value?.toplamAlacak || 0
  const borc = kokpit.value?.toplamBorc || 0

  // 30, 60, 90 gun projeksiyon hesaplama
  const gun30 = likidite + (alacak * 0.45) - (borc * 0.40)
  const gun60 = gun30 + (alacak * 0.35) - (borc * 0.35)
  const gun90 = gun60 + (alacak * 0.20) - (borc * 0.25)
  const renk = renkler.value.yesil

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
        borderColor: renk,
        backgroundColor: `color-mix(in srgb, ${renk} 14%, transparent)`,
        fill: true,
        tension: 0.35,
        pointRadius: 4,
        pointBackgroundColor: renk,
        data: [likidite, Math.round(gun30), Math.round(gun60), Math.round(gun90)]
      }
    ]
  }
})

const lineChartOptions = computed(() => {
  const paletDeger = palet.value
  return {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: tooltipAyarlari(
        paletDeger,
        (ctx) => ` ${t('yoneticiKokpiti.tahminiLikidite')} ${formatPara(ctx.raw || 0)}`
      )
    },
    scales: {
      y: {
        grid: { color: paletDeger.izgara },
        ticks: {
          color: paletDeger.metin,
          callback: (v) => eksenEtiketi(v)
        }
      },
      x: {
        grid: { display: false },
        ticks: { color: paletDeger.metin }
      }
    }
  }
})

const karlilikTrend = computed(() => {
  const tr = karlilik.value?.aylikTrend || []
  const renk = renkler.value.yesil
  return {
    labels: tr.map((x) => x.ay),
    datasets: [
      {
        label: t('karlilik.brutKar'),
        data: tr.map((x) => x.brutKar),
        borderColor: renk,
        backgroundColor: `color-mix(in srgb, ${renk} 14%, transparent)`,
        fill: true,
        tension: 0.3
      }
    ]
  }
})

const karlilikLineOptions = computed(() => {
  const paletDeger = palet.value
  return {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: tooltipAyarlari(paletDeger, (ctx) => formatPara(ctx.raw || 0))
    },
    scales: {
      y: {
        grid: { color: paletDeger.izgara },
        ticks: {
          color: paletDeger.metin,
          callback: (v) => eksenEtiketi(v)
        }
      },
      x: {
        grid: { display: false },
        ticks: { color: paletDeger.metin }
      }
    }
  }
})

// AI Zeka Ozeti
const aiYorum = ref('')
const aiYorumOlustur = () => {
  const yuzde = kokpit.value?.ciroIlerlemeYuzdesi || 0
  const marj = kokpit.value?.netKarMarji || 0
  const risk = kokpit.value?.vadesiGecenAlacak || 0
  const likidite = kokpit.value?.kasaBankaToplam || 0

  let metin = ciroHedefiVar.value
    ? t('yoneticiKokpiti.aiOzet1', { yuzde: yuzde.toFixed(1), marj: marj.toFixed(1) })
    : t('yoneticiKokpiti.aiOzetHedefYok', { marj: marj.toFixed(1) })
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
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  min-width: 0;
  padding-bottom: var(--space-8);
}
.yonetici-kokpiti-sayfasi :deep(.page-header) {
  margin-bottom: 0;
}

/* --- Secim ve rozetler ----------------------------------------------------- */
.yk-secim--ay {
  width: 130px;
}
.yk-secim--yil {
  width: 100px;
}
.yk-rozet {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  font-size: var(--font-2xs);
  font-weight: 700;
  line-height: 1.5;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}
.yk-rozet--vurgu {
  background: var(--bg-muted);
  color: var(--text-secondary);
}
.yk-rozet--bilgi {
  background: var(--info-soft);
  color: var(--info-text);
}
.yk-rozet--iyi {
  background: var(--success-soft);
  color: var(--success-text);
}
.yk-rozet--uyari {
  background: var(--warning-soft);
  color: var(--warning-text);
}
.yk-rozet--tehlike {
  background: var(--danger-soft);
  color: var(--danger-text);
}

/* --- AI finansal degerlendirme --------------------------------------------- */
.yk-ai-panel {
  min-width: 0;
}
.yk-ai-baslik-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
}
.yk-ai-baslik {
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--text-primary);
}
.yk-ai-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.yk-ai-rozet {
  align-self: flex-start;
}
.yk-ai-yorum {
  margin: 0;
  min-height: calc(1.6em * 2);
  font-size: var(--font-sm);
  line-height: 1.6;
  color: var(--text-secondary);
}
.yk-ai-ayrac {
  height: 1px;
  background: var(--border);
}
.yk-ai-yenile {
  color: var(--text-secondary);
  flex-shrink: 0;
}
.yk-ai-ac {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--dokunma-hedef);
  height: var(--dokunma-hedef);
  flex-shrink: 0;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
}
.yk-ai-ac:hover,
.yk-ai-ac:focus-visible {
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.yk-ai-ac:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.yk-ai-yenile-mobil {
  align-self: flex-start;
}

/* --- KPI grid --------------------------------------------------------------- */
.yk-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
  min-width: 0;
}
.yk-kpi-grid > * {
  min-width: 0;
}
.yk-kpi-ek {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  width: 100%;
  min-width: 0;
}
.yk-kpi-ust-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
  min-width: 0;
}
.yk-kpi-not {
  font-size: var(--font-xs);
  color: var(--text-muted);
  white-space: nowrap;
}
.yk-kpi-alt-satir {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
  min-width: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.yk-kpi-alt-satir strong {
  color: var(--text-primary);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.yk-kpi-alt-satir--ayrik {
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
}
.yk-ilerleme {
  width: 100%;
  height: 6px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.yk-ilerleme--hedefsiz {
  border: 1px dashed var(--border);
  background: transparent;
}
.yk-ilerleme-dolgu {
  height: 100%;
  border-radius: var(--radius-pill);
  transition: width var(--dur-base) var(--ease-standard);
}
.yk-ilerleme-dolgu--iyi {
  background: var(--success);
}
.yk-ilerleme-dolgu--bilgi {
  background: var(--info);
}
.yk-ilerleme-dolgu--uyari {
  background: var(--warning);
}
.yk-ilerleme-dolgu--tehlike {
  background: var(--danger);
}

/* --- Grafik ve icerik izgaralari ------------------------------------------- */
.yk-grid-yan {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr);
  gap: var(--space-6);
  align-items: stretch;
  min-width: 0;
}
.yk-grid-iki {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-6);
  align-items: stretch;
  min-width: 0;
}
.yk-grid-yan > *,
.yk-grid-iki > * {
  min-width: 0;
}
.yk-chart-wrap {
  position: relative;
  width: 100%;
  height: 260px;
  min-width: 0;
}
.yk-chart-wrap--nakit {
  height: 220px;
}
.yk-maliyet-uyari {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  margin-bottom: var(--space-3);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--warning-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-text);
  font-size: var(--font-sm);
}
.yk-chart-wrap--karlilik {
  height: 240px;
}
.yk-chart-wrap--donut {
  display: flex;
  align-items: center;
  justify-content: center;
}
.yk-lejant {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--success-text);
  white-space: nowrap;
}
.yk-lejant-nokta {
  width: 8px;
  height: 8px;
  flex-shrink: 0;
  border-radius: var(--radius-pill);
  background: currentColor;
}
.yk-bos {
  height: 100%;
}
.yk-basari :deep(.empty-state-icon),
.yk-basari :deep(.empty-state-text) {
  color: var(--success-text);
}

/* --- Musteri ve risk listeleri --------------------------------------------- */
.yk-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.yk-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  min-width: 0;
  padding: var(--space-5) var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.yk-satir--risk {
  background: color-mix(in srgb, var(--danger) 5%, transparent);
  border-color: color-mix(in srgb, var(--danger) 22%, transparent);
}
.yk-satir-sol {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.yk-rank {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  flex-shrink: 0;
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.yk-satir-metin {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.yk-satir-ad {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-primary);
}
.yk-satir-alt {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.yk-satir-gecikme {
  color: var(--danger-text);
  font-weight: 700;
}
.yk-satir-sag {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-shrink: 0;
}
.yk-satir-tutar {
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.yk-satir-tutar--tehlike {
  color: var(--danger-text);
}

/* --- Karlilik ozeti --------------------------------------------------------- */
.yk-mini-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-3);
  margin-bottom: var(--space-5);
  min-width: 0;
}
.yk-mini {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.yk-mini-etiket {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.yk-mini-deger {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xl);
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.yk-mini-deger--olumsuz {
  color: var(--danger-text);
}

/* --- Hedef modal formu ------------------------------------------------------ */
.yk-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  padding-top: var(--space-3);
  min-width: 0;
}
.yk-donem-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-5);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.yk-donem-deger {
  font-size: var(--font-lg);
  color: var(--text-primary);
}
.yk-form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.yk-form-satir {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  min-width: 0;
}
.yk-form-etiket {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-secondary);
}
.yk-input,
.yk-textarea {
  width: 100%;
}

/* --- Duyarlilik ------------------------------------------------------------- */
@media (max-width: 1100px) {
  .yk-kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .yk-grid-yan {
    grid-template-columns: minmax(0, 1fr);
  }
  .yk-mini-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 900px) {
  .yk-grid-iki {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (max-width: 640px) {
  .yonetici-kokpiti-sayfasi {
    --kpi-value-lg: 19px;
    --kpi-value: 15px;
    gap: var(--space-5);
    padding-bottom: var(--space-6);
  }
  .yonetici-kokpiti-sayfasi :deep(.page-header-actions .p-select) {
    min-height: var(--dokunma-hedef);
  }
  .yk-secim--ay,
  .yk-secim--yil {
    width: 112px;
  }
  .yk-ai-baslik {
    font-size: var(--font-sm);
  }
  /* Mobilde basliklar tek satirda kesilmesin; panel basligi ve KPI etiketi sarar. */
  .yonetici-kokpiti-sayfasi :deep(.panel-kart-ust) {
    flex-wrap: wrap;
    row-gap: var(--space-2);
  }
  .yonetici-kokpiti-sayfasi :deep(.panel-kart-baslik) {
    overflow: visible;
    white-space: normal;
    text-overflow: clip;
    line-height: 1.25;
  }
  .yk-kpi-grid :deep(.kpi-kart--premium .kpi-baslik) {
    display: -webkit-box;
    overflow: hidden;
    white-space: normal;
    text-overflow: clip;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    line-height: 1.25;
  }
  .yk-kpi-grid :deep(.kpi-kart--premium .kpi-ust) {
    align-items: flex-start;
  }
  .yk-ai-yorum {
    min-height: 0;
  }
  .yk-grid-yan,
  .yk-grid-iki {
    gap: var(--space-5);
  }
  .yk-grid-iki {
    gap: var(--space-3);
  }
  .yk-kpi-ek {
    gap: var(--space-1);
  }
  .yk-satir {
    padding: var(--space-3) var(--space-4);
  }
  .yk-chart-wrap {
    height: 220px;
  }
  .yk-chart-wrap--nakit {
    height: 190px;
  }
}
@media (max-width: 480px) {
  .yk-form-satir {
    grid-template-columns: minmax(0, 1fr);
  }
}
@media (prefers-reduced-motion: reduce) {
  .yk-ilerleme-dolgu {
    transition: none;
  }
}
@media print {
  .yonetici-kokpiti-sayfasi {
    max-width: none;
    padding: 0;
    /* Son panel + grafik 3. sayfada kalsin; 16px bosluk sayfa sinirina
       0,5px kalinca grafik tek basinaymis gibi 4. sayfaya tasiniyordu. */
    gap: 12px;
  }
  /* Grafik yuksekligi ekranda 220/190px; yazdirmada 160/140px ile rapor
     3 sayfada tamamlanir (4. sayfaya yalniz grafik tasmaz). */
  .yk-chart-wrap {
    height: 160px !important;
  }
  .yk-chart-wrap--nakit {
    height: 140px !important;
  }
}
</style>
