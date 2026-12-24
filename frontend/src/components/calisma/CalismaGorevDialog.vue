<template>
  <AppDialog
    :visible="visible"
    :header="dialogBaslik"
    size="lg"
    :draggable="false"
    @update:visible="emit('update:visible', $event)"
  >
    <form
      class="cg-form"
      data-test="calisma-gorev-form"
      @submit.prevent="kaydet"
    >
      <p
        v-if="sohbetMesaj && sohbetModu"
        class="cg-sohbet-ozet"
      >
        <i
          class="pi pi-comment"
          aria-hidden="true"
        />
        <span>{{ mesajOzet }}</span>
      </p>

      <div class="cg-alan">
        <label :for="alanId('baslik')">{{ t('calisma.baslik') }} *</label>
        <InputText
          :id="alanId('baslik')"
          v-model="form.baslik"
          maxlength="240"
          class="w-full"
          :disabled="kaydediliyor"
          data-test="cg-baslik"
        />
      </div>

      <div class="cg-alan">
        <label :for="alanId('aciklama')">{{ t('calisma.aciklama') }}</label>
        <Textarea
          :id="alanId('aciklama')"
          v-model="form.aciklama"
          rows="3"
          maxlength="4000"
          class="w-full"
          :disabled="kaydediliyor"
        />
      </div>

      <div class="cg-grid-2">
        <div
          v-if="!sohbetModu || departmanlar.length"
          class="cg-alan"
        >
          <span class="cg-alan-etiket">{{ t('calisma.departman') }}</span>
          <Select
            v-model="form.departmanId"
            :input-id="alanId('departman')"
            :options="departmanFallback"
            option-label="ad"
            option-value="id"
            show-clear
            filter
            :placeholder="t('calisma.departmanSec')"
            :aria-label="t('calisma.departman')"
            class="w-full"
            :disabled="kaydediliyor"
          />
        </div>

        <div class="cg-alan">
          <span class="cg-alan-etiket">{{ t('calisma.sorumlu') }}</span>
          <Select
            v-model="form.sorumluKullaniciId"
            :input-id="alanId('sorumlu')"
            :options="kullaniciSecenekleri"
            option-label="etiket"
            option-value="id"
            show-clear
            filter
            :placeholder="t('calisma.sorumluSec')"
            :aria-label="t('calisma.sorumlu')"
            class="w-full"
            :disabled="kaydediliyor"
          />
        </div>
      </div>

      <div
        v-if="!sohbetModu"
        class="cg-alan"
      >
        <span class="cg-alan-etiket">{{ t('calisma.atananlar') }}</span>
        <MultiSelect
          v-model="form.atananKullaniciIdleri"
          :input-id="alanId('atananlar')"
          :options="kullaniciSecenekleri"
          option-label="etiket"
          option-value="id"
          filter
          display="chip"
          :placeholder="t('calisma.atananlarSec')"
          :aria-label="t('calisma.atananlar')"
          class="w-full"
          :disabled="kaydediliyor"
        />
      </div>

      <div class="cg-grid-3">
        <div class="cg-alan">
          <span class="cg-alan-etiket">{{ t('calisma.oncelik') }}</span>
          <Select
            v-model="form.oncelik"
            :input-id="alanId('oncelik')"
            :options="oncelikSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('calisma.oncelik')"
            class="w-full"
            :disabled="kaydediliyor"
          />
        </div>
        <div
          v-if="!sohbetModu"
          class="cg-alan"
        >
          <label :for="alanId('baslangic')">{{ t('calisma.baslangicTarihi') }}</label>
          <input
            :id="alanId('baslangic')"
            v-model="form.baslangicTarihi"
            type="date"
            class="cg-girdi"
            :disabled="kaydediliyor"
          >
        </div>
        <div class="cg-alan">
          <label :for="alanId('teslim')">{{ t('calisma.sonTeslimTarihi') }}</label>
          <input
            :id="alanId('teslim')"
            v-model="form.sonTeslimTarihi"
            type="date"
            class="cg-girdi"
            :disabled="kaydediliyor"
          >
        </div>
      </div>

      <div class="cg-grid-2">
        <div
          v-if="!sohbetModu"
          class="cg-alan"
        >
          <span class="cg-alan-etiket">{{ t('calisma.gorunurluk') }}</span>
          <Select
            v-model="form.gorunurluk"
            :input-id="alanId('gorunurluk')"
            :options="gorunurlukSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('calisma.gorunurluk')"
            class="w-full"
            :disabled="kaydediliyor"
          />
        </div>
        <div class="cg-alan cg-alan--anahtar">
          <label :for="alanId('onay')">{{ t('calisma.onayGerekli') }}</label>
          <ToggleSwitch
            v-model="form.onayGerekli"
            :input-id="alanId('onay')"
            :disabled="kaydediliyor"
          />
        </div>
      </div>

      <template v-if="!sohbetModu">
        <div class="cg-grid-3">
          <div class="cg-alan">
            <span class="cg-alan-etiket">{{ t('calisma.tekrar') }}</span>
            <Select
              v-model="form.tekrarTip"
              :input-id="alanId('tekrarTip')"
              :options="tekrarSecenekleri"
              option-label="label"
              option-value="value"
              :aria-label="t('calisma.tekrar')"
              class="w-full"
              :disabled="kaydediliyor"
            />
          </div>
          <div
            v-if="form.tekrarTip !== 'YOK'"
            class="cg-alan"
          >
            <label :for="alanId('tekrarAralik')">{{ t('calisma.tekrarAralik') }}</label>
            <input
              :id="alanId('tekrarAralik')"
              v-model.number="form.tekrarAralik"
              type="number"
              min="1"
              max="365"
              class="cg-girdi"
              :disabled="kaydediliyor"
            >
          </div>
          <div
            v-if="form.tekrarTip !== 'YOK'"
            class="cg-alan"
          >
            <label :for="alanId('tekrarBitis')">{{ t('calisma.tekrarBitisTarihi') }}</label>
            <input
              :id="alanId('tekrarBitis')"
              v-model="form.tekrarBitisTarihi"
              type="date"
              class="cg-girdi"
              :disabled="kaydediliyor"
            >
          </div>
        </div>

        <fieldset
          v-if="form.tekrarTip === 'HAFTALIK'"
          class="cg-hafta"
        >
          <legend>{{ t('calisma.tekrarHaftaGunleri') }}</legend>
          <label
            v-for="gun in haftaGunleri"
            :key="gun.deger"
            class="cg-hafta-gun"
          >
            <input
              v-model="form.tekrarHaftaGunleri"
              type="checkbox"
              :value="gun.deger"
              :disabled="kaydediliyor"
            >
            <span>{{ gun.etiket }}</span>
          </label>
        </fieldset>

        <fieldset
          v-if="!duzenlemeMi"
          class="cg-kontrol"
          data-test="cg-kontrol-maddeleri"
        >
          <legend>{{ t('calisma.kontrolMaddeleri') }}</legend>
          <div
            v-for="(madde, index) in form.kontrolMaddeleri"
            :key="`km-${index}`"
            class="cg-kontrol-satir"
          >
            <InputText
              v-model="form.kontrolMaddeleri[index]"
              maxlength="240"
              class="w-full"
              :placeholder="t('calisma.kontrolMaddesiPlaceholder')"
              :aria-label="t('calisma.kontrolMaddesiPlaceholder')"
              :disabled="kaydediliyor"
            />
            <Button
              type="button"
              icon="pi pi-times"
              text
              size="small"
              :aria-label="t('calisma.maddeSil')"
              :title="t('calisma.maddeSil')"
              :disabled="form.kontrolMaddeleri.length <= 1"
              @click="kontrolMaddesiKaldir(index)"
            />
          </div>
          <Button
            type="button"
            :label="t('calisma.maddeEkle')"
            icon="pi pi-plus"
            size="small"
            text
            data-test="cg-madde-ekle"
            @click="kontrolMaddesiEkle"
          />
        </fieldset>

        <div
          v-if="!duzenlemeMi && !sohbetModu"
          class="cg-toplu"
        >
          <label class="cg-toplu-kutu">
            <input
              v-model="form.topluMod"
              type="checkbox"
              data-test="cg-toplu-mod"
            >
            <span>{{ t('calisma.topluGorev') }}</span>
          </label>
          <p class="cg-ipucu">
            {{ t('calisma.topluGorevIpucu') }}
          </p>
          <div
            v-if="form.topluMod"
            class="cg-alt-satirlar"
            data-test="cg-alt-satirlar"
          >
            <div
              v-for="(satir, index) in form.altGorevler"
              :key="satir.key"
              class="cg-alt-satir"
            >
              <InputText
                v-model="satir.baslik"
                maxlength="240"
                class="w-full"
                :placeholder="t('calisma.altGorevBaslik')"
                :aria-label="t('calisma.altGorevBaslik')"
                :disabled="kaydediliyor"
              />
              <Select
                v-model="satir.sorumluKullaniciId"
                :options="kullaniciSecenekleri"
                option-label="etiket"
                option-value="id"
                show-clear
                filter
                :placeholder="t('calisma.sorumluSec')"
                :aria-label="t('calisma.sorumlu')"
                class="cg-alt-sorumlu"
                :disabled="kaydediliyor"
              />
              <input
                v-model="satir.sonTeslimTarihi"
                type="date"
                class="cg-girdi cg-alt-tarih"
                :aria-label="t('calisma.sonTeslimTarihi')"
                :disabled="kaydediliyor"
              >
              <Button
                type="button"
                icon="pi pi-times"
                text
                severity="secondary"
                :aria-label="t('calisma.satirSil')"
                :title="t('calisma.satirSil')"
                :disabled="form.altGorevler.length <= 1"
                @click="altSatirKaldir(index)"
              />
            </div>
            <Button
              type="button"
              :label="t('calisma.altGorevSatiriEkle')"
              icon="pi pi-plus"
              size="small"
              text
              data-test="cg-alt-satir-ekle"
              @click="altSatirEkle"
            />
          </div>
        </div>
      </template>

      <p
        v-if="hataMesaji"
        class="cg-hata"
        role="alert"
      >
        {{ hataMesaji }}
      </p>
    </form>

    <template #footer>
      <Button
        :label="t('common.cancel')"
        class="p-button-text"
        :disabled="kaydediliyor"
        @click="emit('update:visible', false)"
      />
      <Button
        :label="gonderEtiketi"
        icon="pi pi-check"
        :loading="kaydediliyor"
        data-test="cg-kaydet"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Select from 'primevue/select'
