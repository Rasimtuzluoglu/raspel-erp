<template>
  <Drawer
    :visible="visible"
    position="right"
    :modal="true"
    :block-scroll="true"
    :style="drawerStil"
    @update:visible="emit('update:visible', $event)"
  >
    <template #header>
      <div
        v-if="teslimat"
        class="detay-baslik"
        data-test="teslimat-detay-baslik"
      >
        <span class="detay-eyebrow">{{ faturaNo }}</span>
        <h2 class="detay-musteri">
          {{ musteri }}
        </h2>
        <div class="detay-rozetler">
          <Tag
            :value="durumEtiketi"
            :severity="durumSeverity"
          />
          <Tag
            v-if="teslimat.gecikti"
            :value="t('teslimatlar.gecikti')"
            severity="danger"
          />
          <Tag
            v-if="teslimat.durum === 'IPTAL'"
            :value="t('teslimatlar.boardSorunlu')"
            severity="danger"
          />
        </div>
      </div>
    </template>

    <div
      v-if="teslimat"
      class="detay-govde"
      data-test="teslimat-detay"
    >
      <section class="detay-bolum">
        <h3 class="detay-bolum-baslik">
          {{ t('teslimatlar.boardOzet') }}
        </h3>
        <dl class="detay-meta">
          <div class="detay-meta-satir">
            <dt>{{ t('teslimatlar.boardSofor') }}</dt>
            <dd>{{ soforAdi }}</dd>
          </div>
          <div class="detay-meta-satir">
            <dt>{{ t('teslimatlar.beklenenTeslim') }}</dt>
            <dd>{{ tarihMetni }}</dd>
          </div>
          <div
            v-if="teslimat.siparisId"
            class="detay-meta-satir"
          >
            <dt>{{ t('teslimatlar.siparisEtiketi') }}</dt>
            <dd>#{{ teslimat.siparisId }}</dd>
          </div>
          <div class="detay-meta-satir">
            <dt>{{ t('teslimatlar.boardDurum') }}</dt>
            <dd>{{ durumEtiketi }}</dd>
          </div>
        </dl>
      </section>

      <section class="detay-bolum">
        <h3 class="detay-bolum-baslik">
          {{ t('teslimatlar.boardAdres') }}
        </h3>
        <p class="detay-adres">
          <i
            class="pi pi-map-marker"
            aria-hidden="true"
          />
          <span>{{ teslimat.teslimatAdresi || '—' }}</span>
        </p>
        <div class="detay-baglantilar">
          <a
            v-if="teslimat.teslimatAdresi"
            class="detay-baglanti"
            :href="haritaUrl"
            target="_blank"
            rel="noopener noreferrer"
            data-test="teslimat-board-harita"
          >
            <i
              class="pi pi-directions"
              aria-hidden="true"
            />
            {{ t('teslimatlar.boardHaritadaAc') }}
          </a>
          <a
            v-if="telefonUrl"
            class="detay-baglanti"
            :href="telefonUrl"
            data-test="teslimat-board-telefon"
          >
            <i
              class="pi pi-phone"
              aria-hidden="true"
            />
            {{ t('teslimatlar.boardAra') }}
          </a>
          <a
            v-if="waUrl"
            class="detay-baglanti"
            :href="waUrl"
            target="_blank"
            rel="noopener noreferrer"
            data-test="teslimat-board-whatsapp"
          >
            <i
              class="pi pi-whatsapp"
              aria-hidden="true"
            />
            {{ t('teslimatlar.boardWhatsapp') }}
          </a>
        </div>
      </section>

      <section
        v-if="teslimat.notlar"
        class="detay-bolum"
      >
        <h3 class="detay-bolum-baslik">
          {{ t('teslimatlar.boardNotlar') }}
        </h3>
        <p class="detay-not">
          {{ teslimat.notlar }}
        </p>
      </section>

      <section
        v-if="teslimat.durum === 'TESLIM_EDILDI'"
        class="detay-bolum"
      >
        <h3 class="detay-bolum-baslik">
          {{ t('teslimatlar.boardKanit') }}
        </h3>
        <div class="detay-kanit">
          <div
            v-if="teslimat.teslimImzaUrl"
            class="detay-kanit-kutu"
          >
            <span class="detay-kanit-etiket">{{ t('teslimatlar.imza') }}</span>
            <img
              :src="teslimat.teslimImzaUrl"
              class="detay-imza"
              :alt="t('teslimatlar.imza')"
            >
          </div>
          <div
            v-if="teslimat.teslimatFoto"
            class="detay-kanit-kutu"
          >
            <span class="detay-kanit-etiket">{{ t('teslimatlar.teslimatFotografi') }}</span>
            <img
              :src="teslimat.teslimatFoto"
              class="detay-foto"
              :alt="t('teslimatlar.teslimatFotografi')"
            >
          </div>
          <dl class="detay-meta">
            <div class="detay-meta-satir">
              <dt>{{ t('teslimatlar.teslimAlanEtiket') }}</dt>
              <dd>{{ teslimat.teslimAlanAd || '—' }}</dd>
            </div>
            <div
              v-if="teslimat.teslimNotu"
              class="detay-meta-satir"
            >
              <dt>{{ t('teslimatlar.teslimNotu') }}</dt>
              <dd>{{ teslimat.teslimNotu }}</dd>
            </div>
            <div
              v-if="teslimat.teslimKonum"
              class="detay-meta-satir"
            >
              <dt>{{ t('teslimatlar.boardKonum') }}</dt>
              <dd>{{ teslimat.teslimKonum }}</dd>
            </div>
            <div
              v-if="teslimat.teslimEdenAd"
              class="detay-meta-satir"
            >
              <dt>{{ t('teslimatlar.teslimEdenEtiket') }}</dt>
              <dd>{{ teslimat.teslimEdenAd }}</dd>
            </div>
            <div
              v-if="teslimat.teslimTarihi"
              class="detay-meta-satir"
            >
              <dt>{{ t('teslimatlar.teslimTarihiEtiket') }}</dt>
              <dd>{{ formatDateTime(teslimat.teslimTarihi) }}</dd>
            </div>
          </dl>
          <div class="detay-kanit-aksiyonlar">
            <button
              type="button"
              class="detay-aksiyon detay-aksiyon--notr"
              data-test="teslimat-fis"
              @click="emit('fis', teslimat)"
            >
              <i
                class="pi pi-file-pdf"
                aria-hidden="true"
              />
              {{ t('teslimatlar.teslimatFisi') }}
            </button>
            <button
              type="button"
              class="detay-aksiyon detay-aksiyon--notr"
              data-test="teslimat-paylas"
              @click="emit('paylas', teslimat)"
            >
              <i
                class="pi pi-whatsapp"
                aria-hidden="true"
              />
              {{ t('teslimatlar.paylas') }}
            </button>
          </div>
        </div>
      </section>

      <section class="detay-bolum">
        <h3 class="detay-bolum-baslik">
          {{ t('teslimatlar.gecmis') }}
        </h3>
        <p
          v-if="gecmisYukleniyor"
          class="detay-gecmis-bos"
        >
          {{ t('common.loading') }}
        </p>
        <p
          v-else-if="!gecmis.length"
          class="detay-gecmis-bos"
          data-test="teslimat-gecmis-bos"
        >
          {{ t('teslimatlar.gecmisYok') }}
        </p>
        <ol
          v-else
          class="detay-gecmis"
          data-test="teslimat-gecmis"
        >
          <li
            v-for="kayit in gecmis"
            :key="kayit.id"
            class="detay-gecmis-satir"
          >
            <span class="detay-gecmis-nokta" />
            <span class="detay-gecmis-durum">
              {{ durumAdi(kayit.oncekiDurum) }} → {{ durumAdi(kayit.yeniDurum) }}
            </span>
            <span class="detay-gecmis-tarih">{{ formatDateTime(kayit.olusturmaTarihi) }}</span>
          </li>
        </ol>
      </section>
    </div>

    <template #footer>
      <div
        v-if="teslimat"
        class="detay-aksiyonlar"
        data-test="teslimat-detay-aksiyonlar"
      >
        <label class="detay-durum">
          <span class="detay-durum-etiket">{{ t('teslimatlar.boardDurum') }}</span>
          <AppSelect
            class="detay-durum-sec"
            compact
            :model-value="teslimat.durum"
            :options="durumSecenekleri"
            :aria-label="t('teslimatlar.boardDurum')"
            data-test="teslimat-durum"
            :disabled="islemde"
            @change="emit('durum-sec', $event)"
          />
        </label>

        <div class="detay-butonlar">
          <button
            v-if="teslimat.durum === 'BEKLEMEDE'"
            type="button"
            class="detay-aksiyon detay-aksiyon--yolda"
            data-test="teslimat-yolda"
            :disabled="islemde"
            @click="emit('yolda', teslimat)"
          >
            <i
              class="pi pi-truck"
              aria-hidden="true"
            />
            {{ t('teslimatlar.boardYoldaIsaretle') }}
          </button>
          <button
            v-if="teslimat.durum !== 'TESLIM_EDILDI'"
            type="button"
            class="detay-aksiyon detay-aksiyon--birincil"
            data-test="teslimat-imzala"
            :disabled="islemde"
            @click="emit('imzala', teslimat)"
          >
            <i
              class="pi pi-pencil"
              aria-hidden="true"
            />
            {{ t('teslimatlar.teslimEtImzala') }}
          </button>
          <button
            type="button"
            class="detay-aksiyon detay-aksiyon--notr"
            data-test="teslimat-foto"
            :disabled="islemde"
            @click="emit('foto', teslimat)"
          >
            <i
              class="pi pi-camera"
              aria-hidden="true"
            />
            {{ t('teslimatlar.foto') }}
          </button>
          <button
            v-if="teslimat.durum !== 'TESLIM_EDILDI'"
            type="button"
            class="detay-aksiyon detay-aksiyon--tehlike"
            data-test="teslimat-iptal"
            :disabled="islemde"
            @click="emit('iptal', teslimat)"
          >
            <i
              class="pi pi-ban"
              aria-hidden="true"
            />
            {{ t('teslimatlar.iptalEt') }}
          </button>
        </div>
      </div>
    </template>
  </Drawer>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatDateTime, formatTarih } from '../../utils/format.js'
