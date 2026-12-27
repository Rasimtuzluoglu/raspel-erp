<template>
  <div class="cari-belgeler">
    <div class="cari-belge-baslik">
      <h4>
        <i
          class="pi pi-folder-open"
          aria-hidden="true"
        />
        {{ t('arsiv.cari_belgeler') }}
        <span
          v-if="liste.length"
          class="cari-belge-sayi"
        >{{ liste.length }}</span>
      </h4>
      <button
        type="button"
        class="cari-belge-yukle"
        @click="yukleAc"
      >
        <i
          class="pi pi-upload"
          aria-hidden="true"
        />
        <span>{{ t('arsiv.cari_yukle') }}</span>
      </button>
    </div>

    <div
      v-if="yukleniyor"
      class="cari-belge-durum"
      role="status"
    >
      <i
        class="pi pi-spin pi-spinner"
        aria-hidden="true"
      /> {{ t('arsiv.yukleniyor') }}
    </div>
    <p
      v-else-if="!liste.length"
      class="cari-belge-durum"
    >
      {{ t('arsiv.cari_yok') }}
    </p>
    <ul
      v-else
      class="cari-belge-liste"
    >
      <li
        v-for="b in liste"
        :key="b.id"
        class="cari-belge-satir"
      >
        <button
          type="button"
          class="cari-belge-ad"
          @click="detayAc(b.id)"
        >
          <i
            :class="dosyaIkon(b.dosyaAdi, b.mimeTipi)"
            aria-hidden="true"
          />
          <span>{{ b.dosyaAdi }}</span>
        </button>
        <Tag
          v-if="b.tur"
          severity="secondary"
          :value="t(`arsiv.tur_${b.tur}`)"
        />
        <Tag
          v-if="b.iliski"
          severity="info"
          :value="b.iliski"
        />
        <span
          v-if="b.arsivNo"
          class="cari-belge-meta"
        >{{ b.arsivNo }}</span>
        <span
          v-if="b.olusturmaTarihi"
          class="cari-belge-meta"
        >{{ formatDate(b.olusturmaTarihi) }}</span>
        <button
          type="button"
          class="cari-belge-goz"
          :aria-label="t('arsiv.belge_detay')"
          :title="t('arsiv.belge_detay')"
          @click="detayAc(b.id)"
        >
          <i
            class="pi pi-eye"
            aria-hidden="true"
          />
        </button>
      </li>
    </ul>

    <BelgeYukleDialog
      v-if="yukleDialog"
      v-model:visible="yukleDialog"
      :klasorler="klasorler"
      :etiketler="etiketler"
      :kullanicilar="kullanicilar"
      :departmanlar="departmanlar"
      :baslangic-baglantilar="baslangicBaglantilar"
      @yuklendi="yuklendi"
    />

    <BelgeDetayDialog
      v-if="detayDialog"
      v-model:visible="detayDialog"
      :belge-id="seciliBelgeId"
      :klasorler="klasorler"
      :etiketler="etiketler"
      :kullanicilar="kullanicilar"
      :departmanlar="departmanlar"
      :ben="ben"
      @guncellendi="belgeleriYukle"
      @arsivlendi="belgeleriYukle"
      @silindi="belgeleriYukle"
    />
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import BelgeYukleDialog from './BelgeYukleDialog.vue'
import BelgeDetayDialog from './BelgeDetayDialog.vue'
import { arsivAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatDate } from '../../utils/format.js'
import { dosyaIkon } from './arsivYardimci.js'

const props = defineProps({
  cariId: { type: [Number, String], default: null },
  cariAd: { type: String, default: '' }
})
const { t } = useI18n()
let toastBildirim
try {
  toastBildirim = useToastBildirim()
} catch {
  toastBildirim = { hata() {}, basarili() {}, uyari() {}, bilgi() {} }
}

const liste = ref([])
const yukleniyor = ref(false)
const yukleDialog = ref(false)
const detayDialog = ref(false)
const seciliBelgeId = ref(null)
const klasorler = ref([])
const etiketler = ref([])
const kullanicilar = ref([])
const departmanlar = ref([])
const ben = ref({})

