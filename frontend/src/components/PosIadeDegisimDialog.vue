<template>
  <AppDialog
    :visible="visible"
    :header="t('hizliSatis.iadeDegisimBaslik')"
    modal
    size="md"
    @update:visible="emit('update:visible', $event)"
  >
    <div
      v-if="satis"
      class="iade-degisim-icerik"
      data-test="iade-degisim-icerik"
    >
      <div class="iade-satis-bilgi">
        <div class="iade-satis-satir">
          <span>{{ t('hizliSatis.fisNo') }}</span>
          <strong>{{ satis.faturaNumarasi || '-' }}</strong>
        </div>
        <div class="iade-satis-satir">
          <span>{{ t('hizliSatis.fisMusteri') }}</span>
          <strong>{{ satis.cariHesapAd || t('hizliSatis.anlik') }}</strong>
        </div>
        <div class="iade-satis-satir">
          <span>{{ t('common.amount') }}</span>
          <strong>{{ formatCurrency(satis.genelToplam) }}</strong>
        </div>
      </div>

      <div class="iade-mod-secim">
        <button
          type="button"
          class="iade-mod-btn"
          :class="{ aktif: mod === 'IADE' }"
          data-test="iade-mod-iade"
          @click="mod = 'IADE'"
        >
          <i class="pi pi-replay" /> {{ t('hizliSatis.iadeModu') }}
        </button>
        <button
          type="button"
          class="iade-mod-btn"
          :class="{ aktif: mod === 'DEGISIM' }"
          data-test="iade-mod-degisim"
          @click="mod = 'DEGISIM'"
        >
          <i class="pi pi-refresh" /> {{ t('hizliSatis.degisimModu') }}
        </button>
      </div>

      <div class="iade-neden-alan">
        <label for="pos-iade-neden">{{ t('iadeler.nedenKodu') }} <span class="iade-zorunlu">*</span></label>
        <Dropdown
          id="pos-iade-neden"
          v-model="nedenKodu"
          :options="nedenSecenekleri"
          option-label="label"
          option-value="value"
          :placeholder="t('iadeler.nedenSeciniz')"
          class="w-full"
          data-test="iade-neden"
        />
        <InputText
          v-if="nedenKodu === 'DIGER'"
          v-model="nedenAciklama"
          :placeholder="t('iadeler.nedenAciklama')"
          class="w-full"
          data-test="iade-neden-aciklama"
        />
      </div>

      <div class="iade-kalem-liste">
        <div class="iade-kalem-baslik">
          <i class="pi pi-list" /> {{ t('hizliSatis.iadeKalemSec') }}
        </div>
        <div
          v-for="k in kalemSatirlari"
          :key="k.anahtar"
          class="iade-kalem-satir"
          :class="{ secili: k.secili }"
          data-test="iade-kalem-satir"
        >
          <Checkbox
            v-model="k.secili"
            binary
            :input-id="`iade-k-${k.anahtar}`"
          />
          <label
            :for="`iade-k-${k.anahtar}`"
            class="iade-kalem-ad"
          >
            <strong>{{ k.stokAd || k.aciklama || '-' }}</strong>
            <small>{{ formatCurrency(k.birimFiyat) }} x {{ k.adet }}</small>
          </label>
          <InputNumber
            v-model="k.miktar"
            :min="0.01"
            :max="k.adet"
            :disabled="!k.secili"
            :max-fraction-digits="k.birim === 'kg' ? 2 : 0"
            class="iade-kalem-miktar"
            data-test="iade-kalem-miktar"
          />
        </div>
      </div>

      <div class="iade-toplam-satir">
        <span>{{ t('iadeler.toplam') }}</span>
        <strong data-test="iade-toplam">{{ formatCurrency(toplam) }}</strong>
      </div>
      <p class="iade-ipucu">
        <i class="pi pi-info-circle" />
        {{ mod === 'DEGISIM' ? t('hizliSatis.degisimIpucu') : t('hizliSatis.iadeIpucu') }}
      </p>
      <p
        v-if="hata"
        class="iade-hata"
        role="alert"
        data-test="iade-hata"
      >
        <i class="pi pi-exclamation-triangle" /> {{ hata }}
      </p>
    </div>

    <template #footer>
      <Button
        :label="t('common.cancel')"
        severity="secondary"
        text
        @click="emit('update:visible', false)"
      />
      <Button
        :label="mod === 'DEGISIM' ? t('hizliSatis.degisimBaslat') : t('hizliSatis.iadeBaslat')"
        icon="pi pi-check"
        :loading="kaydediliyor"
        :disabled="!gecerli || kaydediliyor"
        data-test="iade-degisim-tamamla"
        @click="tamamla"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { iadeAPI } from '../api/index.js'
import { formatCurrency, getLocalDateString } from '../utils/format.js'
import AppDialog from './AppDialog.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  satis: { type: Object, default: null },
  kasaId: { type: [Number, String, null], default: null },
  bankaId: { type: [Number, String, null], default: null }
})
const emit = defineEmits(['update:visible', 'tamamlandi', 'hata'])

const { t } = useI18n()

const mod = ref('IADE')
const nedenKodu = ref('YANLIS_URUN')
const nedenAciklama = ref('')
const kalemSatirlari = ref([])
const kaydediliyor = ref(false)
const hata = ref('')

