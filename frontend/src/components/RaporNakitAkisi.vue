<template>
  <div>
    <div class="rapor-filtre">
      <div class="form-group">
        <label>{{ t('raporlar.projeksiyonSuresi') }}</label>
        <Dropdown
          v-model="nakitGun"
          :options="[
            { label: t('raporlar.projeksiyonGun', { n: 30 }), value: 30 },
            { label: t('raporlar.projeksiyonGun', { n: 60 }), value: 60 },
            { label: t('raporlar.projeksiyonGun', { n: 90 }), value: 90 }
          ]"
          option-label="label"
          option-value="value"
          class="w-full"
          @change="getNakitAkisi"
        />
      </div>
      <div class="form-group filtre-btn">
        <label>&nbsp;</label>
        <Button
          :label="t('raporlar.yenile')"
          icon="pi pi-refresh"
          :loading="nakitLoading"
          @click="getNakitAkisi"
        />
      </div>
    </div>

    <div
      v-if="nakitData"
      class="rapor-sonuc"
    >
      <div class="ozet-kartlar">
        <div class="ozet-kart">
          <span>{{ t('raporlar.mevcutLikidite') }}</span>
          <strong>{{ formatCurrency(nakitData.baslangicBakiyesi) }}</strong>
        </div>
        <div class="ozet-kart gelir">
          <span>{{ t('raporlar.beklenenTahsilatlar') }}</span>
          <strong class="positive">+{{ formatCurrency(nakitData.toplamBeklenenGiris) }}</strong>
        </div>
        <div class="ozet-kart gider">
          <span>{{ t('raporlar.beklenenOdemeler') }}</span>
          <strong class="negative">-{{ formatCurrency(nakitData.toplamBeklenenCikis) }}</strong>
        </div>
        <div
          class="ozet-kart"
          :class="nakitData.tahminiBitisBakiyesi >= 0 ? 'kar' : 'zarar'"
        >
          <span>{{ t('raporlar.gunSonrakiTahminiKasa', { n: nakitGun }) }}</span>
          <strong>{{ formatCurrency(nakitData.tahminiBitisBakiyesi) }}</strong>
        </div>
      </div>

      <h3 class="rapor-alt-baslik">
        {{ t('raporlar.gunlukNakitAkisiDetayi') }}
      </h3>
      <DataTable
        :value="nakitData.gunlukAkis"
        striped-rows
        size="small"
        :rows="15"
        :paginator="true"
        paginator-template="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport"
      >
        <template #empty>
          <EmptyState
            illustrasyon="rapor"
            :sub-message="t('raporlar.filtreIpucu')"
          />
        </template>
        <Column
          field="tarih"
          :header="t('common.date')"
          style="width: 120px"
        >
          <template #body="s">
            {{ formatDate(s.data.tarih) }}
          </template>
        </Column>
        <Column
          field="beklenenGiris"
          :header="t('raporlar.girisTahsilat')"
          style="width: 140px"
        >
          <template #body="s">
            <span :class="s.data.beklenenGiris > 0 ? 'positive' : ''">{{ formatCurrency(s.data.beklenenGiris) }}</span>
          </template>
        </Column>
        <Column
          field="beklenenCikis"
          :header="t('raporlar.cikisOdeme')"
          style="width: 140px"
        >
          <template #body="s">
            <span :class="s.data.beklenenCikis > 0 ? 'negative' : ''">{{ formatCurrency(s.data.beklenenCikis) }}</span>
          </template>
        </Column>
        <Column
          field="netAkis"
          :header="t('raporlar.netGunlukAkis')"
          style="width: 140px"
        >
          <template #body="s">
            <span :class="s.data.netAkis >= 0 ? 'positive' : 'negative'">{{ formatCurrency(s.data.netAkis) }}</span>
          </template>
        </Column>
        <Column
          field="kumulatifBakiye"
          :header="t('raporlar.tahminiKasaBakiyesi')"
          style="width: 170px"
        >
          <template #body="s">
            <strong :class="s.data.kumulatifBakiye >= 0 ? 'positive' : 'negative'">{{ formatCurrency(s.data.kumulatifBakiye) }}</strong>
          </template>
        </Column>
        <Column
          field="aciklama"
          :header="t('common.description')"
        />
      </DataTable>
    </div>

    <section
      class="senaryo-bolum"
      :aria-label="t('raporlar.nakitSenaryosu')"
    >
      <div class="senaryo-baslik-satir">
        <h3 class="rapor-alt-baslik">
          <i
            class="pi pi-sparkles"
            aria-hidden="true"
          /> {{ t('raporlar.nakitSenaryosu') }}
        </h3>
        <p class="senaryo-aciklama">
          {{ t('raporlar.nakitSenaryoAciklama') }}
        </p>
      </div>

      <div class="senaryo-grid">
        <label
          class="senaryo-alan"
          for="senaryo-satis"
        >
          <span>{{ t('raporlar.senaryoSatisDegisim') }}</span>
          <InputNumber
            v-model="senaryo.satisDegisimYuzde"
            input-id="senaryo-satis"
            :min="-90"
            :max="200"
            suffix=" %"
            :min-fraction-digits="0"
            :max-fraction-digits="2"
            class="w-full"
          />
        </label>
        <label
          class="senaryo-alan"
          for="senaryo-tahsilat-vade"
        >
          <span>{{ t('raporlar.senaryoTahsilatVadesi') }}</span>
          <InputNumber
            v-model="senaryo.tahsilatVadesiGun"
            input-id="senaryo-tahsilat-vade"
            :min="0"
            :max="90"
            :min-fraction-digits="0"
            :max-fraction-digits="0"
            class="w-full"
          />
        </label>
        <label
          class="senaryo-alan"
          for="senaryo-tahsilat-orani"
        >
          <span>{{ t('raporlar.senaryoTahsilatOrani') }}</span>
          <InputNumber
            v-model="senaryo.tahsilatOrani"
            input-id="senaryo-tahsilat-orani"
            :min="0"
            :max="100"
            suffix=" %"
            :min-fraction-digits="0"
            :max-fraction-digits="2"
            class="w-full"
          />
        </label>
        <label
          class="senaryo-alan"
          for="senaryo-odeme-erteleme"
        >
          <span>{{ t('raporlar.senaryoOdemeErteleme') }}</span>
          <InputNumber
            v-model="senaryo.odemeErtelemeGun"
            input-id="senaryo-odeme-erteleme"
            :min="0"
            :max="90"
            :min-fraction-digits="0"
            :max-fraction-digits="0"
            class="w-full"
          />
        </label>
        <label
          class="senaryo-alan"
          for="senaryo-ek-gider"
        >
          <span>{{ t('raporlar.senaryoEkGider') }}</span>
          <InputNumber
            v-model="senaryo.ekAylikGider"
            input-id="senaryo-ek-gider"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            :min="0"
            class="w-full"
          />
        </label>
        <label
          class="senaryo-alan"
          for="senaryo-yatirim"
        >
          <span>{{ t('raporlar.senaryoYatirim') }}</span>
          <InputNumber
            v-model="senaryo.tekSeferlikYatirim"
            input-id="senaryo-yatirim"
            mode="currency"
            currency="TRY"
            locale="tr-TR"
            :min="0"
            class="w-full"
          />
        </label>
      </div>
      <div class="senaryo-aksiyon">
        <Button
          :label="t('raporlar.senaryoHesapla')"
          icon="pi pi-play"
          :loading="senaryoYukleniyor"
          @click="senaryoHesapla"
        />
      </div>

      <Message
        v-if="senaryoHata"
        severity="error"
        :closable="false"
      >
        {{ senaryoHata }}
      </Message>

      <div
        v-if="senaryoSonuc"
        class="senaryo-sonuc"
      >
        <div class="ozet-kartlar">
          <div class="ozet-kart">
            <span>{{ t('raporlar.senaryoBazBitis') }}</span>
            <strong>{{ formatCurrency(senaryoSonuc.bazBitisBakiyesi) }}</strong>
          </div>
          <div
            class="ozet-kart"
            :class="senaryoSonuc.senaryoBitisBakiyesi >= 0 ? 'kar' : 'zarar'"
          >
            <span>{{ t('raporlar.senaryoSenaryoBitis') }}</span>
            <strong>{{ formatCurrency(senaryoSonuc.senaryoBitisBakiyesi) }}</strong>
          </div>
          <div
            class="ozet-kart"
            :class="senaryoSonuc.netEtki >= 0 ? 'kar' : 'zarar'"
          >
            <span>{{ t('raporlar.senaryoNetEtki') }}</span>
            <strong>{{ formatCurrency(senaryoSonuc.netEtki) }}</strong>
          </div>
          <div
            class="ozet-kart"
            :class="senaryoSonuc.senaryoNegatifGunSayisi > 0 ? 'zarar' : 'kar'"
          >
            <span>{{ t('raporlar.senaryoNegatifGun') }}</span>
            <strong>{{ senaryoSonuc.senaryoNegatifGunSayisi }}</strong>
          </div>
        </div>

        <div
          v-if="senaryoSonuc.uyarilar && senaryoSonuc.uyarilar.length"
          class="senaryo-uyarilar"
        >
          <Message
            v-for="(uyari, idx) in senaryoSonuc.uyarilar"
            :key="idx"
            severity="warn"
            :closable="false"
          >
            {{ uyari }}
          </Message>
        </div>

        <div
          v-if="senaryoSonuc.aiYorum"
          class="senaryo-ai-yorum"
        >
          <div class="senaryo-ai-baslik">
            <i
              class="pi pi-sparkles"
              aria-hidden="true"
            />
            {{ t('raporlar.senaryoAiYorum') }}
            <span class="senaryo-kaynak">{{ senaryoSonuc.yorumKaynagi }}</span>
          </div>
          <p class="senaryo-ai-metin">
            {{ senaryoSonuc.aiYorum }}
          </p>
          <p
            v-if="senaryoSonuc.maliyetUyarisi"
            class="senaryo-maliyet-uyari"
          >
            {{ senaryoSonuc.maliyetUyarisi }}
          </p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { raporAPI } from '../api/index.js'
