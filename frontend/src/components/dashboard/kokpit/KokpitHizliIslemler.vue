<template>
  <PanelKart
    class="kokpit-hizli-islemler"
    data-test="kokpit-hizli-islemler"
    boyut="kompakt"
    kompakt-baslik
    :baslik="t('dashboard.hizliIslemler')"
    :aria-label="t('dashboard.hizliIslemler')"
  >
    <div
      v-if="gorunurIslemVar"
      class="hizli-liste"
    >
      <Button
        v-if="finansYazabilir"
        type="button"
        class="hizli-islem hizli-islem--birincil h-auto focus-visible:ring-0"
        data-test="hizli-tahsilat"
        @click="emit('tahsilat')"
      >
        <span
          class="hizli-ikon"
          aria-hidden="true"
        >
          <i class="pi pi-wallet" />
        </span>
        <span class="hizli-etiket">{{ t('dashboard.kokpitTahsilat') }}</span>
        <i
          class="pi pi-angle-right hizli-ok"
          aria-hidden="true"
        />
      </Button>

      <Button
        v-if="finansYazabilir"
        type="button"
        variant="outline"
        class="hizli-islem h-auto focus-visible:ring-0"
        data-test="hizli-odeme"
        @click="emit('odeme')"
      >
        <span
          class="hizli-ikon"
          aria-hidden="true"
        >
          <i class="pi pi-credit-card" />
        </span>
        <span class="hizli-etiket">{{ t('dashboard.kokpitHizliOdeme') }}</span>
        <i
          class="pi pi-angle-right hizli-ok"
          aria-hidden="true"
        />
      </Button>

      <Button
        v-if="faturaAcilabilir"
        as-child
        variant="outline"
        class="hizli-islem h-auto focus-visible:ring-0"
        :class="{ 'hizli-islem--birincil': faturaBirincil }"
      >
        <router-link
          to="/faturalar?yeni=1"
          data-test="hizli-yeni-fatura"
        >
          <span
            class="hizli-ikon"
            aria-hidden="true"
          >
            <i class="pi pi-file-plus" />
          </span>
          <span class="hizli-etiket">{{ t('dashboard.yeniFatura') }}</span>
          <i
            class="pi pi-angle-right hizli-ok"
            aria-hidden="true"
          />
        </router-link>
      </Button>

      <Button
        v-if="masrafAcilabilir"
        as-child
        variant="outline"
        class="hizli-islem h-auto focus-visible:ring-0"
      >
        <router-link
          to="/masraflar?yeni=1"
          data-test="hizli-masraf"
        >
          <span
            class="hizli-ikon"
            aria-hidden="true"
          >
            <i class="pi pi-receipt" />
          </span>
          <span class="hizli-etiket">{{ t('dashboard.kokpitHizliMasraf') }}</span>
          <i
            class="pi pi-angle-right hizli-ok"
            aria-hidden="true"
          />
        </router-link>
      </Button>

      <Button
        v-if="onayGorebilir"
        type="button"
        variant="outline"
        class="hizli-islem h-auto focus-visible:ring-0"
        data-test="hizli-onaylar"
        @click="emit('onaylar')"
      >
        <span
          class="hizli-ikon"
          aria-hidden="true"
        >
          <i class="pi pi-check-square" />
        </span>
        <span class="hizli-etiket">{{ t('dashboard.onaylar') }}</span>
        <span
          v-if="bekleyenOnay > 0"
          class="hizli-islem-rozet"
        >{{ bekleyenOnay }}</span>
        <i
          v-else
          class="pi pi-angle-right hizli-ok"
          aria-hidden="true"
        />
      </Button>
    </div>
    <p
      v-else
      class="hizli-yetki-notu"
      role="status"
      data-test="hizli-yetki-yok"
    >
      {{ t('dashboard.hizliIslemYetkiYok') }}
    </p>
  </PanelKart>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { Button } from '@/components/ui/button'
import PanelKart from '../../PanelKart.vue'
import { useAuthStore } from '../../../stores/authStore.js'
import { rotaErisilebilirMi } from '../../../config/rotaErisim.js'

const props = defineProps({
  bekleyenOnay: { type: Number, default: 0 },
  onayGorebilir: { type: Boolean, default: false }
})

const emit = defineEmits(['tahsilat', 'odeme', 'onaylar'])
const { t } = useI18n()

// Izole testlerde pinia olmadan mount edilebilir; o durumda mevcut gorunum
// korunur (tum islemler gorunur). Uygulamada authStore her zaman hazirdir.
let authStore = null
try {
  authStore = useAuthStore()
} catch {
  authStore = null
}

const kullaniciVar = computed(() => !!(authStore && authStore.kullanici))
const adminMi = computed(() => authStore?.isAdmin === true || authStore?.kullanici?.role === 'ADMIN')
const rol = computed(() => authStore?.kullanici?.role)

