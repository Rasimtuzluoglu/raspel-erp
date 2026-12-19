<template>
  <div class="pos-kampanyalar-sayfasi">
    <PageHeader
      :title="t('posKampanyalar.title')"
      icon="pi pi-ticket"
    >
      <template #actions>
        <Button
          v-if="yonetebilir && aktifSekme === 'kampanyalar'"
          :label="t('posKampanyalar.yeniKampanya')"
          icon="pi pi-plus"
          data-test="pos-yeni-kampanya"
          @click="kampanyaDialogAc(null)"
        />
        <Button
          v-else-if="yonetebilir && aktifSekme === 'hediyeCekleri'"
          :label="t('posKampanyalar.yeniHediyeCeki')"
          icon="pi pi-plus"
          data-test="pos-yeni-hediye-ceki"
          @click="hediyeCekiDialogAc(null)"
        />
      </template>
    </PageHeader>

    <Message
      severity="info"
      :closable="false"
      class="bilgi-kutu"
    >
      <i
        class="pi pi-info-circle mr-2"
        aria-hidden="true"
      />{{ t('posKampanyalar.bilgi') }}
    </Message>

    <div class="sekme-satiri">
      <AppSegment
        v-model="aktifSekme"
        :options="sekmeSecenekleri"
        boyut="md"
        :allow-empty="false"
        :aria-etiketi="t('posKampanyalar.title')"
      />
    </div>

    <!-- ============================= KAMPANYALAR ============================= -->
    <section
      v-if="aktifSekme === 'kampanyalar'"
      role="region"
      :aria-label="t('posKampanyalar.tabKampanyalar')"
    >
      <ListeDurumu
        v-if="kampanyaYukleniyor || kampanyaHatasi"
        :yukleniyor="kampanyaYukleniyor"
        :hata="kampanyaHatasi"
        :bos="false"
        :iskelet-satir="5"
        :yeniden-dene="kampanyalariYukle"
      />

      <DataTable
        v-else
        :value="kampanyalar"
        striped-rows
        responsive-layout="scroll"
        data-test="pos-kampanya-tablosu"
      >
        <template #empty>
          <EmptyState
            icon="pi pi-ticket"
            :message="t('posKampanyalar.empty')"
            :action-label="yonetebilir ? t('posKampanyalar.yeniKampanya') : ''"
            action-icon="pi pi-plus"
            @action="kampanyaDialogAc(null)"
          />
        </template>
        <Column
          field="ad"
          :header="t('posKampanyalar.kampanyaAdi')"
          sortable
        >
          <template #body="{ data }">
            <div class="kampanya-hucre">
              <strong class="kampanya-hucre-ad">{{ data.ad }}</strong>
              <div class="kampanya-hucre-alt">
                <Tag
                  :value="turEtiketi(data.tur)"
                  severity="info"
                />
                <span class="kampanya-hucre-deger">{{ degerOzeti(data) }}</span>
              </div>
            </div>
          </template>
        </Column>
        <Column :header="t('posKampanyalar.kapsam')">
          <template #body="{ data }">
            <span class="kapsam-metni">{{ kapsamMetni(data) }}</span>
          </template>
        </Column>
        <Column :header="t('posKampanyalar.hedefSegment')">
          <template #body="{ data }">
            <Tag
              v-if="data.hedefSegment"
              :value="segmentEtiketi(data.hedefSegment)"
              severity="info"
            />
            <span
              v-else
              class="bos-deger"
            >{{ t('posKampanyalar.segmentTum') }}</span>
          </template>
        </Column>
        <Column :header="t('posKampanyalar.kosullar')">
          <template #body="{ data }">
            <span class="kosul-metni">{{ kosullarMetni(data) }}</span>
          </template>
        </Column>
        <Column :header="t('posKampanyalar.kuponKodu')">
          <template #body="{ data }">
            <Tag
              v-if="data.kuponKodu"
              :value="data.kuponKodu"
              severity="warning"
            />
            <span
              v-else
              class="bos-deger"
            >—</span>
          </template>
        </Column>
        <Column
          field="oncelik"
          :header="t('posKampanyalar.oncelik')"
          sortable
        />
        <Column :header="t('posKampanyalar.birlesebilir')">
          <template #body="{ data }">
            <Tag
              :value="data.birlesebilir === false ? t('posKampanyalar.birlesmez') : t('posKampanyalar.birlesir')"
              :severity="data.birlesebilir === false ? 'secondary' : 'success'"
            />
          </template>
        </Column>
        <Column :header="t('posKampanyalar.gecerlilik')">
          <template #body="{ data }">
            <span class="tarih-metni">{{ tarihAraligi(data) }}</span>
          </template>
        </Column>
        <Column :header="t('common.status')">
          <template #body="{ data }">
            <Tag
              :value="data.aktif ? t('posKampanyalar.aktif') : t('posKampanyalar.pasif')"
              :severity="data.aktif ? 'success' : 'danger'"
            />
          </template>
        </Column>
        <Column
          v-if="yonetebilir"
          :header="t('common.actions')"
        >
          <template #body="{ data }">
            <div class="islem-butonlari">
              <Button
                icon="pi pi-pencil"
                :aria-label="t('posKampanyalar.duzenle')"
                :title="t('posKampanyalar.duzenle')"
                class="p-button-rounded p-button-text p-button-sm"
                @click="kampanyaDialogAc(data)"
              />
              <Button
                icon="pi pi-trash"
                :aria-label="t('posKampanyalar.sil')"
                :title="t('posKampanyalar.sil')"
                class="p-button-rounded p-button-text p-button-danger p-button-sm"
                @click="kampanyaSil(data)"
              />
            </div>
          </template>
        </Column>
      </DataTable>
    </section>

    <!-- ============================ HEDIYE CEKLERI ============================ -->
    <section
      v-else-if="aktifSekme === 'hediyeCekleri'"
      role="region"
      :aria-label="t('posKampanyalar.tabHediyeCekleri')"
    >
      <p class="sekme-bilgi">
        {{ t('posKampanyalar.hediyeCekiBilgi') }}
      </p>
      <ListeDurumu
        v-if="hediyeYukleniyor || hediyeHatasi"
        :yukleniyor="hediyeYukleniyor"
        :hata="hediyeHatasi"
        :bos="false"
        :iskelet-satir="5"
        :yeniden-dene="hediyeCekleriYukle"
      />

      <DataTable
        v-else
        :value="hediyeCekleri"
        striped-rows
        responsive-layout="scroll"
        data-test="pos-hediye-ceki-tablosu"
      >
        <template #empty>
          <EmptyState
            icon="pi pi-gift"
            :message="t('posKampanyalar.hediyeCekiEmpty')"
            :action-label="yonetebilir ? t('posKampanyalar.yeniHediyeCeki') : ''"
            action-icon="pi pi-plus"
            @action="hediyeCekiDialogAc(null)"
          />
        </template>
        <Column
          field="kod"
          :header="t('posKampanyalar.hediyeCekiKodu')"
          sortable
        >
          <template #body="{ data }">
            <div class="kampanya-hucre">
              <strong class="kampanya-hucre-ad">{{ data.kod }}</strong>
              <small
                v-if="data.aciklama"
                class="kampanya-hucre-not"
              >{{ data.aciklama }}</small>
            </div>
          </template>
        </Column>
        <Column :header="t('posKampanyalar.tutar')">
          <template #body="{ data }">
            <span class="tutar-deger">{{ formatCurrency(data.tutar) }}</span>
          </template>
        </Column>
        <Column :header="t('posKampanyalar.kullanilanTutar')">
          <template #body="{ data }">
            <span class="tutar-deger">{{ formatCurrency(kullanilanTutar(data)) }}</span>
          </template>
        </Column>
        <Column :header="t('posKampanyalar.kalanTutar')">
          <template #body="{ data }">
            <span
              class="tutar-deger"
              :class="{ 'tutar-sifir': Number(data.kalanTutar) <= 0 }"
            >{{ formatCurrency(data.kalanTutar) }}</span>
          </template>
        </Column>
        <Column :header="t('posKampanyalar.gecerlilik')">
          <template #body="{ data }">
            <span class="tarih-metni">{{ tarihAraligi(data) }}</span>
          </template>
        </Column>
        <Column :header="t('common.status')">
          <template #body="{ data }">
            <Tag
              :value="data.aktif ? t('posKampanyalar.aktif') : t('posKampanyalar.pasif')"
              :severity="data.aktif ? 'success' : 'danger'"
            />
          </template>
        </Column>
        <Column
          v-if="yonetebilir"
          :header="t('common.actions')"
        >
          <template #body="{ data }">
            <div class="islem-butonlari">
              <Button
                icon="pi pi-pencil"
                :aria-label="t('posKampanyalar.hediyeCekiDuzenle')"
                :title="t('posKampanyalar.hediyeCekiDuzenle')"
                class="p-button-rounded p-button-text p-button-sm"
                @click="hediyeCekiDialogAc(data)"
              />
            </div>
          </template>
        </Column>
      </DataTable>
    </section>

    <!-- ================================ AYARLAR ================================ -->
    <section
      v-else
      class="ayarlar-panel"
      role="region"
      :aria-label="t('posKampanyalar.tabAyarlar')"
    >
      <p class="sekme-bilgi">
        {{ t('posKampanyalar.ayarlarBilgi') }}
      </p>

      <p
        v-if="ayarlarHatasi"
        class="form-hata"
        role="alert"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        {{ ayarlarHatasi }}
      </p>

      <ListeDurumu
        v-if="ayarlarYukleniyor"
        :yukleniyor="true"
        :bos="false"
        :iskelet-satir="2"
      />

      <div
        v-else
        class="ayarlar-grid"
      >
        <FormField
          :label="t('posKampanyalar.yoneticiOnayEsigiTutar')"
          :hint="t('posKampanyalar.sifirDevreDisi')"
          :error="ayarlarHatalar.tutar"
        >
          <template #default="{ id, hatali }">
            <InputNumber
              v-model="ayarlarForm.yoneticiOnayEsigiTutar"
              data-test="ayar-tutar"
              :input-id="id"
              :min="0"
              mode="currency"
              currency="TRY"
              locale="tr-TR"
              class="w-full"
              :invalid="hatali"
            />
          </template>
        </FormField>
        <FormField
          :label="t('posKampanyalar.yoneticiOnayEsigiYuzde')"
          :hint="t('posKampanyalar.sifirDevreDisi')"
          :error="ayarlarHatalar.yuzde"
        >
          <template #default="{ id, hatali }">
            <InputNumber
              v-model="ayarlarForm.yoneticiOnayEsigiYuzde"
              data-test="ayar-yuzde"
              :input-id="id"
              :min="0"
              :max="100"
              :min-fraction-digits="0"
              :max-fraction-digits="2"
              suffix=" %"
              class="w-full"
              :invalid="hatali"
            />
          </template>
        </FormField>
        <FormField
          :label="t('posKampanyalar.iadeOnayEsigiTutar')"
          :hint="t('posKampanyalar.sifirDevreDisi')"
          :error="ayarlarHatalar.iadeEsik"
        >
          <template #default="{ id, hatali }">
            <InputNumber
              v-model="ayarlarForm.iadeOnayEsigiTutar"
              data-test="ayar-iade-esik"
              :input-id="id"
              :min="0"
              mode="currency"
              currency="TRY"
              locale="tr-TR"
              class="w-full"
              :invalid="hatali"
            />
          </template>
        </FormField>
      </div>

      <div
        v-if="!ayarlarYukleniyor && yonetebilir"
        class="ayarlar-alt"
      >
        <Button
          :label="t('posKampanyalar.ayarlarKaydet')"
          icon="pi pi-check"
          :loading="ayarlarKaydediliyor"
          data-test="pos-ayarlar-kaydet"
          @click="ayarlariKaydet"
        />
      </div>
    </section>

    <PosKampanyaFormDialog
      v-model:visible="kampanyaDialog"
      :kampanya="duzenlenenKampanya"
      :stoklar="stoklar"
      :kaydediliyor="kampanyaKaydediliyor"
      :hata="kampanyaKaydetHatasi"
      @kaydet="kampanyaKaydet"
    />

    <PosHediyeCekiFormDialog
      v-model:visible="hediyeCekiDialog"
      :hediye-ceki="duzenlenenHediyeCeki"
      :kaydediliyor="hediyeKaydediliyor"
      :hata="hediyeKaydetHatasi"
      @kaydet="hediyeCekiKaydet"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useConfirm } from 'primevue/useconfirm'
