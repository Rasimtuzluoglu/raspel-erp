# ROADMAP — RasPel ERP

> Sürüm geçmişi için `CHANGELOG.md` dosyasına bakın. Bu belge planlanan çalışmaları takip eder.

## Güncel Durum (v2.32.5 — Oturum sayacı – sağ üst aksiyon çakışması düzeltmesi)

- Testler: **3171 backend** (JUnit 5, 1 skipped) + **503 dosya / 5142 frontend** (Vitest) + **45 Cypress spec** — tümü yeşil; JaCoCo/Vitest coverage gate aktif.
- Migration: **V1..V234** uygulanıyor (`V221` destek/bilgi/canlı destek, `V222` abonelik/pazarlama, `V223` dijital imza/OCR, `V224` teknik servis/tedarik, `V225` kalite/bakım/PLM, `V226` işe alım/performans/özlük/filo, `V227` özel alan/otomasyon, `V228` e-Defter/e-SMM + VoIP, `V229` S3 geçişi, `V230` cari hesap ticari alanları, `V231` virman merkezi, `V232` avans mahsubu, `V233` masraf merkezi/proje, `V234` dövizli hesaplar).
- Nesne depolama: **SeaweedFS 4.59** (S3 uyumlu, AWS SDK v2 istemcisi, path-style, `S3_PUBLIC_ENDPOINT` ile imzalı URL); MinIO kaldırıldı. Mimari: `NesneDeposu` → `S3NesneDeposu` / `YerelNesneDeposu`.
- E2E: **45 Cypress spec** CI'da (üretim çıktısı üzerinde); 27 ana ekranda axe WCAG 2.1 A/AA taraması.
- Kalite kapıları: lint · `i18n:strict` · test · build · bundle bütçesi · axe · Trivy/Gitleaks.
- İlk yük bundle: **157,9 KB JS / 21,9 KB CSS gzip** (bütçe 220/30 içinde).

### Düzeltme / v2.32.5 — Oturum sayacı – sağ üst aksiyon çakışması (tamamlandı, v2.32.5)

- **Sorun:** Sabit oturum sayacı Hızlı Satış’ta `.pos-header-sag` (Tercihler / Klavye kısayolları) ve Ana Sayfa’da `.kokpit-filtre` (Düzenle / Yenile) butonlarının üzerine biniyordu; `app.css` `@layer(app)` altında olduğu için katmansız scoped `padding: 0` mevcut rezerv kuralını eziyordu.
- **Çözüm:** `page-header-actions`, `kokpit-filtre`, `hesap-ayarlari .bolum-ust-sag` rezervlerine `!important`; `.pos-header-sag` için `112px !important` / kritik `184px !important` eklendi.
- **Doğrulama:** Frontend 503 dosya / 5142 test; lint/i18n:strict/design:check/build/bundle temiz; canlıda 1366px ve 1920px’te `/` ve `/hizli-satis` üzerinde sayaçla çakışan kontrol kalmadığı, kritik sayaçta 184px rezervin uygulandığı doğrulandı; Lighthouse `/` kategori skorları 100x4 (agentic-browsing CLS 0.059 notu), `/hizli-satis` Best Practices/SEO/Agentic 100, Accessibility 97 (mevcut `özet-indirim` target-size uyarısı).

### Düzeltme / v2.32.4 — Hızlı Satış tam ekran kategori satırı (tamamlandı, v2.32.4)

- **Sorun:** `>1280px` viewport kilidinde `.kategori-cipler` flex küçülmeye uğruyordu (1920px’te 17px, 1366x768’de 11px); 36px’lik çipler klipslenip “Mevcut Ürünler” altında görünmüyordu.
- **Çözüm:** `pos-hizli-satis.css` C1 bloğunda `.product-header`, `.kategori-cipler`, `.daha-fazla`, `.pos-left :deep(.favori-section)` için `flex: 0 0 auto`; `.kategori-cipler` için `min-height: fit-content`. Kaydırma yalnızca `.product-grid`’de.
- **Doğrulama:** Frontend 502 dosya / 5132 test; lint/design:check/build/bundle temiz; canlıda 1920px ve 1366x768’de kategori satırı tam yükseklikte görünüyor; Lighthouse `/hizli-satis` Best Practices/SEO/Agentic 100, Accessibility 97 (mevcut `özet-indirim` ₺/% toggle target-size uyarısı).

### Düzeltme / v2.32.3 — Arama kutusu ikonu, boş panel ve POS kategori çipleri (tamamlandı, v2.32.3)

- **Arama kutuları:** Global `.p-inputtext` dolgusu, `.filtre-girdi` / `.bilgi-ara` sarmalayıcılarının sol dolgusunu eziyordu; “Makale ara…” ve 17 ekranda büyüteç ikonu metne biniyordu. `app.css` içinde ortak `:is(.filtre-girdi, .bilgi-ara) > input` `!important` dolgusu eklendi; 18 ekrandaki ezilen scoped kopyalar kaldırıldı.
- **Boş açılır paneller:** PrimeVue tr/en dil paketlerine `emptyMessage` / `emptyFilterMessage` / `emptySelectionMessage` eklendi; `.p-select-empty-message`, `.p-multiselect-empty-message`, `.p-autocomplete-empty-message` için min 44px yükseklik + rahat padding tanımlandı.
- **Hızlı Satış:** “Mevcut Ürünler” altındaki kategori çipleri 12.5px/26px’ten 14px/600, min 36px, okunur sayaç (13px, opacity 1) yapıldı; yinelenen stil temizlendi; `.pos-buyuk` 16px/44px, dokunmatik 44px.
- **Doğrulama:** Frontend 501 dosya / 5129 test; lint/i18n:strict/design token/build/bundle temiz; canlıda ikon-metin ayrımı (5px boşluk), boş Select mesajı (44px satır) ve kategori çip ölçüleri (14px/600, 36px) doğrulandı; Lighthouse `/bilgi-bankasi` 100x4, `/hizli-satis` Accessibility 97 (mevcut `özet-indirim` ₺/% toggle target-size uyarısı; değişiklikle ilgisiz) + diğer kategoriler 100.

### Düzeltme / v2.32.2 — Cari bakiye gösterimi + açılış fişi işareti (tamamlandı, v2.32.2)

- **Cari bakiye:** Tek işaret kuralı — negatif = cari bize borçlu (kırmızı, `-1.250,00 ₺`), pozitif = biz cariye borçluyuz (yeşil, `+1.250,00 ₺`), sıfır nötr. Satır/kartlarda görünür etiket yok; ortak `utils/cariBakiye.js` ile liste (masaüstü + mobil), KPI bandı (`Bize Borçlu` / `Biz Borçluyuz`), filtreler, 360 kartı, hareket başlığı/tablosu, tahsilat/ödeme önizlemeleri ve ekstre (`Borç (−)` / `Alacak (+)`) aynı kurala getirildi; listede mutlak değer ve ters renkler kaldırıldı.
- **Açılış Fişi:** `HareketService.acilisKaydet` işareti ekrandaki bakiyeyle eşitlendi (pozitif → TAHSILAT/+bakiye, negatif → BORC/−bakiye); yardım metni `Negatif: bize borçlu, Pozitif: biz borçluyuz`.
- **Doğrulama:** Backend 3171 test, frontend 500 dosya / 5124 test; lint/i18n:strict/design token/build/bundle temiz; canlıda işaretli bakiye/renkler, KPI ve açılış fişi metni doğrulandı; Lighthouse `/cari-hesaplar` 100x4.

### Düzeltme / v2.32.1 — Ajanda rozeti/kaynağı + giriş akışı (tamamlandı, v2.32.1)

- **Ajanda:** kenar çubuğu rozeti artık yalnızca `durum=BEKLIYOR` görevleri sayıyor (`tamamlandi` alanı hatası giderildi); Ajanda işlemlerinden sonra `raspel:ajanda-guncelle` olayıyla anında tazeleniyor. `AjandaGorevDTO` + UI’da `kaynakTur/kaynakId` ile kaynak etiketi (CRM Risk Sinyali, Doğum Günü, Özel Gün, Otomatik); stray “ğ” hatırlatıcısı silindi.
- **Giriş:** `App.vue` `/giris` rotasında oturum açılmış olsa bile yönlendirme tamamlanana kadar kabuğa geçmiyor (giriş formunun kabuk içinde tekrar render edilmesi bitti); `GirisFormKarti` tüm iki adımlı giriş + yönlendirme boyunca loading/disabled kalıyor (`Giriş yapılıyor…` → `Yönlendiriliyor…`); kabuk/Dashboard chunk ön yüklemesi ve `subeYukle()` paralel başlatma ile ilk yönlendirme hızlandırıldı.
- **Doğrulama:** Backend 3171 test, frontend 499 dosya / 5114 test; lint/i18n:strict/design token/build/bundle temiz; canlıda izole tarayıcı ölçümüyle giriş formunun bir daha görünmediği, Ajanda rozetinin 0’a düştüğü ve CRM kaynak etiketinin göründüğü doğrulandı.

### Özellik / v2.32.0 — Faz 9C-3 Dövizli banka/kasa hesapları (tamamlandı, v2.32.0)

- **DB/Model:** V234 ile banka/kasa `para_birimi` + `doviz_bakiye`, hareketler/virman `kur` + `doviz_tutar`; hibrit modelde TL karşılığı `bakiye/borc/alacak/tutar` korunur, döviz bakiyesi ayrı tutulur; `DovizKurYardimcisi` (TRY/USD/EUR/GBP, tarih/latest satış kuru, dönüşüm, TL akış guard’ı).
- **Backend:** dövizli açılış + para birimi kilidi, manuel dövizli banka/kasa hareketi (ekle/sil), dövizli Virman (CARI↔BANKA/KASA, aynı para birimli KASA/BANKA↔BANKA/KASA, kur override, döviz bakiye yeterliliği, iptal ters kaydı); dövizli BANKA_BANKA ve farklı para birimi reddi; TL akışlarında (Tahsilat, Hareket, Masraf, Fatura, İade, Çek/Senet, POS, Bordro, Finans Zekası transferi, Banka Mutabakatı) guard.
- **UI:** Bankalar/Kasa’da para birimi seçici, döviz + TL bakiye gösterimi, dinamik açılış/tutar etiketleri, döviz hareket satırları; Banka Mutabakatı’nda dövizli uyarı/disabled aksiyonlar; Virman’da döviz etiketleri/kur önizlemesi/engeller; TL akışlarında yalnızca TL hesap filtreleri.
- **Doğrulama:** Backend 3170 test (19 yeni döviz entegrasyon testi), frontend 499 dosya / 5098 test; lint/i18n:strict/design token/build/bundle temiz.

### Özellik / v2.31.0 — Faz 9C-2 Masraf merkezi + proje kârlılığı (tamamlandı, v2.31.0)

- **DB/API:** V233 ile masraf ve fatura tablolarına `masraf_merkezi` + `proje_id`; Masraf/Fatura DTO-servis doğrulama ve kayıt akışları; `/api/masraflar/filtreli` yeni filtreler; `GET /api/masraflar/masraf-merkezi` (masraf merkezi kırılımlı rapor, `ATANMAMIS`); `ProjeKarlilikService` + `GET /api/projeler/karlilik` (satış/alış faturaları + masraf → gelir/gider/masraf/net kâr/marj).
- **UI:** Masraflar formunda masraf merkezi + proje, tablo/kart kolonları, filtreler ve Masraf Merkezi Raporu bileşeni; Projeler sayfasında Kârlılık sekmesi (KPI + tablo + toplam); fatura formunda opsiyonel proje/masraf merkezi.
- **Doğrulama:** Backend 3151 test, frontend 498 dosya / 5059 test; lint/i18n:strict/design token/build/bundle temiz.

### Özellik / v2.30.0 — Faz 9C-1 Cari avans merkezi + manuel mahsup (tamamlandı, v2.30.0)

- **DB/API:** V232 ile `cari.avans_mahsup` tablosu; `AvansService` + `AvansController` (`/api/avanslar`: açık avanslar + özet, mahsup geçmişi, mahsup et, mahsup iptal). Avans koşulları (TAHSILAT/ODEME, faturasız, kaynakTipsiz, açılış değil), yön/cari/fatura uyumu, kilitli satır + dönem kilidi, cari bakiye değişmezliği, fatura ödeme durumu senkronu, iptalde fatura geri alma; `ADMIN`/`MUHASEBE`/`FINANS_WRITE` yetkisi ve audit log. Banka mutabakatı CSV BOM düzeltmesi.
- **UI:** `/avanslar` Avans Merkezi — 4 KPI, arama + cari filtresi, Açık Avanslar / Mahsup Geçmişi sekmeleri, mahsup dialog'u (uygun fatura listesi, otomatik tutar + max, canlı kalan önizlemesi, hata/loading), iptal onayı; menü/rota/QuickSearch ve tr/en i18n.
- **Doğrulama:** Backend 3137 test (13 yeni avans testi + BOM CSV testi), frontend 497 dosya / 5040 test (11 yeni test); lint/i18n:strict/design token/build/bundle temiz.

### Özellik / v2.29.0 — Faz 9B Banka mutabakatı işlemleri + manuel banka hareketi (tamamlandı, v2.29.0)

- **Backend:** `isle` / `islemGeriAl` ile eşleşmemiş ekstre satırı; cari tahsilat/ödeme (+ opsiyonel fatura), masraf/banka ücreti, banka geliri ve banka/kasa virmanı olarak deftere işlenir; geri almada cari/fatura/masraf/karşı hareket ve banka bakiyesi düzeltilir, ekstre satırı `EKSTRE/EKSTRE_IMPORT` haline döner. Manuel banka hareketi ekleme/silme uçları (`GET/POST/DELETE /api/bankalar/{id}/hareketler`). Cari hareket iptal/silme ekstre satırını geri yükler; mutabakattan gelen cari hareketlerin güncellenmesi engellenir.
- **UI:** Banka Mutabakatı’nda yön bazlı “İşle” dialogu (cari+fatura, masraf+KDV, banka geliri, virman hedef hesap), kaynak rozetleri, “İşlemi Geri Al” ve kaynağa git bağlantıları; Bankalar drawer’ında “Hareket Ekle” dialogu ve manuel satır silme; Hareketler `cariHesapId` query filtresi.
- **Doğrulama:** Backend 3123 test (14 yeni entegrasyon + controller testleri), frontend 496 dosya / 5024 test; lint/i18n:strict/design token/build/bundle temiz.

### Özellik / v2.28.0 — Faz 9A Virman Merkezi + cari→cari mahsup (tamamlandı, v2.28.0)

- **DB/API:** V231 ile `finans.virman` tablosu; `Virman` entity/repository/DTO ve `VirmanService` + `VirmanController` (`/api/virman`: liste, özet, oluştur, iptal). Dokuz yönlü matris: `CARI_CARI`, `CARI_BANKA`, `CARI_KASA`, `BANKA_CARI`, `KASA_CARI`, `KASA_BANKA`, `BANKA_KASA`, `KASA_KASA`, onaylı `BANKA_BANKA`; tenant/dönem kilidi/yetersiz bakiye/2 hane validasyonu; cari→cari mahsupta çift taraflı `BORC`/`ALACAK` defter satırı ve `kaynakTip="VIRMAN"` izlenebilirliği; iptalde ters kayıt + audit log; Finans Zekası banka transferi onay/red/iptal senkronizasyonu.
- **UI:** Yeni `/virman` ekranı — 4 KPI, arama/tür/durum/tarih filtreleri, sunucu taraflı sayfalı liste, mobil kart görünümü, yeni virman sihirbazı (kaynak/hedef hesap, canlı bakiye etkisi, yetersiz bakiye uyarısı, banka-banka onay notu), detay ve gerekçeli iptal diyalogları; menü/rota/QuickSearch ve tr/en i18n.
- **Doğrulama:** Backend 3101 test (22 yeni virman testi), frontend 493 dosya / 4995 test (11 yeni Virman testi); lint/i18n:strict/design token/build temiz.

### Özellik / v2.27.0 — Gelişmiş cari ekleme ekranı (İl/İlçe seçici + görsel yenileme) (tamamlandı, v2.27.0)

- **Ortak altyapı:** `data/ilIlce.js` (81 il + 973 ilçe, statik/çevrimdışı) ve `components/cari/IlIlceSecici.vue` (bağlı İl→İlçe, aranabilir, eski liste dışı değeri korur, erişilebilir label bağları).
- **POS modalı:** `size="xl"` kartlı düzen; İl/İlçe artık ilk kartta her zaman görünür; Temel Bilgiler / Adres & İletişim / katlanabilir Ticari & Finansal bölümleri; tüm `data-test` kancaları ve doğrulama akışı korundu.
- **Ana form:** `size="xl"`, ikonlu bölüm başlıkları, `IlIlceSecici`, tek satır Kredi & Vade, mobil boşluk/label düzeltmeleri, kısaltılmış placeholder’lar; diyalog kapatma butonu “Kapat” aria-label’ı.
- **Doğrulama:** Frontend 492 dosya / 4980 test; lint/i18n:strict/design token/build/bundle temiz; canlıda 81 il, İstanbul→39 ilçe→Kadıköy, POS bölüm toggle’ı ve 390px mobil düzen doğrulandı; Lighthouse `/cari-hesaplar` 100x4; Docker 2.27.0.

### Özellik / v2.26.0 — Yeni cari hesap ekleme detaylandırma + DB ticari alanları (tamamlandı, v2.26.0)

- **DB/API:** V230 ile `cari.cari_hesap` tablosuna `mersis_no`, `ticaret_sicil_no`, `web_sitesi`, `kep_adresi`, `e_fatura_mukellefi`, `e_arsiv_mukellefi` eklendi; entity/DTO/service create-update-read akışına bağlandı.
- **POS “Yeni Cari Hesap Ekle”:** `vergiNo` → `vergiNumarasi` hatası düzeltildi; modal genişletildi (vergi dairesi, yetkili, il/ilçe, IBAN, para birimi, kredi/vade, etiket, not, MERSİS, ticaret sicil, web, KEP, e-Fatura/e-Arşiv); ortak doğrulama + inline hatalar.
- **Ana form:** “Ticari Kayıtlar / e-Belge” bölümü eklendi; IBAN doğrulaması paylaşıldı; boş cari türünün 400 üretmesi (`""` → `null`) düzeltildi.
- **Doğrulama:** Backend 3079 test; frontend 490 dosya / 4953 test; lint/i18n/build/bundle temiz; V230 PostgreSQL’de uygulandı; POS ve ana formdan canlı kayıt + DB alan doğrulaması, test kayıtları temizlendi; Lighthouse `/cari-hesaplar` 100x4; Docker 2.26.0.

### Düzeltme / v2.25.3 — POS ürün kartları / stoksuz kartlarda okunabilirlik (tamamlandı, v2.25.3)

- **Sorun:** POS “Mevcut Ürünler” kartlarında `.product-card.stok-yok { opacity: 0.55 }` metinleri solduruyordu (açık temada kontrast 2,34–3,96; koyu temada 2,71–3,60); “Çok Satanlar” stoksuz çiplerinde `opacity: 0.5` aynı sorunu yaratıyordu.
- **Çözüm:** `PosUrunKarti.vue` ve `pos-hizli-satis.css`’te `opacity` kaldırıldı; stoksuz kart/çip `var(--bg-muted)` zemin + kesikli `var(--border-strong)` kenar ile ayrıştırılıyor, `.kdv-not` `var(--text-secondary)` kullanıyor. 4 kontrast regresyon testi eklendi.
- **Doğrulama:** Frontend 489 dosya / 4943 test; lint/i18n:strict/build/bundle temiz; açık/koyu temada tüm kart metinleri ≥ 4,5:1 (en düşük 6,41 / 6,56); Lighthouse `/hizli-satis` renk kontrastı geçti, Accessibility 97 (mevcut target-size: özet indirim ₺/% toggle butonları), diğer kategoriler 100; Docker 2.25.3.

### Düzeltme / v2.25.2 — Metin sınıfı çakışması / iki temada okunabilirlik (tamamlandı, v2.25.2)

- **Sorun:** Tailwind v4’ün `@theme inline` tokenlarından ürettiği `.text-primary/.text-secondary/.text-muted/.text-accent` utility’leri, `app.css`’teki aynı isimli uygulama sınıflarını eziyordu; `.text-muted` ve `.text-secondary` metinleri arka plan rengine (`--sh-muted`/`--sh-secondary`) boyanıp zeminle aynı renge düştüğü için koyu ve açık temada okunmuyordu (ör. Stoklar satır detayındaki “Bu ürün hiçbir depoda bulunmuyor.”).
- **Çözüm:** Uygulama metin sınıfları çakışmayan `.metin-birincil`, `.metin-ikincil`, `.metin-soluk`, `.metin-vurgu` adlarına taşındı; Stoklar, StokDetayDialog, Teklifler, TeklifListesi, YetkiYonetimi, HesapAyarlari ve Sirketler güncellendi. Stoklar satır detayındaki açıklayıcı boş mesajlar `metin-ikincil`, `-` yer tutucuları `metin-soluk` kullanır. Tailwind/shadcn token ve utility’lerine dokunulmadı.
- **Doğrulama:** Yeni `metin-sinifi-cakismasi.spec.js` regresyon testi; frontend tam paket **489 dosya / 4939 test**, lint / i18n:strict temiz; açık/koyu temada canlı kontrast ölçümü (açık `#47505c`, koyu `#c4c9d2`) ve Lighthouse `/stoklar` 100x4; Docker 2.25.2.

### Düzeltme / v2.25.1 — Veri İçe Aktar multipart/CSRF düzeltmesi (tamamlandı, v2.25.1)

- **Sorun:** `v2.25.0`’da `importAPI`’den kaldırılan `multipart/form-data` başlığı nedeniyle Axios `FormData`’yı varsayılan `application/json` ile JSON’a çevirip 500 `MultipartException` üretiyordu; ayrıca stateless JWT’de Spring Security’nin varsayılan `CsrfAuthenticationStrategy`’si her doğrulanmış istekte `XSRF-TOKEN` çerezini siliyor, POST istekleri 401 alıp `/giris`’e atıyordu.
- **Çözüm:** `importAPI` dört ucunda multipart başlığı geri getirildi; `client.js` istek interceptor’ına `FormData` için otomatik multipart başlığı eklendi; `CsrfConfigurer.sessionAuthenticationStrategy(NullAuthenticatedSessionStrategy)` ile stateless JWT’de CSRF token rotasyonu kapatıldı; logout `XSRF-TOKEN`’ı açıkça temizler; `MultipartException` 400 döner. `ServisTedarikH2EntegrasyonTest`’teki gece yarısı kırılganlığı giderildi.
- **Canlı test:** Masaüstü `raspel_stok.csv` (671 satır) gerçek tarayıcı arayüzünden → **668 başarılı**, 3 negatif miktar hatası; sayfa `/veri-aktar`’da kaldı, oturum kapanmadı, backend restart/OOM yok; Lighthouse `/veri-aktar` 100x4. Backend 3073 test; frontend 488 dosya / 4934 test; Docker 2.25.1.

### Düzeltme / v2.25.0 — Veri İçe Aktar sağlamlaştırma (tamamlandı, v2.25.0)

- **Sorun:** Büyük CSV’de bellek/transaction yükü, BOM’lu başlıkta `ad` kolonunun tanınmaması, barkodsuz 50+ satırda toplu barkod üretim hatası, 30 sn frontend timeout ve negatif miktar hatasının anlamsız raporlanması.
- **Çözüm:** 500 satırlık parçalı transaction’lı yazım + satır bazlı fallback; sıralı barkod üretimi (`baslangicSira` + `ean13UretArdisik`); BOM temizleme + zorunlu başlık doğrulaması; hata listesi 100 sınırı; negatif miktar doğrulaması; `/import/*` için 300 sn timeout; dosya adı/boyut, “Aktarılıyor…” durumu ve çift gönderim engeli.
- **Canlı test:** Masaüstü `raspel_stok.csv` (671 satır, BOM’lu, barkodlar boş) → **668 başarılı**, 3 negatif miktarlı satır anlamlı hatayla; restart/OOM yok; test kayıtları temizlendi.

### Düzeltme / v2.24.0 — Oturum sayacı sağlamlaştırma + arama ikonları (tamamlandı, v2.24.0)

- **Oturum sayacı:** `LoginResponse.expiresInMs` (sunucu tabanlı kalan süre) + `authStore.oturumBitisYerel` (kalıcı yerel bitiş); format `dk:sn` / `sa:dk:sn` / `6g 23sa`; >8 gün veya geçersiz bitişte sayaç gizlenir, yanlış çıkış tetiklenmez; sabit genişlik + `tabular-nums`.
- **Arama ikonları:** QuickSearch, sidebar ve ortak arama alanlarında sabit inline-flex ikon kutuları, `min-width: 0` + nowrap/ellipsis kuralları, dar ekranda ESC gizleme; Cypress `arama-ikonlari` geometri testi (1366/1920/390/1440).
- **PWA/cache:** nginx (index no-store, sw no-cache) ve sürüm bazlı service worker cache yapısı doğrulandı; ek değişiklik gerekmedi.
- **Doğrulama:** backend 3065 test; frontend 486 dosya / 4920 test; Cypress `arama-ikonlari` 4/4 + `navigation` 16/16 + `a11y-smoke` 27/27; Lighthouse etkilenen ekranlarda 100/100/100/100; Docker 2.24.0.

