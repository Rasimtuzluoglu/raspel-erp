<template>
  <div class="sm-icerik">
    <div class="sm-kart">
      <div class="sm-filtre-aksiyonlar">
        <div>
          <h2 class="sm-kart-baslik">
            {{ t('sistem.sistem__saglik.sistem__saglik__baslik') }}
          </h2>
          <p class="sm-alt-not">
            {{ t('sistem.sistem__saglik.sistem__saglik__aciklama') }}
          </p>
        </div>
        <div class="sm-satir-grup">
          <label class="sm-satir-grup">
            <ToggleSwitch
              v-model="otomatikYenile"
              :aria-label="t('sistem.sistem__saglik.otomatikYenile')"
            />
            <span>{{ t('sistem.sistem__saglik.otomatikYenile') }}</span>
          </label>
          <Button
            :label="t('sistem.sistem__saglik.snapshot')"
            icon="pi pi-camera"
            size="small"
            outlined
            :loading="snapshotAliniyor"
            @click="snapshotAl"
          />
          <Button
            icon="pi pi-refresh"
            size="small"
            text
            :aria-label="t('sistem.yenile')"
            :loading="yukleniyor"
            @click="yukle"
          />
        </div>
      </div>
      <span
        v-if="durum?.zaman"
        class="sm-meta-etiket"
      >{{ t('sistem.sistem__saglik.sonGuncelleme') }}: {{ formatTarihSaat(durum.zaman) }}</span>
    </div>

    <div
      v-if="yukleniyor && !durum"
      class="sm-yukleniyor"
    >
      <i
        class="pi pi-spin pi-spinner"
        aria-hidden="true"
      />
      {{ t('sistem.yukleniyor') }}
    </div>

    <div
      v-else-if="!durum"
      class="sm-bos"
    >
      <span>{{ t('sistem.sistem__saglik.veriYok') }}</span>
    </div>

    <template v-else>
      <div class="sm-kpi-grid">
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.genelDurum') }}</span>
          <span
            class="sm-kpi-deger"
            :class="durumSinifi(durum.durum)"
          >
            <span
              class="sm-durum-noktasi"
              :class="durumIsik(durum.durum)"
            />
            {{ durumEtiketi(durum.durum) }}
          </span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.uptime') }}</span>
          <span class="sm-kpi-deger">{{ sureFormatla(durum.uptimeMs) }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.sistem__saglik__surum') }}</span>
          <span class="sm-kpi-deger">{{ durum.surum || '-' }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.aktifOturum') }}</span>
          <span class="sm-kpi-deger">{{ durum.aktifOturum ?? '-' }}</span>
          <span
            v-if="durum.sirketAktifOturum != null"
            class="sm-kpi-alt"
          >{{ t('sistem.kayitSayisi', { n: durum.sirketAktifOturum }) }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.hataOrani') }}</span>
          <span class="sm-kpi-deger">{{ yuzdeMetni(durum.hataOrani) }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.hata24') }}</span>
          <span class="sm-kpi-deger">{{ durum.hata24Saat ?? '-' }}</span>
          <span class="sm-kpi-alt">{{ t('sistem.sistem__saglik.istek24') }}: {{ durum.istek24Saat ?? '-' }}</span>
        </div>
      </div>

      <div class="sm-kart">
        <h2 class="sm-kart-baslik">
          {{ t('sistem.sistem__saglik.bilesenler') }}
        </h2>
        <div class="sm-chip-liste">
          <span
            v-for="bilesen in bilesenListesi"
            :key="bilesen.ad"
            class="sm-rozet"
            :class="bilesen.durum === 'UP' ? 'sm-rozet--iyi' : 'sm-rozet--kotu'"
          >
            <i
              :class="bilesen.durum === 'UP' ? 'pi pi-check-circle' : 'pi pi-exclamation-triangle'"
              aria-hidden="true"
            />
            {{ bilesen.ad }}: {{ bilesen.durum }}
          </span>
        </div>
      </div>

      <div class="sm-kart-grid">
        <div class="sm-kart">
          <h2 class="sm-kart-baslik">
            {{ t('sistem.sistem__saglik.kaynaklar') }}
          </h2>
          <div class="sm-alan">
            <div class="sm-filtre-aksiyonlar">
              <span>{{ t('sistem.sistem__saglik.cpu') }}</span>
              <span>{{ yuzdeMetni(cpuYuzde) }}</span>
            </div>
            <ProgressBar
              :value="cpuYuzde"
              :aria-label="t('sistem.sistem__saglik.cpu')"
            />
            <span
              v-if="durum.cpu?.loadOrtalama != null"
              class="sm-meta-etiket"
            >Load: {{ durum.cpu.loadOrtalama }}</span>
          </div>
          <div class="sm-alan">
            <div class="sm-filtre-aksiyonlar">
              <span>{{ t('sistem.sistem__saglik.ram') }}</span>
              <span>{{ yuzdeMetni(heapYuzde) }}</span>
            </div>
            <ProgressBar
              :value="heapYuzde"
              :aria-label="t('sistem.sistem__saglik.ram')"
            />
            <span class="sm-meta-etiket">
              {{ boyutFormatla(durum.bellek?.kullanilan) }} / {{ boyutFormatla(durum.bellek?.max || durum.bellek?.toplam) }}
            </span>
          </div>
          <div class="sm-alan">
            <div class="sm-filtre-aksiyonlar">
              <span>{{ t('sistem.sistem__saglik.sistemRam') }}</span>
              <span>{{ yuzdeMetni(durum.sistemRam?.yuzde) }}</span>
            </div>
            <ProgressBar
              :value="sayiOlarak(durum.sistemRam?.yuzde)"
              :aria-label="t('sistem.sistem__saglik.sistemRam')"
            />
            <span class="sm-meta-etiket">
              {{ boyutFormatla(durum.sistemRam?.kullanilan) }} / {{ boyutFormatla(durum.sistemRam?.toplam) }}
            </span>
          </div>
          <div class="sm-alan">
            <div class="sm-filtre-aksiyonlar">
              <span>{{ t('sistem.sistem__saglik.disk') }}</span>
              <span>{{ yuzdeMetni(diskYuzde) }}</span>
            </div>
            <ProgressBar
              :value="diskYuzde"
              :aria-label="t('sistem.sistem__saglik.disk')"
            />
            <span class="sm-meta-etiket">
              {{ boyutFormatla(durum.disk?.kullanilan) }} / {{ boyutFormatla(durum.disk?.toplam) }}
            </span>
          </div>
        </div>

        <div class="sm-kart">
          <h2 class="sm-kart-baslik">
            {{ t('sistem.sistem__saglik.dbHavuzu') }}
          </h2>
          <div class="sm-kpi-grid">
            <div class="sm-kpi">
              <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.poolAktif') }}</span>
              <span class="sm-kpi-deger">{{ durum.db?.poolAktif ?? '-' }}</span>
            </div>
            <div class="sm-kpi">
              <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.poolBos') }}</span>
              <span class="sm-kpi-deger">{{ durum.db?.poolBos ?? '-' }}</span>
            </div>
            <div class="sm-kpi">
              <span class="sm-kpi-etiket">{{ t('sistem.sistem__saglik.poolBekleyen') }}</span>
              <span class="sm-kpi-deger">{{ durum.db?.poolBekleyen ?? '-' }}</span>
            </div>
          </div>
          <div class="sm-chip-liste">
            <span
              class="sm-rozet"
              :class="durum.db?.durum === 'UP' ? 'sm-rozet--iyi' : 'sm-rozet--kotu'"
            >DB: {{ durum.db?.durum || durum.bilesenler?.db || '-' }}</span>
            <span
              class="sm-rozet"
              :class="durum.redis?.durum === 'UP' ? 'sm-rozet--iyi' : 'sm-rozet--kotu'"
            >Redis: {{ durum.redis?.durum || '-' }}</span>
            <span
              class="sm-rozet"
              :class="durum.rabbit?.durum === 'UP' ? 'sm-rozet--iyi' : 'sm-rozet--kotu'"
            >RabbitMQ: {{ durum.rabbit?.durum || '-' }}</span>
          </div>

          <h2 class="sm-kart-baslik">
            {{ t('sistem.sistem__saglik.trend') }}
          </h2>
          <div class="sm-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__saglik.cpuTrend') }}</span>
            <SparklineSvg
              :veriler="cpuTrend"
              :etiket="t('sistem.sistem__saglik.cpuTrend')"
            />
          </div>
          <div class="sm-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__saglik.heapTrend') }}</span>
            <SparklineSvg
              :veriler="heapTrend"
              :etiket="t('sistem.sistem__saglik.heapTrend')"
            />
          </div>
          <div class="sm-alan">
            <span class="sm-meta-etiket">{{ t('sistem.sistem__saglik.hataTrend') }}</span>
            <SparklineSvg
              :veriler="hataTrend"
              :etiket="t('sistem.sistem__saglik.hataTrend')"
            />
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import SparklineSvg from './SparklineSvg.vue'
import { sistemSaglikAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { boyutFormatla, hataMesajiAl, sureFormatla } from './sistemYardimci.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const durum = ref(null)
const gecmis = ref([])
const yukleniyor = ref(false)
const snapshotAliniyor = ref(false)
const otomatikYenile = ref(false)
let timer = null

const sayiOlarak = (v) => {
  const n = Number(v)
  if (!Number.isFinite(n)) return 0
  return Math.max(0, Math.min(100, Math.round(n)))
}

const yuzdeMetni = (v) => {
  if (v == null || v === '' || Number.isNaN(Number(v))) return '-'
  return `${Number(v).toFixed(1)}%`
}

const cpuYuzde = computed(() => sayiOlarak(durum.value?.cpu?.islemYuzde))
const heapYuzde = computed(() => {
  const b = durum.value?.bellek || {}
  if (b.yuzde != null) return sayiOlarak(b.yuzde)
  if (b.max) return sayiOlarak((Number(b.kullanilan || 0) / Number(b.max)) * 100)
  if (b.toplam) return sayiOlarak((Number(b.kullanilan || 0) / Number(b.toplam)) * 100)
  return 0
})
const diskYuzde = computed(() => {
  const d = durum.value?.disk || {}
  if (d.yuzde != null) return sayiOlarak(d.yuzde)
  if (d.toplam) return sayiOlarak((Number(d.kullanilan || 0) / Number(d.toplam)) * 100)
  return 0
})

const bilesenListesi = computed(() => {
  const kaynak = durum.value?.bilesenler || {}
  const liste = Object.entries(kaynak).map(([ad, deger]) => ({
    ad,
    durum: typeof deger === 'string' ? deger : deger?.durum || (deger === true ? 'UP' : 'DOWN')
  }))
  if (durum.value?.db && !liste.some((x) => x.ad.toLowerCase() === 'db')) {
    liste.push({ ad: 'db', durum: durum.value.db.durum || '-' })
  }
  if (durum.value?.redis && !liste.some((x) => x.ad.toLowerCase() === 'redis')) {
    liste.push({ ad: 'redis', durum: durum.value.redis.durum || '-' })
  }
  if (durum.value?.rabbit && !liste.some((x) => x.ad.toLowerCase() === 'rabbit')) {
    liste.push({ ad: 'rabbit', durum: durum.value.rabbit.durum || '-' })
  }
  return liste
})

const siraliGecmis = computed(() =>
  [...gecmis.value].sort((a, b) => new Date(a.olusturmaTarihi || 0).getTime() - new Date(b.olusturmaTarihi || 0).getTime())
)
const cpuTrend = computed(() => siraliGecmis.value.map((g) => Number(g.cpuYuzde)).filter(Number.isFinite))
const heapTrend = computed(() =>
  siraliGecmis.value
    .map((g) => {
      if (g.heapMax) return (Number(g.heapKullanilan || 0) / Number(g.heapMax)) * 100
      return null
    })
    .filter((v) => v != null && Number.isFinite(v))
)
const hataTrend = computed(() => siraliGecmis.value.map((g) => Number(g.hataOrani)).filter(Number.isFinite))

const durumEtiketi = (d) => {
  if (d === 'UP') return t('sistem.sistem__saglik.durumUp')
  if (d === 'DEGRADED') return t('sistem.sistem__saglik.durumDegraded')
  if (d === 'DOWN') return t('sistem.sistem__saglik.durumDown')
  return d || '-'
}
const durumSinifi = (d) => {
  if (d === 'UP') return 'sm-rozet--iyi'
  if (d === 'DEGRADED') return 'sm-rozet--uyari'
  return 'sm-rozet--kotu'
}
const durumIsik = (d) => {
  if (d === 'UP') return 'sm-durum-noktasi--iyi'
  if (d === 'DEGRADED') return 'sm-durum-noktasi--uyari'
  return 'sm-durum-noktasi--kotu'
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const [s, g] = await Promise.allSettled([sistemSaglikAPI.durum(), sistemSaglikAPI.gecmis(24)])
    if (s.status === 'fulfilled') durum.value = s.value.data || null
    else toastBildirim.hata(hataMesajiAl(s.reason, t('sistem.hataYukleme')))
    if (g.status === 'fulfilled' && Array.isArray(g.value.data)) gecmis.value = g.value.data
  } finally {
    yukleniyor.value = false
  }
}

const snapshotAl = async () => {
  snapshotAliniyor.value = true
  try {
    await sistemSaglikAPI.snapshot()
    toastBildirim.basarili(t('sistem.sistem__saglik.snapshotAlindi'))
    await yukle()
  } catch (err) {
    toastBildirim.hata(hataMesajiAl(err, t('sistem.islemBasarisiz')))
  } finally {
    snapshotAliniyor.value = false
  }
}

const zamanlayiciyiKur = () => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
  if (otomatikYenile.value) {
    timer = setInterval(yukle, 30000)
  }
}

watch(otomatikYenile, zamanlayiciyiKur)

onMounted(yukle)
onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>
