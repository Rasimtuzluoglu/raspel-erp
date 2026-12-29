package com.raspel.erp.controller.sistem;

import com.raspel.erp.dto.envanter.StokDTO;
import com.raspel.erp.dto.finans.CariHesapDTO;
import com.raspel.erp.dto.ticaret.FaturaDTO;
import com.raspel.erp.dto.ticaret.FaturaKalemDTO;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.service.envanter.StokService;
import com.raspel.erp.service.finans.CariHesapService;
import com.raspel.erp.service.ticaret.FaturaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Tag(name = "Veri Import", description = "CSV ile toplu veri aktarma API")
@RestController
@RequestMapping("/api/import")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE')")
public class VeriImportController {

    /** Bellek/Doppler korumasi: tek import islemi icin ust satir siniri. */
    private static final int MAKS_SATIR = 50_000;
    /** Bellek korumasi: satirlar bu boyutta parcalar halinde islenip yazilir. */
    private static final int PARCA_BOYUTU = 500;
    /** Hata listesi ust siniri: 50k hatali satirda response bellegi sisirmesin. */
    private static final int MAKS_HATA = 100;

    // REDTEAM (Wave 2.4): import uclari yalnizca ROLE'e bakiyordu; yazdiklari
    // alanin yetki kodu hic kontrol edilmiyordu. Artik her uc kendi alaninin
    // yazma yetkisini istiyor (ExcelExportController modeli). Boylece yonetici
    // bir kullanicidan CARI_WRITE'i geri aldiginda toplu cari yazimi da kapanir.
    // Not 1: Spring'de metot duzeyindeki @PreAuthorize sinif duzeyinin YERINE
    //         gecer (birlesmez). Bu yuzden SINIF kurali metot ifadelerinin
    //         ICINE de yazildi: aksi halde rol filtresi tamamen kaybolur ve
    //         SAHA/DRIVER da yetki kodu varsa import ucuna girerdi.
    //         (Guvenlik testinde SAHA senaryosu bu hatayi yakaladi.)
    // Not 2: Import, yazmanin bir alternatifi oldugu icin ayri bir IMPORT yetki
    //         kodu uretilmedi; kanit gerektirmeyen yeni kod yerine mevcut
    //         alan kodu kullanildi. Ayrica MUHASEBE rolu sinif kuralinda
    //         yer almiyordu; kendi CARI/FATURA/FINANS_WRITE yetkileri varken
    //         toplu aktaramiyordu.
    private final com.raspel.erp.config.security.YetkiKontrol yetkiKontrol;

    private final StokService stokService;
    private final CariHesapService cariHesapService;
    private final FaturaService faturaService;
    private final StokRepository stokRepository;
    private final CariHesapRepository cariHesapRepository;
    private final com.raspel.erp.service.finans.HareketService hareketService;

    /** Bir satirin kaynak satir numarasi ve cozulen DTO'su. */
    private record Satirli<T>(int satirNo, T deger) {}

