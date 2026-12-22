<template>
  <div class="teslimat-sayfasi">
    <PageHeader
      :title="t('teslimatlar.title')"
      icon="pi pi-truck"
    >
      <template #actions>
        <Button
          :label="t('teslimatlar.excel')"
          icon="pi pi-file-excel"
          class="p-button-outlined"
          :loading="excelYukleniyor"
          @click="excelIndir"
        />
        <Button
          icon="pi pi-refresh"
          :aria-label="$t('common.refresh')"
          class="p-button-text p-button-sm"
          :loading="yukleniyor"
          @click="boardYukle"
        />
      </template>
    </PageHeader>

    <div
      v-if="hata"
      class="board-hata"
      role="alert"
      data-test="teslimat-board-hata"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ hata }}</span>
      <button
        type="button"
        class="board-hata-buton"
        @click="boardYukle"
      >
        {{ t('common.tekrarDene') }}
      </button>
    </div>

    <!-- Özet çipleri: büyük KPI kartları yerine tek satır. -->
    <div
      class="board-ozet"
      data-test="teslimat-board-ozet"
    >
      <div
        v-for="cip in ozetCipleri"
        :key="cip.anahtar"
        class="board-ozet-cip"
        :class="`board-ozet-cip--${cip.anahtar}`"
      >
        <span>{{ cip.etiket }}</span>
        <strong>{{ cip.deger }}</strong>
      </div>
    </div>

    <div class="board-kontrol">
      <div
        class="board-sekme-grup"
        role="group"
        :aria-label="t('teslimatlar.boardGunFiltresi')"
      >
        <button
          v-for="secenek in gunler"
          :key="secenek.deger"
          type="button"
          class="board-sekme"
          :class="{ aktif: gun === secenek.deger }"
          :aria-pressed="gun === secenek.deger"
          :data-test="`teslimat-gun-${secenek.deger}`"
          @click="gun = secenek.deger"
        >
          {{ secenek.etiket }}
        </button>
      </div>

      <div
        class="board-sekme-grup"
        role="group"
        :aria-label="t('teslimatlar.boardSoforFiltresi')"
      >
        <button
          type="button"
          class="board-sekme"
          :class="{ aktif: soforId === null }"
          :aria-pressed="soforId === null"
          data-test="teslimat-sofor-tumu"
          @click="soforId = null"
        >
          {{ t('teslimatlar.tumu') }}
        </button>
        <button
          v-for="sofor in soforler"
          :key="sofor.id"
          type="button"
          class="board-sekme"
          :class="{ aktif: soforId === sofor.id }"
          :aria-pressed="soforId === sofor.id"
          :data-test="`teslimat-sofor-${sofor.id}`"
          @click="soforId = sofor.id"
        >
          {{ sofor.ad }}
        </button>
        <button
          v-if="atanmamisVar"
          type="button"
          class="board-sekme"
          :class="{ aktif: soforId === 'YOK' }"
          :aria-pressed="soforId === 'YOK'"
          data-test="teslimat-sofor-yok"
          @click="soforId = 'YOK'"
        >
          {{ t('teslimatlar.boardSoforYok') }}
        </button>
      </div>

      <label class="board-arama">
        <i
          class="pi pi-search"
          aria-hidden="true"
        />
        <input
          v-model="arama"
          type="search"
          :placeholder="t('teslimatlar.boardArama')"
          :aria-label="t('teslimatlar.boardArama')"
          data-test="teslimat-arama"
        >
      </label>
    </div>

    <!-- Mobil: kolonlar yerine segment sekmeleri. -->
    <div
      class="board-segmentler"
      role="tablist"
      :aria-label="t('teslimatlar.boardKolonlari')"
    >
      <button
        v-for="kolon in kolonlar"
        :key="kolon.anahtar"
        type="button"
        role="tab"
        class="board-segment"
        :class="{ aktif: mobilKolon === kolon.anahtar }"
        :aria-selected="mobilKolon === kolon.anahtar"
        :data-test="`teslimat-segment-${kolon.anahtar}`"
        @click="mobilKolon = kolon.anahtar"
      >
        <span>{{ kolon.baslik }}</span>
        <span class="board-segment-adet">{{ kolon.liste.length }}</span>
      </button>
    </div>

    <div
      v-if="yukleniyor && !board.length"
      class="board-iskelet"
      aria-hidden="true"
    >
      <span
        v-for="n in 3"
        :key="`board-iskelet-${n}`"
        class="board-iskelet-kolon"
      />
    </div>

    <div
      v-else
      class="board"
      data-test="teslimat-board"
    >
      <section
        v-for="kolon in kolonlar"
        :key="kolon.anahtar"
        class="board-kolon"
        :class="[`board-kolon--${kolon.anahtar.toLowerCase()}`, { 'board-kolon--mobil-aktif': mobilKolon === kolon.anahtar }]"
        :data-test="`teslimat-kolon-${kolon.anahtar}`"
      >
        <header class="board-kolon-baslik">
          <h2>{{ kolon.baslik }}</h2>
          <span class="board-kolon-adet">{{ kolon.liste.length }}</span>
        </header>
        <div class="board-kolon-govde">
          <EmptyState
            v-if="!kolon.liste.length"
            icon="pi pi-inbox"
            :message="t('teslimatlar.boardKolonBos')"
          />
          <TeslimatBoardKarti
            v-for="teslim in kolon.liste"
            :key="teslim.id"
            :teslimat="teslim"
            @sec="detayAc"
          />
        </div>
      </section>
    </div>

    <TeslimatDetayCekmecesi
      v-model:visible="detayAcik"
      :teslimat="detayTeslimat"
      :gecmis="gecmis"
      :gecmis-yukleniyor="gecmisYukleniyor"
      :islemde="durumIslemde"
      @yolda="(teslim) => durumGuncelle(teslim, 'YOLDA')"
      @imzala="teslimModalAc"
      @iptal="iptalAc"
      @foto="fotoSecAc"
      @fis="fisAc"
      @paylas="teslimPaylas"
      @durum-sec="detayDurumSec"
    />

    <input
      ref="fotoInput"
      type="file"
      accept="image/*"
      hidden
      @change="fotoSecildi"
    >

    <AppDialog
      v-model:visible="imzaModal"
      :modal="true"
      :header="t('teslimatlar.dijitalTeslimat')"
      size="sm"
    >
      <div class="imza-modal-icerik">
        <div class="imza-alan-grup">
          <label>{{ t('teslimatlar.teslimAlanZorunlu') }}</label>
          <InputText
            v-model="imzaForm.teslimAlanAd"
            :placeholder="t('teslimatlar.teslimAlanPlaceholder')"
            class="w-full"
          />
        </div>
        <div class="imza-alan-grup">
          <label>{{ t('teslimatlar.teslimNotu') }}</label>
          <Textarea
            v-model="imzaForm.teslimNotu"
            rows="2"
            :placeholder="t('teslimatlar.teslimNotuPlaceholder')"
            class="w-full"
          />
        </div>
        <div class="imza-alan-grup">
          <ImzaPad
            ref="imzaPadRef"
            :etiket="t('teslimatlar.dijitalImza')"
          />
        </div>
        <div class="imza-alan-grup imza-foto-satir">
          <label class="foto-sec-etiket">
            <i class="pi pi-camera" /> {{ t('teslimatlar.teslimFotografiOpsiyonel') }}
            <input
              type="file"
              accept="image/*"
              hidden
              @change="imzaFotoSec"
            >
          </label>
          <button
            type="button"
            class="konum-btn"
            @click="konumAl"
          >
            <i class="pi pi-map-marker" /> {{ t('teslimatlar.konumAl') }}
          </button>
        </div>
        <small
          v-if="imzaForm.teslimKonum"
          class="konum-bilgi"
        >
          <i class="pi pi-map-marker" /> {{ imzaForm.teslimKonum }}
        </small>
      </div>
      <template #footer>
        <Button
          :label="t('common.cancel')"
          icon="pi pi-times"
          class="p-button-text"
          @click="imzaModal = false"
        />
        <Button
          :label="t('teslimatlar.teslimatiOnayla')"
          icon="pi pi-check"
          class="p-button-success"
          :loading="teslimEdiliyor"
          @click="teslimatiTamamla"
        />
      </template>
    </AppDialog>

    <AppDialog
      v-model:visible="iptalDialog"
      :modal="true"
      :header="t('teslimatlar.iptalBaslik')"
      size="xs"
    >
      <div class="imza-modal-icerik">
        <div class="imza-alan-grup">
          <label>{{ t('teslimatlar.iptalSebebi') }}</label>
          <Textarea
            v-model="iptalSebebi"
            rows="3"
            class="w-full"
            :placeholder="t('teslimatlar.iptalSebebiOrnek')"
          />
        </div>
        <p class="iptal-bilgi">
          {{ t('teslimatlar.iptalBilgi') }}
        </p>
      </div>
      <template #footer>
        <Button
          :label="t('teslimatlar.iadeOlustur')"
          icon="pi pi-undo"
          class="p-button-outlined"
          @click="iadeOlustur"
        />
        <Button
          :label="t('common.vazgec')"
          icon="pi pi-times"
          class="p-button-text"
          @click="iptalDialog = false"
        />
        <Button
          :label="t('teslimatlar.iptalEt')"
          icon="pi pi-ban"
          class="p-button-danger"
          @click="iptalKaydet"
        />
      </template>
    </AppDialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { teslimatAPI, excelAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useI18n } from 'vue-i18n'
