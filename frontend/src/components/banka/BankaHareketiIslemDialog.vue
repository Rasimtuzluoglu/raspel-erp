<template>
  <AppDialog
    :visible="visible"
    modal
    :header="t('bankaMutabakat.isleBaslik')"
    size="md"
    :dismissable-mask="false"
    @update:visible="kapat"
  >
    <div
      class="islem-form"
      data-test="banka-islem-dialog"
    >
      <div
        class="islem-ozet"
        data-test="islem-ozet"
      >
        <div class="ozet-satir">
          <span>{{ t('common.date') }}</span>
          <strong>{{ formatTarih(hareket?.tarih) }}</strong>
        </div>
        <div class="ozet-satir genis">
          <span>{{ t('common.description') }}</span>
          <strong>{{ hareket?.aciklama || '-' }}</strong>
        </div>
        <div class="ozet-satir">
          <span>{{ t('bankaMutabakat.yon') }}</span>
          <strong :class="giris ? 'pozitif' : 'negatif'">
            {{ giris ? t('bankaMutabakat.giris') : t('bankaMutabakat.cikis') }}
          </strong>
        </div>
        <div class="ozet-satir">
          <span>{{ t('common.amount') }}</span>
          <strong>{{ formatPara(tutar, 'TRY') }}</strong>
        </div>
      </div>

      <Message
        v-if="hataMesaji"
        severity="error"
        :closable="false"
        role="alert"
        data-test="islem-hata"
      >
        {{ hataMesaji }}
      </Message>
      <Message
        v-if="secenekHatasi"
        severity="warn"
        :closable="false"
        role="alert"
        data-test="islem-secenek-hata"
      >
        {{ secenekHatasi }}
      </Message>

      <FormField
        :label="t('bankaMutabakat.islemTuru')"
        group
        required
      >
        <template #default="{ etiketId }">
          <div
            class="tur-btns"
            role="group"
            :aria-labelledby="etiketId"
          >
            <button
              v-for="secenek in islemSecenekleri"
              :key="secenek.value"
              type="button"
              class="tur-btn"
              :class="{ aktif: form.islemTipi === secenek.value }"
              :aria-pressed="form.islemTipi === secenek.value ? 'true' : 'false'"
              :data-test="`islem-tur-${secenek.value}`"
              @click="turSec(secenek.value)"
            >
              <i
                :class="secenek.icon"
                aria-hidden="true"
              />
              <span>{{ secenek.label }}</span>
            </button>
          </div>
        </template>
      </FormField>

      <!-- Cari tahsilat / odeme -->
      <template v-if="cariTur">
        <FormField
          :label="t('bankaMutabakat.cariHesap')"
          required
          :error="hatalar.cari"
        >
          <template #default="{ id, hataId }">
            <Select
              v-model="form.cariId"
              :input-id="id"
              :aria-describedby="hatalar.cari ? hataId : undefined"
              :aria-invalid="hatalar.cari ? 'true' : 'false'"
              :options="cariSecenekleri"
              option-label="etiket"
              option-value="id"
              :filter="true"
              :loading="seceneklerYukleniyor"
              :placeholder="t('bankaMutabakat.cariSecin')"
              class="w-full"
              data-test="islem-cari"
              @change="cariDegisti"
            />
          </template>
        </FormField>
        <FormField
          :label="t('bankaMutabakat.fatura')"
          :hint="t('bankaMutabakat.faturaIpucu')"
        >
          <template #default="{ id, etiketId }">
            <Select
              v-model="form.faturaId"
              :input-id="id"
              :aria-labelledby="etiketId"
              :options="faturaSecenekleri"
              option-label="etiket"
              option-value="id"
              :filter="true"
              :disabled="!form.cariId"
              :loading="seceneklerYukleniyor"
              :placeholder="t('bankaMutabakat.faturaBaglamaAvans')"
              class="w-full"
              data-test="islem-fatura"
            />
          </template>
        </FormField>
      </template>

      <!-- Masraf / banka ucreti -->
      <template v-else-if="form.islemTipi === 'MASRAF'">
        <div class="form-grid-2">
          <FormField
            :label="t('bankaMutabakat.kategori')"
            required
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="form.kategori"
                :input-id="id"
                :aria-labelledby="etiketId"
                :options="kategoriSecenekleri"
                option-label="etiket"
                option-value="value"
                class="w-full"
                data-test="islem-kategori"
              />
            </template>
          </FormField>
          <FormField
            :label="t('bankaMutabakat.kdvOrani')"
            :error="hatalar.kdvOrani"
          >
            <template #default="{ id, hataId }">
              <InputNumber
                v-model="form.kdvOrani"
                :input-id="id"
                :aria-describedby="hatalar.kdvOrani ? hataId : undefined"
                :aria-invalid="hatalar.kdvOrani ? 'true' : 'false'"
                :min="0"
                :max="100"
                :min-fraction-digits="0"
                :max-fraction-digits="2"
                class="w-full"
                data-test="islem-kdv"
              />
            </template>
          </FormField>
        </div>
      </template>

      <!-- Virman / transfer -->
      <template v-else-if="form.islemTipi === 'VIRMAN'">
        <div class="form-grid-2">
          <FormField
            :label="t('bankaMutabakat.hedefTur')"
            required
          >
            <template #default="{ id, etiketId }">
              <Select
                v-model="form.hedefTur"
                :input-id="id"
                :aria-labelledby="etiketId"
                :options="hedefTurSecenekleri"
                option-label="etiket"
                option-value="value"
                class="w-full"
                data-test="islem-hedef-tur"
                @change="hedefTurDegisti"
              />
            </template>
          </FormField>
          <FormField
            :label="form.hedefTur === 'BANKA' ? t('bankaMutabakat.hedefBanka') : t('bankaMutabakat.hedefKasa')"
            required
            :error="hatalar.hedef"
          >
            <template #default="{ id, etiketId, hataId }">
              <Select
                v-model="form.hedefId"
                :input-id="id"
                :aria-labelledby="etiketId"
                :aria-describedby="hatalar.hedef ? hataId : undefined"
                :aria-invalid="hatalar.hedef ? 'true' : 'false'"
                :options="hedefSecenekleri"
                option-label="etiket"
                option-value="id"
                :filter="true"
                :loading="seceneklerYukleniyor"
                :placeholder="form.hedefTur === 'BANKA' ? t('bankaMutabakat.hedefBankaSecin') : t('bankaMutabakat.hedefKasaSecin')"
                class="w-full"
                data-test="islem-hedef"
              />
            </template>
          </FormField>
        </div>
        <div
          class="bilgi-notu"
          :class="{ 'bilgi-notu--uyari': yetersizBakiye }"
          data-test="islem-virman-notu"
        >
          <i
            :class="yetersizBakiye ? 'pi pi-exclamation-triangle' : 'pi pi-info-circle'"
            aria-hidden="true"
          />
          <span
            v-if="yetersizBakiye"
            data-test="islem-yetersiz-bakiye"
          >
            {{ yetersizBakiyeMesaji }}
          </span>
          <span v-else>
            {{ giris ? t('bankaMutabakat.virmanAlacagaNot') : t('bankaMutabakat.virmanBorcaNot') }}
          </span>
        </div>
      </template>

      <FormField
        :label="t('bankaMutabakat.aciklama')"
        :error="hatalar.aciklama"
      >
        <template #default="{ id, hataId }">
          <Textarea
            :id="id"
            v-model="form.aciklama"
            rows="2"
            auto-resize
            maxlength="500"
            :aria-describedby="hatalar.aciklama ? hataId : undefined"
            :aria-invalid="hatalar.aciklama ? 'true' : 'false'"
            :placeholder="t('bankaMutabakat.aciklamaPlaceholder')"
            class="w-full"
            data-test="islem-aciklama"
          />
        </template>
      </FormField>
    </div>

    <template #footer>
      <Button
        :label="t('common.vazgec')"
        icon="pi pi-times"
        class="p-button-text"
        :disabled="isleniyor"
        data-test="islem-vazgec"
        @click="kapat"
      />
      <Button
        :label="t('bankaMutabakat.isle')"
        icon="pi pi-check"
        :loading="isleniyor"
        :disabled="yetersizBakiye"
        data-test="islem-kaydet"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { bankaAPI, bankaMutabakatAPI, cariHesapAPI, faturaAPI, kasaAPI } from '../../api/index.js'
