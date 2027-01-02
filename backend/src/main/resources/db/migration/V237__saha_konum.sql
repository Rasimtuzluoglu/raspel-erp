-- Saha personeli canli konum kaydi (uygulama acikken ve teslim/ziyaret anlarinda).
-- Konum yalnizca sirket/personel kapsaminda tutulur; saklama suresi uygulama ayarindan gelir.
CREATE TABLE IF NOT EXISTS sistem.saha_konum (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    personel_id BIGINT NOT NULL,
    kullanici_id BIGINT,
    teslimat_id BIGINT,
    enlem DOUBLE PRECISION NOT NULL,
    boylam DOUBLE PRECISION NOT NULL,
    dogruluk_m DOUBLE PRECISION,
    hiz_mps DOUBLE PRECISION,
    yon_derece DOUBLE PRECISION,
    kaynak VARCHAR(20) NOT NULL DEFAULT 'PERIYODIK',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_saha_konum_sirket_personel_zaman
    ON sistem.saha_konum (sirket_id, personel_id, olusturma_tarihi DESC);

CREATE INDEX IF NOT EXISTS idx_saha_konum_sirket_zaman
    ON sistem.saha_konum (sirket_id, olusturma_tarihi DESC);
