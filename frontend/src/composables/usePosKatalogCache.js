import { safeGet, safeSet } from '../utils/safeStorage.js'
import { indexedDbDeposu, indexedDbVarMi, POS_KATALOG_MAGAZA } from './posDeposu.js'

/**
 * POS katalog onbellegi - son basarili katalog anlik goruntusu.
 *
 * Birincil depo IndexedDB (`raspel-pos` / `katalog`, keyPath: `anahtar`),
 * yedek depo localStorage'dir. Kayitlar sirket + sube + fiyat listesi
 * baglamiyla anahtarlanir; boylece ayni cihazda farkli sube/oturumlar
 * birbirinin katalogunu ezmez.
 *
 * Eski `raspel_pos_katalog_onbellek` (tek nesne) formati ilk acilista
 * `varsayilan` baglamina tasinir.
 */

const ANAHTAR = 'raspel_pos_katalog_onbellek'
export const MAKS_ONBELLEK = 2000
export const VARSAYILAN_KATALOG_ANAHTARI = 'varsayilan'

function kimlikParcasi(deger) {
  if (deger === null || deger === undefined || deger === '') return 'tum'
  return String(deger)
}

/** Sirket + sube + fiyat listesi icin kararli, okunabilir onbellek anahtari. */
export function katalogBaglamAnahtari({ sirketId = null, subeId = null, fiyatListesi = null } = {}) {
  if (
    (sirketId === null || sirketId === undefined || sirketId === '') &&
    (subeId === null || subeId === undefined || subeId === '') &&
    (fiyatListesi === null || fiyatListesi === undefined || fiyatListesi === '')
  ) {
    return VARSAYILAN_KATALOG_ANAHTARI
  }
  return [
    `sirket:${kimlikParcasi(sirketId)}`,
    `sube:${kimlikParcasi(subeId)}`,
    `fiyat:${kimlikParcasi(fiyatListesi || 'varsayilan')}`
  ].join('|')
}

function anahtarCoz(anahtar) {
  let ham = anahtar
  if (typeof ham === 'function') {
    try {
      ham = ham()
    } catch {
      ham = null
    }
  }
  if (ham && typeof ham === 'object') return katalogBaglamAnahtari(ham)
  if (ham === null || ham === undefined || String(ham).trim() === '') {
    return VARSAYILAN_KATALOG_ANAHTARI
  }
  return String(ham).trim()
}

function localStorageAnahtari(anahtar) {
  return anahtar === VARSAYILAN_KATALOG_ANAHTARI ? ANAHTAR : `${ANAHTAR}:${anahtar}`
}

function yerelKayitOku(storageKey) {
  const veri = safeGet(storageKey, null)
  if (!veri || !Array.isArray(veri.urunler)) return null
  return veri
}

function yerelKayitSil(storageKey) {
  try {
    localStorage.removeItem(storageKey)
  } catch {
    /* yoksay */
  }
}

/**
 * @param {object} [secenekler]
 * @param {number} [secenekler.maksKayit]
 * @param {string|Function|object} [secenekler.anahtar] sirket/sube/fiyat baglami
 * @param {object} [secenekler.depo] test icin ozel depo adaptoru
 */
export function usePosKatalogCache({
  maksKayit = MAKS_ONBELLEK,
  anahtar = VARSAYILAN_KATALOG_ANAHTARI,
  depo: ozelDepo = null
} = {}) {
  let depo = ozelDepo
  let mod = ozelDepo ? 'idb' : 'bellek'
  let hazirSozu = null

  async function legacyMigrateEt(idb) {
    const eski = yerelKayitOku(ANAHTAR)
    if (!eski) return
    const liste = eski.urunler.slice(0, maksKayit)
    const kayit = {
      anahtar: VARSAYILAN_KATALOG_ANAHTARI,
      tarih: Number(eski.tarih) || Date.now(),
      urunler: liste
    }
    try {
      const mevcut = await idb.al(VARSAYILAN_KATALOG_ANAHTARI)
      if (!mevcut || (Number(kayit.tarih) || 0) >= (Number(mevcut.tarih) || 0)) {
        await idb.koy(kayit)
      }
      try {
        localStorage.removeItem(ANAHTAR)
      } catch {
        /* eski anahtar kalabilir; IDB kaydi onceliklidir */
      }
    } catch {
      // IDB yazimi basarisiz: eski localStorage kaydi korunur.
    }
  }

  async function hazirla() {
    if (hazirSozu) return hazirSozu
    hazirSozu = (async () => {
      if (!depo && indexedDbVarMi()) {
        try {
          const idb = indexedDbDeposu(POS_KATALOG_MAGAZA, { keyPath: 'anahtar' })
          await idb.liste()
          depo = idb
          mod = 'idb'
          await legacyMigrateEt(idb)
        } catch {
          depo = null
          mod = 'local'
        }
      }
      if (!depo) mod = 'local'
    })().catch((hata) => {
      hazirSozu = null
      throw hata
    })
    return hazirSozu
  }

  /** Son basarili katalog anlik goruntusunu kaydeder. */
  async function kaydet(urunler) {
    const key = anahtarCoz(anahtar)
    const liste = Array.isArray(urunler) ? urunler.slice(0, maksKayit) : []
    const kayit = { anahtar: key, tarih: Date.now(), urunler: liste }
    await hazirla()
    if (mod === 'idb') {
      try {
        await depo.koy(kayit)
        if (key === VARSAYILAN_KATALOG_ANAHTARI) {
          try {
            localStorage.removeItem(ANAHTAR)
          } catch {
            /* yoksay */
          }
        }
        return
      } catch {
        // IDB yazilamadi: asagida localStorage yedegine dus.
      }
    }
    safeSet(localStorageAnahtari(key), { tarih: kayit.tarih, urunler: liste })
  }

  /** Onbellekteki urunleri dondurur (yoksa/bozuksa bos dizi). */
  async function yukle() {
    const key = anahtarCoz(anahtar)
    await hazirla()
    if (mod === 'idb') {
      try {
        const kayit = await depo.al(key)
        if (kayit && Array.isArray(kayit.urunler)) return kayit.urunler
      } catch {
        /* IDB okunamadi: asagida localStorage yedegine bak */
      }
      if (key === VARSAYILAN_KATALOG_ANAHTARI) {
        const eski = yerelKayitOku(ANAHTAR)
        if (eski) return eski.urunler
      }
    }
    const lokal = yerelKayitOku(localStorageAnahtari(key))
    return lokal ? lokal.urunler : []
  }

  async function temizle() {
    const key = anahtarCoz(anahtar)
    await hazirla()
    if (mod === 'idb') {
      try {
        await depo.sil(key)
      } catch {
        /* yoksay */
      }
    }
    yerelKayitSil(localStorageAnahtari(key))
  }

  return { kaydet, yukle, temizle, hazirla }
}
