<template>
  <div class="fiyat-container">
    <PageHeader :title="t('fiyatListesi.title')">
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
        field="stokAd"
        :header="t('fiyatListesi.urun')"
        sortable
      />
      <Column
        field="alisFiyati"
        :header="t('fiyatListesi.alisFiyati')"
      >
        <template #body="{ data }">
          <span class="gizli-veri">{{ formatCurrency(data.alisFiyati) }}</span>
        </template>
      </Column>
      <Column
        field="satisFiyati"
        :header="t('fiyatListesi.satisFiyati')"
      >
        <template #body="{ data }">
          {{ formatCurrency(data.satisFiyati) }}
        </template>
      </Column>
      <Column
        field="gecerlilikBaslangic"
        :header="t('fiyatListesi.baslangic')"
      >
        <template #body="{ data }">
          {{ formatDate(data.gecerlilikBaslangic) }}
        </template>
      </Column>
      <Column
        field="gecerlilikBitis"
        :header="t('fiyatListesi.bitis')"
      >
        <template #body="{ data }">
          {{ formatDate(data.gecerlilikBitis) }}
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
            :options="stokListesi"
            option-label="ad"
            option-value="id"
            :placeholder="t('fiyatListesi.urunSec')"
            class="w-full"
            filter
          />
        </div>
        <div class="field">
          <label>{{ t('fiyatListesi.alisFiyati') }}</label><InputNumber
            v-model="form.alisFiyati"
            mode="currency"
            currency="TRY"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('fiyatListesi.satisFiyatiZorunlu') }}</label><InputNumber
            v-model="form.satisFiyati"
            mode="currency"
            currency="TRY"
            class="w-full"
          />
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('fiyatListesi.gecerlilikBaslangic') }}</label><DatePicker
              v-model="form.gecerlilikBaslangic"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('fiyatListesi.gecerlilikBitis') }}</label><DatePicker
              v-model="form.gecerlilikBitis"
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
import { fiyatListesiAPI, stokAPI } from '../api/index.js'
import { formatCurrency } from '../utils/format.js'
import { useI18n } from 'vue-i18n'
import AppDialog from '../components/AppDialog.vue'

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const list = ref([])
const stokListesi = ref([])
const yukleniyor = ref(false)
const kaydediliyor = ref(false)
const dialog = ref(false)
const duzenleme = ref(false)
const form = ref({
  stokId: null,
  alisFiyati: 0,
  satisFiyati: 0,
  gecerlilikBaslangic: new Date(),
  gecerlilikBitis: null,
  aciklama: ''
})

const dialogHeader = computed(() => (duzenleme.value ? t('fiyatListesi.duzenle') : t('fiyatListesi.yeniFiyat')))

import { formatTarih as formatDate, getLocalDateString } from '../utils/format.js'

onMounted(async () => {
  yukleniyor.value = true
  try {
    const [fR, sR] = await Promise.all([fiyatListesiAPI.getAll(), stokAPI.getAll()])
    list.value = unwrapList(fR)
    stokListesi.value = sR.data.content || sR.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('fiyatListesi.hataYukleme'))
  }
  yukleniyor.value = false
})

const dialogAc = (data) => {
  duzenleme.value = !!data
  form.value = data
    ? {
        ...data,
        gecerlilikBaslangic: data.gecerlilikBaslangic ? new Date(data.gecerlilikBaslangic) : new Date(),
        gecerlilikBitis: data.gecerlilikBitis ? new Date(data.gecerlilikBitis) : null
      }
    : {
        stokId: null,
        alisFiyati: 0,
        satisFiyati: 0,
        gecerlilikBaslangic: new Date(),
        gecerlilikBitis: null,
        aciklama: ''
      }
  dialog.value = true
}

const formatDateForApi = (d) => (d ? getLocalDateString(d) : d)

const kaydet = async () => {
  kaydediliyor.value = true
  try {
    const payload = {
      ...form.value,
      gecerlilikBaslangic: formatDateForApi(form.value.gecerlilikBaslangic),
      gecerlilikBitis: formatDateForApi(form.value.gecerlilikBitis)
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
    toastBildirim.hata(err?.response?.data?.message || t('fiyatListesi.islemBasarisiz'))
  }
  kaydediliyor.value = false
}

const sil = (data) => {
  const urunAd = data.stokAd || data.id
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
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
</style>
