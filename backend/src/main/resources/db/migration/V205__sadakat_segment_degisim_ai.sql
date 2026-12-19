-- Backlog paketi: sadakat ekstresi, segmentli kampanya, degisim kredisi, AI maliyet/kontrol

-- 1) Sadakat puan hareket defteri (ekstre)
CREATE TABLE IF NOT EXISTS ticaret.sadakat_hareket (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT NOT NULL REFERENCES cari.cari_hesap(id) ON DELETE CASCADE,
    tur VARCHAR(30) NOT NULL,
    puan NUMERIC(19,2) NOT NULL,
    bakiye_sonrasi NUMERIC(19,2) NOT NULL,
    aciklama VARCHAR(300),
    kaynak_tip VARCHAR(30),
    kaynak_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_sadakat_hareket_cari
    ON ticaret.sadakat_hareket (sirket_id, cari_hesap_id, olusturma_tarihi DESC, id DESC);
CREATE INDEX IF NOT EXISTS idx_sadakat_hareket_sirket_tarih
    ON ticaret.sadakat_hareket (sirket_id, olusturma_tarihi DESC);

-- Mevcut bakiyeler icin acilis kaydi (geriye uyumlu ekstre baslangici)
INSERT INTO ticaret.sadakat_hareket (sirket_id, cari_hesap_id, tur, puan, bakiye_sonrasi, aciklama, kaynak_tip, olusturma_tarihi)
SELECT h.sirket_id, h.id, 'ACILIS', h.sadakat_puan, h.sadakat_puan, 'Devir bakiyesi', 'ACILIS', CURRENT_TIMESTAMP
FROM cari.cari_hesap h
WHERE h.sadakat_puan > 0
  AND NOT EXISTS (
      SELECT 1 FROM ticaret.sadakat_hareket sh
      WHERE sh.cari_hesap_id = h.id AND sh.kaynak_tip = 'ACILIS'
  );

-- 2) Degisim kredisi (tamamlanan DEGISIM iadesinden POS sepetine otomatik mahsup)
CREATE TABLE IF NOT EXISTS ticaret.degisim_kredi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_hesap_id BIGINT REFERENCES cari.cari_hesap(id),
    iade_id BIGINT NOT NULL UNIQUE REFERENCES ticaret.iade(id) ON DELETE CASCADE,
    tutar NUMERIC(19,2) NOT NULL,
    kullanilan_tutar NUMERIC(19,2) NOT NULL DEFAULT 0,
    kalan_tutar NUMERIC(19,2) NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_degisim_kredi_tutar CHECK (tutar > 0),
    CONSTRAINT ck_degisim_kredi_kalan CHECK (kalan_tutar >= 0)
);
CREATE INDEX IF NOT EXISTS idx_degisim_kredi_cari
    ON ticaret.degisim_kredi (sirket_id, cari_hesap_id, durum, olusturma_tarihi);
CREATE INDEX IF NOT EXISTS idx_degisim_kredi_sirket
    ON ticaret.degisim_kredi (sirket_id, durum, olusturma_tarihi);

ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS degisim_kredi_id BIGINT;
ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS degisim_kredi_tutari NUMERIC(19,2) NOT NULL DEFAULT 0;

-- 3) POS kampanya musteri segmenti
ALTER TABLE ticaret.pos_kampanya ADD COLUMN IF NOT EXISTS hedef_segment VARCHAR(40);

-- 4) AI kullanim / maliyet kontrol defteri
CREATE TABLE IF NOT EXISTS sistem.ai_kullanim (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    kullanici_id BIGINT,
    tur VARCHAR(30) NOT NULL,
    model VARCHAR(80),
    token_tahmini INTEGER NOT NULL DEFAULT 0,
    maliyet_tahmini NUMERIC(19,4) NOT NULL DEFAULT 0,
    basarili BOOLEAN NOT NULL DEFAULT TRUE,
    aciklama VARCHAR(300),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ai_kullanim_sirket_tarih
    ON sistem.ai_kullanim (sirket_id, olusturma_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_ai_kullanim_sirket_kullanici
    ON sistem.ai_kullanim (sirket_id, kullanici_id, olusturma_tarihi DESC);
