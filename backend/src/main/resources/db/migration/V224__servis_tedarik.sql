-- V224__servis_tedarik.sql
-- Faz 4: Teknik Servis Is Emirleri (servis) + Tedarik Merkezi (tedarik).
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE SCHEMA IF NOT EXISTS servis;
CREATE SCHEMA IF NOT EXISTS tedarik;

-- ================================================================ servis
CREATE TABLE IF NOT EXISTS servis.is_emri (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    is_emri_no VARCHAR(40) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'YENI',
    oncelik VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    musteri_ad VARCHAR(200),
    iletisim_telefon VARCHAR(40),
    adres VARCHAR(500),
    cihaz_adi VARCHAR(200),
    cihaz_seri_no VARCHAR(100),
    garanti_bitis DATE,
    atanan_kullanici_id BIGINT,
    randevu_baslangic TIMESTAMP,
    randevu_bitis TIMESTAMP,
    sla_dakika INTEGER,
    sla_hedef TIMESTAMP,
    ucret NUMERIC(19,2),
    notlar TEXT,
    cari_id BIGINT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    tamamlanma_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_servis_is_emri_no UNIQUE (sirket_id, is_emri_no)
);
CREATE INDEX IF NOT EXISTS idx_servis_is_emri_durum ON servis.is_emri (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_servis_is_emri_atanan ON servis.is_emri (sirket_id, atanan_kullanici_id);
CREATE INDEX IF NOT EXISTS idx_servis_is_emri_sla ON servis.is_emri (sirket_id, sla_hedef);

CREATE TABLE IF NOT EXISTS servis.is_emri_kalem (
    id BIGSERIAL PRIMARY KEY,
    is_emri_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL,
    stok_id BIGINT,
    aciklama VARCHAR(300),
    adet NUMERIC(19,2) NOT NULL DEFAULT 1,
    birim_fiyat NUMERIC(19,2) NOT NULL DEFAULT 0,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    toplam NUMERIC(19,2) NOT NULL DEFAULT 0,
    stok_dusuldu BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_servis_is_emri_kalem_emri ON servis.is_emri_kalem (is_emri_id);

CREATE TABLE IF NOT EXISTS servis.olay (
    id BIGSERIAL PRIMARY KEY,
    is_emri_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    aciklama VARCHAR(500),
    kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_servis_olay_emri ON servis.olay (is_emri_id, olusturma_tarihi);

-- ================================================================ tedarik
CREATE TABLE IF NOT EXISTS tedarik.rfq (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    rfq_no VARCHAR(40) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    talep_id BIGINT,
    son_teklif_tarihi DATE,
    durum VARCHAR(30) NOT NULL DEFAULT 'TASLAK',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_tedarik_rfq_no UNIQUE (sirket_id, rfq_no)
);
CREATE INDEX IF NOT EXISTS idx_tedarik_rfq_durum ON tedarik.rfq (sirket_id, durum, olusturma_tarihi DESC);

CREATE TABLE IF NOT EXISTS tedarik.rfq_kalem (
    id BIGSERIAL PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    stok_id BIGINT,
    aciklama VARCHAR(300),
    miktar NUMERIC(19,2) NOT NULL DEFAULT 1,
    birim VARCHAR(20),
    hedef_fiyat NUMERIC(19,2),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_tedarik_rfq_kalem_rfq ON tedarik.rfq_kalem (rfq_id);

CREATE TABLE IF NOT EXISTS tedarik.rfq_tedarikci (
    id BIGSERIAL PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'DAVET_EDILDI',
    token VARCHAR(80) UNIQUE,
    gonderim_tarihi TIMESTAMP,
    teklif_verme_tarihi TIMESTAMP,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_tedarik_rfq_tedarikci_rfq ON tedarik.rfq_tedarikci (rfq_id);
CREATE INDEX IF NOT EXISTS idx_tedarik_rfq_tedarikci_token ON tedarik.rfq_tedarikci (token);

CREATE TABLE IF NOT EXISTS tedarik.rfq_teklif (
    id BIGSERIAL PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    rfq_tedarikci_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    gecerlilik_tarihi DATE,
    teslim_suresi_gun INTEGER,
    genel_toplam NUMERIC(19,2) NOT NULL DEFAULT 0,
    notlar VARCHAR(500),
    durum VARCHAR(20) NOT NULL DEFAULT 'VERILDI',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_tedarik_rfq_teklif_tedarikci UNIQUE (rfq_tedarikci_id)
);
CREATE INDEX IF NOT EXISTS idx_tedarik_rfq_teklif_rfq ON tedarik.rfq_teklif (rfq_id);

CREATE TABLE IF NOT EXISTS tedarik.rfq_teklif_kalem (
    id BIGSERIAL PRIMARY KEY,
    teklif_id BIGINT NOT NULL,
    rfq_kalem_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    birim_fiyat NUMERIC(19,2) NOT NULL DEFAULT 0,
    miktar NUMERIC(19,2) NOT NULL DEFAULT 0,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    toplam NUMERIC(19,2) NOT NULL DEFAULT 0,
    marka_model VARCHAR(150),
    teslim_suresi_gun INTEGER,
    CONSTRAINT uq_tedarik_teklif_kalem UNIQUE (teklif_id, rfq_kalem_id)
);
CREATE INDEX IF NOT EXISTS idx_tedarik_teklif_kalem_teklif ON tedarik.rfq_teklif_kalem (teklif_id);

CREATE TABLE IF NOT EXISTS tedarik.cerceve_anlasma (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    anlasma_no VARCHAR(40) NOT NULL,
    cari_id BIGINT NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    baslangic_tarihi DATE,
    bitis_tarihi DATE,
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    limit_tutar NUMERIC(19,2),
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_tedarik_cerceve_anlasma_no UNIQUE (sirket_id, anlasma_no)
);
CREATE INDEX IF NOT EXISTS idx_tedarik_cerceve_durum ON tedarik.cerceve_anlasma (sirket_id, durum);

CREATE TABLE IF NOT EXISTS tedarik.cerceve_anlasma_kalem (
    id BIGSERIAL PRIMARY KEY,
    anlasma_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    stok_id BIGINT,
    aciklama VARCHAR(300),
    birim VARCHAR(20),
    birim_fiyat NUMERIC(19,2) NOT NULL DEFAULT 0,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    miktar_limiti NUMERIC(19,2),
    kullanilan_miktar NUMERIC(19,2) NOT NULL DEFAULT 0,
    aktif BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX IF NOT EXISTS idx_tedarik_cerceve_kalem_anlasma ON tedarik.cerceve_anlasma_kalem (anlasma_id);

CREATE TABLE IF NOT EXISTS tedarik.tedarikci_puan (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    rfq_id BIGINT,
    puan INTEGER NOT NULL,
    "not" VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_tedarik_tedarikci_puan ON tedarik.tedarikci_puan (sirket_id, cari_id);

-- ================================================================ yetkiler
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('SERVIS_READ', 'Teknik Servis', 'Teknik servis is emirlerini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('SERVIS_WRITE', 'Teknik Servis', 'Teknik servis is emri olusturma ve guncelleme') ON CONFLICT (kod) DO NOTHING;

-- ================================================================ least-privilege grant
DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA servis TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA servis TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA servis TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA servis
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA servis
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA tedarik TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA tedarik TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA tedarik TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA tedarik
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA tedarik
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
