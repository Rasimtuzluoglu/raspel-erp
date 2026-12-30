<template>
  <AppDialog
    :visible="visible"
    modal
    :header="$t('tahsilat.tahsilatAl')"
    size="md"
    :dismissable-mask="false"
    @update:visible="$emit('update:visible', $event)"
  >
    <div class="tahsilat-form">
      <div
        v-if="seciliCari"
        class="etki-bandi etki-pozitif"
      >
        <span class="etki-ikon"><i class="pi pi-arrow-down-left" /></span>
        <div class="etki-icerik">
          <strong>{{ etkiMetni }}</strong>
          <div
            v-if="bakiyeOnizleme"
            class="etki-bakiye"
          >
            <span>{{ formatCurrency(mevcutBakiye) }}</span>
            <i class="pi pi-arrow-right" />
            <strong>{{ formatCurrency(sonrakiBakiye) }}</strong>
            <span
              v-if="sonucDurumu"
              class="etki-durum"
              :class="`etki-durum--${sonucDurumu}`"
              data-test="etki-durum"
            >{{ sonucDurumEtiketi }}</span>
          </div>
        </div>
      </div>

      <div class="form-panel">
        <div class="form-section-title">
          <i class="pi pi-user" /> {{ $t('tahsilat.cariHesap') }}
        </div>
        <FormField :label="$t('tahsilat.cariHesap')">
          <!-- Sunucu aramalı cari listesi. Önceden Tahsilat sayfası her açılışta
               `getAll({ size: 1000 })` ile 1000 cari çekiyordu; 1000. cari
               sonrası seçilemiyordu. Gelen `cariler` (faturalı, tutarlı) listenin
               üstüne arama sonuçları birleştirilir; aynı cari iki kez görünmez. -->
          <template #default="{ id, etiketId }">
            <Select
              v-model="form.cariId"
              :input-id="id"
              :aria-labelledby="etiketId"
              :options="efektifCariler"
              option-label="ad"
              option-value="cariId"
              :filter="true"
              :disabled="!!props.cari"
              :placeholder="$t('tahsilat.cariSecin')"
              class="w-full"
              @filter="cariOnerileriAra"
              @change="cariDegisti"
            />
          </template>
        </FormField>
      </div>

      <div class="form-panel">
        <div class="form-section-title">
          <i class="pi pi-wallet" /> {{ $t('tahsilat.odeme') }}
        </div>
        <div class="form-grid-2">
          <FormField :label="$t('tahsilat.alinanTutar')">
            <template #default="{ id }">
              <InputNumber
                v-model="form.tutar"
                :input-id="id"
                :min="0"
                :min-fraction-digits="2"
                :max-fraction-digits="2"
                :disabled="!form.cariId"
                :placeholder="$t('common.amount')"
                class="w-full"
              />
            </template>
          </FormField>
          <FormField :label="$t('tahsilat.tahsilatTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="form.hareketTarihi"
                :input-id="id"
                show-icon
                date-format="dd.mm.yy"
                class="w-full"
              />
            </template>
          </FormField>
        </div>

        <FormField
          :label="$t('tahsilat.odemeYontemi')"
          group
        >
          <template #default="{ etiketId }">
            <div
              class="yontem-btns"
              role="group"
              :aria-labelledby="etiketId"
            >
              <button
                v-for="y in yontemler"
                :key="y.value"
                type="button"
                class="yontem-btn"
                :class="{ aktif: form.odemeYontemi === y.value }"
                :aria-pressed="form.odemeYontemi === y.value ? 'true' : 'false'"
                @click="form.odemeYontemi = y.value"
              >
                <i :class="y.icon" />
                {{ y.label }}
              </button>
            </div>
          </template>
        </FormField>

        <div
          v-if="form.odemeYontemi === 'TAKSIT'"
          class="taksit-panel"
        >
          <div class="form-grid-2">
            <FormField :label="$t('tahsilat.taksitKurum')">
              <template #default="{ id, etiketId }">
                <Select
                  v-model="form.taksitKurum"
                  :input-id="id"
                  :aria-labelledby="etiketId"
                  :options="kurumlar"
                  :filter="true"
                  editable
                  :placeholder="$t('tahsilat.kurumPlaceholder')"
                  option-label="ad"
                  option-value="ad"
                  class="w-full"
                />
              </template>
            </FormField>
            <FormField :label="$t('tahsilat.taksitTutari')">
              <template #default="{ id }">
                <InputNumber
                  v-model="form.taksitTutar"
                  :input-id="id"
                  :min="0"
                  :min-fraction-digits="2"
                  :max-fraction-digits="2"
                  :placeholder="$t('tahsilat.taksitTutariPlaceholder')"
                  class="w-full"
                />
              </template>
            </FormField>
          </div>
        </div>

        <div
          v-if="form.odemeYontemi === 'NAKIT'"
          class="taksit-panel"
        >
          <FormField :label="$t('tahsilat.kasa')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="form.kasaId"
                :input-id="id"
                :aria-labelledby="etiketId"
                :options="kasaSecenekleri"
                option-label="ad"
                option-value="id"
                :filter="true"
                :placeholder="$t('tahsilat.kasaSecin')"
                class="w-full"
              />
              <small class="alan-not">{{ $t('tahsilat.sadeceTlHesap') }}</small>
            </template>
          </FormField>
        </div>

        <div
          v-if="form.odemeYontemi === 'HAVALE'"
          class="taksit-panel"
        >
          <FormField :label="$t('tahsilat.banka')">
            <template #default="{ id, etiketId }">
              <Select
                v-model="form.bankaId"
                :input-id="id"
                :aria-labelledby="etiketId"
                :options="bankaSecenekleri"
                option-label="ad"
                option-value="id"
                :filter="true"
                :placeholder="$t('tahsilat.bankaSecin')"
                class="w-full"
              />
              <small class="alan-not">{{ $t('tahsilat.sadeceTlHesap') }}</small>
            </template>
          </FormField>
        </div>

        <div
          v-if="form.odemeYontemi === 'KART'"
          class="taksit-panel"
        >
          <div class="form-grid-2">
            <FormField :label="$t('tahsilat.posTerminali')">
              <template #default="{ id, etiketId }">
                <Select
                  v-model="form.posTerminaliId"
                  :input-id="id"
                  :aria-labelledby="etiketId"
                  :options="posSecenekleri"
                  option-label="ad"
                  option-value="id"
                  :filter="true"
                  :placeholder="$t('tahsilat.posSecin')"
                  class="w-full"
                  @change="posSecildi"
                />
              </template>
            </FormField>
            <FormField :label="$t('tahsilat.komisyonTutar')">
              <template #default="{ id }">
                <InputNumber
                  v-model="form.komisyonTutar"
                  :input-id="id"
                  :min="0"
                  :min-fraction-digits="2"
                  :max-fraction-digits="2"
                  :placeholder="$t('tahsilat.komisyonPlaceholder')"
                  class="w-full"
                />
              </template>
            </FormField>
          </div>
          <FormField :label="$t('tahsilat.valorTarihi')">
            <template #default="{ id }">
              <DatePicker
                v-model="form.valorTarihi"
                :input-id="id"
                show-icon
                date-format="dd.mm.yy"
                class="w-full"
              />
            </template>
          </FormField>
        </div>

        <FormField :label="$t('common.description')">
          <template #default="{ id }">
            <Textarea
              :id="id"
              v-model="form.aciklama"
              rows="2"
              :placeholder="$t('tahsilat.notPlaceholder')"
              class="w-full"
            />
          </template>
        </FormField>
      </div>

      <div
        v-if="seciliCari"
        class="acik-faturalar"
      >
        <div class="form-section-title">
          <i class="pi pi-file" /> {{ $t('tahsilat.acikFaturalar') }}
        </div>
        <div class="acik-listesi">
          <div
            v-for="f in seciliCari.faturalar"
            :key="f.faturaId"
            class="acik-satir"
          >
            <div class="acik-bilgi">
              <strong>{{ f.faturaNumarasi }}</strong>
              <span>{{ $t('tahsilat.vade') }}: {{ formatDate(f.vadeTarihi) }}</span>
            </div>
            <div class="acik-tutar">
              {{ formatCurrency(f.kalanTutar) }}
            </div>
          </div>
          <div
            v-if="!seciliCari.faturalar?.length"
            class="acik-bos"
          >
            {{ $t('tahsilat.acikFaturaYok') }}
          </div>
        </div>
      </div>
    </div>

    <template #footer>
      <Button
        :label="$t('tahsilat.vazgec')"
        icon="pi pi-times"
        class="p-button-text"
        @click="$emit('update:visible', false)"
      />
      <Button
        :label="$t('tahsilat.kaydet')"
        icon="pi pi-check"
        class="p-button-success"
        :loading="kaydediliyor"
        :disabled="!gecerli"
        @click="kaydet"
      />
    </template>
  </AppDialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { unwrapList } from '../api/utils/unwrap.js'
