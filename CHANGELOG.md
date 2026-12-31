# CHANGELOG — RasPel ERP

Tüm önemli değişiklikler ve sürüm notları bu dosyada takip edilir.

## [2.32.5] - 2026-12-31 (Oturum sayacı – sağ üst aksiyon çakışması düzeltmesi)

### Oturum sayacı rezerv alanı
- **Sorun:** Sabit `OturumSayaci` (`top: 12px; right: 16px`) Hızlı Satış’ta `.pos-header-sag` içindeki **Tercihler** / **Klavye kısayolları** butonlarının, Ana Sayfa’da `.kokpit-filtre` içindeki **Düzenle** / **Yenile** butonlarının üzerine biniyordu.
- **Kök neden:** `app.css`, `main.css` içinde `@layer(app)` altında yükleniyor; `KokpitGlobalFiltre.vue` scoped `.kokpit-filtre { padding: 0 }` kuralı katmansız olduğu için mevcut `padding-right: 112px/184px` rezervini eziyordu.
- **Çözüm:** `.page-header-actions`, `.kokpit-filtre`, `.hesap-ayarlari .bolum-ust-sag` rezervlerine `!important` eklendi; Hızlı Satış için `.pos-header-sag` `112px` (normal) / `184px` (kritik) kuralları eklendi. `<=900px`’te sayaç alta taşındığı için rezerv uygulanmıyor.

### Testler
- Yeni `oturum-sayaci-yerlesim.spec.js` (10 test): dört konteyner için normal/kritik rezervleri, `@media (min-width: 901px)` kapsamını ve `@layer(app)` durumunu doğruluyor; `HesapAyarlari.spec.js` regexleri güncellendi. Tam paket **503 dosya / 5142 test**; lint, i18n:strict ve design:check temiz.

## [2.32.4] - 2026-12-31 (Hızlı Satış tam ekran kategori satırı düzeltmesi)

### Hızlı Satış tam ekran (>1280px) düzeni
- **Sorun:** `>1280px` genişlikte POS viewport kilidi devreye giriyor; `.product-section` dikey flex kolonunda `.kategori-cipler` varsayılan `flex: 0 1 auto` + `overflow-x: auto` nedeniyle büzülüyordu. Canlı ölçüm: 1920px’te satır yüksekliği **17px** (scrollHeight 30), 1366x768’de **11px**; 36px’lik kategori çipleri klipslendiği için “Mevcut Ürünler” altındaki kategori satırı tam ekranda görünmüyordu.
- **Çözüm:** `pos-hizli-satis.css` C1 viewport kilidi bölümünde `.product-header`, `.kategori-cipler`, `.daha-fazla` ve `.pos-left :deep(.favori-section)` için `flex: 0 0 auto`; `.kategori-cipler` için `min-height: fit-content` eklendi. Kalan alanda yalnızca `.product-grid` kendi içinde kaydırılıyor.

### Testler
- Yeni `hizli-satis-kategori-stil.spec.js`: C1 bloğunda sabit blokların küçülmediğini, kategori satırının yüksekliğini koruduğunu ve kaydırmanın yalnızca `.product-grid`’de kaldığını doğrulayan 3 test. Tam paket **502 dosya / 5132 test**; lint, design:check, build ve bundle (157,9 KB JS / 21,9 KB CSS gzip) temiz.

## [2.32.3] - 2026-12-31 (Arama kutusu ikonu, boş panel ve POS kategori çipleri)

### Arama kutusu ikonu çakışması
- `app.css` içindeki global `.p-inputtext` dolgusu, `.filtre-girdi` / `.bilgi-ara` sarmalayıcılarının scoped sol dolgusunu eziyordu; “Makale ara…” gibi 18 ekranda büyüteç ikonu placeholder metnine biniyordu.
- `:is(.filtre-girdi, .bilgi-ara) > .p-inputtext, :is(.filtre-girdi, .bilgi-ara) > input { padding-left: calc(var(--space-6) + var(--space-1)) !important }` ortak kuralı eklendi; 17 ekrandaki `.filtre-girdi :deep(input)` ve Bilgi Bankası’ndaki `.bilgi-ara :deep(input)` kopyaları kaldırıldı. Kapsanan ekranlar: Bilgi Bankası, Bakım, Abonelikler, Destek, EBelge, Filo, Imzalar, İşe Alım, Kalite, Otomasyon, Özlük, Özel Alanlar, Pazarlama, Performans, PLM, Servis, Tedarik, Voip.

### Boş açılır panel
- PrimeVue dil paketlerine `emptyMessage` / `emptyFilterMessage` / `emptySelectionMessage` eklendi (`Kayıt bulunamadı` / `Sonuç bulunamadı` / `Seçim yok`; EN karşılıkları). Seçenek yokken boş satıra düşüp ince şerit gibi kalan Select/MultiSelect/AutoComplete panelleri artık okunur.
- `app.css` içinde `.p-select-empty-message`, `.p-multiselect-empty-message`, `.p-autocomplete-empty-message` için min 44px yükseklik, rahat padding ve muted renk tanımlandı.

### Hızlı Satış kategori çipleri
- “Mevcut Ürünler” altındaki `.kategori-cip` çipleri 12.5px / 26px’ten 14px / 600, min 36px yükseklik, güçlü kenarlık ve tam kontrastlı sayaç (13px, opacity 1) ile okunur hale getirildi; yinelenen `.kategori-cip` tanımı temizlendi. `.pos-buyuk` modunda 16px / 44px, dokunmatikte 44px hedef.

### Testler
- Frontend: `arama-kutusu-stil.spec.js` ortak dolgu kuralı + eski scoped kopya taraması; `useLocale.spec.js` boş panel mesajları; yeni `primevueBosPanel.spec.js` boş Select mesajı (tr/en). Tam paket **501 dosya / 5129 test**; lint, i18n:check/strict, design:check, build ve bundle (157,9 KB JS / 21,9 KB CSS gzip) temiz.

## [2.32.2] - 2026-12-31 (Cari bakiye gösterimi + açılış fişi işareti)

### Cari bakiye gösterimi
- **Tek kural:** negatif bakiye = cari bize borçlu (bizden mal aldı, tahsil edilecek) → kırmızı ve işaretli (`-1.250,00 ₺`); pozitif bakiye = biz cariye borçluyuz (mal almadan para verdi / avans) → yeşil ve işaretli (`+1.250,00 ₺`); sıfır nötr. Satır/kartlarda görünür etiket yok; yön yalnızca işaret, renk ve erişilebilir `title`/`aria-label` ile gösteriliyor.
- **Ortak util:** `utils/cariBakiye.js` (`cariBakiyeYonu`, `formatCariBakiye`, `cariBakiyeEtiketi`, `cariAksiyonYonu`).
- **Tutarlı hale getirilen ekranlar:** cari listesi (masaüstü + mobil), KPI bandı (`Bize Borçlu` / `Biz Borçluyuz` + işaretli toplamlar, filtre etiketleri), 360 kartı (ters renk sırası düzeltildi), hareket başlığı/tablosu, tahsilat/ödeme önizlemeleri, ekstre çıktısı (`Borç (−)` / `Alacak (+)`, işaretli bakiye). Listede mutlak değer gösterimi ve ters renkler kaldırıldı; satır bakiye ikonları kaldırıldı.

### Açılış Fişi işareti
- `HareketService.acilisKaydet` artık ekrandaki bakiye işaretiyle aynı yönde çalışıyor: pozitif tutar → `TAHSILAT` (bakiye +), negatif tutar → `BORC` (bakiye −). Yardım metni buna göre güncellendi (`Negatif: bize borçlu, Pozitif: biz borçluyuz`).

### Testler
- Backend: `HareketServiceTest` açılış işaret testleri güncellendi; tam paket **3171 test** (0 hata, 1 skipped).
- Frontend: yeni `cariBakiye.spec.js` + güncellenen `CariListePaneli`, `CariKpiBandi`, `CariHesaplar-faz0`, `CariKart360Dialog`, `OdemeGirDialog`, `TahsilatGirDialog`, `i18n-split` testleri; tam paket **500 dosya / 5124 test**; lint, i18n:check/strict, design:check, build ve bundle (157,9 KB JS / 21,9 KB CSS gzip) temiz.

## [2.32.1] - 2026-12-31 (Ajanda rozeti/kaynağı + giriş akışı düzeltmeleri)

### Ajanda rozeti ve görev kaynağı
- **Rozet hatası:** `AppSidebar.vue` açık görev sayımını `tamamlandi` alanına göre yapıyordu; backend DTO’sunda bu alan yok (`durum` dönüyor). Bu nedenle tamamlanmış CRM görevi yüzünden kenar çubuğunda sürekli “Ajanda 1” görünüyordu. Sayım artık yalnızca `durum === 'BEKLIYOR'` görevleri kapsıyor; `TAMAMLANDI`/`IPTAL` sayılmıyor.
- **Anlık tazeleme:** Ajanda’da görev ekleme/güncelleme/tamamlama/silme sonrası `raspel:ajanda-guncelle` olayı yayınlanıyor; `AppSidebar` bu olayla rozeti anında yeniliyor (30 sn’lik periyodu beklemiyor).
- **Görev kaynağı görünürlüğü:** `AjandaGorevDTO` + `gorevToDTO` artık `kaynakTur`/`kaynakId` döndürüyor. Ajanda satırlarında ve detay çekmecesinde kaynak etiketi gösteriliyor (`CRM_RISK` → “CRM Risk Sinyali”, `CRM_DOGUM_GUNU`, `CRM_OZEL_GUN`, diğer CRM/otomatik kaynaklar); yeni `utils/ajandaKaynak.js` + tr/en i18n anahtarları.
- **Veri temizliği:** Ajanda’daki kaynağı belirsiz, 27.09.2026 tarihli stray “ğ” hatırlatıcısı (`sistem.ajanda_hatirlatici id=1`) silindi.

### Giriş gecikmesi ve giriş ekranının tekrar görünmesi
- **Kök neden:** `oturumKur` `isLoggedIn` değerini hemen true yapıyor; `router.push('/')` tamamlanmadan `App.vue` `<AppKabuk>`’a geçiyor ve route hâlâ `/giris` olduğu için kabuk içindeki `<router-view>` giriş formunu tekrar render ediyordu.
- `App.vue`: `AppKabuk` yalnızca `isLoggedIn && !basitDuzen && !girisRotasinda` iken render ediliyor; giriş rotasında yönlendirme tamamlanana kadar giriş düzeni korunuyor. `AppKabuk` async yüklenirken hafif `KabukYukleniyor` fallback’i eklendi.
- `GirisFormKarti.vue`: tüm giriş akışını (iki adımlı giriş, 2FA/QR/passkey/kurulum, şirket otomatik seçimi ve emit) kapsayan `girisSuruyor`/`yonlendiriliyor` durumu eklendi; buton/alanlar süreç boyunca kilitli ve `Giriş yapılıyor…` → `Yönlendiriliyor…` metni gösteriliyor. Hata/yönlendirme iptalinde durum sıfırlanıyor.
- **Hızlandırma:** giriş ekranı boşta iken `AppKabuk` + `Dashboard` chunk’ları önceden yükleniyor; `/giris-sirket` başarısından sonra `subeYukle()` router guard beklemeden paralel başlatılıyor (guard aynı in-flight isteği bekliyor).

### Testler
- Backend: `AjandaServiceTest` kaynak alanlarının DTO’ya taşındığını doğrulayan testle **7 test**; tam paket **3171 test** (0 hata, 1 skipped).
- Frontend: `AppSidebar`, `Ajanda`, `AjandaGorevDetayDrawer`, `App`, `GirisFormKarti`, `Giris` ve i18n split testleri güncellendi; tam paket **499 dosya / 5114 test**; lint, i18n:check/strict, design:check, build ve bundle (157,9 KB JS / 21,9 KB CSS gzip) temiz.

## [2.32.0] - 2026-12-31 (Faz 9C-3 — Dövizli banka/kasa hesapları)

### Dövizli hesap altyapısı (V234 + backend)
- **V234 migration:** `banka`/`kasa` tablolarına `para_birimi` (varsayılan TRY) ve `doviz_bakiye`; `banka_hareketi`/`kasa_hareket`/`virman` tablolarına `kur` + `doviz_tutar` (`kasa_hareket` ayrıca `para_birimi`); mevcut TL kayıtları için `kur=1, doviz_tutar=tutar` backfill.
- **Hibrit model:** `bakiye`, `borc`, `alacak`, `tutar` alanları her zaman TL karşılığı kalır (mevcut TL raporları/agregatları değişmez); dövizli hesapta `dovizBakiye` hesabın kendi para birimindeki bakiyeyi tutar, hareketlerde `dovizTutar` + `kur` (1 döviz = ? TL satış kuru) saklanır.
- Yeni `DovizKurYardimcisi`: TRY/USD/EUR/GBP doğrulaması, tarihe göre `DovizKuru` satış kuru (tarih yoksa son kayıt; kur yoksa anlamlı hata), TL↔döviz dönüşümü, TL akış guard’ı (`tryHesapZorunlu`).
- **Banka/Kasa servisleri:** dövizli hesap açılış bakiyesi hesap para biriminde girilir ve güncel kurla TL’ye çevrilir; para birimi sonradan değiştirilemez; manuel banka/kasa hareketi döviz tutarı + kalıcı kur/TL karşılığı ile işlenir ve silmede her iki bakiye ters kaydedilir; kasa/banka aktarımları dövizli hesabı reddeder.
- **Virman döviz desteği:** CARI↔dövizli BANKA/KASA ve aynı para birimindeki KASA/BANKA↔BANKA/KASA transferleri; `tutar` TL, döviz karşılığı `kur` (opsiyonel override veya tarih kuru) ile hesaplanır; kaynak döviz bakiyesi yeterliliği, iptalde TL + döviz bakiyelerin ters kaydı; dövizli BANKA_BANKA ve farklı para birimleri reddedilir.
- **TL akış guard’ları:** Tahsilat, cari ödeme (Hareket), Masraf, Fatura peşin/tender, İade, Çek/Senet, POS gün sonu/vardiya, Maas/Bordro, Finans Zekası banka transferi ve banka mutabakatı ekstre yükleme/işleme dövizli hesaplarda anlamlı BusinessException ile engellenir.

### Arayüz
- **Bankalar / Kasa:** Para Birimi seçici (TRY/USD/EUR/GBP; düzenlemede kilitli), dinamik “Açılış Bakiyesi (USD)” etiketi, dövizli hesapta `100,00 USD` + `≈ 3.450,00 ₺` gösterimi (tablo/kart/drawer, bakiye gizleme uyumlu), manuel hareket dialogunda `Tutar (USD)` + kur notu, hareket listesinde `50,00 USD @ 34,50`; kasa transferlerinde yalnızca TL hesaplar / dövizli engel.
- **Banka Mutabakatı:** dövizli bankada bilgi uyarısı, Hesap Özeti Yükle/Otomatik Eşleştir ve satır aksiyonları devre dışı.
- **Virman:** dövizli hesap seçenek etiketinde döviz + TL bakiye, bilgi notu, `dovizAPI` güncel satış kuruyla `≈ 10,00 USD` önizlemesi, dövizli BANKA_BANKA / farklı para birimi engeli (submit disabled), liste/detayda döviz karşılığı.
- **TL akışları:** Tahsilat, Ödeme, Masraf ve taranan diğer TL ekranlarında (Taksit, Saha Portalı, İadeler, Çek/Senet, Bordro, Satış, POS) kasa/banka seçenekleri yalnızca TL hesaplarla sınırlandı; “yalnızca TL hesaplar” notu.
- Yeni `utils/paraBirimi.js` + `formatDoviz`/`formatYaklasikTl`/`formatKur`/`formatDovizKur` yardımcıları; tr/en i18n anahtarları.

### Testler
- Backend: yeni `DovizliHesapH2Test` (19 test: açılış, manuel döviz hareketi, kasa, guard’lar, dövizli virman/iptal, farklı para birimi/BANKA_BANKA reddi, TL agregat) + mevcut servis testlerine mock güncellemeleri; tam paket **3170 test** (0 hata, 1 skipped).
- Frontend: yeni `doviz-hesaplari-faz9c3.spec.js` + genişletilen Bankalar/Kasa/Mutabakat/Virman/Tahsilat/Odeme/Format testleri; tam paket **499 dosya / 5098 test**; lint, i18n:check/strict, design:check, build ve bundle (157,8 KB JS / 21,8 KB CSS gzip) temiz.

## [2.31.0] - 2026-12-30 (Faz 9C-2 — Masraf merkezi + proje kârlılığı)

### Maliyet boyutu (DB + API)
- **V233 migration:** `finans.masraf` ve `fatura.fatura` tablolarına `masraf_merkezi VARCHAR(100)` ve `proje_id BIGINT` kolonları; şirket/proje ve şirket/masraf merkezi indeksleri.
- `Masraf` / `MasrafDTO` ve `Fatura` / `FaturaDTO` yeni `masrafMerkezi` (trim, max 100, boş→null) ve `projeId` alanları; proje varlığı + şirket uyumu doğrulaması (`ProjeRepository`); masraf olustur/güncelle ve tüm fatura oluşturma yolları (normal, stok işlendi, belgeden) + fatura güncelle alanları kaydeder (PUT’ta null temizler).
- `GET /api/masraflar/filtreli` yeni opsiyonel `masrafMerkezi` ve `projeId` filtreleri.
- **Masraf merkezi raporu:** `GET /api/masraflar/masraf-merkezi?baslangic=&bitis=` → `satirlar` (adet, tutar, matrah, kdvTutar) + toplamlar; tanımsız merkezler `ATANMAMIS` altında.
- **Proje kârlılık raporu:** yeni `ProjeKarlilikService` + `GET /api/projeler/karlilik?baslangic=&bitis=` → proje başına gelir (KESILDI satış faturaları), gider (KESILDI alış faturaları), masraf, net kâr ve kâr marjı + toplamlar; tarih aralığı ve tenant izolasyonu.

### Arayüz
- **Masraflar:** formda Masraf Merkezi + Proje seçici, tablo/kartlarda yeni kolonlar, filtrede proje/masraf merkezi; yeni **Masraf Merkezi Raporu** bileşeni (tarih aralığı, KPI toplamları, tablo, `ATANMAMIS` çevirisi, hata/retry/boş durum).
- **Projeler:** Projeler / **Kârlılık** sekmeleri; kârlılıkta tarih aralığı, 4 KPI (Net Kâr renkli), proje bazlı gelir/gider/masraf/net kâr/kâr marjı tablosu + toplam satırı.
- **Fatura formu:** opsiyonel Proje seçici ve Masraf Merkezi alanı; `useFaturaForm` state/payload/düzenleme yüklemesi güncellendi.
- tr/en i18n anahtarları eklendi.

### Testler
- Backend: yeni `MasrafMerkeziProjeH2Test` + güncellenen servis/controller/Excel testleri; tam paket **3151 test** (0 hata, 1 skipped).
- Frontend: yeni `Projeler.spec.js`, genişletilen `Masraflar.spec.js`, `useFaturaForm`/`FaturaFormEkrani` testleri; tam paket **498 dosya / 5059 test**; lint, i18n:check/strict, design:check, build ve bundle (157,5 KB JS / 21,8 KB CSS gzip) temiz.

## [2.30.0] - 2026-12-30 (Faz 9C-1 — Cari avans merkezi + manuel mahsup)

### Avans altyapısı (DB + API)
- **V232 migration:** `cari.avans_mahsup` tablosu (`avans_hareket_id`, `fatura_id`, `cari_hesap_id`, cari/fatura denormalize adları, tutar, tarih, açıklama, oluşturan, `version`) ve şirket/avans, şirket/fatura, şirket/cari indeksleri + `raspelerp_app` grant bloğu.
- Yeni `AvansMahsup` entity/repository/DTO'ları, `AvansService` + `AvansController` (`/api/avanslar`):
  - `GET /api/avanslar` (`cariId`, `q`) → açık avanslar + özet (`toplamAdet`, `toplamKalan`, `musteriAvansi`, `tedarikciAvansi`).
  - `GET /api/avanslar/mahsuplar` (`cariId`) → mahsup geçmişi.
  - `POST /api/avanslar/mahsup` → 201; `tutar` opsiyonel (boşsa `min(kalan avans, fatura açık tutarı)` otomatik), tarih/açıklama opsiyonel. Yalnızca `TAHSILAT`/`ODEME`, `faturaId=null`, `kaynakTip=null`, `acilis=false` avans hareketleri; aynı cari, yön uyumu (TAHSILAT→SATIŞ, ODEME→ALIŞ), `KESILDI` ve ödenmemiş fatura; kilitli satırlar + dönem kilidi; cari bakiye değişmez, fatura `odenenTutar/kalanTutar/odemeDurumu` güncellenir.
  - `DELETE /api/avanslar/mahsup/{id}` → 204; fatura ödemesi ters kaydedilir, mahsup silinir, avans kalanı geri açılır; iptal edilmiş faturada engellenir. Yazma uçları `ADMIN`/`MUHASEBE` veya `FINANS_WRITE`; audit log tutulur.
- `HareketRepository`: avans adayları sorgusu + `findByIdForUpdate` kilidi; `HareketService.faturaOdemeUygulaDis` public wrapper.
- **Düzeltme:** Banka mutabakatı CSV yüklemesinde UTF-8 BOM ilk satırın atlanmasına neden oluyordu; `parseCsv` BOM temizliği eklendi ve testlendi.

### Avans Merkezi ekranı (`/avanslar`)
- Yeni `Avanslar.vue`: 4 KPI (toplam açık avans, müşteri avansları, tedarikçi avansları, toplam kullanılabilir), arama + cari filtresi, **Açık Avanslar** ve **Mahsup Geçmişi** sekmeleri (masaüstü tablo + mobil kart).
- **Mahsup Et dialog'u:** avans özeti, cari/yöne göre filtrelenmiş açık fatura seçici, otomatik varsayılan tutar + max sınırı, canlı kalan önizlemesi, tarih/açıklama, `role="alert"` hatalar, çift gönderim koruması; **İptal** onayı ve yenileme.
- Menü (Finans > Avanslar), `/avanslar` rotası (`FINANS_READ`), rota başlığı, QuickSearch, tr/en i18n (`avanslar` bölümü).

### Testler
- Backend: `AvansEntegrasyonH2Test` (6 test) + `AvansControllerTest` (7 test) + BOM CSV testi; tam paket **3137 test** (0 hata, 1 skipped).
- Frontend: `Avanslar.spec.js` (11 test) + navigasyon/i18n güncellemeleri; tam paket **497 dosya / 5040 test**; lint, i18n:check/strict, design:check, build ve bundle (157,5 KB JS / 21,8 KB CSS gzip) temiz.

## [2.29.0] - 2026-12-30 (Faz 9B — Banka mutabakatı işlemleri + manuel banka hareketi)

### Ekstre satırı işleme ve geri alma (backend)
- `BankaMutabakatService.isle` / `islemGeriAl`: eşleşmemiş ekstre satırları deftere işlenip geri alınabiliyor:
  - **CARI_TAHSILAT / CARI_ODEME:** cari defter hareketi oluşturur (opsiyonel açık faturaya bağlayarak ödeme durumunu günceller), banka bakiyesini hareket ettirir; satır `DEFTER/CARI_TAHSILAT|CARI_ODEME` olarak işaretlenir. Cari hareket iptal/silme ve mutabakat geri alma banka satırını tekrar `EKSTRE/EKSTRE_IMPORT` haline getirir.
  - **MASRAF:** banka masraf/ücret kaydı (kategori, KDV oranı, açıklama) oluşturur; geri almada masraf silinir ve banka bakiyesi düzeltilir.
  - **BANKA_GELIRI:** faiz/diğer banka geliri olarak deftere işlenir.
  - **VIRMAN (EKSTRE_VIRMAN):** ekstre satırını hedef banka veya kasa ile karşılıklı transfer olarak işler (yetersiz hedef bakiyesi engeli); geri almada karşı hareket ve bakiye düzeltmesi yapılır.
- Yeni uçlar: `POST /api/bankalar/{bankaId}/mutabakat/{hareketId}/isle`, `POST /api/bankalar/{bankaId}/mutabakat/{hareketId}/islem-geri-al` (`ADMIN`/`MUHASEBE` veya `FINANS_WRITE`). İşlenmiş satırlarda `eslestirmeyi-kaldir` reddedilir; audit log yazılır.
- `BankaHareketiDTO` zenginleştirildi: `kaynak`, `kaynakTip`, `kaynakId`, `kaynakCariId`, `paraBirimi`, `transferId`, `valorTarihi`.
- Mutabakattan oluşan cari hareketlerin Hareketler ekranından güncellenmesi engellendi (defter-banka bağını korumak için); iptal/silme banka satırını güvenli şekilde ekstreye döndürür.

### Manuel banka hareketi
- Yeni uçlar: `GET /api/bankalar/{id}/hareketler`, `POST /api/bankalar/{id}/hareketler` (borç/alacaktan tam biri > 0; tarih/değer tarihi/açıklama), `DELETE /api/bankalar/{id}/hareketler/{hareketId}` (yalnızca `MANUEL` satırlar). Banka `findByIdForUpdate` ile kilitlenir, bakiye ve hareket satırı tek transaction’da yazılır; silmede bakiye ters kaydedilir ve audit log tutulur.

### Arayüz
- **Banka Mutabakatı:** işlenmemiş ekstre satırlarında “İşle” aksiyonu ve yön bazlı işlem dialogu (`BankaHareketiIslemDialog.vue`: Cari Tahsilatı/Ödemesi + fatura bağlama, Masraf/Banka Ücreti + KDV, Banka Geliri, Virman hedef banka/kasa + yetersiz bakiye uyarısı). İşlenmiş satırlarda kaynak rozeti (Cari Tahsilatı/Cari Ödemesi/Masraf/Banka Geliri/Virman/Manuel), “İşlemi Geri Al” ve kaynağa git bağlantıları (`/hareketler?cariHesapId=...`, `/masraflar`). Eski fatura eşleştirme akışı korunur.
- **Bankalar:** banka drawer’ında “Hareket Ekle” dialogu (Giriş/Çıkış, tutar, tarih, değer tarihi, açıklama) ve yalnızca manuel satırlarda silme aksiyonu; işlem sonrası banka listesi, KPI özeti ve drawer hareketleri yenilenir.
- `Hareketler.vue` `cariHesapId` query parametresini okuyup filtre uygular; tr/en i18n anahtarları eklendi.

### Testler
- Backend: yeni `BankaMutabakatIslemH2Test` (14 test: cari tahsilat/ödeme + fatura, masraf, banka geliri, banka/kasa virmanı, geri alma, validasyon/tenant, manuel hareket ekle/sil) + controller testleri. Tam paket **3123 test** (0 hata, 1 skipped).
- Frontend: yeni `BankaHareketiIslemDialog.spec.js`, `BankaMutabakat-islem.spec.js`, `bankalar-hareket.spec.js`; tam paket **496 dosya / 5024 test**; lint, i18n:check/strict, design:check, build ve bundle (157,4 KB JS / 21,8 KB CSS gzip) temiz.

## [2.28.0] - 2026-12-30 (Faz 9A — Virman Merkezi + cari→cari mahsup)

### Virman altyapısı (DB + API)
- **V231 migration:** `finans.virman` tablosu (`virman_no`, `tur`, kaynak/hedef tür-id-ad, tutar, para birimi, tarih, değer tarihi, açıklama, durum, kaynak/hedef hareket id, referans tip/id, oluşturan/iptal alanları, `version`) + `(sirket_id, virman_no)` tekil kısıtı ve şirket/tarih, şirket/durum indeksleri.
- Yeni `Virman` entity/repository/DTO'ları ve `VirmanService` + `VirmanController` (`/api/virman`):
  - `GET /api/virman` sayfalı liste (arama `q`, `tur`, `durum`, `baslangic`, `bitis`; varsayılan `tarih desc`), `GET /api/virman/ozet` (toplam/bugün/onay bekleyen/iptal + tür dağılımı), `POST /api/virman` (201), `POST /api/virman/{id}/iptal`.
  - Yazma uçları `ADMIN`/`MUHASEBE` veya `FINANS_WRITE` yetkisiyle korunuyor; tenant + şirket doğrulaması, dönem kilidi, tutar/2 hane validasyonu uygulanıyor.
- **Dokuz yönlü virman matrisi:** `CARI_CARI`, `CARI_BANKA`, `CARI_KASA`, `BANKA_CARI`, `KASA_CARI`, `KASA_BANKA`, `BANKA_KASA`, `KASA_KASA` ve onaylı `BANKA_BANKA`.
  - Cari→cari mahsupta kaynak cari `BORC` (bakiye −), hedef cari `ALACAK` (bakiye +) satırı alır; iki satır da `kaynakTip="VIRMAN"`, `kaynakId=virman.id` taşır ve `cari.bakiye == SUM(hareket.bakiyeEtkisi())` değişmezi korunur.
  - Banka/kasa taraflarında kilitli bakiye okuması, yetersiz bakiye kontrolü, `BankaHareketi`/`KasaHareket` kaydı (bakiye sonrası değerle) ve `VRM-YYYY-NNNNNN` numaralandırma yapılır.
  - `BANKA_BANKA` mevcut Finans Zekası onay akışına bağlanır (`referansTip="BANKA_TRANSFERI"`); onay/red/iptal durumları `FinansZekasiService` tarafından virman kaydına yansıtılır. Onaylanmış banka transferi virman ekranından iptal edilemez.
  - İptalde tek transaction içinde cari satırlar soft-iptal + bakiye ters kaydı; banka/kasa hareketleri kilitli bakiye düzeltmesi + satır temizliği; audit log ve dashboard yayını.

### Virman Merkezi ekranı (`/virman`)
- Yeni `Virman.vue` sayfası: 4 KPI kartı (bugünkü adet/hacim, onay bekleyen, toplam), arama/tür/durum/tarih aralığı filtreleri, sunucu taraflı sayfalı `AppDataTable` + mobil kart görünümü, boş/hata/iskelet durumları.
- **Yeni Virman sihirbazı:** kaynak/hedef türü (Cari/Banka/Kasa) ve hesap seçimi, aynı hesap engeli, tutar/tarih/değer tarihi/açıklama, tüm yönler için canlı “önce → sonra bakiye” etki önizlemesi, yetersiz bakiye uyarısı, `BANKA_BANKA` için onay notu, erişilebilir doğrulama ve backend hata gösterimi.
- **Detay ve iptal:** tüm virman alanları + iptal bilgisi; min. 3 karakter gerekçeli iptal diyaloğu; tamamlanmış banka transferinde iptal devre dışı + ipucu.
- Menü (Finans > Virman), `/virman` rotası (`FINANS_READ`), rota başlığı, QuickSearch kaydı ve tr/en i18n anahtarları (`virman` bölümü) eklendi.

### Testler
- Backend: yeni `VirmanEntegrasyonH2Test` (14 test: tüm yönler, bakiye değişmezleri, iptal/ters kayıt, onaylı banka-banka senkronizasyonu, validasyon/tenant) + `VirmanControllerTest` (8 test). Tam paket **3101 test** (0 hata, 1 skipped).
- Frontend: yeni `Virman.spec.js` (11 test) + navigasyon/i18n kayıt güncellemeleri. Tam paket **493 dosya / 4995 test**; lint, i18n:strict, design:check ve build temiz.

## [2.27.0] - 2026-12-30 (Gelişmiş cari ekleme ekranı — İl/İlçe seçici + görsel yenileme)

### Ortak İl / İlçe altyapısı
- Yeni `frontend/src/data/ilIlce.js`: 81 il + 973 ilçe statik veri (PTT kaynaklı, dış API/bağımlılık yok; ilk bundle’a girmeyen route chunk’ında).
- Yeni `frontend/src/components/cari/IlIlceSecici.vue`: bağlı (cascading) İl → İlçe seçimi; aranabilir `Dropdown`’lar, il seçilmeden ilçe pasif (“Önce il seçiniz”), il değişince ilçe temizlenir, eski kayıttaki liste dışı il/ilçe değeri kaybolmaz, `label for`/`aria-labelledby` bağları ve 2 kolon → mobilde tek kolon.

### POS “Yeni Cari Hesap Ekle” modalı — yeni tasarım
- Modal `size="xl"` (1040px), ikonlu başlık + alt başlık; kartlı bölüm düzeni:
  - **Temel Bilgiler** (her zaman açık): Ad/Firma, Telefon + Cari Türü, Vergi No + Vergi Dairesi, **İl + İlçe** (artık detay içinde gizli değil, ilk bakışta görünür).
  - **Adres & İletişim** (her zaman açık): E-posta, Yetkili Kişi + Yetkili Telefon, Adres.
  - **Ticari & Finansal** (katlanabilir, varsayılan kapalı; `aria-expanded`/`aria-controls`, chevron transform, `prefers-reduced-motion`): IBAN, Para Birimi, Kredi Limiti, Ödeme Vadesi, Etiketler, MERSİS, Ticaret Sicil, Web Sitesi, KEP Adresi, e-Fatura/e-Arşiv Mükellefi, Notlar.
- Alan çiftleri ayrı satır ızgarasında hizalandı; etiket stili ana formla uyumlu (13px, okunur); “Ad / Firma Adı * *” çift yıldız düzeltildi.

### Ana Cari Hesap formu — görsel yenileme
- İl/İlçe serbest metin inputları `IlIlceSecici` ile değiştirildi; Adres bölümü ikonlu ve belirgin.
- Diyalog `size="xl"`; bölüm başlıklarına ikonlar (`id-card`, `map-marker`, `user`, `wallet`, `list`, `briefcase`); Kredi & Vade tek satırda 3 kolon; kolon dengesi iyileştirildi.
- Mobil boşluk hatası düzeltildi: bölümler flex + `gap` token’larıyla düzenlendi (≤900px’te etiketlerin önceki input’a yapışması / 0px satır arası sorunu bitti).
- Eksik label bağları düzeltildi (Cari Türü, Para Birimi, Temsilci, fotoğraf, aktif switch); placeholder’lar kısaltıldı.
- PrimeVue dil paketlerine `aria.close` eklendi → diyalog kapatma butonu artık “Kapat”/“Close” erişilebilir adını kullanıyor.

### Test ve doğrulama
- Yeni `data/__tests__/ilIlce.spec.js` (81 il / 973 ilçe, sıralama, bilinen eşleşmeler) ve `components/cari/__tests__/IlIlceSecici.spec.js` (13 test: il→ilçe, temizleme, liste dışı değer, label/id).
- Güncellenen `HizliSatisYeniCari.spec.js`, `HizliSatisSadakat.spec.js`, `CariHesapFormDialog.spec.js`; frontend tam paket **492 dosya / 4980 test** geçti; lint / i18n:strict / design token / build / bundle (157,2 / 21,8 KB gzip) temiz.
- Canlı doğrulama: ana form 1040px, 81 il listesi, İstanbul → 39 ilçe → Kadıköy seçimi, Ankara→Çankaya; POS modalı 1040px, İl/İlçe ilk kartta yan yana, ticari bölüm `aria-expanded` false→true, 390px mobilde tek kolon + yatay taşma yok. Lighthouse `/cari-hesaplar` 100x4; `/hizli-satis` renk kontrastı geçti, Accessibility 97 (mevcut target-size: özet indirim ₺/% toggle butonları), diğer kategoriler 100. Docker **2.27.0**.

## [2.26.0] - 2026-12-30 (Yeni cari hesap ekleme detaylandırma + DB ticari alanları)

### Yeni cari hesap alanları (DB + API)
- **V230 migration:** `cari.cari_hesap` tablosuna `mersis_no VARCHAR(30)`, `ticaret_sicil_no VARCHAR(50)`, `web_sitesi VARCHAR(255)`, `kep_adresi VARCHAR(255)`, `e_fatura_mukellefi BOOLEAN NOT NULL DEFAULT FALSE`, `e_arsiv_mukellefi BOOLEAN NOT NULL DEFAULT FALSE` kolonları eklendi (`V230__cari_hesap_ticari_alanlar.sql`).
- `CariHesap` entity, `CariHesapDTO` (`@Size` sınırları + `@JsonProperty` ile `eFaturaMukellefi`/`eArsivMukellefi` camelCase adları) ve `CariHesapService` create/update/entity→DTO eşlemeleri güncellendi; boolean’lar null gelirse `false` kabul ediliyor.
- Mevcut alanlar (`vergiNumarasi`, `vergiDairesi`, `yetkiliKisi`, `yetkiliTelefon`, `il/ilce`, `iban`, `krediLimiti`, `odemeVadesi`, `paraBirimi`, `etiketler`, `notlar`) korunuyor.

### POS “Yeni Cari Hesap Ekle” modalı
- **Kritik hata düzeltildi:** Form `vergiNo` gönderdiği için vergi/TC numarası backend’e hiç kaydolmuyordu; `vergiNumarasi` olarak düzeltildi.
- Modal `lg` boyutuna alındı; masaüstünde 2 kolon, mobilde tek kolon.
- Her zaman görünür: Ad/Firma*, Telefon, Cari Türü, Vergi No/TC No, Vergi Dairesi.
- “Detaylı Bilgiler” altında: E-posta, Yetkili Kişi, Yetkili Telefon, İl, İlçe, IBAN, Para Birimi, Kredi Limiti, Ödeme Vadesi, Etiketler, MERSİS No, Ticaret Sicil No, Web Sitesi, KEP Adresi, e-Fatura/e-Arşiv Mükellefi anahtarları, Adres, Notlar.
- `bosYeniMusteri()` helper’ı ile tüm alanlar resetleniyor; API öncesi ortak `cariFormDogrula` çalışıyor; alan bazlı inline hatalar (`aria-invalid`/`aria-describedby`) ve backend vergi numarası çakışma hatasının vergi alanına bağlanması eklendi.

### Ana Cari Hesap formu
- `CariHesapFormDialog.vue`’e “Ticari Kayıtlar / e-Belge” bölümü eklendi: MERSİS No, Ticaret Sicil No, Web Sitesi, KEP Adresi, e-Fatura Mükellefi, e-Arşiv Mükellefi alanları create/edit’te doldurulup kaydediliyor.
- IBAN doğrulaması `cariFormDogrulama.js` içindeki paylaşılan `ibanGecerliMi` ile yapılıyor.
- **Mevcut hata düzeltildi:** Boş “Cari Türü” `""` olarak gidip backend `@Pattern` hatası (400) veriyordu; payload’da boş tür `null`’a normalize edildi.

### Test ve doğrulama
- Backend tam paket: **3079 test**, 0 hata, 1 skipped (`CariHesapServiceTest` +5, `CariHesapControllerTest` +1).
- Frontend tam paket: **490 dosya / 4953 test** (`CariHesapFormDialog`, `cariFormDogrulama`, yeni `HizliSatisYeniCari.spec.js`); lint / i18n:strict temiz; build + bundle **157,2 KB JS / 21,8 KB CSS gzip**.
- V230 migration PostgreSQL’e uygulandı; `flyway_schema_history` 230 `success=true`, altı kolon doğrulandı.
- Canlı tarayıcı testi: POS modalından “Test Cari Yeni Alanlar” oluşturuldu → vergi no `9876501234`, vergi dairesi, yetkili, il/ilçe, IBAN, MERSİS, ticaret sicil, web, KEP, kredi limiti, vade, etiket, notlar DB’de doğrulandı. Ana formdan boş cari türüyle “Test Cari Ana Form” oluşturuldu → `eFaturaMukellefi=true` ve yeni alanlar kaydedildi; test kayıtları silindi.
- Lighthouse `/cari-hesaplar`: 100/100/100/100; Docker **2.26.0**.

## [2.25.3] - 2026-12-30 (POS ürün kartları — stoksuz kart/çiplerde okunabilirlik)

### Sorun
- POS / Yeni Satış ekranındaki **Mevcut Ürünler** kartlarında `.product-card.stok-yok { opacity: 0.55 }` tüm metinleri solduruyordu. Açık temada ürün adı kontrastı 3,96, “Stok yok” 3,03, fiyat 2,67, KDV notu 2,34; koyu temada “Stok yok” 3,60, fiyat 3,03, KDV notu 2,71 (WCAG AA altı).
- Üstteki **Çok Satanlar** şeridindeki `.cok-satan-chip.stok-yok { opacity: 0.5 }` da stoksuz çiplerin ad/fiyatını okunmaz hale getiriyordu.
- Stoklu kartlardaki 12px `.kdv-not` metni `--text-muted` ile soluk görünüyordu.

### Düzeltme
- `PosUrunKarti.vue`: `.product-card.stok-yok` üzerinden `opacity` kaldırıldı; stoksuzluk opak `var(--bg-muted)` zemin + kesikli `var(--border-strong)` kenar ile ayrıştırılıyor; hover/active yükselme ve gölge kapatıldı; gri tonlu görsel filtresi korundu. `.kdv-not` rengi `var(--text-secondary)` yapıldı (12px metin her iki temada belirgin).
- `pos-hizli-satis.css`: `.cok-satan-chip.stok-yok` üzerinden `opacity` kaldırıldı; `var(--bg-muted)` zemin + kesikli kenar; hover kuralına `:not(.stok-yok)` eklendi.
- Metin renkleri `--text-primary`, `--danger-on-soft`, `--accent-text`, `--text-secondary` token’larıyla korunuyor.

### Test ve doğrulama
- `PosUrunKarti.spec.js` içine 4 kontrast regresyon testi eklendi (stoksuz kart/çipte `opacity` yok, zemin+kesikli kenar var, `.kdv-not` `--text-secondary`).
- Frontend tam paket **489 dosya / 4943 test** geçti; lint / i18n:strict temiz; build ve bundle (157,2 / 21,8 KB gzip) başarılı.
- Canlı tarayıcıda açık/koyu temada stoklu ve stoksuz kartların tüm metinleri ölçüldü: en düşük kontrast açık temada 6,41 (stoksuz fiyat), koyu temada 6,56 (stoksuz fiyat); tümü AA üzeri. Lighthouse `/hizli-satis`: renk kontrastı geçti; Accessibility 97 (yalnızca mevcut target-size bulgusu: özet indirim ₺/% toggle butonları 24px altı), Best Practices 100, SEO 100, Agentic Browsing 100; Docker **2.25.3**.

## [2.25.2] - 2026-12-30 (Metin sınıfı çakışması — koyu/açık temada okunmayan yazılar)

### Sorun
- `tailwind.css` içindeki `@theme inline` renk tokenlarından (`--color-primary/secondary/muted/accent`) Tailwind v4 otomatik `.text-primary/.text-secondary/.text-muted/.text-accent` utility’leri üretiyordu. `utilities` katmanı, `app.css`’teki aynı isimli uygulama sınıflarını eziyordu.
- Sonuç: `.text-muted` ve `.text-secondary` metinleri `--sh-muted` / `--sh-secondary` **arka plan** rengine boyanıyor (açık temada `#efede7`, koyu temada `#1c2027`), zeminle aynı renge düştükleri için okunmuyordu. `.text-primary` ise metin yerine petrol yeşili (`--sh-primary`) veriyordu.
- En belirgin örnek: Stoklar açılır satırındaki “Bu ürün hiçbir depoda bulunmuyor.” / “Özel fiyat tanımlı değil.” mesajları; ayrıca Teklifler, Teklif Listesi, Yetki Yönetimi, Hesap Ayarları, Şirketler ve Stok Detay ekranlarındaki aynı sınıflar.

### Düzeltme
- `app.css`’teki uygulama metin sınıfları çakışmayan adlara taşındı: `.metin-birincil` (`--text-primary`), `.metin-ikincil` (`--text-secondary`), `.metin-soluk` (`--text-muted`), `.metin-vurgu` (`--accent-text`).
- `Stoklar.vue`, `StokDetayDialog.vue`, `Teklifler.vue`, `TeklifListesi.vue`, `YetkiYonetimi.vue` (scoped `.role-tab-btn.aktif` seçicisi dahil), `HesapAyarlari.vue`, `Sirketler.vue` kullanımları yeni sınıflara güncellendi.
- Stoklar açılır satırındaki açıklayıcı boş mesajlar `metin-ikincil`, tablodaki `-` yer tutucuları `metin-soluk` kullanıyor; Stok Detay’daki boş fiyat mesajı/yer tutucu da aynı şekilde ayrıştırıldı.
- Tailwind token’larına, `tailwind.css`’e ve shadcn `components/ui/*` utility kullanımlarına (ör. `text-muted-foreground`, `bg-primary`, `text-primary` link varyantı) dokunulmadı.

### Test ve doğrulama
- Yeni `frontend/src/__tests__/metin-sinifi-cakismasi.spec.js`: app.css’te çakışan `.text-*` tanımı kalmadığını, `.metin-*` sınıflarının doğru token’lara bağlandığını, 7 dosyada eski sınıfların temizlendiğini ve Stoklar/StokDetayDialog boş mesaj–yer tutucu ayrımını doğrular.
- `formatlama-tutarliligi.spec.js` `.metin-vurgu` beklentisine güncellendi; frontend tam paket **489 dosya / 4939 test** geçti; lint / i18n:strict temiz.
- Açık ve koyu temada canlı tarayıcıda hesaplanan renk/kontrast doğrulandı: Stoklar satır detayındaki boş mesajlar açık temada `#47505c`, koyu temada `#c4c9d2` (AA üzeri); Lighthouse `/stoklar` 100/100/100/100; Docker **2.25.2**.

## [2.25.1] - 2026-12-29 (Veri İçe Aktar multipart/CSRF düzeltmesi — giriş ekranına atma giderildi)

### Veri İçe Aktar — multipart ve CSRF
- **Multipart başlığı geri geldi:** `importAPI` dört ucunda `Content-Type: multipart/form-data` yeniden gönderiliyor. `apiClient`’ın varsayılan `application/json` başlığı Axios 1.23’te `FormData`’yı JSON’a çeviriyor; backend `MultipartException` (500) dönüyordu. Tarayıcı adaptörü multipart başlığını gönderimde kaldırıp boundary’yi kendisi ekler.
- **FormData güvenlik ağı (`client.js`):** İstek interceptor’ı `config.data instanceof FormData` ise `Content-Type`’ı otomatik `multipart/form-data` yapar; teslimat fotoğrafı/imza gibi aynı hataya açık diğer yüklemeler de korunur.
- **Stateless JWT’de CSRF çerezi rotasyonu kapatıldı:** Spring Security’nin varsayılan `CsrfAuthenticationStrategy`’si her JWT-doğrulanmış istekte `XSRF-TOKEN` çerezini siliyor, bir sonraki istekte yeniden üretiyordu (cerez dönüşümlü olarak silinip eklendiği için POST’lar 401’e düşüp `/giris`’e atıyordu). `CsrfConfigurer.sessionAuthenticationStrategy(NullAuthenticatedSessionStrategy)` ile token oturum boyunca sabitlendi.
- **Logout:** `/api/kullanicilar/cikis` artık `jwt` ile birlikte `XSRF-TOKEN` çerezini de açıkça temizler (stateless strateji sonrası da).
- **Backend hata yönetimi:** `MultipartException` için `GlobalExceptionHandler` 500 yerine anlamlı 400 (`Dosya yükleme isteği multipart/form-data olmalıdır.`) döner.

### Testler
- `dosyaImport.spec.js` (4 uç multipart başlığı + FormData) ve `client.spec.js` FormData/JSON interceptor testleri; `cariRiskli.spec.js` multipart config beklentisi güncellendi.
- `CsrfSecurityTest`: JWT ile doğrulanmış ardışık isteklerde `XSRF-TOKEN` çerezini silinmediğini doğrulayan regresyon testi (mock JwtUtil/AktifOturumService/UserDetailsService).
- `GlobalExceptionHandlerTest` + `VeriImportControllerTest`: multipart olmayan istekte 400 testi.
- `ServisTedarikH2EntegrasyonTest`: gece yarısı sınırında `now + 1 saat` ertesi güne taşıp “bugün” sayımını bozuyordu; randevu bugün 23:59’a sabitlendi.

### Doğrulama
- Backend tam paket: **3073 test**, 0 hata, 1 skipped. Frontend tam paket: **488 dosya / 4934 test**; lint / i18n:strict temiz.
- Canlı tarayıcı testi (masaüstü `raspel_stok.csv`, 671 satır): istek `multipart/form-data; boundary=...` gitti, **668 başarılı** + 3 negatif miktar hatası; sayfa `/veri-aktar`’da kaldı, oturum kapanmadı, backend restart/OOM yok; test stokları temizlendi.
- Lighthouse `/veri-aktar`: 100/100/100/100; Docker **2.25.1**.

## [2.25.0] - 2026-12-29 (Veri İçe Aktar: bellek/restart, BOM, barkod ve timeout düzeltmeleri)

### Stok / Cari / Hareket toplu içe aktarma
- **Parçalı (chunk) yazım:** Satırlar 500’lük parçalar halinde işlenip tek transaction’da yazılıyor (`CariHesapService.topluOlustur`, `HareketService.topluOlustur`, mevcut `StokService.topluOlustur`); bellek tüketimi dosya boyutundan bağımsız. Bir parça hata verirse transaction geri alınıp satır bazında tekrar denenir, hatalı satırlar diğerlerinden ayrılır (kısmi başarı korunur).
- **Barkod üretimi düzeltmesi:** Toplu stok aktarımında `baslangicSira` bir kez okunup `ean13UretArdisik` ile sıralı üretim yapılıyor; barkodu boş 50+ (test: 120) satırda “Otomatik barkod üretilemedi” hatası kalktı, satır başına DB sorgusu yok edildi.
- **BOM ve başlık doğrulaması:** UTF-8 BOM (`\uFEFF`) temizleniyor; zorunlu kolonlar eksikse net 400 mesajı (`Dosya başlığında zorunlu kolon(lar) eksik: ...`).
- **Hata yönetimi:** Response hata listesi 100 ile sınırlandı (“Daha fazla hata gizlendi…”); negatif stok miktarı satır bazında `miktar negatif olamaz` mesajıyla raporlanıyor; parça/fallback hataları loglanıyor.
- **Alış faturası:** İşlenen her faturanın kalem listesi temizlenerek bellek tavanı korunuyor; BOM/başlık doğrulaması ve hata sınırı eklendi.

### Frontend
- **Uzun timeout:** `/import/*` uçlarına 300 sn timeout (`IMPORT_TIMEOUT_MS`); büyük dosyalarda 30 sn’de iptal sorunu giderildi.
- **Multipart:** `importAPI` çağrılarından elle `Content-Type: multipart/form-data` başlığı kaldırıldı (boundary’yi tarayıcı ekliyor).
- **Veri İçe Aktar ekranı:** Dosya adı + okunur boyut, yüklenirken “Aktarılıyor…” ve büyük dosya bilgi notu (`role=status`), buton disabled ile çift gönderim engeli, sonuç kutusunda backend `mesaj` özeti; yeni tr/en i18n anahtarları (`aktariliyor`, `buyukDosyaNotu`).

### Doğrulama
- **Masaüstü `raspel_stok.csv` (671 satır, BOM’lu, tüm barkodlar boş):** 668 ürün başarıyla aktarıldı; yalnızca negatif miktarlı 3 satır (`-7`, `-23`, `-1`) anlamlı hatayla raporlandı (önceden BOM nedeniyle 0/671 ve 50+ satırda barkod hatası). Backend restart/OOM yok (`RestartCount=0`); test verileri temizlendi.
- Backend hedefli testler (`VeriImportControllerTest`, `BarkodUretServiceTest`, `StokServiceBarkodTest`, `SecurityConfigTest`) ve tam paket geçti (**3070 test**, 0 hata, 1 skipped).
- Frontend **487 dosya / 4928 test** geçti; lint / i18n:strict / design:check temiz; bundle **157,2 KB JS / 21,8 KB CSS gzip**; Docker 2.25.0.

## [2.24.0] - 2026-12-29 (Oturum sayacı sağlamlaştırma + arama ikonları hizalama)

### Oturum sayacı
- **Sunucu tabanlı kalan süre:** `LoginResponse.expiresInMs` eklendi (giriş, şirket seçimi, 2FA, passkey, QR onayı ve oturum uzatma yanıtlarında); istemci kendi saatine güvenmek yerine `oturumBitisYerel = Date.now() + expiresInMs` hesaplayıp saklıyor. Eski yanıtlarda (`expiresInMs` yok) `tokenExpiresAt` yedeğine düşülüyor.
- **İnsan dostu format:** `< 1 saat` → `dk:sn` (`04:09`), `< 24 saat` → `sa:dk:sn` (`23:59:59`), `≥ 24 saat` (“Beni hatırla”, 7 gün) → `6g 23sa` / `1g 00sa`; 3+ haneli saat/dakika gösterimi imkânsız.
- **Savunma:** 8 günden uzun veya geçersiz bitişler (istemci/sunucu saat kayması, bozuk kayıt) geçersiz sayılıp sayaç gizleniyor; sayaç yanlışlıkla çıkış tetiklemiyor. `.oturum-sure` sabit `min-width: 7ch` + `tabular-nums` ile zıplamıyor.
- **Testler:** `frontend/src/utils/oturumSayaci.js` saf fonksiyonları (`oturumKalanHesapla`, `oturumKalanMetni`), util testleri, `OturumSayaci` davranış testleri ve `authStore` `oturumBitisYerel` persist/restore/clear testleri; backend `KullaniciServiceTest` oturum uzatma `expiresInMs` doğrulaması.

### Arama ikonları
- **QuickSearch:** satır `flex-wrap: nowrap; min-width: 0`, arama ikonu sabit `1.125em` inline-flex kutu, input `min-width: 0; width: 100%`, mikrofon butonu sabit `var(--dokunma-hedef)` kutu, `ESC` etiketi `flex: 0 0 auto; white-space: nowrap`; ≤480px’de ESC gizlenip boşluklar tokenlarla azaltılıyor.
- **Ortak arama alanları / sidebar:** `.sidebar-arama` ikonu sabit `1em` kutu, metin `ellipsis`, `kbd` sabit; `.arama-kutu`, `.arac-arama`, `.tablo-arama`, `.surucu-arama` ikonları inline-flex sabit kutu (mevcut `position: static` / `transform: none` korunuyor). `design:check` ham değer sayıları artmadı.
- **Görsel regresyon:** `arama-ikonlari.cy.js` — 1366×768 ve 1920×1080 QuickSearch geometri (dikey merkez ±3px, yatay çakışma yok, taşma yok), 390×844 dar ekran (ESC gizli, hizalı), 1440×900 sidebar satırı.
- **PWA/cache kontrolü:** `nginx.conf` (`index.html` no-store, `sw.js` no-cache, hash’li varlıklar immutable) ve `src/sw.js` (sürüm bazlı cache + `cleanupOutdatedCaches`, NetworkFirst navigasyon) zaten doğru; değişiklik gerekmedi.

### Doğrulama
- Frontend: **486 dosya / 4920 test** geçti; lint / i18n:strict / design:check temiz; build başarılı; bundle **157,2 KB JS / 21,8 KB CSS gzip**.
- Cypress: `arama-ikonlari` 4/4, `navigation` 16/16, `a11y-smoke` 27/27.
- Backend: `KullaniciServiceTest` + `KullaniciControllerTest` geçti; tam backend paketi **3065 test** (0 hata, 1 skipped).
- Docker 2.24.0; backend/frontend/SeaweedFS healthy; `/api/durum` 2.24.0.

## [2.23.0] - 2026-12-29 (Altyapı: MinIO kaldırıldı — SeaweedFS + AWS SDK v2 S3 geçişi)

### Nesne depolama yeniden kurulumu
- **MinIO tamamen kaldırıldı:** MinIO sunucusu, `io.minio:minio` Java SDK'sı, `MinioConfig`, `MINIO_*` ortam değişkenleri, Compose `minio` servisi/`minio_data` hacmi, test/TRIVY muafiyetleri ve aktif doküman referansları kaldırıldı.
- **Depolama soyutlaması:** Yeni `NesneDeposu` arayüzü + `S3NesneDeposu` (AWS SDK v2 `software.amazon.awssdk:s3` 2.61.8, özel endpoint, path-style erişim, URLConnection HTTP istemcisi, bağlantı/soket zaman aşımları) + `YerelNesneDeposu`; `DosyaDepolamaService` mevcut üst seviye API'sini korur, `kullanim().tip` değeri `s3`/`local` döner.
- **Yapılandırma:** `app.storage.s3.*` (`S3_ENDPOINT`, `S3_PUBLIC_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_BUCKET`, `S3_REGION`, `S3_PATH_STYLE`, `S3_*_TIMEOUT_MS`); prod varsayılanı `APP_STORAGE_TYPE=s3`; `ProdGuvenlikKontrolu` S3 kimlik bilgileri, zayıf anahtar ve `S3_ENDPOINT` http(s) doğrulaması yapar (fail-fast). `S3_PUBLIC_ENDPOINT`, tarayıcıya dönen imzalı URL'ler için genel adresi tanımlar.
- **SeaweedFS (Compose):** `chrislusf/seaweedfs:4.59` digest pinli servis; master/volume/filer/S3 gateway tek süreçte (`server -s3 -filer`), S3 kimlik doğrulaması (`s3.json` ortam değişkenlerinden üretilir), `9333/cluster/status` healthcheck'i, kaynak limitleri, `seaweedfs_data` hacmi; dev compose'da `DEV_S3_PORT`/`DEV_S3_UI_PORT`; backend `depends_on: seaweedfs (healthy)`.
- **Veri taşıma:** Mevcut `raspel-erp` bucket'ı (21 nesne: avatarlar, logolar, belgeler, fotoğraflar, imzalar, sohbet dosyaları, yedekler) S3'ten S3'e rclone ile taşındı ve `rclone check` ile 0 fark doğrulandı; eski MinIO hacmi ve imajı kaldırıldı.
- **V229 migration:** `sistem.backup_ayar.provider` varsayılanı `S3` yapıldı, eski `MINIO` değerleri `S3` olarak güncellendi.
- **Yedekleme:** Bulut kopyaları S3 nesne deposunu kullanır (`BackupService` mesaj/comment güncellemeleri); `BackupService.isNesneDeposuAktif()`; S3 yoksa açık hata (sahte başarı yok).
- **İmzalı URL:** `presignedUrl` güvenli çoklu klasör yollarını (`avatars/s4`) destekler; AWS SDK v2 `S3Presigner` + `S3_PUBLIC_ENDPOINT` ile tarayıcıda açılabilir imzalı URL üretir.
- **Frontend:** Sistem Durumu `tip=s3` için "S3 (SeaweedFS)" gösterir; Yedekler sağlayıcı seçeneği "S3 uyumlu (SeaweedFS vb.)" ve varsayılan `S3`.
- **Doğrulama:** `DosyaDepolamaServiceTest`, `S3NesneDeposuTest`, `ProdGuvenlikKontroluTest` ve tam backend paketi (**3065 test**, 0 hata, 1 skipped) + tam frontend paketi (**484 dosya / 4902 test**) yeşil; canlı doğrulamada `/api/sistem/durum` `tip=s3` + 21 nesne, taşınan logo/avatar dosyaları 200, yeni dosya yükleme + backend üzerinden okuma + imzalı URL ile doğrudan S3 erişimi (200), yedek bulut senkronizasyonu (S3) doğrulandı; Docker 2.23.0.

## [2.22.0] - 2026-12-28 (Faz 8: e-Defter + e-SMM + VoIP/CTI)

### e-Belge (`ebelge` şeması, `/e-belge`)
- **Entegratör yapılandırması:** şirket başına entegratör adı, API URL, API anahtarı (maskeli döner; boş bırakılırsa korunur / “temizle” ile silinir), ortam (`TEST/CANLI`), aktiflik; uygulama seviyesi `app.ebelge.url` fallback’i; `saglayiciTanimli` durumu.
- **e-Defter:** `EDF-YYYY-NNNNNN`; dönem (yıl/ay) + defter türü (`YEVMIYE/KEBIR/ENVANTER`); tutarlar gerçek muhasebe fişlerinden (iptal hariç) otomatik hesaplanır (kayıt sayısı, toplam borç/alacak); dönem+tür tekilliği; `TASLAK` için açıklama düzenleme/silme; gönderim (`POST /edefterler/{id}/gonder`) adaptör üzerinden yapılır.
- **e-SMM:** `ESM-YYYY-NNNNNN`; müşteri cari + kalemler (açıklama/miktar/birim fiyat), KDV ve stopaj oranları; brüt, KDV, net, stopaj ve tahsil edilecek tutarlar sunucuda hesaplanır; `TASLAK → GONDERILDI` / `IPTAL`.
- **Gönderim & hata yönetimi:** sağlayıcı tanımlı değilse gönderim açık hatayla (`e-Belge entegratoru yapilandirilmamis ...`) 400 döner, `HATA` gönderim kaydı ve belge üzerinde hata mesajı kalıcıdır; sahte başarı üretilmez. HTTP adaptörü (`EBelgeAdapter`) DB ayarı veya uygulama ayarıyla `Authorization: Bearer` çağrısı yapar, yanıtı `entegratorYanit` olarak saklar (8000 karakter).
- **Ekran:** `/e-belge` — 9 KPI + sağlayıcı uyarı bandı; e-Defter / e-SMM / Entegratör Ayarları / Gönderim Geçmişi sekmeleri.

### VoIP / CTI (`voip` şeması, `/voip`)
- **Sağlayıcı ayarı:** sağlayıcı (`OZEL/TWILIO/VONAGE/NETGSM/BULUT_SANTRAL`), API URL/anahtar (maskeli), dahili no, arama yetkisi, aktiflik; otomatik üretilen `gelenWebhookAnahtari` ve webhook yolu; `app.voip.url` fallback’i.
- **Tıkla-ara:** `POST /api/voip/aramalar`; sağlayıcı yapılandırılmadıysa açık hata döner ve çağrı kaydı oluşturulmaz; başarılı çağrıda `CGR-YYYY-NNNNNN` kaydı `CALIYOR` durumunda açılır.
- **Gelen arama ekranı:** `GET /api/voip/gelen-bekleyen` (son 30 dk açık gelen çağrılar); ekranda 4 sn polling + süre sayacı, “Cevapla / Reddet / Tamamla” aksiyonları, kapatılınca üst banner.
- **Webhook (`POST /api/voip/webhook/{anahtar}`, public + CSRF muaf):** `GELEN_ARAMA` (idempotent; aynı `saglayiciCagriId` için mevcut çağrıyı döner), `CEVAPLANDI`, `TAMAMLANDI`, `CEVAPSIZ`, `MESGUL`, `BASARISIZ`; süre hesabı, not/kayıt bağlantısı, telefondan cari eşleştirmesi; geçersiz anahtar 404.
- **Çağrı kaydı & yaşam döngüsü:** yön/durum/tarih/arama filtresi; detayda olay geçmişi; manuel durum geçişleri (izinli geçişler, terminal durumlar 400) ve not/kayıt URL güncelleme.
- **Ekran:** `/voip` — 9 KPI + sağlayıcı uyarı bandı; Çağrı Kayıtları / Tıkla-Ara / Entegratör Ayarları sekmeleri; webhook adresi kopyalama.

### Altyapı & doğrulama
- **V228 migration:** `ebelge` (ayar/edefter/esmm/gonderim) + `voip` (ayar/cagri/olay) şemaları, unique kısıtlar/indeksler, `EBELGE_READ/WRITE`, `VOIP_READ/WRITE`, grant’ler; `SeriNoServisi` EDF/ESM/CGR sayaçları; `/api/voip/webhook/**` public; test şeması güncellendi.
- Hedefli backend testleri (H2 entegrasyon 5 + güvenlik 5 + adaptör 10) + önceki faz regresyonu geçti; frontend **484 dosya / 4902 test**, lint/i18n/design temiz, bundle **157,0 KB JS / 21,8 KB CSS gzip**; Cypress yeni spec 4/4, `a11y-smoke` 27/27, `navigation` 16/16; Lighthouse `/e-belge`, `/voip` **100/100/100/100**. Final tam paketler: backend **3048 test** (0 hata, 1 skipped), frontend **484 dosya / 4902 test**, Cypress **44 spec / 316 test** — tümü geçti.
- Canlı E2E: e-Defter gerçek muhasebe fişlerinden (12 kayıt, 25.365 borç/alacak); e-SMM hesapları (12.500 brüt, 2.500 KDV, 1.250 stopaj, 13.750 tahsil); sağlayıcı yokken gönderimler açık 400 + `HATA` kaydı; ayar maskeleme/URL doğrulama; VoIP tıkla-ara sağlayıcı yokken 400 ve kayıt oluşmuyor; webhook ile gelen çağrı idempotent → cevaplandı → tamamlandı (42 sn), cevapsız (15 sn), manuel tamamlama, not/kayıt güncelleme, geçersiz geçiş 400, yanlış anahtar 404; test verileri temizlendi; V228 PostgreSQL’de; Docker 2.22.0.

### Faz 0–8 kapanışı
- Tüm fazlar (platform + yardım masası/bilgi bankası/canlı destek, abonelik + pazarlama, dijital imza + belge akışı, teknik servis + tedarik merkezi, kalite + bakım + PLM, işe alım + performans + özlük + filo, özel alanlar + otomasyon, e-Defter/e-SMM + VoIP) tamamlandı ve yayınlandı.

## [2.21.0] - 2026-12-28 (Faz 7: Özel Alanlar / Form Düzeni + Otomasyon Kural Motoru)

### Özel Alanlar & Form Düzeni (`ozel_alan` şeması, `/ozel-alanlar`)
- **Alan tanımları:** varlık türleri (`CARI, STOK, FATURA, PERSONEL, PROJE, SIPARIS, GOREV`); 11 alan tipi (`METIN, METIN_UZUN, SAYI, TARIH, TARIH_SAAT, BOOLEAN, SECIM, COKLU_SECIM, EPOSTA, TELEFON, URL`); zorunluluk, varsayılan değer, seçenekler, doğrulama (`min/max/regex`), sıra, aktiflik; alan kodu slug kuralı + varlık türü içinde tekil; değer varken tip değiştirme/silme engeli.
- **Değerler:** kayıt bazlı (`varlikTuru` + `kayitId`) kısmi upsert; tip/format/aralık/seçenek/regex doğrulamaları, zorunlu alan kontrolü, bilinmeyen alan kodu 400, boş opsiyonel değer kaydı siler; 400 hata mesajları kullanıcıya toast ile iletilir.
- **Form düzeni:** varlık türü başına bölümler + alan kodları sırası; varsayılan düzen (tüm aktif alanlar tek “Genel” bölümünde); aynı alan kodunun iki bölümde olması 400; `PUT` ile kaydet, `DELETE` ile varsayılana dön.
- **Ekran:** `/ozel-alanlar` — varlık türü seçici + KPI + Alanlar / Form Düzeni / Değerler sekmeleri; dinamik değer formu (tipe göre kontrol) ve bölüm bazlı form düzenleyici.

### Otomasyon Kural Motoru (`otomasyon` şeması, `/otomasyon`)
- **Kurallar:** `KRL-YYYY-NNNNNN`; varlık türü + olay (`OLUSTURULDU/GUNCELLENDI/SILINDI/DURUM_DEGISTI`), öncelik, `AKTIF/PASIF`; koşullar (11 operatör: eşitlik, içerir, sayısal karşılaştırma, boş/dolu, listede) AND ile değerlendirilir; aksiyonlar: `BILDIRIM_OLUSTUR`, `GOREV_OLUSTUR`, `OZEL_ALAN_GUNCELLE`, `EPOSTA_GONDER`, `OLAY_YAYINLA`; kayıt sırasında zorunlu parametre doğrulaması.
- **Outbox / kuyruk:** `POST /api/otomasyon/olaylar` idempotency anahtarlı olay kuyruğa alınır (aynı anahtar mevcut olayı döner); `POST /api/otomasyon/olaylar/isle` bekleyen olayları toplu işler; her kural çalışması `olay:{id}:kural:{id}` anahtarıyla idempotenttir; sonuç `ISLENDI`/`HATA`/`ATLANDI` (derinlik koruması).
- **Döngü koruması:** `OLAY_YAYINLA` yeni olayı `derinlik+1` ile kuyruğa alır; `MAX_DERINLIK=3` üstü olaylar işlenmeden `ATLANDI` (“Dongu korumasi: maksimum derinlik asildi”).
- **Sahte başarı yok:** `EPOSTA_GONDER` SMTP yapılandırılmadıysa açık hata (`E-posta saglayicisi yapilandirilmamis (SMTP)`) ile çalışma/olay `HATA` olur.
- **Dry-run:** `POST /api/otomasyon/kurallar/{id}/dene` koşul detaylarını ve simüle aksiyonları döner; yan etki üretmez, `DRY_RUN` çalışma kaydı + log bırakır.
- **Geçmiş:** olay detayında ilgili çalışmalar; çalışma detayında tetikleyici veri, koşul/aksiyon sonuçları ve aksiyon logları; özet metrikleri.
- **Ekran:** `/otomasyon` — Kurallar / Olay Kuyruğu / Çalışma Geçmişi sekmeleri; kural formu (koşul + tipe göre aksiyon alanları), dry-run dialogu, olay yayınlama, “Kuyruğu İşle”, çalışma detayı.

### Altyapı & doğrulama
- **V227 migration:** `ozel_alan` (alan/deger/form_duzeni) + `otomasyon` (kural/olay/calisma/calisma_log) şemaları, unique kısıtlar/indeksler, `OZEL_ALAN_READ/WRITE`, `OTOMASYON_READ/WRITE`, grant’ler; `SeriNoServisi.otomasyonKuralNoUret`; test şeması güncellendi.
- Hedefli backend testleri (H2 entegrasyon 3 + güvenlik 4) + önceki faz regresyonu geçti; frontend **481 dosya / 4888 test**, lint/i18n/design temiz, bundle **156,7 KB JS / 21,8 KB CSS gzip**; Cypress yeni spec 4/4, `a11y-smoke` 25/25, `navigation` 16/16; Lighthouse `/ozel-alanlar`, `/otomasyon` **100/100/100/100**.
- Canlı E2E: 3 özel alan + değer doğrulamaları (5 adet 400), form düzeni varsayılan→2 bölüm→tekrar 400→silme; `KRL-2026-000001` dry-run (koşul true/false, yan etkisiz), idempotent olay yayını (aynı olay ID), kuyruk işleme → bildirim (4320) + görev (1) + özel alan güncelleme (`["vip","riskli"]`), e-posta kuralı SMTP yokken `HATA`, döngü kuralı derinlik 2→3 olayı `ATLANDI`; test verileri (bildirim/görev dahil) temizlendi; V227 PostgreSQL’de; Docker 2.21.0.

### Sıradaki
- Faz 8: e-Defter + e-SMM + VoIP/CTI.

## [2.20.0] - 2026-12-28 (Faz 6: İşe Alım ATS + Performans + Özlük + Filo Yönetimi)

### İşe Alım / ATS (`isealim` şeması, `/ise-alim`)
- **İlanlar:** `ILN-YYYY-NNNNNN`; departman/pozisyon, konum, çalışma şekli (`TAM_ZAMANLI/YARI_ZAMANLI/SOZLESMELI/STAJ`), deneyim seviyesi, maaş aralığı, açılış/kapanış; `TASLAK → YAYINDA → KAPALI/IPTAL` ve yeniden yayınlama; başvuru istatistikleri.
- **Başvurular:** aday bilgileri/özgeçmiş/kaynak, `YENI → ELEME/MULAKAT/TEKLIF/ISE_ALINDI/REDDEDILDI/GERI_CEKILDI` akışı; mülakat planlama (tür, tarih, süre, mülakatçı, değerlendirme + 1–5 puan); teklif oluşturma/güncelleme (`HAZIRLANDI → GONDERILDI → KABUL_EDILDI/REDDEDILDI/IPTAL`).
- **İşe al:** başvurudan gerçek `Personel` kaydı oluşturma (TC tekillik kontrolü, ilan/tekliften departman-pozisyon-maaş devri, rol/kullanıcı hesabı bağlama); başvuru `ISE_ALINDI`, teklif `KABUL_EDILDI`.
- **Ekran:** `/ise-alim` — İlanlar / Başvurular sekmeleri + KPI (dönüşüm oranı dahil), aday detay dialogunda mülakat/teklif/işe al akışları.

### Performans (`performans` şeması, `/performans`)
- **Şablonlar:** kriterler + ağırlık toplamı 100 zorunluluğu; kullanılan kriter silinemez; dönem tipleri `AYLIK/CEYREK/YILLIK/OZEL`.
- **Dönemler:** `PRF-YYYY-NNNNNN`; şablon, tarih aralığı, `TASLAK → ACIK → KAPALI`; değerlendirme yalnız açık dönemde başlatılır (personel başına tek).
- **Değerlendirmeler:** kriter bazlı 1–5 puan + yorum, ağırlıklı `genelPuan` (örn. 4.4), genel yorum; `TASLAK → TAMAMLANDI` (tüm kriterler puanlı olmalı) ve yeniden açma; tamamlanmış düzenlenemez.
- **Hedefler:** hedef/gerçekleşen değer, birim, tarih aralığı; ilerleme yüzdesi; `ACIK → TAMAMLANDI/IPTAL`.
- **Ekran:** `/performans` — Şablonlar / Dönemler (değerlendirme dialogu) / Hedefler sekmeleri + KPI.

### Özlük Dosyası (`ozluk` şeması, `/ozluk`)
- **Dosyalar:** `OZL-YYYY-NNNNNN`; personel başına tek dosya; açılışta varsayılan **onboarding görevleri** (sözleşme, kimlik/diploma, SGK işe giriş, İSG eğitimi) + olay kaydı.
- **Belgeler:** tür (`KIMLIK/IKAMETGAH/DIPLOMA/SERTIFIKA/SAGLIK_RAPORU/SOZLESME/SGK_BILDIRGE/ISG_BELGESI/REFERANS/DIGER`), geçerlilik + hatırlatma günü; otomatik durum (`GECERLI`, `YAKINDA_SURESI_DOLACAK`, `SURESI_DOLMUS`) veya manuel `EKSIK`.
- **Görevler:** onboarding/offboarding/genel; `BEKLIYOR → TAMAMLANDI/IPTAL`, geri alma; tamamlamada olay kaydı.
- **Ayrılık (offboarding):** çıkış tarihi + açıklama ile dosya `AYRILDI`, varsayılan offboarding görevleri (zimmet, yetki kapatma, mutabakat, çıkış görüşmesi) ve personel pasifleştirme.
- **Hatırlatmalar:** süresi yaklaşan ve süresi dolan belgeler (kalan gün ile); olay geçmişi.
- **Ekran:** `/ozluk` — Dosyalar / Belge Hatırlatmaları sekmeleri; dosya detayında Belgeler / Görevler / Olay Geçmişi / Dosya Bilgisi + Ayrılık İşlemi.

### Filo Yönetimi (`filo` şeması, `/filo`)
- **Araçlar:** plaka (normalize + şirket içi tekil), marka/model/yıl/tür/yakıt, şasi/motor, alış, güncel km, sürücü, durum (`AKTIF/BAKIMDA/ARIZALI/HURDA/KIRADA`), sigorta/kasko/muayene bitişleri; araç detayında tüm kayıtlar + gider/tüketim özeti.
- **Sürücüler:** personel bağlantısı, ehliyet sınıfı/no/bitiş, araç ataması, aktiflik.
- **Bakım:** tür/tarih/km/tutar/servis/sonraki bakım; tamamlanan bakım aracın güncel km’sini ilerletir.
- **Yakıt:** km/litre/birim fiyat/tutar (biri girilince diğeri hesaplanır), istasyon, fiş no; güncel km güncellenir.
- **Masraf:** otopark/köprü-otoyol/sigorta/vergi/ceza/yıkama/kiralama/diğer.
- **Sigorta:** trafik/kasko poliçeleri; araçtaki sigorta/kasko bitiş tarihleriyle senkron.
- **Raporlar:** tarih aralığı filtresi; özet (araç, yakıt, bakım, masraf, toplam gider, km, ortalama tüketim), araç bazlı ve aylık dökümler.
- **Ekran:** `/filo` — Araçlar / Sürücüler / Bakım / Yakıt / Masraflar / Sigortalar / Raporlar sekmeleri + KPI.

### Altyapı & doğrulama
- **V226 migration:** `isealim`, `performans`, `ozluk`, `filo` şemaları (19 tablo), unique kısıtlar/indeksler, `ISEALIM_READ/WRITE`, `PERFORMANS_READ/WRITE`, `OZLUK_READ/WRITE`, `FILO_READ/WRITE` yetkileri, grant’ler; `SeriNoServisi` ILN/PRF/OZL sayaçları; test şeması güncellendi.
- Hedefli backend testleri (H2 entegrasyon 4 + güvenlik 6) + önceki faz regresyonu geçti; frontend **478 dosya / 4872 test**, lint/i18n/design temiz, bundle **156,3 KB JS / 21,7 KB CSS gzip**; Cypress yeni spec 4/4, `a11y-smoke` 23/23, `navigation` 16/16; Lighthouse `/ise-alim`, `/performans`, `/ozluk`, `/filo` **100/100/100/100**.
- Canlı E2E: ilan→başvuru→mülakat→teklif→işe al (`Canli Aday`, dönüşüm %100); şablon→açık dönem→değerlendirme (genel puan 4.4, `TAMAMLANDI`)→hedef (%25); özlük dosyası (`OZL-2026-000001`, 4 onboarding görevi, belge durumları `GECERLI/SURESI_DOLMUS/YAKINDA_SURESI_DOLACAK/EKSIK`, hatırlatma 1+1, ayrılık + 4 offboarding görevi, personel pasif); filo aracı (`34 TEST 001`, tekil plaka 400, yakıt 1800, bakım 2500 + km 1500, masraf 300, sigorta senkron, sürücü, rapor toplam 4600); test verileri temizlendi; V226 PostgreSQL’de; Docker 2.20.0.

### Sıradaki
- Faz 7: Özel Alanlar / Form Düzeni + Otomasyon Kural Motoru.

## [2.19.0] - 2026-12-28 (Faz 5: Kalite Yönetimi + Bakım Yönetimi + PLM)

### Kalite Yönetimi (`kalite` şeması, `/kalite`)
- **Kontrol planları:** `KP-YYYY-NNNNNN`; plan bilgileri + noktalar (`GORSEL/OLCUM/TEST/BELGE`, hedef değer, tolerans min/max, birim, zorunlu); güncellemede mevcut nokta id’leri korunur, kaldırılan noktalar pasifleştirilir; kaydı olan plan silinemez.
- **Kontrol kayıtları:** plan/nokta, lot no, örnek adet, ölçüm değeri; tolerans sınırlarından otomatik `UYGUN/UYGUNSUZ` hesabı (manuel sonuç desteği); özet `uygunOran`.
- **NCR:** `NCR-YYYY-NNNNNN`; kaynak (`URETIM/KALITE/SATINALMA/MUSTERI/DIGER`), kök neden, düzeltici/önleyici faaliyet, sorumlu, hedef tarih; `ACIK → INCELEME → DUZELTME → KAPALI` / `IPTAL` akışı; kapalı NCR düzenlenemez.
- **Ekran:** `/kalite` — Kontrol Planları / Kontrol Kayıtları / NCR sekmeleri + KPI.

### Bakım Yönetimi (`bakim` şeması, `/bakim`)
- **Ekipman:** `EKP-YYYY-NNNNNN`; kategori, marka/model, seri no, lokasyon, sorumlu, periyodik gün, son/sonraki bakım tarihi, durum (`AKTIF/BAKIMDA/ARIZALI/HURDA`); bakım gecikme rozeti; açık emri/arızası olan ekipman hurdaya ayrılamaz.
- **Bakım emirleri:** `BKM-YYYY-NNNNNN`; tür (`PERIYODIK/ARIZA/ONLEYICI`), öncelik, planlanan tarih, atanan; `ACIK → PLANLANDI → DEVAM_EDEN → TAMAMLANDI` / `IPTAL`; işçilik/parça/dış hizmet kalemleri ve maliyet; tamamlamada ekipmanın son bakım tarihi + periyodik güne göre sonraki bakım tarihi güncellenir.
- **Arızalar:** ekipman arıza kaydı (öncelik, bildiren, atanan), `ACIK → BAKIMDA → COZULDU` / `IPTAL`, çözüm metni; arızadan tek tıkla bakım emri oluşturma/bağlama; ekipman durumu otomatik güncellenir.
- **Ekran:** `/bakim` — Ekipmanlar / Bakım Emirleri / Arızalar sekmeleri + KPI (açık/gecikmiş emir, arızalı ekipman, bu hafta bakım, toplam maliyet).

### PLM (`plm` şeması, `/plm`)
- **Ürün revizyonları + BOM:** ürün bazında revizyon kodu (`R1`, `R2`…), BOM kalemleri (hammadde, miktar, birim, fire oranı); `TASLAK → ONAYDA → AKTIF → ARSIV` / `IPTAL`; bir revizyon `AKTIF` olunca aynı ürünün diğer aktif revizyonu otomatik `ARSIV`.
- **Değişiklik talepleri (ECR/ECO):** `ECR-YYYY-NNNNNN`; kaynak, ürün, mevcut/hedef revizyon, gerekçe, etki analizi, sorumlu, hedef tarih; `ACIK → INCELEME → ONAYDA → ONAYLANDI → UYGULANDI` / `REDDEDILDI` / `IPTAL`; onayda onaylayan/tarih, uygulamada hedef revizyon otomatik `AKTIF`.
- **Teknik dokümanlar:** ürün + kod bazında versiyonlama (`TEKNIK_RESIM/SEME/KULLANMA_KILAVUZU/TEST_RAPORU/DIGER`), `TASLAK → YAYINDA → ARSIV`, yeni versiyon oluşturma, versiyon geçmişi; yeni sürüm `YAYINDA` olunca eski yayındaki sürüm arşivlenir.
- **Ekran:** `/plm` — Ürün Revizyonları / Değişiklik Talepleri / Teknik Dokümanlar sekmeleri + KPI.

### Altyapı & doğrulama
- **V225 migration:** `kalite`, `bakim`, `plm` şemaları (11 tablo, unique kısıtlar, indeksler), `KALITE_READ/WRITE`, `BAKIM_READ/WRITE`, `PLM_READ/WRITE` yetkileri, grant’ler; `SeriNoServisi` KP/NCR/EKP/BKM/ECR sayaçları; test şeması güncellendi.
- Hedefli backend testleri (H2 entegrasyon 3 + güvenlik 5) + önceki faz regresyonu geçti; frontend **473 dosya / 4846 test**, lint/i18n/design temiz, bundle **155,7 KB JS / 21,7 KB CSS gzip**; Cypress `kalite-bakim-plm` 4/4, `a11y-smoke` 19/19, `navigation` 16/16; Lighthouse `/kalite`, `/bakim`, `/plm` **100/100/100/100**.
- Canlı E2E: kalite planı→kayıt (`UYGUN`/`UYGUNSUZ`, uygun oran %50)→NCR kapanışı; ekipman→bakım emri→kalem (1000)→`TAMAMLANDI` (sonraki bakım +30 gün)→arıza→bakım emri→`COZULDU`; revizyon `R1`→`R2` aktifleşince `R1 ARSIV`, ECR `UYGULANDI`, doküman v1→v2 `YAYINDA` + geçmiş; test verileri temizlendi; V225 PostgreSQL’de; Docker 2.19.0.

### Sıradaki
- Faz 6: İşe Alım (ATS) + Performans Değerlendirme + Çalışan Özlük Dosyası + Filo Yönetimi.

## [2.18.0] - 2026-12-28 (Faz 4: Teknik Servis İş Emirleri + Tedarik Merkezi)

### Teknik Servis (`servis` şeması, `/servis`)
- **İş emirleri:** `SRV-YYYY-NNNNNN`, başlık/açıklama, müşteri/iletişim/adres, cihaz + seri no + garanti bitişi, öncelik (DUSUK/NORMAL/YUKSEK/ACIL), atanan kullanıcı, randevu penceresi, SLA dakika/hedef; `SERVIS_READ/WRITE` yetkileri.
- **Yaşam döngüsü:** `YENI → PLANLANDI → YOLDA → SAHADA → TAMAMLANDI` ve `IPTAL`; geçersiz geçişler 400; tamamlamada ücret kalem toplamlarından hesaplanır; olay geçmişi (durum değişiklikleri kullanıcı/zamanla).
- **Kalemler:** `HIZMET`/`PARCA` (açıklama, adet, birim fiyat, KDV → satır toplamı); stok düşümü MVP’de yapılmaz (`stokDusuldu=false`).
- **Ekran:** `/servis` — KPI şeridi (Açık, Planlanan, Yolda, Sahada, Gecikmiş, Bugün), filtre/sayfalama, iş emri oluşturma/düzenleme, detay + kalem yönetimi + durum aksiyonları (Planla, Yola Çıktı, Sahada Başla, Tamamla, İptal).

### Tedarik Merkezi (`tedarik` şeması, `/tedarik`)
- **RFQ:** `RFQ-YYYY-NNNNNN`; kalemler + tedarikçi davetleri (cari), `sonTeklifTarihi`; `TASLAK → TEKLIF_TOPLANIYOR → DEGERLENDIRME → SIPARISE_DONUSTU` / `IPTAL`. Gönderimde tedarikçi başına tekil token’lı `/tedarik/teklif/{token}` bağlantısı.
- **Public tedarikçi teklifi (`/api/tedarik/public/teklif/{token}`, `/tedarik/teklif/:token`):** token ile RFQ/kalem bilgisi; süre ve durum kontrolü (`teklifVerilebilir`, `durumMesaji`); kalem bazlı birim fiyat/KDV/marka-model/teslim günü + header alanları; sunucu tarafı toplam hesabı; aynı tedarikçi için upsert; onaylı tekliflerde güncelleme.
- **Karşılaştırma & sipariş:** Detayda teklif karşılaştırma matrisi (kalem × tedarikçi, en iyi fiyat vurgusu, toplam/teslim/geçerlilik); “Kazanan Yap” (`teklif-sec`) ve kazanan teklifden gerçek `SatinalmaSiparis` + kalemleri oluşturma (`siparise-donustur`, `SAS-...`).
- **Çerçeve anlaşma:** `CSA-YYYY-NNNNNN`; tedarikçi, tarih aralığı, limit, kalem fiyatları + miktar limiti; kullanım ekleme (limit aşımı 400), güncellemede kullanılan miktarların korunması, durum `AKTIF/PASIF/IPTAL` (PUT ile iptal dahil).
- **3’lü eşleştirme:** Satınalma siparişi ↔ teslim alınan miktar ↔ ALIŞ faturaları; `BEKLIYOR/KISMI/ESLESTI/FARKLI`, fark ve tolerans hesabı, fatura listesi, özet/filtre/sayfalama.
- **Tedarikçi puanları:** 1–5 puan + not + opsiyonel RFQ; tedarikçi başına ortalama puan ve işlem sayıları; puan geçmişi.
- **Ekran:** `/tedarik` — RFQ / Çerçeve Anlaşmalar / 3’lü Eşleştirme / Tedarikçi Puanları sekmeleri.

### Altyapı & doğrulama
- **V224 migration:** `servis` + `tedarik` şemaları/tabloları, indeksler, `SERVIS_READ/WRITE`, grant’ler; `SeriNoServisi` SRV/RFQ/CSA sayaçları; public tedarik uçları `permitAll` + CSRF muafiyetli; test şeması güncellendi.
- Hedefli backend testleri (H2 entegrasyon 6 + güvenlik 5) geçti; frontend **469 dosya / 4829 test**, lint/i18n/design temiz, bundle **155,2 KB JS / 21,7 KB CSS gzip**; Cypress `servis-tedarik` 5/5, `a11y-smoke` 16/16, `navigation` 16/16; Lighthouse `/servis` ve `/tedarik` **100/100/100/100**.
- Canlı E2E: iş emri oluştur→kalem→YOLDA/SAHADA/TAMAMLANDI (ücret 600); RFQ→gönder→public teklif (1140)→kazanan→sipariş (`SAS-4-2026-000005`); çerçeve kullanım/limit/iptal; 3’lü eşleştirme `BEKLIYOR`; tedarikçi puanı 4/ortalama 4; test verileri temizlendi; V224 PostgreSQL’de; Docker 2.18.0.

### Sıradaki
- Faz 5: Kalite Yönetimi + Bakım Yönetimi + PLM.

## [2.17.0] - 2026-12-28 (Faz 3: Dijital İmza + Uçtan Uca Belge Akışı)

### Dijital İmza
- **Zarflar:** Belge Arşivi'ndeki bir belgeye bağlı imza zarfı; sıralı katılımcılar (ad, e-posta, telefon), son tarih, taslak/gönderildi/tamamlandı/iptal/reddedildi durumları; tenant izolasyonu.
- **Akış:** `IMZA_READ/WRITE` yetkileri; zarf oluştur/düzenle/sil (taslak), gönder (katılımcı token'ları + süre), iptal, özet/liste/detay (katılımcı durumları, hash, olay geçmişi, imza linki kopyalama).
- **Public imza:** `/api/imzalar/public/{token}` (permitAll + CSRF muafiyetli) ile belge görüntüleme/indirme, imza durumu; `POST /imzala` canvas PNG/JPEG doğrulaması (5 KB–1 MB, sihirli bayt), KVKK onayı, IP/zaman/SHA-256 hash ve dosya saklama; tüm imzacılar tamamlayınca zarf `TAMAMLANDI`; `POST /reddet` ile gerekçeli red; süre dolumu/ikinci imza kontrolleri. Dahili imza akışıdır; nitelikli e-imza sağlayıcısı yapılandırılınca adaptöre bağlanacak.
- **Ekranlar:** `/imzalar` (KPI, filtre, zarf oluşturma/düzenleme, gönder/iptal/sil, detay + katılımcı/olay geçmişi, belge seçimi, `?belgeId=` ön seçimi) ve public kabuksuz `/imza/:token` (belge önizleme/indirme, imza tuvali, KVKK onayı, imzala/reddet, başarı/durum ekranları).

### Belge Akışı (OCR + e-posta eki)
- **OCR:** Görsel belgelerde (PNG/JPG/WEBP) mevcut AI OCR servisi çağrılır; sonuç (`faturaNo`, `tarih`, `cari`, `genelToplam`, kalemler) `arsiv.belge_ocr`'a kaydedilir, parse hatası `HATA` olarak saklanır; AI yapılandırılmadıysa açık 400 mesajı (sahte sonuç yok).
- **OCR → taslak:** `POST /api/arsiv/belgeler/{id}/ocr/taslak` — `MASRAF` için MasrafService, `FATURA` için FaturaService ile `ALIS/TASLAK` fatura; belgeye `MASRAF`/`FATURA` bağlantısı; cari seçimi zorunlu.
- **E-posta eki:** `POST /api/arsiv/eposta-eki` (multipart) ile e-posta eki belge arşivine `kaynak=EPOSTA`, gönderen ve konu bilgisiyle alınır; belge detayında kaynak bilgisi gösterilir.
- **Belge Detay:** yeni **OCR** sekmesi (oku, özet + kalem tablosu, masraf/fatura taslağı oluşturma, sonuç bağlantısı), e-posta kaynağı rozeti, "İmzaya Gönder" aksiyonu; mevcut sürüm/onay/not/bağlantı/bütünlük akışları korunur.

### Altyapı & doğrulama
- **V223 migration:** `IMZA_READ/WRITE`, `sistem.belge` kaynak alanları, `arsiv.belge_ocr`, `imza` şeması (zarf/katilimci/olay), grant'ler; test şeması güncellendi.
- Hedefli backend testleri (OCR + imza H2 entegrasyon 10, güvenlik 8, mevcut belge arşivi regresyonu) geçti; frontend **465 dosya / 4810 test**, lint/i18n/design temiz, bundle **154,8 KB JS / 21,7 KB CSS gzip**; Cypress `imzalar` 3/3, `a11y-smoke` 13/13, `navigation` 16/16; Lighthouse `/imzalar` **100/100/100/100**.
- Canlı doğrulama: e-posta eki `EPOSTA` kaynağıyla arşivlendi, OCR ucu yanıt verdi, zarf oluştur→gönder→public belge→imzala ile `TAMAMLANDI` + hash üretildi; test verileri temizlendi; V223 PostgreSQL'de uygulandı; Docker 2.17.0.

### Sıradaki
- Faz 4: Teknik Servis İş Emirleri + Satınalma RFQ / tedarikçi karşılaştırma / çerçeve anlaşma / 3’lü eşleştirme.

## [2.16.0] - 2026-12-28 (Faz 2: Abonelik Yönetimi + Pazarlama Stüdyosu & Otomasyon)

### Abonelik Yönetimi
- **Planlar & sözleşmeler:** Plan CRUD (ad, tutar, para birimi, periyot HAFTALIK/AYLIK/CEYREKLIK/YILLIK, KDV, aktif); abonelik oluşturma/listeleme/detay/güncelleme (cari, plan, başlangıç/bitiş, otomatik yenileme, fiyat snapshot, notlar, `ABN-YYYY-NNNNNN`).
- **Yaşam döngüsü:** duraklat/devam/iptal; dönem ilerletme; mevcut `FaturaService` ile SATIŞ faturası üreten "Fatura Üret"; `abonelik_fatura` ve olay geçmişi; otomatik yenileme zamanlayıcısı (ShedLock; `sonrakiFaturaTarihi <= bugün`; bitiş + otomatik değilse `BITTI`).
- **Özet:** aktif/duraklatılan/iptal, plan sayısı, MRR, yıllık gelir, yaklaşan 30 gün, bu ay fatura sayısı/tutarı.
- **Ekran:** `/abonelikler` (KPI şeridi, Abonelikler/Planlar sekmeleri, detay + faturalar + olaylar, cari arama, plan/abonelik diyalogları).

### Pazarlama (E-posta/SMS Kampanya Stüdyosu & Otomasyon)
- **Şablon & segment:** EPOSTA/SMS şablonları; bakiye aralığı/il/etiket filtreli segmentler ve kanal bazlı alıcı çözümleme.
- **İzinler (KVKK/İYS):** ticari ileti onayı + İYS onayı + abonelikten çıkma takibi; yalnız onaylı ve iletişim bilgisi olan alıcılara gönderim.
- **Kampanyalar:** taslak/planlı gönderim, alıcı snapshot, değişkenler (`{{ad}}`, `{{eposta}}`, `{{telefon}}`; otomasyonda ek `{{faturaNo}}`, `{{tutar}}`), e-posta HTML + açılma pikseli + tıklama yönlendirmesi + abonelikten çıkma bağlantısı, SMS gönderimi. Sağlayıcı yapılandırılmadıysa `HATA` + net mesaj; sahte başarı üretilmez.
- **Public takip:** `/api/pazarlama/takip/acilma/{token}` (GIF), `/tiklama/{token}` (302), `/abonelikten-cik/{token}` (onay sayfası, izni kaldırır).
- **Otomasyonlar:** `YENI_CARI` ve `VADESI_GECEN_FATURA` tetikleyicileri, gecikme saati, şablon/kanal, `akis+kayıt` tekrar koruması, geçmiş; planlı kampanya ve aktif otomasyonlar için ShedLock'lu zamanlayıcı.
- **Ekran & navigasyon:** `/pazarlama` (Kampanyalar/Şablonlar/Segmentler/Otomasyonlar/İzinler) ve yeni PAZARLAMA grubu; `PAZARLAMA_READ/WRITE`.

### Altyapı
- **V222 migration:** `abonelik` ve `pazarlama` şemaları, yeni yetkiler, `raspelerp_app` grant'leri; test şeması güncellendi.
- **Entegrasyon hazırlığı:** `EmailService.epostaHtmlGonder` (boolean sonuç), `SeriNoServisi.abonelikNoUret`; sağlayıcılar hazır olmadığından tüm gönderim yolları açık hata döner. Public takip uçları `permitAll` + CSRF muafiyetli.

### Doğrulama
- Backend: `mvn -B test` **2974 test**, 0 hata.
- Frontend: lint, `i18n:strict`, `design:check`, build, bundle **154,5 KB JS / 21,7 KB CSS gzip**, test **461 dosya / 4788 test**.
- Cypress: `pazarlama.cy.js` 4/4, `navigation.cy.js` 16/16, `a11y-smoke.cy.js` 11/11.
- Lighthouse (canlı, desktop): `/abonelikler` ve `/pazarlama` **100/100/100/100**.
- Canlı uçtan uca: plan → abonelik → gerçek fatura üretimi (dönem ilerledi) → duraklat/devam/iptal → MRR özeti; şablon/segment/izin; e-posta ve SMS kampanyalarında sağlayıcı yokken `HATA`; otomasyon sağlayıcı yokken kayıt yazmadan durdu; test verileri temizlendi; V222 PostgreSQL'de uygulandı; Docker 2.16.0.

### Sıradaki
- Faz 3: Dijital İmza + Uçtan Uca Belge Akışı (OCR → fatura/masraf taslağı, e-posta eki arşivleme, versiyonlama).

## [2.15.0] - 2026-12-27 (Faz 0: Platform temeli + Faz 1: Yardım Masası, Bilgi Bankası, Canlı Destek)

### Faz 0 — Platform temeli
- **Yetkiler:** `DESTEK_READ/WRITE`, `BILGI_READ/WRITE`, `CANLI_DESTEK_READ/WRITE` (V221; ADMIN bypass, diğer roller Yetki Yönetimi'nden atanır).
- **Public erişim güvenliği:** `/api/destek/public/**` (portal token'ı) ve `/api/canli-destek/public/**` (widget anahtarı) için `permitAll` + CSRF muafiyeti; diğer tüm uçlar oturum/rol kontrolünde kalır.
- **Entegrasyon hazırlığı:** `/api/entegrasyon/durum` artık `epostaTanimli`, `eImzaTanimli`, `eBelgeTanimli`, `voipTanimli` döner (yapılandırılmadıysa `false`); `app.eimza.url`, `app.ebelge.url`, `app.voip.url`, `app.destek.sla-cron` property'leri yorumlu olarak eklendi. Sağlayıcı yokken sahte başarı üretilmez.
- **Altyapı:** destek talep numarası atomik seri sayacından `DST-YYYY-NNNNNN`; SLA zamanlayıcısı ShedLock ile; test şeması `destek`/`bilgi` şemalarıyla genişletildi.

### Faz 1 — Destek paketi
- **Yardım Masası (`/destek`):** talep oluşturma/listeleme/filtreleme/sayfalama, KPI özeti, öncelik/durum/atama/etiket, SLA politikaları (varsayılan DUSUK/NORMAL/YUKSEK/ACIL) ve gecikme rozetleri, mesaj kronolojisi + iç not, hazır yanıtlar, müşteri portal linki (`/destek/talep/:token`; yalnızca müşteri–ajan mesajları, iç notlar gizli), SLA gecikme bildirimi, atama/yanıt bildirimleri.
- **Bilgi Bankası (`/bilgi-bankasi`):** Markdown makaleler, TASLAK/YAYINDA/ARSIV, görünürlük, kategori/etiket/arama, sürüm geçmişi (her güncellemede revizyon), arşivleme, görüntülenme sayacı; bağımlılıksız güvenli markdown render (HTML escape + yalnız http/https link).
- **Canlı Destek:** widget ayarı (aktif/pasif, karşılama mesajı, anahtar yenileme), public oturum (KVKK onayı zorunlu) + ziyaretçi/ajan mesajlaşması (polling), ajan kutusu (oturum listesi, yanıt, kapatma), `/canli-destek` public sayfası ve `canli-destek-widget.js` popup widget'ı.
- **Navigasyon & erişilebilirlik:** yeni "Destek" grubu; `/destek` ve `/bilgi-bankasi` menüleri; public rotalar kabuksuz (`basitDuzen`); tr/en i18n paketleri; filtre Select'lerinde `aria-label` ile Lighthouse erişilebilirlik 100.

### Doğrulama
- Backend: `mvn -B test` **2957 test**, 0 hata.
- Frontend: lint, `i18n:strict`, `design:check`, build, bundle **154,2 KB JS / 21,7 KB CSS gzip**, test **458 dosya / 4776 test**.
- Cypress: `destek.cy.js` + `navigation.cy.js` + `a11y-smoke.cy.js` **28/28**.
- Lighthouse (canlı, desktop): `/destek` ve `/bilgi-bankasi` **100/100/100/100** (A11y dahil).
- Canlı uçtan uca: talep → ajan yanıtı → public portal → SLA; wiki oluştur/güncelle/revizyon/ara/arşivle; canlı destek oturum → mesaj → ajan yanıtı → kapatma; V221 gerçek PostgreSQL'de uygulandı; Docker 2.15.0.

### Sıradaki
- Faz 2: Abonelik Yönetimi + E-posta/SMS Kampanya Stüdyosu & Pazarlama Otomasyonu.

## [2.14.3] - 2026-12-27 (Bildirim paneli zile bağlı popover)

### Düzeltme & görsel revizyon
- **Konum:** Panel viewport'a sabit `left: 245px; bottom: 70px` yerine doğrudan zilin **10px üstünde**, sidebar iç boşluğuyla hizalı (12px) yukarı açılan bir popover oldu. `konumHesapla()` zil ve sidebar `getBoundingClientRect()` değerlerinden `--panel-left`, `--panel-bottom`, `--panel-max-h`, `--panel-ok-x` üretir; panel açılmadan önce hesaplanır, `resize` sırasında güncellenir. Eski masaüstü `left: 245px` kuralı kaldırıldı.
- **Görünüm:** 360px genişlik, `--radius-panel` köşe, saç teli kenarlık, `--elev-3` gölge ve zil merkezine bakan `.panel-ok` çentiği; başlıkta okunmamış sayacı için sakin rozet; boş durumda 44×44 yumuşak zeminli ikon; `translateY(6px) scale(.98)` + opacity 200ms ease-out giriş animasyonu (`prefers-reduced-motion` kapalı).
- **Kaydırma:** Başlık ve “Tüm bildirim ayarları” alt satırı sabit; yalnız orta içerik `.panel-kaydir` içinde kayar (`overscroll-behavior: contain`). 2.14.2’deki buton ölçü/nowrap düzeltmeleri ve erişilebilirlik davranışları korunur.

### Doğrulama
- Frontend: lint, `i18n:strict`, `design:check`, `test` **453 dosya / 4756 test**, build, `bundle:check` (**153,6 KB JS / 21,7 KB CSS gzip**) temiz.
- Cypress: `dashboard.cy.js` 22/22 (konum, çentik, kaydırma, mobil çekmece, 1920 boş liste, resize), `a11y-smoke` 9/9, `navigation` 16/16.
- DOM ölçümü: 1440/1920/1280/390 ve açık/koyu temada `panel.bottom = bell.top − 10 (±2)`, `panel.left = 12px`, genişlik ≤360, panel viewport dışına taşmıyor; ok merkezi zil merkeziyle ±3px.
- Canlı: Docker backend/frontend 2.14.3 healthy; `/api/durum` 2.14.3.

## [2.14.2] - 2026-12-27 (Bildirim paneli buton düzeltmesi)

### Düzeltme
- **Kök neden:** `app.css`'teki `.sidebar-alt .bildirim-zili-kapsayici .p-button` kuralı yalnızca zil tetikleyicisini değil, panel içindeki tüm PrimeVue butonlarını da hedefliyordu; panelin altındaki "Tüm bildirim ayarları" butonu 28×28px'e sıkışıp etiketi 3 satıra kırılıyor ve `overflow:hidden` ile "Tüm / bilde…" şeklinde kesiliyordu. Aynı kapsam `pointer: coarse` 44px kurallarında da vardı.
- **Tetikleyici kapsamı:** `app.css`'te normal/hover, koyu tema ve dokunmatik kurallar `> .p-button` ile yalnızca doğrudan zil butonuna daraltıldı; `BildirimZili.vue` scoped tetikleyici renk/ikon kuralları da `> :deep(.p-button)` yapıldı. Zil tetikleyicisi 28px (dokunmatikte 44px) kalır.
- **Panel butonları:** Başlık ikon butonları 30×30px (dokunmatikte 44×44px); alt metin butonu `width: auto`, `min-height: 32px`, `padding: 6px 10px` ve etiketi `white-space: nowrap` ile tek satırda tam görünür. Kurallar `app.css`'in `@layer app` içindeki `!important` genel buton dolgusunu özgüllükle ezmek için aynı katmanda tanımlandı. Panelin `position: fixed`, `max-height`, sticky başlık/alt satır ve kapatma/odak/klavye davranışı değişmedi.
- **Regresyon testleri:** `BildirimZili.spec.js`'e CSS kapsam kaynak testleri (eski torun seçici kalmadığı dahil) ve boş listede alt butonun etiketiyle göründüğünü doğrulayan bileşen testi eklendi.

### Doğrulama
- Frontend: lint, `i18n:strict`, `design:check`, `test` **453 dosya / 4755 test**, build, `bundle:check` (**153,6 KB JS / 21,7 KB CSS gzip**) temiz.
- Cypress: `a11y-smoke.cy.js` 9/9, `navigation.cy.js` 16/16.
- DOM ölçümü (boş/dolu liste, açık/koyu, 1440/390): alt buton **163×32px** (mobil 174×32), etiket tek satır ve buton içinde; panel `scrollWidth == clientWidth`, yatay taşma yok.
- Canlı: Docker backend/frontend 2.14.2 healthy; `/api/durum` 2.14.2.

## [2.14.1] - 2026-12-27 (Kokpit 2.0 boşluk sıkılaştırma)

### Anasayfa (kokpit) yoğunluk düzeltmesi
- **Bölüm ritmi:** Üst seviye bölüm boşluğu 28→20px (`--dashboard-bosluk` 24→16px), sayfa alt dolgusu 24→16px; kokpit PanelKart kompakt dolgusu masaüstünde 20/24→16px (ferah mod ve mobil dokunulmadı).
- **Hero:** KPI iskelet/yüklü kart min yüksekliği 112→82px (büyük kart 118→101px), bant içi boşluk 16→12px; aksiyon merkezi satırları 40→38px, birincil CTA 52→48px. Sonuç: 1440'da iki kolon 315/312px (önce 366/324, 42px fark → 3px).
- **Bugün:** Sağ kart (Bekleyen İşler) sol kartla aynı yüksekliğe gerilir (`align-items: stretch`); "Onay merkezi" butonu kartın dibinde sabit. Kart içi gap'ler bir kademe sıkı.
- **Analiz:** Grafik kart gövde min-height 184→160px, grafik yüksekliği 196→176px, ızgara gap 16→12px; donut/trend kartlarında gereksiz dikey boşluk ~20px'e indi.
- **Finans bandı:** Nakit Projeksiyonu grafiği 240→210px, kart dolgusu 16/24→12/16px; döviz satır dolgusu 9→7px.
- Sonuç: 1440×900'de `docH` 2850→**2703px**, 0 taşma/kırpma; 390/1920 ve açık/koyu tema aynı.

### Doğrulama
- Frontend: lint, `i18n:strict`, `design:check`, `test` **453 dosya / 4751 test**, build, `bundle:check` (**153,5 KB JS / 21,7 KB CSS gzip**) temiz.
- Cypress: `dashboard.cy.js` 21/21; "Tüm grafikler" 4↔8, "Geçen Ay" dönem değişimi ve detay sekmeleri canlıda doğrulandı.
- Canlı: Docker backend/frontend 2.14.1 healthy; `/api/durum` 2.14.1.

## [2.14.0] - 2026-12-27 (Kokpit 2.0 görsel revizyonu + Tailwind 4 & shadcn-vue 2.9)

### Anasayfa (Sakin Finans Kokpiti 2.0 — Editöryel Bento)
- **Sanat yönü:** Sıcak kırık beyaz kanvas, derin grafit koyu tema, düşük kontrastlı saç teli çizgiler, tek radius ölçeği ve gölgesiz kart yüzeyleri; petrol aksan yalnız CTA/aktif seçim/grafik odağında. Sidebar seçili öğesi sade aksan zemini + 10px radius ile yeni yüzey diline uyarlandı.
- **Kompozisyon:** 8/12 "Finansal Nabız" yüzeyi (44–52px Dönem Cirosu, sağda mikro trend, altında saç teli ayırıcılı Kâr Marjı / Alacak / Verecek hücreleri) + 4/12 aksiyon merkezi (onaylar önde, tek solid CTA Tahsilat); 8/12 Nakit Projeksiyonu + 4/12 sakin döviz kur listesi (tek TCMB satırı); Bugün bölümü `align-items: start` ile Son İşlemler + Bekleyen İşler; Analiz 12 kolon bento (4+8 / 8+4; 8'e açılınca 4+8 / 4+8 / 6+6); alt çizgili detay sekmeleri.
- **Tipografi & cilalar:** 28px sayfa başlığı, 15–16px kart başlığı, 13–14px gövde, tabular sayılar, büyük harf yalnız overline; 28–32px dış boşluk ve 20–24px kart içi; sabit (düz) sparkline serileri çizilmez; Kategori Kârlılığı başlığı tek satır ve toplam ciro özeti başlık altında tam metin; "Tüm grafikler", "Tümünü gör", "Onay merkezi" gölgesiz metin düğmeleri.
- **Grafik sistemi:** Kesikli yatay grid, 2px çizgi, çok hafif alan dolgusu, yuvarlatılmış barlar, token tabanlı grafik paleti, taşmayan tooltip ve clamp son etiket; Nakit Projeksiyonu eksen/sağ kenar taşmaları giderildi, negatif uyarı kısa karar satırına dönüştü; DonutHalka, GaugeHalka, YatayBarGrafik ve MikroGrafik ortak görsel dile alındı.
- **Hareket & erişilebilirlik:** 220ms ease-out kademeli bölüm girişi (`prefers-reduced-motion` kapalı), odak halkaları, klavye sekmeleri, 32/44px hedefler, h1→h2→h3 ve tüm `data-test` sözleşmeleri korundu.

### Altyapı (Tailwind 4 + shadcn-vue 2.9)
- **Tailwind 4.3.5:** `@tailwindcss/vite` + `tw-animate-css`; `tailwindcss-animate`, `postcss.config.cjs`, `tailwind.config.cjs`, PostCSS/Autoprefixer devDependencies kaldırıldı. CSS-first `@theme inline`, `--sh-*` tokenları, `@custom-variant dark` (`[data-theme='dark']`); `src/assets/main.css` katman sırası (theme/base/app/components/utilities) ve `app.css` app katmanı; `preflight` yok.
- **shadcn-vue 2.9.0:** v4 uyumlu `tabs`, `alert`, `empty` bileşenleri eklendi (importlar `@/lib/utils`); mevcut Button/Card/Badge/ToggleGroup/Skeleton/Progress/Tooltip/Separator korundu. CLI'ın eklediği gereksiz `cn` paketi kaldırıldı.
- **Sürümler:** Vue 3.5.45 → 3.5.48; `reka-ui`, `@lucide/vue`, `tailwind-merge`, CVA, clsx zaten güncel; Vite 6.4.6'da kalındı.
- **Testler:** `redteam-faz10` Tailwind v4 token kontrolüne uyarlandı; `FinansOzetBandi` için sabit sparkline testi eklendi; `dashboard.cy.js` yeni KPI kırılımı ve mobil aksiyon merkezi beklentilerine göre güncellendi.

### Doğrulama
- Frontend: lint, `i18n:strict`, `design:check`, `test` **453 dosya / 4751 test**, build, `bundle:check` (**153,5 KB JS / 21,7 KB CSS gzip**, bütçe 220/30) temiz.
- Cypress: `dashboard.cy.js` 21/21, `a11y-smoke.cy.js` 9/9, `navigation.cy.js` 16/16.
- Lighthouse (desktop, canlı): Accessibility/Best Practices/SEO/Agentic **100/100/100/100** (CLS 0.009); 1440/1920/390 + açık/koyu 0 taşma/0 kırpma; dönem "Geçen Ay", "Tüm grafikler" 4↔8 ve detay sekmeleri doğrulandı.
- Canlı: Docker backend/frontend 2.14.0 healthy; `/api/durum` 2.14.0.

## [2.13.0] - 2026-12-27 (Anasayfa/kokpit masaüstü revizyonu + shadcn-vue & Tailwind/Vue uyumu)

### Anasayfa (kokpit)
- **Hiyerarşi ve bölge sırası:** Karar bandı (KPI + kritik şerit + hızlı işlemler) → Finans bandı (Nakit projeksiyonu + Döviz) → **Bugün** (Son İşlemler + Bekleyen İşler) → **Analiz** (grafikler) → Detaylı analiz sekmeleri. Yönetici İçgörüleri varsayılan görünümden kaldırıldı. 1440×900'de `docH` 3470 → ~2800px; varsayılan görünür PanelKart 13 → 9.
- **Analiz grafikleri:** Varsayılan 4 yüksek sinyalli kart (Aylık Gelir/Gider, Satış Kategorileri, Son 30 Gün Trend, Kategori Kârlılığı); kalan kartlar "Tüm grafikler (N)" düğmesiyle açılıyor (`aria-expanded`).
- **Tekrar temizliği:** Bekleyen İşler'den kritik şeritle aynı olan Vadesi Geçen / Kritik Stok satırları çıkarıldı; Kasa/Banka, Ödeme Yöntemi, Stok Değeri varsayılan görünümden "Tüm grafikler" arkasına alındı.
- **Dönem koherens:** Backend `GET /api/dashboard/grafikler?donem=BU_AY|GECEN_AY|BU_CEYREK|BU_YIL`; kategori kârlılığı, ödeme yöntemi, en çok satanlar ve kategori satışları seçili döneme göre hesaplanıyor. Frontend dönem değişiminde kokpit + grafikleri paralel yeniliyor, eski yanıtları sıra numarasıyla yok sayıyor; kartlarda dönem ("Geçen Ay") ve sabit rolling etiketler ("Son 12 Ay", "Son 30 Gün") gösteriliyor.
- **Tipografi & erişilebilirlik:** Kokpit kapsamında gövde/satır metni 13–14px, ikincil KPI değerleri 20px; masaüstü hedefleri ≥32px (dokunmatik 44px); Kategori Kârlılığı satırları gerçek `router-link`; PanelKart `headingLevel` ile h1 → h2 → h3 hiyerarşisi; kırpılan 4 öğe (döviz adları, Ödeme Yöntemi başlığı) düzeltildi (Döviz 2×2, tek TCMB kaynağı, başlık sarma); tek solid aksan CTA "Tahsilat" (nakit uyarı CTA'sı outlined).
- **P2 cila:** KPI iskeleti/kart ortak yüksekliği (~158px) ve odaklı ızgara; yenileme hatasında toast + "Güncellenemedi" bayat işareti; grafik renk sözlüğü (Gelir/Ciro accent, Gider/Maliyet danger, Kâr success, Banka nötr) ve bar gradyanlarının kaldırılması; "Dönem Cirosu (Fatura)" / "Gelir (tahsilat)" / "Gider (ödeme)" ayrımı; detay sekmeleri `v-if` + `<KeepAlive>` ile lazy mount; Ozellestirme/TahsilatDialog/OnayDialog/NakitTakvimi/Onboarding `defineAsyncComponent`; `useKokpitParaBirimi`, `useKokpitSekmeleri`, `useKokpitDisariAktarim` composable'ları; filtre çubuğunda "Düzenle" ve netleştirilmiş çekmece başlığı; boş dönem mikro-metni ve `aria-busy` durumu.

### shadcn-vue & Tailwind/Vue uyumu
- **Kurulum:** Vue `^3.5.45` + Tailwind 3.4.17 uyumlu shadcn-vue (`new-york`, CSS değişkenleri, JS): `components.json`, `jsconfig.json`, `@` alias (`vite.config.js`), `src/lib/utils.js` (`cn`), `tailwindcss-animate`, `reka-ui`, `class-variance-authority`, `clsx`, `tailwind-merge`, `@lucide/vue`.
- **Tema bağlantısı:** `src/assets/tailwind.css` içinde `--sh-*` RGB kanal tokenları koyu/açık tema için app.css petrol/koyu-açık tokenlarının karşılığı; `tailwind.config.cjs` semantik renkler `rgb(var(--sh-*) / <alpha-value>)` ve radius eşlemesi; `preflight: false` korundu.
- **Bileşenler:** `src/components/ui/` altında Button, Card, Badge, ToggleGroup/Toggle, Skeleton, Progress, Tooltip, Separator. `PanelKart` shadcn Card kompozisyonuna geçti; kokpitte Button (hızlı işlemler, filtre, retry, toggle), Badge (TCMB, marj, kritik), Skeleton, Progress (bütçe), Tooltip ve ToggleGroup (dönem) kullanıldı. `unplugin-vue-components` otomatik taramasına `src/components/ui/**` hariç tutularak proje genelindeki PrimeVue `Button` gölgelemesi önlendi.

### Doğrulama
- Backend: `mvn -B test` **2933 test**, 0 hata, 1 atlama.
- Frontend: lint, `i18n:strict`, `design:check`, `test` **453 dosya / 4750 test**, build, `bundle:check` (**153,1 KB JS / 19,5 KB CSS gzip**, bütçe 220/30) temiz.
- Cypress: `dashboard.cy.js` 21/21, `a11y-smoke.cy.js` 9/9, `navigation.cy.js` 16/16.
- Lighthouse (desktop, 1440×900): Accessibility/Best Practices/SEO/Agentic **100/100/100/100**, 0 hata, CLS 0.003; açık/koyu temada 0 kontrast ihlali; 1440/1920/390'da 0 yatay taşma, 0 kırpma.
- Canlı: Docker backend/frontend 2.13.0 healthy; `/api/durum` 2.13.0; dönem değişimi KPI + döneme bağlı grafikleri birlikte günceller.

## [2.12.3] - 2026-12-27 (Güvenlik sertleştirmesi: sır rotasyonu, CSRF, HTTPS/başlık sıkılaştırma)

### Güvenlik
- **Kritik sır sızıntısı kapatıldı:** Canlı `JWT_SECRET` değeri `.gitleaks.toml` içinde açıkta kaldığı için 64 baytlık rastgele anahtarla yenilendi (tüm oturumlar geçersiz oldu). `.gitleaks.toml`'dan sabit secret literal'leri ve `.gitleaks.toml` yol muafiyeti kaldırıldı; yanıltıcı yorum düzeltildi. Diğer canlı sırların git geçmişinde eşleşmediği doğrulandı.
- **Oturum doğrulaması fail-closed:** `AktifOturumService.aktifOturumMu` artık Redis'te kayıtlı aktif `jti` olmadan token kabul etmiyor (null/boş jti reddi).
- **CSRF koruması:** Çerez tabanlı oturumda `CookieCsrfTokenRepository` (`XSRF-TOKEN` çerezi, HttpOnly değil) + `X-XSRF-TOKEN` başlığı; `Authorization: Bearer` (PAT) istemcileri muaf; `CsrfCookieFilter`; Axios `withXSRFToken: true`.
- **Token sızıntısı azaltıldı:** `LoginResponse.token` `@JsonIgnore` ile yanıt gövdesinden çıkarıldı; JWT yalnız HttpOnly cookie ile taşınır (giriş, 2FA, şirket seçimi/değiştirme, oturum uzatma).
- **Girdi doğrulama:** `/api/kullanicilar/giris-sirket` ve `/sirket-degistir` `Map` yerine `@Valid` bean validation'lı DTO (`GirisSirketRequest`, `SirketDegistirRequest`). Şifre sıfırlama e-postasındaki kullanıcı alanları HTML escape edildi.
- **HTTPS / CORS / başlıklar:** Traefik'te yerel HTTP/HTTPS router'ları yalnız `APP_DOMAIN=localhost` iken tanımlı; üretimde tüm HTTP trafiği `Host` başlığından bağımsız HTTPS'e yönlenir. Traefik CORS middleware kaldırıldı (tek kaynak Spring CORS). `X-XSS-Protection` çelişkisi giderildi; CSP `img-src` `'self' data: blob:` ile sınırlandı.
- **Prod sertleştirme:** Springdoc/Swagger prod'da kapalı; hata yanıtlarında stacktrace/mesaj yok; `spring-boot-devtools` `provided` kapsamına alındı; arşiv upload sınırı 50 MB için multipart 50/55 MB ve nginx `client_max_body_size 56m` hizalandı.
- **Testler:** `CsrfSecurityTest` (4 test), aktif oturum fail-closed testi, login yanıtında token olmadığı + cookie davranışı testi.

### Doğrulama
- Backend: `mvn -B test` **2931 test**, 0 hata (1 atlama).
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` **453 dosya / 4729 test**, `build`, `bundle:check` temiz.
- Canlı: `/api/durum` 2.12.3; CSRF başlığı olmayan mutasyon 401/403 ile reddedildi, token'lı giriş/çıkış 200/204; eski anahtarla üretilen sahte token 401; token yanıt gövdesinde yok; oturum çerezi `HttpOnly` + `SameSite=Strict`; CORS izinli origin 200 / izinsiz 403; güvenlik başlıkları (CSP `img-src` daraltma, `X-XSS-Protection: 0`) doğrulandı.

### Bilinen Kalanlar / Öneriler
- Demo DB'deki `admin/admin123` hesabı üretime taşınmamalı; mevcut ortamlarda parola değiştirilmeli.
- CSP `script-src 'unsafe-eval'` (vue-i18n runtime derleyicisi) mesaj ön-derleme ile kaldırılmalı.
- Kalan `@RequestBody Map` uçlarının DTO'ya taşınması, 2FA secret at-rest şifreleme, Grafana parola güçlendirme, dev bağımlılığı `npm audit` bulguları (2 high / 11 moderate), Spring Boot 4 ve MinIO SDK yükseltmeleri.

## [2.12.2] - 2026-12-27 (Ayarlar ekranı masaüstü revizyonu)

### Frontend
- **Yapı ve ölçü:** `/hesap-ayarlari` sol nav artık gerçekten yapışkan (kendi iç kaydırması, ~798px) ve Yönetim bağlantıları masaüstünde tek satır (açıklama tooltip'te ve mobil listede). 1440×900'de sayfa yüksekliği 1565px → 900px; kısa bölümlerde ~800px boş kaydırma biter. `.hesap-ayarlari` en fazla 1320px; 1199px altında sol ray yerine bölüm seçici + mobil Yönetim listesi.
- **Kart düzeni:** Sekme içeriği varsayılan tek sütun tam genişlik; yalnız Güvenlik, Entegrasyonlar ve Yazdırma `--ikili` `auto-fit` ızgarada iki sütun; kart gerdirme yok. Profil kartı tam genişlik (form alanları 192px → 427/480px, avatar URL kesilmiyor), "Şifre Değiştir" ince şerit, Marka kartı önizleme + bilgi iki sütun, Bildirimler listesi ≥1200px'te iki sütun.
- **Kaydetme deneyimi:** Bölüm başına kayıt türü tek kaynaktan (`config/ayarlar.js`: toplu/anında/otomatik/kart içi) ve bölüme özel üst not. Toplu bölümlerde temizken Kaydet pasif (outlined/secondary), değişince birincil; kayıttan sonra kalıcı "Kaydedildi" durumu. Kaydedilmemiş değişikliklerde nav noktası + üst çubuk işareti; sayfadan çıkışta onay (`onBeforeRouteLeave` + `beforeunload`), bölüm içi `?bolum=` geçişi veriyi korur ve uyarı çıkarmaz.
- **Görsel hiyerarşi:** Bölüm başına tek birincil CTA (Güvenlik'te 2FA Kur; Passkey, Yeni IP, Şifre Değiştir ve Genel Bakış aksiyonları ikincil). Başlık ölçeği h1 20 / h2 17 / h3 14; tekrar eden açıklamalar temizlendi. Genel Bakış'ta Profil kimlik şeridi + 2×2 kart (1920'de 520px) ve AI bağlantı durumu ("Bağlı"/"Yapılandırılmadı").
- **Kontroller ve cila:** AI API key göz butonu aynı satırda; fiş segmentleri ayrık ve okunur (yalnız bileşen kapsamında). Sticky bölüm çubuğu oturum sayacıyla çakışmaz (112/184px rezerv). Masaüstünde buton hedefi 36px, `pointer: coarse`'da 44px; form etiket/giriş 14px, yardımcı metin 13px. `FisYazdirmaAyarlari`, `PasskeyYonetimi`, `IpWhitelistAyarlari` tembel yüklendi (HesapAyarlari chunk ~70,8 → ~55,9 kB; iskelet + sessiz hata durumu). Bölüm değişiminde `document.title` (`Profil · RasPel ERP`). Entegrasyonlar'daki ikinci Sistem Merkezi köprüsü kaldırıldı (Yönetim'deki tek bağlantı korunur).

### Doğrulama
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` (**453 dosya / 4729 test**), `build`, `bundle:check` (**151,9 KB JS / 17,8 KB CSS gzip**) temiz.
- Canlı (üretim build): 1440×900 tüm bölümler `docH=900`, taşma 0; 1920 Genel Bakış 520×2; 1024'te bölüm seçici görünür, içerik 768px; 390 touch'ta butonlar 44px; açık/koyu tema; 1440×600'de nav sticky; sayaçla 40px boşluk.
- Lighthouse navigation (desktop, `/hesap-ayarlari`): **100/100/100/100**, 0 hata, CLS 0.003.
- E2E: Tam Cypress paketi — **35 spec / 266 test**, 0 hata.
- **Sürüm kaynağı:** `/api/durum` ve `app.version` artık `pom.xml` sürümünden geliyor (Maven resource filtering `@project.version@`); `docker-compose.yml`'deki sabit `APP_SURUM` (2.7.0'da kalmış) ve `application.properties` varsayılanları (2.5.0) kaldırıldı. Backend kod değişikliği yok; doğrulama `mvn -B test` 2927 test.

## [2.12.1] - 2026-12-27 (Son kullanıcı deneyimi: onboarding, erişilebilirlik, mobil kırpılma, kontrast ve biçim cilası)

### Frontend
- **Anasayfa / onboarding:** Onboarding kartı artık yalnız sistem gerçekten boşsa ve kullanıcının erişebildiği adım varsa gösteriliyor (veri dolu sistemde yeni cihazda açılmıyor); "İlk Cari Hesabınızı Ekleyin" metni; hızlı işlemler, onboarding adımları ve QuickSearch komutları rota izinlerine göre filtreleniyor (`rotaErisim.js`). Hızlı işlemlerde finans/masraf/onay aksiyonları rol + yetkiye göre gizlenir (backend ADMIN/MUHASEBE kısıtıyla aynı); tek aksiyon kalırsa (ör. yalnız fatura yazabilen kullanıcı) o aksiyon birincil ve tam genişlik olur, yetkisiz kullanıcıya boş CTA yerine açıklayıcı not gösterilir; 404'te tekrarlayan breadcrumb gizlenir.
- **Çevrimdışı kurtarma:** `App.vue` / `AppKabuk.vue` "Tekrar Bağlan" butonundaki geçersiz `window.location.reload()` şablon çağrısı script handler'a taşındı.
- **QuickSearch:** Boş sorgu/kapanışta `loading/error/sequence` sıfırlama; tek Ctrl+K sahipliği (Cari Hesaplar ve `useKisayollar` çakışması kaldırıldı); tüm arama uçları sessiz meta + izin bazlı kaynak/komut filtreleme; son aramalar gerçek buton + aria-label; hover kontrastı.
- **Sidebar / mobil çekmece:** Rozet yoklamaları sessiz meta ile (toast yağmuru yok) ve arka plan sekmesinde atlanıyor; hamburger `aria-label/expanded/controls`, ilk odak, focus trap, Escape ile kapanıp odağın hamburger'a dönmesi; dokunmatikte 44px menü/favori hedefleri; mod/grup/arama kontrolleri gerçek buton.
- **Fatura:** Yeni/düzenle fatura açılışında barkod otomatik odağının sayfayı ortaya kaydırması giderildi (`oto-odak=false`); mobil sabit barda birincil "Kaydet ve Kes/Güncelle" aksiyonu, oturum sayacı çakışması giderildi; fatura detayında mobil tablo `overflow-x:auto` sarmalayıcı ve düzgün başlık sarma; Faturalar mobil kart listesinde yükleme/boş/hata + retry.
- **Hata ≠ boş:** Teklifler, İadeler, StokSayım, Stoklar (kart görünümü) ve Banka Mutabakat'ta hata durumunda `ListeDurumu` + "Tekrar Dene"; ham `err.message` kaldırıldı.
- **Erişilebilirlik:** Bildirim zili (okunmamış sayılı aria, panel odak/Escape, `temizle` hata dayanıklılığı), Kasa/StokSayım kartları ve teslimat etiketleri klavye erişilebilir; Breadcrumb yalnız derin rotalarda + i18n `aria-label`/`aria-current`/`aria-hidden`; eksik durum enumları `durumLabel` ile TR/EN; Siparişler/Satınalma/Kasa/Stoklar form `for/id` etiketleri ve filtre `aria-label`'ları.
- **Kontrast / biçim / performans:** 106 dosyada metin/ikon `color: var(--accent)` → `var(--accent-text)`; Satış/Kasa/Taksit Takvimi KPI'ları semantik `ton`; `formatYuzde`/`formatSayi` ile TR/EN sayı-yüzde-para biçimi (KpiKart, Finans Özeti, Kokpit Akışı, Banka Mutabakat, QuickSearch, Faturalar), `Kritik/Critical` i18n; `FaturaTasarimModal` ve Sistem Merkezi sekmeleri `defineAsyncComponent` ile tembel yüklendi (Sistem Merkezi route chunk 167 kB → ~7 kB; tasarım modalı yalnız açılınca).

### Doğrulama
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` (**453 dosya / 4703 test**), `build`, `bundle:check` (**151,8 KB JS / 17,8 KB CSS gzip**) temiz.
- Canlı: onboarding veri dolu sistemde gizli; `/faturalar/yeni` masaüstü/mobil `scrollY=0`; mobil fatura detay tablosu kendi içinde kaydırılıyor; Ctrl+K tek toggle; mobil çekmece Escape/odak; açık ve koyu temada `/`, `/faturalar`, `/istisnalar`, `/sistem` Lighthouse **100/100/100/100**; 390px taşma 0.
- E2E: Tam Cypress paketi (headless Chrome, üretim preview) — **35 spec / 266 test**, 0 hata.

## [2.12.0] - 2026-12-25 (İstisna Yönetim Merkezi: vaka yönetimi, SLA/eskalasyon, kurallar ve olay tabanlı erken uyarılar)

### Backend
- **Veri modeli (V219 + V220):** Yeni `istisna` şeması — `kural`, `kural_adimi`, `eskalasyon_politikasi`, `eskalasyon_seviyesi`, `kayit` (vaka), `adim`, `gecmis`; `raspelerp_app` grant'leri. `siparis.siparis` üzerine `hazirlanma_son_tarihi`, `satinalma.satinalma_siparis` üzerine `beklenen_teslim_tarihi` eklendi.
- **Varsayılan kurallar (tenant başına lazy seed):** `NEGATIF_STOK`, `KREDI_LIMITI_ASIMI`, `SIPARIS_HAZIRLIK_GECIKMESI`, `TEDARIK_TESLIMAT_GECIKMESI`, `KASA_BANKA_UYUSMAZLIGI`, `YUKSEK_ISKONTO`, `SENKRONIZASYON_HATASI` (otomatik kapatma açık), `KASA_SAYIM_FARKI`, `TESLIMAT_GECIKMESI`; her kuralla birlikte çözüm adımı şablonu, eşikler (`kosul_json`), önem/SLA ve ilk sorumlu rol.
- **Vaka yaşam döngüsü:** Otomatik/manuel vaka açma, `IST-YYYY-NNNNNN` numarası, `acikAnahtar` üzerinden tekrar birleştirme (tekrar sayısı, son tespit, kaynağın yeniden sorunlu hale gelmesi), `ACIK/ATANDI/INCELENIYOR/BEKLEMEDE/COZULDU/KAPATILDI/YOK_SAYILDI/IPTAL` durum makinesi, gerekçeli kapatma/iptal/yok sayma, yeniden açma, SLA uzatma, rol kuyruğundan üstlenme veya kullanıcı/role atama, zorunlu adımlar tamamlanmadan çözüldü engeli, adım ekleme/tamamlama/geri alma, yorum ve tam zaman çizelgesi.
- **Tespit motoru:** 9 `IstisnaTespitci` bileşeni; periyodik tarama (5 dk) + `kaynakDuzeldiMi` ile iyileşme tespiti. Olay köprüleri: `SiparisService` kredi limiti projeksiyonu (eski bildirim yerine istisna), `FaturaService` limit engellemesi/onaylı aşımı ve fatura sonrası yüksek iskonto kontrolü, `TeslimatGecikmeUyarisiService` (noktasal bildirim yerine istisna), `HataMerkeziService` üzerinden entegrasyon/senkronizasyon hataları; `EntegrasyonController` pazaryeri gönderimi başarısında açık senkron istisnasını kapatır.
- **Kasa-banka uyumu:** `KasaService` transfer bacakları `BANKA_TRANSFERI` / `KASA_TRANSFERI` kaynak tipiyle işaretlenir; tespitçi eksik/uyuşmayan karşı bacağı ve süresi geçmiş eşleşmemiş banka ekstresi satırlarını yakalar.
- **SLA ve eskalasyon:** Önem bazlı varsayılan SLA (KRITIK 4 sa, YUKSEK 8 sa, ORTA 24 sa, DUSUK 72 sa), kural bazlı override; varsayılan "Standart" politika (seviye 1 sahipsiz %50 rol kuyruğu, seviye 2 SLA %75 sorumlu, seviye 3 SLA %100 sorumlu+ADMIN, seviye 4 SLA +4 sa ADMIN + önem yükseltme, TÜMÜ kanal). Seviyeler kullanıcı/rol hedefli, UYGULAMA/EPOSTA/PUSH/TÜMÜ kanallı; `son_eskalasyon_seviyesi` ile idempotent; politika CRUD ve silme korumaları.
- **Yetki ve audit:** `ISTISNA_READ`, `ISTISNA_WRITE`, `ISTISNA_ADMIN` (ADMIN tümü; `ISTISNA_READ/WRITE` varsayılan USER ve MUHASEBE'de); vaka/kural/eskalasyon işlemleri `audit_log`'a yazılır. API: `/api/istisnalar/**` (liste/özet/benim/kaynak/detay/oluştur/ata/üstlen/durum/yeniden aç/SLA/adım/yorum/tara), `/api/istisna-kurallari`, `/api/istisna-eskalasyon-politikalari`.
- **Zamanlayıcı (ShedLock):** 5 dk periyodik tespit taraması ve eskalasyon değerlendirmesi.

### Frontend
- **İstisna Merkezi (`/istisnalar`, `/istisnalar/:id`):** 9 KPI, hızlı kapsam sekmeleri, tüm filtreler/sıralama/sayfalama, mobil uyumlu kuyruk; detayda durum/önem/SLA chip'leri, yetkiye duyarlı aksiyonlar, adım kontrol listesi, güvenli kanıt görüntüleme, zaman çizelgesi + yorum, kaynak ekranı bağlantıları; manuel istisna dialogu.
- **Kurallar ve Eskalasyon sekmeleri:** 9 kuralın aktif/pasif, önem/SLA, eşik alanları, adım editörü; eskalasyon politikaları oluşturma/düzenleme/silme ve seviye editörü (ROL/KULLANICI koşullu); 403 durumunda bölüm gizleme, hata mesajları toast.
- **Entegrasyon:** Üst seviye "İstisna Merkezi" menüsü; `/anomaliler` ekranından köprü; `Siparisler` formuna **Hazırlanma Son Tarihi** (`hazirlanmaSonTarihi`), `Satınalma` formuna **Beklenen Teslim Tarihi** (`beklenenTeslimTarihi`) alanları; tr/en split `istisna.json` (yaklaşık 389 anahtar) ve rota başlıkları.

- **Ayarlar sadeleştirmesi:** Ayarlar > Yönetim'den yinelenen Yedekleme/Sistem Durumu bağlantıları kaldırılıp tek "Sistem Merkezi" bağlantısı bırakıldı; `/yedekler` → `/sistem?sekme=yedekleme`, `/sistem-durum` → `/sistem?sekme=saglik` yönlendirmeleri; Sistem Merkezi `?sekme=` query senkronu; Yedekler'in benzersiz klasör/zamanlama özellikleri Yedekleme sekmesine taşındı; QuickSearch/dashboard/kırık `/sistem-durumu` linki düzeltildi; Güvenlik oturumları "Bu Hesabın Oturumları" olarak netleştirildi, Güncelleme kartı Sistem Merkezi bağlantısına dönüştürüldü.
- **Sağlamlaştırma:** `AppSidebar` ve `BildirimZili` rozet/bildirim yüklemeleri API'den dizi yerine Page/nesne gelse bile çökmeyecek şekilde normalize edildi; POS overlay başlık boşluğu ve mobil cari/stok buton 44px dokunma hedefleri düzeltildi; `usePosFavoriler`/`usePosSepetParklari` geç yükleme yarışı giderildi; `Satis` barkod odağı iyileştirildi. Cypress spec'leri yeni IA ve PrimeVue dialog odak davranışına göre güncellendi.

### Güvenlik
- **Backend bağımlılık yükseltmeleri:** Tomcat `10.1.60 → 10.1.62` (CVE-2026-118028), Guava `33.3.1 → 33.7.2` (CVE-2026-102554), Snappy `1.1.10.7 → 1.1.10.9` (CVE-2026-93451/93452/108106), async-http-client `2.16.1 → 3.0.14` (CVE-2026-107227/107230). Trivy fs taraması (CRITICAL/HIGH, ignore-unfixed) **0 bulgu**.
- **Frontend bağımlılık yükseltmeleri:** Axios `1.20.0 → 1.23.0` (yüksek prototype-pollution/redirect CVE'leri), vue-i18n `11.4.19 → 11.6.0` (orta XSS/SSR sanitizer CVE'leri); `npm audit --omit=dev` **0 zafiyet**.
- **Spring Framework 6.2.19 istisnaları:** 6.2 hattında düzeltme yok (7.0.9 / Spring Boot 4 gerekli); etkilenen XsltView / WebFlux+Jetty / SSE view-fragment / functional RouterFunction / form data-binding kullanılmadığı gerekçesiyle `.trivyignore`'a açıklamalı geçici muafiyet eklendi; Boot 4 geçişinde kaldırılacak.
- **Gitleaks:** Satır aşırı eşleşen false-positive üreten kurallar sıkılaştırıldı; tüm geçmiş (965 commit) **temiz**, sızıntı yok.
- **Canlı API yetki kontrolü:** Yeni ve mevcut hassas uçlar yetkisiz istekte 401; actuator `env/prometheus` doğrudan backend'de 401; güvenlik başlıkları (CSP, HSTS, X-Frame, `nosniff`, referrer/permissions policy) aktif.

### Doğrulama
- Backend: `mvn -B clean verify` — **2927 test**, 0 hata, 1 atlama, JaCoCo kapıları (instruction ≥%55, branch ≥%35, line ≥%60); yeni `IstisnaYonetimiH2EntegrasyonTest` 8 test (kural/politika seed, 7 kuralın tespiti ve kaynak düzelmesi, olay birleştirme, yaşam döngüsü/adım zorunluluğu/SLA uzatma, 4 kademeli idempotent eskalasyon, senkronizasyon hatası + otomatik kapatma, liste/özet/benim/atama/kaynak, teslimat olayı). V219+V220 canlı PostgreSQL'de uygulandı.
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` (**437 dosya / 4605 test**), `build`, `bundle:check` (**148,0 KB JS / 17,7 KB CSS gzip**) temiz; `npm audit --omit=dev` 0.
- Güvenlik: Trivy backend fs 0 (CRITICAL/HIGH), Gitleaks 965 commit 0 sızıntı, yetki/başlık smoke testleri geçti.
- Canlı UI: `/istisnalar` ve detay Lighthouse **100/100/100/100**, 390px taşma 0; `/hesap-ayarlari`, `/sistem?sekme=saglik|yedekleme`, `/yedekler` ve `/sistem-durum` yönlendirmeleri tarayıcıda doğrulandı.
- E2E: Tam Cypress paketi (headless Chrome, üretim preview) — **35 spec / 265 test**, 0 hata; ayarlar/redirect/rol koruması, yedekleme sekmesi, POS/saha/dialog/a11y senaryoları dahil.

## [2.11.0] - 2026-12-24 (Sistem Merkezi: Audit Explorer, oturum/cihaz/IP, yetki simülasyonu, işlem onayı, risk, sağlık, hata, yedek ve güncelleme)

### Backend
- **Veri modeli (V217 + V218):** `sistem.audit_log` üzerine correlation/oturum/cihaz/HTTP metot-yol-durum/süre/user-agent/kaynak/modül/risk/başarı/hash-zinciri alanları; yeni `veri_degisikligi`, `cihaz`, `kullanici_oturumu`, `erisim_kaydi`, `islem_onay_politikasi`, `islem_onay_talebi`, `islem_onay_adimi`, `risk_kurali`, `risk_uyarisi`, `saglik_snapshot`, `hata_grubu`, `yedek_kaydi`, `surum_gecmisi` tabloları; `hata_log` zenginleştirildi. V218 grant'leri.
- **Audit Explorer:** Hibernate event listener ile tüm iş entity'lerinde INSERT/UPDATE/DELETE **alan bazlı eski/yeni değer** yakalama (transaction commit sonrası, hassas alan maskeleme, log tabloları hariç); `correlationId` ile işlem izi; `CariHesap bakiye` değişiminin aynı izdeki `Hareket`/`Fatura` kaydıyla ilişkilendirilmesi; kayıt geçmişi, değişiklik arama, filtrelenmiş olay arama, olay detayı ve SHA-256 **hash zinciri** + `zincir-dogrula` tamper tespiti.
- **Oturum/Cihaz/IP:** Girişte oturum geçmişi + cihaz kaydı (`X-Device-Id`, ad, tarayıcı/OS, IP, UA), çıkış/iptal/expired/yeni giriş nedenleriyle kapanış; API erişim günlüğü (metot, yol, durum, süre, correlation); cihaz güvenilir/engelli yönetimi (engelleme aktif oturumları iptal eder, engelli cihaz istekleri 403); oturum sonlandırma; IP geçmişi filtreli arama.
- **Yetki simülasyonu:** Kullanıcı/rol için etkin yetki kodları, modül bazlı izin matrisi ve admin bilgisi; salt okunur, yazma yapmaz.
- **Genel işlem onayı:** Politika CRUD (işlem kodu, gereken onay, onaylayıcı roller, geçerlilik, uygulama modu), çok kullanıcılı onay talebi; maker-checker (talep eden onaylayıcı olamaz), payload hash doğrulaması, süre aşımı, onay/red/iptal, adım durumları ve `audit_log` kaydı; varsayılan politika şablonları (pasif).
- **Şüpheli işlem kuralları:** Varsayılan kurallar (çok silme, mesai dışı kritik işlem, kaynaksız cari bakiye değişimi, çoklu başarısız giriş, yetki/rol değişikliği); kural CRUD, manuel/zamanlanmış tarama, uyarı listesi, durum/atama/çözüm notu.
- **Sistem sağlığı:** CPU/load, heap/RAM/disk, DB + Hikari havuzu, Redis ping, RabbitMQ, 24 saat hata/istek oranı, aktif oturum; periyodik `saglik_snapshot` + trend geçmişi; mevcut `/api/sistem/durum` korunur.
- **Hata Merkezi:** Backend exception handler, scheduler/async ve frontend telemetri hatalarının parmak izine göre gruplanması (`hata_grubu` + `hata_log` olayları); tekrar sayısı, durum (`YENI/INCELENIYOR/COZULDU/YOK_SAYILDI`), atama, çözüm notu, stacktrace ve correlationId ile Audit izine bağlantı.
- **Yedekleme Merkezi:** Mevcut yedekleme servisi üzerine geçmiş kaydı (`yedek_kaydi`: yedek, restore, tatbikat, doğrulama, silme, cloud sync), manuel yedek/doğrulama/tatbikat/restore (şifre + gerekçe), indirme, silme, bulut ayarları; platform yöneticisi kontrolü ve audit kaydı korunur.
- **Güncelleme geçmişi:** Başlangıçta sürüm, commit, ortam ve Flyway migration özetiyle `surum_gecmisi` kaydı; sürüm zaman çizelgesi; mevcut GitHub güncelleme kontrolü korunur.
- **API:** `/api/sistem/audit/**`, `/api/sistem/oturumlar`, `/cihazlar`, `/ip-gecmisi`, `/yetki-simulasyonu`, `/islem-onay/**`, `/risk/**`, `/saglik/**`, `/hatalar/**`, `/yedekleme/**`, `/surum-gecmisi`; ADMIN veya `SISTEM_READ` yetkisi.
- **Plan kararları:** Tek merkez `/sistem`; tek aktif oturum politikası korunur (cihaz/oturum geçmişi izlenir); tüm iş entity'lerinde değişiklik yakalama; denetim saklama varsayılanı 10 yıla çıkarıldı; erişim günlüğü API istekleri + 90 gün; hash zinciri onaylandı.

### Frontend
- **Sistem Merkezi (`/sistem`):** 12 sekmeli merkez — Denetim (Audit Explorer: filtreler, olay listesi, işlem izi, kayıt geçmişi, alan bazlı diff, olay detayı, hash zinciri doğrulama, CSV), Veri Değişiklikleri, Oturumlar, Cihazlar, IP Geçmişi, Yetki Simülasyonu, İşlem Onayları, Şüpheli İşlemler, Sağlık (sparkline/gauge), Hata Merkezi, Yedekleme, Güncellemeler.
- `/denetim` → `/sistem?sekme=denetim` yönlendirmesi; `/sistem-durum` ekranına “Sistem Merkezi'nde Aç” bağlantısı; navigasyon güncellemesi.
- Cihaz kimliği (`raspel_device_id`, `X-Device-Id` / `X-Device-Name`), API 5xx ve global JS/Vue/unhandledrejection hatalarının rate-limitli telemetri raporlaması; tr/en split `sistem.json` i18n.

### Doğrulama
- Backend: `mvn -B clean verify` — **2919 test**, 0 hata, 1 atlama, JaCoCo kapıları; yeni `SistemMerkeziH2EntegrasyonTest` 6 test (diff/cari bakiye kaynak izi, hash zinciri + tamper, oturum/cihaz engelleme + yetki simülasyonu, hata gruplama, çok adımlı işlem onayı, sağlık/sürüm/yedek özeti). V217+V218 canlı PostgreSQL'de doğrulandı.
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` (**428 dosya / 4514 test**), `build`, `bundle:check` (**140,5 KB JS / 17,7 KB CSS gzip**) temiz.

## [2.10.0] - 2026-12-24 (Belge Arşivi: merkezi dosya yönetimi, sürüm, izin, onay, önizleme, bütünlük ve otomatik ilişkilendirme)

### Backend
- **Veri modeli (V215 + V216):** `sistem.belge` üzerine arşiv metadata alanları (`arsiv_no`, `tur`, `durum`, `klasor_id`, `aciklama`, `dahili_not`, `mime_tipi`, `boyut`, `sha256`, `guncel_surum_id`, `onay_gerekli`, `onay_durumu`, `gizlilik`, `son_kullanma_tarihi`, sözleşme başlangıç/bitiş, `hatirlatma_gunleri`, `hatirlatma_aktif`, `sorumlu_kullanici_id`, `sorumlu_departman_id`, `olusturan/guncelleyen`, `arsivlendi`, `version`); `arsiv` şemasında `klasor`, `etiket`, `belge_etiket`, `belge_surum`, `belge_baglanti`, `belge_yetki`, `belge_not`, `belge_onay`, `belge_indirme`, `butunluk_kontrol`, `belge_hatirlatma`, `belge_metin` tabloları. V216 ile `raspelerp_app` grant'leri. Mevcut `sistem.belge` kayıtları v1 sürüm + bağlantı + "Genel" klasörüne taşındı; eski `/api/belgeler` uçları korunur.
- **Merkezi arşiv ve klasör/etiket:** Hiyerarşik klasör ağacı, renk, açıklama, sistem klasörü ("Genel" şirket geneline açık), varsayılan özel klasörler; etiket CRUD ve belgeye çoklu etiket; belge türü, gizlilik (`NORMAL/GIZLI/COK_GIZLI`), sorumlu kişi/departman, arşiv numarası (`ARS-yıl-000001`).
- **Sürüm geçmişi ve dosya işlemleri:** Her yükleme yeni değişmez sürüm; değişiklik notu; eski sürümü indirme/önizleme; eski sürümü yeni sürüm olarak geri yükleme; sürüm bazlı onay durumu. Yükleme doğrulaması: 50 MB sınırı, uzantı + MIME + magic-byte (PDF/Office/resim/metin/ZIP), tenant depolama klasörü.
- **Erişim izinleri:** `ARSIV_READ/WRITE/DELETE/APPROVE/SHARE/ADMIN` yetki kodları; kullanıcı/rol/departman bazlı `OKUMA/YAZMA/ONAY/YONETIM` izin ve `YASAK` kuralları; klasör kalıtımı, belge seviyesi istisna; `GIZLI` belgelerde genel klasör erişimi kapalı; tüm uçlarda tenant ve yetki kontrolü.
- **Çok kademeli onay:** Sıralı çoklu onaylayıcı (en fazla 10 kademe), adım sırası zorunlu, maker-checker (kendi/yükleyen onaylayamaz), gerekçeli red, önceki bekleyen adımların iptali, `sistem.onay_karar` (`BELGE_ONAY`) denetim kaydı, `/api/arsiv/onaylar` kuyruğu ve bildirimler.
- **PDF/resim önizleme:** Yetkili inline stream; PDF tarayıcı görüntüleyicisi, resimler doğrudan; indirme ayrı uç; `no-store`, `nosniff`, `Content-Disposition`; yetkisiz erişim yok.
- **Açıklama/not:** Belge açıklaması, dahili not (yetkiye göre maskelenir) ve notlar (ekleme/düzenleme/silme); sürüm değişiklik notları.
- **Son kullanma ve sözleşme hatırlatmaları:** Son kullanma/sözleşme bitiş tarihi ve gün listesi (30/15/7/1); ShedLock'lu günlük iş, mükerrer hatırlatma engeli, sorumlu kullanıcıya bildirim; yaklaşanlar ve özet KPI uçları.
- **Arama:** Dosya adı, arşiv no, tür, açıklama, etiket, sorumlu, tarih/son kullanma filtreleri; dijital PDF metin katmanı (`PDFBox`) çıkarılıp normalize arama metninde indekslenir; sonuçlar yetki filtresinden geçer.
- **İndirme geçmişi:** Önizleme/indirme (başarılı/başarısız, kullanıcı, sürüm, IP, user-agent) kaydı; detayda son 50 kayıt.
- **Dosya bütünlüğü:** Yüklemede SHA-256; manuel doğrulama ucu ve ShedLock'lu periyodik doğrulama; uyuşmazlıkta `HATA` kaydı, ADMIN bildirimi ve indirme engeli; eski kayıtlarda ilk doğrulamada hash doldurma.
- **Otomatik ilişkilendirme:** Manuel çoklu bağlantı (Fatura, Teklif, Sipariş, İrsaliye, CariHesap, Stok, Personel, Proje, Görev, Kasa/Banka hareketi); yükleme anında dosya adı/PDF metninden fatura/teklif/sipariş/irsaliye numarası, VKN/TCKN, IBAN ve müşteri adı eşleşmeleri `ONERI` olarak üretilir; onay/red ve silme; `CARI 360` için doğrudan + dolaylı müşteri belgeleri ucu.
- **Arşivleme:** Varsayılan silme soft-delete (arşivle); geri alma yetkili; kalıcı silme yalnız arşiv yöneticisi ve önce arşivlenmiş kayıt için, ilgili tüm tablolar ve depolama nesneleri temizlenir.

### Frontend
- **Belge Arşivi (`/belgeler`, `/arsiv` alias):** KPI şeridi, arama/filtre çubuğu, klasör ağacı + izin yönetimi, etiket yönetimi, liste/kart görünümü, sürükle-bırak yükleme, belge detayı (PDF/resim önizleme, sürüm geçmişi, bağlantılar + otomatik öneri onayı, çok kademeli onay, notlar, indirme geçmişi, bütünlük doğrulama, erişim izinleri, arşivle/geri al/kalıcı sil), Onaylar/Süresi Yaklaşanlar/Bütünlük sekmeleri; Cari 360 belge paneli; tr/en split i18n (`arsiv.json`).

### Doğrulama
- Backend: `mvn -B clean verify` — **2913 test, 0 hata, 1 atlama**, JaCoCo kapıları geçildi; yeni `BelgeArsiviH2EntegrasyonTest` 6 test (Genel/özel klasör + ACL, sürüm/geri yükleme/bütünlük/indirme/not, çok kademeli onay + maker-checker + red, otomatik öneri + Cari 360 + arama + arşivleme, hatırlatma dedup + periyodik bütünlük, PDF metin arama + dosya güvenlik doğrulamaları). V215 + V216 migration canlı PostgreSQL'de doğrulandı.
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` (**425 dosya / 4487 test**), `build`, `bundle:check` (**139,7 KB JS / 17,7 KB CSS gzip**) temiz.

## [2.9.0] - 2026-12-24 (Çalışma Yönetimi: görev, alt görev, Kanban, takvim, Gantt, iş yükü, performans ve sohbet entegrasyonu)

### Backend
- **Veri modeli (V213 + V214):** `sistem.departman` (mevcut serbest metin departmanlar otomatik taşınır), `sistem.kullanici.departman_id`; yeni `calisma` şeması: `gorev`, `gorev_atanan`, `gorev_kontrol_maddesi`, `gorev_bagimliligi`, `gorev_yorum`, `gorev_ek`, `gorev_gecmis`. V214 ile `calisma` şeması ve departman tabloları için least-privilege uygulama rolü (`raspelerp_app`) grant'leri eklendi. Tüm değişiklikler expand-only; mevcut `proje.gorev`, `ajanda_gorev` ve sohbet verileri korunur.
- **Görev yönetimi (`CalismaService` / `/api/calisma`):** görev CRUD, alt görev, checklist/kontrol maddeleri, otomatik ilerleme yüzdesi (checklist veya alt görevlerden), öncelik (`DUSUK/ORTA/YUKSEK/ACIL`), son teslim/gecikme, görünürlük (`DEPARTMAN/KISISEL/SIRKET`), toplu ana görev + alt görev oluşturma (örn. 12 sipariş hazırlama), departman bazlı erişim ve tenant izolasyonu.
- **Atama ve bağımlılık:** bir sorumlu + çoklu ek atanan/izleyici; atama yetkisi (ADMIN, departman yöneticisi veya `CALISMA_ASSIGN`), başkasına atama engeli; bağımlılık ekleme/silme, döngü engeli, bağımlı görev tamamlanmadan başlama/tamamlama engeli, ardıl görev bildirimi.
- **Onay akışı:** `onayGerekli` görevlerde tamamlama `ONAY_BEKLIYOR` durumuna düşer; departman yöneticisi/ADMIN onaylar veya gerekçeli reddeder, kendi görevini onaylayamaz; kararlar `sistem.onay_karar` (`GOREV_TAMAMLAMA`) tablosuna denetim kaydı olarak yazılır; `/api/calisma/onaylar` onay kuyruğu.
- **İş birliği:** yorum ekleme/düzenleme/silme, dosya ekleme/indirme/silme (20 MB sınırı, tehlikeli uzantı engeli, tenant klasörü), görev geçmişi (oluşturma, atama, durum, öncelik, tarih, kontrol, bağımlılık, yorum, ek, onay).
- **Görünümler:** özet KPI, Kanban, takvim, Gantt verisi, personel iş yükü (ağırlıklı yük/geciken/bu hafta), dönem bazlı tamamlama performansı (zamanında %, ortalama gün) ve departman yönetimi CRUD.
- **Tekrarlayan görevler:** `GUNLUK/HAFTALIK/AYLIK/YILLIK/ISGUNU`, aralık, hafta günleri, bitiş tarihi; ShedLock'lu günlük bakım işi (idempotent üretim) + teslim/gecikme hatırlatma bildirimleri.
- **Sohbet entegrasyonu:** mesajdan çalışma görevi oluşturma (`POST /api/calisma/sohbet/mesajlar/{mesajId}/gorev`), göreve bağlı sohbet odası (`GOREV` bağlam türü), atama/yorum/onay/bağımlılık bildirimleri mevcut bildirim altyapısıyla.
- **Yetkiler:** `CALISMA_READ`, `CALISMA_WRITE`, `CALISMA_ASSIGN`, `CALISMA_APPROVE`, `CALISMA_REPORT`, `CALISMA_ADMIN` yetki kodları seed listesine eklendi.

### Frontend
- **Çalışma Yönetimi ekranı (`/calisma`):** 9 sekmeli merkez (Panom, Liste, Kanban, Takvim, Gantt, İş Yükü, Performans, Onaylar, Departmanlar); görev detay çekmecesi (checklist, alt görev, bağımlılık, yorum, ek, geçmiş, onay/red/yeniden aç, görev sohbeti); normal ve toplu görev oluşturma; Kanban sürükle-bırak + klavye erişilebilir durum seçici; hafif CSS/SVG Gantt; split i18n (`tr/en calisma.json`); Sohbet mesajından “Çalışma görevi oluştur” aksiyonu ve “Görevi aç” bağlantısı.

### Doğrulama
- Backend: `mvn -B clean verify` — **2907 test**, 0 hata, 1 atlama; JaCoCo kapıları geçildi. Yeni `CalismaYonetimiH2EntegrasyonTest` 8 test (12 alt görev/ilerleme, checklist+bağımlılık döngüsü, onay maker-checker/red, görünürlük/tenant/yetki, yorum/ek/geçmiş, tekrar üretimi, özet/Kanban/takvim/Gantt/iş yükü/performans, sohbetten görev+görev odası). V213 + V214 migration canlı PostgreSQL'de uygulandı; backend/frontend Docker 2.9.0 healthy.
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` (**422 dosya / 4451 test**), `build`, `bundle:check` (**139,5 KB JS / 17,7 KB CSS gzip**) temiz. Canlı `/calisma` 1440 ve 390px taşma 0; Lighthouse (desktop) düzeltmeler sonrası tekrar denetlendi.

## [2.8.0] - 2026-12-24 (Finans Zekâsı: nakit projeksiyonu, risk, transfer, POS, bütçe ve kredi limiti)

### Backend
- **Veri modeli (V212):** `finans.banka_hareketi` üzerine `valor_tarihi`, `kaynak` (`DEFTER|EKSTRE`), `transfer_id`, `para_birimi`; `muhasebe.kasa_hareket` üzerine `valor_tarihi`; `finans.butce` üzerine `nakit_yayilim_gunu`. Yeni `banka_transferi`, `pos_komisyon_kurali`, `musteri_tahsilat_skoru`, `nakit_plan_kalemi`, `kredi_limiti_istek`, `banka_ekstre`, `banka_ekstre_satiri` tabloları. Expand-only; mevcut kasa/banka/fatura/bütçe verileri korunur.
- **Nakit omurgası:** `FinansZekasiService` günlük kasa + operasyonel banka defteri pozisyonu; 7/30/90 gün ve `BAZ/IYIMSER/KOTUMSER` senaryolu nakit akışı projeksiyonu; kaynak açıklamaları (`SATIS_FATURA`, `ALIS_FATURA`, `TAKSIT`, `CEK_SENET`, `POS_VALOR`, `BUTCE`, `NAKIT_PLAN`) ve tek kayıt koruması: taksitli faturada fatura yerine taksit, çek/senete bağlı fatura yerine çek/senet, POS valör alacağı banka hareketi oluştuysa yalnızca bir kez sayılır. Günlük açılış/giriş/çıkış/net/kümülatif bakiye, en düşük bakiye, açık gün sayısı ve kategori toplamları.
- **Tahsilat riski:** Kural tabanlı 0-100 müşteri tahsilat skoru, tahsilat olasılığı, `DUSUK/ORTA/YUKSEK/KRITIK` risk sınıfı, gecikme ortalaması, yaşlandırma kovaları ve DSO/90 günlük satış performansı; okuma uçları saf hesaplama yapar (eşzamanlı isteklerde snapshot yarışı/409 önlenir), `musteri_tahsilat_skoru` tablosu migration'da hazır tutulur.
- **Banka operasyonları:** İki taraflı banka transferi (`ONAY_BEKLIYOR → ONAYLANDI/REDDEDILDI/IPTAL`), aynı `transfer_id` ile `TRANSFER_CIKIS`/`TRANSFER_GIRIS` defter hareketleri; toplam nakit pozisyonu değişmez. CSV/XLSX/OFX/MT940 ekstre içe aktarma; ekstre satırları `kaynak=EKSTRE` ile işaretlenir, gerçekleşen nakit defterinde ikinci kez sayılmaz. `banka_transferi`, ekstre ve mutabakat özeti uçları.
- **POS komisyon:** Kart markası, taksit sayısı, POS/banka ve öncelik bazlı `pos_komisyon_kurali`; brüt tutar, komisyon, net banka alacağı, valör günü/tarihi hesaplama; `PosTerminali.komisyonOrani` varsayılanı korunur.
- **Bütçe:** Mevcut aylık `Butce` tahakkuk bütçesi korunur; `nakit_yayilim_gunu` ile nakit projeksiyonuna yayılım; bütçe-gerçekleşen nakit gelir/gider, sapma ve gerçekleşme yüzdesi raporu.
- **Kredi limiti:** `kredi_limiti_istek` ile limit aşımı talebi, maker-checker onay/red (kendi talebini onaylayamaz), aşım tutarı hesabı ve `OnayKarar` denetim kaydı.
- **API:** `/api/finans-zekasi/**` altında pozisyon, projeksiyon, tahsilat skorları, risk özeti, müşteri performansı, transferler, POS kuralları/hesaplama, nakit plan kalemleri, bütçe karşılaştırması, kredi limiti ve mutabakat özeti uçları; tüm uçlar JWT/tenant/rol korumalı; transfer ve kredi onaylarında kendi talebini onaylama engeli + `OnayKarar` denetim izi.

### Frontend
- **Finans Zekâsı ekranı (`/finans-zekasi`):** 9 sekmeli analiz merkezi (Nakit Pozisyonu, Projeksiyon, Tahsilat & Risk, Banka Transferleri, POS Komisyon, Nakit Planı, Bütçe Karşılaştırma, Kredi Limiti, Mutabakat Özeti); split i18n paketleri (`tr/en finansZekasi.json`), navigasyon ve rota meta kaydı; 13 yeni Vitest testi (API modülü + ekran senaryoları).

### Doğrulama
- Backend: `mvn -B clean verify` — **2899 test**, 0 hata, 1 atlama; JaCoCo kapıları geçildi. Yeni `FinansZekasiEntegrasyonH2Test` 8 H2 entegrasyon testi (pozisyon, projeksiyon çift sayım koruması, bütçe-gerçekleşen, transfer, POS komisyon/valör, kredi limiti onayı, ekstre `kaynak=EKSTRE`, tahsilat skoru/risk). V212 migration canlı PostgreSQL'de uygulandı; Docker `backend` **2.8.0** healthy.
- Frontend: `lint`, `i18n:strict`, `design:check`, `test` (**419 dosya / 4438 test**), `build`, `bundle:check` (**139,3 KB JS / 17,7 KB CSS gzip**) temiz.
- Canlı doğrulama: Docker `backend` ve `frontend` **2.8.0** healthy; `/finans-zekasi` admin oturumuyla açıldı (konsol hatası/409 yok), 1440px ve 390px (mobil emülasyon) yatay taşma 0; Lighthouse (desktop) Accessibility **100**, Best Practices **100**, SEO **100**, Agentic Browsing **100**.

## [2.7.0] - 2026-12-23 (Stok Zekâsı: uyumluluk, rulo, lokasyon, toplama ve sayım)

### Backend
- **Veri modeli (V211):** `stok.stok` üzerine `dekor_kodu`, `izleme_tipi` (`ADET/SERI/LOT/RULO`), `olcum_hassasiyeti` (0-4) ve `bolunebilir`; `envanter.stok_seri` üzerine `lokasyon_id`; `envanter.stok_sayim` üzerine `oturum_id` ve `sayildi`. Yeni `stok.stok_iliskisi`, `sube.depo_lokasyon`, `sube.depo_lokasyon_stok`, `siparis.stok_rezervasyon`, `siparis.siparis_toplama`, `siparis.siparis_toplama_kalem` ve `envanter.stok_sayim_oturum` tabloları. Tüm değişiklikler expand-only.
- **Ürün uyumluluk ve alternatif:** `UYUMLULUK` (MDF → çoklu PVC bant, öncelikli) ve `ALTERNATIF` (çift yönlü) ilişkileri; `/api/stok-zekasi/iliskiler`, `stoklar/{id}/uyumlu`, `stoklar/{id}/alternatifler` uçları; kiracı doğrulaması ve mükerrer ilişki koruması.
- **Rulo ve parçalı stok:** Baz birim metre; `RULO` ürünlerde her rulo `StokSeri` kaydı (toplam/kalan miktar, lokasyon, giriş tarihi). `rulo-giris` stok hareketi + maliyet + depo/lokasyon stoğunu günceller; `rulo-cikis` FEFO mantığıyla önce en eski/SKT yakın açık rulodan tüketir (ör. 100 m rulodan 35 m satış → kalan 65 m), rulo negatife düşmez, lokasyon stoğu ve tüketim defteri senkron tutulur. Mevcut fatura FEFO tüketimi ve iade geri yüklemesi lokasyon stoğu ile uyumlu hale getirildi.
- **Depo lokasyonu:** Depo başına koridor/raf/bölme + barkodlu `depo_lokasyon`; lokasyon bazlı stok miktarı, lokasyon CRUD ve stok atama; stok pasif/negatif koruması.
- **Sipariş toplama ve rezervasyon:** Sipariş onayından toplama görevi üretimi (`siparis_toplama` + kalemleri); RULO ürünlerde açık rulolara otomatik bölme ve rulo bazlı rezervasyon, diğer ürünlerde kullanılabilir stok = fiziksel − rezerve kontrolü. Barkod tarama: hatalı ürün/rulo 400 ile engellenir; kalem bazlı toplama, fazla toplama engeli, eksik toplamada zorunlu fark nedeni; tamamlama `TOPLANDI/KISMEN_TOPLANDI` durumlarına ve sipariş durumuna yansır. Fiziksel stok düşümü belge (irsaliye/fatura) akışında kalır; rezervasyonlar fatura/teslim/iptalde kapanır.
- **Sayım oturumları:** Frizli sayım oturumu açılışında beklenen miktarlar snapshot alınır; barkodla sayma, satır miktarı düzeltme, sayılmayan satırları stok etkilemeden iptal etme ve sayılan satırlarda tek seferlik fark düzeltmesi; depo bazlı sayımda eski tek depolu kayıtlar otomatik depoya bağlanır.
- **Analitik:** Stok yaşlandırma (0-30/31-60/61-90/90+ yaş aralıkları, değer, son çıkış/hareketsizlik); birleşik ürün hareket geçmişi (stok hareketleri + fatura/iade belge hareketleri); stok zekâsı özeti; mevcut stok devir ve tedarik sipariş önerisi modülleri korunarak yeni ekrana bağlandı.
- **Entegrasyon:** Satış siparişi durumlarına `TOPLANIYOR/TOPLANDI/KISMEN_TOPLANDI` eklendi; rezervasyon yaşam döngüsü sipariş durumu ile ilişkilendirildi. `StokService` yeni ürün alanlarını (dekor kodu, izleme tipi, hassasiyet, bölünebilirlik) kaydeder; `StokDTO` ve `StokSeriDTO` yeni alanları döner.

### Frontend
- **Stok Zekâsı ekranı (`/stok-zekasi`):** Genel özet, kârlılık/yaşlandırma, uyumluluk & alternatif ilişkileri, rulo takibi (giriş/çıkış/kalan metre), lokasyon yönetimi, sipariş toplama (barkod tarama, kalem toplama, fark nedeni, tamamla/iptal), sayım oturumları ve ürün hareket geçmişi sekmeleri; mevcut stok devir/tedarik önerileri bağlantıları.
- **Ürün formu:** Stoklar ekranında dekor kodu, izleme tipi, ölçüm hassasiyeti ve bölünebilirlik alanları; ürün satırından Stok Zekâsı bağlantısı; navigasyon ve rota kaydı.
- **İçerik:** Tüm yeni metinler tr/en i18n; ölçüm hassasiyeti ve para/sayı biçimleri yerelleştirilmiş; ilk yük bundle hedefi (≤140 KB JS / ≤18 KB CSS gzip) korunur.

### Doğrulama
- Backend: `mvn -B clean verify` — **2891 test**, 0 hata, 1 atlama; JaCoCo kapısı geçildi. Yeni `StokZekasiH2EntegrasyonTest` 5 test: uyumluluk/alternatif, 100 m rulodan 35 m satış → 65 m kalan + lokasyon senkronu + aşım engeli, hatalı ürün taraması/eksik toplama nedeni/sipariş durumu, frizli sayım oturumu ve yaşlandırma/hareket/özet.
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `test` (**417 dosya / 4423 test**), `build`, `bundle:check` (**139,2 KB JS / 17,7 KB CSS gzip**) temiz.
- Görsel/erişilebilirlik: `StokZekasi` 7 sekmesi 1440 ve 390 açık/koyu taşma 0; Lighthouse `/stok-zekasi` (desktop) Accessibility 100, Best Practices 100, SEO 100, Agentic Browsing 100 (kontrast hatası `--text-secondary` ile giderildi).
- Canlı doğrulama: Docker `backend`/`frontend` **2.7.0** healthy; V211 canlı PostgreSQL’de başarılı; `/api/stok-zekasi/ozet`, `yaslandirma`, `iliskiler`, `lokasyonlar`, `toplamalar`, `sayim-oturumlari` smoke edildi; doğrulama hataları 400 döndü.

## [2.6.0] - 2026-12-23 (CRM Müşteri Zekâsı ve Aksiyon Merkezi)

### Backend
- **Veri modeli (V210):** `crm_musteri_profil`, `crm_ozel_gun`, `crm_fiyat_gecmis`, `crm_ziyaret`, `crm_sikayet`, `crm_anket`, `crm_anket_daveti`, `crm_anket_cevap`, `crm_musteri_metrik`, `crm_risk_sinyali`, `crm_urun_iliskisi` tabloları; `teklif` tablosuna `donusum_tarihi`/`donusum_siparis_id`/`donusum_fatura_id`, `ajanda_gorev` tablosuna `kaynak_tur`/`kaynak_id` eklendi. Mevcut cari fiyatları fiyat geçmişine, dönüşmüş teklifler dönüşüm tarihine geriye dönük dolduruldu. Tüm değişiklikler genişlet-only; mevcut CRM/fatura/teklif verisi korunur.
- **Müşteri zekâsı motoru:** Kesilmiş satış faturalarından (`KESILDI`, `SATIS`; aynı günkü faturalar tek alışveriş günü) kişisel alışveriş aralığı medyanı, gecikme oranı, son 90/önceki 90 sipariş trendi, ortalama/medyan sepet, gerçekleşen brüt kâr LTV (`net ciro − COGS`), 12 aylık tahmini LTV, kâr marjı ve maliyet verisi tamlığı hesaplanır. Risk seviyesi kişisel ritme göre belirlenir (örn. 15 günlük ritimde 45 gün = 3,0× → `YUKSEK`; `YUKSEK` için en az 21 gün gecikme ve en az 3 tamamlanmış alışveriş şartı; güven düzeyi ayrı raporlanır; metin dili “risk sinyali, kesin kayıp değil”).
- **Risk sinyali → görev akışı:** Yalnız `YUKSEK` riskte otomatik `AjandaGorev` (`CRM_RISK`) ve bildirim oluşturulur; müşteri temsilcisi yoksa/pasifse aktif `ADMIN`’e atanır. `ORTA` risk yalnız listede kalır, görev üretmez. Aktif sinyal varken mükerrer görev/sinyal üretilmez; yok sayılan veya kapanan sinyal 14 gün cooldown’a girer. Müşteri yeniden alışveriş yapınca sinyal `KAPANDI_ALISVERIS` olur ve bağlı açık görev otomatik `TAMAMLANDI` işaretlenir.
- **Segmentasyon ve kârlılık:** Açıklanabilir kurallarla `SAMPION`, `VIP_KARLI`, `SESSIZ_RISKLI`, `BORCLU_RISKLI`, `SADIK`, `POTANSIYEL`, `YENI`, `AKTIF`, `UYUYAN`, `PASIF`, `GELISMEDE` segmentleri; cari bazında dönem kârlılığı, temsilci performansı (ciro, kâr, risk görevi tamamlama, ziyaret, teklif dönüşümü, açık şikâyet, NPS/CSAT) ve tutar bazlı teklif dönüşüm oranı/ortalama dönüşüm süresi.
- **Operasyon modülleri:** Müşteri profili (doğum günü/ayı yıl olmadan 1–31 / 1–12, iletişim izni), özel günler ve iç hatırlatıcı görevleri (`CRM_DOGUM_GUNU`, `CRM_OZEL_GUN`; yıllık mükerrerlik koruması), cari özel fiyat değişiklik geçmişi hook’ları, ziyaret takvimi, SLA’lı şikâyet yönetimi (çözüm notu zorunlu), NPS/CSAT anket şablonları ve tek kullanımlık public anket linki (token SHA-256 hash’lenerek saklanır, 14 gün geçerli).
- **Ürün önerileri:** Birlikte alınan ürünler (çift yönlü ilişki), tekrar alım periyodu ve popüler ürün cold-start önerileri; gecelik `CrmZekaScheduler` job’ı (ShedLock) tüm aktif şirketler için analizi yeniler.
- **API:** `/api/crm/zeka/**` (özet, yenile, müşteriler, 360, segmentler, kârlılık, temsilciler, teklif-dönüşümü, risk-sinyalleri, yoksay, öneriler, memnuniyet), `/api/crm/musteriler/{id}/profil|ozel-gunler|fiyat-gecmisi`, `/api/crm/ziyaretler`, `/api/crm/sikayetler`, `/api/crm/anketler`; public `GET/POST /api/crm/anket/public/{token}` oturumsuz erişime açıldı. `/api/churn` yanıtı eski alanlarını koruyarak `guven`, `beklenenAralikGun`, `gecikmeOrani`, `riskGerekceleri` ile zenginleştirildi.

### Frontend
- **Müşteri Zekâsı sayfası (`/crm-zekasi`):** 9 sekmeli analiz merkezi (Genel Bakış, Müşteriler, Segmentler, Kârlılık, Temsilci Performansı, Teklif Dönüşümü, Ziyaret Takvimi, Şikâyetler, Memnuniyet); KPI bandı, bugün aranacaklar, yaklaşan özel günler, risk sinyali yok sayma, ziyaret/şikâyet/anket diyalogları, memnuniyet davet linki kopyalama.
- **Müşteri 360 paneli:** Özet, profil & özel günler, fiyat geçmişi, ziyaretler, şikâyetler ve anket cevapları sekmeleriyle sağdan açılan detay paneli; Cari Hesaplar, CRM ve CRM Merkezi ekranlarından bağlantılar.
- **Public memnuniyet anketi (`/anket/:token`):** Oturum gerektirmeyen, kabuksuz, mobil öncelikli NPS (0–10) / CSAT (5’li) doldurma sayfası; tek kullanımlık link, teşekkür/zaten cevaplandı/geçersiz durumları.
- **Entegrasyon:** CRM churn tablosuna beklenen aralık, gecikme çarpanı ve güven ek bilgisi; eski `/api/churn` alanlarıyla geriye uyumlu. Yeni segment ve SLA etiketleri tr/en i18n.
- **Testler:** 416 dosya / **4380 Vitest testi**; ilk yük bundle **139,1 KB JS / 17,7 KB CSS gzip** (≤140/≤18 KB hedefi içinde).

### Doğrulama
- Backend: `mvn -B clean verify` — **2886 test**, 0 hata, 1 atlama; JaCoCo kapsam kapısı geçildi. H2 entegrasyon testleri 15 gün ritim / 45 gün = 3,0× `YUKSEK` örneği, `ORTA` riskte görev oluşturmama, `ADMIN` fallback, mükerrer sinyal/görev engeli, cooldown, yeniden alışverişte otomatik kapanış, LTV/maliyet uyumsuzluğu, teklif dönüşümü, public anket tek kullanımı ve fiyat geçmişini kapsar.
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `test` (4380), `build`, `bundle:check` temiz.
- Canlı doğrulama: Docker imajları **2.6.0** ile yeniden derlendi; V210 canlı PostgreSQL’de başarıyla uygulandı; public anket uçları oturumsuz 400/200 davranışı, `/api/crm/zeka/**` ve `/api/churn` canlı API smoke, gerçek tarayıcıda public anket doldurma ve DB’ye cevap yazımı doğrulandı.
- Görsel/erişilebilirlik: `CrmZekasi` 1440 açık/koyu ve 390 açık/koyu + 390 koyu 360 paneli taşma 0; public anket gerçek backend ile 390 koyu taşma 0, kabuk gizli; Chrome DevTools Lighthouse (desktop) Accessibility 100, Best Practices 100, SEO 100, Agentic Browsing 100.

## [2.5.0] - 2026-12-23 (Ekip sohbeti genişletmesi)

### Backend
- **Veri modeli (V209):** `sohbet_oda` tablosuna `tur` (`STANDART`/`KONU`/`DEPARTMAN`), `baglam_turu`/`baglam_id`, `duyuru_modu`, `departman_kodu`; `sohbet_mesaj` tablosuna `tur` (`METIN`/`SESLI`), `ses_suresi_ms`, `ic_not`; `sistem.kullanici` tablosuna `departman` eklendi. Yeni `sohbet_sabitleme`, `sohbet_mesaj_baglanti`, `sohbet_dosya` tabloları oluşturuldu; eski dosyalı mesajlar dosya merkezine geriye dönük dolduruldu. Mevcut oda/mesaj verileri korunur.
- **Konuya bağlı sohbet:** `POST /api/sohbet/ek/baglam/{tur}/{id}` ile `FATURA`, `CARI_HESAP`, `SIPARIS`, `TEKLIF`, `IRSALIYE` kayıtlarına bağlı oda bulunur/oluşturulur; kiracı ve modül okuma yetkisi (`FATURA_READ`, `CARI_READ`, `SIPARIS_READ`, `IRSALIYE_READ`) doğrulanır; oda listesinde bağlam etiketi/URL'i döner.
- **Departman kanalları:** Şirket başına Satış/Muhasebe/Depo/Yönetim odaları otomatik oluşturulur; kullanıcı `departman` alanına göre üyelik senkronlanır, global ADMIN tüm kanallara eklenir.
- **Duyuru modu ve sabitleme:** Duyuru modundaki odalarda yalnızca oda yöneticisi/global ADMIN mesaj gönderebilir (tüm mesaj türleri); oda başına en fazla 10 sabit mesaj, canlı `sabitleme` olayı, yetki kontrolleri.
- **Okundu bilgisi:** Yeni tablo açmadan mevcut `son_okuma` / `son_okunan_id` üzerinden mesaj başına okuyan sayısı ve okuyan listesi; `okundu` WebSocket olayı (oda ve genel).
- **Mesajdan görev/hatırlatıcı:** Mesajdan `AjandaGorev` ve `AjandaHatirlatici` oluşturma, `sohbet_mesaj_baglanti` ile takip; kanal bağlantı listesi, atanan kişi için hızlı görev tamamlama; gelecekteki hatırlatma doğrulaması.
- **Arama ve dosya merkezi:** Erişilebilir odalar/genel sohbette metin, gönderen, tarih, tür ve iç not filtreli cursor sayfalı arama; dosya meta verisi, tür/tarih/oda/yükleyen/arşiv filtreleri ve arşivleme/arşivden çıkarma.
- **Sesli mesaj:** Ses uzantıları (`webm`, `ogg`, `mp3`, `m4a`, `wav`, `aac`, `mp4`), 60 sn/5 MB sınırı, MIME doğrulaması; `SESLI` mesaj türü ve süre alanı.
- **WebSocket güvenliği:** JWT kanal interceptor'ına `okundu` ve `sabitleme` hedefleri eklendi.

### Frontend
- **Sohbet ekranı:** Kanal türü/departman/duyuru/bağlam rozetleri, `?oda=` derin bağlantısı, sabit mesaj çubuğu, okuyan sayısı/dialogu, duyuru modunda besteci kilidi, iç not gönderimi/etiketi, `MediaRecorder` ile sesli mesaj kaydı/oynatma, mesajdan görev ve hatırlatıcı oluşturma, bağlantı/görev takip paneli, gelişmiş arama paneli ve dosya merkezi.
- **Departman ve bağlam girişleri:** `Kullanicilar.vue` departman seçimi/rozeti; FaturaDetay, CariHesaplar, Siparisler, Teklifler, Irsaliyeler ve TeklifListesi ekranlarında “Sohbeti Aç” aksiyonu.
- **Bileşenler:** `components/sohbet/` altında sabit çubuğu, okuyanlar, görev/hatırlatıcı diyalogları, arama, dosya merkezi, bağlantılar ve bağlam butonu bileşenleri; tüm metinler tr/en i18n.
- **Testler:** 411 dosya / **4316 Vitest testi** (sohbet genişletme ve kullanıcı departmanı testleri dahil); ilk yük bundle **138,7 KB JS / 17,7 KB CSS gzip** (hedef içinde, artış yok).

### Doğrulama
- Backend: `mvn -B test` — **2871 test**, 0 hata, 1 atlama; Docker `backend`/`frontend` **2.5.0** healthy; V209 migration canlı PostgreSQL'de uygulandı.
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `test`, `build`, `bundle:check` temiz; Playwright Sohbet 1440/390 açık/koyu taşma 0, konsol hatası 0.
- Canlı API: konu odası oluşturma, sabitleme, okundu sayıları, arama, görev bağlantıları ve oda temizliği; hatırlatıcı akışı H2 entegrasyon testinde doğrulandı; Sohbet ekranında FaturaDetay “Sohbeti Aç” akışı gerçek backend ile çalıştı.

## [2.4.0] - 2026-12-22 (API/veri hızı + görsel olgunluk ve ürün cilası)

> Planlanan v2.3.0 API/veri hızı değişiklikleri bu sürümle birlikte yayınlandı.

### Backend
- `KokpitDTO.gorevler` eklendi; `KokpitService.kokpitGetir` içinde kritik durum için zaten hesaplanan rol filtreli görev listesi kokpit yanıtına taşındı. Frontend, yanıt `gorevler` içerdiğinde ikinci `/api/dashboard/gorevler` isteğini atmaz (eski backend/mock için geriye uyumlu fallback korunur).
- Mevcut Hikari/Redis/Hibernate ayarları doğrulandı; `mvn -B clean verify` 2849 test, 0 hata, 1 atlanmış, JaCoCo %74,3.

### Frontend
- **Hızlı Satış:** Toplu fiyat istekleri sıraya alındı; boş fiyat listesi sonuçları da önbelleğe yazılarak aynı `stoklar/fiyatlar?ids=...` isteğinin tekrarı önlendi. Banka/POS listeleri ödeme katmanı açıldığında yüklenir.
- **Dashboard finans bandı:** Nakit projeksiyonu ve Döviz Kurları tek finans satırında birleştirildi; odak KPI kartı güçlendirildi, negatif nakit projeksiyonu CTA'sı solid aksana taşındı.
- **Tekrarlayan bilgi şeritleri:** `IlkZiyaretIpuclari` üst şeritten talep üzerine açılan kompakt `?` yardım popover'ına dönüştürüldü; 11 ekrandaki tekrar eden bantlar kaldırıldı.
- **Stoklar:** Boş toolbar kaldırıldı, filtre/grup çipleri tek alanda birleştirildi; 1500 px altında ikincil kolon gizlenerek 1440 px'te Kâr Marjı ve İşlemler dahil tüm kolonlar sığdırıldı; ürün görselleri için baş harf fallback'i eklendi.
- **Faturalar / Cari:** Çok renkli yuvarlak satır aksiyonları sadeleştirildi; durum/ödeme/tür rozetleri standartlaştırıldı; Cari satır birincil aksiyonu açık etiketli butona dönüştürüldü ve bakiye semantiği korundu.
- **Ayarlar:** Genel Bakış kartları dengeli yüksekliğe getirildi, iç içe scroll kaldırıldı, mobilde ana kartlar öne alındı.
- **Hızlı Satış görsel/erişilebilirlik:** Ürün kartı baş harf fallback'i ve token tabanlı tipografi; sticky toplam alanı ve tek solid `Ödeme Al` CTA; favori yıldızı teleport ile `nested-interactive`/`aria-required-children` axe bulguları giderildi.
- **Motion:** `--ease-out`/`--dur-press` tokenları, buton `:active` geri bildirimi, hover kurallarının yalnız hover destekli cihazlara sınırlandırılması ve reduced-motion desteği eklendi.
- **Bundle parçalama:** `rotaMeta.js` ile router tam navigasyon registry'sinden ayrıldı; Toast/ConfirmDialog `AppKabuk`'a taşındı; `PageHeader`/`EmptyState`/`SkeletonLoader`/`TarihAraligiUyarisi` async global bileşen; a11y/tablo/unload/telemetri yardımcıları tembel yüklendi; `axios-retry` ve `nprogress` bağımlılıkları yerel hafif çözümlerle değiştirildi; `sistem.js` içindeki oturum/şube uçları `kimlik.js`'e ayrıldı. İlk yük JS **138,6 KB gzip** (entry 55,8 KB + vue-vendor 82,8 KB), CSS **17,7 KB gzip**; ≤140 KB / ≤18 KB hedefleri sağlandı.
- **Tasarım borcu:** `design:check` baseline 698/361/1088/481 → **134/30/12/3** (hex/rgb/fontPxRem/radiusPx; %92,9 azalma); eksik tipografi/radius/semantik renk tokenları eklendi, 179 dosyada güvenli codemod uygulandı; grafik/tema/print script renkleri bilinçli olarak ham bırakıldı.
- **Onboarding ve boş durumlar:** `Onboarding.vue` Dashboard'a bağlandı (ilk kullanım/boş sistem koşulu, kalıcı “Atla”, mobil 44 px hedef, güvenli `localStorage` okuma); `FiyatListesi`, `BankaMutabakat`, `Uretim` ekranlarına `EmptyState` + birincil CTA eklendi; `FaturaDetay` ve `YetkiReddi` tek erişilebilir `h1` aldı; `Giris`/`HizliSatis`/`Dashboard` özel başlıkları korundu.
- **Palet ve görsel regresyon:** 6 şirket paleti × açık/koyu tema için AA kontrast matrisi testleri eklendi; yeni `cypress/visual/kritik-ekranlar-audit.cy.js` Dashboard/Faturalar/Stoklar/Ayarlar/Hızlı Satış × 1440/390 × açık/koyu (20 test) taşma ve tek `h1` kontrolünü ekran görüntüleriyle doğruladı.
- **Testler:** 409 dosya / **4285 Vitest testi**.

### Doğrulama
- `lint`, `i18n:strict`, `design:check`, `docs:check`, `test`, `build`, `bundle:check` temiz; Playwright ile 1440/390 px açık/koyu ekranlarda yatay taşma 0, Stoklar tablo taşması 0, konsol hatası 0; Docker backend/frontend 2.4.0 healthy; `/api/durum` 2.4.0.
- Canlı Docker 2.4.0 Playwright: `/giris` 22 kaynak / 10 JS asset / 422 KB, eksik anahtar 0; dashboard reload 16 API isteği (`/dashboard/gorevler` 0, tek `/subeler/aktif`), Döviz Kurları USD/EUR/GBP/GAU değerleri tam görünür; Hızlı Satış 22 API isteği ve tek `stoklar/fiyatlar?ids=...` isteği; bankalar/POS terminalleri ödeme katmanı açılana kadar istenmiyor.
- Lighthouse `/giris` (desktop): Accessibility **100**, Best Practices **100**, Agentic Browsing **100**, SEO 66 (özel uygulama `noindex`).
- k6 smoke (izole `YUK TESTI` verisi, sonrasında temizlendi): **38/38 check**, hata **%0**, ortalama 35,54 ms, p95 **79,09 ms**.
- Cypress visual `kritik-ekranlar-audit`: **20/20**; Playwright 5 kritik ekran × 1440/390 × açık/koyu taşma 0, tek h1; Onboarding 390 px taşma 0.
- Backend: `mvn -B clean verify` — **2849 test**, 0 hata, 1 atlanmış; JaCoCo satır kapsamı %74,3.
- Cypress (6 spec): `login` 4/4, `dashboard` 20/20, `hizli-satis` 39/39, `fatura` 10/10, `cari-hesaplar` 5/5, `a11y-smoke` 9/9 — toplam **87/87**.

## [2.2.0] - 2026-12-22 (Frontend hız ve ilk açılış paketi)

### Frontend
- **Route prefetch güvenliği:** `routeOnYukle()` artık oturum yokken, gizli sekmede veya `saveData`/2G/3G bağlantıda çalışmıyor; oturum sonrası en fazla 2 rota indiriyor. `Giris.vue` içindeki Dashboard ön yüklemesi kaldırıldı.
- **i18n paketleme:** `tr.json`/`en.json` route namespace paketlerine bölündü (`locales/tr`, `locales/en`, `core` + route paketleri); mount yalnız core paketini bekliyor, route paketleri router guard'da yükleniyor. Testler için kök `tr.json`/`en.json` uyumu `i18n-split.spec.js` ile korunuyor.
- **Authenticated kabuk:** Sidebar, QuickSearch, güncelleme notları, PWA/kısayol/offline kuyruk bileşenleri `AppKabuk.vue` içine taşındı ve yalnız oturum açıkken tembel yüklendi. PrimeVue Lara teması yalnız kullanılan bileşen token'larıyla `primevuePreset.js` üzerinden alınıyor.
- **Varlık/algılanan hız:** `logo-icon.png` 256→128 px (37,3→12,2 KB); giriş marka animasyonu aynı oturumda tekrar gösterilmiyor; dashboard özeti tenant/kullanıcı/dönem anahtarlı oturum snapshot'ından anında gösteriliyor. Kabuk rozet istekleri paralelleştirildi, mükerrer `/subeler/aktif` kaldırıldı.
- **Hızlı Satış:** Banka/POS listeleri ödeme katmanı açılınca yükleniyor; aynı `stoklar/fiyatlar?ids=...` isteği sıraya alınarak tekrarı önlendi.
- **Ölçüm:** İlk yük JS 216,8 → **179,0 KB gzip**; entry 133,9 → **96,4 KB gzip**; ilk locale 95,3 → **18,6 KB gzip**; ilk yük JS+locale 312,1 → **197,6 KB gzip**; CSS 22,0 → **17,9 KB gzip**. `/giris` 117 kaynak/564 KB → **22 kaynak/422 KB**, 82 script → 10 JS asset.
- **Testler:** 407 dosya / **4253 Vitest testi**.

### Doğrulama
- `lint`, `i18n:strict`, `design:check`, `docs:check`, `build`, `bundle:check` temiz; Docker `frontend` healthy; canlı Playwright `/giris` + dashboard: eksik i18n anahtarı/konsol hatası yok, döviz kartı görünür.

## [2.1.0] - 2026-12-22 (Hızlı Satış manuel fiyat düzeltmesi + Anasayfa Döviz Kurları)

### Frontend
- **Hızlı Satış manuel fiyat:** `usePosSepet.fiyatDegistir(idx, deger)` eklendi; Türkçe virgül/nokta ve binlik ayırıcı parse edilir, geçersiz/negatif değer reddedilir, satır `fiyatManuel` işaretlenir ve `Manuel Fiyat` tipi oluşturulur. `sepeteEkle` async fiyat listesi/cari son fiyat zenginleştirmesi ve `sepeteCariFiyatUygula` manuel fiyatı ezmez; cari son fiyat bilgisi yine görünür. Preset fiyat tipi seçimi manuel bayrağı temizler; terazi kilidi korunur.
- **Fiyat girişi deneyimi:** `PosSepetPaneli` fiyat alanı 96px, `type=text` + `inputmode=decimal`, odakta seçim, Enter/change/blur commit, Esc eski değere dönüş, manuel rozeti/vurgu; mobil dokunmatikte 44px hedef. `HizliSatis` fiyat değişimini `usePosSepet`e bağlar.
- **Anasayfa Döviz Kurları:** Yeni `KokpitDovizKurlari` kartı USD, EUR, GBP ve Gram Altın için alış/satış, TCMB tarih/kaynak, bayat uyarısı, iskelet/boş/hata, ADMIN/MUHASEBE için TCMB yenileme ve `DovizCevirici` dialogu; masaüstü 4 kolon, mobil 2×2. `dovizStore` varsayılan kurları artık `bayat`/`yuklendi=false` olarak işaretler; Dashboard açılışta `yuklendi` bayrağına bakarak `/api/doviz/kurlar` isteğini her zaman yapar, böylece kart eski sabit varsayılanlar yerine güncel TCMB kurlarını gösterir.
- **Testler:** 405 dosya / **4245 Vitest testi** (yeni `KokpitDovizKurlari.spec.js`, `usePosSepet`/`PosSepetPaneli`/`Dashboard`/`dovizStore` testleri); Cypress `hizli-satis` 39/39 ve `dashboard` 20/20.

### Doğrulama
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `build`, `bundle:check` temiz (ilk yük JS 216,8 KB / CSS 22,0 KB); 405 dosya / **4245 Vitest testi** geçti.
- Backend: `mvn -B clean verify` — **2849 test**, 0 hata, 1 atlanmış; JaCoCo satır kapsamı %74,3.
- Cypress: `hizli-satis.cy.js` **39/39**, `dashboard.cy.js` **20/20**.
- Docker: `backend`/`frontend` **2.1.0** imajları derlendi, healthy; `/api/durum` → `{"durum":"UP","surum":"2.1.0"}`.
- Canlı Playwright (Docker 2.1.0): Anasayfa Döviz Kurları kartı API ile aynı güncel kurları gösteriyor (USD 51,37/51,47, EUR 54,96/55,06, GBP 65,51/65,85, GAU 4.606,30/4.657,76; bayat uyarısı yok); Yenile `POST /api/doviz/guncelle` 200 ve başarı toast'ı; Çevirici dialogu açılıyor; masaüstü 4 kolon / 390px mobil 2 kolon, yatay taşma yok. Hızlı Satış'ta `Demo Müşteri A` seçiliyken `123,45` manuel fiyat girildi; değer `123.45`, `Manuel Fiyat` tipi ve `Manuel` rozeti korunuyor, 390px'te input 96×44px ve görünür. Konsol/JS hatası yok.
- Lighthouse `/giris` (desktop): Accessibility **100**, Best Practices **100**, Agentic Browsing **100**, SEO 66 (`noindex`).

## [2.0.0] - 2026-12-21 (Sakin Kurumsal / Finans Ofisi görsel yenileme)

### Frontend
- **Yeni tema ve token dili:** Varsayılan tema açık; `#f5f7fa` zemin, beyaz yüzeyler, `#101828/#475467/#5b6b80` metin, `#e4e7ec` sınır, petrol aksan `#0f766e`. Koyu tema derin slate (`#0f172a/#162033/#1b2538`) olarak yenilendi. Glow, neon gradyan, hover zıplaması ve dialog blur kaldırıldı; düşük gölge + ince sınır + `12/16px` radius.
- **Tema altyapısı:** `useTheme` varsayılan `light`; `theme-color` senkronu (`#f5f7fa` / `#0f172a`); 6 sakin palet (okyanus, mor, gül, amber, petrol, camgöbeği; `SIRKET_PALETLERI[4]` petrol); `tema-erken.js`, `index.html` yükleme ekranı, PWA manifest ve `main.js` PrimeVue primary paleti petrol; `tailwind.config.cjs` brand hizalandı.
- **Kabuk ve ortak bileşenler:** Sidebar açık nötr yüzey + aktif öğede petrol yumuşak zemin/sol çizgi; `KpiKart`/`PanelKart` düz kart; `AppDataTable`/`AppDialog`/PrimeVue tablo, form, buton, tag, paginator stilleri token tabanlı; `PageHeader`, `Giris`, `GirisFormKarti` sakin açık tema; `grafikRenkleri` kurumsal düşük doygun palet.
- **Ekran cilası:** `IlkZiyaretIpuclari` ve ortak bilgi şeritleri nötr yüzey + mavi ikon (12+ sayfa); Dashboard sıfır önceki dönem satırını gizler; Cari/Fatura/Tahsilat/Ayarlar/Yönetici Kokpiti/POS ekranlarındaki mor/pembe/glow kalıntıları token'a çevrildi; koyu temada checkbox/radio/toggle kontrastı düzeltildi.
- **Doküman:** `docs/TASARIM-SISTEMI.md` "Sakin Kurumsal / Finans Ofisi" ilkeleri, token tablosu ve göç durumuyla yeniden yazıldı.
- **Testler:** 404 dosya / **4215 Vitest testi** (tema varsayılanı/theme-color/palet, grafik renkleri, sıfır önceki dönem karşılaştırması testleri); `design:check` borcu azaldı (hex 735→698, rgb 392→361, radius 490→481).

### Doğrulama
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `build`, `bundle:check` temiz (ilk yük JS 216,9 KB / CSS 22,0 KB); 404 dosya / **4215 Vitest testi** geçti. `design:check` borcu azaldı: hex 735→698, rgb 392→361, fontPxRem 1089→1088, radiusPx 490→481 (baseline artırılmadı).
- Backend: `mvn -B clean verify` — **2849 test**, 0 hata, 1 atlanmış; JaCoCo satır kapsamı %74,3.
- Cypress (etkilenen 6 spec): `login`, `dashboard`, `cari-hesaplar`, `fatura`, `tahsilat`, `hizli-satis` — **82/82 geçti**; seçici kırılımı yok.
- Docker: `backend`/`frontend` **2.0.0** imajları healthy; `/api/durum` → `{"surum":"2.0.0"}`.
- Canlı Playwright (Docker 2.0.0): taze oturumda `data-theme="light"`, `theme-color=#f5f7fa`, gövde zemini `rgb(245,247,250)`, sidebar beyaz, aktif menü petrol tonu; Dashboard/Cari/Ayarlar açık temada taşmasız ve konsol/JS hatası yok; Gemini ayarı korunuyor. Faz 2 görsel turunda Dashboard/Cari/Faturalar/Tahsilat/Hızlı Satış/Ayarlar/Yönetici Kokpiti/Giriş açık, Dashboard/Cari/POS koyu ve 4 ekran 390 px mobil açık temada doğrulandı; mobilde sayfa seviyesinde yatay taşma yok.
- Lighthouse `/giris` (desktop): Accessibility **100**, Best Practices **100**, Agentic Browsing **100**, SEO 66 (özel uygulama `noindex`).

## [1.50.0] - 2026-12-21 (Kullanılabilirlik ve görsel cila paketi)

### Frontend
- **Cari listesi:** `Musteri`/`Tedarikci`/`Her Ikisi` artık `Müşteri`/`Tedarikçi`/`Her İkisi` gösteriliyor; 0 gün vade `Peşin`. Tablo sticky başlık + seçili cariler için net bakiye toplamı (`cari-secili-toplam`).
- **Ayarlar → Entegrasyonlar:** AI formu tek kolon/tam genişlik, sağlayıcıya özel API key placeholder’ı, hiyerarşik buton düzeni, kalıcı bağlantı testi sonucu (`ai-test-sonuc`), sağlayıcı API anahtarı yardım bağlantısı; giriş metni güncellendi.
- **Sidebar/ikon netliği:** `Tekrarlayan Fatura` kısaltması; Faturalar/Cari/Tahsilat ikonlarına title/aria; iptal fatura satırları soluk; tekrar eden filtre kontrolleri sadeleştirildi.
- **Hızlı Satış:** Ürün kartlarında barkod gizlendi, başlık 2 satır clamp, eşit kart yüksekliği, stok yok kartı pasif; son 5 müşteri çipleri (localStorage) ve barkod odağı; mevcut adet +/- kontrolleri doğrulandı.
- **Tahsilat/Cari 360:** Tahsilat filtreleri masaüstünde tek satır; Cari 360 aksiyon çubuğu sticky; Tahsilat tablosu sticky başlık + seçili toplam.
- **Dashboard/Yönetici Kokpiti:** Negatif nakit projeksiyonunda açıklayıcı not + Tahsilat Merkezi CTA’sı; AI değerlendirme/özet tek kartta, AI bütçe kartı ikincil konumda; KPI önceki dönem karşılaştırma satırı; aksan rengi kullanımı azaltıldı (nötr yüzeyler).
- **Mini özellikler:** Borçlu caride e-posta/WhatsApp hatırlatma (ortak `utils/whatsapp.js`); fatura satırından tek tık PDF; Fatura/Tahsilat seçili toplamları; Ctrl+K son sayfalar.
- **Testler:** 404 dosya / **4212 Vitest testi** (yeni: hatırlatma, hızlı PDF, seçili toplamlar, AI test/yardım, POS son müşteri, QuickSearch son sayfalar, dönem karşılaştırma).

### Doğrulama
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `build`, `bundle:check` temiz (ilk yük JS 216,9 KB / CSS 22,3 KB); 404 dosya / **4212 Vitest testi** geçti (coverage gate dahil).
- Backend: `mvn -B clean verify` — **2849 test**, 0 hata, 1 atlanmış; JaCoCo satır kapsamı %74,3.
- Cypress (etkilenen 7 spec): `cari-hesaplar` (5), `dashboard` (20), `fatura` (10), `tahsilat` (5), `hizli-satis` (38), `sepet-adet-kontrolleri` (2), `a11y-smoke` (9) — **89/89 geçti**. İlk koşuda yakalanan iki regresyon düzeltildi: KPI karşılaştırma `data-test` öneki Cypress kart sayımıyla çakışıyordu (`donem-karsilastirma-*` yapıldı); stok yok ürün kartı tıklaması uyarı toast’ını bastırıyordu (kart `sec` yayar, üst katman sepete eklemeden uyarı gösterir).
- Docker: `backend`/`frontend` **1.50.0** imajları healthy; `/api/durum` → `{"surum":"1.50.0"}`.
- Canlı Playwright: Dashboard nakit projeksiyon CTA’sı; ayarlar AI kartı (tam genişlik Google Gemini + Gemini 3.5 Flash Lite (Önerilen), sağlayıcı yardım bağlantısı, kalıcı bağlantı testi sonucu `Bağlantı başarılı — OK`); cari listesinde `Müşteri`/`Tedarikçi`/`Peşin`, sticky 360 aksiyon çubuğu ve borçlu cari menüsünde e-posta/WhatsApp hatırlatma; Faturalar’da iptal satırı, hızlı PDF butonu ve seçili toplam; Tahsilat’ta tek satır filtre ve seçili toplam; Hızlı Satış’ta kartlarda 13 haneli barkod görünmüyor; Ctrl+K “Son sayfalar”; Yönetici Kokpiti’nde AI değerlendirme/özet birleşik ve AI bütçe kartı sonda; konsol/JS hatası yok.
- Lighthouse `/giris` (desktop): Accessibility **100**, Best Practices **100**, Agentic Browsing **100**, SEO 66 (özel uygulama `noindex`).

## [1.49.5] - 2026-12-20 (Cari aksiyonları, Gemini model düzeltmesi, Entegrasyonlar/Güncelleme düzeni)

### Backend
- **Gemini model düzeltmesi:** Google, yeni API anahtarları için `gemini-2.5-flash`, `gemini-2.5-flash-lite`, `gemini-2.5-pro`, `gemini-2.0-flash`, `gemini-1.5-*` modellerini 404 ile kapatmıştı. `LlmClientService.normalizeGoogleModel` eski/boş modelleri `gemini-3.5-flash-lite` varsayılanına eşler; normal (generateContent), görüntü (vision) ve streaming çağrılarının üçü de bu yöntemi kullanır. `AiConfigService` okuma ve kayıtta Google modelini normalize eder; eski kayıtlı yapılandırmalar 404 almadan çalışır.
- **Testler:** `LlmClientServiceTest` normalizasyon eşlemeleri; `AiConfigServiceTest` eski Google modelinin okumada/kayıtta güncel modele çevrilmesi (toplam **2849 backend testi**).

### Frontend
- **Cari aksiyonları bakiye yönüne göre:** `CariListePaneli` ve `CariKart360Dialog` tek birincil buton: negatif bakiye → `Tahsilat Al`, pozitif → `Ödeme Yap`, sıfır → cari türüne göre (`Musteri` tahsilat, `Tedarikci` ödeme). 360 kartına `@odeme` olayı bağlandı; eylem menüsü açıklamaları netleştirildi.
- **Diyaloglar:** `TahsilatGirDialog` / `OdemeGirDialog` dinamik etki metinleri, sonuç yönü etiketi ve güvenli tutar ön doldurma (yalnız borçlu caride `|bakiye|`; pozitif/sıfır bakiyede boş).
- **Gemini modelleri:** Seçenekler `Gemini 3.5 Flash Lite (Önerilen)` / `Gemini 3.1 Flash Lite` / `Gemini 3 Flash (Preview)` olarak güncellendi; kayıtlı eski model listede yoksa ilk geçerli modele düşülür.
- **Hesap Ayarları:** Güncelleme (GitHub) kartı Sistem sekmesinden Entegrasyonlar sekmesine taşındı; boş Sistem sekmesi kaldırıldı (7 bölüm, `ayarlar.js`), `GitHub'daki son sürümü kontrol edin...` açıklaması silindi, Entegrasyonlar başlık/açıklaması güncellendi.
- **i18n/Stil:** Yeni etki/güncelleme/model anahtarları tr+en; token tabanlı `.etki-durum` stilleri; eski `guncellemeAciklama`/`sistemMetni` anahtarları kaldırıldı.
- **Testler:** `CariListePaneli`, `CariKart360Dialog`, `TahsilatGirDialog`, `OdemeGirDialog`, `HesapAyarlari` (yeni Gemini eski model testi dahil), `faz4-ia`; Cypress `cari-hesaplar` güncellendi (402 dosya / 4176 test).

### Doğrulama
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `build`, `bundle:check` temiz (ilk yük JS 216,3 KB / CSS 22,3 KB); 402 dosya / 4176 Vitest testi geçti (coverage gate dahil).
- Backend: `mvn -B clean verify` — 2849 test, 0 hata, 1 atlanmış; JaCoCo satır kapsamı %74,3.
- Cypress (etkilenen spec): `cari-hesaplar.cy.js` — 5/5 geçti (yeni aksiyon butonları, 360 kartı, sıfır bakiye).
- Docker: `backend`/`frontend` 1.49.5 imajları yeniden derlendi, ikisi de healthy; `/api/durum` → `{"surum":"1.49.5"}`.
- **Gemini canlı doğrulama:** Kullanıcının sağladığı API anahtarıyla Google'a doğrudan istek testinde eski `gemini-2.5-flash` 404, `gemini-3.5-flash-lite` / `gemini-3.1-flash-lite` / `gemini-3-flash-preview` 200 döndü. `/api/ai-config` kaydı eski model `gemini-2.5-flash` ile yapıldığında kayıt/okuma `gemini-3.5-flash-lite` olarak normalize edildi; `POST /api/ai-config/test` → `{success:true, message:"Baglanti basarili. Yanit: OK"}`. Ayarlar ekranı `Google Gemini` + `Gemini 3.5 Flash Lite (Önerilen)` gösteriyor; eski `gemini-2.5-flash` kaydı da ilk geçerli modele düşüyor.
- **Entegrasyonlar/ayarlar:** `Entegrasyonlar` sekmesinde Güncelleme kartı ve `GitHub'dan Güncelleme Al` butonu görünüyor; `GitHub'daki son sürümü kontrol edin` açıklaması DOM'da yok; `Sistem` sekmesi nav'da yok.
- **Cari aksiyonları canlı:** Anadolu Market (negatif) → `Tahsilat Al`; Demo Müşteri A (pozitif) → `Ödeme Yap`; Karadeniz Lojistik (0, Tedarikçi) → `Ödeme Yap`; 360 kartı pozitifte `Ödeme Yap`, negatifte `Tahsilat Al` gösteriyor. Tahsilat diyaloğu negatif caride "Bu tahsilat cari borcunu azaltır" + ön dolum/preview, Ödeme diyaloğu pozitif caride "Bu ödeme cari alacağını azaltır" gösteriyor; konsol hatası yok.
- Lighthouse `/giris` (desktop): Accessibility 100, Best Practices 100, SEO 66 (özel uygulama `noindex`).

## [1.49.4] - 2026-12-20 (Cari bakiye işaret kuralı ve firma merkezli etiketler)

### Backend
- **İşaret kuralı:** Negatif cari bakiye = cari bize borçlu (tahsil edilecek alacak), pozitif bakiye = biz cariye borçluyuz (ödenecek borç). `YoneticiKokpitService`, `DashboardService.ozetGetir` ve `SirketService.konsolideOzet` bu kurala göre düzeltildi.
- **Etki:** Yönetici Kokpiti `Piyasa Alacağı` / `Tedarikçi Borcu` değerleri ve nakit akışı projeksiyonu; `/dashboard/ozet` `Alacak` / `Borç` / `Net Cari` ve Excel özet satırları; Şirketler konsolide toplamları ve şirket net bakiyesi artık doğru yönde.
- **Testler:** `YoneticiKokpitServiceTest` ve `DashboardServiceTest` beklentileri düzeltildi; `SirketServiceTest` konsolide işaret regresyon testi ve `ExcelExportControllerTest` Alacak/Borç satır doğrulaması eklendi.

### Frontend
- **Cari Hesaplar:** `bizeAlacakli` / `bizeBorclu` anahtarları `tahsilEdilecek` / `odenecek` olarak netleştirildi; görünen etiketler `Tahsil Edilecek` (firma tahsil edecek) ve `Ödenecek` (firma ödeyecek). Filtre `value` değerleri (`alacak` / `borc`) API uyumu için korundu. `bakiyeNotr` eklendi.
- **Cari listesi rozetleri:** Üç durumlu `bakiyeDurumu`: pozitif `bakiye-rozet--odenecek` (kırmızı, yukarı ok, `Ödenecek`), negatif `bakiye-rozet--tahsil` (yeşil, aşağı-sol ok, `Tahsil Edilecek`), sıfır `bakiye-rozet--notr` (nötr, ikonsuz, `Bakiye yok`). Masaüstü tablo ve mobil kart aynı kuralı paylaşır; ham renk eklenmedi.
- **Testler:** `CariListePaneli.spec.js` (masaüstü slot render + sıfır bakiye), `CariHesaplar-faz0.spec.js` ve `CariKpiBandi.spec.js` güncellendi (402 dosya / 4167 test).

### Doğrulama
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `build`, `bundle:check` temiz (ilk yük JS 216,4 KB / CSS 22,3 KB); 402 dosya / 4167 Vitest testi geçti.
- Backend: `mvn -B clean verify` — 2846 test, 0 hata, 1 atlanmış; JaCoCo satır kapsamı %74,3.
- Cypress (etkilenen spec'ler): `cari-hesaplar.cy.js` (5), `dashboard.cy.js` (20), `raporlar-drilldown.cy.js` (2) — 27/27 geçti; eski `.bakiye-rozet.borc/.alacak` seçicisi yeni sınıflara güncellendi.
- Docker: `backend`/`frontend` 1.49.4 imajları yeniden derlendi, ikisi de healthy; `/api/durum` → `{"surum":"1.49.4"}`.
- Canlı Playwright + API: Dashboard `Alacak 14.400,00 ₺` / `Verecek 1.021.290,50 ₺`; Cari Hesaplar KPI aynı değerler, pozitif `bakiye-rozet--odenecek` (`Ödenecek`), negatif `bakiye-rozet--tahsil` (`Tahsil Edilecek`), sıfır `bakiye-rozet--notr` (`Bakiye yok`, ikonsuz); `Tahsil Edilecek` filtresi yalnız negatif bakiyeleri listeliyor. Yönetici Kokpiti `Piyasa Alacağı 14.400,00 ₺` / `Tedarikçi Borcu 1.021.290,50 ₺`. API: `/api/dashboard/ozet` `netCari = {alacak: 14400, borc: 1021290.5, deger: -1006890.5}`, `/api/yonetici-kokpit` `toplamAlacak=14400, toplamBorc=1021290.5`, `/api/sirketler/4/konsolide-ozet` `toplamAlacakBakiye=14400, toplamBorcBakiye=1021290.5, bakiye=-1006890.5`; konsol hata yok. Lighthouse `/giris` (desktop): Accessibility 100, Best Practices 100, SEO 66 (özel uygulama `noindex`).

## [1.49.3] - 2026-12-20 (Sol menü ikon yenileme + sidebar erişilebilirlik)

### Frontend
- **Navigasyon ikonları:** `navigasyon.js` içindeki çakışan/karışan ikonlar anlamlı ve benzersiz hale getirildi; 65 menü kaydının tamamı mevcut PrimeIcons setinden tek ikon kullanıyor. Yeni bağımlılık veya ikon paketi eklenmedi.
- **Sidebar erişilebilirlik:** Dekoratif menü ikonlarına `aria-hidden="true"` eklendi. Favori yıldızları tıklanabilir `<i>` yerine `type="button"`, `aria-label`, `aria-pressed` taşıyan buton oldu; `toggleFav` davranışı korundu. Satır yapısı `menu-satir` ile düzenlenerek favori butonu `<router-link>` dışına alındı (geçerli HTML, klavye erişimi).
- **Stil:** İkon hizalama ve favori butonu için minimal token tabanlı CSS; hover/focus-visible görünürlüğü eklendi, ham renk eklenmedi (`design:check` temiz).
- **i18n:** `nav.favoriEkle` / `nav.favoridenCikar` tr+en eklendi.
- **Testler:** `navigasyon-registry.spec.js` ikon formatı, PrimeIcons varlığı, benzersizlik ve eşleme testleri; `AppSidebar.spec.js` erişilebilirlik ve geçerli yapı testleri (402 dosya / 4164 test).

### Doğrulama
- Frontend: `lint`, `i18n:strict`, `design:check`, `docs:check`, `build`, `bundle:check` temiz; 402 dosya / 4164 Vitest testi geçti (coverage gate dahil).
- Cypress: `navigation`, `a11y-smoke`, `dashboard`, `mobil-dokunma-hedefleri` spec'leri geçti.
- Backend: `mvn -B clean verify` — 2845 test, 0 hata, 1 atlanmış; JaCoCo satır kapsamı %74,2.
- Docker: `backend`/`frontend` 1.49.3 imajları yeniden derlendi, ikisi de healthy; `/api/durum` → `{"surum":"1.49.3"}`.
- Canlı Playwright: 65 menü kaydında 65 benzersiz ikon, 34 favori butonu router-link dışında, `aria-hidden` tam; favori tıklaması `aria-pressed`/localStorage güncelledi, yatay taşma yok. Lighthouse `/giris` (desktop): Accessibility 100, Best Practices 100, SEO 66 (özel uygulama `noindex`).

## [1.49.2] - 2026-12-20 (Yazdırma/PDF izolasyonu ve Hızlı Satış satır düzenleme düzeltmeleri)

### Frontend
- **Kök neden — global print CSS sızıntısı:** `HizliSatis.vue` içindeki unscoped `@media print { body * { visibility: hidden } }` bloğu, router'ın `/hizli-satis` rotasını boşta ön-yüklemesi (`routeOnYukle`) nedeniyle tüm sayfalara yükleniyor ve Fatura Detay, Dashboard, Yasal Metinler, Yönetici Kokpiti, Perakende Raporları gibi `window.print()` ekranlarını boş sayfaya çeviriyordu. Kural `body.pos-fis-yazdirma` sınıfına bağlandı; POS fiş önizlemesi yalnızca `<details>` açıkken yazdırılır, sayfadan çıkınca sınıf temizlenir.
- **Teklifler:** `:global(body *)` kaldırıldı; önizleme dialogu açıkken `body.teklif-yazdirma-acik` sınıfıyla yalnız mektup basılır. Dialog `78vh`/scroll sınırı ve sabit konumu print'te sıfırlanır, çok sayfalı teklif tam genişlikte basılır; kapanınca sınıf temizlenir. Sabit hex yerine `--print-bg`/`--print-text` token'ları kullanılır.
- **Fatura Tasarım Modalı:** PrimeVue Dialog body'ye teleport edildiği için scoped print seçicileri dialog kabuğuna ulaşmıyor; `#fatura-yazdirma-alani` absolute/fixed konumda kalıp faturayı 2 sayfada tekrarlıyor ve alttaki fatura listesini sızdırıyordu. `body.fatura-tasarim-acik` sınıfına bağlı unscoped print CSS ile `#app` gizlenir, mask/dialog/content normal akışa alınır; dinamik `@page` korunur ve fatura tek kez basılır.
- **FaturaDetay:** scoped `body :not(...)` kuralı `body[data-v-*]` olarak derlenip hiç eşleşmediği için `:global(body:not(.fatura-tasarim-acik) ...)` yapıldı; modal açıkken bu izolasyon devre dışı kalır.
- **Window.print ekranları:** `app.css` print bloğuna ortak `@page A4 10mm`, `.no-print` ve `.page-header-actions` gizleme eklendi. Dashboard filtre kontrolleri/hızlı işlemler/aksiyon butonları; Yönetici Kokpiti header aksiyonları/AI yenileme butonları ve grafik yükseklikleri (160/140px, rapor 3 sayfada); Perakende filtre/sekme gizlendi. Yasal Metinler ve Fatura Detay çıktıları doğrulandı.
- **Hızlı Satış satır düzenleme/geri alma:** Adet düzenlemek `miktarDegistir` içinde `geriAlSatir` kaydını `'sil'` modunda yazdığı için panel "Satır kaldırıldı" gösteriyor ve Geri Al aynı satırı kopyalıyordu; Enter sonrası blur/change ile aynı değerin tekrar commit edilmesi de geri al kaydını eziyordu. Geri alma modları `'sil' | 'miktar' | 'cogalt'` olarak ayrıldı; miktar değişikliği satırı yerinde eski haline döndürür, panel moda göre "Adet güncellendi"/"Satır çoğaltıldı"/"Satır kaldırıldı" gösterir. Aynı değer commit'i geri al kaydını ezmez; satır anahtarı `id + fiyatTipi` ile benzersizleştirildi.
- **Testler:** `yazdirma-kapsami.spec.js` global `body *` ve unscoped `body` print kuralını kaynak taramasıyla engeller; `FaturaTasarimModal` body sınıfı yaşam döngüsü ve `Teklifler` body sınıfı testleri eklendi. Hızlı Satış satır düzenleme/geri alma regresyon testleri eklendi (401 dosya / 4158 test).

### Doğrulama
- Backend `mvn -B clean verify`: **2845 test** (0 hata, 1 atlanmış), satır kapsamı **%74,2**, BUILD SUCCESS. Frontend: **4158 test** (401 dosya), lint/`i18n:strict`/`design:check`/`docs:check`/build/`bundle:check` temiz (ilk yük JS 216,2 KB / CSS 22,1 KB).
- Cypress: tam paket **35 spec / 262 test** 0 hata; Hızlı Satış düzeltmesi sonrası etkilenen **9 spec / 67 test** (sepet-adet-kontrolleri, hizli-satis 38/38, redteam-faz2/5, v149-ozellikler, pos-terazi, pos-sepet-park, pos-odeme-overlay, pos-offline-indexeddb) yeniden koşuldu ve geçti.
- Canlı doğrulama (Playwright print-to-PDF + tarayıcı): Fatura Detay 1 sayfa/dolu, Fatura Tasarım Modalı 1 sayfa/tek fatura/liste yok, Dashboard/Yasal/Yönetici/Perakende dolu, Yönetici Kokpiti 3 sayfa; Hızlı Satış adet düzenleme "Adet güncellendi" + Geri Al satırı kopyalamadan eski değere döndürüyor, silme geri alması satırı geri getiriyor. Backend PDF uçları `/api/rapor/fatura/312318` 148.760 byte ve `/api/raporlar/cari-ekstre/pdf` 145.429 byte `%PDF` döndü.
- Docker: backend/frontend **1.49.2** ile yeniden derlendi; ikisi de healthy, `/api/durum` **1.49.2**, Flyway V208 (yeni migration yok). Lighthouse `/giris` (desktop): Accessibility **100**, Best Practices **100** (özel uygulama noindex nedeniyle SEO 66).

## [1.49.1] - 2026-12-20 (Hata düzeltmeleri: banka mutabakatı, üretim maliyeti, eşzamanlı PDF, doğrulama)

### Backend
- **Banka mutabakatı veri doğruluğu:** Excel hesap özetlerinde tarih hücreleri ISO tarihe, sayısal hücreler ondalık kaybı olmadan metne çevrilir (`excelHucreMetni`); tutar ayrıştırıcı hem `1.234,56` hem `1234.56` biçimini doğru okur, para simgesi/boşlukları temizler. Geçerli satır yoksa yükleme sessizce 0 kayıt dönmez, anlamlı `BusinessException` verir.
- **Mutabakat eşleştirme kuralları:** Banka girişi (alacak) yalnız SATIŞ, banka çıkışı (borç) yalnız ALIŞ faturasıyla eşleştirilir; iki taraflı (borç+alacak) hareket reddedilir. Eşleşme için fatura `KESILDI`, kalanı > 0, `ODENDI`/`IPTAL` olmamalı ve cari hesabı bulunmalıdır. Bir fatura yalnız bir banka hareketiyle eşleşebilir; öneriler de yön ve uygunluk filtresinden geçer.
- **Otomatik eşleştirme muhasebeleşir:** `otomatikEslestir` artık manuel eşleştirmeyle aynı akışı kullanır; eşleşen hareket için cari `TAHSILAT`/`ODEME` hareketi yazılır, faturanın ödenen/kalan tutarı ve ödeme durumu güncellenir, hareket `kaynakTip=MUTABAKAT` ile izlenir. Aynı faturaya ikinci hareket bağlanamaz; önceden eşleşmiş faturalar atlanır.
- **Üretim maliyeti:** Tamamlanan üretim emrinde işçilik maliyeti de mamulün stok birim maliyetine (`hammadde + işçilik`) yansıtılır; emir `toplamMaliyet`i ile stok maliyeti çelişmez. Negatif işçilik reddedilir; reçete/kalem fire oranları 0-100 aralığında doğrulanır (kayıt, güncelleme ve tamamlama).
- **Eşzamanlı PDF güvenliği:** `PdfRaporService` içindeki paylaşımlı `DecimalFormat` iş parçacığı başına örneğe (`ThreadLocal`) taşındı; paralel fatura PDF üretiminde tutar biçimi bozulmaz.
- **POS kampanya kuralı:** `minTutar`/`minAdet`/`maksimumIndirim` için yuvarlama sonuçları artık gerçekten alana yazılır (immutable `BigDecimal.setScale` sonucu atılmıyordu).
- **Yetki/doğrulama:** Tahsilatta POS terminalinin aktif şirkete ait olduğu doğrulanır; taksit planında `cariId` yoksa teknik 500 yerine anlamlı iş kuralı hatası döner.
- **Testler:** `BankaMutabakatServiceTest` (14), `UretimServiceTest` (32), `TaksitServiceTest` (30), `PosKampanyaServiceTest` (9), `TahsilatServiceTest` (25), `PdfRaporServiceTest` (9) güncellendi/genişletildi.

### Frontend
- **Banka Mutabakat ekranı:** Eşleştirme listesi yalnız `KESILDI`, kalanı > 0 ve `ODENDI`/`IPTAL` olmayan faturalarla doldurulur; fatura listesi 500 kayda kadar sayfalı çekilir (önceki 50 kayıt sınırı ve uygun olmayan fatura seçenekleri kaldırıldı).

### Doğrulama
- Backend: `mvn -B clean verify` **2845 test** (0 hata, 1 atlanmış), JaCoCo satır kapsamı **%74,2**, BUILD SUCCESS.
- Frontend: **4149 test** (400 dosya); lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` (ilk yük JS 216,3 KB / CSS 22,1 KB) temiz.
- Cypress: tam paket **35 spec / 262 test** (0 hata, retries dahil); `a11y-smoke` 9/9, `v149-ozellikler` 3/3, `hizli-satis` 38/38 dahil.
- Docker: imajlar 1.49.1 ile yeniden derlendi; `raspel-backend` ve `raspel-frontend` healthy; Flyway **V208** (yeni migration yok); `/api/durum` → **1.49.1**; admin oturumu + `/api/kullanicilar/ben`, `/api/dashboard/ozet`, `/api/faturalar`, `/api/bankalar`, `/api/bankalar/1/mutabakat`, `/api/uretim/emirler`, `/api/raporlar/kdv-beyanname`, `/api/raporlar/karlilik-analizi`, `/api/pos-kampanyalar/ayarlar` 200; frontend `/` ve `/banka-mutabakat` 200 (`index-p0t8Jq5S.js`); canlı veri oluşturulmadı.
- Lighthouse (desktop, `/giris`): Accessibility **100**, Best Practices **100**, SEO **100**.

## [1.49.0] - 2026-12-20 (Satış & Hızlı Satış paketi: karma ödeme, kalıcı park/favori, POS içi iade/değişim, Satış yetenek eşitlemesi)

### Backend
- **V208 migration:** `fatura.fatura_odeme` tender satırları (`id`, `fatura_id` FK cascade, `sirket_id`, `sira` tekil, `odeme_yontemi`, `tutar`, `kasa_id`, `banka_id`, `pos_terminali_id`, `pos_ad`, `taksit_*`, `komisyon_tutar`, `valor_tarihi`, `aciklama`); `(fatura_id)` ve `(sirket_id, odeme_yontemi)` indeksleri.
- **Karma/parçalı ödeme:** `FaturaOdeme` entity/repository/DTO, `OdemeTenderHesaplayici` (yöntem doğrulaması, en fazla bir `VERESIYE` + yalnız cari seçiliyken, satır toplamı ödenecek tutara eşit; `KARMA` yöntemi, `ODENDI`/`KISMI_ODENDI`/`ODENMEDI`, `odenenTutar` = nakit/kart/havale/taksit + değişim kredisi, `kalanTutar` = veresiye). `FaturaService.faturaOlustur`/`faturaGuncelle` `odemeler[]` kabul eder; `FaturaDTO` yanıtları `odemeler` listesini döner (sayfalı listede toplu sorgu).
- **Tahsilat muhasebesi:** Tender başına kasa/banka hareketi (`NAKIT` kasa, `HAVALE` banka, `POS` terminaline bağlı `KART`/`TAKSIT` gün sonu bekler), tender başına POS komisyonu, iptal/geri almada hesap bazlı ters kayıt ve tender bazlı idempotent yeniden kayıt; veresiye kısmı cari alacak olarak kalır; kredi limiti kontrolü veresiye tutarı üzerinden yapılır.
- **Testler:** `OdemeTenderHesaplayiciTest` (9), `FaturaServiceTest` karma ödeme senaryoları (nakit+veresiye, nakit+POS kart komisyon, cari zorunluluğu, toplam uyuşmazlığı, geçersiz yöntem, yalnız veresiye).

### Frontend
- **Ortak ödeme katmanı:** `useOdemeTenderlari` (tender ekle/güncelle/sil, kalan aktarma, özet + `FaturaDTO.odemeler` dönüşümü) ve `OdemeTenderListesi` bileşeni; `usePosOdeme` tender listesi boşken eski tek yöntem akışını aynen korur.
- **Hızlı Satış (POS):** ödeme overlay'inde "Karma ödeme" ile tender ekleme/silme, kalanı satıra aktarma, nakit tender için para üstü; sepet parkları IndexedDB'de kalıcı (`sepet_parklari`); favori ürün tuşları (`favoriler` deposu, `PosFavoriGrid`, ürün kartında yıldız, `Alt+1..9`); F7 günlük satış listesinde fiş no/müşteri/ürün araması ve satır bazlı "İade/Değişim" ile `PosIadeDegisimDialog` (kalem/miktar seçimi, neden kodu, `SATIS`/`DEGISIM` iadesi oluşturup `TAMAMLANDI` yapar; değişimde cari seçiliyse açık kredi otomatik yüklenir).
- **Satış (B2B) ekranı:** üstte barkod/ürün arama kutusu (barkod ucu + öneri listesi, Enter ile satıra ekleme), paylaşılan çoklu ödeme tender listesi (`NAKIT`/`KART`/`HAVALE`/`VERESIYE`), `TAKSIT` (kurum/sayı/tutar) ve vade tarihi, kampanya/kupon/hediye çeki/sadakat puanı/değişim kredisi ortak motoru (`usePosKampanya` + manuel indirim + `PosYoneticiOnayDialog`), otomatik yerel taslak (localStorage, geri yükle/sil bandı) ve "Taslak Kaydet" (`TASLAK` fatura).
- **i18n:** `hizliSatis.*` ve `satis.*` yeni anahtarlar tr+en.

### Doğrulama
- Backend: `mvn -B clean verify` **2844 test** (0 hata, 1 atlanmış), JaCoCo kapıları dahil BUILD SUCCESS.
- Frontend: **4149 test** (400 dosya); lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` (ilk yük JS 216.2 KB / CSS 22.1 KB) temiz.
- Cypress: `v149-ozellikler` 3/3 (karma ödeme payload, kalıcı park/favori + `Alt+1`, Satış barkod + `TASLAK`); regresyon: `hizli-satis` 38/38, `pos-kampanya` 9/9, `pos-offline-indexeddb` 2/2, `pos-odeme-overlay` 5/5, `pos-sepet-park` 2/2, `satislar` 5/5, `iade-sadakat` 4/4.
- Docker: imajlar 1.49.0 ile yeniden derlendi; Flyway **V208** uygulandı (`fatura.fatura_odeme` + 3 indeks); `/api/durum` → **1.49.0**; canlıda `/api/kullanicilar/ben`, `/api/faturalar`, `/api/pos-kampanyalar/ayarlar` 200, frontend `/` 200 (`index-wGA5VNXz.js`); canlı veri oluşturulmadı.
- Lighthouse (desktop): `/hizli-satis` Accessibility **100**, Best Practices **100**, SEO **100**; `/satislar` Accessibility **100**, Best Practices **100**, SEO **100**.

## [1.48.0] - 2026-12-20 (Demirbaş & amortisman, şube kapsamlı dashboard/raporlar, maliyet veri kalitesi)

### Backend
- **V207 migration:** `muhasebe.demirbas` (varlık kartı; şube, kod, maliyet, faydalı ömür, yöntem, kıst, kalıntı değer, birikmiş amortisman, net defter değeri, durum, çıkış alanları) + `muhasebe.demirbas_amortisman` (aylık kayıt; `(demirbas_id, yil, ay)` tekil, fiş bağlantısı) ve `finans.masraf.sube_id` + indeksleri.
- **Demirbaş & amortisman modülü:** `AmortismanHesaplayici` (normal, azalan bakiyeler, kıst; kalıntı değer koruması; son yıl kapanışı), `DemirbasService` + `DemirbasController` (`/api/demirbaslar/**`): CRUD, sayfalı/aramalı liste, KPI özeti, plan önizleme, idempotent dönem amortismanı işleme, satış/ıskarta çıkışı, Excel dışa aktarım, ay sonu zamanlanmış iş. `ADMIN`/`MUHASEBE` rolü ve şube kapsamı uygulanır.
- **Otomatik muhasebe fişleri:** `OtomatikMuhasebeService` demirbaş alışı (Borç 255 / Alacak 320), amortisman (Borç 770 / Alacak 257; demirbaş + dönem bazında idempotent) ve satış/ıskarta (Borç 257 + 100 + 689 / Alacak 255 + 679) fişleri; iptalde kaynak fiş iptali.
- **Şube kapsamlı dashboard ve raporlar:** `SubeKapsamYardimcisi` (istek kapsamlı ThreadLocal + `@subeKapsam.kisitliMi()` cache koşulu) ve `JwtAuthFilter` entegrasyonu; kısıtlı kullanıcılar için eski `/api/dashboard/**` ve `/api/raporlar/**` 403'ü kaldırıldı; dashboard uçları (özet, grafikler, vadeler, görevler, akış, içgörüler, kâr analizi, kokpit) ve RaporController/rapor servisleri şube belgeleriyle sınırlandı. Şirket geneli cari/banka bakiye toplamları gizlenir; kısıtlı istekler şirket geneli dashboard/kokpit cache'ini okumaz/yazmaz; yetkisiz `X-Sube-Id` 403 döner.
- **Maliyet veri kalitesi:** `KarlilikAnalizDTO.Ozet`, `KarlilikDetayDTO`, `Gorunum360DTO.StokKar` ve `RaporDTO.CariKarlilikDTO` yanıtlarına `maliyetsizKalem` eklendi; maliyeti/ortalama maliyeti bulunamayan satış kalemleri sayılır.
- **Testler:** `AmortismanHesaplayiciTest` (5), `DemirbasServiceTest` (11), `DemirbasMuhasebeTest` (4), `SubeKapsamliRaporTest` (4), `JwtAuthFilterKapsamTest` (3).

### Frontend
- **Demirbaş ekranı (`/demirbaslar`):** KPI kartları (toplam/aktif varlık, toplam maliyet, birikmiş amortisman, net defter değeri, bu yıl gider), arama/durum filtresi, token-only tablo, yeni/düzenle diyaloğu, detayda plan önizleme + işlenmiş amortismanlar, satış/iskarta çıkışı, dönem amortismanı işleme ve Excel indirme; `ADMIN`/`MUHASEBE` rolleri.
- **Şube kapsamı rozeti:** Dashboard ve Raporlar ekranlarında kısıtlı kullanıcı için "Şube kapsamı: <şube>" bilgi rozeti.
- **Maliyet verisi uyarıları:** Gorunumler360, KarlilikAnalizi, Raporlar (cari kârlılık) ve Yönetici Kokpiti'nde "Maliyet verisi eksik" rozeti ve özet uyarısı.
- **API/nav/router/i18n:** `demirbasAPI` (finans modülü), `/demirbaslar` navigasyon+route, `demirbas.*`, `raporlar.subeKapsamiBilgi`, `raporlar/karlilik/gorunum360.maliyetVerisi*` tr/en anahtarları; navigasyon registry test sayıları güncellendi.
- **Testler:** `Demirbaslar.spec.js` (5), `KarlilikAnalizi.spec.js`, Gorunumler360/YoneticiKokpiti maliyet uyarı testleri, Cypress `v148-ozellikler.cy.js`, `a11y-smoke` `/demirbaslar` eklendi.

### Doğrulama
- Backend: `mvn -B clean verify` **2829 test** (0 hata, 1 atlanmış), JaCoCo kapıları dahil BUILD SUCCESS.
- Frontend: **4149 test** (393 dosya); lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` (ilk yük JS 216.0 KB / CSS 22.1 KB) temiz.
- Cypress: `v148-ozellikler` 2/2 ve a11y smoke 9/9 dahil regresyon (navigation 15/15, sube-kapsami 1/1); Docker imajları 1.48.0 ile yeniden derlendi, Flyway **V207** uygulandı (`demirbas`, `demirbas_amortisman`, `masraf.sube_id`), `/api/durum` → **1.48.0**; canlıda `/api/dashboard/ozet`, `/api/dashboard/grafikler`, `/api/dashboard/kokpit`, `/api/demirbaslar{,/ozet}`, `/api/raporlar/{kdv,yaslandirma,karlilik-analizi,cari-karlilik,stok-kar-360}` 200 döndü; Lighthouse `/demirbaslar` (desktop): Accessibility **100**, Best Practices **100**, SEO **100**.

## [1.47.0] - 2026-12-19 (İP6 şube transferi + tedarikçi sipariş önerisi, İP7 perakende rapor paketi + hızlı kazanımlar)

### Backend
- **V206 migration:** `sube.sube_transfer` (çok kalemli şube/depo transferi başlığı; `TASLAK → ONAYLANDI → SEVK_EDILDI → KISMI_TESLIM/TESLIM_ALINDI`, `REDDEDILDI`, `IPTAL`) ve `sube.sube_transfer_kalem` (istenen/sevk/teslim/fire miktarları, seri/lot/SKT, transfer/kalem indeksleri); `Sistem Durumu` hata mesajı maskeleme ve hata günlüğünde ham SQL saklamama (`HataMesajiMaskeleyici`).
- **Çok kalemli şube transferi:** `SubeTransferService` + `SubeTransferController` (`/api/sube-transferler`): kaynak/hedef depo ve şube doğrulaması (tenant + `SubeErisimService` kapsamı), kaynak depo stok yeterlilik kontrolü, tekil stok doğrulaması, ADMIN onay/red (gerekçe zorunlu), kısmi sevk, barkod/kodla kabul, kısmi teslim + fire/fark kaydı; sevk edilen miktar kaynak depodan düşülür ve kabul edilene kadar transit stok olarak izlenir (`GET /transit`); tüm işlemler kilitli transfer satırı ve kapsam kontrolü ile yapılır.
- **Tedarikçi bazlı otomatik sipariş önerisi:** `TedarikSiparisOneriService` + `TedarikSiparisOneriController` (`/api/tedarik-siparis-onerileri`): son N gün `CIKIS` tüketim hızı, min stok, tedarik süresi, emniyet günü, açık satınalma siparişleri (mükerrer engeli) ve tedarikçi gruplamasıyla öneri; tedarikçisi atanmamış grupta uyarı; `POST /taslak` seçilen gruptan `TASLAK` satınalma siparişi oluşturur.
- **İP7 perakende rapor paketi:** `PerakendeRaporService` + `PerakendeRaporController` (`/api/raporlar/perakende`): Z raporu (vardiya, nakit/kart/veresiye/diğer, iade, iptal, kasa farkı), şube performansı (ciro, sepet, COGS/maliyet, brüt kâr, marj, iade, iptal), stok devir hızı + hasar oranı, kampanya-sadakat ROI (indirim, hediye çeki, puan, değişim kredisi, net etki), kasiyer performansı (vardiya, ciro, sepet, kasa farkı, iptal). Tüm raporlar `SubeErisimService.Kapsam` uygular; `JwtAuthFilter` yalnız `/api/raporlar/perakende` uçlarını şube kısıtlı kullanıcılara açar, eski şirket geneli uçlar 403 kalır.
- **Testler:** `SubeTransferServiceTest`, `TedarikSiparisOneriServiceTest`, `PerakendeRaporServiceTest`, `HataMesajiMaskeleyiciTest`, `SistemDurumServiceTest` (hata maskeleme).

### Frontend
- **Şube Transferleri ekranı (`/sube-transferleri`):** KPI’lar, arama/durum filtresi, çok kalemli yeni transfer formu (kaynak/hedef depo, ürün/miktar/seri/lot/SKT), detay diyaloğunda onay/red/iptal, kısmi sevk ve teslim/fire girişi; barkod/kod okutarak kabul satırı eşleştirme; yolda (transit) özet.
- **Sipariş Önerileri sekmesi (`Satinalma`):** gün/tedarik süresi/emniyet günü parametreleri, tedarikçi grupları, ürün seçimi, “Tedarikçi ata” uyarısı ve tek tıkla taslak sipariş oluşturma.
- **Perakende Raporları ekranı (`/perakende-raporlari`):** tarih aralığı, Z raporu / şube performansı / stok devir / kampanya-sadakat / kasiyer performansı sekmeleri; yazdırma.
- **Hızlı kazanımlar:** `SistemDurumu` ham SQL/exception maskeleme, bileşen adlarını tekilleştirme/çevirme (`Canlılık`, `Hazırlık`, `SSL Sertifikası`), uptime `1 sa 6 dk` biçimi; `Yönetici Kokpiti` hedef yokken “Hedef belirlenmedi” durumu ve AI özeti; `AiKullanimKarti` (günlük sorgu, aylık maliyet/bütçe, kalan bütçe, limit/uyarı); `CariHesaplar` → “Değişim Kredileri” geçmiş/mahsup diyaloğu.
- **i18n:** `subeTransfer.*`, `tedarikOneri.*`, `perakendeRapor.*`, `sistemDurum.*`, `yoneticiKokpiti.*`, `aiKullanim.*`, `degisimKredi.*` ve nav anahtarları tr+en.
- **Testler:** `PerakendeRaporlari.spec.js`, `SubeTransferleri.spec.js`, `TedarikSiparisOneriPaneli.spec.js`, `AiKullanimKarti.spec.js`, `DegisimKrediDialog.spec.js`, `YoneticiKokpiti.spec.js` (hedefsiz durum), navigasyon registry sayıları; Cypress `v147-ozellikler.cy.js`.

### Doğrulama
- Backend: `mvn -B clean verify` **2802 test** (0 hata, 1 atlanmış), JaCoCo kapıları dahil BUILD SUCCESS.
- Frontend: **4083 test** (391 dosya); lint, `i18n:strict`, `design:check`, `docs:check`, build, `bundle:check` temiz.
- Docker imajları 1.47.0 ile yeniden derlendi (backend/frontend healthy); Flyway **V206** uygulandı (`sube_transfer`, `sube_transfer_kalem`), `/api/durum` → **1.47.0**. Canlıda `/api/raporlar/perakende/{z-raporu,sube-performansi,stok-devir,kampanya-sadakat,kasiyer-performansi}`, `/api/tedarik-siparis-onerileri`, `/api/sube-transferler{,/transit}`, `/api/ai/kullanim` 200 döndü; `Sistem Durumu` ham SQL göstermeden maskelendi, bileşenler tekilleşti/çevrildi; `Yönetici Kokpiti` AI kullanım kartı ve hedefsiz durum, `Satınalma → Sipariş Önerileri`, `/perakende-raporlari`, `/sube-transferleri` canlıda doğrulandı.
- Cypress: `v147-ozellikler` 2/2, regresyon `a11y-smoke` 8/8, `navigation` 15/15, `sube-kapsami` 1/1; Lighthouse (`/perakende-raporlari`, desktop): Accessibility **100**, Best Practices **100**, SEO **100**.

## [1.46.0] - 2026-12-19 (Backlog paketi — Sadakat ekstresi, segmentli kampanya, değişim kredisi, AI maliyet kontrolü, nakit senaryosu, tatbikat, güvenlik başlıkları)

### Backend
- **V205 migration:** `ticaret.sadakat_hareket` (puan defteri: `KAZANIM/KULLANIM/IADE/DUZELTME/ACILIS`), `ticaret.degisim_kredi` (tamamlanan `DEGISIM` iadelerinden doğan müşteri kredisi), `fatura.fatura.degisim_kredi_id/degisim_kredi_tutari`, `ticaret.pos_kampanya.hedef_segment`, `sistem.ai_kullanim` (AI maliyet/kullanım defteri) tablo ve kolonları; mevcut puan bakiyeleri için açılış (`ACILIS`) hareketi backfill'i.
- **Sadakat defteri + ekstre:** `SadakatService` her puan değişimini aynı transaction'da `sadakat_hareket` satırına yazar (fatura oluşturma/iptal/geri alma, iade düzeltmeleri); `GET /api/sadakat/ekstre/{cariHesapId}` sayfalı hareket listesi, güncel puan, toplam kazanım/kullanım ve tarih filtresi döndürür.
- **Değişim kredisi:** `DegisimKrediService` + `GET /api/degisim-kredileri` uçları (liste, cari bazlı açık kredi, iptal). Tamamlanan `DEGISIM` iadesi kredi kaydı oluşturur; iade iptali kullanılmamış krediyi kapatır, kısmen kullanılmış kredi iptalini reddeder.
- **POS'ta otomatik mahsup:** `FaturaService` satışta cariye ait açık krediyi puan indirimi sonrası ödenecek toplamı aşmayacak şekilde otomatik mahsup eder (`degisimKrediId`), faturada `degisim_kredi_id/degisim_kredi_tutari` saklar; nakit/kart tahsilatı krediden arındırılmış `nakitOdenen` üzerinden hesaplanır. Fatura iptali/geri alma kullanılan krediyi geri yükler.
- **Müşteri segmentli kampanyalar:** `MusteriSegmentService` deterministik segmentler (`YENI_MUSTERI`, `SADIK_MUSTERI`, `BORCLU_MUSTERI`, `PUANLI_MUSTERI`, `TUM_MUSTERILER`); `PosKampanya.hedefSegment`, doğrulama, motor filtreleme ve hesaplama isteğine `cariHesapId` eklendi. Geçersiz segment 400 döner.
- **AI maliyet/kontrol katmanı:** `AiMaliyetKontrolService` şirket bazlı günlük sorgu limiti (varsayılan 50), aylık tahmini maliyet bütçesi (50 TL) ve 1000 token başına 0.001 TL maliyet hesabı; aşımda LLM çağrılmadan kural tabanlı yanıt döner. `SohbetService.aiSorgula/aiSorgulaStream` kullanım kaydı + `kaynak` (`LLM`/`KURAL`) + `tahminiMaliyet` + `maliyetUyarisi` döndürür. Yeni uçlar: `GET /api/ai/kullanim`, `POST /api/ai/nakit-akisi-senaryosu`.
- **AI nakit akışı senaryosu:** `NakitAkisiSenaryoService` satış değişimi, tahsilat oranı/vadesi, ödeme ertelemesi, ek aylık gider ve tek seferlik yatırımı deterministik günlük nakit projeksiyonuna çevirir; LLM yalnızca hesaplanan sayıları yorumlar. Yeni property'ler: `app.ai.gunluk-sorgu-limiti`, `app.ai.aylik-maliyet-butcesi`, `app.ai.token-maliyet-tl`.
- **Yedek tatbikatı:** `POST /api/backups/tatbikat` (opsiyonel `filename`) gzip bütünlüğünü ve SQL dökümü içeriğini canlı DB'ye dokunmadan doğrular; `raspel_yedek_tatbikat_son` gauge'ı ve `TATBIKAT` işlem sayacı yayınlanır. `scripts/disaster-recovery-test.ps1` gerçek felaket kurtarma tatbikatı başarıyla çalıştırıldı; rapor `docs/YEDEK-GERI-YUKLEME-TATBIKATI.md`.
- **Güvenlik başlıkları:** `SecurityConfig` API yanıtlarına CSP (`default-src 'none'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'`), COOP/CORP, Permissions-Policy, Referrer-Policy, nosniff ve `X-Permitted-Cross-Domain-Policies` ekler; `SecurityConfigTest` ile doğrulanır. Frontend `security-headers.conf` harici Google Fonts kaynaklarından arındırıldı, `worker-src`/`manifest-src` eklendi, `X-XSS-Protection: 0` yapıldı.
- **Monitoring:** `config/prometheus/alert.rules.yml` yeni 5 alarm (`BackupRestoreDrillFailed`, `BackupRestoreDrillStale`, `AiQueryFailureSpike`, `AiBudgetUsageHigh`, `AiBudgetUsageCritical`; toplam 37 kural, `promtool` SUCCESS); Grafana sistem panosuna 4 yeni panel.
- **Testler:** `SadakatServiceTest`, `DegisimKrediServiceTest`, `MusteriSegmentServiceTest`, `AiMaliyetKontrolServiceTest`, `NakitAkisiSenaryoServiceTest`, `PosKampanyaMotoruServiceTest` segment testleri, `BackupServiceTest`/`BackupControllerTest` tatbikat testleri, `SohbetServiceTest` maliyet/limit testleri, `SecurityConfigTest` başlık testi.

### Frontend
- **Puan ekstresi:** `SadakatEkstreDialog` (tarih filtresi, sayfalama, tür etiketleri, toplam kartları) ve `CariHesaplar` işlem menüsünde “Puan Ekstresi”.
- **Segmentli kampanya:** `PosKampanyaFormDialog` hedef segment seçici, `PosKampanyalar` segment kolonu.
- **POS değişim kredisi:** `usePosOdeme` `tercihler.degisimKredisi` ile puan sonrası kalan tutara otomatik mahsup (genel toplam net); `HizliSatis` açık kredi yükleme, sepet özetinde kredi bilgisi, payload'da `degisimKrediId`, çevrimdışı kuyrukta kredi kullanımı engeli.
- **AI nakit senaryosu UI:** `RaporNakitAkisi` içinde senaryo giriş formu, hesaplama, özet kartları, uyarılar ve AI yorum/maliyet uyarısı paneli.
- **AI maliyet uyarısı:** `Sohbet` yanıtlarında `maliyetUyarisi` bilgilendirmesi.
- **Yedek tatbikatı UI:** `Yedekler` kartında “Geri Yükleme Tatbikatı” düğmesi ve sonuç mesajı.
- **Testler:** `usePosOdemeDegisimKredi.spec.js`, `SadakatEkstreDialog.spec.js`, `RaporNakitAkisi.spec.js`, Cypress `backlog-ozellikler.cy.js`; `CariHesaplar` spec mock'ları `sadakatAPI` ile güncellendi.

### Doğrulama
- Backend: `mvn -B test` **2780 test** (0 hata, 1 atlanmış) + `mvn -B clean verify` BUILD SUCCESS.
- Frontend: **4054 test** (386 dosya), lint / i18n:strict / design:check / docs:check / build / bundle:check temiz (ilk yük JS 215.5 KB, CSS 21.9 KB).
- Cypress: `backlog-ozellikler` 1/1, `pos-kampanya` 9/9, `iade-sadakat` 4/4, `pos-offline-indexeddb` 2/2, `hizli-satis` 38/38, `cari-hesaplar` 5/5, `raporlar-drilldown` 2/2 (toplam **61/61** geçti).
- Docker imajları 1.46.0 ile yeniden derlendi (backend/frontend healthy); Flyway **V205** uygulandı (`sadakat_hareket`, `degisim_kredi`, `ai_kullanim`), `/api/durum` → **1.46.0**.
- Canlı doğrulama: `/api/ai/kullanim`, `/api/degisim-kredileri`, `/api/sadakat/ekstre/{id}`, `/api/ai/nakit-akisi-senaryosu` ve `/api/backups/tatbikat` (dry-run `BASARILI`) yanıtları doğrulandı; API güvenlik başlıkları (CSP/COOP/CORP/Permissions-Policy) ve nginx frontend başlıkları kontrol edildi. Lighthouse (`/giris`, desktop/mobile): Accessibility **100**, Best Practices **100** (SEO 66 yalnızca uygulama içi `noindex` kaynaklı beklenen değer).

## [1.45.0] - 2026-12-19 (Faz 2 / İP5 — Şube Kapsamı + RBAC)

### Backend
- **V204 migration:** `sistem.kullanici_sube` (kullanıcı-şube üyeliği + varsayılan) tablosu; `fatura.fatura`, `ticaret.iade`, `muhasebe.kasa`, `muhasebe.pos_terminali`, `muhasebe.irsaliye` için `sube_id` kolonları ve `(sirket_id, sube_id, tarih)` indeksleri. Depo → şube, fatura → iade/irsaliye backfill; tek şubeli şirketlerde kasa/POS güvenli şube ataması.
- **`SubeErisimService`:** ADMIN/üyeliği olmayan kullanıcılar için şirket geneli; açık `kullanici_sube` üyeliği olan kullanıcılar için atanmış şubeler, varsayılan şube, doğrulanmış `X-Sube-Id` başlığı ve `TUMU` modu (yalnız ADMIN/şirket geneli). Olmayan/başka şirkete ait şube 403/400, erişilemeyen kayıt/şube erişimi 403.
- **Kullanıcı API:** `GET/PUT /api/kullanicilar/{id}/subeler` (ADMIN; atama değişince `tokenVersion++`), `/ben` yanıtına `subeIds`, `varsayilanSubeId`, `tumSubeler` alanları; `/api/subeler/aktif` ve `/api/subeler/erisilebilir` yetkili şubeleri döndürür.
- **Fatura:** liste/arama/özet/CSV şube filtresi; detay, para izi, güncelleme, durum, iptal, e-posta, geçmiş, yazdırma ve silme erişim doğrulaması; oluşturmada `subeId` aktif bağlam + depo şubesinden türetilir, depo/aktif şube çelişkisi reddedilir; güncellemede şube değiştirilemez.
- **İade:** liste şube filtresi; detay/güncelleme/durum/silme erişim doğrulaması; oluşturmada şube kaynak faturadan/aktif bağlamdan alınır.
- **Kasa / POS:** kasa `subeId` alanı, liste/özet/gün sonu şube filtresi, `ozet` günlük gelir-gider şube kırılımı; kasa oluşturma şube zorunlu; POS terminali `subeId` + şube filtreli liste/aktif/özet/oluşturma; vardiya DTO `subeId`, kasa şubesine göre filtreli liste/aktif, vardiya açma/kapatma/nakit/rapor erişim doğrulaması.
- **Depo / Stok:** depo listesi/CSV/özet ve stok dağılımı şube kapsamı; depo detay/stok/hareket/ekle-çıkar erişim doğrulaması; stok hareketleri şube (depo) filtresi.
- **Rapor güvenliği:** şube üyeliği olan kullanıcılar için `/api/raporlar/**` ve `/api/dashboard/**` 403 (veri sızıntısı engellenir; şube bazlı rapor paketi İP7).
- **Testler:** `SubeErisimServiceTest` (11 test), `FaturaControllerTest` şube kapsamı/oluşturma testleri (3 test); controller slice mock'ları `SubeErisimService` ile güncellendi.

### Frontend
- **`useSubeStore`:** erişilebilir şubeler, aktif şube, `TÜM ŞUBELER`, `sirketId + kullaniciId` bazlı localStorage kalıcılığı, şube değişim sayacı; üyelik kaydı olmayan/ADMIN kullanıcılar `TÜM ŞUBELER`, üyeliği olanlar varsayılan/ilk yetkili şube.
- **Axios `X-Sube-Id`:** seçili şubede eklenir; `TÜM ŞUBELER`, şube listesi ve auth/kurulum uçlarında eklenmez. `subeBaglami.js` ile döngüsel bağımlılık önlendi.
- **`SubeSecici` bileşeni:** sidebar'da erişilebilir `select` (etiket + aria-label, token-only stil, `pointer: coarse` 44px); tek şubeli kısıtlı kullanıcıda gizli. Şube değişince `App.vue` `ErrorBoundary` anahtarı yenilenir ve ekran verileri yeni kapsamla çağrılır.
- **POS / offline:** `HizliSatis` katalog önbelleği ve çevrimdışı kuyruk bağlamı aktif şubeyi kullanır; şube etiketli kuyruk kayıtları yalnız aynı şube bağlamında gönderilir, `TÜM ŞUBELER` modunda bekler.
- **Kullanıcı yönetimi:** `Kullanicilar` düzenleme diyaloğunda çoklu şube ataması + varsayılan şube seçimi; kaydetme sonrası `subeAta` çağrısı; boş atama şirket geneli (geriye uyumlu).
- i18n tr/en yeni anahtarlar (`app.subeSeciciEtiket`, `app.tumSubeler`, kullanıcı şube atama metinleri); router guard oturum sonrası `subeYukle` çağırır.
- **Testler:** `subeStore.spec.js` (9), `SubeSecici.spec.js` (3), `Kullanicilar.spec.js` şube atama testi, `client.spec.js` `X-Sube-Id` testi, `useOfflineSatisKuyrugu.spec.js` `TÜM ŞUBELER` kuyruk izolasyonu testi; Cypress `sube-kapsami.cy.js`.

### Doğrulama
- Backend: `mvn -B clean verify` **2746 test**, BUILD SUCCESS (JaCoCo kapıları dahil).
- Frontend: **4040 test** (383 dosya), lint / i18n:strict / design:check / docs:check / build / bundle:check temiz (ilk yük JS 215.4 KB, CSS 21.9 KB).
- Cypress: `sube-kapsami` 1/1; regresyon `pos-offline-indexeddb` 2/2, `pos-kampanya` 9/9, `dashboard` 20/20, `depolar` 12/12, `fatura` 10/10, `fatura-form` 17/17, `a11y-smoke` 8/8.
- Docker imajları 1.45.0 ile yeniden derlendi (backend/frontend healthy); Flyway **V204** uygulandı (`sistem.kullanici_sube`, `sube_id` kolonları), `/api/durum` → **1.45.0**.
- Canlı doğrulama: admin oturumunda sidebar `Aktif şube` seçici (`Tüm Şubeler` + `Merkez Şube`), `Merkez Şube` seçiminde `/api/faturalar` isteğinde `x-sube-id: 1` başlığı ve `localStorage` kalıcılığı doğrulandı; chrome-devtools Lighthouse (`/` desktop/mobile, `/faturalar` desktop) Accessibility/Best Practices/SEO **100**, 0 başarısız denetim.

## [1.44.0] - 2026-12-19 (POS Offline-First — IndexedDB kuyruk ve katalog önbelleği)

### Frontend / depolama
- **Ortak POS depolama adaptörü (`posDeposu.js`):** `raspel-pos` IndexedDB veritabanı (`satis_kuyrugu`, `katalog` store’ları), bellek test adaptörü ve bloklu/kapalı IndexedDB durumunda `localStorage` yedeği.
- **Çevrimdışı satış kuyruğu (`useOfflineSatisKuyrugu.js`):** IndexedDB’ye kalıcı yazım; `sirketId`, `subeId`, `kullaniciId` etiketleri; şirket/şube bağlamına uymayan kayıtların senkronlanmaması; `navigator.locks` veya `localStorage` kilidiyle sekmeler arası tek gönderim; `KUYRUK_YAZMA_HATASI` sözleşmesi; çoklu sekme `BroadcastChannel` + sinyal anahtarı ile sayaç senkronu.
- **Migration:** Eski `raspel_offline_satis_kuyrugu` localStorage kayıtları IndexedDB’ye `id`/`anahtar` korunarak taşınır; başarı doğrulanmadan eski anahtar silinmez.
- **POS katalog önbelleği (`usePosKatalogCache.js`):** IndexedDB + şirket/şube/fiyat listesi bağlam anahtarı; limit 2000 ürüne çıkarıldı; eski `raspel_pos_katalog_onbellek` kaydı migrate edilir; `localStorage` yedeği korunur.
- **POS akışı:** Çevrimdışı satış kuyruğa alındığında ödeme overlay’i kapanır, sepet temizlenir, fiş yazdırma ve bloklayıcı hata diyaloğu korunur. `App.vue` oturum/şirket değişiminde bekleyen sayacı tazeler; kuyruk gönderimi `await`’li API ile yapılır.
- `fake-indexeddb` geliştirme bağımlılığı eklendi.

### Doğrulama
- Backend değişmedi: `mvn -B clean verify` **2732 test** (BUILD SUCCESS).
- Frontend: **4023 test** (382 dosya) + lint + i18n:strict + design:check + docs:check + build + bundle:check temiz.
- Cypress: yeni `pos-offline-indexeddb.cy.js` **2/2** (IndexedDB kalıcılığı, reload sonrası kuyruk, idempotency anahtarıyla gönderim ve eski localStorage migrasyonu), `pos-kampanya.cy.js` **9/9**, `iade-sadakat.cy.js` **4/4**.
- Docker imajları 1.44.0 ile yeniden derlendi (backend/frontend healthy, `/api/durum` 1.44.0); gerçek tarayıcıda `/hizli-satis` çevrimdışı satışın kuyruğa alındığı ve bekleyen sayaç uyarısının göründüğü doğrulandı; reload sonrası kalıcılık, idempotency anahtarıyla gönderim ve eski localStorage migrasyonu Cypress ile doğrulandı.

## [1.43.0] - 2026-12-19 (Anasayfa Kokpit UI/UX İyileştirmeleri + Yeni Grafikler)

### Backend
- `GET /api/dashboard/grafikler` yanıtına üç yeni veri seti eklendi (`DashboardGrafikDTO`):
  - `gunlukSatisTrendi`: son 30 günün günlük satış tutarı ve fatura adedi (SATIS + KESILDI; veri varsa eksik günler sıfırla tamamlanır).
  - `kategoriKarliligi`: son 30 günün kategori bazlı ciro, maliyet, kâr, marj ve adet kırılımı (en fazla 6 kategori; maliyet anlık görüntüsü yoksa `birimMaliyet × adet`, o da yoksa 0).
  - `odemeYontemiDagilimi`: son 30 günün ödeme yöntemine göre tutar/adet dağılımı (boş yöntem `BELIRTILMEMIS`).
- `kategoriKarliligi` yalnız `ADMIN`/`MUHASEBE` rollerine döner; diğer rollerde boş liste (cache anahtarı rol içerir).
- Yeni JPQL sorguları için H2 repository testleri ve servis/controller testleri eklendi.

### Frontend
- **Erişilebilirlik/kontrast:** soft zemin üzeri metinler `--danger-on-soft` / `--warning-on-soft` / `--info-on-soft`; açık temada `--accent-contrast` ve hover kontrastları AA; hover metinleri `--accent-text`; mobilde çift yatay dolgu kaldırıldı.
- **Dokunma hedefleri:** `pointer: coarse` altında “Canlı” düğmesi, menü öğeleri, donut lejantı, kokpit akış/bekleyen işler ve özelleştirme kontrolleri ≥44px.
- **CLS/performans:** nakit şerit ve özet bant iskeletleri gerçek yüksekliklere hizalandı; gözlemciler ilk `await` öncesinde kuruldu; `useSayac` yalnızca ilk yüklemede animasyon yapar; `Intl.NumberFormat` önbelleğe alındı.
- **Görsel dil:** üst seviye boşluk 24px, tek başlık sözleşmesi, birincil CTA “Tahsilat” solid aksan, KPI vurguları nötr; kokpit bileşenlerinde ham `px` değerleri token'a çevrildi (design baseline: fontPxRem 1198→1091, radiusPx 509→493, rgb 393→392).
- **Etkileşim:** `<details>` menüsü dışarı tıklama/Escape/seçimle kapanır; üç durumlu “Canlı” düğmesi; `KokpitOzellestirme` focus trap + odak iadesi; `akisSec`/`gorevSec`/`kritikOgeSec` ortak rota+sorgu çözümü; nakit takvimi `role="img"` + `aria-label`; akış renkleri güvenli token eşlemesine geçti.
- **Yeni grafik kartları (`KokpitGrafikler`):**
  - “Son 30 Gün Satış Trendi” — alan dolgulu çizgi grafik, toplam ve günlük ortalama, mobilde seyrek tarih etiketleri.
  - “Ödeme Yöntemi Dağılımı” — `DonutHalka`, yöntem çevirileri, tutar + adet lejantı.
  - “Kategori Kârlılığı” — ciro/kâr karşılaştırmalı bar listesi, marj rozeti, negatif kârda danger tonu, rol/yetki ve boş durum yönetimi.
- Para birimi dönüşümü yeni grafik alanlarına uygulanır (`marj` dönüştürülmez); tr/en i18n anahtarları simetrik; yeni grafikler için Vitest testleri eklendi.

### Doğrulama
- Backend `mvn -B clean verify`: **2732 test** (0 hata/başarısız, 1 atlanan) + JaCoCo kapıları **BUILD SUCCESS**.
- Frontend: **4011 test** (381 dosya, coverage eşikleri üstünde) + lint + i18n:strict + design:check + docs:check + build + bundle:check temiz; ilk yük JS 211.7 KB / 220 KB, CSS 21.7 KB / 30 KB.
- Cypress: `dashboard.cy.js` **20/20**, `a11y-smoke.cy.js` **8/8** (axe ihlali yok).
- Docker imajları 1.43.0 ile yeniden derlendi (backend/frontend healthy, `/api/durum` 1.43.0); canlı `/api/dashboard/grafikler` yanıtında 30 günlük trend, kategori kârlılığı ve ödeme yöntemi dağılımı doğrulandı.
- Gerçek tarayıcıda Ana Sayfa masaüstü + mobil (390/500px) görsel kontrol, yeni grafik kartları ve yatay taşma yokluğu; `/` Lighthouse desktop + mobile tüm kategoriler **100**.

## [1.42.0] - 2026-12-18 (Faz 1 / İş Paketi 4 — İade/Değişim + Hızlı Müşteri)

### Backend / veritabanı
- **V203 migration:** `ticaret.iade` tablosuna `neden_kodu`, `neden_aciklama`, `yonetici_onaylayan_id`, `yonetici_onay_tarihi`, `iade_fis_no` (şirket içi benzersiz); `ticaret.iade_kalem` tablosuna `stok_durumu` (`SATILABILIR`/`HASARLI`) ve `hasar_aciklama`; `ticaret.pos_ayar` tablosuna `iade_onay_esigi_tutar` (varsayılan 1000 TL); `stok.stok` tablosuna `hasar_miktar`; `cari.cari_hesap` tablosuna `sadakat_puan`; `fatura.fatura` tablosuna `sadakat_kullanilan_puan` ve `sadakat_kazanilan_puan` eklendi.
- **İade/değişim:** neden kodu doğrulaması (`YANLIS_URUN`, `KUSURLU_URUN`, `DEGISIM`, `MEMNUN_KALMADI`, `DIGER`; DIGER’de açıklama zorunlu), kalem bazında stok durumu; `HASARLI` iadeler satılabilir stoğa ve depo kırılımına eklenmez, yalnızca `hasar_miktar` alanında izlenir (iptalde geri alınır); iade fiş numarası otomatik üretilir; eşik aşan iadelerde tamamlama/oluşturma yönetici onay token’ı olmadan reddedilir, onaylayan kullanıcı ve zaman kaydedilir. `PUT /api/iadeler/{id}/durum` gövdesine opsiyonel `yoneticiOnayToken` eklendi.
- **Hızlı müşteri / veresiye / sadakat:** `CariHesapDTO.sadakatPuan`; POS faturasında `odemeYontemi=VERESIYE` için cari hesap zorunlu ve peşin tahsilat reddedilir; `sadakatKullanPuan` kilitli bakiyeden düşülür (1 puan = 1 TL, kampanya/manuel indirim/hediye çekinden sonra), her 10 TL net satışta 1 puan kazandırılır; fatura DTO’sunda `sadakatKullanilanPuan` / `sadakatKazanilanPuan` döner; fatura iptalinde kullanılan puan geri verilir, kazanılan puan geri alınır. `StokDTO.hasarMiktar` eklendi.
- Kampanya ayarlarına `iadeOnayEsigiTutar` eklendi (0 = devre dışı).

### Frontend
- **İadeler ekranı:** neden kodu/açıklaması alanları, kalem başına Satılabilir/Hasarlı seçimi ve hasar açıklaması (zorunlu kurallar), listede iade fiş no/neden/stok durumu, yazdırılabilir `PosIadeFisiDialog` ve `utils/iadeFis.js` HTML fişi, eşik aşılınca mevcut `PosYoneticiOnayDialog` (genelleştirilmiş başlık/açıklama/bilgi props’ları) ile token alınıp durum güncellemesine eklenmesi.
- **POS:** seçili müşteride bakiye + sadakat puanı bilgisi, sadeleştirilmiş hızlı müşteri formu (Ad/Telefon önde, detaylar katlanır), yalnız müşteri seçiliyken görünen Veresiye ödeme yöntemi (kasa/banka/POS alanları gizli, ödenen 0), sepette “Puan Kullan” alanı (tam sayı, 1 puan = 1 TL), satış özeti ve fişte kullanılan/kazanılan puan satırları; müşteri seçiminde `getById` ile bakiye/puan tazeleme.
- Çevrimdışı kuyrukta puan kullanımı ve Veresiye satışı engellenir; puan kullanımı için taze önizleme zorunlu.
- Admin `/pos-kampanyalar` ayarlarına “İade Onay Eşiği” alanı; stok detayında hasarlı stok bilgisi; tr/en simetrik i18n ve token-only stiller (font baseline 1198→1193 iyileşti).

### Doğrulama
- Backend `mvn -B clean verify`: **2728 test** (0 hata/başarısız, 1 atlanan) + JaCoCo kapıları **BUILD SUCCESS** (iade neden/hasar doğrulaması, yönetici onay eşiği, veresiye ve sadakat puanı akışları dahil yeni testler).
- Frontend: **3967 test** (380 dosya) + lint + i18n:strict + design:check + docs:check + build + bundle:check temiz.
- Docker imajları 1.42.0 ile yeniden derlendi; Flyway V203 uygulandı; canlı API’de sadakat kazanımı/kullanımı, Veresiye doğrulaması, hasarlı iade stok ayrımı ve yönetici onay eşiği; tarayıcıda iade formu/fiş, yönetici onay diyaloğu, POS veresiye/puan akışı; Cypress ve Lighthouse (desktop/mobile 100) kontrolleri yapıldı, test verileri temizlendi.

## [1.41.0] - 2026-12-18 (Faz 1 / İş Paketi 3 — POS Kampanya ve İndirim Motoru)

### Backend / veritabanı
- **V202 migration:** `ticaret.pos_kampanya` (yüzde/tutar/X al Y öde; tüm sepet/ürün/kategori/marka kapsamı; kupon kodu benzersiz; öncelik/birleşebilirlik; min tutar/adet, maksimum indirim, tarih aralığı), `ticaret.hediye_ceki` (şirket içi benzersiz kod, tutar/kalan bakiye, geçerlilik, aktiflik) ve `ticaret.pos_ayar` (yönetici onay eşikleri) tabloları; `fatura.fatura` tablosuna `kampanya_indirimi`, `hediye_ceki_kodu`, `hediye_ceki_tutari` eklendi.
- **Yeni `/api/pos-kampanyalar` API’si:** kampanya CRUD, kuponlu/hediye çekli sepet önizlemesi (`POST /hesapla`), yönetici onay token’ı (`POST /yonetici-onay`, 5 dk geçerli JWT), ayarlar (`GET/PUT /ayarlar`, varsayılan 100 TL / %20) ve hediye çeki CRUD + kod sorgusu.
- **Motor:** kampanyalar öncelik yüksekten düşüğe uygulanır; `birlesebilir=false` kampanya yalnız tek başına uygulanır ve sonrasında başka kampanya devreye girmez; yüzde/tutar indirimi kapsamdaki kalan tutara oransal dağıtılır; X al Y öde’de kapsam ürünlerinden en ucuz `floor(adet/X)*(X-Y)` birim bedava sayılır; kupon kodlu kampanya yalnız kod eşleşince katılır. Hesaplama hem önizlemede hem fatura oluşturulurken sunucuda çalışır; istemci tutarına güvenilmez.
- **Fatura entegrasyonu:** POS’un `kampanyaUygula` bayrağıyla çalışan motorda kampanya + manuel indirim + hediye çeki birlikte genel iskontoya eklenir; eşik aşımında yönetici onay token’ı doğrulanır; hediye çeki kilitli satırda bakiyeden düşülür; fatura iptalinde bakiye geri yüklenir, iptalden geri alınmada yeniden düşülür. Fatura DTO’sunda `kampanyaIndirimi`, `hediyeCekiKodu`, `hediyeCekiTutari` döner.

### Frontend
- Yeni yönetim ekranı `/pos-kampanyalar` (ADMIN/MUHASEBE): Kampanyalar, Hediye Çekleri ve Ayarlar sekmeleri; kampanya formu tür/kapsama göre koşullu alanlar ve doğrulamalar; hediye çeki oluşturma/düzenleme; onay eşikleri.
- POS: `usePosKampanya` debounce’lu önizleme, kupon/hediye çeki girişleri ve uygulanan kampanya etiketleri (`PosKampanyaBolumu`), sepet özeti ve fiş önizleme/HTML fişte kampanya indirimi ve hediye çeki satırları; sunucunun `manuelIndirim`/`genelToplam` değerleri taze önizlemede esas alınır.
- Yönetici onayı gerektiğinde `PosYoneticiOnayDialog` ile kullanıcı adı/şifre alınır, token yalnız bellekte tutulur; şifre/token kalıcı depoya veya offline kuyruğa yazılmaz. Kupon/hediye çeki girilmiş ya da onay gereken satışlarda çevrimdışı kuyruk engellenir; normal çevrimdışı satış akışı korunur.
- tr/en simetrik i18n anahtarları ve token-only stiller.

### Doğrulama
- Backend `mvn -B clean verify`: **2715 test** (0 hata/başarısız, 1 atlanan) + JaCoCo kapıları **BUILD SUCCESS**; motor/hediye çeki/kampanya servisleri ve fatura entegrasyonu için yeni testler eklendi.
- Frontend: **3913 test** (374 dosya) + lint + i18n:strict + design:check + docs:check + build + bundle:check temiz.
- Docker imajları 1.41.0 ile yeniden derlendi; Flyway V202 uygulandı; canlı API’de birleşik kampanya/kupon/hediye çeki önizlemesi, onaysız indirimin reddi ve onay token’ıyla satış doğrulandı; tarayıcı/Cypress/Lighthouse kontrolleri yapıldı, test verileri temizlendi.

## [1.40.0] - 2026-12-18 (Faz 1 / İş Paketi 2 — Stok Güvenilirliği + Ürün Yapısı)

### Backend / veritabanı
- **V201 migration:** `stok.stok` tablosuna `ust_stok_id`, `varyant_ozellikleri`, `plu_kodu` (şirket içi benzersiz) ve `terazi_tipi` eklendi; `stok.stok_barkod` (ek barkodlar, şirket+barkod benzersiz, tip kısıtı) tablosu oluşturuldu.
- **Çoklu barkod API’si:** `GET/POST /api/stoklar/{id}/barkodlar`, `DELETE /api/stoklar/barkodlar/{barkodId}`; ana barkod/ek barkod/stok kodu eşleşmesi `barkodIleBul`, `ara`, `satisOnerileri`, POS çözümleme ve sayım taramasında ortak kullanılır.
- **Terazi barkodu:** `TeraziBarkoduUtil` (13 hane EAN-13, ilk hane `2`, 2-6 hane PLU, 7-12 hane 6 haneli değer) ve `GET /api/stoklar/barkod-cozumle/{kod}`. `FIYAT` tipinde değer kuruş → birim fiyat (miktar 1); `AGIRLIK` tipinde değer gram → kg miktar, birim fiyat ürün satış fiyatı. PLU 1-5 hane, baştaki sıfırlar kanonikleştirilir.
- **Ürün varyantları:** `GET/POST /api/stoklar/{id}/varyantlar`; varyantlar üst ürün alanlarını devralan, kendi barkodu/fiyatı/stoğu olan satılabilir stok satırlarıdır (`ust_stok_id`). Özellik tekrarı reddedilir, otomatik stok kodu (`ÜST-V{n}`) ve barkod üretilir; açılış miktarı varsa `ACILIS` hareketi yazılır; varyantı olan üst ürün silinemez.
- **Raf etiketi:** `GET /api/stoklar/{id}/etiket` ve `/{id}/etiket-qr` opsiyonel `barkod` parametresi; toplu etiket kalemlerine opsiyonel `barkod`. Seçilen barkodun stoğa ait olması doğrulanır.
- **Depo bazlı barkodlu sayım:** `POST /api/stok-sayim/tarama` gövdesine opsiyonel `depoId`; depo seçiliyse aynı günün depo bazlı taslağına eklenir, beklenen depo miktarıdır; yanıt `terazi` ve `pluKodu` alanlarını döndürür. Ek barkod ve terazi barkodu desteklenir (AGIRLIK’ta kg miktarı eklenir).

### Frontend
- Stok formunda PLU/terazi tipi alanları (`inputmode="numeric"`, 1-5 hane doğrulaması); detay ve kartlarda varyant/terazi çipleri.
- Yeni `StokBarkodYonetimi` (ek barkod listeleme/ekleme/iki adımlı silme, tip seçimi) ve `StokVaryantDialog` (çoklu satırla varyant oluşturma, listeleme, düzenlemeye yönlendirme) bileşenleri.
- `BarkodEtiketDialog` ek barkod seçimi: seçilen barkod SVG/QR/PDF ve yazdırmada kullanılır; toplu etikette yalnız tek ürün seçiliyken ek barkod seçici görünür.
- POS: `barkodTarandi` yerel eşleşme yoksa `barkod-cozumle` çağırır; terazi barkodunda sepete terazi rozeti + PLU ile ekler (FIYAT: miktar serbest/fiyat kilitli; AGIRLIK: kg miktar ve fiyat kilitli; stok aşımında uyarı verip ekler, engelleme satış anındadır); `sepetSatiriBul` farklı gömülü fiyatları ayrı satırda tutar.
- Stok sayım ekranında “Sayım Deposu” seçici; tarama isteğine `depoId`; panelde depo adı, terazi rozeti ve PLU bilgisi.
- tr/en simetrik yeni i18n anahtarları; tüm yeni stiller token-only. `StokSayim` tarama iddiası depo-dışı/depo bazlı sorguları ayrı doğrulayacak şekilde güncellendi.

### Doğrulama
- Backend `mvn -B clean verify`: **2683 test** (0 hata/başarısız, 1 atlanan) + JaCoCo kapıları **BUILD SUCCESS**; yeni `TeraziBarkoduUtilTest` ve ek barkod/terazi/varyant/sayım testleri eklendi.
- Frontend: **3753 test** (366 spec) + lint + i18n:strict + design:check + docs:check + build + bundle:check temiz; hedefli Cypress `pos-terazi.cy.js` dahil E2E ve tarayıcı/Lighthouse doğrulaması yapıldı.
- Docker imajları 1.40.0 ile yeniden derlendi; Flyway V201 uygulandı; canlı API’de ek barkod, terazi çözümleme, varyant, etiket PDF/QR ve depo bazlı sayım; gerçek tarayıcıda stok formu/etiket/POS/sayım akışları doğrulandı; test verileri temizlendi.

## [1.39.0] - 2026-12-17 (Faz 1 / İş Paketi 1 — Kasiyer Vardiyası + Kasa Sayımı)

### Backend / veritabanı
- `muhasebe.kasa_vardiya` + `muhasebe.kasa_vardiya_kupur` (V200): kasa başına tek açık vardiya kısmi benzersiz indeksle güvenceye alınır; açılış/kapanış sayımı, kupür kırılımı, beklenen nakit, fark ve fark açıklaması saklanır.
- Yeni `/api/pos-vardiyalar` API'si: vardiya listeleme, açık vardiyalar, detay, açma, kapatma, nakit giriş/çıkış, X ve Z raporu. Kapatmada fark varsa en az 3 karakter açıklama zorunludur; vardiyayı kasiyer veya yönetici kapatabilir; dönem kilidi kontrol edilir.
- Stok kartı oluştururken (tekli ve toplu) açılış miktarı > 0 ise stok defterine `ACILIS` kaynaklı `GIRIS` hareketi yazılır, maliyet ve depo kırılımı güncellenir; kart miktarı ile hareket defteri tutarlı kalır.

### Frontend
- POS başlığında vardiya durum rozeti (`PosVardiyaRozet`); vardiya paneli, kupür bazlı sayım ızgarası (`PosKupurSayimGrid`), açılış/kapatma diyalogları, nakit giriş-çıkış formu ve X/Z rapor görünümü eklendi.
- Kasa ekranında kasa kartı menüsünden vardiya geçmişi açılır. Vardiya yokken POS satışı engellenmez (çevrimdışı kuyruk uyumu için yalnızca uyarı gösterilir).
- `posVardiya` i18n namespace'i (tr/en, 60 anahtar); tüm stiller token-only.

### Doğrulama
- Backend `mvn -B clean verify`: **2663 test** (0 hata/başarısız, 1 atlanan) + JaCoCo kapıları dahil BUILD SUCCESS; `PosVardiyaServiceTest` 8 test, stok açılış hareketi testleri eklendi.
- Frontend: **3713 test** (359 spec) + lint + i18n:strict + design:check + docs:check + build + bundle:check temiz.
- Docker imajları 1.39.0 ile yeniden derlendi; Flyway V200 uygulandı; canlı API akışı (aç → nakit giriş/çıkış → X → kapat/fark → Z) ve gerçek tarayıcıda vardiya paneli/kupür sayımı/fark zorunluluğu/Z raporu/Kasa vardiya geçmişi doğrulandı; konsol hatası yok.
- Chrome DevTools Lighthouse (`/hizli-satis`, desktop + mobile): Erişilebilirlik 100, Best Practices 100, SEO 100, 0 başarısız denetim. Canlı PostgreSQL testinde yakalanan açık vardiya sorgu hatası (`NULL` parametre tipi) iki ayrı repository sorgusuna bölünerek düzeltildi; kapatma ekranı beklenen nakit değerini `GET /{id}` üzerinden anlık hesaplıyor.
- Canlı doğrulama test verileri (vardiya, nakit hareketi, açılış stoğu) temizlendi; demo kasa bakiyeleri korundu.

## [1.38.2] - 2026-12-17 (QA Denetimi Düzeltmeleri - P0/P1/P2)

### Güvenlik ve yetkilendirme (P0)
- **QA-01:** Kiracı ADMIN'i artık başka kiracıların şirket kayıtlarını/ayarlarını okuyup değiştiremez; `SirketService` erişim kontrolü rol adı yerine platform yöneticisi beyaz listesini kullanır, şirket listesi kiracıya göre filtrelenir.
- **QA-02:** MUHASEBE rolü için `/api/yetkiler`, `/api/yetkiler/roller`, `/api/kullanicilar/ben` ve self-servis kullanıcı uçları açıldı; Fatura/Stok/Sipariş/İrsaliye/Depo/Kategori/Rapor/Proje/Personel/Satınalma/e-Fatura ayrıca kabuk uçları (Bildirim, Onay Sayıları, Ajanda, Notlar) controller'ları MUHASEBE rolüne granül yetkileriyle erişim verir. Frontend'de 403 artık oturumu kapatmaz.
- **QA-03:** `USER` rolünden `FINANS_WRITE` kaldırıldı (şablon rol + V199 migration ile tüm kiracılar); satış kullanıcısı kasa hesabı açamaz/kasa hareketi giremez.
- **QA-12:** `/actuator/prometheus` ve `/actuator/metrics` yalnızca platform yöneticisi veya scrape token'ına (`ROLE_PROMETHEUS`) açık; kiracı ADMIN'i erişemez.
- **QA-11 (kısmi):** Platform yöneticisi gerektiren işlemler artık 400 yerine 403 döner.

### Veri bütünlüğü ve iş kuralları (P1)
- **QA-04:** Pasif cari ile fatura oluşturma/güncelleme reddedilir; cari oluşturmada `aktif:false` artık korunur (QA-10).
- **QA-05:** Ödenmemiş/eksik ödenmiş satış faturasında nakit iade faturanın ödenen tutarıyla sınırlanır; kasa/banka çıkışı yalnızca tahsil edilmiş kısım için yapılır.
- **QA-06:** Taslak dahil tüm faturalarda var olmayan `stokId` reddedilir; V199 migration eski yetim `fatura_kalem.stok_id` kayıtlarını temizleyip FK ekler.
- **QA-07:** Kasa/banka açılış bakiyesi hareket olarak yazılır; `scripts/reconcile-kasa-banka-opening.sql` mevcut farklar için idempotent mutabakat hareketi üretir.
- **QA-08:** Aynı şirket + banka + çek/senet numarası için mükerrer kayıt engeli ve benzersiz indeks eklendi.

### API / test altyapısı (P2)
- **QA-09:** `PUT /api/siparisler/{id}` gövdelerinde `siparisNo` yoksa mevcut numara korunur (409 DB hatası düzeltildi).
- **QA-13:** Cypress `fatura-form.cy.js` boş durumda null `scrollWidth` test kusuru düzeltildi; `scripts/e2e-workflow-test.mjs` çok şirketli giriş akışına uyarlandı.
- Backend birim/entegrasyon testlerine yeni regresyon testleri eklendi; V199 Flyway migration eklendi.


### Doğrulama
- Backend `mvn -B clean verify`: **2653 test** (0 hata/başarısız, 1 atlanan), JaCoCo kapıları dahil **BUILD SUCCESS**.
- Frontend: **3640 test** (354 spec) + lint + i18n:strict + design:check + docs:check + build + bundle:check temiz.
- Cypress `fatura-form.cy.js`: **17/17** geçti (önceki null-deref test kusuru düzeltildi).
- Docker imajları 1.38.2 ile yeniden derlendi; Flyway V199 uygulandı; canlı API/UI doğrulaması yapıldı.

## [1.38.1] - 2026-12-17 (Kalan Sağlamlaştırma ve P3 Temizliği)

### Backend / veritabanı
- `TeslimatService` ve `SohbetOdaService` tenant guard'ları fail-closed yapıldı (`sirketId == null` reddedilir).
- `OnayService.tekKarar` kaynak kaydın tenant'ını modül çağrısı öncesi doğruluyor (izin kaydı için personel → şirket).
- `TenantCacheManager` kapsamına `kokpit`, `sahaOzet`, `faturalar`, `cariHesaplar`, `stoklar` eklendi.
- `StokController.etiketler` ve `toplu-fiyat-guncelle` artık `STOK_WRITE` granül yetkisi istiyor; `FileUploadController.imzaliUrl` tenant yöneticisini kendi `/s<tenantId>` klasörüne sınırlıyor.
- PostgreSQL `timezone=Europe/Istanbul` (DB `now()` varsayılanları JVM ile aynı yerel saat); `karAnaliziOzet` Javadoc'u gerçek davranışla hizalandı.
- Yedekleme script'leri ve yük testi veri üreticisi/temizleyicisi güncel şemayla uyumlu; test kullanıcısı `admin_test` ve `hesap_plani`/`muhasebe_fisi` temizliği eklendi.

### Frontend P3
- `YetkiYonetimi.vue` `apiClient` importu doğrudan `api/client.js`'ten; build'deki circular chunk uyarısı kalktı.
- QuickSearch tam klavye odak tuzağı (Tab/Shift+Tab) + testleri.
- `PageHeader` "Ayarlar'a dön" bağlantısı önceki Ayarlar URL'ini (`?bolum=...`) güvenli biçimde koruyor; dış/geçersiz yollar fallback'e düşüyor.
- Anasayfa filtre/aksiyon şeridi (`kokpit-filtre`) sabit oturum sayacıyla çakışıyordu (yenile/tam ekran/menü ikonları sayacın altında kalıyordu); sağdan 112px (kritik durumda 184px) rezerv eklendi.

### Doğrulama
- Backend **2645 test**, frontend **3639 test**; lint/i18n:strict/design:check/build temiz; Cypress `navigation.cy.js` 15/15.

## [1.38.0] - 2026-12-17 (Premium Kokpit, Ayarlar/Navigasyon ve Sistem Sağlamlaştırma)

### Premium kokpit (Anasayfa)
- Yön A "Manşet + Tek Büyük Grafik": KPI şeridi + Hızlı İşlemler + büyük 30 günlük nakit projeksiyonu (açılış bakiyesinden başlayan çizgi) + Son İşlemler/Bekleyen İşler + sekmeli Detaylı Analiz (Nakit · Cari · Kâr & Marj · Fatura/Sipariş).
- Bento grafik panosu: Satış Kategorileri donut, Aylık Gelir/Gider bar, En Çok Satan Ürünler yatay bar, Kasa/Banka halkası, Stok Değeri, koşullu Hedef Gerçekleşme gauge ve Bütçe/Gerçekleşen.
- Premium cilası: katmanlı yüzeyler/ortam ışığı, tonlu KPI kartları, gradyan alan grafikleri, count-up/giriş animasyonları, hover/klavye etkileşimleri; dark + light, mobil 375px.
- Metin yükü 899 → ~550 kelime; sayfa yüksekliği 3041 → ~2700px (mobil 6095 → ~3400px).

### Ayarlar, navigasyon ve tasarım sistemi
- Ayarlar URL senkronu (`?bolum=`), tek sticky Kaydet, bölüm bazlı lazy yükleme/hata/boş durum, rol/izin görünürlüğü, async modallar.
- Bildirim tercihleri tek kaynak (Ayarlar kaynak, zil hızlı erişim); tema paleti tek kaynak; logo yükleme tek yardımcı; `ThemeSwitcher` erişilebilirlik ve scroll-jump düzeltmesi.
- "Tek kaynak, iki rol" bilgi mimarisi: 12 yönetim/ayar sayfası sol menüden çıkarıldı, Ayarlar > Yönetim'de 4 alt grupta toplandı; sol menüde Araçlar grubu ve İnsan Kaynakları ayrımı; QuickSearch tüm sayfaları kapsıyor; yönetim sayfalarında otomatik "Ayarlar'a dön".
- Ortak tasarım sözleşmesi: `--surface-*`, `--kpi-*`, `--chart-*`, iki kademeli `--radius-card`/`--radius-panel`; `KpiKart` premium varyantı (MetrikKutu birleşti), `PanelKart` (FinansKarti birleşti); count-up tek kaynak; tema duyarlı `useChartTema` Raporlar/Muhasebe/Yönetici Kokpiti'ne uygulandı; ortak `formatPara`/`formatCompactPara`.
- Yönetici Kokpiti ayrı detay panosu olarak kaldı; PageHeader/PanelKart/KpiKart/ortak format/tema duyarlı grafiklere geçirildi.
- Yüksek trafikli sayfalarda (Faturalar, Stoklar, Cari, Tahsilat, İrsaliyeler) mobil 2×2 kompakt KPI, semantik KPI tonları, ortak CTA/PageHeader davranışı; tasarım token borcu hex 773→735, rgb 415→393, font 1335→1198, radius 539→509.

### Backend / veritabanı / operasyon düzeltmeleri
- Kâr/marj tek kaynağa alındı: Dashboard (`Kokpit`) ve Yönetici Kokpiti satış kalemi maliyetini (COGS) kullanıyor; ALIS faturalarını gider sayma kaldırıldı; net kâr = brüt kâr − dönem masrafları.
- **WAL arşivleme onarımı:** atomik/idempotent `archive_command`, Prometheus WAL alarmları; takılı yarım WAL temizlenip arşiv yakalandı (1099 WAL, `pg_wal` 16,7 GB → 112 MB).
- Dashboard `gorevler` Redis cache deserialize hatası (immutable liste) giderildi.
- `DELETE /api/backups/{file}` artık siliyor; backup schedule/doğrulama/cloud-config platform yöneticisi kontrolüne alındı.
- Flyway `validate-on-migrate=true` (tüm profiller); `backup.ps1` hata çıkış kodu; `restore.ps1` interaktif kullanım düzeltmesi.
- Yük testi veri üreticisi güncel şemaya uyarlandı (`sistem.sirket.kod`, `admin_test` kullanıcısı bcrypt ile).
- Son kullanıcı denetimi düzeltmeleri: `dashboard.cy.js` intercept, `duzenlemeMi` Vue uyarısı, dinamik rota başlık/breadcrumb'ları, fatura formu 1440px tablo sıkışması, çift yıldız, EN'de PrimeVue locale, QuickSearch a11y, POS overlay başlığı, mobil 44px hedefler, konsol uyarıları.
- Dokümanlar ve sürüm: `docs/SISTEM-ANALIZI-2026-12.md` eklendi; test sayıları/README/AGENTS/ROADMAP/GO-LIVE/KURULUM güncellendi; sürüm **1.37.2 → 1.38.0**.

### Doğrulama
- Backend **2645 test**, frontend **3636 test** yeşil; lint + i18n:strict + design:check + build + Cypress etkilenen spec'ler + Lighthouse 100.
- Yedek/geri yükleme: gerçek `raspelerp` dump'ı geçici PostgreSQL 16'ya geri yüklendi (118 tablo, 187 migration, veri birebir); Redis/RabbitMQ/PostgreSQL kesinti senaryoları ve k6 smoke/load/correctness testleri çalıştırıldı (ayrıntılar `docs/SISTEM-ANALIZI-2026-12.md`).

## [1.37.2] - 2026-12-06 (Tek Tasarım Sistemi — 1–2. Dilim)

### Tasarım sözleşmesi
- `docs/TASARIM-SISTEMI.md` eklendi: token katmanları, yoğunluk, sayfa iskeleti, durumlar, koruma kapısı ve mevcut borç.
- `PageHeader` tüm standart ekranlara uygulandı: Adres Defteri, Hareketler, Kullanıcılar, Kitaplık, Sistem Durumu, Şifre Kasası, Stok Düzeltmeler, Sohbet, Yedekler, Banka Mutabakat, Belgeler, Fiyat Listesi, İadeler, İskonto Kuralları, Kritik Stok, Projeler, CRM, CRM Merkezi, Muhasebe, Satınalma, Satışlar, Siparişler, Şirketler, Vergi Raporları, Kârlılık Analizi, Teklifler, Yeni Yıl Sihirbazı. Dashboard, Fatura Detay, Hızlı Satış, Saha Portalı ve Yönetici Kokpiti özel yerleşim olarak kaldı.
- `test-setup.js` içine global `PageHeader` kaydı eklendi; view testleri uygulamayla aynı başlığı render ediyor.

### Token disiplini
- `scripts/check-design-tokens.mjs` + `scripts/design-token-baseline.json`: ham hex/rgb, `font-size px/rem`, `border-radius px` sayıları artarsa CI kırılır (`npm run design:check`, `design:update`).
- `Sirketler, Teklifler, TeklifListesi, Yetki Yönetimi, Yönetici Kokpiti` içindeki Tailwind `dark:*` ve palet sınıfları semantik token sınıflarına çevrildi (`text-success`, `bg-info-soft`, `border-default` vb.).
- `.border-default` yardımcı sınıfı eklendi; koyu tema `dark:` sınıflarına bağımlılık kaldırıldı.
- Sohbet hızlı soruları masaüstünde sarıyor; yatay kesilme/scrollbar yok.

### Doğrulama
- Frontend **3202/3202**, lint + strict i18n temiz; bundle bütçesi korunuyor.
- Lighthouse: `/sohbet`, `/yedekler`, `/kitaplik`, `/sistem-durum` masaüstü **A11y/BP/SEO/Agentic 100**.

### Sıradaki dilim
- Kalan `sayfa-baslik` view'larının `PageHeader`'a taşınması, tekrar eden çip/segment stillerinin ortak bileşene indirilmesi, ham `<Dialog>` açılışlarının `AppDialog`'a çekilmesi ve ham renk borcunun kademeli azaltılması.

## [1.37.1] - 2026-12-06 (Kompakt Arayüz ve Ana Sayfa Cilası)

### Görsel yoğunluk
- Masaüstü taban **15 → 14 px / 1.5**; sayfa başlıkları **24 → 20 px**; sidebar **230 → 216 px**; içerik boşluğu **12/16/20 px**.
- PrimeVue form kontrolleri **16 → 14 px**, yükseklik **42–47 → 34 px**; tablo hücreleri 13 → 12.5 px; toolbar/dialog/tab padding'leri küçültüldü. Mobil 44 px dokunma hedefleri korundu.
- KPI değerleri masaüstünde 31.7 → 27 px (ilk kart), 24.8 → 22.4 px; mobilde tek token'a bağlandı.

### Ana sayfa
- Kokpitin çift iç boşluğu kaldırıldı; içerik genişledi.
- **Kritik şerit:** 220 px taban, 1280 px'te üç kart tek satırda ve metinler kırpılmıyor; değerler gerekirse iki satıra sarıyor.
- **İkincil metrikler:** mobilde 2×2 ızgara; yatay kaydırma ve kesilen metin yok. İskelet aynı yüksekliği rezerve ediyor (CLS 0.001).
- 901–1100 px'te hızlı işlemler 3 sütun (5 karar 2 satır); 320–380 px'te KPI değerleri ve dönem seçenekleri kırpılmıyor.
- Kapalı `...` menü paneli artık DOM'da görünür/odaklanabilir değil; mobil oturum sayacı yalnız son 10 dakikada gorünür.
- PWA kurulum kartı sabit kaplamadan akışa alındı (içerik üzerine binmiyor) ve ilk kullanıcı etkileşiminden sonra gösteriliyor (CLS önlemi); 320 px'te başlık tam görünür.

### Doğrulama
- 320/390/1024/1280/1440 ekran görüntüleri; Lighthouse mobil + masaüstü **A11y/BP/SEO/Agentic 100**, mobil CLS **0.001**.
- Frontend 3202/3202, lint + strict i18n + build + bundle bütçesi temiz.

## [1.37.0] - 2026-12-06 (Erişilebilirlik, Mobil CLS ve CI Kalite Kapıları)

### Mobil / CLS
- Tablo `data-label` etiketleri artık MutationObserver callback'inde boyamadan önce yazılıyor; 200 ms gecikmenin yol açtığı 8–15 px satır kaymaları kalktı. `/siparisler` ve `/kritik-stok` CLS 0.20 → ~0.
- Stoklar/Bankalar/Denetim/Depolar görünüm modu ve Hızlı Satış dar ekran modu ilk render'dan önce belirleniyor.
- Stoklar/Faturalar KPI ve Kritik Stok özet kartları yükleme sırasında yer tutuyor; kokpit canlı durum etiketi sabit genişlikte.
- Mobil kokpit KPI'ları 2×2, ikincil metrikler tek satır yatay şerit; `font-display: optional` ile font swap CLS'i kapatıldı.
- **Mobil LCP:** markalı açılış ekranına büyük başlık eklendi ve router, dil dosyasından önce kuruluyor; böylece rota chunk'ı ile locale paralel iniyor. Laboratuvar (Fast 4G + 4× CPU) LCP ~3.6 sn → **~0.4 sn**.
- `/hizli-satis` mobil CLS 0.088, `/muhasebe` 0.075 (good aralığı).

### Oturum
- **"Beni hatırla" artık gerçekten uzun ömürlü:** işaretli girişlerde JWT + cookie süresi varsayılan **7 gün** (`JWT_REMEMBER_ME_MS`), normal giriş 1 saat. Şirket değiştirirken hatırla modu korunuyor; `oturum-uzat` mevcut süreyi asla kısaltmıyor.
- Süre dolduğunda davranış aynı: son 10 dakikada sayaç kırmızıya döner ve "30 dk uzat" sunulur (mutlak üst sınır 2 saat).

### Teknik borç
- `@MockBean` → `@MockitoBean` (81 test dosyası, 174 alan), `Specification.where(...)` kaldırıldı, `@Builder.Default` eksikleri tamamlandı; CI derleme uyarıları temizlendi.

### Erişilebilirlik
- Takvim grid/row/gridcell semantiği, fatura formu `label for`/`input-id` bağları, kalem tablosu InputNumber adları, Yedekler ToggleSwitch etiketleri, Saha Portalı ikon butonu ve sepet FAB'ı.
- PrimeVue mesajları ve tabview paneli tema tokenlarına bağlandı; 404 sayfası düzeltildi.
- Açık temada `accent-soft` zeminli 65 metin `--accent-text`'e; 42 dosyada metin renkleri `--success-text`/`--danger-text`/`--warning-text`/`--info-text`'e taşındı. Stok kartı durum renkleri tokenlaştırıldı.

### CI / Kalite
- `cypress-axe` + `axe-core` ile 6 ana ekranda WCAG 2.1 A/AA taraması CI'a bağlandı.
- `i18n:strict` eklendi ve CI'da zorunlu; checker HTML yorumlarını metin saymıyor.
- Bundle bütçesi (220 KB JS / 30 KB CSS) ve Vitest kapsam eşiği (40/30/32) önceki turda devredeydi; bu sürümde doğrulandı.

### Backend
- Nullable tarih parametreleri PostgreSQL'de `COALESCE(:baslangic, tarih)` / `COALESCE(:bitis, tarih)` kalıbına alındı; `/personel-izin`, `/personel-puantaj`, `/vardiyalar`, `/masraflar` filtreleri canlıda 200.
- `LIKE :q ESCAPE '\'` aramaları `CAST(:q AS string)` ile tip güvenli hale getirildi.

### Doğrulama
- Backend **2449/2449**, frontend **3202/3202**, Cypress **25 spec / 211+ senaryo**, axe 6/6; Lighthouse'ta incelenen tüm rotalar açık+koyu temada A11y/BP/SEO/Agentic 100.


## [1.36.0] - 2026-09-29 (POS Kullanılabilirlik + Fatura Özeti + Segment Düzeltmesi)
### Düzeltmeler
- **Görünümler 360 segmentasyonu**: "Riskli" artık yalnızca **net borca** göre belirlenir (negatif bakiye ≥ kredi limiti, limit yoksa 10.000 ₺). Alacaklı (pozitif bakiyeli) cari yanlışlıkla riskli işaretlenmez.
- **i18n**: eksik `common.durum*` anahtarları eklendi; `common.durumKesildi` gibi **ham anahtar görünümü** giderildi.
### Yeni
- **Fatura özet (KPI) endpoint'i** (`GET /api/faturalar/ozet`) ve Satışlar ekranında adet/ciro/tahsil/kalan KPI şeridi.
### Satış (Satis.vue)
- Durum çipleri + tarih/arama filtreleri + "vadesi geçenler"; müşteri avatarı; hizalı tutarlar; yeniden tasarlanmış "Yeni Satış" diyaloğu (tema değişkenli).
### Hızlı Satış (POS)
- **Viewport'a bağlı kasa** düzeni; sabit komut çubuğu; sepet ve ödeme yöntemi her zaman görünür; varsayılan **Perakende**; iyimser sepete ekleme ve geri bildirim; sepet satırı iyileştirmeleri; satış sonrası **Yeni Satış** ve **yeniden yazdırma**.

## [1.35.0] - 2026-09-21 (Hızlı Satış Kullanım Kolaylığı)
### Sağ Panel Düzeni ve Katlanabilir Bölümler
- Bölüm sırası akışa göre düzenlendi: **Müşteri → Sipariş Özeti → Ödeme → Satışı Tamamla → Teslimat → Fiş Önizleme → Bugünkü Satışlar**.
- **Katlanabilir bölümler** (tercihler `localStorage`'da saklanır):
  - **Teslimat**: varsayılan **kapalı** (sonradan açılır; katlıyken seçili personel rozet olarak görünür).
  - **Fiş Önizleme**: varsayılan **açık** — kaldırılmadı, yalnız katlanabilir yapıldı.
  - **Bugünkü Satışlar**: varsayılan kapalı.
  - **Sipariş özeti "Detay"** (ft³) : varsayılan kapalı (indirim ve genel toplam her zaman görünür).

### Sabitlenen Satış Butonu
- **"Satışı Tamamla"** sağ panelin altına **sticky** sabitlendi; yanında büyük **GENEL TOPLAM** etiketi. Uzun panelde kaydırma derdi bitti.

### Büyük Yazı Modu Kapsamı Genişletildi
- Önceden yalnız sepet satırı/adet kontrollerini etkiliyordu; artık **ürün kartları** (kod/ad/fiyat), **ödeme yöntemleri**, **tüm tutarlar** (genel toplam, kalan), **müşteri alanı**, **bölüm başlıkları**, **günlük satışlar**, **sticky tamamla** dahil.
- **Fiş önizleme hariç** (termal fiş gerçek boyutunu temsil eder; korunur, ölçeklenmez).

### Klavye / Erişilebilirlik
- Ürün kartlarına `tabindex` + `role="button"` + Enter/Space ile seçim (fare olmadan da kullanılabilir).
- Katlanabilir başlıklara `aria-expanded`, min 40px dokunma hedefi, focus-visible.

### Notlar
- Davranış değişmedi; yalnız düzen, varsayılan görünürlük ve ölçek. Tüm klavye kısayolları korundu.
- Frontend **720** test yeşil.

## [1.34.0] - 2026-09-21 (Prod Sertleştirme: Self-Lock, Türkçe/i18n, Hızlı Satış, İngilizce Çıktı)
### Kritik: "Kullanıcı bu şirkete ait değil" self-lock giderildi
- **Kök neden**: `KullaniciService.getir()` kullanıcının **kayıtlı (home)** şirketini kontrol ediyordu; şirket değiştirince JWT'deki aktif şirket farklı olduğu için `/ben` 404 dönüyor ve oturum (`authStore.init`) kilitleniyordu.
- **Çözüm**: Kullanıcı **kendi** kaydını (`/ben`) her zaman okuyabilir; başkasının kaydı için aktif JWT şirketi veya atanmış şirket kontrolü (`tenantErisimiDogrula`). 3 regresyon testi eklendi.

### Diğer kilitlenme noktaları
- **Dönemler** (`Donemler.vue`): liste ilk şirketi değil, **aktif JWT şirketini** seçer (yanlış şirkette "Dönem bu şirkete ait değil" hatası giderildi).
- **Şirket değiştirme** (`AppSidebar.vue`): hata artık toast ile bildirilir; işlem sırasında spinner + buton kilidi (sessiz donma giderildi).
- **ErrorBoundary**: rota başına yeniden oluşturulur (`:key`); tek view çökmesi artık kullanıcıyı kilitli hata kartında bırakmaz.
- **`redirectKorumasi`** (`client.js`): başarılı istekte sıfırlanır; oturum kaybında yönlendirme tekrar çalışır.
- **KisayolRehberi** iki kez mount ediliyordu (üst üste overlay) → tek mount'a indirildi.

### Türkçe Karakter / i18n Bütünlüğü
- Backend'de **~70 ASCII-bozuk kullanıcı mesajı** doğru Türkçeye çevrildi (DTO validasyonları + BusinessException + rapor başlıkları); `Hareket.ODEME` görünen adı "Ödeme".
- Frontend ASCII literaller düzeltildi: `KarMarjiHesaplayici`, `IbanDogrulayici`, `TcKimlikDogrulayici` (tamamen ASCII idi), `App.vue` toast, `CariHesaplar`/`HizliSatis` cari türü (değerler ASCII kalır, **etiketler Türkçe**), `Satis.vue` fişi.
- `tr.json` 3 hata düzeltildi; **`en.json` eksik `nav.crmMerkezi` + `nav.iskontoKurallari`** eklendi → tr/en **4246/4246** simetrik.
- **`check-i18n.mjs` güçlendirildi**: ASCII'ye indirgenmiş Türkçe (`Satis`, `Islem`, `Gecersiz`...) literallerini yakalayan yeni kontrol (check 6).

### İngilizce Belge Çıktısı
- **PDF etiket sözlüğü** (`PdfMetin`, tr/en): fatura, sipariş, irsaliye, teslimat fişi, stok etiketi tüm başlık/alan adları dile duyarlı.
- `PdfRaporController` **`Accept-Language`** başlığından belge dilini çözer; frontend `client.js` aktif arayüz dilini gönderir.
- Fatura PNG görseli de aynı dili kullanır.

### Hızlı Satış (POS) Kullanılabilirliği
- **Büyük yazı modu** (varsayılan kapalı, tek tık): ürün/sepet/ödeme metinleri ve dokunma hedefleri ölçeklenir — yaşlı/uzak mesafeden kullanan personel için.
- **Satışta onay iste** opsiyonu (varsayılan kapalı): F9/F10 ve "Satışı Tamamla" öncesi kısa onay adımı (kazara satış önleme).
- Dokunma hedefleri masaüstünde de büyütüldü (sil 22→34px, adet ± 26→34px; büyük modda 42px).
- Sepet kodu/ürün adı okunabilirliği artırıldı; adet ±/sil butonlarına `aria-label` ve `title`.

### Güvenlik
- **`FileUploadController`**: dosya okumaları **şirkete özel klasöre** izole edildi (tahmin edilebilir adla çapraz-şirket dosya okuma engellendi); logo public kalır (tüm şirket klasörleri taranır), tenant'sız eski dosyalar için geriye dönük fallback.

### Testler
- Backend **1161** test (self-lock regresyon dahil), frontend **720** test (0 hata).

## [1.33.0] - 2026-09-20 (Giriş Ekranı Firma Seçimi + Yük Altında Kararlılık)
### Giriş Ekranı / Arayüz
- **Firma seçim adımı yeniden tasarlandı**: eksik olan `.sirket-secim-kart` / `.sirket-kart-ad` / `.sirket-kart-vkn` stilleri tamamlandı; sıkışık görünüm giderildi.
- Her firma artık bir **avatar rozeti** (gradyan), daha okunur iki satırlı bilgi (ad + VKN) ve sağda tür/yıl/star/ok göstergeleriyle kart halinde.
- Liste **kaydırılabilir** (`max-height: 340px`) — çok firma olduğunda taşma yerine iç kaydırma; hover/focus animasyonları ve tema değişkenleriyle uyumlu.
- Ölü CSS temizlendi (`.sirket-secim-buton`, `.sirket-mini-*`, `.sirket-ad`, `.sirket-ok`).

### Yük Altında Kararlılık (stress/spike testiyle bulundu)
- **Backend OOM-kill / restart döngüsü**: konteyner 1 GiB ile sınırlıyken JVM varsayılan `MaxRAMPercentage=25` ile heap'i **host** RAM'ine göre (4,15 GiB) hesaplıyordu; cgroup limitini göremediği için stress (~150–200 VU) ve spike (~100 VU) altında konteyner tekrar tekrar yeniden başlatılıyordu (hata %88 / %17; connection refused).
- `ENTRYPOINT` açıkça sabitlendi: `-Xms256m -Xmx1280m -Xss512k -XX:MaxMetaspaceSize=256m -XX:MaxDirectMemorySize=128m` (+`HeapDumpOnOutOfMemoryError`); healthcheck `start-period` 60s→90s.
- `docker-compose.yml` backend `mem_limit/memswap_limit` **1g→2g** (`.env` `BACKEND_MEM_LIMIT`), Tomcat thread havuzu `threads.max=100`; Hikari `maximum-pool-size` **30→50** (`validation-timeout=3000`), postgres `max_connections=100` ile uyumlu. Stress altında restart **%88 hata → %0** (100 VU spike).

### Sınırsız Listeleme Sorguları (bellek şişmesi / OOM kök nedeni)
- **`/api/dashboard` her açılışta 6.293 vadesi-yaklaşan faturayı entity olarak yüklüyordu** (~1 MB yanıt) — asıl OOM nedeni buydu. `findVadesiGecen`/`findVadesiYaklasan` artık `Pageable` ile sınırlandırılıyor; dashboard en çok **5** bildirim gösterir. Yanıt **999.475 → 5.821 byte** (171× küçülme).
- Alacak yaşlandırma toplamları artık DB aggregate ile hesaplanıyor (`toplamVadesiGecenKalan`, `toplamKalanVadeAraliginda`); tüm fatura listesi belleğe yüklenmiyor.
- Tahsilat tahsisi/hatırlatma ve yaşlandırma raporu için cari'ye özel sorgular: `findTahsilatEdilecekByCari`, `cariBazindaMaksGecikme` (native grup bazında `MAX(:bugun - vade_tarihi)`).
- `GunlukOzetService`, `AjandaService`, `YoneticiKokpitService`, `RaporService` ve `TahsilatService` (3 kullanım) aynı şekilde sınırlandırıldı.
- Backend **1150** test (0 hata) — mock imzaları yeni repository metotlarına göre güncellendi.

### Yük Testi Sonuçları (stress/spike/soak)
- **Spike (5→100 VU ani)**: %17,37 hata → **%0,1**, restart 0.
- **Load (20 VU, 6 dk)**: 9.348 istek, p95 **28 ms**, hata **%0** (regresyon yok).
- **Soak (20 VU, 30 dk)**: 186.698 istek, p95 **30 ms**, hata **%0**, restart 0, bellek stabil (740 MB) — sızıntı yok.
- **Stress (0→200 VU)**: 150–200 VU üzerinde HikariCP pool (50) doygunluğu ve heap sınırı; tek instance'ın bilinen kapasite sınırı (yatay ölçekleme gerekir). Detay: `docs/YUK-TESTI.md`.

## [1.32.0] - 2026-09-20 (Yük/Stres Testi ve Performans Düzeltmeleri)
### Yük Testi Altyapısı
- **k6** (Docker, `loadtest` profili) + senaryolar: `smoke`, `load`, `stress`, `spike`, `soak`, `write-flow`, `correctness` (`loadtest/`).
- **Veri üretici**: `scripts/generate-test-data.ps1` (izole "YUK TESTI" şirketi; 5k cari, 2k stok, 100k fatura + 300k kalem, 150k/200k hareket).
- `docs/YUK-TESTI.md`: çalıştırma, sonuçlar, eşikler ve temizlik.

### Kritik Performans/Dayanıklılık Düzeltmeleri (yük testiyle bulundu)
- **Bellekte sayfalama/çökme**: `FaturaRepository` sayfalı sorgularda `kalemler` koleksiyonunu fetch ediyordu (HHH90003004). Koleksiyon fetch kaldırıldı + `Fatura.kalemler` için `@BatchSize(50)`. Faturalar listesi **1.489 ms → 263 ms**, 100k fatura ile çökme giderildi.
- **Eşzamanlı fatura numarası mükerrerliği** (%13,8 hata): `sistem.seri_sayac` (V113) ile atomik `INSERT ... ON CONFLICT DO UPDATE ... RETURNING`; ayrıca mükerrer-numara retry yardımcısı (`MukerrerKayitRetry`, fatura/sipariş/teklif). Hata **%0**.
- **Cari bakiyesinde optimistic-lock çakışması** (%10,8 hata): oku-değiştir-yaz yerine atomik `UPDATE CariHesap SET bakiye = bakiye + :tutar`. Hata **%0**.

### Ölçülen Sonuçlar (tek makine)
- Load (20 VU, 6 dk): 9.260 istek, **p95 23 ms**, hata %0.
- POS yazma akışı (15 VU, 4,5 dk): 2.207 satış, **p95 48 ms**, hata **%0**.
- Doğruluk: oversell engellendi (stok 10 → tam 10 satış), idempotency tek kayıt.

### Testler
- Backend **1150**, frontend **720** test (0 hata).

## [1.31.0] - 2026-09-20 (Operasyon / Felaket Kurtarma Sertleştirmesi)
### PITR (Point-in-Time Recovery)
- PostgreSQL **WAL arşivleme** etkinleştirildi (`wal_level=replica`, `archive_mode=on`, `archive_timeout=60`); arşiv `./backups/wal-archive` altına yazılır.
- `scripts/pitr-basebackup.ps1`: periyodik `pg_basebackup` + saklama temizliği.
- `docs/OPERASYON.md`: adım adım PITR kurtarma runbook'u (base backup + WAL replay + `recovery_target_time`).

### Offsite Yedek
- `scripts/offsite-replicate.ps1`: rclone / scp / harici disk hedeflerine offsite kopya.
- `backups/` git dışında (WAL arşivi/logical dump staging).

### İzleme / Uyarılar
- Alertmanager **e-posta kanalı** (`ALERT_EMAIL_TO` + `SMTP_*`) eklendi; Slack ile birlikte çalışır, tanımsız kanal otomatik kaldırılır.
- Prometheus kural seti genişletildi: **DB bağlantı havuzu doygunluğu** ve **yüksek HTTP gecikmesi (p95)**.

### Testler
- Backend **1150**, frontend **720** test (0 hata); lint + i18n + build temiz.

## [1.30.0] - 2026-09-20 (Geri Bildirim Turu 2)
### Oturum Sayacı
- Sayaç **sağ üstte sabit** konuma taşındı (sol menüden kaldırıldı); son 10 dakikada kırmızı.
- **"+30 dk" uzat butonu yalnızca son 10 dakikada** görünür.

### Tek Oturum ("en son giriş kazanır")
- Kullanıcı başına tek geçerli oturum: yeni girişte önceki oturum otomatik iptal edilir; farklı cihaz/tarayıcıdaki eski token 401 ile düşer.
- `AktifOturumService`'e `session:aktif:<kullaniciId>` işaretçisi eklendi; `JwtAuthFilter` ve WebSocket `JwtChannelInterceptor` güncel jti'yi doğrular. Redis kesintisinde fail-open.

### Cari / Borçlandırma
- Hareket listelerinde (Cari Hesaplar + Hareketler + 360 kart) tutar **işareti açık** gösterilir: Tahsilat `+`, Ödeme/Borçlandırma `-` (borç artışı negatif).
- (Backend borçlandırma davranışı canlıda doğrulandı: 0 → +500 borç → **-500**; -1500 → -2000.)

### Cari Kart 360
- **Yeni "Hareketler" sekmesi**: tahsilat/ödeme/borçlandırma kayıtları (tür, tarih, tutar, açıklama) görünür. `CariKartDTO.sonHareketler` eklendi.

### Tahsilat — Toplu Mesaj
- "Tüm borçlulara mesaj" artık popup engelleyiciye takılmıyor: **borçlu listesi penceresi** açılır; her satırda WhatsApp düğmesi (doğrudan tıklama) ve "Listeyi Kopyala" ile panoya aktarma.

### Testler
- Backend **1150**, frontend **720** test (0 hata); lint + i18n + build temiz.

## [1.29.0] - 2026-09-20 (Kullanıcı Geri Bildirimleri: UX, Güvenlik, PDF)
### Dashboard
- Bugünkü Ödeme kartının sağındaki boş alan **Vadesi Geçen Fatura** ve **Vadesi Yaklaşan Fatura** kartlarıyla dolduruldu (mevcut `/api/dashboard` verisi kullanıldı, yeni sorgu yok).

### Hesap Makinesi
- **Klavye düzeltmesi**: tuş dinleyicisi artık `onMounted` ile kaydediliyor (bileşen `v-if` ile açıldığı için eski watcher hiç tetiklenmiyordu). İşlenen tuşlarda global kısayollara sızma engellendi.

### Oturum Güvenliği
- Oturum süresi **1 saat** (mutlak) olarak ayarlandı (`JWT_EXPIRATION_MS`).
- Başlıkta **kalıcı geri sayım**; son **10 dakikada kırmızı**, yanında **"+30 dk"** uzatma butonu.
- Yeni `POST /api/kullanicilar/oturum-uzat` ucu: mevcut bitişe 30 dk ekler (üst sınır 2 saat), yeni token üretip cookie'yi yeniler ve eski token'ı iptal eder.
- `tokenSuresiDolduMu` artık `sessionStorage`'ı da dikkate alıyor (beni hatırla kapalıyken de doğru çalışır).

### Cari Hesap Silme Güvenliği
- Silme **yalnızca ADMIN** (arayüzde toplu/tek silme ADMIN'e kısıtlandı; backend zaten ADMIN).
- **İşlem kaydı olan cari silinemez**: hareket, fatura, teklif, sipariş, satınalma siparişi, çek/senet, irsaliye, taksit ve stok hareketi kontrol edilir; engeller kullanıcıya birlikte raporlanır.
- Not, CRM aktivite/fırsat ve cari özel fiyat kayıtları cari ile **birlikte silinir**.
- Yeni `DELETE /api/cari-hesaplar/toplu-sil` (ADMIN): tek istekte toplu silme, her kayıt için sonuç/atlanma nedeni döner.
- Cari silme artık **denetim kaydına** yazılıyor.

### Fatura Gönderimi
- Yeni `GET /api/rapor/fatura/{id}/gorsel`: faturayı **PNG görsel** olarak üretir (PDFBox raster).
- Faturalar'da **"Fatura Görseli Gönder"**: görseli panoya kopyalar + indirir, WhatsApp sohbetini (telefon varsa) mesajla açar → yarı-otomatik gönderim.

### PDF Kalitesi (kapsamlı yeniden tasarım)
- Ortak düzen altyapısı: **metin kaydırma** (uzun ad/adres/açıklama taşmıyor), **sağa hizalı sayısal sütunlar**, zebra satırlar, tablo başlığının yeni sayfada yinelenmesi ve **sayfa numaralı alt bilgi**.
- **Gerçek şirket başlığı** (ad, vergi dairesi/no, adres, telefon, e-posta, logo) ve **müşteri/tedarikçi bloğu**; müşteriye basılan "Cari Hesap ID" kaldırıldı.
- **KDV dökümü**: Ara Toplam, İskonto, KDV, **Genel Toplam**; ödeme durumu seçeneğiyle Ödenen/Kalan.
- **Türkçe para biçimi** (1.234,56 ₺); tüm raporlar (fatura, sipariş, irsaliye, teslimat fişi, tablo raporları) yeni düzene geçti.
- Şablon seçenekleri PDF'e yansıyor: alt başlık, logo, **QR kod**, **imza kutusu**, ödeme durumu.

### Testler
- Backend **1145**, frontend **720** test (0 hata); lint + i18n + build temiz.

## [1.28.0] - 2026-09-20 (Güvenlik Yükseltmesi ve CI/CD Onarımı)
### Güvenlik
- **Spring Boot 3.2.12 → 3.5.16**: Tomcat, Spring Security, Spring Framework, Jackson kaynaklı CRITICAL/HIGH CVE'ler kapatıldı (özellikle `spring-security-web` CRITICAL ve `tomcat-embed-core` serisi).
- **Bağımlılık yükseltmeleri/pinleri**: MinIO 8.5.12→8.5.17, PostgreSQL 42.6.2→42.7.12, BouncyCastle 1.78.1→1.85; `dependencyManagement` ile Netty 4.1.137.Final, jose4j 0.9.6, async-http-client 2.16.1, amqp-client 5.34.0 sabitlendi; Tomcat `10.1.60`'a pinlendi.
- **Trivy taraması**: backend ve frontend'te CRITICAL/HIGH bulgu **0** (tek muafiyet gerekçeli: `CVE-2025-59952`, MinIO 8.6 okhttp5 uyumsuzluğu nedeniyle `.trivyignore`'da açıklandı).
- `MinioConfig`: zaman aşımı ayarları MinIO 8.5.x OkHttp 4.x API'siyle uyumlu hale getirildi.

### CI/CD Onarımı
- **Kök nedenler giderildi**: `docs:check` drift (AGENTS.md sayaçları), e2e dev server başlatılamaması (exit 7), Node 20 deprecation, Trivy yapılandırması.
- **Action sürümleri**: `checkout@v5`, `setup-java@v5`, `setup-node@v5`, `upload-artifact@v5`.
- **Node 22** (LTS) tüm frontend/e2e/docs job'larında.
- **Ayrı `docs` job'ı**: kök doküman senkron kontrolü frontend'den ayrıldı.
- **e2e**: dev server `127.0.0.1:5173` üzerinde `nohup` + health poll + hata halinde log artifact; Cypress `baseUrl` uyumlu hale getirildi.
- **security**: Trivy yalnızca `vuln` scanner + `.trivyignore` + `skip-dirs`; Gitleaks korunuyor.
- **backend**: `mvn -B clean verify -e`, başarısızlıkta coverage artifact.

### Test
- Backend **1143** test (Spring Boot 3.5.16 ile Postgres Testcontainers entegrasyon testi artık gerçekten çalışıyor; testteki `uk_cari_vergi_no_sirket` çakışması giderildi). Frontend **717** test. `docs:check` + i18n + lint + build temiz.

## [1.27.0] - 2026-09-20 (Faz 6 - Test Kapsamı ve Operasyon)
### Test Kapsamı
- **Yeni servis testleri (7)**: `BarkodService` (PNG imzası), `QRService`, `DepoStokService` (delta/negatif sıfırlama/varsayılan depo), `TeslimatGecikmeUyarisiService`, `GuncellemeService` (release/commit/hata), `DosyaDepolamaService` (yerel yazma/okuma/path traversal), `LlmClientService`.
- **Yeni controller testleri (6)**: `OnayAyariController`, `SiparisTakipController`, `StokDuzeltmeController` (`@Valid` + iş hatası), `ApiTokenController`, `PosTerminaliController`, `TeslimatController`.
- Backend testleri **1100 → 1143**.

### Kalite Kapıları
- **JaCoCo eşikleri yükseltildi**: instruction %50→%55, branch %30→%35, line %55→%60 (mevcut kapsam: ~%59/%39/%64).
- **Vitest eşikleri yükseltildi**: statements/lines %16→%22, functions %8→%15, branches %6→%14.

### Doküman
- **`docs/OPERASYON.md`**: ShedLock kilit tablosu ve takılma müdahalesi, idempotency izleme, transaction hijyeni, yedek/PITR gereksinimleri, sağlık izleme ve sürüm yükseltme adımları. README'den bağlandı.

## [1.26.0] - 2026-09-20 (Faz 5 - Transaction Hijyeni ve Dağıtık Idempotency)
### Mimari
- **Bildirimler commit sonrasına taşındı**: Fatura, sipariş, hareket, stok, teklif, teslimat ve masraf talebi akışlarındaki WebSocket/RabbitMQ bildirimleri ve kritik stok e-postaları yeni `AfterCommitExecutor` ile transaction commit edildikten sonra gönderiliyor. Böylece transaction yavaş dış servis için açık tutulmuyor ve rollback olan işlem için yanlış bildirim çıkmıyor.

### Idempotency (çok replikalı)
- **Dağıtık idempotency**: `X-Idempotency-Key` artık `IdempotencyService` ile yönetiliyor; Redis varsa `SET NX EX` (10 dk TTL) ile replikalar arası geçerli, Redis yoksa JVM içi yedeğe düşüyor. Aynı anahtarla eşzamanlı ikinci istek mükerrer fatura oluşturamaz; işlem hatasında kilit bırakılır.
- Frontend fatura oluşturmada `crypto.randomUUID()` ile anahtar üretip gönderiyor (ağ tekrarı/çift tıklama koruması).

### Frontend
- **Döviz kuru bayatlığı**: Kur API'sinden veri alınamazsa `dovizStore.bayat` işaretleniyor ve Döviz Çevirici'de uyarı gösteriliyor (sessiz varsayılan kullanımı bitti).
- **Kısayol çakışması giderildi**: `useKisayollar` artık aynı kısayolu birden fazla bileşenin kaydetmesine izin veriyor; bir bileşen kaldırıldığında diğerinin kısayolu bozulmuyor.
- **Erişilebilirlik**: İkon-only sil/düzenle düğmelerine `aria-label` eklendi.
- AGENTS.md test sayıları güncellendi (backend 1100 / frontend 717).

### Testler
- Backend 1100 test (IdempotencyService + fatura idempotency regresyonları), frontend 717 test (0 hata); lint + i18n + build temiz.

## [1.25.0] - 2026-09-19 (Faz 4 - Dayanıklılık ve Kaynak Güvenliği)
### Kaynak Sızıntıları
- **Redis bağlantı sızıntıları giderildi**: `LoginRateLimitFilter` her giriş denemesinde açılan bağlantıyı artık `try-with-resources` ile kapatıyor; `RedisHealthIndicator` ping hata verse bile bağlantıyı kapatıyor (aktüatör sağlık yoklaması bağlantı havuzunu tüketemez).
- **Dosya/akış sızıntıları**: TCMB kur çekimi, banka mutabakat CSV/Excel ayrıştırma, dosya depolama kopyalama ve resim magic-byte okuma akışları `try-with-resources` ile kapatıldı.

### Dayanıklılık
- **Fatura idempotency yarışı düzeltildi**: `X-Idempotency-Key` artık fatura oluşturulmadan **önce** rezerve ediliyor (`putIfAbsent`); eşzamanlı ikinci istek mükerrer fatura üretemiyor, başarısız oluşturmada rezervasyon serbest bırakılıyor.
- **MinIO zaman aşımları**: obje deposu istemcisine bağlantı/yazma/okuma zaman aşımı ve bağlantı yeniden deneme eklendi; sarkan MinIO işlemleri kaynak tüketmiyor.
- **RabbitMQ yayıncı yeniden deneme**: `spring.rabbitmq.template.retry` (3 deneme, exponential backoff) etkinleştirildi; yayın hatalarında mesaj kaybı azaltıldı.
- **Zamanlanmış iş sağlamlığı**: TCMB yanıtında USD yoksa NPE yerine kontrollü atlama; tekrarlayan fatura taramasında DB hatası tüm işi durdurmuyor; async görevler için yakalanmayan istisna loglayıcısı eklendi.

### Frontend
- **Global unhandled rejection yakalayıcı**: `unhandledrejection` olayı loglanıyor (AbortError hariç); store hataları sessizce kaybolmuyor.
- **Kritik görünümlerde hata dayanıklılığı**: Kategoriler, Notlar, Kasa, Stoklar, Satış, Raporlar, Cari Hesaplar yüklemeleri `allSettled`/try-catch ile birbirini engellemiyor.

### Testler
- Backend 1094, frontend 717 test (0 hata); lint + i18n + build temiz.

## [1.24.0] - 2026-09-19 (Faz 3 tamamlanma)
### Güvenlik / Girdi Doğrulama
- **@Valid kapsamı genişletildi**: Reçete, üretim emri, ajanda görev/hatırlatıcı, push abonelik, depo transferi, barkod tarama, şirket hedefi, 2FA ve stok düzeltme DTO'larına zorunluluk/aralık/uzunluk kısıtları eklendi; ilgili uç noktalara `@Valid` uygulandı. Push aboneliği iç içe `keys` alanı da doğrulanıyor; 2FA kodu 6 haneli desenle sınırlandı.

### Frontend
- **Sürüm geçişi veri temizliği**: Yeni sürüme geçişte şema değişebileceğinden eski offline satış kuyruğu, kayıtlı sepet ve `raspel_taslak_*` form taslakları otomatik temizleniyor (versiyonlu invalidation).
- PrimeVue zaten `PrimeVueResolver` ile on-demand import ediliyor (otomatik tree-shaking); ek değişiklik gerekmedi.

### Testler
- Backend 1094, frontend 717 test (0 hata); lint + i18n kontrolü temiz.

## [1.23.0] - 2026-09-19 (Faz 3 - Ölçeklenebilirlik ve Tutarlılık)
### Mimari / Ölçeklenebilirlik
- **ShedLock entegrasyonu**: 15 zamanlanmış iş (yedekleme, POS gün sonu, TCMB kurları, tekrarlayan fatura, hatırlatıcı, anomali tarama vb.) artık `@SchedulerLock` ile korunuyor. Yatay ölçeklemede (çok instance) her iş yalnızca bir düğümde çalışır; `sistem.shedlock` tablosu V111 ile eklendi.
- **Optimistic locking genişletildi**: `CariHesap` ve `Banka` bakiyelerine `@Version` eklendi (V112); `Stok`, `Kasa`, `Fatura` zaten korumalıydı. Eş zamanlı bakiye güncellemelerinde kayıp güncelleme (lost update) engellenir.
- **N+1 giderimi**: `Teklif`, `Satınalma Sipariş` listeleri kalem/stok/cari verilerini toplu sorgulara (IN + map) çevirdi; CSV alış faturası import'u stokları önden tek sorguyla yükleyip kod→stok map'i kullanıyor.

### Frontend Performans
- **i18n lazy yükleme**: İngilizce dil paketi (en.json, ~146 kB) başlangıç bundle'ından çıkarıldı; yalnızca dil değiştirildiğinde indiriliyor. Başlangıç `index` chunk'ı **534 kB → 390 kB** (gzip 166 → 119 kB) düştü.

### Testler
- Backend 1094, frontend 717 test (0 hata); lint + i18n kontrolü temiz.

## [1.22.0] - 2026-09-19 (Üretim Sertleştirmesi - Faz 2)
### Güvenlik
- **Varsayılan/zayıf parolalar prod'da reddedilir**: `ProdGuvenlikKontrolu` artık `postgres`, `raspel`, `raspelRedis2026`, `admin`, `123456` gibi bilinen zayıf değerlerle prod başlatmayı engelliyor (fail-fast); CORS joker (`*`) origin de reddediliyor.
- **Canlı kimlik bilgileri döndürüldü**: PostgreSQL, Redis ve RabbitMQ parolaları güçlü rastgele değerlerle değiştirildi (canlı ALTER/change_password + `.env`); uygulama varsayılanları (`application.properties`) artık boş — parola yalnızca ortam değişkeninden okunuyor.
- **Belge yükleme sertleştirildi**: Uzantı/MIME taklidine karşı magic-byte içerik doğrulaması (PDF/PNG/JPEG/GIF/BMP/WEBP/ZIP/Office/RTF; metinlerde NUL bayt reddi); indirme uç noktasında path traversal ve tenant dışı erişim kapatıldı (fail-closed); yükleme hatası artık iç detay sızdırmıyor.
- **Denetim kaydı tenant kilidi**: Şirket bağlamı olmadan denetim kaydı sorgusu artık tüm şirketlerin kayıtlarını döndürmüyor (boş sonuç + uyarı).
- **Hata mesajı sanitizasyonu**: Constraint ihlali yanıtları ham mesaj yerine alan adı + doğrulama mesajı döndürüyor.
- **Girdi doğrulama (S14 kısmi)**: Stok düzeltme, POS terminali, personel masraf talebi, stok/cari özel fiyat DTO'larına zorunluluk/aralık kısıtları ve ilgili uç noktalara `@Valid` eklendi.
- **Gitleaks kör noktaları kapatıldı**: `.env` yol muafiyeti ve zayıf parola değer muafiyeti kaldırıldı; artık commit edilen bir `.env`/zayıf parola taramada yakalanır.
- **Yedekleme betiği**: `scripts/backup.ps1` parolayı argv yerine ortam değişkeniyle geçiriyor.

### DevOps / Yapılandırma
- **Flyway**: prod profilinde `baseline-on-migrate=false` — geçmişi olmayan şemaya sessiz baseline uygulanması engellendi.
- **HTTP istemci zaman aşımı**: `RestTemplate` (5 sn bağlantı / 30 sn okuma) ve LLM istemcisi (10/120 sn) artık sarkma yapmıyor.
- SECURITY.md: yeni sertleştirmeler, zayıf parola politikası ve offsite yedek/PITR gereksinimleri belgelendi.

### Testler
- Backend 1094 test (0 hata); masraf talebi zorunlu alan doğrulaması için regresyon testi eklendi.

## [1.21.0] - 2026-09-19 (Üretim Sertleştirmesi - Faz 1)
### Güvenlik
- **Oturum iptali düzeltildi**: Kara liste TTL'i artık token'ın gerçek bitiş zamanına göre hesaplanıyor (sabit 30 gün yerine); Redis kesintisinde yerel iptal listesi devrede.
- **Kullanıcı bazlı brute-force koruması**: Giriş/2FA denemeleri hem IP hem kullanıcı adı (SHA-256) bazında sınırlandırılıyor; **şifre sıfırlama uçları** da korumaya dahil edildi.
- **PAT (API token) süresi ve iptali (V110)**: Token'lara 90 gün son kullanma ve oluşturma anındaki `tokenVersion` yazılıyor; süresi dolan veya parola değişiminden sonra eski token'lar reddediliyor.
- **Actuator kısıtı**: `/actuator/**` (health/prometheus hariç) artık yalnızca ADMIN.
- **AI yapılandırması**: Kaydetme/test/silme yalnızca ADMIN; Google/Gemini API anahtarı URL yerine `x-goog-api-key` header'ı ile gönderiliyor; sağlayıcı hata detayları istemciye sızdırılmıyor.
- **WebSocket auth sertleştirildi**: Token yalnızca httpOnly cookie'den okunuyor (query-string token kaldırıldı); CONNECT'te iptal/aktif/tokenVersion/şirket doğrulaması yapılıyor.

### Performans / Veri
- **V110**: 26 tenant/tarih/FK kolonu için eksik indeksler; `pos_gun_sonu(pos_id, tarih)` benzersiz kısıtı.
- **POS gün sonu atomikliği**: Zamanlanmış iş artık `TransactionTemplate` ile çağrılıyor; banka bakiyesi ve gün sonu kaydı tek transaction.

### DevOps
- **CI deploy kapısı**: `deploy` artık `backend + frontend + e2e + security` yeşil olmadan çalışmaz; workflow `permissions: contents: read`; deploy `environment: production` + `--wait` + smoke test.

### Testler
- Backend 1093 test (0 hata); WebSocket iptal/oturum regresyon testi eklendi.

## [1.20.0] - 2026-09-19 (Üretim Güvenliği Sertleştirmesi - Faz 0)
### Güvenlik
- **2FA bypass kapatıldı**: `giris-sirket` artık 2FA aktifken şifre adımından gelen (doğrulanmamış) token ile JWT üretmiyor; JWT yalnızca TOTP doğrulaması sonrası veriliyor.
- **Çapraz-tenant yazma/okuma engellendi**: Fatura (oluştur/güncelle/revize, stok hareketleri, fiyat geçmişi), İade, Stok Sayım, Stok Seri, Fiyat Listesi ve Kasa hareketlerinde ilişkili `stokId/cariHesapId/depoId` kayıtları isteğin şirketine karşı doğrulanıyor.
- **Banka mutabakatı tenant izolasyonu**: `listele`/`yukle`/`otomatikEslestir`/`eslestir`/`sil` artık banka ve fatura şirketini doğruluyor; öneri sorgusu yalnız isteğin şirketiyle sınırlı.
- **Veri importu transaction hatası giderildi**: CSV alış faturası/stok importunda controller seviyesindeki `@Transactional` kaldırıldı; satır hataları paylaşılan transaction'ı rollback-only yapmıyor.
- **Frontend**: axios retry artık yalnız idempotent metotlarda (POST tekrarları mükerrer fatura/tahsilat oluşturamaz); çıkışta hassas yerel kayıtlar (offline sepet kuyruğu, taslaklar) ve SW önbelleği temizleniyor; sohbet dosya bağlantılarında `javascript:` şema doğrulaması.
- **Güvenlik başlıkları**: `Permissions-Policy` barkod tarayıcı için `camera=(self)` yapıldı.

### DevOps
- **HTTP→HTTPS zorunlu**: port 80'deki tüm istekler (APP_DOMAIN dahil) HTTPS'e yönlendiriliyor; kimliksiz `adminer-http` router'ı kaldırıldı.
- **Adminer** artık `debug` profili ile çalışıyor (production'da varsayılan kapalı) ve doğru ağa bağlandı.
- **CI bağımlılık güvenliği**: ölü `ExportMenu`/`xlsx` (yüksek CVE, fix yok) kaldırıldı; `brace-expansion` override'ı kaldırıldı; `npm audit --omit=dev --audit-level=high` yeniden **0 zafiyet**.

### Testler
- Backend: 2FA bypass regresyon testleri + çapraz-tenant fatura stoğu reddi testi. Toplam 1092 test (0 hata).

## [1.19.1] - 2026-09-19 (Bozuk Türkçe Karakter Onarımı, İkonlar, KDV/BA-BS)
### Düzeltmeler
- **Bozuk Türkçe karakterler (mojibake) onarıldı**: Demo verilerinin UTF-8 yerine ANSI okunmasıyla oluşan `YÄ±ldÄ±z GÄ±da` türü kayıtlar cari/stok/not/görev/sipariş/masraf/izin/teslimat/fatura metin alanlarında düzeltildi.
- **Eksik ikonlar**: PrimeIcons'ta bulunmayan 9 ikon geçerli karşılıklarıyla değiştirildi — özellikle **Entegrasyonlar** sekmesi (`pi-plug` → `pi-link`), ayrıca `pi-exchange`→`pi-sync`, `pi-rocket`→`pi-bolt`, `pi-calendar-week/star`→`pi-calendar/calendar-plus`, `pi-file-archive`→`pi-file`, `pi-user-check`→`pi-user-edit`, `pi-arrow-up-arrow-down`→`pi-arrow-right-arrow-left`.
- **KDV Beyannamesi & BA/BS**: geçersiz dönem (`2026-13` gibi) artık 500/hata bildirimi yerine anlamlı **400** mesajı döndürür; dönem girişi serbest metin yerine **ay seçici** oldu ve iki rapor bağımsız yükleniyor (biri hata verse diğeri görünür).

## [1.19.0] - 2026-09-19 (Şoför Saha Portalı Erişimi, Okunabilirlik, Demo Veri)
### Eklenenler
- **Şoför (DRIVER) artık Saha Portalı'na erişebilir**: router ve kenar menü allowlist'ine `/saha-portali` eklendi; saha portalının kullandığı uçlara (siparişler, izin, masraf, notlar, ajanda, stoklar, cari hesaplar, tahsilat, belgeler, bildirimler, şirket) DRIVER rolü eklendi.
- **Demo veri seti**: test/gösterim için cariler, stoklar, faturalar (şoföre atanmış teslimatlar), siparişler, personel (şoför/saha bağlı), izin, masraf, notlar ve görevler eklendi.

### Düzeltmeler
- **Fatura "Ürün Seç" listesi okunabilirliği**: açılır liste öğelerindeki sabit açık renk (`#f1f5f9`/`#94a3b8`) tema değişkenlerine bağlandı; açık temada ürün ad/fiyat artık okunur.
- **Yetki (403) sayfasına düşme**: kenar menüdeki onay sayaçları şoför/saha kullanıcıları için artık çağrılmıyor; global 403 yakalayıcısı arka plan isteklerinde kullanıcıyı zorla `/yetki-reddi` sayfasına yönlendirmiyor (rol kaynaklı 403'ler yalnızca bildirim olarak gösterilir, rota erişimi router guard'ında kalır). Bu, şoför/portal girişinde görülen "yetki/404" ekranını giderir.

## [1.18.1] - 2026-09-19 (E2E Test Düzeltmesi)
### Düzeltmeler
- **Saha tahsilatı**: `POST /api/tahsilat` yetkisine `USER` rolü eklendi. Saha personeli (role USER) artık saha portalından tahsilat kaydedebilir (önce yalnız ADMIN/MUHASEBE idi ve 403 dönüyordu).
- Uçtan uca doğrulama: fatura→şoför teslimat atama→zorunlu dijital imza→teslimat fişi PDF→fatura teslim senkronu; saha sipariş imzalı teslim→teslim edildi; saha tahsilat; şoför yetki izolasyonu (403). Tümü başarılı.

## [1.18.0] - 2026-09-19 (Kağıtsız Dijital Teslimat & Tam Kapsamlı Saha Portalı)
### Eklenenler
- **Dijital teslimat fişi (kağıtsız)**: Teslimatlar ekranında şoför, teslim alan adı + **dijital imza (zorunlu)** ile teslimi tamamlar. İmza PNG olarak saklanır; `V109` ile `ticaret.teslimat` üzerine `teslim_alan_ad`, `teslim_imza_url`, `teslim_notu`, `teslim_konum`, `teslim_eden_ad` kolonları eklendi.
- **Birleşik teslim akışı**: Hem `Teslimatlar` (fatura bazlı) hem `Saha Portalı` (sipariş bazlı) aynı `ImzaPad` bileşenini ve `POST /api/deliveries/{id}/teslim` · `POST /api/deliveries/siparis/{siparisId}/teslim` uçlarını kullanır. Teslimde bağlı faturanın teslim durumu/eden/notu senkronlanır.
- **Teslimat fişi PDF**: `GET /api/deliveries/{id}/fis` — fatura kalemleri, teslim alan, şoför, tarih ve **imza görselini** içeren PDF; ekranda açılır/yazdırılır ve WhatsApp ile paylaşılabilir.
- **Saha Portalı modülleri**: Sahada **tahsilat** alma, **çok kalemli hızlı sipariş** (stok/raf sorgu + barkod), **ziyaret fotoğrafı + GPS**, **masraf fişi fotoğrafı**, **görev + hızlı not**, ve **performans/KPI** sekmesi.
- **Şoför erişim sertleştirmesi**: Router'da DRIVER için allowlist; şoför yalnızca teslimat/sohbet/not/belge/hesap ekranlarına erişir.
- **İzin talebi düzeltmesi**: Login yanıtına `personelId` eklendi (`LoginResponse`) — saha portalından izin talebi artık çalışır.

### Düzeltmeler
- Teslimat imza/foto yükleme DRIVER rolüyle uyumlu hale getirildi (`/api/uploads/teslimat-imzalari`).

### Eklenen Testler
- Backend: 1091 → 1095 (TeslimatService dijital teslim/sipariş/imza senaryoları). Frontend: 714 → 718.

## [1.17.0] - 2026-09-19 (Kullanım Kolaylaştırma, Tema, KVKK)
### Eklenenler
- **Cariye borçlandırma**: Cari hesaba manuel borç (dekont/finansman) ekleme — yeni `BORC` hareket türü (V-gerekmez) + cari kartından "Borçlandırma" dialogu; bakiye otomatik borç yönünde güncellenir.
- **Satışta kalem düzenleme ve çoklu fiyat**: Satış kalemleri artık satır içinde (ürün adı, adet, birim fiyat, KDV) düzenlenebilir; KDV oranı seçilebilir ve stok kartından gelir. Cari/ürün fiyat seviyeleri panelden uygulanabilir.
- **Sohbette yöneticiye özel mesaj silme**: Genel sohbet ve oda mesajları yalnızca ADMIN tarafından silinebilir; silme WebSocket ile tüm istemcilere anlık yansır.
- **Termal fiş 58/80mm ve kilo gösterimi**: POS fiş genişliği şirket ayarından seçilir; uzun ürün adları sarılır, toplam ağırlık (kg/ton) fişe eklenir.
- **Serbest renk seçici**: Vurgu rengi için özel renk seçimi; varsayılan aksan **petrol yeşili (#0F766E)** olarak güncellendi, mevcut presetler korundu.
- **KVKK uyumlu metinler**: Gizlilik Politikası (aydınlatma metni: veri sorumlusu, kategoriler, hukuki sebepler, aktarım, saklama, çerezler, m.11 hakları) ve Kullanım Şartları (taraflar, veri sorumluluğu, sorumluluk sınırı, fesih, uygulanacak hukuk) güncellendi.

### Düzeltmeler
- **Karlılık analizi menü aktifliği**: Alt yol açıkken üst menünün de aktif görünmesi engellendi (en uzun yol eşleşmesi).
- **Stok grubu filtresi**: Sabit/hardcoded seçenekler yerine gerçek verilerden gelen önerilerle çalışır hâle getirildi.
- **Cari sütun ayarları**: Sütun göster/gizle ve yoğunluk ayarı kalıcı olarak uygulanıyor.
- **Cari üzerinden "Fatura Kes"**: İlgili cari, fatura ekranında önceden seçili geliyor.
- **Toplu seçim**: Satır tıklaması yerine yalnızca onay kutusu ile seçim; yanlışlıkla seçim önlendi.
- **Yenilikler penceresi**: Sürüm başına yalnızca bir kez gösterilir (X/maske ile kapatılsa dahi).
- **Dashboard ikonu**: PrimeIcons'ta bulunmayan `pi-handshake` simgesi geçerli simgeyle değiştirildi.

### Eklenen Testler
- Backend: 1081 → 1091. Frontend: 710 → 714 (escpos sarma/ağırlık).

## [1.16.1] - 2026-09-19 (Beyaz Ekran Önleme & PWA Otomatik Kurtarma)
### Düzeltmeler
- **Beyaz ekran sorunu giderildi**: Eski service worker'ın bayat `index.html`/asset sunması engellendi. Gezinme istekleri artık **NetworkFirst** ile taze HTML alıyor.
- **Otomatik kurtarma**: Asset/chunk yükleme hatasında (`dynamically imported module`, `ChunkLoadError`) önbellek temizlenip tek seferlik yenilenir (`public/kurtarma.js`).
- **Sürüm uyumsuzluğu tespiti**: Build-time `__APP_VERSION__` ile eski önbellek tespit edilip temizlenir.
- **SW komut kanalı**: `SKIP_WAITING` / `CLEAR_CACHES` mesajları ile yeni service worker anında devreye alınır.

### Performans
- **Boşta route ön-yükleme**: Tarayıcı boşta iken en sık kullanılan görünümlerin (Panel, Faturalar, Cariler, Stoklar, Hızlı Satış, Tahsilat, Raporlar) chunk'ları arka planda indirilir; sayfa geçişleri anında açılır.

## [1.16.0] - 2026-09-19 (Güvenlik Sertleştirme, Dönem Kilidi, İskonto Motoru, CRM)
### Eklenenler
- **Çok kiracılı (multi-tenant) izolasyon sertleştirmesi**: `TenantChecker.check` fail-closed; maaş bordro, vardiya, stok düzeltme, veri aktarım ve kullanıcı servislerinde tenant sahiplik doğrulaması; cache anahtarları tenant bazlı; `tumunuGetir` fallback kaldırıldı.
- **Yedekleme/geri yükleme güvenliği**: Restore öncesi zorunlu ön-snapshot, tekil işlem kilidi ve şifre ile yeniden kimlik doğrulaması. Redis kalıcılığı (`appendonly` + volume).
- **Şifre sıfırlama akışı (V104)**: E-posta ile tek kullanımlık, 1 saat geçerli bağlantı (SHA-256 token) + yönetici panelinden hızlı sıfırlama; `/sifre-sifirla` sayfası.
- **Sunucu-taraflı fatura tasarımı & POS fiş ayarları (V105)**: Tasarım şablonu ve fiş ayarları şirket bazında saklanır; PDF üretiminde uygulanır.
- **Dönem kilidi & yıl sonu kapanışı (V106)**: Kilitli dönem belgeleri değiştirilemez; yıl sonu kapanışı dönemleri kilitler ve kapanış özetini saklar.
- **Gelişmiş fiyat/iskonto motoru (V107)**: Stok/cari/kategori/miktar aralığı ve tarih bazlı kademeli iskonto kuralları; fatura kaleminde otomatik uygulanır.
- **CRM Merkezi (V108)**: Lead yönetimi ve cariye dönüştürme, aktivite (arama/toplantı/e-posta/görev) takibi ve bütçe/hedef kitleli kampanyalar.
- **Gerçek gönderim durumu**: E-posta servisi gönderim sonucunu döndürür; SMTP yoksa "GÖNDERİLDİ" raporlanmaz. e-Fatura sahte onayı kaldırıldı.
- **Performans**: Rapor/liste uçlarında N+1 sorguları kaldırıldı (toplu stok/kalem/cari yükleme), export üst sınırı.
- **Prod sertleştirme**: Traefik TLS 1.2+ ve güçlü cipher suite'ler, API güvenlik başlıkları; nginx güvenlik başlıkları (CSP dahil) kalıtım sorunu giderildi; `APP_SECURITY_STRICT_DOMAINS` ile localhost origin reddi.

### Değişenler
- Giriş ekranı sol tanıtım paneli kompaktlaştırıldı; kısa ekranlarda içerik kaydırmadan görünür.
- Ölü kod temizliği: kullanılmayan servis/repository/API metotları, `FeatureFlagService`, `useCanliAyar` kaldırıldı.

### Eklenen Testler
- Backend: 1047 → 1081. Frontend: 687 → 710.

## [1.15.0] - 2026-09-02 (Pivot Rapor, Aktivite Akışı, İş Emri)
### Eklenenler
- **Dinamik pivot tablo**: `GET /api/raporlar/pivot` + Raporlar'da "Pivot Tablo" sekmesi. Satır (cari/ürün/kategori/tür/ödeme/ay), sütun ve değer (tutar/adet) seçilerek çapraz rapor.
- **Aktivite akışı**: Bildirimlere kullanıcı adı eklendi (V67) — "Ahmet yeni fatura kesti" görünür.
- **İş emri**: Siparişten iş emri oluşturup personele atama (`POST /api/siparisler/{id}/is-emri`, V67).
- **Yönetici Kokpiti tema düzeltmesi**: AI analiz kutusu ve header artık tema değişkenlerini kullanıyor (açık/koyu temada okunabilir).

### Eklenen Testler
- Backend: 831 → 832 (SiparisService iş emri).

## [1.14.0] - 2026-09-02 (Ölçeklenebilirlik & Büyük Veri Performansı)
### Eklenenler
- **Stok server-side filtre/pagination**: 5000+ kayıt için `GET /api/stoklar/filtreli` — arama, kategori, marka, stok grubu ve fiyat aralığı sunucu tarafında filtrelenir, lazy pagination + debounce ile.
- **Cari server-side filtre**: `GET /api/cari-hesaplar/filtreli` — arama, tür ve bakiye yönü sunucu tarafında.
- **Cari istatistik şeridi**: `GET /api/cari-hesaplar/ozet` — toplam kayıt, alacaklı ve borçlu tutarları.
- Stoklar ve Cariler artık tüm kayıtları çekmek yerine sayfalı çalışır (performans).

## [1.13.0] - 2026-09-02 (UX & Kullanım Kolaylığı)
### Eklenenler
- **Canlı senkron**: Fiş yazdırma ayarları sekmeler arası anlık senkronize olur (storage event).
- **Klavye kısayol rehberi**: `?` tuşuyla açılan kısayol paneli.
- **POS satış sonrası özet**: Satış tamamlanınca özet dialog (fatura no, toplam, ödenen, para üstü).
- **Para üstü hesaplama**: Nakit ödemede alınan tutara göre otomatik para üstü.
- **Sepet kaydet/yükle**: POS'ta sepeti kaydedip sonra geri yükleme.
- **Gün sonu (Z raporu)**: Kasa ekranında günlük satış adedi, nakit/kart/havale dağılımı ve kasa bakiyeleri.
- **Dashboard hızlı işlemler**: Hızlı Satış, Yeni Fatura, Kasa, Cari, Stok kısayol butonları.
- **Cari not önem derecesi**: Görüşme notlarına Normal/Yüksek/Kritik etiketi.

### Eklenen Testler
- Frontend: 160 → 163 (useCanliAyar).

## [1.12.0] - 2026-09-02 (POS & Cari Geliştirmeleri)
### POS (Hızlı Satış)
- **Ödeme yöntemi**: Nakit/Kart/Havale butonları.
- **Kasa seçimi**: Satış hangi kasaya işlendi seçilebilir; tahsilat otomatik kasa girişi olur (V65).
- **Son satışı iptal**: Tek tıkla son satışı iptal edip stoğu geri alma.
- **Müşteri bakiye/kredi limiti uyarısı**: Müşteri seçince borç/alacak ve limit aşımı uyarısı.
- **Günlük satış geçmişi**: "Bugün" sekmesiyle günün satışlarını görme.
- **Adet klavye girişi**: Sepette adedi doğrudan yazma.

### Cari Hesaplar
- **Hızlı işlem butonları**: Yeni Fatura, Tahsilat, Düzenle, Detay tek tıkla.
- **Bakiye durum rozeti**: Alacak/Borç renkli rozet.
- **Filtreler**: Tür (müşteri/tedarikçi) ve bakiye (alacaklı/borçlu) filtresi.
- **Toplu e-posta**: Seçili carilere toplu e-posta istemcisi açma.
- **Cariye özel fiyat**: Cari+ürün bazında özel fiyat tanımı (V66), satışta kullanılır.

### Eklenen Testler
- Backend: 830 → 831 (cariFaturalari).

## [1.11.0] - 2026-08-31 (Satış & Finans İyileştirmeleri)
### Eklenenler
- **Çoklu fiyat**: Bir ürüne birden fazla fiyat tanımı (`StokFiyat`, V64) — Perakende/Toptan/Kurumsal vb. Stok kartından yönetilir, POS satışında satıcı seçebilir.
- **Cari geçmiş ürünler**: Cari hesap detayında "Geçmişte Aldığı Ürünler" paneli (hover/tıklama ile).
- **Cari-ürün fiyat geçmişi**: `GET /api/faturalar/cari/{cariId}/stok/{stokId}/fiyat-gecmisi` — carinin bir ürünü geçmişte hangi fiyattan aldığını listeler.
- **Kasa aktarımı**: `POST /api/kasalar/aktar` — kasalar arası para transferi (her iki taraf için hareket kaydı).
- **POS tam ekran düzen**: Hızlı satış sayfası tam genişlikte ve daha ferah düzenlendi.

### Eklenen Testler
- Backend: 825 → 830 (StokService çoklu fiyat, KasaService aktarım).

## [1.10.0] - 2026-08-31 (POS / Hızlı Satış İyileştirmeleri)
### Eklenenler
- **Global barkod girişi**: Hızlı Satış'ta her an aktif barkod input'u (Enter ile ekleme + autofocus); USB barkod tarayıcıyla kesintisiz okuma.
- **Sürekli okuma modu**: Kameralı barkod okuyucu artık "sürekli mod" ile art arda okuma yapabiliyor (aynı kodu tekrar okumayı engelleyen debounce).
- **Sunucu-taraflı barkod arama**: Barkod yerel listede bulunamazsa `GET /api/stoklar/ara` ile backend'de aranır.
- **Çok satanlar hızlı erişim**: `GET /api/stoklar/en-cok-satanlar` + POS'ta tek dokunuşla sepete eklenen çok satanlar paneli.
- **Offline satış kuyruğu**: Ağ yoksa satış localStorage kuyruğuna alınır; bağlantı gelince otomatik senkronize edilir.
- **ESC/POS termal yazıcı**: Fişi termal yazıcıya gönderme (WebUSB) + tarayıcı yazdırma fallback'i.
- **Stok hareketi batch kayıt**: Fatura kalemleri tek `saveAll` ile kaydedilir (kalem başına INSERT yerine).

### Eklenen Testler
- Backend: 823 → 825 (StokService.enCokSatanlar).
- Frontend: 158 → 160 (escpos fiş üretici).

## [1.9.0] - 2026-08-31 (Yeni Özellikler & Entegrasyon Katmanı)
### Eklenenler
- **E-Fatura GİB durum sorgulama**: `POST /api/e-fatura/{id}/durum-sorgula` — GİB/entegratörden güncel durum kodunu çeker; uç nokta yoksa yerel onay (simülasyon) ile 1200→1300 geçişi yapılır.
- **Rapor PDF dışa aktarım**: `GET /api/raporlar/butce-gerceklesen/pdf` — Bütçe vs Gerçekleşen raporunu PDF olarak indirir; `PdfRaporService.tabloRaporu` genel tablo render'ı eklendi.
- **REST API erişim token'ları**: Kişisel erişim token'ı (`raspel_pat_...`) üretimi/listeleme/silme (`/api/api-tokenlar`). Token SHA-256 hash olarak saklanır; `Authorization: Bearer raspel_pat_...` ile kimlik doğrulanır (V62).
- **Müşteri kayıp (churn) riski skorlama**: `GET /api/churn` — son işlem tarihine göre müşteri kayıp riskini 0-100 skorlar (YUKSEK/ORTA/DUSUK) ve aksiyon önerisi üretir.
- **Onay iş akışı eşikleri**: `GET/POST /api/onay-ayarlari` — modül bazlı (MASRAF/SATINALMA/IZIN) onay eşiği ve otomatik onay kuralı yapılandırması (V63). Masraf talepleri artık eşik altındaysa otomatik onaylanıp finans masraf modülüne işlenir.
- **Feature flag sistemi**: `FeatureFlagService` — `app.features.enabled/disabled` ile yeni özellikleri kademeli açma.
- **Tema "system" modu**: Karanlık/aydınlık tema artık işletim sistemi tercihine otomatik bağlanabilir (Oto modu).

### Eklenen Testler
- Backend: 795 → 823 (ApiTokenService, ChurnAnalizService, OnayAyariService, FeatureFlagService, EFatura durum sorgulama, masraf otomatik onay).
- Frontend: 157 → 158 (tema system modu).

## [1.8.0] - 2026-08-16 (Güvenlik & Ölçeklenebilirlik İyileştirmeleri)
### Düzeltmeler (güvenlik)
- **Tenant izolasyonu**: `GET /api/hareketler/son/{limit}`, `GET /api/hareketler/cari/{id}`, hareket filtreleme, `GET /api/stoklar/hareketler/tum`, stok hareketleri ve `GET /api/kategoriler/tur/{tur}` uç noktalarına firma filtresi/doğrulaması eklendi (önceden başka firmaların verilerini görebiliyordu).
- **Prod secret zorlaması**: `application-prod.properties`'te DB/SMTP/yedekleme secret'ları artık ortam değişkeni zorunlu (fail-fast); `ProdGuvenlikKontrolu` prod profilinde zayıf JWT_SECRET ile başlamayı engeller.

### İyileştirmeler
- **N+1 giderildi**: `StokService` tedarikçi adını artık batch (`findAllById`) çözer (liste başına N sorgu → 1 sorgu).
- **WebSocket broker seçeneği**: `app.websocket.relay-enabled=true` ile RabbitMQ STOMP relay (çok instance'ta senkron yayın); varsayılan bellek içi simple broker korunur.

## [1.7.1] - 2026-08-16 (Yedek Geri Yükleme & Hata Uyarısı)
### Eklenenler
- **Yedekten geri yükleme**: `POST /api/backups/restore/{filename}` + Yedekler ekranına "Geri Yükle" butonu (onaylı). `pg_dump` artık `--clean --if-exists` ile alındığı için geri yükleme mevcut veriyi temizleyip yazar.
- **Hata e-posta uyarısı**: `HataBildirimService` — sunucuda 500 hatası oluştuğunda firma e-postasına (veya `app.alert.email`) otomatik uyarı gönderir; spam'i önlemek için en az 5 dk arayla.

## [1.7.0] - 2026-08-16 (Bakım & Hata İzleme)
### Eklenenler
- **Sistem Durumu ekranı**: `/sistem-durum` sayfası — genel durum (UP/DOWN), uptime, sürüm, bellek/disk kullanımı, bileşen sağlığı (DB/Redis/RabbitMQ), yedekleme özeti ve tek tıkla yedek alma.
- **Hata kayıtları**: `HataLog` entity (V47); sunucudaki 500 hataları otomatik kaydedilir (tür, mesaj, uç nokta, firma) ve "Son Hatalar" bölümünde listelenir.
- `SistemDurumService` + `GET /api/sistem/durum` ve `GET /api/sistem/hata-log`.
- `GlobalExceptionHandler` 500 hatalarını artık kalıcı olarak kaydeder (isteğe bağlı enjeksiyon, test uyumlu).

## [1.6.1] - 2026-08-16 (Hata Düzeltmeleri)
### Düzeltmeler
- **İade güncelleme akışı**: `IadeService.guncelle` içindeki bozuk durum-geçiş mantığı düzeltildi (ters ternary `? null :` hatası). Artık TASLAK→TAMAMLANDI stoğu işler, TAMAMLANDI→IPTAL stoğu tersine çevirir.
- **Bildirim kuyruğu gerilemesi**: `BildirimService` yeniden yazılırken kaybolan RabbitMQ entegrasyonu (`kuyrugaGonder` + `RabbitTemplate`) geri eklendi; bildirimler artık hem DB'ye kaydedilir hem WebSocket'e hem de kuyruğa taşınır.
- **Bildirim testi**: `BildirimRepository` mock'u ve kalıcılık doğrulaması eklendi.
- **Sohbet**: Boş mesaj gönderimi engellendi (BusinessException).
- **Bildirim rozeti**: Yeni WebSocket bildirimi geldiğinde okunmamış sayacı artık artar.

## [1.6.0] - 2026-08-16 (Kullanıcı Dostu & Her Şey Tek Uygulamada)
### Eklenenler
- **Ekip içi sohbet**: `SohbetMesaj` + REST/WebSocket (gerçek zamanlı), `/sohbet` sayfası (V43).
- **Ajanda/takvim**: `GET /api/ajanda` (görev + fatura vade olayları), aylık takvim görünümü.
- **Onay akışı**: `/onaylar` sayfası (bekleyen izin + satın alma talepleri, tek tıkla onay/red).
- **Dosya yöneticisi**: `GET /api/belgeler` + `/belgeler` sayfası (yükleme, indirme, önizleme).
- **Cari/ürün görseli**: `foto_url` alanları (V44) + `POST /api/upload/foto`.
- **Bildirim merkezi**: `Bildirim` entity (V45) + geçmiş + okunmamış sayacı.
- **WhatsApp hatırlatma**: vade bildirimine `cariTelefon`, dashboard'da WhatsApp butonu.
- **Cari görüşme notları**: Not'a `cariHesapId` (V46) + cari detayında not bölümü.
- **Global arama**: belge (dosya) araması eklendi (12 varlık).
- **Komut paleti**: QuickSearch boşken hızlı komutlar (Yeni Fatura, Hızlı Satış, Sohbet...).
- **Geri al (undo)**: Stok silmeye "Geri Al" desteği.
- **Günlük özet e-postası**: `GunlukOzetService` (sabah 07:00, kritik stok + vadesi geçen fatura).
- **Rapor favori + parametre**: favorilere tarih aralığı parametresi kaydedilir.
- **Mobil onay**: Sidebar'da bekleyen onay sayacı rozeti.

### Zaten mevcut (ek kod gerekmedi)
- Özelleştirilebilir dashboard (widget göster/gizle), PWA offline (offline-first cache).

## [1.5.1] - 2026-08-15 (Cari Bakiye Yönü Tutarlılığı)
### Düzeltmeler
- **Cari bakiye kuralı birleştirildi**: Bakiye artık tek bir kural izler — **Alacak pozitif (+), Borç negatif (−)**.
  - `HareketService`: Tahsilat bakiyeyi **azaltır** (−), Ödeme bakiyeyi **artırır** (+) (önceden tersiydi).
  - `RaporService`: Cari ekstre ve yaşlandırma raporu yönü bu kurala göre düzeltildi (yaşlandırma artık alacakları listeler).
  - Fatura entegrasyonu (satış=alacak+, alış=borç−) zaten bu kuralla uyumluydu.
- **Frontend**: Dashboard "Vadesi Geçen Cari" artık pozitif bakiyeleri (alacak) listeler; bakiye grafiği ve etiketler "Alacak/Borç" olarak güncellendi; yaşlandırma raporu "Alacak Bakiyesi" olarak etiketlendi.

## [1.5.0] - 2026-08-15 (Alış/Satış Faturası & Tedarikçi Takibi Geliştirmeleri)
### Eklenenler
- **Cari bakiye entegrasyonu**: Fatura kesilince cari bakiyesi otomatik güncellenir (satış=alacak +, alış=borç −); iptalde ters işlem.
- **Satın alma siparişi → alış faturası**: `POST /api/satinalma-siparisler/{id}/faturaya-cevir`; sipariş kalemleri faturaya kopyalanır, stok artar.
- **Tedarikçi bazlı ürün raporu**: `GET /api/raporlar/tedarikci-urunler` + Raporlar'a tedarikçi filtreli "Tedarikçi Ürünleri" sekmesi.
- **Ağırlıklı ortalama maliyet**: Alış faturasında stok maliyeti son fiyat yerine ağırlıklı ortalama ile hesaplanır.
- **Depo seçimi**: Alış faturasına "Giriş Deposu" seçimi; ürünler ilgili depo stoğuna eklenir (V40).
- **Alış iadesi**: İade türü (SATIS/ALIS); alış iadesi stoğu düşürür (V41).
- **Alış faturası PDF**: Türüne göre "ALIŞ FATURASI"/"SATIŞ FATURASI" başlığı + tedarikçi/depo bilgisi.
- **Stok kartında tedarikçi**: Stok DTO'ya `tedarikciAd`, Stoklar ekranına "Tedarikçi" kolonu.
- **Kritik stok → tedarik önerisi**: Kritik stok ekranına tek tıkla satın alma talebi oluşturma.
- **Alış faturası CSV import**: `POST /api/import/alis-fatura` (faturaNo bazında gruplama, otomatik stok ekleme).
- **Dövizli alış faturası**: Faturaya `paraBirimi` (V42); yabancı para birimli alış faturasında birim fiyat TL'ye çevrilip stok maliyeti TL kaydedilir.
- **Ürün kârlılık raporu**: `GET /api/raporlar/urun-karlilik` + Raporlar'a "Ürün Kârlılığı" sekmesi (alış maliyeti vs satış fiyatı, kâr marjı).

### Eklenen Testler
- Backend: 7 yeni test (toplam 584 → 591).

## [1.4.1] - 2026-08-15 (Alış Faturası Stok Düzeltmesi)
### Düzeltmeler
- **Alış faturası stok yönü**: `FaturaService` satış faturalarında stoğu düşürüyor, alış faturalarında ise artık stoğa **ekliyor** (önceden her iki türde de yanlışlıkla stok düşülüyordu). Alış faturası kesildiğinde ürünün maliyet fiyatı (`fiyat`), tedarikçi fiyatı ve tedarikçi ID'si (`tedarikciId`) güncellenir; iptalde ters işlem uygulanır.
- **Fatura ekranı**: Cari etiketi türe göre "Tedarikçi (Fabrika)"/"Müşteri" olarak değişir; yardım metni alış faturasının stoğa eklendiğini açıklar.

### Eklenen Testler
- Backend: `FaturaServiceTest.faturaDurumGuncelle_alis_increasesStock` (toplam 583 → 584).

## [1.4.0] - 2026-08-15 (Faz 5 — İlk Kurulum & Demo Veri Kaldırma)
### Eklenenler
- **İlk kurulum akışı**: Sistem boşken (hiç firma yokken) giriş sayfası firma adı, vergi no, vergi dairesi, telefon, e-posta ve yönetici hesabı (kullanıcı adı/şifre) bilgilerini ister; kurulum sonrası otomatik giriş yapılır. `POST /api/kurulum/baslat` + `GET /api/kurulum/durum` (herkese açık).
- **Demo veriler kaldırıldı**: `IlkKullaniciInitializer` (varsayılan admin/admin123 + RasPel Şirketi) ve `DataSeeder` (ABC/DEF firmaları, demo kullanıcılar) kaldırıldı.
- **Giriş/ilk kurulum i18n**: `Giris.vue` tamamen `$t()` anahtarlarına taşındı (TR/EN), `giris` ve `kurulum` çeviri bölümleri eklendi.

### Eklenen Testler
- Backend: `KurulumServiceTest`, `KurulumControllerTest` (6 yeni test, toplam 577 → 583).

## [1.3.1] - 2026-08-15 (Faz 4 — Kalite ve Tutarlılık)
### Düzeltmeler
- **PrimeVue auto-import uyumu**: `@primevue/auto-import-resolver` sürümü `5.0.0` → `4.5.5`'e sabitlendi (`primevue@4.5.5` ile eşleşti); `vite.config.js`'teki `legacyResolver` geçici çözümü kaldırıldı.
- **Vitest uyumu**: `@vitest/coverage-v8` sürümü `3.2.x` → `4.1.10`'a yükseltildi (`vitest@4.1.10` ile eşleşti); `npm install` ERESOLVE çakışması giderildi.
- **DashboardServiceTest**: Eksik `faturaRepository` mock'u ve hatalı `sonHareketleriGetir` overload'ı düzeltildi (NPE giderildi).
- **Vardiya modülü**: Eksik `GET /api/vardiyalar/personel/{personelId}` endpoint'i eklendi (frontend `vardiyaAPI.getByPersonel` ile eşleşti).

### Eklenen Testler
- Backend: `MaasBordroServiceTest`, `MaasBordroControllerTest`, `VardiyaServiceTest`, `VardiyaControllerTest`, `DovizKuruControllerTest`, `BackupControllerTest`, `BelgeControllerTest`, `BildirimKuyrukConsumerTest` (29 yeni test, toplam 548 → 577).
- Frontend: `createCrudStore.spec`, `useTheme.spec`, `useYakinZamanda.spec`, `useLocale.spec` (18 yeni test, toplam 116 → 134).

### Eklenenler
- **RabbitMQ bildirim kuyruğu**: `RabbitMQConfig` (kuyruk/exchange/binding + JSON converter) ve `BildirimKuyrukConsumer` (@RabbitListener) eklendi; bildirimler WebSocket'in yanı sıra asenkron kuyruğa da taşınıyor (`app.rabbitmq.enabled=false` ile devre dışı bırakılabilir).
- **Dil değiştirici**: `useLocale` composable'ı ve Tema menüsüne TR/EN dil bölümü eklendi (İngilizce mod yeniden erişilebilir).

## [1.3.0] - 2026-07-26 (Faz 3 — Yeni Kurumsal Özellikler)
### Eklenenler
- **E-Fatura & E-İrsaliye Modülü**: UBL-TR 2.1 XML üretimi, ETTN UUID yönetimi, GİB durum takibi (`/api/v1/e-fatura`).
- **Döviz Kuru Yönetimi**: Günlük USD, EUR, GBP TCMB alış/satış kurları takibi, Redis cache entegrasyonu (`/api/v1/doviz-kurlari`).
- **E-Posta Bildirim Servisi**: `EmailService` ile zaman uyumsuz e-posta ve fatura bildirimleri.
- **İki Faktörlü Doğrulama (2FA)**: TOTP tabanlı 2FA secret ve QR kod URI üretimi (`/api/v1/kullanicilar/setup-2fa`).
- **DevOps & İzleme**: Docker isolated bridge networks (`frontend-net`, `backend-net`, `db-net`), Prometheus alerting kuralları (`alert.rules.yml`) ve Grafana dashboard şablonu.

## [1.2.0] - 2026-07-26 (Faz 2 — Yapısal İyileştirmeler)
### Değiştirilenler
- **App.vue Refactoring**: `App.vue` monolit yapısı `AppSidebar.vue`, `PasswordChangeModal.vue` ve `ErrorBoundary.vue` bileşenlerine ayrıştırıldı.
- **API Versioning**: Tüm REST API'lere `/api/v1/` sürüm öneki desteği eklendi.
- **Kod Kalitesi**: `package.json` ismi `raspel-erp` yapıldı; `.eslintrc.cjs` ve `.prettierrc` eklendi.

## [1.1.0] - 2026-07-26 (Faz 1 — Acil Güvenlik & Performans Düzeltmeleri)
### Güvenlik & Düzeltmeler
- **Redis Şifrelemesi**: Redis container ve backend bağlantısına şifre koruması eklendi.
- **Traefik Koruması**: Dashboard router `basicAuth` ile korundu.
- **Finansal Veri Bütünlüğü**: V19 migration ile kalan `DOUBLE PRECISION` kolonlar `NUMERIC(19,2)`'ye dönüştürüldü.
- **Fatura Numarası**: `Math.random()` yerine `AtomicLong` sıralı sayaç yapısına geçildi.
- **Performans**: CSV/Excel dışa aktarımlarından `Integer.MAX_VALUE` kaldırılarak OOM riski engellendi.
