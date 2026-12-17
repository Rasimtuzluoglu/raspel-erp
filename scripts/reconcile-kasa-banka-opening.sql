-- QA-07: Kasa ve banka bakiyelerini hareket defteriyle mutabik hale getirir.
-- Bakiye = SUM(hareket) denklemini bozan acilis/devir farklari icin
-- kaynak_tip='ACILIS_MUTABAKAT' duzeltme hareketi yazar. Idempotenttir:
-- fark sifir olan hesaplara dokunmaz. Uretim oncesi yedek alin, once
-- SELECT ile raporlayin (asagidaki sorgu), sonra BEGIN/COMMIT blogunu calistirin.

-- Rapor (sadece okuma):
-- SELECT k.id, k.sirket_id, k.ad, k.bakiye,
--        COALESCE(SUM(CASE WHEN kh.tur='GELIR' THEN kh.tutar WHEN kh.tur='GIDER' THEN -kh.tutar ELSE 0 END),0) AS defter,
--        k.bakiye - COALESCE(SUM(CASE WHEN kh.tur='GELIR' THEN kh.tutar WHEN kh.tur='GIDER' THEN -kh.tutar ELSE 0 END),0) AS fark
-- FROM muhasebe.kasa k LEFT JOIN muhasebe.kasa_hareket kh ON kh.kasa_id = k.id
-- GROUP BY k.id, k.sirket_id, k.ad, k.bakiye HAVING k.bakiye <> COALESCE(SUM(...),0);

\set ON_ERROR_STOP on
BEGIN;

DO $$
DECLARE
  r RECORD;
  fark numeric(19,2);
BEGIN
  FOR r IN
    SELECT k.id, k.sirket_id, k.bakiye,
           COALESCE(SUM(CASE WHEN kh.tur = 'GELIR' THEN kh.tutar
                             WHEN kh.tur = 'GIDER' THEN -kh.tutar ELSE 0 END), 0) AS defter
    FROM muhasebe.kasa k
    LEFT JOIN muhasebe.kasa_hareket kh ON kh.kasa_id = k.id
    GROUP BY k.id, k.sirket_id, k.bakiye
  LOOP
    fark := COALESCE(r.bakiye, 0) - r.defter;
    IF fark <> 0 THEN
      INSERT INTO muhasebe.kasa_hareket
        (kasa_id, tur, tutar, hareket_tarihi, aciklama, olusturma_tarihi, kaynak_tip, version)
      VALUES
        (r.id, CASE WHEN fark > 0 THEN 'GELIR' ELSE 'GIDER' END, ABS(fark),
         CURRENT_DATE, 'Açılış/mutabakat düzeltmesi', now(), 'ACILIS_MUTABAKAT', 0);
    END IF;
  END LOOP;
END $$;

DO $$
DECLARE
  r RECORD;
  fark numeric(19,2);
BEGIN
  FOR r IN
    SELECT b.id, b.sirket_id, b.bakiye,
           COALESCE(SUM(COALESCE(bh.alacak, 0) - COALESCE(bh.borc, 0)), 0) AS defter
    FROM muhasebe.banka b
    LEFT JOIN finans.banka_hareketi bh ON bh.banka_id = b.id
    GROUP BY b.id, b.sirket_id, b.bakiye
  LOOP
    fark := COALESCE(r.bakiye, 0) - r.defter;
    IF fark <> 0 THEN
      INSERT INTO finans.banka_hareketi
        (banka_id, tarih, aciklama, borc, alacak, bakiye, eslestirildi,
         sirket_id, olusturma_tarihi, kaynak_tip, version)
      VALUES
        (r.id, CURRENT_DATE, 'Açılış/mutabakat düzeltmesi',
         CASE WHEN fark < 0 THEN ABS(fark) ELSE 0 END,
         CASE WHEN fark > 0 THEN fark ELSE 0 END,
         r.bakiye, false, r.sirket_id, now(), 'ACILIS_MUTABAKAT', 0);
    END IF;
  END LOOP;
END $$;

COMMIT;
