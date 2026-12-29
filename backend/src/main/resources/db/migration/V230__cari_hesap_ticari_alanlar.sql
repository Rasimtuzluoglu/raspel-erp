-- V230__cari_hesap_ticari_alanlar.sql
-- Cari hesap kayitlarina ticari bilgi alanlari eklendi (MERSIS, ticaret sicil,
-- web sitesi, KEP adresi ve e-fatura / e-arsiv mukelleflik bayraklari).
ALTER TABLE cari.cari_hesap ADD COLUMN IF NOT EXISTS mersis_no VARCHAR(30);
ALTER TABLE cari.cari_hesap ADD COLUMN IF NOT EXISTS ticaret_sicil_no VARCHAR(50);
ALTER TABLE cari.cari_hesap ADD COLUMN IF NOT EXISTS web_sitesi VARCHAR(255);
ALTER TABLE cari.cari_hesap ADD COLUMN IF NOT EXISTS kep_adresi VARCHAR(255);
ALTER TABLE cari.cari_hesap ADD COLUMN IF NOT EXISTS e_fatura_mukellefi BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE cari.cari_hesap ADD COLUMN IF NOT EXISTS e_arsiv_mukellefi BOOLEAN NOT NULL DEFAULT FALSE;
