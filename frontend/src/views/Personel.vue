<template>
  <div class="personel-sayfasi">
    <PageHeader
      :title="t('personel.title')"
      :subtitle="t('personel.aciklama')"
      icon="pi pi-users"
    >
      <template #actions>
        <Button
          v-if="authStore.isAdmin"
          :label="t('personel.yeniPersonel')"
          icon="pi pi-plus"
          @click="personelDialogAc()"
        />
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          class="p-button-text p-button-sm"
          :loading="yukleniyor"
          @click="yukle"
        />
        <IlkZiyaretIpuclari
          anahtar="personel"
          :baslik="t('personel.ipucuBaslik')"
          :metin="t('personel.ipucuMetin')"
        />
      </template>
    </PageHeader>

    <div class="kpi-satiri">
      <KpiKart
        :baslik="t('personel.kpiToplam')"
        :deger="ozet.toplam"
        ikon="pi pi-users"
        renk="var(--blue-500)"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('personel.kpiAktif')"
        :deger="ozet.aktif"
        ikon="pi pi-check-circle"
        renk="var(--emerald-500)"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('personel.kpiPasif')"
        :deger="ozet.pasif"
        ikon="pi pi-user-minus"
        renk="var(--slate-500)"
        :para-birimi="false"
      />
      <KpiKart
        :baslik="t('personel.kpiBekleyenIzin')"
        :deger="ozet.bekleyenIzin"
        ikon="pi pi-calendar-clock"
        renk="var(--amber-500)"
        :para-birimi="false"
      />
    </div>

    <TabView v-model:active-index="aktifTab">
      <TabPanel :header="t('personel.personelListesi')">
        <div class="personel-arac">
          <span class="arac-arama">
            <i class="pi pi-search" />
            <InputText
              v-model="filtre.q"
              :placeholder="t('personel.aramaPlaceholder')"
              class="arama-input"
              @input="aramaGirdi"
            />
          </span>
          <Dropdown
            v-model="filtre.departman"
            :options="departmanlar"
            :placeholder="t('personel.departman')"
            show-clear
            class="arac-secim"
            @change="filtreDegisti"
          />
          <Dropdown
            v-model="filtre.rol"
            :options="rolSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('personel.rol')"
            show-clear
            class="arac-secim"
            @change="filtreDegisti"
          />
          <Dropdown
            v-model="filtre.durum"
            :options="durumSecenekleri"
            option-label="label"
            option-value="value"
            class="arac-secim"
            @change="filtreDegisti"
          />
          <span class="arac-bosluk" />
          <Button
            :label="t('personel.excelIndir')"
            icon="pi pi-file-excel"
            outlined
            size="small"
            :loading="excelYukleniyor"
            @click="excelIndir"
          />
        </div>

        <div
          class="personel-masa"
          :aria-busy="yukleniyor"
        >
          <AppDataTable
            :value="personeller"
            lazy
            :total-records="toplam"
            :rows="sayfaBoyutu"
            striped-rows
            :loading="yukleniyor"
            :empty-message="filtreVar ? t('personel.filtreBos') : t('personel.empty')"
            gorunum-anahtari="personel-personel"
            @page="sayfaDegisti"
            @sort="siralaDegisti"
          >
            <Column
              field="ad"
              :header="t('personel.ad')"
              sortable
            />
            <Column
              field="soyad"
              :header="t('personel.soyad')"
              sortable
            />
            <Column
              field="departman"
              :header="t('personel.departman')"
            />
            <Column
              field="pozisyon"
              :header="t('personel.pozisyon')"
            />
            <Column
              field="rol"
              :header="t('personel.rol')"
              style="width: 110px"
            >
              <template #body="s">
                <span
                  v-if="s.data.rol"
                  class="rol-badge"
                >{{ rolEtiket(s.data.rol) }}</span>
                <span v-else>-</span>
              </template>
            </Column>
            <Column
              field="telefon"
              :header="t('personel.telefon')"
            />
            <Column
              field="email"
              :header="t('personel.eposta')"
            />
            <Column
              field="aktif"
              :header="t('common.status')"
            >
              <template #body="{ data }">
                <Tag
                  :value="data.aktif ? t('personel.aktif') : t('personel.pasif')"
                  :severity="data.aktif ? 'success' : 'danger'"
                />
              </template>
            </Column>
            <Column
              :header="t('personel.islem')"
              style="width: 72px"
            >
              <template #body="{ data }">
                <SatirEylemleri
                  :gorunur="{ duzenle: false, cogalt: false, sil: false }"
                  :items="personelAksiyonlari(data)"
                  :baslik="`${data.ad} ${data.soyad}`"
                />
              </template>
            </Column>
            <template #empty>
              <EmptyState
                v-if="!yukleniyor && personeller.length === 0"
                :message="filtreVar ? t('personel.filtreBos') : t('personel.empty')"
                :sub-message="filtreVar ? '' : t('personel.emptyHint')"
                icon="pi pi-users"
                :action-label="filtreVar || !authStore.isAdmin ? '' : t('personel.yeniPersonel')"
                action-icon="pi pi-plus"
                @action="personelDialogAc()"
              />
            </template>
          </AppDataTable>
        </div>

        <!-- Mobil kart görünümü -->
        <div
          class="personel-mobil"
          :aria-busy="yukleniyor"
        >
          <span
            class="sr-only"
            role="status"
            aria-live="polite"
          >{{ t('personel.sonucSayisi', { sayi: toplam }) }}</span>
          <div
            v-if="yukleniyor && !personeller.length"
            class="personel-skeleton"
            role="status"
            :aria-label="t('common.loading')"
          >
            <SkeletonLoader
              :count="4"
              height="104px"
            />
          </div>
          <EmptyState
            v-else-if="!personeller.length"
            :message="filtreVar ? t('personel.filtreBos') : t('personel.empty')"
            icon="pi pi-users"
          />
          <article
            v-for="p in personeller"
            :key="p.id"
            class="personel-mobil-kart"
          >
            <div class="pmk-ust">
              <button
                type="button"
                class="pmk-ad"
                :title="t('personel.detay')"
                @click="detayAc(p)"
              >
                <i class="pi pi-user" />
                <span>{{ p.ad }} {{ p.soyad }}</span>
              </button>
              <SatirEylemleri
                :gorunur="{ duzenle: false, cogalt: false, sil: false }"
                :items="personelAksiyonlari(p)"
                :baslik="`${p.ad} ${p.soyad}`"
              />
            </div>
            <div class="pmk-satir">
              <Tag
                :value="p.aktif ? t('personel.aktif') : t('personel.pasif')"
                :severity="p.aktif ? 'success' : 'danger'"
              />
              <span
                v-if="p.rol"
                class="rol-badge"
              >{{ rolEtiket(p.rol) }}</span>
              <span
                v-if="p.departman"
                class="pmk-alt"
              >{{ p.departman }}</span>
            </div>
            <div
              v-if="p.pozisyon"
              class="pmk-satir pmk-alt"
            >
              {{ p.pozisyon }}
            </div>
            <div class="pmk-satir pmk-iletisim">
              <span v-if="p.telefon"><i class="pi pi-phone" /> {{ p.telefon }}</span>
              <span v-if="p.email"><i class="pi pi-envelope" /> {{ p.email }}</span>
            </div>
          </article>
        </div>
      </TabPanel>

      <TabPanel :header="t('personel.izinTalepleri')">
        <div class="personel-arac">
          <span class="arac-bosluk" />
          <Button
            :label="t('personel.izinlereGit')"
            icon="pi pi-arrow-right"
            icon-pos="right"
            outlined
            size="small"
            @click="router.push('/izinler')"
          />
        </div>
        <AppDataTable
          :value="tumIzinler"
          striped-rows
          :paginator="false"
        >
          <Column
            field="personelAdi"
            :header="t('personel.personel')"
          />
          <Column
            field="izinTuru"
            :header="t('personel.izinTuru')"
          >
            <template #body="{ data }">
              {{ izinTuruEtiket(data.izinTuru) }}
            </template>
          </Column>
          <Column
            field="baslangic"
            :header="t('personel.baslangic')"
          />
          <Column
            field="bitis"
            :header="t('personel.bitis')"
          />
          <Column
            field="gunSayisi"
            :header="t('personel.gun')"
          />
          <Column
            field="durum"
            :header="t('common.status')"
          >
            <template #body="{ data }">
              <Tag
                :value="durumEtiket(data.durum)"
                :severity="data.durum === 'ONAYLANDI' ? 'success' : data.durum === 'REDDEDILDI' ? 'danger' : 'warn'"
              />
            </template>
          </Column>
        </AppDataTable>
      </TabPanel>
    </TabView>

    <PersonelDetayDrawer
      v-model:visible="detayDrawer"
      :detay="detay"
      :yukleniyor="detayYukleniyor"
      :duzenlenebilir="authStore.isAdmin"
      @duzenle="drawerDuzenle"
      @izin-ekle="drawerIzinEkle"
    />

    <AppDialog
      v-model:visible="personelDialog"
      :header="duzenleme ? t('personel.personelDuzenle') : t('personel.yeniPersonel')"
      modal
      size="md"
    >
      <div class="form-grid">
        <div class="field-row">
          <div class="field">
            <label for="personel-ad">{{ t('personel.adZorunlu') }}</label><InputText
              id="personel-ad"
              v-model="personelForm.ad"
              class="w-full"
              required
              aria-required="true"
              maxlength="50"
            />
          </div>
          <div class="field">
            <label for="personel-soyad">{{ t('personel.soyadZorunlu') }}</label><InputText
              id="personel-soyad"
              v-model="personelForm.soyad"
              class="w-full"
              required
              aria-required="true"
              maxlength="50"
            />
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label for="personel-tc">{{ t('personel.tcKimlik') }}</label><InputText
              id="personel-tc"
              v-model="personelForm.tcKimlik"
              class="w-full"
              inputmode="numeric"
              maxlength="11"
            />
            <span
              v-if="(personelForm.tcKimlik || '').replace(/\D/g, '').length === 11"
              class="tc-dogrulama"
              :class="tcGecerli ? 'tc-dogrulama--gecerli' : 'tc-dogrulama--gecersiz'"
            >
              {{ tcGecerli ? t('personel.gecerliTC') : t('personel.gecersizTC') }}
            </span>
          </div>
          <div class="field">
            <label>{{ t('personel.dogumTarihi') }}</label><DatePicker
              v-model="personelForm.dogumTarihi"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('personel.departman') }}</label><InputText
              v-model="personelForm.departman"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('personel.pozisyon') }}</label><InputText
              v-model="personelForm.pozisyon"
              class="w-full"
            />
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('personel.rol') }}</label>
            <Dropdown
              v-model="personelForm.rol"
              :options="rolSecenekleri"
              option-label="label"
              option-value="value"
              show-clear
              class="w-full"
            />
          </div>
          <div
            v-if="authStore.isAdmin"
            class="field"
          >
            <label>{{ t('personel.kullaniciHesabi') }}</label>
            <Dropdown
              v-model="personelForm.kullaniciId"
              :options="kullanicilar"
              option-label="displayName"
              option-value="id"
              show-clear
              filter
              :placeholder="t('personel.kullaniciOpsiyonel')"
              class="w-full"
            />
          </div>
        </div>
        <div class="field-row">
          <div
            v-if="canSalary"
            class="field"
          >
            <label>{{ t('personel.maas') }}</label><InputNumber
              v-model="personelForm.maas"
              mode="currency"
              currency="TRY"
              :min="0"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('personel.iseGiris') }}</label><DatePicker
              v-model="personelForm.iseGirisTarihi"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('personel.cikisTarihi') }}</label><DatePicker
              v-model="personelForm.cikisTarihi"
              date-format="dd.mm.yy"
              show-button-bar
              class="w-full"
            />
          </div>
        </div>
        <div
          class="sgk-bolum"
          role="group"
          :aria-label="t('personel.bolumResmi')"
        >
          <h4 class="sgk-bolum-baslik">
            <i
              class="pi pi-id-card"
              aria-hidden="true"
            />
            {{ t('personel.bolumResmi') }}
          </h4>
          <div class="field-row">
            <div class="field">
              <label for="personel-sigorta-no">{{ t('personel.sigortaNo') }}</label><InputText
                id="personel-sigorta-no"
                v-model="personelForm.sigortaNo"
                class="w-full"
                maxlength="30"
              />
            </div>
            <div class="field">
              <label for="personel-meslek-kodu">{{ t('personel.meslekKodu') }}</label><InputText
                id="personel-meslek-kodu"
                v-model="personelForm.meslekKodu"
                class="w-full"
                maxlength="20"
                :placeholder="t('personel.meslekKoduIpucu')"
              />
            </div>
          </div>
          <div class="field-row">
            <div class="field">
              <label for="personel-calisma-turu">{{ t('personel.calismaTuru') }}</label>
              <AppSelect
                id="personel-calisma-turu"
                v-model="personelForm.calismaTuru"
                :options="calismaTuruSecenekleri"
                :placeholder="t('personel.calismaTuru')"
                :aria-label="t('personel.calismaTuru')"
                show-clear
                class="w-full"
              />
            </div>
            <div class="field">
              <label for="personel-uyruk">{{ t('personel.uyruk') }}</label><InputText
                id="personel-uyruk"
                v-model="personelForm.uyruk"
                class="w-full"
                maxlength="30"
                :placeholder="t('personel.uyrukIpucu')"
              />
            </div>
          </div>
          <div class="field-row">
            <div class="field">
              <label for="personel-cikis-kodu">{{ t('personel.cikisKodu') }}</label><InputText
                id="personel-cikis-kodu"
                v-model="personelForm.cikisKodu"
                class="w-full"
                maxlength="10"
                :placeholder="t('personel.cikisKoduIpucu')"
              />
            </div>
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('personel.telefon') }}</label><InputText
              v-model="personelForm.telefon"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('personel.eposta') }}</label><InputText
              v-model="personelForm.email"
              class="w-full"
            />
          </div>
        </div>
        <div class="field">
          <label>{{ t('personel.adres') }}</label><Textarea
            v-model="personelForm.adres"
            rows="2"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('personel.aktif') }}</label><InputSwitch v-model="personelForm.aktif" />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="personelDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          @click="personelKaydet"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="izinDialog"
      :header="t('personel.izinEkle')"
      modal
      size="xs"
    >
      <div class="form-grid">
        <div class="field">
          <label for="izin-personel">{{ t('personel.personel') }}</label><InputText
            id="izin-personel"
            :value="izinPersonelAdi"
            disabled
            class="w-full"
          />
        </div>
        <div class="field">
          <span
            id="izin-turu-etiket"
            class="field-etiket"
          >{{ t('personel.izinTuruZorunlu') }}</span>
          <Dropdown
            v-model="izinForm.izinTuru"
            aria-labelledby="izin-turu-etiket"
            :options="izinTuruSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('common.select')"
            class="w-full"
          />
        </div>

        <!-- Yillik izin secilince bakiyeyi formun icinde tut: kullanici
             talebi yazmadan once kalan gunu gorur. Sunucu yine otoriter. -->
        <div
          v-if="yillikIzin && izinPersonelId"
          class="izin-bakiye"
          aria-live="polite"
        >
          <p
            v-if="izinHakYukleniyor"
            class="izin-bakiye-durum"
          >
            <i
              class="pi pi-spin pi-spinner"
              aria-hidden="true"
            />
            <span>{{ t('common.loading') }}</span>
          </p>
          <template v-else-if="izinHak">
            <div class="izin-bakiye-ust">
              <span class="izin-bakiye-kalan">
                <i
                  class="pi pi-calendar-clock"
                  aria-hidden="true"
                />
                {{ t('izinler.kalanYillikIzin', { gun: bakiyeDeger.kalan }) }}
              </span>
              <Button
                :label="t('izinler.izinHakkiDuzenle')"
                icon="pi pi-pencil"
                size="small"
                text
                class="izin-bakiye-duzenle"
                @click="hakDialogAc"
              />
            </div>
            <p class="izin-bakiye-detay">
              {{ bakiyeDeger.detay }}
            </p>
            <p
              v-if="bakiyeYetersiz"
              class="izin-bakiye-uyari"
            >
              <i
                class="pi pi-exclamation-triangle"
                aria-hidden="true"
              />
              {{ t('izinler.yetersizBakiye', { kalan: bakiyeDeger.kalan, talep: bakiyeDeger.talep }) }}
            </p>
          </template>
          <p
            v-else-if="izinHakHatasi"
            class="izin-bakiye-durum izin-bakiye-hata"
          >
            <i
              class="pi pi-exclamation-circle"
              aria-hidden="true"
            />
            <span>{{ t('izinler.izinBakiyeAlinamadi') }}</span>
            <Button
              :label="t('common.retry')"
              size="small"
              text
              class="izin-bakiye-duzenle"
              @click="izinHakYukle"
            />
          </p>
        </div>

        <div class="field-row">
          <div class="field">
            <label for="izin-baslangic">{{ t('personel.baslangic') }}</label><DatePicker
              v-model="izinForm.baslangic"
              input-id="izin-baslangic"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
          <div class="field">
            <label for="izin-bitis">{{ t('personel.bitis') }}</label><DatePicker
              v-model="izinForm.bitis"
              input-id="izin-bitis"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
        </div>
        <div class="field">
          <label for="izin-aciklama">{{ t('common.description') }}</label><Textarea
            id="izin-aciklama"
            v-model="izinForm.aciklama"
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
          @click="izinDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          @click="izinKaydet"
        />
      </template>
    </AppDialog>

    <!-- Yillik izin hak edisi / devir duzenleme (yil bazli upsert). -->
    <AppDialog
      v-model:visible="hakDialog"
      :header="t('izinler.izinHakkiDuzenle')"
      modal
      size="xs"
    >
      <div class="form-grid">
        <p class="izin-hak-baglam">
          {{ izinPersonelAdi }} · {{ hakForm.yil }}
        </p>
        <div class="field-row">
          <div class="field">
            <label for="izin-hak-gun">{{ t('izinler.hakGun') }}</label><InputNumber
              v-model="hakForm.hakGun"
              input-id="izin-hak-gun"
              :min="0"
              :max="365"
              :min-fraction-digits="0"
              :max-fraction-digits="1"
              :use-grouping="false"
              class="w-full"
            />
          </div>
          <div class="field">
            <label for="izin-devir-gun">{{ t('izinler.devirGun') }}</label><InputNumber
              v-model="hakForm.devirGun"
              input-id="izin-devir-gun"
              :min="0"
              :max="365"
              :min-fraction-digits="0"
              :max-fraction-digits="1"
              :use-grouping="false"
              class="w-full"
            />
          </div>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="hakDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="hakKaydediliyor"
          @click="hakKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { useConfirm } from 'primevue/useconfirm'
