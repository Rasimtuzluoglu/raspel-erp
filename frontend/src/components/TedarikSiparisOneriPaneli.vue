<template>
  <div class="tedarik-oneri">
    <div class="to-arac">
      <label class="to-alan">
        <span>{{ t('tedarikOneri.gunSayisi') }}</span>
        <InputNumber
          v-model="gun"
          :min="7"
          :max="180"
          :max-fraction-digits="0"
          class="to-sayi"
        />
      </label>
      <label class="to-alan">
        <span>{{ t('tedarikOneri.tedarikSuresi') }}</span>
        <InputNumber
          v-model="tedarikSuresi"
          :min="1"
          :max="90"
          :max-fraction-digits="0"
          class="to-sayi"
        />
      </label>
      <label class="to-alan">
        <span>{{ t('tedarikOneri.guvenlikGun') }}</span>
        <InputNumber
          v-model="guvenlikGun"
          :min="0"
          :max="90"
          :max-fraction-digits="0"
          class="to-sayi"
        />
      </label>
      <Button
        :label="t('tedarikOneri.hesapla')"
        icon="pi pi-refresh"
        :loading="yukleniyor"
        data-test="to-hesapla"
        @click="yukle"
      />
    </div>

    <div
      v-if="hata"
      class="to-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      /> {{ hata }}
    </div>

    <div
      v-else-if="yukleniyor && !veri"
      class="to-bos"
      role="status"
    >
      {{ t('common.loading') }}
    </div>

    <div
      v-else-if="veri && (!veri.gruplar || veri.gruplar.length === 0)"
      class="to-bos"
    >
      <i
        class="pi pi-check-circle"
        aria-hidden="true"
      /> {{ t('tedarikOneri.oneriYok') }}
    </div>

    <template v-else-if="veri">
      <div class="to-ozet">
        <span>{{ t('tedarikOneri.toplamTahminiTutar') }}: <strong>{{ formatCurrency(veri.toplamTahminiTutar) }}</strong></span>
        <span>{{ t('tedarikOneri.gunSayisi') }}: <strong>{{ veri.gunSayisi }}</strong></span>
        <span>{{ t('tedarikOneri.tedarikSuresi') }}: <strong>{{ veri.tedarikSuresiGun }} + {{ veri.guvenlikGun }}</strong></span>
      </div>

      <section
        v-for="g in veri.gruplar"
        :key="grupAnahtari(g)"
        class="to-grup"
      >
        <header class="to-grup-ust">
          <div class="to-grup-bilgi">
            <h3>{{ g.tedarikciId ? (g.tedarikciAd || `#${g.tedarikciId}`) : t('tedarikOneri.tedarikciAtanmamis') }}</h3>
            <span class="to-rozet">{{ t('tedarikOneri.urunSayisi', { n: g.urunSayisi }) }}</span>
            <span class="to-rozet">{{ formatCurrency(g.tahminiTutar) }}</span>
          </div>
          <Button
            :label="t('tedarikOneri.taslakOlustur')"
            icon="pi pi-file-plus"
            class="p-button-sm"
            :disabled="!g.tedarikciId || seciliKalemSayisi(g) === 0 || olusturuluyor"
            :loading="olusturuluyor === grupAnahtari(g)"
            :title="!g.tedarikciId ? t('tedarikOneri.tedarikciAtaUyari') : ''"
            @click="taslakOlustur(g)"
          />
        </header>
        <p
          v-if="!g.tedarikciId"
          class="to-uyari"
        >
          <i
            class="pi pi-exclamation-triangle"
            aria-hidden="true"
          /> {{ t('tedarikOneri.tedarikciAtaUyari') }}
        </p>
        <div class="to-tablo-kapsam">
          <table class="to-tablo">
            <thead>
              <tr>
                <th class="to-onay-sutun">
                  <input
                    type="checkbox"
                    :checked="grupTamamiSecili(g)"
                    :aria-label="t('tedarikOneri.tumunuSec')"
                    @change="grupSecimiDegistir(g, $event.target.checked)"
                  >
                </th>
                <th>{{ t('tedarikOneri.urun') }}</th>
                <th class="sayi">
                  {{ t('tedarikOneri.mevcut') }}
                </th>
                <th class="sayi">
                  {{ t('tedarikOneri.min') }}
                </th>
                <th class="sayi">
                  {{ t('tedarikOneri.gunlukTuketim') }}
                </th>
                <th class="sayi">
                  {{ t('tedarikOneri.acikSiparis') }}
                </th>
                <th class="sayi">
                  {{ t('tedarikOneri.oneri') }}
                </th>
                <th class="sayi">
                  {{ t('tedarikOneri.tahminiTutar') }}
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="k in g.kalemler"
                :key="k.stokId"
              >
                <td class="to-onay-sutun">
                  <input
                    type="checkbox"
                    :checked="seciliMi(g, k)"
                    :aria-label="t('tedarikOneri.sec', { urun: k.ad })"
                    @change="secimiDegistir(g, k, $event.target.checked)"
                  >
                </td>
                <td>
                  <strong>{{ k.ad }}</strong>
                  <small class="to-kod">{{ k.stokKodu }}</small>
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.mevcut) }} {{ k.birim }}
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.minMiktar) }}
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.gunlukTuketim) }}
                </td>
                <td class="sayi">
                  {{ formatMiktar(k.acikSiparis) }}
                </td>
                <td class="sayi to-oneri">
                  {{ formatMiktar(k.oneriMiktar) }}
                </td>
                <td class="sayi">
                  {{ formatCurrency(k.tahminiTutar) }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { tedarikSiparisOneriAPI } from '../api/index.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatCurrency } from '../utils/format.js'

const { t } = useI18n()
const toast = useToastBildirim()

const gun = ref(30)
const tedarikSuresi = ref(7)
const guvenlikGun = ref(14)
const veri = ref(null)
const yukleniyor = ref(false)
const hata = ref('')
const olusturuluyor = ref('')
// secim: `${tedarikciId ?? 'yok'}:${stokId}` -> boolean (varsayilan secili)
const secim = reactive({})

const grupAnahtari = (g) => String(g.tedarikciId ?? 'yok')
const kalemAnahtari = (g, k) => `${grupAnahtari(g)}:${k.stokId}`
const seciliMi = (g, k) => secim[kalemAnahtari(g, k)] !== false
const grupTumSec = (g) => g.kalemler.every((k) => seciliMi(g, k))
const grupTamamiSecili = (g) => grupTumSec(g)
const seciliKalemSayisi = (g) => g.kalemler.filter((k) => seciliMi(g, k)).length

const secimiDegistir = (g, k, secili) => {
  secim[kalemAnahtari(g, k)] = Boolean(secili)
}
const grupSecimiDegistir = (g, secili) => {
  for (const k of g.kalemler) secim[kalemAnahtari(g, k)] = Boolean(secili)
}

const formatMiktar = (v) => {
  const n = Number(v)
  if (!Number.isFinite(n)) return '0'
  return new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 2 }).format(n)
}

