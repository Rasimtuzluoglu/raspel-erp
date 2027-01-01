<template>
  <AppDialog
    :visible="visible"
    :header="t('cariKart.baslik')"
    modal
    size="xl"
    @update:visible="emit('update:visible', $event)"
  >
    <div
      v-if="yukleniyor"
      class="kart-yukleniyor"
    >
      <i class="pi pi-spin pi-spinner" /> {{ t('cariKart.yukleniyor') }}
    </div>

    <div v-else-if="kart">
      <div class="kart-kimlik-kart">
        <div class="kart-kimlik-sol">
          <img
            v-if="avatarUrl"
            :src="avatarUrl"
            class="kart-avatar"
            alt=""
          >
          <span
            v-else
            class="kart-avatar-yok"
            aria-hidden="true"
          >{{ basHarfler(kart.cariAd) }}</span>
          <div class="kart-kimlik-metin">
            <div class="kart-ad-satir">
              <h3>{{ kart.cariAd }}</h3>
              <Tag
                v-if="kart.tur"
                :severity="turSeverity(kart.tur)"
                :value="kart.tur"
              />
              <Tag
                v-if="kart.aktif === false"
                severity="secondary"
                :value="t('common.passive')"
              />
            </div>
            <div class="kart-meta">
              <span v-if="kart.telefon"><i class="pi pi-phone" /> {{ kart.telefon }}</span>
              <span v-if="kart.email"><i class="pi pi-envelope" /> {{ kart.email }}</span>
              <span v-if="kart.temsilciAd"><i class="pi pi-user" /> {{ kart.temsilciAd }}</span>
            </div>
          </div>
        </div>
      </div>

      <div class="kart-islemler">
        <Button
          v-if="aksiyonYonu === 'tahsil'"
          :label="t('cariHesaplar.tahsilatAl')"
          icon="pi pi-money-bill"
          class="p-button-sm"
          data-test="cari-360-tahsilat"
          @click="emit('tahsilat', props.cari)"
        />
        <Button
          v-else
          :label="t('cariHesaplar.odemeYap')"
          icon="pi pi-wallet"
          class="p-button-sm"
          data-test="cari-360-odeme"
          @click="emit('odeme', props.cari)"
        />
        <Button
          :label="t('cariHesaplar.yeniFatura')"
          icon="pi pi-file-plus"
          class="p-button-sm p-button-outlined"
          data-test="cari-360-fatura"
          @click="emit('fatura', props.cari)"
        />
        <Button
          :label="t('cariHesaplar.ekstreYazdir')"
          icon="pi pi-print"
          class="p-button-sm p-button-outlined"
          @click="emit('ekstre')"
        />
        <Button
          :label="t('cariHesaplar.adresler')"
          icon="pi pi-map-marker"
          class="p-button-sm p-button-outlined"
          @click="emit('adresler')"
        />
      </div>

      <div class="kart-kpi">
        <div class="kpi-hucre">
          <span>{{ t('cariKart.krediLimiti') }}</span>
          <strong class="gizli-veri">{{ formatCurrency(kart.kredi?.krediLimiti) }}</strong>
        </div>
        <div class="kpi-hucre">
          <span>{{ t('cariKart.bakiye') }}</span>
          <strong
            class="gizli-veri"
            :class="bakiyeSinifi(kart.kredi?.bakiye)"
            :title="cariBakiyeEtiketi(kart.kredi?.bakiye, t)"
            :aria-label="cariBakiyeEtiketi(kart.kredi?.bakiye, t)"
          >{{ formatCariBakiye(kart.kredi?.bakiye) }}</strong>
        </div>
        <div class="kpi-hucre">
          <span>{{ t('cariKart.kullanilabilirKredi') }}</span>
          <strong
            class="gizli-veri"
            :class="{ 'limit-asimi': kart.kredi?.limitAsimi }"
          >{{ formatCurrency(kart.kredi?.kullanilabilirKredi) }}</strong>
        </div>
        <div class="kpi-hucre">
          <span>{{ t('cariKart.riskOrani') }}</span>
          <strong class="gizli-veri">{{ kart.kredi?.riskOrani != null ? kart.kredi.riskOrani + '%' : '-' }}</strong>
        </div>
        <div class="kpi-hucre">
          <span>{{ t('cariKart.sonFatura') }}</span>
          <strong>{{ sonFaturaTarihi }}</strong>
        </div>
        <Tag
          v-if="kart.kredi?.limitAsimi"
          severity="danger"
          :value="t('cariKart.limitAsimi')"
          class="kart-limit-tag"
        />
      </div>

      <TabView
        v-model:active-index="aktifSekme"
        class="kart-sekmeler"
        scrollable
      >
        <TabPanel :header="t('cariKart.ozet')">
          <div class="kart-ozet">
            <section class="kart-ozet-kutu">
              <h4>{{ t('cariKart.finansalOzet') }}</h4>
              <div class="kart-ozet-statlar">
                <div
                  v-for="s in ozetKutulari"
                  :key="s.etiket"
                  class="kart-stat"
                >
                  <span>{{ s.etiket }}</span>
                  <strong :class="{ negatif: s.negatif }">{{ s.deger }}</strong>
                </div>
              </div>
            </section>

            <section class="kart-ozet-kutu">
              <h4>{{ t('cariKart.sonHareketler') }}</h4>
              <ul
                v-if="(kart.sonHareketler || []).length > 0"
                class="kart-mini-liste"
              >
                <li
                  v-for="h in kart.sonHareketler"
                  :key="h.id"
                >
                  <span class="kart-mini-tarih">{{ formatDate(h.tarih) }}</span>
                  <span class="kart-mini-metin">{{ hareketTuruEtiketi(h.tur) }} · {{ h.aciklama || '-' }}</span>
                  <strong :class="cariAlacakYonlu(h.tur) ? 'pozitif' : 'negatif'">
                    {{ cariTutarIsareti(h.tur) }}{{ formatCurrency(h.tutar) }}
                  </strong>
                </li>
              </ul>
              <p
                v-else
                class="kart-bos"
              >
                {{ t('cariKart.kayitYok') }}
              </p>
            </section>

            <section class="kart-ozet-kutu">
              <h4>{{ t('cariKart.sonFaturalar') }}</h4>
              <ul
                v-if="(kart.sonFaturalar || []).length > 0"
                class="kart-mini-liste"
              >
                <li
                  v-for="f in kart.sonFaturalar"
                  :key="f.id"
                >
                  <span class="kart-mini-tarih">{{ formatDate(f.tarih) }}</span>
                  <span class="kart-mini-metin">{{ f.faturaNumarasi }} · {{ f.durum }}</span>
                  <strong>{{ formatCurrency(f.genelToplam) }}</strong>
                </li>
              </ul>
              <p
                v-else
                class="kart-bos"
              >
                {{ t('cariKart.kayitYok') }}
              </p>
            </section>

            <section class="kart-ozet-kutu">
              <h4>{{ t('cariKart.notlar') }}</h4>
              <ul
                v-if="(kart.notlar || []).length > 0"
                class="kart-mini-liste"
              >
                <li
                  v-for="n in kart.notlar.slice(0, 4)"
                  :key="n.id"
                >
                  <span class="kart-mini-tarih">{{ formatDate(n.olusturmaTarihi) }}</span>
                  <span class="kart-mini-metin">{{ n.baslik || n.icerik }}</span>
                </li>
              </ul>
              <p
                v-else-if="kart.notSayisi > 0"
                class="kart-bos"
              >
                {{ t('cariKart.notlarSekmesinde', { n: kart.notSayisi }) }}
                <button
                  type="button"
                  class="kart-mini-link"
                  @click="aktifSekme = 6"
                >
                  {{ t('cariKart.notlariGor') }}
                </button>
              </p>
              <p
                v-else
                class="kart-bos"
              >
                {{ t('cariKart.kayitYok') }}
              </p>
            </section>
          </div>
        </TabPanel>

        <TabPanel :header="t('cariKart.sonHareketler')">
          <p class="kart-liste-notu">
            {{ t('cariKart.sonKayitNotu') }}
          </p>
          <AppDataTable
            :value="kart.sonHareketler"
            :paginator="false"
            :empty-message="t('cariKart.kayitYok')"
          >
            <Column
              field="tarih"
              :header="t('cariKart.tarih')"
            >
              <template #body="{ data }">
                {{ formatDate(data.tarih) }}
              </template>
            </Column>
            <Column
              field="tur"
              :header="t('cariKart.hareketTuru')"
            >
              <template #body="{ data }">
                <span :class="['badge', cariRozetSinifi(data.tur)]">
                  {{ hareketTuruEtiketi(data.tur) }}
                </span>
              </template>
            </Column>
            <Column
              field="tutar"
              :header="t('cariKart.tutar')"
            >
              <template #body="{ data }">
                <span :class="cariTutarSinifi(data.tur)">
                  {{ cariTutarIsareti(data.tur) }}{{ formatCurrency(data.tutar) }}
                </span>
              </template>
            </Column>
            <Column
              field="aciklama"
              :header="t('cariKart.aciklama')"
            />
          </AppDataTable>
        </TabPanel>

        <TabPanel :header="t('cariKart.sonFaturalar')">
          <p class="kart-liste-notu">
            {{ t('cariKart.sonKayitNotu') }}
          </p>
          <AppDataTable
            :value="kart.sonFaturalar"
            :paginator="false"
            :empty-message="t('cariKart.kayitYok')"
          >
            <Column
              field="faturaNumarasi"
              :header="t('cariKart.faturaNo')"
            />
            <Column
              field="tarih"
              :header="t('cariKart.tarih')"
            >
              <template #body="{ data }">
                {{ formatDate(data.tarih) }}
              </template>
            </Column>
            <Column
              field="durum"
              :header="t('cariKart.durum')"
            />
            <Column
              field="genelToplam"
              :header="t('cariKart.tutar')"
            >
              <template #body="{ data }">
                {{ formatCurrency(data.genelToplam) }}
              </template>
            </Column>
            <Column
              field="kalanTutar"
              :header="t('cariKart.kalan')"
            >
              <template #body="{ data }">
                {{ formatCurrency(data.kalanTutar) }}
              </template>
            </Column>
          </AppDataTable>
        </TabPanel>

        <TabPanel :header="t('cariKart.sonSiparisler')">
          <p class="kart-liste-notu">
            {{ t('cariKart.sonKayitNotu') }}
          </p>
          <AppDataTable
            :value="kart.sonSiparisler"
            :paginator="false"
            :empty-message="t('cariKart.kayitYok')"
          >
            <Column
              field="siparisNo"
              :header="t('cariKart.siparisNo')"
            />
            <Column
              field="tarih"
              :header="t('cariKart.tarih')"
            >
              <template #body="{ data }">
                {{ formatDate(data.tarih) }}
              </template>
            </Column>
            <Column
              field="durum"
              :header="t('cariKart.durum')"
            />
            <Column
              field="genelToplam"
              :header="t('cariKart.tutar')"
            >
              <template #body="{ data }">
                {{ formatCurrency(data.genelToplam) }}
              </template>
            </Column>
          </AppDataTable>
        </TabPanel>

        <TabPanel :header="t('cariKart.sonIadeler')">
          <p class="kart-liste-notu">
            {{ t('cariKart.sonKayitNotu') }}
          </p>
          <AppDataTable
            :value="kart.sonIadeler"
            :paginator="false"
            :empty-message="t('cariKart.kayitYok')"
          >
            <Column
              field="tarih"
              :header="t('cariKart.tarih')"
            >
              <template #body="{ data }">
                {{ formatDate(data.tarih) }}
              </template>
            </Column>
            <Column
              field="tur"
              :header="t('cariKart.tur')"
            />
            <Column
              field="durum"
              :header="t('cariKart.durum')"
            />
            <Column
              field="tutar"
              :header="t('cariKart.tutar')"
            >
              <template #body="{ data }">
                {{ formatCurrency(data.tutar) }}
              </template>
            </Column>
          </AppDataTable>
        </TabPanel>

        <TabPanel :header="`${t('cariKart.firsatlar')} (${kart.firsatSayisi ?? 0})`">
          <AppDataTable
            :value="sayfalar.firsatlar.icerik"
            :loading="sayfalar.firsatlar.yukleniyor"
            :lazy="true"
            :total-records="sayfalar.firsatlar.toplam"
            :rows="sayfalar.firsatlar.boyut"
            :paginator="true"
            :empty-message="t('cariKart.kayitYok')"
            @page="(e) => sayfaDegisti('firsatlar', e)"
          >
            <Column
              field="ad"
              :header="t('cariKart.firsatAd')"
            />
            <Column
              field="durum"
              :header="t('cariKart.durum')"
            />
            <Column
              field="kaynak"
              :header="t('cariKart.kaynak')"
            />
            <Column
              field="deger"
              :header="t('cariKart.degerBaslik')"
            >
              <template #body="{ data }">
                {{ formatCurrency(data.deger) }}
              </template>
            </Column>
            <Column
              field="tahminiKapanis"
              :header="t('cariKart.tahminiKapanis')"
            >
              <template #body="{ data }">
                {{ formatDate(data.tahminiKapanis) }}
              </template>
            </Column>
          </AppDataTable>
        </TabPanel>

        <TabPanel :header="`${t('cariKart.notlar')} (${kart.notSayisi ?? 0})`">
          <AppDataTable
            :value="sayfalar.notlar.icerik"
            :loading="sayfalar.notlar.yukleniyor"
            :lazy="true"
            :total-records="sayfalar.notlar.toplam"
            :rows="sayfalar.notlar.boyut"
            :paginator="true"
            :empty-message="t('cariKart.kayitYok')"
            @page="(e) => sayfaDegisti('notlar', e)"
          >
            <Column
              field="baslik"
              :header="t('cariKart.notBaslik')"
            />
            <Column
              field="icerik"
              :header="t('cariKart.icerik')"
            />
            <Column
              field="olusturmaTarihi"
              :header="t('cariKart.tarih')"
            >
              <template #body="{ data }">
                {{ formatDateTime(data.olusturmaTarihi) }}
              </template>
            </Column>
          </AppDataTable>
        </TabPanel>

        <TabPanel :header="`${t('cariKart.ozelFiyatlar')} (${kart.ozelFiyatSayisi ?? 0})`">
          <AppDataTable
            :value="sayfalar.ozelFiyatlar.icerik"
            :loading="sayfalar.ozelFiyatlar.yukleniyor"
            :lazy="true"
            :total-records="sayfalar.ozelFiyatlar.toplam"
            :rows="sayfalar.ozelFiyatlar.boyut"
            :paginator="true"
            :empty-message="t('cariKart.kayitYok')"
            @page="(e) => sayfaDegisti('ozelFiyatlar', e)"
          >
            <Column
              field="stokKodu"
              :header="t('cariKart.stokKodu')"
            />
            <Column
              field="stokAd"
              :header="t('cariKart.stokAd')"
            />
            <Column
              field="fiyat"
              :header="t('cariKart.fiyat')"
            >
              <template #body="{ data }">
                {{ formatCurrency(data.fiyat) }}
              </template>
            </Column>
          </AppDataTable>
        </TabPanel>

        <TabPanel :header="`${t('cariKart.taksitler')} (${kart.taksitSayisi ?? 0})`">
          <AppDataTable
            :value="sayfalar.taksitler.icerik"
            :loading="sayfalar.taksitler.yukleniyor"
            :lazy="true"
            :total-records="sayfalar.taksitler.toplam"
            :rows="sayfalar.taksitler.boyut"
            :paginator="true"
            :empty-message="t('cariKart.kayitYok')"
            @page="(e) => sayfaDegisti('taksitler', e)"
          >
            <Column
              :header="t('cariKart.taksitNo')"
            >
              <template #body="{ data }">
                {{ data.taksitNo }}/{{ data.taksitSayisi }}
              </template>
            </Column>
            <Column
              field="vadeTarihi"
              :header="t('cariKart.vade')"
            >
              <template #body="{ data }">
                {{ formatDate(data.vadeTarihi) }}
              </template>
            </Column>
            <Column
              field="kurum"
              :header="t('cariKart.kurum')"
            >
              <template #body="{ data }">
                {{ data.kurum || '-' }}
              </template>
            </Column>
            <Column
              field="tutar"
              :header="t('cariKart.tutar')"
            >
              <template #body="{ data }">
                {{ formatCurrency(data.tutar) }}
              </template>
            </Column>
            <Column :header="t('cariKart.durum')">
              <template #body="{ data }">
                <Tag
                  :severity="taksitSeverity(data)"
                  :value="taksitEtiket(data)"
                />
              </template>
            </Column>
          </AppDataTable>
        </TabPanel>

        <TabPanel :header="t('arsiv.cari_belgeler')">
          <CariBelgelerSekmesi
            v-if="aktifSekme === 9 && (kart?.cariId ?? cariId) != null"
            :cari-id="kart?.cariId ?? cariId"
            :cari-ad="kart?.cariAd || cari?.ad || ''"
          />
        </TabPanel>
      </TabView>
    </div>
  </AppDialog>
