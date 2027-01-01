# Performans ve Deney Defteri — RasPel ERP

Bu belge performans bütçelerini, ölçüm yöntemlerini ve her optimizasyon denemesinin
önce/sonra sonucunu kayıt altına alır. Amaç: ölçümsüz optimizasyon yapmamak,
nötr/olumsuz değişiklikleri geri almak ve sürümler arası regresyonu yakalamak.

## Ölçüm Yöntemi

- **Frontend synthetic:** Playwright (Chromium) ile `/giris`, `/`, `/hizli-satis`,
  `/faturalar`, `/cari-hesaplar`, `/stoklar`, `/hesap-ayarlari` sayfalarında
  `PerformanceObserver` (LCP, CLS, longtask) + `performance.getEntriesByType('resource')`
  ve `navigation` kayıtları.
- **Bundle:** `npm run build` + `npm run bundle:check` (`frontend/scripts/check-bundle.mjs`).
- **Backend:** `GET /actuator/prometheus` (`http.server.requests`), `docs/YUK-TESTI.md`
  içindeki k6 senaryoları (`smoke.js`, `load.js`), PostgreSQL `EXPLAIN (ANALYZE, BUFFERS)`.
- **Erişilebilirlik/performans denetimi:** Chrome DevTools Lighthouse (`/giris` ve dashboard),
  Cypress `a11y-smoke` / visual spec'leri.
- Ölçümler aynı koşullarda (aynı viewport, aynı Docker imajı, aynı veri seti) alınır;
  yavaş ağ/CPU hedefi için Playwright CDP throttling kullanılır.

## Başlangıç Durumu (v2.1.0, 22.12.2026)

### Frontend — yerel Docker, masaüstü 1440×900

| Akış | Bulgu |
|---|---|
| `/giris` ilk yük | TTFB 10 ms, DCL 194 ms, LCP 820 ms, CLS 0; 117 kaynak, 564,3 KB transfer, 2.568 KB encoded; 82 script / 331 KB JS transfer; longtask 78 ms + 127 ms |
| `/` (oturum sonrası sıcak reload) | LCP 596 ms, CLS 0,002; 133 kaynak; 19 XHR; DOM ~1.928 düğüm |
| `/` dashboard veri uçları | `/dashboard/kokpit` soğuk 198 ms / sıcak 32 ms; `/dashboard/grafikler` 114 ms / 31 ms; `/dashboard/akis` 83 ms / 61 ms; `/dashboard/gorevler` 83 ms / 22 ms |
| `/hizli-satis` | 27 XHR; aynı `stoklar/fiyatlar?ids=...` iki kez; `/api/faturalar?size=200...`, `kasalar?size=500`, `bankalar?size=500` açılışta |

### Bundle boyutları (gzip, ölçülen)

| Varlık | Gzip |
|---|---:|
| `index-*.js` (entry) | 133,9 KB |
| `vue-vendor-*.js` | 82,4 KB |
| `tr-*.js` (locale) | 95,3 KB |
| `en-*.js` (locale) | 94,2 KB |
| `HizliSatis-*.js` | 52,3 KB |
| `Dashboard-*.js` | 40,7 KB |
| `CariHesaplar-*.js` | 33,1 KB |
| `chart-vendor-*.js` | 63,5 KB |
| `index-*.css` | 18,9 KB |
| `primevue-icons-*.css` | 13,4 KB |
| **İlk yük JS toplamı** | **216,8 KB** (bütçe 220 KB) |
| **İlk yük CSS toplamı** | **22,0 KB** (bütçe 30 KB) |

### Tasarım borcu (design:check)

| Değer türü | Başlangıç (v2.1.0) | v2.4.0 |
|---|---:|---:|
| ham hex | 698 | **134** |
| ham rgb/rgba | 361 | **30** |
| ham font-size px/rem | 1088 | **12** |
| ham border-radius px | 481 | **3** |

