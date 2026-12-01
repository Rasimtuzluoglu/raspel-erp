/**
 * Anomali gelen kutusu filtreleri.
 *
 * Tek kaynak: liste ve özet sayaçları aynı fonksiyonları kullanır. Böylece
 * "KPI 6 diyor ama listede 3 kayıt var" türü tutarsızlık oluşmaz.
 */

export const ANOMALI_DURUMLARI = {
  TUMU: 'TUMU',
  ACIK: 'ACIK',
  INCELENDI: 'INCELENDI',
  YOK_SAYILDI: 'YOK_SAYILDI',
  ERTELENEN: 'ERTELENEN'
}

const metin = (deger) => (deger == null ? '' : String(deger))

/** `snoozeUntil` gelecekte mi? Geçersiz/boş tarih ertelenmiş sayılmaz. */
export function snoozeAktifMi(a, simdi = Date.now()) {
  const ham = a?.snoozeUntil
  if (!ham) return false
  const zaman = ham instanceof Date ? ham.getTime() : new Date(ham).getTime()
  return Number.isFinite(zaman) && zaman > simdi
}

const aramaHavuzu = (a) => [
  a?.baslik,
  a?.aciklama,
  a?.oneri,
  a?.ilgiliKayitNo,
  a?.tur,
  a?.cariAd,
  a?.sorumluAd,
  a?.durumSebebi
].map(metin).join(' ').toLocaleLowerCase('tr-TR')

const temelEslesme = (a, { seviye = 'TUMU', tur = 'TUMU', sorumlu = 'TUMU', q = '' } = {}) => {
  if (seviye !== 'TUMU' && a?.seviye !== seviye) return false
  if (tur !== 'TUMU' && a?.tur !== tur) return false
  if (sorumlu === 'ATANMAMIS' && a?.sorumluId != null) return false
  if (sorumlu !== 'TUMU' && sorumlu !== 'ATANMAMIS'
    && String(a?.sorumluId ?? '') !== String(sorumlu)) return false
  const aranan = metin(q).trim().toLocaleLowerCase('tr-TR')
  if (aranan && !aramaHavuzu(a).includes(aranan)) return false
  return true
}

/** Seviye/tür/sorumlu/arama filtreleri; durum ve gizleme uygulanmaz. */
export function temelFiltre(liste, filtreler = {}) {
  return (Array.isArray(liste) ? liste : []).filter((a) => temelEslesme(a, filtreler))
}

/**
 * Görünen liste. `YOK_SAYILDI` seçiliyse gizleme anahtarından bağımsız olarak
 * gösterilir; aksi halde "Yok sayıldı" filtresi boş görünürdü.
 */
export function gorunurFiltre(liste, {
  durum = 'TUMU',
  seviye = 'TUMU',
  tur = 'TUMU',
  sorumlu = 'TUMU',
  q = '',
  gizlenenleriGoster = false,
  simdi = Date.now()
} = {}) {
  return temelFiltre(liste, { seviye, tur, sorumlu, q }).filter((a) => {
    const ertelenen = snoozeAktifMi(a, simdi)
    if (durum === 'ERTELENEN') return ertelenen
    if (ertelenen) return false
    if (durum === 'ACIK') return !a?.durum
    if (durum === 'INCELENDI') return a?.durum === 'INCELENDI'
    if (durum === 'YOK_SAYILDI') return a?.durum === 'YOK_SAYILDI'
    return gizlenenleriGoster || a?.durum !== 'YOK_SAYILDI'
  })
}

/**
 * Özet sayaçları. Açık/Yüksek/İncelendi görünen kümeden; Gizlenen ise
 * seviye/tür/sorumlu/arama filtrelerine uyan tüm yok sayılmış kayıtlardan hesaplanır.
 */
export function ozetHesapla(liste, {
  seviye = 'TUMU',
  tur = 'TUMU',
  sorumlu = 'TUMU',
  q = '',
  gizlenenleriGoster = false,
  simdi = Date.now()
} = {}) {
  const temel = temelFiltre(liste, { seviye, tur, sorumlu, q })
  const gorunen = temel.filter((a) => !snoozeAktifMi(a, simdi)
    && (gizlenenleriGoster || a?.durum !== 'YOK_SAYILDI'))
  return {
    acik: gorunen.filter((a) => !a?.durum).length,
    yuksek: gorunen.filter((a) => a?.seviye === 'YUKSEK').length,
    incelendi: gorunen.filter((a) => a?.durum === 'INCELENDI').length,
    gizlenen: temel.filter((a) => !snoozeAktifMi(a, simdi) && a?.durum === 'YOK_SAYILDI').length,
    ertelenen: temel.filter((a) => snoozeAktifMi(a, simdi)).length
  }
}

