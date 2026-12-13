package com.raspel.erp.config.security;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.Rol;
import com.raspel.erp.entity.sistem.Yetki;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.RolRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class YetkiKontrolTest {

    @Mock private KullaniciRepository kullaniciRepository;
    @Mock private RolRepository rolRepository;
    @Mock private TenantChecker tenantChecker;
    @InjectMocks private YetkiKontrol yetkiKontrol;

    @org.junit.jupiter.api.BeforeEach
    void varsayilanTenantYok() {
        // Mockito Long sarmalayıcısı için null değil 0 döner; istek bağlamının
        // yokluğu null ile temsil edilir (kullanıcının kendi şirketi kullanılır).
        org.mockito.Mockito.lenient().when(tenantChecker.getCurrentSirketId()).thenReturn(null);
    }

    private UsernamePasswordAuthenticationToken auth(String rol) {
        return new UsernamePasswordAuthenticationToken("kullanici", null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }

    @Test
    void adminHerKoduGecebilir() {
        assertTrue(yetkiKontrol.kontrol(auth("ADMIN"), "STOK_DELETE"));
    }

    @Test
    void rolYetkileriKodaGoreDegerlendirilir() {
        Kullanici k = new Kullanici();
        k.setUsername("kullanici");
        k.setRole("DEPO");
        Rol rol = new Rol();
        rol.setAd("DEPO");
        rol.setYetkiler(Set.of(Yetki.builder().kod("STOK_DELETE").build()));
        when(kullaniciRepository.findByUsername("kullanici")).thenReturn(Optional.of(k));
        // V191: kullanıcının şirketi yok → şablon rol kullanılır.
        when(rolRepository.findByAdAndSirketIdIsNull("DEPO")).thenReturn(Optional.of(rol));

        assertTrue(yetkiKontrol.kontrol(auth("USER"), "STOK_DELETE"));
        assertFalse(yetkiKontrol.kontrol(auth("USER"), "FATURA_DELETE"));
    }

    @Test
    void kullaniciBulunamazsaReddeder() {
        when(kullaniciRepository.findByUsername("kullanici")).thenReturn(Optional.empty());
        assertFalse(yetkiKontrol.kontrol(auth("USER"), "STOK_DELETE"));
    }

    @Test
    void bosKodReddeder() {
        assertFalse(yetkiKontrol.kontrol(auth("USER"), " "));
        assertFalse(yetkiKontrol.kontrol(null, "STOK_DELETE"));
    }

    /**
     * V191 çözümleme sırası: önce (ad, kullanıcının şirketi), varsa o kullanılır
     * ve şablondaki daha geniş yetkiler kullanıcıya sızmaz.
     */
    @Test
    void kiraciRolu_sablondanOnceCozulur() {
        Kullanici k = new Kullanici();
        k.setUsername("kullanici");
        k.setRole("USER");
        k.setSirketId(1L);
        Rol kiraciRolu = Rol.builder().id(10L).ad("USER").sirketId(1L)
                .yetkiler(Set.of(Yetki.builder().kod("STOK_READ").build())).build();
        when(kullaniciRepository.findByUsername("kullanici")).thenReturn(Optional.of(k));
        when(rolRepository.findByAdAndSirketId("USER", 1L)).thenReturn(Optional.of(kiraciRolu));

        assertTrue(yetkiKontrol.kontrol(auth("USER"), "STOK_READ"));
        assertFalse(yetkiKontrol.kontrol(auth("USER"), "FATURA_DELETE"),
                "Şablon rolün yetkileri kiracı rolüne sızmamalı");
    }

    /** Aktif tenant (istek bağlamı) kullanıcının kendi şirketinden önce gelir. */
    @Test
    void aktifTenant_kullaniciSirketindenOnceGelir() {
        Kullanici k = new Kullanici();
        k.setUsername("kullanici");
        k.setRole("USER");
        k.setSirketId(1L);
        Rol aktifTenantRolu = Rol.builder().id(20L).ad("USER").sirketId(2L)
                .yetkiler(Set.of(Yetki.builder().kod("FATURA_DELETE").build())).build();
        when(kullaniciRepository.findByUsername("kullanici")).thenReturn(Optional.of(k));
        when(tenantChecker.getCurrentSirketId()).thenReturn(2L);
        when(rolRepository.findByAdAndSirketId("USER", 2L)).thenReturn(Optional.of(aktifTenantRolu));

        assertTrue(yetkiKontrol.kontrol(auth("USER"), "FATURA_DELETE"));
    }

    /** Ne kiracı ne şablon rol varsa fail-closed: reddedilir. */
    @Test
    void rolYoksaFailClosed() {
        Kullanici k = new Kullanici();
        k.setUsername("kullanici");
        k.setRole("BILINMEYEN");
        k.setSirketId(1L);
        when(kullaniciRepository.findByUsername("kullanici")).thenReturn(Optional.of(k));
        when(rolRepository.findByAdAndSirketId("BILINMEYEN", 1L)).thenReturn(Optional.empty());
        when(rolRepository.findByAdAndSirketIdIsNull("BILINMEYEN")).thenReturn(Optional.empty());

        assertFalse(yetkiKontrol.kontrol(auth("USER"), "STOK_READ"));
    }

    /** Kiracı rolü yoksa şablon rolüne düşülür (geri uyumluluk). */
    @Test
    void kiraciRoluYoksaSablonRoluKullanilir() {
        Kullanici k = new Kullanici();
        k.setUsername("kullanici");
        k.setRole("USER");
        k.setSirketId(5L);
        Rol sablon = Rol.builder().id(1L).ad("USER")
                .yetkiler(Set.of(Yetki.builder().kod("STOK_READ").build())).build();
        when(kullaniciRepository.findByUsername("kullanici")).thenReturn(Optional.of(k));
        when(rolRepository.findByAdAndSirketId("USER", 5L)).thenReturn(Optional.empty());
        when(rolRepository.findByAdAndSirketIdIsNull("USER")).thenReturn(Optional.of(sablon));

        assertTrue(yetkiKontrol.kontrol(auth("USER"), "STOK_READ"));
    }
}
