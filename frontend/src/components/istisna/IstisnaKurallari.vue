<template>
  <div
    v-if="!erisimYok"
    class="ist-icerik"
  >
    <div
      v-if="yukleniyor && !kurallar.length"
      class="ist-iskelet-liste"
      aria-hidden="true"
      data-test="istisna-kural-yukleniyor"
    >
      <span
        v-for="satir in 4"
        :key="satir"
        class="ist-iskelet"
      />
    </div>

    <div
      v-else-if="hata && !kurallar.length"
      class="ist-hata-kutu"
      role="alert"
      data-test="istisna-kural-hata"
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
        @click="kurallariYukle"
      />
    </div>

    <div
      v-else-if="!kurallar.length"
      class="ist-bos"
      data-test="istisna-kural-bos"
    >
      <i
        class="pi pi-list"
        aria-hidden="true"
      />
      <p class="ist-alt-not">
        {{ t('istisna.kural.bos') }}
      </p>
    </div>

    <div
      v-else
      class="ist-kural-grid"
    >
      <article
        v-for="kural in kurallar"
        :key="kural.id"
        class="ist-kural-kart"
        :data-test="`istisna-kural-${kural.id}`"
      >
        <div class="ist-kural-ust ist-kart-ust">
          <div class="ist-baslik-hucre">
            <strong class="ist-kart-baslik">{{ kural.ad || kural.kod }}</strong>
            <span class="ist-rozet">{{ kural.kod }}</span>
          </div>
          <div class="ist-form-satir">
            <ToggleSwitch
              :model-value="kural.aktif === true"
              :disabled="!canAdmin"
              :aria-label="`${t('istisna.kural.aktifYap')} ${kural.ad || kural.kod}`"
              :data-test="`istisna-kural-toggle-${kural.id}`"
              @update:model-value="(deger) => aktifDegistir(kural, deger)"
            />
            <span class="ist-alt-not">{{ kural.aktif ? t('istisna.kural.aktif') : t('istisna.kural.pasif') }}</span>
          </div>
        </div>
        <p
          v-if="kural.aciklama"
          class="ist-alt-not"
        >
          {{ kural.aciklama }}
        </p>
        <div class="ist-kural-meta">
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.kural.kuralKategori') }}</span>
            <span class="ist-meta-deger">{{ kategoriEtiketi(kural.kategori, t) }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.kural.varsayilanOnem') }}</span>
            <span class="ist-meta-deger">
              <span
                class="ist-rozet"
                :class="onemSinifi(kural.varsayilanOnem)"
              >{{ onemEtiketi(kural.varsayilanOnem, t) }}</span>
            </span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.kural.slaDakika') }}</span>
            <span class="ist-meta-deger">{{ slaMetni(kural.slaDakika) }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.kural.ilkSorumluRol') }}</span>
            <span class="ist-meta-deger">{{ kural.ilkSorumluRol || '-' }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.kural.eskalasyonPolitikasi') }}</span>
            <span class="ist-meta-deger">{{ politikaEtiketi(kural.eskalasyonPolitikasiId) }}</span>
          </div>
          <div class="ist-meta-alan">
            <span class="ist-meta-etiket">{{ t('istisna.kural.adimlar') }}</span>
            <span class="ist-meta-deger">{{ (kural.adimlar || []).length }}</span>
          </div>
        </div>
        <div
          v-if="kural.otomatikKapat || kural.tekrarBirlestir"
          class="ist-chip-liste"
        >
          <span
            v-if="kural.otomatikKapat"
            class="ist-rozet ist-rozet--vurgu"
          >{{ t('istisna.kural.otomatikKapat') }}</span>
          <span
            v-if="kural.tekrarBirlestir"
            class="ist-rozet ist-rozet--vurgu"
          >{{ t('istisna.kural.tekrarBirlestir') }}</span>
        </div>
        <div
          v-if="canAdmin"
          class="ist-satir-grup"
        >
          <Button
            :label="t('istisna.duzenle')"
            icon="pi pi-pencil"
            size="small"
            outlined
            :data-test="`istisna-kural-duzenle-${kural.id}`"
            @click="duzenleAc(kural)"
          />
        </div>
      </article>
    </div>

    <AppDialog
      v-model:visible="duzenleDialog"
      :header="t('istisna.kural.duzenleBaslik')"
      size="lg"
    >
      <div class="ist-form-grid">
        <div class="ist-form-alan">
          <label for="istisna-kural-ad">{{ t('istisna.kural.ad') }}</label>
          <InputText
            id="istisna-kural-ad"
            v-model="form.ad"
            class="w-full"
            :aria-label="t('istisna.kural.ad')"
          />
        </div>
        <div class="ist-form-alan">
          <label for="istisna-kural-varsayilan-onem">{{ t('istisna.kural.varsayilanOnem') }}</label>
          <Select
            id="istisna-kural-varsayilan-onem"
            v-model="form.varsayilanOnem"
            :options="onemSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.kural.varsayilanOnem')"
          />
        </div>
        <div class="ist-form-alan ist-form-alan--genis">
          <label for="istisna-kural-aciklama">{{ t('istisna.kural.aciklamaAlani') }}</label>
          <Textarea
            id="istisna-kural-aciklama"
            v-model="form.aciklama"
            rows="2"
            class="w-full"
            :aria-label="t('istisna.kural.aciklamaAlani')"
          />
        </div>
        <div class="ist-form-alan">
          <label for="istisna-kural-sla">{{ t('istisna.kural.slaDakika') }}</label>
          <InputNumber
            id="istisna-kural-sla"
            v-model="form.slaDakika"
            :min="0"
            class="w-full"
            :aria-label="t('istisna.kural.slaDakika')"
            aria-describedby="istisna-kural-sla-ipucu"
          />
          <p
            id="istisna-kural-sla-ipucu"
            class="ist-ipucu"
          >
            {{ t('istisna.kural.slaIpucu') }}
          </p>
        </div>
        <div class="ist-form-alan">
          <label for="istisna-kural-ilk-rol">{{ t('istisna.kural.ilkSorumluRol') }}</label>
          <Select
            id="istisna-kural-ilk-rol"
            v-model="form.ilkSorumluRol"
            :options="rolSecenekleri"
            option-label="label"
            option-value="value"
            show-clear
            class="w-full"
            :aria-label="t('istisna.kural.ilkSorumluRol')"
          />
        </div>
        <div class="ist-form-alan">
          <label for="istisna-kural-politika">{{ t('istisna.kural.eskalasyonPolitikasi') }}</label>
          <Select
            v-if="politikalar.length"
            id="istisna-kural-politika"
            v-model="form.eskalasyonPolitikasiId"
            :options="politikaSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('istisna.kural.eskalasyonPolitikasi')"
          />
          <span
            v-else
            class="ist-meta-deger"
          >{{ politikaEtiketi(form.eskalasyonPolitikasiId) }}</span>
        </div>
        <div class="ist-form-alan ist-form-alan--genis">
          <div class="ist-form-satir">
            <label class="ist-zorunlu-secim">
              <Checkbox
                v-model="form.otomatikKapat"
                binary
                input-id="istisna-kural-otomatik-kapat"
              />
              <span>{{ t('istisna.kural.otomatikKapat') }}</span>
            </label>
            <label class="ist-zorunlu-secim">
              <Checkbox
                v-model="form.tekrarBirlestir"
                binary
                input-id="istisna-kural-tekrar-birlestir"
              />
              <span>{{ t('istisna.kural.tekrarBirlestir') }}</span>
            </label>
          </div>
        </div>

        <div class="ist-form-alan ist-form-alan--genis">
          <div class="ist-form-bolum">
            <strong>{{ t('istisna.kural.kosul') }}</strong>
            <p
              v-if="!kosulAlanlari.length"
              class="ist-alt-not"
            >
              {{ t('istisna.kural.kosulYok') }}
            </p>
            <div
              v-else
              class="ist-kural-kosul"
            >
              <div
                v-for="alan in kosulAlanlari"
                :key="alan.anahtar"
                class="ist-form-alan"
              >
                <label :for="`istisna-kural-kosul-${alan.anahtar}`">{{ kosulAlanEtiketi(alan.anahtar, t) }}</label>
                <InputNumber
                  v-if="alan.tip === 'number'"
                  :id="`istisna-kural-kosul-${alan.anahtar}`"
                  v-model="form.kosul[alan.anahtar]"
                  :min="0"
                  :min-fraction-digits="alan.ondalik ? 2 : 0"
                  class="w-full"
                  :aria-label="kosulAlanEtiketi(alan.anahtar, t)"
                />
                <InputText
                  v-else
                  :id="`istisna-kural-kosul-${alan.anahtar}`"
                  v-model="form.kosul[alan.anahtar]"
                  class="w-full"
                  :aria-label="kosulAlanEtiketi(alan.anahtar, t)"
                />
              </div>
            </div>
            <details
              v-if="bilinmeyenVar"
              class="ist-zaman-degisiklik"
            >
              <summary>{{ t('istisna.kural.bilinmeyenKosullar') }}</summary>
              <pre class="ist-pre">{{ jsonYaz(bilinmeyenKosul) }}</pre>
            </details>
          </div>
        </div>

        <div class="ist-form-alan ist-form-alan--genis">
          <div class="ist-form-bolum">
            <div class="ist-form-bolum-ust">
              <strong>{{ t('istisna.kural.adimlar') }}</strong>
              <Button
                :label="t('istisna.kural.adimEkle')"
                icon="pi pi-plus"
                size="small"
                outlined
                type="button"
                data-test="istisna-kural-adim-ekle"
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
                  :placeholder="t('istisna.kural.adimBaslik')"
                  :aria-label="`${t('istisna.kural.adimBaslik')} ${index + 1}`"
                />
                <InputText
                  v-model="adim.aciklama"
                  :placeholder="t('istisna.kural.adimAciklama')"
                  :aria-label="`${t('istisna.kural.adimAciklama')} ${index + 1}`"
                />
                <label class="ist-zorunlu-secim">
                  <Checkbox
                    v-model="adim.zorunlu"
                    binary
                    :input-id="`istisna-kural-adim-zorunlu-${index}`"
                  />
                  <span>{{ t('istisna.kural.kuralZorunlu') }}</span>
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
          @click="duzenleDialog = false"
        />
        <Button
          :label="t('istisna.kaydet')"
          icon="pi pi-check"
          :loading="kaydediliyor"
          data-test="istisna-kural-kaydet"
          @click="kaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import { istisnaEskalasyonAPI, istisnaKuraliAPI } from '../../api/index.js'
import { useAuthStore } from '../../stores/authStore.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import {
  ONEMLER,
  adimlariPayload,
  hataMesajiAl,
  jsonYaz,
  kategoriEtiketi,
  kuralKosulAlanlari,
  kosulAlanEtiketi,
  onemEtiketi,
  onemSinifi
} from './istisnaYardimci.js'

const props = defineProps({
  roller: { type: Array, default: () => [] }
})

const emit = defineEmits(['erisim-yok'])
const { t } = useI18n()
const authStore = useAuthStore()
const toast = useToastBildirim()

const canAdmin = computed(() => authStore.isAdmin || authStore.hasPermission('ISTISNA_ADMIN'))

const kurallar = ref([])
const politikalar = ref([])
const yukleniyor = ref(false)
const hata = ref('')
const erisimYok = ref(false)
const duzenleDialog = ref(false)
const kaydediliyor = ref(false)
const kuralKod = ref('')
const kuralId = ref(null)
const form = ref(bosForm())
let adimSayac = 0

function bosForm() {
  return {
    ad: '',
    aciklama: '',
    varsayilanOnem: '',
    slaDakika: null,
    ilkSorumluRol: '',
    eskalasyonPolitikasiId: '',
    otomatikKapat: false,
    tekrarBirlestir: false,
    kosul: {},
    adimlar: []
  }
}

const onemSecenekleri = computed(() =>
  ONEMLER.map((o) => ({ value: o, label: t(`istisna.onem.${o}`) }))
)

const rolSecenekleri = computed(() => {
  const roller = [...(props.roller || [])]
  if (form.value.ilkSorumluRol && !roller.includes(form.value.ilkSorumluRol)) {
    roller.push(form.value.ilkSorumluRol)
  }
  return roller.map((rol) => ({ value: rol, label: rol }))
})

const politikaSecenekleri = computed(() => [
  { value: '', label: t('istisna.kural.eskalasyonYok') },
  ...(politikalar.value || []).map((p) => ({ value: p.id, label: p.ad }))
])

const kosulAlanlari = computed(() => kuralKosulAlanlari(kuralKod.value))

const bilinmeyenKosul = computed(() => {
  const bilinen = new Set(kosulAlanlari.value.map((alan) => alan.anahtar))
  const sonuc = {}
  for (const [anahtar, deger] of Object.entries(form.value.kosul || {})) {
    if (!bilinen.has(anahtar)) sonuc[anahtar] = deger
  }
  return sonuc
})

const bilinmeyenVar = computed(() => Object.keys(bilinmeyenKosul.value).length > 0)

const slaMetni = (dakika) =>
  dakika == null ? t('istisna.kural.slaVarsayilan') : t('istisna.sla.dakika', { dakika })

const politikaEtiketi = (politikaId) => {
  if (politikaId == null || politikaId === '') return t('istisna.kural.eskalasyonYok')
  const bulunan = (politikalar.value || []).find((p) => p.id === politikaId)
  return bulunan ? bulunan.ad : `#${politikaId}`
}

const kurallariYukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  try {
    const res = await istisnaKuraliAPI.liste({ meta: { sessiz: true } })
    const veri = res?.data
    kurallar.value = Array.isArray(veri) ? veri : Array.isArray(veri?.content) ? veri.content : []
  } catch (err) {
    if (err?.response?.status === 403) {
      erisimYok.value = true
      emit('erisim-yok')
    } else {
      hata.value = hataMesajiAl(err, t)
    }
  } finally {
    yukleniyor.value = false
  }
}

const politikalariYukle = async () => {
  try {
    const res = await istisnaEskalasyonAPI.liste({ meta: { sessiz: true } })
    const veri = res?.data
    politikalar.value = Array.isArray(veri) ? veri : []
  } catch {
    politikalar.value = []
  }
}

const aktifDegistir = async (kural, deger) => {
  if (!canAdmin.value) return
  const yeni = deger === true
  try {
    await istisnaKuraliAPI.guncelle(kural.id, { aktif: yeni })
    kural.aktif = yeni
    toast.basarili(t('istisna.kural.kuralDurumGuncellendi'))
  } catch (err) {
    toast.hata(hataMesajiAl(err, t))
  }
}

const duzenleAc = (kural) => {
  kuralKod.value = kural.kod
  kuralId.value = kural.id
  const alanlar = kuralKosulAlanlari(kural.kod)
  const kosul = { ...(kural.kosul || {}) }
  for (const alan of alanlar) {
    if (kosul[alan.anahtar] == null) kosul[alan.anahtar] = alan.varsayilan
  }
  form.value = {
    ad: kural.ad || '',
    aciklama: kural.aciklama || '',
    varsayilanOnem: kural.varsayilanOnem || '',
    slaDakika: kural.slaDakika ?? null,
    ilkSorumluRol: kural.ilkSorumluRol || '',
    eskalasyonPolitikasiId: kural.eskalasyonPolitikasiId ?? '',
    otomatikKapat: kural.otomatikKapat === true,
    tekrarBirlestir: kural.tekrarBirlestir === true,
    kosul,
    adimlar: (kural.adimlar || []).map((adim) => {
      adimSayac += 1
      return {
        _anahtar: adimSayac,
        baslik: adim.baslik || '',
        aciklama: adim.aciklama || '',
        zorunlu: adim.zorunlu === true
      }
    })
  }
  duzenleDialog.value = true
}

const adimEkle = () => {
  adimSayac += 1
  form.value.adimlar.push({ _anahtar: adimSayac, baslik: '', aciklama: '', zorunlu: false })
}

const adimSil = (index) => {
  form.value.adimlar.splice(index, 1)
}

const kosulTemizle = () => {
  const sonuc = {}
  for (const [anahtar, deger] of Object.entries(form.value.kosul || {})) {
    if (deger == null) continue
    if (typeof deger === 'string') {
      if (!deger.trim()) continue
      sonuc[anahtar] = deger.trim()
    } else {
      sonuc[anahtar] = deger
    }
  }
  return sonuc
}

const kaydet = async () => {
  if (kaydediliyor.value) return
  const ad = form.value.ad.trim()
  if (!ad) {
    toast.uyari(t('istisna.kural.adZorunlu'))
    return
  }
  const doluAdimlar = (form.value.adimlar || []).filter(
    (adim) => adim.baslik.trim() || adim.aciklama.trim()
  )
  if (doluAdimlar.some((adim) => !adim.baslik.trim())) {
    toast.uyari(t('istisna.kural.adimBaslikZorunlu'))
    return
  }
  const govde = {
    ad,
    aciklama: form.value.aciklama.trim(),
    varsayilanOnem: form.value.varsayilanOnem || undefined,
    slaDakika:
      form.value.slaDakika === null || form.value.slaDakika === ''
        ? null
        : Number(form.value.slaDakika),
    ilkSorumluRol: form.value.ilkSorumluRol || null,
    eskalasyonPolitikasiId:
      form.value.eskalasyonPolitikasiId === '' || form.value.eskalasyonPolitikasiId == null
        ? null
        : form.value.eskalasyonPolitikasiId,
    otomatikKapat: form.value.otomatikKapat === true,
    tekrarBirlestir: form.value.tekrarBirlestir === true,
    kosul: kosulTemizle(),
    adimlar: adimlariPayload(doluAdimlar)
  }
  kaydediliyor.value = true
  try {
    if (kuralId.value == null) throw new Error('kural')
    await istisnaKuraliAPI.guncelle(kuralId.value, govde)
    toast.basarili(t('istisna.kural.guncellendi'))
    duzenleDialog.value = false
    await kurallariYukle()
  } catch (err) {
    toast.hata(hataMesajiAl(err, t))
  } finally {
    kaydediliyor.value = false
  }
}

onMounted(() => {
  kurallariYukle()
  politikalariYukle()
})

defineExpose({ yenile: kurallariYukle })
</script>
