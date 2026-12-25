-- V219__istisna_yonetimi.sql
-- Istisna Yonetim Merkezi: kural/sablon, vaka (istisna kaydi), cozum adimlari,
-- zaman cizelgesi, eskalasyon politikasi ve seviyeleri.
-- Ayrica siparis hazirlik ve satinalma beklenen teslim soz tarihi alanlari eklenir.

CREATE SCHEMA IF NOT EXISTS istisna;

CREATE TABLE IF NOT EXISTS istisna.kural (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    kod VARCHAR(60) NOT NULL,
    ad VARCHAR(200) NOT NULL,
    aciklama VARCHAR(500),
    kategori VARCHAR(40) NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    varsayilan_onem VARCHAR(20) NOT NULL DEFAULT 'ORTA',
    tespit_tipi VARCHAR(20) NOT NULL DEFAULT 'PERIYODIK',
    sla_dakika INTEGER,
    ilk_sorumlu_rol VARCHAR(40),
    eskalasyon_politikasi_id BIGINT,
    otomatik_kapat BOOLEAN NOT NULL DEFAULT FALSE,
    tekrar_birlestir BOOLEAN NOT NULL DEFAULT TRUE,
    kosul_json TEXT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_istisna_kural UNIQUE (sirket_id, kod)
);
CREATE INDEX IF NOT EXISTS idx_istisna_kural_sirket ON istisna.kural (sirket_id, aktif);

CREATE TABLE IF NOT EXISTS istisna.kural_adimi (
    id BIGSERIAL PRIMARY KEY,
    kural_id BIGINT NOT NULL,
    sira INTEGER NOT NULL,
    baslik VARCHAR(300) NOT NULL,
    aciklama VARCHAR(1000),
    zorunlu BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_istisna_kural_adimi_kural ON istisna.kural_adimi (kural_id, sira);

CREATE TABLE IF NOT EXISTS istisna.eskalasyon_politikasi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(200) NOT NULL,
    aciklama VARCHAR(500),
    varsayilan BOOLEAN NOT NULL DEFAULT FALSE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_istisna_eskalasyon_politikasi UNIQUE (sirket_id, ad)
);
CREATE INDEX IF NOT EXISTS idx_istisna_politika_sirket ON istisna.eskalasyon_politikasi (sirket_id, varsayilan);

CREATE TABLE IF NOT EXISTS istisna.eskalasyon_seviyesi (
    id BIGSERIAL PRIMARY KEY,
    politika_id BIGINT NOT NULL,
    seviye INTEGER NOT NULL,
    tetik_tipi VARCHAR(30) NOT NULL,
    tetik_deger INTEGER NOT NULL,
    hedef_tip VARCHAR(30) NOT NULL,
    hedef_kullanici_id BIGINT,
    hedef_rol VARCHAR(40),
    onem_yukselt BOOLEAN NOT NULL DEFAULT FALSE,
    bildirim_kanali VARCHAR(20) NOT NULL DEFAULT 'UYGULAMA',
    aciklama VARCHAR(500),
    CONSTRAINT uq_istisna_eskalasyon_seviye UNIQUE (politika_id, seviye)
);
CREATE INDEX IF NOT EXISTS idx_istisna_eskalasyon_seviye_pol ON istisna.eskalasyon_seviyesi (politika_id, seviye);

