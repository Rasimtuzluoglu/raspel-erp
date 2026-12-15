<template>
  <section
    class="kokpit-grafikler"
    data-test="kokpit-grafikler"
    :aria-busy="yukleniyor && !veriVar ? 'true' : undefined"
  >
    <!-- Satış Kategorileri (4) + Aylık Gelir/Gider (8) -->
    <FinansKarti
      class="grafik-kart grafik-kart--4"
      :baslik="t('dashboard.kokpitSatisKategorileri')"
      ikon="pi pi-chart-pie"
      data-test="grafik-kategori-karti"
    >
      <template #ust>
        <span
          v-if="kategoriDilimleri.length > 0"
          class="grafik-ust-ozet"
          :title="enBuyukKategori?.etiket"
        >
          {{ enBuyukKategori?.etiket }} · {{ bicimPay(enBuyukKategori?.pay) }}
        </span>
      </template>
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-kategori-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <button
          type="button"
          class="grafik-yenile"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </button>
      </p>
      <p
        v-else-if="kategoriDilimleri.length === 0"
        class="grafik-mesaj"
        data-test="grafik-kategori-bos"
      >
        <i
          class="pi pi-chart-pie"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <div
        v-else
        class="kategori-donut"
      >
        <DonutHalka
          :dilimler="kategoriDilimleri"
          deger-bicimi="para"
          :para-birimi="paraBirimi"
          :merkez-etiket="t('dashboard.kokpitSatisKategorileriToplam')"
          :bos-metin="t('dashboard.kokpitGrafikBos')"
          data-test="satis-kategorileri-donut"
        />
      </div>
    </FinansKarti>

    <FinansKarti
      class="grafik-kart grafik-kart--8"
      :baslik="t('dashboard.kokpitAylikGelirGider')"
      ikon="pi pi-chart-bar"
      data-test="grafik-gelir-gider-karti"
    >
      <template #ust>
        <span
          v-if="gelirGiderVar"
          class="grafik-ust-ozet"
        >
          {{ t('dashboard.kokpitNakitNet') }}:
          <strong class="gizli-veri">{{ formatPara(toplamGelir - toplamGider, paraBirimi) }}</strong>
        </span>
      </template>
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-gelir-gider-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <button
          type="button"
          class="grafik-yenile"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </button>
      </p>
      <p
        v-else-if="!gelirGiderVar"
        class="grafik-mesaj"
        data-test="grafik-gelir-gider-bos"
      >
        <i
          class="pi pi-chart-bar"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <div
        v-else
        class="gelir-gider-grafik"
      >
        <BuyukGrafik
          tip="bar"
          :etiketler="ayEtiketleri"
          :seriler="gelirGiderSerileri"
          :yukseklik="grafikYukseklik"
          :y-tik-sayisi="4"
          :para-birimi="paraBirimi"
          :aria-label="t('dashboard.kokpitAylikGelirGider')"
          data-test="gelir-gider-grafik"
        />
        <div class="grafik-toplam">
          <span>
            {{ t('dashboard.kokpitGelir') }}:
            <strong class="gizli-veri">{{ formatPara(toplamGelir, paraBirimi) }}</strong>
          </span>
          <span>
            {{ t('dashboard.kokpitGider') }}:
            <strong class="gizli-veri">{{ formatPara(toplamGider, paraBirimi) }}</strong>
          </span>
        </div>
      </div>
    </FinansKarti>

    <!-- En Çok Satan Ürünler (8) + Kasa/Banka (4) -->
    <FinansKarti
      class="grafik-kart grafik-kart--8"
      :baslik="t('dashboard.kokpitEnCokSatanlar')"
      ikon="pi pi-trophy"
      data-test="grafik-en-cok-satan-karti"
    >
      <template #ust>
        <span
          v-if="enCokSatanlar.length > 0"
          class="grafik-ust-ozet"
        >
          <strong>{{ toplamSatisMiktari }}</strong> {{ t('dashboard.kokpitAdet') }}
        </span>
      </template>
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-en-cok-satan-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <button
          type="button"
          class="grafik-yenile"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </button>
      </p>
      <p
        v-else-if="enCokSatanlar.length === 0"
        class="grafik-mesaj"
        data-test="grafik-en-cok-satan-bos"
      >
        <i
          class="pi pi-trophy"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <YatayBarGrafik
        v-else
        :ogeler="enCokSatanlar"
        :birim-etiketi="t('dashboard.kokpitAdet')"
        :limit="6"
        :bos-metin="t('dashboard.kokpitGrafikBos')"
        :aria-label="t('dashboard.kokpitEnCokSatanlar')"
        data-test="en-cok-satanlar-grafik"
      />
    </FinansKarti>

    <FinansKarti
      class="grafik-kart grafik-kart--4"
      :baslik="t('dashboard.kokpitKasaBanka')"
      ikon="pi pi-wallet"
      data-test="grafik-kasa-banka-karti"
    >
      <template #ust>
        <span
          v-if="kasaBankaOzet"
          class="grafik-ust-ozet"
        >
          {{ kasaBankaOzet }}
        </span>
      </template>
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-kasa-banka-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <button
          type="button"
          class="grafik-yenile"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </button>
      </p>
      <p
        v-else-if="kasaBankaDilimleri.length === 0"
        class="grafik-mesaj"
        data-test="grafik-kasa-banka-bos"
      >
        <i
          class="pi pi-wallet"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <div
        v-else
        class="kategori-donut"
      >
        <DonutHalka
          :dilimler="kasaBankaDilimleri"
          deger-bicimi="para"
          :para-birimi="paraBirimi"
          :merkez-etiket="t('dashboard.kokpitSatisKategorileriToplam')"
          :bos-metin="t('dashboard.kokpitGrafikBos')"
          data-test="kasa-banka-donut"
        />
      </div>
    </FinansKarti>

    <!-- Son satır: Stok Değeri + (varsa) Hedef Gerçekleşme + (varsa) Bütçe/Gerçekleşen -->
    <FinansKarti
      :class="['grafik-kart', `grafik-kart--${sonSatirSpan}`]"
      :baslik="t('dashboard.kokpitStokDegeri')"
      ikon="pi pi-box"
      data-test="grafik-stok-karti"
    >
      <template #ust>
        <span
          v-if="stokToplam > 0"
          class="grafik-ust-ozet"
        >
          <strong class="gizli-veri">{{ formatPara(stokToplam, paraBirimi) }}</strong>
        </span>
        <span
          v-if="stokKritikAdet > 0"
          class="grafik-rozet grafik-rozet--uyari"
        >{{ t('dashboard.kokpitKritikKalem', { n: stokKritikAdet }) }}</span>
      </template>
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <p
        v-else-if="hata && !veriVar"
        class="grafik-mesaj grafik-mesaj--hata"
        role="alert"
        data-test="grafik-stok-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikHata') }}</span>
        <button
          type="button"
          class="grafik-yenile"
          @click="emit('yenile')"
        >
          {{ t('dashboard.kokpitGrafikYenile') }}
        </button>
      </p>
      <p
        v-else-if="stokKategorileri.length === 0"
        class="grafik-mesaj"
        data-test="grafik-stok-bos"
      >
        <i
          class="pi pi-box"
          aria-hidden="true"
        />
        <span>{{ t('dashboard.kokpitGrafikBos') }}</span>
      </p>
      <YatayBarGrafik
        v-else
        :ogeler="stokKategorileri"
        deger-bicimi="para"
        :para-birimi="paraBirimi"
        :limit="6"
        :bos-metin="t('dashboard.kokpitGrafikBos')"
        :aria-label="t('dashboard.kokpitStokDegeri')"
        data-test="stok-deger-grafik"
      />
    </FinansKarti>

    <FinansKarti
      v-if="hedefVar"
      :class="['grafik-kart', `grafik-kart--${sonSatirSpan}`]"
      :baslik="t('dashboard.kokpitHedefGerceklesme')"
      ikon="pi pi-percentage"
      data-test="grafik-hedef-karti"
    >
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <div
        v-else
        class="hedef-gaugeler"
      >
        <GaugeHalka
          v-if="hedefCiro > 0"
          :yuzde="ciroYuzde"
          :etiket="t('dashboard.kokpitKarMarjCiro')"
          :deger-metni="formatPara(hedef?.gerceklesen, paraBirimi)"
          :hedef-metni="`/ ${formatPara(hedef?.ciro, paraBirimi)}`"
          ton="vurgu"
          data-test="hedef-ciro-gauge"
        />
        <GaugeHalka
          v-if="hedefKar > 0"
          :yuzde="karYuzde"
          :etiket="t('dashboard.kokpitKarMarjKar')"
          :deger-metni="formatPara(hedef?.kar, paraBirimi)"
          :hedef-metni="`/ ${formatPara(hedef?.hedefKar, paraBirimi)}`"
          ton="bilgi"
          data-test="hedef-kar-gauge"
        />
      </div>
    </FinansKarti>

    <FinansKarti
      v-if="butceVar"
      :class="['grafik-kart', `grafik-kart--${sonSatirSpan}`]"
      :baslik="t('dashboard.kokpitButceGerceklesen')"
      ikon="pi pi-chart-bar"
      data-test="grafik-butce-karti"
    >
      <div
        v-if="yukleniyor && !veriVar"
        class="grafik-iskelet"
        aria-hidden="true"
      />
      <div
        v-else
        class="butce-liste"
      >
        <div
          v-for="kalem in butceKalemleri"
          :key="kalem.anahtar"
          class="butce-satir"
        >
          <div class="butce-ust">
            <span class="butce-kategori">{{ kalem.kategori }}</span>
            <span class="butce-deger gizli-veri">{{ formatPara(kalem.gerceklesen, paraBirimi) }} / {{ formatPara(kalem.butce, paraBirimi) }}</span>
          </div>
          <div
            class="butce-iz"
            role="img"
            :aria-label="`${kalem.kategori}: ${kalem.oranMetni}`"
          >
            <span
              class="butce-dolgu"
              :class="{ 'butce-dolgu--asiri': kalem.oran > 100 }"
              :style="{ '--bar-oran': kalem.oranOrani }"
            />
          </div>
        </div>
      </div>
    </FinansKarti>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import FinansKarti from './FinansKarti.vue'
