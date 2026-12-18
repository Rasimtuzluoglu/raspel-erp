/**
 * POS kampanya / hediye ceki / yonetici onayi — saf yardimcilar.
 *
 * `usePosKampanya` bu fonksiyonlari kullanir; burada Vue veya ag yoktur.
 * Boylece "hangi alanlar payload'a girer?", "onay token'i hangi kosulda
 * gonderilir?", "cevrimdisi satis kuyruga alinabilir mi?" gibi veri
 * butunlugu kurallari birim testleriyle dogrudan sabitlenebilir.
 *
 * Backend (`PosKampanyaMotoruService` / `FaturaService`) kurallariyla
 * ayni esik karsilastirmasi (>=) ve ayni kod normalizasyonu (trim +
 * buyuk harf) burada kullanilir.
 */

export const KAMPANYA_TURLERI = ['YUZDE', 'TUTAR', 'AL_X_ODE_Y']
export const KAMPANYA_KAPSAMLARI = ['TUM_SEPET', 'URUN', 'KATEGORI', 'MARKA']

/** Kupon/hediye ceki kodlarini backend ile ayni bicime indirger (bos -> ''). */
export function kodNormalle(kod) {
  return String(kod ?? '')
    .trim()
    .toUpperCase()
}

/** Guvenli sayi: gecersiz/ bos deger 0 kabul edilir. */
export function sayi(deger) {
  const n = Number(deger)
  return Number.isFinite(n) ? n : 0
}

/** Iki haneye yuvarlama (kurus). */
export function kurusYuvarla(deger) {
  return Math.round((sayi(deger) + Number.EPSILON) * 100) / 100
}

/**
 * Manuel indirim girilen degerden HAM tutar (kampanya/hediye dusulmeden once).
 * Sunucudaki `manuelUstSinir` uygulamasi backend'in isidir; burada yalniz
 * kullanicinin girdigi tutar/yuzde ara toplama uygulanir.
 */
export function yerelManuelIndirim({ toplam = 0, indirimTipi = 'tutar', indirimDegeri = 0 } = {}) {
  const taban = Math.max(0, sayi(toplam))
  const deger = sayi(indirimDegeri)
  if (deger <= 0 || taban <= 0) return 0
  if (indirimTipi === 'yuzde') {
    return kurusYuvarla(taban * (Math.min(deger, 100) / 100))
  }
  return kurusYuvarla(Math.min(deger, taban))
}

/**
 * `POST /api/pos-kampanyalar/hesapla` gövdesini uretir.
 * Bos kupon/hediye kodu ve 0 manuel indirim gövdeye YAZILMAZ.
 */
export function hesaplaPayloadUret({
  sepet = [],
  kuponKodu = '',
  hediyeCekiKodu = '',
  manuelIndirim = 0
} = {}) {
  const kalemler = (Array.isArray(sepet) ? sepet : []).map((i) => ({
    stokId: i?.id ?? i?.stokId ?? null,
    adet: sayi(i?.miktar ?? i?.adet),
    birimFiyat: sayi(i?.fiyat ?? i?.birimFiyat),
    kdvOrani: sayi(i?.kdvOrani)
  }))
  const payload = { kalemler }
  const kupon = kodNormalle(kuponKodu)
  if (kupon) payload.kuponKodu = kupon
  const hediye = kodNormalle(hediyeCekiKodu)
  if (hediye) payload.hediyeCekiKodu = hediye
  const manuel = Math.max(0, kurusYuvarla(manuelIndirim))
  if (manuel > 0) payload.manuelIndirim = manuel
  return payload
}

/** Ayni sepet/kod/indirim icin ayni imza: onizleme tazeligi ve onay token'i buna baglanir. */
export function onizlemeImzasi(girdi = {}) {
  return JSON.stringify(hesaplaPayloadUret(girdi))
}

/**
 * Manuel indirim yonetici onayi gerektiriyor mu?
 *
 * Backend esik kuraliyla aynidir: tutar esigi VEYA yuzde esigi (>=) asilirsa
 * onay gerekir; 0 olan kural devre disidir. `ayarlar` hic yuklenemediyse
 * `null` doner ("bilinmiyor") — cagiran taraf korumaci davranmalidir.
 *
 * @returns {boolean|null}
 */
