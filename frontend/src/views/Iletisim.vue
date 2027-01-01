<template>
  <div class="iletisim-page">
    <PageHeader
      :title="t('iletisim.title')"
      :subtitle="t('iletisim.subtitle')"
      icon="pi pi-envelope"
    />

    <div class="masa">
      <!-- 1) Sol: cari künyesi + kanal hazırlığı -->
      <Card class="masa-panel masa-panel--cari">
        <template #content>
          <div class="panel-basli">
            <i
              class="pi pi-id-card"
              aria-hidden="true"
            />
            <h2 class="panel-basli-metin">
              {{ t('iletisim.kanalDurumu') }}
            </h2>
          </div>

          <div class="form-group">
            <label
              class="alan-etiket"
              for="iletisim-cari-arama"
            >{{ t('iletisim.cari') }}</label>
            <AutoComplete
              v-model="seciliCari"
              input-id="iletisim-cari-arama"
              :suggestions="oneriler"
              option-label="ad"
              class="w-full"
              :placeholder="t('iletisim.cariSec')"
              :force-selection="true"
              @complete="ara"
            >
              <template #option="slotProps">
                <div class="cari-opsiyon">
                  <span class="cari-opsiyon-ad">{{ slotProps.option.ad }}</span>
                  <span class="cari-opsiyon-alt">
                    {{ slotProps.option.telefon || slotProps.option.email || slotProps.option.vergiNumarasi || '' }}
                  </span>
                </div>
              </template>
            </AutoComplete>
          </div>

          <div
            v-if="cari"
            class="cari-ozet"
          >
            <div class="cari-baslik">
              <span
                class="cari-avatar"
                aria-hidden="true"
              >{{ basHarfler }}</span>
              <div class="cari-baslik-metin">
                <strong>{{ cari.ad }}</strong>
                <small v-if="cari.vergiNumarasi">{{ cari.vergiNumarasi }}</small>
              </div>
            </div>

            <ul class="cari-bilgi">
              <li class="cari-bilgi-satir">
                <i
                  class="pi pi-phone"
                  aria-hidden="true"
                />
                <span class="sr-only">{{ t('iletisim.telefon') }}</span>
                <span :class="{ 'veri-yok': !telefon }">{{ telefon || t('iletisim.telefonTanimsiz') }}</span>
              </li>
              <li class="cari-bilgi-satir">
                <i
                  class="pi pi-envelope"
                  aria-hidden="true"
                />
                <span class="sr-only">{{ t('iletisim.kanalEposta') }}</span>
                <span :class="{ 'veri-yok': !eposta }">{{ eposta || t('iletisim.emailTanimsiz') }}</span>
              </li>
              <li
                v-if="adresMetni"
                class="cari-bilgi-satir"
              >
                <i
                  class="pi pi-map-marker"
                  aria-hidden="true"
                />
                <span class="sr-only">{{ t('iletisim.adres') }}</span>
                <span>{{ adresMetni }}</span>
              </li>
            </ul>
          </div>
          <EmptyState
            v-else
            kompakt
            icon="pi pi-user"
            :message="t('iletisim.cariSeciniz')"
            :sub-message="t('iletisim.cariSecinizAlt')"
          />

          <div class="kanal-grubu">
            <h3 class="alt-baslik">
              {{ t('iletisim.kanallar') }}
            </h3>
            <ul class="kanal-liste">
              <li class="kanal-satir">
                <span class="kanal-ikon"><i
                  class="pi pi-envelope"
                  aria-hidden="true"
                /></span>
                <span class="kanal-govde">
                  <span class="kanal-ad">{{ t('iletisim.kanalEposta') }}</span>
                  <span
                    v-if="cari && !eposta"
                    class="kanal-neden"
                  >{{ t('iletisim.eksikEposta') }}</span>
                </span>
                <span
                  class="kanal-rozet"
                  :class="epostaRozet.sinif"
                >{{ epostaRozet.metin }}</span>
              </li>
              <li class="kanal-satir">
                <span class="kanal-ikon"><i
                  class="pi pi-whatsapp"
                  aria-hidden="true"
                /></span>
                <span class="kanal-govde">
                  <span class="kanal-ad">{{ t('iletisim.kanalWhatsapp') }}</span>
                  <span
                    v-if="cari && !telefon"
                    class="kanal-neden"
                  >{{ t('iletisim.eksikTelefon') }}</span>
                </span>
                <span
                  class="kanal-rozet"
                  :class="telefonRozet.sinif"
                >{{ telefonRozet.metin }}</span>
              </li>
            </ul>
          </div>

          <div class="son-gonderim">
            <h3 class="alt-baslik">
              {{ t('iletisim.sonGonderim') }}
            </h3>
            <p
              v-if="sonGonderimBilgi"
              class="son-gonderim-satir"
            >
              <span class="son-gonderim-kanal">{{ sonGonderimBilgi.kanal }}</span>
              <span class="son-gonderim-zaman">{{ sonGonderimBilgi.saat }}</span>
            </p>
            <p
              v-else
              class="son-gonderim-bos"
            >
              {{ t('iletisim.sonGonderimYok') }}
            </p>
          </div>
        </template>
      </Card>

      <!-- 2) Orta: besteci -->
      <Card class="masa-panel masa-panel--besteci">
        <template #content>
          <div class="panel-basli">
            <i
              class="pi pi-pencil"
              aria-hidden="true"
            />
            <h2 class="panel-basli-metin">
              {{ t('iletisim.icerik') }}
            </h2>
          </div>

          <div class="sablon-alani">
            <div class="sablon-ust">
              <h3 class="alt-baslik">
                {{ t('iletisim.hazirSablon') }}
              </h3>
              <span class="sablon-ipucu">{{ t('iletisim.hazirSablonIpucu') }}</span>
            </div>
            <div
              class="sablon-cipler"
              role="group"
              :aria-label="t('iletisim.hazirSablon')"
            >
              <button
                v-for="s in sablonlar"
                :key="s.tip"
                type="button"
                class="sablon-cip"
                @click="sablonUygula(s)"
              >
                <i
                  :class="s.ikon"
                  aria-hidden="true"
                />
                <span>{{ s.etiket }}</span>
              </button>
            </div>
          </div>

          <div class="form-group">
            <label
              class="alan-etiket"
              for="iletisim-konu"
            >
              {{ t('iletisim.konu') }}
              <span class="alan-ek">{{ t('iletisim.konuMailIcin') }}</span>
            </label>
            <InputText
              id="iletisim-konu"
              v-model="konu"
              class="w-full"
              :placeholder="t('iletisim.konuPlaceholder')"
            />
            <small class="alan-ipucu">{{ t('iletisim.konuIpucu') }}</small>
          </div>

          <div class="form-group">
            <label
              class="alan-etiket"
              for="iletisim-mesaj"
            >{{ t('iletisim.mesaj') }}</label>
            <Textarea
              id="iletisim-mesaj"
              v-model="mesaj"
              rows="7"
              class="w-full"
              aria-describedby="iletisim-mesaj-sayac"
              :placeholder="t('iletisim.mesajPlaceholder')"
            />
            <div class="mesaj-alt">
              <small class="alan-ipucu">{{ t('iletisim.onizlemeIpucu') }}</small>
              <small
                id="iletisim-mesaj-sayac"
                class="karakter-sayaci"
              >{{ t('iletisim.karakter', { n: karakterSayisi }) }}</small>
            </div>
          </div>

          <div class="iletisim-eylemler">
            <Button
              :label="t('iletisim.mailGonder')"
              icon="pi pi-envelope"
              :disabled="!!mailEngel"
              :loading="gonderiliyor"
              :aria-describedby="engellerVar ? 'iletisim-engeller' : undefined"
              @click="mailGonder"
            />
            <Button
              :label="t('iletisim.whatsapp')"
              icon="pi pi-whatsapp"
              class="p-button-outlined"
              :disabled="!!waEngel"
              :loading="waYukleniyor"
              :aria-describedby="engellerVar ? 'iletisim-engeller' : undefined"
              @click="whatsappAc"
            />
          </div>

          <p
            v-if="engellerVar"
            id="iletisim-engeller"
            class="engel-liste"
          >
            <span
              v-for="e in engeller"
              :key="e"
              class="engel-satir"
            >
              <i
                class="pi pi-info-circle"
                aria-hidden="true"
              />
              <span>{{ e }}</span>
            </span>
          </p>

          <p
            class="durum-serit"
            :class="durum ? `durum-serit--${durum.tip}` : 'durum-serit--bos'"
            role="status"
            aria-live="polite"
          >
            <template v-if="durum">
              <i
                :class="durum.tip === 'ok' ? 'pi pi-check-circle' : 'pi pi-exclamation-circle'"
                aria-hidden="true"
              />
              <span>{{ durum.metin }}</span>
            </template>
          </p>

          <small class="ipucu">{{ t('iletisim.ipucu') }}</small>
        </template>
      </Card>

      <!-- 3) Sağ: canlı önizleme -->
      <Card class="masa-panel masa-panel--onizleme">
        <template #content>
          <div class="panel-basli">
            <i
              class="pi pi-eye"
              aria-hidden="true"
            />
            <h2 class="panel-basli-metin">
              {{ t('iletisim.onizleme') }}
            </h2>
          </div>

          <div
            class="onizleme-sekmeler"
            role="tablist"
            :aria-label="t('iletisim.onizleme')"
          >
            <button
              v-for="s in sekmeler"
              :id="`onizleme-sekme-${s.id}`"
              :key="s.id"
              type="button"
              role="tab"
              class="onizleme-sekme"
              :class="{ 'onizleme-sekme--aktif': aktifSekme === s.id }"
              :aria-selected="aktifSekme === s.id"
              :aria-controls="`onizleme-panel-${s.id}`"
              :aria-label="s.uzunEtiket"
              :tabindex="aktifSekme === s.id ? 0 : -1"
              @click="aktifSekme = s.id"
              @keydown="sekmeTusla($event)"
            >
              <i
                :class="s.ikon"
                aria-hidden="true"
              />
              <span>{{ s.etiket }}</span>
            </button>
          </div>

          <div
            :id="`onizleme-panel-${aktifSekme}`"
            class="onizleme-yuzey"
            role="tabpanel"
            :aria-labelledby="`onizleme-sekme-${aktifSekme}`"
            tabindex="0"
          >
            <template v-if="onizlemeVar">
              <div
                v-if="aktifSekme === 'mail'"
                class="mail-onizleme"
              >
                <p class="mail-alan">
                  <span class="mail-alan-etiket">{{ t('iletisim.alici') }}</span>
                  <span :class="{ 'veri-yok': !eposta }">{{ eposta || t('iletisim.emailTanimsiz') }}</span>
                </p>
                <p
                  class="mail-konu"
                  :class="{ 'mail-konu--bos': konuBos }"
                >
                  {{ konuGosterim }}
                </p>
                <p class="mail-govde">
                  {{ mesaj }}
                </p>
              </div>
              <div
                v-else
                class="wa-onizleme"
              >
                <div class="wa-balon">
                  <p
                    v-if="!konuBos"
                    class="wa-balon-konu"
                  >
                    {{ konu }}
                  </p>
                  <p class="wa-balon-govde">
                    {{ mesaj }}
                  </p>
                </div>
              </div>
            </template>
            <EmptyState
              v-else
              kompakt
              icon="pi pi-comments"
              :message="t('iletisim.onizlemeBos')"
              :sub-message="t('iletisim.onizlemeBosAlt')"
            />
          </div>
        </template>
      </Card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useCariOnerileri } from '../composables/useCariOnerileri.js'
