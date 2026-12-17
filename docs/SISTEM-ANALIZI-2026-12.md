# RasPel ERP — Detaylı Sistem Analizi (Aralık 2026)

**Sürüm:** 1.38.1
**Kapsam:** PostgreSQL veritabanı, Spring Boot backend, Vue 3 frontend, son kullanıcı akışları, yük testi ve felaket senaryoları
**Yöntem:** Salt okunur kod/DB denetimleri + gerçek PostgreSQL/Redis/RabbitMQ üzerinde tatbikatlar + k6 yük testi + Cypress/Lighthouse/Vitest/Maven doğrulamaları
**Ortam:** Windows 11 + Docker Desktop; `raspel-postgres` (PostgreSQL 16.16), `raspel-redis` 7, `raspel-rabbitmq` 3, `raspel-backend` (Java 21/Spring Boot 3.5), `raspel-frontend` (Vue 3/Vite 6)

---

## 1. Yönetici Özeti

| Alan | Durum | Özet |
|---|---|---|
| Veritabanı bütünlüğü | İyi (birkaç veri hijyeni notu) | Flyway 187/187 uygulanmış, checksum/eksik migration yok; cari bakiye 8/8 mutabık; fatura toplamları 30/30 tutarlı; mükerrer fatura no / negatif stok yok. Stok açılış hareketi ve bazı legacy demo satırları veri hijyeni notu olarak duruyor. |
| Backend güvenliği | İyi | 86 controller / 778 endpoint; public uçlar sınırlı; JWT cookie HttpOnly+SameSite=Strict; tenant kontrolleri yaygın; dosya yükleme magic-byte/allowlist; SQL injection bulgusu yok. Bazı uçlarda granül yetki ve fail-closed olmayan null guard'lar P2 olarak not edildi. |
| Operasyon / felaket kurtarma | **Kritik bulgu düzeltildi** | WAL arşivleme 8 Aralık'tan beri yarım kalan hedef dosya nedeniyle takılmıştı (`failed_count=736`, 16,7 GB `pg_wal`). Atomik/idempotent arşiv komutu + alarmlar eklendi, takılan dosyalar temizlendi; 1099 WAL arşivlendi, `pg_wal` 112 MB'a indi. |
| Yük testi | Sağlıklı | k6 smoke 0 hata / p95 75 ms; correctness %100 (oversell yok, idempotency tek kayıt); detaylı load sonuçları aşağıda. |
| Frontend kalite | İyi | 3640 Vitest testi yeşil; Lighthouse ana sayfalarda A11y/BP/SEO 100; denetimdeki P1/P2/P3 bulguları düzeltildi. |
| Son kullanıcı akışları | İyi | Giriş/oturum, navigasyon, Ayarlar hub, POS, fatura formu, cari/stok, raporlar, yönetici kokpiti canlı doğrulandı; `dashboard.cy.js` dahil Cypress spec'leri yeşil. |

**Bu turda düzeltilen başlıca bulgular:**

1. **WAL arşivleme (P0):** `test ! -f` tabanlı arşiv komutu, yarım kalmış hedef dosya nedeniyle tüm arşivi kilitliyordu. Yeni komut `cmp` + `.partial` + atomik `mv` kullanıyor. Prometheus alarmları (`PostgresWalArchiveFailed`, `PostgresWalArchiveStale`, `PostgresWalSizeHigh`) eklendi.
2. **Kâr/marj çelişkisi (P1):** Yönetici Kokpiti eski formülle ALIS faturalarını gider sayıp 7.757,50 TL kâr gösterirken Dashboard 1.920,00 TL (COGS) gösteriyordu. Yönetici Kokpiti `DashboardService` ile aynı kalem maliyeti kaynağına bağlandı; fark kapatıldı.
3. **Dashboard görev cache hatası (P2):** `gorevlerGetir` immutable `List.toList()` döndürdüğü için Redis deserialize her istekte hata veriyordu; mutable `ArrayList` dönecek şekilde düzeltildi, log gürültüsü ve cache miss kalktı.
4. **Yedek uçları (P2):** `DELETE /api/backups/{file}` servisi çağırmıyordu; şema/doğrulama/bulut-config uçlarına platform yöneticisi kontrolü eklendi.
5. **Flyway doğrulaması:** `validate-on-migrate` tüm profillerde `true`.
6. **Frontend P1/P2:** `dashboard.cy.js` intercept'i, ThemeSwitcher scroll-jump, `duzenlemeMi` Vue uyarısı, dinamik rota başlık/breadcrumb, fatura formu 1440px sıkışması, çift yıldız, EN'de PrimeVue locale, tema aktif renk işareti, POS ödeme başlığı, mobil 44px hedefler, QuickSearch a11y ve konsol uyarıları giderildi.

