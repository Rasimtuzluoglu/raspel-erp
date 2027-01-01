<template>
  <div class="teklifler-sayfasi">
    <!-- Üst Başlık & İstatistikler -->
    <PageHeader
      :title="t('teklifler.title')"
      icon="pi pi-file-edit"
      :description="t('teklifler.subtitle')"
    >
      <template #actions>
        <Button
          :label="t('teklifler.yeniTeklif')"
          icon="pi pi-plus"
          class="p-button-primary"
          @click="yeniTeklifAc"
        />
      </template>
    </PageHeader>

    <!-- Özet İstatistik Kartları -->
    <div class="grid grid-cols-1 md:grid-cols-4 gap-4 mb-4">
      <div class="istatistik-kart kart-toplam">
        <div class="kart-ikon">
          <i class="pi pi-folder" />
        </div>
        <div class="kart-icerik">
          <span class="kart-etiket">{{ t('teklifler.toplamTeklif') }}</span>
          <span class="kart-deger rp-sayi">{{ toplamTeklifSayisi }}</span>
        </div>
      </div>
      <div class="istatistik-kart kart-bekleyen">
        <div class="kart-ikon">
          <i class="pi pi-send" />
        </div>
        <div class="kart-icerik">
          <span class="kart-etiket">{{ t('teklifler.gonderilenBekleyen') }}</span>
          <span class="kart-deger rp-sayi">{{ gonderilenTeklifSayisi }}</span>
        </div>
      </div>
      <div class="istatistik-kart kart-onayli">
        <div class="kart-ikon">
          <i class="pi pi-check-circle" />
        </div>
        <div class="kart-icerik">
          <span class="kart-etiket">{{ t('teklifler.onaylanan') }}</span>
          <span class="kart-deger rp-sayi">{{ onaylananTeklifSayisi }}</span>
        </div>
      </div>
      <div class="istatistik-kart kart-donusen">
        <div class="kart-ikon">
          <i class="pi pi-sync" />
        </div>
        <div class="kart-icerik">
          <span class="kart-etiket">{{ t('teklifler.donusenHacim') }}</span>
          <span class="kart-deger rp-sayi">{{ formatCurrency(donusenHacim) }}</span>
        </div>
      </div>
    </div>

    <!-- Teklifler Listesi Tablosu -->
    <TeklifListesi
      :teklifler="teklifler"
      :yukleniyor="yukleniyor"
      :hata="yuklemeHatasi"
      @tekrar-dene="teklifleriGetir"
      @onizle="onizlemeAc"
      @revizyon="revizyonOlustur"
      @siparis="sipariseDonustur"
      @fatura="faturayaDonustur"
      @duzenle="duzenle"
      @sil="silOnay"
      @sohbet="sohbetAc"
    />

    <!-- TEKLİF OLUŞTURMA & DÜZENLEME DIALOG -->
    <AppDialog
      v-model:visible="formDialog"
      :header="duzenlemeModu ? t('teklifler.duzenle') : t('teklifler.yeniBaslik')"
      width="1100px"
      content-max-height="min(72vh, 720px)"
    >
      <div class="form-layout-container flex flex-col gap-6 pt-2">
        <!-- ÜST BÖLÜM: Genel Bilgiler & Şartlar -->
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <!-- Sol Kolon: Temel Bilgiler -->
          <div class="p-4 border rounded-xl bg-muted">
            <h3 class="text-sm font-bold metin-ikincil mb-4 flex items-center gap-2">
              <i class="pi pi-info-circle metin-birincil" /> {{ t('teklifler.temelBilgiler') }}
            </h3>
            <div class="flex flex-col gap-4">
              <div class="flex flex-col gap-1">
                <label class="text-xs font-semibold metin-ikincil">{{ t('teklifler.musteriCariHesap') }} <span class="text-danger">*</span></label>
                <Dropdown
                  v-model="form.cariHesapId"
                  :options="cariHesaplar"
                  option-label="ad"
                  option-value="id"
                  :placeholder="t('teklifler.musteriSecin')"
                  filter
                  class="w-full p-inputtext-sm"
                />
                <IkincilListeHatasi
                  :hata="cariListeHatasi"
                  @tekrar="cariHesaplariGetir"
                />
              </div>
              <div class="grid grid-cols-2 gap-4">
                <div class="flex flex-col gap-1">
                  <label class="text-xs font-semibold metin-ikincil">{{ t('teklifler.teklifTarihi') }} <span class="text-danger">*</span></label>
                  <AppDatePicker
                    v-model="form.tarih"
                    size="small"
                    class="w-full"
                  />
                </div>
                <div class="flex flex-col gap-1">
                  <label class="text-xs font-semibold metin-ikincil">{{ t('teklifler.gecerlilikTarihi') }}</label>
                  <AppDatePicker
                    v-model="form.gecerlilikTarihi"
                    size="small"
                    class="w-full"
                  />
                </div>
              </div>
              <div class="grid grid-cols-2 gap-4">
                <div class="flex flex-col gap-1">
                  <label class="text-xs font-semibold metin-ikincil">{{ t('common.status') }}</label>
                  <Dropdown
                    v-model="form.durum"
                    :options="durumSecenekleri"
                    option-label="label"
                    option-value="value"
                    class="p-inputtext-sm"
                  />
                </div>
                <div class="flex flex-col gap-1">
                  <label class="text-xs font-semibold metin-ikincil">{{ t('teklifler.paraBirimi') }}</label>
                  <Dropdown
                    v-model="form.paraBirimi"
                    :options="['TRY', 'USD', 'EUR', 'GBP']"
                    class="p-inputtext-sm"
                  />
                </div>
              </div>
            </div>
          </div>

          <!-- Sağ Kolon: Şartlar ve Notlar -->
          <div class="p-4 border rounded-xl bg-muted">
            <h3 class="text-sm font-bold metin-ikincil mb-4 flex items-center gap-2">
              <i class="pi pi-file metin-birincil" /> {{ t('teklifler.kosullarNotlar') }}
            </h3>
            <div class="flex flex-col gap-4">
              <div class="grid grid-cols-2 gap-4">
                <div class="flex flex-col gap-1">
                  <label class="text-xs font-semibold metin-ikincil">{{ t('teklifler.teslimatSarti') }}</label>
                  <InputText
                    v-model="form.teslimatSarti"
                    :placeholder="t('teklifler.teslimatSartiPlaceholder')"
                    class="p-inputtext-sm"
                  />
                </div>
                <div class="flex flex-col gap-1">
                  <label class="text-xs font-semibold metin-ikincil">{{ t('teklifler.odemeSarti') }}</label>
                  <InputText
                    v-model="form.odemeSarti"
                    :placeholder="t('teklifler.odemeSartiPlaceholder')"
                    class="p-inputtext-sm"
                  />
                </div>
              </div>
              <div class="flex flex-col gap-1 h-full">
                <label class="text-xs font-semibold metin-ikincil">{{ t('teklifler.garantiNotlar') }}</label>
                <Textarea
                  v-model="form.notlar"
                  rows="3"
                  :placeholder="t('teklifler.notlarPlaceholder')"
                  class="w-full flex-grow text-sm"
                  style="resize: none;"
                />
              </div>
            </div>
          </div>
        </div>

        <!-- ORTA BÖLÜM: Teklif Kalemleri (Ürünler) -->
        <div class="p-4 border rounded-xl bg-muted">
          <div class="flex justify-between items-center mb-4 pb-2 border-b">
            <h3 class="text-sm font-bold metin-birincil flex items-center gap-2">
              <i class="pi pi-list" /> {{ t('teklifler.kalemler') }}
            </h3>
            <Button
              :label="t('teklifler.yeniUrunEkle')"
              icon="pi pi-plus"
              class="p-button-sm p-button-primary"
              @click="kalemEkle"
            />
          </div>

          <IkincilListeHatasi
            :hata="stokListeHatasi"
            @tekrar="stoklariGetir"
          />

          <CariUrunFiyatPaneli
            v-if="sonSeciliKalem && (fiyatSecenekleri.length || (cariUrunFiyati && cariUrunFiyati.sonFiyat != null))"
            :fiyat-gecmisi="cariUrunFiyati"
            :secenekler="fiyatSecenekleri"
            class="mb-3"
            @uygula="teklifCariFiyatUygula"
          />

          <div class="flex flex-col gap-3 pt-1">
            <div
              v-for="(k, idx) in form.kalemler"
              :key="idx"
              class="teklif-kalem-satir"
            >
              <button
                type="button"
                class="tk-sil"
                :title="t('teklifler.kalemiSil')"
                @click="kalemSil(idx)"
              >
                <i class="pi pi-times" />
              </button>

              <div class="teklif-kalem-grid">
                <div class="tk-alan">
                  <label class="tk-etiket">{{ t('teklifler.urunStok') }}</label>
                  <Dropdown
                    v-model="k.stokId"
                    :options="stoklar"
                    option-label="ad"
                    option-value="id"
                    :placeholder="t('teklifler.seciniz')"
                    filter
                    class="w-full p-inputtext-sm"
                    @change="stokSecildi(k)"
                  />
                </div>
                <div class="tk-alan">
                  <label class="tk-etiket">{{ t('common.description') }}</label>
                  <InputText
                    v-model="k.aciklama"
                    :placeholder="t('teklifler.detay')"
                    class="w-full p-inputtext-sm"
                  />
                </div>
                <div class="tk-alan">
                  <label class="tk-etiket">{{ t('teklifler.miktar') }}</label>
                  <input
                    v-model.number="k.miktar"
                    type="number"
                    min="1"
                    class="p-inputtext p-inputtext-sm w-full"
                    @input="kalemHesapla(k)"
                  >
                </div>
                <div class="tk-alan">
                  <label class="tk-etiket">{{ t('teklifler.birim') }}</label>
                  <Dropdown
                    v-model="k.birim"
                    :options="['Adet', 'Kg', 'Metre', 'Paket', 'Koli', 'Saat', 'Ay']"
                    class="w-full p-inputtext-sm"
                  />
                </div>
                <div class="tk-alan">
                  <label class="tk-etiket tk-sag">{{ t('teklifler.birimFiyat') }}</label>
                  <input
                    v-model.number="k.birimFiyat"
                    type="number"
                    min="0"
                    step="0.01"
                    class="p-inputtext p-inputtext-sm w-full text-right"
                    @input="kalemHesapla(k)"
                  >
                </div>
                <div class="tk-alan">
                  <label class="tk-etiket tk-orta">{{ t('teklifler.isk') }}</label>
                  <input
                    v-model.number="k.iskontoOrani"
                    type="number"
                    min="0"
                    max="100"
                    class="p-inputtext p-inputtext-sm w-full text-center"
                    @input="kalemHesapla(k)"
                  >
                </div>
                <div class="tk-alan">
                  <label class="tk-etiket tk-orta">{{ t('teklifler.kdv') }}</label>
                  <Dropdown
                    v-model.number="k.kdvOrani"
                    :options="[0, 1, 10, 20]"
                    class="w-full p-inputtext-sm"
                    @change="kalemHesapla(k)"
                  />
                </div>
                <div class="tk-alan tk-tutar">
                  <label class="tk-etiket tk-sag">{{ t('teklifler.tutar') }}</label>
                  <div class="tk-tutar-deger">
                    {{ formatPara(k.tutar, form.paraBirimi) }}
                  </div>
                </div>
              </div>
            </div>

            <div
              v-if="!form.kalemler || form.kalemler.length === 0"
              class="p-6 text-center metin-soluk border-2 border-dashed rounded-lg"
            >
              <i class="pi pi-shopping-cart text-3xl mb-2" /><br>
              {{ t('teklifler.kalemYok') }}
            </div>
          </div>
        </div>

        <!-- ALT BÖLÜM: Fiyat Özeti -->
        <div class="flex justify-end">
          <div class="w-full md:w-1/3 bg-muted rounded-xl p-4 border shadow-sm">
            <h4 class="text-xs uppercase font-bold metin-soluk mb-3 border-b pb-2">
              {{ t('teklifler.hesapOzeti') }}
            </h4>
            
            <div class="flex justify-between items-center py-1.5 text-sm">
              <span class="metin-ikincil">{{ t('teklifler.araToplam') }}</span>
              <span class="font-semibold">{{ formatPara(hesaplananAraToplam, form.paraBirimi) }}</span>
            </div>
            
            <div class="flex justify-between items-center py-1.5 text-sm group">
              <span class="metin-ikincil flex items-center gap-1">
                {{ t('teklifler.genelIskonto') }}
              </span>
              <input
                v-model.number="form.iskontoOrani"
                type="number"
                min="0"
                max="100"
                class="p-inputtext p-inputtext-sm w-20 text-right"
                :title="t('teklifler.genelIskontoTitle')"
              >
            </div>
            
            <div class="flex justify-between items-center py-1.5 text-sm">
              <span class="metin-ikincil">{{ t('teklifler.hesaplananKdv') }}</span>
              <span class="font-semibold">{{ formatPara(hesaplananKdv, form.paraBirimi) }}</span>
            </div>
            
            <div class="flex justify-between items-center py-3 mt-2 border-t border-default">
              <span class="text-lg font-bold metin-birincil">{{ t('teklifler.genelToplam') }}</span>
              <div class="text-right">
                <span class="text-xl font-black metin-birincil">{{ formatPara(hesaplananGenelToplam, form.paraBirimi) }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="formDialog = false"
        />
        <Button
          :label="duzenlemeModu ? t('teklifler.degisiklikleriKaydet') : t('teklifler.kaydet')"
          icon="pi pi-check"
          class="p-button-primary"
          :loading="kaydediliyor"
          @click="teklifKaydet"
        />
      </template>
    </AppDialog>

    <!-- TEKLİF MEKTUBU & PROFORMA ÖNİZLEME MODAL -->
    <AppDialog
      v-model:visible="onizlemeDialog"
      :header="t('teklifler.mektupBaslik')"
      width="980px"
      content-max-height="78vh"
    >
      <div
        id="teklif-mektubu-alani"
        class="teklif-mektup-kagit"
      >
        <div class="mektup-header flex justify-between items-start border-b pb-4 mb-4">
          <div>
            <h2 class="text-xl font-bold metin-birincil">
              {{ sirket?.ad || t('teklifler.ornekSirketAd') }}
            </h2>
            <p class="text-xs metin-soluk">
              {{ sirket?.adres || t('teklifler.ornekAdres') }}
            </p>
            <p class="text-xs metin-soluk">
              Tel: {{ sirket?.telefon || '0216 555 0000' }} | E-Posta: {{ sirket?.email || 'info@raspel.com' }}
            </p>
          </div>
          <div class="text-right">
            <h3 class="text-lg font-bold metin-birincil tracking-wider">
              {{ t('teklifler.satisTeklifi') }}
            </h3>
            <div class="text-xs metin-soluk mt-1">
              <strong>{{ t('teklifler.teklifNoLabel') }}</strong> {{ seciliTeklif?.teklifNo }}
            </div>
            <div
              v-if="seciliTeklif?.revizyonNo > 0"
              class="text-xs metin-soluk"
            >
              <strong>{{ t('teklifler.revizyon') }}</strong> {{ t('teklifler.rev') }}{{ seciliTeklif?.revizyonNo }}
            </div>
            <div class="text-xs metin-soluk">
              <strong>{{ t('teklifler.tarihLabel') }}</strong> {{ formatDate(seciliTeklif?.tarih) }}
            </div>
            <div
              v-if="seciliTeklif?.gecerlilikTarihi"
              class="text-xs metin-soluk"
            >
              <strong>{{ t('teklifler.gecerlilikLabel') }}</strong> {{ formatDate(seciliTeklif?.gecerlilikTarihi) }}
            </div>
          </div>
        </div>

        <div class="musteri-kutusu bg-secondary p-3 rounded mb-4 border">
          <span class="text-xs font-bold metin-ikincil block mb-1">{{ t('teklifler.sayin') }}</span>
          <div class="font-bold metin-birincil">
            {{ seciliTeklif?.cariHesapAdi || t('teklifler.musteri') }}
          </div>
          <div class="text-xs metin-ikincil">
            {{ seciliTeklif?.cariAdres || t('teklifler.adresGirilmedi') }}
          </div>
          <div class="text-xs metin-ikincil">
            {{ t('teklifler.vknTc') }} {{ seciliTeklif?.cariVergiNo || '-' }} | Tel: {{ seciliTeklif?.cariTelefon || '-' }}
          </div>
        </div>

        <table class="w-full text-xs mb-4 mektup-tablo">
          <thead>
            <tr class="bg-muted border-b border-t border-default">
              <th class="p-2 text-left">
                #
              </th>
              <th class="p-2 text-left">
                {{ t('teklifler.urunHizmet') }}
              </th>
              <th class="p-2 text-center">
                {{ t('teklifler.miktar') }}
              </th>
              <th class="p-2 text-right">
                {{ t('teklifler.birimFiyat') }}
              </th>
              <th class="p-2 text-center">
                {{ t('teklifler.isk') }}
              </th>
              <th class="p-2 text-center">
                {{ t('teklifler.kdv') }}
              </th>
              <th class="p-2 text-right">
                {{ t('teklifler.tutar') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="(k, idx) in seciliTeklif?.kalemler"
              :key="idx"
              class="border-b"
            >
              <td class="p-2">
                {{ idx + 1 }}
              </td>
              <td class="p-2">
                <strong>{{ k.stokKodu ? '[' + k.stokKodu + '] ' : '' }}</strong>{{ k.aciklama }}
              </td>
              <td class="p-2 text-center">
                {{ k.miktar }} {{ k.birim }}
              </td>
              <td class="p-2 text-right">
                {{ formatPara(k.birimFiyat, seciliTeklif?.paraBirimi) }}
              </td>
              <td class="p-2 text-center">
                {{ k.iskontoOrani ? '%' + k.iskontoOrani : '-' }}
              </td>
              <td class="p-2 text-center">
                %{{ k.kdvOrani }}
              </td>
              <td class="p-2 text-right font-semibold">
                {{ formatPara(k.tutar, seciliTeklif?.paraBirimi) }}
              </td>
            </tr>
          </tbody>
        </table>

        <div class="flex justify-between items-start mb-6">
          <div class="sartlar-alani w-7/12 text-xs">
            <h4 class="font-bold mb-1">
              {{ t('teklifler.kosullarSartlar') }}
            </h4>
            <ul class="list-disc pl-4 space-y-1 metin-ikincil">
              <li v-if="seciliTeklif?.teslimatSarti">
                <strong>{{ t('teklifler.teslimatLabel') }}</strong> {{ seciliTeklif.teslimatSarti }}
              </li>
              <li v-if="seciliTeklif?.odemeSarti">
                <strong>{{ t('teklifler.odemeLabel') }}</strong> {{ seciliTeklif.odemeSarti }}
              </li>
              <li v-if="seciliTeklif?.garantiSarti">
                <strong>{{ t('teklifler.garantiLabel') }}</strong> {{ seciliTeklif.garantiSarti }}
              </li>
              <li v-if="seciliTeklif?.notlar">
                <strong>{{ t('teklifler.notlarLabel') }}</strong> {{ seciliTeklif.notlar }}
              </li>
            </ul>
          </div>
          <div class="toplamlar-alani w-4/12 text-xs bg-secondary p-3 rounded border">
            <div class="flex justify-between py-1">
              <span>{{ t('teklifler.araToplam') }}</span>
              <span class="font-semibold">{{ formatPara(seciliTeklif?.araToplam, seciliTeklif?.paraBirimi) }}</span>
            </div>
            <div
              v-if="seciliTeklif?.iskontoTutari > 0"
              class="flex justify-between py-1 text-danger"
            >
              <span>{{ t('teklifler.iskonto', { n: seciliTeklif?.iskontoOrani }) }}</span>
              <span>-{{ formatPara(seciliTeklif?.iskontoTutari, seciliTeklif?.paraBirimi) }}</span>
            </div>
            <div class="flex justify-between py-1">
              <span>{{ t('teklifler.kdvToplami') }}</span>
              <span class="font-semibold">{{ formatPara(seciliTeklif?.kdv, seciliTeklif?.paraBirimi) }}</span>
            </div>
            <div class="flex justify-between py-2 border-t mt-1 font-bold text-sm metin-birincil">
              <span>{{ t('teklifler.genelToplam') }}</span>
              <span>{{ formatPara(seciliTeklif?.genelToplam, seciliTeklif?.paraBirimi) }}</span>
            </div>
          </div>
        </div>

        <div class="imza-kutulari grid grid-cols-2 gap-8 pt-4 border-t text-center text-xs">
          <div class="border p-4 rounded min-h-24 flex flex-col justify-between">
            <span class="font-bold metin-ikincil">{{ t('teklifler.hazirlayan') }}</span>
            <span class="metin-soluk">{{ t('teklifler.imzaKase') }}</span>
          </div>
          <div class="border p-4 rounded min-h-24 flex flex-col justify-between">
            <span class="font-bold metin-ikincil">{{ t('teklifler.onaylayan') }}</span>
            <span class="metin-soluk">{{ t('teklifler.onayTarihiImza') }}</span>
          </div>
        </div>
      </div>

      <template #footer>
        <SohbetBaglamButonu
          v-if="seciliTeklif?.id"
          tur="TEKLIF"
          :kayit-id="seciliTeklif.id"
          :label="t('teklifler.sohbetiAc')"
        />
        <Button
          :label="t('teklifler.whatsapp')"
          icon="pi pi-whatsapp"
          class="p-button-outlined"
          @click="whatsAppPaylas"
        />
        <Button
          :label="t('teklifler.yazdirPdf')"
          icon="pi pi-print"
          class="p-button-primary"
          @click="yazdirTeklif"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { unwrapList } from '../api/utils/unwrap.js'
import { teklifAPI, cariHesapAPI, stokAPI, sirketAPI, faturaAPI, sohbetEkAPI } from '../api/index.js'
import { formatCurrency, formatPara, formatDate, getLocalDateString } from '../utils/format.js'
import { kdvOrani, teklifOzet } from '../utils/faturaHesapla.js'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useI18n } from 'vue-i18n'
import CariUrunFiyatPaneli from '../components/CariUrunFiyatPaneli.vue'
import TeklifListesi from '../components/TeklifListesi.vue'
import SohbetBaglamButonu from '../components/sohbet/SohbetBaglamButonu.vue'
import AppDialog from '../components/AppDialog.vue'
import AppDatePicker from '../components/form/AppDatePicker.vue'
import IkincilListeHatasi from '../components/IkincilListeHatasi.vue'
import { useUrunFiyatlari } from '../composables/useUrunFiyatlari.js'

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
const router = useRouter()

/** Konuya bagli teklif sohbetini acar. */
const sohbetAc = async (teklif) => {
  if (teklif?.id == null) return
  try {
    const r = await sohbetEkAPI.baglamOdasi('TEKLIF', teklif.id)
    const odaId = r?.data?.id ?? r?.data?.odaId
    if (odaId == null) throw new Error('oda')
    router?.push({ path: '/sohbet', query: { oda: odaId } })
  } catch {
    toastBildirim.hata(t('common.islemBasarisiz'))
  }
}

const teklifler = ref([])
const cariHesaplar = ref([])
const stoklar = ref([])
const cariListeHatasi = ref(false)
const stokListeHatasi = ref(false)
const sirket = ref(null)
const yukleniyor = ref(false)
// Yukleme hatasi ayri tutulur; eskiden yalniz toast gosteriliyordu.
const yuklemeHatasi = ref(null)
const kaydediliyor = ref(false)

const formDialog = ref(false)
const duzenlemeModu = ref(false)
const onizlemeDialog = ref(false)
const seciliTeklif = ref(null)

// Govde sinifi, print kurallarini yalnizca teklif onizleme dialogu acikken
// devreye sokar; dialog kapaninca/temizlenince iz kalmaz.
watch(
  onizlemeDialog,
  (acik) => {
    if (typeof document === 'undefined' || !document.body) return
    document.body.classList.toggle('teklif-yazdirma-acik', !!acik)
  },
  { immediate: true }
)
onBeforeUnmount(() => {
  if (typeof document !== 'undefined' && document.body) {
    document.body.classList.remove('teklif-yazdirma-acik')
  }
})

const durumSecenekleri = computed(() => [
  { label: t('teklifler.durumTaslak'), value: 'TASLAK' },
  { label: t('teklifler.durumGonderildi'), value: 'GONDERILDI' },
  { label: t('teklifler.durumOnaylandi'), value: 'ONAYLANDI' },
  { label: t('teklifler.durumReddedildi'), value: 'REDDEDILDI' },
  { label: t('teklifler.durumSipariseDonustu'), value: 'SIPARISE_DONUSTU' },
  { label: t('teklifler.durumFaturalasti'), value: 'FATURALASTI' }
])

const varsayilanForm = {
  id: null,
  cariHesapId: null,
      tarih: getLocalDateString(),
  gecerlilikTarihi: '',
  durum: 'TASLAK',
  paraBirimi: 'TRY',
  iskontoOrani: 0,
  teslimatSarti: t('teklifler.ornekTeslimat'),
  odemeSarti: t('teklifler.ornekOdeme'),
  garantiSarti: t('teklifler.ornekGaranti'),
  notlar: '',
  kalemler: [
    { stokId: null, aciklama: '', miktar: 1, birim: 'Adet', birimFiyat: 0, iskontoOrani: 0, kdvOrani: 20, tutar: 0 }
  ]
}

const form = ref({ ...varsayilanForm })

onMounted(async () => {
  await Promise.all([
    teklifleriGetir(),
    cariHesaplariGetir(),
    stoklariGetir(),
    sirketBilgisiGetir()
  ])
})

const teklifleriGetir = async () => {
  yukleniyor.value = true
  yuklemeHatasi.value = null
  try {
    // Not: ilk 500 teklif gosterilir (liste ekrani); daha fazlasi icin sunucu sayfalamasi gerekir.
    const res = await teklifAPI.getAll({ size: 500 })
    teklifler.value = unwrapList(res)
  } catch (err) {
    // Sunucunun ham (genellikle Ingilizce) mesajini ekrana eklemeden
    // yerellestirilmis aciklama goster; liste bos durumundan ayrilir.
    yuklemeHatasi.value = err?.response?.data?.message || t('teklifler.tekliflerYuklenemedi')
    toast.add({ severity: 'error', summary: t('teklifler.hata'), detail: t('teklifler.tekliflerYuklenemedi'), life: 3000 })
  } finally {
    yukleniyor.value = false
  }
}

const cariHesaplariGetir = async () => {
  try {
    const res = await cariHesapAPI.getAll({ size: 500 })
    cariHesaplar.value = unwrapList(res)
    cariListeHatasi.value = false
  } catch {
    cariHesaplar.value = []
    cariListeHatasi.value = true
  }
}

const stoklariGetir = async () => {
  try {
    const res = await stokAPI.getAll({ size: 500 })
    stoklar.value = unwrapList(res)
    stokListeHatasi.value = false
  } catch {
    stoklar.value = []
    stokListeHatasi.value = true
  }
}

const sirketBilgisiGetir = async () => {
  try {
    const res = await sirketAPI.getAktif()
    sirket.value = res.data || null
  } catch {
    /* empty */
  }
}

// İstatistikler
const toplamTeklifSayisi = computed(() => teklifler.value.length)
const gonderilenTeklifSayisi = computed(() => teklifler.value.filter(t => t.durum === 'GONDERILDI' || t.durum === 'TASLAK').length)
const onaylananTeklifSayisi = computed(() => teklifler.value.filter(t => t.durum === 'ONAYLANDI').length)
const donusenHacim = computed(() =>
  teklifler.value
    .filter(t => t.durum === 'SIPARISE_DONUSTU' || t.durum === 'FATURALASTI')
    .reduce((acc, t) => acc + (t.genelToplam || 0), 0)
)



// Hesaplamalar (ortak faturaHesapla.js'e bağlı: KDV brüt üzerinden, iskonto KDV'yi etkilemez)
const hesaplananAraToplam = computed(() => {
  return teklifOzet(form.value.kalemler, form.value.iskontoOrani).araToplam
})

const hesaplananKdv = computed(() => {
  return teklifOzet(form.value.kalemler, form.value.iskontoOrani).kdv
})

const hesaplananGenelToplam = computed(() => {
  return teklifOzet(form.value.kalemler, form.value.iskontoOrani).genelToplam
})

const stokSecildi = (kalem) => {
  const s = stoklar.value.find(item => item.id === kalem.stokId)
  if (s) {
    kalem.aciklama = s.ad
    kalem.birimFiyat = s.fiyat || s.satisFiyati || 0
    kalem.birim = s.birim || 'Adet'
    kalem.kdvOrani = kdvOrani(s)
    kalemHesapla(kalem)
  }
  sonSeciliKalem.value = kalem
  cariUrunFiyatiYukle(kalem)
}

// Faz 2: secilen cariye bu urunun son satis fiyati
const cariUrunFiyati = ref(null)
const sonSeciliKalem = ref(null)

const cariUrunFiyatiYukle = async (kalem) => {
  cariUrunFiyati.value = null
  const cariId = form.value.cariHesapId
  if (!kalem?.stokId) {
    fiyatlariTemizle()
    return
  }
  const s = stoklar.value.find((item) => item.id === kalem.stokId)
  if (cariId) {
    try {
      const r = await faturaAPI.cariUrunFiyatGecmisi(cariId, kalem.stokId)
      cariUrunFiyati.value = r.data || null
    } catch {
      cariUrunFiyati.value = null
    }
  }
  await fiyatlariYukle(cariId, kalem.stokId, s?.fiyat || s?.satisFiyati)
}

const { secenekler: fiyatSecenekleri, yukle: fiyatlariYukle, temizle: fiyatlariTemizle } = useUrunFiyatlari()

const teklifCariFiyatUygula = (f) => {
  const kalem = sonSeciliKalem.value
  if (!kalem) return
  kalem.birimFiyat = f
  kalemHesapla(kalem)
}

const kalemHesapla = (kalem) => {
  const miktar = kalem.miktar || 0
  const fiyat = kalem.birimFiyat || 0
  const isk = kalem.iskontoOrani || 0
  const brut = miktar * fiyat
  const iskTutar = (brut * isk) / 100
  kalem.tutar = brut - iskTutar
}

const kalemEkle = () => {
  form.value.kalemler.push({
    stokId: null,
    aciklama: '',
    miktar: 1,
    birim: 'Adet',
    birimFiyat: 0,
    iskontoOrani: 0,
    kdvOrani: 20,
    tutar: 0
  })
}

const kalemSil = (idx) => {
  if (form.value.kalemler.length > 1) {
    form.value.kalemler.splice(idx, 1)
  }
}

const yeniTeklifAc = () => {
  duzenlemeModu.value = false
  form.value = JSON.parse(JSON.stringify(varsayilanForm))
  form.value.tarih = getLocalDateString()
  formDialog.value = true
}

const duzenle = (teklif) => {
  duzenlemeModu.value = true
  form.value = {
    id: teklif.id,
    cariHesapId: teklif.cariHesapId,
    tarih: teklif.tarih,
    gecerlilikTarihi: teklif.gecerlilikTarihi || '',
    durum: teklif.durum,
    paraBirimi: teklif.paraBirimi || 'TRY',
    iskontoOrani: teklif.iskontoOrani || 0,
    teslimatSarti: teklif.teslimatSarti || '',
    odemeSarti: teklif.odemeSarti || '',
    garantiSarti: teklif.garantiSarti || '',
    notlar: teklif.notlar || '',
    kalemler: (teklif.kalemler || []).map(k => ({ ...k }))
  }
  formDialog.value = true
}

const teklifKaydet = async () => {
  if (!form.value.cariHesapId) {
    toast.add({ severity: 'warn', summary: t('teklifler.eksikBilgi'), detail: t('teklifler.musteriSecinUyari'), life: 3000 })
    return
  }
  if (!form.value.kalemler || form.value.kalemler.length === 0) {
    toast.add({ severity: 'warn', summary: t('teklifler.eksikBilgi'), detail: t('teklifler.kalemAciklamaUyari'), life: 3000 })
    return
  }
  if (form.value.kalemler.some((k) => !k.aciklama || !String(k.aciklama).trim())) {
    toast.add({ severity: 'warn', summary: t('teklifler.eksikBilgi'), detail: t('teklifler.kalemAciklamaUyari'), life: 3000 })
    return
  }

  kaydediliyor.value = true
  try {
    if (duzenlemeModu.value) {
      await teklifAPI.update(form.value.id, form.value)
      toast.add({ severity: 'success', summary: t('teklifler.guncellendi'), detail: t('teklifler.teklifGuncellendi'), life: 3000 })
    } else {
      await teklifAPI.create(form.value)
      toast.add({ severity: 'success', summary: t('teklifler.olusturuldu'), detail: t('teklifler.teklifOlusturuldu'), life: 3000 })
    }
    formDialog.value = false
    await teklifleriGetir()
  } catch (err) {
    toast.add({ severity: 'error', summary: t('teklifler.hata'), detail: err?.response?.data?.message || t('teklifler.kaydedilemedi'), life: 3000 })
  } finally {
    kaydediliyor.value = false
  }
}

const silOnay = (teklif) => {
  confirm.require({
    message: t('teklifler.silOnay', { n: teklif.teklifNo }),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.delete'), severity: 'danger', size: 'small' },
    accept: async () => {
      try {
        await teklifAPI.delete(teklif.id)
        toast.add({ severity: 'success', summary: t('teklifler.silindi'), detail: t('teklifler.teklifSilindi'), life: 3000 })
        await teklifleriGetir()
      } catch (err) {
        toast.add({ severity: 'error', summary: t('teklifler.hata'), detail: err?.response?.data?.message || t('common.islemBasarisiz'), life: 3000 })
      }
    }
  })
}

const revizyonOlustur = (teklif) => {
  confirm.require({
    message: t('teklifler.revizyonOnay', { n: teklif.teklifNo, r: teklif.revizyonNo + 1 }),
    header: t('common.onayla'),
    icon: 'pi pi-question-circle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.onayla'), severity: 'primary', size: 'small' },
    accept: async () => {
      try {
        await teklifAPI.revizyonOlustur(teklif.id)
        toast.add({ severity: 'success', summary: t('teklifler.revizyonOlusturuldu'), detail: t('teklifler.revizyonHazirlandi'), life: 3000 })
        await teklifleriGetir()
      } catch (err) {
        toast.add({ severity: 'error', summary: t('teklifler.hata'), detail: err?.response?.data?.message || t('common.islemBasarisiz'), life: 3000 })
      }
    }
  })
}