import { iletisimAPI } from '../api/index.js'

const { t, locale } = useI18n()
const toastBildirim = useToastBildirim()
const { oneriler, ara } = useCariOnerileri()

const seciliCari = ref(null)
const konu = ref('')
const mesaj = ref('')
const gonderiliyor = ref(false)
const waYukleniyor = ref(false)
const aktifSekme = ref('mail')

// Son gönderim yalnızca bu oturum için tutulur (kalıcı kayıt backend'de yok).
const sonGonderim = ref(null)
// Besteci altındaki inline şerit: { tip: 'ok' | 'hata', metin }
const durum = ref(null)

// AutoComplete serbest metinde de modelValue üretebiliyor ("a" gibi). Ekranın
// tamamı yalnızca gerçek bir cari kaydıyla (id'li nesne) çalışmalı; aksi halde
// kanal rozetleri yanlışlıkla "eksik" görünür ve gönderim hatalı id taşır.
const cari = computed(() => {
  const c = seciliCari.value
  return c && typeof c === 'object' && c.id != null ? c : null
})

const eposta = computed(() => (cari.value?.email || '').trim())
// Cari kartinda gosterilecek telefon: once kayitli telefon, yoksa yetkili telefon.
const telefon = computed(() => {
  const c = cari.value
  if (!c) return ''
  return (c.telefon && c.telefon.trim()) || (c.yetkiliTelefon && c.yetkiliTelefon.trim()) || ''
})
const adresMetni = computed(() => {
  const c = cari.value
  if (!c) return ''
  return [c.adres, c.il].filter(Boolean).join(', ')
})

