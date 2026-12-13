-- Yillik izin hak edisi / devir bakiyesi. Kayit yoksa hak, personelin kidemine
-- gore varsayilan olarak hesaplanir; bu tablo yalnizca acik ayar/override tutar.
CREATE TABLE IF NOT EXISTS personel.izin_hakki (
    id                BIGSERIAL PRIMARY KEY,
    sirket_id         BIGINT,
    personel_id       BIGINT        NOT NULL,
    yil               INTEGER       NOT NULL,
    hak_gun           NUMERIC(5, 1) NOT NULL,
    devir_gun         NUMERIC(5, 1) NOT NULL DEFAULT 0,
    aciklama          VARCHAR(500),
    olusturma_tarihi  TIMESTAMP     NOT NULL DEFAULT NOW(),
    version           BIGINT        NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_izin_hakki_personel_yil
    ON personel.izin_hakki(personel_id, yil);
CREATE INDEX IF NOT EXISTS idx_izin_hakki_sirket
    ON personel.izin_hakki(sirket_id);