import AppSegment from '../components/AppSegment.vue'
import FormField from '../components/FormField.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import PosKampanyaFormDialog from '../components/PosKampanyaFormDialog.vue'
import PosHediyeCekiFormDialog from '../components/PosHediyeCekiFormDialog.vue'
import { posKampanyaAPI, stokAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatCurrency, formatDate } from '../utils/format.js'
import { kurusYuvarla } from '../utils/posKampanya.js'

/**
 * POS KAMPANYALARI — yonetim ekrani (ADMIN / MUHASEBE).
 *
 * Uc sekme: kampanyalar (CRUD), hediye cekleri (olustur/duzenle; tutar ve
 * kalan bakiye degistirilemez), ayarlar (manuel indirim yonetici onay
 * esikleri; 0 = ilgili kural devre disi).
 */
const { t } = useI18n()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const authStore = useAuthStore()

const yonetebilir = computed(() =>
  ['ADMIN', 'MUHASEBE'].includes(authStore?.kullanici?.role || '')
)

const aktifSekme = ref('kampanyalar')
const sekmeSecenekleri = computed(() => [
  { label: t('posKampanyalar.tabKampanyalar'), value: 'kampanyalar' },
  { label: t('posKampanyalar.tabHediyeCekleri'), value: 'hediyeCekleri' },
  { label: t('posKampanyalar.tabAyarlar'), value: 'ayarlar' }
])

