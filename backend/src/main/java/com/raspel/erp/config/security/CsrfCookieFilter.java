package com.raspel.erp.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * SPA CSRF cerezinin (XSRF-TOKEN) her oturumda istemciye yazilmasini saglar.
 *
 * <p>Spring Security 6'da token tembel (deferred) uretilir; bu filtre token'i
 * cozerek CookieCsrfTokenRepository'nin cerezi yanita eklemesini tetikler.
 * Boylece ilk GET yanitindan sonra istemci X-XSRF-TOKEN gonderebilir.</p>
 */
public class CsrfCookieFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Object attribute = request.getAttribute(CsrfToken.class.getName());
        if (attribute == null) {
            attribute = request.getAttribute("_csrf");
        }
        if (attribute instanceof CsrfToken csrfToken) {
            csrfToken.getToken();
        }
        filterChain.doFilter(request, response);
    }
}
