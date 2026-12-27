<template>
  <AppDialog
    :visible="gorunur"
    modal
    class="pos-odeme-overlay"
    size="lg"
    :dismissable-mask="false"
    @update:visible="$emit('update:gorunur', $event)"
  >
    <template #header>
      <div class="odeme-baslik">
        <div class="odeme-baslik-metin">
          <span class="odeme-baslik-ikon"><i class="pi pi-wallet" /></span>
          <span class="odeme-baslik-ad">{{ t('hizliSatis.odeme') }}</span>
        </div>
        <div class="odeme-baslik-tutar">
          <span>{{ t('hizliSatis.genelToplam') }}</span>
          <strong>{{ formatCurrency(genelToplam) }}</strong>
        </div>
      </div>
    </template>

    <div class="odeme-overlay-icerik pos-container">
      <!-- Odeme ozeti: odenen tutar (tek kaynak). Kalan tutarin tek otoritesi
           footer'dir; para ustu ise keypad icinde gosterilir. -->
      <div class="odeme-ozet">
        <div class="tutar-stat">
          <span class="tutar-stat-etiket">{{ t('hizliSatis.odenenTutar') }}</span>
          <strong class="tutar-stat-deger">{{ formatCurrency(odenenGosterim) }}</strong>
        </div>
        <div
          v-if="tenderKullan"
          class="tutar-stat"
        >
          <span class="tutar-stat-etiket">{{ t('hizliSatis.tenderKalan') }}</span>
          <strong class="tutar-stat-deger">{{ formatCurrency(tenderKalan) }}</strong>
        </div>
      </div>

      <!-- Karma / parcali odeme tender listesi (v1.49) -->
      <OdemeTenderListesi
        v-if="tenderKullan"
        :tenderler="tenderListe"
        :kasalar="kasalar"
        :bankalar="bankalar"
        :pos-terminalleri="posTerminalleri"
        :musteri-var="musteriVar"
        :hedef-toplam="genelToplam"
        :kalan="tenderKalan"
        :fazla="tenderFazla"
        @ekle="$emit('tender-ekle')"
        @guncelle="(id, alanlar) => $emit('tender-guncelle', id, alanlar)"
        @sil="(id) => $emit('tender-sil', id)"
        @kalan-aktar="(id) => $emit('tender-kalan-aktar', id)"
        @yontem-degistir="(id, y) => $emit('tender-yontem-degistir', id, y)"
      />

      <div
        class="odeme-grid"
        :class="{
          'odeme-grid-nakit': nakitAktif,
          'odeme-grid-yok': tenderKullan && !nakitAktif
        }"
      >
        <!-- NAKIT: hizli tutar girisi icin tuş takimi. Diger yontemlerde
             gereksiz oldugu icin gizlenir; mevcut panel tum alanlari sunar. -->
        <div
          v-if="nakitAktif"
          class="odeme-keypad"
        >
          <div class="tutar-stat">
            <span class="tutar-stat-etiket">{{ t('hizliSatis.alinanNakit') }}</span>
            <strong class="tutar-stat-deger">{{ formatCurrency(alinanNakit) }}</strong>
          </div>
          <div class="keypad-grid">
            <button
              v-for="k in TUSLAR"
              :key="k"
              type="button"
              class="keypad-tus"
              :class="{ 'keypad-tus-genis': k === '00' }"
              @click="tusBas(k)"
            >
              {{ k }}
            </button>
            <button
              type="button"
              class="keypad-tus keypad-tus-islev"
              :aria-label="t('hizliSatis.temizle')"
              @click="nakitSifirla"
            >
              C
            </button>
            <button
              type="button"
              class="keypad-tus keypad-tus-islev keypad-tus-tam"
              :aria-label="t('common.delete')"
              @click="geriAl"
            >
              <i class="pi pi-delete-left" />
            </button>
          </div>

          <div
            v-if="paraUstu > 0"
            class="tutar-stat tutar-stat-pozitif"
          >
            <span class="tutar-stat-etiket">{{ t('hizliSatis.paraUstu') }}</span>
            <strong class="tutar-stat-deger">{{ formatCurrency(paraUstu) }}</strong>
          </div>

          <small
            v-if="nakitEksik"
            class="nakit-eksik-uyari"
            role="alert"
          >
            <i class="pi pi-exclamation-triangle" />
            {{ t('hizliSatis.nakitEksikUyari') }}
          </small>

          <!-- HIZLI NAKIT: kasiyerin en sik dokundugu alan. "Tam" (tam tutar)
               her zaman ILK sirada durur; boylece dar ekranda yatay kaydirma
               yapmadan erisilir. Kalan cipler ayni seritte kaydirilir. -->
          <div class="hizli-nakit">
            <button
              type="button"
              class="hizli-nakit-btn tam"
              @click="nakitAyarla(nakitHedef)"
            >
              <span class="hizli-nakit-tam-etiket">{{ t('hizliSatis.nakitTam') }}</span>
              <strong class="hizli-nakit-tam-tutar">{{ formatCurrency(nakitHedef) }}</strong>
            </button>
            <button
              v-for="n in hizliNakit"
              :key="n"
              type="button"
              class="hizli-nakit-btn"
              @click="nakitEkle(n)"
            >
              ₺{{ n }}
            </button>
          </div>
        </div>

        <!-- Mevcut odeme paneli: yontem, taksit, kasa/banka/pos, durum, kalan,
             hizli nakit kisayollari, para ustu. Baslik gizli (overlay basligi var).
             Nakit girisi keypad'de oldugu icin panelde tekrarlanmaz.
             Karma odeme aktifken tender listesi bu panelin yerini alir. -->
        <div
          v-if="!tenderKullan"
          class="odeme-detay"
        >
          <PosOdemePaneli
            v-bind="$attrs"
            :kasalar="kasalar"
            :bankalar="bankalar"
            :pos-terminalleri="posTerminalleri"
            baslik-gizle
            :acik="true"
            :nakit-giris-gizle="nakitAktif"
            :odenen-giris-gizle="odemeDurumu !== 'yarim'"
          />
        </div>
      </div>

      <div
        v-if="!tenderKullan"
        class="karma-baslat-satir"
      >
        <button
          type="button"
          class="karma-baslat-btn"
          data-test="karma-baslat"
          @click="$emit('tender-ekle')"
        >
          <i class="pi pi-plus" /> {{ t('hizliSatis.karmaOdemeBaslat') }}
        </button>
      </div>
    </div>

    <template #footer>
      <div class="odeme-footer">
        <div
          v-if="kalanGoster"
          class="odeme-footer-kalan"
        >
          <span>{{ t('hizliSatis.kalan') }}:</span>
          <strong>{{ formatCurrency(kalanGosterim) }}</strong>
        </div>
        <div class="odeme-footer-btnler">
          <Button
            :label="t('common.cancel')"
            severity="secondary"
            text
            data-test="pos-odeme-iptal"
            @click="$emit('update:gorunur', false)"
          />
          <Button
            :label="t('hizliSatis.satisiTamamla')"
            icon="pi pi-check"
            severity="success"
            class="odeme-tamamla-btn"
            :loading="kaydediliyor"
            :disabled="nakitEksik || kaydediliyor || !tenderTamam"
            data-test="pos-odeme-tamamla"
            @click="$emit('tamamla')"
          />
        </div>
      </div>
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, useAttrs, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import { formatCurrency } from '../utils/format.js'
import PosOdemePaneli from './PosOdemePaneli.vue'
import OdemeTenderListesi from './OdemeTenderListesi.vue'
import AppDialog from './AppDialog.vue'

