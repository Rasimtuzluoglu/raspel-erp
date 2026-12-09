<template>
  <div class="iade-container">
    <PageHeader :title="t('iadeler.title')">
      <template #actions>
        <Button
          :label="t('iadeler.yeniIade')"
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
      :empty-message="t('iadeler.empty')"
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
        field="cariHesapAd"
        :header="t('iadeler.cariHesap')"
        sortable
      >
        <template #body="{ data }">
          {{ data.cariHesapAd || data.cariHesapId || '-' }}
        </template>
      </Column>
      <Column
        field="tutar"
        :header="t('common.amount')"
      >
        <template #body="{ data }">
          {{ formatCurrency(data.tutar) }}
        </template>
      </Column>
      <Column
        field="kalemSayisi"
        :header="t('iadeler.kalem')"
      >
        <template #body="{ data }">
          {{ t('iadeler.nKalem', { n: data.kalemler?.length || 0 }) }}
        </template>
      </Column>
      <Column
        field="durum"
        :header="t('common.status')"
      >
        <template #body="{ data }">
          <Tag
            :value="durumLabel(data.durum)"
            :severity="data.durum === 'TAMAMLANDI' ? 'success' : data.durum === 'IPTAL' ? 'danger' : 'warn'"
          />
        </template>
      </Column>
      <Column
        field="aciklama"
        :header="t('common.description')"
      />
      <Column
        :header="t('iadeler.islem')"
        style="width: 200px"
      >
        <template #body="{ data }">
          <Button
            v-if="data.durum !== 'TAMAMLANDI' && data.durum !== 'IPTAL'"
            icon="pi pi-check-circle"
            class="p-button-rounded p-button-text p-button-success"
            :title="t('iadeler.tamamla')"
            @click="durumGuncelle(data, 'TAMAMLANDI')"
          />
          <Button
            v-if="data.durum !== 'IPTAL'"
            icon="pi pi-times-circle"
            class="p-button-rounded p-button-text p-button-danger"
            :title="t('common.cancel')"
            @click="durumGuncelle(data, 'IPTAL')"
          />
          <Button
            v-if="data.durum === 'TAMAMLANDI' && data.tur === 'DEGISIM'"
            icon="pi pi-shopping-cart"
            class="p-button-rounded p-button-text p-button-info"
            :title="t('iadeler.yeniSatisaGec')"
            @click="yeniSatisaGec(data)"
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
          v-if="!yukleniyor && list.length === 0"
          :message="t('iadeler.empty')"
          :sub-message="t('iadeler.emptyHint')"
          icon="pi pi-undo"
          :action-label="t('iadeler.yeniIade')"
          action-icon="pi pi-plus"
          @action="dialogAc()"
        />
      </template>
    </AppDataTable>

    <AppDialog
      v-model:visible="dialog"
      :header="dialogHeader"
      modal
      size="md"
    >
      <div class="form-grid">
        <div class="field">
          <label>{{ t('iadeler.iadeTuruZorunlu') }}</label>
          <Dropdown
            v-model="form.tur"
            :options="[
              { label: t('iadeler.satisIadesi'), value: 'SATIS' },
              { label: t('iadeler.alisIadesi'), value: 'ALIS' },
              { label: t('iadeler.degisimIadesi'), value: 'DEGISIM' }
            ]"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('iadeler.cariHesapZorunlu') }}</label>
          <Dropdown
            v-model="form.cariHesapId"
            :options="cariList"
            option-label="ad"
            option-value="id"
            :placeholder="t('iadeler.cariHesapSeciniz')"
            class="w-full"
            filter
            @change="cariSecildi"
          />
        </div>
        <div class="field">
          <label>{{ t('iadeler.kaynakFatura') }}</label>
          <Dropdown
            v-model="form.faturaId"
            :options="faturaList"
            option-label="etiket"
            option-value="id"
            :placeholder="t('iadeler.kaynakFaturaSecin')"
            class="w-full"
            filter
            show-clear
            @change="faturaSecildi"
          />
        </div>
        <!-- Para iadesi: tamamlanınca seçilen kasa/bankadan çıkış yapılır (opsiyonel). -->
        <div class="form-row-2">
          <div class="field">
            <label>{{ t('iadeler.paraIadesiKasa') }}</label>
            <Dropdown
              v-model="form.kasaId"
              :options="kasalar"
              option-label="ad"
              option-value="id"
              :placeholder="t('iadeler.opsiyonel')"
              class="w-full"
              filter
              show-clear
            />
          </div>
          <div class="field">
            <label>{{ t('iadeler.paraIadesiBanka') }}</label>
            <Dropdown
              v-model="form.bankaId"
              :options="bankalar"
              option-label="ad"
              option-value="id"
              :placeholder="t('iadeler.opsiyonel')"
              class="w-full"
              filter
              show-clear
            />
          </div>
        </div>
        <div class="field">
          <label>{{ t('iadeler.tarihZorunlu') }}</label><DatePicker
            v-model="form.tarih"
            date-format="dd.mm.yy"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('common.description') }}</label><Textarea
            v-model="form.aciklama"
            rows="2"
            class="w-full"
          />
        </div>

        <div class="kalem-section">
          <div class="kalem-header">
            <h3>{{ t('iadeler.iadeKalemleri') }}</h3>
            <Button
              :label="t('iadeler.kalemEkle')"
              icon="pi pi-plus"
              size="small"
              @click="kalemEkle"
            />
          </div>

          <div
            v-for="(k, i) in form.kalemler"
            :key="i"
            class="kalem-row"
          >
            <Dropdown
              v-model="k.stokId"
              :options="stokList"
              option-label="ad"
              option-value="id"
              :placeholder="t('iadeler.stokSec')"
              class="kalem-stok"
              filter
            />
            <InputNumber
              v-model="k.miktar"
              :min="0"
              :min-fraction-digits="0"
              :placeholder="t('iadeler.miktar')"
              class="kalem-miktar"
            />
            <InputNumber
              v-model="k.birimFiyat"
              :min="0"
              :min-fraction-digits="2"
              :placeholder="t('iadeler.brFiyat')"
              class="kalem-fiyat"
            />
            <Dropdown
              v-model="k.kdvOrani"
              :options="[0, 10, 20]"
              class="kalem-kdv"
            />
            <Button
              icon="pi pi-trash"
              :aria-label="$t('common.delete')"
              class="p-button-rounded p-button-danger p-button-sm"
              @click="form.kalemler.splice(i, 1)"
            />
          </div>

          <div
            v-if="form.kalemler.length"
            class="kalem-tutar"
          >
            <span>{{ t('iadeler.toplam') }}: {{ formatCurrency(kalemToplam) }}</span>
          </div>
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
import { iadeAPI, stokAPI, cariHesapAPI, faturaAPI, kasaAPI, bankaAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import AppDialog from '../components/AppDialog.vue'
import { formatCurrency } from '../utils/format.js'
import { useI18n } from 'vue-i18n'
import { useRouter, useRoute } from 'vue-router'

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const router = useRouter()
const route = useRoute()
const list = ref([])
const stokList = ref([])
const cariList = ref([])
const yukleniyor = ref(false)
const kaydediliyor = ref(false)
const dialog = ref(false)
const duzenleme = ref(false)
const form = ref({
  cariHesapId: null,
  cariHesapAd: '',
  faturaId: null,
  tur: 'SATIS',
  tarih: new Date(),
  tutar: 0,
  kasaId: null,
  bankaId: null,
  aciklama: '',
  kalemler: []
})

const kasalar = ref([])
const bankalar = ref([])

const dialogHeader = computed(() => (duzenleme.value ? t('iadeler.duzenle') : t('iadeler.yeniIade')))

const kalemToplam = computed(() => {
  // Birim fiyat KDV dahildir; kalem tutarı miktar x fiyat olarak (KDV dahil) gösterilir.
  return form.value.kalemler.reduce((t, k) => t + (k.miktar || 0) * (k.birimFiyat || 0), 0)
})

import { formatTarih as formatDate, getLocalDateString } from '../utils/format.js'

const faturaList = ref([])

const durumLabel = (d) =>
  ({ TASLAK: t('faturalar.durumTaslak'), TAMAMLANDI: t('iadeler.tamamlandi'), IPTAL: t('faturalar.durumIptal') })[d] || d

const cariSecildi = () => {
  const secilen = cariList.value.find((c) => c.id === form.value.cariHesapId)
  if (secilen) form.value.cariHesapAd = secilen.ad
}

const faturaSecildi = () => {
  const f = faturaList.value.find((x) => x.id === form.value.faturaId)
  if (f && !form.value.cariHesapId) {
    form.value.cariHesapId = f.cariHesapId || null
    cariSecildi()
  }
}

onMounted(async () => {
  yukleniyor.value = true
  try {
    const [r, stokRes, cariRes, fatRes, kasaRes, bankaRes] = await Promise.all([
      iadeAPI.getAll(), stokAPI.getAll({ size: 1000 }), cariHesapAPI.getAll({ size: 500 }), faturaAPI.getAll({ size: 500 }),
      kasaAPI.getAll({ size: 200 }), bankaAPI.getAll({ size: 200 })
    ])
    list.value = unwrapList(r)
    stokList.value = unwrapList(stokRes)
    cariList.value = unwrapList(cariRes)
    kasalar.value = unwrapList(kasaRes)
    bankalar.value = unwrapList(bankaRes)
    faturaList.value = unwrapList(fatRes).map((f) => ({
      ...f,
      etiket: `${f.faturaNumarasi} (${f.cariHesapAd || '-'}) - ${formatCurrency(f.genelToplam)}`
    }))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('iadeler.hataYukleme'))
  }
  yukleniyor.value = false
  // Satislar satirindan "Iade Olustur" ile gelindiyse form faturayla on dolu acilir.
  const qFatura = Number(route?.query?.faturaId)
  if (qFatura) await iadeFaturasindanAc(qFatura)
})