import { formatTarih, getLocalDateString } from '../utils/format.js'
import ImzaPad from '../components/ImzaPad.vue'
import AppDialog from '../components/AppDialog.vue'
import TeslimatBoardKarti from '../components/teslimat/TeslimatBoardKarti.vue'
import TeslimatDetayCekmecesi from '../components/teslimat/TeslimatDetayCekmecesi.vue'

const toastBildirim = useToastBildirim()
const router = useRouter()
const route = useRoute()
const { t } = useI18n()

const board = ref([])
const yukleniyor = ref(false)
const hata = ref(null)

// Filtreler
const gun = ref('TUMU')
const soforId = ref(null)
const arama = ref('')
const mobilKolon = ref('BEKLEMEDE')

// Çekmece
const detayAcik = ref(false)
const detayTeslimat = ref(null)
const gecmis = ref([])
const gecmisYukleniyor = ref(false)
const durumIslemde = ref(false)

// İmza / iptal / foto
const imzaModal = ref(false)
const imzaHedef = ref(null)
const imzaForm = ref({ teslimAlanAd: '', teslimNotu: '', teslimKonum: '' })
const teslimEdiliyor = ref(false)
const imzaPadRef = ref(null)
const imzaFoto = ref(null)
const iptalDialog = ref(false)
const iptalTeslimat = ref(null)
const iptalSebebi = ref('')
const fotoInput = ref(null)
const fotoHedef = ref(null)
const excelYukleniyor = ref(false)