const sipariseDonustur = (teklif) => {
  confirm.require({
    message: t('teklifler.siparisOnay', { n: teklif.teklifNo }),
    header: t('common.onayla'),
    icon: 'pi pi-question-circle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.onayla'), severity: 'primary', size: 'small' },
    accept: async () => {
      try {
        const res = await teklifAPI.sipariseDonustur(teklif.id)
        toast.add({ severity: 'success', summary: t('teklifler.donusturuldu'), detail: t('teklifler.siparisKaydedildi', { n: res.data?.siparisNo }), life: 3500 })
        await teklifleriGetir()
      } catch (err) {
        toast.add({ severity: 'error', summary: t('teklifler.hata'), detail: err?.response?.data?.message || t('common.islemBasarisiz'), life: 3000 })
      }
    }
  })
}

const faturayaDonustur = (teklif) => {
  confirm.require({
    message: t('teklifler.faturaOnay', { n: teklif.teklifNo }),
    header: t('common.onayla'),
    icon: 'pi pi-question-circle',
    rejectProps: { label: t('common.vazgec'), severity: 'secondary', outlined: true, size: 'small' },
    acceptProps: { label: t('common.onayla'), severity: 'primary', size: 'small' },
    accept: async () => {
      try {
        const res = await teklifAPI.faturayaDonustur(teklif.id)
        toast.add({ severity: 'success', summary: t('teklifler.faturalasti'), detail: t('teklifler.faturaKesildi', { n: res.data?.faturaNumarasi }), life: 3500 })
        await teklifleriGetir()
      } catch (err) {
        toast.add({ severity: 'error', summary: t('teklifler.hata'), detail: err?.response?.data?.message || t('common.islemBasarisiz'), life: 3000 })
      }
    }
  })
}

