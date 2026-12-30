<template>
  <div class="avanslar-sayfasi">
    <PageHeader
      :title="t('avanslar.title')"
      :description="t('avanslar.altBaslik')"
      icon="pi pi-turkish-lira"
    >
      <template #actions>
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          :title="t('common.refresh')"
          text
          rounded
          :loading="yukleniyor || mahsupYukleniyor"
          data-test="avanslar-yenile"
          @click="yenile"
        />
      </template>
    </PageHeader>

    <div class="kpi-satiri">
      <template v-if="ozetIskelet">
        <div
          v-for="i in 4"
          :key="i"
          class="kpi-iskelet"
        >
          <SkeletonLoader height="92px" />
        </div>
      </template>
      <template v-else>
        <KpiKart
          :baslik="t('avanslar.kpiToplam')"
          :deger="ozet.toplamAdet || 0"
          ikon="pi pi-list"
          ton="bilgi"
          :para-birimi="false"
        >
          <template #alt>
            {{ t('avanslar.kpiToplamAlt', { tutar: formatCurrency(toplamTutar) }) }}
          </template>
        </KpiKart>
        <KpiKart
          :baslik="t('avanslar.kpiMusteriAvansi')"
          :deger="ozet.musteriAvansi || 0"
          ikon="pi pi-users"
          ton="basari"
        >
          <template #alt>
            {{ t('avanslar.kpiMusteriAvansiAlt') }}
          </template>
        </KpiKart>
        <KpiKart
          :baslik="t('avanslar.kpiTedarikciAvansi')"
          :deger="ozet.tedarikciAvansi || 0"
          ikon="pi pi-truck"
          ton="uyari"
        >
          <template #alt>
            {{ t('avanslar.kpiTedarikciAvansiAlt') }}
          </template>
        </KpiKart>
        <KpiKart
          :baslik="t('avanslar.kpiKullanilabilir')"
          :deger="ozet.toplamKalan || 0"
          ikon="pi pi-wallet"
          ton="vurgu"
        >
          <template #alt>
            {{ t('avanslar.kpiKullanilabilirAlt') }}
          </template>
        </KpiKart>
      </template>
    </div>

    <p
      class="sr-only"
      aria-live="polite"
    >
      {{ canliDuyuru }}
    </p>

    <div
      class="avans-arac filtre-kart"
      role="search"
      :aria-label="t('avanslar.filtreAra')"
    >
      <IconField class="filtre-arama">
        <InputIcon class="pi pi-search" />
        <InputText
          v-model="q"
          :placeholder="t('avanslar.aramaPlaceholder')"
          :aria-label="t('avanslar.aramaPlaceholder')"
          data-test="avanslar-arama"
          @input="aramaDegisti"
        />
      </IconField>

      <Select
        v-model="cariId"
        :options="cariSecenekleri"
        option-label="label"
        option-value="value"
        show-clear
        filter
        class="arac-secim"
        :placeholder="t('avanslar.cariFiltre')"
        :aria-label="t('avanslar.cariFiltre')"
        data-test="avanslar-cari-filtre"
        @change="filtreDegisti"
      />

      <span class="arac-bosluk" />

      <Button
        v-if="filtreVar"
        :label="t('avanslar.filtreTemizle')"
        icon="pi pi-filter-slash"
        text
        size="small"
        data-test="avanslar-filtre-temizle"
        @click="filtreTemizle"
      />
    </div>

    <TabView v-model:active-index="aktifSekme">
      <!-- 1) AÇIK AVANSLAR -->
      <TabPanel :header="t('avanslar.tabAcik')">
        <ListeDurumu
          v-if="listeHata"
          yuzey
          :hata="listeHata"
          :yeniden-dene="ozetYukle"
        />

        <div
          v-if="listeIskelet"
          class="tablo-iskelet"
          role="status"
          :aria-label="t('common.loading')"
        >
          <SkeletonLoader
            :count="6"
            height="46px"
          />
        </div>

        <div
          v-if="!listeIskelet && !(listeHata && !avanslar.length)"
          class="avanslar-masa"
        >
          <AppDataTable
            :value="avanslar"
            data-key="hareketId"
            striped-rows
            :paginator="false"
            gorunum-anahtari="avanslar-acik"
            :empty-message="filtreVar ? t('avanslar.filtreYok') : t('avanslar.empty')"
          >
            <template #empty>
              <EmptyState
                v-if="!yukleniyor"
                :message="filtreVar ? t('avanslar.filtreYok') : t('avanslar.empty')"
                :sub-message="filtreVar ? null : t('avanslar.emptyHint')"
                icon="pi pi-turkish-lira"
              />
            </template>

            <Column
              field="tarih"
              :header="t('avanslar.tabloTarih')"
              style="width: 120px"
            >
              <template #body="{ data }">
                {{ formatTarih(data.tarih) }}
              </template>
            </Column>

            <Column
              field="cariAd"
              :header="t('avanslar.tabloCari')"
            />

            <Column
              field="tur"
              :header="t('avanslar.tabloTur')"
              style="width: 170px"
            >
              <template #body="{ data }">
                <Tag
                  :value="turEtiketi(data.tur)"
                  :severity="turSeverity(data.tur)"
                />
              </template>
            </Column>

            <Column
              field="tutar"
              :header="t('avanslar.tabloTutar')"
              style="width: 130px"
            >
              <template #body="{ data }">
                <strong class="gizli-veri">{{ formatCurrency(data.tutar) }}</strong>
              </template>
            </Column>

            <Column
              field="kullanilan"
              :header="t('avanslar.tabloKullanilan')"
              style="width: 130px"
            >
              <template #body="{ data }">
                <span class="gizli-veri">{{ formatCurrency(data.kullanilan) }}</span>
              </template>
            </Column>

            <Column
              field="kalan"
              :header="t('avanslar.tabloKalan')"
              style="width: 130px"
            >
              <template #body="{ data }">
                <strong class="gizli-veri">{{ formatCurrency(data.kalan) }}</strong>
              </template>
            </Column>

            <Column
              field="aciklama"
              :header="t('avanslar.tabloAciklama')"
            >
              <template #body="{ data }">
                <span class="muted">{{ data.aciklama || '-' }}</span>
              </template>
            </Column>

            <Column
              v-if="yazabilir"
              :header="t('avanslar.tabloIslemler')"
              style="width: 140px"
            >
              <template #body="{ data }">
                <div class="islem-grup">
                  <Button
                    v-if="Number(data.kalan) > 0"
                    :label="t('avanslar.mahsupEt')"
                    icon="pi pi-check-circle"
                    size="small"
                    text
                    data-test="avans-mahsup-et"
                    @click="mahsupAc(data)"
                  />
                </div>
              </template>
            </Column>
          </AppDataTable>
        </div>

        <!-- Mobil kart görünümü -->
        <div
          v-if="!listeIskelet && !(listeHata && !avanslar.length)"
          class="avanslar-mobil"
        >
          <div
            v-if="!avanslar.length"
            class="liste-bos-kart"
          >
            <EmptyState
              :message="filtreVar ? t('avanslar.filtreYok') : t('avanslar.empty')"
              :sub-message="filtreVar ? null : t('avanslar.emptyHint')"
              icon="pi pi-turkish-lira"
            />
          </div>
          <div
            v-for="a in avanslar"
            :key="a.hareketId"
            class="avans-mobil-kart"
            data-test="avans-mobil-kart"
          >
            <div class="mobil-ust">
              <strong>{{ a.cariAd || '-' }}</strong>
              <Tag
                :value="turEtiketi(a.tur)"
                :severity="turSeverity(a.tur)"
              />
            </div>
            <div class="mobil-satir">
              <span class="mobil-tarih">{{ formatTarih(a.tarih) }}</span>
            </div>
            <div class="mobil-kutular">
              <div class="mobil-kutu">
                <span>{{ t('avanslar.tabloTutar') }}</span>
                <strong class="gizli-veri">{{ formatCurrency(a.tutar) }}</strong>
              </div>
              <div class="mobil-kutu">
                <span>{{ t('avanslar.tabloKullanilan') }}</span>
                <strong class="gizli-veri">{{ formatCurrency(a.kullanilan) }}</strong>
              </div>
              <div class="mobil-kutu">
                <span>{{ t('avanslar.tabloKalan') }}</span>
                <strong class="gizli-veri">{{ formatCurrency(a.kalan) }}</strong>
              </div>
            </div>
            <p
              v-if="a.aciklama"
              class="mobil-aciklama"
            >
              {{ a.aciklama }}
            </p>
            <div
              v-if="yazabilir && Number(a.kalan) > 0"
              class="mobil-alt"
            >
              <Button
                :label="t('avanslar.mahsupEt')"
                icon="pi pi-check-circle"
                size="small"
                data-test="avans-mobil-mahsup"
                @click="mahsupAc(a)"
              />
            </div>
          </div>
        </div>
      </TabPanel>

      <!-- 2) MAHSUP GEÇMİŞİ -->
      <TabPanel :header="t('avanslar.tabMahsup')">
        <ListeDurumu
          v-if="mahsupHata"
          yuzey
          :hata="mahsupHata"
          :yeniden-dene="mahsupYukle"
        />

        <div
          v-if="mahsupIskelet"
          class="tablo-iskelet"
          role="status"
          :aria-label="t('common.loading')"
        >
          <SkeletonLoader
            :count="6"
            height="46px"
          />
        </div>

        <div
          v-if="!mahsupIskelet && !(mahsupHata && !mahsuplar.length)"
          class="avanslar-masa"
        >
          <AppDataTable
            :value="mahsuplar"
            data-key="id"
            striped-rows
            :paginator="false"
            gorunum-anahtari="avanslar-mahsup"
            :empty-message="filtreVar ? t('avanslar.mahsupFiltreYok') : t('avanslar.mahsupEmpty')"
          >
            <template #empty>
              <EmptyState
                v-if="!mahsupYukleniyor"
                :message="filtreVar ? t('avanslar.mahsupFiltreYok') : t('avanslar.mahsupEmpty')"
                :sub-message="filtreVar ? null : t('avanslar.mahsupEmptyHint')"
                icon="pi pi-history"
              />
            </template>

            <Column
              field="tarih"
              :header="t('avanslar.tabloTarih')"
              style="width: 120px"
            >
              <template #body="{ data }">
                {{ formatTarih(data.tarih) }}
              </template>
            </Column>

            <Column
              field="cariAd"
              :header="t('avanslar.tabloCari')"
            />

            <Column
              field="faturaNo"
              :header="t('avanslar.tabloFatura')"
            >
              <template #body="{ data }">
                <div class="fatura-hucre">
                  <span>{{ data.faturaNo || `#${data.faturaId}` }}</span>
                  <Tag
                    :value="faturaTuruEtiketi(data.faturaTuru)"
                    :severity="data.faturaTuru === 'SATIS' ? 'info' : 'warn'"
                  />
                </div>
              </template>
            </Column>

            <Column
              field="tutar"
              :header="t('avanslar.tabloTutar')"
              style="width: 130px"
            >
              <template #body="{ data }">
                <strong class="gizli-veri">{{ formatCurrency(data.tutar) }}</strong>
              </template>
            </Column>

            <Column
              field="aciklama"
              :header="t('avanslar.tabloAciklama')"
            >
              <template #body="{ data }">
                <span class="muted">{{ data.aciklama || '-' }}</span>
              </template>
            </Column>

            <Column
              v-if="yazabilir"
              :header="t('avanslar.tabloIslemler')"
              style="width: 120px"
            >
              <template #body="{ data }">
                <div class="islem-grup">
                  <Button
                    icon="pi pi-ban"
                    severity="danger"
                    text
                    rounded
                    size="small"
                    :aria-label="t('avanslar.iptal')"
                    :title="t('avanslar.iptal')"
                    data-test="mahsup-iptal"
                    @click="mahsupIptalAc(data)"
                  />
                </div>
              </template>
            </Column>
          </AppDataTable>
        </div>

        <!-- Mobil kart görünümü -->
        <div
          v-if="!mahsupIskelet && !(mahsupHata && !mahsuplar.length)"
          class="avanslar-mobil"
        >
          <div
            v-if="!mahsuplar.length"
            class="liste-bos-kart"
          >
            <EmptyState
              :message="filtreVar ? t('avanslar.mahsupFiltreYok') : t('avanslar.mahsupEmpty')"
              :sub-message="filtreVar ? null : t('avanslar.mahsupEmptyHint')"
              icon="pi pi-history"
            />
          </div>
          <div
            v-for="m in mahsuplar"
            :key="m.id"
            class="mahsup-mobil-kart"
            data-test="mahsup-mobil-kart"
          >
            <div class="mobil-ust">
              <strong>{{ m.cariAd || '-' }}</strong>
              <Tag
                :value="faturaTuruEtiketi(m.faturaTuru)"
                :severity="m.faturaTuru === 'SATIS' ? 'info' : 'warn'"
              />
            </div>
            <div class="mobil-satir">
              <span class="mobil-tarih">{{ formatTarih(m.tarih) }}</span>
              <span class="mobil-fatura">{{ m.faturaNo || `#${m.faturaId}` }}</span>
            </div>
            <div class="mobil-alt">
              <strong class="gizli-veri">{{ formatCurrency(m.tutar) }}</strong>
              <Button
                v-if="yazabilir"
                icon="pi pi-ban"
                severity="danger"
                text
                rounded
                size="small"
                :aria-label="t('avanslar.iptal')"
                :title="t('avanslar.iptal')"
                data-test="mahsup-mobil-iptal"
                @click="mahsupIptalAc(m)"
              />
            </div>
            <p
              v-if="m.aciklama"
              class="mobil-aciklama"
            >
              {{ m.aciklama }}
            </p>
          </div>
        </div>
      </TabPanel>
    </TabView>

    <!-- Mahsup et dialog -->
    <AppDialog
      v-model:visible="mahsupDialog"
      :header="t('avanslar.mahsupBaslik')"
      modal
      size="lg"
      :draggable="false"
    >
      <dl
        v-if="mahsupAvans"
        class="detay-liste"
      >
        <div class="detay-satir">
          <dt>{{ t('avanslar.tabloCari') }}</dt>
          <dd>{{ mahsupAvans.cariAd || '-' }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('avanslar.tabloTur') }}</dt>
          <dd>{{ turEtiketi(mahsupAvans.tur) }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('avanslar.tabloTarih') }}</dt>
          <dd>{{ formatTarih(mahsupAvans.tarih) }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('avanslar.tabloTutar') }}</dt>
          <dd>{{ formatCurrency(mahsupAvans.tutar) }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('avanslar.tabloKullanilan') }}</dt>
          <dd>{{ formatCurrency(mahsupAvans.kullanilan) }}</dd>
        </div>
        <div class="detay-satir">
          <dt>{{ t('avanslar.tabloKalan') }}</dt>
          <dd><strong>{{ formatCurrency(mahsupAvans.kalan) }}</strong></dd>
        </div>
      </dl>

      <form
        class="mahsup-form"
        novalidate
        data-test="avans-mahsup-form"
        @submit.prevent="mahsupKaydet"
      >
        <FormField
          :label="t('avanslar.faturaSec')"
          required
          :error="faturaHatasi"
        >
          <template #default="{ id }">
            <Select
              v-model="mahsupForm.faturaId"
              :input-id="id"
              :options="faturaSecenekleri"
              option-label="label"
              option-value="value"
              filter
              :invalid="Boolean(faturaHatasi)"
              :placeholder="t('avanslar.faturaSecPlaceholder')"
              class="w-full"
              data-test="avans-fatura-sec"
            />
          </template>
        </FormField>

        <p
          v-if="!faturaSecenekleri.length"
          class="mahsup-not"
          data-test="avans-uygun-fatura-yok"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          {{ t('avanslar.uygunFaturaYok') }}
        </p>

        <div class="mahsup-form-grid">
          <FormField
            :label="t('avanslar.tutar')"
            required
            :error="tutarHatasi"
            :hint="t('avanslar.tutarIpucu')"
          >
            <template #default="{ id }">
              <InputNumber
                v-model="mahsupForm.tutar"
                :input-id="id"
                mode="decimal"
                :min="0.01"
                :max="maxTutar > 0 ? maxTutar : undefined"
                :min-fraction-digits="2"
                :max-fraction-digits="2"
                :invalid="Boolean(tutarHatasi)"
                class="w-full"
                data-test="avans-tutar"
              />
            </template>
          </FormField>

          <FormField
            :label="t('avanslar.tarih')"
            required
            :error="tarihHatasi"
          >
            <template #default="{ id }">
              <DatePicker
                v-model="mahsupForm.tarih"
                :input-id="id"
                date-format="dd.mm.yy"
                show-icon
                :invalid="Boolean(tarihHatasi)"
                class="w-full"
                data-test="avans-tarih"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="t('avanslar.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="mahsupForm.aciklama"
              rows="2"
              :maxlength="500"
              class="w-full"
              :placeholder="t('avanslar.aciklamaPlaceholder')"
              data-test="avans-aciklama"
            />
            <small class="karakter-sayaci">{{ aciklamaUzunluk }}/500</small>
          </template>
        </FormField>

        <div
          v-if="mahsupAvans"
          class="mahsup-onizleme"
          data-test="avans-onizleme"
        >
          <div class="onizleme-blok">
            <span class="onizleme-baslik">{{ t('avanslar.onizlemeAvans') }}</span>
            <div class="onizleme-satir">
              <span>{{ t('avanslar.once') }}</span>
              <strong>{{ formatCurrency(avansKalan) }}</strong>
            </div>
            <div class="onizleme-satir">
              <span>{{ t('avanslar.sonra') }}</span>
              <strong
                :class="avansSonrasi < 0 ? 'negatif' : 'pozitif'"
                data-test="avans-onizleme-avans-kalan"
              >{{ formatCurrency(avansSonrasi) }}</strong>
            </div>
          </div>
          <div
            v-if="seciliFatura"
            class="onizleme-blok"
          >
            <span class="onizleme-baslik">
              {{ t('avanslar.onizlemeFatura') }} · {{ seciliFatura.faturaNumarasi || `#${seciliFatura.id}` }}
            </span>
            <div class="onizleme-satir">
              <span>{{ t('avanslar.once') }}</span>
              <strong>{{ formatCurrency(faturaKalan) }}</strong>
            </div>
            <div class="onizleme-satir">
              <span>{{ t('avanslar.sonra') }}</span>
              <strong
                :class="faturaSonrasi < 0 ? 'negatif' : 'pozitif'"
                data-test="avans-onizleme-fatura-kalan"
              >{{ formatCurrency(faturaSonrasi) }}</strong>
            </div>
          </div>
        </div>

        <p
          v-if="mahsupGenelHata"
          class="mahsup-uyari"
          role="alert"
          data-test="avans-mahsup-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          {{ mahsupGenelHata }}
        </p>
      </form>

      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          text
          @click="mahsupDialog = false"
        />
        <Button
          :label="t('avanslar.mahsupGonder')"
          icon="pi pi-check"
          :loading="mahsupEdiliyor"
          :disabled="!mahsupGecerli"
          data-test="avans-mahsup-gonder"
          @click="mahsupKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { useConfirm } from 'primevue/useconfirm'
