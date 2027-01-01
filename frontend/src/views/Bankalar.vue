<template>
  <div class="bankalar-container">
    <PageHeader
      :title="t('bankalar.title')"
      icon="pi pi-building-columns"
    >
      <template #actions>
        <Button
          :icon="bakiyeGorunur ? 'pi pi-eye-slash' : 'pi pi-eye'"
          text
          rounded
          :title="bakiyeGorunur ? t('bankalar.bakiyeGizle') : t('bankalar.bakiyeGoster')"
          :aria-label="bakiyeGorunur ? t('bankalar.bakiyeGizle') : t('bankalar.bakiyeGoster')"
          @click="bakiyeGorunurlukDegistir"
        />
        <Button
          :icon="gosterim === 'tablo' ? 'pi pi-th-large' : 'pi pi-list'"
          text
          rounded
          :title="gosterim === 'tablo' ? t('bankalar.kartGorunumu') : t('bankalar.tabloGorunumu')"
          :aria-label="gosterim === 'tablo' ? t('bankalar.kartGorunumu') : t('bankalar.tabloGorunumu')"
          @click="gosterimDegistir"
        />
        <Button
          :label="t('bankalar.excel')"
          icon="pi pi-file-excel"
          class="p-button-sm p-button-outlined"
          :loading="excelYukleniyor"
          @click="excelIndir"
        />
        <Button
          :label="t('bankalar.yeniBanka')"
          icon="pi pi-plus"
          @click="openDialog"
        />
      </template>
    </PageHeader>

    <div class="kpi-grid">
      <KpiKart
        :baslik="t('bankalar.kpiToplamBanka')"
        :deger="ozet.toplamBanka"
        ikon="pi pi-building"
        :para-birimi="false"
        renk="var(--blue-500)"
      />
      <KpiKart
        :baslik="t('bankalar.kpiToplamBakiye')"
        :deger="ozet.toplamBakiye"
        ikon="pi pi-wallet"
        renk="var(--emerald-500)"
      >
        <template #deger>
          {{ bakiyeGorunur ? formatCurrency(ozet.toplamBakiye) : '••••' }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('bankalar.kpiPozitifBakiye')"
        :deger="ozet.pozitifBakiye"
        ikon="pi pi-arrow-up-right"
        renk="var(--sky-500)"
      >
        <template #deger>
          {{ bakiyeGorunur ? formatCurrency(ozet.pozitifBakiye) : '••••' }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('bankalar.kpiEslesmemisHareket')"
        :deger="ozet.eslesmemisHareket"
        ikon="pi pi-exclamation-circle"
        :para-birimi="false"
        renk="var(--amber-500)"
      />
    </div>

    <div
      v-if="gosterim === 'tablo'"
      class="table-container"
    >
      <ListeDurumu
        v-if="loading || yuklemeHatasi"
        :yukleniyor="loading"
        :hata="yuklemeHatasi"
        :yeniden-dene="bankalariYukle"
      />
      <AppDataTable
        v-else
        :value="bankaStore.bankalar"
        striped-rows
        :rows="10"
        :paginator="true"
        paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
        :rows-per-page-options="[10, 20, 50]"
        :current-page-report-template="'{first} - {last} ({totalRecords} ' + $t('common.recordsWord') + ')'"
        gorunum-anahtari="bankalar"
        arama-aktif
        :arama-placeholder="t('bankalar.aramaPlaceholder')"
      >
        <Column
          field="ad"
          :header="t('bankalar.colBankaAdi')"
          style="width: 200px"
          sortable
        />
        <Column
          field="hesapNo"
          :header="t('bankalar.colHesapNo')"
          style="width: 150px"
        >
          <template #body="s">
            {{ s.data.hesapNo || '-' }}
          </template>
        </Column>
        <Column
          field="iban"
          :header="t('bankalar.iban')"
          style="width: 230px"
        >
          <template #body="s">
            <button
              v-if="s.data.iban"
              type="button"
              class="kopyalanabilir"
              :aria-label="t('bankalar.ibanKopyalandi')"
              @click="kopyala(s.data.iban, t('bankalar.ibanKopyalandi'))"
            >
              {{ s.data.iban }} <i class="pi pi-copy kopyala-ikon" />
            </button>
            <span v-else>-</span>
          </template>
        </Column>
        <Column
          field="bakiye"
          :header="t('bankalar.colBakiye')"
          style="width: 130px"
          sortable
        >
          <template #body="s">
            <template v-if="bakiyeGorunur">
              <span
                v-if="dovizliMi(s.data)"
                class="gizli-veri bakiye-hucre"
              >
                <span :class="bakiyePozitifMi(s.data) ? 'positive' : 'negative'">{{ formatDoviz(s.data.dovizBakiye, s.data.paraBirimi) }}</span>
                <small
                  class="tl-karsilik"
                  data-test="banka-tl-karsilik"
                >{{ formatYaklasikTl(s.data.bakiye) }}</small>
              </span>
              <span
                v-else
                class="gizli-veri"
                :class="s.data.bakiye >= 0 ? 'positive' : 'negative'"
              >{{ formatCurrency(s.data.bakiye) }}</span>
            </template>
            <span v-else>••••</span>
          </template>
        </Column>
        <Column
          :header="t('common.actions')"
          style="width: 70px"
        >
          <template #body="s">
            <SatirEylemleri
              :gorunur="{ duzenle: true, sil: authStore.isAdmin }"
              :baslik="s.data.ad"
              :items="bankaMenuItems(s.data)"
              @duzenle="editBanka(s.data)"
              @sil="confirmDelete(s.data.id)"
            />
          </template>
        </Column>
        <template #empty>
          <EmptyState
            v-if="bankaStore.bankalar.length === 0"
            :message="t('bankalar.empty')"
            :sub-message="t('bankalar.emptyHint')"
            illustrasyon="liste"
            icon="pi pi-building"
            :action-label="t('bankalar.yeniBanka')"
            action-icon="pi pi-plus"
            @action="openDialog"
          />
        </template>
      </AppDataTable>
    </div>

    <div
      v-else
      class="banka-kartlar"
    >
      <ListeDurumu
        v-if="loading || yuklemeHatasi"
        class="banka-kart-durum"
        :yukleniyor="loading"
        :hata="yuklemeHatasi"
        :yeniden-dene="bankalariYukle"
      />
      <EmptyState
        v-else-if="bankaStore.bankalar.length === 0"
        :message="t('bankalar.empty')"
        :sub-message="t('bankalar.emptyHint')"
        icon="pi pi-building"
        :action-label="t('bankalar.yeniBanka')"
        action-icon="pi pi-plus"
        @action="openDialog"
      />
      <div
        v-for="b in bankaStore.bankalar"
        :key="b.id"
        class="banka-kart"
      >
        <div class="banka-kart-ust">
          <strong>{{ b.ad }}</strong>
          <SatirEylemleri
            :gorunur="{ duzenle: true, sil: authStore.isAdmin }"
            :baslik="b.ad"
            :items="bankaMenuItems(b)"
            @duzenle="editBanka(b)"
            @sil="confirmDelete(b.id)"
          />
        </div>
        <div class="banka-kart-satir">
          <i class="pi pi-hashtag" /> {{ b.hesapNo || '-' }}
        </div>
        <button
          v-if="b.iban"
          type="button"
          class="kopyalanabilir banka-kart-iban"
          :aria-label="t('bankalar.ibanKopyalandi')"
          @click="kopyala(b.iban, t('bankalar.ibanKopyalandi'))"
        >
          <i class="pi pi-copy kopyala-ikon" /> {{ b.iban }}
        </button>
        <div class="banka-kart-bakiye">
          <span
            v-if="bakiyeGorunur && dovizliMi(b)"
            class="bakiye-hucre"
          >
            <span :class="bakiyePozitifMi(b) ? 'positive' : 'negative'">{{ formatDoviz(b.dovizBakiye, b.paraBirimi) }}</span>
            <small class="tl-karsilik">{{ formatYaklasikTl(b.bakiye) }}</small>
          </span>
          <span
            v-else-if="bakiyeGorunur"
            :class="b.bakiye >= 0 ? 'positive' : 'negative'"
          >{{ formatCurrency(b.bakiye) }}</span>
          <span v-else>••••</span>
          <Button
            :label="t('bankalar.hareketler')"
            icon="pi pi-list"
            size="small"
            text
            @click="detayAc(b)"
          />
        </div>
      </div>
    </div>
    <AppDialog
      v-model:visible="showDialog"
      :header="editingId ? t('bankalar.duzenle') : t('bankalar.yeniBanka')"
      modal
      size="sm"
    >
      <div class="form-group">
        <label>{{ t('bankalar.bankaAdi') }}</label>
        <InputText
          v-model="form.ad"
          :placeholder="t('bankalar.bankaAdiPlaceholder')"
          class="w-full"
        />
      </div>
      <div class="form-group">
        <label>{{ t('bankalar.hesapNo') }}</label>
        <InputText
          v-model="form.hesapNo"
          :placeholder="t('bankalar.hesapNoPlaceholder')"
          class="w-full"
        />
      </div>
      <div class="form-group">
        <label>{{ t('bankalar.iban') }}</label>
        <InputText
          v-model="form.iban"
          :placeholder="t('bankalar.ibanPlaceholder')"
          class="w-full"
          :invalid="!ibanGecerli"
        />
        <small
          v-if="!ibanGecerli"
          class="alan-hata"
        >{{ t('bankalar.ibanGecersiz') }}</small>
      </div>
      <div class="form-group">
        <label for="banka-para-birimi">{{ t('bankalar.paraBirimi') }}</label>
        <Select
          v-model="form.paraBirimi"
          input-id="banka-para-birimi"
          :options="paraBirimiSecenekleri"
          option-label="label"
          option-value="value"
          :disabled="!!editingId"
          class="w-full"
          data-test="banka-para-birimi"
        />
        <small
          v-if="editingId"
          class="alan-not"
          data-test="banka-para-birimi-not"
        >{{ t('bankalar.paraBirimiDegistirilemez') }}</small>
      </div>
      <div
        v-if="!editingId"
        class="form-group"
      >
        <label for="banka-acilis-bakiye">{{ acilisBakiyesiEtiketi }}</label>
        <InputNumber
          v-model="form.bakiye"
          input-id="banka-acilis-bakiye"
          :min="0"
          :min-fraction-digits="2"
          :max-fraction-digits="2"
          class="w-full"
          data-test="banka-acilis-bakiye"
        />
        <small
          v-if="formDovizli"
          class="alan-not"
          data-test="banka-acilis-kur-not"
        >{{ t('bankalar.acilisBakiyesiKurNotu') }}</small>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="closeDialog"
        />
        <Button
          :label="editingId ? t('bankalar.guncelle') : t('common.save')"
          icon="pi pi-check"
          :loading="saving"
          :disabled="!ibanGecerli"
          @click="saveBanka"
        />
      </template>
    </AppDialog>

    <!-- Banka detayı: bakiye kartı ve hareket (mutabakat) geçmişi -->
    <Drawer
      v-model:visible="detayDialog"
      position="right"
      :header="detayBanka?.ad || t('bankalar.title')"
      :style="{ width: '640px', maxWidth: '96vw' }"
    >
      <div
        v-if="detayBanka"
        class="detay-bilgi"
      >
        <div class="detay-kutu">
          <span>{{ t('bankalar.colBakiye') }}</span>
          <strong
            v-if="bakiyeGorunur && dovizliMi(detayBanka)"
            class="bakiye-hucre"
          >
            <span :class="bakiyePozitifMi(detayBanka) ? 'positive' : 'negative'">
              {{ formatDoviz(detayBanka.dovizBakiye, detayBanka.paraBirimi) }}
            </span>
            <small class="tl-karsilik">{{ formatYaklasikTl(detayBanka.bakiye) }}</small>
          </strong>
          <strong
            v-else-if="bakiyeGorunur"
            :class="detayBanka.bakiye >= 0 ? 'positive' : 'negative'"
          >
            {{ formatCurrency(detayBanka.bakiye) }}
          </strong>
          <strong v-else>••••</strong>
        </div>
        <div class="detay-kutu">
          <span>{{ t('bankalar.colHesapNo') }}</span>
          <strong>{{ detayBanka.hesapNo || '-' }}</strong>
        </div>
        <div class="detay-kutu genis">
          <span>IBAN</span>
          <strong
            class="kopyalanabilir"
            @click="detayBanka.iban && kopyala(detayBanka.iban, t('bankalar.ibanKopyalandi'))"
          >
            {{ detayBanka.iban || '-' }} <i
              v-if="detayBanka.iban"
              class="pi pi-copy kopyala-ikon"
            />
          </strong>
        </div>
      </div>

      <div class="detay-baslik">
        <span><i class="pi pi-list" /> {{ t('bankalar.hareketler') }}</span>
        <div class="detay-aksiyonlar">
          <Button
            v-if="yazmaYetkisi"
            :label="t('bankalar.hareketEkle')"
            icon="pi pi-plus"
            class="p-button-sm"
            data-test="banka-hareket-ekle"
            @click="manuelDialogAc"
          />
          <Button
            :label="t('bankalar.mutabakataGit')"
            icon="pi pi-link"
            class="p-button-sm p-button-outlined"
            @click="mutabakataGit"
          />
        </div>
      </div>

      <div class="detay-ozet">
        <div class="detay-ozet-kutu">
          <span>{{ t('bankalar.borcToplam') }}</span>
          <strong class="negative">{{ formatCurrency(hareketBorcToplam) }}</strong>
        </div>
        <div class="detay-ozet-kutu">
          <span>{{ t('bankalar.alacakToplam') }}</span>
          <strong class="positive">{{ formatCurrency(hareketAlacakToplam) }}</strong>
        </div>
      </div>

      <div class="detay-filtre">
        <Select
          v-model="hareketDurum"
          :options="hareketDurumSecenekleri"
          option-label="label"
          option-value="value"
          :placeholder="t('bankalar.tumu')"
          show-clear
          class="detay-filtre-alan"
        />
        <DatePicker
          v-model="hareketTarih"
          selection-mode="range"
          date-format="dd.mm.yy"
          :placeholder="t('bankalar.tarihAraligi')"
          class="detay-filtre-alan"
        />
      </div>

      <DataTable
        :value="filtreliHareketler"
        :loading="hareketYukleniyor"
        striped-rows
        size="small"
        scrollable
        scroll-height="52vh"
        :paginator="filtreliHareketler.length > 20"
        :rows="20"
      >
        <template #empty>
          <EmptyState :message="t('bankalar.hareketYok')" />
        </template>
        <Column
          field="tarih"
          :header="t('common.date')"
          style="width: 110px"
        />
        <Column
          field="aciklama"
          :header="t('common.description')"
        >
          <template #body="s">
            <span>{{ s.data.aciklama }}</span>
            <span
              v-if="manuelSatir(s.data)"
              class="kaynak-etiket"
            >{{ t('bankalar.manuel') }}</span>
          </template>
        </Column>
        <Column
          field="borc"
          :header="t('bankalar.borc')"
          style="width: 110px"
        >
          <template #body="s">
            <template v-if="bakiyeGorunur && s.data.borc">
              <span>{{ formatCurrency(s.data.borc) }}</span>
              <small
                v-if="dovizHareketMetni(s.data)"
                class="doviz-alt"
                data-test="banka-hareket-doviz"
              >{{ dovizHareketMetni(s.data) }}</small>
            </template>
          </template>
        </Column>
        <Column
          field="alacak"
          :header="t('bankalar.alacak')"
          style="width: 110px"
        >
          <template #body="s">
            <template v-if="bakiyeGorunur && s.data.alacak">
              <span>{{ formatCurrency(s.data.alacak) }}</span>
              <small
                v-if="dovizHareketMetni(s.data)"
                class="doviz-alt"
                data-test="banka-hareket-doviz"
              >{{ dovizHareketMetni(s.data) }}</small>
            </template>
          </template>
        </Column>
        <Column
          field="bakiye"
          :header="t('bankalar.colBakiye')"
          style="width: 120px"
        >
          <template #body="s">
            <span
              v-if="bakiyeGorunur"
              class="gizli-veri"
            >{{ formatCurrency(s.data.bakiye) }}</span>
            <span v-else>••••</span>
          </template>
        </Column>
        <Column
          field="eslestirildi"
          :header="t('bankalar.durum')"
          style="width: 120px"
        >
          <template #body="s">
            <Tag
              v-if="s.data.eslestirildi"
              severity="success"
              :value="t('bankalar.eslesti')"
            />
            <Tag
              v-else
              severity="warn"
              :value="t('bankalar.bekliyor')"
            />
          </template>
        </Column>
        <Column
          :header="t('common.actions')"
          style="width: 72px"
        >
          <template #body="s">
            <Button
              v-if="manuelSatir(s.data)"
              icon="pi pi-trash"
              class="p-button-rounded p-button-text p-button-danger"
              :title="t('bankalar.hareketSil')"
              :aria-label="t('bankalar.hareketSil')"
              data-test="banka-hareket-sil"
              @click="hareketSilOnay(s.data)"
            />
          </template>
        </Column>
      </DataTable>
    </Drawer>

    <!-- Manuel banka hareketi ekleme -->
    <AppDialog
      v-model:visible="manuelDialog"
      :header="t('bankalar.manuelHareketBaslik')"
      modal
      size="sm"
      :dismissable-mask="false"
    >
      <div class="manuel-form">
        <FormField
          :label="t('bankalar.yon')"
          group
          required
        >
          <template #default="{ etiketId }">
            <div
              class="yon-btns"
              role="group"
              :aria-labelledby="etiketId"
            >
              <button
                type="button"
                class="yon-btn"
                :class="{ aktif: manuelForm.yon === 'GIRIS' }"
                :aria-pressed="manuelForm.yon === 'GIRIS' ? 'true' : 'false'"
                data-test="manuel-yon-GIRIS"
                @click="manuelYonSec('GIRIS')"
              >
                <i
                  class="pi pi-arrow-down-left"
                  aria-hidden="true"
                />
                {{ t('bankalar.giris') }}
              </button>
              <button
                type="button"
                class="yon-btn"
                :class="{ aktif: manuelForm.yon === 'CIKIS' }"
                :aria-pressed="manuelForm.yon === 'CIKIS' ? 'true' : 'false'"
                data-test="manuel-yon-CIKIS"
                @click="manuelYonSec('CIKIS')"
              >
                <i
                  class="pi pi-arrow-up-right"
                  aria-hidden="true"
                />
                {{ t('bankalar.cikis') }}
              </button>
            </div>
          </template>
        </FormField>
        <FormField
          :label="manuelTutarEtiketi"
          required
          :error="manuelHatalar.tutar"
        >
          <template #default="{ id, hataId }">
            <InputNumber
              v-model="manuelForm.tutar"
              :input-id="id"
              :aria-describedby="manuelHatalar.tutar ? hataId : undefined"
              :aria-invalid="manuelHatalar.tutar ? 'true' : 'false'"
              :min="0.01"
              :min-fraction-digits="2"
              :max-fraction-digits="2"
              :placeholder="manuelTutarEtiketi"
              class="w-full"
              data-test="manuel-tutar"
            />
          </template>
        </FormField>
        <Message
          v-if="detayDovizli"
          severity="info"
          :closable="false"
          data-test="manuel-doviz-not"
        >
          {{ t('bankalar.manuelHareketDovizNotu') }}
        </Message>
        <div class="form-grid-2">
          <FormField
            :label="t('bankalar.tarih')"
            required
            :error="manuelHatalar.tarih"
          >
            <template #default="{ id, hataId }">
              <DatePicker
                v-model="manuelForm.tarih"
                :input-id="id"
                :aria-describedby="manuelHatalar.tarih ? hataId : undefined"
                :aria-invalid="manuelHatalar.tarih ? 'true' : 'false'"
                show-icon
                date-format="dd.mm.yy"
                class="w-full"
                data-test="manuel-tarih"
              />
            </template>
          </FormField>
          <FormField :label="t('bankalar.degerTarihiOpsiyonel')">
            <template #default="{ id }">
              <DatePicker
                v-model="manuelForm.valorTarihi"
                :input-id="id"
                show-icon
                show-clear
                date-format="dd.mm.yy"
                class="w-full"
                data-test="manuel-valor"
              />
            </template>
          </FormField>
        </div>
        <FormField
          :label="t('bankalar.aciklama')"
          required
          :error="manuelHatalar.aciklama"
        >
          <template #default="{ id, hataId }">
            <Textarea
              :id="id"
              v-model="manuelForm.aciklama"
              rows="2"
              auto-resize
              maxlength="500"
              :aria-describedby="manuelHatalar.aciklama ? hataId : undefined"
              :aria-invalid="manuelHatalar.aciklama ? 'true' : 'false'"
              :placeholder="t('bankalar.aciklamaPlaceholder')"
              class="w-full"
              data-test="manuel-aciklama"
            />
          </template>
        </FormField>
        <Message
          v-if="manuelHata"
          severity="error"
          :closable="false"
          role="alert"
          data-test="manuel-hata"
        >
          {{ manuelHata }}
        </Message>
      </div>
      <template #footer>
        <Button
          :label="t('common.vazgec')"
          icon="pi pi-times"
          class="p-button-text"
          :disabled="manuelKaydediliyor"
          data-test="manuel-vazgec"
          @click="manuelDialogKapat"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="manuelKaydediliyor"
          data-test="manuel-kaydet"
          @click="manuelKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useBankaStore } from '../stores/bankaStore.js'
import ListeDurumu from '../components/ListeDurumu.vue'
import { useAuthStore } from '../stores/authStore.js'
import { usePanoyaKopyala } from '../composables/usePanoyaKopyala.js'
import { useFormKorumasi } from '../composables/useFormKorumasi.js'
import { excelAPI, bankaMutabakatAPI, bankaAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import KpiKart from '../components/KpiKart.vue'
import AppDialog from '../components/AppDialog.vue'
import FormField from '../components/FormField.vue'
import {
  formatCurrency,
  formatDoviz,
  formatDovizKur,
  formatYaklasikTl,
  getLocalDateString
} from '../utils/format.js'
import { PARA_BIRIMLERI, dovizliMi, paraBirimiNormalize } from '../utils/paraBirimi.js'
import { useI18n } from 'vue-i18n'

const toastBildirim = useToastBildirim()
const { t } = useI18n()
const confirm = useConfirm()
const router = useRouter()
const bankaStore = useBankaStore()
const authStore = useAuthStore()
const { kopyala } = usePanoyaKopyala()

// Manuel hareket ekleme/silme: ADMIN, MUHASEBE veya FINANS_WRITE yetkisi.
const yazmaYetkisi = computed(() =>
  ['ADMIN', 'MUHASEBE'].includes(authStore?.kullanici?.role) ||
  (typeof authStore?.hasPermission === 'function' && authStore.hasPermission('FINANS_WRITE'))
)

// Gorunum: tablo / kart (kucuk ekranda varsayilan kart).
const GORUNUM_ANAHTAR = 'raspel_banka_gosterim'
const gosterim = ref(
  localStorage.getItem(GORUNUM_ANAHTAR)
  || (typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    && window.matchMedia('(max-width: 768px)').matches ? 'kart' : 'tablo')
)
const gosterimDegistir = () => {
  gosterim.value = gosterim.value === 'tablo' ? 'kart' : 'tablo'
  localStorage.setItem(GORUNUM_ANAHTAR, gosterim.value)
}

const showDialog = ref(false)
const loading = ref(false)
const saving = ref(false)
const editingId = ref(null)
const excelYukleniyor = ref(false)

// Para birimi secenekleri (hibrit doviz modeli).
const paraBirimiSecenekleri = PARA_BIRIMLERI.map((kod) => ({ label: kod, value: kod }))

// Dovizli hesapta ana bakiye doviz tutari, altinda TL karsiligi gosterilir.
const bakiyePozitifMi = (hesap) => Number(hesap?.dovizBakiye ?? hesap?.bakiye ?? 0) >= 0

// Defter satirinda doviz tutari/kur varsa TL tutarin altinda gosterilir.
const dovizHareketMetni = (hareket) => {
  if (!hareket || paraBirimiNormalize(hareket.paraBirimi) === 'TRY') return ''
  if (hareket.dovizTutar === null || hareket.dovizTutar === undefined) return ''
  return formatDovizKur(hareket.dovizTutar, hareket.paraBirimi, hareket.kur)
}

// KPI ozeti (hesap/bakiye/eslesmemis hareket).
const ozet = ref({ toplamBanka: 0, toplamBakiye: 0, pozitifBakiye: 0, eslesmemisHareket: 0 })
const ozetYukle = async () => {
  try {
    const r = await bankaAPI.ozet()
    ozet.value = { ...ozet.value, ...(r.data || {}) }
  } catch {
    /* ozet alinamazsa KPI sifirda kalir */
  }
}

// Bakiye gizle/goster (memur ekrani icin); tercih hatirlanir.
const BAKIYE_ANAHTAR = 'raspel_banka_bakiye_gorunur'
const bakiyeGorunur = ref(localStorage.getItem(BAKIYE_ANAHTAR) !== '0')
const bakiyeGorunurlukDegistir = () => {
  bakiyeGorunur.value = !bakiyeGorunur.value
  localStorage.setItem(BAKIYE_ANAHTAR, bakiyeGorunur.value ? '1' : '0')
}

// Banka detayı: hareket (mutabakat) geçmişi
const detayDialog = ref(false)
const detayBanka = ref(null)
const hareketler = ref([])
const hareketYukleniyor = ref(false)

// Drawer hareket filtreleri + özet.
const hareketDurum = ref(null)
const hareketTarih = ref(null)
const hareketDurumSecenekleri = computed(() => [
  { label: t('bankalar.eslesti'), value: 'ESLESTI' },
  { label: t('bankalar.bekliyor'), value: 'BEKLIYOR' }
])
const filtreliHareketler = computed(() =>
  hareketler.value.filter((h) => {
    if (hareketDurum.value === 'ESLESTI' && !h.eslestirildi) return false
    if (hareketDurum.value === 'BEKLIYOR' && h.eslestirildi) return false
    if (Array.isArray(hareketTarih.value) && hareketTarih.value.length === 2 && hareketTarih.value[0]) {
      const t = h.tarih || ''
      if (t < getLocalDateString(hareketTarih.value[0]) || t > getLocalDateString(hareketTarih.value[1])) return false
    }
    return true
  })
)
const hareketBorcToplam = computed(() => hareketler.value.reduce((a, h) => a + (Number(h.borc) || 0), 0))
const hareketAlacakToplam = computed(() => hareketler.value.reduce((a, h) => a + (Number(h.alacak) || 0), 0))

const hareketleriYenile = async (banka) => {
  if (!banka?.id) return
  hareketYukleniyor.value = true
  try {
    const r = await bankaMutabakatAPI.listele(banka.id)
    hareketler.value = Array.isArray(r.data) ? r.data : []
  } catch {
    hareketler.value = []
  } finally {
    hareketYukleniyor.value = false
  }
}

const detayAc = async (banka) => {
  detayBanka.value = banka
  detayDialog.value = true
  hareketDurum.value = null
  hareketTarih.value = null
  hareketler.value = []
  await hareketleriYenile(banka)
}

const mutabakataGit = () => {
  detayDialog.value = false
  router.push({ name: 'BankaMutabakat' })
}

// Yalnizca manuel kaynakli defter satirlari silinebilir.
const manuelSatir = (hareket) =>
  hareket?.kaynak === 'DEFTER' && hareket?.kaynakTip === 'MANUEL'

// Drawer'daki hesap dovizli mi? Manuel hareket tutari hesap para birimindedir.
const detayDovizli = computed(() => dovizliMi(detayBanka.value))
const manuelTutarEtiketi = computed(() =>
  detayDovizli.value
    ? t('bankalar.tutarDoviz', { paraBirimi: paraBirimiNormalize(detayBanka.value?.paraBirimi) })
    : t('bankalar.tutar')
)

// Manuel hareket ekleme dialogu
const manuelDialog = ref(false)
const manuelKaydediliyor = ref(false)
const manuelHata = ref('')
const manuelHatalar = ref({})
const bosManuelForm = () => ({
  yon: 'GIRIS',
  tutar: null,
  tarih: new Date(),
  valorTarihi: null,
  aciklama: ''
})
const manuelForm = ref(bosManuelForm())

const manuelDialogAc = () => {
  if (!yazmaYetkisi.value || !detayBanka.value?.id) return
  manuelForm.value = bosManuelForm()
  manuelHatalar.value = {}
  manuelHata.value = ''
  manuelDialog.value = true
}

const manuelDialogKapat = () => {
  if (manuelKaydediliyor.value) return
  manuelDialog.value = false
}

const manuelYonSec = (yon) => {
  manuelForm.value.yon = yon
  manuelHatalar.value = { ...manuelHatalar.value, tutar: '' }
}

const manuelDogrula = () => {
  const h = {}
  const tutar = Number(manuelForm.value.tutar)
  if (!Number.isFinite(tutar) || tutar <= 0) h.tutar = t('bankalar.tutarZorunlu')
  if (!manuelForm.value.tarih) h.tarih = t('bankalar.tarihZorunlu')
  if (!(manuelForm.value.aciklama || '').trim()) h.aciklama = t('bankalar.aciklamaZorunlu')
  manuelHatalar.value = h
  return Object.keys(h).length === 0
}

// Ekstre listesi + banka ozeti/bakiyesini tazeler.
const manuelSonrasiYenile = async () => {
  try {
    await bankaStore.getAllBankalar()
  } catch {
    // Liste yenilenemezse mevcut veriler korunur.
  }
  ozetYukle()
  if (detayBanka.value?.id) {
    const guncel = bankaStore.bankalar.find((b) => b.id === detayBanka.value.id)
    if (guncel) detayBanka.value = guncel
    await hareketleriYenile(detayBanka.value)
  }
}

const manuelKaydet = async () => {
  // Cift tiklama / Enter korumasi.
  if (manuelKaydediliyor.value) return
  if (!detayBanka.value?.id) return
  if (!manuelDogrula()) return
  manuelKaydediliyor.value = true
  manuelHata.value = ''
  try {
    const tutar = Number(manuelForm.value.tutar)
    const govde = {
      tarih: getLocalDateString(manuelForm.value.tarih),
      aciklama: manuelForm.value.aciklama.trim(),
      borc: manuelForm.value.yon === 'CIKIS' ? tutar : 0,
      alacak: manuelForm.value.yon === 'GIRIS' ? tutar : 0
    }
    if (manuelForm.value.valorTarihi) {
      govde.valorTarihi = getLocalDateString(manuelForm.value.valorTarihi)
    }
    await bankaAPI.addHareket(detayBanka.value.id, govde)
    toastBildirim.basarili(t('bankalar.hareketEklendi'))
    manuelDialog.value = false
    await manuelSonrasiYenile()
  } catch (err) {
    const mesaj = err?.response?.data?.message || t('bankalar.islemBasarisiz')
    manuelHata.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    manuelKaydediliyor.value = false
  }
}

const hareketSilOnay = (hareket) => {
  if (!manuelSatir(hareket) || !detayBanka.value?.id) return
  confirm.require({
    message: t('bankalar.hareketSilOnay'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await bankaAPI.deleteHareket(detayBanka.value.id, hareket.id)
        toastBildirim.basarili(t('bankalar.hareketSilindi'))
        await manuelSonrasiYenile()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('bankalar.silmeBasarisiz'))
      }
    }
  })
}

// Satir ⋮ menusu: hareketler (detay); duzenle/sil yerlesik gelir.
const bankaMenuItems = (b) => [
  { etiket: t('bankalar.hareketler'), ikon: 'pi pi-list', islem: () => detayAc(b) }
]

const form = ref({ ad: '', hesapNo: '', iban: '', bakiye: 0, paraBirimi: 'TRY' })
const { temizle: formTemizle } = useFormKorumasi(form)

// Formdaki secili para birimi dovizli mi? Acilis bakiyesi etiketi buna gore degisir.
const formDovizli = computed(() => paraBirimiNormalize(form.value.paraBirimi) !== 'TRY')
const acilisBakiyesiEtiketi = computed(() =>
  formDovizli.value
    ? t('bankalar.acilisBakiyesiDoviz', { paraBirimi: paraBirimiNormalize(form.value.paraBirimi) })
    : t('bankalar.acilisBakiyesi')
)

// TR IBAN: "TR" + 24 rakam (26 karakter). Bos birakilabilir.
const IBAN_TR_RE = /^TR\d{24}$/
const ibanNormalize = (v) => (v || '').replace(/\s+/g, '').toUpperCase()
const ibanGecerli = computed(() => {
  const s = ibanNormalize(form.value.iban)
  return s === '' || IBAN_TR_RE.test(s)
})

const yuklemeHatasi = ref('')

const bankalariYukle = async () => {
  loading.value = true
  yuklemeHatasi.value = ''
  try {
    await bankaStore.getAllBankalar()
    ozetYukle()
  } catch {
    yuklemeHatasi.value = t('bankalar.hataYukleme')
    toastBildirim.hata(t('bankalar.hataYukleme'))
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await bankalariYukle()
})

const openDialog = () => {
  editingId.value = null
  form.value = { ad: '', hesapNo: '', iban: '', bakiye: 0, paraBirimi: 'TRY' }
  formTemizle()
  showDialog.value = true
}

const closeDialog = () => {
  showDialog.value = false
}

const editBanka = (banka) => {
  editingId.value = banka.id
  form.value = {
    ad: banka.ad,
    hesapNo: banka.hesapNo || '',
    iban: banka.iban || '',
    bakiye: 0,
    paraBirimi: paraBirimiNormalize(banka.paraBirimi)
  }
  formTemizle()
  showDialog.value = true
}

const saveBanka = async () => {
  if (!form.value.ad.trim()) {
    toastBildirim.uyari(t('bankalar.adBosOlamaz'))
    return
  }
  if (!ibanGecerli.value) {
    toastBildirim.uyari(t('bankalar.ibanGecersiz'))
    return
  }
  const iban = ibanNormalize(form.value.iban)
  saving.value = true
  try {
    if (editingId.value) {
      await bankaStore.updateBanka(editingId.value, {
        ad: form.value.ad,
        hesapNo: form.value.hesapNo,
        iban
      })
      toastBildirim.basarili(t('bankalar.guncellendi'))
    } else {
      await bankaStore.addBanka({
        ...form.value,
        iban,
        paraBirimi: paraBirimiNormalize(form.value.paraBirimi)
      })
      toastBildirim.basarili(t('bankalar.olusturuldu'))
    }
    formTemizle()
    closeDialog()
    ozetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('bankalar.islemBasarisiz'))
  } finally {
    saving.value = false
  }
}

