-- Cari defter backfill — YAZMA adimi (idempotent, geri alinabilir).
--
-- ONCE cari-defter-backfill-dryrun.sql calistirin ve sayilari inceleyin.
-- Onerilen: pg_dump / tablo kopyasi alin.
--
-- Mantik:
--   * KESILDI fatura -> BORC (SATIS) / ALACAK (ALIS), TL karsiligi (kur).
--   * Pesin odeme (odenen_tutar) -> TAHSILAT (SATIS) / ODEME (ALIS);
--     ayni faturaya bagli elle girilmis hareketler dusulur.
--   * TAMAMLANDI iade -> ALACAK (SATIS) / BORC (ALIS).
--   * Her satir kaynak_tip/kaynak_id ile isaretlenir -> script tekrar
--     calistirilirsa mukerrer yazmaz. `fatura_id` BILINCLI olarak bos
--     birakilir (elle tahsilat semantigini bozmamak icin).
--   * `cari.cari_hesap.bakiye` alanina DOKUNULMAZ.
--
-- Geri alma: cari.hareket_backfill_log tablosundaki id'lerle silin.
--   DELETE FROM cari.hareket h USING cari.hareket_backfill_log l
--    WHERE h.id = l.hareket_id;

\set ON_ERROR_STOP on
BEGIN;

CREATE TABLE IF NOT EXISTS cari.hareket_backfill_log (
    hareket_id BIGINT PRIMARY KEY,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

-- 1) Fatura anapara satiri
WITH aday AS (
    SELECT f.id,
           f.cari_hesap_id,
           f.sirket_id,
           f.tarih,
           f.fatura_numarasi,
           CASE WHEN f.tur = 'SATIS' THEN 'BORC' ELSE 'ALACAK' END AS tur,
           ROUND(f.genel_toplam * COALESCE(f.kur, 1), 2) AS tutar
    FROM fatura.fatura f
    WHERE f.durum = 'KESILDI'
      AND f.cari_hesap_id IS NOT NULL
      AND ROUND(f.genel_toplam * COALESCE(f.kur, 1), 2) <> 0
      AND NOT EXISTS (
          SELECT 1 FROM cari.hareket h
          WHERE h.iptal = false
            AND (
                (h.kaynak_tip = 'FATURA' AND h.kaynak_id = f.id)
                OR (h.fatura_id = f.id AND h.tur IN ('BORC', 'ALACAK'))
            )
      )
), ins AS (
    INSERT INTO cari.hareket
        (cari_hesap_id, tur, tutar, hareket_tarihi, aciklama,
         olusturma_tarihi, sirket_id, iptal, acilis, kaynak_tip, kaynak_id)
    SELECT cari_hesap_id,
           tur,
           tutar,
           tarih,
           '[geriye donuk] ' || fatura_numarasi,
           now(),
           sirket_id,
           false,
           false,
           'FATURA',
           id
    FROM aday
    RETURNING id
)
INSERT INTO cari.hareket_backfill_log (hareket_id)
SELECT id FROM ins;

-- 2) Fatura pesin odeme satiri (eksik kalan kisim)
WITH mevcut AS (
    SELECT h.fatura_id, SUM(h.tutar) AS odendi
    FROM cari.hareket h
    WHERE h.iptal = false
      AND h.fatura_id IS NOT NULL
      AND h.tur IN ('TAHSILAT', 'ODEME')
    GROUP BY h.fatura_id
), aday AS (
    SELECT f.id,
           f.cari_hesap_id,
           f.sirket_id,
           f.tarih,
           f.fatura_numarasi,
           CASE WHEN f.tur = 'SATIS' THEN 'TAHSILAT' ELSE 'ODEME' END AS tur,
           ROUND(COALESCE(f.odenen_tutar, 0) * COALESCE(f.kur, 1)
                 - COALESCE(m.odendi, 0), 2) AS tutar
    FROM fatura.fatura f
    LEFT JOIN mevcut m ON m.fatura_id = f.id
    WHERE f.durum = 'KESILDI'
      AND f.cari_hesap_id IS NOT NULL
      AND COALESCE(f.odenen_tutar, 0) > 0
      AND ROUND(COALESCE(f.odenen_tutar, 0) * COALESCE(f.kur, 1), 2)
          > COALESCE(m.odendi, 0)
      AND NOT EXISTS (
          SELECT 1 FROM cari.hareket h
          WHERE h.iptal = false
            AND h.kaynak_tip = 'FATURA'
            AND h.kaynak_id = f.id
            AND h.tur IN ('TAHSILAT', 'ODEME')
      )
), ins AS (
    INSERT INTO cari.hareket
        (cari_hesap_id, tur, tutar, hareket_tarihi, aciklama,
         olusturma_tarihi, sirket_id, iptal, acilis, kaynak_tip, kaynak_id)
    SELECT cari_hesap_id,
           tur,
           tutar,
           tarih,
           '[geriye donuk] pesin odeme ' || fatura_numarasi,
           now(),
           sirket_id,
           false,
           false,
           'FATURA',
           id
    FROM aday
    WHERE tutar > 0
    RETURNING id
)
INSERT INTO cari.hareket_backfill_log (hareket_id)
SELECT id FROM ins;

