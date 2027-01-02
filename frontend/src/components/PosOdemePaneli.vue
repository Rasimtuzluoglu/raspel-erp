<template>
  <div class="pos-bolum">
    <button
      v-if="!baslikGizle"
      type="button"
      class="pos-bolum-baslik katlanir-baslik"
      :aria-expanded="acik"
      :title="acik ? t('hizliSatis.bolumKapat') : t('hizliSatis.bolumAc')"
      @click="$emit('toggle')"
    >
      <span class="katlanir-sol">
        <i class="pi pi-wallet" /> {{ t('hizliSatis.odeme') }}
      </span>
      <i
        class="pi katlanir-ok"
        :class="acik ? 'pi-chevron-down' : 'pi-chevron-right'"
      />
    </button>
    <div
      v-show="acik"
      class="odeme-icerik"
    >
      <!-- `allow-empty` KAPALI: secili segmente tekrar tiklamak secimi
           temizliyordu. `odemeDurumu` bos kalinca `odemeAktif` (durum !== 'yok')
           yine true oldugu icin yontem/kasa alanlari gorunur kaliyor, ama
           turetilen durum "ODENMEDI" sayiliyordu — belirsiz ve yanlis kayit
           riski tasiyan bir ara durum. Tekrar tiklama artik secimi bozmaz;
           "Odeme Yok" zaten ayri bir secenek. -->
      <AppSegment
        v-if="!veresiyeAktif"
        :model-value="odemeDurumu"
        :options="odemeTipleri"
        boyut="md"
        :allow-empty="false"
        class="w-full"
        :aria-etiketi="t('hizliSatis.odeme')"
        @update:model-value="$emit('update:odemeDurumu', $event)"
      />
      <div
        v-if="odemeAktif"
        class="odenen-satir"
      >
        <label>{{ t('hizliSatis.odemeYontemi') }}</label>
        <div class="odeme-yontem-grid">
          <button
            v-for="y in odemeYontemleri"
            :key="y.value"
            type="button"
            class="odeme-yontem-btn"
            :class="{ active: odemeYontemi === y.value }"
            @click="$emit('update:odemeYontemi', y.value)"
          >
            <span class="odeme-yontem-ikon"><i :class="y.icon" /></span>
            <span class="odeme-yontem-ad">{{ y.label }}</span>
            <i
              v-if="odemeYontemi === y.value"
              class="pi pi-check odeme-yontem-onay"
              aria-hidden="true"
            />
          </button>
        </div>
      </div>
      <p
        v-if="veresiyeAktif"
        class="veresiye-not"
      >
        <i
          class="pi pi-file-edit"
          aria-hidden="true"
        />
        {{ t('hizliSatis.veresiyeIpucu') }}
      </p>
      <div
        v-if="odemeAktif && !odenenGirisGizle && !veresiyeAktif"
        class="odenen-satir"
      >
        <label :for="alanId('odenen')">{{ t('hizliSatis.odenenTutar') }}</label>
        <InputNumber
          :input-id="alanId('odenen')"
          :model-value="odenenTutar"
          :min="0"
          :max="genelToplam"
          mode="currency"
          currency="TRY"
          locale="tr-TR"
          class="w-full"
          @update:model-value="$emit('update:odenenTutar', $event)"
        />
      </div>

      <div
        v-if="odemeAktif && odemeYontemi === 'NAKIT' && !nakitGirisGizle"
        class="odenen-satir"
      >
        <label :for="alanId('alinan-nakit')">{{ t('hizliSatis.alinanNakit') }}</label>
        <InputNumber
          :input-id="alanId('alinan-nakit')"
          :model-value="alinanNakit"
          :min="0"
          mode="currency"
          currency="TRY"
          locale="tr-TR"
          class="w-full"
          @update:model-value="$emit('update:alinanNakit', $event)"
        />
        <div
          v-if="paraUstu > 0"
          class="para-ustu"
        >
          <span>{{ t('hizliSatis.paraUstu') }}:</span>
          <strong>{{ formatCurrency(paraUstu) }}</strong>
        </div>
        <div class="hizli-nakit">
          <button
            v-for="n in hizliNakit"
            :key="n"
            type="button"
            class="hizli-nakit-btn"
            @click="$emit('update:alinanNakit', (alinanNakit || 0) + n)"
          >
            ₺{{ n }}
          </button>
          <button
            type="button"
            class="hizli-nakit-btn tam"
            @click="$emit('update:alinanNakit', genelToplam)"
          >
            <span class="hizli-nakit-tam-etiket">{{ t('hizliSatis.nakitTam') }}</span>
            <strong class="hizli-nakit-tam-tutar">{{ formatCurrency(genelToplam) }}</strong>
          </button>
        </div>
      </div>

      <div
        v-if="odemeAktif && odemeYontemi === 'TAKSIT'"
        class="taksit-panel"
        :class="{ 'alan-hata': hatalar && hatalar.taksit }"
      >
        <!-- Taksit dogrulamasi basarisizsa alanlar kirmiziya doner ve
             aciklama satir ici cikar; once yalniz toast vardi. -->
        <small
          v-if="hatalar && hatalar.taksit"
          class="alan-hata-metin"
        >
          <i class="pi pi-exclamation-circle" />
          {{ t('hizliSatis.taksitZorunlu') }}
        </small>
        <div class="odenen-satir">
          <label :for="alanId('taksit-kurum')">{{ t('hizliSatis.taksitKurum') }}</label>
          <InputText
            :id="alanId('taksit-kurum')"
            :model-value="taksitKurum"
            :placeholder="t('hizliSatis.taksitKurumPlaceholder')"
            class="w-full"
            @update:model-value="$emit('update:taksitKurum', $event)"
          />
        </div>
        <div class="odenen-satir">
          <label :for="alanId('taksit-tutar')">{{ t('hizliSatis.taksitTutar') }}</label>
          <InputNumber
            :input-id="alanId('taksit-tutar')"
            :model-value="taksitTutar"
            :min="0"
            :max="genelToplam"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            class="w-full"
            @update:model-value="$emit('update:taksitTutar', $event)"
          />
        </div>
        <div class="odenen-satir">
          <label :for="alanId('taksit-sayisi')">{{ t('hizliSatis.taksitSayisi') }}</label>
          <InputNumber
            :input-id="alanId('taksit-sayisi')"
            :model-value="taksitSayisi"
            :min="1"
            :max="60"
            show-buttons
            class="w-full"
            @update:model-value="$emit('update:taksitSayisi', $event)"
          />
        </div>
      </div>

      <div
        v-if="!veresiyeAktif"
        class="odenen-satir"
      >
        <label :for="alanId('kasa')">{{ t('hizliSatis.kasa') }}</label>
        <Dropdown
          :input-id="alanId('kasa')"
          :model-value="seciliKasa"
          :options="kasalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('hizliSatis.kasaSecin')"
          class="w-full"
          @update:model-value="$emit('update:seciliKasa', $event)"
        />
      </div>

      <div
        v-if="odemeAktif && (odemeYontemi === 'KART' || odemeYontemi === 'HAVALE')"
        class="odenen-satir"
      >
        <label :for="alanId('banka')">{{ odemeYontemi === 'KART' ? t('hizliSatis.kartBankaAktar') : t('hizliSatis.havaleBanka') }}</label>
        <Dropdown
          :input-id="alanId('banka')"
          :model-value="seciliBanka"
          :options="bankalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('hizliSatis.bankaSecin')"
          show-clear
          class="w-full"
          @update:model-value="$emit('update:seciliBanka', $event)"
        />
      </div>

      <div
        v-if="odemeAktif && odemeYontemi === 'KART'"
        class="odenen-satir pos-secim"
      >
        <label :for="alanId('pos')">{{ t('hizliSatis.posTerminali') }}</label>
        <Dropdown
          :input-id="alanId('pos')"
          :model-value="seciliPos"
          :options="posTerminalleri"
          option-label="ad"
          option-value="id"
          :placeholder="t('hizliSatis.posSecin')"
          show-clear
          class="w-full"
          @update:model-value="$emit('update:seciliPos', $event)"
        />
        <small
          v-if="seciliPosBilgi"
          class="pos-komisyon-not"
        >
          {{ t('hizliSatis.posKomisyonNot', {
            oran: seciliPosBilgi.komisyonOrani ?? 0,
            komisyon: formatCurrency(hesaplananKomisyon)
          }) }}
        </small>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../utils/format.js'
