/**
 * Canlı saha takibi için saf yardımcılar (durum hesabı, göreli süre).
 * Girdi sözleşmesi backend `/api/saha/konumlar` yanıtındaki `sonKonum` nesnesidir.
 */

export const HAREKET_ESIGI_HIZ = 1.5
export const SINYAL_ESIGI_MS = 5 * 60 * 1000

export const SAHA_DURUMLARI = {
  HAREKET: 'hareket',
  DURDU: 'durdu',
  SINYAL_YOK: 'sinyalYok',
  KONUM_YOK: 'konumYok'
}

export const DURUM_FILTRELERI = [
  'tumu',
  SAHA_DURUMLARI.HAREKET,
  SAHA_DURUMLARI.DURDU,
  SAHA_DURUMLARI.SINYAL_YOK,
  SAHA_DURUMLARI.KONUM_YOK
]

/** Son konum koordinatları geçerli ve haritada gösterilebilir mi? */
export function gecerliKonumMu(sonKonum) {
  if (!sonKonum || typeof sonKonum !== 'object') return false
  const { enlem: hamEnlem, boylam: hamBoylam } = sonKonum
  if (
    hamEnlem === null ||
    hamEnlem === undefined ||
    hamEnlem === '' ||
    hamBoylam === null ||
    hamBoylam === undefined ||
    hamBoylam === ''
  ) {
    return false
  }
  const enlem = Number(hamEnlem)
  const boylam = Number(hamBoylam)
  return (
    Number.isFinite(enlem) &&
    Number.isFinite(boylam) &&
    enlem >= -90 &&
    enlem <= 90 &&
    boylam >= -180 &&
    boylam <= 180
  )
}

/**
 * Personel durumu:
 * - sonKonum yok/geçersiz -> `konumYok`
 * - son güncelleme 5 dk'dan eski -> `sinyalYok`
 * - hız 1.5 m/s üzeri -> `hareket`
 * - diğerleri -> `durdu`
 */
export function durumHesapla(sonKonum, simdi = Date.now()) {
  if (!gecerliKonumMu(sonKonum)) return SAHA_DURUMLARI.KONUM_YOK
  const zaman = Date.parse(sonKonum.olusturmaTarihi)
  if (!Number.isFinite(zaman)) return SAHA_DURUMLARI.SINYAL_YOK
  if (simdi - zaman > SINYAL_ESIGI_MS) return SAHA_DURUMLARI.SINYAL_YOK
  const hiz = Number(sonKonum.hiz)
  if (Number.isFinite(hiz) && hiz > HAREKET_ESIGI_HIZ) return SAHA_DURUMLARI.HAREKET
  return SAHA_DURUMLARI.DURDU
}

/** Göreli süre: { birim: 'sn'|'dk'|'saat'|'gun', deger }. Tarih geçersizse null. */
export function gecenSure(olusturmaTarihi, simdi = Date.now()) {
  const zaman = Date.parse(olusturmaTarihi)
  if (!Number.isFinite(zaman)) return null
  const sn = Math.max(0, Math.floor((simdi - zaman) / 1000))
  if (sn < 60) return { birim: 'sn', deger: sn }
  if (sn < 3600) return { birim: 'dk', deger: Math.floor(sn / 60) }
  if (sn < 86400) return { birim: 'saat', deger: Math.floor(sn / 3600) }
  return { birim: 'gun', deger: Math.floor(sn / 86400) }
}

/** Göreli süreyi i18n ile metne çevirir; geçersiz tarihte null döner. */
export function gecenSureMetni(t, olusturmaTarihi, simdi = Date.now()) {
  const sure = gecenSure(olusturmaTarihi, simdi)
  if (!sure) return null
  const anahtar = {
    sn: 'sahaTakip.sureSn',
    dk: 'sahaTakip.sureDk',
    saat: 'sahaTakip.sureSaat',
    gun: 'sahaTakip.sureGun'
  }[sure.birim]
  return t(anahtar, { n: sure.deger })
}
