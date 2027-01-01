<template>
  <div class="kritik-stok-container">
    <PageHeader
      :title="t('kritikStok.title')"
      icon="pi pi-exclamation-triangle"
    >
      <template #actions>
        <div class="header-actions">
          <AppSegment
            v-model="gorunumTipi"
            :options="gorunumSecenekleri"
            boyut="md"
            class="mr-2"
            :aria-etiketi="t('common.gorunum')"
          />
          <Button
            icon="pi pi-refresh"
            :label="t('kritikStok.yenile')"
            class="p-button-text"
            :loading="yukleniyor"
            @click="yukle"
          />
        </div>
        <IlkZiyaretIpuclari
          anahtar="kritik-stok"
          :baslik="t('kritikStok.title')"
          :metin="t('kritikStok.ipucuMetin')"
        />
      </template>
    </PageHeader>

    <!-- 1. Akıllı Talep Tahmini Görünümü -->
    <template v-if="gorunumTipi === 'tahmin'">
      <div
        class="tahmin-ozet-grid"
      >
        <div class="ozet-kart acil">
          <i class="pi pi-exclamation-circle" />
          <div>
            <span>{{ t('kritikStok.acilSiparis') }}</span>
            <strong>{{ t('kritikStok.urunSayisi', { n: (tahminList || []).filter(t => t.durum === 'KRITIK').length }) }}</strong>
          </div>
        </div>
        <div class="ozet-kart dikkat">
          <i class="pi pi-clock" />
          <div>
            <span>{{ t('kritikStok.onbesGunIcin') }}</span>
            <strong>{{ t('kritikStok.urunSayisi', { n: (tahminList || []).filter(t => t.durum === 'DIKKAT').length }) }}</strong>
          </div>
        </div>
        <div class="ozet-kart guvenli">
          <i class="pi pi-check-circle" />
          <div>
            <span>{{ t('kritikStok.guvenliSeviye') }}</span>
            <strong>{{ t('kritikStok.urunSayisi', { n: (tahminList || []).filter(t => t.durum === 'GUVENLI').length }) }}</strong>
          </div>
        </div>
      </div>

      <DataTable
        :value="tahminList"
        striped-rows
        :loading="yukleniyor"
      >
        <template #empty>
          <EmptyState />
        </template>
        <Column
          field="stokKodu"
          :header="t('kritikStok.stokKodu')"
          style="width: 110px"
        />
        <Column
          field="ad"
          :header="t('kritikStok.urun')"
          sortable
        />
        <Column
          field="mevcutMiktar"
          :header="t('kritikStok.mevcutStok')"
          sortable
        >
          <template #body="{ data }">
            <strong>{{ data.mevcutMiktar }} {{ data.birim }}</strong>
          </template>
        </Column>
        <Column
          field="gunlukOrtalamaTuketim"
          :header="t('kritikStok.gunlukTuketim')"
          sortable
        >
          <template #body="{ data }">
            {{ t('kritikStok.gunlukTuketimDeger', { miktar: data.gunlukOrtalamaTuketim, birim: data.birim }) }}
          </template>
        </Column>
        <Column
          field="tahminiTukenmeGunu"
          :header="t('kritikStok.tahminiTukenme')"
          sortable
        >
          <template #body="{ data }">
            <Tag
              :value="data.tahminiTukenmeGunu >= 999 ? t('kritikStok.gunFazla') : t('kritikStok.gunSayisi', { n: data.tahminiTukenmeGunu })"
              :severity="data.durum === 'KRITIK' ? 'danger' : data.durum === 'DIKKAT' ? 'warn' : 'success'"
            />
          </template>
        </Column>
        <Column
          field="onerilenSiparisMiktari"
          :header="t('kritikStok.onerilenSiparis')"
          sortable
        >
          <template #body="{ data }">
            <Tag
              :value="`${data.onerilenSiparisMiktari} ${data.birim}`"
              severity="info"
            />
          </template>
        </Column>
        <Column
          field="proaktifOneri"
          :header="t('kritikStok.aiOneri')"
        >
          <template #body="{ data }">
            <span :class="['ai-oneri', data.durum.toLowerCase()]">
              <i class="pi pi-sparkles" /> {{ data.proaktifOneri }}
            </span>
          </template>
        </Column>
        <Column
          :header="t('kritikStok.islem')"
          style="width: 100px"
        >
          <template #body="{ data }">
            <Button
              icon="pi pi-cart-plus"
              class="p-button-rounded p-button-text p-button-warning"
              :title="t('kritikStok.tedarikTalebiOlustur')"
              @click="talepOlustur(data)"
            />
          </template>
        </Column>
      </DataTable>
    </template>

    <!-- 2. Klasik Kritik Stok Görünümü -->
    <template v-else>
      <div
        v-if="!yukleniyor && list.length === 0"
        class="bos-durum"
      >
        <i class="pi pi-check-circle" />
        <p>{{ t('kritikStok.bosDurum') }}</p>
      </div>

      <div
        v-if="list && list.length"
        class="onem-uyari"
      >
        <i class="pi pi-exclamation-triangle" />
        {{ t('kritikStok.onemUyari', { n: list ? list.length : 0 }) }}
      </div>

      <DataTable
        :value="list"
        striped-rows
        :loading="yukleniyor"
      >
        <template #empty>
          <EmptyState />
        </template>
        <Column
          field="stokKodu"
          :header="t('kritikStok.stokKodu')"
          style="width: 110px"
        />
        <Column
          field="ad"
          :header="t('kritikStok.urun')"
          sortable
        />
        <Column
          field="miktar"
          :header="t('kritikStok.mevcutStok')"
          sortable
        >
          <template #body="{ data }">
            <strong class="kritik-miktar">{{ data.miktar }} {{ data.birim }}</strong>
          </template>
        </Column>
        <Column
          field="minMiktar"
          :header="t('kritikStok.kritikSeviye')"
        >
          <template #body="{ data }">
            {{ data.minMiktar }} {{ data.birim }}
          </template>
        </Column>
        <Column
          field="onerilenSiparisMiktari"
          :header="t('kritikStok.onerilenSiparis')"
          sortable
        >
          <template #body="{ data }">
            <Tag
              :value="`${data.onerilenSiparisMiktari} ${data.birim}`"
              severity="warning"
            />
          </template>
        </Column>
        <Column
          field="marka"
          :header="t('kritikStok.marka')"
        />
        <Column
          field="tedarikciAd"
          :header="t('kritikStok.tedarikci')"
        >
          <template #body="{ data }">
            <span class="gizli-veri">{{ data.tedarikciAd || '-' }}</span>
          </template>
        </Column>
        <Column
          :header="t('common.actions')"
          style="width: 150px"
        >
          <template #body="{ data }">
            <Button
              icon="pi pi-cart-plus"
              class="p-button-rounded p-button-text p-button-warning"
              :title="t('kritikStok.tedarikTalebiOlustur')"
              @click="talepOlustur(data)"
            />
            <router-link
              v-slot="{ navigate }"
              :to="`/stoklar`"
              custom
            >
              <Button
                icon="pi pi-box"
                class="p-button-rounded p-button-text"
                :title="t('kritikStok.stoklaraGit')"
                @click="navigate"
              />
            </router-link>
          </template>
        </Column>
      </DataTable>
    </template>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { stokAPI, satinalmaTalepAPI } from '../api/index.js'
