<template>
  <AppDialog
    :visible="visible"
    :header="t('arsiv.yukle_baslik')"
    modal
    size="lg"
    :draggable="false"
    @update:visible="kapat"
  >
    <form
      class="yukle-form"
      @submit.prevent="yukle"
    >
      <div
        class="birakma-alani"
        :class="{ 'birakma-alani--aktif': suruklemede, 'birakma-alani--secili': !!dosya }"
        role="button"
        tabindex="0"
        :aria-label="t('arsiv.yukle_dosyaSec')"
        @click="dosyaInput?.click()"
        @keydown.enter.prevent="dosyaInput?.click()"
        @keydown.space.prevent="dosyaInput?.click()"
        @dragover.prevent="suruklemede = true"
        @dragleave.prevent="suruklemede = false"
        @drop.prevent="dosyaBirakildi"
      >
        <input
          ref="dosyaInput"
          type="file"
          class="sr-only"
          :accept="kabulEdilen"
          @change="dosyaSecildi"
        >
        <i
          class="pi pi-cloud-upload birakma-ikon"
          aria-hidden="true"
        />
        <p class="birakma-metin">
          {{ dosya ? t('arsiv.yukle_seciliDosya', { ad: dosya.name }) : t('arsiv.yukle_dosyaSecAciklama') }}
        </p>
        <p
          v-if="dosya"
          class="birakma-boyut"
        >
          {{ formatBoyut(dosya.size) }}
        </p>
        <p class="birakma-kabul">
          {{ t('arsiv.yukle_kabulEdilen') }}
        </p>
      </div>

      <div class="form-grid">
        <div class="form-alan">
          <label for="yukle-tur">{{ t('arsiv.yukle_tur') }}</label>
          <Select
            v-model="form.tur"
            input-id="yukle-tur"
            :options="turSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div class="form-alan">
          <label for="yukle-klasor">{{ t('arsiv.yukle_klasor') }}</label>
          <Select
            v-model="form.klasorId"
            input-id="yukle-klasor"
            :options="klasorSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div class="form-alan">
          <label for="yukle-gizlilik">{{ t('arsiv.yukle_gizlilik') }}</label>
          <Select
            v-model="form.gizlilik"
            input-id="yukle-gizlilik"
            :options="gizlilikSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
          />
        </div>
        <div class="form-alan">
          <label for="yukle-etiket">{{ t('arsiv.yukle_etiketler') }}</label>
          <MultiSelect
            v-model="form.etiketIdleri"
            input-id="yukle-etiket"
            :options="etiketListesi"
            option-label="ad"
            option-value="id"
            :placeholder="t('arsiv.seciniz')"
            class="w-full"
            filter
          />
        </div>
        <div class="form-alan form-alan--genis">
          <label for="yukle-etiket-ad">{{ t('arsiv.yukle_etiketEkle') }}</label>
          <div class="etiket-ekle-satir">
            <InputText
              id="yukle-etiket-ad"
              v-model="yeniEtiket.ad"
              :placeholder="t('arsiv.yukle_etiketAdi')"
              class="etiket-ad-input"
            />
            <InputText
              v-model="yeniEtiket.renk"
              :placeholder="t('arsiv.yukle_etiketRenk')"
              class="etiket-renk-input"
            />
            <Button
              type="button"
              icon="pi pi-plus"
              :aria-label="t('arsiv.yukle_etiketEkle')"
              :label="t('arsiv.yukle_etiketEkle')"
              size="small"
              text
              :loading="etiketEkleniyor"
              @click="etiketEkle"
            />
          </div>
        </div>
        <div class="form-alan form-alan--genis">
          <label for="yukle-aciklama">{{ t('arsiv.yukle_aciklama') }}</label>
          <Textarea
            id="yukle-aciklama"
            v-model="form.aciklama"
            rows="2"
            auto-resize
            class="w-full"
          />
        </div>
        <div class="form-alan form-alan--genis">
          <label for="yukle-dahili">{{ t('arsiv.yukle_dahiliNot') }}</label>
          <Textarea
            id="yukle-dahili"
            v-model="form.dahiliNot"
            rows="2"
            auto-resize
            class="w-full"
          />
        </div>
        <div class="form-alan">
          <label for="yukle-sorumlu">{{ t('arsiv.yukle_sorumluKullanici') }}</label>
          <Select
            v-model="form.sorumluKullaniciId"
            input-id="yukle-sorumlu"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('arsiv.seciniz')"
            show-clear
            class="w-full"
          />
        </div>
        <div class="form-alan">
          <label for="yukle-departman">{{ t('arsiv.yukle_sorumluDepartman') }}</label>
          <Select
            v-model="form.sorumluDepartmanId"
            input-id="yukle-departman"
            :options="departmanSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('arsiv.seciniz')"
            show-clear
            class="w-full"
          />
        </div>
        <div class="form-alan">
          <label for="yukle-son-kullanma">{{ t('arsiv.yukle_sonKullanma') }}</label>
          <input
            id="yukle-son-kullanma"
            v-model="form.sonKullanmaTarihi"
            type="date"
            class="tarih-girdi"
          >
        </div>
        <div class="form-alan">
          <label for="yukle-sozlesme-baslangic">{{ t('arsiv.yukle_sozlesmeBaslangic') }}</label>
          <input
            id="yukle-sozlesme-baslangic"
            v-model="form.sozlesmeBaslangic"
            type="date"
            class="tarih-girdi"
          >
        </div>
        <div class="form-alan">
          <label for="yukle-sozlesme-bitis">{{ t('arsiv.yukle_sozlesmeBitis') }}</label>
          <input
            id="yukle-sozlesme-bitis"
            v-model="form.sozlesmeBitis"
            type="date"
            class="tarih-girdi"
          >
        </div>
        <div class="form-alan">
          <label for="yukle-hatirlatma">{{ t('arsiv.yukle_hatirlatmaGunleri') }}</label>
          <InputText
            id="yukle-hatirlatma"
            v-model="form.hatirlatmaGunleri"
            :placeholder="t('arsiv.yukle_hatirlatmaGunleriIpucu')"
            class="w-full"
          />
        </div>
        <div class="form-alan form-alan--onaylar">
          <label class="onay-kutu">
            <Checkbox
              v-model="form.onayGerekli"
              binary
            />
            <span>{{ t('arsiv.yukle_onayGerekli') }}</span>
          </label>
          <label class="onay-kutu">
            <Checkbox
              v-model="form.hatirlatmaAktif"
              binary
            />
            <span>{{ t('arsiv.yukle_hatirlatmaAktif') }}</span>
          </label>
        </div>
      </div>

      <fieldset class="baglanti-alani">
        <legend>{{ t('arsiv.yukle_baglantilar') }}</legend>
        <div class="baglanti-ekle">
          <Select
            v-model="yeniBaglanti.varlikTuru"
            :options="varlikTuruSecenekleri"
            option-label="label"
            option-value="value"
            :placeholder="t('arsiv.yukle_varlikTuruSec')"
            class="baglanti-tur"
          />
          <InputText
            v-model="yeniBaglanti.varlikId"
            type="number"
            min="1"
            :placeholder="t('arsiv.yukle_baglantiVarlikId')"
            :aria-label="t('arsiv.yukle_baglantiVarlikId')"
            class="baglanti-id"
          />
          <Button
            type="button"
            :label="t('arsiv.yukle_baglantiEkle')"
            icon="pi pi-link"
            size="small"
            outlined
            @click="baglantiEkle"
          />
        </div>
        <ul
          v-if="baglantilar.length"
          class="baglanti-liste"
        >
          <li
            v-for="(b, i) in baglantilar"
            :key="`${b.varlikTuru}-${b.varlikId}-${i}`"
          >
            <Tag :value="`${varlikEtiketi(b.varlikTuru)} #${b.varlikId}`" />
            <Button
              type="button"
              icon="pi pi-times"
              text
              size="small"
              :aria-label="t('arsiv.yukle_baglantiKaldir')"
              :title="t('arsiv.yukle_baglantiKaldir')"
              @click="baglantilar.splice(i, 1)"
            />
          </li>
        </ul>
      </fieldset>

      <div class="form-alan">
        <label for="yukle-degisiklik-notu">{{ t('arsiv.surum_degisiklikNotu') }}</label>
        <InputText
          id="yukle-degisiklik-notu"
          v-model="form.degisiklikNotu"
          class="w-full"
        />
      </div>
    </form>

    <template #footer>
      <Button
        :label="t('arsiv.iptal')"
        icon="pi pi-times"
        text
        @click="kapat"
      />
      <Button
        :label="t('arsiv.yukle_yukle')"
        icon="pi pi-upload"
        :loading="yukleniyor"
        @click="yukle"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import {
  TUR_SECENEKLERI,
  GIZLILIK_SECENEKLERI,
  VARLIK_TURLERI,
  dosyaDogrula,
  formatBoyut
} from './arsivYardimci.js'
import { arsivAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  klasorler: { type: Array, default: () => [] },
  etiketler: { type: Array, default: () => [] },
  kullanicilar: { type: Array, default: () => [] },
  departmanlar: { type: Array, default: () => [] },
  baslangicKlasorId: { type: [Number, String], default: null },
  baslangicTur: { type: String, default: 'DIGER' },
  baslangicBaglantilar: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:visible', 'yuklendi', 'etiket-olusturuldu'])
const { t } = useI18n()
const toastBildirim = useToastBildirim()

const dosyaInput = ref(null)
const dosya = ref(null)
const suruklemede = ref(false)
const yukleniyor = ref(false)
const etiketEkleniyor = ref(false)
const etiketListesi = ref([])
const baglantilar = ref([])
const yeniBaglanti = ref({ varlikTuru: null, varlikId: null })
const yeniEtiket = ref({ ad: '', renk: '' })
const form = ref(bosForm())

function bosForm() {
  return {
    tur: props.baslangicTur || 'DIGER',
    klasorId: props.baslangicKlasorId ?? null,
    etiketIdleri: [],
    aciklama: '',
    dahiliNot: '',
    gizlilik: 'NORMAL',
    onayGerekli: false,
    sonKullanmaTarihi: '',
    sozlesmeBaslangic: '',
    sozlesmeBitis: '',
    hatirlatmaGunleri: '',
    hatirlatmaAktif: false,
    sorumluKullaniciId: null,
    sorumluDepartmanId: null,
    degisiklikNotu: ''
  }
}

const kabulEdilen =
  '.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.odt,.ods,.odp,.jpg,.jpeg,.png,.gif,.webp,.bmp,.txt,.csv,.rtf,.zip'

const turSecenekleri = computed(() =>
  TUR_SECENEKLERI.map((v) => ({ value: v, label: t(`arsiv.tur_${v}`) }))
)
const gizlilikSecenekleri = computed(() =>
  GIZLILIK_SECENEKLERI.map((v) => ({ value: v, label: t(`arsiv.gizlilik_${v}`) }))
)
const varlikTuruSecenekleri = computed(() =>
  VARLIK_TURLERI.map((v) => ({ value: v, label: t(`arsiv.varlikTuru_${v}`) }))
)
const klasorSecenekleri = computed(() => [
  { value: null, label: t('arsiv.klasor_genel') },
  ...(props.klasorler || []).map((k) => ({ value: k.id, label: k.ad }))
])
const kullaniciSecenekleri = computed(() =>
  (props.kullanicilar || []).map((k) => ({ value: k.id, label: k.displayName || k.username || `#${k.id}` }))
)
const departmanSecenekleri = computed(() =>
  (props.departmanlar || []).map((d) => ({ value: d.id, label: d.ad || d.kod || `#${d.id}` }))
)

const varlikEtiketi = (tur) => t(`arsiv.varlikTuru_${tur}`)

const sifirla = () => {
  dosya.value = null
  form.value = bosForm()
  etiketListesi.value = [...(props.etiketler || [])]
  baglantilar.value = (props.baslangicBaglantilar || [])
    .filter((b) => b && b.varlikTuru && b.varlikId != null)
    .map((b) => ({ varlikTuru: b.varlikTuru, varlikId: b.varlikId }))
  yeniBaglanti.value = { varlikTuru: null, varlikId: null }
  yeniEtiket.value = { ad: '', renk: '' }
  if (dosyaInput.value) dosyaInput.value.value = ''
}

watch(
  () => props.visible,
  (gorunur) => {
    if (gorunur) sifirla()
  },
  { immediate: true }
)

const dosyaKontrol = (aday) => {
  if (!aday) return false
  const sonuc = dosyaDogrula(aday)
  if (!sonuc.gecerli) {
    toastBildirim.uyari(t(`arsiv.yukle_${sonuc.hata}`))
    return false
  }
  return true
}

const dosyaSecildi = (olay) => {
  const aday = olay?.target?.files?.[0]
  if (dosyaKontrol(aday)) dosya.value = aday
}

const dosyaBirakildi = (olay) => {
  suruklemede.value = false
  const aday = olay?.dataTransfer?.files?.[0]
  if (dosyaKontrol(aday)) dosya.value = aday
}

const etiketEkle = async () => {
  const ad = String(yeniEtiket.value.ad || '').trim()
  if (!ad || etiketEkleniyor.value) return
  etiketEkleniyor.value = true
  try {
    const yanit = await arsivAPI.etiketKaydet({ ad, renk: yeniEtiket.value.renk || undefined })
    const olusan = yanit?.data || { id: Date.now(), ad, renk: yeniEtiket.value.renk || null }
    if (!etiketListesi.value.some((e) => e.id === olusan.id)) etiketListesi.value.push(olusan)
    if (olusan.id != null) form.value.etiketIdleri.push(olusan.id)
    emit('etiket-olusturuldu', olusan)
    yeniEtiket.value = { ad: '', renk: '' }
    toastBildirim.basarili(t('arsiv.yukle_etiketEklendi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.yukle_etiketEklenemedi'))
  } finally {
    etiketEkleniyor.value = false
  }
}

const baglantiEkle = () => {
  const tur = yeniBaglanti.value.varlikTuru
  const id = Number(yeniBaglanti.value.varlikId)
  if (!tur || !Number.isFinite(id) || id <= 0) {
    toastBildirim.uyari(t('arsiv.yukle_varlikIdGerekli'))
    return
  }
  if (!baglantilar.value.some((b) => b.varlikTuru === tur && Number(b.varlikId) === id)) {
    baglantilar.value.push({ varlikTuru: tur, varlikId: id })
  }
  yeniBaglanti.value = { varlikTuru: null, varlikId: null }
}

const yukle = async () => {
  if (yukleniyor.value) return
  if (!dosya.value) {
    toastBildirim.uyari(t('arsiv.yukle_dosyaZorunlu'))
    return
  }
  const dogrulama = dosyaDogrula(dosya.value)
  if (!dogrulama.gecerli) {
    toastBildirim.uyari(t(`arsiv.yukle_${dogrulama.hata}`))
    return
  }
  const f = form.value
  const alanlar = {
    tur: f.tur,
    klasorId: f.klasorId,
    aciklama: f.aciklama,
    dahiliNot: f.dahiliNot,
    gizlilik: f.gizlilik,
    onayGerekli: String(!!f.onayGerekli),
    sonKullanmaTarihi: f.sonKullanmaTarihi,
    sozlesmeBaslangic: f.sozlesmeBaslangic,
    sozlesmeBitis: f.sozlesmeBitis,
    hatirlatmaGunleri: f.hatirlatmaGunleri,
    hatirlatmaAktif: String(!!f.hatirlatmaAktif),
    sorumluKullaniciId: f.sorumluKullaniciId,
    sorumluDepartmanId: f.sorumluDepartmanId,
    etiketIdleri: f.etiketIdleri,
    baglantilar: baglantilar.value.map((b) => `${b.varlikTuru}:${b.varlikId}`),
    degisiklikNotu: f.degisiklikNotu
  }
  yukleniyor.value = true
  try {
    const yanit = await arsivAPI.belgeYukle(dosya.value, alanlar)
    toastBildirim.basarili(t('arsiv.yukle_yuklendi'))
    emit('yuklendi', yanit?.data)
    emit('update:visible', false)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('arsiv.yukle_yuklenemedi'))
  } finally {
    yukleniyor.value = false
  }
}