// Dialog kendi DOM'unda $attrs istemiyoruz; tum durum prop'lari ve update
// dinleyicileri asagidaki PosOdemePaneli'ne AYNEN aktarilir (v-bind="$attrs").
defineOptions({ inheritAttrs: false })

const props = defineProps({
  gorunur: { type: Boolean, default: false },
  kasalar: { type: Array, default: () => [] },
  bankalar: { type: Array, default: () => [] },
  posTerminalleri: { type: Array, default: () => [] },
  musteriVar: { type: Boolean, default: false },
  tenderKullan: { type: Boolean, default: false },
  tenderler: { type: Array, default: () => [] },
  tenderKalan: { type: Number, default: 0 },
  tenderFazla: { type: Number, default: 0 },
  tenderGecerli: { type: Boolean, default: true },
  tenderOdenen: { type: Number, default: 0 },
  nakitHedef: { type: Number, default: null }
})
const emit = defineEmits([
  'update:gorunur',
  'tamamla',
  'tender-ekle',
  'tender-guncelle',
  'tender-sil',
  'tender-kalan-aktar',
  'tender-yontem-degistir'
])

const attrs = useAttrs()
const { t } = useI18n()

/** Tuş takimi: 0-9 ve '00' (yuvarlak tutarlar icin). Ondalik TRY'de nadirdir. */
const TUSLAR = ['1', '2', '3', '4', '5', '6', '7', '8', '9', '00', '0']

