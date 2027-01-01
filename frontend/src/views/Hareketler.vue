<template>
  <div class="hareketler-container">
    <PageHeader
      :title="t('hareketler.title')"
      icon="pi pi-chart-line"
    />

    <Toolbar class="toolbar">
      <template #start>
        <Button
          :label="t('hareketler.yeniHareket')"
          icon="pi pi-plus"
          @click="openDialog"
        />
      </template>
      <template #end>
        <Button
          :label="t('hareketler.excel')"
          icon="pi pi-file-excel"
          class="p-button-sm p-button-outlined"
          @click="excelIndir"
        />
        <Button
          :label="t('hareketler.csv')"
          icon="pi pi-download"
          class="p-button-sm p-button-outlined"
          @click="csvExport"
        />
      </template>
    </Toolbar>

    <!-- Kompakt filtre karti: tarih hizli secim + aralik + temizle -->
    <div class="filtre-kart hareket-filtre-cubugu">
      <TarihHizliSecim v-model="tarihAraligi" />
      <span class="filtre-ayrac" />
      <DatePicker
        v-model="filtreBaslangic"
        :placeholder="t('hareketler.baslangic')"
        date-format="dd.mm.yy"
        class="filter-date"
        @update:model-value="filtrele"
      />
      <DatePicker
        v-model="filtreBitis"
        :placeholder="t('hareketler.bitis')"
        date-format="dd.mm.yy"
        class="filter-date"
        @update:model-value="filtrele"
      />
      <span class="filtre-bosluk" />
      <Button
        v-if="filtreBaslangic || filtreBitis"
        :label="t('hareketler.filtreyiTemizle')"
        icon="pi pi-times"
        class="p-button-text p-button-sm"
        @click="filtreTemizle"
      />
    </div>

    <TarihAraligiUyarisi
      :baslangic="filtreBaslangic"
      :bitis="filtreBitis"
    />

    <div
      v-if="loading"
      class="loading"
    >
      <p><i class="pi pi-spin pi-spinner" /> {{ t('common.loading') }}</p>
    </div>

    <div
      v-if="!loading"
      class="table-container"
    >
      <AppDataTable
        v-model:selection="selectedItems"
        selection-mode="multiple"
        :value="gorunenHareketler"
        striped-rows
        :rows="10"
        :paginator="true"
        paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
        :rows-per-page-options="[10, 20, 50]"
        :current-page-report-template="'{first} - {last} ({totalRecords} ' + $t('common.recordsWord') + ')'"
        gorunum-anahtari="hareketler"
      >
        <Column
          field="cariHesapAd"
          :header="t('hareketler.cariHesap')"
          style="width: 200px"
        />
        <Column
          field="tur"
          :header="t('hareketler.tur')"
          style="width: 100px"
        >
          <template #body="slotProps">
            <span
              :class="['badge', hareketBadgeSinifi(slotProps.data.tur)]"
            >
              {{ hareketTuruEtiketi(slotProps.data.tur) }}
            </span>
          </template>
        </Column>
        <Column
          field="odemeSekli"
          :header="t('hareketler.odemeSekli')"
          style="width: 120px"
        >
          <template #body="slotProps">
            <span v-if="slotProps.data.odemeSekli">{{ odemeSekliLabel(slotProps.data.odemeSekli) }}</span>
            <span
              v-else
              class="muted"
            >-</span>
          </template>
        </Column>
        <Column
          field="tutar"
          :header="t('common.amount')"
          style="width: 120px"
        >
          <template #body="slotProps">
            <span :class="cariTutarSinifi(slotProps.data.tur)">
              {{ cariTutarIsareti(slotProps.data.tur) }}{{ formatCurrency(slotProps.data.tutar) }}
            </span>
          </template>
        </Column>
        <Column
          field="hareketTarihi"
          :header="t('common.date')"
          style="width: 120px"
        >
          <template #body="slotProps">
            {{ formatDate(slotProps.data.hareketTarihi) }}
          </template>
        </Column>
        <Column
          field="aciklama"
          :header="t('common.description')"
        />
        <Column
          :header="t('common.actions')"
          style="width: 80px"
        >
          <template #body="slotProps">
            <!-- Uygulama geneli desen: tek "..." menusu. Once 3 satir ici ikon
                 (pencil/ban/trash) 140px'e sikisiyor ve aria-label'siz kaliyordu.
                 Kaynaktan otomatik uretilen defter satirlari (kaynakTip dolu)
                 backend'de duzenlenemez/silinemez; onlarda aksiyon menusu
                 gosterilmez, kilit simgesi kaynagi isaret eder. -->
            <SatirEylemleri
              v-if="!otomatikHareket(slotProps.data)"
              :gorunur="{ duzenle: false, cogalt: false, sil: false }"
              :items="hareketEylemleri(slotProps.data)"
            />
            <span
              v-else
              class="otomatik-rozet"
              :title="t('hareketler.otomatikSatirAciklama')"
            >
              <i
                class="pi pi-lock"
                role="img"
                :aria-label="t('hareketler.otomatikSatir')"
              />
            </span>
          </template>
        </Column>
        <template #batch-actions>
          <Button
            :label="t('hareketler.secilenleriSil')"
            icon="pi pi-trash"
            class="p-button-danger p-button-sm"
            :loading="topluSiliniyor"
            @click="topluSil()"
          />
        </template>
        <template #empty>
          <EmptyState
            v-if="gorunenHareketler.length === 0"
            :message="t('hareketler.empty')"
            :sub-message="t('hareketler.emptyHint')"
            icon="pi pi-sync"
            :action-label="t('hareketler.yeniHareket')"
            action-icon="pi pi-plus"
            @action="openDialog"
          />
        </template>
      </AppDataTable>
    </div>

    <!-- Hareket Ekleme/Düzenleme Dialog -->
    <AppDialog
      v-model:visible="showDialog"
      :header="editingId ? t('hareketler.duzenle') : t('hareketler.yeniEkle')"
      modal
      size="sm"
    >
      <div class="form-group">
        <label for="cariHesapId">{{ t('hareketler.cariHesapZorunlu') }}</label>
        <Dropdown
          id="cariHesapId"
          v-model="form.cariHesapId"
          :options="cariHesapSecenekleri"
          option-label="ad"
          option-value="id"
          :placeholder="t('hareketler.cariHesapSeciniz')"
          class="w-full"
          filter
          filter-by="ad,vergiNumarasi,telefon"
          :loading="cariSecenekleriYukleniyor"
          @filter="cariAra"
        />
      </div>

      <div class="form-group">
        <label for="tur">{{ t('hareketler.hareketTuruZorunlu') }}</label>
        <Dropdown
          id="tur"
          v-model="form.tur"
          :options="hareketTurleri"
          option-label="label"
          option-value="value"
          :placeholder="t('hareketler.hareketTuruSeciniz')"
          class="w-full"
        />
      </div>

      <div class="form-group">
        <label for="odemeSekli">{{ t('hareketler.odemeSekli') }}</label>
        <Dropdown
          id="odemeSekli"
          v-model="form.odemeSekli"
          :options="odemeSekliSecenekleri"
          option-label="label"
          option-value="value"
          :placeholder="t('hareketler.odemeSekliSeciniz')"
          class="w-full"
        />
      </div>

      <div class="form-group">
        <label for="tutar">{{ t('hareketler.tutarZorunlu') }}</label>
        <InputNumber
          id="tutar"
          v-model="form.tutar"
          :use-grouping="false"
          :min-fraction-digits="2"
          :max-fraction-digits="2"
          placeholder="0,00"
          class="w-full"
        />
      </div>

      <div class="form-group">
        <label for="hareketTarihi">{{ t('hareketler.hareketTarihiZorunlu') }}</label>
        <DatePicker
          id="hareketTarihi"
          v-model="form.hareketTarihi"
          date-format="dd.mm.yy"
          class="w-full"
        />
      </div>

      <div
        v-if="form.cariHesapId && form.tur !== 'BORC' && (faturaSecenekleri.length > 0 || faturalarYukleniyor)"
        class="form-group"
      >
        <label for="faturaId">{{ t('hareketler.bagliFatura') }}</label>
        <Dropdown
          id="faturaId"
          v-model="form.faturaId"
          :options="faturaSecenekleri"
          option-label="faturaNumarasi"
          option-value="id"
          :placeholder="t('hareketler.faturaSecinPlaceholder')"
          class="w-full"
          :show-clear="true"
          :loading="faturalarYukleniyor"
        />
        <small class="fatura-ipucu">{{ t('hareketler.faturaIpucu') }}</small>
      </div>

      <div class="form-group">
        <label for="aciklama">{{ t('common.description') }}</label>
        <Textarea
          id="aciklama"
          v-model="form.aciklama"
          :placeholder="t('hareketler.aciklamaPlaceholder')"
          rows="3"
          class="w-full"
        />
      </div>

      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="closeDialog"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="saving"
          @click="saveHareket"
        />
      </template>
    </AppDialog>

    <Message
      v-if="error"
      severity="error"
      :text="error"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useCariOnerileri } from '../composables/useCariOnerileri.js'
