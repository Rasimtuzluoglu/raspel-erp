<template>
  <AppDialog
    :visible="visible"
    :header="cariId ? t('cariHesaplar.duzenle') : t('cariHesaplar.yeniCariHesap')"
    :modal="true"
    size="xl"
    :draggable="false"
    @update:visible="kapat"
  >
    <!-- Hata ozeti sekmelerin ustunde sabit kalir: kullanici hangi sekmede
         olursa olsun formun neden kaydedilmedigini gorur. -->
    <p
      v-if="formHatalariVar"
      class="form-hata-ozet"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      {{ t('cariHesaplar.formHatalariVar') }}
    </p>

    <!-- Uc sekmeli duzen: 20+ alan tek ekranda dagilmak yerine mantiksal
         gruplara ayrilir. Panel alani sabit yuksekliktedir ve kendi icinde
         kayar; sekmeler arasi geciste dialog yuksekligi ziplamaz (Cari 360
         sekmeleriyle ayni usul). -->
    <div class="dialog-form">
      <TabView
        v-model:active-index="aktifSekme"
        class="form-sekmeler"
        :pt="{ root: { role: 'group' }, nav: { role: 'tablist' } }"
        scrollable
      >
        <TabPanel>
          <template #header>
            <span class="sekme-baslik">
              <i
                class="pi pi-id-card"
                aria-hidden="true"
              />
              <span>{{ t('cariHesaplar.sekmeTemel') }}</span>
            </span>
          </template>
          <section class="form-section form-section--temel">
            <div class="form-group">
              <label for="ad">{{ t('cariHesaplar.cariAdi') }} <span class="required">*</span></label>
              <InputText
                id="ad"
                v-model="form.ad"
                :placeholder="t('cariHesaplar.adPlaceholder')"
                class="w-full"
                required
                :aria-invalid="alanHatalari.ad ? 'true' : 'false'"
                :aria-describedby="alanHatalari.ad ? 'ad-hata' : undefined"
                @input="hataTemizle('ad')"
              />
              <small
                v-if="alanHatalari.ad"
                id="ad-hata"
                class="alan-hata"
              >{{ alanHatalari.ad }}</small>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label
                  id="tur-etiket"
                  for="tur"
                >{{ t('cariHesaplar.cariTuru') }}</label>
                <Dropdown
                  v-model="form.tur"
                  label-id="tur"
                  aria-labelledby="tur-etiket"
                  :options="cariTurSecenekleri"
                  option-label="label"
                  option-value="value"
                  :placeholder="t('faturalar.seciniz')"
                  class="w-full"
                />
              </div>
              <div class="form-group">
                <label for="vergiNumarasi">{{ t('cariHesaplar.vergiNoTc') }}</label>
                <InputText
                  id="vergiNumarasi"
                  v-model="form.vergiNumarasi"
                  :placeholder="t('cariHesaplar.vergiNoPlaceholder')"
                  class="w-full"
                  inputmode="numeric"
                  maxlength="11"
                  :aria-invalid="alanHatalari.vergiNumarasi ? 'true' : 'false'"
                  :aria-describedby="alanHatalari.vergiNumarasi ? 'vergiNumarasi-hata' : undefined"
                  @input="hataTemizle('vergiNumarasi')"
                />
                <small
                  v-if="alanHatalari.vergiNumarasi"
                  id="vergiNumarasi-hata"
                  class="alan-hata"
                >{{ alanHatalari.vergiNumarasi }}</small>
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label for="vergiDairesi">{{ t('cariHesaplar.vergiDairesi') }}</label>
                <InputText
                  id="vergiDairesi"
                  v-model="form.vergiDairesi"
                  :placeholder="t('cariHesaplar.vergiDairesiPlaceholder')"
                  class="w-full"
                />
              </div>
              <div class="form-group">
                <label for="telefon">{{ t('cariHesaplar.telefon') }}</label>
                <InputText
                  id="telefon"
                  v-model="form.telefon"
                  placeholder="05XX XXX XX XX"
                  class="w-full"
                  inputmode="tel"
                  maxlength="20"
                  :aria-invalid="alanHatalari.telefon ? 'true' : 'false'"
                  :aria-describedby="alanHatalari.telefon ? 'telefon-hata' : undefined"
                  @input="hataTemizle('telefon')"
                />
                <small
                  v-if="alanHatalari.telefon"
                  id="telefon-hata"
                  class="alan-hata"
                >{{ alanHatalari.telefon }}</small>
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label for="email">{{ t('cariHesaplar.eposta') }}</label>
                <InputText
                  id="email"
                  v-model="form.email"
                  placeholder="ornek@firma.com"
                  class="w-full"
                  inputmode="email"
                  autocomplete="email"
                  :aria-invalid="alanHatalari.email ? 'true' : 'false'"
                  :aria-describedby="alanHatalari.email ? 'email-hata' : undefined"
                  @input="hataTemizle('email')"
                />
                <small
                  v-if="alanHatalari.email"
                  id="email-hata"
                  class="alan-hata"
                >{{ alanHatalari.email }}</small>
              </div>
              <div class="form-group">
                <label for="fotoInput">{{ t('cariHesaplar.fotograf') }}</label>
                <div class="foto-satir">
                  <img
                    v-if="form.fotoUrl || form.fotoThumbUrl"
                    :src="form.fotoThumbUrl || form.fotoUrl"
                    class="foto-onizle"
                    :alt="t('cariHesaplar.fotograf')"
                    loading="lazy"
                    decoding="async"
                  >
                  <input
                    id="fotoInput"
                    ref="fotoInput"
                    type="file"
                    accept="image/*"
                    hidden
                    @change="fotoSec"
                  >
                  <Button
                    :label="t('cariHesaplar.fotografYukle')"
                    icon="pi pi-image"
                    class="p-button-outlined"
                    @click="$refs.fotoInput.click()"
                  />
                  <Button
                    v-if="form.fotoUrl || form.fotoThumbUrl"
                    :label="t('stoklar.kaldir')"
                    icon="pi pi-times"
                    class="p-button-text p-button-danger"
                    @click="form.fotoUrl = ''; form.fotoThumbUrl = ''"
                  />
                </div>
              </div>
            </div>
          </section>
        </TabPanel>

        <TabPanel>
          <template #header>
            <span class="sekme-baslik">
              <i
                class="pi pi-map-marker"
                aria-hidden="true"
              />
              <span>{{ t('cariHesaplar.sekmeAdresFinans') }}</span>
            </span>
          </template>
          <div class="form-sekme-kolonlar">
            <!-- Adres & iletisim: konum, adres ve yetkili -->
            <section class="form-section form-section--adres">
              <h3 class="form-section-title">
                <i
                  class="pi pi-map-marker"
                  aria-hidden="true"
                />
                <span>{{ t('cariHesaplar.adresBilgileri') }}</span>
              </h3>
              <IlIlceSecici
                v-model:il="form.il"
                v-model:ilce="form.ilce"
                id-prefix="cari"
                class="form-il-ilce"
                il-data-test="cari-il"
                ilce-data-test="cari-ilce"
                :il-etiket="t('cariHesaplar.il')"
                :ilce-etiket="t('cariHesaplar.ilce')"
                :il-yer-tutucu="t('cariHesaplar.ilSeciniz')"
                :ilce-yer-tutucu="t('cariHesaplar.ilceSeciniz')"
                :ilce-once-il-metni="t('cariHesaplar.ilceOnceIl')"
              />
              <div class="form-group">
                <label for="adres">{{ t('cariHesaplar.adres') }}</label>
                <Textarea
                  id="adres"
                  v-model="form.adres"
                  :placeholder="t('cariHesaplar.adresPlaceholder')"
                  rows="2"
                  class="w-full"
                />
              </div>
              <div class="form-alt-baslik">
                <i
                  class="pi pi-user"
                  aria-hidden="true"
                />
                <span>{{ t('cariHesaplar.yetkiliKisi') }}</span>
              </div>
              <div class="form-row">
                <div class="form-group">
                  <label for="yetkiliKisi">{{ t('cariHesaplar.adSoyad') }}</label>
                  <InputText
                    id="yetkiliKisi"
                    v-model="form.yetkiliKisi"
                    :placeholder="t('cariHesaplar.adSoyadPlaceholder')"
                    class="w-full"
                  />
                </div>
                <div class="form-group">
                  <label for="yetkiliTelefon">{{ t('cariHesaplar.telefon') }}</label>
                  <InputText
                    id="yetkiliTelefon"
                    v-model="form.yetkiliTelefon"
                    placeholder="0XXX XXX XX XX"
                    class="w-full"
                  />
                </div>
              </div>
            </section>

            <!-- Finans & vade: limit, vade, para birimi, IBAN -->
            <section class="form-section form-section--finans">
              <h3 class="form-section-title">
                <i
                  class="pi pi-wallet"
                  aria-hidden="true"
                />
                <span>{{ t('cariHesaplar.krediVade') }}</span>
              </h3>
              <div class="form-row">
                <div class="form-group">
                  <label for="krediLimiti">{{ t('cariHesaplar.krediLimitiTL') }}</label>
                  <InputNumber
                    v-model="form.krediLimiti"
                    input-id="krediLimiti"
                    :min="0"
                    :min-fraction-digits="2"
                    class="w-full"
                  />
                </div>
                <div class="form-group">
                  <label for="odemeVadesi">{{ t('cariHesaplar.odemeVadesiGun') }}</label>
                  <InputNumber
                    v-model="form.odemeVadesi"
                    input-id="odemeVadesi"
                    :min="0"
                    :min-fraction-digits="0"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-group">
                <label
                  id="paraBirimi-etiket"
                  for="paraBirimi"
                >{{ t('cariHesaplar.paraBirimi') }}</label>
                <Dropdown
                  v-model="form.paraBirimi"
                  label-id="paraBirimi"
                  aria-labelledby="paraBirimi-etiket"
                  :options="paraBirimiSecenekleri"
                  option-label="label"
                  option-value="value"
                  class="w-full"
                />
              </div>
              <div class="form-group">
                <label for="iban">{{ t('cariHesaplar.iban') }}</label>
                <InputText
                  id="iban"
                  v-model="form.iban"
                  placeholder="TR..."
                  class="w-full"
                  maxlength="34"
                  :aria-invalid="alanHatalari.iban ? 'true' : 'false'"
                  :aria-describedby="alanHatalari.iban ? 'iban-hata' : 'iban-yardim'"
                  @input="hataTemizle('iban')"
                />
                <small
                  v-if="alanHatalari.iban"
                  id="iban-hata"
                  class="alan-hata"
                >{{ alanHatalari.iban }}</small>
                <small
                  v-else-if="ibanGecerli === true"
                  class="iban-gecerli"
                >&#x2713; {{ t('cariHesaplar.ibanGecerli') }}</small>
                <small
                  v-else-if="ibanGecerli === false"
                  class="iban-gecersiz"
                >&#x2717; {{ t('cariHesaplar.ibanGecersiz') }}</small>
                <small
                  id="iban-yardim"
                  class="iban-yardim"
                >{{ t('cariHesaplar.ibanYardim') }}</small>
              </div>
            </section>
          </div>
        </TabPanel>

        <TabPanel>
          <template #header>
            <span class="sekme-baslik">
              <i
                class="pi pi-briefcase"
                aria-hidden="true"
              />
              <span>{{ t('cariHesaplar.sekmeTicariEk') }}</span>
            </span>
          </template>
          <div class="form-sekme-kolonlar">
            <!-- Ticari kayitlar / e-belge -->
            <section class="form-section form-section--ticari">
              <h3 class="form-section-title">
                <i
                  class="pi pi-briefcase"
                  aria-hidden="true"
                />
                <span>{{ t('cariHesaplar.ticariKayitlar') }}</span>
              </h3>
              <div class="form-row">
                <div class="form-group">
                  <label for="mersisNo">{{ t('cariHesaplar.mersisNo') }}</label>
                  <InputText
                    id="mersisNo"
                    v-model="form.mersisNo"
                    :placeholder="t('cariHesaplar.mersisNoPlaceholder')"
                    class="w-full"
                    maxlength="30"
                  />
                </div>
                <div class="form-group">
                  <label for="ticaretSicilNo">{{ t('cariHesaplar.ticaretSicilNo') }}</label>
                  <InputText
                    id="ticaretSicilNo"
                    v-model="form.ticaretSicilNo"
                    :placeholder="t('cariHesaplar.ticaretSicilNoPlaceholder')"
                    class="w-full"
                    maxlength="50"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-group">
                  <label for="webSitesi">{{ t('cariHesaplar.webSitesi') }}</label>
                  <InputText
                    id="webSitesi"
                    v-model="form.webSitesi"
                    :placeholder="t('cariHesaplar.webSitesiPlaceholder')"
                    class="w-full"
                    inputmode="url"
                    maxlength="255"
                  />
                </div>
                <div class="form-group">
                  <label for="kepAdresi">{{ t('cariHesaplar.kepAdresi') }}</label>
                  <InputText
                    id="kepAdresi"
                    v-model="form.kepAdresi"
                    :placeholder="t('cariHesaplar.kepAdresiPlaceholder')"
                    class="w-full"
                    maxlength="255"
                  />
                </div>
              </div>
              <div class="form-row">
                <div class="form-group form-group--switch">
                  <label for="eFaturaMukellefi">{{ t('cariHesaplar.eFaturaMukellefi') }}</label>
                  <InputSwitch
                    v-model="form.eFaturaMukellefi"
                    input-id="eFaturaMukellefi"
                  />
                </div>
                <div class="form-group form-group--switch">
                  <label for="eArsivMukellefi">{{ t('cariHesaplar.eArsivMukellefi') }}</label>
                  <InputSwitch
                    v-model="form.eArsivMukellefi"
                    input-id="eArsivMukellefi"
                  />
                </div>
              </div>
            </section>

            <!-- Ek bilgiler: temsilci, etiketler, notlar, aktif -->
            <section class="form-section form-section--ek">
              <h3 class="form-section-title">
                <i
                  class="pi pi-list"
                  aria-hidden="true"
                />
                <span>{{ t('cariHesaplar.ekBilgiler') }}</span>
              </h3>
              <!-- Satis temsilcisi: temsilci performans raporu bu alana gore gruplar.
                   Once yazma yolu yoktu, alan her zaman null kaldi ve rapor tek
                   satirda "temsilci atanmamis" donuyordu. -->
              <div class="form-row">
                <div class="form-group">
                  <label
                    id="temsilciId-etiket"
                    for="temsilciId"
                  >{{ t('cariHesaplar.satisTemsilcisi') }}</label>
                  <Dropdown
                    v-model="form.temsilciId"
                    label-id="temsilciId"
                    aria-labelledby="temsilciId-etiket"
                    :options="temsilciSecenekleri"
                    option-label="ad"
                    option-value="id"
                    :placeholder="t('cariHesaplar.temsilciSeciniz')"
                    class="w-full"
                    show-clear
                    filter
                    filter-by="ad,email"
                    :loading="temsilcilerYukleniyor"
                  />
                </div>
                <div class="form-group">
                  <label for="etiketler">{{ t('cariHesaplar.etiketler') }}</label>
                  <InputText
                    id="etiketler"
                    v-model="form.etiketler"
                    :placeholder="t('cariHesaplar.etiketlerPlaceholder')"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="form-group">
                <label for="notlar">{{ t('cariHesaplar.notlar') }}</label>
                <Textarea
                  id="notlar"
                  v-model="form.notlar"
                  :placeholder="t('cariHesaplar.notlarPlaceholder')"
                  rows="3"
                  class="w-full"
                />
              </div>
              <div
                v-if="cariId"
                class="form-group form-group--switch"
              >
                <label for="aktif">{{ t('cariHesaplar.aktif') }}</label>
                <InputSwitch
                  v-model="form.aktif"
                  input-id="aktif"
                />
              </div>
            </section>
          </div>
        </TabPanel>
      </TabView>
    </div>
    <template #footer>
      <div class="dialog-footer">
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="kapat"
        />
        <Button
          :label="cariId ? t('cariHesaplar.guncelle') : t('common.save')"
          icon="pi pi-check"
          :loading="saving"
          @click="kaydet"
        />
      </div>
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../../stores/authStore.js'
import { useCariHesapStore } from '../../stores/cariHesapStore.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { useFormKorumasi } from '../../composables/useFormKorumasi.js'
import { cariFormDogrula, ibanGecerliMi } from '../../composables/cariFormDogrulama.js'
import { cariHesapAPI, kullaniciAPI, uploadAPI } from '../../api/index.js'
import { unwrapList } from '../../api/utils/unwrap.js'
import AppDialog from '../AppDialog.vue'
import IlIlceSecici from './IlIlceSecici.vue'
import { resimDogrula } from '../../utils/dosyaDogrula.js'
import { resimSikistir } from '../../utils/resimSikistir.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  cariId: { type: [Number, String], default: null },
  baslangicVerisi: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'kaydedildi'])
