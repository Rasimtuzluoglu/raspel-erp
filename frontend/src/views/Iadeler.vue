<template>
  <div class="iade-container">
    <PageHeader
      :title="t('iadeler.title')"
      icon="pi pi-replay"
    >
      <template #actions>
        <Button
          :label="t('iadeler.yeniIade')"
          icon="pi pi-plus"
          @click="dialogAc()"
        />
      </template>
    </PageHeader>

    <ListeDurumu
      v-if="yuklemeHatasi"
      yuzey
      :hata="yuklemeHatasi"
      :yeniden-dene="listeyiYukle"
      data-test="iadeler-hata"
    />

    <AppDataTable
      v-else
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
        field="iadeFisNo"
        :header="t('iadeler.iadeFisNo')"
        sortable
      >
        <template #body="{ data }">
          <span class="fis-no-hucre">{{ data.iadeFisNo || '—' }}</span>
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
        field="nedenKodu"
        :header="t('iadeler.neden')"
      >
        <template #body="{ data }">
          {{ nedenEtiketi(data.nedenKodu) }}
        </template>
      </Column>
      <Column
        field="stokDurumu"
        :header="t('iadeler.stokDurumu')"
      >
        <template #body="{ data }">
          <Tag
            v-if="(data.kalemler || []).length"
            :value="stokDurumuOzeti(data)"
            :severity="hasarliVarMi(data) ? 'danger' : 'success'"
          />
          <span v-else>-</span>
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
        class="islem-kolonu"
      >
        <template #body="{ data }">
          <Button
            icon="pi pi-print"
            class="p-button-rounded p-button-text"
            :title="t('iadeler.iadeFisi')"
            :aria-label="t('iadeler.iadeFisi')"
            data-test="iade-fis-ac"
            @click="fisOnizleAc(data)"
          />
          <Button
            v-if="data.durum !== 'TAMAMLANDI' && data.durum !== 'IPTAL'"
            icon="pi pi-check-circle"
            class="p-button-rounded p-button-text p-button-success"
            :title="t('iadeler.tamamla')"
            :aria-label="t('iadeler.tamamla')"
            @click="durumGuncelle(data, 'TAMAMLANDI')"
          />
          <Button
            v-if="data.durum !== 'IPTAL'"
            icon="pi pi-times-circle"
            class="p-button-rounded p-button-text p-button-danger"
            :title="t('common.cancel')"
            :aria-label="t('common.cancel')"
            @click="durumGuncelle(data, 'IPTAL')"
          />
          <Button
            v-if="data.durum === 'TAMAMLANDI' && data.tur === 'DEGISIM'"
            icon="pi pi-shopping-cart"
            class="p-button-rounded p-button-text p-button-info"
            :title="t('iadeler.yeniSatisaGec')"
            :aria-label="t('iadeler.yeniSatisaGec')"
            @click="yeniSatisaGec(data)"
          />
          <Button
            icon="pi pi-trash"
            :aria-label="$t('common.delete')"
            :title="t('common.delete')"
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
        <div class="form-row-2">
          <div class="field">
            <label for="iade-tur">{{ t('iadeler.iadeTuruZorunlu') }}</label>
            <Dropdown
              id="iade-tur"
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
            <label for="iade-neden">{{ t('iadeler.nedenKodu') }} <span class="zorunlu">*</span></label>
            <Dropdown
              id="iade-neden"
              v-model="form.nedenKodu"
              :options="nedenSecenekleri"
              option-label="label"
              option-value="value"
              :placeholder="t('iadeler.nedenSeciniz')"
              :invalid="!!hatalar.nedenKodu"
              class="w-full"
              data-test="iade-neden"
              @change="hataTemizle('nedenKodu')"
            />
            <small
              v-if="hatalar.nedenKodu"
              class="alan-hata-metin"
              role="alert"
            >
              <i
                class="pi pi-exclamation-circle"
                aria-hidden="true"
              />
              {{ t('iadeler.nedenZorunlu') }}
            </small>
          </div>
        </div>
        <div
          v-if="form.nedenKodu === 'DIGER'"
          class="field"
        >
          <label for="iade-neden-aciklama">{{ t('iadeler.nedenAciklama') }} <span class="zorunlu">*</span></label>
          <Textarea
            id="iade-neden-aciklama"
            v-model="form.nedenAciklama"
            rows="2"
            class="w-full"
            :invalid="!!hatalar.nedenAciklama"
            data-test="iade-neden-aciklama"
            @update:model-value="hataTemizle('nedenAciklama')"
          />
          <small
            v-if="hatalar.nedenAciklama"
            class="alan-hata-metin"
            role="alert"
          >
            <i
              class="pi pi-exclamation-circle"
              aria-hidden="true"
            />
            {{ t('iadeler.nedenAciklamaGerekli') }}
          </small>
        </div>
        <div class="field">
          <label for="iade-cari">{{ t('iadeler.cariHesapZorunlu') }}</label>
          <Dropdown
            id="iade-cari"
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
          <label for="iade-fatura">{{ t('iadeler.kaynakFatura') }}</label>
          <Dropdown
            id="iade-fatura"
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
            <label for="iade-kasa">{{ t('iadeler.paraIadesiKasa') }}</label>
            <Dropdown
              id="iade-kasa"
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
            <label for="iade-banka">{{ t('iadeler.paraIadesiBanka') }}</label>
            <Dropdown
              id="iade-banka"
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
          <label for="iade-tarih">{{ t('iadeler.tarihZorunlu') }}</label>
          <DatePicker
            id="iade-tarih"
            v-model="form.tarih"
            date-format="dd.mm.yy"
            class="w-full"
          />
        </div>
        <div class="field">
          <label for="iade-aciklama">{{ t('common.description') }}</label>
          <Textarea
            id="iade-aciklama"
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
            class="kalem-kart"
          >
            <div class="kalem-row">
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
                :title="t('common.delete')"
                class="p-button-rounded p-button-danger p-button-sm kalem-sil"
                @click="kalemSil(i)"
              />
            </div>
            <div class="kalem-durum-satir">
              <span class="kalem-durum-etiket">{{ t('iadeler.stokDurumu') }}</span>
              <AppSegment
                :model-value="k.stokDurumu || 'SATILABILIR'"
                :options="stokDurumuSecenekleri"
                boyut="sm"
                :allow-empty="false"
                class="kalem-durum-secim"
                :aria-etiketi="t('iadeler.stokDurumu')"
                @update:model-value="stokDurumuDegistir(k, $event, i)"
              />
            </div>
            <div
              v-if="k.stokDurumu === 'HASARLI'"
              class="field kalem-hasar-alan"
            >
              <label :for="'iade-hasar-' + i">{{ t('iadeler.hasarAciklama') }} <span class="zorunlu">*</span></label>
              <InputText
                :id="'iade-hasar-' + i"
                v-model="k.hasarAciklama"
                class="w-full"
                :invalid="!!hatalar['hasar_' + i]"
                :data-test="'iade-hasar-aciklama-' + i"
                @update:model-value="hataTemizle('hasar_' + i)"
              />
              <small
                v-if="hatalar['hasar_' + i]"
                class="alan-hata-metin"
                role="alert"
              >
                <i
                  class="pi pi-exclamation-circle"
                  aria-hidden="true"
                />
                {{ t('iadeler.hasarAciklamaGerekli') }}
              </small>
            </div>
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

    <PosIadeFisiDialog
      v-model:visible="fisDialog"
      :iade="fisIade"
      :neden-etiketi="fisNedenEtiketi"
      :sirket-adi="markaAdi"
      @yazdir="iadeFisiYazdir"
    />

    <PosYoneticiOnayDialog
      v-model:visible="yoneticiOnayDialog"
      :yukleniyor="yoneticiOnayYukleniyor"
      :hata="yoneticiOnayHatasi"
      :baslik="t('iadeler.yoneticiOnayBaslik')"
      :aciklama="t('iadeler.yoneticiOnayAciklama')"
      :bilgi-metni="yoneticiOnayBilgiMetni"
      @onayla="yoneticiOnayGonder"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { iadeAPI, stokAPI, cariHesapAPI, faturaAPI, kasaAPI, bankaAPI, posKampanyaAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import AppDialog from '../components/AppDialog.vue'
import AppSegment from '../components/AppSegment.vue'
import PosIadeFisiDialog from '../components/PosIadeFisiDialog.vue'
import PosYoneticiOnayDialog from '../components/PosYoneticiOnayDialog.vue'
import { formatCurrency } from '../utils/format.js'
import { tlHesapMi } from '../utils/paraBirimi.js'
import { iadeFisHtml } from '../utils/iadeFis.js'
import { fisPenceresiAcVeYazdir } from '../utils/fisYazdir.js'
import { useMarka } from '../composables/useMarka.js'
import { useI18n } from 'vue-i18n'
import { useRouter, useRoute } from 'vue-router'

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const router = useRouter()
const route = useRoute()
const { sirketLogosu, markaAdi } = useMarka()

const NEDEN_ANAHTARLARI = {
  YANLIS_URUN: 'iadeler.nedenYanlisUrun',
  KUSURLU_URUN: 'iadeler.nedenKusurluUrun',
  DEGISIM: 'iadeler.nedenDegisim',
  MEMNUN_KALMADI: 'iadeler.nedenMemnunKalmadi',
  DIGER: 'iadeler.nedenDiger'
}

const nedenEtiketi = (kod) => {
  const anahtar = NEDEN_ANAHTARLARI[kod]
  return anahtar ? t(anahtar) : (kod || '-')
}

const nedenSecenekleri = computed(() =>
  Object.keys(NEDEN_ANAHTARLARI).map((value) => ({
    value,
    label: t(NEDEN_ANAHTARLARI[value])
  }))
)

const stokDurumuSecenekleri = computed(() => [
  { label: t('iadeler.satilabilir'), value: 'SATILABILIR' },
  { label: t('iadeler.hasarli'), value: 'HASARLI' }
])

const list = ref([])
const stokList = ref([])
const cariList = ref([])
const yukleniyor = ref(false)
const yuklemeHatasi = ref(null)
const kaydediliyor = ref(false)
const dialog = ref(false)
const duzenleme = ref(false)
const hatalar = ref({})

const bosForm = () => ({
  cariHesapId: null,
  cariHesapAd: '',
  faturaId: null,
  tur: 'SATIS',
  tarih: new Date(),
  tutar: 0,
  kasaId: null,
  bankaId: null,
  aciklama: '',
  nedenKodu: null,
  nedenAciklama: '',
  kalemler: []
})

const form = ref(bosForm())

const kasalar = ref([])
const bankalar = ref([])

const dialogHeader = computed(() => (duzenleme.value ? t('iadeler.duzenle') : t('iadeler.yeniIade')))

const kalemToplam = computed(() => {
  // Birim fiyat KDV dahildir; kalem tutarı miktar x fiyat olarak (KDV dahil) gösterilir.
  return form.value.kalemler.reduce((toplam, k) => toplam + (k.miktar || 0) * (k.birimFiyat || 0), 0)
})

import { formatTarih as formatDate, getLocalDateString } from '../utils/format.js'

const faturaList = ref([])

const durumLabel = (d) =>
  ({ TASLAK: t('faturalar.durumTaslak'), TAMAMLANDI: t('iadeler.tamamlandi'), IPTAL: t('faturalar.durumIptal') })[d] || d

const hasarliVarMi = (data) => (data?.kalemler || []).some((k) => k.stokDurumu === 'HASARLI')

const stokDurumuOzeti = (data) => {
  const kalemler = data?.kalemler || []
  if (!kalemler.length) return '-'
  const hasarli = kalemler.filter((k) => k.stokDurumu === 'HASARLI').length
  const satilabilir = kalemler.length - hasarli
  if (!hasarli) return t('iadeler.stokDurumuOzetSatilabilir', { n: satilabilir })
  return t('iadeler.stokDurumuOzetSatilabilirHasarli', { s: satilabilir, h: hasarli })
}

const hataTemizle = (ad) => {
  if (!hatalar.value[ad]) return
  const kalan = { ...hatalar.value }
  delete kalan[ad]
  hatalar.value = kalan
}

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

const listeyiYukle = async () => {
  yukleniyor.value = true
  yuklemeHatasi.value = null
  try {
    const r = await iadeAPI.getAll()
    list.value = unwrapList(r)
  } catch (err) {
    list.value = []
    yuklemeHatasi.value = err?.response?.data?.message || t('iadeler.hataYukleme')
  } finally {
    yukleniyor.value = false
  }
}

const yardimciVerileriYukle = async () => {
  try {
    const [stokRes, cariRes, fatRes, kasaRes, bankaRes] = await Promise.all([
      stokAPI.getAll({ size: 1000 }), cariHesapAPI.getAll({ size: 500 }), faturaAPI.getAll({ size: 500 }),
      kasaAPI.getAll({ size: 200 }), bankaAPI.getAll({ size: 200 })
    ])
    stokList.value = unwrapList(stokRes)
    cariList.value = unwrapList(cariRes)
    // Iade odemeleri TL akisidir; dovizli hesaplar listelenmez.
    kasalar.value = unwrapList(kasaRes).filter(tlHesapMi)
    bankalar.value = unwrapList(bankaRes).filter(tlHesapMi)
    faturaList.value = unwrapList(fatRes).map((f) => ({
      ...f,
      etiket: `${f.faturaNumarasi} (${f.cariHesapAd || '-'}) - ${formatCurrency(f.genelToplam)}`
    }))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('iadeler.hataYukleme'))
  }
}

