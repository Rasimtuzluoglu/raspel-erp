/**
 * Istisna Yonetim Merkezi yardimcilari.
 * Saf fonksiyonlar ayri tutulur; etiketler i18n uzerinden cozulur.
 */

export const DURUMLAR = [
  'ACIK',
  'ATANDI',
  'INCELENIYOR',
  'BEKLEMEDE',
  'COZULDU',
  'KAPATILDI',
  'YOK_SAYILDI',
  'IPTAL'
]

export const ONEMLER = ['KRITIK', 'YUKSEK', 'ORTA', 'DUSUK']

export const KATEGORILER = [
  'STOK',
  'FINANS',
  'SIPARIS',
  'TEDARIK',
  'MUTABAKAT',
  'ENTEGRASYON',
  'TESLIMAT',
  'DIGER'
]

export const KAPALI_DURUMLAR = ['KAPATILDI', 'YOK_SAYILDI', 'IPTAL']

export const KAPSAM_SEKMELERI = [
  { id: '', anahtar: 'hepsi' },
  { id: 'benim', anahtar: 'benim' },
  { id: 'rolum', anahtar: 'rolum' },
  { id: 'geciken', anahtar: 'geciken' },
  { id: 'yaklasan', anahtar: 'yaklasan' },
  { id: 'eskalasyonda', anahtar: 'eskalasyonda' },
  { id: 'dogrulama', anahtar: 'dogrulama' },
  { id: 'kapali', anahtar: 'kapali' }
]

export const SIRALAMALAR = [
  { id: 'SONTARIH', anahtar: 'siralamaSonTarih' },
  { id: 'OLUSTURMA', anahtar: 'siralamaOlusturma' },
  { id: 'TEKRAR', anahtar: 'siralamaTekrar' }
]

export const TETIK_TIPLERI = ['SURE_YUZDE', 'GECIKME_DAKIKA', 'SAHIPSIZ_YUZDE']

export const HEDEF_TIPLERI = [
  'SORUMLU',
  'SORUMLU_VE_ADMIN',
  'SORUMLU_ROL',
  'ROL',
  'KULLANICI',
  'ADMIN'
]

export const BILDIRIM_KANALLARI = ['UYGULAMA', 'EPOSTA', 'PUSH', 'TUMU']

/**
 * Bilinen kural kodlari icin dinamik kosul alanlari.
 * `tip`: number | text. `ondalik` virguldan sonra 2 basamak serbest birakir.
 */
export const KURAL_KOSUL_ALANLARI = {
  KREDI_LIMITI_ASIMI: [{ anahtar: 'toleransYuzde', tip: 'number', varsayilan: 0 }],
  SIPARIS_HAZIRLIK_GECIKMESI: [
    { anahtar: 'hazirlikSaat', tip: 'number', varsayilan: 24 },
    { anahtar: 'kapsamTur', tip: 'text', varsayilan: 'SATIS' }
  ],
  TEDARIK_TESLIMAT_GECIKMESI: [{ anahtar: 'varsayilanTedarikGun', tip: 'number', varsayilan: 7 }],
  KASA_BANKA_UYUSMAZLIGI: [
    { anahtar: 'gun', tip: 'number', varsayilan: 7 },
    { anahtar: 'tolerans', tip: 'number', varsayilan: 0.01, ondalik: true }
  ],
  YUKSEK_ISKONTO: [
    { anahtar: 'maxIskontoYuzde', tip: 'number', varsayilan: 20 },
    { anahtar: 'minIskontoTutar', tip: 'number', varsayilan: 5000 },
    { anahtar: 'gun', tip: 'number', varsayilan: 30 }
  ]
}

export const KURAL_KOSUL_DIGER_KODLAR = [
  'NEGATIF_STOK',
  'SENKRONIZASYON_HATASI',
  'KASA_SAYIM_FARKI',
  'TESLIMAT_GECIKMESI'
]

export const kaynakRota = (kaynakTuru) => {
  const harita = {
    FATURA: '/faturalar',
    STOK: '/stoklar',
    DEPO_STOK: '/stoklar',
    SIPARIS: '/siparisler',
    SATIS_SIPARIS: '/siparisler',
    SATINALMA: '/satinalma',
    SATINALMA_SIPARIS: '/satinalma',
    KASA_VARDIYA: '/kasa',
    KASA_HAREKETI: '/banka-mutabakat',
    BANKA_HAREKETI: '/banka-mutabakat',
    BANKA_EKSTRE_SATIRI: '/banka-mutabakat',
    TESLIMAT: '/teslimatlar',
    ENTEGRASYON: '/sistem?sekme=hatalar',
    HATA_GRUBU: '/sistem?sekme=hatalar'
  }
  return harita[String(kaynakTuru || '').toUpperCase()] || null
}

