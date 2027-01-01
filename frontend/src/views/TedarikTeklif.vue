<template>
  <div
    class="tt-sayfa"
    data-test="tt-sayfa"
  >
    <div class="tt-kart">
      <div class="tt-marka">
        <i
          class="pi pi-cart-plus"
          aria-hidden="true"
        />
        <span>{{ t('tedarik.teklif.marka') }}</span>
      </div>

      <!-- Yukleniyor -->
      <div
        v-if="yukleniyor"
        class="tt-durum"
        role="status"
        aria-live="polite"
        data-test="tt-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner tt-durum-ikon"
          aria-hidden="true"
        />
        <p class="tt-durum-metin">
          {{ t('tedarik.teklif.yukleniyor') }}
        </p>
      </div>

      <!-- Gecersiz token -->
      <div
        v-else-if="gecersiz"
        class="tt-durum"
        role="alert"
        data-test="tt-gecersiz"
      >
        <i
          class="pi pi-exclamation-triangle tt-durum-ikon tt-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h1 class="tt-baslik">
          {{ t('tedarik.teklif.gecersizBaslik') }}
        </h1>
        <p class="tt-durum-metin">
          {{ t('tedarik.teklif.gecersizMesaj') }}
        </p>
      </div>

      <!-- Yukleme hatasi -->
      <div
        v-else-if="hataYukleme"
        class="tt-durum"
        role="alert"
        data-test="tt-hata"
      >
        <i
          class="pi pi-exclamation-triangle tt-durum-ikon tt-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h1 class="tt-baslik">
          {{ t('tedarik.teklif.hataBaslik') }}
        </h1>
        <p class="tt-durum-metin">
          {{ hataYukleme }}
        </p>
        <Button
          :label="t('tedarik.teklif.tekrarDene')"
          icon="pi pi-refresh"
          outlined
          data-test="tt-tekrar-dene"
          @click="yukle"
        />
      </div>

      <template v-else-if="veri">
        <header class="tt-ust">
          <p class="tt-ust-etiket">
            {{ t('tedarik.teklif.baslik') }}
          </p>
          <h1 class="tt-baslik">
            {{ veri.rfq?.baslik || t('tedarik.teklif.baslik') }}
          </h1>
          <p
            v-if="veri.rfq?.aciklama"
            class="tt-aciklama"
          >
            {{ veri.rfq.aciklama }}
          </p>
          <dl class="tt-ust-meta">
            <div>
              <dt>{{ t('tedarik.teklif.tedarikci') }}</dt>
              <dd data-test="tt-tedarikci">
                {{ veri.tedarikci?.cariAd || '-' }}
              </dd>
            </div>
            <div v-if="veri.rfq?.sonTeklifTarihi">
              <dt>{{ t('tedarik.teklif.sonTeklifTarihi') }}</dt>
              <dd
                class="tt-tarih"
                data-test="tt-son-tarih"
              >
                {{ formatTarihSaat(veri.rfq.sonTeklifTarihi) }}
              </dd>
            </div>
          </dl>
        </header>

        <div
          v-if="veri.durumMesaji"
          class="tt-bilgi"
          role="status"
          data-test="tt-durum-mesaji"
        >
          <i
            class="pi pi-info-circle"
            aria-hidden="true"
          />
          <span>{{ veri.durumMesaji }}</span>
        </div>

        <!-- Basarili gonderim -->
        <section
          v-if="basarili"
          class="tt-basarili"
          role="status"
          data-test="tt-basarili"
        >
          <i
            class="pi pi-check-circle tt-basarili-ikon"
            aria-hidden="true"
          />
          <h2 class="tt-basari-baslik">
            {{ t('tedarik.teklif.basariBaslik') }}
          </h2>
          <p class="tt-basari-metin">
            {{ t('tedarik.teklif.basariMesaj') }}
          </p>
          <dl class="tt-ozet">
            <div>
              <dt>{{ t('tedarik.teklif.teklifNo') }}</dt>
              <dd data-test="tt-basarili-teklif-id">
                {{ basarili.teklifId ?? '-' }}
              </dd>
            </div>
            <div>
              <dt>{{ t('tedarik.teklif.genelToplam') }}</dt>
              <dd data-test="tt-basarili-toplam">
                {{ formatPara(basarili.genelToplam, basarili.paraBirimi) }}
              </dd>
            </div>
          </dl>
          <Button
            v-if="veri.teklifVerilebilir"
            :label="t('tedarik.teklif.guncelle')"
            icon="pi pi-pencil"
            outlined
            data-test="tt-guncelle"
            @click="basarili = null"
          />
        </section>

        <!-- Teklif formu -->
        <form
          v-else-if="veri.teklifVerilebilir"
          class="tt-form"
          novalidate
          data-test="tt-form"
          @submit.prevent="gonder"
        >
          <h2 class="tt-alt-baslik">
            {{ t('tedarik.teklif.kalemler') }}
          </h2>

          <div class="tt-kalem-listesi">
            <article
              v-for="kalem in form.kalemler"
              :key="kalem.rfqKalemId"
              class="tt-kalem"
              :data-test="`tt-kalem-${kalem.rfqKalemId}`"
            >
              <header class="tt-kalem-ust">
                <strong class="tt-kalem-ad">{{ kalem.aciklama || '-' }}</strong>
                <span class="tt-kalem-miktar">
                  {{ t('tedarik.teklif.miktar') }}: {{ formatSayi(kalem.miktar) }} {{ kalem.birim || '' }}
                </span>
                <span
                  v-if="kalem.hedefFiyat != null"
                  class="tt-kalem-hedef"
                >
                  {{ t('tedarik.teklif.hedefFiyat') }}: {{ formatPara(kalem.hedefFiyat, form.paraBirimi) }}
                </span>
              </header>

              <div class="tt-kalem-grid">
                <div class="tt-alan">
                  <label
                    class="tt-etiket"
                    :for="`tt-fiyat-${kalem.rfqKalemId}`"
                  >{{ t('tedarik.teklif.birimFiyat') }}</label>
                  <InputNumber
                    v-model="kalem.birimFiyat"
                    :input-id="`tt-fiyat-${kalem.rfqKalemId}`"
                    :aria-label="`${t('tedarik.teklif.birimFiyat')} - ${kalem.aciklama || ''}`"
                    :min="0"
                    :max-fraction-digits="2"
                    :placeholder="t('tedarik.teklif.birimFiyat')"
                    class="w-full"
                    :data-test="`tt-fiyat-${kalem.rfqKalemId}`"
                  />
                </div>
                <div class="tt-alan">
                  <label
                    class="tt-etiket"
                    :for="`tt-kdv-${kalem.rfqKalemId}`"
                  >{{ t('tedarik.teklif.kdv') }}</label>
                  <Select
                    v-model="kalem.kdvOrani"
                    :input-id="`tt-kdv-${kalem.rfqKalemId}`"
                    :aria-label="`${t('tedarik.teklif.kdv')} - ${kalem.aciklama || ''}`"
                    :options="kdvSecenekleri"
                    option-label="label"
                    option-value="value"
                    class="w-full"
                    :data-test="`tt-kdv-${kalem.rfqKalemId}`"
                  />
                </div>
                <div class="tt-alan">
                  <label
                    class="tt-etiket"
                    :for="`tt-marka-${kalem.rfqKalemId}`"
                  >{{ t('tedarik.teklif.markaModel') }}</label>
                  <InputText
                    :id="`tt-marka-${kalem.rfqKalemId}`"
                    v-model="kalem.markaModel"
                    class="w-full"
                    :aria-label="`${t('tedarik.teklif.markaModel')} - ${kalem.aciklama || ''}`"
                    :placeholder="t('tedarik.teklif.markaModel')"
                    :data-test="`tt-marka-${kalem.rfqKalemId}`"
                  />
                </div>
                <div class="tt-alan">
                  <label
                    class="tt-etiket"
                    :for="`tt-kalem-teslim-${kalem.rfqKalemId}`"
                  >{{ t('tedarik.teklif.teslimGun') }}</label>
                  <InputNumber
                    v-model="kalem.teslimSuresiGun"
                    :input-id="`tt-kalem-teslim-${kalem.rfqKalemId}`"
                    :aria-label="`${t('tedarik.teklif.teslimGun')} - ${kalem.aciklama || ''}`"
                    :min="0"
                    :min-fraction-digits="0"
                    :placeholder="t('tedarik.teklif.teslimGun')"
                    class="w-full"
                    :data-test="`tt-kalem-teslim-${kalem.rfqKalemId}`"
                  />
                </div>
              </div>

              <p class="tt-kalem-toplam">
                <span>{{ t('tedarik.teklif.satirToplam') }}</span>
                <strong :data-test="`tt-satir-toplam-${kalem.rfqKalemId}`">
                  {{ formatPara(satirToplam(kalem), form.paraBirimi) }}
                </strong>
              </p>
            </article>
          </div>

          <div class="tt-kalem-grid tt-kalem-grid--ust">
            <div class="tt-alan">
              <label
                class="tt-etiket"
                for="tt-para-birimi"
              >{{ t('tedarik.paraBirimi') }}</label>
              <Select
                v-model="form.paraBirimi"
                input-id="tt-para-birimi"
                :aria-label="t('tedarik.paraBirimi')"
                :options="paraBirimiSecenekleri"
                option-label="label"
                option-value="value"
                class="w-full"
                data-test="tt-para-birimi"
              />
            </div>
            <div class="tt-alan">
              <label
                class="tt-etiket"
                for="tt-gecerlilik"
              >{{ t('tedarik.teklif.gecerlilik') }}</label>
              <AppDatePicker
                id="tt-gecerlilik"
                v-model="form.gecerlilikTarihi"
                class="w-full"
                :aria-label="t('tedarik.teklif.gecerlilik')"
                data-test="tt-gecerlilik"
              />
            </div>
            <div class="tt-alan">
              <label
                class="tt-etiket"
                for="tt-teslim-gun"
              >{{ t('tedarik.teklif.teslimSuresi') }}</label>
              <InputNumber
                v-model="form.teslimSuresiGun"
                input-id="tt-teslim-gun"
                :aria-label="t('tedarik.teklif.teslimSuresi')"
                :min="0"
                :min-fraction-digits="0"
                class="w-full"
                data-test="tt-teslim-gun"
              />
            </div>
          </div>

          <div class="tt-alan">
            <label
              class="tt-etiket"
              for="tt-notlar"
            >{{ t('tedarik.teklif.notlar') }}</label>
            <Textarea
              id="tt-notlar"
              v-model="form.notlar"
              rows="3"
              class="w-full"
              :aria-label="t('tedarik.teklif.notlar')"
              data-test="tt-notlar"
            />
          </div>

          <div class="tt-toplam">
            <span>{{ t('tedarik.teklif.genelToplam') }}</span>
            <strong data-test="tt-genel-toplam">{{ formatPara(genelToplam, form.paraBirimi) }}</strong>
          </div>

          <p
            v-if="hataGonderim"
            class="tt-hata-metin"
            role="alert"
            data-test="tt-hata-metin"
          >
            {{ hataGonderim }}
          </p>

          <Button
            type="submit"
            :label="t('tedarik.teklif.gonder')"
            icon="pi pi-send"
            :loading="gonderiliyor"
            data-test="tt-gonder"
          />
        </form>

        <!-- Teklif verilemiyor: ozet -->
        <template v-else>
          <section
            class="tt-bolum"
            :aria-label="t('tedarik.teklif.kalemOzet')"
          >
            <h2 class="tt-alt-baslik">
              {{ t('tedarik.teklif.kalemOzet') }}
            </h2>
            <ul
              class="tt-ozet-listesi"
              data-test="tt-kalem-ozet"
            >
              <li
                v-for="kalem in kalemler"
                :key="kalem.id"
                class="tt-ozet-satir"
              >
                <span class="tt-ozet-ad">{{ kalem.aciklama || '-' }}</span>
                <span class="tt-ozet-deger">
                  {{ formatSayi(kalem.miktar) }} {{ kalem.birim || '' }}
                  <template v-if="kalem.hedefFiyat != null">
                    · {{ t('tedarik.teklif.hedefFiyat') }}: {{ formatPara(kalem.hedefFiyat, 'TRY') }}
                  </template>
                </span>
              </li>
            </ul>
          </section>

          <section
            v-if="teklif"
            class="tt-bolum"
            :aria-label="t('tedarik.teklif.mevcutTeklif')"
            data-test="tt-mevcut-teklif"
          >
            <h2 class="tt-alt-baslik">
              {{ t('tedarik.teklif.mevcutTeklif') }}
            </h2>
            <dl class="tt-ozet">
              <div>
                <dt>{{ t('tedarik.teklif.genelToplam') }}</dt>
                <dd>{{ formatPara(teklif.genelToplam, teklif.paraBirimi || 'TRY') }}</dd>
              </div>
              <div v-if="teklif.teslimSuresiGun != null">
                <dt>{{ t('tedarik.teklif.teslimSuresi') }}</dt>
                <dd>{{ teklif.teslimSuresiGun }}</dd>
              </div>
              <div v-if="teklif.gecerlilikTarihi">
                <dt>{{ t('tedarik.teklif.gecerlilik') }}</dt>
                <dd>{{ formatTarih(teklif.gecerlilikTarihi) }}</dd>
              </div>
              <div
                v-if="teklif.notlar"
                class="tt-ozet-genis"
              >
                <dt>{{ t('tedarik.teklif.notlar') }}</dt>
                <dd>{{ teklif.notlar }}</dd>
              </div>
            </dl>
          </section>
        </template>
      </template>

      <p class="tt-alt-bilgi">
        {{ t('tedarik.teklif.altBilgi') }}
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Textarea from 'primevue/textarea'
import Select from 'primevue/select'
import InputNumber from 'primevue/inputnumber'
import AppDatePicker from '../components/form/AppDatePicker.vue'
import { tedarikAPI } from '../api/index.js'
import { formatPara, formatSayi, formatTarih, formatTarihSaat } from '../utils/format.js'

