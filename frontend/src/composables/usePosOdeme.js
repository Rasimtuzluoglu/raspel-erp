import { ref, computed, watch } from 'vue'
import { kasaAPI, bankaAPI, posAPI } from '../api/index.js'
import { unwrapList } from '../api/utils/unwrap.js'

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

const GECERLI_ODEME_YONTEMLERI = ['NAKIT', 'KART', 'HAVALE', 'TAKSIT']

export function usePosOdeme({ t, toplam, tercihler = {}, onizleme = null }) {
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

  /** Kampanya + manuel indirim + hediye ceki sonrasi tahsil edilecek toplam. */
  const genelToplam = computed(() => {
    if (onizlemeDegeri.value?.taze && onizlemeDegeri.value?.genelToplam != null) {
      return Math.max(0, Number(onizlemeDegeri.value.genelToplam) || 0)
    }
    return Math.max(
      0,
      toplam.value - kampanyaTutari.value - indirimTutari.value - hediyeCekiTutari.value
    )
  })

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
  const odemeYontemleri = computed(() => [
    { label: t('hizliSatis.nakit'), value: 'NAKIT', icon: 'pi pi-money-bill' },
    { label: t('hizliSatis.kart'), value: 'KART', icon: 'pi pi-credit-card' },
    { label: t('hizliSatis.havale'), value: 'HAVALE', icon: 'pi pi-building-columns' },
    { label: t('hizliSatis.taksit'), value: 'TAKSIT', icon: 'pi pi-calendar' }
  ])
  // Bozuk/artik gecersiz kayitli tercih GUI'de bos secim gostermesin.
  if (!GECERLI_ODEME_YONTEMLERI.includes(odemeYontemi.value)) odemeYontemi.value = 'NAKIT'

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

  /** POS komisyonu: tutar * oran% (gun sonunda bankaya aktarilirken dusulur). */
  const hesaplananKomisyon = computed(() => {
    const oran = Number(seciliPosBilgi.value?.komisyonOrani || 0)
    if (!oran || !odenenTutar.value) return 0
    return Math.round(odenenTutar.value * oran) / 100
  })

  // --- para ustu ---
  const alinanNakit = ref(0)
  const paraUstu = computed(() => {
    if (odemeYontemi.value !== 'NAKIT' || odemeDurumu.value === 'yok') return 0
    return Math.max(0, (alinanNakit.value || 0) - (odenenTutar.value || 0))
  })

  // --- turetilen durumlar ---
  const kalanTutar = computed(() => Math.max(0, genelToplam.value - odenenTutar.value))

  const odemeDurumText = computed(() => {
    if (odemeDurumu.value === 'yok' || odenenTutar.value === 0) return t('hizliSatis.odemedi')
    if (odenenTutar.value >= genelToplam.value) return t('hizliSatis.tamamenOdendi')
    return t('hizliSatis.kismiOdedi')
  })

  const odemeDurumEnum = computed(() => {
    if (odemeDurumu.value === 'yok' || odenenTutar.value === 0) return 'ODENMEDI'
    if (odenenTutar.value >= genelToplam.value) return 'ODENDI'
    return 'KISMI_ODENDI'
  })

  const odemeDurumSeverity = computed(() => {
    if (odemeDurumu.value === 'yok' || odenenTutar.value === 0) return 'danger'
    if (odenenTutar.value >= genelToplam.value) return 'success'
    return 'warning'
  })

  // Odeme durumu degisince odenen tutar otomatik ayarlanir; genel toplam
  // degisince (urun eklendi/indirim) de ayni kural isler.
  watch(odemeDurumu, (v) => {
    if (v === 'tam') odenenTutar.value = genelToplam.value
    else if (v === 'yarim') odenenTutar.value = genelToplam.value / 2
    else odenenTutar.value = 0
  })

  watch(genelToplam, () => {
    if (odemeDurumu.value === 'tam') odenenTutar.value = genelToplam.value
    else if (odemeDurumu.value === 'yarim') odenenTutar.value = genelToplam.value / 2
  })

  // --- yukleyiciler ---

  /** Kasalari yukler; hicbiri secili degilse (veya kayitli secim artik yoksa) ilkini secer. */
  const kasalariYukle = async () => {
    try {
      const r = await kasaAPI.getAllKasalar()
      kasalar.value = unwrapList(r)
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
      bankalar.value = unwrapList(r)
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
    taksitKurum.value = ''
    taksitTutar.value = 0
    taksitSayisi.value = 1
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
    genelToplam,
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
    // yukleyiciler / sifirlama
    kasalariYukle,
    bankalariYukle,
    poslariYukle,
    odemeSifirla
  }
}
