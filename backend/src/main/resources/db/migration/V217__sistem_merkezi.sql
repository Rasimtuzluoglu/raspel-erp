-- V217__sistem_merkezi.sql
-- Sistem Merkezi: zengin denetim izi, veri degisiklik izi, oturum/cihaz/erisim
-- kayitlari, genel islem onayi, risk uyarilari, saglik snapshot, hata merkezi,
-- yedekleme gecmisi ve surum gecmisi.

ALTER TABLE sistem.audit_log
    ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(80),
    ADD COLUMN IF NOT EXISTS oturum_id VARCHAR(100),
    ADD COLUMN IF NOT EXISTS cihaz_id VARCHAR(100),
    ADD COLUMN IF NOT EXISTS http_method VARCHAR(10),
    ADD COLUMN IF NOT EXISTS http_path VARCHAR(500),
    ADD COLUMN IF NOT EXISTS http_status INTEGER,
    ADD COLUMN IF NOT EXISTS sure_ms BIGINT,
    ADD COLUMN IF NOT EXISTS user_agent VARCHAR(500),
    ADD COLUMN IF NOT EXISTS kaynak VARCHAR(20) NOT NULL DEFAULT 'API',
    ADD COLUMN IF NOT EXISTS modul VARCHAR(80),
    ADD COLUMN IF NOT EXISTS risk_skoru INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS basarili BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS uygulama_surumu VARCHAR(40),
    ADD COLUMN IF NOT EXISTS onceki_hash VARCHAR(64),
    ADD COLUMN IF NOT EXISTS kayit_hash VARCHAR(64),
    ADD COLUMN IF NOT EXISTS zincir_sira BIGINT;

CREATE INDEX IF NOT EXISTS idx_audit_correlation ON sistem.audit_log (sirket_id, correlation_id);
CREATE INDEX IF NOT EXISTS idx_audit_zaman ON sistem.audit_log (sirket_id, tarih DESC);
CREATE INDEX IF NOT EXISTS idx_audit_kayit_hash ON sistem.audit_log (sirket_id, zincir_sira);

CREATE TABLE IF NOT EXISTS sistem.veri_degisikligi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT,
    kullanici_id BIGINT,
    correlation_id VARCHAR(80),
    varlik_turu VARCHAR(120) NOT NULL,
    varlik_id VARCHAR(120),
    tablo_adi VARCHAR(160),
    islem VARCHAR(20) NOT NULL,
    eski_deger TEXT,
    yeni_deger TEXT,
    degisen_alanlar TEXT,
    kaynak VARCHAR(20) DEFAULT 'API',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_veri_degisikligi_corr ON sistem.veri_degisikligi (sirket_id, correlation_id);
CREATE INDEX IF NOT EXISTS idx_veri_degisikligi_varlik ON sistem.veri_degisikligi (sirket_id, varlik_turu, varlik_id, olusturma_tarihi DESC);

