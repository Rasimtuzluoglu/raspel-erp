<template>
  <div class="sube-transfer-sayfasi">
    <PageHeader
      :title="t('subeTransfer.title')"
      :subtitle="t('subeTransfer.aciklama')"
      icon="pi pi-truck"
    >
      <template #actions>
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          class="p-button-text p-button-sm"
          :loading="yukleniyor"
          @click="yukle"
        />
        <Button
          :label="t('subeTransfer.yeniTransfer')"
          icon="pi pi-plus"
          data-test="st-yeni"
          @click="yeniAc"
        />
      </template>
    </PageHeader>

    <div class="st-kpi-grid">
      <div class="st-kpi">
        <span>{{ t('subeTransfer.kpiToplam') }}</span>
        <strong>{{ transferler.length }}</strong>
      </div>
      <div class="st-kpi">
        <span>{{ t('subeTransfer.kpiOnayBekleyen') }}</span>
        <strong class="uyari">{{ bekleyenSayisi }}</strong>
      </div>
      <div class="st-kpi">
        <span>{{ t('subeTransfer.kpiYolda') }}</span>
        <strong class="bilgi">{{ transitToplamMetni }}</strong>
      </div>
      <div class="st-kpi">
        <span>{{ t('subeTransfer.kpiTeslimEdilen') }}</span>
        <strong class="iyi">{{ teslimEdilenSayisi }}</strong>
      </div>
    </div>

    <div class="st-arac">
      <InputText
        v-model="arama"
        :placeholder="t('subeTransfer.aramaYerTutucu')"
        :aria-label="t('subeTransfer.aramaYerTutucu')"
        class="st-arama"
      />
      <Dropdown
        v-model="durumFiltre"
        :options="durumSecenekleri"
        option-label="etiket"
        option-value="deger"
        :aria-label="t('common.status')"
        class="st-durum"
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
      class="st-tablo"
      striped-rows
      :loading="yukleniyor"
      paginator
      :rows="10"
      :rows-per-page-options="[10, 20, 50]"
      responsive-layout="scroll"
    >
      <template #empty>
        <EmptyState
          :message="t('subeTransfer.bos')"
          :sub-message="t('subeTransfer.bosAlt')"
          icon="pi pi-truck"
          :action-label="t('subeTransfer.yeniTransfer')"
          action-icon="pi pi-plus"
          @action="yeniAc"
        />
      </template>
      <Column
        field="transferNo"
        :header="t('subeTransfer.transferNo')"
        sortable
      />
      <Column
        :header="t('subeTransfer.kaynak')"
      >
        <template #body="{ data }">
          <span class="st-yol">{{ data.kaynakSubeAd || '-' }} / {{ data.kaynakDepoAd || '-' }}</span>
        </template>
      </Column>
      <Column
        :header="t('subeTransfer.hedef')"
      >
        <template #body="{ data }">
          <span class="st-yol">{{ data.hedefSubeAd || '-' }} / {{ data.hedefDepoAd || '-' }}</span>
        </template>
      </Column>
      <Column
        :header="t('subeTransfer.kalem')"
        style="width: 90px"
      >
        <template #body="{ data }">
          {{ data.kalemler?.length || 0 }}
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
        field="olusturmaTarihi"
        :header="t('subeTransfer.tarih')"
        style="width: 160px"
      >
        <template #body="{ data }">
          {{ formatTarihSaat(data.olusturmaTarihi) }}
        </template>
      </Column>
      <Column
        :header="t('common.actions')"
        style="width: 110px"
      >
        <template #body="{ data }">
          <Button
            :label="t('subeTransfer.detay')"
            icon="pi pi-eye"
            class="p-button-sm p-button-text"
            :aria-label="`${t('subeTransfer.detay')} ${data.transferNo}`"
            @click="detayAc(data.id)"
          />
        </template>
      </column>
    </DataTable>

    <!-- Yeni transfer -->
    <AppDialog
      v-model:visible="yeniDialog"
      :header="t('subeTransfer.yeniTransfer')"
      modal
      size="lg"
    >
      <div class="st-form">
        <div class="st-form-grid">
          <label
            class="st-alan"
            for="st-kaynak-depo"
          >
            <span>{{ t('subeTransfer.kaynakDepo') }} *</span>
            <Dropdown
              v-model="yeni.kaynakDepoId"
              input-id="st-kaynak-depo"
              :options="depolar"
              option-label="ad"
              option-value="id"
              :placeholder="t('subeTransfer.depoSec')"
              class="w-full"
              @change="kaynakDegisti"
            />
          </label>
          <label
            class="st-alan"
            for="st-hedef-depo"
          >
            <span>{{ t('subeTransfer.hedefDepo') }} *</span>
            <Dropdown
              v-model="yeni.hedefDepoId"
              input-id="st-hedef-depo"
              :options="hedefDepolar"
              option-label="ad"
              option-value="id"
              :placeholder="t('subeTransfer.depoSec')"
              class="w-full"
            />
          </label>
          <label
            class="st-alan st-alan--genis"
            for="st-aciklama"
          >
            <span>{{ t('common.description') }}</span>
            <InputText
              id="st-aciklama"
              v-model="yeni.aciklama"
              class="w-full"
            />
          </label>
        </div>

        <div class="st-kalem-baslik">
          <strong>{{ t('subeTransfer.kalemler') }}</strong>
          <Button
            :label="t('subeTransfer.kalemEkle')"
            icon="pi pi-plus"
            class="p-button-sm p-button-outlined"
            :disabled="!yeni.kaynakDepoId || kaynakStoklar.length === 0"
            @click="kalemEkle"
          />
        </div>
        <p
          v-if="!yeni.kaynakDepoId"
          class="st-ipucu"
        >
          {{ t('subeTransfer.onceKaynakDepo') }}
        </p>
        <p
          v-else-if="kaynakStoklar.length === 0 && !stokYukleniyor"
          class="st-ipucu"
        >
          {{ t('subeTransfer.kaynakDepoBos') }}
        </p>
        <p
          v-if="yeniHata"
          class="st-hata"
          role="alert"
        >
          {{ yeniHata }}
        </p>
        <div
          v-for="(k, idx) in yeni.kalemler"
          :key="idx"
          class="st-kalem-satir"
        >
          <label class="st-alan">
            <span>{{ t('subeTransfer.urun') }}</span>
            <Dropdown
              v-model="k.stokId"
              :options="kaynakStoklar"
              option-label="stokAd"
              option-value="stokId"
              :placeholder="t('subeTransfer.urunSec')"
              class="w-full"
              @change="kalemStokDegisti(k)"
            />
          </label>
          <label class="st-alan">
            <span>{{ t('subeTransfer.miktar') }}</span>
            <InputNumber
              v-model="k.istenenMiktar"
              :min="0"
              :max-fraction-digits="2"
              class="w-full"
            />
          </label>
          <label class="st-alan">
            <span>{{ t('subeTransfer.seriNo') }}</span>
            <InputText
              v-model="k.seriNo"
              class="w-full"
            />
          </label>
          <label class="st-alan">
            <span>{{ t('subeTransfer.lotNo') }}</span>
            <InputText
              v-model="k.lotNo"
              class="w-full"
            />
          </label>
          <label class="st-alan">
            <span>{{ t('subeTransfer.skt') }}</span>
            <AppDatePicker
              v-model="k.skt"
              class="w-full"
            />
          </label>
          <Button
            icon="pi pi-trash"
            severity="danger"
            text
            rounded
            :aria-label="t('subeTransfer.kalemSil')"
            @click="yeni.kalemler.splice(idx, 1)"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          severity="secondary"
          outlined
          @click="yeniDialog = false"
        />
        <Button
          :label="t('subeTransfer.olustur')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          :disabled="!yeniGecerli"
          data-test="st-olustur"
          @click="olustur"
        />
      </template>
    </AppDialog>

    <!-- Detay / işlem -->
    <AppDialog
      v-model:visible="detayDialog"
      :header="detay?.transferNo ? `${t('subeTransfer.detay')} · ${detay.transferNo}` : t('subeTransfer.detay')"
      modal
      size="lg"
    >
      <div
        v-if="detayYukleniyor && !detay"
        class="st-ipucu"
      >
        {{ t('common.loading') }}
      </div>
      <div
        v-else-if="detay"
        class="st-detay"
      >
        <div class="st-detay-ust">
          <Tag
            :value="durumEtiketi(detay.durum)"
            :severity="durumSeverity(detay.durum)"
          />
          <span class="st-detay-yol">{{ detay.kaynakSubeAd || '-' }} / {{ detay.kaynakDepoAd || '-' }}</span>
          <i
            class="pi pi-arrow-right"
            aria-hidden="true"
          />
          <span class="st-detay-yol">{{ detay.hedefSubeAd || '-' }} / {{ detay.hedefDepoAd || '-' }}</span>
        </div>
        <p
          v-if="detay.aciklama"
          class="st-detay-aciklama"
        >
          {{ detay.aciklama }}
        </p>

        <div
          v-if="detay.durum === 'SEVK_EDILDI' || detay.durum === 'KISMI_TESLIM'"
          class="st-barkod"
        >
          <InputText
            v-model="barkodArama"
            :placeholder="t('subeTransfer.barkodKabulIpucu')"
            :aria-label="t('subeTransfer.barkodKabulIpucu')"
            class="st-barkod-input"
            data-test="st-barkod"
            @keyup.enter="barkodlaBul"
          />
          <Button
            :label="t('subeTransfer.barkodBul')"
            icon="pi pi-search"
            class="p-button-sm p-button-outlined"
            @click="barkodlaBul"
          />
        </div>

        <div class="st-detay-tablo-kapsam">
          <table class="st-detay-tablo">
            <thead>
              <tr>
                <th>{{ t('subeTransfer.urun') }}</th>
                <th class="sayi">
                  {{ t('subeTransfer.istenen') }}
                </th>
                <th class="sayi">
                  {{ t('subeTransfer.sevk') }}
                </th>
                <th class="sayi">
                  {{ t('subeTransfer.teslim') }}
                </th>
                <th class="sayi">
                  {{ t('subeTransfer.fire') }}
                </th>
                <th class="sayi">
                  {{ t('subeTransfer.transit') }}
                </th>
                <th v-if="detay.durum === 'ONAYLANDI'">
                  {{ t('subeTransfer.sevkMiktar') }}
                </th>
                <th v-if="detay.durum === 'SEVK_EDILDI' || detay.durum === 'KISMI_TESLIM'">
                  {{ t('subeTransfer.kabulMiktar') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="k in detay.kalemler"
                :key="k.id"
                :class="{ 'st-satir-secili': barkodBulunanId === k.id }"
              >
                <td>
                  <strong>{{ k.stokAd || '-' }}</strong>
                  <small class="st-kod">{{ k.stokKodu }}</small>
                  <small
                    v-if="k.seriNo || k.lotNo || k.skt"
                    class="st-kod"
                  >
                    {{ k.seriNo ? `${t('subeTransfer.seriNo')}: ${k.seriNo}` : '' }}
                    {{ k.lotNo ? ` · ${t('subeTransfer.lotNo')}: ${k.lotNo}` : '' }}
                    {{ k.skt ? ` · ${t('subeTransfer.skt')}: ${k.skt}` : '' }}
                  </small>
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.istenenMiktar) }}
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.sevkMiktar) }}
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.teslimMiktar) }}
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.fireMiktar) }}
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.transitMiktar) }}
                </td>
                <td v-if="detay.durum === 'ONAYLANDI'">
                  <InputNumber
                    v-model="duzenle.sevk[k.id]"
                    :min="0"
                    :max="Number(k.kalanSevk) || 0"
                    :max-fraction-digits="2"
                    class="st-miktar-input"
                  />
                </td>
                <td v-if="detay.durum === 'SEVK_EDILDI' || detay.durum === 'KISMI_TESLIM'">
                  <div class="st-kabul-inputlar">
                    <InputNumber
                      v-model="duzenle.teslim[k.id]"
                      :min="0"
                      :max="Number(k.transitMiktar) || 0"
                      :max-fraction-digits="2"
                      :placeholder="t('subeTransfer.teslim')"
                      class="st-miktar-input"
                    />
                    <InputNumber
                      v-model="duzenle.fire[k.id]"
                      :min="0"
                      :max="Number(k.transitMiktar) || 0"
                      :max-fraction-digits="2"
                      :placeholder="t('subeTransfer.fire')"
                      class="st-miktar-input"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <p
          v-if="detayHata"
          class="st-hata"
          role="alert"
        >
          {{ detayHata }}
        </p>

        <div
          v-if="redAcik"
          class="st-red-satir"
        >
          <InputText
            v-model="redSebep"
            :placeholder="t('subeTransfer.redSebepYerTutucu')"
            :aria-label="t('subeTransfer.redSebepYerTutucu')"
            class="w-full"
          />
        </div>
      </div>
      <template
        v-if="detay"
        #footer
      >
        <Button
          :label="t('common.close')"
          severity="secondary"
          outlined
          @click="detayDialog = false"
        />
        <Button
          v-if="detay.durum === 'TASLAK' && authStore.isAdmin"
          :label="t('subeTransfer.onayla')"
          icon="pi pi-check"
          :loading="islemYukleniyor"
          data-test="st-onayla"
          @click="onayla"
        />
        <Button
          v-if="(detay.durum === 'TASLAK' || detay.durum === 'ONAYLANDI') && authStore.isAdmin && !redAcik"
          :label="t('subeTransfer.reddet')"
          icon="pi pi-times"
          severity="danger"
          outlined
          @click="redAcik = true"
        />
        <Button
          v-if="redAcik"
          :label="t('subeTransfer.reddetOnayla')"
          icon="pi pi-times"
          severity="danger"
          :loading="islemYukleniyor"
          :disabled="redSebep.trim().length < 3"
          @click="reddet"
        />
        <Button
          v-if="detay.durum === 'TASLAK' || detay.durum === 'ONAYLANDI'"
          :label="t('subeTransfer.iptalEt')"
          icon="pi pi-ban"
          severity="secondary"
          outlined
          :loading="islemYukleniyor"
          @click="iptalEt"
        />
        <Button
          v-if="detay.durum === 'ONAYLANDI'"
          :label="t('subeTransfer.sevkEt')"
          icon="pi pi-send"
          :loading="islemYukleniyor"
          data-test="st-sevk"
          @click="sevkEt"
        />
        <Button
          v-if="detay.durum === 'SEVK_EDILDI' || detay.durum === 'KISMI_TESLIM'"
          :label="t('subeTransfer.kabulEt')"
          icon="pi pi-box"
          :loading="islemYukleniyor"
          data-test="st-kabul"
          @click="kabulEt"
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
import AppDatePicker from '../components/form/AppDatePicker.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import EmptyState from '../components/EmptyState.vue'
import { subeTransferAPI, depoAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { formatTarihSaat } from '../utils/format.js'

const { t } = useI18n()
const toast = useToastBildirim()
const authStore = useAuthStore()

const transferler = ref([])
const transit = ref([])
const depolar = ref([])
const yukleniyor = ref(false)
const hata = ref('')
const arama = ref('')
const durumFiltre = ref('TUMU')

const yeniDialog = ref(false)
const kaydediliyor = ref(false)
const yeniHata = ref('')
const kaynakStoklar = ref([])
const stokYukleniyor = ref(false)
const yeni = reactive({
  kaynakDepoId: null,
  hedefDepoId: null,
  aciklama: '',
  kalemler: []
})

const detayDialog = ref(false)
const detay = ref(null)
const detayYukleniyor = ref(false)
const detayHata = ref('')
const islemYukleniyor = ref(false)
const redAcik = ref(false)
const redSebep = ref('')
const barkodArama = ref('')
const barkodBulunanId = ref(null)
const duzenle = reactive({ sevk: {}, teslim: {}, fire: {} })

const durumEtiketi = (durum) => {
  const anahtar = {
    TASLAK: 'subeTransfer.durumTaslak',
    ONAYLANDI: 'subeTransfer.durumOnaylandi',
    SEVK_EDILDI: 'subeTransfer.durumSevkEdildi',
    KISMI_TESLIM: 'subeTransfer.durumKismiTeslim',
    TESLIM_ALINDI: 'subeTransfer.durumTeslimAlindi',
    REDDEDILDI: 'subeTransfer.durumReddedildi',
    IPTAL: 'subeTransfer.durumIptal'
  }[durum]
  return anahtar ? t(anahtar) : (durum || '-')
}
const durumSeverity = (durum) => {
  if (durum === 'TESLIM_ALINDI') return 'success'
  if (durum === 'SEVK_EDILDI' || durum === 'KISMI_TESLIM') return 'info'
  if (durum === 'REDDEDILDI' || durum === 'IPTAL') return 'danger'
  if (durum === 'ONAYLANDI') return 'warn'
  return 'secondary'
}

const durumSecenekleri = computed(() => [
  { deger: 'TUMU', etiket: t('subeTransfer.durumTumu') },
  ...[
    'TASLAK', 'ONAYLANDI', 'SEVK_EDILDI', 'KISMI_TESLIM', 'TESLIM_ALINDI', 'REDDEDILDI', 'IPTAL'
  ].map((d) => ({ deger: d, etiket: durumEtiketi(d) }))
])

const filtreliListe = computed(() => {
  const q = arama.value.trim().toLocaleLowerCase('tr-TR')
  return transferler.value.filter((x) => {
    if (durumFiltre.value !== 'TUMU' && x.durum !== durumFiltre.value) return false
    if (!q) return true
    return [x.transferNo, x.kaynakSubeAd, x.hedefSubeAd, x.kaynakDepoAd, x.hedefDepoAd]
      .some((v) => String(v || '').toLocaleLowerCase('tr-TR').includes(q))
  })
})

const bekleyenSayisi = computed(() => transferler.value.filter((x) => x.durum === 'TASLAK').length)
const teslimEdilenSayisi = computed(() => transferler.value.filter((x) => x.durum === 'TESLIM_ALINDI').length)
const transitToplamMetni = computed(() => {
  const toplam = transit.value.reduce((acc, x) => acc + (Number(x.transitMiktar) || 0), 0)
  return `${transit.value.length} · ${formatMiktar(toplam)}`
})

const hedefDepolar = computed(() => depolar.value.filter((d) => d.id !== yeni.kaynakDepoId))
const yeniGecerli = computed(() =>
  !!yeni.kaynakDepoId &&
  !!yeni.hedefDepoId &&
  yeni.kaynakDepoId !== yeni.hedefDepoId &&
  yeni.kalemler.length > 0 &&
  yeni.kalemler.every((k) => k.stokId != null && Number(k.istenenMiktar) > 0)
)

const formatMiktar = (v) => {
  const n = Number(v)
  if (!Number.isFinite(n)) return '0'
  return new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 2 }).format(n)
}

const yukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  try {
    const [l, tr] = await Promise.all([subeTransferAPI.listele(), subeTransferAPI.transit()])
    transferler.value = Array.isArray(l.data) ? l.data : []
    transit.value = Array.isArray(tr.data) ? tr.data : []
  } catch (err) {
    hata.value = err?.response?.data?.message || t('subeTransfer.yuklemeHatasi')
  } finally {
    yukleniyor.value = false
  }
}

const depolariYukle = async () => {
  try {
    const r = await depoAPI.getAll()
    const veri = r.data?.content || r.data || []
    depolar.value = Array.isArray(veri) ? veri : []
  } catch {
    depolar.value = []
  }
}

const yeniAc = () => {
  yeni.kaynakDepoId = null
  yeni.hedefDepoId = null
  yeni.aciklama = ''
  yeni.kalemler = []
  kaynakStoklar.value = []
  yeniHata.value = ''
  yeniDialog.value = true
}

const kaynakDegisti = async () => {
  yeni.hedefDepoId = null
  yeni.kalemler = []
  kaynakStoklar.value = []
  if (!yeni.kaynakDepoId) return
  stokYukleniyor.value = true
  try {
    const r = await depoAPI.getStoklar(yeni.kaynakDepoId)
    kaynakStoklar.value = Array.isArray(r.data) ? r.data : []
  } catch {
    kaynakStoklar.value = []
  } finally {
    stokYukleniyor.value = false
  }
}

