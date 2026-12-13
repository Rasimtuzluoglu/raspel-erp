// Stok kartinda KDV orani tanimli DEGILSE kullanilacak oran (KDV'ye tabi
// standart mal/hizmet orani). Satis ekranindaki varsayilan da BUNUNLA ayni
// olmali: aksi halde kullanici %0 gosterirken backend %20 hesaplar ve ekrandaki
// toplam ile kaydedilen toplam ayrisir.
export const VARSAYILAN_KDV_ORANI = 20

export const kdvOrani = (kalem) => kalem?.kdvOrani ?? VARSAYILAN_KDV_ORANI

export const kalemMiktar = (kalem) => kalem?.miktar ?? kalem?.adet ?? 1

// FATURA/SATIŞ: birim fiyat KDV DAHİL kabul edilir (perakende etiket fiyatı).
// Böylece ekranda/fişte gösterilen ve tahsil edilen tutar, kayıtlı genel toplama eşittir.
export const kalemBrut = (kalem) => kalemMiktar(kalem) * (kalem?.birimFiyat || 0)

export const kalemIskontoluBrut = (kalem) => {
  const iskontoOran = (kalem?.iskontoOrani || 0) / 100
  return kalemBrut(kalem) * (1 - iskontoOran)
}

// KDV, iskontolu brüt tutardan ayrıştırılır (iç yüzde).
export const kalemNetTutar = (kalem) => {
  const brut = kalemIskontoluBrut(kalem)
  return brut / (1 + kdvOrani(kalem) / 100)
}

export const kalemKdv = (kalem) => kalemIskontoluBrut(kalem) - kalemNetTutar(kalem)

// Satır toplamı KDV dahildir (ekranda/fişte gösterilen tutar).
export const kalemTutar = (kalem) => kalemIskontoluBrut(kalem)

// TEKLİF konvansiyonu: satır iskontosu yalnız netten düşer, KDV brüt üzerinden alınır.
// (TeklifService ile birebir uyumlu; satış faturalarını etkilemez.)
export const kalemBrutKdv = (kalem) => kalemBrut(kalem) * (kdvOrani(kalem) / 100)

/**
 * Backend `util/FaturaTutar.satir` ile AYNI yuvarlama: satır neti 2 haneye
 * yuvarlanır, KDV `brüt - net` olarak bulunur (ayrı yuvarlanmaz). İki taraf
 * farklı yuvarlarsa ekrandaki önizleme ile kaydedilen fatura kuruş düzeyinde
 * ayrışır.
 */
const ikiHane = (deger) => {
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return 0
  // `toFixed(6)` kayan nokta gürültüsünü (100.49999999999999) temizler; ardından
  // HALF_UP yuvarlama yapılır. BigDecimal yarıçapındaki fark bu ölçekte oluşmaz.
  return Math.round(Number((sayi * 100).toFixed(6))) / 100
}

/** KDV dahil birim fiyattan satır brüt/net/KDV tutarlarını üretir. */
export const kdvDahilSatir = (kalem) => {
  const brut = kalemMiktar(kalem) * (kalem?.birimFiyat || 0)
  const bolen = 1 + kdvOrani(kalem) / 100
  const net = ikiHane(bolen > 0 ? brut / bolen : brut)
  return { brut: ikiHane(brut), net, kdv: ikiHane(brut - net) }
}

/**
 * Belge toplamları (KDV dahil model): ara toplam = netlerin toplamı,
 * KDV = satır KDV'lerinin toplamı, genel toplam = brütlerin toplamı.
 * `genelToplam == araToplam + kdv` yuvarlama toleransıyla korunur.
 */
export const kdvDahilToplamlari = (kalemler = []) => {
  const toplam = (kalemler || []).reduce(
    (acc, kalem) => {
      const satir = kdvDahilSatir(kalem)
      return {
        araToplam: acc.araToplam + satir.net,
        kdv: acc.kdv + satir.kdv,
        genelToplam: acc.genelToplam + satir.brut
      }
    },
    { araToplam: 0, kdv: 0, genelToplam: 0 }
  )
  return {
    araToplam: ikiHane(toplam.araToplam),
    kdv: ikiHane(toplam.kdv),
    genelToplam: ikiHane(toplam.genelToplam)
  }
}

export const teklifOzet = (kalemler = [], iskontoOrani = 0) => {
  const araToplam = kalemler.reduce((t, k) => {
    const iskontoOran = (k?.iskontoOrani || 0) / 100
    return t + kalemBrut(k) * (1 - iskontoOran)
  }, 0)
  const kdv = kalemler.reduce((t, k) => t + (kalemBrutKdv(k) || 0), 0)
  const iskontoTutari = (araToplam * (iskontoOrani || 0)) / 100
  return {
    araToplam,
    kdv,
    iskontoTutari,
    genelToplam: araToplam - iskontoTutari + kdv
  }
}
