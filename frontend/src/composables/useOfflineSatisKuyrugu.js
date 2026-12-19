import { ref } from 'vue'
import { idempotencyAnahtari } from '../api/idempotency.js'
import { indexedDbDeposu, indexedDbVarMi, POS_KUYRUK_MAGAZA } from './posDeposu.js'

export const KUYRUK_KEY = 'raspel_offline_satis_kuyrugu'
export const KUYRUK_SINYAL_KEY = 'raspel_pos_kuyruk_sinyali'
const SENKRON_KANAL = 'raspel-pos-kuyruk'
const KILIT_KEY = 'raspel_pos_senkron_kilit'
const KILIT_OMUR_MS = 45_000

/** Kuyruk yaziminin basarisiz oldugunu cagirana kesin olarak bildiren isaret. */
export const KUYRUK_YAZMA_HATASI = 'KUYRUK_YAZMA_HATASI'

/** Tum bilesenler ayni sayaci gorur (App.vue banner'i ile POS ekrani senkron kalsin). */
const bekleyen = ref(0)
let senkronCalisiyor = false

function hataUret(neden) {
  const hata = new Error('offline-queue-write-failed')
  hata.kod = KUYRUK_YAZMA_HATASI
  hata.neden = neden
  return hata
}

/**
 * Geriye uyumlu localStorage yazimi: kota/gizli mod hatasini yutmaz.
 * Yalnizca IndexedDB kullanilamadigi durumda yedek depo olarak cagrilir.
 */
function kuyruguYaz(kuyruk) {
  try {
    localStorage.setItem(KUYRUK_KEY, JSON.stringify(kuyruk))
  } catch (neden) {
    const hata = new Error('offline-queue-write-failed')
    hata.kod = KUYRUK_YAZMA_HATASI
    hata.neden = neden
    throw hata
  }
}

function kuyruguLocalOku() {
  try {
    const ham = localStorage.getItem(KUYRUK_KEY)
    const veri = ham ? JSON.parse(ham) : []
    return Array.isArray(veri) ? veri : []
  } catch {
    return []
  }
}

function kimlikDegerle(deger) {
  if (deger === null || deger === undefined || deger === '') return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : deger
}

function baglamCoz(baglam) {
  let ham = null
  try {
    ham = typeof baglam === 'function' ? baglam() : baglam
  } catch {
    ham = null
  }
  return {
    sirketId: kimlikDegerle(ham?.sirketId),
    subeId: kimlikDegerle(ham?.subeId),
    kullaniciId: kimlikDegerle(ham?.kullaniciId)
  }
}

/** Yeni sema alanlari eksik olan (eski surumden kalan) kaydi normalize eder. */
function kayitNormalle(kayit, ctx = {}) {
  if (!kayit || typeof kayit !== 'object' || !kayit.id) return null
  const sirketId = kayit.sirketId ?? ctx.sirketId ?? null
  const subeId = kayit.subeId ?? ctx.subeId ?? null
  const kullaniciId = kayit.kullaniciId ?? ctx.kullaniciId ?? null
  return {
    ...kayit,
    id: String(kayit.id),
    anahtar: kayit.anahtar || idempotencyAnahtari(),
    satis: kayit.satis ?? null,
    meta: kayit.meta ?? null,
    olusturma: Number.isFinite(Number(kayit.olusturma)) ? Number(kayit.olusturma) : Date.now(),
    sirketId: kimlikDegerle(sirketId),
    subeId: kimlikDegerle(subeId),
    kullaniciId: kimlikDegerle(kullaniciId),
    denemeSayisi: Number(kayit.denemeSayisi) || 0,
    sonHata: kayit.sonHata ?? null
  }
}

/**
 * Kayit aktif oturum baglamiyla uyumlu mu?
 * Yeni kayitlar sirket/sube etiketlidir; eski (etiketsiz) kayitlar geriye
 * uyumluluk icin engellenmez. Farkli sirket veya farkli sube kaydi gonderilmez.
 */
function kayitUyumluMu(kayit, ctx) {
  if (!kayit) return false
  const sirket = kayit.sirketId ?? null
  const sube = kayit.subeId ?? null
  if (ctx.sirketId != null && sirket != null && sirket !== ctx.sirketId) return false
  // Yeni (sube etiketli) kayit yalniz ayni sube baglaminda gonderilir; "Tum Subeler"
  // modunda (ctx.subeId null) bekleyen sube kaydi gonderilmez, o subede kalir.
  if (sube != null && (ctx.subeId == null || sube !== ctx.subeId)) return false
  return true
}

