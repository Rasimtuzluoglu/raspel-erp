<template>
  <AppDialog
    :visible="visible"
    :header="duzenlemeMi ? t('posKampanyalar.duzenle') : t('posKampanyalar.yeniKampanya')"
    modal
    size="md"
    :breakpoints="{ '640px': '94vw' }"
    :closable="!kaydediliyor"
    @update:visible="gorunurlukDegisti"
  >
    <p
      v-if="hata"
      class="form-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      {{ hata }}
    </p>

    <div class="kampanya-form-grid">
      <FormField
        class="tam"
        :label="t('posKampanyalar.kampanyaAdi')"
        required
        :error="hatalar.ad"
      >
        <template #default="{ id, hatali }">
          <InputText
            :id="id"
            v-model="form.ad"
            data-test="kampanya-ad"
            class="w-full"
            maxlength="200"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.tur')"
        required
        :error="hatalar.tur"
      >
        <template #default="{ id, etiketId, hatali }">
          <Dropdown
            :id="id"
            v-model="form.tur"
            data-test="kampanya-tur"
            :options="turSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-labelledby="etiketId"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.kapsam')"
        required
        :error="hatalar.kapsam"
      >
        <template #default="{ id, etiketId, hatali }">
          <Dropdown
            :id="id"
            v-model="form.kapsamTuru"
            data-test="kampanya-kapsam"
            :options="kapsamSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-labelledby="etiketId"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.hedefSegment')"
        :error="hatalar.segment"
      >
        <template #default="{ id, etiketId, hatali }">
          <Dropdown
            :id="id"
            v-model="form.hedefSegment"
            data-test="kampanya-segment"
            :options="segmentSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-labelledby="etiketId"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        v-if="form.kapsamTuru === 'URUN'"
        class="tam"
        :label="t('posKampanyalar.hedef')"
        required
        :error="hatalar.hedef"
      >
        <template #default="{ id, etiketId, hatali }">
          <Dropdown
            :id="id"
            v-model="form.hedefDeger"
            data-test="kampanya-hedef"
            :options="stokSecenekleri"
            option-label="ad"
            option-value="id"
            filter
            :placeholder="t('posKampanyalar.hedefSecin')"
            class="w-full"
            :aria-labelledby="etiketId"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        v-else-if="form.kapsamTuru === 'KATEGORI'"
        class="tam"
        :label="t('posKampanyalar.hedefKategori')"
        required
        :error="hatalar.hedef"
      >
        <template #default="{ id, hatali }">
          <InputText
            :id="id"
            v-model="form.hedefDeger"
            class="w-full"
            maxlength="300"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        v-else-if="form.kapsamTuru === 'MARKA'"
        class="tam"
        :label="t('posKampanyalar.hedefMarka')"
        required
        :error="hatalar.hedef"
      >
        <template #default="{ id, hatali }">
          <InputText
            :id="id"
            v-model="form.hedefDeger"
            class="w-full"
            maxlength="300"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        v-if="form.tur === 'YUZDE'"
        :label="t('posKampanyalar.yuzdeDegeri')"
        required
        :error="hatalar.deger"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.deger"
            :input-id="id"
            data-test="kampanya-deger"
            :min="0"
            :max="100"
            :min-fraction-digits="0"
            :max-fraction-digits="2"
            suffix=" %"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        v-else-if="form.tur === 'TUTAR'"
        :label="t('posKampanyalar.tutarDegeri')"
        required
        :error="hatalar.deger"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.deger"
            :input-id="id"
            data-test="kampanya-deger"
            :min="0"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        v-if="form.tur === 'AL_X_ODE_Y'"
        :label="t('posKampanyalar.alAdet')"
        required
        :error="hatalar.alOde"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.alAdet"
            :input-id="id"
            data-test="kampanya-al-adet"
            :min="2"
            :max="9999"
            :min-fraction-digits="0"
            :max-fraction-digits="0"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        v-if="form.tur === 'AL_X_ODE_Y'"
        :label="t('posKampanyalar.odeAdet')"
        required
        :error="hatalar.alOde"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.odeAdet"
            :input-id="id"
            data-test="kampanya-ode-adet"
            :min="1"
            :max="9998"
            :min-fraction-digits="0"
            :max-fraction-digits="0"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.minTutar')"
        :error="hatalar.minTutar"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.minTutar"
            :input-id="id"
            :min="0"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.minAdet')"
        :error="hatalar.minAdet"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.minAdet"
            :input-id="id"
            :min="0"
            :min-fraction-digits="0"
            :max-fraction-digits="2"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.maksimumIndirim')"
        :error="hatalar.maksimumIndirim"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.maksimumIndirim"
            :input-id="id"
            :min="0"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.oncelik')"
        :error="hatalar.oncelik"
      >
        <template #default="{ id, hatali }">
          <InputNumber
            v-model="form.oncelik"
            :input-id="id"
            :min="0"
            :max="10000"
            :min-fraction-digits="0"
            :max-fraction-digits="0"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.kuponKodu')"
        :hint="t('posKampanyalar.kuponKoduIpucu')"
        :error="hatalar.kupon"
      >
        <template #default="{ id, hatali }">
          <InputText
            :id="id"
            v-model="form.kuponKodu"
            data-test="kampanya-kupon"
            class="w-full"
            maxlength="50"
            autocomplete="off"
            autocapitalize="characters"
            spellcheck="false"
            :invalid="hatali"
            @blur="kuponNormalize"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.gecerliBaslangic')"
        :error="hatalar.tarih"
      >
        <template #default="{ id, hatali }">
          <DatePicker
            v-model="form.gecerliBaslangic"
            :input-id="id"
            date-format="dd.mm.yy"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.gecerliBitis')"
        :error="hatalar.tarih"
      >
        <template #default="{ id, hatali }">
          <DatePicker
            v-model="form.gecerliBitis"
            :input-id="id"
            date-format="dd.mm.yy"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.birlesebilir')"
        group
      >
        <template #default="{ etiketId }">
          <label class="anahtar-satir">
            <InputSwitch
              v-model="form.birlesebilir"
              :aria-labelledby="etiketId"
            />
            <span>{{ t('posKampanyalar.birlesebilirAciklama') }}</span>
          </label>
        </template>
      </FormField>

      <FormField
        :label="t('posKampanyalar.aktif')"
        group
      >
        <template #default="{ etiketId }">
          <label class="anahtar-satir">
            <InputSwitch
              v-model="form.aktif"
              :aria-labelledby="etiketId"
            />
            <span>{{ t('posKampanyalar.aktifAciklama') }}</span>
          </label>
        </template>
      </FormField>

      <FormField
        class="tam"
        :label="t('posKampanyalar.aciklama')"
        :error="hatalar.aciklama"
      >
        <template #default="{ id, hatali }">
          <Textarea
            :id="id"
            v-model="form.aciklama"
            rows="2"
            maxlength="500"
            class="w-full"
            :invalid="hatali"
          />
        </template>
      </FormField>
    </div>

    <template #footer>
      <Button
        :label="t('common.cancel')"
        severity="secondary"
        text
        :disabled="kaydediliyor"
        @click="kapat"
      />
      <Button
        :label="t('posKampanyalar.kaydet')"
        icon="pi pi-check"
        :loading="kaydediliyor"
        data-test="pos-kampanya-kaydet"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import FormField from './FormField.vue'