import { tahsilatAPI, bankaAPI, posAPI, kasaAPI } from '../api/index.js'
import { idempotencyAnahtari as yeniIdempotencyAnahtari } from '../api/idempotency.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { useCariOnerileri } from '../composables/useCariOnerileri.js'
import { formatCurrency, formatDate } from '../utils/format.js'
import { tlHesapMi } from '../utils/paraBirimi.js'
import FormField from './FormField.vue'
import AppDialog from './AppDialog.vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  /** Cari özet listesi (Tahsilat sayfasından gelen ozet.cariler) */
  cariler: { type: Array, default: () => [] },
  /** İlk seçili cari id */
  baslangicCariId: { type: Number, default: null },
  /** Tek cari detayından geçilirse bu listeye eklenir (cari detayı kullanımı) */
  cari: { type: Object, default: null }
})

const efektifCariler = computed(() => {
  // Dışarıdan gelen liste (tahsilat özeti) fatura ve tutar taşıdığı için önceliklidir.
  const map = new Map()
  for (const c of props.cariler) {
    const cariId = c.cariId || c.id
    map.set(cariId, { ...c, ad: c.ad || c.cariAd, cariId })
  }
  // Sunucu aramasından gelenler tutarsız olabilir; yalnızca dışarıdan
  // gelmeyenleri ekle, böylece fatura verisi ezilmez.
  for (const c of cariOnerileri.value) {
    if (!map.has(c.id)) {
      map.set(c.id, { cariId: c.id, ad: c.ad, faturalar: [], toplamAlacak: 0 })
    }
  }
  // Cari detayindan gelen kayit, arama onerilerinde ayni id daha once eklendiyse
  // bile bakiye/fatura bilgisiyle birlestirilir; aksi halde etki metni bakiye
  // yonunu bilemez ve pozitif varsayimina duser.
  if (props.cari) {
    const mevcut = map.get(props.cari.id) || {}
    const faturalar = props.cari.acikFaturalar || mevcut.faturalar || []
    const toplam = faturalar.length
      ? faturalar.reduce((s, f) => s + (Number(f.kalanTutar) || 0), 0)
      : Math.abs(Number(props.cari.bakiye) || 0)
    map.set(props.cari.id, {
      ...mevcut,
      cariId: props.cari.id,
      ad: props.cari.ad || mevcut.ad,
      bakiye: props.cari.bakiye != null ? props.cari.bakiye : mevcut.bakiye,
      toplamAlacak: toplam,
      faturalar
    })
  }
  return [...map.values()]
})