const kalemEkle = () => {
  yeni.kalemler.push({ stokId: null, istenenMiktar: 1, seriNo: '', lotNo: '', skt: '' })
}

const kalemStokDegisti = (k) => {
  const stok = kaynakStoklar.value.find((s) => s.stokId === k.stokId)
  if (stok && !Number(k.istenenMiktar)) k.istenenMiktar = 1
}

const olustur = async () => {
  if (!yeniGecerli.value || kaydediliyor.value) return
  kaydediliyor.value = true
  yeniHata.value = ''
  try {
    await subeTransferAPI.olustur({
      kaynakDepoId: yeni.kaynakDepoId,
      hedefDepoId: yeni.hedefDepoId,
      aciklama: yeni.aciklama?.trim() || null,
      kalemler: yeni.kalemler.map((k) => ({
        stokId: k.stokId,
        istenenMiktar: Number(k.istenenMiktar),
        seriNo: k.seriNo?.trim() || null,
        lotNo: k.lotNo?.trim() || null,
        skt: k.skt || null
      }))
    })
    toast.basarili(t('subeTransfer.olusturuldu'))
    yeniDialog.value = false
    await yukle()
  } catch (err) {
    yeniHata.value = err?.response?.data?.message || err?.message || t('subeTransfer.islemHatasi')
  } finally {
    kaydediliyor.value = false
  }
}

