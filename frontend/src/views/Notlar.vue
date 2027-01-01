<template>
  <div class="notlar-page">
    <PageHeader
      :title="t('notlar.title')"
      :subtitle="t('notlar.subtitle')"
      icon="pi pi-pen-to-square"
    >
      <template #actions>
        <Button
          :label="t('notlar.yeniNot')"
          icon="pi pi-plus"
          class="p-button-primary"
          @click="dialogAc"
        />
      </template>
    </PageHeader>

    <div
      v-if="geriAlGoster"
      class="geri-al-banner"
    >
      <i class="pi pi-history" />
      <span>"{{ silinenSon?.baslik }}" {{ t('notlar.silindiBanner') }}</span>
      <Button
        :label="t('notlar.geriAl')"
        icon="pi pi-undo"
        size="small"
        @click="geriAl"
      />
      <Button
        icon="pi pi-times"
        :aria-label="$t('common.close')"
        class="p-button-text p-button-sm"
        @click="geriAlGoster = false"
      />
    </div>

    <div
      v-if="store.loading"
      class="p-4"
    >
      <SkeletonLoader :count="3" />
    </div>

    <EmptyState
      v-else-if="store.notlar.length === 0"
      yuzey
      class="not-bos"
      icon="pi pi-pen-to-square"
      :message="t('notlar.emptyTitle')"
      :sub-message="t('notlar.emptyHint')"
      :action-label="t('notlar.yeniNotEkle')"
      action-icon="pi pi-plus"
      @action="dialogAc"
    />

    <div
      v-else
      class="not-grid"
    >
      <div
        v-for="item in store.notlar"
        :key="item.id"
        class="not-card"
        :class="[item.onemDerecesi?.toLowerCase(), renkSinif(item.renk)]"
      >
        <div class="not-card-header">
          <span
            class="onem-badge"
            :class="item.onemDerecesi?.toLowerCase()"
          >{{ onemAdi(item.onemDerecesi || 'NORMAL') }}</span>
          <span class="not-tarih">{{ formatTarih(item.olusturmaTarihi) }}</span>
        </div>
        <h2 class="not-baslik">
          {{ item.baslik }}
        </h2>
        <p class="not-icerik">
          {{ item.icerik || t('notlar.aciklamaYok') }}
        </p>
        <div class="not-card-actions">
          <Button
            icon="pi pi-pencil"
            class="p-button-rounded p-button-text p-button-sm"
            :title="t('common.edit')"
            @click="dialogDuzenle(item)"
          />
          <Button
            icon="pi pi-trash"
            class="p-button-rounded p-button-text p-button-danger p-button-sm"
            :title="t('common.delete')"
            @click="sil(item.id)"
          />
        </div>
      </div>
    </div>

    <AppDialog
      v-model:visible="dialogGoster"
      :header="dialogBaslik"
      modal
      size="sm"
    >
      <FormField
        :label="t('notlar.baslik')"
        :required="true"
        :error="gonderildi && !form.baslik?.trim() ? t('notlar.baslikZorunlu') : ''"
      >
        <template #default="{ id, hataId, hatali }">
          <InputText
            :id="id"
            v-model="form.baslik"
            :placeholder="t('notlar.baslikPlaceholder')"
            class="w-full"
            :class="{ 'p-invalid': gonderildi && !form.baslik?.trim() }"
            :invalid="hatali"
            :aria-invalid="hatali ? 'true' : undefined"
            :aria-describedby="hatali ? hataId : undefined"
          />
        </template>
      </FormField>
      <FormField :label="t('notlar.icerik')">
        <template #default="{ id }">
          <Textarea
            :id="id"
            v-model="form.icerik"
            :placeholder="t('notlar.icerikPlaceholder')"
            rows="5"
            class="w-full"
          />
        </template>
      </FormField>
      <FormField :label="t('notlar.onemDerecesi')">
        <template #default="{ id, hataId, hatali, etiketId }">
          <Dropdown
            v-model="form.onemDerecesi"
            :input-id="id"
            :aria-labelledby="etiketId"
            :options="onemSecenek"
            option-label="label"
            option-value="value"
            :placeholder="t('faturalar.seciniz')"
            class="w-full"
            :invalid="hatali"
            :aria-describedby="hatali ? hataId : undefined"
          />
        </template>
      </FormField>
      <FormField
        :label="t('notlar.renk')"
        group
      >
        <template #default="{ etiketId }">
          <div
            class="renk-secici"
            role="group"
            :aria-labelledby="etiketId"
          >
            <button
              v-for="r in renkSecenekler"
              :key="r.deger"
              type="button"
              class="renk-nokta"
              :class="{ secili: form.renk === r.deger }"
              :style="{ background: r.renk }"
              :title="r.etiket"
              :aria-label="r.etiket"
              :aria-pressed="form.renk === r.deger ? 'true' : 'false'"
              @click="form.renk = r.deger"
            />
          </div>
        </template>
      </FormField>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="dialogGoster = false"
        />
        <Button
          :label="t('common.save')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          @click="kaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useNotStore } from '../stores/notStore.js'
