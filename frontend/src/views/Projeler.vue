<template>
  <Toast />
  <div class="proje-sayfasi">
    <PageHeader
      :title="t('projeler.title')"
      icon="pi pi-folder"
    >
      <template #actions>
        <Button
          :label="t('projeler.yeniProje')"
          icon="pi pi-plus"
          @click="dialogAc()"
        />
      </template>
    </PageHeader>

    <TabView v-model:active-index="aktifSekme">
      <TabPanel :header="t('projeler.tabProjeler')">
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
      </TabPanel>

      <TabPanel :header="t('projeler.tabKarlilik')">
        <div
          class="karlilik-panel"
          data-test="karlilik-panel"
        >
          <div class="karlilik-arac">
            <div class="karlilik-alan">
              <label
                class="karlilik-etiket"
                for="karlilik-baslangic"
              >{{ t('projeler.baslangic') }}</label>
              <DatePicker
                id="karlilik-baslangic"
                v-model="karlilikBaslangic"
                date-format="dd.mm.yy"
                class="karlilik-tarih"
                data-test="karlilik-baslangic"
              />
            </div>
            <div class="karlilik-alan">
              <label
                class="karlilik-etiket"
                for="karlilik-bitis"
              >{{ t('projeler.bitis') }}</label>
              <DatePicker
                id="karlilik-bitis"
                v-model="karlilikBitis"
                date-format="dd.mm.yy"
                class="karlilik-tarih"
                data-test="karlilik-bitis"
              />
            </div>
            <Button
              :label="t('projeler.karlilikGetir')"
              icon="pi pi-search"
              :loading="karlilikYukleniyor"
              data-test="karlilik-getir"
              @click="karlilikYukle"
            />
          </div>

          <Message
            v-if="karlilikTarihHatasi"
            severity="warn"
            :closable="false"
            :text="t('projeler.karlilikTarihHatasi')"
            data-test="karlilik-tarih-uyari"
          />

          <ListeDurumu
            :yukleniyor="karlilikYukleniyor && !karlilik"
            :hata="karlilikHata"
            :bos="!karlilikYukleniyor && !karlilikHata && !!karlilik && karlilikSatirlari.length === 0"
            :bos-mesaj="t('projeler.karlilikEmpty')"
            ikon="pi pi-chart-line"
            :yeniden-dene="karlilikYukle"
          />

          <template v-if="karlilik && karlilikSatirlari.length">
            <div
              class="karlilik-kpi"
              data-test="karlilik-kpi"
            >
              <KpiKart
                :baslik="t('projeler.karlilikToplamGelir')"
                :deger="karlilikToplamGelir"
                ikon="pi pi-wallet"
                ton="bilgi"
              />
              <KpiKart
                :baslik="t('projeler.karlilikToplamGider')"
                :deger="karlilikToplamGider"
                ikon="pi pi-shopping-cart"
                ton="uyari"
              />
              <KpiKart
                :baslik="t('projeler.karlilikToplamMasraf')"
                :deger="karlilikToplamMasraf"
                ikon="pi pi-receipt"
                ton="vurgu"
              />
              <KpiKart
                :baslik="t('projeler.karlilikToplamNetKar')"
                :deger="karlilikToplamNetKar"
                ikon="pi pi-chart-line"
                :ton="karlilikToplamNetKar < 0 ? 'tehlike' : 'basari'"
              >
                <template #deger>
                  <span
                    class="net-kar-deger"
                    :class="karlilikToplamNetKar < 0 ? 'net-kar-negatif' : 'net-kar-pozitif'"
                    data-test="karlilik-net-kar"
                  >{{ formatCurrency(karlilikToplamNetKar) }}</span>
                </template>
              </KpiKart>
            </div>

            <div
              class="karlilik-kaydir"
              tabindex="0"
              :aria-label="t('projeler.karlilikBaslik')"
            >
              <table
                class="karlilik-tablo"
                data-test="karlilik-tablo"
              >
                <caption class="sr-only">
                  {{ t('projeler.karlilikBaslik') }}
                </caption>
                <thead>
                  <tr>
                    <th scope="col">
                      {{ t('projeler.projeAdi') }}
                    </th>
                    <th scope="col">
                      {{ t('common.status') }}
                    </th>
                    <th
                      scope="col"
                      class="sayisal"
                    >
                      {{ t('projeler.karlilikGelir') }}
                    </th>
                    <th
                      scope="col"
                      class="sayisal"
                    >
                      {{ t('projeler.karlilikGider') }}
                    </th>
                    <th
                      scope="col"
                      class="sayisal"
                    >
                      {{ t('projeler.karlilikMasraf') }}
                    </th>
                    <th
                      scope="col"
                      class="sayisal"
                    >
                      {{ t('projeler.karlilikNetKar') }}
                    </th>
                    <th
                      scope="col"
                      class="sayisal"
                    >
                      {{ t('projeler.karlilikKarMarji') }}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="p in karlilikSatirlari"
                    :key="p.projeId ?? p.projeAd"
                  >
                    <td>{{ p.projeAd || '-' }}</td>
                    <td>
                      <Tag
                        v-if="p.durum"
                        :value="durumLabel(p.durum, t)"
                        :severity="p.durum === 'TAMAMLANDI' ? 'success' : p.durum === 'IPTAL' ? 'danger' : 'info'"
                      />
                      <span v-else>-</span>
                    </td>
                    <td class="sayisal">
                      {{ formatCurrency(p.gelir) }}
                    </td>
                    <td class="sayisal">
                      {{ formatCurrency(p.gider) }}
                    </td>
                    <td class="sayisal">
                      {{ formatCurrency(p.masraf) }}
                    </td>
                    <td class="sayisal">
                      <span
                        :class="Number(p.netKar || 0) < 0 ? 'net-kar-negatif' : 'net-kar-pozitif'"
                      >{{ formatCurrency(p.netKar) }}</span>
                    </td>
                    <td class="sayisal">
                      {{ p.karMarji === null || p.karMarji === undefined ? '—' : formatYuzde(p.karMarji, { onek: true }) }}
                    </td>
                  </tr>
                </tbody>
                <tfoot>
                  <tr>
                    <th
                      scope="row"
                      colspan="2"
                    >
                      {{ t('projeler.karlilikToplam') }}
                    </th>
                    <td class="sayisal">
                      {{ formatCurrency(karlilikToplamGelir) }}
                    </td>
                    <td class="sayisal">
                      {{ formatCurrency(karlilikToplamGider) }}
                    </td>
                    <td class="sayisal">
                      {{ formatCurrency(karlilikToplamMasraf) }}
                    </td>
                    <td class="sayisal">
                      {{ formatCurrency(karlilikToplamNetKar) }}
                    </td>
                    <td class="sayisal">
                      —
                    </td>
                  </tr>
                </tfoot>
              </table>
            </div>
          </template>
        </div>
      </TabPanel>
    </TabView>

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
import { computed, ref, onMounted } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { projeAPI } from '../api/index.js'
import EmptyState from '../components/EmptyState.vue'
import KpiKart from '../components/KpiKart.vue'
import ListeDurumu from '../components/ListeDurumu.vue'
import AppDialog from '../components/AppDialog.vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../stores/authStore.js'
import { formatCurrency, formatYuzde, getLocalDateString, durumLabel } from '../utils/format.js'

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const { t } = useI18n()
// REDTEAM/Faz3.1: Proje silme backend'de ADMIN-only (ProjeController:76).
const authStore = useAuthStore()
const aktifSekme = ref(0)
const list = ref([])
const yukleniyor = ref(false)
const kaydediliyor = ref(false)
const dialog = ref(false)
const gorevDialog = ref(false)
const seciliProje = ref(null)
const form = ref({ ad: '', aciklama: '', baslangic: new Date(), bitis: null, sorumlu: '' })
const gorevForm = ref({ ad: '', aciklama: '', atanan: '', baslangic: new Date(), bitis: null })

