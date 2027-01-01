<template>
  <AppDialog
    :visible="visible"
    :header="t('sadakat.baslik')"
    modal
    size="lg"
    :breakpoints="{ '640px': '96vw' }"
    @update:visible="kapatIstegi"
  >
    <div
      v-if="cariHesapAd"
      class="sadakat-musteri"
    >
      <i
        class="pi pi-user"
        aria-hidden="true"
      /> {{ cariHesapAd }}
    </div>

    <div class="sadakat-filtre">
      <label
        class="sadakat-filtre-alan"
        for="sadakat-bas"
      >
        <span>{{ t('sadakat.tarihBas') }}</span>
        <AppDatePicker
          id="sadakat-bas"
          v-model="bas"
          class="w-full"
        />
      </label>
      <label
        class="sadakat-filtre-alan"
        for="sadakat-bit"
      >
        <span>{{ t('sadakat.tarihBit') }}</span>
        <AppDatePicker
          id="sadakat-bit"
          v-model="bit"
          class="w-full"
        />
      </label>
      <Button
        :label="t('sadakat.filtrele')"
        icon="pi pi-filter"
        class="p-button-sm"
        :loading="yukleniyor"
        @click="yukle(0)"
      />
    </div>

    <div
      v-if="hata"
      class="sadakat-hata"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      /> {{ hata }}
    </div>

    <div
      v-if="ekstre"
      class="sadakat-ozet"
    >
      <div class="sadakat-kpi vurgu">
        <span>{{ t('sadakat.guncelPuan') }}</span>
        <strong>{{ formatPuan(ekstre.guncelPuan) }}</strong>
      </div>
      <div class="sadakat-kpi">
        <span>{{ t('sadakat.toplamKazanim') }}</span>
        <strong class="kazanim">+{{ formatPuan(ekstre.toplamKazanim) }}</strong>
      </div>
      <div class="sadakat-kpi">
        <span>{{ t('sadakat.toplamKullanim') }}</span>
        <strong class="kullanim">-{{ formatPuan(ekstre.toplamKullanim) }}</strong>
      </div>
      <div class="sadakat-kpi">
        <span>{{ t('sadakat.hareketSayisi') }}</span>
        <strong>{{ ekstre.hareketSayisi ?? 0 }}</strong>
      </div>
    </div>

    <div
      v-if="yukleniyor && !ekstre"
      class="sadakat-bos"
      role="status"
    >
      {{ t('sadakat.yukleniyor') }}
    </div>
    <div
      v-else-if="ekstre && (!ekstre.hareketler?.content || ekstre.hareketler.content.length === 0)"
      class="sadakat-bos"
    >
      <i
        class="pi pi-star"
        aria-hidden="true"
      /> {{ t('sadakat.bos') }}
    </div>
    <div
      v-else-if="ekstre"
      class="sadakat-tablo-kapsam"
    >
      <table class="sadakat-tablo">
        <thead>
          <tr>
            <th scope="col">
              {{ t('sadakat.tarih') }}
            </th>
            <th scope="col">
              {{ t('sadakat.tur') }}
            </th>
            <th
              scope="col"
              class="sayi"
            >
              {{ t('sadakat.puan') }}
            </th>
            <th
              scope="col"
              class="sayi"
            >
              {{ t('sadakat.bakiye') }}
            </th>
            <th scope="col">
              {{ t('sadakat.aciklama') }}
            </th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="h in ekstre.hareketler.content"
            :key="h.id"
          >
            <td>{{ formatTarih(h.olusturmaTarihi) }}</td>
            <td>
              <span
                class="sadakat-tur"
                :class="turSinifi(h.tur)"
              >{{ turEtiketi(h.tur) }}</span>
            </td>
            <td
              class="sayi"
              :class="Number(h.puan) >= 0 ? 'kazanim' : 'kullanim'"
            >
              {{ Number(h.puan) > 0 ? '+' : '' }}{{ formatPuan(h.puan) }}
            </td>
            <td class="sayi">
              {{ formatPuan(h.bakiyeSonrasi) }}
            </td>
            <td>{{ h.aciklama || '-' }}</td>
          </tr>
        </tbody>
      </table>

      <div
        v-if="(ekstre.hareketler?.totalPages || 0) > 1"
        class="sadakat-sayfalama"
      >
        <Button
          icon="pi pi-angle-left"
          class="p-button-text p-button-sm"
          :aria-label="t('sadakat.oncekiSayfa')"
          :disabled="sayfa <= 0 || yukleniyor"
          @click="yukle(Math.max(0, sayfa - 1))"
        />
        <span>{{ t('sadakat.sayfaBilgi', { sayfa: sayfa + 1, toplam: ekstre.hareketler.totalPages }) }}</span>
        <Button
          icon="pi pi-angle-right"
          class="p-button-text p-button-sm"
          :aria-label="t('sadakat.sonrakiSayfa')"
          :disabled="sayfa + 1 >= ekstre.hareketler.totalPages || yukleniyor"
          @click="yukle(sayfa + 1)"
        />
      </div>
    </div>
  </AppDialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from './AppDialog.vue'
import AppDatePicker from './form/AppDatePicker.vue'
import { sadakatAPI } from '../api/index.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  cariHesapId: { type: [Number, String, null], default: null },
  cariHesapAd: { type: String, default: '' }
})
const emit = defineEmits(['update:visible'])
const { t } = useI18n()

