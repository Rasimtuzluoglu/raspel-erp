<template>
  <AppDialog
    :visible="visible"
    :header="t('istisna.manuelDialog.manuelBaslik')"
    size="lg"
    @update:visible="emit('update:visible', $event)"
  >
    <div class="ist-form-grid">
      <div class="ist-form-alan ist-form-alan--genis">
        <label for="istisna-manuel-baslik">{{ t('istisna.manuelDialog.baslikAlani') }}</label>
        <InputText
          id="istisna-manuel-baslik"
          v-model="form.baslik"
          class="w-full"
          :placeholder="t('istisna.manuelDialog.baslikPlaceholder')"
          :aria-label="t('istisna.manuelDialog.baslikAlani')"
        />
      </div>
      <div class="ist-form-alan ist-form-alan--genis">
        <label for="istisna-manuel-aciklama">{{ t('istisna.manuelDialog.manuelAciklama') }}</label>
        <Textarea
          id="istisna-manuel-aciklama"
          v-model="form.aciklama"
          rows="3"
          class="w-full"
          :placeholder="t('istisna.manuelDialog.aciklamaPlaceholder')"
          :aria-label="t('istisna.manuelDialog.manuelAciklama')"
        />
      </div>
      <div class="ist-form-alan">
        <label for="istisna-manuel-kategori">{{ t('istisna.manuelDialog.manuelKategori') }}</label>
        <Select
          id="istisna-manuel-kategori"
          v-model="form.kategori"
          :options="kategoriSecenekleri"
          option-label="label"
          option-value="value"
          class="w-full"
          :aria-label="t('istisna.manuelDialog.manuelKategori')"
        />
      </div>
      <div class="ist-form-alan">
        <label for="istisna-manuel-onem">{{ t('istisna.manuelDialog.manuelOnem') }}</label>
        <Select
          id="istisna-manuel-onem"
          v-model="form.onem"
          :options="onemSecenekleri"
          option-label="label"
          option-value="value"
          class="w-full"
          :aria-label="t('istisna.manuelDialog.manuelOnem')"
        />
      </div>
      <div class="ist-form-alan">
        <label for="istisna-manuel-son-tarih">{{ t('istisna.manuelDialog.sonTarih') }}</label>
        <DatePicker
          id="istisna-manuel-son-tarih"
          v-model="form.sonTarih"
          date-format="dd.mm.yy"
          class="w-full"
          :aria-label="t('istisna.manuelDialog.sonTarih')"
          aria-describedby="istisna-manuel-son-tarih-ipucu"
        />
        <p
          id="istisna-manuel-son-tarih-ipucu"
          class="ist-ipucu"
        >
          {{ t('istisna.manuelDialog.sonTarihIpucu') }}
        </p>
      </div>
      <div class="ist-form-alan">
        <label for="istisna-manuel-sorumlu-kullanici">{{ t('istisna.manuelDialog.sorumluKullanici') }}</label>
        <Select
          id="istisna-manuel-sorumlu-kullanici"
          :model-value="form.sorumluKullaniciId"
          :options="kullaniciSecenekleri"
          option-label="label"
          option-value="value"
          show-clear
          class="w-full"
          :aria-label="t('istisna.manuelDialog.sorumluKullanici')"
          aria-describedby="istisna-manuel-sorumlu-ipucu"
          @update:model-value="kullaniciSec"
        />
      </div>
      <div class="ist-form-alan">
        <label for="istisna-manuel-sorumlu-rol">{{ t('istisna.manuelDialog.sorumluRol') }}</label>
        <Select
          id="istisna-manuel-sorumlu-rol"
          :model-value="form.sorumluRol"
          :options="rolSecenekleri"
          option-label="label"
          option-value="value"
          show-clear
          class="w-full"
          :aria-label="t('istisna.manuelDialog.sorumluRol')"
          aria-describedby="istisna-manuel-sorumlu-ipucu"
          @update:model-value="rolSec"
        />
        <p
          id="istisna-manuel-sorumlu-ipucu"
          class="ist-ipucu"
        >
          {{ t('istisna.manuelDialog.sorumluIpucu') }}
        </p>
      </div>
      <div class="ist-form-alan">
        <label for="istisna-manuel-kaynak-turu">{{ t('istisna.manuelDialog.manuelKaynakTuru') }}</label>
        <InputText
          id="istisna-manuel-kaynak-turu"
          v-model="form.kaynakTuru"
          class="w-full"
          :placeholder="t('istisna.manuelDialog.kaynakTuruPlaceholder')"
          :aria-label="t('istisna.manuelDialog.manuelKaynakTuru')"
        />
      </div>
      <div class="ist-form-alan">
        <label for="istisna-manuel-kaynak-id">{{ t('istisna.manuelDialog.kaynakId') }}</label>
        <InputText
          id="istisna-manuel-kaynak-id"
          v-model="form.kaynakId"
          class="w-full"
          :placeholder="t('istisna.manuelDialog.kaynakIdPlaceholder')"
          :aria-label="t('istisna.manuelDialog.kaynakId')"
        />
      </div>
      <div class="ist-form-alan">
        <label for="istisna-manuel-kaynak-no">{{ t('istisna.manuelDialog.manuelKaynakNo') }}</label>
        <InputText
          id="istisna-manuel-kaynak-no"
          v-model="form.kaynakNo"
          class="w-full"
          :placeholder="t('istisna.manuelDialog.kaynakNoPlaceholder')"
          :aria-label="t('istisna.manuelDialog.manuelKaynakNo')"
        />
      </div>

      <div class="ist-form-alan ist-form-alan--genis">
        <div class="ist-form-bolum">
          <div class="ist-form-bolum-ust">
            <strong>{{ t('istisna.manuelDialog.manuelAdimlar') }}</strong>
            <Button
              :label="t('istisna.manuelDialog.manuelAdimEkle')"
              icon="pi pi-plus"
              size="small"
              outlined
              type="button"
              data-test="istisna-manuel-adim-ekle"
              @click="adimEkle"
            />
          </div>
          <div
            v-if="form.adimlar.length"
            class="ist-adim-editor"
          >
            <div
              v-for="(adim, index) in form.adimlar"
              :key="adim._anahtar"
              class="ist-adim-satiri"
            >
              <InputText
                v-model="adim.baslik"
                :placeholder="t('istisna.manuelDialog.manuelAdimBaslik')"
                :aria-label="`${t('istisna.manuelDialog.manuelAdimBaslik')} ${index + 1}`"
              />
              <InputText
                v-model="adim.aciklama"
                :placeholder="t('istisna.manuelDialog.manuelAdimAciklama')"
                :aria-label="`${t('istisna.manuelDialog.manuelAdimAciklama')} ${index + 1}`"
              />
              <label class="ist-zorunlu-secim">
                <Checkbox
                  v-model="adim.zorunlu"
                  binary
                  :input-id="`istisna-manuel-adim-zorunlu-${index}`"
                />
                <span>{{ t('istisna.adim.zorunlu') }}</span>
              </label>
              <Button
                icon="pi pi-trash"
                size="small"
                text
                severity="danger"
                type="button"
                :aria-label="t('istisna.sil')"
                @click="adimSil(index)"
              />
            </div>
          </div>
        </div>
      </div>
    </div>
    <template #footer>
      <Button
        :label="t('istisna.vazgec')"
        icon="pi pi-times"
        text
        @click="emit('update:visible', false)"
      />
      <Button
        :label="t('istisna.kaydet')"
        icon="pi pi-check"
        :loading="kaydediliyor"
        data-test="istisna-manuel-kaydet"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import { istisnaAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import {
  KATEGORILER,
  ONEMLER,
  hataMesajiAl,
  kaynakIdPayload,
  kullaniciEtiketi,
  tarihPayload
} from './istisnaYardimci.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  kullanicilar: { type: Array, default: () => [] },
  roller: { type: Array, default: () => [] }
})

