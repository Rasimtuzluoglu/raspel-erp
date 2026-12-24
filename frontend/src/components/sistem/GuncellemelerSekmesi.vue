<template>
  <div class="sm-icerik">
    <div class="sm-kart">
      <div class="sm-filtre-aksiyonlar">
        <div>
          <h2 class="sm-kart-baslik">
            {{ t('sistem.sistem__guncellemeler.sistem__guncellemeler__baslik') }}
          </h2>
          <p class="sm-alt-not">
            {{ t('sistem.sistem__guncellemeler.sistem__guncellemeler__aciklama') }}
          </p>
        </div>
        <Button
          icon="pi pi-refresh"
          size="small"
          text
          :aria-label="t('sistem.yenile')"
          :loading="yukleniyor"
          @click="yukle"
        />
      </div>

      <div
        v-if="yukleniyor && !guncelleme"
        class="sm-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner"
          aria-hidden="true"
        />
        {{ t('sistem.yukleniyor') }}
      </div>
      <div
        v-else
        class="sm-kpi-grid"
      >
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__guncellemeler.mevcutSurum') }}</span>
          <span class="sm-kpi-deger">{{ guncelleme?.mevcutSurum || t('sistem.sistem__guncellemeler.bilinmiyor') }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__guncellemeler.sonSurum') }}</span>
          <span class="sm-kpi-deger">{{ guncelleme?.sonSurum || guncelleme?.mevcutSurum || '-' }}</span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__guncellemeler.guncellemeVar') }}</span>
          <span class="sm-kpi-deger">
            <span
              class="sm-rozet"
              :class="guncelleme?.guncellemeVar ? 'sm-rozet--uyari' : 'sm-rozet--iyi'"
            >
              {{ guncelleme?.guncellemeVar ? t('sistem.sistem__guncellemeler.guncellemeVar') : t('sistem.sistem__guncellemeler.guncel') }}
            </span>
          </span>
        </div>
        <div class="sm-kpi">
          <span class="sm-kpi-etiket">{{ t('sistem.sistem__guncellemeler.sonCommit') }}</span>
          <span class="sm-kpi-deger">{{ guncelleme?.sonCommit || '-' }}</span>
          <span class="sm-kpi-alt">{{ guncelleme?.sonCommitMesaj || '' }}</span>
        </div>
      </div>
    </div>

    <div class="sm-kart">
      <h2 class="sm-kart-baslik">
        {{ t('sistem.sistem__guncellemeler.sistem__guncellemeler__gecmis') }}
      </h2>
      <div
        v-if="!surumler.length"
        class="sm-bos"
      >
        <span>{{ t('sistem.sistem__guncellemeler.sistem__guncellemeler__bos') }}</span>
      </div>
      <ol
        v-else
        class="sm-zaman-cizelgesi"
      >
        <li
          v-for="surum in surumler"
          :key="surum.id || `${surum.surum}-${surum.yayinTarihi}`"
          class="sm-zaman-oge"
        >
          <div class="sm-zaman-ust">
            <div class="sm-satir-grup">
              <strong>{{ surum.surum || '-' }}</strong>
              <span
                v-if="surum.commitSha"
                class="sm-rozet sm-rozet--bilgi"
              >{{ String(surum.commitSha).slice(0, 8) }}</span>
              <span
                v-if="surum.durum"
                class="sm-rozet"
                :class="durumSinifi(surum.durum)"
              >{{ surum.durum }}</span>
            </div>
            <span class="sm-zaman-tarih">{{ formatTarihSaat(surum.yayinTarihi) }}</span>
          </div>
          <div class="sm-detay-grid">
            <div class="sm-meta-alan">
              <span class="sm-meta-etiket">{{ t('sistem.sistem__guncellemeler.ortam') }}</span>
              <span class="sm-meta-deger">{{ surum.ortam || '-' }}</span>
            </div>
            <div class="sm-meta-alan">
              <span class="sm-meta-etiket">{{ t('sistem.sistem__guncellemeler.dagitim') }}</span>
              <span class="sm-meta-deger">{{ surum.dagitimTuru || '-' }}</span>
            </div>
            <div class="sm-meta-alan">
              <span class="sm-meta-etiket">{{ t('sistem.sistem__guncellemeler.uygulayan') }}</span>
              <span class="sm-meta-deger">{{ surum.uygulayan || '-' }}</span>
            </div>
            <div class="sm-meta-alan">
              <span class="sm-meta-etiket">{{ t('sistem.sistem__guncellemeler.migrations') }}</span>
              <span class="sm-meta-deger">{{ surum.migrationlar || '-' }}</span>
            </div>
          </div>
          <p
            v-if="surum.notlar"
            class="sm-alt-not"
          >
            {{ t('sistem.sistem__guncellemeler.notlar') }}: {{ surum.notlar }}
          </p>
        </li>
      </ol>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { sistemGuncellemeAPI } from '../../api/index.js'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { formatTarihSaat } from '../../utils/format.js'
import { hataMesajiAl } from './sistemYardimci.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const guncelleme = ref(null)
const surumler = ref([])
const yukleniyor = ref(false)

const durumSinifi = (durum) => {
  const d = String(durum || '').toUpperCase()
  if (d === 'BASARILI' || d === 'SUCCESS' || d === 'AKTIF') return 'sm-rozet--iyi'
  if (d === 'BASARISIZ' || d === 'FAILED' || d === 'HATA') return 'sm-rozet--kotu'
  return ''
}

const yukle = async () => {
  yukleniyor.value = true
  try {
    const [g, s] = await Promise.allSettled([
      sistemGuncellemeAPI.guncelleme(),
      sistemGuncellemeAPI.surumGecmisi()
    ])
    if (g.status === 'fulfilled') guncelleme.value = g.value.data || null
    if (s.status === 'fulfilled') surumler.value = Array.isArray(s.value.data) ? s.value.data : []
    const hata = [g, s].find((x) => x.status === 'rejected')
    if (hata && g.status === 'rejected' && s.status === 'rejected') {
      toastBildirim.hata(hataMesajiAl(hata.reason, t('sistem.hataYukleme')))
    }
  } finally {
    yukleniyor.value = false
  }
}

onMounted(yukle)
</script>