const { t } = useI18n()
const route = useRoute()

const token = computed(() => String(route?.params?.token || ''))
const yukleniyor = ref(true)
const gecersiz = ref(false)
const hataYukleme = ref('')
const veri = ref(null)
const basarili = ref(null)
const gonderiliyor = ref(false)
const hataGonderim = ref('')

const PARA_BIRIMLERI = ['TRY', 'USD', 'EUR']
const KDV_ORANLARI = [0, 1, 10, 20]
const paraBirimiSecenekleri = PARA_BIRIMLERI.map((p) => ({ value: p, label: p }))
const kdvSecenekleri = KDV_ORANLARI.map((k) => ({ value: k, label: `%${k}` }))

const form = reactive({
  paraBirimi: 'TRY',
  gecerlilikTarihi: '',
  teslimSuresiGun: null,
  notlar: '',
  kalemler: []
})

const kalemler = computed(() =>
  Array.isArray(veri.value?.kalemler) ? veri.value.kalemler : []
)
const teklif = computed(() => veri.value?.teklif || null)

const hataMetni = (hata, varsayilan) => hata?.response?.data?.message || varsayilan

const formuHazirla = (v) => {
  const mevcutTeklif = v?.teklif || null
  const mevcutKalemler = Array.isArray(mevcutTeklif?.kalemler) ? mevcutTeklif.kalemler : []
  Object.assign(form, {
    paraBirimi: mevcutTeklif?.paraBirimi || 'TRY',
    gecerlilikTarihi: mevcutTeklif?.gecerlilikTarihi
      ? String(mevcutTeklif.gecerlilikTarihi).slice(0, 10)
      : '',
    teslimSuresiGun: mevcutTeklif?.teslimSuresiGun ?? null,
    notlar: mevcutTeklif?.notlar || '',
    kalemler: (Array.isArray(v?.kalemler) ? v.kalemler : []).map((k) => {
      const mevcut = mevcutKalemler.find((mk) => mk.rfqKalemId === k.id) || null
      return {
        rfqKalemId: k.id,
        aciklama: k.aciklama || '',
        miktar: Number(k.miktar) || 0,
        birim: k.birim || '',
        hedefFiyat: k.hedefFiyat ?? null,
        birimFiyat: mevcut?.birimFiyat ?? null,
        kdvOrani: mevcut?.kdvOrani != null ? Number(mevcut.kdvOrani) : 20,
        markaModel: mevcut?.markaModel || '',
        teslimSuresiGun: mevcut?.teslimSuresiGun ?? null
      }
    })
  })
}