const { t } = useI18n()
const authStore = useAuthStore()
const cariHesapStore = useCariHesapStore()
const toastBildirim = useToastBildirim()

const saving = ref(false)
const submitted = ref(false)
const alanHatalari = ref({})
const formHatalariVar = computed(() => Object.keys(alanHatalari.value).length > 0)
const fotoInput = ref(null)

/** Sekme indeksleri (TabView `activeIndex`): Temel -> Adres & Finans -> Ticari & Ek. */
const SEKME_TEMEL = 0
const SEKME_ADRES_FINANS = 1
const SEKME_TICARI_EK = 2

/**
 * Alan -> sekme eslemesi. Kaydet sirasinda dogrulama hatasi hangi sekmede
 * ciktiysa kullanici otomatik o sekmeye tasinir; aksi halde hata baska
 * sekmede kalir ve kullanici neden kaydedilmedigini anlamaz.
 */
const ALAN_SEKMESI = {
  ad: SEKME_TEMEL,
  tur: SEKME_TEMEL,
  vergiNumarasi: SEKME_TEMEL,
  vergiDairesi: SEKME_TEMEL,
  telefon: SEKME_TEMEL,
  email: SEKME_TEMEL,
  foto: SEKME_TEMEL,
  il: SEKME_ADRES_FINANS,
  ilce: SEKME_ADRES_FINANS,
  adres: SEKME_ADRES_FINANS,
  yetkiliKisi: SEKME_ADRES_FINANS,
  yetkiliTelefon: SEKME_ADRES_FINANS,
  krediLimiti: SEKME_ADRES_FINANS,
  odemeVadesi: SEKME_ADRES_FINANS,
  paraBirimi: SEKME_ADRES_FINANS,
  iban: SEKME_ADRES_FINANS,
  mersisNo: SEKME_TICARI_EK,
  ticaretSicilNo: SEKME_TICARI_EK,
  webSitesi: SEKME_TICARI_EK,
  kepAdresi: SEKME_TICARI_EK,
  eFaturaMukellefi: SEKME_TICARI_EK,
  eArsivMukellefi: SEKME_TICARI_EK,
  temsilciId: SEKME_TICARI_EK,
  etiketler: SEKME_TICARI_EK,
  notlar: SEKME_TICARI_EK,
  aktif: SEKME_TICARI_EK
}

