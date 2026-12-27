-- V222__abonelik_pazarlama.sql
-- Faz 2: Abonelik Yonetimi (abonelik) + E-posta/SMS Kampanya Studyosu ve Pazarlama Otomasyonu (pazarlama).
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE SCHEMA IF NOT EXISTS abonelik;
CREATE SCHEMA IF NOT EXISTS pazarlama;

-- ---------------------------------------------------------------- abonelik: plan
CREATE TABLE IF NOT EXISTS abonelik.plan (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(200) NOT NULL,
    aciklama VARCHAR(500),
    tutar NUMERIC(19,2) NOT NULL DEFAULT 0,
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    periyot VARCHAR(20) NOT NULL,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_abonelik_plan_sirket ON abonelik.plan (sirket_id);

-- ---------------------------------------------------------------- abonelik: abonelik
CREATE TABLE IF NOT EXISTS abonelik.abonelik (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    abone_no VARCHAR(40) NOT NULL,
    cari_id BIGINT NOT NULL,
    plan_id BIGINT NOT NULL,
    baslangic_tarihi DATE NOT NULL,
    bitis_tarihi DATE,
    sonraki_fatura_tarihi DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    otomatik_yenile BOOLEAN NOT NULL DEFAULT TRUE,
    fiyat NUMERIC(19,2),
    periyot VARCHAR(20),
    kdv_orani NUMERIC(5,2),
    para_birimi VARCHAR(10),
    notlar VARCHAR(1000),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_abonelik_abone_no UNIQUE (sirket_id, abone_no)
);
CREATE INDEX IF NOT EXISTS idx_abonelik_durum ON abonelik.abonelik (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_abonelik_sonraki_fatura ON abonelik.abonelik (sirket_id, sonraki_fatura_tarihi);

-- ---------------------------------------------------------------- abonelik: fatura gecmisi
CREATE TABLE IF NOT EXISTS abonelik.abonelik_fatura (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    abonelik_id BIGINT NOT NULL,
    fatura_id BIGINT,
    fatura_numarasi VARCHAR(50),
    donem_baslangic DATE,
    donem_bitis DATE,
    tutar NUMERIC(19,2),
    durum VARCHAR(20),
    hata_mesaji VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_abonelik_fatura_abonelik ON abonelik.abonelik_fatura (sirket_id, abonelik_id);

-- ---------------------------------------------------------------- abonelik: olay
CREATE TABLE IF NOT EXISTS abonelik.olay (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    abonelik_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    aciklama VARCHAR(500),
    kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_abonelik_olay_abonelik ON abonelik.olay (sirket_id, abonelik_id, olusturma_tarihi DESC);

-- ---------------------------------------------------------------- pazarlama: sablon
CREATE TABLE IF NOT EXISTS pazarlama.sablon (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    tur VARCHAR(10) NOT NULL,
    konu VARCHAR(250),
    icerik TEXT,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_pazarlama_sablon_sirket ON pazarlama.sablon (sirket_id, tur);

-- ---------------------------------------------------------------- pazarlama: segment
CREATE TABLE IF NOT EXISTS pazarlama.segment (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    aciklama VARCHAR(500),
    min_bakiye NUMERIC(19,2),
    max_bakiye NUMERIC(19,2),
    il VARCHAR(50),
    etiket VARCHAR(100),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_pazarlama_segment_sirket ON pazarlama.segment (sirket_id);

-- ---------------------------------------------------------------- pazarlama: iletisim izni
CREATE TABLE IF NOT EXISTS pazarlama.iletisim_izni (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    onay BOOLEAN NOT NULL DEFAULT FALSE,
    iys_onayi BOOLEAN NOT NULL DEFAULT FALSE,
    abonelikten_cikti BOOLEAN NOT NULL DEFAULT FALSE,
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_iletisim_izni UNIQUE (sirket_id, cari_id)
);

-- ---------------------------------------------------------------- pazarlama: kampanya
CREATE TABLE IF NOT EXISTS pazarlama.kampanya (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    tur VARCHAR(10) NOT NULL,
    sablon_id BIGINT,
    segment_id BIGINT,
    konu VARCHAR(250),
    icerik TEXT,
    planlanan_tarih TIMESTAMP,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    toplam_alici INTEGER NOT NULL DEFAULT 0,
    gonderilen INTEGER NOT NULL DEFAULT 0,
    hata_sayisi INTEGER NOT NULL DEFAULT 0,
    hata_mesaji VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_pazarlama_kampanya_sirket ON pazarlama.kampanya (sirket_id, durum, olusturma_tarihi DESC);

-- ---------------------------------------------------------------- pazarlama: kampanya alici
CREATE TABLE IF NOT EXISTS pazarlama.kampanya_alici (
    id BIGSERIAL PRIMARY KEY,
    kampanya_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT,
    ad VARCHAR(255),
    eposta VARCHAR(200),
    telefon VARCHAR(40),
    token VARCHAR(80) UNIQUE,
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    hata_mesaji VARCHAR(500),
    gonderim_tarihi TIMESTAMP,
    acilma_tarihi TIMESTAMP,
    tiklama_tarihi TIMESTAMP,
    abonelikten_cikti BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_pazarlama_kampanya_alici_kampanya ON pazarlama.kampanya_alici (kampanya_id);
CREATE INDEX IF NOT EXISTS idx_pazarlama_kampanya_alici_token ON pazarlama.kampanya_alici (token);

-- ---------------------------------------------------------------- pazarlama: otomasyon
CREATE TABLE IF NOT EXISTS pazarlama.otomasyon (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    tetikleyici VARCHAR(30) NOT NULL,
    kanal VARCHAR(10) NOT NULL,
    sablon_id BIGINT,
    gecikme_saat INTEGER NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_pazarlama_otomasyon_sirket ON pazarlama.otomasyon (sirket_id, aktif);

-- ---------------------------------------------------------------- pazarlama: otomasyon calisma
CREATE TABLE IF NOT EXISTS pazarlama.otomasyon_calisma (
    id BIGSERIAL PRIMARY KEY,
    akis_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT,
    kayit_turu VARCHAR(20) NOT NULL,
    kayit_id BIGINT NOT NULL,
    durum VARCHAR(20) NOT NULL,
    hata_mesaji VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_otomasyon_calisma UNIQUE (akis_id, kayit_turu, kayit_id)
);
CREATE INDEX IF NOT EXISTS idx_otomasyon_calisma_akis ON pazarlama.otomasyon_calisma (akis_id, olusturma_tarihi DESC);

-- ---------------------------------------------------------------- yetkiler
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('ABONELIK_READ', 'Abonelik', 'Abonelik yonetimini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('ABONELIK_WRITE', 'Abonelik', 'Abonelik olusturma ve guncelleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('PAZARLAMA_READ', 'Pazarlama', 'Pazarlama kampanyalarini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('PAZARLAMA_WRITE', 'Pazarlama', 'Pazarlama kampanyasi olusturma ve guncelleme') ON CONFLICT (kod) DO NOTHING;

-- ---------------------------------------------------------------- least-privilege grant
DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA abonelik TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA abonelik TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA abonelik TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA abonelik
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA abonelik
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA pazarlama TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA pazarlama TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA pazarlama TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA pazarlama
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA pazarlama
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
