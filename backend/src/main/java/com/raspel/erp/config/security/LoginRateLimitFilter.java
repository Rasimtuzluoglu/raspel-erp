package com.raspel.erp.config.security;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Brute-force koruması: istemci IP'si ve kullanıcı adı sayaçları ayrı ayrı tutulur.
 *
 * <p>Y6 — politika:
 * <ul>
 *   <li>Pencere 60 sn, eşik 5 başarısız deneme.</li>
 *   <li>Başarılı istek <b>yalnızca o kullanıcı adının</b> sayacını sıfırlar. IP sayacı
 *       bilinçli olarak sıfırlanmaz: aksi halde saldırgan araya başarılı bir giriş
 *       sıkıştırıp IP sayacını temizleyerek 429 korumasını baypas edebiliyordu.</li>
 *   <li>5+ denemede 1 sn, 10+ denemede 3 sn yapay gecikme uygulanır.</li>
 *   <li>Pencere sonunda kademeli uzatma: ihlalle kapanan pencere sonrakinin süresini
 *       ikiye katlar (60 → 120 → 240 → 480 → 900 sn tavan). Temiz geçen pencere
 *       kademeyi sıfırlar.</li>
 * </ul>
 *
 * <p>Redis varsa sayaçlar paylaşımlıdır (çoklu instance), yoksa instance-içi
 * {@link ConcurrentHashMap} fallback kullanılır. Redis kesintisinde sayaçlar instance
 * bazına düşer; bu bilinen ve kabul edilen bir sınırlamadır (fallback mevcut yapıyı korur).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LoginRateLimitFilter implements Filter {

    private final Map<String, LoginAttempt> attempts = new ConcurrentHashMap<>();
    private static final String REDIS_KEY_PREFIX = "login:rate:";
    private static final String KADEME_EKI = ":k";
    private static final Pattern KULLANICI_ADI = Pattern.compile("\"username\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    /** Kullanıcı adı çıkarımı için sarılacak azami gövde boyutu. */
    private static final int MAX_GOVDE_BAYT = 8 * 1024;
    /** Redis erişilebilirlik kontrolünün önbellek süresi. */
    private static final long REDIS_KONTROL_ARALIGI_MS = 3_000;
    /** Gecikme eşikleri (politika: 5+ denemede 1 sn, 10+ denemede 3 sn). */
    private static final int GECIKME_ESIK_1 = 5;
    private static final int GECIKME_ESIK_2 = 10;

    private final StringRedisTemplate redisTemplate;
    private final JwtUtil jwtUtil;

    /** Testlerde sahte saat enjekte edilebilmesi için (pencere/kademe hesabı). */
    private LongSupplier saat = System::currentTimeMillis;

    // --- Politika (yapılandırılabilir; varsayılanlar Y6 politikası) ---

    @Value("${app.security.login-rate-limit.max-attempts:5}")
    private int maxAttempts = 5;

    @Value("${app.security.login-rate-limit.window-ms:60000}")
    private long windowMs = 60_000;

    @Value("${app.security.login-rate-limit.max-window-ms:900000}")
    private long maxWindowMs = 900_000;

    @Value("${app.security.login-rate-limit.max-kademe:4}")
    private int maxKademe = 4;

    @Value("${app.security.login-rate-limit.kademe-ttl-ms:900000}")
    private long kademeTtlMs = 900_000;

    @Value("${app.security.login-rate-limit.delay-5-ms:1000}")
    private long delay5Ms = 1_000;

    @Value("${app.security.login-rate-limit.delay-10-ms:3000}")
    private long delay10Ms = 3_000;

    /**
     * Faz 0.3: X-Forwarded-For yalnizca bu listedeki proxy IP'lerinden gelirse
     * dikkate alinir. Bos ise geriye donuk uyumlu varsayilan (loopback + ozel ag)
     * kullanilir. Ornek: "127.0.0.1,172.18.0.0/16".
     */
    @Value("${app.security.trusted-proxies:}")
    private String trustedProxiesConfig;

    private volatile Set<String> trustedProxyCache;

    /** Redis erişilebilirlik önbelleği (kısa süreli). */
    private volatile boolean redisDurumu;
    private volatile long redisKontrolZamani = Long.MIN_VALUE / 2;

    public LoginRateLimitFilter(ObjectProvider<StringRedisTemplate> redisProvider,
                                ObjectProvider<JwtUtil> jwtUtilProvider) {
        this.redisTemplate = redisProvider.getIfAvailable();
        this.jwtUtil = jwtUtilProvider != null ? jwtUtilProvider.getIfAvailable() : null;
    }

    /** Sayaç tutulan POST/PUT uçları. */
    private boolean korumaliYol(String uri) {
        if (uri == null) return false;
        return uri.endsWith("/kullanicilar/giris")
                || uri.endsWith("/kullanicilar/giris-2fa")
                || uri.endsWith("/kullanicilar/giris-sirket")
                || uri.endsWith("/kullanicilar/sifre-sifirlama-talebi")
                || uri.endsWith("/kullanicilar/sifre-sifirlama-onayla")
                || uri.endsWith("/kullanicilar/passkey/giris")
                || uri.endsWith("/kullanicilar/passkey/giris/secenekler")
                || uri.endsWith("/kullanicilar/qr-oturum")
                || uri.endsWith("/kullanicilar/giris-qr-tamamla")
                // Y6: kimlik doğrulama sonrası hassas uçlar da sayılır. Oturum uzatma
                // token üretir, şifre değiştirme kimlik bilgisi doğrular, 2FA uçları
                // TOTP kodu doğrular (brute-force hedefi).
                || uri.endsWith("/kullanicilar/oturum-uzat")
                || uri.endsWith("/kullanicilar/sifre-degistir")
                || uri.endsWith("/kullanicilar/enable-2fa")
                || uri.endsWith("/kullanicilar/disable-2fa")
                // Ilk kurulum ucu da korunur: anonim erise acik oldugu icin
                // admin hesabini ilk ele gecirme denemelerini sinirlar.
                || uri.endsWith("/kurulum/baslat");
    }

    /** Gövde taşıyan metotlar (şifre değiştirme PUT, diğerleri POST). */
    private boolean yazmaMetoduMu(String method) {
        return "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        if (!korumaliYol(req.getRequestURI()) || !yazmaMetoduMu(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String ipAnahtari = REDIS_KEY_PREFIX + "ip:" + getClientIp(req);

        // Gövde yalnızca küçük JSON isteklerinde sarılır; kullanıcı adı buradan
        // (veya oturum JWT'sinden) çıkarılır. Okunamazsa yalnızca IP koruması uygulanır.
        TekrarOkunabilirIstek sarili = null;
        long govdeUzunlugu = req.getContentLengthLong();
        if (govdeUzunlugu > 0 && govdeUzunlugu <= MAX_GOVDE_BAYT) {
            try {
                sarili = new TekrarOkunabilirIstek(req);
            } catch (Exception ignored) {
                /* gövde okunamazsa yalnızca IP bazlı koruma uygulanır */
            }
        }
        HttpServletRequest zincirIstegi = sarili != null ? sarili : req;
        String kullaniciAnahtari = kullaniciAnahtari(req, sarili != null ? sarili.govde() : null);

        int ipSayac = sayac(ipAnahtari);
        int kullaniciSayac = kullaniciAnahtari != null ? sayac(kullaniciAnahtari) : 0;
        int sonrakiDeneme = Math.max(ipSayac, kullaniciSayac) + 1;
        boolean engelli = ipSayac >= maxAttempts || kullaniciSayac >= maxAttempts;

        // Artan gecikme: eşiğe yaklaşan istemci yavaşlatılır (saldırı maliyeti artar).
        uyu(gecikmeMs(sonrakiDeneme));

        if (engelli) {
            // Engellenen istekler de sayaca yazılır: denemeye devam edildikçe
            // gecikme kademesi ve pencere uzaması artar.
            denemeKaydet(ipAnahtari);
            if (kullaniciAnahtari != null) denemeKaydet(kullaniciAnahtari);
            reddet(res, ipAnahtari, kullaniciAnahtari);
            temizle();
            return;
        }

        boolean basarili = false;
        try {
            chain.doFilter(zincirIstegi, response);
            int durum = res.getStatus();
            basarili = durum >= 200 && durum < 300;
        } finally {
            if (basarili) {
                // Y6: Yalnızca bu kullanıcı adının sayacı sıfırlanır. IP sayacı
                // bilinçli olarak korunur; araya sıkıştırılan başarılı bir giriş
                // IP korumasını sıfırlayamaz.
                if (kullaniciAnahtari != null) sifirla(kullaniciAnahtari);
            } else {
                denemeKaydet(ipAnahtari);
                if (kullaniciAnahtari != null) denemeKaydet(kullaniciAnahtari);
            }
            temizle();
        }
    }

    /** 429 yanıtı: Retry-After + Türkçe mesaj. */
    private void reddet(HttpServletResponse res, String ipAnahtari, String kullaniciAnahtari) throws IOException {
        long kalanMs = kalanPencereMs(ipAnahtari);
        if (kullaniciAnahtari != null) kalanMs = Math.max(kalanMs, kalanPencereMs(kullaniciAnahtari));
        long kalanSaniye = Math.max(1, kalanMs / 1000);
        res.setStatus(429);
        res.setHeader("Retry-After", String.valueOf(kalanSaniye));
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"message\":\"Çok fazla deneme. Lütfen " + kalanSaniye + " saniye bekleyin.\"}");
    }

    /**
     * Kullanıcı adı anahtarı: önce JSON gövdesindeki {@code username}, yoksa oturum
     * JWT'sinin sahibi (çerez veya Authorization başlığı). İkisi de yoksa null
     * (yalnızca IP bazlı koruma).
     */
    private String kullaniciAnahtari(HttpServletRequest req, byte[] govde) {
        String kullaniciAdi = kullaniciAdiOku(govde);
        if (kullaniciAdi == null) kullaniciAdi = jwtKullaniciAdi(req);
        if (kullaniciAdi == null) return null;
        return REDIS_KEY_PREFIX + "u:" + sha256(kullaniciAdi);
    }

    /** JSON gövdesinden kullanıcı adını çıkarır (gövde tüketilmez, sarılı istek üzerinden). */
    private String kullaniciAdiOku(byte[] govde) {
        if (govde == null || govde.length == 0) return null;
        Matcher m = KULLANICI_ADI.matcher(new String(govde, StandardCharsets.UTF_8));
        if (!m.find()) return null;
        String ad = m.group(1).replace("\\\"", "\"").replace("\\\\", "\\");
        return ad.isBlank() ? null : ad.trim().toLowerCase();
    }

    /** Oturum token'ından kullanıcı adını (best-effort) çıkarır. */
    private String jwtKullaniciAdi(HttpServletRequest req) {
        if (jwtUtil == null) return null;
        String token = null;
        Cookie[] cerezler = req.getCookies();
        if (cerezler != null) {
            for (Cookie c : cerezler) {
                if ("jwt".equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                    token = c.getValue();
                    break;
                }
            }
        }
        if (token == null) {
            String auth = req.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) token = auth.substring(7).trim();
        }
        if (token == null || token.isBlank() || token.length() > 4096) return null;
        try {
            String ad = jwtUtil.getUsernameFromToken(token);
            return ad == null || ad.isBlank() ? null : ad.trim().toLowerCase();
        } catch (Exception e) {
            // Geçersiz/süresi dolmuş token: yalnızca IP bazlı koruma uygulanır.
            return null;
        }
    }

    private static String sha256(String deger) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] ozet = md.digest(deger.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(ozet.length * 2);
            for (byte b : ozet) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(deger.hashCode());
        }
    }

    private boolean redisKullanilabilir() {
        if (redisTemplate == null) return false;
        // Erişilebilirlik kontrolü kısa süre önbelleklenir: engelleme yolunda birden
        // fazla Redis çağrısı yapıldığı için her çağrıda PING atmak (özellikle Redis
        // düşükken) isteği gereksiz yavaşlatıyordu.
        long simdi = System.currentTimeMillis();
        if (simdi - redisKontrolZamani < REDIS_KONTROL_ARALIGI_MS) {
            return redisDurumu;
        }
        boolean ulasilabilir;
        try (org.springframework.data.redis.connection.RedisConnection conn =
                     redisTemplate.getConnectionFactory().getConnection()) {
            conn.ping();
            ulasilabilir = true;
        } catch (Exception e) {
            ulasilabilir = false;
        }
        redisDurumu = ulasilabilir;
        redisKontrolZamani = simdi;
        return ulasilabilir;
    }

    /** Anahtarın pencere içindeki deneme sayısı. */
    private int sayac(String anahtar) {
        if (redisKullanilabilir()) {
            try {
                String v = redisTemplate.opsForValue().get(anahtar);
                return v == null ? 0 : Integer.parseInt(v);
            } catch (Exception e) {
                // Redis hatasında in-memory fallback
            }
        }
        LoginAttempt attempt = attempts.get(anahtar);
        return attempt == null ? 0 : attempt.sayac();
    }

    private void denemeKaydet(String anahtar) {
        if (redisKullanilabilir()) {
            try {
                Long yeni = redisTemplate.opsForValue().increment(anahtar);
                if (yeni == null) return;
                if (yeni == 1L) {
                    // Sabit pencere: TTL yalnızca sayaç ilk oluşturulduğunda kurulur,
                    // böylece pencere sonunda kademe gerçekten ilerleyebilir.
                    redisTemplate.expire(anahtar, Duration.ofMillis(pencereMs(kademeOku(anahtar))));
                }
                if (yeni == maxAttempts) kademeArtir(anahtar);
                return;
            } catch (Exception e) {
                // Redis hatasında in-memory fallback
            }
        }
        attempts.computeIfAbsent(anahtar, k -> new LoginAttempt()).kaydet();
    }

    private void sifirla(String anahtar) {
        if (redisKullanilabilir()) {
            try {
                redisTemplate.delete(List.of(anahtar, anahtar + KADEME_EKI));
            } catch (Exception ignored) {
                // Redis hatasında in-memory temizliği yine yapılır
            }
        }
        attempts.remove(anahtar);
    }

    /** Redis'teki kademe (ardışık ihlal) sayacı. */
    private int kademeOku(String anahtar) {
        try {
            String v = redisTemplate.opsForValue().get(anahtar + KADEME_EKI);
            if (v == null) return 0;
            return Math.min(Integer.parseInt(v), maxKademe);
        } catch (Exception e) {
            return 0;
        }
    }

    private void kademeArtir(String anahtar) {
        try {
            String kademeAnahtari = anahtar + KADEME_EKI;
            Long yeni = redisTemplate.opsForValue().increment(kademeAnahtari);
            if (yeni != null && yeni == 1L) {
                redisTemplate.expire(kademeAnahtari, Duration.ofMillis(kademeTtlMs));
            }
        } catch (Exception ignored) {
            // Redis hatasında kademe bilgisi kaybolur; koruma in-memory sayaca düşer
        }
    }

    /** Kademeye göre pencere süresi: 60 → 120 → 240 → 480 → 900 sn (tavan). */
    private long pencereMs(int kademe) {
        int k = Math.max(0, Math.min(kademe, maxKademe));
        long pencere = windowMs;
        for (int i = 0; i < k; i++) {
            pencere = pencere * 2 >= maxWindowMs ? maxWindowMs : pencere * 2;
        }
        return Math.min(pencere, maxWindowMs);
    }

    /** Deneme sayısına göre yapay gecikme (5+ → 1 sn, 10+ → 3 sn). */
    private long gecikmeMs(int sayac) {
        if (sayac >= GECIKME_ESIK_2) return delay10Ms;
        if (sayac >= GECIKME_ESIK_1) return delay5Ms;
        return 0;
    }

    private void uyu(long ms) {
        if (ms <= 0) return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** 429 yanıtında kullanılacak kalan pencere (ms). */
    private long kalanPencereMs(String anahtar) {
        if (redisKullanilabilir()) {
            try {
                Long ttl = redisTemplate.getExpire(anahtar, TimeUnit.MILLISECONDS);
                if (ttl != null && ttl > 0) return ttl;
            } catch (Exception ignored) {
                // in-memory hesaba düş
            }
        }
        LoginAttempt attempt = attempts.get(anahtar);
        return attempt == null ? windowMs : attempt.kalanMs();
    }

    private String getClientIp(HttpServletRequest req) {
        String xForwardedFor = req.getHeader("X-Forwarded-For");
        String remoteAddr = req.getRemoteAddr();
        // X-Forwarded-For yalnızca güvenilir proxy'den geldiğinde kullanılır.
        if (xForwardedFor != null && !xForwardedFor.isBlank() && guvenilirProxyMu(remoteAddr)) {
            // Güvenilir proxy, gerçek istemci adresini zincirin SONUNA ekler;
            // istemcinin gönderdiği (sahte) değerler baştadır. Bu yüzden İLK değil
            // SON geçerli değeri alırız (spoofing ile rate-limit baypasını engeller).
            String[] parcalar = xForwardedFor.split(",");
            for (int i = parcalar.length - 1; i >= 0; i--) {
                String aday = parcalar[i].trim();
                if (!aday.isEmpty()) return aday;
            }
        }
        return remoteAddr;
    }

    private Set<String> trustedProxies() {
        Set<String> mevcut = trustedProxyCache;
        if (mevcut != null) return mevcut;
        Set<String> set = new java.util.HashSet<>();
        if (trustedProxiesConfig != null) {
            for (String p : trustedProxiesConfig.split(",")) {
                String t = p.trim();
                if (!t.isEmpty()) set.add(t);
            }
        }
        trustedProxyCache = set;
        return set;
    }

    private boolean guvenilirProxyMu(String addr) {
        if (addr == null) return false;
        Set<String> configured = trustedProxies();
        if (!configured.isEmpty()) {
            // Yapılandırılmış liste: yalnızca tam IP veya basit önek (CIDR) eşleşmesi.
            for (String t : configured) {
                if (t.equals(addr)) return true;
                if (t.contains("/")) {
                    if (cidrIcerir(t, addr)) return true;
                } else if (t.endsWith(".") && addr.startsWith(t)) {
                    return true;
                }
            }
            return false;
        }
        // Config verilmemisse geriye dönük uyumlu varsayılan (loopback + özel ağ).
        if (addr.equals("127.0.0.1") || addr.equals("::1") || addr.equals("0:0:0:0:0:0:0:1")) return true;
        if (addr.startsWith("10.")) return true;
        if (addr.startsWith("192.168.")) return true;
        if (addr.startsWith("172.")) {
            try {
                int ikinci = Integer.parseInt(addr.substring(4, addr.indexOf('.', 4)));
                return ikinci >= 16 && ikinci <= 31;
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    /** Basit IPv4 CIDR kontrolü (yalnızca /0../32). Hatalı girdide false döner. */
    private boolean cidrIcerir(String cidr, String addr) {
        try {
            String[] parca = cidr.split("/");
            String[] agParcalari = parca[0].split("\\.");
            String[] adresParcalari = addr.split("\\.");
            if (agParcalari.length != 4 || adresParcalari.length != 4) return false;
            int prefix = Integer.parseInt(parca[1]);
            if (prefix < 0 || prefix > 32) return false;
            long ag = 0, adres = 0;
            for (int i = 0; i < 4; i++) {
                ag = (ag << 8) | (Integer.parseInt(agParcalari[i]) & 0xFF);
                adres = (adres << 8) | (Integer.parseInt(adresParcalari[i]) & 0xFF);
            }
            long maske = prefix == 0 ? 0 : (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL;
            return (ag & maske) == (adres & maske);
        } catch (Exception e) {
            return false;
        }
    }

    /** Süresi dolmuş in-memory kayıtları temizler. */
    private void temizle() {
        long now = saat.getAsLong();
        Iterator<Map.Entry<String, LoginAttempt>> it = attempts.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, LoginAttempt> e = it.next();
            if (e.getValue().suresiDolduMu(now)) {
                it.remove();
            }
        }
    }

    /** Gövdesi birden fazla okunabilen istek sarıcısı (filtre + controller). */
    private static class TekrarOkunabilirIstek extends HttpServletRequestWrapper {
        private final byte[] govde;

        TekrarOkunabilirIstek(HttpServletRequest request) throws IOException {
            super(request);
            this.govde = request.getInputStream().readAllBytes();
        }

        byte[] govde() {
            return govde;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream bais = new ByteArrayInputStream(govde);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return bais.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return bais.read(b, off, len);
                }

                @Override
                public boolean isFinished() {
                    return bais.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                    /* senkron okuma */
                }
            };
        }

        @Override
        public java.io.BufferedReader getReader() {
            return new java.io.BufferedReader(new java.io.InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }

    /**
     * Pencere bazlı sayaç. Deneme eşiğe ulaştığında kademe artar; pencere
     * yenilendiğinde süre kademeye göre uzar. Temiz geçen pencere kademeyi sıfırlar.
     */
    private class LoginAttempt {
        private int count = 0;
        private long windowStart = saat.getAsLong();
        private long windowMs = pencereMs(0);
        private int kademe = 0;

        synchronized int sayac() {
            pencereyiYenile();
            return count;
        }

        synchronized void kaydet() {
            pencereyiYenile();
            count++;
            if (count == maxAttempts) {
                // Pencere ihlalle kapandı sayılır: sonraki pencere daha uzun olur.
                kademe = Math.min(kademe + 1, maxKademe);
            }
        }

        synchronized long kalanMs() {
            long kalan = windowMs - (saat.getAsLong() - windowStart);
            return Math.max(0, kalan);
        }

        synchronized boolean suresiDolduMu(long now) {
            // Kademe bilgisi kademeTtlMs boyunca yaşatılır (yavaş sönümleme).
            long yasam = Math.max(windowMs, kademeTtlMs);
            return now - windowStart > yasam;
        }

        private void pencereyiYenile() {
            long now = saat.getAsLong();
            if (now - windowStart <= windowMs) return;
            if (count < maxAttempts) {
                kademe = 0; // temiz pencere: uzatma kademesi sıfırlanır
            }
            count = 0;
            windowStart = now;
            windowMs = pencereMs(kademe);
        }
    }
}