import { formatCurrency, formatTarih as formatDate } from '../utils/format.js'
import { useToastBildirim } from '../composables/useToastBildirim.js'

const { t } = useI18n()
const toastBildirim = useToastBildirim()

const nakitGun = ref(30)
const nakitData = ref(null)
const nakitLoading = ref(false)

const senaryo = reactive({
  satisDegisimYuzde: 0,
  tahsilatVadesiGun: 0,
  tahsilatOrani: 100,
  odemeErtelemeGun: 0,
  ekAylikGider: 0,
  tekSeferlikYatirim: 0
})
const senaryoYukleniyor = ref(false)
const senaryoHata = ref('')
const senaryoSonuc = ref(null)

const getNakitAkisi = async () => {
  nakitLoading.value = true
  try {
    const r = await raporAPI.nakitAkisiProjeksiyonu(nakitGun.value)
    nakitData.value = r.data
  } catch (err) {
    toastBildirim.hata(err?.response?.data?.message || err?.message || t('raporlar.nakitAkisiHata'))
  }
  nakitLoading.value = false
}

const sayi = (v, varsayilan = 0) => {
  const n = Number(v)
  return Number.isFinite(n) ? n : varsayilan
}

const senaryoHesapla = async () => {
  senaryoYukleniyor.value = true
  senaryoHata.value = ''
  try {
    const r = await raporAPI.nakitAkisiSenaryosu({
      gunSayisi: nakitGun.value,
      satisDegisimYuzde: sayi(senaryo.satisDegisimYuzde),
      tahsilatVadesiGun: Math.round(sayi(senaryo.tahsilatVadesiGun)),
      tahsilatOrani: sayi(senaryo.tahsilatOrani, 100),
      odemeErtelemeGun: Math.round(sayi(senaryo.odemeErtelemeGun)),
      ekAylikGider: sayi(senaryo.ekAylikGider),
      tekSeferlikYatirim: sayi(senaryo.tekSeferlikYatirim),
      aiYorum: true
    })
    senaryoSonuc.value = r.data || null
  } catch (err) {
    senaryoHata.value = err?.response?.data?.message || err?.message || t('raporlar.senaryoHata')
  } finally {
    senaryoYukleniyor.value = false
  }
}