const confirmDelete = (id) => {
  confirm.require({
    message: t('bankalar.silOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await bankaStore.deleteBanka(id)
        toastBildirim.basarili(t('bankalar.silindi'))
        ozetYukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('bankalar.silmeBasarisiz'))
      }
    }
  })
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const res = await excelAPI.bankalar()
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', 'Bankalar.xlsx')
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toastBildirim.basarili(t('bankalar.excelIndirildi'))
  } catch {
    toastBildirim.hata(t('bankalar.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}

</script>

<style scoped>
.bankalar-container {
  padding: 0;
  max-width: 100%;
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(170px, 100%), 1fr));
  gap: 12px;
  margin-bottom: 1rem;
}
.table-container {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.form-group {
  margin-bottom: var(--space-7);
}
.form-group label {
  display: block;
  margin-bottom: var(--space-3);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.positive {
  color: var(--success-text);
  font-weight: var(--weight-semibold);
}
.negative {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.bakiye-hucre {
  display: inline-flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  line-height: 1.25;
}
.tl-karsilik {
  font-size: var(--font-xs);
  font-weight: 400;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.alan-not {
  display: block;
  margin-top: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-muted);
  line-height: 1.4;
}
.doviz-alt {
  display: block;
  margin-top: 2px;
  font-size: var(--font-xs);
  font-weight: 400;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.kopyalanabilir {
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: none;
  background: transparent;
  padding: 0;
  font: inherit;
  color: inherit;
}
.detay-bilgi {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-4);
  margin-bottom: var(--space-6);
}
.detay-kutu {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.detay-kutu span {
  font-size: var(--font-xs);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-muted);
}
.detay-kutu.genis {
  grid-column: 1 / -1;
}
.detay-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
  font-weight: 600;
  color: var(--text-primary);
}
.kopyalanabilir:hover {
  color: var(--accent-text);
}
.kopyala-ikon {
  font-size: var(--font-xs);
  opacity: 0.5;
}
.kopyalanabilir:hover .kopyala-ikon {
  opacity: 1;
}
.w-full {
  width: 100% !important;
}
.banka-kartlar {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(280px, 100%), 1fr));
  gap: var(--space-5);
}
.banka-kart-durum {
  grid-column: 1 / -1;
}
.banka-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-5);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--elev-1);
}
.banka-kart-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.banka-kart-ust strong {
  font-size: var(--font-lg);
  color: var(--text-primary);
  min-width: 0;
}
.banka-kart-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.banka-kart-iban {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.banka-kart-bakiye {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: auto;
  padding-top: var(--space-3);
  border-top: 1px solid var(--border);
  font-weight: var(--weight-bold);
}
.detay-ozet {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}
.detay-ozet-kutu {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.detay-ozet-kutu span {
  font-size: var(--font-xs);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-muted);
}
.detay-ozet-kutu strong {
  font-size: var(--font-lg);
}
.detay-filtre {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
  flex-wrap: wrap;
}
.detay-filtre-alan {
  flex: 1 1 180px;
  min-width: 0;
}
.alan-hata {
  display: block;
  margin-top: var(--space-2);
  color: var(--danger-text, var(--red-500));
  font-size: var(--font-xs);
}
.detay-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.kaynak-etiket {
  display: inline-flex;
  align-items: center;
  margin-left: var(--space-2);
  padding: 1px var(--space-2);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.manuel-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.form-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
}
.yon-btns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
.yon-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  padding: var(--space-3) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  transition: border-color 150ms ease-out, background-color 150ms ease-out, color 150ms ease-out;
}
.yon-btn:hover {
  border-color: var(--accent);
  color: var(--text-primary);
}
.yon-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.yon-btn.aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
}

/* Mobil: detay ozeti ve filtreler tek kolona iner. */
@media (max-width: 560px) {
  .detay-ozet {
    grid-template-columns: 1fr;
  }
  .detay-filtre-alan {
    flex: 1 1 100%;
  }
  .form-grid-2 {
    grid-template-columns: 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .yon-btn {
    transition: none;
  }
}
</style>
