<template>
  <div class="sm-icerik">
    <div class="sm-kart">
      <div>
        <h2 class="sm-kart-baslik">
          {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__baslik') }}
        </h2>
        <p class="sm-alt-not">
          {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__aciklama') }}
        </p>
      </div>
      <div class="sm-filtre-grid">
        <div class="sm-alan">
          <label for="deg-tur">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__varlikTuru') }}</label>
          <Select
            id="deg-tur"
            v-model="filtre.varlikTuru"
            :options="varlikTuruSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            editable
            :aria-label="t('sistem.sistem__degisiklikler.sistem__degisiklikler__varlikTuru')"
          />
        </div>
        <div class="sm-alan">
          <label for="deg-id">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__varlikId') }}</label>
          <InputText
            id="deg-id"
            v-model="filtre.varlikId"
            :aria-label="t('sistem.sistem__degisiklikler.sistem__degisiklikler__varlikId')"
          />
        </div>
        <div class="sm-alan">
          <label for="deg-corr">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__correlationId') }}</label>
          <InputText
            id="deg-corr"
            v-model="filtre.correlationId"
            :aria-label="t('sistem.sistem__degisiklikler.sistem__degisiklikler__correlationId')"
          />
        </div>
        <div class="sm-alan">
          <label for="deg-kullanici">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__kullanici') }}</label>
          <Select
            id="deg-kullanici"
            v-model="filtre.kullaniciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__degisiklikler.sistem__degisiklikler__kullanici')"
          />
        </div>
        <div class="sm-alan">
          <label for="deg-baslangic">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__baslangic') }}</label>
          <AppDatePicker
            id="deg-baslangic"
            v-model="filtre.baslangic"
            :aria-label="t('sistem.sistem__degisiklikler.sistem__degisiklikler__baslangic')"
          />
        </div>
        <div class="sm-alan">
          <label for="deg-bitis">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__bitis') }}</label>
          <AppDatePicker
            id="deg-bitis"
            v-model="filtre.bitis"
            :aria-label="t('sistem.sistem__degisiklikler.sistem__degisiklikler__bitis')"
          />
        </div>
        <div class="sm-alan sm-alan-genis">
          <label for="deg-arama">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__arama') }}</label>
          <InputText
            id="deg-arama"
            v-model="filtre.q"
            :placeholder="t('sistem.sistem__degisiklikler.sistem__degisiklikler__aramaPlaceholder')"
            :aria-label="t('sistem.sistem__degisiklikler.sistem__degisiklikler__arama')"
            @keyup.enter="yukle"
          />
        </div>
      </div>
      <div class="sm-filtre-aksiyonlar">
        <Button
          :label="t('sistem.temizle')"
          icon="pi pi-filter-slash"
          size="small"
          text
          @click="temizle"
        />
        <Button
          :label="t('sistem.uygula')"
          icon="pi pi-search"
          size="small"
          :loading="yukleniyor"
          @click="yukle"
        />
      </div>
    </div>

    <div class="sm-kart">
      <div
        v-if="yukleniyor"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.yukleniyor') }}
      </div>
      <div
        v-else-if="!liste.length"
        class="sm-bos"
      >
        <i
          class="pi pi-inbox"
          aria-hidden="true"
        />
        <span>{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__bos') }}</span>
      </div>
      <div
        v-else
        class="sm-tablo-sarici"
      >
        <table class="sm-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.sistem__degisiklikler__tablo__tarih') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.varlik') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.sistem__degisiklikler__tablo__islem') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.sistem__degisiklikler__tablo__tablo') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.sistem__degisiklikler__tablo__kaynak') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.correlation') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.sistem__degisiklikler__tablo__detay') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="kayit in liste"
              :key="kayit.id"
              class="sm-tablo-satir-tikla"
              @click="detayAc(kayit)"
            >
              <td class="sm-hucre-dar">
                {{ formatTarihSaat(kayit.olusturmaTarihi) }}
              </td>
              <td>{{ kayit.varlikTuru }} #{{ kayit.varlikId }}</td>
              <td>
                <span class="sm-rozet">{{ kayit.islem || '-' }}</span>
              </td>
              <td>{{ kayit.tabloAdi || '-' }}</td>
              <td>{{ kayit.kaynak || '-' }}</td>
              <td class="sm-hucre-dar">
                <button
                  v-if="kayit.correlationId"
                  type="button"
                  class="sm-link"
                  @click.stop="emit('iz-ac', kayit.correlationId)"
                >
                  {{ kayit.correlationId }}
                </button>
                <span v-else>-</span>
              </td>
              <td>
                <Button
                  :label="t('sistem.detay')"
                  size="small"
                  text
                  @click.stop="detayAc(kayit)"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <AppDialog
      v-model:visible="dialogAcik"
      :header="t('sistem.sistem__degisiklikler.detayBaslik')"
      size="lg"
    >
      <div
        v-if="secili"
        class="sm-icerik"
      >
        <div class="sm-detay-grid">
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.tarih') }}</span>
            <span class="sm-meta-deger">{{ formatTarihSaat(secili.olusturmaTarihi) }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.varlik') }}</span>
            <span class="sm-meta-deger">{{ secili.varlikTuru }} #{{ secili.varlikId }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.islem') }}</span>
            <span class="sm-meta-deger">{{ secili.islem || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.sistem__degisiklikler__tablo__tablo') }}</span>
            <span class="sm-meta-deger">{{ secili.tabloAdi || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__degisiklikler.sistem__degisiklikler__tablo.sistem__degisiklikler__tablo__kaynak') }}</span>
            <span class="sm-meta-deger">{{ secili.kaynak || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.kullanici') }}</span>
            <span class="sm-meta-deger">{{ secili.kullaniciId ?? '-' }}</span>
          </div>
        </div>
        <h3 class="sm-kart-baslik">
          {{ t('sistem.sistem__degisiklikler.diffBaslik') }}
        </h3>
        <JsonDiff
          :eski="secili.eskiDeger"
          :yeni="secili.yeniDeger"
          :degisen-alanlar="secili.degisenAlanlar"
        />
        <div class="sm-satir-grup">
          <Button
            v-if="secili.correlationId"
            :label="t('sistem.audit.iziAc')"
            icon="pi pi-sitemap"
            size="small"
            outlined
            @click="iziAcFromDetail"
          />
          <Button
            v-if="secili.varlikTuru"
            :label="t('sistem.audit.kayitAc')"
            icon="pi pi-history"
            size="small"
            outlined
            @click="kayitAc"
          />
        </div>
      </div>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import AppDatePicker from '../form/AppDatePicker.vue'
import JsonDiff from './JsonDiff.vue'
import { sistemAuditAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { hataMesajiAl } from './sistemYardimci.js'

const emit = defineEmits(['iz-ac', 'kayit-ac'])
const { t } = useI18n()
const toastBildirim = useToastBildirim()

const VARLIK_TURLERI = [
  'CariHesap',
  'Fatura',
  'Hareket',
  'Stok',
  'StokHareket',
  'Kullanici',
  'Rol',
  'Yetki',
  'Belge',
  'CalismaGorev'
]

const bosFiltre = () => ({
  varlikTuru: '',
  varlikId: '',
  correlationId: '',
  kullaniciId: '',
  q: '',
  baslangic: '',
  bitis: ''
})

const filtre = reactive(bosFiltre())
const liste = ref([])
const yukleniyor = ref(false)
const kullanicilar = ref([])
const dialogAcik = ref(false)
const secili = ref(null)

const varlikTuruSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...VARLIK_TURLERI.map((x) => ({ value: x, label: x }))
])

const kullaniciSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...kullanicilar.value.map((k) => ({
    value: k.id,
    label: k.displayName || k.username || String(k.id)
  }))
])

const parametreler = () => {
  const params = { limit: 100 }
  if (filtre.varlikTuru) params.varlikTuru = filtre.varlikTuru
  if (filtre.varlikId) params.varlikId = filtre.varlikId
  if (filtre.correlationId) params.correlationId = filtre.correlationId
  if (filtre.kullaniciId !== '' && filtre.kullaniciId != null) params.kullaniciId = filtre.kullaniciId
  if (filtre.q) params.q = filtre.q
  if (filtre.baslangic) params.baslangic = filtre.baslangic
  if (filtre.bitis) params.bitis = filtre.bitis
  return params
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const res = await sistemAuditAPI.degisiklikler(parametreler())
    liste.value = Array.isArray(res.data) ? res.data : []
  } catch (err) {
    liste.value = []
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    yukleniyor.value = false
  }
}

const temizle = () => {
  Object.assign(filtre, bosFiltre())
  yukle()
}

const detayAc = (kayit) => {
  secili.value = kayit
  dialogAcik.value = true
}

const iziAcFromDetail = () => {
  if (!secili.value?.correlationId) return
  dialogAcik.value = false
  emit('iz-ac', secili.value.correlationId)
}

const kayitAc = () => {
  if (!secili.value?.varlikTuru) return
  dialogAcik.value = false
  emit('kayit-ac', { varlikTuru: secili.value.varlikTuru, varlikId: secili.value.varlikId })
}

onMounted(async () => {
  try {
    const res = await sistemAuditAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res.data) ? res.data : []
  } catch {
    /* kullanici listesi opsiyonel */
  }
  yukle()
})
</script>