import { avansAPI, cariHesapAPI, faturaAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import FormField from '../components/FormField.vue'
import { formatCurrency, formatTarih, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const authStore = useAuthStore()

// Yazma yetkisi: Kasa/Tahsilat/Virman ekranlariyla ayni kapi (403 onlenir).
const yazabilir = computed(
  () =>
    authStore.isAdmin ||
    authStore.kullanici?.role === 'MUHASEBE' ||
    authStore.hasPermission('FINANS_WRITE')
)

// ---- Etiketler ----
const turEtiketi = (tur) => {
  if (tur === 'TAHSILAT') return t('avanslar.turMusteri')
  if (tur === 'ODEME') return t('avanslar.turTedarikci')
  return tur || '-'
}
const turSeverity = (tur) => (tur === 'TAHSILAT' ? 'info' : tur === 'ODEME' ? 'warn' : 'secondary')
const faturaTuruEtiketi = (tur) => {
  if (tur === 'SATIS') return t('avanslar.faturaTuruSatis')
  if (tur === 'ALIS') return t('avanslar.faturaTuruAlis')
  return tur || '-'
}

// ---- Ozet / liste ----
const ozet = ref({
  toplamAdet: 0,
  toplamKalan: 0,
  musteriAvansi: 0,
  tedarikciAvansi: 0
})
const avanslar = ref([])
const ozetYuklendi = ref(false)
const yukleniyor = ref(false)
const listeHata = ref(null)
const aktifSekme = ref(0)

const ozetIskelet = computed(() => !ozetYuklendi.value)
const listeIskelet = computed(() => yukleniyor.value && !avanslar.value.length)

const toplamTutar = computed(() => {
  if (ozet.value.toplamTutar != null) return Number(ozet.value.toplamTutar) || 0
  return avanslar.value.reduce((toplam, a) => toplam + (Number(a.tutar) || 0), 0)
})

// ---- Filtreler ----
const q = ref('')
const cariId = ref(null)
let aramaZaman = null

const filtreVar = computed(() => !!q.value?.trim() || cariId.value != null)

const filtreParams = () => {
  const p = {}
  if (q.value?.trim()) p.q = q.value.trim()
  if (cariId.value != null) p.cariId = cariId.value
  return p
}

const filtreDegisti = () => {
  ozetYukle()
  mahsupYukle()
}

const aramaDegisti = () => {
  if (aramaZaman) clearTimeout(aramaZaman)
  aramaZaman = setTimeout(filtreDegisti, 300)
}

const filtreTemizle = () => {
  q.value = ''
  cariId.value = null
  filtreDegisti()
}

// ---- Cariler ----
const cariler = ref([])

const carileriYukle = async () => {
  try {
    const r = await cariHesapAPI.getAll({ size: 500 })
    cariler.value = unwrapList(r)
  } catch {
    cariler.value = []
  }
}

const cariSecenekleri = computed(() =>
  cariler.value.map((c) => ({
    value: c.id,
    label: c.ad || `#${c.id}`
  }))
)

// ---- Faturalar ----
const faturalar = ref([])

const faturalariYukle = async () => {
  try {
    const r = await faturaAPI.getAll({ size: 500 })
    faturalar.value = unwrapList(r)
  } catch {
    faturalar.value = []
  }
}

// ---- Yukleme ----
const ozetYukle = async () => {
  yukleniyor.value = true
  listeHata.value = null
  try {
    const r = await avansAPI.ozet(filtreParams())
    const d = r?.data || {}
    avanslar.value = Array.isArray(d.avanslar) ? d.avanslar : []
    ozet.value = {
      toplamAdet: d.toplamAdet != null ? Number(d.toplamAdet) || 0 : avanslar.value.length,
      toplamKalan: Number(d.toplamKalan) || 0,
      musteriAvansi: Number(d.musteriAvansi) || 0,
      tedarikciAvansi: Number(d.tedarikciAvansi) || 0,
      ...(d.toplamTutar != null ? { toplamTutar: Number(d.toplamTutar) || 0 } : {})
    }
  } catch (err) {
    avanslar.value = []
    listeHata.value = err?.response?.data?.message || t('avanslar.listeHata')
    toastBildirim.hata(listeHata.value)
  } finally {
    yukleniyor.value = false
    ozetYuklendi.value = true
  }
}

const mahsuplar = ref([])
const mahsupYukleniyor = ref(false)
const mahsupHata = ref(null)
const mahsupIskelet = computed(() => mahsupYukleniyor.value && !mahsuplar.value.length)

const mahsupYukle = async () => {
  mahsupYukleniyor.value = true
  mahsupHata.value = null
  try {
    const params = {}
    if (cariId.value != null) params.cariId = cariId.value
    const r = await avansAPI.mahsuplar(params)
    mahsuplar.value = unwrapList(r)
  } catch (err) {
    mahsuplar.value = []
    mahsupHata.value = err?.response?.data?.message || t('avanslar.mahsupListeHata')
    toastBildirim.hata(mahsupHata.value)
  } finally {
    mahsupYukleniyor.value = false
  }
}

const yenile = () => {
  Promise.allSettled([ozetYukle(), mahsupYukle(), carileriYukle(), faturalariYukle()])
}

const canliDuyuru = computed(() => {
  if (yukleniyor.value || mahsupYukleniyor.value) return ''
  if (aktifSekme.value === 1) {
    return t('avanslar.mahsupKayitDuyuru', { gorunen: mahsuplar.value.length })
  }
  return t('avanslar.kayitDuyuru', { gorunen: avanslar.value.length })
})

// ---- Mahsup dialog ----
const mahsupDialog = ref(false)
const mahsupAvans = ref(null)
const mahsupDenendi = ref(false)
const mahsupEdiliyor = ref(false)
const mahsupGenelHata = ref('')

const bosMahsupForm = () => ({
  faturaId: null,
  tutar: null,
  tarih: new Date(),
  aciklama: ''
})
const mahsupForm = ref(bosMahsupForm())

const ayniCari = (fatura, avans) =>
  fatura?.cariHesapId != null &&
  avans?.cariId != null &&
  String(fatura.cariHesapId) === String(avans.cariId)

const uygunFaturalar = computed(() => {
  const avans = mahsupAvans.value
  if (!avans) return []
  const beklenenTur = avans.tur === 'TAHSILAT' ? 'SATIS' : 'ALIS'
  return faturalar.value.filter(
    (f) =>
      ayniCari(f, avans) &&
      f.tur === beklenenTur &&
      f.durum === 'KESILDI' &&
      !['ODENDI', 'IPTAL'].includes(f.odemeDurumu) &&
      Number(f.kalanTutar) > 0
  )
})

const faturaSecenekleri = computed(() =>
  uygunFaturalar.value.map((f) => ({
    value: f.id,
    label: t('avanslar.faturaSecenek', {
      no: f.faturaNumarasi || `#${f.id}`,
      tutar: formatCurrency(f.kalanTutar)
    })
  }))
)

const seciliFatura = computed(() => {
  if (mahsupForm.value.faturaId == null) return null
  return faturalar.value.find((f) => f.id === mahsupForm.value.faturaId) || null
})

const avansKalan = computed(() => Number(mahsupAvans.value?.kalan) || 0)
const faturaKalan = computed(() => Number(seciliFatura.value?.kalanTutar) || 0)
const maxTutar = computed(() => Math.min(avansKalan.value, faturaKalan.value))

const mahsupTutar = computed(() => {
  const v = Number(mahsupForm.value.tutar)
  return Number.isFinite(v) && v > 0 ? v : 0
})

const avansAsimi = computed(
  () => !!mahsupAvans.value && mahsupTutar.value > 0 && mahsupTutar.value > avansKalan.value + 0.000001
)
const faturaAsimi = computed(
  () => !!seciliFatura.value && mahsupTutar.value > 0 && mahsupTutar.value > faturaKalan.value + 0.000001
)

const tutarOndalikFazla = computed(() => {
  const v = mahsupForm.value.tutar
  if (v == null || v === '') return false
  const metin = String(v)
  if (/e[-+]/i.test(metin)) return true
  const parca = metin.split('.')
  return parca.length > 1 && parca[1].length > 2
})

const tutarHatasi = computed(() => {
  const v = mahsupForm.value.tutar
  if (mahsupDenendi.value && (v == null || v === '' || Number.isNaN(Number(v)))) {
    return t('avanslar.tutarZorunlu')
  }
  if (v != null && v !== '' && !Number.isNaN(Number(v))) {
    if (Number(v) <= 0) return t('avanslar.tutarGecerli')
    if (tutarOndalikFazla.value) return t('avanslar.tutarOndalik')
  }
  if (avansAsimi.value) return t('avanslar.tutarAvansAsim')
  if (faturaAsimi.value) return t('avanslar.tutarFaturaAsim')
  return ''
})

const faturaHatasi = computed(() =>
  mahsupDenendi.value && mahsupForm.value.faturaId == null ? t('avanslar.faturaSecZorunlu') : ''
)
const tarihHatasi = computed(() =>
  mahsupDenendi.value && !mahsupForm.value.tarih ? t('avanslar.tarihZorunlu') : ''
)

const mahsupGecerli = computed(() => {
  const f = mahsupForm.value
  if (!mahsupAvans.value || f.faturaId == null || !seciliFatura.value || !f.tarih) return false
  if (f.tutar == null || f.tutar === '' || !Number.isFinite(Number(f.tutar))) return false
  return (
    Number(f.tutar) > 0 &&
    !tutarOndalikFazla.value &&
    !avansAsimi.value &&
    !faturaAsimi.value
  )
})

const avansSonrasi = computed(() => avansKalan.value - mahsupTutar.value)
const faturaSonrasi = computed(() => faturaKalan.value - mahsupTutar.value)
const aciklamaUzunluk = computed(() => (mahsupForm.value.aciklama || '').length)

watch(
  () => mahsupForm.value.faturaId,
  (yeni) => {
    if (yeni == null) return
    const fatura = faturalar.value.find((f) => f.id === yeni)
    if (!fatura || !mahsupAvans.value) return
    const varsayilan = Math.min(avansKalan.value, Number(fatura.kalanTutar) || 0)
    mahsupForm.value.tutar = Number(Math.max(0, varsayilan).toFixed(2))
  }
)

const mahsupAc = (avans) => {
  if (!avans || !(Number(avans.kalan) > 0)) return
  mahsupAvans.value = avans
  mahsupForm.value = bosMahsupForm()
  mahsupDenendi.value = false
  mahsupGenelHata.value = ''
  mahsupDialog.value = true
  if (!faturalar.value.length) faturalariYukle()
}

const mahsupKaydet = async () => {
  if (mahsupEdiliyor.value) return
  mahsupDenendi.value = true
  mahsupGenelHata.value = ''
  if (!mahsupGecerli.value) {
    toastBildirim.uyari(t('avanslar.formGecersiz'))
    return
  }
  mahsupEdiliyor.value = true
  try {
    const tarihStr = getLocalDateString(mahsupForm.value.tarih)
    const payload = {
      avansHareketId: mahsupAvans.value.hareketId,
      faturaId: mahsupForm.value.faturaId,
      tutar: Number(mahsupForm.value.tutar),
      tarih: tarihStr,
      aciklama: (mahsupForm.value.aciklama || '').trim().slice(0, 500) || null
    }
    await avansAPI.mahsupEt(payload)
    toastBildirim.basarili(t('avanslar.mahsupBasarili'))
    mahsupDialog.value = false
    await Promise.allSettled([ozetYukle(), mahsupYukle()])
  } catch (err) {
    const mesaj = err?.response?.data?.message || err?.message || t('avanslar.mahsupHata')
    mahsupGenelHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    mahsupEdiliyor.value = false
  }
}

// ---- Mahsup iptal ----
const mahsupIptalAc = (kayit) => {
  if (!kayit || !yazabilir.value) return
  confirm.require({
    message: t('avanslar.iptalOnay'),
    header: t('avanslar.iptalBaslik'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('avanslar.iptal'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await avansAPI.mahsupIptal(kayit.id)
        toastBildirim.basarili(t('avanslar.mahsupIptalEdildi'))
        await Promise.allSettled([ozetYukle(), mahsupYukle()])
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('avanslar.mahsupIptalHata'))
      }
    },
    reject: () => {}
  })
}

onMounted(() => {
  Promise.allSettled([ozetYukle(), mahsupYukle(), carileriYukle(), faturalariYukle()])
})

onBeforeUnmount(() => {
  if (aramaZaman) clearTimeout(aramaZaman)
})
</script>

<style scoped>
.avanslar-sayfasi {
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
  border: 0;
}
.kpi-satiri {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: var(--space-5);
}
.kpi-iskelet {
  min-width: 0;
}
.avans-arac {
  margin-bottom: 0;
}
.avans-arac .arac-secim {
  min-width: 200px;
}
.filtre-arama {
  min-width: 220px;
  max-width: 320px;
  flex: 1 1 220px;
}
.arac-bosluk {
  flex: 1 1 auto;
}
.tablo-iskelet {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.avanslar-masa {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.fatura-hucre {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  min-width: 0;
}
.islem-grup {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
}
.avanslar-mobil {
  display: none;
}
.liste-bos-kart {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--elev-1);
}
.avans-mobil-kart,
.mahsup-mobil-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  box-shadow: var(--elev-1);
}
.mobil-ust,
.mobil-alt {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.mobil-ust strong {
  font-size: var(--font-lg);
  overflow-wrap: anywhere;
}
.mobil-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.mobil-tarih,
.mobil-fatura {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.mobil-kutular {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
}
.mobil-kutu {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.mobil-kutu span {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.mobil-kutu strong,
.mobil-alt strong {
  font-size: var(--font-md);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.mobil-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.mahsup-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.mahsup-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-2) var(--space-6);
}
.mahsup-form :deep(.form-field) {
  margin-bottom: 0;
}
.karakter-sayaci {
  display: block;
  text-align: right;
  font-size: var(--font-xs);
  color: var(--text-muted);
  margin-top: var(--space-1);
}
.mahsup-onizleme {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: var(--space-5);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}
.onizleme-blok {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.onizleme-baslik {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.onizleme-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.onizleme-satir strong {
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.pozitif {
  color: var(--success-text) !important;
}
.negatif {
  color: var(--danger-text) !important;
}
.mahsup-not {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--info-text);
  font-size: var(--font-md);
  line-height: 1.5;
}
.mahsup-uyari {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-md);
  line-height: 1.5;
}
.detay-liste {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: var(--space-3) var(--space-5);
  margin: 0;
}
.detay-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--border);
  min-width: 0;
}
.detay-satir dt {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
}
.detay-satir dd {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.muted {
  color: var(--text-muted);
}
.w-full {
  width: 100% !important;
}

@media (max-width: 768px) {
  .avanslar-masa {
    display: none;
  }
  .avanslar-mobil {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
  }
  .avans-arac .arac-secim,
  .avans-arac .filtre-arama {
    flex: 1 1 100%;
    max-width: none;
    min-width: 0;
  }
  .avans-arac .arac-bosluk {
    display: none;
  }
}
@media (max-width: 640px) {
  .mahsup-form-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 420px) {
  .mobil-kutular {
    grid-template-columns: 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .avanslar-sayfasi * {
    transition: none !important;
    animation: none !important;
  }
}
</style>