export function yerelOnayGerekli({ manuelIndirim = 0, araToplam = 0, ayarlar = null } = {}) {
  if (!ayarlar) return null
  const manuel = Math.max(0, kurusYuvarla(manuelIndirim))
  if (manuel <= 0) return false
  const taban = Math.max(0, sayi(araToplam))
  const esikTutar = sayi(ayarlar.yoneticiOnayEsigiTutar)
  const esikYuzde = sayi(ayarlar.yoneticiOnayEsigiYuzde)
  const oran = taban > 0 ? kurusYuvarla((manuel * 100) / taban) : 0
  const tutarAsim = esikTutar > 0 && manuel >= esikTutar
  const yuzdeAsim = esikYuzde > 0 && oran >= esikYuzde
  return tutarAsim || yuzdeAsim
}

/**
 * Cevrimdisi satis kuyruga yazilamayacaksa nedeninin i18n anahtarini doner.
 * Yazilabilirse `null`.
 *
 * Kurallar (veri butunlugu):
 *   - Kupon veya hediye ceki kodu girilmisse kuyruga YAZILMAZ (backend
 *     kuponu/cekini dogrulayamaz; sonradan sessizce kodsuz/yanlis tutarla
 *     kesilmis satis olusmasin).
 *   - Yonetici onayi gerekiyorsa (onizlemedeki bayrak ya da yerel esik
 *     degerlendirmesi) kuyruga YAZILMAZ; token kalici depoya yazilmaz.
 *   - Esikler hic yuklenemediyse ve manuel indirim varsa korumaci davranilir.
 */
export function cevrimdisiEngelNedeni({
  kuponKodu = '',
  hediyeCekiKodu = '',
  onayGerekli = false,
  manuelIndirim = 0,
  araToplam = 0,
  ayarlar = null,
  sadakatKullanPuan = 0,
  veresiye = false
} = {}) {
  if (kodNormalle(kuponKodu)) return 'hizliSatis.cevrimdisiKuponEngel'
  if (kodNormalle(hediyeCekiKodu)) return 'hizliSatis.cevrimdisiHediyeCekiEngel'
  if (onayGerekli) return 'hizliSatis.cevrimdisiYoneticiOnayEngel'
  const manuel = Math.max(0, sayi(manuelIndirim))
  if (manuel > 0) {
    const yerel = yerelOnayGerekli({ manuelIndirim: manuel, araToplam, ayarlar })
    if (yerel === true) return 'hizliSatis.cevrimdisiYoneticiOnayEngel'
    if (yerel === null) return 'hizliSatis.cevrimdisiIndirimOnayEngel'
  }
  // Puan kullanimi ve veresiye bakiye/kredi dogrulamasi gerektirir; cevrimdisi
  // kuyrukta sonradan sessizce yanlis bakiyeyle kayit olusmamasi icin engellenir.
  if (sayi(sadakatKullanPuan) > 0) return 'hizliSatis.cevrimdisiPuanEngel'
  if (veresiye) return 'hizliSatis.cevrimdisiVeresiyeEngel'
  return null
}

/**
 * Fatura payload'ina eklenecek kampanya alanlarini uretir.
 *
 * Backend `FaturaService` kurallari:
 *   - `kampanyaUygula` yalnizca onizleme tazeyse `true` gonderilir (kampanya
 *     uygulanmasa bile manuel indirim esigi backend'de denetlenir; onizleme
 *     yoksa alan hic gonderilmez).
 *   - `kuponKodu` yalnizca onizlemede `gecerli && uygulandi` ise gonderilir
 *     (aksi halde backend reddeder).
 *   - `hediyeCekiKodu` yalnizca `gecerli && kullanilacakTutar > 0` ise.
 *   - `yoneticiOnayToken` yalnizca onay gerekiyorsa ve token gecerliyse;
 *     onay gerekmediginde gonderilmez.
 */
export function faturaKampanyaAlanlari({
  onizleme = null,
  onizlemeGecerli = false,
  onayToken = null,
  onayTokenGecerli = false,
  kuponKodu = '',
  hediyeCekiKodu = ''
} = {}) {
  const alanlar = {}
  if (!onizlemeGecerli || !onizleme) return alanlar
  alanlar.kampanyaUygula = true

  const kupon = onizleme.kupon
  if (kupon && kupon.gecerli && kupon.uygulandi) {
    const kod = kodNormalle(kupon.kod || kuponKodu)
    if (kod) alanlar.kuponKodu = kod
  }

  const hediye = onizleme.hediyeCeki
  if (hediye && hediye.gecerli && sayi(hediye.kullanilacakTutar) > 0) {
    const kod = kodNormalle(hediye.kod || hediyeCekiKodu)
    if (kod) alanlar.hediyeCekiKodu = kod
  }

  if (onizleme.yoneticiOnayiGerekli && onayTokenGecerli && onayToken) {
    alanlar.yoneticiOnayToken = onayToken
  }
  return alanlar
}