import { useFormKorumasi } from '../composables/useFormKorumasi.js'
import { personelAPI, personelIzinAPI, excelAPI, kullaniciAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import AppDialog from '../components/AppDialog.vue'
import IlkZiyaretIpuclari from '../components/IlkZiyaretIpuclari.vue'
import PageHeader from '../components/PageHeader.vue'
import KpiKart from '../components/KpiKart.vue'
import SatirEylemleri from '../components/SatirEylemleri.vue'
import PersonelDetayDrawer from '../components/PersonelDetayDrawer.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import AppSelect from '../components/form/AppSelect.vue'
import { useI18n } from 'vue-i18n'
import { getLocalDateString } from '../utils/format.js'
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const authStore = useAuthStore()
const router = useRouter()
const { t } = useI18n()

const SAYFA_ANAHTAR = 'raspel_personel_rows'
const TAB_ANAHTAR = 'raspel_personel_tab'

const aktifTab = ref(Number(localStorage.getItem(TAB_ANAHTAR)) || 0)
watch(aktifTab, (v) => localStorage.setItem(TAB_ANAHTAR, String(v)))

const personeller = ref([])
const tumIzinler = ref([])
const yukleniyor = ref(false)
const kaydediliyor = ref(false)
const excelYukleniyor = ref(false)
const personelDialog = ref(false)
const izinDialog = ref(false)
const duzenleme = ref(false)
const izinPersonelId = ref(null)
const izinPersonelAdi = ref('')
const personelForm = ref(defaultForm())
const kullanicilar = ref([])
const ozet = ref({ toplam: 0, aktif: 0, pasif: 0, bekleyenIzin: 0 })
const detayDrawer = ref(false)
const detay = ref(null)
const detayYukleniyor = ref(false)

const canSalary = computed(() => ['ADMIN', 'MUHASEBE'].includes(authStore?.kullanici?.role))

const toplam = ref(0)
const sayfa = ref(0)
const sayfaBoyutu = ref(Number(localStorage.getItem(SAYFA_ANAHTAR)) || 25)
const sirala = ref('ad,asc')
const departmanlar = ref([])
const filtre = ref({ q: '', departman: null, rol: null, durum: 'TUMU' })
let aramaZamanlayici = null

const filtreVar = computed(
  () => !!filtre.value.q?.trim() || !!filtre.value.departman || !!filtre.value.rol || filtre.value.durum !== 'TUMU'
)

const durumSecenekleri = computed(() => [
  { label: t('personel.filtreDurumTumu'), value: 'TUMU' },
  { label: t('personel.aktif'), value: 'AKTIF' },
  { label: t('personel.pasif'), value: 'PASIF' }
])
const rolSecenekleri = computed(() => [
  { label: t('personel.rolSofor'), value: 'SOFOR' },
  { label: t('personel.rolDepocu'), value: 'DEPOCU' },
  { label: t('personel.rolDiger'), value: 'DIGER' }
])
const rolEtiket = (rol) => ({ SOFOR: t('personel.rolSofor'), DEPOCU: t('personel.rolDepocu'), DIGER: t('personel.rolDiger') }[rol] || rol)
const { temizle: formTemizle } = useFormKorumasi(personelForm)
const izinForm = ref({ izinTuru: '', baslangic: null, bitis: null, aciklama: '' })

// --- Yillik izin bakiyesi (hak + devir - onaylanan) ---
// Form yalnizca tarih tutar; bakiye sunucudan okunur ve tur/personel/yil
// degisiminde tazelenir. Islem sirasinda gelen eski yanitlar yok sayilir.
const izinHak = ref(null)
const izinHakYukleniyor = ref(false)
const izinHakHatasi = ref(false)
const hakDialog = ref(false)
const hakKaydediliyor = ref(false)
const hakForm = ref({ yil: new Date().getFullYear(), hakGun: 0, devirGun: 0 })
let izinHakIstekNo = 0

const tarihNesnesi = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  return isNaN(d.getTime()) ? null : d
}

