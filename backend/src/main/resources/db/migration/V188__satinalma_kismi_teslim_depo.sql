-- Y6/O10: satınalma siparişinde kısmi mal kabul ve depo takibi.
-- teslim_alinan_miktar: kalem bazında fiilen stoğa alınan miktar (kısmi kabul).
-- depo_id: teslim alma/geri alma hareketinin yazılacağı depo; boşsa stok kartının
-- varsayılan deposu kullanılır. Geriye dönük uyumlu (nullable / default 0).
ALTER TABLE satinalma.satinalma_siparis_kalem
    ADD COLUMN IF NOT EXISTS teslim_alinan_miktar NUMERIC(19,2) NOT NULL DEFAULT 0;

ALTER TABLE satinalma.satinalma_siparis_kalem
    ADD COLUMN IF NOT EXISTS depo_id BIGINT;

ALTER TABLE satinalma.satinalma_siparis
    ADD COLUMN IF NOT EXISTS depo_id BIGINT;

ALTER TABLE satinalma.satinalma_siparis
    ADD COLUMN IF NOT EXISTS para_birimi VARCHAR(3) NOT NULL DEFAULT 'TRY';
