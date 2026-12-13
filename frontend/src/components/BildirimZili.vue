<template>
  <div
    ref="ziliRef"
    class="bildirim-zili"
  >
    <Button
      icon="pi pi-bell"
      class="p-button-rounded p-button-text p-button-sm"
      :title="$t('bildirim.baslik')"
      :aria-label="$t('common.notifications')"
      aria-haspopup="true"
      :aria-expanded="panelAcik"
      @click.stop="panelAcik = !panelAcik"
    />
    <span
      v-if="okunmamis"
      class="zil-sayac"
    >{{ okunmamis }}</span>

    <transition name="panel">
      <div
        v-if="panelAcik"
        class="bildirim-panel"
        @click.stop
      >
        <div class="panel-baslik">
          <strong>{{ $t('bildirim.baslik') }}</strong>
          <div class="panel-ayarlar">
            <Button
              icon="pi pi-cog"
              class="p-button-sm p-button-text"
              :title="$t('bildirim.tercihler')"
              @click="tercihPaneli = !tercihPaneli"
            />
            <Button
              icon="pi pi-check"
              class="p-button-sm p-button-text"
              :title="$t('bildirim.temizle')"
              @click="temizle"
            />
          </div>
        </div>
        <div
          v-if="tercihPaneli"
          class="tercih-paneli"
        >
          <div class="tercih-baslik">
            {{ $t('hesapAyarlari.bildirimTercihleri') }}
          </div>
          <label
            v-for="ter in tercihListesi"
            :key="ter.tur"
            class="tercih-satir"
          >
            <Checkbox
              :model-value="tercihler[ter.tur] !== false"
              :binary="true"
              @update:model-value="tercihDegistir(ter.tur, $event)"
            />
            <span>{{ t.etiket }}</span>
          </label>
          <div class="tercih-ayrac" />
          <div class="tercih-baslik">
            {{ $t('bildirim.masaustuBaslik') }}
          </div>
          <div
            v-if="masaustu.izinli"
            class="tercih-satir"
          >
            <i
              class="pi pi-check-circle"
              style="color: #4ade80"
            />
            <span>{{ $t('bildirim.masaustuAcik') }}</span>
          </div>
          <div
            v-else
            class="tercih-satir"
          >
            <i
              class="pi pi-exclamation-triangle"
              style="color: #fbbf24"
            />
            <span>{{ $t('bildirim.tarayiciIzni') }}</span>
            <Button
              :label="$t('bildirim.izinVer')"
              size="small"
              class="p-button-sm p-button-outlined"
              @click="masaustuIzinVer"
            />
          </div>
          <div class="tercih-baslik">
            {{ $t('bildirim.pushBaslik') }}
          </div>
          <div
            v-if="!pushDestek"
            class="tercih-satir"
          >
            <i
              class="pi pi-times-circle"
              style="color: #94a3b8"
            />
            <span>{{ $t('bildirim.pushDesteklenmiyor') }}</span>
          </div>
          <div
            v-else-if="pushAktif"
            class="tercih-satir"
          >
            <i
              class="pi pi-check-circle"
              style="color: #4ade80"
            />
            <span>{{ $t('bildirim.pushAcik') }}</span>
            <Button
              :label="$t('bildirim.kapat')"
              size="small"
              class="p-button-sm p-button-outlined"
              @click="pushKapat"
            />
          </div>
          <div
            v-else
            class="tercih-satir"
          >
            <i
              class="pi pi-mobile"
              style="color: #fbbf24"
            />
            <span>{{ $t('bildirim.pushKapali') }}</span>
            <Button
              :label="$t('bildirim.ac')"
              size="small"
              class="p-button-sm p-button-outlined"
              @click="pushAc"
            />
          </div>
        </div>
        <div
          v-if="filtrelenmisBildirimler && filtrelenmisBildirimler.length === 0 && !tercihPaneli"
          class="panel-bos"
        >
          <i class="pi pi-inbox" />
          <p>{{ $t('bildirim.yok') }}</p>
        </div>
        <div
          v-else-if="!tercihPaneli"
          class="panel-liste"
        >
          <div
            v-for="(b, i) in filtrelenmisBildirimler"
            :key="i"
            class="panel-item"
            @click="bildirimTikla(b)"
          >
            <div
              class="item-ikon"
              :class="ikonSinifi(b.tur)"
            >
              <i :class="ikonSinifi(b.tur)" />
            </div>
            <div class="item-icerik">
              <strong>{{ b.baslik }}</strong>
              <p>{{ b.mesaj }}</p>
              <small>
                <span
                  v-if="b.kullaniciAdi"
                  class="kullanici-adi"
                >{{ b.kullaniciAdi }} · </span>
                {{ formatTarih(b.tarih || b.olusturmaTarihi) }}
              </small>
            </div>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { useWebSocket } from '../composables/useWebSocket.js'
