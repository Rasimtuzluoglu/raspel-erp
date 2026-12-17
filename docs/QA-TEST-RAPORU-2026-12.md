# RasPel ERP – Kapsamlı QA, Son Kullanıcı Simülasyonu ve Performans Denetimi

**Tarih:** 17 Aralık 2026
**Sürüm:** `1.38.1` (`f75352c9`, `main`)
**Ortam:** Yerel Docker (PostgreSQL 16 `Europe/Istanbul`, Redis, RabbitMQ, MinIO, backend/frontend 1.38.1)
**Kural:** Bu denetimde uygulama kodu değiştirilmedi. Tüm test verileri izole `QA Test Sirketi (id=6)` / `YUK TESTI (id=5)` şirketlerinde oluşturuldu ve temizlendi; demo `RasPel Test (id=4)` verisi korundu.

---

## 1. Proje Mimarisi Değerlendirmesi

- **Monolit, katmanlı yapı:** Java 21 + Spring Boot 3.5.16, Spring Security (stateless JWT + httpOnly cookie), Spring Data JPA/Hibernate, PostgreSQL 16, Flyway (187 migration), Redis, RabbitMQ, MinIO, ShedLock, Actuator/Prometheus/Grafana, Traefik.
- **Frontend:** Vue 3 Composition API (`<script setup>`), JavaScript, Vite 6.6, PrimeVue 4.5, Tailwind 3.4, Pinia, vue-router, vue-i18n, Chart.js, PWA; 81 view, 116 kayıtlı ortak bileşen, 44 composable, 15 store, 12 API modülü, 88 rota.
- **Backend büyüklüğü:** 86 controller (~778 endpoint), 130 servis, 123 repository, 112 entity, 244 DTO, 251 test dosyası.
- **Çok kiracılılık:** Uygulama katmanında `sirketId` / `TenantChecker`; çoğu entity'de `sirket_id` var, ancak 19 tabloda `sirket_id` FK'si yok. Rol/yetki modeli `sistem.rol` üzerinden kiracıya özeldir (V191), şablon rol fallback'i vardır.
- **Güçlü yönler:** Zengin granül yetki çatısı, kapsamlı idempotency altyapısı, pessimistic kilitli stok/fatura akışları, geniş otomatik test seti, tasarım token ratchet'i, PWA/offline kuyruk, güçlü operasyon dokümantasyonu.
- **Mimari riskler:** Controller sınıfı seviyesindeki rol kısıtları (`hasAnyRole('ADMIN','USER')`) granül `@yetkiKontrol` ile çelişebiliyor; `SirketService` erişim kontrolünde `ADMIN` rolü platform yöneticisi gibi ele alınıyor; bazı tablolarda referans bütünlüğü veritabanı FK'siyle değil yalnızca servis doğrulamasıyla korunuyor; açılış bakiyeleri defter satırı olarak modellenmiyor.

---

## 2. Backend Test Sonuçları

### Mevcut test taban çizgisi
- `mvn -B clean verify`: **BUILD SUCCESS** — **2645 test**, 0 hata, 0 başarısız, 1 atlanan (PostgreSQL Testcontainers, Docker olmayan ortamda otomatik atlanıyor).
- JaCoCo kapısı geçti: instruction **%71,2**, branch **%52,0**, line **%75,5**, method **%70,6**.
- Süre: 04:27.

### QA API doğrulamaları
- **Kimlik / yetki:** 401/403 ayrımı, geçersiz/bozulmuş JWT (`alg:none` dahil) → 401, oturum kapatma, “en son giriş kazanır”, tokenVersion ile eski token iptali, pasif kullanıcı girişi reddi, rate-limit (5 hatalı deneme sonrası 429 + `Retry-After`, artan gecikme) çalışıyor.
- **Performans/ölçek:** Karmaşık listeleme, sayfalama (size 10000 → 200 sınırı), arama/filtreleme, SQLi ve joker kaçışı (`q=%`, `q=' OR 1=1--` → 0 sonuç) güvenli; sıralama geçersiz sütunda 200 ile yok sayılıyor.
- **Hata yönetimi:** Geçersiz JSON, tip uyumsuzluğu, doğrulama hataları (400 + alan bazlı Türkçe mesajlar), bulunamayan kayıt (404), yanlış metot (405), olmayan endpoint (404) tutarlı; 5xx gözlenmedi (bilinçli tetiklenen sipariş PUT senaryosu hariç → QA-09).
- **Eşzamanlılık / transaction:** Oversell engeli (1 stok, 2 paralel satış → 1×201, 1×400, stok 0), yetersiz stokta rollback (stok/cari/fatura sayısı değişmedi), geçersiz 2. kalemde tüm işlemin geri alınması, aynı `X-Idempotency-Key` ile 8 paralel satışta **tek fatura** (201 + 7×200, stok bir kez azaldı), aynı tahsilat anahtarının tekrarında 400 + mükerrer kayıt yok.
- **Bulunan backend hataları:** Aşağıdaki QA-01…QA-12.

---

## 3. Frontend Test Sonuçları

- **Vitest:** **354 spec dosyası / 3639 test geçti**; coverage: statement %52,9, branch %45,94, function %43,03, line %53,98 (kapılar geçti).
- **Statik kapılar:** ESLint (0 warning), `i18n:strict` (6413 kullanılan / 7508 tr-en simetrik), `design:check` (baseline aşılmadı: hex 735, rgb 393, fontPxRem 1198, radiusPx 509), `docs:check` temiz.
- **Build / bundle:** başarılı; ilk yük JS **211,1 KB gzip** (bütçe 220), CSS **21,7 KB** (bütçe 30).
- **Cypress E2E (26 spec):** **234 test — 233 geçti, 1 başarısız** (11 dk 27 sn). Tek hata uygulama hatası değil, spec kusuru: `fatura-form.cy.js:130` `document.querySelector('.p-datatable-table-container')` boş durumda `null` dönüyor ve `scrollWidth` okunurken `TypeError` veriyor (3 denemede de aynı). Diğer tüm spec'ler (a11y-smoke, dashboard, hızlı satış, fatura-form diğer testleri, POS, rol guard, saha, rapor drilldown vb.) geçti.
- **Gerçek tarayıcı (prod build, Traefik `http://localhost`):** Admin ile giriş, `Ana Sayfa`, `Faturalar` (gerçek 30 fatura/özet verisi), `Cari Hesaplar`, `Ayarlar`, `Hızlı Satış` yüklendi; konsolda 5xx yok. Lighthouse (dashboard, desktop snapshot): **Accessibility 100, Best Practices 100, SEO 100, Agentic Browsing 100** (40 audit geçti, 0 başarısız).
- **Kritik UX bulgusu:** MUHASEBE kullanıcısında sol menüde finans/envanter modülleri görünmüyor; `/faturalar`'a geçişte kullanıcı oturumdan atılıyor (QA-02).