import DonutHalka from './DonutHalka.vue'
import BuyukGrafik from './BuyukGrafik.vue'
import YatayBarGrafik from './YatayBarGrafik.vue'
import GaugeHalka from './GaugeHalka.vue'
import { formatPara } from '../../../utils/format.js'
import { useMobilEkran } from '../../../composables/useMobilEkran.js'

const props = defineProps({
  grafikler: { type: Object, default: null },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: String, default: null },
  paraBirimi: { type: String, default: 'TRY' }
})

const emit = defineEmits(['yenile'])

const { t, locale } = useI18n()
const mobil = useMobilEkran('(max-width: 900px)')

const KATEGORI_TONLARI = ['ana', 'bilgi', 'mor', 'uyari', 'olumlu', 'notr']
const EN_FAZLA_KATEGORI = 6

const veriVar = computed(() => !!props.grafikler)
const veri = computed(() => props.grafikler || {})

const sayi = (deger) => {
  const n = Number(deger)
  return Number.isFinite(n) && n > 0 ? n : 0
}

const bicimPay = (pay) => {
  const sayisal = Number(pay)
  if (!Number.isFinite(sayisal)) return '%0'
  return `%${sayisal.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}`
}

// --- Satış kategorileri -------------------------------------------------------
const kategoriler = computed(() => {
  const liste = Array.isArray(veri.value.kategoriSatislari) ? veri.value.kategoriSatislari : []
  return liste
    .map((kalem, index) => ({
      etiket: kalem?.kategori || `#${index + 1}`,
      deger: sayi(kalem?.tutar)
    }))
    .filter((kalem) => kalem.deger > 0)
    .sort((a, b) => b.deger - a.deger)
})

