<template>
  <div class="stoksayim-container">
    <PageHeader
      :title="t('stokSayim.title')"
      :subtitle="t('stokSayim.aciklama')"
      icon="pi pi-clipboard"
    >
      <template #actions>
        <div class="tarama-depo">
          <label for="stok-sayim-tarama-depo">{{ t('stokSayim.taramaDepo') }}</label>
          <Select
            v-model="taramaDepoId"
            input-id="stok-sayim-tarama-depo"
            :options="depoSecenekleri"
            option-label="ad"
            option-value="id"
            :placeholder="t('stokSayim.tumDepolar')"
            :aria-label="t('stokSayim.taramaDepo')"
            filter
            show-clear
            class="tarama-depo-select"
          />
        </div>
        <div class="tarama-adet">
          <label for="stok-sayim-tarama-adet">{{ t('stokSayim.taramaAdet') }}</label>
          <InputNumber
            v-model="taramaAdet"
            :min="1"
            input-id="stok-sayim-tarama-adet"
            class="adet-input"
          />
        </div>
        <Button
          :label="t('stokSayim.hizliSayim')"
          icon="pi pi-camera"
          class="p-button-outlined"
          @click="taramaModu = true"
        />
        <Button
          :label="t('stokSayim.yeniSayim')"
          icon="pi pi-plus"
          @click="dialogAc()"
        />
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          class="p-button-text p-button-sm"
          :loading="yukleniyor"
          @click="yukle"
        />
      </template>
    </PageHeader>

    <div class="kpi-satiri">
      <KpiKart
        :baslik="t('stokSayim.kpiToplam')"
        :deger="ozet.toplam"
        ikon="pi pi-clipboard"
        renk="var(--blue-500)"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('stokSayim.kpiTaslak')"
        :deger="ozet.taslak"
        ikon="pi pi-file-edit"
        renk="var(--slate-500)"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('stokSayim.kpiTamamlanan')"
        :deger="ozet.tamamlanan"
        ikon="pi pi-check-circle"
        renk="var(--emerald-500)"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('stokSayim.kpiFarkli')"
        :deger="ozet.farkli"
        ikon="pi pi-exclamation-triangle"
        renk="var(--red-500)"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('stokSayim.kpiBugun')"
        :deger="ozet.bugun"
        ikon="pi pi-calendar"
        renk="var(--violet-500)"
        :para-birimi="false"
      />
    </div>

    <div
      v-if="sonTaramalar.length"
      class="tarama-paneli"
      role="status"
      aria-live="polite"
    >
      <div class="tarama-paneli-baslik">
        <i class="pi pi-check-circle" />
        <span v-if="sonTaramalar[0].terazi">
          {{ t('stokSayim.teraziTarandi', {
            stok: sonTaramalar[0].ad,
            miktar: formatNumber(sonTaramalar[0].toplam),
            depo: depoAdi(sonTaramalar[0].depoId)
          }) }}
          <template v-if="sonTaramalar[0].pluKodu"> · PLU {{ sonTaramalar[0].pluKodu }}</template>
        </span>
        <span v-else>
          {{ t('stokSayim.tarananEklendi', {
            stok: sonTaramalar[0].ad,
            adet: sonTaramalar[0].adet,
            toplam: sonTaramalar[0].toplam
          }) }}
          · {{ depoAdi(sonTaramalar[0].depoId) }}
        </span>
      </div>
      <div class="tarama-chips">
        <Tag
          v-for="(tarama, i) in sonTaramalar"
          :key="i"
          :value="taramaEtiketi(tarama)"
          severity="success"
          class="tarama-chip"
        />
      </div>
    </div>

    <div class="sayim-arac">
      <IconField class="filtre-arama">
        <InputIcon class="pi pi-search" />
        <InputText
          v-model="filtreQ"
          :placeholder="t('stokSayim.aramaPlaceholder')"
          @input="filtreDegisti"
        />
      </IconField>
      <DatePicker
        v-model="filtreBaslangic"
        date-format="dd.mm.yy"
        show-icon
        :manual-input="false"
        class="filtre-tarih"
        :placeholder="t('stokSayim.baslangic')"
        @date-select="filtreDegisti"
      />
      <DatePicker
        v-model="filtreBitis"
        date-format="dd.mm.yy"
        show-icon
        :manual-input="false"
        class="filtre-tarih"
        :placeholder="t('stokSayim.bitis')"
        @date-select="filtreDegisti"
      />
      <Button
        v-if="filtreVar"
        :label="t('stokSayim.temizle')"
        icon="pi pi-filter-slash"
        class="p-button-text p-button-sm"
        @click="filtreTemizle"
      />
      <span class="arac-bosluk" />
      <Button
        :label="t('stokSayim.excel')"
        icon="pi pi-file-excel"
        outlined
        size="small"
        :loading="excelYukleniyor"
        @click="excelIndir"
      />
    </div>

    <div
      class="sayim-cipler"
      role="group"
      :aria-label="t('common.status')"
    >
      <button
        v-for="c in durumCipleri"
        :key="c.deger"
        type="button"
        class="sayim-cip"
        :class="{ aktif: filtreDurum === c.deger }"
        :aria-pressed="filtreDurum === c.deger"
        @click="cipUygula(c.deger)"
      >
        <i :class="c.ikon" /> {{ c.ad }}
      </button>
    </div>

    <ListeDurumu
      v-if="yuklemeHatasi"
      yuzey
      :hata="yuklemeHatasi"
      :yeniden-dene="yukle"
      class="sayim-hata"
      data-test="stok-sayim-hata"
    />

    <AppDataTable
      v-else
      :value="list"
      lazy
      :total-records="toplam"
      :rows="sayfaBoyutu"
      class="sayim-masa"
      striped-rows
      :loading="yukleniyor"
      :empty-message="filtreVar ? t('stokSayim.filtreBos') : t('stokSayim.veriYok')"
      @page="sayfaDegisti"
      @sort="siralaDegisti"
    >
      <Column
        field="tarih"
        :header="t('common.date')"
        sortable
      >
        <template #body="{ data }">
          {{ formatDate(data.tarih) }}
        </template>
      </Column>
      <Column
        field="stokAdi"
        :header="t('stokSayim.urun')"
        sortable
      />
      <Column
        field="depoId"
        :header="t('stokSayim.depoKolonu')"
      >
        <template #body="{ data }">
          <span :class="{ 'metin-soluk': !data.depoId }">{{ depoAdi(data.depoId) }}</span>
        </template>
      </Column>
      <Column
        field="beklenenMiktar"
        :header="t('stokSayim.beklenen')"
      >
        <template #body="{ data }">
          {{ formatNumber(data.beklenenMiktar) }}
        </template>
      </Column>
      <Column
        field="sayilanMiktar"
        :header="t('stokSayim.sayilan')"
      >
        <template #body="{ data }">
          {{ formatNumber(data.sayilanMiktar) }}
        </template>
      </Column>
      <Column
        field="fark"
        :header="t('stokSayim.fark')"
      >
        <template #body="{ data }">
          <span :class="(data.fark ?? data.sayilanMiktar - data.beklenenMiktar) >= 0 ? 'positive' : 'negative'">
            {{ formatNumber(data.fark ?? data.sayilanMiktar - data.beklenenMiktar) }}
          </span>
        </template>
      </Column>
      <Column
        field="durum"
        :header="t('common.status')"
      >
        <template #body="{ data }">
          <Tag
            :value="durumLabel(data.durum, t)"
            :severity="durumSeverity(data.durum)"
          />
        </template>
      </Column>
      <Column
        :header="t('stokSayim.islem')"
        style="width: 80px"
      >
        <template #body="{ data }">
          <SatirEylemleri
            :gorunur="{ duzenle: false, cogalt: false, sil: false }"
            :items="sayimAksiyonlari(data)"
          />
        </template>
      </Column>
    </AppDataTable>

    <!-- Mobil kart görünümü -->
    <div class="sayim-mobil">
      <div
        v-if="yukleniyor && !list.length"
        class="sayim-skeleton"
        role="status"
        :aria-label="t('common.loading')"
      >
        <SkeletonLoader
          :count="4"
          height="72px"
        />
      </div>
      <ListeDurumu
        v-else-if="yuklemeHatasi"
        yuzey
        :hata="yuklemeHatasi"
        :yeniden-dene="yukle"
        data-test="stok-sayim-mobil-hata"
      />
      <EmptyState
        v-else-if="!list.length"
        :message="filtreVar ? t('stokSayim.filtreBos') : t('stokSayim.veriYok')"
        icon="pi pi-clipboard"
      />
      <div
        v-for="s in list"
        :key="s.id"
        class="sayim-mobil-kart"
        role="button"
        tabindex="0"
        @click="detayAc(s)"
        @keydown.enter.self.prevent="detayAc(s)"
        @keydown.space.self.prevent="detayAc(s)"
      >
        <div class="smk-ust">
          <strong>{{ s.stokAdi }}</strong>
          <SatirEylemleri
            :gorunur="{ duzenle: false, cogalt: false, sil: false }"
            :items="sayimAksiyonlari(s)"
            @click.stop
          />
        </div>
        <div class="smk-taglar">
          <Tag
            :value="durumLabel(s.durum, t)"
            :severity="durumSeverity(s.durum)"
          />
          <span class="smk-tarih">{{ formatDate(s.tarih) }}</span>
        </div>
        <div class="smk-satir">
          <span>{{ t('stokSayim.beklenen') }}: <strong>{{ formatNumber(s.beklenenMiktar) }}</strong></span>
          <span>{{ t('stokSayim.sayilan') }}: <strong>{{ formatNumber(s.sayilanMiktar) }}</strong></span>
        </div>
        <div class="smk-satir">
          <span>{{ t('stokSayim.fark') }}:</span>
          <strong :class="Number(s.fark) >= 0 ? 'positive' : 'negative'">{{ formatNumber(s.fark) }}</strong>
        </div>
        <div class="smk-satir">
          <span>{{ t('stokSayim.depoKolonu') }}:</span>
          <span :class="{ 'metin-soluk': !s.depoId }">{{ depoAdi(s.depoId) }}</span>
        </div>
      </div>
    </div>

    <AppDialog
      v-model:visible="dialog"
      modal
      size="sm"
    >
      <template #header>
        <div class="dialog-baslik">
          <i class="pi pi-clipboard" />
          <span>{{ dialogHeader }}</span>
        </div>
      </template>
      <div class="form-grid">
        <div class="field">
          <label for="stok-sayim-tarih">{{ t('stokSayim.tarihZorunlu') }}</label><DatePicker
            v-model="form.tarih"
            input-id="stok-sayim-tarih"
            date-format="dd.mm.yy"
            class="w-full"
          />
        </div>
        <div class="field">
          <label for="stok-sayim-urun">{{ t('stokSayim.urunZorunlu') }}</label>
          <Dropdown
            v-model="form.stokId"
            input-id="stok-sayim-urun"
            :options="stokOnerileri"
            option-label="ad"
            option-value="id"
            :placeholder="t('stokSayim.urunSec')"
            class="w-full"
            filter
            filter-by="ad,stokKodu,barkod"
            @filter="stokAra"
            @change="onStokSec"
          />
        </div>
        <FormField :label="t('stokSayim.depo')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="form.depoId"
              :input-id="id"
              :aria-labelledby="etiketId"
              :options="depoSecenekleri"
              option-label="ad"
              option-value="id"
              :placeholder="t('stokSayim.depoPlaceholder')"
              filter
              show-clear
              class="w-full"
              @change="onDepoSec"
            />
          </template>
        </FormField>
        <FormField
          :label="t('stokSayim.beklenenMiktar')"
          :hint="form.depoId ? t('stokSayim.depoBeklenenIpucu') : ''"
        >
          <template #default="{ id, ipucuId }">
            <InputNumber
              v-model="form.beklenenMiktar"
              :input-id="id"
              :aria-describedby="form.depoId ? ipucuId : undefined"
              class="w-full"
              :min="0"
              disabled
            />
          </template>
        </FormField>
        <div class="field">
          <label for="stok-sayim-sayilan">{{ t('stokSayim.sayilanMiktarZorunlu') }}</label><InputNumber
            v-model="form.sayilanMiktar"
            class="w-full"
            :min="0"
            input-id="stok-sayim-sayilan"
          />
        </div>
        <div class="field">
          <label>{{ t('stokSayim.fark') }}</label>
          <span
            class="fark-deger"
            :class="{
              positive: formFark !== null && formFark >= 0,
              negative: formFark !== null && formFark < 0
            }"
          >
            {{ formFark === null ? '—' : formatNumber(formFark) }}
          </span>
        </div>
        <div class="field">
          <label for="stok-sayim-aciklama">{{ t('stokSayim.aciklamaAlani') }}</label>
          <Textarea
            id="stok-sayim-aciklama"
            v-model="form.aciklama"
            rows="2"
            auto-resize
            class="w-full"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="dialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          @click="kaydet"
        />
      </template>
    </AppDialog>
    <BarcodeScannerModal
      v-model:visible="taramaModu"
      @scan="barkodOkundu"
    />

    <StokSayimDetayDrawer
      v-model:visible="detayDrawer"
      :sayim="seciliSayim"
      :depo-adi-coz="depoAdi"
      @duzenle="drawerDuzenle"
      @tamamla="drawerTamamla"
      @iptal="drawerIptal"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { stokSayimAPI, excelAPI, depoAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useStokOnerileri } from '../composables/useStokOnerileri.js'
