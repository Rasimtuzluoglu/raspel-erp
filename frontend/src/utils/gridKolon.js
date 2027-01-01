/**
 * CSS grid'in kullanilan gercek kolon sayisini dondurur.
 *
 * `getComputedStyle(el).gridTemplateColumns` kullanilan track'leri aralarinda
 * boslukla sirali verir (ornek: "210px 210px 210px"). `minmax(0px, 1fr)` gibi
 * parantezli degerler bosluk icerebildigi icin token'lar parantez duzeyinde
 * ayrilir. Hesaplanamazsa 1 doner (tek kolon guvenli varsayilan).
 *
 * @param {Element|null|undefined} gridEl
 * @returns {number}
 */
export const gridKolonSayisi = (gridEl) => {
  if (!gridEl || typeof window === 'undefined' || typeof window.getComputedStyle !== 'function') {
    return 1
  }
  const sablon = window.getComputedStyle(gridEl)?.gridTemplateColumns || ''
  if (!sablon || sablon === 'none') return 1
  const parcalar = sablon.match(/(?:[^\s(]|\([^)]*\))+/g) || []
  return Math.max(1, parcalar.length)
}