---

## 4. ERP İş Akışı Testleri

| Senaryo | Sonuç | Doğrulama özeti |
|---|---|---|
| 1. Normal satış + tahsilat | **PASS** | Cari/stok oluşturma, depoya 100 giriş; 3×150 TL satış → ara 375,00 / KDV 75,00 / genel 450,00; stok 100→97; cari -450; tahsilat 450 NAKIT → kasa 450, fatura `ODENDI` (450/0), cari 0; ekstrede BORC+TAHSILAT. |
| 2. Kısmi tahsilat | **PASS** | 300 TL satış, 100 TL tahsilat → cari -200, fatura `KISMI_ODENDI` (100/200), kasa 550; ekstre 2 satır. |
| 3. İade | **PASS + bulgu QA-05** | Satış 300 TL; 1 adet iade TASLAK→TAMAMLANDI: stok +1, cari -300→-150, kasa -150 (550→400), fatura kalanı azaldı; fazla iade 400; IPTAL ters kayıtları geri aldı; `IPTAL→TAMAMLANDI` reddedildi. Ödenmemiş faturada kasa iadesi yapılabilmesi QA-05. |
| 4. Çoklu depo | **PASS** | Depo A'ya 100 giriş; anlık transfer 20 → A72/B20 (global 92 sabit); onaylı transfer talebi 5 → A67/B25; aşırı transfer ve aynı depo reddedildi; stok hareketleri `FATURA/IADE/TRANSFER/MANUEL` kaynak izleriyle doğru; global stok = A+B = SUM(hareket). |
| 5. Hatalı işlem ve geri alma | **PASS** | Geçersiz JSON 400; olmayan cari 404; olmayan stokla `KESILDI` fatura 404; negatif adet/KDV/iskonto 400; yetersiz stok ve eşzamanlı oversell 400/rollback; bozuk 2. kalemde tüm fatura geri alındı; idempotent tekrar aynı kaydı döndürdü. |
| Fatura iptal / geri alma | **PASS** | KESILDI→IPTAL stok ve cariyi bir kez geri aldı, kayıt `IPTAL` kaldı; tekrar IPTAL çift etki yapmadı (200 no-op); `iptali-geri-al` etkileri yeniden uyguladı; geçmiş kaydı oluştu (MUHASEBE token ile 403 → QA-02). |
| Banka | **PASS** (sınırlı) | Banka oluşturma/güncelleme, HAVALE tahsilatı (banka 0→150, fatura `ODENDI`), kasa→banka (550→450 / 150→250), banka→kasa (banka 210, kasa 490), aşırı transfer 400; aynı IBAN engeli çalışıyor; **bankalar arası transfer endpoint'i uygulamada yok** (NOT TESTED/N/A). |
| Çek / Senet | **PARTIAL** | Oluşturma (PORTFOY), detay + durum logu, vade takvimi, TAHSIL_EDILDI (kasa +500), TAHSIL→PORTFOY reddi çalışıyor; **aynı çekNo ile ikinci kayıt 201** (QA-08). |
| Sipariş | **PARTIAL** | 2 kalemli sipariş sunucu tarafı KDV dahil toplam (800,00 = 666,67 + 133,33), stok/cari etkilenmez, boş kalem 400, `IPTAL` 200; `siparisNo` gönderilmeyen PUT 409 DB hatası (QA-09), `siparisNo` ile PUT 200. |
| İrsaliye | **PASS** | TASLAK oluşturma (stok etkisi yok), HAZIRLANDI, DRIVER olmayan kullanıcıyla sevk reddi, DRIVER ile SEVK_EDILDI (stok 90→88, teslimat oluştu), sevk sonrası IPTAL stok 88→90. |
| Cari yönetimi | **PARTIAL** | Güncelleme/arama/filtre/vergi no benzersizliği/geçmişi olan caride silme engeli çalışıyor; **pasif carilerle satış kabul ediliyor** (QA-04); oluşturmada `aktif:false` yok sayılıyor (QA-10). |
| Kullanıcı yönetimi | **PASS** | Oluşturma, tekrar kullanıcı adı 409, zayıf şifre 400, şifre değiştirme (eski token iptal), pasifleştirme (token iptal, giriş reddi), silme 204/404; platform dışı ADMIN başka kiracıda kullanıcı yönetemiyor. |

### Modül bazlı QA özeti

> Sayılar bu QA koşusunda yürütülen senaryo gruplarını gösterir (otomatik API doğrulamaları + manuel tarayıcı kontrolleri). Toplam otomatik regresyon: backend 2645, frontend 3639, Cypress 234 test.

| Modül | Test edilen senaryo | Başarılı | Başarısız | Atlanan / Bloklu | Durum |
|---|---:|---:|---:|---:|---|
| Kimlik, kullanıcı yönetimi, yetki matrisi | 30 | 25 | 4 | 1 (OKUYUCU rolü yok) | **FAIL** |
| Cari Hesap | 12 | 10 | 2 | 0 | **PARTIAL** |
| Stok | 14 | 13 | 1 | 0 | **PARTIAL** |
| Satış & Sipariş | 16 | 14 | 2 | 0 | **PARTIAL** |
| Kasa | 10 | 9 | 1 | 0 | **FAIL** |
| Banka | 9 | 8 | 0 | 1 (banka-banka transfer yok) | **PASS (sınırlı)** |
| Fatura & İrsaliye | 20 | 16 | 4 | 0 | **FAIL** |
| Çek & Senet | 7 | 6 | 1 | 0 | **PARTIAL** |
| Depo / Çoklu Depo | 8 | 8 | 0 | 0 | **PASS** |
| Muhasebe / Rapor | 4 | 3 | 0 | 1 (MUHASEBE erişimi, QA-02) | **PARTIAL** |
| Güvenlik | 22 | 17 | 3 | 2 | **PARTIAL** |
| Performans / Yük | 5 | 5 | 0 | 0 | **PASS** |
| Frontend / E2E / UX | 20 | 18 | 2 | 0 | **PARTIAL** |

---

## 5. Veritabanı Değerlendirmesi

