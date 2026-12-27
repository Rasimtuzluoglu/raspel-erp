<template>
  <div
    class="fatura-detay"
    :class="{ 'print-mode': printMode }"
  >
    <div class="detay-header">
      <div class="detay-baslik-grup">
        <Button
          :label="t('faturaDetay.geri')"
          icon="pi pi-arrow-left"
          class="p-button-text no-print"
          @click="$router.push('/faturalar')"
        />
        <h1 class="detay-baslik">
          {{ sayfaBasligi }}
        </h1>
      </div>
      <div class="detay-ayarlar no-print">
        <SohbetBaglamButonu
          v-if="fatura?.id"
          tur="FATURA"
          :kayit-id="fatura.id"
          :label="t('faturaDetay.sohbetiAc')"
        />
        <AppSegment
          v-model="faturaFiyatli"
          :options="fiyatSecenekleri"
          :aria-etiketi="t('common.gorunum')"
        />
        <Button
          :label="t('faturalar.onizle')"
          icon="pi pi-eye"
          class="p-button-outlined"
          @click="onizle"
        />
        <Button
          v-if="fatura && fatura.durum !== 'IPTAL' && Number(fatura.odenenTutar || 0) === 0"
          :label="t('satis.duzenle')"
          icon="pi pi-pencil"
          class="p-button-outlined no-print"
          @click="$router.push({ name: 'FaturaDuzenle', params: { id: fatura.id } })"
        />
        <Button
          :label="t('faturaDetay.epostaGonder')"
          icon="pi pi-envelope"
          :loading="emailGonderiliyor"
          :disabled="!fatura?.cariHesapAd"
          @click="gonderEmail"
        />
        <Button
          :label="t('faturaGecmis.title')"
          icon="pi pi-history"
          class="p-button-text"
          @click="gecmisAcik = true"
        />
        <Button
          v-if="authStore.isAdmin"
          :label="t('faturaDetay.yenidenHesapla')"
          icon="pi pi-calculator"
          class="p-button-text"
          :loading="yenidenHesaplaniyor"
          @click="yenidenHesapla"
        />
        <Button
          v-if="fatura && fatura.tur === 'SATIS' && fatura.durum === 'KESILDI' && Number(fatura.kalanTutar || 0) > 0"
          :label="t('faturalar.tahsilatAl')"
          icon="pi pi-money-bill"
          @click="$router.push({ name: 'Tahsilat', query: { cariId: fatura.cariHesapId } })"
        />
        <Button
          :label="t('faturaDetay.sablonTasarlaYazdir')"
          icon="pi pi-palette"
          class="p-button-primary"
          @click="tasarimModalAcik = true"
        />
      </div>
    </div>

    <FaturaTasarimModal
      v-if="tasarimModalAcik"
      v-model:visible="tasarimModalAcik"
      :fatura-data="fatura"
    />

    <FaturaGecmisDialog
      v-model:visible="gecmisAcik"
      :fatura="fatura"
    />

    <div
      v-if="loading"
      class="loading"
    >
      <p><i class="pi pi-spin pi-spinner" /> {{ t('common.loading') }}</p>
    </div>

    <div
      v-if="fatura && !loading"
      class="fatura-kagit"
    >
      <div class="fatura-baslik">
        <div class="firma-bilgi">
          <h2>{{ t('faturaDetay.onMuhasebe') }}</h2>
          <p>{{ sirket?.ad || authStore.sirketAdi || 'RasPel ERP' }}</p>
          <p v-if="sirket?.vergiDairesi">
            {{ t('faturaDetay.vergiDairesi') }} {{ sirket.vergiDairesi }}
          </p>
          <p v-if="sirket?.vergiNo">
            {{ t('faturaDetay.vergiNo') }} {{ sirket.vergiNo }}
          </p>
          <p v-if="sirket?.adres">
            {{ sirket.adres }}
          </p>
        </div>
        <div class="fatura-bilgi">
          <div class="fatura-tur-baslik">
            {{ fatura.tur === 'SATIS' ? t('faturaDetay.satisFaturasi') : t('faturaDetay.alisFaturasi') }}
          </div>
          <p><strong>{{ t('faturaDetay.faturaNo') }}</strong> {{ fatura.faturaNumarasi }}</p>
          <p><strong>{{ t('faturaDetay.tarihLabel') }}</strong> {{ formatDate(fatura.tarih) }}</p>
          <p>
            <strong>{{ t('faturaDetay.durumBaslik') }}</strong>
            <span :class="['durum-badge', (fatura.durum || '').toLowerCase()]">{{ durumLabel(fatura.durum) }}</span>
          </p>
          <p><strong>{{ t('faturaDetay.islemiYapan') }}</strong> {{ fatura.olusturanKullaniciAdi }}</p>
          <p v-if="fatura.teslimEden">
            <strong>{{ t('faturaDetay.teslimEden') }}</strong> {{ fatura.teslimEden }}
          </p>
          <p v-if="fatura.teslimDurumu">
            <strong>{{ t('faturaDetay.teslimDurumu') }}</strong>
            <span :class="['teslim-badge', (fatura.teslimDurumu || '').toLowerCase()]">{{
              teslimDurumLabel(fatura.teslimDurumu)
            }}</span>
          </p>
          <p v-if="fatura.teslimNotu">
            <strong>{{ t('faturaDetay.teslimNotu') }}</strong> {{ fatura.teslimNotu }}
          </p>
          <img
            v-if="fatura.teslimFotograf"
            :src="fatura.teslimFotograf"
            class="teslim-fotograf"
            :alt="t('faturaDetay.teslimatFotografi')"
          >
        </div>
      </div>

      <div
        v-if="fatura.cariHesapAd"
        class="cari-bilgi"
      >
        <h2>{{ t('faturaDetay.musteriTedarikciBilgisi') }}</h2>
        <p>
          <strong>{{ fatura.cariHesapAd }}</strong>
        </p>
      </div>

      <div class="fatura-tablo-sarmal">
        <table class="fatura-tablo">
          <thead>
            <tr>
              <th>#</th>
              <th>{{ t('common.description') }}</th>
              <th>{{ t('faturaDetay.adet') }}</th>
              <th v-if="faturaFiyatli">
                {{ t('faturaDetay.birimFiyat') }}
              </th>
              <th v-if="faturaFiyatli">
                {{ t('faturaDetay.iskonto') }}
              </th>
              <th v-if="faturaFiyatli">
                {{ t('faturaDetay.kdv') }}
              </th>
              <th v-if="faturaFiyatli">
                {{ t('faturaDetay.toplam') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="(k, i) in fatura.kalemler"
              :key="k.id"
            >
              <td>{{ i + 1 }}</td>
              <td>{{ k.aciklama }}</td>
              <td>{{ k.adet }}</td>
              <td v-if="faturaFiyatli">
                {{ formatCurrency(k.birimFiyat) }}
              </td>
              <td v-if="faturaFiyatli">
                {{ k.iskontoOrani || 0 }}%
              </td>
              <td v-if="faturaFiyatli">
                {{ k.kdvOrani }}%
              </td>
              <td
                v-if="faturaFiyatli"
                class="text-right"
              >
                {{ formatCurrency(k.tutar) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div
        v-if="faturaFiyatli"
        class="fatura-ozet"
      >
        <div class="ozet-row">
          <span>{{ t('faturaDetay.araToplam') }}</span><span>{{ formatCurrency(fatura.araToplam) }}</span>
        </div>
        <div class="ozet-row">
          <span>{{ t('faturaDetay.kdvToplam') }}</span><span>{{ formatCurrency(fatura.kdv) }}</span>
        </div>
        <div
          v-if="fatura.genelIskontoTutari > 0"
          class="ozet-row"
        >
          <span>{{ t('faturaDetay.genelIskonto') }}</span><span class="negative">-{{ formatCurrency(fatura.genelIskontoTutari) }}</span>
        </div>
        <div class="ozet-row total">
          <span>{{ t('faturaDetay.genelToplam') }}</span><span>{{ formatCurrency(fatura.genelToplam) }}</span>
        </div>
        <div
          v-if="fatura.toplamAgirlik > 0"
          class="ozet-row total"
        >
          <span>{{ t('faturaDetay.toplamAgirlik') }}</span><span>{{ fatura.toplamAgirlik }} kg</span>
        </div>
        <div
          v-if="fatura.odemeDurumu"
          class="ozet-row odeme"
        >
          <span>{{ t('faturaDetay.odemeDurumu') }}</span><span :class="fatura.odemeDurumu === 'ODENDI' ? 'positive' : 'negative'">{{
            odemeDurumLabel(fatura.odemeDurumu)
          }}</span>
        </div>
        <div
          v-if="fatura.odenenTutar > 0"
          class="ozet-row odeme"
        >
          <span>{{ t('faturaDetay.odenen') }}</span><span>{{ formatCurrency(fatura.odenenTutar) }}</span>
        </div>
        <div
          v-if="fatura.kalanTutar > 0"
          class="ozet-row odeme"
        >
          <span>{{ t('faturaDetay.kalan') }}</span><span class="negative">{{ formatCurrency(fatura.kalanTutar) }}</span>
        </div>
      </div>

      <div
        v-if="fatura.aciklama"
        class="fatura-yazi"
      >
        <p><strong>{{ t('faturaDetay.aciklamaBaslik') }}</strong> {{ fatura.aciklama }}</p>
      </div>

      <div class="belgeler no-print">
        <div class="belgeler-baslik">
          <h3><i class="pi pi-paperclip" /> {{ t('faturaDetay.belgeler') }}</h3>
          <div class="belge-yukleme">
            <input
              ref="dosyaInput"
              type="file"
              hidden
              @change="dosyaSecildi"
            >
            <Button
              :label="t('faturaDetay.belgeEkle')"
              icon="pi pi-plus"
              size="small"
              class="p-button-sm p-button-outlined"
              :loading="belgeYukleniyor"
              @click="dosyaInput.click()"
            />
          </div>
        </div>
        <div
          v-if="belgeler && belgeler.length === 0"
          class="belge-bos"
        >
          {{ t('faturaDetay.belgeBos') }}
        </div>
        <div
          v-else
          class="belge-liste"
        >
          <div
            v-for="b in belgeler"
            :key="b.id"
            class="belge-item"
          >
            <i class="pi pi-file belge-ikon" />
            <span class="belge-ad">{{ b.dosyaAdi }}</span>
            <span class="belge-tarih">{{ formatDateTime(b.olusturmaTarihi) }}</span>
            <Button
              icon="pi pi-download"
              class="p-button-rounded p-button-text p-button-sm"
              :title="t('faturaDetay.indir')"
              @click="belgeIndir(b)"
            />
            <Button
              icon="pi pi-trash"
              class="p-button-rounded p-button-text p-button-danger p-button-sm"
              :title="t('common.delete')"
              @click="belgeSil(b.id)"
            />
          </div>
        </div>
      </div>

      <div
        v-if="paraIziVar"
        class="para-izi no-print"
      >
        <div class="para-izi-baslik">
          <h3><i class="pi pi-sitemap" /> {{ t('faturaDetay.paraIzi') }}</h3>
        </div>

        <div
          v-if="paraIzi.irsaliyeId"
          class="para-izi-satir"
        >
          <span class="para-izi-etiket">{{ t('faturaDetay.bagliIrsaliye') }}</span>
          <span class="para-izi-link">#{{ paraIzi.irsaliyeId }}</span>
        </div>

        <div
          v-if="paraIzi.kasaHareketleri?.length"
          class="para-izi-grup"
        >
          <h4>{{ t('faturaDetay.kasaHareketleri') }}</h4>
          <div
            v-for="h in paraIzi.kasaHareketleri"
            :key="`k-${h.id}`"
            class="para-izi-satir"
          >
            <span class="para-izi-etiket">
              <span :class="['hareket-tur', h.tur === 'GIRIS' ? 'giris' : 'cikis']">{{ hareketTuruLabel(h.tur) }}</span>
              {{ h.hesapAd || '-' }}
            </span>
            <span class="para-izi-tutar">{{ formatCurrency(h.tutar) }}</span>
            <span class="para-izi-tarih">{{ formatDate(h.tarih) }}</span>
            <span
              v-if="h.kaynakTip"
              class="para-izi-kaynak"
            >{{ h.kaynakTip }}</span>
          </div>
        </div>

        <div
          v-if="paraIzi.bankaHareketleri?.length"
          class="para-izi-grup"
        >
          <h4>{{ t('faturaDetay.bankaHareketleri') }}</h4>
          <div
            v-for="h in paraIzi.bankaHareketleri"
            :key="`b-${h.id}`"
            class="para-izi-satir"
          >
            <span class="para-izi-etiket">
              <span :class="['hareket-tur', h.tur === 'GIRIS' ? 'giris' : 'cikis']">{{ hareketTuruLabel(h.tur) }}</span>
              {{ h.hesapAd || '-' }}
            </span>
            <span class="para-izi-tutar">{{ formatCurrency(h.tutar) }}</span>
            <span class="para-izi-tarih">{{ formatDate(h.tarih) }}</span>
            <span
              v-if="h.kaynakTip"
              class="para-izi-kaynak"
            >{{ h.kaynakTip }}</span>
          </div>
        </div>

        <div
          v-if="paraIzi.iadeler?.length"
          class="para-izi-grup"
        >
          <h4>{{ t('faturaDetay.iadeler') }}</h4>
          <div
            v-for="i in paraIzi.iadeler"
            :key="`i-${i.id}`"
            class="para-izi-satir"
          >
            <span class="para-izi-etiket">{{ i.tur }} · {{ i.durum }}</span>
            <span class="para-izi-tutar negative">{{ formatCurrency(i.tutar) }}</span>
            <span class="para-izi-tarih">{{ formatDate(i.tarih) }}</span>
          </div>
        </div>
      </div>

      <div class="fatura-alt">
        <p>{{ t('faturaDetay.olusturma') }} {{ formatDateTime(fatura.olusturmaTarihi) }}</p>
      </div>
    </div>

    <div
      v-if="error && !loading"
      class="error-card"
    >
      <Message
        severity="error"
        :text="error"
      />
      <Button
        :label="t('faturaDetay.faturalaraDon')"
        icon="pi pi-arrow-left"
        @click="$router.push('/faturalar')"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, defineAsyncComponent } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useToast } from 'primevue/usetoast'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useConfirm } from 'primevue/useconfirm'
import { useFaturaStore } from '../stores/faturaStore.js'
import AppSegment from '../components/AppSegment.vue'
import { useYakinZamanda } from '../composables/useYakinZamanda.js'
import { belgeAPI, faturaAPI, sirketAPI, pdfAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import SohbetBaglamButonu from '../components/sohbet/SohbetBaglamButonu.vue'
import { formatCurrency } from '../utils/format.js'
import { useI18n } from 'vue-i18n'

// Agir tasarim modali yalnizca acildiginda yuklenir.
const FaturaTasarimModal = defineAsyncComponent(() => import('../components/FaturaTasarimModal.vue'))

const route = useRoute()
const router = useRouter()
const faturaStore = useFaturaStore()
const authStore = useAuthStore()
const win = window
const { t } = useI18n()

const fatura = ref(null)
const sirket = ref(null)
const loading = ref(true)
const error = ref(null)
const printMode = ref(route.query.print === 'true')
const tasarimModalAcik = ref(false)
const gecmisAcik = ref(false)

const onizle = async () => {
  if (!fatura.value?.id) return
  try {
    const r = await pdfAPI.faturaOnizleme(fatura.value.id)
    const url = window.URL.createObjectURL(new Blob([r.data], { type: 'application/pdf' }))
    window.open(url, '_blank')
    setTimeout(() => window.URL.revokeObjectURL(url), 60000)
  } catch (e) {
    toastBildirim.hata(e?.response?.data?.message || t('faturalar.pdfIndirilemedi'))
  }
}

const escListener = (e) => {
  if (e.key === 'Escape') router.push('/faturalar')
}

onMounted(() => {
  window.addEventListener('keydown', escListener)
})

onUnmounted(() => {
  window.removeEventListener('keydown', escListener)
})

const toast = useToast()
const toastBildirim = useToastBildirim()
const confirm = useConfirm()
const dosyaInput = ref(null)
const belgeler = ref([])
const belgeYukleniyor = ref(false)
const emailGonderiliyor = ref(false)

const gonderEmail = async () => {
  if (!fatura.value) return
  emailGonderiliyor.value = true
  try {
    await faturaAPI.gonderEmail(fatura.value.id)
    toast.add({ severity: 'success', summary: t('faturaDetay.gonderildi'), detail: t('faturaDetay.faturaPdfGonderildi'), life: 3000 })
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('faturaDetay.epostaGonderilemedi'))
  }
  emailGonderiliyor.value = false
}

const belgeleriYukle = async () => {
  try {
    const r = await belgeAPI.kayitBelgeleri('FATURA', route.params.id)
    belgeler.value = r.data || []
  } catch {
    /* empty */
  }
}

const paraIzi = ref(null)

const paraIziYukle = async () => {
  try {
    const r = await faturaAPI.paraIzi(route.params.id)
    paraIzi.value = r.data || null
  } catch {
    paraIzi.value = null
  }
}

const yenidenHesaplaniyor = ref(false)

const yenidenHesapla = async () => {
  if (!fatura.value?.id) return
  yenidenHesaplaniyor.value = true
  try {
    const onizleme = (await faturaAPI.yenidenHesapla(fatura.value.id, false)).data
    confirm.require({
      message: t('faturaDetay.yenidenHesaplaOnay', {
        eski: formatCurrency(fatura.value.genelToplam),
        yeni: formatCurrency(onizleme?.genelToplam)
      }),
      header: t('faturaDetay.yenidenHesapla'),
      icon: 'pi pi-exclamation-triangle',
      acceptLabel: t('common.evetKaydet'),
      rejectLabel: t('common.vazgec'),
      accept: async () => {
        try {
          fatura.value = (await faturaAPI.yenidenHesapla(fatura.value.id, true)).data
          toastBildirim.basarili(t('faturaDetay.yenidenHesaplandi'))
        } catch (e) {
          toastBildirim.hata(e?.response?.data?.message || t('faturaDetay.yenidenHesaplanamadi'))
        }
      },
      reject: () => {}
    })
  } catch (e) {
    toastBildirim.hata(e?.response?.data?.message || t('faturaDetay.yenidenHesaplanamadi'))
  } finally {
    yenidenHesaplaniyor.value = false
  }
}

const hareketTuruLabel = (tur) => (tur === 'GIRIS' ? t('faturaDetay.giris') : t('faturaDetay.cikis'))
const paraIziVar = computed(() => {
  if (!paraIzi.value) return false
  return (
    (paraIzi.value.kasaHareketleri?.length || 0) > 0 ||
    (paraIzi.value.bankaHareketleri?.length || 0) > 0 ||
    (paraIzi.value.iadeler?.length || 0) > 0 ||
    paraIzi.value.irsaliyeId != null
  )
})

const dosyaSecildi = async (e) => {
  const file = e.target.files[0]
  if (!file) return
  belgeYukleniyor.value = true
  try {
    await belgeAPI.yukle('FATURA', route.params.id, file)
    toast.add({ severity: 'success', summary: t('faturaDetay.eklendi'), detail: t('faturaDetay.belgeYuklendi'), life: 3000 })
    await belgeleriYukle()
  } catch {
    toastBildirim.hata(t('faturaDetay.belgeYuklenemedi'))
  } finally {
    belgeYukleniyor.value = false
    e.target.value = ''
  }
}

const belgeIndir = async (b) => {
  try {
    const filename = b.url.split('/').pop()
    const res = await belgeAPI.indir(filename)
    const blobUrl = window.URL.createObjectURL(new Blob([res.data]))
    const link = document.createElement('a')
    link.href = blobUrl
    link.setAttribute('download', b.dosyaAdi)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(blobUrl)
  } catch {
    toastBildirim.hata(t('faturaDetay.belgeIndirilemedi'))
  }
}

const belgeSil = (id) => {
  confirm.require({
    message: t('faturaDetay.belgeSilmeOnayi'),
    header: t('common.silmeOnayi'),
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: t('common.evetSil'),
    rejectLabel: t('common.vazgec'),
    accept: async () => {
      try {
        await belgeAPI.sil(id)
        belgeler.value = belgeler.value.filter((b) => b.id !== id)
        toast.add({ severity: 'success', summary: t('faturaDetay.silindi'), detail: t('faturaDetay.belgeSilindi'), life: 3000 })
      } catch {
        toastBildirim.hata(t('faturaDetay.silmeBasarisiz'))
      }
    },
    reject: () => {}
  })
}

const sayfaBasligi = computed(() => {
  if (fatura.value) {
    return fatura.value.tur === 'SATIS' ? t('faturaDetay.satisFaturasi') : t('faturaDetay.alisFaturasi')
  }
  return t('rotaBasliklari.faturaDetayi')
})

const faturaFiyatli = ref(true)
const fiyatSecenekleri = computed(() => [
  { label: t('faturaDetay.fiyatli'), value: true },
  { label: t('faturaDetay.fiyatsiz'), value: false }
])

onMounted(async () => {
  try {
    fatura.value = await faturaStore.getFaturaById(route.params.id)
    useYakinZamanda().kaydet(
      'fatura',
      fatura.value.id,
      `#${fatura.value.faturaNumarasi || fatura.value.id}`,
      fatura.value.cariHesapAd
    )
    belgeleriYukle()
    paraIziYukle()
  } catch (err) {
    error.value = err.response?.data?.message || t('faturaDetay.faturaBulunamadi')
  } finally {
    loading.value = false
  }
  try {
    if (authStore.sirketId) {
      const r = await sirketAPI.getById(authStore.sirketId)
      sirket.value = r.data || null
    }
  } catch {
    /* empty */
  }
  if (printMode.value)
    setTimeout(() => {
      try {
        win.focus()
        win.print()
        if (fatura.value?.id) faturaAPI.yazdirmaKaydet(fatura.value.id, { format: 'A4' }).catch(() => {})
      } catch (e) {
        console.error('Yazdırma hatası:', e)
      }
    }, 300)
})

const durumLabel = (d) => ({ TASLAK: t('faturalar.durumTaslak'), TEKLIF: t('faturalar.durumTeklif'), KESILDI: t('faturalar.durumKesildi'), IPTAL: t('faturalar.durumIptal') })[d] || d
const odemeDurumLabel = (d) => ({ ODENMEDI: t('faturaDetay.odenmedi'), KISMI_ODENDI: t('faturaDetay.kismiOdedi'), ODENDI: t('faturaDetay.odendi') })[d] || d
const teslimDurumLabel = (d) => ({ BEKLIYOR: t('faturalar.durumBekliyor'), YOLDA: t('faturalar.durumYolda'), TESLIM_EDILDI: t('faturalar.durumTeslimEdildi') })[d] || d


import { formatTarih as formatDate, formatTarihKisa as formatDateTime } from '../utils/format.js'
</script>

<style scoped>
.fatura-detay {
  padding: 0;
  max-width: 100%;
}
.detay-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  position: sticky;
  top: 0;
  z-index: 5;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  background: var(--bg-card);
}
@media (max-width: 768px) {
  .detay-header {
    flex-direction: column;
    align-items: stretch;
  }
  .detay-ayarlar {
    flex-wrap: wrap;
  }
}
.detay-baslik-grup {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
  flex: 1 1 auto;
}
.detay-baslik {
  margin: 0;
  min-width: 0;
  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.detay-ayarlar {
  display: flex;
  align-items: center;
  gap: 8px;
}
.loading {
  text-align: center;
  padding: 60px;
  color: var(--text-muted);
}
.fatura-kagit {
  background: var(--bg-card);
  color: var(--text-primary);
  padding: 40px;
  border: 1px solid var(--border);
  border-radius: var(--radius-14);
  max-width: 800px;
  margin: 0 auto;
}
.fatura-baslik {
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 30px;
  border-bottom: 2px solid var(--accent);
  padding-bottom: 20px;
}
.firma-bilgi,
.fatura-bilgi {
  min-width: 0;
  overflow-wrap: anywhere;
}
.fatura-baslik h1,
.fatura-baslik .fatura-tur-baslik {
  color: var(--accent-text);
  font-size: var(--font-22);
  font-weight: var(--weight-bold);
  margin: 0 0 10px 0;
}
.fatura-baslik h2 {
  color: var(--text-primary);
  margin: 0 0 10px 0;
}
.firma-bilgi p,
.fatura-bilgi p {
  margin: 3px 0;
  font-size: var(--font-md);
}
.cari-bilgi {
  background: var(--bg-muted);
  padding: 15px;
  border-radius: var(--radius-xs);
  margin-bottom: 20px;
}
.cari-bilgi h2 {
  margin: 0 0 8px 0;
  font-size: var(--font-lg);
  color: var(--text-muted);
}
.cari-bilgi p {
  margin: 0;
  font-size: var(--font-16);
}
.fatura-tablo-sarmal {
  width: 100%;
  max-width: 100%;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
  overscroll-behavior-x: contain;
  margin-bottom: 20px;
}
.fatura-tablo {
  width: 100%;
  min-width: 100%;
  border-collapse: collapse;
}
.fatura-tablo th {
  background: var(--accent);
  color: var(--accent-contrast, var(--white));
  padding: 10px;
  text-align: left;
  font-size: var(--font-md);
}
.fatura-tablo td {
  padding: 10px;
  border-bottom: 1px solid var(--border);
  font-size: var(--font-md);
}
.fatura-tablo tr:nth-child(even) {
  background: var(--bg-muted);
}
.text-right {
  text-align: right;
}
.fatura-ozet {
  margin-left: auto;
  width: 300px;
  background: var(--bg-muted);
  padding: 15px;
  border-radius: var(--radius-md);
}
.ozet-row {
  display: flex;
  justify-content: space-between;
  padding: 5px 0;
  font-size: var(--font-lg);
}
.ozet-row.total {
  font-weight: bold;
  font-size: var(--font-18);
  border-top: 2px solid var(--accent);
  margin-top: 5px;
  padding-top: 10px;
}
.ozet-row.odeme {
  font-size: var(--font-md);
  color: var(--text-muted);
}
.ozet-row .negative {
  color: var(--danger-text);
}
/* Fatura kagidi her temada beyaz zeminli baski onizlemesidir; koyu tema
   danger token'i burada AA vermez. */
.fatura-kagit .negative {
  color: var(--danger-on-soft);
}
.ozet-row .positive {
  color: var(--success-text);
}
.fatura-yazi {
  margin-top: 20px;
  padding: 15px;
  background: var(--warning-soft);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-xs);
}
.belgeler {
  margin-top: 20px;
  padding: 15px;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
}
.belgeler-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.belgeler-baslik h3 {
  margin: 0;
  font-size: var(--font-15);
  display: flex;
  align-items: center;
  gap: 8px;
}
.belge-bos {
  font-size: var(--font-md);
  color: var(--text-muted);
}
.belge-liste {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.belge-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
}
.belge-ikon {
  color: var(--accent-text);
  font-size: var(--font-16);
}
.belge-ad {
  flex: 1;
  font-size: var(--font-md);
  word-break: break-all;
}
.belge-tarih {
  font-size: var(--font-xs);
  color: var(--text-muted);
  white-space: nowrap;
}
@media print {
  .belgeler {
    display: none !important;
  }
}
.fatura-alt {
  margin-top: 30px;
  text-align: center;
  color: var(--gray-400);
  font-size: var(--font-xs);
  border-top: 1px solid var(--gray-150);
  padding-top: 15px;
}
.para-izi {
  margin-top: 24px;
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  padding: 16px;
  background: var(--surface-2, color-mix(in srgb, var(--slate-400) 6%, transparent));
}
.para-izi-baslik h3 {
  margin: 0 0 12px;
  font-size: var(--font-15);
  display: flex;
  align-items: center;
  gap: 8px;
}
.para-izi-grup {
  margin-top: 12px;
}
.para-izi-grup h4 {
  margin: 0 0 6px;
  font-size: var(--font-md);
  color: var(--text-secondary);
}
.para-izi-satir {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 0;
  border-bottom: 1px dashed var(--border);
  font-size: var(--font-md);
}
.para-izi-etiket {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}
.para-izi-tutar {
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.para-izi-tarih {
  color: var(--text-muted);
  font-size: var(--font-xs);
  min-width: 90px;
  text-align: right;
}
.para-izi-kaynak {
  font-size: var(--font-xs);
  padding: 2px 8px;
  border-radius: var(--radius-lg);
  background: color-mix(in srgb, var(--blue-400) 15%, transparent);
  color: var(--accent-text);
}
.para-izi-link {
  color: var(--accent-text);
  font-weight: 600;
}
.hareket-tur {
  font-size: var(--font-xs);
  font-weight: 700;
  padding: 1px 7px;
  border-radius: var(--radius-md);
}
.hareket-tur.giris {
  background: var(--success-soft);
  color: var(--success-text);
}
.hareket-tur.cikis {
  background: var(--danger-soft);
  color: var(--danger-text);
}
.durum-badge {
  display: inline-flex;
  align-items: center;
  padding: 4px 12px;
  border-radius: var(--radius-20);
  font-size: var(--font-xs);
  font-weight: bold;
  white-space: nowrap;
}
.teslim-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 10px;
  border-radius: var(--radius-20);
  font-size: var(--font-xs);
  font-weight: 600;
  white-space: nowrap;
}
.teslim-badge.bekliyor {
  background: var(--warning-soft);
  color: var(--warning-text);
}
.teslim-badge.yolda {
  background: var(--info-soft);
  color: var(--info-text);
}
.teslim-badge.teslim_edildi {
  background: var(--success-soft);
  color: var(--success-text);
}
.teslim-fotograf {
  margin-top: 10px;
  max-width: 260px;
  max-height: 180px;
  border-radius: var(--radius-lg);
  border: 1px solid var(--border);
}
.durum-badge.taslak {
  background: var(--warning-soft);
  color: var(--warning-text);
}
.durum-badge.teklif {
  background: var(--info-soft);
  color: var(--info-text);
}
.durum-badge.kesildi {
  background: var(--success-soft);
  color: var(--success-text);
}
.durum-badge.iptal {
  background: var(--bg-muted);
  color: var(--text-muted);
}
.error-card {
  text-align: center;
  padding: 60px;
}

