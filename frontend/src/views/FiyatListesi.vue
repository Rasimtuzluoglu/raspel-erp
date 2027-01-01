<template>
  <div class="fiyat-container">
    <PageHeader
      :title="t('fiyatListesi.title')"
      icon="pi pi-tag"
    >
      <template #actions>
        <Button
          :label="t('fiyatListesi.yeniFiyat')"
          icon="pi pi-plus"
          @click="dialogAc()"
        />
      </template>
    </PageHeader>

    <AppDataTable
      :value="list"
      striped-rows
      :loading="yukleniyor"
      :paginator="false"
      :empty-message="t('fiyatListesi.empty')"
    >
      <Column
        field="stokAdi"
        :header="t('fiyatListesi.urun')"
        sortable
      />
      <Column
        field="alisFiyat"
        :header="t('fiyatListesi.alisFiyati')"
      >
        <template #body="{ data }">
          <span class="gizli-veri">{{ formatCurrency(data.alisFiyat) }}</span>
        </template>
      </Column>
      <Column
        field="satisFiyat"
        :header="t('fiyatListesi.satisFiyati')"
      >
        <template #body="{ data }">
          {{ formatCurrency(data.satisFiyat) }}
        </template>
      </Column>
      <Column
        field="gecerliBaslangic"
        :header="t('fiyatListesi.baslangic')"
      >
        <template #body="{ data }">
          {{ formatDate(data.gecerliBaslangic) }}
        </template>
      </Column>
      <Column
        field="gecerliBitis"
        :header="t('fiyatListesi.bitis')"
      >
        <template #body="{ data }">
          {{ formatDate(data.gecerliBitis) }}
        </template>
      </Column>
      <Column
        :header="t('fiyatListesi.islem')"
        style="width: 120px"
      >
        <template #body="{ data }">
          <Button
            icon="pi pi-pencil"
            :aria-label="$t('common.edit')"
            class="p-button-rounded p-button-text"
            @click="dialogAc(data)"
          />
          <Button
            icon="pi pi-trash"
            :aria-label="$t('common.delete')"
            class="p-button-rounded p-button-text"
            @click="sil(data)"
          />
        </template>
      </Column>
      <template #empty>
        <EmptyState
          :message="t('fiyatListesi.empty')"
          icon="pi pi-tags"
          :action-label="t('fiyatListesi.yeniFiyat')"
          action-icon="pi pi-plus"
          @action="dialogAc()"
        />
      </template>
    </AppDataTable>

    <AppDialog
      v-model:visible="dialog"
      :header="dialogHeader"
      modal
      size="sm"
    >
      <div class="form-grid">
        <div class="field">
          <label>{{ t('fiyatListesi.urunZorunlu') }}</label>
          <Dropdown
            v-model="form.stokId"
            :options="stokSecenekleri"
            option-label="ad"
            option-value="id"
            :placeholder="t('fiyatListesi.urunSec')"
            class="w-full"
            filter
            filter-by="ad,stokKodu,barkod"
            @filter="stokFiltrele"
            @update:model-value="stokSecildi"
          />
        </div>
        <div class="field">
          <label>{{ t('fiyatListesi.alisFiyati') }}</label><InputNumber
            v-model="form.alisFiyat"
            mode="currency"
            currency="TRY"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('fiyatListesi.satisFiyatiZorunlu') }}</label><InputNumber
            v-model="form.satisFiyat"
            mode="currency"
            currency="TRY"
            class="w-full"
          />
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('fiyatListesi.gecerlilikBaslangic') }}</label><DatePicker
              v-model="form.gecerliBaslangic"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('fiyatListesi.gecerlilikBitis') }}</label><DatePicker
              v-model="form.gecerliBitis"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
        </div>
        <div class="field">
          <label>{{ t('common.description') }}</label><Textarea
            v-model="form.aciklama"
            rows="2"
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
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { fiyatListesiAPI } from '../api/index.js'
import { useStokOnerileri } from '../composables/useStokOnerileri.js'
import { formatCurrency } from '../utils/format.js'
import { useI18n } from 'vue-i18n'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const list = ref([])
// Ürün seçici sunucu aramalıdır. Önceden `stokAPI.getAll()` ile tek istekte
// yalnız ilk 50 stok geliyordu; 50. stoktan sonrası hiç seçilemiyordu. Arama
// tüm katalogda çalışır; açılır liste okunabilirlik için 100 sonuçla sınırlı.
const { oneriler: stokOnerileri, ara: stokAra, hemenAra: stokOnerileriYukle } = useStokOnerileri({
  boyut: 100
})
const yukleniyor = ref(false)
const kaydediliyor = ref(false)
const dialog = ref(false)
const duzenleme = ref(false)
const form = ref({
  stokId: null,
  alisFiyat: 0,
  satisFiyat: 0,
  gecerliBaslangic: new Date(),
  gecerliBitis: null,
  aciklama: ''
})

// Seçili ürün arama sonuçlarında yoksa (düzenlemede veya yeni aramadan sonra)
// etiketiyle görünmeye devam eder; aksi halde kutu boş görünüp kullanıcı
// seçimini kaybettiğini sanıyor.
const seciliStok = ref(null)

