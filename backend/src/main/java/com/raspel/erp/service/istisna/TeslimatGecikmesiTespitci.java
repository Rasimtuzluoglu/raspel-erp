package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.entity.ticaret.Teslimat;
import com.raspel.erp.repository.ticaret.TeslimatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@RequiredArgsConstructor
public class TeslimatGecikmesiTespitci implements IstisnaTespitci {

    private final TeslimatRepository teslimatRepo;
    private final ObjectMapper objectMapper;
    private static final List<String> ACIK_DURUMLAR = List.of("BEKLEMEDE", "YOLDA");

    @Override
    public String kod() {
        return "TESLIMAT_GECIKMESI";
    }

    @Override
    @Transactional(readOnly = true)
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        // Depo metodu durum + tarih filtresiyle sinirli sonuc dondurur; sirket ayrimi asagida yapilir.
        List<IstisnaAdayi> sonuc = new ArrayList<>();
        for (Teslimat t : teslimatRepo.findByDurumInAndBeklenenTeslimTarihiBefore(ACIK_DURUMLAR, LocalDate.now())) {
            if (!Objects.equals(sirketId, t.getSirketId())) continue;
            IstisnaAdayi aday = adayOlustur(t);
            if (aday != null) sonuc.add(aday);
        }
        return sonuc;
    }

    public IstisnaAdayi adayOlustur(Teslimat t) {
        if (t == null || t.getBeklenenTeslimTarihi() == null) return null;
        LocalDate bugun = LocalDate.now();
        if (!t.getBeklenenTeslimTarihi().isBefore(bugun)) return null;
        if (t.getDurum() == null || !ACIK_DURUMLAR.contains(t.getDurum())) return null;
        long gecikmeGun = ChronoUnit.DAYS.between(t.getBeklenenTeslimTarihi(), bugun);
        String kimlik = t.getMusteriAdi() != null && !t.getMusteriAdi().isBlank()
                ? t.getMusteriAdi()
                : (t.getFaturaNumarasi() != null ? t.getFaturaNumarasi() : "#" + t.getId());
        Map<String, Object> kanit = new LinkedHashMap<>();
        kanit.put("teslimatId", t.getId());
        kanit.put("faturaId", t.getFaturaId());
        kanit.put("faturaNumarasi", t.getFaturaNumarasi());
        kanit.put("siparisId", t.getSiparisId());
        kanit.put("musteriAdi", t.getMusteriAdi());
        kanit.put("durum", t.getDurum());
        kanit.put("beklenenTeslimTarihi", String.valueOf(t.getBeklenenTeslimTarihi()));
        kanit.put("gecikmeGun", gecikmeGun);
        kanit.put("teslimatAdresi", t.getTeslimatAdresi());
        kanit.put("tespitTarihi", LocalDateTime.now().toString());
        return IstisnaAdayi.builder()
                .kuralKodu(kod())
                .olayAnahtari("TESLIMAT_GECIKME:" + t.getId())
                .baslik("Teslimat gecikti: " + kimlik)
                .aciklama("Teslimat #" + t.getId() + " beklenen teslim tarihi " + t.getBeklenenTeslimTarihi()
                        + "; " + gecikmeGun + " gun gecikti (durum: " + t.getDurum() + ").")
                .kaynakTuru("TESLIMAT").kaynakId(t.getId())
                .kaynakNo(t.getFaturaNumarasi() != null ? t.getFaturaNumarasi() : t.getMusteriAdi())
                .kanit(kanit).build();
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        if (vaka == null || vaka.getKaynakId() == null) return null;
        Teslimat t = teslimatRepo.findById(vaka.getKaynakId()).orElse(null);
        if (t == null || t.getDurum() == null || !ACIK_DURUMLAR.contains(t.getDurum())) return true;
        return t.getBeklenenTeslimTarihi() == null || !t.getBeklenenTeslimTarihi().isBefore(LocalDate.now());
    }
}
