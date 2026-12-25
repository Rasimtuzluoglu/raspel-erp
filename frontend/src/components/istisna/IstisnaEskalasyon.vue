<template>
  <div
    v-if="!canAdmin"
    class="ist-bilgi-kutu"
    role="status"
    data-test="istisna-eskalasyon-yetki"
  >
    <i
      class="pi pi-lock"
      aria-hidden="true"
    />
    <span>{{ t('istisna.eskalasyon.yetkiYok') }}</span>
  </div>

  <div
    v-else
    class="ist-icerik"
  >
    <div class="ist-kart">
      <div class="ist-kart-ust">
        <div class="ist-baslik-hucre">
          <h2 class="ist-kart-baslik">
            {{ t('istisna.eskalasyon.eskalasyonBaslik') }}
          </h2>
          <p class="ist-alt-not">
            {{ t('istisna.eskalasyon.eskalasyonAciklama') }}
          </p>
        </div>
        <Button
          :label="t('istisna.eskalasyon.yeni')"
          icon="pi pi-plus"
          size="small"
          data-test="istisna-eskalasyon-yeni"
          @click="duzenleAc(null)"
        />
      </div>
    </div>

    <div
      v-if="yukleniyor && !politikalar.length"
      class="ist-iskelet-liste"
      aria-hidden="true"
      data-test="istisna-eskalasyon-yukleniyor"
    >
      <span
        v-for="satir in 4"
        :key="satir"
        class="ist-iskelet"
      />
    </div>

    <div
      v-else-if="hata && !politikalar.length"
      class="ist-hata-kutu"
      role="alert"
      data-test="istisna-eskalasyon-hata"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <div class="ist-kutu-icerik">
        <p class="ist-kutu-metin">
          {{ hata }}
        </p>
      </div>
      <Button
        :label="t('istisna.yenile')"
        icon="pi pi-refresh"
        size="small"
        outlined
        @click="politikalariYukle"
      />
    </div>

    <div
      v-else-if="!politikalar.length"
      class="ist-bos"
      data-test="istisna-eskalasyon-bos"
    >
      <i
        class="pi pi-sitemap"
        aria-hidden="true"
      />
      <p class="ist-alt-not">
        {{ t('istisna.eskalasyon.bosPolitika') }}
      </p>
    </div>

    <div
      v-else
      class="ist-kural-grid"
    >
      <article
        v-for="politika in politikalar"
        :key="politika.id"
        class="ist-kural-kart"
        :data-test="`istisna-eskalasyon-${politika.id}`"
      >
        <div class="ist-kart-ust">
          <div class="ist-baslik-hucre">
            <strong class="ist-kart-baslik">{{ politika.ad }}</strong>
            <div class="ist-chip-liste">
              <span
                v-if="politika.varsayilan"
                class="ist-rozet ist-rozet--vurgu"
              >{{ t('istisna.eskalasyon.varsayilan') }}</span>
              <span
                class="ist-rozet"
                :class="politika.aktif ? 'ist-rozet--iyi' : 'ist-rozet--notr'"
              >{{ politika.aktif ? t('istisna.kural.aktif') : t('istisna.kural.pasif') }}</span>
            </div>
          </div>
        </div>
        <p
          v-if="politika.aciklama"
          class="ist-alt-not"
        >
          {{ politika.aciklama }}
        </p>
        <span class="ist-rozet">{{ t('istisna.eskalasyon.seviyeSayisi', { n: (politika.seviyeler || []).length }) }}</span>
        <div class="ist-chip-liste">
          <span
            v-for="sev in politika.seviyeler || []"
            :key="sev.id ?? sev.seviye"
            class="ist-rozet ist-rozet--notr"
          >{{ seviyeOzeti(sev) }}</span>
        </div>
        <div class="ist-satir-grup">
          <Button
            :label="t('istisna.duzenle')"
            icon="pi pi-pencil"
            size="small"
            outlined
            :data-test="`istisna-eskalasyon-duzenle-${politika.id}`"
            @click="duzenleAc(politika)"
          />
          <Button
            v-if="!politika.varsayilan"
            :label="t('istisna.sil')"
            icon="pi pi-trash"
            size="small"
            outlined
            severity="danger"
            :data-test="`istisna-eskalasyon-sil-${politika.id}`"
            @click="silAc(politika)"
          />
        </div>
      </article>
    </div>

    <AppDialog
      v-model:visible="duzenleDialog"
      :header="duzenlemeId == null ? t('istisna.eskalasyon.yeni') : t('istisna.eskalasyon.duzenlePolitika')"
      size="xl"
    >
      <div class="ist-form-grid">
        <div class="ist-form-alan">
          <label for="istisna-eskalasyon-ad">{{ t('istisna.eskalasyon.eskalasyonAd') }}</label>
          <InputText
            id="istisna-eskalasyon-ad"
            v-model="form.ad"
            class="w-full"
            :aria-label="t('istisna.eskalasyon.eskalasyonAd')"
          />
        </div>
        <div class="ist-form-alan">
          <label for="istisna-eskalasyon-aciklama">{{ t('istisna.eskalasyon.eskalasyonAciklamaAlani') }}</label>
          <InputText
            id="istisna-eskalasyon-aciklama"
            v-model="form.aciklama"
            class="w-full"
            :aria-label="t('istisna.eskalasyon.eskalasyonAciklamaAlani')"
          />
        </div>
        <div class="ist-form-alan ist-form-alan--genis">
          <div class="ist-form-satir">
            <label class="ist-zorunlu-secim">
              <Checkbox
                v-model="form.varsayilan"
                binary
                input-id="istisna-eskalasyon-varsayilan"
              />
              <span>{{ t('istisna.eskalasyon.varsayilan') }}</span>
            </label>
            <div class="ist-form-satir">
              <ToggleSwitch
                v-model="form.aktif"
                input-id="istisna-eskalasyon-aktif"
                :aria-label="t('istisna.eskalasyon.eskalasyonAktif')"
              />
              <span class="ist-alt-not">{{ t('istisna.eskalasyon.eskalasyonAktif') }}</span>
            </div>
          </div>
        </div>

        <div class="ist-form-alan ist-form-alan--genis">
          <div class="ist-form-bolum">
            <div class="ist-form-bolum-ust">
              <strong>{{ t('istisna.eskalasyon.seviyeler') }}</strong>
              <Button
                :label="t('istisna.eskalasyon.seviyeEkle')"
                icon="pi pi-plus"
                size="small"
                outlined
                type="button"
                data-test="istisna-eskalasyon-seviye-ekle"
                @click="seviyeEkle"
              />
            </div>
            <p class="ist-ipucu">
              {{ t('istisna.eskalasyon.ipucu') }}
            </p>
            <p class="ist-ipucu">
              {{ t('istisna.eskalasyon.hedefIpucu') }}
            </p>
            <div
              v-if="form.seviyeler.length"
              class="ist-adim-editor"
            >
              <div
                v-for="(seviye, index) in form.seviyeler"
                :key="seviye._anahtar"
                class="ist-esk-seviye"
                :data-test="`istisna-eskalasyon-seviye-${index}`"
              >
                <div class="ist-esk-seviye-ust">
                  <span class="ist-seviye-rozet">{{ t('istisna.eskalasyon.seviye') }} {{ seviye.seviye }}</span>
                  <Button
                    icon="pi pi-trash"
                    size="small"
                    text
                    severity="danger"
                    type="button"
                    :aria-label="t('istisna.eskalasyon.seviyeSil')"
                    @click="seviyeSil(index)"
                  />
                </div>
                <div class="ist-esk-seviye-grid">
                  <div class="ist-form-alan">
                    <label :for="`istisna-esk-seviye-${index}`">{{ t('istisna.eskalasyon.seviye') }}</label>
                    <InputNumber
                      :id="`istisna-esk-seviye-${index}`"
                      v-model="seviye.seviye"
                      :min="1"
                      class="w-full"
                      :aria-label="t('istisna.eskalasyon.seviye')"
                    />
                  </div>
                  <div class="ist-form-alan">
                    <label :for="`istisna-esk-tetik-tipi-${index}`">{{ t('istisna.eskalasyon.tetikTipi') }}</label>
                    <Select
                      :id="`istisna-esk-tetik-tipi-${index}`"
                      v-model="seviye.tetikTipi"
                      :options="tetikSecenekleri"
                      option-label="label"
                      option-value="value"
                      class="w-full"
                      :aria-label="t('istisna.eskalasyon.tetikTipi')"
                    />
                  </div>
                  <div class="ist-form-alan">
                    <label :for="`istisna-esk-tetik-deger-${index}`">{{ t('istisna.eskalasyon.tetikDegeri') }}</label>
                    <InputNumber
                      :id="`istisna-esk-tetik-deger-${index}`"
                      v-model="seviye.tetikDeger"
                      :min="0"
                      class="w-full"
                      :aria-label="t('istisna.eskalasyon.tetikDegeri')"
                    />
                  </div>
                  <div class="ist-form-alan">
                    <label :for="`istisna-esk-hedef-tip-${index}`">{{ t('istisna.eskalasyon.hedefTipi') }}</label>
                    <Select
                      :id="`istisna-esk-hedef-tip-${index}`"
                      v-model="seviye.hedefTip"
                      :options="hedefSecenekleri"
                      option-label="label"
                      option-value="value"
                      class="w-full"
                      :aria-label="t('istisna.eskalasyon.hedefTipi')"
                    />
                  </div>
                  <div
                    v-if="seviye.hedefTip === 'ROL'"
                    class="ist-form-alan"
                  >
                    <label :for="`istisna-esk-hedef-rol-${index}`">{{ t('istisna.eskalasyon.eskalasyonHedefRol') }}</label>
                    <Select
                      :id="`istisna-esk-hedef-rol-${index}`"
                      v-model="seviye.hedefRol"
                      :options="rolSecenekleri"
                      option-label="label"
                      option-value="value"
                      class="w-full"
                      :aria-label="t('istisna.eskalasyon.eskalasyonHedefRol')"
                    />
                  </div>
                  <div
                    v-if="seviye.hedefTip === 'KULLANICI'"
                    class="ist-form-alan"
                  >
                    <label :for="`istisna-esk-hedef-kullanici-${index}`">{{ t('istisna.eskalasyon.eskalasyonHedefKullanici') }}</label>
                    <Select
                      :id="`istisna-esk-hedef-kullanici-${index}`"
                      v-model="seviye.hedefKullaniciId"
                      :options="kullaniciSecenekleri"
                      option-label="label"
                      option-value="value"
                      class="w-full"
                      :aria-label="t('istisna.eskalasyon.eskalasyonHedefKullanici')"
                    />
                  </div>
                  <div class="ist-form-alan">
                    <label :for="`istisna-esk-kanal-${index}`">{{ t('istisna.eskalasyon.bildirimKanali') }}</label>
                    <Select
                      :id="`istisna-esk-kanal-${index}`"
                      v-model="seviye.bildirimKanali"
                      :options="kanalSecenekleri"
                      option-label="label"
                      option-value="value"
                      class="w-full"
                      :aria-label="t('istisna.eskalasyon.bildirimKanali')"
                    />
                  </div>
                  <div class="ist-form-alan">
                    <span class="ist-meta-etiket">{{ t('istisna.eskalasyon.onemYukselt') }}</span>
                    <label class="ist-zorunlu-secim">
                      <Checkbox
                        v-model="seviye.onemYukselt"
                        binary
                        :input-id="`istisna-esk-onem-${index}`"
                      />
                      <span>{{ t('istisna.eskalasyon.onemYukselt') }}</span>
                    </label>
                  </div>
                  <div class="ist-form-alan ist-esk-seviye-satir">
                    <label :for="`istisna-esk-aciklama-${index}`">{{ t('istisna.eskalasyon.seviyeAciklama') }}</label>
                    <InputText
                      :id="`istisna-esk-aciklama-${index}`"
                      v-model="seviye.aciklama"
                      class="w-full"
                      :aria-label="t('istisna.eskalasyon.seviyeAciklama')"
                    />
                  </div>
                </div>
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
          @click="duzenleDialog = false"
        />
        <Button
          :label="t('istisna.kaydet')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          data-test="istisna-eskalasyon-kaydet"
          @click="kaydet"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="silDialog"
      :header="t('istisna.eskalasyon.silBaslik')"
      size="sm"
    >
      <p class="ist-alt-not">
        {{ t('istisna.eskalasyon.silOnay', { ad: silinecek?.ad || '' }) }}
      </p>
      <template #footer>
        <Button
          :label="t('istisna.vazgec')"
          icon="pi pi-times"
          text
          @click="silDialog = false"
        />
        <Button
          :label="t('istisna.sil')"
          icon="pi pi-trash"
          severity="danger"
          :loading="siliniyor"
          data-test="istisna-eskalasyon-sil-onay"
          @click="silOnayla"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import { istisnaEskalasyonAPI } from '../../api/index.js'
