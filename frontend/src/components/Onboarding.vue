<template>
  <section
    v-if="adimlar.length > 0"
    class="onboarding"
    data-test="onboarding"
    :aria-labelledby="baslikId"
  >
    <div class="onboard-kart">
      <div class="onboard-ust">
        <span
          class="onboard-ikon-kutu"
          aria-hidden="true"
        >
          <i class="pi pi-bolt onboard-ikon" />
        </span>
        <h2
          :id="baslikId"
          class="onboard-baslik"
        >
          {{ $t('onboarding.hosGeldiniz') }}
        </h2>
        <p class="onboard-aciklama">
          {{ $t('onboarding.bosSistem') }}
        </p>
      </div>

      <ol class="onboard-adimlar">
        <li
          v-for="(adim, i) in adimlar"
          :key="adim.path"
          class="adim"
          :class="{ tamamlandi: adim.tamam }"
          data-test="onboarding-adim"
        >
          <span
            class="adim-no"
            :class="{ 'adim-yesil': adim.tamam }"
            aria-hidden="true"
          >
            <i
              v-if="adim.tamam"
              class="pi pi-check"
            />
            <template v-else>{{ i + 1 }}</template>
          </span>
          <div class="adim-icerik">
            <strong class="adim-baslik">{{ adim.baslik }}</strong>
            <p class="adim-aciklama">
              {{ adim.aciklama }}
            </p>
            <Button
              :label="adim.buton"
              :icon="adim.ikon"
              class="p-button-sm p-button-outlined adim-buton"
              data-test="onboarding-adim-buton"
              @click="adimTikla(adim)"
            />
          </div>
        </li>
      </ol>

      <div class="onboard-alt">
        <button
          type="button"
          class="onboard-atla"
          data-test="onboarding-atla"
          @click="atla"
        >
          {{ $t('onboarding.atla') }}
        </button>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, useId } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../stores/authStore.js'
import { rotaErisilebilirMi } from '../config/rotaErisim.js'

const TAMAM_ANAHTAR = 'raspel_onboarding_tamam'
const ESKI_ANAHTAR = 'raspel_erp_onboarding_atlandi'

const router = useRouter()
const { t } = useI18n()
const emit = defineEmits(['atla'])
const baslikId = useId()

// Onboarding bileseni izole testlerde pinia olmadan mount edilebilir; o
// durumda tum adimlar varsayilan olarak gosterilir.
let authStore = null
try {
  authStore = useAuthStore()
} catch {
  authStore = null
}

// Adimlar yalnizca kullanicinin hedef rotaya erisimi varsa gosterilir
// (ADMIN tum adimlari gorur; kisitli roller /yetki-reddi'ne yonlendirilmez).
const adimlar = computed(() => [
  {
    baslik: t('onboarding.adim1Baslik'),
    aciklama: t('onboarding.adim1Aciklama'),
    buton: t('onboarding.adim1Buton'),
    ikon: 'pi pi-building',
    tamam: false,
    path: '/sirketler'
  },
  {
    baslik: t('onboarding.adim2Baslik'),
    aciklama: t('onboarding.adim2Aciklama'),
    buton: t('onboarding.adim2Buton'),
    ikon: 'pi pi-users',
    tamam: false,
    path: '/cari-hesaplar'
  },
  {
    baslik: t('onboarding.adim3Baslik'),
    aciklama: t('onboarding.adim3Aciklama'),
    buton: t('onboarding.adim3Buton'),
    ikon: 'pi pi-box',
    tamam: false,
    path: '/stoklar'
  },
  {
    baslik: t('onboarding.adim4Baslik'),
    aciklama: t('onboarding.adim4Aciklama'),
    buton: t('onboarding.adim4Buton'),
    ikon: 'pi pi-file',
    tamam: false,
    path: '/faturalar'
  }
].filter((adim) => rotaErisilebilirMi(authStore, adim.path)))

const adimTikla = (adim) => {
  router.push(adim.path)
}

// "Atla" kalici olarak kapatir: eski ve yeni anahtar birlikte yazilir.
const atla = () => {
  try {
    localStorage.setItem(TAMAM_ANAHTAR, '1')
    localStorage.setItem(ESKI_ANAHTAR, '1')
  } catch {
    /* depolama kapaliysa oturum boyunca Dashboard gizler */
  }
  emit('atla')
}
</script>

<style scoped>
.onboarding {
  display: flex;
  justify-content: center;
  padding: var(--space-6) 0;
}
.onboard-kart {
  width: 100%;
  max-width: 560px;
  min-width: 0;
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-panel);
  padding: var(--space-8);
  box-shadow: var(--shadow-kart);
}
.onboard-ust {
  text-align: center;
  margin-bottom: var(--space-5);
}
.onboard-ikon-kutu {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: var(--dokunma-hedef);
  height: var(--dokunma-hedef);
  margin-bottom: var(--space-3);
  border-radius: var(--radius-pill);
  background: var(--accent-soft);
  color: var(--accent-text);
}
.onboard-ikon {
  font-size: var(--font-2xl);
  line-height: 1;
}
.onboard-baslik {
  margin: 0 0 var(--space-2);
  font-size: var(--font-2xl);
  line-height: 1.25;
  color: var(--text-primary);
}
.onboard-aciklama {
  margin: 0;
  font-size: var(--font-lg);
  line-height: 1.5;
  color: var(--text-secondary);
}
.onboard-adimlar {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  margin: 0 0 var(--space-5);
  padding: 0;
  list-style: none;
}
.adim {
  display: flex;
  align-items: flex-start;
  gap: var(--space-5);
  min-width: 0;
  padding: var(--space-5);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  background: var(--bg-muted);
}
.adim-no {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: var(--radius-pill);
  background: var(--accent-soft-strong);
  color: var(--accent-text);
  font-size: var(--font-lg);
  font-weight: var(--weight-bold);
}
.adim-no.adim-yesil {
  background: var(--success-soft);
  color: var(--success-on-soft);
}
.adim-icerik {
  flex: 1;
  min-width: 0;
}
.adim-baslik {
  display: block;
  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.adim-aciklama {
  margin: var(--space-1) 0 var(--space-3);
  font-size: var(--font-md);
  line-height: 1.5;
  color: var(--text-secondary);
  overflow-wrap: anywhere;
}
.adim-buton {
  min-height: 36px;
}
.onboard-alt {
  display: flex;
  justify-content: center;
  padding-top: var(--space-5);
  border-top: 1px solid var(--border);
}
.onboard-atla {
  min-height: var(--dokunma-hedef);
  padding: var(--space-2) var(--space-4);
  border: 0;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font: inherit;
  font-size: var(--font-md);
  text-decoration: underline;
  text-underline-offset: 2px;
  cursor: pointer;
}
.onboard-atla:hover {
  color: var(--text-primary);
  background: var(--bg-muted);
}
@media (max-width: 640px) {
  .onboarding {
    padding: var(--space-3) 0;
  }
  .onboard-kart {
    padding: var(--space-6) var(--space-4);
  }
  .onboard-ust {
    margin-bottom: var(--space-6);
  }
  .adim {
    gap: var(--space-4);
    padding: var(--space-4);
  }
  .adim-buton {
    min-height: var(--dokunma-hedef);
  }
}
</style>
