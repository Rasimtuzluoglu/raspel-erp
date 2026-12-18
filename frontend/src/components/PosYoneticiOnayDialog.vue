<template>
  <AppDialog
    :visible="visible"
    :header="baslikMetni"
    modal
    size="xs"
    :closable="!yukleniyor"
    :close-on-escape="!yukleniyor"
    :dismissable-mask="false"
    @update:visible="gorunurlukDegisti"
  >
    <div class="yonetici-onay">
      <p class="yonetici-aciklama">
        {{ aciklamaMetni }}
      </p>
      <p
        v-if="bilgiMetni"
        class="yonetici-bilgi"
      >
        {{ bilgiMetni }}
      </p>
      <p
        v-if="indirimBilgiMetni"
        class="yonetici-bilgi"
      >
        {{ indirimBilgiMetni }}
      </p>
      <p
        v-if="esikMetni"
        class="yonetici-bilgi"
      >
        {{ esikMetni }}
      </p>

      <div class="yonetici-alan">
        <label
          class="yonetici-etiket"
          :for="kullaniciGirdiId"
        >{{ t('hizliSatis.kullaniciAdi') }}</label>
        <InputText
          :id="kullaniciGirdiId"
          v-model="kullaniciAdi"
          class="w-full"
          autocomplete="off"
          autocapitalize="none"
          autocorrect="off"
          spellcheck="false"
          enterkeyhint="next"
          :disabled="yukleniyor"
          autofocus
          @update:model-value="yerelHata = ''"
          @keydown.enter.prevent="sifreGirdisineGec"
        />
      </div>

      <div class="yonetici-alan">
        <label
          class="yonetici-etiket"
          :for="sifreGirdiId"
        >{{ t('hizliSatis.sifre') }}</label>
        <InputText
          :id="sifreGirdiId"
          ref="sifreInputRef"
          v-model="sifre"
          type="password"
          class="w-full"
          autocomplete="off"
          autocapitalize="none"
          autocorrect="off"
          spellcheck="false"
          enterkeyhint="done"
          :disabled="yukleniyor"
          @update:model-value="yerelHata = ''"
          @keydown.enter.prevent="gonder"
        />
      </div>

      <p
        v-if="gosterilenHata"
        class="yonetici-hata"
        role="alert"
        aria-live="assertive"
      >
        <i
          class="pi pi-exclamation-triangle"
          aria-hidden="true"
        />
        {{ gosterilenHata }}
      </p>
    </div>

    <template #footer>
      <Button
        :label="t('common.cancel')"
        severity="secondary"
        text
        :disabled="yukleniyor"
        @click="kapat"
      />
      <Button
        :label="t('hizliSatis.yoneticiOnayla')"
        icon="pi pi-check"
        :loading="yukleniyor"
        data-test="pos-yonetici-onayla"
        @click="gonder"
      />
    </template>
  </AppDialog>
</template>

<script>
// Modul kapsaminda sayac: her ornege benzersiz input id'si verir.
let yoneticiOnaySayaci = 0
</script>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import AppDialog from './AppDialog.vue'
import { formatCurrency } from '../utils/format.js'

/**
 * POS YONETICI ONAY DIYALOGU.
 *
 * Manuel indirim yonetici onay esigini astiginda acilir. Kullanici adi ve
 * sifre yalnizca `onayla` olayi ile ust bilesene iletilir; bu bilesen
 * degerleri kalici depoya YAZMAZ ve istek tamamlanir tamamlanmaz sifreyi
 * kendi state'inden siler. `hata` prop'u ust bilesenden gelir (sunucu hatasi).
 */
const props = defineProps({
  visible: { type: Boolean, default: false },
  yukleniyor: { type: Boolean, default: false },
  hata: { type: String, default: '' },
  esikTutar: { type: Number, default: null },
  esikYuzde: { type: Number, default: null },
  manuelIndirim: { type: Number, default: null },
  manuelIndirimOrani: { type: Number, default: null },
  /** Farkli ekranlarda (orn. iade) ayni diyalog kullanilirken ozel metinler. */
  baslik: { type: String, default: '' },
  aciklama: { type: String, default: '' },
  bilgiMetni: { type: String, default: '' }
})

