package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.finans.KasaVardiya;
import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.repository.finans.KasaVardiyaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class KasaSayimFarkTespitci implements IstisnaTespitci {

    private final KasaVardiyaRepository vardiyaRepo;
    private final ObjectMapper objectMapper;

    @Override
    public String kod() {
        return "KASA_SAYIM_FARKI";
    }

    @Override
    @Transactional(readOnly = true)
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        List<IstisnaAdayi> sonuc = new ArrayList<>();
        LocalDateTime bas = LocalDateTime.now().minusDays(30);
        for (KasaVardiya v : vardiyaRepo.farkliVardiyalar(sirketId, bas)) {
            BigDecimal fark = v.getFark() != null ? v.getFark() : BigDecimal.ZERO;
            if (fark.signum() == 0) continue;
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("vardiyaId", v.getId());
            kanit.put("kasaId", v.getKasaId());
            kanit.put("fark", fark);
            kanit.put("farkAciklama", v.getFarkAciklama());
            kanit.put("acilisSayim", v.getAcilisSayim());
            kanit.put("kapanisSayim", v.getKapanisSayim());
            kanit.put("beklenenNakit", v.getBeklenenNakit());
            kanit.put("acilisZamani", String.valueOf(v.getAcilisZamani()));
            kanit.put("kapanisZamani", String.valueOf(v.getKapanisZamani()));
            kanit.put("tespitTarihi", LocalDateTime.now().toString());
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("KASA_SAYIM:" + v.getId())
                    .baslik("Kasa sayim farki: Kasa #" + v.getKasaId() + " (" + fark + " TL)")
                    .aciklama("Kasa vardiyasi #" + v.getId() + " kapanisinda " + fark + " TL fark tespit edildi.")
                    .kaynakTuru("KASA_VARDIYA").kaynakId(v.getId()).kaynakNo("Vardiya #" + v.getId())
                    .kanit(kanit).build());
        }
        return sonuc;
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        if (vaka == null || vaka.getKaynakId() == null) return null;
        KasaVardiya v = vardiyaRepo.findById(vaka.getKaynakId()).orElse(null);
        if (v == null) return true;
        return v.getFark() == null || v.getFark().signum() == 0;
    }
}
