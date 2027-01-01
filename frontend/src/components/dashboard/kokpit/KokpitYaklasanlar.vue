<template>
  <PanelKart
    v-if="erisilebilir"
    class="kokpit-yaklasanlar"
    data-test="kokpit-yaklasanlar"
    boyut="kompakt"
    :baslik="t('dashboard.yaklasanlarBaslik')"
    :aria-label="t('dashboard.yaklasanlarBaslik')"
    :heading-level="3"
  >
    <template #ust>
      <router-link
        to="/ajanda"
        class="yaklasan-tumu"
        data-test="yaklasan-ajanda-link"
      >
        <span class="yaklasan-tumu-metin">{{ t('dashboard.yaklasanlarAjandaGit') }}</span>
        <i
          class="pi pi-angle-right"
          aria-hidden="true"
        />
      </router-link>
    </template>

    <div
      v-if="yukleniyor && olaylar.length === 0"
      class="yaklasan-iskeletler"
      aria-hidden="true"
    >
      <Skeleton
        v-for="n in 3"
        :key="`yaklasan-iskelet-${n}`"
        class="yaklasan-iskelet"
      />
    </div>

    <p
      v-else-if="hata"
      class="yaklasan-bos"
      role="status"
      data-test="yaklasan-hata"
    >
      {{ t('dashboard.yaklasanlarHata') }}
    </p>

    <p
      v-else-if="gorunen.length === 0"
      class="yaklasan-bos"
      role="status"
      data-test="yaklasan-bos"
    >
      <i
        class="pi pi-calendar"
        aria-hidden="true"
      />
      {{ t('dashboard.yaklasanlarBos') }}
    </p>

    <ul
      v-else
      class="yaklasan-liste"
    >
      <li
        v-for="(olay, sira) in gorunen"
        :key="olayAnahtari(olay, sira)"
      >
        <router-link
          to="/ajanda"
          class="yaklasan-satir"
          data-test="yaklasan-satir"
        >
          <span
            class="yaklasan-tarih"
            :class="{ 'yaklasan-tarih--yakin': tarihEtiketi(olay?.tarih).yakin }"
          >{{ tarihEtiketi(olay?.tarih).metin }}</span>
          <span
            class="yaklasan-ikon"
            aria-hidden="true"
          >
            <i :class="tipIkonu(olay?.tip)" />
          </span>
          <span class="yaklasan-metin">
            <span
              v-if="tipEtiketi(olay?.tip)"
              class="sr-only"
            >{{ tipEtiketi(olay?.tip) }}: </span>
            <span class="yaklasan-baslik">{{ olay?.baslik }}</span>
            <span
              v-if="kaynakNoGoster(olay)"
              class="yaklasan-kaynak"
            >{{ olay.kaynakNo }}</span>
          </span>
          <i
            class="pi pi-angle-right yaklasan-ok"
            aria-hidden="true"
          />
        </router-link>
      </li>
    </ul>
  </PanelKart>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Skeleton } from '@/components/ui/skeleton'
import PanelKart from '../../PanelKart.vue'
import { ajandaAPI } from '../../../api/index.js'
import { useAuthStore } from '../../../stores/authStore.js'
import { useKokpitStore } from '../../../stores/kokpitStore.js'
import { rotaErisilebilirMi } from '../../../config/rotaErisim.js'

/** Ust seritte gosterilecek en fazla yaklasan is satiri. */
const MAKS_SATIR = 3
/** Yaklasanlar penceresi (gun). */
const YAKLASAN_GUN = 7
const GUN_MS = 24 * 60 * 60 * 1000

const { t, te, locale } = useI18n()

// Izole testlerde pinia olmadan mount edilebilir; o durumda kart mevcut
// davranisi korur (erisilebilir kabul edilir, store tetikleyicisi olmaz).
let authStore = null
try {
  authStore = useAuthStore()
} catch {
  authStore = null
}
let kokpitStore = null
try {
  kokpitStore = useKokpitStore()
} catch {
  kokpitStore = null
}

