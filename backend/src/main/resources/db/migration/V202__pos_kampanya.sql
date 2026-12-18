-- Faz 1 / Is Paketi 3: POS kampanya ve indirim motoru, hediye ceki, yonetici onay ayari
CREATE TABLE IF NOT EXISTS ticaret.pos_kampanya (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL REFERENCES sistem.sirket(id),
    ad VARCHAR(200) NOT NULL,
    aciklama VARCHAR(500),
    tur VARCHAR(20) NOT NULL,
    kapsam_turu VARCHAR(20) NOT NULL DEFAULT 'TUM_SEPET',
    hedef_deger VARCHAR(300),
    deger NUMERIC(19,2),
    al_adet INTEGER,
    ode_adet INTEGER,
    min_tutar NUMERIC(19,2),
    min_adet NUMERIC(19,2),
    maksimum_indirim NUMERIC(19,2),
    kupon_kodu VARCHAR(50),
    oncelik INTEGER NOT NULL DEFAULT 100,
    birlesebilir BOOLEAN NOT NULL DEFAULT TRUE,
    gecerli_baslangic DATE,
    gecerli_bitis DATE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_pos_kampanya_tur CHECK (tur IN ('YUZDE', 'TUTAR', 'AL_X_ODE_Y')),
    CONSTRAINT ck_pos_kampanya_kapsam CHECK (kapsam_turu IN ('TUM_SEPET', 'URUN', 'KATEGORI', 'MARKA'))
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_pos_kampanya_kupon
    ON ticaret.pos_kampanya (sirket_id, kupon_kodu)
    WHERE kupon_kodu IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_pos_kampanya_sirket_aktif
    ON ticaret.pos_kampanya (sirket_id, aktif, oncelik DESC);

CREATE TABLE IF NOT EXISTS ticaret.hediye_ceki (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL REFERENCES sistem.sirket(id),
    kod VARCHAR(50) NOT NULL,
    tutar NUMERIC(19,2) NOT NULL,
    kalan_tutar NUMERIC(19,2) NOT NULL,
    gecerli_baslangic DATE,
    gecerli_bitis DATE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    aciklama VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_hediye_ceki_tutar CHECK (tutar > 0),
    CONSTRAINT ck_hediye_ceki_kalan CHECK (kalan_tutar >= 0),
    CONSTRAINT ux_hediye_ceki_sirket_kod UNIQUE (sirket_id, kod)
);
CREATE INDEX IF NOT EXISTS idx_hediye_ceki_sirket
    ON ticaret.hediye_ceki (sirket_id, olusturma_tarihi DESC);

CREATE TABLE IF NOT EXISTS ticaret.pos_ayar (
    sirket_id BIGINT PRIMARY KEY REFERENCES sistem.sirket(id),
    yonetici_onay_esigi_tutar NUMERIC(19,2) NOT NULL DEFAULT 100.00,
    yonetici_onay_esigi_yuzde NUMERIC(9,2) NOT NULL DEFAULT 20.00,
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS kampanya_indirimi NUMERIC(19,2) NOT NULL DEFAULT 0;
ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS hediye_ceki_kodu VARCHAR(50);
ALTER TABLE fatura.fatura ADD COLUMN IF NOT EXISTS hediye_ceki_tutari NUMERIC(19,2) NOT NULL DEFAULT 0;
