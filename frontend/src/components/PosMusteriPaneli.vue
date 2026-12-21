<template>
  <div>
    <!-- Adim 1: Musteri -->
    <div class="pos-bolum">
      <button
        type="button"
        class="pos-bolum-baslik katlanir-baslik"
        :aria-expanded="musteriAcik"
        :title="musteriAcik ? t('hizliSatis.bolumKapat') : t('hizliSatis.bolumAc')"
        @click="$emit('update:musteriAcik', !musteriAcik)"
      >
        <span class="katlanir-sol">
          <i class="pi pi-user" /> {{ t('hizliSatis.musteri') }}
        </span>
        <i
          class="pi katlanir-ok"
          :class="musteriAcik ? 'pi-chevron-down' : 'pi-chevron-right'"
        />
      </button>
      <div
        v-show="musteriAcik"
        class="customer-field"
      >
        <AppSegment
          :model-value="musteriModu"
          :options="musteriModlari"
          boyut="md"
          tam-genislik
          :allow-empty="false"
          class="musteri-modu"
          :aria-etiketi="t('common.mod')"
          @update:model-value="$emit('update:musteriModu', $event)"
        />
        <template v-if="musteriModu === 'musteri'">
          <AutoComplete
            ref="musteriAutoRef"
            :model-value="musteriGiris"
            :suggestions="musteriOnerileri"
            option-label="ad"
            :placeholder="t('hizliSatis.musteriAra')"
            class="w-full"
            @update:model-value="$emit('update:musteriGiris', $event)"
            @complete="$emit('musteri-ara', $event)"
            @option-select="$emit('musteri-sec', $event)"
          >
            <template #option="slotProps">
              <div class="musteri-option">
                {{ slotProps.option.ad }}
                <span class="musteri-option-detay">{{
                  slotProps.option.vergiNo || slotProps.option.telefon
                }}</span>
              </div>
            </template>
          </AutoComplete>
          <div
            v-if="sonMusteriler.length"
            class="son-musteriler"
            data-test="son-musteriler"
          >
            <span class="son-musteriler-baslik">{{ t('hizliSatis.sonMusteriler') }}</span>
            <div class="son-musteriler-liste">
              <button
                v-for="m in sonMusteriler"
                :key="`son-musteri-${m.id}`"
                type="button"
                class="son-musteri-cip"
                :title="m.ad"
                data-test="son-musteri-cip"
                @click="$emit('son-musteri-sec', m)"
              >
                <i
                  class="pi pi-user"
                  aria-hidden="true"
                />
                <span class="son-musteri-ad">{{ m.ad }}</span>
              </button>
            </div>
          </div>
          <div
            v-if="seciliMusteri"
            class="secili-musteri-chip"
          >
            <i class="pi pi-user" />
            <span class="secili-musteri-ad">{{ seciliMusteri.ad }}</span>
            <button
              type="button"
              class="secili-musteri-sil"
              :title="t('hizliSatis.musteriyiKaldir')"
              @click="$emit('musteri-temizle')"
            >
              <i class="pi pi-times" />
            </button>
          </div>
          <div
            v-if="seciliMusteri"
            class="musteri-ozet"
          >
            <span
              v-if="musteriBakiyeMetni"
              class="musteri-ozet-kalem"
              :class="musteriBakiyeSinifi"
            >
              <i
                class="pi pi-wallet"
                aria-hidden="true"
              />
              {{ musteriBakiyeMetni }}
            </span>
            <span
              v-if="seciliMusteri.sadakatPuan != null"
              class="musteri-ozet-kalem musteri-puan"
            >
              <i
                class="pi pi-star"
                aria-hidden="true"
              />
              {{ t('hizliSatis.sadakatPuan', { puan: musteriPuanDegeri }) }}
            </span>
          </div>
          <div
            v-if="musteriBakiyeUyarisi"
            class="musteri-bakiye-uyari"
            :class="musteriBakiyeUyarisi.seviye"
          >
            <i :class="musteriBakiyeUyarisi.seviye === 'danger' ? 'pi pi-exclamation-triangle' : 'pi pi-info-circle'" />
            {{ musteriBakiyeUyarisi.mesaj }}
          </div>
          <div
            v-if="degisimIadeId"
            class="degisim-bilgi"
          >
            <i class="pi pi-shopping-cart" />
            <span>{{ t('hizliSatis.degisimBilgi', { id: degisimIadeId }) }}</span>
            <button
              type="button"
              class="degisim-kapat"
              :title="t('common.close')"
              @click="$emit('degisim-kapat')"
            >
              <i class="pi pi-times" />
            </button>
          </div>
          <Button
            :label="t('hizliSatis.yeni')"
            severity="secondary"
            size="small"
            @click="$emit('yeni-musteri')"
          />
        </template>
      </div>
    </div>

    <!-- Adim 2 (opsiyonel): Teslimat -->
    <div class="pos-bolum">
      <button
        type="button"
        class="pos-bolum-baslik katlanir-baslik"
        :aria-expanded="teslimatAcik"
        :title="teslimatAcik ? t('hizliSatis.bolumKapat') : t('hizliSatis.bolumAc')"
        @click="$emit('update:teslimatAcik', !teslimatAcik)"
      >
        <span class="katlanir-sol">
          <i
            class="pi katlanir-ok"
            :class="teslimatAcik ? 'pi-chevron-down' : 'pi-chevron-right'"
          />
          <i class="pi pi-truck" /> {{ t('hizliSatis.teslimat') }}
        </span>
        <span
          v-if="!teslimatAcik && seciliSofor"
          class="katlanir-rozet"
        >{{ seciliSofor.ad }}</span>
      </button>
      <template v-if="teslimatAcik">
        <p class="teslimat-ipucu">
          {{ t('hizliSatis.teslimatIpucu') }}
        </p>
        <div class="teslim-eden-alan">
          <label for="hizli-teslim-sofor">{{ t('hizliSatis.sofor') }}</label>
          <Dropdown
            id="hizli-teslim-sofor"
            :model-value="seciliSofor"
            :options="soforler"
            option-label="ad"
            :loading="soforlerYukleniyor"
            filter
            :show-clear="true"
            :placeholder="t('hizliSatis.soforSecin')"
            class="w-full"
            @update:model-value="$emit('update:seciliSofor', $event)"
          >
            <template #option="s">
              <div class="personel-opsiyon">
                <i class="pi pi-user" />
                <span>{{ s.option.ad }}</span>
                <span
                  v-if="s.option.rol && s.option.rol !== 'DRIVER'"
                  class="sofor-rol-uyari"
                  :title="t('hizliSatis.soforRolUyari')"
                >
                  <i class="pi pi-exclamation-triangle" />
                </span>
                <span
                  v-if="s.option.bekleyenTeslimatSayisi"
                  class="sofor-bekleyen"
                >{{ s.option.bekleyenTeslimatSayisi }}</span>
              </div>
            </template>
          </Dropdown>
        </div>
        <div
          v-if="seciliSofor"
          class="teslim-eden-alan"
          :class="{ 'alan-hata': hatalar && hatalar.teslimatAdresi }"
        >
          <label for="hizli-teslim-adres">
            {{ t('hizliSatis.teslimatAdresi') }} <span class="zorunlu">*</span>
          </label>
          <InputText
            id="hizli-teslim-adres"
            :model-value="teslimatAdresi"
            :placeholder="t('hizliSatis.adresPlaceholder')"
            :invalid="!!(hatalar && hatalar.teslimatAdresi)"
            class="w-full"
            @update:model-value="$emit('update:teslimatAdresi', $event)"
          />
          <!-- Dogrulama hatasi satir ici gosterilir. Once yalnizca toast
               cikiyordu; kasiyer hangi alanin eksik oldugunu ekranda
               goremiyordu (panel kapaliyken alan HIC gorunmuyordu). -->
          <small
            v-if="hatalar && hatalar.teslimatAdresi"
            class="alan-hata-metin"
          >
            <i class="pi pi-exclamation-circle" />
            {{ t('hizliSatis.teslimatAdresiGerekli') }}
          </small>
        </div>
        <div
          v-if="seciliSofor"
          class="teslim-eden-alan"
        >
          <label>{{ t('hizliSatis.teslimDurumu') }}</label>
          <AppSegment
            :model-value="teslimDurumu"
            :options="teslimDurumSecenekleri"
            boyut="md"
            tam-genislik
            :allow-empty="false"
            class="teslim-durum-secim"
            :aria-etiketi="t('hizliSatis.teslimDurumu')"
            @update:model-value="$emit('update:teslimDurumu', $event)"
          />
        </div>
        <div
          v-if="seciliSofor"
          class="teslim-eden-alan"
        >
          <InputText
            :model-value="teslimNotu"
            :placeholder="t('hizliSatis.teslimNotuPlaceholder')"
            class="w-full"
            @update:model-value="$emit('update:teslimNotu', $event)"
          />
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import AppSegment from './AppSegment.vue'
import { formatCurrency } from '../utils/format.js'

