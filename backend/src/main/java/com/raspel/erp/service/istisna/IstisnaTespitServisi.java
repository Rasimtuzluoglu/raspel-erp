package com.raspel.erp.service.istisna;

import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.repository.istisna.IstisnaKaydiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aktif istisna kurallarini tarar, adaylari vakalastirir ve kaynak durumunu kontrol eder. */
@Service
@RequiredArgsConstructor
@Slf4j
public class IstisnaTespitServisi {

    private final List<IstisnaTespitci> tespitciler;
    private final IstisnaKuralService kuralService;
    private final IstisnaVakaService vakaService;
    private final IstisnaKaydiRepository vakaRepo;

    /**
     * Not: bu metod bilincli olarak sinir transaction'i acmaz. Kural tohumlama
     * kendi transaction'inda commit eder; her aday ve kurtarma islemi kendi
     * transaction'inda yazilir (REQUIRES_NEW kural tohumlariyla cakismaz).
     */
    public Map<String, Object> tara(Long sirketId, Long kullaniciId) {
        Map<String, Object> sonuc = new LinkedHashMap<>();
        if (sirketId == null) return sonuc;
        List<IstisnaKurali> kurallar = kuralService.kurallariHazirla(sirketId);
        Map<String, IstisnaTespitci> tespitMap = new HashMap<>();
        for (IstisnaTespitci t : tespitciler) tespitMap.put(t.kod(), t);
        Map<String, IstisnaKurali> kuralMap = new HashMap<>();
        for (IstisnaKurali k : kurallar) kuralMap.put(k.getKod(), k);

        int adaySayisi = 0;
        int hataliKural = 0;
        for (IstisnaKurali kural : kurallar) {
            if (!Boolean.TRUE.equals(kural.getAktif())) continue;
            IstisnaTespitci tespitci = tespitMap.get(kural.getKod());
            if (tespitci == null) continue;
            try {
                List<IstisnaAdayi> adaylar = tespitci.adaylar(sirketId, kural);
                if (adaylar == null) continue;
                for (IstisnaAdayi aday : adaylar) {
                    adaySayisi++;
                    try {
                        vakaService.ac(sirketId, aday, kullaniciId, "OTOMATIK");
                    } catch (Exception e) {
                        log.warn("Istisna adayi vakalastirilamadi ({}): {}", aday.getOlayAnahtari(), e.getMessage());
                    }
                }
            } catch (Exception e) {
                hataliKural++;
                log.warn("Istisna kurali taramasi basarisiz ({}): {}", kural.getKod(), e.getMessage());
            }
        }

        int duzelen = 0;
        List<IstisnaKaydi> acikVakalar = vakaRepo.findBySirketIdAndDurumIn(sirketId, IstisnaSabitleri.AKTIF_DURUMLAR);
        for (IstisnaKaydi vaka : acikVakalar) {
            if (!"OTOMATIK".equals(vaka.getKaynak()) || vaka.getKuralKodu() == null) continue;
            IstisnaTespitci tespitci = tespitMap.get(vaka.getKuralKodu());
            if (tespitci == null) continue;
            try {
                IstisnaKurali kural = kuralMap.get(vaka.getKuralKodu());
                Boolean duzeldi = tespitci.kaynakDuzeldiMi(vaka, kural);
                if (Boolean.TRUE.equals(duzeldi)) {
                    vakaService.kaynakDuzeldiUygula(vaka, kullaniciId);
                    duzelen++;
                }
            } catch (Exception e) {
                log.warn("Istisna kaynak durumu kontrol edilemedi (vaka={}): {}", vaka.getId(), e.getMessage());
            }
        }

        sonuc.put("tarananKural", kurallar.size());
        sonuc.put("tespitEdilenAday", adaySayisi);
        sonuc.put("kaynakDuzelen", duzelen);
        sonuc.put("acikVaka", vakaRepo.findBySirketIdAndDurumIn(sirketId, IstisnaSabitleri.ACIK_DURUMLAR).size());
        sonuc.put("hataliKural", hataliKural);
        return sonuc;
    }
}
