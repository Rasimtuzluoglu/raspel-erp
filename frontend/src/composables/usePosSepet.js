import { ref, computed } from 'vue'
import { miktarDogrula, adimla, adimBirimIcin, ADET_SORUN } from '../utils/posAdet.js'
import { sepetSatiriBul as posSatiriBul, kullanilanFiyatTipleri, sonrakiFiyatTipi, sepetteToplamAdet } from '../utils/posSepet.js'

/**
 * POS SEPET CEKIRDEGI — satir durumu, islemler, geri alma ve toplamlar.
 *
 * NEDEN AYRI: Bu mantik `HizliSatis.vue` icinde 400+ satirdi ve view'in geri
 * kalaniyla ic ice girmisti; sepet davranisini anlamak icin 2900 satirlik
 * dosyada gezinmek gerekiyordu. Burada sepet TEK bir sorumluluk: satirlari
 * tutmak ve uzerinde islem yapmak.
 *
 * ADET KURALLARI: dogrulama/stok tavani `utils/posAdet.js` icinde saf
 * fonksiyonlardir; buradaki `miktarDegistir` TEK giris noktasidir (buton,
 * girdi ve klavye ayni yoldan gecer).
 *
 * GERI ALMA: 8 sn'lik iki pencere vardir — "satir" (sil/ cogalt) ve "sepet"
 * (tumunu temizle). `geriAlYap` once SATIR penceresini dener; yeni islem
 * daha kisa omurlu oldugu icin oncelik bilinclidir.
 *
 * @typedef {object} PosSepetBagimliliklari
 * @property {Function} t vue-i18n ceviri
 * @property {{uyari: Function}} bildir toast kanali
 * @property {import('vue').Ref} seciliMusteri cari (fiyat gecmisi icin)
 * @property {Function} urunFiyatlariniYukleTek stok fiyat listesi getirir
 * @property {Function} cariUrunFiyatGecmisi cari urun fiyat gecmisi API'si
 */

const GERI_AL_PENCERE_MS = 8000

// Sepet satirlarinin kalici/benzersiz kimligi. Satir anahtari olarak fiyat
// tipi kullanmak, fiyat tipi degisince satiri yeniden yaratiyordu (odak ve
// durum kaybi); ayni urunun iki manuel satiri ise duplicate key uretiyordu.
let satirUidSayaci = 0

const yeniSatirUid = () => {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    try {
      return crypto.randomUUID()
    } catch {
      /* guvenli baglam yoksa sayac yedegine dus */
    }
  }
  satirUidSayaci += 1
  return `pos-satir-${Date.now().toString(36)}-${satirUidSayaci}`
}

const uidDoluMu = (uid) => uid !== null && uid !== undefined && uid !== ''

const benzersizSatirUid = (kullanilan) => {
  let uid = yeniSatirUid()
  while (kullanilan.has(uid)) uid = yeniSatirUid()
  kullanilan.add(uid)
  return uid
}

/**
 * Dis kaynaktan gelen (kayitli sepet / park / eski oturum) satirlara
 * eksik veya cakisan `uid` alanini tamamlar. Mevcut benzersiz uid'ler korunur.
 * @param {Array} liste
 * @returns {Array} ayni liste (yerinde tamamlanmis)
 */
export const uidTamamla = (liste) => {
  if (!Array.isArray(liste)) return []
  const kullanilan = new Set()
  for (const satir of liste) {
    if (!satir || typeof satir !== 'object') continue
    if (uidDoluMu(satir.uid) && !kullanilan.has(satir.uid)) {
      kullanilan.add(satir.uid)
    } else {
      satir.uid = benzersizSatirUid(kullanilan)
    }
  }
  return liste
}

/**
 * Kullanici girdisinden birim fiyat sayisi uretir.
 *
 * Turkce kasa aliskanligi virgul ondalik kullanir ("12,50"); bazi tarayici/
 * yapistirmalar nokta gonderir. Binlik ayirici iceren degerler (1.234,56)
 * de kabul edilir. Bos, metin, negatif veya birden fazla ondalik -> null.
 */
