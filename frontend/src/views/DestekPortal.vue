<template>
  <div
    class="portal-sayfa"
    data-test="destek-portal"
  >
    <div class="portal-kart">
      <div class="portal-marka">
        <i
          class="pi pi-headphones"
          aria-hidden="true"
        />
        <span>{{ t('destekPortal.marka') }}</span>
      </div>

      <div
        v-if="yukleniyor"
        class="portal-durum"
        role="status"
        aria-live="polite"
        data-test="portal-yukleniyor"
      >
        <i
          class="pi pi-spin pi-spinner portal-durum-ikon"
          aria-hidden="true"
        />
        <p class="portal-durum-metin">
          {{ t('destekPortal.yukleniyor') }}
        </p>
      </div>

      <div
        v-else-if="gecersiz"
        class="portal-durum"
        role="alert"
        data-test="portal-gecersiz"
      >
        <i
          class="pi pi-exclamation-triangle portal-durum-ikon portal-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h1 class="portal-baslik">
          {{ t('destekPortal.gecersizBaslik') }}
        </h1>
        <p class="portal-durum-metin">
          {{ t('destekPortal.gecersizMesaj') }}
        </p>
      </div>

      <div
        v-else-if="hata"
        class="portal-durum"
        role="alert"
        data-test="portal-hata"
      >
        <i
          class="pi pi-exclamation-triangle portal-durum-ikon portal-durum-ikon--uyari"
          aria-hidden="true"
        />
        <h1 class="portal-baslik">
          {{ t('destekPortal.hataBaslik') }}
        </h1>
        <p class="portal-durum-metin">
          {{ hata }}
        </p>
        <Button
          :label="t('destekPortal.tekrarDene')"
          icon="pi pi-refresh"
          outlined
          data-test="portal-tekrar-dene"
          @click="yukle"
        />
      </div>

      <template v-else-if="talep">
        <header class="portal-ust">
          <p class="portal-no">
            {{ talep.talepNo }}
          </p>
          <h1 class="portal-baslik">
            {{ talep.konu }}
          </h1>
          <div class="portal-etiketler">
            <Tag
              :value="durumEtiketi(talep.durum)"
              :severity="durumSeverity(talep.durum)"
              data-test="portal-durum"
            />
            <Tag
              :value="oncelikEtiketi(talep.oncelik)"
              :severity="oncelikSeverity(talep.oncelik)"
              data-test="portal-oncelik"
            />
          </div>
          <p
            v-if="talep.olusturmaTarihi"
            class="portal-tarih"
          >
            {{ t('destekPortal.olusturma') }}: {{ formatTarihSaat(talep.olusturmaTarihi) }}
          </p>
        </header>

        <section
          class="portal-mesajlar"
          :aria-label="t('destekPortal.mesajlar')"
        >
          <h2 class="portal-alt-baslik">
            {{ t('destekPortal.mesajlar') }}
          </h2>
          <p
            v-if="!gorunenMesajlar.length"
            class="portal-bos"
            data-test="portal-mesaj-yok"
          >
            {{ t('destekPortal.mesajYok') }}
          </p>
          <div
            v-else
            class="portal-mesaj-listesi"
            role="log"
            aria-live="polite"
            data-test="portal-mesajlar"
          >
            <article
              v-for="mesaj in gorunenMesajlar"
              :key="mesaj.id"
              class="portal-mesaj"
              :class="`portal-mesaj--${mesaj.yon === 'AJAN' ? 'ajan' : 'musteri'}`"
            >
              <header class="portal-mesaj-ust">
                <span class="portal-mesaj-yon">{{ yonEtiketi(mesaj.yon) }}</span>
                <time class="portal-mesaj-saat">{{ formatTarihSaat(mesaj.olusturmaTarihi) }}</time>
              </header>
              <p class="portal-mesaj-icerik">
                {{ mesaj.icerik }}
              </p>
            </article>
          </div>
        </section>

        <form
          class="portal-yanit"
          novalidate
          data-test="portal-yanit-form"
          @submit.prevent="yanitGonder"
        >
          <label
            class="portal-alt-baslik"
            for="portal-yanit-alani"
          >{{ t('destekPortal.yanitBaslik') }}</label>
          <Textarea
            id="portal-yanit-alani"
            v-model="yanit"
            rows="4"
            class="w-full"
            :placeholder="t('destekPortal.yanitPlaceholder')"
            :disabled="gonderiliyor"
            data-test="portal-yanit"
          />
          <p
            v-if="yanitHata"
            class="portal-hata-metin"
            role="alert"
            data-test="portal-yanit-hata"
          >
            {{ yanitHata }}
          </p>
          <p
            v-else-if="gonderildiBilgi"
            class="portal-basari-metin"
            role="status"
            data-test="portal-yanit-basarili"
          >
            <i
              class="pi pi-check-circle"
              aria-hidden="true"
            />
            {{ t('destekPortal.gonderildi') }}
          </p>
          <Button
            type="submit"
            :label="t('destekPortal.gonder')"
            icon="pi pi-send"
            :loading="gonderiliyor"
            data-test="portal-gonder"
          />
        </form>
      </template>

      <p class="portal-alt-bilgi">
        {{ t('destekPortal.altBilgi') }}
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import Textarea from 'primevue/textarea'
import Tag from 'primevue/tag'
import { destekAPI } from '../api/index.js'
import { formatTarihSaat } from '../utils/format.js'