onMounted(async () => {
  await Promise.all([listeyiYukle(), yardimciVerileriYukle()])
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
    hatalar.value = {}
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
      nedenKodu: null,
      nedenAciklama: '',
      kalemler: (f.kalemler || []).map((k) => ({
        stokId: k.stokId || null,
        miktar: k.adet || 1,
        birimFiyat: k.birimFiyat || 0,
        kdvOrani: k.kdvOrani ?? 20,
        aciklama: k.aciklama || '',
        stokDurumu: 'SATILABILIR',
        hasarAciklama: ''
      }))
    }
    dialog.value = true
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('iadeler.hataYukleme'))
  }
}

const kalemEkle = () => {
  form.value.kalemler.push({
    stokId: null,
    miktar: 1,
    birimFiyat: 0,
    kdvOrani: 20,
    stokDurumu: 'SATILABILIR',
    hasarAciklama: ''
  })
}

const kalemSil = (i) => {
  form.value.kalemler.splice(i, 1)
  hatalar.value = {}
}

const stokDurumuDegistir = (k, durum, i) => {
  k.stokDurumu = durum
  if (durum !== 'HASARLI') k.hasarAciklama = ''
  hataTemizle('hasar_' + i)
}

const dialogAc = (data) => {
  duzenleme.value = !!data
  hatalar.value = {}
  form.value = data
    ? {
        ...data,
        tarih: data.tarih ? new Date(data.tarih) : new Date(),
        tur: data.tur || 'SATIS',
        nedenKodu: data.nedenKodu || null,
        nedenAciklama: data.nedenAciklama || '',
        kalemler: (data.kalemler || []).map((k) => ({
          ...k,
          stokDurumu: k.stokDurumu || 'SATILABILIR',
          hasarAciklama: k.hasarAciklama || ''
        }))
      }
    : bosForm()
  dialog.value = true
}

