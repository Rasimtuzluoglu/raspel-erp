-- =====================================================================
-- V191: sistem.rol tablosunu tenant kapsamli hale getirir (A plani)
--
-- DENETIM BULGUSU (Y1):
--   `sistem.rol` tablosu tenant'siz (global) tanimliydi: `ad` UNIQUE, sirket_id
--   yok. Sonuc: bir sirketin ADMIN'i "Yetki Yonetimi" ekranindan rol yetkilerini
--   degistirdiginde TUM kiracilarin yetkileri degisiyordu. Kalici cozum rol
--   tanimlarini kiracilara ayirmaktir. Gecici stopgap (yalnizca platform
--   yoneticisi guncelleyebilir) bu migration'dan sonra kaldirildi.
--
-- MODEL:
--   * `sirket_id IS NULL` satirlar SABLON'dur (mevcut global roller).
--     Yeni sirket acildiginda sablonlarin kopyasi uretilir.
--   * `sirket_id = <sirket>` satirlar o kiracinin roludur.
--   * `Kullanici.role` hala rolun ADI'dir; sema degismez.
--   * Yetki cozumu: once (ad, aktif sirket), yoksa (ad, NULL) sablonuna duser.
--     Bu yuzden migration oncesi olusan kullanici/rol iliskileri bozulmaz.
--
-- YIKICI DEGIL:
--   * Hicbir satir silinmez; mevcut global roller sablon olarak kalir.
--   * Kopyalama idempotenttir (ON CONFLICT DO NOTHING).
-- =====================================================================

-- 1) Tenant kolonu
ALTER TABLE sistem.rol ADD COLUMN IF NOT EXISTS sirket_id BIGINT;

COMMENT ON COLUMN sistem.rol.sirket_id IS
    'Kiracı (sirket) kimliği. NULL = global şablon rol (mevcut davranış).';

-- 2) `ad` uzerindeki GLOBAL unique kisitini kaldir (isim sabit varsayilmaz).
--    Kisit adi Hibernate/PostgreSQL tarafindan otomatik uretilmis olabilir
--    (or. rol_ad_key), bu yuzden pg_constraint + pg_attribute ile bulunur.
DO $$
DECLARE
    r RECORD;
BEGIN
    FOR r IN
        SELECT con.conname AS conname
        FROM pg_constraint con
        JOIN pg_class rel ON rel.oid = con.conrelid
        JOIN pg_namespace ns ON ns.oid = rel.relnamespace
        WHERE con.contype = 'u'
          AND ns.nspname = 'sistem'
          AND rel.relname = 'rol'
          AND (
                SELECT array_agg(att.attname::text ORDER BY att.attname)
                FROM unnest(con.conkey) AS k
                JOIN pg_attribute att
                  ON att.attrelid = con.conrelid AND att.attnum = k
              ) = ARRAY['ad']
    LOOP
        EXECUTE format('ALTER TABLE sistem.rol DROP CONSTRAINT %I', r.conname);
        RAISE NOTICE 'V191: sistem.rol uzerindeki global unique kisit kaldirildi: %', r.conname;
    END LOOP;
END $$;

-- 2b) Kisit degil de duz unique INDEX olarak tanimlanmis `ad` indeksi varsa
--     kaldirilir (aksi halde ikinci kiracinin ayni adli rolu eklenemez).
DO $$
DECLARE
    r RECORD;
BEGIN
    FOR r IN
        SELECT idx.relname AS idxname
        FROM pg_index i
        JOIN pg_class idx ON idx.oid = i.indexrelid
        JOIN pg_class tbl ON tbl.oid = i.indrelid
        JOIN pg_namespace ns ON ns.oid = tbl.relnamespace
        WHERE i.indisunique
          AND i.indnkeyatts = 1
          AND i.indpred IS NULL
          AND ns.nspname = 'sistem'
          AND tbl.relname = 'rol'
          AND NOT EXISTS (SELECT 1 FROM pg_constraint c WHERE c.conindid = i.indexrelid)
          AND EXISTS (
                SELECT 1 FROM pg_attribute att
                WHERE att.attrelid = tbl.oid
                  AND att.attname = 'ad'
                  AND att.attnum = ANY (i.indkey::int2[])
              )
    LOOP
        EXECUTE format('DROP INDEX sistem.%I', r.idxname);
        RAISE NOTICE 'V191: sistem.rol.ad uzerindeki unique index kaldirildi: %', r.idxname;
    END LOOP;