---

## 2. Veritabanı Denetimi

### 2.1 Flyway ve şema

| Kontrol | Sonuç |
|---|---|
| Migration dosyası | 187 (`V1__init.sql` … `V198__izin_yillik_bayragi.sql`) |
| Uygulanan / başarısız | 187/187 başarılı; `success=false` 0 |
| Checksum / eksik / pending | Uyuşmazlık 0; eksik 0; pending/out-of-order 0 |
| Max version | V198 |
| Şema / tablo | 16 şema, 118 tablo (117 uygulama + `flyway_schema_history`) |
| İndeks / kısıt | 433 geçerli indeks (0 invalid); 141 FK, 23 UNIQUE, 11 CHECK; 14 GIN/trigram indeks |
| Eklentiler | `pg_trgm`, `pgcrypto`, `plpgsql` yüklü |

**Not (izlenecek):** Bazı tablolarda `sirket_id` var ancak FK yok; `fatura_kalem.stok_id`, `stok_hareket.depo_id/cari_hesap_id/seri_id`, `maliyet.stok_maliyet_hareket.stok_id` FK'siz. Polimorfik `kaynak_id` alanları bilinçli olarak FK'siz. Yeni migration'larda kademeli FK sıkılaştırması önerilir.

### 2.2 Veri bütünlüğü sonuçları (denetim anı)

