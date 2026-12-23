package com.raspel.erp.service.ticaret;

import com.raspel.erp.dto.ticaret.CrmAnketCevapDTO;
import com.raspel.erp.dto.ticaret.CrmAnketDTO;
import com.raspel.erp.dto.ticaret.CrmAnketDavetiDTO;
import com.raspel.erp.dto.ticaret.CrmAnketPublicDTO;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.ticaret.CrmAnket;
import com.raspel.erp.entity.ticaret.CrmAnketCevap;
import com.raspel.erp.entity.ticaret.CrmAnketDaveti;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.repository.ticaret.CrmAnketCevapRepository;
import com.raspel.erp.repository.ticaret.CrmAnketDavetiRepository;
import com.raspel.erp.repository.ticaret.CrmAnketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Memnuniyet anketi sablonlari, tokenli davet linki ve public cevap akisi. */
@Service
@RequiredArgsConstructor
public class CrmAnketService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int DAVET_GECERLILIK_GUN = 14;

    private final CrmAnketRepository anketRepository;
    private final CrmAnketDavetiRepository davetiRepository;
    private final CrmAnketCevapRepository cevapRepository;
    private final CariHesapRepository cariHesapRepository;

    @Transactional(readOnly = true)
    public List<CrmAnketDTO> anketler(Long sirketId) {
        return anketRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId).stream()
                .map(this::anketDTO).toList();
    }

    @Transactional
    public CrmAnketDTO anketOlustur(Long sirketId, CrmAnketDTO dto, Long kullaniciId) {
        if (dto == null || dto.getBaslik() == null || dto.getBaslik().isBlank()) {
            throw new BusinessException("Anket basligi zorunludur");
        }
        if (dto.getBaslik().trim().length() > 200) throw new BusinessException("Anket basligi en fazla 200 karakter olabilir");
        String tur = dto.getTur() == null || dto.getTur().isBlank() ? "NPS" : dto.getTur().trim().toUpperCase();
        if (!List.of("NPS", "CSAT").contains(tur)) throw new BusinessException("Gecersiz anket turu: " + dto.getTur());
        CrmAnket anket = anketRepository.save(CrmAnket.builder()
                .sirketId(sirketId).baslik(dto.getBaslik().trim()).aciklama(dto.getAciklama())
                .tur(tur).aktif(dto.getAktif() == null || dto.getAktif())
                .olusturanKullaniciId(kullaniciId).build());
        return anketDTO(anket);
    }

    @Transactional
    public CrmAnketDTO anketGuncelle(Long sirketId, Long id, CrmAnketDTO dto) {
        CrmAnket anket = anketBul(sirketId, id);
        if (dto != null) {
            if (dto.getBaslik() != null) {
                if (dto.getBaslik().isBlank()) throw new BusinessException("Anket basligi bos olamaz");
                anket.setBaslik(dto.getBaslik().trim());
            }
            if (dto.getAciklama() != null) anket.setAciklama(dto.getAciklama());
            if (dto.getTur() != null) {
                String tur = dto.getTur().trim().toUpperCase();
                if (!List.of("NPS", "CSAT").contains(tur)) throw new BusinessException("Gecersiz anket turu: " + dto.getTur());
                anket.setTur(tur);
            }
            if (dto.getAktif() != null) anket.setAktif(dto.getAktif());
        }
        return anketDTO(anketRepository.save(anket));
    }

    @Transactional
    public void anketSil(Long sirketId, Long id) {
        CrmAnket anket = anketBul(sirketId, id);
        if (cevapRepository.countByAnketId(id) > 0) {
            throw new BusinessException("Cevaplari olan anket silinemez; pasife alabilirsiniz");
        }
        anketRepository.delete(anket);
    }

    @Transactional
    public CrmAnketDavetiDTO davetOlustur(Long sirketId, Long anketId, Long cariHesapId, Long kullaniciId) {
        CrmAnket anket = anketBul(sirketId, anketId);
        if (!Boolean.TRUE.equals(anket.getAktif())) throw new BusinessException("Pasif anket icin link olusturulamaz");
        CariHesap cari = cariHesapId != null ? cariHesapRepository.findById(cariHesapId).orElse(null) : null;
        if (cari == null || !sirketId.equals(cari.getSirketId())) {
            throw new BusinessException("Musteri bulunamadi veya bu sirkete ait degil");
        }
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        LocalDateTime now = LocalDateTime.now();
        CrmAnketDaveti davet = davetiRepository.save(CrmAnketDaveti.builder()
                .sirketId(sirketId).anketId(anket.getId()).cariHesapId(cari.getId())
                .tokenHash(hash(rawToken)).durum("OLUSTURULDU")
                .sonGecerlilikTarihi(now.plusDays(DAVET_GECERLILIK_GUN))
                .olusturanKullaniciId(kullaniciId).build());
        return davetDTO(davet, anket, cari, rawToken);
    }

    @Transactional(readOnly = true)
    public List<CrmAnketCevapDTO> cevaplar(Long sirketId, Long cariId, Integer limit) {
        int boyut = limit == null || limit <= 0 ? 100 : Math.min(limit, 500);
        List<CrmAnketCevap> liste = cariId != null
                ? cevapRepository.findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(sirketId, cariId)
                : cevapRepository.findBySirketIdOrderByOlusturmaTarihiDesc(sirketId);
        return cevapDTOleri(liste, boyut);
    }

    private List<CrmAnketCevapDTO> cevapDTOleri(List<CrmAnketCevap> liste, int limit) {
        if (liste == null || liste.isEmpty()) return List.of();
        List<CrmAnketCevap> sinirli = liste.size() > limit ? liste.subList(0, limit) : liste;
        Set<Long> anketIdleri = new HashSet<>();
        Set<Long> cariIdleri = new HashSet<>();
        for (CrmAnketCevap c : sinirli) {
            anketIdleri.add(c.getAnketId());
            if (c.getCariHesapId() != null) cariIdleri.add(c.getCariHesapId());
        }
        Map<Long, CrmAnket> anketler = new HashMap<>();
        for (CrmAnket a : anketRepository.findAllById(anketIdleri)) anketler.put(a.getId(), a);
        Map<Long, String> cariAdlari = new HashMap<>();
        for (CariHesap c : cariHesapRepository.findAllById(cariIdleri)) cariAdlari.put(c.getId(), c.getAd());
        List<CrmAnketCevapDTO> sonuc = new ArrayList<>();
        for (CrmAnketCevap c : sinirli) {
            CrmAnket a = anketler.get(c.getAnketId());
            sonuc.add(CrmAnketCevapDTO.builder()
                    .id(c.getId()).anketId(c.getAnketId())
                    .anketBaslik(a != null ? a.getBaslik() : null)
                    .anketTur(a != null ? a.getTur() : null)
                    .cariHesapId(c.getCariHesapId())
                    .cariHesapAd(c.getCariHesapId() != null ? cariAdlari.get(c.getCariHesapId()) : null)
                    .puan(c.getPuan()).yorum(c.getYorum()).olusturmaTarihi(c.getOlusturmaTarihi())
                    .build());
        }
        return sonuc;
    }

    // ---------------- Public anket ----------------

    @Transactional(readOnly = true)
    public CrmAnketPublicDTO publicAnket(String rawToken) {
        CrmAnketDaveti davet = davetBul(rawToken);
        CrmAnket anket = anketRepository.findById(davet.getAnketId()).orElse(null);
        if (anket == null || !Boolean.TRUE.equals(anket.getAktif())) {
            return CrmAnketPublicDTO.builder()
                    .baslik(anket != null ? anket.getBaslik() : "")
                    .aciklama(anket != null ? anket.getAciklama() : null)
                    .tur(anket != null ? anket.getTur() : "NPS")
                    .durum("GECERSIZ")
                    .zatenCevaplandi(false)
                    .build();
        }
        boolean tamamlandi = "TAMAMLANDI".equals(davet.getDurum())
                || cevapRepository.findByDavetId(davet.getId()).isPresent();
        boolean suresiDolmus = davet.getSonGecerlilikTarihi() != null
                && LocalDateTime.now().isAfter(davet.getSonGecerlilikTarihi());
        String durum = tamamlandi ? "TAMAMLANDI" : suresiDolmus ? "GECERSIZ" : "AKTIF";
        return CrmAnketPublicDTO.builder()
                .baslik(anket.getBaslik())
                .aciklama(anket.getAciklama())
                .tur(anket.getTur())
                .durum(durum)
                .zatenCevaplandi(tamamlandi)
                .build();
    }

    @Transactional
    public Map<String, Object> publicCevapla(String rawToken, Integer puan, String yorum) {
        CrmAnketDaveti davet = davetBul(rawToken);
        CrmAnket anket = anketRepository.findById(davet.getAnketId())
                .orElseThrow(() -> new BusinessException("Anket bulunamadi"));
        if (!Boolean.TRUE.equals(anket.getAktif())) throw new BusinessException("Bu anket su anda aktif degil");
        if ("TAMAMLANDI".equals(davet.getDurum()) || cevapRepository.findByDavetId(davet.getId()).isPresent()) {
            throw new BusinessException("Bu anket zaten cevaplandirilmis");
        }
        if (davet.getSonGecerlilikTarihi() != null && LocalDateTime.now().isAfter(davet.getSonGecerlilikTarihi())) {
            throw new BusinessException("Anket baglantisinin suresi dolmus");
        }
        if (puan == null) throw new BusinessException("Puan zorunludur");
        if ("NPS".equalsIgnoreCase(anket.getTur())) {
            if (puan < 0 || puan > 10) throw new BusinessException("NPS puani 0-10 arasinda olmalidir");
        } else {
            if (puan < 1 || puan > 5) throw new BusinessException("CSAT puani 1-5 arasinda olmalidir");
        }
        String not = yorum == null ? null : yorum.trim();
        if (not != null && not.length() > 2000) throw new BusinessException("Yorum en fazla 2000 karakter olabilir");
        cevapRepository.save(CrmAnketCevap.builder()
                .sirketId(davet.getSirketId()).anketId(anket.getId()).davetId(davet.getId())
                .cariHesapId(davet.getCariHesapId()).puan(puan).yorum(not).build());
        davet.setDurum("TAMAMLANDI");
        davet.setTamamlanmaTarihi(LocalDateTime.now());
        davetiRepository.save(davet);
        return Map.of("basarili", true);
    }

    private CrmAnketDaveti davetBul(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) throw new BusinessException("Gecersiz anket baglantisi");
        return davetiRepository.findByTokenHash(hash(rawToken.trim()))
                .orElseThrow(() -> new BusinessException("Gecersiz anket baglantisi"));
    }

    private CrmAnket anketBul(Long sirketId, Long id) {
        CrmAnket anket = anketRepository.findByIdAndSirketId(id, sirketId)
                .orElseThrow(() -> new ResourceNotFoundException("Anket", id));
        return anket;
    }

    private CrmAnketDTO anketDTO(CrmAnket a) {
        return CrmAnketDTO.builder()
                .id(a.getId()).baslik(a.getBaslik()).aciklama(a.getAciklama())
                .tur(a.getTur()).aktif(a.getAktif()).olusturmaTarihi(a.getOlusturmaTarihi())
                .build();
    }

    private CrmAnketDavetiDTO davetDTO(CrmAnketDaveti d, CrmAnket anket, CariHesap cari, String rawToken) {
        return CrmAnketDavetiDTO.builder()
                .id(d.getId()).anketId(anket.getId()).anketBaslik(anket.getBaslik()).anketTur(anket.getTur())
                .cariHesapId(cari != null ? cari.getId() : null).cariHesapAd(cari != null ? cari.getAd() : null)
                .url("/anket/" + rawToken).token(rawToken).durum(d.getDurum())
                .olusturmaTarihi(d.getOlusturmaTarihi()).sonGecerlilikTarihi(d.getSonGecerlilikTarihi())
                .tamamlanmaTarihi(d.getTamamlanmaTarihi()).build();
    }

    private String hash(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] ozet = md.digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(ozet.length * 2);
            for (byte b : ozet) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Token ozetlenemedi", e);
        }
    }
}