const emit = defineEmits(['update:visible', 'kaydedildi'])

// Select'in filtrelemesi sunucuya gider; PrimeVue'nin kendi filtresi yalnızca
// gelen sonuçlar üzerinde çalışır (fatura tutarlarını bozmamak için).
const { oneriler: cariOnerileri, ara: cariOnerileriAra, hemenAra: cariOnerileriYukle } = useCariOnerileri()

// Idempotency anahtarı form AÇILDIĞINDA üretilir ve başarıya kadar sabit
// kalır: çift tıklama, ağ titremesi ve "tekrar dene" aynı anahtarla gider ve
// sunucu ikinci kaydı reddeder. Çağrı başına yeni anahtar üretilirse koruma
// çalışmaz.
const idempotencyAnahtari = ref(yeniIdempotencyAnahtari())
const idempotencyAnahtariDegistir = () => {
  idempotencyAnahtari.value = yeniIdempotencyAnahtari()
}

watch(
  () => props.visible,
  (acik) => {
    if (acik) {
      cariOnerileriYukle()
      // Her açılış yeni bir kullanıcı eylemidir: yeni anahtar.
      idempotencyAnahtariDegistir()
    }
  },
  { immediate: true }
)

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const yontemler = computed(() => [
  { value: 'NAKIT', label: t('tahsilat.nakit'), icon: 'pi pi-money-bill' },
  { value: 'KART', label: t('tahsilat.kart'), icon: 'pi pi-credit-card' },
  { value: 'TAKSIT', label: t('tahsilat.taksit'), icon: 'pi pi-calendar' },
  { value: 'HAVALE', label: t('tahsilat.havale'), icon: 'pi pi-send' }
])