import { useMasaustuBildirim } from '../composables/useMasaustuBildirim.js'
import { usePushBildirim } from '../composables/usePushBildirim.js'
import { useAuthStore } from '../stores/authStore.js'
import { bildirimAPI, kullaniciAPI } from '../api/index.js'
import { safeGet, safeSet } from '../utils/safeStorage.js'
import { formatGunSaat as formatTarih } from '../utils/format.js'

const router = useRouter()
const { t } = useI18n()
const authStore = useAuthStore()
const panelAcik = ref(false)
const tercihPaneli = ref(false)
const bildirimler = ref([])
const okunmamis = ref(0)
const ziliRef = ref(null)

const { sonBildirim } = useWebSocket()
const masaustu = useMasaustuBildirim()
const {
  destek: pushDestek,
  aktif: pushAktif,
  izinIste: pushIzinIste,
  aboneKaldir: pushKapat,
  durumYenile: pushDurumYenile
} = usePushBildirim()

const pushAc = () => pushIzinIste()

const yukle = async () => {
  try {
    const r = await bildirimAPI.liste()
    bildirimler.value = r.data || []
    const c = await bildirimAPI.okunmamis()
    okunmamis.value = c.data?.adet || 0
  } catch {
    /* empty */
  }
}

const disariTiklamaHandler = (e) => {
  if (panelAcik.value && ziliRef.value && !ziliRef.value.contains(e.target)) {
    panelAcik.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', disariTiklamaHandler)
  yukle()
  tercihleriYukle()
  pushDurumYenile()
})

onUnmounted(() => {
  document.removeEventListener('click', disariTiklamaHandler)
})

const masaustuIzinVer = () => {
  masaustu.izinIste()
}

const TERCIH_ANAHTAR = 'raspel_bildirim_tercihleri'
const tercihListesi = computed(() => [
  { tur: 'STOK', etiket: t('hesapAyarlari.bildirimStok') },
  { tur: 'SIPARIS', etiket: t('hesapAyarlari.bildirimSiparis') },
  { tur: 'TEKLIF', etiket: t('hesapAyarlari.bildirimTeklif') },
  { tur: 'TESLIMAT', etiket: t('hesapAyarlari.bildirimTeslimat') },
  { tur: 'FATURA', etiket: t('hesapAyarlari.bildirimFatura') },
  { tur: 'VADE', etiket: t('hesapAyarlari.bildirimVade') },
  { tur: 'TAKSILAT', etiket: t('hesapAyarlari.bildirimTahsilat') },
  { tur: 'ODEME', etiket: t('hesapAyarlari.bildirimOdeme') },
  { tur: 'MASRAF_TALEBI', etiket: t('hesapAyarlari.bildirimMasraf') },
  { tur: 'AJANDA', etiket: t('hesapAyarlari.bildirimAjanda') }
])
const tercihler = ref(safeGet(TERCIH_ANAHTAR, {}))

const filtrelenmisBildirimler = computed(() => bildirimler.value.filter((b) => tercihler.value[b.tur] !== false))

const tercihleriYukle = async () => {
  try {
    const r = await kullaniciAPI.bildirimTercihleriGetir()
    const secili = r.data || []
    if (secili.length) {
      const yeni = {}
      tercihListesi.value.forEach((t) => { yeni[t.tur] = secili.includes(t.tur) })
      tercihler.value = yeni
    } else {
      tercihler.value = {}
    }
    safeSet(TERCIH_ANAHTAR, tercihler.value)
  } catch {
    tercihler.value = safeGet(TERCIH_ANAHTAR, {})
  }
}

const tercihDegistir = (tur, val) => {
  tercihler.value[tur] = val
  safeSet(TERCIH_ANAHTAR, tercihler.value)
  const secili = tercihListesi.value.filter((t) => tercihler.value[t.tur] !== false).map((t) => t.tur)
  kullaniciAPI.bildirimTercihleriGuncelle(secili).catch(() => {})
}

watch(sonBildirim, (yeni) => {
  if (!yeni) return
  // Kişisel bildirim (kullaniciId > 0) yalnızca ilgili kullanıcıya gösterilir.
  const hedefKullanici = Number(yeni.kullaniciId) || 0
  const mevcutKullanici = Number(authStore.kullanici?.id) || 0
  if (hedefKullanici > 0 && hedefKullanici !== mevcutKullanici) return
  bildirimler.value.unshift(yeni)
  okunmamis.value++
  if (tercihler.value[yeni.tur] !== false) {
    masaustu.goster(yeni.baslik || t('bildirim.baslik'), yeni.mesaj || '')
  }
})

