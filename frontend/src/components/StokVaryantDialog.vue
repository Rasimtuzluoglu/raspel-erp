<template>
  <AppDialog
    v-model:visible="visible"
    :modal="true"
    size="md"
  >
    <template #header>
      <div class="dialog-baslik">
        <i class="pi pi-sitemap" />
        <span>{{ t('stoklar.varyantlar') }}</span>
      </div>
    </template>

    <div class="varyant-yonetim">
      <p
        v-if="stok?.ad"
        class="varyant-ust-ad"
      >
        {{ t('stoklar.ustUrun') }}: <strong>{{ stok.ad }}</strong>
      </p>

      <section class="varyant-bolum">
        <h3 class="varyant-bolum-baslik">
          {{ t('stoklar.varyantlar') }}
        </h3>
        <div
          v-if="yukleniyor"
          class="varyant-durum"
          role="status"
        >
          <i class="pi pi-spin pi-spinner" />
        </div>
        <div
          v-else-if="yuklemeHatasi"
          class="varyant-durum varyant-hata"
          role="alert"
        >
          {{ t('stoklar.varyantlarYuklenemedi') }}
        </div>
        <p
          v-else-if="!varyantlar.length"
          class="varyant-durum"
        >
          {{ t('stoklar.varyantYok') }}
        </p>
        <ul
          v-else
          class="varyant-liste"
        >
          <li
            v-for="v in varyantlar"
            :key="v.id"
            class="varyant-kart"
          >
            <div class="varyant-kart-bilgi">
              <span class="varyant-ozellik">{{ v.varyantOzellikleri || v.ad }}</span>
              <span class="varyant-meta">
                <template v-if="v.stokKodu">{{ v.stokKodu }}</template>
                <template v-if="v.barkod"> · {{ v.barkod }}</template>
                <template v-if="v.satisFiyati != null || v.fiyat != null">
                  · {{ formatCurrency(v.satisFiyati ?? v.fiyat) }}
                </template>
                · {{ v.miktar ?? 0 }} {{ v.birim || '' }}
              </span>
            </div>
            <Button
              :label="t('common.edit')"
              icon="pi pi-pencil"
              class="p-button-sm p-button-outlined varyant-duzenle-btn"
              @click="varyantDuzenle(v)"
            />
          </li>
        </ul>
      </section>

      <section class="varyant-bolum varyant-ekle-bolum">
        <h3 class="varyant-bolum-baslik">
          {{ t('stoklar.varyantEkle') }}
        </h3>
        <p class="varyant-ipucu">
          {{ t('stoklar.varyantDevralmaIpucu') }}
        </p>
        <div
          v-for="(satir, idx) in yeniSatirlar"
          :key="satir.anahtar"
          class="varyant-form-satir"
        >
          <div class="form-grup varyant-ozellik-alani">
            <label :for="`varyant-ozellik-${satir.anahtar}`">{{ t('stoklar.varyantOzellikleri') }}</label>
            <InputText
              :id="`varyant-ozellik-${satir.anahtar}`"
              v-model="satir.varyantOzellikleri"
              :placeholder="t('stoklar.varyantOzellikOrnek')"
              class="w-full"
              :disabled="kaydediliyor"
              autocomplete="off"
            />
          </div>
          <div class="varyant-form-izgara">
            <div class="form-grup">
              <label :for="`varyant-kod-${satir.anahtar}`">{{ t('stoklar.stokKodu') }}</label>
              <InputText
                :id="`varyant-kod-${satir.anahtar}`"
                v-model="satir.stokKodu"
                class="w-full"
                :disabled="kaydediliyor"
                autocomplete="off"
              />
            </div>
            <div class="form-grup">
              <label :for="`varyant-barkod-${satir.anahtar}`">{{ t('stoklar.barkod') }}</label>
              <InputText
                :id="`varyant-barkod-${satir.anahtar}`"
                v-model="satir.barkod"
                class="w-full"
                :disabled="kaydediliyor"
                autocomplete="off"
              />
            </div>
            <div class="form-grup">
              <label :for="`varyant-fiyat-${satir.anahtar}`">{{ t('stoklar.satisFiyati') }}</label>
              <InputNumber
                v-model="satir.satisFiyati"
                :input-id="`varyant-fiyat-${satir.anahtar}`"
                :min="0"
                :min-fraction-digits="2"
                class="w-full"
                :disabled="kaydediliyor"
              />
            </div>
            <div class="form-grup">
              <label :for="`varyant-miktar-${satir.anahtar}`">{{ t('stoklar.mevcutMiktar') }}</label>
              <InputNumber
                v-model="satir.miktar"
                :input-id="`varyant-miktar-${satir.anahtar}`"
                :min="0"
                class="w-full"
                :disabled="kaydediliyor"
              />
            </div>
          </div>
          <Button
            v-if="yeniSatirlar.length > 1"
            icon="pi pi-trash"
            class="p-button-rounded p-button-text p-button-danger varyant-satir-sil"
            :title="t('stoklar.varyantSatiriSil')"
            :aria-label="t('stoklar.varyantSatiriSil')"
            :disabled="kaydediliyor"
            @click="satirKaldir(idx)"
          />
        </div>
        <small
          v-if="hataMesaji"
          class="p-error"
          role="alert"
        >{{ hataMesaji }}</small>
        <div class="varyant-form-aksiyon">
          <Button
            :label="t('stoklar.varyantSatiriEkle')"
            icon="pi pi-plus"
            class="p-button-outlined p-button-sm varyant-ekle-btn"
            :disabled="kaydediliyor"
            @click="satirEkle"
          />
          <Button
            :label="t('stoklar.varyantEkle')"
            icon="pi pi-check"
            class="varyant-kaydet-btn"
            :loading="kaydediliyor"
            @click="varyantlariKaydet"
          />
        </div>
      </section>
    </div>

    <template #footer>
      <Button
        :label="t('stoklar.kapat')"
        icon="pi pi-times"
        class="p-button-text"
        @click="visible = false"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import { formatCurrency } from '../utils/format.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { stokAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'