- **Cari bakiye:** 8/8 cari birebir tutarlı (bakiye = TAHSILAT + ALACAK + ODEME − BORC; iptal hariç), fark **0,00 TL**.
- **Fatura:** 30 fatura; `genel_toplam = ara_toplam + kdv` **30/30**; `odenen_tutar > genel_toplam` 0; mükerrer fatura no 0; kritik sequence'lar max id ile uyumlu.
- **Stok:** Negatif stok 0 (CHECK `ck_stok_miktar_pozitif`). 9 stoktan 9'unda `stok.miktar` ≠ hareket neti — farklar ürünlerin **açılış stoklarından** geliyor (açılış hareketi olarak kayıtlı değil) ve `DUZELTME` satırlarının yönü belirsiz. Depo bazlı `depo_stok` 2 satırda 0 iken depo hareketleri neti stok 2'de −10, stok 6'da −17. **Öneri:** açılış stoğu için `ACILIS` hareketi + depo bakiyesi senkronu.
- **Maliyet defteri:** 43 satırda 13 yetim `stok_id` (2016/2017 — geçmiş yük testi temizliğinden kalan kayıtlar), 10 yetim IADE kaynağı, 1 yetim FATURA kaynağı, 1 negatif `kalan_miktar` (−1). FK sıkılaştırması sırasında temizlenmeli.
- **Cari'siz SATIŞ faturaları (5 adet, 1.797,50 TL):** Bunlar **Hızlı Satış perakende ("Anlık Müşteri")** satışıdır; `FaturaDTO.cariHesapId` bilinçli olarak nullable'dır (POS perakende modunda müşteri istenmez, `cariHesapAdi = Perakende Müşteri`). Denetimde "cari zorunlu değil" alarmı yanlış pozitif olarak değerlendirildi; mevcut 5 kayıt da `ODENDI`, kalan 0 ve kasa tahsilatıyla tutarlıdır.
- **Ödeme durumu örnekleri:** `id=5,7` (Eylül demo) `ODENDI` olmasına rağmen kalan 9/385 TL; `id=112255/112257` `IPTAL` ancak `odenen_tutar` 200/500. Bunlar eski demo/test verisi/iptal geçmişi izi olabilir; yeni akışlarda iptal ve kısmi tahsilat davranışı ayrıca test edilmelidir. Kod tarafında `IPTAL` geçişi taksit temizliği + ters kayıt yapıyor; iptal edilen satışta tahsil edilen tutarın iade süreci ayrı bir iş akışıdır.
- **Kokpit kâr/marj:** Aralık 2026 SATIS+KESILDI: kalem cirosu 7.807,50 TL, COGS 5.887,50 TL, masraf 0 → brüt kâr **1.920,00 TL**, marj **%24,6**. Düzeltme sonrası Dashboard ve Yönetici Kokpiti aynı değerleri veriyor. 2 maliyetsiz kalem (3.000 TL) `maliyetsizKalem` uyarısıyla raporlanıyor; bu kalemler `karAnaliziOzet`'te maliyet 0 ile yer alıyor (dokümanda/Javadoc'ta açıkça belirtilmeli).
- **Tenant:** Tek şirket (id=4); iş tablolarında `sirket_id` null/0 yok; çapraz şirket cari/fatura referansı 0. `sistem.audit_log`'da 3 satır `sirket_id NULL` (QrOturum AOP kaydı).
- **Dönem kilidi:** `sistem.donem` ve `sistem.donem_kapanis` 0 satır — kilit mekanizması fiilen devrede değil; dönem kayıtları oluşturulmalı (P2).
- **Zaman dilimi:** DB timezone UTC, JVM Europe/Istanbul, sütunlar `timestamp without time zone`; bazı `DEFAULT now()` UTC yazarken uygulama yerel saat yazıyor. `audit_log`'da `tarih > CURRENT_TIMESTAMP` 16 satır gibi yanlış sonuçlar üretilebiliyor (P2, ileride `timestamptz` veya tek bölge standardı).
- **Bakım:** Büyük tablolarda (`cari.hareket`, `fatura_kalem`, `stok_hareket`) silinmiş eski test verisinden kalan şişkinlik ve bayat istatistik var; `VACUUM (ANALYZE)`/`pg_repack` bakım penceresinde önerilir.

### 2.3 Operasyon / yedek durumu

- **WAL arşivleme:** Düzeltme öncesi `archived_count=0`, `failed_count=736`, 1069 `.ready` WAL, `pg_wal` 16,7 GB. Yarım kalan hedef WAL dosyası ve eski/bozuk arşiv segmentleri temizlenip yeni atomik komutla PostgreSQL yeniden başlatıldı; **1099 WAL arşivlendi**, `.ready` 0, `pg_wal` 112 MB, yeni hata yok (geçmiş `failed_count` istatistiksel olarak Kalır).
- **Yedek dosyaları:** `/app/backups` içinde son DAILY/WEEKLY 13 Aralık (backend 16 Aralık'ta başladığı için 14–16 Aralık 03:00 cron'ları kaçmış); mevcut dosyalar `gzip -t` OK. Backend yeniden başlatıldığında gecikmiş yedek telafisi yok — yedek yaşı alarmı (48 saat) ile izlenmeli.
- **Base backup:** `backups/wal-archive/base` altında 2 adet `pg_basebackup` (`base.tar.gz` + `backup_manifest`, gerekli WAL `base.tar.gz` içinde `pg_wal/` olarak mevcut). Yeni arşiv zinciri 0017/0008'den itibaren kesintisiz.

---

## 3. Backend Kod Denetimi

### 3.1 Envanter
- 86 controller, **778** HTTP endpoint (GET 412, POST 202, PUT 87, DELETE 73, PATCH 4).
- 130 servis dosyası, 110 repository, 112 entity, 244 DTO.
- **2653 test** (251 test dosyası; 1 skipped), JaCoCo eşikleri: instruction ≥%55, branch ≥%35, line ≥%60.

