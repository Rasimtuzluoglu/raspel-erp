<template>
  <PanelKart
    :baslik="t('dashboard.kokpitFaturaSiparisBaslik')"
    ikon="pi pi-file"
    :yukleniyor="yukleniyor"
    :hata="hata"
    :heading-level="3"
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
        <span class="fatura-stat-etiket">{{ t('dashboard.kokpitFaturaSiparisSiparisDurumlari') }}</span>
        <strong class="fatura-stat-deger">{{ acikSiparis }}</strong>
        <span class="fatura-stat-alt">{{ t('dashboard.kokpitAdet') }}</span>
      </div>
    </div>

    <div
      class="fatura-pipeline"
      data-test="fatura-pipeline"
    >
      <span class="fatura-bolum-baslik">{{ t('dashboard.kokpitFaturaSiparisDurumlar') }}</span>
      <div class="fatura-donut-satir">
        <DonutHalka
          :dilimler="faturaDilimleri"
          :merkez-etiket="t('dashboard.kokpitFaturaAdet')"
          :bos-metin="t('dashboard.kokpitFaturaSiparisBos')"
          :lejant-goster="false"
          data-test="fatura-donut"
        />
        <PipelineKovalari
          :kovalar="durumlar"
          :para-birimi="paraBirimi"
          :bos-metin="t('dashboard.kokpitFaturaSiparisBos')"
          @kova-sec="durumDetay"
        />
      </div>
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
  </PanelKart>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import PanelKart from '../../PanelKart.vue'
import MiniTablo from './MiniTablo.vue'
import PipelineKovalari from './PipelineKovalari.vue'
import DonutHalka from './DonutHalka.vue'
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

/** Fatura durumlarÄ±nÄ±n donut tonu (semantik token sÄ±nÄ±fÄ±). */
const DURUM_TON = {
  VADESI_GECEN: 'kritik',
  TAHSIL_EDILDI: 'olumlu',
  KESILDI: 'ana',
  TEKLIF: 'bilgi',
  TASLAK: 'notr',
  IPTAL: 'notr',
  DIGER: 'notr'
}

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

const faturaDilimleri = computed(() =>
  durumlar.value.map((kova) => ({
    anahtar: kova.anahtar,
    etiket: kova.etiket,
    deger: Number(kova.adet) || 0,
    ton: DURUM_TON[kova.anahtar] || 'ana'
  }))
)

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
  (Array.isArray(veriDegeri.value.vadesiGecenFaturalar) ? veriDegeri.value.vadesiGecenFaturalar : []).slice(0, 3)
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
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
.fatura-hizli-islem {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  min-height: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  padding: 0 var(--space-3);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-xs);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
}
.bolum-hizli-link {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  min-height: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  font-size: var(--font-xs);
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
  width: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  height: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-xs);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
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
  gap: 2px;
  min-width: 0;
  padding: var(--space-3) var(--space-4);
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
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-muted);
}
.fatura-stat-deger {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-lg);
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.fatura-stat-alt {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  color: var(--text-muted);
}
.fatura-pipeline,
.fatura-vadesi-gecen {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.fatura-donut-satir {
  display: grid;
  grid-template-columns: 140px minmax(0, 1fr);
  align-items: center;
  gap: var(--space-5);
  min-width: 0;
}
.fatura-bolum-baslik {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-muted);
}
.finans-detay-buton {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  align-self: flex-end;
  width: auto;
  min-height: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  padding: 0 2px;
  border: 0;
  background: transparent;
  color: var(--accent-text);
  font-size: var(--font-xs);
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
  font-size: var(--font-xs);
}
@media (pointer: coarse) {
  .fatura-satir-tahsilat {
    width: 44px;
    height: 44px;
  }
}
@media (max-width: 600px) {
  .finans-detay-buton {
    width: 100%;
    min-height: 44px;
    justify-content: center;
  }
  .fatura-donut-satir {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-3);
  }
}
</style>