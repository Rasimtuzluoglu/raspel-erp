<template>
  <div class="mutabakat-container">
    <PageHeader
      :title="t('bankaMutabakat.title')"
      icon="pi pi-link"
    >
      <template #actions>
        <IlkZiyaretIpuclari
          anahtar="banka-mutabakat"
          :baslik="t('bankaMutabakat.ipucuBaslik')"
          :metin="t('bankaMutabakat.ipucuMetin')"
        />
      </template>
    </PageHeader>

    <Message
      v-if="dovizliBanka"
      severity="warn"
      :closable="false"
      class="mutabakat-doviz-uyari"
      role="status"
      data-test="mutabakat-doviz-uyari"
    >
      {{ t('bankaMutabakat.dovizDesteklenmiyor') }}
    </Message>

    <ListeDurumu
      v-if="yardimciHata"
      yuzey
      :hata="yardimciHata"
      :yeniden-dene="yardimciVerileriYukle"
      class="mutabakat-yardimci-hata"
      data-test="mutabakat-yardimci-hata"
    />

    <div class="mutabakat-ust">
      <div class="banka-secim">
        <label for="mutabakat-banka">{{ t('bankaMutabakat.banka') }}</label>
        <Select
          v-model="seciliBanka"
          input-id="mutabakat-banka"
          :options="bankalar"
          option-label="ad"
          option-value="id"
          :placeholder="t('bankaMutabakat.bankaSecin')"
          :aria-label="t('bankaMutabakat.banka')"
          class="w-full"
          filter
          show-clear
          @change="bankaDegisti"
        />
        <small
          v-if="!bankaHata && !bankalar.length"
          class="mutabakat-ipucu"
          data-test="mutabakat-banka-yok"
        >{{ t('bankaMutabakat.bankaYok') }}</small>
      </div>
      <div class="ust-butonlar">
        <input
          ref="dosyaInput"
          type="file"
          accept=".csv,.xlsx,.txt,.ofx,.qfx"
          hidden
          @change="dosyaSecildi"
        >
        <Button
          v-if="duzenleyebilir"
          :label="t('bankaMutabakat.hesapOzetiYukle')"
          icon="pi pi-upload"
          :disabled="!seciliBanka || dovizliBanka"
          :loading="yukleniyor"
          data-test="mutabakat-yukle"
          @click="dosyaInput.click()"
        />
        <Button
          v-if="duzenleyebilir"
          :label="t('bankaMutabakat.otomatikEslestir')"
          icon="pi pi-link"
          severity="secondary"
          outlined
          :disabled="!seciliBanka || dovizliBanka"
          data-test="mutabakat-otomatik-eslestir"
          @click="otomatikEslestir"
        />
      </div>
    </div>

    <div
      v-if="eslesenSayisi !== null"
      class="mutabakat-ozet"
    >
      <div class="ozet-kutu">
        <span>{{ t('bankaMutabakat.toplamHareket') }}</span><strong>{{ hareketler ? hareketler.length : 0 }}</strong>
      </div>
      <div class="ozet-kutu">
        <span>{{ t('bankaMutabakat.eslesen') }}</span><strong class="pozitif">{{ eslesenSayisi }}</strong>
      </div>
      <div class="ozet-kutu">
        <span>{{ t('bankaMutabakat.eslesmeyen') }}</span><strong class="negatif">{{ eslesmeyenSayisi }}</strong>
      </div>
      <div class="ozet-kutu">
        <span>{{ t('bankaMutabakat.eslesmeOrani') }}</span><strong>{{ eslesmeOrani }}</strong>
      </div>
    </div>

    <p
      v-if="seciliBanka && !faturaHata && !faturalar.length"
      class="mutabakat-ipucu"
      data-test="mutabakat-fatura-yok"
    >
      {{ t('bankaMutabakat.eslestirilebilirFaturaYok') }}
    </p>

    <ListeDurumu
      v-if="listeHatasi"
      yuzey
      :hata="listeHatasi"
      :yeniden-dene="yukle"
      data-test="mutabakat-liste-hata"
    />

    <AppDataTable
      v-else
      :value="hareketler"
      :loading="yukleniyor"
      arama-aktif
      :arama-placeholder="t('bankaMutabakat.aramaPlaceholder')"
      gorunum-anahtari="banka_mutabakat"
      :empty-message="t('bankaMutabakat.empty')"
    >
      <Column
        field="tarih"
        :header="t('common.date')"
        sortable
      >
        <template #body="{ data }">
          {{ formatDate(data.tarih) }}
        </template>
      </Column>
      <Column
        field="aciklama"
        :header="t('common.description')"
      />
      <Column
        field="borc"
        :header="t('bankaMutabakat.borc')"
      >
        <template #body="{ data }">
          <span class="negatif"><span class="gizli-veri">{{ formatCurrency(data.borc) }}</span></span>
        </template>
      </Column>
      <Column
        field="alacak"
        :header="t('bankaMutabakat.alacak')"
      >
        <template #body="{ data }">
          <span class="pozitif"><span class="gizli-veri">{{ formatCurrency(data.alacak) }}</span></span>
        </template>
      </Column>
      <Column
        field="bakiye"
        :header="t('bankaMutabakat.bakiye')"
      >
        <template #body="{ data }">
          {{ data.bakiye != null ? formatCurrency(data.bakiye) : '-' }}
        </template>
      </Column>
      <Column
        field="eslestirildi"
        :header="t('bankaMutabakat.eslesme')"
        sortable
      >
        <template #body="{ data }">
          <Tag
            :value="data.eslestirildi ? t('bankaMutabakat.eslesti') : t('bankaMutabakat.eslesmedi')"
            :severity="data.eslestirildi ? 'success' : 'danger'"
          />
          <div
            v-if="kaynakRozeti(data)"
            class="kaynak-rozet"
            :data-kaynak="data.kaynakTip"
          >
            {{ kaynakRozeti(data) }}
          </div>
          <div
            v-if="data.eslesenFaturaNo"
            class="eslesen-fatura"
          >
            #{{ data.eslesenFaturaNo }}
          </div>
          <div
            v-else-if="data.onerilenFaturaNo"
            class="oneri-fatura"
          >
            <i class="pi pi-lightbulb" />
            <span>{{ t('bankaMutabakat.oneri') }} #{{ data.onerilenFaturaNo }}</span>
            <span
              class="guven-skoru"
              :class="skorSinifi(data.guvenSkoru)"
            >%{{ data.guvenSkoru }}</span>
          </div>
        </template>
      </Column>
      <Column
        :header="t('bankaMutabakat.islem')"
        style="width: 280px"
      >
        <template #body="{ data }">
          <span
            v-if="dovizliBanka"
            class="doviz-pasif"
            data-test="mutabakat-doviz-pasif"
          >{{ t('bankaMutabakat.dovizSatirPasif') }}</span>
          <template v-else>
            <div
              v-if="islenmemisEkstre(data)"
              class="eylem-btns"
            >
              <Button
                v-if="data.onerilenFaturaId"
                :label="t('bankaMutabakat.onayla')"
                icon="pi pi-check"
                class="p-button-sm p-button-success p-button-outlined"
                @click="oneriOnayla(data)"
              />
              <Select
                v-model="data.eslesenFaturaId"
                :options="faturalar"
                option-label="etiket"
                option-value="id"
                :placeholder="t('bankaMutabakat.faturaBagla')"
                filter
                class="fatura-bagla"
                @change="manuelEslestir(data)"
              />
              <Button
                v-if="duzenleyebilir"
                :label="t('bankaMutabakat.isle')"
                icon="pi pi-play"
                size="small"
                severity="secondary"
                outlined
                data-test="mutabakat-isle"
                @click="islemAc(data)"
              />
            </div>
            <div
              v-else-if="islenmisTip(data)"
              class="eylem-btns eylem-btns--dikey"
            >
              <Button
                :label="t('bankaMutabakat.islemGeriAl')"
                icon="pi pi-undo"
                size="small"
                severity="danger"
                outlined
                :disabled="!duzenleyebilir"
                data-test="mutabakat-geri-al"
                @click="islemGeriAl(data)"
              />
              <router-link
                v-if="kaynakLinki(data)"
                :to="kaynakLinki(data)"
                class="kaynak-link"
                data-test="mutabakat-kaynaga-git"
              >
                {{ t('bankaMutabakat.kaynagaGit') }} <i
                  class="pi pi-external-link"
                  aria-hidden="true"
                />
              </router-link>
            </div>
            <Button
              v-else-if="eskiEslesme(data)"
              icon="pi pi-times"
              class="p-button-rounded p-button-text"
              :title="t('bankaMutabakat.eslestirmeyiKaldir')"
              :aria-label="t('bankaMutabakat.eslestirmeyiKaldir')"
              @click="eslestirmeyiKaldir(data)"
            />
            <router-link
              v-else-if="kaynakLinki(data)"
              :to="kaynakLinki(data)"
              class="kaynak-link"
              data-test="mutabakat-kaynaga-git"
            >
              {{ t('bankaMutabakat.kaynagaGit') }} <i
                class="pi pi-external-link"
                aria-hidden="true"
              />
            </router-link>
          </template>
        </template>
      </Column>
      <template #empty>
        <EmptyState
          :message="t('bankaMutabakat.empty')"
          icon="pi pi-list"
          :action-label="duzenleyebilir && seciliBanka && !dovizliBanka ? t('bankaMutabakat.hesapOzetiYukle') : ''"
          action-icon="pi pi-upload"
          @action="dosyaSec"
        />
      </template>
    </AppDataTable>

    <BankaHareketiIslemDialog
      v-model:visible="islemDialog"
      :banka="seciliBankaObj"
      :hareket="islemHareket"
      @isledi="islemTamamlandi"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { bankaAPI, bankaMutabakatAPI, faturaAPI } from '../api/index.js'