// ------------------------------- KAMPANYALAR -------------------------------
const kampanyalar = ref([])
const kampanyaYukleniyor = ref(false)
const kampanyaHatasi = ref(null)
const kampanyaDialog = ref(false)
const duzenlenenKampanya = ref(null)
const kampanyaKaydediliyor = ref(false)
const kampanyaKaydetHatasi = ref('')
const stoklar = ref([])

const kampanyalariYukle = async () => {
  kampanyaYukleniyor.value = true
  kampanyaHatasi.value = null
  try {
    const r = await posKampanyaAPI.getAll()
    kampanyalar.value = Array.isArray(r.data) ? r.data : unwrapList(r)
  } catch (e) {
    kampanyaHatasi.value = e?.response?.data?.message || t('posKampanyalar.hataYukleme')
    toastBildirim.hata(t('posKampanyalar.hataYukleme'))
  } finally {
    kampanyaYukleniyor.value = false
  }
}

const kampanyaDialogAc = (kampanya = null) => {
  duzenlenenKampanya.value = kampanya
  kampanyaKaydetHatasi.value = ''
  kampanyaDialog.value = true
}

const kampanyaKaydet = async (payload) => {
  if (kampanyaKaydediliyor.value) return
  kampanyaKaydediliyor.value = true
  kampanyaKaydetHatasi.value = ''
  try {
    if (duzenlenenKampanya.value?.id) {
      await posKampanyaAPI.update(duzenlenenKampanya.value.id, payload)
    } else {
      await posKampanyaAPI.create(payload)
    }
    kampanyaDialog.value = false
    toastBildirim.basarili(t('posKampanyalar.kaydedildi'))
    await kampanyalariYukle()
  } catch (e) {
    kampanyaKaydetHatasi.value = e?.response?.data?.message || t('posKampanyalar.kaydetHatasi')
  } finally {
    kampanyaKaydediliyor.value = false
  }
}

