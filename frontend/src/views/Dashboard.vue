<template>
  <div
    class="kokpit-sayfa"
    :class="`kokpit-sayfa--${yogunluk}`"
    data-test="dashboard-kokpit"
  >
    <div
      v-if="subeKapsamBilgisi"
      class="kokpit-sube-kapsam"
      role="status"
      data-test="dashboard-sube-kapsam"
    >
      <i
        class="pi pi-shop"
        aria-hidden="true"
      />
      <span>{{ subeKapsamBilgisi }}</span>
    </div>

    <Onboarding
      v-if="onboardingGorunur"
      @atla="onboardingAtla"
    />

    <KokpitGlobalFiltre
      :donem="kokpitStore.donem"
      :para-birimi="kokpitStore.paraBirimi"
      :canli="canliAktif"
      :bagli="canliBagli"
      :yogunluk="yogunluk"
      :son-guncelleme="kokpitStore.sonGuncelleme"
      :yukleniyor="kokpitStore.yukleniyor"
      :bayat="yenilemeHatasi"
      @update:donem="donemDegistir"
      @update:para-birimi="paraBirimiDegistir"
      @update:yogunluk="yogunlukDegistir"
      @canli-degistir="canliDegistir"
      @yenile="yenile"
      @excel="excelIndir"
      @pdf="pdfIndir"
      @ozellestir="ozellestirmeAcik = true"
    />

    <div class="kokpit-hero">
      <div class="kokpit-hero-sol">
        <p
          class="sr-only"
          role="status"
          aria-live="polite"
        >
          {{ duyuru }}
        </p>

        <div
          v-if="kokpitStore.hata && !kokpit"
          class="kokpit-hata"
          role="alert"
          data-test="kokpit-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ kokpitStore.hata }}</span>
          <button
            type="button"
            class="kokpit-hata-buton"
            @click="yenile"
          >
            {{ t('dashboard.yenidenDene') }}
          </button>
        </div>

        <FinansOzetBandi
          :kpi="kpi"
          :yukleniyor="ilkYukleme"
          :guncelleniyor="guncelleniyor"
          :para-birimi="kokpitStore.paraBirimi"
        />

        <KritikDurumSeridi
          :ogeler="kritikDurum"
          :yukleniyor="ilkYukleme"
          :para-birimi="kokpitStore.paraBirimi"
          @oge-sec="kritikOgeSec"
        />
      </div>

      <KokpitHizliIslemler
        class="kokpit-hero-sag no-print"
        :bekleyen-onay="bekleyenOnaySayisi"
        :onay-gorebilir="onayGorebilir"
        @tahsilat="hizliTahsilatAc('TAHSILAT')"
        @odeme="hizliTahsilatAc('ODEME')"
        @onaylar="onayDialogAcik = true"
      />
    </div>

    <!-- Finans bandı: 30 günlük nakit projeksiyonu + döviz kurları aynı
         ızgarada; iki tam genişlikli kart yığını yerine tek ritim. -->
    <div class="kokpit-finans-satir">
      <KokpitNakitSerit
        v-if="nakitProjeksiyon || ilkYukleme"
        :projeksiyon="nakitProjeksiyon"
        :nakit-toplam="gosterilenKokpit?.nakit?.toplam"
        :para-birimi="kokpitStore.paraBirimi"
        :yukleniyor="ilkYukleme"
      />

      <KokpitDovizKurlari
        :yenileyebilir="onayGorebilir"
        @cevirici="ceviriciAcik = true"
      />
    </div>

    <!-- Bugün: aksiyon gerektiren içerik grafiklerden önce. -->
    <section
      class="kokpit-bugun"
      aria-labelledby="kokpit-bugun-baslik"
    >
      <h2
        id="kokpit-bugun-baslik"
        class="kokpit-bolum-baslik"
      >
        {{ t('dashboard.kokpitBugunBaslik') }}
      </h2>
      <div class="kokpit-orta">
        <KokpitAkis
          class="kokpit-orta-akis"
          :olaylar="gosterilenAkis"
          :yukleniyor="kokpitStore.akisYukleniyor"
          :hata="kokpitStore.akisHata"
          :para-birimi="kokpitStore.paraBirimi"
          :canli="canliGosterge"
          @sec="akisSec"
          @yenile="akisYenile"
        />

        <KokpitBekleyenIsler
          class="kokpit-orta-bekleyen"
          :ogeler="bekleyenIsler"
          :yukleniyor="ilkYukleme"
          :para-birimi="kokpitStore.paraBirimi"
          :onay-gorebilir="onayGorebilir"
          @oge-sec="gorevSec"
          @onaylar="onayDialogAcik = true"
        />
      </div>
    </section>

    <!-- Analiz: varsayılan 4 yüksek sinyal kartı; kalanlar "Tüm grafikler" ile açılır. -->
    <section
      class="kokpit-analiz"
      aria-labelledby="kokpit-analiz-baslik"
    >
      <h2
        id="kokpit-analiz-baslik"
        class="kokpit-bolum-baslik"
      >
        {{ t('dashboard.kokpitAnalizBaslik') }}
      </h2>
      <div
        ref="grafikBolge"
        class="kokpit-grafikler-bolge"
      >
        <KokpitGrafikler
          :grafikler="gosterilenGrafikler"
          :yukleniyor="grafikBekliyor"
          :hata="kokpitStore.grafiklerHata"
          :para-birimi="kokpitStore.paraBirimi"
          :kar-gorebilir="karGorebilir"
          :donem-kodu="kokpitStore.donem"
          :donem-etiketi="donemEtiketi"
          @yenile="grafikleriYukle"
        />
      </div>
    </section>

    <section class="kokpit-detay">
      <h2 class="kokpit-bolum-baslik">
        {{ t('dashboard.detayliAnaliz') }}
      </h2>

      <div
        class="kokpit-sekmeler no-print"
        role="tablist"
        :aria-label="t('dashboard.kokpitDetaySekmeleri')"
        data-test="kokpit-sekmeler"
      >
        <button
          v-for="anahtar in gorunurBolumler"
          :id="`kokpit-sekme-${anahtar}`"
          :key="`sekme-${anahtar}`"
          type="button"
          role="tab"
          class="kokpit-sekme"
          :class="{ 'kokpit-sekme--aktif': anahtar === aktifBolum }"
          :aria-selected="anahtar === aktifBolum"
          :aria-controls="`kokpit-panel-${anahtar}`"
          :tabindex="anahtar === aktifBolum ? 0 : -1"
          :data-test="`kokpit-tab-${anahtar}`"
          @click="aktifBolum = anahtar"
          @keydown="sekmeKlavye($event, anahtar)"
        >
          {{ bolumEtiketi(anahtar) }}
        </button>
      </div>

      <div
        class="kokpit-bolumler"
        data-test="kokpit-bolumler"
      >
        <!-- Yalnız aktif sekme mount edilir (KeepAlive ziyaret edilen panelleri
             bellekte tutar); gizli panellerin DOM/SVG maliyeti oluşmaz. -->
        <template
          v-for="anahtar in gorunurBolumler"
          :key="anahtar"
        >
          <div
            v-if="anahtar === aktifBolum"
            :id="`kokpit-panel-${anahtar}`"
            class="kokpit-bolum"
            role="tabpanel"
            :aria-labelledby="`kokpit-sekme-${anahtar}`"
            :data-test="`kokpit-bolum-${anahtar}`"
          >
            <KeepAlive>
              <component
                :is="bolumBileseni(anahtar)"
                :veri="bolumVerisi(anahtar)"
                :yukleniyor="ilkYukleme"
                :para-birimi="kokpitStore.paraBirimi"
                @detay="detayaGit"
                @hizli-islem="hizliIslem"
              />
            </KeepAlive>

            <section
              v-if="anahtar === 'nakit'"
              class="kokpit-takvim"
            >
              <button
                type="button"
                class="kokpit-takvim-baslik"
                :aria-expanded="nakitTakvimiAcik"
                aria-controls="kokpit-nakit-takvimi"
                data-test="kokpit-takvim-ac"
                @click="nakitTakvimiAcik = !nakitTakvimiAcik"
              >
                <i
                  class="pi pi-calendar"
                  aria-hidden="true"
                />
                <span>{{ t('dashboard.kokpitNakitTakvimBaslik') }}</span>
                <i
                  class="pi pi-angle-down kokpit-takvim-ok"
                  :class="{ 'kokpit-takvim-ok--acik': nakitTakvimiAcik }"
                  aria-hidden="true"
                />
              </button>

              <KokpitNakitTakvimi
                v-if="nakitTakvimiAcik"
                id="kokpit-nakit-takvimi"
                :projeksiyon="nakitProjeksiyon"
                :takvim="nakitTakvim"
                :yukleniyor="ilkYukleme"
                :para-birimi="kokpitStore.paraBirimi"
                baslik-gizle
              />
            </section>
          </div>
        </template>
      </div>
    </section>

    <KokpitOzellestirme
      v-if="ozellestirmeAcik"
      :bolumler="ozellestirmeBolumleri"
      :gorunur-bolumler="gorunurBolumler"
      :kaydediliyor="kokpitStore.tercihKaydediliyor"
      @kapat="ozellestirmeAcik = false"
      @gorunurluk-degistir="bolumGorunurlukDegistir"
      @sira-degistir="bolumSirala"
      @sifirla="bolumleriSifirla"
      @kaydet="tercihiKaydet"
    />

    <KokpitTahsilatDialog
      v-model:visible="hizliTahsilatAcik"
      :tur="hizliTahsilatTur"
      :cari-id="hizliTahsilatCariId"
      @kaydedildi="hizliIslemKaydedildi"
    />

    <KokpitOnayDialog
      v-if="onayGorebilir"
      v-model:visible="onayDialogAcik"
      @guncellendi="hizliIslemKaydedildi"
    />

    <DovizCevirici
      v-if="ceviriciAcik"
      v-model:visible="ceviriciAcik"
    />
  </div>