const fiyatSayisalDeger = (deger) => {
  if (typeof deger === 'number') return Number.isFinite(deger) ? deger : null
  if (deger === null || deger === undefined || typeof deger !== 'string') return null
  let metin = deger.trim().replace(/\s+/g, '')
  if (!metin) return null
  const sonVirgul = metin.lastIndexOf(',')
  const sonNokta = metin.lastIndexOf('.')
  if (sonVirgul >= 0 && sonNokta >= 0) {
    const ondalikVirgul = sonVirgul > sonNokta
    const binlik = ondalikVirgul ? '.' : ','
    metin = metin.split(binlik).join('')
    if (ondalikVirgul) metin = metin.replace(',', '.')
  } else if (sonVirgul >= 0) {
    const parcalar = metin.split(',')
    if (parcalar.length === 2) {
      metin = `${parcalar[0]}.${parcalar[1]}`
    } else if (parcalar.slice(1).every((p) => p.length === 3)) {
      metin = parcalar.join('')
    } else {
      return null
    }
  } else if (sonNokta >= 0 && metin.split('.').length > 2) {
    const parcalar = metin.split('.')
    if (parcalar.slice(1).every((p) => p.length === 3)) {
      metin = parcalar.join('')
    } else {
      return null
    }
  }
  // Yalnizca rakam ve tek ondalik ayirici; negatif/isaret reddedilir.
  if (!/^\d+(?:\.\d+)?$/.test(metin)) return null
  const sayi = Number(metin)
  return Number.isFinite(sayi) ? sayi : null
}