const ikonSinifi = (tur) => {
  const ikonlar = {
    STOK: 'pi pi-box',
    SIPARIS: 'pi pi-receipt',
    FATURA: 'pi pi-file',
    ODEME: 'pi pi-credit-card',
    TAKSILAT: 'pi pi-arrow-down',
    UYARI: 'pi pi-exclamation-triangle',
    INFO: 'pi pi-info-circle'
  }
  return ikonlar[tur] || ikonlar.INFO
}

const bildirimTikla = async (b) => {
  if (b.id) {
    try {
      await bildirimAPI.okundu(b.id)
      if (okunmamis.value > 0) okunmamis.value--
    } catch {
      /* empty */
    }
  }
  if (b.yonlendirme) router.push(b.yonlendirme)
  panelAcik.value = false
}

const temizle = async () => {
  try {
    await bildirimAPI.tumuOkundu()
  } catch {
    /* empty */
  }
  bildirimler.value = []
  okunmamis.value = 0
}
</script>

<style scoped>
.bildirim-zili {
  position: relative;
  display: inline-flex;
  align-items: center;
}
.bildirim-zili :deep(.p-button) {
  color: var(--text-primary);
}
.bildirim-zili :deep(.p-button .p-button-icon) {
  color: var(--text-primary);
  font-size: 16px;
}
.zil-sayac {
  position: absolute;
  top: -4px;
  right: -4px;
  /* Kontrast: once beyaz metin + sabit kirmizi zemin kullaniliyordu ve olcum
     3.76:1'de kaliyordu (12px bold metin icin AA esigi 4.5:1). Zemin artik
     `--danger-text`, metin `--bg-primary`; olculen oran koyu temada 5.1:1,
     acik temada 5.9:1. Iki token da aksan paletinden bagimsizdir, yani marka
     rengi degisse de rozet kontrasti korunur. Ham renk yok; rozet olcusu ve
     tipografisi degismedi. */
  background: var(--danger-text);
  color: var(--bg-primary);
  border-radius: 50%;
  min-width: 18px;
  height: 18px;
  font-size: var(--font-xs);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  padding: 0 5px;
  z-index: 3;
  border: 2px solid var(--bg-primary, #0f172a);
  animation: zil-sallanma 2.4s ease-in-out infinite;
  transform-origin: top center;
  pointer-events: none;
}
@keyframes zil-sallanma {
  0%,
  88%,
  100% {
    transform: rotate(0);
  }
  90% {
    transform: rotate(8deg);
  }
  93% {
    transform: rotate(-8deg);
  }
  96% {
    transform: rotate(4deg);
  }
  98% {
    transform: rotate(-4deg);
  }
}
.bildirim-panel {
  position: fixed;
  left: 16px;
  bottom: 70px;
  top: auto;
  z-index: 99999;
  width: min(340px, calc(100vw - 24px));
  max-height: min(420px, calc(100vh - 90px));
  overflow-y: auto;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: 14px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.35);
}
@media (min-width: 901px) {
  .bildirim-panel {
    left: 245px;
  }
}
.panel-baslik {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid var(--border);
  position: sticky;
  top: 0;
  background: var(--bg-card);
}
.panel-ayarlar {
  display: flex;
  align-items: center;
}
.tercih-paneli {
  padding: 12px 16px;
}
.tercih-baslik {
  font-size: var(--font-xs);
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-muted);
  margin-bottom: 8px;
}
.tercih-satir {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 0;
  font-size: 13px;
  cursor: pointer;
}
.tercih-ayrac {
  border-top: 1px solid var(--border);
  margin: 10px 0;
}
.panel-baslik strong {
  font-size: 14px;
}
.panel-bos {
  text-align: center;
  padding: 32px;
  color: var(--text-muted);
}
.panel-bos i {
  font-size: 32px;
  display: block;
  margin-bottom: 8px;
}
.panel-bos p {
  margin: 0;
  font-size: 13px;
}
.panel-liste {
  padding: 4px 0;
}
.panel-item {
  display: flex;
  gap: 12px;
  padding: 10px 16px;
  cursor: pointer;
  border-bottom: 1px solid var(--border);
  transition: background 0.15s;
}
.panel-item:last-child {
  border-bottom: none;
}
.panel-item:hover {
  background: rgba(148, 163, 184, 0.06);
}
.item-ikon {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  color: var(--accent-text);
  background: var(--accent-soft-strong);
}
.item-ikon.pi-exclamation-triangle {
  color: #fbbf24;
  background: rgba(245, 158, 11, 0.15);
}
.item-icerik {
  flex: 1;
  min-width: 0;
}
.item-icerik strong {
  display: block;
  font-size: 13px;
}
.item-icerik p {
  margin: 2px 0;
  font-size: 12px;
  color: var(--text-secondary);
}
.item-icerik small {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.kullanici-adi {
  color: var(--accent);
  font-weight: 600;
}
.panel-enter-active,
.panel-leave-active {
  transition: all 0.2s ease;
}
.panel-enter-from,
.panel-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
