<template>
  <div class="yedekler-container">
    <PageHeader
      :title="t('yedekler.title')"
      icon="pi pi-save"
    >
      <template #actions>
        <div class="header-islem">
          <Tag
            v-if="klasorAdi"
            :value="klasorAdi"
            icon="pi pi-folder"
            severity="info"
            class="klasor-etiket"
          />
          <Button
            v-if="destekleniyor"
            :label="klasorAdi ? t('yedekler.klasorDegistir') : t('yedekler.klasorSec')"
            icon="pi pi-folder-open"
            class="p-button-sm p-button-outlined"
            @click="klasorSecHandler"
          />
          <Button
            v-if="klasorAdi"
            icon="pi pi-times"
            class="p-button-sm p-button-outlined p-button-secondary"
            :title="t('yedekler.klasoruUnut')"
            :aria-label="t('yedekler.klasoruUnut')"
            @click="klasoruUnut"
          />
          <Select
            v-model="yedekTipi"
            :options="tipler"
            option-label="label"
            option-value="value"
            class="tip-select"
          />
          <Button
            :label="t('yedekler.yedekAl')"
            icon="pi pi-plus-circle"
            :loading="yedekAliniyor"
            @click="manuelYedek"
          />
        </div>
      </template>
    </PageHeader>

    <div
      v-if="destekleniyor"
      class="klasor-satir"
    >
      <div
        v-if="klasorAdi"
        class="klasor-tercih"
      >
        <Checkbox
          v-model="manuelSonraKlasore"
          binary
          input-id="manuelSonraKlasore"
        />
        <label for="manuelSonraKlasore">{{ t('yedekler.manuelSonraKlasore') }}</label>
      </div>
      <small class="klasor-not">{{ t('yedekler.klasorNotu') }}</small>
    </div>

    <Message
      v-if="!destekleniyor"
      severity="info"
      :closable="false"
    >
      {{ t('yedekler.klasorDesteklenmiyor') }}
    </Message>

    <ConfirmDialog />

    <AppDialog
      v-model:visible="geriYukleDialog"
      :header="t('yedekler.geriYuklemeOnayi')"
      modal
      size="xs"
      :closable="!geriYuklemeSuruyor"
    >
      <Message
        severity="warn"
        :closable="false"
        class="geri-yukle-uyari"
      >
        {{ t('yedekler.geriYuklemeOnayMesaj', { ad: geriYuklenecekDosya }) }}
      </Message>
      <div class="geri-yukle-form">
        <label for="geriYukleSifre">{{ t('yedekler.sifreDogrula') }}</label>
        <Password
          v-model="geriYukleSifre"
          input-id="geriYukleSifre"
          :feedback="false"
          toggle-mask
          class="geri-yukle-sifre"
          :disabled="geriYuklemeSuruyor"
          @keyup.enter="geriYuklemeyiOnayla"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          class="p-button-text"
          :disabled="geriYuklemeSuruyor"
          @click="geriYukleDialog = false"
        />
        <Button
          :label="t('yedekler.evetGeriYukle')"
          icon="pi pi-upload"
          class="p-button-warning"
          :loading="geriYuklemeSuruyor"
          @click="geriYuklemeyiOnayla"
        />
      </template>
    </AppDialog>

    <Message
      v-if="hata"
      severity="error"
      :closable="true"
      @close="hata = ''"
    >
      {{ hata }}
    </Message>
    <Message
      v-if="basari"
      severity="success"
      :closable="true"
      @close="basari = ''"
    >
      {{ basari }}
    </Message>

    <Card class="dogrulama-kart">
      <template #title>
        <div class="baslik-satir">
          <span>
            <i
              class="pi pi-shield"
            />{{ t('yedekler.yedekDogrulama') }}
          </span>
          <Button
            :label="t('yedekler.tatbikatYap')"
            icon="pi pi-play"
            class="p-button-sm p-button-outlined"
            :loading="tatbikatSuruyor"
            @click="tatbikatYap"
          />
          <Button
            icon="pi pi-refresh"
            :aria-label="$t('common.refresh')"
            class="p-button-sm p-button-text"
            @click="dogrulamaYukle"
          />
        </div>
      </template>
      <template #content>
        <div class="dogrulama-icerik">
          <Tag
            :value="dogrulama.durum || t('yedekler.kontrolEdiliyor')"
            :severity="dogrulamaSeverity(dogrulama.durum)"
          />
          <span
            v-if="dogrulama.sonYedek"
            class="dogrulama-detay"
          >
            {{ t('yedekler.sonYedek') }}: <strong>{{ dogrulama.sonYedek }}</strong>
            <template v-if="dogrulama.yasSaat != null"> · {{ t('yedekler.saatOnce', { n: dogrulama.yasSaat }) }}</template>
            <template v-if="dogrulama.butunluk === false"> · <strong style="color: var(--red-500)">{{ t('yedekler.butunlukHatasi') }}</strong></template>
          </span>
          <span
            v-else-if="dogrulama.mesaj"
            class="dogrulama-detay"
          >
            {{ dogrulama.mesaj }}
          </span>
        </div>
        <Message
          v-if="tatbikatSonuc"
          :severity="tatbikatSonuc.durum === 'BASARILI' ? 'success' : 'error'"
          :closable="false"
          class="tatbikat-sonuc"
        >
          {{ tatbikatSonuc.durum === 'BASARILI' ? tatbikatSonuc.mesaj : tatbikatSonuc.hata }}
          <template v-if="tatbikatSonuc.durum === 'BASARILI' && tatbikatSonuc.filename">
            ({{ tatbikatSonuc.filename }})
          </template>
        </Message>
      </template>
    </Card>

    <div class="ozet-grid">
      <Card class="ozet-kart">
        <template #title>
          <i
            class="pi pi-calendar"
            style="margin-right: 8px"
          />{{ t('yedekler.gunluk') }}
        </template>
        <template #content>
          <div class="ozet-satir">
            <span>{{ t('yedekler.adet') }}</span><strong>{{ schedule.counts?.DAILY || 0 }}</strong>
          </div>
          <div class="ozet-satir">
            <span>{{ t('yedekler.saklama') }}</span><strong>{{ t('yedekler.gunSayisi', { n: 30 }) }}</strong>
          </div>
          <div class="ozet-saat">
            <i class="pi pi-clock" /> {{ t('yedekler.herGun') }}
          </div>
        </template>
      </Card>
      <Card class="ozet-kart">
        <template #title>
          <i
            class="pi pi-calendar"
            style="margin-right: 8px"
          />{{ t('yedekler.haftalik') }}
        </template>
        <template #content>
          <div class="ozet-satir">
            <span>{{ t('yedekler.adet') }}</span><strong>{{ schedule.counts?.WEEKLY || 0 }}</strong>
          </div>
          <div class="ozet-satir">
            <span>{{ t('yedekler.saklama') }}</span><strong>{{ t('yedekler.gunSayisi', { n: 180 }) }}</strong>
          </div>
          <div class="ozet-saat">
            <i class="pi pi-clock" /> {{ t('yedekler.pazar') }}
          </div>
        </template>
      </Card>
      <Card class="ozet-kart">
        <template #title>
          <i
            class="pi pi-calendar-plus"
            style="margin-right: 8px"
          />{{ t('yedekler.aylik') }}
        </template>
        <template #content>
          <div class="ozet-satir">
            <span>{{ t('yedekler.adet') }}</span><strong>{{ schedule.counts?.MONTHLY || 0 }}</strong>
          </div>
          <div class="ozet-satir">
            <span>{{ t('yedekler.saklama') }}</span><strong>{{ t('yedekler.gunSayisi', { n: 365 }) }}</strong>
          </div>
          <div class="ozet-saat">
            <i class="pi pi-clock" /> {{ t('yedekler.ayinIlkGunu') }}
          </div>
        </template>
      </Card>
      <Card class="ozet-kart">
        <template #title>
          <i
            class="pi pi-calendar-plus"
            style="margin-right: 8px"
          />{{ t('yedekler.yillik') }}
        </template>
        <template #content>
          <div class="ozet-satir">
            <span>{{ t('yedekler.adet') }}</span><strong>{{ schedule.counts?.YEARLY || 0 }}</strong>
          </div>
          <div class="ozet-satir">
            <span>{{ t('yedekler.saklama') }}</span><strong>{{ t('yedekler.sinirsiz') }}</strong>
          </div>
        </template>
      </Card>
    </div>

    <!-- Bulut Yedekleme (Cloud Storage) Kartı — tam genislik -->
    <Card class="bulut-kart">
      <template #title>
        <div class="bulut-baslik">
          <span><i
            class="pi pi-cloud"
            style="margin-right: 8px; color: var(--blue-500)"
          />{{ t('yedekler.bulutYedekleme') }}</span>
          <Tag
            :value="cloudConfig.encryptionEnabled ? t('yedekler.aesSifreli') : t('yedekler.sifresiz')"
            :severity="cloudConfig.encryptionEnabled ? 'success' : 'warn'"
          />
        </div>
      </template>
      <template #content>
        <div class="bulut-grid">
          <div class="field">
            <label>{{ t('yedekler.bulutSaglayici') }}</label>
            <Select
              v-model="cloudConfig.provider"
              :options="[
                { label: 'S3 uyumlu (SeaweedFS vb.)', value: 'S3' }
              ]"
              option-label="label"
              option-value="value"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('yedekler.hedefDizin') }}</label>
            <InputText
              v-model="cloudConfig.bucketName"
              :placeholder="t('yedekler.hedefDizinPlaceholder')"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('yedekler.bolge') }}</label>
            <InputText
              v-model="cloudConfig.region"
              :placeholder="t('yedekler.bolgePlaceholder')"
              class="w-full"
            />
          </div>
          <div class="field">
            <label for="yedekOtomatikSenkron">{{ t('yedekler.otomatikSenkron') }}</label>
            <ToggleSwitch
              v-model="cloudConfig.autoSync"
              input-id="yedekOtomatikSenkron"
            />
            <small class="alan-aciklama">{{ t('yedekler.otomatikSenkronAciklama') }}</small>
          </div>
          <div class="field">
            <label for="yedekSifrele">{{ t('yedekler.sifrele') }}</label>
            <ToggleSwitch
              v-model="cloudConfig.encryptionEnabled"
              input-id="yedekSifrele"
            />
            <small class="alan-aciklama">{{ t('yedekler.sifreleAciklama') }}</small>
          </div>
          <div class="bulut-aksiyonlar">
            <Button
              :label="t('yedekler.bulutAyarlariKaydet')"
              icon="pi pi-save"
              size="small"
              class="p-button-outlined"
              :loading="cloudKaydediliyor"
              @click="bulutAyarlariKaydet"
            />
            <Button
              :label="t('yedekler.bulutaSenkronize')"
              icon="pi pi-cloud-upload"
              size="small"
              class="p-button-primary"
              :loading="cloudSenkronizeEdiliyor"
              @click="bulutaEsitle(null)"
            />
          </div>
        </div>
      </template>
    </Card>

    <Card class="yedek-listesi">
      <template #title>
        <i
          class="pi pi-list"
          style="margin-right: 8px"
        />{{ t('yedekler.yedekDosyalari') }}
      </template>
      <template #content>
        <DataTable
          :value="yedekler"
          :loading="yedeklerYukleniyor"
          striped-rows
          size="small"
          :rows="10"
          :paginator="yedekler.length > 10"
          sort-field="lastModified"
          :sort-order="-1"
        >
          <template #empty>
            <EmptyState />
          </template>
          <Column
            field="filename"
            :header="t('yedekler.dosyaAdi')"
            sortable
          >
            <template #body="s">
              <i
                class="pi pi-file"
                style="margin-right: 8px; color: var(--blue-500)"
              />{{ s.data.filename }}
            </template>
          </Column>
          <Column
            field="type"
            :header="t('yedekler.tur')"
            sortable
            style="width: 100px"
          >
            <template #body="s">
              <Tag
                :value="typeLabel(s.data.type)"
                :severity="typeSeverity(s.data.type)"
              />
            </template>
          </Column>
          <Column
            field="size"
            :header="t('yedekler.boyut')"
            sortable
            style="width: 100px"
          >
            <template #body="s">
              {{ formatSize(s.data.size) }}
            </template>
          </Column>
          <Column
            field="lastModified"
            :header="t('common.date')"
            sortable
            style="width: 170px"
          >
            <template #body="s">
              {{ formatDate(s.data.lastModified) }}
            </template>
          </Column>
          <Column
            :header="t('yedekler.islem')"
            style="width: 100px"
          >
            <template #body="s">
              <Button
                icon="pi pi-folder-open"
                class="p-button-sm p-button-text p-button-info"
                :title="klasorAdi ? t('yedekler.klasoreKaydet') : t('yedekler.bilgisayaraKaydet')"
                @click="bilgisayaraKaydet(s.data.filename)"
              />
              <Button
                icon="pi pi-download"
                class="p-button-sm p-button-text"
                :title="t('yedekler.indir')"
                @click="indir(s.data.filename)"
              />
              <Button
                icon="pi pi-upload"
                class="p-button-sm p-button-text p-button-warning"
                :title="t('yedekler.geriYukle')"
                @click="geriYukle(s.data.filename)"
              />
              <Button
                icon="pi pi-trash"
                class="p-button-sm p-button-text p-button-danger"
                :title="t('common.delete')"
                @click="sil(s.data.filename)"
              />
            </template>
          </Column>
        </DataTable>
        <div
          v-if="(!yedekler || !yedekler.length) && !yedeklerYukleniyor"
          class="empty-state"
        >
          {{ t('yedekler.yedekYok') }}
        </div>
      </template>
    </Card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useConfirm } from 'primevue/useconfirm'
