-- V211__stok_zekasi.sql
-- Stok zekasi: urun uyumluluk/alternatif iliskileri, rulo/parcali stok,
-- olcum birimleri, depo lokasyonlari, siparis toplama/rezervasyon ve sayim oturumlari.
-- Tum degisiklikler expand-only; mevcut stok/siparis/fatura verileri korunur.

ALTER TABLE stok.stok
    ADD COLUMN IF NOT EXISTS dekor_kodu VARCHAR(100),
    ADD COLUMN IF NOT EXISTS izleme_tipi VARCHAR(20) NOT NULL DEFAULT 'ADET',
    ADD COLUMN IF NOT EXISTS olcum_hassasiyeti INTEGER NOT NULL DEFAULT 2,
    ADD COLUMN IF NOT EXISTS bolunebilir BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX IF NOT EXISTS idx_stok_dekor_kodu ON stok.stok (sirket_id, dekor_kodu);
CREATE INDEX IF NOT EXISTS idx_stok_izleme_tipi ON stok.stok (sirket_id, izleme_tipi);

ALTER TABLE envanter.stok_seri
    ADD COLUMN IF NOT EXISTS lokasyon_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_stok_seri_lokasyon ON envanter.stok_seri (lokasyon_id);

ALTER TABLE envanter.stok_sayim
    ADD COLUMN IF NOT EXISTS oturum_id BIGINT,
    ADD COLUMN IF NOT EXISTS sayildi BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX IF NOT EXISTS idx_stok_sayim_oturum ON envanter.stok_sayim (oturum_id);

-- Urun uyumluluk / alternatif iliskileri.
CREATE TABLE IF NOT EXISTS stok.stok_iliskisi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    kaynak_stok_id BIGINT NOT NULL,
    hedef_stok_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL,
    oncelik INTEGER NOT NULL DEFAULT 1,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    aciklama VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_stok_iliskisi UNIQUE (sirket_id, kaynak_stok_id, hedef_stok_id, tur)
);

CREATE INDEX IF NOT EXISTS idx_stok_iliskisi_kaynak
    ON stok.stok_iliskisi (sirket_id, kaynak_stok_id, tur, aktif);
CREATE INDEX IF NOT EXISTS idx_stok_iliskisi_hedef
    ON stok.stok_iliskisi (sirket_id, hedef_stok_id, tur, aktif);

-- Depo lokasyonlari (koridor/raf/bolme + barkod).
CREATE TABLE IF NOT EXISTS sube.depo_lokasyon (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    depo_id BIGINT NOT NULL,
    kod VARCHAR(50) NOT NULL,
    ad VARCHAR(150),
    koridor VARCHAR(50),
    raf VARCHAR(50),
    bolum VARCHAR(50),
    barkod VARCHAR(100),
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_depo_lokasyon UNIQUE (sirket_id, depo_id, kod)
);

CREATE INDEX IF NOT EXISTS idx_depo_lokasyon_barkod
    ON sube.depo_lokasyon (sirket_id, barkod);
CREATE INDEX IF NOT EXISTS idx_depo_lokasyon_depo
    ON sube.depo_lokasyon (depo_id, aktif);

-- Lokasyon bazli stok miktari.
CREATE TABLE IF NOT EXISTS sube.depo_lokasyon_stok (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    lokasyon_id BIGINT NOT NULL,
    stok_id BIGINT NOT NULL,
    miktar NUMERIC(19, 2) NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_depo_lokasyon_stok UNIQUE (lokasyon_id, stok_id)
);

CREATE INDEX IF NOT EXISTS idx_depo_lokasyon_stok_stok
    ON sube.depo_lokasyon_stok (sirket_id, stok_id);

-- Siparis stok rezervasyonlari (kullanilabilir stok = fiziksel - rezerve).
CREATE TABLE IF NOT EXISTS siparis.stok_rezervasyon (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    siparis_id BIGINT NOT NULL,
    siparis_kalem_id BIGINT,
    stok_id BIGINT NOT NULL,
    depo_id BIGINT,
    seri_id BIGINT,
    miktar NUMERIC(19, 2) NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    kapanma_tarihi TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_stok_rezervasyon_siparis
    ON siparis.stok_rezervasyon (sirket_id, siparis_id, durum);
CREATE INDEX IF NOT EXISTS idx_stok_rezervasyon_stok
    ON siparis.stok_rezervasyon (sirket_id, stok_id, depo_id, durum);

-- Depo toplama gorevleri.
CREATE TABLE IF NOT EXISTS siparis.siparis_toplama (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    siparis_id BIGINT NOT NULL,
    toplama_no VARCHAR(50) NOT NULL,
    depo_id BIGINT,
    durum VARCHAR(30) NOT NULL DEFAULT 'BEKLIYOR',
    aciklama VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    tamamlanma_tarihi TIMESTAMP,
    version BIGINT
);

CREATE INDEX IF NOT EXISTS idx_siparis_toplama_sirket
    ON siparis.siparis_toplama (sirket_id, durum);

CREATE TABLE IF NOT EXISTS siparis.siparis_toplama_kalem (
    id BIGSERIAL PRIMARY KEY,
    toplama_id BIGINT NOT NULL,
    siparis_kalem_id BIGINT,
    stok_id BIGINT NOT NULL,
    istenen_miktar NUMERIC(19, 2) NOT NULL DEFAULT 0,
    toplanan_miktar NUMERIC(19, 2) NOT NULL DEFAULT 0,
    seri_id BIGINT,
    lokasyon_id BIGINT,
    fark_nedeni VARCHAR(300),
    notlar VARCHAR(500),
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    version BIGINT
);

CREATE INDEX IF NOT EXISTS idx_siparis_toplama_kalem
    ON siparis.siparis_toplama_kalem (toplama_id, durum);

-- Sayim oturumlari (friz + fark onayi).
CREATE TABLE IF NOT EXISTS envanter.stok_sayim_oturum (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    depo_id BIGINT,
    baslik VARCHAR(200),
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    aciklama VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    baslangic_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    bitis_tarihi TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_stok_sayim_oturum_sirket
    ON envanter.stok_sayim_oturum (sirket_id, durum);
