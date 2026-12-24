<template>
  <div
    class="ct-kapsam"
    data-test="calisma-takvim"
  >
    <div class="ct-arac">
      <div class="ct-ay-nav">
        <Button
          type="button"
          icon="pi pi-chevron-left"
          text
          size="small"
          :aria-label="t('calisma.takvimOncekiAy')"
          :title="t('calisma.takvimOncekiAy')"
          data-test="ct-onceki-ay"
          @click="emit('ay-degistir', ayKaydir(props.ay, -1))"
        />
        <h3
          class="ct-ay-baslik"
          aria-live="polite"
        >
          {{ ayBasligi }}
        </h3>
        <Button
          type="button"
          icon="pi pi-chevron-right"
          text
          size="small"
          :aria-label="t('calisma.takvimSonrakiAy')"
          :title="t('calisma.takvimSonrakiAy')"
          data-test="ct-sonraki-ay"
          @click="emit('ay-degistir', ayKaydir(props.ay, 1))"
        />
      </div>
      <div class="ct-arac-sag">
        <Button
          type="button"
          :label="t('calisma.takvimBugun')"
          icon="pi pi-calendar"
          size="small"
          outlined
          data-test="ct-bugun"
          @click="buguneGit"
        />
        <Button
          type="button"
          :label="t('calisma.gorevOlustur')"
          icon="pi pi-plus"
          size="small"
          data-test="ct-gorev-olustur"
          @click="emit('gorev-olustur', seciliGun || bugunIso())"
        />
      </div>
    </div>

    <div
      class="ct-takvim"
      role="region"
      :aria-label="t('calisma.takvimAria')"
      tabindex="0"
    >
      <div class="ct-grid">
        <div
          v-for="gunAdi in gunAdlari"
          :key="gunAdi"
          class="ct-gun-adi"
          role="columnheader"
        >
          {{ gunAdi }}
        </div>
        <div
          v-for="hucre in gunler"
          :key="hucre.iso"
          class="ct-hucre"
          :class="{
            'ct-hucre--disi': hucre.ayDisi,
            'ct-hucre--bugun': hucre.bugun,
            'ct-hucre--secili': hucre.iso === seciliGun
          }"
          :data-test="`ct-gun-${hucre.iso}`"
        >
          <button
            type="button"
            class="ct-gun-no"
            :aria-label="t('calisma.takvimGunSec', { tarih: tarih(hucre.iso) })"
            :aria-pressed="hucre.iso === seciliGun ? 'true' : 'false'"
            @click="emit('gun-sec', hucre.iso)"
          >
            {{ hucre.gun }}
          </button>
          <div class="ct-cipler">
            <button
              v-for="g in hucre.gorevler.slice(0, 3)"
              :key="g.id"
              type="button"
              class="ct-cip"
              :class="cipSinifi(g)"
              :title="g.baslik"
              :aria-label="t('calisma.goreviAcBaslik', { baslik: g.baslik })"
              @click.stop="emit('gorev-sec', g.id)"
            >
              {{ g.baslik }}
            </button>
            <button
              v-if="hucre.gorevler.length > 3"
              type="button"
              class="ct-cip-daha"
              :aria-label="t('calisma.takvimDahaFazla', { n: hucre.gorevler.length - 3 })"
              @click.stop="emit('gun-sec', hucre.iso)"
            >
              +{{ hucre.gorevler.length - 3 }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <section
      class="ct-secili"
      data-test="ct-secili-gun"
    >
      <header class="ct-secili-ust">
        <h4 class="ct-secili-baslik">
          {{ seciliGun ? tarih(seciliGun) : t('calisma.takvimGunSecBaslik') }}
        </h4>
        <span
          v-if="seciliGun"
          class="ct-secili-sayi"
        >{{ t('calisma.kanbanToplam', { n: seciliGunGorevleri.length }) }}</span>
      </header>
      <p
        v-if="!seciliGunGorevleri.length"
        class="ct-bos"
      >
        {{ t('calisma.takvimGunBos') }}
      </p>
      <ul
        v-else
        class="ct-secili-liste"
      >
        <li
          v-for="g in seciliGunGorevleri"
          :key="g.id"
        >
          <button
            type="button"
            class="ct-secili-oge"
            @click="emit('gorev-sec', g.id)"
          >
            <span
              class="cg-etiket"
              :class="oncelikSinifi(g.oncelik)"
            >{{ oncelikEtiketi(t, g.oncelik) }}</span>
            <span class="ct-secili-ad">{{ g.baslik }}</span>
            <span
              class="cg-etiket"
              :class="durumSinifi(g.durum)"
            >{{ durumEtiketi(t, g.durum) }}</span>
            <span
              v-if="g.sorumluAd"
              class="ct-secili-sorumlu"
            >{{ g.sorumluAd }}</span>
          </button>
        </li>
      </ul>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import { formatDate } from '../../utils/format.js'
import {
  ayristirIso,
  ayKaydir,
  bugunIso,
  durumEtiketi,
  isoGun,
  oncelikEtiketi,
  oncelikSinifi,
  durumSinifi
} from './calismaYardimci.js'

const props = defineProps({
  ay: { type: String, required: true },
  gorevler: { type: Array, default: () => [] },
  seciliGun: { type: String, default: null }
})
const emit = defineEmits(['ay-degistir', 'gun-sec', 'gorev-sec', 'gorev-olustur'])
const { t, locale } = useI18n()

const dil = computed(() => (locale.value === 'en' ? 'en-GB' : 'tr-TR'))
const tarih = (v) => formatDate(v, '')

const ayDate = computed(() => ayristirIso(`${props.ay}-01`) || new Date())
const ayBasligi = computed(() =>
  new Intl.DateTimeFormat(dil.value, { month: 'long', year: 'numeric' }).format(ayDate.value)
)

const gunAdlari = computed(() => {
  const adlar = []
  const bas = new Date(2024, 0, 1)
  for (let i = 0; i < 7; i += 1) {
    const d = new Date(bas)
    d.setDate(bas.getDate() + i)
    adlar.push(new Intl.DateTimeFormat(dil.value, { weekday: 'short' }).format(d))
  }
  return adlar
})

const gorevTarihi = (g) => String(g.sonTeslimTarihi || g.baslangicTarihi || '').slice(0, 10)

const gorevHaritasi = computed(() => {
  const map = {}
  for (const g of props.gorevler) {
    const tarihKey = gorevTarihi(g)
    if (!tarihKey) continue
    if (!map[tarihKey]) map[tarihKey] = []
    map[tarihKey].push(g)
  }
  return map
})

const gunler = computed(() => {
  const yil = ayDate.value.getFullYear()
  const ayNo = ayDate.value.getMonth()
  const ilk = new Date(yil, ayNo, 1)
  const haftaGunu = (ilk.getDay() + 6) % 7
  ilk.setDate(ilk.getDate() - haftaGunu)
  const bugun = bugunIso()
  const hucreler = []
  for (let i = 0; i < 42; i += 1) {
    const d = new Date(ilk)
    d.setDate(ilk.getDate() + i)
    const iso = isoGun(d)
    hucreler.push({
      iso,
      gun: d.getDate(),
      ayDisi: d.getMonth() !== ayNo || d.getFullYear() !== yil,
      bugun: iso === bugun,
      gorevler: gorevHaritasi.value[iso] || []
    })
  }
  return hucreler
})

const seciliGunGorevleri = computed(() => {
  if (!props.seciliGun) return []
  return gorevHaritasi.value[props.seciliGun] || []
})

const buguneGit = () => {
  emit('ay-degistir', bugunIso().slice(0, 7))
  emit('gun-sec', bugunIso())
}

const cipSinifi = (g) => ({
  'ct-cip--acil': g.oncelik === 'ACIL',
  'ct-cip--yuksek': g.oncelik === 'YUKSEK',
  'ct-cip--gecikti': g.gecikti === true,
  'ct-cip--tamam': g.durum === 'TAMAMLANDI',
  'ct-cip--iptal': g.durum === 'IPTAL'
})
</script>

<style scoped>
.ct-kapsam {
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.ct-arac {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-5);
}

.ct-ay-nav {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.ct-ay-baslik {
  margin: 0;
  min-width: 160px;
  color: var(--text-primary);
  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
  text-align: center;
  text-transform: capitalize;
}

.ct-arac-sag {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
}

.ct-takvim {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}

.ct-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(96px, 1fr));
  min-width: 672px;
}