</template>

<script setup>
import { ref, computed, reactive, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { cariHesapAPI } from '../api/index.js'
import AppDialog from './AppDialog.vue'
import CariBelgelerSekmesi from './arsiv/CariBelgelerSekmesi.vue'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatCurrency, formatTarih as formatDate, formatTarihSaat as formatDateTime } from '../utils/format.js'
import {
  cariAksiyonYonu,
  cariBakiyeEtiketi,
  cariBakiyeYonu,
  formatCariBakiye
} from '../utils/cariBakiye.js'
import {
  CARI_TUR_ANAHTARLARI,
  cariAlacakYonlu,
  cariRozetSinifi,
  cariTurKodu,
  cariTutarIsareti,
  cariTutarSinifi
} from '../utils/cariDefter.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  cariId: { type: Number, default: null },
  /** Liste satiri (avatar/tur icin); opsiyonel. */
  cari: { type: Object, default: null }
})
const emit = defineEmits(['update:visible', 'ekstre', 'adresler', 'tahsilat', 'odeme', 'fatura'])

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const kart = ref(null)
const yukleniyor = ref(false)
const aktifSekme = ref(0)

const bosSayfa = () => ({
  icerik: [],
  toplam: 0,
  no: 0,
  boyut: 10,
  yukleniyor: false,
  yuklendi: false
})