const aktifSekme = ref(SEKME_TEMEL)

/** Ilk hata alaninin sekmesi; eslesme yoksa null (mevcut sekmede kalinir). */
const hataSekmesi = (hatalar) => {
  for (const alan of Object.keys(hatalar || {})) {
    if (ALAN_SEKMESI[alan] !== undefined) return ALAN_SEKMESI[alan]
  }
  return null
}

const cariTurSecenekleri = computed(() => [
  { label: t('cariTur.musteri'), value: 'Musteri' },
  { label: t('cariTur.tedarikci'), value: 'Tedarikci' },
  { label: t('cariTur.herIkisi'), value: 'Her Ikisi' }
])

const paraBirimiSecenekleri = [
  { label: 'TRY (₺)', value: 'TRY' },
  { label: 'USD ($)', value: 'USD' },
  { label: 'EUR (€)', value: 'EUR' },
  { label: 'GBP (£)', value: 'GBP' }
]

const bosForm = () => ({
  ad: '',
  tur: '',
  vergiNumarasi: '',
  vergiDairesi: '',
  telefon: '',
  email: '',
  iban: '',
  il: '',
  ilce: '',
  adres: '',
  yetkiliKisi: '',
  yetkiliTelefon: '',
  krediLimiti: null,
  odemeVadesi: 0,
  temsilciId: null,
  temsilciAd: null,
  notlar: '',
  etiketler: '',
  fotoUrl: '',
  fotoThumbUrl: '',
  aktif: true,
  paraBirimi: 'TRY',
  mersisNo: '',
  ticaretSicilNo: '',
  webSitesi: '',
  kepAdresi: '',
  eFaturaMukellefi: false,
  eArsivMukellefi: false
})