import IlkZiyaretIpuclari from '../components/IlkZiyaretIpuclari.vue'
import AppSegment from '../components/AppSegment.vue'
import { useI18n } from 'vue-i18n'
import { getLocalDateString } from '../utils/format.js'

const toastBildirim = useToastBildirim()
const router = useRouter()
const authStore = useAuthStore()
const { t } = useI18n()
const list = ref([])
const tahminList = ref([])
const yukleniyor = ref(false)

const gorunumTipi = ref('tahmin')
const gorunumSecenekleri = [
  { label: t('kritikStok.akilliTalepTahmini'), value: 'tahmin' },
  { label: t('kritikStok.kritikSeviyedekiStoklar'), value: 'kritik' }
]

onMounted(yukle)

/**
 * Sayfa yetkisi (K2): router guard'ına ek savunma. Yetki listesi henüz
 * yüklenmediyse yanlış yönlendirme yapmamak için `yetkiYuklendi` beklenir.
 */
function sayfaYetkisiVar() {
  if (!authStore.yetkiYuklendi || authStore.hasPermission('STOK_READ')) return true
  router.replace('/yetki-reddi')
  return false
}

async function yukle() {
  if (!sayfaYetkisiVar()) return
  yukleniyor.value = true
  try {
    const [kritikRes, tahminRes] = await Promise.all([
      stokAPI.kritik(),
      stokAPI.talepTahmini()
    ])
    list.value = kritikRes.data || []
    tahminList.value = tahminRes.data || []
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('kritikStok.veriYuklenemedi'))
  }
  yukleniyor.value = false
}