import { getLocalDateString } from '../utils/format.js'
import { KAMPANYA_KAPSAMLARI, KAMPANYA_TURLERI, kurusYuvarla } from '../utils/posKampanya.js'

/**
 * POS kampanya olusturma/duzenleme formu.
 *
 * Dogrulama backend `PosKampanyaService` kurallariyla ayni tutulur (yuzde
 * 0-100, tutar > 0, X al Y ode: al >= 2 ve 1 <= ode < al, kupon kodu
 * [A-Z0-9_-], oncelik 0-10000, baslangic <= bitis). `hedefAd` gonderilmez;
 * URUN kapsaminda `hedefDeger` stok id'sinin metnidir.
 */
const props = defineProps({
  visible: { type: Boolean, default: false },
  kampanya: { type: Object, default: null },
  stoklar: { type: Array, default: () => [] },
  kaydediliyor: { type: Boolean, default: false },
  hata: { type: String, default: '' }
})

const emit = defineEmits(['update:visible', 'kaydet'])
const { t } = useI18n()

const duzenlemeMi = computed(() => Boolean(props.kampanya?.id))

const bosForm = () => ({
  ad: '',
  aciklama: '',
  tur: 'YUZDE',
  kapsamTuru: 'TUM_SEPET',
  hedefDeger: '',
  deger: null,
  alAdet: 2,
  odeAdet: 1,
  minTutar: null,
  minAdet: null,
  maksimumIndirim: null,
  kuponKodu: '',
  hedefSegment: '',
  oncelik: 100,
  birlesebilir: true,
  gecerliBaslangic: null,
  gecerliBitis: null,
  aktif: true
})

const form = ref(bosForm())
const hatalar = ref({})

