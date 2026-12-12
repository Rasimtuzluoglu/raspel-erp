/**
 * Tarih araligi dogrulamasi. Baslangic > bitis oldugunda istek atilmadan once
 * kullaniciya satir ici uyari gostermek icin kullanilir; aksi halde API bos
 * sonuc donduruyor ve "veri yok" sanilabiliyor.
 */
export const tarihAraligiGecersiz = (baslangic, bitis) => {
  if (!baslangic || !bitis) return false
  const bas = baslangic instanceof Date ? baslangic : new Date(baslangic)
  const son = bitis instanceof Date ? bitis : new Date(bitis)
  if (isNaN(bas.getTime()) || isNaN(son.getTime())) return false
  return bas.getTime() > son.getTime()
}
