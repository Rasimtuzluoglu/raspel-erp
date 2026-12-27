# Güvenlik İncelemesi ve Sertleştirme Raporu — 2026-12-27 (v2.12.3)

Bu rapor, RasPel ERP üzerinde yapılan kapsamlı güvenlik incelemesini, uygulanan
düzeltmeleri, doğrulama kanıtlarını ve kalan riskleri belgeler.

Kapsam: kimlik doğrulama/oturum, yetkilendirme, CSRF/CORS, HTTPS/Traefik,
güvenlik başlıkları, gizli anahtar yönetimi, git geçmişi, upload limitleri,
sunucu tarafı doğrulama, fiyat/ödeme bütünlüğü, bağımlılıklar, izleme/alarmlar.

---

## 1. Kritik bulgular ve kapatılması

| # | Bulgu | Kanıt | Uygulanan düzeltme |
|---|---|---|---|
| K-1 | Canlı `JWT_SECRET` değeri repoda `.gitleaks.toml` allowlist'inde açıktı; `.gitleaks.toml$` yol muafiyeti nedeniyle Gitleaks yakalamıyordu. | `git log -S` ile doğrulandı: değer `382eb5d2` ve HEAD `.gitleaks.toml` içinde; `.gitleaks.toml` yorumundaki "canlı değer eşleşmiyor" ifadesi yanlıştı. | JWT_SECRET 64 baytlık rastgele anahtarla yenilendi (88 karakter base64, 512-bit), backend yeniden başlatıldı (tüm eski oturumlar geçersiz). `.gitleaks.toml`'dan sabit secret literal'leri ve `.gitleaks.toml` yol muafiyeti kaldırıldı; yorum düzeltildi. `.env` git dışı (geçmişte hiç eklenmemiş). |
| K-2 | `AktifOturumService.aktifOturumMu` Redis'te aktif `jti` kaydı yoksa (`null`) token'ı kabul ediyordu (fail-open). | `AktifOturumService.java:182-189`, `AktifOturumServiceTest` "FailOpen" testi. | Metot fail-closed yapıldı: `kullaniciId/jti` boşsa veya Redis'te kayıtlı aktif `jti` yoksa `false`. Test `FailClosed` olarak güncellendi (null/boş jti senaryoları dahil). |
| K-3 | Prod'da HTTPS zorlaması `Host: localhost` / `127.0.0.1` başlığıyla atlatılabiliyordu; yerel HTTP router'ları koşulsuz tanımlıydı. | `config/traefik/dynamic.yml` `web-redirect` kuralı ve `frontend-http-local` / `api-http-local` router'ları. | Router'lar `{{ if eq (env "APP_DOMAIN") "localhost" }}` koşuluna alındı; `else` dalında `web-redirect` tüm host'lar için koşulsuz HTTPS'e yönlendirir, yalnız `frontend`/`api` websecure router'ları tanımlıdır. |
| K-4 | CSRF koruması kapalıydı (`csrf.disable()`), oturum HttpOnly cookie ile taşınıyordu. | `SecurityConfig.java:48` | `CookieCsrfTokenRepository` (`XSRF-TOKEN`, HttpOnly değil, `Path=/`) + `X-XSRF-TOKEN` başlığı; `CsrfCookieFilter`; `Authorization: Bearer` (PAT) istemcileri muaf; `app.security.csrf.enabled` (prod'da `true`) ve test profili için kapatma anahtarı; frontend Axios `withXSRFToken: true`. |
| Y-1 | JWT, login yanıt gövdesinde de dönüyordu (`LoginResponse.token`); frontend bellekte tutup `Authorization: Bearer` ekliyordu. | `LoginResponse.java:22`, `authStore.js:227`, `client.js:171-180` | `LoginResponse.token` `@JsonIgnore` ile gövdeden çıkarıldı. JWT yalnız HttpOnly cookie ile taşınır. `KullaniciControllerTest` cookie ve token'ın gövdede olmadığını doğrular. |
| Y-2 | Traefik'te hardcoded localhost CORS listesi + Spring CORS çift kaynak; `browserXssFilter: true` nginx `X-XSS-Protection: 0` ile çelişiyordu. | `dynamic.yml` `cors-headers`, `security-headers`; canlı başlıklar | Traefik CORS middleware kaldırıldı (tek kaynak Spring `APP_CORS_ALLOWED_ORIGINS`); `browserXssFilter: false`. |
| Y-3 | CSP `img-src ... https:` genişti. | `frontend/security-headers.conf` | `img-src 'self' data: blob:` ile daraltıldı. (`unsafe-eval` bilinçli kalan risk — aşağıya bakın.) |
| Y-4 | Upload limiti uyumsuzdu: arşiv 50 MB kabul ediyor, multipart 10 MB/20 MB, nginx 22m. | `ArsivService.java:593`, `application.properties:197-198`, `frontend/nginx.conf` | multipart `50MB`/`55MB`, nginx `client_max_body_size 56m` olarak hizalandı; uzantı + MIME + magic-byte + path traversal kontrolleri mevcut. |
| Y-5 | Swagger/OpenAPI prod'da açıktı; hata yanıtlarında ayrıntı ayarı açık değildi; `spring-boot-devtools` runtime kapsamındaydı. | `pom.xml:104-109`, `application-prod.properties` | Prod'da `springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`; `server.error.include-*` `never`; devtools `provided` kapsamına alındı (fat jar'da zaten yoktu). |
| Y-6 | `/api/kullanicilar/giris-sirket` ve `/sirket-degistir` ham `Map` gövdesi alıyordu; şifre sıfırlama e-postasında kullanıcı alanları HTML escape edilmiyordu. | `KullaniciController.java`, `KullaniciService.java` | `GirisSirketRequest` / `SirketDegistirRequest` DTO'ları + `@Valid` (NotBlank/NotNull); e-posta `HtmlUtils.htmlEscape` ile güvenli hale getirildi. |

## 2. Doğrulanan mevcut güçlü kontroller

- **Kimlik doğrulama:** BCrypt (parola politikası: 8–72, büyük/küçük harf, rakam, özel karakter), TOTP 2FA + replay koruması (`totpCounterGuncelle`), Passkey/WebAuthn, kısa ömürlü tek kullanımlık `girisToken` (5 dk), QR oturum onayı.
- **Oturum:** HttpOnly + Secure (prod) + SameSite=Strict JWT cookie; `tokenVersion` ile parola değişiminde eski token iptali; Redis `session:aktif` ile tek aktif oturum; `session:revoked` iptal listesi; Redis fail-closed.
- **Brute-force:** `LoginRateLimitFilter` — IP ve kullanıcı adı bağımsız sayaçlar (5/60 sn), 5+/10+ denemede 1/3 sn gecikme, kademeli pencere 60→900 sn, Redis paylaşımlı; giriş/2FA/şifre sıfırlama/oturum uzatma/kurulum uçlarını kapsar. `raspel_giris_deneme_total` metriği + `LoginFailuresSpike/Critical` Prometheus alarmları.
- **Denetim/izleme:** `AuditAspect` AOP audit log, `LOGIN`/`LOGIN_FAILED` audit kayıtları, oturum/cihaz/IP geçmişi, `RiskService` (çoklu başarısız giriş, mesai dışı kritik işlem, kaynaksız bakiye değişimi vb.), TOTP replay logu.
- **Girdi/çıktı:** Fatura/sipariş toplamları sunucuda yeniden hesaplanır (`FaturaService`, `SiparisService`, `OdemeTenderHesaplayici`, `FaturaTutar` negatiflik/iskonto/KDV savunması); Bean Validation 105 uçta, `FaturaKalemDTO`/`FaturaDTO` `@Valid` zinciri.
- **Yetkilendirme/tenant:** Tüm controller'larda `@PreAuthorize`; `platformYoneticisiGerekir` yedek/global dosya uçlarında; `ActuatorGuvenlik` platform admin; `KurulumGuardFilter` ilk kurulum sonrası `/api/kurulum/**` yazma uçlarını kapatır; RBAC testleri (`role-guard.cy.js`, `SecurityConfigTest`).
- **Sır yönetimi:** `.env` takip edilmez; `.env.example` placeholder'lı; `ProdGuvenlikKontrolu` prod'da zayıf/eksik JWT, AI/vault, DB/Redis/RabbitMQ/MinIO ve CORS joker değerlerini reddeder (fail-fast). AI API anahtarları AES-GCM ile şifrelenir ve maskeli döner; PAT'ler SHA-256 hash + tek seferlik gösterim; şifre sıfırlama token'ı SHA-256 hash + 1 saat + atomik tek kullanım + eski token iptali.
- **Veritabanı/container:** `raspelerp_app` NOSUPERUSER/NOCREATEDB/NOCREATEROLE, yalnız CRUD/sequence yetkileri (`config/postgres/init-app-role.sh`); tüm host portları `127.0.0.1`; container'lar non-root (`USER raspel`, `USER nginx`); Flyway ayrı superuser ile; `ProcessBuilder` argüman dizisi (shell injection yok); 7 native sorgu parametreli, JPA adlandırılmış parametreler.
- **Başlıklar/HTTPS:** Traefik TLS ≥1.2 + güçlü cipher'lar; HSTS 1 yıl + includeSubDomains + preload; CSP, X-Frame DENY, nosniff, Referrer-Policy, COOP/CORP, Permissions-Policy; nginx `server_tokens off`; API CSP `default-src 'none'`.
- **Bağımlılık/CI:** `npm audit --omit=dev`: 0 açık; Trivy fs + Gitleaks + `npm audit` CI adımları; `.trivyignore` her CVE için gerekçeli.

## 3. Uygulanan değişikliklerin dosya listesi

| Dosya | Değişiklik |
|---|---|
| `.env` (untracked) | JWT_SECRET yenilendi (64 rastgele bayt, base64). |
| `.gitleaks.toml` | Secret literal'leri ve `.gitleaks.toml` yol muafiyeti kaldırıldı; yorum düzeltildi. |
| `backend/src/main/java/.../AktifOturumService.java` | `aktifOturumMu` fail-closed. |
| `backend/src/main/java/.../LoginResponse.java` | `token` alanı `@JsonIgnore`. |
| `backend/src/main/java/.../SecurityConfig.java` + `CsrfCookieFilter.java` | CSRF çerez/başlık koruması, Bearer muafiyeti. |
| `backend/src/main/java/.../KullaniciController.java`, `GirisSirketRequest.java`, `SirketDegistirRequest.java` | Map → doğrulamalı DTO. |
| `backend/src/main/java/.../KullaniciService.java` | Şifre sıfırlama e-postası HTML escape. |
| `backend/src/main/resources/application.properties`, `application-prod.properties` | CSRF anahtarı, 50/55 MB multipart, prod'da springdoc kapalı, stacktrace/mesaj kapalı. |
| `backend/pom.xml` | devtools `provided`. |
| `config/traefik/dynamic.yml` | Local router'lar yalnız `APP_DOMAIN=localhost`; koşulsuz HTTP→HTTPS; Traefik CORS kaldırıldı; `browserXssFilter: false`. |
| `frontend/nginx.conf`, `frontend/security-headers.conf` | `client_max_body_size 56m`; CSP `img-src` daraltıldı. |
| `frontend/src/api/client.js` | `withXSRFToken: true`. |
| `backend/src/test/.../CsrfSecurityTest.java`, `AktifOturumServiceTest.java`, `KullaniciControllerTest.java`, test `application.properties` | Yeni/güncellenmiş güvenlik testleri. |
| `SECURITY.md`, `CHANGELOG.md`, `docs/ROADMAP.md`, sürüm dosyaları | 2.12.3 sürüm ve güvenlik notları. |

## 4. Doğrulama

### Otomatik testler
- Backend: `mvn -B test` — **2931 test**, 0 hata, 1 atlama (yeni `CsrfSecurityTest` 4 testi dahil).
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` **453 dosya / 4729 test**, `build`, `bundle:check` (**151,8 KB JS / 17,8 KB CSS gzip**) temiz.

### Canlı güvenlik testleri (üretim Docker imajı 2.12.3, http://localhost)
- `/api/durum` → `{"durum":"UP","surum":"2.12.3"}`.
- `GET /api/kurulum/durum` → 200 ve `XSRF-TOKEN` çerezi (`HttpOnly` değil, `Path=/`).
- CSRF'siz `POST /api/kullanicilar/giris` → **401** ile reddedildi (anonim istekte Spring CSRF reddi entry-point üzerinden 401 döner; `CsrfSecurityTest` izole testte 403 doğrular). `XSRF-TOKEN` çerezi + `X-XSRF-TOKEN` başlığıyla `/giris` → **200** (`girisToken`), ardından `/giris-sirket` → **200**.
- `/giris-sirket` yanıtı: `Set-Cookie: jwt=...; Path=/; HttpOnly; SameSite=Strict` (yerel `.env`'de `APP_COOKIE_SECURE=false`; prod'da `true` → `Secure`), gövdede `token` alanı yok.
- Çerezle `GET /api/kullanicilar/ben` → **200**.
- CSRF'siz `POST /api/kullanicilar/cikis` → **401** ve oturum açık kalıyor (`/ben` 200); `X-XSRF-TOKEN` başlığıyla `/cikis` → **204**, sonra `/ben` → **401**.
- CSRF'siz `POST /api/kullanicilar/oturum-uzat` → **401**; başlıklı istek ardışık denemelerde **429** döndü (login rate-limit + `Retry-After` devrede; test sonrası `login:rate:*` anahtarları temizlendi).
- Eski (sızmış) anahtarla üretilen sahte admin JWT ile `/api/kullanicilar/ben` → **401**; yeni anahtarla imzalanmış fakat Redis'te kayıtlı aktif `jti` olmayan token → **401** (fail-closed).
- CORS: izin verilen origin (`http://localhost:5173`) preflight → **200** + `Access-Control-Allow-Origin`; izin verilmeyen origin (`http://evil.example.com`) → **403** (Traefik CORS kaldırıldı, tek kaynak Spring).
- Başlıklar: HTTPS frontend'de HSTS, `X-Frame-Options: DENY`, nosniff, Referrer-Policy, COOP/CORP, Permissions-Policy, CSP `img-src 'self' data: blob:;`, `X-XSS-Protection: 0`; API'de CSP `default-src 'none'`, nosniff, XFO DENY.
- Loopback 8081: `/actuator/health` → **200** (yalnız durum özeti), `/actuator/env` → **401**, `/v3/api-docs` → **401** (prod'da springdoc ayrıca kapalı).
- Not: Traefik dinamik dosya değişikliği ilk denemede otomatik yenilenmediği için `docker compose restart traefik` ile yeniden yüklendi; router/başlık değişikliklerinden sonra bu restart dağıtım adımına eklenmelidir.
- Cypress (üretim build + gerçek backend login/CSRF akışı): `login.cy.js` 4/4, `navigation.cy.js` 16/16, `a11y-smoke.cy.js` 9/9 — **29/29**.
- Gerçek tarayıcı (`http://localhost`, Docker nginx + CSP): `admin/admin123` ile giriş yapıldı, Ana Sayfa açıldı; login sonrası `XSRF-TOKEN` ilk GET ile yeniden yazıldı (Spring `CsrfAuthenticationStrategy` token'ı döndürür), JWT `document.cookie`'de görünmüyor (HttpOnly).

## 5. Kalan riskler ve önerilen takip işleri

1. **Demo admin hesabı:** Çalışan demo veritabanında `admin/admin123` hâlâ geçerli. Üretim ortamına taşınmadan önce parola değiştirilmeli veya ilk girişte parola değiştirme zorunluluğu eklenmeli (uygulama kodu bunu zorlamıyor).
2. **CSP `script-src 'unsafe-eval'`:** vue-i18n runtime mesaj derleyicisi nedeniyle açık. `@intlify/unplugin-vue-i18n` ile mesajları build sırasında önceden derleyip runtime-only moda geçilince kaldırılabilir.
3. **Kalan `@RequestBody Map` uçları (~30):** İstisna, Çalışma, FinansZekası, Depo, CRM anket gibi uçlar DTO + Bean Validation'a taşınmalı; şu an servis içi kontrollerle sınırlı.
4. **2FA secret at-rest:** DB'de düz metin; vault anahtarı ile AES-GCM şifreleme planlanmalı.
5. **Grafana parolası:** `.env`'de 5 karakter (yalnız loopback'te); güçlü parolayla değiştirilmeli.
6. **Bağımlılıklar:** Dev zincirinde 2 high + 11 moderate (`npm audit` dev dahil): jsdom/parse5, vitest/vite-plugin-pwa zinciri; `npm audit fix` / kontrollü yükseltme. Backend `.trivyignore`: Spring Framework 6.2.19 CVE'leri (Spring Boot 4 / Spring 7 geçişi planlı) ve MinIO SDK 8.6.0 (okhttp uyumluluğu); takvimlendirilmeli.
7. **Şifre sıfırlama linki:** Token query string'de; `Referrer-Policy` ile dışarı sızma engellenmiş olsa da hash fragment + tek kullanımlık form akışına taşınması değerlendirilmeli.
8. **Traefik dashboard:** `api.insecure: true` yalnız loopback'e bağlı ve basicAuth koşullu; prod'da `DASHBOARD_BASIC_AUTH` + `DASHBOARD_MIDDLEWARES` zorunluluğu GO-LIVE checklist'te. Başlangıç doğrulaması otomatikleştirilmeli.
9. **Full Cypress paketi** ve gitleaks'in yeni `.gitleaks.toml` ile CI'da 0 bulgu verdiği doğrulanmalı (yerelde gitleaks kurulu değil; CI adımı çalıştırılmalı).
10. **Git geçmişi:** Eski JWT anahtarı geçmiş commit'lerde (`.gitleaks.toml`) duruyor; yenilendiği için artık geçersiz. Repo public ise `git filter-repo`/BFG ile geçmişten temizlenmesi ve force-push koordinasyonu önerilir; aksi halde eski değer yalnız tarihsel kayıt olarak kalır.