const form = ref(bosForm())
const { temizle: formTemizle } = useFormKorumasi(form)

const ibanGecerli = computed(() => ibanGecerliMi(form.value.iban))

const hataTemizle = (alan) => {
  if (!alanHatalari.value[alan]) return
  const yeni = { ...alanHatalari.value }
  delete yeni[alan]
  alanHatalari.value = yeni
}

const formuDogrula = () => {
  alanHatalari.value = cariFormDogrula({
    form: form.value,
    ibanGecerli: ibanGecerli.value,
    t
  })
  return Object.keys(alanHatalari.value).length === 0
}

const formDegeri = (c) => ({
  ad: c.ad || '',
  tur: c.tur || '',
  vergiNumarasi: c.vergiNumarasi || '',
  vergiDairesi: c.vergiDairesi || '',
  telefon: c.telefon || '',
  email: c.email || '',
  iban: c.iban || '',
  il: c.il || '',
  ilce: c.ilce || '',
  adres: c.adres || '',
  yetkiliKisi: c.yetkiliKisi || '',
  yetkiliTelefon: c.yetkiliTelefon || '',
  krediLimiti: c.krediLimiti ?? null,
  odemeVadesi: c.odemeVadesi ?? 0,
  temsilciId: c.temsilciId ?? null,
  temsilciAd: c.temsilciAd || null,
  notlar: c.notlar || '',
  etiketler: c.etiketler || '',
  fotoUrl: c.fotoUrl || '',
  fotoThumbUrl: c.fotoThumbUrl || '',
  aktif: c.aktif !== false,
  paraBirimi: c.paraBirimi || 'TRY',
  mersisNo: c.mersisNo || '',
  ticaretSicilNo: c.ticaretSicilNo || '',
  webSitesi: c.webSitesi || '',
  kepAdresi: c.kepAdresi || '',
  eFaturaMukellefi: c.eFaturaMukellefi === true,
  eArsivMukellefi: c.eArsivMukellefi === true
})

