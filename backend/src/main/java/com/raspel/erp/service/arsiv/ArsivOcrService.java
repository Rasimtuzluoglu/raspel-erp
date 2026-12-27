package com.raspel.erp.service.arsiv;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.dto.finans.MasrafDTO;
import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.dto.ticaret.FaturaKalemDTO;
import com.raspel.erp.entity.arsiv.ArsivBelgeOcr;
import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.repository.arsiv.ArsivBelgeOcrRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.service.finans.MasrafService;
import com.raspel.erp.service.sistem.SohbetService;
import com.raspel.erp.service.ticaret.FaturaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class ArsivOcrService {

    private final ArsivService arsivService;
    private final ArsivBelgeOcrRepository ocrRepository;
    private final SohbetService sohbetService;
    private final MasrafService masrafService;
    private final FaturaService faturaService;
    private final CariHesapRepository cariHesapRepository;
    private final ObjectMapper objectMapper;

    private static final Set<String> GORSEL_MIME = Set.of("image/png", "image/jpeg", "image/webp");

    private record OcrKalem(String ad, BigDecimal adet, BigDecimal birimFiyat, BigDecimal kdv) {}

    // ==================================================================
    // OCR okuma
    // ==================================================================

    @Transactional
    public Map<String, Object> ocr(Long sirketId, Long kullaniciId, Long belgeId) {
        if (sirketId == null || kullaniciId == null) throw new BusinessException("Oturum bilgisi eksik");
        // Erisim/tenant kontrolu ve guncel surum dosyasi.
        ArsivService.DosyaCevap dosya = arsivService.dosyaGetir(sirketId, kullaniciId, belgeId,
                null, "OCR", true, null, null);
        String mime = dosya.contentType() != null ? dosya.contentType().trim().toLowerCase(Locale.ROOT) : "";
        if ("image/jpg".equals(mime)) mime = "image/jpeg";
        if (!GORSEL_MIME.contains(mime)) {
            throw new BusinessException("OCR yalnızca görsel belgelerde (PNG/JPG/WEBP) kullanılabilir");
        }
        String base64 = Base64.getEncoder().encodeToString(dosya.icerik());
        // AI yapilandirmasi yoksa gelen BusinessException mesaji aynen 400 olarak doner.
        String ham = sohbetService.aiOcrOku(base64, mime, sirketId, kullaniciId);

        ArsivBelgeOcr kayit = ocrRepository.findBySirketIdAndBelgeId(sirketId, belgeId)
                .orElseGet(() -> ArsivBelgeOcr.builder()
                        .sirketId(sirketId).belgeId(belgeId)
                        .olusturanKullaniciId(kullaniciId).build());
        if (kayit.getOlusturanKullaniciId() == null) kayit.setOlusturanKullaniciId(kullaniciId);
        kayit.setHamMetin(ham);
        kayit.setGuncellemeTarihi(LocalDateTime.now());

        try {
            String json = jsonBlokCikar(ham);
            if (json == null) throw new IllegalArgumentException("OCR yanıtında JSON bulunamadı");
            JsonNode node = objectMapper.readTree(json);
            if (node == null || !node.isObject()) throw new IllegalArgumentException("OCR yanıtı geçersiz JSON");

            String faturaNo = metin(node, "faturaNo", 80);
            LocalDate tarih = tarihOku(metin(node, "tarih", 80));
            String cari = metin(node, "cari", 255);
            BigDecimal genelToplam = sayi(node.get("genelToplam"));
            List<OcrKalem> kalemler = kalemlerOku(node.get("kalemler"));

            kayit.setDurum("OK");
            kayit.setFaturaNo(faturaNo);
            kayit.setTarih(tarih);
            kayit.setCariAdi(cari);
            kayit.setGenelToplam(genelToplam);
            kayit.setKalemlerJson(kalemlerJson(kalemler));
            kayit.setHataMesaji(null);
            kayit = ocrRepository.save(kayit);
            return ocrCevap(kayit, kalemler);
        } catch (Exception e) {
            String mesaj = e.getMessage() != null ? e.getMessage() : "OCR sonucu ayrıştırılamadı";
            log.warn("OCR sonucu ayrıştırılamadı (belge={}): {}", belgeId, mesaj);
            kayit.setDurum("HATA");
            kayit.setFaturaNo(null);
            kayit.setTarih(null);
            kayit.setCariAdi(null);
            kayit.setGenelToplam(null);
            kayit.setKalemlerJson(null);
            kayit.setHataMesaji(limit(mesaj, 500));
            kayit = ocrRepository.save(kayit);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("durum", "HATA");
            m.put("faturaNo", null);
            m.put("tarih", null);
            m.put("cari", null);
            m.put("genelToplam", null);
            m.put("kalemler", List.of());
            m.put("hataMesaji", kayit.getHataMesaji());
            m.put("guncellemeTarihi", kayit.getGuncellemeTarihi());
            return m;
        }
    }

    private Map<String, Object> ocrCevap(ArsivBelgeOcr kayit, List<OcrKalem> kalemler) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("durum", kayit.getDurum());
        m.put("faturaNo", kayit.getFaturaNo());
        m.put("tarih", kayit.getTarih());
        m.put("cari", kayit.getCariAdi());
        m.put("genelToplam", kayit.getGenelToplam());
        List<Map<String, Object>> kl = new ArrayList<>();
        for (OcrKalem k : kalemler) {
            Map<String, Object> km = new LinkedHashMap<>();
            km.put("ad", k.ad());
            km.put("adet", k.adet());
            km.put("birimFiyat", k.birimFiyat());
            km.put("kdv", k.kdv());
            kl.add(km);
        }
        m.put("kalemler", kl);
        m.put("hataMesaji", null);
        m.put("guncellemeTarihi", kayit.getGuncellemeTarihi());
        return m;
    }

    private String jsonBlokCikar(String ham) {
        if (ham == null) return null;
        String s = ham.trim();
        int bas = s.indexOf('{');
        int bit = s.lastIndexOf('}');
        if (bas < 0 || bit <= bas) return null;
        return s.substring(bas, bit + 1);
    }

    private String metin(JsonNode node, String alan, int max) {
        JsonNode n = node.get(alan);
        if (n == null || n.isNull()) return null;
        String s = n.asText("").trim();
        if (s.isEmpty()) return null;
        return limit(s, max);
    }

    private LocalDate tarihOku(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private BigDecimal sayi(JsonNode n) {
        if (n == null || n.isNull()) return null;
        try {
            if (n.isNumber()) return n.decimalValue();
            String s = n.asText("").trim();
            if (s.isEmpty()) return null;
            s = s.replaceAll("[^0-9,.-]", "");
            if (s.contains(",") && s.contains(".")) {
                if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
                    s = s.replace(".", "").replace(',', '.');
                } else {
                    s = s.replace(",", "");
                }
            } else if (s.contains(",")) {
                s = s.replace(',', '.');
            }
            if (s.isEmpty() || "-".equals(s) || ".".equals(s)) return null;
            return new BigDecimal(s);
        } catch (Exception e) {
            return null;
        }
    }

    private List<OcrKalem> kalemlerOku(JsonNode node) {
        List<OcrKalem> liste = new ArrayList<>();
        if (node == null || !node.isArray()) return liste;
        for (JsonNode k : node) {
            if (k == null || !k.isObject()) continue;
            String ad = k.hasNonNull("ad") ? limit(k.get("ad").asText("").trim(), 255) : null;
            if (ad != null && ad.isEmpty()) ad = null;
            liste.add(new OcrKalem(ad, sayi(k.get("adet")), sayi(k.get("birimFiyat")), sayi(k.get("kdv"))));
        }
        return liste;
    }

    private String kalemlerJson(List<OcrKalem> kalemler) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (OcrKalem k : kalemler) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ad", k.ad());
            m.put("adet", k.adet());
            m.put("birimFiyat", k.birimFiyat());
            m.put("kdv", k.kdv());
            out.add(m);
        }
        try {
            return objectMapper.writeValueAsString(out);
        } catch (Exception e) {
            return "[]";
        }
    }

    // ==================================================================
    // Taslak olusturma
    // ==================================================================

    @Transactional
    public Map<String, Object> taslak(Long sirketId, Long kullaniciId, Long belgeId, Map<String, Object> body) {
        if (sirketId == null || kullaniciId == null) throw new BusinessException("Oturum bilgisi eksik");
        // Tenant/kullanici erisim kontrolu (belge bu sirkette ve kullaniciya gorunur olmali).
        arsivService.belgeDetay(sirketId, kullaniciId, belgeId);

        Map<String, Object> b = body != null ? body : Map.of();
        String tur = b.get("tur") != null ? String.valueOf(b.get("tur")).trim().toUpperCase(Locale.ROOT) : "";
        if (!"MASRAF".equals(tur) && !"FATURA".equals(tur)) {
            throw new BusinessException("Geçersiz taslak türü (MASRAF veya FATURA olmalı)");
        }

        ArsivBelgeOcr ocr = ocrRepository.findBySirketIdAndBelgeId(sirketId, belgeId).orElse(null);
        if (ocr == null || !"OK".equals(ocr.getDurum())) {
            throw new BusinessException("Önce OCR ile okuyun");
        }
        List<OcrKalem> kalemler = kayitliKalemler(ocr);

        if ("MASRAF".equals(tur)) {
            return masrafTaslagi(sirketId, kullaniciId, belgeId, ocr, kalemler, b);
        }
        return faturaTaslagi(sirketId, kullaniciId, belgeId, ocr, kalemler, b);
    }

    private Map<String, Object> masrafTaslagi(Long sirketId, Long kullaniciId, Long belgeId,
                                               ArsivBelgeOcr ocr, List<OcrKalem> kalemler,
                                               Map<String, Object> b) {
        BigDecimal tutar = ocr.getGenelToplam();
        if (tutar == null || tutar.signum() <= 0) {
            tutar = kalemToplami(kalemler);
        }
        if (tutar == null || tutar.signum() <= 0) {
            throw new BusinessException("OCR tutarı bulunamadı");
        }
        String kategori = b.get("kategori") != null ? String.valueOf(b.get("kategori")).trim()
                : "";
        if (kategori.isEmpty()) kategori = "DIGER";
        kategori = kategori.toUpperCase(Locale.ROOT);

        String aciklama = aciklamaOlustur(ocr);
        Long cariId = null;
        if (b.get("cariId") != null) {
            try {
                cariId = Long.valueOf(String.valueOf(b.get("cariId")));
            } catch (Exception e) {
                throw new BusinessException("Cari hesap bulunamadı veya bu şirkete ait değil");
            }
            CariHesap cari = cariHesapRepository.findById(cariId).orElse(null);
            if (cari == null || !sirketId.equals(cari.getSirketId())) {
                throw new BusinessException("Cari hesap bulunamadı veya bu şirkete ait değil");
            }
        }

        MasrafDTO dto = MasrafDTO.builder()
                .tarih(ocr.getTarih() != null ? ocr.getTarih() : LocalDate.now())
                .tutar(tutar.setScale(2, RoundingMode.HALF_UP))
                .aciklama(limit(aciklama, 500))
                .kategori(kategori)
                .belgeNo(ocr.getFaturaNo())
                .cariHesapId(cariId)
                .build();
        MasrafDTO olusan = masrafService.olustur(dto, sirketId);
        if (olusan == null || olusan.getId() == null) {
            throw new BusinessException("Masraf taslağı oluşturulamadı");
        }
        baglantiDene(sirketId, kullaniciId, belgeId, "MASRAF", olusan.getId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tur", "MASRAF");
        m.put("id", olusan.getId());
        m.put("url", "/masraflar");
        m.put("mesaj", "Masraf taslağı oluşturuldu");
        return m;
    }

    private Map<String, Object> faturaTaslagi(Long sirketId, Long kullaniciId, Long belgeId,
                                               ArsivBelgeOcr ocr, List<OcrKalem> kalemler,
                                               Map<String, Object> b) {
        Long cariId = null;
        if (b.get("cariId") != null) {
            try {
                cariId = Long.valueOf(String.valueOf(b.get("cariId")));
            } catch (Exception ignored) { cariId = null; }
        }
        if (cariId == null) throw new BusinessException("Fatura taslağı için cari seçin");
        CariHesap cari = cariHesapRepository.findById(cariId).orElse(null);
        if (cari == null || !sirketId.equals(cari.getSirketId())) {
            throw new BusinessException("Fatura taslağı için cari seçin");
        }
        if (kalemler.isEmpty()) {
            throw new BusinessException("OCR kalemi bulunamadı");
        }
        List<FaturaKalemDTO> faturaKalemleri = new ArrayList<>();
        for (OcrKalem k : kalemler) {
            String aciklama = k.ad() != null && !k.ad().isBlank() ? k.ad() : "Kalem";
            BigDecimal adet = k.adet() != null && k.adet().signum() > 0 ? k.adet() : BigDecimal.ONE;
            BigDecimal birimFiyat = k.birimFiyat() != null && k.birimFiyat().signum() >= 0
                    ? k.birimFiyat() : BigDecimal.ZERO;
            BigDecimal kdv = k.kdv() != null ? k.kdv() : new BigDecimal("20");
            faturaKalemleri.add(FaturaKalemDTO.builder()
                    .aciklama(aciklama)
                    .adet(adet)
                    .birimFiyat(birimFiyat)
                    .kdvOrani(kdv)
                    .iskontoOrani(BigDecimal.ZERO)
                    .build());
        }
        String aciklama = "OCR: " + (ocr.getFaturaNo() != null && !ocr.getFaturaNo().isBlank()
                ? ocr.getFaturaNo() : "Fatura");
        FaturaDTO dto = FaturaDTO.builder()
                .cariHesapId(cariId)
                .tur("ALIS")
                .durum("TASLAK")
                .tarih(ocr.getTarih() != null ? ocr.getTarih() : LocalDate.now())
                .aciklama(aciklama)
                .paraBirimi("TRY")
                .kalemler(faturaKalemleri)
                .build();
        FaturaDTO olusan = faturaService.faturaOlustur(dto, sirketId, kullaniciId, "OCR");
        if (olusan == null || olusan.getId() == null) {
            throw new BusinessException("Fatura taslağı oluşturulamadı");
        }
        baglantiDene(sirketId, kullaniciId, belgeId, "FATURA", olusan.getId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tur", "FATURA");
        m.put("id", olusan.getId());
        m.put("url", "/faturalar/" + olusan.getId());
        m.put("mesaj", "Fatura taslağı oluşturuldu");
        return m;
    }

    private String aciklamaOlustur(ArsivBelgeOcr ocr) {
        String cari = ocr.getCariAdi() != null ? ocr.getCariAdi().trim() : "";
        String faturaNo = ocr.getFaturaNo() != null ? ocr.getFaturaNo().trim() : "";
        String icerik = (cari + " " + faturaNo).trim();
        return icerik.isEmpty() ? "OCR masraf taslağı" : "OCR: " + icerik;
    }

    private BigDecimal kalemToplami(List<OcrKalem> kalemler) {
        BigDecimal toplam = BigDecimal.ZERO;
        for (OcrKalem k : kalemler) {
            BigDecimal adet = k.adet() != null ? k.adet() : BigDecimal.ONE;
            BigDecimal birim = k.birimFiyat() != null ? k.birimFiyat() : BigDecimal.ZERO;
            BigDecimal kdv = k.kdv() != null ? k.kdv() : BigDecimal.ZERO;
            BigDecimal carpan = BigDecimal.ONE.add(kdv.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
            toplam = toplam.add(adet.multiply(birim).multiply(carpan));
        }
        return toplam;
    }

    private List<OcrKalem> kayitliKalemler(ArsivBelgeOcr ocr) {
        if (ocr.getKalemlerJson() == null || ocr.getKalemlerJson().isBlank()) return new ArrayList<>();
        try {
            JsonNode node = objectMapper.readTree(ocr.getKalemlerJson());
            return kalemlerOku(node);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private void baglantiDene(Long sirketId, Long kullaniciId, Long belgeId, String varlikTuru, Long varlikId) {
        try {
            arsivService.baglantiEkle(sirketId, kullaniciId, belgeId, varlikTuru, varlikId);
        } catch (Exception e) {
            log.warn("Belge bağlantısı eklenemedi (belge={}, tur={}, id={}): {}",
                    belgeId, varlikTuru, varlikId, e.getMessage());
        }
    }

    private static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
