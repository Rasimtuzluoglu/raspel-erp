<template>
  <div
    class="anket-sayfa"
    data-test="anket-sayfa"
  >
    <div class="anket-kart">
      <div class="anket-marka">
        <i
          class="pi pi-comments"
          aria-hidden="true"
        />
        <span>{{ t('crmAnket.baslikFallback') }}</span>
      </div>

      <div
        v-if="yukleniyor"
        class="anket-durum"
        role="status"
        aria-live="polite"
        data-test="anket-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner anket-durum-ikon"
          aria-hidden="true"
        />
        <p class="anket-durum-metin">
          {{ t('crmAnket.yukleniyor') }}
        </p>
      </div>

      <div
        v-else-if="durum === 'gecersiz'"
        class="anket-durum"
        role="alert"
        data-test="anket-gecersiz"
      >
        <i
          class="pi pi-exclamation-triangle anket-durum-ikon anket-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h1 class="anket-baslik">
          {{ t('crmAnket.gecersizBaslik') }}
        </h1>
        <p class="anket-durum-metin">
          {{ t('crmAnket.gecersizMesaj') }}
        </p>
      </div>

      <div
        v-else-if="durum === 'zaten'"
        class="anket-durum"
        role="status"
        data-test="anket-zaten"
      >
        <i
          class="pi pi-check-circle anket-durum-ikon anket-durum-ikon--basari"
          aria-hidden="true"
        />
        <h1 class="anket-baslik">
          {{ t('crmAnket.zatenBaslik') }}
        </h1>
        <p class="anket-durum-metin">
          {{ t('crmAnket.zatenMesaj') }}
        </p>
      </div>

      <div
        v-else-if="durum === 'tesekkur'"
        class="anket-durum"
        role="status"
        data-test="anket-tesekkur"
      >
        <i
          class="pi pi-check-circle anket-durum-ikon anket-durum-ikon--basari"
          aria-hidden="true"
        />
        <h1 class="anket-baslik">
          {{ t('crmAnket.tesekkurBaslik') }}
        </h1>
        <p class="anket-durum-metin">
          {{ t('crmAnket.tesekkurMesaj') }}
        </p>
      </div>

      <div
        v-else-if="durum === 'hata'"
        class="anket-durum"
        role="alert"
        data-test="anket-yukleme-hatasi"
      >
        <i
          class="pi pi-exclamation-triangle anket-durum-ikon anket-durum-ikon--uyari"
          aria-hidden="true"
        />
        <p class="anket-durum-metin">
          {{ yuklemeHata || t('crmAnket.yuklemeHata') }}
        </p>
        <Button
          :label="t('common.tekrarDene')"
          icon="pi pi-refresh"
          outlined
          data-test="anket-tekrar-dene"
          @click="yukle"
        />
      </div>

      <form
        v-else
        class="anket-form"
        novalidate
        data-test="anket-form"
        @submit.prevent="gonder"
      >
        <h1 class="anket-baslik">
          {{ anket?.baslik || t('crmAnket.baslikFallback') }}
        </h1>
        <p
          v-if="anket?.aciklama"
          class="anket-aciklama"
        >
          {{ anket.aciklama }}
        </p>

        <div class="anket-soru">
          <p class="anket-soru-metni">
            {{ anket?.tur === 'NPS' ? t('crmAnket.npsSoru') : t('crmAnket.csatSoru') }}
          </p>

          <div
            v-if="anket?.tur === 'NPS'"
            class="nps-olcek"
            role="group"
            :aria-label="t('crmAnket.npsSoru')"
          >
            <button
              v-for="n in npsPuanlar"
              :key="n"
              type="button"
              class="puan-buton"
              :class="{ 'puan-buton--secili': puan === n }"
              :aria-pressed="puan === n ? 'true' : 'false'"
              :aria-label="t('crmAnket.puanEtiket', { puan: n })"
              :data-test="`anket-puan-${n}`"
              @click="puanSec(n)"
            >
              {{ n }}
            </button>
          </div>

          <div
            v-else
            class="csat-olcek"
            role="group"
            :aria-label="t('crmAnket.csatSoru')"
          >
            <button
              v-for="n in csatPuanlar"
              :key="n"
              type="button"
              class="csat-buton"
              :class="{ 'csat-buton--secili': puan === n }"
              :aria-pressed="puan === n ? 'true' : 'false'"
              :aria-label="t('crmAnket.yildizEtiket', { puan: n })"
              :data-test="`anket-puan-${n}`"
              @click="puanSec(n)"
            >
              <i
                :class="puan != null && puan >= n ? 'pi pi-star-fill' : 'pi pi-star'"
                aria-hidden="true"
              />
              <span class="csat-sayi">{{ n }}</span>
            </button>
          </div>

          <div class="olcek-uclar">
            <span>{{ anket?.tur === 'NPS' ? t('crmAnket.npsDusuk') : t('crmAnket.csatCokKotu') }}</span>
            <span>{{ anket?.tur === 'NPS' ? t('crmAnket.npsYuksek') : t('crmAnket.csatMukemmel') }}</span>
          </div>
        </div>

        <div class="anket-alan">
          <label
            class="anket-etiket"
            for="anket-yorum"
          >{{ t('crmAnket.yorumBaslik') }}</label>
          <Textarea
            id="anket-yorum"
            v-model="yorum"
            rows="4"
            class="w-full"
            :placeholder="t('crmAnket.yorumPlaceholder')"
            data-test="anket-yorum"
          />
        </div>

        <p
          v-if="hata"
          class="anket-hata"
          role="alert"
          data-test="anket-hata"
        >
          {{ hata }}
        </p>

        <Button
          type="submit"
          class="anket-gonder"
          :label="gonderiliyor ? t('crmAnket.gonderiliyor') : t('crmAnket.gonder')"
          icon="pi pi-send"
          :loading="gonderiliyor"
          :disabled="gonderiliyor"
          data-test="anket-gonder"
        />

        <p class="anket-not">
          {{ t('crmAnket.gizlilikNotu') }}
        </p>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import Textarea from 'primevue/textarea'