Toplam tasarım borcu 2526 → **179** (%92,9 azalma); hedef %80 azaltma aşıldı. Kalan ham değerler ağırlıklı olarak script içi grafik/tema paletleri, canvas ve fiş/yazdırma HTML'idir.

### Kök nedenler

1. `frontend/src/router/index.js` → `routeOnYukle()` `window.load` sonrası oturum
   durumuna bakmadan 7 route chunk'ı + `chart-vendor` indiriyor; `/giris`'te bile.
2. `frontend/src/main.js` `dilleriYukle()` (tek parça 298 KB ham / 95,3 KB gzip
   `tr.json`) tamamlanmadan `app.mount()` etmiyor.
3. `frontend/src/App.vue` içinde `AppSidebar`, `QuickSearch`, `GuncellemeNotlari`,
   `PwaKurulum`, `KisayolRehberi`, `GeriAlToast` statik import; entry chunk büyük.
4. Dashboard'da `/dashboard/kokpit` yanıtı için backend `grafiklerGetir` ve
   `gorevlerGetir` çağırıyor; frontend ayrıca `/dashboard/grafikler` ve
   `/dashboard/gorevler` isteklerini tekrar atıyor. Kabuk açılışında ~15 küçük istek var.
5. Tasarım tarafında 698 ham hex, tekrarlayan ilk ziyaret bilgi şeritleri, çok renkli
   yuvarlak satır aksiyonları, kırpılan tablo kolonları ve placeholder görseller
   “tamamlanmamış ürün” algısı oluşturuyor.

## Sürüm Bütçeleri

| Metrik | v2.1.0 | v2.2.0 hedefi | v2.4.0 nihai hedef |
|---|---:|---:|---:|
| İlk yük JS (gzip) | 216,8 KB | ≤ 160 KB | ≤ 140 KB |
| İlk yük locale (gzip) | 95,3 KB | ≤ 30 KB | ≤ 20 KB |
| Entry chunk (gzip) | 133,9 KB | ≤ 85 KB | ≤ 75 KB |
| Giriş istek sayısı | 117 | ≤ 45 | ≤ 35 |
| Giriş transfer | 564 KB | ≤ 300 KB | ≤ 250 KB |
| Giriş LCP (throttled) | Faz 0'da ölçülecek | ≤ 2,5 sn | ≤ 2,0 sn |
| INP | ölçülecek | ≤ 200 ms | ≤ 150 ms |
| CLS | ~0 | ≤ 0,1 | ≤ 0,05 |
| Dashboard ilk XHR | 21 | ≤ 17 | ≤ 12 |
| Hızlı Satış ilk XHR | 27 | ≤ 22 | ≤ 16 |
| `/dashboard/kokpit` soğuk p95 | 198 ms | ≤ 170 ms | ≤ 130 ms |
| API genel p95 | ölçülecek | — | ≤ 200 ms |
| Tasarım borcu | 698/361/1088/481 | yeni borç 0 | %80 azaltılmış |

**v2.4.0 ölçülen sonuç:** İlk yük JS **138,6 KB gzip** (entry 55,8 KB + vue-vendor 82,8 KB) ≤ 140 KB hedefi; CSS **17,7 KB gzip**; entry ≤ 75 KB; ilk locale 18,6 KB; `/giris` 22 kaynak; dashboard 16 API; Hızlı Satış 22 API; tasarım borcu **134/30/12/3**; `/giris` Lighthouse Accessibility **100**, Best Practices **100**, Agentic Browsing **100**, SEO 66 (`noindex` beklenen); k6 smoke **38/38 check, %0 hata, p95 79,09 ms**.

## Deney Defteri