import { unwrapList } from '../../api/utils/unwrap.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatPara, formatTarih } from '../../utils/format.js'
import { tlHesapMi } from '../../utils/paraBirimi.js'
import AppDialog from '../AppDialog.vue'
import FormField from '../FormField.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  /** Banka hesabi (nesne veya id). */
  banka: { type: [Object, Number, String], default: null },
  /** Islenecek ekstre satiri (tarih, aciklama, borc, alacak, id). */
  hareket: { type: Object, default: null }
})

const emit = defineEmits(['update:visible', 'isledi'])

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const bankaId = computed(() => {
  const b = props.banka
  return b && typeof b === 'object' ? b.id : b
})

const tutar = computed(() => {
  const h = props.hareket || {}
  return Number(h.alacak) > 0 ? Number(h.alacak) : Number(h.borc) || 0
})
// Alacak > 0 ise banka hesabina GIRIS, borc > 0 ise CIKIS satiridir.
const giris = computed(() => Number(props.hareket?.alacak) > 0)

const islemSecenekleri = computed(() =>
  giris.value
    ? [
        { value: 'CARI_TAHSILAT', label: t('bankaMutabakat.turCariTahsilat'), icon: 'pi pi-user-plus' },
        { value: 'BANKA_GELIRI', label: t('bankaMutabakat.turBankaGeliri'), icon: 'pi pi-percentage' },
        { value: 'VIRMAN', label: t('bankaMutabakat.turVirman'), icon: 'pi pi-arrows-h' }
      ]
    : [
        { value: 'CARI_ODEME', label: t('bankaMutabakat.turCariOdeme'), icon: 'pi pi-user-minus' },
        { value: 'MASRAF', label: t('bankaMutabakat.turMasraf'), icon: 'pi pi-receipt' },
        { value: 'VIRMAN', label: t('bankaMutabakat.turVirman'), icon: 'pi pi-arrows-h' }
      ]
)