/** Nakit hizli tutar onerileri (composable varsayilaniyla ayni). */
const VARSAYILAN_HIZLI_NAKIT = [50, 100, 200, 500]

const sayi = (v) => Number(v || 0)

// SFC sablonunda `v-model:odeme-yontemi` gibi KEBAB adlar kullanildiginda
// `$attrs` anahtari kebab-case olabilir; camelCase anahtarlar da desteklenir.
// Iki bicimi de okuyarak binding'in nasil yazildigindan bagimsiz calisiriz.
const attr = (ad) => {
  if (attrs[ad] !== undefined) return attrs[ad]
  const kebab = ad.replace(/[A-Z]/g, (m) => '-' + m.toLowerCase())
  return attrs[kebab]
}

const alinanNakit = computed(() => sayi(attr('alinanNakit')))
const odenenTutar = computed(() => sayi(attr('odenenTutar')))
const paraUstu = computed(() => sayi(attr('paraUstu')))
const odemeYontemi = computed(() => attr('odemeYontemi'))
const odemeDurumu = computed(() => attr('odemeDurumu'))
const genelToplam = computed(() => sayi(attr('genelToplam')))
const kalanTutar = computed(() => sayi(attr('kalanTutar')))
// --- karma odeme (v1.49) ---
const tenderKullan = computed(() => Boolean(props.tenderKullan))
const tenderListe = computed(() => (Array.isArray(props.tenderler) ? props.tenderler : []))
const tenderKalan = computed(() => sayi(props.tenderKalan))
const tenderFazla = computed(() => sayi(props.tenderFazla))
const tenderGecerli = computed(() => props.tenderGecerli !== false)
const tenderOdenen = computed(() => sayi(props.tenderOdenen))
const tenderTamam = computed(
  () =>
    !tenderKullan.value ||
    (tenderGecerli.value && tenderKalan.value === 0 && tenderFazla.value === 0)
)
const odenenGosterim = computed(() =>
  tenderKullan.value ? tenderOdenen.value : odenenTutar.value
)
const kasalar = computed(() => (Array.isArray(props.kasalar) ? props.kasalar : []))
const bankalar = computed(() => (Array.isArray(props.bankalar) ? props.bankalar : []))
const posTerminalleri = computed(() =>
  Array.isArray(props.posTerminalleri) ? props.posTerminalleri : []
)
const musteriVar = computed(() => Boolean(props.musteriVar))
const nakitHedef = computed(() =>
  props.nakitHedef != null ? sayi(props.nakitHedef) : genelToplam.value
)
const nakitAktif = computed(() => {
  if (tenderKullan.value) {
    return tenderListe.value.some((tr) => tr.odemeYontemi === 'NAKIT' && sayi(tr.tutar) > 0)
  }
  return odemeDurumu.value !== 'yok' && odemeYontemi.value === 'NAKIT'
})
const veresiyeAktif = computed(() => odemeYontemi.value === 'VERESIYE')
const kalanGoster = computed(() =>
  tenderKullan.value ? tenderKalan.value > 0 : kalanTutar.value > 0 && !veresiyeAktif.value
)
const kalanGosterim = computed(() =>
  tenderKullan.value ? tenderKalan.value : kalanTutar.value
)
const nakitEksik = computed(() => Boolean(attr('nakitEksik')))
const kaydediliyor = computed(() => Boolean(attr('kaydediliyor')))
const hizliNakit = computed(() => {
  const liste = attr('hizliNakit')
  return Array.isArray(liste) && liste.length > 0 ? liste : VARSAYILAN_HIZLI_NAKIT
})

/** `alinanNakit` degerini gunceller (HizliSatis'teki v-model:alinan-nakit). */
const nakitAyarla = (v) => {
  const dinleyici = attrs['onUpdate:alinanNakit'] || attrs['onUpdate:alinan-nakit']
  dinleyici?.(v)
}

const nakitEkle = (tutar) => nakitAyarla(alinanNakit.value + tutar)

