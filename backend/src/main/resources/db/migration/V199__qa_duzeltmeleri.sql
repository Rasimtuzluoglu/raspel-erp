-- QA denetimi (17.12.2026) duzeltmeleri
-- 1) QA-03: USER rolu kasa/banka yazma yetkisini (FINANS_WRITE) kaybeder.
--    Sablon rol dahil tum kiracilarin USER rollerinden kaldirilir.
DELETE FROM sistem.rol_yetki ry
USING sistem.rol r, sistem.yetki y
WHERE ry.rol_id = r.id
  AND ry.yetki_id = y.id
  AND r.ad = 'USER'
  AND y.kod = 'FINANS_WRITE';

-- 2) QA-06: fatura_kalem.stok_id referans butunlugu.
--    Eski ortamlarda olusmus yetim stok referanslari serbest metin kaleme
--    cevrilir (stok_id NULL); boylece FK dogrudan VALIDATE edilebilir.
UPDATE fatura.fatura_kalem fk
   SET stok_id = NULL
 WHERE fk.stok_id IS NOT NULL
   AND NOT EXISTS (SELECT 1 FROM stok.stok s WHERE s.id = fk.stok_id);

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'fk_fatura_kalem_stok'
  ) THEN
    ALTER TABLE fatura.fatura_kalem
      ADD CONSTRAINT fk_fatura_kalem_stok
      FOREIGN KEY (stok_id) REFERENCES stok.stok(id) ON DELETE SET NULL;
  END IF;
END $$;

-- 3) QA-08: ayni sirket + banka + cek/senet numarasi mukerrer olamaz.
CREATE UNIQUE INDEX IF NOT EXISTS ux_cek_senet_no_sirket
  ON muhasebe.cek_senet (
    sirket_id,
    COALESCE(UPPER(BTRIM(banka_adi)), ''),
    UPPER(BTRIM(cek_no))
  )
  WHERE cek_no IS NOT NULL AND BTRIM(cek_no) <> '';
