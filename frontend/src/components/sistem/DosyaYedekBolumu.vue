<template>
  <section
    class="sm-kart"
    data-test="dosya-yedek"
    :aria-labelledby="baslikId"
  >
    <div class="sm-filtre-aksiyonlar">
      <div>
        <h2
          :id="baslikId"
          class="sm-kart-baslik"
        >
          {{ t('sistem.sistem__yedekleme.bulut.bulutBaslik') }}
        </h2>
        <p class="sm-alt-not">
          {{ t('sistem.sistem__yedekleme.bulut.bulutAciklama') }}
        </p>
      </div>
      <div class="sm-satir-grup">
        <span
          v-if="durum && !yetkisiz"
          class="sm-rozet"
          :class="durumRozetSinifi"
          data-test="dosya-yedek-rozet"
        >
          <i
            v-if="calisiyorMu"
            class="pi pi-spin pi-spinner"
            aria-hidden="true"
          />
          {{ durumEtiketi }}
        </span>
        <Button
          icon="pi pi-refresh"
          size="small"
          text
          :aria-label="t('sistem.yenile')"
          :title="t('sistem.yenile')"
          :loading="yukleniyor"
          :disabled="yetkisiz"
          data-test="dosya-yedek-yenile"
          @click="yukle()"
        />
      </div>
    </div>

    <div
      v-if="yetkisiz"
      class="sm-tehlike-kutu"
      role="alert"
      data-test="dosya-yedek-yetkisiz"
    >
      <i
        class="pi pi-lock"
        aria-hidden="true"
      />
      {{ t('sistem.sistem__yedekleme.bulut.bulutYetkisiz') }}
    </div>

    <div
      v-else-if="yukleniyor && !durum"
      class="sm-yukleniyor"
    >
      <i
        class="pi pi-spin pi-spinner"
        aria-hidden="true"
      />
      {{ t('sistem.yukleniyor') }}
    </div>

    <template v-else-if="durum">
      <div
        v-if="rcloneUyarisi"
        class="sm-uyarili-kutu dy-uyari"
        role="status"
        data-test="dosya-yedek-rclone-uyari"
      >
        <strong>{{ t('sistem.sistem__yedekleme.bulut.rcloneUyariBaslik') }}</strong>
        <p v-if="durum.rcloneHata">
          {{ t('sistem.sistem__yedekleme.bulut.rcloneHata', { hata: durum.rcloneHata }) }}
        </p>
        <p>{{ t('sistem.sistem__yedekleme.bulut.rcloneKurulum') }}</p>
        <code class="dy-komut">docker compose exec backend rclone config</code>
        <p>{{ t('sistem.sistem__yedekleme.bulut.rcloneKimlikNotu') }}</p>
      </div>

      <div class="sm-detay-grid">
        <div class="sm-meta-alan">
          <span class="sm-meta-etiket">{{ t('sistem.sistem__yedekleme.bulut.sonBasari') }}</span>
          <span
            class="sm-meta-deger"
            data-test="dosya-yedek-son-basari"
          >{{ formatTarihSaat(durum.sonBasari) }}</span>
        </div>
        <div class="sm-meta-alan">
          <span class="sm-meta-etiket">{{ t('sistem.sistem__yedekleme.bulut.sonCalisma') }}</span>
          <span class="sm-meta-deger">{{ formatTarihSaat(durum.sonBitis || durum.sonBaslama) }}</span>
        </div>
        <div class="sm-meta-alan">
          <span class="sm-meta-etiket">{{ t('sistem.sistem__yedekleme.bulut.nesneSayisi') }}</span>
          <span
            class="sm-meta-deger"
            data-test="dosya-yedek-nesne-sayisi"
          >{{ durum.sonNesneSayisi ?? 0 }}</span>
        </div>
        <div class="sm-meta-alan">
          <span class="sm-meta-etiket">{{ t('sistem.sistem__yedekleme.bulut.bulutBoyut') }}</span>
          <span
            class="sm-meta-deger"
            data-test="dosya-yedek-boyut"
          >{{ boyutFormatla(durum.sonBoyut) }}</span>
        </div>
      </div>

      <div>
        <p
          class="sm-alt-not"
          data-test="dosya-yedek-plan"
        >
          {{ planMetni }}
        </p>
        <p
          v-if="durum.surumSaklamaGun != null"
          class="sm-alt-not"
        >
          {{ t('sistem.sistem__yedekleme.bulut.surumSaklama', { gun: durum.surumSaklamaGun }) }}
        </p>
      </div>

      <div
        v-if="durum.sonHata"
        class="sm-tehlike-kutu"
        role="alert"
        data-test="dosya-yedek-son-hata"
      >
        <strong>{{ t('sistem.sistem__yedekleme.bulut.sonHata') }}:</strong> {{ durum.sonHata }}
      </div>

      <p
        v-if="durum.rcloneSurum"
        class="sm-meta-etiket dy-rclone-surum"
        data-test="dosya-yedek-rclone-surum"
      >
        {{ t('sistem.sistem__yedekleme.bulut.rcloneSurum', { surum: durum.rcloneSurum }) }}
      </p>

      <form
        class="dy-form"
        novalidate
        @submit.prevent="kaydet"
      >
        <div class="sm-form-grid">
          <label
            class="dy-onay sm-alan-genis"
            for="dy-aktif"
          >
            <ToggleSwitch
              v-model="form.aktif"
              input-id="dy-aktif"
              :aria-label="t('sistem.sistem__yedekleme.bulut.otomatikBaslik')"
              data-test="dosya-yedek-aktif"
            />
            <span class="dy-onay-metin">
              <strong>{{ t('sistem.sistem__yedekleme.bulut.otomatikBaslik') }}</strong>
              <small class="sm-alt-not">{{ t('sistem.sistem__yedekleme.bulut.otomatikAciklama') }}</small>
            </span>
          </label>

          <div class="sm-alan">
            <label for="dy-remote">{{ t('sistem.sistem__yedekleme.bulut.remote') }}</label>
            <Select
              v-model="form.remote"
              :options="remoteSecenekleri"
              option-label="label"
              option-value="value"
              editable
              input-id="dy-remote"
              :placeholder="t('sistem.sistem__yedekleme.bulut.remotePlaceholder')"
              :aria-label="t('sistem.sistem__yedekleme.bulut.remote')"
              data-test="dosya-yedek-remote"
            />
            <small class="sm-alt-not">{{ t('sistem.sistem__yedekleme.bulut.remoteIpucu') }}</small>
          </div>

          <div class="sm-alan">
            <label for="dy-klasor">{{ t('sistem.sistem__yedekleme.bulut.hedefKlasor') }}</label>
            <InputText
              id="dy-klasor"
              v-model="form.hedefKlasor"
              :placeholder="DEFAULT_KLASOR"
              :aria-label="t('sistem.sistem__yedekleme.bulut.hedefKlasor')"
              data-test="dosya-yedek-klasor"
            />
            <small class="sm-alt-not">{{ t('sistem.sistem__yedekleme.bulut.hedefKlasorIpucu') }}</small>
          </div>

          <div class="sm-alan">
            <label for="dy-saat">{{ t('sistem.sistem__yedekleme.bulut.gunlukSaat') }}</label>
            <InputText
              id="dy-saat"
              v-model="form.gunlukSaat"
              placeholder="03:10"
              maxlength="5"
              inputmode="numeric"
              :aria-label="t('sistem.sistem__yedekleme.bulut.gunlukSaat')"
              data-test="dosya-yedek-saat"
            />
            <small class="sm-alt-not">{{ t('sistem.sistem__yedekleme.bulut.gunlukSaatIpucu') }}</small>
          </div>
        </div>

        <p
          v-if="kaydedilmemisDegisiklik"
          class="sm-alt-not dy-kaydedilmedi"
          data-test="dosya-yedek-kaydedilmedi"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          {{ t('sistem.sistem__yedekleme.bulut.kaydedilmemis') }}
        </p>

        <div class="sm-satir-grup">
          <Button
            type="submit"
            :label="t('sistem.sistem__yedekleme.bulut.bulutKaydet')"
            icon="pi pi-save"
            size="small"
            :loading="kaydediliyor"
            data-test="dosya-yedek-kaydet"
          />
          <Button
            :label="t('sistem.sistem__yedekleme.bulut.baglantiTest')"
            icon="pi pi-link"
            size="small"
            outlined
            :loading="testEdiliyor"
            data-test="dosya-yedek-test"
            @click="baglantiTest"
          />
          <Button
            :label="t('sistem.sistem__yedekleme.bulut.simdiYedekle')"
            icon="pi pi-cloud-upload"
            size="small"
            outlined
            :loading="calistiriliyor"
            :disabled="calisiyorMu"
            data-test="dosya-yedek-calistir"
            @click="simdiYedekle"
          />
        </div>
      </form>
    </template>
  </section>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { dosyaYedekAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { boyutFormatla, hataMesajiAl } from './sistemYardimci.js'

const DEFAULT_KLASOR = 'RasPel/Yedek'
const DEFAULT_SAAT = '03:10'
const POLL_MS = 5000
const SAAT_DESENI = /^([01]\d|2[0-3]):[0-5]\d$/
const baslikId = 'dosya-yedek-baslik'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const yukleniyor = ref(false)
const yetkisiz = ref(false)
const durum = ref(null)
const formDolduruldu = ref(false)
const kaydediliyor = ref(false)
const testEdiliyor = ref(false)
const calistiriliyor = ref(false)

const form = reactive({
  aktif: false,
  remote: '',
  hedefKlasor: DEFAULT_KLASOR,
  gunlukSaat: DEFAULT_SAAT
})

const remotes = computed(() => (Array.isArray(durum.value?.remotes) ? durum.value.remotes : []))
const remoteSecenekleri = computed(() => remotes.value.map((r) => ({ label: r, value: r })))

const calisiyorMu = computed(
  () => !!durum.value && (durum.value.calisiyor === true || durum.value.sonDurum === 'CALISIYOR')
)

const rcloneUyarisi = computed(() => {
  if (!durum.value) return false
  return Boolean(durum.value.rcloneHata) || remotes.value.length === 0
})

const durumEtiketi = computed(() => {
  const kod = durum.value?.sonDurum || 'HIC'
  if (kod === 'CALISIYOR') return t('sistem.sistem__yedekleme.bulut.durumCalisiyor')
  if (kod === 'BASARILI') return t('sistem.sistem__yedekleme.bulut.durumBasarili')
  if (kod === 'BASARISIZ') return t('sistem.sistem__yedekleme.bulut.durumBasarisiz')
  if (kod === 'HIC') return t('sistem.sistem__yedekleme.bulut.durumHic')
  return kod
})

const durumRozetSinifi = computed(() => {
  const kod = durum.value?.sonDurum
  if (kod === 'CALISIYOR') return 'sm-rozet--bilgi'
  if (kod === 'BASARILI') return 'sm-rozet--iyi'
  if (kod === 'BASARISIZ') return 'sm-rozet--kotu'
  return ''
})

const planMetni = computed(() => {
  const d = durum.value || {}
  if (!d.aktif) return t('sistem.sistem__yedekleme.bulut.planKapali')
  const saat = d.gunlukSaat || form.gunlukSaat
  if (d.sonOtomatikTarih) {
    return t('sistem.sistem__yedekleme.bulut.planAktifSon', { saat, tarih: d.sonOtomatikTarih })
  }
  return t('sistem.sistem__yedekleme.bulut.planAktif', { saat })
})

const kaydedilmemisDegisiklik = computed(() => {
  if (!durum.value) return false
  const d = durum.value
  return (
    !!form.aktif !== !!d.aktif ||
    String(form.remote || '').trim() !== String(d.remote || '').trim() ||
    String(form.hedefKlasor || '').trim() !== String(d.hedefKlasor || '').trim() ||
    String(form.gunlukSaat || '').trim() !== String(d.gunlukSaat || '').trim()
  )
})

const formuDoldur = (veri) => {
  if (!veri) return
  form.aktif = !!veri.aktif
  form.remote = veri.remote || ''
  form.hedefKlasor = veri.hedefKlasor || DEFAULT_KLASOR
  form.gunlukSaat = veri.gunlukSaat || DEFAULT_SAAT
  formDolduruldu.value = true
}

const yetkisizKontrol = (err) => {
  if (err?.response?.status === 403 || err?.response?.status === 401) {
    yetkisiz.value = true
    pollDurdur()
    return true
  }
  return false
}

let pollTimer = null
let pollCalisiyor = false

function pollDurdur() {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

function pollAyarla() {
  if (!calisiyorMu.value) {
    pollDurdur()
    return
  }
  if (pollTimer) return
  pollTimer = setInterval(async () => {
    if (pollCalisiyor) return
    if (!calisiyorMu.value) {
      pollDurdur()
      return
    }
    pollCalisiyor = true
    try {
      await yukle(true)
    } finally {
      pollCalisiyor = false
    }
  }, POLL_MS)
}

const durumGuncelle = (veri, { bildir = false } = {}) => {
  const onceki = durum.value?.sonDurum
  durum.value = veri || null
  if (!bildir) return
  const yeni = veri?.sonDurum
  if (onceki === 'CALISIYOR' && yeni === 'BASARILI') {
    toastBildirim.basarili(t('sistem.sistem__yedekleme.bulut.calismaTamam'))
  } else if (onceki === 'CALISIYOR' && yeni === 'BASARISIZ') {
    toastBildirim.hata(veri?.sonHata || t('sistem.sistem__yedekleme.bulut.calismaBasarisiz'))
  }
}

const yukle = async (sessiz = false) => {
  if (!sessiz) yukleniyor.value = true
  try {
    const res = await dosyaYedekAPI.durum()
    const veri = res?.data && typeof res.data === 'object' ? res.data : {}
    durumGuncelle(veri, { bildir: sessiz })
    if (!formDolduruldu.value) formuDoldur(veri)
    pollAyarla()
  } catch (err) {
    if (!yetkisizKontrol(err) && !sessiz) {
      toastBildirim.hata(hataMesajiAl(err, t('sistem.sistem__yedekleme.bulut.yuklenemedi')))
    }
  } finally {
    if (!sessiz) yukleniyor.value = false
  }
}

const kaydet = async () => {
  if (yetkisiz.value) return
  const remote = String(form.remote || '').trim()
  const hedefKlasor = String(form.hedefKlasor || '').trim() || DEFAULT_KLASOR
  const gunlukSaat = String(form.gunlukSaat || '').trim()
  if (form.aktif && !remote) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.bulut.remoteZorunlu'))
    return
  }
  if (!SAAT_DESENI.test(gunlukSaat)) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.bulut.saatGecersiz'))
    return
  }
  kaydediliyor.value = true
  try {
    const res = await dosyaYedekAPI.kaydet({
      aktif: !!form.aktif,
      remote,
      hedefKlasor,
      gunlukSaat
    })
    if (res?.data && typeof res.data === 'object') {
      durumGuncelle(res.data)
      formuDoldur(res.data)
    }
    toastBildirim.basarili(t('sistem.sistem__yedekleme.bulut.bulutKaydedildi'))
    pollAyarla()
  } catch (err) {
    if (!yetkisizKontrol(err)) {
      toastBildirim.hata(hataMesajiAl(err, t('sistem.sistem__yedekleme.bulut.kaydedilemedi')))
    }
  } finally {
    kaydediliyor.value = false
  }
}