/**
 * Tekil bulguları `tur + cariId` (cariId yoksa yalnız `tur`) bazında vakalara
 * gruplar. Üyeler korunur; tutar toplanır; en yüksek seviye ve durum özeti
 * hesaplanır. Girdi sırası korunur.
 */
export function vakaGrupla(liste, simdi = Date.now()) {
  const seviyeSira = { KRITIK: 4, YUKSEK: 3, ORTA: 2, DUSUK: 1 }
  const gruplar = new Map()

  for (const a of Array.isArray(liste) ? liste : []) {
    const tur = a?.tur || 'DIGER'
    const cariId = a?.cariId ?? null
    const anahtar = `${tur}:${cariId == null ? 'cari-yok' : cariId}`

    if (!gruplar.has(anahtar)) {
      gruplar.set(anahtar, {
        anahtar,
        tur,
        cariId,
        cariAd: a?.cariAd || null,
        uyeler: [],
        adet: 0,
        toplamTutar: 0,
        tutarVar: false,
        enYuksekSeviye: null,
        durumOzeti: { acik: 0, incelendi: 0, ertelenen: 0, gizlenen: 0 },
        sorumlular: []
      })
    }

    const vaka = gruplar.get(anahtar)
    vaka.uyeler.push(a)
    if (!vaka.cariAd && a?.cariAd) vaka.cariAd = a.cariAd

    if (a?.tutar != null) {
      const tutar = Number(a.tutar)
      if (Number.isFinite(tutar)) {
        vaka.toplamTutar += tutar
        vaka.tutarVar = true
      }
    }

    if ((seviyeSira[a?.seviye] || 0) > (seviyeSira[vaka.enYuksekSeviye] || 0)) {
      vaka.enYuksekSeviye = a.seviye
    }

    if (snoozeAktifMi(a, simdi)) vaka.durumOzeti.ertelenen += 1
    else if (a?.durum === 'INCELENDI') vaka.durumOzeti.incelendi += 1
    else if (a?.durum === 'YOK_SAYILDI') vaka.durumOzeti.gizlenen += 1
    else vaka.durumOzeti.acik += 1

    const sorumluAnahtar = a?.sorumluId ?? a?.sorumluAd
    if (sorumluAnahtar != null
      && !vaka.sorumlular.some((s) => String(s.id ?? s.ad) === String(sorumluAnahtar))) {
      vaka.sorumlular.push({ id: a.sorumluId ?? null, ad: a.sorumluAd || null })
    }
  }

  return [...gruplar.values()].map((vaka) => ({
    ...vaka,
    adet: vaka.uyeler.length
  }))
}

const secimKumesi = (secili) => (secili instanceof Set ? secili : new Set(secili || []))

const GECERLI_DURUMLAR = new Set(['AKTIF', 'ACIK', 'INCELENDI', 'YOK_SAYILDI', 'ERTELENEN', 'ERTELENDI', 'TUMU'])
const GECERLI_SEVIYELER = new Set(['TUMU', 'YUKSEK', 'ORTA', 'DUSUK'])

const apiDurum = (durum) => (durum === 'ERTELENEN' ? 'ERTELENDI' : durum)

/** `/sayfa` ve Excel için filtre parametreleri. */
export function apiSayfaParametreleri({
  durum = 'AKTIF',
  seviye = 'TUMU',
  tur = 'TUMU',
  q = '',
  sorumlu = 'TUMU',
  page = 0,
  size = 20
} = {}) {
  const params = {
    durum: apiDurum(GECERLI_DURUMLAR.has(durum) ? durum : 'AKTIF'),
    page: Math.max(0, Number(page) || 0),
    size: Math.max(1, Math.min(Number(size) || 20, 100))
  }
  if (GECERLI_SEVIYELER.has(seviye) && seviye !== 'TUMU') params.seviye = seviye
  if (tur && tur !== 'TUMU') params.tur = tur
  const aranan = metin(q).trim()
  if (aranan) params.q = aranan
  if (sorumlu === 'ATANMAMIS') params.sorumluId = -1
  else if (sorumlu != null && sorumlu !== 'TUMU' && sorumlu !== ''
    && Number.isFinite(Number(sorumlu))) params.sorumluId = Number(sorumlu)
  return params
}

