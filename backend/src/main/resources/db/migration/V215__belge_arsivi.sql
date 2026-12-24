-- V215__belge_arsivi.sql
-- Merkezi belge arsivi: klasor/etiket, surum gecmisi, erisim izinleri, cok kademeli
-- onay, notlar, indirme gecmisi, butunluk kontrolu, hatirlatmalar, arama metni ve
-- otomatik iliskilendirme. Mevcut sistem.belge kayitlari ve /api/belgeler korunur.

CREATE SCHEMA IF NOT EXISTS arsiv;

ALTER TABLE sistem.belge
    ADD COLUMN IF NOT EXISTS arsiv_no VARCHAR(40),
    ADD COLUMN IF NOT EXISTS tur VARCHAR(30) NOT NULL DEFAULT 'DIGER',
    ADD COLUMN IF NOT EXISTS durum VARCHAR(30) NOT NULL DEFAULT 'AKTIF',
    ADD COLUMN IF NOT EXISTS klasor_id BIGINT,
    ADD COLUMN IF NOT EXISTS aciklama VARCHAR(2000),
    ADD COLUMN IF NOT EXISTS dahili_not VARCHAR(4000),
    ADD COLUMN IF NOT EXISTS mime_tipi VARCHAR(150),
    ADD COLUMN IF NOT EXISTS boyut BIGINT,
    ADD COLUMN IF NOT EXISTS sha256 VARCHAR(64),
    ADD COLUMN IF NOT EXISTS guncel_surum_id BIGINT,
    ADD COLUMN IF NOT EXISTS onay_gerekli BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS onay_durumu VARCHAR(20) NOT NULL DEFAULT 'YOK',
    ADD COLUMN IF NOT EXISTS gizlilik VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    ADD COLUMN IF NOT EXISTS son_kullanma_tarihi DATE,
    ADD COLUMN IF NOT EXISTS sozlesme_baslangic DATE,
    ADD COLUMN IF NOT EXISTS sozlesme_bitis DATE,
    ADD COLUMN IF NOT EXISTS hatirlatma_gunleri VARCHAR(60) DEFAULT '30,15,7,1',
    ADD COLUMN IF NOT EXISTS hatirlatma_aktif BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS sorumlu_kullanici_id BIGINT,
    ADD COLUMN IF NOT EXISTS sorumlu_departman_id BIGINT,
    ADD COLUMN IF NOT EXISTS olusturan_kullanici_id BIGINT,
    ADD COLUMN IF NOT EXISTS guncelleyen_kullanici_id BIGINT,
    ADD COLUMN IF NOT EXISTS guncelleme_tarihi TIMESTAMP,
    ADD COLUMN IF NOT EXISTS arsivlendi BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS arsivlenme_tarihi TIMESTAMP,
    ADD COLUMN IF NOT EXISTS version BIGINT;

CREATE INDEX IF NOT EXISTS idx_belge_arsiv_kapsam
    ON sistem.belge (sirket_id, arsivlendi, klasor_id, tur);
CREATE INDEX IF NOT EXISTS idx_belge_arsiv_son_kullanma
    ON sistem.belge (sirket_id, son_kullanma_tarihi);