/** Lazy yüklenen 360 sekmeleri. */
const sayfalar = reactive({
  firsatlar: bosSayfa(),
  notlar: bosSayfa(),
  ozelFiyatlar: bosSayfa(),
  taksitler: bosSayfa()
})

const sayfaApi = {
  firsatlar: (id, params) => cariHesapAPI.kartFirsatlar(id, params),
  notlar: (id, params) => cariHesapAPI.kartNotlar(id, params),
  ozelFiyatlar: (id, params) => cariHesapAPI.kartFiyatlar(id, params),
  taksitler: (id, params) => cariHesapAPI.kartTaksitler(id, params)
}

const sayfalariSifirla = () => {
  Object.keys(sayfalar).forEach((anahtar) => {
    Object.assign(sayfalar[anahtar], bosSayfa())
  })
}

const sayfaYukle = async (tur, no = 0) => {
  const hedef = sayfalar[tur]
  if (!hedef || !props.cariId) return
  if (hedef.yuklendi && hedef.no === no) return
  hedef.yukleniyor = true
  try {
    const r = await sayfaApi[tur](props.cariId, { page: no, size: hedef.boyut })
    const veri = r.data || {}
    hedef.icerik = veri.content || []
    hedef.toplam = veri.totalElements || 0
    hedef.no = veri.number ?? no
    hedef.yuklendi = true
  } catch {
    toastBildirim.hata(t('common.error'))
  } finally {
    hedef.yukleniyor = false
  }
}

