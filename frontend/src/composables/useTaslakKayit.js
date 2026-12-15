import { watch, onUnmounted } from 'vue'

const ANAHTAR_ON = 'raspel_taslak_'

/**
 * Form taslagini localStorage'a debounce'lu yazar.
 *
 * Geri yukleme iki modda calisir:
 *   - Varsayilan: kayitli taslak varsa otomatik uygulanir (eski davranis).
 *   - `onTaslakBulundu` verilirse: taslak UYGULANMAZ; cagiran taraf
 *     `{ uygula, temizle }` yardimcilariyla kullaniciya sorabilir.
 *
 * `yazmaKosulu` zamanlayici ateslendiginde kontrol edilir; boylece form
 * hazirlanirken (sunucu verisi yazilirken) veya basarili kayit sonrasi
 * taslak yeniden olusturulmaz.
 */
export function useTaslakKayit(anahtar, form, opts = {}) {
  const { timeout = 500, restore = true, onRestore, onTaslakBulundu, yazmaKosulu } = opts
  const storageAnahtari = ANAHTAR_ON + anahtar
  let timer = null

  const zamanlayiciyiTemizle = () => {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
  }

  const oku = () => {
    try {
      const kayitli = localStorage.getItem(storageAnahtari)
      if (!kayitli) return null
      const veri = JSON.parse(kayitli)
      if (!veri || typeof veri !== 'object' || Array.isArray(veri)) return null
      return veri
    } catch {
      return null
    }
  }

  const uygula = (veri) => {
    Object.assign(form.value, veri)
    if (onRestore) onRestore(veri)
  }

  const yaz = () => {
    if (typeof yazmaKosulu === 'function' && !yazmaKosulu()) return
    try {
      localStorage.setItem(storageAnahtari, JSON.stringify(form.value))
    } catch {
      /* empty */
    }
  }

  watch(
    form,
    () => {
      if (timer) clearTimeout(timer)
      timer = setTimeout(() => {
        timer = null
        yaz()
      }, timeout)
    },
    { deep: true }
  )

  const geriYukle = () => {
    const veri = oku()
    if (veri) {
      uygula(veri)
      return true
    }
    return false
  }

  const temizle = () => {
    zamanlayiciyiTemizle()
    try {
      localStorage.removeItem(storageAnahtari)
    } catch {
      /* empty */
    }
  }

  if (restore) {
    const veri = oku()
    if (veri) {
      if (typeof onTaslakBulundu === 'function') {
        onTaslakBulundu(veri, {
          uygula: () => uygula(veri),
          temizle,
          oku
        })
      } else {
        uygula(veri)
      }
    }
  }

  onUnmounted(() => {
    zamanlayiciyiTemizle()
  })

  return { geriYukle, temizle, oku, uygula }
}