const bugunStr = getLocalDateString()
const yarinStr = getLocalDateString(new Date(Date.now() + 86400000))

const gunler = computed(() => [
  { deger: 'TUMU', etiket: t('teslimatlar.tumu') },
  { deger: 'BUGUN', etiket: t('teslimatlar.bugun') },
  { deger: 'YARIN', etiket: t('teslimatlar.boardYarin') },
  { deger: 'TARIHSIZ', etiket: t('teslimatlar.boardTarihsiz') }
])

const boardYukle = async () => {
  yukleniyor.value = true
  hata.value = null
  try {
    const cevap = await teslimatAPI.board()
    board.value = Array.isArray(cevap.data) ? cevap.data : []
  } catch (err) {
    hata.value = err?.response?.data?.message || t('teslimatlar.hataTeslimatYukleme')
    board.value = []
  } finally {
    yukleniyor.value = false
  }
}

const soforler = computed(() => {
  const harita = new Map()
  for (const teslim of board.value) {
    if (teslim?.driverId == null) continue
    if (!harita.has(teslim.driverId)) {
      harita.set(teslim.driverId, {
        id: teslim.driverId,
        ad: teslim.driverAd || `#${teslim.driverId}`
      })
    }
  }
  return [...harita.values()].sort((a, b) => a.ad.localeCompare(b.ad, 'tr'))
})

