-- V234__dovizli_hesaplar.sql
-- Faz 9C-3: Dovizli banka/kasa hesaplari (hibrit model).
-- bakiye her zaman TL karsiligidir; doviz_bakiye hesabin kendi para birimindeki bakiyedir.
-- Genislet-only migration; mevcut TL kayitlari korunur.

ALTER TABLE muhasebe.banka ADD COLUMN IF NOT EXISTS para_birimi VARCHAR(3) NOT NULL DEFAULT 'TRY';
ALTER TABLE muhasebe.banka ADD COLUMN IF NOT EXISTS doviz_bakiye NUMERIC(19,2) NOT NULL DEFAULT 0;

ALTER TABLE muhasebe.kasa ADD COLUMN IF NOT EXISTS para_birimi VARCHAR(3) NOT NULL DEFAULT 'TRY';
ALTER TABLE muhasebe.kasa ADD COLUMN IF NOT EXISTS doviz_bakiye NUMERIC(19,2) NOT NULL DEFAULT 0;

ALTER TABLE finans.banka_hareketi ADD COLUMN IF NOT EXISTS kur NUMERIC(19,6);
ALTER TABLE finans.banka_hareketi ADD COLUMN IF NOT EXISTS doviz_tutar NUMERIC(19,2);

ALTER TABLE muhasebe.kasa_hareket ADD COLUMN IF NOT EXISTS para_birimi VARCHAR(3) NOT NULL DEFAULT 'TRY';
ALTER TABLE muhasebe.kasa_hareket ADD COLUMN IF NOT EXISTS kur NUMERIC(19,6);
ALTER TABLE muhasebe.kasa_hareket ADD COLUMN IF NOT EXISTS doviz_tutar NUMERIC(19,2);

ALTER TABLE finans.virman ADD COLUMN IF NOT EXISTS kur NUMERIC(19,6);
ALTER TABLE finans.virman ADD COLUMN IF NOT EXISTS doviz_tutar NUMERIC(19,2);

-- Mevcut TL kayitlari: kur=1, doviz_tutar = islem tutari (TL karsiligi).
UPDATE finans.banka_hareketi
   SET kur = 1,
       doviz_tutar = CASE WHEN COALESCE(alacak, 0) > 0 THEN alacak ELSE borc END
 WHERE kur IS NULL;

UPDATE muhasebe.kasa_hareket
   SET kur = 1,
       doviz_tutar = tutar
 WHERE kur IS NULL;

UPDATE finans.virman
   SET kur = 1,
       doviz_tutar = tutar
 WHERE kur IS NULL;
