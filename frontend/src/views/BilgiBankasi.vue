<template>
  <div class="bilgi-sayfa">
    <PageHeader
      :title="t('bilgi.title')"
      :description="t('bilgi.subtitle')"
      icon="pi pi-question-circle"
    >
      <template #actions>
        <Button
          :label="t('bilgi.yeniMakale')"
          icon="pi pi-plus"
          data-test="bilgi-yeni"
          @click="yeniMakale"
        />
      </template>
    </PageHeader>

    <div class="bilgi-yerlesim">
      <!-- Sol panel: filtreler + kategoriler + makale listesi -->
      <aside class="bilgi-sol">
        <div class="bilgi-filtreler">
          <span class="bilgi-ara">
            <i
              class="pi pi-search"
              aria-hidden="true"
            />
            <InputText
              v-model="filtre.q"
              class="w-full"
              :placeholder="t('bilgi.aramaPlaceholder')"
              :aria-label="t('bilgi.aramaPlaceholder')"
              data-test="bilgi-arama"
            />
          </span>
          <label
            class="bilgi-etiket"
            for="bilgi-durum-filtre"
          >{{ t('bilgi.durumFiltre') }}</label>
          <Select
            v-model="filtre.durum"
            input-id="bilgi-durum-filtre"
            :aria-label="t('bilgi.durumFiltre')"
            :options="durumFiltreSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            data-test="bilgi-durum"
            @change="filtreDegisti"
          />
        </div>

        <nav
          class="bilgi-kategoriler"
          :aria-label="t('bilgi.kategoriler')"
        >
          <button
            type="button"
            class="kategori-dugme"
            :class="{ 'kategori-dugme--aktif': filtre.kategori === '' }"
            :aria-pressed="filtre.kategori === '' ? 'true' : 'false'"
            data-test="bilgi-kategori-tumu"
            @click="kategoriSec('')"
          >
            {{ t('bilgi.tumKategoriler') }}
          </button>
          <button
            v-for="kategori in kategoriler"
            :key="kategori"
            type="button"
            class="kategori-dugme"
            :class="{ 'kategori-dugme--aktif': filtre.kategori === kategori }"
            :aria-pressed="filtre.kategori === kategori ? 'true' : 'false'"
            :data-test="`bilgi-kategori-${kategori}`"
            @click="kategoriSec(kategori)"
          >
            {{ kategori }}
          </button>
        </nav>

        <div
          v-if="listeHata"
          class="bilgi-hata"
          role="alert"
          data-test="bilgi-liste-hata"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          />
          <span>{{ listeHata }}</span>
          <Button
            :label="t('common.tekrarDene')"
            icon="pi pi-refresh"
            size="small"
            outlined
            data-test="bilgi-liste-tekrar"
            @click="makaleleriYukle"
          />
        </div>
        <div
          v-else-if="listeYukleniyor"
          aria-hidden="true"
          data-test="bilgi-liste-iskelet"
        >
          <SkeletonLoader
            v-for="i in 3"
            :key="i"
            :count="1"
            height="70px"
          />
        </div>
        <EmptyState
          v-else-if="!makaleler.length"
          icon="pi pi-book"
          :message="t('bilgi.listeBos')"
          :sub-message="t('bilgi.listeBosAlt')"
          data-test="bilgi-liste-bos"
        />
        <template v-else>
          <ul
            class="makale-listesi"
            data-test="bilgi-makale-listesi"
          >
            <li
              v-for="makale in makaleler"
              :key="makale.id"
            >
              <button
                type="button"
                class="makale-kart"
                :class="{ 'makale-kart--secili': seciliId === makale.id }"
                :data-test="`bilgi-makale-${makale.id}`"
                @click="makaleAc(makale.id)"
              >
                <span class="makale-kart-ust">
                  <span class="makale-kart-baslik">{{ makale.baslik }}</span>
                  <Tag
                    :value="durumEtiketi(makale.durum)"
                    :severity="durumSeverity(makale.durum)"
                  />
                </span>
                <span
                  v-if="makale.ozet"
                  class="makale-kart-ozet"
                >{{ makale.ozet }}</span>
                <span class="makale-kart-alt">
                  <span v-if="makale.kategori">
                    <i
                      class="pi pi-folder"
                      aria-hidden="true"
                    />
                    {{ makale.kategori }}
                  </span>
                  <span v-if="makale.guncellemeTarihi">{{ formatTarihSaat(makale.guncellemeTarihi) }}</span>
                </span>
              </button>
            </li>
          </ul>
          <div
            v-if="toplamSayfa > 1"
            class="bilgi-sayfalama"
            data-test="bilgi-sayfalama"
          >
            <Button
              icon="pi pi-chevron-left"
              :aria-label="t('bilgi.sayfaOnceki')"
              outlined
              size="small"
              :disabled="sayfa <= 0"
              data-test="bilgi-sayfa-onceki"
              @click="sayfaDegistir(sayfa - 1)"
            />
            <span class="bilgi-sayfa-bilgi">
              {{ t('bilgi.sayfaBilgi', { sayfa: sayfa + 1, toplam: toplamSayfa }) }}
            </span>
            <Button
              icon="pi pi-chevron-right"
              :aria-label="t('bilgi.sayfaSonraki')"
              outlined
              size="small"
              :disabled="sayfa + 1 >= toplamSayfa"
              data-test="bilgi-sayfa-sonraki"
              @click="sayfaDegistir(sayfa + 1)"
            />
          </div>
        </template>
      </aside>

      <!-- Sag panel: okuyucu / editor -->
      <section class="bilgi-sag">
        <!-- Yeni / Duzenle -->
        <template v-if="mod === 'yeni' || mod === 'duzenleme'">
          <header class="makale-ust">
            <h2 class="makale-baslik">
              {{ mod === 'yeni' ? t('bilgi.formYeni') : t('bilgi.formDuzenle') }}
            </h2>
            <Button
              :label="t('bilgi.vazgec')"
              icon="pi pi-times"
              outlined
              size="small"
              data-test="bilgi-vazgec"
              @click="duzenlemeyiIptal"
            />
          </header>

          <form
            class="makale-form"
            novalidate
            data-test="bilgi-form"
            @submit.prevent="makaleKaydet"
          >
            <FormField
              :label="t('bilgi.baslik')"
              :required="true"
              :error="formHata.baslik"
            >
              <template #default="{ id, hataId, hatali }">
                <InputText
                  :id="id"
                  v-model="form.baslik"
                  class="w-full"
                  :placeholder="t('bilgi.baslikPlaceholder')"
                  :invalid="hatali"
                  :aria-invalid="hatali ? 'true' : undefined"
                  :aria-describedby="hatali ? hataId : undefined"
                  data-test="bilgi-form-baslik"
                />
              </template>
            </FormField>

            <FormField :label="t('bilgi.ozet')">
              <template #default="{ id }">
                <Textarea
                  :id="id"
                  v-model="form.ozet"
                  rows="2"
                  class="w-full"
                  :placeholder="t('bilgi.ozetPlaceholder')"
                  data-test="bilgi-form-ozet"
                />
              </template>
            </FormField>

            <div class="form-iki">
              <FormField :label="t('bilgi.kategori')">
                <template #default="{ id }">
                  <InputText
                    :id="id"
                    v-model="form.kategori"
                    class="w-full"
                    data-test="bilgi-form-kategori"
                  />
                </template>
              </FormField>
              <FormField
                :label="t('bilgi.etiketler')"
                :hint="t('bilgi.etiketIpucu')"
              >
                <template #default="{ id, ipucuId }">
                  <InputText
                    :id="id"
                    v-model="form.etiketler"
                    class="w-full"
                    :aria-describedby="ipucuId"
                    data-test="bilgi-form-etiketler"
                  />
                </template>
              </FormField>
              <FormField :label="t('bilgi.durum')">
                <template #default="{ id, etiketId }">
                  <Select
                    v-model="form.durum"
                    :input-id="id"
                    :options="durumSecenekleri"
                    option-label="label"
                    option-value="value"
                    :aria-labelledby="etiketId"
                    class="w-full"
                    data-test="bilgi-form-durum"
                  />
                </template>
              </FormField>
              <FormField :label="t('bilgi.gorunurluk')">
                <template #default="{ id, etiketId }">
                  <Select
                    v-model="form.gorunurluk"
                    :input-id="id"
                    :options="gorunurlukSecenekleri"
                    option-label="label"
                    option-value="value"
                    :aria-labelledby="etiketId"
                    class="w-full"
                    data-test="bilgi-form-gorunurluk"
                  />
                </template>
              </FormField>
            </div>

            <FormField
              :label="t('bilgi.icerik')"
              :required="true"
              :error="formHata.icerik"
            >
              <template #default="{ id, hataId, hatali }">
                <div
                  class="md-sekmeler"
                  role="tablist"
                  :aria-label="t('bilgi.icerik')"
                >
                  <button
                    id="bilgi-md-yaz"
                    type="button"
                    role="tab"
                    class="md-sekme"
                    :class="{ 'md-sekme--aktif': !onizleme }"
                    :aria-selected="!onizleme ? 'true' : 'false'"
                    aria-controls="bilgi-md-panel"
                    data-test="bilgi-sekme-icerik"
                    @click="onizleme = false"
                  >
                    {{ t('bilgi.sekmeIcerik') }}
                  </button>
                  <button
                    id="bilgi-md-onizle"
                    type="button"
                    role="tab"
                    class="md-sekme"
                    :class="{ 'md-sekme--aktif': onizleme }"
                    :aria-selected="onizleme ? 'true' : 'false'"
                    aria-controls="bilgi-md-panel"
                    data-test="bilgi-sekme-onizleme"
                    @click="onizleme = true"
                  >
                    {{ t('bilgi.sekmeOnizleme') }}
                  </button>
                </div>
                <div
                  id="bilgi-md-panel"
                  role="tabpanel"
                  :aria-labelledby="onizleme ? 'bilgi-md-onizle' : 'bilgi-md-yaz'"
                >
                  <Textarea
                    v-if="!onizleme"
                    :id="id"
                    v-model="form.icerik"
                    rows="12"
                    class="w-full md-girdi"
                    :placeholder="t('bilgi.icerikPlaceholder')"
                    :invalid="hatali"
                    :aria-invalid="hatali ? 'true' : undefined"
                    :aria-describedby="hatali ? hataId : undefined"
                    data-test="bilgi-form-icerik"
                  />
                  <!-- eslint-disable vue/no-v-html -->
                  <div
                    v-else-if="form.icerik.trim()"
                    class="md-govde md-onizleme"
                    data-test="bilgi-onizleme"
                    v-html="onizlemeHtml"
                  />
                  <!-- eslint-enable vue/no-v-html -->
                  <p
                    v-else
                    class="md-bos"
                    data-test="bilgi-onizleme-bos"
                  >
                    {{ t('bilgi.onizlemeBos') }}
                  </p>
                </div>
              </template>
            </FormField>

            <FormField
              v-if="mod === 'duzenleme'"
              :label="t('bilgi.degisiklikNotu')"
            >
              <template #default="{ id }">
                <InputText
                  :id="id"
                  v-model="form.degisiklikNotu"
                  class="w-full"
                  :placeholder="t('bilgi.degisiklikNotuPlaceholder')"
                  data-test="bilgi-form-not"
                />
              </template>
            </FormField>

            <p
              v-if="formGenelHata"
              class="bilgi-alan-hata"
              role="alert"
              data-test="bilgi-form-hata"
            >
              {{ formGenelHata }}
            </p>

            <div class="makale-aksiyonlar">
              <Button
                type="submit"
                :label="t('bilgi.kaydet')"
                icon="pi pi-check"
                :loading="kaydediliyor"
                data-test="bilgi-form-kaydet"
              />
              <Button
                v-if="mod === 'duzenleme'"
                type="button"
                :label="t('bilgi.arsivle')"
                icon="pi pi-box"
                severity="danger"
                outlined
                :loading="arsivleniyor"
                data-test="bilgi-form-arsivle"
                @click="makaleArsivle"
              />
            </div>
          </form>
        </template>

        <!-- Okuma -->
        <template v-else-if="mod === 'okuma'">
          <div
            v-if="detayYukleniyor"
            class="bilgi-durum"
            role="status"
            aria-live="polite"
            data-test="bilgi-detay-yukleniyor"
          >
            <i
              class="pi pi-spin pi-spinner"
              aria-hidden="true"
            />
            <span>{{ t('bilgi.detayYukleniyor') }}</span>
          </div>
          <div
            v-else-if="detayHata"
            class="bilgi-hata"
            role="alert"
            data-test="bilgi-detay-hata"
          >
            <i
              class="pi pi-exclamation-triangle"
              aria-hidden="true"
            />
            <span>{{ detayHata }}</span>
            <Button
              :label="t('common.tekrarDene')"
              icon="pi pi-refresh"
              size="small"
              outlined
              @click="seciliMakaleyiYenile"
            />
          </div>
          <article
            v-else-if="detay"
            class="makale-oku"
            data-test="bilgi-makale-oku"
          >
            <header class="makale-ust">
              <div class="makale-ust-bilgi">
                <h2
                  class="makale-baslik"
                  data-test="bilgi-oku-baslik"
                >
                  {{ detay.baslik }}
                </h2>
                <div class="makale-etiketler">
                  <Tag
                    :value="durumEtiketi(detay.durum)"
                    :severity="durumSeverity(detay.durum)"
                  />
                  <Tag
                    v-if="detay.kategori"
                    :value="detay.kategori"
                    severity="secondary"
                  />
                  <Tag
                    v-if="detay.gorunurluk"
                    :value="gorunurlukEtiketi(detay.gorunurluk)"
                    severity="secondary"
                  />
                  <span
                    v-for="etiket in detayEtiketleri"
                    :key="etiket"
                    class="makale-etiket"
                  >{{ etiket }}</span>
                </div>
              </div>
              <div class="makale-aksiyonlar">
                <Button
                  :label="t('bilgi.duzenle')"
                  icon="pi pi-pencil"
                  size="small"
                  data-test="bilgi-duzenle"
                  @click="duzenlemeyeGec"
                />
                <Button
                  :label="t('bilgi.arsivle')"
                  icon="pi pi-box"
                  severity="danger"
                  outlined
                  size="small"
                  :loading="arsivleniyor"
                  data-test="bilgi-arsivle"
                  @click="makaleArsivle"
                />
              </div>
            </header>

            <p
              v-if="detay.ozet"
              class="makale-ozet"
            >
              {{ detay.ozet }}
            </p>

            <dl class="makale-meta">
              <div v-if="detay.guncelleyenAd || detay.olusturanAd">
                <dt>{{ t('bilgi.guncelleyen') }}</dt>
                <dd>{{ detay.guncelleyenAd || detay.olusturanAd }}</dd>
              </div>
              <div v-if="detay.guncellemeTarihi">
                <dt>{{ t('bilgi.guncelleme') }}</dt>
                <dd>{{ formatTarihSaat(detay.guncellemeTarihi) }}</dd>
              </div>
              <div v-if="detay.yayinTarihi">
                <dt>{{ t('bilgi.yayinTarihi') }}</dt>
                <dd>{{ formatTarihSaat(detay.yayinTarihi) }}</dd>
              </div>
              <div>
                <dt>{{ t('bilgi.goruntulenme') }}</dt>
                <dd data-test="bilgi-goruntulenme">
                  {{ detay.goruntulenme ?? 0 }}
                </dd>
              </div>
            </dl>

            <!-- eslint-disable vue/no-v-html -->
            <div
              class="md-govde"
              data-test="bilgi-icerik"
              v-html="detayHtml"
            />
            <!-- eslint-enable vue/no-v-html -->

            <section class="revizyonlar">
              <h3 class="bilgi-alt-baslik">
                {{ t('bilgi.revizyonlar') }}
              </h3>
              <p
                v-if="!revizyonlar.length"
                class="bilgi-bos-metin"
                data-test="bilgi-revizyon-bos"
              >
                {{ t('bilgi.revizyonYok') }}
              </p>
              <ol
                v-else
                class="revizyon-listesi"
                data-test="bilgi-revizyonlar"
              >
                <li
                  v-for="revizyon in revizyonlar"
                  :key="revizyon.id"
                  class="revizyon-satir"
                >
                  <span class="revizyon-surum">
                    {{ t('bilgi.revizyonSurum', { surum: revizyon.surumNo }) }}
                  </span>
                  <span class="revizyon-baslik">{{ revizyon.baslik }}</span>
                  <span
                    v-if="revizyon.degisiklikNotu"
                    class="revizyon-not"
                  >{{ revizyon.degisiklikNotu }}</span>
                  <span class="revizyon-meta">
                    {{ revizyon.olusturanAd }} · {{ formatTarihSaat(revizyon.olusturmaTarihi) }}
                  </span>
                </li>
              </ol>
            </section>
          </article>
        </template>

        <!-- Bos durum -->
        <div
          v-else
          class="bilgi-sec-bos"
          data-test="bilgi-sec-bos"
        >
          <i
            class="pi pi-book"
            aria-hidden="true"
          />
          <p>{{ t('bilgi.secimBaslik') }}</p>
          <p class="bilgi-sec-alt">
            {{ t('bilgi.secimAlt') }}
          </p>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import FormField from '../components/FormField.vue'
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import InputText from 'primevue/inputtext'
import Textarea from 'primevue/textarea'
import Select from 'primevue/select'
import { bilgiAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatTarihSaat } from '../utils/format.js'
import { markdownGuvenli } from '../utils/markdown.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const DURUMLAR = ['TASLAK', 'YAYINDA', 'ARSIV']
const GORUNURLUKLER = ['SIRKET', 'HERKESE_ACIK']

