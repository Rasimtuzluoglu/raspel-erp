-- V206: Çok kalemli şube transferi (taslak -> onay -> sevk/transit -> kabul) ve
-- tedarikçi bazlı otomatik sipariş önerisi altyapısı. Mevcut tablolar bozulmaz.

CREATE TABLE IF NOT EXISTS sube.sube_transfer (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    transfer_no VARCHAR(50) NOT NULL,
    kaynak_sube_id BIGINT,
    hedef_sube_id BIGINT,
    kaynak_depo_id BIGINT NOT NULL,
    hedef_depo_id BIGINT NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    aciklama VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    onaylayan_kullanici_id BIGINT,
    sevk_eden_kullanici_id BIGINT,
    teslim_alan_kullanici_id BIGINT,
    onay_tarihi TIMESTAMP,
    sevk_tarihi TIMESTAMP,
    teslim_tarihi TIMESTAMP,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_sube_transfer_no
    ON sube.sube_transfer (sirket_id, transfer_no);
CREATE INDEX IF NOT EXISTS idx_sube_transfer_sirket_durum
    ON sube.sube_transfer (sirket_id, durum, olusturma_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_sube_transfer_kaynak_sube
    ON sube.sube_transfer (sirket_id, kaynak_sube_id);
CREATE INDEX IF NOT EXISTS idx_sube_transfer_hedef_sube
    ON sube.sube_transfer (sirket_id, hedef_sube_id);

CREATE TABLE IF NOT EXISTS sube.sube_transfer_kalem (
    id BIGSERIAL PRIMARY KEY,
    transfer_id BIGINT NOT NULL REFERENCES sube.sube_transfer (id) ON DELETE CASCADE,
    stok_id BIGINT NOT NULL,
    istenen_miktar NUMERIC(19, 2) NOT NULL,
    sevk_miktar NUMERIC(19, 2) NOT NULL DEFAULT 0,
    teslim_miktar NUMERIC(19, 2) NOT NULL DEFAULT 0,
    fire_miktar NUMERIC(19, 2) NOT NULL DEFAULT 0,
    seri_no VARCHAR(80),
    lot_no VARCHAR(80),
    skt DATE,
    aciklama VARCHAR(300)
);

CREATE INDEX IF NOT EXISTS idx_sube_transfer_kalem_transfer
    ON sube.sube_transfer_kalem (transfer_id);
CREATE INDEX IF NOT EXISTS idx_sube_transfer_kalem_stok
    ON sube.sube_transfer_kalem (stok_id);

COMMENT ON TABLE sube.sube_transfer IS 'Çok kalemli şube/depo transferi (taslak, onay, transit, kabul)';
COMMENT ON TABLE sube.sube_transfer_kalem IS 'Şube transferi kalemleri; sevk edilen miktar kabul edilene kadar transit stoktur';
