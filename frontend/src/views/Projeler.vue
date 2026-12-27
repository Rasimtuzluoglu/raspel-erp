<template>
  <Toast />
  <div class="proje-sayfasi">
    <PageHeader :title="t('projeler.title')">
      <template #actions>
        <Button
          :label="t('projeler.yeniProje')"
          icon="pi pi-plus"
          @click="dialogAc()"
        />
      </template>
    </PageHeader>

    <DataTable
      :value="list"
      striped-rows
      :loading="yukleniyor"
      :expanded-row-keys="expanded"
      data-key="id"
      @row-expand="rowExpand"
      @row-collapse="rowCollapse"
    >
      <Column
        :expander="true"
        style="width: 40px"
      />
      <Column
        field="ad"
        :header="t('projeler.projeAdi')"
        sortable
      />
      <Column
        field="sorumlu"
        :header="t('projeler.sorumlu')"
      />
      <Column
        field="baslangic"
        :header="t('projeler.baslangic')"
      />
      <Column
        field="bitis"
        :header="t('projeler.bitis')"
      />
      <Column
        field="durum"
        :header="t('common.status')"
      >
        <template #body="{ data }">
          <Tag
            :value="durumLabel(data.durum, t)"
            :severity="data.durum === 'TAMAMLANDI' ? 'success' : data.durum === 'IPTAL' ? 'danger' : 'info'"
          />
        </template>
      </Column>
      <Column
        :header="t('projeler.islem')"
        style="width: 120px"
      >
        <template #body="{ data }">
          <Button
            v-if="data.durum === 'DEVAM_EDIYOR'"
            icon="pi pi-check-circle"
            class="p-button-rounded p-button-text p-button-success"
            :title="t('projeler.tamamla')"
            @click="durumGuncelle(data, 'TAMAMLANDI')"
          />
          <!--
              REDTEAM/Faz3.1: `v-permission="'SISTEM_DELETE'"` satiri ETIKET
              DISINDA kalmisti -> Vue metin dugumu olarak derleyip ekrana
              basiyordu. Ayrica yanlis kod: backend `ProjeController:76`
              `hasRole('ADMIN')` istiyor.
            -->
          <Button
            v-if="authStore.isAdmin"
            icon="pi pi-trash"
            :aria-label="$t('common.delete')"
            class="p-button-rounded p-button-text"
            @click="sil(data)"
          />
        </template>
      </Column>
      <template #expansion="{ data }">
        <div class="gorevler">
          <div class="gorev-baslik">
            <h3>{{ t('projeler.gorevler') }}</h3>
            <Button
              :label="t('projeler.gorevEkle')"
              icon="pi pi-plus"
              size="small"
              @click="gorevDialogAc(data)"
            />
          </div>
          <DataTable
            :value="data.gorevler || []"
            striped-rows
            size="small"
          >
            <template #empty>
              <EmptyState />
            </template>
            <Column
              field="ad"
              :header="t('projeler.gorev')"
            />
            <Column
              field="atanan"
              :header="t('projeler.atanan')"
            />
            <Column
              field="baslangic"
              :header="t('projeler.baslangic')"
            />
            <Column
              field="bitis"
              :header="t('projeler.bitis')"
            />
            <Column
              field="durum"
              :header="t('common.status')"
            >
              <template #body="{ data: g }">
                <Tag
                  :value="durumLabel(g.durum, t)"
                  :severity="g.durum === 'TAMAMLANDI' ? 'success' : g.durum === 'DEVAM_EDIYOR' ? 'info' : 'warn'"
                />
              </template>
            </Column>
            <Column
              :header="t('projeler.islem')"
              style="width: 80px"
            >
              <template #body="{ data: g }">
                <Button
                  v-if="g.durum !== 'TAMAMLANDI'"
                  icon="pi pi-check"
                  class="p-button-rounded p-button-text p-button-success"
                  size="small"
                  :title="t('projeler.tamamla')"
                  @click="gorevTamamla(g)"
                />
              </template>
            </Column>
          </DataTable>
        </div>
      </template>
    </DataTable>

    <EmptyState
      v-if="!yukleniyor && list.length === 0"
      :message="t('projeler.empty')"
      :sub-message="t('projeler.emptyHint')"
      icon="pi pi-folder"
      :action-label="t('projeler.yeniProje')"
      action-icon="pi pi-plus"
      @action="dialogAc()"
    />

    <AppDialog
      v-model:visible="dialog"
      :header="t('projeler.yeniProje')"
      modal
      size="sm"
    >
      <div class="form-grid">
        <div class="field">
          <label>{{ t('projeler.projeAdiZorunlu') }}</label><InputText
            v-model="form.ad"
            class="w-full"
          />
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('projeler.sorumlu') }}</label><InputText
              v-model="form.sorumlu"
              class="w-full"
            />
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('projeler.baslangic') }}</label><DatePicker
              v-model="form.baslangic"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('projeler.bitis') }}</label><DatePicker
              v-model="form.bitis"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
        </div>
        <div class="field">
          <label>{{ t('common.description') }}</label><Textarea
            v-model="form.aciklama"
            rows="3"
            class="w-full"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="dialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          @click="kaydet"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="gorevDialog"
      :header="t('projeler.gorevEkle')"
      modal
      size="xs"
    >
      <div class="form-grid">
        <div class="field">
          <label>{{ t('projeler.gorevAdiZorunlu') }}</label><InputText
            v-model="gorevForm.ad"
            class="w-full"
          />
        </div>
        <div class="field">
          <label>{{ t('projeler.atanan') }}</label><InputText
            v-model="gorevForm.atanan"
            class="w-full"
          />
        </div>
        <div class="field-row">
          <div class="field">
            <label>{{ t('projeler.baslangic') }}</label><DatePicker
              v-model="gorevForm.baslangic"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
          <div class="field">
            <label>{{ t('projeler.bitis') }}</label><DatePicker
              v-model="gorevForm.bitis"
              date-format="dd.mm.yy"
              class="w-full"
            />
          </div>
        </div>
        <div class="field">
          <label>{{ t('common.description') }}</label><Textarea
            v-model="gorevForm.aciklama"
            rows="2"
            class="w-full"
          />
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="gorevDialog = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          @click="gorevKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { projeAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import AppDialog from '../components/AppDialog.vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../stores/authStore.js'
import { getLocalDateString, durumLabel } from '../utils/format.js'

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
// REDTEAM/Faz3.1: Proje silme backend'de ADMIN-only (ProjeController:76).
const authStore = useAuthStore()
const list = ref([])
const yukleniyor = ref(false)
const kaydediliyor = ref(false)
const dialog = ref(false)
const gorevDialog = ref(false)
const seciliProje = ref(null)
const form = ref({ ad: '', aciklama: '', baslangic: new Date(), bitis: null, sorumlu: '' })
const gorevForm = ref({ ad: '', aciklama: '', atanan: '', baslangic: new Date(), bitis: null })

const hataGoster = (err) => {
  toastBildirim.hata(err?.response?.data?.message || err?.message || t('projeler.hataOlustu'))
}

onMounted(async () => {
  yukleniyor.value = true
  try {
    const r = await projeAPI.getAll()
    list.value = unwrapList(r)
  } catch (e) {
    hataGoster(e)
  }
  yukleniyor.value = false
})

const dialogAc = () => {
  form.value = { ad: '', aciklama: '', baslangic: new Date(), bitis: null, sorumlu: '' }
  dialog.value = true
}
const kaydet = async () => {
  kaydediliyor.value = true
  try {
    await projeAPI.create({
      ...form.value,
      baslangic: getLocalDateString(form.value.baslangic),
      bitis: getLocalDateString(form.value.bitis)
    })
    dialog.value = false
    const r = await projeAPI.getAll()
    list.value = unwrapList(r)
    toastBildirim.basarili(t('projeler.olusturuldu'))
  } catch (e) {
    hataGoster(e)
  }
  kaydediliyor.value = false
}
const durumGuncelle = async (data, durum) => {
  try {
    await projeAPI.durumGuncelle(data.id, durum)
    const r = await projeAPI.getAll()
    list.value = unwrapList(r)
    toastBildirim.basarili(t('projeler.durumGuncellendi'))
  } catch (e) {
    hataGoster(e)
  }
}
const sil = (data) => {
  confirm.require({
    message: t('common.confirmDelete'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await projeAPI.delete(data.id)
        list.value = list.value.filter((x) => x.id !== data.id)
        toast.add({ severity: 'success', summary: t('projeler.silindi'), detail: t('projeler.projeSilindi'), life: 3000 })
      } catch (e) {
        hataGoster(e)
      }
    },
    reject: () => {}
  })
}

