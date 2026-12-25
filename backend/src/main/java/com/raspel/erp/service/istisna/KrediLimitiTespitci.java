package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.repository.finans.CariHesapRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
@RequiredArgsConstructor
public class KrediLimitiTespitci implements IstisnaTespitci {

    private final CariHesapRepository cariHesapRepo;
    private final ObjectMapper objectMapper;

    @Override
    public String kod() {
        return "KREDI_LIMITI_ASIMI";
    }

    @Override
    @Transactional(readOnly = true)
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural.getKosulJson());
        BigDecimal tolerans = IstisnaSabitleri.kosulDecimal(kosul, "toleransYuzde", BigDecimal.ZERO);
        BigDecimal izinliLimit = izinliLimit(tolerans);
        List<IstisnaAdayi> sonuc = new ArrayList<>();
        for (CariHesap c : cariHesapRepo.findKrediLimitiAsanlar(sirketId)) {
            BigDecimal borc = c.getBakiye() != null && c.getBakiye().signum() < 0
                    ? c.getBakiye().negate() : BigDecimal.ZERO;
            BigDecimal limit = c.getKrediLimiti() != null ? c.getKrediLimiti() : BigDecimal.ZERO;
            BigDecimal limitSiniri = limit.multiply(izinliLimit).setScale(2, RoundingMode.HALF_UP);
            if (tolerans.signum() > 0 && borc.compareTo(limitSiniri) <= 0) continue;
            BigDecimal asim = borc.subtract(limit).max(BigDecimal.ZERO);
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("cariId", c.getId());
            kanit.put("cariAd", c.getAd());
            kanit.put("guncelBorc", borc);
            kanit.put("krediLimiti", limit);
            kanit.put("asimTutar", asim);
            kanit.put("toleransYuzde", tolerans);
            kanit.put("bakiye", c.getBakiye());
            kanit.put("tespitTarihi", java.time.LocalDateTime.now().toString());
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("KREDI_LIMITI:CARI:" + c.getId())
                    .baslik("Kredi limiti asildi: " + c.getAd())
                    .aciklama("Cari borcu " + borc + " TL, kredi limiti " + limit + " TL; asim " + asim + " TL.")
                    .kaynakTuru("CARI").kaynakId(c.getId()).kaynakNo(c.getAd())
                    .kanit(kanit).build());
        }
        return sonuc;
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        if (vaka == null || vaka.getKaynakId() == null) return null;
        CariHesap c = cariHesapRepo.findById(vaka.getKaynakId()).orElse(null);
        if (c == null) return true;
        BigDecimal limit = c.getKrediLimiti() != null ? c.getKrediLimiti() : BigDecimal.ZERO;
        if (limit.signum() <= 0) return true;
        BigDecimal borc = c.getBakiye() != null && c.getBakiye().signum() < 0 ? c.getBakiye().negate() : BigDecimal.ZERO;
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural != null ? kural.getKosulJson() : null);
        BigDecimal tolerans = IstisnaSabitleri.kosulDecimal(kosul, "toleransYuzde", BigDecimal.ZERO);
        BigDecimal limitSiniri = limit.multiply(izinliLimit(tolerans)).setScale(2, RoundingMode.HALF_UP);
        return borc.compareTo(limitSiniri) <= 0;
    }

    private BigDecimal izinliLimit(BigDecimal toleransYuzde) {
        BigDecimal t = toleransYuzde != null && toleransYuzde.signum() > 0 ? toleransYuzde : BigDecimal.ZERO;
        return BigDecimal.ONE.add(t.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
    }
}