import { useHareketStore } from '../stores/hareketStore.js'
import { hareketAPI, faturaAPI, excelAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import SatirEylemleri from '../components/SatirEylemleri.vue'
import TarihHizliSecim from '../components/TarihHizliSecim.vue'
import AppDialog from '../components/AppDialog.vue'
import { formatCurrency, getLocalDateString } from '../utils/format.js'
import {
  CARI_TUR_ANAHTARLARI,
  cariRozetSinifi,
  cariTurKodu,
  cariTutarIsareti,
  cariTutarSinifi,
  otomatikHareket
} from '../utils/cariDefter.js'
import { useI18n } from 'vue-i18n'

const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const hareketStore = useHareketStore()
const route = useRoute()
const { t } = useI18n()

// Kaynaktan gelen cari filtresi (or. Banka Mutabakati > Kaynaga git).
const cariHesapIdFiltresi = computed(() => {
  const ham = route?.query?.cariHesapId
  const deger = Array.isArray(ham) ? ham[0] : ham
  return deger != null && deger !== '' ? String(deger) : ''
})

const showDialog = ref(false)
const loading = ref(false)
const saving = ref(false)
const error = ref(null)
const editingId = ref(null)
const tumHareketler = ref([])
// URL'deki cariHesapId filtresi istemci tarafinda da uygulanir (eski API yanitlari).
const gorunenHareketler = computed(() => {
  if (!cariHesapIdFiltresi.value) return tumHareketler.value
  return tumHareketler.value.filter((h) => String(h.cariHesapId) === cariHesapIdFiltresi.value)
})
const filtreBaslangic = ref(null)
const filtreBitis = ref(null)
const tarihAraligi = ref(null)
const selectedItems = ref([])
const topluSiliniyor = ref(false)
let aramaZaman = null
onUnmounted(() => {
  if (aramaZaman) clearTimeout(aramaZaman)
})

watch(tarihAraligi, (v) => {
  if (v && v.length === 2 && v[0] && v[1]) {
    filtreBaslangic.value = v[0]
    filtreBitis.value = v[1]
    filtrele()
  } else if (!v || v.length === 0) {
    filtreTemizle()
  }
})

const form = ref({
  cariHesapId: null,
  tur: '',
  odemeSekli: null,
  tutar: null,
  hareketTarihi: new Date(),
  aciklama: '',
  faturaId: null
})

const faturaSecenekleri = ref([])
const faturalarYukleniyor = ref(false)

const seciliCariFaturalariYukle = async (cariHesapId) => {
  faturaSecenekleri.value = []
  if (!cariHesapId) return
  faturalarYukleniyor.value = true
  try {
    // Cariye ozel uç; /faturalar cariHesapId parametresini yok sayiyordu.
    const r = await faturaAPI.cariFaturalari(cariHesapId)
    const faturalar = Array.isArray(r.data?.content) ? r.data.content : Array.isArray(r.data) ? r.data : []
    faturaSecenekleri.value = faturalar.filter(
      (f) => f.durum === 'KESILDI' && (f.kalanTutar || 0) > 0
    )
  } catch {
    faturaSecenekleri.value = []
  } finally {
    faturalarYukleniyor.value = false
  }
}

watch(() => form.value.cariHesapId, (yeni) => {
  form.value.faturaId = null
  seciliCariFaturalariYukle(yeni)
})

const hareketTurleri = computed(() => [
  { label: t('hareketler.tahsilat'), value: 'TAHSILAT' },
  { label: t('hareketler.odeme'), value: 'ODEME' },
  { label: t('hareketler.borclandirma'), value: 'BORC' }
])

const hareketTuruEtiketi = (tur) => {
  const kod = cariTurKodu(tur)
  const anahtar = CARI_TUR_ANAHTARLARI[kod]
  return anahtar ? t(`hareketler.${anahtar}`) : kod || '-'
}
// Borçlandırma ayrı (uyarı) rengiyle kalır; ALACAK alacak yönü olduğu için
// tahsilat rengini alır. Satırın kendi türü yalnızca bu rozet için ayrışır,
// tutar işareti ise ortak yön kuralından gelir.
const hareketBadgeSinifi = (tur) =>
  cariTurKodu(tur) === 'BORC' ? 'borclandirma' : cariRozetSinifi(tur)

const odemeSekliSecenekleri = computed(() => [
  { label: t('hareketler.nakit'), value: 'NAKIT' },
  { label: t('hareketler.krediKarti'), value: 'KREDI_KARTI' },
  { label: t('hareketler.havaleEft'), value: 'HAVALE_EFT' },
  { label: t('hareketler.cek'), value: 'CEK' },
  { label: t('hareketler.senet'), value: 'SENET' },
  { label: t('hareketler.banka'), value: 'BANKA' }
])

const odemeSekliLabel = (val) => {
  if (!val) return '-'
  const code = typeof val === 'object' ? val.value || val.label : val
  const item = odemeSekliSecenekleri.value.find((s) => s.value === code || s.label === code)
  return item ? item.label : String(code)
}

// Cari secenekleri sunucu aramali. Once `getAllCariHesaplar()` ile ilk 50
// kayit cekiliyordu ve dropdown filtresiz oldugu icin 50. kayittan sonraki
// cariler hic secilemiyordu (cari alani zorunlu oldugu icin kayit engelleniyordu).
const { oneriler: cariHesapSecenekleri, ara: cariAra, hemenAra: cariSecenekleriniYukle, yukleniyor: cariSecenekleriYukleniyor } =
  useCariOnerileri()

onMounted(async () => {
  await loadData()
})

const loadData = async () => {
  loading.value = true
  try {
    // Dropdown okunmadan once ilk sayfa yuklenmeli, aksi halde aciilis bos gorunur.
    const hareketIstegi = cariHesapIdFiltresi.value
      ? hareketAPI.filtrele({ cariHesapId: cariHesapIdFiltresi.value, size: 500 }).then((r) => unwrapList(r))
      : hareketStore.getAllHareketler()
    const [, hareketler] = await Promise.allSettled([cariSecenekleriniYukle(), hareketIstegi])
    if (hareketler.status === 'fulfilled') tumHareketler.value = Array.isArray(hareketler.value) ? hareketler.value : []
  } catch (err) {
    error.value = t('hareketler.hataYukleme')
    toastBildirim.hata(t('hareketler.hataYukleme'))
  } finally {
    loading.value = false
  }
}

const openDialog = () => {
  editingId.value = null
  form.value = {
    cariHesapId: null,
    tur: '',
    odemeSekli: null,
    tutar: null,
    hareketTarihi: new Date(),
    aciklama: '',
    faturaId: null
  }
  faturaSecenekleri.value = []
  showDialog.value = true
}

// Satir "..." menusu icin aksiyonlar. Otomatik (kaynak belgeden uretilen)
// satirlarda backend duzenle/iptal/sil isteklerini reddeder; menu bos doner ve
// satirda aksiyon gosterilmez.
const hareketEylemleri = (h) =>
  otomatikHareket(h)
    ? []
    : [
        { etiket: t('common.edit'), ikon: 'pi pi-pencil', islem: () => openEditDialog(h) },
        { etiket: t('hareketler.iptal'), ikon: 'pi pi-ban', islem: () => iptalEt(h.id) },
        { etiket: t('common.delete'), ikon: 'pi pi-trash', sinif: 'eylem-sil', islem: () => confirmDelete(h.id) }
      ]

const openEditDialog = (hareket) => {
  // Savunmaci: menu gizli olsa da baska bir yoldan cagrilirsa backend'in 400'u
  // yerine anlamli bir mesaj gosterilir.
  if (otomatikHareket(hareket)) {
    toastBildirim.uyari(t('hareketler.otomatikSatirAciklama'))
    return
  }
  editingId.value = hareket.id
  form.value = {
    cariHesapId: hareket.cariHesapId,
    tur: hareket.tur,
    odemeSekli: hareket.odemeSekli || null,
    tutar: hareket.tutar,
    hareketTarihi: new Date(hareket.hareketTarihi),
    aciklama: hareket.aciklama || '',
    faturaId: hareket.faturaId || null
  }
  seciliCariFaturalariYukle(hareket.cariHesapId)
  showDialog.value = true
}

const closeDialog = () => {
  showDialog.value = false
}

const saveHareket = async () => {
  if (!form.value.cariHesapId) {
    toastBildirim.uyari(t('hareketler.cariHesapSecinUyari'))
    return
  }

  if (!form.value.tur) {
    toastBildirim.uyari(t('hareketler.hareketTuruSecinUyari'))
    return
  }

  if (!form.value.tutar || form.value.tutar <= 0) {
    toastBildirim.uyari(t('hareketler.gecerliTutarUyari'))
    return
  }

  saving.value = true
  try {
    const hareketDTO = {
      cariHesapId: form.value.cariHesapId,
      tur: form.value.tur,
      odemeSekli: form.value.odemeSekli || null,
      tutar: form.value.tutar,
      hareketTarihi: form.value.hareketTarihi ? getLocalDateString(form.value.hareketTarihi) : null,
      aciklama: form.value.aciklama,
      faturaId: form.value.faturaId || null
    }

    if (editingId.value) {
      await hareketStore.updateHareket(editingId.value, hareketDTO)
      toastBildirim.basarili(t('hareketler.guncellendi'))
    } else {
      await hareketStore.addHareket(hareketDTO)
      toastBildirim.basarili(t('hareketler.eklendi'))
    }

    tumHareketler.value = await hareketStore.getAllHareketler()
    closeDialog()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('hareketler.islemBasarisiz'))
  } finally {
    saving.value = false
  }
}

