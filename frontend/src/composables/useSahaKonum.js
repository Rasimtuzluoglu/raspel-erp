import { ref } from 'vue'

/**
 * Saha personelinin konum paylaşımı (yalnızca uygulama açıkken).
 *
 * - Periyodik gönderim: `watchPosition` ile izlenir; en az `periyodikMs` veya
 *   `hareketEsigiM` metre hareket koşuluyla `PERIYODIK` kaydı gönderilir.
 * - Tek seferlik gönderim: `YOLDA` geçişi (`PERIYODIK`) ve teslim tamamlanması
 *   (`TESLIMAT`) için anlık konum alınır.
 * - İzin reddi / destek yoksa akış bloklanmaz; kullanıcıya yalnızca bir kez
 *   uyarı verilir. Ağ hataları sessizce yutulur (kullanıcıyı bloke etmez).
 */

export const VARSAYILAN_PERIYODIK_MS = 30_000
export const VARSAYILAN_HAREKET_ESIGI_M = 40
const TEK_SEFER_TIMEOUT_MS = 8_000
const KONUM_GECERLILIK_MS = 60_000

const RADYAN = Math.PI / 180

/** İki koordinat arasındaki büyük daire mesafesi (metre). */
export function mesafeMetre(a, b) {
  if (!a || !b) return Infinity
  const dLat = (b.enlem - a.enlem) * RADYAN
  const dLon = (b.boylam - a.boylam) * RADYAN
  const lat1 = a.enlem * RADYAN
  const lat2 = b.enlem * RADYAN
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) ** 2
  return 6371000 * 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h))
}

function geoAl() {
  if (typeof navigator === 'undefined') return null
  return navigator.geolocation || null
}

function cevrimiciMi() {
  return !(typeof navigator !== 'undefined' && navigator.onLine === false)
}

function konumCevir(pos) {
  const c = pos?.coords || {}
  const enlem = Number(c.latitude)
  const boylam = Number(c.longitude)
  if (!Number.isFinite(enlem) || !Number.isFinite(boylam)) return null
  return {
    enlem,
    boylam,
    dogruluk: Number.isFinite(c.accuracy) ? c.accuracy : undefined,
    hiz: Number.isFinite(c.speed) ? c.speed : undefined,
    yon: Number.isFinite(c.heading) ? c.heading : undefined
  }
}

function govdeOlustur(konum, kaynak, teslimatId) {
  const govde = { enlem: konum.enlem, boylam: konum.boylam, kaynak }
  if (Number.isFinite(konum.dogruluk)) govde.dogruluk = konum.dogruluk
  if (Number.isFinite(konum.hiz)) govde.hiz = konum.hiz
  if (Number.isFinite(konum.yon)) govde.yon = konum.yon
  if (teslimatId != null) govde.teslimatId = teslimatId
  return govde
}