const varsayilanTip = () => islemSecenekleri.value[0]?.value || null

const kategoriSecenekleri = computed(() => [
  { value: 'BANKA_UCRETI', etiket: t('bankaMutabakat.kategoriBankaUcreti') },
  { value: 'BANKA_MASRAFI', etiket: t('bankaMutabakat.kategoriBankaMasrafi') },
  { value: 'FAIZ_GIDERI', etiket: t('bankaMutabakat.kategoriFaizGideri') },
  { value: 'DIGER', etiket: t('bankaMutabakat.kategoriDiger') }
])

const hedefTurSecenekleri = computed(() => [
  { value: 'BANKA', etiket: t('bankaMutabakat.hedefBanka') },
  { value: 'KASA', etiket: t('bankaMutabakat.hedefKasa') }
])

const cariler = ref([])
const faturalar = ref([])
const bankalar = ref([])
const kasalar = ref([])
const seceneklerYukleniyor = ref(false)
const secenekHatasi = ref('')
const isleniyor = ref(false)
const hataMesaji = ref('')
const hatalar = ref({})

const bosForm = () => ({
  islemTipi: varsayilanTip(),
  cariId: null,
  faturaId: null,
  kategori: 'BANKA_UCRETI',
  kdvOrani: 0,
  hedefTur: 'BANKA',
  hedefId: null,
  aciklama: ''
})

const form = ref(bosForm())

const cariTur = computed(() => ['CARI_TAHSILAT', 'CARI_ODEME'].includes(form.value.islemTipi))

const cariAdi = (c) => c?.ad || c?.unvan || c?.cariAd || `#${c?.id ?? ''}`

const cariSecenekleri = computed(() =>
  cariler.value.map((c) => ({
    id: c.id,
    etiket: `${cariAdi(c)} · ${formatPara(c.bakiye ?? 0, 'TRY')}`
  }))
)

