<template>
  <div
    class="cd-sayfa"
    data-test="canli-destek"
  >
    <div class="cd-pencere">
      <header class="cd-baslik-alani">
        <div class="cd-marka">
          <i
            class="pi pi-comments"
            aria-hidden="true"
          />
          <span>{{ t('canliDestek.marka') }}</span>
        </div>
        <h1 class="cd-baslik">
          {{ t('canliDestek.baslik') }}
        </h1>
        <p class="cd-alt">
          {{ t('canliDestek.altBaslik') }}
        </p>
      </header>

      <!-- Widget anahtari yok -->
      <div
        v-if="!widgetKey"
        class="cd-durum"
        role="alert"
        data-test="cd-anahtar-yok"
      >
        <i
          class="pi pi-exclamation-triangle cd-durum-ikon cd-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h2 class="cd-durum-baslik">
          {{ t('canliDestek.anahtarYokBaslik') }}
        </h2>
        <p class="cd-durum-metin">
          {{ t('canliDestek.anahtarYokMesaj') }}
        </p>
      </div>

      <!-- Baslangic formu -->
      <form
        v-else-if="durum === 'form'"
        class="cd-form"
        novalidate
        data-test="cd-form"
        @submit.prevent="sohbetiBaslat"
      >
        <FormField
          :label="t('canliDestek.ad')"
          :required="true"
          :error="formHata.ad"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="form.ad"
              class="w-full"
              autocomplete="name"
              :placeholder="t('canliDestek.adPlaceholder')"
              :invalid="hatali"
              :aria-invalid="hatali ? 'true' : undefined"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="cd-ad"
            />
          </template>
        </FormField>

        <FormField
          :label="t('canliDestek.eposta')"
          :required="true"
          :error="formHata.eposta"
        >
          <template #default="{ id, hataId, hatali }">
            <InputText
              :id="id"
              v-model="form.eposta"
              type="email"
              class="w-full"
              autocomplete="email"
              :placeholder="t('canliDestek.epostaPlaceholder')"
              :invalid="hatali"
              :aria-invalid="hatali ? 'true' : undefined"
              :aria-describedby="hatali ? hataId : undefined"
              data-test="cd-eposta"
            />
          </template>
        </FormField>

        <div class="cd-kvkk">
          <input
            id="cd-kvkk-onay"
            v-model="form.kvkkOnay"
            type="checkbox"
            class="cd-kvkk-kutu"
            :aria-invalid="formHata.kvkk ? 'true' : undefined"
            :aria-describedby="formHata.kvkk ? 'cd-kvkk-hata' : undefined"
            data-test="cd-kvkk"
          >
          <label
            class="cd-kvkk-etiket"
            for="cd-kvkk-onay"
          >
            {{ t('canliDestek.kvkkOnay') }}
          </label>
        </div>
        <p
          v-if="formHata.kvkk"
          id="cd-kvkk-hata"
          class="cd-hata"
          role="alert"
          data-test="cd-kvkk-hata"
        >
          {{ formHata.kvkk }}
        </p>

        <p
          v-if="formGenelHata"
          class="cd-hata"
          role="alert"
          data-test="cd-form-hata"
        >
          {{ formGenelHata }}
        </p>

        <Button
          type="submit"
          :label="t('canliDestek.baslat')"
          icon="pi pi-comments"
          :loading="baslatiliyor"
          class="w-full"
          data-test="cd-baslat"
        />
      </form>

      <!-- Yukleniyor -->
      <div
        v-else-if="durum === 'yukleniyor'"
        class="cd-durum"
        role="status"
        aria-live="polite"
        data-test="cd-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner cd-durum-ikon"
          aria-hidden="true"
        />
        <p class="cd-durum-metin">
          {{ t('canliDestek.yukleniyor') }}
        </p>
      </div>

      <!-- Gecersiz oturum -->
      <div
        v-else-if="durum === 'gecersiz'"
        class="cd-durum"
        role="alert"
        data-test="cd-gecersiz"
      >
        <i
          class="pi pi-exclamation-triangle cd-durum-ikon cd-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h2 class="cd-durum-baslik">
          {{ t('canliDestek.gecersizBaslik') }}
        </h2>
        <p class="cd-durum-metin">
          {{ t('canliDestek.gecersizMesaj') }}
        </p>
        <Button
          :label="t('canliDestek.yeniSohbet')"
          icon="pi pi-refresh"
          outlined
          data-test="cd-yeni-sohbet"
          @click="yeniSohbet"
        />
      </div>

      <!-- Yukleme hatasi -->
      <div
        v-else-if="durum === 'hata'"
        class="cd-durum"
        role="alert"
        data-test="cd-hata"
      >
        <i
          class="pi pi-exclamation-triangle cd-durum-ikon cd-durum-ikon--uyari"
          aria-hidden="true"
        />
        <p class="cd-durum-metin">
          {{ yuklemeHata || t('canliDestek.yuklemeHata') }}
        </p>
        <Button
          :label="t('canliDestek.tekrarDene')"
          icon="pi pi-refresh"
          outlined
          data-test="cd-tekrar-dene"
          @click="tekrarDene"
        />
      </div>

      <!-- Sohbet -->
      <template v-else>
        <div
          class="cd-durum-serit"
          :class="{ 'cd-durum-serit--kapali': kapali }"
          role="status"
          data-test="cd-durum-serit"
        >
          <i
            :class="kapali ? 'pi pi-lock' : 'pi pi-circle-fill'"
            aria-hidden="true"
          />
          <span>{{ kapali ? t('canliDestek.kapatildi') : t('canliDestek.bagli') }}</span>
        </div>

        <div
          class="cd-mesajlar"
          role="log"
          aria-live="polite"
          data-test="cd-mesajlar"
        >
          <p
            v-if="!mesajlar.length"
            class="cd-bos"
            data-test="cd-mesaj-yok"
          >
            {{ t('canliDestek.mesajYok') }}
          </p>
          <div
            v-for="mesaj in mesajlar"
            :key="mesaj.id"
            class="cd-mesaj"
            :class="`cd-mesaj--${(mesaj.gonderen || 'sistem').toLowerCase()}`"
          >
            <div class="cd-mesaj-ust">
              <span class="cd-mesaj-ad">{{ mesaj.gonderenAd || gonderenEtiketi(mesaj.gonderen) }}</span>
              <time class="cd-mesaj-saat">{{ formatTarihSaat(mesaj.olusturmaTarihi) }}</time>
            </div>
            <p class="cd-mesaj-icerik">
              {{ mesaj.icerik }}
            </p>
          </div>
        </div>

        <form
          v-if="!kapali"
          class="cd-gonder"
          novalidate
          data-test="cd-gonder-form"
          @submit.prevent="mesajGonder"
        >
          <label
            class="cd-gizli"
            for="cd-mesaj-alani"
          >{{ t('canliDestek.mesajPlaceholder') }}</label>
          <InputText
            id="cd-mesaj-alani"
            v-model="yeniMesaj"
            class="w-full"
            :placeholder="t('canliDestek.mesajPlaceholder')"
            :disabled="gonderiliyor"
            autocomplete="off"
            data-test="cd-mesaj"
          />
          <Button
            type="submit"
            icon="pi pi-send"
            :aria-label="t('canliDestek.gonder')"
            :loading="gonderiliyor"
            :disabled="!yeniMesaj.trim()"
            data-test="cd-gonder"
          />
        </form>
        <p
          v-else
          class="cd-kapali"
          role="status"
          data-test="cd-kapali"
        >
          <i
            class="pi pi-lock"
            aria-hidden="true"
          />
          {{ t('canliDestek.kapatildiAlt') }}
        </p>

        <p
          v-if="mesajHata"
          class="cd-hata"
          role="alert"
          data-test="cd-mesaj-hata"
        >
          {{ mesajHata }}
        </p>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import FormField from '../components/FormField.vue'
