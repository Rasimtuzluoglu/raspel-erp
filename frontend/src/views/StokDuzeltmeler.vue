<template>
  <div class="duzeltme-sayfasi">
    <PageHeader
      :title="t('stokDuzeltmeler.title')"
      icon="pi pi-sliders-h"
    />

    <div class="bolum">
      <div class="bolum-baslik">
        <h2>{{ t('stokDuzeltmeler.stokDuzelt') }}</h2>
      </div>
      <div class="form-satir">
        <Dropdown
          v-model="form.stokId"
          :options="stoklar"
          option-label="ad"
          option-value="id"
          filter
          class="w-full"
          :placeholder="t('stokDuzeltmeler.stokSecin')"
        />
        <InputNumber
          v-model="form.yeniMiktar"
          :min="0"
          :placeholder="t('stokDuzeltmeler.yeniMiktar')"
          class="miktar-input"
        />
        <Dropdown
          v-model="form.depoId"
          :options="depolar"
          option-label="ad"
          option-value="id"
          :placeholder="t('stokDuzeltmeler.depoSecin')"
          show-clear
          class="w-full"
        />
        <InputText
          v-model="form.neden"
          :placeholder="t('stokDuzeltmeler.nedenOpsiyonel')"
          class="w-full"
        />
        <Button
          :label="t('stokDuzeltmeler.duzelt')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          @click="duzelt"
        />
      </div>
    </div>

    <div class="bolum">
      <div class="bolum-baslik">
        <h2>{{ t('stokDuzeltmeler.duzeltmeGecmisi') }}</h2>
        <Button
          icon="pi pi-refresh"
          :aria-label="$t('common.refresh')"
          class="p-button-text p-button-sm"
          @click="yukle"
        />
      </div>
      <EmptyState
        v-if="!gecmis.length"
        icon="pi pi-history"
        :message="t('stokDuzeltmeler.bos')"
      />
      <div
        v-for="d in gecmis"
        :key="d.id"
        class="satir"
      >
        <div class="satir-bilgi">
          <strong>{{ d.stokAd }}</strong>
          <span class="muted">{{ d.eskiMiktar }} → {{ d.yeniMiktar }}</span>
          <span
            v-if="d.neden"
            class="muted"
          >{{ d.neden }}</span>
          <span class="muted">{{ formatTarihSaat(d.olusturmaTarihi, '') }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { stokDuzeltmeAPI, stokAPI, depoAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatTarihSaat } from '../utils/format.js'
import EmptyState from '../components/EmptyState.vue'
import { useI18n } from 'vue-i18n'

const toastBildirim = useToastBildirim()
const { t } = useI18n()

const stoklar = ref([])
const depolar = ref([])
const gecmis = ref([])
const kaydediliyor = ref(false)
const form = ref({ stokId: null, yeniMiktar: null, depoId: null, neden: '' })

const yukle = async () => {
  try {
    const [g, s, d] = await Promise.all([
      stokDuzeltmeAPI.gecmis(),
      stokAPI.getAll({ size: 500 }),
      depoAPI.getAll({ size: 200 })
    ])
    gecmis.value = g.data || []
    stoklar.value = unwrapList(s)
    depolar.value = unwrapList(d)
  } catch (err) {
    toastBildirim.hata(t('stokDuzeltmeler.hataYukleme'))
  }
}

const duzelt = async () => {
  if (!form.value.stokId || form.value.yeniMiktar == null) {
    toastBildirim.uyari(t('stokDuzeltmeler.zorunlu'))
    return
  }
  kaydediliyor.value = true
  try {
    await stokDuzeltmeAPI.duzelt({
      stokId: form.value.stokId,
      yeniMiktar: form.value.yeniMiktar,
      depoId: form.value.depoId,
      neden: form.value.neden || null
    })
    toastBildirim.basarili(t('stokDuzeltmeler.duzeltildi'))
    form.value = { stokId: null, yeniMiktar: null, depoId: null, neden: '' }
    yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('stokDuzeltmeler.islemBasarisiz'))
  } finally {
    kaydediliyor.value = false
  }
}

onMounted(yukle)
</script>

<style scoped>
.duzeltme-sayfasi {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.sayfa-baslik h1 {
  margin: 0;
  font-size: var(--font-2xl);
  display: flex;
  align-items: center;
}
.bolum {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 16px;
}
.bolum-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.bolum-baslik h2 {
  margin: 0;
  font-size: var(--font-15);
}
.form-satir {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}
.miktar-input {
  width: 140px;
}
.w-full {
  flex: 1;
  min-width: 160px;
}
.satir {
  padding: 10px 0;
  border-bottom: 1px solid var(--border);
}
.satir:last-child {
  border-bottom: none;
}
.satir-bilgi {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
}
.muted {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
</style>