import { backupAPI } from '../api/index.js'
import { useYedekKlasoru } from '../composables/useYedekKlasoru.js'
import { useI18n } from 'vue-i18n'
import { formatTarihSaat as formatDate } from '../utils/format.js'
import AppDialog from '../components/AppDialog.vue'

const confirm = useConfirm()
const { t } = useI18n()
const { destekleniyor, klasorAdi, klasorSec, klasoruYukle, klasoruUnut, yaz } = useYedekKlasoru()
const manuelSonraKlasore = ref(true)

const tipler = computed(() => [
  { value: 'DAILY', label: t('yedekler.gunluk') },
  { value: 'WEEKLY', label: t('yedekler.haftalik') },
  { value: 'MONTHLY', label: t('yedekler.aylik') },
  { value: 'YEARLY', label: t('yedekler.yillik') }
])

const yedekTipi = ref('DAILY')
const yedekler = ref([])
const yedeklerYukleniyor = ref(false)
const yedekAliniyor = ref(false)
const hata = ref('')
const basari = ref('')
const schedule = ref({})
const dogrulama = ref({})
const tatbikatSonuc = ref(null)
const tatbikatSuruyor = ref(false)
const geriYukleDialog = ref(false)
const geriYuklenecekDosya = ref('')
const geriYukleSifre = ref('')
const geriYuklemeSuruyor = ref(false)