const kampanyaSil = (kampanya) => {
  confirm.require({
    message: t('posKampanyalar.silmeOnayi', { ad: kampanya.ad }),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await posKampanyaAPI.delete(kampanya.id)
        await kampanyalariYukle()
        toastBildirim.basarili(t('posKampanyalar.silindi'))
      } catch (e) {
        toastBildirim.hata(e?.response?.data?.message || t('posKampanyalar.silmeHatasi'))
      }
    },
    reject: () => {}
  })
}

const turEtiketi = (tur) => {
  if (tur === 'YUZDE') return t('posKampanyalar.turYuzde')
  if (tur === 'TUTAR') return t('posKampanyalar.turTutar')
  if (tur === 'AL_X_ODE_Y') return t('posKampanyalar.turAlXOdeY')
  return tur || '—'
}

const degerOzeti = (k) => {
  if (!k) return '—'
  if (k.tur === 'YUZDE') return `%${Number(k.deger ?? 0)}`
  if (k.tur === 'TUTAR') return formatCurrency(k.deger)
  if (k.tur === 'AL_X_ODE_Y') {
    return t('posKampanyalar.alXOdeY', { al: k.alAdet ?? 0, ode: k.odeAdet ?? 0 })
  }
  return '—'
}

const kapsamMetni = (k) => {
  if (!k?.kapsamTuru || k.kapsamTuru === 'TUM_SEPET') {
    return t('posKampanyalar.kapsamTumSepet')
  }
  const hedef = k.hedefAd || k.hedefDeger || '—'
  if (k.kapsamTuru === 'URUN') return `${t('posKampanyalar.kapsamUrun')}: ${hedef}`
  if (k.kapsamTuru === 'KATEGORI') return `${t('posKampanyalar.kapsamKategori')}: ${hedef}`
  if (k.kapsamTuru === 'MARKA') return `${t('posKampanyalar.kapsamMarka')}: ${hedef}`
  return hedef
}

