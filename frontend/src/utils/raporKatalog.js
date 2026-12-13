/**
 * Rapor kataloğu yardımcıları.
 *
 * Nav araması Türkçe karakter duyarsız çalışır: "karlilik" yazınca hem
 * "Cari Karlılık" hem "Ürün Kârlılığı" bulunur. Katalog nesnesi şu şekilde
 * beklenir: [{ key, baslik, bolumler: [{ key, ad }] }].
 */

const TR_KATLAMA = {
  ç: 'c',
  ğ: 'g',
  ı: 'i',
  ö: 'o',
  ş: 's',
  ü: 'u',
  â: 'a',
  î: 'i',
  û: 'u'
}

export function aramaNormalize(metin = '') {
  return String(metin)
    .toLocaleLowerCase('tr-TR')
    .replace(/[çğıöşüâîû]/g, (harf) => TR_KATLAMA[harf] || harf)
    .trim()
}

export function raporlariFiltrele(gruplar = [], arama = '') {
  const sorgu = aramaNormalize(arama)
  if (!sorgu) return gruplar
  // "karlilik" araması "Kârlılığı" gibi çekimli başlıkları da bulsun diye
  // sondaki -lik/-lık eki atılmış kök de denenir.
  const kok = sorgu.replace(/(lik|lık|luk|lük)$/, '')
  const sorgular = kok.length >= 3 && kok !== sorgu ? [sorgu, kok] : [sorgu]
  const eslesir = (metin) => {
    const normalize = aramaNormalize(metin)
    return sorgular.some((s) => normalize.includes(s))
  }
  return gruplar
    .map((grup) => ({
      ...grup,
      bolumler: (grup.bolumler || []).filter((bolum) => eslesir(bolum.ad))
    }))
    .filter((grup) => grup.bolumler.length > 0)
}
