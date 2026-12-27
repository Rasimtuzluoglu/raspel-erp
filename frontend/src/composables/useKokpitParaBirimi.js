/**
 * Kokpit tutarlarını TRY'den seçilen para birimine çevirir.
 *
 * Yüzdeler (marj, tahsilat oranı, trend) ve adetler dönüştürülmez; yalnızca
 * parasal alanlar çevrilir. Oranlar için kaynak veri TRY kabul edilir.
 * Dashboard'dan ayrılmış saf fonksiyon: `doviz.convert(deger, 'TRY', birim)`
 * arayüzünü bekler, bileşen durumuna dokunmaz.
 */
export const paraBirimineCevir = (kaynak, birim, doviz) => {
  if (!kaynak || birim === 'TRY') return kaynak
  // Sığ kopya yeterli: aşağıda dönüştürülen her alan yeni nesnelerle değiştirilir.
  // (Eski `JSON.parse(JSON.stringify(...))` tüm kokpiti kopyalıyordu.)
  const veri = { ...kaynak }
  const para = (deger) => {
    if (deger === null || deger === undefined) return deger
    const sayi = Number(deger)
    return Number.isFinite(sayi) ? doviz.convert(sayi, 'TRY', birim) : deger
  }

  veri.ozet = (veri.ozet || []).map((oge) => {
    if (oge.anahtar === 'marj') return oge
    return {
      ...oge,
      deger: para(oge.deger),
      onceki: para(oge.onceki),
      sparkline: Array.isArray(oge.sparkline) ? oge.sparkline.map(para) : oge.sparkline
    }
  })

  veri.kritikDurum = (veri.kritikDurum || []).map((oge) => (
    oge.anahtar === 'likiditeTrendi' ? oge : { ...oge, tutar: para(oge.tutar) }
  ))

  if (veri.nakit) {
    veri.nakit = {
      ...veri.nakit,
      kasa: para(veri.nakit.kasa),
      banka: para(veri.nakit.banka),
      toplam: para(veri.nakit.toplam),
      sparkline: Array.isArray(veri.nakit.sparkline) ? veri.nakit.sparkline.map(para) : veri.nakit.sparkline,
      gunlukAkis: (veri.nakit.gunlukAkis || []).map((gun) => ({
        ...gun,
        giris: para(gun.giris),
        cikis: para(gun.cikis),
        net: para(gun.net)
      })),
      projeksiyon: veri.nakit.projeksiyon
        ? {
            ...veri.nakit.projeksiyon,
            baslangicBakiyesi: para(veri.nakit.projeksiyon.baslangicBakiyesi),
            toplamBeklenenGiris: para(veri.nakit.projeksiyon.toplamBeklenenGiris),
            toplamBeklenenCikis: para(veri.nakit.projeksiyon.toplamBeklenenCikis),
            tahminiBitisBakiyesi: para(veri.nakit.projeksiyon.tahminiBitisBakiyesi),
            gunluk: (veri.nakit.projeksiyon.gunluk || []).map((gun) => ({
              ...gun,
              giris: para(gun.giris),
              cikis: para(gun.cikis),
              net: para(gun.net),
              kumulatif: para(gun.kumulatif)
            }))
          }
        : veri.nakit.projeksiyon
    }
  }

  if (veri.alacakVerecek) {
    veri.alacakVerecek = {
      ...veri.alacakVerecek,
      alacakToplam: para(veri.alacakVerecek.alacakToplam),
      verecekToplam: para(veri.alacakVerecek.verecekToplam),
      net: para(veri.alacakVerecek.net),
      yaslanma: (veri.alacakVerecek.yaslanma || []).map((kova) => ({ ...kova, tutar: para(kova.tutar) })),
      borclular: (veri.alacakVerecek.borclular || []).map((cari) => ({ ...cari, tutar: para(cari.tutar) })),
      tedarikciler: (veri.alacakVerecek.tedarikciler || []).map((cari) => ({ ...cari, tutar: para(cari.tutar) }))
    }
  }

  if (veri.takvim) {
    veri.takvim = {
      ...veri.takvim,
      toplamGiris: para(veri.takvim.toplamGiris),
      toplamCikis: para(veri.takvim.toplamCikis),
      net: para(veri.takvim.net),
      gunler: (veri.takvim.gunler || []).map((gun) => ({
        ...gun,
        giris: para(gun.giris),
        cikis: para(gun.cikis),
        net: para(gun.net),
        kumulatif: para(gun.kumulatif)
      }))
    }
  }

  if (veri.karMarj) {
    veri.karMarj = {
      ...veri.karMarj,
      ciro: para(veri.karMarj.ciro),
      maliyet: para(veri.karMarj.maliyet),
      kar: para(veri.karMarj.kar),
      netKar: para(veri.karMarj.netKar),
      trend: (veri.karMarj.trend || []).map((ay) => ({
        ...ay,
        ciro: para(ay.ciro),
        maliyet: para(ay.maliyet),
        kar: para(ay.kar)
      })),
      urunler: (veri.karMarj.urunler || []).map((kalem) => ({
        ...kalem,
        ciro: para(kalem.ciro),
        maliyet: para(kalem.maliyet),
        kar: para(kalem.kar)
      })),
      cariler: (veri.karMarj.cariler || []).map((kalem) => ({
        ...kalem,
        ciro: para(kalem.ciro),
        maliyet: para(kalem.maliyet),
        kar: para(kalem.kar)
      }))
    }
  }

  if (veri.faturaSiparis) {
    veri.faturaSiparis = {
      ...veri.faturaSiparis,
      vadesiGecenTutar: para(veri.faturaSiparis.vadesiGecenTutar),
      durumlar: (veri.faturaSiparis.durumlar || []).map((kova) => ({ ...kova, tutar: para(kova.tutar) })),
      siparisDurumlari: (veri.faturaSiparis.siparisDurumlari || []).map((kova) => ({
        ...kova,
        tutar: para(kova.tutar)
      })),
      vadesiGecenFaturalar: (veri.faturaSiparis.vadesiGecenFaturalar || []).map((fatura) => ({
        ...fatura,
        kalanTutar: para(fatura.kalanTutar)
      }))
    }
  }

  return veri
}