const duzenleKur = () => {
  duzenle.sevk = {}
  duzenle.teslim = {}
  duzenle.fire = {}
  redAcik.value = false
  redSebep.value = ''
  barkodArama.value = ''
  barkodBulunanId.value = null
  for (const k of detay.value?.kalemler || []) {
    duzenle.sevk[k.id] = Number(k.kalanSevk) || 0
    duzenle.teslim[k.id] = Number(k.transitMiktar) || 0
    duzenle.fire[k.id] = 0
  }
}

const detayAc = async (id) => {
  detay.value = null
  detayHata.value = ''
  detayDialog.value = true
  detayYukleniyor.value = true
  try {
    const r = await subeTransferAPI.detay(id)
    detay.value = r.data || null
    duzenleKur()
  } catch (err) {
    detayHata.value = err?.response?.data?.message || t('subeTransfer.detayHatasi')
  } finally {
    detayYukleniyor.value = false
  }
}

const detaySonrasi = async (sonuc) => {
  detay.value = sonuc?.data || detay.value
  duzenleKur()
  await yukle()
}

const onayla = async () => {
  if (!detay.value || islemYukleniyor.value) return
  islemYukleniyor.value = true
  detayHata.value = ''
  try {
    const r = await subeTransferAPI.onayla(detay.value.id)
    toast.basarili(t('subeTransfer.onaylandi'))
    await detaySonrasi(r)
  } catch (err) {
    detayHata.value = err?.response?.data?.message || t('subeTransfer.islemHatasi')
  } finally {
    islemYukleniyor.value = false
  }
}