const hataMetni = (hata, varsayilan) =>
  hata?.response?.data?.message || hata?.response?.data?.error || varsayilan

const etiketListesi = (deger) => {
  if (Array.isArray(deger)) return deger.map((x) => String(x).trim()).filter(Boolean)
  return String(deger || '')
    .split(',')
    .map((x) => x.trim())
    .filter(Boolean)
}

const durumEtiketi = (durum) =>
  ({
    TASLAK: t('bilgi.durumTASLAK'),
    YAYINDA: t('bilgi.durumYAYINDA'),
    ARSIV: t('bilgi.durumARSIV')
  })[durum] || durum || '-'

const durumSeverity = (durum) =>
  ({ TASLAK: 'secondary', YAYINDA: 'success', ARSIV: 'contrast' })[durum] || 'secondary'

const gorunurlukEtiketi = (deger) =>
  ({
    SIRKET: t('bilgi.gorunurlukSIRKET'),
    HERKESE_ACIK: t('bilgi.gorunurlukHERKESE_ACIK')
  })[deger] || deger || '-'

const durumSecenekleri = computed(() =>
  DURUMLAR.map((d) => ({ value: d, label: durumEtiketi(d) }))
)

const gorunurlukSecenekleri = computed(() =>
  GORUNURLUKLER.map((g) => ({ value: g, label: gorunurlukEtiketi(g) }))
)