import IlkZiyaretIpuclari from '../components/IlkZiyaretIpuclari.vue'
import EmptyState from '../components/EmptyState.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import BankaHareketiIslemDialog from '../components/banka/BankaHareketiIslemDialog.vue'
import { useAuthStore } from '../stores/authStore.js'
import { useI18n } from 'vue-i18n'
import { formatPara, formatTarih as formatDate, formatYuzde } from '../utils/format.js'
import { dovizliMi } from '../utils/paraBirimi.js'
const authStore = useAuthStore()

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()

const bankalar = ref([])
const faturalar = ref([])
const seciliBanka = ref(null)
const hareketler = ref([])
const yukleniyor = ref(false)
const dosyaInput = ref(null)
const bankaHata = ref(null)
const faturaHata = ref(null)
const listeHatasi = ref(null)
const yardimciHata = computed(() => bankaHata.value || faturaHata.value || null)

// Mutasyon uçları (yükle/eşleştir) ADMIN veya MUHASEBE gerektirir.
const duzenleyebilir = computed(() =>
  ['ADMIN', 'MUHASEBE'].includes(authStore?.kullanici?.role))

const eslesenSayisi = computed(() => hareketler.value.filter((h) => h.eslestirildi).length)
const eslesmeyenSayisi = computed(() => hareketler.value.length - eslesenSayisi.value)
const eslesmeOrani = computed(() => {
  if (!hareketler.value.length) return '—'
  return formatYuzde((eslesenSayisi.value / hareketler.value.length) * 100, {
    maksimumBasamak: 0
  })
})

