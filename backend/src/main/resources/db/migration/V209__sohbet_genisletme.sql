-- V209__sohbet_genisletme.sql
-- Ekip sohbeti genisletme: konu/departman kanallari, duyuru modu, sabitleme,
-- okundu bilgisiyle uyumlu mesaj turleri, mesajdan gorev/hatirlatici baglantilari
-- ve dosya merkezi. Mevcut sohbet verisi ve odalari korunur; tum alanlar
-- varsayilan degerli ve geriye uyumludur.

ALTER TABLE sistem.kullanici
    ADD COLUMN IF NOT EXISTS departman VARCHAR(30);

ALTER TABLE sistem.sohbet_oda
    ADD COLUMN IF NOT EXISTS tur VARCHAR(20) NOT NULL DEFAULT 'STANDART',
    ADD COLUMN IF NOT EXISTS baglam_turu VARCHAR(30),
    ADD COLUMN IF NOT EXISTS baglam_id BIGINT,
    ADD COLUMN IF NOT EXISTS duyuru_modu BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS departman_kodu VARCHAR(30);

CREATE UNIQUE INDEX IF NOT EXISTS uq_sohbet_oda_baglam
    ON sistem.sohbet_oda (sirket_id, baglam_turu, baglam_id)
    WHERE baglam_turu IS NOT NULL AND baglam_id IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_sohbet_oda_departman
    ON sistem.sohbet_oda (sirket_id, departman_kodu)
    WHERE departman_kodu IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_sohbet_oda_sirket_tur
    ON sistem.sohbet_oda (sirket_id, tur);

ALTER TABLE sistem.sohbet_mesaj
    ADD COLUMN IF NOT EXISTS tur VARCHAR(20) NOT NULL DEFAULT 'METIN',
    ADD COLUMN IF NOT EXISTS ses_suresi_ms INTEGER,
    ADD COLUMN IF NOT EXISTS ic_not BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX IF NOT EXISTS idx_sohbet_mesaj_sirket_tur
    ON sistem.sohbet_mesaj (sirket_id, tur, id);

-- Mesajdan acilan gorev / hatirlatici baglantilari.
CREATE TABLE IF NOT EXISTS sistem.sohbet_mesaj_baglanti (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    oda_id BIGINT,
    mesaj_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL,
    hedef_id BIGINT NOT NULL,
    olusturan_kullanici_id BIGINT NOT NULL,
    olusturma_tarihi TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_sohbet_baglanti_mesaj
    ON sistem.sohbet_mesaj_baglanti (mesaj_id);
CREATE INDEX IF NOT EXISTS idx_sohbet_baglanti_hedef
    ON sistem.sohbet_mesaj_baglanti (sirket_id, tur, hedef_id);
CREATE INDEX IF NOT EXISTS idx_sohbet_baglanti_oda
    ON sistem.sohbet_mesaj_baglanti (sirket_id, oda_id);

-- Oda ici mesaj sabitleme (kanal basina en fazla 10).
CREATE TABLE IF NOT EXISTS sistem.sohbet_sabitleme (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    oda_id BIGINT NOT NULL,
    mesaj_id BIGINT NOT NULL,
    sabitleyen_kullanici_id BIGINT NOT NULL,
    olusturma_tarihi TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_sohbet_sabitleme_oda_mesaj UNIQUE (oda_id, mesaj_id)
);

CREATE INDEX IF NOT EXISTS idx_sohbet_sabitleme_oda
    ON sistem.sohbet_sabitleme (oda_id, olusturma_tarihi);

-- Sohbet dosya merkezi meta verileri; eski mesaj dosyalari geriye donuk doldurulur.
CREATE TABLE IF NOT EXISTS sistem.sohbet_dosya (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    oda_id BIGINT,
    mesaj_id BIGINT,
    yukleyen_kullanici_id BIGINT,
    dosya_adi VARCHAR(255) NOT NULL,
    dosya_url TEXT NOT NULL,
    mime_tipi VARCHAR(120),
    boyut BIGINT,
    tur VARCHAR(20) NOT NULL DEFAULT 'DIGER',
    ses_suresi_ms INTEGER,
    arsivli BOOLEAN NOT NULL DEFAULT FALSE,
    arsivleyen_kullanici_id BIGINT,
    arsiv_tarihi TIMESTAMPTZ,
    olusturma_tarihi TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_sohbet_dosya_sirket
    ON sistem.sohbet_dosya (sirket_id, arsivli, olusturma_tarihi);
CREATE INDEX IF NOT EXISTS idx_sohbet_dosya_oda
    ON sistem.sohbet_dosya (oda_id);
CREATE INDEX IF NOT EXISTS idx_sohbet_dosya_mesaj
    ON sistem.sohbet_dosya (mesaj_id);
CREATE INDEX IF NOT EXISTS idx_sohbet_dosya_url
    ON sistem.sohbet_dosya (sirket_id, dosya_url);

INSERT INTO sistem.sohbet_dosya (
    sirket_id, oda_id, mesaj_id, yukleyen_kullanici_id,
    dosya_adi, dosya_url, mime_tipi, boyut, tur, olusturma_tarihi
)
SELECT
    m.sirket_id,
    m.oda_id,
    m.id,
    m.kullanici_id,
    COALESCE(NULLIF(BTRIM(m.mesaj), ''), substring(m.dosya_url from '[^/]+$'), 'dosya'),
    m.dosya_url,
    NULL,
    NULL,
    CASE
        WHEN m.dosya_url ~* '\.(png|jpe?g|gif|webp|bmp)$' THEN 'GORSEL'
        WHEN m.dosya_url ~* '\.(webm|ogg|mp3|m4a|wav|aac)$' THEN 'SESLI'
        WHEN m.dosya_url ~* '\.pdf$' THEN 'PDF'
        WHEN m.dosya_url ~* '\.(docx?|xlsx?|txt|csv|pptx?)$' THEN 'BELGE'
        ELSE 'DIGER'
    END,
    m.olusturma_tarihi
FROM sistem.sohbet_mesaj m
WHERE m.dosya_url IS NOT NULL
  AND m.sirket_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM sistem.sohbet_dosya d WHERE d.mesaj_id = m.id
  );