import { useAuthStore } from '../../stores/authStore.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import {
  BILDIRIM_KANALLARI,
  HEDEF_TIPLERI,
  TETIK_TIPLERI,
  hataMesajiAl,
  kullaniciEtiketi,
  seviyeleriPayload
} from './istisnaYardimci.js'

const props = defineProps({
  kullanicilar: { type: Array, default: () => [] },
  roller: { type: Array, default: () => [] }
})

const { t } = useI18n()
const authStore = useAuthStore()
const toast = useToastBildirim()

const canAdmin = computed(() => authStore.isAdmin || authStore.hasPermission('ISTISNA_ADMIN'))

const politikalar = ref([])
const yukleniyor = ref(false)
const hata = ref('')
const duzenleDialog = ref(false)
const duzenlemeId = ref(null)
const kaydediliyor = ref(false)
const silDialog = ref(false)
const silinecek = ref(null)
const siliniyor = ref(false)
const form = ref(bosForm())
let seviyeSayac = 0

function bosSeviye(sira = 1) {
  seviyeSayac += 1
  return {
    _anahtar: seviyeSayac,
    seviye: sira,
    tetikTipi: 'SURE_YUZDE',
    tetikDeger: 50,
    hedefTip: 'SORUMLU',
    hedefKullaniciId: null,
    hedefRol: '',
    onemYukselt: false,
    bildirimKanali: 'UYGULAMA',
    aciklama: ''
  }
}

