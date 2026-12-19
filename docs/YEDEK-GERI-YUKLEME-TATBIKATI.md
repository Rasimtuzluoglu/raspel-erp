# Yedekleme / Geri Yükleme Tatbikatı ve Operasyon Gözden Geçirmesi (v1.46.0)

**Tarih:** 2026-12-19
**Kapsam:** Yedekleme/geri yükleme tatbikatı, Prometheus/Grafana uyarı gözden geçirmesi, güvenlik başlıkları/CSP sıkılaştırması.

## 1. Yedekleme / Geri Yükleme Tatbikatı

### 1.1 Gerçek PostgreSQL felaket kurtarma tatbikatı
`scripts/disaster-recovery-test.ps1` çalıştırıldı (geçici PostgreSQL 16 konteyneri, gerçek `pg_dump` + `gzip`, felaket simülasyonu ve `psql` ile geri yükleme):

- Örnek veri: 3 fatura kaydı (`fatura.fatura`).
- Yedek: `pg_dump + gzip` ile alındı (~0.9 KB test verisi).
- Felaket simülasyonu: `fatura` ve `sistem` şemaları silindi (0 tablo).
- Geri yükleme: yedekten `psql` ile geri yüklendi.
- Doğrulama: **3/3 kayıt geri geldi**, ilk kayıt `FTR-2026-000001|1250.50` eşleşti.
- Sonuç: **TEST BAŞARILI**.

### 1.2 Uygulama içi güvenli tatbikat (dry-run)
`POST /api/backups/tatbikat` (isteğe bağlı `filename`; boşsa en son yedek) eklendi:

- Yedeği açar, gzip bütünlüğünü ve SQL dökümü içeriğini (`CREATE/SET/COPY`, satır boyutu) doğrular.
- **Canlı veritabanına dokunmaz**; gerçek geri yükleme yalnızca `/api/backups/restore/{filename}` ile (şifre doğrulamalı) yapılır.
- Sonuç `BASARILI` / `BASARISIZ`, dosya adı, açık boyut, satır/tablo ifadesi sayısı ve süre döner.
- `raspel_yedek_islem_total{tur="TATBIKAT", sonuc=...}` sayacı ve `raspel_yedek_tatbikat_son` gauge'ı yayınlanır.
- `Yedekler` ekranında **Geri Yükleme Tatbikatı** düğmesi eklendi.

**Önerilen periyot:** Aylık gerçek tatbikat (`scripts/disaster-recovery-test.ps1`) + haftalık dry-run tatbikatı; sonuçları bu belgeye tarih/ortam ile ekleyin.

## 2. Prometheus / Grafana Uyarı Gözden Geçirmesi

- `config/prometheus/alert.rules.yml`: **37 kural** `promtool check rules` ile doğrulandı (`SUCCESS`).
- Eklenen uyarılar:
  - `BackupRestoreDrillFailed` — son 1 saatte başarısız tatbikat (warning).
  - `BackupRestoreDrillStale` — 14 gündür başarılı tatbikat yok (warning).
  - `AiQueryFailureSpike` — son 1 saatte 5+ başarısız AI çağrısı (warning).
  - `AiBudgetUsageHigh` — aylık AI maliyet bütçesi kullanım oranı > 0.80 (warning).
  - `AiBudgetUsageCritical` — aylık AI maliyet bütçesi kullanım oranı >= 0.95 (critical).
- `config/grafana/dashboards/raspel-system.json`: son tatbikat zamanı, son 24 saat AI sorgu sayısı, son 30 gün tahmini AI maliyeti ve aylık bütçe kullanım oranı panelleri eklendi.
- Prometheus scrape hedefleri (Traefik, backend tokenlı actuator, RabbitMQ, node-exporter, postgres-exporter) gözden geçirildi; yeni metrikler backend scrape'i üzerinden otomatik okunur.

## 3. Güvenlik Başlıkları / CSP Gözden Geçirmesi

### Backend (Spring Security — API yanıtları)
`SecurityConfig` tüm yanıtlara ekler:
- `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`
- `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'`
- `Referrer-Policy: strict-origin-when-cross-origin`
- `Permissions-Policy: camera=(self), microphone=(self), geolocation=(self)`
- `Cross-Origin-Opener-Policy: same-origin`, `Cross-Origin-Resource-Policy: same-origin`
- `X-Permitted-Cross-Domain-Policies: none`, HSTS (HTTPS'te)

`SecurityConfigTest.guvenlikBasliklariApiYanitlarindaUygulanir` bu başlıkları doğrular.

### Frontend (nginx — SPA yanıtları)
`frontend/security-headers.conf` sıkılaştırıldı:
- Harici Google Fonts kaynakları CSP'den çıkarıldı (fontlar self-hosted).
- `script-src 'self' 'unsafe-eval'`: `vue-i18n` çalışma zamanı mesaj derleyicisi için gerekli; yorumda belgelendi.
- `style-src 'self' 'unsafe-inline'` (Vue/PrimeVue inline stil bağları), `img-src 'self' data: blob: https:`, `media-src 'self' blob:`, `font-src 'self' data:`, `connect-src 'self' ws: wss:`, `worker-src 'self' blob:`, `manifest-src 'self'`, `object-src 'none'`, `base-uri 'self'`, `frame-ancestors 'none'`, `form-action 'self'`.
- `X-XSS-Protection: 0` (modern tarayıcılar için önerilen; eski auditor devre dışı), `Cross-Origin-Opener-Policy: same-origin`, `Cross-Origin-Resource-Policy: same-origin`, `X-Permitted-Cross-Domain-Policies: none` eklendi.
- Traefik `security-headers` ara katmanı ile çakışma kontrol edildi.

**Not:** `unsafe-eval` kaldırılması için `vue-i18n` runtime derleyicisinin build-time bundle'a alınması gerekir; bu ayrı bir teknik borç maddesidir.