const durumFiltreSecenekleri = computed(() => [
  { value: '', label: t('bilgi.tumDurumler') },
  ...durumSecenekleri.value
])

/* ------------------------- Liste ------------------------- */
const filtre = reactive({ q: '', durum: '', kategori: '' })
const sayfa = ref(0)
const toplamSayfa = ref(0)
const makaleler = ref([])
const listeYukleniyor = ref(false)
const listeHata = ref('')
const kategoriler = ref(['Genel'])
let aramaZamanlayici = null

const kategoriEkle = (liste) => {
  const set = new Set(kategoriler.value)
  for (const m of liste) {
    const k = String(m?.kategori || '').trim()
    if (k) set.add(k)
  }
  kategoriler.value = [...set].sort((a, b) => a.localeCompare(b, 'tr'))
}

const makaleleriYukle = async () => {
  listeYukleniyor.value = true
  listeHata.value = ''
  try {
    const params = { sayfa: sayfa.value, boyut: 20 }
    if (filtre.q?.trim()) params.q = filtre.q.trim()
    if (filtre.durum) params.durum = filtre.durum
    if (filtre.kategori) params.kategori = filtre.kategori
    const res = await bilgiAPI.makaleler(params)
    const veri = res?.data || {}
    makaleler.value = Array.isArray(veri.content) ? veri.content : []
    toplamSayfa.value = Number(veri.totalPages) || 0
    kategoriEkle(makaleler.value)
  } catch (e) {
    listeHata.value = hataMetni(e, t('bilgi.listeHata'))
    makaleler.value = []
    toplamSayfa.value = 0
  } finally {
    listeYukleniyor.value = false
  }
}