const kaydet = async () => {
  // Cift gonderim engeli: ayni iade kaydi iki kez olusmasin.
  if (kaydediliyor.value) return
  const formHatalar = {}
  if (!form.value.nedenKodu) formHatalar.nedenKodu = true
  if (form.value.nedenKodu === 'DIGER' && !String(form.value.nedenAciklama || '').trim()) {
    formHatalar.nedenAciklama = true
  }
  form.value.kalemler.forEach((k, i) => {
    if ((k.stokDurumu || 'SATILABILIR') === 'HASARLI' && !String(k.hasarAciklama || '').trim()) {
      formHatalar['hasar_' + i] = true
    }
  })
  hatalar.value = formHatalar
  if (Object.keys(formHatalar).length) {
    toastBildirim.uyari(t('iadeler.formHatali'))
    return
  }
  kaydediliyor.value = true
  try {
    const payload = {
      ...form.value,
      nedenKodu: form.value.nedenKodu,
      nedenAciklama: String(form.value.nedenAciklama || '').trim(),
      tarih: form.value.tarih ? getLocalDateString(form.value.tarih) : null,
      tutar: kalemToplam.value,
      kalemler: form.value.kalemler.map((k) => {
        const durum = k.stokDurumu || 'SATILABILIR'
        return {
          stokId: k.stokId,
          miktar: k.miktar,
          birimFiyat: k.birimFiyat,
          kdvOrani: k.kdvOrani,
          aciklama: k.aciklama || '',
          stokDurumu: durum,
          hasarAciklama: durum === 'HASARLI' ? String(k.hasarAciklama || '').trim() : null
        }
      })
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

// --- Yonetici onayi gerektiren tamamlama (token yalniz bellege gelir) ---
const yoneticiOnayDialog = ref(false)
const yoneticiOnayHatasi = ref('')
const yoneticiOnayYukleniyor = ref(false)
const yoneticiOnayBekleyen = ref(null)

const yoneticiOnayBilgiMetni = computed(() => {
  const tutar = yoneticiOnayBekleyen.value?.tutar
  if (tutar == null) return ''
  return t('iadeler.yoneticiOnayBilgi', { tutar: formatCurrency(tutar) })
})

watch(yoneticiOnayDialog, (acik) => {
  if (!acik) {
    yoneticiOnayHatasi.value = ''
    yoneticiOnayBekleyen.value = null
  }
})

const yoneticiOnayAc = (data) => {
  yoneticiOnayBekleyen.value = data || null
  yoneticiOnayHatasi.value = ''
  yoneticiOnayDialog.value = true
}

const yoneticiOnayGonder = async ({ kullaniciAdi, sifre }) => {
  if (yoneticiOnayYukleniyor.value) return
  yoneticiOnayYukleniyor.value = true
  yoneticiOnayHatasi.value = ''
  let sonuc
  try {
    const r = await posKampanyaAPI.yoneticiOnay({ kullaniciAdi, sifre })
    const veri = r?.data || {}
    sonuc = veri.onayToken
      ? { ok: true, token: veri.onayToken }
      : { ok: false, hata: t('iadeler.yoneticiOnayAlinamadi') }
  } catch (e) {
    const durum = e?.response?.status
    if (!e?.response) sonuc = { ok: false, hata: t('iadeler.yoneticiOnayCevrimdisi') }
    else if (durum === 400 || durum === 401 || durum === 403) {
      sonuc = { ok: false, hata: t('iadeler.yoneticiOnayHatali') }
    } else sonuc = { ok: false, hata: t('iadeler.yoneticiOnayAlinamadi') }
  }
  yoneticiOnayYukleniyor.value = false
  if (!sonuc.ok) {
    yoneticiOnayHatasi.value = sonuc.hata
    return
  }
  const bekleyen = yoneticiOnayBekleyen.value
  yoneticiOnayBekleyen.value = null
  yoneticiOnayDialog.value = false
  if (bekleyen) await durumUygula(bekleyen, 'TAMAMLANDI', sonuc.token)
}

const durumGuncelle = async (data, durum) => {
  // Tamamlama stok + cari (+ para iadesi) etkisi yapar; onay ister.
  if (durum === 'TAMAMLANDI') {
    if (data.yoneticiOnayGerekli === true) {
      yoneticiOnayAc(data)
      return
    }
    confirm.require({
      message: t('iadeler.tamamlaOnayMesaj'),
      header: t('iadeler.tamamla'),
      icon: 'pi pi-exclamation-triangle',
      acceptLabel: t('common.evet'),
      rejectLabel: t('common.vazgec'),
      accept: () => durumUygula(data, durum)
    })
    return
  }
  if (data.durum === 'TAMAMLANDI' && durum === 'IPTAL') {
    confirm.require({
      message: t('iadeler.iptalOnayMesaj'),
      header: t('common.cancel'),
      icon: 'pi pi-exclamation-triangle',
      acceptLabel: t('common.evet'),
      rejectLabel: t('common.vazgec'),
      accept: () => durumUygula(data, durum)
    })
    return
  }
  await durumUygula(data, durum)
}

const durumUygula = async (data, durum, yoneticiOnayToken = null) => {
  try {
    await iadeAPI.durumGuncelle(data.id, durum, yoneticiOnayToken)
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

// --- Iade fisi onizleme / yazdirma ---
const fisDialog = ref(false)
const fisIade = ref(null)

const fisNedenEtiketi = computed(() => nedenEtiketi(fisIade.value?.nedenKodu))

const fisOnizleAc = async (data) => {
  fisIade.value = data
  fisDialog.value = true
  try {
    const r = await iadeAPI.getById(data.id)
    if (r?.data && fisIade.value?.id === data.id) fisIade.value = r.data
  } catch {
    /* listedeki veriyle onizleme gosterilir */
  }
}

const iadeFisiYazdir = () => {
  if (!fisIade.value) return
  const html = iadeFisHtml({
    t,
    iade: fisIade.value,
    nedenEtiketi: fisNedenEtiketi.value,
    sirketAdi: markaAdi.value,
    sirketLogosu: sirketLogosu.value
  })
  const pencere = fisPenceresiAcVeYazdir(html)
  if (!pencere) toastBildirim.hata(t('iadeler.iadeFisiPopupEngellendi'))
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
.form-grid {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}
.form-row-2 {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(14rem, 1fr));
  gap: var(--space-6);
}
.field {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.field label {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.zorunlu {
  color: var(--danger-text);
}
.w-full {
  width: 100%;
}
.fis-no-hucre {
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.islem-kolonu {
  width: 13rem;
}
.alan-hata-metin {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--danger-text);
  font-size: var(--font-xs);
  line-height: 1.4;
}
.kalem-section {
  border-top: 1px solid var(--border);
  padding-top: var(--space-5);
}
.kalem-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: var(--space-4);
  margin-bottom: var(--space-3);
}
.kalem-header h3 {
  margin: 0;
  font-size: var(--font-xl);
}
.kalem-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  margin-bottom: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.kalem-row {
  display: flex;
  gap: var(--space-3);
  align-items: center;
  flex-wrap: wrap;
}
.kalem-stok {
  flex: 2;
  min-width: 10rem;
}
.kalem-miktar {
  flex: 1;
  min-width: 5rem;
}
.kalem-fiyat {
  flex: 1;
  min-width: 6rem;
}
.kalem-kdv {
  width: 5rem;
}
.kalem-sil {
  flex: 0 0 auto;
}
.kalem-durum-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.kalem-durum-etiket {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.kalem-hasar-alan {
  gap: var(--space-1);
}
.kalem-tutar {
  text-align: right;
  font-weight: var(--weight-bold);
  font-size: var(--font-xl);
  padding: var(--space-3) 0;
  border-top: 1px solid var(--border);
  margin-top: var(--space-2);
  font-variant-numeric: tabular-nums;
}

@media (pointer: coarse) {
  .kalem-kart :deep(.p-inputtext),
  .kalem-kart :deep(.p-select),
  .kalem-kart :deep(.p-dropdown),
  .kalem-kart :deep(.p-inputnumber),
  .kalem-kart :deep(.p-togglebutton),
  .kalem-kart :deep(.p-button) {
    min-height: var(--dokunma-hedef);
  }
  .kalem-sil {
    min-width: var(--dokunma-hedef);
  }
}
</style>
