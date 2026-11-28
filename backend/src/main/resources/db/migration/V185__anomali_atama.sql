CREATE TABLE IF NOT EXISTS sistem.anomali_atama (
    id                 BIGSERIAL PRIMARY KEY,
    sirket_id          BIGINT       NOT NULL,
    anahtar            VARCHAR(64)  NOT NULL,
    sorumlu_id         BIGINT       NOT NULL,
    olusturma_tarihi   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_anomali_atama_sirket_anahtar UNIQUE (sirket_id, anahtar)
);
