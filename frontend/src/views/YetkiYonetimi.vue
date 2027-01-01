<template>
  <div class="yetki-page">
    <PageHeader
      :title="t('yetkiYonetimi.title')"
      :subtitle="t('yetkiYonetimi.subtitle')"
      icon="pi pi-key"
    >
      <template #actions>
        <div class="flex items-center gap-2">
          <Button
            :label="t('yetkiYonetimi.tumunuSec')"
            icon="pi pi-check-square"
            class="p-button-outlined p-button-sm"
            @click="tumunuSec"
          />
          <Button
            :label="t('yetkiYonetimi.tumunuTemizle')"
            icon="pi pi-times-circle"
            class="p-button-outlined p-button-secondary p-button-sm"
            @click="tumunuTemizle"
          />
          <Button
            :label="t('yetkiYonetimi.degisiklikleriKaydet')"
            icon="pi pi-check"
            class="p-button-primary p-button-sm"
            :loading="kaydediliyor"
            @click="kaydet"
          />
        </div>
      </template>
    </PageHeader>

    <!-- Rol yetkileri sirket (tenant) bazlidir: ayni sayfa baska sirkete
         gecildiginde farkli roller dondurur. Kapsami kaydetmeden once belirt. -->
    <div
      v-if="sirketEtiketi"
      role="note"
      class="sirket-kapsam"
    >
      <i
        class="pi pi-building sirket-kapsam-ikon"
        aria-hidden="true"
      />
      <p class="sirket-kapsam-metin">
        <i18n-t
          keypath="yetkiYonetimi.sirketKapsami"
          scope="global"
          tag="span"
        >
          <template #sirket>
            <strong class="sirket-kapsam-ad">{{ sirketEtiketi }}</strong>
          </template>
        </i18n-t>
      </p>
    </div>

    <div
      v-if="yukleniyor"
      class="p-4"
    >
      <SkeletonLoader :count="5" />
    </div>

    <div
      v-else
      class="matrix-container"
    >
      <!-- Sol Rol Seçim Menüsü -->
      <div class="roles-sidebar">
        <h2 class="text-xs font-bold uppercase metin-soluk mb-2 px-2">
          {{ t('yetkiYonetimi.sistemRolleri') }}
        </h2>
        <button
          v-for="r in roller"
          :key="r.id"
          type="button"
          class="role-tab-btn"
          :class="{ aktif: seciliRol?.id === r.id }"
          @click="rolSec(r)"
        >
          <div class="flex items-center gap-2">
            <i class="pi pi-shield text-base" />
            <div class="text-left">
              <div class="font-bold text-sm leading-tight">
                {{ r.ad }}
              </div>
              <div class="text-xs metin-soluk leading-tight mt-0.5">
                {{ r.yetkiler?.length || 0 }} {{ t('yetkiYonetimi.izinAktif') }}
              </div>
            </div>
          </div>
          <i
            v-if="seciliRol?.id === r.id"
            class="pi pi-chevron-right text-xs"
          />
        </button>
      </div>

      <!-- Sağ Matris Kartı -->
      <div
        v-if="seciliRol"
        class="matrix-card"
      >
        <div class="matrix-card-header flex justify-between items-center pb-4 border-b mb-4">
          <div>
            <h3 class="text-lg font-bold metin-birincil flex items-center gap-2">
              <i class="pi pi-shield metin-birincil" /> {{ seciliRol.ad }}
            </h3>
            <p class="text-xs metin-soluk mt-0.5">
              {{ seciliRol.aciklama || t('yetkiYonetimi.rolAciklamaBos') }}
            </p>
          </div>
          <Tag
            :value="`${seciliRol.yetkiler?.length || 0} / ${yetkiler.length} ${t('yetkiYonetimi.yetkiTanimli')}`"
            severity="info"
          />
        </div>

        <div class="overflow-x-auto">
          <table class="rbac-table w-full">
            <thead>
              <tr>
                <th class="text-left">
                  {{ t('yetkiYonetimi.modulAdi') }}
                </th>
                <th class="text-center">
                  <i class="pi pi-eye mr-1" /> {{ t('yetkiYonetimi.okuma') }}
                </th>
                <th class="text-center">
                  <i class="pi pi-pencil mr-1" /> {{ t('yetkiYonetimi.yazma') }}
                </th>
                <th class="text-center">
                  <i class="pi pi-trash mr-1" /> {{ t('yetkiYonetimi.silme') }}
                </th>
                <th class="text-center">
                  <i class="pi pi-download mr-1" /> {{ t('yetkiYonetimi.disaAktar') }}
                </th>
                <th class="text-right">
                  {{ t('yetkiYonetimi.hizliIslem') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="m in moduller"
                :key="m.kod"
                class="rbac-satir"
              >
                <td class="font-semibold text-sm">
                  <div class="flex items-center gap-2">
                    <span class="modul-badge">{{ m.ad }}</span>
                  </div>
                </td>
                <!-- Okuma -->
                <td class="text-center">
                  <input
                    v-if="m.yetkiler.read"
                    type="checkbox"
                    class="yetki-cb"
                    :aria-label="`${m.ad} — ${t('yetkiYonetimi.okuma')}`"
                    :checked="yetkiVarmis(m.yetkiler.read.id)"
                    @change="yetkiToggle(m.yetkiler.read.id)"
                  >
                  <span
                    v-else
                    class="metin-soluk text-xs"
                  >-</span>
                </td>
                <!-- Yazma -->
                <td class="text-center">
                  <input
                    v-if="m.yetkiler.write"
                    type="checkbox"
                    class="yetki-cb"
                    :aria-label="`${m.ad} — ${t('yetkiYonetimi.yazma')}`"
                    :checked="yetkiVarmis(m.yetkiler.write.id)"
                    @change="yetkiToggle(m.yetkiler.write.id)"
                  >
                  <span
                    v-else
                    class="metin-soluk text-xs"
                  >-</span>
                </td>
                <!-- Silme -->
                <td class="text-center">
                  <input
                    v-if="m.yetkiler.delete"
                    type="checkbox"
                    class="yetki-cb danger"
                    :aria-label="`${m.ad} — ${t('yetkiYonetimi.silme')}`"
                    :checked="yetkiVarmis(m.yetkiler.delete.id)"
                    @change="yetkiToggle(m.yetkiler.delete.id)"
                  >
                  <span
                    v-else
                    class="metin-soluk text-xs"
                  >-</span>
                </td>
                <!-- Dışa Aktarma -->
                <td class="text-center">
                  <input
                    v-if="m.yetkiler.export"
                    type="checkbox"
                    class="yetki-cb success"
                    :aria-label="`${m.ad} — ${t('yetkiYonetimi.disaAktar')}`"
                    :checked="yetkiVarmis(m.yetkiler.export.id)"
                    @change="yetkiToggle(m.yetkiler.export.id)"
                  >
                  <span
                    v-else
                    class="metin-soluk text-xs"
                  >-</span>
                </td>
                <!-- Satır Bazlı Hızlı Toggle -->
                <td class="text-right">
                  <Button
                    :label="modulTumYetkilerVarMi(m) ? t('yetkiYonetimi.kaldir') : t('yetkiYonetimi.tumu')"
                    :class="modulTumYetkilerVarMi(m) ? 'p-button-text p-button-danger p-button-xs' : 'p-button-text p-button-primary p-button-xs'"
                    @click="modulToggle(m)"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { apiClient } from '../api/client.js'

const { t } = useI18n()
const authStore = useAuthStore()
const toastBildirim = useToastBildirim()
const yukleniyor = ref(false)
const kaydediliyor = ref(false)

// Aktif sirket adi: oturum verisinde `companyName`, tenant adi `sirketAdi`
// olarak gelir; ikisi de yoksa serit gizlenir (bos cumle gosterme).
const sirketEtiketi = computed(() => authStore.companyName || authStore.sirketAdi || '')

const roller = ref([])
const yetkiler = ref([])
const seciliRol = ref(null)

const verileriYukle = async () => {
  yukleniyor.value = true
  try {
    const [rRes, yRes] = await Promise.all([
      apiClient.get('/yetkiler/roller'),
      apiClient.get('/yetkiler')
    ])
    roller.value = rRes.data || []
    yetkiler.value = yRes.data || []
    if (roller.value.length > 0 && !seciliRol.value) {
      seciliRol.value = { ...roller.value[0], yetkiler: [...(roller.value[0].yetkiler || [])] }
    }
  } catch {
    toastBildirim.hata(t('yetkiYonetimi.yuklemeHatasi'))
  } finally {
    yukleniyor.value = false
  }
}

const rolSec = (r) => {
  seciliRol.value = { ...r, yetkiler: [...(r.yetkiler || [])] }
}

// Modül bazlı gruplandırma
const moduller = computed(() => {
  const modulMap = {
    Cari: { ad: t('yetkiYonetimi.modulCari'), kod: 'CARI' },
    Fatura: { ad: t('yetkiYonetimi.modulFatura'), kod: 'FATURA' },
    Stok: { ad: t('yetkiYonetimi.modulStok'), kod: 'STOK' },
    Finans: { ad: t('yetkiYonetimi.modulFinans'), kod: 'FINANS' },
    Siparis: { ad: t('yetkiYonetimi.modulSiparis'), kod: 'SIPARIS' },
    Satinalma: { ad: t('yetkiYonetimi.modulSatinalma'), kod: 'SATINALMA' },
    Irsaliye: { ad: t('yetkiYonetimi.modulIrsaliye'), kod: 'IRSALIYE' },
    IK: { ad: t('yetkiYonetimi.modulIK'), kod: 'IK' },
    Rapor: { ad: t('yetkiYonetimi.modulRapor'), kod: 'RAPOR' },
    Sistem: { ad: t('yetkiYonetimi.modulSistem'), kod: 'SISTEM' }
  }

  return Object.entries(modulMap).map(([mKey, mVal]) => {
    const mYetkiler = yetkiler.value.filter(y => y.modul === mKey || y.kod.startsWith(mVal.kod))
    return {
      kod: mVal.kod,
      ad: mVal.ad,
      yetkiler: {
        read: mYetkiler.find(y => y.kod.endsWith('_READ')),
        write: mYetkiler.find(y => y.kod.endsWith('_WRITE')),
        delete: mYetkiler.find(y => y.kod.endsWith('_DELETE')),
        export: mYetkiler.find(y => y.kod.endsWith('_EXPORT') || y.kod === 'EXPORT_DATA')
      }
    }
  })
})

const yetkiVarmis = (yetkiId) => {
  if (!seciliRol.value || !seciliRol.value.yetkiler) return false
  return seciliRol.value.yetkiler.some(y => (y.id || y) === yetkiId)
}

const yetkiToggle = (yetkiId) => {
  if (!seciliRol.value) return
  if (!seciliRol.value.yetkiler) seciliRol.value.yetkiler = []

  const idx = seciliRol.value.yetkiler.findIndex(y => (y.id || y) === yetkiId)
  if (idx > -1) {
    seciliRol.value.yetkiler.splice(idx, 1)
  } else {
    const yObj = yetkiler.value.find(y => y.id === yetkiId)
    if (yObj) seciliRol.value.yetkiler.push(yObj)
  }
}

const modulTumYetkilerVarMi = (modul) => {
  const mList = Object.values(modul.yetkiler).filter(Boolean)
  if (!mList.length) return false
  return mList.every(y => yetkiVarmis(y.id))
}

const modulToggle = (modul) => {
  const mList = Object.values(modul.yetkiler).filter(Boolean)
  const hepsiVar = modulTumYetkilerVarMi(modul)

  mList.forEach(y => {
    const varMi = yetkiVarmis(y.id)
    if (hepsiVar && varMi) {
      yetkiToggle(y.id)
    } else if (!hepsiVar && !varMi) {
      yetkiToggle(y.id)
    }
  })
}

const tumunuSec = () => {
  if (!seciliRol.value) return
  seciliRol.value.yetkiler = [...yetkiler.value]
}

const tumunuTemizle = () => {
  if (!seciliRol.value) return
  seciliRol.value.yetkiler = []
}

const kaydet = async () => {
  if (!seciliRol.value) return
  kaydediliyor.value = true
  try {
    const yetkiIds = seciliRol.value.yetkiler.map(y => y.id || y)
    await apiClient.put(`/yetkiler/roller/${seciliRol.value.id}`, yetkiIds)
    toastBildirim.basarili(t('yetkiYonetimi.kaydedildi', { rol: seciliRol.value.ad }))
    await verileriYukle()
  } catch {
    toastBildirim.hata(t('yetkiYonetimi.kayitHatasi'))
  } finally {
    kaydediliyor.value = false
  }
}

onMounted(() => {
  verileriYukle()
})
</script>

<style scoped>
.yetki-page {
  padding: 0;
  max-width: 100%;
}
/* Sirket kapsami bilgi seridi: etkilesimsiz, kompakt not.
   Zemin `--info-soft` + metin `--text-secondary` acik/koyu temada AA verir;
   sirket adi `--text-primary` ile vurgulanir. */
.sirket-kapsam {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-5);
  background: var(--info-soft);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-lg);
  max-width: 100%;
}
.sirket-kapsam-ikon {
  flex-shrink: 0;
  color: var(--info-text);
  font-size: var(--font-lg);
  line-height: 1.5;
}
.sirket-kapsam-metin {
  margin: 0;
  flex: 1;
  min-width: 0;
  font-size: var(--font-lg);
  line-height: 1.5;
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.sirket-kapsam-ad {
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
}
.matrix-container {
  display: flex;
  gap: 1.25rem;
  margin-top: 1rem;
  align-items: flex-start;
  flex-wrap: wrap;
}
.roles-sidebar {
  width: min(240px, 100%);
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.role-tab-btn {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  border: 1px solid var(--border);
  color: var(--text-primary);
  cursor: pointer;
  transition: all 0.2s ease;
}
.role-tab-btn:hover {
  border-color: var(--primary-color, var(--accent));
}
.role-tab-btn.aktif {
  background: var(--primary-color, var(--accent));
  border-color: var(--primary-color, var(--accent));
  color: var(--accent-contrast, var(--teal-975));
}
.role-tab-btn.aktif .metin-soluk {
  color: var(--accent-contrast, var(--teal-975)) !important;
}

.matrix-card {
  flex: 1;
  min-width: 0;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 20px;
  box-shadow: 0 2px 10px color-mix(in srgb, var(--black) 3%, transparent);
  overflow-x: auto;
}

.rbac-table {
  border-collapse: collapse;
  width: 100%;
  min-width: 480px;
}
.rbac-table th {
  padding: 10px 12px;
  font-size: var(--font-xs);
  font-weight: 700;
  text-transform: uppercase;
  color: var(--text-secondary);
  border-bottom: 2px solid var(--border);
  background: color-mix(in srgb, var(--black) 2%, transparent);
}
.rbac-table td {
  padding: 10px 12px;
  border-bottom: 1px solid var(--border);
}
.rbac-satir:hover {
  background: var(--bg-muted);
}
.modul-badge {
  font-weight: 600;
  color: var(--text-primary);
}
.yetki-cb {
  width: 18px;
  height: 18px;
  cursor: pointer;
  accent-color: var(--accent);
}
.yetki-cb.danger {
  accent-color: var(--red-500);
}
.yetki-cb.success {
  accent-color: var(--emerald-500);
}

.p-button-xs {
  padding: 2px 8px !important;
  font-size: var(--font-xs) !important;
}
</style>
