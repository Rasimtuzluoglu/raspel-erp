# RasPel ERP — API Kılavuzu

Swagger UI: `http://localhost:8081/swagger-ui.html` (production: `/swagger-ui.html`)

## Kimlik Doğrulama

Tüm endpoint'ler JWT Bearer token ister (giriş hariç).

```bash
# Giriş yap
curl -X POST http://localhost:8081/api/kullanicilar/giris \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123","companyName":"ABC Ön Muhasebe"}'

# Yanıttaki token'ı kullan
curl http://localhost:8081/api/cari-hesaplar \
  -H "Authorization: Bearer <token>"
```

> **Güvenlik:** Giriş başına IP başına 5 deneme / 60 saniye limiti vardır (429).

## Sayfalama

Liste endpoint'leri `page` ve `size` parametrelerini destekler:
```
/api/cari-hesaplar?page=0&size=50
```
Yanıt: `{ "content": [...], "totalElements": 123, "totalPages": 3, ... }`

## Ana Endpoint'ler

### Finans
| Metot | Yol | Açıklama |
|---|---|---|
| GET | `/api/cari-hesaplar` | Cari listesi (sayfalı) |
| POST | `/api/cari-hesaplar` | Cari oluştur |
| GET | `/api/cari-hesaplar/search?q=` | Cari ara |
| GET/PUT/DELETE | `/api/cari-hesaplar/{id}` | Detay / güncelle / sil |
| GET | `/api/faturalar` | Fatura listesi (yazdırma özeti dahil) |
| POST | `/api/faturalar` | Fatura oluştur (no otomatik). Karma/parçalı ödeme için `odemeler[]` (`odemeYontemi`: `NAKIT`/`KART`/`HAVALE`/`TAKSIT`/`VERESIYE`, `tutar`, opsiyonel `kasaId`/`bankaId`/`posTerminaliId`/taksit alanları) gönderilebilir; satır toplamı ödenecek tutara eşit olmalıdır. Fatura özet alanları (`odemeYontemi`, `odenenTutar`, `kalanTutar`, `odemeDurumu`) sunucuda satırlardan türetilir (`KARMA`, `ODENDI`/`KISMI_ODENDI`/`ODENMEDI`). |
| GET | `/api/faturalar/{id}/gecmis` | Fatura işlem geçmişi (oluştur/düzenle/durum/sil/yazdır) |
| POST | `/api/faturalar/{id}/yazdirma` | Yazdırma izi kaydet (`{format, yaziciAdi}`) |
| GET | `/api/bankalar`, `/api/kasalar` | Banka/kasa listeleri |
| GET | `/api/butceler`, `/api/masraflar` | Bütçe/masraf |

### Ticaret & Envanter
| Metot | Yol | Açıklama |
|---|---|---|
| POST | `/api/siparisler` | Sipariş oluştur (no otomatik) |
| GET | `/api/stoklar?page=&size=` | Stok listesi (sayfalı) |
| POST | `/api/stoklar` | Stok oluştur |
| GET | `/api/stoklar/ara?q=` | Stok ara |
| GET | `/api/depolar`, `/api/irsaliyeler`, `/api/iadeler` | Depo/irsaliye/iade |
| GET | `/api/adres-defteri?q=&tur=&etiket=` | Adres defteri (arama/filtre, sayfalı) |
| POST/PUT/DELETE | `/api/adres-defteri[/{id}]` | Adres defteri kaydı oluştur/güncelle/sil |
| GET | `/api/adres-defteri/turler`, `/api/adres-defteri/etiketler` | Filtre seçenekleri |

### Üretim
| Metot | Yol | Açıklama |
|---|---|---|
| GET | `/api/uretim/receteler` | Reçete listesi |
| POST | `/api/uretim/receteler` | Reçete oluştur |
| PUT | `/api/uretim/receteler/{id}` | Reçete güncelle (revizyon artar) |
| DELETE | `/api/uretim/receteler/{id}` | Reçete sil |
| GET | `/api/uretim/emirler` | Üretim emirleri |
| POST | `/api/uretim/emirler` | Üretim emri oluştur |
| POST | `/api/uretim/emirler/{id}/baslat` | Emri başlat (Taslak → Üretimde) |
| POST | `/api/uretim/emirler/{id}/tamamla` | Tamamla (kısmi üretim + fire + işçilik) |
| POST | `/api/uretim/emirler/{id}/iptal` | Emri iptal et |
| GET | `/api/uretim/emirler/{id}/gecmis` | Durum geçmişi |
| POST | `/api/uretim/emirler/{id}/satinalma-talebi` | Eksik hammaddeler için satınalma talebi |
| POST | `/api/uretim/emirler/siparisten/{siparisId}` | Siparişten üretim emri oluştur |
| GET | `/api/uretim/ihtiyac?urunId=&miktar=` | Hammadde ihtiyaç analizi |
| GET | `/api/uretim/ozet` | Üretim KPI özeti |


