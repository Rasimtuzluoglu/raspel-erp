<template>
  <div
    ref="rootEl"
    class="satir-eylemler"
  >
    <Button
      ref="btnRef"
      icon="pi pi-ellipsis-v"
      class="p-button-rounded p-button-text"
      :title="$t('common.actions')"
      :aria-label="$t('common.actions')"
      aria-haspopup="true"
      :aria-expanded="acik"
      @click.stop="acToggle($event)"
    />

    <!-- body'ye teleport: tablo scroll konteyneri icinde kirpilmayi onler -->
    <Teleport to="body">
      <transition name="fade">
        <div
          v-if="acik"
          ref="menuRef"
          class="eylem-menu"
          role="menu"
          :aria-label="$t('common.actions')"
          :style="menuStil"
          @click.stop
          @keydown="menuKeydown"
        >
          <div
            v-if="baslik"
            class="eylem-baslik"
            :title="baslik"
          >
            {{ baslik }}
          </div>
          <button
            v-if="gorunur.duzenle"
            class="eylem-item"
            @click="calistir('duzenle')"
          >
            <i class="pi pi-pencil" /> {{ $t('common.edit') }}
          </button>
          <button
            v-if="gorunur.cogalt"
            class="eylem-item"
            @click="calistir('cogalt')"
          >
            <i class="pi pi-copy" /> {{ $t('common.duplicate') }}
          </button>

          <template
            v-for="(it, i) in items"
            :key="i"
          >
            <div
              v-if="it.grup"
              class="eylem-grup"
            >
              {{ it.grup }}
            </div>
            <div
              v-else-if="it.ayrac"
              class="eylem-ayrac"
            />
            <button
              v-else
              class="eylem-item"
              :class="it.sinif"
              :title="it.aciklama || it.etiket"
              @click="calistirItem(it)"
            >
              <i :class="it.ikon" />
              <span class="eylem-metin">
                <span class="eylem-etiket">{{ it.etiket }}</span>
                <span
                  v-if="it.aciklama"
                  class="eylem-aciklama"
                >{{ it.aciklama }}</span>
              </span>
            </button>
          </template>

          <slot />

          <button
            v-if="gorunur.sil"
            class="eylem-item eylem-sil"
            @click="calistir('sil')"
          >
            <i class="pi pi-trash" /> {{ $t('common.delete') }}
          </button>
        </div>
      </transition>
    </Teleport>
  </div>
</template>

<script>
// Modul duzeyi (setup DISINDA): tum SatirEylemleri ornekleri ayni kapatıcıyı
// paylasir. `<script setup>` icindeki degiskenler ornek-basina olurdu; bu
// yuzden burada tanimlanir. Yeni menu acilirken onceki kapatilir.
let aktifKapat = null
</script>

<script setup>
import { ref, nextTick, onMounted, onUnmounted } from 'vue'

const props = defineProps({
  gorunur: { type: Object, default: () => ({ duzenle: true, cogalt: false, sil: true }) },
  /** Ek aksiyonlar: [{ etiket, ikon, islem, sinif?, aciklama?, grup?, ayrac? }] */
  items: { type: Array, default: () => [] },
  /** Menu ustunde gosterilen kayit adi basligi. */
  baslik: { type: String, default: '' },
  /** true ise menu satira degil, liste alaninin sag ustune sabit konumlanir. */
  sabitKonum: { type: Boolean, default: false }
})

const emit = defineEmits(['duzenle', 'cogalt', 'sil', 'eylem'])

const btnRef = ref(null)
const rootEl = ref(null)
const menuRef = ref(null)
const menuStil = ref({ position: 'fixed', left: '-9999px', top: '0', visibility: 'hidden' })
const acik = ref(false)

const kapat = () => {
  acik.value = false
  if (aktifKapat === kapat) aktifKapat = null
}

const odaklanIlk = () => {
  menuRef.value?.querySelector?.('.eylem-item')?.focus?.()
}

const menuKeydown = (e) => {
  const ogeler = [...(menuRef.value?.querySelectorAll('.eylem-item') || [])]
  if (!ogeler.length) return
  const aktifIdx = ogeler.indexOf(document.activeElement)
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    ogeler[(aktifIdx + 1 + ogeler.length) % ogeler.length].focus()
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    ogeler[(aktifIdx - 1 + ogeler.length) % ogeler.length].focus()
  } else if (e.key === 'Home') {
    e.preventDefault()
    ogeler[0].focus()
  } else if (e.key === 'End') {
    e.preventDefault()
    ogeler[ogeler.length - 1].focus()
  } else if (e.key === 'Escape') {
    e.preventDefault()
    kapat()
    ;(btnRef.value?.$el || btnRef.value)?.focus?.()
  }
}