const segmentEtiketi = (segment) => {
  const anahtar = {
    YENI_MUSTERI: 'posKampanyalar.segmentYeni',
    SADIK_MUSTERI: 'posKampanyalar.segmentSadik',
    BORCLU_MUSTERI: 'posKampanyalar.segmentBorclu',
    PUANLI_MUSTERI: 'posKampanyalar.segmentPuanli'
  }[segment]
  return anahtar ? t(anahtar) : String(segment || '')
}

const kosullarMetni = (k) => {
  if (!k) return '—'
  const parcalar = []
  if (k.minTutar != null && Number(k.minTutar) > 0) {
    parcalar.push(t('posKampanyalar.kosulMinTutar', { tutar: formatCurrency(k.minTutar) }))
  }
  if (k.minAdet != null && Number(k.minAdet) > 0) {
    parcalar.push(t('posKampanyalar.kosulMinAdet', { n: k.minAdet }))
  }
  if (k.maksimumIndirim != null && Number(k.maksimumIndirim) > 0) {
    parcalar.push(
      t('posKampanyalar.kosulMaksIndirim', { tutar: formatCurrency(k.maksimumIndirim) })
    )
  }
  return parcalar.length ? parcalar.join(' · ') : '—'
}

const tarihMetni = (deger) => (deger ? formatDate(deger) : '…')

const tarihAraligi = (k) => {
  if (!k?.gecerliBaslangic && !k?.gecerliBitis) return t('posKampanyalar.sinirsiz')
  return `${tarihMetni(k.gecerliBaslangic)} – ${tarihMetni(k.gecerliBitis)}`
}

