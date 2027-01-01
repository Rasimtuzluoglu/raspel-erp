<template>
  <div class="kasa-container">
    <PageHeader
      :title="t('kasa.title')"
      icon="pi pi-wallet"
    >
      <template #actions>
        <Button
          v-if="yazabilir"
          :label="t('kasa.yeniKasa')"
          icon="pi pi-plus"
          @click="openKasaDialog"
        />
        <Button
          v-if="aktarabilir"
          :label="t('kasa.transferler')"
          icon="pi pi-arrow-right-arrow-left"
          class="p-button-outlined"
          aria-haspopup="true"
          aria-controls="kasa-transfer-menu"
          @click="transferMenu?.toggle($event)"
        />
        <Menu
          id="kasa-transfer-menu"
          ref="transferMenu"
          :model="transferMenuModel"
          :popup="true"
        />
        <Button
          :label="t('kasa.gunSonu')"
          icon="pi pi-calendar"
          class="p-button-outlined"
          @click="gunSonuRef?.open()"
        />
        <Button
          :icon="bakiyeGorunur ? 'pi pi-eye-slash' : 'pi pi-eye'"
          text
          rounded
          :title="bakiyeGorunur ? t('kasa.bakiyeGizle') : t('kasa.bakiyeGoster')"
          :aria-label="bakiyeGorunur ? t('kasa.bakiyeGizle') : t('kasa.bakiyeGoster')"
          @click="bakiyeGorunurlukDegistir"
        />
        <Button
          :label="t('kasa.excel')"
          icon="pi pi-file-excel"
          class="p-button-outlined"
          :loading="excelYukleniyor"
          @click="excelIndir"
        />
      </template>
    </PageHeader>

    <div class="kpi-grid">
      <KpiKart
        :baslik="t('kasa.kpiToplamKasa')"
        :deger="ozet.toplamKasa"
        ikon="pi pi-wallet"
        :para-birimi="false"
        ton="bilgi"
      />
      <KpiKart
        :baslik="t('kasa.kpiToplamBakiye')"
        :deger="ozet.toplamBakiye"
        ikon="pi pi-money-bill"
        ton="basari"
      >
        <template #deger>
          {{ bakiyeGorunur ? formatCurrency(ozet.toplamBakiye) : '••••' }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('kasa.kpiBugunGelir')"
        :deger="ozet.bugunGelir"
        ikon="pi pi-arrow-down-left"
        ton="basari"
      >
        <template #deger>
          {{ bakiyeGorunur ? formatCurrency(ozet.bugunGelir) : '••••' }}
        </template>
      </KpiKart>
      <KpiKart
        :baslik="t('kasa.kpiBugunGider')"
        :deger="ozet.bugunGider"
        ikon="pi pi-arrow-up-right"
        ton="tehlike"
      >
        <template #deger>
          {{ bakiyeGorunur ? formatCurrency(ozet.bugunGider) : '••••' }}
        </template>
      </KpiKart>
    </div>

    <div
      v-if="kasaStore.loading && !kasaStore.kasalar.length"
      class="kasa-iskelet"
      role="status"
      :aria-label="t('common.loading')"
    >
      <SkeletonLoader
        :count="3"
        height="132px"
      />
    </div>

    <ListeDurumu
      v-else-if="kasaStore.error && !kasaStore.kasalar.length"
      :hata="kasaStore.error"
      :yeniden-dene="kasaStore.getAllKasalar"
      class="kasa-hata"
    />

    <div
      v-else
      class="kasa-cards"
    >
      <div
        v-for="kasa in kasaStore.kasalar"
        :key="kasa.id"
        class="kasa-card"
        :class="{ active: seciliKasaId === kasa.id }"
        role="button"
        tabindex="0"
        :aria-pressed="seciliKasaId === kasa.id"
        @click="kasaSec(kasa)"
        @keydown.enter.self.prevent="kasaSec(kasa)"
        @keydown.space.self.prevent="kasaSec(kasa)"
      >
        <div class="kasa-ust">
          <i class="pi pi-wallet" />
          <h2>{{ kasa.ad }}</h2>
          <i
            v-if="seciliKasaId === kasa.id"
            class="pi pi-check-circle secili-ikon"
            :title="t('kasa.secili')"
          />
        </div>
        <p
          v-if="bakiyeGorunur && dovizliMi(kasa)"
          class="kasa-bakiye gizli-veri bakiye-hucre"
        >
          <span :class="kasaBakiyePozitifMi(kasa) ? 'positive' : 'negative'">
            {{ formatDoviz(kasa.dovizBakiye, kasa.paraBirimi) }}
          </span>
          <small
            class="tl-karsilik"
            data-test="kasa-tl-karsilik"
          >{{ formatYaklasikTl(kasa.bakiye) }}</small>
        </p>
        <p
          v-else-if="bakiyeGorunur"
          class="kasa-bakiye gizli-veri"
          :class="kasa.bakiye >= 0 ? 'positive' : 'negative'"
        >
          {{ formatCurrency(kasa.bakiye) }}
        </p>
        <p
          v-else
          class="kasa-bakiye"
        >
          ••••
        </p>
        <div class="kasa-islem">
          <SatirEylemleri
            :gorunur="{ duzenle: yazabilir, sil: silebilir }"
            :baslik="kasa.ad"
            :items="kasaMenuItems(kasa)"
            @duzenle="editKasa(kasa)"
            @sil="confirmDel(kasa.id)"
          />
        </div>
      </div>
      <EmptyState
        v-if="kasaStore.kasalar.length === 0"
        :message="t('kasa.empty')"
        :sub-message="t('kasa.emptyHint')"
        icon="pi pi-wallet"
        :action-label="t('kasa.yeniKasa')"
        action-icon="pi pi-plus"
        class="full-width"
        @action="openKasaDialog"
      />
    </div>

    <AppDialog
      v-model:visible="showKasaDialog"
      :header="editingKasaId ? t('kasa.kasaDuzenle') : t('kasa.yeniKasa')"
      modal
      size="xs"
    >
      <div class="form-group">
        <label for="kasa-ad">{{ t('kasa.kasaAdi') }}</label>
        <InputText
          id="kasa-ad"
          v-model="kasaForm.ad"
          :placeholder="t('kasa.kasaAdiPlaceholder')"
          class="w-full"
        />
      </div>
      <div class="form-group">
        <label for="kasa-para-birimi">{{ t('kasa.paraBirimi') }}</label>
        <Select
          v-model="kasaForm.paraBirimi"
          input-id="kasa-para-birimi"
          :options="paraBirimiSecenekleri"
          option-label="label"
          option-value="value"
          :disabled="!!editingKasaId"
          class="w-full"
          data-test="kasa-para-birimi"
        />
        <small
          v-if="editingKasaId"
          class="alan-not"
          data-test="kasa-para-birimi-not"
        >{{ t('kasa.paraBirimiDegistirilemez') }}</small>
      </div>
      <div
        v-if="!editingKasaId"
        class="form-group"
      >
        <label for="kasa-acilis-bakiye">{{ acilisBakiyesiEtiketi }}</label>
        <InputNumber
          v-model="kasaForm.bakiye"
          input-id="kasa-acilis-bakiye"
          :min="0"
          :min-fraction-digits="2"
          :max-fraction-digits="2"
          class="w-full"
          data-test="kasa-acilis-bakiye"
        />
        <small
          v-if="kasaFormDovizli"
          class="alan-not"
          data-test="kasa-acilis-kur-not"
        >{{ t('kasa.acilisBakiyesiKurNotu') }}</small>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="showKasaDialog = false"
        />
        <Button
          :label="editingKasaId ? t('kasa.guncelle') : t('common.save')"
          icon="pi pi-check"
          :loading="saving"
          @click="saveKasa"
        />
      </template>
    </AppDialog>

    <div
      v-if="seciliKasa"
      class="hareket-bolumu"
    >
      <div class="hareket-header">
        <h2>{{ seciliKasa.ad }} {{ t('kasa.hareketler') }}</h2>
        <Button
          v-if="yazabilir"
          :label="t('kasa.gelirEkle')"
          icon="pi pi-plus-circle"
          class="p-button-sm"
          @click="openHareketDialog('GELIR')"
        />
        <Button
          v-if="yazabilir"
          :label="t('kasa.giderEkle')"
          icon="pi pi-minus-circle"
          class="p-button-danger p-button-sm"
          @click="openHareketDialog('GIDER')"
        />
      </div>

      <div class="table-container">
        <div class="hareket-filtre">
          <Select
            v-model="hareketTurFiltre"
            :options="hareketTurSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('kasa.tumTurler')"
            :aria-label="t('kasa.tur')"
            show-clear
            class="hareket-filtre-alan"
          />
          <DatePicker
            v-model="hareketTarihFiltre"
            selection-mode="range"
            date-format="dd.mm.yy"
            :placeholder="t('kasa.tarihAraligi')"
            :aria-label="t('kasa.tarihAraligi')"
            class="hareket-filtre-alan"
          />
          <span class="hareket-toplam">
            {{ t('kasa.hareketSayisi') }}: <strong>{{ filtreliHareketler.length }}</strong>
          </span>
        </div>
        <AppDataTable
          :value="filtreliHareketler"
          striped-rows
          :rows="10"
          :paginator="true"
          paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport"
          :current-page-report-template="'{first} - {last} ({totalRecords} ' + $t('common.recordsWord') + ')'"
          gorunum-anahtari="kasa-hareketler"
        >
          <Column
            field="tarih"
            :header="t('common.date')"
            style="width: 100px"
            sortable
          >
            <template #body="s">
              {{ formatDate(s.data.hareketTarihi) }}
            </template>
          </Column>
          <Column
            field="tur"
            :header="t('kasa.tur')"
            style="width: 80px"
          >
            <template #body="s">
              <span :class="['badge', s.data.tur === 'GELIR' ? 'gelir' : 'gider']">
                {{ s.data.tur === 'GELIR' ? t('kasa.gelir') : t('kasa.gider') }}
              </span>
            </template>
          </Column>
          <Column
            field="tutar"
            :header="t('common.amount')"
            style="width: 120px"
            sortable
          >
            <template #body="s">
              <template v-if="bakiyeGorunur">
                <span
                  class="gizli-veri"
                  :class="s.data.tur === 'GELIR' ? 'positive' : 'negative'"
                >
                  {{ formatCurrency(s.data.tutar) }}
                </span>
                <small
                  v-if="dovizHareketMetni(s.data)"
                  class="doviz-alt"
                  data-test="kasa-hareket-doviz"
                >{{ dovizHareketMetni(s.data) }}</small>
              </template>
              <span v-else>••••</span>
            </template>
          </Column>
          <Column
            field="kategoriAd"
            :header="t('kasa.kategori')"
            style="width: 140px"
          >
            <template #body="s">
              {{ s.data.kategoriAd || '-' }}
            </template>
          </Column>
          <Column
            field="aciklama"
            :header="t('common.description')"
          />
          <Column
            header=""
            style="width: 60px"
          >
            <template #body="s">
              <Button
                v-if="silebilir"
                icon="pi pi-trash"
                :aria-label="$t('common.delete')"
                class="p-button-rounded p-button-danger p-button-sm"
                @click="delHareket(s.data.id)"
              />
            </template>
          </Column>
          <template #empty>
            <EmptyState
              icon="pi pi-wallet"
              :message="t('kasa.hareketYok')"
            />
          </template>
        </AppDataTable>
      </div>
    </div>

    <AppDialog
      v-model:visible="showHareketDialog"
      :header="hareketBaslik"
      modal
      size="sm"
    >
      <div class="form-group">
        <label for="kasa-hareket-tutar">{{ hareketTutarEtiketi }}</label>
        <InputNumber
          v-model="hareketForm.tutar"
          input-id="kasa-hareket-tutar"
          :min="0.01"
          :min-fraction-digits="2"
          :max-fraction-digits="2"
          :class="{ 'p-invalid': hareketHatalar.tutar }"
          class="w-full"
          @input="hareketHatalar.tutar = ''"
        />
        <small
          v-if="hareketHatalar.tutar"
          class="p-error"
        >{{ hareketHatalar.tutar }}</small>
        <p
          v-if="seciliKasaDovizli"
          class="doviz-not"
          data-test="kasa-hareket-doviz-not"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          {{ t('kasa.hareketDovizNotu') }}
        </p>
      </div>
      <div class="form-group">
        <label for="kasa-hareket-tarih">{{ t('kasa.tarihZorunlu') }}</label>
        <DatePicker
          v-model="hareketForm.hareketTarihi"
          input-id="kasa-hareket-tarih"
          date-format="dd.mm.yy"
          class="w-full"
        />
      </div>
      <div class="form-group">
        <label for="kasa-hareket-kategori">{{ t('kasa.kategori') }}</label>
        <!-- Yalniz aktif kategoriler; ust kategori basliklariyla gruplu. -->
        <Dropdown
          v-model="hareketForm.kategoriId"
          input-id="kasa-hareket-kategori"
          :options="kategoriSecenekler"
          option-label="label"
          option-value="value"
          option-group-label="label"
          option-group-children="items"
          :placeholder="t('faturalar.seciniz')"
          class="w-full"
        />
      </div>
      <div class="form-group">
        <label for="kasa-hareket-aciklama">{{ t('common.description') }}</label>
        <Textarea
          id="kasa-hareket-aciklama"
          v-model="hareketForm.aciklama"
          rows="2"
          class="w-full"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="showHareketDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="saving"
          @click="saveHareket"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="showAktarDialog"
      :header="t('kasa.kasaAktar')"
      modal
      size="sm"
    >
      <div class="form-group">
        <label for="kasa-aktar-kaynak">{{ t('kasa.kaynakKasa') }}</label>
        <Dropdown
          v-model="aktarForm.kaynakKasaId"
          input-id="kasa-aktar-kaynak"
          :options="tlKasalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('faturalar.seciniz')"
          class="w-full"
        />
        <small class="alan-not">{{ t('kasa.transferDovizNotu') }}</small>
      </div>
      <div class="form-group">
        <label for="kasa-aktar-hedef">{{ t('kasa.hedefKasa') }}</label>
        <Dropdown
          v-model="aktarForm.hedefKasaId"
          input-id="kasa-aktar-hedef"
          :options="tlKasalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('faturalar.seciniz')"
          class="w-full"
          :invalid="kasaAktarAyni"
        />
        <small
          v-if="kasaAktarAyni"
          class="alan-hata"
        >{{ t('kasa.kaynakHedefAyni') }}</small>
      </div>
      <div class="form-group">
        <label for="kasa-aktar-tutar">{{ t('kasa.tutar') }}</label>
        <InputNumber
          v-model="aktarForm.tutar"
          input-id="kasa-aktar-tutar"
          :min="0.01"
          :min-fraction-digits="2"
          :max-fraction-digits="2"
          class="w-full"
        />
      </div>
      <div
        v-if="aktarForm.kaynakKasaId"
        class="transfer-etki"
      >
        <div class="etki-satir">
          <span>{{ t('kasa.mevcutBakiye') }}</span>
          <strong>{{ bakiyeGorunur ? formatCurrency(kasaAktarKaynakBakiye) : '••••' }}</strong>
        </div>
        <div class="etki-satir">
          <span>{{ t('kasa.transferSonrasi') }}</span>
          <strong
            class="gizli-veri"
            :class="{ negative: kasaAktarSonrasi < 0 }"
          >{{ bakiyeGorunur ? formatCurrency(kasaAktarSonrasi) : '••••' }}</strong>
        </div>
      </div>
      <div class="form-group">
        <label for="kasa-aktar-aciklama">{{ t('common.description') }}</label>
        <InputText
          id="kasa-aktar-aciklama"
          v-model="aktarForm.aciklama"
          :placeholder="t('kasa.ornekSubeDevir')"
          class="w-full"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="showAktarDialog = false"
        />
        <Button
          :label="t('kasa.aktar')"
          icon="pi pi-check"
          :loading="saving"
          :disabled="!kasaAktarGecerli"
          @click="saveAktar"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="showBankaAktarDialog"
      :header="t('kasa.kasadanBankaya')"
      modal
      size="sm"
    >
      <div class="form-group">
        <label for="kasa-banka-aktar-kaynak">{{ t('kasa.kaynakKasa') }}</label>
        <Dropdown
          v-model="bankaAktarForm.kasaId"
          input-id="kasa-banka-aktar-kaynak"
          :options="tlKasalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('faturalar.seciniz')"
          class="w-full"
        />
        <small class="alan-not">{{ t('kasa.transferDovizNotu') }}</small>
      </div>
      <div class="form-group">
        <label for="kasa-banka-aktar-hedef">{{ t('kasa.hedefBanka') }}</label>
        <Dropdown
          v-model="bankaAktarForm.bankaId"
          input-id="kasa-banka-aktar-hedef"
          :options="tlBankalar"
          option-label="ad"
          option-value="id"
          filter
          :placeholder="t('faturalar.seciniz')"
          class="w-full"
        />
      </div>
      <div class="form-group">
        <label for="kasa-banka-aktar-tutar">{{ t('kasa.tutar') }}</label>
        <InputNumber
          v-model="bankaAktarForm.tutar"
          input-id="kasa-banka-aktar-tutar"
          :min="0.01"
          :min-fraction-digits="2"
          :max-fraction-digits="2"
          class="w-full"
        />
      </div>
      <div
        v-if="bankaAktarForm.kasaId"
        class="transfer-etki"
      >
        <div class="etki-satir">
          <span>{{ t('kasa.mevcutBakiye') }}</span>
          <strong>{{ bakiyeGorunur ? formatCurrency(bankaAktarKaynakBakiye) : '••••' }}</strong>
        </div>
        <div class="etki-satir">
          <span>{{ t('kasa.transferSonrasi') }}</span>
          <strong
            class="gizli-veri"
            :class="{ negative: bankaAktarSonrasi < 0 }"
          >{{ bakiyeGorunur ? formatCurrency(bankaAktarSonrasi) : '••••' }}</strong>
        </div>
      </div>
      <div class="form-group">
        <label for="kasa-banka-aktar-aciklama">{{ t('common.description') }}</label>
        <InputText
          id="kasa-banka-aktar-aciklama"
          v-model="bankaAktarForm.aciklama"
          :placeholder="t('kasa.ornekGunSonu')"
          class="w-full"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="showBankaAktarDialog = false"
        />
        <Button
          :label="t('kasa.aktar')"
          icon="pi pi-check"
          :loading="saving"
          :disabled="!bankaAktarGecerli"
          @click="saveBankaAktar"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="showBankadanAktarDialog"
      :header="t('kasa.bankadanKasaya')"
      modal
      size="sm"
    >
      <div class="form-group">
        <label for="kasa-bankadan-kaynak">{{ t('kasa.kaynakBanka') }}</label>
        <Dropdown
          v-model="bankadanAktarForm.bankaId"
          input-id="kasa-bankadan-kaynak"
          :options="tlBankalar"
          option-label="ad"
          option-value="id"
          filter
          :placeholder="t('faturalar.seciniz')"
          class="w-full"
        />
        <small class="alan-not">{{ t('kasa.transferDovizNotu') }}</small>
      </div>
      <div class="form-group">
        <label for="kasa-bankadan-hedef">{{ t('kasa.hedefKasa') }}</label>
        <Dropdown
          v-model="bankadanAktarForm.kasaId"
          input-id="kasa-bankadan-hedef"
          :options="tlKasalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('faturalar.seciniz')"
          class="w-full"
        />
      </div>
      <div class="form-group">
        <label for="kasa-bankadan-tutar">{{ t('kasa.tutar') }}</label>
        <InputNumber
          v-model="bankadanAktarForm.tutar"
          input-id="kasa-bankadan-tutar"
          :min="0.01"
          :min-fraction-digits="2"
          :max-fraction-digits="2"
          class="w-full"
        />
      </div>
      <div
        v-if="bankadanAktarForm.bankaId"
        class="transfer-etki"
      >
        <div class="etki-satir">
          <span>{{ t('kasa.mevcutBakiye') }}</span>
          <strong>{{ bakiyeGorunur ? formatCurrency(bankadanAktarKaynakBakiye) : '••••' }}</strong>
        </div>
        <div class="etki-satir">
          <span>{{ t('kasa.transferSonrasi') }}</span>
          <strong
            class="gizli-veri"
            :class="{ negative: bankadanAktarSonrasi < 0 }"
          >{{ bakiyeGorunur ? formatCurrency(bankadanAktarSonrasi) : '••••' }}</strong>
        </div>
      </div>
      <div class="form-group">
        <label for="kasa-bankadan-aciklama">{{ t('common.description') }}</label>
        <InputText
          id="kasa-bankadan-aciklama"
          v-model="bankadanAktarForm.aciklama"
          :placeholder="t('kasa.ornekGunSonu')"
          class="w-full"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="showBankadanAktarDialog = false"
        />
        <Button
          :label="t('kasa.aktar')"
          icon="pi pi-check"
          :loading="saving"
          :disabled="!bankadanAktarGecerli"
          @click="saveBankadanAktar"
        />
      </template>
    </AppDialog>

    <KasaGunSonuDialog ref="gunSonuRef" />

    <PosVardiyaPanel
      v-model:visible="vardiyaPanelAcik"
      mode="gecmis"
      :kasa-id="vardiyaKasaId"
      :kasa-ad="vardiyaKasaAd"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useKasaStore } from '../stores/kasaStore.js'