const yukle = async () => {
  if (!token.value) {
    yukleniyor.value = false
    gecersiz.value = true
    return
  }
  yukleniyor.value = true
  gecersiz.value = false
  hataYukleme.value = ''
  basarili.value = null
  try {
    const res = await tedarikAPI.publicTeklif(token.value)
    veri.value = res?.data || null
    if (!veri.value?.rfq) {
      yukleniyor.value = false
      gecersiz.value = true
      return
    }
    formuHazirla(veri.value)
  } catch (e) {
    const durum = e?.response?.status
    if (durum === 400 || durum === 404) gecersiz.value = true
    else hataYukleme.value = hataMetni(e, t('tedarik.teklif.hataMesaj'))
  } finally {
    yukleniyor.value = false
  }
}

const satirToplam = (kalem) => {
  const fiyat = Number(kalem?.birimFiyat)
  if (kalem?.birimFiyat === null || kalem?.birimFiyat === '' || !Number.isFinite(fiyat) || fiyat < 0) return 0
  const miktar = Number(kalem?.miktar) || 0
  const kdv = Number(kalem?.kdvOrani) || 0
  return miktar * fiyat * (1 + kdv / 100)
}

const genelToplam = computed(() =>
  form.kalemler.reduce((toplam, kalem) => toplam + satirToplam(kalem), 0)
)

