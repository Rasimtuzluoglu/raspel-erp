<template>
  <nav
    class="klasor-agaci"
    :aria-label="t('arsiv.mobilKlasorler')"
  >
    <div class="agac-baslik">
      <span>{{ t('arsiv.mobilKlasorler') }}</span>
      <Button
        v-if="ben?.yazmaYetkisi || ben?.admin || ben?.arsivAdmin"
        icon="pi pi-folder-plus"
        text
        size="small"
        :aria-label="t('arsiv.klasor_yeni')"
        :title="t('arsiv.klasor_yeni')"
        @click="emit('ekle', null)"
      />
    </div>

    <button
      type="button"
      class="agac-satir agac-kok"
      :class="{ secili: seciliKlasorId === null }"
      :aria-current="seciliKlasorId === null ? 'true' : undefined"
      @click="emit('sec', null)"
    >
      <i
        class="pi pi-folder-open"
        aria-hidden="true"
      />
      <span class="agac-ad">{{ t('arsiv.klasor_tumBelgeler') }}</span>
    </button>

    <p
      v-if="!duzListe.length"
      class="agac-bos"
    >
      {{ t('arsiv.klasor_bos') }}
    </p>

    <ul
      v-else
      class="agac-liste"
    >
      <li
        v-for="dugum in duzListe"
        :key="dugum.id"
      >
        <div
          class="agac-satir-grup"
          :class="{ secili: seciliKlasorId === dugum.id }"
        >
          <button
            type="button"
            class="agac-satir"
            :style="{ paddingLeft: `${12 + dugum.depth * 18}px` }"
            :aria-current="seciliKlasorId === dugum.id ? 'true' : undefined"
            :title="dugum.aciklama || dugum.ad"
            @click="emit('sec', dugum.id)"
          >
            <span
              v-if="dugum.renk"
              class="agac-renk"
              :style="{ backgroundColor: dugum.renk }"
              aria-hidden="true"
            />
            <i
              :class="dugum.herkeseAcik === false ? 'pi pi-lock' : 'pi pi-folder'"
              :title="dugum.herkeseAcik === false ? t('arsiv.klasor_ozel') : t('arsiv.klasor_herkeseAcik')"
              aria-hidden="true"
            />
            <span class="agac-ad">{{ dugum.ad }}</span>
            <span
              v-if="dugum.belgeSayisi != null"
              class="agac-sayi"
            >{{ dugum.belgeSayisi }}</span>
          </button>
          <div class="agac-islemler">
            <button
              v-if="dugum.yazabilir || ben?.yazmaYetkisi || ben?.admin || ben?.arsivAdmin"
              type="button"
              class="agac-ikon-buton"
              :aria-label="t('arsiv.klasor_altEkle')"
              :title="t('arsiv.klasor_altEkle')"
              @click="emit('ekle', dugum.id)"
            >
              <i
                class="pi pi-plus"
                aria-hidden="true"
              />
            </button>
            <button
              v-if="dugum.duzenleyebilir || ben?.admin || ben?.arsivAdmin"
              type="button"
              class="agac-ikon-buton"
              :aria-label="t('arsiv.klasor_duzenle')"
              :title="t('arsiv.klasor_duzenle')"
              @click="emit('duzenle', dugum)"
            >
              <i
                class="pi pi-pencil"
                aria-hidden="true"
              />
            </button>
            <button
              v-if="dugum.duzenleyebilir || ben?.admin || ben?.arsivAdmin"
              type="button"
              class="agac-ikon-buton"
              :aria-label="t('arsiv.klasor_yetkiler')"
              :title="t('arsiv.klasor_yetkiler')"
              @click="emit('yetkiler', dugum)"
            >
              <i
                class="pi pi-shield"
                aria-hidden="true"
              />
            </button>
            <button
              v-if="dugum.silebilir || ben?.admin || ben?.arsivAdmin"
              type="button"
              class="agac-ikon-buton tehlike"
              :aria-label="t('arsiv.klasor_sil')"
              :title="t('arsiv.klasor_sil')"
              @click="emit('sil', dugum)"
            >
              <i
                class="pi pi-trash"
                aria-hidden="true"
              />
            </button>
          </div>
        </div>
      </li>
    </ul>
  </nav>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const props = defineProps({
  klasorler: { type: Array, default: () => [] },
  seciliKlasorId: { type: [Number, String], default: null },
  ben: { type: Object, default: null }
})
const emit = defineEmits(['sec', 'ekle', 'duzenle', 'sil', 'yetkiler'])
const { t } = useI18n()

const duzListe = computed(() => {
  const cocuklar = new Map()
  for (const k of props.klasorler || []) {
    const anahtar = k.ustKlasorId == null ? 'kok' : k.ustKlasorId
    if (!cocuklar.has(anahtar)) cocuklar.set(anahtar, [])
    cocuklar.get(anahtar).push(k)
  }
  const sonuc = []
  const gez = (anahtar, depth) => {
    for (const k of cocuklar.get(anahtar) || []) {
      sonuc.push({ ...k, depth })
      gez(k.id, depth + 1)
    }
  }
  gez('kok', 0)
  return sonuc
})
</script>

<style scoped>
.klasor-agaci {
  background: var(--bg-card);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.agac-baslik {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: var(--text-muted);
}
.agac-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}
.agac-satir-grup {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  border-radius: var(--radius-md);
}
.agac-satir {
  flex: 1;
  min-width: 0;
  min-height: 36px;
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: var(--font-md);
  text-align: left;
  cursor: pointer;
}
.agac-satir:hover,
.agac-satir-grup:hover {
  background: var(--surface-row-hover);
}
.agac-satir.secili,
.agac-satir-grup.secili {
  background: var(--accent-soft);
  color: var(--text-primary);
  font-weight: var(--weight-semibold);
}
.agac-kok {
  width: 100%;
}
.agac-ad {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.agac-sayi {
  font-size: var(--font-xs);
  color: var(--text-muted);
  background: var(--bg-muted);
  border-radius: var(--radius-pill);
  padding: 0 var(--space-2);
}
.agac-renk {
  width: 10px;
  height: 10px;
  border-radius: var(--radius-pill);
  flex-shrink: 0;
}
.agac-islemler {
  display: flex;
  gap: var(--space-1);
  padding-right: var(--space-1);
}
.agac-ikon-buton {
  width: 32px;
  height: 32px;
  min-width: 32px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: var(--radius-md);
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
}
.agac-ikon-buton:hover {
  background: var(--bg-muted);
  color: var(--text-primary);
}
.agac-ikon-buton.tehlike:hover {
  color: var(--danger-text, var(--text-primary));
}
.agac-bos {
  margin: var(--space-2) 0 0;
  font-size: var(--font-sm);
  color: var(--text-muted);
}
@media (max-width: 640px) {
  .agac-satir {
    min-height: 44px;
  }
  .agac-ikon-buton {
    width: 44px;
    height: 44px;
  }
}
</style>