- **Bütünlük (yeni QA verisi):** `cari.bakiye == SUM(hareket.bakiyeEtkisi)` tüm QA carilerinde birebir doğrulandı (10021–10024). `stok.miktar == SUM(GIRIS-CIKIS)` ve `stok.miktar == SUM(depo_stok)` doğrulandı (92 = 67 + 25). Fatura toplamları KDV dahil kanonik modelle tutarlı (ör. 450 = 375 + 75; 200 = 166,67 + 33,33). Kasa/banka yeni hesaplarında bakiye = hareket neti (550, 250,75, -100, banka 210). İptal/iade hareketleri soft-iptal ile ters kayıt üretiyor; `fatura_kalem` yetim satırı yalnızca test sırasında oluşturuldu ve temizlendi.
- **Bilinen veri borcu / bulgular:** Demo şirkette `muhasebe.kasa` bakiyeleri hareket defteriyle uyuşmuyor (ANA KASA 70.190,50 vs 13.302,50; OFİS KASA 9.920,00 vs -29.080,00) ve Yapı Kredi Bankası 48.777,00 vs 0; açılış/dever bakiyeleri hareket satırı olarak modellenmemiş (QA-07). `maliyet.stok_maliyet_hareket` için 13 yetim `stok_id` kaydı mevcut; `fatura_kalem.stok_id` FK'si yok ve TASLAK faturada var olmayan stok kabul ediliyor (QA-06). `sistem.donem` tablosu boş olduğundan dönem kilidi fiilen devre dışı (bilinen risk). 19 tabloda `sirket_id` FK'si yok.
- **Şema hijyeni:** Float/double kolon **0**; para alanları `numeric(19,2)` (154 numeric kolon); 145 `timestamp without time zone`, 6 `timestamptz`; Flyway 187/187 başarılı, başarısız migration 0; 433 indeksin 364'ü bu boş demo ortamda hiç taranmamış (istatistiksel, tek başına sorun değil); `fatura` 100k satırda tarih sıralı ilk 50 sorgusu `idx_fatura_sirket_tarih` üzerinden **1,37 ms**.
- **Temizlik doğrulaması:** Tenant 5 ve 6'ya ait 88 `sirket_id` tablosunda 0 satır; `admin_test` ve tüm `qa_*` kullanıcıları silindi; demo şirket sayıları değişmedi (30 fatura, 8 cari, 9 stok, 2 kasa, 1 banka, 3 kullanıcı, 1 depo, 5 rol); demo `fatura_sablonu` ve `pos_fis_ayarlari` yedek dump'a göre SHA-256 ile birebir doğrulandı.

---

## 6. Güvenlik Değerlendirmesi

**Doğrulanan kontroller (PASS):**
- Kimliksiz erişim 401; geçersiz/bozulmuş JWT ve `alg:none` 401; `jwt` cookie `HttpOnly; SameSite=Strict; Path=/` (yerelde Secure kapalı, prod ayarı ortamdan); oturum kapatma/şifre değiştirme/eski oturum iptali çalışıyor.
- CORS: izinli origin yansıtılıyor, `evil.example` preflight **403**; `Access-Control-Allow-Credentials: true` yalnızca izinli origin'de.
- Güvenlik başlıkları (Traefik üzerinden prod): CSP (`frame-ancestors 'none'`, `object-src 'none'`), HSTS, X-Frame-Options DENY, nosniff, Referrer-Policy, Permissions-Policy mevcut.
- Kayıt bazlı IDOR: başka kiracının cari/fatura/stok/kasa/banka/hareket/PDF/para-izi/geçmiş uçları 404; audit-log ve aktif oturum listeleri kiracıya filtreli; kullanıcı yönetimi/şifre sıfırlama başka kiracıda 404; şirket oluşturma/silme platform yöneticisi dışına kapalı.
- SQLi: arama/filtrede `' OR 1=1--`, `%`, `_` güvenli (LIKE kaçışı); XSS: `v-html` kullanımı yok, Vue varsayılan kaçışı; loglarda parola/JWT sızıntısı bulunmadı.
- Rate limit: 5 hatalı girişten sonra 6. istek **429**, `Retry-After: 57`, artan gecikme (1 sn) doğrulandı.