const { t } = useI18n()
const route = useRoute()

const token = computed(() => String(route?.params?.token || ''))
const yukleniyor = ref(true)
const gecersiz = ref(false)
const hata = ref('')
const veri = ref(null)
const yanit = ref('')
const yanitHata = ref('')
const gonderiliyor = ref(false)
const gonderildiBilgi = ref(false)

const talep = computed(() => veri.value?.talep || null)
const gorunenMesajlar = computed(() => {
  const liste = Array.isArray(veri.value?.mesajlar) ? veri.value.mesajlar : []
  return liste.filter((m) => m.yon === 'MUSTERI' || m.yon === 'AJAN')
})

const durumEtiketi = (durum) =>
  ({
    YENI: t('destekPortal.durumYENI'),
    ACIK: t('destekPortal.durumACIK'),
    BEKLEMEDE: t('destekPortal.durumBEKLEMEDE'),
    COZULDU: t('destekPortal.durumCOZULDU'),
    KAPALI: t('destekPortal.durumKAPALI')
  })[durum] || durum || '-'

const durumSeverity = (durum) =>
  ({
    YENI: 'info',
    ACIK: 'warn',
    BEKLEMEDE: 'secondary',
    COZULDU: 'success',
    KAPALI: 'contrast'
  })[durum] || 'secondary'

const oncelikEtiketi = (oncelik) =>
  ({
    DUSUK: t('destekPortal.oncelikDUSUK'),
    NORMAL: t('destekPortal.oncelikNORMAL'),
    YUKSEK: t('destekPortal.oncelikYUKSEK'),
    ACIL: t('destekPortal.oncelikACIL')
  })[oncelik] || oncelik || '-'

const oncelikSeverity = (oncelik) =>
  ({
    DUSUK: 'secondary',
    NORMAL: 'info',
    YUKSEK: 'warn',
    ACIL: 'danger'
  })[oncelik] || 'secondary'

const yonEtiketi = (yon) =>
  yon === 'AJAN' ? t('destekPortal.yonAJAN') : t('destekPortal.yonMUSTERI')

const hataMetni = (e, varsayilan) => e?.response?.data?.message || varsayilan
const gecersizMi = (e) => {
  const durum = e?.response?.status
  return durum === 400 || durum === 404
}

const yukle = async () => {
  if (!token.value) {
    yukleniyor.value = false
    gecersiz.value = true
    return
  }
  yukleniyor.value = true
  gecersiz.value = false
  hata.value = ''
  try {
    const res = await destekAPI.portalTalep(token.value)
    veri.value = res?.data || null
    if (!veri.value?.talep) {
      yukleniyor.value = false
      gecersiz.value = true
    }
  } catch (e) {
    if (gecersizMi(e)) gecersiz.value = true
    else hata.value = hataMetni(e, t('destekPortal.hataMesaj'))
  } finally {
    yukleniyor.value = false
  }
}

