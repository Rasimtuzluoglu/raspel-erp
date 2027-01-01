package com.raspel.erp.controller.sistem;

import com.raspel.erp.dto.sistem.KullaniciDTO;
import com.raspel.erp.dto.sistem.LoginRequest;
import com.raspel.erp.dto.sistem.LoginResponse;
import com.raspel.erp.dto.sistem.SifreDegistirRequest;
import com.raspel.erp.dto.sistem.AktifOturumDTO;
import com.raspel.erp.service.sistem.KullaniciService;
import com.raspel.erp.service.sistem.AktifOturumService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import com.raspel.erp.dto.sistem.SifreSifirlaRequest;
import com.raspel.erp.dto.sistem.TwoFactorDTO;
import com.raspel.erp.dto.sistem.TwoFactorGirisRequest;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

@Tag(name = "Kullanıcılar", description = "Kullanıcı yönetimi ve kimlik doğrulama API")
@RestController
@RequestMapping("/api/kullanicilar")
@RequiredArgsConstructor
@Slf4j
public class KullaniciController {

    private final KullaniciService kullaniciService;
    private final AktifOturumService aktifOturumService;
    private final com.raspel.erp.service.sistem.QRService qrService;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.jwt.expiration-ms:86400000}")
    private long jwtExpirationMs;

    @Value("${app.jwt.remember-me-ms:604800000}")
    private long rememberMeMs;

    @GetMapping
    @Operation(summary = "Tüm kullanıcıları getir", description = "Tüm kullanıcıları listeler (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<KullaniciDTO>> tumu(HttpServletRequest request, @PageableDefault(size = 50) Pageable pageable) {
        Long sirketId = (Long) request.getAttribute("sirketId");
        return ResponseEntity.ok(kullaniciService.tumunuGetir(sirketId, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "ID'ye göre kullanıcı getir", description = "Kullanıcı ID'sine göre detayları getirir (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<KullaniciDTO> getir(@PathVariable Long id) { return ResponseEntity.ok(kullaniciService.getir(id)); }

    @PostMapping
    @Operation(summary = "Yeni kullanıcı oluştur", description = "Yeni bir kullanıcı oluşturur (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<KullaniciDTO> olustur(@RequestBody @jakarta.validation.Valid KullaniciDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kullaniciService.olustur(dto));
    }

    @GetMapping("/{id}/subeler")
    @Operation(summary = "Kullanıcı şube ataması", description = "Kullanıcının atanmış şubelerini ve varsayılan şubeyi döndürür (ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<KullaniciDTO> subeleriGetir(@PathVariable Long id) {
        return ResponseEntity.ok(kullaniciService.getir(id));
    }

    @PutMapping("/{id}/subeler")
    @Operation(summary = "Kullanıcı şube ataması", description = "Kullanıcının erişebileceği şubeleri ve varsayılan şubeyi belirler (ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<KullaniciDTO> subeAta(@PathVariable Long id,
                                                 @Valid @RequestBody com.raspel.erp.dto.sistem.KullaniciSubeAtamaDTO dto) {
        return ResponseEntity.ok(kullaniciService.subeAta(id, dto));
    }

    @PutMapping("/{id}/sube-ata")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<KullaniciDTO> subeAtaAlias(@PathVariable Long id,
                                                     @Valid @RequestBody com.raspel.erp.dto.sistem.KullaniciSubeAtamaDTO dto) {
        return subeAta(id, dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Kullanıcı güncelle", description = "Kullanıcı bilgilerini günceller (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<KullaniciDTO> guncelle(@PathVariable Long id, @Valid @RequestBody KullaniciDTO dto) {
        return ResponseEntity.ok(kullaniciService.guncelle(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Kullanıcı sil", description = "Kullanıcıyı siler (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> sil(@PathVariable Long id) { kullaniciService.sil(id); return ResponseEntity.noContent().build(); }

    @PutMapping("/sifre-degistir")
    @Operation(summary = "Şifre değiştir", description = "Oturum açmış kullanıcının şifresini değiştirir")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> sifreDegistir(@Valid @RequestBody SifreDegistirRequest req, HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        kullaniciService.sifreDegistir(kullaniciId, req);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/sifre-sifirla")
    @Operation(summary = "Şifre sıfırla", description = "Belirtilen kullanıcının şifresini sıfırlar (yalnızca ADMIN)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> sifreSifirla(@Valid @RequestBody com.raspel.erp.dto.sistem.SifreSifirlaRequest req) {
        kullaniciService.sifreSifirla(req);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/sifre-sifirlama-talebi")
    @Operation(summary = "Şifre sıfırlama talebi", description = "Kullanıcı adına kayıtlı e-posta adresine tek kullanımlık sıfırlama bağlantısı gönderir")
    public ResponseEntity<java.util.Map<String, String>> sifreSifirlamaTalebi(
            @Valid @RequestBody com.raspel.erp.dto.sistem.SifreSifirlaTalepRequest req) {
        kullaniciService.sifreSifirlamaTalebi(req.getUsername());
        return ResponseEntity.ok(java.util.Map.of("message",
                "Eğer bu kullanıcı için bir e-posta tanımlıysa sıfırlama bağlantısı gönderildi."));
    }

    @PostMapping("/sifre-sifirlama-onayla")
    @Operation(summary = "Şifre sıfırlamayı onayla", description = "E-posta ile gelen token ile yeni şifreyi belirler")
    public ResponseEntity<java.util.Map<String, String>> sifreSifirlamaOnayla(
            @Valid @RequestBody com.raspel.erp.dto.sistem.SifreSifirlaOnayRequest req) {
        kullaniciService.sifreSifirlamaOnayla(req.getToken(), req.getYeniSifre());
        return ResponseEntity.ok(java.util.Map.of("message", "Şifreniz başarıyla güncellendi."));
    }

    @PostMapping("/setup-2fa")
    @Operation(summary = "2FA Kurulumu", description = "Oturum açmış kullanıcı için gerçek TOTP secret ve otpauth URI üretir")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.raspel.erp.dto.sistem.TwoFactorDTO> setup2FA(HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(kullaniciService.setupTwoFactor(kullaniciId));
    }

    @GetMapping("/2fa-qr")
    @Operation(summary = "2FA QR görseli",
            description = "otpauth URI'sini taranabilir QR PNG olarak döndürür (authenticator uygulamaları için).")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> ikiFaQr(@RequestParam String icerik) {
        if (icerik == null || !icerik.startsWith("otpauth://")) {
            return ResponseEntity.badRequest().build();
        }
        byte[] png = qrService.qrPng(icerik, 220);
        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.IMAGE_PNG)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(png);
    }

    @PostMapping("/enable-2fa")
    @Operation(summary = "2FA Etkinleştir", description = "TOTP doğrulama kodunu kontrol edip 2FA'yi aktif eder")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> enable2FA(@jakarta.validation.Valid @RequestBody com.raspel.erp.dto.sistem.TwoFactorDTO dto, HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        kullaniciService.enableTwoFactor(kullaniciId, dto.getCode());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/disable-2fa")
    @Operation(summary = "2FA Devre Dışı", description = "TOTP kodunu doğrulayıp 2FA'yi kapatır")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> disable2FA(@jakarta.validation.Valid @RequestBody com.raspel.erp.dto.sistem.TwoFactorDTO dto, HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        kullaniciService.disableTwoFactor(kullaniciId, dto.getCode());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/ben")
    @Operation(summary = "Mevcut kullanıcı", description = "Oturum açmış kullanıcının bilgilerini getirir")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<KullaniciDTO> ben(HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(kullaniciService.getir(kullaniciId));
    }

    @PutMapping("/ben")
    @Operation(summary = "Profil güncelle", description = "Oturum açmış kullanıcının kendi profilini güncellemesine izin verir")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<KullaniciDTO> beniGuncelle(@RequestBody KullaniciDTO dto, HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(kullaniciService.profilGuncelle(kullaniciId, dto));
    }

    @PostMapping("/giris-2fa")
    @Operation(summary = "2FA giriş adımı", description = "Kullanıcı adı/şifre sonrası 2FA kodunu doğrulayıp JWT token döndürür")
    public ResponseEntity<LoginResponse> giris2fa(@RequestBody @jakarta.validation.Valid com.raspel.erp.dto.sistem.TwoFactorGirisRequest req,
                                                  HttpServletResponse response) {
        LoginResponse loginResponse = kullaniciService.giris2faTamamla(req);
        jwtCookieEkle(response, loginResponse.getToken(), Boolean.TRUE.equals(req.getRememberMe()));
        return ResponseEntity.ok(loginResponse);
    }

    @PostMapping("/giris-sirket")
    @Operation(summary = "Şirket seçerek girişi tamamla", description = "Kullanıcı adı/şifre doğrulama sonrası şirket seçip JWT token alır")
    public ResponseEntity<LoginResponse> girisSirket(@RequestBody @jakarta.validation.Valid
                                                          com.raspel.erp.dto.sistem.GirisSirketRequest req,
                                                      HttpServletResponse response) {
        String girisToken = req.getGirisToken();
        Long sirketId = req.getSirketId();
        boolean rememberMe = Boolean.TRUE.equals(req.getRememberMe());
        LoginResponse loginResponse = kullaniciService.girisSirket(girisToken, sirketId, rememberMe);
        jwtCookieEkle(response, loginResponse.getToken(), rememberMe);
        return ResponseEntity.ok(loginResponse);
    }

    @GetMapping("/giris/sirket-profili")
    @Operation(summary = "Giris oncesi sirket marka profili",
            description = "Sirket koduna gore yalnizca giris ekraninda kullanilacak renk paleti indeksini dondurur")
    public ResponseEntity<java.util.Map<String, Object>> girisSirketProfili(@RequestParam String kod) {
        return ResponseEntity.ok(kullaniciService.girisSirketProfili(kod));
    }

    @PostMapping("/giris")
    @Operation(summary = "Kullanıcı girişi", description = "Kullanıcı adı ve şifre ile giriş yapar, JWT token döndürür")
    public ResponseEntity<LoginResponse> giris(@RequestBody @jakarta.validation.Valid LoginRequest req,
                                                HttpServletResponse response) {
        LoginResponse loginResponse = kullaniciService.giris(req);
        jwtCookieEkle(response, loginResponse.getToken(), Boolean.TRUE.equals(req.getRememberMe()));
        return ResponseEntity.ok(loginResponse);
    }

    @PostMapping("/cikis")
    @Operation(summary = "Çıkış", description = "JWT cookie'sini temizler ve mevcut oturumu iptal eder")
    public ResponseEntity<Void> cikis(HttpServletRequest request, HttpServletResponse response) {
        Object jti = request.getAttribute("jti");
        Long cikanKullaniciId = (Long) request.getAttribute("kullaniciId");
        if (jti instanceof String s && !s.isBlank()) {
            try {
                aktifOturumService.oturumIptal(s);
                aktifOturumService.aktifOturumTemizle(cikanKullaniciId, s);
            } catch (Exception ignored) {
                // oturum kaydı yoksa yoksay
            }
        }
        ResponseCookie temiz = ResponseCookie.from("jwt", "")
                .httpOnly(true).secure(cookieSecure).sameSite("Strict").path("/").maxAge(0).build();
        response.addHeader(HttpHeaders.SET_COOKIE, temiz.toString());
        // Stateless JWT'de CSRF token'i de oturumla birlikte sonlanir; yeni
        // oturumda token yeniden uretilir.
        ResponseCookie xsrfTemiz = ResponseCookie.from("XSRF-TOKEN", "")
                .httpOnly(false).secure(cookieSecure).sameSite("Strict").path("/").maxAge(0).build();
        response.addHeader(HttpHeaders.SET_COOKIE, xsrfTemiz.toString());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/aktif-oturumlar")
    @Operation(summary = "Aktif oturumlar", description = "Oturum açmış kullanıcının veya (admin için) tüm kullanıcıların aktif oturumlarını listeler")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<AktifOturumDTO>> aktifOturumlar(HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        boolean admin = request.isUserInRole("ROLE_ADMIN");
        return ResponseEntity.ok(aktifOturumService.aktifOturumlar(kullaniciId, admin));
    }

    @DeleteMapping("/oturum/{jti}")
    @Operation(summary = "Oturum sonlandır", description = "Belirtilen oturumu iptal eder (admin veya oturum sahibi)")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> oturumIptal(@PathVariable String jti, HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        boolean admin = request.isUserInRole("ROLE_ADMIN");
        AktifOturumDTO oturum = aktifOturumService.oturumGetir(jti);
        if (!admin && oturum != null && oturum.getKullaniciId() != null
                && !oturum.getKullaniciId().equals(kullaniciId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        aktifOturumService.oturumIptal(jti);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/bildirim-tercihleri")
    @Operation(summary = "Bildirim tercihlerini getir", description = "Oturum açmış kullanıcının bildirim tercihlerini döndürür")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<String>> bildirimTercihleriGetir(HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(kullaniciService.bildirimTercihleriGetir(kullaniciId));
    }

    @PutMapping("/bildirim-tercihleri")
    @Operation(summary = "Bildirim tercihlerini güncelle", description = "Oturum açmış kullanıcının bildirim tercihlerini günceller")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<String>> bildirimTercihleriGuncelle(@RequestBody List<String> tercihler, HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(kullaniciService.bildirimTercihleriGuncelle(kullaniciId, tercihler));
    }

    @GetMapping("/sirketlerim")
    @Operation(summary = "Şirketlerim", description = "Oturum açmış kullanıcının erişebileceği şirketleri döndürür")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<com.raspel.erp.dto.sistem.SirketDTO>> sirketlerim(HttpServletRequest request) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        return ResponseEntity.ok(kullaniciService.sirketlerim(kullaniciId));
    }

    @PostMapping("/sirket-degistir")
    @Operation(summary = "Şirket değiştir", description = "Oturum açıkken şirketi değiştirir ve yeni JWT token döndürür")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoginResponse> sirketDegistir(@RequestBody @jakarta.validation.Valid
                                                            com.raspel.erp.dto.sistem.SirketDegistirRequest req,
                                                        HttpServletRequest request,
                                                        HttpServletResponse response) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        Long sirketId = req.getSirketId();
        boolean rememberMe = Boolean.TRUE.equals(req.getRememberMe());
        LoginResponse loginResponse = kullaniciService.sirketDegistir(kullaniciId, sirketId, rememberMe);
        jwtCookieEkle(response, loginResponse.getToken(), rememberMe);
        return ResponseEntity.ok(loginResponse);
    }

    @PostMapping("/oturum-uzat")
    @Operation(summary = "Oturumu uzat", description = "Süresi dolmak üzere olan oturuma 30 dakika ekler")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LoginResponse> oturumUzat(
            @CookieValue(value = "jwt", required = false) String jwtToken,
            HttpServletRequest request,
            HttpServletResponse response) {
        Long kullaniciId = (Long) request.getAttribute("kullaniciId");
        String mevcutToken = jwtToken;
        if (mevcutToken == null || mevcutToken.isBlank()) {
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) mevcutToken = auth.substring(7);
        }
        LoginResponse loginResponse = kullaniciService.oturumUzat(kullaniciId, mevcutToken);
        jwtCookieEkle(response, loginResponse.getToken());
        return ResponseEntity.ok(loginResponse);
    }

    private void jwtCookieEkle(HttpServletResponse response, String token) {
        jwtCookieEkle(response, token, false);
    }

    /**
     * JWT cookie'sini ekler. rememberMe false ise oturum cookie'si (sekme kapanınca silinir),
     * true ise kalıcı cookie (Max-Age) yazılır.
     */
    private void jwtCookieEkle(HttpServletResponse response, String token, boolean rememberMe) {
        if (token == null || token.isBlank()) return;
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from("jwt", token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                .path("/");
        if (rememberMe) {
            builder.maxAge(rememberMeMs / 1000);
        }
        response.addHeader(HttpHeaders.SET_COOKIE, builder.build().toString());
    }
}