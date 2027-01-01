<template>
  <div class="demirbas-sayfasi">
    <PageHeader
      :title="t('demirbas.title')"
      :subtitle="t('demirbas.subtitle')"
      icon="pi pi-building"
    >
      <template #actions>
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          class="p-button-text p-button-sm"
          :loading="yukleniyor"
          data-test="dm-yenile"
          @click="yukle"
        />
        <Button
          :label="t('demirbas.excel')"
          icon="pi pi-file-excel"
          class="p-button-outlined p-button-sm"
          data-test="dm-excel"
          @click="excelIndir"
        />
        <Button
          :label="t('demirbas.donemIsle')"
          icon="pi pi-calendar-plus"
          class="p-button-outlined p-button-sm"
          data-test="dm-donem-ac"
          @click="donemAc"
        />
        <Button
          :label="t('demirbas.yeni')"
          icon="pi pi-plus"
          data-test="dm-yeni"
          @click="formAc()"
        />
      </template>
    </PageHeader>

    <div class="dm-kpi-grid">
      <div class="dm-kpi">
        <span>{{ t('demirbas.kpiToplamVarlik') }}</span>
        <strong data-test="dm-kpi-toplam">{{ ozet.toplamVarlik ?? 0 }}</strong>
        <small>{{ t('demirbas.kpiAktifVarlik', { n: ozet.aktifVarlik ?? 0 }) }}</small>
      </div>
      <div class="dm-kpi">
        <span>{{ t('demirbas.kpiToplamMaliyet') }}</span>
        <strong>{{ formatCurrency(ozet.toplamMaliyet) }}</strong>
      </div>
      <div class="dm-kpi">
        <span>{{ t('demirbas.kpiBirikmis') }}</span>
        <strong class="bilgi">{{ formatCurrency(ozet.birikmisAmortisman) }}</strong>
      </div>
      <div class="dm-kpi">
        <span>{{ t('demirbas.kpiNetDefter') }}</span>
        <strong class="iyi">{{ formatCurrency(ozet.netDefterDegeri) }}</strong>
      </div>
      <div class="dm-kpi">
        <span>{{ t('demirbas.kpiBuYilGider') }}</span>
        <strong class="uyari">{{ formatCurrency(ozet.buYilAmortisman) }}</strong>
      </div>
    </div>

    <div class="dm-arac">
      <InputText
        v-model="arama"
        :placeholder="t('demirbas.aramaYerTutucu')"
        :aria-label="t('demirbas.aramaYerTutucu')"
        class="dm-arama"
        data-test="dm-arama"
      />
      <Dropdown
        v-model="durumFiltre"
        :options="durumSecenekleri"
        option-label="etiket"
        option-value="deger"
        :aria-label="t('common.status')"
        class="dm-durum"
        data-test="dm-durum"
      />
    </div>

    <ListeDurumu
      v-if="hata"
      yuzey
      :hata="hata"
      :yeniden-dene="yukle"
    />

    <DataTable
      v-else
      :value="filtreliListe"
      data-key="id"
      class="dm-tablo"
      striped-rows
      :loading="yukleniyor"
      paginator
      :rows="10"
      :rows-per-page-options="[10, 20, 50]"
      responsive-layout="scroll"
    >
      <template #empty>
        <EmptyState
          :message="t('demirbas.bos')"
          :sub-message="t('demirbas.bosAlt')"
          icon="pi pi-building"
          :action-label="t('demirbas.yeni')"
          action-icon="pi pi-plus"
          @action="formAc()"
        />
      </template>
      <Column
        field="demirbasKodu"
        :header="t('demirbas.kod')"
        sortable
      />
      <Column
        field="ad"
        :header="t('demirbas.ad')"
        sortable
      />
      <Column
        field="kategori"
        :header="t('demirbas.kategori')"
        sortable
      />
      <Column
        field="alisTarihi"
        :header="t('demirbas.alisTarihi')"
        sortable
      >
        <template #body="{ data }">
          {{ formatDate(data.alisTarihi) }}
        </template>
      </Column>
      <Column
        field="maliyetBedeli"
        :header="t('demirbas.maliyetBedeli')"
        sortable
      >
        <template #body="{ data }">
          {{ formatCurrency(data.maliyetBedeli) }}
        </template>
      </Column>
      <Column
        field="birikmisAmortisman"
        :header="t('demirbas.birikmisAmortisman')"
        sortable
      >
        <template #body="{ data }">
          {{ formatCurrency(data.birikmisAmortisman) }}
        </template>
      </Column>
      <Column
        field="netDefterDegeri"
        :header="t('demirbas.netDefterDegeri')"
        sortable
      >
        <template #body="{ data }">
          {{ formatCurrency(data.netDefterDegeri) }}
        </template>
      </Column>
      <Column
        field="durum"
        :header="t('common.status')"
        style="width: 150px"
      >
        <template #body="{ data }">
          <Tag
            :value="durumEtiketi(data.durum)"
            :severity="durumSeverity(data.durum)"
          />
        </template>
      </Column>
      <Column
        :header="t('common.actions')"
        style="width: 230px"
      >
        <template #body="{ data }">
          <div class="dm-aksiyonlar">
            <Button
              icon="pi pi-list"
              class="p-button-text p-button-sm"
              :aria-label="t('demirbas.plan')"
              :title="t('demirbas.plan')"
              :data-test="`dm-plan-${data.id}`"
              @click="detayAc(data)"
            />
            <Button
              v-if="data.durum === 'AKTIF' || data.durum === 'TAMAMEN_AMORTIS'"
              icon="pi pi-pencil"
              class="p-button-text p-button-sm"
              :aria-label="t('common.edit')"
              :title="t('common.edit')"
              :data-test="`dm-duzenle-${data.id}`"
              @click="formAc(data)"
            />
            <Button
              v-if="data.durum === 'AKTIF' || data.durum === 'TAMAMEN_AMORTIS'"
              icon="pi pi-sign-out"
              class="p-button-text p-button-sm"
              :aria-label="t('demirbas.cikis')"
              :title="t('demirbas.cikis')"
              :data-test="`dm-cikis-${data.id}`"
              @click="cikisAc(data)"
            />
            <Button
              v-if="(data.durum === 'AKTIF' || data.durum === 'TAMAMEN_AMORTIS') && !(data.birikmisAmortisman > 0)"
              icon="pi pi-trash"
              class="p-button-text p-button-sm p-button-danger"
              :aria-label="t('common.delete')"
              :title="t('common.delete')"
              :data-test="`dm-sil-${data.id}`"
              @click="sil(data)"
            />
          </div>
        </template>
      </Column>
    </DataTable>

    <!-- Yeni / duzenle -->
    <AppDialog
      v-model:visible="formDialog"
      :header="duzenlenenId ? t('demirbas.duzenle') : t('demirbas.yeni')"
      modal
      size="md"
    >
      <div class="dm-form">
        <div class="dm-form-grid">
          <label
            class="dm-alan"
            for="dm-kod"
          >
            <span>{{ t('demirbas.kod') }} *</span>
            <input
              id="dm-kod"
              v-model="form.demirbasKodu"
              class="dm-girdi"
              type="text"
              maxlength="50"
              data-test="dm-form-kod"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-ad"
          >
            <span>{{ t('demirbas.ad') }} *</span>
            <input
              id="dm-ad"
              v-model="form.ad"
              class="dm-girdi"
              type="text"
              maxlength="200"
              data-test="dm-form-ad"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-kategori"
          >
            <span>{{ t('demirbas.kategori') }}</span>
            <input
              id="dm-kategori"
              v-model="form.kategori"
              class="dm-girdi"
              type="text"
              maxlength="100"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-marka"
          >
            <span>{{ t('demirbas.marka') }}</span>
            <input
              id="dm-marka"
              v-model="form.marka"
              class="dm-girdi"
              type="text"
              maxlength="100"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-model"
          >
            <span>{{ t('demirbas.model') }}</span>
            <input
              id="dm-model"
              v-model="form.model"
              class="dm-girdi"
              type="text"
              maxlength="100"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-seri"
          >
            <span>{{ t('demirbas.seriNo') }}</span>
            <input
              id="dm-seri"
              v-model="form.seriNo"
              class="dm-girdi"
              type="text"
              maxlength="100"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-alis"
          >
            <span>{{ t('demirbas.alisTarihi') }} *</span>
            <AppDatePicker
              id="dm-alis"
              v-model="form.alisTarihi"
              class="w-full"
              data-test="dm-form-alis"
            />
          </label>
          <label
            class="dm-alan"
            for="dm-maliyet"
          >
            <span>{{ t('demirbas.maliyetBedeli') }} *</span>
            <input
              id="dm-maliyet"
              v-model.number="form.maliyetBedeli"
              class="dm-girdi"
              type="number"
              min="0"
              step="0.01"
              data-test="dm-form-maliyet"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-omur"
          >
            <span>{{ t('demirbas.faydaliOmur') }} *</span>
            <input
              id="dm-omur"
              v-model.number="form.faydaliOmurYil"
              class="dm-girdi"
              type="number"
              min="1"
              step="1"
              data-test="dm-form-omur"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-yontem"
          >
            <span>{{ t('demirbas.yontem') }}</span>
            <AppSelect
              id="dm-yontem"
              v-model="form.amortismanYontemi"
              class="dm-girdi"
              :options="amortismanYontemSecenekleri"
              :aria-label="t('demirbas.yontem')"
              data-test="dm-form-yontem"
            />
          </label>
          <label
            class="dm-alan"
            for="dm-kalinti"
          >
            <span>{{ t('demirbas.kalintiDeger') }}</span>
            <input
              id="dm-kalinti"
              v-model.number="form.kalintiDeger"
              class="dm-girdi"
              type="number"
              min="0"
              step="0.01"
            >
          </label>
          <label class="dm-alan dm-alan--onay">
            <input
              v-model="form.kistUygula"
              type="checkbox"
            >
            <span>{{ t('demirbas.kistUygula') }}</span>
          </label>
          <label
            class="dm-alan dm-alan--genis"
            for="dm-aciklama"
          >
            <span>{{ t('demirbas.aciklama') }}</span>
            <textarea
              id="dm-aciklama"
              v-model="form.aciklama"
              class="dm-girdi dm-textarea"
              rows="2"
              maxlength="500"
            />
          </label>
        </div>
        <p
          v-if="formHata"
          class="dm-hata"
          role="alert"
        >
          {{ formHata }}
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          severity="secondary"
          outlined
          @click="formDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          data-test="dm-form-kaydet"
          @click="kaydet"
        />
      </template>
    </AppDialog>

    <!-- Detay / amortisman plani -->
    <AppDialog
      v-model:visible="detayDialog"
      :header="t('demirbas.detayBaslik')"
      modal
      size="lg"
    >
      <div
        v-if="detayYukleniyor"
        class="dm-bos"
      >
        <i class="pi pi-spin pi-spinner" /> {{ t('common.loading') }}
      </div>
      <p
        v-else-if="detayHata"
        class="dm-hata"
        role="alert"
      >
        {{ detayHata }}
      </p>
      <div
        v-else-if="detay"
        class="dm-detay"
      >
        <div class="dm-detay-ust">
          <Tag
            :value="durumEtiketi(detay.durum)"
            :severity="durumSeverity(detay.durum)"
          />
          <strong>{{ detay.demirbasKodu }} - {{ detay.ad }}</strong>
        </div>
        <div class="dm-detay-ozet">
          <div>
            <span>{{ t('demirbas.maliyetBedeli') }}</span>
            <strong>{{ formatCurrency(detay.maliyetBedeli) }}</strong>
          </div>
          <div>
            <span>{{ t('demirbas.birikmisAmortisman') }}</span>
            <strong>{{ formatCurrency(detay.birikmisAmortisman) }}</strong>
          </div>
          <div>
            <span>{{ t('demirbas.netDefterDegeri') }}</span>
            <strong>{{ formatCurrency(detay.netDefterDegeri) }}</strong>
          </div>
          <div>
            <span>{{ t('demirbas.yontem') }}</span>
            <strong>{{ yontemEtiketi(detay.amortismanYontemi) }}</strong>
          </div>
        </div>

        <h3 class="dm-alt-baslik">
          {{ t('demirbas.planBaslik') }}
        </h3>
        <div class="dm-tablo-kapsam">
          <table class="dm-plan-tablo">
            <thead>
              <tr>
                <th>{{ t('demirbas.donem') }}</th>
                <th class="sayi">
                  {{ t('demirbas.tutar') }}
                </th>
                <th class="sayi">
                  {{ t('demirbas.birikmisAmortisman') }}
                </th>
                <th class="sayi">
                  {{ t('demirbas.netDefterDegeri') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="p in plan"
                :key="`${p.yil}-${p.ay}`"
              >
                <td>{{ p.yil }}-{{ String(p.ay).padStart(2, '0') }}</td>
                <td class="sayi">
                  {{ formatCurrency(p.tutar) }}
                </td>
                <td class="sayi">
                  {{ formatCurrency(p.birikmisAmortisman) }}
                </td>
                <td class="sayi">
                  {{ formatCurrency(p.netDefterDegeri) }}
                </td>
              </tr>
              <tr v-if="!plan.length">
                <td
                  colspan="4"
                  class="dm-bos-hucre"
                >
                  {{ t('demirbas.planYok') }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <template v-if="detay.amortismanlar && detay.amortismanlar.length">
          <h3 class="dm-alt-baslik">
            {{ t('demirbas.islenmisAmortismanlar') }}
          </h3>
          <div class="dm-tablo-kapsam">
            <table class="dm-plan-tablo">
              <thead>
                <tr>
                  <th>{{ t('demirbas.donem') }}</th>
                  <th class="sayi">
                    {{ t('demirbas.tutar') }}
                  </th>
                  <th class="sayi">
                    {{ t('demirbas.birikmisAmortisman') }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="a in detay.amortismanlar"
                  :key="a.id"
                >
                  <td>{{ a.yil }}-{{ String(a.ay).padStart(2, '0') }}</td>
                  <td class="sayi">
                    {{ formatCurrency(a.tutar) }}
                  </td>
                  <td class="sayi">
                    {{ formatCurrency(a.birikmisAmortisman) }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </template>
      </div>
      <template #footer>
        <Button
          :label="t('common.close')"
          severity="secondary"
          outlined
          @click="detayDialog = false"
        />
      </template>
    </AppDialog>

    <!-- Satis / iskarta -->
    <AppDialog
      v-model:visible="cikisDialog"
      :header="t('demirbas.cikisBaslik')"
      modal
      size="sm"
    >
      <div class="dm-form">
        <div class="dm-form-grid">
          <label
            class="dm-alan"
            for="dm-cikis-tarih"
          >
            <span>{{ t('demirbas.cikisTarihi') }}</span>
            <AppDatePicker
              id="dm-cikis-tarih"
              v-model="cikisForm.tarih"
              class="w-full"
            />
          </label>
          <label
            class="dm-alan"
            for="dm-cikis-bedel"
          >
            <span>{{ t('demirbas.cikisBedeli') }}</span>
            <input
              id="dm-cikis-bedel"
              v-model.number="cikisForm.bedel"
              class="dm-girdi"
              type="number"
              min="0"
              step="0.01"
              :disabled="cikisForm.iskarta"
            >
          </label>
          <label class="dm-alan dm-alan--onay">
            <input
              v-model="cikisForm.iskarta"
              type="checkbox"
              data-test="dm-cikis-iskarta"
            >
            <span>{{ t('demirbas.iskarta') }}</span>
          </label>
          <label
            class="dm-alan dm-alan--genis"
            for="dm-cikis-not"
          >
            <span>{{ t('demirbas.aciklama') }}</span>
            <input
              id="dm-cikis-not"
              v-model="cikisForm.aciklama"
              class="dm-girdi"
              type="text"
              maxlength="300"
            >
          </label>
        </div>
        <p
          v-if="cikisHata"
          class="dm-hata"
          role="alert"
        >
          {{ cikisHata }}
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          severity="secondary"
          outlined
          @click="cikisDialog = false"
        />
        <Button
          :label="t('demirbas.cikisOnayla')"
          icon="pi pi-check"
          severity="danger"
          :loading="cikisKaydediliyor"
          data-test="dm-cikis-kaydet"
          @click="cikisKaydet"
        />
      </template>
    </AppDialog>

    <!-- Donem amortismani isle -->
    <AppDialog
      v-model:visible="donemDialog"
      :header="t('demirbas.donemBaslik')"
      modal
      size="sm"
    >
      <div class="dm-form">
        <div class="dm-form-grid">
          <label
            class="dm-alan"
            for="dm-donem-yil"
          >
            <span>{{ t('demirbas.yil') }}</span>
            <input
              id="dm-donem-yil"
              v-model.number="donemForm.yil"
              class="dm-girdi"
              type="number"
              min="2000"
              max="2100"
              data-test="dm-donem-yil"
            >
          </label>
          <label
            class="dm-alan"
            for="dm-donem-ay"
          >
            <span>{{ t('demirbas.ay') }}</span>
            <AppSelect
              id="dm-donem-ay"
              v-model.number="donemForm.ay"
              class="dm-girdi"
              :options="aySecenekleri"
              :aria-label="t('demirbas.ay')"
              data-test="dm-donem-ay"
            />
          </label>
        </div>
        <p class="dm-ipucu">
          {{ t('demirbas.donemIpucu') }}
        </p>
        <p
          v-if="donemHata"
          class="dm-hata"
          role="alert"
        >
          {{ donemHata }}
        </p>
        <div
          v-if="donemSonuc"
          class="dm-sonuc"
          role="status"
          data-test="dm-donem-sonuc"
        >
          {{ t('demirbas.donemSonuc', {
            islenen: donemSonuc.islenenAdet,
            atlanan: donemSonuc.atlananAdet,
            tutar: formatCurrency(donemSonuc.toplamTutar)
          }) }}
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.close')"
          severity="secondary"
          outlined
          @click="donemDialog = false"
        />
        <Button
          :label="t('demirbas.donemIsle')"
          icon="pi pi-play"
          :loading="donemYukleniyor"
          data-test="dm-donem-kaydet"
          @click="donemIsle"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
import AppDialog from '../components/AppDialog.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import EmptyState from '../components/EmptyState.vue'
import AppSelect from '../components/form/AppSelect.vue'
import AppDatePicker from '../components/form/AppDatePicker.vue'
import { demirbasAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatCurrency, formatDate as formatTarih } from '../utils/format.js'

const { t } = useI18n()
const toast = useToastBildirim()

const amortismanYontemSecenekleri = computed(() => [
  { value: 'NORMAL', label: t('demirbas.yontemNormal') },
  { value: 'AZALAN_BAKIYELER', label: t('demirbas.yontemAzalan') },
  { value: 'KIST', label: t('demirbas.yontemKist') }
])
const aySecenekleri = Array.from({ length: 12 }, (_, i) => i + 1)

const yukleniyor = ref(false)
const hata = ref('')
const liste = ref([])
const ozet = ref({})
const arama = ref('')
const durumFiltre = ref('TUMU')

const durumSecenekleri = computed(() => [
  { deger: 'TUMU', etiket: t('demirbas.durumTumu') },
  { deger: 'AKTIF', etiket: t('demirbas.durumAktif') },
  { deger: 'TAMAMEN_AMORTIS', etiket: t('demirbas.durumTamamen') },
  { deger: 'SATILDI', etiket: t('demirbas.durumSatildi') },
  { deger: 'ISKARTA', etiket: t('demirbas.durumIskarta') }
])

const formatDate = (deger) => (deger ? formatTarih(deger) : '-')

const durumEtiketi = (durum) => {
  switch (durum) {
    case 'AKTIF': return t('demirbas.durumAktif')
    case 'TAMAMEN_AMORTIS': return t('demirbas.durumTamamen')
    case 'SATILDI': return t('demirbas.durumSatildi')
    case 'ISKARTA': return t('demirbas.durumIskarta')
    default: return durum || '-'
  }
}
const durumSeverity = (durum) => {
  if (durum === 'AKTIF') return 'success'
  if (durum === 'TAMAMEN_AMORTIS') return 'info'
  if (durum === 'ISKARTA') return 'danger'
  if (durum === 'SATILDI') return 'warn'
  return 'secondary'
}
const yontemEtiketi = (yontem) => {
  if (yontem === 'AZALAN_BAKIYELER') return t('demirbas.yontemAzalan')
  if (yontem === 'KIST') return t('demirbas.yontemKist')
  return t('demirbas.yontemNormal')
}

const filtreliListe = computed(() => {
  const q = arama.value.trim().toLowerCase()
  return liste.value.filter((d) => {
    if (durumFiltre.value !== 'TUMU' && d.durum !== durumFiltre.value) return false
    if (!q) return true
    return [d.demirbasKodu, d.ad, d.kategori, d.seriNo, d.marka, d.model]
      .some((alan) => String(alan || '').toLowerCase().includes(q))
  })
})

const yukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  try {
    const [listeRes, ozetRes] = await Promise.all([
      demirbasAPI.getAll({ page: 0, size: 200 }),
      demirbasAPI.ozet()
    ])
    const veri = listeRes?.data
    liste.value = Array.isArray(veri) ? veri : (veri?.content || [])
    ozet.value = ozetRes?.data || {}
  } catch (err) {
    hata.value = err?.response?.data?.message || err?.message || t('demirbas.yuklemeHata')
    toast.hata(hata.value)
  } finally {
    yukleniyor.value = false
  }
}

// ---------- Form ----------
const formDialog = ref(false)
const duzenlenenId = ref(null)
const kaydediliyor = ref(false)
const formHata = ref('')
const bosForm = () => ({
  demirbasKodu: '',
  ad: '',
  kategori: '',
  seriNo: '',
  marka: '',
  model: '',
  alisTarihi: new Date().toISOString().slice(0, 10),
  maliyetBedeli: 0,
  faydaliOmurYil: 5,
  amortismanYontemi: 'NORMAL',
  kistUygula: false,
  kalintiDeger: 0,
  aciklama: '',
  tedarikciCariId: null,
  sorumluKullaniciId: null
})
const form = reactive(bosForm())

const formAc = (demirbas = null) => {
  formHata.value = ''
  Object.assign(form, bosForm())
  duzenlenenId.value = demirbas?.id || null
  if (demirbas) {
    Object.assign(form, {
      demirbasKodu: demirbas.demirbasKodu || '',
      ad: demirbas.ad || '',
      kategori: demirbas.kategori || '',
      seriNo: demirbas.seriNo || '',
      marka: demirbas.marka || '',
      model: demirbas.model || '',
      alisTarihi: demirbas.alisTarihi || form.alisTarihi,
      maliyetBedeli: Number(demirbas.maliyetBedeli) || 0,
      faydaliOmurYil: Number(demirbas.faydaliOmurYil) || 1,
      amortismanYontemi: demirbas.amortismanYontemi || 'NORMAL',
      kistUygula: Boolean(demirbas.kistUygula),
      kalintiDeger: Number(demirbas.kalintiDeger) || 0,
      aciklama: demirbas.aciklama || '',
      tedarikciCariId: demirbas.tedarikciCariId ?? null,
      sorumluKullaniciId: demirbas.sorumluKullaniciId ?? null
    })
  }
  formDialog.value = true
}

const kaydet = async () => {
  formHata.value = ''
  if (!form.demirbasKodu.trim()) {
    formHata.value = t('demirbas.kodZorunlu')
    return
  }
  if (!form.ad.trim()) {
    formHata.value = t('demirbas.adZorunlu')
    return
  }
  if (!form.alisTarihi) {
    formHata.value = t('demirbas.alisZorunlu')
    return
  }
  if (!(Number(form.maliyetBedeli) > 0)) {
    formHata.value = t('demirbas.maliyetZorunlu')
    return
  }
  if (!(Number(form.faydaliOmurYil) > 0)) {
    formHata.value = t('demirbas.omurZorunlu')
    return
  }
  kaydediliyor.value = true
  const payload = {
    ...form,
    demirbasKodu: form.demirbasKodu.trim(),
    ad: form.ad.trim(),
    maliyetBedeli: Number(form.maliyetBedeli),
    faydaliOmurYil: Number(form.faydaliOmurYil),
    kalintiDeger: Number(form.kalintiDeger) || 0
  }
  try {
    if (duzenlenenId.value) {
      await demirbasAPI.guncelle(duzenlenenId.value, payload)
      toast.basarili(t('demirbas.guncellendi'))
    } else {
      await demirbasAPI.olustur(payload)
      toast.basarili(t('demirbas.olusturuldu'))
    }
    formDialog.value = false
    await yukle()
  } catch (err) {
    formHata.value = err?.response?.data?.message || err?.message || t('demirbas.kayitHata')
  } finally {
    kaydediliyor.value = false
  }
}

// ---------- Detay / plan ----------
const detayDialog = ref(false)
const detay = ref(null)
const plan = ref([])
const detayYukleniyor = ref(false)
const detayHata = ref('')

const detayAc = async (row) => {
  detayDialog.value = true
  detay.value = null
  plan.value = []
  detayHata.value = ''
  detayYukleniyor.value = true
  try {
    const [detayRes, planRes] = await Promise.all([
      demirbasAPI.getir(row.id),
      demirbasAPI.plan(row.id)
    ])
    detay.value = detayRes?.data || null
    const planVeri = planRes?.data
    plan.value = Array.isArray(planVeri) ? planVeri : (planVeri?.content || [])
  } catch (err) {
    detayHata.value = err?.response?.data?.message || err?.message || t('demirbas.detayHata')
  } finally {
    detayYukleniyor.value = false
  }
}

// ---------- Cikis ----------
const cikisDialog = ref(false)
const cikisKaydediliyor = ref(false)
const cikisHata = ref('')
const cikisHedefId = ref(null)
const cikisForm = reactive({ tarih: '', bedel: 0, iskarta: false, aciklama: '' })

const cikisAc = (row) => {
  cikisHedefId.value = row.id
  cikisHata.value = ''
  Object.assign(cikisForm, {
    tarih: new Date().toISOString().slice(0, 10),
    bedel: 0,
    iskarta: false,
    aciklama: ''
  })
  cikisDialog.value = true
}

const cikisKaydet = async () => {
  cikisHata.value = ''
  cikisKaydediliyor.value = true
  try {
    await demirbasAPI.cikis(cikisHedefId.value, {
      tarih: cikisForm.tarih,
      bedel: cikisForm.iskarta ? 0 : Number(cikisForm.bedel) || 0,
      iskarta: cikisForm.iskarta,
      aciklama: cikisForm.aciklama
    })
    toast.basarili(cikisForm.iskarta ? t('demirbas.iskartaYapildi') : t('demirbas.satisYapildi'))
    cikisDialog.value = false
    await yukle()
  } catch (err) {
    cikisHata.value = err?.response?.data?.message || err?.message || t('demirbas.cikisHata')
  } finally {
    cikisKaydediliyor.value = false
  }
}

// ---------- Sil ----------
const sil = async (row) => {
  if (typeof window !== 'undefined' && !window.confirm(t('demirbas.silOnay', { kod: row.demirbasKodu }))) return
  try {
    await demirbasAPI.sil(row.id)
    toast.basarili(t('demirbas.silindi'))
    await yukle()
  } catch (err) {
    toast.hata(err?.response?.data?.message || err?.message || t('demirbas.silHata'))
  }
}

// ---------- Donem isleme ----------
const donemDialog = ref(false)
const donemYukleniyor = ref(false)
const donemHata = ref('')
const donemSonuc = ref(null)
const donemForm = reactive({ yil: new Date().getFullYear(), ay: new Date().getMonth() + 1 })

const donemAc = () => {
  donemHata.value = ''
  donemSonuc.value = null
  const bugun = new Date()
  const onceki = new Date(bugun.getFullYear(), bugun.getMonth() - 1, 1)
  donemForm.yil = onceki.getFullYear()
  donemForm.ay = onceki.getMonth() + 1
  donemDialog.value = true
}

const donemIsle = async () => {
  donemHata.value = ''
  donemSonuc.value = null
  if (!donemForm.yil || !donemForm.ay) {
    donemHata.value = t('demirbas.donemZorunlu')
    return
  }
  donemYukleniyor.value = true
  try {
    const res = await demirbasAPI.donemIsle(Number(donemForm.yil), Number(donemForm.ay))
    donemSonuc.value = res?.data || null
    toast.basarili(t('demirbas.donemTamam'))
    await yukle()
  } catch (err) {
    donemHata.value = err?.response?.data?.message || err?.message || t('demirbas.donemHata')
  } finally {
    donemYukleniyor.value = false
  }
}

const excelIndir = async () => {
  try {
    const res = await demirbasAPI.excel()
    if (typeof window === 'undefined' || typeof URL === 'undefined') return
    const url = URL.createObjectURL(new Blob([res?.data], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    }))
    const a = document.createElement('a')
    a.href = url
    a.download = 'demirbaslar.xlsx'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
  } catch (err) {
    toast.hata(err?.response?.data?.message || err?.message || t('demirbas.excelHata'))
  }
}

onMounted(yukle)
</script>

<style scoped>
.demirbas-sayfasi {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.dm-kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(160px, 100%), 1fr));
  gap: var(--space-3);
}
.dm-kpi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.dm-kpi span {
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
.dm-kpi strong {
  color: var(--text-primary);
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  font-variant-numeric: tabular-nums;
}
.dm-kpi small {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.dm-kpi strong.uyari {
  color: var(--warning-text);
}
.dm-kpi strong.bilgi {
  color: var(--info-text);
}
.dm-kpi strong.iyi {
  color: var(--success-text);
}
.dm-arac {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
}
.dm-arama {
  flex: 1 1 16rem;
  min-width: 0;
}
.dm-durum {
  width: 14rem;
  max-width: 100%;
}
.dm-tablo :deep(.p-datatable-wrapper) {
  overflow-x: auto;
}
.dm-aksiyonlar {
  display: flex;
  gap: var(--space-1);
  align-items: center;
}
.dm-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.dm-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(220px, 100%), 1fr));
  gap: var(--space-3);
}
.dm-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  min-width: 0;
}
.dm-alan--genis {
  grid-column: 1 / -1;
}
.dm-alan--onay {
  flex-direction: row;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
}
.dm-girdi {
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-2);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font: inherit;
}
.dm-textarea {
  padding: var(--space-2);
  resize: vertical;
}
.dm-hata {
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
.dm-ipucu {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.dm-bos {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-secondary);
  padding: var(--space-4);
}
.dm-detay {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.dm-detay-ust {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-primary);
}
.dm-detay-ozet {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(160px, 100%), 1fr));
  gap: var(--space-3);
}
.dm-detay-ozet div {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
}
.dm-detay-ozet span {
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
.dm-detay-ozet strong {
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.dm-alt-baslik {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-md);
}
.dm-tablo-kapsam {
  overflow-x: auto;
}
.dm-plan-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.dm-plan-tablo th,
.dm-plan-tablo td {
  padding: var(--space-2);
  border-bottom: 1px solid var(--border);
  text-align: left;
  color: var(--text-primary);
}
.dm-plan-tablo th {
  color: var(--text-secondary);
  font-weight: var(--weight-semibold);
}
.dm-plan-tablo .sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.dm-bos-hucre {
  text-align: center;
  color: var(--text-muted);
}
.dm-sonuc {
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-size: var(--font-sm);
}
@media (max-width: 640px) {
  .dm-arac {
    flex-direction: column;
    align-items: stretch;
  }
  .dm-durum {
    width: 100%;
  }
}
</style>
