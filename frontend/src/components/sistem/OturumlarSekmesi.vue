<template>
  <div class="sm-icerik">
    <div class="sm-kart">
      <div class="sm-filtre-aksiyonlar">
        <div
          class="sm-alt-sekmeler"
          role="tablist"
          :aria-label="t('sistem.sistem__oturumlar.sistem__oturumlar__baslik')"
        >
          <button
            v-for="seg in segmentler"
            :key="seg.id"
            type="button"
            role="tab"
            class="sm-alt-sekme"
            :class="{ 'sm-alt-sekme--aktif': segment === seg.id }"
            :aria-selected="segment === seg.id ? 'true' : 'false'"
            @click="segmentSec(seg.id)"
          >
            {{ seg.label }}
          </button>
        </div>
        <div class="sm-satir-grup">
          <Select
            v-model="kullaniciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            class="sm-secim"
            :aria-label="t('sistem.sistem__oturumlar.sistem__oturumlar__kullanici')"
            @change="yukle"
          />
          <Button
            icon="pi pi-refresh"
            size="small"
            text
            :aria-label="t('sistem.yenile')"
            :loading="yukleniyor"
            @click="yukle"
          />
        </div>
      </div>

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
        <span>{{ t('sistem.sistem__oturumlar.sistem__oturumlar__bos') }}</span>
      </div>
      <div
        v-else
        class="sm-tablo-sarici"
      >
        <table class="sm-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.sistem__oturumlar__tablo__kullanici') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.sistem__oturumlar__tablo__cihaz') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.sistem__oturumlar__tablo__ip') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.giris') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.sonAktivite') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.sistem__oturumlar__tablo__bitis') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.sistem__oturumlar__tablo__neden') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.sistem__oturumlar__tablo__durum') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__oturumlar.sistem__oturumlar__tablo.sistem__oturumlar__tablo__islemler') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="oturum in liste"
              :key="oturum.id || oturum.jti"
            >
              <td>{{ oturum.kullaniciAd || oturum.kullaniciId || '-' }}</td>
              <td>
                <div>{{ oturum.cihazAd || oturum.cihazKimlik || '-' }}</div>
                <span
                  v-if="oturum.cihazId"
                  class="sm-meta-etiket"
                >{{ oturum.cihazId }}</span>
              </td>
              <td class="sm-hucre-dar">
                {{ oturum.ip || '-' }}
              </td>
              <td class="sm-hucre-dar">
                {{ formatTarihSaat(oturum.girisTarihi) }}
              </td>
              <td class="sm-hucre-dar">
                {{ formatTarihSaat(oturum.sonAktivite) }}
              </td>
              <td class="sm-hucre-dar">
                {{ formatTarihSaat(oturum.cikisTarihi) }}
              </td>
              <td>{{ oturum.sonlanmaNedeni || '-' }}</td>
              <td>
                <span
                  class="sm-rozet"
                  :class="oturum.aktif ? 'sm-rozet--iyi' : 'sm-rozet--notr'"
                >
                  {{ oturum.aktif ? t('sistem.sistem__oturumlar.aktifDurum') : t('sistem.sistem__oturumlar.pasifDurum') }}
                </span>
                <span
                  v-if="oturum.suresiDoldu"
                  class="sm-rozet sm-rozet--uyari"
                >{{ t('sistem.sistem__oturumlar.suresiDoldu') }}</span>
              </td>
              <td class="sm-hucre-dar">
                <Button
                  v-if="oturum.aktif && oturum.jti"
                  :label="t('sistem.sistem__oturumlar.sonlandir')"
                  size="small"
                  severity="danger"
                  outlined
                  @click="sonlandirSor(oturum)"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <AppDialog
      v-model:visible="onayAcik"
      :header="t('sistem.sistem__oturumlar.sonlandirBaslik')"
      size="sm"
    >
      <p class="sm-alt-not">
        {{ t('sistem.sistem__oturumlar.sonlandirOnay') }}
      </p>
      <div
        v-if="secili"
        class="sm-bilgi-kutu"
      >
        {{ secili.kullaniciAd || secili.kullaniciId }} - {{ secili.ip || '-' }}
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="onayAcik = false"
        />
        <Button
          :label="t('sistem.sistem__oturumlar.sonlandir')"
          size="small"
          severity="danger"
          :loading="islemde"
          @click="sonlandir"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import { sistemAuditAPI, sistemGuvenlikAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { hataMesajiAl } from './sistemYardimci.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const segmentler = computed(() => [
  { id: 'aktif', label: t('sistem.sistem__oturumlar.aktif') },
  { id: 'gecmis', label: t('sistem.sistem__oturumlar.gecmis') },
  { id: 'tumu', label: t('sistem.sistem__oturumlar.sistem__oturumlar__tumu') }
])
const segment = ref('aktif')
const kullaniciId = ref('')
const kullanicilar = ref([])
const liste = ref([])
const yukleniyor = ref(false)
const onayAcik = ref(false)
const secili = ref(null)
const islemde = ref(false)

const kullaniciSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...kullanicilar.value.map((k) => ({
    value: k.id,
    label: k.displayName || k.username || String(k.id)
  }))
])

const yukle = async () => {
  yukleniyor.value = true
  try {
    const params = { limit: 200 }
    if (segment.value === 'aktif') params.aktif = true
    else if (segment.value === 'gecmis') params.aktif = false
    if (kullaniciId.value !== '' && kullaniciId.value != null) params.kullaniciId = kullaniciId.value
    const res = await sistemGuvenlikAPI.oturumlar(params)
    liste.value = Array.isArray(res.data) ? res.data : []
  } catch (err) {
    liste.value = []
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    yukleniyor.value = false
  }
}

const segmentSec = (id) => {
  segment.value = id
  yukle()
}

const sonlandirSor = (oturum) => {
  secili.value = oturum
  onayAcik.value = true
}

const sonlandir = async () => {
  if (!secili.value?.jti) return
  islemde.value = true
  try {
    await sistemGuvenlikAPI.oturumSonlandir(secili.value.jti)
    toastBildirim.basarili(t('sistem.sistem__oturumlar.sonlandirildi'))
    onayAcik.value = false
    await yukle()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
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

<style scoped>
.sm-secim {
  min-width: 200px;
}
</style>
