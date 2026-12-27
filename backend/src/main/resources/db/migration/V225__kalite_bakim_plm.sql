-- V225__kalite_bakim_plm.sql
-- Faz 5: Kalite Yonetimi (kalite), Bakim Yonetimi (bakim) ve PLM (plm).
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE SCHEMA IF NOT EXISTS kalite;
CREATE SCHEMA IF NOT EXISTS bakim;
CREATE SCHEMA IF NOT EXISTS plm;

-- ================================================================ kalite
CREATE TABLE IF NOT EXISTS kalite.kontrol_plani (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    plan_no VARCHAR(40) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    aciklama TEXT,
    urun_id BIGINT,
    recete_id BIGINT,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_kalite_kontrol_plani_no UNIQUE (sirket_id, plan_no)
);

CREATE TABLE IF NOT EXISTS kalite.kontrol_noktasi (
    id BIGSERIAL PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    sira INT NOT NULL DEFAULT 0,
    ad VARCHAR(250) NOT NULL,
    aciklama VARCHAR(500),
    kontrol_turu VARCHAR(20) NOT NULL DEFAULT 'OLCUM',
    hedef_deger VARCHAR(100),
    tolerans_min NUMERIC(19,4),
    tolerans_max NUMERIC(19,4),
    birim VARCHAR(20),
    zorunlu BOOLEAN NOT NULL DEFAULT TRUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_kalite_kontrol_noktasi_plan ON kalite.kontrol_noktasi (plan_id);

CREATE TABLE IF NOT EXISTS kalite.kontrol_kaydi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    plan_id BIGINT NOT NULL,
    nokta_id BIGINT,
    uretim_emri_id BIGINT,
    urun_id BIGINT,
    lot_no VARCHAR(80),
    ornek_adet NUMERIC(19,2),
    olcum_deger NUMERIC(19,4),
    sonuc VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    aciklama VARCHAR(500),
    kaydeden_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_kalite_kontrol_kaydi_sirket_tarih ON kalite.kontrol_kaydi (sirket_id, olusturma_tarihi);
CREATE INDEX IF NOT EXISTS idx_kalite_kontrol_kaydi_plan ON kalite.kontrol_kaydi (plan_id);

CREATE TABLE IF NOT EXISTS kalite.ncr (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ncr_no VARCHAR(40) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    kaynak VARCHAR(30) NOT NULL DEFAULT 'DIGER',
    uretim_emri_id BIGINT,
    urun_id BIGINT,
    cari_id BIGINT,
    kok_neden TEXT,
    duzeltici_faaliyet TEXT,
    onleyici_faaliyet TEXT,
    sorumlu_kullanici_id BIGINT,
    hedef_tarih DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    kapanma_tarihi TIMESTAMP,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_kalite_ncr_no UNIQUE (sirket_id, ncr_no)
);
CREATE INDEX IF NOT EXISTS idx_kalite_ncr_durum ON kalite.ncr (sirket_id, durum);

-- ================================================================ bakim
CREATE TABLE IF NOT EXISTS bakim.ekipman (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ekipman_kodu VARCHAR(40) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    kategori VARCHAR(100),
    marka VARCHAR(100),
    model VARCHAR(100),
    seri_no VARCHAR(100),
    demirbas_id BIGINT,
    lokasyon VARCHAR(200),
    sorumlu_kullanici_id BIGINT,
    alis_tarihi DATE,
    garanti_bitis DATE,
    periyodik_gun INT,
    son_bakim_tarihi DATE,
    sonraki_bakim_tarihi DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    aciklama TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_bakim_ekipman_kodu UNIQUE (sirket_id, ekipman_kodu)
);
CREATE INDEX IF NOT EXISTS idx_bakim_ekipman_sonraki ON bakim.ekipman (sirket_id, sonraki_bakim_tarihi);

CREATE TABLE IF NOT EXISTS bakim.bakim_emri (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    emir_no VARCHAR(40) NOT NULL,
    ekipman_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL DEFAULT 'PERIYODIK',
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    oncelik VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    planlanan_tarih DATE,
    baslangic_tarihi TIMESTAMP,
    tamamlanma_tarihi TIMESTAMP,
    atanan_kullanici_id BIGINT,
    maliyet NUMERIC(19,2) NOT NULL DEFAULT 0,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_bakim_emri_no UNIQUE (sirket_id, emir_no)
);
CREATE INDEX IF NOT EXISTS idx_bakim_emri_durum ON bakim.bakim_emri (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_bakim_emri_ekipman ON bakim.bakim_emri (ekipman_id);

CREATE TABLE IF NOT EXISTS bakim.bakim_kalem (
    id BIGSERIAL PRIMARY KEY,
    emir_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL DEFAULT 'PARCA',
    aciklama VARCHAR(300) NOT NULL,
    miktar NUMERIC(19,2) NOT NULL,
    birim_fiyat NUMERIC(19,2) NOT NULL DEFAULT 0,
    toplam NUMERIC(19,2) NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_bakim_kalem_emir ON bakim.bakim_kalem (emir_id);

CREATE TABLE IF NOT EXISTS bakim.ariza (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ekipman_id BIGINT NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    oncelik VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    bildiren VARCHAR(200),
    atanan_kullanici_id BIGINT,
    bakim_emri_id BIGINT,
    baslangic_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    cozum_tarihi TIMESTAMP,
    cozum TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bakim_ariza_durum ON bakim.ariza (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_bakim_ariza_ekipman ON bakim.ariza (ekipman_id);

-- ================================================================ plm
CREATE TABLE IF NOT EXISTS plm.urun_revizyon (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    urun_id BIGINT NOT NULL,
    revizyon_kodu VARCHAR(20) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    aciklama TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    gecerlilik_tarihi DATE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_plm_urun_revizyon UNIQUE (sirket_id, urun_id, revizyon_kodu)
);
CREATE INDEX IF NOT EXISTS idx_plm_urun_revizyon_urun ON plm.urun_revizyon (sirket_id, urun_id);

CREATE TABLE IF NOT EXISTS plm.bom_kalem (
    id BIGSERIAL PRIMARY KEY,
    revizyon_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    hammadde_id BIGINT,
    aciklama VARCHAR(300),
    miktar NUMERIC(19,2) NOT NULL,
    birim VARCHAR(20),
    fire_orani NUMERIC(5,2) NOT NULL DEFAULT 0,
    sira INT NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_plm_bom_kalem_revizyon ON plm.bom_kalem (revizyon_id);

CREATE TABLE IF NOT EXISTS plm.degisiklik_talebi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    talep_no VARCHAR(40) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    kaynak VARCHAR(30) NOT NULL DEFAULT 'DIGER',
    urun_id BIGINT,
    mevcut_revizyon_id BIGINT,
    hedef_revizyon_id BIGINT,
    gerekce TEXT,
    etki_analizi TEXT,
    oncelik VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    sorumlu_kullanici_id BIGINT,
    hedef_tarih DATE,
    onaylayan_kullanici_id BIGINT,
    onay_tarihi TIMESTAMP,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_plm_degisiklik_talep_no UNIQUE (sirket_id, talep_no)
);
CREATE INDEX IF NOT EXISTS idx_plm_degisiklik_talep_durum ON plm.degisiklik_talebi (sirket_id, durum);

CREATE TABLE IF NOT EXISTS plm.teknik_dokuman (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    urun_id BIGINT NOT NULL,
    revizyon_id BIGINT,
    kod VARCHAR(40) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    tip VARCHAR(30) NOT NULL DEFAULT 'DIGER',
    versiyon INT NOT NULL DEFAULT 1,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    belge_id BIGINT,
    onceki_dokuman_id BIGINT,
    aciklama TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_plm_teknik_dokuman UNIQUE (sirket_id, urun_id, kod, versiyon)
);

-- ================================================================ yetkiler
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('KALITE_READ', 'Kalite Yonetimi', 'Kalite kontrol plan, kayit ve NCR goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('KALITE_WRITE', 'Kalite Yonetimi', 'Kalite kontrol plan, kayit ve NCR olusturma/guncelleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('BAKIM_READ', 'Bakim Yonetimi', 'Ekipman, bakim emri ve ariza goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('BAKIM_WRITE', 'Bakim Yonetimi', 'Ekipman, bakim emri ve ariza olusturma/guncelleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('PLM_READ', 'PLM', 'Urun revizyon, degisiklik talebi ve teknik dokuman goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('PLM_WRITE', 'PLM', 'Urun revizyon, degisiklik talebi ve teknik dokuman olusturma/guncelleme') ON CONFLICT (kod) DO NOTHING;

-- ================================================================ least-privilege grant
DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA kalite TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA kalite TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA kalite TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA kalite
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA kalite
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA bakim TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA bakim TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA bakim TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA bakim
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA bakim
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA plm TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA plm TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA plm TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA plm
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA plm
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
