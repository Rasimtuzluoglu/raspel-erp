<template>
  <div class="saha-takip-sayfasi">
    <PageHeader
      :title="t('sahaTakip.baslik')"
      :description="t('sahaTakip.aciklama')"
      icon="pi pi-map"
    >
      <template #actions>
        <div class="saha-takip-araclar">
          <div
            class="saha-takip-guncelleme"
            role="status"
            aria-live="polite"
            data-test="saha-takip-son-guncelleme"
          >
            <span>{{ sonGuncellemeMetni }}</span>
            <span class="saha-takip-oto">{{ t('sahaTakip.otomatikYenileme', { sn: YENILEME_SN }) }}</span>
          </div>
          <Button
            data-test="saha-takip-yenile"
            :label="t('common.refresh')"
            icon="pi pi-refresh"
            class="p-button-outlined saha-takip-yenile-buton"
            :loading="yukleniyor"
            @click="yenile"
          />
        </div>
      </template>
    </PageHeader>

    <div class="saha-takip-duzen">
      <!-- Personel listesi (haritanın erişilebilir alternatifi) -->
      <section
        class="saha-takip-liste-kart"
        :aria-label="t('sahaTakip.listeAria')"
      >
        <div class="saha-takip-liste-ust">
          <div class="saha-takip-liste-baslik-satir">
            <h2 class="saha-takip-liste-baslik">
              <i
                class="pi pi-users"
                aria-hidden="true"
              />
              {{ t('sahaTakip.ekip') }}
            </h2>
            <span
              v-if="personeller.length"
              class="saha-takip-sayi"
              data-test="saha-takip-sayi"
            >{{ filtreliKayitlar.length }} / {{ personeller.length }}</span>
          </div>

          <div class="saha-takip-arama">
            <i
              class="pi pi-search saha-takip-arama-ikon"
              aria-hidden="true"
            />
            <input
              v-model="arama"
              type="search"
              class="saha-takip-arama-girdi"
              data-test="saha-takip-arama"
              :aria-label="t('sahaTakip.aramaEtiketi')"
              :placeholder="t('sahaTakip.aramaPlaceholder')"
            >
          </div>

          <div
            class="saha-takip-filtreler"
            role="group"
            :aria-label="t('sahaTakip.filtreEtiketi')"
          >
            <button
              v-for="filtre in filtreSecenekleri"
              :key="filtre.deger"
              type="button"
              class="saha-takip-filtre"
              :class="{ 'saha-takip-filtre--aktif': durumFiltresi === filtre.deger }"
              :aria-pressed="durumFiltresi === filtre.deger"
              :data-test="`saha-takip-filtre-${filtre.deger}`"
              @click="durumFiltresi = filtre.deger"
            >
              {{ filtre.etiket }}
            </button>
          </div>
        </div>

        <div class="saha-takip-liste-alani">
          <p
            v-if="hata && personeller.length"
            class="saha-takip-uyari"
            role="alert"
            data-test="saha-takip-uyari"
          >
            <i
              class="pi pi-exclamation-triangle"
              aria-hidden="true"
            />
            <span>{{ t('sahaTakip.guncellenemedi') }}</span>
            <button
              type="button"
              class="saha-takip-baglanti"
              @click="yenile"
            >
              {{ t('common.tekrarDene') }}
            </button>
          </p>

          <div
            v-if="hata && !personeller.length"
            class="saha-takip-hata"
            role="alert"
            data-test="saha-takip-hata"
          >
            <i
              class="pi pi-exclamation-circle"
              aria-hidden="true"
            />
            <p class="saha-takip-hata-metin">
              {{ t('sahaTakip.yuklenemedi') }}
            </p>
            <Button
              :label="t('common.tekrarDene')"
              icon="pi pi-refresh"
              class="p-button-outlined"
              data-test="saha-takip-tekrar"
              @click="yenile"
            />
          </div>

          <div
            v-else-if="yukleniyor && !ilkYuklemeTamam"
            class="saha-takip-iskelet"
            role="status"
            data-test="saha-takip-yukleniyor"
            :aria-label="t('sahaTakip.yukleniyor')"
          >
            <span
              v-for="n in 4"
              :key="`iskelet-${n}`"
              class="saha-takip-iskelet-kart"
              aria-hidden="true"
            />
          </div>

          <EmptyState
            v-else-if="!personeller.length"
            icon="pi pi-users"
            :message="t('sahaTakip.kimseYok')"
          />

          <div
            v-else-if="!filtreliKayitlar.length"
            class="saha-takip-bos-filtre"
            data-test="saha-takip-filtre-bos"
          >
            <p>{{ t('sahaTakip.filtreSonucYok') }}</p>
            <button
              type="button"
              class="saha-takip-baglanti"
              @click="filtreTemizle"
            >
              {{ t('sahaTakip.filtreTemizle') }}
            </button>
          </div>

          <ul
            v-else
            class="saha-takip-liste"
            :aria-label="t('sahaTakip.listeAria')"
            data-test="saha-takip-liste"
          >
            <li
              v-for="kayit in filtreliKayitlar"
              :key="kayit.id"
            >
              <button
                type="button"
                class="saha-takip-kart"
                :class="{ 'saha-takip-kart--secili': seciliId === kayit.id }"
                :aria-pressed="seciliId === kayit.id"
                data-test="saha-takip-kart"
                @click="secimYap(kayit.id)"
              >
                <span class="saha-takip-kart-ust">
                  <span class="saha-takip-ad">{{ kayit.adSoyad || '-' }}</span>
                  <span
                    class="saha-takip-durum"
                    :class="`saha-takip-durum--${kayit.durum}`"
                    data-test="saha-takip-kart-durum"
                  >
                    <span
                      class="saha-takip-durum-nokta"
                      aria-hidden="true"
                    />
                    {{ kayit.durumEtiketi }}
                  </span>
                </span>

                <span class="saha-takip-kart-meta">
                  <span class="saha-takip-rozet">
                    <i
                      :class="kayit.aracPlaka ? 'pi pi-car' : 'pi pi-user'"
                      aria-hidden="true"
                    />
                    {{ kayit.rozetMetni }}
                  </span>
                  <span
                    v-if="kayit.telefon"
                    class="saha-takip-telefon"
                  >
                    <i
                      class="pi pi-phone"
                      aria-hidden="true"
                    />
                    {{ kayit.telefon }}
                  </span>
                </span>

                <span class="saha-takip-kart-zaman">
                  <i
                    class="pi pi-clock"
                    aria-hidden="true"
                  />
                  {{ kayit.sonKonum && kayit.guncellemeMetni ? kayit.guncellemeMetni : t('sahaTakip.sonKonumYok') }}
                </span>

                <span
                  v-if="kayit.aktifTeslimat"
                  class="saha-takip-teslimat"
                  data-test="saha-takip-kart-teslimat"
                >
                  <span class="saha-takip-teslimat-baslik">{{ t('sahaTakip.teslimatEtiket') }}</span>
                  <span class="saha-takip-teslimat-satir">
                    <strong>{{ kayit.aktifTeslimat.faturaNumarasi || '-' }}</strong>
                    <span class="saha-takip-teslimat-durum">{{ teslimatDurumEtiketi(kayit.aktifTeslimat.durum) }}</span>
                  </span>
                  <span
                    v-if="kayit.aktifTeslimat.musteriAdi"
                    class="saha-takip-teslimat-musteri"
                  >{{ kayit.aktifTeslimat.musteriAdi }}</span>
                </span>
              </button>
            </li>
          </ul>
        </div>
      </section>

      <!-- Harita -->
      <section
        class="saha-takip-harita-kart"
        :aria-label="t('sahaTakip.haritaAria')"
      >
        <SahaHarita
          :noktalar="haritaNoktalari"
          :secili-id="seciliId"
          @sec="haritadanSecim"
        />
        <div
          v-if="haritaMesaji"
          class="saha-takip-harita-katman"
          role="status"
          data-test="saha-takip-harita-durum"
        >
          <i
            v-if="haritaYukleniyorMu"
            class="pi pi-spin pi-spinner"
            aria-hidden="true"
          />
          <i
            v-else
            class="pi pi-map-marker"
            aria-hidden="true"
          />
          <span>{{ haritaMesaji }}</span>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, defineAsyncComponent, onMounted, onUnmounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { sahaAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { SAHA_DURUMLARI, durumHesapla, gecerliKonumMu, gecenSureMetni } from '../utils/sahaTakip.js'
import PageHeader from '../components/PageHeader.vue'
import EmptyState from '../components/EmptyState.vue'

const SahaHarita = defineAsyncComponent(() => import('../components/saha/SahaHarita.vue'))

const { t, locale } = useI18n()

const YENILEME_MS = 12_000
const YENILEME_SN = YENILEME_MS / 1000
const SAAT_TIK_MS = 20_000

const DURUM_ETIKET_ANAHTARLARI = {
  [SAHA_DURUMLARI.HAREKET]: 'sahaTakip.durumHareket',
  [SAHA_DURUMLARI.DURDU]: 'sahaTakip.durumDurdu',
  [SAHA_DURUMLARI.SINYAL_YOK]: 'sahaTakip.durumSinyalYok',
  [SAHA_DURUMLARI.KONUM_YOK]: 'sahaTakip.durumKonumYok'
}

const TESLIMAT_DURUM_ANAHTARLARI = {
  BEKLEMEDE: 'sahaTakip.teslimatBeklemede',
  YOLDA: 'sahaTakip.teslimatYolda',
  TESLIM_EDILDI: 'sahaTakip.teslimatTeslimEdildi',
  IPTAL: 'sahaTakip.teslimatIptal'
}

const personeller = ref([])
const yukleniyor = ref(false)
const ilkYuklemeTamam = ref(false)
const hata = ref(false)
const sonGuncelleme = ref(null)
const simdi = ref(Date.now())
const arama = ref('')
const durumFiltresi = ref('tumu')
const seciliId = ref(null)

let yenilemeZamanlayici = null
let saatZamanlayici = null
let istekSuruyor = false

const gorunurMu = () => typeof document === 'undefined' || document.visibilityState === 'visible'

const rolEtiketi = (rol) => {
  const kod = String(rol || '').toUpperCase()
  if (kod === 'SOFOR' || kod === 'DRIVER') return t('sahaTakip.rolSofor')
  if (kod === 'SAHA') return t('sahaTakip.rolSaha')
  return rol ? String(rol) : t('sahaTakip.rolPersonel')
}

const teslimatDurumEtiketi = (durum) => {
  const anahtar = TESLIMAT_DURUM_ANAHTARLARI[durum]
  return anahtar ? t(anahtar) : durum || ''
}

const yukle = async ({ sessiz = false } = {}) => {
  if (istekSuruyor) return
  istekSuruyor = true
  if (!sessiz) yukleniyor.value = true
  try {
    const yanit = await sahaAPI.konumlar()
    personeller.value = unwrapList(yanit).filter((p) => p && typeof p === 'object')
    sonGuncelleme.value = new Date()
    hata.value = false
  } catch {
    // Eski veriyi koru; kullanıcıya hata durumu gösterilir.
    hata.value = true
  } finally {
    istekSuruyor = false
    yukleniyor.value = false
    ilkYuklemeTamam.value = true
    simdi.value = Date.now()
  }
}

const yenile = () => yukle({ sessiz: false })

const zamanlayiciBaslat = () => {
  if (yenilemeZamanlayici) return
  yenilemeZamanlayici = setInterval(() => {
    if (gorunurMu()) void yukle({ sessiz: true })
  }, YENILEME_MS)
}

const zamanlayiciDurdur = () => {
  if (yenilemeZamanlayici) {
    clearInterval(yenilemeZamanlayici)
    yenilemeZamanlayici = null
  }
}

const saatBaslat = () => {
  if (saatZamanlayici) return
  saatZamanlayici = setInterval(() => {
    simdi.value = Date.now()
  }, SAAT_TIK_MS)
}

const saatDurdur = () => {
  if (saatZamanlayici) {
    clearInterval(saatZamanlayici)
    saatZamanlayici = null
  }
}

const gorunurlukDegisti = () => {
  if (gorunurMu()) {
    void yukle({ sessiz: true })
    zamanlayiciBaslat()
    saatBaslat()
  } else {
    zamanlayiciDurdur()
    saatDurdur()
  }
}

const kayitlar = computed(() =>
  (personeller.value || []).map((p, indeks) => {
    const durum = durumHesapla(p.sonKonum, simdi.value)
    const durumEtiketi = t(DURUM_ETIKET_ANAHTARLARI[durum] || DURUM_ETIKET_ANAHTARLARI[SAHA_DURUMLARI.KONUM_YOK])
    const guncellemeMetni = p.sonKonum ? gecenSureMetni(t, p.sonKonum.olusturmaTarihi, simdi.value) : null
    return {
      ...p,
      id: p.personelId ?? p.kullaniciId ?? `kayit-${indeks}`,
      durum,
      durumEtiketi,
      guncellemeMetni,
      rozetMetni: p.aracPlaka || rolEtiketi(p.rol)
    }
  })
)

const filtreSecenekleri = computed(() => [
  { deger: 'tumu', etiket: t('sahaTakip.filtreTumu') },
  { deger: SAHA_DURUMLARI.HAREKET, etiket: t('sahaTakip.durumHareket') },
  { deger: SAHA_DURUMLARI.DURDU, etiket: t('sahaTakip.durumDurdu') },
  { deger: SAHA_DURUMLARI.SINYAL_YOK, etiket: t('sahaTakip.durumSinyalYok') },
  { deger: SAHA_DURUMLARI.KONUM_YOK, etiket: t('sahaTakip.durumKonumYok') }
])

const filtreliKayitlar = computed(() => {
  const sorgu = arama.value.trim().toLocaleLowerCase('tr-TR')
  return kayitlar.value.filter((kayit) => {
    if (durumFiltresi.value !== 'tumu' && kayit.durum !== durumFiltresi.value) return false
    if (!sorgu) return true
    const ad = String(kayit.adSoyad || '').toLocaleLowerCase('tr-TR')
    const plaka = String(kayit.aracPlaka || '').toLocaleLowerCase('tr-TR')
    return ad.includes(sorgu) || plaka.includes(sorgu)
  })
})

const haritaNoktalari = computed(() =>
  filtreliKayitlar.value
    .filter((kayit) => gecerliKonumMu(kayit.sonKonum))
    .map((kayit) => {
      const teslimat = kayit.aktifTeslimat
      const teslimatParcalari = teslimat
        ? [teslimat.faturaNumarasi, teslimatDurumEtiketi(teslimat.durum), teslimat.musteriAdi].filter(Boolean)
        : []
      return {
        id: kayit.id,
        adSoyad: kayit.adSoyad || '-',
        enlem: Number(kayit.sonKonum.enlem),
        boylam: Number(kayit.sonKonum.boylam),
        durum: kayit.durum,
        rozetMetni: kayit.rozetMetni,
        telefon: kayit.telefon,
        durumEtiketi: kayit.durumEtiketi,
        guncellemeMetni: kayit.guncellemeMetni,
        teslimatMetni: teslimatParcalari.join(' · '),
        erisimEtiketi: [kayit.adSoyad, kayit.durumEtiketi].filter(Boolean).join(' · ')
      }
    })
)

const haritaYukleniyorMu = computed(() => yukleniyor.value && !ilkYuklemeTamam.value)

const haritaMesaji = computed(() => {
  if (haritaYukleniyorMu.value) return t('sahaTakip.haritaYukleniyor')
  if (!ilkYuklemeTamam.value) return ''
  if (hata.value && !personeller.value.length) return t('sahaTakip.yuklenemedi')
  if (!personeller.value.length) return t('sahaTakip.kimseYok')
  if (!filtreliKayitlar.value.length) return t('sahaTakip.filtreSonucYok')
  if (!haritaNoktalari.value.length) return t('sahaTakip.haritaBosVeri')
  return ''
})

const sonGuncellemeMetni = computed(() => {
  if (!sonGuncelleme.value) return t('sahaTakip.henuzYenilenmedi')
  const yerel = locale.value === 'en' ? 'en-GB' : 'tr-TR'
  let saat = ''
  try {
    saat = new Intl.DateTimeFormat(yerel, {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    }).format(sonGuncelleme.value)
  } catch {
    saat = sonGuncelleme.value.toLocaleTimeString()
  }
  return t('sahaTakip.sonGuncelleme', { saat })
})

const secimYap = (id) => {
  seciliId.value = id
}

const haritadanSecim = (id) => {
  if (id == null) return
  const bulunan = kayitlar.value.find((kayit) => String(kayit.id) === String(id))
  seciliId.value = bulunan ? bulunan.id : id
}

const filtreTemizle = () => {
  arama.value = ''
  durumFiltresi.value = 'tumu'
}

onMounted(async () => {
  if (typeof document !== 'undefined') document.addEventListener('visibilitychange', gorunurlukDegisti)
  if (!gorunurMu()) return
  await yukle()
  if (gorunurMu()) {
    zamanlayiciBaslat()
    saatBaslat()
  }
})

onUnmounted(() => {
  if (typeof document !== 'undefined') document.removeEventListener('visibilitychange', gorunurlukDegisti)
  zamanlayiciDurdur()
  saatDurdur()
})
</script>

<style scoped>
.saha-takip-sayfasi {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding-bottom: var(--space-8);
  min-width: 0;
}

.saha-takip-araclar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-3);
  min-width: 0;
}

