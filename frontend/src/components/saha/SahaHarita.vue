<template>
  <div
    ref="haritaEl"
    class="saha-harita"
    data-test="saha-harita"
    role="application"
    :aria-label="t('sahaTakip.haritaAria')"
  />
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'

/**
 * Leaflet + OpenStreetMap tabanlı canlı saha haritası (lazy yüklenir).
 * Kullanıcı verisi yalnızca DOM elemanı + textContent ile popup'a yazılır.
 */
const props = defineProps({
  /** { id, adSoyad, enlem, boylam, durum, rozetMetni, telefon, durumEtiketi, guncellemeMetni, teslimatMetni, erisimEtiketi } */
  noktalar: { type: Array, default: () => [] },
  seciliId: { type: [Number, String], default: null }
})

const emit = defineEmits(['sec'])
const { t } = useI18n()
const haritaEl = ref(null)

const TILE_URL = import.meta.env.VITE_OSM_TILE_URL || 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png'
const TURKIYE_MERKEZ = [39.0, 35.0]

let harita = null
let katman = null
let resizeGozlemci = null
let ilkYerlestirmeYapildi = false
const isaretciler = new Map()

const anahtar = (id) => String(id)

function popupIcerigiOlustur(nokta) {
  const kap = document.createElement('div')
  kap.className = 'saha-harita-popup'

  const ad = document.createElement('strong')
  ad.className = 'saha-harita-popup-ad'
  ad.textContent = nokta.adSoyad || '-'
  kap.appendChild(ad)

  const satirEkle = (metin, sinif) => {
    if (!metin) return
    const satir = document.createElement('span')
    satir.className = `saha-harita-popup-satir ${sinif || ''}`.trim()
    satir.textContent = metin
    kap.appendChild(satir)
  }

  satirEkle(nokta.rozetMetni)
  satirEkle(nokta.telefon)
  satirEkle(nokta.durumEtiketi, 'saha-harita-popup-durum')
  satirEkle(nokta.guncellemeMetni)
  satirEkle(nokta.teslimatMetni, 'saha-harita-popup-teslimat')
  return kap
}

function ikonOlustur(nokta, secili) {
  const siniflar = ['saha-harita-marker', `saha-harita-marker--${nokta.durum || 'durdu'}`]
  if (secili) siniflar.push('saha-harita-marker--secili')
  return L.divIcon({
    className: siniflar.join(' '),
    html: '<span class="saha-harita-marker-nokta" aria-hidden="true"></span>',
    iconSize: [32, 32],
    iconAnchor: [16, 16],
    popupAnchor: [0, -18]
  })
}

function imzaOlustur(nokta, secili) {
  return `${nokta.durum || ''}|${secili ? '1' : '0'}`
}

function markerErisimEtiketi(marker, nokta) {
  const el = marker.getElement?.()
  if (el) el.setAttribute('aria-label', nokta.erisimEtiketi || nokta.adSoyad || '')
}

function markerOlustur(nokta, secili) {
  const marker = L.marker([nokta.enlem, nokta.boylam], {
    icon: ikonOlustur(nokta, secili),
    keyboard: true,
    title: nokta.adSoyad || '',
    zIndexOffset: secili ? 1000 : 0
  })
  marker.bindPopup(popupIcerigiOlustur(nokta), { closeButton: true, autoPan: true })
  marker.on('click', () => emit('sec', nokta.id))
  marker.addTo(katman)
  markerErisimEtiketi(marker, nokta)
  isaretciler.set(anahtar(nokta.id), {
    marker,
    nokta,
    imza: imzaOlustur(nokta, secili)
  })
}

function isaretcileriGuncelle() {
  if (!harita || !katman) return
  const gelenler = new Map()
  for (const ham of props.noktalar || []) {
    if (!ham || ham.id == null) continue
    const enlemHam = ham.enlem
    const boylamHam = ham.boylam
    const eksik =
      enlemHam === null ||
      enlemHam === undefined ||
      enlemHam === '' ||
      boylamHam === null ||
      boylamHam === undefined ||
      boylamHam === ''
    if (eksik) continue
    const enlem = Number(enlemHam)
    const boylam = Number(boylamHam)
    if (!Number.isFinite(enlem) || !Number.isFinite(boylam)) continue
    if (enlem < -90 || enlem > 90 || boylam < -180 || boylam > 180) continue
    gelenler.set(anahtar(ham.id), { ...ham, enlem, boylam })
  }

  for (const [id, kayit] of isaretciler) {
    if (!gelenler.has(id)) {
      try {
        kayit.marker.remove()
      } catch {
        /* yoksay */
      }
      isaretciler.delete(id)
    }
  }

  for (const [id, nokta] of gelenler) {
    const secili = props.seciliId != null && anahtar(props.seciliId) === id
    const mevcut = isaretciler.get(id)
    if (mevcut) {
      mevcut.marker.setLatLng([nokta.enlem, nokta.boylam])
      const yeniImza = imzaOlustur(nokta, secili)
      if (mevcut.imza !== yeniImza) {
        mevcut.marker.setIcon(ikonOlustur(nokta, secili))
        mevcut.marker.setZIndexOffset(secili ? 1000 : 0)
        mevcut.imza = yeniImza
      }
      mevcut.marker.setPopupContent(popupIcerigiOlustur(nokta))
      mevcut.nokta = nokta
      markerErisimEtiketi(mevcut.marker, nokta)
    } else {
      markerOlustur(nokta, secili)
    }
  }

  if (!ilkYerlestirmeYapildi && isaretciler.size > 0 && props.seciliId == null) {
    ilkYerlestirmeYapildi = true
    const koordinatlar = [...isaretciler.values()].map((k) => [k.nokta.enlem, k.nokta.boylam])
    try {
      harita.fitBounds(koordinatlar, { padding: [32, 32], maxZoom: 13, animate: false })
    } catch {
      harita.setView(koordinatlar[0], 12, { animate: false })
    }
  }
}