const atanmamisVar = computed(() => board.value.some((teslim) => teslim?.driverId == null))

const gunUygun = (teslim) => {
  if (gun.value === 'BUGUN') return teslim?.beklenenTeslimTarihi === bugunStr
  if (gun.value === 'YARIN') return teslim?.beklenenTeslimTarihi === yarinStr
  if (gun.value === 'TARIHSIZ') return !teslim?.beklenenTeslimTarihi
  return true
}

const soforUygun = (teslim) => {
  if (soforId.value === null) return true
  if (soforId.value === 'YOK') return teslim?.driverId == null
  return teslim?.driverId === soforId.value
}

const aramaUygun = (teslim) => {
  const sorgu = arama.value.trim().toLowerCase()
  if (!sorgu) return true
  return [teslim?.musteriAdi, teslim?.faturaNumarasi, teslim?.teslimatAdresi, teslim?.driverAd]
    .some((deger) => String(deger || '').toLowerCase().includes(sorgu))
}

const gorunen = computed(() => {
  const liste = board.value.filter((teslim) => gunUygun(teslim) && soforUygun(teslim) && aramaUygun(teslim))
  return [...liste].sort((a, b) => {
    const tarihA = a?.beklenenTeslimTarihi || '9999-12-31'
    const tarihB = b?.beklenenTeslimTarihi || '9999-12-31'
    return tarihA.localeCompare(tarihB) || (a?.id || 0) - (b?.id || 0)
  })
})

const ozetCipleri = computed(() => [
  {
    anahtar: 'bekleyen',
    etiket: t('teslimatlar.boardBekleyen'),
    deger: gorunen.value.filter((teslim) => teslim.durum === 'BEKLEMEDE').length
  },
  {
    anahtar: 'yolda',
    etiket: t('teslimatlar.kpiYolda'),
    deger: gorunen.value.filter((teslim) => teslim.durum === 'YOLDA').length
  },
  {
    anahtar: 'teslim',
    etiket: t('teslimatlar.kpiTeslim'),
    deger: gorunen.value.filter((teslim) => teslim.durum === 'TESLIM_EDILDI').length
  },
  {
    anahtar: 'geciken',
    etiket: t('teslimatlar.kpiGeciken'),
    deger: gorunen.value.filter((teslim) => teslim.gecikti).length
  }
])

const kolonlar = computed(() => [
  {
    anahtar: 'BEKLEMEDE',
    baslik: t('teslimatlar.boardBekleyen'),
    liste: gorunen.value.filter((teslim) => teslim.durum === 'BEKLEMEDE')
  },
  {
    anahtar: 'YOLDA',
    baslik: t('teslimatlar.kpiYolda'),
    liste: gorunen.value.filter((teslim) => teslim.durum === 'YOLDA')
  },
  {
    anahtar: 'TAMAMLANAN',
    baslik: t('teslimatlar.boardTamamlanan'),
    liste: gorunen.value.filter((teslim) => teslim.durum === 'TESLIM_EDILDI' || teslim.durum === 'IPTAL')
  }
])

const gecmisYukle = async (id) => {
  gecmis.value = []
  gecmisYukleniyor.value = true
  try {
    const cevap = await teslimatAPI.gecmis(id)
    gecmis.value = Array.isArray(cevap.data) ? cevap.data : []
  } catch {
    gecmis.value = []
  } finally {
    gecmisYukleniyor.value = false
  }
}

