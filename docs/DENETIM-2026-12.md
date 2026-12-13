# Kapsamlı Denetim — Aralık 2026

Bu belge, proje genelinde yürütülen uçtan uca denetimin kapsamını, yöntemini ve
bulgularını izler. Amaç: kullanıcı akışlarının, frontend/backend sözleşmesinin,
veri doğruluğunun ve güvenliğin kanıta dayalı olarak doğrulanması.

## Kapsam

| Alan | Yöntem | Durum |
|---|---|---|
| Backend güvenlik, çok kiracılılık, yetki | Kod denetimi + hedefli test | Sürüyor |
| Frontend UX, erişilebilirlik, responsive | Kod denetimi + lint/vitest + görsel ölçüm | Sürüyor |
| API sözleşmesi (backend ↔ frontend) | Controller ↔ api modülleri karşılaştırması | Sürüyor |
| İş akışı / muhasebe doğruluğu | Servis + akış okuması, senaryo analizi | Sürüyor |
| Tasarım tutarlılığı | Boş/yükleme/hata + kart yüzeyi geçişi | Sürüyor |
| Regresyon | `mvn test`, `vitest`, Cypress (25 spec), Lighthouse | Bekliyor |

## İlkeler

- Her bulgu `dosya:satır` ve tekrar üretme adımıyla kaydedilir.
- Düzeltmeler küçük, geri alınabilir ve testle sabitlenmiş olur.
- Kullanıcıya görünen değişiklikler 320/390/768/1024/1440 ve açık/koyu temada doğrulanır.
- CI kapıları (lint, i18n:strict, design:check, vitest, Cypress, güvenlik) her turda yeşil kalır.

## Bulgular

_(Denetim raporları geldikçe öncelik sırasıyla eklenecek.)_

### Kritik

**B-K1 — İrsaliye → fatura dönüşümünde stok iki kez düşüyor.** `FaturaService.java:1393-1397`,
`IrsaliyeService.java:238,486`. `irsaliyeStokIslenmisMi()` yalnız `KESILDI` arıyor; yeni akış
`SEVK_EDILDI` yazıyor (V169 tüm eski kayıtları da taşımış). Sevk −10, fatura −10 daha, iptal +10 →
kalıcı −10. Testler elle `KESILDI` kurduğu için yakalanmıyor.

**B-K2 — Fatura durum makinesi deliği.** `KESILDI → TEKLIF` ters kayıt üretmiyor; sonra
`TEKLIF → KESILDI` stok/cari/kasayı ikinci kez uyguluyor (`FaturaService.java:902-949`).

**B-K3 — `stokIslemeAtla` istemciden geliyor.** `FaturaDTO.stokIslemeAtla` doğrudan
`@RequestBody`'den okunuyor → stok düşmeden sınırsız satış faturası kesilebiliyor
(`FaturaService.java:639`).

**B-K4 — Sevk sonrası irsaliye kalemleri düzenlenebiliyor.** `IrsaliyeService.guncelle`
kalemleri silip yeniden yazıyor; iptalde güncel (küçük) miktar geri ekleniyor → stok kaybı.

**F-K1 — Başarısız giriş yerel verileri siliyor.** `authStore` hata yolunda `cikisYap()` POS
sepetini ve `raspel_taslak_*` taslaklarını siliyor.

### Yüksek