import Textarea from 'primevue/textarea'
import MultiSelect from 'primevue/multiselect'
import ToggleSwitch from 'primevue/toggleswitch'
import AppDialog from '../AppDialog.vue'
import {
  HAFTA_GUNLERI,
  ONCELIKLER,
  GORUNURLUKLER,
  TEKRAR_TIPLERI,
  oncelikEtiketi,
  gorunurlukEtiketi,
  tekrarEtiketi,
  kullaniciAdi
} from './calismaYardimci.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  gorev: { type: Object, default: null },
  sohbetMesaj: { type: Object, default: null },
  sohbetModu: { type: Boolean, default: false },
  kullanicilar: { type: Array, default: () => [] },
  departmanlar: { type: Array, default: () => [] },
  kaydediliyor: { type: Boolean, default: false },
  varsayilanTarih: { type: String, default: '' },
  varsayilanSorumlu: { type: [Number, String], default: null }
})

const emit = defineEmits(['update:visible', 'kaydet'])
const { t } = useI18n()

let satirSayaci = 0
const yeniAltSatir = (ek = {}) => ({
  key: ++satirSayaci,
  baslik: '',
  sorumluKullaniciId: null,
  sonTeslimTarihi: '',
  ...ek
})

const bosForm = () => ({
  baslik: '',
  aciklama: '',
  departmanId: null,
  sorumluKullaniciId: props.varsayilanSorumlu ?? null,
  atananKullaniciIdleri: [],
  oncelik: 'ORTA',
  baslangicTarihi: '',
  sonTeslimTarihi: props.varsayilanTarih || '',
  onayGerekli: false,
  gorunurluk: 'DEPARTMAN',
  tekrarTip: 'YOK',
  tekrarAralik: 1,
  tekrarHaftaGunleri: [],
  tekrarBitisTarihi: '',
  kontrolMaddeleri: [''],
  topluMod: false,
  altGorevler: []
})