// Secili cariye ait, kesilmis, kalan tutari olan ve yonle uyumlu faturalar.
const faturaSecenekleri = computed(() => {
  const avans = { id: null, etiket: t('bankaMutabakat.faturaBaglamaAvans') }
  if (!form.value.cariId) return [avans]
  const yonTur = form.value.islemTipi === 'CARI_TAHSILAT' ? 'SATIS' : 'ALIS'
  const liste = faturalar.value
    .filter((f) =>
      Number(f.cariHesapId) === Number(form.value.cariId) &&
      f.durum === 'KESILDI' &&
      !['ODENDI', 'IPTAL'].includes(f.odemeDurumu) &&
      Number(f.kalanTutar ?? f.genelToplam ?? 0) > 0 &&
      f.tur === yonTur)
    .map((f) => ({
      id: f.id,
      etiket: `#${f.faturaNumarasi || f.id} · ${formatPara(f.kalanTutar ?? f.genelToplam ?? 0, 'TRY')}`
    }))
  return [avans, ...liste]
})

const hedefSecenekleri = computed(() => {
  if (form.value.hedefTur === 'KASA') {
    return kasalar.value.map((k) => ({
      id: k.id,
      etiket: `${k.ad || k.kasaAd || `#${k.id}`} · ${formatPara(k.bakiye ?? 0, 'TRY')}`,
      bakiye: Number(k.bakiye ?? 0)
    }))
  }
  return bankalar.value
    .filter((b) => Number(b.id) !== Number(bankaId.value))
    .map((b) => ({
      id: b.id,
      etiket: `${b.ad || `#${b.id}`} · ${formatPara(b.bakiye ?? 0, 'TRY')}`,
      bakiye: Number(b.bakiye ?? 0)
    }))
})

const seciliHedef = computed(() =>
  hedefSecenekleri.value.find((s) => Number(s.id) === Number(form.value.hedefId)) || null
)

// Alacak (giris) satirinda virman hedef hesaptan cikis yapar; hedef bakiye yeterli olmali.
const yetersizBakiye = computed(() =>
  form.value.islemTipi === 'VIRMAN' &&
  giris.value &&
  !!seciliHedef.value &&
  Number(seciliHedef.value.bakiye) < tutar.value
)

const yetersizBakiyeMesaji = computed(() =>
  t('bankaMutabakat.yetersizBakiye', {
    bakiye: formatPara(seciliHedef.value?.bakiye ?? 0, 'TRY'),
    tutar: formatPara(tutar.value, 'TRY')
  })
)

const secenekleriYukle = async () => {
  seceneklerYukleniyor.value = true
  secenekHatasi.value = ''
  const sonuclar = await Promise.allSettled([
    cariHesapAPI.getAll({ size: 500 }),
    faturaAPI.getAll({ size: 500 }),
    bankaAPI.getAll(),
    kasaAPI.getAll()
  ])
  if (sonuclar[0].status === 'fulfilled') cariler.value = unwrapList(sonuclar[0].value)
  if (sonuclar[1].status === 'fulfilled') faturalar.value = unwrapList(sonuclar[1].value)
  // Mutabakat islemleri TL akisidir; dovizli hesaplar hedef olarak secilemez.
  if (sonuclar[2].status === 'fulfilled') bankalar.value = unwrapList(sonuclar[2].value).filter(tlHesapMi)
  if (sonuclar[3].status === 'fulfilled') kasalar.value = unwrapList(sonuclar[3].value).filter(tlHesapMi)
  if (sonuclar.some((s) => s.status === 'rejected')) {
    secenekHatasi.value = t('bankaMutabakat.seceneklerYuklenemedi')
  }
  seceneklerYukleniyor.value = false
}

watch(
  () => props.visible,
  async (acik) => {
    if (acik) {
      form.value = bosForm()
      hatalar.value = {}
      hataMesaji.value = ''
      if (form.value.islemTipi === 'BANKA_GELIRI') {
        form.value.aciklama = props.hareket?.aciklama || ''
      }
      await secenekleriYukle()
    } else {
      hatalar.value = {}
      hataMesaji.value = ''
    }
  },
  { immediate: true }
)

const kapat = () => {
  if (isleniyor.value) return
  emit('update:visible', false)
}

const turSec = (tip) => {
  if (form.value.islemTipi === tip) return
  form.value.islemTipi = tip
  form.value.cariId = null
  form.value.faturaId = null
  form.value.hedefId = null
  hatalar.value = {}
  hataMesaji.value = ''
  if (tip === 'BANKA_GELIRI' && !form.value.aciklama) {
    form.value.aciklama = props.hareket?.aciklama || ''
  }
}