const kapat = () => emit('update:visible', false)

defineExpose({
  form,
  dosya,
  yukle,
  etiketEkle,
  baglantiEkle,
  baglantilar,
  yeniBaglanti,
  yeniEtiket,
  etiketListesi,
  sifirla
})
</script>

<style scoped>
.yukle-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.birakma-alani {
  border: 2px dashed var(--border-strong);
  border-radius: var(--radius-lg);
  padding: var(--space-8) var(--space-5);
  text-align: center;
  background: var(--bg-muted);
  cursor: pointer;
  transition: border-color 150ms ease-out, background-color 150ms ease-out;
}
.birakma-alani:hover,
.birakma-alani--aktif {
  border-color: var(--accent);
  background: var(--accent-soft);
}
.birakma-alani--secili {
  border-style: solid;
  border-color: var(--accent-border);
}
.birakma-ikon {
  font-size: var(--font-24);
  color: var(--accent-text);
}
.birakma-metin {
  margin: var(--space-2) 0 0;
  font-size: var(--font-md);
  color: var(--text-primary);
  word-break: break-word;
}
.birakma-boyut {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.birakma-kabul {
  margin: var(--space-2) 0 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}
.form-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.form-alan--genis {
  grid-column: 1 / -1;
}
.form-alan > label {
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  color: var(--text-secondary);
}
.form-alan--onaylar {
  flex-direction: row;
  align-items: center;
  gap: var(--space-5);
  flex-wrap: wrap;
}
.onay-kutu {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-md);
  color: var(--text-secondary);
  cursor: pointer;
}
.etiket-ekle-satir,
.baglanti-ekle {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.etiket-ad-input {
  flex: 1;
  min-width: 120px;
}
.etiket-renk-input {
  width: 110px;
}
.baglanti-alani {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: var(--space-4);
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.baglanti-alani legend {
  padding: 0 var(--space-2);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.baglanti-tur {
  flex: 1;
  min-width: 160px;
}
.baglanti-id {
  width: 140px;
}
.baglanti-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.baglanti-liste li {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
}
.tarih-girdi {
  width: 100%;
  min-height: 38px;
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
  color: var(--text-primary);
  font-size: var(--font-md);
}
.tarih-girdi:focus-visible {
  outline: none;
  box-shadow: var(--focus-ring);
  border-color: var(--accent);
}
.w-full {
  width: 100%;
}
@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