import { useKategoriStore } from '../stores/kategoriStore.js'
import { useAuthStore } from '../stores/authStore.js'
import { kasaAPI, excelAPI, bankaAPI } from '../api/index.js'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import KpiKart from '../components/KpiKart.vue'
import KasaGunSonuDialog from '../components/KasaGunSonuDialog.vue'
import PosVardiyaPanel from '../components/PosVardiyaPanel.vue'
import {
  formatCurrency,
  formatDoviz,
  formatDovizKur,
  formatYaklasikTl,
  getLocalDateString,
  formatTarih as formatDate
} from '../utils/format.js'
import { PARA_BIRIMLERI, dovizliMi, paraBirimiNormalize, tlHesapMi } from '../utils/paraBirimi.js'
import { useI18n } from 'vue-i18n'

const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const kasaStore = useKasaStore()
const kategoriStore = useKategoriStore()
const authStore = useAuthStore()

const seciliKasaId = ref(null)
const seciliKasa = ref(null)
const kasaHareketler = ref([])
const saving = ref(false)
const excelYukleniyor = ref(false)
const transferMenu = ref(null)

// Yetki kapilari — backend ile hizali (403 onlenir).
const yazabilir = computed(() =>
  authStore.isAdmin || authStore.kullanici?.role === 'MUHASEBE' || authStore.hasPermission('FINANS_WRITE'))
