<template>
  <AppDialog
    :visible="visible"
    :header="t('arsiv.yetki_baslik')"
    modal
    size="lg"
    @update:visible="kapat"
  >
    <div
      v-if="yukleniyor"
      class="yetki-yukleniyor"
      role="status"
    >
      <i class="pi pi-spin pi-spinner" /> {{ t('arsiv.yukleniyor') }}
    </div>
    <div
      v-else
      class="yetki-icerik"
    >
      <p
        v-if="!satirlar.length"
        class="yetki-bos"
      >
        {{ t('arsiv.yetki_yok') }}
      </p>
      <div
        v-for="(satir, index) in satirlar"
        :key="satir._anahtar"
        class="yetki-satir"
      >
        <div class="yetki-alan">
          <label :for="`yetki-ozne-tur-${index}`">{{ t('arsiv.yetki_ozneTuru') }}</label>
          <Select
            v-model="satir.ozneTur"
            :input-id="`yetki-ozne-tur-${index}`"
            :options="ozneTuruSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            @change="satir.ozneId = null; satir.ozneRol = ''"
          />
        </div>
        <div class="yetki-alan">
          <label :for="`yetki-ozne-${index}`">{{ t('arsiv.yetki_ozne') }}</label>
          <Select
            v-if="satir.ozneTur === 'KULLANICI'"
            v-model="satir.ozneId"
            :input-id="`yetki-ozne-${index}`"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('arsiv.seciniz')"
            class="w-full"
          />
          <Select
            v-else-if="satir.ozneTur === 'DEPARTMAN'"
            v-model="satir.ozneId"
            :input-id="`yetki-ozne-${index}`"
            :options="departmanSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('arsiv.seciniz')"
            class="w-full"
          />
          <InputText
            v-else
            :id="`yetki-ozne-${index}`"
            v-model="satir.ozneRol"
            :placeholder="t('arsiv.yetki_ozneRolPlaceholder')"
            class="w-full"
          />
        </div>
        <div class="yetki-alan yetki-alan--dar">
          <label :for="`yetki-tur-${index}`">{{ t('arsiv.yetki_yetki') }}</label>
          <Select
            v-model="satir.yetki"
            :input-id="`yetki-tur-${index}`"
            :options="yetkiSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div class="yetki-alan yetki-alan--dar">
          <label :for="`yetki-etki-${index}`">{{ t('arsiv.yetki_etki') }}</label>
          <Select
            v-model="satir.etki"
            :input-id="`yetki-etki-${index}`"
            :options="etkiSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <Button
          icon="pi pi-trash"
          text
          severity="danger"
          :aria-label="t('arsiv.klasor_sil')"
          :title="t('arsiv.klasor_sil')"
          @click="satirSil(index)"
        />
      </div>

      <Button
        :label="t('arsiv.yetki_satirEkle')"
        icon="pi pi-plus"
        text
        size="small"
        @click="satirEkle"
      />
    </div>

    <template #footer>
      <Button
        :label="t('arsiv.iptal')"
        icon="pi pi-times"
        text
        @click="kapat"
      />
      <Button
        :label="t('arsiv.yetki_kaydet')"
        icon="pi pi-check"
        :loading="kaydediliyor"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import { arsivAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { YETKI_SECENEKLERI, ETKI_SECENEKLERI, OZNE_TURLERI } from './arsivYardimci.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  hedefTur: { type: String, default: 'KLASOR' },
  hedefId: { type: [Number, String], default: null },
  kullanicilar: { type: Array, default: () => [] },
  departmanlar: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:visible', 'kaydedildi'])
const { t } = useI18n()
const toastBildirim = useToastBildirim()

let satirSayaci = 0
const satirlar = ref([])
const yukleniyor = ref(false)
const kaydediliyor = ref(false)

const ozneTuruSecenekleri = computed(() =>
  OZNE_TURLERI.map((v) => ({ value: v, label: t(`arsiv.yetki_ozneTuruAdi_${v}`) }))
)
const yetkiSecenekleri = computed(() =>
  YETKI_SECENEKLERI.map((v) => ({ value: v, label: t(`arsiv.yetki_yetkiAdi_${v}`) }))
)
const etkiSecenekleri = computed(() =>
  ETKI_SECENEKLERI.map((v) => ({ value: v, label: t(`arsiv.yetki_etkiAdi_${v}`) }))
)
const kullaniciSecenekleri = computed(() =>
  (props.kullanicilar || []).map((k) => ({ value: k.id, label: k.displayName || k.username || `#${k.id}` }))
)
const departmanSecenekleri = computed(() =>
  (props.departmanlar || []).map((d) => ({ value: d.id, label: d.ad || d.kod || `#${d.id}` }))
)

const yeniSatir = (veri = {}) => {
  satirSayaci += 1
  return {
    _anahtar: satirSayaci,
    ozneTur: veri.ozneTur || 'KULLANICI',
    ozneId: veri.ozneId ?? null,
    ozneRol: veri.ozneRol || '',
    yetki: veri.yetki || 'OKUMA',
    etki: veri.etki || 'IZIN'
  }
}

const listeAyikla = (yanit) => {
  const veri = yanit?.data ?? yanit ?? []
  const dizi = Array.isArray(veri) ? veri : veri?.yetkiler || []
  return dizi.map((y) => yeniSatir(y))
}

const yukle = async () => {
  if (!props.hedefId) {
    satirlar.value = []
    return
  }
  yukleniyor.value = true
  try {
    const yanit =
      props.hedefTur === 'BELGE'
        ? await arsivAPI.belgeYetkileri(props.hedefId)
        : await arsivAPI.klasorYetkileri(props.hedefId)
    satirlar.value = listeAyikla(yanit)
  } catch {
    satirlar.value = []
    toastBildirim.hata(t('arsiv.yetki_yuklenemedi'))
  } finally {
    yukleniyor.value = false
  }
}

watch(
  () => [props.visible, props.hedefId, props.hedefTur],
  ([gorunur]) => {
    if (gorunur) yukle()
  }
)

const satirEkle = () => {
  satirlar.value.push(yeniSatir())
}
const satirSil = (index) => {
  satirlar.value.splice(index, 1)
}

const kuralGecerli = (satir) => {
  if (!satir.yetki) return false
  if (satir.ozneTur === 'ROL') return !!String(satir.ozneRol || '').trim()
  return satir.ozneId != null && satir.ozneId !== ''
}

const kaydet = async () => {
  if (kaydediliyor.value) return
  if (satirlar.value.some((s) => !kuralGecerli(s))) {
    toastBildirim.uyari(t('arsiv.yetki_kuralGerekli'))
    return
  }
  const yetkiler = satirlar.value.map((s) => {
    const govde = { ozneTur: s.ozneTur, yetki: s.yetki, etki: s.etki }
    if (s.ozneTur === 'ROL') govde.ozneRol = String(s.ozneRol).trim()
    else govde.ozneId = Number(s.ozneId)
    return govde
  })
  kaydediliyor.value = true
  try {
    if (props.hedefTur === 'BELGE') await arsivAPI.belgeYetkiKaydet(props.hedefId, yetkiler)
    else await arsivAPI.klasorYetkiKaydet(props.hedefId, yetkiler)
    toastBildirim.basarili(t('arsiv.yetki_kaydedildi'))
    emit('kaydedildi')
    emit('update:visible', false)
  } catch {
    toastBildirim.hata(t('arsiv.yetki_kaydedilemedi'))
  } finally {
    kaydediliyor.value = false
  }
}

const kapat = () => emit('update:visible', false)
</script>

<style scoped>
.yetki-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.yetki-yukleniyor,
.yetki-bos {
  padding: var(--space-6);
  text-align: center;
  color: var(--text-muted);
}
.yetki-satir {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr)) minmax(0, 1fr) minmax(0, 1fr) auto;
  gap: var(--space-3);
  align-items: end;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.yetki-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.yetki-alan label {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-weight: var(--weight-medium);
}
.w-full {
  width: 100%;
}
@media (max-width: 760px) {
  .yetki-satir {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