/** Secili satisin kalemlerini iade formuna aktarir (yeni iade). */
const iadeFaturasindanAc = async (id) => {
  try {
    const r = await faturaAPI.getById(id)
    const f = r.data || {}
    duzenleme.value = false
    form.value = {
      cariHesapId: f.cariHesapId || null,
      cariHesapAd: f.cariHesapAd || '',
      faturaId: f.id,
      tur: f.tur || 'SATIS',
      tarih: new Date(),
      tutar: 0,
      kasaId: null,
      bankaId: null,
      aciklama: '',
      kalemler: (f.kalemler || []).map((k) => ({
        stokId: k.stokId || null,
        miktar: k.adet || 1,
        birimFiyat: k.birimFiyat || 0,
        kdvOrani: k.kdvOrani ?? 20,
        aciklama: k.aciklama || ''
      }))
    }
    dialog.value = true
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('iadeler.hataYukleme'))
  }
}

const kalemEkle = () => {
  form.value.kalemler.push({ stokId: null, miktar: 1, birimFiyat: 0, kdvOrani: 20 })
}

const dialogAc = (data) => {
  duzenleme.value = !!data
  form.value = data
    ? {
        ...data,
        tarih: data.tarih ? new Date(data.tarih) : new Date(),
        tur: data.tur || 'SATIS',
        kalemler: data.kalemler?.map((k) => ({ ...k })) || []
      }
    : { cariHesapId: null, cariHesapAd: '', faturaId: null, tur: 'SATIS', tarih: new Date(), tutar: 0, kasaId: null, bankaId: null, aciklama: '', kalemler: [] }
  dialog.value = true
}