- **F-K2** `/onay-ayarlari`, `/masraflar`, `/kritik-stok` için izin meta'sı yok.
- **F-K3** Kredi limiti akışı sunucunun Türkçe metnine bağlı (`includes('Kredi limiti')`).
- **B-Y1** Alış faturasında `odenenTutar` kasayı **artırıyor** (yön hatası).
- **B-Y2** Dövizli faturada kasa/banka kura çevrilmeden yazılıyor.
- **B-Y5** Satınalma tesliminde maliyet güncellenmiyor → marj/stok değerlemesi yanlış.
- **B-Y8** POS kuyruğunda idempotency anahtarı kullanıcı eyleminde üretilmiyor → mükerrer fatura.
- **B-Y9** Kuyruk başarısız kayıtta tıkanıyor (dead-letter yok).
- **B-Y10** Bordroda asgari ücret istisnası iki kez uygulanıyor.
- **F-Y2** Guard, yetkiler yüklenmeden izin veriyor (F5'te sayfa render).
- **F-Y5** Çevrimdışı kuyruk anahtarı satış başında üretilmiyor (mükerrer satış).
- **F-Y7** Sabit oturum sayacı başlık aksiyonlarının üstüne biniyor; `aria-live` her saniye okuyor.
- **F-Y1** `FormField` etiketleri kontrole bağlı değil (24 kullanım).

### Orta

- Dönem kilidi atlatma noktaları (fatura silme, çek/senet oluşturma, satınalma durum, sayım).
- Cari ekstre sentetik (peşin ödeme/iade hareketi yok); çek/senet tahsilinde satır kilidi yok.
- İzin bakiyesi/çakışma yok; bordro puantaj/fazla mesai okumuyor.
- EN arayüzde tarih/para `tr-TR` biçiminde; tema ilk boyamada sıçrıyor.

### Düşük

- 404 sayfasında iç içe etkileşim; şifre sıfırlama token'ı query string'de; gömülü metinler.


## Düzeltme günlüğü
_(Uygulanan düzeltmeler commit hash'i ve doğrulama kanıtıyla eklenecek.)_

| Alan | Durum | Kanıt |
|---|---|---|
| Başarısız girişte yerel veri koruma | Tamamlandı | authStore `cikisYap({temizle:false})`; 7 test |
| Guard yetki beklemesi + saha whitelist + menü paritesi | Tamamlandı | guard.spec 11 test, role-guard 7/7 |
| FormField etiket/hata bağları, oturum sayacı, F2/F4 guard, tema FOUC | Tamamlandı | FormField.spec 7 test, axe 0 ihlal |
| POS idempotency + kuyruk hata yönetimi | Tamamlandı | 3312 frontend testi, canlı 201/200 aynı fatura |
| Üretim/kullanıcı/şirket/rol/masraf tenant izolasyonu | Tamamlandı | 138 hedefli backend testi |
| Rate limit baypası + WebSocket default-deny | Tamamlandı | 42 hedefli test |
| Bordro çift asgari ücret istisnası | Tamamlandı | 18 test (5 altın senaryo) |
| Muhasebe hesap planı / proje `sirket_id` NULL | Tamamlandı | Controller + servis fail-closed guard |
| Hata gövdesi `kod`, `path`, `correlationId` | Tamamlandı | `GlobalExceptionHandler` |
| Fatura/irsaliye stok çift düşümü ve durum makinesi | Tamamlandı | 2550 izole test; H2 akış testleri |
| Satınalma maliyet/kısmi kabul/dönem kilidi | Tamamlandı | V188 + H2 (10→6 kabul) |
| İade/taksit/çek-senet bütünlüğü | Tamamlandı | 129 hedefli test |
| Alış/döviz kasa yönü | Tamamlandı | 8 test (kasa ±, TL karşılığı) |
| Belge tarihi + fiyat anlık görüntüsü (V189) | Tamamlandı | 14 yeni test |
| Cari ekstre/defter mutabakatı | Tamamlandı | V190 + 2574 backend testi; `bakiye == SUM(etki)` |
| İrsaliye formunda fiyat/KDV alanı | Tamamlandı | 3335 frontend testi |
| `sistem.rol` tenant modeli | Tamamlandı | V191 + 8 H2 testi (kiracı izolasyonu, şablon fallback, 404) |
| Satış faturası iptalinde stok kartı fiyat/tedarikçi ezilmesi | Tamamlandı | GIRIS dalı yalnız `ALIS`'ta fiyat/tedarikçi günceller; 84 test |
| Maliyet defterinde kaynak tipi (`MANUEL`) kaybı | Tamamlandı | `StokService.hareketEkle` kaynak tip/id'yi maliyet defterine geçirir |
| Commit sonrası cache temizliğinin sessizce kaybolması | Tamamlandı | `TransactionAwareCacheDecorator` hedef cache'e indirgenir; sevk/tahsilat sonrası bayat stok/cari okuması bitti |
| Stok kartı düzeltmesinde yön kaybı | Tamamlandı | Azaltma `CIKIS`, artırma `GIRIS` yazılır; depo stoğu da senkronlanır |
| İrsaliye kalem DTO'sunda `irsaliyeId` boş dönmesi | Tamamlandı | `entityToDTO` eşlemesi tamamlandı |
| Satınalma talep numarası sunucuda üretilmiyordu | Tamamlandı | `SAT-<şirket>-<yıl>` (`SeriNoServisi`); 1 test |
| Kabul edilmiş alış faturası iptalinde stok ikinci kez düşüyordu | Tamamlandı | V192 `fatura.stok_islendi`; iptal/yeniden kesme stok üretmez |
| Alış iadesinde kasa yönü tersti | Tamamlandı | ALIS iadesi kasa/banka **girişi** (GELIR/alacak); ters kayıt yön duyarlı |
| Satınalma faturasına sipariş bağı yazılmıyordu | Tamamlandı | V193 `fatura.satinalma_siparis_id` (satış `siparis_id` ile karışmaz); iptalde sipariş durumu geri döner |
| Kullanılmayan API uçlarının UI'a bağlanması | Backlog | — |
| Seri/lot iptal geri yüklemesi (fatura/irsaliye) | Tamamlandı | V194 `stok.seri_tuketim` defteri; iptalde seri `kalanMiktar` geri yükleniyor (canlı: 3→5) |
| Satış iadesinde (kısmi) seri eşlemesi | Tamamlandı | V195 `stok.seri_iade`; iade, kaynak belgenin tüketiminden son tüketilen seriyi geri yükler; iade iptalinde aynı seriler yeniden tüketilir |
| Depo transferi hareketlerinde kaynak bağı | Tamamlandı | `kaynakTip=TRANSFER, kaynakId=transferId`; canlıda iki hareket de bağlı (id 3) |
| Stok sayımının depo bazlı olması | Tamamlandı | V196 `stok_sayim.depo_id`; beklenen/fark depo stoğundan, toplam yalnız fark kadar değişir (canlı: 50→48→50) |
| Yıllık izin hakkı/bakiye takibi | Tamamlandı | V197 `personel.izin_hakki` + V198 `personel_izin.yillik`; kıdemden varsayılan hak, devir/override, onayda bakiye kontrolü |
| AI doğal dil sorgusunda null tarih parametresi | Tamamlandı | Tarih filtreleri `COALESCE(:x, alan)` desenine çevrildi (fatura, sayım, üretim, onay); Postgres 42P18 regresyon testi |
| Birleşik tedarikçi ödemesi (cari + kasa/banka) | Tamamlandı | `POST /api/hareketler` ODEME + `kasaId`/`bankaId` tek işlemde; çıkış `kaynakTip=ODEME`; iptal/güncelleme ters kayıt; UI ödeme dialogu |
| Üretim/maliyet akışı | Doğrulandı | Reçete→emir→tamamla: 20 birim hammadde tüketimi, 10 mamul, birim maliyet 20 |
| Kasa/çek-senet/İK akışları | Doğrulandı | Kasa gider/aktarım, çek tahsil+iptal, izin onayı, puantaj uçtan uca |