const formuHazirla = async () => {
  temsilcileriYukle()
  let kaynak = props.baslangicVerisi
  if (!kaynak && props.cariId != null) {
    const liste = Array.isArray(cariHesapStore.cariHesaplar) ? cariHesapStore.cariHesaplar : []
    kaynak = liste.find((c) => String(c.id) === String(props.cariId)) || null
    if (!kaynak) {
      try {
        const r = await cariHesapAPI.getById(props.cariId)
        kaynak = r?.data || null
      } catch {
        kaynak = null
      }
    }
  }
  form.value = kaynak ? formDegeri(kaynak) : bosForm()
  submitted.value = false
  alanHatalari.value = {}
  // Her acilista ilk sekmeden baslanir; onceki oturumun sekmesi tasinmaz.
  aktifSekme.value = SEKME_TEMEL
  formTemizle()
}

const kapat = () => {
  submitted.value = false
  alanHatalari.value = {}
  emit('update:visible', false)
}

const fotoSec = async (e) => {
  const file = e.target.files[0]
  if (!file) return
  const hata = resimDogrula(file)
  if (hata) {
    toastBildirim.hata(t(hata.key, hata.params))
    e.target.value = ''
    return
  }
  try {
    const kucuk = await resimSikistir(file)
    const r = await uploadAPI.foto(kucuk)
    form.value.fotoUrl = r.data?.url || ''
    form.value.fotoThumbUrl = r.data?.thumbUrl || ''
    toastBildirim.basarili(t('cariHesaplar.fotografYuklendi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.error || err?.response?.data?.message || t('cariHesaplar.fotografYuklenemedi'))
  } finally {
    e.target.value = ''
  }
}

// Satis temsilcisi secenekleri. Kullanici listesi cari ekraninda zaten
// yuklenmiyordu; dropdown ilk acilista bos kalsin diye forma girildiginde bir
// kez cekilir. Raporlar bu alana gore grupladigi icin secim zorunlu degil
// ama atanmayan cariler raporda ayri satirda gosterilir.
const temsilciSecenekleri = ref([])
const temsilcilerYukleniyor = ref(false)
let temsilcilerYuklendi = false

const temsilcileriYukle = async () => {
  if (temsilcilerYuklendi || temsilcilerYukleniyor.value) return
  temsilcilerYukleniyor.value = true
  try {
    const r = await kullaniciAPI.getAll({ size: 500 })
    const liste = unwrapList(r)
    // API sirket filtresini uyguluyor olsa da liste kendi sirketine gore
    // daraltilir: yanlis sirketten temsilci secilmemeli.
    const sirketId = authStore?.sirketId
    temsilciSecenekleri.value = sirketId ? liste.filter((k) => k.sirketId === sirketId) : liste
    temsilcilerYuklendi = true
  } catch {
    temsilciSecenekleri.value = []
  } finally {
    temsilcilerYukleniyor.value = false
  }
}

watch(
  () => props.visible,
  (gorunur) => {
    if (gorunur) formuHazirla()
  },
  { immediate: true }
)

const kaydet = async () => {
  if (!props.visible) return
  submitted.value = true
  if (!formuDogrula()) {
    // Hata hangi sekmedeyse oraya gec; hata ozeti ustte gorunur kalir.
    const hedefSekme = hataSekmesi(alanHatalari.value)
    if (hedefSekme !== null) aktifSekme.value = hedefSekme
    return
  }

  // Temsilcinin adi denormalize olarak saklanir (temsilci performans raporu
  // JOIN yapmadan bu alana gore gruplar). Dropdown yalnizca id dondurdugu icin
  // ad burada cozulur; temsilci temizlendiyse alanlar da temizlenir.
  const seciliTemsilci = temsilciSecenekleri.value.find((k) => k.id === form.value.temsilciId)
  const temsilciAd = form.value.temsilciId ? seciliTemsilci?.ad || null : null
  // Backend DTO bos string turu reddediyor (null kabul ediyor); "Seçiniz"
  // secili kaldiginda create/update ikisinde de null gonderilir.
  const payload = { ...form.value, tur: form.value.tur || null, temsilciAd }

  saving.value = true
  try {
    if (props.cariId != null) {
      await cariHesapStore.updateCariHesap(props.cariId, payload)
      toastBildirim.basarili(t('cariHesaplar.guncellendi'))
    } else {
      await cariHesapStore.addCariHesap(payload)
      toastBildirim.basarili(t('cariHesaplar.olusturuldu'))
    }
    formTemizle()
    alanHatalari.value = {}
    emit('kaydedildi')
    emit('update:visible', false)
  } catch (error) {
    const mesaj = error?.response?.data?.message || ''
    if (/vergi numaras/i.test(mesaj)) {
      alanHatalari.value = { ...alanHatalari.value, vergiNumarasi: mesaj }
      // Sunucu hatasi vergi numarasina ait: kullanici Temel Bilgiler sekmesine gelir.
      aktifSekme.value = ALAN_SEKMESI.vergiNumarasi
    } else {
      toastBildirim.hata(mesaj || t('cariHesaplar.islemBasarisiz'))
    }
  } finally {
    saving.value = false
  }
}

defineExpose({ kaydet, aktifSekme, hataSekmesi })
</script>

<style scoped>
/* Sekmeli duzen: her sekme tek bir mantiksal grup tasir. Sekme basliklari
   ikonlu ve metinlidir (erisilebilir ad metinden gelir). */
.dialog-form {
  display: block;
  min-width: 0;
}
.sekme-baslik {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
}
.sekme-baslik .pi {
  font-size: var(--font-md);
}
/* Sekme etiketleri tek satirda kalir; dar ekranda basliklar sikismak yerine
   TabView'in `scrollable` seridine tasinir (ok tuslariyla gezilir). */
.form-sekmeler :deep(.p-tabview-tablist-item) {
  flex: 0 0 auto;
}
.form-sekmeler :deep(.p-tabview-tab-header) {
  white-space: nowrap;
}
/* Sekmeler arasi geciste dialog yuksekligi ziplamasin: panel alani her
   sekmede sabit yukseklikte kalir, yalnizca aktif sekme icerigi kendi
   icinde kayar. Ust sinir viewport'a gore hesaplanir; boylece dis dialog
   kendi icinde ikinci bir kaydirma uretmez. PrimeVue TabView ic DOM'u bu
   bilesenin scope kimligini tasimadigi icin :deep() gerekir. */
.form-sekmeler :deep(.p-tabview-panels) {
  height: clamp(240px, calc(100vh - 430px), 350px);
  height: clamp(240px, calc(100dvh - 430px), 350px);
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-gutter: stable;
}
.form-sekme-kolonlar {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-8);
  align-items: start;
}
.form-section {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.form-section-title {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--border);
  font-size: var(--font-md);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.form-section-title .pi {
  font-size: var(--font-lg);
}
/* Adres bolumu icindeki yetkili alt grubu: ayni ritim, daha sakin baslik. */
.form-alt-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: var(--space-2) 0 0;
  padding-top: var(--space-4);
  border-top: 1px dashed var(--border);
  font-size: var(--font-sm);
  font-weight: var(--weight-bold);
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.form-alt-baslik .pi {
  font-size: var(--font-md);
}
.form-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4) var(--space-5);
  align-items: start;
}
.form-group {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.form-group--switch {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  align-self: end;
  gap: var(--space-3);
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
}
/* Ek Bilgiler kolonundaki Aktif anahtari tam genislik alir; Ticari
   sekmesindeki e-belge anahtarlariyla ayni satir ritmini korur. */
.form-section--ek > .form-group--switch {
  align-self: stretch;
}
.form-group label {
  display: block;
  margin: 0;
  font-weight: var(--weight-bold);
  line-height: 1.3;
  color: var(--text-primary) !important;
  font-size: var(--font-md);
}
.form-group--switch label {
  font-weight: var(--weight-semibold);
  color: var(--text-secondary) !important;
}
.form-group .required {
  color: var(--danger-text);
}
/* Paylasilan Il/Ilce secicisinin etiketi diger form etiketleriyle ayni agirlikta. */
.form-group :deep(.il-ilce-etiket) {
  font-weight: var(--weight-bold);
  color: var(--text-primary);
}
.alan-hata {
  display: block;
  font-size: var(--font-xs);
  line-height: 1.4;
  color: var(--danger-text);
}
.form-hata-ozet {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0 0 var(--space-4);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-lg);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-12-5);
}
.form-group :deep(.p-inputtext[aria-invalid='true']),
.form-group :deep(.p-textarea[aria-invalid='true']) {
  border-color: var(--danger-text) !important;
  box-shadow: 0 0 0 3px var(--danger-soft) !important;
}
.form-group :deep(.p-inputtext),
.form-group :deep(.p-textarea) {
  width: 100%;
  background: var(--bg-primary) !important;
  border: 1px solid var(--border) !important;
  border-radius: var(--radius-md);
  padding: 10px 12px !important;
  color: var(--text-primary) !important;
  font-size: var(--font-lg);
}
.form-group :deep(.p-inputtext:enabled:focus),
.form-group :deep(.p-textarea:enabled:focus) {
  border-color: var(--accent) !important;
  box-shadow: 0 0 0 3px var(--accent-soft-strong) !important;
}
.form-group :deep(.p-inputtext.p-invalid),
.form-group :deep(.p-textarea.p-invalid) {
  border-color: var(--danger-text) !important;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
}
.foto-satir {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  flex-wrap: wrap;
}
.foto-onizle {
  width: 56px;
  height: 56px;
  object-fit: cover;
  border-radius: var(--radius-lg);
  border: 1px solid var(--border);
}
.iban-gecerli {
  display: block;
  color: var(--success-text);
  font-size: var(--font-xs);
  margin-top: 2px;
}
.iban-gecersiz {
  display: block;
  color: var(--danger-text);
  font-size: var(--font-xs);
  margin-top: 2px;
}
.iban-yardim {
  display: block;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  margin-top: 2px;
}
/* Dar ekran: iki kolonlu sekme icerigi tek kolona iner; panel yuksekligi
   viewport'un yarisiyle sinirlanir ki klavye acildiginda form gorunur kalsin. */
@media (max-width: 900px) {
  .form-sekme-kolonlar {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-6);
  }
}
@media (max-width: 700px) {
  .form-sekmeler :deep(.p-tabview-panels) {
    height: clamp(240px, 52vh, 430px);
  }
  /* Dar ekranda uc sekme tek satirda sigsin: baslik dolgusu ve punto kuculur,
     dekoratif sekme ikonlari gizlenir (erisilebilir ad metinden gelir). */
  .form-sekmeler :deep(.p-tabview-tab-header) {
    padding: var(--space-3) var(--space-4);
    font-size: var(--font-md);
  }
  .sekme-baslik {
    gap: var(--space-1);
  }
  .sekme-baslik .pi {
    display: none;
  }
}
@media (max-width: 600px) {
  .form-row {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