const onizlemeAc = (teklif) => {
  seciliTeklif.value = teklif
  onizlemeDialog.value = true
}

const yazdirTeklif = () => {
  window.print()
}

const whatsAppPaylas = () => {
  if (!seciliTeklif.value) return
  const tek = seciliTeklif.value
  const metin = t('teklifler.whatsappMesaj', {
    ad: tek.cariHesapAdi || t('teklifler.musterimiz'),
    no: tek.teklifNo,
    tutar: formatCurrency(tek.genelToplam),
    birim: tek.paraBirimi || 'TRY'
  })
  window.open(`https://wa.me/?text=${encodeURIComponent(metin)}`, '_blank')
}
</script>

<style scoped>
.sayfa-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}
.istatistik-kart {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 8px color-mix(in srgb, var(--black) 3%, transparent);
}
.kart-ikon {
  width: 46px;
  height: 46px;
  border-radius: var(--radius-lg);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-2xl);
}
.kart-toplam .kart-ikon { background: var(--accent-soft); color: var(--accent-text); }
.kart-bekleyen .kart-ikon { background: color-mix(in srgb, var(--amber-500) 10%, transparent); color: var(--warning-text); }
.kart-onayli .kart-ikon { background: color-mix(in srgb, var(--emerald-500) 10%, transparent); color: var(--success-text); }
.kart-donusen .kart-ikon { background: color-mix(in srgb, var(--violet-500) 10%, transparent); color: var(--purple); }