const gorevDialogAc = (data) => {
  seciliProje.value = data
  gorevForm.value = { ad: '', aciklama: '', atanan: '', baslangic: new Date(), bitis: null }
  gorevDialog.value = true
}
const gorevKaydet = async () => {
  kaydediliyor.value = true
  try {
    const g = {
      ...gorevForm.value,
      baslangic: getLocalDateString(gorevForm.value.baslangic),
      bitis: getLocalDateString(gorevForm.value.bitis)
    }
    await projeAPI.gorevEkle(seciliProje.value.id, g)
    gorevDialog.value = false
    const r = await projeAPI.getAll()
    list.value = unwrapList(r)
    toastBildirim.basarili(t('projeler.gorevEklendi'))
  } catch (e) {
    hataGoster(e)
  }
  kaydediliyor.value = false
}
const gorevTamamla = async (g) => {
  try {
    await projeAPI.gorevDurumGuncelle(g.id, 'TAMAMLANDI')
    const r = await projeAPI.getAll()
    list.value = unwrapList(r)
    toastBildirim.basarili(t('projeler.gorevTamamlandi'))
  } catch (e) {
    hataGoster(e)
  }
}

const expanded = ref({})
const rowExpand = (e) => {
  expanded.value[e.id] = true
}
const rowCollapse = (e) => {
  delete expanded.value[e.id]
}
</script>

<style scoped>
.proje-sayfasi {
  padding: 0;
}
.sayfa-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}
.sayfa-baslik h1 {
  margin: 0;
}
.gorevler {
  padding: 16px;
  background: color-mix(in srgb, var(--black) 10%, transparent);
  border-radius: var(--radius-md);
}
.gorev-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.gorev-baslik h3 {
  margin: 0;
  font-size: var(--font-15);
  color: var(--text-secondary);
}
.form-grid {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.field-row {
  display: flex;
  gap: 16px;
}
.field-row .field {
  flex: 1;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.field label {
  font-size: var(--font-md);
  font-weight: 600;
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
</style>