| # | Hipotez / Değişiklik | Önce | Sonra | Karar | Not |
|---|---|---|---|---|---|
| 1 | `routeOnYukle` yalnız oturum sonrası + en fazla 2 rota + bağlantı/saveData saygılı; `Giris.vue` Dashboard prefetch'i kaldırıldı | `/giris` 82 script / 331 KB JS / 117 kaynak / 564 KB | `/giris` **22 kaynak, 10 JS asset, 422 KB transfer**; eksik anahtar/konsol hatası yok | uygulandı | Görev 1.1 |
| 2 | i18n route namespace parçalama; mount yalnız core paketi bekliyor | locale 95,3 KB gzip, mount bloklu | locale core **18,6 KB gzip**; ilk JS+locale 312,1 → **197,6 KB gzip** | uygulandı | Görev 1.2 |
| 3 | Authenticated kabuk `App.vue`'dan ayrıldı (`AppKabuk.vue` lazy) | entry 133,9 KB gzip | entry **96,4 KB gzip**; toplam ilk yük JS 216,8 → **179,0 KB** | uygulandı | Görev 1.3 |
| 4 | CSS/ikon/logo hafifletme + giriş ekranı intro tekrarı kaldırma | CSS 22 KB gzip; logo-icon 37,3 KB | CSS **18,0 KB gzip**; logo-icon **12,2 KB**; intro aynı oturumda tekrar göstermiyor | uygulandı | Görev 1.4 |
| 5 | Dashboard snapshot/iskelet + ağır bölge erteleme | soğuk dashboard skeleton | oturum snapshot'ı eklendi (tenant/kullanıcı/dönem anahtarlı; `gorevler` de snapshot ile gelir) | uygulandı | Görev 1.5 |
| 6 | Dashboard çift istek/çift hesap temizliği: `/kokpit` yanıtına `gorevler` eklendi, frontend ikinci `/gorevler` isteğini atlıyor | 21 XHR; kokpit 198 ms; ayrı `/gorevler` 83 ms | canlı Docker 2.4.0: dashboard reload **16 API**, `/dashboard/gorevler` **0**; kokpit yanıtı görevleri taşıyor | uygulandı | Görev 2.2 |
| 7 | Kabuk rozet istekleri paralelleştirildi; mükerrer `/subeler/aktif` kaldırıldı | ~15 kabuk XHR; 2× subeler/aktif | canlıda **tek `/subeler/aktif`**; dashboard toplam API 16 | uygulandı (kısmi) | Görev 2.3 |
| 8 | Hızlı Satış: banka/POS lazy init + toplu fiyat isteği sıraya alındı, boş sonuçlar da önbelleklendi | 27 XHR; 2× aynı `stoklar/fiyatlar?ids=`; bankalar/POS açılışta | canlı Docker 2.4.0: **22 API**, **tek** `stoklar/fiyatlar?ids=...`; bankalar/POS yalnız ödeme açılınca | uygulandı | Görev 2.4 |
| 9 | Görsel olgunluk: bilgi şeritleri popover, Stoklar/Faturalar/Cari/Ayarlar/Dashboard/POS cilası, motion | design borcu 698/361/1088/481; 1440 Stoklar kırpma | **690/356/1025/455**; 1440/390 taşma 0; POS axe nested-interactive giderildi | uygulandı | Faz 3 |
| 10 | Token codemod + bundle parçalama (vendor service worker/telemetry, `sistem.js` → `kimlik.js`, lazy global bileşenler, Toast/ConfirmDialog AppKabuk, axios-retry/NProgress yerel) | JS 179,1 KB; design borcu 690/356/1025/455 | JS **138,6 KB gzip** (entry 55,8 + vue-vendor 82,8); CSS **17,7 KB**; design borcu **134/30/12/3**; 409 dosya / **4285 test**; Cypress visual kritik ekranlar 20/20; k6 smoke 38/38 check p95 79,09 ms | uygulandı | v2.4.0 takip |

## Doğrulama Komutları

```bash
# Frontend kalite kapıları
cd frontend
npm run lint
npm run i18n:strict
npm run design:check
npm run docs:check
npm run test
npm run build
npm run bundle:check

# Backend
cd backend
mvn -B clean verify

# Docker
docker compose build backend frontend
docker compose up -d backend frontend
curl http://localhost/api/durum
```

