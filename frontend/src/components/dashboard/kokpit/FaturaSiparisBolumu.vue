<template>
  <FinansKarti
    :baslik="t('dashboard.kokpitFaturaSiparisBaslik')"
    :alt-baslik="t('dashboard.kokpitFaturaSiparisAltBaslik')"
    ikon="pi pi-file-invoice"
    :yukleniyor="yukleniyor"
    :hata="hata"
    data-test="fatura-siparis-bolumu"
  >
    <template #ust>
      <router-link
        to="/faturalar?yeni=1"
        class="bolum-hizli-link"
        data-test="fatura-yeni-link"
      >
        {{ t('dashboard.yeniFatura') }}
        <i
          class="pi pi-arrow-up-right"
          aria-hidden="true"
        />
      </router-link>
      <button
        type="button"
        class="fatura-hizli-islem"
        data-test="fatura-tahsilat"
        @click="emit('hizli-islem', 'tahsilat')"
      >
        <i
          class="pi pi-wallet"
          aria-hidden="true"
        />
        {{ t('dashboard.kokpitTahsilat') }}
      </button>
    </template>

    <div class="fatura-ozet">
      <div class="fatura-stat fatura-stat--kritik">
        <span class="fatura-stat-etiket">{{ t('dashboard.kokpitFaturaSiparisVadesiGecen') }}</span>
        <strong class="fatura-stat-deger gizli-veri">{{ formatPara(vadesiGecenTutar, paraBirimi) }}</strong>
        <span class="fatura-stat-alt">{{ vadesiGecenAdet }} {{ t('dashboard.kokpitFaturaAdet') }}</span>
      </div>
      <div class="fatura-stat">
        <span class="fatura-stat-etiket">{{ t('dashboard.kokpitFaturaSiparisTahsilatOrani') }}</span>
        <strong
          class="fatura-stat-deger"
          :class="'fatura-stat-deger--' + tahsilatSeviyesi"
        >{{ tahsilatOraniMetni }}</strong>
        <span class="fatura-stat-alt">{{ t('dashboard.kokpitFaturaSiparisDurumlar') }}</span>
      </div>
      <div class="fatura-stat">
        <span class="fatura-stat-etiket">{{ t('dashboard.kokpitFaturaSiparisSiparisDurumlari') }}</span>
        <strong class="fatura-stat-deger">{{ acikSiparis }}</strong>
        <span class="fatura-stat-alt">{{ t('dashboard.kokpitAdet') }}</span>
      </div>
    </div>

    <div
      class="fatura-performans"
      :class="'fatura-performans--' + tahsilatSeviyesi"
      data-test="fatura-tahsilat-performansi"
    >
      <div class="fatura-performans-ust">
        <span>{{ t('dashboard.kokpitFaturaSiparisTahsilatPerformansi') }}</span>
        <strong>{{ tahsilatOraniMetni }}</strong>
      </div>
      <div class="fatura-performans-bar">
        <span :style="{ width: `${tahsilatOraniDegeri}%` }" />
      </div>
    </div>

    <div
      class="fatura-pipeline"
      data-test="fatura-pipeline"
    >
      <span class="fatura-bolum-baslik">{{ t('dashboard.kokpitFaturaSiparisDurumlar') }}</span>
      <div
        v-if="durumToplamAdet > 0"
        class="fatura-durum-bar"
        role="img"
        :aria-label="t('dashboard.kokpitFaturaSiparisDurumlar')"
      >
        <span
          v-for="kova in durumBarKovalari"
          :key="`durum-bar-${kova.anahtar}`"
          :class="durumRenkSinifi(kova.anahtar)"
          :style="{ width: `${durumOrani(kova)}%` }"
        />
      </div>
      <PipelineKovalari
        :kovalar="durumlar"
        :para-birimi="paraBirimi"
        :bos-metin="t('dashboard.kokpitFaturaSiparisBos')"
        @kova-sec="durumDetay"
      />
    </div>

    <div class="fatura-pipeline fatura-pipeline--siparis">
      <span class="fatura-bolum-baslik">{{ t('dashboard.kokpitFaturaSiparisSiparisDurumlari') }}</span>
      <PipelineKovalari
        :kovalar="siparisDurumlari"
        :para-birimi="paraBirimi"
        :bos-metin="t('dashboard.kokpitFaturaSiparisBos')"
        data-test="siparis-pipeline"
        @kova-sec="siparisDetay"
      />
    </div>

    <div
      class="fatura-vadesi-gecen"
      data-test="fatura-vadesi-gecen"
    >
      <span class="fatura-bolum-baslik">{{ t('dashboard.kokpitFaturaSiparisVadesiGecen') }}</span>
      <MiniTablo
        :kolonlar="vadeKolonlari"
        :satirlar="vadesiGecenFaturalar"
        :bos-metin="t('dashboard.kokpitFaturaSiparisBos')"
        :para-birimi="paraBirimi"
        :baslik="t('dashboard.kokpitFaturaSiparisVadesiGecen')"
        data-test="vadesi-gecen-tablo"
        @satir-sec="faturaDetay"
      >
        <template #hucre-islem="{ satir }">
          <button
            v-if="satir.cariId"
            type="button"
            class="fatura-satir-tahsilat"
            :data-test="`fatura-satir-tahsilat-${satir.faturaId}`"
            :aria-label="t('dashboard.kokpitTahsilat')"
            @click.stop="emit('hizli-islem', 'tahsilat', satir.cariId)"
          >
            <i
              class="pi pi-wallet"
              aria-hidden="true"
            />
          </button>
        </template>
      </MiniTablo>
    </div>

    <template #alt>
      <button
        type="button"
        class="finans-detay-buton"
        data-test="fatura-detay"
        @click="emit('detay', hedef)"
      >
        {{ t('dashboard.kokpitTumunuGor') }}
        <i
          class="pi pi-arrow-right"
          aria-hidden="true"
        />
      </button>
    </template>
  </FinansKarti>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import FinansKarti from './FinansKarti.vue'
