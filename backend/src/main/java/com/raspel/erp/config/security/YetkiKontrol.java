package com.raspel.erp.config.security;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.Rol;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.RolRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Endpoint seviyesinde yetki kodu kontrolü. Kullanıcının rolüne bağlı yetki kodlarını
 * (STOK_DELETE, FATURA_DELETE vb.) çözer. SpEL ile kullanılır:
 * {@code @PreAuthorize("hasRole('ADMIN') or @yetkiKontrol.kontrol(authentication, 'STOK_DELETE')")}
 * Rolü ADMIN olan kullanıcı her zaman geçer; mevcut rol kontrolleri geriye uyumlu kalır.
 *
 * <p><b>Tenant kapsamı (V191):</b> roller artık kiracıya aittir. Çözümleme sırası:
 * <ol>
 *   <li>aktif tenant ({@link TenantChecker#getCurrentSirketId()}), yoksa kullanıcının
 *       kendi şirketi ({@code kullanici.sirketId}) — rol (ad, sirketId) ile aranır;</li>
 *   <li>bulunamazsa (ad, NULL) <b>şablon</b> rolüne düşülür (geri uyumluluk: kopyası
 *       henüz üretilmemiş kiracılar ve migration öncesi kurulumlar).</li>
 * </ol>
 * Hiçbiri yoksa fail-closed: istek reddedilir.
 */
@Component("yetkiKontrol")
@RequiredArgsConstructor
@Slf4j
public class YetkiKontrol {

    private final KullaniciRepository kullaniciRepository;
    private final RolRepository rolRepository;
    private final TenantChecker tenantChecker;

    public boolean kontrol(Authentication authentication, String kod) {
        if (authentication == null || kod == null || kod.isBlank()) return false;
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (admin) return true;
        try {
            var kullanici = kullaniciRepository.findByUsername(authentication.getName()).orElse(null);
            if (kullanici == null || kullanici.getRole() == null) {
                log.warn("Yetki kontrolü: kullanıcı veya rol bilgisi yok ({} / {}), yetki {} reddedildi",
                        authentication.getName(), kullanici == null ? "yok" : "rol yok", kod);
                return false;
            }
            Rol rol = roluCoz(kullanici.getRole(), tenantId(kullanici.getSirketId()));
            if (rol == null) {
                // Fail-closed (güvenli) ama TEŞHİS EDİLEBİLİR olmalı. `sistem.rol`
                // tablosu seed verisiz kurulduğunda (ya da seed job'ı çalışmadığında)
                // yetkisi olan kullanıcılar da sessizce reddediliyordu ve nedeni
                // yalnızca log.warn ile belli oluyordu.
                log.warn("Yetki kontrolü: '{}' rolü sistem.rol tablosunda tanımlı değil. "
                                + "Yetki {} reddedildi. Migration seed'inin çalıştığından emin olun.",
                        kullanici.getRole(), kod);
                return false;
            }
            return rol.getYetkiler().stream()
                    .anyMatch(y -> kod.equalsIgnoreCase(y.getKod()));
        } catch (Exception e) {
            // DB kesintisi tüm yazma işlemlerini kilitler; en azından teşhis edilebilir olsun.
            log.error("Yetki kodu kontrol edilemedi ({}), kullanıcı: {}", kod, authentication.getName(), e);
            return false;
        }
    }

    /**
     * Aktif tenant; istek bağlamı yoksa (zamanlanmış iş / unit test) kullanıcının
     * kendi şirketine düşer. İkisi de yoksa yalnızca şablon rol kullanılabilir.
     */
    /**
     * Servis katmanindan kullanici bazli yetki kodu kontrolu (ornek: baglama
     * bagli sohbet odasi icin modul okuma yetkisi). ADMIN her zaman gecer;
     * rol bulunamazsa fail-closed false doner.
     */
    public boolean kullaniciYetkisiVar(Long kullaniciId, String kod) {
        if (kullaniciId == null || kod == null || kod.isBlank()) return false;
        try {
            Kullanici kullanici = kullaniciRepository.findById(kullaniciId).orElse(null);
            if (kullanici == null || kullanici.getRole() == null) return false;
            if ("ADMIN".equalsIgnoreCase(kullanici.getRole())) return true;
            Rol rol = roluCoz(kullanici.getRole(), tenantId(kullanici.getSirketId()));
            if (rol == null || rol.getYetkiler() == null) return false;
            return rol.getYetkiler().stream().anyMatch(y -> kod.equalsIgnoreCase(y.getKod()));
        } catch (Exception e) {
            log.warn("Kullanici yetkisi kontrol edilemedi (kullaniciId={}, kod={}): {}", kullaniciId, kod, e.getMessage());
            return false;
        }
    }

    private Long tenantId(Long kullaniciSirketId) {
        Long aktif = tenantChecker.getCurrentSirketId();
        return aktif != null ? aktif : kullaniciSirketId;
    }

    /** Önce kiracı rolü, yoksa şablon rol. */
    private Rol roluCoz(String rolAdi, Long sirketId) {
        if (sirketId != null) {
            Rol tenantRolu = rolRepository.findByAdAndSirketId(rolAdi, sirketId).orElse(null);
            if (tenantRolu != null) return tenantRolu;
        }
        return rolRepository.findByAdAndSirketIdIsNull(rolAdi).orElse(null);
    }
}