const turSecenekleri = computed(() => [
  { label: t('posKampanyalar.turYuzde'), value: 'YUZDE' },
  { label: t('posKampanyalar.turTutar'), value: 'TUTAR' },
  { label: t('posKampanyalar.turAlXOdeY'), value: 'AL_X_ODE_Y' }
])

const kapsamSecenekleri = computed(() => [
  { label: t('posKampanyalar.kapsamTumSepet'), value: 'TUM_SEPET' },
  { label: t('posKampanyalar.kapsamUrun'), value: 'URUN' },
  { label: t('posKampanyalar.kapsamKategori'), value: 'KATEGORI' },
  { label: t('posKampanyalar.kapsamMarka'), value: 'MARKA' }
])

const segmentSecenekleri = computed(() => [
  { label: t('posKampanyalar.segmentTum'), value: '' },
  { label: t('posKampanyalar.segmentYeni'), value: 'YENI_MUSTERI' },
  { label: t('posKampanyalar.segmentSadik'), value: 'SADIK_MUSTERI' },
  { label: t('posKampanyalar.segmentBorclu'), value: 'BORCLU_MUSTERI' },
  { label: t('posKampanyalar.segmentPuanli'), value: 'PUANLI_MUSTERI' }
])

const stokSecenekleri = computed(() =>
  (props.stoklar || []).map((s) => ({ id: String(s.id), ad: s.ad }))
)

const tarihDegeri = (v) => {
  if (!v) return null
  const s = String(v).slice(0, 10)
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s)
  if (!m) return null
  return new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]))
}

const formuDoldur = () => {
  const k = props.kampanya
  if (!k) {
    form.value = bosForm()
  } else {
    form.value = {
      ...bosForm(),
      ad: k.ad || '',
      aciklama: k.aciklama || '',
      tur: KAMPANYA_TURLERI.includes(k.tur) ? k.tur : 'YUZDE',
      kapsamTuru: KAMPANYA_KAPSAMLARI.includes(k.kapsamTuru) ? k.kapsamTuru : 'TUM_SEPET',
      hedefDeger: k.hedefDeger != null ? String(k.hedefDeger) : '',
      deger: k.deger != null ? Number(k.deger) : null,
      alAdet: k.alAdet != null ? Number(k.alAdet) : 2,
      odeAdet: k.odeAdet != null ? Number(k.odeAdet) : 1,
      minTutar: k.minTutar != null ? Number(k.minTutar) : null,
      minAdet: k.minAdet != null ? Number(k.minAdet) : null,
      maksimumIndirim: k.maksimumIndirim != null ? Number(k.maksimumIndirim) : null,
      kuponKodu: k.kuponKodu || '',
      hedefSegment: k.hedefSegment || '',
      oncelik: k.oncelik != null ? Number(k.oncelik) : 100,
      birlesebilir: k.birlesebilir !== false,
      gecerliBaslangic: tarihDegeri(k.gecerliBaslangic),
      gecerliBitis: tarihDegeri(k.gecerliBitis),
      aktif: k.aktif !== false
    }
  }
  hatalar.value = {}
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) formuDoldur()
  },
  { immediate: true }
)

const bosMu = (v) => v === null || v === undefined || v === ''

const kuponNormalize = () => {
  form.value.kuponKodu = String(form.value.kuponKodu || '')
    .trim()
    .toUpperCase()
}

