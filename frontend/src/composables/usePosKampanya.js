import { ref, computed, watch } from 'vue'
import { posKampanyaAPI } from '../api/index.js'
import {
  hesaplaPayloadUret,
  yerelManuelIndirim,
  yerelOnayGerekli,
  cevrimdisiEngelNedeni,
  faturaKampanyaAlanlari,
  kodNormalle,
  sayi
} from '../utils/posKampanya.js'

/**
 * POS KAMPANYA / KUPON / HEDIYE CEKI / YONETICI ONAYI — tek sorumluluk.
 *
 * Nerede kullanilir: `HizliSatis.vue` sepeti degistikce, kupon/hediye ceki
 * girildikce ve manuel indirim degistikce `POST /api/pos-kampanyalar/hesapla`
 * ile onizleme alir; `usePosOdeme`'ye onizleme tutarlarini verir; odeme/
 * tamamlama oncesi yonetici onayi gerekip gerekmedigini soyler.
 *
 * KRITIK GUVENLIK / VERI BUTUNLUGU KURALLARI:
 *   - Yonetici onayi token'i YALNIZ BELLEKTE tutulur; localStorage/sessionStorage,
 *     offline kuyruk veya loglara asla yazilmaz. Sifre yalnizca API cagrisinin
 *     gövdesinde kullanilir ve burada saklanmaz.
 *   - Token sepet/kupon/hediye/manuel indirim imzasi degisince, sure dolunca
 *     veya satis bitince/iptal edilince temizlenir.
 *   - Onizleme alinamazsa (ag yok / hata) kampanya ve hediye ceki tutarlari
 *     sifira duser; view tarafinda kupon/hediye/onay varsa satis engellenir.
 *   - `onizleme` son BASARILI yanittir (gorunum bu degeri kullanir); "taze"
 *     kabul edilmesi icin guncel girdi imzasiyla eslesmesi gerekir
 *     (`onizlemeGecerli`). Gönderilecek fatura alanlari da yalniz taze
 *     onizlemeden uretilir.
 */

export const ONIZLEME_GECIKME_MS = 250

/**
 * @param {object} p
 * @param {Function} p.t vue-i18n `t`
 * @param {import('vue').Ref<Array>} p.sepet Sepet satirlari (`usePosSepet`)
 * @param {import('vue').Ref<number>} p.toplam Sepet ara toplami
 * @param {import('vue').Ref<string>} p.indirimTipi 'tutar' | 'yuzde'
 * @param {import('vue').Ref<number>} p.indirimDegeri Manuel indirim girdisi
 * @param {number} [p.gecikmeMs] Onizleme debounce suresi (testler icin)
 */
