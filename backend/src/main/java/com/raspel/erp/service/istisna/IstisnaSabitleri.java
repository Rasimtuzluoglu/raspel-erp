package com.raspel.erp.service.istisna;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Istisna Yonetim Merkezi sabitleri ve kucuk yardimci fonksiyonlari. */
public final class IstisnaSabitleri {

    private IstisnaSabitleri() {
    }

    public static final Set<String> DURUMLAR = Set.of(
            "ACIK", "ATANDI", "INCELENIYOR", "BEKLEMEDE", "COZULDU", "KAPATILDI", "YOK_SAYILDI", "IPTAL");
    /** SLA ve eskalasyonun isledigi aktif durumlar. */
    public static final Set<String> AKTIF_DURUMLAR = Set.of("ACIK", "ATANDI", "INCELENIYOR", "BEKLEMEDE");
    /** Acik anahtar kilidini elinde tutan durumlar (cozum dogrulamasi dahil). */
    public static final Set<String> ACIK_DURUMLAR = Set.of("ACIK", "ATANDI", "INCELENIYOR", "BEKLEMEDE", "COZULDU");
    public static final Set<String> KAPALI_DURUMLAR = Set.of("KAPATILDI", "YOK_SAYILDI", "IPTAL");
    public static final Set<String> ONEMLER = Set.of("KRITIK", "YUKSEK", "ORTA", "DUSUK");
    private static final List<String> ONEM_SIRASI = List.of("DUSUK", "ORTA", "YUKSEK", "KRITIK");
    public static final Set<String> TETIK_TIPLERI = Set.of("SURE_YUZDE", "GECIKME_DAKIKA", "SAHIPSIZ_YUZDE");
    public static final Set<String> HEDEF_TIPLERI = Set.of(
            "SORUMLU", "SORUMLU_VE_ADMIN", "SORUMLU_ROL", "ROL", "KULLANICI", "ADMIN");
    public static final Set<String> KANALLAR = Set.of("UYGULAMA", "EPOSTA", "PUSH", "TUMU");
    public static final Set<String> KATEGORILER = Set.of(
            "STOK", "FINANS", "SIPARIS", "TEDARIK", "MUTABAKAT", "ENTEGRASYON", "TESLIMAT", "DIGER");

    public static int varsayilanSla(String onem) {
        if (onem == null) return 1440;
        return switch (onem.toUpperCase(Locale.ROOT)) {
            case "KRITIK" -> 240;
            case "YUKSEK" -> 480;
            case "ORTA" -> 1440;
            case "DUSUK" -> 4320;
            default -> 1440;
        };
    }

    /** SLA %75 noktasi: son tarihten kalan surenin dortte biri kadar once. */
    public static LocalDateTime slaUyariTarihi(LocalDateTime sonTarih, int slaDakika) {
        if (sonTarih == null) return null;
        if (slaDakika <= 0) return sonTarih;
        return sonTarih.minusMinutes(Math.max(0, slaDakika / 4));
    }

    public static String yukselt(String onem) {
        String n = normalize(onem);
        int idx = ONEM_SIRASI.indexOf(n);
        if (idx < 0) return "ORTA";
        return ONEM_SIRASI.get(Math.min(idx + 1, ONEM_SIRASI.size() - 1));
    }

    public static String normalize(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    public static String limit(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    public static Map<String, Object> jsonMap(ObjectMapper mapper, String json) {
        if (json == null || json.isBlank()) return new LinkedHashMap<>();
        try {
            Map<String, Object> m = mapper.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
            return m != null ? m : new LinkedHashMap<>();
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    public static String jsonString(ObjectMapper mapper, Object value) {
        if (value == null) return null;
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception e) {
            return null;
        }
    }

    public static int kosulInt(Map<String, Object> m, String key, int varsayilan) {
        if (m == null) return varsayilan;
        Object v = m.get(key);
        if (v == null) return varsayilan;
        try {
            return new BigDecimal(String.valueOf(v).replace(',', '.')).intValue();
        } catch (Exception e) {
            return varsayilan;
        }
    }

    public static BigDecimal kosulDecimal(Map<String, Object> m, String key, BigDecimal varsayilan) {
        if (m == null) return varsayilan;
        Object v = m.get(key);
        if (v == null) return varsayilan;
        try {
            return new BigDecimal(String.valueOf(v).replace(',', '.'));
        } catch (Exception e) {
            return varsayilan;
        }
    }

    /** Entegrasyon adini hata kaynagi/tur/endpoint'ten turetir (dedupe anahtari icin). */
    public static String entegrasyonAdi(String kaynak, String tur, String endpoint) {
        String ep = endpoint == null ? "" : endpoint.toLowerCase(Locale.ROOT);
        if (ep.contains("pazaryeri")) return "PAZARYERI";
        if (ep.contains("efatura") || ep.contains("e-fatura")) return "EFATURA";
        if (ep.contains("tcmb")) return "TCMB";
        String t = normalize(tur);
        if (!t.isBlank() && !Set.of("SENKRONIZASYON", "SENKRON", "ENTEGRASYON", "GENEL", "HATA",
                "ZAMANLANMIS_GOREV", "JOB").contains(t)) {
            return sanitize(t);
        }
        if (endpoint != null) {
            String[] parts = endpoint.split("/");
            for (int i = 0; i < parts.length - 1; i++) {
                if ("entegrasyon".equalsIgnoreCase(parts[i]) && !parts[i + 1].isBlank()) {
                    return sanitize(parts[i + 1].toUpperCase(Locale.ROOT));
                }
            }
        }
        return "JOB".equals(normalize(kaynak)) ? "ZAMANLANMIS_GOREV" : "GENEL";
    }

    public static String sanitize(String s) {
        String n = normalize(s).replaceAll("[^A-Z0-9_\\-]", "_");
        return limit(n, 40);
    }

    /** Fatura iskonto hesabi: KDV dahil brut, genel toplam ve efektif iskonto orani. */
    public record IskontoSonuc(BigDecimal brut, BigDecimal genelToplam,
                               BigDecimal iskontoTutari, BigDecimal oran) {
    }

    public static IskontoSonuc iskontoHesapla(Fatura f) {
        if (f == null) return null;
        BigDecimal brut = BigDecimal.ZERO;
        if (f.getKalemler() != null) {
            for (FaturaKalem k : f.getKalemler()) {
                BigDecimal bf = k.getBirimFiyat() != null ? k.getBirimFiyat() : BigDecimal.ZERO;
                BigDecimal adet = k.getAdet() != null ? k.getAdet() : BigDecimal.ZERO;
                brut = brut.add(bf.multiply(adet));
            }
        }
        BigDecimal net = f.getGenelToplam() != null ? f.getGenelToplam() : brut;
        BigDecimal isk = brut.subtract(net);
        if (isk.signum() < 0) isk = BigDecimal.ZERO;
        BigDecimal oran = brut.signum() > 0
                ? isk.multiply(BigDecimal.valueOf(100)).divide(brut, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return new IskontoSonuc(brut, net, isk, oran);
    }

    public static boolean iskontoEsikAsildi(IskontoSonuc s, BigDecimal maxYuzde, BigDecimal minTutar) {
        if (s == null) return false;
        if (maxYuzde != null && s.oran().compareTo(maxYuzde) > 0) return true;
        return minTutar != null && minTutar.signum() > 0 && s.iskontoTutari().compareTo(minTutar) >= 0;
    }
}
