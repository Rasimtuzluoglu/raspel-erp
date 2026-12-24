-- V213__calisma_yonetimi.sql
-- Calisma Yonetimi: departmanlar, gorevler, alt gorev/kontrol maddeleri,
-- atamalar, bagimliliklar, yorumlar, ekler, gecmis ve tekrarlayan gorevler.
-- Expand-only; mevcut proje.gorev, ajanda_gorev ve sohbet verileri korunur.

CREATE SCHEMA IF NOT EXISTS calisma;

CREATE TABLE IF NOT EXISTS sistem.departman (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    kod VARCHAR(40),
    aciklama VARCHAR(500),
    yonetici_kullanici_id BIGINT,
    renk VARCHAR(20),
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_departman_ad UNIQUE (sirket_id, ad)
);

CREATE INDEX IF NOT EXISTS idx_departman_sirket
    ON sistem.departman (sirket_id, aktif);

ALTER TABLE sistem.kullanici
    ADD COLUMN IF NOT EXISTS departman_id BIGINT;

-- Mevcut serbest metin departman bilgilerini merkezi tabloya tasi.
INSERT INTO sistem.departman (sirket_id, ad, kod, aktif, olusturma_tarihi)
SELECT DISTINCT k.sirket_id, trim(k.departman), upper(trim(k.departman)), TRUE, now()
FROM sistem.kullanici k
WHERE k.sirket_id IS NOT NULL
  AND k.departman IS NOT NULL
  AND trim(k.departman) <> ''
ON CONFLICT (sirket_id, ad) DO NOTHING;

INSERT INTO sistem.departman (sirket_id, ad, kod, aktif, olusturma_tarihi)
SELECT DISTINCT p.sirket_id, trim(p.departman), upper(trim(p.departman)), TRUE, now()
FROM personel.personel p
WHERE p.sirket_id IS NOT NULL
  AND p.departman IS NOT NULL
  AND trim(p.departman) <> ''
ON CONFLICT (sirket_id, ad) DO NOTHING;

UPDATE sistem.kullanici k
SET departman_id = d.id
FROM sistem.departman d
WHERE k.departman_id IS NULL
  AND k.sirket_id = d.sirket_id
  AND lower(trim(k.departman)) = lower(trim(d.ad));

CREATE TABLE IF NOT EXISTS calisma.gorev (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    departman_id BIGINT,
    proje_id BIGINT,
    ust_gorev_id BIGINT,
    baslik VARCHAR(250) NOT NULL,
    aciklama VARCHAR(4000),
    durum VARCHAR(30) NOT NULL DEFAULT 'YAPILACAK',
    oncelik VARCHAR(20) NOT NULL DEFAULT 'ORTA',
    ilerleme_yuzde INTEGER NOT NULL DEFAULT 0,
    sorumlu_kullanici_id BIGINT,
    olusturan_kullanici_id BIGINT,
    baslangic_tarihi DATE,
    son_teslim_tarihi DATE,
    tamamlanma_tarihi DATE,
    son_hatirlatma_tarihi DATE,
    onay_gerekli BOOLEAN NOT NULL DEFAULT FALSE,
    onay_durumu VARCHAR(20) NOT NULL DEFAULT 'YOK',
    onaylayan_kullanici_id BIGINT,
    onay_tarihi TIMESTAMP,
    red_gerekcesi VARCHAR(500),
    kaynak_tur VARCHAR(30),
    kaynak_id BIGINT,
    gorunurluk VARCHAR(20) NOT NULL DEFAULT 'DEPARTMAN',
    tekrar_kok BOOLEAN NOT NULL DEFAULT FALSE,
    tekrar_kok_id BIGINT,
    tekrar_tip VARCHAR(20) NOT NULL DEFAULT 'YOK',
    tekrar_aralik INTEGER NOT NULL DEFAULT 1,
    tekrar_hafta_gunleri VARCHAR(30),
    tekrar_bitis_tarihi DATE,
    tekrar_sonraki_tarih DATE,
    tekrar_sira INTEGER NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    version BIGINT
);

