<template>
  <div class="yasal-bolum">
    <div class="hero-card">
      <div class="hero-icon">
        <i :class="heroIcon" />
      </div>
      <div class="hero-text">
        <h2>{{ heroBaslik }}</h2>
        <p>{{ sonGuncelleme }}</p>
      </div>
      <div class="search-box">
        <IconField class="w-full">
          <InputIcon class="pi pi-search" />
          <InputText
            v-model="aramaMetni"
            :placeholder="aramaPlaceholder"
            class="w-full search-input"
          />
        </IconField>
      </div>
    </div>

    <div class="layout-grid">
      <div class="toc-card">
        <h3><i class="pi pi-list" /> {{ icindekiler }}</h3>
        <nav class="toc-nav">
          <!-- Icindekiler de TUM maddeler uzerinden numaralanir; eslesmeyen
               yalnizca gizlenir. Aksi halde filtre sirasinda icindekiler
               numarasi kart numarasiyla uyusmazdi. -->
          <a
            v-for="(s, idx) in maddeler"
            :key="s.id"
            :href="`#section-${kod}-${s.id}`"
            class="toc-item"
            :class="{ active: aktifSecim === s.id, 'arama-disi': !aramaEslesiyor(s) }"
            @click="aktifSecim = s.id"
          >
            <span class="toc-num">{{ idx + 1 }}</span>
            <span class="toc-title">{{ s.baslik }}</span>
          </a>
        </nav>
      </div>

      <div class="content-cards">
        <div
          v-if="filtrelenmisMadde.length === 0"
          class="no-results"
        >
          <i class="pi pi-filter-slash" />
          <h4>{{ bulunamadi }}</h4>
          <Button
            :label="filtreTemizle"
            icon="pi pi-refresh"
            class="p-button-text"
            @click="aramaMetni = ''"
          />
        </div>

        <div
          v-for="(s, idx) in maddeler"
          :id="`section-${kod}-${s.id}`"
          :key="s.id"
          class="madde-card"
          :class="{ highlighted: aktifSecim === s.id, 'arama-disi': !aramaEslesiyor(s) }"
        >
          <div class="card-header">
            <div
              class="icon-badge"
              :style="{ background: s.iconBg, color: s.iconColor }"
            >
              <i :class="s.icon" />
            </div>
            <div class="title-wrap">
              <span class="card-tag">{{ s.kategori }}</span>
              <h3>{{ idx + 1 }}. {{ s.baslik }}</h3>
            </div>
          </div>
          <p class="card-text">
            {{ s.icerik }}
          </p>
          <div
            v-if="s.ipucu"
            class="card-tip"
          >
            <i class="pi pi-info-circle" />
            <span>{{ s.ipucu }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  /** Bölüm kodu: anchor id çakışmasını önler (kullanim | gizlilik). */
  kod: { type: String, required: true },
  maddeler: { type: Array, required: true },
  heroBaslik: { type: String, default: '' },
  sonGuncelleme: { type: String, default: '' },
  aramaPlaceholder: { type: String, default: '' },
  icindekiler: { type: String, default: '' },
  bulunamadi: { type: String, default: '' },
  filtreTemizle: { type: String, default: '' },
  heroIcon: { type: String, default: 'pi pi-file-check' }
})

const aramaMetni = ref('')
const aktifSecim = ref(1)

const filtrelenmisMadde = computed(() => {
  if (!aramaMetni.value.trim()) return props.maddeler
  const query = aramaMetni.value.toLowerCase()
  return props.maddeler.filter(
    (m) =>
      m.baslik.toLowerCase().includes(query) ||
      m.icerik.toLowerCase().includes(query) ||
      m.kategori.toLowerCase().includes(query)
  )
})

/**
 * Maddenin arama sorgusuyla eslesip eslesmedigi (ekran filtresi).
 *
 * NEDEN AYRI: icerik HER ZAMAN tum maddelerle render edilir, eslesmeyenler
 * yalnizca CSS ile (`.arama-disi`) gizlenir. Boylece yazdirmada (`@media
 * print`) arama filtresi yok sayilip BELGENIN TAMAMI basilir; ekranda kalmis
 * bir arama yuzunden hukuki metinden madde eksik cikmaz.
 */
const aramaEslesiyor = (m) => {
  const query = aramaMetni.value.trim().toLowerCase()
  if (!query) return true
  return (
    m.baslik.toLowerCase().includes(query) ||
    m.icerik.toLowerCase().includes(query) ||
    m.kategori.toLowerCase().includes(query)
  )
}
</script>