const stokSecenekleri = computed(() => {
  const mevcut = seciliStok.value
  if (mevcut && !stokOnerileri.value.some((s) => s.id === mevcut.id)) {
    return [mevcut, ...stokOnerileri.value]
  }
  return stokOnerileri.value
})

const stokSecildi = (id) => {
  if (id == null) {
    seciliStok.value = null
    return
  }
  const bulunan = stokOnerileri.value.find((s) => s.id === id)
  if (bulunan) seciliStok.value = { id: bulunan.id, ad: bulunan.ad }
}

// PrimeVue 4 Select/Dropdown `filter` olayı `{ originalEvent, value }` yayar
// (eski `{ filter }` biçimi değil). Composable'a düz metin verilmezse sorgu
// "[object Object]" olarak gidiyor ve sunucu araması boş dönüyordu.
const stokFiltrele = (olay) => {
  const sorgu = typeof olay === 'string' ? olay : (olay?.value ?? olay?.filter ?? '')
  stokAra(sorgu)
}

const dialogHeader = computed(() => (duzenleme.value ? t('fiyatListesi.duzenle') : t('fiyatListesi.yeniFiyat')))

import { formatTarih as formatDate, getLocalDateString } from '../utils/format.js'

onMounted(async () => {
  yukleniyor.value = true
  // Ürün seçici ilk açılışta boş görünmesin (sunucu araması debounce'lu).
  stokOnerileriYukle()
  try {
    const fR = await fiyatListesiAPI.getAll()
    list.value = unwrapList(fR)
    // Uç varsayılan sayfa boyutuyla döner; liste sessizce kırpılmasın.
    const toplam = Number(fR?.data?.totalElements)
    if (Number.isFinite(toplam) && toplam > list.value.length) {
      console.warn(
        `[FiyatListesi] ${list.value.length}/${toplam} fiyat kaydi gosteriliyor ` +
          '(varsayilan sayfa boyutu).'
      )
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('fiyatListesi.hataYukleme'))
  }
  yukleniyor.value = false
})

const dialogAc = (data) => {
  duzenleme.value = !!data
  seciliStok.value = data?.stokId ? { id: data.stokId, ad: data.stokAdi || '' } : null
  form.value = data
    ? {
        ...data,
        gecerliBaslangic: data.gecerliBaslangic ? new Date(data.gecerliBaslangic) : new Date(),
        gecerliBitis: data.gecerliBitis ? new Date(data.gecerliBitis) : null
      }
    : {
        stokId: null,
        alisFiyat: 0,
        satisFiyat: 0,
        gecerliBaslangic: new Date(),
        gecerliBitis: null,
        aciklama: ''
      }
  dialog.value = true
}

const formatDateForApi = (d) => (d ? getLocalDateString(d) : d)

const kaydet = async () => {
  kaydediliyor.value = true
  try {
    // Alan adlari backend `FiyatListesiDTO` ile birebir ayni olmali:
    // stokAdi / alisFiyat / satisFiyat / gecerliBaslangic / gecerliBitis.
    // Eskiden `satisFiyati` gonderiliyordu; DTO alani `satisFiyat` oldugu icin
    // "Satis fiyati zorunludur" 400'u aliniyor ve kayit hic olusmuyordu.
    const payload = {
      stokId: form.value.stokId,
      alisFiyat: form.value.alisFiyat,
      satisFiyat: form.value.satisFiyat,
      gecerliBaslangic: formatDateForApi(form.value.gecerliBaslangic),
      gecerliBitis: formatDateForApi(form.value.gecerliBitis),
      aciklama: form.value.aciklama
    }
    if (duzenleme.value) {
      await fiyatListesiAPI.update(form.value.id, payload)
      toastBildirim.basarili(t('fiyatListesi.guncellendi'))
    } else {
      await fiyatListesiAPI.create(payload)
      toastBildirim.basarili(t('fiyatListesi.olusturuldu'))
    }
    dialog.value = false
    const r = await fiyatListesiAPI.getAll()
    list.value = unwrapList(r)
  } catch (err) {
    // Global hata bildirimiyle ayni metni goster: alan detayi (`errors`) varsa
    // "Doğrulama hatası" yerine hangi alanin hatali oldugu gorunur.
    const alanHatalari = err?.response?.data?.errors
    const mesaj = alanHatalari
      ? Object.values(alanHatalari).join(' ')
      : err?.response?.data?.message || t('fiyatListesi.islemBasarisiz')
    toastBildirim.hata(mesaj)
  }
  kaydediliyor.value = false
}

const sil = (data) => {
  const urunAd = data.stokAdi || data.id
  confirm.require({
    message: t('fiyatListesi.silOnayMesaj', { ad: urunAd }),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await fiyatListesiAPI.delete(data.id)
        list.value = list.value.filter((x) => x.id !== data.id)
        toast.add({ severity: 'success', summary: t('fiyatListesi.silindi'), detail: t('fiyatListesi.fiyatSilindi'), life: 3000 })
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('fiyatListesi.silmeBasarisiz'))
      }
    }
  })
}
</script>

<style scoped>
.fiyat-container {
  padding: 0;
}
.sayfa-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}
.form-grid {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.field-row {
  display: flex;
  gap: 12px;
}
.field-row .field {
  flex: 1;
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
.w-full {
  width: 100%;
}
</style>