import { canliDestekAPI } from '../api/index.js'
import { formatTarihSaat } from '../utils/format.js'

const { t } = useI18n()
const route = useRoute()

const widgetKey = computed(() => {
  const ham = route?.query?.key
  const deger = Array.isArray(ham) ? ham[0] : ham
  return String(deger || '').trim()
})

const POLL_MS = 4000
const OTURUM_ANAHTARI = 'raspel_canli_destek_token'

const durum = ref('form')
const token = ref('')
const oturumDurumu = ref('AKTIF')
const mesajlar = ref([])
const yuklemeHata = ref('')
const mesajHata = ref('')
const baslatiliyor = ref(false)
const gonderiliyor = ref(false)
const yeniMesaj = ref('')
const form = reactive({ ad: '', eposta: '', kvkkOnay: false })
const formHata = reactive({ ad: '', eposta: '', kvkk: '' })
const formGenelHata = ref('')
let zamanlayici = null

const kapali = computed(() => oturumDurumu.value === 'KAPALI')

const gonderenEtiketi = (gonderen) =>
  ({
    ZIYARETCI: t('canliDestek.gonderenZIYARETCI'),
    AJAN: t('canliDestek.gonderenAJAN'),
    SISTEM: t('canliDestek.gonderenSISTEM')
  })[gonderen] || gonderen || '-'

