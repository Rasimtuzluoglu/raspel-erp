package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.entity.ticaret.Siparis;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class SiparisHazirlikTespitci implements IstisnaTespitci {

    private final SiparisRepository siparisRepo;
    private final ObjectMapper objectMapper;

    private static final Set<String> ACIK_DURUMLAR = Set.of(
            "SIPARIS", "BEKLIYOR", "HAZIRLANIYOR", "TOPLANIYOR", "TOPLANDI", "KISMEN_TOPLANDI");

    @Override
    public String kod() {
        return "SIPARIS_HAZIRLIK_GECIKMESI";
    }

    @Override
    @Transactional(readOnly = true)
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural.getKosulJson());
        int hazirlikSaat = Math.max(1, IstisnaSabitleri.kosulInt(kosul, "hazirlikSaat", 24));
        String kapsamTur = String.valueOf(kosul.getOrDefault("kapsamTur", "SATIS")).trim().toUpperCase(Locale.ROOT);
        LocalDateTime now = LocalDateTime.now();
        List<IstisnaAdayi> sonuc = new ArrayList<>();
        for (Siparis s : siparisRepo.findBySirketIdAndDurumIn(sirketId, ACIK_DURUMLAR)) {
            if (s.getTur() != null && !s.getTur().isBlank() && !kapsamTur.isBlank()
                    && !kapsamTur.equalsIgnoreCase(s.getTur())) continue;
            LocalDateTime hedef = hedefTarih(s, hazirlikSaat);
            if (hedef == null || !hedef.isBefore(now)) continue;
            long gecikmeSaat = Math.max(1, Duration.between(hedef, now).toHours());
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("siparisId", s.getId());
            kanit.put("siparisNo", s.getSiparisNo());
            kanit.put("cariHesapId", s.getCariHesapId());
            kanit.put("durum", s.getDurum());
            kanit.put("tur", s.getTur());
            kanit.put("siparisTarihi", String.valueOf(s.getTarih()));
            kanit.put("hazirlanmaSonTarihi", String.valueOf(s.getHazirlanmaSonTarihi()));
            kanit.put("hedefHazirlikZamani", hedef.toString());
            kanit.put("gecikmeSaat", gecikmeSaat);
            kanit.put("genelToplam", s.getGenelToplam());
            kanit.put("tespitTarihi", now.toString());
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("SIPARIS_HAZIRLIK:" + s.getId())
                    .baslik("Siparis zamaninda hazirlanmadi: " + s.getSiparisNo())
                    .aciklama("Siparis " + s.getSiparisNo() + " (" + s.getDurum() + ") hedef hazirlik zamanini "
                            + gecikmeSaat + " saattir asmis.")
                    .kaynakTuru("SIPARIS").kaynakId(s.getId()).kaynakNo(s.getSiparisNo())
                    .kanit(kanit).build());
        }
        return sonuc;
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        if (vaka == null || vaka.getKaynakId() == null) return null;
        Siparis s = siparisRepo.findById(vaka.getKaynakId()).orElse(null);
        if (s == null || s.getDurum() == null || !ACIK_DURUMLAR.contains(s.getDurum())) return true;
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural != null ? kural.getKosulJson() : null);
        int hazirlikSaat = Math.max(1, IstisnaSabitleri.kosulInt(kosul, "hazirlikSaat", 24));
        LocalDateTime hedef = hedefTarih(s, hazirlikSaat);
        return hedef == null || hedef.isAfter(LocalDateTime.now());
    }

    private LocalDateTime hedefTarih(Siparis s, int hazirlikSaat) {
        if (s.getHazirlanmaSonTarihi() != null) {
            return s.getHazirlanmaSonTarihi().atTime(23, 59, 59);
        }
        LocalDateTime bas = s.getOlusturmaTarihi();
        if (bas == null && s.getTarih() != null) bas = s.getTarih().atStartOfDay();
        if (bas == null) return null;
        return bas.plusHours(hazirlikSaat);
    }
}