// Karlilik sekmesi (rapor yalnizca goruntuleme).
const bugun = new Date()
const karlilikBaslangic = ref(new Date(bugun.getFullYear(), 0, 1))
const karlilikBitis = ref(bugun)
const karlilik = ref(null)
const karlilikYukleniyor = ref(false)
const karlilikHata = ref('')

const karlilikSatirlari = computed(() => karlilik.value?.projeler || [])
const karlilikToplam = (alan, alanAdi) =>
  karlilik.value?.[alan] ??
  karlilikSatirlari.value.reduce((toplam, p) => toplam + Number(p?.[alanAdi] || 0), 0)
const karlilikToplamGelir = computed(() => karlilikToplam('toplamGelir', 'gelir'))
const karlilikToplamGider = computed(() => karlilikToplam('toplamGider', 'gider'))
const karlilikToplamMasraf = computed(() => karlilikToplam('toplamMasraf', 'masraf'))
const karlilikToplamNetKar = computed(() => karlilikToplam('toplamNetKar', 'netKar'))

const karlilikTarihHatasi = computed(() => {
  if (!karlilikBaslangic.value || !karlilikBitis.value) return false
  const b1 = new Date(karlilikBaslangic.value).setHours(0, 0, 0, 0)
  const b2 = new Date(karlilikBitis.value).setHours(0, 0, 0, 0)
  return b1 > b2
})