export const kaynakEtiketi = (kaynak, t) => {
  if (!kaynak) return '-'
  const anahtar = `istisna.kaynak.${kaynak}`
  const metin = t(anahtar)
  return metin === anahtar ? kaynak : metin
}

export const durumEtiketi = (durum, t) => {
  if (!durum) return '-'
  const anahtar = `istisna.durum.${durum}`
  const metin = t(anahtar)
  return metin === anahtar ? durum : metin
}

export const onemEtiketi = (onem, t) => {
  if (!onem) return '-'
  const anahtar = `istisna.onem.${onem}`
  const metin = t(anahtar)
  return metin === anahtar ? onem : metin
}

export const kategoriEtiketi = (kategori, t) => {
  if (!kategori) return '-'
  const anahtar = `istisna.kategori.${kategori}`
  const metin = t(anahtar)
  return metin === anahtar ? kategori : metin
}

export const slaEtiketi = (slaDurumu, t) => {
  if (!slaDurumu) return '-'
  const anahtarPar = slaDurumu === 'COZULDU' ? 'TAMAM' : slaDurumu
  const anahtar = `istisna.sla.${anahtarPar}`
  const metin = t(anahtar)
  return metin === anahtar ? slaDurumu : metin
}

export const durumSinifi = (durum) => {
  if (durum === 'COZULDU' || durum === 'KAPATILDI') return 'ist-rozet--iyi'
  if (durum === 'IPTAL') return 'ist-rozet--kotu'
  if (durum === 'YOK_SAYILDI' || durum === 'BEKLEMEDE') return 'ist-rozet--notr'
  if (durum === 'ATANDI' || durum === 'INCELENIYOR') return 'ist-rozet--bilgi'
  if (durum === 'ACIK') return 'ist-rozet--uyari'
  return 'ist-rozet--notr'
}

export const onemSinifi = (onem) => {
  if (onem === 'KRITIK') return 'ist-rozet--kotu'
  if (onem === 'YUKSEK') return 'ist-rozet--uyari'
  if (onem === 'ORTA') return 'ist-rozet--bilgi'
  if (onem === 'DUSUK') return 'ist-rozet--notr'
  return 'ist-rozet--notr'
}

export const slaSinifi = (slaDurumu) => {
  if (slaDurumu === 'GECIKTI') return 'ist-sla--gecikti'
  if (slaDurumu === 'YAKLASIYOR') return 'ist-sla--yaklasiyor'
  if (slaDurumu === 'COZULDU' || slaDurumu === 'KAPALI') return 'ist-sla--tamam'
  return 'ist-sla--normal'
}

/**
 * SLA son tarihine kalan/geciken sureyi insan okunur metne cevirir.
 * `simdi` testlerde determinist olmasina izin verir.
 */
export const kalanSureMetni = (sonTarih, t, { slaDurumu = '', simdi = Date.now() } = {}) => {
  if (slaDurumu === 'COZULDU' || slaDurumu === 'KAPALI') return t('istisna.sla.slaTamamlandi')
  if (!sonTarih) return t('istisna.sla.belirsiz')
  const hedef = new Date(sonTarih).getTime()
  if (Number.isNaN(hedef)) return t('istisna.sla.belirsiz')
  const fark = hedef - simdi
  const mutlak = Math.abs(fark)
  const gun = Math.floor(mutlak / 86400000)
  const saat = Math.floor((mutlak % 86400000) / 3600000)
  const dakika = Math.floor((mutlak % 3600000) / 60000)
  let sure
  if (gun > 0) sure = t('istisna.sla.gunSaat', { gun, saat })
  else if (saat > 0) sure = t('istisna.sla.saatDakika', { saat, dakika })
  else sure = t('istisna.sla.dakika', { dakika })
  return fark < 0 ? t('istisna.sla.gecikti', { sure }) : t('istisna.sla.kaldi', { sure })
}

export const kullaniciEtiketi = (kullanici) => {
  if (!kullanici) return ''
  return kullanici.displayName || kullanici.username || (kullanici.id != null ? String(kullanici.id) : '')
}

export const hataMesajiAl = (err, t) => {
  if (err?.response?.status === 403) return t('istisna.hata.yetki')
  const veri = err?.response?.data
  if (typeof veri === 'string' && veri.trim()) return veri
  if (veri && typeof veri === 'object' && typeof veri.message === 'string' && veri.message.trim()) {
    return veri.message
  }
  if (err?.message && !/^Request failed/i.test(err.message)) return err.message
  return t('istisna.hata.genel')
}

export const jsonYaz = (deger) => {
  if (deger == null || deger === '') return ''
  if (typeof deger === 'string') {
    try {
      return JSON.stringify(JSON.parse(deger), null, 2)
    } catch {
      return deger
    }
  }
  try {
    return JSON.stringify(deger, null, 2)
  } catch {
    return String(deger)
  }
}