.saha-takip-guncelleme {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  line-height: 1.3;
}

.saha-takip-oto {
  color: var(--text-muted);
}

.saha-takip-yenile-buton {
  min-height: var(--dokunma-hedef);
}

.saha-takip-duzen {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: var(--space-5);
  min-width: 0;
}

.saha-takip-liste-kart,
.saha-takip-harita-kart {
  position: relative;
  display: flex;
  flex-direction: column;
  min-width: 0;
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  overflow: hidden;
}

.saha-takip-liste-kart {
  max-height: none;
}

.saha-takip-liste-ust {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-5);
  border-bottom: 1px solid var(--border);
  min-width: 0;
}

.saha-takip-liste-baslik-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  min-width: 0;
}

.saha-takip-liste-baslik {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  min-width: 0;
}

.saha-takip-sayi {
  flex: 0 0 auto;
  padding: 0 var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
  line-height: 1.6;
}

.saha-takip-arama {
  position: relative;
  display: flex;
  align-items: center;
  min-width: 0;
}

.saha-takip-arama-ikon {
  position: absolute;
  left: var(--space-4);
  color: var(--text-muted);
  pointer-events: none;
}

.saha-takip-arama-girdi {
  width: 100%;
  min-width: 0;
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-5) 0 calc(var(--space-8) + var(--space-5));
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-primary);
  font-size: var(--font-md);
  font-family: inherit;
}