### Rapor & Denetim
| Metot | Yol | Açıklama |
|---|---|---|
| GET | `/api/dashboard` | Dashboard özeti (2 dk cache) |
| GET | `/api/raporlar/cari-ekstre` | Cari ekstre |
| GET | `/api/raporlar/gelir-gider` | Gelir/gider raporu |
| GET | `/api/raporlar/karlilik-analizi` | Gelişmiş kârlılık analizi (ciro/COGS/brüt kâr, aylık trend, grup kırılımı) |
| GET | `/api/raporlar/fatura-gecmis` | Fatura işlem/yazdırma geçmişi (filtreli; `/pdf` ve `/excel` dışa aktarım) |
| GET | `/api/rapor/fatura/{id}` | Fatura PDF |
| GET | `/api/rapor/fatura/{id}/onizleme` | Fatura PDF önizleme (inline, görsel) |
| GET | `/api/rapor/siparis/{id}` | Sipariş PDF |
| GET | `/api/audit-log` | Denetim logları (filtreli) |
| GET | `/api/anomaliler` | Anomali taraması |

### Sohbet
| Metot | Yol | Açıklama |
|---|---|---|
| GET/POST | `/api/sohbet` | Genel sohbet mesajları (gerçek zamanlı WebSocket) |
| POST | `/api/sohbet/dosya` | Genel sohbete dosya/görsel yükle (multipart) |
| POST | `/api/sohbet/odalar/{id}/dosya` | Odaya dosya/görsel yükle |
| POST | `/api/sohbet/ai-sorgu` | Doğal dil AI sorgusu (grafik/tablo yanıtı) |

### Sistem & Oturum
| Metot | Yol | Açıklama |
|---|---|---|
| POST | `/api/kullanicilar/cikis` | Çıkış (cookie temizlenir, oturum iptal edilir) |
| GET/POST/PUT/DELETE | `/api/donemler` | Dönem CRUD |
| PUT | `/api/donemler/{id}/aktif` | Dönemi aktif yap (diğerleri pasifleşir) |

### Dosya & Belge
| Metot | Yol | Açıklama |
|---|---|---|
| POST | `/api/import/stok` | CSV ile toplu stok (multipart) |
| POST | `/api/import/cari` | CSV ile toplu cari |
| POST | `/api/belgeler/yukle` | Kayda belge iliştir |
| GET | `/api/belgeler/kayit/{entityAdi}/{id}` | Kaydın belgeleri |
| POST | `/api/upload/sirket-logo` | Şirket logosu (PDF'lere gömülür) |

### Yedekleme
| Metot | Yol | Açıklama |
|---|---|---|
| POST | `/api/backups/manual?type=DAILY` | Manuel yedek |
| GET | `/api/backups` | Yedek listesi |
| GET | `/api/backups/download/{dosya}` | Yedek indir |
| DELETE | `/api/backups/{dosya}` | Yedek sil |

## Ortak Hata Formatı

```json
{ "timestamp": "2026-08-02T10:00:00", "message": "İnsan dostu mesaj", "status": 400 }
```

| HTTP | Anlam |
|---|---|
| 400 | Geçersiz istek / doğrulama hatası |
| 401 | Token yok / geçersiz |
| 403 | Yetki yok |
| 404 | Kaynak bulunamadı |
| 409 | Veri çakışması (mükerrer kayıt) |
| 429 | Rate limit aşıldı |

## Giriş, Passkey ve QR

### Giriş
`POST /api/kullanicilar/giris`
```json
{
  "username": "admin",
  "password": "••••••",
  "sirketKodu": "abc-holding",
  "rememberMe": false
}
```
- `sirketKodu` isteğe bağlıdır; girilirse yalnızca o şirket döner ve tek şirket varsa seçim ekranı atlanır.
- 2FA açıksa `twoFactorGerekli: true` ve `girisToken` döner.

### Passkey
| Metot | Yol | Açıklama |
|---|---|---|
| POST | `/api/kullanicilar/passkey/kayit/secenekler` | Kayıt seçenekleri (parola onayı) |
| POST | `/api/kullanicilar/passkey/kayit` | Passkey kaydı |
| GET | `/api/kullanicilar/passkeyler` | Kullanıcının passkey'leri |
| DELETE | `/api/kullanicilar/passkeyler/{id}` | Passkey sil |
| POST | `/api/kullanicilar/passkey/giris/secenekler` | Parolasız giriş seçenekleri |
| POST | `/api/kullanicilar/passkey/giris` | Parolasız giriş |
| DELETE | `/api/kullanicilar/{id}/passkeyler` | ADMIN: tümünü sıfırla |

### QR oturum onayı
| Metot | Yol | Açıklama |
|---|---|---|
| POST | `/api/kullanicilar/qr-oturum` | `{girisToken}` ile QR oluştur |
| GET | `/api/kullanicilar/qr-oturum/{token}` | Durum / kalan süre |
| GET | `/api/kullanicilar/qr-oturum/{token}/gorsel` | QR PNG |
| POST | `/api/kullanicilar/qr-oturum/{token}/onayla` | Telefondan onayla |
| POST | `/api/kullanicilar/qr-oturum/{token}/reddet` | Telefondan reddet |
| POST | `/api/kullanicilar/giris-qr-tamamla` | Masaüstünde girişi bitir |

### Sistem durumu
`GET /api/durum` (public) → `{ "durum": "UP", "surum": "1.36.0", "zaman": "..." }`

## WebSocket Bildirimleri

- Adres: `ws://localhost:8081/ws` (STOMP)
- Abonelik: `/topic/bildirimler/{sirketId}`
- Bildirim formatı: `{ tur, baslik, mesaj, tarih }`