### Altyapı / v2.23.0 — MinIO kaldırıldı, SeaweedFS + AWS SDK v2 S3 geçişi (tamamlandı, v2.23.0)

- **Neden:** MinIO topluluk deposu arşivlendi; yeni ikili paket/güvenlik yaması yok, Java SDK da bakımsız. Uzun vadeli S3 uyumlu alternatif olarak Apache 2.0 lisanslı SeaweedFS seçildi.
- **Kod:** `NesneDeposu` soyutlaması (`S3NesneDeposu` + `YerelNesneDeposu`); `DosyaDepolamaService` facade olarak kaldı; AWS SDK v2 S3 + URLConnection istemcisi; `MinioConfig` ve `io.minio` bağımlılığı kaldırıldı; `ProdGuvenlikKontrolu` S3 doğrulamaları; `S3_PUBLIC_ENDPOINT` ile imzalı URL; çoklu klasör yollu presign desteği.
- **Altyapı:** Compose `seaweedfs` servisi (4.59, digest pinli, `server -s3 -filer`, s3.json auth, healthcheck, kaynak limitleri, `seaweedfs_data`); dev compose `DEV_S3_PORT`/`DEV_S3_UI_PORT`; `.env.example` S3 değişkenleri; V229 migration (`backup_ayar.provider` → `S3`); `.trivyignore` MinIO muafiyeti kaldırıldı.
- **Geçiş:** Mevcut bucket rclone S3→S3 taşındı (21 nesne, 0 fark); eski MinIO hacmi ve imajı kaldırıldı; canlı doğrulamada dosya servisi/yükleme/presigned URL/yedek senkronizasyonu SeaweedFS üzerinde çalıştı.

### Faz 8 / v2.22.0 — e-Defter + e-SMM + VoIP/CTI (tamamlandı, v2.22.0)

- **e-Belge (`/e-belge`):** `ebelge` şeması; şirket başına entegratör ayarı (maskeli API anahtarı, `TEST/CANLI`, `app.ebelge.url` fallback), e-Defter (`EDF-...`, muhasebe fişlerinden otomatik kayıt/borç/alacak hesabı, dönem+tür tekilliği), e-SMM (`ESM-...`, kalemler + KDV/stopaj hesapları), `HATA` gönderim kayıtları kalıcı, sağlayıcı yoksa açık hata (sahte başarı yok), gönderim geçmişi; `EBELGE_READ/WRITE`.
- **VoIP (`/voip`):** `voip` şeması; sağlayıcı ayarı (maskeli anahtar, webhook anahtarı, `app.voip.url` fallback), tıkla-ara (`CGR-...`, sağlayıcı yoksa açık hata + kayıt yok), gelen arama ekranı (polling + sayaç + Cevapla/Reddet/Tamamla), public webhook (`GELEN_ARAMA` idempotent, `CEVAPLANDI/TAMAMLANDI/CEVAPSIZ/MESGUL/BASARISIZ`), çağrı kaydı/olay geçmişi/notlar, manuel durum geçişleri; `VOIP_READ/WRITE`.
- **Doğrulama:** hedefli backend H2 + güvenlik + adaptör testleri (20/20) + önceki faz regresyonu geçti; frontend **484 dosya / 4902 test**; Cypress yeni spec 4/4 + `a11y-smoke` 27/27 + `navigation` 16/16; Lighthouse `/e-belge`, `/voip` 100/100/100/100; canlı E2E (e-Defter gerçek muhasebe verisi 12 kayıt/25.365; e-SMM hesapları; sağlayıcı yokken `HATA` kayıtları; VoIP webhook akışı, idempotentlik, süreler, 404/400 kontrolleri) ve V228 PostgreSQL migration doğrulandı; Docker 2.22.0.
- **Faz 0–8 tamamlandı.**
- **Final kapanış:** tam backend test paketi (**3048 test**, 0 hata, 1 skipped), tam frontend test paketi (484 dosya / 4902 test) ve tam Cypress paketi (**44 spec / 316 test**, tümü geçti) koşuldu; test sayıları README/AGENTS/ROADMAP’e işlendi.

### Faz 7 / v2.21.0 — Özel Alanlar / Form Düzeni + Otomasyon Kural Motoru (tamamlandı, v2.21.0)

- **Özel Alanlar (`/ozel-alanlar`):** `ozel_alan` şeması; 7 varlık türü, 11 alan tipi, seçenek/doğrulama (`min/max/regex`), kayıt bazlı değer saklama + tip doğrulamaları, varlık türü başına bölüm bazlı form düzeni (varsayılan + sıfırlama); `OZEL_ALAN_READ/WRITE`.
- **Otomasyon (`/otomasyon`):** `otomasyon` şeması; kurallar (`KRL-...`, varlık + olay + koşullar + 5 aksiyon tipi), idempotency anahtarlı outbox/kuyruk (`POST /olaylar`, `POST /olaylar/isle`), kural çalışmalarında idempotentlik, dry-run (yan etkisiz), derinlik tabanlı döngü koruması (`MAX_DERINLIK=3`), `EPOSTA_GONDER` SMTP yoksa açık hata, çalışma geçmişi + aksiyon logları; `OTOMASYON_READ/WRITE`.
- **Doğrulama:** hedefli backend H2 + güvenlik testleri (7/7) + önceki faz regresyonu geçti; frontend **481 dosya / 4888 test**; Cypress yeni spec 4/4 + `a11y-smoke` 25/25 + `navigation` 16/16; Lighthouse `/ozel-alanlar`, `/otomasyon` 100/100/100/100; canlı E2E (özel alan/değer/form düzeni + otomasyon dry-run, idempotent olay, bildirim/görev/alan güncelleme, e-posta HATA, döngü ATLANDI) ve V227 PostgreSQL migration doğrulandı; Docker 2.21.0.
- **Sıradaki:** Faz 8 — e-Defter + e-SMM + VoIP/CTI.

### Faz 6 / v2.20.0 — İşe Alım ATS + Performans + Özlük + Filo Yönetimi (tamamlandı, v2.20.0)

- **İşe Alım (`/ise-alim`):** `isealim` şeması; ilanlar (`ILN-...`, `TASLAK/YAYINDA/KAPALI/IPTAL`), başvurular + mülakatlar + teklifler (`HAZIRLANDI/GONDERILDI/KABUL_EDILDI/REDDEDILDI`), başvurudan gerçek `Personel` oluşturma; `ISEALIM_READ/WRITE`.
- **Performans (`/performans`):** `performans` şeması; ağırlıklı kriterli şablonlar, dönemler (`PRF-...`, `TASLAK→ACIK→KAPALI`), değerlendirmeler (1–5 puan, ağırlıklı genel puan, `TASLAK→TAMAMLANDI`), hedefler (ilerleme %); `PERFORMANS_READ/WRITE`.
- **Özlük (`/ozluk`):** `ozluk` şeması; personel başına dosya (`OZL-...`), onboarding/offboarding görevleri, belge türleri + otomatik geçerlilik durumu + hatırlatma günü, belge hatırlatmaları, ayrılık işlemi (personeli pasifleştirme), olay geçmişi; `OZLUK_READ/WRITE`.
- **Filo (`/filo`):** `filo` şeması; araçlar (tekil plaka, sigorta/kasko/muayene), sürücüler, bakım, yakıt (tutar/birim fiyat hesabı, km takibi), masraf, sigorta poliçeleri, tarih filtreli raporlar (özet + araç bazlı + aylık); `FILO_READ/WRITE`.
- **Doğrulama:** hedefli backend H2 + güvenlik testleri (10/10) + önceki faz regresyonu geçti; frontend **478 dosya / 4872 test**; Cypress yeni spec 4/4 + `a11y-smoke` 23/23 + `navigation` 16/16; Lighthouse `/ise-alim`, `/performans`, `/ozluk`, `/filo` 100/100/100/100; canlı E2E ve V226 PostgreSQL migration doğrulandı; Docker 2.20.0.
- **Sıradaki:** Faz 7 — Özel Alanlar / Form Düzeni + Otomasyon Kural Motoru.

### Faz 5 / v2.19.0 — Kalite Yönetimi + Bakım Yönetimi + PLM (tamamlandı, v2.19.0)

- **Kalite (`/kalite`):** `kalite` şeması; kontrol planları (`KP-...`, noktalar + tolerans), kontrol kayıtları (otomatik `UYGUN/UYGUNSUZ`, uygun oran), NCR (`NCR-...`, kök neden/düzeltici-önleyici faaliyet, `ACIK→INCELEME→DUZELTME→KAPALI/IPTAL`); `KALITE_READ/WRITE`.
- **Bakım (`/bakim`):** `bakim` şeması; ekipman (`EKP-...`, periyodik gün, sonraki bakım, durum), bakım emirleri (`BKM-...`, tür/öncelik, kalemler + maliyet, tamamlamada periyodik bakım güncelleme), arızalar (`ACIK→BAKIMDA→COZULDU`, çözüm, arızadan bakım emri); `BAKIM_READ/WRITE`.
- **PLM (`/plm`):** `plm` şeması; ürün revizyonları + BOM (`TASLAK→ONAYDA→AKTIF→ARSIV`, tek aktif revizyon), ECR/ECO (`ECR-...`, `ACIK→…→ONAYLANDI→UYGULANDI`, uygulamada hedef revizyon aktif), teknik dokümanlar (versiyonlama, `TASLAK→YAYINDA→ARSIV`, geçmiş); `PLM_READ/WRITE`.
- **Doğrulama:** hedefli backend H2 + güvenlik testleri (8/8) + önceki faz regresyonu geçti; frontend **473 dosya / 4846 test**; Cypress `kalite-bakim-plm` 4/4 + `a11y-smoke` 19/19 + `navigation` 16/16; Lighthouse `/kalite`, `/bakim`, `/plm` 100/100/100/100; canlı E2E ve V225 PostgreSQL migration doğrulandı; Docker 2.19.0.
- **Sıradaki:** Faz 6 — İşe Alım (ATS) + Performans Değerlendirme + Çalışan Özlük Dosyası + Filo Yönetimi.

### Faz 4 / v2.18.0 — Teknik Servis İş Emirleri + Tedarik Merkezi (tamamlandı, v2.18.0)

- **Teknik Servis (`/servis`):** `servis` şeması; `SRV-...` iş emirleri, SLA hedefi, atama/randevu, HİZMET/PARÇA kalemleri ve toplam, durum akışı + olay geçmişi, tamamlamada ücret hesabı; `SERVIS_READ/WRITE`.
- **Tedarik Merkezi (`/tedarik`):** `tedarik` şeması; RFQ (`RFQ-...`) + kalem/tedarikçi daveti, token’lı public teklif toplama (`/tedarik/teklif/:token`), karşılaştırma matrisi, kazanan seçimi, kazanan teklifden gerçek `SatinalmaSiparis` oluşturma; çerçeve anlaşma (`CSA-...`) fiyat/miktar limiti ve kullanım takibi, `AKTIF/PASIF/IPTAL`; 3’lü eşleştirme (sipariş–teslim–ALIŞ faturası; `BEKLIYOR/KISMI/ESLESTI/FARKLI`); tedarikçi puanları (1–5, ortalama, geçmiş).
- **Doğrulama:** hedefli backend H2 + güvenlik testleri (11/11) geçti; frontend **469 dosya / 4829 test**; Cypress `servis-tedarik` 5/5 + `a11y-smoke` 16/16 + `navigation` 16/16; Lighthouse `/servis` ve `/tedarik` 100/100/100/100; canlı E2E ve V224 PostgreSQL migration doğrulandı; Docker 2.18.0.
- **Sıradaki:** Faz 5 — Kalite Yönetimi + Bakım Yönetimi + PLM.

### Faz 3 / v2.17.0 — Dijital İmza + Uçtan Uca Belge Akışı (tamamlandı, v2.17.0)

- **Dijital İmza:** Belge Arşivi belgesine bağlı imza zarfları (`imza` şeması; `IMZA_READ/WRITE`), sıralı katılımcılar, taslak→gönder→tamamlandı/iptal/reddedildi akışı, token'lı public imza uçları (`/api/imzalar/public/**`) ve kabuksuz `/imza/:token` sayfası; canvas imza (PNG/JPEG, 5 KB–1 MB, sihirli bayt), KVKK onayı, IP/zaman/SHA-256 hash ve dosya saklama; `/imzalar` yönetim ekranı. Dahili imza akışı; nitelikli e-imza sağlayıcısı adaptörle bağlanacak.
- **Belge Akışı:** Arşiv görsellerinde AI OCR (`POST /api/arsiv/belgeler/{id}/ocr`, `arsiv.belge_ocr`), OCR'dan `MASRAF` veya `ALIS/TASLAK` `FATURA` taslağı oluşturma (MasrafService/FaturaService + belge bağlantısı), `POST /api/arsiv/eposta-eki` ile e-posta eki arşivleme (`kaynak=EPOSTA`, gönderen/konu); Belge Detay'da OCR sekmesi, e-posta kaynağı ve "İmzaya Gönder".
- **Doğrulama:** hedefli backend testleri (OCR/imza H2 10 + güvenlik 8 + arşiv regresyonu) geçti; frontend **465 dosya / 4810 test**; Cypress `imzalar` 3/3 + `a11y-smoke` 13/13 + `navigation` 16/16; Lighthouse `/imzalar` 100/100/100/100; canlı E2E (e-posta eki → arşiv, OCR ucu, zarf→public imza→TAMAMLANDI+hash); V223 PostgreSQL'de; Docker 2.17.0.
- **Sıradaki:** Faz 4 — Teknik Servis İş Emirleri + Satınalma RFQ / tedarikçi karşılaştırma / çerçeve anlaşma / 3’lü eşleştirme.

### Faz 2 / v2.16.0 — Abonelik Yönetimi + Pazarlama Stüdyosu & Otomasyon (tamamlandı, v2.16.0)