const yukle = async () => {
  yukleniyor.value = true
  hata.value = ''
  try {
    const params = { gun: Number(gun.value) || 30 }
    if (tedarikSuresi.value != null) params.tedarikSuresiGun = Number(tedarikSuresi.value)
    if (guvenlikGun.value != null) params.guvenlikGun = Number(guvenlikGun.value)
    const r = await tedarikSiparisOneriAPI.oneriler(params)
    veri.value = r.data || null
  } catch (err) {
    hata.value = err?.response?.data?.message || t('tedarikOneri.yuklemeHatasi')
  } finally {
    yukleniyor.value = false
  }
}

const taslakOlustur = async (g) => {
  if (!g?.tedarikciId) return
  const kalemler = g.kalemler
    .filter((k) => seciliMi(g, k))
    .map((k) => ({
      stokId: k.stokId,
      miktar: Number(k.oneriMiktar),
      birimFiyat: Number(k.birimMaliyet) || 0
    }))
  if (!kalemler.length) return
  olusturuluyor.value = grupAnahtari(g)
  try {
    const r = await tedarikSiparisOneriAPI.taslakOlustur({
      tedarikciId: g.tedarikciId,
      kalemler,
      aciklama: t('tedarikOneri.aciklama')
    })
    toast.basarili(t('tedarikOneri.olusturuldu', { no: r.data?.siparisNo || '-' }))
    await yukle()
  } catch (err) {
    toast.hata(err?.response?.data?.message || t('tedarikOneri.olusturmaHatasi'))
  } finally {
    olusturuluyor.value = ''
  }
}

onMounted(yukle)
defineExpose({ yukle, taslakOlustur })
</script>

<style scoped>
.tedarik-oneri {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.to-arac {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-3);
}
.to-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.to-sayi {
  width: 7rem;
}
.to-ozet {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-secondary);
  color: var(--text-secondary);
  font-size: var(--font-sm);
}
.to-ozet strong {
  color: var(--text-primary);
}
.to-grup {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.to-grup-ust {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}
.to-grup-bilgi {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--space-2);
}
.to-grup-bilgi h3 {
  margin: 0;
  color: var(--text-primary);
  font-size: var(--font-lg);
}
.to-rozet {
  padding: var(--space-1) var(--space-2);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.to-uyari,
.to-hata,
.to-bos {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-3);
  border-radius: var(--radius-sm);
  font-size: var(--font-sm);
}
.to-uyari {
  border: 1px solid var(--warning-border, var(--border));
  background: var(--warning-soft);
  color: var(--warning-on-soft);
}
.to-hata {
  border: 1px solid var(--danger-border, var(--border));
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.to-bos {
  justify-content: center;
  border: 1px dashed var(--border);
  color: var(--text-secondary);
}
.to-tablo-kapsam {
  overflow-x: auto;
}
.to-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm);
}
.to-tablo th,
.to-tablo td {
  padding: var(--space-2);
  border-bottom: 1px solid var(--border);
  text-align: left;
  color: var(--text-primary);
  white-space: nowrap;
}
.to-tablo th {
  color: var(--text-secondary);
  font-weight: var(--weight-medium);
}
.to-tablo .sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.to-onay-sutun {
  width: 2.5rem;
  text-align: center !important;
}
.to-onay-sutun input {
  width: 1.1rem;
  height: 1.1rem;
  accent-color: var(--accent);
  cursor: pointer;
}
.to-oneri {
  color: var(--accent-text) !important;
  font-weight: var(--weight-semibold);
}
.to-kod {
  display: block;
  color: var(--text-muted);
  font-size: var(--font-xs);
}
</style>