**Güvenlik bulguları:** QA-01 (çapraz kiracı şirket ayarı okuma/yazma — HIGH), QA-03 (satış rolü kasa yönetimi — HIGH), QA-12 (actuator metrikleri tenant ADMIN'e açık — LOW), QA-15/QA-14 (JWT gövdede dönüyor; paylaşımlı IP rate-limit — INFO/LOW).

---

## 7. Performans Değerlendirmesi

**Veri seti (`id=5`, izole):** 5.000 cari, 2.000 stok, 100.000 fatura, 300.000 fatura kalemi, 150.000 cari hareketi, 200.000 stok hareketi (istenen minimumların üzerinde: 1.000 cari / 10.000 stok hareketi / 10.000 satış / 50.000 işlem).

**k6 karma okuma + barkod araması (30 sn, Docker ağından):**

| Eşzamanlı VU | İstek | Throughput | avg | p90 | p95 | p99 | Hata | Backend CPU (max) | Backend RAM | DB RAM |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 169 | 5,6 req/s | 13,9 ms | 27,6 ms | 32,1 ms | eşik < 1,5 sn (geçti) | %0 | %43,6 | 0,80 GiB | 0,75 GiB |
| 5 | 796 | 26,2 req/s | 9,5 ms | 21,1 ms | 22,9 ms | eşik < 1,5 sn (geçti) | %0 | %67,9 | 0,82 GiB | 0,77 GiB |
| 10 | 1.626 | 53,5 req/s | 8,3 ms | 18,95 ms | 20,8 ms | eşik < 1,5 sn (geçti) | %0 | %53,5 | 0,80 GiB | 0,79 GiB |
| 20 | 3.183 | 104,3 req/s | 8,0 ms | 18,1 ms | 20,2 ms | eşik < 1,5 sn (geçti) | %0 | %112,9 | 0,80 GiB | 0,80 GiB |
| 20 (p99 ölçümlü tekrar) | 3.339 | 109,1 req/s | 7,4 ms | 17,8 ms | 19,1 ms | **22,07 ms** | %0 | — | — | — |

- Tüm hedefler (API p95 < 500 ms, listeleme p95 < 800 ms, hata < %1) rahatça karşılandı; check başarısı %100. Bellek 0,80–0,82 GiB'de stabil; 20 VU'da backend CPU çift çekirdeğe yakın (%112,9) ama gecikme düşük.
- `EXPLAIN (ANALYZE, BUFFERS)` — 100k fatura üzerinde `ORDER BY tarih DESC LIMIT 50`: `idx_fatura_sirket_tarih` Index Scan Backward + Incremental Sort, **1,368 ms**, 399 shared hit. Yavaş SQL gözlenmedi; `pg_stat_statements` eklentisi kurulu olmadığı için sorgu bazlı tarihsel sıralama alınamadı (ortam notu).
- Önceki referanslarla uyumlu; stress/soak/spike bu turda yeniden koşulmadı (mevcut belgelerdeki değerler geçerli).

---

## 8. Kullanıcı Deneyimi Değerlendirmesi

- **Admin:** Tüm ana sayfalar gerçek veriyle açılıyor; dashboard, fatura listesi (30 kayıt, 23 kesilmiş), cari, ayarlar, hızlı satış akıcı; koyu tema varsayılan, Lighthouse erişilebilirlik/SEO/BP 100.
- **MUHASEBE (kritik):** Roller ve yetkiler veritabanında tanımlı olmasına rağmen `/api/yetkiler` 403 döndüğü için menüde Finans/Envanter yok; doğrudan `/faturalar`'a gidince router izin yenilemesi 403 alıp oturumu kapatıyor ve “İşlem başarısız – Bu işlem için yetkiniz bulunmamaktadır” mesajıyla giriş ekranına düşüyor. Muhasebe profili bu haliyle kullanılamaz (QA-02).
- **Satış (USER) / Saha / Şoför:** USER modülleri görebiliyor (fatura, stok, kasa, banka) ancak kasa yazma yetkisi gereğinden geniş (QA-03); SAHA yalnızca saha portalı erişiyor; DRIVER cari/stok/sipariş okuyabiliyor, yazma uçları 403. “Okuyucu” için ayrı bir rol bulunmuyor.
- **Genel UX:** Form doğrulama mesajları Türkçe ve alan bazlı; para/tarih formatları tutarlı; Cypress a11y smoke ve axe testleri geçti (1 spec kusuru hariç). Klavye/odak tuzakları ve oturum sayacı yerleşimi önceki turlarda iyileştirilmiş durumda.

---

## 9. Bulunan Hatalar

### QA-01 — Çapraz kiracı şirket ayarlarını okuma ve değiştirme (IDOR / Broken Access Control)
- **Önem:** HIGH
- **Modül:** Şirket / Ayarlar (`SirketController`, `SirketService`)
- **Açıklama:** Kiracı yöneticisi (şirket 6 ADMIN'i), başka bir kiracının (şirket 4) şirket kaydını okuyabiliyor, tüm şirketleri listeleyebiliyor ve şirket ayarlarını (fatura şablonu, POS fiş ayarları, logo) değiştirebiliyor.
- **Tekrarlama:**
  1. Şirket 6'da ADMIN kullanıcıyla giriş yapın (`qa_admin`).
  2. `GET /api/sirketler?size=50` → şirket 4 ve 6 döner.
  3. `GET /api/sirketler/4` → 200, şirket 4 vergi no/iletişim bilgileri.
  4. `GET /api/sirketler/4/fatura-sablonu` ve `/pos-fis-ayarlari` → 200.
  5. `PUT /api/sirketler/4/fatura-sablonu`, `/pos-fis-ayarlari`, `/logo` → 200, değer değişir (test aynı değer veya yedekten geri yükleme ile doğrulandı; demo değerler SHA-256 ile birebir restore edildi).
- **Beklenen:** 403/404; yalnızca kendi kiracısı.
- **Gerçekleşen:** 200 + veri sızıntısı/değişiklik.
- **İlgili dosya/API:** `SirketService.erisimKontrol` (`role == ADMIN` erken dönüşü), `tumunuGetir` (`findAll`), `/api/sirketler/**`.
- **Kök neden:** Platform yöneticisi kontrolü (`platformYoneticisiMi()`) yerine yalnızca `ADMIN` rolüne güvenilmesi.
- **Çözüm:** `erisimKontrol` ve yazma doğrulamalarında `platformYoneticisiMi()` kullanın; `tumunuGetir`'i kullanıcının üye olduğu şirketlerle sınırlayın (platform yöneticisi hariç); başka kiracı için 404; regresyon testleri ekleyin.

### QA-02 — MUHASEBE rolü modüllere erişemiyor; menüler kayboluyor ve gezinme oturumu kapatıyor
- **Önem:** HIGH
- **Modül:** Yetkilendirme / Fatura / Stok / Sipariş / İrsaliye / Yetki
- **Açıklama:** MUHASEBE rolünün `FATURA_READ/WRITE`, `STOK_READ`, `SIPARIS_*`, `IRSALIYE_*` dahil 24 yetkisi var; ancak `/api/yetkiler` ve `/api/yetkiler/roller` controller'ları `hasAnyRole('ADMIN','USER')` olduğu için 403 dönüyor. Ayrıca Fatura/Stok/Sipariş/İrsaliye controller'ları sınıf seviyesinde `hasAnyRole('ADMIN','USER')` (veya `ADMIN,USER,DRIVER`) kullandığından MUHASEBE granül yetkilerine rağmen 403 alıyor. Frontend izin listesini yükleyemeyince finans/envanter menüleri gizleniyor; izinli bir rotaya gidildiğinde hata 403 olarak yorumlanıp oturum kapatılıyor.
- **Tekrarlama:**
  1. MUHASEBE rollü kullanıcıyla (`qa_muhasebe`) giriş yapın.
  2. `GET /api/yetkiler` → 403; `GET /api/yetkiler/roller` → 403.
  3. `GET /api/faturalar`, `GET /api/stoklar`, `GET /api/siparisler`, `GET /api/irsaliyeler` → 403 (izin var).
  4. UI: menüde Finans/Envanter yok; `/faturalar`'a gidince `/giris`'e yönlenir ve “İşlem başarısız – Bu işlem için yetkiniz bulunmamaktadır” görünür.
- **Beklenen:** MUHASEBE fatura/stok/sipariş/irsaliye işlemlerini yapabilmeli, yetki listesini okuyabilmeli.
- **Gerçekleşen:** 403 ve kullanıcı oturumunun kapatılması.
- **İlgili dosya/API:** `YetkiController` (`hasAnyRole('ADMIN','USER')`), `FaturaController`/`StokController`/`SiparisController`/`IrsaliyeController` sınıf `@PreAuthorize`, `authStore.yetkileriYukle` / `cikisYap` 403 davranışı.
- **Kök neden:** Sınıf seviyesi rol kısıtları ile granül yetki matrisinin uyumsuzluğu; 403'ün oturum hatası gibi ele alınması.
- **Çözüm:** Sınıf seviyesi kontrolleri `hasAnyRole('ADMIN','USER','MUHASEBE','DRIVER','SAHA')` + metot seviyesi `@yetkiKontrol` ile granül yetkilere devredin; `YetkiController` okuma uçlarına MUHASEBE'yi ekleyin; frontend'de 403'te yalnızca yetki reddi gösterin, oturumu kapatmayın; rol matrisi testlerini gerçek yetkilerle genişletin.

### QA-03 — Satış rolü (USER) kasa hesabı açabiliyor ve kasa hareketi giriyor
- **Önem:** HIGH
- **Modül:** Kasa / Yetkilendirme
- **Açıklama:** Şablon `USER` rolünde `FINANS_WRITE` bulunduğu ve `KasaController` yazma uçları `FINANS_WRITE` ile açıldığı için satış elemanı `POST /api/kasalar` ve `POST /api/kasalar/{id}/hareketler` çağırabiliyor; kasa bakiyesi değişiyor. Talep edilen SATIS_ELEMANI profili “yetkisi olmayan finansal işlemlere erişememeli” kuralını ihlal ediyor. (Aynı şekilde `POST /api/tahsilat` sınıf kontrolünde USER'a açık.)
- **Tekrarlama:** `qa_satis` (USER) ile `POST /api/kasalar {"ad":"..."}` → 201; ardından `POST /api/kasalar/{id}/hareketler {"tur":"GELIR","tutar":250.75,"hareketTarihi":"2026-12-17"}` → 201; kasa bakiyesi 250,75.
- **Beklenen:** 403 (finans yazma yalnızca ADMIN/MUHASEBE veya açık onay).
- **Gerçekleşen:** 201 ve kasa bakiyesinde değişim.
- **İlgili dosya/API:** `YetkiSeedRunner`/rol şablonu (`USER` `FINANS_WRITE`), `KasaController.olustur/hareketEkle`, `TahsilatController.tahsilatGir`.
- **Kök neden:** Müşteri şablon rolünde finans yazma yetkisinin fazla verilmesi.
- **Çözüm:** USER şablonundan `FINANS_WRITE/FINANS_READ` politika kararına göre kaldırın veya yalnızca POS/tahsilat kapsamına indirin; kasa yönetimi yazma uçlarını ADMIN/MUHASEBE'ye kapatın; mevcut kiracıların USER rolleri için migration/uyarı ekleyin.

### QA-04 — Pasif cari ile KESİLDİ fatura oluşturulabiliyor
- **Önem:** MEDIUM
- **Modül:** Cari / Fatura
- **Açıklama:** `aktif=false` yapılan cari için `POST /api/faturalar` (`durum: KESILDI`) 201 döndürüyor; stok düşülüyor, cari borç ve defter kaydı oluşuyor.
- **Tekrarlama:** Cariyi `aktif=false` yapın; `POST /api/faturalar` ile 1 kalem satış kesin → 201 (ör. fatura 212311).
- **Beklenen:** 400/409 “Pasif cariyle işlem yapılamaz”.
- **Gerçekleşen:** 201.
- **İlgili dosya/API:** `FaturaService` cari doğrulaması, `POST /api/faturalar`.
- **Kök neden:** Fatura oluşturmada `cariHesap.aktif` kontrolü yok.
- **Çözüm:** Taslak dışı satış/alış faturasında pasif cariyi reddedin; sipariş/iade/çek uçlarında da aynı kontrolü uygulayın; test ekleyin.

### QA-05 — Ödenmemiş faturada iade tamamlanınca kasadan nakit iadesi yapılıyor
- **Önem:** MEDIUM
- **Modül:** İade / Kasa / Cari
- **Açıklama:** `kasaId` verilerek TAMAMLANDI yapılan satış iadesinde, fatura hiç ödenmemiş olsa bile kasadan nakit çıkışı yapılırken cari borç da iade tutarı kadar azaltılıyor (çifte fayda).
- **Tekrarlama:** 300 TL ödenmemiş satış faturasına 150 TL iade (kasa seçili) oluştur → TAMAMLANDI; kasa 550→400, cari -300→-150, fatura kalanı 300→150.
- **Beklenen:** Ödenmemiş kısım için yalnızca cari borç azalmalı; nakit iade yalnızca tahsil edilmiş tutarla sınırlı olmalı.
- **Gerçekleşen:** Cari azalması + kasa çıkışı birlikte uygulanıyor.
- **İlgili dosya/API:** `IadeService.stokHareketleriIsle` / `iadeOdemeYap`.
- **Kök neden:** İade tutarı için fatura `odenenTutar` kontrolü yapılmaması.
- **Çözüm:** Nakit iadeyi `min(iadeTutar, fatura.odenenTutar - oncekiIadeler)` ile sınırlayın, aşan kısmı yalnızca cari alacak olarak yazın; UI'da kasa seçimini buna göre kısıtlayın.

### QA-06 — TASLAK faturada var olmayan stokId kabul ediliyor; FK eksikliği
- **Önem:** MEDIUM
- **Modül:** Fatura / Veritabanı
- **Açıklama:** `POST /api/faturalar` (`durum: TASLAK`, `stokId: 99999999`) 201 döndürüyor ve `fatura_kalem.stok_id` yetim kalıyor; aynı istek `KESILDI` iken 404 ile reddediliyor. `fatura_kalem.stok_id` için FK yok; `maliyet.stok_maliyet_hareket` tablosunda da 13 legacy yetim `stok_id` var.
- **Tekrarlama:** Geçerli cari ile `durum: TASLAK`, `kalemler[0].stokId: 99999999` → 201; `GET /api/faturalar/{id}` oluşan taslağı döndürür.
- **Beklenen:** 400/404; stok referansı olmayan satır oluşmamalı (serbest metin kalem gerekiyorsa `stokId` null olmalı).
- **Gerçekleşen:** 201 + yetim kalem.
- **İlgili dosya/API:** `FaturaService` taslak yolu; `fatura.fatura_kalem` şeması.
- **Kök neden:** Stok varlık doğrulamasının yalnızca kesme (KESILDI) yolunda yapılması ve DB FK'sinin olmaması.
- **Çözüm:** Taslakta da `stokId` doluysa varlık + tenant doğrulaması yapın; yetimleri temizleyip FK ekleyin (NOT VALID → VALIDATE); maliyet defteri yetimlerini raporla/temizleyin.

### QA-07 — Kasa/banka bakiyeleri defterle uyuşmuyor; açılış bakiyesi hareketi yok
- **Önem:** MEDIUM
- **Modül:** Kasa / Banka / Veri Bütünlüğü
- **Açıklama:** Demo şirket 4'te `muhasebe.kasa.bakiye` ile `SUM(kasa_hareket)` tutarsız: ANA KASA 70.190,50 vs 13.302,50; OFİS KASA 9.920,00 vs -29.080,00; banka 48.777,00 vs 0. Yeni oluşturulan QA kasaları/bankası ise birebir tutarlı (550 = 550, 250,75, -100; banka 210). `kasa` tablosunda açılış bakiyesi alanı/`ACILIS` hareket modeli yok.
- **Tekrarlama:** `SELECT k.id, k.bakiye, SUM(kh.tutar...) FROM muhasebe.kasa k LEFT JOIN muhasebe.kasa_hareket kh ... WHERE k.id IN (1,2) GROUP BY ...`; banka için `finans.banka_hareketi` ile aynı sorgu.
- **Beklenen:** Kasa bakiyesi = açılış + girişler - çıkışlar; banka = açılış + alacak - borç.
- **Gerçekleşen:** Farklar mevcut; yeniden hesaplama/raporlama güvenilirliği etkilenir.
- **İlgili dosya/API:** `KasaService`, `BankaService`, seed/migration verisi.
- **Kök neden:** Geçmiş/demo veride bakiyelerin hareket üretilmeden doğrudan yazılması; açılış hareketi modelinin olmaması.
- **Çözüm:** Kasa/banka için `ACILIS` hareketi (veya açılış bakiyesi kolonu + denklem raporu) modelleyin; mevcut farklar için mutabakat düzeltme hareketi üretin; production verisini raporlayın.

### QA-08 — Aynı çek/senet numarası ile mükerrer kayıt oluşturulabiliyor
- **Önem:** MEDIUM
- **Modül:** Çek/Senet
- **Açıklama:** Aynı banka/çekNo/vade/tutar ile iki kez `POST /api/cek-senet` → her ikisi de 201; portföyde mükerrer kayıt oluşuyor ve aynı çek iki kez tahsil edilebilir hale geliyor.
- **Tekrarlama:** `POST /api/cek-senet` iki kez aynı gövdeyle → id 4 ve 5 oluşur.
- **Beklenen:** 409/400 mükerrer çek/senet uyarısı (veya benzersizlik kısıtı).
- **Gerçekleşen:** 201 iki kayıt.
- **İlgili dosya/API:** `CekSenetService.olustur`, `muhasebe.cek_senet`.
- **Kök neden:** `cek_no` için benzersizlik kontrolü/kısıtı yok.
- **Çözüm:** Şirket+banka+çekNo (veya şirket+çekNo) için unique indeks ve servis kontrolü ekleyin; import/geçmiş veriyi tarayın.

### QA-09 — Sipariş PUT isteğinde `siparisNo` alanı yoksa 409 veritabanı hatası
- **Önem:** MEDIUM / LOW (UI bu düzenleme yolunu kullanmıyor)
- **Modül:** Sipariş
- **Açıklama:** `PUT /api/siparisler/{id}` gövdesinde `siparisNo` gönderilmezse `SiparisService.guncelle` mevcut numarayı korumak yerine `null` set ediyor; DB NOT NULL ihlali → 409 “Veritabanı hatası. İşlem gerçekleştirilemedi.” Aynı istek `siparisNo` ile 200 dönüyor.
- **Tekrarlama:** Sipariş oluştur; `PUT /api/siparisler/{id}` gövdesinden `siparisNo` çıkar → 409; `siparisNo` ekle → 200.
- **Beklenen:** Mevcut `siparisNo` korunmalı; kısmi güncelleme 200.
- **Gerçekleşen:** 409 genel DB hatası.
- **İlgili dosya/API:** `SiparisService.guncelle` (`s.setSiparisNo(dto.getSiparisNo())`).
- **Kök neden:** Null alanın mevcut değerin üzerine yazılması.
- **Çözüm:** `dto.getSiparisNo()` boş/null ise mevcut değeri koruyun; alan güncellemelerinde `if (dto.getX() != null)` deseni uygulayın; 409 yerine anlamlı 400/404.

### QA-10 — Cari oluştururken `aktif:false` yok sayılıyor
- **Önem:** LOW
- **Modül:** Cari
- **Açıklama:** `POST /api/cari-hesaplar {"aktif":false}` ile oluşturulan cari `aktif=true` olarak kaydediliyor; pasif oluşturmak için ayrıca PUT gerekli.
- **İlgili dosya/API:** `CariHesapService` builder'ında `aktif` alanının kopyalanmaması.
- **Çözüm:** `.aktif(dto.getAktif() != null ? dto.getAktif() : true)` ekleyin ve test edin.

### QA-11 — Yetki/doğrulama hatalarında HTTP durum kodları semantik değil
- **Önem:** LOW
- **Modül:** Genel API / Hata Yönetimi
- **Açıklama:** Platform yöneticisi gerektiren uçlar (`POST/DELETE /api/sirketler`, `GET /api/backups`) 403 yerine 400 döndürüyor; hatalı giriş ve pasif kullanıcı girişi 401 yerine 400; mükerrer vergi no 400 (409 daha uygun); mükerrer IBAN 400. İşlev bozulmuyor ancak istemcilerin hata sınıflandırması zorlaşıyor.
- **Çözüm:** `BusinessException` yerine ilgili durum için `AccessDeniedException`/özel exception → 403/401/409 eşleyin; `GlobalExceptionHandler`'ı genişletin.

### QA-12 — Actuator metrikleri herhangi bir kiracı ADMIN'ine açık
- **Önem:** LOW
- **Modül:** Güvenlik / Actuator
- **Açıklama:** `qa_admin` (kiracı 6 ADMIN) `GET /actuator/prometheus` ve `/actuator/metrics` → 200; anonim erişim 401 (iyi). Metrikler node geneli olmakla birlikte kiracı yöneticisine açık olması bilgi sızıntısı/saldırı yüzeyi oluşturur.
- **Çözüm:** Bu uçları platform yöneticisi beyaz listesine veya yalnızca `PROMETHEUS` makine token'ına/servis hesabına bağlayın.

### QA-13 — Cypress `fatura-form.cy.js` boş durumda null `scrollWidth` hatası (test kusuru)
- **Önem:** LOW (test altyapısı)
- **Modül:** Frontend E2E
- **Açıklama:** `/faturalar/yeni`'de `.p-datatable-table-container` bulunmadığında doğrudan `scrollWidth` okunuyor; 234 testten 1'i 3 denemede de `TypeError` ile düştü. Uygulama hatası değil; testin seçiciyi varlık kontrolü yapmadan kullanması.
- **Çözüm:** `querySelector` sonucunu `if (kapsam)` ile koruyun veya tablo/boş durum ayrımına göre ölçün; `cy.get(...).should('be.visible')` ile bekleme ekleyin.
- **Ek test altyapısı boşlukları:** 77 controller testi `@AutoConfigureMockMvc(addFilters = false)` kullandığından HTTP/Spring Security filtresi test edilmiyor; Cypress tüm API'leri mock'ladığı için gerçek backend entegrasyonunu kapsamıyor; `scripts/e2e-workflow-test.mjs` `http://localhost` ve eski `companyName` varsayımlarıyla güncel ortamda çalışmıyor ve test verisi bırakıyor; PostgreSQL Testcontainers testi Docker olmayan CI adımında atlanıyor.

### QA-14 — Login rate-limit paylaşımlı IP kovası (INFO/LOW)
- **Önem:** INFO
- **Açıklama:** 5 hatalı girişten sonra tüm kullanıcılar için IP başına 429 (60 sn) uygulanıyor; ofis NAT'ı arkasında tek kullanıcının hataları tüm ekibi kilitleyebilir. Artan gecikme (1 sn) ve kullanıcı bazlı sayaç doğru çalışıyor.
- **Öneri:** IP eşiğini makul seviyede yükseltin veya IP+kullanıcı birleşik politika uygulayın; başarılı girişin kullanıcı sayacını sıfırlaması korunmalı.

### QA-15 — Login yanıtında JWT gövdesi dönüyor (INFO)
- **Önem:** INFO
- **Açıklama:** `POST /api/kullanicilar/giris-sirket` yanıtı `token` alanında JWT'yi döndürüyor; frontend bunu `localStorage`/`sessionStorage`'a yazmıyor ve cookie `HttpOnly; SameSite=Strict` kullanıyor. Yine de yanıt gövdesi istemci JS'i/ara katman loglarınca okunabilir.
- **Öneri:** Tarayıcı akışında token'ı cookie ile sınırlayıp gövdeden çıkarın (yalnızca API/mobil istemci için isteğe bağlı `token` alanı).

### QA-16 — Bilgi: Kanonik fiyat ve bakiye işaret konvansiyonu (INFO)
- **Önem:** INFO
- **Açıklama:** Fatura `birimFiyat` KDV dahil kabul edilip `araToplam/KDV` ayrıştırılıyor; testlerde tutarlar tutarlı. Cari bakiyede uygulama konvansiyonu **negatif = tahsil edilecek (borç), pozitif = ödenecek (alacak)** ve UI etiketleri (Tahsil Edilecek / Ödenecek) buna göre; standart “borç - alacak” işaretinden terstir ancak kod ve UI içinde tutarlıdır. Yeni QA carilerinde `bakiye == SUM(hareket etkisi)` birebir sağlandı.
- **Öneri:** Bu konvansiyonu API dokümanı ve dış entegrasyon sözleşmesinde açıkça belirtin; muhasebe/rapor eşlemelerinde işaret dönüşümünü tek noktada yapın.

---

## 10. İyileştirme Önerileri

1. **Yetkilendirmeyi tek matristen yönetin:** Controller sınıf rollerini kaldırıp tüm okuma/yazma uçlarını granül `@yetkiKontrol` ile koruyun; MUHASEBE/SAHA/DRIVER şablon yetkileriyle gerçek erişim matrisini otomatik test edin.
2. **Kiracı sınırını servis katmanında zorunlu kılın:** Platform yöneticisi kontrolünü rol adından değil beyaz listeden yapın; `findAll` benzeri sorguları kiracı filtresine zorlayın; tüm `sirket_id` tablolarına FK/migration ekleyin.
3. **Finansal değişmezleri (invariant) CI'ya bağlayın:** Kasa/banka/cari/stok denklemlerini düzenli çalışan bir SQL kontrol script'i ve entegrasyon testiyle doğrulayın; açılış bakiyelerini hareketle modelleyin.
4. **Pasif cari/stok üzerinde işlem engellerini ortak doğrulama servisine taşıyın:** Fatura, iade, sipariş, çek/senet, irsaliye uçlarında `aktif` kontrolü standart hale gelsin.
5. **API hata sözleşmesini standartlaştırın:** 400/401/403/404/409 ayrımını netleştirin; yanıtlarda stack/DB ayrıntısı sızdırmayın.
6. **Test altyapısını gerçek entegrasyonla güçlendirin:** Filtreli MockMvc testlerini artırın, Cypress'in en az kritik akışlarını gerçek backend'e karşı (izole test şirketiyle) koşun, bozuk E2E spec'ini ve stale workflow script'ini onarın; `pg_stat_statements`'i test ortamında açın.

---

## 11. Önceliklendirilmiş Düzeltme Planı

| Öncelik | İş | İlgili bulgu | Tahmini efor |
|---|---|---|---|
| P0 (hemen) | MUHASEBE yetki/rol uyumsuzluğunu gider (YetkiController okuma + Fatura/Stok/Sipariş/İrsaliye sınıf kontrolleri + 403'te logout etmeme) | QA-02 | 1-2 gün |
| P0 | Çapraz kiracı şirket ayarı okuma/yazmayı kapat (`platformYoneticisiMi` + tenant filtre) | QA-01 | 0,5-1 gün |
| P0 | USER şablonundan gereksiz finans yazma yetkisini kaldır / kasa yazmayı sınırla | QA-03 | 0,5 gün + veri güncelleme |
| P1 | Pasif cariyle satış/işlem engeli + cari oluşturmada `aktif` düzeltmesi | QA-04, QA-10 | 0,5 gün |
| P1 | İadede ödenen tutar sınırı ve nakit iade düzeltmesi | QA-05 | 1 gün |
| P1 | TASLAK fatura stok doğrulaması + `fatura_kalem.stok_id` FK ve yetim temizliği | QA-06 | 1 gün |
| P1 | Kasa/banka açılış & mutabakat düzeltmesi; demo/prod veri raporu | QA-07 | 1-2 gün |
| P2 | Çek/senet benzersizlik kısıtı; sipariş PUT kısmi güncelleme; HTTP durum kodu standardı | QA-08, QA-09, QA-11 | 1 gün |
| P2 | Cypress spec düzeltmesi + test altyapısı boşlukları; actuator erişimini platform sınırına al | QA-12, QA-13 | 1 gün |
| P3 | Rate-limit IP politikası ve login yanıtından token çıkarma; dokümantasyon | QA-14, QA-15, QA-16 | 0,5 gün |

---

## 12. Genel Sistem Kalite Değerlendirmesi

**Genel not: 7,5 / 10 — güçlü mimari ve test disiplini, yetkilendirme/kiracı sınırlarında ciddi açıklar.**

| Alan | Değerlendirme |
|---|---|
| Mimari ve kod organizasyonu | İyi: tutarlı katmanlar, zengin DTO/validasyon, idempotency ve kilit desenleri. |
| Otomatik test ve CI | Çok iyi: 2645 backend + 3639 frontend testi, JaCoCo/Vitest kapıları, lint/i18n/design/docs/bundle; Cypress'te 1 spec kusuru ve filtreli test boşlukları var. |
| ERP iş akışları | İyi: temel satış, kısmi tahsilat, iade, iptal, çoklu depo, irsaliye sevki ve eşzamanlılık doğru çalışıyor; pasif cari ve ödenmemiş fatura iadesi gibi iş kuralı boşlukları mevcut. |
| Veri bütünlüğü | Yeni işlemlerde güçlü (defter = bakiye, stok = hareket, depo toplamı); eksik FK'ler, demo açılış bakiyeleri ve maliyet yetimleri teknik borç. |
| Güvenlik | Kimlik/cookie/CORS/SQLi/XSS/IDOR (kayıt bazlı) ve rate-limit büyük ölçüde sağlam; **çapraz kiracı şirket ayarı (HIGH)**, **MUHASEBE erişim kopukluğu (HIGH)** ve **USER finansal yazma (HIGH)** düzeltilmeden üretime çıkılmamalı. |
| Performans | Mükemmel: 20 VU'da %0 hata, p95 ~20 ms, 104-109 req/s, bellek stabil; 100k fatura sorgusu 1,37 ms. |
| Kullanıcı deneyimi | Admin ve satış akışları akıcı, erişilebilirlik Lighthouse 100; MUHASEBE deneyimi kritik şekilde kırık; Cypress'te 1 test kusuru. |
| Operasyon/veri hijyeni | Test sonrası izole veriler tamamen temizlendi; demo şirket verisi ve ayarları yedekle birebir aynı; sürüm `1.38.1` sağlıklı çalışıyor. |

**Özet:** Sistem performans, temel ERP akışları ve veri tutarlılığı açısından güçlü; ancak rol/kiracı yetkilendirmesi üretim öncesi P0 düzeltmeleri gerektiriyor. Bu rapordaki hiçbir bulgu için uygulama kodu değiştirilmemiştir; tüm test verileri temizlenmiş ve test sunucuları kapatılmıştır.


---

## 13. Uygulanan Düzeltmeler (1.38.2)

| Bulgu | Durum | Yapılan |
|---|---|---|
| QA-01 | Düzeltildi | `SirketService.erisimKontrol` platform yöneticisi beyaz listesi + üyelik kontrolü; şirket listesi kiracıya filtreli; çapraz kiracı şirket/ayar erişimi 404. |
| QA-02 | Düzeltildi | `YetkiController` okuma ve `KullaniciController` self-servis uçları tüm oturumlara açıldı; Fatura/Stok/Sipariş/İrsaliye/Depo/Kategori/Rapor/Proje/Personel/Satınalma/e-Fatura controller'ları MUHASEBE'ye granül yetkilerle açıldı; frontend 403'te oturumu kapatmıyor. |
| QA-03 | Düzeltildi | `USER` rolünden `FINANS_WRITE` kaldırıldı (V199 migration + `YetkiService` şablonu); satış kullanıcısı kasa açamıyor/hareket giremiyor. |
| QA-04 / QA-10 | Düzeltildi | Pasif cariyle fatura engellendi; cari oluşturmada `aktif:false` korunuyor. |
| QA-05 | Düzeltildi | Satış/değişim iadesinde nakit iade faturada ödenen tutarla sınırlandı; ödenmemiş kısım yalnızca cari alacak olarak yazılıyor. |
| QA-06 | Düzeltildi | Taslak dahil tüm faturalarda stok varlık doğrulaması; V199 eski yetim `stok_id` kayıtlarını temizleyip `fk_fatura_kalem_stok` FK'sini ekliyor. |
| QA-07 | Düzeltildi | Kasa/banka açılış bakiyesi hareket olarak yazılıyor; `scripts/reconcile-kasa-banka-opening.sql` mevcut farklar için idempotent mutabakat hareketi üretiyor (yerel demo veriye uygulandı). |
| QA-08 | Düzeltildi | Aynı şirket+banka+çek no için servis kontrolü ve V199 benzersiz indeksi. |
| QA-09 | Düzeltildi | Sipariş PUT'unda boş `siparisNo` mevcut numarayı koruyor. |
| QA-11 | Kısmi | Platform yöneticisi gerektiren işlemler 403 döner; giriş/doğrulama hatalarında 400 kullanımı geriye uyumluluk için korundu. |
| QA-12 | Düzeltildi | Actuator metrikleri yalnızca platform yöneticisi veya `ROLE_PROMETHEUS` scrape token'ına açık. |
| QA-13 | Düzeltildi | Cypress `fatura-form.cy.js` null-deref test kusuru düzeltildi; `e2e-workflow-test.mjs` çok şirketli girişe uyarlandı; regresyon testleri eklendi. |
| QA-14 / QA-15 / QA-16 | Kabul / Ertelendi | Rate-limit IP kovası bilinçli güvenlik davranışı olarak korundu; login yanıtındaki `token` alanı istemci uyumluluğu için bırakıldı; kanonik fiyat/bakiye konvansiyonu dokümante edildi. |

**1.38.2 doğrulaması:** backend `mvn clean verify` (2653 test), frontend Vitest (3640 test) + lint/i18n/design/docs/build, Cypress hedefli spec, Docker yeniden derleme, Flyway V199 ve canlı API/browser duman testi ayrıca çalıştırıldı.