// ------------------------------ HEDIYE CEKLERI ------------------------------
const hediyeCekleri = ref([])
const hediyeYukleniyor = ref(false)
const hediyeHatasi = ref(null)
const hediyeCekiDialog = ref(false)
const duzenlenenHediyeCeki = ref(null)
const hediyeKaydediliyor = ref(false)
const hediyeKaydetHatasi = ref('')

const hediyeCekleriYukle = async () => {
  hediyeYukleniyor.value = true
  hediyeHatasi.value = null
  try {
    const r = await posKampanyaAPI.hediyeCekleriGetAll()
    hediyeCekleri.value = Array.isArray(r.data) ? r.data : unwrapList(r)
  } catch (e) {
    hediyeHatasi.value = e?.response?.data?.message || t('posKampanyalar.hataYukleme')
    toastBildirim.hata(t('posKampanyalar.hataYukleme'))
  } finally {
    hediyeYukleniyor.value = false
  }
}

const hediyeCekiDialogAc = (hediyeCeki = null) => {
  duzenlenenHediyeCeki.value = hediyeCeki
  hediyeKaydetHatasi.value = ''
  hediyeCekiDialog.value = true
}

const hediyeCekiKaydet = async (payload) => {
  if (hediyeKaydediliyor.value) return
  hediyeKaydediliyor.value = true
  hediyeKaydetHatasi.value = ''
  try {
    if (duzenlenenHediyeCeki.value?.id) {
      await posKampanyaAPI.hediyeCekiGuncelle(duzenlenenHediyeCeki.value.id, payload)
    } else {
      await posKampanyaAPI.hediyeCekiOlustur(payload)
    }
    hediyeCekiDialog.value = false
    toastBildirim.basarili(
      duzenlenenHediyeCeki.value?.id
        ? t('posKampanyalar.guncellendi')
        : t('posKampanyalar.olusturuldu')
    )
    await hediyeCekleriYukle()
  } catch (e) {
    hediyeKaydetHatasi.value = e?.response?.data?.message || t('posKampanyalar.kaydetHatasi')
  } finally {
    hediyeKaydediliyor.value = false
  }
}

const kullanilanTutar = (hediyeCeki) => {
  const tutar = Number(hediyeCeki?.tutar) || 0
  const kalan = Number(hediyeCeki?.kalanTutar) || 0
  return Math.max(0, kurusYuvarla(tutar - kalan))
}

// ---------------------------------- AYARLAR ----------------------------------
const ayarlarYukleniyor = ref(false)
const ayarlarKaydediliyor = ref(false)
const ayarlarHatasi = ref('')
const ayarlarHatalar = ref({})
const ayarlarForm = ref({
  yoneticiOnayEsigiTutar: 0,
  yoneticiOnayEsigiYuzde: 0,
  iadeOnayEsigiTutar: 0
})

const ayarlariYukle = async () => {
  ayarlarYukleniyor.value = true
  ayarlarHatasi.value = ''
  try {
    const r = await posKampanyaAPI.ayarlarGet()
    const d = r?.data || {}
    ayarlarForm.value = {
      yoneticiOnayEsigiTutar: d.yoneticiOnayEsigiTutar != null ? Number(d.yoneticiOnayEsigiTutar) : 0,
      yoneticiOnayEsigiYuzde: d.yoneticiOnayEsigiYuzde != null ? Number(d.yoneticiOnayEsigiYuzde) : 0,
      iadeOnayEsigiTutar: d.iadeOnayEsigiTutar != null ? Number(d.iadeOnayEsigiTutar) : 0
    }
  } catch (e) {
    ayarlarHatasi.value = e?.response?.data?.message || t('posKampanyalar.ayarlarHata')
  } finally {
    ayarlarYukleniyor.value = false
  }
}