import { crmZekaAPI } from '../api/index.js'

const route = useRoute()
const { t } = useI18n()

const npsPuanlar = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10]
const csatPuanlar = [1, 2, 3, 4, 5]

const yukleniyor = ref(true)
const yuklemeHata = ref('')
const hata = ref('')
const durum = ref('form')
const anket = ref(null)
const puan = ref(null)
const yorum = ref('')
const gonderiliyor = ref(false)

const token = computed(() => {
  const raw = route?.params?.token
  return raw == null ? '' : String(raw)
})

const yukle = async () => {
  yuklemeHata.value = ''
  hata.value = ''
  puan.value = null
  yorum.value = ''
  anket.value = null
  durum.value = 'form'
  if (!token.value) {
    durum.value = 'gecersiz'
    yukleniyor.value = false
    return
  }
  yukleniyor.value = true
  try {
    const r = await crmZekaAPI.anketPublic(token.value)
    const d = r?.data || null
    if (!d || d.durum === 'GECERSIZ') {
      durum.value = 'gecersiz'
      return
    }
    if (d.durum === 'TAMAMLANDI' || d.zatenCevaplandi) {
      durum.value = 'zaten'
      return
    }
    anket.value = d
  } catch (err) {
    const status = err?.response?.status
    if (status === 400 || status === 404) {
      durum.value = 'gecersiz'
    } else {
      durum.value = 'hata'
      yuklemeHata.value = err?.response?.data?.message || t('crmAnket.yuklemeHata')
    }
  } finally {
    yukleniyor.value = false
  }
}

const puanSec = (deger) => {
  puan.value = deger
  if (hata.value === t('crmAnket.puanSecGerekli')) hata.value = ''
}

const gonder = async () => {
  if (puan.value === null || puan.value === undefined) {
    hata.value = t('crmAnket.puanSecGerekli')
    return
  }
  hata.value = ''
  gonderiliyor.value = true
  try {
    const r = await crmZekaAPI.anketCevapla(token.value, {
      puan: puan.value,
      yorum: String(yorum.value || '').trim()
    })
    if (r?.data && r.data.basarili === false) {
      throw new Error('basarisiz')
    }
    durum.value = 'tesekkur'
  } catch (err) {
    hata.value = err?.response?.data?.message || t('crmAnket.gonderilemedi')
  } finally {
    gonderiliyor.value = false
  }
}