const confirmDelete = (id) => {
  confirm.require({
    message: t('hareketler.silOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: () => deleteHareket(id),
    reject: () => {}
  })
}

const deleteHareket = async (id) => {
  try {
    await hareketStore.deleteHareket(id)
    tumHareketler.value = await hareketStore.getAllHareketler()
    toastBildirim.basarili(t('hareketler.silindi'))
  } catch (error) {
    // Backend otomatik satiri 400 ile reddeder; sunucu mesaji kullaniciya aynen
    // gosterilir (neden silinemedigi + duzeltme yolu orada yaziyor).
    toastBildirim.hata(error?.response?.data?.message || t('hareketler.silmeHata'))
  }
}

const filtrele = async () => {
  try {
    const params = {}
    if (filtreBaslangic.value) params.baslangic = getLocalDateString(filtreBaslangic.value)
    if (filtreBitis.value) params.bitis = getLocalDateString(filtreBitis.value)
    const response = await hareketAPI.filtrele(params)
    tumHareketler.value = unwrapList(response)
  } catch (err) {
    toastBildirim.hata(t('hareketler.filtrelemeBasarisiz'))
  }
}

const filtreTemizle = async () => {
  filtreBaslangic.value = null
  filtreBitis.value = null
  await loadData()
}

const csvExport = () => {
  window.open('/api/hareketler/export/csv', '_blank')
}

const excelIndir = async () => {
  try {
    const res = await excelAPI.hareketler()
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', 'Hareketler.xlsx')
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
  } catch {
    /* silent */
  }
}

const topluSil = () => {
  if (!selectedItems.value.length) return
  // Otomatik satirlar backend'de silinemez; secimden gelirse atlanir ve kalan
  // satirlar silinir. Hepsi otomatikse istek hic gonderilmez.
  const silinebilir = selectedItems.value.filter((h) => !otomatikHareket(h))
  const atlanan = selectedItems.value.length - silinebilir.length
  if (!silinebilir.length) {
    toastBildirim.uyari(t('hareketler.otomatikSatirSilinemez'))
    selectedItems.value = []
    return
  }
  confirm.require({
    message: t('common.topluSilmeOnayMesaji', { n: silinebilir.length }),
    header: t('common.topluSilmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      topluSiliniyor.value = true
      try {
        for (const item of silinebilir) {
          await hareketAPI.delete(item.id)
        }
        toastBildirim.basarili(t('hareketler.topluSilindi', { n: silinebilir.length }))
        if (atlanan > 0) toastBildirim.uyari(t('hareketler.otomatikSatirAtlandi', { n: atlanan }))
        selectedItems.value = []
        await loadData()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('hareketler.silmeBasarisiz'))
      } finally {
        topluSiliniyor.value = false
      }
    }
  })
}


