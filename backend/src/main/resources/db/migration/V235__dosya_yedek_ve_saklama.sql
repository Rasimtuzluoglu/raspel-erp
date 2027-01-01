-- V235__dosya_yedek_ve_saklama.sql
-- rclone tabanli bulut dosya yedegi (tek satir yapilandirma + son calisma durumu).
-- Kimlik bilgileri burada TUTULMAZ; rclone remote tanimi sunucudaki
-- rclone.conf dosyasinda yasar. Bu tablo yalnizca remote adi, hedef klasor,
-- zamanlama ve durum bilgisini saklar.

CREATE TABLE IF NOT EXISTS sistem.dosya_yedek_ayar (
    id BIGINT PRIMARY KEY,
    aktif BOOLEAN NOT NULL DEFAULT FALSE,
    rclone_remote VARCHAR(255) NOT NULL DEFAULT '',
    hedef_klasor VARCHAR(255) NOT NULL DEFAULT 'RasPel/Yedek',
    gunluk_saat VARCHAR(5) NOT NULL DEFAULT '03:10',
    son_durum VARCHAR(20) NOT NULL DEFAULT 'HIC',
    son_baslama TIMESTAMP,
    son_bitis TIMESTAMP,
    son_basari TIMESTAMP,
    son_otomatik_tarih DATE,
    son_hata VARCHAR(2000),
    son_nesne_sayisi BIGINT,
    son_boyut BIGINT,
    guncelleme_tarihi TIMESTAMP NOT NULL DEFAULT now()
);

INSERT INTO sistem.dosya_yedek_ayar (id)
SELECT 1
WHERE NOT EXISTS (SELECT 1 FROM sistem.dosya_yedek_ayar WHERE id = 1);

-- Saklama temizligi sorgulari (sohbet 24 ay, kapanmis gorev 36 ay) icin
-- tarih/durum indeksleri. Mevcut kayitlarda tarama maliyetini dusurur.
CREATE INDEX IF NOT EXISTS idx_sohbet_mesaj_tarih
    ON sistem.sohbet_mesaj (olusturma_tarihi, id);
CREATE INDEX IF NOT EXISTS idx_sohbet_dosya_mesaj_tarih
    ON sistem.sohbet_dosya (mesaj_id, olusturma_tarihi);
CREATE INDEX IF NOT EXISTS idx_gorev_durum_guncelleme
    ON calisma.gorev (durum, guncelleme_tarihi, id);
