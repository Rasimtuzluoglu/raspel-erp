import { ref } from 'vue'
import { excelAPI } from '../api/index.js'

/** İndirilen kokpit Excel dosyasının adı: `dashboard-YYYYMMDD.xlsx`. */
export const excelDosyaAdi = (tarih = new Date()) => {
  const yil = tarih.getFullYear()
  const ay = String(tarih.getMonth() + 1).padStart(2, '0')
  const gun = String(tarih.getDate()).padStart(2, '0')
  return `dashboard-${yil}${ay}${gun}.xlsx`
}

/** Blob'u tarayıcıda geçici bağlantı ile indirir (SSR/test ortamında sessizce döner). */
export const blobIndir = (blob, dosyaAdi) => {
  if (typeof document === 'undefined' || typeof URL === 'undefined') return
  if (typeof URL.createObjectURL !== 'function') return
  const url = URL.createObjectURL(blob)
  try {
    const baglanti = document.createElement('a')
    baglanti.href = url
    baglanti.download = dosyaAdi
    baglanti.rel = 'noopener'
    document.body.appendChild(baglanti)
    baglanti.click()
    baglanti.remove()
  } finally {
    if (typeof URL.revokeObjectURL === 'function') URL.revokeObjectURL(url)
  }
}

/**
 * Kokpit dışa aktarma aksiyonları: Excel (seçili dönem) ve PDF (tarayıcı yazdırma).
 * Store'a `getDonem()` ile bağlanır; toast ve i18n dışarıdan enjekte edilir.
 */
export function useKokpitDisariAktarim({ getDonem, t, toast }) {
  const excelIndiriliyor = ref(false)

  const excelIndir = async () => {
    if (excelIndiriliyor.value) return
    excelIndiriliyor.value = true
    try {
      const cevap = await excelAPI.dashboard({ donem: getDonem() })
      const veri = cevap?.data
      const blob = typeof Blob !== 'undefined' && veri instanceof Blob ? veri : new Blob([veri ?? ''])
      blobIndir(blob, excelDosyaAdi())
      toast.basarili(t('dashboard.excelIndirildi'))
    } catch {
      toast.hata(t('dashboard.excelHata'))
    } finally {
      excelIndiriliyor.value = false
    }
  }

  const pdfIndir = () => {
    if (typeof window !== 'undefined' && typeof window.print === 'function') window.print()
  }

  return { excelIndiriliyor, excelIndir, pdfIndir }
}
