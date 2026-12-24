package com.raspel.erp.service.finans;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.dto.finans.BankaHareketiDTO;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.finans.BankaHareketi;
import com.raspel.erp.exception.BusinessException;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.finans.BankaHareketiRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.raspel.erp.entity.finans.Banka;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class BankaMutabakatService {

    private final BankaHareketiRepository bankaHareketiRepository;
    private final FaturaRepository faturaRepository;
    private final TenantChecker tenantChecker;
    private final com.raspel.erp.repository.finans.BankaRepository bankaRepository;
    private final com.raspel.erp.service.finans.HareketService hareketService;
    private final com.raspel.erp.service.sistem.DashboardYayinService dashboardYayinService;

    private static final DateTimeFormatter[] TARIH_FORMATLARI = {
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("d.M.yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
    };

    public List<BankaHareketiDTO> listele(Long bankaId, Long sirketId) {
        bankaDogrula(bankaId);
        List<BankaHareketi> hareketler = bankaHareketiRepository.findByBankaIdOrderByTarihDesc(bankaId).stream()
                .filter(h -> sirketId == null || sirketId.equals(h.getSirketId()))
                .collect(Collectors.toList());
        return zenginlestir(hareketler, sirketId);
    }

    /** Opt-in sunucu taraflı sayfalama (page/size verildiğinde çağrılır). */
    public Page<BankaHareketiDTO> listele(Long bankaId, Long sirketId, Pageable pageable) {
        bankaDogrula(bankaId);
        Page<BankaHareketi> sayfa = sirketId == null
                ? bankaHareketiRepository.findByBankaId(bankaId, pageable)
                : bankaHareketiRepository.findByBankaIdAndSirketId(bankaId, sirketId, pageable);
        return new PageImpl<>(zenginlestir(sayfa.getContent(), sirketId), pageable, sayfa.getTotalElements());
    }

    /** Eşleşen fatura numaralarını ve açık fatura önerilerini toplu çözerek DTO'ya çevirir. */
    private List<BankaHareketiDTO> zenginlestir(List<BankaHareketi> hareketler, Long sirketId) {
        // N+1 önlemi: eşleşen fatura numaralarını tek sorguda topla
        Set<Long> faturaIds = hareketler.stream()
                .map(BankaHareketi::getEslesenFaturaId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> faturaNoMap = faturaIds.isEmpty() ? Map.of()
                : faturaRepository.findAllById(faturaIds).stream()
                        .filter(f -> sirketId == null || sirketId.equals(f.getSirketId()))
                        .collect(Collectors.toMap(Fatura::getId, Fatura::getFaturaNumarasi));

        // Eşleşmemiş hareketler için öneri skorları hesapla (yalnızca isteğin şirketi).
        // Satış (tahsilat) ve alış (ödeme) faturaları birlikte önerilir.
        List<Fatura> acikFaturalar = hareketler.stream().anyMatch(h -> !Boolean.TRUE.equals(h.getEslestirildi()))
                && sirketId != null
                ? faturaRepository.findBySirketIdAndDurumNotAndOdemeDurumuNotIn(
                        sirketId, Fatura.FaturaDurum.IPTAL, List.of("ODENDI", "IPTAL")).stream()
                        .filter(this::faturaEslesmeyeUygun)
                        .collect(Collectors.toList())
                : List.of();

        return hareketler.stream()
                .map(h -> entityToDTO(h, faturaNoMap, acikFaturalar))
                .collect(Collectors.toList());
    }

    /** Bankanın var olduğunu ve isteğin şirketine ait olduğunu doğrular. */
    private Banka bankaDogrula(Long bankaId) {
        Banka banka = bankaRepository.findById(bankaId)
                .orElseThrow(() -> new ResourceNotFoundException("Banka", bankaId));
        tenantChecker.check(banka.getSirketId(), "Banka");
        return banka;
    }

    public int yukle(Long bankaId, MultipartFile dosya, Long sirketId) {
        if (dosya == null || dosya.isEmpty()) throw new BusinessException("Dosya boş olamaz");
        bankaDogrula(bankaId);
        List<String[]> satirlar = parseDosya(dosya);
        if (satirlar.isEmpty()) throw new BusinessException("Dosyadan satır okunamadı");

        List<BankaHareketi> kayitlar = new ArrayList<>();
        for (String[] s : satirlar) {
            try {
                kayitlar.add(satirToHareket(s, bankaId, sirketId));
            } catch (Exception e) {
                log.warn("Satır atlandı ({}): {}", String.join(";", s), e.getMessage());
            }
        }
        if (kayitlar.isEmpty()) {
            throw new BusinessException("Dosyadan geçerli hareket satırı okunamadı");
        }
        List<BankaHareketi> kaydedilen = bankaHareketiRepository.saveAll(kayitlar);
        otomatikEslestir(bankaId, sirketId);
        dashboardYayinService.yayinla(sirketId, "BANKA",
                "Banka hareketi yüklendi: " + kaydedilen.size() + " kayıt");
        log.info("Banka mutabakat yüklemesi tamamlandı - Banka: {}, Kayıt: {}", bankaId, kaydedilen.size());
        return kaydedilen.size();
    }

    public List<BankaHareketiDTO> otomatikEslestir(Long bankaId, Long sirketId) {
        bankaDogrula(bankaId);
        List<BankaHareketi> eslesmesiz = bankaHareketiRepository.findByBankaIdAndEslestirildiFalse(bankaId).stream()
                .filter(h -> sirketId == null || sirketId.equals(h.getSirketId()))
                .collect(Collectors.toList());
        List<Fatura> faturalar = sirketId != null
                ? faturaRepository.findBySirketIdAndDurumNotAndOdemeDurumuNotIn(sirketId, Fatura.FaturaDurum.IPTAL, List.of("ODENDI"))
                .stream().filter(this::faturaEslesmeyeUygun).collect(Collectors.toList())
                : List.of();

        // Aynı fatura birden fazla banka hareketiyle eşleşemez: daha önce
        // eşleşmiş faturaları ve bu turda kullanılanları takip et.
        Set<Long> kullanilanFaturaIdleri = new HashSet<>();
        if (sirketId != null) {
            for (BankaHareketi eslesen : bankaHareketiRepository
                    .findBySirketIdAndEslestirildiTrueAndEslesenFaturaIdIsNotNull(sirketId)) {
                if (eslesen.getEslesenFaturaId() != null) kullanilanFaturaIdleri.add(eslesen.getEslesenFaturaId());
            }
        }

        // Tutar + yön (SATIS: banka girişi/alacak, ALIS: banka çıkışı/borç)
        // indeksiyle O(N) eşleşme; kayıt başına save yerine tek saveAll.
        Map<String, List<Fatura>> tutarIndeks = faturalar.stream()
                .filter(f -> f.getTarih() != null && f.getTur() != null)
                .collect(Collectors.groupingBy(f -> f.getTur().name() + "|" + tutarAnahtari(faturaAcikTutar(f))));

        List<BankaHareketi> degisenler = new ArrayList<>();
        for (BankaHareketi h : eslesmesiz) {
            if (h.getTarih() == null) continue;
            HareketYonu yon = hareketYonu(h, false);
            if (yon == null) continue;
            List<Fatura> adaylar = tutarIndeks.get(yon.beklenenTur().name() + "|" + tutarAnahtari(yon.tutar()));
            if (adaylar == null) continue;
            Fatura enYakin = null;
            long enKucukFark = Long.MAX_VALUE;
            for (Fatura f : adaylar) {
                if (f.getId() == null || kullanilanFaturaIdleri.contains(f.getId())) continue;
                long fark = Math.abs(f.getTarih().toEpochDay() - h.getTarih().toEpochDay());
                if (fark <= 3 && fark < enKucukFark) {
                    enKucukFark = fark;
                    enYakin = f;
                }
            }
            if (enYakin != null) {
                eslesmeyiUygula(h, enYakin, yon);
                kullanilanFaturaIdleri.add(enYakin.getId());
                degisenler.add(h);
            }
        }
        if (!degisenler.isEmpty()) {
            bankaHareketiRepository.saveAll(degisenler);
        }
        return listele(bankaId, sirketId);
    }

    /** Tutar karsilastirmasi icin olcek-bagimsiz anahtar (100, 100.00 ve 1E+2 esit). */
    private static String tutarAnahtari(BigDecimal tutar) {
        if (tutar == null) return "null";
        return tutar.stripTrailingZeros().toPlainString();
    }

    public BankaHareketiDTO eslestir(Long hareketId, Long faturaId) {
        BankaHareketi h = bankaHareketiRepository.findById(hareketId)
                .orElseThrow(() -> new ResourceNotFoundException("Banka hareketi", hareketId));
        tenantChecker.check(h.getSirketId(), "Banka hareketi");
        Fatura fatura = faturaRepository.findById(faturaId)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura", faturaId));
        // Güvenlik: yalnızca aynı şirkete ait fatura ile eşleştirilebilir.
        if (h.getSirketId() == null || !h.getSirketId().equals(fatura.getSirketId())) {
            throw new ResourceNotFoundException("Fatura bu sirkete ait degil");
        }
        if (Boolean.TRUE.equals(h.getEslestirildi())) {
            throw new BusinessException("Bu banka hareketi zaten eşleştirilmiş; önce eşleştirmeyi kaldırın.");
        }
        HareketYonu yon = hareketYonu(h, true);
        faturaEslesmeDogrula(fatura, yon, h.getId());
        eslesmeyiUygula(h, fatura, yon);
        return entityToDTO(bankaHareketiRepository.save(h));
    }

    /**
     * Banka hareketinin yönünü ve tutarını belirler.
     * Banka girişi (alacak) satış faturası tahsilatı, banka çıkışı (borç) alış
     * faturası ödemesidir. İki taraflı (borç + alacak) hareket eşleştirilemez.
     */
    private HareketYonu hareketYonu(BankaHareketi h, boolean hataFirlat) {
        BigDecimal borc = h.getBorc() != null ? h.getBorc() : BigDecimal.ZERO;
        BigDecimal alacak = h.getAlacak() != null ? h.getAlacak() : BigDecimal.ZERO;
        if (borc.signum() > 0 && alacak.signum() > 0) {
            if (hataFirlat) throw new BusinessException("Banka hareketinde borç ve alacak aynı anda dolu olamaz");
            return null;
        }
        if (alacak.signum() > 0) {
            return new HareketYonu(alacak, Fatura.FaturaTur.SATIS);
        }
        if (borc.signum() > 0) {
            return new HareketYonu(borc, Fatura.FaturaTur.ALIS);
        }
        if (hataFirlat) throw new BusinessException("Eşleştirme için sıfırdan büyük borç veya alacak tutarı gerekli");
        return null;
    }

    private boolean faturaEslesmeyeUygun(Fatura f) {
        if (f == null || f.getId() == null) return false;
        if (f.getDurum() != Fatura.FaturaDurum.KESILDI) return false;
        if ("ODENDI".equalsIgnoreCase(f.getOdemeDurumu()) || "IPTAL".equalsIgnoreCase(f.getOdemeDurumu())) return false;
        return faturaAcikTutar(f).signum() > 0;
    }

    private BigDecimal faturaAcikTutar(Fatura f) {
        if (f.getKalanTutar() != null) return f.getKalanTutar().max(BigDecimal.ZERO);
        return f.getGenelToplam() != null ? f.getGenelToplam() : BigDecimal.ZERO;
    }

    private void faturaEslesmeDogrula(Fatura fatura, HareketYonu yon, Long hareketId) {
        if (!faturaEslesmeyeUygun(fatura)) {
            throw new BusinessException("Yalnızca kesilmiş ve ödenmemiş/kısmi ödenmiş faturalar eşleştirilebilir");
        }
        if (fatura.getTur() != yon.beklenenTur()) {
            throw new BusinessException("Yön uyumsuzluğu: "
                    + (yon.beklenenTur() == Fatura.FaturaTur.SATIS
                    ? "banka girişi (alacak) satış faturasıyla" : "banka çıkışı (borç) alış faturasıyla")
                    + " eşleştirilmelidir");
        }
        if (fatura.getCariHesap() == null || fatura.getCariHesap().getId() == null) {
            throw new BusinessException("Faturanın cari hesabı bulunamadı; eşleştirme yapılamaz");
        }
        if (hareketId != null && bankaHareketiRepository
                .existsByEslesenFaturaIdAndEslestirildiTrueAndIdNot(fatura.getId(), hareketId)) {
            throw new BusinessException("Bu fatura başka bir banka hareketiyle eşleştirilmiş");
        }
    }

    /** Eşleşmeyi kaydeder: cari hareketi yazar ve faturanın kalan/ödeme durumunu günceller. */
    private void eslesmeyiUygula(BankaHareketi h, Fatura fatura, HareketYonu yon) {
        BigDecimal faturaKalan = faturaAcikTutar(fatura);
        BigDecimal uygulanacak = yon.tutar().min(faturaKalan);
        if (uygulanacak.signum() > 0) {
            boolean alis = fatura.getTur() == Fatura.FaturaTur.ALIS;
            var cariHareket = hareketService.hareketOlustur(com.raspel.erp.dto.finans.HareketDTO.builder()
                    .cariHesapId(fatura.getCariHesap().getId())
                    .tur(alis ? "ODEME" : "TAHSILAT")
                    .tutar(uygulanacak)
                    .hareketTarihi(h.getTarih() != null ? h.getTarih() : java.time.LocalDate.now())
                    .aciklama("Banka mutabakatı: " + fatura.getFaturaNumarasi())
                    .odemeYontemi("HAVALE")
                    .faturaId(fatura.getId())
                    .build(), h.getSirketId());
            if (cariHareket == null || cariHareket.getId() == null) {
                throw new BusinessException("Mutabakat cari hareketi oluşturulamadı");
            }
            h.setKaynakTip("MUTABAKAT");
            h.setKaynakId(cariHareket.getId());
        }
        h.setEslestirildi(true);
        h.setEslesenFaturaId(fatura.getId());
    }

    private record HareketYonu(BigDecimal tutar, Fatura.FaturaTur beklenenTur) {
    }

    public BankaHareketiDTO eslestirmeyiKaldir(Long hareketId) {
        BankaHareketi h = bankaHareketiRepository.findById(hareketId)
                .orElseThrow(() -> new ResourceNotFoundException("Banka hareketi", hareketId));
        tenantChecker.check(h.getSirketId(), "Banka hareketi");
        // Eşleştirme sırasında oluşturulan cari hareket varsa geri alınır (cari + fatura senkronu).
        if ("MUTABAKAT".equals(h.getKaynakTip()) && h.getKaynakId() != null) {
            try {
                hareketService.hareketSil(h.getKaynakId());
            } catch (Exception e) {
                log.warn("Mutabakat cari hareketi geri alınamadı ({}): {}", h.getKaynakId(), e.getMessage());
                throw new BusinessException("Eşleştirme kaldırılamadı: " + e.getMessage());
            }
        }
        h.setEslestirildi(false);
        h.setEslesenFaturaId(null);
        h.setKaynakTip(null);
        h.setKaynakId(null);
        return entityToDTO(bankaHareketiRepository.save(h));
    }

    public void sil(Long bankaId) {
        Banka banka = bankaDogrula(bankaId);
        List<BankaHareketi> list = bankaHareketiRepository.findByBankaIdOrderByTarihDesc(bankaId);
        bankaHareketiRepository.deleteAll(list);
        dashboardYayinService.yayinla(banka.getSirketId(), "BANKA",
                "Banka hareketleri silindi: " + list.size() + " kayıt");
    }

    // ---------- YARDIMCILAR ----------

    private List<String[]> parseDosya(MultipartFile dosya) {
        String ad = dosya.getOriginalFilename() != null ? dosya.getOriginalFilename().toLowerCase() : "";
        try {
            if (ad.endsWith(".ofx") || ad.endsWith(".qfx")) {
                return parseOfx(dosya);
            }
            if (ad.endsWith(".mt940") || ad.endsWith(".sta") || ad.endsWith(".940")) {
                return parseMt940(dosya);
            }
            if (ad.endsWith(".csv") || ad.endsWith(".txt")) {
                return parseCsv(dosya);
            }
            return parseExcel(dosya);
        } catch (Exception e) {
            throw new BusinessException("Dosya okunamadı");
        }
    }

    /**
     * OFX/QFX (Open Financial Exchange) banka hesap özetini ayrıştırır.
     * STMTTRN bloklarından tarih, açıklama, borç ve alacak bilgisini çıkarır.
     * Dönen satır formatı mevcut CSV ile aynıdır: [tarih, açıklama, borç, alacak, bakiye].
     */
    private List<String[]> parseOfx(MultipartFile dosya) throws Exception {
        String icerik = new String(dosya.getBytes(), StandardCharsets.UTF_8);
        List<String[]> satirlar = new ArrayList<>();

        Matcher m = Pattern.compile("<STMTTRN>(.*?)</STMTTRN>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE).matcher(icerik);
        DateTimeFormatter ofxTarih = DateTimeFormatter.ofPattern("yyyyMMdd");
        DateTimeFormatter hedefTarih = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        while (m.find()) {
            String blok = m.group(1);
            String tarihHam = etiketOku(blok, "DTPOSTED");
            String tutarHam = etiketOku(blok, "TRNAMT");
            if (tarihHam == null || tutarHam == null) continue;

            String tarih;
            try {
                String gun = tarihHam.trim().length() >= 8 ? tarihHam.trim().substring(0, 8) : tarihHam.trim();
                tarih = LocalDate.parse(gun, ofxTarih).format(hedefTarih);
            } catch (Exception e) {
                continue;
            }

            BigDecimal tutar;
            try {
                tutar = new BigDecimal(tutarHam.trim());
            } catch (NumberFormatException e) {
                continue;
            }

            String ad = etiketOku(blok, "NAME");
            String memo = etiketOku(blok, "MEMO");
            String aciklama = (ad != null && !ad.isBlank() ? ad.trim() : "")
                    + (memo != null && !memo.isBlank() ? (ad != null && !ad.isBlank() ? " - " : "") + memo.trim() : "");
            if (aciklama.isBlank()) aciklama = "Banka hareketi";

            String borc = "0";
            String alacak = "0";
            if (tutar.signum() < 0) {
                borc = tutar.abs().toPlainString().replace(".", ",");
            } else {
                alacak = tutar.toPlainString().replace(".", ",");
            }

            satirlar.add(new String[]{tarih, aciklama, borc, alacak, ""});
        }
        return satirlar;
    }

    /**
     * MT940 (SWIFT banka ekstre) dosyasini ayristirir.
     * :61: satirlarindan tarih ve tutar, :86: satirlarindan aciklama okunur.
     */
    private List<String[]> parseMt940(MultipartFile dosya) throws Exception {
        String icerik = new String(dosya.getBytes(), StandardCharsets.UTF_8);
        List<String[]> satirlar = new ArrayList<>();
        String[] bloklar = icerik.split("(?=:61:)");
        for (String blok : bloklar) {
            if (!blok.startsWith(":61:")) continue;
            String govde = blok.substring(4);
            int yeniSatir = govde.indexOf('\n');
            String ilkSatir = (yeniSatir >= 0 ? govde.substring(0, yeniSatir) : govde).trim();
            if (ilkSatir.length() < 10) continue;
            String tarihHam = ilkSatir.substring(0, 6);
            LocalDate tarih;
            try {
                int yil = 2000 + Integer.parseInt(tarihHam.substring(0, 2));
                int ay = Integer.parseInt(tarihHam.substring(2, 4));
                int gun = Integer.parseInt(tarihHam.substring(4, 6));
                tarih = LocalDate.of(yil, ay, gun);
            } catch (Exception e) {
                continue;
            }
            // :61:YYMMDD[MMDD]C/D[harf]tutar...
            int idx = 6;
            if (ilkSatir.length() >= 10 && ilkSatir.substring(6, 10).matches("\\d{4}")) idx = 10;
            if (ilkSatir.length() <= idx + 1) continue;
            char yon = ilkSatir.charAt(idx);
            if (yon != 'C' && yon != 'D' && yon != 'R') continue;
            String kalan = ilkSatir.substring(idx + 1).replaceFirst("^[A-Z]", "");
            Matcher tm = Pattern.compile("^(\\d+[,.]\\d{0,2})").matcher(kalan);
            if (!tm.find()) continue;
            BigDecimal tutar;
            try {
                tutar = new BigDecimal(tm.group(1).replace(',', '.'));
            } catch (Exception e) {
                continue;
            }
            String aciklama = "Banka hareketi";
            Matcher am = Pattern.compile(":86:(.*?)(?=\\n:[0-9]{2}[A-Z]?:|$)", Pattern.DOTALL).matcher(blok);
            if (am.find()) {
                String a = am.group(1).replaceAll("\\s+", " ").trim();
                if (!a.isEmpty()) aciklama = a;
            }
            String borc = "0";
            String alacak = "0";
            if (yon == 'D' || yon == 'R') borc = tutar.toPlainString().replace('.', ',');
            else alacak = tutar.toPlainString().replace('.', ',');
            satirlar.add(new String[]{tarih.toString(), aciklama, borc, alacak, ""});
        }
        return satirlar;
    }

    private String etiketOku(String blok, String etiket) {
        Matcher m = Pattern.compile("<" + etiket + ">(.*?)</" + etiket + ">", Pattern.DOTALL | Pattern.CASE_INSENSITIVE).matcher(blok);
        return m.find() ? m.group(1).trim() : null;
    }

    private List<String[]> parseCsv(MultipartFile dosya) throws Exception {
        List<String[]> satirlar = new ArrayList<>();
        try (BufferedReader okuyucu = new BufferedReader(
                new InputStreamReader(dosya.getInputStream(), StandardCharsets.UTF_8))) {
            String satir;
            boolean ilkSatir = true;
            while ((satir = okuyucu.readLine()) != null) {
                if (satir.isBlank()) continue;
                String[] alanlar = satir.split("[;,]");
                // Başlık satırını atla
                if (ilkSatir) {
                    ilkSatir = false;
                    if (alanlar[0].toLowerCase().contains("tarih") || alanlar[0].toLowerCase().contains("date")) continue;
                }
                if (alanlar.length >= 3) satirlar.add(alanlar);
            }
        }
        return satirlar;
    }

    private List<String[]> parseExcel(MultipartFile dosya) throws Exception {
        List<String[]> satirlar = new ArrayList<>();
        // Zip-bomb ve XXE karsiti: sikistirma orani tabanini ve XML external entity'leri kisitla.
        try {
            org.apache.poi.openxml4j.util.ZipSecureFile.setMinInflateRatio(0.01d);
        } catch (Exception ignored) {
            // POI surum farkinda sessizce gecebilir; varsayilan koruma devam eder.
        }

        try (InputStream is = dosya.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sayfa = workbook.getSheetAt(0);
            boolean ilkSatir = true;
            for (Row row : sayfa) {
                if (ilkSatir) { ilkSatir = false; continue; }
                String[] alanlar = new String[5];
                for (int i = 0; i < 5; i++) {
                    alanlar[i] = excelHucreMetni(row.getCell(i));
                }
                if (alanlar[0].isEmpty()) continue;
                satirlar.add(alanlar);
            }
        }
        return satirlar;
    }

    /**
     * Excel hücresini türüne göre metne çevirir. Sayısal hücreler ondalık nokta
     * kaybına uğramadan (locale'den bağımsız), tarih hücreleri ISO tarih biçimde
     * okunur; hücrenin görüntü metnine güvenilmez.
     */
    private String excelHucreMetni(Cell cell) {
        if (cell == null) return "";
        CellType tur = cell.getCellType();
        if (tur == CellType.FORMULA) {
            tur = cell.getCachedFormulaResultType();
        }
        try {
            return switch (tur) {
                case STRING -> cell.getStringCellValue() != null ? cell.getStringCellValue().trim() : "";
                case NUMERIC -> {
                    if (DateUtil.isCellDateFormatted(cell)) {
                        yield cell.getLocalDateTimeCellValue().toLocalDate().toString();
                    }
                    yield BigDecimal.valueOf(cell.getNumericCellValue())
                            .stripTrailingZeros().toPlainString();
                }
                case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
                case BLANK, ERROR, _NONE -> "";
                default -> cell.toString() != null ? cell.toString().trim() : "";
            };
        } catch (Exception e) {
            return cell.toString() != null ? cell.toString().trim() : "";
        }
    }

    private BankaHareketi satirToHareket(String[] s, Long bankaId, Long sirketId) {
        LocalDate tarih = parseTarih(s[0]);
        String aciklama = s.length > 1 ? s[1] : "";
        BigDecimal borc = s.length > 2 ? parseTutar(s[2]) : BigDecimal.ZERO;
        BigDecimal alacak = s.length > 3 ? parseTutar(s[3]) : BigDecimal.ZERO;
        BigDecimal bakiye = s.length > 4 ? parseTutar(s[4]) : null;
        return BankaHareketi.builder()
                .bankaId(bankaId).tarih(tarih).aciklama(aciklama)
                .borc(borc).alacak(alacak).bakiye(bakiye)
                .eslestirildi(false).sirketId(sirketId)
                .kaynak("EKSTRE").kaynakTip("EKSTRE_IMPORT")
                .build();
    }

    private LocalDate parseTarih(String s) {
        for (DateTimeFormatter f : TARIH_FORMATLARI) {
            try { return LocalDate.parse(s.trim(), f); } catch (DateTimeParseException ignored) {}
        }
        throw new BusinessException("Tarih formatı tanınmadı: " + s);
    }

    /**
     * Banka hesap özeti tutarını okur. Hem Türkçe ("1.234,56") hem de
     * uluslararası/Excel ("1234.56") ondalık biçimini destekler; yalnızca
     * ondalık nokta bulunan 2 haneli değerleri ondalık, 3 haneliyi binlik
     * ayırıcı kabul eder. Para birimi simgeleri/boşluklar yok sayılır.
     */
    private BigDecimal parseTutar(String s) {
        if (s == null) return BigDecimal.ZERO;
        String temiz = s.replace('\u00A0', ' ').trim();
        if (temiz.isEmpty()) return BigDecimal.ZERO;
        boolean negatifParantez = temiz.startsWith("(") && temiz.endsWith(")");
        temiz = temiz.replaceAll("[^0-9.,-]", "");
        if (temiz.isEmpty() || "-".equals(temiz)) return BigDecimal.ZERO;
        if (negatifParantez && !temiz.startsWith("-")) temiz = "-" + temiz;
        try {
            int sonNokta = temiz.lastIndexOf('.');
            int sonVirgul = temiz.lastIndexOf(',');
            if (sonNokta >= 0 && sonVirgul >= 0) {
                if (sonVirgul > sonNokta) {
                    temiz = temiz.replace(".", "").replace(',', '.');
                } else {
                    temiz = temiz.replace(",", "");
                }
            } else if (sonVirgul >= 0) {
                int virgulSayisi = temiz.length() - temiz.replace(",", "").length();
                if (virgulSayisi > 1) {
                    temiz = temiz.replace(",", "");
                } else {
                    temiz = temiz.replace(',', '.');
                }
            } else if (sonNokta >= 0) {
                int noktaSayisi = temiz.length() - temiz.replace(".", "").length();
                if (noktaSayisi > 1) {
                    temiz = temiz.replace(".", "");
                } else {
                    String ondalik = temiz.substring(sonNokta + 1);
                    if (ondalik.length() == 3) {
                        // "1.234" Türkçe binlik ayırıcı kabul edilir.
                        temiz = temiz.replace(".", "");
                    }
                }
            }
            return new BigDecimal(temiz);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private BankaHareketiDTO entityToDTO(BankaHareketi h) {
        return entityToDTO(h, Map.of(), List.of());
    }

    private BankaHareketiDTO entityToDTO(BankaHareketi h, Map<Long, String> faturaNoMap) {
        return entityToDTO(h, faturaNoMap, List.of());
    }

    private BankaHareketiDTO entityToDTO(BankaHareketi h, Map<Long, String> faturaNoMap, List<Fatura> acikFaturalar) {
        String faturaNo = null;
        if (h.getEslesenFaturaId() != null) {
            if (faturaNoMap.containsKey(h.getEslesenFaturaId())) {
                faturaNo = faturaNoMap.get(h.getEslesenFaturaId());
            } else {
                faturaNo = faturaRepository.findById(h.getEslesenFaturaId())
                        .map(Fatura::getFaturaNumarasi).orElse(null);
            }
        }

        Long onerilenId = null;
        String onerilenNo = null;
        Integer skor = null;
        if (!Boolean.TRUE.equals(h.getEslestirildi())) {
            HareketYonu yon = hareketYonu(h, false);
            enIyiOneri oneri = null;
            if (yon != null) {
                List<Fatura> yonluFaturalar = acikFaturalar.stream()
                        .filter(f -> f.getTur() == yon.beklenenTur())
                        .collect(Collectors.toList());
                oneri = enIyiEslesmeOnergesi(yon.tutar(), h.getTarih(), yonluFaturalar);
            }
            if (oneri != null) {
                onerilenId = oneri.faturaId;
                onerilenNo = oneri.faturaNo;
                skor = oneri.skor;
            }
        }

        return BankaHareketiDTO.builder()
                .id(h.getId()).bankaId(h.getBankaId()).tarih(h.getTarih())
                .aciklama(h.getAciklama()).borc(h.getBorc()).alacak(h.getAlacak())
                .bakiye(h.getBakiye()).eslesenFaturaId(h.getEslesenFaturaId())
                .eslesenFaturaNo(faturaNo).eslestirildi(h.getEslestirildi())
                .onerilenFaturaId(onerilenId).onerilenFaturaNo(onerilenNo).guvenSkoru(skor)
                .sirketId(h.getSirketId()).olusturmaTarihi(h.getOlusturmaTarihi())
                .build();
    }

    private static class enIyiOneri {
        final Long faturaId;
        final String faturaNo;
        final int skor;
        enIyiOneri(Long faturaId, String faturaNo, int skor) {
            this.faturaId = faturaId; this.faturaNo = faturaNo; this.skor = skor;
        }
    }

    /**
     * Bir banka hareketi için en olası fatura eşleşmesini ve güven skorunu (0-100) hesaplar.
     * Skor: tutar eşleşmesi (60) + tarih yakınlığı (40'a kadar). Tutar eşleşmezse öneri döndürülmez.
     */
    private enIyiOneri enIyiEslesmeOnergesi(BigDecimal tutar, LocalDate tarih, List<Fatura> faturalar) {
        if (tutar == null || tutar.signum() == 0 || faturalar.isEmpty()) return null;
        enIyiOneri enIyi = null;
        int enIyiSkor = -1;
        for (Fatura f : faturalar) {
            BigDecimal kalan = faturaAcikTutar(f);
            if (kalan == null || kalan.compareTo(tutar) != 0) continue;
            long gunFarki = f.getTarih() != null && tarih != null
                    ? Math.abs(f.getTarih().toEpochDay() - tarih.toEpochDay()) : 999;
            int skor;
            if (gunFarki == 0) skor = 100;
            else if (gunFarki <= 3) skor = 80;
            else if (gunFarki <= 7) skor = 60;
            else skor = 50;
            if (skor > enIyiSkor) {
                enIyiSkor = skor;
                enIyi = new enIyiOneri(f.getId(), f.getFaturaNumarasi(), skor);
            }
        }
        return enIyi;
    }
}