import AppSegment from './AppSegment.vue'

const props = defineProps({
  acik: { type: Boolean, default: true },
  /** Overlay icinde kullanildiginda katlanir basligi gizler (icerik daima acik). */
  baslikGizle: { type: Boolean, default: false },
  /** Nakit girisi (input + hizli nakit) cagiran bilesende sunuluyorsa gizle. */
  nakitGirisGizle: { type: Boolean, default: false },
  /** Odenen tutar girisi cagiran bilesende (ozet kartinda) sunuluyorsa gizle. */
  odenenGirisGizle: { type: Boolean, default: false },
  odemeDurumu: { type: String, default: 'tam' },
  odemeTipleri: { type: Array, default: () => [] },
  odemeYontemi: { type: String, default: 'NAKIT' },
  odemeYontemleri: { type: Array, default: () => [] },
  odenenTutar: { type: Number, default: 0 },
  alinanNakit: { type: Number, default: 0 },
  paraUstu: { type: Number, default: 0 },
  hizliNakit: { type: Array, default: () => [] },
  taksitKurum: { type: String, default: '' },
  taksitTutar: { type: Number, default: 0 },
  taksitSayisi: { type: Number, default: 1 },
  seciliKasa: { type: [Number, String, null], default: null },
  kasalar: { type: Array, default: () => [] },
  seciliBanka: { type: [Number, String, null], default: null },
  bankalar: { type: Array, default: () => [] },
  seciliPos: { type: [Number, String, null], default: null },
  posTerminalleri: { type: Array, default: () => [] },
  seciliPosBilgi: { type: Object, default: null },
  hesaplananKomisyon: { type: Number, default: 0 },
  genelToplam: { type: Number, default: 0 },
  kalanTutar: { type: Number, default: 0 },
  odemeDurumText: { type: String, default: '' },
  odemeDurumSeverity: { type: String, default: 'secondary' },
  /** Alan bazli dogrulama hatalari (orn. `{ taksit: true }`). */
  hatalar: { type: Object, default: null }
})

