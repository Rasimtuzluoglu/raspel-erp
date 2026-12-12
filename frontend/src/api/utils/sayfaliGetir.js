/**
 * Sayfalı uçlardan TÜM kayıtları çeker.
 *
 * Neden: backend sayfalama tavanı `spring.data.web.pageable.max-page-size=200`
 * (`application.properties`). Frontend birkaç yerde `size: 500` istiyordu;
 * sunucu bunu sessizce 200'e kırpıyor ve kırpılan yanıt üzerinden hesaplanan
 * KPI / yaşlandırma / tam liste ekranları eksik veri gösteriyordu. Bu yardımcı,
 * istenen boyutu tavana kırpar, `totalElements` tamamlanana kadar sayfaları
 * sırayla çeker ve üst sınır aşılırsa sessiz kalmaz (log).
 */

/** Backend'in kabul ettiği en büyük sayfa boyutu. */
export const SAYFA_TAVANI = 200

/** Varsayılan istek üst sınırı: 25 x 200 = 5.000 kayıt. */
const VARSAYILAN_MAKS_SAYFA = 25

/**
 * @param {(params: object) => Promise<any>} istek Sayfa döndüren API çağrısı
 *   (örn. `cekSenetAPI.filtreli`). Parametre olarak `page`/`size` alır.
 * @param {object} [secenekler]
 * @param {number} [secenekler.boyut] Sayfa boyutu; `SAYFA_TAVANI`na kırpılır.
 * @param {number} [secenekler.maksSayfa] İstek sayısı üst sınırı.
 * @param {object} [secenekler.parametreler] Her isteğe eklenecek filtreler.
 * @param {string} [secenekler.uyari] Kırpma logunda görünecek etiket.
 * @returns {Promise<any[]>} Birleştirilmiş kayıt listesi (sıra korunur).
 */
export async function sayfaliGetir(
  istek,
  { boyut = SAYFA_TAVANI, maksSayfa = VARSAYILAN_MAKS_SAYFA, parametreler = {}, uyari = '' } = {}
) {
  const sayfaBoyutu = Math.max(1, Math.min(Number(boyut) || SAYFA_TAVANI, SAYFA_TAVANI))
  const ilk = await istek({ ...parametreler, page: 0, size: sayfaBoyutu })

  // Bazı uçlar `Page` yerine doğrudan dizi döner; o durumda tek istek yeter.
  if (Array.isArray(ilk?.data)) return ilk.data

  const kayitlar = [...(ilk?.data?.content || [])]
  const toplam = Number(ilk?.data?.totalElements)
  const sonSayfa = Number.isFinite(toplam) && toplam > 0 ? Math.ceil(toplam / sayfaBoyutu) : 1
  const sinir = Math.min(sonSayfa, Math.max(1, maksSayfa))

  for (let sayfa = 1; sayfa < sinir; sayfa++) {
    const yanit = await istek({ ...parametreler, page: sayfa, size: sayfaBoyutu })
    const icerik = yanit?.data?.content || []
    kayitlar.push(...icerik)
    // Sunucu boş sayfa döndürdüyse (filtre değişti, kayıt silindi) dur.
    if (icerik.length === 0) break
  }

  if (Number.isFinite(toplam) && kayitlar.length < toplam) {
    console.warn(
      `[sayfaliGetir] ${uyari || 'liste'}: ${kayitlar.length}/${toplam} kayıt alındı ` +
        `(üst sınır ${sinir} sayfa x ${sayfaBoyutu}). Sonuç eksik olabilir.`
    )
  }

  return kayitlar
}
