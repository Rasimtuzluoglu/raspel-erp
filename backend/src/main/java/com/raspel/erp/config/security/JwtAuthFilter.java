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
     * Sube kisitini istek kapsamina yazar. Kisitli kullanicilar icin dashboard ve
     * rapor servisleri bu kapsami uygular; kisiti olmayan (ADMIN / uyeligi
     * bulunmayan) kullanicilarda ThreadLocal temizlenir ve eski sirket geneli
     * davranis korunur.
     *
     * <p>Yetkisiz bir {@code X-Sube-Id} basligi gelirse 403 doner; mevcut
     * guvenlik zinciri de ayni kurali uygular.</p>
     */
    private boolean kapsamBaslat(HttpServletRequest request, HttpServletResponse response, Long sirketId)
            throws IOException {
        if (subeErisimService == null) {
            com.raspel.erp.service.sube.SubeKapsamYardimcisi.temizle();
            return true;
        }
        try {
            Long sirket = sirketId != null ? sirketId : (Long) request.getAttribute("sirketId");
            com.raspel.erp.service.sube.SubeErisimService.Kapsam kapsam =
                    subeErisimService.kapsam(request, sirket);
            com.raspel.erp.service.sube.SubeKapsamYardimcisi.baslat(kapsam);
            return true;
        } catch (org.springframework.security.access.AccessDeniedException e) {
            com.raspel.erp.service.sube.SubeKapsamYardimcisi.temizle();
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"status\":403,\"kod\":\"SUBE_ERISIM_YOK\","
                    + "\"message\":\"Bu subeye erisim yetkiniz yok\"}");
            return false;
        } catch (Exception ignored) {
            com.raspel.erp.service.sube.SubeKapsamYardimcisi.temizle();
            return true;
        }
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
            com.raspel.erp.service.sube.SubeKapsamYardimcisi.temizle();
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
                    if (!kapsamBaslat(request, response, kullanici.getSirketId())) return;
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
            if (!kapsamBaslat(request, response, sirketId)) return;
        }

        filterChain.doFilter(request, response);
    }
}