const acToggle = async (e) => {
  if (acik.value) {
    kapat()
    return
  }
  // Baska bir satirin menusu aciksa once onu kapat.
  if (aktifKapat && aktifKapat !== kapat) aktifKapat()
  aktifKapat = kapat
  acik.value = true
  // Menu olculene kadar ekran disinda ve gizli tut (body'ye teleport edildigi
  // icin varsayilan konum sol ust olurdu - "en solda aciliyor" bug'i).
  menuStil.value = { position: 'fixed', left: '-9999px', top: '0', visibility: 'hidden' }
  await nextTick()

  // Tiklanan elemani esas al; bilesen cagrilarinda currentTarget null olabilir.
  const el = e?.currentTarget || e?.target || btnRef.value?.$el || btnRef.value
  const bosluk = 8

  const gorunurGenislik = window.innerWidth
  const gorunurYukseklik = window.innerHeight

  const hesapla = () => {
    //Sabit konum: menu, satira degil listeye (tablo konteyneri) gore sag ustte acilir.
    if (props.sabitKonum) {
      const konteyner = rootEl.value?.closest?.('.table-container, .app-datatable-wrapper')
      const ham = konteyner?.getBoundingClientRect?.()
      if (ham && (ham.width || ham.height)) {
        const mw = menuRef.value?.offsetWidth || 220
        let left = (ham.right) - mw - bosluk
        left = Math.max(bosluk, Math.min(left, gorunurGenislik - mw - bosluk))
        const top = Math.max(bosluk, ham.top + bosluk)
        menuStil.value = {
          position: 'fixed',
          left: `${left}px`,
          top: `${top}px`,
          visibility: 'visible',
          maxHeight: `${Math.min(360, gorunurYukseklik - 2 * bosluk)}px`,
          maxWidth: `calc(100vw - ${2 * bosluk}px)`
        }
        return true
      }
    }
    const ham = el?.getBoundingClientRect?.()
    // Eleman henuz yerlesmediyse (0 rect) hesaplamayi ertele
    if (!ham || (!ham.width && !ham.height)) return false
    const r = {
      left: ham.left,
      right: ham.right,
      top: ham.top,
      bottom: ham.bottom
    }
    const mw = menuRef.value?.offsetWidth || 176
    // Sag kenara hizala; tasarsa sola kaydir, ekran disina cikarma
    let left = r.right - mw
    if (left < bosluk) left = r.left
    if (left + mw > gorunurGenislik - bosluk) left = gorunurGenislik - mw - bosluk
    left = Math.max(bosluk, left)

    // Menu her zaman tetikleyiciye yakin kalsin: alt/ust bosluga gore acilir
    // ve yuksekligi mevcut bosluga sigdirilir (uzun menuler kendi icinde kayar).
    const altBosluk = gorunurYukseklik - r.bottom - 8
    const ustBosluk = r.top - 8
    const asagi = altBosluk >= 200 || altBosluk >= ustBosluk
    const maxYukseklik = Math.max(140, Math.min(360, asagi ? altBosluk : ustBosluk))
    const top = asagi ? r.bottom + 8 : Math.max(8, r.top - maxYukseklik - 8)
    menuStil.value = {
      position: 'fixed',
      left: `${left}px`,
      top: `${top}px`,
      visibility: 'visible',
      maxHeight: `${maxYukseklik}px`,
      maxWidth: `calc(100vw - ${2 * bosluk}px)`
    }
    return true
  }

  for (let deneme = 0; deneme < 3 && !hesapla(); deneme++) {
    await new Promise((resolve) => requestAnimationFrame(() => resolve()))
  }
  await nextTick()
  odaklanIlk()
}

const calistir = (eylem) => {
  kapat()
  emit(eylem)
}

const calistirItem = (it) => {
  kapat()
  if (typeof it.islem === 'function') it.islem()
  emit('eylem', it.etiket)
}

const disariTikla = (e) => {
  // Capture fazinda calisir; boylece buton `@click.stop` ile bubbles'i
  // durdursa bile baska satirin ⋮'ine tiklandiginda ONCEKI menu kapanir.
  // Kendi tetik butonu (rootEl) ve acik menu (menuRef, body'ye teleport) haric.
  if (!acik.value) return
  if (rootEl.value?.contains(e.target)) return
  if (menuRef.value?.contains(e.target)) return
  kapat()
}

// Sabit konumlu menu scroll/resize'da kaymasin: kapat (menu kendi icinde
// kaydirilirken kapatma)
const kaydirincaKapat = (e) => {
  if (e && e.target && menuRef.value?.contains(e.target)) return
  if (acik.value) kapat()
}

onMounted(() => {
  document.addEventListener('click', disariTikla, true)
  window.addEventListener('scroll', kaydirincaKapat, true)
  window.addEventListener('resize', kaydirincaKapat)
})
onUnmounted(() => {
  document.removeEventListener('click', disariTikla, true)
  window.removeEventListener('scroll', kaydirincaKapat, true)
  window.removeEventListener('resize', kaydirincaKapat)
  if (aktifKapat === kapat) aktifKapat = null
})
</script>

