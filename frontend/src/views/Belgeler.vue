<template>
  <div class="belgeler-sayfasi">
    <PageHeader
      :title="t('belgeler.title')"
      icon="pi pi-folder-open"
    >
      <template #actions>
        <Button
          :label="t('belgeler.belgeYukle')"
          icon="pi pi-upload"
          @click="yukleDialog = true"
        />
      </template>
    </PageHeader>

    <div
      v-if="yukleniyor && !liste.length"
      class="belgeler-iskelet"
      role="status"
      :aria-label="t('common.loading')"
    >
      <SkeletonLoader
        :count="6"
        height="44px"
      />
    </div>

    <div
      v-else
      class="table-container"
    >
      <DataTable
        :value="liste"
        lazy
        paginator
        :rows="sayfaBoyutu"
        :first="sayfa * sayfaBoyutu"
        :total-records="toplamKayit"
        :loading="yukleniyor"
        paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport"
        :current-page-report-template="'{totalRecords} ' + $t('common.recordsWord') + ' · {first}-{last}'"
        striped-rows
        @page="sayfaDegisti"
      >
        <template #empty>
          <EmptyState
            v-if="!yukleniyor"
            icon="pi pi-folder-open"
            illustrasyon="liste"
            :message="t('belgeler.bos')"
          />
        </template>
        <Column
          field="dosyaAdi"
          :header="t('belgeler.dosya')"
        >
          <template #body="{ data }">
            <div class="dosya-ad">
              <i :class="dosyaIkon(data.dosyaAdi)" />
              <span>{{ data.dosyaAdi }}</span>
            </div>
          </template>
        </Column>
        <Column
          field="entityAdi"
          :header="t('belgeler.bagliKayit')"
        />
        <Column
          field="olusturmaTarihi"
          :header="t('common.date')"
        >
          <template #body="{ data }">
            {{ formatTarihSaat(data.olusturmaTarihi, '-') }}
          </template>
        </Column>
        <Column
          :header="t('belgeler.islem')"
          style="width: 180px"
        >
          <template #body="{ data }">
            <Button
              icon="pi pi-eye"
              class="p-button-rounded p-button-text"
              :title="t('belgeler.onizle')"
              @click="onizle(data)"
            />
            <Button
              icon="pi pi-download"
              class="p-button-rounded p-button-text"
              :title="t('belgeler.indir')"
              @click="indir(data)"
            />
            <Button
              icon="pi pi-trash"
              class="p-button-rounded p-button-text p-button-danger"
              :title="t('common.delete')"
              @click="sil(data)"
            />
          </template>
        </Column>
      </DataTable>
    </div>

    <AppDialog
      v-model:visible="yukleDialog"
      :header="t('belgeler.belgeYukle')"
      modal
      size="xs"
    >
      <div class="form-grup">
        <label>{{ t('belgeler.bagliKayitTuru') }}</label>
        <InputText
          v-model="yukleForm.entityAdi"
          :placeholder="t('belgeler.bagliKayitTuruPlaceholder')"
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label>{{ t('belgeler.kayitId') }}</label>
        <InputNumber
          v-model="yukleForm.entityId"
          :placeholder="t('belgeler.kayitIdPlaceholder')"
          class="w-full"
        />
      </div>
      <div class="form-grup">
        <label>{{ t('belgeler.dosya') }}</label>
        <input
          type="file"
          class="w-full"
          @change="dosyaSec"
        >
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="yukleDialog = false"
        />
        <Button
          :label="t('belgeler.yukle')"
          icon="pi pi-upload"
          :loading="yukleniyor"
          @click="yukle"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="onizleDialog"
      :header="onizleBelge?.dosyaAdi"
      modal
      size="md"
    >
      <div
        v-if="resimMi(onizleBelge?.dosyaAdi)"
        class="onizle-resim"
      >
        <img
          :src="onizleUrl"
          :alt="t('belgeler.onizle')"
        >
      </div>
      <div
        v-else
        class="onizle-yok"
      >
        <i
          class="pi pi-file"
          style="font-size: var(--font-40)"
        />
        <p>{{ t('belgeler.onizlemeYok') }}</p>
        <Button
          :label="t('belgeler.indir')"
          icon="pi pi-download"
          @click="onizleBelge && indir(onizleBelge)"
        />
      </div>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { belgeAPI } from '../api/index.js'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import SkeletonLoader from '../components/SkeletonLoader.vue'
