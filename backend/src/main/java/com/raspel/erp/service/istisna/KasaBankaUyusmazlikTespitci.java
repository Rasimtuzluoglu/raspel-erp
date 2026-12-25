package com.raspel.erp.service.istisna;

import com.raspel.erp.entity.finans.BankaEkstreSatiri;
import com.raspel.erp.entity.finans.BankaHareketi;
import com.raspel.erp.entity.finans.KasaHareket;
import com.raspel.erp.entity.istisna.IstisnaKaydi;
import com.raspel.erp.entity.istisna.IstisnaKurali;
import com.raspel.erp.repository.finans.BankaEkstreSatiriRepository;
import com.raspel.erp.repository.finans.BankaHareketiRepository;
import com.raspel.erp.repository.finans.KasaHareketRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Kasa-banka transferlerinde karsilikli bacak/tutar uyusmazligi ve banka
 * ekstresinde eslesmemis satirlari tespit eder.
 */
@Component
@RequiredArgsConstructor
public class KasaBankaUyusmazlikTespitci implements IstisnaTespitci {

    private final KasaHareketRepository kasaHareketRepo;
    private final BankaHareketiRepository bankaHareketRepo;
    private final BankaEkstreSatiriRepository ekstreSatiriRepo;
    private final ObjectMapper objectMapper;

    @Override
    public String kod() {
        return "KASA_BANKA_UYUSMAZLIGI";
    }

    @Override
    @Transactional(readOnly = true)
    public List<IstisnaAdayi> adaylar(Long sirketId, IstisnaKurali kural) {
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural.getKosulJson());
        int gun = Math.min(365, Math.max(1, IstisnaSabitleri.kosulInt(kosul, "gun", 7)));
        BigDecimal tolerans = IstisnaSabitleri.kosulDecimal(kosul, "tolerans", new BigDecimal("0.01")).max(BigDecimal.ZERO);
        LocalDate bugun = LocalDate.now();
        LocalDate bas = bugun.minusDays(gun);
        List<KasaHareket> kasaHareketleri = kasaHareketRepo.findBySirketIdAndTarihBetween(sirketId, bas, bugun);
        List<BankaHareketi> bankaHareketleri = bankaHareketRepo.findBySirketIdAndTarihBetweenOrderByTarihAscIdAsc(sirketId, bas, bugun);
        List<KasaHareket> kasaAdaylar = new ArrayList<>();
        for (KasaHareket h : kasaHareketleri) if (kasaLegiMi(h)) kasaAdaylar.add(h);
        List<BankaHareketi> bankaAdaylar = new ArrayList<>();
        for (BankaHareketi h : bankaHareketleri) if (bankaLegiMi(h)) bankaAdaylar.add(h);

        Set<Long> eslesenKasa = new HashSet<>();
        Set<Long> eslesenBanka = new HashSet<>();
        for (KasaHareket k : kasaAdaylar) {
            for (BankaHareketi b : bankaAdaylar) {
                if (uyusuyor(k, b, tolerans)) {
                    eslesenKasa.add(k.getId());
                    eslesenBanka.add(b.getId());
                }
            }
        }