.saha-takip-arama-girdi::placeholder {
  color: var(--text-muted);
}

.saha-takip-arama-girdi:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 1px;
}

.saha-takip-filtreler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  min-width: 0;
}

.saha-takip-filtre {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-card);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  font-family: inherit;
  cursor: pointer;
  transition:
    background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard),
    border-color var(--dur-fast) var(--ease-standard);
}

.saha-takip-filtre:hover {
  color: var(--text-primary);
  background: var(--bg-muted);
}

.saha-takip-filtre--aktif,
.saha-takip-filtre--aktif:hover {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}

.saha-takip-filtre:focus-visible,
.saha-takip-baglanti:focus-visible,
.saha-takip-kart:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}

.saha-takip-liste-alani {
  flex: 1 1 auto;
  min-height: 0;
  padding: var(--space-4);
  overflow: visible;
}

.saha-takip-liste {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin: 0;
  padding: 0;
  list-style: none;
  min-width: 0;
}

.saha-takip-kart {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  width: 100%;
  min-width: 0;
  min-height: var(--dokunma-hedef);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard);
}

.saha-takip-kart:hover {
  background: var(--bg-muted);
}

.saha-takip-kart--secili,
.saha-takip-kart--secili:hover {
  border-color: var(--accent);
  background: var(--accent-soft);
}

