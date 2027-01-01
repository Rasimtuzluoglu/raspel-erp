<template>
  <div class="siparisler-sayfasi">
    <PageHeader
      :title="t('siparisler.title')"
      icon="pi pi-receipt"
    >
      <template #actions>
        <Button
          :label="t('siparisler.newTeklif')"
          icon="pi pi-plus"
          @click="dialogAc()"
        />
      </template>
    </PageHeader>

    <IkincilListeHatasi
      :hata="surucuListeHatasi"
      @tekrar="suruculeriYukle"
    />

    <ListeDurumu
      v-if="hata"
      yuzey
      :hata="hata"
      :yeniden-dene="yukle"
    />

    <div
      v-if="yukleniyor && !siparisler.length"
      class="liste-iskelet"
      role="status"
      :aria-label="t('common.loading')"
    >
      <SkeletonLoader
        :count="6"
        height="44px"
      />
    </div>

    <div
      v-else-if="!hata"
      class="table-container"
    >
      <AppDataTable
        :value="siparisler"
        striped-rows
        :loading="yukleniyor"
        :paginator="false"
      >
        <Column
          field="siparisNo"
          :header="t('siparisler.colNo')"
          sortable
        />
        <Column
          field="tarih"
          :header="t('common.date')"
        />
        <Column
          field="cariHesapAdi"
          :header="t('siparisler.colMusteri')"
        />
        <Column
          field="tur"
          :header="t('siparisler.colTur')"
        >
          <template #body="{ data }">
            {{ durumLabel(data.tur, t) }}
          </template>
        </Column>
        <Column
          field="genelToplam"
          :header="t('common.amount')"
        >
          <template #body="{ data }">
            {{ formatCurrency(data.genelToplam) }}
          </template>
        </Column>
        <Column
          field="durum"
          :header="t('common.status')"
        >
          <template #body="{ data }">
            <Tag
              :value="durumLabel(data.durum, t)"
              :severity="
                data.durum === 'SIPARIS'
                  ? 'info'
                  : data.durum === 'FATURA_KESILDI'
                    ? 'success'
                    : data.durum === 'IPTAL'
                      ? 'danger'
                      : 'warn'
              "
            />
          </template>
        </Column>
        <Column
          :header="t('siparisler.colSofor')"
          style="width: 190px"
        >
          <template #body="{ data }">
            <Dropdown
              :model-value="data.driverId"
              :options="suruculer"
              option-label="ad"
              option-value="id"
              filter
              :placeholder="t('siparisler.soforAta')"
              class="w-full"
              :show-clear="true"
              @update:model-value="(d) => soforAta(data, d)"
            />
          </template>
        </Column>
        <Column
          :header="t('common.actions')"
          style="width: 70px"
        >
          <template #body="{ data }">
            <div class="satir-islemler">
              <SatirEylemleri
                :gorunur="{ duzenle: false, cogalt: false, sil: false }"
                :items="siparisEylemleri(data)"
              />
            </div>
          </template>
        </Column>
        <template #empty>
          <EmptyState
            v-if="!yukleniyor && siparisler.length === 0"
            :message="t('siparisler.empty')"
            :sub-message="t('siparisler.emptyHint')"
            icon="pi pi-shopping-cart"
            :action-label="t('siparisler.newTeklif')"
            action-icon="pi pi-plus"
            @action="dialogAc()"
          />
        </template>
      </AppDataTable>
    </div>

    <AppDialog
      v-model:visible="dialog"
      :header="t('siparisler.dialogTitle')"
      modal
      size="sm"
    >
      <div class="form-grid">
        <div class="field">
          <label for="siparis-teklif-no">{{ t('siparisler.teklifNo') }}</label><InputText
            id="siparis-teklif-no"
            v-model="form.siparisNo"
            class="w-full"
          />
        </div>
        <div class="field">
          <label for="siparis-tarih">{{ t('common.date') }}</label><DatePicker
            v-model="form.tarih"
            input-id="siparis-tarih"
            date-format="dd.mm.yy"
            class="w-full"
          />
        </div>
        <div class="field">
          <label for="siparis-hazirlanma-son-tarihi">{{ t('siparisler.hazirlanmaSonTarihi') }}</label>
          <DatePicker
            v-model="form.hazirlanmaSonTarihi"
            input-id="siparis-hazirlanma-son-tarihi"
            date-format="dd.mm.yy"
            class="w-full"
            :aria-label="t('siparisler.hazirlanmaSonTarihi')"
          />
        </div>
        <div class="field">
          <label for="siparis-musteri">{{ t('siparisler.musteri') }}</label>
          <Dropdown
            v-model="form.cariHesapId"
            input-id="siparis-musteri"
            :options="cariler"
            option-label="ad"
            option-value="id"
            :placeholder="t('common.select')"
            class="w-full"
          />
        </div>
        <div class="field">
          <label for="siparis-aciklama">{{ t('common.description') }}</label><Textarea
            id="siparis-aciklama"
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

    <AppDialog
      v-model:visible="isEmriDialog"
      :header="t('siparisler.isEmriTitle')"
      :modal="true"
      size="sm"
    >
      <div
        v-if="isEmriSiparis"
        class="isemri-siparis"
      >
        {{ t('siparisler.isEmriSiparis') }} <strong>{{ isEmriSiparis.siparisNo }}</strong>
      </div>
      <div class="form-group">
        <label for="isemri-personel">{{ t('siparisler.atanacakPersonel') }}</label>
        <Dropdown
          v-model="isEmriPersonelId"
          input-id="isemri-personel"
          :options="personeller"
          option-label="label"
          option-value="value"
          :placeholder="t('siparisler.personelSecin')"
          filter
          class="w-full"
        />
        <IkincilListeHatasi
          :hata="personelListeHatasi"
          @tekrar="personelleriYukle"
        />
      </div>
      <div class="form-group">
        <label for="isemri-aciklama">{{ t('common.description') }}</label>
        <Textarea
          id="isemri-aciklama"
          v-model="isEmriAciklama"
          rows="3"
          :placeholder="t('siparisler.isEmriAciklama')"
          class="w-full"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="isEmriDialog = false"
        />
        <Button
          :label="t('siparisler.olustur')"
          icon="pi pi-briefcase"
          :loading="isEmriKaydediliyor"
          @click="isEmriOlustur"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useI18n } from 'vue-i18n'
