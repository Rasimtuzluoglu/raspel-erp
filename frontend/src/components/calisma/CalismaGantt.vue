<template>
  <div
    class="cgr-kapsam"
    data-test="calisma-gantt"
  >
    <div
      class="cgr-kaydir"
      role="region"
      :aria-label="t('calisma.ganttAria')"
      tabindex="0"
    >
      <div class="cgr-sol">
        <div class="cgr-sol-ust">
          {{ t('calisma.ganttGorev') }}
        </div>
        <div
          class="cgr-sol-satirlar"
          :style="{ height: `${toplamYukseklik}px` }"
        >
          <button
            v-for="s in satirlar"
            :key="`l-${s.gorev.id}`"
            type="button"
            class="cgr-sol-satir"
            :style="{ height: `${ROW_H}px` }"
            :title="s.gorev.baslik"
            @click="emit('gorev-sec', s.gorev.id)"
          >
            {{ s.gorev.baslik }}
          </button>
        </div>
      </div>

      <div
        class="cgr-zaman"
        :style="{ width: `${zamanGenisligi}px` }"
      >
        <div class="cgr-aylar">
          <span
            v-for="(ay, i) in aylar"
            :key="`ay-${i}`"
            class="cgr-ay"
            :style="{ width: `${ay.adet * GUN_W}px` }"
          >{{ ay.etiket }}</span>
        </div>
        <div class="cgr-gunler">
          <span
            v-for="gun in gunListesi"
            :key="`g-${gun.iso}`"
            class="cgr-gun"
            :class="{
              'cgr-gun--hafta': gun.haftaBasi,
              'cgr-gun--bugun': gun.bugun,
              'cgr-gun--haftasonu': gun.haftasonu
            }"
            :style="{ width: `${GUN_W}px` }"
          >{{ gun.gun }}</span>
        </div>

        <div
          v-if="!satirlar.length"
          class="cgr-bos"
        >
          {{ t('calisma.ganttBos') }}
        </div>

        <div
          class="cgr-govde"
          :style="{ height: `${toplamYukseklik}px` }"
        >
          <div
            class="cgr-izgara"
            aria-hidden="true"
          >
            <span
              v-for="gun in gunListesi"
              :key="`iz-${gun.iso}`"
              class="cgr-izgara-gun"
              :class="{ 'cgr-izgara-gun--hafta': gun.haftaBasi }"
              :style="{ width: `${GUN_W}px` }"
            />
          </div>

          <div
            v-for="s in satirlar"
            :key="`r-${s.gorev.id}`"
            class="cgr-satir"
            :style="{ top: `${s.sira * ROW_H}px`, height: `${ROW_H}px` }"
          >
            <button
              type="button"
              class="cgr-cubuk"
              :class="{ 'cgr-cubuk--gecikti': s.gecikti, 'cgr-cubuk--tamam': s.gorev.durum === 'TAMAMLANDI' }"
              :style="{
                left: `${s.sol * GUN_W + 2}px`,
                width: `${Math.max(20, s.gun * GUN_W - 4)}px`
              }"
              :title="s.gorev.baslik"
              :aria-label="t('calisma.ganttBarAria', { baslik: s.gorev.baslik, yuzde: s.yuzde })"
              @click="emit('gorev-sec', s.gorev.id)"
            >
              <span
                class="cgr-dolgu"
                :style="{ width: `${s.yuzde}%` }"
              />
              <span class="cgr-cubuk-metin">{{ s.gorev.baslik }}</span>
            </button>
          </div>

          <svg
            v-if="baglantiYollari.length"
            class="cgr-bagimlilik"
            :width="zamanGenisligi"
            :height="toplamYukseklik"
            aria-hidden="true"
          >
            <template
              v-for="(b, i) in baglantiYollari"
              :key="`b-${i}`"
            >
              <path
                :d="b.d"
                class="cgr-yol"
              />
              <polygon
                :points="b.ok"
                class="cgr-ok"
              />
            </template>
          </svg>

          <div
            v-if="bugunSol != null"
            class="cgr-bugun"
            :style="{ left: `${bugunSol}px` }"
            aria-hidden="true"
          >
            <span class="cgr-bugun-etiket">{{ t('calisma.ganttBugun') }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import {
  ayristirIso,
  bugunIso,
  gunEkle,
  gunFarki,
  sayi
} from './calismaYardimci.js'

const props = defineProps({
  gorevler: { type: Array, default: () => [] },
  baslangic: { type: String, required: true },
  bitis: { type: String, required: true }
})
const emit = defineEmits(['gorev-sec'])
const { t, locale } = useI18n()

const GUN_W = 34
const ROW_H = 36
const BOS_YUKSEKLIK = 64

const dil = computed(() => (locale.value === 'en' ? 'en-GB' : 'tr-TR'))
const gecerliAralik = computed(() => {
  const a = ayristirIso(props.baslangic)
  const b = ayristirIso(props.bitis)
  return a && b && props.baslangic <= props.bitis
})

const toplamGun = computed(() => {
  if (!gecerliAralik.value) return 1
  return Math.max(1, gunFarki(props.baslangic, props.bitis) + 1)
})

const gunListesi = computed(() => {
  if (!gecerliAralik.value) return []
  const bugun = bugunIso()
  const liste = []
  for (let i = 0; i < toplamGun.value; i += 1) {
    const iso = gunEkle(props.baslangic, i)
    const d = ayristirIso(iso)
    const haftaGunu = d ? (d.getDay() + 6) % 7 : 0
    liste.push({
      iso,
      gun: d ? d.getDate() : '',
      ay: iso.slice(0, 7),
      haftaBasi: haftaGunu === 0,
      haftasonu: haftaGunu >= 5,
      bugun: iso === bugun
    })
  }
  return liste
})

const aylar = computed(() => {
  const sonuc = []
  for (const gun of gunListesi.value) {
    const d = ayristirIso(gun.iso)
    const etiket = d
      ? new Intl.DateTimeFormat(dil.value, { month: 'short', year: 'numeric' }).format(d)
      : gun.ay
    const son = sonuc[sonuc.length - 1]
    if (son && son.ay === gun.ay) son.adet += 1
    else sonuc.push({ ay: gun.ay, etiket, adet: 1 })
  }
  return sonuc
})

const tarihAl = (v) => String(v || '').slice(0, 10)

const satirlar = computed(() => {
  if (!gecerliAralik.value) return []
  const bugun = bugunIso()
  const liste = []
  for (const g of props.gorevler) {
    let bas = tarihAl(g.baslangicTarihi) || tarihAl(g.sonTeslimTarihi)
    let bit = tarihAl(g.sonTeslimTarihi) || tarihAl(g.baslangicTarihi)
    if (!bas && !bit) continue
    if (!bas) bas = bit
    if (!bit) bit = bas
    let offset = gunFarki(props.baslangic, bas)
    let offsetBitis = gunFarki(props.baslangic, bit)
    if (offsetBitis < 0 || offset > toplamGun.value - 1) continue
    if (offsetBitis < offset) offsetBitis = offset
    let sol = Math.max(0, offset)
    let sag = Math.min(toplamGun.value - 1, offsetBitis)
    if (sag < sol) sag = sol
    liste.push({
      gorev: g,
      sira: 0,
      sol,
      gun: sag - sol + 1,
      yuzde: Math.min(100, Math.max(0, sayi(g.ilerlemeYuzde))),
      gecikti:
        g.gecikti === true ||
        (bit < bugun && g.durum !== 'TAMAMLANDI' && g.durum !== 'IPTAL')
    })
  }
  liste.sort((a, b) => a.sol - b.sol || String(a.gorev.baslik || '').localeCompare(String(b.gorev.baslik || '')))
  liste.forEach((satir, index) => {
    satir.sira = index
  })
  return liste
})

const toplamYukseklik = computed(() => Math.max(BOS_YUKSEKLIK, satirlar.value.length * ROW_H))
const zamanGenisligi = computed(() => Math.max(1, gunListesi.value.length) * GUN_W)

const bagimlilikIdleri = (gorev) => {
  const kaynak = gorev?.bagimliliklar || gorev?.bagimliGorevIdleri || gorev?.oncekiGorevIdleri || []
  if (!Array.isArray(kaynak)) return []
  return kaynak
    .map((b) => (b && typeof b === 'object' ? b.gorevId ?? b.id : b))
    .filter((id) => id != null)
}

const baglantiYollari = computed(() => {
  const satirMap = new Map(satirlar.value.map((s) => [String(s.gorev.id), s]))
  const yollar = []
  for (const hedef of satirlar.value) {
    for (const id of bagimlilikIdleri(hedef.gorev)) {
      const kaynak = satirMap.get(String(id))
      if (!kaynak || kaynak.sira === hedef.sira) continue
      const x1 = (kaynak.sol + kaynak.gun) * GUN_W
      const y1 = kaynak.sira * ROW_H + ROW_H / 2
      const x2 = hedef.sol * GUN_W
      const y2 = hedef.sira * ROW_H + ROW_H / 2
      const araX = x2 > x1 + 12 ? x1 + 10 : Math.max(4, x2 - 12)
      const d = `M ${x1} ${y1} H ${araX} V ${y2} H ${x2 - 2}`
      const ok = `${x2},${y2} ${x2 - 7},${y2 - 4} ${x2 - 7},${y2 + 4}`
      yollar.push({ d, ok })
    }
  }
  return yollar
})

const bugunSol = computed(() => {
  if (!gecerliAralik.value) return null
  const offset = gunFarki(props.baslangic, bugunIso())
  if (offset < 0 || offset >= toplamGun.value) return null
  return offset * GUN_W + GUN_W / 2
})

</script>

<style scoped>
.cgr-kapsam {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.cgr-kaydir {
  display: flex;
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-secondary);
}

.cgr-sol {
  position: sticky;
  left: 0;
  z-index: 2;
  width: 200px;
  min-width: 200px;
  background: var(--bg-card);
  border-right: 1px solid var(--border-strong);
}

.cgr-sol-ust {
  display: flex;
  align-items: center;
  height: 46px;
  padding: 0 var(--space-5);
  border-bottom: 1px solid var(--border);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}

.cgr-sol-satirlar {
  display: flex;
  flex-direction: column;
}

.cgr-sol-satir {
  display: block;
  width: 100%;
  padding: 0 var(--space-5);
  background: none;
  border: none;
  border-bottom: 1px solid var(--border);
  color: var(--text-primary);
  font-size: var(--font-sm);
  text-align: left;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: pointer;
}

.cgr-sol-satir:hover,
.cgr-sol-satir:focus-visible {
  background: var(--surface-row-hover);
  outline: none;
}

.cgr-zaman {
  position: relative;
  flex-shrink: 0;
}

.cgr-aylar,
.cgr-gunler {
  display: flex;
  height: 22px;
  border-bottom: 1px solid var(--border);
}

.cgr-gunler {
  height: 24px;
}

.cgr-ay {
  flex-shrink: 0;
  padding: var(--space-1) var(--space-4);
  border-right: 1px solid var(--border);
  color: var(--text-secondary);
  font-size: var(--font-2xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cgr-gun {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-right: 1px solid var(--border);
  color: var(--text-muted);
  font-size: var(--font-2xs);
}

.cgr-gun--hafta {
  border-left: 1px solid var(--border-strong);
}

.cgr-gun--haftasonu {
  background: var(--bg-muted);
}

.cgr-gun--bugun {
  background: var(--accent-soft);
  color: var(--accent-text);
  font-weight: var(--weight-bold);
}

.cgr-bos {
  margin: 0;
  padding: var(--space-7) var(--space-5);
  color: var(--text-muted);
  font-size: var(--font-sm);
}

.cgr-govde {
  position: relative;
  min-width: 100%;
}

.cgr-izgara {
  position: absolute;
  inset: 0;
  display: flex;
  pointer-events: none;
}

.cgr-izgara-gun {
  flex-shrink: 0;
  height: 100%;
  border-right: 1px solid var(--border);
}

.cgr-izgara-gun--hafta {
  border-left: 1px solid var(--border-strong);
}

.cgr-satir {
  position: absolute;
  left: 0;
  right: 0;
  border-bottom: 1px solid var(--border);
}

.cgr-cubuk {
  position: absolute;
  top: 7px;
  height: 22px;
  display: flex;
  align-items: center;
  padding: 0 var(--space-3);
  background: var(--info-soft);
  border: 1px solid var(--info-border);
  border-radius: var(--radius-sm);
  color: var(--text-primary);
  font-size: var(--font-2xs);
  overflow: hidden;
  cursor: pointer;
}

.cgr-cubuk:hover,
.cgr-cubuk:focus-visible {
  border-color: var(--accent-border);
  outline: none;
}

.cgr-cubuk--gecikti {
  background: var(--danger-soft);
  border-color: var(--danger-border);
}

.cgr-cubuk--tamam {
  background: var(--success-soft);
  border-color: var(--success-border);
}

.cgr-dolgu {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  background: var(--accent-soft-strong);
  pointer-events: none;
}

.cgr-cubuk-metin {
  position: relative;
  z-index: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cgr-bagimlilik {
  position: absolute;
  left: 0;
  top: 0;
  pointer-events: none;
  overflow: visible;
}

.cgr-yol {
  fill: none;
  stroke: var(--text-muted);
  stroke-width: 1.5;
}

.cgr-ok {
  fill: var(--text-muted);
}

.cgr-bugun {
  position: absolute;
  top: 0;
  bottom: 0;
  width: 1px;
  background: var(--accent);
  pointer-events: none;
}

.cgr-bugun-etiket {
  position: absolute;
  top: 2px;
  left: var(--space-2);
  padding: 1px var(--space-2);
  background: var(--accent);
  color: var(--accent-contrast);
  border-radius: var(--radius-xs);
  font-size: var(--font-2xs);
  white-space: nowrap;
}
</style>
