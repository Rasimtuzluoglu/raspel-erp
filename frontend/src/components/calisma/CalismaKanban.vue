<template>
  <div
    class="ck-kapsam"
    data-test="calisma-kanban"
  >
    <p class="ck-ipucu">
      <i
        class="pi pi-directions"
        aria-hidden="true"
      />
      {{ t('calisma.kanbanIpucu') }}
    </p>
    <ul
      class="ck-kolonlar"
      role="list"
      :aria-label="t('calisma.kanbanAria')"
    >
      <li
        v-for="kolon in KANBAN_KOLONLARI"
        :key="kolon"
        class="ck-kolon"
        :data-test="`ck-kolon-${kolon}`"
        @dragover.prevent
        @drop.prevent="birak($event, kolon)"
      >
        <header class="ck-kolon-ust">
          <span
            class="ck-kolon-nokta"
            :class="durumSinifi(kolon)"
            aria-hidden="true"
          />
          <h3 class="ck-kolon-baslik">
            {{ durumEtiketi(t, kolon) }}
          </h3>
          <span class="ck-kolon-sayi">{{ (kolonlar[kolon] || []).length }}</span>
        </header>

        <p
          v-if="!(kolonlar[kolon] || []).length"
          class="ck-bos"
        >
          {{ t('calisma.kanbanBos') }}
        </p>

        <div class="ck-kartlar">
          <article
            v-for="g in kolonlar[kolon] || []"
            :key="g.id"
            class="ck-kart"
            :class="{ 'ck-kart--gecikti': g.gecikti, 'ck-kart--surukleniyor': suruklenenId === g.id }"
            draggable="true"
            @dragstart="surukleBasla($event, g)"
            @dragend="surukleBitir"
          >
            <button
              type="button"
              class="ck-baslik"
              :aria-label="t('calisma.goreviAcBaslik', { baslik: g.baslik })"
              @click="emit('gorev-sec', g.id)"
            >
              {{ g.baslik }}
            </button>

            <div class="ck-etiketler">
              <span
                class="cg-etiket"
                :class="oncelikSinifi(g.oncelik)"
              >{{ oncelikEtiketi(t, g.oncelik) }}</span>
              <span
                v-if="g.departmanAd"
                class="ck-departman"
              >{{ g.departmanAd }}</span>
            </div>

            <div
              v-if="g.sorumluAd"
              class="ck-sorumlu"
            >
              <i
                class="pi pi-user"
                aria-hidden="true"
              />
              <span>{{ g.sorumluAd }}</span>
            </div>

            <div
              v-if="g.sonTeslimTarihi"
              class="ck-teslim"
              :class="{ 'ck-teslim--gecikti': g.gecikti }"
            >
              <i
                class="pi pi-calendar"
                aria-hidden="true"
              />
              <span>{{ tarih(g.sonTeslimTarihi) }}</span>
              <span
                v-if="g.gecikti && g.gecikmeGun > 0"
                class="ck-gecikme"
              >{{ t('calisma.gunGecikme', { n: g.gecikmeGun }) }}</span>
            </div>

            <div
              class="ck-ilerleme"
              role="progressbar"
              :aria-label="t('calisma.ilerleme')"
              :aria-valuenow="sayi(g.ilerlemeYuzde)"
              aria-valuemin="0"
              aria-valuemax="100"
            >
              <span
                class="ck-ilerleme-dolgu"
                :style="{ width: `${Math.min(100, Math.max(0, sayi(g.ilerlemeYuzde)))}%` }"
              />
            </div>

            <div class="ck-sayilar">
              <span
                v-if="sayi(g.altGorevSayisi) > 0"
                class="ck-sayi"
                :title="t('calisma.kanbanAltGorev')"
              >
                <i
                  class="pi pi-sitemap"
                  aria-hidden="true"
                />
                {{ g.altGorevSayisi }}
                <span class="sr-only">{{ t('calisma.kanbanAltGorev') }}</span>
              </span>
              <span
                v-if="sayi(g.kontrolToplam) > 0"
                class="ck-sayi"
                :title="t('calisma.kanbanKontrol')"
              >
                <i
                  class="pi pi-check-square"
                  aria-hidden="true"
                />
                {{ sayi(g.kontrolTamam) }}/{{ sayi(g.kontrolToplam) }}
                <span class="sr-only">{{ t('calisma.kanbanKontrol') }}</span>
              </span>
              <span
                v-if="g.yorumSayisi != null"
                class="ck-sayi"
                :title="t('calisma.kanbanYorum')"
              >
                <i
                  class="pi pi-comment"
                  aria-hidden="true"
                />
                {{ g.yorumSayisi }}
                <span class="sr-only">{{ t('calisma.kanbanYorum') }}</span>
              </span>
            </div>

            <label class="ck-durum-alan">
              <span class="sr-only">{{ t('calisma.durumDegistir') }}</span>
              <AppSelect
                class="ck-durum"
                :model-value="g.durum || kolon"
                :options="durumSecenekleri"
                :aria-label="t('calisma.durumDegistir')"
                @change="(deger) => durumDegistir(deger, g)"
                @click.stop
              />
            </label>
          </article>
        </div>
      </li>
    </ul>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatDate } from '../../utils/format.js'