const { t } = useI18n()
const bildir = useToastBildirim()

const visible = defineModel('visible', { type: Boolean, default: false })
const props = defineProps({
  stok: { type: Object, default: null }
})
const emit = defineEmits(['degisti', 'duzenle'])

let satirSayaci = 0
const bosSatir = () => ({
  anahtar: ++satirSayaci,
  varyantOzellikleri: '',
  stokKodu: '',
  barkod: '',
  satisFiyati: null,
  miktar: null
})

const varyantlar = ref([])
const yukleniyor = ref(false)
const yuklemeHatasi = ref(false)
const kaydediliyor = ref(false)
const hataMesaji = ref('')
const yeniSatirlar = ref([bosSatir()])

const yukle = async () => {
  const id = props.stok?.id
  if (!id) return
  yukleniyor.value = true
  yuklemeHatasi.value = false
  try {
    const r = await stokAPI.varyantlar(id)
    varyantlar.value = unwrapList(r)
  } catch {
    varyantlar.value = []
    yuklemeHatasi.value = true
  } finally {
    yukleniyor.value = false
  }
}

watch(
  () => [visible.value, props.stok?.id],
  async ([acik]) => {
    if (!acik) return
    hataMesaji.value = ''
    yeniSatirlar.value = [bosSatir()]
    await yukle()
  },
  { immediate: true }
)

const satirEkle = () => {
  yeniSatirlar.value.push(bosSatir())
}

const satirKaldir = (idx) => {
  if (yeniSatirlar.value.length <= 1) return
  yeniSatirlar.value.splice(idx, 1)
}

const varyantlariKaydet = async () => {
  if (!props.stok?.id) return
  const dolu = yeniSatirlar.value
    .map((s) => ({
      varyantOzellikleri: String(s.varyantOzellikleri || '').trim(),
      stokKodu: String(s.stokKodu || '').trim() || undefined,
      barkod: String(s.barkod || '').trim() || undefined,
      fiyat: s.satisFiyati != null ? Number(s.satisFiyati) : undefined,
      satisFiyati: s.satisFiyati != null ? Number(s.satisFiyati) : undefined,
      miktar: s.miktar != null ? Number(s.miktar) : undefined
    }))
    .filter((s) => s.varyantOzellikleri)
  if (!dolu.length) {
    hataMesaji.value = t('stoklar.varyantOzellikZorunlu')
    return
  }
  hataMesaji.value = ''
  kaydediliyor.value = true
  try {
    const r = await stokAPI.varyantEkle(props.stok.id, dolu)
    const olusan = unwrapList(r)
    if (olusan.length) varyantlar.value.push(...olusan)
    else await yukle()
    bildir.basarili(t('stoklar.varyantOlusturuldu', { n: olusan.length || dolu.length }))
    yeniSatirlar.value = [bosSatir()]
    emit('degisti')
  } catch (err) {
    hataMesaji.value = err?.response?.data?.message || t('stoklar.varyantOlusturulamadi')
  } finally {
    kaydediliyor.value = false
  }
}

const varyantDuzenle = (v) => {
  visible.value = false
  emit('duzenle', v)
}
</script>

<style scoped>
.dialog-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-weight: var(--weight-bold);
  font-size: var(--font-md);
}
.dialog-baslik i {
  color: var(--accent-text);
}
.varyant-yonetim {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.varyant-ust-ad {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.varyant-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.varyant-bolum-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.varyant-ipucu {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.varyant-durum {
  margin: 0;
  padding: var(--space-4);
  text-align: center;
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.varyant-hata {
  color: var(--danger-text);
}
.varyant-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  max-height: 240px;
  overflow-y: auto;
}
.varyant-kart {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.varyant-kart-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1 1 auto;
}
.varyant-ozellik {
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.varyant-meta {
  color: var(--text-muted);
  font-size: var(--font-xs);
  overflow-wrap: anywhere;
}
.varyant-duzenle-btn {
  flex: 0 0 auto;
  min-height: var(--dokunma-hedef);
}
.varyant-ekle-bolum {
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.varyant-form-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  position: relative;
}
.varyant-form-izgara {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
@media (min-width: 720px) {
  .varyant-form-izgara {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}
.varyant-satir-sil {
  align-self: flex-end;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
}
.varyant-form-aksiyon {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  justify-content: flex-end;
}
.varyant-ekle-btn,
.varyant-kaydet-btn {
  min-height: var(--dokunma-hedef);
}
</style>