const silebilir = computed(() => authStore.isAdmin || authStore.hasPermission('FINANS_DELETE'))
const aktarabilir = computed(() => authStore.isAdmin || authStore.kullanici?.role === 'MUHASEBE')

// KPI ozeti.
const ozet = ref({ toplamKasa: 0, toplamBakiye: 0, bugunGelir: 0, bugunGider: 0 })
const ozetYukle = async () => {
  try {
    const r = await kasaAPI.ozet()
    ozet.value = { ...ozet.value, ...(r.data || {}) }
  } catch {
    /* ozet alinamazsa KPI sifirda kalir */
  }
}

// Bakiye gizle/goster (memur ekrani icin); tercih hatirlanir.
const BAKIYE_ANAHTAR = 'raspel_kasa_bakiye_gorunur'
const bakiyeGorunur = ref(localStorage.getItem(BAKIYE_ANAHTAR) !== '0')
const bakiyeGorunurlukDegistir = () => {
  bakiyeGorunur.value = !bakiyeGorunur.value
  localStorage.setItem(BAKIYE_ANAHTAR, bakiyeGorunur.value ? '1' : '0')
}

// Aktarimlar tek menude toplanir.
const transferMenuModel = computed(() => [
  { label: t('kasa.bankadanAktar'), icon: 'pi pi-building-columns', command: () => openBankadanAktarDialog() },
  { label: t('kasa.bankayaAktar'), icon: 'pi pi-building', command: () => openBankaAktarDialog() },
  { label: t('kasa.kasaAktar'), icon: 'pi pi-arrow-right-arrow-left', command: () => openAktarDialog() }
])

