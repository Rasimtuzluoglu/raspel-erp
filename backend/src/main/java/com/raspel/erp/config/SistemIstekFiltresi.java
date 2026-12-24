package com.raspel.erp.config;

import com.raspel.erp.service.sistem.ErisimKayitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** API isteklerinin süresini ölçer ve erişim günlüğünü yazar. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class SistemIstekFiltresi extends OncePerRequestFilter {

    private final ObjectProvider<ErisimKayitService> erisimKayitServiceProvider;

    public SistemIstekFiltresi(ObjectProvider<ErisimKayitService> erisimKayitServiceProvider) {
        this.erisimKayitServiceProvider = erisimKayitServiceProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long bas = System.currentTimeMillis();
        request.setAttribute("istekBaslangicMs", bas);
        String correlationId = org.slf4j.MDC.get("correlationId");
        try {
            chain.doFilter(request, response);
        } finally {
            long sure = System.currentTimeMillis() - bas;
            String uri = request.getRequestURI();
            if (uri != null && uri.startsWith("/api/")) {
                ErisimKayitService servis = erisimKayitServiceProvider.getIfAvailable();
                if (servis != null) {
                    servis.kaydet(request, response, sure,
                            correlationId != null ? correlationId : org.slf4j.MDC.get("correlationId"));
                }
            }
        }
    }
}
