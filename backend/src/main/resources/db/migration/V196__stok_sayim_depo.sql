-- Depo bazli stok sayimi: sayim belirli bir depoya yapilabilsin. depo_id NULL
-- ise eski davranis (sirket toplami) korunur.
ALTER TABLE envanter.stok_sayim ADD COLUMN IF NOT EXISTS depo_id BIGINT;

COMMENT ON COLUMN envanter.stok_sayim.depo_id IS
    'Sayimin yapildigi depo; NULL ise toplam stok sayimi (legacy)';

CREATE INDEX IF NOT EXISTS idx_stok_sayim_depo ON envanter.stok_sayim(depo_id);