const veriAl = (yanit) => {
  const veri = yanit?.data
  if (Array.isArray(veri)) return veri
  if (Array.isArray(veri?.belgeler)) return veri.belgeler
  if (Array.isArray(veri?.content)) return veri.content
  if (veri && typeof veri === 'object') {
    return Object.entries(veri).map(([anahtar, deger]) => {
      if (deger && typeof deger === 'object') return { id: deger.id ?? anahtar, ...deger }
      return { id: anahtar, dosyaAdi: String(deger) }
    })
  }
  return []
}

const baslangicBaglantilar = computed(() =>
  props.cariId != null ? [{ varlikTuru: 'CARI_HESAP', varlikId: props.cariId }] : []
)

const belgeleriYukle = async () => {
  if (props.cariId == null) {
    liste.value = []
    return
  }
  yukleniyor.value = true
  try {
    if (!arsivAPI?.cariBelgeler) {
      liste.value = []
      return
    }
    liste.value = veriAl(await arsivAPI.cariBelgeler(props.cariId))
  } catch (err) {
    liste.value = []
    const apiYok = String(err?.message || '').includes('arsivAPI')
    if (!apiYok) {
      toastBildirim.hata(err?.response?.data?.message || t('arsiv.cari_yuklenemedi'))
    }
  } finally {
    yukleniyor.value = false
  }
}

const varliklariYukle = async (hepsi = false) => {
  try {
    const isler = []
    if (hepsi || !klasorler.value.length) isler.push(arsivAPI.klasorler().then((r) => { klasorler.value = veriAl(r) }))
    if (hepsi || !etiketler.value.length) isler.push(arsivAPI.etiketler().then((r) => { etiketler.value = veriAl(r) }))
    if (hepsi || !kullanicilar.value.length) isler.push(arsivAPI.kullanicilar().then((r) => { kullanicilar.value = veriAl(r) }))
    if (hepsi || !departmanlar.value.length) isler.push(arsivAPI.departmanlar().then((r) => { departmanlar.value = veriAl(r) }))
    if (hepsi || !ben.value || !Object.keys(ben.value).length) {
      isler.push(arsivAPI.ben().then((r) => { ben.value = r?.data || {} }))
    }
    await Promise.allSettled(isler)
  } catch {
    /* api yoksa yoksay */
  }
}

const yukleAc = async () => {
  yukleDialog.value = true
  await varliklariYukle(true)
}

const yuklendi = async () => {
  await belgeleriYukle()
}

const detayAc = async (id) => {
  seciliBelgeId.value = id
  detayDialog.value = true
  await varliklariYukle(false)
}

watch(
  () => props.cariId,
  () => {
    belgeleriYukle()
  },
  { immediate: true }
)

defineExpose({
  liste,
  belgeleriYukle,
  yukleAc,
  detayAc,
  baslangicBaglantilar,
  yukleDialog,
  detayDialog,
  seciliBelgeId,
  klasorler
})
</script>

<style scoped>
.cari-belgeler {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin-top: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px solid var(--border);
}
.cari-belge-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}
.cari-belge-baslik h4 {
  margin: 0;
  font-size: var(--font-lg);
  display: flex;
  align-items: center;
  gap: var(--space-2);
}
.cari-belge-baslik h4 i {
  color: var(--accent-text);
}
.cari-belge-sayi {
  font-size: var(--font-xs);
  color: var(--text-muted);
  background: var(--bg-muted);
  border-radius: var(--radius-pill);
  padding: 0 var(--space-2);
}
.cari-belge-yukle,
.cari-belge-goz {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: 34px;
  padding: 0 var(--space-3);
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-primary);
  font-size: var(--font-sm);
  cursor: pointer;
}
.cari-belge-yukle:hover,
.cari-belge-goz:hover {
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.cari-belge-goz {
  padding: 0 var(--space-2);
}
.cari-belge-durum {
  margin: 0;
  padding: var(--space-5);
  text-align: center;
  color: var(--text-muted);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  font-size: var(--font-sm);
}
.cari-belge-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.cari-belge-satir {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-card);
}
.cari-belge-ad {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex: 1;
  min-width: 160px;
  border: none;
  background: transparent;
  padding: 0;
  color: var(--text-primary);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  text-align: left;
  cursor: pointer;
  word-break: break-word;
}
.cari-belge-ad i {
  color: var(--accent-text);
}
.cari-belge-ad:hover span {
  text-decoration: underline;
}
.cari-belge-meta {
  font-size: var(--font-xs);
  color: var(--text-muted);
}
</style>