const dogrulamaYukle = async () => {
  try {
    const r = await backupAPI.dogrula()
    dogrulama.value = r.data || {}
  } catch {
    dogrulama.value = {}
  }
}

const tatbikatYap = async () => {
  if (tatbikatSuruyor.value) return
  tatbikatSuruyor.value = true
  tatbikatSonuc.value = null
  try {
    const r = await backupAPI.tatbikat()
    tatbikatSonuc.value = r.data || { durum: 'BASARISIZ', hata: t('yedekler.tatbikatHata') }
  } catch (err) {
    tatbikatSonuc.value = {
      durum: 'BASARISIZ',
      hata: err?.response?.data?.message || err?.message || t('yedekler.tatbikatHata')
    }
  } finally {
    tatbikatSuruyor.value = false
  }
}

const dogrulamaSeverity = (durum) => {
  if (durum === 'OK') return 'success'
  if (durum === 'UYARI') return 'warn'
  if (durum === 'KRITIK') return 'danger'
  return 'info'
}

const typeLabel = (tip) => tipler.value.find((i) => i.value === tip)?.label || tip
const typeSeverity = (t) => {
  if (t === 'DAILY') return 'info'
  if (t === 'WEEKLY') return 'warn'
  if (t === 'MONTHLY') return 'success'
  if (t === 'YEARLY') return 'danger'
  return 'info'
}