// Kasiyer vardiyasi gecmisi (kasa bazli, salt okunur panel: X/Z raporlari).
const vardiyaPanelAcik = ref(false)
const vardiyaKasaId = ref(null)
const vardiyaKasaAd = ref('')
const vardiyaGecmisAc = (kasa) => {
  vardiyaKasaId.value = kasa?.id ?? null
  vardiyaKasaAd.value = kasa?.ad || ''
  vardiyaPanelAcik.value = true
}

const showKasaDialog = ref(false)
const editingKasaId = ref(null)
const kasaForm = ref({ ad: '', bakiye: 0, paraBirimi: 'TRY' })

// Para birimi secenekleri + formul etiketleri (hibrit doviz modeli).
const paraBirimiSecenekleri = PARA_BIRIMLERI.map((kod) => ({ label: kod, value: kod }))
const kasaFormDovizli = computed(() => paraBirimiNormalize(kasaForm.value.paraBirimi) !== 'TRY')
const acilisBakiyesiEtiketi = computed(() =>
  kasaFormDovizli.value
    ? t('kasa.acilisBakiyesiDoviz', { paraBirimi: paraBirimiNormalize(kasaForm.value.paraBirimi) })
    : t('kasa.acilisBakiyesi')
)

// Dovizli kasada ana bakiye doviz, altinda TL karsiligi; hareket satirinda doviz/kur.
const kasaBakiyePozitifMi = (kasa) => Number(kasa?.dovizBakiye ?? kasa?.bakiye ?? 0) >= 0
const dovizHareketMetni = (hareket) => {
  if (!hareket || paraBirimiNormalize(hareket.paraBirimi) === 'TRY') return ''
  if (hareket.dovizTutar === null || hareket.dovizTutar === undefined) return ''
  return formatDovizKur(hareket.dovizTutar, hareket.paraBirimi, hareket.kur)
}