</template>

<script setup>
import { computed, defineAsyncComponent, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/authStore.js'
import { useSubeStore } from '../stores/subeStore.js'
import { useKokpitStore } from '../stores/kokpitStore.js'
import { useDovizStore } from '../stores/dovizStore.js'
import { CANLI_YENILEME_GECIKME_MS, useDashboardCanli } from '../composables/useDashboardCanli.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { paraBirimineCevir } from '../composables/useKokpitParaBirimi.js'
import { useKokpitSekmeleri } from '../composables/useKokpitSekmeleri.js'
import { useKokpitDisariAktarim } from '../composables/useKokpitDisariAktarim.js'
import { formatDateTime } from '../utils/format.js'
import KokpitGlobalFiltre from '../components/dashboard/kokpit/KokpitGlobalFiltre.vue'
import KokpitHizliIslemler from '../components/dashboard/kokpit/KokpitHizliIslemler.vue'
import FinansOzetBandi from '../components/dashboard/kokpit/FinansOzetBandi.vue'
import KritikDurumSeridi from '../components/dashboard/kokpit/KritikDurumSeridi.vue'
import NakitBolumu from '../components/dashboard/kokpit/NakitBolumu.vue'
import AlacakVerecekBolumu from '../components/dashboard/kokpit/AlacakVerecekBolumu.vue'
import KarMarjBolumu from '../components/dashboard/kokpit/KarMarjBolumu.vue'
import FaturaSiparisBolumu from '../components/dashboard/kokpit/FaturaSiparisBolumu.vue'
import KokpitNakitSerit from '../components/dashboard/kokpit/KokpitNakitSerit.vue'
import KokpitDovizKurlari from '../components/dashboard/kokpit/KokpitDovizKurlari.vue'
import KokpitGrafikler from '../components/dashboard/kokpit/KokpitGrafikler.vue'
import KokpitAkis from '../components/dashboard/kokpit/KokpitAkis.vue'
import KokpitBekleyenIsler from '../components/dashboard/kokpit/KokpitBekleyenIsler.vue'

// Yalnız koşullu/gecikmeli görünen parçalar tembel yüklenir; anasayfa ilk
// paketinde yer almaz (diyalog, çekmece, takvim, onboarding, döviz çevirici).
const DovizCevirici = defineAsyncComponent(() => import('../components/DovizCevirici.vue'))
const Onboarding = defineAsyncComponent(() => import('../components/Onboarding.vue'))
const KokpitOzellestirme = defineAsyncComponent(() => import('../components/dashboard/kokpit/KokpitOzellestirme.vue'))
const KokpitTahsilatDialog = defineAsyncComponent(() => import('../components/dashboard/kokpit/KokpitTahsilatDialog.vue'))
const KokpitOnayDialog = defineAsyncComponent(() => import('../components/dashboard/kokpit/KokpitOnayDialog.vue'))
const KokpitNakitTakvimi = defineAsyncComponent(() => import('../components/dashboard/kokpit/KokpitNakitTakvimi.vue'))

const { t } = useI18n()
const router = useRouter()
const authStore = useAuthStore()
const subeStore = useSubeStore()
const subeKapsamBilgisi = computed(() => {
  const k = authStore.kullanici || {}
  if (authStore.isAdmin) return ''
  const kisitli = k.tumSubeler === false || (Array.isArray(k.subeIds) && k.subeIds.length > 0)
  if (!kisitli) return ''
  return t('raporlar.subeKapsamiBilgi', { sube: subeStore.aktifSube?.ad || '-' })
})
const kokpitStore = useKokpitStore()
const dovizStore = useDovizStore()
const toastBildirim = useToastBildirim()

const ozellestirmeAcik = ref(false)
const duyuru = ref('')
// Manuel yenileme başarısız olduğunda "Son güncelleme" bayat işaretlenir.
const yenilemeHatasi = ref(false)
const hizliTahsilatAcik = ref(false)
const hizliTahsilatTur = ref('TAHSILAT')
const hizliTahsilatCariId = ref(null)
const onayDialogAcik = ref(false)
const ceviriciAcik = ref(false)

// Görünüm yoğunluğu: kompakt (varsayılan) / ferah; tercih kalıcı.
const YOGUNLUK_ANAHTAR = 'raspel_dashboard_yogunluk'
const YOGUNLUKLAR = ['kompakt', 'ferah']
const yogunluk = ref('kompakt')

const yogunlukDegistir = (deger) => {
  if (!YOGUNLUKLAR.includes(deger)) return
  yogunluk.value = deger
  try {
    localStorage.setItem(YOGUNLUK_ANAHTAR, deger)
  } catch {
    /* depolama kapalıysa oturum boyunca bellekte kalır */
  }
}

// Nakit takvimi, Nakit sekmesi içinde isteğe bağlı açılır.
const nakitTakvimiAcik = ref(false)

// Grafikler bölgesi (`/api/dashboard/grafikler`) görünür olunca lazy yüklenir.
const grafikBolge = ref(null)
let grafikGozlemci = null
let grafikYuklendi = false

const kokpit = computed(() => kokpitStore.kokpit)
const gosterilenKokpit = computed(() =>
  paraBirimineCevir(kokpit.value, kokpitStore.paraBirimi, dovizStore)
)
const kpi = computed(() => (Array.isArray(gosterilenKokpit.value?.ozet) ? gosterilenKokpit.value.ozet : []))
const kritikDurum = computed(() =>
  Array.isArray(gosterilenKokpit.value?.kritikDurum) ? gosterilenKokpit.value.kritikDurum : []
)
const nakitProjeksiyon = computed(() => gosterilenKokpit.value?.nakit?.projeksiyon || null)
const nakitTakvim = computed(() => gosterilenKokpit.value?.takvim || null)

// `/api/dashboard/grafikler` tutarları TRY'dir; seçili para birimine çevrilir.
const gosterilenGrafikler = computed(() => {
  const veri = kokpitStore.grafikler
  if (!veri) return null
  const birim = kokpitStore.paraBirimi
  if (birim === 'TRY') return veri
  const cevir = (deger) => {
    if (deger === null || deger === undefined) return deger
    const sayi = Number(deger)
    return Number.isFinite(sayi) ? dovizStore.convert(sayi, 'TRY', birim) : deger
  }
  return {
    ...veri,
    kategoriSatislari: (Array.isArray(veri.kategoriSatislari) ? veri.kategoriSatislari : []).map((kalem) => ({
      ...kalem,
      tutar: cevir(kalem.tutar)
    })),
    aylikGelirGider: (Array.isArray(veri.aylikGelirGider) ? veri.aylikGelirGider : []).map((satir) => ({
      ...satir,
      gelir: cevir(satir.gelir),
      gider: cevir(satir.gider)
    })),
    kasaBanka: veri.kasaBanka
      ? { ...veri.kasaBanka, kasa: cevir(veri.kasaBanka.kasa), banka: cevir(veri.kasaBanka.banka) }
      : veri.kasaBanka,
    stokDegeri: veri.stokDegeri
      ? {
          ...veri.stokDegeri,
          toplamDeger: cevir(veri.stokDegeri.toplamDeger),
          kategoriler: (Array.isArray(veri.stokDegeri.kategoriler) ? veri.stokDegeri.kategoriler : []).map((kalem) => ({
            ...kalem,
            deger: cevir(kalem.deger)
          }))
        }
      : veri.stokDegeri,
    hedef: veri.hedef
      ? {
          ...veri.hedef,
          ciro: cevir(veri.hedef.ciro),
          gerceklesen: cevir(veri.hedef.gerceklesen),
          kar: cevir(veri.hedef.kar),
          hedefKar: cevir(veri.hedef.hedefKar)
        }
      : veri.hedef,
    butceGerceklesen: (Array.isArray(veri.butceGerceklesen) ? veri.butceGerceklesen : []).map((kalem) => ({
      ...kalem,
      butce: cevir(kalem.butce),
      gerceklesen: cevir(kalem.gerceklesen)
    })),
    gunlukSatisTrendi: (Array.isArray(veri.gunlukSatisTrendi) ? veri.gunlukSatisTrendi : []).map((gun) => ({
      ...gun,
      tutar: cevir(gun.tutar)
    })),
    // Marj yüzdedir; yalnız parasal alanlar (ciro/maliyet/kâr) çevrilir.
    kategoriKarliligi: (Array.isArray(veri.kategoriKarliligi) ? veri.kategoriKarliligi : []).map((kalem) => ({
      ...kalem,
      ciro: cevir(kalem.ciro),
      maliyet: cevir(kalem.maliyet),
      kar: cevir(kalem.kar)
    })),
    odemeYontemiDagilimi: (Array.isArray(veri.odemeYontemiDagilimi) ? veri.odemeYontemiDagilimi : []).map((kalem) => ({
      ...kalem,
      tutar: cevir(kalem.tutar)
    }))
  }
})
const grafikBekliyor = computed(() =>
  kokpitStore.grafiklerYukleniyor ||
  (!kokpitStore.grafikler && !kokpitStore.grafiklerHata)
)

const grafikleriYukle = () => {
  grafikYuklendi = true
  return kokpitStore.grafiklerYukle(kokpitStore.donem)
}
const ilkYukleme = computed(() => kokpitStore.yukleniyor && !kokpit.value)
// Dönem değişimi gibi arka plan tazelemesi sürerken KPI bandında durum gösterilir.
const guncelleniyor = computed(() => kokpitStore.yukleniyor && Boolean(kokpit.value))
const onayGorebilir = computed(() => {
  const rol = authStore.kullanici?.role
  return rol === 'ADMIN' || rol === 'MUHASEBE'
})
// Kârlılık grafiği yalnız yetkili rollerde gösterilir; backend yetkisizde []
// dönse de ekran ilk boyamada sahte veri yerine yetki notu gösterir.
const karGorebilir = computed(() => {
  const rol = authStore.kullanici?.role
  return rol === 'ADMIN' || rol === 'MUHASEBE'
})
const bekleyenOnaySayisi = computed(() => {
  const oge = (gosterilenKokpit.value?.kritikDurum || []).find(
    (kritik) => kritik.anahtar === 'bekleyenOnay'
  )
  return Number(oge?.adet) || 0
})

// --- Ilk kullanim onboarding checklist'i -------------------------------------
// localStorage erisimi gizli mod/iframe gibi ortamlarda hata firlatabilir.
const ONBOARDING_ANAHTAR = 'raspel_onboarding_tamam'
const ONBOARDING_ESKI_ANAHTAR = 'raspel_erp_onboarding_atlandi'
const onboardingDepoOku = (anahtar) => {
  try {
    return localStorage.getItem(anahtar)
  } catch {
    return null
  }
}
const onboardingDepoYaz = (anahtar, deger) => {
  try {
    localStorage.setItem(anahtar, deger)
  } catch {
    /* depolama kapaliysa oturum boyunca gizli kalir */
  }
}
const onboardingTamam = ref(
  onboardingDepoOku(ONBOARDING_ANAHTAR) === '1' ||
    onboardingDepoOku(ONBOARDING_ESKI_ANAHTAR) === '1'
)
const onboardingSistemBos = computed(() => {
  const veri = kokpit.value
  if (!veri) return false
  const ozet = Array.isArray(veri.ozet) ? veri.ozet : []
  if (ozet.some((oge) => Math.abs(Number(oge?.deger) || 0) > 0)) return false
  const kritikDolu = (Array.isArray(veri.kritikDurum) ? veri.kritikDurum : []).some(
    (oge) => Number(oge?.adet) > 0 || Math.abs(Number(oge?.tutar) || 0) > 0
  )
  if (kritikDolu) return false
  const eskiAlanlar = ['toplamCariSayisi', 'toplamFatura', 'toplamStok', 'toplamBankaBakiye', 'toplamKasaBakiye']
  return !eskiAlanlar.some((alan) => Number(veri[alan]) > 0)
})
const onboardingGorunur = computed(() => {
  // Yalnizca sistem gercekten bos gorunuyorsa goster; localStorage yoklugu tek
  // basina yetmez (veri dolu olsa bile yeni tarayicida yanlis kart aciliyordu).
  // Kokpit yuklenmeden once onboardingSistemBos false doner.
  return !onboardingTamam.value && onboardingSistemBos.value
})
const onboardingAtla = () => {
  onboardingTamam.value = true
  onboardingDepoYaz(ONBOARDING_ANAHTAR, '1')
  onboardingDepoYaz(ONBOARDING_ESKI_ANAHTAR, '1')
}

// Bekleyen işler kartı: `/api/dashboard/gorevler` (izin, masraf, satın alma,
// sipariş, vadesi geçen, kritik stok, bekleyen teslimat). Uç alınamazsa kokpitteki
// kritik durum kalemlerine düşer; sayfa boş kalmaz.
const gorevSeviyesi = (oncelik) => {
  const sayi = Number(oncelik) || 0
  if (sayi >= 90) return 'KRITIK'
  if (sayi >= 82) return 'WARN'
  return 'BILGI'
}

// Kritik durum şeridinde zaten gösterilen iki kalem (vadesi geçen fatura,
// kritik stok) Bekleyen İşler kartında tekrarlanmaz; yalnız aksiyon gerektiren
// görevler (onay, masraf, satınalma, sipariş, teslimat) listelenir.
const KRITIK_SERIT_TEKRARI = ['VADESI_GECEN', 'KRITIK_STOK']

const bekleyenIsler = computed(() => {
  const birim = kokpitStore.paraBirimi
  const gorevler = Array.isArray(kokpitStore.gorevler) ? kokpitStore.gorevler : []
  if (gorevler.length > 0) {
    return gorevler
      .filter((gorev) => !KRITIK_SERIT_TEKRARI.includes(String(gorev?.tur || '').toUpperCase()))
      .filter((gorev) => Number(gorev.adet) > 0 || Number(gorev.tutar) > 0)
      .slice(0, 4)
      .map((gorev) => ({
        anahtar: gorev.tur,
        etiket: gorev.baslik,
        adet: gorev.adet,
        tutar: gorev.tutar !== null && gorev.tutar !== undefined && birim !== 'TRY'
          ? dovizStore.convert(Number(gorev.tutar), 'TRY', birim)
          : gorev.tutar,
        seviye: gorevSeviyesi(gorev.oncelik),
        route: gorev.route
      }))
  }
  return (gosterilenKokpit.value?.kritikDurum || [])
    .filter((oge) => oge.anahtar === 'bekleyenOnay')
    .map((oge) => ({ ...oge, route: oge.hedef?.route || null }))
})

// Akış tutarları seçili para birimine çevrilir (kokpitteki dönüşümle aynı kur).
const gosterilenAkis = computed(() => {
  const birim = kokpitStore.paraBirimi
  const liste = Array.isArray(kokpitStore.akis) ? kokpitStore.akis : []
  if (birim === 'TRY') return liste
  return liste.map((olay) => {
    if (olay?.tutar === null || olay?.tutar === undefined) return olay
    return { ...olay, tutar: dovizStore.convert(Number(olay.tutar), 'TRY', birim) }
  })
})

const BILESENLER = {
  nakit: NakitBolumu,
  alacakVerecek: AlacakVerecekBolumu,
  karMarj: KarMarjBolumu,
  faturaSiparis: FaturaSiparisBolumu
}

// Sekme durumu, görünürlük, etiket ve klavye gezinmesi ayrı composable'da.
const { aktifBolum, gorunurBolumler, bolumEtiketi, sekmeKlavye, ozellestirmeBolumleri } = useKokpitSekmeleri({
  kokpitStore,
  kokpit,
  t
})

const bolumBileseni = (anahtar) => BILESENLER[anahtar] || null
const bolumVerisi = (anahtar) => gosterilenKokpit.value?.[anahtar] || null

// --- Canlı mod ---------------------------------------------------------------
const canli = useDashboardCanli({
  sirketId: () => authStore.sirketId,
  yedekYenile: () => yenile()
})
const canliGosterge = computed(() => canli.aktif.value && canli.bagli.value)
// Uc durumlu gosterge icin tercih ve baglanti ayri iletilir.
const canliAktif = computed(() => canli.aktif.value)
const canliBagli = computed(() => canli.bagli.value)

// Canlı olaylarını 2 saniyelik tek pencereye indirger; art arda gelen
// STOMP mesajları tek kokpit isteği üretir.
let canliZamanlayici = null
const canliTazele = () => {
  if (!canli.aktif.value) return
  if (canliZamanlayici !== null) clearTimeout(canliZamanlayici)
  canliZamanlayici = setTimeout(() => {
    canliZamanlayici = null
    if (canli.aktif.value) {
      kokpitStore.getKokpit()
      kokpitStore.akisYukle(20)
      kokpitStore.gorevlerYukle()
    }
  }, CANLI_YENILEME_GECIKME_MS)
}

watch(
  () => canli.sonOlay.value,
  (olay) => {
    if (olay) canliTazele()
  }
)

onBeforeUnmount(() => {
  if (canliZamanlayici !== null) {
    clearTimeout(canliZamanlayici)
    canliZamanlayici = null
  }
})

const canliDegistir = () => {
  canli.ayarla(!canli.aktif.value)
}

// --- Dönem / para birimi -----------------------------------------------------
const DONEM_ANAHTAR = 'raspel_dashboard_donem'
const PARA_ANAHTAR = 'raspel_dashboard_para_birimi'
const DONEMLER = ['BU_AY', 'GECEN_AY', 'BU_CEYREK', 'BU_YIL']
const PARALAR = ['TRY', 'USD', 'EUR']
const DONEM_ETIKET_ANAHTARLARI = {
  BU_AY: 'dashboard.donemBuAy',
  GECEN_AY: 'dashboard.donemGecenAy',
  BU_CEYREK: 'dashboard.donemBuCeyrek',
  BU_YIL: 'dashboard.donemBuYil'
}
// Grafik kartlarında dönem etiketi olarak gösterilir ("Kategori Kârlılığı · Geçen Ay").
const donemEtiketi = computed(() => {
  const anahtar = DONEM_ETIKET_ANAHTARLARI[kokpitStore.donem]
  return anahtar ? t(anahtar) : ''
})

const kayitliDeger = (anahtar, gecerli, varsayilan) => {
  try {
    const kayit = localStorage.getItem(anahtar)
    return gecerli.includes(kayit) ? kayit : varsayilan
  } catch {
    return varsayilan
  }
}

const kaydet = (anahtar, deger) => {
  try {
    localStorage.setItem(anahtar, deger)
  } catch {
    /* depolama kapalıysa oturum boyunca bellekte kalır */
  }
}

const donemDegistir = async (kod) => {
  if (!DONEMLER.includes(kod)) return
  kaydet(DONEM_ANAHTAR, kod)
  await kokpitStore.donemDegistir(kod)
  if (!kokpitStore.hata) yenilemeHatasi.value = false
}

const paraBirimiDegistir = (kod) => {
  if (!PARALAR.includes(kod)) return
  kaydet(PARA_ANAHTAR, kod)
  kokpitStore.paraBirimiDegistir(kod)
  dovizStore.aktifParaBirimi = kod
}

const yenile = async () => {
  if (kokpitStore.yukleniyor) return
  if (canliZamanlayici !== null) {
    clearTimeout(canliZamanlayici)
    canliZamanlayici = null
  }
  await Promise.all([
    kokpitStore.getKokpit(),
    kokpitStore.akisYukle(20),
    kokpitStore.gorevlerYukle(),
    grafikYuklendi ? kokpitStore.grafiklerYukle(kokpitStore.donem) : Promise.resolve()
  ])
  // Veri varken yenileme başarısız olursa sessiz kalma: toast + bayat göstergesi.
  const hataVar = Boolean(
    kokpitStore.hata || kokpitStore.akisHata || kokpitStore.grafiklerHata || kokpitStore.gorevlerHata
  )
  yenilemeHatasi.value = hataVar
  if (hataVar) {
    toastBildirim.hata(t('dashboard.kokpitYenileHatasi'))
  } else {
    duyuru.value = t('dashboard.canliGuncellendi')
  }
}

const akisYenile = () => {
  kokpitStore.akisYukle(20)
}

/** `route` stringini ({path, query}) biçimine çevirir. */
const rotaCoz = (rota) => {
  if (!rota) return null
  const [path, sorgu] = String(rota).split('?')
  const query = {}
  if (sorgu) {
    new URLSearchParams(sorgu).forEach((deger, anahtar) => {
      query[anahtar] = deger
    })
  }
  return { path: path || '/', query }
}

/** `route` stringini ayrıştırıp ek query ile birlikte yönlendirir. */
const rotaGit = (rota, ekQuery = null) => {
  if (!rota) return false
  const coz = rotaCoz(rota)
  if (!coz) return false
  router.push({ path: coz.path, query: { ...coz.query, ...(ekQuery || {}) } })
  return true
}

const gorevSec = (oge) => {
  if (rotaGit(oge?.route)) return
  // Route yoksa eski davranış: tahsilat/onay diyaloğu veya türe göre ekran.
  kritikOgeSec(oge)
}

/** Akış satırı: backend'in verdiği hedefe git (sorgu dahil); yoksa türe göre makul ekran. */
const akisSec = (olay) => {
  if (rotaGit(olay?.route)) return
  const TUR_ROTA = {
    FATURA: '/faturalar',
    TAHSILAT: '/hareketler',
    ODEME: '/hareketler',
    SIPARIS: '/siparisler',
    STOK: '/stoklar',
    ONAY: '/onaylar'
  }
  const rota = TUR_ROTA[olay?.tur]
  if (rota) router.push({ path: rota })
}

const detayaGit = (hedef) => {
  if (!hedef?.route) return
  router.push({ path: hedef.route, query: hedef.query || {} })
}

// --- Hızlı işlemler ----------------------------------------------------------
const hizliTahsilatAc = (tur = 'TAHSILAT', cariId = null) => {
  hizliTahsilatTur.value = tur === 'ODEME' ? 'ODEME' : 'TAHSILAT'
  const sayi = Number(cariId)
  hizliTahsilatCariId.value = cariId != null && Number.isFinite(sayi) ? sayi : null
  hizliTahsilatAcik.value = true
}

const hizliIslem = (tip, cariId = null) => {
  if (tip === 'tahsilat') {
    hizliTahsilatAc('TAHSILAT', cariId)
  } else if (tip === 'odeme') {
    hizliTahsilatAc('ODEME', cariId)
  }
}

const kritikOgeSec = (oge) => {
  // GorevSec ile ayni kural: backend hedef rota verdiyse once oraya gidilir.
  if (rotaGit(oge?.hedef?.route, oge?.hedef?.query)) return
  switch (oge?.anahtar) {
    case 'vadesiGecen':
      hizliTahsilatAc('TAHSILAT')
      break
    case 'bekleyenOnay':
      if (onayGorebilir.value) onayDialogAcik.value = true
      break
    case 'kritikStok':
      router.push({ path: '/satinalma', query: { yeni: '1' } })
      break
    case 'likiditeTrendi':
      router.push({ path: '/kasa' })
      break
    default:
      if (oge?.hedef?.route) detayaGit(oge.hedef)
  }
}

const hizliIslemKaydedildi = () => {
  yenile()
}

// --- Özelleştirme ------------------------------------------------------------
const bolumGorunurlukDegistir = (anahtar, gorunur) => {
  kokpitStore.bolumGorunurlukDegistir(anahtar, gorunur)
}

const bolumSirala = (sira) => {
  kokpitStore.bolumSirala(sira)
}

const bolumleriSifirla = async () => {
  try {
    await kokpitStore.tercihiSifirla()
  } catch {
    toastBildirim.hata(t('dashboard.kokpitOzellestirmeKaydedilemedi'))
  }
}

const tercihiKaydet = async () => {
  try {
    await kokpitStore.tercihKaydet()
    ozellestirmeAcik.value = false
  } catch {
    toastBildirim.hata(t('dashboard.kokpitOzellestirmeKaydedilemedi'))
  }
}

// --- Excel / PDF (useKokpitDisariAktarim) ------------------------------------
const { excelIndir, pdfIndir } = useKokpitDisariAktarim({
  getDonem: () => kokpitStore.donem,
  t,
  toast: toastBildirim
})

watch(
  () => kokpitStore.sonGuncelleme,
  (deger) => {
    if (deger) duyuru.value = t('dashboard.sonGuncelleme', { zaman: formatDateTime(deger) })
  }
)

// Grafik verilerini ilk boyayı bloklamadan, bölge görünür olunca yükle.
const grafikBolgeGozlemle = () => {
  const grafikYuklemeyiBaslat = () => {
    if (grafikYuklendi) return
    grafikleriYukle()
  }
  if (typeof IntersectionObserver !== 'function' || !grafikBolge.value) {
    grafikYuklemeyiBaslat()
    return
  }
  const konum = grafikBolge.value.getBoundingClientRect()
  if (konum.height === 0 || konum.top < window.innerHeight + 300) {
    grafikYuklemeyiBaslat()
    return
  }
  grafikGozlemci = new IntersectionObserver((girdiler) => {
    if (girdiler.some((girdi) => girdi.isIntersecting)) {
      grafikYuklemeyiBaslat()
      grafikGozlemci?.disconnect()
      grafikGozlemci = null
    }
  }, { rootMargin: '300px 0px' })
  grafikGozlemci.observe(grafikBolge.value)
}

/** Kritik olmayan istek: ilk boyayı bloklamaz, hatası sayfayı düşürmez. */
const arkaPlanYukle = (islev) => Promise.resolve().then(islev).catch(() => {})

onMounted(async () => {
  kokpitStore.donem = kayitliDeger(DONEM_ANAHTAR, DONEMLER, 'BU_AY')
  yogunluk.value = kayitliDeger(YOGUNLUK_ANAHTAR, YOGUNLUKLAR, 'kompakt')
  const baslangicPara = kayitliDeger(PARA_ANAHTAR, PARALAR, 'TRY')
  kokpitStore.paraBirimiDegistir(baslangicPara)
  dovizStore.aktifParaBirimi = baslangicPara

  // Gözlemci veri isteklerini beklemeden kurulur: en yavaş uç yanıtı
  // grafiklerin lazy yüklenmesini geciktirmesin.
  grafikBolgeGozlemle()

  // Store varsayilan kurlarla baslar; API'den henuz basarili veri alinmadiysa her zaman yukle.
  if (!dovizStore.yuklendi) arkaPlanYukle(() => dovizStore.kurlariYukle())
  arkaPlanYukle(() => kokpitStore.tercihYukle())

  const akisIstegi = kokpitStore.akisYukle(20)
  await kokpitStore.getKokpit()
  // Kokpit yanıtı gorevleri içeriyorsa ikinci isteği atma; eski backend/test
  // mock'unda alan yoksa geriye uyumlu olarak /dashboard/gorevler çağrılır.
  if (!kokpitStore.gorevler.length) await kokpitStore.gorevlerYukle()
  await akisIstegi
})

onBeforeUnmount(() => {
  grafikGozlemci?.disconnect()
  grafikGozlemci = null
})
</script>

<style scoped>
/* Kokpit sayfasında yatay taşma kırpması: `clip` scroll konteyneri üretmez,
   sticky/scroll davranışını etkilemez; kural yalnız kokpit varken uygulanır. */
:global(.main-content:has(.kokpit-sayfa)),
:global(.app-container:has(.kokpit-sayfa)),
:global(#app:has(.kokpit-sayfa)) {
  overflow-x: clip;
}
.kokpit-sayfa {
  /* Ust seviye bolumler arasi bosluk kart ici ritimden (12-16px) bir kademe
     buyuk: bolumler net ayrilir. */
  --dashboard-bosluk: var(--space-8);
  /* Kokpit kapsamlı tipografi/hedef tokenleri: global --font-* tanımlarına
     dokunmadan masaüstünde gövde 13-14px'e çıkar; mobilde 12px davranışı korunur. */
  --kokpit-hedef: calc(var(--space-8) + var(--space-3));
  --kokpit-metin: var(--font-xs);
  --kokpit-metin-veri: var(--font-xs);
  /* Icerik tavani. Degerler CSS px; kirilmalar @media ile fiziksel viewport'a gore degerlendirilir. */
  --dashboard-icerik-max: 2200px;
  display: flex;
  flex-direction: column;
  gap: var(--dashboard-bosluk);
  min-width: 0;
  max-width: var(--dashboard-icerik-max);
  margin: 0 auto;
  /* Ana icerik zaten kenar boslugu veriyor; cift bosluk olmasin. */
  padding: 0 0 var(--space-1);
  background-image: var(--surface-ambient, none);
  background-repeat: no-repeat;
}
@media (min-width: 901px) {
  .kokpit-sayfa {
    --kokpit-metin: var(--font-lg);
    --kokpit-metin-veri: var(--font-md);
  }
}
/* Bugün ve Analiz bölümleri: başlık + içerik; Detaylı analiz ile aynı ritim. */
.kokpit-bugun,
.kokpit-analiz {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.kokpit-grafikler-bolge {
  min-width: 0;
}
/* Nakit projeksiyonu + doviz kurlari: tek yatay finans bandi. Dar ekranda
   tek kolona iner; iki kart ayni satirda esit yukseklige uzar. */
.kokpit-finans-satir {
  display: grid;
  grid-template-columns: minmax(0, 2.25fr) minmax(280px, 1fr);
  gap: var(--dashboard-bosluk);
  align-items: stretch;
  min-width: 0;
}
.kokpit-finans-satir > * {
  min-width: 0;
}
@media (max-width: 1200px) {
  .kokpit-finans-satir {
    grid-template-columns: minmax(0, 1fr);
  }
}
/* Geniş ekran: tavan kademeli büyür. Sonuç: 2K'da yan boşluk ~4%,
   ultrawide'da ~13%. Tavan altındaki viewport'larda kural bağlamaz. */
@media (min-width: 2300px) {
  .kokpit-sayfa {
    --dashboard-icerik-max: 2400px;
  }
}
@media (min-width: 3100px) {
  .kokpit-sayfa {
    --dashboard-icerik-max: 2600px;
  }
}
@media (min-width: 3700px) {
  .kokpit-sayfa {
    --dashboard-icerik-max: 2800px;
  }
}
/* Kullanıcı tercihi: ferah görünüm. */
.kokpit-sayfa--ferah {
  --dashboard-bosluk: calc(var(--space-8) + var(--space-3));
}
.kokpit-sayfa--ferah :deep(.akis-satir),
.kokpit-sayfa--ferah :deep(.bekleyen-satir) {
  padding-top: 11px;
  padding-bottom: 11px;
}
.kokpit-sayfa--ferah :deep(.hizli-islem) {
  min-height: 48px;
}
/* Birincil karo ferah modda da destek karolardan belirgin yüksek kalır. */
.kokpit-sayfa--ferah :deep(.hizli-islem--birincil) {
  min-height: 58px;
}
/* Hero: sol (KPI + kritik), sağ (hızlı işlemler). */
.kokpit-sube-kapsam {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  align-self: flex-start;
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--info-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--info-soft, var(--bg-secondary));
  color: var(--info-text, var(--text-secondary));
  font-size: var(--font-sm);
}
.kokpit-hero {
  display: grid;
  grid-template-columns: minmax(0, 2.4fr) minmax(220px, 1fr);
  gap: var(--dashboard-bosluk);
  align-items: stretch;
  min-width: 0;
}
.kokpit-hero-sol {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.kokpit-hero-sag {
  min-width: 0;
}
/* Orta: son işlemler + bekleyen işler. */
.kokpit-orta {
  display: grid;
  grid-template-columns: minmax(0, 2.2fr) minmax(280px, 1fr);
  gap: var(--dashboard-bosluk);
  align-items: stretch;
  min-width: 0;
}
.kokpit-orta-akis,
.kokpit-orta-bekleyen {
  min-width: 0;
}
/* Geniş ekran (≥2300px): oranlar içerik yoğunluğuna göre daralır. Hero sağ rayı
   540px'te kapanır (hızlı işlem karoları, 1760px içerikteki ~500px genişliğe
   yaklaşır); orta satırda "Bekleyen İşler" 1/2.8 paya çıkar. Eşiğin altında
   kural bağlamaz: 1440/1920/390 düzeni birebir aynı kalır. */
@media (min-width: 2300px) {
  .kokpit-hero {
    grid-template-columns: minmax(0, 1fr) minmax(420px, 540px);
  }
  .kokpit-orta {
    grid-template-columns: minmax(0, 1.8fr) minmax(340px, 1fr);
  }
}
.kokpit-detay {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
/* Başlık sözleşmesi: sayfa düzeyi h2'ler PanelKart standart başlığıyla aynı
   ölçekte (17px / 700 / 1.2 / metin birincil); kart içi kompakt etiketler
   12px uppercase + hafif izleme kullanır (PanelKart--kompakt-baslik). */
.kokpit-bolum-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  font-size: var(--font-xl);
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: normal;
  color: var(--text-primary);
}
.kokpit-bolum-baslik::before {
  content: '';
  width: 16px;
  height: 2px;
  border-radius: var(--radius-xs);
  background: var(--accent);
}
.kokpit-sekmeler {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 2px;
  width: fit-content;
  max-width: 100%;
  min-width: 0;
  padding: var(--space-1);
  border: 1px solid var(--surface-border, var(--border));
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
}
.kokpit-sekme {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 32px;
  padding: 0 var(--space-5);
  border: 1px solid transparent;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard),
    box-shadow var(--dur-fast) var(--ease-standard);
}
.kokpit-sekme:hover,
.kokpit-sekme:focus-visible {
  background: color-mix(in srgb, var(--bg-card) 55%, transparent);
  color: var(--text-primary);
}
.kokpit-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.kokpit-sekme--aktif {
  border-color: var(--surface-border, var(--border));
  background: var(--bg-card);
  color: var(--text-primary);
  box-shadow: var(--elev-1);
}
.kokpit-takvim {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin-top: var(--space-3);
  min-width: 0;
}
.kokpit-takvim-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
  text-align: left;
}
.kokpit-takvim-baslik:hover,
.kokpit-takvim-baslik:focus-visible {
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.kokpit-takvim-baslik:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.kokpit-takvim-ok {
  margin-left: auto;
  font-size: var(--font-xs);
  transition: transform var(--dur-fast) var(--ease-standard);
}
.kokpit-takvim-ok--acik {
  transform: rotate(180deg);
}
@media (max-width: 1100px) {
  .kokpit-hero,
  .kokpit-orta {
    grid-template-columns: minmax(0, 1fr);
  }
}
/* 320-380 px: iki kolonlu KPI'da para degerleri kirpilmasin. */
@media (max-width: 380px) {
  .kokpit-sayfa {
    --kpi-value-lg: 19px;
    --kpi-value: 13.5px;
  }
}
.kokpit-bolumler {
  display: flex;
  flex-direction: column;
  gap: var(--dashboard-bosluk);
  min-width: 0;
}
.kokpit-bolum {
  min-width: 0;
}
.kokpit-hata {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 11px;
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-xs);
}
.kokpit-hata-buton {
  margin-left: auto;
  padding: 3px 8px;
  border: 1px solid currentColor;
  border-radius: var(--radius-sm);
  background: transparent;
  color: inherit;
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
}
.kokpit-hata-buton:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
@media (pointer: coarse) {
  .kokpit-sekme {
    min-height: 44px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .kokpit-sekme,
  .kokpit-takvim-ok {
    transition: none;
  }
}
@media (max-width: 600px) {
  /* Yatay/dikey kenar boslugunu .main-content (app.css) zaten veriyor;
     burada tekrar padding eklemek 320px'te icerigi ~%15 daraltiyordu. */
  .kokpit-sekmeler {
    gap: var(--space-2);
  }
  .kokpit-sekme {
    padding: 0 var(--space-4);
  }
}
@media print {
  .kokpit-sayfa {
    max-width: none;
    padding: 0;
    background-image: none;
  }
  .kokpit-hero-sag,
  .kokpit-sekmeler {
    display: none !important;
  }
}
</style>