import FormField from '../components/FormField.vue'
import AppDialog from '../components/AppDialog.vue'
import EmptyState from '../components/EmptyState.vue'
import { useI18n } from 'vue-i18n'
import { formatDateTime as formatTarih } from '../utils/format.js'

const toast = useToast()
const toastBildirim = useToastBildirim()
const store = useNotStore()
const { t } = useI18n()

const onemSecenek = [
  { label: t('notlar.dusuk'), value: 'DUSUK' },
  { label: t('notlar.normal'), value: 'NORMAL' },
  { label: t('notlar.yuksek'), value: 'YUKSEK' },
  { label: t('notlar.kritik'), value: 'KRITIK' }
]

const renkSecenekler = [
  { deger: 'MAVI', renk: '#3b82f6', etiket: t('notlar.mavi') },
  { deger: 'YESIL', renk: '#22c55e', etiket: t('notlar.yesil') },
  { deger: 'SARI', renk: '#f59e0b', etiket: t('notlar.sari') },
  { deger: 'KIRMIZI', renk: '#ef4444', etiket: t('notlar.kirmizi') },
  { deger: 'MOR', renk: '#8b5cf6', etiket: t('notlar.mor') },
  { deger: 'PEMBE', renk: '#ec4899', etiket: t('notlar.pembe') },
  { deger: 'GRİ', renk: '#64748b', etiket: t('notlar.gri') }
]

const renkSinif = (r) => `renk-${(r || 'MAVI').toLowerCase()}`

const onemAdi = (v) =>
  ({ DUSUK: t('notlar.dusuk'), NORMAL: t('notlar.normal'), YUKSEK: t('notlar.yuksek'), KRITIK: t('notlar.kritik') })[v] || v

const dialogGoster = ref(false)
const duzenlemeModu = ref(false)
const kaydediliyor = ref(false)
const gonderildi = ref(false)
const form = ref({ baslik: '', icerik: '', onemDerecesi: 'NORMAL', renk: 'MAVI' })
const geriAlGoster = ref(false)
const silinenSon = ref(null)
let geriAlZamanlayici = null

const dialogBaslik = computed(() => (duzenlemeModu.value ? t('notlar.duzenle') : t('notlar.yeniNot')))

onMounted(() => {
  store.getAllNotlar().catch(() => { /* hata global olarak bildirilir */ })
})

onUnmounted(() => {
  if (geriAlZamanlayici) clearTimeout(geriAlZamanlayici)
})

const dialogAc = () => {
  duzenlemeModu.value = false
  form.value = { baslik: '', icerik: '', onemDerecesi: 'NORMAL', renk: 'MAVI' }
  gonderildi.value = false
  dialogGoster.value = true
}

const dialogDuzenle = (item) => {
  duzenlemeModu.value = true
  form.value = { ...item }
  gonderildi.value = false
  dialogGoster.value = true
}

const kaydet = async () => {
  gonderildi.value = true
  if (!form.value.baslik?.trim()) {
    toastBildirim.uyari(t('notlar.baslikZorunlu'))
    return
  }
  kaydediliyor.value = true
  try {
    if (duzenlemeModu.value) {
      await store.updateNot(form.value.id, form.value)
      toast.add({ severity: 'success', summary: t('notlar.guncellendi'), detail: t('notlar.guncellemeBasarili'), life: 3000 })
    } else {
      await store.addNot(form.value)
      toast.add({ severity: 'success', summary: t('notlar.eklendi'), detail: t('notlar.eklemeBasarili'), life: 3000 })
    }
    dialogGoster.value = false
  } catch {
    toastBildirim.hata(t('notlar.islemBasarisiz'))
  } finally {
    kaydediliyor.value = false
  }
}

