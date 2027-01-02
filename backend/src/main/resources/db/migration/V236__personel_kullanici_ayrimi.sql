-- Personel ve kullanici hesabi ayrimi:
-- Sofor kimligi artik aktif SOFOR personel kaydidir (personel.id).
-- Eski kullanici id'sine bagli teslimat/siparis/irsaliye atamalari,
-- personel.kullanici_id eslesmesi uzerinden personel id'sine tasinir.

UPDATE ticaret.teslimat t
SET driver_id = (SELECT MIN(p.id) FROM personel.personel p WHERE p.kullanici_id = t.driver_id)
WHERE EXISTS (SELECT 1 FROM personel.personel p WHERE p.kullanici_id = t.driver_id);

UPDATE siparis.siparis s
SET driver_id = (SELECT MIN(p.id) FROM personel.personel p WHERE p.kullanici_id = s.driver_id)
WHERE EXISTS (SELECT 1 FROM personel.personel p WHERE p.kullanici_id = s.driver_id);

UPDATE muhasebe.irsaliye i
SET sofor_id = (SELECT MIN(p.id) FROM personel.personel p WHERE p.kullanici_id = i.sofor_id)
WHERE EXISTS (SELECT 1 FROM personel.personel p WHERE p.kullanici_id = i.sofor_id);

-- Onceki otomatik sofor hesabi olusturma adiminin urettigi gecici hesaplari kaldir.
-- Kullanici tarafindan secilmis mevcut hesaplar (ornek: sofor1) korunur.
UPDATE personel.personel p
SET kullanici_id = NULL
WHERE p.kullanici_id IN (
    SELECT k.id FROM sistem.kullanici k
    WHERE k.username IN ('sofor_bilal_durmaz', 'sofor_mehmetali_akkan', 'sofor_hasan_kartal')
);

DELETE FROM sistem.kullanici k
WHERE k.username IN ('sofor_bilal_durmaz', 'sofor_mehmetali_akkan', 'sofor_hasan_kartal')
  AND k.role = 'DRIVER';