const kategoriToplami = computed(() => kategoriler.value.reduce((acc, kalem) => acc + kalem.deger, 0))

const kategoriDilimleri = computed(() => {
  const liste = kategoriler.value
  if (liste.length === 0) return []
  if (liste.length <= EN_FAZLA_KATEGORI) {
    return liste.map((kalem, index) => ({
      anahtar: `kategori-${index}`,
      etiket: kalem.etiket,
      deger: kalem.deger,
      ton: KATEGORI_TONLARI[index % KATEGORI_TONLARI.length]
    }))
  }
  const ilk = liste.slice(0, EN_FAZLA_KATEGORI - 1).map((kalem, index) => ({
    anahtar: `kategori-${index}`,
    etiket: kalem.etiket,
    deger: kalem.deger,
    ton: KATEGORI_TONLARI[index % KATEGORI_TONLARI.length]
  }))
  const diger = liste.slice(EN_FAZLA_KATEGORI - 1).reduce((acc, kalem) => acc + kalem.deger, 0)
  return [
    ...ilk,
    {
      anahtar: 'diger',
      etiket: t('dashboard.kokpitDiger'),
      deger: diger,
      ton: KATEGORI_TONLARI[KATEGORI_TONLARI.length - 1]
    }
  ]
})

const enBuyukKategori = computed(() => {
  const ilk = kategoriDilimleri.value[0]
  if (!ilk || kategoriToplami.value <= 0) return null
  return { etiket: ilk.etiket, pay: (ilk.deger / kategoriToplami.value) * 100 }
})

