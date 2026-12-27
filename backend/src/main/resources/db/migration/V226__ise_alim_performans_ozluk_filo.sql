-- V226__ise_alim_performans_ozluk_filo.sql
-- Faz 6: Ise Alim (ATS), Performans Degerlendirme, Calisan Ozluk Dosyasi ve Filo Yonetimi.
-- Genislet-only migration; mevcut tablolara dokunmaz.

CREATE SCHEMA IF NOT EXISTS isealim;
CREATE SCHEMA IF NOT EXISTS performans;
CREATE SCHEMA IF NOT EXISTS ozluk;
CREATE SCHEMA IF NOT EXISTS filo;

-- ================================================================ isealim
CREATE TABLE IF NOT EXISTS isealim.ilan (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ilan_no VARCHAR(40) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    departman VARCHAR(100),
    pozisyon VARCHAR(150),
    aciklama TEXT,
    konum VARCHAR(150),
    calisma_sekli VARCHAR(30) NOT NULL DEFAULT 'TAM_ZAMANLI',
    deneyim_seviyesi VARCHAR(20) NOT NULL DEFAULT 'UZMAN',
    maas_alt NUMERIC(19,2),
    maas_ust NUMERIC(19,2),
    acilis_tarihi DATE,
    kapanis_tarihi DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_isealim_ilan_no UNIQUE (sirket_id, ilan_no)
);
CREATE INDEX IF NOT EXISTS idx_isealim_ilan_durum ON isealim.ilan (sirket_id, durum);