const kurumlar = ref([])
const posSecenekleri = ref([])
const kasaSecenekleri = ref([])
const bankaSecenekleri = ref([])
const kaydediliyor = ref(false)

const form = ref({
  cariId: props.baslangicCariId,
  tutar: null,
  hareketTarihi: new Date(),
  odemeYontemi: 'NAKIT',
  taksitKurum: null,
  taksitTutar: null,
  posTerminaliId: null,
  komisyonTutar: null,
  valorTarihi: null,
  kasaId: null,
  bankaId: null,
  aciklama: ''
})

const seciliCari = computed(() => {
  const bulunan = efektifCariler.value.find((c) => c.cariId === form.value.cariId)
  if (bulunan) {
    // Cari detayından gelen açık faturalar varsa özet listesine bağla
    if (props.cari?.id === form.value.cariId && props.cari?.acikFaturalar?.length) {
      return { ...bulunan, faturalar: props.cari.acikFaturalar }
    }
    return bulunan
  }
  return props.cari && props.cari.id === form.value.cariId ? props.cari : null
})

// Etki onizlemesi: tahsilat cari bakiyesini ARTIRIR (negatif bakiyede borcu azaltir).
const mevcutBakiye = computed(() => {
  const b = seciliCari.value?.bakiye
  return b == null || b === '' ? null : Number(b)
})
const sonrakiBakiye = computed(() =>
  mevcutBakiye.value == null ? null : mevcutBakiye.value + Number(form.value.tutar || 0)
)
const bakiyeOnizleme = computed(
  () => mevcutBakiye.value != null && Number(form.value.tutar || 0) > 0
)
const etkiMetni = computed(() =>
  mevcutBakiye.value != null && mevcutBakiye.value < 0
    ? t('tahsilat.etkiAzalir')
    : t('tahsilat.etkiAlacagiArtirir')
)
const sonucDurumu = computed(() => {
  if (sonrakiBakiye.value == null) return null
  if (sonrakiBakiye.value > 0) return 'odenecek'
  if (sonrakiBakiye.value < 0) return 'tahsil'
  return 'notr'
})
const sonucDurumEtiketi = computed(() => {
  if (sonucDurumu.value === 'odenecek') return t('cariHesaplar.odenecek')
  if (sonucDurumu.value === 'tahsil') return t('cariHesaplar.tahsilEdilecek')
  if (sonucDurumu.value === 'notr') return t('cariHesaplar.bakiyeNotr')
  return ''
})

const gecerli = computed(() => {
  const t = form.value.tutar
  const tutarOk = t && t > 0
  const kurumOk = form.value.odemeYontemi !== 'TAKSIT' ||
    (form.value.taksitKurum && form.value.taksitTutar && form.value.taksitTutar > 0)
  return !!(form.value.cariId && tutarOk && kurumOk)
})