const props = defineProps({
  musteriAcik: { type: Boolean, default: true },
  musteriModu: { type: String, default: 'perakende' },
  musteriModlari: { type: Array, default: () => [] },
  musteriGiris: { type: String, default: '' },
  musteriOnerileri: { type: Array, default: () => [] },
  seciliMusteri: { type: Object, default: null },
  /** Son kullanilan musteriler (localStorage; en yeni basta, en fazla 5). */
  sonMusteriler: { type: Array, default: () => [] },
  musteriBakiyeUyarisi: { type: Object, default: null },
  degisimIadeId: { type: [Number, String, null], default: null },
  teslimatAcik: { type: Boolean, default: false },
  seciliSofor: { type: Object, default: null },
  soforler: { type: Array, default: () => [] },
  soforlerYukleniyor: { type: Boolean, default: false },
  teslimatAdresi: { type: String, default: '' },
  teslimDurumu: { type: String, default: 'BEKLIYOR' },
  teslimDurumSecenekleri: { type: Array, default: () => [] },
  teslimNotu: { type: String, default: '' },
  /** Alan bazli dogrulama hatalari (orn. `teslimatAdresi: true`). */
  hatalar: { type: Object, default: null }
})

defineEmits([
  'update:musteriAcik', 'update:musteriModu', 'update:musteriGiris',
  'update:teslimatAcik', 'update:seciliSofor', 'update:teslimatAdresi',
  'update:teslimDurumu', 'update:teslimNotu',
  'musteri-ara', 'musteri-sec', 'musteri-temizle', 'degisim-kapat', 'yeni-musteri',
  'son-musteri-sec'
])

