<template>
  <div
    class="io-sayfa"
    data-test="imza-onay-sayfa"
  >
    <div class="io-kart">
      <div class="io-marka">
        <i
          class="pi pi-signature"
          aria-hidden="true"
        />
        <span>{{ t('imzaOnay.marka') }}</span>
      </div>

      <!-- Yukleniyor -->
      <div
        v-if="yukleniyor"
        class="io-durum"
        role="status"
        aria-live="polite"
        data-test="imza-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner io-durum-ikon"
          aria-hidden="true"
        />
        <p class="io-durum-metin">
          {{ t('imzaOnay.yukleniyor') }}
        </p>
      </div>

      <!-- Gecersiz token -->
      <div
        v-else-if="gecersiz"
        class="io-durum"
        role="alert"
        data-test="imza-gecersiz"
      >
        <i
          class="pi pi-exclamation-triangle io-durum-ikon io-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h1 class="io-baslik">
          {{ t('imzaOnay.gecersizBaslik') }}
        </h1>
        <p class="io-durum-metin">
          {{ t('imzaOnay.gecersizMesaj') }}
        </p>
      </div>

      <!-- Yukleme hatasi -->
      <div
        v-else-if="hata"
        class="io-durum"
        role="alert"
        data-test="imza-hata-ekran"
      >
        <i
          class="pi pi-exclamation-triangle io-durum-ikon io-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h1 class="io-baslik">
          {{ t('imzaOnay.hataBaslik') }}
        </h1>
        <p class="io-durum-metin">
          {{ hata }}
        </p>
        <Button
          :label="t('imzaOnay.tekrarDene')"
          icon="pi pi-refresh"
          outlined
          data-test="imza-tekrar-dene"
          @click="yukle"
        />
      </div>

      <template v-else-if="veri">
        <header class="io-ust">
          <p class="io-ust-etiket">
            {{ t('imzaOnay.baslik') }}
          </p>
          <h1 class="io-baslik">
            {{ veri.zarf?.baslik || t('imzaOnay.baslik') }}
          </h1>
          <p
            v-if="veri.zarf?.aciklama"
            class="io-aciklama"
          >
            {{ veri.zarf.aciklama }}
          </p>
          <div class="io-etiketler">
            <Tag
              :value="durumEtiketi(zarfDurum)"
              :severity="durumSeverity(zarfDurum)"
              data-test="imza-zarf-durum"
            />
          </div>
          <p
            v-if="veri.zarf?.sonTarih"
            class="io-tarih"
          >
            {{ t('imzaOnay.zarfSonTarih') }}: {{ formatTarihSaat(veri.zarf.sonTarih) }}
          </p>
        </header>

        <!-- Katilimci -->
        <section
          class="io-bolum"
          :aria-label="t('imzaOnay.katilimci')"
        >
          <h2 class="io-alt-baslik">
            {{ t('imzaOnay.katilimci') }}
          </h2>
          <p
            class="io-kisi"
            data-test="imza-katilimci"
          >
            <strong>{{ veri.katilimci?.ad || '-' }}</strong>
            <span v-if="veri.katilimci?.eposta">{{ veri.katilimci.eposta }}</span>
          </p>
        </section>

        <!-- Belge -->
        <section class="io-bolum">
          <h2 class="io-alt-baslik">
            {{ t('imzaOnay.belgeBaslik') }}
          </h2>
          <div
            class="io-belge"
            data-test="imza-belge"
          >
            <i
              class="pi pi-file io-belge-ikon"
              aria-hidden="true"
            />
            <div class="io-belge-metin">
              <strong>{{ veri.belge?.ad || '-' }}</strong>
              <span>
                {{ veri.belge?.arsivNo || '-' }}
                <template v-if="veri.belge?.boyut != null">
                  · {{ formatBoyut(veri.belge.boyut) }}
                </template>
              </span>
            </div>
            <Button
              :label="t('imzaOnay.belgeGoruntule')"
              icon="pi pi-eye"
              size="small"
              outlined
              :loading="belgeYukleniyor"
              data-test="imza-belge-goruntule"
              @click="belgeGoruntule"
            />
          </div>
          <p
            v-if="belgeHata"
            class="io-hata"
            role="alert"
            data-test="imza-belge-hata"
          >
            {{ belgeHata }}
          </p>
          <div
            v-if="belgeYukleniyor"
            class="io-belge-durum"
            role="status"
          >
            {{ t('imzaOnay.belgeYukleniyor') }}
          </div>
          <template v-else-if="belgeUrl">
            <div
              v-if="belgeOnizlenebilir"
              class="io-onizleme"
            >
              <iframe
                v-if="belgePdf"
                :src="belgeUrl"
                class="io-cerceve"
                :title="t('imzaOnay.belgeOnizleme')"
              />
              <img
                v-else
                :src="belgeUrl"
                class="io-resim"
                :alt="t('imzaOnay.belgeOnizleme')"
              >
            </div>
            <p
              v-else
              class="io-bos"
            >
              {{ t('imzaOnay.belgeAciklamasi') }}
            </p>
            <a
              :href="belgeUrl"
              class="io-indir"
              :download="veri.belge?.ad || 'belge'"
              data-test="imza-belge-indir"
            >
              <i
                class="pi pi-download"
                aria-hidden="true"
              />
              {{ t('imzaOnay.belgeIndir') }}
            </a>
          </template>
        </section>

        <!-- Islem yapilamaz durum mesaji -->
        <div
          v-if="!veri.imzalanabilir && durumMesaji"
          class="io-bilgi"
          role="status"
          data-test="imza-durum-mesaji"
        >
          <i
            :class="bilgiIkonu"
            aria-hidden="true"
          />
          <span>{{ durumMesaji }}</span>
        </div>

        <!-- Basarili imza ekrani -->
        <section
          v-if="imzaTamam"
          class="io-basarili"
          role="status"
          data-test="imza-basarili"
        >
          <i
            class="pi pi-check-circle io-basarili-ikon"
            aria-hidden="true"
          />
          <h2 class="io-basari-baslik">
            {{ t('imzaOnay.basariliBaslik') }}
          </h2>
          <p class="io-basari-metin">
            {{ t('imzaOnay.basariliMesaj') }}
          </p>
          <dl class="io-ozet">
            <div>
              <dt>{{ t('imzaOnay.imzaZamani') }}</dt>
              <dd>{{ veri.katilimci?.imzaZamani ? formatTarihSaat(veri.katilimci.imzaZamani) : '-' }}</dd>
            </div>
            <div>
              <dt>{{ t('imzaOnay.imzaHash') }}</dt>
              <dd>
                <code :title="veri.katilimci?.imzaHash || ''">{{ shaKisalt(veri.katilimci?.imzaHash) }}</code>
              </dd>
            </div>
          </dl>
          <p
            v-if="tamamlandi"
            class="io-tamamlandi"
            data-test="imza-tamamlandi"
          >
            <i
              class="pi pi-check-double"
              aria-hidden="true"
            />
            {{ t('imzaOnay.tamamlandi') }}
          </p>
        </section>

        <!-- Reddedildi ekrani -->
        <section
          v-else-if="reddedildi"
          class="io-bilgi io-bilgi--ret"
          role="status"
          data-test="imza-reddedildi"
        >
          <i
            class="pi pi-ban"
            aria-hidden="true"
          />
          <div>
            <strong>{{ t('imzaOnay.reddedildiBaslik') }}</strong>
            <p class="io-bilgi-metin">
              {{ t('imzaOnay.reddedildiMesaj') }}
            </p>
          </div>
        </section>

        <!-- Imza formu -->
        <form
          v-else-if="veri.imzalanabilir"
          class="io-imza"
          novalidate
          data-test="imza-form"
          @submit.prevent="imzala"
        >
          <h2 class="io-alt-baslik">
            {{ t('imzaOnay.imzaBolumu') }}
          </h2>
          <p class="io-imza-aciklama">
            {{ t('imzaOnay.imzaAciklama') }}
          </p>

          <div class="io-tuval-sarmal">
            <canvas
              ref="canvasEl"
              class="io-tuval"
              :class="{ 'io-tuval--cizili': imzaVar }"
              role="img"
              :aria-label="t('imzaOnay.imzaEtiket')"
              data-test="imza-tuval"
              @pointerdown="cizBaslat"
              @pointermove="cizDevam"
              @pointerup="cizBitir"
              @pointercancel="cizBitir"
              @pointerleave="cizBitir"
            />
            <span
              v-if="!imzaVar"
              class="io-tuval-ipucu"
              aria-hidden="true"
            >{{ t('imzaOnay.imzaYerTutucu') }}</span>
          </div>

          <div class="io-tuval-alt">
            <Button
              type="button"
              :label="t('imzaOnay.temizle')"
              icon="pi pi-eraser"
              size="small"
              outlined
              :disabled="!imzaVar"
              data-test="imza-temizle"
              @click="temizle"
            />
          </div>

          <div class="io-kvkk">
            <input
              id="io-kvkk-onay"
              v-model="kvkkOnay"
              type="checkbox"
              class="io-kvkk-kutu"
              :aria-invalid="kvkkHata ? 'true' : undefined"
              :aria-describedby="kvkkHata ? 'io-kvkk-hata' : undefined"
              data-test="imza-kvkk"
            >
            <label
              class="io-kvkk-etiket"
              for="io-kvkk-onay"
            >
              {{ t('imzaOnay.kvkkOnay') }}
            </label>
          </div>
          <p
            v-if="kvkkHata"
            id="io-kvkk-hata"
            class="io-hata"
            role="alert"
            data-test="imza-kvkk-hata"
          >
            {{ kvkkHata }}
          </p>

          <p
            v-if="formHata"
            class="io-hata"
            role="alert"
            data-test="imza-hata"
          >
            {{ formHata }}
          </p>

          <div class="io-butonlar">
            <Button
              type="submit"
              :label="t('imzaOnay.imzala')"
              icon="pi pi-check"
              :loading="gonderiliyor"
              :disabled="gonderiliyor"
              data-test="imza-imzala"
            />
            <Button
              type="button"
              :label="t('imzaOnay.reddet')"
              icon="pi pi-ban"
              severity="danger"
              outlined
              :disabled="gonderiliyor"
              data-test="imza-reddet-ac"
              @click="redFormAc"
            />
          </div>

          <div
            v-if="redFormAcik"
            class="io-red-form"
            data-test="imza-red-form"
          >
            <label
              class="io-red-etiket"
              for="io-red-neden"
            >{{ t('imzaOnay.redNeden') }}</label>
            <Textarea
              id="io-red-neden"
              v-model="redNeden"
              rows="3"
              auto-resize
              class="w-full"
              :placeholder="t('imzaOnay.redNedenPlaceholder')"
              :disabled="gonderiliyor"
              data-test="imza-red-neden"
            />
            <p
              v-if="redHata"
              class="io-hata"
              role="alert"
              data-test="imza-red-hata"
            >
              {{ redHata }}
            </p>
            <div class="io-butonlar">
              <Button
                type="button"
                :label="t('imzaOnay.redOnayla')"
                icon="pi pi-ban"
                severity="danger"
                :loading="gonderiliyor"
                data-test="imza-reddet-onayla"
                @click="reddet"
              />
              <Button
                type="button"
                :label="t('imzaOnay.redVazgec')"
                icon="pi pi-times"
                text
                :disabled="gonderiliyor"
                data-test="imza-reddet-vazgec"
                @click="redFormAcik = false"
              />
            </div>
          </div>
        </form>
      </template>

      <p class="io-alt-bilgi">
        {{ t('imzaOnay.altBilgi') }}
      </p>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import Textarea from 'primevue/textarea'
