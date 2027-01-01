<template>
  <div class="ist-icerik">
    <section
      v-if="ozet"
      class="ist-kpi-grid"
      :aria-label="t('istisna.kpiBaslik')"
      data-test="istisna-kpi-grid"
    >
      <button
        v-for="kart in kpiKartlari"
        :key="kart.id"
        type="button"
        class="ist-kpi"
        :class="{ 'ist-kpi--aktif': kpiAktif(kart) }"
        :aria-pressed="kpiAktif(kart) ? 'true' : 'false'"
        :data-test="`istisna-kpi-${kart.id}`"
        @click="kpiTikla(kart)"
      >
        <span class="ist-kpi-etiket">{{ kart.etiket }}</span>
        <span class="ist-kpi-deger">{{ kart.deger ?? 0 }}</span>
      </button>
    </section>

    <div
      class="ist-sekme-satir"
      role="group"
      :aria-label="t('istisna.kapsamAria')"
    >
      <button
        v-for="sekme in kapsamSekmeleri"
        :key="`kapsam-${sekme.id || 'hepsi'}`"
        type="button"
        class="ist-sekme"
        :class="{ 'ist-sekme--aktif': kapsam === sekme.id }"
        :aria-pressed="kapsam === sekme.id ? 'true' : 'false'"
        :data-test="`istisna-kapsam-${sekme.id || 'hepsi'}`"
        @click="kapsamSec(sekme.id)"
      >
        {{ sekme.etiket }}
      </button>
    </div>

    <div class="ist-kart">
      <div class="ist-filtre-grid">
        <div class="ist-alan">
          <label for="istisna-filtre-kategori">{{ t('istisna.filtre.filtreKategori') }}</label>
          <Select
            id="istisna-filtre-kategori"
            v-model="filtre.kategori"
            :options="kategoriSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.filtre.filtreKategori')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-kural">{{ t('istisna.filtre.filtreKural') }}</label>
          <Select
            id="istisna-filtre-kural"
            v-model="filtre.kuralKodu"
            :options="kuralSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.filtre.filtreKural')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-onem">{{ t('istisna.filtre.filtreOnem') }}</label>
          <Select
            id="istisna-filtre-onem"
            v-model="filtre.onem"
            :options="onemSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.filtre.filtreOnem')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-durum">{{ t('istisna.filtre.filtreDurum') }}</label>
          <Select
            id="istisna-filtre-durum"
            v-model="filtre.durum"
            :options="durumSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.filtre.filtreDurum')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-sorumlu">{{ t('istisna.filtre.filtreSorumlu') }}</label>
          <Select
            id="istisna-filtre-sorumlu"
            v-model="filtre.sorumluKullaniciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.filtre.filtreSorumlu')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-rol">{{ t('istisna.filtre.rol') }}</label>
          <Select
            id="istisna-filtre-rol"
            v-model="filtre.sorumluRol"
            :options="rolSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.filtre.rol')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-kaynak">{{ t('istisna.filtre.filtreKaynak') }}</label>
          <Select
            id="istisna-filtre-kaynak"
            v-model="filtre.kaynak"
            :options="kaynakSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.filtre.filtreKaynak')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-baslangic">{{ t('istisna.filtre.baslangic') }}</label>
          <AppDatePicker
            id="istisna-filtre-baslangic"
            v-model="filtre.baslangic"
            class="w-full"
            :aria-label="t('istisna.filtre.baslangic')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-bitis">{{ t('istisna.filtre.bitis') }}</label>
          <AppDatePicker
            id="istisna-filtre-bitis"
            v-model="filtre.bitis"
            class="w-full"
            :aria-label="t('istisna.filtre.bitis')"
          />
        </div>
        <div class="ist-alan">
          <label for="istisna-filtre-siralama">{{ t('istisna.filtre.siralama') }}</label>
          <Select
            id="istisna-filtre-siralama"
            v-model="siralama"
            :options="siralamaSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.filtre.siralama')"
          />
        </div>
        <div class="ist-alan ist-alan-genis">
          <label for="istisna-filtre-arama">{{ t('istisna.filtre.arama') }}</label>
          <InputText
            id="istisna-filtre-arama"
            v-model="filtre.q"
            class="w-full"
            :placeholder="t('istisna.filtre.aramaPlaceholder')"
            :aria-label="t('istisna.filtre.arama')"
            @keyup.enter="uygula"
          />
        </div>
      </div>
      <div class="ist-filtre-aksiyonlar">
        <Button
          :label="t('istisna.temizle')"
          icon="pi pi-filter-slash"
          size="small"
          text
          data-test="istisna-filtre-temizle"
          @click="temizle"
        />
        <Button
          :label="t('istisna.uygula')"
          icon="pi pi-search"
          size="small"
          :loading="yukleniyor"
          data-test="istisna-filtre-uygula"
          @click="uygula"
        />
      </div>
    </div>

    <div
      class="ist-kart"
      :aria-busy="yukleniyor ? 'true' : 'false'"
    >
      <div class="ist-toolbar">
        <strong class="ist-kart-baslik">{{ t('istisna.tabs.vakalar') }}</strong>
        <span
          class="ist-alt-not"
          role="status"
          aria-live="polite"
        >{{ t('istisna.kayitSayisi', { n: toplam }) }}</span>
      </div>

      <div
        v-if="hata && !yukleniyor && !liste.length"
        class="ist-hata-kutu"
        role="alert"
        data-test="istisna-hata"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        <div class="ist-kutu-icerik">
          <p class="ist-kutu-metin">
            {{ hata }}
          </p>
        </div>
        <Button
          :label="t('istisna.yenile')"
          icon="pi pi-refresh"
          size="small"
          outlined
          @click="verileriYukle"
        />
      </div>

      <div
        v-else-if="yukleniyor && !liste.length"
        class="ist-iskelet-liste"
        aria-hidden="true"
        data-test="istisna-yukleniyor"
      >
        <span
          v-for="satir in 6"
          :key="satir"
          class="ist-iskelet"
        />
      </div>

      <div
        v-else-if="!yukleniyor && !liste.length"
        class="ist-bos"
        data-test="istisna-bos"
      >
        <i
          class="pi pi-inbox"
          aria-hidden="true"
        />
        <p class="ist-alt-not">
          {{ filtreAktif ? t('istisna.bosFiltre') : t('istisna.bosVaka') }}
        </p>
        <Button
          v-if="filtreAktif"
          :label="t('istisna.filtreleriTemizle')"
          icon="pi pi-filter-slash"
          size="small"
          outlined
          @click="temizle"
        />
      </div>

      <template v-else>
        <div
          v-if="hata"
          class="ist-hata-kutu"
          role="alert"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <div class="ist-kutu-icerik">
            <p class="ist-kutu-metin">
              {{ hata }}
            </p>
          </div>
        </div>
        <div class="ist-tablo-sarici">
          <table
            class="ist-tablo"
            :aria-label="t('istisna.tablo.listeAria')"
          >
            <thead>
              <tr>
                <th scope="col">
                  {{ t('istisna.tablo.vakaNo') }}
                </th>
                <th scope="col">
                  {{ t('istisna.tablo.tabloBaslik') }}
                </th>
                <th scope="col">
                  {{ t('istisna.tablo.tabloKategori') }}
                </th>
                <th scope="col">
                  {{ t('istisna.tablo.tabloOnem') }}
                </th>
                <th scope="col">
                  {{ t('istisna.tablo.tabloDurum') }}
                </th>
                <th scope="col">
                  {{ t('istisna.tablo.tabloSla') }}
                </th>
                <th scope="col">
                  {{ t('istisna.tablo.tabloSorumlu') }}
                </th>
                <th scope="col">
                  {{ t('istisna.tablo.tabloKaynak') }}
                </th>
                <th scope="col">
                  {{ t('istisna.tablo.islem') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="vaka in liste"
                :key="vaka.id"
                :data-test="`istisna-satir-${vaka.id}`"
              >
                <td class="ist-hucre-dar">
                  {{ vaka.vakaNo || '-' }}
                </td>
                <td class="ist-kisalt">
                  <div class="ist-baslik-hucre">
                    <span>{{ vaka.baslik || '-' }}</span>
                    <span
                      v-if="vaka.tekrarSayisi > 1"
                      class="ist-rozet ist-rozet--notr"
                    >{{ t('istisna.tablo.tekrarChip', { n: vaka.tekrarSayisi }) }}</span>
                  </div>
                </td>
                <td class="ist-hucre-dar">
                  {{ kategoriEtiketi(vaka.kategori, t) }}
                </td>
                <td>
                  <span
                    class="ist-rozet"
                    :class="onemSinifi(vaka.onem)"
                  >{{ onemEtiketi(vaka.onem, t) }}</span>
                </td>
                <td>
                  <span
                    class="ist-rozet"
                    :class="durumSinifi(vaka.durum)"
                  >{{ durumEtiketi(vaka.durum, t) }}</span>
                </td>
                <td>
                  <div class="ist-baslik-hucre">
                    <span
                      class="ist-sla"
                      :class="slaSinifi(vaka.slaDurumu)"
                    >{{ kalanSureMetni(vaka.sonTarih, t, { slaDurumu: vaka.slaDurumu }) }}</span>
                    <span class="ist-alt-not">{{ formatTarihSaat(vaka.sonTarih) }}</span>
                  </div>
                </td>
                <td>
                  <span v-if="vaka.sorumluKullaniciAd">{{ vaka.sorumluKullaniciAd }}</span>
                  <span v-else-if="vaka.sorumluRol">{{ t('istisna.tablo.rolKuyrugu', { rol: vaka.sorumluRol }) }}</span>
                  <span v-else>{{ t('istisna.tablo.atanmamis') }}</span>
                </td>
                <td class="ist-hucre-dar">
                  {{ kaynakEtiketi(vaka.kaynak, t) }}
                </td>
                <td>
                  <Button
                    :label="t('istisna.ac')"
                    icon="pi pi-arrow-right"
                    icon-pos="right"
                    size="small"
                    text
                    :aria-label="t('istisna.tablo.vakayiAc', { no: vaka.vakaNo || vaka.id })"
                    :data-test="`istisna-ac-${vaka.id}`"
                    @click="emit('vaka-ac', vaka)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="ist-pagination">
          <span class="ist-alt-not">
            {{ t('istisna.sayfa', { n: sayfa + 1 }) }} / {{ Math.max(1, toplamSayfa) }}
          </span>
          <div class="ist-satir-grup">
            <Button
              :label="t('istisna.onceki')"
              size="small"
              outlined
              :disabled="sayfa <= 0 || yukleniyor"
              data-test="istisna-onceki"
              @click="sayfaDegistir(-1)"
            />
            <Button
              :label="t('istisna.sonraki')"
              size="small"
              outlined
              :disabled="sayfa + 1 >= toplamSayfa || yukleniyor"
              data-test="istisna-sonraki"
              @click="sayfaDegistir(1)"
            />
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { istisnaAPI, istisnaKuraliAPI } from '../../api/index.js'
import { formatTarihSaat } from '../../utils/format.js'
import AppDatePicker from '../form/AppDatePicker.vue'
import {
  DURUMLAR,
  KAPSAM_SEKMELERI,
  KATEGORILER,
  ONEMLER,
  SIRALAMALAR,
  durumEtiketi,
  durumSinifi,
  filtreParametreleri,
  hataMesajiAl,
  kalanSureMetni,
  kategoriEtiketi,
  kaynakEtiketi,
  kullaniciEtiketi,
  onemEtiketi,
  onemSinifi,
  slaSinifi
} from './istisnaYardimci.js'

const props = defineProps({
  kullanicilar: { type: Array, default: () => [] },
  roller: { type: Array, default: () => [] }
})

const emit = defineEmits(['vaka-ac'])
const { t } = useI18n()

const bosFiltre = () => ({
  kategori: '',
  kuralKodu: '',
  onem: '',
  durum: '',
  sorumluKullaniciId: null,
  sorumluRol: '',
  kaynak: '',
  baslangic: '',
  bitis: '',
  q: ''
})

const filtre = reactive(bosFiltre())
const kapsam = ref('')
const siralama = ref('SONTARIH')
const sayfa = ref(0)
const sayfaBoyut = ref(20)
const liste = ref([])
const toplam = ref(0)
const toplamSayfa = ref(0)
const ozet = ref(null)
const kurallar = ref([])
const yukleniyor = ref(false)
const hata = ref('')

const kapsamSekmeleri = computed(() =>
  KAPSAM_SEKMELERI.map((k) => ({ id: k.id, etiket: t(`istisna.kapsam.${k.anahtar}`) }))
)

const kpiKartlari = computed(() => {
  const o = ozet.value || {}
  return [
    { id: 'acik', etiket: t('istisna.kpiAcik'), deger: o.acik, kapsam: 'acik' },
    { id: 'geciken', etiket: t('istisna.kpiGeciken'), deger: o.geciken, kapsam: 'geciken' },
    { id: 'yaklasan', etiket: t('istisna.kpiYaklasan'), deger: o.yaklasan, kapsam: 'yaklasan' },
    { id: 'kritik', etiket: t('istisna.kpiKritik'), deger: o.kritik, kapsam: '', onem: 'KRITIK' },
    { id: 'eskalasyonda', etiket: t('istisna.kpiEskalasyonda'), deger: o.eskalasyonda, kapsam: 'eskalasyonda' },
    { id: 'banaAtanan', etiket: t('istisna.kpiBanaAtanan'), deger: o.banaAtanan, kapsam: 'benim' },
    { id: 'rolumde', etiket: t('istisna.kpiRolumde'), deger: o.rolumde, kapsam: 'rolum' },
    { id: 'dogrulamaBekleyen', etiket: t('istisna.kpiDogrulamaBekleyen'), deger: o.dogrulamaBekleyen, kapsam: 'dogrulama' },
    { id: 'bugunKapanan', etiket: t('istisna.kpiBugunKapanan'), deger: o.bugunKapanan, kapsam: 'kapali' }
  ]
})

const kategoriSecenekleri = computed(() => [
  { value: '', label: t('istisna.tumu') },
  ...KATEGORILER.map((k) => ({ value: k, label: t(`istisna.kategori.${k}`) }))
])

const onemSecenekleri = computed(() => [
  { value: '', label: t('istisna.tumu') },
  ...ONEMLER.map((o) => ({ value: o, label: t(`istisna.onem.${o}`) }))
])

const durumSecenekleri = computed(() => [
  { value: '', label: t('istisna.tumu') },
  ...DURUMLAR.map((d) => ({ value: d, label: t(`istisna.durum.${d}`) }))
])

const kaynakSecenekleri = computed(() => [
  { value: '', label: t('istisna.tumu') },
  { value: 'OTOMATIK', label: t('istisna.kaynak.OTOMATIK') },
  { value: 'MANUEL', label: t('istisna.kaynak.MANUEL') }
])

const siralamaSecenekleri = computed(() =>
  SIRALAMALAR.map((s) => ({ value: s.id, label: t(`istisna.filtre.${s.anahtar}`) }))
)

const kuralSecenekleri = computed(() => [
  { value: '', label: t('istisna.tumu') },
  ...(kurallar.value || []).map((k) => ({
    value: k.kod,
    label: k.ad ? `${k.ad} (${k.kod})` : k.kod
  }))
])

const kullaniciSecenekleri = computed(() => [
  { value: null, label: t('istisna.tumu') },
  ...(props.kullanicilar || []).map((k) => ({
    value: k.id,
    label: kullaniciEtiketi(k) || String(k.id)
  }))
])

const rolSecenekleri = computed(() => [
  { value: '', label: t('istisna.tumu') },
  ...(props.roller || []).map((rol) => ({ value: rol, label: rol }))
])

const filtreAktif = computed(() => {
  if (kapsam.value || siralama.value !== 'SONTARIH') return true
  return Object.values(filtre).some((d) => d != null && String(d).trim() !== '')
})

const kpiAktif = (kart) => {
  if (kart.id === 'kritik') return filtre.onem === 'KRITIK'
  return kapsam.value === kart.kapsam && filtre.onem !== 'KRITIK'
}

const kpiTikla = (kart) => {
  kapsam.value = kart.kapsam ?? ''
  filtre.onem = kart.onem || ''
  sayfa.value = 0
  listeYukle()
}

const kapsamSec = (id) => {
  kapsam.value = id
  sayfa.value = 0
  listeYukle()
}

const ozetYukle = async () => {
  try {
    const res = await istisnaAPI.ozet({ meta: { sessiz: true } })
    ozet.value = res?.data || null
  } catch {
    ozet.value = null
  }
}

const listeYukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  try {
    const params = filtreParametreleri(
      { ...filtre, siralama: siralama.value },
      { kapsam: kapsam.value, sayfa: sayfa.value, size: sayfaBoyut.value }
    )
    const res = await istisnaAPI.liste(params)
    const veri = res?.data || {}
    liste.value = Array.isArray(veri.content) ? veri.content : []
    toplam.value = Number(veri.totalElements || 0)
    toplamSayfa.value = Number(veri.totalPages || 0)
    if (veri.number != null) sayfa.value = Number(veri.number)
  } catch (err) {
    hata.value = hataMesajiAl(err, t)
    liste.value = []
    toplam.value = 0
    toplamSayfa.value = 0
  } finally {
    yukleniyor.value = false
  }
}

const kurallariYukle = async () => {
  try {
    const res = await istisnaKuraliAPI.liste({ meta: { sessiz: true } })
    const veri = res?.data
    kurallar.value = Array.isArray(veri) ? veri : Array.isArray(veri?.content) ? veri.content : []
  } catch {
    kurallar.value = []
  }
}

const verileriYukle = async () => {
  await Promise.all([ozetYukle(), listeYukle()])
}

const uygula = () => {
  sayfa.value = 0
  listeYukle()
}

const temizle = () => {
  Object.assign(filtre, bosFiltre())
  kapsam.value = ''
  siralama.value = 'SONTARIH'
  sayfa.value = 0
  listeYukle()
}

const sayfaDegistir = (yon) => {
  const hedef = sayfa.value + yon
  if (hedef < 0) return
  if (toplamSayfa.value > 0 && hedef >= toplamSayfa.value) return
  sayfa.value = hedef
  listeYukle()
}

onMounted(() => {
  kurallariYukle()
  verileriYukle()
})

defineExpose({ yenile: verileriYukle })
</script>
