<template>
  <PanelKart
    class="kokpit-akis"
    data-test="kokpit-akis"
    boyut="kompakt"
    :baslik="t('dashboard.sonIslemler')"
    :aria-label="t('dashboard.sonIslemler')"
    :heading-level="3"
  >
    <template #ust>
      <span
        v-if="canli"
        class="akis-canli"
        :title="t('dashboard.kokpitCanli')"
        aria-hidden="true"
      />
    </template>

    <div
      v-if="turler.length > 1"
      class="akis-filtreler no-print"
      role="group"
      :aria-label="t('dashboard.akisFiltreTumu')"
    >
      <Button
        type="button"
        variant="ghost"
        size="sm"
        class="akis-filtre h-auto focus-visible:ring-0"
        :class="{ 'akis-filtre--aktif': tur === 'TUMU' }"
        :aria-pressed="tur === 'TUMU'"
        data-test="akis-filtre-TUMU"
        @click="turSec('TUMU')"
      >
        {{ t('dashboard.akisFiltreTumu') }}
      </Button>
      <Button
        v-for="secenek in turler"
        :key="secenek"
        type="button"
        variant="ghost"
        size="sm"
        class="akis-filtre h-auto focus-visible:ring-0"
        :class="{ 'akis-filtre--aktif': tur === secenek }"
        :aria-pressed="tur === secenek"
        :data-test="`akis-filtre-${secenek}`"
        @click="turSec(secenek)"
      >
        {{ turEtiketi(secenek) }}
      </Button>
    </div>

    <template v-if="yukleniyor && olaylar.length === 0">
      <div
        class="akis-filtreler akis-filtreler--iskelet"
        aria-hidden="true"
      >
        <span
          v-for="n in 4"
          :key="`akis-filtre-iskelet-${n}`"
          class="akis-filtre-iskelet"
        />
      </div>
      <div
        class="akis-iskeletler"
        aria-hidden="true"
      >
        <span
          v-for="n in 4"
          :key="`akis-iskelet-${n}`"
          class="akis-iskelet"
        />
      </div>
    </template>

    <p
      v-else-if="hata"
      class="akis-hata"
      role="alert"
      data-test="kokpit-akis-hata"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      <span>{{ t('dashboard.akisHata') }}</span>
      <Button
        type="button"
        variant="outline"
        size="sm"
        class="akis-yenile no-print h-auto focus-visible:ring-0"
        @click="emit('yenile')"
      >
        {{ t('dashboard.yenidenDene') }}
      </Button>
    </p>

    <p
      v-else-if="gorunen.length === 0"
      class="akis-bos"
      data-test="kokpit-akis-bos"
    >
      <i
        class="pi pi-inbox"
        aria-hidden="true"
      />
      {{ t('dashboard.akisBos') }}
    </p>

    <div
      v-else
      class="akis-gruplar"
    >
      <div
        v-for="grup in gruplar"
        :key="grup.anahtar"
        class="akis-grup"
        :data-test="`akis-grup-${grup.anahtar}`"
      >
        <span
          class="akis-grup-baslik"
          role="heading"
          aria-level="3"
        >{{ grup.etiket }}</span>
        <ul class="akis-liste">
          <li
            v-for="{ olay, index } in grup.ogeler"
            :key="`${olay.tur || 'olay'}-${olay.tarih || index}-${index}`"
          >
            <button
              type="button"
              class="akis-satir"
              :data-test="`akis-oge-${index}`"
              @click="emit('sec', olay)"
            >
              <span
                class="akis-ikon"
                :style="ikonStili(olay)"
                aria-hidden="true"
              >
                <i :class="olay.ikon || 'pi pi-circle'" />
              </span>
              <span class="akis-metin">
                <strong class="akis-metin-baslik">{{ olay.baslik || olay.tur }}</strong>
                <small
                  v-if="olay.aciklama"
                  class="akis-metin-aciklama"
                >{{ olay.aciklama }}</small>
              </span>
              <span class="akis-sag">
                <span
                  v-if="olay.tutar !== null && olay.tutar !== undefined"
                  class="akis-tutar"
                >{{ formatPara(olay.tutar, paraBirimi) }}</span>
                <small class="akis-zaman">{{ zamanMetni(olay.tarih) }}</small>
              </span>
            </button>
          </li>
        </ul>
      </div>
    </div>

    <Button
      v-if="filtreli.length > varsayilanAdet"
      type="button"
      variant="outline"
      size="sm"
      class="akis-tumu no-print h-auto focus-visible:ring-0"
      :aria-expanded="genisletildi"
      data-test="akis-tumunu-gor"
      @click="genisletildi = !genisletildi"
    >
      <template v-if="genisletildi">
        {{ t('dashboard.akisDahaAz') }}
      </template>
      <template v-else>
        {{ t('dashboard.akisTumunuGor', { n: filtreli.length }) }}
      </template>
      <i
        class="pi"
        :class="genisletildi ? 'pi-angle-up' : 'pi-angle-down'"
        aria-hidden="true"
      />
    </Button>
  </PanelKart>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Button } from '@/components/ui/button'