CREATE TABLE IF NOT EXISTS arsiv.klasor (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ust_klasor_id BIGINT,
    ad VARCHAR(150) NOT NULL,
    aciklama VARCHAR(500),
    renk VARCHAR(20),
    sistem_klasoru BOOLEAN NOT NULL DEFAULT FALSE,
    herkese_acik BOOLEAN NOT NULL DEFAULT FALSE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_arsiv_klasor_sirket
    ON arsiv.klasor (sirket_id, ust_klasor_id);

CREATE TABLE IF NOT EXISTS arsiv.etiket (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(80) NOT NULL,
    renk VARCHAR(20),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_arsiv_etiket UNIQUE (sirket_id, ad)
);

CREATE TABLE IF NOT EXISTS arsiv.belge_etiket (
    id BIGSERIAL PRIMARY KEY,
    belge_id BIGINT NOT NULL,
    etiket_id BIGINT NOT NULL,
    CONSTRAINT uq_arsiv_belge_etiket UNIQUE (belge_id, etiket_id)
);

CREATE TABLE IF NOT EXISTS arsiv.belge_surum (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    surum_no INTEGER NOT NULL,
    orijinal_ad VARCHAR(255) NOT NULL,
    depolama_klasoru VARCHAR(200) NOT NULL,
    depolama_adi VARCHAR(255) NOT NULL,
    mime_tipi VARCHAR(150),
    boyut BIGINT,
    sha256 VARCHAR(64),
    degisiklik_notu VARCHAR(1000),
    yukleyen_kullanici_id BIGINT,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    onay_durumu VARCHAR(20) NOT NULL DEFAULT 'YOK',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_arsiv_surum UNIQUE (belge_id, surum_no)
);

CREATE INDEX IF NOT EXISTS idx_arsiv_surum_belge
    ON arsiv.belge_surum (belge_id, surum_no DESC);

CREATE TABLE IF NOT EXISTS arsiv.belge_baglanti (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    varlik_turu VARCHAR(40) NOT NULL,
    varlik_id BIGINT NOT NULL,
    kaynak VARCHAR(20) NOT NULL DEFAULT 'MANUEL',
    guven_skoru INTEGER,
    durum VARCHAR(20) NOT NULL DEFAULT 'ONAYLANDI',
    aciklama VARCHAR(300),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_arsiv_baglanti UNIQUE (belge_id, varlik_turu, varlik_id)
);

CREATE INDEX IF NOT EXISTS idx_arsiv_baglanti_varlik
    ON arsiv.belge_baglanti (sirket_id, varlik_turu, varlik_id, durum);

CREATE TABLE IF NOT EXISTS arsiv.belge_yetki (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    hedef_tur VARCHAR(20) NOT NULL,
    hedef_id BIGINT NOT NULL,
    ozne_tur VARCHAR(20) NOT NULL,
    ozne_id BIGINT,
    ozne_rol VARCHAR(60),
    yetki VARCHAR(20) NOT NULL,
    etki VARCHAR(10) NOT NULL DEFAULT 'IZIN',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_arsiv_yetki_hedef
    ON arsiv.belge_yetki (sirket_id, hedef_tur, hedef_id);

CREATE TABLE IF NOT EXISTS arsiv.belge_not (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    kullanici_id BIGINT NOT NULL,
    icerik VARCHAR(4000) NOT NULL,
    dahili BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_arsiv_not_belge
    ON arsiv.belge_not (belge_id, olusturma_tarihi);

CREATE TABLE IF NOT EXISTS arsiv.belge_onay (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    surum_id BIGINT,
    adim_no INTEGER NOT NULL DEFAULT 1,
    toplam_adim INTEGER NOT NULL DEFAULT 1,
    onaylayici_kullanici_id BIGINT NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    gerekce VARCHAR(500),
    talep_eden_kullanici_id BIGINT,
    talep_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    karar_tarihi TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_arsiv_onay_belge
    ON arsiv.belge_onay (belge_id, adim_no);
CREATE INDEX IF NOT EXISTS idx_arsiv_onay_onaylayici
    ON arsiv.belge_onay (onaylayici_kullanici_id, durum);

CREATE TABLE IF NOT EXISTS arsiv.belge_indirme (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    surum_id BIGINT,
    kullanici_id BIGINT,
    islem VARCHAR(20) NOT NULL,
    basarili BOOLEAN NOT NULL DEFAULT TRUE,
    ip VARCHAR(64),
    user_agent VARCHAR(300),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_arsiv_indirme_belge
    ON arsiv.belge_indirme (belge_id, olusturma_tarihi DESC);

CREATE TABLE IF NOT EXISTS arsiv.butunluk_kontrol (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    surum_id BIGINT,
    beklenen_sha256 VARCHAR(64),
    bulunan_sha256 VARCHAR(64),
    durum VARCHAR(10) NOT NULL DEFAULT 'OK',
    hata_mesaji VARCHAR(500),
    kontrol_eden_kullanici_id BIGINT,
    kontrol_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_arsiv_butunluk_belge
    ON arsiv.butunluk_kontrol (belge_id, kontrol_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_arsiv_butunluk_durum
    ON arsiv.butunluk_kontrol (sirket_id, durum, kontrol_tarihi DESC);

CREATE TABLE IF NOT EXISTS arsiv.belge_hatirlatma (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    gun_once INTEGER NOT NULL DEFAULT 0,
    hedef_tarih DATE NOT NULL,
    kullanici_id BIGINT,
    gonderim_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_arsiv_hatirlatma
    ON arsiv.belge_hatirlatma (belge_id, tur, gun_once, hedef_tarih);

CREATE TABLE IF NOT EXISTS arsiv.belge_metin (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    surum_id BIGINT NOT NULL,
    icerik TEXT,
    arama_norm TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'OK',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_arsiv_metin UNIQUE (surum_id)
);

CREATE INDEX IF NOT EXISTS idx_arsiv_metin_belge
    ON arsiv.belge_metin (belge_id);

-- Varsayilan "Genel" klasoru ve eski belgelerin tasinmasi.
INSERT INTO arsiv.klasor (sirket_id, ad, aciklama, sistem_klasoru, herkese_acik, olusturma_tarihi)
SELECT DISTINCT b.sirket_id, 'Genel', 'Varsayilan şirket arşivi', TRUE, TRUE, now()
FROM sistem.belge b
WHERE b.sirket_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM arsiv.klasor k WHERE k.sirket_id = b.sirket_id AND k.sistem_klasoru = TRUE AND k.ad = 'Genel'
  );

UPDATE sistem.belge b
SET klasor_id = k.id
FROM arsiv.klasor k
WHERE b.klasor_id IS NULL
  AND k.sirket_id = b.sirket_id
  AND k.sistem_klasoru = TRUE
  AND k.ad = 'Genel';

UPDATE sistem.belge
SET tur = 'DIGER'
WHERE tur IS NULL;

-- Eski belgeler icin v1 surum kaydi; dosya adi url'den cikarilir.
INSERT INTO arsiv.belge_surum (sirket_id, belge_id, surum_no, orijinal_ad, depolama_klasoru,
                               depolama_adi, mime_tipi, boyut, sha256, yukleyen_kullanici_id, aktif, onay_durumu, olusturma_tarihi)
SELECT b.sirket_id, b.id, 1, b.dosya_adi, 'belgeler',
       regexp_replace(COALESCE(b.url, ''), '^.*/', ''),
       b.mime_tipi, b.boyut, b.sha256, b.olusturan_kullanici_id, TRUE, 'YOK', COALESCE(b.olusturma_tarihi, now())
FROM sistem.belge b
WHERE b.sirket_id IS NOT NULL
  AND COALESCE(b.url, '') <> ''
  AND NOT EXISTS (SELECT 1 FROM arsiv.belge_surum s WHERE s.belge_id = b.id);

UPDATE sistem.belge b
SET guncel_surum_id = s.id
FROM arsiv.belge_surum s
WHERE b.guncel_surum_id IS NULL
  AND s.belge_id = b.id
  AND s.surum_no = 1;

UPDATE sistem.belge b
SET sha256 = s.sha256,
    boyut = COALESCE(b.boyut, s.boyut),
    mime_tipi = COALESCE(b.mime_tipi, s.mime_tipi)
FROM arsiv.belge_surum s
WHERE s.id = b.guncel_surum_id
  AND b.sha256 IS NULL;

-- Eski tekil entity bagi -> coklu baglanti tablosu.
INSERT INTO arsiv.belge_baglanti (sirket_id, belge_id, varlik_turu, varlik_id, kaynak, durum, olusturma_tarihi)
SELECT b.sirket_id, b.id, UPPER(b.entity_adi), b.entity_id, 'MANUEL', 'ONAYLANDI', COALESCE(b.olusturma_tarihi, now())
FROM sistem.belge b
WHERE b.sirket_id IS NOT NULL
  AND b.entity_adi IS NOT NULL
  AND b.entity_id IS NOT NULL
ON CONFLICT (belge_id, varlik_turu, varlik_id) DO NOTHING;
