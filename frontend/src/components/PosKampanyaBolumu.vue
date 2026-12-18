<template>
  <div
    v-if="gorunur"
    class="kampanya-bolumu"
    role="group"
    :aria-label="t('hizliSatis.kampanyalar')"
  >
    <div class="kampanya-giris-grid">
      <div class="kampanya-alan">
        <label
          class="kampanya-alan-etiket"
          :for="kuponGirdiId"
        >{{ t('hizliSatis.kuponKodu') }}</label>
        <div class="kampanya-giris-satir">
          <input
            :id="kuponGirdiId"
            :value="kuponKodu"
            type="text"
            class="kampanya-girdi"
            :placeholder="t('hizliSatis.kuponKodu')"
            maxlength="50"
            autocomplete="off"
            autocapitalize="characters"
            spellcheck="false"
            enterkeyhint="done"
            :aria-describedby="kuponDurumMetni ? kuponDurumId : undefined"
            @input="$emit('update:kuponKodu', $event.target.value)"
            @keydown.enter.prevent="$emit('kupon-uygula')"
          >
          <button
            v-if="kuponKodu"
            type="button"
            class="kampanya-temizle-btn"
            :title="t('hizliSatis.kuponTemizle')"
            :aria-label="t('hizliSatis.kuponTemizle')"
            @click="$emit('kupon-temizle')"
          >
            <i
              class="pi pi-times"
              aria-hidden="true"
            />
          </button>
          <button
            type="button"
            class="kampanya-uygula-btn"
            @click="$emit('kupon-uygula')"
          >
            {{ t('hizliSatis.kuponUygula') }}
          </button>
        </div>
        <small
          v-if="kuponDurumMetni"
          :id="kuponDurumId"
          class="kampanya-durum"
          :class="'durum-' + kuponDurum.seviye"
          role="status"
        >{{ kuponDurumMetni }}</small>
      </div>

      <div class="kampanya-alan">
        <label
          class="kampanya-alan-etiket"
          :for="hediyeGirdiId"
        >{{ t('hizliSatis.hediyeCekiKodu') }}</label>
        <div class="kampanya-giris-satir">
          <input
            :id="hediyeGirdiId"
            :value="hediyeCekiKodu"
            type="text"
            class="kampanya-girdi"
            :placeholder="t('hizliSatis.hediyeCekiKodu')"
            maxlength="50"
            autocomplete="off"
            autocapitalize="characters"
            spellcheck="false"
            enterkeyhint="done"
            :aria-describedby="hediyeDurumMetni ? hediyeDurumId : undefined"
            @input="$emit('update:hediyeCekiKodu', $event.target.value)"
            @keydown.enter.prevent="$emit('hediye-ceki-uygula')"
          >
          <button
            v-if="hediyeCekiKodu"
            type="button"
            class="kampanya-temizle-btn"
            :title="t('hizliSatis.hediyeCekiTemizle')"
            :aria-label="t('hizliSatis.hediyeCekiTemizle')"
            @click="$emit('hediye-ceki-temizle')"
          >
            <i
              class="pi pi-times"
              aria-hidden="true"
            />
          </button>
          <button
            type="button"
            class="kampanya-uygula-btn"
            @click="$emit('hediye-ceki-uygula')"
          >
            {{ t('hizliSatis.hediyeCekiUygula') }}
          </button>
        </div>
        <small
          v-if="hediyeDurumMetni"
          :id="hediyeDurumId"
          class="kampanya-durum"
          :class="'durum-' + hediyeDurum.seviye"
          role="status"
        >{{ hediyeDurumMetni }}</small>
        <small
          v-if="hediyeKalanBakiye != null"
          class="kampanya-durum durum-bilgi"
        >{{ t('hizliSatis.hediyeCekiKalanBakiye', { tutar: formatCurrency(hediyeKalanBakiye) }) }}</small>
      </div>
    </div>

    <ul
      v-if="kampanyalar.length"
      class="kampanya-liste"
      :aria-label="t('hizliSatis.kampanyalar')"
    >
      <li
        v-for="k in kampanyalar"
        :key="k.id ?? k.ad"
        class="kampanya-satir"
      >
        <i
          class="pi pi-tag"
          aria-hidden="true"
        />
        <span class="kampanya-satir-ad">{{ k.ad }}</span>
        <strong class="kampanya-satir-tutar">-{{ formatCurrency(k.indirimTutari) }}</strong>
      </li>
    </ul>

    <small
      v-else-if="onizlemeDurumu === 'yukleniyor' && !genelUyari"
      class="kampanya-durum durum-bilgi"
      role="status"
    >{{ t('hizliSatis.onizlemeYukleniyor') }}</small>

    <p
      v-if="genelUyari"
      class="kampanya-genel-uyari"
      role="alert"
    >
      <i
        class="pi pi-exclamation-triangle"
        aria-hidden="true"
      />
      {{ genelUyari }}
    </p>
  </div>
</template>

<script>
// Modul kapsaminda sayac: her ornege benzersiz input id'si verir.
let kampanyaGirdiSayaci = 0
</script>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatCurrency } from '../utils/format.js'

const props = defineProps({
  gorunur: { type: Boolean, default: true },
  kuponKodu: { type: String, default: '' },
  hediyeCekiKodu: { type: String, default: '' },
  kampanyalar: { type: Array, default: () => [] },
  kuponSonuc: { type: Object, default: null },
  hediyeCekiSonuc: { type: Object, default: null },
  onizlemeDurumu: { type: String, default: 'bos' }
})

defineEmits([
  'update:kuponKodu',
  'update:hediyeCekiKodu',
  'kupon-uygula',
  'kupon-temizle',
  'hediye-ceki-uygula',
  'hediye-ceki-temizle'
])