import PanelKart from '../../PanelKart.vue'
import { formatDate, formatPara } from '../../../utils/format.js'
import { useMobilEkran } from '../../../composables/useMobilEkran.js'

const props = defineProps({
  olaylar: { type: Array, default: () => [] },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: [String, Boolean, null], default: null },
  paraBirimi: { type: String, default: 'TRY' },
  canli: { type: Boolean, default: false },
  /** İlk görünür kayıt sayısı (masaüstü). */
  baslangicAdet: { type: Number, default: 5 },
  /** "Tümünü gör" ile açılan üst sınır. */
  maksimumAdet: { type: Number, default: 20 }
})

const emit = defineEmits(['sec', 'yenile'])
const { t, te } = useI18n()

const mobil = useMobilEkran()
const tur = ref('TUMU')
const genisletildi = ref(false)

const TUR_SIRA = ['FATURA', 'TAHSILAT', 'ODEME', 'SIPARIS', 'STOK', 'ONAY']
const TUR_ANAHTAR = {
  FATURA: 'dashboard.akisTurFatura',
  TAHSILAT: 'dashboard.akisTurTahsilat',
  ODEME: 'dashboard.akisTurOdeme',
  SIPARIS: 'dashboard.akisTurSiparis',
  STOK: 'dashboard.akisTurStok',
  ONAY: 'dashboard.akisTurOnay'
}

const turEtiketi = (kod) => {
  const anahtar = TUR_ANAHTAR[kod]
  return anahtar && te(anahtar) ? t(anahtar) : kod
}

/** Yalnızca veride geçen türler, sabit sırayla (filtre çubuğu şişmesin). */
const turler = computed(() => {
  const mevcut = new Set(props.olaylar.map((olay) => olay.tur).filter(Boolean))
  return TUR_SIRA.filter((kod) => mevcut.has(kod))
})

const filtreli = computed(() => (
  tur.value === 'TUMU'
    ? props.olaylar
    : props.olaylar.filter((olay) => olay.tur === tur.value)
))

/** Mobilde ilk 5, masaüstünde `baslangicAdet` (varsayılan 5); "Tümünü gör" ile maksimuma çıkar. */
const varsayilanAdet = computed(() => {
  const taban = mobil.value ? 5 : props.baslangicAdet
  return Math.max(1, Math.min(taban, props.maksimumAdet))
})

const gorunen = computed(() => {
  const adet = genisletildi.value ? props.maksimumAdet : varsayilanAdet.value
  return filtreli.value.slice(0, Math.max(0, adet))
})

const turSec = (kod) => {
  tur.value = kod
  genisletildi.value = false
}

const GRUP_SIRASI = ['BUGUN', 'DUN', 'BU_HAFTA', 'DAHA_ESKI']
const GRUP_ETIKETI = {
  BUGUN: 'dashboard.gunBugun',
  DUN: 'dashboard.gunDun',
  BU_HAFTA: 'dashboard.gunBuHafta',
  DAHA_ESKI: 'dashboard.gunDahaEski'
}

/** Takvim günü farkına göre grup; geçersiz/eksik tarih "daha eski" sayılır. */
const gunGrubu = (tarih) => {
  if (!tarih) return 'DAHA_ESKI'
  const zaman = new Date(tarih).getTime()
  if (!Number.isFinite(zaman)) return 'DAHA_ESKI'
  const bugun = new Date()
  bugun.setHours(0, 0, 0, 0)
  const gun = new Date(zaman)
  gun.setHours(0, 0, 0, 0)
  const fark = Math.round((bugun.getTime() - gun.getTime()) / 86400000)
  // Geleceğe tarihlenmiş kayıtlar "daha eski" görünmemeli; göreli zaman
  // "az önce" derken eski grubuna düşmek çelişkiliydi.
  if (fark <= 0) return 'BUGUN'
  if (fark === 1) return 'DUN'
  if (fark >= 2 && fark <= 7) return 'BU_HAFTA'
  return 'DAHA_ESKI'
}

