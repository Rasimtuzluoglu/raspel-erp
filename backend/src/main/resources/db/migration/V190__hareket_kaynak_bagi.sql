-- =====================================================================
-- V190: Cari hareket defterinin kaynak belgeye bağlanması
--
-- DENETİM BULGUSU:
--   1) Fatura peşin tahsilatı (odenen_tutar) cari bakiyeyi güncelliyor ama
--      `cari.hareket` defterinde satır üretmiyordu.
--   2) İadeler ekstrede hiç görünmüyordu (yalnızca `cari_hesap.bakiye`
--      alanına sessizce yansıyordu).
--   3) Bu yüzden bakiye ile defter mutabık değildi; ekstre dönem başı
--      bakiyeyi bakiyeden sentetik olarak türetiyordu.
--
-- ÇÖZÜM:
--   Fatura ve iade kaynaklı otomatik cari defter satırları `kaynak_tip` +
--   `kaynak_id` ile belgeye bağlanır. Elle girilen tahsilat/ödemelerde bu
--   alanlar NULL kalır (onlar `fatura_id` ile bağlanır). Belge iptalinde
--   satırlar soft-iptal edilir (`iptal = true`), böylece denetim izi korunur
--   ve bakiye etkisi geri alınır.
--
--   `kaynak_tip` değerleri: FATURA, IADE.
--   `tur` yeni değeri: ALACAK (alacaklandırma; bakiye artırır) — VARCHAR(20)
--   olduğu için tip değişikliği gerekmez.
--
-- Geriye dönük veri: mevcut fatura/iade kayıtları için satır ÜRETİLMEZ.
-- Bu belgelerin bakiyeye etkisi bakiye alanında korunur; defter ile bakiye
-- arasındaki fark ekstre servisinde loglanır (bkz. RaporService).
--
-- Idempotent.
-- =====================================================================

ALTER TABLE cari.hareket
    ADD COLUMN IF NOT EXISTS kaynak_tip VARCHAR(20);

ALTER TABLE cari.hareket
    ADD COLUMN IF NOT EXISTS kaynak_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_hareket_kaynak
    ON cari.hareket (kaynak_tip, kaynak_id);

COMMENT ON COLUMN cari.hareket.kaynak_tip IS
    'Otomatik defter satırının kaynak belge tipi: FATURA, IADE. Elle girilen hareketlerde NULL.';
COMMENT ON COLUMN cari.hareket.kaynak_id IS
    'Otomatik defter satırının kaynak belge id''si (fatura/iade).';