### 3.2 Güvenlik / yetki
- 75/86 controller sınıf düzeyinde `@PreAuthorize`; kalanlar method düzeyinde; public uçlar (`/api/kullanicilar/giris*`, 2FA, passkey, QR, şifre sıfırlama, `/api/durum`, kurulum, şirket logosu) `SecurityConfig.permitAll` ile birebir uyumlu.
- Actuator: `/actuator/health` public (detay yetkili), `/actuator/prometheus` ADMIN/PROMETHEUS veya scrape token, diğerleri ADMIN.
- `KurulumGuardFilter` ilk şirket sonrası kurulum yazma uçlarını kapatıyor.
- Fatura/Stok/Cari/Hareket/Kasa/Banka/İade/İrsaliye servislerinde `TenantChecker.check` yaygın; fatura okuma/güncelleme/silme/para-izi IDOR kontrolleri mevcut.
- Native SQL'ler bind parametreli; SQL injection bulgusu yok. Dosya yüklemede MIME/uzantı/magic-byte + UUID dosya adı + path traversal engeli var.
- Login rate limit Redis + yerel fallback; JWT cookie HttpOnly + SameSite=Strict; prod güvenlik fail-fast kontrolleri (`ProdGuvenlikKontrolu`) mevcut.
- `GlobalExceptionHandler` stack trace/SQL sızdırmıyor.

**Düzeltilenler:** BackupController delete/guards (yukarıda), Yönetici Kokpit kâr formülü, dashboard cache tipi.

**Ek sağlamlaştırmalar (1.38.1 turu):**
- `TeslimatService` ve `SohbetOdaService`'deki tüm tenant guard'ları fail-closed hale getirildi (`sirketId == null` artık erişimi reddeder).
- `OnayService.tekKarar` kaynak kaydın tenant'ını modül çağrısından önce doğrular (İZİN için personel → şirket üzerinden); ilgili testler güncellendi.
- `TenantCacheManager` kapsamına `kokpit`, `sahaOzet`, `faturalar`, `cariHesaplar`, `stoklar` eklendi (tenant izole fiziksel cache adları).
- `StokController.etiketler` ve `toplu-fiyat-guncelle` artık `STOK_WRITE` granül yetkisi istiyor (`IrsaliyeController.faturaya-donustur` zaten `IRSALIYE_WRITE` ile korunuyordu).
- `FileUploadController.imzaliUrl` platform yöneticisi olmayan ADMIN'ler için yalnızca kendi `/s<tenantId>` klasörüne sınırlandı.
- PostgreSQL `timezone=Europe/Istanbul` olarak sabitlendi; DB varsayılanları (`now()/CURRENT_TIMESTAMP`) JVM ile aynı yerel saati yazar (eski UTC satırları için `timestamptz` geçişi hâlâ önerilir).
- `FaturaKalemRepository.karAnaliziOzet` Javadoc'u maliyetsiz kalemlerin 0 maliyetle ciroya dahil edildiği gerçek davranışla hizalandı.

**P2 olarak not edilen (sonraki işler):**
- `IdempotencyService` Redis kesintisinde JVM-local map'e düşüyor (tek instance güvenli, çok replikada çift kayıt riski); fatura idempotency TTL'i config'e alınmalı.
- Zamanlanmış işlerin tenant'sız `CacheYardimci.temizle("dashboard")` çağrıları, fiziksel `dashboard:tN` anahtarlarını hedefleyemiyor; scheduler bağlamında tüm tenant cache'lerini temizleyen bir yardımcı eklenmeli.
- Timezone geçişi: mevcut `timestamp without time zone` sütunların `timestamptz`'e taşınması ve eski UTC satırların dönüştürülmesi; dönem kilidi verisinin oluşturulması/otomatik kapanış.
- Yedekler için startup'ta gecikmiş yedek telafisi/ek yaş alarmı; PITR tatbikatının periyodik otomatikleştirilmesi; arşiv disk retention stratejisi.
- Stok açılış hareketi + depo bakiye senkronu, maliyet defteri yetim/negatif kayıtlarının temizliği ve kademeli FK sıkılaştırması.
- `YoneticiKokpitService` için aggregate projection (N+1 potansiyeli) ve `karAnaliziOzet` maliyetsiz kalem politikasının ürün kararı.

