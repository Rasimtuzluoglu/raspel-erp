<template>
  <div
    ref="listeRef"
    class="pos-bolum sepet-bolum"
  >
    <div class="pos-bolum-baslik sepet-baslik">
      <button
        type="button"
        class="sepet-baslik-toggle"
        :aria-expanded="acik"
        @click="$emit('toggle')"
      >
        {{ t('hizliSatis.siparisOzeti', { n: sepet ? sepet.length : 0 }) }}
      </button>
      <div class="sepet-baslik-btnler">
        <Button
          v-if="sepet && sepet.length"
          icon="pi pi-save"
          class="p-button-rounded p-button-text p-button-sm"
          :title="t('hizliSatis.sepetiKaydet')"
          :aria-label="t('hizliSatis.sepetiKaydet')"
          @click="$emit('kaydet')"
        />
        <Button
          v-if="kayitliSepetVar && sepet.length === 0"
          icon="pi pi-folder-open"
          class="p-button-rounded p-button-text p-button-sm"
          :title="t('hizliSatis.kayitliSepetiYukle')"
          :aria-label="t('hizliSatis.kayitliSepetiYukle')"
          @click="$emit('yukle')"
        />
        <Button
          v-if="sepet && sepet.length"
          :label="t('hizliSatis.temizle')"
          icon="pi pi-trash"
          severity="danger"
          size="small"
          @click.stop="$emit('temizle')"
        />
        <button
          type="button"
          class="katlanir-ikon-btn"
          :aria-expanded="acik"
          :title="acik ? t('hizliSatis.bolumKapat') : t('hizliSatis.bolumAc')"
          :aria-label="acik ? t('hizliSatis.bolumKapat') : t('hizliSatis.bolumAc')"
          @click="$emit('toggle')"
        >
          <i
            class="pi katlanir-ok"
            :class="acik ? 'pi-chevron-down' : 'pi-chevron-right'"
          />
        </button>
      </div>
    </div>
    <div
      v-if="geriAlSepet"
      class="geri-al-bar"
    >
      <span><i class="pi pi-trash" /> {{ t('hizliSatis.sepetTemizlendi') }}</span>
      <button
        type="button"
        @click="$emit('geri-al')"
      >
        <i class="pi pi-undo" /> {{ t('hizliSatis.geriAl') }}
      </button>
    </div>
    <!-- Satir geri al: adet degisikligi satiri silmedi; mesaj ve ikon moda
         gore degisir (miktar / cogalt / sil). -->
    <div
      v-if="geriAlSatir"
      class="geri-al-bar"
    >
      <span><i :class="geriAlSatirIkonu" /> {{ geriAlSatirMetni }}</span>
      <button
        type="button"
        @click="$emit('satir-geri-al')"
      >
        <i class="pi pi-undo" /> {{ t('hizliSatis.geriAl') }}
      </button>
    </div>
    <div
      v-show="acik"
      class="sepet-icerik"
    >
      <div
        v-if="sepet && sepet.length === 0"
        class="sepet-bos"
      >
        <i class="pi pi-shopping-cart" />
        <p>{{ t('hizliSatis.sepeteUrunEkle') }}</p>
        <small>{{ t('hizliSatis.sepeteUrunEkleIpucu') }}</small>
      </div>
      <div
        v-for="(item, idx) in sepet"
        :key="item.uid || 'satir-' + idx + '-' + item.id"
        class="sepet-item"
        :class="{ 'aktif-satir': aktifSatir === idx, 'yeni-satir': vurguluId === item.id, 'surukleniyor': suruklenenIdx === idx }"
        @click="$emit('satir-sec', idx)"
        @dragover.prevent="$emit('surukleme-uzerine', idx)"
        @drop.prevent="$emit('surukleme-birak', idx)"
      >
        <!-- Satir iki bolgeye ayrilir: ust satır kimlik + tutar, alt satır
             barkod + miktar/fiyat kontrolleri. Boylece uzun urun adlarinda
             tutar ve sil dugmesi hicbir zaman tasmaz/sikismaz. -->
        <div class="sepet-ust">
          <span
            class="sepet-tutamac"
            draggable="true"
            :title="t('hizliSatis.siralaTutamac')"
            @dragstart="$emit('surukleme-basla', idx)"
            @dragend="$emit('surukleme-bitir')"
          ><i class="pi pi-bars" /></span>
          <!-- Urun adı tıklanabilir: yanlış ürün seçildiyse satır silinip
               yeniden eklenmeden DEĞİŞTİRİLEBİLİR (miktar ve fiyat tipi korunur).
               Önceden düz bir `<span>` idi, düzeltmek için sil+ekle gerekiyordu. -->
          <button
            type="button"
            class="sepet-ad sepet-ad-degistir"
            :title="t('hizliSatis.uruniDegistir')"
            @click.stop="$emit('urun-degistir-ac', idx)"
          >
            <!-- Metin ayri bir <span> icinde: satir sayisi siniri
                 (-webkit-line-clamp) <button> uzerinde calismiyordu, bu yuzden
                 uzun urun adlari satir yuksekligini sinirsiz buyutuyordu. -->
            <span class="sepet-ad-metin">{{ item.ad }}</span>
            <i class="pi pi-pencil urun-degistir-ikon" />
          </button>
          <span class="sepet-tutar">{{ formatCurrency(item.miktar * item.fiyat) }}</span>
          <!-- Satır eylemleri (Düzenle / Çoğalt / Sil). `SatirEylemleri`
               zaten bu üç işlemi sunuyor ve 9 testi var; POS'a bağlanmadığı için
               çoğaltma yalnızca klavyeden `D` ile mümkündü. -->
          <SatirEylemleri
            :gorunur="{ duzenle: true, cogalt: true, sil: false }"
            :items="satirEylemMenusu(idx)"
            @duzenle="$emit('urun-degistir-ac', idx)"
            @cogalt="$emit('cogalt', idx)"
          />
          <button
            type="button"
            class="sepet-sil"
            :title="t('hizliSatis.kaldir')"
            :aria-label="t('hizliSatis.kaldir')"
            @click="$emit('sil', idx)"
          >
            <i class="pi pi-times" />
          </button>
        </div>
        <div class="sepet-kontroller">
          <span
            class="sepet-kod"
            :title="item.barkod || item.stokKodu"
          >{{ item.barkod || item.stokKodu }}</span>
          <span
            v-if="item.terazi"
            class="sepet-terazi-rozet"
            :title="item.terazi.plu ? `PLU ${item.terazi.plu}` : t('hizliSatis.teraziSatiri')"
          >
            <i
              class="pi pi-sliders-h"
              aria-hidden="true"
            />
            {{ t('hizliSatis.teraziSatiri') }}
            <template v-if="item.terazi.plu"> · {{ item.terazi.plu }}</template>
          </span>
          <div class="sepet-adet-grup">
            <!-- ADET: buton, girdi ve klavye TEK yoldan gider. Bilesen
                 kendi adedini degistirmez; ust taraf (`miktarDegistir`)
                 dogrular, stok tavanini uygular ve geri al penceresini yazar.
                 Uygulanamayan bir degisiklik reddedilirse girdi eski
                 degerine doner ve kirmiziya boyanir; boylece "yazdigim deger
                 kaydedilmedi" durumu gorunur olur. -->
            <div
              v-if="urunDegistirSatir === idx"
              class="sepet-urun-degistir"
              @click.stop
            >
              <AutoComplete
                v-model="urunDegistirGirdi"
                :suggestions="urunOnerileri"
                option-label="ad"
                :placeholder="t('hizliSatis.urunDegistirArama')"
                class="w-full"
                :min-length="2"
                :force-selection="false"
                :panel-style="URUN_PANEL_STILI"
                :scroll-height="'320px'"
                autofocus
                @complete="$emit('urun-degistir-ara', $event)"
                @option-select="(e) => $emit('urun-degistir-sec', { idx, urun: e.value })"
              >
                <!-- REDTEAM/Faz2.2: `dropdown` oku kaldirildi; `min-length="2"`
                     ile birlikte panel acilip aninda kendini kapatiyordu
                     (bos sorgu -> liste bosalir -> PrimeVue hide()). Detay:
                     HizliSatis.vue AutoComplete yorumu. -->
                <template #option="slotProps">
                  <div class="urun-oneri">
                    <span class="urun-oneri-ad">{{ slotProps.option.ad }}</span>
                    <span class="urun-oneri-kod">{{ slotProps.option.stokKodu || slotProps.option.barkod || '' }}</span>
                    <span class="urun-oneri-fiyat">{{ formatCurrency(slotProps.option.satisFiyati || slotProps.option.fiyat) }}</span>
                  </div>
                </template>
              </AutoComplete>
              <button
                type="button"
                class="urun-degistir-vazgec"
                :title="t('common.cancel')"
                :aria-label="t('common.cancel')"
                @click="$emit('urun-degistir-vazgec')"
              >
                <i class="pi pi-times" />
              </button>
            </div>
            <span
              v-else-if="item.terazi?.miktarKilitli"
              class="sepet-miktar-kilitli"
              :title="t('hizliSatis.teraziKilidi')"
            >{{ item.miktar }} {{ item.birim }}</span>
            <PosAdetGirisi
              v-else
              :miktar="item.miktar"
              :stok-miktari="item.stokMiktari"
              :birim="item.birim"
              @azalt="$emit('miktar-azalt', idx)"
              @artir="$emit('miktar-artir', idx)"
              @commit="$emit('miktar-degistir', { idx, miktar: $event })"
            />
          </div>
          <AppSelect
            v-model="item.fiyatTipi"
            class="fiyat-tip-select"
            :options="item.fiyatlar"
            option-label="ad"
            option-value="ad"
            :disabled="item.terazi?.fiyatKilitli"
            :title="item.terazi?.fiyatKilitli ? t('hizliSatis.teraziKilidi') : item.fiyatTipi"
            :aria-label="t('hizliSatis.fiyatTipi')"
            @change="$emit('fiyat-tipi-degisti', item)"
          />
          <span
            v-if="item.fiyatManuel"
            class="sepet-manuel-rozet"
            data-test="sepet-manuel-rozet"
            :title="t('hizliSatis.fiyatManuel')"
          >
            <i
              class="pi pi-pencil"
              aria-hidden="true"
            />
            {{ t('hizliSatis.manuelRozet') }}
          </span>
          <!-- Birim fiyat: `type=text` + inputmode=decimal Turkce virgul girisini
               destekler. Deger dogrudan prop'a yazilmaz; odak/Enter/blur'da
               `fiyat-degisti` yayilir ve ust taraf (`fiyatDegistir`) dogrular. -->
          <input
            :value="fiyatGirdiDegeri(item, idx)"
            type="text"
            inputmode="decimal"
            enterkeyhint="done"
            class="fiyat-giris-input"
            :class="{ 'fiyat-giris-input--manuel': item.fiyatManuel }"
            :readonly="item.terazi?.fiyatKilitli"
            :disabled="item.terazi?.fiyatKilitli"
            :aria-label="t('hizliSatis.birimFiyati')"
            :title="item.terazi?.fiyatKilitli ? t('hizliSatis.teraziKilidi') : t('hizliSatis.birimFiyati')"
            @focus="$event.target.select()"
            @input="fiyatGirdisiDegisti(idx, $event)"
            @change="fiyatCommit(idx)"
            @blur="fiyatCommit(idx)"
            @keydown.enter.prevent="fiyatCommit(idx); $event.target.blur()"
            @keydown.esc.prevent="fiyatVazgec(idx, $event)"
          >
        </div>
        <div
          v-if="item.sonAldigiFiyat"
          class="sepet-son-alis"
        >
          <i class="pi pi-history" />
          {{ musteriAdi || $t('hizliSatis.musteri') }} {{ $t('hizliSatis.sonAlisOncesi') }}
          <strong>{{ formatCurrency(item.sonAldigiFiyat) }}</strong>
          {{ item.sonAldigiTarih ? '(' + formatDate(item.sonAldigiTarih) + ')' : '' }} {{ $t('hizliSatis.sonAlisSonrasi') }}
        </div>
      </div>
      <!-- Kupon / hediye ceki / uygulanan kampanyalar. Manuel indirim alani
           asagida aynen korunur. -->
      <PosKampanyaBolumu
        v-if="sepet && sepet.length"
        :kupon-kodu="kuponKodu"
        :hediye-ceki-kodu="hediyeCekiKodu"
        :kampanyalar="kampanyalar"
        :kupon-sonuc="kuponSonuc"
        :hediye-ceki-sonuc="hediyeCekiSonuc"
        :onizleme-durumu="onizlemeDurumu"
        @update:kupon-kodu="$emit('update:kuponKodu', $event)"
        @update:hediye-ceki-kodu="$emit('update:hediyeCekiKodu', $event)"
        @kupon-uygula="$emit('kupon-uygula')"
        @kupon-temizle="$emit('kupon-temizle')"
        @hediye-ceki-uygula="$emit('hediye-ceki-uygula')"
        @hediye-ceki-temizle="$emit('hediye-ceki-temizle')"
      />
      <hr class="ozet-ayrac">
      <button
        type="button"
        class="ozet-detay-btn"
        :aria-expanded="detayAcik"
        @click="$emit('detay-toggle')"
      >
        <i
          class="pi katlanir-ok"
          :class="detayAcik ? 'pi-chevron-down' : 'pi-chevron-right'"
        />
        {{ detayAcik ? t('hizliSatis.detayGizle') : t('hizliSatis.detayGoster') }}
      </button>
      <div
        v-show="detayAcik"
        class="ozet-satir"
      >
        <span>{{ t('hizliSatis.toplamFt3') }}</span>
        <span>{{ toplamFt3.toFixed(2) }} ft³</span>
      </div>
      <div class="ozet-satir ozet-indirim-satir">
        <span>{{ t('hizliSatis.indirim') }}</span>
        <div class="ozet-indirim">
          <!-- `allow-empty` KAPALI: aktif segmente (₺/% ) tekrar tiklamak
               secimi temizliyor, geriye ne simge ne yuzde secili kaliyordu;
               hesaplama sessizce "tutar" varsayimina dusuyordu. Secim artik
               her zaman dolu (kullanici icin de, ekran okuyucu icin de). -->
          <AppSegment
            :model-value="indirimTipi"
            :options="indirimTipleri"
            boyut="md"
            :allow-empty="false"
            :aria-etiketi="t('hizliSatis.indirim')"
            @update:model-value="$emit('update:indirimTipi', $event)"
          />
          <InputNumber
            :input-id="indirimGirdiId"
            :model-value="indirimDegeri"
            :min="0"
            :max="indirimTipi === 'yuzde' ? 100 : toplam"
            :suffix="indirimTipi === 'yuzde' ? '%' : ' ₺'"
            class="indirim-input"
            @update:model-value="$emit('update:indirimDegeri', $event)"
          />
          <label
            class="sr-only"
            :for="indirimGirdiId"
          >{{ t('hizliSatis.indirim') }}</label>
        </div>
      </div>
      <div
        v-if="kampanyaIndirimi > 0 || kampanyalar.length"
        class="ozet-satir ozet-kampanya-satir"
      >
        <span>{{ t('hizliSatis.kampanyaIndirimi') }}</span>
        <span class="ozet-ek-indirim">-{{ formatCurrency(kampanyaIndirimi) }}</span>
      </div>
      <div
        v-if="hediyeCekiTutari > 0 || (hediyeCekiKodu && hediyeCekiKodu.trim())"
        class="ozet-satir ozet-hediye-satir"
      >
        <span>
          {{ t('hizliSatis.hediyeCekiTutari') }}
          <template v-if="hediyeCekiKodu && hediyeCekiKodu.trim()"> · {{ hediyeCekiKodu.trim() }}</template>
        </span>
        <span class="ozet-ek-indirim">-{{ formatCurrency(hediyeCekiTutari) }}</span>
      </div>
      <div
        v-if="maksimumPuan > 0"
        class="ozet-satir ozet-puan-satir"
      >
        <span class="ozet-puan-etiket">
          {{ t('hizliSatis.puanKullan') }}
          <small class="ozet-puan-ipucu">{{ t('hizliSatis.puanKullanilabilir', { puan: maksimumPuan }) }}</small>
        </span>
        <div class="ozet-puan-girdi">
          <InputNumber
            :input-id="puanGirdiId"
            :model-value="sadakatKullanPuan"
            :min="0"
            :max="maksimumPuan"
            :min-fraction-digits="0"
            :max-fraction-digits="0"
            :show-buttons="false"
            :suffix="' ' + t('hizliSatis.puanKisa')"
            class="puan-input"
            @update:model-value="$emit('update:sadakatKullanPuan', $event ?? 0)"
          />
          <label
            class="sr-only"
            :for="puanGirdiId"
          >{{ t('hizliSatis.puanKullan') }}</label>
          <span
            v-if="puanIndirimi > 0"
            class="ozet-ek-indirim"
          >-{{ formatCurrency(puanIndirimi) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
// Modul kapsaminda sayac: her panel ornegine benzersiz id verir.
let indirimSayaci = 0
let puanSayaci = 0
</script>

<script setup>
import { computed, reactive, ref, onMounted, nextTick, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatCurrency, formatDate } from '../utils/format.js'
import SatirEylemleri from './SatirEylemleri.vue'
import PosAdetGirisi from './PosAdetGirisi.vue'
import PosKampanyaBolumu from './PosKampanyaBolumu.vue'
import AppSegment from './AppSegment.vue'
import AppSelect from './form/AppSelect.vue'

// REDTEAM/Faz2.2: SABIT referans; her render'da yeni obje olusturmak panelin
// genisliginin ilk tuşta ziplamasına yol açıyordu (bkz. HizliSatis.vue).
const URUN_PANEL_STILI = Object.freeze({ minWidth: '380px' })

// Indirim girdisi icin benzersiz id: ayni sayfada birden fazla panel olsa da
// <label for> eslesmesi bozulmaz (Vue 3.3'te useId yok).
const indirimGirdiId = `pos-indirim-${(indirimSayaci += 1)}`
const puanGirdiId = `pos-puan-${(puanSayaci += 1)}`

const props = defineProps({
  sepet: { type: Array, required: true },
  acik: { type: Boolean, default: true },
  aktifSatir: { type: Number, default: -1 },
  vurguluId: { type: [Number, String, null], default: null },
  /** Ürün değiştirme seçicisi hangi satır için açık (-1 = kapalı). */
  urunDegistirSatir: { type: Number, default: -1 },
  urunOnerileri: { type: Array, default: () => [] },
  suruklenenIdx: { type: Number, default: -1 },
  geriAlSepet: { type: Boolean, default: false },
  geriAlSatir: { type: Boolean, default: false },
  /** Satir geri alma modu: 'sil' | 'miktar' | 'cogalt' */
  geriAlSatirMod: { type: String, default: 'sil' },
  kayitliSepetVar: { type: Boolean, default: false },
  detayAcik: { type: Boolean, default: false },
  toplamFt3: { type: Number, default: 0 },
  toplam: { type: Number, default: 0 },
  musteriAdi: { type: String, default: '' },
  indirimTipi: { type: String, default: 'tutar' },
  indirimDegeri: { type: Number, default: 0 },
  indirimTipleri: { type: Array, default: () => [] },
  // Kampanya / kupon / hediye ceki (onizleme `HizliSatis` -> `usePosKampanya`)
  kuponKodu: { type: String, default: '' },
  hediyeCekiKodu: { type: String, default: '' },
  kampanyalar: { type: Array, default: () => [] },
  kampanyaIndirimi: { type: Number, default: 0 },
  hediyeCekiTutari: { type: Number, default: 0 },
  kuponSonuc: { type: Object, default: null },
  hediyeCekiSonuc: { type: Object, default: null },
  onizlemeDurumu: { type: String, default: 'bos' },
  /** Musterinin kullanilabilir puanindan ve toplamdan sinirlanmis ust sinir. */
  maksimumPuan: { type: Number, default: 0 },
  sadakatKullanPuan: { type: Number, default: 0 }
})

const emit = defineEmits([
  'toggle', 'kaydet', 'yukle', 'temizle', 'geri-al', 'satir-geri-al',
  'sil', 'cogalt', 'miktar-azalt', 'miktar-artir', 'miktar-degistir', 'satir-sec', 'urun-degistir-ac',
  'urun-degistir-ara', 'urun-degistir-sec', 'urun-degistir-vazgec',
  'surukleme-basla', 'surukleme-uzerine', 'surukleme-birak', 'surukleme-bitir',
  'fiyat-tipi-degisti', 'fiyat-degisti', 'detay-toggle', 'adedi-sifirla',
  'update:indirimTipi', 'update:indirimDegeri',
  'update:hediyeCekiKodu', 'update:sadakatKullanPuan',
  'update:kuponKodu',
  'kupon-uygula', 'kupon-temizle', 'hediye-ceki-uygula', 'hediye-ceki-temizle'
])

const { t } = useI18n()
const listeRef = ref(null)

const puanIndirimi = computed(() =>
  Math.min(Math.max(0, Math.floor(Number(props.sadakatKullanPuan) || 0)), props.maksimumPuan)
)

// Satir geri al barinin mesaji/ikonu moda gore degisir; adet duzenlemesi
// "Satir kaldirildi" gostermemeli (satir yerinde kalir).
const geriAlSatirMetni = computed(() => {
  if (props.geriAlSatirMod === 'miktar') return t('hizliSatis.miktarGuncellendi')
  if (props.geriAlSatirMod === 'cogalt') return t('hizliSatis.satirCogaltildi')
  return t('hizliSatis.satirKaldirildi')
})
const geriAlSatirIkonu = computed(() => {
  if (props.geriAlSatirMod === 'miktar') return 'pi pi-pencil'
  if (props.geriAlSatirMod === 'cogalt') return 'pi pi-copy'
  return 'pi pi-minus-circle'
})

// Satır eylem menüsü. `SatirEylemleri` `duzenle`/`cogalt`/`sil` olaylarını ayrı
// ayrı yayar; `sil` için panelde zaten ayrı bir ✕ düğmesi var (daha erişilebilir),
// bu yüzden menüde gizliyoruz (`gorunur.sil = false`). Menüye eklenen tek özel
// eylem "adedi sıfırla"dır: miktar alanına tıklamadan adedi 1'e indirir.
const satirEylemMenusu = (idx) => [
  {
    etiket: t('hizliSatis.adediSifirla'),
    ikon: 'pi pi-undo',
islem: () => emit('adedi-sifirla', idx)
  }
]

// --- Birim fiyat girdisi (taslak + commit) --------------------------------
// Kullanici yazarken prop (`item.fiyat`) degistirilmez; taslak satir indeksinde
// tutulur. Enter / change / blur tek noktadan `fiyat-degisti` yayar; ust taraf
// gecersiz degeri reddederse girdi prop degerine geri doner. Boylece ayni
// degerin Enter sonrasi blur'da ikinci kez yayilmasi da engellenir.
const fiyatTaslaklari = reactive({})
const taslakVar = (idx) => Object.prototype.hasOwnProperty.call(fiyatTaslaklari, idx)
const fiyatGirdiDegeri = (item, idx) => (taslakVar(idx) ? fiyatTaslaklari[idx] : item.fiyat)
const fiyatGirdisiDegisti = (idx, olay) => {
  fiyatTaslaklari[idx] = olay?.target?.value ?? ''
}
const fiyatCommit = (idx) => {
  if (!taslakVar(idx)) return
  const ham = fiyatTaslaklari[idx]
  delete fiyatTaslaklari[idx]
  emit('fiyat-degisti', { idx, fiyat: ham })
}
const fiyatVazgec = (idx, olay) => {
  delete fiyatTaslaklari[idx]
  const satir = props.sepet?.[idx]
  if (olay?.target && satir) olay.target.value = satir.fiyat
}

// Sepette ürün değiştirme seçicisinin arama girdisi (satır bazında değil, tek seferlik).
// Model SECILEN URUN NESNESINI tutar (`option-label="ad"` bu yuzden eslesir);
// secici kapandiginda sifirlanir ki baska satirda/acilista eski secim gorunmesin.
const urunDegistirGirdi = ref(null)

watch(
  () => props.urunDegistirSatir,
  (satir) => {
    if (satir < 0) urunDegistirGirdi.value = null
  }
)

// Klavye ile aktif satira kaydirma icin liste elemani disariya acilir.
defineExpose({ listeRef })

onMounted(() => nextTick(() => {}))
</script>

<style scoped>
.ozet-ek-indirim {
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
  color: var(--success-text);
  white-space: nowrap;
}

/* Urun adi: 3 satir siniri <span> uzerinde uygulanir. `-webkit-line-clamp`
   <button> elemaninda calismiyordu (hesaplanan display `flow-root`), bu yuzden
   uzun adlar satir yuksekligini sinirsiz buyutuyordu. */
.sepet-ad-metin {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
  line-clamp: 3;
  overflow: hidden;
  overflow-wrap: anywhere;
}

/* Ad + degistirme kalemi AYNI satirda kalsin: <span> blok kutusu oldugu icin
   kalem ikonu ikinci satira dusuyordu. */
.sepet-ust .sepet-ad-degistir {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
}
.sepet-ust .sepet-ad-metin {
  flex: 1 1 auto;
  min-width: 0;
}
.sepet-ust .urun-degistir-ikon {
  flex: 0 0 auto;
  margin-top: 2px;
}

.sepet-terazi-rozet {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: 2px var(--space-3);
  border-radius: var(--radius-sm);
  background: var(--accent-soft);
  border: 1px solid var(--accent-border);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}
.sepet-miktar-kilitli {
  display: inline-flex;
  align-items: center;
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-3);
  border-radius: var(--radius-md);
  border: 1px solid var(--border);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.sepet-kontroller .fiyat-tip-select:disabled,
.sepet-kontroller .fiyat-giris-input:disabled {
  opacity: 0.75;
  cursor: not-allowed;
  background: var(--bg-secondary);
  color: var(--text-secondary);
}

/* Fiyat tipi secimi satirda en son sikisan oge; 92px genislikte etiket
   alani "Perakende" (12px semibold) icin yetmiyor ve "Perak..." diye
   kirpiliyordu. 112px + dengeli dolgu/ok genisligi tam etiketi gosterir:
   112 - 2 (kenarlik) - 16 (etiket dolgusu 2x8) - 24 (ok) = ~70px metin alani.
   Daha uzun adlar (orn. "Manuel Fiyat") tasmaz; etiket ellipsis ile kisalir
   ve tam ad `title` ipucunda kalir. Yer kalmazsa barkod rozeti (zaten
   ellipsis'li) kisalir, kontroller flex-wrap ile alt satira sarar. */
.sepet-kontroller .fiyat-tip-select {
  flex: 0 0 112px;
  min-width: 112px;
  width: 112px;
}
/* AppSelect 44px hedefi korur; 112px kolonda etiket icin alan acilir.
   PrimeVue etiket/ok elemanlari AppSelect alt bileseninde oldugu icin
   :deep() ile hedeflenir; aksi halde scoped kural eslesmez. */
@layer app {
  .sepet-kontroller .fiyat-tip-select.p-select {
    flex: 0 0 112px;
    min-width: 112px;
    width: 112px;
    background: var(--bg-secondary) !important;
  }
  .sepet-kontroller .fiyat-tip-select :deep(.p-select-label) {
    padding: 0 var(--space-3) !important;
    font-size: var(--font-sm) !important;
    font-weight: var(--weight-semibold);
    font-variant-numeric: tabular-nums;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .sepet-kontroller .fiyat-tip-select :deep(.p-select-dropdown) {
    width: 24px !important;
    min-width: 24px !important;
  }
}

/* Birim fiyat kutusu: 76px'lik eski genislikte 4 haneli + ondalikli fiyat
   (orn. 1250,50) rahat okunmuyordu. 96px + tabular rakam. Manuel fiyat aktifken
   vurgu cercevesi ve rozet, degerin kullanici tarafindan yazildigini gosterir. */
.sepet-kontroller .fiyat-giris-input {
  width: 96px;
  min-width: 96px;
  font-variant-numeric: tabular-nums;
}
.sepet-kontroller .fiyat-giris-input--manuel {
  border-color: var(--accent-border);
}
.sepet-manuel-rozet {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: 2px var(--space-2);
  border-radius: var(--radius-sm);
  border: 1px solid var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}
.sepet-manuel-rozet i {
  font-size: var(--font-xs);
}

/* ------------------------------------------------------- DAR EKRAN SATIRI ---
   OLCUM (320px, cekmece 294px): ust satirda sabit genislikli parcalar
   (tutamac 22 + tutar 62 + menu 40 + sil 44 + 4 bosluk = 200px) satirin
   neredeyse tamamini aliyor, urun adina ~18px kaliyor ve ad GORUNMEZ hale
   geliyordu. Artik ad kendi satirinda tam genislikte; tutar + eylemler alt
   satirda. Dar ekranda baslik satiri da sarar (3 satirlik dikey yigilma
   yerine 1 satir baslik + dugme satiri). */
@media (max-width: 520px) {
  .sepet-item .sepet-ust {
    display: grid;
    grid-template-columns: auto minmax(0, 1fr) auto auto;
    grid-template-areas:
      'tutamac ad ad ad'
      'tutamac tutar eylem sil';
    align-items: center;
    gap: var(--space-2);
    row-gap: var(--space-3);
  }
  .sepet-ust .sepet-tutamac {
    grid-area: tutamac;
    align-self: stretch;
    height: auto;
  }
  .sepet-ust .sepet-ad {
    grid-area: ad;
  }
  .sepet-ust .sepet-tutar {
    grid-area: tutar;
    min-width: 0;
    font-size: var(--font-sm);
  }
  .sepet-ust :deep(.satir-eylemler) {
    grid-area: eylem;
  }
  .sepet-ust .sepet-sil {
    grid-area: sil;
    margin-top: 0;
  }
  .sepet-bolum .sepet-baslik {
    flex-wrap: wrap;
    row-gap: var(--space-2);
  }
  .sepet-baslik .sepet-baslik-toggle {
    flex: 1 1 auto;
    min-width: 0;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}

.ozet-puan-satir {
  align-items: flex-start;
}
.ozet-puan-etiket {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.ozet-puan-ipucu {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.ozet-puan-girdi {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex: 0 0 auto;
}
.ozet-puan-girdi .puan-input {
  width: 8em;
  max-width: 100%;
}

/* Dokunma hedefleri (kasa tableti / telefon).
   NOT: `.ozet-detay-btn` burada AYNI dosyada `min-height: 44px` aliyordu ama
   global `pos-panels.css` icindeki `.pos-container .ozet-detay-btn`
   (min-height: 34px, ozgulluk 0,2,0) scoped kurali (0,2,0) ezebiliyordu —
   olcum: 390px'te 34px. Onceki seciciye kapsayici eklendi (0,3,0), boylece
   dosya sirasindan bagimsiz kazaniyor. Indirim segmentinin tek secenekleri
   (`₺` / `%`) 28-33px genislikteydi; 44px'e cikarildi. */
@media (pointer: coarse) {
  .sepet-bolum .sepet-baslik .sepet-baslik-toggle,
  .sepet-bolum .ozet-detay-btn {
    min-height: 44px;
  }
  .ozet-indirim :deep(.p-selectbutton .p-togglebutton) {
    min-height: 44px;
    min-width: 44px;
  }
  .ozet-indirim :deep(.p-inputnumber-input),
  .ozet-puan-girdi :deep(.p-inputnumber-input) {
    min-height: 44px;
  }
  /* Satir ici kucuk kontroller (olcum, 390px cekmece):
     "Sepeti Kaydet" 36x44, satir menu (⋮) 40x44, urun adi/degistir 242x21,
     birim fiyat kutusu 76x40. Hepsi 44px hedefe cikarilir. */
  .sepet-baslik-btnler :deep(.p-button),
  .sepet-ust :deep(.satir-eylemler .p-button) {
    min-width: 44px;
    min-height: 44px;
  }
  .sepet-ust .sepet-ad-degistir {
    min-height: 44px;
    align-items: center;
  }
  .sepet-kontroller .fiyat-giris-input {
    min-height: 44px;
  }
}
</style>
