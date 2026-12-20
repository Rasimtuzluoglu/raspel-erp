import { computed, ref, watch } from 'vue'

/**
 * Karma / parcali odeme tender satirlari - POS ve Satis ekranlarinin ortak
 * odeme katmani.
 *
 * Sozlesme (backend `OdemeTenderHesaplayici` ile ayni):
 *   - Tender yontemleri: NAKIT, KART, HAVALE, TAKSIT, VERESIYE
 *   - NAKIT/KART/HAVALE/TAKSIT "tahsil edilen", VERESIYE "kalan" tenderdir.
 *   - Satir toplami `hedefToplam`a (degisim kredisi sonrasi odenecek tutar)
 *     esit olmalidir. Kalan varsa VERESIYE satiri zorunludur.
 *   - VERESIYE yalnizca musteri seciliyken eklenebilir; en fazla bir tane.
 *   - `odenenTutar` = tahsil edilen tender toplami + degisim kredisi
 *   - `kalanTutar`  = VERESIYE satiri tutari
 *   - `odemeDurumu` = ODENDI / KISMI_ODENDI / ODENMEDI
 *   - `odemeYontemi`= tek satirsa yontem adi, birden fazlaysa KARMA
 */

export const TENDER_YONTEMLERI = ['NAKIT', 'KART', 'HAVALE', 'TAKSIT', 'VERESIYE']

const deger = (k) => (k && typeof k === 'object' && 'value' in k ? k.value : k)

const kurus = (n) => {
  const v = Number(n)
  if (!Number.isFinite(v)) return 0
  return Math.round((v + Number.EPSILON) * 100) / 100
}

let sayac = 0
const yeniId = () => `t-${Date.now()}-${++sayac}`

/**
 * @param {object} p
 * @param {import('vue').Ref<number>|number} p.hedefToplam Odenecek toplam (kredi sonrasi)
 * @param {import('vue').Ref<boolean>|boolean} [p.musteriVar] Cari secili mi
 * @param {import('vue').Ref<number>|number} [p.krediTutar] Degisim kredisi (ozet odenen'e dahil)
 * @param {import('vue').Ref<Array>|Array} [p.izinliYontemler] Kullanilabilir yontemler
 * @param {object} [p.varsayilanKasaId] Hesap varsayilanlari (ref veya deger)
 * @param {object} [p.varsayilanBankaId]
 * @param {object} [p.varsayilanPosId]
 */