### 3.3 Performans
- Sayfalama varsayılan 20 / maks 200; kritik listelerde `Pageable` kullanılıyor.
- Kilitler: Stok, Fatura, Cari, Kasa, Banka vb. için `PESSIMISTIC_WRITE`; yük testinde oversell ve idempotency doğrulandı.
- `YoneticiKokpitService` dönem faturalarını çekip `getKalemler()` erişimiyle (BatchSize ile) çalışıyor; gelecekte aggregate projection'a taşınabilir (daha büyük veri hacminde N+1 etkisi).
- Cache anahtarları tenant içeriyor (`TenantCacheManager` dashboard/kokpit/lookup); scheduler sonrası `CacheYardimci.temizle` tenant'sız isimle çağrıldığı için dashboard TTL'i kadar bayat kalabilir (P2).

---

## 4. Frontend / Son Kullanıcı Denetimi

### 4.1 Ölçümler
- **Vitest:** 354 dosya / **3640 test** geçti.
- **Cypress:** etkilenen spec'ler yeşil — `dashboard.cy.js` 20/20, `fatura-form.cy.js` 17/17, `navigation.cy.js` 15/15, `a11y-smoke.cy.js` 7/7, `pos-odeme-overlay.cy.js` 5/5, `mobil-dokunma-hedefleri.cy.js` 2/2, ayrıca `role-guard` 7/7, `tahsilat` 5/5, `anomaliler` 32/32, `dialog-layout` 3/3. Toplam 26 spec dosyası.
- **Lighthouse (desktop/mobile):** Dashboard, Faturalar, Hesap Ayarları, Hızlı Satış, Cari Hesaplar, Faturalar/Yeni, QuickSearch açıkken A11y/BP/SEO **100**.
- **Responsive:** 375px'te Dashboard, Ayarlar, POS, Faturalar, Cari, Stoklar'da belge düzeyinde yatay taşma yok; mobil 2×2 kompakt KPI ve 44px dokunma hedefleri.
- **Build:** Başarılı; ana entry chunk ~540 kB (>500 kB uyarısı) devam ediyor; `YetkiYonetimi.vue` circular `apiClient` chunk uyarısı 1.38.1'de giderildi.
- **Tasarım token ratchet:** hex 773→735, rgb 415→393, fontPxRem 1335→1198, radiusPx 539→509; baseline düşürüldü.

