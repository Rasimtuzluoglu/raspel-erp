-- V207: Demirbas & amortisman modulu + masraf sube kapsami.
-- Mevcut tablolar bozulmaz; yeni tablolar ve masraf sube bagi eklenir.

CREATE TABLE IF NOT EXISTS muhasebe.demirbas (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    sube_id BIGINT,
    demirbas_kodu VARCHAR(50) NOT NULL,
    ad VARCHAR(200) NOT NULL,
    kategori VARCHAR(100),
    seri_no VARCHAR(100),
    marka VARCHAR(100),
    model VARCHAR(100),
    tedarikci_cari_id BIGINT,
    alis_tarihi DATE NOT NULL,
    maliyet_bedeli NUMERIC(19, 2) NOT NULL,
    faydali_omur_yil INTEGER NOT NULL,
    amortisman_yontemi VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    kist_uygula BOOLEAN NOT NULL DEFAULT FALSE,
    kalinti_deger NUMERIC(19, 2) NOT NULL DEFAULT 0,
    birikmis_amortisman NUMERIC(19, 2) NOT NULL DEFAULT 0,
    net_defter_degeri NUMERIC(19, 2) NOT NULL DEFAULT 0,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    cikis_tarihi DATE,
    cikis_bedeli NUMERIC(19, 2),
    sorumlu_kullanici_id BIGINT,
    aciklama VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_demirbas_kod
    ON muhasebe.demirbas (sirket_id, demirbas_kodu);
CREATE INDEX IF NOT EXISTS idx_demirbas_sirket_durum
    ON muhasebe.demirbas (sirket_id, durum, alis_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_demirbas_sube
    ON muhasebe.demirbas (sirket_id, sube_id);

CREATE TABLE IF NOT EXISTS muhasebe.demirbas_amortisman (
    id BIGSERIAL PRIMARY KEY,
    demirbas_id BIGINT NOT NULL REFERENCES muhasebe.demirbas (id) ON DELETE CASCADE,
    sirket_id BIGINT NOT NULL,
    yil INTEGER NOT NULL,
    ay INTEGER NOT NULL,
    tutar NUMERIC(19, 2) NOT NULL,
    birikmis_amortisman NUMERIC(19, 2) NOT NULL,
    net_defter_degeri NUMERIC(19, 2) NOT NULL,
    islendi BOOLEAN NOT NULL DEFAULT TRUE,
    fis_id BIGINT,
    islem_tarihi TIMESTAMP,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_demirbas_amortisman_donem
    ON muhasebe.demirbas_amortisman (demirbas_id, yil, ay);
CREATE INDEX IF NOT EXISTS idx_demirbas_amortisman_sirket_donem
    ON muhasebe.demirbas_amortisman (sirket_id, yil, ay);

COMMENT ON TABLE muhasebe.demirbas IS 'Duran varlik (demirbas) karti; maliyet, faydali omur, yontem ve kist bilgisi';
COMMENT ON TABLE muhasebe.demirbas_amortisman IS 'Demirbas bazli aylik amortisman kayitlari (idempotent donem isleme)';

-- Masrafin sube bagi (sube kapsamli raporlar icin); mevcut kayitlar NULL kalir.
ALTER TABLE finans.masraf ADD COLUMN IF NOT EXISTS sube_id BIGINT;
CREATE INDEX IF NOT EXISTS idx_masraf_sube
    ON finans.masraf (sirket_id, sube_id, tarih);
