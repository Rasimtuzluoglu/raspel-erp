-- V210__crm_musteri_zekasi.sql
-- CRM'yi musteri zekasi ve aksiyon merkezine genisletir:
-- profil/ozel gun, fiyat gecmisi, ziyaret, sikayet, anket, metrik snapshot,
-- risk sinyali, urun iliskisi, teklif donusum alanlari ve gorev kaynak bagi.
-- Tum degisiklikler geriye uyumludur; mevcut CRM/fatura/teklif verisi korunur.

ALTER TABLE ticaret.teklif
    ADD COLUMN IF NOT EXISTS donusum_tarihi TIMESTAMP,
    ADD COLUMN IF NOT EXISTS donusum_siparis_id BIGINT,
    ADD COLUMN IF NOT EXISTS donusum_fatura_id BIGINT;

UPDATE ticaret.teklif
SET donusum_tarihi = COALESCE(guncelleme_tarihi, olusturma_tarihi)
WHERE durum IN ('SIPARISE_DONUSTU', 'FATURALASTI')
  AND donusum_tarihi IS NULL;

ALTER TABLE sistem.ajanda_gorev
    ADD COLUMN IF NOT EXISTS kaynak_tur VARCHAR(30),
    ADD COLUMN IF NOT EXISTS kaynak_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_ajanda_gorev_kaynak
    ON sistem.ajanda_gorev (sirket_id, kaynak_tur, kaynak_id);

CREATE INDEX IF NOT EXISTS idx_fatura_sirket_cari_tarih_durum
    ON fatura.fatura (sirket_id, cari_hesap_id, tarih, durum);

-- Musteri profili (dogum gunu/ayi privacy-minimal; yil tutulmaz).
CREATE TABLE IF NOT EXISTS ticaret.crm_musteri_profil (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL,
    dogum_gunu INTEGER,
    dogum_ayi INTEGER,
    iletisim_izni BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_musteri_profil UNIQUE (sirket_id, cari_hesap_id)
);

CREATE INDEX IF NOT EXISTS idx_crm_musteri_profil_cari
    ON ticaret.crm_musteri_profil (cari_hesap_id);