import { siparisAPI, cariHesapAPI, personelAPI, teslimatAPI, uretimAPI, pdfAPI, sohbetEkAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import AppDialog from '../components/AppDialog.vue'
import IkincilListeHatasi from '../components/IkincilListeHatasi.vue'
import { formatCurrency, getLocalDateString, durumLabel } from '../utils/format.js'
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const route = useRoute()
const router = useRouter()

/** Konuya bagli siparis sohbetini acar. */
const sohbetAc = async (d) => {
  if (d?.id == null) return
  try {
    const r = await sohbetEkAPI.baglamOdasi('SIPARIS', d.id)
    const odaId = r?.data?.id ?? r?.data?.odaId
    if (odaId == null) throw new Error('oda')
    router?.push({ path: '/sohbet', query: { oda: odaId } })
  } catch {
    toastBildirim.hata(t('common.islemBasarisiz'))
  }
}

const siparisler = ref([])
const cariler = ref([])
const yukleniyor = ref(false)
const hata = ref(null)
const kaydediliyor = ref(false)
const dialog = ref(false)
const form = ref({ siparisNo: '', tarih: new Date(), hazirlanmaSonTarihi: null, cariHesapId: null, aciklama: '' })

const yukle = async () => {
  yukleniyor.value = true
  hata.value = null
  try {
    const [sR, cR] = await Promise.all([siparisAPI.getAll(), cariHesapAPI.getAll()])
    siparisler.value = unwrapList(sR)
    cariler.value = unwrapList(cR)
    personelleriYukle()
    suruculeriYukle()
  } catch (err) {
    hata.value = err?.response?.data?.message || t('siparisler.hataYukleme')
    toastBildirim.hata(hata.value)
  }
  yukleniyor.value = false
}

onMounted(async () => {
  await yukle()
  if (route?.query?.yeni === '1') dialogAc()
})

const personeller = ref([])
const suruculer = ref([])
const personelListeHatasi = ref(false)
const surucuListeHatasi = ref(false)
const isEmriDialog = ref(false)
const isEmriSiparis = ref(null)
const isEmriPersonelId = ref(null)
const isEmriAciklama = ref('')
const isEmriKaydediliyor = ref(false)

const suruculeriYukle = async () => {
  try {
    const r = await teslimatAPI.suruculer()
    suruculer.value = r.data || []
    surucuListeHatasi.value = false
  } catch {
    suruculer.value = []
    surucuListeHatasi.value = true
  }
}

const soforAta = async (siparis, driverId) => {
  try {
    await siparisAPI.soforAta(siparis.id, driverId)
    siparis.driverId = driverId
    const surucu = suruculer.value.find((s) => s.id === driverId)
    siparis.driverAd = surucu?.ad || ''
    toastBildirim.basarili(t('siparisler.soforAtandi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('siparisler.soforAtanamadi'))
  }
}

const personelleriYukle = async () => {
  try {
    const r = await personelAPI.getAll({ size: 500 })
    const list = unwrapList(r)
    personeller.value = list.map((p) => ({ label: `${p.ad || ''} ${p.soyad || ''}`.trim(), value: p.id }))
    personelListeHatasi.value = false
  } catch {
    personeller.value = []
    personelListeHatasi.value = true
  }
}

const isEmriAc = (siparis) => {
  isEmriSiparis.value = siparis
  isEmriPersonelId.value = null
  isEmriAciklama.value = ''
  isEmriDialog.value = true
}

const isEmriOlustur = async () => {
  isEmriKaydediliyor.value = true
  try {
    await siparisAPI.isEmriOlustur(isEmriSiparis.value.id, {
      personelId: isEmriPersonelId.value,
      aciklama: isEmriAciklama.value
    })
    toastBildirim.basarili(t('siparisler.isEmriOlusturuldu'))
    isEmriDialog.value = false
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('siparisler.isEmriOlusturulamadi'))
  } finally {
    isEmriKaydediliyor.value = false
  }
}

const dialogAc = () => {
  form.value = { siparisNo: 'TKF-' + Date.now(), tarih: new Date(), hazirlanmaSonTarihi: null, cariHesapId: null, aciklama: '' }
  dialog.value = true
}

const kaydet = async () => {
  // Cift gonderim engeli: ayni siparis iki kez olusmasin.
  if (kaydediliyor.value) return
  kaydediliyor.value = true
  try {
    await siparisAPI.create({
      ...form.value,
      tarih: getLocalDateString(form.value.tarih),
      hazirlanmaSonTarihi: form.value.hazirlanmaSonTarihi
        ? getLocalDateString(form.value.hazirlanmaSonTarihi)
        : null
    })
    dialog.value = false
    const r = await siparisAPI.getAll()
    siparisler.value = unwrapList(r)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('siparisler.hataKaydet'))
  }
  kaydediliyor.value = false
}

const siparisEylemleri = (d) => {
  const items = [
    { etiket: t('siparisler.sohbetiAc'), ikon: 'pi pi-comments', islem: () => sohbetAc(d) }
  ]
  if (d.durum === 'TEKLIF') {
    items.push({ etiket: t('siparisler.sipariseCevir'), ikon: 'pi pi-check-circle', islem: () => durumGuncelle(d, 'SIPARIS') })
  }
  // Saha/operasyon akışı: ofis tarafı da durumu ilerletebilir (ölü kayıt kalmasın).
  if (d.durum === 'BEKLIYOR') {
    items.push({ etiket: t('siparisler.hazirlaniyor'), ikon: 'pi pi-box', islem: () => durumGuncelle(d, 'HAZIRLANIYOR') })
  }
  if (d.durum === 'HAZIRLANIYOR') {
    items.push({ etiket: t('siparisler.yolaCikti'), ikon: 'pi pi-truck', islem: () => durumGuncelle(d, 'YOLDA') })
  }
  if (d.durum === 'SIPARIS' || d.durum === 'TESLIM_EDILDI') {
    items.push({ etiket: t('siparisler.faturalastir'), ikon: 'pi pi-file', islem: () => faturaKesOnay(d) })
  }
  if (d.durum === 'FATURA_KESILDI' || d.durum === 'IPTAL') {
    items.push({ etiket: t('siparisler.sipariseGeriAl'), ikon: 'pi pi-undo', islem: () => durumGuncelle(d, 'SIPARIS') })
  }
  if (d.durum !== 'IPTAL' && d.durum !== 'FATURA_KESILDI') {
    items.push({ etiket: t('siparisler.iptalEt'), ikon: 'pi pi-times-circle', islem: () => durumGuncelle(d, 'IPTAL') })
  }
  items.push({ etiket: t('siparisler.isEmriOlustur'), ikon: 'pi pi-briefcase', islem: () => isEmriAc(d) })
  items.push({ etiket: t('siparisler.pdf'), ikon: 'pi pi-file-pdf', islem: () => pdfIndir(d) })
  if (d.durum !== 'IPTAL') {
    items.push({ etiket: t('uretim.siparistenEmir'), ikon: 'pi pi-cog', islem: () => uretimEmriOlustur(d) })
  }
  items.push({ etiket: t('common.delete'), ikon: 'pi pi-trash', sinif: 'eylem-sil', islem: () => sil(d) })
  return items
}

// Faturalaştırma yanlış tıkla yapılmamalı: onay ister; müşteriye otomatik e-posta gitmez.
const faturaKesOnay = (d) => {
  confirm.require({
    message: t('siparisler.faturalastirOnay', { no: d.siparisNo || d.id }),
    header: t('siparisler.faturalastir'),
    icon: 'pi pi-file',
    acceptLabel: t('common.evet'),
    rejectLabel: t('common.vazgec'),
    accept: () => durumGuncelle(d, 'FATURA_KESILDI')
  })
}

const uretimEmriOlustur = (siparis) => {
  confirm.require({
    message: t('uretim.siparistenEmirOnay'),
    header: t('uretim.title'),
    icon: 'pi pi-cog',
    acceptLabel: t('uretim.olustur'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        const r = await uretimAPI.siparistenEmir(siparis.id)
        const adet = (r.data || []).length
        toastBildirim.basarili(t('uretim.emirOlusturulduN', { n: adet }))
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('uretim.emirOlusturulamadi'))
      }
    },
    reject: () => {}
  })
}