const formatCurrency = (v) => formatPara(v ?? 0, 'TRY')

// Islenmis ekstre satiri kaynak tipleri (geri alma + kaynaga git aksiyonlari).
const ISLENMIS_TIPLER = ['CARI_TAHSILAT', 'CARI_ODEME', 'MASRAF', 'BANKA_GELIRI', 'EKSTRE_VIRMAN']
// Eski mutabakat (fatura eslestirme) satirlari farkli kaldirma akisini korur.
const islenmisTip = (data) =>
  !!data?.eslestirildi && ISLENMIS_TIPLER.includes(data?.kaynakTip)

// Kaynagi defter olan satirlar (manuel/otomatik) eski fatura eslestirmesi degildir.
const eskiEslesme = (data) =>
  !!data?.eslestirildi && !islenmisTip(data) && data?.kaynak !== 'DEFTER'

// Islenmemis ekstre satirlari: onayla/fatura secimi + Islem aksiyonu gosterilir.
const islenmemisEkstre = (data) =>
  !data?.eslestirildi && data?.kaynak !== 'DEFTER'

const KAYNAK_ROZET_ANAHTARLARI = {
  CARI_TAHSILAT: 'kaynakCariTahsilat',
  CARI_ODEME: 'kaynakCariOdeme',
  MASRAF: 'kaynakMasraf',
  BANKA_GELIRI: 'kaynakBankaGeliri',
  EKSTRE_VIRMAN: 'kaynakVirman',
  MANUEL: 'kaynakManuel'
}

const kaynakRozeti = (data) => {
  const anahtar = KAYNAK_ROZET_ANAHTARLARI[data?.kaynakTip]
  return anahtar ? t(`bankaMutabakat.${anahtar}`) : ''
}