END $$;

-- 3) Kismi benzersiz indeksler:
--    * sablonlar (sirket_id IS NULL) icinde ad tekil,
--    * her kiracinin kendi icinde (sirket_id, ad) tekil.
CREATE UNIQUE INDEX IF NOT EXISTS uk_rol_ad_sablon
    ON sistem.rol (ad)
    WHERE sirket_id IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_rol_sirket_ad
    ON sistem.rol (sirket_id, ad)
    WHERE sirket_id IS NOT NULL;

-- 4) rol_yetki (rol_id, yetki_id) benzersizligi: kopyalama idempotent olsun.
--    Tabloda PK (rol_id, yetki_id) zaten var; varsa yeni indeks uretilmez.
DO $$
DECLARE
    var_mi BOOLEAN;
BEGIN
    SELECT EXISTS (
        SELECT 1
        FROM pg_index i
        JOIN pg_class tbl ON tbl.oid = i.indrelid
        JOIN pg_namespace ns ON ns.oid = tbl.relnamespace
        WHERE i.indisunique
          AND i.indnkeyatts = 2
          AND ns.nspname = 'sistem'
          AND tbl.relname = 'rol_yetki'
          AND (
                SELECT array_agg(att.attname::text ORDER BY att.attname)
                FROM unnest(i.indkey::int2[]) AS k
                JOIN pg_attribute att
                  ON att.attrelid = tbl.oid AND att.attnum = k
              ) = ARRAY['rol_id', 'yetki_id']
    ) INTO var_mi;

    IF NOT var_mi THEN
        CREATE UNIQUE INDEX uk_rol_yetki_rol_yetki
            ON sistem.rol_yetki (rol_id, yetki_id);
    END IF;
END $$;

-- 5) Her sirket icin sablon rollerin kopyasi (idempotent, silme yok).
INSERT INTO sistem.rol (ad, aciklama, sirket_id)
SELECT sablon.ad, sablon.aciklama, s.id
FROM sistem.rol sablon
CROSS JOIN sistem.sirket s
WHERE sablon.sirket_id IS NULL
ON CONFLICT DO NOTHING;

-- 6) Kopyalanan roller icin rol_yetki eslemeleri (sablonlardan).
--    Yalnizca HIC eslemesi olmayan kiraci rolleri doldurulur; boylece (varsa)
--    kiracinin kendi duzenledigi yetki seti asla genisletilmez.
INSERT INTO sistem.rol_yetki (rol_id, yetki_id)
SELECT hedef.id, ry.yetki_id
FROM sistem.rol sablon
JOIN sistem.rol hedef
  ON hedef.ad = sablon.ad
 AND hedef.sirket_id IS NOT NULL
JOIN sistem.rol_yetki ry ON ry.rol_id = sablon.id
WHERE sablon.sirket_id IS NULL
  AND NOT EXISTS (
        SELECT 1 FROM sistem.rol_yetki mevcut WHERE mevcut.rol_id = hedef.id
      )
ON CONFLICT DO NOTHING;

-- 7) Tenant FK: kiracinin rolleri sirkete bagli; sirket silinirse rolleri de
--    gider. sirket_id NULL (sablon) satirlar FK'yi ihlal etmez.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_rol_sirket') THEN
        ALTER TABLE sistem.rol
            ADD CONSTRAINT fk_rol_sirket
            FOREIGN KEY (sirket_id) REFERENCES sistem.sirket (id) ON DELETE CASCADE;
    END IF;
END $$;