// --- Aylık gelir / gider ------------------------------------------------------
const ayEtiketi = (ay) => {
  const [yil, ayNo] = String(ay || '').split('-').map(Number)
  if (!yil || !ayNo) return ay || ''
  return new Date(yil, ayNo - 1, 1).toLocaleDateString(locale.value || 'tr-TR', { month: 'short' })
}

const aylik = computed(() => {
  const liste = Array.isArray(veri.value.aylikGelirGider) ? veri.value.aylikGelirGider : []
  return [...liste].sort((a, b) => String(a?.ay || '').localeCompare(String(b?.ay || '')))
})

const ayEtiketleri = computed(() => aylik.value.map((satir) => ayEtiketi(satir?.ay)))
const gelirSerisi = computed(() => aylik.value.map((satir) => Number(satir?.gelir) || 0))
const giderSerisi = computed(() => aylik.value.map((satir) => Number(satir?.gider) || 0))
const gelirGiderVar = computed(() =>
  aylik.value.length > 0 &&
  (gelirSerisi.value.some((deger) => deger > 0) || giderSerisi.value.some((deger) => deger > 0))
)
const gelirGiderSerileri = computed(() => [
  { ad: t('dashboard.kokpitGelir'), degerler: gelirSerisi.value, renk: 'var(--accent)' },
  { ad: t('dashboard.kokpitGider'), degerler: giderSerisi.value, renk: 'var(--danger)' }
])
const toplamGelir = computed(() => gelirSerisi.value.reduce((acc, deger) => acc + deger, 0))
const toplamGider = computed(() => giderSerisi.value.reduce((acc, deger) => acc + deger, 0))

// --- En çok satan ürünler -----------------------------------------------------
const enCokSatanlar = computed(() => {
  const liste = Array.isArray(veri.value.enCokSatanlar) ? veri.value.enCokSatanlar : []
  return liste
    .map((urun, index) => ({
      anahtar: urun?.stokKodu || `urun-${index}`,
      etiket: urun?.stokAd || `#${index + 1}`,
      altEtiket: urun?.stokKodu || '',
      deger: sayi(urun?.satisMiktari)
    }))
    .filter((urun) => urun.deger > 0)
})
const toplamSatisMiktari = computed(() => enCokSatanlar.value.reduce((acc, urun) => acc + urun.deger, 0))