import Tag from 'primevue/tag'
import { imzaAPI } from '../api/index.js'
import { formatTarihSaat } from '../utils/format.js'
import { formatBoyut, pdfMi, resimMi, shaKisalt } from '../components/arsiv/arsivYardimci.js'

const { t } = useI18n()
const route = useRoute()

const token = computed(() => String(route?.params?.token || ''))

const yukleniyor = ref(true)
const gecersiz = ref(false)
const hata = ref('')
const veri = ref(null)
const imzaTamam = ref(false)
const tamamlandi = ref(false)
const reddedildi = ref(false)

const belgeYukleniyor = ref(false)
const belgeHata = ref('')
const belgeUrl = ref('')

const canvasEl = ref(null)
const imzaVar = ref(false)
const kvkkOnay = ref(false)
const kvkkHata = ref('')
const formHata = ref('')
const gonderiliyor = ref(false)
const redFormAcik = ref(false)
const redNeden = ref('')
const redHata = ref('')

let ctx = null
let ciziyor = false

const hataMetni = (e, varsayilan) => e?.response?.data?.message || varsayilan
const gecersizMi = (e) => [400, 404].includes(e?.response?.status)

const zarfDurum = computed(() => veri.value?.zarf?.durum || '')
const durumEtiketi = (durum) => (durum ? t(`imza.durum_${durum}`) : '-')
const durumSeverity = (durum) =>
  ({
    TASLAK: 'secondary',
    GONDERILDI: 'info',
    TAMAMLANDI: 'success',
    IPTAL: 'contrast',
    REDDEDILDI: 'danger'
  })[durum] || 'secondary'

