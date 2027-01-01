<template>
  <div class="takip-sayfasi">
    <PageHeader
      :title="t('siparisTakip.title')"
      :subtitle="t('siparisTakip.subtitle')"
      icon="pi pi-sitemap"
    >
      <template #actions>
        <Button
          :label="t('siparisTakip.siparislereGit')"
          icon="pi pi-shopping-cart"
          class="p-button-outlined"
          @click="detayaGit('Siparisler')"
        />
        <Button
          :label="t('siparisTakip.excel')"
          icon="pi pi-file-excel"
          class="p-button-outlined"
          :loading="excelYukleniyor"
          @click="excelIndir"
        />
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          class="p-button-text p-button-sm"
          @click="yukle"
        />
      </template>
    </PageHeader>

    <!-- Stat seridi: 6 metrik, tek satir. Her hucre ilgili asamaya filtreler. -->
    <div
      class="stat-serit"
      role="group"
      :aria-label="t('siparisTakip.ozetGrubu')"
    >
      <button
        v-for="m in metrikler"
        :key="m.asama"
        type="button"
        class="stat"
        :class="{ 'stat--aktif': asama === m.asama, 'stat--tehlike': m.tehlike && m.deger > 0 }"
        :aria-pressed="asama === m.asama ? 'true' : 'false'"
        :data-test="`stat-${m.asama}`"
        @click="asamaSec(m.asama)"
      >
        <span class="stat-deger">{{ m.deger }}</span>
        <span class="stat-etiket">{{ m.etiket }}</span>
      </button>
    </div>

    <!-- Tek filtre dili: arama + asama segmenti + Filtreler paneli -->
    <section
      class="takip-filtre filtre-kart filtre-yuzey"
      :aria-label="t('siparisTakip.filtreler')"
    >
      <div class="filtre-satir">
        <IconField class="filtre-arama">
          <InputIcon class="pi pi-search" />
          <InputText
            id="takip-arama"
            v-model="filtreQ"
            name="siparisArama"
            :placeholder="t('siparisTakip.aramaPlaceholder')"
            :aria-label="t('siparisTakip.aramaPlaceholder')"
            class="filtre-arama-input"
            @input="filtreDegisti"
          />
        </IconField>
        <button
          type="button"
          class="filtre-dugme"
          :class="{ 'filtre-dugme--aktif': panelFiltreSayisi > 0, 'filtre-dugme--acik': filtrePaneli }"
          :aria-expanded="filtrePaneli ? 'true' : 'false'"
          aria-controls="takip-filtre-panel"
          data-test="filtre-dugme"
          @click="filtrePaneli = !filtrePaneli"
        >
          <i
            class="pi pi-filter"
            aria-hidden="true"
          />
          <span>{{ t('siparisTakip.filtreler') }}</span>
          <span
            v-if="panelFiltreSayisi > 0"
            class="filtre-sayi"
          >{{ panelFiltreSayisi }}</span>
        </button>
        <Button
          v-if="aktifFiltreSayisi > 0"
          :label="t('denetim.temizle')"
          icon="pi pi-filter-slash"
          class="p-button-text p-button-sm"
          data-test="filtre-temizle"
          @click="filtreTemizle"
        />
      </div>

      <AppSegment
        class="asama-segment"
        :model-value="asama"
        :options="asamaSecenekleri"
        :aria-etiketi="t('siparisTakip.asamaFiltresi')"
        tam-genislik
        @update:model-value="asamaDegisti"
      />

      <div
        v-if="filtrePaneli"
        id="takip-filtre-panel"
        class="filtre-panel"
      >
        <div class="filtre-alan">
          <label for="takip-sofor">{{ t('siparisTakip.sofor') }}</label>
          <Dropdown
            v-model="filtreSofor"
            input-id="takip-sofor"
            :options="soforSecenekleri"
            option-label="ad"
            option-value="deger"
            :placeholder="t('siparisTakip.tumSoforler')"
            show-clear
            filter
            class="filtre-select"
            @change="filtreDegisti"
          />
        </div>
        <div class="filtre-alan">
          <label for="takip-durum">{{ t('siparisTakip.siparisDurumu') }}</label>
          <Dropdown
            v-model="filtreDurum"
            input-id="takip-durum"
            :options="durumSecenekleri"
            option-label="ad"
            option-value="deger"
            :placeholder="t('siparisTakip.durumFiltre')"
            show-clear
            class="filtre-select"
            @change="durumSecildi"
          />
        </div>
        <div class="filtre-alan">
          <label for="takip-sirala">{{ t('siparisTakip.siralama') }}</label>
          <Dropdown
            v-model="sirala"
            input-id="takip-sirala"
            :options="siralamaSecenekleri"
            option-label="ad"
            option-value="deger"
            class="filtre-select"
            @change="filtreDegisti"
          />
        </div>
      </div>

      <div
        v-if="aktifFiltreler.length"
        class="aktif-filtreler"
        data-test="aktif-filtreler"
      >
        <span class="aktif-etiket">{{ t('siparisTakip.aktifFiltreler') }}</span>
        <button
          v-for="f in aktifFiltreler"
          :key="f.tip"
          type="button"
          class="aktif-cip"
          :aria-label="f.etiket + ' — ' + t('siparisTakip.filtreKaldir')"
          :data-test="`aktif-filtre-${f.tip}`"
          @click="filtreCipKaldir(f.tip)"
        >
          <i
            v-if="f.ikon"
            :class="f.ikon"
            aria-hidden="true"
          />
          <span class="aktif-cip-metin">{{ f.etiket }}</span>
          <i
            class="pi pi-times"
            aria-hidden="true"
          />
        </button>
      </div>
    </section>

    <div
      v-if="yukleniyor"
      class="takip-iskelet"
      role="status"
      :aria-label="t('common.loading')"
    >
      <SkeletonLoader
        :count="4"
        height="88px"
      />
    </div>

    <EmptyState
      v-else-if="!satirlar.length"
      yuzey
      icon="pi pi-shopping-cart"
      :message="filtreVar ? t('siparisTakip.filtreBos') : t('siparisTakip.bos')"
      :sub-message="filtreVar ? t('siparisTakip.filtreBosIpucu') : t('siparisTakip.bosIpucu')"
      :action-label="t('siparisTakip.siparislerGit')"
      action-icon="pi pi-arrow-right"
      data-test="takip-bos"
      @action="detayaGit('Siparisler')"
    />

    <div
      v-else
      class="takip-liste"
    >
      <div
        v-for="s in satirlar"
        :key="s.siparisId"
        class="takip-kart tiklanabilir"
        data-test="takip-kart"
        @click="satirAc(s)"
      >
        <div class="kart-ust">
          <div class="kart-kimlik">
            <strong class="siparis-no">{{ s.siparisNo }}</strong>
            <span
              v-if="s.cariAd"
              class="kart-cari"
            >{{ s.cariAd }}</span>
          </div>
          <div class="kart-rozetler">
            <Tag
              v-if="s.teslimatGecikti"
              :value="t('siparisTakip.gecikti')"
              severity="danger"
            />
            <Tag
              :value="anaDurum(s).etiket"
              :severity="anaDurum(s).severity"
            />
          </div>
        </div>

        <!-- Kompakt ilerleme: tamam ✓ / aktif vurgulu / bekliyor bos -->
        <div class="kart-orta">
          <ol
            class="akis"
            :aria-label="akisOzeti(s)"
          >
            <li
              v-for="a in akisAdimlari(s)"
              :key="a.anahtar"
              class="akis-adim"
              :class="`akis-adim--${a.durum}`"
              :aria-current="a.durum === 'aktif' ? 'step' : undefined"
            >
              <span
                class="akis-nokta"
                aria-hidden="true"
              >
                <i
                  v-if="a.durum === 'tamam'"
                  class="pi pi-check"
                />
                <i
                  v-else-if="a.durum === 'aktif'"
                  :class="a.ikon"
                />
              </span>
              <span class="akis-etiket">{{ a.etiket }}</span>
              <span class="sr-only">{{ a.durumEtiketi }}</span>
            </li>
          </ol>

          <div
            v-if="s.driverAd || s.beklenenTeslimTarihi"
            class="kart-meta"
          >
            <span v-if="s.driverAd">
              <i
                class="pi pi-user"
                aria-hidden="true"
              />
              {{ t('siparisTakip.soforEtiket', { ad: s.driverAd }) }}
            </span>
            <span v-if="s.beklenenTeslimTarihi">
              <i
                class="pi pi-calendar"
                aria-hidden="true"
              />
              {{ t('siparisTakip.beklenen') }}: {{ formatTarih(s.beklenenTeslimTarihi) }}
            </span>
          </div>
        </div>

        <div class="kart-alt">
          <p class="siradaki">
            <template v-if="s.siparisDurum === 'IPTAL'">
              {{ t('siparisTakip.iptalEdildi') }}
            </template>
            <template v-else-if="siradakiAdim(s)">
              {{ t('siparisTakip.siradakiAdim', { adim: siradakiAdim(s) }) }}
            </template>
            <template v-else>
              {{ t('siparisTakip.tamamlandi') }}
            </template>
          </p>
          <div class="kart-aksiyonlar">
            <Button
              v-if="uretimEmriGerekli(s)"
              :label="t('uretim.siparistenEmir')"
              icon="pi pi-cog"
              class="p-button-sm p-button-outlined uretim-buton"
              :loading="emirOlusturuluyor === s.siparisId"
              @click.stop="uretimEmriSor(s)"
            />
            <Button
              v-else
              :label="t('siparisTakip.detay')"
              icon="pi pi-arrow-right"
              icon-pos="right"
              class="p-button-sm p-button-outlined"
              data-test="kart-detay"
              @click.stop="satirAc(s)"
            />
            <Button
              icon="pi pi-ellipsis-h"
              class="p-button-text p-button-sm"
              :aria-label="t('siparisTakip.digerIslemler')"
              data-test="kart-menu"
              @click.stop="menuAc(s, $event)"
            />
          </div>
        </div>
      </div>
    </div>

    <Paginator
      v-if="toplam > sayfaBoyutu"
      :rows="sayfaBoyutu"
      :total-records="toplam"
      :first="sayfa * sayfaBoyutu"
      :rows-per-page-options="[10, 25, 50]"
      @page="sayfaDegisti"
    />

    <Menu
      ref="islemMenu"
      :model="islemMenusu"
      popup
    />

    <SiparisTakipDetayDrawer
      v-model:visible="detayDrawer"
      :satir="seciliSatir"
      @uretim-emri="uretimEmriSor"
      @git="detayaGit"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { siparisTakipAPI, uretimAPI, excelAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import AppSegment from '../components/AppSegment.vue'
import SiparisTakipDetayDrawer from '../components/SiparisTakipDetayDrawer.vue'
import { useI18n } from 'vue-i18n'
import { formatTarih } from '../utils/format.js'

const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const router = useRouter()
const { t } = useI18n()

const satirlar = ref([])
const toplam = ref(0)
const sayfa = ref(0)
const SAYFA_BOYUTU_ANAHTAR = 'raspel_siparis_takip_sayfa_boyutu'
const sayfaBoyutu = ref(Number(localStorage.getItem(SAYFA_BOYUTU_ANAHTAR)) || 25)
const yukleniyor = ref(false)
const excelYukleniyor = ref(false)
const emirOlusturuluyor = ref(null)
const detayDrawer = ref(false)
const seciliSatir = ref(null)
const islemMenu = ref(null)
const menuSatir = ref(null)

const satirAc = (s) => {
  seciliSatir.value = s
  detayDrawer.value = true
}
const detayaGit = (name) => {
  detayDrawer.value = false
  router.push({ name })
}

const filtreQ = ref('')
const filtreDurum = ref(null)
const filtreSofor = ref(null)
const filtrePaneli = ref(false)
/** Asama filtresi tek otorite: TUMU | BEKLEYEN | URETIM | SEVK | TESLIM | GECIKEN */
const asama = ref('TUMU')
const sirala = ref('tarih,desc')
let aramaZaman = null

const soforListesi = ref([])

// KPI ozeti.
const ozet = ref({ toplam: 0, bekleyen: 0, uretimde: 0, sevkte: 0, teslimEdildi: 0, geciken: 0, iptal: 0 })
const ozetYukle = async () => {
  try {
    const r = await siparisTakipAPI.ozet()
    ozet.value = { ...ozet.value, ...(r.data || {}) }
  } catch {
    /* ozet alinamazsa KPI sifirda kalir */
  }
}

const siralamaSecenekleri = computed(() => [
  { ad: t('siparisTakip.siralaTarih'), deger: 'tarih,desc' },
  { ad: t('siparisTakip.siralaNo'), deger: 'siparisNo,asc' }
])

// Asama segmenti: mevcut filtre durumlarina birebir baglanir.
const asamaSecenekleri = computed(() => [
  { value: 'TUMU', label: t('siparisTakip.tumu') },
  { value: 'BEKLEYEN', label: t('siparisTakip.bekleyen') },
  { value: 'URETIM', label: t('siparisTakip.uretimde') },
  { value: 'SEVK', label: t('siparisTakip.sevkte') },
  { value: 'TESLIM', label: t('siparisTakip.teslimde') },
  { value: 'GECIKEN', label: t('siparisTakip.geciken') }
])

const asamaEtiketi = computed(
  () => asamaSecenekleri.value.find((s) => s.value === asama.value)?.label || ''
)

// Stat seridi: metrik -> asama filtresi.
const metrikler = computed(() => [
  { asama: 'TUMU', etiket: t('siparisTakip.kpiToplam'), deger: ozet.value.toplam },
  { asama: 'BEKLEYEN', etiket: t('siparisTakip.kpiBekleyen'), deger: ozet.value.bekleyen },
  { asama: 'URETIM', etiket: t('siparisTakip.kpiUretimde'), deger: ozet.value.uretimde },
  { asama: 'SEVK', etiket: t('siparisTakip.kpiSevkte'), deger: ozet.value.sevkte },
  { asama: 'TESLIM', etiket: t('siparisTakip.kpiTeslim'), deger: ozet.value.teslimEdildi },
  { asama: 'GECIKEN', etiket: t('siparisTakip.kpiGeciken'), deger: ozet.value.geciken, tehlike: true }
])

const asamaSec = (deger) => {
  // Aktif metrige tekrar tiklamak filtreyi kaldirir (TUMU'ya doner).
  asamaDegisti(asama.value === deger && deger !== 'TUMU' ? 'TUMU' : deger)
}

const asamaDegisti = (deger) => {
  asama.value = deger
  // Asama secimi panel durum filtresini sifirlar; tek filtre dili.
  filtreDurum.value = null
  sayfa.value = 0
  yukle()
}

// Panel durum filtresi secilirse asama "Tumu"ya doner.
const durumSecildi = () => {
  asama.value = 'TUMU'
  filtreDegisti()
}

// Sipariş seviyesindeki durumlar (filtre için).
const SIPARIS_DURUMLARI = ['TASLAK', 'TEKLIF', 'SIPARIS', 'BEKLIYOR', 'HAZIRLANIYOR', 'YOLDA', 'TESLIM_EDILDI', 'FATURA_KESILDI', 'IPTAL']
const durumSecenekleri = computed(() => SIPARIS_DURUMLARI.map((d) => ({ ad: durumEtiket(d), deger: d })))
const soforSecenekleri = computed(() => soforListesi.value.map((s) => ({ ad: s, deger: s })))

const filtreVar = computed(
  () => !!(filtreQ.value?.trim() || filtreDurum.value || filtreSofor.value || asama.value !== 'TUMU')
)

// Ham enum kodlarını (FATURA_KESILDI) çevir; bilinmeyen kodu olduğu gibi bırak.
const durumEtiket = (kod) => {
  if (!kod) return ''
  const anahtar = `siparisTakip.durum.${kod}`
  const ceviri = t(anahtar)
  return ceviri === anahtar ? kod : ceviri
}

// "tamam" artık yalnızca GERÇEKTEN tamamlanan durumlar için (eskiden TASLAK
// bile tamam sayılıyordu).
const siparisTamam = (s) => !['TEKLIF', 'TASLAK', 'IPTAL'].includes(s.siparisDurum) && !!s.siparisDurum
const uretimTamam = (s) => s.uretimDurum === 'TAMAMLANDI'
const sevkTamam = (s) => ['KESILDI', 'TAMAMLANDI'].includes(s.sevkDurum)

const durumSeverity = (d) => {
  if (!d) return 'secondary'
  if (['IPTAL', 'REDDEDILDI', 'HATA'].includes(d)) return 'danger'
  if (['TAMAMLANDI', 'KESILDI', 'TESLIM_EDILDI', 'ONAYLANDI'].includes(d)) return 'success'
  if (['URETIMDE', 'BEKLEMEDE', 'YOLDA', 'HAZIRLANIYOR'].includes(d)) return 'info'
  return 'warn'
}

/** Karttaki TEK durum etiketi: zincirde en ileri adimin durumu. */
const anaDurum = (s) => {
  const kod = s.teslimatDurum || s.sevkDurum || s.uretimDurum || s.siparisDurum
  return { etiket: durumEtiket(kod) || t('siparisTakip.yok'), severity: durumSeverity(kod) }
}

/**
 * Kompakt ilerleme: her adim tamam / aktif / bekliyor.
 * Ilk tamamlanmamis adim "aktif" olur; boylece her kartta tek bir sonraki
 * adim vurgulanir ve goz nereye gidecegini bilir.
 */
const akisAdimlari = (s) => {
  const iptal = s.siparisDurum === 'IPTAL'
  const tamamlar = [siparisTamam(s), uretimTamam(s), sevkTamam(s), s.teslimatDurum === 'TESLIM_EDILDI']
  const adimlar = [
    { anahtar: 'siparis', etiket: t('siparisTakip.siparis'), ikon: 'pi pi-file' },
    { anahtar: 'uretim', etiket: t('siparisTakip.uretim'), ikon: 'pi pi-cog' },
    { anahtar: 'sevk', etiket: t('siparisTakip.sevk'), ikon: 'pi pi-truck' },
    { anahtar: 'teslimat', etiket: t('siparisTakip.teslimat'), ikon: 'pi pi-map-marker' }
  ]
  let aktifVerildi = false
  return adimlar.map((adim, i) => {
    let durum = 'bekliyor'
    if (!iptal) {
      if (tamamlar[i]) durum = 'tamam'
      else if (!aktifVerildi) {
        durum = 'aktif'
        aktifVerildi = true
      }
    }
    const durumEtiketi =
      durum === 'tamam'
        ? t('siparisTakip.adimDurumTamam')
        : durum === 'aktif'
          ? t('siparisTakip.adimDurumAktif')
          : t('siparisTakip.bekliyor')
    return { ...adim, durum, durumEtiketi }
  })
}

const akisOzeti = (s) => {
  const adimlar = akisAdimlari(s)
  const tamam = adimlar.filter((a) => a.durum === 'tamam').length
  const siradaki = adimlar.find((a) => a.durum === 'aktif')
  return siradaki
    ? t('siparisTakip.akisOzet', { tamam, toplam: adimlar.length, adim: siradaki.etiket })
    : t('siparisTakip.akisOzetTamam', { toplam: adimlar.length })
}

const siradakiAdim = (s) => akisAdimlari(s).find((a) => a.durum === 'aktif')?.etiket || null

/** Birincil aksiyon: uretim emri yoksa emir olusturma, aksi halde detay. */
const uretimEmriGerekli = (s) => !s.uretimDurum && s.siparisDurum !== 'IPTAL'

const aktifFiltreler = computed(() => {
  const liste = []
  if (filtreQ.value?.trim()) {
    liste.push({ tip: 'arama', etiket: filtreQ.value.trim(), ikon: 'pi pi-search' })
  }
  if (asama.value !== 'TUMU') {
    liste.push({ tip: 'asama', etiket: asamaEtiketi.value, ikon: 'pi pi-filter' })
  }
  if (filtreSofor.value) {
    liste.push({ tip: 'sofor', etiket: filtreSofor.value, ikon: 'pi pi-user' })
  }
  if (filtreDurum.value) {
    liste.push({ tip: 'durum', etiket: durumEtiket(filtreDurum.value), ikon: 'pi pi-tag' })
  }
  if (sirala.value !== 'tarih,desc') {
    const ad = siralamaSecenekleri.value.find((o) => o.deger === sirala.value)?.ad || sirala.value
    liste.push({ tip: 'siralama', etiket: ad, ikon: 'pi pi-sort-alt' })
  }
  return liste
})

const aktifFiltreSayisi = computed(() => aktifFiltreler.value.length)
// Panel dugmesindeki rozet: panelde yonetilen filtreler (asama segmentte).
const panelFiltreSayisi = computed(
  () => aktifFiltreler.value.filter((f) => ['sofor', 'durum', 'siralama'].includes(f.tip)).length
)

const filtreCipKaldir = (tip) => {
  if (tip === 'arama') filtreQ.value = ''
  if (tip === 'asama') asama.value = 'TUMU'
  if (tip === 'sofor') filtreSofor.value = null
  if (tip === 'durum') filtreDurum.value = null
  if (tip === 'siralama') sirala.value = 'tarih,desc'
  sayfa.value = 0
  yukle()
}

const uretimEmriSor = (s) => {
  confirm.require({
    header: t('uretim.siparistenEmir'),
    message: t('siparisTakip.uretimEmriOnay', { no: s.siparisNo }),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evet'),
    rejectLabel: t('common.cancel'),
    accept: () => uretimEmriOlustur(s)
  })
}

const uretimEmriOlustur = async (s) => {
  emirOlusturuluyor.value = s.siparisId
  try {
    const r = await uretimAPI.siparistenEmir(s.siparisId)
    const adet = (r.data || []).length
    toastBildirim.basarili(t('uretim.emirOlusturulduN', { n: adet }))
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('uretim.emirOlusturulamadi'))
  } finally {
    emirOlusturuluyor.value = null
  }
}

