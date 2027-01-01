<template>
  <div class="sm-icerik">
    <div class="sm-kpi-grid">
      <div class="sm-kpi">
        <span class="sm-kpi-etiket">{{ t('sistem.sistem__hataMerkezi.toplamGrup') }}</span>
        <span class="sm-kpi-deger">{{ ozet?.toplamGrup ?? '-' }}</span>
      </div>
      <div class="sm-kpi">
        <span class="sm-kpi-etiket">{{ t('sistem.sistem__hataMerkezi.toplamOlay') }}</span>
        <span class="sm-kpi-deger">{{ ozet?.toplamOlay ?? '-' }}</span>
      </div>
      <div class="sm-kpi">
        <span class="sm-kpi-etiket">{{ t('sistem.sistem__hataMerkezi.son24') }}</span>
        <span class="sm-kpi-deger">{{ ozet?.son24Saat ?? '-' }}</span>
      </div>
      <div class="sm-kpi">
        <span class="sm-kpi-etiket">{{ t('sistem.sistem__hataMerkezi.cozulen') }}</span>
        <span class="sm-kpi-deger">{{ cozulenSayisi }}</span>
      </div>
      <div class="sm-kpi">
        <span class="sm-kpi-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__yeni') }}</span>
        <span class="sm-kpi-deger">{{ yeniSayisi }}</span>
      </div>
    </div>

    <div class="sm-kart">
      <div class="sm-filtre-grid">
        <div class="sm-alan">
          <label for="hata-kaynak">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__kaynak') }}</label>
          <Select
            id="hata-kaynak"
            v-model="filtre.kaynak"
            :options="kaynakSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__kaynak')"
          />
        </div>
        <div class="sm-alan">
          <label for="hata-durum">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durum') }}</label>
          <Select
            id="hata-durum"
            v-model="filtre.durum"
            :options="durumSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durum')"
          />
        </div>
        <div class="sm-alan">
          <label for="hata-seviye">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviye') }}</label>
          <Select
            id="hata-seviye"
            v-model="filtre.seviye"
            :options="seviyeSecenekleri"
            option-label="label"
            option-value="value"
            class="w-full"
            :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviye')"
          />
        </div>
        <div class="sm-alan">
          <label for="hata-baslangic">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__baslangic') }}</label>
          <AppDatePicker
            id="hata-baslangic"
            v-model="filtre.baslangic"
            :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__baslangic')"
          />
        </div>
        <div class="sm-alan">
          <label for="hata-bitis">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__bitis') }}</label>
          <AppDatePicker
            id="hata-bitis"
            v-model="filtre.bitis"
            :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__bitis')"
          />
        </div>
        <div class="sm-alan sm-alan-genis">
          <label for="hata-arama">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__arama') }}</label>
          <InputText
            id="hata-arama"
            v-model="filtre.q"
            :placeholder="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__aramaPlaceholder')"
            :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__arama')"
            @keyup.enter="sayfaSifirla"
          />
        </div>
      </div>
      <div class="sm-filtre-aksiyonlar">
        <Button
          :label="t('sistem.temizle')"
          icon="pi pi-filter-slash"
          size="small"
          text
          @click="temizle"
        />
        <Button
          :label="t('sistem.uygula')"
          icon="pi pi-search"
          size="small"
          :loading="yukleniyor"
          @click="sayfaSifirla"
        />
      </div>
    </div>

    <div class="sm-kart">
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
          class="pi pi-check-circle"
          aria-hidden="true"
        />
        <span>{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__bos') }}</span>
      </div>
      <template v-else>
        <div class="sm-tablo-sarici">
          <table class="sm-tablo">
            <thead>
              <tr>
                <th scope="col">
                  {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.sistem__hataMerkezi__tablo__seviye') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.mesaj') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.sistem__hataMerkezi__tablo__kaynak') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.sistem__hataMerkezi__tablo__modul') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.endpoint') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.tekrar') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.sistem__hataMerkezi__tablo__sonGorulme') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.sistem__hataMerkezi__tablo__durum') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="grup in liste"
                :key="grup.id"
                class="sm-tablo-satir-tikla"
                @click="detayAc(grup)"
              >
                <td>
                  <span
                    class="sm-rozet"
                    :class="seviyeSinifi(grup.seviye)"
                  >{{ seviyeEtiketi(grup.seviye) }}</span>
                </td>
                <td class="sm-kisalt">
                  <div>{{ grup.mesaj || grup.tur || '-' }}</div>
                  <span class="sm-meta-etiket">{{ grup.tur || '' }}</span>
                </td>
                <td>{{ kaynakEtiketi(grup.kaynak) }}</td>
                <td>{{ grup.modul || '-' }}</td>
                <td class="sm-kisalt">
                  {{ grup.endpoint || '-' }}
                </td>
                <td>{{ grup.tekrarSayisi ?? '-' }}</td>
                <td class="sm-hucre-dar">
                  {{ formatTarihSaat(grup.sonGorulme) }}
                </td>
                <td>
                  <span
                    class="sm-rozet"
                    :class="durumSinifi(grup.durum)"
                  >{{ durumEtiketi(grup.durum) }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="sm-filtre-aksiyonlar">
          <span class="sm-alt-not">{{ t('sistem.kayitSayisi', { n: toplam }) }}</span>
          <div class="sm-satir-grup">
            <Button
              :label="t('sistem.onceki')"
              size="small"
              outlined
              :disabled="sayfa <= 0"
              @click="sayfaDegistir(-1)"
            />
            <span class="sm-alt-not">{{ t('sistem.sayfa', { n: sayfa + 1 }) }} / {{ Math.max(1, toplamSayfa) }}</span>
            <Button
              :label="t('sistem.sonraki')"
              size="small"
              outlined
              :disabled="sayfa + 1 >= toplamSayfa"
              @click="sayfaDegistir(1)"
            />
          </div>
        </div>
      </template>
    </div>

    <AppDialog
      v-model:visible="detayDialog"
      :header="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__baslik')"
      size="xl"
    >
      <div
        v-if="detayYukleniyor"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__yukleniyor') }}
      </div>
      <div
        v-else-if="detay"
        class="sm-icerik"
      >
        <div class="sm-zaman-ust">
          <div class="sm-satir-grup">
            <span
              class="sm-rozet"
              :class="seviyeSinifi(detay.seviye)"
            >{{ seviyeEtiketi(detay.seviye) }}</span>
            <span class="sm-rozet">{{ kaynakEtiketi(detay.kaynak) }}</span>
            <strong>{{ detay.tur || detay.mesaj }}</strong>
          </div>
          <span class="sm-zaman-tarih">{{ formatTarihSaat(detay.sonGorulme) }}</span>
        </div>
        <p class="sm-alt-not">
          {{ detay.mesaj }}
        </p>
        <div class="sm-detay-grid">
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.endpoint') }}</span>
            <span class="sm-meta-deger">{{ detay.endpoint || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.sistem__hataMerkezi__tablo__modul') }}</span>
            <span class="sm-meta-deger">{{ detay.modul || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.tekrar') }}</span>
            <span class="sm-meta-deger">{{ detay.tekrarSayisi ?? '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__surum') }}</span>
            <span class="sm-meta-deger">{{ detay.sonSurum || '-' }}</span>
          </div>
          <div class="sm-meta-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__tarih') }}</span>
            <span class="sm-meta-deger">{{ formatTarihSaat(detay.ilkGorulme) }}</span>
          </div>
        </div>

        <div class="sm-form-grid">
          <div class="sm-alan">
            <label for="hata-detay-durum">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durum') }}</label>
            <Select
              id="hata-detay-durum"
              v-model="duzenleForm.durum"
              :options="durumSecenekleri.filter((x) => x.value)"
              option-label="label"
              option-value="value"
              class="w-full"
              :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durum')"
            />
          </div>
          <div class="sm-alan">
            <label for="hata-detay-atanan">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__atanan') }}</label>
            <Select
              id="hata-detay-atanan"
              v-model="duzenleForm.atananKullaniciId"
              :options="kullaniciSecenekleri"
              option-label="label"
              option-value="value"
              class="w-full"
              :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__atanan')"
            />
          </div>
          <div class="sm-alan sm-alan-genis">
            <label for="hata-detay-not">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__cozumNotu') }}</label>
            <Textarea
              id="hata-detay-not"
              v-model="duzenleForm.cozumNotu"
              rows="2"
              auto-resize
              :aria-label="t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__cozumNotu')"
            />
          </div>
        </div>
        <div class="sm-satir-grup">
          <Button
            :label="t('sistem.kaydet')"
            icon="pi pi-check"
            size="small"
            :loading="islemde"
            @click="guncelle"
          />
        </div>

        <div>
          <h3 class="sm-kart-baslik">
            {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__olaylar') }}
          </h3>
          <p
            v-if="!olaylar.length"
            class="sm-bos-yazi"
          >
            {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.olayYok') }}
          </p>
          <div
            v-for="(olay, idx) in olaylar"
            :key="olay.id || idx"
            class="sm-zaman-oge"
          >
            <div class="sm-zaman-ust">
              <div class="sm-satir-grup">
                <span class="sm-rozet">{{ olay.kaynak || '-' }}</span>
                <span class="sm-rozet">{{ olay.seviye || '-' }}</span>
                <strong>{{ olay.tur || '-' }}</strong>
              </div>
              <span class="sm-zaman-tarih">{{ formatTarihSaat(olay.olusturmaTarihi) }}</span>
            </div>
            <p class="sm-alt-not">
              {{ olay.mesaj }}
            </p>
            <div class="sm-detay-grid">
              <div class="sm-meta-alan">
                <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__tablo.endpoint') }}</span>
                <span class="sm-meta-deger">{{ olay.endpoint || olay.path || '-' }}</span>
              </div>
              <div class="sm-meta-alan">
                <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__kullanici') }}</span>
                <span class="sm-meta-deger">{{ olay.kullaniciId ?? '-' }}</span>
              </div>
              <div class="sm-meta-alan">
                <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__surum') }}</span>
                <span class="sm-meta-deger">{{ olay.surum || '-' }}</span>
              </div>
              <div class="sm-meta-alan">
                <span class="sm-meta-etiket">{{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__correlation') }}</span>
                <span class="sm-meta-deger">
                  <button
                    v-if="olay.correlationId"
                    type="button"
                    class="sm-link"
                    @click="iziAc(olay.correlationId)"
                  >{{ olay.correlationId }}</button>
                  <span v-else>-</span>
                </span>
              </div>
            </div>
            <div v-if="olay.stackTrace">
              <h4 class="sm-meta-etiket">
                {{ t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.stack') }}
              </h4>
              <pre class="sm-pre">{{ olay.stackTrace }}</pre>
            </div>
          </div>
        </div>
      </div>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import AppDatePicker from '../form/AppDatePicker.vue'
import { sistemAuditAPI, sistemHataAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { hataMesajiAl } from './sistemYardimci.js'

const emit = defineEmits(['iz-ac'])
const { t } = useI18n()
const toastBildirim = useToastBildirim()

const bosFiltre = () => ({
  kaynak: '',
  durum: '',
  seviye: '',
  q: '',
  baslangic: '',
  bitis: ''
})
const filtre = reactive(bosFiltre())
const ozet = ref(null)
const liste = ref([])
const toplam = ref(0)
const toplamSayfa = ref(0)
const sayfa = ref(0)
const yukleniyor = ref(false)
const kullanicilar = ref([])
const detayDialog = ref(false)
const detayYukleniyor = ref(false)
const detay = ref(null)
const olaylar = ref([])
const islemde = ref(false)
const duzenleForm = reactive({ durum: 'YENI', atananKullaniciId: '', cozumNotu: '' })

const kaynakSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  { value: 'BACKEND', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__kaynaklar.BACKEND') },
  { value: 'FRONTEND', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__kaynaklar.FRONTEND') },
  { value: 'JOB', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__kaynaklar.JOB') }
])
const durumSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  { value: 'YENI', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durumlar.sistem__hataMerkezi__durumlar__YENI') },
  { value: 'INCELENIYOR', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durumlar.sistem__hataMerkezi__durumlar__INCELENIYOR') },
  { value: 'COZULDU', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durumlar.sistem__hataMerkezi__durumlar__COZULDU') },
  { value: 'YOK_SAYILDI', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durumlar.sistem__hataMerkezi__durumlar__YOK_SAYILDI') }
])
const seviyeSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  { value: 'ERROR', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviyeler.ERROR') },
  { value: 'WARN', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviyeler.WARN') },
  { value: 'FATAL', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviyeler.FATAL') },
  { value: 'INFO', label: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviyeler.INFO') }
])
const kullaniciSecenekleri = computed(() => [
  { value: '', label: t('sistem.tumu') },
  ...kullanicilar.value.map((k) => ({
    value: k.id,
    label: k.displayName || k.username || String(k.id)
  }))
])

const cozulenSayisi = computed(() => Number(ozet.value?.durumDagilimi?.COZULDU || 0))
const yeniSayisi = computed(() => Number(ozet.value?.durumDagilimi?.YENI || 0))

const kaynakEtiketi = (k) => {
  const harita = {
    BACKEND: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__kaynaklar.BACKEND'),
    FRONTEND: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__kaynaklar.FRONTEND'),
    JOB: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__kaynaklar.JOB')
  }
  return harita[k] || k || '-'
}
const seviyeEtiketi = (s) => {
  const harita = {
    ERROR: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviyeler.ERROR'),
    WARN: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviyeler.WARN'),
    FATAL: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviyeler.FATAL'),
    INFO: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__seviyeler.INFO')
  }
  return harita[s] || s || '-'
}
const durumEtiketi = (d) => {
  const harita = {
    YENI: t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__durumlar.sistem__hataMerkezi__durumlar__YENI'),
    INCELENIYOR: t(
      'sistem.sistem__hataMerkezi.sistem__hataMerkezi__durumlar.sistem__hataMerkezi__durumlar__INCELENIYOR'
    ),
    COZULDU: t(
      'sistem.sistem__hataMerkezi.sistem__hataMerkezi__durumlar.sistem__hataMerkezi__durumlar__COZULDU'
    ),
    YOK_SAYILDI: t(
      'sistem.sistem__hataMerkezi.sistem__hataMerkezi__durumlar.sistem__hataMerkezi__durumlar__YOK_SAYILDI'
    )
  }
  return harita[d] || d || '-'
}
const seviyeSinifi = (s) => {
  if (s === 'FATAL' || s === 'ERROR') return 'sm-rozet--kotu'
  if (s === 'WARN') return 'sm-rozet--uyari'
  return 'sm-rozet--bilgi'
}
const durumSinifi = (d) => {
  if (d === 'COZULDU') return 'sm-rozet--iyi'
  if (d === 'INCELENIYOR') return 'sm-rozet--bilgi'
  if (d === 'YOK_SAYILDI') return 'sm-rozet--notr'
  return 'sm-rozet--uyari'
}

const parametreler = () => {
  const params = { page: sayfa.value, size: 30 }
  if (filtre.kaynak) params.kaynak = filtre.kaynak
  if (filtre.durum) params.durum = filtre.durum
  if (filtre.seviye) params.seviye = filtre.seviye
  if (filtre.q) params.q = filtre.q
  if (filtre.baslangic) params.baslangic = filtre.baslangic
  if (filtre.bitis) params.bitis = filtre.bitis
  return params
}

const ozetYukle = async () => {
  try {
    const res = await sistemHataAPI.ozet()
    ozet.value = res.data || null
  } catch {
    /* opsiyonel */
  }
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const res = await sistemHataAPI.liste(parametreler())
    const veri = res.data || {}
    liste.value = Array.isArray(veri.content) ? veri.content : []
    toplam.value = Number(veri.totalElements || liste.value.length || 0)
    toplamSayfa.value = Number(veri.totalPages || 0)
  } catch (err) {
    liste.value = []
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    yukleniyor.value = false
  }
}

const sayfaSifirla = () => {
  sayfa.value = 0
  return yukle()
}
const sayfaDegistir = (delta) => {
  const hedef = sayfa.value + delta
  if (hedef < 0 || hedef >= Math.max(1, toplamSayfa.value)) return
  sayfa.value = hedef
  yukle()
}
const temizle = () => {
  Object.assign(filtre, bosFiltre())
  sayfaSifirla()
}

const detayAc = async (grup) => {
  detay.value = grup
  olaylar.value = []
  detayDialog.value = true
  detayYukleniyor.value = true
  try {
    const res = await sistemHataAPI.detay(grup.id)
    const veri = res.data || {}
    detay.value = { ...grup, ...veri }
    olaylar.value = Array.isArray(veri.olaylar) ? veri.olaylar : []
    duzenleForm.durum = veri.durum || grup.durum || 'YENI'
    duzenleForm.atananKullaniciId = veri.atananKullaniciId ?? ''
    duzenleForm.cozumNotu = veri.cozumNotu || ''
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.hataYukleme')))
  } finally {
    detayYukleniyor.value = false
  }
}

const guncelle = async () => {
  if (!detay.value?.id) return
  islemde.value = true
  try {
    const body = { durum: duzenleForm.durum, cozumNotu: duzenleForm.cozumNotu || undefined }
    if (duzenleForm.atananKullaniciId !== '' && duzenleForm.atananKullaniciId != null) {
      body.atananKullaniciId = duzenleForm.atananKullaniciId
    }
    await sistemHataAPI.guncelle(detay.value.id, body)
    toastBildirim.basarili(t('sistem.sistem__hataMerkezi.sistem__hataMerkezi__detay.sistem__hataMerkezi__detay__guncellendi'))
    await Promise.all([yukle(), ozetYukle()])
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const iziAc = (correlationId) => {
  detayDialog.value = false
  emit('iz-ac', correlationId)
}

onMounted(async () => {
  try {
    const res = await sistemAuditAPI.kullanicilar()
    kullanicilar.value = Array.isArray(res.data) ? res.data : []
  } catch {
    /* opsiyonel */
  }
  await Promise.all([ozetYukle(), yukle()])
})
</script>