const reddet = async () => {
  if (!detay.value || islemYukleniyor.value) return
  islemYukleniyor.value = true
  detayHata.value = ''
  try {
    const r = await subeTransferAPI.reddet(detay.value.id, redSebep.value.trim())
    toast.basarili(t('subeTransfer.reddedildi'))
    await detaySonrasi(r)
  } catch (err) {
    detayHata.value = err?.response?.data?.message || t('subeTransfer.islemHatasi')
  } finally {
    islemYukleniyor.value = false
  }
}

const iptalEt = async () => {
  if (!detay.value || islemYukleniyor.value) return
  islemYukleniyor.value = true
  detayHata.value = ''
  try {
    const r = await subeTransferAPI.iptal(detay.value.id)
    toast.basarili(t('subeTransfer.iptalEdildi'))
    await detaySonrasi(r)
  } catch (err) {
    detayHata.value = err?.response?.data?.message || t('subeTransfer.islemHatasi')
  } finally {
    islemYukleniyor.value = false
  }
}

const sevkEt = async () => {
  if (!detay.value || islemYukleniyor.value) return
  const kalemler = (detay.value.kalemler || [])
    .map((k) => ({ id: k.id, sevkMiktar: Number(duzenle.sevk[k.id]) || 0 }))
    .filter((k) => k.sevkMiktar > 0)
  if (!kalemler.length) {
    detayHata.value = t('subeTransfer.sevkMiktarGerekli')
    return
  }
  islemYukleniyor.value = true
  detayHata.value = ''
  try {
    const r = await subeTransferAPI.sevkEt(detay.value.id, { kalemler })
    toast.basarili(t('subeTransfer.sevkEdildi'))
    await detaySonrasi(r)
  } catch (err) {
    detayHata.value = err?.response?.data?.message || t('subeTransfer.islemHatasi')
  } finally {
    islemYukleniyor.value = false
  }
}