CREATE TABLE IF NOT EXISTS ticaret.crm_ozel_gun (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    ay INTEGER NOT NULL,
    gun INTEGER NOT NULL,
    hatirlatma_gun_once INTEGER NOT NULL DEFAULT 3,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_crm_ozel_gun_tarih
    ON ticaret.crm_ozel_gun (sirket_id, ay, gun);
CREATE INDEX IF NOT EXISTS idx_crm_ozel_gun_cari
    ON ticaret.crm_ozel_gun (cari_hesap_id);

-- Cari ozel fiyat degisiklik gecmisi.
CREATE TABLE IF NOT EXISTS ticaret.crm_fiyat_gecmis (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL,
    cari_fiyat_id BIGINT,
    stok_id BIGINT,
    eski_fiyat NUMERIC(19, 2),
    yeni_fiyat NUMERIC(19, 2),
    kaynak VARCHAR(30) NOT NULL DEFAULT 'MANUEL',
    aciklama VARCHAR(500),
    degistiren_kullanici_id BIGINT,
    degisim_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_crm_fiyat_gecmis_cari
    ON ticaret.crm_fiyat_gecmis (cari_hesap_id, degisim_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_crm_fiyat_gecmis_sirket
    ON ticaret.crm_fiyat_gecmis (sirket_id, degisim_tarihi DESC);

-- Mevcut cari fiyatlarini baslangic kaydi olarak gecmise al.
INSERT INTO ticaret.crm_fiyat_gecmis (
    sirket_id, cari_hesap_id, cari_fiyat_id, stok_id, eski_fiyat, yeni_fiyat,
    kaynak, aciklama, degisim_tarihi
)
SELECT cf.sirket_id, cf.cari_hesap_id, cf.id, cf.stok_id, NULL, cf.fiyat,
       'BASLANGIC', 'Mevcut cari fiyati', cf.olusturma_tarihi
FROM cari.cari_fiyat cf
WHERE NOT EXISTS (
    SELECT 1 FROM ticaret.crm_fiyat_gecmis g WHERE g.cari_fiyat_id = cf.id
);

-- Musteri ziyaret takvimi.
CREATE TABLE IF NOT EXISTS ticaret.crm_ziyaret (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL,
    temsilci_id BIGINT,
    tur VARCHAR(30) NOT NULL DEFAULT 'OFIS',
    planlanan_tarih TIMESTAMP NOT NULL,
    gerceklesen_tarih TIMESTAMP,
    durum VARCHAR(20) NOT NULL DEFAULT 'PLANLANDI',
    notlar TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_crm_ziyaret_tarih
    ON ticaret.crm_ziyaret (sirket_id, planlanan_tarih);
CREATE INDEX IF NOT EXISTS idx_crm_ziyaret_cari
    ON ticaret.crm_ziyaret (cari_hesap_id);
CREATE INDEX IF NOT EXISTS idx_crm_ziyaret_temsilci
    ON ticaret.crm_ziyaret (temsilci_id, planlanan_tarih);

-- Musteri sikayet gecmisi.
CREATE TABLE IF NOT EXISTS ticaret.crm_sikayet (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL,
    baslik VARCHAR(200) NOT NULL,
    aciklama TEXT,
    kategori VARCHAR(50),
    oncelik VARCHAR(20) NOT NULL DEFAULT 'ORTA',
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    kaynak VARCHAR(30),
    atanan_kullanici_id BIGINT,
    cozum_notu TEXT,
    fatura_id BIGINT,
    siparis_id BIGINT,
    acilis_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    cozum_tarihi TIMESTAMP,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_crm_sikayet_cari
    ON ticaret.crm_sikayet (cari_hesap_id, acilis_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_crm_sikayet_durum
    ON ticaret.crm_sikayet (sirket_id, durum, oncelik);

-- Memnuniyet anketleri (NPS / CSAT) + tokenli davet + cevap.
CREATE TABLE IF NOT EXISTS ticaret.crm_anket (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    baslik VARCHAR(200) NOT NULL,
    aciklama TEXT,
    tur VARCHAR(20) NOT NULL DEFAULT 'NPS',
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_crm_anket_sirket
    ON ticaret.crm_anket (sirket_id, aktif);

CREATE TABLE IF NOT EXISTS ticaret.crm_anket_daveti (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    anket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT,
    token_hash VARCHAR(64) NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'OLUSTURULDU',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    son_gecerlilik_tarihi TIMESTAMP NOT NULL,
    tamamlanma_tarihi TIMESTAMP,
    olusturan_kullanici_id BIGINT,
    CONSTRAINT uq_crm_anket_daveti_token UNIQUE (token_hash)
);

CREATE INDEX IF NOT EXISTS idx_crm_anket_daveti_anket
    ON ticaret.crm_anket_daveti (anket_id, cari_hesap_id);

CREATE TABLE IF NOT EXISTS ticaret.crm_anket_cevap (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    anket_id BIGINT NOT NULL,
    davet_id BIGINT NOT NULL,
    cari_hesap_id BIGINT,
    puan INTEGER NOT NULL,
    yorum TEXT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_anket_cevap_davet UNIQUE (davet_id)
);

CREATE INDEX IF NOT EXISTS idx_crm_anket_cevap_sirket
    ON ticaret.crm_anket_cevap (sirket_id, olusturma_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_crm_anket_cevap_cari
    ON ticaret.crm_anket_cevap (cari_hesap_id);

-- Gecelik hesaplanan musteri metrik snapshot'i.
CREATE TABLE IF NOT EXISTS ticaret.crm_musteri_metrik (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL,
    temsilci_id BIGINT,
    son_alisveris_tarihi DATE,
    gecen_gun INTEGER,
    fatura_sayisi INTEGER NOT NULL DEFAULT 0,
    alisveris_sayisi INTEGER NOT NULL DEFAULT 0,
    toplam_ciro NUMERIC(19, 2) NOT NULL DEFAULT 0,
    toplam_maliyet NUMERIC(19, 2) NOT NULL DEFAULT 0,
    brut_kar NUMERIC(19, 2) NOT NULL DEFAULT 0,
    kar_marji_yuzde NUMERIC(8, 2),
    maliyet_verisi_tam BOOLEAN NOT NULL DEFAULT FALSE,
    ortalama_siparis_tutari NUMERIC(19, 2) NOT NULL DEFAULT 0,
    medyan_siparis_tutari NUMERIC(19, 2) NOT NULL DEFAULT 0,
    ortalama_alisveris_araligi_gun NUMERIC(8, 2),
    aralik_degiskenligi_yuzde NUMERIC(8, 2),
    aylik_siparis_sikligi NUMERIC(8, 2),
    son90_siparis_sayisi INTEGER NOT NULL DEFAULT 0,
    onceki90_siparis_sayisi INTEGER NOT NULL DEFAULT 0,
    siparis_trend_yuzde NUMERIC(8, 2),
    ltv_gerceklesen NUMERIC(19, 2) NOT NULL DEFAULT 0,
    ltv_tahmini_12ay NUMERIC(19, 2) NOT NULL DEFAULT 0,
    risk_seviyesi VARCHAR(20) NOT NULL DEFAULT 'DUSUK',
    risk_skoru INTEGER NOT NULL DEFAULT 0,
    risk_guveni VARCHAR(20) NOT NULL DEFAULT 'DUSUK',
    risk_gerekceleri TEXT,
    gecikme_orani NUMERIC(8, 2),
    beklenen_aralik_gun NUMERIC(8, 2),
    aktif_risk_sinyali_id BIGINT,
    acik_risk_gorevi_var BOOLEAN NOT NULL DEFAULT FALSE,
    segment VARCHAR(40) NOT NULL DEFAULT 'GELISMEDE',
    segment_gerekce TEXT,
    bakiye NUMERIC(19, 2),
    kredi_limiti NUMERIC(19, 2),
    hesaplama_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    constraint uq_crm_musteri_metrik unique (sirket_id, cari_hesap_id)
);

CREATE INDEX IF NOT EXISTS idx_crm_musteri_metrik_risk
    ON ticaret.crm_musteri_metrik (sirket_id, risk_seviyesi, risk_skoru DESC);
CREATE INDEX IF NOT EXISTS idx_crm_musteri_metrik_segment
    ON ticaret.crm_musteri_metrik (sirket_id, segment);
CREATE INDEX IF NOT EXISTS idx_crm_musteri_metrik_temsilci
    ON ticaret.crm_musteri_metrik (sirket_id, temsilci_id);

-- Kayip riski sinyali (kesin kayip degil, gecmis veriye dayali sinyal).
CREATE TABLE IF NOT EXISTS ticaret.crm_risk_sinyali (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL,
    temsilci_id BIGINT,
    tur VARCHAR(30) NOT NULL DEFAULT 'ALISVERIS_RITMI',
    seviye VARCHAR(20) NOT NULL,
    skor INTEGER NOT NULL,
    guven VARCHAR(20) NOT NULL DEFAULT 'ORTA',
    gecikme_orani NUMERIC(8, 2),
    gecen_gun INTEGER,
    beklenen_aralik_gun NUMERIC(8, 2),
    son_alisveris_tarihi DATE,
    gerekceler TEXT,
    durum VARCHAR(30) NOT NULL DEFAULT 'ACIK',
    tespit_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    kapanis_tarihi TIMESTAMP,
    kapanis_nedeni VARCHAR(300),
    gorev_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_crm_risk_sinyali_cari
    ON ticaret.crm_risk_sinyali (sirket_id, cari_hesap_id, durum);
CREATE INDEX IF NOT EXISTS idx_crm_risk_sinyali_durum
    ON ticaret.crm_risk_sinyali (sirket_id, durum, seviye, skor DESC);

-- Birlikte satin alinan urun iliskileri (gecelik oneri motoru girdisi).
CREATE TABLE IF NOT EXISTS ticaret.crm_urun_iliskisi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    urun_a_id BIGINT NOT NULL,
    urun_b_id BIGINT NOT NULL,
    birlikte_adet INTEGER NOT NULL DEFAULT 0,
    guven NUMERIC(8, 4),
    hesaplama_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_crm_urun_iliskisi UNIQUE (sirket_id, urun_a_id, urun_b_id)
);

CREATE INDEX IF NOT EXISTS idx_crm_urun_iliskisi_a
    ON ticaret.crm_urun_iliskisi (sirket_id, urun_a_id, birlikte_adet DESC);
