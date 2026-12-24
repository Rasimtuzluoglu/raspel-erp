package com.raspel.erp.config;

import com.raspel.erp.repository.sistem.CihazRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Engellenmiş cihazların API erişimini keser. */
@Component
public class CihazEngelInterceptor implements HandlerInterceptor {

    private final ObjectProvider<CihazRepository> cihazRepositoryProvider;

    public CihazEngelInterceptor(ObjectProvider<CihazRepository> cihazRepositoryProvider) {
        this.cihazRepositoryProvider = cihazRepositoryProvider;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        CihazRepository cihazRepository = cihazRepositoryProvider.getIfAvailable();
        if (cihazRepository == null) return true;
        String cihazKimlik = request.getHeader("X-Device-Id");
        Object sirket = request.getAttribute("sirketId");
        Object kullanici = request.getAttribute("kullaniciId");
        if (cihazKimlik == null || cihazKimlik.isBlank() || !(sirket instanceof Number sn) || !(kullanici instanceof Number kn)) {
            return true;
        }
        boolean engelli = false;
        try {
            final long kullaniciNo = kn.longValue();
            engelli = cihazRepository.findBySirketIdAndCihazKimlikAndDurum(sn.longValue(), cihazKimlik, "ENGELLENDI")
                    .stream().anyMatch(c -> c.getKullaniciId() != null && c.getKullaniciId() == kullaniciNo);
        } catch (Exception ignored) {
        }
        if (engelli) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"Bu cihaz yönetici tarafından engellenmiş\",\"kod\":\"CIHAZ_ENGELLENDI\"}");
            return false;
        }
        return true;
    }
}