// --- Kasa / Banka -------------------------------------------------------------
const kasaBanka = computed(() => veri.value.kasaBanka || null)
const kasaBankaDilimleri = computed(() => {
  const kb = kasaBanka.value
  if (!kb) return []
  return [
    { anahtar: 'kasa', etiket: t('dashboard.kokpitNakitKasa'), deger: sayi(kb.kasa), ton: 'ana' },
    { anahtar: 'banka', etiket: t('dashboard.kokpitNakitBanka'), deger: sayi(kb.banka), ton: 'bilgi' }
  ].filter((dilim) => dilim.deger > 0)
})
const kasaBankaToplam = computed(() => kasaBankaDilimleri.value.reduce((acc, dilim) => acc + dilim.deger, 0))
const kasaBankaOzet = computed(() => {
  if (kasaBankaToplam.value <= 0) return ''
  const kasa = kasaBankaDilimleri.value.find((dilim) => dilim.anahtar === 'kasa')
  if (!kasa) return ''
  return `${t('dashboard.kokpitNakitKasa')} ${bicimPay((kasa.deger / kasaBankaToplam.value) * 100)}`
})

// --- Stok değeri --------------------------------------------------------------
const stokDegeri = computed(() => veri.value.stokDegeri || null)
const stokKategorileri = computed(() => {
  const liste = Array.isArray(stokDegeri.value?.kategoriler) ? stokDegeri.value.kategoriler : []
  return liste
    .map((kalem, index) => ({
      anahtar: `stok-${index}`,
      etiket: kalem?.kategori || `#${index + 1}`,
      deger: sayi(kalem?.deger),
      ikinciEtiket: kalem?.adet !== null && kalem?.adet !== undefined
        ? `${kalem.adet} ${t('dashboard.kokpitAdet')}`
        : ''
    }))
    .filter((kalem) => kalem.deger > 0)
})
const stokToplam = computed(() => {
  const ham = Number(stokDegeri.value?.toplamDeger)
  if (Number.isFinite(ham) && ham > 0) return ham
  return stokKategorileri.value.reduce((acc, kalem) => acc + kalem.deger, 0)
})
const stokKritikAdet = computed(() => Number(stokDegeri.value?.kritikAdet) || 0)

// --- Hedef gerçekleşme (yalnız hedef tanımlıysa) -------------------------------
const hedef = computed(() => veri.value.hedef || null)
const hedefCiro = computed(() => sayi(hedef.value?.ciro))
const hedefKar = computed(() => sayi(hedef.value?.hedefKar))
const hedefVar = computed(() => hedefCiro.value > 0 || hedefKar.value > 0)
const ciroYuzde = computed(() => (
  hedefCiro.value > 0 ? (Number(hedef.value?.gerceklesen) || 0) / hedefCiro.value * 100 : 0
))
const karYuzde = computed(() => (
  hedefKar.value > 0 ? (Number(hedef.value?.kar) || 0) / hedefKar.value * 100 : 0
))

// --- Bütçe / gerçekleşen (doluysa) --------------------------------------------
const butceKalemleri = computed(() => {
  const liste = Array.isArray(veri.value.butceGerceklesen) ? veri.value.butceGerceklesen : []
  return liste
    .map((kalem, index) => {
      const butce = Number(kalem?.butce) || 0
      const gerceklesen = Number(kalem?.gerceklesen) || 0
      const oran = butce > 0 ? (gerceklesen / butce) * 100 : (gerceklesen > 0 ? 100 : 0)
      return {
        anahtar: `butce-${index}`,
        kategori: kalem?.kategori || `#${index + 1}`,
        butce,
        gerceklesen,
        oran,
        oranOrani: Math.min(1, Math.max(0, oran / 100)),
        oranMetni: `%${oran.toLocaleString('tr-TR', { maximumFractionDigits: 1 })}`
      }
    })
    .filter((kalem) => kalem.butce > 0 || kalem.gerceklesen > 0)
})
const butceVar = computed(() => butceKalemleri.value.length > 0)