export function usePosKampanya({
  t,
  sepet,
  toplam,
  indirimTipi,
  indirimDegeri,
  gecikmeMs = ONIZLEME_GECIKME_MS
}) {
  const kuponKodu = ref('')
  const hediyeCekiKodu = ref('')

  /** Sunucudan gelen yonetici onay esikleri; bilinmiyorsa null (korumaci davran). */
  const ayarlar = ref(null)

  /** Son basarili onizleme yaniti (PosKampanyaHesaplamaDTO). */
  const onizleme = ref(null)
  const onizlemeImzasiRef = ref(null)
  const onizlemeDurumu = ref('bos') // bos | yukleniyor | hazir | hata | cevrimdisi
  const sonOnizlemeHatasi = ref('')

  // Yonetici onayi token'i: YALNIZ BELLEKTE.
  const onayToken = ref(null)
  const onayTokenImza = ref(null)
  const onaySuresiDoldu = ref(true)

  let onizlemeZamanlayici = null
  let onizlemeSeq = 0
  let onayZamanlayici = null

  const araToplam = computed(() => Math.max(0, sayi(toplam?.value)))
  const manuelIndirim = computed(() =>
    yerelManuelIndirim({
      toplam: araToplam.value,
      indirimTipi: indirimTipi?.value,
      indirimDegeri: indirimDegeri?.value
    })
  )

  const guncelPayload = computed(() =>
    hesaplaPayloadUret({
      sepet: sepet?.value || [],
      kuponKodu: kuponKodu.value,
      hediyeCekiKodu: hediyeCekiKodu.value,
      manuelIndirim: manuelIndirim.value
    })
  )
  const guncelImza = computed(() => JSON.stringify(guncelPayload.value))
  const sepetVarMi = () => (sepet?.value?.length || 0) > 0

  /** Guncel girdiyle eslesen basarili onizleme var mi? */
  const onizlemeGecerli = computed(
    () =>
      onizleme.value !== null &&
      onizlemeImzasiRef.value !== null &&
      onizlemeImzasiRef.value === guncelImza.value
  )

  // Gorunumde kullanilan degerler: son basarili onizleme (yoksa 0 / local mod).
  const kampanyaIndirimi = computed(() => sayi(onizleme.value?.kampanyaIndirimi))
  const hediyeCekiTutari = computed(() => sayi(onizleme.value?.hediyeCekiTutari))
  const kampanyalar = computed(() =>
    Array.isArray(onizleme.value?.kampanyalar) ? onizleme.value.kampanyalar : []
  )
  const kuponSonuc = computed(() => onizleme.value?.kupon || null)
  const hediyeCekiSonuc = computed(() => onizleme.value?.hediyeCeki || null)
  const satirIndirimleri = computed(() =>
    Array.isArray(onizleme.value?.satirIndirimleri) ? onizleme.value.satirIndirimleri : []
  )
  const yoneticiOnayiGerekli = computed(() => Boolean(onizleme.value?.yoneticiOnayiGerekli))

  /**
   * `usePosOdeme`'ye tek nesne olarak verilen onizleme tutarlari.
   * `taze`: yanit guncel girdi imzasiyla eslesiyor mu? Kampanya/hediye ceki
   * tutarlari son basarili onizlemeden gosterilir; manuel indirim ve genel
   * toplam yalnizca TAZE onizlemede sunucudan alinir (aksi halde yerel hesap
   * aninda degisir; kasiyer manuel indirim yazarken toplam takilmaz).
   */
  const odemeOnizlemesi = computed(() =>
    onizleme.value
      ? {
          kampanyaIndirimi: sayi(onizleme.value.kampanyaIndirimi),
          hediyeCekiTutari: sayi(onizleme.value.hediyeCekiTutari),
          manuelIndirim: sayi(onizleme.value.manuelIndirim),
          genelToplam: sayi(onizleme.value.genelToplam),
          taze: onizlemeGecerli.value
        }
      : null
  )

  /** Onay penceresinde gosterilecek esik/indirim bilgileri. */
  const esikTutar = computed(() => {
    const p = onizleme.value
    if (p && p.yoneticiOnayEsigiTutar != null) return sayi(p.yoneticiOnayEsigiTutar)
    if (ayarlar.value) return sayi(ayarlar.value.yoneticiOnayEsigiTutar)
    return null
  })
  const esikYuzde = computed(() => {
    const p = onizleme.value
    if (p && p.yoneticiOnayEsigiYuzde != null) return sayi(p.yoneticiOnayEsigiYuzde)
    if (ayarlar.value) return sayi(ayarlar.value.yoneticiOnayEsigiYuzde)
    return null
  })
  const gosterilenManuelIndirim = computed(() =>
    onizleme.value ? sayi(onizleme.value.manuelIndirim) : manuelIndirim.value
  )
  const manuelIndirimOrani = computed(() => {
    if (onizleme.value && onizleme.value.manuelIndirimOrani != null) {
      return sayi(onizleme.value.manuelIndirimOrani)
    }
    if (araToplam.value <= 0) return 0
    return Math.round(((gosterilenManuelIndirim.value * 100) / araToplam.value) * 100) / 100
  })

  const onayTokenGecerli = computed(
    () =>
      Boolean(onayToken.value) &&
      !onaySuresiDoldu.value &&
      onayTokenImza.value !== null &&
      onayTokenImza.value === guncelImza.value
  )

  function onayTokenTemizle() {
    if (onayZamanlayici) {
      clearTimeout(onayZamanlayici)
      onayZamanlayici = null
    }
    onayToken.value = null
    onayTokenImza.value = null
    onaySuresiDoldu.value = true
  }

  function onizlemeDurumTemizle() {
    if (onizlemeZamanlayici) {
      clearTimeout(onizlemeZamanlayici)
      onizlemeZamanlayici = null
    }
    onizlemeSeq += 1
    onizleme.value = null
    onizlemeImzasiRef.value = null
    onizlemeDurumu.value = 'bos'
    sonOnizlemeHatasi.value = ''
  }

  async function onizlemeIstek(payload, imza) {
    const seq = ++onizlemeSeq
    onizlemeDurumu.value = 'yukleniyor'
    sonOnizlemeHatasi.value = ''
    try {
      const r = await posKampanyaAPI.hesapla(payload)
      if (seq !== onizlemeSeq) return { ok: false, eski: true }
      const veri = r?.data
      if (!veri) throw new Error('bos-yanit')
      onizleme.value = veri
      onizlemeImzasiRef.value = imza
      onizlemeDurumu.value = 'hazir'
      // Onay artik gerekmiyorsa onceki token gonderilmesin / kalkmasin.
      if (!veri.yoneticiOnayiGerekli) onayTokenTemizle()
      return { ok: true, data: veri }
    } catch (e) {
      if (seq !== onizlemeSeq) return { ok: false, eski: true }
      // Onizleme alinamadi: kampanya/hediye uygulanmaz (sifir gorunur, gonderilmez).
      onizleme.value = null
      onizlemeImzasiRef.value = null
      const agYok = !e?.response
      onizlemeDurumu.value = agYok ? 'cevrimdisi' : 'hata'
      sonOnizlemeHatasi.value = t('hizliSatis.onizlemeHatasi')
      return { ok: false, agYok: Boolean(agYok) }
    }
  }

  /**
   * Guncel girdi icin onizlemeyi garanti eder; odeme/tamamlama oncesi
   * await edilir. Taze sonuc varsa yeniden istek atmaz.
   * @returns {Promise<{ok: boolean, data?: object, bos?: boolean}>}
   */
  async function onizlemeTazele() {
    if (onizlemeZamanlayici) {
      clearTimeout(onizlemeZamanlayici)
      onizlemeZamanlayici = null
    }
    if (!sepetVarMi()) {
      onizlemeDurumTemizle()
      return { ok: true, bos: true }
    }
    if (onizlemeGecerli.value) return { ok: true, data: onizleme.value }
    const payload = guncelPayload.value
    const imza = JSON.stringify(payload)
    let sonuc = await onizlemeIstek(payload, imza)
    // Bu sirada baska bir onizleme istegi bizimkini gecersiz kildiysa bir kez daha dene.
    if (sonuc?.eski) {
      const yeniPayload = guncelPayload.value
      const yeniImza = JSON.stringify(yeniPayload)
      if (!sepetVarMi()) return { ok: true, bos: true }
      if (yeniImza) sonuc = await onizlemeIstek(yeniPayload, yeniImza)
    }
    return sonuc
  }

  // Girdi (sepet / kodlar / manuel indirim) degisimi: token iptal + debounce'lu onizleme.
  watch(guncelImza, () => {
    if (onayToken.value) onayTokenTemizle()
    if (onizlemeZamanlayici) {
      clearTimeout(onizlemeZamanlayici)
      onizlemeZamanlayici = null
    }
    if (!sepetVarMi()) {
      onizlemeDurumTemizle()
      return
    }
    onizlemeDurumu.value = 'yukleniyor'
    onizlemeZamanlayici = setTimeout(() => {
      onizlemeZamanlayici = null
      if (!sepetVarMi()) {
        onizlemeDurumTemizle()
        return
      }
      const payload = guncelPayload.value
      const imza = JSON.stringify(payload)
      void onizlemeIstek(payload, imza)
    }, gecikmeMs)
  }, { immediate: true })

  async function ayarlariYukle() {
    try {
      const r = await posKampanyaAPI.ayarlarGet()
      const d = r?.data
      if (d && (d.yoneticiOnayEsigiTutar != null || d.yoneticiOnayEsigiYuzde != null)) {
        ayarlar.value = {
          yoneticiOnayEsigiTutar: sayi(d.yoneticiOnayEsigiTutar),
          yoneticiOnayEsigiYuzde: sayi(d.yoneticiOnayEsigiYuzde)
        }
      }
    } catch {
      /* Ayarlar bilinmiyor: cevrimdisi kurallar korumaci davranir. */
    }
  }

  function kuponUygula() {
    kuponKodu.value = kodNormalle(kuponKodu.value)
    return onizlemeTazele()
  }

  function kuponTemizle() {
    kuponKodu.value = ''
    return onizlemeTazele()
  }

  function hediyeCekiUygula() {
    hediyeCekiKodu.value = kodNormalle(hediyeCekiKodu.value)
    return onizlemeTazele()
  }

  function hediyeCekiTemizle() {
    hediyeCekiKodu.value = ''
    return onizlemeTazele()
  }

  /**
   * Yonetici onayi gerekiyor mu? Onizleme tazeyse sunucu karari esastir;
   * degilse (cevrimdisi/hata) ayarlarla yerel degerlendirme yapilir; esikler
   * bilinmiyorsa ve manuel indirim varsa korumaci olarak "gerekli" denir.
   * @returns {{gerekli: boolean, bilinmiyor: boolean}}
   */
  function yoneticiOnayiDurumu() {
    if (!sepetVarMi()) return { gerekli: false, bilinmiyor: false }
    if (onizlemeGecerli.value) {
      return { gerekli: Boolean(onizleme.value?.yoneticiOnayiGerekli), bilinmiyor: false }
    }
    if (manuelIndirim.value <= 0) return { gerekli: false, bilinmiyor: false }
    const yerel = yerelOnayGerekli({
      manuelIndirim: manuelIndirim.value,
      araToplam: araToplam.value,
      ayarlar: ayarlar.value
    })
    if (yerel === null) return { gerekli: true, bilinmiyor: true }
    return { gerekli: yerel, bilinmiyor: false }
  }

  /** Fatura payload'ina eklenecek kampanya alanlari (bkz. utils/posKampanya.js). */
  function faturaAlanlari() {
    return faturaKampanyaAlanlari({
      onizleme: onizleme.value,
      onizlemeGecerli: onizlemeGecerli.value,
      onayToken: onayToken.value,
      onayTokenGecerli: onayTokenGecerli.value,
      kuponKodu: kuponKodu.value,
      hediyeCekiKodu: hediyeCekiKodu.value
    })
  }

  /**
   * Cevrimdisi kuyruk engeli: satis kuyruga yazilamayacaksa i18n anahtari,
   * yazilabilirse null.
   */
  function cevrimdisiEngel(ek = {}) {
    const durum = yoneticiOnayiDurumu()
    return cevrimdisiEngelNedeni({
      kuponKodu: kuponKodu.value,
      hediyeCekiKodu: hediyeCekiKodu.value,
      // Esikler bilinmiyorsa neden "indirim onayi" olarak raporlansin;
      // bilinen onay gereksinimi yonetici onayi nedeniyle engellenir.
      onayGerekli: durum.gerekli && !durum.bilinmiyor,
      manuelIndirim: manuelIndirim.value,
      araToplam: araToplam.value,
      ayarlar: ayarlar.value,
      ...ek
    })
  }

  /**
   * Yonetici onayi token'i alir. Sifre yalnizca istek gövdesine gider;
   * token haric hicbir sey saklanmaz.
   * @returns {Promise<{ok: boolean, hata?: string, kullaniciAd?: string}>}
   */
  async function onayTokenAl({ kullaniciAdi, sifre } = {}) {
    const kullanici = String(kullaniciAdi ?? '').trim()
    const parola = String(sifre ?? '')
    if (!kullanici || !parola) {
      return { ok: false, hata: t('hizliSatis.kullaniciAdiSifreZorunlu') }
    }
    const istekImzasi = guncelImza.value
    try {
      const r = await posKampanyaAPI.yoneticiOnay({ kullaniciAdi: kullanici, sifre: parola })
      const veri = r?.data || {}
      if (!veri.onayToken) return { ok: false, hata: t('hizliSatis.yoneticiOnayAlinamadi') }
      // Islem sirasinda sepet/indirim degismisse token bu isleme ait degildir.
      if (istekImzasi !== guncelImza.value) {
        onayTokenTemizle()
        return { ok: false, hata: t('hizliSatis.yoneticiOnayTekrarGerekli') }
      }
      if (onayZamanlayici) clearTimeout(onayZamanlayici)
      onayToken.value = veri.onayToken
      onayTokenImza.value = istekImzasi
      onaySuresiDoldu.value = false
      const saniye = sayi(veri.gecerlilikSaniye)
      onayZamanlayici = setTimeout(
        () => {
          onayZamanlayici = null
          onayTokenTemizle()
        },
        saniye > 0 ? saniye * 1000 : 0
      )
      return { ok: true, kullaniciAd: veri.kullaniciAd || '' }
    } catch (e) {
      const durum = e?.response?.status
      if (!e?.response) {
        return { ok: false, hata: t('hizliSatis.yoneticiOnayCevrimdisi') }
      }
      if (durum === 400 || durum === 401 || durum === 403) {
        return { ok: false, hata: t('hizliSatis.yoneticiOnayHatali') }
      }
      return { ok: false, hata: t('hizliSatis.yoneticiOnayAlinamadi') }
    }
  }

  /** Satis sonrasi / sepet temizlemede tum kampanya durumunu sifirlar. */
  function sifirla() {
    onizlemeDurumTemizle()
    kuponKodu.value = ''
    hediyeCekiKodu.value = ''
    onayTokenTemizle()
  }

  /** Bilesen kapanirken zamanlayicilari birakir (disariya sizmasin). */
  function durdur() {
    if (onizlemeZamanlayici) {
      clearTimeout(onizlemeZamanlayici)
      onizlemeZamanlayici = null
    }
    if (onayZamanlayici) {
      clearTimeout(onayZamanlayici)
      onayZamanlayici = null
    }
    onizlemeSeq += 1
  }

  return {
    // girdi
    kuponKodu,
    hediyeCekiKodu,
    // ayar
    ayarlar,
    ayarlariYukle,
    // onizleme durumu
    onizleme,
    onizlemeDurumu,
    onizlemeGecerli,
    sonOnizlemeHatasi,
    onizlemeTazele,
    // gorunum / toplamlar
    kampanyaIndirimi,
    hediyeCekiTutari,
    kampanyalar,
    kuponSonuc,
    hediyeCekiSonuc,
    satirIndirimleri,
    yoneticiOnayiGerekli,
    odemeOnizlemesi,
    manuelIndirim,
    gosterilenManuelIndirim,
    manuelIndirimOrani,
    esikTutar,
    esikYuzde,
    // eylemler
    kuponUygula,
    kuponTemizle,
    hediyeCekiUygula,
    hediyeCekiTemizle,
    // onay
    onayToken,
    onayTokenGecerli,
    onayTokenAl,
    onayTokenTemizle,
    yoneticiOnayiDurumu,
    // fatura / cevrimdisi
    faturaAlanlari,
    cevrimdisiEngel,
    // temizlik
    sifirla,
    durdur
  }
}
