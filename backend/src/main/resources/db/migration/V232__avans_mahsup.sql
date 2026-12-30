-- V232__avans_mahsup.sql
-- Faz 9C-1: Cari avans raporu + manuel avans mahsubu.
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE TABLE IF NOT EXISTS cari.avans_mahsup (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    avans_hareket_id BIGINT NOT NULL,
    fatura_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL,
    cari_ad VARCHAR(255),
    fatura_no VARCHAR(100),
    fatura_turu VARCHAR(20),
    tutar NUMERIC(19,2) NOT NULL,
    tarih DATE NOT NULL,
    aciklama VARCHAR(500),
    olusturan_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    version BIGINT DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_avans_mahsup_sirket_avans
    ON cari.avans_mahsup (sirket_id, avans_hareket_id);
CREATE INDEX IF NOT EXISTS idx_avans_mahsup_sirket_fatura
    ON cari.avans_mahsup (sirket_id, fatura_id);
CREATE INDEX IF NOT EXISTS idx_avans_mahsup_sirket_cari
    ON cari.avans_mahsup (sirket_id, cari_hesap_id);

DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON cari.avans_mahsup TO raspelerp_app;
        GRANT USAGE, SELECT ON SEQUENCE cari.avans_mahsup_id_seq TO raspelerp_app;
    END IF;
END $mig$;