CREATE TABLE IF NOT EXISTS istisna.kayit (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    vaka_no VARCHAR(40),
    kural_id BIGINT,
    kural_kodu VARCHAR(60),
    kategori VARCHAR(40) NOT NULL,
    baslik VARCHAR(300) NOT NULL,
    aciklama TEXT,
    onem VARCHAR(20) NOT NULL DEFAULT 'ORTA',
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    kaynak VARCHAR(20) NOT NULL DEFAULT 'OTOMATIK',
    kaynak_turu VARCHAR(50),
    kaynak_id BIGINT,
    kaynak_no VARCHAR(120),
    olay_anahtari VARCHAR(220),
    acik_anahtar VARCHAR(220),
    correlation_id VARCHAR(80),
    sorumlu_kullanici_id BIGINT,
    sorumlu_rol VARCHAR(40),
    atayan_kullanici_id BIGINT,
    atanma_tarihi TIMESTAMP,
    sla_dakika INTEGER,
    son_tarih TIMESTAMP,
    sla_uyari_tarihi TIMESTAMP,
    ilk_yanit_tarihi TIMESTAMP,
    cozum_tarihi TIMESTAMP,
    cozumleyen_kullanici_id BIGINT,
    cozum_aciklamasi TEXT,
    kapanis_tarihi TIMESTAMP,
    kapanis_nedeni VARCHAR(1000),
    bekleme_nedeni VARCHAR(500),
    ilk_tespit TIMESTAMP NOT NULL DEFAULT now(),
    son_tespit TIMESTAMP NOT NULL DEFAULT now(),
    tekrar_sayisi INTEGER NOT NULL DEFAULT 1,
    son_eskalasyon_seviyesi INTEGER NOT NULL DEFAULT 0,
    son_eskalasyon_tarihi TIMESTAMP,
    kaynak_duzeldi BOOLEAN NOT NULL DEFAULT FALSE,
    kanit_json TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_istisna_vaka_no ON istisna.kayit (sirket_id, vaka_no);
CREATE UNIQUE INDEX IF NOT EXISTS uq_istisna_acik_anahtar ON istisna.kayit (sirket_id, acik_anahtar);
CREATE INDEX IF NOT EXISTS idx_istisna_kayit_durum ON istisna.kayit (sirket_id, durum, son_tarih);
CREATE INDEX IF NOT EXISTS idx_istisna_kayit_sorumlu ON istisna.kayit (sirket_id, sorumlu_kullanici_id, durum);
CREATE INDEX IF NOT EXISTS idx_istisna_kayit_rol ON istisna.kayit (sirket_id, sorumlu_rol, durum);
CREATE INDEX IF NOT EXISTS idx_istisna_kayit_kural ON istisna.kayit (sirket_id, kural_kodu, durum);
CREATE INDEX IF NOT EXISTS idx_istisna_kayit_tarih ON istisna.kayit (sirket_id, olusturma_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_istisna_kayit_kaynak ON istisna.kayit (sirket_id, kaynak_turu, kaynak_id);

CREATE TABLE IF NOT EXISTS istisna.adim (
    id BIGSERIAL PRIMARY KEY,
    istisna_id BIGINT NOT NULL,
    sira INTEGER NOT NULL,
    baslik VARCHAR(300) NOT NULL,
    aciklama VARCHAR(1000),
    zorunlu BOOLEAN NOT NULL DEFAULT FALSE,
    tamamlandi BOOLEAN NOT NULL DEFAULT FALSE,
    tamamlayan_kullanici_id BIGINT,
    tamamlanma_tarihi TIMESTAMP,
    not_alani VARCHAR(1000)
);
CREATE INDEX IF NOT EXISTS idx_istisna_adim_istisna ON istisna.adim (istisna_id, sira);

CREATE TABLE IF NOT EXISTS istisna.gecmis (
    id BIGSERIAL PRIMARY KEY,
    istisna_id BIGINT NOT NULL,
    sirket_id BIGINT,
    kullanici_id BIGINT,
    islem VARCHAR(40) NOT NULL,
    aciklama VARCHAR(2000),
    eski_deger TEXT,
    yeni_deger TEXT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_istisna_gecmis_istisna ON istisna.gecmis (istisna_id, olusturma_tarihi DESC);

-- Soz tarihi alanlari (bos ise kural varsayilan sureleri kullanilir)
ALTER TABLE siparis.siparis ADD COLUMN IF NOT EXISTS hazirlanma_son_tarihi DATE;
ALTER TABLE satinalma.satinalma_siparis ADD COLUMN IF NOT EXISTS beklenen_teslim_tarihi DATE;