const emit = defineEmits(['update:visible', 'onayla'])
const { t } = useI18n()

const sira = (yoneticiOnaySayaci += 1)
const kullaniciGirdiId = `pos-yonetici-kullanici-${sira}`
const sifreGirdiId = `pos-yonetici-sifre-${sira}`

const kullaniciAdi = ref('')
const sifre = ref('')
const yerelHata = ref('')
const sifreInputRef = ref(null)

const gosterilenHata = computed(() => props.hata || yerelHata.value)
const baslikMetni = computed(() => props.baslik || t('hizliSatis.yoneticiOnayBaslik'))
const aciklamaMetni = computed(() => props.aciklama || t('hizliSatis.yoneticiOnayAciklama'))

const esikMetni = computed(() => {
  const parcalar = []
  if (props.esikTutar != null) {
    parcalar.push(
      t('hizliSatis.yoneticiOnayEsikTutar', { tutar: formatCurrency(props.esikTutar) })
    )
  }
  if (props.esikYuzde != null) {
    parcalar.push(t('hizliSatis.yoneticiOnayEsikYuzde', { yuzde: props.esikYuzde }))
  }
  return parcalar.join(' · ')
})

const indirimBilgiMetni = computed(() => {
  if (props.manuelIndirim == null) return ''
  return t('hizliSatis.yoneticiOnayIndirimBilgi', {
    tutar: formatCurrency(props.manuelIndirim),
    oran: props.manuelIndirimOrani ?? 0
  })
})

const alanlariTemizle = () => {
  kullaniciAdi.value = ''
  sifre.value = ''
  yerelHata.value = ''
}

watch(
  () => props.visible,
  (acik) => {
    if (!acik) {
      alanlariTemizle()
    } else {
      yerelHata.value = ''
      nextTick(() => {
        const el = document.getElementById(kullaniciGirdiId)
        el?.focus?.()
      })
    }
  }
)

const sifreGirdisineGec = () => {
  if (props.yukleniyor) return
  sifreInputRef.value?.$el?.focus?.() || sifreInputRef.value?.focus?.()
}

const gonder = () => {
  if (props.yukleniyor) return
  const kullanici = kullaniciAdi.value.trim()
  const parola = sifre.value
  if (!kullanici || !parola) {
    yerelHata.value = t('hizliSatis.kullaniciAdiSifreZorunlu')
    return
  }
  yerelHata.value = ''
  // Sifre bilesen state'inde tutulmaz; olayla bir kez iletilir.
  sifre.value = ''
  emit('onayla', { kullaniciAdi: kullanici, sifre: parola })
}

const kapat = () => {
  if (props.yukleniyor) return
  alanlariTemizle()
  emit('update:visible', false)
}

const gorunurlukDegisti = (v) => {
  if (props.yukleniyor) return
  if (!v) alanlariTemizle()
  emit('update:visible', v)
}
</script>

<style scoped>
.yonetici-onay {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  min-width: 0;
}
.yonetici-aciklama {
  margin: 0;
  font-size: var(--font-sm);
  line-height: 1.5;
  color: var(--text-secondary);
}
.yonetici-bilgi {
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--warning-border);
  border-radius: var(--radius-sm);
  background: var(--warning-soft);
  color: var(--warning-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  line-height: 1.45;
}
.yonetici-alan {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}
.yonetici-etiket {
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  color: var(--text-secondary);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.yonetici-hata {
  display: flex;
  align-items: flex-start;
  gap: var(--space-2);
  margin: 0;
  padding: var(--space-2) var(--space-3);
  border: 1px solid var(--danger-border);
  border-radius: var(--radius-sm);
  background: var(--danger-soft);
  color: var(--danger-text);
  font-size: var(--font-xs);
  font-weight: var(--weight-semibold);
  line-height: 1.45;
}
</style>