// Backend "YILLIK" ve istemci "YILLIK_IZIN" kodlarini birlikte kabul et.
const yillikIzin = computed(() =>
  ['YILLIK', 'YILLIK_IZIN'].includes((izinForm.value.izinTuru || '').trim().toUpperCase())
)

// Bakiye yili: izin baslangicinin yili; bos ise icinde bulunulan yil.
const izinYili = computed(() => tarihNesnesi(izinForm.value.baslangic)?.getFullYear() ?? new Date().getFullYear())

// Baslangic ve bitis dahil gun sayisi (backend gunHesapla ile ayni kural).
const talepGunSayisi = computed(() => {
  const bas = tarihNesnesi(izinForm.value.baslangic)
  const bit = tarihNesnesi(izinForm.value.bitis)
  if (!bas || !bit || bit < bas) return 0
  const gun = (d) => Date.UTC(d.getFullYear(), d.getMonth(), d.getDate())
  return Math.round((gun(bit) - gun(bas)) / 86400000) + 1
})

// Gosterim: 14.5 -> "14.5"; dil ne olursa olsun gun degeri sade kalir.
const gunMetni = (deger) => {
  const n = Number(deger)
  return Number.isFinite(n) ? String(n) : '0'
}

const bakiyeDeger = computed(() => {
  const h = izinHak.value || {}
  const kalan = gunMetni(h.kalanGun)
  const bekleyenGun = Number(h.bekleyenGun) || 0
  const detay = t('izinler.izinBakiyeDetay', {
    hak: gunMetni(h.hakGun),
    devir: gunMetni(h.devirGun),
    kullanilan: gunMetni(h.kullanilanGun)
  })
  return {
    kalan,
    talep: gunMetni(talepGunSayisi.value),
    // Bekleyen talep varsa tek satirda eklenir; yoksa bos dize.
    detay: bekleyenGun > 0 ? `${detay} · ${t('izinler.bekleyenGun', { gun: gunMetni(bekleyenGun) })}` : detay
  }
})