CREATE TABLE IF NOT EXISTS sistem.cihaz (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT,
    kullanici_id BIGINT,
    cihaz_kimlik VARCHAR(120) NOT NULL,
    ad VARCHAR(200),
    platform VARCHAR(40),
    tarayici VARCHAR(80),
    isletim_sistemi VARCHAR(80),
    user_agent VARCHAR(500),
    ilk_gorulme TIMESTAMP NOT NULL DEFAULT now(),
    son_gorulme TIMESTAMP NOT NULL DEFAULT now(),
    son_ip VARCHAR(64),
    guvenilir BOOLEAN NOT NULL DEFAULT FALSE,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    engelleme_nedeni VARCHAR(300),
    engelleyen_kullanici_id BIGINT,
    engelleme_tarihi TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_cihaz_kimlik ON sistem.cihaz (sirket_id, kullanici_id, cihaz_kimlik);

CREATE TABLE IF NOT EXISTS sistem.kullanici_oturumu (
    id BIGSERIAL PRIMARY KEY,
    jti VARCHAR(100) NOT NULL UNIQUE,
    kullanici_id BIGINT,
    sirket_id BIGINT,
    cihaz_id BIGINT,
    ip VARCHAR(64),
    user_agent VARCHAR(500),
    giris_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    son_aktivite TIMESTAMP NOT NULL DEFAULT now(),
    cikis_tarihi TIMESTAMP,
    bitis_tarihi TIMESTAMP,
    sonlanma_nedeni VARCHAR(40),
    aktif BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX IF NOT EXISTS idx_oturum_kullanici ON sistem.kullanici_oturumu (sirket_id, kullanici_id, giris_tarihi DESC);
CREATE INDEX IF NOT EXISTS idx_oturum_aktif ON sistem.kullanici_oturumu (sirket_id, aktif, son_aktivite DESC);

CREATE TABLE IF NOT EXISTS sistem.erisim_kaydi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT,
    kullanici_id BIGINT,
    oturum_id VARCHAR(100),
    cihaz_id VARCHAR(120),
    ip VARCHAR(64),
    http_method VARCHAR(10),
    path VARCHAR(500),
    durum_kodu INTEGER,
    sure_ms BIGINT,
    user_agent VARCHAR(500),
    correlation_id VARCHAR(80),
    tarih TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_erisim_sirket_tarih ON sistem.erisim_kaydi (sirket_id, tarih DESC);
CREATE INDEX IF NOT EXISTS idx_erisim_kullanici ON sistem.erisim_kaydi (sirket_id, kullanici_id, tarih DESC);
CREATE INDEX IF NOT EXISTS idx_erisim_ip ON sistem.erisim_kaydi (sirket_id, ip, tarih DESC);

CREATE TABLE IF NOT EXISTS sistem.islem_onay_politikasi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    islem_kodu VARCHAR(80) NOT NULL,
    ad VARCHAR(200) NOT NULL,
    aciklama VARCHAR(500),
    modul VARCHAR(80),
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    gereken_onay INTEGER NOT NULL DEFAULT 1,
    onaylayici_roller VARCHAR(300),
    gecerlilik_dakika INTEGER NOT NULL DEFAULT 120,
    uygulama_modu VARCHAR(20) NOT NULL DEFAULT 'BLOK',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_islem_politikasi UNIQUE (sirket_id, islem_kodu)
);

CREATE TABLE IF NOT EXISTS sistem.islem_onay_talebi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    politika_id BIGINT,
    islem_kodu VARCHAR(80) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama VARCHAR(1000),
    payload TEXT,
    payload_hash VARCHAR(64),
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    talep_eden_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    son_gecerlilik TIMESTAMP,
    uygulama_tarihi TIMESTAMP,
    uygulama_sonucu VARCHAR(500),
    version BIGINT
);
CREATE INDEX IF NOT EXISTS idx_islem_talep_sirket ON sistem.islem_onay_talebi (sirket_id, durum, olusturma_tarihi DESC);