const detayAc = async (teslim) => {
  detayTeslimat.value = teslim
  detayAcik.value = true
  await gecmisYukle(teslim.id)
}

const detayDurumSec = (yeniDurum) => {
  const teslim = detayTeslimat.value
  if (!teslim || yeniDurum === teslim.durum) return
  if (yeniDurum === 'TESLIM_EDILDI') {
    teslimModalAc(teslim)
    return
  }
  if (yeniDurum === 'IPTAL') {
    iptalAc(teslim)
    return
  }
  durumGuncelle(teslim, yeniDurum)
}

const detayiTazele = async (id) => {
  await boardYukle()
  if (!detayAcik.value) return
  const guncel = board.value.find((teslim) => teslim.id === id) || null
  detayTeslimat.value = guncel
  if (guncel) await gecmisYukle(guncel.id)
}

const durumGuncelle = async (teslim, yeniDurum, sebep = null) => {
  // İptal (başarısız teslimat) sebebi zorunlu: iade/dönüş kararı bu bilgiye dayanır.
  if (yeniDurum === 'IPTAL' && !sebep) {
    iptalAc(teslim)
    return
  }
  durumIslemde.value = true
  try {
    await teslimatAPI.durumGuncelle(teslim.id, yeniDurum, sebep)
    toastBildirim.basarili(t('teslimatlar.durumGuncellendi'))
    await detayiTazele(teslim.id)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('teslimatlar.hataDurumGuncelleme'))
  } finally {
    durumIslemde.value = false
  }
}

const iptalAc = (teslim) => {
  iptalTeslimat.value = teslim
  iptalSebebi.value = ''
  iptalDialog.value = true
}

const iptalKaydet = async () => {
  if (!iptalSebebi.value.trim()) {
    toastBildirim.uyari(t('teslimatlar.iptalSebebiZorunlu'))
    return
  }
  const teslim = iptalTeslimat.value
  iptalDialog.value = false
  await durumGuncelle(teslim, 'IPTAL', iptalSebebi.value.trim())
}

const iadeOlustur = () => {
  const teslim = iptalTeslimat.value
  iptalDialog.value = false
  const query = teslim?.faturaId ? { faturaId: teslim.faturaId } : {}
  router.push({ name: 'Iadeler', query })
}

const fotoSecAc = (teslim) => {
  fotoHedef.value = teslim
  fotoInput.value?.click()
}

const fotoSecildi = async (event) => {
  const dosya = event.target.files?.[0]
  if (!dosya || !fotoHedef.value) return
  const teslim = fotoHedef.value
  try {
    const cevap = await teslimatAPI.fotoYukle(teslim.id, dosya)
    teslim.teslimatFoto = cevap.data?.teslimatFoto || teslim.teslimatFoto
    toastBildirim.basarili(t('teslimatlar.fotografYuklendi'))
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('teslimatlar.fotografYuklenemedi'))
  } finally {
    event.target.value = ''
  }
}

const teslimModalAc = (teslim) => {
  imzaHedef.value = teslim
  imzaForm.value = { teslimAlanAd: '', teslimNotu: '', teslimKonum: '' }
  imzaFoto.value = null
  imzaModal.value = true
  nextTick(() => imzaPadRef.value?.hazirla())
}

const imzaFotoSec = (event) => {
  imzaFoto.value = event.target.files?.[0] || null
}

const konumAl = () => {
  if (!navigator.geolocation) return
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      imzaForm.value.teslimKonum = `${pos.coords.latitude.toFixed(5)}, ${pos.coords.longitude.toFixed(5)}`
    },
    () => {},
    { enableHighAccuracy: true, timeout: 10000 }
  )
}

