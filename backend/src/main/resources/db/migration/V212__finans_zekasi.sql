-- V212__finans_zekasi.sql
-- Finans zekasi: defter/ekstre ayrimi, valor, banka transferi, POS komisyon kurallari,
-- musteri tahsilat skoru, nakit plan kalemleri ve kredi limiti onay akisi.
-- Tum degisiklikler genislet-only; mevcut kasa/banka/fatura/butce verileri korunur.

ALTER TABLE finans.banka_hareketi
    ADD COLUMN IF NOT EXISTS valor_tarihi DATE,
    ADD COLUMN IF NOT EXISTS kaynak VARCHAR(20) NOT NULL DEFAULT 'DEFTER',
    ADD COLUMN IF NOT EXISTS transfer_id BIGINT,
    ADD COLUMN IF NOT EXISTS para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY';

CREATE INDEX IF NOT EXISTS idx_banka_hareketi_kaynak
    ON finans.banka_hareketi (sirket_id, kaynak, tarih);

ALTER TABLE muhasebe.kasa_hareket
    ADD COLUMN IF NOT EXISTS valor_tarihi DATE;

ALTER TABLE finans.butce
    ADD COLUMN IF NOT EXISTS nakit_yayilim_gunu INTEGER NOT NULL DEFAULT 1;

CREATE TABLE IF NOT EXISTS finans.banka_transferi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    kaynak_banka_id BIGINT NOT NULL,
    hedef_banka_id BIGINT NOT NULL,
    tutar NUMERIC(19, 2) NOT NULL,
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    transfer_tarihi DATE NOT NULL,
    valor_tarihi DATE,
    aciklama VARCHAR(500),
    durum VARCHAR(30) NOT NULL DEFAULT 'ONAY_BEKLIYOR',
    talep_eden_id BIGINT,
    onaylayan_id BIGINT,
    onay_tarihi TIMESTAMP,
    red_gerekcesi VARCHAR(500),
    kaynak_hareket_id BIGINT,
    hedef_hareket_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    version BIGINT
);

CREATE INDEX IF NOT EXISTS idx_banka_transferi_sirket
    ON finans.banka_transferi (sirket_id, durum, transfer_tarihi DESC);

CREATE TABLE IF NOT EXISTS finans.pos_komisyon_kurali (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    pos_id BIGINT,
    banka_id BIGINT,
    kart_marka VARCHAR(40),
    taksit_sayisi INTEGER,
    komisyon_orani NUMERIC(8, 4) NOT NULL DEFAULT 0,
    sabit_ucret NUMERIC(19, 2) NOT NULL DEFAULT 0,
    valor_gunu INTEGER NOT NULL DEFAULT 1,
    oncelik INTEGER NOT NULL DEFAULT 100,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    aciklama VARCHAR(300),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_pos_komisyon_kurali_sirket
    ON finans.pos_komisyon_kurali (sirket_id, aktif, oncelik);

CREATE TABLE IF NOT EXISTS finans.musteri_tahsilat_skoru (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    skor INTEGER NOT NULL DEFAULT 0,
    risk_sinifi VARCHAR(20) NOT NULL DEFAULT 'ORTA',
    tahsilat_olasiligi NUMERIC(8, 4) NOT NULL DEFAULT 0,
    ortalama_gecikme_gun NUMERIC(10, 2) NOT NULL DEFAULT 0,
    acik_alacak NUMERIC(19, 2) NOT NULL DEFAULT 0,
    vadesi_gecmis_alacak NUMERIC(19, 2) NOT NULL DEFAULT 0,
    fatura_sayisi INTEGER NOT NULL DEFAULT 0,
    odemeli_fatura_sayisi INTEGER NOT NULL DEFAULT 0,
    hesaplama_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_musteri_tahsilat_skoru UNIQUE (sirket_id, cari_id)
);

CREATE TABLE IF NOT EXISTS finans.nakit_plan_kalemi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(10) NOT NULL,
    kategori VARCHAR(100),
    aciklama VARCHAR(500) NOT NULL,
    tutar NUMERIC(19, 2) NOT NULL,
    tarih DATE NOT NULL,
    tekrar VARCHAR(20) NOT NULL DEFAULT 'TEK',
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_nakit_plan_kalemi_tarih
    ON finans.nakit_plan_kalemi (sirket_id, aktif, tarih);

CREATE TABLE IF NOT EXISTS finans.kredi_limiti_istek (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    islem_tur VARCHAR(20) NOT NULL DEFAULT 'FATURA',
    islem_id BIGINT,
    tutar NUMERIC(19, 2) NOT NULL,
    mevcut_borc NUMERIC(19, 2) NOT NULL DEFAULT 0,
    kredi_limiti NUMERIC(19, 2),
    asim_tutar NUMERIC(19, 2) NOT NULL DEFAULT 0,
    gerekce VARCHAR(500),
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    talep_eden_id BIGINT,
    karar_veren_id BIGINT,
    karar_tarihi TIMESTAMP,
    karar_gerekcesi VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    version BIGINT
);

CREATE INDEX IF NOT EXISTS idx_kredi_limiti_istek
    ON finans.kredi_limiti_istek (sirket_id, durum, cari_id);

CREATE TABLE IF NOT EXISTS finans.banka_ekstre (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    banka_id BIGINT NOT NULL,
    baslangic_tarihi DATE,
    bitis_tarihi DATE,
    acilis_bakiye NUMERIC(19, 2),
    kapanis_bakiye NUMERIC(19, 2),
    dosya_adi VARCHAR(255),
    dosya_hash VARCHAR(64),
    satir_sayisi INTEGER NOT NULL DEFAULT 0,
    durum VARCHAR(20) NOT NULL DEFAULT 'YUKLENDI',
    yukleyen_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_banka_ekstre_banka
    ON finans.banka_ekstre (sirket_id, banka_id, olusturma_tarihi DESC);

CREATE TABLE IF NOT EXISTS finans.banka_ekstre_satiri (
    id BIGSERIAL PRIMARY KEY,
    ekstre_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    banka_id BIGINT NOT NULL,
    tarih DATE NOT NULL,
    valor_tarihi DATE,
    aciklama VARCHAR(500),
    borc NUMERIC(19, 2) NOT NULL DEFAULT 0,
    alacak NUMERIC(19, 2) NOT NULL DEFAULT 0,
    bakiye NUMERIC(19, 2),
    referans VARCHAR(100),
    banka_hareketi_id BIGINT,
    eslesme_durumu VARCHAR(20) NOT NULL DEFAULT 'ESLESMEDI',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_banka_ekstre_satiri
    ON finans.banka_ekstre_satiri (ekstre_id, eslesme_durumu);
