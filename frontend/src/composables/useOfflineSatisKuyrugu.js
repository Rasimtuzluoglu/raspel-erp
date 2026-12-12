import { ref } from 'vue'
import { idempotencyAnahtari } from '../api/idempotency.js'

const KUYRUK_KEY = 'raspel_offline_satis_kuyrugu'

/** Kuyruk yaziminin basarisiz oldugunu cagirana kesin olarak bildiren isaret. */
export const KUYRUK_YAZMA_HATASI = 'KUYRUK_YAZMA_HATASI'

function kuyruguOku() {
  try {
    return JSON.parse(localStorage.getItem(KUYRUK_KEY) || '[]')
  } catch {
    return []
  }
}

/**
 * Kuyrugu yazar. Depolama yazilamazsa (kota dolu, gizli/sandbox mod, kurumsal
 * politika) SESSIZCE yutMAZ: firlatir. Once `localStorage.setItem` try/catch
 * disindaydi; hata `catch` blogunun ICINDEN kaciyor, ne sunucuya ne kuyruga
 * yazilan satis kayboluyordu (Y6).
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
  bekleyen.value = kuyruk.length
}

/** Tum bilesenler ayni sayaci gorur (App.vue banner'i ile POS ekrani senkron kalsin). */
const bekleyen = ref(kuyruguOku().length)

export function useOfflineSatisKuyrugu() {
  /** Kuyrugu localStorage'dan yeniden okur (baska sekme/oturum degisikligi sonrasi). */
  function yenile() {
    bekleyen.value = kuyruguOku().length
  }

  /**
   * Satisi kuyruga ekler.
   *
   * `anahtar` (idempotency anahtari) ARTIK DISARIDAN verilebilir ve verilmesi
   * beklenir: anahtar satis BASLARKEN uretilir, ilk POST'ta da ayni anahtar
   * gonderilir. Boylece sunucu kaydi olusturup yanit kaybolursa kuyruk AYNI
   * anahtarla gider ve mukerrer fatura/stok cikisi olusmaz (Y5). Verilmezse
   * geriye uyumluluk icin burada uretilir.
   *
   * `meta` (opsiyonel): fatura olustuktan sonra acilacak teslimat bilgileri
   * (driverId, teslimatAdresi, notlar, durum).
   *
   * Yazma basarisiz olursa firlatir (`kod === KUYRUK_YAZMA_HATASI`); cagiran
   * taraf sepeti koruyup kullaniciya bloklayici hata gostermelidir.
   * @returns {{id: string, anahtar: string, satis: object, meta: object|null, olusturma: number}}
   */
  function ekle(satis, meta = null, anahtar = null) {
    const kayit = {
      id: idempotencyAnahtari(),
      anahtar: anahtar || idempotencyAnahtari(),
      satis,
      meta,
      olusturma: Date.now()
    }
    const kuyruk = kuyruguOku()
    kuyruk.push(kayit)
    kuyruguYaz(kuyruk)
    return kayit
  }

  function hepsi() {
    return kuyruguOku()
  }

  function kaldir(id) {
    const kuyruk = kuyruguOku().filter((k) => k.id !== id)
    kuyruguYaz(kuyruk)
    bekleyen.value = kuyruk.length
  }

  /**
   * Kuyrugu sirayla gonderir. `gonder(satis, anahtar)` imzasi beklenir; anahtar
   * sabittir. Ag tekrar koparsa dongu durur; gonderilen kayitlar kuyruktan cikar.
   * `teslimatKaydet(meta, yanit)` verilirse, fatura olustuktan sonra teslimat
   * kaydi acilir; teslimat hatasi satisi kuyrukta birakmaz (mukerrer onlenir).
   */
  async function senkronizeEt(gonder, teslimatKaydet) {
    const kuyruk = kuyruguOku()
    if (kuyruk.length === 0) return 0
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
        kaldir(k.id)
        gonderilen++
      } catch {
        break // ağ tekrar koparsa dur
      }
    }
    return gonderilen
  }

  return { bekleyen, ekle, hepsi, kaldir, senkronizeEt, yenile }
}