const hataMetni = (e, varsayilan) => e?.response?.data?.message || varsayilan
const gecersizMi = (e) => [400, 404].includes(e?.response?.status)

const tokenKaydet = (deger) => {
  try {
    if (deger) sessionStorage.setItem(OTURUM_ANAHTARI, deger)
    else sessionStorage.removeItem(OTURUM_ANAHTARI)
  } catch {
    /* storage yoksa oturum yalnizca bellekte kalir */
  }
}

const tokenOku = () => {
  try {
    return sessionStorage.getItem(OTURUM_ANAHTARI) || ''
  } catch {
    return ''
  }
}

const zamanlayiciDurdur = () => {
  if (zamanlayici) {
    clearInterval(zamanlayici)
    zamanlayici = null
  }
}

const zamanlayiciBaslat = () => {
  zamanlayiciDurdur()
  zamanlayici = setInterval(() => {
    if (!token.value || kapali.value) return
    if (typeof document !== 'undefined' && document.visibilityState === 'hidden') return
    sohbetiYukle(true)
  }, POLL_MS)
}

const veriUygula = (veri) => {
  if (!veri) return
  if (veri.durum) oturumDurumu.value = veri.durum
  if (Array.isArray(veri.mesajlar)) mesajlar.value = veri.mesajlar
}

const sohbetiYukle = async (sessiz = false) => {
  if (!token.value) return
  if (!sessiz) {
    durum.value = 'yukleniyor'
    yuklemeHata.value = ''
  }
  try {
    const res = await canliDestekAPI.oturumDurum(token.value)
    veriUygula(res?.data)
    durum.value = 'sohbet'
    mesajHata.value = ''
    if (kapali.value) zamanlayiciDurdur()
  } catch (e) {
    if (gecersizMi(e)) {
      tokenKaydet('')
      token.value = ''
      zamanlayiciDurdur()
      durum.value = 'gecersiz'
    } else if (!sessiz) {
      yuklemeHata.value = hataMetni(e, t('canliDestek.yuklemeHata'))
      durum.value = 'hata'
    }
  }
}

const tekrarDene = async () => {
  await sohbetiYukle()
  if (durum.value === 'sohbet' && !kapali.value) zamanlayiciBaslat()
}

const sohbetiBaslat = async () => {
  if (baslatiliyor.value) return
  formHata.ad = form.ad.trim() ? '' : t('canliDestek.zorunluAlan')
  const eposta = form.eposta.trim()
  formHata.eposta = !eposta
    ? t('canliDestek.zorunluAlan')
    : /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(eposta)
      ? ''
      : t('canliDestek.epostaGecersiz')
  formHata.kvkk = form.kvkkOnay ? '' : t('canliDestek.kvkkZorunlu')
  formGenelHata.value = ''
  if (formHata.ad || formHata.eposta || formHata.kvkk) return

  baslatiliyor.value = true
  try {
    const res = await canliDestekAPI.oturumBaslat({
      widgetKey: widgetKey.value,
      ad: form.ad.trim(),
      eposta,
      kvkkOnay: true
    })
    const veri = res?.data || {}
    if (!veri.token) {
      formGenelHata.value = t('canliDestek.formHata')
      return
    }
    token.value = veri.token
    tokenKaydet(veri.token)
    if (veri.durum) oturumDurumu.value = veri.durum
    durum.value = 'yukleniyor'
    await sohbetiYukle()
    if (durum.value === 'sohbet' && !kapali.value) zamanlayiciBaslat()
  } catch (e) {
    if (gecersizMi(e)) {
      formGenelHata.value = t('canliDestek.anahtarGecersiz')
    } else {
      formGenelHata.value = hataMetni(e, t('canliDestek.formHata'))
    }
  } finally {
    baslatiliyor.value = false
  }
}