const sayfaDegisti = (tur, event) => {
  const hedef = sayfalar[tur]
  if (!hedef) return
  hedef.boyut = event?.rows || hedef.boyut
  sayfaYukle(tur, event?.page || 0)
}

const sekmeYukle = (indeks) => {
  const harita = { 5: 'firsatlar', 6: 'notlar', 7: 'ozelFiyatlar', 8: 'taksitler' }
  const tur = harita[indeks]
  if (!tur) return
  const hedef = sayfalar[tur]
  sayfaYukle(tur, hedef.yuklendi ? hedef.no : 0)
}

watch(aktifSekme, (indeks) => sekmeYukle(indeks))

/** Liste satirindan avatar; kart API'sinde foto alani yok. */
const avatarUrl = computed(() => props.cari?.fotoThumbUrl || props.cari?.fotoUrl || null)

/** Görseli olmayan caride tutarli bas harf avatari. */
const basHarfler = (ad) => {
  const temiz = String(ad || '').trim()
  if (!temiz) return '?'
  const kelimeler = temiz.split(/\s+/).filter(Boolean)
  if (kelimeler.length > 1) return (kelimeler[0][0] + kelimeler[1][0]).toLocaleUpperCase('tr-TR')
  return temiz.slice(0, 2).toLocaleUpperCase('tr-TR')
}