const basHarfler = computed(() => {
  const ad = (cari.value?.ad || '').trim()
  if (!ad) return '?'
  return ad
    .split(/\s+/)
    .slice(0, 2)
    .map((k) => k.charAt(0).toUpperCase())
    .join('')
})

const mesajVar = computed(() => (mesaj.value || '').trim().length > 0)
const karakterSayisi = computed(() => (mesaj.value || '').length)
const konuBos = computed(() => (konu.value || '').trim().length === 0)
const konuGosterim = computed(() => (konuBos.value ? t('iletisim.konuYok') : konu.value))

// Kanal rozetleri: cari seçilmeden "hazır/eksik" iddiası yanıltıcı olur.
const rozetDurumu = (hazir) => {
  if (!cari.value) return { sinif: 'kanal-rozet--notr', metin: t('iletisim.kanalSecilmedi') }
  return hazir
    ? { sinif: 'kanal-rozet--hazir', metin: t('iletisim.kanalHazir') }
    : { sinif: 'kanal-rozet--eksik', metin: t('iletisim.kanalEksik') }
}
const epostaRozet = computed(() => rozetDurumu(!!eposta.value))
const telefonRozet = computed(() => rozetDurumu(!!telefon.value))

// Butonların neden pasif olduğunu tek yerde, kısa cümlelerle topla.
const mailEngel = computed(() => {
  if (!cari.value) return t('iletisim.cariSeciniz')
  if (!eposta.value) return t('iletisim.eksikEposta')
  if (!mesajVar.value) return t('iletisim.mesajBos')
  return ''
})
const waEngel = computed(() => {
  if (!cari.value) return t('iletisim.cariSeciniz')
  if (!telefon.value) return t('iletisim.eksikTelefon')
  if (!mesajVar.value) return t('iletisim.mesajBos')
  return ''
})
const engeller = computed(() => {
  const liste = []
  if (!cari.value) liste.push(t('iletisim.cariSeciniz'))
  else {
    if (mailEngel.value) liste.push(mailEngel.value)
    if (waEngel.value) liste.push(waEngel.value)
  }
  if (mesajVar.value === false) liste.push(t('iletisim.mesajBos'))
  return [...new Set(liste)]
})
const engellerVar = computed(() => engeller.value.length > 0)