const talepOlustur = async (data) => {
  try {
    const miktar = data.onerilenSiparisMiktari || 100
    await satinalmaTalepAPI.create({
      talepNo: 'TAL-' + Date.now(),
      tarih: getLocalDateString(),
      talepEden: t('kritikStok.talepEden'),
      departman: t('nav.stok'),
      aciklama: t('kritikStok.talepAciklama', {
        ad: data.ad,
        kod: data.stokKodu || '-',
        mevcut: data.mevcutMiktar || data.miktar,
        miktar,
        birim: data.birim || t('kritikStok.varsayilanBirim'),
        tedarikci: data.tedarikciAd || t('kritikStok.belirtilmemis')
      })
    })
    toastBildirim.basarili(t('kritikStok.talepOlusturuldu', { ad: data.ad }))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('kritikStok.talepOlusturulamadi'))
  }
}
</script>

<style scoped>
.kritik-stok-container {
  padding: 0;
}
.sayfa-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 10px;
}
.header-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  min-width: 0;
  gap: 10px;
}
.tahmin-ozet-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(200px, 100%), 1fr));
  gap: 16px;
  margin-bottom: 20px;
}
.ozet-kart {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 14px;
}
.ozet-kart i {
  font-size: var(--font-3xl);
}
.ozet-kart.acil {
  border-left: 5px solid var(--red-500);
}
.ozet-kart.acil i {
  color: var(--red-500);
}
.ozet-kart.dikkat {
  border-left: 5px solid var(--amber-500);
}
.ozet-kart.dikkat i {
  color: var(--amber-500);
}
.ozet-kart.guvenli {
  border-left: 5px solid var(--emerald-500);
}
.ozet-kart.guvenli i {
  color: var(--emerald-500);
}
.ozet-kart span {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-weight: 600;
  text-transform: uppercase;
}
.ozet-kart strong {
  font-size: var(--font-18);
  color: var(--text-primary);
}
.ai-oneri {
  font-size: var(--font-md);
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.ai-oneri.kritik {
  color: var(--danger-text);
  font-weight: 600;
}
.ai-oneri.dikkat {
  color: var(--warning-text);
}
.ai-oneri.guvenli {
  color: var(--text-secondary);
}
.onem-uyari {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  margin-bottom: 18px;
  background: color-mix(in srgb, var(--amber-500) 12%, transparent);
  border: 1px solid color-mix(in srgb, var(--amber-500) 30%, transparent);
  border-radius: var(--radius-lg);
  color: var(--amber-400);
  font-size: var(--font-lg);
}
.onem-uyari i {
  font-size: var(--font-18);
}
.bos-durum {
  text-align: center;
  padding: 60px 20px;
  color: var(--text-muted);
  background: var(--bg-card);
  border: 1px dashed var(--border);
  border-radius: var(--radius-xl);
}
.bos-durum i {
  font-size: var(--font-40);
  color: var(--emerald-500);
  display: block;
  margin-bottom: 12px;
}
.kritik-miktar {
  color: var(--danger-text);
}
</style>