// Faz 2.6: hareketi silmeden iptal et (soft iptal; bakiye etkisi geri alınır).
const iptalEt = (id) => {
  confirm.require({
    message: t('hareketler.iptalOnay'),
    header: t('hareketler.iptal'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('hareketler.iptal'), severity: 'warning', size: 'small' },
    accept: async () => {
      try {
        await hareketAPI.iptal(id)
        toastBildirim.basarili(t('hareketler.iptalEdildi'))
        await loadData()
      } catch (e) {
        toastBildirim.hata(e?.response?.data?.message || t('common.error'))
      }
    }
  })
}

import { formatTarih as formatDate } from '../utils/format.js'
</script>

<style scoped>
.hareketler-container {
  padding: 0;
  max-width: 100%;
}

h1 {
  color: var(--text-primary);
  margin-bottom: 20px;
  font-size: var(--font-3xl);
  font-weight: 700;
  letter-spacing: -0.5px;
}

.toolbar {
  margin-bottom: 12px;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 10px 12px;
}

.hareket-filtre-cubugu .filter-date {
  min-width: 140px;
}

.filtre-ayrac {
  width: 1px;
  height: 22px;
  background: var(--border);
}

.filtre-bosluk {
  flex: 1 1 auto;
}

@media (max-width: 768px) {
  .hareket-filtre-cubugu {
    align-items: stretch;
  }
  .hareket-filtre-cubugu .filter-date {
    flex: 1 1 100%;
  }
  .filtre-ayrac,
  .filtre-bosluk {
    display: none;
  }
}