-- 3) Tamamlanmis iade satiri
WITH aday AS (
    SELECT i.id,
           COALESCE(i.cari_hesap_id, f.cari_hesap_id) AS cari_hesap_id,
           i.sirket_id,
           i.tarih,
           CASE WHEN COALESCE(i.tur, 'SATIS') = 'SATIS' THEN 'ALACAK' ELSE 'BORC' END AS tur,
           i.tutar
    FROM ticaret.iade i
    LEFT JOIN fatura.fatura f ON f.id = i.fatura_id
    WHERE i.durum = 'TAMAMLANDI'
      AND COALESCE(i.cari_hesap_id, f.cari_hesap_id) IS NOT NULL
      AND i.tutar <> 0
      AND NOT EXISTS (
          SELECT 1 FROM cari.hareket h
          WHERE h.iptal = false
            AND h.kaynak_tip = 'IADE'
            AND h.kaynak_id = i.id
      )
), ins AS (
    INSERT INTO cari.hareket
        (cari_hesap_id, tur, tutar, hareket_tarihi, aciklama,
         olusturma_tarihi, sirket_id, iptal, acilis, kaynak_tip, kaynak_id)
    SELECT cari_hesap_id,
           tur,
           tutar,
           tarih,
           '[geriye donuk] iade #' || id,
           now(),
           sirket_id,
           false,
           false,
           'IADE',
           id
    FROM aday
    RETURNING id
)
INSERT INTO cari.hareket_backfill_log (hareket_id)
SELECT id FROM ins;

-- 4) Kalan bakiye farki icin acik mutabakat satiri
--    (bakiye degismez; defter bakiye ile esitlenir, aciklama denetim izli)
WITH fark AS (
    SELECT c.id,
           c.sirket_id,
           ROUND(COALESCE(c.bakiye, 0) - COALESCE(SUM(
               CASE WHEN h.tur IN ('TAHSILAT', 'ALACAK') THEN h.tutar
                    WHEN h.tur IN ('ODEME', 'BORC')     THEN -h.tutar
                    ELSE 0 END), 0), 2) AS fark
    FROM cari.cari_hesap c
    LEFT JOIN cari.hareket h
           ON h.cari_hesap_id = c.id AND h.iptal = false
    GROUP BY c.id, c.sirket_id, c.bakiye
    HAVING ABS(ROUND(COALESCE(c.bakiye, 0) - COALESCE(SUM(
               CASE WHEN h.tur IN ('TAHSILAT', 'ALACAK') THEN h.tutar
                    WHEN h.tur IN ('ODEME', 'BORC')     THEN -h.tutar
                    ELSE 0 END), 0), 2)) >= 0.01
), aday AS (
    SELECT f.id,
           f.sirket_id,
           CASE WHEN f.fark > 0 THEN 'TAHSILAT' ELSE 'BORC' END AS tur,
           ABS(f.fark) AS tutar
    FROM fark f
    WHERE NOT EXISTS (
        SELECT 1 FROM cari.hareket h
        WHERE h.iptal = false
          AND h.kaynak_tip = 'MUTABAKAT'
          AND h.kaynak_id = f.id
    )
), ins AS (
    INSERT INTO cari.hareket
        (cari_hesap_id, tur, tutar, hareket_tarihi, aciklama,
         olusturma_tarihi, sirket_id, iptal, acilis, kaynak_tip, kaynak_id)
    SELECT id,
           tur,
           tutar,
           CURRENT_DATE,
           '[geriye donuk] bakiye mutabakati',
           now(),
           sirket_id,
           false,
           true,
           'MUTABAKAT',
           id
    FROM aday
    RETURNING id
)
INSERT INTO cari.hareket_backfill_log (hareket_id)
SELECT id FROM ins;

COMMIT;

\echo '=== Backfill sonrasi mutabakat ==='
WITH defter AS (
    SELECT c.id,
           COALESCE(c.bakiye, 0) AS bakiye,
           COALESCE(SUM(
               CASE WHEN h.tur IN ('TAHSILAT', 'ALACAK') THEN h.tutar
                    WHEN h.tur IN ('ODEME', 'BORC')     THEN -h.tutar
                    ELSE 0 END), 0) AS defter_etki
    FROM cari.cari_hesap c
    LEFT JOIN cari.hareket h
           ON h.cari_hesap_id = c.id AND h.iptal = false
    GROUP BY c.id, c.bakiye
)
SELECT COUNT(*) FILTER (WHERE ROUND(bakiye, 2) <> ROUND(defter_etki, 2)) AS farkli_cari,
       ROUND(SUM(bakiye - defter_etki), 2)                                AS toplam_fark_tl
FROM defter;
