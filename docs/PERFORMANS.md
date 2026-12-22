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

| Değer türü | Başlangıç |
|---|---:|
| ham hex | 698 |
| ham rgb/rgba | 361 |
| ham font-size px/rem | 1088 |
| ham border-radius px | 481 |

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

## Deney Defteri

| # | Hipotez / Değişiklik | Önce | Sonra | Karar | Not |
|---|---|---|---|---|---|
| 1 | `routeOnYukle` yalnız oturum sonrası + en fazla 2 rota + bağlantı/saveData saygılı; `Giris.vue` Dashboard prefetch'i kaldırıldı | `/giris` 82 script / 331 KB JS / 117 kaynak / 564 KB | `/giris` **22 kaynak, 10 JS asset, 422 KB transfer**; eksik anahtar/konsol hatası yok | uygulandı | Görev 1.1 |
| 2 | i18n route namespace parçalama; mount yalnız core paketi bekliyor | locale 95,3 KB gzip, mount bloklu | locale core **18,6 KB gzip**; ilk JS+locale 312,1 → **197,6 KB gzip** | uygulandı | Görev 1.2 |
| 3 | Authenticated kabuk `App.vue`'dan ayrıldı (`AppKabuk.vue` lazy) | entry 133,9 KB gzip | entry **96,4 KB gzip**; toplam ilk yük JS 216,8 → **179,0 KB** | uygulandı | Görev 1.3 |
| 4 | CSS/ikon/logo hafifletme + giriş ekranı intro tekrarı kaldırma | CSS 22 KB gzip; logo-icon 37,3 KB | CSS **17,9 KB gzip**; logo-icon **12,2 KB**; intro aynı oturumda tekrar göstermiyor | uygulandı | Görev 1.4 |
| 5 | Dashboard snapshot/iskelet + ağır bölge erteleme | soğuk dashboard skeleton | oturum snapshot'ı eklendi (tenant/kullanıcı/dönem anahtarlı) | uygulandı | Görev 1.5 |
| 6 | Dashboard çift istek/çift hesap temizliği | 21 XHR; kokpit 198 ms | doldurulacak | bekliyor | Görev 2.2 |
| 7 | Kabuk rozet istekleri paralelleştirildi; mükerrer `/subeler/aktif` kaldırıldı | ~15 kabuk XHR; 2× subeler/aktif | canlıda tek `/subeler/aktif`; dashboard toplam API 24 (giriş dahil) | uygulandı (kısmi) | Görev 2.3 |
| 8 | Hızlı Satış: banka/POS lazy init + mükerrer fiyat isteği sıraya alındı | 27 XHR; 2× aynı `stoklar/fiyatlar?ids=` | canlı Docker/Playwright ölçümü bekliyor | uygulandı | Görev 2.4 |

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

- [ ] `docker compose --profile loadtest run --rm k6 run smoke.js` sonucu (RPS, p95, hata oranı)
- [ ] `smoke.js` + kısa `load.js` karşılaştırması
- [ ] `/actuator/prometheus` kritik uç p95/p99 değerleri
- [ ] En pahalı 10 sorgu (`pg_stat_statements` / `EXPLAIN (ANALYZE, BUFFERS)`)
- [ ] N+1 şüpheli servis metotları listesi (`DashboardService`, `FaturaService`, `StokService`, `CariHesapService`)

> Bu bölüm Faz 0/2 sırasında ölçüm çıktılarıyla doldurulacaktır.