.saha-takip-kart-ust {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  min-width: 0;
}

.saha-takip-ad {
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
  overflow-wrap: anywhere;
  min-width: 0;
}

.saha-takip-durum {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  flex: 0 0 auto;
  padding: 0 var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  white-space: nowrap;
  line-height: 1.7;
}

.saha-takip-durum-nokta {
  width: 8px;
  height: 8px;
  border-radius: var(--radius-pill);
  background: currentColor;
}

.saha-takip-durum--hareket {
  border-color: var(--success-border);
  background: var(--success-soft);
  color: var(--success-text);
}

.saha-takip-durum--durdu {
  border-color: var(--info-border);
  background: var(--info-soft);
  color: var(--info-text);
}

.saha-takip-durum--sinyalYok {
  border-color: var(--warning-border);
  background: var(--warning-soft);
  color: var(--warning-text);
}

.saha-takip-durum--konumYok {
  border-color: var(--border);
  background: var(--bg-muted);
  color: var(--text-secondary);
}

.saha-takip-kart-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  min-width: 0;
  font-size: var(--font-xs);
  color: var(--text-secondary);
}

.saha-takip-rozet {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  max-width: 100%;
  padding: 0 var(--space-2);
  border-radius: var(--radius-xs);
  background: var(--bg-muted);
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
  overflow-wrap: anywhere;
}