/** Görünen (filtre + "Tümünü gör" uygulanmış) olayları sabit sıralı gün gruplarına böler. */
const gruplar = computed(() => {
  const kova = new Map()
  gorunen.value.forEach((olay, index) => {
    const anahtar = gunGrubu(olay?.tarih)
    if (!kova.has(anahtar)) kova.set(anahtar, [])
    kova.get(anahtar).push({ olay, index })
  })
  return GRUP_SIRASI
    .filter((anahtar) => kova.has(anahtar))
    .map((anahtar) => ({
      anahtar,
      etiket: t(GRUP_ETIKETI[anahtar]),
      ogeler: kova.get(anahtar)
    }))
})

watch(() => props.olaylar, () => {
  // Yeni veri geldiğinde seçili tür artık yoksa "Tümü"ye dön.
  if (tur.value !== 'TUMU' && !turler.value.includes(tur.value)) tur.value = 'TUMU'
})

// Islem turune gore semantik ton: backend'in gonderdigi ham renk degeri
// (hex) dogrudan stile yazilmaz; token-only stil ve tema kontrasti korunur.
const TUR_TONU = {
  TAHSILAT: 'var(--success)',
  ODEME: 'var(--danger)',
  FATURA: 'var(--info)',
  SIPARIS: 'var(--accent)',
  STOK: 'var(--warning)',
  ONAY: 'var(--purple)'
}

const guvenliRenk = (olay) => {
  const ham = typeof olay?.renk === 'string' ? olay.renk.trim() : ''
  // Yalnizca tema token'i kabul edilir (or. 'var(--success)').
  if (/^var\(--[a-z0-9-]+\)$/i.test(ham)) return ham
  return TUR_TONU[olay?.tur] || 'var(--accent)'
}

const ikonStili = (olay) => {
  const renk = guvenliRenk(olay)
  return {
    background: `color-mix(in srgb, ${renk} 16%, transparent)`,
    color: renk
  }
}

/** Göreli zaman: az önce / N dk / N sa / N gün; eski kayıtlarda tarih. */
const zamanMetni = (tarih) => {
  if (!tarih) return ''
  const zaman = new Date(tarih).getTime()
  if (!Number.isFinite(zaman)) return ''
  const farkDk = Math.max(0, Math.round((Date.now() - zaman) / 60000))
  if (farkDk < 1) return t('dashboard.akisSimdi')
  if (farkDk < 60) return t('dashboard.akisDakikaOnce', { n: farkDk })
  const farkSa = Math.round(farkDk / 60)
  if (farkSa < 24) return t('dashboard.akisSaatOnce', { n: farkSa })
  const farkGun = Math.round(farkSa / 24)
  if (farkGun < 8) return t('dashboard.akisGunOnce', { n: farkGun })
  return formatDate(zaman)
}
</script>