const yukle = async () => {
  yedeklerYukleniyor.value = true
  try {
    const [yedekRes, scheduleRes] = await Promise.all([backupAPI.list(), backupAPI.getSchedule()])
    yedekler.value = yedekRes.data || []
    schedule.value = scheduleRes.data || {}
  } catch (err) {
    hata.value = t('yedekler.hataYukleme')
  } finally {
    yedeklerYukleniyor.value = false
  }
}

const manuelYedek = async () => {
  yedekAliniyor.value = true
  hata.value = ''
  basari.value = ''
  try {
    const res = await backupAPI.manual(yedekTipi.value)
    const dosyaAdi = res.data.filename
    if (klasorAdi.value && manuelSonraKlasore.value && dosyaAdi) {
      try {
        const blob = await backupAPI.download(dosyaAdi)
        await yaz(dosyaAdi, new Blob([blob.data]))
        basari.value = t('yedekler.yedekAlindiVeKlasore', { klasor: klasorAdi.value })
      } catch (errYaz) {
        basari.value = res.data.message || t('yedekler.yedekAlindi')
        hata.value = errYaz?.message === 'IZIN_YOK' ? t('yedekler.izinYok') : t('yedekler.klasoreYazilamadi')
      }
    } else {
      basari.value = res.data.message || t('yedekler.yedekAlindi')
    }
    await yukle()
  } catch (err) {
    hata.value = err.response?.data?.message || t('yedekler.yedeklemeBasarisiz')
  } finally {
    yedekAliniyor.value = false
  }
}

