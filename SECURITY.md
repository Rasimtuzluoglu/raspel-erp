# Güvenlik Politikası (SECURITY)

## Güvenlik Açığı Bildirimi

Güvenlik açığı bulduysanız lütfen **public issue açmayın**. Şu adresten iletin:

- E-posta: `security@raspel-erp.com` (varsa)
- Ya da GitHub Security Advisory: https://github.com/Rasimtuzluoglu/raspel-erp/security/advisories

Yanıt süresi: 72 saat içinde ilk geri bildirim hedeflenir.

## Sorumlu Açıklama

- Açığı özel olarak bildirin, yayınlamayın
- Düzeltme yayınlanana kadar bekleyin
- Açığı kötüye kullanmayın

## Üretim Ortamı Kontrol Listesi

### Zorunlu Ortam Değişkenleri (prod)

Aşağıdakiler **zorunludur**; tanımlanmazsa uygulama fail-fast yapar:

```bash
JWT_SECRET=            # en az 256-bit (32 byte) base64 değer
POSTGRES_PASSWORD=
REDIS_PASSWORD=
RABBITMQ_PASSWORD=
GRAFANA_PASSWORD=
```

### Güvenlik Ayarları (prod otomatik)

- JWT cookie: `Secure` + `HttpOnly` + `SameSite=Strict`; JWT yanıt gövdesinde **dönmez**
- CSRF: çerez tabanlı oturumda `XSRF-TOKEN` çerezi + `X-XSRF-TOKEN` başlığı (çift gönderim); `Authorization: Bearer` (PAT) istemcileri muaf
- HSTS aktif; prod'da HTTP istekleri `Host` başlığından bağımsız olarak HTTPS'e yönlendirilir (yerel HTTP router'ları yalnız `APP_DOMAIN=localhost` iken tanımlıdır)
- CORS tek kaynak: Spring Security (`APP_CORS_ALLOWED_ORIGINS`); Traefik'te ikinci bir CORS katmanı yoktur
- Actuator: yalnızca `/actuator/health` (özet) public; `/actuator/prometheus` scrape token'ı veya platform yöneticisi; diğer uçlar platform yöneticisi ve dış trafiğe kapalı
- Swagger/OpenAPI prod'da kapalıdır; hata yanıtlarında stacktrace/mesaj ayrıntısı dönmez
- `/api/sirketler/aktif` public değil
- Şifre politikası: min 8, max 72, büyük/küçük harf + rakam + özel karakter
- Giriş rate limit: 5 deneme / 60 sn (IP **ve** kullanıcı adı bazında; şifre sıfırlama uçları dahil)
- Zayıf/varsayılan parolalar (`postgres`, `raspel`, `raspelRedis2026`, `admin`, `123456` vb.) prod'da reddedilir (fail-fast)
- CORS joker (`*`) origin prod'da reddedilir
- CSV export: formula injection koruması (`=`, `+`, `-`, `@` önekleri)
- Container'lar non-root kullanıcıyla çalışır
- Ağ izolasyonu: frontend-net / backend-net / db-net

### Yedekleme / Kurtarma (K10)

- Günlük otomatik `pg_dump` yedeği alınır (uygulama içi `BackupService`, 03:00) ve şifrelenmiş bulut kopyası S3 uyumlu nesne deposuna (SeaweedFS) yüklenir.
- SeaweedFS aynı sunucuda çalıştığı için **offsite kopya** için S3 bucket'ı harici S3 uyumlu depoya replike edilmeli veya `scripts/backup.ps1` çıktısı harici ortama kopyalanmalıdır.
- PITR (point-in-time recovery) gereksinimi için PostgreSQL WAL arşivleme (`archive_mode=on`) ayrıca yapılandırılmalıdır; mevcut kurulum günlük snapshot seviyesindedir.
- Kurtarma tatbikatı: `scripts/disaster-recovery-test.ps1` (üç ayda bir çalıştırılması önerilir).

### Anahtar Döndürme ve Sır Hijyeni

- `JWT_SECRET` değerini düzenli döndürün (öneri: 90 günde bir)
- Döndürme sırasında tüm oturumlar geçersiz olur (kullanıcılar yeniden giriş yapar)
- **2026-12-27:** Eski JWT anahtarı `.gitleaks.toml` içinde açıkta kaldığı için yeniden üretildi; tüm oturumlar geçersiz oldu. `.gitleaks.toml` içinde secret literal'i tutulmaz ve dosya yol muafiyeti kaldırıldı.
- `.env` asla commit edilmez; yeni kurulumda `.env.example` kopyalanıp tüm sırlar güçlü rastgele değerlerle doldurulur (`openssl rand -base64 48`).
- Gitleaks/Trivy CI kapıları zorunludur; `.trivyignore` muafiyetleri yalnız gerekçeli ve süreli olmalıdır.
- Anahtar sızması şüphesinde yalnız JWT değil; DB/Redis/RabbitMQ/S3/VAPID/AI/vault anahtarları da rotate edilmelidir.

## Kapsam Dışı

- Demo/dev veritabanındaki varsayılan hesaplar (`admin/admin123` gibi) üretime taşınmamalıdır; üretim ilk kurulumu güçlü parolayla yapılmalı, mevcut ortamlarda varsayılan parolalar değiştirilmelidir.
