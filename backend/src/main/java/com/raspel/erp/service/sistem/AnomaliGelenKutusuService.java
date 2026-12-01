package com.raspel.erp.service.sistem;

import com.raspel.erp.dto.sistem.AnomaliDTO;
import com.raspel.erp.dto.sistem.AnomaliOzetDTO;
import com.raspel.erp.dto.sistem.AnomaliSayfaDTO;
import com.raspel.erp.dto.sistem.AnomaliVakaDTO;
import com.raspel.erp.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Anomali gelen kutusu: filtre, ozet ve sayfalama. */
@Service
@RequiredArgsConstructor
public class AnomaliGelenKutusuService {

    private final AnomaliTespitEngine tespitEngine;
    private final AnomaliDurumService durumService;
    private final AnomaliAtamaService atamaService;

    @Transactional(readOnly = true)
    public List<AnomaliDTO> tumAnomaliler(Long sirketId) {
        List<AnomaliDTO> list = tespitEngine.anomalileriTara(sirketId);
        durumService.uygula(sirketId, list);
        atamaService.uygula(sirketId, list);
        return list;
    }

    public String etkinDurum(AnomaliDTO a) {
        if (a.getSnoozeUntil() != null && a.getSnoozeUntil().isAfter(LocalDateTime.now())) {
            return "ERTELENDI";
        }
        String durum = a.getDurum();
        return durum == null || durum.isBlank() || "ACIK".equals(durum) ? "ACIK" : durum;
    }

    @Transactional(readOnly = true)
    public AnomaliOzetDTO ozet(Long sirketId) {
        return ozetHesapla(tumAnomaliler(sirketId));
    }

    private AnomaliOzetDTO ozetHesapla(List<AnomaliDTO> list) {
        long acik = list.stream().filter(a -> "ACIK".equals(etkinDurum(a))).count();
        long incelendi = list.stream().filter(a -> "INCELENDI".equals(etkinDurum(a))).count();
        long gizlenen = list.stream().filter(a -> "YOK_SAYILDI".equals(etkinDurum(a))).count();
        long ertelenen = list.stream().filter(a -> "ERTELENDI".equals(etkinDurum(a))).count();
        long yuksek = list.stream()
                .filter(a -> "YUKSEK".equals(a.getSeviye()))
                .filter(a -> {
                    String d = etkinDurum(a);
                    return !"YOK_SAYILDI".equals(d) && !"ERTELENDI".equals(d);
                }).count();
        long atanmamis = list.stream()
                .filter(a -> a.getSorumluId() == null)
                .filter(a -> {
                    String d = etkinDurum(a);
                    return !"YOK_SAYILDI".equals(d) && !"ERTELENDI".equals(d);
                }).count();
        return AnomaliOzetDTO.builder()
                .toplam(list.size())
                .acik(acik)
                .yuksek(yuksek)
                .incelendi(incelendi)
                .gizlenen(gizlenen)
                .ertelenen(ertelenen)
                .atanmamis(atanmamis)
                .build();
    }

    @Transactional(readOnly = true)
    public List<AnomaliDTO> filtrele(Long sirketId, String durum, String seviye,
                                     String tur, String q, Long sorumluId) {
        return filtreleList(tumAnomaliler(sirketId), durum, seviye, tur, q, sorumluId);
    }

