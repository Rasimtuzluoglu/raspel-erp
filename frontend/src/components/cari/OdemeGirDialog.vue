<template>
  <AppDialog
    :visible="visible"
    modal
    :header="$t('odeme.baslik')"
    size="sm"
    :dismissable-mask="false"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="odeme-form">
      <!-- Etki onizlemesi: odeme cari bakiyesini AZALTIR (tedarikci borcu kapanir). -->
      <div
        v-if="cari"
        class="etki-bandi"
      >
        <span
          class="etki-ikon"
          aria-hidden="true"
        ><i class="pi pi-arrow-up-right" /></span>
        <div class="etki-icerik">
          <strong>{{ etkiMetni }}</strong>
          <div
            v-if="bakiyeOnizleme"
            class="etki-bakiye"
          >
            <span>{{ formatCurrency(mevcutBakiye) }}</span>
            <i
              class="pi pi-arrow-right"
              aria-hidden="true"
            />
            <strong>{{ formatCurrency(sonrakiBakiye) }}</strong>
            <span
              v-if="sonucDurumu"
              class="etki-durum"
              :class="`etki-durum--${sonucDurumu}`"
              data-test="etki-durum"
            >{{ sonucDurumEtiketi }}</span>
          </div>
        </div>
      </div>

      <div class="form-panel">
        <div class="form-section-title">
          <i
            class="pi pi-wallet"
            aria-hidden="true"
          /> {{ cari?.ad || '-' }}
        </div>

        <div class="form-grid-2">
          <FormField
            :label="$t('odeme.tutar')"
            required
            :error="hatalar.tutar"
          >
            <template #default="{ id, hataId }">
              <InputNumber
                v-model="form.tutar"
                :input-id="id"
                :aria-describedby="hatalar.tutar ? hataId : undefined"
                :aria-invalid="hatalar.tutar ? 'true' : 'false'"
                :min="0"
                :min-fraction-digits="2"
                :max-fraction-digits="2"
                :placeholder="$t('common.amount')"
                class="w-full"
                data-test="odeme-tutar"
              />
            </template>
          </FormField>
          <FormField :label="$t('common.date')">
            <template #default="{ id }">
              <DatePicker
                v-model="form.hareketTarihi"
                :input-id="id"
                show-icon
                date-format="dd.mm.yy"
                class="w-full"
              />
            </template>
          </FormField>
        </div>

        <FormField
          :label="$t('odeme.yontem')"
          group
        >
          <template #default="{ etiketId }">
            <div
              class="yontem-btns"
              role="group"
              :aria-labelledby="etiketId"
            >
              <button
                v-for="y in yontemler"
                :key="y.value"
                type="button"
                class="yontem-btn"
                :class="{ aktif: form.odemeYontemi === y.value }"
                :aria-pressed="form.odemeYontemi === y.value ? 'true' : 'false'"
                :data-test="`odeme-yontem-${y.value}`"
                @click="yontemSec(y.value)"
              >
                <i
                  :class="y.icon"
                  aria-hidden="true"
                />
                {{ y.label }}
              </button>
            </div>
          </template>
        </FormField>

        <FormField
          v-if="form.odemeYontemi === 'NAKIT'"
          :label="$t('odeme.kasa')"
          required
          :error="hatalar.hesap"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="form.kasaId"
              :input-id="id"
              :aria-labelledby="etiketId"
              :options="kasaSecenekleri"
              option-label="ad"
              option-value="id"
              :filter="true"
              :placeholder="$t('common.select')"
              class="w-full"
              data-test="odeme-kasa"
            />
            <small class="alan-not">{{ $t('odeme.sadeceTlHesap') }}</small>
          </template>
        </FormField>

        <FormField
          v-else
          :label="$t('odeme.banka')"
          required
          :error="hatalar.hesap"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="form.bankaId"
              :input-id="id"
              :aria-labelledby="etiketId"
              :options="bankaSecenekleri"
              option-label="ad"
              option-value="id"
              :filter="true"
              :placeholder="$t('common.select')"
              class="w-full"
              data-test="odeme-banka"
            />
            <small class="alan-not">{{ $t('odeme.sadeceTlHesap') }}</small>
          </template>
        </FormField>

        <FormField :label="$t('odeme.fatura')">
          <template #default="{ id, etiketId }">
            <Select
              v-model="form.faturaId"
              :input-id="id"
              :aria-labelledby="etiketId"
              :options="faturaSecenekleri"
              option-label="etiket"
              option-value="id"
              :filter="true"
              :show-clear="true"
              :loading="faturalarYukleniyor"
              :placeholder="$t('odeme.faturaYok')"
              class="w-full"
              data-test="odeme-fatura"
            />
          </template>
        </FormField>

        <Message
          v-if="hatalar.cakisma"
          severity="error"
          :closable="false"
          role="alert"
        >
          {{ $t('odeme.kasaBankaCakismasi') }}
        </Message>

        <FormField :label="$t('odeme.aciklama')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="form.aciklama"
              rows="2"
              auto-resize
              :placeholder="$t('common.optional')"
              class="w-full"
            />
          </template>
        </FormField>
      </div>
    </div>

    <template #footer>
      <Button
        :label="$t('common.vazgec')"
        icon="pi pi-times"
        class="p-button-text"
        @click="$emit('update:visible', false)"
      />
      <Button
        :label="$t('odeme.kaydet')"
        icon="pi pi-check"
        class="p-button-success"
        :loading="kaydediliyor"
        data-test="odeme-kaydet"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { bankaAPI, faturaAPI, hareketAPI, kasaAPI } from '../../api/index.js'