function odagaAl(id) {
  if (!harita || id == null) return
  const kayit = isaretciler.get(anahtar(id))
  if (!kayit) return
  harita.setView([kayit.nokta.enlem, kayit.nokta.boylam], Math.max(harita.getZoom(), 14), { animate: false })
  try {
    kayit.marker.openPopup()
  } catch {
    /* popup açılamazsa odak yeterli */
  }
}

watch(
  () => props.noktalar,
  () => {
    isaretcileriGuncelle()
  }
)

watch(
  () => props.seciliId,
  (id) => {
    isaretcileriGuncelle()
    if (id != null) odagaAl(id)
  }
)

onMounted(() => {
  if (!haritaEl.value) return
  harita = L.map(haritaEl.value, {
    center: TURKIYE_MERKEZ,
    zoom: 6,
    minZoom: 3,
    zoomControl: true,
    attributionControl: false
  })
  // Yalnızca OpenStreetMap atfı gösterilir (Leaflet önek simgesi/bağlantısı yok).
  L.control.attribution({ prefix: false }).addTo(harita)
  L.tileLayer(TILE_URL, {
    attribution: t('sahaTakip.haritaKatki'),
    maxZoom: 19
  }).addTo(harita)
  katman = L.layerGroup().addTo(harita)
  isaretcileriGuncelle()
  if (props.seciliId != null) odagaAl(props.seciliId)
  if (typeof ResizeObserver !== 'undefined') {
    resizeGozlemci = new ResizeObserver(() => {
      if (harita) harita.invalidateSize()
    })
    resizeGozlemci.observe(haritaEl.value)
  }
})

onBeforeUnmount(() => {
  if (resizeGozlemci) {
    resizeGozlemci.disconnect()
    resizeGozlemci = null
  }
  for (const kayit of isaretciler.values()) {
    try {
      kayit.marker.remove()
    } catch {
      /* yoksay */
    }
  }
  isaretciler.clear()
  if (harita) {
    harita.remove()
    harita = null
  }
  katman = null
})
</script>

<style>
.saha-harita {
  width: 100%;
  height: 100%;
  min-height: inherit;
  background: var(--bg-muted);
  color: var(--text-primary);
}

.saha-harita.leaflet-container {
  background: var(--bg-muted);
  font-family: inherit;
}

/* Koyu temada OSM karolarını okunur kılmak için ton tersine çevirme. */
:root:not([data-theme='light']) .saha-harita .leaflet-tile-pane {
  filter: invert(1) hue-rotate(180deg) brightness(0.92) contrast(0.9) saturate(0.75);
}

.saha-harita-marker {
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-pill);
  border: 2px solid var(--bg-card);
  background: var(--text-muted);
  box-shadow: var(--shadow);
  transition:
    transform var(--dur-fast) var(--ease-standard),
    box-shadow var(--dur-fast) var(--ease-standard);
}

.saha-harita-marker-nokta {
  width: 10px;
  height: 10px;
  border-radius: var(--radius-pill);
  background: var(--bg-card);
}

.saha-harita-marker--hareket {
  background: var(--success);
}

.saha-harita-marker--durdu {
  background: var(--info);
}

.saha-harita-marker--sinyalYok {
  background: var(--warning);
}

.saha-harita-marker--konumYok {
  background: var(--text-muted);
}

.saha-harita-marker--secili {
  transform: scale(1.15);
  outline: 3px solid var(--accent);
  outline-offset: 2px;
  box-shadow: var(--focus-ring);
}

.saha-harita-popup {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 180px;
  color: var(--text-primary);
  font-size: var(--font-sm);
  line-height: 1.5;
}

.saha-harita-popup-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}

.saha-harita-popup-satir {
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}

.saha-harita-popup-durum {
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
}

.saha-harita-popup-teslimat {
  padding-top: var(--space-1);
  border-top: 1px solid var(--border);
  color: var(--text-primary);
}

.saha-harita .leaflet-popup-content-wrapper,
.saha-harita .leaflet-popup-tip {
  background: var(--bg-card);
  color: var(--text-primary);
  box-shadow: var(--shadow);
}

.saha-harita .leaflet-popup-content {
  margin: var(--space-4);
  font-size: var(--font-sm);
  line-height: 1.5;
}

.saha-harita .leaflet-bar a,
.saha-harita .leaflet-bar a:hover {
  background: var(--bg-card);
  color: var(--text-primary);
  border-bottom-color: var(--border);
}

.saha-harita .leaflet-bar a:hover {
  background: var(--bg-muted);
}

.saha-harita .leaflet-control-attribution {
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  color: var(--text-secondary);
  font-size: var(--font-xs);
}

.saha-harita .leaflet-control-attribution a {
  color: var(--accent-text);
  text-decoration: underline;
}

.saha-harita .leaflet-control-attribution a:hover {
  color: var(--accent-hover);
}

@media (prefers-reduced-motion: reduce) {
  .saha-harita-marker {
    transition: none;
  }
}
</style>