## Backend Baseline (Faz 0 / Görev 0.2)

- **Canlı Docker API süreleri (Playwright `performance` resource timings):** giriş 88 ms; dashboard soğuk `/dashboard/kokpit` 198 ms, sıcak 32 ms; `/dashboard/grafikler` 114/31 ms; `/dashboard/akis?limit=20` 83/61 ms; `/dashboard/gorevler` 83/22 ms; `/dashboard/tercihler` 29 ms; `/doviz/kurlar` 31 ms; `/cari-hesaplar/filtreli` 32 ms; `/stoklar/filtreli?size=60` 39 ms; `/faturalar?size=200...` 67 ms.
- **k6 smoke doğrulaması (v2.4.0):** `scripts/generate-test-data.ps1` ile izole `YUK TESTI` şirketi/`admin_test` verisi üretilip `docker compose --profile loadtest run --rm k6 run smoke.js` koşuldu: **38/38 check (%100)**, hata **%0 (0/40)**, ortalama **35,54 ms**, p95 **79,09 ms**; ardından `scripts/delete-load-test-company.sql` ile test verisi temizlendi. Test verisi üretilmeden aynı komut 400 (kullanıcı adı/şifre hatalı) döner. Referans yük sonuçları `docs/YUK-TESTI.md` içinde (smoke p95 74,9 ms, load p95 20,7 ms, hata %0).
- **Faz 2 başlangıcı:** `KokpitService.kokpitGetir` içinde zaten hesaplanan `gorevler` listesi `KokpitDTO.gorevler` alanına eklendi (backend hazır); frontend entegrasyonu Faz 2 kapanışında yapılacak.
- **Cache/pool:** Hikari `maximum-pool-size=15`, Redis global TTL 300 sn (prod 600 sn), Hibernate batch 50, `open-in-view=false`; `CacheYardimci` commit sonrası anahtar bazlı temizleme kullanıyor.

> Bu bölüm Faz 2 kapanışında frontend entegrasyonu ve doğrulama çıktılarıyla güncellenecektir.

## 2027-01-01 Bağımlılık ve Performans Turu

### Docker bağımlılık ve imaj düzeni

- **Varsayılan servis sayısı 12 → 7:** Prometheus, Grafana, Alertmanager, node-exporter, postgres-exporter `monitoring` profiline alındı (`docker compose --profile monitoring up -d`). `adminer` (`debug`) ve `k6` (`loadtest`) profilli kaldı.
- **Backend Dockerfile:** `chown -R /app` sonrası JAR kopyalama kaldırıldı; `COPY --chown` ile mükerrer ~144 MB katman önlendi. `curl` yerine busybox `wget` healthcheck'i; Maven/npm bağımlılıkları için BuildKit cache mount eklendi. Backend yeniden derleme süresi cache ile **~28 sn**.
- **Sürüm pinleri:** `postgres:16.12-alpine`, `redis:7.4.4-alpine`, `rabbitmq:4.1.4-management-alpine`, `node:24.12.0-alpine`, `nginx:1.28.1-alpine`, `traefik:v3.6`, `grafana/grafana:12.0.6`, `prom/prometheus:v3.5.0`, `prom/alertmanager:v0.28.1`, `prom/node-exporter:v1.9.1`, `prometheuscommunity/postgres-exporter:v0.17.1`; Maven/Temurin 21 güncel imajları. RabbitMQ 4.1.4 mevcut 3.13 veri hacmiyle feature flag'ler etkin olarak sorunsuz başladı.
- Grafana ve Alertmanager'a healthcheck eklendi; Traefik ping endpoint'i olmadığından healthcheck eklenmedi.

### Backend ölçümleri (100.000 fatura / 300.000 kalem test verisi)

