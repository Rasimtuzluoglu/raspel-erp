<template>
  <div
    v-if="visible"
    class="qs-overlay"
    @click.self="kapat"
  >
    <div
      ref="modalRef"
      class="qs-modal"
      role="dialog"
      aria-modal="true"
      :aria-label="$t('quickSearch.dialogLabel')"
      @keydown="handleModalKeydown"
    >
      <div class="qs-input-wrapper">
        <i class="pi pi-search qs-icon" />
        <input
          ref="inputRef"
          v-model="query"
          type="text"
          class="qs-input"
          role="combobox"
          aria-autocomplete="list"
          :aria-label="$t('quickSearch.placeholder')"
          :aria-expanded="results.length > 0 && !loading ? 'true' : 'false'"
          aria-controls="qs-sonuclar"
          :aria-activedescendant="aktifSonucId"
          :placeholder="$t('quickSearch.placeholder')"
          autofocus
          @keydown="handleKeydown"
        >
        <button
          type="button"
          class="qs-mic-btn"
          :class="{ listening: isListening }"
          :title="isListening ? $t('quickSearch.dinleniyor') : $t('quickSearch.sesliArama')"
          :aria-label="isListening ? $t('quickSearch.dinleniyor') : $t('quickSearch.sesliArama')"
          @click="toggleVoiceRecognition"
        >
          <i :class="isListening ? 'pi pi-spin pi-spinner' : 'pi pi-microphone'" />
        </button>
        <kbd class="qs-esc">ESC</kbd>
      </div>
      <div
        v-if="!query"
        class="qs-hint"
      >
        <p>{{ $t('quickSearch.baslayin') }}</p>
        <div class="qs-komutlar">
          <div class="qs-komut-baslik">
            {{ $t('quickSearch.hizliKomutlar') }}
          </div>
          <div class="qs-komut-grid">
            <button
              v-for="k in komutlar"
              :key="k.etiket"
              class="qs-komut"
              @click="komutCalistir(k)"
            >
              <i :class="k.icon" />{{ k.etiket }}
            </button>
          </div>
        </div>
        <div
          v-if="sonSayfalar.length || (sonAramalar && sonAramalar.length)"
          class="qs-son-kullanim"
        >
          <div
            v-if="sonSayfalar.length"
            class="qs-son-sayfalar"
            data-test="qs-son-sayfalar"
          >
            <div class="qs-son-baslik">
              {{ $t('quickSearch.sonSayfalar') }}
            </div>
            <button
              v-for="path in sonSayfalar"
              :key="`son-sayfa-${path}`"
              type="button"
              class="qs-son-item qs-son-sayfa"
              :title="path"
              data-test="qs-son-sayfa"
              @click="sonSayfaAc(path)"
            >
              <i
                class="pi pi-clock"
                aria-hidden="true"
              />
              <span class="qs-son-sayfa-etiket">{{ sayfaEtiketi(path) }}</span>
            </button>
          </div>
          <div
            v-if="sonAramalar && sonAramalar.length"
            class="qs-son-aramalar"
          >
            <div class="qs-son-baslik">
              {{ $t('quickSearch.sonAramalar') }}
            </div>
            <div
              v-for="(a, i) in sonAramalar"
              :key="`son-arama-${i}-${a}`"
              class="qs-son-item qs-son-arama"
            >
              <button
                type="button"
                class="qs-son-arama-sec"
                @click="query = a"
              >
                <i
                  class="pi pi-history"
                  aria-hidden="true"
                />
                <span class="qs-son-arama-metin">{{ a }}</span>
              </button>
              <button
                type="button"
                class="qs-son-sil"
                :aria-label="$t('quickSearch.sonAramaSil', { q: a })"
                :title="$t('common.delete')"
                @click.stop="sonAramaSil(i)"
              >
                <i
                  class="pi pi-times"
                  aria-hidden="true"
                />
              </button>
            </div>
          </div>
        </div>
        <div class="qs-hint-items">
          <span><kbd>c</kbd> {{ $t('nav.cari') }}</span>
          <span><kbd>s</kbd> {{ $t('nav.stok') }}</span>
          <span><kbd>f</kbd> {{ $t('nav.faturalar') }}</span>
          <span><kbd>p</kbd> {{ $t('nav.personel') }}</span>
          <span><kbd>r</kbd> {{ $t('nav.proje') }}</span>
          <span><kbd>d</kbd> {{ $t('nav.depo') }}</span>
          <span><kbd>u</kbd> {{ $t('nav.sube') }}</span>
        </div>
      </div>
      <div
        v-if="loading"
        class="qs-loading"
      >
        <i class="pi pi-spin pi-spinner" /> {{ $t('quickSearch.araniyor') }}
      </div>
      <div
        v-if="error"
        class="qs-error"
      >
        {{ error }}
      </div>
      <div
        v-if="results && results.length > 0 && !loading"
        id="qs-sonuclar"
        class="qs-results"
        role="listbox"
        :aria-label="$t('quickSearch.sonuclarLabel')"
      >
        <template v-for="grup in grupluSonuclar">
          <div
            v-if="grup.items.length"
            :key="grup.type"
            class="qs-grup"
          >
            <div class="qs-grup-baslik">
              <i :class="typeConfig[grup.type]?.icon" />
              <span>{{ grupEtiketi(grup.type) }}</span>
              <span class="qs-grup-sayi">{{ grup.items.length }}</span>
            </div>
            <button
              v-for="item in grup.items"
              :id="'qs-sonuc-' + item._qsIndex"
              :key="'qs-' + item._qsIndex"
              type="button"
              role="option"
              :aria-selected="selectedIndex === item._qsIndex ? 'true' : 'false'"
              :class="['qs-item', { active: selectedIndex === item._qsIndex }]"
              @click="navigate(item)"
              @mouseenter="selectedIndex = item._qsIndex"
            >
              <i
                :class="item.icon"
                class="qs-item-icon"
              />
              <div class="qs-item-info">
                <span class="qs-item-title">{{ item.title }}</span>
                <span class="qs-item-sub">{{ item.subtitle }}</span>
              </div>
              <Tag
                :value="item.type"
                :severity="item.severity"
              />
            </button>
          </div>
        </template>
      </div>
      <div
        v-if="query && results.length === 0 && !loading"
        class="qs-empty"
      >
        <i class="pi pi-search" />
        <p>{{ $t('quickSearch.sonucYok', { q: query }) }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { unwrapList } from '../api/utils/unwrap.js'
import { useRouter } from 'vue-router'
import {
  cariHesapAPI,
  stokAPI,
  faturaAPI,
  personelAPI,
  projeAPI,
  siparisAPI,
  notAPI,
  bankaAPI,
  kasaAPI,
  depoAPI,
  subeAPI,
  belgeAPI
} from '../api/index.js'
import { safeGet, safeSet } from '../utils/safeStorage.js'
import { formatPara } from '../utils/format.js'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../stores/authStore.js'
import {
  AYAR_BOLUMLERI,
  ayarBolumuErisilebilir,
  yonetimBaglantilari
} from '../config/ayarlar.js'
import { NAV_OGELERI, rotaBilgisi } from '../config/navigasyon.js'
import { rotaErisilebilirMi } from '../config/rotaErisim.js'

// Tum arama uclari sessiz: yetkisiz modulde 403/5xx global toast basmasin;
// hata kaynaga ozel olarak `aramaKismiHata` ile raporlanir.
const SESSIZ_ISTEK = { meta: { sessiz: true } }

const props = defineProps({ visible: Boolean })
const emit = defineEmits(['update:visible'])
const router = useRouter()
const { t } = useI18n()
const authStore = useAuthStore()
const query = ref('')
const results = ref([])
const selectedIndex = ref(0)
const loading = ref(false)
const error = ref(null)
const inputRef = ref(null)
const modalRef = ref(null)
const isListening = ref(false)
let recognition = null
let searchTimer = null
// Sirayla gelen aramalarda eski (gec) yanitin yenisini ezmesini engeller.
let aramaSeq = 0

const grupEtiketi = (type) => {
  const etiketler = {
    modul: t('quickSearch.grupModul'),
    cari: t('nav.cari'),
    stok: t('nav.stok'),
    fatura: t('nav.faturalar'),
    personel: t('nav.personel'),
    proje: t('nav.proje'),
    siparis: t('nav.siparis'),
    not: t('nav.notlar'),
    banka: t('nav.banka'),
    kasa: t('nav.kasa'),
    depo: t('nav.depo'),
    sube: t('nav.sube'),
    belge: t('nav.belgeler')
  }
  return etiketler[type] || type
}

// Gorsel gruplama sirasina gore duz liste: klavye gezinmesi (Arrow/Enter) ve
// aria-activedescendant ayni sirayi kullanir. `_qsIndex` her ogeye benzersiz
// sira numarasi verir (modul sonuclarinda `id` olmadigindan cakisma olmaz).
const grupluSonuclar = computed(() => {
  const gruplar = []
  let globalIndex = 0
  const siraliTipler = [
    'modul',
    'cari',
    'fatura',
    'stok',
    'personel',
    'siparis',
    'proje',
    'banka',
    'kasa',
    'depo',
    'sube',
    'not',
    'belge'
  ]
  for (const type of siraliTipler) {
    const ham = results.value.filter((i) => i.type === type)
    if (ham.length === 0) continue
    const items = ham.map((item) => ({ ...item, _qsIndex: globalIndex++ }))
    gruplar.push({ type, items })
  }
  return gruplar
})

const duzSonuclar = computed(() => grupluSonuclar.value.flatMap((grup) => grup.items))

const aktifSonucId = computed(() => {
  const item = duzSonuclar.value[selectedIndex.value]
  return item ? `qs-sonuc-${item._qsIndex}` : undefined
})

const toggleVoiceRecognition = () => {
  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition
  if (!SpeechRecognition) {
    error.value = t('quickSearch.sesDesteklenmiyor')
    return
  }

  if (isListening.value) {
    if (recognition) recognition.stop()
    isListening.value = false
    return
  }

  try {
    recognition = new SpeechRecognition()
    recognition.lang = 'tr-TR'
    recognition.interimResults = false

    recognition.onstart = () => {
      isListening.value = true
    }
    recognition.onresult = (event) => {
      const text = event.results[0][0].transcript
      if (text) {
        query.value = text
      }
      isListening.value = false
    }
    recognition.onerror = () => {
      isListening.value = false
    }
    recognition.onend = () => {
      isListening.value = false
    }

    recognition.start()
  } catch (e) {
    console.error('Ses tanıma başlatılamadı:', e)
    isListening.value = false
  }
}

const typeConfig = {
  cari: { icon: 'pi pi-users', severity: 'info', route: '/cari-hesaplar' },
  stok: { icon: 'pi pi-box', severity: 'success', route: '/stoklar' },
  fatura: { icon: 'pi pi-file', severity: 'warn', route: '/faturalar' },
  personel: { icon: 'pi pi-id-card', severity: 'help', route: '/personel' },
  proje: { icon: 'pi pi-folder', severity: 'contrast', route: '/projeler' },
  siparis: { icon: 'pi pi-receipt', severity: 'info', route: '/siparisler' },
  not: { icon: 'pi pi-pen-to-square', severity: 'info', route: '/notlar' },
  banka: { icon: 'pi pi-building', severity: 'warn', route: '/bankalar' },
  kasa: { icon: 'pi pi-wallet', severity: 'info', route: '/kasa' },
  depo: { icon: 'pi pi-warehouse', severity: 'success', route: '/depolar' },
  sube: { icon: 'pi pi-sitemap', severity: 'help', route: '/subeler' },
  belge: { icon: 'pi pi-folder-open', severity: 'info', route: '/belgeler' }
}

const komutlar = computed(() =>
  [
    { etiket: t('quickSearch.yeniFatura'), icon: 'pi pi-file', route: '/faturalar' },
    { etiket: t('quickSearch.yeniCari'), icon: 'pi pi-user-plus', route: '/cari-hesaplar' },
    { etiket: t('quickSearch.yeniStok'), icon: 'pi pi-box', route: '/stoklar' },
    { etiket: t('nav.hizliSatis'), icon: 'pi pi-bolt', route: '/hizli-satis' },
    { etiket: t('nav.sohbet'), icon: 'pi pi-comments', route: '/sohbet' },
    { etiket: t('nav.ajanda'), icon: 'pi pi-calendar', route: '/ajanda' },
    { etiket: t('nav.onaylar'), icon: 'pi pi-check-circle', route: '/onaylar' },
    { etiket: t('nav.hesapAyarlari'), icon: 'pi pi-cog', route: '/hesap-ayarlari' },
    { etiket: t('nav.onayAyarlari'), icon: 'pi pi-sliders-h', route: '/onay-ayarlari' },
    { etiket: t('nav.belgeler'), icon: 'pi pi-folder-open', route: '/belgeler' }
  ].filter((k) => rotaErisilebilirMi(authStore, k.route))
)

const komutCalistir = (k) => {
  kapat()
  router.push(k.route)
}

const moduller = computed(() =>
  [
    { etiket: t('nav.cari'), anahtar: ['cari', 'cariler', 'müşteri', 'musteri'], icon: 'pi pi-users', route: '/cari-hesaplar' },
    { etiket: t('nav.faturalar'), anahtar: ['fatura', 'faturalar'], icon: 'pi pi-file', route: '/faturalar' },
    { etiket: t('nav.stok'), anahtar: ['stok', 'stoklar', 'ürün', 'urun'], icon: 'pi pi-box', route: '/stoklar' },
    { etiket: t('nav.hizliSatis'), anahtar: ['pos', 'hızlı satış', 'hizli satis', 'satis', 'satış'], icon: 'pi pi-bolt', route: '/hizli-satis' },
    { etiket: t('nav.siparis'), anahtar: ['sipariş', 'siparis', 'siparişler'], icon: 'pi pi-receipt', route: '/siparisler' },
    { etiket: t('nav.teslimatlar'), anahtar: ['teslimat', 'şoför', 'sofor'], icon: 'pi pi-truck', route: '/teslimatlar' },
    { etiket: t('nav.uretim'), anahtar: ['üretim', 'uretim'], icon: 'pi pi-cog', route: '/uretim' },
    { etiket: t('nav.kasa'), anahtar: ['kasa', 'kasalar'], icon: 'pi pi-wallet', route: '/kasa' },
    { etiket: t('nav.virman'), anahtar: ['virman', 'transfer', 'mahsup'], icon: 'pi pi-arrow-right-arrow-left', route: '/virman' },
    { etiket: t('nav.banka'), anahtar: ['banka', 'bankalar'], icon: 'pi pi-building', route: '/bankalar' },
    { etiket: t('nav.personel'), anahtar: ['personel'], icon: 'pi pi-id-card', route: '/personel' },
    { etiket: t('nav.rapor'), anahtar: ['rapor', 'raporlar'], icon: 'pi pi-chart-bar', route: '/raporlar' },
    { etiket: t('nav.ajanda'), anahtar: ['ajanda', 'takvim'], icon: 'pi pi-calendar', route: '/ajanda' },
    { etiket: t('nav.sohbet'), anahtar: ['sohbet', 'chat', 'mesaj'], icon: 'pi pi-comments', route: '/sohbet' },
    { etiket: t('nav.proje'), anahtar: ['proje', 'projeler'], icon: 'pi pi-folder', route: '/projeler' },
    { etiket: t('nav.depo'), anahtar: ['depo', 'depolar'], icon: 'pi pi-warehouse', route: '/depolar' },
    // Subeler, Ayarlar > Yonetim grubundan (SISTEM_READ izniyle) gelir.
    { etiket: t('nav.posTerminalleri'), anahtar: ['pos terminal', 'terminal'], icon: 'pi pi-credit-card', route: '/pos-terminalleri' },
    { etiket: t('nav.tahsilat'), anahtar: ['tahsilat'], icon: 'pi pi-dollar', route: '/tahsilat' },
    { etiket: t('nav.avanslar'), anahtar: ['avans', 'avanslar', 'mahsup', 'advance'], icon: 'pi pi-turkish-lira', route: '/avanslar' },
    { etiket: t('nav.siparisTakip'), anahtar: ['sipariş takip', 'zincir'], icon: 'pi pi-sitemap', route: '/siparis-takip' }
  ].filter((m) => rotaErisilebilirMi(authStore, m.route))
)

// Ayarlar merkezi + alt bolumleri + yonetim/kesif sayfalari: yetkiye gore
// aranabilir modul kayitlari (Ayarlar' in Yonetim grubuyla ayni kaynak).
const ayarModulleri = computed(() => {
  const ayarlarEtiketi = t('nav.hesapAyarlari')
  const kayitlar = [
    {
      etiket: ayarlarEtiketi,
      anahtar: ['ayar', 'ayarlar', 'hesap ayarlari', 'tercih', 'profil'],
      icon: 'pi pi-cog',
      route: '/hesap-ayarlari'
    }
  ]
  for (const bolum of AYAR_BOLUMLERI) {
    if (!ayarBolumuErisilebilir(bolum.key, authStore)) continue
    const etiket = t(bolum.labelKey)
    kayitlar.push({
      etiket: `${ayarlarEtiketi}: ${etiket}`,
      anahtar: ['ayar', 'ayarlar', ...(bolum.anahtar || []), etiket.toLowerCase()],
      icon: bolum.ikon,
      route: `/hesap-ayarlari?bolum=${bolum.key}`
    })
  }
  return kayitlar
})

const yonetimModulleri = computed(() => {
  const mevcutYollar = new Set(moduller.value.map((m) => m.route))
  return yonetimBaglantilari(authStore)
    .filter((baglanti) => !mevcutYollar.has(baglanti.yol))
    .map((baglanti) => {
      const etiket = t(baglanti.labelKey)
      return {
        etiket,
        anahtar: [
          'ayar',
          'yonetim',
          etiket.toLowerCase(),
          baglanti.key,
          ...(baglanti.anahtar || [])
        ],
        icon: baglanti.ikon,
        route: baglanti.yol
      }
    })
})

// Sidebar'da kalan ama Ayarlar disindaki tasinmis/operasyonel sayfalar:
// Araclar grubu (/notlar, /sifre-kasasi, /kitaplik) ve Rapor grubundaki
// /anomaliler. Etiket/ikon navigasyon registry'sinden, yetki kontrolu ayni
// kayittan gelir; QuickSearch'te kopya sayfa tanimi tutulmaz.
const NAV_EK_MODULLERI = {
  '/notlar': ['not', 'notlar'],
  '/sifre-kasasi': ['sifre kasasi', 'sifre', 'kasa', 'parola'],
  '/kitaplik': ['kitaplik', 'kitap', 'dokuman'],
  '/anomaliler': ['anomali', 'anomaliler', 'kural', 'kurallar']
}

const navEkModulleri = computed(() =>
  NAV_OGELERI
    .filter((oge) => Object.prototype.hasOwnProperty.call(NAV_EK_MODULLERI, oge.path))
    .filter((oge) => {
      if (oge.admin && !authStore.isAdmin) return false
      if (oge.permission && !authStore.hasPermission(oge.permission)) return false
      return true
    })
    .map((oge) => ({
      etiket: t(oge.labelKey),
      anahtar: ['sayfa', ...(NAV_EK_MODULLERI[oge.path] || []), oge.path.replace(/^\//, '')],
      icon: oge.icon,
      route: oge.path
    }))
)

const tumModuller = computed(() => [
  ...moduller.value,
  ...ayarModulleri.value,
  ...yonetimModulleri.value,
  ...navEkModulleri.value
])

const modulAra = (q) =>
  tumModuller.value
    .filter((m) => m.etiket.toLowerCase().includes(q) || (m.anahtar || []).some((a) => a.toLowerCase().includes(q)))
    .map((m) => ({
      type: 'modul',
      icon: m.icon,
      severity: 'info',
      route: m.route,
      title: m.etiket,
      subtitle: t('quickSearch.sayfayaGit')
    }))

// Arama durumunu tek noktadan sifirlar: takili spinner, eski hata veya gec
// donen isteklerin sonucu kapanis/acilis sonrasi ekrana yazilamaz.
const aramaDurumunuSifirla = ({ odaklan = false } = {}) => {
  if (searchTimer) {
    clearTimeout(searchTimer)
    searchTimer = null
  }
  aramaSeq++
  query.value = ''
  results.value = []
  loading.value = false
  error.value = null
  selectedIndex.value = 0
  if (odaklan) nextTick(() => inputRef.value?.focus())
}

watch(
  () => props.visible,
  (v) => {
    aramaDurumunuSifirla({ odaklan: v === true })
  }
)

const ac = () => aramaDurumunuSifirla({ odaklan: true })
const kapat = () => {
  emit('update:visible', false)
  aramaDurumunuSifirla()
}

const SON_ARAMA_ANAHTAR = 'raspel_son_aramalar'
const sonAramalar = ref(safeGet(SON_ARAMA_ANAHTAR, []))
// Son ziyaret edilen sayfalar (en fazla 5, en yeni basta). Giris/kok rotalar
// ve gecersiz degerler kaydedilmez; ayni yol tekilleştirilir.
const SON_SAYFA_ANAHTAR = 'raspel_erp_son_sayfalar'
const sonSayfalar = ref(
  (Array.isArray(safeGet(SON_SAYFA_ANAHTAR, [])) ? safeGet(SON_SAYFA_ANAHTAR, []) : [])
    .filter((p) => typeof p === 'string' && p.startsWith('/'))
    .slice(0, 5)
)
const sayfaKaydedilebilirMi = (path) => {
  if (typeof path !== 'string' || !path.startsWith('/')) return false
  if (path === '/' || path === '/giris' || path === '/login' || path.startsWith('/giris/')) return false
  return true
}
const yolNormalle = (path) => {
  const temiz = (path || '').split('#')[0].split('?')[0]
  return temiz.length > 1 ? temiz.replace(/\/+$/, '') : temiz
}
const sonSayfaKaydet = (hamYol) => {
  const path = yolNormalle(hamYol)
  if (!sayfaKaydedilebilirMi(path)) return
  const liste = [path, ...sonSayfalar.value.filter((p) => p !== path)].slice(0, 5)
  sonSayfalar.value = liste
  safeSet(SON_SAYFA_ANAHTAR, liste)
}
const sayfaEtiketi = (path) => {
  const bilgi = rotaBilgisi(path)
  return bilgi?.labelKey ? t(bilgi.labelKey) : path
}
const sonSayfaAc = (path) => {
  kapat()
  router.push(path)
}
let sonSayfaKaldir = null
onMounted(() => {
  sonSayfaKaldir = router.afterEach((to) => {
    if (to?.path) sonSayfaKaydet(to.path)
  })
  if (router.currentRoute.value?.path) sonSayfaKaydet(router.currentRoute.value.path)
})
onUnmounted(() => {
  if (typeof sonSayfaKaldir === 'function') sonSayfaKaldir()
})

const sonAramaKaydet = (q) => {
  const temiz = (q || '').trim()
  if (!temiz) return
  const liste = sonAramalar.value.filter((x) => x !== temiz)
  liste.unshift(temiz)
  sonAramalar.value = liste.slice(0, 8)
  safeSet(SON_ARAMA_ANAHTAR, sonAramalar.value)
}

const sonAramaSil = (i) => {
  sonAramalar.value.splice(i, 1)
  safeSet(SON_ARAMA_ANAHTAR, sonAramalar.value)
}

const handleKeydown = (e) => {
  if (e.key === 'Escape') return kapat()
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    selectedIndex.value = Math.min(selectedIndex.value + 1, duzSonuclar.value.length - 1)
  }
  if (e.key === 'ArrowUp') {
    e.preventDefault()
    selectedIndex.value = Math.max(selectedIndex.value - 1, 0)
  }
  if (e.key === 'Enter' && duzSonuclar.value[selectedIndex.value]) navigate(duzSonuclar.value[selectedIndex.value])
}

/** Modal icindeki gorunur ve odaklanabilir ogeler (DOM sirasi). */
const odaklanabilirOgeler = () => {
  const modal = modalRef.value
  if (!modal) return []
  const secici = [
    'input:not([disabled])',
    'textarea:not([disabled])',
    'select:not([disabled])',
    'button:not([disabled])',
    'a[href]',
    '[tabindex]:not([tabindex="-1"])'
  ].join(',')
  return Array.from(modal.querySelectorAll(secici)).filter((el) => {
    if (el.tabIndex < 0) return false
    if (el.hidden || el.getAttribute('aria-hidden') === 'true') return false
    const stil = window.getComputedStyle(el)
    return stil.display !== 'none' && stil.visibility !== 'hidden'
  })
}

/**
 * Tab/Shift+Tab odagi modal icinde dongusel tutar; ilk/son ogeden veya modal
 * disindan gelindiginde kacar degil, karsi uca sarar. Ok tuslari/Enter/ESC
 * input uzerindeki handleKeydown'da kalir.
 */
const handleModalKeydown = (e) => {
  if (e.key !== 'Tab') return
  const ogeler = odaklanabilirOgeler()
  if (!ogeler.length) return
  const ilk = ogeler[0]
  const son = ogeler[ogeler.length - 1]
  const aktif = document.activeElement
  const sira = ogeler.indexOf(aktif)
  if (sira === -1) {
    e.preventDefault()
    ;(e.shiftKey ? son : ilk).focus()
    return
  }
  if (!e.shiftKey && sira === ogeler.length - 1) {
    e.preventDefault()
    ilk.focus()
  } else if (e.shiftKey && sira === 0) {
    e.preventDefault()
    son.focus()
  }
}

const navigate = (item) => {
  sonAramaKaydet(query.value)
  kapat()
  if (item.type === 'modul') {
    router.push(item.route)
    return
  }
  // Yalnızca fatura için ayrıntı rotası vardır (/faturalar/:id). Diğerleri liste
  // rotasına gider; aksi halde var olmayan /cari-hesaplar/:id gibi yollar 404 verir.
  if (item.type === 'fatura') {
    router.push(`/faturalar/${item.id}`)
  } else {
    router.push(typeConfig[item.type].route)
  }
}

// Kaynaklardan biri hata verirse kullaniciya "sonuc yok" yerine bilgi gosterilir.
let aramaKismiHata = false
// Ayni sorgu icin kisa sureli onbellek; gereksiz tekrar isteklerini azaltir.
const aramaOnbellek = new Map()
const ARAMA_ONBELLEK_MS = 30000

const icindeAra = (val, q) => (val || '').toString().toLowerCase().includes(q)

watch(query, (val) => {
  if (searchTimer) {
    clearTimeout(searchTimer)
    searchTimer = null
  }
  if (!val || val.length < 1) {
    results.value = []
    loading.value = false
    error.value = null
    aramaSeq++ // uçan istekler boş sorgu sonuçlarını geri yazmasın
    return
  }
  searchTimer = setTimeout(async () => {
    loading.value = true
    error.value = null
    aramaKismiHata = false
    selectedIndex.value = 0
    const q = val.trim().toLowerCase()
    const seq = ++aramaSeq
    const kayit = aramaOnbellek.get(q)
    if (kayit && Date.now() - kayit.zaman < ARAMA_ONBELLEK_MS) {
      results.value = kayit.sonuc
      loading.value = false
      return
    }
    // Yalniz kullanicinin erisebildigi moduller sorgulanir; erisilemeyen
    // kaynaklar bos doner (gereksiz istek ve 403 gurultusu olmaz).
    const yetkili = (yol) => rotaErisilebilirMi(authStore, yol)
    const bosKaynak = () => Promise.resolve([])
    try {
      const [
        cariler,
        stoklar,
        faturalar,
        personeller,
        projeler,
        siparisler,
        notlar,
        bankalar,
        kasalar,
        depolar,
        subeler,
        belgeler
      ] = await Promise.all([
        yetkili('/cari-hesaplar')
          ? cariHesapAPI
            .search(q, SESSIZ_ISTEK)
            .then((r) =>
              r.data.map((d) => ({
                ...d,
                type: 'cari',
                ...typeConfig.cari,
                title: d.ad,
                subtitle: t('quickSearch.vergiBakiye', { vergi: d.vergiNumarasi || '-', bakiye: formatCur(d.bakiye) })
              }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/stoklar')
          ? stokAPI
            .ara(q, SESSIZ_ISTEK)
            .then((r) =>
              r.data.map((d) => ({
                ...d,
                type: 'stok',
                ...typeConfig.stok,
                title: d.ad,
                subtitle: t('quickSearch.kodMiktar', { kod: d.stokKodu || '-', miktar: d.miktar || 0, birim: d.birim || '' })
              }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/faturalar')
          ? faturaAPI
            .getAll({ search: q, size: 10 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .slice(0, 5)
                .map((d) => ({
                  ...d,
                  type: 'fatura',
                  ...typeConfig.fatura,
                  title: `#${d.faturaNumarasi || d.id}`,
                  subtitle: `${d.cariHesapAd || '-'} | ${formatCur(d.genelToplam)}`
                }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/personel')
          ? personelAPI
            .getAll({ size: 100 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .filter((p) => icindeAra(p.ad, q) || icindeAra(p.soyad, q) || icindeAra(p.pozisyon, q))
                .slice(0, 5)
                .map((d) => ({
                  ...d,
                  type: 'personel',
                  ...typeConfig.personel,
                  title: `${d.ad || ''} ${d.soyad || ''}`,
                  subtitle: `${d.pozisyon || '-'}`
                }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/projeler')
          ? projeAPI
            .getAll({ size: 100 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .filter((p) => icindeAra(p.ad, q) || icindeAra(p.kod, q))
                .slice(0, 5)
                .map((d) => ({
                  ...d,
                  type: 'proje',
                  ...typeConfig.proje,
                  title: d.ad,
                  subtitle: t('quickSearch.durum', { durum: d.durum || '-' })
                }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/siparisler')
          ? siparisAPI
            .getAll({ size: 100 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .filter((s) => icindeAra(s.siparisNo, q) || icindeAra(s.durum, q))
                .slice(0, 5)
                .map((d) => ({
                  ...d,
                  type: 'siparis',
                  ...typeConfig.siparis,
                  title: `#${d.siparisNo || d.id}`,
                  subtitle: t('quickSearch.durum', { durum: d.durum || '-' })
                }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/notlar')
          ? notAPI
            .getAll({ size: 100 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .filter((n) => icindeAra(n.baslik, q))
                .slice(0, 3)
                .map((d) => ({
                  ...d,
                  type: 'not',
                  ...typeConfig.not,
                  title: d.baslik,
                  subtitle: t('quickSearch.onem', { onem: d.onemDerecesi || 'NORMAL' })
                }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/bankalar')
          ? bankaAPI
            .getAll({ size: 100 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .filter((b) => icindeAra(b.ad, q) || icindeAra(b.iban, q))
                .slice(0, 3)
                .map((d) => ({
                  ...d,
                  type: 'banka',
                  ...typeConfig.banka,
                  title: d.ad,
                  subtitle: t('quickSearch.iban', { iban: d.iban || '-' })
                }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/kasa')
          ? kasaAPI
            .getAll({ size: 100 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .filter((k) => icindeAra(k.ad, q))
                .slice(0, 3)
                .map((d) => ({
                  ...d,
                  type: 'kasa',
                  ...typeConfig.kasa,
                  title: d.ad,
                  subtitle: t('quickSearch.bakiye', { tutar: formatCur(d.bakiye) })
                }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/depolar')
          ? depoAPI
            .getAll({ size: 100 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .filter((d) => icindeAra(d.ad, q))
                .slice(0, 3)
                .map((d) => ({ ...d, type: 'depo', ...typeConfig.depo, title: d.ad, subtitle: t('quickSearch.depo') }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/subeler')
          ? subeAPI
            .getAll({ size: 100 }, SESSIZ_ISTEK)
            .then((r) =>
              (unwrapList(r))
                .filter((s) => icindeAra(s.ad, q))
                .slice(0, 3)
                .map((d) => ({ ...d, type: 'sube', ...typeConfig.sube, title: d.ad, subtitle: t('quickSearch.sube') }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak(),
        yetkili('/belgeler')
          ? belgeAPI
            .tumBelgeler(undefined, SESSIZ_ISTEK)
            .then((r) =>
              (r.data || [])
                .filter((b) => icindeAra(b.dosyaAdi, q) || icindeAra(b.entityAdi, q))
                .slice(0, 3)
                .map((d) => ({
                  ...d,
                  type: 'belge',
                  ...typeConfig.belge,
                  title: d.dosyaAdi,
                  subtitle: t('quickSearch.bagli', { ad: d.entityAdi || '-' })
                }))
            )
            .catch(() => { aramaKismiHata = true; return [] })
          : bosKaynak()
      ])
      const moduller2 = modulAra(q)
      const birlesik = [
        ...cariler,
        ...stoklar,
        ...faturalar,
        ...personeller,
        ...projeler,
        ...siparisler,
        ...notlar,
        ...bankalar,
        ...kasalar,
        ...depolar,
        ...subeler,
        ...belgeler
      ]
      const digerleri = birlesik.filter((i) => !i.title?.toLowerCase().startsWith(q))
      const baslayanlar = birlesik.filter((i) => i.title?.toLowerCase().startsWith(q))
      const sirali = [...moduller2, ...baslayanlar, ...digerleri]
      if (seq !== aramaSeq) return
      const sonuc = sirali.slice(0, 15)
      results.value = sonuc
      // Boş sonucu önbelleğe almayalım; aksi halde geçici hata 30 sn "bozuk" kalır.
      if (sonuc.length) aramaOnbellek.set(q, { zaman: Date.now(), sonuc })
      // Hiç sonuç yoksa ve en az bir kaynak hata verdiyse bunu gizleme.
      if (sonuc.length === 0 && aramaKismiHata) error.value = t('quickSearch.aramaHatasi')
    } catch (e) {
      error.value = t('quickSearch.aramaHatasi')
    } finally {
      if (seq === aramaSeq) loading.value = false
    }
  }, 300)
})

const formatCur = (v) => formatPara(v ?? 0, 'TRY')

// Ctrl+K tek sahip: acikken kapatir, kapaliyken acar.
const handler = (e) => {
  if ((e.ctrlKey || e.metaKey) && (e.key || '').toLowerCase() === 'k') {
    e.preventDefault()
    if (props.visible) {
      kapat()
    } else {
      ac()
      emit('update:visible', true)
    }
  }
}
onMounted(() => document.addEventListener('keydown', handler))
onUnmounted(() => {
  document.removeEventListener('keydown', handler)
  if (searchTimer) clearTimeout(searchTimer)
})
</script>

<style scoped>
.qs-overlay {
  position: fixed;
  inset: 0;
  z-index: 9999;
  background: color-mix(in srgb, var(--black) 60%, transparent);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding-top: 12vh;
}
.qs-modal {
  width: 580px;
  max-width: 90vw;
  /* Kisa viewport'larda panel tasmaz; icerik alani kendi icinde kayar. */
  max-height: calc(100vh - 24vh);
  max-height: calc(100dvh - 24vh);
  display: flex;
  flex-direction: column;
  background: var(--bg-card, var(--slate-800));
  border: 1px solid color-mix(in srgb, var(--slate-400) 15%, transparent);
  border-radius: var(--radius-panel);
  box-shadow: 0 20px 60px color-mix(in srgb, var(--black) 50%, transparent);
  overflow: hidden;
}
.qs-input-wrapper {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  flex-wrap: nowrap;
  padding: var(--space-3) var(--space-7);
  border-bottom: 1px solid color-mix(in srgb, var(--slate-400) 10%, transparent);
}
.qs-icon {
  /* Sabit kutu: farkli font olcegi/DPI'da ikon dikey merkezden kaymaz. */
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.125em;
  height: 1.125em;
  line-height: 1;
  flex: 0 0 auto;
  font-size: var(--font-18);
  color: var(--text-muted);
}
.qs-input {
  flex: 1;
  min-width: 0;
  width: 100%;
  min-height: var(--dokunma-hedef);
  border: none;
  outline: none;
  background: transparent;
  color: var(--text-primary, var(--slate-100));
  font-size: var(--font-16);
  font-family: inherit;
}
.qs-input::placeholder {
  color: var(--text-secondary);
}
.qs-esc {
  background: color-mix(in srgb, var(--slate-400) 10%, transparent);
  color: var(--text-muted);
  padding: 2px 8px;
  border-radius: var(--radius-xs);
  font-size: var(--font-xs);
  font-family: inherit;
  flex: 0 0 auto;
  white-space: nowrap;
  line-height: 1.4;
}
.qs-mic-btn {
  background: transparent;
  border: none;
  color: var(--text-muted);
  font-size: var(--font-16);
  cursor: pointer;
  padding: 0;
  flex: 0 0 var(--dokunma-hedef);
  width: var(--dokunma-hedef);
  height: var(--dokunma-hedef);
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
  transition: all 0.2s;
}
.qs-mic-btn i {
  line-height: 1;
}
.qs-mic-btn:hover {
  color: var(--accent-text);
  background: var(--accent-soft);
}
.qs-mic-btn.listening {
  color: var(--danger-text);
  animation: pulse 1.5s infinite;
}
@keyframes pulse {
  0% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.15);
  }
  100% {
    transform: scale(1);
  }
}
.qs-hint {
  flex: 1 1 auto;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: var(--space-6) var(--space-7);
  text-align: center;
  color: var(--text-muted);
  font-size: var(--font-md);
  overflow-y: auto;
  overscroll-behavior: contain;
}
.qs-hint > p {
  flex: 0 0 auto;
  margin: 0 0 var(--space-5);
}
/* Son kullanim alani: komutlarin altinda, yan yana iki kolon; liste
   yuksekligi sabit kalir ve kendi icinde kayar, komutlari asagi itmez. */
.qs-son-kullanim {
  flex: 1 1 auto;
  min-height: 112px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  grid-auto-rows: max-content;
  gap: var(--space-5);
  align-content: start;
  align-items: start;
  margin-top: var(--space-5);
  padding-top: var(--space-5);
  border-top: 1px solid color-mix(in srgb, var(--slate-400) 10%, transparent);
  text-align: left;
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-gutter: stable;
}
.qs-son-aramalar {
  text-align: left;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.qs-son-sayfalar {
  text-align: left;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.qs-son-sayfalar,
.qs-son-aramalar {
  min-width: 0;
  max-height: 168px;
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-gutter: stable;
}
.qs-son-sayfalar > *,
.qs-son-aramalar > * {
  flex: 0 0 auto;
}
.qs-son-sayfa {
  width: 100%;
  min-width: 0;
  border: 0;
  background: transparent;
  font: inherit;
  text-align: left;
}
.qs-son-sayfa-etiket {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.qs-son-baslik {
  position: sticky;
  top: 0;
  z-index: 1;
  background: var(--bg-card, var(--slate-800));
  font-size: var(--font-xs);
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-muted);
  padding-block: var(--space-2);
  margin-bottom: 2px;
}
.qs-son-item {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  min-height: var(--dokunma-hedef);
  padding: 6px 10px;
  border-radius: var(--radius-sm);
  font-size: var(--font-md);
  color: var(--text-muted);
}
.qs-son-sayfa {
  cursor: pointer;
}
.qs-son-sayfa:hover,
.qs-son-sayfa:focus-visible {
  background: color-mix(in srgb, var(--slate-400) 8%, transparent);
  color: var(--text-primary);
}
.qs-son-arama {
  padding: 0 4px 0 0;
  gap: 2px;
}
.qs-son-arama-sec {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: var(--dokunma-hedef);
  padding: 6px 10px;
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
}
.qs-son-arama-sec:hover,
.qs-son-arama-sec:focus-visible {
  background: color-mix(in srgb, var(--slate-400) 8%, transparent);
  color: var(--text-primary);
}
.qs-son-arama-metin {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.qs-son-item i:first-child,
.qs-son-arama-sec i {
  font-size: var(--font-xs);
  color: var(--text-secondary);
  flex-shrink: 0;
}
.qs-son-sil {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  border: 0;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-muted);
  font-size: var(--font-xs);
  cursor: pointer;
  opacity: 0.7;
}
.qs-son-sil:hover,
.qs-son-sil:focus-visible {
  opacity: 1;
  color: var(--danger-text);
}
.qs-hint-items {
  flex: 0 0 auto;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  margin-top: var(--space-5);
  padding-top: var(--space-5);
  border-top: 1px solid color-mix(in srgb, var(--slate-400) 10%, transparent);
}
.qs-hint-items span {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.qs-hint-items kbd {
  background: color-mix(in srgb, var(--slate-400) 10%, transparent);
  padding: 2px 6px;
  border-radius: var(--radius-xs);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  font-family: inherit;
  border: 1px solid color-mix(in srgb, var(--slate-400) 15%, transparent);
}
.qs-komutlar {
  flex: 0 0 auto;
  text-align: left;
}
.qs-komut-baslik {
  font-size: var(--font-xs);
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-muted);
  margin-bottom: var(--space-3);
}
.qs-komut-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-2);
}
.qs-komut {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: var(--dokunma-hedef);
  padding: 8px 12px;
  background: color-mix(in srgb, var(--slate-400) 6%, transparent);
  border: 1px solid color-mix(in srgb, var(--slate-400) 12%, transparent);
  border-radius: var(--radius-md);
  color: var(--text-primary);
  font-size: var(--font-md);
  cursor: pointer;
  text-align: left;
}
.qs-komut:hover {
  background: var(--accent-soft);
  border-color: var(--accent-text);
}
.qs-komut i {
  color: var(--accent-text);
}
.qs-loading,
.qs-empty,
.qs-error {
  flex: 0 0 auto;
  padding: 24px;
  text-align: center;
  color: var(--text-muted);
  font-size: var(--font-lg);
}
.qs-empty i {
  font-size: var(--font-32);
  display: block;
  margin-bottom: 8px;
  color: var(--text-secondary);
}
.qs-results {
  flex: 0 1 auto;
  min-height: 0;
  max-height: 360px;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 8px;
}
.qs-grup {
  margin-bottom: 6px;
}
.qs-grup-baslik {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px 4px;
  font-size: var(--font-xs);
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  color: var(--text-muted);
}
.qs-grup-baslik i {
  font-size: var(--font-xs);
}
.qs-grup-sayi {
  margin-left: auto;
  background: color-mix(in srgb, var(--slate-400) 15%, transparent);
  color: var(--text-muted);
  border-radius: var(--radius-lg);
  padding: 0 7px;
  font-size: var(--font-xs);
  font-weight: 600;
}
.qs-item {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  min-height: var(--dokunma-hedef);
  padding: 10px 12px;
  border: 0;
  border-radius: var(--radius-lg);
  background: transparent;
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition: all 0.1s;
}
.qs-item.active,
.qs-item:hover {
  background: var(--accent-soft);
}
.qs-item:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.qs-item-icon {
  font-size: var(--font-16);
  color: var(--text-muted);
  width: 24px;
  text-align: center;
  flex-shrink: 0;
}
.qs-item-info {
  flex: 1;
  min-width: 0;
}
.qs-item-title {
  display: block;
  font-size: var(--font-lg);
  color: var(--text-primary, var(--slate-100));
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.qs-item-sub {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
@media (max-height: 640px) {
  /* Kisa viewport'ta ust bosluk daralir; komutlar alttan kirpilmaz. */
  .qs-overlay {
    padding-top: var(--space-8);
  }
  .qs-modal {
    max-height: calc(100vh - 48px);
    max-height: calc(100dvh - 48px);
  }
}
@media (max-height: 480px) {
  /* Cok kisa viewport: dikey dolgular kisilir, dokunma hedefi (44px) korunur. */
  .qs-hint {
    padding: var(--space-3) var(--space-6);
  }
  .qs-hint > p {
    margin-bottom: var(--space-3);
  }
  .qs-komut-grid {
    gap: var(--space-1);
  }
}
@media (max-width: 640px) {
  /* Dar ekranda son kullanim listeleri tek kolon alt alta akmaz, kayar. */
  .qs-son-kullanim {
    grid-template-columns: 1fr;
  }
  .qs-hint {
    padding: var(--space-5) var(--space-6);
  }
}
@media (max-width: 480px) {
  .qs-input-wrapper {
    gap: var(--space-2);
    padding: var(--space-2) var(--space-3);
  }
  /* Dar ekranda ESC ipucu yer kaplayip input'u sikistirmasin. */
  .qs-esc {
    display: none;
  }
}
@media (prefers-reduced-motion: reduce) {
  .qs-mic-btn,
  .qs-item {
    transition: none;
  }
  .qs-mic-btn.listening {
    animation: none;
  }
}
</style>