<style scoped>
.hero-card {
  background: var(--accent-soft);
  border: 1px solid var(--accent-border);
  border-radius: var(--radius-panel);
  padding: 1.5rem 2rem;
  margin-bottom: 2rem;
  display: flex;
  align-items: center;
  gap: 1.5rem;
  flex-wrap: wrap;
}
.hero-icon {
  width: 56px;
  height: 56px;
  border-radius: var(--radius-xl);
  background: var(--accent);
  color: var(--accent-contrast);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-26);
  flex-shrink: 0;
  box-shadow: 0 4px 12px var(--accent-border);
}
.hero-text {
  flex: 1;
  min-width: 250px;
}
.hero-text h2 {
  margin: 0 0 4px;
  font-size: var(--font-r-1350);
  font-weight: 700;
  color: var(--text-primary);
}
.hero-text p {
  margin: 0;
  font-size: var(--font-r-0850);
  color: var(--text-secondary);
}
.search-box {
  width: 320px;
}
.search-input {
  border-radius: var(--radius-lg);
}
.layout-grid {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 1.75rem;
}
@media (max-width: 900px) {
  .layout-grid {
    grid-template-columns: 1fr;
  }
}
.toc-card {
  background: var(--bg-card, var(--slate-800));
  border: 1px solid var(--border, color-mix(in srgb, var(--white) 10%, transparent));
  border-radius: var(--radius-14);
  padding: 1.25rem;
  height: fit-content;
  position: sticky;
  top: 1.5rem;
}
.toc-card h3 {
  font-size: var(--font-r-1000);
  margin: 0 0 1rem;
  color: var(--text-primary);
  display: flex;
  align-items: center;
  gap: 8px;
}
.toc-nav {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.toc-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-radius: var(--radius-md);
  text-decoration: none;
  color: var(--text-secondary);
  font-size: var(--font-r-0850);
  font-weight: 500;
  transition: all 0.2s;
}
.toc-item:hover {
  background: var(--accent-soft);
  color: var(--text-primary);
}
.toc-item.active {
  background: var(--accent);
  color: var(--accent-contrast, var(--teal-975));
}
.toc-item.arama-disi {
  display: none;
}
.toc-num {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: color-mix(in srgb, var(--white) 15%, transparent);
  font-size: var(--font-r-0750);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
}
.toc-title {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.content-cards {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}
.madde-card {
  background: var(--bg-card, var(--slate-800));
  border: 1px solid var(--border, color-mix(in srgb, var(--white) 10%, transparent));
  border-radius: var(--radius-14);
  padding: 1.5rem;
  transition: all 0.25s;
}
.madde-card:hover {
  border-color: var(--accent-border);
  transform: translateY(-2px);
  box-shadow: 0 6px 20px color-mix(in srgb, var(--black) 15%, transparent);
}
.madde-card.highlighted {
  border-color: var(--accent);
}
/* Arama filtresi YALNIZCA ekranda gizler (bkz. `aramaEslesiyor`): yazdirmada
   tum maddeler basilir. */
.madde-card.arama-disi {
  display: none;
}
.card-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 1rem;
}
.icon-badge {
  width: 42px;
  height: 42px;
  border-radius: var(--radius-lg);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-r-1200);
  flex-shrink: 0;
}
.title-wrap h3 {
  margin: 2px 0 0;
  font-size: var(--font-r-1100);
  font-weight: 600;
  color: var(--text-primary);
}
.card-tag {
  font-size: var(--font-xs);
  font-weight: 700;
  text-transform: uppercase;
  color: var(--text-muted, var(--slate-400));
  letter-spacing: 0.5px;
}
.card-text {
  font-size: var(--font-r-0920);
  line-height: 1.65;
  color: var(--text-secondary);
  margin: 0 0 1rem;
}
.card-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--accent-soft);
  border: 1px solid var(--accent-soft-strong);
  border-radius: var(--radius-md);
  padding: 8px 12px;
  font-size: var(--font-r-0820);
  color: var(--accent-text);
}
.no-results {
  text-align: center;
  padding: 3rem;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-14);
  color: var(--text-secondary);
}
.no-results i {
  font-size: var(--font-r-3000);
  margin-bottom: 1rem;
  opacity: 0.5;
}
.w-full {
  width: 100% !important;
}
/* ---------------------------------------------------------------------------
   YAZDIRMA DUZENI
   Ekran koyu tema olabilir; kagit her zaman acik zeminli. Metin tema
   rengiyle birakilirsa beyaz kagitta gorunmez ("bos sayfa") olur. Tum renkler
   `--print-*` token'larindan gelir (bkz. app.css).
   --------------------------------------------------------------------------- */
@media print {
  /* Arayuz kabugu: hero (arama kutusu dahil) ve icindekiler kagida gitmez. */
  .hero-card,
  .toc-card,
  .search-box {
    display: none !important;
  }
  .layout-grid {
    display: block !important;
  }
  .content-cards {
    gap: 0 !important;
  }
  .yasal-bolum,
  .yasal-bolum * {
    box-shadow: none !important;
    animation: none !important;
    transition: none !important;
  }

  /* Madde karti: siyah metin / beyaz zemin, ince cerceve, golgesiz.
     Kart bolunmez; basligi ile icerigi ayrilmaz. */
  .madde-card {
    background: var(--print-bg) !important;
    color: var(--print-text) !important;
    border: 1px solid var(--print-border) !important;
    border-radius: 0 !important;
    padding: var(--space-5) !important;
    margin: 0 0 var(--space-5) !important;
    transform: none !important;
    break-inside: avoid;
    page-break-inside: avoid;
  }
  /* Ekrandaki arama filtresi kagida tasinmaz: tam belge basilir. */
  .madde-card.arama-disi {
    display: block !important;
  }
  .card-header {
    break-after: avoid;
    page-break-after: avoid;
  }
  .madde-card h3 {
    color: var(--print-text) !important;
    break-after: avoid;
    page-break-after: avoid;
  }
  .card-text {
    color: var(--print-text) !important;
  }
  .card-tag {
    color: var(--print-muted) !important;
  }
  /* Ikon rozetlerinin renkli dolgusu kagida tasinmaz (murekkep tasarrufu). */
  .icon-badge {
    background: none !important;
    color: var(--print-muted) !important;
  }
  .card-tip {
    background: transparent !important;
    border: 1px solid var(--print-border) !important;
    color: var(--print-text) !important;
  }
  /* Baglantilar kagitta ayirt edilebilsin. */
  .yasal-bolum a {
    color: var(--print-text) !important;
    text-decoration: underline !important;
  }
  /* "Sonuc bulunamadi" kutusu kagida gitmez: yazdirmada tum maddeler basilir. */
  .no-results {
    display: none !important;
  }
}
</style>
