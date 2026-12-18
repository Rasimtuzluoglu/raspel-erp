/**
 * Toplu etiket kalemlerini uretir. Ek barkod secimi YALNIZCA tek urun
 * seciliyken uygulanir; coklu secimde her kalem birincil barkoduyla basilir.
 */
export function topluEtiketKalemleri(secili, adet, barkod) {
  const liste = secili || []
  return liste.map((s) => {
    const kalem = { stokId: s.id, adet }
    if (liste.length === 1 && barkod) kalem.barkod = barkod
    return kalem
  })
}
