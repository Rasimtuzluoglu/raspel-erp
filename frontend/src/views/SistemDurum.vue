<template>
  <div class="sistem-durum">
    <PageHeader
      :title="t('sistemDurum.title')"
      icon="pi pi-server"
    >
      <template #actions>
        <router-link
          :to="{ path: '/sistem', query: { sekme: 'saglik' } }"
          class="p-button p-button-outlined p-button-sm sistem-merkezi-link"
        >
          <i
            class="pi pi-shield"
            aria-hidden="true"
          />
          <span>{{ t('sistemDurum.sistemMerkezindeAc') }}</span>
        </router-link>
        <Button
          icon="pi pi-refresh"
          :label="t('sistemDurum.refresh')"
          class="p-button-outlined"
          :loading="yukleniyor"
          @click="yukle"
        />
      </template>
    </PageHeader>

    <EmptyState
      v-if="!durum && !yukleniyor"
      yuzey
      icon="pi pi-server"
      :message="t('sistemDurum.durumAlinamadi')"
      :action-label="t('sistemDurum.refresh')"
      action-icon="pi pi-refresh"
      @action="yukle"
    />

    <div
      v-else
      class="icerik"
    >
      <div class="kart-grid">
        <div class="durum-kart">
          <span class="kart-etiket">{{ t('sistemDurum.genelDurum') }}</span>
          <strong :class="durum?.durum === 'UP' ? 'iyi' : 'kotu'">
            <i
              :class="durum?.durum === 'UP' ? 'pi pi-check-circle' : 'pi pi-exclamation-triangle'"
              aria-hidden="true"
            />
            {{ durum?.durum || '...' }}
          </strong>
        </div>
        <div class="durum-kart">
          <span class="kart-etiket">{{ t('sistemDurum.uptime') }}</span>
          <strong>{{ formatSure(durum?.uptimeMs) }}</strong>
        </div>
        <div class="durum-kart">
          <span class="kart-etiket">{{ t('sistemDurum.surum') }}</span>
          <strong>{{ durum?.surum || '...' }}</strong>
        </div>
        <div class="durum-kart">
          <span class="kart-etiket">{{ t('sistemDurum.toplamHata') }}</span>
          <strong :class="durum?.hataSayisi > 0 ? 'kotu' : 'iyi'">{{ durum?.hataSayisi ?? '...' }}</strong>
        </div>
      </div>

      <div class="bolum">
        <h2>{{ t('sistemDurum.bilesenler') }}</h2>
        <div class="bilesenler">
          <div
            v-for="b in bilesenListesi"
            :key="b.anahtar"
            class="bilesen"
          >
            <span>{{ b.ad }}</span>
            <i
              :class="b.durum === 'UP' ? 'pi pi-check-circle iyi' : 'pi pi-exclamation-circle kotu'"
              aria-hidden="true"
            />
          </div>
        </div>
      </div>

      <div class="bolum">
        <h2>{{ t('sistemDurum.kaynakKullanimi') }}</h2>
        <div class="kaynaklar">
          <div class="kaynak">
            <span>{{ t('sistemDurum.bellek') }}</span>
            <ProgressBar
              :value="bellekYuzde"
              :aria-label="t('sistemDurum.bellek')"
            />
            <small>{{ formatByte(durum?.bellek?.toplam - durum?.bellek?.bos) }} /
              {{ formatByte(durum?.bellek?.toplam) }}</small>
          </div>
          <div class="kaynak">
            <span>{{ t('sistemDurum.disk') }}</span>
            <ProgressBar
              :value="diskYuzde"
              :aria-label="t('sistemDurum.disk')"
            />
            <small>{{ formatByte(durum?.disk?.toplam - durum?.disk?.kullanilabilir) }} /
              {{ formatByte(durum?.disk?.toplam) }}</small>
          </div>
        </div>
      </div>

      <div class="bolum">
        <h2>{{ t('sistemDurum.depolama') }}</h2>
        <div class="yedek-ozet">
          <div>
            <span>{{ t('sistemDurum.tip') }}</span><strong>{{ durum?.depolama?.tip === 's3' ? 'S3 (SeaweedFS)' : t('sistemDurum.yerelDisk') }}</strong>
          </div>
          <div>
            <span>{{ t('sistemDurum.nesneSayisi') }}</span><strong>{{ durum?.depolama?.nesneSayisi ?? 0 }}</strong>
          </div>
          <div>
            <span>{{ t('sistemDurum.toplamBoyut') }}</span><strong>{{ formatByte(durum?.depolama?.toplamBoyut) }}</strong>
          </div>
        </div>
      </div>

      <div class="bolum">
        <h2>{{ t('sistemDurum.yedekleme') }}</h2>
        <div class="yedek-ozet">
          <div>
            <span>{{ t('sistemDurum.toplamYedek') }}</span><strong>{{ durum?.yedekleme?.totalBackups ?? 0 }}</strong>
          </div>
          <div>
            <span>{{ t('sistemDurum.toplamBoyut') }}</span><strong>{{ formatByte(durum?.yedekleme?.totalSize) }}</strong>
          </div>
          <div>
            <span>{{ t('sistemDurum.sonYedek') }}</span><strong class="kucuk">{{
              durum?.yedekleme?.lastBackup ? formatTarihSaat(durum.yedekleme.lastBackup, '-') : '-'
            }}</strong>
          </div>
          <Button
            :label="t('sistemDurum.yedekAl')"
            icon="pi pi-save"
            class="p-button-sm"
            :loading="yedekleniyor"
            @click="yedekAl"
          />
        </div>
      </div>

      <div class="bolum">
        <div class="bolum-baslik">
          <h2>{{ t('sistemDurum.sonHatalar') }}</h2>
          <Button
            v-if="authStore.isAdmin && sonHatalar?.length"
            :label="t('sistemDurum.hatalariTemizle')"
            icon="pi pi-trash"
            class="p-button-sm p-button-text p-button-danger"
            :loading="temizleniyor"
            @click="hataTemizle"
          />
        </div>
        <div
          v-if="(!sonHatalar || !sonHatalar.length)"
          class="bos-kucuk"
        >
          <i
            class="pi pi-check-circle"
            aria-hidden="true"
          /> {{ t('sistemDurum.hataYok') }}
        </div>
        <div
          v-for="h in sonHatalar"
          :key="h.id"
          class="hata-satir"
        >
          <div class="hata-bilgi">
            <strong>{{ hataTuruEtiketi(h.tur) }}</strong>
            <p>{{ h.mesaj }}</p>
            <small>{{ h.endpoint }} ·
              {{ formatTarihSaat(h.olusturmaTarihi, '') }}</small>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { sistemDurumAPI, backupAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatTarihSaat } from '../utils/format.js'