const saatBicimi = computed(
  () => new Intl.DateTimeFormat(locale.value === 'en' ? 'en-GB' : 'tr-TR', { hour: '2-digit', minute: '2-digit' })
)
const sonGonderimBilgi = computed(() => {
  const s = sonGonderim.value
  if (!s) return null
  return {
    kanal: s.tip === 'mail' ? t('iletisim.kanalEposta') : t('iletisim.kanalWhatsapp'),
    saat: saatBicimi.value.format(s.zaman)
  }
})

const onizlemeVar = computed(() => !!cari.value && mesajVar.value)

const sekmeler = computed(() => [
  {
    id: 'mail',
    etiket: t('iletisim.kanalEposta'),
    uzunEtiket: t('iletisim.mailOnizleme'),
    ikon: 'pi pi-envelope'
  },
  {
    id: 'whatsapp',
    etiket: t('iletisim.kanalWhatsapp'),
    uzunEtiket: t('iletisim.whatsappOnizleme'),
    ikon: 'pi pi-whatsapp'
  }
])

const sekmeTusla = (olay) => {
  const tusler = ['ArrowLeft', 'ArrowRight', 'Home', 'End']
  if (!tusler.includes(olay.key)) return
  olay.preventDefault()
  const idler = sekmeler.value.map((s) => s.id)
  const simdiki = idler.indexOf(aktifSekme.value)
  let sonraki = simdiki
  if (olay.key === 'ArrowRight') sonraki = (simdiki + 1) % idler.length
  else if (olay.key === 'ArrowLeft') sonraki = (simdiki - 1 + idler.length) % idler.length
  else if (olay.key === 'Home') sonraki = 0
  else sonraki = idler.length - 1
  aktifSekme.value = idler[sonraki]
  nextTick(() => {
    const dugme = document.getElementById(`onizleme-sekme-${idler[sonraki]}`)
    if (dugme) dugme.focus()
  })
}

