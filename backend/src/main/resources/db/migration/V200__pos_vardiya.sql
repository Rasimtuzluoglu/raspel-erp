-- Perakende/POS Faz 1: kasiyer vardiyasi / kasa oturumu ve kupur bazli sayim
CREATE TABLE IF NOT EXISTS muhasebe.kasa_vardiya (
    id BIGSERIAL PRIMARY KEY,
    kasa_id BIGINT NOT NULL REFERENCES muhasebe.kasa(id),
    sirket_id BIGINT NOT NULL REFERENCES sistem.sirket(id),
    kullanici_id BIGINT NOT NULL REFERENCES sistem.kullanici(id),
    kapanis_kullanici_id BIGINT REFERENCES sistem.kullanici(id),
    acilis_zamani TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    kapanis_zamani TIMESTAMP,
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    acilis_sayim NUMERIC(19,2) NOT NULL DEFAULT 0,
    kapanis_sayim NUMERIC(19,2),
    beklenen_nakit NUMERIC(19,2),
    fark NUMERIC(19,2),
    fark_aciklama VARCHAR(500),
    aciklama VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_kasa_vardiya_durum CHECK (durum IN ('ACIK', 'KAPALI'))
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_kasa_vardiya_acik
    ON muhasebe.kasa_vardiya (kasa_id)
    WHERE durum = 'ACIK';
CREATE INDEX IF NOT EXISTS idx_kasa_vardiya_sirket_tarih
    ON muhasebe.kasa_vardiya (sirket_id, acilis_zamani DESC);

CREATE TABLE IF NOT EXISTS muhasebe.kasa_vardiya_kupur (
    id BIGSERIAL PRIMARY KEY,
    vardiya_id BIGINT NOT NULL REFERENCES muhasebe.kasa_vardiya(id) ON DELETE CASCADE,
    yon VARCHAR(10) NOT NULL,
    kupur NUMERIC(19,2) NOT NULL,
    adet INTEGER NOT NULL,
    tutar NUMERIC(19,2) NOT NULL,
    CONSTRAINT ck_kasa_vardiya_kupur_yon CHECK (yon IN ('ACILIS', 'KAPANIS')),
    CONSTRAINT ck_kasa_vardiya_kupur_adet CHECK (adet >= 0),
    CONSTRAINT ck_kasa_vardiya_kupur_kupur CHECK (kupur > 0)
);
CREATE INDEX IF NOT EXISTS idx_kasa_vardiya_kupur_vardiya
    ON muhasebe.kasa_vardiya_kupur (vardiya_id);