const filtreDegisti = () => {
  sayfa.value = 0
  makaleleriYukle()
}

const kategoriSec = (kategori) => {
  if (filtre.kategori === kategori) return
  filtre.kategori = kategori
  sayfa.value = 0
  makaleleriYukle()
}

const sayfaDegistir = (yeni) => {
  if (yeni < 0 || (toplamSayfa.value && yeni >= toplamSayfa.value)) return
  sayfa.value = yeni
  makaleleriYukle()
}

watch(
  () => filtre.q,
  () => {
    if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
    aramaZamanlayici = setTimeout(() => {
      sayfa.value = 0
      makaleleriYukle()
    }, 350)
  }
)

/* ------------------------- Detay / Okuyucu ------------------------- */
const mod = ref('bos')
const seciliId = ref(null)
const detay = ref(null)
const detayYukleniyor = ref(false)
const detayHata = ref('')
const arsivleniyor = ref(false)

const detayEtiketleri = computed(() => etiketListesi(detay.value?.etiketler))
const revizyonlar = computed(() =>
  Array.isArray(detay.value?.revizyonlar) ? detay.value.revizyonlar : []
)
const detayHtml = computed(() => markdownGuvenli(detay.value?.icerik || ''))

const makaleAc = async (id) => {
  seciliId.value = id
  mod.value = 'okuma'
  detayYukleniyor.value = true
  detayHata.value = ''
  detay.value = null
  try {
    const res = await bilgiAPI.makale(id)
    detay.value = res?.data || null
  } catch (e) {
    detayHata.value = hataMetni(e, t('bilgi.detayHata'))
  } finally {
    detayYukleniyor.value = false
  }
}

