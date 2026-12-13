-- Seri/lot tuketim defteri: FEFO ile hangi seriden ne kadar tuketildigini
-- hareket bazinda saklar. Boylece fatura/irsaliye iptalinde stokla birlikte
-- seri kalan miktari da geri yuklenebilir (onceden stok geri geliyor ama
-- seri TUKETILDI kaliyordu).
CREATE TABLE IF NOT EXISTS stok.seri_tuketim (
    id                BIGSERIAL PRIMARY KEY,
    sirket_id         BIGINT,
    seri_id           BIGINT         NOT NULL,
    stok_hareket_id   BIGINT,
    miktar            NUMERIC(19, 4) NOT NULL,
    olusturma_tarihi  TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_seri_tuketim_hareket ON stok.seri_tuketim(stok_hareket_id);
CREATE INDEX IF NOT EXISTS idx_seri_tuketim_seri ON stok.seri_tuketim(seri_id);

ALTER TABLE stok.seri_tuketim
    DROP CONSTRAINT IF EXISTS fk_seri_tuketim_seri;
ALTER TABLE stok.seri_tuketim
    ADD CONSTRAINT fk_seri_tuketim_seri
    FOREIGN KEY (seri_id) REFERENCES envanter.stok_seri(id) ON DELETE CASCADE;

ALTER TABLE stok.seri_tuketim
    DROP CONSTRAINT IF EXISTS fk_seri_tuketim_hareket;
ALTER TABLE stok.seri_tuketim
    ADD CONSTRAINT fk_seri_tuketim_hareket
    FOREIGN KEY (stok_hareket_id) REFERENCES stok.stok_hareket(id) ON DELETE CASCADE;