const pdfIndir = async (data) => {
  try {
    const res = await pdfAPI.siparis(data.id)
    const url = window.URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }))
    const link = document.createElement('a')
    link.href = url
    link.download = `siparis_${data.siparisNo || data.id}.pdf`
    document.body.appendChild(link)
    link.click()
    link.remove()
    setTimeout(() => window.URL.revokeObjectURL(url), 60000)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('siparisler.pdfIndirilemedi'))
  }
}

const durumGuncelle = async (data, durum) => {
  try {
    await siparisAPI.durumGuncelle(data.id, durum)
    const r = await siparisAPI.getAll()
    siparisler.value = unwrapList(r)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('siparisler.hataDurum'))
  }
}

const sil = (data) => {
  confirm.require({
    message: t('common.confirmDelete'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await siparisAPI.delete(data.id)
        siparisler.value = siparisler.value.filter((s) => s.id !== data.id)
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || err?.message || t('siparisler.hataSil'))
      }
    },
    reject: () => {}
  })
}
</script>

<style scoped>
.siparisler-sayfasi {
  padding: 0;
}
.table-container {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.liste-iskelet {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.satir-islemler {
  display: flex;
  align-items: center;
  gap: var(--space-1);
}
.sayfa-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}
.sayfa-baslik h1 {
  margin: 0;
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
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
</style>
