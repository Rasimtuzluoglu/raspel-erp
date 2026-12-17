import i18n from '../i18n.js'

/**
 * Kasa vardiyasi sayim yardimcilari (kupur modeli, toplam, fark).
 *
 * Kupur adetleri TAM SAYI, tutarlar KURUS hassasiyetinde yuvarlanir:
 * 0.10 / 0.25 / 0.50 gibi birimlerle float toplami (0.30000000000000004)
 * kapanis sayimini ve fark hesabini kaydiriyordu.
 */

/** POS kasa sayiminda kullanilan kupur birimleri (TRY), buyukten kucuge. */
export const KUPURLER = Object.freeze([200, 100, 50, 20, 10, 5, 1, 0.5, 0.25, 0.1])

const aktifDil = () => {
  const locale = i18n?.global?.locale
  const deger = locale && typeof locale === 'object' && 'value' in locale ? locale.value : locale
  return deger === 'en' ? 'en' : 'tr'
}

const yuvarla = (deger) => Math.round((Number(deger) || 0) * 100) / 100

/**
 * Kupur birimi etiketi: tam sayi birimler "200 ₺", kesirli birimler para
 * birimi gibi sabit 2 ondalikla "0,50 ₺" / "0,10 ₺" (EN: "₺0.50" / "₺0.10").
 */
export const kupurEtiketi = (kupur) => {
  const sayi = Number(kupur)
  const deger = Number.isFinite(sayi) ? sayi : 0
  const tamSayi = Number.isInteger(deger)
  const metin = new Intl.NumberFormat(aktifDil() === 'en' ? 'en-GB' : 'tr-TR', {
    minimumFractionDigits: tamSayi ? 0 : 2,
    maximumFractionDigits: 2
  }).format(deger)
  return aktifDil() === 'en' ? `₺${metin}` : `${metin} ₺`
}

/** Bos model: her birim 0 adetle, buyukten kucuge sirali. */
export const bosKupurModeli = (kupurler = KUPURLER) => kupurler.map((kupur) => ({ kupur, adet: 0 }))

/**
 * Gelen veriyi (dizi `[{kupur, adet}]` veya nesne `{ [kupur]: adet }`)
 * sirali ve eksiksiz modele cevirir. Gecersiz/negatif degerler 0 olur.
 */
export const kupurModeliNormalize = (kaynak, kupurler = KUPURLER) => {
  const harita = {}
  const ekle = (k, a) => {
    const kn = Number(k)
    const an = Number(a)
    if (!Number.isFinite(kn) || !Number.isFinite(an) || an <= 0) return
    harita[kn] = (harita[kn] || 0) + Math.floor(an)
  }
  if (Array.isArray(kaynak)) {
    for (const s of kaynak) {
      if (s) ekle(s.kupur, s.adet)
    }
  } else if (kaynak && typeof kaynak === 'object') {
    for (const [k, a] of Object.entries(kaynak)) ekle(k, a)
  }
  return kupurler.map((kupur) => ({ kupur, adet: harita[kupur] || 0 }))
}

/** Model toplam tutari (kurus hassasiyetinde). */
export const kupurToplam = (model) => {
  if (!Array.isArray(model)) return 0
  const toplam = model.reduce((acc, s) => {
    const kupur = Number(s?.kupur)
    const adet = Number(s?.adet)
    if (!Number.isFinite(kupur) || !Number.isFinite(adet) || adet <= 0) return acc
    return acc + kupur * Math.floor(adet)
  }, 0)
  return yuvarla(toplam)
}

/** Satir gorunumu: [{kupur, adet, tutar}] (adet negatifse 0). */
export const kupurSatirlari = (model) =>
  (Array.isArray(model) ? model : []).map((s) => {
    const kupur = Number(s?.kupur) || 0
    const adet = Math.max(0, Math.floor(Number(s?.adet) || 0))
    return { kupur, adet, tutar: yuvarla(kupur * adet) }
  })

/** API govdesi icin yalnizca adet > 0 olan kalemler; hic yoksa null. */
export const kupurPayload = (model) => {
  const kalemler = kupurSatirlari(model)
    .filter((s) => s.adet > 0)
    .map(({ kupur, adet }) => ({ kupur, adet }))
  return kalemler.length ? kalemler : null
}

/** Sayilan - beklenen (kurus hassasiyetinde). */
export const farkHesapla = (sayilan, beklenen) => yuvarla((Number(sayilan) || 0) - (Number(beklenen) || 0))

/** 'sifir' | 'eksik' | 'fazla' (fark gecersizse null). */
export const farkDurumu = (fark) => {
  if (fark === null || fark === undefined || !Number.isFinite(Number(fark))) return null
  const deger = yuvarla(fark)
  if (deger === 0) return 'sifir'
  return deger < 0 ? 'eksik' : 'fazla'
}

/** Fark aciklamasi UI kurali: trim sonrasi en az 3 karakter. */
export const farkAciklamaGecerli = (metin) => typeof metin === 'string' && metin.trim().length >= 3

/**
 * Rapor kupur tablosu: birim, acilis adedi, kapanis adedi.
 * Iki tarafta da 0 olan birimler listelenmez.
 */
export const kupurRaporSatirlari = (acilisKupurler, kapanisKupurler) => {
  const acilis = kupurModeliNormalize(acilisKupurler)
  const kapanis = kupurModeliNormalize(kapanisKupurler)
  return acilis
    .map((s, i) => ({ kupur: s.kupur, acilis: s.adet, kapanis: kapanis[i]?.adet || 0 }))
    .filter((s) => s.acilis > 0 || s.kapanis > 0)
}