// TL akislari yalnizca TL hesaplarla calisir (dovizli hesaplar filtrelenir).
const tlKasalar = computed(() => kasaStore.kasalar.filter(tlHesapMi))
const tlBankalar = computed(() => bankalar.value.filter(tlHesapMi))

// Secili kasa dovizli ise hareket tutari hesap para birimindedir.
const seciliKasaDovizli = computed(() => dovizliMi(seciliKasa.value))
const hareketTutarEtiketi = computed(() =>
  seciliKasaDovizli.value
    ? t('kasa.tutarDoviz', { paraBirimi: paraBirimiNormalize(seciliKasa.value?.paraBirimi) })
    : t('kasa.tutar')
)

const showHareketDialog = ref(false)
const hareketTur = ref('GELIR')
const hareketForm = ref({ tutar: null, hareketTarihi: new Date(), kategoriId: null, aciklama: '' })
const hareketHatalar = ref({ tutar: '' })

const showAktarDialog = ref(false)
const aktarForm = ref({ kaynakKasaId: null, hedefKasaId: null, tutar: null, aciklama: '' })

const showBankaAktarDialog = ref(false)
const bankaAktarForm = ref({ kasaId: null, bankaId: null, tutar: null, aciklama: '' })
const showBankadanAktarDialog = ref(false)
const bankadanAktarForm = ref({ bankaId: null, kasaId: null, tutar: null, aciklama: '' })
const bankalar = ref([])

// Aktarim sonrasi secili kasanin bakiyesini ve hareket listesini tazele.
const hareketleriTazele = async () => {
  await kasaStore.getAllKasalar()
  const guncel = kasaStore.kasalar.find((k) => k.id === seciliKasaId.value)
  if (guncel) seciliKasa.value = guncel
  if (seciliKasaId.value) {
    const r = await kasaAPI.getHareketler(seciliKasaId.value)
    kasaHareketler.value = r.data
  }
  ozetYukle()
}

const hareketBaslik = computed(() => (hareketTur.value === 'GELIR' ? t('kasa.gelirEkleBaslik') : t('kasa.giderEkleBaslik')))

// Hareket tablosu filtreleri (tur + tarih araligi).
const hareketTurFiltre = ref(null)
const hareketTarihFiltre = ref(null)
const hareketTurSecenekleri = computed(() => [
  { label: t('kasa.gelir'), value: 'GELIR' },
  { label: t('kasa.gider'), value: 'GIDER' }
])
const filtreliHareketler = computed(() =>
  kasaHareketler.value.filter((h) => {
    if (hareketTurFiltre.value && h.tur !== hareketTurFiltre.value) return false
    if (Array.isArray(hareketTarihFiltre.value) && hareketTarihFiltre.value.length === 2 && hareketTarihFiltre.value[0]) {
      const tr = h.hareketTarihi || ''
      if (tr < getLocalDateString(hareketTarihFiltre.value[0]) || tr > getLocalDateString(hareketTarihFiltre.value[1])) return false
    }
    return true
  })
)

const kategoriKapsam = (tur = hareketTur.value) => (tur === 'GELIR' ? 'KASA_GELIR' : 'KASA_GIDER')

// Kategori seceneklerini kapsama gore (aktif) yukler; store onbellekler.
const kategoriSecenekleriYukle = async (tur = hareketTur.value) => {
  try {
    await kategoriStore.seceneklerGetir(kategoriKapsam(tur))
  } catch {
    /* secenek alinamazsa dropdown bos kalir; hareket akisi bozulmaz */
  }
}