CREATE TABLE IF NOT EXISTS sistem.islem_onay_adimi (
    id BIGSERIAL PRIMARY KEY,
    talep_id BIGINT NOT NULL,
    adim_no INTEGER NOT NULL DEFAULT 1,
    onaylayici_kullanici_id BIGINT NOT NULL,
    onaylayici_rol VARCHAR(60),
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    gerekce VARCHAR(500),
    karar_tarihi TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_islem_adim_talep ON sistem.islem_onay_adimi (talep_id, adim_no);

CREATE TABLE IF NOT EXISTS sistem.risk_kurali (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    kod VARCHAR(80) NOT NULL,
    ad VARCHAR(200) NOT NULL,
    aciklama VARCHAR(500),
    seviye VARCHAR(20) NOT NULL DEFAULT 'ORTA',
    esik_sayi INTEGER,
    esik_tutar NUMERIC(19, 2),
    pencere_dakika INTEGER NOT NULL DEFAULT 15,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_risk_kurali UNIQUE (sirket_id, kod)
);

CREATE TABLE IF NOT EXISTS sistem.risk_uyarisi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    kural_kodu VARCHAR(80) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama VARCHAR(1000),
    seviye VARCHAR(20) NOT NULL DEFAULT 'ORTA',
    risk_skoru INTEGER NOT NULL DEFAULT 50,
    kullanici_id BIGINT,
    kaynak_tur VARCHAR(60),
    kaynak_id VARCHAR(120),
    correlation_id VARCHAR(80),
    kanit TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'YENI',
    atanan_kullanici_id BIGINT,
    cozum_notu VARCHAR(1000),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    guncelleme_tarihi TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_risk_uyari_sirket ON sistem.risk_uyarisi (sirket_id, durum, olusturma_tarihi DESC);

CREATE TABLE IF NOT EXISTS sistem.saglik_snapshot (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT,
    cpu_yuzde NUMERIC(6, 2),
    sistem_cpu NUMERIC(6, 2),
    load_ortalama NUMERIC(10, 2),
    heap_kullanilan BIGINT,
    heap_max BIGINT,
    ram_kullanilan BIGINT,
    ram_toplam BIGINT,
    disk_kullanilan BIGINT,
    disk_toplam BIGINT,
    db_durum VARCHAR(20),
    db_pool_aktif INTEGER,
    db_pool_bos INTEGER,
    db_pool_bekleyen INTEGER,
    redis_durum VARCHAR(20),
    rabbit_durum VARCHAR(20),
    hata_orani NUMERIC(6, 2),
    aktif_oturum INTEGER,
    durum VARCHAR(20) NOT NULL DEFAULT 'UP',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_saglik_tarih ON sistem.saglik_snapshot (olusturma_tarihi DESC);

ALTER TABLE sistem.hata_log
    ADD COLUMN IF NOT EXISTS grup_id BIGINT,
    ADD COLUMN IF NOT EXISTS kaynak VARCHAR(20) NOT NULL DEFAULT 'BACKEND',
    ADD COLUMN IF NOT EXISTS seviye VARCHAR(20) NOT NULL DEFAULT 'ERROR',
    ADD COLUMN IF NOT EXISTS stack_trace TEXT,
    ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(80),
    ADD COLUMN IF NOT EXISTS kullanici_id BIGINT,
    ADD COLUMN IF NOT EXISTS surum VARCHAR(40),
    ADD COLUMN IF NOT EXISTS user_agent VARCHAR(500),
    ADD COLUMN IF NOT EXISTS path VARCHAR(500),
    ADD COLUMN IF NOT EXISTS http_method VARCHAR(10),
    ADD COLUMN IF NOT EXISTS http_status INTEGER;

CREATE TABLE IF NOT EXISTS sistem.hata_grubu (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT NOT NULL DEFAULT 0,
    parmak_izi VARCHAR(80) NOT NULL,
    kaynak VARCHAR(20) NOT NULL DEFAULT 'BACKEND',
    modul VARCHAR(120),
    seviye VARCHAR(20) NOT NULL DEFAULT 'ERROR',
    tur VARCHAR(200),
    mesaj VARCHAR(1000),
    endpoint VARCHAR(500),
    ilk_gorulme TIMESTAMP NOT NULL DEFAULT now(),
    son_gorulme TIMESTAMP NOT NULL DEFAULT now(),
    tekrar_sayisi INTEGER NOT NULL DEFAULT 1,
    durum VARCHAR(20) NOT NULL DEFAULT 'YENI',
    atanan_kullanici_id BIGINT,
    cozum_notu VARCHAR(1000),
    son_surum VARCHAR(40)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_hata_grubu_parmak ON sistem.hata_grubu (sirket_id, parmak_izi);

CREATE TABLE IF NOT EXISTS sistem.yedek_kaydi (
    id BIGSERIAL PRIMARY KEY,
    sirket_id BIGINT,
    islem VARCHAR(30) NOT NULL,
    dosya_adi VARCHAR(300),
    tur VARCHAR(30),
    boyut BIGINT,
    sha256 VARCHAR(64),
    durum VARCHAR(20) NOT NULL DEFAULT 'BASARILI',
    baslatici_kullanici_id BIGINT,
    baslangic_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    bitis_tarihi TIMESTAMP,
    aciklama VARCHAR(500),
    hata_mesaji VARCHAR(1000)
);
CREATE INDEX IF NOT EXISTS idx_yedek_kaydi_tarih ON sistem.yedek_kaydi (baslangic_tarihi DESC);

CREATE TABLE IF NOT EXISTS sistem.surum_gecmisi (
    id BIGSERIAL PRIMARY KEY,
    surum VARCHAR(40) NOT NULL,
    commit_sha VARCHAR(80),
    yayin_tarihi TIMESTAMP NOT NULL DEFAULT now(),
    ortam VARCHAR(40),
    dagitim_turu VARCHAR(40) DEFAULT 'DAGITIM',
    uygulayan VARCHAR(120),
    migrationlar TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'BASARILI',
    saglik_kontrolu VARCHAR(30),
    notlar VARCHAR(1000)
);
CREATE INDEX IF NOT EXISTS idx_surum_gecmisi_tarih ON sistem.surum_gecmisi (yayin_tarihi DESC);
