<template>
  <div class="qr-onay-sayfasi">
    <main
      class="qr-onay-kart"
      data-test="qr-onay-sayfa"
    >
      <div class="qr-onay-marka">
        <img
          :src="markaLogo"
          alt="RasPel"
          width="42"
          height="42"
        >
        <div>
          <span class="qr-onay-ad">RasPel ERP</span>
          <span class="qr-onay-alt">{{ t('qrOnay.sayfaAlt') }}</span>
        </div>
      </div>

      <h1>{{ t('qrOnay.sayfaBaslik') }}</h1>

      <div
        v-if="durum === 'BEKLIYOR'"
        class="qr-onay-icerik"
      >
        <div class="qr-onay-ikon">
          <i
            class="pi pi-desktop"
            aria-hidden="true"
          />
        </div>
        <p class="qr-onay-baslik">
          {{ t('qrOnay.girisIstegi') }}
        </p>
        <p class="qr-onay-metin">
          {{ t('qrOnay.girisIstegiAlt') }}
        </p>
        <div class="qr-onay-eylemler">
          <Button
            :label="t('qrOnay.onayla')"
            icon="pi pi-check"
            :loading="islemde"
            data-test="qr-onayla"
            @click="onayla"
          />
          <Button
            :label="t('qrOnay.reddet')"
            icon="pi pi-times"
            severity="secondary"
            outlined
            :disabled="islemde"
            data-test="qr-reddet"
            @click="reddet"
          />
        </div>
      </div>

      <div
        v-else
        class="qr-onay-icerik"
        data-test="qr-onay-durum"
      >
        <div
          class="qr-onay-ikon"
          :class="basarili ? 'qr-onay-ikon--ok' : 'qr-onay-ikon--hata'"
        >
          <i
            class="pi"
            :class="basarili ? 'pi-check-circle' : 'pi-times-circle'"
            aria-hidden="true"
          />
        </div>
        <p class="qr-onay-baslik">
          {{ basarili ? t('qrOnay.onayBasarili') : mesaj }}
        </p>
        <Button
          v-if="basarili"
          :label="t('nav.dashboard')"
          icon="pi pi-arrow-right"
          data-test="qr-panele-git"
          @click="router.push('/')"
        />
      </div>

      <p
        v-if="hata"
        class="qr-onay-hata"
        role="alert"
      >
        {{ hata }}
      </p>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { qrOturumAPI } from '../api/index.js'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const markaLogo = '/logo-icon.png'

const token = computed(() => String(route.params.token || ''))
const durum = ref('YUKLENIYOR')
const islemde = ref(false)
const hata = ref('')
const mesaj = ref('')

const basarili = computed(() => durum.value === 'ONAYLANDI')

const yukle = async () => {
  try {
    const cevap = await qrOturumAPI.durum(token.value)
    const deger = cevap.data?.durum || 'SURESI_DOLDU'
    if (deger === 'SURESI_DOLDU') {
      durum.value = 'SURESI_DOLDU'
      mesaj.value = t('qrOnay.suresiDoldu')
      return
    }
    if (deger === 'REDDEDILDI') {
      durum.value = 'REDDEDILDI'
      mesaj.value = t('qrOnay.reddedildi')
      return
    }
    durum.value = deger
  } catch (err) {
    durum.value = 'HATA'
    mesaj.value = err.response?.data?.message || t('qrOnay.gecersiz')
  }
}

const onayla = async () => {
  hata.value = ''
  islemde.value = true
  try {
    await qrOturumAPI.onayla(token.value)
    durum.value = 'ONAYLANDI'
  } catch (err) {
    hata.value = err.response?.data?.message || t('qrOnay.onayHata')
  } finally {
    islemde.value = false
  }
}

const reddet = async () => {
  hata.value = ''
  islemde.value = true
  try {
    await qrOturumAPI.reddet(token.value)
    durum.value = 'REDDEDILDI'
    mesaj.value = t('qrOnay.reddedildi')
  } catch (err) {
    hata.value = err.response?.data?.message || t('qrOnay.onayHata')
  } finally {
    islemde.value = false
  }
}

onMounted(yukle)
</script>

<style scoped>
.qr-onay-sayfasi {
  min-height: 100dvh;
  display: grid;
  place-items: center;
  padding: 24px 16px calc(24px + env(safe-area-inset-bottom));
  background:
    radial-gradient(60% 50% at 50% 0%, color-mix(in srgb, var(--teal-500) 12%, transparent), transparent 70%),
    linear-gradient(180deg, var(--ink-950) 0%, var(--ink-900) 100%);
  color: var(--slate-75);
}

.qr-onay-kart {
  width: 100%;
  max-width: 420px;
  padding: 24px;
  border: 1px solid color-mix(in srgb, var(--slate-400) 16%, transparent);
  border-radius: var(--radius-18);
  background: color-mix(in srgb, var(--ink-925) 82%, transparent);
  box-shadow: 0 24px 60px color-mix(in srgb, var(--black) 45%, transparent);
}

.qr-onay-marka {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
}

.qr-onay-marka img {
  border-radius: var(--radius-lg);
}

.qr-onay-ad {
  display: block;
  font-size: var(--font-lg);
  font-weight: 800;
}

.qr-onay-alt {
  display: block;
  margin-top: 2px;
  font-size: var(--font-xs);
  color: var(--slate-350);
}

h1 {
  margin: 0 0 18px;
  font-size: var(--font-24);
  line-height: 1.2;
  letter-spacing: -0.02em;
}

.qr-onay-icerik {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  text-align: center;
}

.qr-onay-ikon {
  display: grid;
  place-items: center;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: color-mix(in srgb, var(--teal-500) 12%, transparent);
  color: var(--teal-400);
  font-size: var(--font-24);
}

.qr-onay-ikon--ok {
  background: color-mix(in srgb, var(--green-500) 14%, transparent);
  color: var(--green-500);
}

.qr-onay-ikon--hata {
  background: color-mix(in srgb, var(--red-500) 14%, transparent);
  color: var(--red-500);
}

.qr-onay-baslik {
  margin: 0;
  font-size: var(--font-15);
  font-weight: 700;
}

.qr-onay-metin {
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.5;
  color: var(--slate-350);
}

.qr-onay-eylemler {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
  margin-top: 8px;
}

.qr-onay-hata {
  margin: 12px 0 0;
  font-size: var(--font-12-5);
  color: var(--red-400);
  text-align: center;
}
</style>