const emit = defineEmits(['update:visible', 'olusturuldu'])
const { t } = useI18n()
const toast = useToastBildirim()

let adimSayac = 0
const bosForm = () => ({
  baslik: '',
  aciklama: '',
  kategori: '',
  onem: '',
  sonTarih: null,
  sorumluKullaniciId: null,
  sorumluRol: '',
  kaynakTuru: '',
  kaynakId: '',
  kaynakNo: '',
  adimlar: []
})

const form = reactive(bosForm())
const kaydediliyor = ref(false)

const kategoriSecenekleri = computed(() => [
  { value: '', label: t('istisna.seciniz') },
  ...KATEGORILER.map((k) => ({ value: k, label: t(`istisna.kategori.${k}`) }))
])

const onemSecenekleri = computed(() => [
  { value: '', label: t('istisna.seciniz') },
  ...ONEMLER.map((o) => ({ value: o, label: t(`istisna.onem.${o}`) }))
])

const kullaniciSecenekleri = computed(() =>
  (props.kullanicilar || []).map((k) => ({
    value: k.id,
    label: kullaniciEtiketi(k) || String(k.id)
  }))
)

const rolSecenekleri = computed(() =>
  (props.roller || []).map((rol) => ({ value: rol, label: rol }))
)

const kullaniciSec = (deger) => {
  form.sorumluKullaniciId = deger ?? null
  if (deger != null) form.sorumluRol = ''
}