// REDTEAM/Faz5: ayni kosul ("odeme yok degil") alti yerde tekrarlaniyordu.
// Adlandirilmis kosul okunurlugu artirir; DAVRANIS AYNIDIR.
const veresiyeAktif = computed(() => props.odemeYontemi === 'VERESIYE')
const odemeAktif = computed(() => props.odemeDurumu !== 'yok' || veresiyeAktif.value)

defineEmits([
  'toggle',
  'update:odemeDurumu',
  'update:odemeYontemi',
  'update:odenenTutar',
  'update:alinanNakit',
  'update:taksitKurum',
  'update:taksitTutar',
  'update:taksitSayisi',
  'update:seciliKasa',
  'update:seciliBanka',
  'update:seciliPos'
])

const { t } = useI18n()
const odemeOrnekNo = (odemeAlanSayaci += 1)
const alanId = (ad) => `pos-odeme-${odemeOrnekNo}-${ad}`
</script>

<script>
// Her panel ornegine benzersiz alan id'leri: label[for] ile alan eslesmesi
// ayni sayfada birden fazla panel render edilse de bozulmaz.
let odemeAlanSayaci = 0
</script>

<style scoped>
/* DOKUNMA HEDEFLERI: odeme turu (Tam / Yarim / Yok) ve taksit adedi gibi
   PrimeVue kontrolleri varsayilan olarak 42px yuksekliginde kaliyordu.
   Parmakla kullanimda (kasa tableti) 44px'e cikarilir. */
@media (pointer: coarse) {
  .odeme-icerik :deep(.p-selectbutton .p-togglebutton) {
    min-height: 44px;
  }
  .odeme-icerik :deep(.p-inputnumber-input),
  .odeme-icerik :deep(.p-select),
  .odeme-icerik :deep(.p-inputtext) {
    min-height: 44px;
  }
}
.veresiye-not {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-sm);
  background: var(--info-soft);
  color: var(--info-text);
  font-size: var(--font-xs);
  line-height: 1.45;
}
/* Hizli nakit cipleri: tutar etiketi asla kirpilmaz; dar panelde alt satira
   sarar. (Overlay nakit modunda kendi seridini kullanir.) */
.hizli-nakit {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.hizli-nakit-btn {
  flex: 1 1 auto;
  min-width: 0;
  min-height: 44px;
  padding-inline: var(--space-3);
  white-space: nowrap;
}
</style>