- **Abonelik Yönetimi:** Plan CRUD (periyot/KDV/para birimi), abonelik sözleşmeleri (`ABN-YYYY-NNNNNN`), duraklat/devam/iptal, mevcut FaturaService ile gerçek SATIŞ faturası üretimi + dönem ilerletme, `abonelik_fatura`/olay geçmişi, MRR/yıllık gelir/yaklaşan 30 gün özeti, ShedLock'lu otomatik yenileme zamanlayıcısı; `/abonelikler` ekranı.
- **Pazarlama:** EPOSTA/SMS şablonları, segmentler (bakiye/il/etiket) + alıcı çözümleme, KVKK/İYS izin yönetimi (onay + İYS onayı + abonelikten çıkma), kampanya oluşturma/planlama/gönderme, alıcı snapshot, değişken değiştirme, e-posta açılma pikseli + tıklama yönlendirmesi + abonelikten çıkma bağlantısı, public takip uçları, sağlayıcı yokken açık `HATA` (sahte başarı yok), `YENI_CARI` / `VADESI_GECEN_FATURA` otomasyonları + tekrar koruması + geçmiş, ShedLock'lu kampanya/otomasyon zamanlayıcısı; `/pazarlama` ekranı ve PAZARLAMA grubu.
- **Altyapı:** V222 migration (`abonelik`, `pazarlama` şemaları, `ABONELIK_READ/WRITE`, `PAZARLAMA_READ/WRITE`, grant'ler), `EmailService.epostaHtmlGonder`, `SeriNoServisi.abonelikNoUret`, public takip uçlarında `permitAll` + CSRF muafiyeti.
- **Doğrulama:** backend `mvn -B test` **2974 test**; frontend **461 dosya / 4788 test**; bundle **154,5/21,7 KB gzip**; Cypress `pazarlama` 4/4 + `navigation` 16/16 + `a11y-smoke` 11/11; Lighthouse `/abonelikler` ve `/pazarlama` **100/100/100/100**; canlı uçtan uca (plan→abonelik→fatura, kampanya HATA mesajları, otomasyon) ve V222 PostgreSQL migration doğrulandı; Docker 2.16.0.
- **Sıradaki:** Faz 3 — Dijital İmza + Uçtan Uca Belge Akışı.

### Faz 0 + Faz 1 / v2.15.0 — Platform temeli + Destek paketi (tamamlandı, v2.15.0)

- **Platform:** yeni `DESTEK_*`, `BILGI_*`, `CANLI_DESTEK_*` yetkileri; token/widget anahtarlı public portallar için `permitAll` + CSRF muafiyeti; `/api/entegrasyon/durum` üzerinde e-posta/e-imza/e-belge/VoIP hazırlık bayrakları (sağlayıcı yokken `false`, sahte başarı yok); atomik `DST-YYYY-NNNNNN` talep numarası; ShedLock'lu SLA zamanlayıcısı.
- **Yardım Masası (`/destek`):** talep yaşam döngüsü, öncelik/kategori/kanal/etiket, SLA politikaları ve gecikme rozetleri, ajan ataması, mesaj kronolojisi + iç not, hazır yanıtlar, müşteri portal linki (`/destek/talep/:token`, iç notlar gizli), bildirimler.
- **Bilgi Bankası (`/bilgi-bankasi`):** Markdown makale/revizyon geçmişi, TASLAK/YAYINDA/ARSIV, kategori/etiket/arama, arşivleme, güvenli bağımlılıksız render.
- **Canlı Destek:** widget ayarı/anahtar yenileme, KVKK onaylı public oturum, ziyaretçi–ajan mesajlaşması (polling), `/canli-destek` sayfası ve `canli-destek-widget.js`.
- **Doğrulama:** backend `mvn -B test` **2957 test**; frontend **458 dosya / 4776 test**; bundle **154,2/21,7 KB gzip**; Cypress `destek` + `navigation` + `a11y-smoke` **28/28**; Lighthouse `/destek` ve `/bilgi-bankasi` **100/100/100/100**; canlı uçtan uca akışlar ve V221 PostgreSQL migration doğrulandı; Docker 2.15.0.
- **Sıradaki:** Faz 2 — Abonelik Yönetimi + E-posta/SMS Kampanya Stüdyosu & Pazarlama Otomasyonu.

### Yama / v2.14.3 — Bildirim paneli zile bağlı popover (tamamlandı, v2.14.3)

- Panel viewport'a sabit `left: 245px; bottom: 70px` yerine zilin 10px üstünde, zile bağlı yukarı açılan popover: `konumHesapla()` zil/sidebar rect'lerinden `--panel-left`, `--panel-bottom`, `--panel-max-h`, `--panel-ok-x` üretir; resize'da güncellenir, açılış öncesi hesaplanır.
- 360px genişlik, `--radius-panel`, saç teli kenarlık, `--elev-3` gölge, zile bakan `.panel-ok` çentiği; başlıkta okunmamış sayacı; boş durumda 44×44 yumuşak zeminli ikon; `translateY(6px) scale(.98)` 200ms ease-out giriş (reduced-motion kapalı).
- Başlık ve alt satır sabit, yalnız `.panel-kaydir` kayar; 2.14.2 buton düzeltmeleri korunur.
- Doğrulama: **453 dosya / 4756 test**, Cypress dashboard 22/22 + a11y-smoke 9/9 + navigation 16/16, bundle 153,6/21,7 KB gzip, Docker 2.14.3; 1440/1920/1280/390 ölçümlerinde panel.bottom = bell.top − 10 (±2), panel.left = 12px.

### Yama / v2.14.2 — Bildirim paneli buton düzeltmesi (tamamlandı, v2.14.2)

- Zil ikon butonu stilleri `> .p-button` ile yalnızca tetikleyiciye daraltıldı; panel içindeki "Tüm bildirim ayarları" butonu 28×28px'e sıkışıp etiketi kesiliyordu. Panel başlık ikon butonları 30×30px (dokunmatik 44×44px), alt metin butonu otomatik genişlik + `nowrap` etiketle tek satırda tam; `@layer app` içinde özgül kurallarla genel `!important` dolgu ezildi.
- Regresyon: CSS kapsam kaynak testleri + boş listede alt buton testi (toplam **453 dosya / 4755 test**), Cypress a11y-smoke 9/9 + navigation 16/16, bundle 153,6/21,7 KB gzip, Docker 2.14.2.

### Yama / v2.14.1 — Kokpit boşluk sıkılaştırma (tamamlandı, v2.14.1)

- Bölüm gap 28→20px, kokpit kart dolgusu 20/24→16px (ferah/mobil hariç); KPI min yükseklik 112→82px; hero kolonları 366/324→315/312; Bugün sağ kartı sol kartla eşitlenir (`align-items: stretch`, buton altta); grafik min-height 184→160 ve yükseklik 196→176px; nakit grafiği 240→210px. 1440'da `docH` 2850→2703, 0 taşma/kırpma.
- Doğrulama: 453 dosya / 4751 Vitest, Cypress dashboard 21/21, bundle 153,5/21,7 KB gzip, Docker 2.14.1.

### Majör / v2.14.0 — Kokpit 2.0 görsel revizyonu + Tailwind 4 & shadcn-vue 2.9 (tamamlandı, v2.14.0)

- **Sanat yönü & yüzey:** Sıcak kırık beyaz kanvas (`#f5f4f0`), derin grafit koyu tema (`#0e1014`), saç teli çizgiler, tek radius ölçeği, gölgesiz kart yüzeyleri; petrol aksan yalnız CTA/aktif/grafik odağı; sidebar seçili öğe sakin aksan zemini.
- **Kompozisyon:** 8/12 "Finansal Nabız" (44–52px Dönem Cirosu + sağda mikro trend + saç teli ayırıcılı Kâr Marjı/Alacak/Verecek) + 4/12 aksiyon merkezi (tek solid CTA Tahsilat, onaylar önde); 8/12 nakit projeksiyonu + 4/12 sakin döviz kur listesi; Bugün `align-items:start`; Analiz 12 kolon bento (4+8 / 8+4; 8'e açılınca 4+8 / 4+8 / 6+6); alt çizgili detay sekmeleri; 28px sayfa başlığı, 15–16px kart başlığı, 13–14px gövde; sabit sparkline serileri çizilmez; Kategori Kârlılığı başlığı tek satır + özet başlık altında; metin düğmeleri gölgesiz.
- **Grafik sistemi:** Kesikli yatay grid, 2px çizgi, hafif alan dolgusu, yuvarlatılmış barlar, token tabanlı grafik paleti, taşmayan tooltip/clamp son etiket; Nakit Projeksiyonu eksen/sağ kenar düzeltmeleri, kısa karar satırı; Donut/Gauge/YatayBar/MikroGrafik ortak dil.
- **Hareket & a11y:** 220ms ease-out stagger giriş (reduced-motion kapalı), odak halkaları, klavye sekmeleri, 32/44px hedefler, h1→h2→h3, tüm `data-test` sözleşmeleri korundu.
- **Altyapı:** Tailwind 3.4.17 → 4.3.5 (`@tailwindcss/vite`, `tw-animate-css`; `tailwindcss-animate`, PostCSS/Autoprefixer kaldırıldı), CSS-first `@theme inline` + `--sh-*` tokenları, `[data-theme='dark']` varyantı, `main.css` katman sırası; shadcn-vue CLI 2.9.0 ile `tabs`, `alert`, `empty` (v4 uyumlu); Vue 3.5.48; Vite 6.4.6 korundu.
- **Doğrulama:** frontend **453 dosya / 4751 test**; build + bundle **153,5/21,7 KB gzip**; Cypress dashboard 21/21, a11y-smoke 9/9, navigation 16/16; Lighthouse **100/100/100/100** (CLS 0.009); 1440/1920/390 + açık/koyu 0 taşma/0 kırpma; Docker 2.14.0.

### Majör / v2.13.0 — Anasayfa (kokpit) masaüstü revizyonu + shadcn-vue (tamamlandı, v2.13.0)

- **Yerleşim & hiyerarşi:** Karar bandı → Finans bandı → **Bugün** (Son İşlemler + Bekleyen İşler) → **Analiz** (4 varsayılan grafik + "Tüm grafikler (N)" toggle) → Detay sekmeleri; Yönetici İçgörüleri kaldırıldı. 1440×900 `docH` 3470 → ~2800px; varsayılan PanelKart 13 → 9.
- **Dönem koherens:** `/api/dashboard/grafikler?donem=` (BU_AY/GECEN_AY/BU_CEYREK/BU_YIL) ile kategori kârlılığı, ödeme yöntemi, en çok satanlar, kategori satışları döneme göre; frontend paralel yenileme + stale-response koruması + dönem/rolling etiketler.
- **Tipografi & a11y:** Kokpit gövdesi 13–14px, ikincil KPI 20px; 32px hedefler (dokunmatik 44px); kârlılık satırları `router-link`; h1→h2→h3; 1440 kırpmaları giderildi (Döviz 2×2, tek TCMB, başlık sarma); tek solid CTA Tahsilat.
- **shadcn-vue & Tailwind/Vue:** Vue 3.5.45 + Tailwind 3.4.17 uyumlu `new-york` kurulum; `components.json`, `@` alias, `--sh-*` semantik RGB tokenları, `cn()`, `tailwindcss-animate`, `reka-ui`; `src/components/ui/` (Button, Card, Badge, ToggleGroup/Toggle, Skeleton, Progress, Tooltip, Separator); PanelKart Card kompozisyonu; otomatik bileşen taramasında `ui/**` hariç tutuldu.
- **P2 cila:** KPI iskeleti ~158px + odaklı ızgara; yenileme hatası toast + bayat işareti; grafik renk sözlüğü ve gradyan temizliği; etiket ayrımı; detay sekmeleri `v-if` + KeepAlive; koşullu bileşenler `defineAsyncComponent`; 3 composable (`useKokpitParaBirimi/Sekmeleri/DisariAktarim`); "Düzenle" tetikleyicisi; boş dönem mikro-metni/`aria-busy`.
- **Doğrulama:** Backend `mvn -B test` **2933**; frontend **453 dosya / 4750 test**; build + bundle **153,1/19,5 KB gzip**; Cypress dashboard 21/21, a11y-smoke 9/9, navigation 16/16; Lighthouse **100/100/100/100** (CLS 0.003); 1440/1920/390 + açık/koyu 0 taşma/0 kırpma/0 kontrast ihlali; Docker 2.13.0.

### Yama / v2.12.3 — Güvenlik sertleştirmesi (tamamlandı, v2.12.3)

- **Sır sızıntısı kapatma:** `.gitleaks.toml` içinde açık kalan canlı `JWT_SECRET` yenilendi; secret literal'leri ve dosya yol muafiyeti kaldırıldı; diğer `.env` sırları geçmişte 0 eşleşme.
- **Oturum:** `aktifOturumMu` fail-closed (kayıtlı aktif jti zorunlu); `LoginResponse.token` `@JsonIgnore` ile yanıttan çıkarıldı; JWT yalnız HttpOnly + Secure + SameSite=Strict cookie.
- **CSRF:** `XSRF-TOKEN` çerezi + `X-XSRF-TOKEN` başlığı; Bearer/PAT muafiyeti; Axios `withXSRFToken`; `CsrfSecurityTest` 4 test.
- **Ağ/başlık:** Traefik yerel router'ları yalnız `APP_DOMAIN=localhost`; prod'da koşulsuz HTTP→HTTPS; Traefik CORS kaldırıldı (tek kaynak Spring); `X-XSS-Protection` tutarlı; CSP `img-src` daraltıldı.
- **Prod/doğrulama:** Springdoc prod kapalı, stacktrace/mesaj yok, devtools `provided`; upload limitleri 50/55 MB + nginx 56m; `GirisSirketRequest`/`SirketDegistirRequest` DTO doğrulaması; şifre sıfırlama e-postası HTML escape.
- **Doğrulama:** `mvn -B test` **2931 test**; Vitest **453 dosya / 4729 test**; canlı `/api/durum` 2.12.3, CSRF'siz mutasyon 401/403 / token'lı giriş-çıkış 200-204, eski anahtarla sahte token 401, CORS izinli 200 / izinsiz 403, güvenlik başlıkları doğrulandı. Ayrıntılı rapor: `docs/GUVENLIK-RAPORU-2026-12-27.md`.
- **Açık öneriler:** demo `admin/admin123` üretime taşınmamalı; CSP `unsafe-eval` kaldırılmalı; kalan `Map` body DTO'ları, 2FA secret şifreleme, Grafana parolası, dev npm audit bulguları, Spring Boot 4 geçişi.

### Yama / v2.12.2 — Ayarlar ekranı masaüstü revizyonu (tamamlandı, v2.12.2)

- **Yapı:** Sticky sol nav (kendi iç kaydırması, tek satır Yönetim linkleri); 1440×900'de sayfa 1565px → 900px. Kart ızgarası varsayılan tek sütun; Güvenlik/Entegrasyonlar/Yazdırma `--ikili` auto-fit; kart gerdirme yok; Profil tam genişlik form (427/480px), Şifre Değiştir şeridi, Marka iki sütun, Bildirimler 2 sütun; `.hesap-ayarlari` max 1320px; 1199px altında ray yerine bölüm seçici.
- **Kaydetme/guard:** `config/ayarlar.js` kayıt türü (toplu/anında/otomatik/kart içi) + bölüme özel üst not; pasif Kaydet outlined/secondary; kalıcı "Kaydedildi" durumu; kirli veri işaretleri + sayfa çıkış onayı (`onBeforeRouteLeave`/`beforeunload`).
- **Hiyerarşi & cila:** Bölüm başına tek birincil CTA; h1 20 / h2 17 / h3 14; Genel Bakış Profil şeridi + 2×2 (1920'de 520px) + AI durumu; AI key satırı, fiş segmentleri, sayaç rezervi (112/184px); masaüstü 36px / dokunmatik 44px buton; form yazısı 14px; async `FisYazdirmaAyarlari`/`PasskeyYonetimi`/`IpWhitelistAyarlari` (HesapAyarlari chunk ~70,8 → ~55,9 kB); bölüm `document.title`; ikinci Sistem Merkezi köprüsü kaldırıldı.
- **Sürüm kaynağı:** `/api/durum` ve `app.version` `pom.xml` sürümünden gelir (`@project.version@`); compose'daki sabit `APP_SURUM` (2.7.0) ve properties varsayılanları (2.5.0) kaldırıldı.
- **Doğrulama:** Vitest **453 dosya / 4729 test**; tam Cypress **35 spec / 266 test**; Lighthouse navigation (desktop) **100/100/100/100** (CLS 0.003); 1440/1920/1280/1024/390 + açık/koyu; bundle **151,9 KB JS / 17,8 KB CSS gzip**.

### Yama / v2.12.1 — Son kullanıcı deneyimi cilası (tamamlandı, v2.12.1)

- **Anasayfa/onboarding:** Veri dolu sistemde yanlış "boş sistem" onboarding'i kapatıldı; onboarding adımları ve hızlı işlemler rota izinlerine göre filtrelendi; çevrimdışı "Tekrar Bağlan" butonu düzeltildi.
- **Arama/kabuk:** QuickSearch durum yarışları, Ctrl+K tek sahipliği, sessiz/izinli arama kaynakları; sidebar rozet yoklamalarında toast spam'i ve arka plan istekleri; mobil çekmece odak/Escape/aria ve 44px dokunma hedefleri; bildirim zili klavye/odak.
- **Fatura & hata durumları:** Fatura formu açılış odak kayması, mobil birincil kaydet barı, oturum sayacı çakışması; fatura detayı mobil tablo kaydırma; Faturalar mobil boş/hata durumları; Teklifler/İadeler/StokSayım/Stoklar/Banka Mutabakat'ta hata + retry.
- **Erişilebilirlik & i18n:** Breadcrumb sadeleştirme + a11y; eksik durum enumları TR/EN; kritik form `label for/id`; 106 dosyada metin/ikon `--accent-text` kontrastı; KPI semantik tonlar; TR/EN sayı-yüzde-para biçimi.
- **Performans:** `FaturaTasarimModal` ve Sistem Merkezi sekmeleri tembel yüklendi (Sistem Merkezi route chunk ~167 kB → ~7 kB).
- **Doğrulama:** Vitest **453 dosya / 4703 test**; tam Cypress **35 spec / 266 test**; açık/koyu tema Lighthouse **100/100/100/100**; 390px taşma 0; Docker 2.12.1 healthy.

### Majör / v2.12.0 — İstisna Yönetim Merkezi (tamamlandı, v2.12.0)

- **Kural motoru:** 9 varsayılan kural — negatif stok, kredi limiti aşımı, sipariş hazırlık gecikmesi, tedarik teslimat gecikmesi, kasa-banka uyuşmazlığı, yüksek iskonto, senkronizasyon hatası, kasa sayım farkı, müşteri teslimat gecikmesi; her kural için koşul, önem, SLA, ilk sorumlu rol ve çözüm adımı şablonu.
- **Vaka yönetimi:** Otomatik/manuel vakalar, tekrar birleştirme, durum makinesi, rol kuyruğundan üstlenme/atama, zorunlu adım kontrolü, kanıt, zaman çizelgesi, yorum, yeniden açma ve SLA uzatma.
- **SLA & eskalasyon:** 4 kademeli "Standart" politika (sahipsiz, %75, %100, +4 saat); kullanıcı/rol hedefli, uygulama/e-posta/push kanallı, idempotent eskalasyon; özel politika CRUD.
- **Olay köprüleri:** Kredi limiti (sipariş projeksiyonu, fatura engelleme/onaylı aşım), yüksek iskonto, teslimat gecikmesi ve entegrasyon hataları doğrudan istisna üretir; tekrarlar tek vakada birleşir; senkron başarısında otomatik kapanır.
- **Frontend:** `/istisnalar` ve `/istisnalar/:id`; 9 KPI, kapsam sekmeleri, filtre/sıralama/sayfalama, kuyruk + detay + aksiyonlar; Kurallar ve Eskalasyon yapılandırma sekmeleri; manuel istisna dialogu; Anomaliler köprüsü; sipariş/satınalma söz tarihi alanları; tr/en split i18n.
- **Ayarlar sadeleştirmesi & güvenlik:** Ayarlar > Yönetim'de tek Sistem Merkezi bağlantısı; `/yedekler`/`/sistem-durum` redirect; query senkronu; QuickSearch/dashboard düzeltmeleri. Backend pinleri (Tomcat 10.1.62, Guava 33.7.2, Snappy 1.1.10.9, async-http-client 3.0.14) ve frontend yükseltmeleri (Axios 1.23.0, vue-i18n 11.6.0); Trivy backend/frontend 0, Gitleaks 965 commit 0, `npm audit --omit=dev` 0; Spring 6.2.19 için gerekçeli geçici `.trivyignore` muafiyetleri.
- **Doğrulama:** `IstisnaYonetimiH2EntegrasyonTest` 8 test; tam Cypress **35 spec / 265 test**; V219+V220 canlı PostgreSQL'de uygulandı; backend/frontend 2.12.0 Docker healthy; Lighthouse 100/100/100/100; 390px taşma 0.

### Majör / v2.11.0 — Sistem Merkezi (tamamlandı, v2.11.0)

- **Audit Explorer:** Hibernate event listener ile alan bazlı eski/yeni değer yakalama, correlationId işlem izi, kayıt geçmişi, cari bakiye kaynak zinciri, gelişmiş filtreler, CSV, SHA-256 hash zinciri ve tamper doğrulama.
- **Oturum / cihaz / IP:** Kalıcı oturum geçmişi, cihaz envanteri ve engelleme, `X-Device-Id` başlığı, API erişim günlüğü ve IP geçmişi.
- **Yetki simülasyonu:** Kullanıcı/rol bazlı etkin yetki matrisi (salt okunur).
- **İşlem onayı:** Politika tabanlı kritik işlem onayı; çok kullanıcılı/çok adımlı onay, maker-checker, payload hash doğrulaması, süre aşımı.
- **Şüpheli işlem uyarıları:** Varsayılan risk kuralları, tarama, uyarı inceleme/çözüm akışı.
- **Sistem sağlığı:** CPU/RAM/disk/DB havuzu/Redis/RabbitMQ, hata oranı, snapshot ve trend.
- **Hata Merkezi:** Backend + frontend hata gruplama, tekrar sayısı, stacktrace, durum/atama/çözüm notu ve Audit izi bağlantısı.
- **Yedekleme Merkezi:** Yedek/restore/tatbikat/doğrulama geçmişi, şifre + gerekçeli restore, platform yöneticisi kontrolü.
- **Güncelleme geçmişi:** Sürüm, commit, migration özeti ile otomatik dağıtım kaydı ve zaman çizelgesi.
- **Frontend:** `/sistem` 12 sekmeli merkez; `/denetim` yönlendirmesi; cihaz kimliği ve global hata raporlama; tr/en split `sistem.json`.
- **Doğrulama:** `SistemMerkeziH2EntegrasyonTest` 6 test; V217+V218 canlı PostgreSQL'de uygulandı; backend/frontend 2.11.0 Docker healthy; 1440/390 taşma 0; Lighthouse 100/100/100/100.

### Majör / v2.10.0 — Belge Arşivi (tamamlandı, v2.10.0)

- **Merkezi arşiv:** `sistem.belge` genişletildi + `arsiv` şeması (klasör, etiket, sürüm, bağlantı, izin, not, onay, indirme, bütünlük, hatırlatma, metin). Mevcut belgeler v1 sürüm/Genel klasör/bağlantı olarak taşındı; `/api/belgeler` korundu.
- **Klasör/etiket ve erişim:** Hiyerarşik klasör ağacı, Genel klasör şirket geneline açık, yeni klasörler özel; kullanıcı/rol/departman bazlı `OKUMA/YAZMA/ONAY/YONETIM` + `YASAK` ACL'leri, belge seviyesi istisna, tenant izolasyonu.
- **Sürüm ve dosya:** Değişmez sürüm geçmişi, yeni sürüm yükleme, eski sürümü geri yükleme, yetkili PDF/resim önizleme, 50 MB sınırı ve magic-byte doğrulaması.
- **Çok kademeli onay:** Sıralı çoklu onaylayıcı, maker-checker (kendi/yükleyen onaylayamaz), gerekçeli red, `OnayKarar` (`BELGE_ONAY`) denetim kaydı, `/api/arsiv/onaylar`.
- **Arama ve notlar:** Dosya adı, arşiv no, açıklama, etiket ve dijital PDF metin katmanında arama; dahili notlar için yetkiye göre maskeleme.
- **Son kullanma/sözleşme hatırlatmaları:** Gün listesi bazlı ShedLock'lu günlük iş, mükerrer engeli, bildirim; yaklaşanlar ve özet KPI.
- **İndirme geçmişi ve bütünlük:** Önizleme/indirme logu; SHA-256 manuel + periyodik doğrulama, uyuşmazlıkta ADMIN bildirimi ve indirme engeli.
- **Otomatik ilişkilendirme:** Fatura/teklif/sipariş/irsaliye numarası, VKN/TCKN, IBAN ve müşteri adı eşleşmeleri `ONERI` olarak; onay/red; Cari 360'ta doğrudan+dolaylı belgeler.
- **Frontend:** `/belgeler` + `/arsiv` kapsamlı arşiv merkezi, yükleme ve detay dialogları, sürüm/onay/izin/not/geçmiş/bütünlük panelleri, Cari 360 “Belgeler” sekmesi; tr/en split i18n (`arsiv.json`); 36 yeni Vitest testi.
- **Doğrulama:** `BelgeArsiviH2EntegrasyonTest` 6 test; V215+V216 canlı PostgreSQL'de uygulandı; backend/frontend 2.10.0 Docker healthy; 1440/390 taşma 0; Lighthouse 100/100/100/100.

### Majör / v2.9.0 — Çalışma Yönetimi (tamamlandı, v2.9.0)

- **Görev çekirdeği:** Görev oluşturma, alt görevler, checklist/kontrol maddeleri, otomatik ilerleme yüzdesi, öncelik, başlangıç/son teslim, görünürlük, görev yorumları, dosya ekleri, görev geçmişi; mevcut `proje.gorev` ve `ajanda_gorev` korunur.
- **Atama ve bağımlılık:** Bir sorumlu + çoklu ek atanan/izleyici, departman yöneticisi/ADMIN/`CALISMA_ASSIGN` atama yetkisi; görev bağımlılıkları, döngü engeli ve bağımlı görev tamamlanmadan başlama/tamamlama engeli.
- **Onay:** `onayGerekli` görevlerde maker-checker tamamlama onayı, gerekçeli red, kendi görevini onaylama engeli, `OnayKarar` (`GOREV_TAMAMLAMA`) denetim kaydı ve `/api/calisma/onaylar` kuyruğu.
- **Görünümler:** Özet panosu, filtreli liste, 5 kolonlu Kanban, aylık takvim, hafif CSS/SVG Gantt, personel iş yükü, dönem bazlı tamamlama performansı ve departman yönetimi.
- **Tekrarlayan görevler:** Günlük/haftalık/aylık/yıllık/iş günü kuralları, ShedLock'lu günlük üretim ve teslim/gecikme hatırlatmaları.
- **Sohbet entegrasyonu:** Mesajdan çalışma görevi oluşturma, göreve bağlı sohbet odası (`GOREV` bağlam türü), atama/yorum/onay/bağımlılık bildirimleri.
- **Örnek akış:** Depo müdürü “12 sipariş hazırlama” ana görevi + 12 alt görev açar, personele atar; tamamlanan alt görevlerle ilerleme `1/12 = %8` olarak müdür ekranına yansır; onaylı görev müdür onayıyla tamamlanır.
- **Frontend:** `/calisma` 9 sekmeli merkez, görev oluşturma/detay dialog ve çekmecesi, Sohbet’ten görev oluşturma aksiyonu; tr/en split i18n; 13 yeni Vitest testi.
- **Doğrulama:** `mvn -B clean verify` — **2907 test**, 0 hata, 1 atlama; yeni `CalismaYonetimiH2EntegrasyonTest` 8 test. V213 + V214 canlı PostgreSQL'de uygulandı; backend/frontend 2.9.0 Docker healthy; 1440/390 taşma 0; Lighthouse 100/100/100/100; frontend **422 dosya / 4451 test**, bundle **139,5 KB JS / 17,7 KB CSS gzip**.

### Majör / v2.8.0 — Finans Zekâsı (tamamlandı, v2.8.0)

- **Nakit akışı motoru:** Kasa + operasyonel banka defteri üzerinden günlük pozisyon; 7/30/90 günlük `BAZ/IYIMSER/KOTUMSER` senaryolu projeksiyon; kaynak açıklamaları, en düşük bakiye, açık gün sayısı ve kategori toplamları; fatura/taksit/çek-senet/POS/bütçe/plan kaynaklarında çift sayım koruması.
- **Tahsilat riski:** Açıklanabilir 0-100 müşteri tahsilat skoru, `DUSUK/ORTA/YUKSEK/KRITIK` risk sınıfı, yaşlandırma kovaları, ortalama/en uzun gecikme, DSO ve 90 günlük satış performansı.
- **Banka operasyonları:** İki taraflı onaylı banka transferi (toplam nakit değişmez, iptal/red akışı), CSV/XLSX/OFX/MT940 ekstre içe aktarma; ekstre satırları `kaynak=EKSTRE` ile defterden ayrılır ve nakit defterinde ikinci kez sayılmaz; güven skorlu eşleştirme korunur.
- **POS komisyon ve valör:** Kart markası/taksit/POS-banka bazlı `pos_komisyon_kurali`, brüt tutar → komisyon → net banka alacağı, valör günü/tarihi; `PosTerminali.komisyonOrani` varsayılanı korunur.
- **Bütçe:** Mevcut aylık `Butce` tahakkuk bütçesi korunur; `nakit_yayilim_gunu` ile nakit yayılımı ve bütçe-gerçekleşen nakit gelir/gider, sapma, gerçekleşme yüzdesi raporu.
- **Kredi limiti:** Limit aşımı talebi ve maker-checker onay akışı (`kredi_limiti_istek`), aşım tutarı hesabı ve `OnayKarar` denetim kaydı.
- **Frontend:** `/finans-zekasi` ekranı (pozisyon, projeksiyon, risk, transfer, POS, plan kalemleri, bütçe, kredi limiti, mutabakat özeti); tr/en i18n; navigasyon ve mevcut finans ekranları bağlantıları.
- **Doğrulama:** `mvn -B clean verify` — **2899 test**, 0 hata, 1 atlama, JaCoCo kapıları geçildi; yeni `FinansZekasiEntegrasyonH2Test` 8 H2 testi. V212 canlı PostgreSQL'de uygulandı; Docker `backend`/`frontend` 2.8.0 healthy; `/finans-zekasi` canlıda açık/koyu tema, 1440 ve 390px taşma 0; Lighthouse 100/100/100/100. Frontend: `lint`, `i18n:strict`, `design:check`, `test` (**419 dosya / 4438 test**), `build`, `bundle:check` (**139,3 KB JS / 17,7 KB CSS gzip**) temiz.

### Majör / v2.7.0 — Stok Zekâsı (tamamlandı, v2.7.0)

- **Ürün uyumluluk & alternatif:** MDF → çoklu PVC bant uyumluluk ilişkileri, çift yönlü alternatif ürün ilişkileri, öncelik sırası ve ürün kartından yönetim.
- **Rulo ve parçalı stok:** Baz birim metre, değişken rulo uzunluğu, `olcum_hassasiyeti` ve `bolunebilir`; 100 m rulodan 35 m satışta 65 m kalan takibi, FEFO tüketimi, lokasyon ve maliyet senkronu, aşım/negatif stok engeli.
- **Depo lokasyonu:** Koridor/raf/bölme + barkodlu çoklu lokasyon, lokasyon bazlı stok ve lokasyon CRUD.
- **Akıllı sipariş hazırlama:** Sipariş toplama görevleri, rulo bazlı otomatik bölme/rezervasyon, kullanılabilir stok kontrolü, barkodla hatalı ürün/rulo engeli, kalem bazlı toplama ve eksik toplamada zorunlu fark nedeni; sipariş durumuna yansıma; fiziksel stok düşümü belge akışında.
- **Sayım oturumları:** Frizli snapshot, barkodla sayma, fark hesabı, sayılmayan satırı stok etkilemeden kapatma, tek seferlik düzeltme.
- **Analitik:** Stok yaşlandırma, birleşik hareket geçmişi, stok zekâsı özeti; mevcut stok devir ve akıllı sipariş önerisi modülleriyle entegrasyon.
- **Testler/doğrulama:** Backend **2891 test**; frontend **417 dosya / 4423 test**; ilk yük bundle **139,2 KB JS / 17,7 KB CSS gzip**; tüm Stok Zekâsı sekmeleri 1440 ve 390 açık/koyu taşma 0; Lighthouse (desktop) Accessibility/Best Practices/SEO/Agentic Browsing **100/100/100/100**; V211 canlı PostgreSQL’de doğrulandı; Docker 2.7.0 healthy.
- Hedef kurulum: 8GB RAM VPS / 10 kullanıcı / ~5000 işlem-gün; backend bellek tavanı `BACKEND_MEM_LIMIT` (öneri 2g, min 1.5g).
- Aşağıdaki epikler tarihsel kayıttır; tamamlanan kalemler işaretlidir.

### Majör / v2.6.0 — CRM Müşteri Zekâsı ve Aksiyon Merkezi (tamamlandı, v2.6.0)

- **Müşteri zekâsı motoru:** Kişisel alışveriş ritmi (medyan aralık/gecikme oranı), RFM benzeri açıklanabilir segmentler, gerçekleşen brüt kâr LTV + 12 ay tahmini, maliyet verisi tamlık uyarısı, dönem kârlılığı, temsilci performansı ve tutar bazlı teklif dönüşüm analitiği.
- **Risk sinyali → görev:** Yalnız `YUKSEK` riskte otomatik görev + bildirim (temsilci yoksa ADMIN fallback); `ORTA` listede kalır; mükerrer sinyal/görev engeli, 14 gün cooldown, yeniden alışverişte otomatik kapanış ve görev tamamlama.
- **Operasyon:** Müşteri profili (yıl olmadan doğum günü/ayı), özel günler ve iç hatırlatıcı görevleri, cari özel fiyat geçmişi, ziyaret takvimi, SLA’lı şikâyet yönetimi, NPS/CSAT anket şablonları ve tek kullanımlık public anket linki (`/anket/:token`).
- **Ürün önerileri:** Birlikte alınan ürünler (çift yönlü), tekrar alım periyodu ve popüler ürün cold-start; gecelik ShedLock’lu `CrmZekaScheduler`.
- **Veri/migration:** `V210__crm_musteri_zekasi.sql`; 11 yeni CRM tablosu, teklif dönüşüm alanları, ajanda görev kaynak bağı ve mevcut cari fiyatlarından geçmiş backfill’i (expand-only).
- **Frontend:** `/crm-zekasi` 9 sekmeli analiz merkezi, Müşteri 360 paneli, CRM/Cari Hesaplar bağlantıları, kabuksuz public anket sayfası; tr/en i18n.
- **Testler/doğrulama:** Backend **2886 test** (13 yeni CRM H2 entegrasyon + 2 güvenlik testi), frontend **416 dosya / 4380 test**; bundle **139,1 KB JS / 17,7 KB CSS gzip**; V210 canlı PostgreSQL’de uygulandı; canlı API + gerçek tarayıcı public anket akışı çalıştı; 1440/390 açık-koyu taşma 0; Lighthouse 100/100/100/100.

### Majör / v2.5.0 — Ekip Sohbeti Genişletmesi (tamamlandı, v2.5.0)

- **Konuya bağlı sohbet:** Fatura, cari hesap (müşteri), sipariş, teklif ve irsaliye kayıtlarına bağlı kanallar; ilgili detay ekranlarından “Sohbeti Aç” girişi; modül okuma yetkisi ve kiracı doğrulaması.
- **Departman kanalları:** Şirket başına Satış/Muhasebe/Depo/Yönetim kanalları; kullanıcı `departman` alanına göre otomatik üyelik ve yöneticilerin tüm kanallara erişimi.
- **Duyuru modu ve sabitleme:** Yalnızca yetkililerin yazabildiği duyuru kanalları; oda başına en fazla 10 sabit mesaj, canlı sabitleme olayı ve sabit çubuğu.
- **Okundu bilgisi:** Mevcut `son_okuma` / `son_okunan_id` verisiyle mesaj başına okuyan sayısı ve okuyan listesi; canlı okundu yayını; genel sohbet ve oda desteği.
- **Mesajdan görev/hatırlatıcı:** Mesaj aksiyonlarıyla `AjandaGorev` ve `AjandaHatirlatici` oluşturma; sohbet kanalında görev durumu takibi ve atanan kişi için hızlı tamamlama; mevcut 5 dakikalık hatırlatıcı zamanlayıcısı ve bildirimleri kullanılır.
- **İç not, arama, sesli mesaj ve dosya merkezi:** İç not işaretli mesajlar; erişilebilir kapsamda gelişmiş mesaj arama; 60 sn/5 MB sınırlı sesli mesaj kaydı/oynatma; dosya meta verisi, arşivleme, tür/tarih/oda filtreleri.
- **Veri/migration:** `V209__sohbet_genisletme.sql`; mevcut sohbet mesajları/odaları korunur, eski dosyalar dosya merkezine geriye dönük doldurulur; yeni STOMP olayları JWT kanal doğrulamasına eklenir.
- **Testler:** Backend **2871 test** (yeni H2 entegrasyon ve duyuru/sabitleme/okundu/arama/dosya/görev testleri); frontend **411 dosya / 4316 test**.
- **Doğrulama:** `lint`, `i18n:strict`, `design:check`, `docs:check`, `test`, `build`, `bundle:check` (ilk yük JS 138,7 KB / CSS 17,7 KB gzip); Playwright Sohbet 1440/390 açık-koyu taşma 0; Docker 2.5.0 ve V209 migration canlı doğrulandı.

### Majör / v2.4.0 — API/Veri Hızı + Görsel Olgunluk ve Ürün Cilası (tamamlandı, v2.4.0)

## Faz 1 — POS Operasyon Çekirdeği (devam ediyor)

Hedef segment: perakende/POS ağırlıklı KOBİ.

- **İş Paketi 1 — Kasiyer vardiyası + kasa sayımı (tamamlandı, v1.39.0):** kasa başına tek açık vardiya, kupür bazlı açılış/kapanış sayımı, beklenen nakit / fark / gerekçe, nakit giriş-çıkış, X/Z raporu, POS başlığında durum rozeti, Kasa ekranında vardiya geçmişi. Ayrıca stok kartı açılışında `ACILIS` hareketi.
- **İş Paketi 2 — Stok güvenilirliği + ürün yapısı (tamamlandı, v1.40.0):** çoklu (ek) barkod yönetimi ve tüm tarama/arama/sayım akışlarında eşleşme; terazi barkodu (EAN-13 prefix 2, 5 hane PLU + 6 hane gömülü fiyat/gram) PLU eşleşmesiyle POS'ta satış ve sayım; üst ürün altında satılabilir varyant oluşturma/listeleme; ek barkod seçilebilen raf etiketi PDF/QR; depo bazlı barkodlu sayım taraması.
- **İş Paketi 3 — POS kampanya ve indirim motoru (tamamlandı, v1.41.0):** kampanya CRUD (yüzde/tutar/X al Y öde; tüm sepet/ürün/kategori/marka kapsamı, kupon, öncelik, birleşebilirlik, min tutar/adet, maksimum indirim, tarih aralığı), hediye çeki yönetimi ve bakiye kullanımı, manuel indirim için yönetici onay eşiği + kısa süreli token, POS sepet panelinde kupon/hediye çeki/kampanya önizlemesi ve fiş satırları, yönetim ekranı `/pos-kampanyalar`.
- **İş Paketi 4 — İade/değişim + hızlı müşteri (tamamlandı, v1.42.0):** iade nedeni kodu/açıklaması, yönetici onay eşiği (varsayılan 1000 TL) + kısa süreli token, iade fiş no (`IAD-…`) ve yazdırılabilir iade fişi, kalem bazında Satılabilir/Hasarlı stok ayrımı (hasarlılar `stok.hasar_miktar` alanında izlenir, satılabilir stoğa girmez); POS’ta hızlı müşteri formu, bakiye + sadakat puanı gösterimi, Veresiye ödeme yöntemi, puan kullanımı (1 puan = 1 TL) ve her 10 TL net satışta 1 puan kazanımı, satış özeti/fişte puan satırları.

**Faz 2 tamamlandı (v1.45.0 → v1.48.0):** şube kapsamı + RBAC, çok kalemli şube transferi + tedarikçi bazlı sipariş önerisi, perakende rapor paketi, demirbaş & amortisman modülü ve şube kapsamlı dashboard/rapor erişimi devreye alındı.

### Majör / v2.4.0 — API/Veri Hızı + Görsel Olgunluk ve Ürün Cilası (tamamlandı, v2.4.0)

> Planlanan v2.3.0 API/veri hızı çalışmaları bu sürüme dahil edildi.

- **Dashboard API:** `KokpitDTO.gorevler` eklendi; frontend kokpit yanıtındaki görevleri kullanarak ikinci `/dashboard/gorevler` isteğini atlıyor (geriye uyumlu fallback korunuyor).
- **Hızlı Satış:** Banka/POS listeleri ödeme açılınca yüklenir; toplu fiyat istekleri sıraya alınır ve boş sonuçlar da önbelleğe yazılarak mükerrer `stoklar/fiyatlar` isteği kaldırıldı.
- **Görsel sistem:** `IlkZiyaretIpuclari` kompakt yardım popover'ına dönüştürüldü (11 ekrandaki üst bant kaldırıldı); buton `:active`/focus/reduced-motion/hover-only motion tokenları eklendi; tasarım borcu 698/361/1088/481 → **134/30/12/3** (%92,9 azalma, hedef %80 aşıldı).
- **Ekranlar:** Dashboard finans bandı (nakit + döviz), Stoklar kolon/fallback/filtre düzeni, Faturalar sade aksiyonlar ve rozetler, Cari açık etiketli birincil aksiyon, Ayarlar dengeli kart/scroll düzeni, Hızlı Satış ürün kartı + sticky toplam + erişilebilir favori yıldızı; Dashboard onboarding, `FiyatListesi`/`BankaMutabakat`/`Uretim` boş durumları, `FaturaDetay`/`YetkiReddi` erişilebilir tek `h1`.
- **Bundle/görsel regresyon:** JS **138,6 KB gzip** (entry 55,8 + vue-vendor 82,8), CSS **17,7 KB gzip**; 6 palet × açık/koyu AA kontrast matrisi; Cypress visual `kritik-ekranlar-audit` 20/20 (5 ekran × 1440/390 × açık/koyu).
- **Doğrulama:** `lint`, `i18n:strict`, `design:check`, `docs:check`, `test` (409 dosya / 4285), `build`, `bundle:check`; Playwright 1440/390 açık-koyu taşma 0; Lighthouse `/giris` Accessibility 100 / Best Practices 100; k6 smoke 38/38 check, hata %0, p95 79,09 ms; Docker 2.4.0 healthy. Ayrıntılar `CHANGELOG.md` ve `docs/PERFORMANS.md` içindedir.

### Bakım / v2.2.0 — Frontend Hız ve İlk Açılış Paketi (tamamlandı, v2.2.0)

- **Route prefetch:** `routeOnYukle` yalnız oturum sonrası, görünür sekmede, `saveData`/2G/3G dışı bağlantıda en fazla 2 rota indirir; `Giris.vue` Dashboard ön yüklemesi kaldırıldı.
- **i18n paketleme:** `tr.json`/`en.json` route namespace paketlerine bölündü; mount yalnız core paketini bekler, route paketleri router guard'da yüklenir. `i18n-split.spec.js` kök sözlükle senkronu korur.
- **Kabuk/asset:** `AppKabuk.vue` tembel yüklenir; kullanılan PrimeVue Lara token'ları `primevuePreset.js` ile seçilir; `logo-icon.png` 128 px'e küçültüldü; giriş marka animasyonu aynı oturumda tekrar etmez; dashboard özeti tenant/kullanıcı/dönem anahtarlı oturum snapshot'ı kullanır.
- **Hızlı Satış:** Banka/POS listeleri ödeme açılınca yüklenir; mükerrer `stoklar/fiyatlar?ids=...` istekleri sıraya alınır. Kabuk rozet istekleri paralelleştirildi, mükerrer `/subeler/aktif` kaldırıldı.
- **Ölçüm:** İlk yük JS 216,8 → **179,0 KB gzip**, entry 133,9 → **96,4 KB gzip**, ilk locale 95,3 → **18,6 KB gzip**, `/giris` 117 → **22 kaynak** / 82 script → 10 JS asset.
- **Doğrulama:** Ayrıntılar `CHANGELOG.md` ve `docs/PERFORMANS.md` içindedir.

### Bakım / v2.1.0 — Hızlı Satış Manuel Fiyat Düzeltmesi + Anasayfa Döviz Kurları (tamamlandı, v2.1.0)

- **Hızlı Satış manuel fiyat:** `usePosSepet.fiyatDegistir` ile manuel fiyat `fiyatManuel` olarak işaretleniyor ve `Manuel Fiyat` tipi oluşturuluyor; async fiyat listesi/cari son alış fiyatı zenginleştirmesi ve `sepeteCariFiyatUygula` manuel satırları ezmiyor. `PosSepetPaneli` girişi 96px, `inputmode=decimal`, Türkçe virgül/nokta, odakta seçim, Enter/blur commit, Esc eski değer, manuel rozeti ve terazi kilidi korunuyor. Müşteri seçiliyken gecikmeli cari fiyat cevabının manuel fiyatı ezmediği test edildi.
- **Anasayfa Döviz Kurları:** Yeni `KokpitDovizKurlari` kartı USD/EUR/GBP/Gram Altın alış-satış, tarih/kaynak, bayat uyarısı, iskelet/boş/hata durumları, ADMIN/MUHASEBE için TCMB yenileme ve mevcut `DovizCevirici` dialogunu açma; masaüstü 4 kolon / mobil 2×2.
- **Testler:** Frontend 405 dosya / **4245 test** (yeni `KokpitDovizKurlari.spec.js`, `usePosSepet`/`PosSepetPaneli`/`Dashboard` testleri, Cypress `hizli-satis` 39 ve `dashboard` 20); backend 2849 test.
- **Doğrulama:** Ayrıntılar `CHANGELOG.md` içindedir.

### Majör / v2.0.0 — Sakin Kurumsal / Finans Ofisi Görsel Yenileme (tamamlandı, v2.0.0)

- **Tasarım yönü:** Açık varsayılan tema; `#f5f7fa` zemin, beyaz kartlar, `#101828/#475467` metin, `#e4e7ec` sınır, petrol aksan `#0f766e`; koyu tema derin slate (`#0f172a/#162033/#1b2538`) olarak yeniden yazıldı. Glow/neon gradyanlar kaldırıldı; yumuşak gölge, ince sınır, `12/16px` kart/panel radius dili.
- **Tema altyapısı:** `app.css` iki tema token tablosu; `useTheme` varsayılan açık + `theme-color` senkronu; 6 sakin aksan paleti (`SIRKET_PALETLERI[4]` = petrol); `tema-erken.js`/`index.html`/`vite PWA manifest` açık yükleme ekranı; PrimeVue primary paleti petrol; Tailwind brand hizalanması.
- **Kabuk/bileşenler:** Sidebar açık nötr yüzey + aktif öğede petrol yumuşak zemin ve sol çizgi; `KpiKart`/`PanelKart` düz yüzey; PrimeVue tablo/dialog/form/buton/tag stilleri token'a taşındı; giriş ekranı sade beyaz kart + petrol buton; grafik paleti kurumsal düşük doygun tonlar.
- **Ekran cilası:** `IlkZiyaretIpuclari` ve ortak bilgi şeritleri nötr yüzey + mavi ikon; Dashboard sıfır önceki dönem karşılaştırmasını gizler; Fatura/Tahsilat/Cari/Ayarlar/POS/kokpit ekranlarındaki mor/neon/gradyan kalıntıları token'a çevrildi; koyu temada PrimeVue checkbox/radio/toggle düzeltildi; mobil 390 px yatay taşma yok.
- **Doküman/testler:** `docs/TASARIM-SISTEMI.md` yeni tasarım sözleşmesiyle güncellendi; theme/palet/grafik renk testleri ve sıfır önceki dönem testi eklendi/güncellendi. `design:check` borcu azaldı (hex 735→698, rgb 392→361, radius 490→481); baseline artırılmadı.
- **Doğrulama:** Ayrıntılar `CHANGELOG.md` içindedir.

### Bakım / v1.50.0 — Kullanılabilirlik ve Görsel Cila (tamamlandı, v1.50.0)

- **Sprint A — Görsel güven/terminoloji:** Cari tür ve vade etiketleri yerelleştirildi (`Müşteri`/`Tedarikçi`/`Peşin`); Ayarlar AI kartı tek kolon düzeni, sağlayıcıya özel placeholder, hiyerarşik butonlar ve kalıcı bağlantı testi sonucu; sidebar `Tekrarlayan Fatura` kısaltması; iptal fatura satırları soluk; ikon-only aksiyonlara title/aria; Hızlı Satış ürün kartlarında barkod gizlendi, 2 satır clamp, stok yok pasif.
- **Sprint B — Kullanım hızı:** Tahsilat filtreleri masaüstünde tek satır; Hızlı Satış son 5 müşteri çipleri + barkod odağı; Cari 360 sticky aksiyon çubuğu; Dashboard negatif nakit projeksiyonu için Tahsilat Merkezi CTA’sı; Yönetici Kokpiti AI değerlendirme/özet birleştirmesi ve AI bütçe kartının ikincil konuma alınması; Ctrl+K son sayfalar; aksan rengi disiplini (nötr yüzeyler, düşük aksan yoğunluğu).
- **Sprint C — Mini özellikler:** Borçlu caride e-posta/WhatsApp ödeme hatırlatması (`utils/whatsapp.js` ortak kullanım); fatura satırından tek tık PDF; Cari/Fatura/Tahsilat tablolarında sticky başlık + seçili satır toplamı; Dashboard KPI önceki dönem karşılaştırma satırı; AI sağlayıcı API anahtarı yardım bağlantıları.
- **Testler:** Frontend 404 dosya / **4212 test**; backend 2849 test (%74,3 JaCoCo). Yeni testler: ayarlar AI test sonucu/yardım bağlantısı, cari hatırlatma, hızlı PDF, seçili toplamlar, sticky/kaynak kontrolleri, dönem karşılaştırması, QuickSearch son sayfalar, POS son müşteriler/kart.
- **Doğrulama:** Ayrıntılar `CHANGELOG.md` içindedir.

### Bakım / v1.49.5 — Bakiye Yönüne Göre Cari Aksiyonları + Gemini Model Düzeltmesi + Ayarlar (tamamlandı, v1.49.5)

- **Cari aksiyonları:** `CariListePaneli` ve `CariKart360Dialog` birincil butonu artık cari türüne değil bakiye yönüne göre seçiliyor: negatif bakiye (cari borçlu) → `Tahsilat Al`; pozitif bakiye (cari alacaklı) → `Ödeme Yap`; sıfırda `Musteri` → `Tahsilat Al`, `Tedarikci` → `Ödeme Yap`. 360 kartında `@odeme` bağlandı; eylem menüsü açıklamaları firma merkezli netleştirildi.
- **Diyaloglar:** `TahsilatGirDialog` ve `OdemeGirDialog` etki metinleri bakiye yönüne göre dinamik; önizlemede sonuç durumu (`Ödenecek` / `Tahsil Edilecek` / `Bakiye yok`) gösteriliyor. Tahsilat açılışında pozitif/sıfır bakiyede tutar otomatik doldurulmuyor; yalnız borçlu caride `|bakiye|` öneriliyor.
- **Gemini API:** Yeni API anahtarlarına kapatılan `gemini-2.5-flash` / `gemini-1.5-*` / `gemini-2.0-*` modelleri Google tarafından 404 ile reddediliyordu. `LlmClientService.normalizeGoogleModel` eski modelleri güncel varsayılan `gemini-3.5-flash-lite` modeline eşler; `AiConfigService` kayıt/okuma sırasında bu normalizasyonu uygular. Frontend Gemini seçenekleri `gemini-3.5-flash-lite (Önerilen)`, `gemini-3.1-flash-lite`, `gemini-3-flash-preview` olarak güncellendi; eski kayıtlı model ilk geçerli modele düşer.
- **Hesap Ayarları:** `Sistem` sekmesindeki Güncelleme (GitHub) kartı `Entegrasyonlar` sekmesine taşındı; boş kalan Sistem sekmesi kaldırıldı (7 bölüm). `GitHub'daki son sürümü kontrol edin...` açıklaması kaldırıldı; Entegrasyonlar başlık/açıklamaları güncellendi.
- **Testler:** Backend'de `LlmClientServiceTest`, `AiConfigServiceTest` (eski model eşleme/okuma/kayıt); frontend'de cari aksiyon/diyalog/360/ayarlar testleri ve yeni Gemini eski model düşme testi (2849 backend / 4176 frontend).
- **Doğrulama:** Ayrıntılar `CHANGELOG.md` içindedir.

### Bakım / v1.49.4 — Cari Bakiye İşaret Kuralı ve Firma Merkezli Etiketler (tamamlandı, v1.49.4)

- **Kural:** Negatif bakiye = cari bize borçlu (firmanın tahsil edeceği alacak); pozitif bakiye = biz cariye borçluyuz (firmanın ödeyeceği borç). Dashboard KPI, Cari Hesaplar ve Kokpit zaten bu yönü kullanıyordu.
- **Backend düzeltmeleri:** `YoneticiKokpitService` (`Piyasa Alacağı` / `Tedarikçi Borcu` ve nakit projeksiyonu), `DashboardService.ozetGetir` (`/dashboard/ozet` KPI + Excel `Alacak/Borç` satırları) ve `SirketService.konsolideOzet` (konsolide alacak/borç ve şirket net bakiyesi) ters hesaplamadan arındırıldı.
- **Frontend:** `CariHesaplar` KPI/filtre anahtarları `tahsilEdilecek` / `odenecek` olarak netleştirildi (görünen etiketler firma merkezli korunur; API `bakiyeYonu` değerleri değişmedi). `CariListePaneli` üç durumlu rozete geçti: pozitif kırmızı `Ödenecek`, negatif yeşil `Tahsil Edilecek`, sıfır nötr `Bakiye yok` (ikon yok).
- **Testler:** Backend'de `YoneticiKokpitServiceTest`, `DashboardServiceTest`, `SirketServiceTest` (yeni konsolide regresyon testi) ve `ExcelExportControllerTest`; frontend'de `CariListePaneli.spec.js`, `CariHesaplar-faz0.spec.js`, `CariKpiBandi.spec.js` güncellendi/eklendi (2846 backend / 4167 frontend test).
- **Doğrulama:** Backend `mvn -B clean verify` **2846 test** (0 hata, 1 atlanmış), satır kapsamı %74,3; frontend **4167 test** (402 dosya), lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` (ilk yük JS 216,4 KB / CSS 22,3 KB) temiz. Ayrıntılı Docker/Cypress/Playwright/DB doğrulaması `CHANGELOG.md` içindedir.

### Bakım / v1.49.3 — Sol Menü İkon Yenileme + Erişilebilirlik (tamamlandı, v1.49.3)

- **Navigasyon ikonları:** `navigasyon.js` içindeki 17 çakışan/karışan ikon anlamlı ve benzersiz hale getirildi; 65 menü kaydının tamamı `primeicons.css` içinde doğrulanmış tek ikon kullanıyor. Örnekler: Demirbaşlar `pi-database`, Bankalar `pi-building-columns`, Maaş/Bordro `pi-calculator`, Taksit Takvimi `pi-calendar-clock`, İzinler `pi-calendar-minus`, Vardiyalar `pi-stopwatch`, Üretim `pi-wrench`, Yönetici Kokpiti `pi-gauge`, Saha Portalı `pi-map-marker`, 360° Görünümler `pi-globe`, Vergi Raporları `pi-file-check`, Anomaliler `pi-exclamation-circle`, Çek/Senet `pi-briefcase`, Bütçeler `pi-list-check`, İrsaliyeler `pi-file-export`, Şube Transferleri `pi-arrows-h`.
- **Sidebar erişilebilirlik:** Dekoratif menü ikonlarına `aria-hidden="true"`; favori yıldızı tıklanabilir `<i>` yerine `type="button"`, `aria-label`, `aria-pressed` taşıyan erişilebilir buton oldu. Satır yapısı `menu-satir` ile düzenlendi; favori butonu `<router-link>` dışına alınarak iç içe etkileşimli öğe sorunu giderildi. İkon hizalaması ve `:focus-visible` durumu token'larla düzenlendi.
- **i18n:** `nav.favoriEkle` / `nav.favoridenCikar` tr+en eklendi.
- **Testler:** `navigasyon-registry.spec.js` ikon formatı, PrimeIcons varlığı, 65/65 benzersizlik ve onaylı eşleme testleri; `AppSidebar.spec.js` dekoratif ikon `aria-hidden`, favori butonu ve butonların router-link dışında olması testleri.

### Bakım / v1.49.2 — Yazdırma & PDF İzolasyonu + Hızlı Satış Düzenleme (tamamlandı, v1.49.2)

- **Global print CSS sızıntısı giderildi:** `HizliSatis.vue` içindeki unscoped `body * { visibility: hidden }` kuralı `body.pos-fis-yazdirma` sınıfına bağlandı; router ön-yüklemesi artık diğer ekranların yazdırmasını boşaltmıyor. `Teklifler.vue` içindeki `:global(body *)` kaldırıldı; yazdırma yalnız `body.teklif-yazdirma-acik` altında geçerli.
- **Fatura Tasarım Modalı:** scoped print seçicileri teleport edilen dialog kabuğuna ulaşmadığı için `body.fatura-tasarim-acik` tabanlı unscoped kurallar eklendi; `#app` gizlenir, dialog/mask/content normal akışa alınır, dinamik `@page` korunur. Fatura tek kez basılır, arka plan listesi sızmaz.
- **FaturaDetay ve diğer ekranlar:** FaturaDetay `body` izolasyonu `:global(...)` ile çalışır hale getirildi. `app.css` print bloğuna ortak `@page A4 10mm`, `.no-print` ve `.page-header-actions` gizleme eklendi; Dashboard/Yönetici Kokpiti/Perakende Raporları yazdırma kontrolleri temizlendi, Yönetici Kokpiti grafikleri 3 sayfaya sığacak şekilde ölçeklendi.
- **Hızlı Satış satır düzenleme:** Adet değişikliği artık `'sil'` modunda geri al kaydı yazmıyor (`'miktar'` modu); panel "Satır kaldırıldı" yerine "Adet güncellendi" gösteriyor, Geri Al satırı kopyalamadan eski miktara döndürüyor. Çoğaltma geri alması "Satır çoğaltıldı" gösteriyor; aynı değerin Enter/blur ile tekrar commit edilmesi geri al kaydını ezmiyor.
- **Testler:** `yazdirma-kapsami.spec.js` (global `body *` ve unscoped `body` print kuralı kaynak guard'ı), `FaturaTasarimModal` ve `Teklifler` body sınıfı yaşam döngüsü testleri; frontend **4158 test** (401 dosya).
- **Doğrulama:** Backend `mvn -B clean verify` **2845 test** (0 hata, 1 atlanmış), satır kapsamı %74,2; frontend **4158 test** (401 dosya); lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` (ilk yük JS 216,2 KB / CSS 22,1 KB) temiz; Cypress tam paket **35 spec / 262 test** 0 hata + Hızlı Satış sonrası etkilenen **9 spec / 67 test** 0 hata; Docker backend/frontend **1.49.2** healthy, `/api/durum` 1.49.2, Flyway V208; canlı Playwright print-to-PDF ve Hızlı Satış geri alma doğrulandı; Lighthouse `/giris` (desktop): Accessibility **100**, Best Practices **100**.

### Bakım / v1.49.1 — Hata Düzeltmeleri (tamamlandı, v1.49.1)

- **Banka mutabakatı:** Excel sayısal/tarih hücreleri türüne göre okunur, tutar ayrıştırıcı TR ve uluslararası ondalık biçimini destekler; boş/geçersiz yükleme anlamlı hata verir. Eşleştirmede yön (banka girişi→SATIŞ, çıkış→ALIŞ), `KESILDI`/kalan/cari ve tek-fatura tek-hareket kuralları uygulanır. Otomatik eşleştirme manuel akışla aynı cari hareket + fatura ödeme güncellemesini yapar; öneriler uygun faturalarla sınırlanır. Frontend yalnız uygun faturaları listeler (500 kayda kadar).
- **Üretim:** İşçilik maliyeti mamul stok birim maliyetine yansıtılır; negatif işçilik ve 0-100 dışı reçete/kalem fire oranları reddedilir.
- **Eşzamanlılık:** PDF tutar biçimlendirmesi `ThreadLocal<DecimalFormat>` ile iş parçacığı güvenli hale getirildi.
- **Diğer:** POS kampanya minimum tutar/adet/maksimum indirim yuvarlamaları kayda yazılır; tahsilatta POS terminali tenant doğrulaması; taksit planında eksik `cariId` için anlamlı hata.
- **Testler:** Yeni/güncellenmiş 18 regresyon testi (banka mutabakatı Excel/tutar/yön/otomatik muhasebe/tek eşleşme, üretim işçilik maliyeti/fire, eşzamanlı PDF, kampanya yuvarlama, taksit, POS tenant); toplam backend **2845 test**.
- **Doğrulama:** Backend `mvn -B clean verify` **2845 test** (0 hata, 1 atlanmış) BUILD SUCCESS; frontend **4149 test** (400 dosya); lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` temiz; Cypress tam paket **35 spec / 262 test** 0 hata; Docker 1.49.1 (backend/frontend healthy, Flyway V208), `/api/durum` 1.49.1, canlı okuma uçları ve frontend `/` + `/banka-mutabakat` 200; Lighthouse `/giris` (desktop): Accessibility 100, Best Practices 100, SEO 100.

### Faz 1 / v1.49.0 — Satış & Hızlı Satış (POS) Paketi (tamamlandı, v1.49.0)

- **Karma/parçalı ödeme (V208):** `fatura.fatura_odeme` tender tablosu (`NAKIT`/`KART`/`HAVALE`/`TAKSIT`/`VERESIYE`; kasa/banka/POS/taksit/komisyon alanları); `OdemeTenderHesaplayici` satır doğrulaması (toplam = ödenecek tutar, en fazla bir `VERESIYE` ve yalnız cari seçiliyken), `KARMA` ve `ODENDI`/`KISMI_ODENDI`/`ODENMEDI` özet türetimi; tender bazında kasa/banka hareketleri, POS komisyonu, iptal/geri alma ters kayıtları, kredi limiti kontrolü veresiye kısmı üzerinden. `FaturaDTO.odemeler[]` + getirilerde `odemeler` listesi.
- **POS ekranı:** ödeme overlay'inde tender ekleme/silme, kalanı satıra aktarma, nakit tender için para üstü, kalıcı (IndexedDB) sepet parkları, favori ürün tuşları + `Alt+1..9`, F7 günlük satış listesinden fiş no/müşteri/ürün araması ve POS içi iade/değişim diyaloğu (kalem seçimi, neden kodu, tutar).
- **Satış (B2B) ekranı:** paylaşılan çoklu ödeme tender listesi, taksit/vade alanları, kampanya/kupon/hediye çeki/sadakat puanı/değişim kredisi ortak motoru (`usePosKampanya`, manuel indirim + yönetici onayı), üstte barkod/ürün arama kutusu, otomatik yerel taslak (localStorage) ve `TASLAK` satış kaydetme.
- **Çevrimdışı güvenlik:** veresiye, puan kullanımı ve değişim kredisi kuyruğa yazılmaz; karma ödemeli çevrimdışı satışlar `odemeler[]` ile kuyruğa taşınır.
- **Doğrulama:** Backend `mvn -B clean verify` **2844 test** (1 atlanmış) BUILD SUCCESS; frontend **4149 test** (400 dosya); lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` temiz; Cypress `v149-ozellikler` 3/3 + regresyon (`hizli-satis` 38/38, `pos-kampanya` 9/9, `pos-offline-indexeddb` 2/2, `pos-odeme-overlay` 5/5, `pos-sepet-park` 2/2, `satislar` 5/5, `iade-sadakat` 4/4); Docker 1.49.0 + Flyway V208; `/api/durum` 1.49.0; Lighthouse `/hizli-satis` ve `/satislar` (desktop): Accessibility **100**, Best Practices **100**, SEO **100**.

### Faz 2 / v1.48.0 — Demirbaş & Amortisman + Şube Kapsamlı Dashboard/Raporlar + Maliyet Veri Kalitesi (tamamlandı, v1.48.0)

- **Demirbaş & amortisman (V207):** `muhasebe.demirbas` + `muhasebe.demirbas_amortisman` tabloları; normal, azalan bakiyeler ve kıst yöntemleri, kalıntı değer, aylık plan önizleme, idempotent dönem işleme (her demirbaş/dönem için 770/257 fişi) ve ay sonu zamanlanmış işi. Alış (255/320), satış/ıskarta (257+100/255+679/689) için otomatik yevmiye fişi ve iptal; `/api/demirbaslar/**` uçları, `ADMIN`/`MUHASEBE` rolü ve şube kapsamı, Excel dışa aktarım.
- **Şube kapsamlı dashboard ve eski raporlar:** `JwtAuthFilter` kısıtlı kullanıcılar için eski dashboard/rapor 403'ünü kaldırır ve istek kapsamlı `SubeKapsamYardimcisi` ThreadLocal'ını kurar; dashboard (`/api/dashboard/**`: özet, kokpit, vadeler, görevler, grafikler, akış, içgörüler, kâr analizi) ve RaporController uçları (cari ekstre, gelir/gider, KDV/BA-BS, yaşlandırma, cari kârlılık, tedarikçi ürün, nakit projeksiyonu, bütçe-gerçekleşen, pivot, temsilci performans, kârlılık 360, fatura geçmişi) şube belgeleriyle sınırlanır; şirket geneli cari/banka bakiyeleri gizlenir. `finans.masraf.sube_id` eklendi; kısıtlı istekler şirket geneli cache'i okumaz/yazmaz.
- **Maliyet veri kalitesi:** kârlılık analizi/detay, 360 stok kâr ve cari kârlılık yanıtlarına `maliyetsizKalem` sayacı eklendi; Gorunumler360, KarlilikAnalizi, Raporlar (cari kârlılık) ve Yönetici Kokpiti'nde "Maliyet verisi eksik" rozeti ve özet uyarısı gösterilir.
- **Frontend:** `/demirbaslar` ekranı (KPI, filtreli tablo, yeni/düzenle, detay + plan önizleme + işlenmiş amortismanlar, satış/ıskarta, dönem işleme, Excel); Dashboard ve Raporlar'da "Şube kapsamı" bilgi rozeti; `demirbasAPI`; nav/router `/demirbaslar` (ADMIN/MUHASEBE); tr/en i18n.
- **Testler:** `AmortismanHesaplayiciTest`, `DemirbasServiceTest`, `DemirbasMuhasebeTest`, `SubeKapsamliRaporTest`, `JwtAuthFilterKapsamTest`, `Demirbaslar.spec.js`, `KarlilikAnalizi.spec.js`, Gorunumler360/YoneticiKokpiti uyarı testleri, Cypress `v148-ozellikler.cy.js`; a11y smoke'a `/demirbaslar` eklendi.
- **Doğrulama:** Backend `mvn -B clean verify` **2829 test** (1 atlanmış) BUILD SUCCESS; frontend **4149 test** (393 dosya); lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` temiz; Cypress `v148-ozellikler` 2/2 + regresyon (a11y smoke 9/9, navigation 15/15, sube-kapsami 1/1); Docker 1.48.0 + Flyway V207; Lighthouse `/demirbaslar` (desktop): Accessibility **100**, Best Practices **100**, SEO **100**.

### Anasayfa Kokpit İyileştirmeleri (tamamlandı, v1.43.0)

- **Erişilebilirlik/kontrast:** koyu temada `--danger-on-soft`/`--warning-on-soft`, açık temada birincil buton ve hover kontrastları AA; mobilde çift yatay dolgu kaldırıldı; `pointer: coarse` 44px dokunma hedefleri tamamlandı.
- **Performans/CLS:** iskelet yükseklikleri gerçek içerikle hizalandı, gözlemciler ilk `await` öncesinde kuruldu, sayaç animasyonu yalnız ilk yüklemede çalışıyor, `Intl.NumberFormat` önbelleği eklendi.
- **Görsel dil:** üst seviye 24px ritim, tek başlık sözleşmesi, tek solid aksan birincil CTA (Tahsilat), ham `px` değerleri token'a çevrildi.
- **Etkileşim:** `<details>` menü kapanışları, üç durumlu “Canlı” düğmesi, `KokpitOzellestirme` focus trap + odak iadesi, rota/sorgu ayrıştırma birleştirmesi, nakit takvimi `role="img"` + `aria-label`.
- **Yeni grafikler:** `/api/dashboard/grafikler` yanıtına son 30 gün `gunlukSatisTrendi`, `kategoriKarliligi` (ADMIN/MUHASEBE yetkili), `odemeYontemiDagilimi` eklendi; kokpitte “Son 30 Gün Satış Trendi”, “Kategori Kârlılığı” ve “Ödeme Yöntemi Dağılımı” kartları gösteriliyor.

## 2026-12 Kalite ve Erişilebilirlik Turu (tamamlandı)

### Hızlı Kazanımlar — Sistem Durumu, Kokpit Hedefi, AI Kullanımı, Değişim Kredisi (tamamlandı, v1.47.0)

- **Sistem Durumu:** `HataMesajiMaskeleyici` ile ham SQL/JDBC/exception mesajları kullanıcıya gösterilmeden güvenli özete indirilir (hem yeni kayıtlarda hem eski kayıtların DTO dönüşümünde); bileşen adları tekilleştirilir/çevrilir (`Canlılık`, `Hazırlık`, `SSL Sertifikası`); uptime `1 sa 6 dk` biçiminde.
- **Yönetici Kokpiti:** ciro hedefi yokken `%0.0` yerine “Hedef belirlenmedi” rozeti ve yönlendirme metni; AI özeti hedef yokken farklı mesaj üretir.
- **AI Kullanımı:** `AiKullanimKarti` Yönetici Kokpiti'nde günlük sorgu limiti, aylık tahmini maliyet/bütçe, kalan bütçe, bütçe oranı çubuğu, %80/limit uyarıları ve son kullanım bilgisini gösterir.
- **Değişim Kredileri:** `CariHesaplar` işlem menüsüne “Değişim Kredileri” eklendi; müşterinin toplam/açık/kullanılan kredileri, durum ve kaynak iade geçmişi diyalogda listelenir.

### Faz 2 / İP6 — Çok Kalemli Şube Transferi + Tedarikçi Bazlı Sipariş Önerisi (tamamlandı, v1.47.0)

- **Veri modeli (V206):** `sube.sube_transfer` + `sube.sube_transfer_kalem`; `TASLAK → ONAYLANDI → SEVK_EDILDI → KISMI_TESLIM/TESLIM_ALINDI`, `REDDEDILDI`, `IPTAL` durumları; seri/lot/SKT ve fire alanları.
- **Transfer akışı:** kaynak/hedef depo + şube kapsamı doğrulaması, kaynak stok yeterlilik kontrolü, ADMIN onay/red, kısmi sevk, kaynak depodan düşüm + transit stok görünümü, barkod/kodla kabul, kısmi teslim ve fire/fark kaydı.
- **Tedarik önerisi:** son N gün tüketim hızı, min stok, tedarik süresi, emniyet günü, açık sipariş mahsubu, tedarikçi gruplaması ve “Tedarikçi ata” uyarısı; seçilen gruptan taslak satınalma siparişi.
- **Frontend:** `/sube-transferleri` ekranı (KPI, filtre, çok kalemli form, detay işlemleri, barkodlu kabul, transit özet) ve `Satinalma` içinde “Sipariş Önerileri” sekmesi.
- **Doğrulama:** Yeni `SubeTransferServiceTest`, `TedarikSiparisOneriServiceTest`, `SubeTransferleri.spec.js`, `TedarikSiparisOneriPaneli.spec.js`, Cypress `v147-ozellikler`.

### Faz 2 / İP7 — Perakende Rapor Paketi + Şube Kapsamlı Rapor Erişimi (tamamlandı, v1.47.0)

- **Raporlar:** Z raporu (vardiya, nakit/kart/veresiye, iade, iptal, kasa farkı), şube performansı (ciro, sepet, maliyet, brüt kâr, marj, iade, iptal), stok devir hızı + hasar oranı, kampanya-sadakat ROI ve kasiyer performansı; `/api/raporlar/perakende/**`.
- **Şube kapsamı:** tüm perakende raporları `SubeErisimService.Kapsam` uygular; kısıtlı kullanıcılar bu pakete erişebilir, eski şirket geneli `/api/raporlar/**` ve `/api/dashboard/**` uçları 403 kalmaya devam eder.
- **Frontend:** `/perakende-raporlari` ekranı; tarih aralığı, 5 sekme ve yazdırma.
- **Doğrulama:** `PerakendeRaporServiceTest` (Z, şube, stok devir, kampanya, kasiyer, yetki), `PerakendeRaporlari.spec.js`, Cypress `v147-ozellikler`.

### Backlog Paketi — Sadakat, Segment, Değişim Kredisi, AI Maliyet, Tatbikat, Güvenlik Başlıkları (tamamlandı, v1.46.0)

- **Sadakat ekstresi:** `ticaret.sadakat_hareket` puan defteri (açılış backfill'i dahil) ve `GET /api/sadakat/ekstre/{cariHesapId}`; `CariHesaplar` → “Puan Ekstresi” diyaloğu.
- **Segmentli kampanyalar:** deterministik müşteri segmentleri (`YENI_MUSTERI`, `SADIK_MUSTERI`, `BORCLU_MUSTERI`, `PUANLI_MUSTERI`), `pos_kampanya.hedef_segment` ve kampanya formunda segment seçimi.
- **Değişim kredisi:** tamamlanan `DEGISIM` iadesinden kredi, POS satışında otomatik mahsup, nakit tahsilat ayrıştırması, fatura iptalinde kredi iadesi, iade iptalinde kullanılmış kredi engeli; POS sepet özeti + çevrimdışı engel.
- **AI maliyet/kontrol:** günlük sorgu limiti, aylık maliyet bütçesi, token maliyeti, `sistem.ai_kullanim` defteri, bütçe aşımında LLM'siz kural yanıtı, `GET /api/ai/kullanim`; sohbet yanıtında maliyet uyarısı.
- **AI nakit akışı senaryosu:** sunucuda deterministik senaryo projeksiyonu + AI yorumu; `RaporNakitAkisi` içinde senaryo formu ve sonuç paneli.
- **Yedekleme tatbikatı:** `POST /api/backups/tatbikat` dry-run doğrulaması, `Yedekler` ekranında “Geri Yükleme Tatbikatı”, gerçek DR tatbikatı raporu (`docs/YEDEK-GERI-YUKLEME-TATBIKATI.md`); Prometheus 5 yeni alarm + Grafana 4 panel.
- **Güvenlik başlıkları:** API CSP/COOP/CORP/Permissions-Policy/Referrer-Policy; frontend CSP'den harici font kaynakları çıkarıldı, `worker-src`/`manifest-src` eklendi.
- **Doğrulama:** Backend **2780 test**, frontend **4054 test** (386 dosya), Docker 1.46.0 + Flyway V205, canlı `/api/durum` 1.46.0.

### Faz 2 / İP5 — Şube Kapsamı + RBAC (tamamlandı, v1.45.0)

- **Veri modeli (V204):** `sistem.kullanici_sube` (kullanıcı-şube üyeliği, varsayılan şube) tablosu; `fatura.fatura`, `ticaret.iade`, `muhasebe.kasa`, `muhasebe.pos_terminali`, `muhasebe.irsaliye` tablolarına `sube_id` + `(sirket_id, sube_id, tarih)` indeksleri. Depo → şube ve fatura → iade ilişkileriyle güvenli backfill; tek şubeli şirketlerde kasa/POS otomatik şubeye bağlanır.
- **Backend kapsamı:** `SubeErisimService` (`X-Sube-Id` çözümü, üyelik doğrulaması, `TUMU` modu, varsayılan şubeye düşme, kayıt/şube erişim doğrulaması); kullanıcı-şube atama uçları (`PUT /api/kullanicilar/{id}/subeler`, `GET /api/kullanicilar/{id}/subeler`); `/api/subeler/aktif` ve `/api/subeler/erisilebilir` kullanıcının yetkili şubelerini döndürür; `/api/kullanicilar/ben` yanıtına `subeIds`, `varsayilanSubeId`, `tumSubeler` eklendi.
- **Şube filtreli modüller:** Fatura liste/arama/özet/detay/güncelleme/iptal/silme/CSV, iade liste/detay/oluşturma/güncelleme/durum/silme, kasa liste/özet/gün sonu/aktarım, POS terminali liste/aktif/özet, POS vardiya liste/aç/kapat/nakit/rapor, depo liste/detay/stok/hareket ve stok hareketleri yalnızca yetkili şubelerin kayıtlarını döndürür; yeni kayıtlarda `subeId` sunucu tarafında aktif bağlamdan/kaynak belgeden türetilir (istemci `subeId`'sine güvenilmez). Kasa/POS/terminal/vardiya açılışı şube zorunludur; banka hesabı şirket seviyesinde kalır.
- **Rapor güvenliği:** Şube üyeliği olan kullanıcılar için şirket geneli dashboard/rapor uçları veri sızıntısını önlemek üzere 403 döner (şube bazlı rapor paketi İP7). ADMIN ve üyeliği olmayan (legacy şirket geneli) kullanıcılar tüm şubeleri görmeye devam eder.
- **Frontend:** `useSubeStore` (şube listesi, aktif şube, `TÜM ŞUBELER`, şirket+kullanıcı bazlı kalıcı seçim, değişim sayacı), Axios `X-Sube-Id` interceptor'u (`TÜM ŞUBELER` ve auth uçlarında başlık eklenmez), `SubeSecici` bileşeni (sidebar, erişilebilir etiket, `pointer: coarse` 44px hedef), `AppSidebar` entegrasyonu, şube değişiminde ekranların `key` ile yeniden yüklenmesi. `HizliSatis` katalog/kuyruk bağlamı aktif şubeyi kullanır; şube etiketli çevrimdışı kayıtlar yalnız aynı şube bağlamında gönderilir. `Kullanicilar` düzenleme ekranında çoklu şube ataması + varsayılan şube seçimi.
- **Testler:** Yeni `SubeErisimServiceTest`, `subeStore.spec.js`, `SubeSecici.spec.js`, `sube-kapsami.cy.js`; Fatura/Kasa/PosTerminali/Stok/Depo/Iade/Sube controller mock'ları yeni kapsam bağımlılığıyla güncellendi.
- **Doğrulama:** Backend **2746 test** (BUILD SUCCESS), frontend **4040 test** (383 dosya) + lint/i18n:strict/design:check/docs:check/build/bundle; Cypress `sube-kapsami` + regresyon; Docker 1.45.0 rebuild ve canlı V204 doğrulaması.

### POS Offline-First (tamamlandı, v1.44.0)

- **Kalıcı kuyruk:** POS çevrimdışı satış kuyruğu `localStorage`’dan IndexedDB’ye (`raspel-pos`) taşındı; şirket/şube/kullanıcı etiketleri, eski kayıt migrasyonu, çoklu sekme kilidi ve sinyal senkronizasyonu eklendi.
- **Katalog önbelleği:** IndexedDB + şirket/şube/fiyat listesi bağlam anahtarı; 2000 ürün limiti; eski localStorage kaydının migrasyonu.
- **POS UX:** Çevrimdışı satış başarıyla kuyruğa alındığında ödeme overlay’i kapanır; kuyruk yazma hatasında sepet korunur ve bloklayıcı diyalog gösterilir.
- **Doğrulama:** Frontend **4023 test**, Cypress `pos-offline-indexeddb` 2/2 + `pos-kampanya` 9/9 + `iade-sadakat` 4/4; lint/i18n/design/docs/build/bundle temiz.

- **Mobil CLS:** tablo `data-label` etiketlerinin 200 ms gecikmesi kaldırıldı (CLS 0.20 → ~0); görünüm modu/dar ekran modu ilk render'da seçiliyor; KPI/özet alanları yükleme sırasında yer tutuyor; kokpit canlı etiket genişliği sabitlendi. `/hizli-satis` 0.088, `/muhasebe` 0.075 (good aralığı).
- **Erişilebilirlik:** takvim grid/row semantiği, fatura formu etiketleri, yedek switch'leri, ikon buton adları, mesaj/tabview tokenları; açık temada accent-soft ve success/danger/warning/info metinleri `-text`/`-on-soft` tokenlarına taşındı (47+43 dosya).
- **CI:** Cypress + axe (`cypress-axe`) 6 ana ekran için WCAG 2.1 A/AA kapısı; `i18n:strict` (HTML yorumları hariç) CI'da zorunlu.
- **Backend:** nullable tarih parametreleri PostgreSQL'de `COALESCE(:baslangic, tarih)` kalıbına alındı (`/personel-izin`, `/personel-puantaj`, `/vardiyalar`, `/masraflar` filtreleri 200).
- **Font:** `font-display: optional` ile font swap kaynaklı CLS kapatıldı.
- **Mobil LCP:** markalı açılış ekranı (40 px başlık) ve router'ın dil dosyasından önce kurulması; lab LCP ~3.6 sn → ~0.4 sn.
- **Oturum:** "Beni hatırla" 7 günlük JWT/cookie (`JWT_REMEMBER_ME_MS`), şirket değişiminde mod korunuyor, `oturum-uzat` süreyi kısaltmıyor.
- **Teknik borç:** `@MockitoBean` geçişi, `Specification.where` kaldırma, `@Builder.Default` tamamlama.

## Pilot Sertleştirme Çalışması (2026-10)

Uygulama işleyişine etki eden eksikler beş fazda giderildi (dağıtım/Docker kapsam dışı):

- **Faz 0 — Güvenlik/doğrulama:** `TenantChecker` fail-closed, HTTP'te JWT `sirketId` üyelik doğrulaması, XFF sertleştirme, DRIVER sipariş kısıtı, export yetkileri, stok yazma yetkileri, `PersonelIzin` onaylayan sunucudan, `StokSayim`/`Teklif` durum muhafazası, atomik 2FA + şifre sıfırlama, `@Digits`/`@Valid`.
- **Faz 1 — Cari teknik:** mükerrer VKN (V154), tenant-filtreli sorgular, stok tenant doğrulaması, sınırlı uçlar, hareket CSV filtresi, bakiye semantiği.
- **Faz 2 — Cari özellikleri:** risk/kredi limiti + proaktif uyarı, tarih aralıklı ekstre, toplu güncelleme, kalıcı etiket (V155), çoklu adres (V156), hareket soft iptal (V157), hareket import, açılış fişi/devir (V158), cari para birimi (V159).
- **Faz 3 — Sohbet/Ajanda/İletişim:** WS abonelik güvenliği (oda üyeliği + sil topic), oda rolleri (V160), oda mesajları cursor pagination, sidebar rozetleri, Mail & WhatsApp modülü.
- **Faz 4 — AI/tasarım:** `AiService` soyutlaması, dashboard AI özeti, kurumsal tasarım token'ları (Tailwind + PrimeVue), Dashboard view ayrıştırması. (SSE yapısal akış ve kalan büyük view parçalama açık.)
- **Faz 5 — Doküman/altyapı:** ROADMAP güncel duruma çekildi; `/api/v1/*` için geriye uyumlu alias filtresi (`ApiVersionAliasFilter`) eklendi; `backend/sonar-project.properties` (opsiyonel SonarQube analizi) eklendi. Kalan uzun vadeli başlıklar: HizliSatis/Stoklar/Teklifler view'larının tam parçalanması, SpotBugs, S3/GDrive/Dropbox bulut yedek sağlayıcıları.

## Sistem Geneli İyileştirme (2026-10)

Kullanıcının saydığı 15 madde üç fazda ele alınıyor (her faz sonunda yeşil kapı: `lint` · `i18n:check` · `test` · `build`; gerekiyorsa Docker rebuild).

### Faz 1 — Bağımsız düşük riskli düzeltmeler (tamamlandı)

| # | Madde | Yapılan |
|---|---|---|
| 12a | İletişim WhatsApp boş mesaj | `Iletisim.vue` konu+mesajı `?text=` olarak ekler; buton mesaj/telefon yoksa pasif. Sayfa iki kolon + hazır şablon + cari iletişim kartı + karakter sayacı ile "premium" hale getirildi. |
| 13 | AI Yönetici Özeti taşıma | `AiOzetKarti` `Dashboard.vue`'dan `YoneticiKokpiti.vue`'ne taşındı ve mevcut deterministik AI insight kutusuyla **tek kartta** birleştirildi. |
| 5 | Gizlilik + Kullanım birleştirme | `YasalMetinler.vue` (sekmeli) + paylaşılan `YasalIcerik.vue`; eski rotalar `?sekme=`'ye yönlendirir; iki eski view silindi. |
| 8 | Toplu stok sekmesi | `/toplu-stok` rotası + menü + dosya kaldırıldı; `rafNo` desteği `POST /api/import/stok`'a taşındı (kabiliyet kaybı yok). |
| 2 | Hareketler işlem ikonları | 3 satır içi ikon → tek `SatirEylemleri` "..." menüsü (aria-label, uygulama geneli desen). |
| 1 | Denetim geliştirme | Tarih ön ayarı artık listeyi yeniler; kayıtlı filtreler ISO-güvenli + sil/yeniden-kullan + mükerrer engel + cap(20); kullanıcı (`kullaniciId`) filtresi; `islem` çevirileri; tek boş durum; **backend `findDistinct*` tenant-scoped** (çapraz-tenant sızıntı kapatıldı). |

Doğrulama: `lint` temiz · `i18n:check` temiz (4961=4961) · `test` **1483/1483** (95 dosya) · backend `AuditLogControllerTest`+`VeriImportControllerTest` 9/9 · `build` başarılı · `docs-sync` (views 75, components 77) · Docker frontend+backend yeniden derlendi ve sağlıklı.

### Faz 2 — Orta kapsam (tamamlandı)

| # | Madde | Yapılan |
|---|---|---|
| 9 | Stok grubu dropdown | Filtre `AutoComplete` → yalnızca mevcut değerli **Dropdown** (her tuşta değil, seçimde filtreler); toplu fiyat diyaloğuna filtresiz `stokGruplari`; gereksiz `stokGrubuOnerileri` kaldırıldı. |
| 10 | Sipariş takip revizyonu | Backend'e **sunucu filtre + sayfalama** (`q`/`durum`/`sofor`) ve `/soforler` ucu; 200 kayıt tavanı kalktı; frontend'de filtre çubuğu + `Paginator`; tüm durum kodları **i18n sözlüğü** ile çevrildi; "tamam" artık yalnız gerçek tamamlanan durumlar için; üretim emri **onay** ister; çoklu emir/sevk/teslimat sayaçları gösterilir. |
| 14 | PDF / yazıcı | Termal fişe **`@page`** (80/58mm) eklendi (A4'e basılma/kırpılma giderildi); fiş penceresi **görselleri bekleterek** yazdırır (boş logo/düzen kayması giderildi); fatura A4'te `@page` + `break-inside` + `thead` tekrarı; Teklifler `@page` artık yalnız `@media print` içinde; tasarımcıdaki **çift `@page`** kaldırıldı; PDFBox tablo raporları **ağırlıklı kolon** + `bilgiBlogu`/etiket sayfa taşması koruması; rapor tutar formatı **tr-TR**'ye sabitlendi. |
| — | Global yoğunluk | `app.css` kompaktlaştırıldı (main-content padding, tablo/toolbar/input/dialog/card yoğunluğu, form gap'leri); `dashboard.css` başlığı 28→24px (global `page-title` ile hizalı); 44px/16px **dokunma bloğu** artık yalnız `@media (hover:none) and (pointer:coarse)` (dar masaüstünde arayüz şişmiyor). |

Doğrulama: `lint` temiz · `i18n:check` temiz (4980=4980) · `test` **1498/1498** (96 dosya) · backend `SiparisTakip*`, `PdfRapor*`, `RaporController` testleri 24/24 · `build` başarılı · Docker frontend+backend yeniden derlendi ve sağlıklı.

### Faz 3A — Üretim (tamamlandı)

Üretim isteği: "1 litre kolanın malzemelerini girdim; 10 litre için de hesap edebilmeli, ince ayar yapılabilmeli, sayfa görsel olarak düzenlenmeli."

- **Baz miktar (V161):** `stok.recete`'ye `baz_miktar` (varsayılan 1) + `baz_birim` eklendi; `Recete`/`ReceteDTO` alanları. Kalem miktarları artık **baz miktar** içindir; ölçek = istenen / bazMiktar. Varsayılan 1 olduğu için eski reçeteler birebir korunur.
- **Tek kaynak ölçekleme:** `ihtiyacAnalizi` ve `emirTamamla` aynı baz/fire matematiğini kullanır; `emirTamamla`'da `(üretilen + fire) / bazMiktar`, `ihtiyacAnalizi`'de `istenen / bazMiktar`.
- **Aktif/revizyon seçimi:** `findFirstBySirketIdAndUrunIdAndAktifTrueOrderByRevizyonDesc` — pasif/eski revizyon tüketilmesi engellendi.
- **Frontend (`Uretim.vue`):** reçete dialoguna **Baz Miktar + birim** alanları; **"Üretim Miktarı"** girişi ve kalem tablosunda **canlı "Hesaplanan"** kolonu (fire + kalem fire dahil). 5 etiketsiz kontrol yerine etiketli grid (Hammadde | Miktar | Birim | Fire % | Hesaplanan | Sil); mobilde 2 kolona iner.
- **i18n:** `uretim.bazMiktar/uretimMiktari/hesaplanan` (tr+en).

Doğrulama: `lint` temiz · `i18n:check` temiz (4983=4983) · `test` **1500/1500** (96 dosya) · backend **1616/1616** (baz miktar ölçekleme testleri dahil) · `build` başarılı · Docker yeniden derlendi, **V161 canlı Postgres'te uygulandı** doğrulandı.

### Faz 3B — Bordro (tamamlandı)

- **Kümülatif gelir vergisi (V162):** `ik.maas_bordro`'ya `gelir_vergisi_matrahi` eklendi. Önce toplu üretim her ayı "ilk ay" gibi hesaplıyordu (kümülatif matrah hep 0) → yüksek ücretlilerde yıl boyunca eksik vergi. Artık `kumulatifMatrah` önceki ayların toplamından gelir; `hesapla` verilmezse sunucu otomatik toplar; `topluUret` her personel için toplayıp kaydeder.
- **Canlı hesaplama (frontend):** bordro oluşturma dialogunda personel/brüt/dönem değişince `/hesapla` çağrılır; **SGK+İşsizlik, Gelir Vergisi, Damga, Matrah, İşveren Maliyeti** dökümü gösterilir; kesinti otomatik doldurulur (elle girişte korunur); net anında görünür.
- **Filtre + sayfalama + KPI:** sunucu taraflı filtre (yıl/ay/durum/ödeme durumu/personel arama) + `Paginator`; `/ozet` ucu ile **Toplam Brüt/Kesinti/Net/Ödenen Net/Kayıt** KPI şeridi.
- **Vergi dilimleri editörü:** ayarlardaki ham JSON textarea yerine **üst limit/oran** satır tablosu (sınırsız = boş limit); kaydederken JSON'a serileşir.
- **Bordro fişi:** satır başına **yazdır** (A4, `@page`) — personel/dönem/matrah/brüt/kesinti/net.
- **i18n:** tüm yeni etiketler tr+en.

Doğrulama: `lint` temiz · `i18n:check` temiz (5007=5007) · frontend **1503/1503** · backend **1618/1618** (kümülatif matrah testleri dahil) · `build` başarılı · Docker yeniden derlendi, **V162 canlı Postgres'te uygulandı**.

**Ertelenen (3B kapsamı dışı):** toplu üretim öncesi seçim/önizleme ekranı; bordro modülüne MUHASEBE rolü erişimi (hassas ACL; ayrı değerlendirilecek).

### Faz 3C — Hesap Ayarları (tamamlandı)

- **Gruplama:** düz 8 sekmeli şerit yerine **Kişisel** (Profil, Güvenlik, Görünüm, Bildirimler) / **Sistem** (Entegrasyonlar, Yazdırma, Sistem, Marka) `SelectButton` grubu; `v-if="kisiselMi(n)"` ile sekmeler gruplanır, grup değişince ilk sekmeye dönülür.
- **Şifre tek kaynak:** satır içi şifre formu kaldırıldı → paylaşılan `PasswordChangeModal` açılır (kenar çubuğuyla aynı bileşen). Duplike `sifreForm`/`sifreKaydet` silindi.
- **Avatar yükleme:** ham URL alanına ek olarak **önizlemeli dosya yükleme** (`uploadAPI.foto` → URL).
- **Bildirim tipleri** `BildirimZili` ile hizalandı (`AJANDA` eklendi).
- **i18n:** yeni etiketler tr+en.

Doğrulama: `lint` temiz · `i18n:check` temiz (5015=5015) · frontend **1507/1507** (97 dosya) · `build` (Docker içi) başarılı · Docker frontend yeniden derlendi, **healthy**. (Backend değişmedi.)

### Faz 3D — Raporlar (tamamlandı)

- **Favoriler key tabanlı:** `raporFavoriDegistir` artık sayısal `index` **kaydetmez**; `favoriAc` `key → güncel sekme` çözer (eski index'li kayıtlar için fallback). Sekme eklenince/sırası değişince favoriler kırılmaz.
- **Üst tarih aralığı tek yetkili kaynak:** `tarihAraliginiUygula(idx)` ile tarih aralığı **0 cari ekstre, 1 gelir/gider, 2 KDV, 3 yaşlandırma (bitiş), 4 cari kârlılık, 9 temsilci** sekmelerine uygulanır; hem tarih değişiminde hem sekmeye girerken.
- **Sayfalama:** tedarikçi ürünleri ve ürün kârlılığı tablolarına `Paginator` (10/15/25/50) eklendi (binlerce satır artık tek seferde render edilmiyor).
- **Export para birimi:** ekrandaki dönüşüm ile indirilen PDF/Excel (sunucu TRY) farkı, para birimi TRY değilken görünür **not** ile bildirilir.
- **i18n:** `raporlar.exportParaBirimiNotu` (tr+en).

Doğrulama: `lint` temiz · `i18n:check` temiz (5016=5016) · frontend **1511/1511** (98 dosya) · `build` (Docker içi) başarılı · Docker frontend yeniden derlendi, **healthy**. (Backend değişmedi.)

**Ertelenen (3D kapsamı dışı):** Raporlar view'ının sekme-başına alt bileşenlere tam parçalanması; PDF/Excel çıktılarının backend'de seçili para birimine **çevrilmesi** (TCMB kurlarının PDF üretimine bağlanması ayrı, odaklı bir iş).

### Faz 3E — Saha Portalı (tamamlandı)

- **Mobil uyum:** `SahaPortali.vue` artık `@media (max-width: 640px)` taşır — header dikey yığın, form satırları tek kolon, 7 sekme **yatay kaydırmayla** erişilebilir (mobil `layout-audit` hedefi).
- **Çevrimdışı kuyruk görünürlüğü:** bekleyen kayıt sayısı header'da rozet olarak ve **elle senkron** butonu (yükleniyor durumu).
- **i18n boşlukları:** `SahaSiparislerPanel` içindeki ham `Tutar`/`Durum` metinleri ve ham durum kodu `siparisTakip.durum.*` çevirisine bağlandı.
- **Not:** Sipariş görünürlüğü DRIVER rolü için backend'de zaten kullanıcıya atananlarla sınırlı (`SiparisController.soforKullaniciId`); ek client filtresi gereksiz.

Doğrulama: `lint` temiz · `i18n:check` temiz (5017=5017) · frontend **1514/1514** (99 dosya) · `build` (Docker içi) başarılı · Docker frontend yeniden derlendi, **healthy**. (Backend değişmedi.)

### Faz 3F — Rapor dışa aktarımlarında para birimi dönüşümü (tamamlandı)

Ekrandaki değerler seçilen para birimine çevrilirken PDF/Excel ham TRY idi. Artık **dışa aktarımlar da seçili para biriminde** üretilir.

- **`DovizCevirici`** (yeni): istek-yerel (thread-local) hedef para birimi; TRY→hedef dönüşümü `TcmbKurService.cevir` ile; kur yoksa ham TRY'ye güvenli düşüş.
- **`RaporController`**: `yaslandirmaPdf`, `cariEkstrePdf`, `gelirGiderPdf`, `cariKarlilikPdf`, `butceGerceklesenPdf` uçları opsiyonel **`doviz`** parametresi alır; `basla/temizle` ile sarılır, tutarlar `cevirStr`/`formatTutar` üzerinden çevrilir ve PDF başlığına `(USD)` soneki eklenir.
- **Frontend**: `dovizParam()` ile seçili birim (TRY dışıysa) PDF isteklerine eklenir; cari ekstre **CSV**'si de `dovizStore.convert` ile çevrilir. Böylece ekran ↔ PDF ↔ Excel ↔ CSV tutarlı.

Doğrulama: `lint` temiz · `i18n:check` temiz (5017=5017) · frontend **1514/1514** · backend **1624/1624** (`DovizCeviriciTest` + `doviz` parametre testi dahil) · `build` başarılı · Docker frontend+backend yeniden derlendi, **healthy**.

### Faz 3G — Ertelenen maddeler (tamamlandı)

Önceki fazlarda bilinçli ertelenen işler kapatıldı.

- **5 — Toplu bordro üretim öncesi önizleme/seçim:** yeni `GET /api/maas-bordro/toplu-onizleme` ucu (her personel için `UYGUN`/`MAAS_YOK`/`ZATEN_VAR` + tahmini net) ve `POST /toplu-uret` artık opsiyonel `personelIds` gövdesi alır. Frontend diyaloğunda önizleme tablosu + **işaretli personeli** üretme.
- **3 — Bordroya MUHASEBE erişimi:** backend `MaasBordroController` sınıf-seviyesi `hasAnyRole('ADMIN','USER','MUHASEBE')`; frontend genel **`roller` meta/menü desteği** eklendi (`router` guard + `AppSidebar` filtresi); bordro rotası/menüsü `roller: ['ADMIN','MUHASEBE']`.
- **4 — PDFBox metinleri çok dilli:** doküman PDF'leri (fatura/sipariş/irsaliye/teslimat) zaten `Accept-Language` + `PdfMetin` kullanıyordu. **Raf etiketi** ve **rapor tablo başlıkları/kolonları** da `PdfMetin`'e bağlandı (tr/en); raf etiketi uçları ve teslimat fişi artık `Accept-Language` alır. Sözlüğe rapor/etiket anahtarları eklendi.
- **2 — Raporlar parçalama (kısmi):** bağımsız 4 analitik sekme alt bileşenlere çıkarıldı — `RaporTedarikciUrunler.vue`, `RaporUrunKarlilik.vue`, `RaporNakitAkisi.vue`, `RaporTemsilci.vue` (kendi verisini yükler; `v-if` ile tembel mount; temsilci `tarihAraligi` prop'u). Parent (`Raporlar.vue`) bu sekmelerin state/getter'larından arındı.

Doğrulama: `lint` temiz · `i18n:check` temiz (5021=5021) · frontend **1515/1515** (99 dosya) · backend **1620/1620** (`PdfMetinTest`, `topluOnizleme`, `doviz`/`roller` dahil) · `build` başarılı · `docs-sync` (components 81) · Docker frontend+backend yeniden derlendi, **healthy**.

**Kalan (istenirse):** Raporlar'ın geri kalan sekmeleri (cari ekstre, gelir/gider, KDV, yaşlandırma, cari kârlılık) da benzer şekilde alt bileşenlere çıkarılabilir; bunlar cari seçimi/tarih/PDF/eposta akışını paylaştığı için ek görsel doğrulama gerektirir.

## "Yeni Satış" Penceresi Revizyonu (2026-10)

`Satis.vue` (`/satislar`) ekranındaki **Yeni Satış** penceresi ve onun paylaşımlı kalem bileşeni `FaturaKalemleri.vue` (hem `Satis.vue` hem `Faturalar.vue` kullanır) elden geçirildi.

| Aşama | Kapsam | Durum |
|---|---|---|
| **0** | Test güvenlik ağı: `FaturaKalemleri.vue` (23 mount testi) + `AppDialog.vue` (8 test); `redteam-faz4-satis-akisi` sınıflandırıldı | ✅ |
| **1** | Pencere boyutu: `AppDialog`'a **içerik kaydırması** (`overflow-y: auto` — asıl "sığmıyor" nedeni), 1280px × 84vh, Esc kontrolü | ✅ |
| **2** | Stok seçimi: tek yol (hızlı ekleme + **barkod**), satır içi arama kaldırıldı, öneri satırında **stok adedi**, işlevsiz dropdown oku kaldırıldı | ✅ |
| **3** | Cari seçimi: zengin öneri satırı (vergi no + telefon) + **seçili cari kartı** (bakiye, kredi limiti, risk, vade, adres) | ✅ |
| **4** | Silme: **onay + 8 sn geri-al**, satır seçimi + `Del` ile silme | ✅ |
| **6** | Düzeltme turu: `?` bozulmaları (kodlama), öneri rozeti global CSS, barkod tam satır + ara breakpoint | ✅ |
| **7** | İyileştirme turu (8 sorun): **tek vurgu rengi (teal)**, **etiketli tek sıra** hızlı ekle, barkod ikon payı, **kompakt boş durum**, **özet sağda**, **footer'dan her zaman görünür + pasif neden**, barkod odak | ✅ |

### Aşama 6 — Düzeltme turu (tamamlandı)

Kullanıcı geri bildirimi: *"barkod okutun ... stok arama kısmı küçük kalmış ve bazı harfler ? ile gösteriliyor"*.

1. **`?` ile görünen harfler — kodlama kaybı.** i18n ekleme script'leri PowerShell ile `-Encoding ASCII` yazıldığı için script **dosyasına** yazılırken Türkçe harfler `?`'ye dönüşmüş ve `tr.json`'a öyle geçmişti. **11 metin** düzeltildi (`hizliSatis.adetStokAsimi/adetGecersiz/adetAdimUyusmadi/katalogYukleniyor/katalogYuklenemedi/cogaltFiyatTipiYok`, `satis.cariGun/cariKrediLimitiAsildi/cariBorcUyari`, `faturaKalemleri.hizliEkleIpucu/barkodBulunamadi`). Aynı hata Satis.vue'daki `·` ayracını da bozmuştu; düzeltildi.
   > **Süreç kuralı:** Türkçe metin içeren script'ler artık PowerShell'den **UTF-8** (veya doğrudan `write` aracı) ile yazılır; `-Encoding ASCII` kullanılmaz.
2. **Öneri rozeti stilsiz kalmıştı.** `.stok-opsiyon-stok` kuralı bileşenin `scoped` stilindeydi; AutoComplete öneri listesi **body'ye teleport** edildiği için scoped kural oraya ulaşmaz → rozet çıplak kalıp ürün adı/fiyatla çakışıyordu. Kural `assets/app.css`'e (global) taşındı.
3. **Quick-add satırı sıkışıktı.** Barkod alanı 150px'lik bir kolondaydı ve yalnız `720px` breakpoint vardı; 720–1150px arasında 6 kolon taşıyordu. Yeni düzen: **barkod kendi satırında tam genişlik** (`grid-column: 1 / -1`), kalan kontroller ikinci satırda; **`@media (max-width: 1150px)`** ara kırılımı eklendi.

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1440/1440** · `build` başarılı · Docker frontend imajı yeniden derlendi (Traefik).

### Aşama 7 — İyileştirme turu: 8 sorun (tamamlandı)

Kullanıcı tek tek saydığı 8 düzeltmeyi onayladı. Amaç yerleşim netliği ve **tek tutarlı vurgu rengi**.

1. **Tek vurgu rengi (teal).** Ekranda üç ayrı accent vardı (PrimeVue indigo, `p-button-success` yeşili, `--accent` teal). PrimeVue preset `primary` indigo→teal (`main.js`) ve Tailwind `brand`→teal (`tailwind.config.cjs`) yapıldı; `p-button-success` kullanımları (`Satis.vue` Yeni Satış + Tahsilat Al, `FaturaKalemleri.vue` Ekle) varsayılan primary'e çekildi. `Satis.vue` KPI renkleri teal ailesine (`#14b8a6`/`#0d9488`/`#2dd4bf`) alındı; açık kalan/alacak `#ef4444` semantik kırmızı olarak korundu.
2. **Hızlı ekle satırı: tek sıra + etiketli.** Her alan `.hizli-alan` sarmalayıcısında, üstünde etiket (`faturaKalemleri.etiketBarkod/etiketStok/etiketAdet/etiketFiyat/etiketKdv`). `align-items: end` ile kolonlar hizalı; **Aşama 6'daki barkod tam-satır kuralı kaldırıldı** (artık normal kolon).
3. **Barkod ikon payı.** `.hizli-barkod :deep(.p-inputtext) { padding-left: 2.25rem }` — `IconField` ikonu placeholder üzerine biniyordu.
4. **Kompakt boş durum.** Tablo `#empty` içindeki global `EmptyState` (88px daire + 48px dolgu) yerine `.kalem-yok-tablo` (satır içi, kompakt). Global bileşen başka sayfalarda bozulmadı.
5. **Özet sağda ve kompakt.** `.summary-box` `margin-left: auto; width: fit-content; min-width: 300px`.
6. **Footer her zaman görünür + pasif neden.** `Satis.vue` diyalogu `content-max-height="none"` (AppDialog/app.css flex düzeni içeriği viewport'a sığdırır, footer `flex-shrink:0` ile sabit). Birincil buton pasifken `.footer-neden` metni nedeni yazar (`tamamlaNeden`/`tamamlaAktif` computed); tooltip direktifi projede kayıtlı olmadığı için görünür metin + native `title` kullanıldı.
7. **İ18n.** Yeni etiket anahtarları hem `tr.json` hem `en.json`'a eklendi; parity 4937=4937.
8. **Barkod odak.** Hızlı ekle barkod alanına `autofocus` + bileşen mount'unda `nextTick(() => barkodInput.value?.focus())` (PrimeVue `v-focustrap` ilk odağı kapabileceği için).

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1460/1460** (92 dosya, `redteam-faz10-yeni-satis-modal.spec.js` +19) · `build` başarılı · Docker frontend imajı yeniden derlendi, `footer-neden` içeren yeni bundle Traefik'te sağlıklı. (E2E ertelendi.)

### Aşama 0 — Test güvenlik ağı (tamamlandı)
- `src/components/__tests__/FaturaKalemleri.spec.js`: **23 mount testi** (kalem ekleme, barkod, çoğalt, sil, stok uyarıları, toplamlar). PrimeVue `DataTable`/`Column` gerçek davranışı taklit eden stub'la satır hücreleri render edilir.
- `src/components/__tests__/AppDialog.spec.js`: 8 test (prop/slot sözleşmesi + kaydırma kuralı).
- `redteam-faz4-satis-akisi.spec.js`: davranış testiyle kapsanan `FaturaKalemleri` kuralları işaretlendi; `Satis.vue`'ya özgü kurallar korundu.

### Aşama 1 — Pencere (tamamlandı)
**Kök neden:** `AppDialog` içerik alanına `max-height` veriyor ama **`overflow` vermiyordu**; PrimeVue varsayılanında da yok. Bu yüzden yükseklik aşılınca içerik **kaydırılamıyor, kırpılıyordu**.
- `AppDialog`: `.p-dialog-content`'e `overflow-y: auto` + `overscroll-behavior: contain`; `closeOnEscape` prop'u.
- `Satis.vue` ve `Faturalar.vue` (ham `Dialog` → `AppDialog`'a taşındı): `1280px` genişlik, `min(84vh, 900px)` içerik yüksekliği, Esc ile kapanma kapalı (form verisi kaybını önler).
- **Not:** 1280px, kalem tablosunun ~986px'lik minimum genişliğini karşılar; yatay kaydırma ihtiyacı ortadan kalkar.

### Aşama 2 — Stok seçimi (tamamlandı)
- **İki arama yüzeyi tek yola indirildi**: hızlı ekleme satırı + **barkod**. Satır içi açıklama araması kaldırıldı; açıklama artık serbest metin (her iki ekranda).
- **Barkod alanı**: okutup Enter → kalem anında eklenir; bulunamazsa panel içinde uyarı (sessiz yutma yok).
- Öneri satırına **mevcut stok adedi** eklendi (stoksuzsa kırmızı).
- İşlevsiz `dropdown` oku kaldırıldı (boş sorguda listeyi boşaltıyordu — HızlıSatış'taki hatanın aynısı).
- `stok-sec` olayı ve iki ekrandaki `stokSatirSecildi` kaldırıldı.

### Aşama 3 — Cari seçimi (tamamlandı)
- Öneri satırı: ad + **vergi no** (DTO alanı `vergiNumarasi`; kod yanlışlıkla `vergiNo` okuyordu → hiç görünmüyordu) + telefon.
- **Seçili cari kartı**: bakiye (borç kırmızı / alacak yeşil), kredi limiti, vade, **adres** ve risk uyarısı (borç ≥ limit → kırmızı). Düzenleme modunda cari `cariHesapCoz` ile tam çözülür.
- Backend değişikliği gerekmedi (DTO'da tüm alanlar mevcut).

### Aşama 4 — Düzenleme/silme (tamamlandı)
- Silme artık **onay** ister (yanlış tıklama veri kaybı yaratmaz) ve ardından **8 sn geri-al bandı** çıkar; "geri al" kalemi **eski konumuna** koyar.
- Satır seçimi + **`Del`** ile silme (odak metin alanında değilken).
- Ebeveynler (`Satis.vue`, `Faturalar.vue`) `@geri-al` olayını işler.

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1437/1437** · `build` başarılı. (E2E ertelendi.)

## POS / Hızlı Satış Revizyonu (2026-10)

Kasa ekranında iki ayrı şikâyet işlendi: **malzeme ekleme/satış akışı karışık** ve **kod düzenlenmesi zor**. `HizliSatis.vue` 4057 satırdı (template 884 / script ~1980 / CSS ~1168, 3 ayrı `<style>` bloğu, 93 `ref`, 14 `localStorage` anahtarı, `handlePosKeys` 146 satır).

**Asıl teknik bulgu:** POS testleri kodu değil **metni** doğruluyordu — `handlePosKeys`'in ~25 satırı kelime kelime pin'liydi. Bu yüzden refactor önünde test vardı; yani "düzenlenmesi zor" şikâyetinin ikinci yarısının kökü test altyapısıydı.

Onaylanan kurallar: katalog **sunucu taraflı** aranacak (200 ürünlük istemci tavanı kalkacak); stokta fazlası **satılamayacak**; kg/m² gibi birimlerde adım **0.5**; **F9/F10 yalnızca ödeme durumunu** değiştirecek; kırılgan metin-tarama assertion'ları **davranış testine çevrilecek / uygulama detayıysa silinecek**.

| Aşama | Kapsam | Durum |
|---|---|---|
| **0** | Test güvenlik ağı (çalışma zamanı kodu değişmeden) | ✅ bitti |
| **1** | Kod düzeni: mantık `usePosSepet`/`usePosOdeme`/`usePosKatalog`/`usePosTercih` composable'larına, `fisiYazdir` → `utils/posFis.js`, CSS → `assets/pos-hizli-satis.css`, klavye → gruplanmış handler tablosu; ölü state ve `surklenenUzerinde` yazım hatası | ✅ bitti (1.5–1.7 Aşama 6'da tamamlandı) |
| **2** | Adet/miktar: `PosAdetGirisi.vue`, tek `miktarDegistir`, `[1, stok]` tavanı, ondalık adım, `change`/`blur`/`Enter` commit | ✅ bitti |
| **3** | Malzeme arama: `GET /api/stoklar/filtreli` sayfalı katalog, `gruplama-dagilimi` çip sayaçları, tek arama yüzeyi, ayrışmış yükleme/boş/hata durumları | ✅ bitti |
| **4** | Satır düzenleme/silme: aynı `stokId`+`fiyatTipi` çakışmasında birleştirme, fare/klavye seçim tek kaynak, adet penceresi tıklanan kartın yanına | ✅ bitti |
| **5** | Ödeme/tamamlama: satır içi doğrulama + panel otomatik aç/kaydır/odaklan (gizli zorunlu teslimat alanı), F9/F10 güvenli, ödeme paneli sadeleştirme | ✅ bitti |

Her aşamada yeşil kapı: `npm run lint` · `npm run i18n:check` · `npm run test` · `npm run build` · POS Cypress spec'leri.

### Aşama 0 — Test güvenlik ağı (tamamlandı)

- **Kırık test düzeltildi:** `redteam-faz4-pos-klavye.spec.js` içindeki "useKisayollar ipucu eylemini destekliyor" denetimi `useKisayollar.js`'in `?` bloğunun **ilk 400 karakterini** okuyordu; yorum satırı eklendiği için kırılıyordu (mantık doğruydu, mantık değişmedi). Süslü parantez dengesiyle blok çıkaran `blokBul()` yardımcısı yazıldı; artık yorum eklendiğinde test kırılmıyor.
- **6 yeni mount test dosyası, 120 yeni test:** `PosSepetPaneli` (25), `PosOdemePaneli` (24), `PosFisOnizleme` (22), `PosUrunKarti` (18), `PosDialogs` (16), `PosMusteriPaneli` (15). Bu 7 POS bileşeninin **hiçbirinde** mount testi yoktu; props/emits/erişilebilirlik sözleşmeleri artık sabit.
- **Metin-tarama assertion'ları sınıflandırıldı:** yeni mount testlerinin sahiplendiği kurallar silindi; `HizliSatis.vue` içi kurallar blok-kapsamlı denetime çevrildi (yorum/sıra değişimine dayanıklı) ve her birine taşınacağı composable notlandı; çift `defineEmits` kuralı tek dosyadan **tüm `.vue` dosyalarını tarayan** mimari denetime genelleştirildi.
- **Bilinçli silinenler:** `stokStore.getAll({ size: 200 })` değerine kilitlenen denetim (kuralı değil *tavanı* koruyordu; Aşama 3'te tavan kalkıyor) ve `:min-length="2"` + `:delay="0"` tek satırına kilitlenen denetim (yerine çapraz dosya kuralı geldi: `:delay` tanımlıysa 0 olmalı).
- **Karakterizasyon notu:** `PosMusteriPaneli` testleri teslimat adresinin yalnızca şoför seçiliyken render edildiğini (Aşama 5'in "gizli zorunlu alan" hedefi) ve `PosFisOnizleme` fiyatsız fiş modunun tüm tutar satırlarını gizlediğini bilinçli olarak sabitliyor.

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` 1068/1068 (77 dosya) · `build` başarılı · POS Cypress 38/38 (`hizli-satis` 25, `redteam-faz2` 6, `redteam-faz5-sepet-ust-uste` 7). Bu aşamada **çalışma zamanı kodu değiştirilmedi** — yalnızca test dosyaları.

### Aşama 1 — Kod düzeni (1.1–1.4 tamamlandı)

`HizliSatis.vue` **4043 → 2654 satıra** indi (script 1974 → ~1750). Kullanıcıya **görünür hiçbir değişiklik** yok; amaç dosyayı düzenlenebilir kılmaktı.

| Adım | Ne yapıldı | Sonuç |
|---|---|---|
| **1.1 CSS** | `<style scoped>` bloğu (1159 satır) → `assets/pos-hizli-satis.css`, `<style scoped>` UZERINDEN `@import` ile geri bağlandı | Scoped semantik **kanıtlandı**: build çıktısında kurallar `[data-v-…]` ile scoped kaldı, genel adlar (`.field`, `.required`) sızmadı |
| **1.2 Fiş** | 98 satırlık `fisiYazdir` (içinde gömülü `<style>` + 25 satır HTML şablonu) → saf `posFisHtml()` fonksiyonu (`utils/posFis.js`) | **+30 birim test**; dosyanın "üçüncü `<style>` bloğu" görüntüsü gitti |
| **1.3 Tercihler** | 14 `localStorage` anahtarı ve **DÖRT farklı kalıcılık yöntemi** (`watch` / `@change` / doğrudan `setItem` / hiç yazılmamış) → `usePosTercih` | **+22 test**; ipucu anahtarı artık 3 yere değil 1 yere yazılıyor |
| **1.4 Klavye** | 146 satırlık `handlePosKeys` (25+ kısayol, iç içe `if`) → `usePosKisayollar` içinde **7 adlandırılmış grup** + tek sıralama listesi | **+55 davranış testi** |

**Öğrenilen kurallar (kalıcı yorumlarla belgelendi):**
- **Fonksiyon tuşları her zaman önce**: ızgara modu "oda" gibi davranıp o an basılan *her* tuşu yutar; F tuşları yine de çalışmalı.
- **Yazarken koruması sıradadır**: harf kısayolları (`n/k/h/t/p/g/d`) `girdideMi` kontrolünden **sonra** gelir. Koruma kaldırılırsa ürün adı yazarken `n` ödeme yöntemini değiştirirdi.
- **`?` yalnızca `useKisayollar`'a aittir**: iki handler da capture fazında `window`'da olduğu için `?` burada da ele alınsa ipucu iki kez açılıp kapanırdı (net sonuç: hiçbir şey olmazdı). Bu, `usePosKisayollar` context'inde `ipucuToggle` **olmadığı** anlamına gelir.
- **`girdidenIzgaraya` en başta**: metin alanındaki `↓`; F tuşlarıyla çelişemediği için sıralama değişikliği davranışı etkilemez.
- `girdideMi` artık gerçek `boolean` döndürüyor (`Boolean(...)` ile sarıldı; `el.isContentEditable` tanımsızken `undefined` dönüyordu).

**Aşama 1'de kazanılan gerçek davranış düzeltmeleri:**
- `girdidenIzgaraya`, `fonksiyonTuslari`, `altOklar`, `izgaraModu`, `sepetGezinme`, `yazarkenKoru`, `satirSil`, `harfKisayollari` artık **tek birim test dosyasında saf fonksiyonlar**; `window` dinleyicisi kurmadan, mount yapmadan doğrulanıyor.
- Aşama 0'ın kırılgan testleri artık doğru dosyayı tarıyor: `redteam-faz4-pos-klavye.spec.js` yalnızca view tarafındaki sözleşmeyi denetliyor, tuş→eylem eşlemesi `usePosKisayollar.spec.js`'te.

**Bilinen yan etki / düzeltilen regresyon:** HEAD sürümüne geri dönüşte commit edilmemiş "başarılı ekleme toast'unu kaldır" değişikliği kayboldu ve `redteam-faz5-sepet-ust-uste` 2 testi kırıldı (her barkod okutmada "Ürün Eklendi" bildirimi çıkıyordu, bildirimler sağ paneli örtüyordu). `barkodTarandi` içindeki iki başarı toast'u kaldırılarak düzeltildi; hata/uyarı bildirimleri korunuyor.

**Ertelenenler (1.5–1.7) ve gerekçesi:** `usePosSepet` / `usePosOdeme` / `usePosKatalog` çıkarımı yapılmadı. Bu üç blok sepet satırlarının **toplam hesaplarına, ödeme paneline, ürün ızgarasının template'ine ve kısayol context'ine** doğrudan bağlı; taşıma sırasında template bağlantılarının da değişmesi gerekiyor. Aşama 2 (adet girişi) ve Aşama 3 (sunucu taraflı katalog) bu blokları zaten yeniden yazacağı için, önce onların yapılması hem daha az iş hem daha az regresyon demek.

### Aşama 2 — Adet (miktar) kontrolü (tamamlandı)

**Sorun:** Adet alanı `v-model.number` ile doğrudan state'e yazılıyordu; `min="1"` yalnızca tarayıcı spinner'ını kısıtlıyordu. Sonuç: negatif/0 adet yazılabiliyor, `Enter` hiçbir şey yapmıyordu, depoda 3 olan ürün sepete 500 olarak eklenebiliyordu. Ayrıca `+` butonu geri-al kaydı yazmıyor ve stok kontrolü yapmıyordu; `−` butonu miktârı 1'de düşünce **satırı sessizce siliyordu**; kg/m² ürünlerde adım hep 1'di.

**Tavan kaynağı doğrulandı:** Backend `FaturaService` satışta `Stok.miktar` ile karşılaştırıp yetersizse `"Yetersiz stok!"` ile reddediyor. `Stok.miktar` tek global değerdir (depo bazlı değil), yani POS'un zaten elinde olan `StokDTO.miktar` **birebir doğru tavan** değeridir.

| Parça | Ne |
|---|---|
| `utils/posAdet.js` | Saf kurallar: `adimBirimIcin`, `miktarDogrula`, `adimla`, `adimaYuvarla`, `ADET_SORUN`. **+38 test** |
| `components/PosAdetGirisi.vue` | `−` / girdi / `+` tek bileşende. **+21 test** |
| `HizliSatis.vue` → `miktarDegistir(idx, istenen, mod)` | **TEK giriş noktası**: doğrulama, stok tavanı, geri-al kaydı, satır vurgusu ve kullanıcı bildirimi |

**Kazanılan davranış:**
- Buton, satır içi girdi (`change`/`blur`/`Enter`) ve klavye (`Alt+↑↓`) **tek yoldan** geçer → stok tavanı ve geri alma hepsinde aynı çalışır.
- **Negatif / 0 / harfli adet** engellenir ve sessizce düzeltilmez: kullanıcı bilgilendirilir.
- **Stokta fazlası satılamaz** (onaylanan kural). Aşımda adet tavana kırpılır ve uyarılır; `−` butonu 1'de satırı silmez.
- **Ondalık adım 0.5**: kg/m²/m³/lt gibi ölçülen birimlerde yarım adım, tam sayı birimlerde 1. Adımlar Türkçe/küçük harf varyasyonlarına duyarlı.
- **Geri al penceresi artık adet değişikliğini de kapsar** (`+` butonu da geri alınabilir).
- Aynı ürünün **üstüne** eklemede tavan toplam üzerinden kontrol edilir (sepette 2 + istenen 5, stok 3 → 3).
- **Barkodla stoksuz ürün** artık sepete giremiyor; kart tıklamasındaki gibi uyarılıyor.

**Tasarım kararı — bilesen adedi kendisi değiştirmez:** `PosAdetGirisi` yalnızca **olay yayar**, değeri `miktar` prop'undan okur. Doğrulama üst tarafta yapılır. Böylece üst taraf bir değişikliği reddederse (stok aşımı) girdi **kendiliğinden eski değerine döner ve kırmızıya döner**; "yazdığım değer kaydedilmedi" durumu görünür olur. Bileşen kendi adedini yazsaydı ekrandaki sayı ile gerçek miktar ayrılırdı.

**İki gerçek hata yakalandı ve düzeltildi:**
- Bileşende ilk değer `String(...)` ile kurulduğu için "değiştirmeden Enter" commit'i **string**, yazıp Enter **number** gönderiyordu → değer tutarlı sayıya çekildi.
- `miktarAzalt` artık adet 1'de satırı silmiyor (veri kaybı).

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1235/1235** · `build` başarılı · E2E **41/41** (`hizli-satis` 25, `redteam-faz5-sepet-ust-uste` 7, `redteam-faz2` 6, `dialog-layout` 3).

### Aşama 3 — Malzeme arama / katalog (tamamlandı)

**Sorun (senin "stoktan malzeme ekleyip satış yaparken zorlanıyorum" şikâyetinin asıl kökü):** Katalog POS'a ilk açılışta **tek seferde 200 ürün** ile çekiliyordu; arama, kategori/marka/stok grubu filtreleme ve "sadece stokta" filtresi **bu 200 ürün üzerinde yerel** olarak çalışıyordu. Sonuç:

- **200. üründen sonraki hiçbir malzeme POS'ta bulunamıyordu.** Kasiyer ürünün stokta olduğunu biliyor, POS "bulunamadı" diyordu.
- Kategori/marka/stok grubu seçenekleri yalnızca o 200 üründen türetiliyordu → **sayaçlar yanlış**, 200. üründen sonraki gruplara ulaşmak mümkün değildi.
- İstek sürerken ızgara boş görünüyor ve **"ürün bulunamadı"** yazıyordu; hata halinde de aynı mesaj çıkıyordu. Kasiyer malzemenin olmadığını sanıp aramaya devam ediyordu.
- "Daha fazla" butonu yerel listeyi 60'ar büyütüyordu, yani 200'de bitiyordu.

**Çözüm — katalog artık sunucu taraflı ve sayfalı:**

| Parça | Ne |
|---|---|
| `composables/usePosKatalog.js` | Sayfalı sunucu araması, filtre parametreleri, durum ayrımı, yarış koruması · **+26 test** |
| Backend `GET /api/stoklar/filtreli` | **`sadeceStokta`** parametresi eklendi (POS filtresi sunucuda çözülüyor) |
| Backend `GET /api/stoklar/gruplama-dagilimi` | **`markalar`** dağılımı eklendi (kategori ve stok grubu ile simetrik) |

**Kazanılan davranış:**

- **200 ürünlük tavan kalktı**: katalog `GET /api/stoklar/filtreli` ile sayfalı gelir, "daha fazla" sonraki sayfayı ister.
- Arama metni, kategori, marka, stok grubu ve "sadece stokta" **sunucuya gider**; istemcide filtreleme tamamen kaldırıldı (`filtrelenmisUrunler` silindi). Aynı filtrenin hem sunucuda hem istemcide uygulanması "iki kaynak, iki gerçek" durumu yaratıyordu.
- **Tek arama yüzeyi**: yazarken arama kutusu kart ızgarasını da sunucu tarafı aramayla yeniler; öneri listesi tam barkod/stok kodu eşleşmesi için ayrıca sunucudan gelir.
- **Kategori çipleri gerçek sayaçlarla** gelir (`count(*)` ile tüm katalogdan); her çipte ürün adedi görünür.
- **Yükleme / boş / hata ayrı durumlar**: spinner, "ürün bulunamadı" ve hata + "Yenile" butonu artık birbirinden ayrışır. Izgara `aria-busy` ile duyurur.
- **Sonuç sayacı** artık yerel liste uzunluğu değil, sunucunun gerçek `totalElements` değeridir.
- **Hata durumunda mevcut ürünler boşaltılmaz** — kasiyer elindeki malzemeleri kaybetmez.
- **Yarış koruması**: gecikmeli esenek istek yeni sonucu ezmez.
- Katalog hatası ile filtre dağılımı hatası **ayrıdır**; dağılım gelmezse katalog çalışmaya devam eder.

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1261/1261** · backend `mvn -B test` temiz · E2E **41/41** POS spec'i.

> **NOT (E2E ertelemesi):** Proje hâlâ yapım aşamasında olduğu için Cypress E2E koşuları kullanıcı talebiyle **Aşama 4'ten itibaren ertelendi**; tüm E2E suite'i iş bitiminde toplu çalıştırılacak. Aşama 3'te tespit edilen ve düzeltilen Cypress altyapı sorunu şudur: glob'da `*` **yol ayırıcısını geçmez**, bu yüzden eski `'/api/stoklar*'` deseni `/api/stoklar/filtreli?...` ile eşleşmiyordu (katalog artık alt yola taşındı). Desenler `'**/api/stoklar*'` / `'**/api/stoklar/filtreli*'` olarak düzeltildi.

### Aşama 8 — Dashboard/Stoklar CSS ayrıştırması (tamamlandı)

`Dashboard` ve `Stoklar` `<style scoped>` blokları Aşama 1'de kanıtlanan `@import` yöntemiyle dış dosyalara taşındı.

| View | Önce | Sonra | CSS dosyası |
|---|---|---|---|
| Dashboard | 2598 | **1556** | `assets/dashboard.css` (1053 satır) |
| Stoklar | 2233 | **1791** | `assets/stoklar.css` (453 satır) |

**Scoped semantik korundu (build çıktısından doğrulandı):** `Dashboard-*.css` → 247, `Stoklar-*.css` → 165 `[data-v-…]` kuralı; her iki dosyada **sıfır** öneksiz genel ad. Yani başka ekranlara sızma yok.

Bir kaynak-tarama testi (`redteam-faz3-yetki-ikon.spec.js`) taşınan kuralı `Stoklar.vue`'da arıyordu; `assets/stoklar.css`'e yönlendirildi.

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1401/1401** · `build` başarılı.

### Aşama 7 — Ödeme ve satış sonucu ayrıştırması (tamamlandı)

`HizliSatis.vue` script'inin kalan yarısı iki uyumlu birime ayrıldı.

| Composable | Kapsam |
|---|---|
| `usePosOdeme.js` | İndirim (tutar/yüzde), ödeme durumu (tam/yarım/yok) + odenen tutar senkronu, ödeme yöntemi, taksit, kasa/banka/POS-terminali seçimleri + yükleyicileri, para üstü, POS komisyonu, türetilen `genelToplam`/`kalanTutar`/`odemeDurumText\|Enum\|Severity` |
| `usePosSatisGecmisi.js` | Satış sonucu özeti (dialog), günlük satış geçmişi (F7), son satış iptali |

**Bilinçli tasarım kararı:** Satışı *oluşturan* orkestrasyon (`satisiTamamlaOnaysiz`, `satisBasarili`) **view'da bırakıldı**. Çünkü o akış sepet + ödeme + teslimat + yazdırma + cari olmak üzere ~25 birimi sırayla bağlar; composable'a taşınsaydı 25 bağımlılık enjekte eden bir "god object" olurdu — yani çözmeye çalıştığımız sorunun daha kötüsü. View'in işi zaten modülleri birleştirmektir.

**Yan düzeltme:** Son satış iptalinde, iptal **başarılı olduğu halde** ardından gelen tazeleme (stok/kasa) hata verirse kullanıcıya "iptal başarısız" deniyordu. Artık iptal sonucu ile tazeleme hatası ayrı ele alınır.

**Sonuç:** `HizliSatis.vue` **4043 → 2472 satır** (%39 azalma; script ~1750 → ~1200). Yeni testler: `usePosOdeme` (33), `usePosSatisGecmisi` (15).

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1401/1401** · `build` başarılı.

### Aşama 6 — Sepet çekirdeği ayrıştırması (Aşama 1.5 tamamlandı)

**Amaç:** Aşama 1'de ertelenen "sepet çekirdeği" çıkarımını bitirmek. `HizliSatis.vue` hâlâ 2900 satırdı ve sepet mantığı (satırlar, işlemler, geri alma, toplamlar) 400+ satır olarak view'ın geri kalanıyla iç içeydi.

**Yapılan:** `composables/usePosSepet.js` — sepetin sahip olduğu TEK sorumluluk:

| Grup | İçerik |
|---|---|
| Durum | `sepet`, `aktifSatir`, `vurguluId`, `geriAlSatir`, `geriAlSepet`, `suruklenenIdx`, `suruklenenUzerinde` |
| Toplamlar | `toplam`, `toplamFt3`, `toplamAgirlik`, `agirlikVarMi` |
| İşlemler | `sepeteEkle`, `miktarDegistir`, `miktarAzalt`, `adediSifirla`, `sepetSil`, `satiriCogalt`, `fiyatTipiDegisti`, `sepeteCariFiyatUygula` |
| Geri alma | `geriAlYap` (SATIR penceresi → sepet), `sepetiGeriAlinabilirTemizle`, `sepetGeriAl`, `sepetiSifirla` |
| Sıralama | `suruklemeBasla/Uzerine/Birak/Bitir` |

Bağımlılıklar enjekte edilir: `t`, `bildir`, `seciliMusteri`, `urunFiyatlariniYukleTek`, `cariUrunFiyatGecmisi`. Böylece composable **view'sız, `window`'sız** test edilebilir.

**Sonuç:**
- `HizliSatis.vue`: **4043 → 2395 satır** (%41 azalma). Script bölümü ~1750 satırdan ~1200'e indi.
- Sepet mantığı artık **48 davranış testiyle** doğrudan doğrulanıyor (`usePosSepet.spec.js`) — önceden yalnız view render testleriyle dolaylı görülebiliyordu.
- `utils/posAdet.js` + `utils/posSepet.js` saf kuralları korunuyor; composable bu kuralları sepet ref'ine bağlar.
- `surklenenUzerinde` yazım hatası `suruklenenUzerinde` olarak düzeltildi.

**Süreç notu:** Bu çıkarım sırasında toplu regex tabanlı silme denemesi dosyada kısmi bozulmaya yol açtı; `lint` + parantez dengesi denetimiyle tespit edilip içerik-çapalı, doğrulamalı düzenlemelerle düzeltildi. Ders: bu büyüklükteki SFC'lerde **satır numarasına değil içerik çapasına** dayalı ve her adımda doğrulanan düzenleme yapılmalı.

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1353/1353** · `build` başarılı. (E2E ertelendi.)

### Aşama 5 — Satış tamamlama / ödeme (tamamlandı)

**Sorun (üç ayrı kusur):**

1. **F9/F10 kazara kayıt**: Ödeme durumu tuşları (F9 = peşin, F10 = kısmi) durumu ayarlayıp **ardından satışı anında tamamlıyordu**. Kasiyer ödeme tipini seçerken yanlışlıkla F9'a basması satışı kaydediyor, fiş penceresi açılıyor ve geri dönüşü olmuyordu.
2. **Gizli zorunlu alan**: Teslimat paneli varsayılan **kapalı**; şoför seçilince adres **zorunlu** hale geliyordu ama panel kapalıyken alan *render edilmediği* için hiç görünmüyordu. Kasa duruyor, toast çıkıyor, kullanıcı paneli elle aramak zorunda kalıyordu.
3. **Doğrulama yalnızca toast**: Hangi alanın eksik olduğu ekranda görünmüyordu.

**Çözüm:**

| Parça | Ne |
|---|---|
| `usePosKisayollar` | F9/F10 artık **yalnızca** ödeme durumunu değiştirir; `satisiTamamla` bağlamdan çıkarıldı · **+3 test** |
| `hataGoster` / `hataTemizle` / `hatalar` | Alan bazlı hata durumu; ilgili panel otomatik açılır, alan kırmızıya döner, altında açıklama çıkar |
| `watch(seciliSofor)` | Şoför seçilince teslimat paneli **otomatik açılır** |
| Panel `hatalar` prop'u | `PosMusteriPaneli` (teslimat adresi) + `PosOdemePaneli` (taksit) satır içi hata gösterir |
| `odemeAktif` computed | Ödeme panelindeki 6 tekrarlayan koşul adlandırıldı (davranış aynı, okunurluk arttı) |

**Kazanılan davranış:**
- **F9/F10 artık satışı tamamlamaz** — satışı bitirmek için açık bir eylem gerekir (`Ctrl/Cmd+S` veya "Satışı Tamamla" butonu). Kazara kayıt riski kalktı.
- **Şoför seçilince adres alanı anında görünür**; gizli zorunlu alan kalmadı.
- Doğrulama hatası artık **satır içi**: alan kırmızı, altında açıklama; alan doldurulunca hata kendiliğinden temizlenir.
- Hata halinde panel otomatik açılır ve ilgili alana **odaklanır** (kasa akışı kesilmez).
- Müşteri eksikliği de ilgili paneli açıp müşteri moduna geçer.
- Korunanlar: sepet-boş ve onay adımı doğrulamaları, taksit zorunluluğu, kredi limiti onayla-tekrar-dene, çevrimdışı kuyruk.

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1305/1305** · `build` başarılı. (E2E ertelendi.)

### Aşama 4 — Satır düzenleme / silme (tamamlandı)

**Sorun:** Satır düzenleme akışında üç somut kusur vardı:

1. **Duplicate satır**: `Çoğalt`, aynı ürünün *aynı* fiyat tipiyle ikinci satırını açıyordu. Karttan yeniden ekleme `find` ile yalnızca **ilk eşleşmeyi** bulduğu için kopyadaki miktar artmıyordu → kasiyer "ekledim ama artmadı" diyordu.
2. **Aktif satır senkronu**: Satır içindeki düğmeler `@click.stop` ile kullanıldığı için klavye odağı **başka satırda** kalıyordu; bir satırı tıklayıp `Del`'e basmak **yanlış satırı siliyordu**.
3. **Adet penceresi**: `position: fixed` ama `top/left` yoktu → tıklanan karttan bağımsız, ekranın ortasında açılıyordu.

**Çözüm:**

| Parça | Ne |
|---|---|
| `utils/posSepet.js` | `sepetSatiriBul`, `kullanilanFiyatTipleri`, `sonrakiFiyatTipi`, `sepetteToplamAdet` — saf, birim testli · **+13 test** |
| Aktif satır sarmalayıcısı (`satirAktifYap`) | Tüm satır eylemleri önce aktif satırı hizalar |
| Adet penceresi konumu | Sağ tık noktasından (yoksa odaklı kart kutusundan) hesaplanır, ekran dışına taşmaz |

**Kazanılan davranış:**
- **Satır kimliği `(stokId + fiyatTipi)`** olarak netleşti: aynı ürün + aynı fiyat tipi tek satırda birikir; farklı fiyat tipi ayrı satırdır (zaten "çoğalt"ın varlık sebebi).
- **`Çoğalt` aynı fiyat tipini tekrarlamaz**: kullanılmayan ilk fiyat tipiyle yeni satır açar, fiyatı da o tipe göre ayarlar. Alternatif yoksa **çoğaltmaz** ve kullanıcıyı bilgilendirir.
- **Zenginleştirme hatası düzeltildi**: fiyat listesi / cari son-alış bilgisi artık `(id+fiyatTipi)` ile bulunan satıra yazılır (önce iki fiyat tipi varken **yanlış satıra** yazılıyordu).
- **Kart rozeti** aynı ürünün **tüm** satırlarını toplar (önce yalnız ilk satırı gösteriyordu).
- **Tıkla → `Del`** artık doğru satırı siler; fare ve klavye seçimi senkron.
- Adet girdisine **odaklanınca metin seçilir**; `1` → `20` yazmak için önce silmek gerekmez.
- Adet penceresi **tıklanan kartın yanında** açılır (konum sınırlandırılmış).

Doğrulama: `lint` temiz · `i18n:check` temiz · `test` **1290/1290** · `build` başarılı. (E2E ertelendi.)

## Dalga 0 — Güvenilirlik ve Veri Bütünlüğü (tamamlandı)

Her faz küçük tutuldu; faz sonunda tam kapı (lint · i18n · test · build · Docker sağlık) çalıştırıldı.

| Faz | Konu | Sonuç |
|---|---|---|
| 0.1 | `client.js` sessiz hataları (`hataYayinla`, bağlantı/zaman aşımı/sunucu ayrımı, çevrimdışı bayrağı) | spec 11→18 |
| 0.2 | `MaasBordroService` kasa ödemesi dashboard cache'ini temizlemiyordu | test 12→14 |
| 0.3 | Tahsilat idempotency (`X-Idempotency-Key` + çift gönderim guard'ı) | controller 2→6, dialog 1→4 |
| 0.4 | Tahsilat dönem kilidi: güvenlik `hareketOlustur` içindeydi, mesaj yanlıştı | test 8→10 |
| 0.5 | Saha portalı çevrimdışı imzalı teslimat kuyruğu | spec 1→4 |
| 0.6 | Export/rapor uçlarına 180 sn timeout (tek yerden, URL deseni) | spec 18→21 |

Ayrıca: `docker-compose.yml` yedekleme şifresi hatası (tüm yedekler başarısızdı) ve `BackupService` yarım dosya/boş gzip kabulü düzeltildi.

## Dalga 1 — Performans ve PWA (tamamlandı)

| Faz | Konu | Ölçüm |
|---|---|---|
| 1.1 | `RaporService.stokDegerleme` N+1 → tek sorgu | 50 stok, `times(1)` + `never()` |
| 1.2 | V163 indeks `(sirket_id, iptal, hareket_tarihi DESC)` | 16.807 ms → **0.149 ms** (~113x) |
| 1.3 | `KpiKart` SparkLine'ı async (chart-vendor 181.8 KB) | Satis/Uretim/Gorunumler360 |
| 1.4 | `sw.js` activate: blanket cache silme yerine yalnız `raspel-eski-*` | 2 test |
| 1.5 | `IadeService.tumunuGetir` N+1 → `findByIadeIdIn` | 27→29 |

## Dalga 2 — Güvenlik ve Veri Bütünlüğü (tamamlandı)

**Yöntem notu:** Her denetim maddesi kodla doğrulandı. 5 maddenin 3'ü **abartı/yanlıştı** ve raporda düzeltildi; gerçek açıklar denetimin işaret etmediği yerlerdeydi.

| Faz | Konu | Sonuç |
|---|---|---|
| 2.1 | PDF rapor uçları — aktif açık **yoktu**; MUHASEBE sınıf kuralında eksikti (muhasebeci PDF basamıyordu) | SecurityConfig 9→15 |
| 2.2 | `AuditAspect` kapsamı 16→51 desen (depo, bordro, poz, dönem kilidi, mutasyonlar) | 7 test |
| 2.3 | Bordro ayarı: oran sınırsızdı; bozuk dilim JSON'u herkese sessizce %15 uyguluyordu | test 7→14 |
| 2.4 | `/api/import` alan bazlı yetki (STOK/CARI/FINANS/FATURA `_WRITE`) + MUHASEBE erişimi | 15→24 |

Kritik ders: method-level `@PreAuthorize` class-level'ın **yerine geçer** (birleşmez). Faz 2.4'te rol filtresi metot ifadelerinin içine de yazıldı; SAHA senaryosu bu hatanın testte **kırmızı** olduğunu gösterdi.

Bilinçli ertelendi: `SirketService.konsolideOzet` 6×N (N küçük) · Dashboard 11 grafiğinin ayrıştırılması (görsel doğrulama yok) · Raporlar'ın kalan sekmeleri.

Doğrulama: backend **1664/1664** (1 skip) · frontend **1534/1534** · lint/i18n temiz · build başarılı · Docker healthy.

## Dalga 3 — Premium UX ve Veri Bütünlüğü (tamamlandı)

**Önceliklendirme yöntemi:** Denetim maddeleri sayı odaklıydı ve çoğu abartıydı. Her fazda gerçek sayım yapıldı; 5 maddeden 3'ü kapandı.

| Faz | Konu | Gerçek bulgu |
|---|---|---|
| 3.1 | Geri alınamaz işlem onayı | 45 silme çağrısının **42'sinde onay zaten vardı**; onaysız 3 gerçek riskti (şirket, API token, AI config) |
| 3.2 | Çift gönderim engeli | "21 view" değil: 35 view'da bayrak var, 24 korumalı, **11 korumasız**. Asıl risk `Faturalar` (Enter ile iki kez kayıt) |
| 3.3 | `ListeDurumu` bileşeni | 54 view'de bayrak var, yalnız 5'i iskelet basıyor → veri gelmeden "kayıt yok" |
| 3.3a | Bileşene geçiş | `Kategoriler` store loading'i hiç kullanmıyordu; `IskontoKurallari` hata halinde "kayıt yok" gösteriyordu |
| 3.4 | Ham tablo → ortak tablo | **Sayı tersiymiş**: ham `<table>` 7, `DataTable` 62 (zaten ortak). Kalan 7'nin hepsi gerekli (yazdırma/termal fış/AI/RBAC) |
| 3.5 | Erişilebilirlik | Odak tuzağı PrimeVue 4'te var. Gerçek açık: **yalnız `v-tooltip` olan 3 ikon buton** ekran okuyucuya ad taşımıyordu |

### Kapanan kurallar (regresyon kalıcı)
- `ciftGonderimKurali.spec.js` — kritik view listesi kural gibi test ediliyor
- `ikonErisilebilirlik.spec.js` — **hiçbir** ikon-only buton etiketsiz kalamaz
- `listeDurumuKullanimi.spec.js` — durum önceliği (iskelet > hata > boş) kaynakta sabit

### Bilinçli ertelendi
`TeklifListesi` kendi durum yönetimiyle `ListeDurumu`'na geçecek · kalan ~20 view'in boş durum metni ayrı çalışma gerektiriyor · vitest config'inde `PrimeVueResolver` yok, bu yüzden PrimeVue bileşenlerinin DOM'u mount testinde doğrulanamıyor.

Doğrulama: frontend **1578/1578** (108 dosya) · backend **1664/1664** · lint/i18n temiz · build başarılı.

## Dalga 4 — Şifre Kasası (tamamlandı)

Kullanıcı talebi: şifreleri unutmamak için not alınacak bir kasa; herkes kendi şifresini yazabilsin, ayrıca şirket geneli paylaşılan şifreler seçilebilsin.

**Güvenlik modeli (onaylanan tasarım):**

| Kapsam | Yazan | Okuyan | Şifreyi açan |
|---|---|---|---|
| Kişisel | kaydi tutan kullanici | kaydi tutan kullanici | sahibi |
| Şirket + Sadece yönetici | ADMIN | herkes | yazan + ADMIN |
| Şirket + Şirkette herkes | ADMIN | herkes | **herkes** (ör. ofis Wi-Fi) |

- Şifreler **düz metin saklanmaz**; mevcut `util/AesGcmUtil` (AES-256-GCM) ile şifrelenir. Aynı şifre iki kez kaydedilse bile cipher farklıdır (rastgele IV).
- Liste/özet uçları şifre metnini **dönmez**; açma yalnız `GET /{id}/sifre` ile, `Cache-Control: no-store` başlığıyla ve **her açma denetim izine** (`SIFRE_GORUNTULENME`) yazılarak yapılır.
- Yetki yoksa varlık sızdırmamak için 404 döner.
- Anahtar (`APP_VAULT_ENCRYPTION_KEY`, AI anahtarından **ayrı**) yoksa kasa sessizce geçici anahtar üretmez; açık hata verir. Prod'da anahtar yoksa uygulama başlamaz (`ProdGuvenlikKontrolu`).
- **Arşivleme (soft delete):** fiziksel silme yok; kayıt `aktif=false` olur ve geri alınabilir. Denetimde "SIL" değil "ARSIVLE" olarak görünür.
- **Geçerlilik:** sabit 14 gün uyarı eşiği; `SÜRESİZ/GECERLİ/SURE_YAKLASTI/SÜRESİ_BİTTİ`. Şifre metni değişmedikçe süre referansı kaymaz. Arşivlenen kayıtlar uyarıya girmez.

**Kapsam:** V164 migration (`sistem.sifre_kasa` + 2 indeks) · entity/repository/DTO/servis · 7 uçlu controller (`hasAnyRole('ADMIN','USER','MUHASEBE')`; SAHA/DRIVER 403) · sidebar süre rozeti · kişisel/şirket sekmeleri, kategori+arama+durum filtreleri, göz + panoya kopyala, onaylı arşivleme/geri alma.

**Testler:** 1664→**1718** backend (servis 40, controller 7, güvenlik +5, audit +1, prod güvenlik +1) · 1578→**1602** frontend (view 16).
Kırmızı doğrulama: servis 3 mutasyon → 14 kırmızı · rol kapısına SAHA/DRIVER → 2 kırmızı · audit deseni + çift gönderim guard'ı → 1'er kırmızı.

**Operasyon:** `APP_VAULT_ENCRYPTION_KEY` `.env`'e üretildi (gitignore'da). Bu anahtar kaybolursa kasaya kaydedilen şifreler kalıcı olarak çözülemez.

## Dalga 5 — Hata Avı ve Kitaplık (tamamlandı)

Kullanıcı geri bildirimi: bir "kayıt sorunu" ve iki yeni özellik (yer imleri, snippet).

### 5.1 — PostgreSQL `lower(bytea)` hatası (kritik)
**Belirti:** Adres Defteri / Siparişler / Bordro **arama** yolunda ve Şifre Kasası **Şirket sekmesinde** 500. Normal listeler çalışıyordu.
**Kök neden:** `LOWER(CONCAT('%', :q, '%'))` kalıbı Postgres'te parametreyi `bytea` olarak çözüyordu (`function lower(bytea) does not exist`), q NULL olsa bile. **H2 bu kalıbı tolere ettiği için tüm testler yeşil kalmıştı.**
**Çözüm:** Projenin kanıtlı idiomu — deseni `AramaTemizleyici.like(q)` ile üretip `LOWER(col) LIKE :q ESCAPE '\\'`. 4 repository (SifreKasa, AdresDefteri, Siparis, MaasBordro) düzeltildi.
**Regresyon testi:** `PostgresEntegrasyonTest` (Testcontainers, gerçek PostgreSQL) — bu hata sınıfı için **tek doğru yer**.

### 5.2 — "Uygulama açılmıyor" → bayat istemci önbelleği
**Belirti:** Deploy sonrası boş/asılı ekran. Sert yenileme çözüyordu → kaynak bayat service worker/önbellek.
**Çözüm:** (a) `kurtarma.js`'e **boot watchdog** — Vue mount olmazsa (`#app-loading` kalırsa) bir kez önbelleği temizleyip yeniler; (b) Workbox cache adları `__APP_VERSION__` ile sürümlendi; `activate` eski sürüm + legacy önbellekleri siler.

### 5.3 — Kitaplık (yer imleri + snippet)
Tek modül, iki sekme. Şifre kasasının kapsam/görünürlük/arşiv modelini yeniden kullanır; **sır içermediği için** şifreleme/no-store/açma-denetimi yoktur.
Kapsam: KISISEL (sahibi) · GLOBAL+SAHIS (yalnız ADMIN) · GLOBAL+TUMU (herkes); GLOBAL yazımı yalnız ADMIN. Arama sorgusu en baştan güvenli idiomla yazıldı.

Doğrulama: backend **1755/1755** · frontend **1625/1625** · lint/i18n temiz · build başarılı · V164+V165 canlıda · Docker healthy.
Kırmızı doğrulama: `lower(bytea)` testi (eski sorguda kırmızı) · watchdog · SW sürümleme · Kitaplık görünürlük/yetki · çift gönderim guard'ı.

## Dalga 6 — Hızlı Satış (POS) Yeniden Tasarımı (tamamlandı)

Spesifikasyon: `docs/POS-REDESIGN.md`. Kilitli kararlar: masaüstü-öncelikli,
PrimeVue 4 + teal korunur, kademeli sevkiyat (`posYeniAkis` bayrağı, varsayılan
kapalı), fazlar sırayla.

| Faz | Konu | Sonuç |
|---|---|---|
| A | Cypress POS sürüklenmesi onarımı + paylaşılan `posKatalogMockla` + `posYeniAkis` bayrağı | POS Cypress 0 failing |
| A* | **Bulunan gerçek hata:** ürün arama kutusu `@input` (AutoComplete `input` yaymaz) yüzünden çöküyordu → `@update:model-value` | arama yeniden çalışır; faz2 6/6 |
| B | Ödeme overlay (`PosOdemeOverlay`: tuş takımı + mevcut panel) | overlay 4/4 |
| C | Komut yüzeyi (`usePosKomut`: `@musteri`, `N*terim`/`terim*N` miktar) | parser 12 |
| D | Katalog hızı: arama debounce + barkod yerel-öncelikli | katalog 28 |
| E | Çoklu sepet / park (`usePosSepetParklari`, derin kopya) | park 7 + Cypress 2 |
| F | Çevrimdışı katalog önbelleği (`usePosKatalogCache`, ≤300 localStorage) | cache 7 |
| G | Kart modu (vitrin/yoğun) + `prefers-reduced-motion` | Cypress +1 |
| H | Erişilebilirlik rötuşları + dokümantasyon + toplu E2E | bu bölüm |

**Bilinçli ertelenenler (gerekçeli):** sanal liste/windowing (sarmalı kart gridi;
görsel QA gerekir) · prefetch (çağrı-sayısı test sözleşmelerini bozar) · gerçek
IndexedDB offline-first katalog (yeni bağımlılık + `fake-indexeddb`) · Ctrl+H
kısayolu (`h` = HAVALE ile çakışır) · varsayılan büyük tipografi (görsel QA).

## Planlı Epikler (v2.0)

### Epik 1 — Ürün Maliyet/ Kârlılık Analiz Sistemi (YARININ ODAĞI)

Gerçek alış/satış hareketlerinden ağırlıklı ortalama maliyet, satış ortalaması, tedarikçi/müşteri bazlı analiz ve kârlılık hesaplayan sistem.

- [x] **Faz 0-1:** Mevcut Product/Stock/Purchase/PurchaseItem/Sale/SaleItem/Cari/StokHareket yapısını analiz et ve raporla (entity, migration, API, servis, DTO, frontend, raporlama)
- [x] **Faz 2:** Veritabanı/entity tasarımı — yeni tablo gerekmedi; `V82` ile yalnızca analiz indexleri (`fatura_kalem(stok_id)`, `iade_kalem(stok_id)`, `iade(tur,durum,tarih)`); mevcut tablolar bozulmadı
- [x] **Faz 3:** Hareket kaynağı kararı — PURCHASE/SALE/RETURN rolünü mevcut `fatura_kalem` (KESILDI) + `iade_kalem` (TAMAMLANDI) üstlenir; `StokAnalizService` bu kaynakları birleştirir
- [x] **Faz 4:** Moving weighted average — alış/satış ortalamaları `Σ(miktar×netBirimFiyat)/Σ(miktar)` ile gerçek hareketlerden; kârlılık maliyeti `stok.fiyat` (mevcut moving avg) + `tedarikciFiyat` fallback
- [x] **Faz 5:** Alış/satış analiz servisleri (ort, ağırlıklı ort, ilk/son/min/max, toplam, tedarikçi/müşteri bazında, tarih aralığı)
- [x] **Faz 6:** Kârlılık hesabı (birim/toplam brüt kâr, brüt marj; iade/iskonto kuralları dahil)
- [x] **Faz 7:** REST API'leri — `StokController` altında `/api/stoklar/{id}/analiz|alis-ozet|satis-ozet|karlilik|tedarikci-analiz|musteri-analiz|islem-gecmisi|aylik-fiyat` (tarih aralıklı, tenant `sirketId`)
- [x] **Faz 8:** Unit (16) + H2 entegrasyon (1) + Postgres entegrasyon testleri (CI'da); 893 backend testi + JaCoCo gate yeşil
- [x] **Faz 9:** Vue ürün analiz ekranı
- [x] **Faz 10:** Filtreleme ve raporlama (grafik verisi: ay-bazlı ortalama alış/satış)
- [x] **Faz 11-12:** Performans/N+1 + security/auth kontrol (islem-gecmisi `limit` tavanı, ters tarih doğrulaması, tüm analiz endpoint'lerinde `@PreAuthorize` + tenant guard teyit)
- [x] **Faz 13:** Production gözden geçirme (899 backend test + JaCoCo gate, 170 frontend test + coverage, lint + i18n temiz, canlıya deploy + smoke test; işlem geçmişi sunucu tarafı sayfalama + cari/aylık liste üst sınırları)
- [ ] **Not:** İki epik de "önce analiz, sonra kademeli uygulama, mevcut sistemi bozma" metodolojisiyle yürütülecek. Her faz sonunda rapor.

### Epik 2 — Grup Sohbet Odaları · İkonlar · Ajanda · Kurumsal Dashboard · AI Altyapı

- [ ] **Bölüm A:** Grup sohbet odaları (ChatRoom/Member/Message + rollere OWNER/ADMIN/MEMBER, backend yetki, WebSocket gerçek zamanlı, last-50 + cursor pagination); birebir sohbet korunacak
- [ ] **Bölüm B:** WhatsApp/Mail/sohbet/ajanda/dashboard menü ikon tamamlama (mevcut ikon kütüphanesi)
- [ ] **Bölüm C:** Ajanda görev + hatırlatıcı (AgendaTask/AgendaReminder, takvim badge'i, bildirim, backend yetki)
- [ ] **Bölüm D:** Kurumsal tasarım dili (Tailwind config + PrimeVue tema token'ları) ve gerçek verili yeni dashboard grafikleri
- [ ] **Bölüm E:** AI altyapı iskeleti (AiService arayüzü, env tabanlı anahtar, asenkron çağrı; dashboard özeti / ajanda NL / sohbet özeti)

### Epik 3 — KOBİ Özellik Paketi (QR Sayım · Taksit Takvimi · Müşteri 360 · PWA Push)

Kullanıcının seçtiği 4 özellik; her faz keşif → backend → frontend → test/lint/i18n → canlı deploy + smoke.

- [x] **Faz 1 — QR/Barkod Hızlı Stok Sayımı + Raf Etiketleri:** Backend `GET /api/stoklar/barkod/{kod}` (mevcut `barkodIleBul`'u endpoint'e taşı), `GET /api/stoklar/{id}/etiket` (PDF + ZXing QR, rafNo/stokKodu/barkod/fiyat), `POST /api/stok-sayim/tarama` (barkod ile TASLAK upsert/sayım artırma); `durumGuncelle`'e cache evict + kritik stok bildirimi bağlantısı. Frontend `StokSayim.vue`'a `BarcodeScannerModal` tarama modu, `BarkodEtiketDialog`'da harici qrserver yerine backend QR PNG. **Ek:** `PdfRaporService` gömülü Unicode font (DejaVuSans) ile Türkçe karakter/PDF 500 hatası giderildi; `stokAdi` alan uyumsuzluğu düzeltildi. Canlı smoke: barkod arama, tarama TASLAK artırma, PNG/PDF etiket ✓
- [x] **Faz 2 — Taksit Planı & Tahsilat Takvimi:** V68/V69 altyapısı üzerine `finans.taksit` plan satırları (V83; vade/tutar/durum/planNo), `GET /api/taksitler` + `/yaklasan` + `/takvim` + `/ozet`, `POST /api/taksitler/plan` (otomatik vade bölme), `POST /api/taksitler/{id}/ode`, silme; TAKSIT tahsilatında `taksitId` ile kalem atama; frontend `TaksitTakvimi.vue` (aylık takvim + yaklaşan liste + yeni plan diyaloğu). Canlı smoke: plan/takvim/yaklaşan/öde/sil ✓
- [x] **Faz 3 — Müşteri 360 Kartı:** `CariHesap`'a `temsilciId`/`temsilciAd` (V84), `CariKartDTO` + `GET /api/cari-hesaplar/{id}/kart` (cari + kredi durumu/kullanılabilir limit/risk + sipariş/fatura/iade özeti + son kayıtlar + fırsatlar + notlar + özel fiyatlar); frontend `CariKart360Dialog` (tablı) + Cari listesinde 360 butonu. Canlı smoke ✓
- [x] **Faz 4 — PWA Web Push Bildirimi:** `sistem.push_abonelik` tablosu (V85), `nl.martijndwars:web-push` + BouncyCastle + VAPID env (gitignored `.env`), `PushSubscriptionController` (`/api/push/vapid-public-key`, `/abone`, `/test`), `BildirimKuyrukConsumer` → push köprüsü (WebPushService); frontend `injectManifest` SW (`src/sw.js`: precache + push + notificationclick), `usePushBildirim` composable + Bildirim Zili'nde izin/kapat UI, giriş sonrası otomatik abone. Canlı smoke: VAPID aktif, abone/abone-sil/test ✓ (gerçek push tarayıcı izni/HTTPS gerektirir)

- [x] **Ek iyileştirmeler (Epik 3 sonrası):** Müşteri 360 kartına **Taksitler** sekmesi eklendi (`CariKartDTO.taksitler` + `TaksitRepository` cari sorgusu); push bildirimleri artık **tür bazlı** hedefleniyor — `WebPushService` kullanıcı bildirim tercihlerini (`Kullanici.bildirimTercihleri`) whitelist olarak uygular, boş liste = tüm tipler açık; `BildirimZili` ve `HesapAyarları` tercihleri tek kanonik tip listesinde (STOK/SIPARIS/TEKLIF/TESLIMAT/FATURA/VADE/TAKSILAT/ODEME/MASRAF_TALEBI) birleştirildi ve Bildirim Zili tercihleri backend'e kalıcı yazıyor. Canlı smoke: 360→taksit listesi, tercih whitelist round-trip ✓

## Kısa Vadeli (v1.9.0)

- [x] Kalan servis/controller test kapsamını tamamlama (Ajanda, Bildirim, Crm, Tahsilat, TekrarlayanFatura, Yetki vb.) — 59 controller + 146 test sinifi mevcut
- [ ] Büyük view dosyalarının (Dashboard, HizliSatis, Stoklar, Teklifler) alt bileşenlere ayrıştırılması
- [x] CI'da JaCoCo/Vitest coverage eşik (gate) tanımlanması (JaCoCo INSTR %50 / BRANCH %30 / LINE %55; Vitest global eşikler)
- [x] i18n eksik anahtar otomatik kontrol script'i (`scripts/check-i18n.mjs` + CI'de `npm run i18n:check`)
- [x] Cypress E2E suite'in CI'ye bağlanması (7 spec, dev-server üzerinde, auto-retry)

## Orta Vadeli

- [ ] API sürümleme (`/api/v1/`) tutarlı şekilde devreye alınması (şu an tümü `/api/`)
- [ ] SonarQube / SpotBugs statik analiz entegrasyonu
- [ ] Bulut yedekleme (S3/GDrive/Dropbox) uç nokta doğrulaması ve otomatik restore testi

## Uzun Vadeli

- [ ] Çoklu bölge (multi-region) yedeklilik ve failover
- [ ] Detaylı metrik/alert kural genişletme (SLO, hata oranı, p95 gecikme)
- [ ] Performans/load test otomasyonunun CI'ye bağlanması (`scripts/load-test.mjs`)

## Prod Hazırlık Kontrol Listesi

Canlıya geçiş öncesi zorunlu adımlar `docs/GO-LIVE.md` dosyasında tutulur.