const kabulEt = async () => {
  if (!detay.value || islemYukleniyor.value) return
  const kalemler = (detay.value.kalemler || [])
    .map((k) => ({
      id: k.id,
      teslimMiktar: Number(duzenle.teslim[k.id]) || 0,
      fireMiktar: Number(duzenle.fire[k.id]) || 0
    }))
    .filter((k) => k.teslimMiktar > 0 || k.fireMiktar > 0)
  if (!kalemler.length) {
    detayHata.value = t('subeTransfer.kabulMiktarGerekli')
    return
  }
  islemYukleniyor.value = true
  detayHata.value = ''
  try {
    const r = await subeTransferAPI.kabulEt(detay.value.id, { kalemler })
    toast.basarili(t('subeTransfer.kabulEdildi'))
    await detaySonrasi(r)
  } catch (err) {
    detayHata.value = err?.response?.data?.message || t('subeTransfer.islemHatasi')
  } finally {
    islemYukleniyor.value = false
  }
}

const barkodlaBul = () => {
  const q = barkodArama.value.trim().toLowerCase()
  if (!q || !detay.value) return
  const kalem = (detay.value.kalemler || []).find((k) =>
    String(k.barkod || '').toLowerCase() === q || String(k.stokKodu || '').toLowerCase() === q)
  if (!kalem) {
    barkodBulunanId.value = null
    toast.uyari(t('subeTransfer.barkodBulunamadi'))
    return
  }
  barkodBulunanId.value = kalem.id
  duzenle.teslim[kalem.id] = Number(kalem.transitMiktar) || 0
  duzenle.fire[kalem.id] = 0
  toast.basarili(t('subeTransfer.barkodEslesme', { urun: kalem.stokAd || kalem.stokKodu }))
}

