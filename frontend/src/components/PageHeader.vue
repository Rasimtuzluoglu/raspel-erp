<template>
  <div class="page-header">
    <div class="page-header-main">
      <div class="page-header-content">
        <div class="page-header-title">
          <i
            v-if="icon"
            :class="icon"
            class="page-header-icon"
          />
          <h1 class="page-header-heading">
            {{ title }}
          </h1>
        </div>
        <p
          v-if="headerDesc"
          class="page-header-desc"
        >
          {{ headerDesc }}
        </p>
      </div>
      <div
        v-if="$slots.actions || $slots.default || yonetimSayfasiMi"
        class="page-header-actions"
      >
        <component
          :is="geriBileseni"
          v-if="yonetimSayfasiMi"
          :type="routerVar ? undefined : 'button'"
          class="page-header-ayarlar"
          data-test="page-header-ayarlar"
          :to="routerVar ? ayarlaraDonusYolu : undefined"
          @click="routerVar ? undefined : ayarlaraDon"
        >
          <i
            class="pi pi-arrow-left"
            aria-hidden="true"
          />
          <span>{{ ayarlarEtiketi }}</span>
        </component>
        <slot name="actions" />
        <slot />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, getCurrentInstance } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { YONETIM_BAGLANTILARI } from '../config/ayarlar.js'

const props = defineProps({
  title: { type: String, required: true },
  icon: { type: String, default: null },
  description: { type: String, default: null },
  subtitle: { type: String, default: null }
})

const headerDesc = computed(() => props.description || props.subtitle || null)

// Yonetim sayfalari Ayarlar'dan ayrildi; route YONETIM_BAGLANTILARI icindeyse
// "Ayarlar" donus baglantisi otomatik gosterilir. Izole testlerde router veya
// i18n olmayabilir; guvenli fallback kullanilir.
const globalProps = getCurrentInstance()?.appContext?.config?.globalProperties
const yonetimSayfasiMi = computed(() => {
  const yol = globalProps?.$route?.path
  // Sistem Merkezi kendi sidebar girisidir; Ayarlar donus baglantisi gosterilmez.
  if (!yol || yol === '/sistem') return false
  return YONETIM_BAGLANTILARI.some((baglanti) => baglanti.yol === yol)
})
let t = (anahtar) => (anahtar === 'nav.hesapAyarlari' ? 'Ayarlar' : anahtar)
try {
  const i18n = useI18n()
  if (typeof i18n?.t === 'function') t = i18n.t
} catch {
  /* i18n eklentisi olmadan mount edilen izole testler */
}
const ayarlarEtiketi = computed(() => t('nav.hesapAyarlari'))
const AYARLAR_YOLU = '/hesap-ayarlari'

// Yalnizca ayni uygulamadaki Ayarlar adresine (query/hash dahil) izin ver;
// dis origin, protokol veya benzeri baska bir path guvenli fallback'e duser.
const guvenliAyarlarGeriYolu = () => {
  try {
    const geri = window.history?.state?.back
    if (typeof geri === 'string' && /^\/hesap-ayarlari(?:[?#/]|$)/.test(geri)) {
      return geri
    }
  } catch {
    /* history erisilemezse fallback */
  }
  return AYARLAR_YOLU
}

const routerVar = computed(() => globalProps?.$router || null)
const geriBileseni = computed(() => (routerVar.value ? RouterLink : 'button'))

// Route degisiminde yeniden hesaplansin: kullanici Ayarlar'in bir bolumunden
// (or. ?bolum=guvenlik) yonetim sayfasina gectiyse ayni URL'e geri doner.
const ayarlaraDonusYolu = computed(() => {
  void globalProps?.$route?.fullPath
  return guvenliAyarlarGeriYolu()
})

const ayarlaraDon = () => {
  globalProps?.$router?.push(guvenliAyarlarGeriYolu())
}
</script>

<style scoped>
.page-header {
  margin-bottom: 16px;
  max-width: 100%;
}
.page-header-main {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  flex-wrap: wrap;
  min-width: 0;
}
.page-header-content {
  flex: 1 1 220px;
  min-width: 0;
}
.page-header-title {
  display: flex;
  align-items: center;
  gap: 10px;
  line-height: 1.2;
}
.page-header-icon {
  font-size: var(--font-24);
  line-height: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: var(--primary-color, var(--accent));
}
.page-header-heading {
  font-size: var(--font-2xl);
  font-weight: 600;
  margin: 0;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  word-break: break-word;
}
.page-header-desc {
  margin: 4px 0 0 0;
  font-size: var(--font-13-5);
  color: var(--text-secondary, var(--text-muted));
  overflow-wrap: anywhere;
}
.page-header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  min-width: 0;
  max-width: 100%;
}
.page-header-ayarlar {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  text-decoration: none;
  white-space: nowrap;
  flex: 0 0 auto;
  cursor: pointer;
  transition:
    background-color var(--dur-fast) ease,
    color var(--dur-fast) ease,
    border-color var(--dur-fast) ease;
}
@media (hover: hover) and (pointer: fine) {
  .page-header-ayarlar:hover {
    background: var(--bg-secondary);
    color: var(--text-primary);
    border-color: var(--accent-border, var(--border));
  }
}
.page-header-ayarlar:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.page-header-ayarlar .pi {
  font-size: var(--font-sm);
}
/* Mobil: aksiyonlar tek satirlik yatay kaydirilabilir arac cubuguna iner.
   Masaustu sarmalama davranisi ve DOM sirasi degismez. */
@media (max-width: 640px) {
  .page-header-main {
    align-items: stretch;
    gap: var(--space-3);
  }
  .page-header-actions {
    flex-wrap: nowrap;
    width: 100%;
    overflow-x: auto;
    padding-bottom: 2px;
    scrollbar-width: thin;
    -webkit-overflow-scrolling: touch;
  }
  .page-header-actions > :deep(*) {
    flex: 0 0 auto;
  }
  /* Yalnizca yardim tetikleyicisi olan sayfalarda aksiyon cubugu basligin
     yaninda kalir; tek basina alt satira dusup bosluk yaratmaz. */
  .page-header-actions:has(> :only-child) {
    width: auto;
    margin-left: auto;
    overflow: visible;
    padding-bottom: 0;
  }
  .page-header-actions :deep(.tarih-hizli) {
    flex-wrap: nowrap;
    flex-shrink: 0;
  }
  .page-header-actions :deep(.p-button) {
    min-height: var(--dokunma-hedef);
    white-space: nowrap;
  }
}
/* Dokunmatik: yatay kaydirilabilir aksiyon cubugunda tarayici scrollbar'i
   gizlenir; kesilen son oge kaydirilabilirlik ipucu olarak kalir. */
@media (max-width: 640px) and (hover: none) and (pointer: coarse) {
  .page-header-actions {
    scrollbar-width: none;
  }
  .page-header-actions::-webkit-scrollbar {
    display: none;
  }
}
</style>
