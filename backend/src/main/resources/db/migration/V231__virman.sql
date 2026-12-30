-- V231__virman.sql
-- Faz 9A: Virman Merkezi + cari-cari mahsup.
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE TABLE IF NOT EXISTS finans.virman (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    virman_no VARCHAR(30) NOT NULL,
    tur VARCHAR(30) NOT NULL,
    kaynak_tur VARCHAR(20) NOT NULL,
    kaynak_id BIGINT NOT NULL,
    kaynak_ad VARCHAR(255),
    hedef_tur VARCHAR(20) NOT NULL,
    hedef_id BIGINT NOT NULL,
    hedef_ad VARCHAR(255),
    tutar NUMERIC(19,2) NOT NULL,
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    tarih DATE NOT NULL,
    valor_tarihi DATE,
    aciklama VARCHAR(500),
    durum VARCHAR(30) NOT NULL DEFAULT 'TAMAMLANDI',
    kaynak_hareket_id BIGINT,
    hedef_hareket_id BIGINT,
    referans_tip VARCHAR(30),
    referans_id BIGINT,
    olusturan_id BIGINT,
    iptal_eden_id BIGINT,
    iptal_tarihi TIMESTAMP,
    iptal_nedeni VARCHAR(500),
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_virman_no UNIQUE (sirket_id, virman_no)
);

CREATE INDEX IF NOT EXISTS idx_virman_sirket_tarih
    ON finans.virman (sirket_id, tarih DESC);
CREATE INDEX IF NOT EXISTS idx_virman_sirket_durum
    ON finans.virman (sirket_id, durum);

DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON finans.virman TO raspelerp_app;
        GRANT USAGE, SELECT ON SEQUENCE finans.virman_id_seq TO raspelerp_app;
    END IF;
END $mig$;