function sinyalYayinla() {
  try {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(KUYRUK_SINYAL_KEY, `${Date.now()}:${Math.random().toString(36).slice(2, 8)}`)
    }
  } catch {
    /* depolama kapali: ayni sekme icin ortak ref yine guncel */
  }
  try {
    if (typeof BroadcastChannel !== 'undefined') {
      const kanal = new BroadcastChannel(SENKRON_KANAL)
      kanal.postMessage({ tur: 'kuyruk-degisti', kart: Date.now() })
      kanal.close()
    }
  } catch {
    /* yoksay */
  }
}

function yerelKuyrukDeposu() {
  return {
    async liste() {
      return kuyruguLocalOku()
    },
    async koy(kayit) {
      const kuyruk = kuyruguLocalOku()
      const index = kuyruk.findIndex((k) => String(k?.id) === String(kayit.id))
      if (index >= 0) kuyruk[index] = kayit
      else kuyruk.push(kayit)
      kuyruguYaz(kuyruk)
    },
    async sil(id) {
      const kuyruk = kuyruguLocalOku().filter((k) => String(k?.id) !== String(id))
      kuyruguYaz(kuyruk)
    },
    async temizle() {
      try {
        localStorage.removeItem(KUYRUK_KEY)
      } catch (neden) {
        throw hataUret(neden)
      }
    }
  }
}

/** Tab/sekme kilitliyorsa null doner; alinirsa serbest birakma fonksiyonu doner. */
async function kilitAl() {
  if (typeof navigator !== 'undefined' && navigator.locks?.request) {
    return null
  }
  try {
    const simdi = Date.now()
    const ham = localStorage.getItem(KILIT_KEY)
    if (ham) {
      const zaman = Number(String(ham).split(':')[0])
      if (Number.isFinite(zaman) && simdi - zaman < KILIT_OMUR_MS) {
        return false
      }
    }
    const deger = `${simdi}:${Math.random().toString(36).slice(2)}`
    localStorage.setItem(KILIT_KEY, deger)
    return () => {
      try {
        if (localStorage.getItem(KILIT_KEY) === deger) localStorage.removeItem(KILIT_KEY)
      } catch {
        /* yoksay */
      }
    }
  } catch {
    // localStorage yazilamiyorsa ayni sekme icin bellekteki kilidi kullan.
    return () => {}
  }
}

/**
 * @param {object} [secenekler]
 * @param {object} [secenekler.depo] Test/ozel enjeksiyon icin depo adaptoru.
 * @param {Function|object} [secenekler.baglam] Aktif sirket/sube/kullanici baglami.
 */