import EmptyState from '../components/EmptyState.vue'

const { t } = useI18n()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const durum = ref(null)
const sonHatalar = ref([])
const yukleniyor = ref(false)
const yedekleniyor = ref(false)
const temizleniyor = ref(false)

const BILESEN_ETIKET_ANAHTARLARI = {
  db: 'veritabani',
  veritabani: 'veritabani',
  database: 'veritabani',
  disk: 'disk',
  diskspace: 'disk',
  livenessstate: 'canlilik',
  liveness: 'canlilik',
  readinessstate: 'hazirlik',
  readiness: 'hazirlik',
  ping: 'ping',
  rabbit: 'rabbitmq',
  rabbitmq: 'rabbitmq',
  redis: 'redis',
  ssl: 'ssl',
  mail: 'eposta',
  email: 'eposta'
}

const bilesenNormalize = (k) => {
  const ham = String(k ?? '').trim()
  return BILESEN_ETIKET_ANAHTARLARI[ham] || BILESEN_ETIKET_ANAHTARLARI[ham.toLowerCase()] || ham.toLowerCase()
}

const bilesenAdi = (k) => {
  const norm = bilesenNormalize(k)
  const etiketler = {
    veritabani: t('sistemDurum.veritabani'),
    disk: t('sistemDurum.diskEtiket'),
    canlilik: t('sistemDurum.bilesenCanlilik'),
    hazirlik: t('sistemDurum.bilesenHazirlik'),
    ping: t('sistemDurum.bilesenPing'),
    rabbitmq: t('sistemDurum.bilesenRabbit'),
    redis: t('sistemDurum.bilesenRedis'),
    ssl: t('sistemDurum.bilesenSsl'),
    eposta: t('sistemDurum.eposta')
  }
  return etiketler[norm] || String(k)
}

// Bilesen adlarini tekillestir (orn. `rabbit` ve `rabbitMQ` ayni satirda);
// ayni ada dusen bilesenlerden biri UP degilse satir UP gosterilmez.
const bilesenListesi = computed(() => {
  const kaynak = durum.value?.bilesenler || {}
  const gruplar = new Map()
  for (const [k, v] of Object.entries(kaynak)) {
    const anahtar = bilesenNormalize(k)
    const mevcut = gruplar.get(anahtar)
    if (!mevcut) {
      gruplar.set(anahtar, { anahtar, ad: bilesenAdi(k), durum: v })
    } else if (v !== 'UP' && mevcut.durum === 'UP') {
      mevcut.durum = v
    }
  }
  return [...gruplar.values()]
})

const hataTuruEtiketi = (tur) => {
  const deger = String(tur || '').trim()
  if (!deger || /exception|sql|jdbc|hibernate/i.test(deger)) return t('sistemDurum.hataTuruSistem')
  return deger
}

const bellekYuzde = computed(() => {
  if (!durum.value?.bellek?.toplam) return 0
  const kullanilan = durum.value.bellek.toplam - durum.value.bellek.bos
  return Math.round((kullanilan / durum.value.bellek.toplam) * 100)
})