// Son satır kart sayısına göre dengeli bento genişliği (12 kolon).
const sonSatirSpan = computed(() => {
  const adet = 1 + (hedefVar.value ? 1 : 0) + (butceVar.value ? 1 : 0)
  if (adet === 1) return 12
  if (adet === 2) return 6
  return 4
})

const grafikYukseklik = computed(() => (mobil.value ? 172 : 196))
</script>

<style scoped>
.kokpit-grafikler {
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  align-items: stretch;
  gap: var(--kokpit-bosluk, var(--space-6));
  min-width: 0;
}
.kokpit-grafikler > * {
  min-width: 0;
}
.grafik-kart--4 {
  grid-column: span 4;
}
.grafik-kart--6 {
  grid-column: span 6;
}
.grafik-kart--8 {
  grid-column: span 8;
}
.grafik-kart--12 {
  grid-column: span 12;
}
.grafik-ust-ozet {
  overflow: hidden;
  max-width: 220px;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.grafik-ust-ozet strong {
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.grafik-rozet {
  flex-shrink: 0;
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  font-size: var(--font-2xs);
  font-weight: 700;
  white-space: nowrap;
}
.grafik-rozet--uyari {
  border: 1px solid var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-text);
}
.kategori-donut {
  display: flex;
  align-items: center;
  width: 100%;
  min-height: 184px;
  min-width: 0;
}
.gelir-gider-grafik {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-3);
  min-height: 184px;
  min-width: 0;
}
.hedef-gaugeler {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-around;
  gap: var(--space-5);
  min-height: 184px;
}
.butce-liste {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: var(--space-3);
  min-height: 184px;
}
.butce-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.butce-ust {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.butce-kategori {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
  color: var(--text-secondary);
}
.butce-deger {
  flex-shrink: 0;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.butce-iz {
  display: block;
  height: 8px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.butce-dolgu {
  display: block;
  width: 100%;
  height: 100%;
  border-radius: inherit;
  background: var(--accent);
  transform: scaleX(var(--bar-oran, 0));
  transform-origin: left center;
  animation: butce-buyu 520ms var(--ease-emphasized) both;
}
.butce-dolgu--asiri {
  background: var(--danger);
}
.grafik-iskelet {
  width: 100%;
  min-height: 184px;
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  animation: grafik-nabiz 1.4s ease-in-out infinite;
}
.grafik-mesaj {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  margin: 0;
  min-height: 184px;
  padding: var(--space-5);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-align: center;
}
.grafik-mesaj--hata {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
}
.grafik-yenile {
  padding: var(--space-1) var(--space-3);
  border: 1px solid currentColor;
  border-radius: var(--radius-sm);
  background: transparent;
  color: inherit;
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
  transition: opacity var(--dur-fast) var(--ease-standard);
}
.grafik-yenile:hover {
  opacity: 0.8;
}
.grafik-yenile:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.grafik-toplam {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2) var(--space-5);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.grafik-toplam strong {
  font-weight: 600;
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
@keyframes grafik-nabiz {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.9;
  }
}
@keyframes butce-buyu {
  from {
    transform: scaleX(0);
  }
  to {
    transform: scaleX(var(--bar-oran, 0));
  }
}
@media (max-width: 1100px) {
  .kokpit-grafikler {
    grid-template-columns: minmax(0, 1fr);
  }
  .grafik-kart--4,
  .grafik-kart--6,
  .grafik-kart--8,
  .grafik-kart--12 {
    grid-column: auto;
  }
}
@media (prefers-reduced-motion: reduce) {
  .grafik-iskelet {
    animation: none;
  }
  .grafik-yenile {
    transition: none;
  }
  .butce-dolgu {
    animation: none;
    transform: scaleX(var(--bar-oran, 0));
  }
}
</style>