const gonder = async () => {
  if (gonderiliyor.value) return
  hataGonderim.value = ''
  const gecersizKalem = form.kalemler.some((kalem) => {
    if (kalem.birimFiyat === null || kalem.birimFiyat === '' || kalem.birimFiyat === undefined) return true
    const fiyat = Number(kalem.birimFiyat)
    return !Number.isFinite(fiyat) || fiyat < 0
  })
  if (!form.kalemler.length || gecersizKalem) {
    hataGonderim.value = t('tedarik.teklif.fiyatZorunlu')
    return
  }
  const govde = {
    paraBirimi: form.paraBirimi || 'TRY',
    gecerlilikTarihi: form.gecerlilikTarihi || null,
    teslimSuresiGun:
      form.teslimSuresiGun == null || form.teslimSuresiGun === '' ? null : Number(form.teslimSuresiGun),
    notlar: String(form.notlar || '').trim() || null,
    kalemler: form.kalemler.map((kalem) => ({
      rfqKalemId: kalem.rfqKalemId,
      birimFiyat: Number(kalem.birimFiyat),
      kdvOrani: Number(kalem.kdvOrani ?? 0),
      markaModel: String(kalem.markaModel || '').trim() || null,
      teslimSuresiGun:
        kalem.teslimSuresiGun == null || kalem.teslimSuresiGun === ''
          ? null
          : Number(kalem.teslimSuresiGun)
    }))
  }

  gonderiliyor.value = true
  try {
    const res = await tedarikAPI.publicTeklifGonder(token.value, govde)
    const donen = res?.data || {}
    basarili.value = {
      teklifId: donen.teklifId ?? teklif.value?.id ?? null,
      genelToplam: donen.genelToplam ?? genelToplam.value,
      paraBirimi: govde.paraBirimi,
      durum: donen.durum || 'VERILDI'
    }
  } catch (e) {
    if (e?.response?.status === 404) {
      gecersiz.value = true
      return
    }
    hataGonderim.value = hataMetni(e, t('tedarik.teklif.gonderilemedi'))
  } finally {
    gonderiliyor.value = false
  }
}