const klasorSecHandler = async () => {
  try {
    await klasorSec()
    basari.value = t('yedekler.klasorSecildi', { klasor: klasorAdi.value })
  } catch (err) {
    if (err?.name === 'AbortError') return
    hata.value = err?.message === 'DESTEKLENMIYOR' ? t('yedekler.klasorDesteklenmiyor') : t('yedekler.klasoreYazilamadi')
  }
}

const klasikIndir = (filename, blob) => {
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.URL.revokeObjectURL(url)
}

const bilgisayaraKaydet = async (filename) => {
  try {
    const res = await backupAPI.download(filename)
    const blob = new Blob([res.data])
    if (klasorAdi.value) {
      await yaz(filename, blob)
      basari.value = t('yedekler.klasoreKaydedildi', { ad: filename, klasor: klasorAdi.value })
      return
    }
    if (typeof window.showSaveFilePicker === 'function') {
      const handle = await window.showSaveFilePicker({ suggestedName: filename })
      const writable = await handle.createWritable()
      await writable.write(blob)
      await writable.close()
      basari.value = t('yedekler.kaydedildi')
      return
    }
    klasikIndir(filename, blob)
  } catch (err) {
    if (err?.name === 'AbortError') return
    hata.value = err?.message === 'IZIN_YOK' ? t('yedekler.izinYok') : t('yedekler.dosyaIndirilemedi')
  }
}

const indir = async (filename) => {
  try {
    const res = await backupAPI.download(filename)
    klasikIndir(filename, new Blob([res.data]))
  } catch {
    hata.value = t('yedekler.dosyaIndirilemedi')
  }
}

const sil = (filename) => {
  confirm.require({
    message: t('yedekler.silOnayMesaj', { ad: filename }),
    header: t('yedekler.yedekSil'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await backupAPI.delete(filename)
        basari.value = t('yedekler.silindi', { ad: filename })
        await yukle()
      } catch (err) {
        hata.value = err.response?.data?.message || t('yedekler.silmeBasarisiz')
      }
    }
  })
}

const geriYukle = (filename) => {
  geriYuklenecekDosya.value = filename
  geriYukleSifre.value = ''
  geriYukleDialog.value = true
}

const geriYuklemeyiOnayla = async () => {
  if (!geriYukleSifre.value) {
    hata.value = t('yedekler.sifreGerekli')
    return
  }
  geriYuklemeSuruyor.value = true
  try {
    const res = await backupAPI.restore(geriYuklenecekDosya.value, geriYukleSifre.value)
    basari.value = res.data?.message || t('yedekler.geriYuklemeTamamlandi')
    geriYukleDialog.value = false
    await yukle()
  } catch (err) {
    hata.value = err.response?.data?.message || t('yedekler.geriYuklemeBasarisiz')
  } finally {
    geriYuklemeSuruyor.value = false
  }
}

const formatSize = (bytes) => {
  if (!bytes) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let i = 0
  let size = bytes
  while (size >= 1024 && i < units.length - 1) {
    size /= 1024
    i++
  }
  return size.toFixed(1) + ' ' + units[i]
}

const cloudConfig = ref({
  provider: 'S3',
  bucketName: '',
  region: '',
  autoSync: false,
  encryptionEnabled: false
})
const cloudKaydediliyor = ref(false)
const cloudSenkronizeEdiliyor = ref(false)

