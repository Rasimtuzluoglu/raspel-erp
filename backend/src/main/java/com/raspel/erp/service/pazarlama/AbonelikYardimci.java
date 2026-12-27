package com.raspel.erp.service.pazarlama;

import com.raspel.erp.exception.BusinessException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Istek govdesi alanlarini guvenli sekilde cozen yardimci metotlar. */
public final class AbonelikYardimci {

    private AbonelikYardimci() {
    }

    public static String metin(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }

    public static String kisalt(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    public static String kacisLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public static BigDecimal sayi(Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal bd) return bd;
        if (v instanceof Number n) return new BigDecimal(n.toString());
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return new BigDecimal(s);
        } catch (Exception e) {
            throw new BusinessException("Gecersiz sayisal deger: " + v);
        }
    }

    public static Long uzun(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return Long.valueOf(s);
        } catch (Exception e) {
            throw new BusinessException("Gecersiz sayisal deger: " + v);
        }
    }

    public static Boolean mantik(Object v) {
        if (v == null) return null;
        if (v instanceof Boolean b) return b;
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        if ("true".equalsIgnoreCase(s)) return true;
        if ("false".equalsIgnoreCase(s)) return false;
        throw new BusinessException("Gecersiz mantiksal deger: " + v);
    }

    public static LocalDate tarih(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDate ld) return ld;
        if (v instanceof java.sql.Date sd) return sd.toLocalDate();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
        } catch (Exception e) {
            throw new BusinessException("Gecersiz tarih: " + v);
        }
    }

    public static LocalDateTime tarihSaat(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDateTime ldt) return ldt;
        if (v instanceof LocalDate ld) return ld.atStartOfDay();
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return null;
        if (s.length() == 10) return LocalDate.parse(s).atStartOfDay();
        if (s.endsWith("Z")) s = s.substring(0, s.length() - 1);
        s = s.replace(' ', 'T');
        try {
            return LocalDateTime.parse(s);
        } catch (Exception e) {
            try {
                return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s).atStartOfDay();
            } catch (Exception ex) {
                throw new BusinessException("Gecersiz tarih/saat: " + v);
            }
        }
    }
}
