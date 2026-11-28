<template>
  <div class="anomaliler-page">
    <PageHeader
      :title="t('anomaliler.title')"
      :subtitle="t('anomaliler.subtitle')"
      icon="pi pi-inbox"
    >
      <template #actions>
        <Button
          :label="t('anomaliler.yenidenTara')"
          icon="pi pi-refresh"
          size="small"
          class="anomali-yeniden-tara"
          :loading="yukleniyor"
          data-test="anomali-yeniden-tara"
          @click="anomalileriYukle"
        />
        <Button
          :label="t('anomaliler.excel')"
          icon="pi pi-file-excel"
          outlined
          size="small"
          :loading="excelYukleniyor"
          data-test="anomali-excel"
          @click="excelIndir"
        />
        <Button
          v-if="isAdmin"
          :label="t('anomaliler.ipListesi')"
          icon="pi pi-lock"
          text
          size="small"
          data-test="anomali-ip-listesi"
          @click="ipDialogAcik = true"
        />
      </template>
    </PageHeader>

    <section
      v-if="anomaliler.length > 0"
      class="anomali-ozet"
      :aria-label="t('anomaliler.ozetBaslik')"
    >
      <button
        v-for="c in ozetCipleri"
        :key="c.deger"
        type="button"
        class="anomali-ozet-cip"
        :class="[`anomali-ozet-cip--${c.sinif}`, { 'anomali-ozet-cip--aktif': cipAktif(c.deger) }]"
        :aria-pressed="cipAktif(c.deger) ? 'true' : 'false'"
        :data-test="`anomali-cip-${c.deger}`"
        @click="cipTikla(c.deger)"
      >
        <i
          :class="c.ikon"
          aria-hidden="true"
        />
        <span class="anomali-ozet-etiket">{{ c.ad }}</span>
        <strong class="anomali-ozet-deger">{{ c.sayi }}</strong>
      </button>
    </section>

    <div
      v-if="anomaliler.length > 0"
      class="anomali-filtreler"
    >
      <IconField class="anomali-arama">
        <InputIcon class="pi pi-search" />
        <InputText
          v-model="filtreQ"
          :placeholder="t('anomaliler.aramaPlaceholder')"
          :aria-label="t('anomaliler.aramaPlaceholder')"
          data-test="anomali-arama"
        />
      </IconField>
      <label class="anomali-filtre-grup">
        <span class="anomali-filtre-etiket">{{ t('anomaliler.filtreDurum') }}</span>
        <Dropdown
          v-model="filtreDurum"
          :options="durumSecenekleri"
          option-label="ad"
          option-value="deger"
          class="anomali-filtre-secim"
          :aria-label="t('anomaliler.filtreDurum')"
          data-test="anomali-filtre-durum"
        />
      </label>
      <label class="anomali-filtre-grup">
        <span class="anomali-filtre-etiket">{{ t('anomaliler.filtreSeviye') }}</span>
        <Dropdown
          v-model="filtreSeviye"
          :options="seviyeSecenekleri"
          option-label="ad"
          option-value="deger"
          class="anomali-filtre-secim"
          :aria-label="t('anomaliler.filtreSeviye')"
          data-test="anomali-filtre-seviye"
        />
      </label>
      <label class="anomali-filtre-grup">
        <span class="anomali-filtre-etiket">{{ t('anomaliler.filtreTur') }}</span>
        <Dropdown
          v-model="filtreTur"
          :options="turSecenekleri"
          option-label="ad"
          option-value="deger"
          class="anomali-filtre-secim"
          :aria-label="t('anomaliler.filtreTur')"
          data-test="anomali-filtre-tur"
        />
      </label>
      <label class="anomali-gizle">
        <Checkbox
          v-model="gizlenenleriGoster"
          binary
          input-id="anomali-gizlenenleri-goster"
        />
        <span>{{ t('anomaliler.yokSayilanlariGoster') }}</span>
      </label>
      <Button
        v-if="filtreAktif"
        :label="t('anomaliler.temizle')"
        icon="pi pi-filter-slash"
        text
        size="small"
        class="anomali-filtre-temizle"
        data-test="anomali-filtre-temizle"
        @click="filtreTemizle"
      />
    </div>

    <div
      v-if="ilkHata"
      class="anomali-hata"
      role="alert"
      data-test="anomali-hata"
    >
      <i
        class="pi pi-exclamation-triangle anomali-hata-ikon"
        aria-hidden="true"
      />
      <div class="anomali-hata-metin">
        <h2 class="anomali-hata-baslik">
          {{ hataTipi === 'yetki' ? t('anomaliler.yetkiBaslik') : t('anomaliler.hataBaslik') }}
        </h2>
        <p>{{ hata }}</p>
      </div>
      <Button
        v-if="hataTipi !== 'yetki'"
        :label="t('common.tekrarDene')"
        icon="pi pi-refresh"
        outlined
        size="small"
        @click="anomalileriYukle"
      />
    </div>

    <template v-else>
      <div
        v-if="hata"
        class="anomali-hata anomali-hata--satir"
        role="alert"
        data-test="anomali-hata-satir"
      >
        <i
          class="pi pi-exclamation-triangle anomali-hata-ikon"
          aria-hidden="true"
        />
        <p>{{ hata }}</p>
        <Button
          :label="t('common.tekrarDene')"
          text
          size="small"
          @click="anomalileriYukle"
        />
      </div>

      <div
        v-if="yukleniyor && anomaliler.length === 0"
        class="anomali-iskelet"
        role="status"
        :aria-label="t('common.loading')"
        data-test="anomali-yukleniyor"
      >
        <SkeletonLoader
          :count="6"
          height="52px"
        />
      </div>

      <EmptyState
        v-else-if="anomaliler.length === 0"
        icon="pi pi-check-circle"
        illustrasyon="liste"
        :message="t('anomaliler.bosBaslik')"
        :sub-message="bosAltMetin"
        data-test="anomali-bos"
      />

      <EmptyState
        v-else-if="gorunurAnomaliler.length === 0"
        icon="pi pi-filter-slash"
        :message="t('anomaliler.filtreBos')"
        :action-label="t('anomaliler.temizle')"
        action-icon="pi pi-filter-slash"
        data-test="anomali-filtre-bos"
        @action="filtreTemizle"
      />

      <section
        v-else
        class="anomali-liste"
        :aria-busy="yukleniyor ? 'true' : 'false'"
      >
        <header class="anomali-liste-ust">
          <h2 class="anomali-liste-adi">
            {{ t('anomaliler.listeBaslik') }}
          </h2>
          <p class="anomali-liste-meta">
            <span
              v-if="sonTarama"
              class="anomali-son-tarama"
            >
              <i
                class="pi pi-clock"
                aria-hidden="true"
              />
              {{ t('anomaliler.sonTarama') }}: {{ formatTarihSaat(sonTarama) }}
            </span>
            <span
              class="anomali-kayit-sayisi"
              role="status"
              aria-live="polite"
            >{{ t('anomaliler.kayitSayisi', { n: gorunurAnomaliler.length }) }}</span>
          </p>
        </header>

        <div class="anomali-tablo-sarmal">
          <table class="anomali-tablo">
            <caption class="sr-only">
              {{ t('anomaliler.listeBaslik') }}
            </caption>
            <thead>
              <tr>
                <th scope="col">
                  {{ t('anomaliler.sutunBulgu') }}
                </th>
                <th
                  scope="col"
                  class="anomali-col-kaynak"
                >
                  {{ t('anomaliler.sutunKaynak') }}
                </th>
                <th
                  scope="col"
                  class="anomali-col-tarih"
                >
                  {{ t('anomaliler.sutunTarih') }}
                </th>
                <th scope="col">
                  {{ t('anomaliler.sutunDurum') }}
                </th>
                <th
                  scope="col"
                  class="anomali-col-islem"
                >
                  <span class="sr-only">{{ t('anomaliler.sutunIslem') }}</span>
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="a in gorunurAnomaliler"
                :key="a.id"
                class="anomali-satir"
                :class="{ 'anomali-satir--gizlendi': a.durum === 'YOK_SAYILDI' }"
                data-test="anomali-satir"
                tabindex="0"
                @click="detayAc(a)"
                @keydown.enter.prevent="detayAc(a)"
                @keydown.space.prevent="detayAc(a)"
              >
                <td class="anomali-hucre-bulgu">
                  <span
                    class="anomali-rozet"
                    :class="`anomali-rozet--${seviyeSinifi(a.seviye)}`"
                  >
                    <span
                      class="anomali-rozet-nokta"
                      aria-hidden="true"
                    />
                    {{ seviyeEtiketi(a.seviye) }}
                  </span>
                  <span class="anomali-baslik-grup">
                    <span class="anomali-baslik">{{ a.baslik }}</span>
                    <span class="anomali-alt">
                      {{ turEtiketi(a.tur) }}
                      <span class="anomali-mobil-kaynak"> · {{ a.ilgiliKayitNo || t('anomaliler.kaynakYokKisa') }}</span>
                    </span>
                  </span>
                </td>
                <td class="anomali-col-kaynak">
                  {{ a.ilgiliKayitNo || '—' }}
                </td>
                <td class="anomali-col-tarih">
                  {{ formatTarih(a.tespitTarihi) }}
                </td>
                <td>
                  <span
                    class="anomali-durum"
                    :class="`anomali-durum--${durumSinifi(a.durum)}`"
                    data-test="anomali-durum"
                  >
                    {{ durumEtiketi(a.durum) }}
                  </span>
                </td>
                <td class="anomali-col-islem">
                  <button
                    type="button"
                    class="anomali-ac"
                    :aria-label="`${t('anomaliler.ac')}: ${a.baslik}`"
                    tabindex="-1"
                    @click.stop="detayAc(a)"
                  >
                    <span>{{ t('anomaliler.ac') }}</span>
                    <i
                      class="pi pi-arrow-right"
                      aria-hidden="true"
                    />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>

    <AnomalieDetayCekmecesi
      v-model:visible="detayAcik"
      :anomalie="seciliAnomalie"
      :islemde="durumIslemde"
      @kaynak-git="kaynakGit"
      @incelendi="incelendiYap"
      @yoksay="yokSayAc"
      @geri-al="geriAl"
    />

    <Dialog
      v-model:visible="yokSayDialogAcik"
      :header="t('anomaliler.yokSayBaslik')"
      :modal="true"
      :style="{ width: '440px' }"
      :breakpoints="{ '575px': '92vw' }"
      data-test="anomali-sebep-dialog"
    >
      <div class="anomali-sebep-icerik">
        <p class="anomali-sebep-aciklama">
          {{ t('anomaliler.yokSayAciklama') }}
        </p>
        <p
          v-if="yokSayHedefi"
          class="anomali-sebep-bulgu"
        >
          <i
            class="pi pi-exclamation-circle"
            aria-hidden="true"
          />
          {{ yokSayHedefi.baslik }}
          <span v-if="yokSayHedefi.ilgiliKayitNo"> · {{ yokSayHedefi.ilgiliKayitNo }}</span>
        </p>
        <label
          class="anomali-sebep-etiket"
          for="anomali-sebep"
        >
          {{ t('anomaliler.durumSebebi') }} <span aria-hidden="true">*</span>
        </label>
        <Textarea
          id="anomali-sebep"
          v-model="yokSaySebep"
          rows="3"
          maxlength="500"
          :placeholder="t('anomaliler.sebepPlaceholder')"
          :invalid="!!yokSayHata"
          data-test="anomali-sebep"
        />
        <p
          v-if="yokSayHata"
          class="anomali-sebep-hata"
          role="alert"
        >
          {{ yokSayHata }}
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('common.vazgec')"
          text
          size="small"
          class="anomali-sebep-aksiyon"
          @click="yokSayDialogAcik = false"
        />
        <Button
          :label="t('anomaliler.yokSay')"
          icon="pi pi-eye-slash"
          severity="danger"
          size="small"
          class="anomali-sebep-aksiyon"
          :loading="durumIslemde"
          :disabled="!yokSaySebep.trim()"
          data-test="anomali-sebep-onay"
          @click="yokSayOnayla"
        />
      </template>
    </Dialog>

    <IpWhitelistDialog
      v-if="isAdmin"
      v-model:visible="ipDialogAcik"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { anomaliAPI, excelAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import PageHeader from '../components/PageHeader.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import EmptyState from '../components/EmptyState.vue'
import AnomalieDetayCekmecesi from '../components/anomali/AnomalieDetayCekmecesi.vue'
import IpWhitelistDialog from '../components/anomali/IpWhitelistDialog.vue'
import { formatTarih, formatTarihSaat } from '../utils/format.js'
import { gorunurFiltre, ozetHesapla } from '../utils/anomaliGelenKutusu.js'

const { t } = useI18n()
const router = useRouter()
const authStore = useAuthStore()
const toast = useToastBildirim()

const isAdmin = computed(() => authStore?.kullanici?.role === 'ADMIN')

const anomaliler = ref([])
const yukleniyor = ref(true)
const hata = ref('')
const hataTipi = ref('genel')
const sonTarama = ref(null)

const filtreDurum = ref('TUMU')
const filtreSeviye = ref('TUMU')
const filtreTur = ref('TUMU')
const filtreQ = ref('')
const gizlenenleriGoster = ref(false)

const excelYukleniyor = ref(false)
const ipDialogAcik = ref(false)

const detayAcik = ref(false)
const seciliId = ref(null)
const durumIslemde = ref(false)
const yokSayDialogAcik = ref(false)
const yokSayHedefi = ref(null)
const yokSaySebep = ref('')
const yokSayHata = ref('')

const seviyeAnahtarlari = {
  KRITIK: 'anomaliler.seviyeKritik',
  YUKSEK: 'anomaliler.seviyeYuksek',
  ORTA: 'anomaliler.seviyeOrta',
  DUSUK: 'anomaliler.seviyeDusuk'
}

const turAnahtarlari = {
  MUKERRER_FATURA: 'anomaliler.turMukerrerFatura',
  MUKERRER_ODEME: 'anomaliler.turMukerrerOdeme',
  YUKSEK_TUTAR: 'anomaliler.turYuksekTutar'
}

const seviyeEtiketi = (seviye) => {
  const anahtar = seviyeAnahtarlari[seviye]
  return anahtar ? t(anahtar) : (seviye || '—')
}
const turEtiketi = (tur) => {
  const anahtar = turAnahtarlari[tur]
  return anahtar ? t(anahtar) : (tur || '—')
}
const durumEtiketi = (durum) => {
  if (durum === 'INCELENDI') return t('anomaliler.durumIncelendi')
  if (durum === 'YOK_SAYILDI') return t('anomaliler.durumYokSayildi')
  return t('anomaliler.durumAcik')
}
const seviyeSinifi = (seviye) => (seviye || 'DUSUK').toLocaleLowerCase('tr-TR')
const durumSinifi = (durum) => {
  if (durum === 'INCELENDI') return 'incelendi'
  if (durum === 'YOK_SAYILDI') return 'gizlendi'
  return 'acik'
}

const durumSecenekleri = computed(() => [
  { deger: 'TUMU', ad: t('anomaliler.cipTumu') },
  { deger: 'ACIK', ad: t('anomaliler.durumAcik') },
  { deger: 'INCELENDI', ad: t('anomaliler.durumIncelendi') },
  { deger: 'YOK_SAYILDI', ad: t('anomaliler.durumYokSayildi') }
])

const seviyeSecenekleri = computed(() => [
  { deger: 'TUMU', ad: t('anomaliler.cipTumu') },
  { deger: 'YUKSEK', ad: t('anomaliler.seviyeYuksek') },
  { deger: 'ORTA', ad: t('anomaliler.seviyeOrta') },
  { deger: 'DUSUK', ad: t('anomaliler.seviyeDusuk') }
])

const turSecenekleri = computed(() => [
  { deger: 'TUMU', ad: t('anomaliler.cipTumu') },
  { deger: 'MUKERRER_FATURA', ad: t('anomaliler.turMukerrerFatura') },
  { deger: 'MUKERRER_ODEME', ad: t('anomaliler.turMukerrerOdeme') },
  { deger: 'YUKSEK_TUTAR', ad: t('anomaliler.turYuksekTutar') }
])

const ozet = computed(() => ozetHesapla(anomaliler.value, {
  seviye: filtreSeviye.value,
  tur: filtreTur.value,
  q: filtreQ.value,
  gizlenenleriGoster: gizlenenleriGoster.value
}))

const ozetCipleri = computed(() => [
  { deger: 'ACIK', ad: t('anomaliler.ozetAcik'), ikon: 'pi pi-inbox', sayi: ozet.value.acik, sinif: 'acik' },
  { deger: 'YUKSEK', ad: t('anomaliler.ozetYuksek'), ikon: 'pi pi-exclamation-triangle', sayi: ozet.value.yuksek, sinif: 'yuksek' },
  { deger: 'INCELENDI', ad: t('anomaliler.ozetIncelendi'), ikon: 'pi pi-eye', sayi: ozet.value.incelendi, sinif: 'incelendi' },
  { deger: 'YOK_SAYILDI', ad: t('anomaliler.ozetGizlenen'), ikon: 'pi pi-eye-slash', sayi: ozet.value.gizlenen, sinif: 'gizlendi' }
])

const gorunurAnomaliler = computed(() => gorunurFiltre(anomaliler.value, {
  durum: filtreDurum.value,
  seviye: filtreSeviye.value,
  tur: filtreTur.value,
  q: filtreQ.value,
  gizlenenleriGoster: gizlenenleriGoster.value
}))

const seciliAnomalie = computed(() => (
  anomaliler.value.find((a) => a.id === seciliId.value) || null
))

const filtreAktif = computed(() => (
  filtreDurum.value !== 'TUMU'
  || filtreSeviye.value !== 'TUMU'
  || filtreTur.value !== 'TUMU'
  || !!filtreQ.value.trim()
  || gizlenenleriGoster.value
))

const ilkHata = computed(() => !!hata.value && anomaliler.value.length === 0)

const bosAltMetin = computed(() => (
  sonTarama.value
    ? `${t('anomaliler.sonTarama')}: ${formatTarihSaat(sonTarama.value)}`
    : t('anomaliler.bosAciklama')
))

const cipAktif = (deger) => {
  if (deger === 'ACIK') return filtreDurum.value === 'ACIK'
  if (deger === 'INCELENDI') return filtreDurum.value === 'INCELENDI'
  if (deger === 'YOK_SAYILDI') return filtreDurum.value === 'YOK_SAYILDI'
  if (deger === 'YUKSEK') return filtreSeviye.value === 'YUKSEK'
  return false
}

const cipTikla = (deger) => {
  if (deger === 'YUKSEK') {
    filtreSeviye.value = filtreSeviye.value === 'YUKSEK' ? 'TUMU' : 'YUKSEK'
    return
  }
  if (deger === 'ACIK' || deger === 'INCELENDI') {
    filtreDurum.value = filtreDurum.value === deger ? 'TUMU' : deger
    return
  }
  if (deger === 'YOK_SAYILDI') {
    if (filtreDurum.value === 'YOK_SAYILDI') {
      filtreDurum.value = 'TUMU'
      gizlenenleriGoster.value = false
    } else {
      filtreDurum.value = 'YOK_SAYILDI'
      gizlenenleriGoster.value = true
    }
  }
}

const filtreTemizle = () => {
  filtreDurum.value = 'TUMU'
  filtreSeviye.value = 'TUMU'
  filtreTur.value = 'TUMU'
  filtreQ.value = ''
  gizlenenleriGoster.value = false
}

const anomalileriYukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  hataTipi.value = 'genel'
  try {
    const res = await anomaliAPI.tara()
    anomaliler.value = Array.isArray(res.data) ? res.data : []
    sonTarama.value = new Date()
  } catch (err) {
    hataTipi.value = err?.response?.status === 403 ? 'yetki' : 'genel'
    hata.value = hataTipi.value === 'yetki'
      ? t('anomaliler.yetkiAciklama')
      : (err?.response?.data?.message || t('anomaliler.hataAciklama'))
  } finally {
    yukleniyor.value = false
  }
}

