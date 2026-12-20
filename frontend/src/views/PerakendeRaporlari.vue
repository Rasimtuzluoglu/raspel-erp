<template>
  <div class="perakende-rapor">
    <PageHeader
      :title="t('perakendeRapor.title')"
      :subtitle="t('perakendeRapor.aciklama')"
      icon="pi pi-shop"
    >
      <template #actions>
        <Button
          icon="pi pi-refresh"
          :aria-label="t('common.refresh')"
          class="p-button-text p-button-sm"
          :loading="yukleniyor"
          @click="yukle"
        />
        <Button
          :label="t('perakendeRapor.yazdir')"
          icon="pi pi-print"
          class="p-button-outlined p-button-sm"
          @click="yazdir"
        />
      </template>
    </PageHeader>

    <div class="pr-filtre">
      <label
        class="pr-alan"
        for="pr-baslangic"
      >
        <span>{{ t('perakendeRapor.baslangic') }}</span>
        <input
          id="pr-baslangic"
          v-model="baslangic"
          type="date"
          class="pr-tarih"
        >
      </label>
      <label
        class="pr-alan"
        for="pr-bitis"
      >
        <span>{{ t('perakendeRapor.bitis') }}</span>
        <input
          id="pr-bitis"
          v-model="bitis"
          type="date"
          class="pr-tarih"
        >
      </label>
      <Button
        :label="t('perakendeRapor.uygula')"
        icon="pi pi-filter"
        :loading="yukleniyor"
        data-test="pr-uygula"
        @click="yukle"
      />
    </div>

    <div
      class="pr-sekmeler"
      role="tablist"
      :aria-label="t('perakendeRapor.sekmeler')"
    >
      <button
        v-for="s in sekmeler"
        :key="s.key"
        type="button"
        role="tab"
        class="pr-sekme"
        :class="{ aktif: aktifSekme === s.key }"
        :aria-selected="aktifSekme === s.key"
        @click="sekmeSec(s.key)"
      >
        <i :class="s.ikon" /> {{ s.etiket }}
      </button>
    </div>

    <div
      v-if="hata"
      class="pr-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      /> {{ hata }}
    </div>

    <div
      v-else-if="yukleniyor && !veriVar"
      class="pr-bos"
      role="status"
    >
      {{ t('common.loading') }}
    </div>

    <!-- Z raporu -->
    <section
      v-else-if="aktifSekme === 'z' && z"
      class="pr-panel"
      role="tabpanel"
    >
      <div class="pr-kartlar">
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.toplamSatis') }}</span>
          <strong>{{ formatCurrency(z.toplamSatis) }}</strong>
          <small>{{ t('perakendeRapor.satisAdedi', { n: z.satisAdedi || 0 }) }}</small>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.nakit') }}</span>
          <strong>{{ formatCurrency(z.nakit) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.kart') }}</span>
          <strong>{{ formatCurrency(z.kart) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.veresiye') }}</span>
          <strong>{{ formatCurrency(z.veresiye) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.iade') }}</span>
          <strong class="negatif">{{ formatCurrency(z.iade) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.iptal') }}</span>
          <strong class="negatif">{{ formatCurrency(z.iptal) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.nakitFarki') }}</span>
          <strong :class="Number(z.nakitFark) < 0 ? 'negatif' : 'pozitif'">{{ formatCurrency(z.nakitFark) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.vardiyaSayisi') }}</span>
          <strong>{{ z.vardiyaSayisi || 0 }} / {{ z.acikVardiyaSayisi || 0 }}</strong>
          <small>{{ t('perakendeRapor.acikVardiya') }}</small>
        </div>
      </div>

      <div class="pr-tablo-kapsam">
        <table class="pr-tablo">
          <thead>
            <tr>
              <th>{{ t('perakendeRapor.kasa') }}</th>
              <th>{{ t('perakendeRapor.sube') }}</th>
              <th>{{ t('perakendeRapor.kasiyer') }}</th>
              <th>{{ t('perakendeRapor.acilis') }}</th>
              <th>{{ t('perakendeRapor.kapanis') }}</th>
              <th class="sayi">
                {{ t('perakendeRapor.satis') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.nakit') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.fark') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="v in z.vardiyalar || []"
              :key="v.vardiyaId"
            >
              <td>{{ v.kasaAd || '-' }}</td>
              <td>{{ v.subeAd || '-' }}</td>
              <td>{{ v.kasiyerAd || '-' }}</td>
              <td>{{ formatTarihSaat(v.acilisZamani) }}</td>
              <td>{{ v.kapanisZamani ? formatTarihSaat(v.kapanisZamani) : t('perakendeRapor.acikVardiya') }}</td>
              <td class="sayi">
                {{ formatCurrency(v.satisToplam) }}
              </td>
              <td class="sayi">
                {{ formatCurrency(v.nakit) }}
              </td>
              <td
                class="sayi"
                :class="Number(v.fark) < 0 ? 'negatif' : 'pozitif'"
              >
                {{ formatCurrency(v.fark) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- Şube performansı -->
    <section
      v-else-if="aktifSekme === 'sube' && subeler"
      class="pr-panel"
      role="tabpanel"
    >
      <div class="pr-tablo-kapsam">
        <table class="pr-tablo">
          <thead>
            <tr>
              <th>{{ t('perakendeRapor.sube') }}</th>
              <th class="sayi">
                {{ t('perakendeRapor.satisAdediBaslik') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.ciro') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.ortalamaSepet') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.maliyet') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.brutKar') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.marj') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.iade') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.iptalAdedi') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="s in subeler"
              :key="s.subeId ?? 'genel'"
            >
              <td>{{ s.subeAd || t('perakendeRapor.subeAtanmamis') }}</td>
              <td class="sayi">
                {{ s.satisAdedi }}
              </td>
              <td class="sayi">
                {{ formatCurrency(s.ciro) }}
              </td>
              <td class="sayi">
                {{ formatCurrency(s.ortalamaSepet) }}
              </td>
              <td class="sayi">
                {{ formatCurrency(s.maliyet) }}
              </td>
              <td
                class="sayi"
                :class="Number(s.brutKar) < 0 ? 'negatif' : 'pozitif'"
              >
                {{ formatCurrency(s.brutKar) }}
              </td>
              <td class="sayi">
                %{{ formatSayi(s.marjYuzde) }}
              </td>
              <td class="sayi">
                {{ formatCurrency(s.iadeTutari) }}
              </td>
              <td class="sayi">
                {{ s.iptalAdedi }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- Stok devir hızı -->
    <section
      v-else-if="aktifSekme === 'stok' && stoklar"
      class="pr-panel"
      role="tabpanel"
    >
      <div class="pr-tablo-kapsam">
        <table class="pr-tablo">
          <thead>
            <tr>
              <th>{{ t('perakendeRapor.urun') }}</th>
              <th class="sayi">
                {{ t('perakendeRapor.mevcut') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.donemCikis') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.gunlukTuketim') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.devirGun') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.hasarMiktar') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.hasarOrani') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="s in stoklar"
              :key="s.stokId"
            >
              <td>
                <strong>{{ s.ad }}</strong>
                <small class="pr-kod">{{ s.stokKodu }}</small>
              </td>
              <td class="sayi">
                {{ formatMiktar(s.mevcut) }} {{ s.birim }}
              </td>
              <td class="sayi">
                {{ formatMiktar(s.donemCikis) }}
              </td>
              <td class="sayi">
                {{ formatMiktar(s.gunlukTuketim) }}
              </td>
              <td class="sayi">
                {{ s.devirGun != null ? formatSayi(s.devirGun) : '—' }}
              </td>
              <td class="sayi">
                {{ formatMiktar(s.hasarMiktar) }}
              </td>
              <td
                class="sayi"
                :class="Number(s.hasarOrani) > 5 ? 'negatif' : ''"
              >
                %{{ formatSayi(s.hasarOrani) }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- Kampanya & sadakat -->
    <section
      v-else-if="aktifSekme === 'kampanya' && kampanya"
      class="pr-panel"
      role="tabpanel"
    >
      <div class="pr-kartlar">
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.toplamCiro') }}</span>
          <strong>{{ formatCurrency(kampanya.toplamCiro) }}</strong>
          <small>{{ t('perakendeRapor.faturaSayisi', { n: kampanya.faturaSayisi || 0 }) }}</small>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.kampanyaIndirimi') }}</span>
          <strong class="negatif">{{ formatCurrency(kampanya.kampanyaIndirimi) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.hediyeCeki') }}</span>
          <strong class="negatif">{{ formatCurrency(kampanya.hediyeCekiTutari) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.kullanilanPuan') }}</span>
          <strong class="negatif">{{ formatCurrency(kampanya.sadakatKullanilanPuan) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.kazanilanPuan') }}</span>
          <strong>{{ formatCurrency(kampanya.sadakatKazanilanPuan) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.degisimKredisi') }}</span>
          <strong class="negatif">{{ formatCurrency(kampanya.degisimKredisiTutari) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.etkilenenFatura') }}</span>
          <strong>{{ kampanya.etkilenenFaturaSayisi || 0 }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.indirimOrani') }}</span>
          <strong>%{{ formatSayi(kampanya.indirimOrani) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.kampanyaEtkiliCiro') }}</span>
          <strong>{{ formatCurrency(kampanya.kampanyaEtkiliCiro) }}</strong>
        </div>
        <div class="pr-kart">
          <span>{{ t('perakendeRapor.netEtki') }}</span>
          <strong :class="Number(kampanya.netEtki) < 0 ? 'negatif' : 'pozitif'">{{ formatCurrency(kampanya.netEtki) }}</strong>
        </div>
      </div>
    </section>

    <!-- Kasiyer performansı -->
    <section
      v-else-if="aktifSekme === 'kasiyer' && kasiyerler"
      class="pr-panel"
      role="tabpanel"
    >
      <div class="pr-tablo-kapsam">
        <table class="pr-tablo">
          <thead>
            <tr>
              <th>{{ t('perakendeRapor.kasiyer') }}</th>
              <th class="sayi">
                {{ t('perakendeRapor.vardiya') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.satisAdediBaslik') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.satis') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.ortalamaSepet') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.fark') }}
              </th>
              <th class="sayi">
                {{ t('perakendeRapor.iptalAdedi') }}
              </th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="(k, idx) in kasiyerler"
              :key="k.kullaniciId ?? idx"
            >
              <td>{{ k.kullaniciAd || t('perakendeRapor.kullaniciAtanmamis') }}</td>
              <td class="sayi">
                {{ k.vardiyaSayisi }}
              </td>
              <td class="sayi">
                {{ k.satisAdedi }}
              </td>
              <td class="sayi">
                {{ formatCurrency(k.satisToplam) }}
              </td>
              <td class="sayi">
                {{ formatCurrency(k.ortalamaSepet) }}
              </td>
              <td
                class="sayi"
                :class="Number(k.nakitFark) < 0 ? 'negatif' : 'pozitif'"
              >
                {{ formatCurrency(k.nakitFark) }}
              </td>
              <td class="sayi">
                {{ k.iptalAdedi }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <div
      v-else
      class="pr-bos"
    >
      <i
        class="pi pi-chart-bar"
        aria-hidden="true"
      /> {{ t('perakendeRapor.veriYok') }}
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import PageHeader from '../components/PageHeader.vue'
import { perakendeRaporAPI } from '../api/index.js'
import { formatCurrency, formatTarihSaat, getLocalDateString } from '../utils/format.js'

const { t } = useI18n()

const bugun = new Date()
const ayBasi = new Date(bugun.getFullYear(), bugun.getMonth(), 1)
const baslangic = ref(getLocalDateString(ayBasi))
const bitis = ref(getLocalDateString(bugun))
const aktifSekme = ref('z')

const z = ref(null)
const subeler = ref(null)
const stoklar = ref(null)
const kampanya = ref(null)
const kasiyerler = ref(null)
const yukleniyor = ref(false)
const hata = ref('')

const sekmeler = computed(() => [
  { key: 'z', etiket: t('perakendeRapor.zRaporu'), ikon: 'pi pi-wallet' },
  { key: 'sube', etiket: t('perakendeRapor.subePerformansi'), ikon: 'pi pi-building' },
  { key: 'stok', etiket: t('perakendeRapor.stokDevir'), ikon: 'pi pi-box' },
  { key: 'kampanya', etiket: t('perakendeRapor.kampanyaSadakat'), ikon: 'pi pi-percentage' },
  { key: 'kasiyer', etiket: t('perakendeRapor.kasiyerPerformansi'), ikon: 'pi pi-user' }
])

const veriVar = computed(() => {
  if (aktifSekme.value === 'z') return !!z.value
  if (aktifSekme.value === 'sube') return subeler.value != null
  if (aktifSekme.value === 'stok') return stoklar.value != null
  if (aktifSekme.value === 'kampanya') return !!kampanya.value
  if (aktifSekme.value === 'kasiyer') return kasiyerler.value != null
  return false
})

const formatSayi = (v) => {
  const n = Number(v)
  if (!Number.isFinite(n)) return '0'
  return new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 1 }).format(n)
}
const formatMiktar = (v) => {
  const n = Number(v)
  if (!Number.isFinite(n)) return '0'
  return new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 2 }).format(n)
}

const parametreler = () => {
  const p = {}
  if (baslangic.value) p.baslangic = baslangic.value
  if (bitis.value) p.bitis = bitis.value
  return p
}

const yukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  try {
    const p = parametreler()
    if (aktifSekme.value === 'z') {
      const r = await perakendeRaporAPI.zRaporu(p)
      z.value = r.data || null
    } else if (aktifSekme.value === 'sube') {
      const r = await perakendeRaporAPI.subePerformansi(p)
      subeler.value = Array.isArray(r.data) ? r.data : []
    } else if (aktifSekme.value === 'stok') {
      const r = await perakendeRaporAPI.stokDevir(p)
      stoklar.value = Array.isArray(r.data) ? r.data : []
    } else if (aktifSekme.value === 'kampanya') {
      const r = await perakendeRaporAPI.kampanyaSadakat(p)
      kampanya.value = r.data || null
    } else if (aktifSekme.value === 'kasiyer') {
      const r = await perakendeRaporAPI.kasiyerPerformansi(p)
      kasiyerler.value = Array.isArray(r.data) ? r.data : []
    }
  } catch (err) {
    hata.value = err?.response?.data?.message || t('perakendeRapor.yuklemeHatasi')
  } finally {
    yukleniyor.value = false
  }
}

const sekmeSec = async (key) => {
  aktifSekme.value = key
  hata.value = ''
  await yukle()
}

const yazdir = () => {
  window.print()
}

onMounted(yukle)
defineExpose({ yukle, sekmeSec, aktifSekme })
</script>

<style scoped>
.perakende-rapor {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.pr-filtre {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-3);
}
.pr-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.pr-tarih {
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-2);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font: inherit;
}
.pr-sekmeler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  padding-bottom: var(--space-2);
  border-bottom: 1px solid var(--border);
}
.pr-sekme {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: var(--dokunma-hedef, 2.75rem);
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-secondary);
  font: inherit;
  font-size: var(--font-sm);
  font-weight: var(--weight-medium);
  cursor: pointer;
}
.pr-sekme:hover {
  border-color: var(--accent-border);
  color: var(--text-primary);
}
.pr-sekme.aktif {
  background: var(--accent-soft);
  border-color: var(--accent-border);
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
}
.pr-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.pr-kartlar {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(160px, 100%), 1fr));
  gap: var(--space-3);
}
.pr-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.pr-kart span {
  color: var(--text-secondary);
  font-size: var(--font-xs);
}
.pr-kart strong {
  color: var(--text-primary);
  font-size: var(--font-lg);
  font-variant-numeric: tabular-nums;
}
.pr-kart small {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.pr-tablo-kapsam {
  overflow-x: auto;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.pr-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.pr-tablo th,
.pr-tablo td {
  padding: var(--space-3);
  border-bottom: 1px solid var(--border);
  text-align: left;
  color: var(--text-primary);
  white-space: nowrap;
}
.pr-tablo th {
  color: var(--text-secondary);
  font-weight: var(--weight-semibold);
  background: var(--bg-secondary);
}
.pr-tablo .sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.pr-tablo tbody tr:last-child td {
  border-bottom: none;
}
.pr-kod {
  display: block;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.negatif {
  color: var(--danger-text) !important;
}
.pozitif {
  color: var(--success-text) !important;
}
.pr-hata {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3);
  border: 1px solid var(--danger-border, var(--border));
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-sm);
}
.pr-bos {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  padding: var(--space-8);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  color: var(--text-secondary);
}
@media print {
  .perakende-rapor {
    max-width: none;
    padding: 0;
  }
  .pr-filtre,
  .pr-sekmeler {
    display: none;
  }
}
</style>
