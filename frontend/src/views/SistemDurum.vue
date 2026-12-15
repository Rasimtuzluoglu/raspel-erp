<template>
  <div class="sistem-durum">
    <PageHeader
      :title="t('sistemDurum.title')"
      icon="pi pi-server"
    >
      <template #actions>
        <Button
          :label="t('nav.hesapAyarlari')"
          icon="pi pi-cog"
          text
          data-test="sistem-durum-ayarlar"
          @click="ayarlaraGit"
        />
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
            v-for="(v, k) in durum?.bilesenler || {}"
            :key="k"
            class="bilesen"
          >
            <span>{{ bilesenAdi(k) }}</span>
            <i
              :class="v === 'UP' ? 'pi pi-check-circle iyi' : 'pi pi-exclamation-circle kotu'"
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
            <span>{{ t('sistemDurum.tip') }}</span><strong>{{ durum?.depolama?.tip === 'minio' ? 'MinIO (S3)' : t('sistemDurum.yerelDisk') }}</strong>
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
            <strong>{{ h.tur }}</strong>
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
import { useRouter } from 'vue-router'
import { sistemDurumAPI, backupAPI } from '../api/index.js'
import { useAuthStore } from '../stores/authStore.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'
import { formatTarihSaat } from '../utils/format.js'
import EmptyState from '../components/EmptyState.vue'

const { t } = useI18n()
const router = useRouter()
const toastBildirim = useToastBildirim()
const authStore = useAuthStore()

const ayarlaraGit = () => {
  router.push('/hesap-ayarlari')
}
const durum = ref(null)
const sonHatalar = ref([])
const yukleniyor = ref(false)
const yedekleniyor = ref(false)
const temizleniyor = ref(false)

const bilesenAdi = (k) =>
  ({ db: t('sistemDurum.veritabani'), redis: 'Redis', rabbit: 'RabbitMQ', diskSpace: 'Disk', ping: 'Ping', mail: t('sistemDurum.eposta') })[k] || k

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
  if (ms == null) return '-'
  const sn = Math.floor(ms / 1000)
  const g = Math.floor(sn / 3600)
  const dk = Math.floor((sn % 3600) / 60)
  const gun = Math.floor(g / 24)
  if (gun > 0) return `${gun}g ${g % 24}s`
  return `${g}s ${dk}dk`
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
.sistem-durum :deep(.p-button) {
  min-width: var(--dokunma-hedef);
  min-height: var(--dokunma-hedef);
}
</style>