onMounted(yukle)
</script>

<style scoped>
.anket-sayfa {
  min-height: 100vh;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: var(--space-8) var(--space-4) calc(var(--space-8) + env(safe-area-inset-bottom, 0px));
  background: var(--bg-primary);
  color: var(--text-primary);
  box-sizing: border-box;
}
.anket-kart {
  width: 100%;
  max-width: 560px;
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding: var(--space-6);
  border: 1px solid var(--border);
  border-radius: var(--radius-panel);
  background: var(--bg-card);
  box-shadow: var(--shadow-kart);
  min-width: 0;
}
.anket-marka {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--accent-text);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.anket-durum {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-6) var(--space-2);
  text-align: center;
}
.anket-durum-ikon {
  font-size: var(--font-48);
  color: var(--text-muted);
  line-height: 1;
}
.anket-durum-ikon--basari {
  color: var(--success);
}
.anket-durum-ikon--uyari {
  color: var(--warning);
}
.anket-durum-metin {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--text-secondary);
  line-height: 1.55;
  max-width: 44ch;
}
.anket-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}
.anket-baslik {
  margin: 0;
  font-size: var(--font-2xl);
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -0.02em;
  line-height: 1.25;
  overflow-wrap: anywhere;
}
.anket-aciklama {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--text-secondary);
  line-height: 1.55;
  overflow-wrap: anywhere;
}
.anket-soru {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-muted);
}
.anket-soru-metni {
  margin: 0;
  font-size: var(--font-lg);
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1.45;
}
.nps-olcek {
  display: grid;
  grid-template-columns: repeat(11, minmax(0, 1fr));
  gap: var(--space-2);
}
.csat-olcek {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--space-2);
}
.puan-buton,
.csat-buton {
  appearance: none;
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--space-1);
  min-height: var(--dokunma-hedef);
  min-width: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-1);
  border: 1px solid var(--border-strong, var(--border));
  border-radius: var(--radius-md);
  background: var(--bg-card);
  color: var(--text-primary);
  font-family: inherit;
  font-size: var(--font-sm);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  cursor: pointer;
  transition: background-color var(--dur-fast) ease, border-color var(--dur-fast) ease, color var(--dur-fast) ease;
}
.puan-buton:hover,
.csat-buton:hover {
  border-color: var(--accent-border);
  background: var(--accent-soft);
}
.puan-buton--secili,
.csat-buton--secili {
  border-color: var(--accent);
  background: var(--accent);
  color: var(--accent-contrast);
}
.puan-buton:focus-visible,
.csat-buton:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.csat-buton {
  min-height: calc(var(--dokunma-hedef) + var(--space-3));
  font-size: var(--font-lg);
}
.csat-sayi {
  font-size: var(--font-xs);
  font-weight: 600;
}
.olcek-uclar {
  display: flex;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--font-xs);
  color: var(--text-muted);
}
.anket-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.anket-etiket {
  font-size: var(--font-sm);
  font-weight: 600;
  color: var(--text-secondary);
}
.w-full {
  width: 100%;
}
.anket-hata {
  margin: 0;
  padding: var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-md);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-sm);
}
.anket-gonder {
  min-height: var(--dokunma-hedef);
  width: 100%;
}
.anket-not {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-align: center;
  line-height: 1.5;
}
@media (max-width: 480px) {
  .anket-sayfa {
    padding: var(--space-4) var(--space-3) calc(var(--space-6) + env(safe-area-inset-bottom, 0px));
  }
  .anket-kart {
    padding: var(--space-5);
    border-radius: var(--radius-lg);
  }
  .nps-olcek {
    grid-template-columns: repeat(6, minmax(0, 1fr));
  }
  .anket-baslik {
    font-size: var(--font-xl);
  }
  .anket-durum-ikon {
    font-size: var(--font-36);
  }
}
@media (prefers-reduced-motion: reduce) {
  .puan-buton,
  .csat-buton {
    transition: none;
  }
}
</style>
