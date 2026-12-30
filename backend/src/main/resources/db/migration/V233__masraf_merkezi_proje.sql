-- V233__masraf_merkezi_proje.sql
-- Faz 9C-2: Masraf merkezi + proje boyutu (masraf ve fatura) ve karlilik raporlari.
-- Genislet-only migration; mevcut tablo/kayitlara dokunmaz.

ALTER TABLE finans.masraf ADD COLUMN IF NOT EXISTS masraf_merkezi VARCHAR(100);
ALTER TABLE finans.masraf ADD COLUMN IF NOT EXISTS proje_id BIGINT;
ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS masraf_merkezi VARCHAR(100);
ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS proje_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_masraf_sirket_proje
    ON finans.masraf (sirket_id, proje_id);
CREATE INDEX IF NOT EXISTS idx_masraf_sirket_merkez
    ON finans.masraf (sirket_id, masraf_merkezi);
CREATE INDEX IF NOT EXISTS idx_fatura_sirket_proje
    ON fatura.fatura (sirket_id, proje_id);
CREATE INDEX IF NOT EXISTS idx_fatura_sirket_merkez
    ON fatura.fatura (sirket_id, masraf_merkezi);