const sablonlar = computed(() => [
  {
    tip: 'odeme',
    ikon: 'pi pi-clock',
    etiket: t('iletisim.sablonOdeme'),
    konu: t('iletisim.sablonOdemeKonu'),
    mesaj: t('iletisim.sablonOdemeMesaj', { ad: cari.value?.ad || '' })
  },
  {
    tip: 'bilgi',
    ikon: 'pi pi-info-circle',
    etiket: t('iletisim.sablonBilgi'),
    konu: t('iletisim.sablonBilgiKonu'),
    mesaj: t('iletisim.sablonBilgiMesaj', { ad: cari.value?.ad || '' })
  },
  {
    tip: 'tesekkur',
    ikon: 'pi pi-check-circle',
    etiket: t('iletisim.sablonTesekkur'),
    konu: t('iletisim.sablonTesekkurKonu'),
    mesaj: t('iletisim.sablonTesekkurMesaj', { ad: cari.value?.ad || '' })
  }
])

const sablonUygula = (s) => {
  konu.value = s.konu
  mesaj.value = s.mesaj
}

// WhatsApp'a gonderilecek metin. KOK NEDEN DUZELTMESI: once yalnizca cariId
// gonderiliyordu ve backend ciplak `https://wa.me/<no>` donuyordu; konu/mesaj
// hic eklenmedigi icin WhatsApp BOS mesaj kutusu aciyordu.
const whatsappMetni = computed(() => {
  const k = (konu.value || '').trim()
  const m = (mesaj.value || '').trim()
  return [k ? `*${k}*` : '', m].filter(Boolean).join('\n\n')
})

const mailGonder = async () => {
  if (mailEngel.value) return
  gonderiliyor.value = true
  durum.value = null
  try {
    await iletisimAPI.mailGonder({
      cariHesapId: cari.value.id,
      konu: konu.value,
      mesaj: mesaj.value
    })
    toastBildirim.basarili(t('iletisim.gonderildi'))
    durum.value = { tip: 'ok', metin: t('iletisim.gonderimBasarili') }
    sonGonderim.value = { tip: 'mail', zaman: new Date() }
    mesaj.value = ''
    konu.value = ''
  } catch (e) {
    const metin = e?.response?.data?.message || t('iletisim.gonderimHatasi')
    toastBildirim.hata(metin)
    durum.value = { tip: 'hata', metin }
  } finally {
    gonderiliyor.value = false
  }
}

const whatsappAc = async () => {
  if (waEngel.value) return
  waYukleniyor.value = true
  durum.value = null
  try {
    const r = await iletisimAPI.whatsapp(cari.value.id)
    const link = r?.data?.link
    if (link) {
      // Konu + mesaji `?text=` olarak ekle (wa.me destekli format).
      const metin = whatsappMetni.value
      const url = metin ? `${link}${link.includes('?') ? '&' : '?'}text=${encodeURIComponent(metin)}` : link
      window.open(url, '_blank', 'noopener')
      durum.value = { tip: 'ok', metin: t('iletisim.whatsappAcildi') }
      sonGonderim.value = { tip: 'whatsapp', zaman: new Date() }
    } else {
      durum.value = { tip: 'hata', metin: t('iletisim.gonderimHatasi') }
    }
  } catch (e) {
    const metin = e?.response?.data?.message || t('iletisim.gonderimHatasi')
    toastBildirim.hata(metin)
    durum.value = { tip: 'hata', metin }
  } finally {
    waYukleniyor.value = false
  }
}
</script>

<style scoped>
.iletisim-page {
  padding: 0;
  min-width: 0;
}

/* --- Izgara: <768 tek kolon, 768–1279 iki kolon (önizleme altta), ≥1280 üç kolon --- */
.masa {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  grid-template-areas:
    'cari'
    'besteci'
    'onizleme';
  gap: var(--space-6);
  align-items: stretch;
  min-width: 0;
}
.masa-panel--cari {
  grid-area: cari;
}
.masa-panel--besteci {
  grid-area: besteci;
}
.masa-panel--onizleme {
  grid-area: onizleme;
}