const teslimatiTamamla = async () => {
  if (!imzaHedef.value?.id) return
  if (!imzaForm.value.teslimAlanAd?.trim()) {
    toastBildirim.uyari(t('teslimatlar.teslimAlanZorunlu'))
    return
  }
  if (imzaPadRef.value?.bosMu?.() !== false) {
    toastBildirim.uyari(t('teslimatlar.imzaZorunlu'))
    return
  }
  teslimEdiliyor.value = true
  const id = imzaHedef.value.id
  try {
    const blob = await imzaPadRef.value.toBlob()
    if (!blob) {
      toastBildirim.uyari(t('teslimatlar.imzaZorunlu'))
      return
    }
    const dosya = new File([blob], `imza-${id}.png`, { type: 'image/png' })
    await teslimatAPI.teslimEt(id, imzaForm.value, dosya)
    // Teslim fotoğrafı varsa ayrıca yükle (opsiyonel).
    if (imzaFoto.value) {
      try {
        await teslimatAPI.fotoYukle(id, imzaFoto.value)
      } catch {
        /* fotoğraf yüklenemedi; teslim yine de tamam */
      }
    }
    toastBildirim.basarili(t('teslimatlar.teslimEdildi'))
    imzaModal.value = false
    await detayiTazele(id)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('teslimatlar.teslimEdilemedi'))
  } finally {
    teslimEdiliyor.value = false
  }
}

const fisAc = async (teslim) => {
  try {
    const res = await teslimatAPI.fis(teslim.id)
    const url = window.URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }))
    window.open(url, '_blank')
    setTimeout(() => window.URL.revokeObjectURL(url), 60000)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('teslimatlar.fisAcilamadi'))
  }
}

const teslimPaylas = (teslim) => {
  const satirlar = [
    t('teslimatlar.fisBaslik'),
    `${t('teslimatlar.faturaNo', { id: teslim.faturaId })}: ${teslim.faturaNumarasi || '#' + teslim.faturaId}`,
    `${t('teslimatlar.musteri')}: ${teslim.musteriAdi || '-'}`,
    `${t('teslimatlar.teslimAlanEtiket')}: ${teslim.teslimAlanAd || '-'}`,
    teslim.teslimTarihi ? `${t('teslimatlar.teslimTarihiEtiket')}: ${formatTarih(teslim.teslimTarihi)}` : null,
    `${t('teslimatlar.teslimEdenEtiket')}: ${teslim.teslimEdenAd || '-'}`
  ].filter(Boolean)
  window.open(`https://api.whatsapp.com/send?text=${encodeURIComponent(satirlar.join('\n'))}`, '_blank')
}

const excelIndir = async () => {
  excelYukleniyor.value = true
  try {
    const params = {}
    if (typeof soforId.value === 'number') params.driverId = soforId.value
    const res = await excelAPI.teslimatlar(params)
    const url = window.URL.createObjectURL(
      new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    )
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `teslimatlar-${new Date().toISOString().slice(0, 10)}.xlsx`)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
    toastBildirim.basarili(t('teslimatlar.excelIndirildi'))
  } catch {
    toastBildirim.hata(t('teslimatlar.excelHata'))
  } finally {
    excelYukleniyor.value = false
  }
}

onMounted(() => {
  // 360° görünümlerden çapraz gezinme: şoför aramasını uygula.
  const sofor = route?.query?.sofor
  if (typeof sofor === 'string' && sofor.trim()) arama.value = sofor.trim()
  boardYukle()
})
</script>

