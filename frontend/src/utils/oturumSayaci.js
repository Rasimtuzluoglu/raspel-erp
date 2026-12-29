/**
 * Oturum sayaci saf hesaplama/format yardimcilari.
 *
 * "Beni hatirla" en fazla 7 gun oldugundan 8 gunluk makul ust sinir belirlenir.
 * Bu sinirin uzerindeki bitis degerleri istemci/sunucu saat sapmasi ya da bozuk
 * veridir; sayac bunlari gizler ve asla 3+ haneli saat/dakika gostermez.
 */
export const OTURUM_MAKS_MAKUL_MS = 8 * 24 * 60 * 60 * 1000

const ikiHane = (n) => String(n).padStart(2, '0')

/**
 * Kalan oturum suresini hesaplar.
 *
 * @param {number|null|undefined} bitisMs   Oturum bitis zamani (epoch ms)
 * @param {number} [simdiMs]                Referans "simdi" (test edilebilirlik icin)
 * @returns {{ gecerli: boolean, kalanMs: number }}
 */
export function oturumKalanHesapla(bitisMs, simdiMs = Date.now()) {
  if (bitisMs === null || bitisMs === undefined) {
    return { gecerli: false, kalanMs: 0 }
  }
  const bitis = Number(bitisMs)
  const simdi = Number(simdiMs)
  if (!Number.isFinite(bitis) || bitis <= 0 || !Number.isFinite(simdi)) {
    return { gecerli: false, kalanMs: 0 }
  }
  const fark = bitis - simdi
  if (!Number.isFinite(fark) || fark > OTURUM_MAKS_MAKUL_MS) {
    return { gecerli: false, kalanMs: 0 }
  }
  // Gecmis bitis gecerli kabul edilir; kalan 0 olur (sayac "00:00" gosterir,
  // tik mantigi oturumu kapatir).
  return { gecerli: true, kalanMs: Math.max(0, fark) }
}

/**
 * Kalan sureyi kisa, tasmayan bir metne cevirir:
 *   - gun >= 1  -> `6g 23sa` (gun 1 ise `1g 00sa`)
 *   - sa > 0    -> `23:59:59` (en fazla 23 saat)
 *   - aksi halde -> `04:09` / `00:00`
 * Negatif/NaN degerler `00:00` doner.
 *
 * @param {number} kalanMs
 * @returns {string}
 */
export function oturumKalanMetni(kalanMs) {
  const sure = Number(kalanMs)
  if (!Number.isFinite(sure) || sure <= 0) return '00:00'
  const toplamSn = Math.floor(sure / 1000)
  const sn = toplamSn % 60
  const dk = Math.floor(toplamSn / 60) % 60
  const sa = Math.floor(toplamSn / 3600) % 24
  const gun = Math.floor(toplamSn / 86400)
  if (gun >= 1) return `${gun}g ${ikiHane(sa)}sa`
  if (sa > 0) return `${sa}:${ikiHane(dk)}:${ikiHane(sn)}`
  return `${ikiHane(dk)}:${ikiHane(sn)}`
}