// Gruplu dropdown: tum ust kategoriler tek baslikta, alt kategoriler ust adi altinda.
const kategoriSecenekler = computed(() => {
  const kapsam = kategoriKapsam()
  // Backend secenekleri agac olarak doner (ust + altKategoriler); duz liste de desteklenir.
  const ham = kategoriStore.secenekOnbellek?.[kapsam] || []
  const liste = []
  for (const k of ham) {
    liste.push(k)
    if (Array.isArray(k.altKategoriler)) {
      for (const alt of k.altKategoriler) {
        liste.push({
          ...alt,
          ustKategoriId: alt.ustKategoriId ?? k.id,
          ustKategoriAd: alt.ustKategoriAd || k.ad
        })
      }
    }
  }
  const aktifler = liste.filter((k) => k.aktif !== false)
  if (!aktifler.length) return []
  const kokler = aktifler.filter((k) => !k.ustKategoriId)
  const secenek = (k) => ({ label: k.ad, value: k.id })
  const gruplar = []
  if (kokler.length) {
    gruplar.push({ label: t('kategoriler.ustKategoriler'), items: kokler.map(secenek) })
  }
  for (const kok of kokler) {
    const altlar = aktifler.filter((k) => k.ustKategoriId === kok.id).map(secenek)
    if (altlar.length) gruplar.push({ label: kok.ad, items: altlar })
  }
  // Ustu bulunamayan (veri tutarsizligi) secenekler kaybolmasin.
  const tanimsiz = aktifler.filter(
    (k) => k.ustKategoriId && !kokler.some((kok) => kok.id === k.ustKategoriId)
  )
  if (tanimsiz.length) {
    gruplar.push({ label: t('kategoriler.digerKategoriler'), items: tanimsiz.map(secenek) })
  }
  return gruplar
})

// Aktarim dogrulama + bakiye onizlemesi.
const kasaAktarKaynakBakiye = computed(() => Number(kasaStore.kasalar.find((k) => k.id === aktarForm.value.kaynakKasaId)?.bakiye) || 0)
const kasaAktarAyni = computed(() => !!aktarForm.value.kaynakKasaId && aktarForm.value.kaynakKasaId === aktarForm.value.hedefKasaId)
const kasaAktarSonrasi = computed(() => kasaAktarKaynakBakiye.value - (Number(aktarForm.value.tutar) || 0))
const tlKasaMi = (id) => tlHesapMi(kasaStore.kasalar.find((k) => k.id === id))
const tlBankaMi = (id) => tlHesapMi(bankalar.value.find((b) => b.id === id))
const kasaAktarGecerli = computed(() =>
  !!aktarForm.value.kaynakKasaId && !!aktarForm.value.hedefKasaId && !kasaAktarAyni.value
  && tlKasaMi(aktarForm.value.kaynakKasaId) && tlKasaMi(aktarForm.value.hedefKasaId)
  && Number(aktarForm.value.tutar) > 0 && Number(aktarForm.value.tutar) <= kasaAktarKaynakBakiye.value)

const bankaAktarKaynakBakiye = computed(() => Number(kasaStore.kasalar.find((k) => k.id === bankaAktarForm.value.kasaId)?.bakiye) || 0)
const bankaAktarSonrasi = computed(() => bankaAktarKaynakBakiye.value - (Number(bankaAktarForm.value.tutar) || 0))
const bankaAktarGecerli = computed(() =>
  !!bankaAktarForm.value.kasaId && !!bankaAktarForm.value.bankaId
  && tlKasaMi(bankaAktarForm.value.kasaId) && tlBankaMi(bankaAktarForm.value.bankaId)
  && Number(bankaAktarForm.value.tutar) > 0 && Number(bankaAktarForm.value.tutar) <= bankaAktarKaynakBakiye.value)

const bankadanAktarKaynakBakiye = computed(() => Number(bankalar.value.find((b) => b.id === bankadanAktarForm.value.bankaId)?.bakiye) || 0)
const bankadanAktarSonrasi = computed(() => bankadanAktarKaynakBakiye.value - (Number(bankadanAktarForm.value.tutar) || 0))
const bankadanAktarGecerli = computed(() =>
  !!bankadanAktarForm.value.bankaId && !!bankadanAktarForm.value.kasaId
  && tlBankaMi(bankadanAktarForm.value.bankaId) && tlKasaMi(bankadanAktarForm.value.kasaId)
  && Number(bankadanAktarForm.value.tutar) > 0 && Number(bankadanAktarForm.value.tutar) <= bankadanAktarKaynakBakiye.value)

onMounted(async () => {
  // Store cagrilari hata firlatabilir; bir hata diger yuklemeyi durdurmasin.
  await Promise.allSettled([
    kasaStore.getAllKasalar(),
    kategoriSecenekleriYukle('GELIR'),
    kategoriSecenekleriYukle('GIDER')
  ])
  try {
    const r = await bankaAPI.getAll({ size: 500 })
    bankalar.value = unwrapList(r)
  } catch {
    bankalar.value = []
  }
  ozetYukle()
})

const kasaSec = async (kasa) => {
  seciliKasaId.value = kasa.id
  seciliKasa.value = kasa
  hareketTurFiltre.value = null
  hareketTarihFiltre.value = null
  try {
    const r = await kasaAPI.getHareketler(kasa.id)
    kasaHareketler.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('kasa.hareketYuklenemedi'))
  }
}

const openKasaDialog = () => {
  editingKasaId.value = null
  kasaForm.value = { ad: '', bakiye: 0, paraBirimi: 'TRY' }
  showKasaDialog.value = true
}

const editKasa = (kasa) => {
  editingKasaId.value = kasa.id
  kasaForm.value = { ad: kasa.ad, bakiye: 0, paraBirimi: paraBirimiNormalize(kasa.paraBirimi) }
  showKasaDialog.value = true
}

// Kart ⋮ menusu: hareketleri gor (sec); duzenle/sil yerlesik gelir.
const kasaMenuItems = (kasa) => [
  { etiket: t('kasa.hareketleriGor'), ikon: 'pi pi-list', islem: () => kasaSec(kasa) },
  { etiket: t('posVardiya.gecmisVardiyalar'), ikon: 'pi pi-clock', islem: () => vardiyaGecmisAc(kasa) }
]