onMounted(getNakitAkisi)
defineExpose({ getNakitAkisi, senaryoHesapla })
</script>

<style scoped>
.rapor-alt-baslik {
  margin-top: var(--space-6, 1.5rem);
  margin-bottom: var(--space-3, 0.75rem);
  color: var(--text-primary);
  font-size: var(--font-lg, 1.125rem);
}

.senaryo-bolum {
  margin-top: var(--space-8, 2rem);
  padding-top: var(--space-4, 1rem);
  border-top: 1px solid var(--border);
}

.senaryo-baslik-satir {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: var(--space-2, 0.5rem);
}

.senaryo-aciklama {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-sm, 0.875rem);
}

.senaryo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(11rem, 1fr));
  gap: var(--space-3, 0.75rem);
  margin: var(--space-4, 1rem) 0;
}

.senaryo-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1, 0.25rem);
  color: var(--text-secondary);
  font-size: var(--font-sm, 0.875rem);
}

.senaryo-aksiyon {
  display: flex;
  justify-content: flex-end;
  margin-bottom: var(--space-4, 1rem);
}

.senaryo-sonuc {
  display: flex;
  flex-direction: column;
  gap: var(--space-3, 0.75rem);
}

.senaryo-uyarilar {
  display: flex;
  flex-direction: column;
  gap: var(--space-2, 0.5rem);
}

.senaryo-ai-yorum {
  padding: var(--space-3, 0.75rem);
  border: 1px solid var(--accent-border, var(--border));
  border-radius: var(--radius-md, 0.5rem);
  background: var(--accent-soft, var(--bg-secondary));
}

.senaryo-ai-baslik {
  display: flex;
  align-items: center;
  gap: var(--space-2, 0.5rem);
  margin-bottom: var(--space-2, 0.5rem);
  color: var(--accent-text);
  font-weight: var(--weight-semibold, 600);
  font-size: var(--font-sm, 0.875rem);
}

.senaryo-kaynak {
  margin-left: auto;
  color: var(--text-secondary);
  font-size: var(--font-xs, 0.75rem);
  font-weight: var(--weight-medium, 500);
}

.senaryo-ai-metin {
  margin: 0;
  color: var(--text-primary);
  line-height: 1.5;
  font-size: var(--font-sm, 0.875rem);
}

.senaryo-maliyet-uyari {
  margin: var(--space-2, 0.5rem) 0 0;
  color: var(--warning-on-soft, var(--warning));
  font-size: var(--font-xs, 0.75rem);
}

@media (pointer: coarse) {
  .senaryo-alan :deep(input) {
    min-height: var(--dokunma-hedef, 2.75rem);
  }
}
</style>
