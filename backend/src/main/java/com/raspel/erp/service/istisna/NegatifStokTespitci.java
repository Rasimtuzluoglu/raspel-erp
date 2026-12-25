package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.entity.sube.DepoStok;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.sube.DepoStokRepository;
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
public class NegatifStokTespitci implements IstisnaTespitci {

    private final StokRepository stokRepo;
    private final DepoStokRepository depoStokRepo;
    private final ObjectMapper objectMapper;

    @Override
    public String kod() {
        return "NEGATIF_STOK";
    }

    @Override
    @Transactional(readOnly = true)
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        List<IstisnaAdayi> sonuc = new ArrayList<>();
        for (Stok s : stokRepo.findBySirketIdAndMiktarLessThan(sirketId, BigDecimal.ZERO)) {
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("izlenen", "STOK_KARTI");
            kanit.put("stokId", s.getId());
            kanit.put("stokKodu", s.getStokKodu());
            kanit.put("ad", s.getAd());
            kanit.put("miktar", s.getMiktar());
            kanit.put("minMiktar", s.getMinMiktar());
            kanit.put("tespitTarihi", LocalDateTime.now().toString());
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("NEGATIF_STOK:STOK:" + s.getId())
                    .baslik("Negatif stok: " + s.getAd() + (s.getStokKodu() != null ? " (" + s.getStokKodu() + ")" : ""))
                    .aciklama("Stok karti miktari " + s.getMiktar() + "; sifirin altina dusmus.")
                    .kaynakTuru("STOK").kaynakId(s.getId()).kaynakNo(s.getStokKodu())
                    .kanit(kanit).build());
        }
        for (DepoStok ds : depoStokRepo.negatifStoklar(sirketId)) {
            Stok s = stokRepo.findById(ds.getStokId()).orElse(null);
            String ad = s != null && s.getAd() != null ? s.getAd() : ("Stok #" + ds.getStokId());
            String kod = s != null ? s.getStokKodu() : null;
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("izlenen", "DEPO_STOK");
            kanit.put("depoStokId", ds.getId());
            kanit.put("depoId", ds.getDepoId());
            kanit.put("stokId", ds.getStokId());
            kanit.put("stokKodu", kod);
            kanit.put("ad", ad);
            kanit.put("miktar", ds.getMiktar());
            kanit.put("tespitTarihi", LocalDateTime.now().toString());
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("NEGATIF_STOK:DEPO:" + ds.getDepoId() + ":" + ds.getStokId())
                    .baslik("Negatif depo stogu: " + ad)
                    .aciklama("Depo #" + ds.getDepoId() + " icinde " + ad + " miktari " + ds.getMiktar()
                            + "; sifirin altina dusmus.")
                    .kaynakTuru("DEPO_STOK").kaynakId(ds.getId()).kaynakNo(kod)
                    .kanit(kanit).build());
        }
        return sonuc;
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        if (vaka == null || vaka.getKaynakId() == null) return null;
        if ("STOK".equals(vaka.getKaynakTuru())) {
            return stokRepo.findById(vaka.getKaynakId())
                    .map(s -> s.getMiktar() == null || s.getMiktar().signum() >= 0)
                    .orElse(true);
        }
        if ("DEPO_STOK".equals(vaka.getKaynakTuru())) {
            return depoStokRepo.findById(vaka.getKaynakId())
                    .map(ds -> ds.getMiktar() == null || ds.getMiktar().signum() >= 0)
                    .orElse(true);
        }
        return null;
    }
}
