-- V208: Karma/parcali odeme satirlari (POS ve Satis).
-- Fatura uzerindeki ozet alanlar (odeme_yontemi, odenen_tutar, odeme_durumu)
-- geriye uyumluluk icin korunur; yeni kayitlarda tender kirilimi bu tabloda tutulur.

CREATE TABLE IF NOT EXISTS fatura.fatura_odeme (
    id BIGSERIAL PRIMARY KEY,
    fatura_id BIGINT NOT NULL REFERENCES fatura.fatura (id) ON DELETE CASCADE,
    sirket_id BIGINT NOT NULL,
    sira INTEGER NOT NULL DEFAULT 1,
    odeme_yontemi VARCHAR(20) NOT NULL,
    tutar NUMERIC(19, 2) NOT NULL,
    kasa_id BIGINT,
    banka_id BIGINT,
    pos_terminali_id BIGINT,
    pos_ad VARCHAR(150),
    taksit_kurum VARCHAR(255),
    taksit_tutar NUMERIC(19, 2),
    taksit_sayisi INTEGER,
    periyot_ay INTEGER,
    komisyon_tutar NUMERIC(19, 2),
    valor_tarihi DATE,
    aciklama VARCHAR(300),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_fatura_odeme_tutar CHECK (tutar > 0)
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_fatura_odeme_sira
    ON fatura.fatura_odeme (fatura_id, sira);
CREATE INDEX IF NOT EXISTS idx_fatura_odeme_fatura
    ON fatura.fatura_odeme (fatura_id);
CREATE INDEX IF NOT EXISTS idx_fatura_odeme_sirket_yontem
    ON fatura.fatura_odeme (sirket_id, odeme_yontemi);

COMMENT ON TABLE fatura.fatura_odeme IS 'Fatura odeme tender satirlari (NAKIT/KART/HAVALE/TAKSIT/VERESIYE; KARMA odeme kirilimi)';
