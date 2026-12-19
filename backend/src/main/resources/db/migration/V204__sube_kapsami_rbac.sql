-- Faz 2 / Is Paketi 5: Sube kapsami + kullanici-sube yetkilendirmesi
CREATE TABLE IF NOT EXISTS sistem.kullanici_sube (
    id BIGSERIAL PRIMARY KEY,
    kullanici_id BIGINT NOT NULL REFERENCES sistem.kullanici(id) ON DELETE CASCADE,
    sube_id BIGINT NOT NULL REFERENCES sube.sube(id) ON DELETE CASCADE,
    sirket_id BIGINT NOT NULL,
    varsayilan BOOLEAN NOT NULL DEFAULT false,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (kullanici_id, sube_id)
);
CREATE INDEX IF NOT EXISTS idx_kullanici_sube_sirket ON sistem.kullanici_sube (sirket_id, sube_id);
CREATE INDEX IF NOT EXISTS idx_kullanici_sube_kullanici ON sistem.kullanici_sube (kullanici_id);

ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS sube_id BIGINT;
ALTER TABLE ticaret.iade ADD COLUMN IF NOT EXISTS sube_id BIGINT;
ALTER TABLE muhasebe.kasa ADD COLUMN IF NOT EXISTS sube_id BIGINT;
ALTER TABLE muhasebe.pos_terminali ADD COLUMN IF NOT EXISTS sube_id BIGINT;
ALTER TABLE muhasebe.irsaliye ADD COLUMN IF NOT EXISTS sube_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_fatura_sube ON fatura.fatura (sirket_id, sube_id, tarih);
CREATE INDEX IF NOT EXISTS idx_iade_sube ON ticaret.iade (sirket_id, sube_id, tarih);
CREATE INDEX IF NOT EXISTS idx_kasa_sube ON muhasebe.kasa (sirket_id, sube_id);
CREATE INDEX IF NOT EXISTS idx_pos_terminali_sube ON muhasebe.pos_terminali (sirket_id, sube_id);
CREATE INDEX IF NOT EXISTS idx_irsaliye_sube ON muhasebe.irsaliye (sirket_id, sube_id);

-- Kanitlanabilir iliskilerden sube snapshot'i geri doldurulur.
UPDATE fatura.fatura f SET sube_id = (SELECT d.sube_id FROM sube.depo d WHERE d.id = f.depo_id)
WHERE f.sube_id IS NULL AND f.depo_id IS NOT NULL
  AND EXISTS (SELECT 1 FROM sube.depo d WHERE d.id = f.depo_id AND d.sube_id IS NOT NULL);

UPDATE ticaret.iade i SET sube_id = (SELECT f.sube_id FROM fatura.fatura f WHERE f.id = i.fatura_id)
WHERE i.sube_id IS NULL AND i.fatura_id IS NOT NULL
  AND EXISTS (SELECT 1 FROM fatura.fatura f WHERE f.id = i.fatura_id AND f.sube_id IS NOT NULL);

UPDATE muhasebe.irsaliye ir SET sube_id = (SELECT d.sube_id FROM sube.depo d WHERE d.id = ir.depo_id)
WHERE ir.sube_id IS NULL AND ir.depo_id IS NOT NULL
  AND EXISTS (SELECT 1 FROM sube.depo d WHERE d.id = ir.depo_id AND d.sube_id IS NOT NULL);

-- Tek subeli sirketlerde kasa/POS icin guvenli baslangic: tek subeye bagla.
UPDATE muhasebe.kasa k SET sube_id = (SELECT s.id FROM sube.sube s WHERE s.sirket_id = k.sirket_id)
WHERE k.sube_id IS NULL AND (SELECT COUNT(*) FROM sube.sube s WHERE s.sirket_id = k.sirket_id) = 1;

UPDATE muhasebe.pos_terminali p SET sube_id = (SELECT s.id FROM sube.sube s WHERE s.sirket_id = p.sirket_id)
WHERE p.sube_id IS NULL AND (SELECT COUNT(*) FROM sube.sube s WHERE s.sirket_id = p.sirket_id) = 1;