const rolSec = (deger) => {
  form.sorumluRol = deger || ''
  if (deger) form.sorumluKullaniciId = null
}

const adimEkle = () => {
  adimSayac += 1
  form.adimlar.push({ _anahtar: adimSayac, baslik: '', aciklama: '', zorunlu: false })
}

const adimSil = (index) => {
  form.adimlar.splice(index, 1)
}

const sifirla = () => {
  Object.assign(form, bosForm())
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) sifirla()
  }
)

const kaydet = async () => {
  if (kaydediliyor.value) return
  if (!form.baslik.trim()) {
    toast.uyari(t('istisna.manuelDialog.manuelBaslikZorunlu'))
    return
  }
  const gecerliAdimlar = form.adimlar.filter(
    (a) => a.baslik.trim() || a.aciklama.trim()
  )
  if (gecerliAdimlar.some((a) => !a.baslik.trim())) {
    toast.uyari(t('istisna.manuelDialog.manuelAdimBaslikZorunlu'))
    return
  }
  const govde = {
    baslik: form.baslik.trim(),
    aciklama: form.aciklama.trim() || undefined,
    kategori: form.kategori || undefined,
    onem: form.onem || undefined,
    sonTarih: tarihPayload(form.sonTarih),
    sorumluKullaniciId:
      form.sorumluKullaniciId != null ? form.sorumluKullaniciId : undefined,
    sorumluRol: form.sorumluKullaniciId == null ? form.sorumluRol || undefined : undefined,
    kaynakTuru: form.kaynakTuru.trim() || undefined,
    kaynakId: kaynakIdPayload(form.kaynakId),
    kaynakNo: form.kaynakNo.trim() || undefined,
    adimlar: gecerliAdimlar.length
      ? gecerliAdimlar.map((a) => ({
          baslik: a.baslik.trim(),
          aciklama: a.aciklama.trim() || undefined,
          zorunlu: a.zorunlu === true
        }))
      : undefined
  }
  kaydediliyor.value = true
  try {
    const res = await istisnaAPI.olustur(govde)
    toast.basarili(t('istisna.manuelDialog.olusturuldu'))
    emit('update:visible', false)
    emit('olusturuldu', res?.data || null)
  } catch (err) {
    toast.hata(hataMesajiAl(err, t))
  } finally {
    kaydediliyor.value = false
  }
}
</script>