import { useI18n } from 'vue-i18n'
import { formatTarih as formatDate, getLocalDateString, durumLabel } from '../utils/format.js'
import BarcodeScannerModal from '../components/BarcodeScannerModal.vue'
import KpiKart from '../components/KpiKart.vue'
import SatirEylemleri from '../components/SatirEylemleri.vue'
import StokSayimDetayDrawer from '../components/StokSayimDetayDrawer.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import EmptyState from '../components/EmptyState.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import AppDialog from '../components/AppDialog.vue'
import FormField from '../components/FormField.vue'

const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const list = ref([])
const toplam = ref(0)
const sayfa = ref(0)
const SAYFA_BOYUTU_ANAHTAR = 'raspel_stok_sayim_sayfa_boyutu'
const sayfaBoyutu = ref(Number(localStorage.getItem(SAYFA_BOYUTU_ANAHTAR)) || 25)
const sirala = ref('tarih,desc')
const filtreQ = ref('')
const filtreDurum = ref('TUMU')
const filtreBaslangic = ref(null)
const filtreBitis = ref(null)
const excelYukleniyor = ref(false)
let aramaZaman = null
// Sayım ürün seçici sunucu aramalı. Önceden `stokAPI.getAll({ size: 5000 })`
// ile 5000 stok her sayfa açılışında çekiliyordu (uygulamadaki en büyük tek
// istek) ve 5000. stoktan sonrası seçilemiyordu.
const { oneriler: stokOnerileri, ara: stokAra, hemenAra: stokOnerileriYukle } = useStokOnerileri()
const yukleniyor = ref(false)
const yuklemeHatasi = ref(null)
const kaydediliyor = ref(false)
const dialog = ref(false)
const duzenleme = ref(false)
const taramaModu = ref(false)
const taramaAdet = ref(1)
const taramaDepoId = ref(null)
const sonTaramalar = ref([])
const detayDrawer = ref(false)
const seciliSayim = ref(null)
const form = ref({ tarih: new Date(), stokId: null, depoId: null, beklenenMiktar: 0, sayilanMiktar: 0, aciklama: '' })