const cariDegisti = () => {
  form.value.faturaId = null
}

const hedefTurDegisti = () => {
  form.value.hedefId = null
  hatalar.value = { ...hatalar.value, hedef: '' }
}

const dogrula = () => {
  const h = {}
  if (cariTur.value && !form.value.cariId) {
    h.cari = t('bankaMutabakat.cariZorunlu')
  }
  if (form.value.islemTipi === 'VIRMAN') {
    if (!form.value.hedefId) {
      h.hedef = t('bankaMutabakat.hedefZorunlu')
    } else if (yetersizBakiye.value) {
      h.hedef = yetersizBakiyeMesaji.value
    }
  }
  if (form.value.islemTipi === 'MASRAF') {
    const kdv = Number(form.value.kdvOrani ?? 0)
    if (Number.isNaN(kdv) || kdv < 0 || kdv > 100) {
      h.kdvOrani = t('bankaMutabakat.kdvGecersiz')
    }
  }
  if ((form.value.aciklama || '').length > 500) {
    h.aciklama = t('bankaMutabakat.aciklamaCokUzun')
  }
  hatalar.value = h
  return Object.keys(h).length === 0
}

const payloadOlustur = () => {
  const tip = form.value.islemTipi
  const aciklama = (form.value.aciklama || '').trim()
  if (tip === 'CARI_TAHSILAT' || tip === 'CARI_ODEME') {
    const govde = { islemTipi: tip, cariId: form.value.cariId }
    if (form.value.faturaId) govde.faturaId = form.value.faturaId
    if (aciklama) govde.aciklama = aciklama
    return govde
  }
  if (tip === 'MASRAF') {
    return {
      islemTipi: tip,
      kategori: form.value.kategori || 'BANKA_UCRETI',
      kdvOrani: Number(form.value.kdvOrani ?? 0),
      aciklama
    }
  }
  if (tip === 'BANKA_GELIRI') {
    const govde = { islemTipi: tip }
    if (aciklama) govde.aciklama = aciklama
    return govde
  }
  const govde = {
    islemTipi: 'VIRMAN',
    hedefTur: form.value.hedefTur,
    hedefId: form.value.hedefId
  }
  if (aciklama) govde.aciklama = aciklama
  return govde
}

const kaydet = async () => {
  // Cift tiklama / Enter korumasi: istek ucustayken ikinci gonderimi reddet.
  if (isleniyor.value) return
  if (!bankaId.value || !props.hareket?.id) return
  if (!dogrula()) return
  isleniyor.value = true
  hataMesaji.value = ''
  try {
    await bankaMutabakatAPI.isle(bankaId.value, props.hareket.id, payloadOlustur())
    toastBildirim.basarili(t('bankaMutabakat.isleBasarili'))
    emit('isledi')
    emit('update:visible', false)
  } catch (err) {
    const mesaj = err?.response?.data?.message || t('bankaMutabakat.islemBasarisiz')
    hataMesaji.value = mesaj
    toastBildirim.hata(mesaj)
  } finally {
    isleniyor.value = false
  }
}
</script>

<style scoped>
.islem-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.islem-ozet {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.ozet-satir {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.ozet-satir.genis {
  grid-column: 1 / -1;
}
.ozet-satir span {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-weight: var(--weight-semibold);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.ozet-satir strong {
  font-size: var(--font-md);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.pozitif {
  color: var(--success-text);
}
.negatif {
  color: var(--danger-text);
}
.tur-btns {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
}
.tur-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  transition: border-color 150ms ease-out, background-color 150ms ease-out, color 150ms ease-out;
}
.tur-btn:hover {
  border-color: var(--accent);
  color: var(--text-primary);
}
.tur-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.tur-btn.aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.form-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-5);
}
.bilgi-notu {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
}
.bilgi-notu--uyari {
  border-color: var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-on-soft);
}
.bilgi-notu i {
  margin-top: 2px;
  flex-shrink: 0;
}
.w-full {
  width: 100%;
}
@media (max-width: 560px) {
  .islem-ozet,
  .form-grid-2,
  .tur-btns {
    grid-template-columns: 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .tur-btn {
    transition: none;
  }
}
</style>
