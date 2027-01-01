package com.raspel.erp.config.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final KurulumGuardFilter kurulumGuardFilter;
    private final ActuatorGuvenlik actuatorGuvenlik;

    @Value("${app.cors.allowed-origins:http://localhost:*}")
    private String allowedOrigins;

    @Value("${app.security.https-only:false}")
    private boolean httpsOnly;

    @Value("${app.security.csrf.enabled:true}")
    private boolean csrfEnabled;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(headers -> headers
                .frameOptions(frame -> frame.deny())
                .contentTypeOptions(org.springframework.security.config.Customizer.withDefaults())
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'none'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'"))
                .referrerPolicy(ref -> ref.policy(
                        org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .httpStrictTransportSecurity(hsts -> hsts
                        .includeSubDomains(true)
                        .maxAgeInSeconds(31536000))
                .addHeaderWriter(new org.springframework.security.web.header.writers.StaticHeadersWriter(
                        "Cross-Origin-Opener-Policy", "same-origin"))
                .addHeaderWriter(new org.springframework.security.web.header.writers.StaticHeadersWriter(
                        "Cross-Origin-Resource-Policy", "same-origin"))
                .addHeaderWriter(new org.springframework.security.web.header.writers.StaticHeadersWriter(
                        "X-Permitted-Cross-Domain-Policies", "none"))
                .permissionsPolicy(pol -> pol.policy("camera=(self), microphone=(self), geolocation=(self)"))
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/kullanicilar/giris",
                        "/api/kullanicilar/giris/sirket-profili",
                        "/api/kullanicilar/giris-2fa",
                        "/api/kullanicilar/giris-sirket",
                        "/api/kullanicilar/sifre-sifirlama-talebi",
                        "/api/kullanicilar/sifre-sifirlama-onayla",
                        "/api/kullanicilar/cikis").permitAll()
                .requestMatchers("/api/durum").permitAll()
                // Passkey parolasiz giris uclari (kayit/liste/silme oturum ister).
                .requestMatchers("/api/kullanicilar/passkey/giris",
                        "/api/kullanicilar/passkey/giris/**").permitAll()
                // QR oturum onayi: olusturma/poll/tamamla public; onay/red oturum ister.
                .requestMatchers(HttpMethod.POST, "/api/kullanicilar/qr-oturum",
                        "/api/kullanicilar/giris-qr-tamamla").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/kullanicilar/qr-oturum/*",
                        "/api/kullanicilar/qr-oturum/*/gorsel").permitAll()
                .requestMatchers("/api/kurulum/**").permitAll()
                // Şirket logosu giriş ekranında (oturum öncesi) gösterilir; public.
                .requestMatchers("/api/uploads/sirket-logos/**").permitAll()
                // Musteriye gonderilen tek kullanimlik public memnuniyet anketi (tokenli).
                .requestMatchers(HttpMethod.GET, "/api/crm/anket/public/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/crm/anket/public/*").permitAll()
                // Tokenli public destek portali ve widget anahtarli canli destek uclari.
                .requestMatchers(HttpMethod.GET, "/api/destek/public/**", "/api/canli-destek/public/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/destek/public/**", "/api/canli-destek/public/**").permitAll()
                // Tokenli public dijital imza uclari (imzalama/reddetme).
                .requestMatchers(HttpMethod.GET, "/api/imzalar/public/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/imzalar/public/**").permitAll()
                // Tokenli public pazarlama takip uclari (acilma, tiklama, abonelikten cikma).
                .requestMatchers(HttpMethod.GET, "/api/pazarlama/takip/**").permitAll()
                // Tokenli public tedarikci teklif uclari (goruntuleme ve teklif verme).
                .requestMatchers(HttpMethod.GET, "/api/tedarik/public/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/tedarik/public/**").permitAll()
                // VoIP saglayici gelen arama webhook'u (anahtar URL'de dogrulanir).
                .requestMatchers(HttpMethod.POST, "/api/voip/webhook/**").permitAll()
                // Base health (aggregate UP/DOWN) aciktir; show-details=when-authorized
                // oldugu icin anonim istek detay gormez. Prometheus metrikleri hassas
                // altyapi bilgisi tasir; yalnizca platform yoneticisi veya scrape token'i
                // (ROLE_PROMETHEUS) ile erisilir. QA-12: kiracı ADMIN'i haric tutulur.
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/actuator/prometheus").access((kimlik, ctx) ->
                        new org.springframework.security.authorization.AuthorizationDecision(
                                actuatorGuvenlik.prometheusYetkili(kimlik.get())))
                .requestMatchers("/actuator/**").access((kimlik, ctx) ->
                        new org.springframework.security.authorization.AuthorizationDecision(
                                actuatorGuvenlik.izinli(kimlik.get())))
                .requestMatchers("/ws/**", "/ws/info").authenticated()
                .anyRequest().authenticated()
            )
            .exceptionHandling(e -> e
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(kurulumGuardFilter, JwtAuthFilter.class);

        // CSRF: cerez tabanli oturumda degistiren istekler icin cift gonderim
        // token'i (XSRF-TOKEN cookie + X-XSRF-TOKEN header). Authorization: Bearer
        // (PAT) istemcileri cerez kullanmadigi icin muaftir.
        if (csrfEnabled) {
            CookieCsrfTokenRepository tokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
            tokenRepository.setCookieCustomizer(cookie -> cookie.path("/").sameSite("Strict"));
            CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
            http.csrf(csrf -> csrf
                    .csrfTokenRepository(tokenRepository)
                    .csrfTokenRequestHandler(requestHandler)
                    // Stateless JWT: JwtAuthFilter her istekte SecurityContext kurar;
                    // varsayilan CsrfAuthenticationStrategy bunu "yeni giris" sanip
                    // XSRF-TOKEN cerezini her istekte siler (cerez donusumlu olarak
                    // silinir/yeniden uretilir, POST istekleri 401'e duser). Oturum
                    // olmadigi icin kimlik dogrulamada CSRF token'i dondurulmez.
                    .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy())
                    .ignoringRequestMatchers(bearerIstekMatcher(), publicDestekCsrfMatcher()));
            http.addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class);
        } else {
            http.csrf(csrf -> csrf.disable());
        }

        if (!httpsOnly) {
            // HTTPS yokken (dev) HSTS'yi gecici tut, tarayici kirmasin
            http.headers(headers -> headers.httpStrictTransportSecurity(hsts -> hsts
                    .includeSubDomains(true)
                    .maxAgeInSeconds(0)));
        }

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        List<String> origins = Arrays.asList(allowedOrigins.split(","));
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(origins);
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setAllowedHeaders(Arrays.asList("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    /** Bearer (PAT) istemcileri cookie tasimaz; CSRF muafiyeti. */
    private static RequestMatcher bearerIstekMatcher() {
        return request -> {
            String auth = request.getHeader("Authorization");
            return auth != null && auth.startsWith("Bearer ");
        };
    }

    /**
     * Public destek portali ve canli destek widget uclari cerez oturumu kullanmaz;
     * token/widget anahtari ile calisir, bu nedenle CSRF muafiyetlidir.
     */
    private static RequestMatcher publicDestekCsrfMatcher() {
        return request -> {
            String path = request.getRequestURI();
            return path != null && (path.startsWith("/api/destek/public/")
                    || path.startsWith("/api/canli-destek/public/")
                    || path.startsWith("/api/imzalar/public/")
                    || path.startsWith("/api/pazarlama/takip/")
                    || path.startsWith("/api/voip/webhook/")
                    || path.startsWith("/api/tedarik/public/"));
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