import MiniTablo from './MiniTablo.vue'
import PipelineKovalari from './PipelineKovalari.vue'
import { formatPara } from '../../../utils/format.js'

const props = defineProps({
  veri: { type: Object, default: null },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: String, default: null },
  paraBirimi: { type: String, default: 'TRY' }
})

const emit = defineEmits(['detay', 'hizli-islem'])
const { t, te } = useI18n()

const veriDegeri = computed(() => props.veri || {})
const vadesiGecenTutar = computed(() => Number(veriDegeri.value.vadesiGecenTutar) || 0)
const vadesiGecenAdet = computed(() => Number(veriDegeri.value.vadesiGecenAdet) || 0)
const hedef = computed(() => veriDegeri.value.hedef || { route: '/tahsilat', query: {} })

/** Ham oran gecerli mi? Null/eksik/sayisal olmayan deger notr sayilir. */
const tahsilatGecerli = computed(() => {
  const ham = veriDegeri.value.tahsilatOrani
  if (ham === null || ham === undefined || ham === '') return false
  return Number.isFinite(Number(ham))
})

const tahsilatOraniMetni = computed(() => {
  if (!tahsilatGecerli.value) return '—'
  const deger = Number(veriDegeri.value.tahsilatOrani)
  return `${deger.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}%`
})

const tahsilatOraniDegeri = computed(() => {
  if (!tahsilatGecerli.value) return 0
  return Math.min(100, Math.max(0, Number(veriDegeri.value.tahsilatOrani)))
})

const tahsilatSeviyesi = computed(() => {
  if (!tahsilatGecerli.value) return 'notr'
  const oran = tahsilatOraniDegeri.value
  if (oran >= 80) return 'iyi'
  if (oran >= 50) return 'uyari'
  return 'kotu'
})