const belgePdf = computed(() => pdfMi(veri.value?.belge?.ad, veri.value?.belge?.mimeTipi))
const belgeResim = computed(() => resimMi(veri.value?.belge?.ad, veri.value?.belge?.mimeTipi))
const belgeOnizlenebilir = computed(() => belgePdf.value || belgeResim.value)

const durumMesaji = computed(() => {
  const v = veri.value
  if (!v || v.imzalanabilir) return ''
  if (v.durumMesaji) return v.durumMesaji
  if (v.katilimci?.durum === 'IMZALADI') return t('imzaOnay.zatenImzalandi')
  if (v.katilimci?.durum === 'REDDETTI' || v.zarf?.durum === 'REDDEDILDI') return t('imzaOnay.reddedildiDurum')
  if (v.zarf?.durum === 'IPTAL') return t('imzaOnay.iptalEdildi')
  if (v.zarf?.durum === 'TAMAMLANDI') return t('imzaOnay.tamamlandiDurum')
  if (v.zarf?.sonTarih && new Date(v.zarf.sonTarih).getTime() < Date.now()) return t('imzaOnay.sureDoldu')
  if (v.zarf?.durum === 'GONDERILDI') return t('imzaOnay.bekleniyor')
  return t('imzaOnay.islemYapilamaz')
})