const kaynakLinki = (data) => {
  if (!data) return null
  if (['CARI_TAHSILAT', 'CARI_ODEME'].includes(data.kaynakTip) && data.kaynakCariId) {
    return { path: '/hareketler', query: { cariHesapId: String(data.kaynakCariId) } }
  }
  if (data.kaynakTip === 'MASRAF') return { path: '/masraflar' }
  return null
}

const seciliBankaObj = computed(() => {
  if (!seciliBanka.value) return null
  return bankalar.value.find((b) => b.id === seciliBanka.value) || { id: seciliBanka.value }
})

// Dovizli banka hesabinda hesap ozeti yukleme/satir isleme desteklenmez.
// Liste gorunur kalir; mutasyon aksiyonlari kapatilir.
const dovizliBanka = computed(() => dovizliMi(seciliBankaObj.value))

// Ekstre satiri isleme dialogu
const islemDialog = ref(false)
const islemHareket = ref(null)

const islemAc = (hareket) => {
  if (!duzenleyebilir.value || !seciliBanka.value || dovizliBanka.value) return
  islemHareket.value = hareket
  islemDialog.value = true
}

const islemTamamlandi = async () => {
  await yukle()
}

const bankalarYukle = async () => {
  bankaHata.value = null
  try {
    const r = await bankaAPI.getAll()
    // Banka endpoint'i Page döndürür; dropdown'un düz diziye ihtiyacı var.
    bankalar.value = unwrapList(r)
  } catch {
    bankalar.value = []
    bankaHata.value = t('bankaMutabakat.bankaYuklenemedi')
  }
}

const faturalarYukle = async () => {
  faturaHata.value = null
  try {
    const rf = await faturaAPI.getAll({ size: 500 })
    // Yalnızca kesilmiş, kalanı olan ve iptal/ödenmiş olmayan faturalar eşleştirilebilir.
    const data = unwrapList(rf).filter((f) =>
      f.durum === 'KESILDI' &&
      !['ODENDI', 'IPTAL'].includes(f.odemeDurumu) &&
      Number(f.kalanTutar ?? f.genelToplam ?? 0) > 0)
    faturalar.value = data.map((f) => ({ ...f, etiket: `${f.faturaNumarasi} (${formatCurrency(f.genelToplam)})` }))
  } catch {
    faturalar.value = []
    faturaHata.value = t('bankaMutabakat.faturaYuklenemedi')
  }
}

const yardimciVerileriYukle = async () => {
  await Promise.allSettled([bankalarYukle(), faturalarYukle()])
}

onMounted(yardimciVerileriYukle)

const bankaDegisti = () => {
  hareketler.value = []
  listeHatasi.value = null
  if (seciliBanka.value) yukle()
}

const yukle = async () => {
  yukleniyor.value = true
  listeHatasi.value = null
  try {
    const r = await bankaMutabakatAPI.listele(seciliBanka.value)
    hareketler.value = r.data || []
  } catch (err) {
    hareketler.value = []
    listeHatasi.value = err?.response?.data?.message || t('bankaMutabakat.hataYukleme')
    toastBildirim.hata(err?.response?.data?.message || t('bankaMutabakat.hataYukleme'))
  } finally {
    yukleniyor.value = false
  }
}

const dosyaSec = () => {
  if (!duzenleyebilir.value || !seciliBanka.value || dovizliBanka.value) return
  dosyaInput.value?.click()
}

const dosyaSecildi = async (e) => {
  const file = e.target.files[0]
  if (!file || dovizliBanka.value) return
  yukleniyor.value = true
  try {
    await bankaMutabakatAPI.yukle(seciliBanka.value, file)
    toast.add({ severity: 'success', summary: t('bankaMutabakat.yuklendi'), detail: t('bankaMutabakat.yuklendiDetay'), life: 3000 })
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('bankaMutabakat.yuklemeBasarisiz'))
  }
  yukleniyor.value = false
  e.target.value = ''
}

const otomatikEslestir = async () => {
  if (dovizliBanka.value) return
  yukleniyor.value = true
  try {
    await bankaMutabakatAPI.otomatikEslestir(seciliBanka.value)
    toast.add({ severity: 'success', summary: t('bankaMutabakat.eslestirildi'), detail: t('bankaMutabakat.eslestirildiDetay'), life: 3000 })
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('bankaMutabakat.eslestirmeBasarisiz'))
  }
  yukleniyor.value = false
}

