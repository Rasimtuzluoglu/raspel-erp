CREATE SCHEMA IF NOT EXISTS cari;
CREATE SCHEMA IF NOT EXISTS envanter;
CREATE SCHEMA IF NOT EXISTS fatura;
CREATE SCHEMA IF NOT EXISTS finans;
CREATE SCHEMA IF NOT EXISTS ik;
CREATE SCHEMA IF NOT EXISTS muhasebe;
CREATE SCHEMA IF NOT EXISTS maliyet;
CREATE SCHEMA IF NOT EXISTS sistem;
CREATE SCHEMA IF NOT EXISTS satinalma;
CREATE SCHEMA IF NOT EXISTS siparis;
CREATE SCHEMA IF NOT EXISTS personel;
CREATE SCHEMA IF NOT EXISTS proje;
CREATE SCHEMA IF NOT EXISTS stok;
CREATE SCHEMA IF NOT EXISTS sube;
CREATE SCHEMA IF NOT EXISTS ticaret;

CREATE TABLE IF NOT EXISTS sistem.sirket (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(200) NOT NULL,
    kod VARCHAR(60),
    vergi_no VARCHAR(50),
    vergi_dairesi VARCHAR(100),
    adres VARCHAR(500),
    telefon VARCHAR(20),
    email VARCHAR(100),
    web_site VARCHAR(200),
    logo_url VARCHAR(500),
    aktif BOOLEAN NOT NULL DEFAULT true,
    olusturma_tarihi TIMESTAMP NOT NULL,
    parent_id BIGINT,
    tur VARCHAR(20) DEFAULT 'DIGER',
    yil INTEGER
);

CREATE TABLE IF NOT EXISTS sistem.ip_whitelist (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT,
    ip_adresi VARCHAR(100) NOT NULL,
    aciklama VARCHAR(255),
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    ekleme_tarihi DATE NOT NULL
);

CREATE TABLE IF NOT EXISTS sistem.passkey (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    kullanici_id BIGINT NOT NULL,
    credential_id VARCHAR(255) NOT NULL,
    etiket VARCHAR(100) NOT NULL,
    attested_credential_data TEXT NOT NULL,
    counter BIGINT NOT NULL DEFAULT 0,
    uv_initialized BOOLEAN NOT NULL DEFAULT TRUE,
    backup_eligible BOOLEAN,
    backed_up BOOLEAN,
    transports VARCHAR(255),
    user_handle VARCHAR(255),
    olusturma_tarihi TIMESTAMP NOT NULL,
    son_kullanma_tarihi TIMESTAMP
);