// Hizli tahsilat/odeme ve masraf olusturma backend'de ADMIN/MUHASEBE rolune acik.
const finansYazabilir = computed(
  () => !kullaniciVar.value || adminMi.value || rol.value === 'MUHASEBE'
)

// "Yeni Fatura" once /faturalar listesine, ardindan /faturalar/yeni'ye gider.
const faturaAcilabilir = computed(
  () =>
    !kullaniciVar.value ||
    (rotaErisilebilirMi(authStore, '/faturalar') && rotaErisilebilirMi(authStore, '/faturalar/yeni'))
)

const masrafAcilabilir = computed(
  () => !kullaniciVar.value || (finansYazabilir.value && rotaErisilebilirMi(authStore, '/masraflar'))
)

// Finans aksiyonlari olmayan kullanicida tek kalan eylem "Yeni Fatura" ise
// kartin tek solid aksani o olur (ekranda tek CTA, ayni hiyerarsi kurali).
const faturaBirincil = computed(
  () =>
    faturaAcilabilir.value &&
    !finansYazabilir.value &&
    !masrafAcilabilir.value &&
    props.onayGorebilir !== true
)

const gorunurIslemVar = computed(
  () =>
    finansYazabilir.value ||
    faturaAcilabilir.value ||
    masrafAcilabilir.value ||
    props.onayGorebilir === true
)
</script>

<style scoped>
.kokpit-hizli-islemler {
  min-width: 0;
  height: 100%;
}
.hizli-liste {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
}
.hizli-yetki-notu {
  margin: 0;
  color: var(--text-secondary);
  font-size: var(--font-sm);
  line-height: 1.5;
}
.hizli-islem {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--space-2);
  width: 100%;
  min-height: 40px;
  padding: var(--space-3);
  border: 1px solid var(--surface-border, var(--border));
  border-radius: var(--radius-md);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: 600;
  text-decoration: none;
  text-align: left;
  cursor: pointer;
  transition:
    border-color var(--dur-fast) var(--ease-standard),
    background var(--dur-fast) var(--ease-standard),
    color var(--dur-fast) var(--ease-standard),
    box-shadow var(--dur-fast) var(--ease-standard);
}
/* Birincil eylem (Tahsilat) hero'daki tek solid aksan: KPI kartlari notr
   yuzeyde kalir, goz once buraya gider. */
.hizli-islem--birincil {
  grid-column: span 2;
  min-height: 56px;
  border-color: var(--accent);
  background: var(--accent);
  color: var(--accent-contrast);
}
.hizli-islem:last-child:nth-child(4) {
  grid-column: span 2;
}
.hizli-islem:hover,
.hizli-islem:focus-visible {
  border-color: var(--accent-border);
  background: var(--bg-secondary);
  color: var(--text-primary);
  box-shadow: var(--elev-1);
}
.hizli-islem--birincil:hover,
.hizli-islem--birincil:focus-visible {
  border-color: var(--accent-hover);
  background: var(--accent-hover);
  color: var(--accent-contrast);
  box-shadow: var(--elev-1);
}
.hizli-islem:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.hizli-islem i {
  flex-shrink: 0;
  font-size: var(--font-md);
}
.hizli-ikon {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  color: var(--text-secondary);
}
.hizli-islem--birincil .hizli-ikon {
  background: color-mix(in srgb, var(--accent-contrast) 14%, transparent);
  color: var(--accent-contrast);
}
.hizli-islem--birincil .hizli-etiket {
  font-size: var(--font-md);
  font-weight: 700;
  color: var(--accent-contrast);
}
.hizli-islem--birincil .hizli-ok {
  color: var(--accent-contrast);
}
.hizli-etiket {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.hizli-ok {
  color: var(--text-muted);
  font-size: var(--font-xs);
}
.hizli-islem-rozet {
  flex-shrink: 0;
  min-width: 18px;
  padding: 1px 5px;
  border-radius: var(--radius-pill);
  background: var(--danger-soft);
  color: var(--danger-on-soft);
  font-size: var(--font-xs);
  font-weight: 700;
  text-align: center;
}
@media (pointer: coarse) {
  .hizli-islem {
    min-height: 48px;
  }
  .hizli-islem--birincil {
    min-height: 58px;
  }
}
/* 901-1100 px: hero tek kolona iner, hizli islemler tam genislik alir.
   3 kolon ile 5 karar iki satira sigar (dikey alan ~%35 azalir). */
@media (min-width: 901px) and (max-width: 1100px) {
  .hizli-liste {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .hizli-islem--birincil {
    grid-column: span 1;
    min-height: 40px;
  }
  .hizli-islem--birincil .hizli-etiket {
    font-size: var(--font-xs);
  }
}
/* Tek aksiyon kaldiysa (or. yalniz fatura yazabilen kullanici) kartin tum
   genisligini kaplar; 1100px altindaki 3 kolonlu duzende de yarim satir kalmaz. */
.hizli-islem:only-child {
  grid-column: 1 / -1;
}
@media (prefers-reduced-motion: reduce) {
  .hizli-islem {
    transition: none;
  }
}
</style>
