<template>
  <Button
    icon="pi pi-comments"
    :label="etiket"
    :aria-label="etiket"
    :title="etiket"
    :loading="yukleniyor"
    :disabled="!gecerli"
    :class="['sohbet-ac-btn', { 'p-button-outlined': outlined }]"
    :size="boyut"
    data-test="sohbet-ac"
    @click="ac"
  />
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useToastBildirim } from '../../composables/useToastBildirim.js'
import { sohbetEkAPI } from '../../api/index.js'

const props = defineProps({
  tur: {
    type: String,
    required: true,
    validator: (v) =>
      ['FATURA', 'CARI_HESAP', 'SIPARIS', 'TEKLIF', 'IRSALIYE'].includes(v)
  },
  kayitId: { type: [Number, String], default: null },
  label: { type: String, default: '' },
  outlined: { type: Boolean, default: true },
  boyut: { type: String, default: 'small' }
})

const router = useRouter()
const { t } = useI18n()
const toastBildirim = useToastBildirim()
const yukleniyor = ref(false)

const etiket = computed(() => props.label || t('sohbet.sohbetiAc'))
const gecerli = computed(() => props.kayitId != null && props.kayitId !== '')

const ac = async () => {
  if (!gecerli.value || yukleniyor.value) return
  yukleniyor.value = true
  try {
    const r = await sohbetEkAPI.baglamOdasi(props.tur, props.kayitId)
    const odaId = r?.data?.id ?? r?.data?.odaId
    if (odaId == null) throw new Error('oda')
    router?.push({ path: '/sohbet', query: { oda: odaId } })
  } catch {
    toastBildirim.hata(t('common.islemBasarisiz'))
  } finally {
    yukleniyor.value = false
  }
}
</script>

<style scoped>
.sohbet-ac-btn {
  white-space: nowrap;
}
</style>