.saha-takip-telefon {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-variant-numeric: tabular-nums;
}

.saha-takip-kart-zaman {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  color: var(--text-muted);
}

.saha-takip-teslimat {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  margin-top: var(--space-1);
  padding-top: var(--space-2);
  border-top: 1px solid var(--border);
  font-size: var(--font-xs);
  color: var(--text-secondary);
  min-width: 0;
}

.saha-takip-teslimat-baslik {
  color: var(--text-muted);
  font-weight: var(--weight-semibold);
}

.saha-takip-teslimat-satir {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  color: var(--text-primary);
}

.saha-takip-teslimat-durum {
  padding: 0 var(--space-2);
  border-radius: var(--radius-xs);
  background: var(--accent-soft);
  color: var(--accent-text);
  font-weight: var(--weight-semibold);
}

.saha-takip-teslimat-musteri {
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}

.saha-takip-uyari {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin: 0 0 var(--space-3);
  padding: var(--space-3);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
}

.saha-takip-hata {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-6) var(--space-4);
  text-align: center;
  color: var(--danger-text);
  font-size: var(--font-sm);
}

.saha-takip-hata-metin {
  margin: 0;
}

.saha-takip-baglanti {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: var(--dokunma-hedef);
  padding: 0 var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--accent-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  font-family: inherit;
  cursor: pointer;
}