const saveKasa = async () => {
  // Cift gonderim engeli: ayni kasa kaydi iki kez olusmasin.
  if (saving.value) return
  if (!kasaForm.value.ad.trim()) {
    toastBildirim.uyari(t('kasa.kasaAdiGiriniz'))
    return
  }
  saving.value = true
  try {
    if (editingKasaId.value) {
      // Kasa guncelleme yalnizca ad kabul eder; para birimi degistirilemez.
      await kasaStore.updateKasa(editingKasaId.value, { ad: kasaForm.value.ad })
      toastBildirim.basarili(t('kasa.kasaGuncellendi'))
    } else {
      await kasaStore.addKasa({
        ...kasaForm.value,
        paraBirimi: paraBirimiNormalize(kasaForm.value.paraBirimi)
      })
      toastBildirim.basarili(t('kasa.kasaOlusturuldu'))
    }
    showKasaDialog.value = false
    ozetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('kasa.islemBasarisiz'))
  } finally {
    saving.value = false
  }
}

const confirmDel = (id) => {
  confirm.require({
    message: t('kasa.silOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await kasaStore.deleteKasa(id)
        if (seciliKasaId.value === id) {
          seciliKasaId.value = null
          seciliKasa.value = null
          kasaHareketler.value = []
        }
        toastBildirim.basarili(t('kasa.kasaSilindi'))
        ozetYukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || err?.message || t('kasa.silmeBasarisiz'))
      }
    }
  })
}

const openHareketDialog = (tur) => {
  hareketTur.value = tur
  hareketForm.value = { tutar: null, hareketTarihi: new Date(), kategoriId: null, aciklama: '' }
  showHareketDialog.value = true
  kategoriSecenekleriYukle(tur)
}

const saveHareket = async () => {
  // Cift gonderim engeli: ayni kasa hareketi iki kez yazilmasin.
  if (saving.value) return
  hareketHatalar.value = { tutar: '' }
  if (!hareketForm.value.tutar || hareketForm.value.tutar <= 0) {
    hareketHatalar.value.tutar = t('kasa.gecerliTutar')
    return
  }
  saving.value = true
  try {
    await kasaAPI.addHareket(seciliKasaId.value, {
      tur: hareketTur.value,
      tutar: hareketForm.value.tutar,
      hareketTarihi: getLocalDateString(hareketForm.value.hareketTarihi),
      kategoriId: hareketForm.value.kategoriId,
      aciklama: hareketForm.value.aciklama
    })
    const r = await kasaAPI.getHareketler(seciliKasaId.value)
    kasaHareketler.value = r.data
    await kasaStore.getAllKasalar()
    const guncel = kasaStore.kasalar.find((k) => k.id === seciliKasaId.value)
    if (guncel) seciliKasa.value = guncel
    showHareketDialog.value = false
    toastBildirim.basarili(t('kasa.hareketEklendi'))
    ozetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('kasa.islemBasarisiz'))
  } finally {
    saving.value = false
  }
}

const delHareket = (id) => {
  confirm.require({
    message: t('common.silmeOnayMesaji'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.evetSil'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await kasaAPI.deleteHareket(id)
        kasaHareketler.value = kasaHareketler.value.filter((h) => h.id !== id)
        await kasaStore.getAllKasalar()
        const guncel = kasaStore.kasalar.find((k) => k.id === seciliKasaId.value)
        if (guncel) seciliKasa.value = guncel
        toastBildirim.basarili(t('kasa.hareketSilindi'))
        ozetYukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || err?.message || t('kasa.silmeBasarisiz'))
      }
    }
  })
}

const openAktarDialog = () => {
  aktarForm.value = { kaynakKasaId: null, hedefKasaId: null, tutar: null, aciklama: '' }
  showAktarDialog.value = true
}

const openBankaAktarDialog = () => {
  bankaAktarForm.value = { kasaId: null, bankaId: null, tutar: null, aciklama: '' }
  showBankaAktarDialog.value = true
}

const openBankadanAktarDialog = () => {
  bankadanAktarForm.value = { bankaId: null, kasaId: null, tutar: null, aciklama: '' }
  showBankadanAktarDialog.value = true
}

const saveBankadanAktar = async () => {
  if (!bankadanAktarForm.value.bankaId || !bankadanAktarForm.value.kasaId) {
    toastBildirim.uyari(t('kasa.kaynakHedefSecin'))
    return
  }
  if (!tlBankaMi(bankadanAktarForm.value.bankaId) || !tlKasaMi(bankadanAktarForm.value.kasaId)) {
    toastBildirim.uyari(t('kasa.dovizliHesapDesteklenmiyor'))
    return
  }
  if (!bankadanAktarForm.value.tutar || bankadanAktarForm.value.tutar <= 0) {
    toastBildirim.uyari(t('kasa.gecerliTutarGiriniz'))
    return
  }
  if (Number(bankadanAktarForm.value.tutar) > bankadanAktarKaynakBakiye.value) {
    toastBildirim.uyari(t('kasa.yetersizBakiye'))
    return
  }
  saving.value = true
  try {
    await kasaAPI.bankadanAktar(bankadanAktarForm.value)
    showBankadanAktarDialog.value = false
    toastBildirim.basarili(t('kasa.bankadanAktarildi'))
    await hareketleriTazele()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('kasa.aktarimBasarisiz'))
  } finally {
    saving.value = false
  }
}

const saveBankaAktar = async () => {
  if (!bankaAktarForm.value.kasaId || !bankaAktarForm.value.bankaId) {
    toastBildirim.uyari(t('kasa.kaynakHedefSecin'))
    return
  }
  if (!tlKasaMi(bankaAktarForm.value.kasaId) || !tlBankaMi(bankaAktarForm.value.bankaId)) {
    toastBildirim.uyari(t('kasa.dovizliHesapDesteklenmiyor'))
    return
  }
  if (!bankaAktarForm.value.tutar || bankaAktarForm.value.tutar <= 0) {
    toastBildirim.uyari(t('kasa.gecerliTutarGiriniz'))
    return
  }
  if (Number(bankaAktarForm.value.tutar) > bankaAktarKaynakBakiye.value) {
    toastBildirim.uyari(t('kasa.yetersizBakiye'))
    return
  }
  saving.value = true
  try {
    await kasaAPI.bankayaAktar(bankaAktarForm.value)
    showBankaAktarDialog.value = false
    toastBildirim.basarili(t('kasa.bankayaAktarildi'))
    await hareketleriTazele()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('kasa.aktarimBasarisiz'))
  } finally {
    saving.value = false
  }
}