watch(
  () => props.visible,
  async (open) => {
    if (open) {
      const hedefCariId = props.cari?.id || props.baslangicCariId
      if (hedefCariId) {
        form.value.cariId = hedefCariId
        const acikToplam = (props.cari?.acikFaturalar || [])
          .reduce((s, f) => s + (Number(f.kalanTutar) || 0), 0)
        // Pozitif/sifir bakiyede tutar otomatik dolmaz (yanlislikla alacak
        // artirilmasin); yalniz cari borcluyken (bakiye < 0) borc kadar onerilir.
        form.value.tutar = acikToplam > 0
          ? acikToplam
          : (Number(props.cari?.bakiye) < 0 ? Math.abs(Number(props.cari.bakiye)) : null)
      }
      if (!kurumlar.value.length) {
        try {
          const r = await bankaAPI.getAll()
          kurumlar.value = (unwrapList(r)).map((b) => ({
            ad: b.ad || b.adi || b.bankaAdi || String(b.id)
          }))
        } catch {
          kurumlar.value = []
        }
      }
      if (!posSecenekleri.value.length) {
        try {
          const r = await posAPI.aktif()
          posSecenekleri.value = r.data || []
        } catch {
          posSecenekleri.value = []
        }
      }
      if (!kasaSecenekleri.value.length) {
        try {
          const r = await kasaAPI.getAll()
          // TL akislari dovizli kasalarla calismaz; yalniz TL kasalar listelenir.
          kasaSecenekleri.value = unwrapList(r).filter(tlHesapMi)
        } catch {
          kasaSecenekleri.value = []
        }
      }
      if (!bankaSecenekleri.value.length) {
        try {
          const r = await bankaAPI.getAll()
          bankaSecenekleri.value = unwrapList(r).filter(tlHesapMi)
        } catch {
          bankaSecenekleri.value = []
        }
      }
    } else {
      form.value = {
        cariId: props.cari?.id || props.baslangicCariId,
        tutar: null,
        hareketTarihi: new Date(),
        odemeYontemi: 'NAKIT',
        taksitKurum: null,
        taksitTutar: null,
        posTerminaliId: null,
        komisyonTutar: null,
        valorTarihi: null,
        kasaId: null,
        bankaId: null,
        aciklama: ''
      }
    }
  }
)

const cariDegisti = () => {
  form.value.tutar = null
  if (form.value.cariId && seciliCari.value?.toplamAlacak) {
    form.value.tutar = seciliCari.value.toplamAlacak
  }
}

const seciliPos = computed(() => posSecenekleri.value.find((p) => p.id === form.value.posTerminaliId))

const komisyonHesapla = () => {
  if (form.value.odemeYontemi === 'KART' && form.value.posTerminaliId && form.value.tutar && seciliPos.value?.komisyonOrani) {
    form.value.komisyonTutar = Number((form.value.tutar * Number(seciliPos.value.komisyonOrani) / 100).toFixed(2))
  }
}

const posSecildi = () => {
  komisyonHesapla()
}

watch(
  () => form.value.tutar,
  () => komisyonHesapla()
)

const kaydet = async () => {
  if (!gecerli.value) return
  // Buton :loading ile kapansa da Enter/form yolları ve çok hızlı çift tıklama
  // atlayabiliyor; JS seviyesinde ikinci çağrıyı reddet.
  if (kaydediliyor.value) return
  kaydediliyor.value = true
  try {
    await tahsilatAPI.gir({
      cariId: form.value.cariId,
      tutar: form.value.tutar,
      odemeYontemi: form.value.odemeYontemi,
      taksitKurum: form.value.odemeYontemi === 'TAKSIT' ? form.value.taksitKurum : null,
      taksitTutar: form.value.odemeYontemi === 'TAKSIT' ? form.value.taksitTutar : null,
      posTerminaliId: form.value.odemeYontemi === 'KART' ? form.value.posTerminaliId : null,
      komisyonTutar: form.value.odemeYontemi === 'KART' ? form.value.komisyonTutar : null,
      valorTarihi: form.value.odemeYontemi === 'KART' && form.value.valorTarihi
        ? form.value.valorTarihi.toISOString().slice(0, 10) : null,
      kasaId: form.value.odemeYontemi === 'NAKIT' ? form.value.kasaId : null,
      bankaId: form.value.odemeYontemi === 'HAVALE' ? form.value.bankaId : null,
      aciklama: form.value.aciklama || null,
      hareketTarihi: form.value.hareketTarihi ? form.value.hareketTarihi.toISOString().slice(0, 10) : null
    }, idempotencyAnahtari)
    toastBildirim.basarili('Tahsilat kaydedildi')
    emit('kaydedildi')
    emit('update:visible', false)
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || 'Tahsilat kaydedilemedi')
    // Anahtar BURADA yenilenmez. Yenilense, kullanıcı "tekrar dene" dediğinde
    // sunucu isteği yeni görür ve mükerrer tahsilat oluşurdu. Sunucu hata
    // durumunda kilidi serbest bıraktığı için aynı anahtarla yeniden denemek
    // güvenlidir: işlem yarım kalmadıysa çalışır, tamamlandıysa reddedilir.
  } finally {
    kaydediliyor.value = false
  }
}
</script>