// Uyari bilgilendirir, gonderimi engellemez: sunucu son sozu soyler.
const bakiyeYetersiz = computed(
  () =>
    !!izinHak.value &&
    yillikIzin.value &&
    talepGunSayisi.value > 0 &&
    Number(izinHak.value.kalanGun) < talepGunSayisi.value
)

const tcGecerli = computed(() => {
  const val = (personelForm.value.tcKimlik || '').replace(/\D/g, '')
  if (val.length !== 11 || val[0] === '0') return false
  const d = val.split('').map(Number)
  const tek = d[0] + d[2] + d[4] + d[6] + d[8]
  const cift = d[1] + d[3] + d[5] + d[7]
  if (((tek * 7 - cift) % 10 + 10) % 10 !== d[9]) return false
  if (d.slice(0, 10).reduce((s, x) => s + x, 0) % 10 !== d[10]) return false
  return true
})

const TELEFON_DESENI = /^[0-9+()\s-]{7,20}$/
const EMAIL_DESENI = /^[^@\s]+@[^@\s]+\.[^@\s]+$/

const izinTurleri = [
  'YILLIK_IZIN',
  'HASTA_IZNI',
  'MAZERET_IZNI',
  'DOGUM_IZNI',
  'BABALIK_IZNI',
  'EVLILIK_IZNI',
  'UCRETSIZ_IZIN'
]