import { unwrapList } from '../../api/utils/unwrap.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatCurrency, getLocalDateString } from '../../utils/format.js'
import { tlHesapMi } from '../../utils/paraBirimi.js'
import AppDialog from '../AppDialog.vue'
import FormField from '../FormField.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  /** Odemenin yapildigi cari (tedarikci). Dialog bu cariye sabitlenir. */
  cari: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'kaydedildi'])

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const yontemler = computed(() => [
  { value: 'NAKIT', label: t('odeme.nakit'), icon: 'pi pi-money-bill' },
  { value: 'HAVALE', label: t('odeme.havale'), icon: 'pi pi-building-columns' }
])

const kasaSecenekleri = ref([])
const bankaSecenekleri = ref([])
const faturalar = ref([])
const faturalarYukleniyor = ref(false)
const kaydediliyor = ref(false)
const hatalar = ref({})

const bosForm = () => ({
  tutar: null,
  hareketTarihi: new Date(),
  odemeYontemi: 'NAKIT',
  kasaId: null,
  bankaId: null,
  faturaId: null,
  aciklama: ''
})

const form = ref(bosForm())

// Acik tedarikci faturalari: yalnizca ALIS + KESILDI ve kalan tutari olanlar.
// Sunucu cari faturalarini tur ayrimi yapmadan dondurur; filtre istemcide.
const faturaSecenekleri = computed(() =>
  faturalar.value
    .filter((f) => f.tur === 'ALIS' && f.durum === 'KESILDI' && Number(f.kalanTutar) > 0)
    .map((f) => ({
      id: f.id,
      etiket: `${f.faturaNumarasi || `#${f.id}`} · ${formatCurrency(f.kalanTutar)}`
    }))
)

// Etki onizlemesi: odeme bakiyeyi AZALTIR (backend ODEME icin negatif delta yazar).
// Pozitif bakiyede cari alacagi azalir; sifir/negatifte borc artar (avans).
const mevcutBakiye = computed(() => {
  const b = props.cari?.bakiye
  return b == null || b === '' ? null : Number(b)
})
const sonrakiBakiye = computed(() =>
  mevcutBakiye.value == null ? null : mevcutBakiye.value - Number(form.value.tutar || 0)
)
const bakiyeOnizleme = computed(
  () => mevcutBakiye.value != null && Number(form.value.tutar || 0) > 0
)
const etkiMetni = computed(() =>
  mevcutBakiye.value != null && mevcutBakiye.value > 0
    ? t('odeme.etkiAzalir')
    : t('odeme.etkiBorcArtar')
)
const sonucDurumu = computed(() => {
  if (sonrakiBakiye.value == null) return null
  if (sonrakiBakiye.value > 0) return 'odenecek'
  if (sonrakiBakiye.value < 0) return 'tahsil'
  return 'notr'
})
const sonucDurumEtiketi = computed(() => {
  if (sonucDurumu.value === 'odenecek') return t('cariHesaplar.odenecek')
  if (sonucDurumu.value === 'tahsil') return t('cariHesaplar.tahsilEdilecek')
  if (sonucDurumu.value === 'notr') return t('cariHesaplar.bakiyeNotr')
  return ''
})

/** Kasa ve banka ayni odemede kullanilamaz: yontem degisince digeri temizlenir. */
const yontemSec = (yontem) => {
  form.value.odemeYontemi = yontem
  if (yontem === 'NAKIT') form.value.bankaId = null
  else form.value.kasaId = null
  hatalar.value = { ...hatalar.value, hesap: '' }
}

const dogrula = () => {
  const h = {}
  if (!(Number(form.value.tutar) > 0)) h.tutar = t('odeme.zorunlu')
  if (form.value.kasaId && form.value.bankaId) h.cakisma = t('odeme.kasaBankaCakismasi')
  if (form.value.odemeYontemi === 'NAKIT' && !form.value.kasaId) h.hesap = t('odeme.zorunlu')
  if (form.value.odemeYontemi === 'HAVALE' && !form.value.bankaId) h.hesap = t('odeme.zorunlu')
  hatalar.value = h
  return Object.keys(h).length === 0
}