const detayAc = (item) => {
  seciliId.value = item.id
  detayAcik.value = true
}

const kaynakGit = (item) => {
  if (!item?.ilgiliKayitNo) return
  detayAcik.value = false
  router.push({ name: 'Faturalar', query: { no: item.ilgiliKayitNo } })
}

const durumGuncelle = async (item, durum, sebep = null) => {
  if (!item?.id) return false
  durumIslemde.value = true
  try {
    await anomaliAPI.durumGuncelle(item.id, durum, sebep)
    const index = anomaliler.value.findIndex((a) => a.id === item.id)
    if (index >= 0) {
      anomaliler.value[index] = {
        ...anomaliler.value[index],
        durum: durum === 'ACIK' ? null : durum,
        durumSebebi: durum === 'ACIK' ? null : (sebep || null)
      }
    }
    toast.basarili(t('anomaliler.durumGuncellendi'))
    return true
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('anomaliler.durumHata'))
    return false
  } finally {
    durumIslemde.value = false
  }
}

const incelendiYap = async (item) => {
  await durumGuncelle(item, 'INCELENDI')
}

const geriAl = async (item) => {
  await durumGuncelle(item, 'ACIK')
}

const yokSayAc = (item) => {
  yokSayHedefi.value = item
  yokSaySebep.value = ''
  yokSayHata.value = ''
  yokSayDialogAcik.value = true
}