function bosForm() {
  return { ad: '', aciklama: '', varsayilan: false, aktif: true, seviyeler: [] }
}

const tetikSecenekleri = computed(() =>
  TETIK_TIPLERI.map((k) => ({ value: k, label: t(`istisna.eskalasyon.tetikler.${k}`) }))
)
const hedefSecenekleri = computed(() =>
  HEDEF_TIPLERI.map((k) => ({ value: k, label: t(`istisna.eskalasyon.hedefler.${k}`) }))
)
const kanalSecenekleri = computed(() =>
  BILDIRIM_KANALLARI.map((k) => ({ value: k, label: t(`istisna.eskalasyon.kanallar.${k}`) }))
)

const rolSecenekleri = computed(() => {
  const roller = [...(props.roller || [])]
  for (const seviye of form.value.seviyeler || []) {
    if (seviye.hedefTip === 'ROL' && seviye.hedefRol && !roller.includes(seviye.hedefRol)) {
      roller.push(seviye.hedefRol)
    }
  }
  return roller.map((rol) => ({ value: rol, label: rol }))
})

const kullaniciSecenekleri = computed(() => {
  const liste = (props.kullanicilar || []).map((k) => ({
    value: k.id,
    label: kullaniciEtiketi(k) || String(k.id)
  }))
  for (const seviye of form.value.seviyeler || []) {
    if (
      seviye.hedefTip === 'KULLANICI' &&
      seviye.hedefKullaniciId != null &&
      !liste.some((k) => k.value === seviye.hedefKullaniciId)
    ) {
      liste.push({ value: seviye.hedefKullaniciId, label: `#${seviye.hedefKullaniciId}` })
    }
  }
  return liste
})