const form = ref(bosForm())
const hataMesaji = ref('')

const duzenlemeMi = computed(() => !!props.gorev?.id)

const dialogBaslik = computed(() =>
  props.sohbetModu
    ? t('calisma.sohbetGorevBaslik')
    : duzenlemeMi.value
      ? t('calisma.gorevDuzenle')
      : t('calisma.yeniGorev')
)

const gonderEtiketi = computed(() => {
  if (duzenlemeMi.value || props.sohbetModu) return t('calisma.gorevKaydet')
  return form.value.topluMod ? t('calisma.topluOlustur') : t('calisma.gorevOlustur')
})

const alanId = (ad) => `cg-${props.sohbetModu ? 'sohbet-' : ''}${ad}`

const kullaniciSecenekleri = computed(() =>
  props.kullanicilar.map((k) => ({
    id: k.id,
    etiket: kullaniciAdi(k),
    username: k.username || ''
  }))
)

const departmanFallback = computed(() =>
  props.departmanlar.map((d) => ({ id: d.id, ad: d.ad || d.kod || `#${d.id}` }))
)

const oncelikSecenekleri = computed(() =>
  ONCELIKLER.map((o) => ({ value: o, label: oncelikEtiketi(t, o) }))
)
const gorunurlukSecenekleri = computed(() =>
  GORUNURLUKLER.map((g) => ({ value: g, label: gorunurlukEtiketi(t, g) }))
)
const tekrarSecenekleri = computed(() =>
  TEKRAR_TIPLERI.map((r) => ({ value: r, label: tekrarEtiketi(t, r) }))
)

