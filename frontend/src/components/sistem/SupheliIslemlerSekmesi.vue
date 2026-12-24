<template>
  <div class="sm-icerik">
    <div class="sm-kpi-grid">
      <div class="sm-kpi">
        <span class="sm-kpi-etiket">{{ t('sistem.sistem__risk.ozetAcik') }}</span>
        <span class="sm-kpi-deger">{{ ozet?.acikUyari ?? '-' }}</span>
      </div>
      <div class="sm-kpi">
        <span class="sm-kpi-etiket">{{ t('sistem.sistem__risk.ozetToplam') }}</span>
        <span class="sm-kpi-deger">{{ ozet?.toplamUyari ?? '-' }}</span>
      </div>
    </div>

    <div class="sm-alt-sekmeler">
      <div
        class="sm-alt-sekmeler"
        role="tablist"
        :aria-label="t('sistem.tabs.supheli')"
      >
        <button
          v-for="alt in altSekmeler"
          :key="alt.id"
          type="button"
          role="tab"
          class="sm-alt-sekme"
          :class="{ 'sm-alt-sekme--aktif': aktifAlt === alt.id }"
          :aria-selected="aktifAlt === alt.id ? 'true' : 'false'"
          @click="aktifAlt = alt.id"
        >
          <i
            :class="alt.icon"
            aria-hidden="true"
          />
          {{ alt.label }}
        </button>
      </div>
      <Button
        :label="t('sistem.sistem__risk.tara')"
        icon="pi pi-play"
        size="small"
        :loading="taraniyor"
        @click="tara"
      />
    </div>

    <!-- UYARILAR -->
    <div
      v-if="aktifAlt === 'uyarilar'"
      class="sm-kart"
    >
      <div class="sm-filtre-aksiyonlar">
        <h2 class="sm-kart-baslik">
          {{ t('sistem.sistem__risk.uyari.uyari__baslik') }}
        </h2>
        <div class="sm-satir-grup">
          <Select
            v-model="uyariDurum"
            :options="uyariDurumSecenekleri"
            option-label="label"
            option-value="value"
            :aria-label="t('sistem.sistem__risk.uyari.uyari__durum')"
            @change="uyarilariYukle"
          />
          <Button
            icon="pi pi-refresh"
            size="small"
            text
            :aria-label="t('sistem.yenile')"
            :loading="yukleniyor"
            @click="uyarilariYukle"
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
        v-else-if="!uyarilar.length"
        class="sm-bos"
      >
        <i
          class="pi pi-shield"
          aria-hidden="true"
        />
        <span>{{ t('sistem.sistem__risk.uyari.uyari__bos') }}</span>
      </div>
      <div
        v-else
        class="sm-tablo-sarici"
      >
        <table class="sm-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('sistem.sistem__risk.uyari.uyari__seviye') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.uyari.kural') }}
              </th>
              <th scope="col">
                {{ t('sistem.baslik') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.uyari.uyari__kullanici') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.uyari.uyari__risk') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.uyari.uyari__durum') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.uyari.uyari__tarih') }}
              </th>
              <th scope="col">
                {{ t('sistem.detay') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="uyari in uyarilar"
              :key="uyari.id"
              class="sm-tablo-satir-tikla"
              :class="{ 'sm-satir-riskli': seviyeSinifi(uyari.seviye) === 'sm-rozet--kotu' }"
              @click="uyariAc(uyari)"
            >
              <td>
                <span
                  class="sm-rozet"
                  :class="seviyeSinifi(uyari.seviye)"
                >{{ seviyeEtiketi(uyari.seviye) }}</span>
              </td>
              <td>{{ uyari.kuralKodu || '-' }}</td>
              <td>{{ uyari.baslik || '-' }}</td>
              <td>{{ uyari.kullaniciAd || uyari.kullaniciId || '-' }}</td>
              <td>
                <span
                  class="sm-rozet"
                  :class="riskSinifi(uyari.riskSkoru)"
                >{{ uyari.riskSkoru ?? '-' }}</span>
              </td>
              <td>
                <span
                  class="sm-rozet"
                  :class="uyariDurumSinifi(uyari.durum)"
                >{{ uyariDurumEtiketi(uyari.durum) }}</span>
              </td>
              <td class="sm-hucre-dar">
                {{ formatTarihSaat(uyari.olusturmaTarihi) }}
              </td>
              <td>
                <Button
                  :label="t('sistem.sistem__risk.uyari.incele')"
                  size="small"
                  text
                  @click.stop="uyariAc(uyari)"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- KURALLAR -->
    <div
      v-else
      class="sm-kart"
    >
      <div class="sm-kart-ust">
        <h2 class="sm-kart-baslik">
          {{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__baslik') }}
        </h2>
        <Button
          :label="t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__yeni')"
          icon="pi pi-plus"
          size="small"
          @click="kuralYeniAc"
        />
      </div>
      <div
        v-if="!kurallar.length"
        class="sm-bos"
      >
        <span>{{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__bos') }}</span>
      </div>
      <div
        v-else
        class="sm-tablo-sarici"
      >
        <table class="sm-tablo">
          <thead>
            <tr>
              <th scope="col">
                {{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__kod') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__ad') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__seviye') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.sistem__risk__kural.esikSayi') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.sistem__risk__kural.esikTutar') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.sistem__risk__kural.pencere') }}
              </th>
              <th scope="col">
                {{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__aktif') }}
              </th>
              <th scope="col">
                {{ t('sistem.islem') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="kural in kurallar"
              :key="kural.id || kural.kod"
            >
              <td>
                <span class="sm-rozet sm-rozet--bilgi">{{ kural.kod }}</span>
              </td>
              <td>
                <div>{{ kural.ad || '-' }}</div>
                <span
                  v-if="kural.aciklama"
                  class="sm-meta-etiket"
                >{{ kural.aciklama }}</span>
              </td>
              <td>
                <span
                  class="sm-rozet"
                  :class="seviyeSinifi(kural.seviye)"
                >{{ seviyeEtiketi(kural.seviye) }}</span>
              </td>
              <td>{{ kural.esikSayi ?? '-' }}</td>
              <td>{{ kural.esikTutar ?? '-' }}</td>
              <td>{{ kural.pencereDakika ?? '-' }}</td>
              <td>
                <ToggleSwitch
                  :model-value="!!kural.aktif"
                  :aria-label="t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__aktif')"
                  @update:model-value="kuralAktifDegistir(kural)"
                />
              </td>
              <td>
                <Button
                  :label="t('sistem.duzenle')"
                  size="small"
                  text
                  @click="kuralDuzenleAc(kural)"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- UYARI DETAY -->
    <AppDialog
      v-model:visible="uyariDialog"
      :header="t('sistem.sistem__risk.uyari.uyari__detayBaslik')"
      size="lg"
    >
      <div
        v-if="seciliUyari"
        class="sm-icerik"
      >
        <div class="sm-zaman-ust">
          <div>
            <h3 class="sm-kart-baslik">
              {{ seciliUyari.baslik || seciliUyari.kuralKodu }}
            </h3>
            <span class="sm-meta-etiket">{{ formatTarihSaat(seciliUyari.olusturmaTarihi) }}</span>
          </div>
          <div class="sm-satir-grup">
            <span
              class="sm-rozet"
              :class="seviyeSinifi(seciliUyari.seviye)"
            >{{ seviyeEtiketi(seciliUyari.seviye) }}</span>
            <span
              class="sm-rozet"
              :class="riskSinifi(seciliUyari.riskSkoru)"
            >{{ seciliUyari.riskSkoru ?? '-' }}</span>
          </div>
        </div>
        <p
          v-if="seciliUyari.aciklama"
          class="sm-alt-not"
        >
          {{ seciliUyari.aciklama }}
        </p>
        <div class="sm-detay-grid">
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__risk.uyari.kural') }}</span>
            <span class="sm-meta-deger">{{ seciliUyari.kuralKodu || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__risk.uyari.uyari__kullanici') }}</span>
            <span class="sm-meta-deger">{{ seciliUyari.kullaniciAd || seciliUyari.kullaniciId || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.kaynak') }}</span>
            <span class="sm-meta-deger">{{ seciliUyari.kaynakTur || '-' }} {{ seciliUyari.kaynakId ?? '' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.audit.correlationId') }}</span>
            <span class="sm-meta-deger">{{ seciliUyari.correlationId || '-' }}</span>
          </div>
        </div>
        <div class="sm-satir-grup">
          <Button
            v-if="seciliUyari.correlationId"
            :label="t('sistem.audit.iziAc')"
            icon="pi pi-sitemap"
            size="small"
            outlined
            @click="izAc"
          />
        </div>
        <div>
          <h3 class="sm-kart-baslik">
            {{ t('sistem.sistem__risk.uyari.kanit') }}
          </h3>
          <pre class="sm-pre">{{ jsonYaz(seciliUyari.kanit) || '-' }}</pre>
        </div>
        <div class="sm-form-grid">
          <div class="sm-alan">
            <label for="uyari-durum">{{ t('sistem.sistem__risk.uyari.uyari__durum') }}</label>
            <Select
              id="uyari-durum"
              v-model="uyariForm.durum"
              :options="uyariDurumSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              :aria-label="t('sistem.sistem__risk.uyari.uyari__durum')"
            />
          </div>
          <div class="sm-alan">
            <label for="uyari-atanan">{{ t('sistem.sistem__risk.uyari.atanan') }}</label>
            <Select
              id="uyari-atanan"
              v-model="uyariForm.atananKullaniciId"
              :options="kullaniciSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              :aria-label="t('sistem.sistem__risk.uyari.atanan')"
            />
          </div>
          <div class="sm-alan sm-alan-genis">
            <label for="uyari-not">{{ t('sistem.sistem__risk.uyari.cozumNotu') }}</label>
            <Textarea
              id="uyari-not"
              v-model="uyariForm.cozumNotu"
              rows="3"
              auto-resize
              :aria-label="t('sistem.sistem__risk.uyari.cozumNotu')"
            />
          </div>
        </div>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="uyariDialog = false"
        />
        <Button
          :label="t('sistem.kaydet')"
          size="small"
          :loading="islemde"
          @click="uyariKaydet"
        />
      </template>
    </AppDialog>

    <!-- KURAL DIYALOGU -->
    <AppDialog
      v-model:visible="kuralDialog"
      :header="kuralForm.id ? t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__duzenle') : t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__yeni')"
      size="md"
    >
      <div class="sm-form-grid">
        <div class="sm-alan">
          <label for="kural-kod">{{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__kod') }}</label>
          <InputText
            id="kural-kod"
            v-model="kuralForm.kod"
            :disabled="!!kuralForm.id"
            :aria-label="t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__kod')"
          />
        </div>
        <div class="sm-alan">
          <label for="kural-ad">{{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__ad') }}</label>
          <InputText
            id="kural-ad"
            v-model="kuralForm.ad"
            :aria-label="t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__ad')"
          />
        </div>
        <div class="sm-alan">
          <label for="kural-seviye">{{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__seviye') }}</label>
          <Select
            id="kural-seviye"
            v-model="kuralForm.seviye"
            :options="seviyeSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__seviye')"
          />
        </div>
        <div class="sm-alan">
          <label for="kural-esik-sayi">{{ t('sistem.sistem__risk.sistem__risk__kural.esikSayi') }}</label>
          <InputNumber
            id="kural-esik-sayi"
            v-model="kuralForm.esikSayi"
            class="w-full"
            :aria-label="t('sistem.sistem__risk.sistem__risk__kural.esikSayi')"
          />
        </div>
        <div class="sm-alan">
          <label for="kural-esik-tutar">{{ t('sistem.sistem__risk.sistem__risk__kural.esikTutar') }}</label>
          <InputNumber
            id="kural-esik-tutar"
            v-model="kuralForm.esikTutar"
            :min-fraction-digits="0"
            :max-fraction-digits="2"
            class="w-full"
            :aria-label="t('sistem.sistem__risk.sistem__risk__kural.esikTutar')"
          />
        </div>
        <div class="sm-alan">
          <label for="kural-pencere">{{ t('sistem.sistem__risk.sistem__risk__kural.pencere') }}</label>
          <InputNumber
            id="kural-pencere"
            v-model="kuralForm.pencereDakika"
            :min="1"
            class="w-full"
            :aria-label="t('sistem.sistem__risk.sistem__risk__kural.pencere')"
          />
        </div>
        <div class="sm-alan sm-alan-genis">
          <label for="kural-aciklama">{{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__aciklama') }}</label>
          <Textarea
            id="kural-aciklama"
            v-model="kuralForm.aciklama"
            rows="2"
            auto-resize
            :aria-label="t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__aciklama')"
          />
        </div>
      </div>
      <div class="sm-satir-grup">
        <Checkbox
          v-model="kuralForm.aktif"
          :binary="true"
          input-id="kural-aktif"
          :aria-label="t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__aktif')"
        />
        <label for="kural-aktif">{{ t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__aktif') }}</label>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="kuralDialog = false"
        />
        <Button
          :label="t('sistem.kaydet')"
          size="small"
          :loading="islemde"
          @click="kuralKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import { sistemAuditAPI, sistemRiskAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { hataMesajiAl, jsonYaz } from './sistemYardimci.js'

const emit = defineEmits(['iz-ac'])
const { t } = useI18n()
const toastBildirim = useToastBildirim()

const altSekmeler = computed(() => [
  { id: 'uyarilar', label: t('sistem.sistem__risk.altUyarilar'), icon: 'pi pi-exclamation-triangle' },
  { id: 'kurallar', label: t('sistem.sistem__risk.altKurallar'), icon: 'pi pi-sliders-h' }
])
const aktifAlt = ref('uyarilar')
const ozet = ref(null)
const uyarilar = ref([])
const kurallar = ref([])
const kullanicilar = ref([])
const uyariDurum = ref('')
const yukleniyor = ref(false)
const taraniyor = ref(false)
const islemde = ref(false)

const uyariDurumSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  { value: 'YENI', label: uyariDurumEtiketi('YENI') },
  { value: 'INCELENIYOR', label: uyariDurumEtiketi('INCELENIYOR') },
  { value: 'ONAYLANDI', label: uyariDurumEtiketi('ONAYLANDI') },
  { value: 'YOK_SAYILDI', label: uyariDurumEtiketi('YOK_SAYILDI') },
  { value: 'COZULDU', label: uyariDurumEtiketi('COZULDU') }
])

const seviyeSecenekleri = computed(() => [
  { value: 'DUSUK', label: seviyeEtiketi('DUSUK') },
  { value: 'ORTA', label: seviyeEtiketi('ORTA') },
  { value: 'YUKSEK', label: seviyeEtiketi('YUKSEK') },
  { value: 'KRITIK', label: seviyeEtiketi('KRITIK') }
])

const kullaniciSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...kullanicilar.value.map((k) => ({
    value: k.id,
    label: k.displayName || k.username || String(k.id)
  }))
])

const seviyeEtiketi = (seviye) => {
  const harita = {
    DUSUK: t('sistem.sistem__risk.sistem__risk__kural.seviyeler.DUSUK'),
    ORTA: t('sistem.sistem__risk.sistem__risk__kural.seviyeler.ORTA'),
    YUKSEK: t('sistem.sistem__risk.sistem__risk__kural.seviyeler.YUKSEK'),
    KRITIK: t('sistem.sistem__risk.sistem__risk__kural.seviyeler.KRITIK')
  }
  return harita[seviye] || seviye || '-'
}
const seviyeSinifi = (seviye) => {
  if (seviye === 'KRITIK' || seviye === 'YUKSEK') return 'sm-rozet--kotu'
  if (seviye === 'ORTA') return 'sm-rozet--uyari'
  return 'sm-rozet--notr'
}
const riskSinifi = (skor) => {
  const s = Number(skor || 0)
  if (s >= 70) return 'sm-rozet--kotu'
  if (s >= 40) return 'sm-rozet--uyari'
  return 'sm-rozet--notr'
}
const uyariDurumEtiketi = (durum) => {
  const harita = {
    YENI: t('sistem.sistem__risk.uyari.uyari__durumlar.YENI'),
    INCELENIYOR: t('sistem.sistem__risk.uyari.uyari__durumlar.INCELENIYOR'),
    ONAYLANDI: t('sistem.sistem__risk.uyari.uyari__durumlar.uyari__durumlar__ONAYLANDI'),
    YOK_SAYILDI: t('sistem.sistem__risk.uyari.uyari__durumlar.YOK_SAYILDI'),
    COZULDU: t('sistem.sistem__risk.uyari.uyari__durumlar.COZULDU')
  }
  return harita[durum] || durum || '-'
}
const uyariDurumSinifi = (durum) => {
  if (durum === 'COZULDU' || durum === 'ONAYLANDI') return 'sm-rozet--iyi'
  if (durum === 'YOK_SAYILDI') return 'sm-rozet--notr'
  if (durum === 'INCELENIYOR') return 'sm-rozet--bilgi'
  return 'sm-rozet--uyari'
}

const ozetYukle = async () => {
  try {
    const res = await sistemRiskAPI.ozet()
    ozet.value = res.data || null
  } catch {
    /* opsiyonel */
  }
}
const uyarilariYukle = async () => {
  yukleniyor.value = true
  try {
    const res = await sistemRiskAPI.uyarilar(uyariDurum.value ? { durum: uyariDurum.value } : {})
    uyarilar.value = Array.isArray(res.data) ? res.data : []
  } catch (err) {
    uyarilar.value = []
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    yukleniyor.value = false
  }
}
const kurallariYukle = async () => {
  try {
    const res = await sistemRiskAPI.kurallar()
    kurallar.value = Array.isArray(res.data) ? res.data : []
  } catch (err) {
    kurallar.value = []
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  }
}

const tara = async () => {
  taraniyor.value = true
  try {
    const res = await sistemRiskAPI.tara()
    const veri = res.data || {}
    toastBildirim.basarili(
      t('sistem.sistem__risk.taramaSonucu', {
        kural: veri.tarananKural ?? 0,
        uyari: veri.uyarilar ?? 0
      })
    )
    await Promise.all([ozetYukle(), uyarilariYukle(), kurallariYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    taraniyor.value = false
  }
}

// Uyari inceleme
const uyariDialog = ref(false)
const seciliUyari = ref(null)
const uyariForm = reactive({ durum: 'INCELENIYOR', atananKullaniciId: '', cozumNotu: '' })

const uyariAc = (uyari) => {
  seciliUyari.value = { ...uyari }
  uyariForm.durum = uyari.durum || 'YENI'
  uyariForm.atananKullaniciId = uyari.atananKullaniciId ?? ''
  uyariForm.cozumNotu = uyari.cozumNotu || ''
  uyariDialog.value = true
}

const uyariKaydet = async () => {
  if (!seciliUyari.value?.id) return
  islemde.value = true
  try {
    const body = { durum: uyariForm.durum, cozumNotu: uyariForm.cozumNotu || undefined }
    if (uyariForm.atananKullaniciId !== '' && uyariForm.atananKullaniciId != null) {
      body.atananKullaniciId = uyariForm.atananKullaniciId
    }
    const res = await sistemRiskAPI.uyariGuncelle(seciliUyari.value.id, body)
    toastBildirim.basarili(t('sistem.sistem__risk.uyari.uyari__guncellendi'))
    if (res?.data) seciliUyari.value = { ...seciliUyari.value, ...res.data }
    uyariDialog.value = false
    await Promise.all([ozetYukle(), uyarilariYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const izAc = () => {
  if (!seciliUyari.value?.correlationId) return
  const corr = seciliUyari.value.correlationId
  uyariDialog.value = false
  emit('iz-ac', corr)
}

// Kurallar
const kuralDialog = ref(false)
const kuralForm = reactive({
  id: null,
  kod: '',
  ad: '',
  aciklama: '',
  seviye: 'ORTA',
  esikSayi: null,
  esikTutar: null,
  pencereDakika: 15,
  aktif: true
})

const kuralFormuDoldur = (k = null) => {
  kuralForm.id = k?.id ?? null
  kuralForm.kod = k?.kod || ''
  kuralForm.ad = k?.ad || ''
  kuralForm.aciklama = k?.aciklama || ''
  kuralForm.seviye = k?.seviye || 'ORTA'
  kuralForm.esikSayi = k?.esikSayi ?? null
  kuralForm.esikTutar = k?.esikTutar ?? null
  kuralForm.pencereDakika = k?.pencereDakika ?? 15
  kuralForm.aktif = k?.aktif !== false
}
const kuralYeniAc = () => {
  kuralFormuDoldur(null)
  kuralDialog.value = true
}
const kuralDuzenleAc = (k) => {
  kuralFormuDoldur(k)
  kuralDialog.value = true
}

const kuralGonder = async (body) => {
  await sistemRiskAPI.kuralKaydet(body)
  await Promise.all([kurallariYukle(), ozetYukle()])
}

const kuralKaydet = async () => {
  if (!String(kuralForm.kod || '').trim()) {
    toastBildirim.uyari(t('sistem.sistem__risk.sistem__risk__kural.sistem__risk__kural__kodZorunlu'))
    return
  }
  islemde.value = true
  try {
    await kuralGonder({ ...kuralForm })
    toastBildirim.basarili(t('sistem.kaydedildi'))
    kuralDialog.value = false
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const kuralAktifDegistir = async (kural) => {
  try {
    await kuralGonder({
      kod: kural.kod,
      ad: kural.ad,
      aciklama: kural.aciklama,
      seviye: kural.seviye,
      esikSayi: kural.esikSayi,
      esikTutar: kural.esikTutar,
      pencereDakika: kural.pencereDakika,
      aktif: !kural.aktif
    })
    toastBildirim.basarili(t('sistem.kaydedildi'))
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  }
}

onMounted(async () => {
  try {
    const res = await sistemAuditAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res.data) ? res.data : []
  } catch {
    /* opsiyonel */
  }
  await Promise.all([ozetYukle(), uyarilariYukle(), kurallariYukle()])
})
</script>