### 4.2 Düzeltilen son kullanıcı bulguları
1. `dashboard.cy.js` `**/api/**` intercept'i Vite modülü `/src/api/index.js`'i yakalayıp uygulamayı splash'ta bırakıyordu → `/api/**` + güncel DOM beklentileri.
2. ThemeSwitcher açılışında `focus()` sayfayı sona kaydırıyordu → `preventScroll` + ikinci `nextTick`; `scrollY` sabit kaldı.
3. Fatura formunda `duzenlemeMi` tanımsızdı; düzenleme modunda "Kaynaktan Doldur" görünüyordu → destructuring düzeltildi.
4. Dinamik rota başlık/breadcrumb'ları ham path gösteriyordu → `Yeni Fatura`, `Fatura Düzenle`, `Fatura Detayı`, `Giriş`, `Sayfa Bulunamadı` i18n başlıkları.
5. Yeni Fatura 1440px'te kalem tablosu sıkışıyordu (scrollWidth 701/client 482) → 1800px altında `sol|sağ` + tam genişlik orta panel; 1440'ta 1150/1150.
6. `Fatura Türü * *` çift yıldız → locale'den fazladan `*` kaldırıldı.
7. EN dilde yenileme sonrası PrimeVue metinleri Türkçe kalıyordu → başlangıçta `primeVueLocale(kayitliDil)`.
8. Tema menüsünde aktif renk, uygulanan şirket paletiyle uyuşmuyordu → `useTheme.etkinAksan`.
9. POS ödeme başlığında tutar ile kapatma butonu temas ediyordu → sağ boşluk/min-width/taşma koruması (8px boşluk).
10. Mobilde filtre çipleri ve satır ikon butonları 44px altındaydı → `pointer: coarse`/≤768px'te 44px.
11. QuickSearch dialog/combobox/listbox semantiği ve `aria-label` eklendi; klavye/sıralama korundu.
12. `Stoklar.vue loading` yanlış property, `SkeletonLoader` extraneous attrs, e-fatura 404 sessiz meta; mobil sidebar zemini opak yapıldı.
13. Premium kokpit: Yön A düzeni, bento grafik panosu (Satış Kategorileri, Aylık Gelir/Gider, En Çok Satanlar, Kasa/Banka, Stok Değeri, koşullu Hedef/Bütçe), gradyan alan grafiği, count-up/giriş animasyonları, hover/klavye etkileşimi; metin yükü ve sayfa yüksekliği belirgin azaldı.
14. Anasayfa filtre/aksiyon şeridindeki sağ ikonlar (yenile, tam ekran, menü) sabit oturum sayacının altında kalıyordu; `kokpit-filtre` sağ boşluğu 901px+ ekranlarda 112px / kritik sayaçta 184px rezerve edilerek çakışma giderildi (930px ve 1440px'te doğrulandı).

### 4.3 Kalan frontend notları
- e-fatura 404 ağ konsol satırı (frontend'den gizlenemez; backend kayıt yoksa 200/204 dönmeli).
- Ana chunk ~540 kB (>500 kB uyarısı); chunk bölme/route düzeni ileride ele alınabilir.
- 1.38.1'de tamamlananlar: `YetkiYonetimi` doğrudan `api/client.js` importu (circular uyarı kalktı), QuickSearch Tab/Shift+Tab focus trap, `PageHeader` "Ayarlar'a dön" bağlantısının önceki `?bolum=` bağlamını koruması (dış/geçersiz yollar güvenli fallback).

---

## 5. Son Kullanıcı Akış Doğrulamaları

- **Giriş/oturum:** boş form validasyonu, admin/admin123 girişi, çıkış ve korumalı rota yönlendirmesi (`/giris?redirect=...`) çalışıyor; 401 yönlendirme kodu mevcut.
- **Navigasyon / Ayarlar:** Yönetim'den Ayarlar'a taşınan 12 sayfa açılıyor, başlık/breadcrumb doğru, "Ayarlar" dönüş bağlantısı görünür; Ayarlar > Yönetim 4 alt grup (Organizasyon, Erişim & Yetki, Veri & Sistem, Kurallar & Tanımlar) doğru filtreleniyor; 8 iç bölüm `?bolum=` ile açılıyor.
- **POS:** ürün ızgarası, klavye kısayolları, sepet, ödeme overlay (ESC ile iptal), boş sepet engeli, offline kuyruk/kuyruk senkronizasyonu testleri mevcut.
- **Fatura:** kısayol ipuçları (F4/F2/F3/Ctrl+S/Ctrl+Shift+Enter), otomatik taslak (900 ms) ve taslak kurtarma dialogu, düzenleme modunda "Kaynaktan Doldur" gizli.
- **Cari/Stok/İrsaliye/Sipariş Takibi/Raporlar/Yönetici Kokpiti:** sayfalar hatasız açılıyor, form doğrulamaları ve beforeunload koruması çalışıyor, grafikler dark/light uyumlu.
- **Offline:** bağlantı kesilince offline uyarısı ve cache verisi gösterimi; PWA service worker üretimi.

---

## 6. Felaket Senaryoları ve Kesinti Testleri

| Senaryo | Yapılan | Sonuç |
|---|---|---|
| Sentetik DR script'i | `scripts/disaster-recovery-test.ps1` (geçici Postgres konteyneri, veri yaz → yedek → şemayı sil → geri yükle → doğrula) | **Başarılı** (3/3 kayıt, ilk kayıt birebir) |
| Gerçek DB tam yedeği | `scripts/backup.ps1` ile gerçek `raspelerp` dump'ı (102 MB DB, ~104 KB gzip) + geçici PostgreSQL 16 konteynerine restore | **Başarılı**: 118 tablo, 187 migration, kullanıcı/veri sayıları birebir |
| Restore script'i | `scripts/restore.ps1` geçici konteynerde gerçek yedekle | **Başarılı** (118 tablo, 187 Flyway kaydı) |
| WAL arşivleme (PITR) onarımı | Takılı yarım hedef dosya + bozuk arşiv segmentleri temizlendi, yeni atomik `archive_command` ile postgres yeniden başlatıldı | **Başarılı**: 1099 WAL arşivlendi, `.ready` 0, `pg_wal` 16,7 GB → 112 MB; yeni `failed_count` artışı yok. Yeni arşiv komutu ayrıca izole konteynerde 3 WAL / 0 hata ile test edildi. |
| PITR base backup | Mevcut base backup incelendi (`base.tar.gz` + manifest; gerekli WAL `pg_wal/` içinde); yeni arşiv zinciri kesintisiz | Doğrulandı (tam PITR replay tatbikatı ayrı iş olarak önerilir) |
| Redis kesintisi | `docker compose stop redis` → mevcut token ile dashboard istekleri, login, health; sonra `start redis` | API **fail-closed**: mevcut JWT'ler 401, login çalışır, `/actuator/health` 503; Redis dönünce istekler 200. Bu güvenlik tercihi `APP_OTURUM_FAIL_CLOSED=false` ile değiştirilebilir; cache hataları yutulup DB'den okumaya devam edilir. |
| RabbitMQ kesintisi | `docker compose stop rabbitmq` → dashboard/health; sonra `start` | API istekleri **200** çalışmaya devam etti; health bağımlılık nedeniyle olumsuz etkilendi; RabbitMQ dönünce sağlıklı. |
| PostgreSQL kesintisi | `docker compose stop postgres` → API/health; sonra `start` → sağlık ve veri kontrolü | Kesinti sırasında API 401/health 503; restart sonrası **veri kaybı yok** (fatura 30→30), health 200, API 200. HikariCP otomatik toparlandı. |
| Eşzamanlılık / oversell | k6 `correctness.js`: 10 stokla 30 eşzamanlı satış + aynı idempotency anahtarıyla 10 eşzamanlı fatura | **10/10 satış**, stok 0, negatif yok; idempotency **1 kayıt**; %100 check |
| Yedek/restore script hataları | `backup.ps1` hata durumunda `exit 1`; `restore.ps1` interaktif parametre düzeltmesi | Düzeltildi |

---

## 7. Yük Testi (k6)

**Test ortamı:** İzole `YUK TESTI` şirketi (`id=5`), 5.000 cari, 2.000 stok, 100.000 fatura, 300.000 kalem, 150.000 cari hareket, 200.000 stok hareket (`scripts/test-data-generator.sql`, idempotent; `admin_test/Test1234!` kullanıcısı pgcrypto bcrypt ile oluşturulur; test sonunda `scripts/delete-load-test-company.sql` ile temizlenir). Testler backend'e Docker ağından doğrudan gider (Traefik rate-limit atlanır).

| Senaryo | Sonuç |
|---|---|
| **Smoke** (1 VU / 30 sn) | 38 istek, hata **%0**, p95 **74,9 ms**, avg 36,5 ms; 100% check |
| **Correctness** | Oversell 10/10 engellendi, kalan 0; idempotency tek kayıt; hata %0 |
| **Load** (0→20 VU / 6 dk) | **9.282 istek / 6.640 iterasyon**, 25,76 istek/sn, hata **%0 (0/9.282)**, p95 **20,7 ms**, p90 19,1 ms, max 411,6 ms; 100% check (9.280/9.280) |
| Write flow / Spike / Soak / Stress | Bu turda yeniden koşulmadı; önceki referans değerleri `docs/YUK-TESTI.md` içinde korunuyor (write-flow p95 48 ms, spike %0,1 hata, 100 VU). |
| Eşikler | Hata oranı <%0,5, okuma p95 <1000 ms, p99 <2000 ms — load koşusunda rahatça sağlandı |

**Geçmiş referans (önceki sürüm dokümanı):** 20 VU gerçekçi üretim yükünde p95 ~30 ms; 100 VU spike ~%0,1 hata; 150–200 VU'da HikariCP 50 bağlantı doygunluğu ve heap 1,28 GB ile tek instance kapasite sınırı. Bu turda WAL onarımı ve cache düzeltmesi sonrası yeniden ölçüm yapılmıştır.

**Test verisi temizliği:** Yük testi sonunda şirket 5, test kullanıcısı `admin_test` ve tüm test verisi temizlenir; demo şirket (id=4) verisine dokunulmaz.

---

## 8. Doğrulama Özeti (bu tur sonu)

| Kontrol | Sonuç |
|---|---|
| Backend testleri | `mvn -B test`: **2653 test**, 0 failure, 0 error, 1 skipped; build başarılı |
| Frontend testleri | `npm run test:no-coverage`: **354 dosya / 3640 test**; lint / i18n:strict / design:check temiz; build başarılı |
| Cypress | Etkilenen spec'ler yeşil (dashboard 20/20, fatura-form 17/17, navigation 12/12, a11y-smoke 7/7, pos-odeme 5/5, mobil-dokunma 2/2, role-guard 7/7, tahsilat 5/5, anomaliler 32/32, dialog-layout 3/3) |
| Lighthouse | Dashboard / Faturalar / Hesap Ayarları / Hızlı Satış / Cari / Faturalar-Yeni: A11y/BP/SEO 100 |
| Flyway | 187/187, checksum uyumlu; `validate-on-migrate=true` |
| Yedek/restore | Gerçek dump restore başarılı; DR script başarılı |
| Kesinti testleri | Redis (fail-closed), RabbitMQ (API açık), PostgreSQL (otomatik toparlanma, veri kaybı yok) |
| WAL | 1099 WAL arşivlendi, backlog 0, `pg_wal` 112 MB |
| Yük testi | Smoke + Correctness başarılı; Load sonucu yukarıda |

---

## 9. Öncelikli Kalan İşler / Öneriler

1. **P1:** Dönem kilidi verisi/otomatik kapanış; Redis fail-closed dışındaki `Aktif Oturum` bağımlılığı için çok instance stratejisi netleştirmeli.
2. **P1/P2:** Stok açılış hareketi + depo stok senkronu; maliyet defteri yetim/negatif kayıtlarının temizliği ve kademeli FK sıkılaştırması; iptal/kısmi ödeme veri tutarlılığı.
3. **P2:** Scheduler/tenant cache invalidation; `timestamp without time zone` → `timestamptz` geçişi ve eski UTC satırların dönüşümü; `karAnaliziOzet` maliyetsiz kalem politikası; Yönetici Kokpiti için aggregate projection.
4. **P2:** Yedeklerin 48 saatten eski kalmasını önleyen startup telafisi/ek alarm; PITR tatbikatının periyodik otomatikleştirilmesi; arşiv disk retention stratejisi.
5. **P3:** Frontend ana chunk küçültme; e-fatura 404 ağ konsolu için backend 204 (istek sessizleştirildi).

---

*Bu belge, Aralık 2026 denetim ve düzeltme turunun kalıcı özetidir. Ayrıntılı ham bulgular için `docs/DENETIM-2026-12.md`, yük testi ayrıntıları için `docs/YUK-TESTI.md`, operasyon adımları için `docs/OPERASYON.md` kullanılabilir.*