const erisilebilir = computed(() =>
  authStore ? rotaErisilebilirMi(authStore, '/ajanda') : true
)

const olaylar = ref([])
const yukleniyor = ref(false)
const hata = ref(false)

let istekSuruyor = false
let tekrarGerekli = false

const yukle = async () => {
  if (!erisilebilir.value) return
  // Ayni anda ikinci istek atma; bu sirada gelen tazeleme istegi bitince calisir.
  if (istekSuruyor) {
    tekrarGerekli = true
    return
  }
  istekSuruyor = true
  if (olaylar.value.length === 0) yukleniyor.value = true
  try {
    const yanit = await ajandaAPI.yaklasan(YAKLASAN_GUN)
    olaylar.value = Array.isArray(yanit?.data) ? yanit.data : []
    hata.value = false
  } catch {
    hata.value = true
  } finally {
    yukleniyor.value = false
    istekSuruyor = false
    if (tekrarGerekli) {
      tekrarGerekli = false
      yukle()
    }
  }
}

const olayDinle = () => {
  yukle()
}

onMounted(() => {
  if (!erisilebilir.value) return
  window.addEventListener('raspel:ajanda-guncelle', olayDinle)
  yukle()
})

onBeforeUnmount(() => {
  window.removeEventListener('raspel:ajanda-guncelle', olayDinle)
  tekrarGerekli = false
})

watch(
  () => kokpitStore?.sonGuncelleme,
  (yeni, eski) => {
    if (!yeni || yeni === eski) return
    yukle()
  }
)

const intlLocale = computed(() => (locale.value === 'en' ? 'en-US' : 'tr-TR'))

/** "YYYY-MM-DD", dizi veya ISO metnini yerel gune cevirir; gecersizse null. */
const tarihCoz = (tarih) => {
  if (!tarih) return null
  if (Array.isArray(tarih) && tarih.length >= 3) {
    const d = new Date(Number(tarih[0]), Number(tarih[1]) - 1, Number(tarih[2]))
    return Number.isNaN(d.getTime()) ? null : d
  }
  if (typeof tarih === 'string' && /^\d{4}-\d{2}-\d{2}/.test(tarih)) {
    const [yil, ay, gun] = tarih.slice(0, 10).split('-').map(Number)
    const d = new Date(yil, ay - 1, gun)
    return Number.isNaN(d.getTime()) ? null : d
  }
  const d = new Date(tarih)
  return Number.isNaN(d.getTime()) ? null : d
}

const gunDegeri = (tarih) => {
  const d = tarihCoz(tarih)
  return d ? new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime() : Number.MAX_SAFE_INTEGER
}

const sirali = computed(() =>
  [...olaylar.value].sort((a, b) => gunDegeri(a?.tarih) - gunDegeri(b?.tarih))
)

const gorunen = computed(() => sirali.value.slice(0, MAKS_SATIR))

const bugunDegeri = () => {
  const simdi = new Date()
  return new Date(simdi.getFullYear(), simdi.getMonth(), simdi.getDate()).getTime()
}

const bicimKisaTarih = (zaman) => {
  if (zaman === Number.MAX_SAFE_INTEGER) return '—'
  return new Intl.DateTimeFormat(intlLocale.value, { day: '2-digit', month: 'short' })
    .format(new Date(zaman))
}

const tarihEtiketi = (tarih) => {
  const zaman = gunDegeri(tarih)
  const bugun = bugunDegeri()
  if (zaman === bugun) return { metin: t('dashboard.yaklasanlarBugun'), yakin: true }
  if (zaman === bugun + GUN_MS) return { metin: t('dashboard.yaklasanlarYarin'), yakin: true }
  return { metin: bicimKisaTarih(zaman), yakin: false }
}

const TIP_IKONLARI = {
  VADE: 'pi pi-money-bill',
  GOREV: 'pi pi-check-square',
  KISISEL_GOREV: 'pi pi-check-square',
  HATIRLATICI: 'pi pi-bell'
}

