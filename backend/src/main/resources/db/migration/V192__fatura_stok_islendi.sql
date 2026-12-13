-- Satinalma kabulunde stok zaten islendiyse fatura iptali stoğu ikinci kez
-- geri almamali. Faturaya kalici bir bayrak eklenir.
ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS stok_islendi BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN fatura.fatura.stok_islendi IS
    'Stok hareketi fatura kesilmeden once islendi (satinalma kabulu); iptal/yeniden kesme stok uretmez';

-- Geriye donuk: siparisi teslim alinmis (stok_islendi=true) ALIS faturalari.
UPDATE fatura.fatura f
SET stok_islendi = TRUE
FROM satinalma.satinalma_siparis s
WHERE f.siparis_id = s.id
  AND f.tur = 'ALIS'
  AND s.stok_islendi = TRUE;