const sil = async (id) => {
  const silinen = store.notlar.find((n) => n.id === id)
  try {
    await store.deleteNot(id)
    toastBildirim.basarili(t('notlar.notSilindi'))
    if (silinen) {
      silinenSon.value = silinen
      geriAlGoster.value = true
      if (geriAlZamanlayici) clearTimeout(geriAlZamanlayici)
      geriAlZamanlayici = setTimeout(() => {
        geriAlGoster.value = false
        silinenSon.value = null
      }, 8000)
    }
  } catch {
    toastBildirim.hata(t('notlar.silmeBasarisiz'))
  }
}

const geriAl = async () => {
  if (!silinenSon.value) return
  try {
    await store.addNot({
      baslik: silinenSon.value.baslik,
      icerik: silinenSon.value.icerik,
      onemDerecesi: silinenSon.value.onemDerecesi,
      renk: silinenSon.value.renk
    })
      toast.add({ severity: 'success', summary: t('notlar.geriAlindi'), detail: t('notlar.notGeriYuklendi'), life: 3000 })
  } catch {
    toastBildirim.hata(t('notlar.geriAlmaBasarisiz'))
  } finally {
    geriAlGoster.value = false
    silinenSon.value = null
  }
}

</script>

<style scoped>
.notlar-page {
  padding: 0;
  max-width: 100%;
}
.geri-al-banner {
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--warning-soft);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-lg);
  padding: 10px 16px;
  margin-bottom: 1rem;
  font-size: var(--font-r-0900);
  color: var(--warning-text);
}
.geri-al-banner i {
  font-size: var(--font-16);
}
.not-bos {
  margin-top: var(--space-6);
}
.not-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(320px, 100%), 1fr));
  gap: 1rem;
  margin-top: 1.5rem;
}
.not-card {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 1.25rem;
  transition: all 0.2s;
  display: flex;
  flex-direction: column;
}
.not-card:hover {
  border-color: var(--accent-border);
}
.not-card.yuksek {
  border-left: 4px solid var(--warning);
}
.not-card.kritik {
  border-left: 4px solid var(--danger);
}
.not-card.dusuk {
  border-left: 4px solid var(--accent);
}
.not-card.normal {
  border-left: 4px solid var(--text-muted);
}
[data-theme='light'] .not-card {
  background: var(--white);
}
.not-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.75rem;
}
.onem-badge {
  padding: 0.2rem 0.5rem;
  border-radius: var(--radius-xs);
  font-size: var(--font-xs);
  font-weight: 700;
  text-transform: uppercase;
}
.onem-badge.dusuk {
  background: var(--accent-soft-strong);
  color: var(--accent-text);
}
.onem-badge.normal {
  background: var(--bg-muted);
  color: var(--text-muted);
}
.onem-badge.yuksek {
  background: var(--warning-soft);
  color: var(--warning-text);
}
.onem-badge.kritik {
  background: var(--danger-soft);
  color: var(--danger-text);
}
.not-card.renk-mavi {
  border-left: 4px solid var(--accent);
}
.not-card.renk-yesil {
  border-left: 4px solid var(--success);
}
.not-card.renk-sari {
  border-left: 4px solid var(--warning);
}
.not-card.renk-kirmizi {
  border-left: 4px solid var(--danger);
}
.not-card.renk-mor {
  border-left: 4px solid var(--violet-500);
}
.not-card.renk-pembe {
  border-left: 4px solid var(--pink-500);
}
.not-card.renk-gri {
  border-left: 4px solid var(--text-muted);
}
.renk-secici {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.renk-nokta {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: 2px solid transparent;
  cursor: pointer;
  transition: all 0.15s;
}
.renk-nokta:hover {
  transform: scale(1.15);
}
.renk-nokta.secili {
  border-color: var(--text-primary);
  box-shadow: 0 0 0 3px var(--accent-border);
}
.not-tarih {
  font-size: var(--font-r-0750);
  color: var(--text-muted);
}
.not-baslik {
  margin: 0 0 0.5rem;
  font-size: var(--font-r-1000);
  color: var(--text-primary);
  font-weight: 600;
}
.not-icerik {
  font-size: var(--font-r-0875);
  color: var(--text-secondary);
  flex: 1;
  margin-bottom: 0.75rem;
  white-space: pre-wrap;
  word-break: break-word;
}
.not-card-actions {
  display: flex;
  gap: 0.25rem;
  justify-content: flex-end;
  border-top: 1px solid var(--border);
  padding-top: 0.5rem;
}
.w-full {
  width: 100% !important;
}
[data-theme='light'] .onem-badge.normal {
  background: color-mix(in srgb, var(--slate-500) 10%, transparent);
  color: var(--slate-600);
}
</style>