import { telUrl, whatsappUrl } from '../../utils/sahaBaglantilar.js'
import { useMobilEkran } from '../../composables/useMobilEkran.js'
import AppSelect from '../form/AppSelect.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  teslimat: { type: Object, default: null },
  gecmis: { type: Array, default: () => [] },
  gecmisYukleniyor: { type: Boolean, default: false },
  islemde: { type: Boolean, default: false }
})

const emit = defineEmits(['update:visible', 'yolda', 'imzala', 'iptal', 'foto', 'fis', 'paylas', 'durum-sec'])
const { t } = useI18n()

  // Mobilde tam genişlik.
const mobil = useMobilEkran('(max-width: 600px)')
const drawerStil = computed(() => ({
  width: mobil.value ? '100vw' : '420px'
}))

const durumSecenekleri = computed(() => [
  { label: t('teslimatlar.durumBeklemede'), value: 'BEKLEMEDE' },
  { label: t('teslimatlar.durumYolda'), value: 'YOLDA' },
  { label: t('teslimatlar.durumTeslimEdildi'), value: 'TESLIM_EDILDI' },
  { label: t('teslimatlar.durumIptal'), value: 'IPTAL' }
])

const musteri = computed(() => props.teslimat?.musteriAdi || t('teslimatlar.musteri'))
const faturaNo = computed(() => {
  if (props.teslimat?.faturaNumarasi) return props.teslimat.faturaNumarasi
  if (props.teslimat?.faturaId != null) return t('teslimatlar.faturaNo', { id: props.teslimat.faturaId })
  if (props.teslimat?.siparisId != null) return `${t('teslimatlar.siparisEtiketi')} #${props.teslimat.siparisId}`
  return '—'
})
const soforAdi = computed(() => props.teslimat?.driverAd || t('teslimatlar.boardSoforYok'))
const tarihMetni = computed(() => (
  props.teslimat?.beklenenTeslimTarihi
    ? formatTarih(props.teslimat.beklenenTeslimTarihi)
    : t('teslimatlar.boardTarihYok')
))
const durumEtiketi = computed(() => durumAdi(props.teslimat?.durum))
const durumSeverity = computed(() => ({
  BEKLEMEDE: 'warn',
  YOLDA: 'info',
  TESLIM_EDILDI: 'success',
  IPTAL: 'danger'
}[props.teslimat?.durum] || 'secondary'))