@media (max-width: 600px) {
  .fatura-kagit {
    padding: 16px;
  }
  .fatura-baslik {
    flex-direction: column;
    gap: 12px;
    margin-bottom: 20px;
    padding-bottom: 14px;
  }
}

@media print {
  @page {
    size: A4;
    margin: 10mm;
  }
  .no-print {
    display: none !important;
  }
  /* visibility yerine display: yalnizca fatura kagidinin ATALARI gorunur kalir,
     diger her sey akistan cikar. Once `visibility:hidden` kullaniliyordu; gizli
     icerik YUKSEKLIK kaplamaya devam ettigi icin basina bos sayfa(lar) cikiyor
     ve kenar kaymalari olusuyordu. */
  /* Sadece fatura kagidi ve onu kapsayan atalar kalir. Genel `body` secicisi
     scoped CSS'te `body[data-v-*]` olarak derlenip eslesmedigi icin
     `:global(...)` ile yazilir; modal acikken bu izolasyon devre disi kalir. */
  :global(body:not(.fatura-tasarim-acik) :not(.fatura-kagit):not(.fatura-kagit *):not(:has(.fatura-kagit))) {
    display: none !important;
  }
  .fatura-kagit {
    box-shadow: none;
    padding: 0;
    max-width: 100%;
    border: none;
    border-radius: 0;
    /* Yazdırmada tema ne olursa olsun beyaz kağıt + koyu metin. */
    background: var(--white) !important;
    color: var(--gray-900) !important;
  }
  /* Tablo basliklari her sayfada tekrarlansin, satirlar bolunmesin.
     Ekranda yatay kaydirma icin kullanilan sarmalayici baskiya karismaz. */
  .fatura-tablo-sarmal {
    overflow: visible !important;
    margin-bottom: 20px;
  }
  .fatura-tablo {
    min-width: 0;
  }
  .fatura-kagit .fatura-tablo thead {
    display: table-header-group;
  }
  .fatura-kagit .fatura-tablo tr {
    break-inside: avoid;
  }
  .fatura-kagit .cari-bilgi,
  .fatura-kagit .fatura-ozet,
  .fatura-kagit .fatura-yazi,
  .fatura-kagit .fatura-tablo tr:nth-child(even) {
    background: var(--gray-50) !important;
  }
  .fatura-kagit .fatura-baslik h2,
  .fatura-kagit .cari-bilgi h2,
  .fatura-kagit .ozet-row.odeme {
    color: var(--gray-700) !important;
  }
  .fatura-detay {
    padding: 0;
    background: white;
  }
  .durum-badge.kesildi {
    border: 1px solid var(--green-850);
  }
}
</style>
