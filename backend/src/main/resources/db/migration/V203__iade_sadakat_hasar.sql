-- Faz 1 / Is Paketi 4: iade neden/onay/fis, satilabilir-hasarli stok, sadakat puani, POS ayar
ALTER TABLE ticaret.iade ADD COLUMN IF NOT EXISTS neden_kodu VARCHAR(30);
ALTER TABLE ticaret.iade ADD COLUMN IF NOT EXISTS neden_aciklama VARCHAR(500);
ALTER TABLE ticaret.iade ADD COLUMN IF NOT EXISTS yonetici_onaylayan_id BIGINT;
ALTER TABLE ticaret.iade ADD COLUMN IF NOT EXISTS yonetici_onay_tarihi TIMESTAMP;
ALTER TABLE ticaret.iade ADD COLUMN IF NOT EXISTS iade_fis_no VARCHAR(50);
CREATE UNIQUE INDEX IF NOT EXISTS ux_iade_fis_no_sirket
    ON ticaret.iade (sirket_id, iade_fis_no)
    WHERE iade_fis_no IS NOT NULL;

ALTER TABLE ticaret.iade_kalem ADD COLUMN IF NOT EXISTS stok_durumu VARCHAR(20) NOT NULL DEFAULT 'SATILABILIR';
ALTER TABLE ticaret.iade_kalem ADD COLUMN IF NOT EXISTS hasar_aciklama VARCHAR(200);

ALTER TABLE ticaret.pos_ayar ADD COLUMN IF NOT EXISTS iade_onay_esigi_tutar NUMERIC(19,2) NOT NULL DEFAULT 1000.00;

ALTER TABLE stok.stok ADD COLUMN IF NOT EXISTS hasar_miktar NUMERIC(19,2) NOT NULL DEFAULT 0;

ALTER TABLE cari.cari_hesap ADD COLUMN IF NOT EXISTS sadakat_puan NUMERIC(19,2) NOT NULL DEFAULT 0;

ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS sadakat_kullanilan_puan NUMERIC(19,2) NOT NULL DEFAULT 0;
ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS sadakat_kazanilan_puan NUMERIC(19,2) NOT NULL DEFAULT 0;
