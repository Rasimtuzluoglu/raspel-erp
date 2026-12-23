<template>
  <AppDialog
    :visible="visible"
    :header="t('sohbet.baglantilar')"
    size="md"
    @update:visible="emit('update:visible', $event)"
  >
    <div
      v-if="yukleniyor"
      class="baglanti-durum"
      role="status"
      :aria-label="t('common.loading')"
    >
      <i class="pi pi-spin pi-spinner" />
      {{ t('common.loading') }}
    </div>
    <template v-else>
      <section class="baglanti-bolum">
        <h3>{{ t('sohbet.gorevler') }}</h3>
        <EmptyState
          v-if="!gorevler.length"
          kompakt
          icon="pi pi-list-check"
          :message="t('sohbet.gorevYok')"
        />
        <ul
          v-else
          class="baglanti-liste"
        >
          <li
            v-for="g in gorevler"
            :key="g.gorevId || g.id"
            class="baglanti-satir"
          >
            <div class="baglanti-icerik">
              <span class="baglanti-baslik">{{ g.baslik }}</span>
              <span class="baglanti-meta">
                <Tag
                  :value="durumAdi(g.durum)"
                  :severity="durumSeverity(g.durum)"
                />
                <span>{{ g.atananKullaniciAd || t('sohbet.gorevAtanmadi') }}</span>
                <span v-if="g.bitisTarihi">{{ formatTarih(g.bitisTarihi) }}</span>
                <span v-if="g.oncelik">{{ oncelikAdi(g.oncelik) }}</span>
              </span>
            </div>
            <Button
              v-if="g.durum === 'BEKLIYOR' && atandiMi(g)"
              icon="pi pi-check"
              :label="t('sohbet.gorevTamamla')"
              class="p-button-sm p-button-outlined"
              :loading="islemdeAnahtar === `g-${g.gorevId}`"
              @click="gorevTamamla(g)"
            />
          </li>
        </ul>
      </section>

      <section class="baglanti-bolum">
        <h3>{{ t('sohbet.hatirlaticilar') }}</h3>
        <EmptyState
          v-if="!hatirlaticilar.length"
          kompakt
          icon="pi pi-bell"
          :message="t('sohbet.hatirlaticiYok')"
        />
        <ul
          v-else
          class="baglanti-liste"
        >
          <li
            v-for="h in hatirlaticilar"
            :key="h.hatirlaticiId || h.id"
            class="baglanti-satir"
          >
            <div class="baglanti-icerik">
              <span class="baglanti-baslik">{{ h.baslik }}</span>
              <span class="baglanti-meta">
                <span>{{ formatZaman(h.hatirlatmaZamani) }}</span>
                <Tag
                  v-if="h.bildirildi"
                  :value="t('sohbet.hatirlaticiBildirildi')"
                  severity="success"
                />
              </span>
            </div>
          </li>
        </ul>
      </section>
    </template>
  </AppDialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import AppDialog from '../AppDialog.vue'
import EmptyState from '../EmptyState.vue'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { sohbetEkAPI } from '../../api/index.js'

const props = defineProps({
  visible: { type: Boolean, default: false },
  odaId: { type: [Number, String], default: null },
  kullaniciId: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:visible', 'veri', 'gorev-guncellendi'])
const { t, locale } = useI18n()
const toastBildirim = useToastBildirim()

const gorevler = ref([])
const hatirlaticilar = ref([])
const yukleniyor = ref(false)
const islemdeAnahtar = ref(null)

const veriYayinla = () => {
  emit('veri', {
    odaId: props.odaId ?? null,
    gorevler: gorevler.value,
    hatirlaticilar: hatirlaticilar.value
  })
}

const yukle = async () => {
  if (props.odaId === undefined) return
  yukleniyor.value = true
  try {
    const r = await sohbetEkAPI.baglantilar(props.odaId ?? null)
    const veri = r?.data || {}
    gorevler.value = Array.isArray(veri.gorevler) ? veri.gorevler : []
    hatirlaticilar.value = Array.isArray(veri.hatirlaticilar) ? veri.hatirlaticilar : []
    veriYayinla()
  } catch {
    gorevler.value = []
    hatirlaticilar.value = []
    toastBildirim.hata(t('sohbet.baglantiYuklenemedi'))
  } finally {
    yukleniyor.value = false
  }
}

watch(
  () => [props.visible, props.odaId],
  ([acik]) => {
    if (acik) yukle()
  },
  { immediate: true }
)

const atandiMi = (gorev) =>
  gorev?.atananKullaniciId != null &&
  props.kullaniciId != null &&
  Number(gorev.atananKullaniciId) === Number(props.kullaniciId)

const gorevTamamla = async (gorev) => {
  if (!gorev?.gorevId || islemdeAnahtar.value) return
  islemdeAnahtar.value = `g-${gorev.gorevId}`
  try {
    const r = await sohbetEkAPI.gorevTamamla(gorev.gorevId)
    const guncel = r?.data && typeof r.data === 'object' ? r.data : { ...gorev, durum: 'TAMAMLANDI' }
    const idx = gorevler.value.findIndex((g) => g.gorevId === gorev.gorevId)
    if (idx >= 0) gorevler.value[idx] = { ...gorevler.value[idx], ...guncel }
    emit('gorev-guncellendi', guncel)
    toastBildirim.basarili(t('sohbet.gorevTamamlandi'))
  } catch {
    toastBildirim.hata(t('sohbet.gorevTamamlanamadi'))
  } finally {
    islemdeAnahtar.value = null
  }
}

const durumAdi = (durum) => {
  if (durum === 'TAMAMLANDI') return t('sohbet.gorevDurumTamamlandi')
  if (durum === 'IPTAL') return t('sohbet.gorevDurumIptal')
  return t('sohbet.gorevDurumBekliyor')
}
const durumSeverity = (durum) => {
  if (durum === 'TAMAMLANDI') return 'success'
  if (durum === 'IPTAL') return 'danger'
  return 'warn'
}
const oncelikAdi = (oncelik) => {
  if (oncelik === 'YUKSEK') return t('sohbet.oncelikYuksek')
  if (oncelik === 'DUSUK') return t('sohbet.oncelikDusuk')
  return t('sohbet.oncelikOrta')
}

const tarihBicimle = (deger, secenekler) => {
  if (!deger) return ''
  const d = new Date(deger)
  if (Number.isNaN(d.getTime())) return String(deger)
  return d.toLocaleString(locale.value === 'en' ? 'en-GB' : 'tr-TR', secenekler)
}
const formatTarih = (deger) =>
  tarihBicimle(deger, { day: '2-digit', month: '2-digit', year: 'numeric' })
const formatZaman = (deger) =>
  tarihBicimle(deger, {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
</script>

<style scoped>
.baglanti-durum {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  color: var(--text-muted);
  font-size: var(--font-sm);
}
.baglanti-bolum {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}
.baglanti-bolum h3 {
  margin: 0;
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  color: var(--text-primary);
}
.baglanti-liste {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}
.baglanti-satir {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-3) var(--space-4);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--bg-card);
  flex-wrap: wrap;
}
.baglanti-icerik {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
  flex: 1 1 200px;
}
.baglanti-baslik {
  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}
.baglanti-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
  font-size: var(--font-xs);
  color: var(--text-muted);
}
</style>
