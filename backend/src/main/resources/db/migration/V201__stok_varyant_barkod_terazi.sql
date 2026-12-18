-- Faz 1 / Is Paketi 2: urun varyanti, coklu barkod ve terazi barkodu
ALTER TABLE stok.stok ADD COLUMN IF NOT EXISTS ust_stok_id BIGINT REFERENCES stok.stok(id);
ALTER TABLE stok.stok ADD COLUMN IF NOT EXISTS varyant_ozellikleri VARCHAR(1000);
ALTER TABLE stok.stok ADD COLUMN IF NOT EXISTS plu_kodu VARCHAR(10);
ALTER TABLE stok.stok ADD COLUMN IF NOT EXISTS terazi_tipi VARCHAR(20);

CREATE INDEX IF NOT EXISTS idx_stok_ust_stok ON stok.stok (ust_stok_id);
CREATE UNIQUE INDEX IF NOT EXISTS ux_stok_sirket_plu
    ON stok.stok (sirket_id, plu_kodu)
    WHERE plu_kodu IS NOT NULL;

CREATE TABLE IF NOT EXISTS stok.stok_barkod (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL REFERENCES sistem.sirket(id),
    stok_id BIGINT NOT NULL REFERENCES stok.stok(id) ON DELETE CASCADE,
    barkod VARCHAR(100) NOT NULL,
    tip VARCHAR(20) NOT NULL DEFAULT 'PERAKENDE',
    aciklama VARCHAR(200),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_stok_barkod_tip CHECK (tip IN ('PERAKENDE', 'TEDARIKCI', 'TERAZI', 'DIGER'))
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_stok_barkod_sirket_barkod
    ON stok.stok_barkod (sirket_id, barkod);
CREATE INDEX IF NOT EXISTS idx_stok_barkod_stok
    ON stok.stok_barkod (stok_id);
