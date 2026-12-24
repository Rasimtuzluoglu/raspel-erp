<template>
  <div class="sm-icerik">
    <div class="sm-kart">
      <div>
        <h2 class="sm-kart-baslik">
          {{ t('sistem.sistem__yetki.sistem__yetki__baslik') }}
        </h2>
        <p class="sm-alt-not">
          {{ t('sistem.sistem__yetki.sistem__yetki__aciklama') }}
        </p>
      </div>

      <div class="sm-filtre-grid">
        <div class="sm-alan">
          <label for="yetki-mod">{{ t('sistem.sistem__yetki.mod') }}</label>
          <Select
            id="yetki-mod"
            v-model="mod"
            :options="modSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__yetki.mod')"
            @change="sonuc = null"
          />
        </div>
        <div
          v-if="mod === 'kullanici'"
          class="sm-alan"
        >
          <label for="yetki-kullanici">{{ t('sistem.sistem__yetki.sistem__yetki__kullanici') }}</label>
          <Select
            id="yetki-kullanici"
            v-model="kullaniciId"
            :options="kullaniciSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__yetki.sistem__yetki__kullanici')"
          />
        </div>
        <div
          v-else
          class="sm-alan"
        >
          <label for="yetki-rol">{{ t('sistem.sistem__yetki.sistem__yetki__rol') }}</label>
          <Select
            id="yetki-rol"
            v-model="rol"
            :options="roller"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__yetki.sistem__yetki__rol')"
          />
        </div>
      </div>

      <div class="sm-satir-grup">
        <Button
          :label="t('sistem.sistem__yetki.calistir')"
          icon="pi pi-eye"
          :loading="yukleniyor"
          @click="calistir"
        />
        <span class="sm-alt-not">{{ t('sistem.sistem__yetki.not') }}</span>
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
      v-else-if="sonuc"
      class="sm-kart"
      data-test="yetki-sonuc"
    >
      <h2 class="sm-kart-baslik">
        {{ t('sistem.sistem__yetki.sonuc') }}
      </h2>
      <div class="sm-kpi-grid">
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__yetki.sistem__yetki__rol') }}</span>
          <span class="sm-kpi-deger">{{ sonuc.rol || '-' }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__yetki.sistem__yetki__kullanici') }}</span>
          <span class="sm-kpi-deger">{{ sonuc.kullaniciAd || '-' }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__yetki.admin') }}</span>
          <span class="sm-kpi-deger">{{ sonuc.admin ? t('sistem.evet') : t('sistem.hayir') }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__yetki.yetkiSayisi') }}</span>
          <span class="sm-kpi-deger">{{ sonuc.yetkiSayisi ?? (sonuc.kodlar?.length || 0) }}</span>
        </div>
      </div>

      <div
        v-if="sonuc.not"
        class="sm-bilgi-kutu"
      >
        {{ sonuc.not }}
      </div>

      <div>
        <h3 class="sm-kart-baslik">
          {{ t('sistem.sistem__yetki.moduller') }}
        </h3>
        <div
          v-if="!modulListesi.length"
          class="sm-bos-yazi"
        >
          {{ t('sistem.sistem__yetki.yetkiYok') }}
        </div>
        <div
          v-for="modul in modulListesi"
          :key="modul.ad"
          class="sm-zaman-oge"
        >
          <div class="sm-zaman-ust">
            <strong>{{ modul.ad }}</strong>
            <span class="sm-rozet">{{ t('sistem.kayitSayisi', { n: modul.kodlar.length }) }}</span>
          </div>
          <div class="sm-chip-liste">
            <span
              v-for="kod in modul.kodlar"
              :key="kod"
              class="sm-rozet sm-rozet--bilgi"
            >{{ kod }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { sistemAuditAPI, sistemGuvenlikAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { hataMesajiAl } from './sistemYardimci.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const mod = ref('kullanici')
const kullaniciId = ref('')
const rol = ref('ADMIN')
const kullanicilar = ref([])
const yukleniyor = ref(false)
const sonuc = ref(null)

const modSecenekleri = computed(() => [
  { value: 'kullanici', label: t('sistem.sistem__yetki.modKullanici') },
  { value: 'rol', label: t('sistem.sistem__yetki.modRol') }
])

const roller = ['ADMIN', 'USER', 'MUHASEBE', 'DRIVER', 'SAHA']

const kullaniciSecenekleri = computed(() =>
  kullanicilar.value.map((k) => ({
    value: k.id,
    label: `${k.displayName || k.username || k.id} (${k.role || ''})`
  }))
)

const modulListesi = computed(() => {
  const moduller = sonuc.value?.moduller
  if (!moduller || typeof moduller !== 'object') return []
  return Object.entries(moduller).map(([ad, kodlar]) => ({
    ad,
    kodlar: Array.isArray(kodlar) ? kodlar : []
  }))
})

const calistir = async () => {
  if (mod.value === 'kullanici' && (kullaniciId.value === '' || kullaniciId.value == null)) {
    toastBildirim.uyari(t('sistem.sistem__yetki.secimGerekli'))
    return
  }
  yukleniyor.value = true
  try {
    const params = mod.value === 'kullanici' ? { kullaniciId: kullaniciId.value } : { rol: rol.value }
    const res = await sistemGuvenlikAPI.yetkiSimulasyonu(params)
    sonuc.value = res.data || null
  } catch (err) {
    sonuc.value = null
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    yukleniyor.value = false
  }
}

onMounted(async () => {
  try {
    const res = await sistemAuditAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res.data) ? res.data : []
    if (kullanicilar.value.length) kullaniciId.value = kullanicilar.value[0].id
  } catch {
    /* opsiyonel */
  }
})
</script>