const haritaUrl = computed(() => (
  `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(props.teslimat?.teslimatAdresi || '')}`
))
const telefonUrl = computed(() => telUrl(props.teslimat?.musteriTelefon))
const waUrl = computed(() => whatsappUrl(props.teslimat?.musteriTelefon))

function durumAdi(durum) {
  return durumSecenekleri.value.find((x) => x.value === durum)?.label || durum || '—'
}
</script>

<style scoped>
.detay-baslik {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.detay-eyebrow {
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-variant-numeric: tabular-nums;
}
.detay-musteri {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-18);
  font-weight: 700;
  letter-spacing: -0.01em;
  line-height: 1.25;
}
.detay-rozetler {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: 2px;
}
.detay-govde {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 2px 4px 24px;
}
.detay-bolum {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.detay-bolum-baslik {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-weight: 700;
  letter-spacing: 0.07em;
  text-transform: uppercase;
}
.detay-meta {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: 0;
}
.detay-meta-satir {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: var(--font-xs);
}
.detay-meta-satir dt {
  color: var(--text-muted);
}
.detay-meta-satir dd {
  margin: 0;
  color: var(--text-primary);
  text-align: right;
  word-break: break-word;
}
.detay-adres {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-12-5);
  line-height: 1.4;
}
.detay-adres i {
  margin-top: 2px;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.detay-baglantilar {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.detay-baglanti {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 9px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
  text-decoration: none;
}
.detay-baglanti:hover,
.detay-baglanti:focus-visible {
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.detay-not {
  margin: 0;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  line-height: 1.45;
}
.detay-kanit {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.detay-kanit-kutu {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.detay-kanit-etiket {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.detay-imza,
.detay-foto {
  width: 100%;
  max-height: 140px;
  object-fit: contain;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--surface-card, var(--bg-card));
}
.detay-kanit-aksiyonlar {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.detay-gecmis {
  display: flex;
  flex-direction: column;
  gap: 0;
  margin: 0;
  padding: 0;
  list-style: none;
}
.detay-gecmis-satir {
  position: relative;
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 2px 8px;
  padding: 6px 0 6px 14px;
  border-left: 1px solid var(--border);
  font-size: var(--font-xs);
}
.detay-gecmis-nokta {
  position: absolute;
  top: 11px;
  left: -4px;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--accent);
}
.detay-gecmis-durum {
  color: var(--text-secondary);
}
.detay-gecmis-tarih {
  margin-left: auto;
  color: var(--text-muted);
  font-size: var(--font-xs);
  font-variant-numeric: tabular-nums;
}
.detay-gecmis-bos {
  margin: 0;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.detay-aksiyonlar {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
}
.detay-durum {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-xs);
}
.detay-durum-etiket {
  color: var(--text-muted);
}
.detay-durum-sec {
  flex: 1;
  height: 32px;
  padding: 0 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font-size: var(--font-xs);
  font-family: inherit;
}
@layer app {
  .detay-durum-sec.p-select {
    flex: 1;
    font-size: var(--font-xs) !important;
  }
  .detay-durum-sec .p-select-label {
    padding: 0 var(--space-3) !important;
    font-size: var(--font-xs) !important;
  }
  .detay-durum-sec .p-select-dropdown {
    width: 28px !important;
    min-width: 28px !important;
  }
}
.detay-butonlar {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.detay-aksiyon {
  display: inline-flex;
  flex: 1 1 auto;
  align-items: center;
  justify-content: center;
  gap: 5px;
  min-height: 36px;
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
}
.detay-aksiyon:hover,
.detay-aksiyon:focus-visible {
  border-color: var(--accent-border);
  color: var(--accent-text);
}
.detay-aksiyon:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
.detay-aksiyon--birincil {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}
.detay-aksiyon--yolda {
  border-color: var(--info-border);
  background: var(--info-soft);
  color: var(--info-text);
}
.detay-aksiyon--tehlike {
  border-color: var(--danger-border);
  color: var(--danger-text);
}
@media (hover: none) and (pointer: coarse) {
  .detay-aksiyon,
  .detay-durum-sec {
    min-height: 44px;
  }
}
</style>