const menuAc = (s, olay) => {
  menuSatir.value = s
  islemMenu.value?.toggle(olay)
}

/** Kart menusu: birincil aksiyon disindaki islemler. */
const islemMenusu = computed(() => {
  const s = menuSatir.value
  if (!s) return []
  const ogeler = []
  // Birincil aksiyon "Uretim emri" iken detay menude kalir; tersi durumda
  // detay zaten birincil butondur, menude tekrarlanmaz.
  if (uretimEmriGerekli(s)) {
    ogeler.push({ label: t('siparisTakip.detay'), icon: 'pi pi-eye', command: () => satirAc(s) })
  }
  ogeler.push({
    label: t('siparisTakip.siparislereGit'),
    icon: 'pi pi-shopping-cart',
    command: () => detayaGit('Siparisler')
  })
  ogeler.push({
    label: t('siparisTakip.teslimatlaraGit'),
    icon: 'pi pi-truck',
    command: () => detayaGit('Teslimatlar')
  })
  return ogeler
})

// Liste ve Excel'in paylastigi filtre parametreleri.
const filtreParams = () => {
  const params = {}
  if (filtreQ.value?.trim()) params.q = filtreQ.value.trim()
  if (filtreDurum.value) params.durum = filtreDurum.value
  if (filtreSofor.value) params.sofor = filtreSofor.value
  if (asama.value === 'GECIKEN') params.geciken = true
  if (asama.value === 'URETIM') params.uretimde = true
  if (asama.value === 'BEKLEYEN') params.durum = 'BEKLIYOR'
  if (asama.value === 'SEVK') params.durum = 'YOLDA'
  if (asama.value === 'TESLIM') params.durum = 'TESLIM_EDILDI'
  return params
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const r = await siparisTakipAPI.zincir({
      page: sayfa.value,
      size: sayfaBoyutu.value,
      sort: sirala.value,
      ...filtreParams()
    })
    satirlar.value = r.data?.content || unwrapList(r)
    toplam.value = r.data?.totalElements ?? satirlar.value.length
  } catch {
    toastBildirim.hata(t('siparisTakip.hataYukleme'))
  }
  yukleniyor.value = false
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const res = await excelAPI.siparisTakip(filtreParams())
    const url = window.URL.createObjectURL(
      new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    )
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `siparis-takip-${new Date().toISOString().slice(0, 10)}.xlsx`)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toastBildirim.basarili(t('siparisTakip.excelIndirildi'))
  } catch {
    toastBildirim.hata(t('siparisTakip.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}

const soforleriYukle = async () => {
  try {
    const r = await siparisTakipAPI.soforler()
    soforListesi.value = Array.isArray(r.data) ? r.data : unwrapList(r)
  } catch {
    soforListesi.value = []
  }
}

const filtreDegisti = () => {
  if (aramaZaman) clearTimeout(aramaZaman)
  aramaZaman = setTimeout(() => {
    sayfa.value = 0
    yukle()
  }, 300)
}

const filtreTemizle = () => {
  filtreQ.value = ''
  filtreDurum.value = null
  filtreSofor.value = null
  asama.value = 'TUMU'
  sirala.value = 'tarih,desc'
  sayfa.value = 0
  yukle()
}

const sayfaDegisti = (e) => {
  sayfa.value = e.page
  sayfaBoyutu.value = e.rows
  localStorage.setItem(SAYFA_BOYUTU_ANAHTAR, String(e.rows))
  yukle()
}

onMounted(() => {
  soforleriYukle()
  yukle()
  ozetYukle()
})
</script>

<style scoped>
.takip-sayfasi {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

/* --- Stat seridi: tek yuzey, 6 kompakt hucre --- */
.stat-serit {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--elev-1);
  overflow: hidden;
}
.stat {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: var(--space-1);
  min-width: 0;
  min-height: var(--cip-yukseklik-dokunma);
  padding: var(--space-3) var(--space-5);
  background: transparent;
  border: 0;
  border-radius: 0;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: background var(--dur-fast) var(--ease-standard);
}
.stat + .stat {
  border-left: 1px solid var(--border);
}
.stat:hover {
  background: var(--bg-muted);
}
.stat:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.stat--aktif {
  /* Tek dolu vurgu segmentte kalir; stat hucreleri yalnizca zemin + metin
     tonuyla isaretlenir (ayni durumu iki kez bagirmasin). */
  background: var(--bg-muted);
}
.stat-deger {
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  line-height: 1.2;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.stat--tehlike .stat-deger {
  color: var(--danger-text);
}
.stat--aktif .stat-deger {
  color: var(--accent-text);
}
.stat-etiket {
  max-width: 100%;
  font-size: var(--font-xs);
  color: var(--text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.stat--aktif .stat-etiket {
  color: var(--accent-text);
}

/* --- Filtre yuzeyi --- */
/* `.filtre-kart` ortak sozlesmesini korur (global stil satir duzenindedir);
   bu ekranda kart dikey akis oldugu icin yon/olcu burada ezilir. */
.filtre-yuzey {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: var(--space-4);
  margin: 0;
  padding: var(--space-4) var(--space-5);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}
.filtre-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.filtre-arama {
  flex: 1 1 240px;
  max-width: 420px;
}
.filtre-arama-input {
  width: 100%;
}
.filtre-dugme {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--cip-yukseklik-sm);
  padding: 0 var(--space-5);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.filtre-dugme:hover {
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.filtre-dugme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.filtre-dugme--aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.filtre-dugme--acik {
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.filtre-sayi {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: var(--space-6);
  padding: 0 var(--space-1);
  border-radius: var(--radius-pill);
  background: var(--accent);
  color: var(--accent-contrast);
  font-size: var(--font-2xs);
  font-weight: var(--weight-bold);
  line-height: var(--space-5);
}
.filtre-panel {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
  align-items: start;
  padding-top: var(--space-4);
  border-top: 1px solid var(--border);
}
@media (max-width: 900px) {
  .filtre-panel {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
.filtre-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.filtre-alan label {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.filtre-select {
  width: 100%;
}

/* --- Aktif filtre cipleri (tek satir) --- */
.aktif-filtreler {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.aktif-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--text-muted);
}
.aktif-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  max-width: 100%;
  min-height: var(--cip-yukseklik-sm);
  padding: 0 var(--space-3);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.aktif-cip:hover {
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.aktif-cip:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.aktif-cip-metin {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.aktif-cip i {
  font-size: var(--font-2xs);
}

/* --- Kartlar --- */
.takip-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.takip-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-5) var(--space-6);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}
.tiklanabilir {
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    box-shadow var(--dur-fast) var(--ease-standard);
}
.tiklanabilir:hover {
  border-color: var(--accent-border);
  box-shadow: var(--elev-2);
}
.kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
}
.kart-kimlik {
  display: flex;
  align-items: baseline;
  gap: var(--space-3);
  flex-wrap: wrap;
  min-width: 0;
}
.siparis-no {
  font-size: var(--font-lg);
  font-weight: var(--weight-bold);
  letter-spacing: -0.01em;
  color: var(--text-primary);
}
.kart-cari {
  min-width: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.kart-rozetler {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}

/* --- Kompakt ilerleme --- */
/* Adimlar tek satirda, dogal genisliklerinde kalir (etiket kirpilmaz);
   baglanti cizgileri sabit kisa ray olarak araya girer. */
.kart-orta {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  flex-wrap: wrap;
  min-width: 0;
}
.akis {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  list-style: none;
  min-width: 0;
}
.akis-adim {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex: 0 0 auto;
  min-width: 0;
}
/* Baglanti cizgisi: adimlar arasi ince ray, tamamlaninca yesile doner. */
.akis-adim:not(:last-child)::after {
  content: '';
  flex: 0 0 var(--space-5);
  height: 1px;
  border-radius: var(--radius-pill);
  background: var(--border);
}
.akis-adim--tamam:not(:last-child)::after {
  background: var(--success-border);
}
.akis-nokta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--space-6);
  height: var(--space-6);
  flex-shrink: 0;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  background: var(--bg-muted);
  color: var(--text-muted);
  font-size: var(--font-2xs);
}
.akis-nokta i {
  line-height: 1;
}
.akis-adim--tamam .akis-nokta {
  background: var(--success-soft);
  border-color: var(--success-border);
  color: var(--success-on-soft);
}
.akis-adim--aktif .akis-nokta {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
  box-shadow: 0 0 0 2px var(--accent-soft);
}
.akis-etiket {
  flex: 0 0 auto;
  min-width: 0;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  white-space: nowrap;
}
.akis-adim--tamam .akis-etiket {
  color: var(--text-secondary);
}
.akis-adim--aktif .akis-etiket {
  color: var(--accent-text);
}

/* --- Kart alt satiri: siradaki adim + aksiyonlar --- */
.kart-alt {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
}
.siradaki {
  min-width: 0;
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.kart-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-left: auto;
}
.kart-meta {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  flex-wrap: wrap;
  margin-left: auto;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kart-meta span {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-width: 0;
}
.kart-meta i {
  font-size: var(--font-2xs);
}
.takip-iskelet {
  margin-bottom: var(--space-4);
}

/* PrimeVue Tag severity renkleri marka tonundan turetildigi icin kucuk
   metinde AA vermiyordu; kart etiketleri tema token'lariyla boyanir. */
.kart-rozetler :deep(.p-tag.p-tag-info) {
  background: var(--info-soft);
  color: var(--info-on-soft);
}
.kart-rozetler :deep(.p-tag.p-tag-success) {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.kart-rozetler :deep(.p-tag.p-tag-warn) {
  background: var(--warning-soft);
  color: var(--warning-on-soft);
}
.kart-rozetler :deep(.p-tag.p-tag-danger) {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.kart-rozetler :deep(.p-tag.p-tag-secondary) {
  background: var(--bg-muted);
  color: var(--text-secondary);
}

/* --- Responsive: 6'li -> 3x2 -> 2x3 --- */
@media (max-width: 1120px) {
  .stat-serit {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .stat + .stat {
    border-left: 0;
  }
  .stat:nth-child(3n + 2),
  .stat:nth-child(3n + 3) {
    border-left: 1px solid var(--border);
  }
  .stat:nth-child(n + 4) {
    border-top: 1px solid var(--border);
  }
}

@media (max-width: 520px) {
  .stat-serit {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .stat:nth-child(n) {
    border-left: 0;
    border-top: 0;
  }
  .stat:nth-child(2n) {
    border-left: 1px solid var(--border);
  }
  .stat:nth-child(n + 3) {
    border-top: 1px solid var(--border);
  }
}

@media (max-width: 640px) {
  .takip-sayfasi {
    gap: var(--space-5);
  }
  /* Dar ekranda segment 3+3 dizilir; 4+2 gibi dengesiz kirilma olmaz. */
  .asama-segment :deep(.p-togglebutton) {
    flex: 1 1 calc(33.333% - var(--space-2));
  }
  .filtre-yuzey {
    padding: var(--space-4);
  }
  .filtre-arama {
    flex: 1 1 100%;
    max-width: none;
  }
  .filtre-dugme {
    min-height: var(--cip-yukseklik-dokunma);
    flex: 1 1 auto;
    justify-content: center;
  }
  .filtre-panel {
    grid-template-columns: minmax(0, 1fr);
  }
  .aktif-cip {
    min-height: var(--cip-yukseklik-dokunma);
  }
  .takip-kart {
    padding: var(--space-4) var(--space-5);
  }
  .akis {
    gap: var(--space-1);
  }
  .akis-adim {
    gap: var(--space-1);
  }
  .kart-meta {
    margin-left: 0;
  }
  .kart-aksiyonlar {
    width: 100%;
    margin-left: 0;
  }
  .kart-aksiyonlar :deep(.p-button) {
    min-height: var(--cip-yukseklik-dokunma);
  }
  .kart-aksiyonlar :deep(.p-button:first-child) {
    flex: 1 1 auto;
  }
}

/* Hareket duyarliligi: gecisler kapanir, geri bildirim renkle kalir. */
@media (prefers-reduced-motion: reduce) {
  .stat,
  .filtre-dugme,
  .aktif-cip,
  .tiklanabilir {
    transition: none;
  }
}
</style>