const yanitGonder = async () => {
  if (gonderiliyor.value) return
  const icerik = yanit.value.trim()
  yanitHata.value = ''
  gonderildiBilgi.value = false
  if (!icerik) {
    yanitHata.value = t('destekPortal.yanitBos')
    return
  }
  gonderiliyor.value = true
  try {
    const res = await destekAPI.portalMesajGonder(token.value, icerik)
    const donen = res?.data
    if (donen?.talep) veri.value = { talep: donen.talep, mesajlar: Array.isArray(donen.mesajlar) ? donen.mesajlar : veri.value?.mesajlar }
    else if (Array.isArray(donen?.mesajlar)) veri.value = { talep: veri.value?.talep, mesajlar: donen.mesajlar }
    yanit.value = ''
    gonderildiBilgi.value = true
  } catch (e) {
    if (gecersizMi(e)) gecersiz.value = true
    else yanitHata.value = hataMetni(e, t('destekPortal.gonderilemedi'))
  } finally {
    gonderiliyor.value = false
  }
}

onMounted(yukle)
</script>

<style scoped>
.portal-sayfa {
  min-height: 100vh;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: var(--space-8) var(--space-4) calc(var(--space-8) + env(safe-area-inset-bottom, 0px));
  background: var(--bg-primary);
  color: var(--text-primary);
  box-sizing: border-box;
}
.portal-kart {
  width: 100%;
  max-width: 680px;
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
.portal-marka {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--font-xs);
  font-weight: 700;
  color: var(--accent-text);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.portal-durum {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-6) var(--space-2);
  text-align: center;
}
.portal-durum-ikon {
  font-size: var(--font-48);
  color: var(--text-muted);
  line-height: 1;
}
.portal-durum-ikon--uyari {
  color: var(--warning);
}
.portal-durum-metin {
  margin: 0;
  font-size: var(--font-lg);
  color: var(--text-secondary);
  line-height: 1.55;
  max-width: 44ch;
}
.portal-ust {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.portal-no {
  margin: 0;
  font-size: var(--font-xs);
  font-weight: var(--weight-bold);
  color: var(--accent-text);
  font-variant-numeric: tabular-nums;
}
.portal-baslik {
  margin: 0;
  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
  letter-spacing: -0.02em;
  line-height: 1.25;
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.portal-etiketler {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.portal-tarih {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}
.portal-mesajlar {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.portal-alt-baslik {
  margin: 0;
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.portal-bos {
  margin: 0;
  padding: var(--space-4);
  border: 1px dashed var(--border);
  border-radius: var(--radius-md);
  text-align: center;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
.portal-mesaj-listesi {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  max-height: 420px;
  overflow-y: auto;
  padding: var(--space-1);
}
.portal-mesaj {
  max-width: 88%;
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
  min-width: 0;
}
.portal-mesaj--musteri {
  align-self: flex-end;
  background: var(--accent-soft);
  border-color: var(--accent-border);
}
.portal-mesaj--ajan {
  align-self: flex-start;
}
.portal-mesaj-ust {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-bottom: var(--space-1);
  font-size: var(--font-2xs);
  color: var(--text-muted);
}
.portal-mesaj-yon {
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
}
.portal-mesaj-saat {
  margin-left: auto;
  font-variant-numeric: tabular-nums;
}
.portal-mesaj-icerik {
  margin: 0;
  font-size: var(--font-md);
  line-height: 1.55;
  color: var(--text-primary);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.portal-yanit {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  padding: var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  background: var(--bg-secondary);
}
.portal-hata-metin {
  margin: 0;
  font-size: var(--font-sm);
  color: var(--danger-text);
}
.portal-basari-metin {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  margin: 0;
  font-size: var(--font-sm);
  color: var(--success-text);
}
.portal-alt-bilgi {
  margin: 0;
  font-size: var(--font-xs);
  color: var(--text-muted);
  text-align: center;
  line-height: 1.5;
}
@media (max-width: 640px) {
  .portal-sayfa {
    padding: var(--space-4) var(--space-3) calc(var(--space-6) + env(safe-area-inset-bottom, 0px));
  }
  .portal-kart {
    padding: var(--space-4);
    gap: var(--space-4);
  }
  .portal-baslik {
    font-size: var(--font-xl);
  }
  .portal-mesaj {
    max-width: 95%;
  }
}
</style>