import AppSelect from '../form/AppSelect.vue'
import {
  DURUMLAR,
  KANBAN_KOLONLARI,
  durumEtiketi,
  oncelikEtiketi,
  durumSinifi,
  oncelikSinifi,
  sayi
} from './calismaYardimci.js'

const props = defineProps({
  kolonlar: { type: Object, default: () => ({}) }
})
const emit = defineEmits(['gorev-sec', 'durum-degistir'])
const { t } = useI18n()

const suruklenenId = ref(null)

const tarih = (v) => formatDate(v, '')

const surukleBasla = (event, gorev) => {
  suruklenenId.value = gorev.id
  try {
    event?.dataTransfer?.setData('text/plain', String(gorev.id))
    if (event?.dataTransfer) event.dataTransfer.effectAllowed = 'move'
  } catch {
    /* yoksay */
  }
}

const surukleBitir = () => {
  suruklenenId.value = null
}

const birak = (event, hedefDurum) => {
  let id = suruklenenId.value
  if (id == null) {
    try {
      id = event?.dataTransfer?.getData('text/plain')
    } catch {
      id = null
    }
  }
  suruklenenId.value = null
  if (id == null || id === '') return
  const tumGorevler = KANBAN_KOLONLARI.flatMap((k) => props.kolonlar[k] || [])
  const gorev = tumGorevler.find((g) => String(g.id) === String(id))
  if (!gorev || gorev.durum === hedefDurum) return
  emit('durum-degistir', gorev.id, hedefDurum)
}

const durumDegistir = (yeni, gorev) => {
  if (!yeni || yeni === gorev.durum) return
  emit('durum-degistir', gorev.id, yeni)
}

const durumSecenekleri = computed(() =>
  DURUMLAR.map((durum) => ({ label: durumEtiketi(t, durum), value: durum }))
)
</script>

<style scoped>
.ck-kapsam {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}

.ck-ipucu {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-sm);
}

.ck-kolonlar {
  display: grid;
  grid-template-columns: repeat(5, minmax(240px, 1fr));
  gap: var(--space-5);
  margin: 0;
  padding: 0 0 var(--space-3);
  list-style: none;
  overflow-x: auto;
}