const haftaGunleri = computed(() => {
  const adlar = [
    t('calisma.gunPzt'),
    t('calisma.gunSal'),
    t('calisma.gunCar'),
    t('calisma.gunPer'),
    t('calisma.gunCum'),
    t('calisma.gunCmt'),
    t('calisma.gunPaz')
  ]
  return HAFTA_GUNLERI.map((deger, index) => ({ deger, etiket: adlar[index] }))
})

const mesajOzet = computed(() => {
  const metin = String(props.sohbetMesaj?.mesaj || '').trim()
  if (!metin) return props.sohbetMesaj?.dosyaUrl ? t('sohbet.dosya') : ''
  return metin.length > 180 ? `${metin.slice(0, 177)}...` : metin
})

const haftaGunleriDizisi = (deger) => {
  if (Array.isArray(deger)) return deger.map(Number).filter(Number.isFinite)
  return String(deger || '')
    .split(',')
    .map((x) => Number(String(x).trim()))
    .filter(Number.isFinite)
}

const formuDoldur = () => {
  hataMesaji.value = ''
  if (duzenlemeMi.value) {
    const g = props.gorev
    form.value = {
      ...bosForm(),
      baslik: g.baslik || '',
      aciklama: g.aciklama || '',
      departmanId: g.departmanId ?? null,
      sorumluKullaniciId: g.sorumluKullaniciId ?? null,
      atananKullaniciIdleri: (g.atananlar || []).map((a) => a.kullaniciId).filter((id) => id != null),
      oncelik: g.oncelik || 'ORTA',
      baslangicTarihi: String(g.baslangicTarihi || '').slice(0, 10),
      sonTeslimTarihi: String(g.sonTeslimTarihi || '').slice(0, 10),
      onayGerekli: g.onayGerekli === true,
      gorunurluk: g.gorunurluk || 'DEPARTMAN',
      tekrarTip: g.tekrarTip || 'YOK',
      tekrarAralik: g.tekrarAralik || 1,
      tekrarHaftaGunleri: haftaGunleriDizisi(g.tekrarHaftaGunleri),
      tekrarBitisTarihi: String(g.tekrarBitisTarihi || '').slice(0, 10),
      kontrolMaddeleri: [''],
      topluMod: false,
      altGorevler: []
    }
    return
  }
  const temel = bosForm()
  if (props.sohbetMesaj) {
    const metin = String(props.sohbetMesaj.mesaj || '').trim()
    temel.baslik = metin
      ? metin.slice(0, 120)
      : props.sohbetMesaj.dosyaUrl
        ? t('sohbet.dosya')
        : ''
    temel.aciklama = metin ? metin.slice(0, 1000) : ''
  }
  form.value = temel
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) formuDoldur()
  },
  { immediate: true }
)

const kontrolMaddesiEkle = () => {
  form.value.kontrolMaddeleri.push('')
}

const kontrolMaddesiKaldir = (index) => {
  if (form.value.kontrolMaddeleri.length <= 1) return
  form.value.kontrolMaddeleri.splice(index, 1)
}

const altSatirEkle = () => {
  form.value.altGorevler.push(yeniAltSatir())
}

const altSatirKaldir = (index) => {
  if (form.value.altGorevler.length <= 1) return
  form.value.altGorevler.splice(index, 1)
}

watch(
  () => form.value.topluMod,
  (acik) => {
    if (acik && !form.value.altGorevler.length) form.value.altGorevler = [yeniAltSatir()]
  }
)

