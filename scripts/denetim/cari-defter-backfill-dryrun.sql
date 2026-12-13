-- Cari defter backfill — SALT OKUNUR ön rapor (dry-run).
--
-- Amaç: V190 sonrası ekstre yalnız `cari.hareket` defterini okur. V190 öncesi
-- kesilmiş faturalar ve tamamlanmış iadeler defter satırı üretmediği için
-- ekstrede görünmez ve cari bakiyesi defterle uyuşmayabilir.
--
-- Bu dosya HİÇBİR ŞEY YAZMAZ. Önce buradaki sayıları inceleyin, sonra
-- cari-defter-backfill.sql dosyasını çalıştırın.
--
-- Not: Türkçe karakter içermez (psql istemci kodlamasından bağımsız çalışsın).

\echo '=== 1) Kaynak satiri eksik KESILDI faturalar (tur bazinda) ==='
SELECT f.tur,
       COUNT(*)                                                        AS fatura_sayisi,
       ROUND(SUM(f.genel_toplam * COALESCE(f.kur, 1)), 2)              AS genel_toplam_tl,
       ROUND(SUM(COALESCE(f.odenen_tutar, 0) * COALESCE(f.kur, 1)), 2) AS pesin_tahsilat_tl
FROM fatura.fatura f
WHERE f.durum = 'KESILDI'
  AND f.cari_hesap_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM cari.hareket h
      WHERE h.iptal = false
        AND (
            (h.kaynak_tip = 'FATURA' AND h.kaynak_id = f.id)
            OR (h.fatura_id = f.id AND h.tur IN ('BORC', 'ALACAK'))
        )
  )
GROUP BY f.tur
ORDER BY f.tur;

\echo '=== 2) Kaynak satiri eksik TAMAMLANDI iadeler (tur bazinda) ==='
SELECT COALESCE(i.tur, 'SATIS') AS iade_turu,
       COUNT(*)                 AS iade_sayisi,
       ROUND(SUM(i.tutar), 2)   AS toplam_tl
FROM ticaret.iade i
LEFT JOIN fatura.fatura f ON f.id = i.fatura_id
WHERE i.durum = 'TAMAMLANDI'
  AND COALESCE(i.cari_hesap_id, f.cari_hesap_id) IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM cari.hareket h
      WHERE h.iptal = false
        AND h.kaynak_tip = 'IADE'
        AND h.kaynak_id = i.id
  )
GROUP BY COALESCE(i.tur, 'SATIS')
ORDER BY 1;

\echo '=== 3) Defter ile bakiye uyusmayan cari sayisi ==='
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
       ROUND(SUM(bakiye - defter_etki), 2)                                AS toplam_fark_tl,
       COUNT(*)                                                            AS toplam_cari
FROM defter;

\echo '=== 4) Ornek: ilk 10 uyusmayan cari ==='
WITH defter AS (
    SELECT c.id, c.ad, c.sirket_id,
           COALESCE(c.bakiye, 0) AS bakiye,
           COALESCE(SUM(
               CASE WHEN h.tur IN ('TAHSILAT', 'ALACAK') THEN h.tutar
                    WHEN h.tur IN ('ODEME', 'BORC')     THEN -h.tutar
                    ELSE 0 END), 0) AS defter_etki
    FROM cari.cari_hesap c
    LEFT JOIN cari.hareket h
           ON h.cari_hesap_id = c.id AND h.iptal = false
    GROUP BY c.id, c.ad, c.sirket_id, c.bakiye
)
SELECT id, ad, sirket_id, bakiye, defter_etki, ROUND(bakiye - defter_etki, 2) AS fark
FROM defter
WHERE ROUND(bakiye, 2) <> ROUND(defter_etki, 2)
ORDER BY ABS(bakiye - defter_etki) DESC
LIMIT 10;
