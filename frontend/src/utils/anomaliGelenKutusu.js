/**
 * Anomali gelen kutusu filtreleri.
 *
 * Tek kaynak: liste ve özet sayaçları aynı fonksiyonları kullanır. Böylece
 * "KPI 6 diyor ama listede 3 kayıt var" türü tutarsızlık oluşmaz.
 */

export const ANOMALI_DURUMLARI = {
  TUMU: 'TUMU',
  ACIK: 'ACIK',
  INCELENDI: 'INCELENDI',
  YOK_SAYILDI: 'YOK_SAYILDI'
}

const metin = (deger) => (deger == null ? '' : String(deger))

const aramaHavuzu = (a) => [
  a?.baslik,
  a?.aciklama,
  a?.oneri,
  a?.ilgiliKayitNo,
  a?.tur,
  a?.durumSebebi
].map(metin).join(' ').toLocaleLowerCase('tr-TR')

const temelEslesme = (a, { seviye = 'TUMU', tur = 'TUMU', q = '' } = {}) => {
  if (seviye !== 'TUMU' && a?.seviye !== seviye) return false
  if (tur !== 'TUMU' && a?.tur !== tur) return false
  const aranan = metin(q).trim().toLocaleLowerCase('tr-TR')
  if (aranan && !aramaHavuzu(a).includes(aranan)) return false
  return true
}

/** Seviye/tür/arama filtreleri; durum ve gizleme uygulanmaz. */
export function temelFiltre(liste, filtreler = {}) {
  return (Array.isArray(liste) ? liste : []).filter((a) => temelEslesme(a, filtreler))
}

/**
 * Görünen liste. `YOK_SAYILDI` seçiliyse gizleme anahtarından bağımsız olarak
 * gösterilir; aksi halde "Yok sayıldı" filtresi boş görünürdü.
 */
export function gorunurFiltre(liste, {
  durum = 'TUMU',
  seviye = 'TUMU',
  tur = 'TUMU',
  q = '',
  gizlenenleriGoster = false
} = {}) {
  return temelFiltre(liste, { seviye, tur, q }).filter((a) => {
    if (durum === 'ACIK') return !a?.durum
    if (durum === 'INCELENDI') return a?.durum === 'INCELENDI'
    if (durum === 'YOK_SAYILDI') return a?.durum === 'YOK_SAYILDI'
    return gizlenenleriGoster || a?.durum !== 'YOK_SAYILDI'
  })
}

/**
 * Özet sayaçları. Açık/Yüksek/İncelendi görünen kümeden; Gizlenen ise
 * seviye/tür/arama filtrelerine uyan tüm yok sayılmış kayıtlardan hesaplanır.
 */
export function ozetHesapla(liste, {
  seviye = 'TUMU',
  tur = 'TUMU',
  q = '',
  gizlenenleriGoster = false
} = {}) {
  const temel = temelFiltre(liste, { seviye, tur, q })
  const gorunen = temel.filter((a) => gizlenenleriGoster || a?.durum !== 'YOK_SAYILDI')
  return {
    acik: gorunen.filter((a) => !a?.durum).length,
    yuksek: gorunen.filter((a) => a?.seviye === 'YUKSEK').length,
    incelendi: gorunen.filter((a) => a?.durum === 'INCELENDI').length,
    gizlenen: temel.filter((a) => a?.durum === 'YOK_SAYILDI').length
  }
}