onMounted(yukle)
</script>

<style scoped>
.tt-sayfa {
  min-height: 100vh;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: var(--space-8) var(--space-4) calc(var(--space-8) + env(safe-area-inset-bottom, 0px));
  background: var(--bg-primary);
  color: var(--text-primary);
  box-sizing: border-box;
}
.tt-kart {
  width: 100%;
  max-width: 760px;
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
.tt-marka {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.tt-durum {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-6) var(--space-2);
  text-align: center;
}
.tt-durum-ikon {
  font-size: var(--font-48);
  color: var(--text-muted);
  line-height: 1;
}
.tt-durum-ikon--uyari {
  color: var(--warning);
}
.tt-durum-metin {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--text-secondary);
  line-height: 1.55;
  max-width: 44ch;
}
.tt-ust {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.tt-ust-etiket {
  margin: 0;
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.tt-baslik {
  margin: 0;
  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.02em;
  line-height: 1.25;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.tt-aciklama {
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.6;
  color: var(--text-secondary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.tt-ust-meta {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin: var(--space-2) 0 0;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.tt-ust-meta dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.tt-ust-meta dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.tt-tarih {
  font-variant-numeric: tabular-nums;
}
.tt-bilgi {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-md);
  background: var(--info-soft);
  color: var(--info-on-soft);
  font-size: var(--font-sm);
  line-height: 1.5;
}
.tt-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.tt-alt-baslik {
  margin: 0;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.tt-kalem-listesi {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.tt-kalem {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  min-width: 0;
}
.tt-kalem-ust {
  display: flex;
  align-items: baseline;
  gap: var(--space-2) var(--space-4);
  flex-wrap: wrap;
  min-width: 0;
}
.tt-kalem-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.tt-kalem-miktar,
.tt-kalem-hedef {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.tt-kalem-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
.tt-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.tt-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.tt-girdi {
  width: 100%;
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font-size: var(--font-md);
  font-family: inherit;
  box-sizing: border-box;
}
.tt-girdi:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.tt-kalem-toplam {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  margin: 0;
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.tt-kalem-toplam strong {
  font-size: var(--font-md);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}
.tt-toplam {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-md);
  background: var(--accent-soft);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.tt-toplam strong {
  font-size: var(--font-xl);
  font-variant-numeric: tabular-nums;
}
.tt-hata-metin {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--danger-text);
}
.tt-basarili {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-5) var(--space-4);
  border: 1px solid var(--success-border);
  border-radius: var(--radius-md);
  background: var(--success-soft);
  text-align: center;
}
.tt-basarili-ikon {
  font-size: var(--font-36);
  color: var(--success-text);
  line-height: 1;
}
.tt-basari-baslik {
  margin: 0;
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.tt-basari-metin {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--text-secondary);
  line-height: 1.5;
}
.tt-ozet {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  width: 100%;
  margin: 0;
  text-align: left;
}
.tt-ozet dt {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.tt-ozet dd {
  margin: var(--space-1) 0 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.tt-ozet-genis {
  grid-column: 1 / -1;
}
.tt-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.tt-ozet-listesi {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.tt-ozet-satir {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  font-size: var(--font-sm);
}
.tt-ozet-ad {
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.tt-ozet-deger {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.tt-alt-bilgi {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-align: center;
  line-height: 1.5;
}
@media (max-width: 640px) {
  .tt-sayfa {
    padding: var(--space-4) var(--space-3) calc(var(--space-6) + env(safe-area-inset-bottom, 0px));
  }
  .tt-kart {
    padding: var(--space-4);
    gap: var(--space-4);
  }
  .tt-baslik {
    font-size: var(--font-xl);
  }
  .tt-ust-meta,
  .tt-kalem-grid,
  .tt-ozet {
    grid-template-columns: 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .tt-girdi {
    transition: none;
  }
}
</style>