export function useOfflineSatisKuyrugu({ depo: ozelDepo = null, baglam = null } = {}) {
  let depo = ozelDepo
  let mod = 'bellek'
  let hazirSozu = null
  let legacyKorunuyor = false

  async function legacyMigrateEt(idb, ctx) {
    const eski = kuyruguLocalOku()
    if (!eski.length) return
    const donusen = eski.map((k) => kayitNormalle(k, ctx)).filter(Boolean)
    if (!donusen.length) return
    try {
      for (const kayit of donusen) {
        await idb.koy(kayit)
      }
      const mevcut = await idb.liste()
      const idSet = new Set(mevcut.map((k) => String(k.id)))
      if (donusen.every((k) => idSet.has(String(k.id)))) {
        try {
          localStorage.removeItem(KUYRUK_KEY)
        } catch {
          /* eski anahtar kalabilir; kayitlar IDB'de */
        }
        legacyKorunuyor = false
      } else {
        legacyKorunuyor = true
      }
    } catch {
      // IDB yazimi basarisiz (kota vb.): eski localStorage kayitlarini kaybetme.
      legacyKorunuyor = true
    }
  }

  async function hazirla() {
    if (hazirSozu) return hazirSozu
    hazirSozu = (async () => {
      const ctx = baglamCoz(baglam)
      if (!depo && indexedDbVarMi()) {
        try {
          const idb = indexedDbDeposu(POS_KUYRUK_MAGAZA)
          await idb.liste()
          depo = idb
          mod = 'idb'
          await legacyMigrateEt(idb, ctx)
        } catch {
          depo = null
          mod = 'local'
          legacyKorunuyor = false
        }
      }
      if (!depo) {
        depo = yerelKuyrukDeposu()
        mod = 'local'
        legacyKorunuyor = false
      } else if (mod === 'bellek') {
        mod = 'idb'
      }
    })().catch((hata) => {
      hazirSozu = null
      throw hata
    })
    return hazirSozu
  }

  async function hamListe(ctx) {
    await hazirla()
    let liste = []
    try {
      liste = (await depo.liste()) || []
    } catch {
      liste = []
    }
    if (mod === 'idb' && legacyKorunuyor) {
      const idSet = new Set(liste.map((k) => String(k?.id)))
      const eski = kuyruguLocalOku()
        .map((k) => kayitNormalle(k, ctx))
        .filter((k) => k && !idSet.has(String(k.id)))
      liste = [...liste, ...eski]
    }
    return liste.map((k) => kayitNormalle(k, ctx)).filter(Boolean)
  }

  async function sayacGuncelle(ctx) {
    const liste = await hamListe(ctx)
    bekleyen.value = liste.filter((k) => kayitUyumluMu(k, ctx)).length
    return bekleyen.value
  }

  /** Kuyrugu kalici depodan yeniden okur ve bekleyen sayacini gunceller. */
  async function yenile() {
    try {
      await hazirla()
      return await sayacGuncelle(baglamCoz(baglam))
    } catch {
      return bekleyen.value
    }
  }

  /**
   * Satisi kuyruga ekler. Basarisiz yazimda `KUYRUK_YAZMA_HATASI` firlatir;
   * cagiran taraf sepeti koruyup bloklayici hata gostermelidir.
   */
  async function ekle(satis, meta = null, anahtar = null) {
    await hazirla()
    const ctx = baglamCoz(baglam)
    const kayit = {
      id: idempotencyAnahtari(),
      anahtar: anahtar || idempotencyAnahtari(),
      satis,
      meta,
      olusturma: Date.now(),
      sirketId: ctx.sirketId,
      subeId: ctx.subeId,
      kullaniciId: ctx.kullaniciId,
      denemeSayisi: 0,
      sonHata: null
    }
    try {
      await depo.koy(kayit)
    } catch (neden) {
      if (neden?.kod === KUYRUK_YAZMA_HATASI) throw neden
      throw hataUret(neden)
    }
    await sayacGuncelle(ctx)
    sinyalYayinla()
    return kayit
  }

  async function hepsi() {
    return hamListe(baglamCoz(baglam))
  }

  async function kaldir(id) {
    await hazirla()
    const ctx = baglamCoz(baglam)
    try {
      await depo.sil(id)
    } catch (neden) {
      if (neden?.kod === KUYRUK_YAZMA_HATASI) throw neden
      throw hataUret(neden)
    }
    if (mod === 'idb' && legacyKorunuyor) {
      const kuyruk = kuyruguLocalOku().filter((k) => String(k?.id) !== String(id))
      if (kuyruk.length !== kuyruguLocalOku().length) {
        try {
          kuyruguYaz(kuyruk)
        } catch {
          /* eski yedekte kalabilir; idempotency anahtari korunur */
        }
      }
    }
    await sayacGuncelle(ctx)
    sinyalYayinla()
  }

  async function senkronizeEt(gonder, teslimatKaydet) {
    if (senkronCalisiyor) return 0
    await hazirla()

    const calistir = async () => {
      if (senkronCalisiyor) return 0
      senkronCalisiyor = true
      try {
        const ctx = baglamCoz(baglam)
        const tumu = await hamListe(ctx)
        const kuyruk = tumu
          .filter((k) => kayitUyumluMu(k, ctx))
          .sort((a, b) => (a.olusturma || 0) - (b.olusturma || 0))
        if (kuyruk.length === 0) {
          bekleyen.value = 0
          return 0
        }
        let gonderilen = 0
        for (const k of kuyruk) {
          try {
            const yanit = await gonder(k.satis, k.anahtar)
            if (k.meta && typeof teslimatKaydet === 'function') {
              try {
                await teslimatKaydet(k.meta, yanit)
              } catch {
                /* teslimat kaydi basarisiz olsa da satis tamamlandi */
              }
            }
            await depo.sil(k.id)
            if (mod === 'idb' && legacyKorunuyor) {
              const eski = kuyruguLocalOku().filter((x) => String(x?.id) !== String(k.id))
              try {
                kuyruguYaz(eski)
              } catch {
                /* yoksay */
              }
            }
            gonderilen++
          } catch {
            break // ag tekrar koparsa dur
          }
        }
        await sayacGuncelle(ctx)
        if (gonderilen > 0) sinyalYayinla()
        return gonderilen
      } finally {
        senkronCalisiyor = false
      }
    }

    if (typeof navigator !== 'undefined' && navigator.locks?.request) {
      let atlandi = false
      let sonuc = 0
      try {
        await navigator.locks.request('raspel-pos-senkron', { ifAvailable: true }, async (lock) => {
          if (!lock) {
            atlandi = true
            return
          }
          sonuc = await calistir()
        })
      } catch {
        return 0
      }
      return atlandi ? 0 : sonuc
    }

    const birak = await kilitAl()
    if (birak === false) return 0
    try {
      return await calistir()
    } finally {
      if (typeof birak === 'function') birak()
    }
  }

  return { bekleyen, ekle, hepsi, kaldir, senkronizeEt, yenile, hazirla }
}