const hataGoster = (err) => {
  toastBildirim.hata(err?.response?.data?.message || err?.message || t('projeler.hataOlustu'))
}

const karlilikYukle = async () => {
  if (karlilikTarihHatasi.value) return
  karlilikYukleniyor.value = true
  karlilikHata.value = ''
  try {
    const r = await projeAPI.karlilik({
      baslangic: getLocalDateString(karlilikBaslangic.value),
      bitis: getLocalDateString(karlilikBitis.value)
    })
    karlilik.value = r?.data || { projeler: [] }
  } catch (err) {
    karlilikHata.value = err?.response?.data?.message || t('projeler.karlilikHata')
    karlilik.value = null
  } finally {
    karlilikYukleniyor.value = false
  }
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
  karlilikYukle()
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
.karlilik-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.karlilik-arac {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-3);
}
.karlilik-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.karlilik-etiket {
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.karlilik-tarih {
  min-width: 160px;
}
.karlilik-kpi {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: var(--space-5);
}
.karlilik-kaydir {
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.karlilik-kaydir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.karlilik-tablo {
  width: 100%;
  min-width: 760px;
  border-collapse: collapse;
  font-size: var(--font-md);
  color: var(--text-primary);
}
.karlilik-tablo th,
.karlilik-tablo td {
  padding: var(--space-3) var(--space-4);
  text-align: left;
  border-bottom: 1px solid var(--border);
}
.karlilik-tablo thead th {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  text-transform: uppercase;
  letter-spacing: 0.03em;
  color: var(--text-muted);
  background: var(--bg-muted);
}
.karlilik-tablo tbody tr:last-child td {
  border-bottom: none;
}
.karlilik-tablo tfoot th,
.karlilik-tablo tfoot td {
  border-top: 1px solid var(--border-strong);
  border-bottom: none;
  font-weight: var(--weight-bold);
  background: var(--bg-muted);
}
.karlilik-tablo .sayisal {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.net-kar-pozitif {
  color: var(--success-text);
}
.net-kar-negatif {
  color: var(--danger-text);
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
@media (max-width: 640px) {
  .karlilik-arac {
    align-items: stretch;
  }
  .karlilik-alan {
    flex: 1 1 140px;
  }
  .karlilik-tarih {
    width: 100%;
    min-width: 0;
  }
}
</style>
