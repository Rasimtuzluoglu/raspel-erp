CREATE TABLE IF NOT EXISTS sistem.anomali_kural_ayar (
    id                 BIGSERIAL PRIMARY KEY,
    sirket_id          BIGINT        NOT NULL,
    yuksek_tutar_esik  NUMERIC(19,2) NOT NULL DEFAULT 500000,
    guncelleme_tarihi  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleyen_id     BIGINT,
    CONSTRAINT uk_anomali_kural_ayar_sirket UNIQUE (sirket_id)
);