.kart-icerik {
  display: flex;
  flex-direction: column;
}
.kart-etiket {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.kart-deger {
  font-size: var(--font-2xl);
  font-weight: 700;
  color: var(--text-primary);
}

.chip-btn.aktif {
  background: var(--primary-color, var(--accent));
  color: var(--accent-contrast, var(--teal-975));
  border-color: var(--primary-color, var(--accent));
}


.kalem-tablosu {
  border-collapse: collapse;
}
.kalem-tablosu th {
  background: color-mix(in srgb, var(--black) 3%, transparent);
  padding: 8px;
  font-size: var(--font-xs);
  text-align: left;
  border-bottom: 2px solid var(--border);
}
.kalem-tablosu td {
  padding: 6px 8px;
  border-bottom: 1px solid var(--border);
}

.teklif-mektup-kagit {
  background: var(--white);
  color: var(--gray-800);
  padding: 24px;
  border-radius: var(--radius-md);
  /* Kagit kendi "ink" renklerini tanimlar; koyu temada da okunur kalir. */
  --text-primary: var(--slate-900);
  --text-secondary: var(--slate-600);
  --text-muted: var(--slate-500);
  --bg-secondary: var(--slate-100);
  --bg-muted: var(--slate-100);
  --border: var(--slate-200);
  print-color-adjust: exact;
  -webkit-print-color-adjust: exact;
}
.mektup-tablo th {
  font-size: var(--font-xs);
}
.mektup-tablo td {
  padding: 8px;
}

/* Kalem editor satiri (tasmasiz grid) */
.teklif-kalem-satir {
  position: relative;
  padding: 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  transition: border-color var(--dur-fast, 0.15s) ease;
}
.teklif-kalem-satir:hover {
  border-color: var(--accent-border);
}
.teklif-kalem-grid {
  display: grid;
  grid-template-columns:
    minmax(0, 2.4fr) minmax(0, 2.4fr) minmax(0, 1fr)
    minmax(0, 1.2fr) minmax(0, 1.5fr) minmax(0, 1fr)
    minmax(0, 1fr) minmax(0, 1.5fr);
  gap: 10px;
  align-items: end;
}
.tk-alan {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.tk-etiket {
  font-size: var(--font-xs);
  text-transform: uppercase;
  font-weight: 700;
  color: var(--text-muted);
  margin-bottom: 4px;
}
.tk-sag {
  text-align: right;
}
.tk-orta {
  text-align: center;
}
.tk-tutar-deger {
  font-weight: 700;
  font-size: var(--font-md);
  text-align: right;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
  padding-bottom: 6px;
}
.tk-sil {
  position: absolute;
  top: -8px;
  right: -8px;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: 1px solid var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all var(--dur-fast, 0.15s) ease;
}
.tk-sil:hover {
  background: var(--danger);
  color: var(--white);
}
@media (max-width: 1100px) {
  .teklif-kalem-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 640px) {
  .teklif-kalem-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>

<style>
/* Teklif mektubu/proforma yazdirmasi. Dialog body'ye teleport edildigi icin
   scoped CSS dialog kabuguna ulasamaz; kurallar body sinifiyla sinirlanir.
   Govde sinifi yalnizca onizleme dialogu acikken eklenir. */
@media print {
  @page {
    size: A4;
    margin: 10mm;
  }
  body.teklif-yazdirma-acik #app,
  body.teklif-yazdirma-acik .p-toast { display: none !important; }
  body.teklif-yazdirma-acik .p-dialog-mask:not(:has(#teklif-mektubu-alani)) {
    display: none !important;
  }
  body.teklif-yazdirma-acik .p-dialog-mask {
    position: static !important;
    inset: auto !important;
    display: block !important;
    width: auto !important;
    height: auto !important;
    max-height: none !important;
    margin: 0 !important;
    padding: 0 !important;
    overflow: visible !important;
    background: transparent !important;
    backdrop-filter: none !important;
    pointer-events: auto !important;
    z-index: auto !important;
  }
  body.teklif-yazdirma-acik .p-dialog {
    position: static !important;
    inset: auto !important;
    display: block !important;
    width: 100% !important;
    max-width: none !important;
    height: auto !important;
    max-height: none !important;
    margin: 0 !important;
    padding: 0 !important;
    border: none !important;
    border-radius: 0 !important;
    box-shadow: none !important;
    overflow: visible !important;
    background: transparent !important;
    transform: none !important;
  }
  body.teklif-yazdirma-acik .p-dialog-header,
  body.teklif-yazdirma-acik .p-dialog-footer { display: none !important; }
  body.teklif-yazdirma-acik .p-dialog-content {
    display: block !important;
    height: auto !important;
    max-height: none !important;
    margin: 0 !important;
    padding: 0 !important;
    overflow: visible !important;
    flex: none !important;
    border: none !important;
    background: transparent !important;
  }
  body.teklif-yazdirma-acik .app-dialog-icerik {
    display: block !important;
    height: auto !important;
    overflow: visible !important;
    gap: 0 !important;
  }
  body.teklif-yazdirma-acik #teklif-mektubu-alani {
    position: static !important;
    width: 100% !important;
    max-width: none !important;
    margin: 0 !important;
    padding: 0 !important;
    background: var(--print-bg) !important;
    color: var(--print-text) !important;
    box-shadow: none !important;
    transform: none !important;
    print-color-adjust: exact;
    -webkit-print-color-adjust: exact;
  }
  /* Kalem tablosu basliklari tekrar etsin, satirlar bolunmesin. */
  body.teklif-yazdirma-acik #teklif-mektubu-alani thead {
    display: table-header-group;
  }
  body.teklif-yazdirma-acik #teklif-mektubu-alani tr {
    break-inside: avoid;
  }
}
</style>
