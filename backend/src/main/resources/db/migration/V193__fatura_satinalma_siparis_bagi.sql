-- Satinalma siparisi ile fatura bagi ayri tutulur: fatura.siparis_id satis
-- siparisini ifade eder ve o alan uzerinden dogrulanir. Satinalma faturasinin
-- siparisi bu kolonda saklanir (fatura iptalinde siparis durumu geri alinir).
ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS satinalma_siparis_id BIGINT;

COMMENT ON COLUMN fatura.fatura.satinalma_siparis_id IS
    'Faturanin olustugu satinalma siparisi (varsa); iptalde siparis durumu geri alinir';