<style scoped>
.satir-eylemler {
  position: relative;
  display: inline-flex;
  /* REDTEAM/Faz5: Satir eylem dugmesi flex satirlarda (POS sepet satiri) yer
     aliyor. `flex-shrink` verilmedigi icin dar panelde ezilip dugme metni
     kuculuyor/ekranda ust uste biniyordu. */
  flex-shrink: 0;
}
.eylem-menu {
  /* z-index (1250) < modal (1300): bir Dialog icinde acildiginda maskinin
     altinda kalir; dropdown/overlay'larin (1200) uzerinde kalmaya devam eder. */
  z-index: var(--z-menu);
  min-width: 220px;
  max-height: min(360px, 70vh);
  overflow-y: auto;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg, 14px);
  box-shadow: var(--elev-2, 0 12px 32px color-mix(in srgb, var(--black) 35%, transparent));
  padding: 6px;
  scrollbar-width: thin;
}
.eylem-menu::-webkit-scrollbar {
  width: 8px;
}
.eylem-menu::-webkit-scrollbar-thumb {
  background: color-mix(in srgb, var(--slate-400) 25%, transparent);
  border-radius: var(--radius-pill);
  border: 2px solid transparent;
  background-clip: content-box;
}
.eylem-baslik {
  padding: 6px 10px 8px;
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--text-primary);
  border-bottom: 1px solid var(--border);
  margin-bottom: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.eylem-grup {
  padding: 8px 10px 4px;
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.6px;
  text-transform: uppercase;
  color: var(--text-muted);
}
.eylem-ayrac {
  height: 1px;
  background: var(--border);
  margin: 5px 6px;
}
.eylem-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 40px;
  padding: 8px 10px;
  border: none;
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: 500;
  border-radius: var(--radius-md, 10px);
  cursor: pointer;
  text-align: left;
  white-space: nowrap;
  transition:
    background var(--dur-fast, 0.15s) var(--ease-standard, ease),
    color var(--dur-fast, 0.15s) var(--ease-standard, ease);
}
.eylem-item:hover {
  background: var(--accent-soft);
  color: var(--accent-text);
}
.eylem-item:active {
  transform: translateY(1px);
}
.eylem-item:focus-visible {
  outline: none;
  box-shadow: 0 0 0 3px var(--accent-soft-strong);
}
/* Ikon rozeti: yuvarlak-kare tintli zemin. */
.eylem-item > i {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-lg);
  transition:
    background var(--dur-fast, 0.15s) var(--ease-standard, ease),
    color var(--dur-fast, 0.15s) var(--ease-standard, ease);
}
.eylem-item:hover > i {
  background: var(--accent-soft-strong);
  color: var(--accent-text);
}
.eylem-metin {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.eylem-aciklama {
  font-size: var(--font-xs);
  font-weight: 400;
  color: var(--text-muted);
  white-space: normal;
  line-height: 1.25;
  transition: color var(--dur-fast, 0.15s) var(--ease-standard, ease);
}
.eylem-item:hover .eylem-aciklama {
  color: var(--accent-text);
  opacity: 0.9;
}
/* Renk kodlama: finansal aksiyonlar bir bakista ayirt edilir. */
.eylem-item.eylem-pozitif > i {
  background: var(--success-soft);
  color: var(--success, var(--green-500));
}
.eylem-item.eylem-pozitif:hover {
  background: var(--success-soft);
  color: var(--success, var(--green-500));
}
.eylem-item.eylem-pozitif:hover > i {
  background: var(--success-soft);
  color: var(--success, var(--green-500));
}
.eylem-item.eylem-uyari > i {
  background: var(--warning-soft);
  color: var(--warning, var(--amber-500));
}
.eylem-item.eylem-uyari:hover {
  background: var(--warning-soft);
  color: var(--warning, var(--amber-500));
}
.eylem-item.eylem-uyari:hover > i {
  background: var(--warning-soft);
  color: var(--warning, var(--amber-500));
}
/* Yikici aksiyon: ayrac + kirmizi. */
.eylem-item.eylem-sil {
  color: var(--danger, var(--red-500));
  margin-top: 6px;
  border-top: 1px solid var(--border);
  border-radius: 0 0 var(--radius-md, 10px) var(--radius-md, 10px);
}
.eylem-item.eylem-sil > i {
  background: var(--danger-soft);
  color: var(--danger, var(--red-500));
}
.eylem-item.eylem-sil:hover {
  background: var(--danger-soft);
  color: var(--danger, var(--red-500));
}
.eylem-item.eylem-sil:hover > i {
  background: var(--danger-soft);
  color: var(--danger, var(--red-500));
}
.fade-enter-active,
.fade-leave-active {
  transition:
    opacity 0.15s,
    transform 0.15s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: translateY(-4px) scale(0.98);
}
@media (prefers-reduced-motion: reduce) {
  .fade-enter-active,
  .fade-leave-active {
    transition: none;
  }
}
</style>
