<template>
  <div
    v-if="!ilkYukleme"
    class="table-container"
  >
    <ListeDurumu
      v-if="hata"
      :hata="hata"
    />
    <AppDataTable
      v-else
      :selection="secili"
      :value="cariHesaplar"
      data-key="id"
      striped-rows
      :loading="yukleniyor"
      :size="yogunluk === 'compact' ? 'small' : 'normal'"
      :lazy="true"
      :total-records="toplamKayit"
      :rows="sayfaBoyutu"
      :paginator="true"
      :sort-field="siralama.field"
      :sort-order="siralama.order"
      paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
      :rows-per-page-options="[10, 20, 50]"
      :current-page-report-template="'{first} - {last} ({totalRecords} ' + t('common.recordsWord') + ')'"
      gorunum-anahtari="cari-hesaplar"
      @page="sayfaDegistiEmit"
      @sort="siralaEmit"
      @update:selection="seciliGuncelle"
    >
      <Column
        selection-mode="multiple"
        header-style="width: 3rem"
        class="cari-secim-kolon"
      />
      <Column
        v-if="kolonlar[0].visible"
        field="id"
        header="ID"
        style="width: 60px"
      />
      <Column
        v-if="kolonlar[1].visible"
        field="ad"
        :header="t('cariHesaplar.ad')"
        sortable
        class="cari-ad-kolon"
        style="width: 240px"
      >
        <template #body="s">
          <div class="cari-ad-hucre">
            <img
              v-if="s.data.fotoThumbUrl || s.data.fotoUrl"
              :src="s.data.fotoThumbUrl || s.data.fotoUrl"
              class="cari-thumb"
              alt=""
              loading="lazy"
              decoding="async"
            >
            <span
              v-else
              class="cari-thumb-yok"
              aria-hidden="true"
            >{{ basHarfler(s.data.ad) }}</span>
            <span>{{ s.data.ad }}</span>
          </div>
        </template>
      </Column>
      <Column
        v-if="kolonlar[2].visible"
        field="tur"
        :header="t('cariHesaplar.tur')"
        sortable
        style="width: 100px"
      >
        <template #body="s">
          <Tag
            :value="turEtiketi(s.data.tur)"
            :severity="s.data.tur === 'Musteri' ? 'info' : s.data.tur === 'Tedarikci' ? 'warn' : 'secondary'"
          />
        </template>
      </Column>
      <Column
        v-if="kolonlar[3].visible"
        field="yetkiliKisi"
        :header="t('cariHesaplar.yetkili')"
        style="width: 130px"
      />
      <Column
        v-if="kolonlar[4].visible"
        field="telefon"
        :header="t('cariHesaplar.telefon')"
        style="width: 130px"
      >
        <template #body="s">
          <span
            v-if="s.data.telefon"
            class="kopyalanabilir"
            @click="kopyala(s.data.telefon, t('cariHesaplar.telefonKopyalandi'))"
          >
            {{ s.data.telefon }} <i
              class="pi pi-copy kopyala-ikon"
              aria-hidden="true"
            />
          </span>
          <span v-else>-</span>
        </template>
      </Column>
      <Column
        v-if="kolonlar[5].visible"
        field="krediLimiti"
        :header="t('cariHesaplar.krediLimiti')"
        sortable
        style="width: 120px"
      >
        <template #body="s">
          {{ s.data.krediLimiti ? formatCurrency(s.data.krediLimiti) : '-' }}
        </template>
      </Column>
      <Column
        v-if="kolonlar[6].visible"
        field="odemeVadesi"
        :header="t('cariHesaplar.vadeGun')"
        sortable
        style="width: 80px"
      >
        <template #body="s">
          {{ vadeEtiketi(s.data.odemeVadesi) }}
        </template>
      </Column>
      <Column
        v-if="kolonlar[7].visible"
        field="temsilciAd"
        :header="t('cariHesaplar.satisTemsilcisi')"
        style="width: 140px"
      >
        <template #body="slotProps">
          <!-- Temsilci performans raporu bu alana gÃ¶re gruplar; atanmamÄ±ÅŸ
                 cariler raporda tek satÄ±rda toplanÄ±yor. -->
          <span v-if="slotProps.data.temsilciAd">{{ slotProps.data.temsilciAd }}</span>
          <span
            v-else
            class="gizli-veri"
          >-</span>
        </template>
      </Column>
      <Column
        v-if="kolonlar[8].visible"
        field="bakiye"
        :header="t('cariHesaplar.bakiye')"
        class="sayisal"
        sortable
        style="width: 140px"
      >
        <template #body="slotProps">
          <!-- Bakiye iÅŸareti kuralÄ±: negatif = cari bize borÃ§lu (ALACAK).
                 Ã–nceden `>= 0` kontrolÃ¼ borÃ§lu mÃ¼ÅŸteriyi kÄ±rmÄ±zÄ± "alacak"
                 rozetiyle gÃ¶steriyordu. -->
          <span
            class="bakiye-rozet gizli-veri"
            :class="`bakiye-rozet--${bakiyeDurumu(slotProps.data.bakiye)}`"
            :title="bakiyeBasligi(slotProps.data.bakiye)"
          >
            <i
              v-if="bakiyeIkonu(slotProps.data.bakiye)"
              :class="bakiyeIkonu(slotProps.data.bakiye)"
              aria-hidden="true"
            />
            {{ formatCurrency(Math.abs(slotProps.data.bakiye || 0)) }}
          </span>
        </template>
      </Column>
      <Column
        v-if="kolonlar[9].visible"
        field="etiketler"
        :header="t('cariHesaplar.etiketler')"
        style="width: 160px"
      >
        <template #body="slotProps">
          <span
            v-if="slotProps.data.etiketler"
            class="etiket-rozet"
          >{{ slotProps.data.etiketler }}</span>
          <span
            v-else
            class="gizli-veri"
          >-</span>
        </template>
      </Column>
      <Column
        :header="t('common.actions')"
        class="cari-islem-kolon"
        style="width: 156px"
      >
        <template #body="slotProps">
          <div class="satir-islemler">
            <!-- Satir aksiyonu bakiye yonune gore secilir: bakiye < 0 cari bize
                 borclu -> tahsilat; bakiye > 0 biz cariye borcluyuz -> odeme.
                 Sifirda cari turu varsayilani belirler. Ikisi ayri akis (TAHSILAT / ODEME). -->
            <Button
              v-if="aksiyonYonu(slotProps.data) === 'tahsil'"
              icon="pi pi-money-bill"
              :label="t('cariHesaplar.tahsilatAl')"
              class="p-button-sm p-button-outlined cari-aksiyon-btn"
              :title="t('cariHesaplar.tahsilatAl')"
              :aria-label="t('cariHesaplar.tahsilatAl')"
              data-test="cari-tahsilat"
              @click="tahsilatEmit(slotProps.data)"
            />
            <Button
              v-else
              icon="pi pi-wallet"
              :label="t('cariHesaplar.odemeYap')"
              class="p-button-sm p-button-outlined cari-aksiyon-btn"
              :title="t('cariHesaplar.odemeYap')"
              :aria-label="t('cariHesaplar.odemeYap')"
              data-test="cari-odeme"
              @click="odemeEmit(slotProps.data)"
            />
            <SatirEylemleri
              :gorunur="{ duzenle: false, cogalt: false, sil: false }"
              :items="eylemler(slotProps.data)"
              :baslik="slotProps.data.ad"
            />
          </div>
        </template>
      </Column>
      <template #batch-actions>
        <Button
          :label="t('cariHesaplar.topluEposta')"
          icon="pi pi-envelope"
          class="p-button-sm p-button-info"
          @click="topluEmailEmit"
        />
        <!--
              REDTEAM/Faz3.2: `v-permission="'CARI_DELETE'"` burada
              GEREKSIZDI ve yanlisti: backend `CariHesapController:160`
              toplu silmeyi `hasRole('ADMIN')` ile koruyor (tekil silme ise
              `CARI_DELETE` kabul ediyor). `v-if="isAdmin"` zaten vardi ve
              dogru kontrol bu; iki kontrol yan yana birakildiginda biri
              sessizce etkisiz kaliyordu. Yanlis olan silindi.
            -->
        <Button
          v-if="isAdmin"
          :label="t('cariHesaplar.topluSil')"
          icon="pi pi-trash"
          class="p-button-sm p-button-danger"
          @click="batchSilEmit"
        />
        <Button
          :label="t('cariHesaplar.csvAktar')"
          icon="pi pi-download"
          class="p-button-sm p-button-outlined"
          @click="csvEmit"
        />
      </template>
      <template #empty>
        <EmptyState
          v-if="cariHesaplar.length === 0"
          :message="t('cariHesaplar.empty')"
          :sub-message="t('cariHesaplar.emptyHint')"
          illustrasyon="liste"
          icon="pi pi-users"
          :action-label="t('cariHesaplar.emptyAction')"
          action-icon="pi pi-plus"
          @action="yeniEmit"
        />
      </template>
    </AppDataTable>
    <div
      v-if="secili && secili.length"
      class="cari-secili-toplam"
      data-test="cari-secili-toplam"
    >
      <span>{{ t('cariHesaplar.nSecili', { n: secili.length }) }}</span>
      <span aria-hidden="true">·</span>
      <span>{{ t('cariHesaplar.seciliNetBakiye', { tutar: formatCurrency(seciliNetBakiye) }) }}</span>
    </div>
  </div>

  <!-- Kucuk ekran: tablo yerine kart listesi (CSS ile <768px'te gosterilir) -->
  <div
    v-if="!ilkYukleme"
    class="cari-kart-liste"
  >
    <!-- Yeniden yuklemede kartlar bosalmis gibi gorunmesin. -->
    <SkeletonLoader
      v-if="yukleniyor && !cariHesaplar.length"
      :count="4"
      height="84px"
    />
    <ListeDurumu
      v-else-if="hata"
      :hata="hata"
    />
    <div
      v-for="c in (cariHesaplar)"
      :key="c.id"
      class="cari-kart"
    >
      <div class="cari-kart-ust">
        <div class="cari-ad-hucre">
          <img
            v-if="c.fotoThumbUrl || c.fotoUrl"
            :src="c.fotoThumbUrl || c.fotoUrl"
            class="cari-thumb"
            alt=""
            loading="lazy"
            decoding="async"
          >
          <span
            v-else
            class="cari-thumb-yok"
            aria-hidden="true"
          >{{ basHarfler(c.ad) }}</span>
          <div class="cari-kart-baslik">
            <strong>{{ c.ad }}</strong>
            <Tag
              :value="turEtiketi(c.tur)"
              :severity="c.tur === 'Musteri' ? 'info' : c.tur === 'Tedarikci' ? 'warn' : 'secondary'"
            />
          </div>
        </div>
        <span
          class="bakiye-rozet"
          :class="`bakiye-rozet--${bakiyeDurumu(c.bakiye)}`"
          :title="bakiyeBasligi(c.bakiye)"
        >
          <i
            v-if="bakiyeIkonu(c.bakiye)"
            :class="bakiyeIkonu(c.bakiye)"
            aria-hidden="true"
          />
          {{ formatCurrency(Math.abs(c.bakiye || 0)) }}
        </span>
      </div>
      <!-- Tek bilgi satiri: telefon + risk (+ varsa temsilci). -->
      <div
        v-if="c.telefon || c.riskOrani != null || c.temsilciAd || c.odemeVadesi != null"
        class="cari-kart-alt"
      >
        <button
          v-if="c.telefon"
          type="button"
          class="kopyalanabilir kopyalanabilir-btn"
          :aria-label="`${t('cariHesaplar.telefonKopyala')}: ${c.telefon}`"
          :title="t('cariHesaplar.telefonKopyala')"
          @click="kopyala(c.telefon, t('cariHesaplar.telefonKopyalandi'))"
        >
          <i
            class="pi pi-phone"
            aria-hidden="true"
          /> {{ c.telefon }}
        </button>
        <span
          v-if="c.riskOrani != null"
          class="risk-rozet"
          :title="t('cariHesaplar.riskOrani')"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          /> %{{ c.riskOrani }}
        </span>
        <span v-if="c.temsilciAd"><i
          class="pi pi-briefcase"
          aria-hidden="true"
        /> {{ c.temsilciAd }}</span>
        <span
          v-if="c.odemeVadesi != null"
          class="cari-vade"
        ><i
          class="pi pi-clock"
          aria-hidden="true"
        /> {{ vadeEtiketi(c.odemeVadesi) }}</span>
      </div>
      <div class="cari-kart-islemler">
        <Button
          v-if="aksiyonYonu(c) === 'tahsil'"
          icon="pi pi-money-bill"
          :label="t('cariHesaplar.tahsilatAl')"
          class="p-button-sm p-button-outlined cari-aksiyon-btn"
          :title="t('cariHesaplar.tahsilatAl')"
          :aria-label="t('cariHesaplar.tahsilatAl')"
          data-test="cari-tahsilat"
          @click="tahsilatEmit(c)"
        />
        <Button
          v-else
          icon="pi pi-wallet"
          :label="t('cariHesaplar.odemeYap')"
          class="p-button-sm p-button-outlined cari-aksiyon-btn"
          :title="t('cariHesaplar.odemeYap')"
          :aria-label="t('cariHesaplar.odemeYap')"
          data-test="cari-odeme"
          @click="odemeEmit(c)"
        />
        <SatirEylemleri
          :gorunur="{ duzenle: false, cogalt: false, sil: false }"
          :items="eylemler(c)"
          :baslik="c.ad"
        />
      </div>
    </div>

    <EmptyState
      v-if="!hata && (cariHesaplar).length === 0"
      :message="t('cariHesaplar.empty')"
      :sub-message="t('cariHesaplar.emptyHint')"
      illustrasyon="liste"
      icon="pi pi-users"
      :action-label="t('cariHesaplar.emptyAction')"
      action-icon="pi pi-plus"
      @action="yeniEmit"
    />

    <Paginator
      v-if="(toplamKayit || 0) > sayfaBoyutu"
      :first="sayfa * sayfaBoyutu"
      :rows="sayfaBoyutu"
      :total-records="toplamKayit"
      :rows-per-page-options="[10, 20, 50]"
      class="cari-kart-sayfalama"
      @page="sayfaDegistiEmit"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../../utils/format.js'

const props = defineProps({
  cariHesaplar: { type: Array, default: () => [] },
  toplamKayit: { type: [Number, String], default: 0 },
  secili: { type: Array, default: () => [] },
  yukleniyor: { type: Boolean, default: false },
  ilkYukleme: { type: Boolean, default: false },
  yogunluk: { type: String, default: 'comfortable' },
  sayfa: { type: Number, default: 0 },
  sayfaBoyutu: { type: Number, default: 10 },
  siralama: { type: Object, default: () => ({ field: 'ad', order: 1 }) },
  kolonlar: { type: Array, default: () => [] },
  isAdmin: { type: Boolean, default: false },
  hata: { type: [String, Error], default: null },
  eylemler: { type: Function, default: () => [] },
  kopyala: { type: Function, default: () => {} }
})

const emit = defineEmits([
  'update:secili',
  'sayfa-degisti',
  'sirala',
  'tahsilat',
  'odeme',
  'toplu-email',
  'toplu-sil',
  'csv',
  'yeni'
])

const { t } = useI18n()

/** Görseli olmayan carilerde tutarli bas harf avatari. */
const basHarfler = (ad) => {
  const temiz = String(ad || '').trim()
  if (!temiz) return '?'
  const kelimeler = temiz.split(/\s+/).filter(Boolean)
  if (kelimeler.length > 1) return (kelimeler[0][0] + kelimeler[1][0]).toLocaleUpperCase('tr-TR')
  return temiz.slice(0, 2).toLocaleUpperCase('tr-TR')
}

/** Secili carilerin isaretli net bakiyesi (negatif = cari bize borclu). */
const seciliNetBakiye = computed(() =>
  (props.secili || []).reduce((toplam, c) => toplam + (Number(c?.bakiye) || 0), 0)
)

const TUR_ETIKET_ANAHTARLARI = {
  Musteri: 'cariTur.musteri',
  Tedarikci: 'cariTur.tedarikci',
  'Her Ikisi': 'cariTur.herIkisi'
}
/** Ham API degerlerini (Musteri/Tedarikci/Her Ikisi) gorunur etikete cevirir. */
const turEtiketi = (tur) => {
  const anahtar = TUR_ETIKET_ANAHTARLARI[tur]
  return anahtar ? t(anahtar) : (tur || '-')
}
/** Vade 0 ise "Pesin" gosterilir; bos deger "-" kalir. */
const vadeEtiketi = (vade) => {
  if (vade === null || vade === undefined || vade === '') return '-'
  return Number(vade) === 0 ? t('cariHesaplar.pesin') : vade
}

/** Bakiye isareti firma merkezli okunur:
 *  > 0: biz cariye borcluyuz -> odenecek; < 0: cari bize borclu -> tahsil;
 *  = 0: bakiye yok -> notr. */
const bakiyeDurumu = (bakiye) => {
  const deger = Number(bakiye || 0)
  if (deger > 0) return 'odenecek'
  if (deger < 0) return 'tahsil'
  return 'notr'
}
const bakiyeBasligi = (bakiye) => {
  const durum = bakiyeDurumu(bakiye)
  if (durum === 'odenecek') return t('cariHesaplar.odenecek')
  if (durum === 'tahsil') return t('cariHesaplar.tahsilEdilecek')
  return t('cariHesaplar.bakiyeNotr')
}
const bakiyeIkonu = (bakiye) => {
  const durum = bakiyeDurumu(bakiye)
  if (durum === 'odenecek') return 'pi pi-arrow-up-right'
  if (durum === 'tahsil') return 'pi pi-arrow-down-left'
  return null
}
/** Bakiye yonune gore birincil satir aksiyonu:
 *  < 0 cari bize borclu -> tahsilat; > 0 biz cariye borcluyuz -> odeme.
 *  = 0 / null ise cari turu varsayilan: Tedarikci -> odeme, digerleri -> tahsilat. */
const aksiyonYonu = (cari) => {
  const bakiye = Number(cari?.bakiye || 0)
  if (bakiye < 0) return 'tahsil'
  if (bakiye > 0) return 'odeme'
  return cari?.tur === 'Tedarikci' ? 'odeme' : 'tahsil'
}
const seciliGuncelle = (deger) => emit('update:secili', deger)
const sayfaDegistiEmit = (olay) => emit('sayfa-degisti', olay)
const siralaEmit = (olay) => emit('sirala', olay)
const tahsilatEmit = (cari) => emit('tahsilat', cari)
const odemeEmit = (cari) => emit('odeme', cari)
const batchSilEmit = () => emit('toplu-sil')
const csvEmit = () => emit('csv')
const topluEmailEmit = () => emit('toplu-email')
const yeniEmit = () => emit('yeni')
</script>

<style scoped>
/* Secili satir ozeti: tablo altinda, tablo gizliyken (mobil kart) gorunmez. */
.cari-secili-toplam {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-3);
  padding: var(--space-2) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-variant-numeric: tabular-nums;
}
.cari-ad-hucre {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.cari-ad-hucre > span:last-child {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.cari-thumb {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid var(--border);
  flex: 0 0 auto;
}
.cari-thumb-yok {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--accent-border);
  background: var(--accent-soft);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  letter-spacing: 0.02em;
  flex: 0 0 auto;
  user-select: none;
}
.bakiye-rozet {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: 2px var(--space-4);
  border: 1px solid transparent;
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
}
.bakiye-rozet--tahsil {
  background: var(--success-soft);
  border-color: var(--success-border);
  color: var(--success-on-soft);
}
.bakiye-rozet--odenecek {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-on-soft);
}
.bakiye-rozet--notr {
  background: var(--bg-muted);
  color: var(--text-muted);
  border-color: var(--border);
}
.cari-kart-liste {
  display: none;
}
.cari-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  margin-bottom: var(--space-3);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}
.cari-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}
.cari-kart-baslik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.cari-kart-baslik strong {
  color: var(--text-primary);
  font-size: var(--font-lg);
  overflow-wrap: anywhere;
}
.cari-kart-alt {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-4);
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.cari-kart-alt i {
  color: var(--text-muted);
  margin-right: var(--space-1);
}
/* Kart icinde telefon artik gercek buton: klavye ve ekran okuyucu erisir. */
.kopyalanabilir-btn {
  background: none;
  border: 0;
  padding: 0;
  font: inherit;
  color: inherit;
  min-height: 32px;
}
.kopyalanabilir-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.risk-rozet {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: 0 var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.cari-kart-islemler {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding-top: var(--space-3);
  border-top: 1px solid var(--border);
}
.cari-kart-sayfalama {
  justify-content: center;
  margin-top: var(--space-3);
}
@media (max-width: 768px) {
  .table-container {
    display: none;
  }
  .cari-kart-liste {
    display: block;
  }
}
.table-container {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
}
/* Sabit baslik: genis tabloda yatay kaydirma korunur, dikey kaydirma
   tablo kaplamasi icinde kalir ve basliklar ustte tutunur. Mobilde tablo
   zaten gizlenip kart listesi gosterildigi icin kart gorunumunu etkilemez. */
.table-container :deep(.p-datatable-thead > tr > th) {
  position: sticky;
  top: 0;
  z-index: 3;
  background: var(--bg-card);
}
@media (min-width: 769px) {
  .table-container :deep(.p-datatable-wrapper) {
    max-height: min(70vh, 720px);
    overflow-y: auto;
  }
}
.table-container :deep(.cari-secim-kolon),
.table-container :deep(.cari-ad-kolon),
.table-container :deep(.cari-islem-kolon) {
  position: sticky;
  z-index: 2;
  background: var(--bg-card);
}
.table-container :deep(.cari-secim-kolon) {
  left: 0;
  width: 56px;
  min-width: 56px;
  max-width: 56px;
  padding: 8px;
}
.table-container :deep(.cari-ad-kolon) {
  left: 56px;
  box-shadow: 8px 0 12px -12px color-mix(in srgb, var(--black) 80%, transparent);
}
.table-container :deep(.cari-islem-kolon) {
  right: 0;
  box-shadow: -8px 0 12px -12px color-mix(in srgb, var(--black) 80%, transparent);
}
.table-container :deep(thead .cari-secim-kolon),
.table-container :deep(thead .cari-ad-kolon),
.table-container :deep(thead .cari-islem-kolon) {
  z-index: 3;
}
.table-container :deep(.cari-secim-kolon .p-checkbox) {
  width: 40px;
  height: 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.table-container :deep(.cari-secim-kolon .p-checkbox-box) {
  width: 20px;
  height: 20px;
}
.table-container :deep(.cari-islem-kolon .satir-islemler) {
  flex-wrap: nowrap;
  justify-content: flex-end;
}
.satir-islemler {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: nowrap;
}
/* Satir birincil aksiyonu: acik etiketli, sakin outline dugme.
   Ikon aksan rengiyle baskin aksiyonu isaret eder. */
.satir-islemler :deep(.cari-aksiyon-btn) {
  white-space: nowrap;
}
.satir-islemler :deep(.cari-aksiyon-btn .p-button-icon) {
  color: var(--accent-text);
}
.satir-islemler :deep(.cari-aksiyon-btn .p-button-label) {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
}
@media (hover: hover) and (pointer: fine) {
  .satir-islemler :deep(.cari-aksiyon-btn:hover .p-button-label) {
    color: var(--accent-text);
  }
  .kopyalanabilir:hover {
    color: var(--accent-text);
  }
  .kopyalanabilir:hover .kopyala-ikon {
    opacity: 1;
  }
}
.kopyalanabilir {
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}
.kopyala-ikon {
  font-size: var(--font-xs);
  opacity: 0.5;
}
</style>