const seciliMakaleyiYenile = () => {
  if (seciliId.value != null) makaleAc(seciliId.value)
}

/* ------------------------- Form ------------------------- */
const form = reactive({
  id: null,
  baslik: '',
  ozet: '',
  icerik: '',
  kategori: '',
  etiketler: '',
  durum: 'TASLAK',
  gorunurluk: 'SIRKET',
  degisiklikNotu: ''
})
const formHata = reactive({ baslik: '', icerik: '' })
const formGenelHata = ref('')
const kaydediliyor = ref(false)
const onizleme = ref(false)

const onizlemeHtml = computed(() => markdownGuvenli(form.icerik))

const formuDoldur = (kaynak = {}) => {
  form.id = kaynak.id ?? null
  form.baslik = kaynak.baslik || ''
  form.ozet = kaynak.ozet || ''
  form.icerik = kaynak.icerik || ''
  form.kategori = kaynak.kategori || ''
  form.etiketler = etiketListesi(kaynak.etiketler).join(', ')
  form.durum = kaynak.durum || 'TASLAK'
  form.gorunurluk = kaynak.gorunurluk || 'SIRKET'
  form.degisiklikNotu = ''
  formHata.baslik = ''
  formHata.icerik = ''
  formGenelHata.value = ''
  onizleme.value = false
}