        List<IstisnaAdayi> sonuc = new ArrayList<>();
        for (KasaHareket k : kasaAdaylar) {
            if (eslesenKasa.contains(k.getId())) continue;
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("kasaHareketId", k.getId());
            kanit.put("kasaId", k.getKasa() != null ? k.getKasa().getId() : null);
            kanit.put("tur", k.getTur());
            kanit.put("tutar", k.getTutar());
            kanit.put("tarih", String.valueOf(k.getHareketTarihi()));
            kanit.put("aciklama", k.getAciklama());
            kanit.put("kaynakTip", k.getKaynakTip());
            kanit.put("neden", "Karsilik gelen banka hareketi bulunamadi veya tutar uyusmuyor");
            kanit.put("tespitTarihi", LocalDateTime.now().toString());
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("KASA_BANKA:KASA:" + k.getId())
                    .baslik("Kasa-banka hareketi uyusmuyor: Kasa hareketi #" + k.getId())
                    .aciklama("Kasa hareketi #" + k.getId() + " (" + k.getTur() + ", " + k.getTutar() + " TL, "
                            + k.getHareketTarihi() + ") icin banka tarafinda eslesen hareket yok.")
                    .kaynakTuru("KASA_HAREKETI").kaynakId(k.getId()).kaynakNo(String.valueOf(k.getId()))
                    .kanit(kanit).build());
        }
        for (BankaHareketi b : bankaAdaylar) {
            if (eslesenBanka.contains(b.getId())) continue;
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("bankaHareketiId", b.getId());
            kanit.put("bankaId", b.getBankaId());
            kanit.put("tarih", String.valueOf(b.getTarih()));
            kanit.put("borc", b.getBorc());
            kanit.put("alacak", b.getAlacak());
            kanit.put("aciklama", b.getAciklama());
            kanit.put("kaynakTip", b.getKaynakTip());
            kanit.put("neden", "Karsilik gelen kasa hareketi bulunamadi veya tutar uyusmuyor");
            kanit.put("tespitTarihi", LocalDateTime.now().toString());
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("KASA_BANKA:BANKA:" + b.getId())
                    .baslik("Kasa-banka hareketi uyusmuyor: Banka hareketi #" + b.getId())
                    .aciklama("Banka hareketi #" + b.getId() + " (" + b.getTarih() + ", borc " + b.getBorc()
                            + ", alacak " + b.getAlacak() + ") icin kasa tarafinda eslesen hareket yok.")
                    .kaynakTuru("BANKA_HAREKETI").kaynakId(b.getId()).kaynakNo(String.valueOf(b.getId()))
                    .kanit(kanit).build());
        }

        for (BankaEkstreSatiri s : ekstreSatiriRepo.findBySirketIdAndEslesmeDurumuAndTarihBefore(
                sirketId, "ESLESMEDI", bugun.minusDays(gun))) {
            Map<String, Object> kanit = new LinkedHashMap<>();
            kanit.put("ekstreSatiriId", s.getId());
            kanit.put("ekstreId", s.getEkstreId());
            kanit.put("bankaId", s.getBankaId());
            kanit.put("tarih", String.valueOf(s.getTarih()));
            kanit.put("borc", s.getBorc());
            kanit.put("alacak", s.getAlacak());
            kanit.put("aciklama", s.getAciklama());
            kanit.put("eslesmeDurumu", s.getEslesmeDurumu());
            kanit.put("tespitTarihi", LocalDateTime.now().toString());
            BigDecimal tutar = (s.getBorc() != null ? s.getBorc() : BigDecimal.ZERO)
                    .add(s.getAlacak() != null ? s.getAlacak() : BigDecimal.ZERO);
            sonuc.add(IstisnaAdayi.builder()
                    .kuralKodu(kod())
                    .olayAnahtari("KASA_BANKA:EKSTRE:" + s.getId())
                    .baslik("Banka ekstresinde eslesmemis satir: " + s.getTarih() + " / " + tutar + " TL")
                    .aciklama("Banka ekstresi #" + s.getEkstreId() + " satiri " + s.getTarih()
                            + " tarihinde " + gun + " gunden uzun suredir eslesmedi.")
                    .kaynakTuru("BANKA_EKSTRE_SATIRI").kaynakId(s.getId())
                    .kaynakNo("Ekstre #" + s.getEkstreId())
                    .kanit(kanit).build());
        }
        return sonuc;
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean kaynakDuzeldiMi(IstisnaKaydi vaka, IstisnaKurali kural) {
        if (vaka == null || vaka.getKaynakId() == null) return null;
        Map<String, Object> kosul = IstisnaSabitleri.jsonMap(objectMapper, kural != null ? kural.getKosulJson() : null);
        BigDecimal tolerans = IstisnaSabitleri.kosulDecimal(kosul, "tolerans", new BigDecimal("0.01")).max(BigDecimal.ZERO);
        Long sirketId = vaka.getSirketId();
        if ("KASA_HAREKETI".equals(vaka.getKaynakTuru())) {
            KasaHareket k = kasaHareketRepo.findById(vaka.getKaynakId()).orElse(null);
            if (k == null || k.getHareketTarihi() == null) return true;
            List<BankaHareketi> banka = bankaHareketRepo.findBySirketIdAndTarihBetweenOrderByTarihAscIdAsc(
                    sirketId, k.getHareketTarihi().minusDays(1), k.getHareketTarihi().plusDays(1));
            for (BankaHareketi b : banka) {
                if (bankaLegiMi(b) && uyusuyor(k, b, tolerans)) return true;
            }
            return false;
        }
        if ("BANKA_HAREKETI".equals(vaka.getKaynakTuru())) {
            BankaHareketi b = bankaHareketRepo.findById(vaka.getKaynakId()).orElse(null);
            if (b == null || b.getTarih() == null) return true;
            List<KasaHareket> kasa = kasaHareketRepo.findBySirketIdAndTarihBetween(
                    sirketId, b.getTarih().minusDays(1), b.getTarih().plusDays(1));
            for (KasaHareket k : kasa) {
                if (kasaLegiMi(k) && uyusuyor(k, b, tolerans)) return true;
            }
            return false;
        }
        if ("BANKA_EKSTRE_SATIRI".equals(vaka.getKaynakTuru())) {
            BankaEkstreSatiri s = ekstreSatiriRepo.findById(vaka.getKaynakId()).orElse(null);
            if (s == null) return true;
            return !"ESLESMEDI".equalsIgnoreCase(s.getEslesmeDurumu());
        }
        return null;
    }

    private boolean kasaLegiMi(KasaHareket h) {
        if (h == null) return false;
        if ("BANKA_TRANSFERI".equalsIgnoreCase(h.getKaynakTip())) return true;
        if (h.getKaynakTip() != null && !h.getKaynakTip().isBlank()) return false;
        String a = h.getAciklama() != null ? h.getAciklama().toLowerCase(Locale.ROOT) : "";
        return a.contains("bankaya aktar") || a.contains("bankadan aktar");
    }

    private boolean bankaLegiMi(BankaHareketi b) {
        if (b == null) return false;
        if ("KASA_TRANSFERI".equalsIgnoreCase(b.getKaynakTip())) return true;
        if (b.getKaynakTip() != null && !b.getKaynakTip().isBlank()) return false;
        String a = b.getAciklama() != null ? b.getAciklama().toLowerCase(Locale.ROOT) : "";
        return a.contains("kasadan aktar") || a.contains("kasaya aktar");
    }

    private boolean uyusuyor(KasaHareket k, BankaHareketi b, BigDecimal tolerans) {
        if (k == null || b == null) return false;
        if (k.getHareketTarihi() == null || b.getTarih() == null || !k.getHareketTarihi().equals(b.getTarih())) return false;
        BigDecimal tutar = k.getTutar() != null ? k.getTutar() : BigDecimal.ZERO;
        String tur = IstisnaSabitleri.normalize(k.getTur());
        BigDecimal bankaTutar;
        if ("GIDER".equals(tur)) {
            bankaTutar = b.getAlacak() != null ? b.getAlacak() : BigDecimal.ZERO;
        } else if ("GELIR".equals(tur)) {
            bankaTutar = b.getBorc() != null ? b.getBorc() : BigDecimal.ZERO;
        } else {
            BigDecimal alacak = b.getAlacak() != null ? b.getAlacak() : BigDecimal.ZERO;
            BigDecimal borc = b.getBorc() != null ? b.getBorc() : BigDecimal.ZERO;
            return esit(tutar, alacak, tolerans) || esit(tutar, borc, tolerans);
        }
        return esit(tutar, bankaTutar, tolerans);
    }

    private boolean esit(BigDecimal a, BigDecimal b, BigDecimal tolerans) {
        if (a == null || b == null) return false;
        BigDecimal t = tolerans != null ? tolerans.max(BigDecimal.ZERO) : BigDecimal.ZERO;
        return a.subtract(b).abs().compareTo(t) <= 0;
    }
}