CREATE TABLE IF NOT EXISTS isealim.basvuru (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ilan_id BIGINT NOT NULL,
    aday_ad VARCHAR(150) NOT NULL,
    aday_soyad VARCHAR(150) NOT NULL,
    email VARCHAR(200) NOT NULL,
    telefon VARCHAR(40),
    tc_kimlik VARCHAR(11),
    dogum_tarihi DATE,
    ozgecmis TEXT,
    kaynak VARCHAR(30) NOT NULL DEFAULT 'DIGER',
    durum VARCHAR(20) NOT NULL DEFAULT 'YENI',
    puan INT,
    notlar TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_isealim_basvuru_ilan ON isealim.basvuru (sirket_id, ilan_id);
CREATE INDEX IF NOT EXISTS idx_isealim_basvuru_durum ON isealim.basvuru (sirket_id, durum);

CREATE TABLE IF NOT EXISTS isealim.mulakat (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    basvuru_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    planlanan_tarih TIMESTAMP NOT NULL,
    sure_dk INT NOT NULL DEFAULT 60,
    konum VARCHAR(300),
    mulakatci_kullanici_id BIGINT,
    durum VARCHAR(20) NOT NULL DEFAULT 'PLANLANDI',
    notlar TEXT,
    degerlendirme TEXT,
    puan INT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_isealim_mulakat_basvuru ON isealim.mulakat (basvuru_id);

CREATE TABLE IF NOT EXISTS isealim.teklif (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    basvuru_id BIGINT NOT NULL,
    pozisyon VARCHAR(150),
    maas NUMERIC(19,2),
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    baslangic_tarihi DATE,
    son_gecerlilik DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'HAZIRLANDI',
    notlar TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_isealim_teklif_basvuru UNIQUE (basvuru_id)
);

-- ================================================================ performans
CREATE TABLE IF NOT EXISTS performans.sablon (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(200) NOT NULL,
    aciklama TEXT,
    donem_tipi VARCHAR(20) NOT NULL DEFAULT 'YILLIK',
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_performans_sablon_ad UNIQUE (sirket_id, ad)
);

CREATE TABLE IF NOT EXISTS performans.sablon_kriter (
    id BIGSERIAL PRIMARY KEY,
    sablon_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    sira INT NOT NULL DEFAULT 0,
    ad VARCHAR(250) NOT NULL,
    aciklama VARCHAR(500),
    agirlik INT NOT NULL DEFAULT 20,
    hedef_aciklama VARCHAR(500),
    olusturma_tarihi TIMESTAMP DEFAULT now()
);

CREATE TABLE IF NOT EXISTS performans.donem (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    donem_no VARCHAR(40) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    sablon_id BIGINT NOT NULL,
    baslangic_tarihi DATE NOT NULL,
    bitis_tarihi DATE NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_performans_donem_no UNIQUE (sirket_id, donem_no)
);
CREATE INDEX IF NOT EXISTS idx_performans_donem_sirket ON performans.donem (sirket_id);

CREATE TABLE IF NOT EXISTS performans.degerlendirme (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    donem_id BIGINT NOT NULL,
    personel_id BIGINT NOT NULL,
    degerlendiren_kullanici_id BIGINT,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    genel_puan NUMERIC(5,2),
    genel_yorum TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_performans_degerlendirme UNIQUE (donem_id, personel_id)
);
CREATE INDEX IF NOT EXISTS idx_performans_degerlendirme_sirket ON performans.degerlendirme (sirket_id);

CREATE TABLE IF NOT EXISTS performans.degerlendirme_puan (
    id BIGSERIAL PRIMARY KEY,
    degerlendirme_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    kriter_id BIGINT NOT NULL,
    puan INT,
    yorum VARCHAR(500),
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_performans_degerlendirme_puan UNIQUE (degerlendirme_id, kriter_id)
);

CREATE TABLE IF NOT EXISTS performans.hedef (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    personel_id BIGINT NOT NULL,
    donem_id BIGINT,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    hedef_deger NUMERIC(19,2) NOT NULL,
    gerceklesen_deger NUMERIC(19,2) NOT NULL DEFAULT 0,
    birim VARCHAR(30),
    baslangic_tarihi DATE,
    bitis_tarihi DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_performans_hedef_personel ON performans.hedef (sirket_id, personel_id);

-- ================================================================ ozluk
CREATE TABLE IF NOT EXISTS ozluk.dosya (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    personel_id BIGINT NOT NULL,
    dosya_no VARCHAR(40) NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    ise_giris_tarihi DATE,
    cikis_tarihi DATE,
    notlar TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_ozluk_dosya_personel UNIQUE (sirket_id, personel_id),
    CONSTRAINT uq_ozluk_dosya_no UNIQUE (sirket_id, dosya_no)
);
CREATE INDEX IF NOT EXISTS idx_ozluk_dosya_sirket ON ozluk.dosya (sirket_id);

CREATE TABLE IF NOT EXISTS ozluk.belge (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    dosya_id BIGINT NOT NULL,
    personel_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    dosya_adi VARCHAR(300),
    belge_id BIGINT,
    gecerlilik_tarihi DATE,
    hatirlatma_gun INT NOT NULL DEFAULT 30,
    durum VARCHAR(30) NOT NULL DEFAULT 'GECERLI',
    aciklama TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ozluk_belge_dosya ON ozluk.belge (dosya_id);
CREATE INDEX IF NOT EXISTS idx_ozluk_belge_gecerlilik ON ozluk.belge (sirket_id, gecerlilik_tarihi);

CREATE TABLE IF NOT EXISTS ozluk.gorev (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    dosya_id BIGINT NOT NULL,
    personel_id BIGINT NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    tur VARCHAR(20) NOT NULL DEFAULT 'ONBOARDING',
    sira INT NOT NULL DEFAULT 0,
    zorunlu BOOLEAN NOT NULL DEFAULT FALSE,
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    atanan_kullanici_id BIGINT,
    son_tarih DATE,
    tamamlanma_tarihi TIMESTAMP,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ozluk_gorev_dosya ON ozluk.gorev (dosya_id);

CREATE TABLE IF NOT EXISTS ozluk.olay (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    dosya_id BIGINT NOT NULL,
    personel_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    aciklama VARCHAR(500),
    kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_ozluk_olay_dosya ON ozluk.olay (dosya_id);

-- ================================================================ filo
CREATE TABLE IF NOT EXISTS filo.arac (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    plaka VARCHAR(20) NOT NULL,
    marka VARCHAR(100),
    model VARCHAR(100),
    yil INT,
    tur VARCHAR(20) NOT NULL DEFAULT 'OTOMOBIL',
    yakit_tipi VARCHAR(20) NOT NULL DEFAULT 'DIZEL',
    renk VARCHAR(50),
    sasi_no VARCHAR(100),
    motor_no VARCHAR(100),
    alis_tarihi DATE,
    alis_fiyati NUMERIC(19,2),
    guncel_km NUMERIC(19,2) NOT NULL DEFAULT 0,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    surucu_personel_id BIGINT,
    sigorta_bitis DATE,
    kasko_bitis DATE,
    muayene_bitis DATE,
    aciklama TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_filo_arac_plaka UNIQUE (sirket_id, plaka)
);
CREATE INDEX IF NOT EXISTS idx_filo_arac_durum ON filo.arac (sirket_id, durum);

CREATE TABLE IF NOT EXISTS filo.surucu (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    arac_id BIGINT,
    personel_id BIGINT,
    ad VARCHAR(150) NOT NULL,
    soyad VARCHAR(150),
    tc_kimlik VARCHAR(11),
    telefon VARCHAR(40),
    ehliyet_sinifi VARCHAR(10),
    ehliyet_no VARCHAR(50),
    ehliyet_bitis DATE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_filo_surucu_sirket ON filo.surucu (sirket_id);

CREATE TABLE IF NOT EXISTS filo.bakim (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    arac_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL DEFAULT 'PERIYODIK',
    tarih DATE NOT NULL,
    km NUMERIC(19,2),
    aciklama TEXT,
    tutar NUMERIC(19,2) NOT NULL DEFAULT 0,
    servis VARCHAR(200),
    sonraki_bakim_km NUMERIC(19,2),
    sonraki_bakim_tarihi DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'TAMAMLANDI',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now(),
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_filo_bakim_arac_tarih ON filo.bakim (arac_id, tarih);

CREATE TABLE IF NOT EXISTS filo.yakit (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    arac_id BIGINT NOT NULL,
    tarih DATE NOT NULL,
    km NUMERIC(19,2) NOT NULL,
    litre NUMERIC(11,2) NOT NULL,
    birim_fiyat NUMERIC(19,4),
    tutar NUMERIC(19,2),
    istasyon VARCHAR(200),
    yakit_tipi VARCHAR(20),
    fis_no VARCHAR(50),
    aciklama VARCHAR(300),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_filo_yakit_arac_tarih ON filo.yakit (arac_id, tarih);

CREATE TABLE IF NOT EXISTS filo.masraf (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    arac_id BIGINT NOT NULL,
    tarih DATE NOT NULL,
    tur VARCHAR(20) NOT NULL DEFAULT 'DIGER',
    aciklama VARCHAR(300),
    tutar NUMERIC(19,2) NOT NULL,
    belge_no VARCHAR(80),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_filo_masraf_arac_tarih ON filo.masraf (arac_id, tarih);

CREATE TABLE IF NOT EXISTS filo.sigorta (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    arac_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL DEFAULT 'TRAFIK',
    sirket_adi VARCHAR(200),
    police_no VARCHAR(80),
    baslangic_tarihi DATE,
    bitis_tarihi DATE,
    tutar NUMERIC(19,2),
    aciklama VARCHAR(300),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_filo_sigorta_arac ON filo.sigorta (arac_id);

-- ================================================================ yetkiler
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('ISEALIM_READ', 'Ise Alim', 'Ilan, basvuru, mulakat ve teklif goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('ISEALIM_WRITE', 'Ise Alim', 'Ilan, basvuru, mulakat, teklif ve ise alim islemleri') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('PERFORMANS_READ', 'Performans Degerlendirme', 'Sablon, donem, degerlendirme ve hedef goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('PERFORMANS_WRITE', 'Performans Degerlendirme', 'Sablon, donem, degerlendirme ve hedef olusturma/guncelleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('OZLUK_READ', 'Calisan Ozluk Dosyasi', 'Ozluk dosyasi, belge, gorev ve hatirlatma goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('OZLUK_WRITE', 'Calisan Ozluk Dosyasi', 'Ozluk dosyasi, belge, gorev ve ayrilik islemleri') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('FILO_READ', 'Filo Yonetimi', 'Arac, surucu, bakim, yakit, masraf, sigorta ve rapor goruntuleme') ON CONFLICT (kod) DO NOTHING;
INSERT INTO sistem.yetki (kod, modul, aciklama) VALUES ('FILO_WRITE', 'Filo Yonetimi', 'Arac, surucu, bakim, yakit, masraf ve sigorta olusturma/guncelleme') ON CONFLICT (kod) DO NOTHING;

-- ================================================================ least-privilege grant
DO $mig$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'raspelerp_app') THEN
        GRANT USAGE ON SCHEMA isealim TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA isealim TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA isealim TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA isealim
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA isealim
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA performans TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA performans TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA performans TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA performans
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA performans
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA ozluk TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA ozluk TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA ozluk TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA ozluk
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA ozluk
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;

        GRANT USAGE ON SCHEMA filo TO raspelerp_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA filo TO raspelerp_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA filo TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA filo
            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO raspelerp_app;
        ALTER DEFAULT PRIVILEGES IN SCHEMA filo
            GRANT USAGE, SELECT ON SEQUENCES TO raspelerp_app;
    END IF;
END $mig$;
