/**
 * POS kalici depolama adaptorleri (IndexedDB birincil, localStorage yedek).
 *
 * IndexedDB: `raspel-pos` veritabani
 *   - `satis_kuyrugu` (keyPath: id)    -> cevrimdisi satis kuyrugu
 *   - `katalog`      (keyPath: anahtar) -> POS katalog onbellek kayitlari
 *
 * Testlerde `indexedDB` globali `fake-indexeddb` ile degistirilebilir; her
 * `indexedDbDeposu()` cagrisi kendi baglanti sozunu tuttugu icin testler
 * birbirinden izole kalir.
 */

export const POS_DB_ADI = 'raspel-pos'
export const POS_DB_SURUM = 2
export const POS_KUYRUK_MAGAZA = 'satis_kuyrugu'
export const POS_KATALOG_MAGAZA = 'katalog'
export const POS_PARK_MAGAZA = 'sepet_parklari'
export const POS_FAVORI_MAGAZA = 'favoriler'

/** Test ve SSR icin: verilen anahtarlarla bellek ici depo. */
export function bellekDeposu({ keyPath = 'id', baslangic = [] } = {}) {
  const kayitlar = new Map()
  for (const kayit of baslangic) kayitlar.set(kayit?.[keyPath], { ...kayit })
  return {
    async liste() {
      return Array.from(kayitlar.values()).map((k) => ({ ...k }))
    },
    async al(deger) {
      const kayit = kayitlar.get(deger)
      return kayit ? { ...kayit } : undefined
    },
    async koy(kayit) {
      kayitlar.set(kayit?.[keyPath], { ...kayit })
      return kayit?.[keyPath]
    },
    async sil(deger) {
      kayitlar.delete(deger)
    },
    async temizle() {
      kayitlar.clear()
    }
  }
}

function veritabaniAc({ dbAdi, surum }) {
  return new Promise((coz, reddet) => {
    if (typeof indexedDB === 'undefined') {
      reddet(new Error('IndexedDB kullanilamiyor'))
      return
    }
    let istek
    try {
      istek = indexedDB.open(dbAdi, surum)
    } catch (hata) {
      reddet(hata)
      return
    }
    istek.onupgradeneeded = () => {
      const db = istek.result
      if (!db.objectStoreNames.contains(POS_KUYRUK_MAGAZA)) {
        db.createObjectStore(POS_KUYRUK_MAGAZA, { keyPath: 'id' })
      }
      if (!db.objectStoreNames.contains(POS_KATALOG_MAGAZA)) {
        db.createObjectStore(POS_KATALOG_MAGAZA, { keyPath: 'anahtar' })
      }
      if (!db.objectStoreNames.contains(POS_PARK_MAGAZA)) {
        db.createObjectStore(POS_PARK_MAGAZA, { keyPath: 'id' })
      }
      if (!db.objectStoreNames.contains(POS_FAVORI_MAGAZA)) {
        db.createObjectStore(POS_FAVORI_MAGAZA, { keyPath: 'id' })
      }
    }
    istek.onsuccess = () => {
      const db = istek.result
      // Baska sekme surum yukseltmeye calisirsa baglantiyi birak.
      db.onversionchange = () => {
        try {
          db.close()
        } catch {
          /* yoksay */
        }
      }
      coz(db)
    }
    istek.onerror = () => reddet(istek.error || new Error('IndexedDB acilamadi'))
    istek.onblocked = () => reddet(new Error('IndexedDB bloklandi'))
  })
}

/**
 * Tek bir object store icin Promise tabanli adaptor.
 * Yazma/okuma hatalari yutulmaz; cagiran katman karar verir.
 */
export function indexedDbDeposu(magaza, { keyPath = 'id', dbAdi = POS_DB_ADI, surum = POS_DB_SURUM } = {}) {
  let dbSozu = null

  const dbAl = () => {
    if (!dbSozu) {
      dbSozu = veritabaniAc({ dbAdi, surum }).catch((hata) => {
        dbSozu = null
        throw hata
      })
    }
    return dbSozu
  }

  const calistir = async (mod, islem) => {
    const db = await dbAl()
    return new Promise((coz, reddet) => {
      let tx
      try {
        tx = db.transaction(magaza, mod)
      } catch (hata) {
        reddet(hata)
        return
      }
      const store = tx.objectStore(magaza)
      let sonuc
      let istekHatasi = null
      try {
        const istek = islem(store)
        if (istek) {
          istek.onsuccess = () => {
            sonuc = istek.result
          }
          istek.onerror = () => {
            istekHatasi = istek.error || new Error('IndexedDB istegi basarisiz')
          }
        }
      } catch (hata) {
        reddet(hata)
        return
      }
      tx.oncomplete = () => coz(sonuc)
      tx.onerror = () => reddet(istekHatasi || tx.error || new Error('IndexedDB islemi basarisiz'))
      tx.onabort = () => reddet(istekHatasi || tx.error || new Error('IndexedDB islemi iptal edildi'))
    })
  }

  return {
    async liste() {
      return (await calistir('readonly', (s) => s.getAll())) || []
    },
    async al(anahtar) {
      return calistir('readonly', (s) => s.get(anahtar))
    },
    async koy(kayit) {
      return calistir('readwrite', (s) => s.put(kayit))
    },
    async sil(anahtar) {
      return calistir('readwrite', (s) => s.delete(anahtar))
    },
    async temizle() {
      return calistir('readwrite', (s) => s.clear())
    },
    async kapat() {
      const sozu = dbSozu
      dbSozu = null
      if (!sozu) return
      try {
        const db = await sozu
        db.close()
      } catch {
        /* yoksay */
      }
    },
    _keyPath: keyPath
  }
}

/** IndexedDB kullanilabilir mi? */
export function indexedDbVarMi() {
  return typeof indexedDB !== 'undefined'
}