const tetikEtiketi = (kod) => {
  const anahtar = `istisna.eskalasyon.tetikler.${kod}`
  const metin = t(anahtar)
  return metin === anahtar ? kod : metin
}

const hedefEtiketi = (kod) => {
  const anahtar = `istisna.eskalasyon.hedefler.${kod}`
  const metin = t(anahtar)
  return metin === anahtar ? kod : metin
}

const seviyeOzeti = (seviye) =>
  `${seviye.seviye}. ${tetikEtiketi(seviye.tetikTipi)} (${seviye.tetikDeger}) · ${hedefEtiketi(seviye.hedefTip)}`

const politikalariYukle = async () => {
  if (!canAdmin.value) return
  yukleniyor.value = true
  hata.value = ''
  try {
    const res = await istisnaEskalasyonAPI.liste()
    const veri = res?.data
    politikalar.value = Array.isArray(veri) ? veri : []
  } catch (err) {
    hata.value = hataMesajiAl(err, t)
  } finally {
    yukleniyor.value = false
  }
}

const duzenleAc = (politika) => {
  duzenlemeId.value = politika?.id ?? null
  if (politika) {
    form.value = {
      ad: politika.ad || '',
      aciklama: politika.aciklama || '',
      varsayilan: politika.varsayilan === true,
      aktif: politika.aktif !== false,
      seviyeler: (politika.seviyeler || []).map((seviye) => {
        seviyeSayac += 1
        return {
          _anahtar: seviyeSayac,
          seviye: seviye.seviye ?? 1,
          tetikTipi: seviye.tetikTipi || 'SURE_YUZDE',
          tetikDeger: seviye.tetikDeger ?? 0,
          hedefTip: seviye.hedefTip || 'SORUMLU',
          hedefKullaniciId: seviye.hedefKullaniciId ?? null,
          hedefRol: seviye.hedefRol || '',
          onemYukselt: seviye.onemYukselt === true,
          bildirimKanali: seviye.bildirimKanali || 'UYGULAMA',
          aciklama: seviye.aciklama || ''
        }
      })
    }
  } else {
    form.value = bosForm()
    form.value.seviyeler.push(bosSeviye(1))
  }
  duzenleDialog.value = true
}

