-- V223__dijital_imza_ocr.sql
-- Faz 3: Belge Arisi OCR (arsiv.belge_ocr), e-posta eki kaynagi (sistem.belge)
-- ve Dijital Imza (imza semasi). Genislet-only migration.

-- ---------------------------------------------------------------- yetkiler
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('IMZA_READ', 'Dijital Imza', 'Dijital imza zarflarini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('IMZA_WRITE', 'Dijital Imza', 'Dijital imza zarfi olusturma, guncelleme ve gonderim') ON CONFLICT (kod) DO NOTHING;

-- ---------------------------------------------------------------- sistem.belge: kaynak / e-posta meta
ALTER TABLE sistem.belge
    ADD COLUMN IF NOT EXISTS kaynak VARCHAR(20) NOT NULL DEFAULT 'MANUEL',
    ADD COLUMN IF NOT EXISTS eposta_gonderen VARCHAR(255),
    ADD COLUMN IF NOT EXISTS eposta_konu VARCHAR(500);

-- ---------------------------------------------------------------- arsiv.belge_ocr
CREATE TABLE IF NOT EXISTS arsiv.belge_ocr (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    durum VARCHAR(10) NOT NULL DEFAULT 'OK',
    fatura_no VARCHAR(80),
    tarih DATE,
    cari_adi VARCHAR(255),
    genel_toplam NUMERIC(19,2),
    kalemler_json TEXT,
    ham_metin TEXT,
    hata_mesaji VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_arsiv_belge_ocr UNIQUE (belge_id)
);
CREATE INDEX IF NOT EXISTS idx_arsiv_belge_ocr_sirket ON arsiv.belge_ocr (sirket_id, belge_id);

-- ---------------------------------------------------------------- imza semasi
CREATE SCHEMA IF NOT EXISTS imza;

CREATE TABLE IF NOT EXISTS imza.zarf (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama VARCHAR(1000),
    belge_id BIGINT,
    kaynak_turu VARCHAR(30) NOT NULL DEFAULT 'ARSIV_BELGE',
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    son_tarih TIMESTAMP,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    tamamlanma_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_imza_zarf_sirket ON imza.zarf (sirket_id, durum, olusturma_tarihi DESC);

CREATE TABLE IF NOT EXISTS imza.katilimci (
    id BIGSERIAL PRIMARY KEY,
    zarf_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    sira INTEGER NOT NULL DEFAULT 1,
    ad VARCHAR(200) NOT NULL,
    eposta VARCHAR(200) NOT NULL,
    telefon VARCHAR(40),
    rol VARCHAR(20) NOT NULL DEFAULT 'IMZACI',
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    token VARCHAR(80) UNIQUE,
    token_gecerlilik TIMESTAMP,
    gonderim_tarihi TIMESTAMP,
    imza_zamani TIMESTAMP,
    imza_ip VARCHAR(64),
    imza_hash VARCHAR(64),
    imza_dosya VARCHAR(255),
    red_nedeni VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_imza_katilimci_zarf ON imza.katilimci (zarf_id, sira);
CREATE INDEX IF NOT EXISTS idx_imza_katilimci_token ON imza.katilimci (token);

CREATE TABLE IF NOT EXISTS imza.olay (
    id BIGSERIAL PRIMARY KEY,
    zarf_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    aciklama VARCHAR(500),
    kullanici_id BIGINT,
    katilimci_id BIGINT,
    ip VARCHAR(64),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_imza_olay_zarf ON imza.olay (zarf_id, olusturma_tarihi);

-- ---------------------------------------------------------------- least-privilege grant
DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA imza TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA imza TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA imza TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA imza
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA imza
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        -- arsiv semasinda yeni olusan tablo/sequence icin (V216 default yetkisi olsa da acikca garanti et)
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA arsiv TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA arsiv TO raspelerp_app;
    END IF;
END $mig$;
