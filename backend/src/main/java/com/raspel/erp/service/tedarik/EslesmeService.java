package com.raspel.erp.service.tedarik;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import com.raspel.erp.entity.ticaret.SatinalmaSiparisKalem;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisKalemRepository;
import com.raspel.erp.repository.ticaret.SatinalmaSiparisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 3'lu eslesme: satinalma siparisi <-> teslim alinan miktar <-> ALIS faturasi. */
@Service
@RequiredArgsConstructor
public class EslesmeService {

    private final SatinalmaSiparisRepository siparisRepo;
    private final SatinalmaSiparisKalemRepository siparisKalemRepo;
    private final FaturaRepository faturaRepo;
    private final CariHesapRepository cariRepo;

    @Transactional(readOnly = true)
    public Map<String, Object> ozet(Long sirketId) {
        List<Map<String, Object>> satirlar = tumSatirlar(sirketId, null);
        long bekliyor = 0, kismi = 0, eslesti = 0, farkli = 0;
        for (Map<String, Object> m : satirlar) {
            String d = String.valueOf(m.get("durum"));
            switch (d) {
                case "BEKLIYOR" -> bekliyor++;
                case "KISMI" -> kismi++;
                case "ESLESTI" -> eslesti++;
                case "FARKLI" -> farkli++;
                default -> { }
            }
        }
        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("bekliyor", bekliyor);
        sonuc.put("kismi", kismi);
        sonuc.put("eslesti", eslesti);
        sonuc.put("farkli", farkli);
        sonuc.put("toplam", (long) satirlar.size());
        return sonuc;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> eslesme(Long sirketId, String durum, String q, int sayfa, int boyut) {
        int s = sayfa < 0 ? 0 : sayfa;
        int b = boyut <= 0 ? 20 : Math.min(boyut, 200);
        String durumNorm = durum == null ? "" : durum.trim().toUpperCase(Locale.ROOT);
        List<Map<String, Object>> tumu = tumSatirlar(sirketId, q);
        List<Map<String, Object>> filtrelenmis = new ArrayList<>();
        for (Map<String, Object> m : tumu) {
            if (!durumNorm.isBlank() && !durumNorm.equals(m.get("durum"))) continue;
            filtrelenmis.add(m);
        }
        int bas = Math.min(s * b, filtrelenmis.size());
        int bit = Math.min(bas + b, filtrelenmis.size());
        List<Map<String, Object>> icerik = filtrelenmis.subList(bas, bit);
        return new PageImpl<>(new ArrayList<>(icerik), PageRequest.of(s, b), filtrelenmis.size());
    }

    private List<Map<String, Object>> tumSatirlar(Long sirketId, String q) {
        if (sirketId == null) throw new BusinessException("Sirket baglami zorunludur");
        List<SatinalmaSiparis> siparisler = siparisRepo
                .findBySirketIdAndDurumNotOrderByTarihDescIdDesc(sirketId, "IPTAL");
        if (siparisler.isEmpty()) return List.of();

        List<Long> ids = siparisler.stream().map(SatinalmaSiparis::getId).toList();
        Map<Long, List<SatinalmaSiparisKalem>> kalemMap = new HashMap<>();
        for (SatinalmaSiparisKalem k : siparisKalemRepo.findBySiparisIdIn(ids)) {
            kalemMap.computeIfAbsent(k.getSiparisId(), x -> new ArrayList<>()).add(k);
        }
        Map<Long, List<Fatura>> faturaMap = new HashMap<>();
        for (Fatura f : faturaRepo.eslesmeFaturalari(sirketId, ids,
                Fatura.FaturaTur.ALIS, Fatura.FaturaDurum.IPTAL)) {
            faturaMap.computeIfAbsent(f.getSatinalmaSiparisId(), x -> new ArrayList<>()).add(f);
        }
        Set<Long> cariIds = new HashSet<>();
        for (SatinalmaSiparis sp : siparisler) {
            if (sp.getCariHesapId() != null) cariIds.add(sp.getCariHesapId());
        }
        Map<Long, String> cariAdlar = new HashMap<>();
        if (!cariIds.isEmpty()) {
            for (CariHesap c : cariRepo.findAllById(cariIds)) cariAdlar.put(c.getId(), c.getAd());
        }
        String arama = q == null || q.trim().isEmpty() ? null : q.trim().toLowerCase(Locale.ROOT);

        List<Map<String, Object>> sonuc = new ArrayList<>();
        for (SatinalmaSiparis sp : siparisler) {
            String cariAd = cariAdlar.get(sp.getCariHesapId());
            if (arama != null) {
                boolean eslesti = (sp.getSiparisNo() != null && sp.getSiparisNo().toLowerCase(Locale.ROOT).contains(arama))
                        || (cariAd != null && cariAd.toLowerCase(Locale.ROOT).contains(arama));
                if (!eslesti) continue;
            }
            List<SatinalmaSiparisKalem> kalemler = kalemMap.getOrDefault(sp.getId(), List.of());
            BigDecimal teslimTutar = BigDecimal.ZERO;
            boolean hepsiTeslim = !kalemler.isEmpty();
            boolean herhangiTeslim = false;
            for (SatinalmaSiparisKalem k : kalemler) {
                BigDecimal teslim = k.getTeslimAlinanMiktar() != null ? k.getTeslimAlinanMiktar() : BigDecimal.ZERO;
                BigDecimal birimFiyat = k.getBirimFiyat() != null ? k.getBirimFiyat() : BigDecimal.ZERO;
                teslimTutar = teslimTutar.add(birimFiyat.multiply(teslim));
                if (teslim.signum() > 0) herhangiTeslim = true;
                BigDecimal miktar = k.getMiktar() != null ? k.getMiktar() : BigDecimal.ZERO;
                if (teslim.compareTo(miktar) < 0) hepsiTeslim = false;
            }
            teslimTutar = teslimTutar.setScale(2, RoundingMode.HALF_UP);
            String teslimDurumu;
            if (hepsiTeslim) teslimDurumu = "TAM";
            else if (herhangiTeslim) teslimDurumu = "KISMI";
            else teslimDurumu = "YOK";

            BigDecimal siparisTutar = sp.getGenelToplam();
            if (siparisTutar == null) {
                BigDecimal toplam = BigDecimal.ZERO;
                for (SatinalmaSiparisKalem k : kalemler) {
                    if (k.getTutar() != null) toplam = toplam.add(k.getTutar());
                    else {
                        BigDecimal miktar = k.getMiktar() != null ? k.getMiktar() : BigDecimal.ZERO;
                        BigDecimal bf = k.getBirimFiyat() != null ? k.getBirimFiyat() : BigDecimal.ZERO;
                        toplam = toplam.add(miktar.multiply(bf));
                    }
                }
                siparisTutar = toplam;
            }
            siparisTutar = siparisTutar.setScale(2, RoundingMode.HALF_UP);

            List<Fatura> faturalar = faturaMap.getOrDefault(sp.getId(), List.of());
            BigDecimal faturaTutar = BigDecimal.ZERO;
            List<Map<String, Object>> faturaListesi = new ArrayList<>();
            for (Fatura f : faturalar) {
                BigDecimal gt = f.getGenelToplam() != null ? f.getGenelToplam() : BigDecimal.ZERO;
                faturaTutar = faturaTutar.add(gt);
                Map<String, Object> fm = new LinkedHashMap<>();
                fm.put("id", f.getId());
                fm.put("faturaNumarasi", f.getFaturaNumarasi());
                fm.put("tarih", f.getTarih());
                fm.put("genelToplam", gt);
                faturaListesi.add(fm);
            }
            faturaTutar = faturaTutar.setScale(2, RoundingMode.HALF_UP);
            BigDecimal fark = faturaTutar.subtract(siparisTutar).setScale(2, RoundingMode.HALF_UP);
            int faturaSayisi = faturalar.size();

            String durum;
            if (faturaSayisi == 0 && "YOK".equals(teslimDurumu)) {
                durum = "BEKLIYOR";
            } else if (faturaSayisi == 0 || !"TAM".equals(teslimDurumu)) {
                durum = "KISMI";
            } else {
                BigDecimal yuzdeTolerans = siparisTutar.multiply(new BigDecimal("0.01"));
                BigDecimal tolerans = yuzdeTolerans.max(new BigDecimal("1.00"));
                durum = fark.abs().compareTo(tolerans) <= 0 ? "ESLESTI" : "FARKLI";
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("siparisId", sp.getId());
            m.put("siparisNo", sp.getSiparisNo());
            m.put("cariId", sp.getCariHesapId());
            m.put("cariAd", cariAd);
            m.put("siparisTarihi", sp.getTarih());
            m.put("beklenenTeslimTarihi", sp.getBeklenenTeslimTarihi());
            m.put("siparisTutar", siparisTutar);
            m.put("teslimTutar", teslimTutar);
            m.put("teslimDurumu", teslimDurumu);
            m.put("faturaTutar", faturaTutar);
            m.put("faturaSayisi", faturaSayisi);
            m.put("faturalar", faturaListesi);
            m.put("fark", fark);
            m.put("durum", durum);
            sonuc.add(m);
        }
        return sonuc;
    }
}