<style scoped>
.tahsilat-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.etki-bandi {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius-xl);
  background: var(--bg-secondary);
}
.etki-bandi.etki-pozitif {
  border-color: var(--success-border, color-mix(in srgb, var(--green-500) 40%, transparent));
  background: var(--success-soft, color-mix(in srgb, var(--green-500) 12%, transparent));
}
.etki-ikon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: var(--radius-lg);
  background: var(--success-soft, color-mix(in srgb, var(--green-500) 15%, transparent));
  color: var(--success, var(--green-500));
  font-size: var(--font-16);
  flex-shrink: 0;
}
.etki-icerik {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.etki-icerik strong {
  font-size: var(--font-md);
  color: var(--text-primary);
}
.etki-bakiye {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}
.etki-bakiye > i {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.etki-bakiye > strong {
  color: var(--success, var(--green-500));
}
.etki-durum {
  display: inline-flex;
  align-items: center;
  padding: 1px var(--space-3);
  border: 1px solid transparent;
  border-radius: var(--radius-pill);
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
}
.etki-durum--odenecek {
  background: var(--danger-soft);
  color: var(--danger-on-soft);
}
.etki-durum--tahsil {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.etki-durum--notr {
  background: var(--bg-muted);
  color: var(--text-muted);
  border-color: var(--border);
}
.form-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.form-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-md);
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.4px;
  color: var(--text-secondary);
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border);
}
.form-section-title i {
  color: var(--accent-text);
}
.form-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}
.w-full {
  width: 100%;
}
.alan-not {
  display: block;
  margin-top: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-muted);
  line-height: 1.4;
}
.yontem-btns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
@media (max-width: 480px) {
  .form-grid-2 {
    grid-template-columns: 1fr;
  }
}
.yontem-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 10px;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-md);
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
}
.yontem-btn:hover {
  border-color: var(--accent);
  color: var(--text-primary);
}
.yontem-btn.aktif {
  background: var(--accent-soft);
  border-color: var(--accent-text);
  /* --accent (marka tonu) 13px metinde AA vermiyordu (or. pembe palet 3.4:1);
     --accent-text tema tarafindan >=5:1 olacak sekilde turetilir. */
  color: var(--accent-text);
}
.taksit-panel {
  background: var(--bg-muted);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 12px;
}
.acik-faturalar {
  display: flex;
  flex-direction: column;
}
.acik-listesi {
  background: var(--bg-secondary);
  border-radius: var(--radius-lg);
  padding: 8px;
  max-height: 180px;
  overflow-y: auto;
}
.acik-satir {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border-bottom: 1px solid var(--border);
  font-size: var(--font-md);
}
.acik-satir:last-child {
  border-bottom: none;
}
.acik-bilgi {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.acik-bilgi span {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.acik-tutar {
  font-weight: 700;
  white-space: nowrap;
}
.acik-bos {
  text-align: center;
  color: var(--text-muted);
  padding: 16px;
  font-size: var(--font-md);
}
</style>