const mesajGonder = async () => {
  if (gonderiliyor.value || kapali.value) return
  const icerik = yeniMesaj.value.trim()
  if (!icerik || !token.value) return
  mesajHata.value = ''
  gonderiliyor.value = true
  try {
    const res = await canliDestekAPI.publicMesajGonder(token.value, icerik)
    veriUygula(res?.data)
    yeniMesaj.value = ''
    if (kapali.value) zamanlayiciDurdur()
  } catch (e) {
    if (gecersizMi(e)) {
      tokenKaydet('')
      token.value = ''
      zamanlayiciDurdur()
      durum.value = 'gecersiz'
    } else {
      mesajHata.value = hataMetni(e, t('canliDestek.gonderilemedi'))
    }
  } finally {
    gonderiliyor.value = false
  }
}

const yeniSohbet = () => {
  tokenKaydet('')
  token.value = ''
  oturumDurumu.value = 'AKTIF'
  mesajlar.value = []
  yeniMesaj.value = ''
  mesajHata.value = ''
  yuklemeHata.value = ''
  formHata.ad = ''
  formHata.eposta = ''
  formHata.kvkk = ''
  formGenelHata.value = ''
  zamanlayiciDurdur()
  durum.value = 'form'
}

onMounted(async () => {
  if (!widgetKey.value) return
  const kayitli = tokenOku()
  if (kayitli) {
    token.value = kayitli
    await sohbetiYukle()
    if (durum.value === 'sohbet' && !kapali.value) zamanlayiciBaslat()
  }
})

onUnmounted(zamanlayiciDurdur)
</script>

<style scoped>
.cd-sayfa {
  min-height: 100vh;
  display: flex;
  align-items: stretch;
  justify-content: center;
  padding: var(--space-4);
  background: var(--bg-primary);
  color: var(--text-primary);
  box-sizing: border-box;
}
.cd-pencere {
  width: 100%;
  max-width: 460px;
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-panel);
  background: var(--bg-card);
  box-shadow: var(--shadow-kart);
  min-width: 0;
  min-height: 520px;
}
.cd-baslik-alani {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.cd-marka {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--accent-text);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.cd-baslik {
  margin: 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.02em;
  line-height: 1.25;
  color: var(--text-primary);
}
.cd-alt {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.5;
}
.cd-durum {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
  padding: var(--space-5) var(--space-2);
  text-align: center;
}
.cd-durum-ikon {
  font-size: var(--font-40);
  color: var(--text-muted);
  line-height: 1;
}
.cd-durum-ikon--uyari {
  color: var(--warning);
}
.cd-durum-baslik {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.cd-durum-metin {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
  line-height: 1.55;
  max-width: 40ch;
}
.cd-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.cd-kvkk {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin-bottom: var(--space-2);
}
.cd-kvkk-kutu {
  width: var(--space-5);
  height: var(--space-5);
  margin: 2px 0 0;
  flex-shrink: 0;
  accent-color: var(--accent);
  cursor: pointer;
}
.cd-kvkk-etiket {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.45;
  cursor: pointer;
}
.cd-hata {
  margin: 0 0 var(--space-2);
  font-size: var(--font-sm);
  color: var(--danger-text);
}
.cd-durum-serit {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--success-border);
  border-radius: var(--radius-md);
  background: var(--success-soft);
  color: var(--success-on-soft);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.cd-durum-serit--kapali {
  border-color: var(--border);
  background: var(--bg-muted);
  color: var(--text-secondary);
}
.cd-durum-serit i {
  font-size: var(--font-2xs);
}
.cd-mesajlar {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-height: 240px;
  max-height: 360px;
  overflow-y: auto;
  padding: var(--space-1);
}
.cd-bos {
  margin: auto 0;
  padding: var(--space-4);
  text-align: center;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.cd-mesaj {
  max-width: 85%;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  min-width: 0;
}
.cd-mesaj--ziyaretci {
  align-self: flex-end;
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.cd-mesaj--ajan {
  align-self: flex-start;
}
.cd-mesaj--sistem {
  align-self: center;
  max-width: 100%;
  background: var(--bg-muted);
}
.cd-mesaj-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-bottom: var(--space-1);
  font-size: var(--font-2xs);
  color: var(--text-muted);
}
.cd-mesaj-ad {
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.cd-mesaj-saat {
  margin-left: auto;
  font-variant-numeric: tabular-nums;
}
.cd-mesaj-icerik {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-primary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.cd-gonder {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-top: auto;
}
.cd-gizli {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
  white-space: nowrap;
}
.cd-kapali {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
@media (max-width: 480px) {
  .cd-sayfa {
    padding: var(--space-2);
  }
  .cd-pencere {
    padding: var(--space-4);
    min-height: calc(100vh - var(--space-4));
  }
}
</style>