/** Bakiye yonune gore birincil aksiyon (liste satirlariyla ayni kural):
 *  < 0 -> tahsil; Tedarikci + bakiye >= 0 -> odeme; diger tum turler -> tahsil.
 *  Sablonda tahsil dalinin else'i odeme; boylece her caride tek buton gorunur. */
/** Cari turu: kart yanitindan, bossa liste satirindan gelir. */
const cariTuru = computed(() => kart.value?.tur || props.cari?.tur)
const aksiyonYonu = computed(() =>
  cariAksiyonYonu({
    bakiye: kart.value?.kredi?.bakiye,
    tur: cariTuru.value
  })
)

/** Bakiye hucresi rengi: negatif (cari bize borclu) kirmizi, pozitif yesil. */
const bakiyeSinifi = (bakiye) => {
  const yon = cariBakiyeYonu(bakiye)
  if (yon === 'negatif') return 'bakiye-negatif'
  if (yon === 'pozitif') return 'bakiye-pozitif'
  return null
}

/** Cari turu -> Tag rengi (liste ekraniyla ayni kural). */
const turSeverity = (tur) =>
  tur === 'Musteri' ? 'info' : tur === 'Tedarikci' ? 'warn' : 'secondary'

// Hareket türü etiketi/yönü ortak yardımcıdan: ALACAK alacak yönünde, BORC borç
// yönünde gösterilir (kartın mini listesi ve sekme tablosu aynı kuralı kullanır).
const hareketTuruEtiketi = (tur) => {
  const kod = cariTurKodu(tur)
  const anahtar = CARI_TUR_ANAHTARLARI[kod]
  return anahtar ? t(`hareketler.${anahtar}`) : kod || '-'
}

