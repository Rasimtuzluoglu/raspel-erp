<template>
  <div class="sm-icerik">
    <div class="sm-kart">
      <div class="sm-filtre-aksiyonlar">
        <p class="sm-alt-not">
          {{ t('sistem.sistem__cihazlar.sistem__cihazlar__aciklama') }}
        </p>
        <div class="sm-satir-grup">
          <Select
            v-model="kullaniciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            class="sm-secim"
            :aria-label="t('sistem.sistem__cihazlar.sistem__cihazlar__kullanici')"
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
          class="pi pi-mobile"
          aria-hidden="true"
        />
        <span>{{ t('sistem.sistem__cihazlar.sistem__cihazlar__bos') }}</span>
      </div>
      <div
        v-else
        class="sm-tablo-sarici"
      >
        <table class="sm-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('sistem.sistem__cihazlar.sistem__cihazlar__tablo.sistem__cihazlar__tablo__cihaz') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__cihazlar.sistem__cihazlar__tablo.sistem__cihazlar__tablo__kullanici') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__cihazlar.sistem__cihazlar__tablo.tarayici') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__cihazlar.sistem__cihazlar__tablo.sonIp') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__cihazlar.sistem__cihazlar__tablo.sonGorulme') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__cihazlar.sistem__cihazlar__tablo.guvenilir') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__cihazlar.sistem__cihazlar__tablo.sistem__cihazlar__tablo__durum') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__cihazlar.sistem__cihazlar__tablo.sistem__cihazlar__tablo__islemler') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="cihaz in liste"
              :key="cihaz.id"
            >
              <td>
                <div>{{ cihaz.ad || cihaz.cihazKimlik || '-' }}</div>
                <span class="sm-meta-etiket">{{ cihaz.cihazKimlik || '' }}</span>
              </td>
              <td>{{ cihaz.kullaniciAd || cihaz.kullaniciId || '-' }}</td>
              <td>
                {{ [cihaz.tarayici, cihaz.isletimSistemi].filter(Boolean).join(' / ') || cihaz.platform || '-' }}
              </td>
              <td class="sm-hucre-dar">
                {{ cihaz.sonIp || '-' }}
              </td>
              <td class="sm-hucre-dar">
                {{ formatTarihSaat(cihaz.sonGorulme) }}
              </td>
              <td>
                <span
                  class="sm-rozet"
                  :class="cihaz.guvenilir ? 'sm-rozet--iyi' : 'sm-rozet--notr'"
                >
                  {{ cihaz.guvenilir ? t('sistem.sistem__cihazlar.guvenilirEvet') : t('sistem.sistem__cihazlar.guvenilirHayir') }}
                </span>
              </td>
              <td>
                <span
                  class="sm-rozet"
                  :class="cihaz.durum === 'ENGELLENDI' ? 'sm-rozet--kotu' : 'sm-rozet--iyi'"
                >
                  {{ cihaz.durum === 'ENGELLENDI' ? t('sistem.sistem__cihazlar.engelli') : t('sistem.sistem__cihazlar.sistem__cihazlar__aktif') }}
                </span>
                <span
                  v-if="cihaz.engellemeNedeni"
                  class="sm-meta-etiket"
                >{{ cihaz.engellemeNedeni }}</span>
              </td>
              <td class="sm-hucre-dar">
                <div class="sm-satir-grup">
                  <Button
                    v-if="cihaz.durum !== 'ENGELLENDI'"
                    :label="cihaz.guvenilir ? t('sistem.sistem__cihazlar.guvenilirKaldir') : t('sistem.sistem__cihazlar.guvenilirYap')"
                    size="small"
                    text
                    @click="guvenilirDegistir(cihaz)"
                  />
                  <Button
                    v-if="cihaz.durum === 'ENGELLENDI'"
                    :label="t('sistem.sistem__cihazlar.engeliKaldir')"
                    size="small"
                    severity="success"
                    outlined
                    @click="engelKaldirSor(cihaz)"
                  />
                  <Button
                    v-else
                    :label="t('sistem.sistem__cihazlar.engelle')"
                    size="small"
                    severity="danger"
                    outlined
                    @click="engelleSor(cihaz)"
                  />
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <AppDialog
      v-model:visible="engelleAcik"
      :header="t('sistem.sistem__cihazlar.engelleBaslik')"
      size="sm"
    >
      <p class="sm-alt-not">
        {{ t('sistem.sistem__cihazlar.engelleOnay') }}
      </p>
      <div class="sm-alan">
        <label for="cihaz-neden">{{ t('sistem.sistem__cihazlar.engelleNeden') }}</label>
        <Textarea
          id="cihaz-neden"
          v-model="engelleNeden"
          rows="3"
          auto-resize
          :aria-label="t('sistem.sistem__cihazlar.engelleNeden')"
        />
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="engelleAcik = false"
        />
        <Button
          :label="t('sistem.sistem__cihazlar.engelle')"
          size="small"
          severity="danger"
          :loading="islemde"
          @click="engelle"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="engelKaldirAcik"
      :header="t('sistem.sistem__cihazlar.engeliKaldirBaslik')"
      size="sm"
    >
      <p class="sm-alt-not">
        {{ t('sistem.sistem__cihazlar.engeliKaldirOnay') }}
      </p>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="engelKaldirAcik = false"
        />
        <Button
          :label="t('sistem.sistem__cihazlar.engeliKaldir')"
          size="small"
          severity="success"
          :loading="islemde"
          @click="engelKaldir"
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

const kullaniciId = ref('')
const kullanicilar = ref([])
const liste = ref([])
const yukleniyor = ref(false)
const engelleAcik = ref(false)
const engelleNeden = ref('')
const engelKaldirAcik = ref(false)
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
    const params = {}
    if (kullaniciId.value !== '' && kullaniciId.value != null) params.kullaniciId = kullaniciId.value
    const res = await sistemGuvenlikAPI.cihazlar(params)
    liste.value = Array.isArray(res.data) ? res.data : []
  } catch (err) {
    liste.value = []
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    yukleniyor.value = false
  }
}

const guvenilirDegistir = async (cihaz) => {
  try {
    await sistemGuvenlikAPI.cihazGuncelle(cihaz.id, { guvenilir: !cihaz.guvenilir })
    toastBildirim.basarili(t('sistem.sistem__cihazlar.guncellendi'))
    await yukle()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  }
}

const engelleSor = (cihaz) => {
  secili.value = cihaz
  engelleNeden.value = ''
  engelleAcik.value = true
}

const engelle = async () => {
  if (!secili.value) return
  islemde.value = true
  try {
    await sistemGuvenlikAPI.cihazGuncelle(secili.value.id, {
      durum: 'ENGELLENDI',
      neden: engelleNeden.value || undefined
    })
    toastBildirim.basarili(t('sistem.sistem__cihazlar.engellenenCihaz'))
    engelleAcik.value = false
    await yukle()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const engelKaldirSor = (cihaz) => {
  secili.value = cihaz
  engelKaldirAcik.value = true
}

const engelKaldir = async () => {
  if (!secili.value) return
  islemde.value = true
  try {
    await sistemGuvenlikAPI.cihazGuncelle(secili.value.id, { durum: 'AKTIF' })
    toastBildirim.basarili(t('sistem.sistem__cihazlar.engelKaldirildi'))
    engelKaldirAcik.value = false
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