import { formatTarihSaat } from '../utils/format.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const liste = ref([])
const yukleniyor = ref(false)
const sayfa = ref(0)
const sayfaBoyutu = ref(25)
const toplamKayit = ref(0)
const yukleDialog = ref(false)
const onizleDialog = ref(false)
const onizleBelge = ref(null)
const onizleUrl = ref('')
const yukleForm = ref({ entityAdi: '', entityId: null, file: null })

const resimUzantilar = ['.jpg', '.jpeg', '.png', '.gif', '.webp', '.bmp']

const resimMi = (ad) => !!ad && resimUzantilar.some((u) => ad.toLowerCase().endsWith(u))

const dosyaIkon = (ad) => {
  if (resimMi(ad)) return 'pi pi-image'
  if (ad?.toLowerCase().endsWith('.pdf')) return 'pi pi-file-pdf'
  return 'pi pi-file'
}

const yukle = async () => {
  if (!yukleForm.value.file) {
    toastBildirim.uyari(t('belgeler.dosyaSecin'))
    return
  }
  yukleniyor.value = true
  try {
    await belgeAPI.yukle(yukleForm.value.entityAdi || t('belgeler.genel'), yukleForm.value.entityId || 0, yukleForm.value.file)
    toastBildirim.basarili(t('belgeler.yuklendi'))
    yukleDialog.value = false
    yukleForm.value = { entityAdi: '', entityId: null, file: null }
    await yukleListe()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('belgeler.yuklenemedi'))
  }
  yukleniyor.value = false
}

const dosyaSec = (e) => {
  yukleForm.value.file = e.target.files[0]
}

// Sunucu tarafli sayfalama: yalnizca gorunen sayfa cekilir.
const yukleListe = async (yeniSayfa = sayfa.value, yeniBoyut = sayfaBoyutu.value) => {
  if (typeof yeniSayfa !== 'number') yeniSayfa = sayfa.value
  if (typeof yeniBoyut !== 'number') yeniBoyut = sayfaBoyutu.value
  yukleniyor.value = true
  try {
    const r = await belgeAPI.tumBelgeler({ page: yeniSayfa, size: yeniBoyut })
    liste.value = r.data?.content || r.data || []
    toplamKayit.value = r.data?.totalElements ?? liste.value.length
    sayfa.value = yeniSayfa
    sayfaBoyutu.value = yeniBoyut
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('belgeler.listelenemedi'))
  }
  yukleniyor.value = false
}

const sayfaDegisti = (e) => yukleListe(e.page, e.rows)

const indir = async (belge) => {
  const dosyaAdi = belge.url ? belge.url.split('/').pop() : null
  if (!dosyaAdi) return
  try {
    const r = await belgeAPI.indir(dosyaAdi)
    const url = window.URL.createObjectURL(new Blob([r.data]))
    const a = document.createElement('a')
    a.href = url
    a.download = belge.dosyaAdi || dosyaAdi
    a.click()
    window.URL.revokeObjectURL(url)
  } catch (err) {
    toastBildirim.hata(t('belgeler.indirmeBasarisiz'))
  }
}

const onizle = async (belge) => {
  onizleBelge.value = belge
  const dosyaAdi = belge.url ? belge.url.split('/').pop() : null
  if (dosyaAdi && resimMi(belge.dosyaAdi)) {
    const r = await belgeAPI.indir(dosyaAdi)
    onizleUrl.value = window.URL.createObjectURL(new Blob([r.data]))
  }
  onizleDialog.value = true
}

const sil = (belge) => {
  confirm.require({
    message: t('belgeler.silinsinMi', { ad: belge.dosyaAdi }),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await belgeAPI.sil(belge.id)
        toastBildirim.basarili(t('belgeler.silindi'))
        await yukleListe()
      } catch (err) {
        toastBildirim.hata(t('belgeler.silmeBasarisiz'))
      }
    },
    reject: () => {}
  })
}

onMounted(yukleListe)
</script>

<style scoped>
.belgeler-sayfasi {
  padding: 0;
}
.table-container {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--elev-1);
}
.belgeler-iskelet {
  padding: var(--space-4);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}
.dosya-ad {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}
.form-grup {
  margin-bottom: var(--space-5);
}
.form-grup label {
  display: block;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  margin-bottom: var(--space-2);
}
.w-full {
  width: 100%;
}
.onizle-resim {
  text-align: center;
}
.onizle-resim img {
  max-width: 100%;
  max-height: 500px;
  border-radius: var(--radius-md);
}
.onizle-yok {
  text-align: center;
  padding: var(--space-8);
  color: var(--text-secondary);
}
</style>