.saha-takip-bos-filtre {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-6) var(--space-4);
  text-align: center;
  color: var(--text-secondary);
  font-size: var(--font-sm);
}

.saha-takip-bos-filtre p {
  margin: 0;
}

.saha-takip-iskelet {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.saha-takip-iskelet-kart {
  height: 92px;
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  animation: saha-takip-nabiz 1.4s ease-in-out infinite;
}

@keyframes saha-takip-nabiz {
  0%,
  100% {
    opacity: 0.55;
  }
  50% {
    opacity: 0.9;
  }
}

.saha-takip-harita-kart {
  order: -1;
  min-height: 280px;
  height: 50dvh;
  background: var(--bg-muted);
}

.saha-takip-harita-kart :deep(.saha-harita) {
  flex: 1 1 auto;
  min-height: 0;
}

.saha-takip-harita-katman {
  position: absolute;
  inset: 0;
  z-index: 500;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-2);
  padding: var(--space-4);
  background: color-mix(in srgb, var(--bg-card) 78%, transparent);
  color: var(--text-secondary);
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  text-align: center;
  pointer-events: none;
}

@media (min-width: 901px) {
  .saha-takip-duzen {
    grid-template-columns: 350px minmax(0, 1fr);
    align-items: start;
  }

  .saha-takip-liste-kart,
  .saha-takip-harita-kart {
    height: calc(100dvh - 220px);
    min-height: 420px;
  }

  .saha-takip-harita-kart {
    order: 0;
  }

  .saha-takip-liste-alani {
    overflow-y: auto;
  }
}

@media (prefers-reduced-motion: reduce) {
  .saha-takip-iskelet-kart {
    animation: none;
  }

  .saha-takip-filtre,
  .saha-takip-kart {
    transition: none;
  }
}
</style>