<style scoped>
.teslimat-sayfasi {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.board-hata {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 12px;
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-lg);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-xs);
}
.board-hata-buton {
  margin-left: auto;
  padding: 3px 9px;
  border: 1px solid currentColor;
  border-radius: var(--radius-sm);
  background: transparent;
  color: inherit;
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
}
.board-ozet {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.board-ozet-cip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
}
.board-ozet-cip strong {
  color: var(--text-primary);
  font-size: var(--font-md);
  font-variant-numeric: tabular-nums;
}
.board-ozet-cip--bekleyen {
  border-color: var(--warning-border);
}
.board-ozet-cip--yolda {
  border-color: var(--info-border);
}
.board-ozet-cip--teslim {
  border-color: var(--success-border);
}
.board-ozet-cip--geciken {
  border-color: var(--danger-border);
}
.board-ozet-cip--geciken strong {
  color: var(--danger-text);
}
.board-kontrol {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}
.board-sekme-grup {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  min-width: 0;
}
.board-sekme {
  padding: 5px 11px;
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
  white-space: nowrap;
}
.board-sekme:hover,
.board-sekme:focus-visible {
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.board-sekme.aktif {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}
.board-arama {
  display: flex;
  flex: 1 1 240px;
  align-items: center;
  gap: 6px;
  min-width: 180px;
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.board-arama i {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.board-arama input {
  flex: 1;
  min-width: 0;
  border: 0;
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-xs);
  font-family: inherit;
  outline: none;
}
.board-segmentler {
  display: none;
}
.board {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  align-items: start;
  gap: 12px;
}
.board-kolon {
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-width: 0;
}
.board-kolon-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 2px;
}
.board-kolon-baslik h2 {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.05em;
  text-transform: uppercase;
}
.board-kolon-adet {
  min-width: 20px;
  padding: 1px 7px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 700;
  text-align: center;
}
.board-kolon-govde {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
  min-height: 140px;
  padding: 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  background: var(--bg-primary);
}
.board-kolon--beklemede .board-kolon-govde {
  border-top: 2px solid var(--warning-border);
}
.board-kolon--yolda .board-kolon-govde {
  border-top: 2px solid var(--info-border);
}
.board-kolon--tamamlanan .board-kolon-govde {
  border-top: 2px solid var(--success-border);
}
.board-iskelet {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}
.board-iskelet-kolon {
  height: 220px;
  border-radius: var(--radius-xl);
  background: var(--bg-muted);
  animation: board-parla 1.4s ease-in-out infinite;
}
@keyframes board-parla {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.85;
  }
}
@media (prefers-reduced-motion: reduce) {
  .board-iskelet-kolon {
    animation: none;
  }
}
.imza-modal-icerik {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.imza-alan-grup label {
  display: block;
  margin-bottom: 4px;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
}
.imza-foto-satir {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}
.foto-sec-etiket,
.konum-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
  cursor: pointer;
}
.foto-sec-etiket:hover,
.konum-btn:hover {
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.konum-bilgi {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.iptal-bilgi {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
  line-height: 1.45;
}
@media (max-width: 768px) {
  .board-kontrol {
    flex-direction: column;
    align-items: stretch;
  }
  .board-sekme-grup {
    overflow-x: auto;
    flex-wrap: nowrap;
    padding-bottom: 2px;
  }
  .board-arama {
    flex: 1 1 auto;
    width: 100%;
  }
  .board-segmentler {
    display: flex;
    gap: 5px;
  }
  .board-segment {
    display: inline-flex;
    flex: 1;
    align-items: center;
    justify-content: center;
    gap: 6px;
    min-height: 36px;
    padding: 6px 8px;
    border: 1px solid var(--border);
    border-radius: var(--radius-md);
    background: var(--bg-card);
    color: var(--text-secondary);
    font-size: var(--font-xs);
    font-weight: 600;
    font-family: inherit;
    cursor: pointer;
  }
  .board-segment.aktif {
    border-color: var(--accent-border);
    background: var(--accent-soft);
    color: var(--accent-text);
  }
  .board-segment-adet {
    min-width: 18px;
    padding: 0 5px;
    border-radius: var(--radius-pill);
    background: var(--bg-muted);
    color: var(--text-secondary);
    font-size: var(--font-xs);
    font-weight: 700;
    text-align: center;
  }
  .board {
    grid-template-columns: minmax(0, 1fr);
  }
  .board-kolon {
    display: none;
  }
  .board-kolon--mobil-aktif {
    display: flex;
  }
  .board-iskelet {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