const kaydet = () => {
  if (props.kaydediliyor) return
  hataMesaji.value = ''
  const f = form.value
  if (!String(f.baslik || '').trim()) {
    hataMesaji.value = t('calisma.baslikZorunlu')
    return
  }
  if (f.baslangicTarihi && f.sonTeslimTarihi && f.baslangicTarihi > f.sonTeslimTarihi) {
    hataMesaji.value = t('calisma.tarihHatasi')
    return
  }
  if (f.topluMod && !duzenlemeMi.value && !props.sohbetModu) {
    const basliklar = f.altGorevler.map((s) => String(s.baslik || '').trim()).filter(Boolean)
    if (!basliklar.length) {
      hataMesaji.value = t('calisma.altGorevZorunlu')
      return
    }
  }
  const payload = {
    baslik: String(f.baslik).trim(),
    aciklama: String(f.aciklama || '').trim(),
    departmanId: f.departmanId ?? null,
    sorumluKullaniciId: f.sorumluKullaniciId ?? null,
    atananKullaniciIdleri: (f.atananKullaniciIdleri || []).filter((id) => id != null),
    oncelik: f.oncelik,
    baslangicTarihi: f.baslangicTarihi || null,
    sonTeslimTarihi: f.sonTeslimTarihi || null,
    onayGerekli: f.onayGerekli === true,
    gorunurluk: f.gorunurluk,
    tekrarTip: f.tekrarTip,
    tekrarAralik: f.tekrarTip === 'YOK' ? null : Number(f.tekrarAralik) || 1,
    tekrarHaftaGunleri:
      f.tekrarTip === 'HAFTALIK' && f.tekrarHaftaGunleri.length
        ? f.tekrarHaftaGunleri.join(',')
        : null,
    tekrarBitisTarihi: f.tekrarTip === 'YOK' ? null : f.tekrarBitisTarihi || null,
    kontrolMaddeleri: f.kontrolMaddeleri
      .map((b) => String(b || '').trim())
      .filter(Boolean)
      .map((b) => ({ baslik: b })),
    toplu: !duzenlemeMi.value && !props.sohbetModu && f.topluMod === true,
    altGorevler:
      !duzenlemeMi.value && !props.sohbetModu && f.topluMod
        ? f.altGorevler
            .map((s) => ({
              baslik: String(s.baslik || '').trim(),
              sorumluKullaniciId: s.sorumluKullaniciId ?? null,
              sonTeslimTarihi: s.sonTeslimTarihi || null
            }))
            .filter((s) => s.baslik)
        : []
  }
  emit('kaydet', payload)
}
</script>

<style scoped>
.cg-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.cg-sohbet-ozet {
  display: flex;
  gap: var(--space-3);
  align-items: flex-start;
  margin: 0;
  padding: var(--space-5);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-secondary);
  font-size: var(--font-md);
  line-height: 1.5;
  overflow-wrap: anywhere;
}

.cg-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}

.cg-alan label,
.cg-alan .cg-alan-etiket,
.cg-hafta legend,
.cg-kontrol legend {
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
}

.cg-alan--anahtar {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-5);
}

.cg-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-6);
}

.cg-grid-3 {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-6);
}

.cg-girdi {
  width: 100%;
  min-height: var(--dokunma-hedef);
  padding: var(--space-3) var(--space-5);
  background: var(--bg-card);
  color: var(--text-primary);
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-md);
  font-size: var(--font-md);
  font-family: inherit;
}

.cg-girdi:focus-visible {
  outline: none;
  box-shadow: var(--focus-ring);
  border-color: var(--accent);
}

.cg-hafta,
.cg-kontrol {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-4);
  margin: 0;
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}

.cg-hafta legend,
.cg-kontrol legend {
  padding: 0 var(--space-3);
}

.cg-hafta-gun {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-4);
  min-height: var(--dokunma-hedef);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  color: var(--text-primary);
  font-size: var(--font-sm);
  cursor: pointer;
}

.cg-kontrol {
  flex-direction: column;
  align-items: stretch;
  gap: var(--space-4);
}

.cg-kontrol-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.cg-toplu {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}

.cg-toplu-kutu {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  min-height: var(--dokunma-hedef);
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  cursor: pointer;
}

.cg-ipucu {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}

.cg-alt-satirlar {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.cg-alt-satir {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(0, 1fr) minmax(0, 130px) auto;
  gap: var(--space-3);
  align-items: center;
}

.cg-hata {
  margin: 0;
  padding: var(--space-4) var(--space-5);
  background: var(--danger-soft);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  color: var(--danger-text);
  font-size: var(--font-sm);
}

@media (max-width: 720px) {
  .cg-grid-2,
  .cg-grid-3 {
    grid-template-columns: minmax(0, 1fr);
  }

  .cg-alt-satir {
    grid-template-columns: minmax(0, 1fr) auto;
  }

  .cg-alt-sorumlu,
  .cg-alt-tarih {
    grid-column: span 1;
  }
}
</style>