// Sayım deposu: seçilmezse sayım toplam stok üzerinden yapılır (eski davranış).
// Tüm depolar bir kez yüklenir; ada çevirme pasif depolar için de çalışsın diye
// liste tam tutulur, seçeneklerde yalnız aktifler gösterilir.
const depolar = ref([])
const depoSecenekleri = computed(() => depolar.value.filter((d) => d.aktif !== false))

const depoYukle = async () => {
  try {
    const r = await depoAPI.getAll({ size: 200 })
    depolar.value = unwrapList(r)
  } catch {
    // Depo listesi alınamazsa sayım yine çalışır; seçim yapılamaz.
    depolar.value = []
  }
}

const depoAdi = (depoId) => {
  if (!depoId) return t('stokSayim.tumDepolar')
  return depolar.value.find((d) => d.id === depoId)?.ad || t('stokSayim.tumDepolar')
}

// Depo seçiliyken beklenen miktar sunucuda depo stoğundan hesaplanır; istemci
// tarafında bilinmediği için fark önizlemesi gösterilmez.
const formFark = computed(() => {
  if (form.value.depoId) return null
  return Number(form.value.sayilanMiktar || 0) - Number(form.value.beklenenMiktar || 0)
})

const beklenenDoldur = () => {
  if (form.value.depoId) {
    form.value.beklenenMiktar = null
    return
  }
  const stok = stokOnerileri.value.find((s) => s.id === form.value.stokId)
  form.value.beklenenMiktar = stok?.miktar ?? 0
}