const bilgiIkonu = computed(() =>
  veri.value?.katilimci?.durum === 'IMZALADI' ? 'pi pi-check-circle' : 'pi pi-info-circle'
)

const urlTemizle = () => {
  if (belgeUrl.value && typeof URL !== 'undefined' && URL.revokeObjectURL) {
    URL.revokeObjectURL(belgeUrl.value)
  }
  belgeUrl.value = ''
}

const yukle = async () => {
  if (!token.value) {
    yukleniyor.value = false
    gecersiz.value = true
    return
  }
  yukleniyor.value = true
  gecersiz.value = false
  hata.value = ''
  try {
    const res = await imzaAPI.publicZarf(token.value)
    veri.value = res?.data || null
    if (!veri.value || (!veri.value.zarf && !veri.value.katilimci)) {
      veri.value = null
      gecersiz.value = true
    }
  } catch (e) {
    if (gecersizMi(e)) {
      gecersiz.value = true
    } else {
      hata.value = hataMetni(e, t('imzaOnay.hataMesaj'))
    }
  } finally {
    yukleniyor.value = false
  }
  if (veri.value?.imzalanabilir) {
    await nextTick()
    canvasHazirla()
  }
}

const belgeGoruntule = async () => {
  if (!token.value || belgeYukleniyor.value) return
  belgeYukleniyor.value = true
  belgeHata.value = ''
  try {
    const res = await imzaAPI.publicBelge(token.value)
    const blob = res?.data instanceof Blob ? res.data : new Blob([res?.data])
    urlTemizle()
    belgeUrl.value = URL.createObjectURL(blob)
  } catch (e) {
    belgeHata.value = hataMetni(e, t('imzaOnay.belgeGoruntuleHata'))
  } finally {
    belgeYukleniyor.value = false
  }
}

/* ------------------------- Imza tuvali ------------------------- */
const canvasHazirla = () => {
  const el = canvasEl.value
  if (!el) return
  const oran = (typeof window !== 'undefined' && window.devicePixelRatio) || 1
  const genislik = el.offsetWidth || 600
  const yukseklik = el.offsetHeight || 200
  el.width = Math.round(genislik * oran)
  el.height = Math.round(yukseklik * oran)
  let context = null
  try {
    context = el.getContext('2d')
  } catch {
    context = null
  }
  ctx = context
  if (!ctx) return
  if (typeof ctx.scale === 'function') ctx.scale(oran, oran)
  ctx.lineWidth = 2.5
  ctx.lineCap = 'round'
  ctx.lineJoin = 'round'
  // Imza alani her temada beyaz kalir; sabit koyu murekkep iki temada da gorunur.
  ctx.strokeStyle = 'black'
}

const noktaAl = (olay) => {
  const el = canvasEl.value
  const rect = el?.getBoundingClientRect ? el.getBoundingClientRect() : { left: 0, top: 0 }
  return { x: olay.clientX - rect.left, y: olay.clientY - rect.top }
}

