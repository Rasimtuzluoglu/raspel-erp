-- V221__destek_bilgi_canli_destek.sql
-- Faz 1: Yardim Masasi (destek), Bilgi Bankasi / Wiki (bilgi) ve Canli Destek.
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE SCHEMA IF NOT EXISTS destek;
CREATE SCHEMA IF NOT EXISTS bilgi;

-- ---------------------------------------------------------------- destek: SLA
CREATE TABLE IF NOT EXISTS destek.sla_politika (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(200) NOT NULL,
    oncelik VARCHAR(20) NOT NULL,
    ilk_yanit_dakika INTEGER NOT NULL,
    cozum_dakika INTEGER NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_destek_sla_politika UNIQUE (sirket_id, oncelik)
);

-- ---------------------------------------------------------------- destek: talep
CREATE TABLE IF NOT EXISTS destek.talep (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    talep_no VARCHAR(40),
    konu VARCHAR(300) NOT NULL,
    aciklama TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'YENI',
    oncelik VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    kategori VARCHAR(60),
    etiketler VARCHAR(500),
    kanal VARCHAR(30) NOT NULL DEFAULT 'WEB',
    cari_id BIGINT,
    kisi_ad VARCHAR(200),
    kisi_eposta VARCHAR(255),
    kisi_telefon VARCHAR(50),
    atanan_kullanici_id BIGINT,
    ekip VARCHAR(100),
    sla_politika_id BIGINT,
    ilk_yanit_hedef TIMESTAMP,
    cozum_hedef TIMESTAMP,
    ilk_yanit_tarihi TIMESTAMP,
    cozulme_tarihi TIMESTAMP,
    son_mesaj_tarihi TIMESTAMP,
    memnuniyet_puani INTEGER,
    portal_token VARCHAR(100) UNIQUE,
    ilk_yanit_gecikme_bildirildi BOOLEAN NOT NULL DEFAULT FALSE,
    cozum_gecikme_bildirildi BOOLEAN NOT NULL DEFAULT FALSE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_destek_talep_no UNIQUE (sirket_id, talep_no)
);
CREATE INDEX IF NOT EXISTS idx_destek_talep_durum ON destek.talep (sirket_id, durum, oncelik);
CREATE INDEX IF NOT EXISTS idx_destek_talep_atanan ON destek.talep (sirket_id, atanan_kullanici_id);
CREATE INDEX IF NOT EXISTS idx_destek_talep_son_mesaj ON destek.talep (sirket_id, son_mesaj_tarihi DESC);

CREATE TABLE IF NOT EXISTS destek.mesaj (
    id BIGSERIAL PRIMARY KEY,
    talep_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    yon VARCHAR(20) NOT NULL,
    icerik TEXT NOT NULL,
    kullanici_id BIGINT,
    gonderen_ad VARCHAR(200),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_destek_mesaj_talep ON destek.mesaj (talep_id, olusturma_tarihi);

CREATE TABLE IF NOT EXISTS destek.hazir_yanit (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    baslik VARCHAR(200) NOT NULL,
    icerik TEXT NOT NULL,
    kategori VARCHAR(60),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_destek_hazir_yanit_sirket ON destek.hazir_yanit (sirket_id);

-- ---------------------------------------------------------------- destek: canli
CREATE TABLE IF NOT EXISTS destek.canli_ayar (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    widget_anahtari VARCHAR(100) NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    karsilama_mesaji VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_destek_canli_ayar_sirket UNIQUE (sirket_id),
    CONSTRAINT uq_destek_canli_ayar_widget UNIQUE (widget_anahtari)
);

CREATE TABLE IF NOT EXISTS destek.canli_oturum (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    token VARCHAR(100) UNIQUE,
    ziyaretci_ad VARCHAR(200),
    ziyaretci_eposta VARCHAR(255),
    kvkk_onay BOOLEAN NOT NULL DEFAULT FALSE,
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    atanan_kullanici_id BIGINT,
    son_mesaj_tarihi TIMESTAMP,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    kapanma_tarihi TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_destek_canli_oturum_durum ON destek.canli_oturum (sirket_id, durum, son_mesaj_tarihi DESC);

CREATE TABLE IF NOT EXISTS destek.canli_mesaj (
    id BIGSERIAL PRIMARY KEY,
    oturum_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    gonderen VARCHAR(20) NOT NULL,
    gonderen_ad VARCHAR(200),
    icerik TEXT NOT NULL,
    okundu BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_destek_canli_mesaj_oturum ON destek.canli_mesaj (oturum_id, olusturma_tarihi);

-- ---------------------------------------------------------------- bilgi bankasi
CREATE TABLE IF NOT EXISTS bilgi.makale (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    baslik VARCHAR(300) NOT NULL,
    ozet VARCHAR(1000),
    icerik TEXT,
    kategori VARCHAR(60),
    etiketler VARCHAR(500),
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    gorunurluk VARCHAR(20) NOT NULL DEFAULT 'SIRKET',
    olusturan_id BIGINT,
    guncelleyen_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    yayin_tarihi TIMESTAMP,
    goruntulenme INTEGER NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bilgi_makale_sirket ON bilgi.makale (sirket_id, durum, kategori);
CREATE INDEX IF NOT EXISTS idx_bilgi_makale_guncelleme ON bilgi.makale (sirket_id, guncelleme_tarihi DESC);

CREATE TABLE IF NOT EXISTS bilgi.makale_revizyon (
    id BIGSERIAL PRIMARY KEY,
    makale_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    surum_no INTEGER NOT NULL,
    baslik VARCHAR(300) NOT NULL,
    icerik TEXT,
    degisiklik_notu VARCHAR(500),
    olusturan_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_bilgi_makale_revizyon UNIQUE (makale_id, surum_no)
);
CREATE INDEX IF NOT EXISTS idx_bilgi_makale_revizyon_makale ON bilgi.makale_revizyon (makale_id, surum_no DESC);

-- ---------------------------------------------------------------- yetkiler
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('DESTEK_READ', 'Destek', 'Destek taleplerini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('DESTEK_WRITE', 'Destek', 'Destek talebi olusturma ve guncelleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('BILGI_READ', 'Bilgi Bankasi', 'Bilgi bankasi makalelerini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('BILGI_WRITE', 'Bilgi Bankasi', 'Bilgi bankasi makalesi olusturma ve guncelleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('CANLI_DESTEK_READ', 'Canli Destek', 'Canli destek oturumlarini goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('CANLI_DESTEK_WRITE', 'Canli Destek', 'Canli destek oturumlarini yonetme') ON CONFLICT (kod) DO NOTHING;

-- ---------------------------------------------------------------- least-privilege grant
DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA destek TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA destek TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA destek TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA destek
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA destek
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA bilgi TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA bilgi TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA bilgi TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA bilgi
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA bilgi
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