.ct-gun-adi {
  padding: var(--space-4) var(--space-3);
  border-bottom: 1px solid var(--border);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  text-align: center;
}

.ct-hucre {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-height: 96px;
  padding: var(--space-3);
  border-right: 1px solid var(--border);
  border-bottom: 1px solid var(--border);
}

.ct-hucre--disi {
  background: var(--bg-muted);
  opacity: 0.65;
}

.ct-hucre--bugun {
  box-shadow: inset 0 0 0 1px var(--accent-border);
}

.ct-hucre--secili {
  background: var(--accent-soft);
}

.ct-gun-no {
  align-self: flex-start;
  min-width: 28px;
  min-height: 28px;
  padding: 0 var(--space-2);
  background: none;
  border: 1px solid transparent;
  border-radius: var(--radius-sm);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  cursor: pointer;
}

.ct-hucre--bugun .ct-gun-no {
  background: var(--accent);
  color: var(--accent-contrast);
}

.ct-gun-no:hover,
.ct-gun-no:focus-visible {
  border-color: var(--accent-border);
  outline: none;
}

.ct-cipler {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}

.ct-cip {
  width: 100%;
  padding: var(--space-1) var(--space-3);
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-left: 3px solid var(--info);
  border-radius: var(--radius-xs);
  color: var(--text-primary);
  font-size: var(--font-2xs);
  text-align: left;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: pointer;
}