export const bosMu = (deger) => {
  if (deger == null) return true
  if (Array.isArray(deger)) return deger.length === 0
  if (typeof deger === 'object') return Object.keys(deger).length === 0
  return String(deger).trim() === ''
}

export const kuralKosulAlanlari = (kod) => KURAL_KOSUL_ALANLARI[kod] || []

export const kosulAlanEtiketi = (anahtar, t) => {
  const çeviri = t(`istisna.kural.kosulAlanlari.${anahtar}`)
  return çeviri === `istisna.kural.kosulAlanlari.${anahtar}` ? anahtar : çeviri
}

export const adimlariPayload = (adimlar = []) =>
  (adimlar || []).map((adim) => ({
    baslik: String(adim.baslik ?? '').trim(),
    aciklama: String(adim.aciklama ?? '').trim() || undefined,
    zorunlu: adim.zorunlu === true
  }))

export const seviyeleriPayload = (seviyeler = []) =>
  (seviyeler || []).map((seviye, index) => ({
    seviye: Number(seviye.seviye) || index + 1,
    tetikTipi: seviye.tetikTipi,
    tetikDeger: Number(seviye.tetikDeger),
    hedefTip: seviye.hedefTip,
    hedefKullaniciId: seviye.hedefTip === 'KULLANICI' ? seviye.hedefKullaniciId : null,
    hedefRol: seviye.hedefTip === 'ROL' || seviye.hedefTip === 'SORUMLU_ROL' ? seviye.hedefRol || null : null,
    onemYukselt: seviye.onemYukselt === true,
    bildirimKanali: seviye.bildirimKanali,
    aciklama: String(seviye.aciklama ?? '').trim() || null
  }))

export const tarihPayload = (deger) => {
  if (!deger) return undefined
  if (deger instanceof Date) {
    if (Number.isNaN(deger.getTime())) return undefined
    const yil = deger.getFullYear()
    const ay = String(deger.getMonth() + 1).padStart(2, '0')
    const gun = String(deger.getDate()).padStart(2, '0')
    return `${yil}-${ay}-${gun}`
  }
  return String(deger)
}

export const kaynakIdPayload = (deger) => {
  if (deger == null) return undefined
  const metin = String(deger).trim()
  if (!metin) return undefined
  return /^\d+$/.test(metin) ? Number(metin) : metin
}

export const gecmisIslemIkonu = (islem) => {
  const anahtar = String(islem || '').toUpperCase()
  if (anahtar.includes('OLUSTUR') || anahtar.includes('CREATE')) return 'pi pi-plus-circle'
  if (anahtar.includes('ATA') || anahtar.includes('ASSIGN')) return 'pi pi-user-edit'
  if (anahtar.includes('USTLEN')) return 'pi pi-user'
  if (anahtar.includes('DURUM') || anahtar.includes('STATUS')) return 'pi pi-sync'
  if (anahtar.includes('COZ') || anahtar.includes('SOLVE')) return 'pi pi-check-circle'
  if (anahtar.includes('KAPAT') || anahtar.includes('CLOSE')) return 'pi pi-lock'
  if (anahtar.includes('YORUM') || anahtar.includes('COMMENT')) return 'pi pi-comment'
  if (anahtar.includes('ADIM') || anahtar.includes('STEP')) return 'pi pi-list-check'
  if (anahtar.includes('SLA') || anahtar.includes('TARIH')) return 'pi pi-clock'
  if (anahtar.includes('YENIDEN') || anahtar.includes('REOPEN')) return 'pi pi-refresh'
  return 'pi pi-circle'
}

export const gecmisSirali = (gecmis = []) =>
  [...(gecmis || [])].sort((a, b) => {
    const aT = new Date(a?.olusturmaTarihi || 0).getTime()
    const bT = new Date(b?.olusturmaTarihi || 0).getTime()
    return bT - aT
  })

export const adimlarSirali = (adimlar = []) =>
  [...(adimlar || [])].sort((a, b) => (a?.sira ?? 0) - (b?.sira ?? 0))

export const filtreParametreleri = (filtre = {}, { kapsam = '', sayfa = 0, size = 20 } = {}) => {
  const params = { page: sayfa, size }
  if (kapsam) params.kapsam = kapsam
  const anahtarlar = [
    'kategori',
    'kuralKodu',
    'onem',
    'durum',
    'sorumluKullaniciId',
    'sorumluRol',
    'kaynak',
    'q',
    'baslangic',
    'bitis',
    'siralama'
  ]
  for (const anahtar of anahtarlar) {
    const deger = filtre?.[anahtar]
    if (deger != null && String(deger).trim() !== '') params[anahtar] = typeof deger === 'string' ? deger.trim() : deger
  }
  if (filtre?.gecikmis) params.gecikmis = true
  if (filtre?.yaklasan) params.yaklasan = true
  if (filtre?.eskalasyonda) params.eskalasyonda = true
  return params
}