.table-container {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 14px;
}

.loading {
  text-align: center;
  padding: 40px;
  color: var(--gray-550);
  font-size: var(--font-16);
}

.form-group {
  margin-bottom: 20px;
}

.fatura-ipucu {
  display: block;
  margin-top: 6px;
  font-size: var(--font-xs);
  color: var(--text-muted, var(--slate-500));
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  font-weight: bold;
  color: var(--gray-850);
}

.form-group :deep(.p-inputtext),
.form-group :deep(.p-select),
.form-group :deep(.p-dropdown),
.form-group :deep(.p-inputnumber),
.form-group :deep(.p-datepicker),
.form-group :deep(.p-textarea) {
  width: 100%;
}

.positive {
  color: var(--success-on-soft);
  font-weight: bold;
}

.negative {
  color: var(--danger-on-soft);
  font-weight: bold;
}

.badge {
  padding: 4px 12px;
  border-radius: var(--radius-20);
  font-size: var(--font-xs);
  font-weight: bold;
}

.badge.tahsilat {
  background-color: var(--success-soft);
  color: var(--success-on-soft);
}

.badge.odeme {
  background-color: var(--danger-soft);
  color: var(--danger-on-soft);
}

.badge.borclandirma {
  background-color: var(--warning-soft);
  color: var(--warning-on-soft);
}

/* Kaynaktan otomatik uretilen defter satirinda aksiyon yerine kilit isareti.
   32px, ayni hucredeki "..." butonuyla gorsel agirlik dengesi icin. */
.otomatik-rozet {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  color: var(--text-muted);
}

.w-full {
  width: 100% !important;
}

.filter-date {
  width: 140px !important;
  margin-left: 8px;
}
</style>
