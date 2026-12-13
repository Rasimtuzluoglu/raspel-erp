package com.raspel.erp.service.sistem;

import com.raspel.erp.config.TenantChecker;
import com.raspel.erp.config.security.YetkiKontrol;
import com.raspel.erp.dto.sistem.SirketDTO;
import com.raspel.erp.entity.sistem.Kullanici;
import com.raspel.erp.entity.sistem.Rol;
import com.raspel.erp.entity.sistem.Sirket;
import com.raspel.erp.entity.sistem.Yetki;
import com.raspel.erp.exception.ResourceNotFoundException;
import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.repository.sistem.RolRepository;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.repository.sistem.YetkiRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V191: {@code sistem.rol} tenant kapsamı — H2 üzerinde uçtan uca.
 *
 * <p>Doğrulananlar:
 * <ul>
 *   <li>iki kiracıdan birinin rol değişikliği diğerine sızmaz (YetkiKontrol ile),</li>
 *   <li>yeni şirket varsayılan (şablon) rollerle açılır,</li>
 *   <li>kiracıda rol yoksa şablon rolüne düşülür (geri uyumluluk),</li>
 *   <li>başka kiracının rolünü güncelleme 404; kendi rolü ve platform yöneticisi serbest.</li>
 * </ul>
 */
@SpringBootTest(properties = {
        "app.platform.admin-users=platform-admin-h2",
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@ActiveProfiles("test")
@Transactional
class RolTenantKapsamH2Test {

    @Autowired private YetkiService yetkiService;
    @Autowired private SirketService sirketService;
    @Autowired private RolRepository rolRepository;
    @Autowired private YetkiRepository yetkiRepository;
    @Autowired private SirketRepository sirketRepository;
    @Autowired private KullaniciRepository kullaniciRepository;
    @Autowired private YetkiKontrol yetkiKontrol;
    @Autowired private TenantChecker tenantChecker;

    @AfterEach
    void temizle() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    // ---------- 1) Kiracı izolasyonu ----------

    @Test
    void ikiSirket_rolYetkileriBirbirineSizmaz() {
        Long a = sirketOlustur("Tenant A");
        Long b = sirketOlustur("Tenant B");
        yetkiService.rolSablonlariniKopyala(a);
        yetkiService.rolSablonlariniKopyala(b);

        kullaniciOlustur("tenant-a-user", "USER", a);
        kullaniciOlustur("tenant-b-user", "USER", b);

        Rol aUser = rolRepository.findByAdAndSirketId("USER", a).orElseThrow();
        assertFalse(yetkilerde(aUser, "FATURA_DELETE"), "Şablon USER rolünde FATURA_DELETE olmamalı");

        // A kiracısının ADMIN'i kendi USER rolüne FATURA_DELETE ekler.
        // (@SpringBootTest MOCK ortamında istek bağlamı vardır; tenant'ı açıkça kur.)
        tenantBaglami(a);
        Set<Long> yeniYetkiler = new HashSet<>(yetkiIdleri(aUser));
        yeniYetkiler.add(yetkiId("FATURA_DELETE"));
        yetkiService.rolYetkileriniGuncelle(aUser.getId(), yeniYetkiler);

        // YetkiKontrol, kullanıcının kendi şirketine göre çözümlesin.
        RequestContextHolder.resetRequestAttributes();

        assertTrue(yetkiKontrol.kontrol(giris("tenant-a-user", "USER"), "FATURA_DELETE"),
                "A kiracısının kullanıcısı yeni yetkiyi almalı");
        assertFalse(yetkiKontrol.kontrol(giris("tenant-b-user", "USER"), "FATURA_DELETE"),
                "A kiracısının rol değişikliği B kiracısına sızmamalı");

        Rol bUser = rolRepository.findByAdAndSirketId("USER", b).orElseThrow();
        assertFalse(yetkilerde(bUser, "FATURA_DELETE"),
                "B kiracısının rolü DB'de değişmemeli");
    }

    @Test
    void tumRolleriGetir_sadeceAktifTenantRolleriniDoner() {
        Long a = sirketOlustur("Tenant A2");
        Long b = sirketOlustur("Tenant B2");
        yetkiService.rolSablonlariniKopyala(a);
        yetkiService.rolSablonlariniKopyala(b);

        tenantBaglami(b);
        List<Rol> roller = yetkiService.tumRolleriGetir();

        assertFalse(roller.isEmpty());
        assertTrue(roller.stream().allMatch(r -> b.equals(r.getSirketId())),
                "Yalnızca aktif kiracının rolleri dönmeli");
        assertTrue(roller.stream().noneMatch(r -> r.getSirketId() == null),
                "Global şablonlar kiracı listesine sızmamalı");
    }

    // ---------- 2) Yeni şirket ----------

    @Test
    void yeniSirket_varsayilanRollerleAcilir() {
        platformAdminGirisi();
        long sablonSayisi = rolRepository.findBySirketIdIsNull().size();
        assertTrue(sablonSayisi > 0, "Şablon roller mevcut olmalı (seed)");

        SirketDTO dto = SirketDTO.builder().ad("Yeni Kiracı").build();
        SirketDTO olusan = sirketService.olustur(dto);

        List<Rol> kopyalar = rolRepository.findBySirketId(olusan.getId());
        assertEquals(sablonSayisi, kopyalar.size(), "Tüm şablon roller kopyalanmalı");
        assertEquals(sablonSayisi, rolRepository.countBySirketId(olusan.getId()));
        Rol admin = rolRepository.findByAdAndSirketId("ADMIN", olusan.getId()).orElseThrow();
        assertFalse(admin.getYetkiler().isEmpty(), "Kopyalanan rollere yetkiler de kopyalanmalı");
    }

    // ---------- 3) Geri uyumluluk: şablon fallback ----------

    @Test
    void tenanttaRolYoksaSablonRolCozulur() {
        Long yeni = sirketOlustur("Kopyasız Kiracı"); // rol kopyası ÜRETİLMEZ
        kullaniciOlustur("kopyasiz-user", "USER", yeni);

        assertTrue(rolRepository.findBySirketId(yeni).isEmpty());
        Rol sablon = rolRepository.findByAdAndSirketIdIsNull("USER").orElseThrow();
        assertTrue(yetkilerde(sablon, "STOK_READ"));

        assertTrue(yetkiKontrol.kontrol(giris("kopyasiz-user", "USER"), "STOK_READ"),
                "Kiracı rolü yoksa şablon rolüne düşülmeli (geri uyumluluk)");
    }

    // ---------- 4) Güncelleme kapsamı ----------

    @Test
    void baskaTenantRoluGuncellenemez_404() {
        Long a = sirketOlustur("Tenant A3");
        Long b = sirketOlustur("Tenant B3");
        yetkiService.rolSablonlariniKopyala(a);
        yetkiService.rolSablonlariniKopyala(b);
        Rol aUser = rolRepository.findByAdAndSirketId("USER", a).orElseThrow();

        tenantBaglami(b); // aktif tenant B

        assertThrows(ResourceNotFoundException.class,
                () -> yetkiService.rolYetkileriniGuncelle(aUser.getId(), Set.of(yetkiId("FATURA_DELETE"))));
    }

    @Test
    void kendiTenantRoluGuncellenebilir() {
        Long b = sirketOlustur("Tenant B4");
        yetkiService.rolSablonlariniKopyala(b);
        Rol bUser = rolRepository.findByAdAndSirketId("USER", b).orElseThrow();

        tenantBaglami(b);

        Rol guncel = yetkiService.rolYetkileriniGuncelle(bUser.getId(), Set.of(yetkiId("FATURA_DELETE")));

        assertTrue(yetkilerde(guncel, "FATURA_DELETE"));
        assertEquals(1, guncel.getYetkiler().size());
    }

    @Test
    void platformYoneticisiBaskaTenantRolunuGuncelleyebilir() {
        Long a = sirketOlustur("Tenant A5");
        yetkiService.rolSablonlariniKopyala(a);
        Rol aUser = rolRepository.findByAdAndSirketId("USER", a).orElseThrow();
        platformAdminGirisi();

        Rol guncel = yetkiService.rolYetkileriniGuncelle(aUser.getId(), Set.of(yetkiId("FATURA_DELETE")));

        assertTrue(yetkilerde(guncel, "FATURA_DELETE"));
    }

    @Test
    void sablonRolTenantAktoruTarafindanGuncellenemez() {
        Rol sablon = rolRepository.findByAdAndSirketIdIsNull("USER").orElseThrow();
        Long b = sirketOlustur("Tenant B5");
        tenantBaglami(b);

        assertThrows(ResourceNotFoundException.class,
                () -> yetkiService.rolYetkileriniGuncelle(sablon.getId(), Set.of(yetkiId("FATURA_DELETE"))));
    }

    /** TenantChecker'ın beklediği istek bağlamını kurar (JwtAuthFilter ile aynı nitelik). */
    private void tenantBaglami(Long sirketId) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setAttribute("sirketId", sirketId);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        assertTrue(tenantChecker.hasRequestContext());
    }

    private UsernamePasswordAuthenticationToken giris(String username, String rol) {
        return new UsernamePasswordAuthenticationToken(username, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }

    /** Platform yöneticisi: beyaz listedeki (test property) kullanıcı, DB'de aktif ADMIN. */
    private void platformAdminGirisi() {
        if (kullaniciRepository.findByUsername("platform-admin-h2").isEmpty()) {
            kullaniciOlustur("platform-admin-h2", "ADMIN", null);
        }
        SecurityContextHolder.getContext().setAuthentication(
                giris("platform-admin-h2", "ADMIN"));
    }

    private Long sirketOlustur(String ad) {
        return sirketRepository.save(Sirket.builder()
                .ad(ad)
                .aktif(true)
                .build()).getId();
    }

    private Kullanici kullaniciOlustur(String username, String rol, Long sirketId) {
        return kullaniciRepository.save(Kullanici.builder()
                .username(username)
                .password("x")
                .displayName(username)
                .role(rol)
                .sirketId(sirketId)
                .active(true)
                .build());
    }

    private boolean yetkilerde(Rol rol, String kod) {
        return rol.getYetkiler() != null && rol.getYetkiler().stream()
                .anyMatch(y -> kod.equals(y.getKod()));
    }

    private Set<Long> yetkiIdleri(Rol rol) {
        Set<Long> idler = new HashSet<>();
        if (rol.getYetkiler() != null) {
            rol.getYetkiler().forEach(y -> idler.add(y.getId()));
        }
        return idler;
    }

    private Long yetkiId(String kod) {
        return yetkiRepository.findAll().stream()
                .filter(y -> kod.equals(y.getKod()))
                .map(Yetki::getId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Yetki kodu yok: " + kod));
    }
}