const gunSonuRef = ref(null)

const saveAktar = async () => {
  if (!aktarForm.value.kaynakKasaId || !aktarForm.value.hedefKasaId) {
    toastBildirim.uyari(t('kasa.kaynakHedefKasa'))
    return
  }
  if (kasaAktarAyni.value) {
    toastBildirim.uyari(t('kasa.kaynakHedefAyni'))
    return
  }
  if (!tlKasaMi(aktarForm.value.kaynakKasaId) || !tlKasaMi(aktarForm.value.hedefKasaId)) {
    toastBildirim.uyari(t('kasa.dovizliHesapDesteklenmiyor'))
    return
  }
  if (!aktarForm.value.tutar || aktarForm.value.tutar <= 0) {
    toastBildirim.uyari(t('kasa.gecerliTutar'))
    return
  }
  if (Number(aktarForm.value.tutar) > kasaAktarKaynakBakiye.value) {
    toastBildirim.uyari(t('kasa.yetersizBakiye'))
    return
  }
  saving.value = true
  try {
    await kasaAPI.aktar(aktarForm.value)
    showAktarDialog.value = false
    await hareketleriTazele()
    toastBildirim.basarili(t('kasa.kasaAktarildi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('kasa.aktarimBasarisiz'))
  } finally {
    saving.value = false
  }
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const res = await excelAPI.kasalar()
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', 'Kasalar.xlsx')
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toastBildirim.basarili(t('kasa.excelIndirildi'))
  } catch {
    toastBildirim.hata(t('kasa.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}
</script>

<style scoped>
.kasa-container {
  padding: 0;
  max-width: 100%;
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(170px, 100%), 1fr));
  gap: 12px;
  margin-bottom: 1rem;
}
h2 {
  color: var(--text-primary);
  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.01em;
  margin: 0;
}
/* Yükleme: kart ızgarasıyla aynı ritimde iskelet (spinner yerine). */
.kasa-iskelet {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(280px, 100%), 1fr));
  gap: var(--space-5);
  margin-bottom: var(--space-8);
}
.kasa-iskelet :deep(.skeleton-item + .skeleton-item) {
  margin-top: 0;
}
.kasa-hata {
  margin-bottom: var(--space-8);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.kasa-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(280px, 100%), 1fr));
  gap: var(--space-5);
  margin-bottom: var(--space-8);
}
.kasa-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-7);
  cursor: pointer;
  transition:
    transform var(--dur-base) var(--ease-standard),
    box-shadow var(--dur-base) var(--ease-standard),
    border-color var(--dur-base) var(--ease-standard);
  box-shadow: var(--elev-1);
}
.kasa-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--elev-2);
  border-color: var(--accent-soft-strong);
}
.kasa-card.active {
  border-color: var(--accent);
  background: var(--accent-soft);
}
.kasa-card:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.kasa-ust {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  margin-bottom: var(--space-6);
}
.kasa-ust i {
  font-size: var(--font-3xl);
  color: var(--accent-text);
}
.kasa-ust h2 {
  margin: 0;
  font-size: var(--font-xl);
}
.secili-ikon {
  margin-left: auto;
  color: var(--accent-text);
  font-size: var(--font-2xl);
}
.kasa-bakiye {
  font-size: var(--font-2xl);
  font-weight: var(--weight-bold);
  font-variant-numeric: tabular-nums;
  margin: 0 0 var(--space-6) 0;
}
.kasa-islem {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
}
.positive {
  color: var(--success-on-soft);
}
.negative {
  color: var(--danger-on-soft);
}
.bakiye-hucre {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
}
.tl-karsilik {
  font-size: var(--font-xs);
  font-weight: 400;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.doviz-alt {
  display: block;
  margin-top: 2px;
  font-size: var(--font-xs);
  font-weight: 400;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.doviz-not {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: var(--space-3) 0 0;
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--info-text);
  font-size: var(--font-xs);
  line-height: 1.45;
}
.alan-not {
  display: block;
  margin-top: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-muted);
  line-height: 1.4;
}
.hareket-bolumu {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-7);
  box-shadow: var(--elev-1);
}
.table-container {
  min-width: 0;
}
.hareket-header {
  display: flex;
  align-items: center;
  gap: var(--space-6);
  margin-bottom: var(--space-7);
  flex-wrap: wrap;
}
.form-group {
  margin-bottom: 20px;
}
.form-group label {
  display: block;
  margin-bottom: 6px;
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  font-size: var(--font-md);
}
.badge {
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.badge.gelir {
  background: var(--success-soft);
  color: var(--success-text);
}
.badge.gider {
  background: var(--danger-soft);
  color: var(--danger-text);
}
.w-full {
  width: 100% !important;
}
.gun-sonu {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.full-width {
  grid-column: 1 / -1;
}
.hareket-filtre {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
.hareket-filtre-alan {
  flex: 1 1 180px;
  min-width: 0;
}
.hareket-toplam {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.transfer-etki {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4) var(--space-5);
  margin-bottom: var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.etki-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.alan-hata {
  display: block;
  margin-top: var(--space-2);
  color: var(--danger-text, var(--red-500));
  font-size: var(--font-xs);
}

/* Mobil: hareket filtreleri alt alta, kart aksiyonlari sola. */
@media (max-width: 640px) {
  .hareket-filtre {
    flex-direction: column;
    align-items: stretch;
  }
  .hareket-filtre-alan {
    flex: 1 1 100%;
  }
  .kasa-islem {
    justify-content: flex-start;
  }
}
</style>