.masa-panel {
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.masa-panel :deep(.p-card-body) {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: var(--space-6);
  min-width: 0;
}
.masa-panel :deep(.p-card-content) {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
  gap: var(--space-5);
  padding: 0;
  min-width: 0;
}

.panel-basli {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}
.panel-basli i {
  color: var(--accent-text);
  font-size: var(--font-lg);
  flex-shrink: 0;
}
.panel-basli-metin {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.01em;
  color: var(--text-primary);
  min-width: 0;
}
.alt-baslik {
  margin: 0;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  text-transform: uppercase;
  letter-spacing: 0.06em;
  color: var(--text-muted);
}

/* --- Form alanları --- */
.form-group {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.alan-etiket {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  color: var(--text-secondary);
}
.alan-ek {
  font-size: var(--font-xs);
  font-weight: var(--weight-medium);
  color: var(--text-muted);
}
.alan-ipucu {
  font-size: var(--font-xs);
  line-height: 1.45;
  color: var(--text-muted);
}
.w-full {
  width: 100% !important;
}
/* AutoComplete kökü tam genişlik alsa da iç input dar kalıyordu. */
.masa-panel :deep(.p-autocomplete) {
  width: 100%;
}
.masa-panel :deep(.p-autocomplete-input) {
  width: 100%;
}

/* --- Cari künyesi --- */
.cari-ozet {
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: var(--space-5);
  background: var(--bg-secondary);
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  min-width: 0;
}
.cari-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  min-width: 0;
}
.cari-avatar {
  width: var(--cip-yukseklik-dokunma);
  height: var(--cip-yukseklik-dokunma);
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-lg);
  font-weight: var(--weight-bold);
  color: var(--accent-contrast);
  background: var(--accent);
  flex-shrink: 0;
}
.cari-baslik-metin {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.cari-baslik-metin strong {
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.cari-baslik-metin small {
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.cari-bilgi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.cari-bilgi-satir {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  font-size: var(--font-md);
  line-height: 1.45;
  color: var(--text-secondary);
  min-width: 0;
}
.cari-bilgi-satir i {
  color: var(--text-muted);
  font-size: var(--font-sm);
  margin-top: var(--space-1);
  flex-shrink: 0;
}
.cari-bilgi-satir span:last-child {
  overflow-wrap: anywhere;
  min-width: 0;
}
.veri-yok {
  color: var(--text-muted);
  font-style: italic;
}

/* --- Kanal durumu --- */
.kanal-grubu {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  border-top: 1px solid var(--border);
  padding-top: var(--space-5);
}
.kanal-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.kanal-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  min-width: 0;
}
.kanal-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--cip-yukseklik-sm);
  height: var(--cip-yukseklik-sm);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--text-secondary);
  flex-shrink: 0;
}
.kanal-govde {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
  flex: 1 1 auto;
}
.kanal-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  color: var(--text-primary);
}
.kanal-neden {
  font-size: var(--font-xs);
  line-height: 1.4;
  color: var(--text-muted);
  overflow-wrap: anywhere;
}
.kanal-rozet {
  display: inline-flex;
  align-items: center;
  padding: 2px var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
  flex-shrink: 0;
}
.kanal-rozet--hazir {
  color: var(--success-text);
  background: var(--success-soft);
  border-color: var(--success-border);
}
.kanal-rozet--eksik {
  color: var(--warning-text);
  background: var(--warning-soft);
  border-color: var(--warning-border);
}
.kanal-rozet--notr {
  color: var(--text-muted);
  background: var(--bg-muted);
  border-color: var(--border);
}