    @PostMapping("/stok")
    @Operation(summary = "CSV ile stok aktar", description = "CSV dosyasi ile toplu stok girisi yapar. Kolonlar: ad,stokKodu,barkod,birim,fiyat,miktar,minMiktar,kategori,stokGrubu,marka,rafNo")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE') and (hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_WRITE'))")
    public ResponseEntity<Map<String, Object>> stokImport(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Map<String, Object> result = new HashMap<>();
        List<String> hatalar = new ArrayList<>();
        int basarili = 0;

        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = br.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Dosya boş"));
            }
            if (headerLine.startsWith("\uFEFF")) headerLine = headerLine.substring(1);
            Map<String, Integer> kolonIndex = kolonHaritasi(headerLine);
            List<String> eksik = eksikKolonlar(kolonIndex, "ad");
            if (!eksik.isEmpty()) return eksikKolonYaniti(eksik);

            List<Satirli<StokDTO>> parca = new ArrayList<>(PARCA_BOYUTU);
            String line;
            int satirNo = 1;
            while ((line = br.readLine()) != null) {
                satirNo++;
                if (satirNo > MAKS_SATIR) {
                    hataEkle(hatalar, "Dosya cok buyuk: en fazla " + MAKS_SATIR + " satir islenir");
                    break;
                }
                if (line.trim().isEmpty()) continue;
                String[] cols = line.split(";", -1);
                try {
                    StokDTO dto = StokDTO.builder()
                            .ad(kolonDeger(cols, kolonIndex, "ad"))
                            .stokKodu(kolonDeger(cols, kolonIndex, "stokkodu"))
                            .barkod(kolonDeger(cols, kolonIndex, "barkod"))
                            .birim(kolonDeger(cols, kolonIndex, "birim"))
                            .fiyat(parseBigDecimal(kolonDeger(cols, kolonIndex, "fiyat")))
                            .miktar(parseBigDecimal(kolonDeger(cols, kolonIndex, "miktar")))
                            .minMiktar(parseBigDecimal(kolonDeger(cols, kolonIndex, "minmiktar")))
                            .kategori(normalizeSinfi(kolonDeger(cols, kolonIndex, "kategori")))
                            .stokGrubu(normalizeSinfi(kolonDeger(cols, kolonIndex, "stokgrubu")))
                            .marka(normalizeSinfi(kolonDeger(cols, kolonIndex, "marka")))
                            .rafNo(kolonDeger(cols, kolonIndex, "rafno"))
                            .build();
                    if (dto.getAd() == null) {
                        hataEkle(hatalar, "Satır " + satirNo + ": ad alanı zorunlu");
                        continue;
                    }
                    if (dto.getMiktar() != null && dto.getMiktar().signum() < 0) {
                        hataEkle(hatalar, "Satır " + satirNo + ": miktar negatif olamaz");
                        continue;
                    }
                    parca.add(new Satirli<>(satirNo, dto));
                    if (parca.size() >= PARCA_BOYUTU) {
                        basarili += stokParcasiIsle(parca, sirketId, hatalar);
                        parca.clear();
                    }
                } catch (Exception e) {
                    hataEkle(hatalar, "Satır " + satirNo + ": geçersiz değer");
                }
            }
            if (!parca.isEmpty()) {
                basarili += stokParcasiIsle(parca, sirketId, hatalar);
            }
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Dosya okunamadı"));
        }

        result.put("basarili", basarili);
        result.put("hatalar", hatalar);
        result.put("mesaj", basarili + " ürün başarıyla aktarıldı" + (hatalar.isEmpty() ? "." : ", " + hatalar.size() + " hata."));
        return ResponseEntity.ok(result);
    }

    private int stokParcasiIsle(List<Satirli<StokDTO>> parca, Long sirketId, List<String> hatalar) {
        List<StokDTO> dtolar = parca.stream().map(Satirli::deger).toList();
        try {
            return stokService.topluOlustur(dtolar, sirketId);
        } catch (Exception e) {
            log.warn("Toplu stok kayıt hatası ({} satır): {}", dtolar.size(), e.getMessage());
            // Parca transaction'i geri alindi; satir bazinda tekrar deneyip
            // hatali satirlari digerlerinden ayir (kismi basari korunur).
            int basarili = 0;
            for (Satirli<StokDTO> satir : parca) {
                try {
                    basarili += stokService.topluOlustur(List.of(satir.deger()), sirketId);
                } catch (Exception tek) {
                    log.warn("Stok satırı eklenemedi ({}): {}", satir.satirNo(), tek.getMessage());
                    hataEkle(hatalar, "Satır " + satir.satirNo() + ": kayıt eklenemedi");
                }
            }
            return basarili;
        }
    }

    @PostMapping("/cari")
    @Operation(summary = "CSV ile cari hesap aktar", description = "CSV dosyasi ile toplu cari hesap girisi yapar. Kolonlar: ad,vergiNo,telefon,eposta,il,ilce,adres")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE') and (hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'CARI_WRITE'))")
    public ResponseEntity<Map<String, Object>> cariImport(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Map<String, Object> result = new HashMap<>();
        List<String> hatalar = new ArrayList<>();
        int basarili = 0;

        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = br.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Dosya boş"));
            }
            if (headerLine.startsWith("\uFEFF")) headerLine = headerLine.substring(1);
            Map<String, Integer> kolonIndex = kolonHaritasi(headerLine);
            List<String> eksik = eksikKolonlar(kolonIndex, "ad");
            if (!eksik.isEmpty()) return eksikKolonYaniti(eksik);

            List<Satirli<CariHesapDTO>> parca = new ArrayList<>(PARCA_BOYUTU);
            String line;
            int satirNo = 1;
            while ((line = br.readLine()) != null) {
                satirNo++;
                if (satirNo > MAKS_SATIR) {
                    hataEkle(hatalar, "Dosya cok buyuk: en fazla " + MAKS_SATIR + " satir islenir");
                    break;
                }
                if (line.trim().isEmpty()) continue;
                String[] cols = line.split(";", -1);
                try {
                    CariHesapDTO dto = CariHesapDTO.builder()
                            .ad(kolonDeger(cols, kolonIndex, "ad"))
                            .vergiNumarasi(kolonDeger(cols, kolonIndex, "vergino"))
                            .telefon(kolonDeger(cols, kolonIndex, "telefon"))
                            .email(kolonDeger(cols, kolonIndex, "eposta"))
                            .il(kolonDeger(cols, kolonIndex, "il"))
                            .ilce(kolonDeger(cols, kolonIndex, "ilce"))
                            .adres(kolonDeger(cols, kolonIndex, "adres"))
                            .build();
                    if (dto.getAd() == null) {
                        hataEkle(hatalar, "Satır " + satirNo + ": ad alanı zorunlu");
                        continue;
                    }
                    parca.add(new Satirli<>(satirNo, dto));
                    if (parca.size() >= PARCA_BOYUTU) {
                        basarili += cariParcasiIsle(parca, sirketId, hatalar);
                        parca.clear();
                    }
                } catch (Exception e) {
                    hataEkle(hatalar, "Satır " + satirNo + ": geçersiz değer");
                }
            }
            if (!parca.isEmpty()) {
                basarili += cariParcasiIsle(parca, sirketId, hatalar);
            }
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Dosya okunamadı"));
        }

        result.put("basarili", basarili);
        result.put("hatalar", hatalar);
        result.put("mesaj", basarili + " cari hesap başarıyla aktarıldı" + (hatalar.isEmpty() ? "." : ", " + hatalar.size() + " hata."));
        return ResponseEntity.ok(result);
    }

    private int cariParcasiIsle(List<Satirli<CariHesapDTO>> parca, Long sirketId, List<String> hatalar) {
        List<CariHesapDTO> dtolar = parca.stream().map(Satirli::deger).toList();
        try {
            return cariHesapService.topluOlustur(dtolar, sirketId);
        } catch (Exception e) {
            log.warn("Toplu cari kayıt hatası ({} satır): {}", dtolar.size(), e.getMessage());
            int basarili = 0;
            for (Satirli<CariHesapDTO> satir : parca) {
                try {
                    cariHesapService.cariHesapOlustur(satir.deger(), sirketId);
                    basarili++;
                } catch (Exception tek) {
                    log.warn("Cari satırı eklenemedi ({}): {}", satir.satirNo(), tek.getMessage());
                    hataEkle(hatalar, "Satır " + satir.satirNo() + ": kayıt eklenemedi");
                }
            }
            return basarili;
        }
    }

    @PostMapping("/hareket")
    @Operation(summary = "CSV ile cari hareket aktar",
            description = "CSV dosyasi ile toplu cari hareket (tahsilat/odeme/borclandirma) girisi yapar. Kolonlar: cariId;tarih;tur;tutar;aciklama (tur: TAHSILAT/ODEME/BORC, tarih: YYYY-MM-DD)")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE') and (hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FINANS_WRITE'))")
    public ResponseEntity<Map<String, Object>> hareketImport(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Map<String, Object> result = new HashMap<>();
        List<String> hatalar = new ArrayList<>();
        int basarili = 0;

        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = br.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Dosya boş"));
            }
            if (headerLine.startsWith("\uFEFF")) headerLine = headerLine.substring(1);
            Map<String, Integer> kolonIndex = kolonHaritasi(headerLine);
            List<String> eksik = eksikKolonlar(kolonIndex, "cariid", "tur", "tutar");
            if (!eksik.isEmpty()) return eksikKolonYaniti(eksik);

            List<Satirli<com.raspel.erp.dto.finans.HareketDTO>> parca = new ArrayList<>(PARCA_BOYUTU);
            String line;
            int satirNo = 1;
            while ((line = br.readLine()) != null) {
                satirNo++;
                if (satirNo > MAKS_SATIR) {
                    hataEkle(hatalar, "Dosya cok buyuk: en fazla " + MAKS_SATIR + " satir islenir");
                    break;
                }
                if (line.trim().isEmpty()) continue;
                String[] cols = line.split(";", -1);
                int buSatir = satirNo;
                try {
                    Long cariId = parseLong(kolonDeger(cols, kolonIndex, "cariid"));
                    if (cariId == null) {
                        hataEkle(hatalar, "Satır " + buSatir + ": cariId zorunlu/geçersiz");
                        continue;
                    }
                    String tur = kolonDeger(cols, kolonIndex, "tur");
                    BigDecimal tutar = parseBigDecimal(kolonDeger(cols, kolonIndex, "tutar"));
                    if (tur == null || tutar == null) {
                        hataEkle(hatalar, "Satır " + buSatir + ": tur/tutar zorunlu");
                        continue;
                    }
                    LocalDate tarih = parseTarih(kolonDeger(cols, kolonIndex, "tarih"));
                    var dto = com.raspel.erp.dto.finans.HareketDTO.builder()
                            .cariHesapId(cariId)
                            .tur(tur)
                            .tutar(tutar)
                            .hareketTarihi(tarih)
                            .aciklama(kolonDeger(cols, kolonIndex, "aciklama"))
                            .build();
                    parca.add(new Satirli<>(buSatir, dto));
                    if (parca.size() >= PARCA_BOYUTU) {
                        basarili += hareketParcasiIsle(parca, sirketId, hatalar);
                        parca.clear();
                    }
                } catch (Exception e) {
                    hataEkle(hatalar, "Satır " + buSatir + ": " + (e.getMessage() != null ? e.getMessage() : "geçersiz değer"));
                }
            }
            if (!parca.isEmpty()) {
                basarili += hareketParcasiIsle(parca, sirketId, hatalar);
            }
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Dosya okunamadı"));
        }

        result.put("basarili", basarili);
        result.put("hatalar", hatalar);
        result.put("mesaj", basarili + " cari hareket başarıyla aktarıldı" + (hatalar.isEmpty() ? "." : ", " + hatalar.size() + " hata."));
        return ResponseEntity.ok(result);
    }

    private int hareketParcasiIsle(List<Satirli<com.raspel.erp.dto.finans.HareketDTO>> parca, Long sirketId, List<String> hatalar) {
        List<com.raspel.erp.dto.finans.HareketDTO> dtolar = parca.stream().map(Satirli::deger).toList();
        try {
            return hareketService.topluOlustur(dtolar, sirketId);
        } catch (Exception e) {
            log.warn("Toplu hareket kayıt hatası ({} satır): {}", dtolar.size(), e.getMessage());
            int basarili = 0;
            for (Satirli<com.raspel.erp.dto.finans.HareketDTO> satir : parca) {
                try {
                    hareketService.hareketOlustur(satir.deger(), sirketId);
                    basarili++;
                } catch (Exception tek) {
                    hataEkle(hatalar, "Satır " + satir.satirNo() + ": " + (tek.getMessage() != null ? tek.getMessage() : "geçersiz değer"));
                }
            }
            return basarili;
        }
    }

    private Long parseLong(String deger) {
        if (deger == null || deger.isBlank()) return null;
        try { return Long.parseLong(deger.trim()); } catch (NumberFormatException e) { return null; }
    }

    private LocalDate parseTarih(String deger) {
        if (deger == null || deger.isBlank()) return null;
        try { return LocalDate.parse(deger.trim()); } catch (Exception e) { return null; }
    }

    @PostMapping("/alis-fatura")
    @Operation(summary = "CSV ile alis faturasi aktar", description = "CSV dosyasi ile toplu alis faturasi girisi yapar. Kolonlar: faturaNo;tarih;cariId;stokKodu;aciklama;adet;birimFiyat;kdvOrani (ayni faturaNo'ya sahip satirlar tek faturada birlestirilir)")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MUHASEBE') and (hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'FATURA_WRITE'))")
    public ResponseEntity<Map<String, Object>> alisFaturaImport(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        String displayName = (String) request.getAttribute("displayName");
        Map<String, Object> result = new HashMap<>();
        List<String> hatalar = new ArrayList<>();
        Map<String, List<FaturaKalemDTO>> gruplar = new LinkedHashMap<>();
        Map<String, Object[]> grupMeta = new HashMap<>();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = br.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("message", "Dosya boş"));
            }
            if (headerLine.startsWith("\uFEFF")) headerLine = headerLine.substring(1);
            Map<String, Integer> kolonIndex = kolonHaritasi(headerLine);
            List<String> eksik = eksikKolonlar(kolonIndex, "faturano", "stokkodu");
            if (!eksik.isEmpty()) return eksikKolonYaniti(eksik);

            // N+1 onlemi: sirketin stoklarini bir kez yukleyip kod -> stok map'i olustur.
            Map<String, Stok> stokKodMap = new HashMap<>();
            for (Stok s : stokRepository.findBySirketIdOrderByAd(sirketId)) {
                if (s.getStokKodu() != null) stokKodMap.putIfAbsent(s.getStokKodu().toLowerCase(Locale.ROOT), s);
            }

            String line;
            int satirNo = 1;
            while ((line = br.readLine()) != null) {
                satirNo++;
                if (satirNo > MAKS_SATIR) {
                    hataEkle(hatalar, "Dosya cok buyuk: en fazla " + MAKS_SATIR + " satir islenir");
                    break;
                }
                if (line.trim().isEmpty()) continue;
                String[] cols = line.split(";", -1);
                try {
                    String faturaNo = kolonDeger(cols, kolonIndex, "faturano");
                    if (faturaNo == null) {
                        hataEkle(hatalar, "Satır " + satirNo + ": faturaNo zorunlu");
                        continue;
                    }
                    String stokKodu = kolonDeger(cols, kolonIndex, "stokkodu");
                    Stok stok = stokKodu != null ? stokKodMap.get(stokKodu.toLowerCase(Locale.ROOT)) : null;
                    if (stok == null) {
                        hataEkle(hatalar, "Satır " + satirNo + ": stok bulunamadı -> " + stokKodu);
                        continue;
                    }

                    int adet = Math.max(1, parseInteger(kolonDeger(cols, kolonIndex, "adet"), 1));
                    BigDecimal birimFiyat = parseBigDecimal(kolonDeger(cols, kolonIndex, "birimfiyat"));
                    BigDecimal kdvOrani = parseBigDecimal(kolonDeger(cols, kolonIndex, "kdvorani"));
                    String aciklama = kolonDeger(cols, kolonIndex, "aciklama");

                    FaturaKalemDTO kalem = FaturaKalemDTO.builder()
                            .aciklama(aciklama != null ? aciklama : stok.getAd())
                            .adet(BigDecimal.valueOf(adet))
                            .birimFiyat(birimFiyat != null ? birimFiyat : BigDecimal.ZERO)
                            .kdvOrani(kdvOrani != null ? kdvOrani : new BigDecimal("20"))
                            .stokId(stok.getId())
                            .build();

                    gruplar.computeIfAbsent(faturaNo, k -> new ArrayList<>()).add(kalem);
                    grupMeta.putIfAbsent(faturaNo, new Object[]{kolonDeger(cols, kolonIndex, "tarih"), kolonDeger(cols, kolonIndex, "cariid")});
                } catch (Exception e) {
                    hataEkle(hatalar, "Satır " + satirNo + ": geçersiz değer");
                }
            }
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Dosya okunamadı"));
        }

        int basarili = 0;
        for (Map.Entry<String, List<FaturaKalemDTO>> g : gruplar.entrySet()) {
            try {
                Object[] meta = grupMeta.get(g.getKey());
                String tarihStr = meta != null ? (String) meta[0] : null;
                String cariIdStr = meta != null ? (String) meta[1] : null;
                Long cariId = cariIdStr != null && !cariIdStr.isBlank() ? Long.valueOf(cariIdStr.trim()) : null;

                FaturaDTO dto = FaturaDTO.builder()
                        .faturaNumarasi(g.getKey())
                        .tur("ALIS")
                        .durum("KESILDI")
                        .tarih(tarihStr != null && !tarihStr.isBlank() ? LocalDate.parse(tarihStr.trim()) : LocalDate.now())
                        .cariHesapId(cariId)
                        .kalemler(g.getValue())
                        .build();
                faturaService.faturaOlustur(dto, sirketId, kullaniciId, displayName);
                basarili++;
            } catch (Exception e) {
                log.warn("Fatura import hatası ({}): {}", g.getKey(), e.getMessage());
                hataEkle(hatalar, "Fatura " + g.getKey() + ": işlenemedi");
            }
            // Islenen faturanin kalem listesini birak (bellek tavani).
            g.getValue().clear();
        }

        result.put("basarili", basarili);
        result.put("hatalar", hatalar);
        result.put("mesaj", basarili + " alış faturası başarıyla aktarıldı" + (hatalar.isEmpty() ? "." : ", " + hatalar.size() + " hata."));
        return ResponseEntity.ok(result);
    }

    private static Map<String, Integer> kolonHaritasi(String headerLine) {
        String[] headers = headerLine.split(";");
        Map<String, Integer> kolonIndex = new HashMap<>();
        for (int i = 0; i < headers.length; i++) {
            kolonIndex.put(headers[i].trim().toLowerCase(Locale.ROOT), i);
        }
        return kolonIndex;
    }

    private static List<String> eksikKolonlar(Map<String, Integer> kolonIndex, String... zorunlu) {
        List<String> eksik = new ArrayList<>();
        for (String k : zorunlu) {
            if (!kolonIndex.containsKey(k)) eksik.add(k);
        }
        return eksik;
    }

    private static ResponseEntity<Map<String, Object>> eksikKolonYaniti(List<String> eksik) {
        return ResponseEntity.badRequest().body(Map.of(
                "message", "Dosya başlığında zorunlu kolon(lar) eksik: " + String.join(", ", eksik)));
    }

    private static void hataEkle(List<String> hatalar, String mesaj) {
        if (hatalar.size() < MAKS_HATA) {
            hatalar.add(mesaj);
        } else if (hatalar.size() == MAKS_HATA) {
            hatalar.add("Daha fazla hata gizlendi (en fazla " + MAKS_HATA + " hata gösterilir)");
        }
    }

    private String kolonDeger(String[] cols, Map<String, Integer> kolonIndex, String key) {
        Integer idx = kolonIndex.get(key);
        if (idx == null || idx >= cols.length) return null;
        String val = cols[idx].trim();
        if (val.isEmpty()) return null;
        return val;
    }

    /**
     * Siniflandirma metnini normalize eder: kenar bosluklarini atar, icerideki
     * tekrarli bosluklari tek'e indirir ve bos kalanlar null olur.
     */
    private String normalizeSinfi(String deger) {
        if (deger == null || deger.isBlank()) return null;
        return deger.trim().replaceAll("\\s+", " ");
    }

    private int parseInteger(String val, int varsayilan) {
        if (val == null) return varsayilan;
        try { return Integer.parseInt(val.trim()); } catch (Exception e) { return varsayilan; }
    }

    private BigDecimal parseBigDecimal(String val) {
        if (val == null) return null;
        try { return new BigDecimal(val.trim().replace(",", ".")); } catch (Exception e) { return null; }
    }
}
