CREATE SCHEMA IF NOT EXISTS cari;
CREATE SCHEMA IF NOT EXISTS calisma;
CREATE SCHEMA IF NOT EXISTS arsiv;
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
CREATE SCHEMA IF NOT EXISTS istisna;
CREATE SCHEMA IF NOT EXISTS destek;
CREATE SCHEMA IF NOT EXISTS bilgi;
CREATE SCHEMA IF NOT EXISTS imza;
CREATE SCHEMA IF NOT EXISTS servis;
CREATE SCHEMA IF NOT EXISTS tedarik;
CREATE SCHEMA IF NOT EXISTS kalite;
CREATE SCHEMA IF NOT EXISTS bakim;
CREATE SCHEMA IF NOT EXISTS plm;

CREATE TABLE IF NOT EXISTS servis.is_emri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    is_emri_no VARCHAR(40) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'YENI',
    oncelik VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    musteri_ad VARCHAR(200),
    iletisim_telefon VARCHAR(40),
    adres VARCHAR(500),
    cihaz_adi VARCHAR(200),
    cihaz_seri_no VARCHAR(100),
    garanti_bitis DATE,
    atanan_kullanici_id BIGINT,
    randevu_baslangic TIMESTAMP,
    randevu_bitis TIMESTAMP,
    sla_dakika INTEGER,
    sla_hedef TIMESTAMP,
    ucret NUMERIC(19,2),
    notlar TEXT,
    cari_id BIGINT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    tamamlanma_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_servis_is_emri_no UNIQUE (sirket_id, is_emri_no)
);
CREATE INDEX IF NOT EXISTS idx_servis_is_emri_durum ON servis.is_emri (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_servis_is_emri_atanan ON servis.is_emri (sirket_id, atanan_kullanici_id);
CREATE INDEX IF NOT EXISTS idx_servis_is_emri_sla ON servis.is_emri (sirket_id, sla_hedef);

CREATE TABLE IF NOT EXISTS servis.is_emri_kalem (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    is_emri_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL,
    stok_id BIGINT,
    aciklama VARCHAR(300),
    adet NUMERIC(19,2) NOT NULL DEFAULT 1,
    birim_fiyat NUMERIC(19,2) NOT NULL DEFAULT 0,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    toplam NUMERIC(19,2) NOT NULL DEFAULT 0,
    stok_dusuldu BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS servis.olay (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    is_emri_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    aciklama VARCHAR(500),
    kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_servis_olay_emri ON servis.olay (is_emri_id, olusturma_tarihi);

CREATE TABLE IF NOT EXISTS tedarik.rfq (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    rfq_no VARCHAR(40) NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    talep_id BIGINT,
    son_teklif_tarihi DATE,
    durum VARCHAR(30) NOT NULL DEFAULT 'TASLAK',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_tedarik_rfq_no UNIQUE (sirket_id, rfq_no)
);

CREATE TABLE IF NOT EXISTS tedarik.rfq_kalem (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    stok_id BIGINT,
    aciklama VARCHAR(300),
    miktar NUMERIC(19,2) NOT NULL DEFAULT 1,
    birim VARCHAR(20),
    hedef_fiyat NUMERIC(19,2),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS tedarik.rfq_tedarikci (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    durum VARCHAR(20) NOT NULL DEFAULT 'DAVET_EDILDI',
    token VARCHAR(80) UNIQUE,
    gonderim_tarihi TIMESTAMP,
    teklif_verme_tarihi TIMESTAMP,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_tedarik_rfq_tedarikci_rfq ON tedarik.rfq_tedarikci (rfq_id);
CREATE INDEX IF NOT EXISTS idx_tedarik_rfq_tedarikci_token ON tedarik.rfq_tedarikci (token);

CREATE TABLE IF NOT EXISTS tedarik.rfq_teklif (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rfq_id BIGINT NOT NULL,
    rfq_tedarikci_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    gecerlilik_tarihi DATE,
    teslim_suresi_gun INTEGER,
    genel_toplam NUMERIC(19,2) NOT NULL DEFAULT 0,
    notlar VARCHAR(500),
    durum VARCHAR(20) NOT NULL DEFAULT 'VERILDI',
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_tedarik_rfq_teklif_tedarikci UNIQUE (rfq_tedarikci_id)
);

CREATE TABLE IF NOT EXISTS tedarik.rfq_teklif_kalem (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    teklif_id BIGINT NOT NULL,
    rfq_kalem_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    birim_fiyat NUMERIC(19,2) NOT NULL DEFAULT 0,
    miktar NUMERIC(19,2) NOT NULL DEFAULT 0,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    toplam NUMERIC(19,2) NOT NULL DEFAULT 0,
    marka_model VARCHAR(150),
    teslim_suresi_gun INTEGER,
    CONSTRAINT uq_tedarik_teklif_kalem UNIQUE (teklif_id, rfq_kalem_id)
);

CREATE TABLE IF NOT EXISTS tedarik.cerceve_anlasma (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    anlasma_no VARCHAR(40) NOT NULL,
    cari_id BIGINT NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    baslangic_tarihi DATE,
    bitis_tarihi DATE,
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    limit_tutar NUMERIC(19,2),
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_tedarik_cerceve_anlasma_no UNIQUE (sirket_id, anlasma_no)
);

CREATE TABLE IF NOT EXISTS tedarik.cerceve_anlasma_kalem (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    anlasma_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    stok_id BIGINT,
    aciklama VARCHAR(300),
    birim VARCHAR(20),
    birim_fiyat NUMERIC(19,2) NOT NULL DEFAULT 0,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    miktar_limiti NUMERIC(19,2),
    kullanilan_miktar NUMERIC(19,2) NOT NULL DEFAULT 0,
    aktif BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS tedarik.tedarikci_puan (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    rfq_id BIGINT,
    puan INTEGER NOT NULL,
    "not" VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_tedarik_tedarikci_puan ON tedarik.tedarikci_puan (sirket_id, cari_id);

-- Faz 5: Kalite, Bakim, PLM
CREATE TABLE IF NOT EXISTS kalite.kontrol_plani (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    plan_no VARCHAR(40) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    aciklama TEXT,
    urun_id BIGINT,
    recete_id BIGINT,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_kalite_kontrol_plani_no UNIQUE (sirket_id, plan_no)
);

CREATE TABLE IF NOT EXISTS kalite.kontrol_noktasi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    sira INTEGER NOT NULL DEFAULT 0,
    ad VARCHAR(250) NOT NULL,
    aciklama VARCHAR(500),
    kontrol_turu VARCHAR(20) NOT NULL DEFAULT 'OLCUM',
    hedef_deger VARCHAR(100),
    tolerans_min NUMERIC(19,4),
    tolerans_max NUMERIC(19,4),
    birim VARCHAR(20),
    zorunlu BOOLEAN NOT NULL DEFAULT TRUE,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_kalite_kontrol_noktasi_plan ON kalite.kontrol_noktasi (plan_id);

CREATE TABLE IF NOT EXISTS kalite.kontrol_kaydi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_kalite_kontrol_kaydi_sirket_tarih ON kalite.kontrol_kaydi (sirket_id, olusturma_tarihi);
CREATE INDEX IF NOT EXISTS idx_kalite_kontrol_kaydi_plan ON kalite.kontrol_kaydi (plan_id);

CREATE TABLE IF NOT EXISTS kalite.ncr (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_kalite_ncr_no UNIQUE (sirket_id, ncr_no)
);
CREATE INDEX IF NOT EXISTS idx_kalite_ncr_durum ON kalite.ncr (sirket_id, durum);

CREATE TABLE IF NOT EXISTS bakim.ekipman (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    periyodik_gun INTEGER,
    son_bakim_tarihi DATE,
    sonraki_bakim_tarihi DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    aciklama TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_bakim_ekipman_kodu UNIQUE (sirket_id, ekipman_kodu)
);
CREATE INDEX IF NOT EXISTS idx_bakim_ekipman_sonraki ON bakim.ekipman (sirket_id, sonraki_bakim_tarihi);

CREATE TABLE IF NOT EXISTS bakim.bakim_emri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_bakim_emri_no UNIQUE (sirket_id, emir_no)
);
CREATE INDEX IF NOT EXISTS idx_bakim_emri_durum ON bakim.bakim_emri (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_bakim_emri_ekipman ON bakim.bakim_emri (ekipman_id);

CREATE TABLE IF NOT EXISTS bakim.bakim_kalem (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    emir_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL DEFAULT 'PARCA',
    aciklama VARCHAR(300) NOT NULL,
    miktar NUMERIC(19,2) NOT NULL,
    birim_fiyat NUMERIC(19,2) NOT NULL DEFAULT 0,
    toplam NUMERIC(19,2) NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_bakim_kalem_emir ON bakim.bakim_kalem (emir_id);

CREATE TABLE IF NOT EXISTS bakim.ariza (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ekipman_id BIGINT NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama TEXT,
    oncelik VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    durum VARCHAR(20) NOT NULL DEFAULT 'ACIK',
    bildiren VARCHAR(200),
    atanan_kullanici_id BIGINT,
    bakim_emri_id BIGINT,
    baslangic_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cozum_tarihi TIMESTAMP,
    cozum TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_bakim_ariza_durum ON bakim.ariza (sirket_id, durum);
CREATE INDEX IF NOT EXISTS idx_bakim_ariza_ekipman ON bakim.ariza (ekipman_id);

CREATE TABLE IF NOT EXISTS plm.urun_revizyon (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    urun_id BIGINT NOT NULL,
    revizyon_kodu VARCHAR(20) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    aciklama TEXT,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    gecerlilik_tarihi DATE,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_plm_urun_revizyon UNIQUE (sirket_id, urun_id, revizyon_kodu)
);
CREATE INDEX IF NOT EXISTS idx_plm_urun_revizyon_urun ON plm.urun_revizyon (sirket_id, urun_id);

CREATE TABLE IF NOT EXISTS plm.bom_kalem (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    revizyon_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    hammadde_id BIGINT,
    aciklama VARCHAR(300),
    miktar NUMERIC(19,2) NOT NULL,
    birim VARCHAR(20),
    fire_orani NUMERIC(5,2) NOT NULL DEFAULT 0,
    sira INTEGER NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_plm_bom_kalem_revizyon ON plm.bom_kalem (revizyon_id);

CREATE TABLE IF NOT EXISTS plm.degisiklik_talebi (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_plm_degisiklik_talep_no UNIQUE (sirket_id, talep_no)
);
CREATE INDEX IF NOT EXISTS idx_plm_degisiklik_talep_durum ON plm.degisiklik_talebi (sirket_id, durum);

CREATE TABLE IF NOT EXISTS plm.teknik_dokuman (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    urun_id BIGINT NOT NULL,
    revizyon_id BIGINT,
    kod VARCHAR(40) NOT NULL,
    ad VARCHAR(250) NOT NULL,
    tip VARCHAR(30) NOT NULL DEFAULT 'DIGER',
    versiyon INTEGER NOT NULL DEFAULT 1,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    belge_id BIGINT,
    onceki_dokuman_id BIGINT,
    aciklama TEXT,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT DEFAULT 0,
    CONSTRAINT uq_plm_teknik_dokuman UNIQUE (sirket_id, urun_id, kod, versiyon)
);

CREATE TABLE IF NOT EXISTS sistem.seri_sayac (
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(20) NOT NULL,
    deger INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT pk_seri_sayac PRIMARY KEY (sirket_id, tur)
);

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

CREATE SCHEMA IF NOT EXISTS abonelik;
CREATE SCHEMA IF NOT EXISTS pazarlama;

CREATE TABLE IF NOT EXISTS abonelik.plan (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(200) NOT NULL,
    aciklama VARCHAR(500),
    tutar NUMERIC(19,2) NOT NULL DEFAULT 0,
    para_birimi VARCHAR(10) NOT NULL DEFAULT 'TRY',
    periyot VARCHAR(20) NOT NULL,
    kdv_orani NUMERIC(5,2) NOT NULL DEFAULT 20,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP
);

CREATE TABLE IF NOT EXISTS abonelik.abonelik (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    abone_no VARCHAR(40) NOT NULL,
    cari_id BIGINT NOT NULL,
    plan_id BIGINT NOT NULL,
    baslangic_tarihi DATE NOT NULL,
    bitis_tarihi DATE,
    sonraki_fatura_tarihi DATE,
    durum VARCHAR(20) NOT NULL DEFAULT 'AKTIF',
    otomatik_yenile BOOLEAN NOT NULL DEFAULT TRUE,
    fiyat NUMERIC(19,2),
    periyot VARCHAR(20),
    kdv_orani NUMERIC(5,2),
    para_birimi VARCHAR(10),
    notlar VARCHAR(1000),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_abonelik_abone_no UNIQUE (sirket_id, abone_no)
);

CREATE TABLE IF NOT EXISTS abonelik.abonelik_fatura (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    abonelik_id BIGINT NOT NULL,
    fatura_id BIGINT,
    fatura_numarasi VARCHAR(50),
    donem_baslangic DATE,
    donem_bitis DATE,
    tutar NUMERIC(19,2),
    durum VARCHAR(20),
    hata_mesaji VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS abonelik.olay (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    abonelik_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    aciklama VARCHAR(500),
    kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pazarlama.sablon (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    tur VARCHAR(10) NOT NULL,
    konu VARCHAR(250),
    icerik TEXT,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pazarlama.segment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    aciklama VARCHAR(500),
    min_bakiye NUMERIC(19,2),
    max_bakiye NUMERIC(19,2),
    il VARCHAR(50),
    etiket VARCHAR(100),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pazarlama.iletisim_izni (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT NOT NULL,
    onay BOOLEAN NOT NULL DEFAULT FALSE,
    iys_onayi BOOLEAN NOT NULL DEFAULT FALSE,
    abonelikten_cikti BOOLEAN NOT NULL DEFAULT FALSE,
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_iletisim_izni UNIQUE (sirket_id, cari_id)
);

CREATE TABLE IF NOT EXISTS pazarlama.kampanya (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    tur VARCHAR(10) NOT NULL,
    sablon_id BIGINT,
    segment_id BIGINT,
    konu VARCHAR(250),
    icerik TEXT,
    planlanan_tarih TIMESTAMP,
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    toplam_alici INTEGER NOT NULL DEFAULT 0,
    gonderilen INTEGER NOT NULL DEFAULT 0,
    hata_sayisi INTEGER NOT NULL DEFAULT 0,
    hata_mesaji VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS pazarlama.kampanya_alici (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    kampanya_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT,
    ad VARCHAR(255),
    eposta VARCHAR(200),
    telefon VARCHAR(40),
    token VARCHAR(80) UNIQUE,
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    hata_mesaji VARCHAR(500),
    gonderim_tarihi TIMESTAMP,
    acilma_tarihi TIMESTAMP,
    tiklama_tarihi TIMESTAMP,
    abonelikten_cikti BOOLEAN NOT NULL DEFAULT FALSE,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pazarlama.otomasyon (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    ad VARCHAR(150) NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    tetikleyici VARCHAR(30) NOT NULL,
    kanal VARCHAR(10) NOT NULL,
    sablon_id BIGINT,
    gecikme_saat INTEGER NOT NULL DEFAULT 0,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pazarlama.otomasyon_calisma (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    akis_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    cari_id BIGINT,
    kayit_turu VARCHAR(20) NOT NULL,
    kayit_id BIGINT NOT NULL,
    durum VARCHAR(20) NOT NULL,
    hata_mesaji VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_otomasyon_calisma UNIQUE (akis_id, kayit_turu, kayit_id)
);

-- Faz 3: Belge Arisivi OCR / e-posta eki kaynagi (sistem.belge kolonlari entity DDL'inden gelir)
CREATE TABLE IF NOT EXISTS arsiv.belge_ocr (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    belge_id BIGINT NOT NULL,
    durum VARCHAR(10) NOT NULL DEFAULT 'OK',
    fatura_no VARCHAR(80),
    tarih DATE,
    cari_adi VARCHAR(255),
    genel_toplam NUMERIC(19,2),
    kalemler_json TEXT,
    ham_metin TEXT,
    hata_mesaji VARCHAR(500),
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    CONSTRAINT uq_arsiv_belge_ocr UNIQUE (belge_id)
);

CREATE TABLE IF NOT EXISTS imza.zarf (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sirket_id BIGINT NOT NULL,
    baslik VARCHAR(250) NOT NULL,
    aciklama VARCHAR(1000),
    belge_id BIGINT,
    kaynak_turu VARCHAR(30) NOT NULL DEFAULT 'ARSIV_BELGE',
    durum VARCHAR(20) NOT NULL DEFAULT 'TASLAK',
    son_tarih TIMESTAMP,
    olusturan_kullanici_id BIGINT,
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    guncelleme_tarihi TIMESTAMP,
    tamamlanma_tarihi TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS imza.katilimci (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    zarf_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    sira INTEGER NOT NULL DEFAULT 1,
    ad VARCHAR(200) NOT NULL,
    eposta VARCHAR(200) NOT NULL,
    telefon VARCHAR(40),
    rol VARCHAR(20) NOT NULL DEFAULT 'IMZACI',
    durum VARCHAR(20) NOT NULL DEFAULT 'BEKLIYOR',
    token VARCHAR(80) UNIQUE,
    token_gecerlilik TIMESTAMP,
    gonderim_tarihi TIMESTAMP,
    imza_zamani TIMESTAMP,
    imza_ip VARCHAR(64),
    imza_hash VARCHAR(64),
    imza_dosya VARCHAR(255),
    red_nedeni VARCHAR(500),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_imza_katilimci_zarf ON imza.katilimci (zarf_id, sira);
CREATE INDEX IF NOT EXISTS idx_imza_katilimci_token ON imza.katilimci (token);

CREATE TABLE IF NOT EXISTS imza.olay (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    zarf_id BIGINT NOT NULL,
    sirket_id BIGINT NOT NULL,
    tur VARCHAR(30) NOT NULL,
    aciklama VARCHAR(500),
    kullanici_id BIGINT,
    katilimci_id BIGINT,
    ip VARCHAR(64),
    olusturma_tarihi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_imza_olay_zarf ON imza.olay (zarf_id, olusturma_tarihi);