const bulutAyarlariYukle = async () => {
  try {
    const r = await backupAPI.getCloudConfig()
    if (r.data) cloudConfig.value = { ...cloudConfig.value, ...r.data }
  } catch {
    /* empty */
  }
}

const bulutAyarlariKaydet = async () => {
  cloudKaydediliyor.value = true
  try {
    await backupAPI.saveCloudConfig(cloudConfig.value)
    basari.value = t('yedekler.bulutAyarlariKaydedildi')
  } catch (err) {
    hata.value = err.response?.data?.message || t('yedekler.bulutAyarlariKaydedilemedi')
  } finally {
    cloudKaydediliyor.value = false
  }
}

const bulutaEsitle = async (filename) => {
  cloudSenkronizeEdiliyor.value = true
  try {
    const res = await backupAPI.syncToCloud(filename)
    basari.value = res.data?.message || t('yedekler.bulutSenkronizasyonBasari')
  } catch (err) {
    hata.value = err.response?.data?.message || t('yedekler.bulutSenkronizasyonBasarisiz')
  } finally {
    cloudSenkronizeEdiliyor.value = false
  }
}

onMounted(() => {
  yukle()
  bulutAyarlariYukle()
  dogrulamaYukle()
  klasoruYukle()
})
</script>

<style scoped>
.yedekler-container {
  padding: 0;
}
.dogrulama-kart {
  margin-bottom: 16px;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
}
.baslik-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  width: 100%;
}
.baslik-satir > span {
  display: inline-flex;
  align-items: center;
  min-width: 0;
}
.baslik-satir > span i {
  margin-right: 8px;
}
.dogrulama-icerik {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.dogrulama-detay {
  color: var(--text-secondary);
  font-size: var(--font-r-0900);
}
.bulut-kart {
  margin-bottom: 24px;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
}
.bulut-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: var(--font-16);
}
.bulut-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(220px, 100%), 1fr));
  gap: 16px;
  align-items: flex-end;
}
.bulut-aksiyonlar {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.field label {
  font-size: var(--font-xs);
  font-weight: 600;
  color: var(--text-muted);
}
.alan-aciklama {
  font-size: var(--font-xs);
  color: var(--text-muted);
  line-height: 1.3;
}
.w-full {
  width: 100%;
}
.header-islem {
  display: flex;
  align-items: center;
  gap: 10px;
}
.tip-select {
  width: 140px;
}
.tip-select :deep(.p-select) {
  min-height: 40px;
}

.klasor-etiket {
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
}
.klasor-satir {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: -8px 0 20px;
}
.klasor-tercih {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.klasor-not {
  font-size: var(--font-xs);
  color: var(--text-muted);
  line-height: 1.4;
}

.ozet-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 24px;
}
.ozet-kart .p-card-title {
  font-size: var(--font-lg) !important;
}
.ozet-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 6px 0;
  border-bottom: 1px solid var(--border);
  font-size: var(--font-md);
}
.ozet-satir:last-of-type {
  border-bottom: none;
}
.ozet-satir strong {
  font-weight: 600;
}
.ozet-saat {
  font-size: var(--font-xs);
  color: var(--text-muted);
  margin-top: 6px;
}
.ozet-saat i {
  margin-right: 4px;
}

.empty-state {
  text-align: center;
  padding: 40px;
  color: var(--text-muted);
  font-size: var(--font-lg);
}

.geri-yukle-uyari {
  margin-bottom: 16px;
  min-width: 0;
}
/* Uzun yedek dosya adi bosluksuz oldugu icin dar ekranda mesaj kutusunu
   sisiriyordu; metni kirilabilir yap (yatay tasma yok). */
.geri-yukle-uyari :deep(.p-message-content) {
  min-width: 0;
}
.geri-yukle-uyari :deep(.p-message-text) {
  overflow-wrap: anywhere;
}
.geri-yukle-form {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.geri-yukle-form label {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-muted);
}
.geri-yukle-sifre {
  width: 100%;
}
.geri-yukle-sifre :deep(input) {
  width: 100%;
}

@media (max-width: 900px) {
  .ozet-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 500px) {
  .ozet-grid {
    grid-template-columns: 1fr;
  }
}
</style>
