package com.raspel.erp.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginRateLimitFilterTest {

    @Mock private ObjectProvider<StringRedisTemplate> redisProvider;
    @Mock private ObjectProvider<JwtUtil> jwtUtilProvider;

    private LoginRateLimitFilter filter;

    @BeforeEach
    void setUp() {
        when(redisProvider.getIfAvailable()).thenReturn(null); // in-memory fallback
        when(jwtUtilProvider.getIfAvailable()).thenReturn(null); // varsayılan: JWT kimliği yok
        filter = new LoginRateLimitFilter(redisProvider, jwtUtilProvider);
        // Testlerde yapay gecikme uygulanmaz; politika ayrıca birim testiyle doğrulanır.
        ReflectionTestUtils.setField(filter, "delay5Ms", 0L);
        ReflectionTestUtils.setField(filter, "delay10Ms", 0L);
    }

    // ------------------------------------------------------------------
    // Yardımcılar
    // ------------------------------------------------------------------

    /** Korumalı bir uca istek gönderir ve zincirin döndüreceği durum kodunu belirler. */
    private MockHttpServletResponse istek(LoginRateLimitFilter hedef, String method, String uri,
                                          String ip, String kullaniciAdi, int durum) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setRequestURI(uri);
        request.setRemoteAddr(ip);
        String govde = kullaniciAdi == null
                ? "{}"
                : "{\"username\":\"" + kullaniciAdi + "\",\"password\":\"x\"}";
        request.setContent(govde.getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> ((MockHttpServletResponse) res).setStatus(durum);
        hedef.doFilter(request, response, chain);
        return response;
    }

    private MockHttpServletResponse istek(String method, String uri, String ip,
                                          String kullaniciAdi, int durum) throws Exception {
        return istek(filter, method, uri, ip, kullaniciAdi, durum);
    }

    private MockHttpServletResponse basarisiz(String ip, String kullaniciAdi) throws Exception {
        return istek("POST", "/api/kullanicilar/giris", ip, kullaniciAdi, 401);
    }

    private MockHttpServletResponse basarili(String ip, String kullaniciAdi) throws Exception {
        return istek("POST", "/api/kullanicilar/giris", ip, kullaniciAdi, 200);
    }

    /** Güvenilir proxy (127.0.0.1) arkasından, sahte XFF öneki + gerçek istemci gönderir. */
    private MockHttpServletResponse basarisizDenemeXff(String gercekIp, String sahteOnek, String kullaniciAdi) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/kullanicilar/giris");
        request.setRequestURI("/api/kullanicilar/giris");
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Forwarded-For", sahteOnek + ", " + gercekIp);
        request.setContent(("{\"username\":\"" + kullaniciAdi + "\",\"password\":\"x\"}")
                .getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> ((MockHttpServletResponse) res).setStatus(401));
        return response;
    }

    // ------------------------------------------------------------------
    // Kapsam / temel davranış
    // ------------------------------------------------------------------

    @Test
    void korumaliOlmayanYol_dogrudanGecer() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/faturalar");
        request.setRequestURI("/api/faturalar");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(eq(request), any());
        assertEquals(200, response.getStatus());
    }

    @Test
    void getMetoduSayilmaz() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/kullanicilar/giris");
        request.setRequestURI("/api/kullanicilar/giris");
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        verify(chain).doFilter(eq(request), any());
    }

    // ------------------------------------------------------------------
    // Y6: eşik ve IP sayacının korunması
    // ------------------------------------------------------------------

    @Test
    void besBasarisizDenemedenSonra_altinciIstek429Doner() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertEquals(401, basarisiz("10.0.0.1", "ali").getStatus());
        }

        MockHttpServletResponse altinci = basarisiz("10.0.0.1", "ali");

        assertEquals(429, altinci.getStatus());
        assertTrue(altinci.getContentAsString().contains("Çok fazla deneme"));
        assertTrue(altinci.getContentType().contains("application/json"));
        // İstemciye ne kadar beklemesi gerektiği söylenir (Retry-After).
        assertNotNull(altinci.getHeader("Retry-After"));
        assertTrue(Long.parseLong(altinci.getHeader("Retry-After")) >= 1);
    }

    @Test
    void arayaBasariliGirisGirseBileIpSayaciSifirlanmaz() throws Exception {
        // Y6 baypas senaryosu: saldırgan 4 hatalı denemeden sonra başarılı bir
        // giriş sıkıştırıp IP sayacını sıfırlamaya çalışıyor.
        for (int i = 0; i < 4; i++) {
            assertEquals(401, basarisiz("10.0.0.2", "veli" + i).getStatus());
        }
        assertEquals(200, basarili("10.0.0.2", "veli").getStatus());

        // IP sayacı 4'te kaldı: 5. hatalı deneme hâlâ işlenir (401).
        assertEquals(401, basarisiz("10.0.0.2", "veli2").getStatus());
        // 6. hatalı deneme artık 429: başarılı giriş IP sayacını sıfırlamadı.
        assertEquals(429, basarisiz("10.0.0.2", "veli3").getStatus());
    }

    @Test
    void basariliGirisYalnizcaKendiKullaniciAdininSayaciniSifirlar() throws Exception {
        // "ali" için farklı IP'lerden 4 hatalı deneme (IP sayaçları 1'de kalır).
        for (int i = 1; i <= 4; i++) {
            assertEquals(401, basarisiz("203.0.113." + i, "ali").getStatus());
        }
        // Başka bir IP'den başarılı giriş yalnızca "ali" sayacını sıfırlar.
        assertEquals(200, basarili("203.0.113.50", "ali").getStatus());

        // Sayaç sıfırlandığı için 5 yeni hatalı deneme geçer, 6. engellenir.
        for (int i = 1; i <= 5; i++) {
            assertEquals(401, basarisiz("203.0.113." + (60 + i), "ali").getStatus());
        }
        assertEquals(429, basarisiz("203.0.113.99", "ali").getStatus());
    }

    @Test
    void baskaKullaniciAdiEtkilenmez() throws Exception {
        // "ali" farklı IP'lerden 5 kez hatalı → yalnızca kullanıcı adı sayacı dolar.
        for (int i = 1; i <= 5; i++) {
            assertEquals(401, basarisiz("198.51.100." + i, "ali").getStatus());
        }
        assertEquals(429, basarisiz("198.51.100.200", "ali").getStatus());

        // Aynı IP'lerden biriyle başka bir kullanıcı adı etkilenmez.
        assertEquals(401, basarisiz("198.51.100.1", "veli").getStatus());
    }

    @Test
    void kullaniciAdiBazliKoruma_farkliIplerdenBloklar() throws Exception {
        // Aynı kullanıcı, farklı güvenilir-proxy IP'leri: kullanıcı adı sayacı birikir
        for (int i = 1; i <= 5; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/kullanicilar/giris");
            request.setRequestURI("/api/kullanicilar/giris");
            request.setRemoteAddr("127.0.0.1"); // güvenilir proxy
            request.addHeader("X-Forwarded-For", "203.0.113." + i);
            request.setContent("{\"username\":\"hedef\",\"password\":\"x\"}".getBytes(StandardCharsets.UTF_8));
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> ((MockHttpServletResponse) res).setStatus(401));
            assertEquals(401, response.getStatus());
        }

        // Yeni bir IP'den aynı kullanıcı adı artık bloklu
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/kullanicilar/giris");
        request.setRequestURI("/api/kullanicilar/giris");
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Forwarded-For", "203.0.113.200");
        request.setContent("{\"username\":\"hedef\",\"password\":\"x\"}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> ((MockHttpServletResponse) res).setStatus(401));

        assertEquals(429, response.getStatus());
    }

    // ------------------------------------------------------------------
    // Y6: kapsam genişletme
    // ------------------------------------------------------------------

    @Test
    void sifreSifirlamaUcuDaKorunur() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/kullanicilar/sifre-sifirlama-talebi");
        request.setRequestURI("/api/kullanicilar/sifre-sifirlama-talebi");
        request.setRemoteAddr("10.0.0.9");
        request.setContent("{}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> ((MockHttpServletResponse) res).setStatus(401);

        for (int i = 0; i < 5; i++) {
            filter.doFilter(request, response, chain);
        }
        MockHttpServletResponse blok = new MockHttpServletResponse();
        filter.doFilter(request, blok, chain);

        assertEquals(429, blok.getStatus());
    }

    @Test
    void girisSirketOturumUzatSifreDegistirVe2faUclariDaKorunur() throws Exception {
        String[] yollar = {
                "/api/kullanicilar/giris-sirket",
                "/api/kullanicilar/oturum-uzat",
                "/api/kullanicilar/sifre-degistir",
                "/api/kullanicilar/enable-2fa",
                "/api/kullanicilar/disable-2fa"
        };
        for (int i = 0; i < yollar.length; i++) {
            String ip = "10.2.0." + (i + 1);
            String method = yollar[i].endsWith("/sifre-degistir") ? "PUT" : "POST";
            for (int j = 0; j < 5; j++) {
                assertEquals(401, istek(method, yollar[i], ip, null, 401).getStatus(),
                        yollar[i] + " ilk 5 deneme geçmeli");
            }
            assertEquals(429, istek(method, yollar[i], ip, null, 401).getStatus(),
                    yollar[i] + " 6. denemede engellenmeli");
        }
    }

    @Test
    void basariliOturumUzatiKullaniciSayaciniSifirlar() throws Exception {
        // Oturum uzatma başarılı olduğunda kullanıcı adı sayacı sıfırlanır (meşru akış).
        for (int i = 0; i < 4; i++) {
            assertEquals(401, istek("POST", "/api/kullanicilar/oturum-uzat", "10.0.0.30", "ayse", 401).getStatus());
        }
        assertEquals(200, istek("POST", "/api/kullanicilar/oturum-uzat", "10.0.0.30", "ayse", 200).getStatus());
        // Kullanıcı adı sayacı sıfırlandı, IP sayacı 4 → yalnızca 1 deneme daha geçer.
        assertEquals(401, istek("POST", "/api/kullanicilar/oturum-uzat", "10.0.0.30", "ayse", 401).getStatus());
        assertEquals(429, istek("POST", "/api/kullanicilar/oturum-uzat", "10.0.0.30", "ayse", 401).getStatus());
    }

    // ------------------------------------------------------------------
    // Y6: politika birim testleri (eşik / gecikme / pencere uzatma)
    // ------------------------------------------------------------------

    @Test
    void gecikmePolitikasi_esiklerdeArtar() {
        ReflectionTestUtils.setField(filter, "delay5Ms", 1_000L);
        ReflectionTestUtils.setField(filter, "delay10Ms", 3_000L);

        assertEquals(0L, (Long) ReflectionTestUtils.invokeMethod(filter, "gecikmeMs", 4));
        assertEquals(1_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "gecikmeMs", 5));
        assertEquals(1_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "gecikmeMs", 9));
        assertEquals(3_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "gecikmeMs", 10));
        assertEquals(3_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "gecikmeMs", 42));
    }

    @Test
    void pencereSuresiKademeyleUzarVeTavandaKalir() {
        assertEquals(60_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "pencereMs", 0));
        assertEquals(120_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "pencereMs", 1));
        assertEquals(240_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "pencereMs", 2));
        assertEquals(480_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "pencereMs", 3));
        assertEquals(900_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "pencereMs", 4));
        assertEquals(900_000L, (Long) ReflectionTestUtils.invokeMethod(filter, "pencereMs", 99));
    }

    @Test
    void pencereDoluncaSayacSifirlanir() throws Exception {
        AtomicLong simdi = new AtomicLong(1_000_000L);
        ReflectionTestUtils.setField(filter, "saat", (LongSupplier) simdi::get);

        for (int i = 0; i < 5; i++) {
            assertEquals(401, basarisiz("10.0.0.40", "can").getStatus());
        }
        assertEquals(429, basarisiz("10.0.0.40", "can").getStatus());

        // 60 saniyelik pencere doldu: sayaç yenilenir, kullanıcı yeniden deneyebilir.
        simdi.addAndGet(61_000);
        assertEquals(401, basarisiz("10.0.0.40", "can").getStatus());
    }

    // ------------------------------------------------------------------
    // Y6: oturum JWT'sinden kullanıcı kimliği (oturum-uzat / şifre-değiştir)
    // ------------------------------------------------------------------

    @Test
    void oturumJwtSahibiKullaniciAdiBazliSayaciBesler() throws Exception {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        when(jwtUtil.getUsernameFromToken("tok-ali")).thenReturn("ali");
        when(jwtUtilProvider.getIfAvailable()).thenReturn(jwtUtil);
        LoginRateLimitFilter jwtFilter = new LoginRateLimitFilter(redisProvider, jwtUtilProvider);
        ReflectionTestUtils.setField(jwtFilter, "delay5Ms", 0L);
        ReflectionTestUtils.setField(jwtFilter, "delay10Ms", 0L);

        // Aynı kullanıcı, 5 farklı IP'den hatalı şifre değiştirme denemesi.
        for (int i = 1; i <= 5; i++) {
            assertEquals(401, jwtIstek(jwtFilter, "10.3.0." + i, "tok-ali", 401).getStatus());
        }
        // Yeni bir IP'den aynı kullanıcı: kullanıcı adı sayacı nedeniyle engellenir.
        assertEquals(429, jwtIstek(jwtFilter, "10.3.0.200", "tok-ali", 401).getStatus());
        // Farklı token/kullanıcı etkilenmez.
        assertEquals(401, jwtIstek(jwtFilter, "10.3.0.201", "tok-veli", 401).getStatus());
    }

    private MockHttpServletResponse jwtIstek(LoginRateLimitFilter hedef, String ip,
                                             String token, int durum) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/kullanicilar/sifre-degistir");
        request.setRequestURI("/api/kullanicilar/sifre-degistir");
        request.setRemoteAddr(ip);
        request.setCookies(new Cookie("jwt", token));
        request.setContent("{\"mevcutSifre\":\"x\",\"yeniSifre\":\"y\"}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        hedef.doFilter(request, response, (req, res) -> ((MockHttpServletResponse) res).setStatus(durum));
        return response;
    }

    // ------------------------------------------------------------------
    // X-Forwarded-For / güvenilir proxy davranışı (korunur)
    // ------------------------------------------------------------------

    @Test
    void xffSahteOnekYoksayilir_gercekSonElemanKullanilir() throws Exception {
        // Faz 0.3: aynı sahte önek (1.2.3.4) ile 5 farklı gerçek istemciden başarısız
        // deneme. İlk (sahte) değer kullanılsaydı hepsi aynı sayaca düşer ve 6. istek
        // engellenirdi. Son (gerçek) değer kullanıldığı için 6. istek farklı IP'dedir.
        for (int i = 0; i < 5; i++) {
            assertEquals(401, basarisizDenemeXff("203.0.113." + (10 + i), "1.2.3.4", "kullanici" + i).getStatus());
        }
        // Yeni gerçek istemci: engellenmemeli (sahte önek yok sayıldı)
        assertEquals(401, basarisizDenemeXff("203.0.113.50", "1.2.3.4", "yeniKullanici").getStatus());

        // Aynı gerçek istemciden 6. deneme engellenmeli
        for (int i = 0; i < 5; i++) {
            basarisizDenemeXff("203.0.113.60", "1.2.3.4", "kullaniciB" + i);
        }
        assertEquals(429, basarisizDenemeXff("203.0.113.60", "1.2.3.4", "kullaniciC").getStatus());
    }

    @Test
    void guvenilirProxyYapilandirmasi_xffYalnizcaListedekindenGelirseKullanilir() {
        ReflectionTestUtils.setField(filter, "trustedProxiesConfig", "10.9.9.9");
        ReflectionTestUtils.setField(filter, "trustedProxyCache", null);

        MockHttpServletRequest listedenGelen = new MockHttpServletRequest();
        listedenGelen.setRemoteAddr("10.9.9.9");
        listedenGelen.addHeader("X-Forwarded-For", "203.0.113.7");
        assertEquals("203.0.113.7", ReflectionTestUtils.invokeMethod(filter, "getClientIp", listedenGelen));

        MockHttpServletRequest listedeOlmayan = new MockHttpServletRequest();
        listedeOlmayan.setRemoteAddr("8.8.8.8");
        listedeOlmayan.addHeader("X-Forwarded-For", "203.0.113.7");
        assertEquals("8.8.8.8", ReflectionTestUtils.invokeMethod(filter, "getClientIp", listedeOlmayan));
    }

    @Test
    void cidrYapilandirmasi_altAgiKapsar() {
        ReflectionTestUtils.setField(filter, "trustedProxiesConfig", "172.18.0.0/16");
        ReflectionTestUtils.setField(filter, "trustedProxyCache", null);

        MockHttpServletRequest cidrde = new MockHttpServletRequest();
        cidrde.setRemoteAddr("172.18.5.4");
        cidrde.addHeader("X-Forwarded-For", "203.0.113.9");
        assertEquals("203.0.113.9", ReflectionTestUtils.invokeMethod(filter, "getClientIp", cidrde));

        MockHttpServletRequest disinda = new MockHttpServletRequest();
        disinda.setRemoteAddr("172.19.0.1");
        disinda.addHeader("X-Forwarded-For", "203.0.113.9");
        assertEquals("172.19.0.1", ReflectionTestUtils.invokeMethod(filter, "getClientIp", disinda));
    }
}