// Tus takimi giris tamponu: ondalik ayirici ile "12,50" gibi girisleri
// sayisal prop'a kaybetmeden aktarabilmek icin ham metin tutulur.
const hamGirdi = ref(null)
const hamGirdiMetni = () => {
  if (hamGirdi.value !== null) return hamGirdi.value
  const v = sayi(alinanNakit.value)
  return Number.isInteger(v) ? String(v) : String(v).replace('.', ',')
}
const hamGirdiUygula = (metin) => {
  hamGirdi.value = metin
  const normalize = metin.replace(',', '.')
  const n = normalize === '' || normalize === '.' ? 0 : Number(normalize)
  nakitAyarla(Number.isFinite(n) ? n : 0)
}

const tusBas = (k) => {
  // '00' yuvarlak tutar tusudur; rakam gibi yazilir ("5" + "00" = 500).
  hamGirdiUygula(hamGirdiMetni() + k)
}

const geriAl = () => {
  const metin = hamGirdiMetni().slice(0, -1)
  hamGirdiUygula(metin === '' || metin === '-' ? '0' : metin)
}

const nakitSifirla = () => {
  hamGirdi.value = '0'
  nakitAyarla(0)
}

const ondalikAyiriciEkle = () => {
  const metin = hamGirdiMetni().replace('.', ',')
  if (metin.includes(',')) return
  hamGirdiUygula(metin + ',')
}

/* --------------------------------------------------------- KLAVYE GIRISI ---
   Nakit modunda pencere acikken fiziksel klavyeden tutar girisi. Odak bir
   giris alaninda (input/select/textarea veya PrimeVue secim kontrolu) ise
   karismayiz; harf kisayollari POS katmanina birakilir.
   Enter, tamamla dugmesi uygun oldugunda (eksik nakit yok / kaydedilmiyor)
   satisi TEK hamlede onaylar; tum dogrulamalar parent'ta aynen calisir. */
const girdideMi = (el) =>
  Boolean(
    el &&
      (el.tagName === 'INPUT' ||
        el.tagName === 'SELECT' ||
        el.tagName === 'TEXTAREA' ||
        el.isContentEditable ||
        el.getAttribute?.('role') === 'combobox' ||
        el.closest?.('.p-select, .p-dropdown, .p-autocomplete, .p-inputnumber'))
  )

const etkilesimliKontrolMi = (el) =>
  Boolean(
    el &&
      (el.tagName === 'BUTTON' ||
        el.tagName === 'A' ||
        el.getAttribute?.('role') === 'button' ||
        el.closest?.('button, a, [role="button"]'))
  )

const tamamlanabilirMi = computed(
  () => !nakitEksik.value && !kaydediliyor.value && tenderTamam.value
)

const tamamla = () => {
  if (!tamamlanabilirMi.value) return
  emit('tamamla')
}

const klavyeBas = (e) => {
  if (e.ctrlKey || e.metaKey || e.altKey) return
  if (girdideMi(e.target)) return

  if (e.key === 'Enter') {
    // Etkilesimli bir kontrol odaktayken (buton, baglanti vb.) Enter o
    // kontrolun dogal davranisidir; ornegin hizli nakit cipi "200" veya
    // "Tamamla" butonu kendi click'ini almali.
    if (etkilesimliKontrolMi(e.target)) return
    if (!tamamlanabilirMi.value) return
    e.preventDefault()
    tamamla()
    return
  }

  if (!nakitAktif.value) return

  if (e.key >= '0' && e.key <= '9') {
    e.preventDefault()
    tusBas(e.key)
  } else if (e.key === ',' || e.key === '.' || e.key === 'Decimal') {
    e.preventDefault()
    ondalikAyiriciEkle()
  } else if (e.key === 'Backspace') {
    e.preventDefault()
    geriAl()
  } else if (e.key === 'Delete') {
    e.preventDefault()
    nakitSifirla()
  }
}

// Prop disaridan degisirse (hizli nakit cipi, sifirlama) ham tamponu tazele.
watch(
  () => alinanNakit.value,
  (v) => {
    if (hamGirdi.value !== null) {
      const hamSayi = Number(String(hamGirdi.value).replace(',', '.'))
      if (hamSayi === sayi(v)) return
    }
    hamGirdi.value = null
  }
)

watch(
  () => props.gorunur,
  (acik) => {
    if (acik) {
      window.addEventListener('keydown', klavyeBas)
    } else {
      hamGirdi.value = null
      window.removeEventListener('keydown', klavyeBas)
    }
  },
  { immediate: true }
)

onBeforeUnmount(() => window.removeEventListener('keydown', klavyeBas))
</script>