CREATE INDEX IF NOT EXISTS idx_gorev_sirket_durum
    ON calisma.gorev (sirket_id, durum, son_teslim_tarihi);
CREATE INDEX IF NOT EXISTS idx_gorev_sirket_sorumlu
    ON calisma.gorev (sirket_id, sorumlu_kullanici_id, durum);
CREATE INDEX IF NOT EXISTS idx_gorev_sirket_departman
    ON calisma.gorev (sirket_id, departman_id, durum);
CREATE INDEX IF NOT EXISTS idx_gorev_ust
    ON calisma.gorev (ust_gorev_id);
CREATE INDEX IF NOT EXISTS idx_gorev_onay
    ON calisma.gorev (sirket_id, onay_durumu);
CREATE INDEX IF NOT EXISTS idx_gorev_tekrar
    ON calisma.gorev (sirket_id, tekrar_kok, tekrar_tip, tekrar_sonraki_tarih);

CREATE TABLE IF NOT EXISTS calisma.gorev_atanan (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    gorev_id BIGINT NOT NULL,
    kullanici_id BIGINT NOT NULL,
    rol VARCHAR(20) NOT NULL DEFAULT 'UYE',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_gorev_atanan UNIQUE (gorev_id, kullanici_id)
);

CREATE INDEX IF NOT EXISTS idx_gorev_atanan_kullanici
    ON calisma.gorev_atanan (sirket_id, kullanici_id);
CREATE INDEX IF NOT EXISTS idx_gorev_atanan_gorev
    ON calisma.gorev_atanan (gorev_id);

CREATE TABLE IF NOT EXISTS calisma.gorev_kontrol_maddesi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    gorev_id BIGINT NOT NULL,
    sira INTEGER NOT NULL DEFAULT 1,
    baslik VARCHAR(300) NOT NULL,
    tamamlandi BOOLEAN NOT NULL DEFAULT FALSE,
    tamamlayan_kullanici_id BIGINT,
    tamamlanma_tarihi TIMESTAMP,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_gorev_kontrol_gorev
    ON calisma.gorev_kontrol_maddesi (gorev_id, sira);

CREATE TABLE IF NOT EXISTS calisma.gorev_bagimliligi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    gorev_id BIGINT NOT NULL,
    oncesi_gorev_id BIGINT NOT NULL,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_gorev_bagimliligi UNIQUE (gorev_id, oncesi_gorev_id),
    CONSTRAINT chk_gorev_bagimliligi_farkli CHECK (gorev_id <> oncesi_gorev_id)
);

CREATE INDEX IF NOT EXISTS idx_gorev_bagimliligi_gorev
    ON calisma.gorev_bagimliligi (gorev_id);

CREATE TABLE IF NOT EXISTS calisma.gorev_yorum (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    gorev_id BIGINT NOT NULL,
    kullanici_id BIGINT NOT NULL,
    icerik VARCHAR(2000) NOT NULL,
    duzenlendi BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_gorev_yorum_gorev
    ON calisma.gorev_yorum (gorev_id, olusturma_tarihi);

CREATE TABLE IF NOT EXISTS calisma.gorev_ek (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    gorev_id BIGINT NOT NULL,
    yukleyen_kullanici_id BIGINT,
    dosya_adi VARCHAR(255) NOT NULL,
    depolama_adi VARCHAR(255) NOT NULL,
    mime_tipi VARCHAR(150),
    boyut BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_gorev_ek_gorev
    ON calisma.gorev_ek (gorev_id);

CREATE TABLE IF NOT EXISTS calisma.gorev_gecmis (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    gorev_id BIGINT NOT NULL,
    kullanici_id BIGINT,
    olay VARCHAR(40) NOT NULL,
    eski_deger VARCHAR(1000),
    yeni_deger VARCHAR(1000),
    aciklama VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_gorev_gecmis_gorev
    ON calisma.gorev_gecmis (gorev_id, olusturma_tarihi DESC);
