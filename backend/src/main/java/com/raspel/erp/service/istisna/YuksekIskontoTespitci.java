package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class YuksekIskontoTespitci implements IstisnaTespitci {

    private final FaturaRepository faturaRepo;
    private final ObjectMapper objectMapper;

    @Override
    public String kod() {
        return "YUKSEK_ISKONTO";
    }

    @Override
    @Transactional(readOnly = true)
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural.getKosulJson());
        int gun = Math.min(365, Math.max(1, IstisnaSabitleri.kosulInt(kosul, "gun", 30)));
        LocalDate bas = LocalDate.now().minusDays(gun);
        List<IstisnaAdayi> sonuc = new ArrayList<>();
        for (Fatura f : faturaRepo.findBySirketIdAndTarihGreaterThanEqualOrderByTarihDesc(sirketId, bas)) {
            if (f.getDurum() == Fatura.FaturaDurum.IPTAL) continue;
            if (f.getTur() != null && f.getTur() != Fatura.FaturaTur.SATIS) continue;
            IstisnaAdayi aday = adayOlustur(f, kural);
            if (aday != null) sonuc.add(aday);
        }
        return sonuc;
    }

    /** Fatura esigi asiyorsa aday dondurur; asmiyorsa null. */
    public IstisnaAdayi adayOlustur(Fatura f, IstisnaKurali kural) {
        if (f == null || kural == null) return null;
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural.getKosulJson());
        BigDecimal maxYuzde = IstisnaSabitleri.kosulDecimal(kosul, "maxIskontoYuzde", new BigDecimal("20"));
        BigDecimal minTutar = IstisnaSabitleri.kosulDecimal(kosul, "minIskontoTutar", new BigDecimal("5000"));
        IstisnaSabitleri.IskontoSonuc s = IstisnaSabitleri.iskontoHesapla(f);
        if (s == null || !IstisnaSabitleri.iskontoEsikAsildi(s, maxYuzde, minTutar)) return null;
        CariHesap cari = null;
        try {
            cari = f.getCariHesap();
        } catch (Exception ignored) {
        }
        Map<String, Object> kanit = new LinkedHashMap<>();
        kanit.put("faturaId", f.getId());
        kanit.put("faturaNumarasi", f.getFaturaNumarasi());
        kanit.put("cariHesapId", cari != null ? cari.getId() : null);
        kanit.put("cariAd", cari != null ? cari.getAd() : null);
        kanit.put("faturaTarihi", String.valueOf(f.getTarih()));
        kanit.put("brutToplam", s.brut());
        kanit.put("genelToplam", s.genelToplam());
        kanit.put("iskontoTutari", s.iskontoTutari());
        kanit.put("iskontoOrani", s.oran());
        kanit.put("maxIskontoYuzde", maxYuzde);
        kanit.put("minIskontoTutar", minTutar);
        kanit.put("tespitTarihi", LocalDateTime.now().toString());
        return IstisnaAdayi.builder()
                .kuralKodu(kod())
                .olayAnahtari("YUKSEK_ISKONTO:FATURA:" + f.getId())
                .baslik("Beklenmeyen yuksek iskonto: " + f.getFaturaNumarasi())
                .aciklama("Fatura " + f.getFaturaNumarasi() + " efektif iskonto orani %" + s.oran()
                        + ", iskonto tutari " + s.iskontoTutari() + " TL (esik: %" + maxYuzde
                        + " / " + minTutar + " TL).")
                .kaynakTuru("FATURA").kaynakId(f.getId()).kaynakNo(f.getFaturaNumarasi())
                .kanit(kanit).build();
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        if (vaka == null || vaka.getKaynakId() == null) return null;
        Fatura f = faturaRepo.findById(vaka.getKaynakId()).orElse(null);
        if (f == null || f.getDurum() == Fatura.FaturaDurum.IPTAL) return true;
        if (f.getTur() != null && f.getTur() != Fatura.FaturaTur.SATIS) return true;
        return adayOlustur(f, kural) == null;
    }
}