const siparisDurumAnahtarlari = {
  TEKLIF: 'dashboard.siparisDurumTeklif',
  SIPARIS: 'dashboard.siparisDurumSiparis',
  BEKLIYOR: 'dashboard.siparisDurumBekliyor',
  HAZIRLANIYOR: 'dashboard.siparisDurumHazirlaniyor',
  YOLDA: 'dashboard.siparisDurumYolda',
  TESLIM_EDILDI: 'dashboard.siparisDurumTeslimEdildi',
  FATURA_KESILDI: 'dashboard.siparisDurumFaturaKesildi',
  IPTAL: 'dashboard.siparisDurumIptal'
}

const durumlar = computed(() =>
  (Array.isArray(veriDegeri.value.durumlar) ? veriDegeri.value.durumlar : []).map((kova) => {
    const anahtar = `dashboard.kokpitFaturaDurum${kova.anahtar}`
    return {
      ...kova,
      etiket: te(anahtar) ? t(anahtar) : kova.etiket
    }
  })
)

const durumBarKovalari = computed(() => {
  const cekirdek = new Set(['TASLAK', 'TEKLIF', 'KESILDI', 'IPTAL'])
  return durumlar.value.filter((kova) => cekirdek.has(kova.anahtar))
})

const durumToplamAdet = computed(() =>
  durumBarKovalari.value.reduce((toplam, kova) => toplam + (Number(kova.adet) || 0), 0)
)

const durumOrani = (kova) => {
  if (durumToplamAdet.value <= 0) return 0
  return ((Number(kova.adet) || 0) / durumToplamAdet.value) * 100
}

const durumRenkSinifi = (anahtar) => {
  switch (anahtar) {
    case 'VADESI_GECEN':
      return 'fatura-durum-bar--kritik'
    case 'TAHSIL_EDILDI':
      return 'fatura-durum-bar--olumlu'
    case 'KESILDI':
      return 'fatura-durum-bar--ana'
    case 'TEKLIF':
      return 'fatura-durum-bar--bilgi'
    default:
      return 'fatura-durum-bar--notr'
  }
}

const siparisDurumlari = computed(() =>
  (Array.isArray(veriDegeri.value.siparisDurumlari) ? veriDegeri.value.siparisDurumlari : []).map((kova) => {
    const anahtar = siparisDurumAnahtarlari[kova.anahtar]
    return {
      ...kova,
      etiket: anahtar && te(anahtar) ? t(anahtar) : kova.etiket
    }
  })
)

const acikSiparis = computed(() =>
  siparisDurumlari.value
    .filter((kova) => kova.anahtar !== 'TESLIM_EDILDI' && kova.anahtar !== 'IPTAL')
    .reduce((toplam, kova) => toplam + (Number(kova.adet) || 0), 0)
)

const vadesiGecenFaturalar = computed(() =>
  (Array.isArray(veriDegeri.value.vadesiGecenFaturalar) ? veriDegeri.value.vadesiGecenFaturalar : []).slice(0, 8)
)

const vadeKolonlari = [
  { anahtar: 'faturaNumarasi', etiket: t('dashboard.kokpitFaturaSiparisFaturaNo') },
  { anahtar: 'cariAd', etiket: t('dashboard.kokpitFaturaSiparisCari'), mobilGizle: true },
  { anahtar: 'vadeTarihi', etiket: t('dashboard.kokpitFaturaSiparisVade'), bicim: 'tarih', mobilGizle: true },
  { anahtar: 'kalanTutar', etiket: t('dashboard.kokpitFaturaSiparisKalan'), hiza: 'sag', bicim: 'para' },
  { anahtar: 'islem', etiket: '', erisilebilirEtiket: t('dashboard.kokpitIslem'), hiza: 'sag' }
]

const durumDetay = (kova) => {
  if (kova?.anahtar === 'VADESI_GECEN') {
    emit('detay', { route: '/tahsilat', query: {} })
    return
  }
  if (kova?.anahtar === 'TAHSIL_EDILDI') {
    emit('detay', { route: '/faturalar', query: { odemeDurumu: 'ODENDI' } })
    return
  }
  emit('detay', { route: '/faturalar', query: { durum: kova?.anahtar || '' } })
}