// Ham enum kodlari yerine yerellestirilmis etiketler.
const izinTuruEtiket = (kod) => ({
  YILLIK_IZIN: t('personel.izinYillik'),
  HASTA_IZNI: t('personel.izinHasta'),
  MAZERET_IZNI: t('personel.izinMazeret'),
  DOGUM_IZNI: t('personel.izinDogum'),
  BABALIK_IZNI: t('personel.izinBabalik'),
  EVLILIK_IZNI: t('personel.izinEvlilik'),
  UCRETSIZ_IZIN: t('personel.izinUcretsiz')
}[kod] || kod)

const durumEtiket = (durum) => ({
  BEKLEMEDE: t('personel.durumBeklemede'),
  ONAYLANDI: t('personel.durumOnaylandi'),
  REDDEDILDI: t('personel.durumReddedildi')
}[durum] || durum)

const izinTuruSecenekleri = computed(() => izinTurleri.map((k) => ({ label: izinTuruEtiket(k), value: k })))

const calismaTuruSecenekleri = computed(() => [
  { value: 'TAM_ZAMANLI', label: t('personel.calismaTuruTAM_ZAMANLI') },
  { value: 'KISMI_ZAMANLI', label: t('personel.calismaTuruKISMI_ZAMANLI') },
  { value: 'BELIRLI_SUREDLI', label: t('personel.calismaTuruBELIRLI_SUREDLI') },
  { value: 'BELIRSIZ_SUREDLI', label: t('personel.calismaTuruBELIRSIZ_SUREDLI') },
  { value: 'DENEME_SUREDLI', label: t('personel.calismaTuruDENEME_SUREDLI') }
])