<style scoped>
.odeme-overlay-icerik {
  display: flex;
  flex-direction: column;
  gap: 16px;
  /* `pos-container` sinifi yalnizca alt siniflardaki panel stillerinin
     (`.pos-container .odeme-*`) uygulanmasi icin eklenir. POS sayfasinin
     viewport kilidi kurallari (height/overflow) dialog icerigine sizmasin. */
  height: auto;
  min-height: 0;
  max-width: none;
  padding: 0;
  overflow: visible;
}

/* ------------------------------------------------------------------ BASLIK */
.odeme-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  /* Dialog basligi flex satiri: baslik alani kendi payina kadar KUCULMEZSE
     uzun tutarlarda kapatma dugmesinin altina tasiyordu (320px'te 19px). */
  flex: 1 1 auto;
  min-width: 0;
  width: 100%;
  box-sizing: border-box;
  /* Kapatma dugmesiyle arada her zaman guvenli bosluk kalsin. */
  padding-inline-end: var(--space-4);
}
.odeme-baslik-metin {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  font-weight: 700;
  font-size: var(--font-xl);
  color: var(--text-primary);
}
.odeme-baslik-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: var(--radius-md);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xl);
}
.odeme-baslik-tutar {
  display: inline-flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
  min-width: 0;
  max-width: 100%;
}
.odeme-baslik-tutar span {
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.odeme-baslik-tutar strong {
  max-width: 100%;
  font-size: var(--font-2xl);
  font-weight: 800;
  line-height: 1.1;
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
  text-align: right;
  overflow-wrap: anywhere;
}

/* --------------------------------------------------- TUTAR STAT (ortak) ---
   Odenen / alinan nakit / para ustu ayni kalibi ve ayni puntoyu kullanir. */
.odeme-ozet {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 10px;
}
.tutar-stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.tutar-stat-etiket {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.tutar-stat-deger {
  font-size: var(--font-xl);
  font-weight: 800;
  line-height: 1.15;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.tutar-stat-pozitif {
  border-color: var(--success-border);
  background: var(--success-soft);
}
.tutar-stat-pozitif .tutar-stat-deger {
  color: var(--success-text);
}

/* ------------------------------------------------------------------- GRID */
.odeme-grid {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.odeme-grid-nakit {
  display: grid;
  grid-template-columns: minmax(0, 0.92fr) minmax(0, 1.08fr);
  gap: 16px;
  align-items: stretch;
}
.odeme-grid-yok {
  display: none;
}
.karma-baslat-satir {
  display: flex;
  justify-content: flex-end;
}
.karma-baslat-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 40px;
  padding: 0 14px;
  border: 1px dashed var(--accent-border);
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--accent-text);
  font-size: var(--font-sm);
  font-weight: 600;
  cursor: pointer;
}
@media (hover: hover) and (pointer: fine) {
  .karma-baslat-btn:hover {
    background: var(--accent-soft);
  }
}
.karma-baslat-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.odeme-detay {
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-primary);
}
/* Iki kart ayni yukseklige esitlenir; panel icerigi kart boyunca dagitilir. */
.odeme-grid-nakit .odeme-detay :deep(.pos-bolum) {
  flex: 1 1 auto;
}
.odeme-grid-nakit .odeme-detay :deep(.odeme-icerik) {
  flex: 1 1 auto;
  justify-content: space-between;
}

/* ---------------------------------------------------------------- KEYPAD */
.odeme-keypad {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-primary);
  min-width: 0;
}
.keypad-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}
.keypad-tus {
  min-height: 50px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font-size: var(--font-2xl);
  font-weight: 700;
  cursor: pointer;
  font-variant-numeric: tabular-nums;
  transition:
    background var(--dur-fast) var(--ease-out),
    border-color var(--dur-fast) var(--ease-out),
    color var(--dur-fast) var(--ease-out),
    transform var(--dur-press) var(--ease-out);
}
@media (hover: hover) and (pointer: fine) {
  .keypad-tus:hover {
    border-color: var(--accent-border);
    background: var(--accent-soft);
    color: var(--accent-text);
  }
}
.keypad-tus:active {
  transform: scale(0.97);
}
.keypad-tus:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.keypad-tus-genis {
  grid-column: span 1;
  font-size: var(--font-lg);
}
.keypad-tus-islev {
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xl);
}
.keypad-tus-tam {
  grid-column: 1 / -1;
  min-height: 44px;
}

/* Keypad icine tasinan hizli nakit kisayollari (daha dar kolon: 3 sutun). */
.odeme-keypad .hizli-nakit {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}
.odeme-keypad .hizli-nakit-btn.tam {
  grid-column: span 2;
}