const dogrula = () => {
  const h = {}
  const ad = String(form.value.ad || '').trim()
  if (!ad) h.ad = t('posKampanyalar.dogrulamaAd')
  else if (ad.length > 200) h.ad = t('posKampanyalar.dogrulamaAd')

  if (!KAMPANYA_TURLERI.includes(form.value.tur)) {
    h.tur = t('posKampanyalar.dogrulamaTur')
  }
  if (!KAMPANYA_KAPSAMLARI.includes(form.value.kapsamTuru)) {
    h.kapsam = t('posKampanyalar.dogrulamaKapsam')
  }

  const kapsam = form.value.kapsamTuru
  const hedef = String(form.value.hedefDeger ?? '').trim()
  if (kapsam !== 'TUM_SEPET') {
    if (!hedef) h.hedef = t('posKampanyalar.dogrulamaHedef')
    else if (kapsam === 'URUN' && !/^\d+$/.test(hedef)) {
      h.hedef = t('posKampanyalar.dogrulamaHedef')
    }
  }

  if (form.value.tur === 'YUZDE') {
    const d = Number(form.value.deger)
    if (!(d > 0 && d <= 100)) h.deger = t('posKampanyalar.dogrulamaYuzde')
  } else if (form.value.tur === 'TUTAR') {
    const d = Number(form.value.deger)
    if (!(d > 0)) h.deger = t('posKampanyalar.dogrulamaTutar')
  } else if (form.value.tur === 'AL_X_ODE_Y') {
    const al = Number(form.value.alAdet)
    const ode = Number(form.value.odeAdet)
    if (
      !Number.isInteger(al) ||
      !Number.isInteger(ode) ||
      al < 2 ||
      ode < 1 ||
      ode >= al
    ) {
      h.alOde = t('posKampanyalar.dogrulamaAlOde')
    }
  }

  const sayisalAlan = (deger, anahtar, mesajAnahtari) => {
    if (bosMu(deger)) return
    if (Number(deger) < 0) h[anahtar] = t(mesajAnahtari)
  }
  sayisalAlan(form.value.minTutar, 'minTutar', 'posKampanyalar.dogrulamaMinTutar')
  sayisalAlan(form.value.minAdet, 'minAdet', 'posKampanyalar.dogrulamaMinAdet')
  sayisalAlan(form.value.maksimumIndirim, 'maksimumIndirim', 'posKampanyalar.dogrulamaMaksimumIndirim')

  const kupon = String(form.value.kuponKodu || '').trim().toUpperCase()
  if (kupon && (!/^[A-Z0-9_-]+$/.test(kupon) || kupon.length > 50)) {
    h.kupon = t('posKampanyalar.dogrulamaKupon')
  }

  const oncelik = Number(form.value.oncelik)
  if (!Number.isInteger(oncelik) || oncelik < 0 || oncelik > 10000) {
    h.oncelik = t('posKampanyalar.dogrulamaOncelik')
  }

  const bas = getLocalDateString(form.value.gecerliBaslangic)
  const bit = getLocalDateString(form.value.gecerliBitis)
  if (bas && bit && bas > bit) h.tarih = t('posKampanyalar.dogrulamaTarih')

  hatalar.value = h
  return Object.keys(h).length === 0
}

const kaydet = () => {
  if (props.kaydediliyor) return
  if (!dogrula()) return
  const kapsam = form.value.kapsamTuru
  const hedef = String(form.value.hedefDeger ?? '').trim()
  const kupon = String(form.value.kuponKodu || '').trim().toUpperCase()
  const alXOde = form.value.tur === 'AL_X_ODE_Y'
  const payload = {
    ad: String(form.value.ad).trim(),
    aciklama: String(form.value.aciklama || '').trim() || null,
    tur: form.value.tur,
    kapsamTuru: kapsam,
    hedefDeger: kapsam === 'TUM_SEPET' ? null : hedef,
    deger: alXOde ? null : kurusYuvarla(form.value.deger),
    alAdet: alXOde ? Number(form.value.alAdet) : null,
    odeAdet: alXOde ? Number(form.value.odeAdet) : null,
    minTutar: bosMu(form.value.minTutar) ? null : kurusYuvarla(form.value.minTutar),
    minAdet: bosMu(form.value.minAdet) ? null : kurusYuvarla(form.value.minAdet),
    maksimumIndirim: bosMu(form.value.maksimumIndirim)
      ? null
      : kurusYuvarla(form.value.maksimumIndirim),
    kuponKodu: kupon || null,
    oncelik: Number(form.value.oncelik),
    birlesebilir: Boolean(form.value.birlesebilir),
    gecerliBaslangic: getLocalDateString(form.value.gecerliBaslangic) || null,
    gecerliBitis: getLocalDateString(form.value.gecerliBitis) || null,
    aktif: Boolean(form.value.aktif)
  }
  if (form.value.hedefSegment) payload.hedefSegment = form.value.hedefSegment
  emit('kaydet', payload)
}

const kapat = () => {
  if (props.kaydediliyor) return
  emit('update:visible', false)
}

const gorunurlukDegisti = (v) => {
  if (props.kaydediliyor) return
  emit('update:visible', v)
}
</script>

<style scoped>
.kampanya-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}
.kampanya-form-grid :deep(.form-field) {
  margin-bottom: 0;
  min-width: 0;
}
.kampanya-form-grid .tam {
  grid-column: 1 / -1;
}
.anahtar-satir {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  min-height: var(--dokunma-hedef);
  font-size: var(--font-sm);
  color: var(--text-secondary);
  cursor: pointer;
}
.form-hata {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0 0 var(--space-4);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  line-height: 1.45;
}
@media (max-width: 640px) {
  .kampanya-form-grid {
    grid-template-columns: 1fr;
  }
  .kampanya-form-grid .tam {
    grid-column: auto;
  }
}
</style>
