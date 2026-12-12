-- İrsaliye → fatura dönüşümünde stok çift düşümü taraması (salt okunur).
--
-- Aralık 2026 denetiminde bulunan hata: `irsaliyeStokIslenmisMi()` yalnız
-- "KESILDI" durumunu aradığı için `SEVK_EDILDI` irsaliyelerin faturası
-- kesilirken stok ikinci kez düşebiliyordu. Kod düzeltildi; bu sorgu
-- geçmişte oluşmuş çift hareketleri tespit etmek içindir.
--
-- Beklenen sağlıklı sonuç: 0 satır.
-- Çıktı varsa: aynı stok için hem IRSALIYE hem FATURA kaynaklı çıkış
-- hareketi var demektir; miktar farkı stok fazlası olarak düzeltilmelidir.

SELECT
    i.id                AS irsaliye_id,
    i.irsaliye_no,
    i.durum             AS irsaliye_durum,
    f.id                AS fatura_id,
    f.fatura_numarasi,
    f.durum             AS fatura_durum,
    h.stok_id,
    SUM(CASE WHEN h.kaynak_tip = 'IRSALIYE' THEN h.miktar ELSE 0 END) AS irsaliye_hareket,
    SUM(CASE WHEN h.kaynak_tip = 'FATURA'   THEN h.miktar ELSE 0 END) AS fatura_hareket
FROM muhasebe.irsaliye i
JOIN fatura.fatura f
       ON f.id = i.fatura_id
JOIN stok.stok_hareket h
       ON (h.kaynak_tip = 'IRSALIYE' AND h.kaynak_id = i.id)
       OR (h.kaynak_tip = 'FATURA'   AND h.kaynak_id = f.id)
WHERE i.durum IN ('SEVK_EDILDI', 'TESLIM_EDILDI')
GROUP BY i.id, i.irsaliye_no, i.durum, f.id, f.fatura_no, f.durum, h.stok_id
HAVING SUM(CASE WHEN h.kaynak_tip = 'IRSALIYE' THEN h.miktar ELSE 0 END) <> 0
   AND SUM(CASE WHEN h.kaynak_tip = 'FATURA'   THEN h.miktar ELSE 0 END) <> 0
ORDER BY i.id, h.stok_id;

-- Özet: kaç stok satırı etkilenmiş?
SELECT COUNT(*) AS etkilenen_stok_satiri
FROM (
    SELECT h.stok_id
    FROM muhasebe.irsaliye i
    JOIN fatura.fatura f ON f.id = i.fatura_id
    JOIN stok.stok_hareket h
           ON (h.kaynak_tip = 'IRSALIYE' AND h.kaynak_id = i.id)
           OR (h.kaynak_tip = 'FATURA'   AND h.kaynak_id = f.id)
    WHERE i.durum IN ('SEVK_EDILDI', 'TESLIM_EDILDI')
    GROUP BY i.id, h.stok_id
    HAVING SUM(CASE WHEN h.kaynak_tip = 'IRSALIYE' THEN h.miktar ELSE 0 END) <> 0
       AND SUM(CASE WHEN h.kaynak_tip = 'FATURA'   THEN h.miktar ELSE 0 END) <> 0
) t;
