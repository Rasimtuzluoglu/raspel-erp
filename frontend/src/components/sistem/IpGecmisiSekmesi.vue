<template>
  <div class="sm-icerik">
    <div class="sm-kart">
      <div>
        <h2 class="sm-kart-baslik">
          {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__baslik') }}
        </h2>
        <p class="sm-alt-not">
          {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__aciklama') }}
        </p>
      </div>
      <div class="sm-filtre-grid">
        <div class="sm-alan">
          <label for="ip-kullanici">{{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__kullanici') }}</label>
          <Select
            id="ip-kullanici"
            v-model="filtre.kullaniciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__kullanici')"
          />
        </div>
        <div class="sm-alan">
          <label for="ip-adres">{{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__ip') }}</label>
          <InputText
            id="ip-adres"
            v-model="filtre.ip"
            :aria-label="t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__ip')"
          />
        </div>
        <div class="sm-alan">
          <label for="ip-path">{{ t('sistem.sistem__ipGecmisi.path') }}</label>
          <InputText
            id="ip-path"
            v-model="filtre.path"
            :aria-label="t('sistem.sistem__ipGecmisi.path')"
          />
        </div>
        <div class="sm-alan">
          <label for="ip-kod">{{ t('sistem.sistem__ipGecmisi.durumKodu') }}</label>
          <InputText
            id="ip-kod"
            v-model="filtre.durumKodu"
            inputmode="numeric"
            :aria-label="t('sistem.sistem__ipGecmisi.durumKodu')"
          />
        </div>
        <div class="sm-alan">
          <label for="ip-baslangic">{{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__baslangic') }}</label>
          <AppDatePicker
            id="ip-baslangic"
            v-model="filtre.baslangic"
            :aria-label="t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__baslangic')"
          />
        </div>
        <div class="sm-alan">
          <label for="ip-bitis">{{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__bitis') }}</label>
          <AppDatePicker
            id="ip-bitis"
            v-model="filtre.bitis"
            :aria-label="t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__bitis')"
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
          class="pi pi-globe"
          aria-hidden="true"
        />
        <span>{{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__bos') }}</span>
      </div>
      <div
        v-else
        class="sm-tablo-sarici"
      >
        <table class="sm-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__tablo.sistem__ipGecmisi__tablo__tarih') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__tablo.sistem__ipGecmisi__tablo__kullanici') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__tablo.sistem__ipGecmisi__tablo__ip') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__tablo.metot') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__tablo.sistem__ipGecmisi__tablo__path') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__tablo.sistem__ipGecmisi__tablo__durumKodu') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__tablo.sistem__ipGecmisi__tablo__sure') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__ipGecmisi.sistem__ipGecmisi__tablo.sistem__ipGecmisi__tablo__correlation') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="kayit in liste"
              :key="kayit.id"
            >
              <td class="sm-hucre-dar">
                {{ formatTarihSaat(kayit.tarih) }}
              </td>
              <td>{{ kayit.kullaniciAd || kayit.kullaniciId || '-' }}</td>
              <td class="sm-hucre-dar">
                {{ kayit.ip || '-' }}
              </td>
              <td class="sm-hucre-dar">
                {{ kayit.method || '-' }}
              </td>
              <td class="sm-kisalt">
                {{ kayit.path || '-' }}
              </td>
              <td>
                <span
                  class="sm-rozet"
                  :class="kodSinifi(kayit.durumKodu)"
                >{{ kayit.durumKodu ?? '-' }}</span>
              </td>
              <td class="sm-hucre-dar">
                {{ kayit.sureMs != null ? `${kayit.sureMs} ms` : '-' }}
              </td>
              <td class="sm-hucre-dar">
                <button
                  v-if="kayit.correlationId"
                  type="button"
                  class="sm-link"
                  @click="emit('iz-ac', kayit.correlationId)"
                >
                  {{ t('sistem.audit.iziAc') }}
                </button>
                <span v-else>-</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { sistemAuditAPI, sistemGuvenlikAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { hataMesajiAl } from './sistemYardimci.js'
import AppDatePicker from '../form/AppDatePicker.vue'

const emit = defineEmits(['iz-ac'])
const { t } = useI18n()
const toastBildirim = useToastBildirim()

const bosFiltre = () => ({
  kullaniciId: '',
  ip: '',
  path: '',
  durumKodu: '',
  baslangic: '',
  bitis: ''
})
const filtre = reactive(bosFiltre())
const kullanicilar = ref([])
const liste = ref([])
const yukleniyor = ref(false)

const kullaniciSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...kullanicilar.value.map((k) => ({
    value: k.id,
    label: k.displayName || k.username || String(k.id)
  }))
])

const kodSinifi = (kod) => {
  const k = Number(kod)
  if (!Number.isFinite(k)) return ''
  if (k >= 500) return 'sm-rozet--kotu'
  if (k >= 400) return 'sm-rozet--uyari'
  return 'sm-rozet--iyi'
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const params = { limit: 200 }
    if (filtre.kullaniciId !== '' && filtre.kullaniciId != null) params.kullaniciId = filtre.kullaniciId
    if (filtre.ip) params.ip = filtre.ip
    if (filtre.path) params.path = filtre.path
    if (filtre.durumKodu !== '' && Number.isFinite(Number(filtre.durumKodu))) {
      params.durumKodu = Number(filtre.durumKodu)
    }
    if (filtre.baslangic) params.baslangic = filtre.baslangic
    if (filtre.bitis) params.bitis = filtre.bitis
    const res = await sistemGuvenlikAPI.ipGecmisi(params)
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

onMounted(async () => {
  try {
    const res = await sistemAuditAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res.data) ? res.data : []
  } catch {
    /* opsiyonel */
  }
  yukle()
})
</script>