export function useOdemeTenderlari({
  hedefToplam,
  musteriVar = false,
  krediTutar = 0,
  izinliYontemler = TENDER_YONTEMLERI,
  varsayilanKasaId = null,
  varsayilanBankaId = null,
  varsayilanPosId = null
} = {}) {
  const tenderler = ref([])

  const hedef = computed(() => Math.max(0, kurus(deger(hedefToplam))))
  const kredi = computed(() => Math.max(0, kurus(deger(krediTutar))))
  const musteriVarMi = computed(() => Boolean(deger(musteriVar)))
  const izinli = computed(() => {
    const liste = deger(izinliYontemler)
    return Array.isArray(liste) && liste.length ? liste : TENDER_YONTEMLERI
  })

  const yontemIzinliMi = (yontem) =>
    izinli.value.includes(yontem) && (yontem !== 'VERESIYE' || musteriVarMi.value)

  const hesapVarsayilanlari = (yontem) => {
    const kasaId = deger(varsayilanKasaId) ?? null
    const bankaId = deger(varsayilanBankaId) ?? null
    const posId = deger(varsayilanPosId) ?? null
    if (yontem === 'NAKIT') return { kasaId }
    if (yontem === 'HAVALE') return { bankaId }
    if (yontem === 'KART') return { posTerminaliId: posId, bankaId: posId ? null : bankaId }
    if (yontem === 'TAKSIT') return { kasaId, bankaId, posTerminaliId: posId }
    return {}
  }

  const odenenTender = computed(() =>
    kurus(
      tenderler.value
        .filter((t) => t.odemeYontemi !== 'VERESIYE')
        .reduce((top, t) => top + kurus(t.tutar), 0)
    )
  )
  const veresiyeTutar = computed(() =>
    kurus(
      tenderler.value
        .filter((t) => t.odemeYontemi === 'VERESIYE')
        .reduce((top, t) => top + kurus(t.tutar), 0)
    )
  )
  const tenderToplam = computed(() => kurus(odenenTender.value + veresiyeTutar.value))
  const kalan = computed(() => kurus(Math.max(0, hedef.value - tenderToplam.value)))
  const fazla = computed(() => kurus(Math.max(0, tenderToplam.value - hedef.value)))
  const nakitTender = computed(() =>
    kurus(
      tenderler.value
        .filter((t) => t.odemeYontemi === 'NAKIT')
        .reduce((top, t) => top + kurus(t.tutar), 0)
    )
  )

  const ozet = computed(() => {
    // `hedefToplam` tenderlarin kapatmasi gereken tutardir (degisim kredisi
    // sonrasi). `krediTutar` yalnizca ozetteki odenen tutara dahil edilir.
    const odenen = kurus(Math.max(0, odenenTender.value + kredi.value))
    const kalanTutar = kurus(Math.max(0, hedef.value - odenenTender.value))
    const durum =
      kalanTutar <= 0 ? 'ODENDI' : odenen > 0 ? 'KISMI_ODENDI' : 'ODENMEDI'
    const yontem =
      tenderler.value.length === 0
        ? ''
        : tenderler.value.length === 1
          ? tenderler.value[0].odemeYontemi
          : 'KARMA'
    const gecerli =
      tenderler.value.length > 0 &&
      kalan.value === 0 &&
      fazla.value === 0 &&
      tenderler.value.every((t) => kurus(t.tutar) > 0) &&
      (!veresiyeTutar.value || musteriVarMi.value)
    return { odenenTutar: odenen, kalanTutar, odemeDurumu: durum, odemeYontemi: yontem, gecerli }
  })

  /** Backend `FaturaDTO.odemeler` alanina gidecek temiz satirlar. */
  const odemeSatirlari = computed(() =>
    tenderler.value.map((t) => {
      const satir = {
        odemeYontemi: t.odemeYontemi,
        tutar: kurus(t.tutar)
      }
      if (t.kasaId != null) satir.kasaId = t.kasaId
      if (t.bankaId != null) satir.bankaId = t.bankaId
      if (t.posTerminaliId != null) satir.posTerminaliId = t.posTerminaliId
      if (t.taksitKurum) satir.taksitKurum = t.taksitKurum
      if (t.taksitSayisi != null) satir.taksitSayisi = Number(t.taksitSayisi)
      if (t.periyotAy != null) satir.periyotAy = Number(t.periyotAy)
      if (t.taksitTutar != null) satir.taksitTutar = kurus(t.taksitTutar)
      return satir
    })
  )

  /** Yeni tender satiri ekler. Varsayilan tutar kalan tutardir. */
  const tenderEkle = (yontem = 'NAKIT', tutar = null, ekstra = {}) => {
    let y = String(yontem || 'NAKIT').toUpperCase()
    if (!yontemIzinliMi(y)) {
      if (y === 'VERESIYE' && !musteriVarMi.value) {
        y = izinli.value.includes('NAKIT') ? 'NAKIT' : izinli.value[0]
      } else {
        y = izinli.value[0] || 'NAKIT'
      }
    }
    const miktar = tutar == null ? kalan.value : kurus(tutar)
    // Ayni yontemden VERESIYE zaten varsa ikinci satir acma; tutarini guncelle.
    if (y === 'VERESIYE') {
      const mevcut = tenderler.value.find((t) => t.odemeYontemi === 'VERESIYE')
      if (mevcut) {
        mevcut.tutar = kurus(kurus(mevcut.tutar) + Math.max(0, miktar))
        return mevcut
      }
    }
    const varsayilan = hesapVarsayilanlari(y)
    const satir = {
      id: yeniId(),
      odemeYontemi: y,
      tutar: Math.max(0, miktar),
      kasaId: varsayilan.kasaId ?? null,
      bankaId: varsayilan.bankaId ?? null,
      posTerminaliId: varsayilan.posTerminaliId ?? null,
      taksitKurum: '',
      taksitSayisi: null,
      periyotAy: null,
      taksitTutar: null,
      ...ekstra
    }
    tenderler.value.push(satir)
    return satir
  }

  const tenderGuncelle = (id, alanlar = {}) => {
    const satir = tenderler.value.find((t) => t.id === id)
    if (!satir) return null
    const guncel = { ...alanlar }
    if ('tutar' in guncel) guncel.tutar = Math.max(0, kurus(guncel.tutar))
    if ('odemeYontemi' in guncel) {
      const y = String(guncel.odemeYontemi || '').toUpperCase()
      if (!yontemIzinliMi(y)) return null
      if (y === 'VERESIYE' && tenderler.value.some((t) => t.id !== id && t.odemeYontemi === 'VERESIYE')) {
        return null
      }
      guncel.odemeYontemi = y
      // Hesap alanlari yeni yonteme uymuyorsa varsayilanlarla tazele.
      if (y !== satir.odemeYontemi) {
        const varsayilan = hesapVarsayilanlari(y)
        satir.kasaId = varsayilan.kasaId ?? null
        satir.bankaId = varsayilan.bankaId ?? null
        satir.posTerminaliId = varsayilan.posTerminaliId ?? null
      }
    }
    Object.assign(satir, guncel)
    return satir
  }

  const tenderYontemDegistir = (id, yontem) => tenderGuncelle(id, { odemeYontemi: yontem })

  const tenderSil = (id) => {
    tenderler.value = tenderler.value.filter((t) => t.id !== id)
  }

  const tenderTemizle = () => {
    tenderler.value = []
  }

  /**
   * Kalan tutari hedef satira aktarir (id verilmezse son satira). Hic satir
   * yoksa kalan tutar icin yeni NAKIT tender acar.
   */
  const kalanAktar = (id = null) => {
    if (kalan.value <= 0) return null
    const hedefSatir = id
      ? tenderler.value.find((t) => t.id === id)
      : tenderler.value[tenderler.value.length - 1]
    if (!hedefSatir) return tenderEkle('NAKIT', kalan.value)
    hedefSatir.tutar = kurus(kurus(hedefSatir.tutar) + kalan.value)
    return hedefSatir
  }

  // Musteri kaldirilinca VERESIYE satiri gecersizdir: NAKIT'e cevrilir.
  watch(musteriVarMi, (varMi) => {
    if (varMi) return
    tenderler.value = tenderler.value.map((t) =>
      t.odemeYontemi === 'VERESIYE' ? { ...t, odemeYontemi: 'NAKIT' } : t
    )
  })

  return {
    tenderler,
    hedef,
    kredi,
    odenenTender,
    veresiyeTutar,
    tenderToplam,
    kalan,
    fazla,
    nakitTender,
    ozet,
    odemeSatirlari,
    tenderEkle,
    tenderGuncelle,
    tenderYontemDegistir,
    tenderSil,
    tenderTemizle,
    kalanAktar,
    yontemIzinliMi
  }
}
