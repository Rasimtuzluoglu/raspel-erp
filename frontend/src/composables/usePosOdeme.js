import { ref, computed, watch } from 'vue'
import { kasaAPI, bankaAPI, posAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'
import { tlHesapMi } from '../utils/paraBirimi.js'
import { useOdemeTenderlari } from './useOdemeTenderlari.js'

/**
 * POS ODEME / INDIRIM — odeme yontemi, taksit, kasa/banka/POS secimleri,
 * indirim ve bunlardan turetilen tutarlar.
 *
 * NEDEN AYRI: Bu blok `HizliSatis.vue` icinde ~600 satirdi ve odeme
 * panelinin her alani icin ayri ref + yukleyici + turetilmis deger
 * dagilmis durumdaydi. Burada tek sorumluluk: "satis nasil tahsil edilecek?".
 *
 * `genelToplam` sepet toplamina baglidir; bu yuzden `toplam` DISARIDAN verilir
 * (`usePosSepet`). Boylece sepet ile odeme arasindaki tek bag bu olur.
 *
 * @typedef {object} PosOdemeBagimliliklari
 * @property {Function} t vue-i18n ceviri
 * @property {import('vue').Ref<number>} toplam Sepet ara toplami (usePosSepet)
 */

/** Kasa icin sik kullanilan banknot/kagit degerleri (para ustu hizli giris). */
export const HIZLI_NAKIT = [50, 100, 200, 500]

const GECERLI_ODEME_YONTEMLERI = ['NAKIT', 'KART', 'HAVALE', 'TAKSIT', 'VERESIYE']

/** Ref/computed ya da ham deger kabul eder. */
const deger = (k) => (k && typeof k === 'object' && 'value' in k ? k.value : k)

export function usePosOdeme({ t, toplam, tercihler = {}, onizleme = null }) {
  // Musteri varligi ve puani tercihler uzerinden opsiyonel gelir (geriye uyumlu).
  const musteriVar = tercihler.musteriVar ?? null
  const sadakatPuan = tercihler.sadakatPuan ?? null
  // --- indirim ---
  const indirimTipi = ref('tutar')
  const indirimTipleri = ref([
    { label: '₺', value: 'tutar' },
    { label: '%', value: 'yuzde' }
  ])
  const indirimDegeri = ref(0)

  // Kampanya onizlemesi (usePosKampanya `odemeOnizlemesi` computed'i):
  // { kampanyaIndirimi, hediyeCekiTutari, manuelIndirim, genelToplam } | null
  // Verilmezse (veya null ise) eski davranis aynen korunur.
  const onizlemeDegeri = computed(() => onizleme?.value || null)
  const kampanyaTutari = computed(() =>
    Math.max(0, Number(onizlemeDegeri.value?.kampanyaIndirimi) || 0)
  )
  const hediyeCekiTutari = computed(() =>
    Math.max(0, Number(onizlemeDegeri.value?.hediyeCekiTutari) || 0)
  )

  const indirimTutari = computed(() => {
    // Onizleme TAZE ise sunucunun manuel indirimi esastir.
    if (onizlemeDegeri.value?.taze && onizlemeDegeri.value?.manuelIndirim != null) {
      return Math.max(0, Number(onizlemeDegeri.value.manuelIndirim) || 0)
    }
    if (indirimDegeri.value <= 0) return 0
    // Manuel indirim kampanyadan kalan tutarla sinirlanir.
    const kalan = Math.max(0, toplam.value - kampanyaTutari.value)
    if (indirimTipi.value === 'yuzde') {
      return kalan * (Math.min(indirimDegeri.value, 100) / 100)
    }
    return Math.min(indirimDegeri.value, kalan)
  })

  /** Kampanya + manuel indirim + hediye ceki sonrasi, puan ONCESI toplam. */
  const araGenelToplam = computed(() => {
    if (onizlemeDegeri.value?.taze && onizlemeDegeri.value?.genelToplam != null) {
      return Math.max(0, Number(onizlemeDegeri.value.genelToplam) || 0)
    }
    return Math.max(
      0,
      toplam.value - kampanyaTutari.value - indirimTutari.value - hediyeCekiTutari.value
    )
  })

  // --- sadakat puani (1 puan = 1 TL) ---
  const musteriVarMi = computed(() => Boolean(deger(musteriVar)))
  const musteriPuan = computed(() => Math.max(0, Math.floor(Number(deger(sadakatPuan)) || 0)))
  const sadakatKullanPuan = ref(0)
  /** Puan, odenecek tutari asmaz ve musteri puanindan fazla olamaz. */
  const maksimumPuan = computed(() =>
    Math.min(musteriPuan.value, Math.floor(araGenelToplam.value))
  )
  const puanIndirimi = computed(() => {
    const istek = Math.max(0, Math.floor(Number(sadakatKullanPuan.value) || 0))
    return Math.min(istek, maksimumPuan.value)
  })

  /** Puan indirimi sonrasi tahsil edilecek toplam. */
  const puanSonrasiToplam = computed(() =>
    Math.max(0, araGenelToplam.value - puanIndirimi.value)
  )
  /**
   * Değişim kredisi (tercihler.degisimKredisi): kalan kredi, puan sonrası
   * ödenecek tutarı aşmayacak şekilde otomatik mahsup edilir.
   */
  const degisimKredisiUygulanan = computed(() => {
    const kalan = Math.max(0, Number(deger(tercihler.degisimKredisi)) || 0)
    return Math.min(kalan, puanSonrasiToplam.value)
  })
  const genelToplam = computed(() =>
    Math.max(0, puanSonrasiToplam.value - degisimKredisiUygulanan.value)
  )

  // --- odeme durumu ---
  const odemeDurumu = ref('tam')
  const odemeTipleri = computed(() => [
    { label: t('hizliSatis.odemeTipTam'), value: 'tam' },
    { label: t('hizliSatis.odemeTipYarim'), value: 'yarim' },
    { label: t('hizliSatis.odemeTipYok'), value: 'yok' }
  ])
  const odenenTutar = ref(0)

  // --- odeme yontemi ---
  // Kalici tercih ref'leri (usePosTercih) verilirse dogrudan onlari kullanir;
  // verilmezse (ornegin birim testleri) yerel varsayilanlar korunur.
  const odemeYontemi = tercihler.odemeYontemi || ref('NAKIT')
  const odemeYontemleri = computed(() => {
    const liste = [
      { label: t('hizliSatis.nakit'), value: 'NAKIT', icon: 'pi pi-money-bill' },
      { label: t('hizliSatis.kart'), value: 'KART', icon: 'pi pi-credit-card' },
      { label: t('hizliSatis.havale'), value: 'HAVALE', icon: 'pi pi-building-columns' },
      { label: t('hizliSatis.taksit'), value: 'TAKSIT', icon: 'pi pi-calendar' }
    ]
    // Veresiye yalniz musteri seciliyken sunulur; anlik (perakende) satista yok.
    if (musteriVarMi.value) {
      liste.push({ label: t('hizliSatis.veresiye'), value: 'VERESIYE', icon: 'pi pi-file-edit' })
    }
    return liste
  })
  // Bozuk/artik gecersiz kayitli tercih GUI'de bos secim gostermesin.
  if (
    !GECERLI_ODEME_YONTEMLERI.includes(odemeYontemi.value) ||
    (odemeYontemi.value === 'VERESIYE' && !musteriVarMi.value)
  ) {
    odemeYontemi.value = 'NAKIT'
  }

  // --- taksit ---
  const taksitKurum = ref('')
  const taksitTutar = ref(0)
  const taksitSayisi = ref(1)

  // --- kasa / banka / POS terminali ---
  const seciliKasa = tercihler.seciliKasa || ref(null)
  const kasalar = ref([])
  const seciliBanka = tercihler.seciliBanka || ref(null)
  const bankalar = ref([])
  const seciliPos = tercihler.seciliPos || ref(null)
  const posTerminalleri = ref([])

  const seciliPosBilgi = computed(
    () => posTerminalleri.value.find((p) => p.id === seciliPos.value) || null
  )

  // --- karma / parcali odeme tenderlari (v1.49) ---
  // Tender listesi bosken eski tek-yontem akis AYNEN calisir (geriye uyum);
  // ilk tender eklendiginde odeme bu listeden turetilir.
  const tenderYonetimi = useOdemeTenderlari({
    hedefToplam: genelToplam,
    musteriVar: musteriVarMi,
    krediTutar: degisimKredisiUygulanan,
    varsayilanKasaId: seciliKasa,
    varsayilanBankaId: seciliBanka,
    varsayilanPosId: seciliPos
  })
  const tenderler = tenderYonetimi.tenderler
  const tenderKullaniliyor = computed(() => tenderler.value.length > 0)
  const tenderOzet = tenderYonetimi.ozet
  const tenderKalan = tenderYonetimi.kalan
  const tenderFazla = tenderYonetimi.fazla
  const nakitTender = tenderYonetimi.nakitTender
  const tenderEkle = tenderYonetimi.tenderEkle
  const tenderGuncelle = tenderYonetimi.tenderGuncelle
  const tenderSil = tenderYonetimi.tenderSil
  const tenderTemizle = tenderYonetimi.tenderTemizle
  const tenderYontemDegistir = tenderYonetimi.tenderYontemDegistir
  const tenderKalanAktar = tenderYonetimi.kalanAktar
  const tenderOdemeSatirlari = tenderYonetimi.odemeSatirlari

  /** POS komisyonu: tutar * oran% (gun sonunda bankaya aktarilirken dusulur). */
  const hesaplananKomisyon = computed(() => {
    if (tenderKullaniliyor.value) {
      return tenderler.value
        .filter((s) => s.posTerminaliId != null)
        .reduce((top, s) => {
          const pos = posTerminalleri.value.find((p) => p.id === s.posTerminaliId)
          const oran = Number(pos?.komisyonOrani || 0)
          if (!oran) return top
          return top + (Number(s.tutar) || 0) * oran / 100
        }, 0)
    }
    const oran = Number(seciliPosBilgi.value?.komisyonOrani || 0)
    if (!oran || !odenenTutar.value) return 0
    return Math.round(odenenTutar.value * oran) / 100
  })

  // --- para ustu ---
  const alinanNakit = ref(0)
  const paraUstu = computed(() => {
    if (tenderKullaniliyor.value) {
      if (nakitTender.value <= 0) return 0
      return Math.max(0, (alinanNakit.value || 0) - nakitTender.value)
    }
    if (odemeYontemi.value !== 'NAKIT' || odemeDurumu.value === 'yok') return 0
    return Math.max(0, (alinanNakit.value || 0) - (odenenTutar.value || 0))
  })

  /** Nakit "Tam" hedefi: tender modunda nakit tender toplami, eski modda genel toplam. */
  const nakitHedef = computed(() =>
    tenderKullaniliyor.value ? nakitTender.value : genelToplam.value
  )

  // --- turetilen durumlar ---
  const kalanTutar = computed(() => Math.max(0, genelToplam.value - odenenTutar.value))

  const odemeDurumText = computed(() => {
    if (tenderKullaniliyor.value) {
      if (tenderOzet.value.odemeYontemi === 'VERESIYE') return t('hizliSatis.veresiye')
      if (tenderOzet.value.odemeDurumu === 'ODENDI') return t('hizliSatis.tamamenOdendi')
      if (tenderOzet.value.odemeDurumu === 'KISMI_ODENDI') return t('hizliSatis.kismiOdedi')
      return t('hizliSatis.odemedi')
    }
    if (odemeYontemi.value === 'VERESIYE') return t('hizliSatis.veresiye')
    if (odemeDurumu.value === 'yok' || odenenTutar.value === 0) return t('hizliSatis.odemedi')
    if (odenenTutar.value >= genelToplam.value) return t('hizliSatis.tamamenOdendi')
    return t('hizliSatis.kismiOdedi')
  })

  const odemeDurumEnum = computed(() => {
    if (tenderKullaniliyor.value) return tenderOzet.value.odemeDurumu
    if (odemeYontemi.value === 'VERESIYE') return 'ODENMEDI'
    if (odemeDurumu.value === 'yok' || odenenTutar.value === 0) return 'ODENMEDI'
    if (odenenTutar.value >= genelToplam.value) return 'ODENDI'
    return 'KISMI_ODENDI'
  })

  const odemeDurumSeverity = computed(() => {
    if (tenderKullaniliyor.value) {
      if (tenderOzet.value.odemeYontemi === 'VERESIYE') return 'warning'
      if (tenderOzet.value.odemeDurumu === 'ODENDI') return 'success'
      if (tenderOzet.value.odemeDurumu === 'KISMI_ODENDI') return 'warning'
      return 'danger'
    }
    if (odemeYontemi.value === 'VERESIYE') return 'warning'
    if (odemeDurumu.value === 'yok' || odenenTutar.value === 0) return 'danger'
    if (odenenTutar.value >= genelToplam.value) return 'success'
    return 'warning'
  })

  /** Etkin (tender varsa tenderdan turetilen) odeme ozeti. */
  const etkinOdenenTutar = computed(() =>
    tenderKullaniliyor.value ? tenderOzet.value.odenenTutar : odenenTutar.value
  )
  const etkinKalanTutar = computed(() =>
    tenderKullaniliyor.value ? tenderOzet.value.kalanTutar : kalanTutar.value
  )
  const etkinOdemeYontemi = computed(() =>
    tenderKullaniliyor.value ? tenderOzet.value.odemeYontemi : odemeYontemi.value
  )

  /**
   * Tek-yontem akisindan karma odemeye gecer: mevcut secili yontem ve tahsil
   * edilen tutarla ilk tender satirini olusturur.
   */
  const karmaBaslat = () => {
    if (tenderKullaniliyor.value) return tenderler.value[0]
    let yontem = odemeYontemi.value || 'NAKIT'
    if (yontem === 'VERESIYE' && !musteriVarMi.value) yontem = 'NAKIT'
    if (!['NAKIT', 'KART', 'HAVALE', 'TAKSIT', 'VERESIYE'].includes(yontem)) yontem = 'NAKIT'
    const tutar =
      yontem === 'VERESIYE'
        ? genelToplam.value
        : Math.min(odenenTutar.value > 0 ? odenenTutar.value : genelToplam.value, genelToplam.value)
    return tenderEkle(yontem, tutar)
  }

  // Odeme durumu degisince odenen tutar otomatik ayarlanir; genel toplam
  // degisince (urun eklendi/indirim) de ayni kural isler. Veresiyede tahsilat
  // yoktur: odenen daima 0 kalir.
  watch(odemeDurumu, (v) => {
    if (odemeYontemi.value === 'VERESIYE') {
      odenenTutar.value = 0
      return
    }
    if (v === 'tam') odenenTutar.value = genelToplam.value
    else if (v === 'yarim') odenenTutar.value = genelToplam.value / 2
    else odenenTutar.value = 0
  })

  watch(genelToplam, () => {
    if (odemeYontemi.value === 'VERESIYE') {
      odenenTutar.value = 0
      return
    }
    if (odemeDurumu.value === 'tam') odenenTutar.value = genelToplam.value
    else if (odemeDurumu.value === 'yarim') odenenTutar.value = genelToplam.value / 2
  })

  // Veresiye secimi: tahsilat 0, nakit alani sifir. Yontem degisince durum
  // kuralini yeniden uygula (tam -> toplamin tamami gibi).
  watch(odemeYontemi, (y) => {
    if (y === 'VERESIYE') {
      odenenTutar.value = 0
      alinanNakit.value = 0
      return
    }
    if (odemeDurumu.value === 'tam') odenenTutar.value = genelToplam.value
    else if (odemeDurumu.value === 'yarim') odenenTutar.value = genelToplam.value / 2
  })

  // Musteri kaldirilinca veresiye ve puan kullanimi gecersizdir.
  watch(musteriVarMi, (varMi) => {
    if (!varMi) {
      if (odemeYontemi.value === 'VERESIYE') odemeYontemi.value = 'NAKIT'
      sadakatKullanPuan.value = 0
    }
  })

  // Girilen puan ust siniri asarsa (ornek: sepetten urun cikarildi) kirp.
  watch(maksimumPuan, (ust) => {
    if (Number(sadakatKullanPuan.value) > ust) {
      sadakatKullanPuan.value = ust
    }
  })

  // --- yukleyiciler ---

  /** Kasalari yukler; hicbiri secili degilse (veya kayitli secim artik yoksa) ilkini secer. */
  const kasalariYukle = async () => {
    try {
      const r = await kasaAPI.getAllKasalar()
      kasalar.value = unwrapList(r).filter(tlHesapMi)
      const secimGecerli = kasalar.value.some((k) => k.id === seciliKasa.value)
      if (kasalar.value.length > 0 && !secimGecerli) {
        seciliKasa.value = kasalar.value[0].id
      }
    } catch {
      kasalar.value = []
    }
  }

  const bankalariYukle = async () => {
    try {
      const r = await bankaAPI.getAll()
      bankalar.value = unwrapList(r).filter(tlHesapMi)
      // Kayitli banka artik listede yoksa eski kimlikle gonderilmesin.
      if (seciliBanka.value && !bankalar.value.some((b) => b.id === seciliBanka.value)) {
        seciliBanka.value = null
      }
    } catch {
      bankalar.value = []
    }
  }

  const poslariYukle = async () => {
    try {
      const r = await posAPI.aktif()
      posTerminalleri.value = Array.isArray(r.data) ? r.data : unwrapList(r)
      // Kayitli terminal artik aktif degilse eski kimlikle gonderilmesin.
      if (seciliPos.value && !posTerminalleri.value.some((p) => p.id === seciliPos.value)) {
        seciliPos.value = null
      }
    } catch {
      posTerminalleri.value = []
    }
  }

  /**
   * Satis sonrasi odeme alanlarini sifirlar (yeni satis icin).
   * `sepetiTemizle` (view) ve satis basarisi bu yolu kullanir.
   */
  const odemeSifirla = () => {
    indirimDegeri.value = 0
    odemeDurumu.value = 'tam'
    odenenTutar.value = 0
    alinanNakit.value = 0
    sadakatKullanPuan.value = 0
    taksitKurum.value = ''
    taksitTutar.value = 0
    taksitSayisi.value = 1
    tenderTemizle()
    // Veresiye kalici tercih olarak sekmeler arasi tasinmaz.
    if (odemeYontemi.value === 'VERESIYE') odemeYontemi.value = 'NAKIT'
    // Kalici tercih kullaniliyorsa son secilen terminal sonraki satista
    // onsecili kalir; yerel varsayilan modunda eski davranis korunur.
    if (!tercihler.seciliPos) seciliPos.value = null
  }

  return {
    // indirim
    indirimTipi,
    indirimTipleri,
    indirimDegeri,
    indirimTutari,
    araGenelToplam,
    puanIndirimi,
    genelToplam,
    degisimKredisiUygulanan,
    // sadakat puani
    sadakatKullanPuan,
    maksimumPuan,
    musteriPuan,
    // odeme durumu
    odemeDurumu,
    odemeTipleri,
    odenenTutar,
    odemeYontemi,
    odemeYontemleri,
    // taksit
    taksitKurum,
    taksitTutar,
    taksitSayisi,
    // kasa / banka / pos
    seciliKasa,
    kasalar,
    seciliBanka,
    bankalar,
    seciliPos,
    posTerminalleri,
    seciliPosBilgi,
    hesaplananKomisyon,
    // nakit
    alinanNakit,
    paraUstu,
    hizliNakit: HIZLI_NAKIT,
    // turetilen
    kalanTutar,
    odemeDurumText,
    odemeDurumEnum,
    odemeDurumSeverity,
    // karma / parcali odeme tenderlari
    tenderler,
    tenderKullaniliyor,
    tenderOzet,
    tenderKalan,
    tenderFazla,
    nakitTender,
    nakitHedef,
    tenderOdemeSatirlari,
    tenderEkle,
    tenderGuncelle,
    tenderSil,
    tenderTemizle,
    tenderYontemDegistir,
    tenderKalanAktar,
    karmaBaslat,
    etkinOdenenTutar,
    etkinKalanTutar,
    etkinOdemeYontemi,
    // yukleyiciler / sifirlama
    kasalariYukle,
    bankalariYukle,
    poslariYukle,
    odemeSifirla
  }
}
