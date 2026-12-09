<template>
  <!--
    Cip = kucuk, tek satirlik filtre/durum kontrolu.

    Kok eleman her zaman <button type="button">. Ic ice buton gecersiz HTML
    oldugu icin kaldirma islemi cipin TAMAMINA baglidir: `kaldirilabilir`
    cipin tamami (× ikonu dahil) 44px'lik mobil dokunma hedefidir ve
    tiklandiginda `kaldir` yayar. Boylece hem erisilebilirlik hem de
    "ciplere dokun, kalksin" davranisi korunur.
  -->
  <button
    type="button"
    class="app-cip"
    :class="siniflar"
    :aria-pressed="ariaPressed"
    :aria-label="kaldirEtiketi || undefined"
    @click="tikladi"
  >
    <i
      v-if="ikon"
      :class="ikon"
      class="app-cip-ikon"
      aria-hidden="true"
    />
    <span class="app-cip-metin"><slot /></span>
    <i
      v-if="kaldirilabilir"
      class="pi pi-times app-cip-kaldir"
      aria-hidden="true"
    />
  </button>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  /** durum: durum filtresi (toggle), filtre: aktif/kaldirilabilir filtre, aksiyon: islem butonu */
  tur: {
    type: String,
    default: 'durum',
    validator: (v) => ['durum', 'filtre', 'aksiyon'].includes(v)
  },
  /** notr | bilgi | basari | uyari | tehlike | vurgu */
  ton: {
    type: String,
    default: 'notr',
    validator: (v) => ['notr', 'bilgi', 'basari', 'uyari', 'tehlike', 'vurgu'].includes(v)
  },
  /** sm | md */
  boyut: {
    type: String,
    default: 'sm',
    validator: (v) => ['sm', 'md'].includes(v)
  },
  /** Toggle ciplerinde secili durumu (aria-pressed). */
  secili: { type: Boolean, default: false },
  /** Sagda × gosterir; cipin tamami kaldirma butonu olur. */
  kaldirilabilir: { type: Boolean, default: false },
  /** Kaldirma ikonunun erisilebilir adi (cipin aria-label'i olur). */
  kaldirEtiketi: { type: String, default: '' },
  /** PrimeIcons sinifi, orn. "pi pi-check-circle". */
  ikon: { type: String, default: '' }
})

const emit = defineEmits(['kaldir', 'tikla'])

/**
 * `durum` cipleri yalnizca seciliyken renklenir: secili olmayan filtreler
 * notr kalir (60-30-10). `filtre` cipleri zaten aktif filtreyi temsil eder,
 * `aksiyon` cipleri ise her zaman kendi tonunu tasir.
 */
const etkinTon = computed(() =>
  props.tur === 'durum' && !props.secili ? 'notr' : props.ton
)

const siniflar = computed(() => [
  `app-cip--tur-${props.tur}`,
  `app-cip--ton-${etkinTon.value}`,
  `app-cip--boyut-${props.boyut}`,
  {
    'app-cip--secili': props.secili && props.tur !== 'aksiyon',
    'app-cip--kaldirilabilir': props.kaldirilabilir
  }
])

/** aksiyon cipleri buton gibi davranir; durum/filtre cipleri toggle'dir. */
const ariaPressed = computed(() => {
  if (props.tur === 'aksiyon') return undefined
  return props.secili ? 'true' : 'false'
})

const tikladi = () => {
  // × ayri bir buton degil: cipin tamami kaldirma hedefidir.
  if (props.kaldirilabilir) {
    emit('kaldir')
    return
  }
  if (props.tur === 'aksiyon') emit('tikla')
}
</script>

<style scoped>
.app-cip {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  min-height: var(--cip-yukseklik-sm);
  padding: var(--space-1) var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-family: inherit;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  line-height: 1.2;
  white-space: nowrap;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard);
}

.app-cip:hover {
  border-color: var(--accent-border);
}

/* Tema degiskeni `--accent` olan odak halkasi (kontrol tabanli). */
.app-cip:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}

.app-cip-metin {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
}

.app-cip-ikon {
  font-size: var(--font-xs);
}

.app-cip-kaldir {
  font-size: var(--font-xs);
  opacity: 0.75;
}

.app-cip--boyut-md {
  min-height: var(--cip-yukseklik-md);
  padding: var(--space-2) var(--space-5);
  font-size: var(--font-md);
}

/* --- Tonlar: yalnizca secili/aktif cipte renk; secili olmayan notr kalir. --- */
.app-cip--ton-notr {
  background: var(--bg-card);
  border-color: var(--border);
  color: var(--text-secondary);
}
.app-cip--ton-notr:hover {
  background: var(--bg-muted);
  color: var(--text-primary);
}

.app-cip--ton-vurgu {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.app-cip--ton-bilgi {
  background: var(--info-soft);
  border-color: var(--info-border);
  color: var(--info-on-soft);
}
.app-cip--ton-basari {
  background: var(--success-soft);
  border-color: var(--success-border);
  color: var(--success-on-soft);
}
.app-cip--ton-uyari {
  background: var(--warning-soft);
  border-color: var(--warning-border);
  color: var(--warning-on-soft);
}
.app-cip--ton-tehlike {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-on-soft);
}

/* Renkli cipte hover metni bogmasin; yalniz kenar vurgusu artar. */
.app-cip--ton-vurgu:hover {
  border-color: var(--accent);
}
.app-cip--ton-bilgi:hover {
  border-color: var(--info);
}
.app-cip--ton-basari:hover {
  border-color: var(--success);
}
.app-cip--ton-uyari:hover {
  border-color: var(--warning);
}
.app-cip--ton-tehlike:hover {
  border-color: var(--danger);
}

/* Dokunma hedefi: islem ve kaldirma cipleri mobilde 44px. */
@media (max-width: 640px) {
  .app-cip--aksiyon,
  .app-cip--kaldirilabilir {
    min-height: var(--cip-yukseklik-dokunma);
  }
  .app-cip-kaldir {
    font-size: var(--font-md);
  }
}
</style>