const yeniMakale = () => {
  seciliId.value = null
  detay.value = null
  formuDoldur({
    kategori: filtre.kategori && filtre.kategori !== 'Genel' ? filtre.kategori : '',
    durum: 'TASLAK',
    gorunurluk: 'SIRKET'
  })
  mod.value = 'yeni'
}

const duzenlemeyeGec = () => {
  if (!detay.value) return
  formuDoldur(detay.value)
  mod.value = 'duzenleme'
}

const duzenlemeyiIptal = () => {
  formGenelHata.value = ''
  formHata.baslik = ''
  formHata.icerik = ''
  if (mod.value === 'duzenleme' && detay.value) mod.value = 'okuma'
  else {
    mod.value = detay.value ? 'okuma' : 'bos'
    seciliId.value = detay.value?.id ?? null
  }
}

const makaleKaydet = async () => {
  if (kaydediliyor.value) return
  formHata.baslik = form.baslik.trim() ? '' : t('bilgi.baslikZorunlu')
  formHata.icerik = form.icerik.trim() ? '' : t('bilgi.icerikZorunlu')
  formGenelHata.value = ''
  if (formHata.baslik || formHata.icerik) return

  const govde = {
    baslik: form.baslik.trim(),
    ozet: form.ozet.trim() || null,
    icerik: form.icerik,
    kategori: form.kategori.trim() || null,
    etiketler: etiketListesi(form.etiketler),
    durum: form.durum,
    gorunurluk: form.gorunurluk
  }

  kaydediliyor.value = true
  try {
    let res
    if (mod.value === 'duzenleme' && form.id != null) {
      res = await bilgiAPI.makaleGuncelle(form.id, {
        ...govde,
        degisiklikNotu: form.degisiklikNotu.trim() || null
      })
      toastBildirim.basarili(t('bilgi.kaydedildi'))
    } else {
      res = await bilgiAPI.makaleOlustur(govde)
      toastBildirim.basarili(t('bilgi.olusturuldu'))
    }
    const veri = res?.data
    if (veri) {
      detay.value = veri
      seciliId.value = veri.id ?? form.id
    }
    mod.value = 'okuma'
    makaleleriYukle()
  } catch (e) {
    formGenelHata.value = hataMetni(e, t('bilgi.islemHatasi'))
  } finally {
    kaydediliyor.value = false
  }
}