/** Varsayılan sayfa boyutu; URL'de yalnızca farklı değerler taşınır. */
export const ANOMALI_SAYFA_BOYUTU = 20

const gecerliSayfaBoyutu = (deger) => {
  const sayi = Number(deger)
  if (!Number.isFinite(sayi)) return ANOMALI_SAYFA_BOYUTU
  return Math.max(1, Math.min(Math.trunc(sayi), 100))
}

/** URL query'ye yazılacak filtreler (varsayılanlar dışarıda). */
export function urlFiltreParametreleri({
  durum = 'AKTIF',
  seviye = 'TUMU',
  tur = 'TUMU',
  q = '',
  sorumlu = 'TUMU',
  sayfa = 0,
  size = ANOMALI_SAYFA_BOYUTU
} = {}) {
  const query = {}
  if (durum !== 'AKTIF') query.durum = apiDurum(durum)
  if (seviye !== 'TUMU') query.seviye = seviye
  if (tur !== 'TUMU') query.tur = tur
  const aranan = metin(q).trim()
  if (aranan) query.q = aranan
  if (sorumlu === 'ATANMAMIS') query.sorumlu = '-1'
  else if (sorumlu != null && sorumlu !== 'TUMU' && sorumlu !== ''
    && Number.isFinite(Number(sorumlu))) query.sorumlu = String(sorumlu)
  if (Number(sayfa) > 0) query.sayfa = String(Number(sayfa))
  const boyut = gecerliSayfaBoyutu(size)
  if (boyut !== ANOMALI_SAYFA_BOYUTU) query.size = String(boyut)
  return query
}

/** URL query'sinden güvenli filtre durumu. */
export function urlFiltreleriniOku(query = {}) {
  const hamDurum = metin(query.durum).toUpperCase()
  let durum = 'AKTIF'
  if (hamDurum === 'ERTELENDI') durum = 'ERTELENEN'
  else if (GECERLI_DURUMLAR.has(hamDurum)) durum = hamDurum

  const hamSorumlu = metin(query.sorumlu).trim()
  let sorumlu = 'TUMU'
  if (hamSorumlu === '-1' || hamSorumlu.toLocaleLowerCase('tr-TR') === 'atanmamis') {
    sorumlu = 'ATANMAMIS'
  } else if (hamSorumlu && Number.isFinite(Number(hamSorumlu))) {
    sorumlu = Number(hamSorumlu)
  }

  let seviye = metin(query.seviye).toUpperCase()
  if (!GECERLI_SEVIYELER.has(seviye)) seviye = 'TUMU'
  const tur = query.tur && query.tur !== 'TUMU' ? String(query.tur) : 'TUMU'
  const sayfa = Math.max(0, parseInt(query.sayfa, 10) || 0)
  const size = gecerliSayfaBoyutu(query.size)

  return {
    durum,
    seviye,
    tur,
    q: query.q ? String(query.q) : '',
    sorumlu,
    sayfa,
    size
  }
}

/** Görünen satırlardan seçili olanların id'leri. */
export function secimIdleri(secili, liste) {
  const set = secimKumesi(secili)
  return (Array.isArray(liste) ? liste : [])
    .filter((a) => a?.id != null && set.has(a.id))
    .map((a) => a.id)
}

/** Görünen tüm satırlar seçili mi? */
export function tumuSeciliMi(secili, liste) {
  const satirlar = Array.isArray(liste) ? liste : []
  return satirlar.length > 0 && secimIdleri(secili, satirlar).length === satirlar.length
}

/** Görünen satırların bir kısmı seçili mi? */
export function kismiSeciliMi(secili, liste) {
  const satirlar = Array.isArray(liste) ? liste : []
  const adet = secimIdleri(secili, satirlar).length
  return adet > 0 && adet < satirlar.length
}
