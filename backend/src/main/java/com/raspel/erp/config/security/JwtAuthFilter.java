package com.raspel.erp.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

import com.raspel.erp.repository.sistem.KullaniciRepository;
import com.raspel.erp.service.sistem.AktifOturumService;
import com.raspel.erp.service.sistem.ApiTokenService;
import com.raspel.erp.entity.sistem.Kullanici;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;
    private final KullaniciRepository kullaniciRepository;
    private final AktifOturumService aktifOturumService;
    private final ApiTokenService apiTokenService;
    private final com.raspel.erp.service.sube.SubeErisimService subeErisimService;

    /**
     * Sube uyeligi olan (kisitli) kullanicilar icin sirket geneli dashboard/rapor
     * uclari veri sizdirmamak icin reddedilir. Sube bazli rapor filtresi ileriki
     * rapor paketinde eklenene kadar guvenli varsayilan: 403.
     */
    private boolean raporKapsamiReddedilir(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String uri = request.getRequestURI();
        // İP7 perakende rapor uçları şube kapsamını servis içinde uygular; kısıtlı
        // kullanıcılar bu pakete erişebilir. Eski şirket geneli uçlar 403 kalır.
        if (uri != null && uri.startsWith("/api/raporlar/perakende")) return false;
        if (uri == null || !(uri.startsWith("/api/raporlar") || uri.startsWith("/api/dashboard"))) return false;
        if (subeErisimService == null) return false;
        Object kid = request.getAttribute("kullaniciId");
        Object sid = request.getAttribute("sirketId");
        if (!(kid instanceof Long) || !(sid instanceof Long)) return false;
        try {
            com.raspel.erp.service.sube.SubeErisimService.Erisim e =
                    subeErisimService.erisim((Long) kid, (Long) sid, subeErisimService.aktifRol());
            if (e != null && e.kisitli()) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"status\":403,\"kod\":\"SUBE_RAPOR_KAPSAMI\","
                        + "\"message\":\"Sube kisitli kullanicilar icin rapor gorunumu kullanilamiyor\"}");
                return true;
            }
        } catch (Exception ignored) {
            /* kapsam cozulemezse mevcut yetki zinciri devam eder */
        }
        return false;
    }

    /** Prometheus scrape icin paylasilan token (tanimliysa). Bos ise scrape devre disi. */
    @org.springframework.beans.factory.annotation.Value("${app.metrics.scrape-token:}")
    private String metricsScrapeToken;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // Log korelasyonu: her istek benzersiz bir iz (traceId) ile başlar ve
        // istek boyunca log satırlarına eklenir. Tenant/kullanıcı bilgisi token
        // çözüldükten sonra MDC'ye yazılır (aşağıda). Thread havuzu yeniden
        // kullanıldığı için MDC finally ile TEMİZLENMEZSE bir sonraki istek
        // yanlış şirket bilgisiyle loglanır (veri sızıntısı + yanlış teşhis).
        String traceId = java.util.UUID.randomUUID().toString();
        MDC.put("traceId", traceId);
        try {
            doFilterInternal(request, response, filterChain, traceId);
        } finally {
            MDC.remove("traceId");
            MDC.remove("sirketId");
            MDC.remove("kullaniciId");
            MDC.remove("jti");
        }
    }

    private void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain,
                                    String traceId) throws ServletException, IOException {
        // Prometheus scrape token'i: /actuator/prometheus icin PROMETHEUS rolu verir.
        if (metricsScrapeToken != null && !metricsScrapeToken.isBlank()
                && "/actuator/prometheus".equals(request.getRequestURI())
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String gelen = request.getHeader("X-Metrics-Token");
            if (gelen == null) {
                String bearer = request.getHeader("Authorization");
                if (bearer != null && bearer.startsWith("Bearer ")) gelen = bearer.substring(7);
            }
            if (metricsScrapeToken.equals(gelen)) {
                var auth = new UsernamePasswordAuthenticationToken(
                        "prometheus", null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_PROMETHEUS")));
                SecurityContextHolder.getContext().setAuthentication(auth);
                filterChain.doFilter(request, response);
                return;
            }
        }

        String authHeader = request.getHeader("Authorization");
        String token = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }

        if (token == null) {
            Cookie[] cookies = request.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if ("jwt".equals(cookie.getName())) {
                        token = cookie.getValue();
                        break;
                    }
                }
            }
        }

        // Kişisel erişim token'ı (REST API entegrasyonu): raspel_pat_ önekiyle gelir.
        if (token != null && token.startsWith("raspel_pat_")) {
            Kullanici kullanici = apiTokenService.tokenIleKullaniciBul(token);
            if (kullanici != null && Boolean.TRUE.equals(kullanici.getActive())
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(kullanici.getUsername());
                if (userDetails != null && userDetails.isEnabled()) {
request.setAttribute("kullaniciId", kullanici.getId());
                request.setAttribute("sirketId", kullanici.getSirketId());
                // REDTEAM/Faz1.3: "username" niteligi HICBIR YERDE set
                // edilmiyordu. PersonelMasrafTalepController:69,81 ve
                // MaasBordroController:112 bu niteligi okuyup null aliyor ve
                // sabit "Yonetici" fallback'ine dustugu icin onaylayan kolonu
                // HICBIR KISIYI tanimlamiyordu (denetim izi bozuk).
                request.setAttribute("username", kullanici.getUsername());
                MDC.put("kullaniciId", String.valueOf(kullanici.getId()));
                MDC.put("sirketId", String.valueOf(kullanici.getSirketId()));
                    request.setAttribute("displayName", kullanici.getDisplayName());
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails, null, userDetails.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    apiTokenService.sonKullanimGuncelle(token);
                    if (raporKapsamiReddedilir(request, response)) return;
                }
            }
            filterChain.doFilter(request, response);
            return;
        }

        if (token != null && jwtUtil.validateToken(token)) {
            // İptal edilmiş (sonlandırılmış) oturumların token'ı geçersizdir.
            request.setAttribute("jti", jwtUtil.getJtiFromToken(token));
            if (aktifOturumService.iptalEdilmis(jwtUtil.getJtiFromToken(token))) {
                filterChain.doFilter(request, response);
                return;
            }
            Long kullaniciId = jwtUtil.getUserIdFromToken(token);
            Long sirketId = jwtUtil.getSirketIdFromToken(token);
            // "En son giris kazanir": bu jti kullanicinin gecerli oturumu degilse reddedilir.
            if (!aktifOturumService.aktifOturumMu(kullaniciId, jwtUtil.getJtiFromToken(token))) {
                filterChain.doFilter(request, response);
                return;
            }
            if (kullaniciId != null) {
                request.setAttribute("kullaniciId", kullaniciId);
                MDC.put("kullaniciId", String.valueOf(kullaniciId));
            }
            if (sirketId != null) {
                request.setAttribute("sirketId", sirketId);
                // Log satirlarina sirketId eklenir: cok sirketli kullanimda
                // "hangi sirkette oldu" sorusu cevapsiz kalmaz.
                MDC.put("sirketId", String.valueOf(sirketId));
            }
            request.setAttribute("jti", jwtUtil.getJtiFromToken(token));
            MDC.put("jti", String.valueOf(jwtUtil.getJtiFromToken(token)));
            request.setAttribute("displayName", jwtUtil.getDisplayNameFromToken(token));
            // REDTEAM/Faz1.3: bkz. API token kolu. Onaylayan kisi adi artik
            // gercek JWT sahibini gosterir.
            request.setAttribute("username", jwtUtil.getUsernameFromToken(token));

            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                String username = jwtUtil.getUsernameFromToken(token);
                Long tokenVersion = jwtUtil.getTokenVersionFromToken(token);

                // Sifre degistirildiyse eski token'lar gecersizdir (tokenVersion kontrolu)
                boolean tokenGecerli = true;
                Kullanici dbKullanici = null;
                try {
                    dbKullanici = kullaniciRepository.findByUsername(username).orElse(null);
                    if (dbKullanici != null) {
                        long dbVersion = dbKullanici.getTokenVersion() != null ? dbKullanici.getTokenVersion() : 0L;
                        if (tokenVersion != null && tokenVersion.longValue() != dbVersion) {
                            tokenGecerli = false;
                        }
                    }
                } catch (Exception ignored) {
                    // Kullanici bulunamazsa tokenGecerli kalir, loadUserByUsername asagida hata verir
                }

                // Faz 0.2: Token'daki sirketId claim'i kullanicinin GERCEK uyeligiyle
                // eslesmeli. ADMIN tum firmalari secebildigi icin muaftir. Aksi halde
                // sirketten cikarilan kullanicinin eski JWT'si o sirketin verisine
                // erismeye devam ederdi.
                if (tokenGecerli && dbKullanici != null && sirketId != null
                        && !"ADMIN".equals(dbKullanici.getRole())
                        && !sirketId.equals(dbKullanici.getSirketId())) {
                    try {
                        if (!kullaniciRepository.sirketUyeligiVarMi(username, sirketId)) {
                            tokenGecerli = false;
                        }
                    } catch (Exception ignored) {
                        // DB hatasinda tokenVersion/aktifOturum kontrolleri devrede kalir.
                    }
                }

                if (!tokenGecerli) {
                    filterChain.doFilter(request, response);
                    return;
                }

                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                if (userDetails != null && userDetails.isEnabled()) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails, null, userDetails.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
            if (raporKapsamiReddedilir(request, response)) return;
        }

        filterChain.doFilter(request, response);
    }
}