const yokSayOnayla = async () => {
  const sebep = yokSaySebep.value.trim()
  if (!sebep) {
    yokSayHata.value = t('anomaliler.sebepZorunlu')
    return
  }
  const ok = await durumGuncelle(yokSayHedefi.value, 'YOK_SAYILDI', sebep)
  if (ok) {
    yokSayDialogAcik.value = false
    yokSayHedefi.value = null
    yokSaySebep.value = ''
  }
}

const excelParams = () => {
  const params = {}
  if (filtreSeviye.value !== 'TUMU') params.seviye = filtreSeviye.value
  if (filtreTur.value !== 'TUMU') params.tur = filtreTur.value
  if (filtreQ.value.trim()) params.q = filtreQ.value.trim()
  return params
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const res = await excelAPI.anomaliler(excelParams())
    const url = window.URL.createObjectURL(
      new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    )
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `anomaliler-${new Date().toISOString().slice(0, 10)}.xlsx`)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toast.basarili(t('anomaliler.excelIndirildi'))
  } catch {
    toast.hata(t('anomaliler.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}

onMounted(anomalileriYukle)
</script>

<style scoped>
.anomaliler-page {
  --anomali-dokunma: calc(44px / var(--uyg-olcek));
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.anomaliler-page :deep(.page-header-actions .p-button) {
  min-height: var(--anomali-dokunma);
}
/* Beyaz metin acik teal uzerinde 2.48:1 kaliyordu; koyu marka tonu AA saglar. */
.anomaliler-page :deep(.anomali-yeniden-tara) {
  background: #115e59 !important;
  border-color: #115e59 !important;
  color: var(--white) !important;
}
.anomaliler-page :deep(.anomali-yeniden-tara:hover) {
  background: #0b4f4a !important;
  border-color: #0b4f4a !important;
}
.anomali-ozet {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}
.anomali-ozet-cip {
  display: flex;
  align-items: center;
  gap: 7px;
  min-height: var(--anomali-dokunma);
  padding: 7px 11px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  font: inherit;
  font-size: var(--font-md);
  cursor: pointer;
  text-align: left;
  transition: border-color var(--dur-fast) var(--ease-standard), background var(--dur-fast) var(--ease-standard);
}
.anomali-ozet-cip:hover {
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.anomali-ozet-cip:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-ozet-cip i {
  font-size: 13px;
  color: var(--text-muted);
}
.anomali-ozet-etiket {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.anomali-ozet-deger {
  margin-left: auto;
  font-size: var(--font-xl);
  font-weight: var(--weight-bold);
  color: var(--text-primary);
  line-height: 1;
}
.anomali-ozet-cip--yuksek i {
  color: var(--danger-on-soft);
}
.anomali-ozet-cip--incelendi i {
  color: var(--info-on-soft);
}
.anomali-ozet-cip--gizlendi i {
  color: var(--text-muted);
}
.anomali-ozet-cip--aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.anomali-ozet-cip--aktif i {
  color: var(--accent-text);
}
.anomali-filtreler {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  flex-wrap: wrap;
}
.anomali-arama {
  flex: 1 1 240px;
  min-width: 180px;
  max-width: 420px;
}
.anomali-filtreler :deep(.p-inputtext) {
  min-height: var(--anomali-dokunma);
}
.anomali-filtre-grup {
  display: flex;
  flex-direction: column;
  gap: 3px;
  width: 150px;
  min-width: 0;
}
.anomali-filtre-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  letter-spacing: 0.02em;
}
.anomali-filtre-secim {
  width: 100%;
}
.anomali-filtreler :deep(.p-select) {
  width: 100%;
  min-height: var(--anomali-dokunma);
}
.anomali-gizle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: var(--anomali-dokunma);
  font-size: var(--font-md);
  color: var(--text-secondary);
  cursor: pointer;
}
.anomali-filtre-temizle {
  min-height: var(--anomali-dokunma);
}
.anomali-liste-baslik {
  margin: 0;
}
.anomali-liste {
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  overflow: hidden;
}
.anomali-liste-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 11px 14px;
  border-bottom: 1px solid var(--border);
}
.anomali-liste-adi {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.anomali-liste-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.anomali-son-tarama {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
.anomali-kayit-sayisi {
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.anomali-tablo-sarmal {
  overflow-x: auto;
}
.anomali-tablo {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
}
.anomali-tablo th {
  padding: 9px 14px;
  text-align: left;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  letter-spacing: 0.02em;
  color: var(--text-muted);
  background: var(--bg-muted);
  border-bottom: 1px solid var(--border);
}
.anomali-tablo td {
  padding: 11px 14px;
  font-size: var(--font-lg);
  color: var(--text-secondary);
  border-bottom: 1px solid var(--border);
  vertical-align: middle;
}
.anomali-tablo tbody tr:last-child td {
  border-bottom: 0;
}
.anomali-satir {
  cursor: pointer;
}
.anomali-satir:hover td,
.anomali-satir:focus-visible td {
  background: var(--bg-muted);
}
.anomali-satir:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-satir--gizlendi td {
  color: var(--text-muted);
}
.anomali-hucre-bulgu {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.anomali-baslik-grup {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.anomali-baslik {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.anomali-alt {
  display: block;
  font-size: var(--font-sm);
  color: var(--text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.anomali-mobil-kaynak {
  display: none;
}
.anomali-rozet,
.anomali-durum {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
  min-height: 24px;
  padding: 3px 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  line-height: 1.2;
  white-space: nowrap;
}
.anomali-rozet-nokta {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.anomali-rozet--yuksek {
  color: var(--danger-on-soft);
  background: var(--danger-soft);
  border-color: var(--danger-border);
}
.anomali-rozet--orta {
  color: var(--warning-on-soft);
  background: var(--warning-soft);
  border-color: var(--warning-border);
}
.anomali-rozet--dusuk {
  color: var(--info-on-soft);
  background: var(--info-soft);
  border-color: var(--info-border);
}
.anomali-durum--acik {
  color: var(--warning-on-soft);
  background: var(--warning-soft);
  border-color: var(--warning-border);
}
.anomali-durum--incelendi {
  color: var(--info-on-soft);
  background: var(--info-soft);
  border-color: var(--info-border);
}
.anomali-durum--gizlendi {
  color: var(--text-secondary);
  background: var(--bg-muted);
}
.anomali-col-kaynak {
  width: 16%;
}
.anomali-col-tarih {
  width: 13%;
  white-space: nowrap;
}
.anomali-col-islem {
  width: 74px;
  text-align: right;
}
.anomali-ac {
  display: inline-flex;
  align-items: center;
  justify-content: flex-end;
  gap: 5px;
  min-height: var(--anomali-dokunma);
  min-width: var(--anomali-dokunma);
  padding: 0 4px;
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--accent-text);
  font: inherit;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
}
.anomali-ac:hover {
  background: var(--accent-soft);
}
.anomali-ac:focus-visible {
  outline: 2px solid var(--accent-border);
  outline-offset: -2px;
}
.anomali-iskelet {
  padding: 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
}
.anomali-hata {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  padding: 14px 16px;
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-lg);
  background: var(--danger-soft);
}
.anomali-hata-ikon {
  font-size: 20px;
  color: var(--danger-on-soft);
}
.anomali-hata-metin {
  flex: 1 1 240px;
  min-width: 0;
}
.anomali-hata-baslik {
  margin: 0 0 2px;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.anomali-hata p {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}
.anomali-hata--satir {
  padding: 10px 14px;
}
.anomali-sebep-icerik {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.anomali-sebep-aciklama {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-lg);
  line-height: 1.5;
}
.anomali-sebep-bulgu {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
}
.anomali-sebep-bulgu i {
  color: var(--warning-on-soft);
}
.anomali-sebep-etiket {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.anomali-sebep-hata {
  margin: 0;
  color: var(--danger-on-soft);
  font-size: var(--font-md);
}
.anomali-sebep-aksiyon {
  min-height: calc(44px / var(--uyg-olcek));
}
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
@media (max-width: 900px) {
  .anomali-tablo .anomali-col-kaynak {
    display: none;
  }
  .anomali-col-tarih {
    width: 96px;
  }
}
@media (max-width: 768px) {
  .anomaliler-page {
    gap: 10px;
  }
  .anomali-ozet {
    gap: 6px;
  }
  .anomali-ozet-cip {
    gap: 4px;
    padding: 6px 8px;
    font-size: var(--font-sm);
  }
  .anomali-ozet-cip i {
    display: none;
  }
  .anomali-ozet-deger {
    font-size: var(--font-lg);
  }
  .anomali-filtreler {
    gap: 6px;
  }
  .anomali-arama {
    flex: 1 1 100%;
    max-width: none;
  }
  .anomali-filtre-grup {
    flex: 1 1 30%;
    width: auto;
    min-width: 0;
  }
  .anomali-filtre-secim {
    width: 100%;
  }
  .anomali-gizle {
    flex: 1 1 100%;
  }
  .anomali-filtre-temizle {
    flex: 0 0 auto;
  }
  .anomali-liste-ust {
    padding: 9px 12px;
  }
  .anomali-tablo,
  .anomali-tablo tbody,
  .anomali-tablo tr,
  .anomali-tablo td {
    display: block;
    width: 100%;
  }
  .anomali-tablo thead {
    display: none;
  }
  .anomali-tablo tr {
    position: relative;
    padding: 10px 12px 10px 14px;
    border-bottom: 1px solid var(--border);
  }
  .anomali-tablo tbody tr:last-child {
    border-bottom: 0;
  }
  .anomali-tablo td {
    padding: 0;
    border: 0;
  }
  .anomali-tablo .anomali-hucre-bulgu {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    padding-right: 54px;
  }
  .anomali-baslik-grup {
    flex: 1;
    min-width: 0;
  }
  .anomali-rozet {
    margin-top: 1px;
  }
  .anomali-baslik {
    white-space: normal;
  }
  .anomali-alt {
    white-space: normal;
  }
  .anomali-mobil-kaynak {
    display: inline;
  }
  .anomali-tablo .anomali-col-tarih {
    display: none;
  }
  .anomali-tablo td:nth-child(4) {
    margin-top: 7px;
    padding-left: 0;
  }
  .anomali-tablo td:nth-child(4) .anomali-durum {
    min-height: 22px;
  }
  .anomali-tablo .anomali-ac {
    position: absolute;
    top: 50%;
    right: 4px;
    transform: translateY(-50%);
    min-width: var(--anomali-dokunma);
  }
  .anomali-tablo .anomali-ac span {
    display: none;
  }
}
@media (prefers-reduced-motion: reduce) {
  .anomali-ozet-cip {
    transition: none;
  }
}
</style>