const makaleArsivle = async () => {
  const id = detay.value?.id ?? form.id
  if (id == null || arsivleniyor.value) return
  arsivleniyor.value = true
  try {
    await bilgiAPI.makaleSil(id)
    toastBildirim.basarili(t('bilgi.arsivlendi'))
    detay.value = null
    seciliId.value = null
    mod.value = 'bos'
    makaleleriYukle()
  } catch (e) {
    const mesaj = hataMetni(e, t('bilgi.islemHatasi'))
    if (mod.value === 'duzenleme' || mod.value === 'yeni') formGenelHata.value = mesaj
    else toastBildirim.hata(mesaj)
  } finally {
    arsivleniyor.value = false
  }
}

onMounted(() => {
  makaleleriYukle()
})

onUnmounted(() => {
  if (aramaZamanlayici) clearTimeout(aramaZamanlayici)
})
</script>

<style scoped>
.bilgi-sayfa {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-width: 0;
}
.bilgi-yerlesim {
  display: grid;
  grid-template-columns: minmax(260px, 360px) minmax(0, 1fr);
  gap: var(--space-4);
  align-items: start;
  min-width: 0;
}
.bilgi-sol {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
}
.bilgi-filtreler {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.bilgi-ara {
  position: relative;
  display: flex;
  align-items: center;
  margin-bottom: var(--space-2);
}
.bilgi-ara > i {
  position: absolute;
  left: var(--space-3);
  color: var(--text-muted);
  pointer-events: none;
}
.bilgi-ara :deep(input) {
  padding-left: calc(var(--space-6) + var(--space-1));
}
.bilgi-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  margin-top: var(--space-2);
}
.bilgi-kategoriler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-1);
  padding: var(--space-2) 0;
  border-top: 1px solid var(--border);
  border-bottom: 1px solid var(--border);
}
.kategori-dugme {
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-medium);
  cursor: pointer;
  transition:
    background-color var(--dur-fast) ease,
    color var(--dur-fast) ease,
    border-color var(--dur-fast) ease;
}
.kategori-dugme:hover {
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.kategori-dugme--aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
}
.kategori-dugme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.bilgi-hata {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding: var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
.bilgi-hata span {
  flex: 1 1 160px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.makale-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.makale-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  width: 100%;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  text-align: left;
  cursor: pointer;
  min-width: 0;
  transition:
    border-color var(--dur-fast) ease,
    background-color var(--dur-fast) ease;
}
.makale-kart:hover {
  border-color: var(--accent-border);
  background: var(--bg-secondary);
}
.makale-kart--secili {
  border-color: var(--accent);
  background: var(--accent-soft);
}
.makale-kart:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.makale-kart-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-2);
}
.makale-kart-baslik {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  line-height: 1.35;
  overflow-wrap: anywhere;
}
.makale-kart-ozet {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.makale-kart-alt {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-2xs);
  color: var(--text-muted);
}
.makale-kart-alt span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.bilgi-sayfalama {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
}
.bilgi-sayfa-bilgi {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.bilgi-sag {
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-card);
  min-width: 0;
  min-height: 320px;
}
.bilgi-durum {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  padding: var(--space-6);
  color: var(--text-secondary);
  font-size: var(--font-md);
}
.makale-ust {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin-bottom: var(--space-4);
}
.makale-ust-bilgi {
  flex: 1 1 240px;
  min-width: 0;
}
.makale-baslik {
  margin: 0;
  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.02em;
  line-height: 1.25;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.makale-etiketler {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  margin-top: var(--space-2);
}
.makale-etiket {
  display: inline-flex;
  padding: 1px var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-2xs);
  font-weight: var(--weight-medium);
}
.makale-aksiyonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.makale-ozet {
  margin: 0 0 var(--space-4);
  padding: var(--space-3) var(--space-4);
  border-left: 3px solid var(--accent-border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.55;
}
.makale-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  margin: 0 0 var(--space-4);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--border);
}
.makale-meta dt {
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.03em;
}
.makale-meta dd {
  margin: 2px 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.md-govde {
  font-size: var(--font-md);
  line-height: 1.65;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.md-govde :deep(h1),
.md-govde :deep(h2),
.md-govde :deep(h3),
.md-govde :deep(h4) {
  margin: var(--space-4) 0 var(--space-2);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.01em;
  line-height: 1.3;
}
.md-govde :deep(h1) {
  font-size: var(--font-2xl);
}
.md-govde :deep(h2) {
  font-size: var(--font-xl);
}
.md-govde :deep(h3) {
  font-size: var(--font-lg);
}
.md-govde :deep(p) {
  margin: 0 0 var(--space-3);
}
.md-govde :deep(ul),
.md-govde :deep(ol) {
  margin: 0 0 var(--space-3);
  padding-left: var(--space-6);
}
.md-govde :deep(li) {
  margin-bottom: var(--space-1);
}
.md-govde :deep(a) {
  color: var(--accent-text);
  text-decoration: underline;
}
.md-govde :deep(code) {
  padding: 1px var(--space-1);
  border-radius: var(--radius-xs);
  background: var(--bg-muted);
  font-size: var(--font-sm);
}
.md-govde :deep(pre) {
  margin: 0 0 var(--space-3);
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  overflow-x: auto;
}
.md-govde :deep(pre code) {
  padding: 0;
  background: transparent;
}
.md-govde :deep(blockquote) {
  margin: 0 0 var(--space-3);
  padding: var(--space-2) var(--space-3);
  border-left: 3px solid var(--border-strong);
  color: var(--text-secondary);
}
.md-govde :deep(hr) {
  border: 0;
  border-top: 1px solid var(--border);
  margin: var(--space-4) 0;
}
.revizyonlar {
  margin-top: var(--space-6);
  padding-top: var(--space-4);
  border-top: 1px solid var(--border);
}
.bilgi-alt-baslik {
  margin: 0 0 var(--space-2);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.bilgi-bos-metin {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.revizyon-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.revizyon-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.revizyon-surum {
  font-weight: var(--weight-bold);
  color: var(--accent-text);
}
.revizyon-baslik {
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.revizyon-not {
  color: var(--text-secondary);
}
.revizyon-meta {
  margin-left: auto;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.makale-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.form-iki {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: var(--space-4);
}
.md-sekmeler {
  display: inline-flex;
  gap: var(--space-1);
  margin-bottom: var(--space-2);
  padding: 2px;
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.md-sekme {
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-3);
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  cursor: pointer;
}
.md-sekme--aktif {
  background: var(--bg-card);
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
}
.md-sekme:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.md-girdi {
  font-family: var(--font-mono, monospace);
  line-height: 1.55;
}
.md-onizleme {
  min-height: 180px;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.md-bos {
  margin: 0;
  padding: var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  text-align: center;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.bilgi-alan-hata {
  margin: 0 0 var(--space-3);
  font-size: var(--font-xs);
  color: var(--danger-text);
}
.bilgi-sec-bos {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  min-height: 280px;
  padding: var(--space-6);
  text-align: center;
  color: var(--text-muted);
}
.bilgi-sec-bos i {
  font-size: var(--font-40);
  color: var(--text-muted);
}
.bilgi-sec-bos p {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.bilgi-sec-alt {
  font-size: var(--font-xs) !important;
  color: var(--text-muted) !important;
}
@media (max-width: 900px) {
  .bilgi-yerlesim {
    grid-template-columns: minmax(0, 1fr);
  }
  .bilgi-sag {
    padding: var(--space-4);
  }
}
@media (max-width: 640px) {
  .form-iki {
    grid-template-columns: minmax(0, 1fr);
  }
  .bilgi-sag {
    padding: var(--space-3);
  }
  .revizyon-meta {
    margin-left: 0;
  }
}
@media (prefers-reduced-motion: reduce) {
  .kategori-dugme,
  .makale-kart {
    transition: none;
  }
}
</style>