export function useSahaKonum({
  gonderici,
  uyariGoster,
  aktifTeslimatId,
  periyodikMs = VARSAYILAN_PERIYODIK_MS,
  hareketEsigiM = VARSAYILAN_HAREKET_ESIGI_M,
  simdi = () => Date.now()
} = {}) {
  const izleniyor = ref(false)
  let watchId = null
  let uyariVerildi = false
  let izinReddedildi = false
  let sonGonderimZamani = 0
  let sonGonderimNokta = null
  let sonKonum = null

  const uyariBirKez = (anahtar) => {
    if (uyariVerildi) return
    uyariVerildi = true
    try {
      uyariGoster?.(anahtar)
    } catch {
      /* uyarı gösterimi akışı bloklamaz */
    }
  }

  const gonder = (konum, kaynak, teslimatId) => {
    if (typeof gonderici !== 'function' || !cevrimiciMi()) return Promise.resolve(false)
    try {
      return Promise.resolve(gonderici(govdeOlustur(konum, kaynak, teslimatId)))
        .then(() => true)
        .catch(() => false)
    } catch {
      return Promise.resolve(false)
    }
  }

  const esikAsildiMi = (konum) => {
    if (!sonGonderimZamani) return true
    if (simdi() - sonGonderimZamani >= periyodikMs) return true
    if (sonGonderimNokta && mesafeMetre(sonGonderimNokta, konum) >= hareketEsigiM) return true
    return false
  }

  const izlemeyiDurdur = () => {
    const geo = geoAl()
    if (watchId != null && typeof geo?.clearWatch === 'function') {
      try {
        geo.clearWatch(watchId)
      } catch {
        /* yoksay */
      }
    }
    watchId = null
    izleniyor.value = false
  }

  const konumGeldi = (pos) => {
    const konum = konumCevir(pos)
    if (!konum) return
    sonKonum = { ...konum, zaman: simdi() }
    if (!esikAsildiMi(konum)) return
    sonGonderimZamani = simdi()
    sonGonderimNokta = { enlem: konum.enlem, boylam: konum.boylam }
    const teslimatId = typeof aktifTeslimatId === 'function' ? aktifTeslimatId() : null
    void gonder(konum, 'PERIYODIK', teslimatId)
  }

  const izlemeyiBaslat = () => {
    if (watchId != null || izinReddedildi) return false
    const geo = geoAl()
    if (!geo || typeof geo.watchPosition !== 'function') {
      uyariBirKez('desteklenmiyor')
      return false
    }
    try {
      let senkron = true
      const id = geo.watchPosition(
        konumGeldi,
        (err) => {
          if (err?.code === 1) {
            izinReddedildi = true
            if (!senkron) izlemeyiDurdur()
            uyariBirKez('izinReddedildi')
          }
        },
        { enableHighAccuracy: true, maximumAge: 10_000, timeout: 15_000 }
      )
      senkron = false
      if (izinReddedildi) {
        // Hata senkron tetiklendiyse izleme kimliği henüz saklanmadı; doğrudan temizle.
        if (id != null && typeof geo.clearWatch === 'function') {
          try {
            geo.clearWatch(id)
          } catch {
            /* yoksay */
          }
        }
        watchId = null
        izleniyor.value = false
        return false
      }
      watchId = id
      izleniyor.value = watchId != null
      return izleniyor.value
    } catch {
      watchId = null
      izleniyor.value = false
      uyariBirKez('desteklenmiyor')
      return false
    }
  }

  /**
   * Anlık konumu bir kez gönderir. Konum alınamazsa son bilinen konuma (varsa) düşer.
   * Hata durumunda sessizce false döner.
   */
  const tekSeferlikGonder = (kaynak, { teslimatId } = {}) => {
    const gonderKonum = (konum) => {
      if (!konum) return Promise.resolve(false)
      sonGonderimZamani = simdi()
      sonGonderimNokta = { enlem: konum.enlem, boylam: konum.boylam }
      sonKonum = { ...konum, zaman: simdi() }
      return gonder(konum, kaynak, teslimatId)
    }
    const geo = geoAl()
    if (!geo || typeof geo.getCurrentPosition !== 'function') {
      uyariBirKez('desteklenmiyor')
      return Promise.resolve(false)
    }
    return new Promise((coz) => {
      let bitti = false
      const bitir = (deger) => {
        if (bitti) return
        bitti = true
        coz(deger)
      }
      const yedek = () => {
        if (sonKonum) void gonderKonum(sonKonum).then(bitir)
        else bitir(false)
      }
      try {
        geo.getCurrentPosition(
          (pos) => {
            const konum = konumCevir(pos)
            if (!konum) {
              yedek()
              return
            }
            void gonderKonum(konum).then(bitir)
          },
          (err) => {
            if (err?.code === 1) uyariBirKez('izinReddedildi')
            yedek()
          },
          { enableHighAccuracy: true, maximumAge: 15_000, timeout: TEK_SEFER_TIMEOUT_MS }
        )
      } catch {
        yedek()
      }
    })
  }

  /** Elde hazır konumu (ör. ziyaret için `getCurrentPosition` sonucu) doğrudan gönderir. */
  const konumGonder = (konum, kaynak, teslimatId) => {
    if (!konum) return Promise.resolve(false)
    const temiz = {
      enlem: Number(konum.enlem),
      boylam: Number(konum.boylam),
      dogruluk: Number.isFinite(konum.dogruluk) ? konum.dogruluk : undefined,
      hiz: Number.isFinite(konum.hiz) ? konum.hiz : undefined,
      yon: Number.isFinite(konum.yon) ? konum.yon : undefined
    }
    if (!Number.isFinite(temiz.enlem) || !Number.isFinite(temiz.boylam)) return Promise.resolve(false)
    sonKonum = { ...temiz, zaman: simdi() }
    return gonder(temiz, kaynak, teslimatId)
  }

  /** Önbellekteki son konumun yaşı (ms); yoksa null. */
  const sonKonumYasi = () => (sonKonum ? simdi() - sonKonum.zaman : null)

  return {
    izleniyor,
    izlemeyiBaslat,
    izlemeyiDurdur,
    tekSeferlikGonder,
    konumGonder,
    sonKonumYasi,
    temizle: izlemeyiDurdur
  }
}

export { KONUM_GECERLILIK_MS }