const sonFaturaTarihi = computed(() => {
  const tarih = kart.value?.sonFaturalar?.[0]?.tarih
  return tarih ? formatDate(tarih) : '—'
})

const ozetKutulari = computed(() => {
  const o = kart.value?.ozet
  if (!o) return []
  return [
    { etiket: t('cariKart.faturaSayisi'), deger: o.faturaSayisi ?? 0 },
    { etiket: t('cariKart.faturaToplam'), deger: formatCurrency(o.faturaToplam) },
    { etiket: t('cariKart.kalan'), deger: formatCurrency(o.kalanTutar), negatif: Number(o.kalanTutar) > 0 },
    { etiket: t('cariKart.siparisSayisi'), deger: o.siparisSayisi ?? 0 },
    { etiket: t('cariKart.siparisToplam'), deger: formatCurrency(o.siparisToplam) },
    { etiket: t('cariKart.iadeSayisi'), deger: o.iadeSayisi ?? 0 },
    { etiket: t('cariKart.iadeToplam'), deger: formatCurrency(o.iadeToplam), negatif: Number(o.iadeToplam) > 0 },
    { etiket: t('cariKart.tahsilatToplam'), deger: formatCurrency(o.tahsilatToplam) }
  ]
})

const taksitSeverity = (k) => {
  if (k.odemeDurumu === 'ODENDI') return 'success'
  if (k.gecikmeGunu > 0) return 'danger'
  return 'warning'
}

const taksitEtiket = (k) => {
  if (k.odemeDurumu === 'ODENDI') return t('cariKart.odendi')
  if (k.gecikmeGunu > 0) return t('cariKart.gecikmis')
  return t('cariKart.bekliyor')
}

const yukle = async () => {
  if (!props.cariId) return
  yukleniyor.value = true
  try {
    const r = await cariHesapAPI.kart(props.cariId)
    kart.value = r.data
  } catch {
    kart.value = null
  }
  yukleniyor.value = false
}

watch(
  () => props.visible,
  (v) => {
    if (v) {
      sayfalariSifirla()
      aktifSekme.value = 0
      yukle()
    }
  }
)
</script>