onMounted(async () => {
  await Promise.all([yukle(), depolariYukle()])
})
defineExpose({ yukle, detayAc, barkodlaBul, sevkEt, kabulEt })
</script>

<style scoped>
.sube-transfer-sayfasi {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.st-kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(150px, 100%), 1fr));
  gap: var(--space-3);
}
.st-kpi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.st-kpi span {
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
.st-kpi strong {
  color: var(--text-primary);
  font-size: var(--font-2xl);
  font-weight: var(--weight-bold);
  font-variant-numeric: tabular-nums;
}
.st-kpi strong.uyari {
  color: var(--warning-text);
}
.st-kpi strong.bilgi {
  color: var(--info-text);
}
.st-kpi strong.iyi {
  color: var(--success-text);
}
.st-arac {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
}
.st-arama {
  flex: 1 1 16rem;
  min-width: 0;
}
.st-durum {
  width: 14rem;
  max-width: 100%;
}
.st-tablo :deep(.p-datatable-wrapper) {
  overflow-x: auto;
}
.st-yol {
  display: inline-block;
  max-width: 18rem;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}
.st-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.st-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(220px, 100%), 1fr));
  gap: var(--space-3);
}
.st-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  min-width: 0;
}
.st-alan--genis {
  grid-column: 1 / -1;
}
.st-kalem-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  color: var(--text-primary);
}
.st-ipucu {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.st-hata {
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
.st-kalem-satir {
  display: grid;
  grid-template-columns: minmax(180px, 2fr) minmax(90px, 1fr) minmax(100px, 1fr) minmax(100px, 1fr) minmax(120px, 1fr) auto;
  gap: var(--space-2);
  align-items: end;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
}
.st-tarih {
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-2);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font: inherit;
}
.st-detay {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.st-detay-ust {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.st-detay-yol {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
}
.st-detay-aciklama {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.st-barkod {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.st-barkod-input {
  flex: 1 1 12rem;
}
.st-detay-tablo-kapsam {
  overflow-x: auto;
}
.st-detay-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.st-detay-tablo th,
.st-detay-tablo td {
  padding: var(--space-2);
  border-bottom: 1px solid var(--border);
  text-align: left;
  color: var(--text-primary);
  white-space: nowrap;
}
.st-detay-tablo th {
  color: var(--text-secondary);
  font-weight: var(--weight-medium);
}
.st-detay-tablo .sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.st-satir-secili {
  background: var(--accent-soft);
}
.st-kod {
  display: block;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.st-miktar-input {
  width: 7rem;
}
.st-kabul-inputlar {
  display: flex;
  gap: var(--space-1);
}
.st-red-satir {
  display: flex;
}
@media (max-width: 760px) {
  .st-kalem-satir {
    grid-template-columns: 1fr;
  }
  .st-yol {
    max-width: 12rem;
  }
}
</style>