const diskYuzde = computed(() => {
  if (!durum.value?.disk?.toplam) return 0
  const kullanilan = durum.value.disk.toplam - durum.value.disk.kullanilabilir
  return Math.round((kullanilan / durum.value.disk.toplam) * 100)
})

const formatByte = (b) => {
  if (b == null || isNaN(b)) return '-'
  const kb = 1024,
    mb = kb * 1024,
    gb = mb * 1024
  if (b >= gb) return (b / gb).toFixed(2) + ' GB'
  if (b >= mb) return (b / mb).toFixed(1) + ' MB'
  if (b >= kb) return (b / kb).toFixed(0) + ' KB'
  return b + ' B'
}

const formatSure = (ms) => {
  if (ms == null || isNaN(ms)) return '-'
  const sn = Math.max(0, Math.floor(ms / 1000))
  if (sn < 60) return t('sistemDurum.sureSaniye', { n: sn })
  const dk = Math.floor(sn / 60)
  if (dk < 60) return t('sistemDurum.sureDakika', { n: dk })
  const sa = Math.floor(dk / 60)
  if (sa < 24) {
    const kalanDk = dk % 60
    return kalanDk > 0
      ? t('sistemDurum.sureSaatDakika', { saat: sa, dakika: kalanDk })
      : t('sistemDurum.sureSaat', { n: sa })
  }
  const gun = Math.floor(sa / 24)
  const kalanSa = sa % 24
  return kalanSa > 0
    ? t('sistemDurum.sureGunSaat', { gun, saat: kalanSa })
    : t('sistemDurum.sureGun', { n: gun })
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const [d, h] = await Promise.all([sistemDurumAPI.durum(), sistemDurumAPI.hataLog()])
    durum.value = d.data
    sonHatalar.value = h.data || []
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sistemDurum.durumAlinamadi'))
  }
  yukleniyor.value = false
}

const yedekAl = async () => {
  yedekleniyor.value = true
  try {
    await backupAPI.manual('DAILY')
    toastBildirim.basarili(t('sistemDurum.yedeklemeBaslatildi'))
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sistemDurum.yedeklemeBasarisiz'))
  }
  yedekleniyor.value = false
}

const hataTemizle = async () => {
  temizleniyor.value = true
  try {
    await sistemDurumAPI.hataLogTemizle()
    toastBildirim.basarili(t('sistemDurum.hataLoglariTemizlendi'))
    await yukle()
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || t('sistemDurum.hataLoglariTemizlenemedi'))
  }
  temizleniyor.value = false
}

onMounted(yukle)
</script>

<style scoped>
.sistem-durum {
  padding: 0;
}
/* Hesap Ayarlari kart diliyle ayni yuzey ve bosluk ritmi. */
.kart-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(180px, 100%), 1fr));
  gap: var(--space-5);
  margin-bottom: var(--space-7);
}
.durum-kart,
.bolum {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow);
  padding: var(--space-6);
}
.durum-kart {
  text-align: center;
}
.kart-etiket {
  display: block;
  font-size: var(--font-xs);
  color: var(--text-secondary);
  margin-bottom: var(--space-2);
}
.durum-kart strong {
  font-size: var(--font-2xl);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-3);
}
.iyi {
  color: var(--success-on-soft);
}
.kotu {
  color: var(--danger-on-soft);
}
.bolum {
  margin-bottom: var(--space-6);
}
.bolum h2,
.bolum-baslik h2 {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  line-height: 1.3;
  color: var(--text-primary);
}
.bolum h2 {
  margin-bottom: var(--space-5);
}
.bolum-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
  margin-bottom: var(--space-5);
}
.bilesenler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
}
.bilesen {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  background: var(--bg-primary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: var(--space-3) var(--space-5);
  font-size: var(--font-md);
}
.kaynaklar {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.kaynak span {
  display: block;
  font-size: var(--font-md);
  margin-bottom: var(--space-2);
}
.kaynak small {
  color: var(--text-muted);
}
.yedek-ozet {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-8);
  align-items: center;
}
.yedek-ozet div {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.yedek-ozet span {
  font-size: var(--font-xs);
  color: var(--text-secondary);
}
.yedek-ozet strong {
  font-size: var(--font-xl);
}
.yedek-ozet strong.kucuk {
  font-size: var(--font-md);
}
.bos-kucuk {
  color: var(--text-muted);
  padding: var(--space-5) 0;
}
.hata-satir {
  padding: var(--space-4) 0;
  border-bottom: 1px solid var(--border);
}
.hata-satir:last-child {
  border-bottom: none;
}
.hata-bilgi strong {
  font-size: var(--font-md);
  color: var(--danger-on-soft);
}
.hata-bilgi p {
  margin: var(--space-1) 0;
  font-size: var(--font-md);
}
.hata-bilgi small {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
/* Ayarlar standardi: tum etkilesim hedefleri en az 44px. */
.sistem-durum :deep(.p-button),
.sistem-merkezi-link {
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  text-decoration: none;
}
</style>