const nedenSecenekleri = computed(() => [
  { label: t('iadeler.nedenYanlisUrun'), value: 'YANLIS_URUN' },
  { label: t('iadeler.nedenKusurluUrun'), value: 'KUSURLU_URUN' },
  { label: t('iadeler.nedenDegisim'), value: 'DEGISIM' },
  { label: t('iadeler.nedenMemnunKalmadi'), value: 'MEMNUN_KALMADI' },
  { label: t('iadeler.nedenDiger'), value: 'DIGER' }
])

watch(
  () => [props.visible, props.satis],
  ([gorunur, satis]) => {
    if (!gorunur) return
    mod.value = 'IADE'
    nedenKodu.value = 'YANLIS_URUN'
    nedenAciklama.value = ''
    hata.value = ''
    kaydediliyor.value = false
    kalemSatirlari.value = (satis?.kalemler || [])
      .filter((k) => k.stokId != null || k.aciklama)
      .map((k, idx) => ({
        anahtar: k.id ?? k.stokId ?? idx,
        stokId: k.stokId ?? null,
        stokAd: k.stokAd || '',
        aciklama: k.aciklama || '',
        birimFiyat: Number(k.birimFiyat) || 0,
        kdvOrani: k.kdvOrani ?? 20,
        adet: Math.max(1, Number(k.adet) || 1),
        birim: k.birim || 'adet',
        miktar: Math.max(1, Number(k.adet) || 1),
        secili: true
      }))
  },
  { immediate: true }
)

const toplam = computed(() =>
  Math.round(
    kalemSatirlari.value
      .filter((k) => k.secili)
      .reduce((top, k) => top + (Number(k.miktar) || 0) * Number(k.birimFiyat || 0), 0) * 100
  ) / 100
)

const gecerli = computed(() => {
  if (!props.satis?.id) return false
  if (!nedenKodu.value) return false
  if (nedenKodu.value === 'DIGER' && !String(nedenAciklama.value || '').trim()) return false
  return kalemSatirlari.value.some((k) => k.secili && Number(k.miktar) > 0)
})

const tamamla = async () => {
  if (!gecerli.value || kaydediliyor.value) return
  kaydediliyor.value = true
  hata.value = ''
  const tur = mod.value === 'DEGISIM' ? 'DEGISIM' : 'SATIS'
  try {
    const payload = {
      faturaId: props.satis.id,
      cariHesapId: props.satis.cariHesapId || null,
      kasaId: props.kasaId || null,
      bankaId: props.bankaId || null,
      tur,
      tarih: getLocalDateString(),
      tutar: toplam.value,
      aciklama: tur === 'DEGISIM' ? t('hizliSatis.degisimAciklama') : t('hizliSatis.iadeAciklama'),
      nedenKodu: nedenKodu.value,
      nedenAciklama: nedenKodu.value === 'DIGER' ? String(nedenAciklama.value || '').trim() : '',
      kalemler: kalemSatirlari.value
        .filter((k) => k.secili && Number(k.miktar) > 0)
        .map((k) => ({
          stokId: k.stokId,
          miktar: Number(k.miktar),
          birimFiyat: k.birimFiyat,
          kdvOrani: k.kdvOrani,
          aciklama: k.aciklama,
          stokDurumu: 'SATILABILIR'
        }))
    }
    const r = await iadeAPI.create(payload)
    const iade = r?.data
    if (!iade?.id) throw new Error('iade-olusturulamadi')
    await iadeAPI.durumGuncelle(iade.id, 'TAMAMLANDI')
    emit('tamamlandi', { iade, tur, tutar: toplam.value })
    emit('update:visible', false)
  } catch (e) {
    hata.value = e?.response?.data?.message || t('iadeler.islemBasarisiz')
    emit('hata', hata.value)
  } finally {
    kaydediliyor.value = false
  }
}
</script>

<style scoped>
.iade-degisim-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.iade-satis-bilgi {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.iade-satis-satir {
  display: flex;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.iade-satis-satir strong {
  color: var(--text-primary);
}
.iade-mod-secim {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-2);
}
.iade-mod-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  min-height: 44px;
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: 600;
  cursor: pointer;
}
.iade-mod-btn.aktif {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}
.iade-neden-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  font-size: var(--font-sm);
}
.iade-zorunlu {
  color: var(--danger-text);
}
.iade-kalem-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.iade-kalem-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-sm);
  font-weight: 700;
  color: var(--text-primary);
}
.iade-kalem-satir {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.iade-kalem-satir.secili {
  border-color: var(--accent-border);
}
.iade-kalem-ad {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
  min-width: 0;
  cursor: pointer;
}
.iade-kalem-ad strong {
  font-size: var(--font-sm);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.iade-kalem-ad small {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.iade-kalem-miktar {
  width: 104px;
  flex: 0 0 auto;
}
.iade-toplam-satir {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding: var(--space-3);
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  font-size: var(--font-sm);
  color: var(--text-secondary);
}
.iade-toplam-satir strong {
  font-size: var(--font-xl);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.iade-ipucu {
  display: flex;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.iade-hata {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-sm);
  font-weight: 600;
}
</style>