const ozet = ref({ toplam: 0, taslak: 0, tamamlanan: 0, iptal: 0, farkli: 0, bugun: 0 })
const ozetYukle = async () => {
  try {
    const r = await stokSayimAPI.ozet()
    ozet.value = { ...ozet.value, ...(r.data || {}) }
  } catch {
    /* özet alınamazsa KPI sıfır kalır */
  }
}

const dialogHeader = computed(() => (duzenleme.value ? t('stokSayim.sayimDuzenle') : t('stokSayim.yeniSayim')))

const formatNumber = (v) => {
  if (v === null || v === undefined) return '0'
  return Number(v).toLocaleString('tr-TR', { maximumFractionDigits: 4 })
}

const durumSeverity = (d) => (d === 'TAMAMLANDI' ? 'success' : d === 'IPTAL' ? 'danger' : 'warn')

const tarihIso = (d) => {
  if (!d) return null
  const date = d instanceof Date ? d : new Date(d)
  if (Number.isNaN(date.getTime())) return null
  const ay = String(date.getMonth() + 1).padStart(2, '0')
  const gun = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${ay}-${gun}`
}

// Liste ve Excel'in paylaştığı filtre parametreleri.
const filtreParams = () => {
  const p = { page: sayfa.value, size: sayfaBoyutu.value, sort: sirala.value }
  if (filtreQ.value.trim()) p.q = filtreQ.value.trim()
  if (filtreDurum.value && filtreDurum.value !== 'TUMU') p.durum = filtreDurum.value
  if (filtreBaslangic.value) p.baslangic = tarihIso(filtreBaslangic.value)
  if (filtreBitis.value) p.bitis = tarihIso(filtreBitis.value)
  return p
}

const yukle = async () => {
  yukleniyor.value = true
  yuklemeHatasi.value = null
  try {
    const r = await stokSayimAPI.filtreli(filtreParams())
    list.value = r.data?.content || []
    toplam.value = r.data?.totalElements ?? list.value.length
  } catch (err) {
    list.value = []
    toplam.value = 0
    yuklemeHatasi.value = err?.response?.data?.message || t('stokSayim.hataYukleme')
    toastBildirim.hata(err?.response?.data?.message || t('stokSayim.hataYukleme'))
  } finally {
    yukleniyor.value = false
  }
  ozetYukle()
}

const durumCipleri = computed(() => [
  { deger: 'TUMU', ad: t('stokSayim.cipTumu'), ikon: 'pi pi-list' },
  { deger: 'TASLAK', ad: t('common.durumTaslak'), ikon: 'pi pi-file-edit' },
  { deger: 'TAMAMLANDI', ad: t('common.durumTamamlandi'), ikon: 'pi pi-check-circle' },
  { deger: 'IPTAL', ad: t('common.durumIptal'), ikon: 'pi pi-times-circle' }
])

const filtreVar = computed(
  () =>
    !!filtreQ.value.trim() ||
    (filtreDurum.value && filtreDurum.value !== 'TUMU') ||
    !!filtreBaslangic.value ||
    !!filtreBitis.value
)

const filtreDegisti = () => {
  if (aramaZaman) clearTimeout(aramaZaman)
  aramaZaman = setTimeout(() => {
    sayfa.value = 0
    yukle()
  }, 300)
}

const cipUygula = (deger) => {
  filtreDurum.value = deger
  sayfa.value = 0
  yukle()
}

const filtreTemizle = () => {
  filtreQ.value = ''
  filtreDurum.value = 'TUMU'
  filtreBaslangic.value = null
  filtreBitis.value = null
  sayfa.value = 0
  yukle()
}

const sayfaDegisti = (e) => {
  sayfa.value = e.page
  sayfaBoyutu.value = e.rows
  localStorage.setItem(SAYFA_BOYUTU_ANAHTAR, String(e.rows))
  yukle()
}

const siralaDegisti = (e) => {
  const yon = e.sortOrder === 1 ? 'asc' : 'desc'
  sirala.value = `${e.sortField},${yon}`
  sayfa.value = 0
  yukle()
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const params = filtreParams()
    delete params.page
    delete params.size
    delete params.sort
    const res = await excelAPI.stokSayim(params)
    const url = window.URL.createObjectURL(
      new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    )
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `stok-sayim-${new Date().toISOString().slice(0, 10)}.xlsx`)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toastBildirim.basarili(t('stokSayim.excelIndirildi'))
  } catch {
    toastBildirim.hata(t('stokSayim.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}

onMounted(async () => {
  // Dropdown ilk açılışta boş görünmesin diye ilk sayfa bir kez çekilir.
  stokOnerileriYukle()
  await Promise.all([depoYukle(), yukle()])
})

const taramaEtiketi = (tarama) => {
  const temel = `${tarama.ad}: ${formatNumber(tarama.toplam)}`
  const parcalar = []
  if (tarama.terazi) parcalar.push(t('stokSayim.teraziRozeti'))
  if (tarama.pluKodu) parcalar.push(`PLU ${tarama.pluKodu}`)
  if (tarama.depoId) parcalar.push(depoAdi(tarama.depoId))
  return parcalar.length ? `${temel} · ${parcalar.join(' · ')}` : temel
}

const barkodOkundu = async (kod) => {
  try {
    const payload = { barkod: kod, adet: taramaAdet.value }
    if (taramaDepoId.value != null) payload.depoId = taramaDepoId.value
    const res = await stokSayimAPI.tara(payload)
    const sayim = res.data || {}
    const kayit = {
      ad: sayim.stokAdi || kod,
      adet: taramaAdet.value,
      toplam: sayim.sayilanMiktar,
      depoId: sayim.depoId ?? taramaDepoId.value ?? null,
      terazi: Boolean(sayim.terazi),
      pluKodu: sayim.pluKodu || ''
    }
    sonTaramalar.value.unshift(kayit)
    if (sonTaramalar.value.length > 6) sonTaramalar.value.length = 6
    toastBildirim.basarili(
      kayit.terazi
        ? t('stokSayim.teraziTarandi', {
            stok: kayit.ad,
            miktar: formatNumber(kayit.toplam),
            depo: depoAdi(kayit.depoId)
          })
        : t('stokSayim.tarananEklendi', { stok: kayit.ad, adet: kayit.adet, toplam: kayit.toplam })
    )
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('stokSayim.barkodBulunamadi'))
  }
}

const dialogAc = (data) => {
  duzenleme.value = !!data
  form.value = data
    ? {
        ...data,
        depoId: data.depoId ?? null,
        tarih: data.tarih ? new Date(data.tarih) : new Date(),
        aciklama: data.aciklama || ''
      }
    : {
        tarih: new Date(),
        stokId: null,
        depoId: null,
        beklenenMiktar: 0,
        sayilanMiktar: 0,
        aciklama: ''
      }
  dialog.value = true
}

// Depo seçilmediyse beklenen miktar toplam stoktan gelir (eski davranış).
const onStokSec = () => {
  beklenenDoldur()
}

// Depo seçimi beklenen miktarın kaynağını değiştirir; önceki değer yanıltmasın.
const onDepoSec = () => {
  beklenenDoldur()
}

const kaydet = async () => {
  if (!form.value.tarih) {
    toastBildirim.uyari(t('stokSayim.tarihZorunlu'))
    return
  }
  if (!form.value.stokId) {
    toastBildirim.uyari(t('stokSayim.urunZorunlu'))
    return
  }
  if (form.value.sayilanMiktar == null || Number(form.value.sayilanMiktar) < 0) {
    toastBildirim.uyari(t('stokSayim.sayilanNegatifOlamaz'))
    return
  }
  kaydediliyor.value = true
  try {
    const payload = {
      ...form.value,
      tarih: getLocalDateString(form.value.tarih)
    }
    // Depo seçiliyken beklenen miktar sunucuda depo stoğundan hesaplanır;
    // istemciden gönderilen değer kullanılmaz (yanlış fark yazılmasın).
    if (payload.depoId) delete payload.beklenenMiktar
    if (duzenleme.value) {
      await stokSayimAPI.update(form.value.id, payload)
      toastBildirim.basarili(t('stokSayim.guncellendi'))
    } else {
      await stokSayimAPI.create(payload)
      toastBildirim.basarili(t('stokSayim.olusturuldu'))
    }
    dialog.value = false
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('stokSayim.islemBasarisiz'))
  }
  kaydediliyor.value = false
}

// ⋮ satır menüsü: detay + duruma göre işlemler.
const sayimAksiyonlari = (d) => {
  const items = [{ etiket: t('stokSayim.detay'), ikon: 'pi pi-search', islem: () => detayAc(d) }]
  if (d.durum === 'TASLAK') {
    items.push({ etiket: t('common.edit'), ikon: 'pi pi-pencil', islem: () => dialogAc(d) })
  }
  if (d.durum !== 'TAMAMLANDI') {
    items.push({ etiket: t('stokSayim.tamamla'), ikon: 'pi pi-check-circle', islem: () => durumGuncelle(d, 'TAMAMLANDI') })
  }
  if (d.durum !== 'IPTAL') {
    items.push({ etiket: t('common.cancel'), ikon: 'pi pi-times-circle', sinif: 'eylem-sil', islem: () => durumGuncelle(d, 'IPTAL') })
  }
  if (d.durum !== 'TAMAMLANDI') {
    items.push({ etiket: t('common.delete'), ikon: 'pi pi-trash', sinif: 'eylem-sil', islem: () => sil(d) })
  }
  return items
}

const detayAc = (d) => {
  seciliSayim.value = d
  detayDrawer.value = true
}
const drawerDuzenle = (d) => {
  detayDrawer.value = false
  dialogAc(d)
}
const drawerTamamla = (d) => {
  detayDrawer.value = false
  durumGuncelle(d, 'TAMAMLANDI')
}
const drawerIptal = (d) => {
  detayDrawer.value = false
  durumGuncelle(d, 'IPTAL')
}

const durumGuncelle = async (data, durum) => {
  // Stok ve cari etkisi olan durumlar onay ister (yanlis tikla stok degismesin).
  if (durum === 'TAMAMLANDI' || (data.durum === 'TAMAMLANDI' && durum !== 'TAMAMLANDI')) {
    confirm.require({
      message: durum === 'TAMAMLANDI'
        ? t('stokSayim.tamamlaOnayMesaj')
        : t('stokSayim.geriAlOnayMesaj'),
      header: t('common.onay'),
      icon: 'pi pi-exclamation-triangle',
      acceptLabel: t('common.evet'),
      rejectLabel: t('common.vazgec'),
      accept: () => durumUygula(data, durum)
    })
    return
  }
  await durumUygula(data, durum)
}

const durumUygula = async (data, durum) => {
  try {
    await stokSayimAPI.durumGuncelle(data.id, durum)
    await yukle()
    toastBildirim.basarili(t('stokSayim.durumGuncellendi', { durum: durumLabel(durum, t) }))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('stokSayim.durumHata'))
  }
}

const sil = (data) => {
  confirm.require({
    message: t('stokSayim.silOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await stokSayimAPI.delete(data.id)
        await yukle()
        toastBildirim.basarili(t('stokSayim.silindi'))
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('stokSayim.silmeBasarisiz'))
      }
    }
  })
}
</script>

<style scoped>
.dialog-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 700;
  font-size: var(--font-15);
}
.dialog-baslik i {
  color: var(--accent-text);
}
.stoksayim-container {
  padding: 0;
}
.kpi-satiri {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}
.sayim-arac {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.filtre-arama {
  min-width: 220px;
  flex: 1 1 220px;
  max-width: 320px;
}
.filtre-tarih {
  min-width: 150px;
}
.arac-bosluk {
  flex: 1 1 auto;
}
.sayim-cipler {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.sayim-cip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-12-5);
  font-weight: 600;
  cursor: pointer;
  transition: all var(--dur-base, 0.2s) var(--ease-standard, ease);
}
.sayim-cip:hover {
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.sayim-cip.aktif {
  background: var(--accent-soft, color-mix(in srgb, var(--amber-500) 16%, transparent));
  border-color: var(--accent-border, color-mix(in srgb, var(--amber-500) 50%, transparent));
  color: var(--accent-text);
}
.sayim-cip i {
  font-size: var(--font-xs);
}
.sayim-mobil {
  display: none;
}
.sayim-skeleton {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.sayim-mobil-kart {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  background: var(--bg-card);
  cursor: pointer;
}
.sayim-mobil-kart:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.smk-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.smk-ust strong {
  font-size: var(--font-13-5);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.smk-taglar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.smk-tarih {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.smk-satir {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  font-size: var(--font-12-5);
  color: var(--text-secondary);
}

@media (max-width: 768px) {
  /* AppDataTable `class`'i kendi DataTable köküne ilettiği için (v-bind="$attrs")
     o elemanda bu bileşenin scope id'si yok; scoped `.sayim-masa` hiç
     eşleşmiyordu ve mobilde hem tablo hem kart görünüyordu. `:deep` ile
     ata scope id'si üzerinden hedeflenir. */
  :deep(.sayim-masa) {
    display: none;
  }
  .sayim-mobil {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .sayim-arac .filtre-arama,
  .sayim-arac .filtre-tarih {
    min-width: 0;
    max-width: none;
    flex: 1 1 100%;
  }
}

@media (prefers-reduced-motion: reduce) {
  .sayim-cip {
    transition: none;
  }
}
.sayfa-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 12px;
}
.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.tarama-depo {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.tarama-depo-select {
  min-width: 160px;
}
.tarama-depo-select :deep(.p-select) {
  min-height: var(--dokunma-hedef);
}
@media (max-width: 640px) {
  .tarama-depo {
    flex-direction: column;
    align-items: stretch;
    gap: var(--space-1);
    width: 100%;
  }
  .tarama-depo-select {
    width: 100%;
    min-width: 0;
  }
}
.tarama-adet {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-secondary);
}
.adet-input {
  width: 90px;
}
.tarama-paneli {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 10px 14px;
  margin-bottom: 16px;
  background: color-mix(in srgb, var(--green-400) 8%, transparent);
  border: 1px solid color-mix(in srgb, var(--green-400) 35%, transparent);
  border-radius: var(--radius-md);
}
.tarama-paneli-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--green-400);
}
.tarama-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.tarama-chip {
  margin: 0;
}
.form-grid {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
/* FormField kendi alt boşluğunu taşır; grid zaten aralık veriyor. */
.form-grid :deep(.form-field) {
  margin-bottom: 0;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.field label {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-secondary);
}
.fark-deger {
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
}
.metin-soluk {
  color: var(--text-muted);
}
.w-full {
  width: 100%;
}
.positive {
  color: var(--success-on-soft);
}
.negative {
  color: var(--danger-on-soft);
}
</style>