const seviyeEkle = () => {
  form.value.seviyeler.push(bosSeviye(form.value.seviyeler.length + 1))
}

const seviyeSil = (index) => {
  form.value.seviyeler.splice(index, 1)
}

const kaydet = async () => {
  if (kaydediliyor.value) return
  const ad = form.value.ad.trim()
  if (!ad) {
    toast.uyari(t('istisna.eskalasyon.eskalasyonAdZorunlu'))
    return
  }
  if (!form.value.seviyeler.length) {
    toast.uyari(t('istisna.eskalasyon.enAzBirSeviye'))
    return
  }
  for (const seviye of form.value.seviyeler) {
    if (seviye.hedefTip === 'ROL' && !seviye.hedefRol) {
      toast.uyari(t('istisna.eskalasyon.hedefRolZorunlu'))
      return
    }
    if (seviye.hedefTip === 'KULLANICI' && seviye.hedefKullaniciId == null) {
      toast.uyari(t('istisna.eskalasyon.hedefKullaniciZorunlu'))
      return
    }
  }
  const govde = {
    ad,
    aciklama: form.value.aciklama.trim(),
    varsayilan: form.value.varsayilan === true,
    aktif: form.value.aktif !== false,
    seviyeler: seviyeleriPayload(form.value.seviyeler)
  }
  kaydediliyor.value = true
  try {
    if (duzenlemeId.value == null) {
      await istisnaEskalasyonAPI.olustur(govde)
    } else {
      await istisnaEskalasyonAPI.guncelle(duzenlemeId.value, govde)
    }
    toast.basarili(t('istisna.eskalasyon.kaydedildi'))
    duzenleDialog.value = false
    await politikalariYukle()
  } catch (err) {
    toast.hata(hataMesajiAl(err, t))
  } finally {
    kaydediliyor.value = false
  }
}

const silAc = (politika) => {
  silinecek.value = politika
  silDialog.value = true
}

const silOnayla = async () => {
  if (!silinecek.value || siliniyor.value) return
  siliniyor.value = true
  try {
    await istisnaEskalasyonAPI.sil(silinecek.value.id)
    toast.basarili(t('istisna.eskalasyon.silindi'))
    silDialog.value = false
    silinecek.value = null
    await politikalariYukle()
  } catch (err) {
    toast.hata(hataMesajiAl(err, t))
  } finally {
    siliniyor.value = false
  }
}

onMounted(() => {
  politikalariYukle()
})

defineExpose({ yenile: politikalariYukle })
</script>