function defaultForm() {
  return {
    ad: '',
    soyad: '',
    tcKimlik: '',
    dogumTarihi: null,
    iseGirisTarihi: new Date(),
    cikisTarihi: null,
    departman: '',
    pozisyon: '',
    rol: '',
    kullaniciId: null,
    sigortaNo: '',
    meslekKodu: '',
    calismaTuru: null,
    cikisKodu: '',
    uyruk: '',
    maas: null,
    telefon: '',
    email: '',
    adres: '',
    aktif: true
  }
}

const ozetYukle = async () => {
  try {
    const r = await personelAPI.ozet()
    ozet.value = { ...ozet.value, ...(r.data || {}) }
  } catch {
    /* özet alınamazsa KPI sıfır kalır */
  }
}

const filtreParams = () => {
  const p = { page: sayfa.value, size: sayfaBoyutu.value, sort: sirala.value }
  if (filtre.value.q?.trim()) p.q = filtre.value.q.trim()
  if (filtre.value.departman) p.departman = filtre.value.departman
  if (filtre.value.rol) p.rol = filtre.value.rol
  if (filtre.value.durum !== 'TUMU') p.durum = filtre.value.durum
  return p
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const r = await personelAPI.filtreli(filtreParams())
    personeller.value = unwrapList(r)
    toplam.value = r.data?.totalElements ?? personeller.value.length
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('personel.hataYukleme'))
  }
  yukleniyor.value = false
}

const izinleriYukle = async () => {
  try {
    const r = await personelIzinAPI.getAll({ size: 500 })
    tumIzinler.value = unwrapList(r)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('personel.hataYukleme'))
  }
}

const kullanicilariYukle = async () => {
  try {
    const r = await kullaniciAPI.getAll({ size: 500 })
    kullanicilar.value = unwrapList(r)
  } catch {
    kullanicilar.value = []
  }
}

const departmanlariYukle = async () => {
  try {
    const r = await personelAPI.departmanlar()
    departmanlar.value = Array.isArray(r.data) ? r.data : []
  } catch {
    departmanlar.value = []
  }
}

onMounted(async () => {
  await Promise.all([izinleriYukle(), kullanicilariYukle(), departmanlariYukle()])
  await yukle()
  ozetYukle()
})

const filtreDegisti = () => {
  sayfa.value = 0
  yukle()
}

const aramaGirdi = () => {
  clearTimeout(aramaZamanlayici)
  aramaZamanlayici = setTimeout(filtreDegisti, 300)
}

const sayfaDegisti = (e) => {
  sayfa.value = e.page
  sayfaBoyutu.value = e.rows
  localStorage.setItem(SAYFA_ANAHTAR, String(e.rows))
  yukle()
}