const ayarlariKaydet = async () => {
  if (ayarlarKaydediliyor.value) return
  const tutar = Number(ayarlarForm.value.yoneticiOnayEsigiTutar) || 0
  const yuzde = Number(ayarlarForm.value.yoneticiOnayEsigiYuzde) || 0
  const iadeEsik = Number(ayarlarForm.value.iadeOnayEsigiTutar) || 0
  const hatalar = {}
  if (tutar < 0) hatalar.tutar = t('posKampanyalar.dogrulamaEsikTutar')
  if (yuzde < 0 || yuzde > 100) hatalar.yuzde = t('posKampanyalar.dogrulamaEsikYuzde')
  if (iadeEsik < 0) hatalar.iadeEsik = t('posKampanyalar.dogrulamaEsikTutar')
  ayarlarHatalar.value = hatalar
  if (Object.keys(hatalar).length) return

  ayarlarKaydediliyor.value = true
  ayarlarHatasi.value = ''
  try {
    const r = await posKampanyaAPI.ayarlarUpdate({
      yoneticiOnayEsigiTutar: kurusYuvarla(tutar),
      yoneticiOnayEsigiYuzde: kurusYuvarla(yuzde),
      iadeOnayEsigiTutar: kurusYuvarla(iadeEsik)
    })
    const d = r?.data
    if (d) {
      ayarlarForm.value = {
        yoneticiOnayEsigiTutar: d.yoneticiOnayEsigiTutar != null ? Number(d.yoneticiOnayEsigiTutar) : 0,
        yoneticiOnayEsigiYuzde: d.yoneticiOnayEsigiYuzde != null ? Number(d.yoneticiOnayEsigiYuzde) : 0,
        iadeOnayEsigiTutar: d.iadeOnayEsigiTutar != null ? Number(d.iadeOnayEsigiTutar) : 0
      }
    }
    toastBildirim.basarili(t('posKampanyalar.ayarlarKaydedildi'))
  } catch (e) {
    ayarlarHatasi.value = e?.response?.data?.message || t('posKampanyalar.ayarlarHata')
  } finally {
    ayarlarKaydediliyor.value = false
  }
}

onMounted(() => {
  kampanyalariYukle()
  hediyeCekleriYukle()
  ayarlariYukle()
  stokAPI
    .getAll({ size: 500 })
    .then((r) => {
      stoklar.value = unwrapList(r)
    })
    .catch(() => {
      stoklar.value = []
    })
})
</script>

<style scoped>
.pos-kampanyalar-sayfasi {
  padding: 0;
  min-width: 0;
}
.bilgi-kutu {
  margin-bottom: var(--space-4);
}
.sekme-satiri {
  margin-bottom: var(--space-4);
  max-width: 100%;
}
.sekme-bilgi {
  margin: 0 0 var(--space-3);
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
}
.kampanya-hucre {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.kampanya-hucre-ad {
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.kampanya-hucre-alt {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.kampanya-hucre-deger {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.kampanya-hucre-not {
  font-size: var(--font-xs);
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.kapsam-metni,
.kosul-metni,
.tarih-metni {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.tarih-metni {
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}
.tutar-deger {
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.tutar-sifir {
  color: var(--text-muted);
}
.bos-deger {
  color: var(--text-muted);
}
.islem-butonlari {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
}
.islem-butonlari :deep(.p-button) {
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
}
.ayarlar-panel {
  max-width: 720px;
}
.ayarlar-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}
.ayarlar-grid :deep(.form-field) {
  margin-bottom: 0;
  min-width: 0;
}
.ayarlar-alt {
  margin-top: var(--space-5);
  display: flex;
  justify-content: flex-end;
}
.form-hata {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0 0 var(--space-4);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  line-height: 1.45;
}
@media (max-width: 640px) {
  .ayarlar-grid {
    grid-template-columns: 1fr;
  }
  .ayarlar-alt :deep(.p-button) {
    width: 100%;
    min-height: var(--dokunma-hedef);
  }
}
@media (pointer: coarse) {
  .pos-kampanyalar-sayfasi :deep(.p-datatable-tbody > tr > td .p-button),
  .sekme-satiri :deep(.p-togglebutton) {
    min-height: var(--dokunma-hedef);
  }
}
</style>
