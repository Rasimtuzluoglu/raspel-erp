-- V228__e_belge_voip.sql
-- Faz 8: e-Belge (e-Defter / e-SMM) entegrator ayarlari ve VoIP/CTI (tikla-ara, webhook, cagri kaydi).
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE SCHEMA IF NOT EXISTS ebelge;
CREATE SCHEMA IF NOT EXISTS voip;

-- ================================================================ ebelge
CREATE TABLE IF NOT EXISTS ebelge.ayar (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL UNIQUE,
    entegrator_adi VARCHAR(150),
    api_url VARCHAR(300),
    api_anahtar VARCHAR(500),
    ortam VARCHAR(20) NOT NULL DEFAULT 'TEST',
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ebelge.edefter (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    defter_no VARCHAR(40) NOT NULL,
    donem_yil INT NOT NULL,
    donem_ay INT NOT NULL,
    defter_turu VARCHAR(20) NOT NULL DEFAULT 'YEVMIYE',
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    toplam_borc NUMERIC(19,2) NOT NULL DEFAULT 0,
    toplam_alacak NUMERIC(19,2) NOT NULL DEFAULT 0,
    kayit_sayisi INT NOT NULL DEFAULT 0,
    aciklama VARCHAR(500),
    gonderim_tarihi TIMESTAMP,
    entegrator_yanit TEXT,
    hata_mesaji TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_ebelge_edefter_no UNIQUE (sirket_id, defter_no)
);
CREATE INDEX IF NOT EXISTS idx_ebelge_edefter_donem ON ebelge.edefter (sirket_id, donem_yil, donem_ay);

CREATE TABLE IF NOT EXISTS ebelge.esmm (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    smm_no VARCHAR(40) NOT NULL,
    musteri_cari_id BIGINT,
    musteri_ad VARCHAR(250) NOT NULL,
    musteri_vergi_no VARCHAR(20),
    musteri_adres VARCHAR(500),
    tarih DATE NOT NULL,
    kalemler_json TEXT NOT NULL,
    brut_tutar NUMERIC(19,2) NOT NULL DEFAULT 0,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    kdv_tutar NUMERIC(19,2) NOT NULL DEFAULT 0,
    net_tutar NUMERIC(19,2) NOT NULL DEFAULT 0,
    stopaj_orani NUMERIC(5,2) NOT NULL DEFAULT 0,
    stopaj_tutar NUMERIC(19,2) NOT NULL DEFAULT 0,
    tahsil_edilecek NUMERIC(19,2) NOT NULL DEFAULT 0,
    aciklama VARCHAR(500),
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    gonderim_tarihi TIMESTAMP,
    entegrator_yanit TEXT,
    hata_mesaji TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_ebelge_esmm_no UNIQUE (sirket_id, smm_no)
);
CREATE INDEX IF NOT EXISTS idx_ebelge_esmm_tarih ON ebelge.esmm (sirket_id, tarih);

CREATE TABLE IF NOT EXISTS ebelge.gonderim (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_turu VARCHAR(20) NOT NULL,
    belge_id BIGINT NOT NULL,
    istek_no VARCHAR(60) NOT NULL,
    durum VARCHAR(20) NOT NULL,
    mesaj TEXT,
    entegrator_adi VARCHAR(150),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_ebelge_gonderim_belge ON ebelge.gonderim (sirket_id, belge_turu, belge_id);

-- ================================================================ voip
CREATE TABLE IF NOT EXISTS voip.ayar (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL UNIQUE,
    saglayici VARCHAR(50) NOT NULL DEFAULT 'OZEL',
    api_url VARCHAR(300),
    api_anahtar VARCHAR(500),
    dahili_no VARCHAR(40),
    arama_yetkisi BOOLEAN NOT NULL DEFAULT TRUE,
    gelen_webhook_anahtari VARCHAR(80) NOT NULL UNIQUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS voip.cagri (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cagri_no VARCHAR(40) NOT NULL,
    yon VARCHAR(10) NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'BASLATILDI',
    karsi_taraf VARCHAR(60),
    karsi_ad VARCHAR(200),
    musteri_cari_id BIGINT,
    kullanici_id BIGINT,
    dahili_no VARCHAR(40),
    baslangic_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    cevaplanma_tarihi TIMESTAMP,
    bitis_tarihi TIMESTAMP,
    sure_sn INT NOT NULL DEFAULT 0,
    kayit_url VARCHAR(500),
    notlar VARCHAR(500),
    saglayici VARCHAR(50),
    saglayici_cagri_id VARCHAR(120),
    disaridan_gelen_veri TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_voip_cagri_no UNIQUE (sirket_id, cagri_no)
);
CREATE INDEX IF NOT EXISTS idx_voip_cagri_baslangic ON voip.cagri (sirket_id, baslangic_tarihi);
CREATE INDEX IF NOT EXISTS idx_voip_cagri_karsi ON voip.cagri (sirket_id, karsi_taraf);
CREATE INDEX IF NOT EXISTS idx_voip_cagri_saglayici_id ON voip.cagri (sirket_id, saglayici_cagri_id);

CREATE TABLE IF NOT EXISTS voip.olay (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cagri_id BIGINT NOT NULL,
    olay VARCHAR(30) NOT NULL,
    aciklama VARCHAR(500),
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_voip_olay_cagri ON voip.olay (cagri_id);

-- ================================================================ yetkiler
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('EBELGE_READ', 'e-Belge', 'e-Defter ve e-SMM kayitlari ile entegrator ayarlarini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('EBELGE_WRITE', 'e-Belge', 'e-Defter/e-SMM olusturma, guncelleme, silme ve gonderim') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('VOIP_READ', 'VoIP', 'VoIP ayarlari ve cagri kayitlarini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('VOIP_WRITE', 'VoIP', 'VoIP ayarlari, tikla-ara, cagri durum ve not guncelleme') ON CONFLICT (kod) DO NOTHING;

-- ================================================================ least-privilege grant
DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA ebelge TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA ebelge TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA ebelge TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA ebelge
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA ebelge
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA voip TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA voip TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA voip TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA voip
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA voip
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
