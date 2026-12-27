-- V227__ozel_alan_otomasyon.sql
-- Faz 7: Ozel Alanlar / Form Duzeni ve Otomasyon Kural Motoru.
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE SCHEMA IF NOT EXISTS ozel_alan;
CREATE SCHEMA IF NOT EXISTS otomasyon;

-- ================================================================ ozel_alan
CREATE TABLE IF NOT EXISTS ozel_alan.alan (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    varlik_turu VARCHAR(40) NOT NULL,
    alan_kodu VARCHAR(60) NOT NULL,
    etiket VARCHAR(150) NOT NULL,
    alan_tipi VARCHAR(20) NOT NULL DEFAULT 'METIN',
    zorunlu BOOLEAN NOT NULL DEFAULT FALSE,
    varsayilan_deger VARCHAR(500),
    secenekler_json TEXT,
    dogrulama_json TEXT,
    sira INT NOT NULL DEFAULT 0,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_ozel_alan_kod UNIQUE (sirket_id, varlik_turu, alan_kodu)
);
CREATE INDEX IF NOT EXISTS idx_ozel_alan_sirket_varlik ON ozel_alan.alan (sirket_id, varlik_turu);

CREATE TABLE IF NOT EXISTS ozel_alan.deger (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    alan_id BIGINT NOT NULL,
    varlik_turu VARCHAR(40) NOT NULL,
    kayit_id VARCHAR(80) NOT NULL,
    deger TEXT,
    olusturan_kullanici_id BIGINT,
    guncelleme_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_ozel_alan_deger UNIQUE (alan_id, kayit_id)
);
CREATE INDEX IF NOT EXISTS idx_ozel_alan_deger_kayit ON ozel_alan.deger (sirket_id, varlik_turu, kayit_id);

CREATE TABLE IF NOT EXISTS ozel_alan.form_duzeni (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    varlik_turu VARCHAR(40) NOT NULL,
    bolumler_json TEXT NOT NULL,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_ozel_alan_form_duzeni UNIQUE (sirket_id, varlik_turu)
);

-- ================================================================ otomasyon
CREATE TABLE IF NOT EXISTS otomasyon.kural (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    kural_no VARCHAR(40) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    aciklama TEXT,
    varlik_turu VARCHAR(40) NOT NULL,
    olay VARCHAR(30) NOT NULL,
    kosullar_json TEXT,
    aksiyonlar_json TEXT NOT NULL,
    oncelik INT NOT NULL DEFAULT 100,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_otomasyon_kural_no UNIQUE (sirket_id, kural_no)
);
CREATE INDEX IF NOT EXISTS idx_otomasyon_kural_durum ON otomasyon.kural (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_otomasyon_kural_olay ON otomasyon.kural (sirket_id, varlik_turu, olay);

CREATE TABLE IF NOT EXISTS otomasyon.olay (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    olay_turu VARCHAR(80) NOT NULL,
    varlik_turu VARCHAR(40) NOT NULL,
    kayit_id VARCHAR(80) NOT NULL,
    olay VARCHAR(30) NOT NULL,
    veri TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    idempotency_key VARCHAR(160) NOT NULL,
    derinlik INT NOT NULL DEFAULT 0,
    hata_mesaji TEXT,
    deneme_sayisi INT NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    isleme_tarihi TIMESTAMP,
    CONSTRAINT uq_otomasyon_olay_idempotency UNIQUE (idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_otomasyon_olay_durum ON otomasyon.olay (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_otomasyon_olay_tarih ON otomasyon.olay (sirket_id, olusturma_tarihi);

CREATE TABLE IF NOT EXISTS otomasyon.calisma (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    kural_id BIGINT NOT NULL,
    kural_ad VARCHAR(250),
    olay_id BIGINT,
    tetikleyici_varlik VARCHAR(40),
    kayit_id VARCHAR(80),
    olay VARCHAR(30),
    mod VARCHAR(20) NOT NULL DEFAULT 'CANLI',
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    idempotency_key VARCHAR(200) NOT NULL,
    derinlik INT NOT NULL DEFAULT 0,
    tetikleyici_veri TEXT,
    sonuc TEXT,
    baslangic_tarihi TIMESTAMP,
    bitis_tarihi TIMESTAMP,
    hata_mesaji TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_otomasyon_calisma_idempotency UNIQUE (idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_otomasyon_calisma_kural ON otomasyon.calisma (sirket_id, kural_id);
CREATE INDEX IF NOT EXISTS idx_otomasyon_calisma_durum ON otomasyon.calisma (sirket_id, durum);

CREATE TABLE IF NOT EXISTS otomasyon.calisma_log (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    calisma_id BIGINT NOT NULL,
    kural_id BIGINT,
    aksiyon_tip VARCHAR(30) NOT NULL,
    hedef VARCHAR(120),
    basarili BOOLEAN NOT NULL DEFAULT TRUE,
    mesaj VARCHAR(600),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_otomasyon_calisma_log_calisma ON otomasyon.calisma_log (calisma_id);

-- ================================================================ yetkiler
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('OZEL_ALAN_READ', 'Ozel Alanlar', 'Ozel alan tanimlari, degerler ve form duzeni goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('OZEL_ALAN_WRITE', 'Ozel Alanlar', 'Ozel alan tanimlari, degerler ve form duzeni olusturma/guncelleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('OTOMASYON_READ', 'Otomasyon', 'Kural, olay ve calisma gecmisi goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('OTOMASYON_WRITE', 'Otomasyon', 'Kural, olay, kuyruk isleme ve dry-run islemleri') ON CONFLICT (kod) DO NOTHING;

-- ================================================================ least-privilege grant
DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA ozel_alan TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA ozel_alan TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA ozel_alan TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA ozel_alan
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA ozel_alan
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA otomasyon TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA otomasyon TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA otomasyon TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA otomasyon
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA otomasyon
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