const kaydet = async () => {
  // Cift gonderim engeli: ayni iade kaydi iki kez olusmasin.
  if (kaydediliyor.value) return
  kaydediliyor.value = true
  try {
    const payload = {
      ...form.value,
      tarih: form.value.tarih ? getLocalDateString(form.value.tarih) : null,
      tutar: kalemToplam.value,
      kalemler: form.value.kalemler.map((k) => ({
        stokId: k.stokId,
        miktar: k.miktar,
        birimFiyat: k.birimFiyat,
        kdvOrani: k.kdvOrani
      }))
    }
    if (duzenleme.value) {
      await iadeAPI.update(form.value.id, payload)
      toastBildirim.basarili(t('iadeler.guncellendi'))
    } else {
      await iadeAPI.create(payload)
      toastBildirim.basarili(t('iadeler.olusturuldu'))
    }
    dialog.value = false
    const r = await iadeAPI.getAll()
    list.value = unwrapList(r)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('iadeler.islemBasarisiz'))
  }
  kaydediliyor.value = false
}

const durumGuncelle = async (data, durum) => {
  // Tamamlama stok + cari (+ para iadesi) etkisi yapar; onay ister.
  if (durum === 'TAMAMLANDI' || (data.durum === 'TAMAMLANDI' && durum === 'IPTAL')) {
    confirm.require({
      message: durum === 'TAMAMLANDI'
        ? t('iadeler.tamamlaOnayMesaj')
        : t('iadeler.iptalOnayMesaj'),
      header: durum === 'TAMAMLANDI' ? t('iadeler.tamamla') : t('common.cancel'),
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
    await iadeAPI.durumGuncelle(data.id, durum)
    const r = await iadeAPI.getAll()
    list.value = unwrapList(r)
    toastBildirim.basarili(t('iadeler.durumGuncellendi', { durum }))
    // Değişim iadesi tamamlandı: müşteri adına yeni satış başlatmayı teklif et.
    if (durum === 'TAMAMLANDI' && data.tur === 'DEGISIM') {
      confirm.require({
        message: t('iadeler.degisimYeniSatisMesaj'),
        header: t('iadeler.degisimIadesi'),
        icon: 'pi pi-shopping-cart',
        acceptLabel: t('iadeler.yeniSatisaGec'),
        rejectLabel: t('common.vazgec'),
        accept: () => yeniSatisaGec(data)
      })
    }
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('iadeler.hataDurum'))
  }
}

const yeniSatisaGec = (data) => {
  router.push({
    path: '/hizli-satis',
    query: {
      ...(data.cariHesapId ? { cariHesapId: data.cariHesapId } : {}),
      degisim: data.id
    }
  })
}

const sil = (data) => {
  confirm.require({
    message: t('iadeler.silOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await iadeAPI.delete(data.id)
        list.value = list.value.filter((x) => x.id !== data.id)
        toast.add({ severity: 'success', summary: t('iadeler.silindi'), detail: t('iadeler.iadeSilindi'), life: 3000 })
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('iadeler.silmeBasarisiz'))
      }
    }
  })
}
</script>

<style scoped>
.iade-container {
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
.kalem-section {
  border-top: 1px solid var(--border);
  padding-top: 12px;
}
.kalem-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.kalem-header h3 {
  margin: 0;
  font-size: 15px;
}
.kalem-row {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 8px;
  flex-wrap: wrap;
}
.kalem-stok {
  flex: 2;
  min-width: 160px;
}
.kalem-miktar {
  flex: 1;
  min-width: 80px;
}
.kalem-fiyat {
  flex: 1;
  min-width: 100px;
}
.kalem-kdv {
  width: 70px;
}
.kalem-tutar {
  text-align: right;
  font-weight: bold;
  font-size: 15px;
  padding: 8px 0;
  border-top: 1px solid var(--border);
  margin-top: 4px;
}
</style>