const cizBaslat = (olay) => {
  if (!ctx) return
  if (typeof olay?.preventDefault === 'function') olay.preventDefault()
  ciziyor = true
  try {
    canvasEl.value?.setPointerCapture?.(olay.pointerId)
  } catch {
    /* pointer capture desteklenmiyorsa yoksay */
  }
  const p = noktaAl(olay)
  ctx.beginPath()
  ctx.moveTo(p.x, p.y)
}

const cizDevam = (olay) => {
  if (!ciziyor || !ctx) return
  if (typeof olay?.preventDefault === 'function') olay.preventDefault()
  const p = noktaAl(olay)
  ctx.lineTo(p.x, p.y)
  ctx.stroke()
  imzaVar.value = true
}

const cizBitir = (olay) => {
  if (!ciziyor) return
  ciziyor = false
  if (olay?.pointerId != null) {
    try {
      canvasEl.value?.releasePointerCapture?.(olay.pointerId)
    } catch {
      /* yoksay */
    }
  }
}

const temizle = () => {
  const el = canvasEl.value
  if (!el) return
  if (ctx && typeof ctx.clearRect === 'function') ctx.clearRect(0, 0, el.width, el.height)
  canvasHazirla()
  imzaVar.value = false
  formHata.value = ''
}

/* ------------------------- Imzala / Reddet ------------------------- */
const imzala = async () => {
  if (gonderiliyor.value) return
  kvkkHata.value = ''
  formHata.value = ''
  let gorsel = ''
  if (imzaVar.value && canvasEl.value && typeof canvasEl.value.toDataURL === 'function') {
    try {
      gorsel = canvasEl.value.toDataURL('image/png')
    } catch {
      gorsel = ''
    }
  }
  if (!imzaVar.value || !gorsel) {
    formHata.value = t('imzaOnay.imzaGerekli')
    return
  }
  if (!kvkkOnay.value) {
    kvkkHata.value = t('imzaOnay.kvkkZorunlu')
    return
  }
  gonderiliyor.value = true
  try {
    const res = await imzaAPI.publicImzala(token.value, { imzaGorseli: gorsel, kvkkOnay: true })
    const donen = res?.data || {}
    veri.value = { ...(veri.value || {}), ...donen, imzalanabilir: false }
    tamamlandi.value = donen.tamamlandi === true
    reddedildi.value = false
    imzaTamam.value = true
  } catch (e) {
    if (gecersizMi(e)) gecersiz.value = true
    else formHata.value = hataMetni(e, t('imzaOnay.imzalaHata'))
  } finally {
    gonderiliyor.value = false
  }
}

const redFormAc = () => {
  redHata.value = ''
  redNeden.value = ''
  redFormAcik.value = true
}

const reddet = async () => {
  if (gonderiliyor.value) return
  const neden = redNeden.value.trim()
  redHata.value = ''
  if (neden.length < 3) {
    redHata.value = t('imzaOnay.redNedenZorunlu')
    return
  }
  gonderiliyor.value = true
  try {
    const res = await imzaAPI.publicReddet(token.value, neden)
    const donen = res?.data || {}
    veri.value = { ...(veri.value || {}), ...donen, imzalanabilir: false }
    reddedildi.value = true
    imzaTamam.value = false
    redFormAcik.value = false
  } catch (e) {
    if (gecersizMi(e)) gecersiz.value = true
    else redHata.value = hataMetni(e, t('imzaOnay.redHata'))
  } finally {
    gonderiliyor.value = false
  }
}

onMounted(yukle)
onBeforeUnmount(urlTemizle)

defineExpose({
  token,
  yukle,
  veri,
  yukleniyor,
  gecersiz,
  hata,
  imzaTamam,
  tamamlandi,
  reddedildi,
  durumMesaji,
  belgeGoruntule,
  belgeUrl,
  canvasHazirla,
  cizBaslat,
  cizDevam,
  cizBitir,
  temizle,
  imzala,
  redFormAc,
  reddet,
  imzaVar,
  kvkkOnay,
  redNeden,
  redFormAcik
})
</script>