<style scoped>
.kart-yukleniyor {
  padding: 40px;
  text-align: center;
  color: var(--text-secondary);
}

.kart-kimlik-kart {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 16px;
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  background: var(--bg-secondary);
  margin-bottom: 14px;
}
.kart-kimlik-sol {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.kart-avatar {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid var(--border);
  flex: 0 0 auto;
}
.kart-avatar-yok {
  width: 52px;
  height: 52px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--accent-border);
  background: var(--accent-soft);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--accent-text);
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  letter-spacing: 0.02em;
  flex: 0 0 auto;
  user-select: none;
}
.kart-kimlik-metin {
  min-width: 0;
}
.kart-ad-satir {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.kart-ad-satir h3 {
  margin: 0;
  font-size: var(--font-xl);
  letter-spacing: -0.02em;
}
.kart-meta {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  font-size: var(--font-md);
  color: var(--text-secondary);
  margin-top: 6px;
}
.kart-islemler {
  position: sticky;
  top: 0;
  z-index: var(--z-sticky, 2);
  display: flex;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding: var(--space-3) 0;
  margin-bottom: var(--space-3);
  background: var(--bg-card);
  border-bottom: 1px solid var(--border);
}
.kart-kpi {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 10px;
  margin-bottom: 16px;
}
.kpi-hucre {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
}
.kpi-hucre span {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.kpi-hucre strong {
  font-size: var(--font-xl);
  font-weight: 800;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.kart-limit-tag {
  grid-column: 1 / -1;
  justify-self: start;
}
.limit-asimi {
  color: var(--danger-text);
}
.kpi-hucre strong.bakiye-negatif {
  color: var(--danger-text);
}
.kpi-hucre strong.bakiye-pozitif {
  color: var(--success-text);
}
.kart-ozet {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}
.kart-ozet-kutu {
  min-width: 0;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
}
.kart-ozet-kutu h4 {
  margin: 0 0 10px;
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--text-muted);
}
.kart-ozet-statlar {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.kart-stat {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 7px 9px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
}
.kart-stat span {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kart-stat strong {
  font-size: var(--font-md);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.kart-stat strong.negatif {
  color: var(--danger-text);
}
.kart-mini-liste {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.kart-mini-liste li {
  display: grid;
  grid-template-columns: 72px minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px;
  min-width: 0;
  font-size: var(--font-xs);
}
.kart-mini-tarih {
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.kart-mini-metin {
  overflow: hidden;
  color: var(--text-secondary);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.kart-mini-liste strong {
  font-variant-numeric: tabular-nums;
  color: var(--text-primary);
  white-space: nowrap;
}
.kart-mini-liste strong.pozitif {
  color: var(--success-text);
}
.kart-mini-liste strong.negatif {
  color: var(--danger-text);
}
.kart-bos {
  margin: 0;
  padding: 8px 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kart-mini-link {
  padding: 0;
  border: 0;
  background: none;
  color: var(--accent-text);
  font: inherit;
  font-weight: 600;
  cursor: pointer;
  text-decoration: underline;
}
.kart-liste-notu {
  margin: 0 0 8px;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
/* Sekmeler arasi geciste dialog yuksekligi ziplamasin: panel alani her
   sekmede sabit yukseklikte kalir, yalnizca aktif sekme icerigi kendi
   icinde kayar. Kimlik karti, aksiyon cubugu, KPI'lar ve sekme basliklari
   sabit kalir. PrimeVue TabView ic DOM'u bu bilesenin scope kimligini
   tasimadigi icin :deep() gerekir. Ust sinir viewport'a gore hesaplanir:
   panel yuksekligi dialog govdesine (header + kimlik + KPI + sekmeler)
   sigacak sekilde kuculur, boylece dis dialog kendi icinde kaydirma
   uretmez; tek kaydirma alani panel olur. */
.kart-sekmeler :deep(.p-tabview-panels) {
  height: clamp(240px, calc(100vh - 540px), 500px);
  height: clamp(240px, calc(100dvh - 540px), 500px);
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-gutter: stable;
}
@media (max-width: 700px) {
  .kart-sekmeler :deep(.p-tabview-panels) {
    height: clamp(240px, 40vh, 360px);
  }
  .kart-kimlik-kart {
    flex-direction: column;
  }
  .kart-ozet {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