const { t } = useI18n()

const sira = (kampanyaGirdiSayaci += 1)
const kuponGirdiId = `pos-kupon-${sira}`
const hediyeGirdiId = `pos-hediye-ceki-${sira}`
const kuponDurumId = `pos-kupon-durum-${sira}`
const hediyeDurumId = `pos-hediye-ceki-durum-${sira}`

const normalize = (v) => String(v ?? '').trim().toUpperCase()
const kuponVar = computed(() => Boolean(normalize(props.kuponKodu)))
const hediyeVar = computed(() => Boolean(normalize(props.hediyeCekiKodu)))

const kuponDurum = computed(() => {
  const kod = normalize(props.kuponKodu)
  if (!kod) return null
  if (props.onizlemeDurumu === 'cevrimdisi') {
    return { metin: t('hizliSatis.cevrimdisiKampanyaYok'), seviye: 'uyari' }
  }
  if (props.onizlemeDurumu === 'hata') {
    return { metin: t('hizliSatis.onizlemeHatasi'), seviye: 'hata' }
  }
  const s = props.kuponSonuc
  if (!s) return null
  // Eski (gecersiz kilinmis) onizlemenin sonucu yeni kod icin gosterilmesin.
  if (s.kod && normalize(s.kod) !== kod) return null
  if (!s.gecerli) return { metin: t('hizliSatis.kuponGecersiz'), seviye: 'hata' }
  if (!s.uygulandi) return { metin: t('hizliSatis.kuponUygulanamadi'), seviye: 'uyari' }
  return { metin: t('hizliSatis.kuponUygulandi'), seviye: 'basari' }
})

const hediyeDurum = computed(() => {
  const kod = normalize(props.hediyeCekiKodu)
  if (!kod) return null
  if (props.onizlemeDurumu === 'cevrimdisi') {
    return { metin: t('hizliSatis.cevrimdisiKampanyaYok'), seviye: 'uyari' }
  }
  if (props.onizlemeDurumu === 'hata') {
    return { metin: t('hizliSatis.onizlemeHatasi'), seviye: 'hata' }
  }
  const s = props.hediyeCekiSonuc
  if (!s) return null
  if (s.kod && normalize(s.kod) !== kod) return null
  if (!s.gecerli) return { metin: t('hizliSatis.hediyeCekiGecersiz'), seviye: 'hata' }
  const tutar = Number(s.kullanilacakTutar) || 0
  if (tutar <= 0) return { metin: t('hizliSatis.hediyeCekiUygulanamadi'), seviye: 'uyari' }
  return {
    metin: t('hizliSatis.hediyeCekiKullanilacak', { tutar: formatCurrency(tutar) }),
    seviye: 'basari'
  }
})

const kuponDurumMetni = computed(() => kuponDurum.value?.metin || '')
const hediyeDurumMetni = computed(() => hediyeDurum.value?.metin || '')

const hediyeKalanBakiye = computed(() => {
  const s = props.hediyeCekiSonuc
  if (!s || !hediyeDurum.value || hediyeDurum.value.seviye !== 'basari') return null
  if (s.kalanBakiye == null) return null
  const kalan = Number(s.kalanBakiye)
  return Number.isFinite(kalan) ? kalan : null
})

const genelUyari = computed(() => {
  if (props.onizlemeDurumu === 'cevrimdisi' && !kuponVar.value && !hediyeVar.value) {
    return t('hizliSatis.cevrimdisiKampanyaYok')
  }
  if (props.onizlemeDurumu === 'hata' && !kuponVar.value && !hediyeVar.value) {
    return t('hizliSatis.onizlemeHatasi')
  }
  return ''
})
</script>

<style scoped>
.kampanya-bolumu {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-3) 0;
  min-width: 0;
}
.kampanya-giris-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
.kampanya-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.kampanya-alan-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.kampanya-giris-satir {
  display: flex;
  align-items: stretch;
  gap: var(--space-2);
  min-width: 0;
}
.kampanya-girdi {
  flex: 1 1 auto;
  min-width: 0;
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-primary);
  color: var(--text-primary);
  font-size: var(--font-sm);
  text-transform: uppercase;
}
.kampanya-girdi::placeholder {
  color: var(--text-muted);
  text-transform: none;
}
.kampanya-girdi:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.kampanya-uygula-btn,
.kampanya-temizle-btn {
  flex: 0 0 auto;
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  cursor: pointer;
  white-space: nowrap;
}
.kampanya-uygula-btn:hover,
.kampanya-temizle-btn:hover {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}
.kampanya-temizle-btn {
  min-width: var(--dokunma-hedef);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0;
}
.kampanya-uygula-btn:focus-visible,
.kampanya-temizle-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}
.kampanya-durum {
  font-size: var(--font-xs);
  line-height: 1.4;
  overflow-wrap: anywhere;
}
.durum-basari {
  color: var(--success-text);
  font-weight: var(--weight-semibold);
}
.durum-uyari {
  color: var(--warning-text);
  font-weight: var(--weight-semibold);
}
.durum-hata {
  color: var(--danger-text);
  font-weight: var(--weight-semibold);
}
.durum-bilgi {
  color: var(--text-muted);
}
.kampanya-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.kampanya-satir {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  max-width: 100%;
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-sm);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}
.kampanya-satir-ad {
  min-width: 0;
  overflow-wrap: anywhere;
}
.kampanya-satir-tutar {
  flex: 0 0 auto;
  color: var(--success-text);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.kampanya-genel-uyari {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-text);
  font-size: var(--font-xs);
  line-height: 1.4;
}
@media (max-width: 520px) {
  .kampanya-giris-grid {
    grid-template-columns: 1fr;
  }
}
</style>
