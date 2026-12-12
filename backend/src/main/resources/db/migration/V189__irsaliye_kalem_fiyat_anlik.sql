-- V189__irsaliye_kalem_fiyat_anlik.sql
-- Sorun: irsaliye kaleminde fiyat/KDV saklanmiyordu; faturaya donusumde stok kartinin
-- GUNCEL satis fiyati ve bugunun tarihi kullaniliyordu. Gecmis tarihli sevklerde
-- fatura hem yanlis tarihli hem de sonradan degisen fiyatla kesiliyordu.
-- Cozum: kalem bazinda belge anindaki birim fiyat ve KDV oranini sakla.
ALTER TABLE muhasebe.irsaliye_kalem
    ADD COLUMN IF NOT EXISTS birim_fiyat NUMERIC(19, 4);

ALTER TABLE muhasebe.irsaliye_kalem
    ADD COLUMN IF NOT EXISTS kdv_orani NUMERIC(5, 2);

-- Geriye donuk uyum: mevcut satirlar icin migration anindaki stok fiyati snapshot alinir.
-- (Belge anindaki gercek fiyat bilinmedigi icin en yakin deger; yeni belgeler kendi
-- snapshot'ini olusturma aninda yazar.)
UPDATE muhasebe.irsaliye_kalem k
SET birim_fiyat = COALESCE(s.satis_fiyati, s.fiyat, 0),
    kdv_orani = COALESCE(s.kdv_orani, 20)
FROM stok.stok s
WHERE k.stok_id = s.id
  AND k.birim_fiyat IS NULL;