const TIP_ETIKET_ANAHTARLARI = {
  VADE: 'dashboard.yaklasanlarTipVade',
  GOREV: 'dashboard.yaklasanlarTipGorev',
  KISISEL_GOREV: 'dashboard.yaklasanlarTipKisiselGorev',
  HATIRLATICI: 'dashboard.yaklasanlarTipHatirlatici'
}

const tipIkonu = (tip) => TIP_IKONLARI[tip] || 'pi pi-calendar'

const tipEtiketi = (tip) => {
  const anahtar = TIP_ETIKET_ANAHTARLARI[tip]
  return anahtar && te(anahtar) ? t(anahtar) : ''
}

// Baslik zaten kaynak numarasini tasiyorsa (or. "FTR-2026-009 vadesi")
// sagdaki tekrar numarayi gosterme.
const kaynakNoGoster = (olay) => {
  const no = olay?.kaynakNo
  if (!no) return false
  return !String(olay?.baslik || '').includes(String(no))
}

const olayAnahtari = (olay, sira) =>
  `${olay?.tip || 'OLAY'}-${olay?.kaynakId ?? ''}-${olay?.tarih ?? ''}-${sira}`
</script>

<style scoped>
.kokpit-yaklasanlar.panel-kart {
  min-width: 0;
  min-height: 0;
  /* Ustteki flex paylasimini PanelKart'in height:100%'u bozmasin. */
  height: auto;
  /* PanelKart kompakt ici boslugu kokpitte bir kademe siki. */
  gap: var(--space-3);
}
.yaklasan-tumu {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  min-height: 28px;
  padding: 0 var(--space-1);
  border-radius: var(--radius-sm);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: 500;
  text-decoration: none;
  white-space: nowrap;
  transition: color var(--dur-fast) var(--ease-out);
}
.yaklasan-tumu:hover,
.yaklasan-tumu:focus-visible {
  color: var(--accent-text);
  text-decoration: underline;
}
.yaklasan-tumu:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.yaklasan-liste {
  display: flex;
  flex-direction: column;
  margin: 0;
  padding: 0;
  list-style: none;
}
.yaklasan-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  width: 100%;
  min-height: 44px;
  padding: var(--space-2) var(--space-1);
  border-bottom: 1px solid var(--line-hairline, var(--border));
  border-radius: 0;
  color: var(--text-secondary);
  text-decoration: none;
  transition: background var(--dur-fast) var(--ease-out);
}
.yaklasan-liste li:last-child .yaklasan-satir {
  border-bottom: 0;
}
.yaklasan-satir:hover,
.yaklasan-satir:focus-visible {
  background: var(--surface-row-hover, var(--bg-muted));
  border-radius: var(--radius-md);
  color: var(--text-primary);
}
.yaklasan-satir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.yaklasan-tarih {
  flex-shrink: 0;
  min-width: 52px;
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.yaklasan-tarih--yakin {
  color: var(--warning-text);
  font-weight: 600;
}
.yaklasan-ikon {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-md);
}
.yaklasan-metin {
  display: flex;
  flex: 1;
  align-items: baseline;
  gap: var(--space-2);
  min-width: 0;
}
.yaklasan-baslik {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: 500;
}
.yaklasan-kaynak {
  flex-shrink: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.yaklasan-ok {
  flex-shrink: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.yaklasan-bos {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: var(--space-1) 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
  line-height: 1.5;
}
.yaklasan-iskeletler {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.yaklasan-iskelet {
  display: block;
  height: 40px;
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  animation: yaklasan-nabiz 1.4s ease-in-out infinite;
}
@keyframes yaklasan-nabiz {
  0%,
  100% {
    opacity: 0.55;
  }
  50% {
    opacity: 0.9;
  }
}
@media (pointer: coarse) {
  .yaklasan-tumu {
    min-height: 44px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .yaklasan-iskelet {
    animation: none;
  }
  .yaklasan-satir,
  .yaklasan-tumu {
    transition: none;
  }
}
</style>
