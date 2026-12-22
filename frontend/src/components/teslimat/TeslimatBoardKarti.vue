<template>
  <article
    class="board-kart"
    :class="[durumSinifi, { 'board-kart--gecikti': teslimat?.gecikti }]"
    :data-test="`teslimat-board-kart`"
  >
    <!-- Gercek buton + kaplama (stretched-link): kartin tamami tiklanabilir
         kalir, klavye/AT icin gercek bir button vardir; article uzerinde
         role=button tasimadigimiz icin ARIA rol uyarisi olusmaz. -->
    <button
      type="button"
      class="board-kart-tikla"
      :aria-label="ariaEtiket"
      @click="emit('sec', teslimat)"
    />
    <!-- Accessible name gorunen metinden turetilir; durum yalnizca renkle
         degil, gizli metinle de duyurulur. -->
    <span class="sr-only">{{ durumEtiket }}</span>
    <header class="board-kart-ust">
      <strong class="board-kart-musteri">{{ musteri }}</strong>
      <span class="board-kart-fatura">{{ faturaNo }}</span>
    </header>

    <p class="board-kart-adres">
      <i
        class="pi pi-map-marker"
        aria-hidden="true"
      />
      <span>{{ adres }}</span>
    </p>

    <footer class="board-kart-alt">
      <span class="board-kart-tarih">
        <i
          class="pi pi-calendar"
          aria-hidden="true"
        />
        {{ tarihMetni }}
      </span>
      <span class="board-kart-sofor">
        <i
          class="pi pi-user"
          aria-hidden="true"
        />
        {{ soforMetni }}
      </span>
    </footer>

    <div class="board-kart-rozetler">
      <span
        v-if="teslimat?.gecikti"
        class="board-kart-rozet board-kart-rozet--gecikti"
        data-test="teslimat-board-gecikti"
      >{{ t('teslimatlar.gecikti') }}</span>
      <span
        v-if="teslimat?.durum === 'IPTAL'"
        class="board-kart-rozet board-kart-rozet--sorunlu"
        data-test="teslimat-board-sorunlu"
      >{{ t('teslimatlar.boardSorunlu') }}</span>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatTarih } from '../../utils/format.js'

const props = defineProps({
  teslimat: { type: Object, default: null }
})

const emit = defineEmits(['sec'])
const { t } = useI18n()

const musteri = computed(() => props.teslimat?.musteriAdi || t('teslimatlar.musteri'))
const faturaNo = computed(() => {
  if (props.teslimat?.faturaNumarasi) return props.teslimat.faturaNumarasi
  if (props.teslimat?.faturaId != null) return t('teslimatlar.faturaNo', { id: props.teslimat.faturaId })
  if (props.teslimat?.siparisId != null) return `${t('teslimatlar.siparisEtiketi')} #${props.teslimat.siparisId}`
  return '—'
})
const adres = computed(() => props.teslimat?.teslimatAdresi || '—')
const tarihMetni = computed(() => (
  props.teslimat?.beklenenTeslimTarihi
    ? formatTarih(props.teslimat.beklenenTeslimTarihi)
    : t('teslimatlar.boardTarihYok')
))
const soforMetni = computed(() => (
  props.teslimat?.driverAd || t('teslimatlar.boardSoforYok')
))

const durumSinifi = computed(() => {
  const durum = props.teslimat?.durum
  if (durum === 'YOLDA') return 'board-kart--yolda'
  if (durum === 'TESLIM_EDILDI') return 'board-kart--teslim'
  if (durum === 'IPTAL') return 'board-kart--iptal'
  return 'board-kart--beklemede'
})

const durumEtiket = computed(() => {
  const durum = props.teslimat?.durum
  const anahtar = {
    BEKLEMEDE: 'teslimatlar.durumBeklemede',
    YOLDA: 'teslimatlar.durumYolda',
    TESLIM_EDILDI: 'teslimatlar.durumTeslimEdildi',
    IPTAL: 'teslimatlar.durumIptal'
  }[durum]
  return anahtar ? t(anahtar) : durum || ''
})

// Butonun erisilebilir adi: gorunen tum kritik alanlar + durum.
const ariaEtiket = computed(() => (
  `${durumEtiket.value}, ${musteri.value}, ${faturaNo.value}, ${adres.value}, ${tarihMetni.value}, ${soforMetni.value}`
))
</script>

<style scoped>
.board-kart {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-width: 0;
  padding: 11px 12px 10px;
  border: 1px solid var(--border);
  border-left: 3px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  color: inherit;
  cursor: pointer;
  text-align: left;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard);
}
.board-kart:hover,
.board-kart:focus-within {
  border-color: var(--accent-border);
  background: var(--bg-secondary);
}
.board-kart-tikla {
  position: absolute;
  inset: 0;
  z-index: 1;
  width: 100%;
  height: 100%;
  padding: 0;
  border: 0;
  border-radius: inherit;
  background: transparent;
  cursor: pointer;
}
.board-kart-tikla:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.board-kart--beklemede {
  border-left-color: var(--warning-text);
}
.board-kart--yolda {
  border-left-color: var(--info-text);
}
.board-kart--teslim {
  border-left-color: var(--success-text);
}
.board-kart--iptal {
  border-left-color: var(--danger-text);
}

.board-kart-ust {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  min-width: 0;
}
.board-kart-musteri {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-primary);
  font-size: var(--font-12-5);
  font-weight: 700;
}
.board-kart-fatura {
  flex-shrink: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.board-kart-adres {
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  line-height: 1.35;
  word-break: break-word;
}
.board-kart-adres i {
  margin-right: 3px;
  color: var(--text-muted);
  font-size: var(--font-xs);
}

.board-kart-alt {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 12px;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.board-kart-alt i {
  margin-right: 3px;
  font-size: var(--font-xs);
}
.board-kart-tarih,
.board-kart-sofor {
  display: inline-flex;
  align-items: center;
  min-width: 0;
}
.board-kart-sofor {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.board-kart-rozetler {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}
.board-kart-rozet {
  padding: 1px 6px;
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.03em;
  text-transform: uppercase;
}
.board-kart-rozet--gecikti {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.board-kart-rozet--sorunlu {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
</style>
