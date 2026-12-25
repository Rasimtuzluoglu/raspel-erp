package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
@RequiredArgsConstructor
public class TedarikTeslimatTespitci implements IstisnaTespitci {

    private final SatinalmaSiparisRepository siparisRepo;
    private final ObjectMapper objectMapper;

    private static final Set<String> ACIK_DURUMLAR = Set.of("SIPARIS_VERILDI", "KISMI_TESLIM_ALINDI");

    @Override
    public String kod() {
        return "TEDARIK_TESLIMAT_GECIKMESI";
    }

    @Override
    @Transactional(readOnly = true)
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural.getKosulJson());
        int varsayilanGun = Math.max(1, IstisnaSabitleri.kosulInt(kosul, "varsayilanTedarikGun", 7));
        LocalDate bugun = LocalDate.now();
        List<IstisnaAdayi> sonuc = new ArrayList<>();
        for (SatinalmaSiparis s : siparisRepo.findBySirketIdAndDurumIn(sirketId, ACIK_DURUMLAR)) {
            LocalDate hedef = hedefTarih(s, varsayilanGun);
            if (hedef == null || !hedef.isBefore(bugun)) continue;
            long gecikmeGun = ChronoUnit.DAYS.between(hedef, bugun);
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("siparisId", s.getId());
            kanit.put("siparisNo", s.getSiparisNo());
            kanit.put("cariHesapId", s.getCariHesapId());
            kanit.put("durum", s.getDurum());
            kanit.put("siparisTarihi", String.valueOf(s.getTarih()));
            kanit.put("beklenenTeslimTarihi", String.valueOf(s.getBeklenenTeslimTarihi()));
            kanit.put("hedefTeslimTarihi", String.valueOf(hedef));
            kanit.put("gecikmeGun", gecikmeGun);
            kanit.put("genelToplam", s.getGenelToplam());
            kanit.put("tespitTarihi", LocalDateTime.now().toString());
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("TEDARIK_TESLIMAT:" + s.getId())
                    .baslik("Tedarikci teslimati gecikti: " + s.getSiparisNo())
                    .aciklama("Satinalma siparisi " + s.getSiparisNo() + " icin hedef teslim tarihi " + hedef
                            + "; " + gecikmeGun + " gun gecikti.")
                    .kaynakTuru("SATINALMA_SIPARIS").kaynakId(s.getId()).kaynakNo(s.getSiparisNo())
                    .kanit(kanit).build());
        }
        return sonuc;
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        if (vaka == null || vaka.getKaynakId() == null) return null;
        SatinalmaSiparis s = siparisRepo.findById(vaka.getKaynakId()).orElse(null);
        if (s == null || s.getDurum() == null || !ACIK_DURUMLAR.contains(s.getDurum())) return true;
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural != null ? kural.getKosulJson() : null);
        int varsayilanGun = Math.max(1, IstisnaSabitleri.kosulInt(kosul, "varsayilanTedarikGun", 7));
        LocalDate hedef = hedefTarih(s, varsayilanGun);
        return hedef == null || !hedef.isBefore(LocalDate.now());
    }

    private LocalDate hedefTarih(SatinalmaSiparis s, int varsayilanGun) {
        if (s.getBeklenenTeslimTarihi() != null) return s.getBeklenenTeslimTarihi();
        LocalDate bas = s.getTarih();
        if (bas == null && s.getOlusturmaTarihi() != null) bas = s.getOlusturmaTarihi().toLocalDate();
        return bas != null ? bas.plusDays(varsayilanGun) : null;
    }
}