const siparisDetay = (kova) => {
  emit('detay', { route: '/siparisler', query: { durum: kova?.anahtar || '' } })
}

const faturaDetay = (satir) => {
  if (!satir?.faturaNumarasi) return
  emit('detay', { route: '/faturalar', query: { no: satir.faturaNumarasi } })
}
</script>

<style scoped>
.fatura-ozet {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
}
.fatura-hizli-islem {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 3px 6px;
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-xs);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
}
.bolum-hizli-link {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-text);
  text-decoration: none;
  white-space: nowrap;
}
.bolum-hizli-link:hover,
.bolum-hizli-link:focus-visible {
  color: var(--accent-text);
  text-decoration: underline;
}
.bolum-hizli-link:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.bolum-hizli-link i {
  font-size: var(--font-xs);
}
.fatura-satir-tahsilat {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-xs);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: 12px;
  cursor: pointer;
}
.fatura-satir-tahsilat:hover,
.fatura-satir-tahsilat:focus-visible {
  background: var(--accent-soft-strong);
}
.fatura-satir-tahsilat:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.fatura-hizli-islem:hover,
.fatura-hizli-islem:focus-visible {
  background: var(--accent-soft-strong);
}
.fatura-hizli-islem:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.fatura-stat {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
  padding: 7px 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
}
.fatura-stat--kritik {
  border-color: var(--danger-border);
  background: var(--danger-soft);
}
.fatura-stat-etiket {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-muted);
}
.fatura-stat-deger {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.fatura-stat-alt {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: var(--text-muted);
}
.fatura-performans {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 6px 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
}
.fatura-performans-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  color: var(--text-muted);
}
.fatura-performans-ust strong {
  font-size: 12px;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.fatura-performans-bar {
  width: 100%;
  height: 7px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-secondary);
}
.fatura-performans-bar span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--text-muted);
  transition: width var(--dur-base) var(--ease-standard);
}
/* Tahsilat orani esigi Alacak/Verecek kartiyla ayni: >=80 iyi, >=50 uyari, <50 kotu. */
.fatura-performans--iyi .fatura-performans-bar span {
  background: var(--success);
}
.fatura-performans--uyari .fatura-performans-bar span {
  background: var(--warning);
}
.fatura-performans--kotu .fatura-performans-bar span {
  background: var(--danger);
}
.fatura-performans--iyi .fatura-performans-ust strong,
.fatura-stat-deger--iyi {
  color: var(--success-text);
}
.fatura-performans--uyari .fatura-performans-ust strong,
.fatura-stat-deger--uyari {
  color: var(--warning-text);
}
.fatura-performans--kotu .fatura-performans-ust strong,
.fatura-stat-deger--kotu {
  color: var(--danger-text);
}
.fatura-performans--notr .fatura-performans-ust strong,
.fatura-stat-deger--notr {
  color: var(--text-muted);
}
.fatura-durum-bar {
  display: flex;
  width: 100%;
  height: 7px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.fatura-durum-bar span {
  height: 100%;
  min-width: 1px;
}
.fatura-durum-bar--notr {
  background: var(--text-muted);
}
.fatura-durum-bar--bilgi {
  background: var(--info);
}
.fatura-durum-bar--ana {
  background: var(--accent);
}
.fatura-durum-bar--kritik {
  background: var(--danger);
}
.fatura-durum-bar--olumlu {
  background: var(--success);
}
.fatura-pipeline,
.fatura-vadesi-gecen {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
}
.fatura-bolum-baslik {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-muted);
}
.finans-detay-buton {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  align-self: flex-end;
  width: auto;
  padding: 4px 2px;
  border: 0;
  background: transparent;
  color: var(--accent-text);
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.finans-detay-buton:hover,
.finans-detay-buton:focus-visible {
  color: var(--accent-text);
  text-decoration: underline;
}
.finans-detay-buton:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.finans-detay-buton i {
  font-size: 12px;
}
@media (max-width: 600px) {
  .finans-detay-buton {
    width: 100%;
    min-height: 44px;
    justify-content: center;
  }
  .fatura-ozet {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
