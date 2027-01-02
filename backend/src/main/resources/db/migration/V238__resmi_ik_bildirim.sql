-- Resmi IK bildirim merkezi: SGK ise giris/cikis, aylik e-Bildirge ve ISKUR takibi.
-- Dogrudan SGK/ISKUR API entegrasyonu degildir; e-Devlet uzerinden manuel gonderim
-- oncesi veri hazirlama, cikti ve durum/dosya takibi saglar.

ALTER TABLE personel.personel ADD COLUMN IF NOT EXISTS sigorta_no VARCHAR(30);
ALTER TABLE personel.personel ADD COLUMN IF NOT EXISTS meslek_kodu VARCHAR(20);
ALTER TABLE personel.personel ADD COLUMN IF NOT EXISTS calisma_turu VARCHAR(30);
ALTER TABLE personel.personel ADD COLUMN IF NOT EXISTS cikis_kodu VARCHAR(10);
ALTER TABLE personel.personel ADD COLUMN IF NOT EXISTS uyruk VARCHAR(30);

CREATE TABLE IF NOT EXISTS personel.resmi_ik_ayar (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL UNIQUE,
    isyeri_sicil_no VARCHAR(50),
    isyeri_adi VARCHAR(200),
    isveren_unvan VARCHAR(255),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP
);

CREATE TABLE IF NOT EXISTS personel.resmi_ik_bildirim (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    personel_id BIGINT,
    tur VARCHAR(30) NOT NULL,
    alt_tur VARCHAR(30),
    donem VARCHAR(7),
    islem_tarihi DATE,
    durum VARCHAR(30) NOT NULL DEFAULT 'TASLAK',
    prim_gun_sayisi INTEGER,
    kazanc NUMERIC(14,2),
    referans_no VARCHAR(100),
    gonderim_tarihi TIMESTAMP,
    notlar TEXT,
    dosya_adi VARCHAR(255),
    dosya_yolu VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_resmi_ik_bildirim_sirket
    ON personel.resmi_ik_bildirim (sirket_id, olusturma_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_resmi_ik_bildirim_personel
    ON personel.resmi_ik_bildirim (sirket_id, personel_id, tur);
CREATE INDEX IF NOT EXISTS idx_resmi_ik_bildirim_donem
    ON personel.resmi_ik_bildirim (sirket_id, donem, alt_tur);
CREATE INDEX IF NOT EXISTS idx_resmi_ik_bildirim_durum
    ON personel.resmi_ik_bildirim (sirket_id, durum);