const siralaDegisti = (e) => {
  sirala.value = `${e.sortField},${e.sortOrder === 1 ? 'asc' : 'desc'}`
  sayfa.value = 0
  yukle()
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const params = filtreParams()
    delete params.page
    delete params.size
    delete params.sort
    const res = await excelAPI.personel(params)
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `Personel-${new Date().toISOString().slice(0, 10)}.xlsx`)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toastBildirim.basarili(t('personel.excelIndirildi'))
  } catch {
    toastBildirim.hata(t('personel.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}

const personelDialogAc = (data) => {
  duzenleme.value = !!data
  personelForm.value = data
    ? {
        ...data,
        sigortaNo: data.sigortaNo || '',
        meslekKodu: data.meslekKodu || '',
        calismaTuru: data.calismaTuru || null,
        cikisKodu: data.cikisKodu || '',
        uyruk: data.uyruk || '',
        dogumTarihi: data.dogumTarihi ? new Date(data.dogumTarihi) : null,
        iseGirisTarihi: data.iseGirisTarihi ? new Date(data.iseGirisTarihi) : new Date(),
        cikisTarihi: data.cikisTarihi ? new Date(data.cikisTarihi) : null
      }
    : defaultForm()
  formTemizle()
  personelDialog.value = true
}

const dogrula = () => {
  if (!(personelForm.value.ad || '').trim()) {
    toastBildirim.uyari(t('personel.adZorunluUyari'))
    return false
  }
  if (!(personelForm.value.soyad || '').trim()) {
    toastBildirim.uyari(t('personel.soyadZorunluUyari'))
    return false
  }
  const tc = (personelForm.value.tcKimlik || '').replace(/\D/g, '')
  if (tc && !tcGecerli.value) {
    toastBildirim.uyari(t('personel.tcGecersizUyari'))
    return false
  }
  const telefon = (personelForm.value.telefon || '').trim()
  if (telefon && !TELEFON_DESENI.test(telefon)) {
    toastBildirim.uyari(t('personel.telefonGecersiz'))
    return false
  }
  const email = (personelForm.value.email || '').trim()
  if (email && !EMAIL_DESENI.test(email)) {
    toastBildirim.uyari(t('personel.emailGecersiz'))
    return false
  }
  if (personelForm.value.maas !== null && personelForm.value.maas !== undefined && Number(personelForm.value.maas) < 0) {
    toastBildirim.uyari(t('personel.maasNegatifOlamaz'))
    return false
  }
  const giris = personelForm.value.iseGirisTarihi
  const cikis = personelForm.value.cikisTarihi
  if (giris && cikis && new Date(cikis) < new Date(giris)) {
    toastBildirim.uyari(t('personel.cikisGiristenOnce'))
    return false
  }
  return true
}

const personelKaydet = async () => {
  if (!dogrula()) return
  kaydediliyor.value = true
  try {
    const p = {
      ...personelForm.value,
      ad: personelForm.value.ad.trim(),
      soyad: personelForm.value.soyad.trim(),
      dogumTarihi: getLocalDateString(personelForm.value.dogumTarihi),
      iseGirisTarihi: getLocalDateString(personelForm.value.iseGirisTarihi),
      cikisTarihi: getLocalDateString(personelForm.value.cikisTarihi)
    }
    if (duzenleme.value) await personelAPI.update(personelForm.value.id, p)
    else await personelAPI.create(p)
    formTemizle()
    personelDialog.value = false
    await yukle()
    await departmanlariYukle()
    ozetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('personel.hataKaydet'))
  }
  kaydediliyor.value = false
}

const personelAksiyonlari = (d) => {
  const items = [{ etiket: t('personel.detay'), ikon: 'pi pi-search', islem: () => detayAc(d) }]
  if (authStore.isAdmin) {
    items.push({ etiket: t('common.edit'), ikon: 'pi pi-pencil', islem: () => personelDialogAc(d) })
  }
  items.push({ etiket: t('personel.izinEkle'), ikon: 'pi pi-calendar-plus', islem: () => izinDialogAc(d) })
  if (authStore.isAdmin) {
    items.push({ etiket: t('common.delete'), ikon: 'pi pi-trash', sinif: 'eylem-sil', islem: () => personelSil(d) })
  }
  return items
}

const detayAc = async (d) => {
  detay.value = null
  detayDrawer.value = true
  detayYukleniyor.value = true
  try {
    const r = await personelAPI.detay(d.id)
    detay.value = r.data || null
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('personel.detayYuklenemedi'))
  } finally {
    detayYukleniyor.value = false
  }
}

const drawerDuzenle = (p) => {
  detayDrawer.value = false
  personelDialogAc(p)
}

const drawerIzinEkle = (p) => {
  detayDrawer.value = false
  izinDialogAc(p)
}

const personelSil = (data) => {
  confirm.require({
    message: t('common.confirmDelete'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await personelAPI.delete(data.id)
        await yukle()
        await departmanlariYukle()
        ozetYukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || err?.message || t('personel.hataSil'))
      }
    },
    reject: () => {}
  })
}

const izinDialogAc = (data) => {
  izinPersonelId.value = data.id
  izinPersonelAdi.value = `${data.ad} ${data.soyad}`
  izinForm.value = { izinTuru: '', baslangic: new Date(), bitis: new Date(), aciklama: '' }
  izinHak.value = null
  izinHakHatasi.value = false
  izinDialog.value = true
}

const izinHakYukle = async () => {
  if (!izinPersonelId.value || !yillikIzin.value) {
    izinHakIstekNo++
    izinHak.value = null
    izinHakYukleniyor.value = false
    izinHakHatasi.value = false
    return
  }
  const istekNo = ++izinHakIstekNo
  izinHakYukleniyor.value = true
  izinHakHatasi.value = false
  try {
    const r = await personelIzinAPI.hakOzet(izinPersonelId.value, izinYili.value)
    if (istekNo !== izinHakIstekNo) return
    izinHak.value = r?.data || null
  } catch {
    if (istekNo !== izinHakIstekNo) return
    izinHak.value = null
    izinHakHatasi.value = true
  } finally {
    if (istekNo === izinHakIstekNo) izinHakYukleniyor.value = false
  }
}

const hakDialogAc = () => {
  if (!izinHak.value) return
  hakForm.value = {
    yil: izinHak.value.yil || izinYili.value,
    hakGun: Number(izinHak.value.hakGun ?? 0),
    devirGun: Number(izinHak.value.devirGun ?? 0)
  }
  hakDialog.value = true
}