<style scoped>
.kokpit-akis {
  min-width: 0;
}
/* PanelKart kompakt karti ici boslugu (10px) kokpitte bir kademe siki. */
.kokpit-akis.panel-kart {
  gap: var(--space-3);
}
.akis-canli {
  width: 7px;
  height: 7px;
  border-radius: var(--radius-pill);
  background: var(--success);
  box-shadow: 0 0 0 3px var(--success-soft);
}
.akis-filtreler {
  display: flex;
  gap: var(--space-5);
  min-width: 0;
  overflow-x: auto;
  padding-bottom: 0;
  border-bottom: 1px solid var(--line-hairline, var(--border));
  scrollbar-width: thin;
}
.akis-filtre {
  position: relative;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  min-height: var(--kokpit-hedef, calc(var(--space-8) + var(--space-3)));
  padding: 0 0 var(--space-3);
  border: 0;
  border-radius: 0;
  background: transparent;
  color: var(--text-muted);
  font-size: var(--font-md);
  font-weight: 500;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-out);
}
.akis-filtre:hover,
.akis-filtre:focus-visible {
  color: var(--text-primary);
}
.akis-filtre--aktif,
.akis-filtre--aktif:hover {
  color: var(--text-primary);
  font-weight: 600;
}
.akis-filtre--aktif::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 2px;
  border-radius: var(--radius-pill);
  background: var(--accent);
}
.akis-filtre:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.akis-gruplar {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.akis-grup + .akis-grup {
  margin-top: var(--space-1);
}
.akis-grup-baslik {
  display: block;
  padding: var(--space-2) 2px var(--space-1);
  font-size: var(--text-overline, var(--font-xs));
  font-weight: 600;
  letter-spacing: var(--tracking-overline, 0.06em);
  text-transform: uppercase;
  color: var(--text-muted);
}
.akis-liste {
  display: flex;
  flex-direction: column;
  margin: 0;
  padding: 0;
  list-style: none;
}
.akis-satir {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  width: 100%;
  min-height: 44px;
  padding: 5px 6px;
  border: none;
  border-bottom: 1px solid var(--line-hairline, var(--border));
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
  border-radius: 0;
  transition: background var(--dur-fast) var(--ease-out);
}
.akis-liste li:last-child .akis-satir {
  border-bottom: none;
}
.akis-satir:hover,
.akis-satir:focus-visible {
  background: var(--surface-row-hover, var(--bg-muted));
  border-radius: var(--radius-md);
}
.akis-satir:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.akis-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: var(--radius-md);
  font-size: var(--font-md);
}
.akis-metin {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
  flex: 1;
}
.akis-metin-baslik {
  font-size: var(--kokpit-metin, var(--font-xs));
  font-weight: 600;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.akis-metin-aciklama {
  font-size: var(--kokpit-metin-veri, var(--font-xs));
  color: var(--text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.akis-sag {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 1px;
  flex-shrink: 0;
}
.akis-tutar {
  font-size: var(--font-md);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  color: var(--text-primary);
}
.akis-zaman {
  font-size: var(--text-overline, var(--font-xs));
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.akis-bos,
.akis-hata {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 6px 2px;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.akis-hata {
  color: var(--danger-text);
}
.akis-yenile {
  margin-left: auto;
  padding: 2px 8px;
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-xs);
  cursor: pointer;
}
.akis-tumu {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  min-height: 36px;
  padding: var(--space-2) var(--space-3);
  border: 0;
  border-top: 1px solid var(--line-hairline, var(--border));
  border-radius: 0;
  background: transparent;
  box-shadow: none;
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: 500;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-out);
}
.akis-tumu:hover,
.akis-tumu:focus-visible {
  color: var(--accent-text);
}
.akis-tumu:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: -2px;
}
.akis-filtreler--iskelet {
  overflow: hidden;
}
.akis-filtre-iskelet {
  flex-shrink: 0;
  width: 56px;
  height: 24px;
  border-radius: var(--radius-pill);
  background: var(--bg-secondary);
  animation: akis-nabiz 1.4s ease-in-out infinite;
}
.akis-iskeletler {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.akis-iskelet {
  height: 48px;
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  animation: akis-nabiz 1.4s ease-in-out infinite;
}
@keyframes akis-nabiz {
  0%,
  100% {
    opacity: 0.55;
  }
  50% {
    opacity: 0.9;
  }
}
/* Geniş ekran (≥2300px): tek kolon akış satırı gereğinden fazla uzuyordu
   (2560'ta 1614px; tutar sağa savruluyordu). İki kolon + satır bazlı denge:
   `columns` flex kapsayıcıda çalışmadığı için `display: block` şart.
   `break-inside` gruba değil `li`'ye uygulanır; böylece tek gün grubu da
   iki kolona dengelenir. "Tümünü gör" butonu bu kabın dışında, tam genişlik kalır. */
@media (min-width: 2300px) {
  .akis-gruplar {
    display: block;
    columns: 2;
    column-gap: calc(var(--dashboard-bosluk) + 8px);
  }
  .akis-grup-baslik {
    break-after: avoid-column;
  }
  .akis-liste li {
    break-inside: avoid;
  }
}
@media (max-width: 640px) {
  .akis-satir {
    padding: 8px 4px;
    gap: var(--space-3);
  }
  .akis-ikon {
    width: 28px;
    height: 28px;
    font-size: var(--font-xs);
  }
  .akis-metin-aciklama {
    display: none;
  }
}
/* Dokunmatik isaretci: filtre cipleri ve akis satirlari 44 px hedefe cikar. */
@media (pointer: coarse) {
  .akis-filtre {
    min-height: 44px;
    padding-left: 12px;
    padding-right: 12px;
  }
  .akis-satir {
    min-height: 44px;
    padding-left: 6px;
    padding-right: 6px;
  }
  .akis-tumu,
  .akis-yenile {
    min-height: 44px;
    padding-left: var(--space-5);
    padding-right: var(--space-5);
  }
  .akis-filtre-iskelet {
    height: 44px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .akis-iskelet,
  .akis-filtre-iskelet {
    animation: none;
  }
  .akis-satir,
  .akis-filtre {
    transition: none;
  }
}
</style>