/* -------------------------------------- HIZLI NAKIT CIPLERI (DOKUNMA) ---
   KUSUR (olculdu, 320px): "Tam ₺3.924,44" cipi 3 sutunlu izgarada 149px'e
   sikisiyor, tutar buyudukce ("₺1.234.567,89") icerik cipin disina tasiyordu.
   Ayrica cip yuksekligi 42px idi (WCAG 2.5.5 onerisi: 44px).
   COZUM: cip yuksekligi her yerde >= 44px; dar ekranda (<=700px, tek sutun)
   cipler TEK satirda, yatay kaydirilabilen + scroll-snap'li bir seride durur.
   Seri asla sikismaz/kirpilmaz; "Tam" cipi ilk sirada oldugu icin en sik
   kullanilan aksiyon kaydirma gerektirmez. */
.odeme-keypad .hizli-nakit-btn {
  min-height: 44px;
  padding-inline: var(--space-4);
  white-space: nowrap;
}
.odeme-keypad .hizli-nakit-btn.tam {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  min-width: 0;
}
.odeme-keypad .hizli-nakit-tam-tutar {
  flex: 0 0 auto;
}
@media (max-width: 700px) {
  .odeme-keypad .hizli-nakit {
    display: flex;
    flex-wrap: nowrap;
    gap: var(--space-3);
    overflow-x: auto;
    overflow-y: hidden;
    overscroll-behavior-x: contain;
    scroll-snap-type: x mandatory;
    scrollbar-width: thin;
    -webkit-overflow-scrolling: touch;
    /* Kaydirma cubugu son cipin uzerine binmesin. */
    padding-bottom: var(--space-2);
    scroll-padding-inline: var(--space-1);
  }
  .odeme-keypad .hizli-nakit-btn {
    flex: 0 0 auto;
    min-width: 76px;
    scroll-snap-align: start;
  }
  .odeme-keypad .hizli-nakit-btn.tam {
    grid-column: auto;
    padding-inline: var(--space-5);
  }
  /* Dar ekranda cip seridi yatay kaydirilir; dikey sayfa kaydirmasi
     (dialog icerigi) etkilenmez. */
  .odeme-keypad .hizli-nakit::-webkit-scrollbar {
    height: 4px;
  }
}

/* ----------------------------------------------------------------- FOOTER */
.odeme-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  /* Dar ekranda (390px) "Kalan" + iki dugme tek satira sigmiyor; sarmalayarak
     yatay tasmayi onle. */
  flex-wrap: wrap;
  row-gap: 8px;
  width: 100%;
}
.odeme-footer-kalan {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
  font-size: var(--font-md);
  color: var(--text-secondary);
  min-width: 0;
}
.odeme-footer-kalan strong {
  color: var(--danger);
  font-size: var(--font-lg);
  font-variant-numeric: tabular-nums;
}
.odeme-footer-btnler {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}
.odeme-tamamla-btn {
  min-width: 170px;
}
.nakit-eksik-uyari {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  padding: 6px 10px;
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-text);
  font-size: var(--font-xs);
  font-weight: 600;
}

/* ------------------------------------------------------------- RESPONSIVE */
@media (max-width: 700px) {
  .odeme-grid-nakit {
    grid-template-columns: minmax(0, 1fr);
  }
}

/* Dar ekran (<=520px): baslik iki satira ayrilir. Onceden tek satirda
   "GENEL TOPLAM ₺1.234.567,89" 22px puntoda 4 haneli tutarlarda kapatma
   dugmesinin ALTINA tasiyordu (olcum: 320px'te baslik 269px / 267px).
   Para ASLA kirpilmaz; gerekirse etiket once kisalir. */
@media (max-width: 520px) {
  .odeme-baslik {
    flex-direction: column;
    align-items: stretch;
    gap: var(--space-2);
  }
  .odeme-baslik-tutar {
    flex-direction: row;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--space-3);
    min-width: 0;
  }
  .odeme-baslik-tutar span {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .odeme-baslik-tutar strong {
    flex: 0 0 auto;
    font-size: var(--font-xl);
    white-space: nowrap;
  }
  /* Footer: iki dugme tek satiri doldurur, birincil aksiyon esner. */
  .odeme-footer-btnler {
    width: 100%;
  }
  .odeme-tamamla-btn {
    flex: 1 1 auto;
    min-width: 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .keypad-tus {
    transition: none;
  }
}
</style>