const secenekleriYukle = async () => {
  if (!kasaSecenekleri.value.length) {
    try {
      // TL akislari dovizli hesaplarla calismaz; yalniz TL kasalar listelenir.
      kasaSecenekleri.value = unwrapList(await kasaAPI.getAll()).filter(tlHesapMi)
    } catch {
      kasaSecenekleri.value = []
    }
  }
  if (!bankaSecenekleri.value.length) {
    try {
      bankaSecenekleri.value = unwrapList(await bankaAPI.getAll()).filter(tlHesapMi)
    } catch {
      bankaSecenekleri.value = []
    }
  }
}

const faturalariYukle = async () => {
  if (!props.cari?.id) {
    faturalar.value = []
    return
  }
  faturalarYukleniyor.value = true
  try {
    faturalar.value = unwrapList(await faturaAPI.cariFaturalari(props.cari.id, { size: 200 }))
  } catch {
    faturalar.value = []
  } finally {
    faturalarYukleniyor.value = false
  }
}

watch(
  () => props.visible,
  async (acik) => {
    if (acik) {
      form.value = bosForm()
      hatalar.value = {}
      await Promise.allSettled([secenekleriYukle(), faturalariYukle()])
      // Fatura secilmemisse odeme avans olarak cariye islenir; kullanici
      // isterse acik faturayi secip fatura bakiyesini kapatir.
    } else {
      form.value = bosForm()
      hatalar.value = {}
    }
  }
)

const kaydet = async () => {
  // Buton `loading` ile kilitli olsa da Enter/form yollari ve hizli cift tiklama
  // atlayabiliyor; JS seviyesinde ikinci cagriyi reddet.
  if (kaydediliyor.value) return
  if (!props.cari?.id) return
  if (!dogrula()) return
  kaydediliyor.value = true
  try {
    await hareketAPI.create({
      cariHesapId: props.cari.id,
      tur: 'ODEME',
      tutar: form.value.tutar,
      odemeYontemi: form.value.odemeYontemi,
      // Kasa ve banka ayni anda gonderilmez; backend ikisini birlikte reddeder.
      kasaId: form.value.odemeYontemi === 'NAKIT' ? form.value.kasaId : null,
      bankaId: form.value.odemeYontemi === 'HAVALE' ? form.value.bankaId : null,
      faturaId: form.value.faturaId || null,
      aciklama: form.value.aciklama || null,
      hareketTarihi: getLocalDateString(form.value.hareketTarihi) || null
    })
    toastBildirim.basarili(t('odeme.kaydedildi'))
    emit('kaydedildi')
    emit('update:visible', false)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('common.islemBasarisiz'))
  } finally {
    kaydediliyor.value = false
  }
}
</script>

<style scoped>
.odeme-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}
.etki-bandi {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  padding: var(--space-5) var(--space-6);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-md);
  background: var(--warning-soft);
}
.etki-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--warning-text);
  font-size: var(--font-lg);
  flex-shrink: 0;
}
.etki-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.etki-icerik strong {
  font-size: var(--font-md);
  color: var(--text-primary);
}
.etki-bakiye {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--font-md);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.etki-bakiye > i {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.etki-bakiye > strong {
  color: var(--warning-text);
}
.etki-durum {
  display: inline-flex;
  align-items: center;
  padding: 1px var(--space-3);
  border: 1px solid transparent;
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
}
.etki-durum--odenecek {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.etki-durum--tahsil {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.etki-durum--notr {
  background: var(--bg-muted);
  color: var(--text-muted);
  border-color: var(--border);
}
.form-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.form-section-title {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  font-size: var(--font-md);
  font-weight: var(--weight-bold);
  text-transform: uppercase;
  letter-spacing: 0.4px;
  color: var(--text-secondary);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--border);
  overflow-wrap: anywhere;
}
.form-section-title i {
  color: var(--accent-text);
}
.form-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
}
.w-full {
  width: 100%;
}
.alan-not {
  display: block;
  margin-top: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-muted);
  line-height: 1.4;
}
/* Yontem secimi: 44px dokunma hedefi, klavye odagi gorunur. */
.yontem-btns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
.yontem-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  min-height: 44px;
  padding: var(--space-3) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  transition: border-color 150ms ease-out, background-color 150ms ease-out, color 150ms ease-out;
}
.yontem-btn:hover {
  border-color: var(--accent);
  color: var(--text-primary);
}
.yontem-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.yontem-btn.aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  /* --accent 13px metinde AA vermiyor; --accent-text tema tarafindan >=5:1 turetilir. */
  color: var(--accent-text);
}
@media (max-width: 480px) {
  .form-grid-2 {
    grid-template-columns: 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .yontem-btn {
    transition: none;
  }
}
</style>