const hakKaydet = async () => {
  if (!izinPersonelId.value) return
  hakKaydediliyor.value = true
  try {
    const r = await personelIzinAPI.hakGuncelle(izinPersonelId.value, {
      yil: hakForm.value.yil,
      hakGun: Number(hakForm.value.hakGun ?? 0),
      devirGun: Number(hakForm.value.devirGun ?? 0),
      aciklama: izinHak.value?.aciklama ?? null
    })
    izinHak.value = r?.data || izinHak.value
    hakDialog.value = false
    toastBildirim.basarili(t('izinler.izinHakkiKaydedildi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('izinler.izinHakkiKaydedilemedi'))
  } finally {
    hakKaydediliyor.value = false
  }
}

// Personel / tur / yil degisiminde bakiye tazelenir; dialog kapaliyken istek atilmaz.
watch([izinPersonelId, () => izinForm.value.izinTuru, izinYili, izinDialog], () => {
  if (izinDialog.value) izinHakYukle()
  else {
    izinHakIstekNo++
    izinHak.value = null
    izinHakYukleniyor.value = false
    izinHakHatasi.value = false
  }
})


const izinKaydet = async () => {
  if (!izinForm.value.izinTuru) {
    toastBildirim.uyari(t('personel.izinTuruZorunluUyari'))
    return
  }
  if (!izinForm.value.baslangic || !izinForm.value.bitis) {
    toastBildirim.uyari(t('personel.izinTarihZorunlu'))
    return
  }
  if (new Date(izinForm.value.bitis) < new Date(izinForm.value.baslangic)) {
    toastBildirim.uyari(t('personel.izinBitisOnce'))
    return
  }
  kaydediliyor.value = true
  try {
    await personelIzinAPI.create({
      personelId: izinPersonelId.value,
      izinTuru: izinForm.value.izinTuru,
      baslangic: getLocalDateString(izinForm.value.baslangic),
      bitis: getLocalDateString(izinForm.value.bitis),
      aciklama: izinForm.value.aciklama
    })
    izinDialog.value = false
    await izinleriYukle()
    ozetYukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('personel.izinHataKaydet'))
  }
  kaydediliyor.value = false
}
</script>

<style scoped>
.personel-sayfasi {
  padding: 0;
}
.kpi-satiri {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}
.personel-arac {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.arac-bosluk {
  flex: 1 1 auto;
}
.arac-arama {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 0 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md, 10px);
  background: var(--bg-card);
  min-width: 220px;
  flex: 1 1 240px;
  max-width: 360px;
}
.arac-arama i {
  color: var(--text-muted);
  font-size: var(--font-md);
}
.arac-arama :deep(.arama-input) {
  border: none;
  background: transparent;
  box-shadow: none;
  width: 100%;
  padding-left: 0;
}
.arac-secim {
  min-width: 150px;
}
.personel-mobil {
  display: none;
}
.personel-skeleton {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.personel-mobil-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  box-shadow: var(--elev-1);
  transition: border-color var(--dur-fast, 0.15s) var(--ease-standard, ease);
}
.pmk-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.pmk-ad {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-weight: var(--weight-bold);
  text-align: left;
  cursor: pointer;
}
.pmk-ad:hover span {
  color: var(--accent-text);
}
.pmk-ad i {
  color: var(--accent-text);
  flex-shrink: 0;
}
.pmk-ad span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pmk-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.pmk-iletisim span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.pmk-iletisim i {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.pmk-alt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
.tc-dogrulama {
  font-size: var(--font-xs);
}
.tc-dogrulama--gecerli {
  color: var(--success-text);
}
.tc-dogrulama--gecersiz {
  color: var(--danger-text);
}
.form-grid {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.field-row {
  display: flex;
  gap: 16px;
}
.field-row .field {
  flex: 1;
}
.field {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.field label,
.field .field-etiket {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.sgk-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-muted);
}
.sgk-bolum-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.w-full {
  width: 100%;
}
.rol-badge {
  padding: 3px 10px;
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  background: var(--accent-soft-strong);
  color: var(--accent-text);
}
/* Yillik izin bakiyesi: formun icinde tek satir; ikincil detay altta.
   Sessiz zemin, tek vurgu (kalan gun) — dikkat form alanlarindan calinmasin. */
.izin-bakiye {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.izin-bakiye-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.izin-bakiye-kalan {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
}
.izin-bakiye-kalan i {
  color: var(--accent-text);
  font-size: var(--font-lg);
}
.izin-bakiye-duzenle {
  /* Dokunma hedefi en az 44px; metin butonu olarak gorsel agirlik artmaz. */
  min-height: 44px;
}
.izin-bakiye-detay {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
  line-height: 1.5;
}
.izin-bakiye-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.izin-bakiye-hata {
  color: var(--danger-text);
}
.izin-bakiye-uyari {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  /* Yumusak kirmizi zemin uzerinde okunabilirlik: on-soft varyanti. */
  color: var(--danger-on-soft);
  font-size: var(--font-xs);
  line-height: 1.5;
}
.izin-bakiye-uyari i {
  margin-top: 2px;
  font-size: var(--font-xs);
}
.izin-hak-baglam {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
@media (max-width: 768px) {
  .personel-masa {
    display: none;
  }
  .personel-mobil {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .arac-bosluk {
    display: none;
  }
  .arac-arama {
    flex: 1 1 100%;
    max-width: none;
  }
  .arac-secim {
    flex: 1 1 45%;
    min-width: 0;
  }
  .field-row {
    flex-wrap: wrap;
  }
}
@media (prefers-reduced-motion: reduce) {
  .personel-mobil-kart,
  .pmk-ad span {
    transition: none;
  }
}
</style>
