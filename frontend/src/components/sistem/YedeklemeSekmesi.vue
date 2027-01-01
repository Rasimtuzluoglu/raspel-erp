<template>
  <div class="sm-icerik">
    <div
      v-if="yetkisiz"
      class="sm-tehlike-kutu"
      role="alert"
      data-test="yedek-yetkisiz"
    >
      <i
        class="pi pi-lock"
        aria-hidden="true"
      />
      {{ t('sistem.sistem__yedekleme.yetkisiz') }}
    </div>

    <template v-else>
      <div class="sm-kart">
        <div class="sm-filtre-aksiyonlar">
          <div>
            <h2 class="sm-kart-baslik">
              {{ t('sistem.sistem__yedekleme.sistem__yedekleme__baslik') }}
            </h2>
            <p class="sm-alt-not">
              {{ t('sistem.sistem__yedekleme.sistem__yedekleme__aciklama') }}
            </p>
          </div>
          <div class="sm-satir-grup">
            <Select
              v-model="manuelTip"
              :options="tipler"
              option-label="label"
              option-value="value"
              :aria-label="t('sistem.sistem__yedekleme.manuelTip')"
            />
            <Button
              :label="t('sistem.sistem__yedekleme.manuelAl')"
              icon="pi pi-save"
              size="small"
              :loading="islemde"
              @click="manuelAl"
            />
            <Button
              :label="t('sistem.sistem__yedekleme.sistem__yedekleme__dogrula')"
              icon="pi pi-verified"
              size="small"
              outlined
              :loading="islemde"
              @click="dogrula"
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
          v-if="zamanlamaMetni"
          class="sm-bilgi-kutu"
        >
          <strong>{{ t('sistem.sistem__yedekleme.zamanlama') }}:</strong> {{ zamanlamaMetni }}
        </div>

        <div
          class="sm-yedek-klasor"
          data-test="yedek-klasor-arac"
        >
          <div class="sm-satir-grup">
            <Button
              v-if="destekleniyor"
              :label="klasorAdi ? t('sistem.sistem__yedekleme.klasorDegistir') : t('sistem.sistem__yedekleme.klasorSec')"
              icon="pi pi-folder-open"
              size="small"
              outlined
              data-test="yedek-klasor-sec"
              @click="klasorSecHandler"
            />
            <span
              v-if="klasorAdi"
              class="sm-rozet sm-rozet--bilgi"
              data-test="yedek-klasor-adi"
            >
              <i
                class="pi pi-folder"
                aria-hidden="true"
              />{{ klasorAdi }}
            </span>
            <Button
              v-if="klasorAdi"
              icon="pi pi-times"
              size="small"
              text
              :aria-label="t('sistem.sistem__yedekleme.klasoruUnut')"
              :title="t('sistem.sistem__yedekleme.klasoruUnut')"
              @click="klasoruUnutHandler"
            />
          </div>
          <label
            v-if="klasorAdi"
            class="sm-yedek-onay"
            for="yedekManuelSonraKlasore"
          >
            <Checkbox
              v-model="manuelSonraKlasore"
              :binary="true"
              input-id="yedekManuelSonraKlasore"
            />
            <span>{{ t('sistem.sistem__yedekleme.manuelSonraKlasore') }}</span>
          </label>
          <small class="sm-alt-not">
            {{ destekleniyor ? t('sistem.sistem__yedekleme.klasorNotu') : t('sistem.sistem__yedekleme.klasorDesteklenmiyor') }}
          </small>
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
          v-else-if="!yedekler.length"
          class="sm-bos"
        >
          <i
            class="pi pi-folder-open"
            aria-hidden="true"
          />
          <span>{{ t('sistem.sistem__yedekleme.sistem__yedekleme__bos') }}</span>
        </div>
        <div
          v-else
          class="sm-tablo-sarici"
        >
          <table class="sm-tablo">
            <thead>
              <tr>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.dosya') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.tur') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.boyut') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.sistem__yedekleme__tarih') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.sha') }}
                </th>
                <th scope="col">
                  {{ t('sistem.islem') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(yedek, idx) in yedekler"
                :key="yedek.dosyaAdi || idx"
              >
                <td>
                  <div>{{ yedek.dosyaAdi }}</div>
                  <span
                    v-if="yedek.cloud"
                    class="sm-rozet sm-rozet--bilgi"
                  >Cloud</span>
                </td>
                <td>{{ yedek.tur || '-' }}</td>
                <td class="sm-hucre-dar">
                  {{ boyutFormatla(yedek.boyut) }}
                </td>
                <td class="sm-hucre-dar">
                  {{ formatTarihSaat(yedek.tarih) }}
                </td>
                <td
                  class="sm-kisalt"
                  :title="yedek.sha256 || ''"
                >
                  {{ yedek.sha256 ? `${yedek.sha256.slice(0, 12)}...` : '-' }}
                </td>
                <td class="sm-hucre-dar">
                  <div class="sm-satir-grup">
                    <Button
                      :label="klasorAdi ? t('sistem.sistem__yedekleme.klasoreKaydet') : t('sistem.sistem__yedekleme.bilgisayaraKaydet')"
                      size="small"
                      text
                      data-test="yedek-kaydet"
                      @click="bilgisayaraKaydet(yedek.dosyaAdi)"
                    />
                    <Button
                      :label="t('sistem.sistem__yedekleme.indir')"
                      size="small"
                      text
                      @click="indir(yedek)"
                    />
                    <Button
                      :label="t('sistem.sistem__yedekleme.tatbikat')"
                      size="small"
                      text
                      @click="tatbikat(yedek.dosyaAdi)"
                    />
                    <Button
                      :label="t('sistem.sistem__yedekleme.cloudSync')"
                      size="small"
                      text
                      @click="cloudSync(yedek.dosyaAdi)"
                    />
                    <Button
                      :label="t('sistem.sistem__yedekleme.geriYukle')"
                      size="small"
                      severity="danger"
                      outlined
                      @click="geriYukleAc(yedek.dosyaAdi)"
                    />
                    <Button
                      :label="t('sistem.sil')"
                      size="small"
                      severity="danger"
                      text
                      @click="silSor(yedek.dosyaAdi)"
                    />
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div
        v-if="zamanlama"
        class="sm-kart"
        data-test="yedek-zamanlama"
      >
        <h2 class="sm-kart-baslik">
          {{ t('sistem.sistem__yedekleme.zamanlama') }}
        </h2>
        <div class="sm-zamanlama-grid">
          <div
            v-for="kart in zamanlamaOzeti"
            :key="kart.key"
            class="sm-zamanlama-kart"
            :data-test="`yedek-zamanlama-${kart.key}`"
          >
            <div class="sm-zamanlama-ust">
              <i
                class="pi pi-calendar"
                aria-hidden="true"
              />
              <strong>{{ kart.baslik }}</strong>
            </div>
            <div class="sm-zamanlama-satir">
              <span>{{ t('sistem.sistem__yedekleme.adet') }}</span>
              <strong>{{ kart.adet }}</strong>
            </div>
            <div class="sm-zamanlama-satir">
              <span>{{ t('sistem.sistem__yedekleme.saklama') }}</span>
              <strong>{{ kart.saklama }}</strong>
            </div>
            <div
              v-if="kart.saat"
              class="sm-zamanlama-saat"
            >
              <i
                class="pi pi-clock"
                aria-hidden="true"
              />{{ kart.saat }}
            </div>
          </div>
        </div>
      </div>

      <DosyaYedekBolumu />

      <div class="sm-kart">
        <h2 class="sm-kart-baslik">
          {{ t('sistem.sistem__yedekleme.sistem__yedekleme__gecmis') }}
        </h2>
        <div
          v-if="!gecmis.length"
          class="sm-bos"
        >
          <span>{{ t('sistem.sistem__yedekleme.bosGecmis') }}</span>
        </div>
        <div
          v-else
          class="sm-tablo-sarici"
        >
          <table class="sm-tablo">
            <thead>
              <tr>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.sistem__yedekleme__islem') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.dosya') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.sistem__yedekleme__durum') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.baslatan') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.sistem__yedekleme__tarih') }}
                </th>
                <th scope="col">
                  {{ t('sistem.sistem__yedekleme.sistem__yedekleme__hata') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="kayit in gecmis"
                :key="kayit.id"
              >
                <td>
                  <span class="sm-rozet">{{ kayit.islem || '-' }}</span>
                </td>
                <td>{{ kayit.dosyaAdi || '-' }}</td>
                <td>
                  <span
                    class="sm-rozet"
                    :class="kayit.durum === 'BASARILI' ? 'sm-rozet--iyi' : 'sm-rozet--kotu'"
                  >{{ kayit.durum || '-' }}</span>
                </td>
                <td>{{ kayit.baslaticiKullaniciId ?? '-' }}</td>
                <td class="sm-hucre-dar">
                  {{ formatTarihSaat(kayit.baslangicTarihi) }}
                </td>
                <td class="sm-kisalt">
                  {{ kayit.hataMesaji || '-' }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template>

    <AppDialog
      v-model:visible="geriYukleAcik"
      :header="t('sistem.sistem__yedekleme.geriYukleBaslik')"
      size="md"
    >
      <div class="sm-tehlike-kutu">
        {{ t('sistem.sistem__yedekleme.geriYukleUyari') }}
      </div>
      <div class="sm-alan">
        <label for="restore-dosya">{{ t('sistem.sistem__yedekleme.dosya') }}</label>
        <InputText
          id="restore-dosya"
          v-model="geriYukleForm.dosya"
          disabled
          :aria-label="t('sistem.sistem__yedekleme.dosya')"
        />
      </div>
      <div class="sm-alan">
        <label for="restore-sifre">{{ t('sistem.sistem__yedekleme.sifre') }}</label>
        <Password
          id="restore-sifre"
          v-model="geriYukleForm.sifre"
          :feedback="false"
          toggle-mask
          input-class="sm-sifre-girdi"
          :aria-label="t('sistem.sistem__yedekleme.sifre')"
        />
      </div>
      <div class="sm-alan">
        <label for="restore-gerekce">{{ t('sistem.sistem__yedekleme.sistem__yedekleme__gerekce') }}</label>
        <Textarea
          id="restore-gerekce"
          v-model="geriYukleForm.gerekce"
          rows="3"
          auto-resize
          :aria-label="t('sistem.sistem__yedekleme.sistem__yedekleme__gerekce')"
        />
      </div>
      <div class="sm-alan">
        <label for="restore-talep">{{ t('sistem.sistem__yedekleme.onayTalepId') }}</label>
        <InputText
          id="restore-talep"
          v-model="geriYukleForm.onayTalepId"
          inputmode="numeric"
          :aria-label="t('sistem.sistem__yedekleme.onayTalepId')"
        />
      </div>
      <div class="sm-satir-grup">
        <Checkbox
          v-model="geriYukleForm.onay"
          :binary="true"
          input-id="restore-onay"
          :aria-label="t('sistem.sistem__yedekleme.onayMetni')"
        />
        <label for="restore-onay">{{ t('sistem.sistem__yedekleme.onayMetni') }}</label>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="geriYukleAcik = false"
        />
        <Button
          :label="t('sistem.sistem__yedekleme.geriYukleBaslat')"
          size="small"
          severity="danger"
          :loading="islemde"
          @click="geriYukle"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="silAcik"
      :header="t('sistem.sistem__yedekleme.sistem__yedekleme__silBaslik')"
      size="sm"
    >
      <p class="sm-alt-not">
        {{ t('sistem.sistem__yedekleme.sistem__yedekleme__silOnay') }}
      </p>
      <div class="sm-bilgi-kutu">
        {{ silDosya }}
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          size="small"
          text
          @click="silAcik = false"
        />
        <Button
          :label="t('sistem.sil')"
          size="small"
          severity="danger"
          :loading="islemde"
          @click="sil"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import DosyaYedekBolumu from './DosyaYedekBolumu.vue'
import { sistemYedeklemeAPI } from '../../api/index.js'
import { useYedekKlasoru } from '../../composables/useYedekKlasoru.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { boyutFormatla, hataMesajiAl } from './sistemYardimci.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const { destekleniyor, klasorAdi, klasorSec, klasoruYukle, klasoruUnut, yaz } = useYedekKlasoru()
const manuelSonraKlasore = ref(true)

const yukleniyor = ref(false)
const islemde = ref(false)
const yetkisiz = ref(false)
const yedekler = ref([])
const gecmis = ref([])
const zamanlama = ref(null)
const cloudAyar = ref(null)
const manuelTip = ref('DAILY')
const silAcik = ref(false)
const silDosya = ref('')
const geriYukleAcik = ref(false)
const geriYukleForm = reactive({
  dosya: '',
  sifre: '',
  gerekce: '',
  onay: false,
  onayTalepId: ''
})

const tipler = computed(() => [
  { value: 'DAILY', label: t('sistem.sistem__yedekleme.gunluk') },
  { value: 'WEEKLY', label: t('sistem.sistem__yedekleme.haftalik') },
  { value: 'MONTHLY', label: t('sistem.sistem__yedekleme.aylik') },
  { value: 'YEARLY', label: t('sistem.sistem__yedekleme.yillik') }
])

const yedekNormalle = (y) => {
  if (typeof y === 'string') return { dosyaAdi: y }
  const dosyaAdi = y?.dosyaAdi || y?.filename || y?.ad || y?.name || ''
  const boyut = y?.boyut ?? y?.size ?? y?.bytes ?? null
  const tarih = y?.tarih || y?.createdAt || y?.olusturmaTarihi || y?.baslangicTarihi || null
  const sha256 = y?.sha256 || y?.sha || null
  const tur = y?.tur || y?.type || null
  const cloud = y?.cloud === true || y?.bulut === true
  return { ...y, dosyaAdi, boyut, tarih, sha256, tur, cloud }
}

const zamanlamaMetni = computed(() => {
  const z = zamanlama.value
  if (!z || typeof z !== 'object') return ''
  return Object.entries(z)
    .filter(([, v]) => v != null && typeof v !== 'object')
    .map(([k, v]) => `${k}: ${v}`)
    .join(', ')
})

// Yedekler.vue'den tasinan zamanlama ozet kartlari (ayni zamanlama sozlesmesi:
// counts + retention). Degerler yoksa varsayilan saklama sureleri kullanilir.
const zamanlamaOzeti = computed(() => {
  const z = zamanlama.value || {}
  const counts = z.counts || {}
  const retention = z.retention || {}
  const gun = (deger, varsayilan) => t('sistem.sistem__yedekleme.gunSayisi', { n: deger ?? varsayilan })
  return [
    {
      key: 'DAILY',
      baslik: t('sistem.sistem__yedekleme.gunluk'),
      adet: counts.DAILY ?? 0,
      saklama: gun(retention.DAILY, 30),
      saat: t('sistem.sistem__yedekleme.herGun')
    },
    {
      key: 'WEEKLY',
      baslik: t('sistem.sistem__yedekleme.haftalik'),
      adet: counts.WEEKLY ?? 0,
      saklama: gun(retention.WEEKLY, 180),
      saat: t('sistem.sistem__yedekleme.pazar')
    },
    {
      key: 'MONTHLY',
      baslik: t('sistem.sistem__yedekleme.aylik'),
      adet: counts.MONTHLY ?? 0,
      saklama: gun(retention.MONTHLY, 365),
      saat: t('sistem.sistem__yedekleme.ayinIlkGunu')
    },
    {
      key: 'YEARLY',
      baslik: t('sistem.sistem__yedekleme.yillik'),
      adet: counts.YEARLY ?? 0,
      saklama: retention.YEARLY
        ? gun(retention.YEARLY, 3650)
        : t('sistem.sistem__yedekleme.sinirsiz'),
      saat: ''
    }
  ]
})

const yetkisizKontrol = (err) => {
  if (err?.response?.status === 403 || err?.response?.status === 401) {
    yetkisiz.value = true
    return true
  }
  return false
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const [oz, gc, cc] = await Promise.allSettled([
      sistemYedeklemeAPI.ozet(),
      sistemYedeklemeAPI.gecmis(),
      sistemYedeklemeAPI.cloudConfig()
    ])
    if (oz.status === 'rejected' && yetkisizKontrol(oz.reason)) return
    if (oz.status === 'fulfilled') {
      const veri = oz.value.data || {}
      yedekler.value = Array.isArray(veri.yedekler) ? veri.yedekler.map(yedekNormalle) : []
      zamanlama.value = veri.zamanlama || null
      if (gc.status === 'rejected' && Array.isArray(veri.gecmis)) gecmis.value = veri.gecmis
    }
    if (gc.status === 'fulfilled') {
      gecmis.value = Array.isArray(gc.value.data) ? gc.value.data : []
    }
    if (cc.status === 'fulfilled') cloudAyar.value = cc.value.data || null
    if (oz.status === 'rejected') {
      toastBildirim.hata(hataMesajiAl(oz.reason, t('sistem.hataYukleme')))
    }
  } finally {
    yukleniyor.value = false
  }
}

const yedekIndirBlob = async (filename) => {
  const res = await sistemYedeklemeAPI.indir(filename)
  return res.data instanceof Blob ? res.data : new Blob([res.data])
}

const klasikIndir = (filename, blob) => {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

const klasorHataMesaji = (err) => {
  if (err?.message === 'IZIN_YOK') return t('sistem.sistem__yedekleme.izinYok')
  if (err?.message === 'KLASOR_YOK') return t('sistem.sistem__yedekleme.klasorYok')
  return t('sistem.sistem__yedekleme.klasoreYazilamadi')
}

const klasorSecHandler = async () => {
  try {
    await klasorSec()
    toastBildirim.basarili(t('sistem.sistem__yedekleme.klasorSecildi', { klasor: klasorAdi.value }))
  } catch (err) {
    if (err?.name === 'AbortError') return
    toastBildirim.uyari(
      err?.message === 'DESTEKLENMIYOR'
        ? t('sistem.sistem__yedekleme.klasorDesteklenmiyor')
        : t('sistem.sistem__yedekleme.klasoreYazilamadi')
    )
  }
}

const klasoruUnutHandler = async () => {
  await klasoruUnut()
  toastBildirim.bilgi(t('sistem.sistem__yedekleme.klasoruUnutuldu'))
}

const bilgisayaraKaydet = async (filename) => {
  if (!filename) return
  try {
    const blob = await yedekIndirBlob(filename)
    if (klasorAdi.value) {
      await yaz(filename, blob)
      toastBildirim.basarili(
        t('sistem.sistem__yedekleme.klasoreKaydedildi', { ad: filename, klasor: klasorAdi.value })
      )
      return
    }
    if (typeof window !== 'undefined' && typeof window.showSaveFilePicker === 'function') {
      try {
        const handle = await window.showSaveFilePicker({ suggestedName: filename })
        const writable = await handle.createWritable()
        await writable.write(blob)
        await writable.close()
        toastBildirim.basarili(t('sistem.sistem__yedekleme.dosyaKaydedildi'))
        return
      } catch (err) {
        if (err?.name === 'AbortError') return
      }
    }
    klasikIndir(filename, blob)
  } catch (err) {
    if (!yetkisizKontrol(err)) {
      const mesaj =
        err?.message === 'IZIN_YOK' || err?.message === 'KLASOR_YOK'
          ? klasorHataMesaji(err)
          : t('sistem.sistem__yedekleme.dosyaIndirilemedi')
      toastBildirim.hata(mesaj)
    }
  }
}

const manuelAl = async () => {
  islemde.value = true
  try {
    const res = await sistemYedeklemeAPI.manuel(manuelTip.value)
    const dosyaAdi = res?.data?.filename || res?.data?.dosyaAdi
    if (klasorAdi.value && manuelSonraKlasore.value && dosyaAdi) {
      try {
        const blob = await yedekIndirBlob(dosyaAdi)
        await yaz(dosyaAdi, blob)
        toastBildirim.basarili(
          t('sistem.sistem__yedekleme.yedekAlindiVeKlasore', { klasor: klasorAdi.value })
        )
      } catch (errYaz) {
        toastBildirim.basarili(t('sistem.sistem__yedekleme.manuelAlindi'))
        toastBildirim.uyari(klasorHataMesaji(errYaz))
      }
    } else {
      toastBildirim.basarili(t('sistem.sistem__yedekleme.manuelAlindi'))
    }
    await yukle()
  } catch (err) {
    if (!yetkisizKontrol(err)) toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const dogrula = async () => {
  islemde.value = true
  try {
    await sistemYedeklemeAPI.dogrula()
    toastBildirim.basarili(t('sistem.sistem__yedekleme.dogrulandi'))
    await yukle()
  } catch (err) {
    if (!yetkisizKontrol(err)) toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const tatbikat = async (filename) => {
  islemde.value = true
  try {
    await sistemYedeklemeAPI.tatbikat(filename)
    toastBildirim.basarili(t('sistem.sistem__yedekleme.tatbikatYapildi'))
    await yukle()
  } catch (err) {
    if (!yetkisizKontrol(err)) toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const cloudSync = async (filename) => {
  islemde.value = true
  try {
    await sistemYedeklemeAPI.cloudSync(filename)
    toastBildirim.basarili(t('sistem.sistem__yedekleme.cloudSyncTamam'))
  } catch (err) {
    if (!yetkisizKontrol(err)) toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const indir = async (yedek) => {
  try {
    const blob = await yedekIndirBlob(yedek.dosyaAdi)
    klasikIndir(yedek.dosyaAdi, blob)
  } catch (err) {
    if (!yetkisizKontrol(err)) toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  }
}

const silSor = (dosyaAdi) => {
  silDosya.value = dosyaAdi
  silAcik.value = true
}

const sil = async () => {
  if (!silDosya.value) return
  islemde.value = true
  try {
    await sistemYedeklemeAPI.sil(silDosya.value)
    toastBildirim.basarili(t('sistem.sistem__yedekleme.sistem__yedekleme__silindi'))
    silAcik.value = false
    await yukle()
  } catch (err) {
    if (!yetkisizKontrol(err)) toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

const geriYukleAc = (dosyaAdi) => {
  geriYukleForm.dosya = dosyaAdi
  geriYukleForm.sifre = ''
  geriYukleForm.gerekce = ''
  geriYukleForm.onay = false
  geriYukleForm.onayTalepId = ''
  geriYukleAcik.value = true
}

const geriYukle = async () => {
  if (!geriYukleForm.dosya) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.secimZorunlu'))
    return
  }
  if (!geriYukleForm.sifre) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.sifreGerekli'))
    return
  }
  if (!String(geriYukleForm.gerekce || '').trim()) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.gerekceZorunlu'))
    return
  }
  if (!geriYukleForm.onay) {
    toastBildirim.uyari(t('sistem.sistem__yedekleme.onayGerekli'))
    return
  }
  islemde.value = true
  try {
    const body = { sifre: geriYukleForm.sifre, gerekce: geriYukleForm.gerekce }
    if (String(geriYukleForm.onayTalepId || '').trim()) {
      const id = Number(geriYukleForm.onayTalepId)
      body.onayTalepId = Number.isFinite(id) ? id : geriYukleForm.onayTalepId
    }
    await sistemYedeklemeAPI.restore(geriYukleForm.dosya, body)
    toastBildirim.basarili(t('sistem.sistem__yedekleme.geriYuklemeTamam'))
    geriYukleAcik.value = false
    await yukle()
  } catch (err) {
    if (!yetkisizKontrol(err)) toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    islemde.value = false
  }
}

onMounted(() => {
  yukle()
  klasoruYukle()
})
</script>

<style scoped>
.sm-sifre-girdi {
  width: 100%;
}
.sm-yedek-klasor {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
}
.sm-yedek-onay {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  font-size: var(--font-md);
  color: var(--text-primary);
}
.sm-zamanlama-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(180px, 100%), 1fr));
  gap: var(--space-3);
  margin-top: var(--space-3);
}
.sm-zamanlama-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
}
.sm-zamanlama-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-md);
  color: var(--text-primary);
}
.sm-zamanlama-ust i {
  color: var(--accent-text);
}
.sm-zamanlama-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.sm-zamanlama-satir strong {
  color: var(--text-primary);
}
.sm-zamanlama-saat {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
</style>