    private List<AnomaliDTO> filtreleList(List<AnomaliDTO> tum, String durum, String seviye,
                                          String tur, String q, Long sorumluId) {
        String d = durum == null || durum.isBlank() ? "AKTIF" : durum.trim().toUpperCase(java.util.Locale.ROOT);
        Set<String> seviyeler = ayir(seviye);
        String arama = q == null ? null : q.trim().toLowerCase(java.util.Locale.ROOT);
        return tum.stream()
                .filter(a -> durumUygun(a, d))
                .filter(a -> seviyeler.isEmpty() || seviyeler.contains(a.getSeviye()))
                .filter(a -> tur == null || tur.isBlank() || tur.equals(a.getTur()))
                .filter(a -> sorumluId == null
                        || (sorumluId == -1L && a.getSorumluId() == null)
                        || (sorumluId != -1L && sorumluId.equals(a.getSorumluId())))
                .filter(a -> arama == null || arama.isEmpty() || icerir(a.getBaslik(), arama)
                        || icerir(a.getAciklama(), arama)
                        || icerir(a.getOneri(), arama)
                        || icerir(a.getIlgiliKayitNo(), arama)
                        || icerir(a.getCariAd(), arama))
                .sorted(Comparator
                        .comparingInt((AnomaliDTO a) -> seviyeSirasi(a.getSeviye()))
                        .thenComparing(AnomaliDTO::getTespitTarihi,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Transactional(readOnly = true)
    public AnomaliSayfaDTO sayfa(Long sirketId, String durum, String seviye, String tur,
                                 String q, Long sorumluId, Integer page, Integer size) {
        List<AnomaliDTO> tum = tumAnomaliler(sirketId);
        List<AnomaliDTO> liste = filtreleList(tum, durum, seviye, tur, q, sorumluId);
        int p = page == null || page < 0 ? 0 : page;
        int s = size == null ? 20 : Math.max(1, Math.min(size, 100));
        int toplam = liste.size();
        int bas = Math.min(p * s, toplam);
        int bit = Math.min(bas + s, toplam);
        return AnomaliSayfaDTO.builder()
                .content(liste.subList(bas, bit))
                .totalElements(toplam)
                .page(p)
                .size(s)
                .totalPages((int) Math.ceil(toplam / (double) s))
                .ozet(ozetHesapla(tum))
                .build();
    }

    @Transactional(readOnly = true)
    public AnomaliVakaDTO vaka(Long sirketId, String tur, Long cariId) {
        String normalize = tur == null ? "" : tur.trim().toUpperCase(Locale.ROOT);
        if (normalize.isEmpty()) {
            throw new BusinessException("Anomali türü zorunludur.");
        }
        List<AnomaliDTO> uyeler = tumAnomaliler(sirketId).stream()
                .filter(a -> normalize.equals(String.valueOf(a.getTur()).toUpperCase(Locale.ROOT)))
                .filter(a -> Objects.equals(a.getCariId(), cariId))
                .sorted(Comparator.comparing(
                        AnomaliDTO::getTespitTarihi,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        BigDecimal toplamTutar = uyeler.stream()
                .map(AnomaliDTO::getTutar)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        String cariAd = uyeler.stream()
                .map(AnomaliDTO::getCariAd)
                .filter(ad -> ad != null && !ad.isBlank())
                .findFirst()
                .orElse(null);

        return AnomaliVakaDTO.builder()
                .tur(normalize)
                .cariId(cariId)
                .cariAd(cariAd)
                .adet(uyeler.size())
                .toplamTutar(toplamTutar)
                .acik(sayi(uyeler, "ACIK"))
                .incelendi(sayi(uyeler, "INCELENDI"))
                .yokSayildi(sayi(uyeler, "YOK_SAYILDI"))
                .ertelenen(sayi(uyeler, "ERTELENDI"))
                .uyeler(uyeler)
                .build();
    }

    private int sayi(List<AnomaliDTO> uyeler, String durum) {
        return (int) uyeler.stream().filter(a -> durum.equals(etkinDurum(a))).count();
    }

    private boolean durumUygun(AnomaliDTO a, String filtre) {
        String d = etkinDurum(a);
        if ("TUMU".equals(filtre)) return true;
        if ("AKTIF".equals(filtre)) return "ACIK".equals(d) || "INCELENDI".equals(d);
        return filtre.equals(d);
    }

    private Set<String> ayir(String deger) {
        if (deger == null || deger.isBlank()) return Set.of();
        return java.util.Arrays.stream(deger.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.toUpperCase(java.util.Locale.ROOT))
                .collect(Collectors.toSet());
    }

    private boolean icerir(String deger, String arama) {
        return deger != null && deger.toLowerCase(java.util.Locale.ROOT).contains(arama);
    }

    private int seviyeSirasi(String seviye) {
        if ("YUKSEK".equals(seviye)) return 0;
        if ("ORTA".equals(seviye)) return 1;
        if ("DUSUK".equals(seviye)) return 2;
        return 3;
    }
}