<style scoped>
.io-sayfa {
  min-height: 100vh;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: var(--space-8) var(--space-4) calc(var(--space-8) + env(safe-area-inset-bottom, 0px));
  background: var(--bg-primary);
  color: var(--text-primary);
  box-sizing: border-box;
}
.io-kart {
  width: 100%;
  max-width: 720px;
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding: var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-panel);
  background: var(--bg-card);
  box-shadow: var(--shadow-kart);
  min-width: 0;
}
.io-marka {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--accent-text);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.io-durum {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-6) var(--space-2);
  text-align: center;
}
.io-durum-ikon {
  font-size: var(--font-48);
  color: var(--text-muted);
  line-height: 1;
}
.io-durum-ikon--uyari {
  color: var(--warning);
}
.io-durum-metin {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--text-secondary);
  line-height: 1.55;
  max-width: 44ch;
}
.io-ust {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.io-ust-etiket {
  margin: 0;
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.io-baslik {
  margin: 0;
  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.02em;
  line-height: 1.25;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.io-aciklama {
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-secondary);
  line-height: 1.55;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.io-etiketler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.io-tarih {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.io-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.io-alt-baslik {
  margin: 0;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.io-kisi {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-md);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.io-kisi span {
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.io-belge {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  min-width: 0;
}
.io-belge-ikon {
  font-size: var(--font-xl);
  color: var(--accent-text);
}
.io-belge-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1 1 180px;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.io-belge-metin strong {
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.io-belge-durum {
  padding: var(--space-3);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-sm);
  color: var(--text-muted);
  text-align: center;
}
.io-onizleme {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  overflow: hidden;
  min-height: 240px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.io-cerceve {
  width: 100%;
  height: 420px;
  border: none;
}
.io-resim {
  max-width: 100%;
  max-height: 420px;
  object-fit: contain;
}
.io-indir {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  align-self: flex-start;
  min-height: var(--dokunma-hedef);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--accent-text);
  text-decoration: underline;
}
.io-bos {
  margin: 0;
  padding: var(--space-3);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.5;
}
.io-bilgi {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--info-border, var(--border));
  border-radius: var(--radius-md);
  background: var(--info-soft, var(--bg-muted));
  color: var(--text-secondary);
  font-size: var(--font-sm);
  line-height: 1.5;
}
.io-bilgi--ret {
  border-color: var(--danger-border, var(--border));
  background: var(--danger-soft, var(--bg-muted));
  color: var(--danger-on-soft, var(--danger-text));
}
.io-bilgi-metin {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
}
.io-imza {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.io-imza-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.5;
}
.io-tuval-sarmal {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 0;
}
.io-tuval {
  display: block;
  width: 100%;
  height: 200px;
  border: 2px dashed var(--border);
  border-radius: var(--radius-lg);
  background: var(--white);
  touch-action: none;
  cursor: crosshair;
}
.io-tuval--cizili {
  border-style: solid;
  border-color: var(--accent);
}
.io-tuval-ipucu {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  font-size: var(--font-sm);
  color: var(--text-muted);
  pointer-events: none;
  text-align: center;
  max-width: 80%;
}
.io-tuval-alt {
  display: flex;
  justify-content: flex-end;
}
.io-kvkk {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
}
.io-kvkk-kutu {
  width: var(--space-5);
  height: var(--space-5);
  margin: 2px 0 0;
  flex-shrink: 0;
  accent-color: var(--accent);
  cursor: pointer;
}
.io-kvkk-etiket {
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.45;
  cursor: pointer;
}
.io-hata {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--danger-text);
}
.io-butonlar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}
.io-butonlar :deep(.p-button) {
  min-height: var(--dokunma-hedef);
}
.io-red-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.io-red-etiket {
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
.io-basarili {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-5) var(--space-4);
  border: 1px solid var(--success-border, var(--border));
  border-radius: var(--radius-md);
  background: var(--success-soft, var(--bg-secondary));
  text-align: center;
}
.io-basarili-ikon {
  font-size: var(--font-40);
  color: var(--success-text);
  line-height: 1;
}
.io-basari-baslik {
  margin: 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.io-basari-metin {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.io-ozet {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: 0;
  width: 100%;
  text-align: left;
}
.io-ozet > div {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  min-width: 0;
}
.io-ozet dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.io-ozet dd {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.io-ozet code {
  font-family: var(--font-mono, monospace);
  font-size: var(--font-xs);
}
.io-tamamlandi {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--success-text);
}
.io-alt-bilgi {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-align: center;
  line-height: 1.5;
}
@media (max-width: 640px) {
  .io-sayfa {
    padding: var(--space-4) var(--space-3) calc(var(--space-6) + env(safe-area-inset-bottom, 0px));
  }
  .io-kart {
    padding: var(--space-4);
    gap: var(--space-4);
  }
  .io-baslik {
    font-size: var(--font-xl);
  }
  .io-ozet {
    grid-template-columns: 1fr;
  }
  .io-tuval {
    height: 180px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .io-butonlar :deep(.p-button) {
    transition: none;
  }
}
</style>
