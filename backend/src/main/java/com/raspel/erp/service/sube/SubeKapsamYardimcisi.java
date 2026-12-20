package com.raspel.erp.service.sube;

import org.springframework.stereotype.Component;

/**
 * İstek kapsamlı şube kısıtını taşıyan yardımcı.
 *
 * <p>{@code JwtAuthFilter}, şube kısıtlı (üyeliği olan) kullanıcının isteği için
 * {@link SubeErisimService.Kapsam}'ı burada başlatır. Kapsam yalnızca kısıtlı
 * kullanıcılar için aktiftir; ADMIN / kısıtı olmayan kullanıcılarda ThreadLocal
 * boş kalır ve tüm sorgular şirket geneli (eski davranış) çalışır.</p>
 *
 * <p>Spring bean adı {@code subeKapsam} olarak kaydedilir; {@code @Cacheable}
 * koşullarında {@code !@subeKapsam.kisitliMi()} ile kısıtlı kullanıcı isteklerinin
 * şirket geneli cache'e yazması/okuması engellenir.</p>
 */
@Component("subeKapsam")
public class SubeKapsamYardimcisi {

    private static final ThreadLocal<SubeErisimService.Kapsam> AKTIF = new ThreadLocal<>();

    public SubeKapsamYardimcisi() {
    }

    /** Yalnızca şube kısıtlı kapsamı etkinleştirir; diğerlerinde temizler. */
    public static void baslat(SubeErisimService.Kapsam kapsam) {
        if (kapsam != null && kapsam.kisitli()) {
            AKTIF.set(kapsam);
        } else {
            AKTIF.remove();
        }
    }

    public static void temizle() {
        AKTIF.remove();
    }

    public static SubeErisimService.Kapsam aktif() {
        return AKTIF.get();
    }

    public static boolean kisitli() {
        SubeErisimService.Kapsam k = AKTIF.get();
        return k != null && k.kisitli();
    }

    public static boolean icerir(Long subeId) {
        SubeErisimService.Kapsam k = AKTIF.get();
        return k == null || k.icerir(subeId);
    }

    /** Kısıtlı kullanıcının etkin tek şubesi (yoksa null). */
    public static Long aktifSubeId() {
        SubeErisimService.Kapsam k = AKTIF.get();
        return k != null ? k.aktifSubeId() : null;
    }

    /** Kısıtlı kullanıcı için izinli şube ID kümesi; kısıt yoksa null. */
    public static java.util.Set<Long> subeIdFiltresi() {
        SubeErisimService.Kapsam k = AKTIF.get();
        if (k == null || !k.kisitli()) return null;
        if (k.aktifSubeId() != null) return java.util.Set.of(k.aktifSubeId());
        java.util.Set<Long> ids = k.izinliSubeIds() != null
                ? new java.util.HashSet<>(k.izinliSubeIds()) : new java.util.HashSet<>();
        if (ids.isEmpty()) ids.add(-1L);
        return ids;
    }

    /** SpEL koşul yardımcısı: {@code !@subeKapsam.kisitliMi()}. */
    public boolean kisitliMi() {
        return kisitli();
    }
}