const ekstre = ref(null)
const yukleniyor = ref(false)
const hata = ref('')
const bas = ref('')
const bit = ref('')
const sayfa = ref(0)

const formatPuan = (deger) => {
  const n = Number(deger) || 0
  return new Intl.NumberFormat('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(n)
}

const formatTarih = (tarih) => {
  if (!tarih) return '-'
  const d = new Date(tarih)
  if (Number.isNaN(d.getTime())) return String(tarih).slice(0, 10)
  return new Intl.DateTimeFormat('tr-TR', { dateStyle: 'short', timeStyle: 'short' }).format(d)
}

const turEtiketi = (tur) => {
  const anahtar = {
    KAZANIM: 'sadakat.turKazanim',
    KULLANIM: 'sadakat.turKullanim',
    IADE_KULLANIM: 'sadakat.turIade',
    IADE_KAZANIM: 'sadakat.turIade',
    ACILIS: 'sadakat.turAcilis',
    DUZELTME: 'sadakat.turDuzeltme'
  }[tur]
  return anahtar ? t(anahtar) : (tur || '-')
}

const turSinifi = (tur) => (String(tur || '').startsWith('KULLANIM') || String(tur || '').startsWith('IADE_KAZANIM')
  ? 'tur-kullanim' : 'tur-kazanim')

const yukle = async (hedefSayfa = sayfa.value) => {
  if (props.cariHesapId == null) return
  yukleniyor.value = true
  hata.value = ''
  try {
    const params = { page: hedefSayfa, size: 20 }
    if (bas.value) params.bas = bas.value
    if (bit.value) params.bit = bit.value
    const r = await sadakatAPI.ekstre(props.cariHesapId, params)
    ekstre.value = r.data || null
    sayfa.value = hedefSayfa
  } catch {
    hata.value = t('sadakat.yuklemeHatasi')
  } finally {
    yukleniyor.value = false
  }
}

const kapatIstegi = (deger) => emit('update:visible', deger)

watch(
  () => [props.visible, props.cariHesapId],
  ([acik, id]) => {
    if (acik && id != null) {
      ekstre.value = null
      bas.value = ''
      bit.value = ''
      sayfa.value = 0
      yukle(0)
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.sadakat-musteri {
  display: flex;
  align-items: center;
  gap: var(--space-2, 0.5rem);
  margin-bottom: var(--space-3, 0.75rem);
  color: var(--text-primary);
  font-weight: var(--weight-semibold, 600);
}
.sadakat-filtre {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: var(--space-3, 0.75rem);
  margin-bottom: var(--space-4, 1rem);
}
.sadakat-filtre-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1, 0.25rem);
  color: var(--text-secondary);
  font-size: var(--font-sm, 0.875rem);
}
.sadakat-tarih {
  min-height: var(--dokunma-hedef, 2.75rem);
  padding: 0 var(--space-2, 0.5rem);
  border: 1px solid var(--border);
  border-radius: var(--radius-md, 0.5rem);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font: inherit;
}
.sadakat-ozet {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr));
  gap: var(--space-3, 0.75rem);
  margin-bottom: var(--space-4, 1rem);
}
.sadakat-kpi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1, 0.25rem);
  padding: var(--space-3, 0.75rem);
  border: 1px solid var(--border);
  border-radius: var(--radius-md, 0.5rem);
  background: var(--bg-secondary);
}
.sadakat-kpi span {
  color: var(--text-secondary);
  font-size: var(--font-xs, 0.75rem);
}
.sadakat-kpi strong {
  color: var(--text-primary);
  font-size: var(--font-lg, 1.125rem);
}
.sadakat-kpi.vurgu strong {
  color: var(--accent-text);
}
.kazanim {
  color: var(--success);
}
.kullanim {
  color: var(--danger);
}
.sadakat-hata,
.sadakat-bos {
  padding: var(--space-4, 1rem);
  color: var(--text-secondary);
  text-align: center;
}
.sadakat-hata {
  color: var(--danger);
}
.sadakat-tablo-kapsam {
  overflow-x: auto;
}
.sadakat-tablo {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--font-sm, 0.875rem);
}
.sadakat-tablo th,
.sadakat-tablo td {
  padding: var(--space-2, 0.5rem);
  border-bottom: 1px solid var(--border);
  text-align: left;
  color: var(--text-primary);
}
.sadakat-tablo th {
  color: var(--text-secondary);
  font-weight: var(--weight-medium, 500);
}
.sadakat-tablo .sayi {
  text-align: right;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.sadakat-tur {
  display: inline-block;
  padding: var(--space-1, 0.25rem) var(--space-2, 0.5rem);
  border-radius: var(--radius-full, 999px);
  font-size: var(--font-xs, 0.75rem);
}
.tur-kazanim {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.tur-kullanim {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.sadakat-sayfalama {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2, 0.5rem);
  margin-top: var(--space-3, 0.75rem);
  color: var(--text-secondary);
  font-size: var(--font-sm, 0.875rem);
}
@media (pointer: coarse) {
  .sadakat-tarih {
    min-height: var(--dokunma-hedef, 2.75rem);
  }
}
</style>