const { t } = useI18n()
const musteriAutoRef = ref(null)
defineExpose({ musteriAutoRef })

const musteriBakiye = computed(() => {
  const b = props.seciliMusteri?.bakiye
  return b === null || b === undefined || b === '' ? null : Number(b)
})
const musteriBakiyeMetni = computed(() => {
  const b = musteriBakiye.value
  if (b === null || Number.isNaN(b)) return ''
  if (b < 0) return t('hizliSatis.borc', { tutar: formatCurrency(Math.abs(b)) })
  if (b > 0) return t('hizliSatis.alacak', { tutar: formatCurrency(b) })
  return t('hizliSatis.bakiyeYok')
})
const musteriBakiyeSinifi = computed(() => {
  const b = musteriBakiye.value
  if (b === null || Number.isNaN(b) || b === 0) return 'notr'
  return b < 0 ? 'borc' : 'alacak'
})
const musteriPuanDegeri = computed(() =>
  Math.max(0, Math.floor(Number(props.seciliMusteri?.sadakatPuan) || 0))
)
</script>

<style scoped>
.customer-field :deep(.p-autocomplete) {
  width: 100%;
}
.customer-field :deep(.p-autocomplete-input) {
  width: 100%;
  min-width: 0;
}
.son-musteriler {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}
.son-musteriler-baslik {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-muted);
}
.son-musteriler-liste {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}
.son-musteri-cip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  max-width: 100%;
  min-height: 32px;
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-pill);
  background: var(--bg-secondary);
  color: var(--text-primary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  cursor: pointer;
}
.son-musteri-cip:hover {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}
.son-musteri-cip i {
  color: var(--text-muted);
  font-size: var(--font-xs);
  flex: 0 0 auto;
}
.son-musteri-ad {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 180px;
}
.musteri-ozet {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  align-items: center;
}
.musteri-ozet-kalem {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: var(--space-1) var(--space-3);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-muted);
  color: var(--text-secondary);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  font-variant-numeric: tabular-nums;
  line-height: 1.4;
}
.musteri-ozet-kalem.borc {
  border-color: var(--danger-border);
  background: var(--danger-soft);
  color: var(--danger-text);
}
.musteri-ozet-kalem.alacak {
  border-color: var(--success-border);
  background: var(--success-soft);
  color: var(--success-text);
}
.musteri-ozet-kalem.musteri-puan {
  border-color: var(--accent-border);
  background: var(--accent-soft);
  color: var(--accent-text);
}
/* DOKUNMA HEDEFLERI: katlanir basliklar 40px, mod/teslim secimleri 42px
   yuksekligindeydi. Kasa tabletinde 44px'e cikarilir; masaustu degismez. */
@media (pointer: coarse) {
  .pos-bolum .katlanir-baslik {
    min-height: 44px;
  }
  .son-musteri-cip {
    min-height: 44px;
  }
  .customer-field :deep(.p-selectbutton .p-togglebutton),
  .teslim-durum-secim :deep(.p-togglebutton) {
    min-height: 44px;
  }
  .customer-field :deep(.p-autocomplete-input),
  .teslim-eden-alan :deep(.p-inputtext),
  .teslim-eden-alan :deep(.p-select) {
    min-height: 44px;
  }
  .secili-musteri-sil,
  .degisim-kapat {
    min-width: 36px;
    min-height: 36px;
  }
}
</style>