.ct-cip:hover,
.ct-cip:focus-visible {
  border-color: var(--accent-border);
  outline: none;
}

.ct-cip--yuksek {
  border-left-color: var(--warning);
}

.ct-cip--acil,
.ct-cip--gecikti {
  border-left-color: var(--danger);
}

.ct-cip--acil {
  background: var(--danger-soft);
}

.ct-cip--tamam {
  border-left-color: var(--success);
  color: var(--text-muted);
  text-decoration: line-through;
}

.ct-cip--iptal {
  border-left-color: var(--text-muted);
  color: var(--text-muted);
}

.ct-cip-daha {
  align-self: flex-start;
  padding: 0 var(--space-2);
  background: none;
  border: none;
  color: var(--accent-text);
  font-size: var(--font-2xs);
  cursor: pointer;
}

.ct-secili {
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}

.ct-secili-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.ct-secili-baslik {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
}

.ct-secili-sayi,
.ct-bos {
  color: var(--text-muted);
  font-size: var(--font-sm);
}

.ct-bos {
  margin: 0;
}

.ct-secili-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin: 0;
  padding: 0;
  list-style: none;
}

.ct-secili-oge {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-4);
  width: 100%;
  min-height: var(--dokunma-hedef);
  padding: var(--space-3) var(--space-4);
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  color: var(--text-primary);
  font-size: var(--font-md);
  text-align: left;
  cursor: pointer;
}

.ct-secili-oge:hover,
.ct-secili-oge:focus-visible {
  border-color: var(--accent-border);
  outline: none;
}

.ct-secili-ad {
  flex: 1;
  min-width: 140px;
  overflow-wrap: anywhere;
}

.ct-secili-sorumlu {
  color: var(--text-muted);
  font-size: var(--font-sm);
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

.cg-durum--yapilacak {
  background: var(--bg-muted);
}

.cg-durum--devam {
  background: var(--info-soft);
  border-color: var(--info-border);
  color: var(--info-text);
}

.cg-durum--beklemede {
  background: var(--warning-soft);
  border-color: var(--warning-border);
  color: var(--warning-text);
}

.cg-durum--onay {
  background: var(--purple-soft);
  border-color: var(--purple-border);
  color: var(--purple-on-soft);
}

.cg-durum--tamam {
  background: var(--success-soft);
  border-color: var(--success-border);
  color: var(--success-text);
}

.cg-durum--iptal {
  background: var(--bg-muted);
  color: var(--text-muted);
}
</style>
