package com.raspel.erp.config.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Actuator uclari icin platform siniri.
 *
 * <p>QA-12: /actuator/metrics ve /actuator/prometheus onceden yalnizca
 * {@code ROLE_ADMIN} ile korunuyordu; cok kiracili yapida herhangi bir
 * kiracı ADMIN'i node geneli metrikleri okuyabiliyordu. Bu bilesen yalnizca
 * platform yoneticisi beyaz listesindeki kullanicilara ve scrape token'i ile
 * ROLE_PROMETHEUS alan Prometheus hesabina izin verir.</p>
 */
@Component("actuatorGuvenlik")
@RequiredArgsConstructor
public class ActuatorGuvenlik {

    @Value("${app.platform.admin-users:admin}")
    private String platformAdminUsers;

    private boolean platformYoneticisi(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) return false;
        String ad = authentication.getName().trim().toLowerCase(java.util.Locale.ROOT);
        if (platformAdminUsers == null || platformAdminUsers.isBlank()) return false;
        return Arrays.stream(platformAdminUsers.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .anyMatch(s -> s.toLowerCase(java.util.Locale.ROOT).equals(ad));
    }

    /** /actuator/prometheus: scrape token'i (ROLE_PROMETHEUS) veya platform yoneticisi. */
    public boolean prometheusYetkili(Authentication authentication) {
        if (authentication == null) return false;
        boolean scrape = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_PROMETHEUS".equals(a.getAuthority()));
        return scrape || platformYoneticisi(authentication);
    }

    /** Diger /actuator/** uclari: yalnizca platform yoneticisi. */
    public boolean izinli(Authentication authentication) {
        return platformYoneticisi(authentication);
    }
}