.ck-kolon {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-height: 320px;
  padding: var(--space-5);
  background: var(--bg-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
}

.ck-kolon-ust {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding-bottom: var(--space-3);
  border-bottom: 1px solid var(--border);
}

.ck-kolon-nokta {
  width: 10px;
  height: 10px;
  border-radius: var(--radius-pill);
  background: var(--text-muted);
  flex-shrink: 0;
}

.ck-kolon-nokta.cg-durum--yapilacak {
  background: var(--text-muted);
}

.ck-kolon-nokta.cg-durum--devam {
  background: var(--info);
}

.ck-kolon-nokta.cg-durum--beklemede {
  background: var(--warning);
}

.ck-kolon-nokta.cg-durum--onay {
  background: var(--purple);
}

.ck-kolon-nokta.cg-durum--tamam {
  background: var(--success);
}

.ck-kolon-baslik {
  margin: 0;
  flex: 1;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
}

.ck-kolon-sayi {
  padding: 2px var(--space-4);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}

.ck-bos {
  margin: 0;
  padding: var(--space-6) var(--space-3);
  color: var(--text-muted);
  font-size: var(--font-sm);
  text-align: center;
}

.ck-kartlar {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  min-height: 48px;
}

.ck-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-5);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-kart);
  cursor: grab;
  transition: border-color var(--dur-base) var(--ease-out),
    transform var(--dur-base) var(--ease-out);
}

.ck-kart:hover {
  border-color: var(--border-strong);
}

.ck-kart--gecikti {
  border-left: 3px solid var(--danger);
}

.ck-kart--surukleniyor {
  opacity: 0.6;
  transform: scale(0.99);
}

.ck-baslik {
  padding: 0;
  background: none;
  border: none;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  text-align: left;
  line-height: 1.4;
  cursor: pointer;
  overflow-wrap: anywhere;
}

.ck-baslik:hover {
  color: var(--accent-text);
}

.ck-baslik:focus-visible,
.ck-durum:focus-visible {
  outline: none;
  box-shadow: var(--focus-ring);
  border-radius: var(--radius-sm);
}

.ck-etiketler {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-3);
}

.cg-etiket {
  display: inline-flex;
  align-items: center;
  padding: 2px var(--space-4);
  border-radius: var(--radius-pill);
  border: 1px solid var(--border);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
}

.cg-oncelik--dusuk {
  background: var(--bg-muted);
  color: var(--text-secondary);
}

.cg-oncelik--orta {
  background: var(--info-soft);
  border-color: var(--info-border);
  color: var(--info-text);
}

.cg-oncelik--yuksek {
  background: var(--warning-soft);
  border-color: var(--warning-border);
  color: var(--warning-text);
}

.cg-oncelik--acil {
  background: var(--danger-soft);
  border-color: var(--danger-border);
  color: var(--danger-text);
}

.ck-departman {
  color: var(--text-muted);
  font-size: var(--font-2xs);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ck-sorumlu,
.ck-teslim {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}

.ck-teslim--gecikti {
  color: var(--danger-text);
}

.ck-gecikme {
  margin-left: var(--space-2);
  font-weight: var(--weight-semibold);
}

.ck-ilerleme {
  height: 6px;
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  overflow: hidden;
}

.ck-ilerleme-dolgu {
  display: block;
  height: 100%;
  border-radius: var(--radius-pill);
  background: var(--accent);
  transition: width var(--dur-base) var(--ease-out);
}

.ck-sayilar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  color: var(--text-muted);
  font-size: var(--font-xs);
}

.ck-sayi {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
}

.ck-durum-alan {
  display: block;
}

.ck-durum {
  width: 100%;
  min-height: 36px;
  padding: var(--space-2) var(--space-4);
  background: var(--bg-secondary);
  color: var(--text-primary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  font-size: var(--font-sm);
  font-family: inherit;
  cursor: pointer;
}
@layer app {
  .ck-durum.p-select {
    width: 100%;
    min-height: var(--dokunma-hedef) !important;
    border-radius: var(--radius-sm) !important;
    background: var(--bg-secondary) !important;
  }
  .ck-durum .p-select-label {
    padding: 0 var(--space-4) !important;
    font-size: var(--font-sm) !important;
  }
  .ck-durum .p-select-dropdown {
    width: 32px !important;
    min-width: 32px !important;
  }
}

@media (max-width: 900px) {
  .ck-kolonlar {
    grid-template-columns: repeat(5, minmax(220px, 1fr));
  }
}
</style>
