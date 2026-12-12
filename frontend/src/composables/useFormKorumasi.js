import { watch, onMounted, onUnmounted } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import i18n from '../i18n.js'

export function useFormKorumasi(form, { aktif = true, mesaj } = {}) {
  let kirli = false

  const mesajAl = () => mesaj || i18n.global.t('common.kaydedilmemisDegisiklik')

  const isaretle = () => {
    kirli = true
  }
  const temizle = () => {
    kirli = false
  }

  const beforeUnloadHandler = (e) => {
    if (!kirli || !aktif) return
    const metin = mesajAl()
    e.preventDefault()
    e.returnValue = metin
    return metin
  }

  // SPA gezinmesi: tarayici `beforeunload` tetiklemez. Kirli formda sayfa
  // degisimini onayla; metin i18n'den gelir (tr/en).
  onBeforeRouteLeave(() => {
    if (!kirli || !aktif) return true
    return window.confirm(mesajAl())
  })

  watch(
    form,
    () => {
      kirli = true
    },
    { deep: true }
  )

  onMounted(() => window.addEventListener('beforeunload', beforeUnloadHandler))
  onUnmounted(() => window.removeEventListener('beforeunload', beforeUnloadHandler))

  return { isaretle, temizle }
}
