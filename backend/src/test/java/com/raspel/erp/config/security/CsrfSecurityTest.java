package com.raspel.erp.config.security;

import com.raspel.erp.service.sistem.AktifOturumService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CSRF (cift gonderim cerezi) davranis testi: ozellik test profilinde
 * varsayilan kapali oldugu icin burada acikca etkinlestirilir.
 */
@SpringBootTest(properties = {
        "app.security.csrf.enabled=true",
        "management.health.redis.enabled=false",
        "management.health.rabbit.enabled=false",
        "management.health.db.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CsrfSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private AktifOturumService aktifOturumService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void csrfCereziGetIstemindeYazilirVeHttpOnlyDegildir() throws Exception {
        MvcResult sonuc = mockMvc.perform(get("/api/kurulum/durum"))
                .andExpect(status().isOk())
                .andReturn();

        Cookie xsrf = sonuc.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(xsrf, "GET yaniti XSRF-TOKEN cerezi yazmali");
        assertFalse(xsrf.getValue().isBlank());
        String baslik = sonuc.getResponse().getHeaders("Set-Cookie").stream()
                .filter(h -> h.startsWith("XSRF-TOKEN="))
                .findFirst()
                .orElse("");
        assertTrue(baslik.contains("Path=/"), "XSRF cerezi tum uygulama yollarinda gecerli olmali");
        assertFalse(baslik.contains("HttpOnly"), "XSRF cerezi JS tarafindan okunabilmeli");
    }

    @Test
    void csrfTokensizMutasyon403Doner() throws Exception {
        mockMvc.perform(post("/api/kullanicilar/giris")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void csrfTokenliMutasyonGecerVeValidasyonaDuser() throws Exception {
        MvcResult getSonuc = mockMvc.perform(get("/api/kurulum/durum"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie xsrf = getSonuc.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(xsrf);

        mockMvc.perform(post("/api/kullanicilar/giris")
                        .cookie(new Cookie("XSRF-TOKEN", xsrf.getValue()))
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void jwtIleDogrolanmisArdisikIsteklerdeXsrfCereziSilinmez() throws Exception {
        String jwt = "test-jwt";
        when(jwtUtil.validateToken(jwt)).thenReturn(true);
        when(jwtUtil.getJtiFromToken(jwt)).thenReturn("jti-test");
        when(jwtUtil.getUserIdFromToken(jwt)).thenReturn(1L);
        when(jwtUtil.getSirketIdFromToken(jwt)).thenReturn(1L);
        when(jwtUtil.getUsernameFromToken(jwt)).thenReturn("admin");
        when(jwtUtil.getTokenVersionFromToken(jwt)).thenReturn(0L);
        when(aktifOturumService.iptalEdilmis("jti-test")).thenReturn(false);
        when(aktifOturumService.aktifOturumMu(1L, "jti-test")).thenReturn(true);
        when(userDetailsService.loadUserByUsername("admin"))
                .thenReturn(User.withUsername("admin").password("x").roles("ADMIN").build());

        MvcResult ilk = mockMvc.perform(get("/api/kurulum/durum"))
                .andExpect(status().isOk()).andReturn();
        Cookie xsrf = ilk.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(xsrf);

        for (int i = 0; i < 2; i++) {
            MvcResult auth = mockMvc.perform(get("/api/kullanicilar/aktif-oturumlar")
                            .cookie(new Cookie("jwt", jwt), new Cookie("XSRF-TOKEN", xsrf.getValue())))
                    .andExpect(status().isOk()).andReturn();
            boolean xsrfSilindi = auth.getResponse().getHeaders("Set-Cookie").stream()
                    .anyMatch(h -> h.startsWith("XSRF-TOKEN="));
            assertFalse(xsrfSilindi, "JWT dogrulamasi XSRF-TOKEN cerezini silmemeli");
        }
    }

    @Test
    void bearerIstekleriCsrfMuafiyetlidir() throws Exception {
        mockMvc.perform(post("/api/kullanicilar/giris")
                        .header("Authorization", "Bearer raspel_pat_test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void publicDestekUclariCsrfMuafiyetlidir() throws Exception {
        // Cerez oturumu olmayan public uclar CSRF tokeni olmadan controllera ulasmali;
        // bilinmeyen token 404 doner (CSRF engellenseydi 403 olurdu).
        mockMvc.perform(post("/api/destek/public/talep/gecersiz-token/mesaj")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"icerik\":\"Merhaba\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/canli-destek/public/oturum")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
    }
}
