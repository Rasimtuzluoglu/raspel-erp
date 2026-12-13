-- Yillik izinlerin bakiyeye sayilmasi icin ayirt edici bayrak. Izin turu serbest
-- metin oldugundan ("YILLIK", "Yıllık İzin" gibi) karsilastirma yerine kalici
-- bir isaret tutulur; servis kayitta gunceller.
ALTER TABLE personel.personel_izin ADD COLUMN IF NOT EXISTS yillik BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE personel.personel_izin
SET yillik = TRUE
WHERE izin_turu ILIKE '%yıllık%'
   OR izin_turu ILIKE '%yillik%';

CREATE INDEX IF NOT EXISTS idx_personel_izin_yillik
    ON personel.personel_izin(personel_id, yillik, durum);