/* --- Son gönderim --- */
.son-gonderim {
  margin-top: auto;
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  border-top: 1px solid var(--border);
  padding-top: var(--space-5);
}
.son-gonderim-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  min-width: 0;
}
.son-gonderim-kanal {
  display: inline-flex;
  align-items: center;
  padding: 2px var(--space-3);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-pill);
  background: var(--info-soft);
  color: var(--info-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.son-gonderim-zaman {
  font-size: var(--font-md);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.son-gonderim-bos {
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.45;
  color: var(--text-muted);
}

/* --- Öneri satırı --- */
.cari-opsiyon {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  line-height: 1.3;
}
.cari-opsiyon-ad {
  font-weight: var(--weight-semibold);
}
.cari-opsiyon-alt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}

/* --- Besteci --- */
.sablon-alani {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.sablon-ust {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.sablon-ipucu {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.sablon-cipler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}
.sablon-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--cip-yukseklik-dokunma);
  padding: 0 var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    background-color var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}
.sablon-cip:hover {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}
.sablon-cip:focus-visible {
  outline: 2px solid var(--accent-text);
  outline-offset: 2px;
}
.mesaj-alt {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.karakter-sayaci {
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.iletisim-eylemler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
}
.iletisim-eylemler :deep(.p-button) {
  min-height: var(--cip-yukseklik-dokunma);
}
.iletisim-eylemler :deep(.p-button:focus-visible) {
  outline: 2px solid var(--accent-text);
  outline-offset: 2px;
}
.engel-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-xs);
  line-height: 1.5;
  color: var(--text-muted);
}
.engel-satir {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
}
.engel-satir i {
  font-size: var(--font-sm);
  margin-top: 1px;
  flex-shrink: 0;
}
.durum-serit {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.45;
}
.durum-serit--ok {
  color: var(--success-text);
}
.durum-serit--hata {
  color: var(--danger-text);
}
.ipucu {
  display: block;
  font-size: var(--font-xs);
  line-height: 1.5;
  color: var(--text-muted);
}

/* --- Önizleme --- */
.onizleme-sekmeler {
  display: flex;
  gap: var(--space-1);
  padding: var(--space-1);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
}
.onizleme-sekme {
  flex: 1 1 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  min-height: var(--cip-yukseklik-dokunma);
  padding: 0 var(--space-4);
  border: 1px solid transparent;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  cursor: pointer;
  transition:
    background-color var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard);
}
.onizleme-sekme--aktif {
  background: var(--bg-card);
  border-color: var(--border);
  color: var(--text-primary);
}
.onizleme-sekme:focus-visible {
  outline: 2px solid var(--accent-text);
  outline-offset: 2px;
}
.onizleme-yuzey {
  flex: 1 1 auto;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  min-width: 0;
  min-height: 220px;
  padding: var(--space-5);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  overflow-wrap: anywhere;
}
/* Boş durum yüzeyin ortasında kalsın; dolu önizleme üstten aksın. */
.onizleme-yuzey :deep(.empty-state) {
  margin: auto;
}
.onizleme-yuzey:focus-visible {
  outline: 2px solid var(--accent-text);
  outline-offset: 2px;
}

/* Mail görünümü */
.mail-onizleme {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  align-self: stretch;
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  box-shadow: var(--shadow-kart);
  min-width: 0;
}
.mail-alan {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  min-width: 0;
}
.mail-alan-etiket {
  font-weight: var(--weight-semibold);
  text-transform: uppercase;
  letter-spacing: 0.06em;
}
.mail-alan span:last-child {
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.mail-konu {
  margin: 0;
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--border);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  line-height: 1.35;
  letter-spacing: -0.01em;
  color: var(--text-primary);
}
.mail-konu--bos {
  color: var(--text-muted);
  font-weight: var(--weight-medium);
  font-style: italic;
}
.mail-govde {
  margin: 0;
  font-size: var(--font-lg);
  line-height: 1.6;
  color: var(--text-secondary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

/* WhatsApp görünümü */
.wa-onizleme {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  align-self: stretch;
}
.wa-balon {
  align-self: flex-start;
  max-width: 100%;
  padding: var(--space-4) var(--space-5);
  border: 1px solid var(--success-border);
  border-radius: var(--radius-lg);
  border-bottom-left-radius: var(--radius-xs);
  background: var(--success-soft);
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.wa-balon-konu {
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-bold);
  line-height: 1.4;
  color: var(--text-primary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.wa-balon-govde {
  margin: 0;
  font-size: var(--font-lg);
  line-height: 1.6;
  color: var(--text-primary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

/* --- Kırılma noktaları --- */
@media (min-width: 768px) {
  .masa {
    grid-template-columns: minmax(0, 340px) minmax(0, 1fr);
    grid-template-areas:
      'cari besteci'
      'onizleme onizleme';
  }
}
@media (min-width: 1280px) {
  .masa {
    grid-template-columns: minmax(260px, 320px) minmax(0, 1fr) minmax(260px, 320px);
    grid-template-areas: 'cari besteci onizleme';
  }
}

@media (prefers-reduced-motion: reduce) {
  .sablon-cip,
  .onizleme-sekme {
    transition: none;
  }
}
</style>