export function usePosSepet({ t, bildir, seciliMusteri, urunFiyatlariniYukleTek, cariUrunFiyatGecmisi }) {
  // --- state ---
  const sepet = ref([])
  const aktifSatir = ref(-1)
  const vurguluId = ref(null)
  const geriAlSatir = ref(null)
  const geriAlSepet = ref(null)
  const suruklenenIdx = ref(null)
  /** Su an uzerine birakilacak satir (yazim: `suruklenen`). */
  const suruklenenUzerinde = ref(null)
  let geriAlSatirZamanlayici = null
  let geriAlZamanlayici = null

  // --- toplamlar ---
  const toplam = computed(() => sepet.value.reduce((t2, i) => t2 + i.miktar * i.fiyat, 0))

  const toplamFt3 = computed(() =>
    sepet.value.reduce((t2, i) => {
      const hacim = i.birimHacim || 1
      return t2 + i.miktar * hacim
    }, 0)
  )

  const toplamAgirlik = computed(() =>
    sepet.value.reduce((t2, i) => t2 + (Number(i.agirlik) || 0) * (Number(i.miktar) || 0), 0)
  )

  const agirlikVarMi = computed(() => toplamAgirlik.value > 0)

  // --- yardimcilar ---
  const satiriVurgula = (id) => {
    vurguluId.value = id
    setTimeout(() => {
      if (vurguluId.value === id) vurguluId.value = null
    }, 700)
  }

  // Depo seciliyse depo bazli, secilmediyse depo-disi (null) TASLAK aranir.
  const sepetteAdet = (id) => sepetteToplamAdet(sepet.value, id)
  const sepetSatiriBul = (id, fiyatTipi) => posSatiriBul(sepet.value, id, fiyatTipi)
  const urunFiyatTipleri = (id) => kullanilanFiyatTipleri(sepet.value, id)

  /** Aktif satiri hizalar; tum satir eylemleri buradan gecer. */
  const satirAktifYap =
    (fn) =>
    (idx, ...kalan) => {
      aktifSatir.value = idx
      return fn(idx, ...kalan)
    }

  /** Stoktan fazla adet istendiginde kullaniciyi bilgilendirir. */
  const stokAsimiUyar = (urun, dogrulama) => {
    bildir.uyari(
      t('hizliSatis.adetStokAsimi', {
        ad: urun.ad,
        n: dogrulama.enFazla,
        birim: urun.birim || t('hizliSatis.adetBirimi')
      })
    )
  }

  /** Manuel fiyat secenegini satirin fiyat listesinde tutar/gunceller. */
  const manuelFiyatSecenegiEkle = (item) => {
    if (!item) return
    const ad = t('hizliSatis.fiyatManuel')
    if (!Array.isArray(item.fiyatlar)) item.fiyatlar = []
    const mevcut = item.fiyatlar.find((f) => f.ad === ad)
    if (mevcut) mevcut.fiyat = item.fiyat
    else item.fiyatlar.push({ ad, fiyat: item.fiyat })
  }

  // --- sepete ekleme ---

  // Sepet satiri benzersizligi: (stokId + fiyatTipi). Ayni urunun farkli fiyat
  // tipleri AYRI satirdir; karttan ekleme daima varsayilan (ilk) fiyat tipiyle
  // yapilir ve o satira birikir. Terazi satirlarinda anahtar birim fiyati da
  // icerir (ayni PLU farkli gomulu fiyatla ayri satir olur).
  //
  // `secenekler` (opsiyonel, terazi barkodu icin):
  //   - `terazi: true` / `tip` / `plu`: satir kilitli terazi satiri
  //   - `sabitMiktar`: miktar dogrulama/adim yuvarlamasini atlar (gomulu kg)
  //   - `birimFiyat`: gomulu birim fiyat (kilitli); fiyat listesi zenginlestirmesi atlanir
  //   - `birim`: satir birimi (AGIRLIK icin sabit 'kg')
  //   - `fiyatTipi`: satir fiyat tipi etiketi
  const sepeteEkle = async (u, adet = 1, secenekler = null) => {
    // Eski/elle yazilmis satirlarda uid eksikse tamamla (her yol tutarli kalsin).
    uidTamamla(sepet.value)
    const terazi = Boolean(secenekler?.terazi)
    const birim = secenekler?.birim || u.birim || 'adet'
    // Sepete giren her satir depodaki MIKTARI biriktirir. Backend
    // `FaturaService` satista `Stok.miktar` ile karsilastirip yetersizse
    // reddeder; ayni sayiyi tutmak hatayi kasada gormeyi saglar.
    const stokMiktari = Number(u.miktar) || 0
    const sabitMiktar = secenekler?.sabitMiktar != null ? Number(secenekler.sabitMiktar) : null
    const gomuluFiyat = secenekler?.birimFiyat != null ? Number(secenekler.birimFiyat) : null
    const teraziFiyatTipi = secenekler?.fiyatTipi || t('hizliSatis.fiyatTerazi')
    const anahtarFiyat = terazi && gomuluFiyat != null ? gomuluFiyat : undefined

    if (!terazi && stokMiktari <= 0) {
      // Barkod ile okutmada once `stokYokMu` kontrolu yoktu; stoksuz urun
      // sepete girebiliyordu ve hata ancak satis aninda cikiyordu.
      bildir.uyari(t('hizliSatis.stokYokUyari', { ad: u.ad }))
      return
    }
    if (terazi && (stokMiktari <= 0 || (sabitMiktar != null && sabitMiktar > stokMiktari))) {
      // Onayli karar: terazi satirinda istemci yalniz uyarir; engelleme satis
      // anindaki backend dogrulamasindadir.
      bildir.uyari(t('hizliSatis.teraziStokAsimi', { ad: u.ad }))
    }

    const hedefFiyatTipi = terazi
      ? teraziFiyatTipi
      : u.fiyatlar?.[0]?.ad || t('hizliSatis.fiyatPerakende')
    const varOlan =
      anahtarFiyat !== undefined
        ? posSatiriBul(sepet.value, u.id, hedefFiyatTipi, anahtarFiyat)
        : sepetSatiriBul(u.id, hedefFiyatTipi)
    if (varOlan) {
      if (terazi) {
        const eklenecek = sabitMiktar != null ? sabitMiktar : Number(adet) || 1
        varOlan.stokMiktari = stokMiktari
        varOlan.miktar = Number((varOlan.miktar + eklenecek).toFixed(4))
        satiriVurgula(u.id)
        return
      }
      // Tavan TOPLAM uzerinden kontrol edilir (sepette 2, stok 3 -> 5 istenirse 3).
      varOlan.stokMiktari = stokMiktari
      const dogrulama = miktarDogrula({
        istenen: varOlan.miktar + (Number(adet) || 1),
        stokMiktari,
        birim
      })
      if (dogrulama.asim) stokAsimiUyar(u, dogrulama)
      varOlan.miktar = dogrulama.miktar
      satiriVurgula(u.id)
      return
    }

    let miktar
    if (terazi) {
      // Terazi: miktar gomulu (AGIRLIK kg) veya adet (FIYAT) olarak kesindir;
      // miktarDogrula adim yuvarlamasi (0.5) ve stok tavani UYGULANMAZ.
      if (sabitMiktar != null) miktar = sabitMiktar > 0 ? sabitMiktar : (Number(adet) || 1)
      else miktar = Number(adet) > 0 ? Number(adet) : 1
    } else {
      const ilkDogrulama = miktarDogrula({ istenen: adet, stokMiktari, birim })
      if (ilkDogrulama.asim) stokAsimiUyar(u, ilkDogrulama)
      miktar = ilkDogrulama.miktar
    }
    const stdFiyat = Number(u.satisFiyati || u.fiyat || 0)
    const cokluFiyatVar = !!(u.fiyatlar && u.fiyatlar.length > 0)
    const temelFiyatlar = terazi
      ? [{ ad: teraziFiyatTipi, fiyat: gomuluFiyat ?? stdFiyat }]
      : cokluFiyatVar
        ? u.fiyatlar.map((f) => ({ ad: f.ad, fiyat: f.fiyat }))
        : [
            { ad: t('hizliSatis.fiyatPerakende'), fiyat: stdFiyat },
            { ad: t('hizliSatis.fiyatToptan'), fiyat: Math.round(stdFiyat * 0.9 * 100) / 100 },
            { ad: t('hizliSatis.fiyatOzel'), fiyat: Math.round(stdFiyat * 0.8 * 100) / 100 }
          ]

    // IYIMSER EKLEME: satir aninda sepete girer (gecikme/cift tiklama sorunu
    // yok); fiyat listesi ve cari gecmisi arka planda zenginlestirilir.
    const mevcutUidler = new Set(
      sepet.value.map((s) => s.uid).filter(uidDoluMu)
    )
    const yeniItem = {
      uid: benzersizSatirUid(mevcutUidler),
      id: u.id,
      ad: u.ad,
      stokKodu: u.stokKodu,
      barkod: u.barkod,
      miktar,
      fiyat: temelFiyatlar[0]?.fiyat ?? stdFiyat,
      fiyatlar: temelFiyatlar,
      fiyatTipi: temelFiyatlar[0]?.ad ?? t('hizliSatis.fiyatPerakende'),
      // Kullanici birim fiyati elle yazdiysa arka plandaki fiyat listesi / cari
      // gecmisi zenginlestirmesi bu degeri EZMEZ.
      fiyatManuel: false,
      birim,
      stokMiktari,
      // Stogun KDV orani sepete tasinir; tanimli degilse 0 kalir.
      kdvOrani: u.kdvOrani != null ? Number(u.kdvOrani) : 0,
      birimHacim: u.birimHacim || 1,
      agirlik: Number(u.agirlik) || 0,
      sonAldigiFiyat: null,
      sonAldigiTarih: null,
      sonAldigiBilgisiYukleniyor: false
    }
    if (terazi) {
      yeniItem.terazi = {
        tip: secenekler?.tip || u.teraziTipi || '',
        plu: secenekler?.plu || u.pluKodu || '',
        // FIYAT: miktar serbest, fiyat kilitli. AGIRLIK: ikisi de kilitli.
        fiyatKilitli: true,
        miktarKilitli: secenekler?.tip !== 'FIYAT'
      }
    }
    sepet.value.push(yeniItem)
    // Eklenen satirin reaktif referansi: fiyat tipi sonradan degisse bile
    // (or. manuel fiyat) zenginlestirme DOGRU satiri bulur.
    const eklenenSatir = sepet.value[sepet.value.length - 1]
    satiriVurgula(u.id)

    // Terazi satirinda gomulu fiyat ve miktar kesindir; fiyat listesi / cari
    // gecmisi zenginlestirmesi bu satiri ezmemelidir.
    if (terazi) return

    try {
      let fiyatlar = temelFiyatlar
      if (!cokluFiyatVar) {
        const tckilen = await urunFiyatlariniYukleTek(u)
        if (tckilen && tckilen.length > 0) fiyatlar = tckilen
      }
      // Kullanici bu arada satiri sildiyse dokunma. Yalniz-id aramasi, ayni
      // urun FARKLI fiyat tipleriyle iki satir halindeyken YANLIS satiri
      // zenginlestirirdi; eklenen satir (id + fiyatTipi) ile bulunur. Fiyat
      // tipi manuel olarak degistiyse referans eslesmesi satiri korur.
      const guncel = sepet.value.includes(eklenenSatir)
        ? eklenenSatir
        : sepetSatiriBul(u.id, hedefFiyatTipi)
      if (!guncel) return
      guncel.fiyatlar = fiyatlar
      if (guncel.fiyatManuel) {
        // Manuel fiyat korunur; secenek listede kalir.
        manuelFiyatSecenegiEkle(guncel)
      } else if (!fiyatlar.some((f) => f.ad === guncel.fiyatTipi)) {
        guncel.fiyat = fiyatlar[0]?.fiyat ?? stdFiyat
        guncel.fiyatTipi = fiyatlar[0]?.ad ?? t('hizliSatis.fiyatPerakende')
      }
      // Secili musteri varsa urunu en son hangi fiyata aldigini sor.
      if (seciliMusteri?.value?.id) {
        guncel.sonAldigiBilgisiYukleniyor = true
        try {
          const r = await cariUrunFiyatGecmisi(seciliMusteri.value.id, u.id)
          const data = r.data
          if (data && data.sonFiyat != null) {
            // Gecmis bilgisi her durumda doldurulur; fiyat yalniz manuel
            // degilse cari son alis fiyatina cekilir.
            guncel.sonAldigiFiyat = data.sonFiyat
            const enSon = (data.gecmis || [])[0]
            guncel.sonAldigiTarih = enSon?.tarih || null
            if (!guncel.fiyatlar.some((f) => f.ad === t('hizliSatis.fiyatSonAldigi'))) {
              guncel.fiyatlar.unshift({ ad: t('hizliSatis.fiyatSonAldigi'), fiyat: data.sonFiyat })
            }
            if (!guncel.fiyatManuel) {
              guncel.fiyat = data.sonFiyat
              guncel.fiyatTipi = guncel.fiyatlar[0]?.ad ?? t('hizliSatis.fiyatPerakende')
            } else {
              manuelFiyatSecenegiEkle(guncel)
            }
          }
        } catch {
          /* cari fiyat gecmisi alinamadi */
        } finally {
          guncel.sonAldigiBilgisiYukleniyor = false
        }
      }
    } catch {
      /* zenginlestirme opsiyonel; temel fiyatla devam */
    }
  }

  const fiyatTipiDegisti = (item) => {
    if (item?.terazi?.fiyatKilitli) return
    const manuelAd = t('hizliSatis.fiyatManuel')
    const secili = item.fiyatlar?.find((f) => f.ad === item.fiyatTipi)
    if (secili) item.fiyat = secili.fiyat
    // Bilincli preset secimi manuel isareti kaldirir; manuel secenegi
    // secilirse isaret yeniden acilir.
    item.fiyatManuel = item.fiyatTipi === manuelAd
    if (item.fiyatManuel) manuelFiyatSecenegiEkle(item)
  }

  /**
   * Birim fiyati elle degistirir (TEK GIRIS NOKTASI).
   *
   * Gecersiz/negatif/bos girdi REDDEDILIR ve mevcut fiyat korunur. Gecerli
   * girdi 2 ondaliga yuvarlanir, satir `fiyatManuel` isaretlenir ve fiyat
   * tipleri listesinde "Manuel Fiyat" secenegi guncellenir. Boylece arka
   * planda donen fiyat listesi / cari gecmisi zenginlestirmesi bu degeri
   * ezemez.
   */
  const fiyatDegistir = (idx, deger) => {
    const satir = sepet.value[idx]
    if (!satir) return { uygulandi: false, fiyat: 0, sorun: null }
    if (satir.terazi?.fiyatKilitli) {
      bildir.uyari(t('hizliSatis.teraziKilidi'))
      return { uygulandi: false, fiyat: satir.fiyat, sorun: 'kilitli' }
    }
    const ham = fiyatSayisalDeger(deger)
    if (ham === null || ham < 0) {
      return { uygulandi: false, fiyat: satir.fiyat, sorun: 'gecersiz' }
    }
    const fiyat = Math.round(ham * 100) / 100
    satir.fiyat = fiyat
    satir.fiyatManuel = true
    satir.fiyatTipi = t('hizliSatis.fiyatManuel')
    manuelFiyatSecenegiEkle(satir)
    return { uygulandi: true, fiyat, sorun: null }
  }

  // Musteri secilince sepetteki tum urunlere cari bazli fiyati uygular.
  // Manuel fiyatli satirlar atlanir: kullanicinin yazdigi deger korunur.
  const sepeteCariFiyatUygula = async () => {
    const cariId = seciliMusteri?.value?.id
    if (!cariId || !sepet.value.length) return
    await Promise.all(
      sepet.value.map(async (item) => {
        if (item.terazi?.fiyatKilitli || item.fiyatManuel) return
        try {
          const r = await cariUrunFiyatGecmisi(cariId, item.id)
          const data = r.data
          if (data && data.sonFiyat != null) {
            item.sonAldigiFiyat = data.sonFiyat
            const enSon = (data.gecmis || [])[0]
            item.sonAldigiTarih = enSon?.tarih || null
            // Yanit beklenirken kullanici fiyati elle yazdiysa ezme.
            if (item.fiyatManuel) return
            item.fiyat = data.sonFiyat
            if (!item.fiyatlar.some((f) => f.ad === t('hizliSatis.fiyatSonAldigi'))) {
              item.fiyatlar.unshift({ ad: t('hizliSatis.fiyatSonAldigi'), fiyat: data.sonFiyat })
            }
            item.fiyatTipi = t('hizliSatis.fiyatSonAldigi')
          }
        } catch {
          /* cari fiyat gecmisi alinamadi */
        }
      })
    )
  }

  // --- adet (TEK GIRIS NOKTASI) ---

  /**
   * Buton, girdi ve klavye (Alt+ok) HEPSI buraya gelir; boylece stok tavani,
   * geri al penceresi ve satir vurgusu her yolda ayni calisir.
   *
   * @param {number} idx Sepet indeksi
   * @param {number|string} istenen Yeni miktar (girdiden metin olabilir)
   * @param {'tam'|'adim'} [mod] `adim`: yalnizca bir adim artir/azalt
   */
  const miktarDegistir = (idx, istenen, mod = 'tam') => {
    const satir = sepet.value[idx]
    if (!satir) return { uygulandi: false, miktar: 0, sorun: null }

    // Terazi AGIRLIK satirinda miktar tartidaki gomulu kg degeridir; kilitli.
    if (satir.terazi?.miktarKilitli) {
      bildir.uyari(t('hizliSatis.teraziKilidi'))
      return { uygulandi: false, miktar: satir.miktar, sorun: null }
    }

    const birim = satir.birim || 'adet'
    const stokMiktari = satir.stokMiktari ?? null

    const sonuc =
      mod === 'adim'
        ? adimla({ mevcut: satir.miktar, yon: istenen > 0 ? 1 : -1, birim, stokMiktari })
        : miktarDogrula({ istenen, stokMiktari, birim })

    if (!sonuc.degisti) return { uygulandi: false, miktar: satir.miktar, sorun: sonuc.sorun }

    // Ayni degeri tekrar gondermek (Enter sonrasi change/blur) gercek bir
    // degisiklik degildir; geri al kaydini ezmemeli ve satiri vurgulamamali.
    if (Number(satir.miktar) === Number(sonuc.miktar)) {
      if (sonuc.asim) {
        bildir.uyari(t('hizliSatis.adetStokAsimiSepet', { n: sonuc.enFazla, birim }))
      } else if (sonuc.sorun === ADET_SORUN.GECERSIZ) {
        bildir.uyari(t('hizliSatis.adetGecersiz'))
      } else if (sonuc.sorun === ADET_SORUN.ADIM_UYUSMUYOR) {
        bildir.uyari(t('hizliSatis.adetAdimUyusmadi', { adim: adimBirimIcin(birim), sonuc: sonuc.miktar }))
      }
      return { uygulandi: false, miktar: satir.miktar, sorun: sonuc.sorun }
    }

    // Adet degisikligi de geri alinabilir; ancak satir silinmedi: kayit
    // 'miktar' modunda tutulur, geri alma ayni satiri eski haline dondurur.
    geriAlSatirKaydet(idx, 'miktar')
    satir.miktar = sonuc.miktar
    satiriVurgula(satir.id)

    if (sonuc.asim) {
      bildir.uyari(t('hizliSatis.adetStokAsimiSepet', { n: sonuc.enFazla, birim }))
    } else if (sonuc.sorun === ADET_SORUN.GECERSIZ) {
      bildir.uyari(t('hizliSatis.adetGecersiz'))
    } else if (sonuc.sorun === ADET_SORUN.ADIM_UYUSMUYOR) {
      bildir.uyari(t('hizliSatis.adetAdimUyusmadi', { adim: adimBirimIcin(birim), sonuc: sonuc.miktar }))
    }

    return { uygulandi: true, miktar: sonuc.miktar, sorun: sonuc.sorun }
  }

  const miktarAzalt = (idx) => {
    // Once miktar 1'de dusunce satir SILINIYORDU — kasada farkinda olmadan
    // veri kaybi. Artik yalniz en kucuk degere iner.
    return miktarDegistir(idx, -1, 'adim')
  }

  /** Satir eylem menusunden "adedi sifirla" (en kucuk adede indirir). */
  const adediSifirla = (idx) => {
    const satir = sepet.value[idx]
    if (!satir) return undefined
    const adim = adimBirimIcin(satir.birim)
    return miktarDegistir(idx, satir.miktar <= adim ? satir.miktar : adim)
  }

  // --- silme / cogaltma ---

  // Satir silme: aktifSatir bir INDEKS; splice sonrasi geride kalir ve
  // Delete/Enter/Alt+ok kisayollari yanlis satira yonlenirdi.
  const sepetSil = (idx) => {
    if (idx < 0 || idx >= sepet.value.length) return
    geriAlSatirKaydet(idx)
    sepet.value.splice(idx, 1)
    if (sepet.value.length === 0) aktifSatir.value = -1
    else if (aktifSatir.value > idx) aktifSatir.value -= 1
    else if (aktifSatir.value === idx) aktifSatir.value = Math.min(idx, sepet.value.length - 1)
  }

  // "Cogalt" ayni fiyat tipini tekrarlamaz. Amaci ayni urunu FARKLI bir fiyat
  // tipiyle ayri satirda satmaktir. Once korukorune kopyaliyordu: ayni urun +
  // ayni fiyat tipi iki satir olusuyor, karttan ekleme yalnizca ilkini
  // buldugu icin "ekledim ama artmadi" durumu doguyordu.
  const satiriCogalt = (idx) => {
    const kaynak = sepet.value[idx]
    if (!kaynak) return false
    if (kaynak.terazi) {
      // Terazi satirinin fiyati/miktari gomuludur; alternatif fiyat tipi yoktur.
      bildir.uyari(t('hizliSatis.teraziCogaltilamaz', { ad: kaynak.ad }))
      return false
    }
    const alternatif = sonrakiFiyatTipi(
      (kaynak.fiyatlar || []).filter((f) => f.ad !== t('hizliSatis.fiyatManuel')),
      urunFiyatTipleri(kaynak.id)
    )
    if (!alternatif) {
      bildir.uyari(t('hizliSatis.cogaltFiyatTipiYok', { ad: kaynak.ad }))
      return false
    }
    // Kopya preset fiyat tipiyle acilir; manuel isaret tasinmaz. Kopya kendi
    // benzersiz uid'ini alir (kaynakla ayni anahtar duplicate key olurdu).
    const mevcutUidler = new Set(
      sepet.value.map((s) => s.uid).filter(uidDoluMu)
    )
    sepet.value.splice(idx + 1, 0, {
      ...kaynak,
      uid: benzersizSatirUid(mevcutUidler),
      fiyatTipi: alternatif.ad,
      fiyat: alternatif.fiyat,
      fiyatManuel: false
    })
    geriAlSatirCogaltKaydet(idx + 1)
    return true
  }

  const aktifSatiriCogalt = () => {
    const hedef = aktifSatir.value
    if (satiriCogalt(hedef)) aktifSatir.value = hedef + 1
  }

  // --- geri alma: satir ---

  const geriAlSatirKaydet = (idx, mod = 'sil') => {
    const kalem = sepet.value[idx]
    if (!kalem) return
    geriAlSatir.value = { mod, kalem: { ...kalem }, idx }
    geriAlSatirZamanlayiciTazele()
  }

  const geriAlSatirCogaltKaydet = (yeniIdx) => {
    if (yeniIdx < 0 || yeniIdx >= sepet.value.length) return
    geriAlSatir.value = { mod: 'cogalt', idx: yeniIdx }
    geriAlSatirZamanlayiciTazele()
  }

  const geriAlSatirZamanlayiciTazele = () => {
    clearTimeout(geriAlSatirZamanlayici)
    geriAlSatirZamanlayici = setTimeout(() => {
      geriAlSatir.value = null
    }, GERI_AL_PENCERE_MS)
  }

  const geriAlSatirYap = () => {
    const kayit = geriAlSatir.value
    if (!kayit) return
    const { kalem, idx, mod } = kayit
    uidTamamla([kalem])
    geriAlSatir.value = null
    clearTimeout(geriAlSatirZamanlayici)
    if (mod === 'cogalt') {
      // Kopyayi kaldir. Konum kaymasina uygun sekilde bulunmali: araya yeni
      // satir eklenmis olabilir.
      if (sepet.value.length === 0) {
        aktifSatir.value = -1
        return
      }
      const hedef = Math.min(Math.max(idx, 0), sepet.value.length - 1)
      sepet.value.splice(hedef, 1)
      aktifSatir.value = sepet.value.length === 0 ? -1 : Math.min(hedef, sepet.value.length - 1)
      return
    }
    if (mod === 'miktar') {
      // Adet degisikligi satiri silmedi; ayni satiri eski haline dondur.
      // Once eski konum + kimlik + fiyat eslesmesi aranir; satir tasinmis
      // olabilir diye sonra kimlik/fiyat ile bulunur. Bulunamazsa yeni satir
      // ACILMAZ (eski hata: geri alma satiri cogaltiyordu).
      const ayniSatir = (i) => i && i.id === kalem.id && i.fiyatTipi === kalem.fiyatTipi
      let hedef = -1
      if (ayniSatir(sepet.value[idx]) && sepet.value[idx].fiyat === kalem.fiyat) hedef = idx
      if (hedef < 0) hedef = sepet.value.findIndex((i) => ayniSatir(i) && i.fiyat === kalem.fiyat)
      if (hedef < 0) hedef = sepet.value.findIndex(ayniSatir)
      if (hedef >= 0) {
        sepet.value.splice(hedef, 1, kalem)
        aktifSatir.value = hedef
      }
      return
    }
    // 'sil': kaldirilan satiri eski konumuna geri koy.
    const hedef = Math.min(Math.max(idx, 0), sepet.value.length)
    sepet.value.splice(hedef, 0, kalem)
    aktifSatir.value = hedef
  }

  // --- geri alma: sepetin tamami ---

  const sepetiGeriAlinabilirTemizle = () => {
    if (sepet.value.length) {
      geriAlSepet.value = sepet.value.map((i) => ({ ...i }))
      clearTimeout(geriAlZamanlayici)
      geriAlZamanlayici = setTimeout(() => {
        geriAlSepet.value = null
      }, GERI_AL_PENCERE_MS)
    }
    sepet.value = []
    aktifSatir.value = -1
    geriAlSatir.value = null
    clearTimeout(geriAlSatirZamanlayici)
  }

  const sepetGeriAl = () => {
    if (!geriAlSepet.value) return
    sepet.value = uidTamamla(geriAlSepet.value.map((i) => ({ ...i })))
    geriAlSepet.value = null
    clearTimeout(geriAlZamanlayici)
  }

  /**
   * Geri al: once SATIR penceresi (daha yeni, daha kisa omurlu), sonra sepet.
   * @returns {boolean} Geri alinacak bir sey var miydi
   */
  const geriAlYap = () => {
    if (geriAlSatir.value) {
      geriAlSatirYap()
      return true
    }
    if (geriAlSepet.value) {
      sepetGeriAl()
      return true
    }
    return false
  }

  /** Sepeti geri alinamaz sekilde temizler (satis sonrasi). */
  const sepetiSifirla = () => {
    sepet.value = []
    geriAlSepet.value = null
    geriAlSatir.value = null
    clearTimeout(geriAlSatirZamanlayici)
    clearTimeout(geriAlZamanlayici)
    aktifSatir.value = -1
  }

  // --- surukle-birak siralama ---

  const suruklemeBasla = (idx) => {
    suruklenenIdx.value = idx
  }
  const suruklemeUzerine = (idx) => {
    suruklenenUzerinde.value = idx
  }
  const suruklemeBitir = () => {
    suruklenenIdx.value = null
    suruklenenUzerinde.value = null
  }
  const suruklemeBirak = (hedefIdx) => {
    const kaynak = suruklenenIdx.value
    suruklenenUzerinde.value = null
    if (kaynak === null || kaynak === hedefIdx) {
      suruklenenIdx.value = null
      return
    }
    const [tasinan] = sepet.value.splice(kaynak, 1)
    sepet.value.splice(hedefIdx, 0, tasinan)
    aktifSatir.value = hedefIdx
    suruklenenIdx.value = null
  }

  return {
    // durum
    sepet,
    aktifSatir,
    vurguluId,
    geriAlSatir,
    geriAlSepet,
    suruklenenIdx,
    suruklenenUzerinde,
    // toplamlar
    toplam,
    toplamFt3,
    toplamAgirlik,
    agirlikVarMi,
    // yardimcilar
    satiriVurgula,
    sepetteAdet,
    sepetSatiriBul,
    urunFiyatTipleri,
    satirAktifYap,
    stokAsimiUyar,
    uidTamamla,
    // islemler
    sepeteEkle,
    fiyatTipiDegisti,
    fiyatDegistir,
    sepeteCariFiyatUygula,
    miktarDegistir,
    miktarAzalt,
    adediSifirla,
    sepetSil,
    satiriCogalt,
    aktifSatiriCogalt,
    // geri alma
    geriAlSatirKaydet,
    geriAlSatirCogaltKaydet,
    geriAlSatirYap,
    sepetiGeriAlinabilirTemizle,
    sepetGeriAl,
    geriAlYap,
    sepetiSifirla,
    // siralama
    suruklemeBasla,
    suruklemeUzerine,
    suruklemeBirak,
    suruklemeBitir
  }
}