const baglantiTest = async () => {
  if (yetkisiz.value) return
  const remote = String(form.remote || '').trim()
  const hedefKlasor = String(form.hedefKlasor || '').trim() || DEFAULT_KLASOR
  if (!remote) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.bulut.remoteZorunlu'))
    return
  }
  testEdiliyor.value = true
  try {
    const res = await dosyaYedekAPI.testEt({ remote, hedefKlasor })
    const veri = res?.data || {}
    if (veri.basarili === false) {
      toastBildirim.hata(veri.mesaj || t('sistem.sistem__yedekleme.bulut.testBasarisiz'))
    } else {
      toastBildirim.basarili(veri.mesaj || t('sistem.sistem__yedekleme.bulut.testBasarili'))
    }
  } catch (err) {
    if (!yetkisizKontrol(err)) {
      toastBildirim.hata(hataMesajiAl(err, t('sistem.sistem__yedekleme.bulut.testBasarisiz')))
    }
  } finally {
    testEdiliyor.value = false
  }
}

const simdiYedekle = async () => {
  if (yetkisiz.value || !durum.value) return
  if (kaydedilmemisDegisiklik.value) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.bulut.onceKaydet'))
    return
  }
  if (!String(durum.value.remote || '').trim()) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.bulut.remoteZorunlu'))
    return
  }
  calistiriliyor.value = true
  try {
    const res = await dosyaYedekAPI.calistir()
    const veri = res?.data || {}
    if (veri.baslatildi === false) {
      toastBildirim.uyari(veri.mesaj || t('sistem.sistem__yedekleme.bulut.calismaZatenSuruyor'))
      return
    }
    toastBildirim.bilgi(veri.mesaj || t('sistem.sistem__yedekleme.bulut.calismaBaslatildi'))
    durum.value = { ...durum.value, calisiyor: true, sonDurum: 'CALISIYOR' }
    pollAyarla()
    await yukle(true)
  } catch (err) {
    if (!yetkisizKontrol(err)) {
      toastBildirim.hata(hataMesajiAl(err, t('sistem.sistem__yedekleme.bulut.calismaBaslatilamadi')))
    }
  } finally {
    calistiriliyor.value = false
  }
}

onMounted(() => {
  yukle()
})

onUnmounted(() => {
  pollDurdur()
})
</script>

<style scoped>
.dy-uyari {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: var(--space-2);
}

.dy-uyari p {
  margin: 0;
  line-height: 1.5;
}

.dy-komut {
  display: inline-block;
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-primary);
  color: var(--text-primary);
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: var(--font-sm);
  overflow-wrap: anywhere;
}

.dy-rclone-surum {
  margin: 0;
}

.dy-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}

.dy-onay {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  min-height: var(--dokunma-hedef);
  cursor: pointer;
}

.dy-onay-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  color: var(--text-primary);
}

.dy-onay-metin strong {
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
}

.dy-kaydedilmedi {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  color: var(--warning-on-soft);
}
</style>