| Ölçüm | Önce | Sonra |
|---|---:|---:|
| `/api/yonetici-kokpit?yil=2026&ay=8` soğuk | 849 ms | **169 ms** (~%80 azalma) |
| `/api/dashboard/kokpit` tam cache soğuk | ~1.617 ms | **~896 ms** (~%45 azalma) |
| `/api/dashboard/kokpit` sıcak | ~60 ms | ~54 ms |

- `YoneticiKokpitService`: dönem faturalarının tamamını ve `getKalemler()` ile kalemleri yükleyen akış; `COUNT`, en çok ciro yapan müşteri, en çok satan ürün ve günlük ciro SQL agregasyonlarına taşındı (yeni projeksiyonlar + H2 testi).
- `DashboardService.kokpitGrafikOzeti`: kokpit yanıtı için yalnız gerekli grafik alt kümesi hesaplanıyor; kategori kârlılığı, en çok satanlar, hedef, bütçe gibi tam grafik sorguları kokpit açılışından çıkarıldı.
- `RaporService.nakitAkisiProjeksiyonu`: tüm fatura başlıklarını yüklemek yerine açık faturaları DB'de süzüyor (`nakitAkisAdaylari`) ve sonuç `dashboard` cache'inde tutuluyor; yaşlandırma kovaları için hafif `yaslandirmaKovalari` eklendi ve kokpit yalnız kovaları kullanıyor.
- `TenantCacheManager` / `CacheYardimci`: tenant bağlamı olmayan scheduler çağrıları artık `dashboard:t*` gibi tüm tenant kopyalarını temizliyor (stale dashboard TTL sorunu giderildi).
- k6 test istemcisi güncel CSRF + httpOnly JWT cookie akışına uygun hale getirildi; smoke testi **%100 check, %0 hata**.

### Frontend ilk yükleme (Dashboard grafik bölgesi)

| Chunk | Önce | Sonra |
|---|---:|---:|
| `Dashboard-*.js` | 206,12 kB (gzip 56,85) | **174,16 kB (gzip 50,12)** |
| `KokpitGrafikler-*.js` | Dashboard içinde | 33,67 kB (gzip 8,51) — talep üzerine |
| `KokpitGrafikler-*.css` | Dashboard içinde | 14,86 kB (gzip 2,74) — talep üzerine |
| İlk yük (`bundle:check`) | 158,6 KB gzip JS / 22,2 KB CSS | 158,6 KB gzip JS / 22,2 KB CSS (bütçe 220/30) |

- `KokpitGrafikler` `defineAsyncComponent` ile tembel yüklendi; görünürlük `IntersectionObserver` ile izleniyor, öncesinde token-only iskelet (4 kart + `role=status`) gösteriliyor. Bölge görünür olunca chunk, CSS ve `/api/dashboard/grafikler` isteği geliyor.
- `chart.js` içeren `chart-vendor` chunk'ı zaten Dashboard'da değildi; kazanç grafik bileşenleri + CSS'in Dashboard paketinden çıkmasından geliyor.
- Playwright ile fixture API üzerinde doğrulandı: ilk yükte grafik chunk/CSS/API isteği yok; kaydırınca render; CLS 1440px'te 628→627px, 390px'te 1196→1200px; yatay taşma yok.
- Canlı Docker doğrulaması (gerçek backend, 1440×900): ilk yükte `KokpitGrafikler` chunk/CSS ve `/api/dashboard/grafikler` istenmedi; Analiz bölgesine kaydırınca üçü de geldi ve 4 kart render edildi; yatay taşma yok, konsol hatası yok. Chrome performans izi: **LCP 896 ms, CLS 0,00**; Lighthouse (snapshot): **Accessibility 100, Best Practices 100, SEO 100, Agentic Browsing 100**.
- `npm run lint`, `i18n:strict`, `design:check`, `build`, `build:analyze`, `bundle:check` temiz; tam Vitest **513 dosya / 5257 test**.