const manuelEslestir = async (hareket) => {
  if (dovizliBanka.value || !hareket.eslesenFaturaId) return
  try {
    await bankaMutabakatAPI.eslestir(seciliBanka.value, hareket.id, hareket.eslesenFaturaId)
    toast.add({ severity: 'success', summary: t('bankaMutabakat.eslesti'), detail: t('bankaMutabakat.eslestiDetay'), life: 3000 })
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('bankaMutabakat.eslestirmeBasarisiz'))
  }
}

const skorSinifi = (skor) => {
  if (skor == null) return ''
  if (skor >= 90) return 'yuksek'
  if (skor >= 70) return 'orta'
  return 'dusuk'
}

const oneriOnayla = async (hareket) => {
  if (!hareket.onerilenFaturaId) return
  hareket.eslesenFaturaId = hareket.onerilenFaturaId
  await manuelEslestir(hareket)
}

const eslestirmeyiKaldir = (hareket) => {
  confirm.require({
    message: t('bankaMutabakat.kaldirOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await bankaMutabakatAPI.eslestirmeyiKaldir(seciliBanka.value, hareket.id)
        toast.add({ severity: 'success', summary: t('bankaMutabakat.kaldirildi'), detail: t('bankaMutabakat.kaldirildiDetay'), life: 3000 })
        await yukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('bankaMutabakat.islemBasarisiz'))
      }
    }
  })
}

const islemGeriAl = (hareket) => {
  if (!duzenleyebilir.value || !seciliBanka.value || dovizliBanka.value) return
  confirm.require({
    message: t('bankaMutabakat.geriAlOnayMesaj'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('bankaMutabakat.islemGeriAl'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await bankaMutabakatAPI.islemGeriAl(seciliBanka.value, hareket.id)
        toast.add({ severity: 'success', summary: t('bankaMutabakat.geriAlindi'), detail: t('bankaMutabakat.geriAlindiDetay'), life: 3000 })
        await yukle()
      } catch (err) {
        toastBildirim.hata(err?.response?.data?.message || t('bankaMutabakat.islemBasarisiz'))
      }
    }
  })
}
</script>

<style scoped>
.mutabakat-container {
  padding: 0;
}
.sayfa-baslik {
  margin-bottom: 20px;
}
.mutabakat-yardimci-hata {
  margin-bottom: 14px;
}
.mutabakat-doviz-uyari {
  margin-bottom: 14px;
}
.doviz-pasif {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.mutabakat-ipucu {
  margin: 6px 0 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.mutabakat-ust {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}
.banka-secim {
  min-width: min(280px, 100%);
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.banka-secim label {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-secondary);
  text-transform: uppercase;
}
.ust-butonlar {
  display: flex;
  gap: 8px;
}
.mutabakat-ozet {
  display: flex;
  gap: 14px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}
.ozet-kutu {
  flex: 1;
  min-width: min(140px, 100%);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 14px 16px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.ozet-kutu span {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-weight: 600;
  text-transform: uppercase;
}
.ozet-kutu strong {
  font-size: var(--font-18);
}
.pozitif {
  color: var(--emerald-500);
  font-weight: 600;
}
.negatif {
  color: var(--red-500);
  font-weight: 600;
}
.eslesen-fatura {
  font-size: var(--font-xs);
  color: var(--emerald-500);
  margin-top: 4px;
  font-weight: 600;
}
.oneri-fatura {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: var(--font-xs);
  color: var(--text-secondary);
  margin-top: 4px;
  flex-wrap: wrap;
}
.oneri-fatura i {
  color: var(--amber-500);
}
.guven-skoru {
  font-weight: 700;
  padding: 1px 6px;
  border-radius: var(--radius-lg);
  font-size: var(--font-xs);
}
.guven-skoru.yuksek {
  background: color-mix(in srgb, var(--emerald-500) 15%, transparent);
  color: var(--emerald-500);
}
.guven-skoru.orta {
  background: color-mix(in srgb, var(--amber-500) 15%, transparent);
  color: var(--amber-500);
}
.guven-skoru.dusuk {
  background: color-mix(in srgb, var(--red-500) 15%, transparent);
  color: var(--red-500);
}
.fatura-bagla {
  min-width: 160px;
}
.eylem-btns {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.eylem-btns--dikey {
  flex-direction: column;
  align-items: flex-start;
}
.kaynak-rozet {
  display: inline-flex;
  align-items: center;
  margin-top: var(--space-2);
  padding: 2px var(--space-3);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-pill);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.kaynak-link {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  text-decoration: none;
}
.kaynak-link:hover {
  text-decoration: underline;
}
.kaynak-link:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  border-radius: var(--radius-xs);
}
.w-full {
  width: 100%;
}
</style>
