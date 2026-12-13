package com.raspel.erp.repository;

import com.raspel.erp.entity.finans.CariHesap;
import com.raspel.erp.entity.envanter.Stok;
import com.raspel.erp.entity.ticaret.Fatura;
import com.raspel.erp.entity.ticaret.FaturaKalem;
import com.raspel.erp.entity.ticaret.Iade;
import com.raspel.erp.entity.ticaret.IadeKalem;
import com.raspel.erp.repository.envanter.StokRepository;
import com.raspel.erp.repository.finans.CariHesapRepository;
import com.raspel.erp.entity.finans.Hareket;
import com.raspel.erp.repository.ticaret.FaturaKalemRepository;
import com.raspel.erp.repository.ticaret.FaturaRepository;
import com.raspel.erp.repository.ticaret.IadeKalemRepository;
import com.raspel.erp.repository.ticaret.IadeRepository;
import com.raspel.erp.repository.ticaret.SiparisRepository;
import com.raspel.erp.repository.ik.MaasBordroRepository;
import com.raspel.erp.repository.sistem.AdresDefteriRepository;
import com.raspel.erp.repository.sistem.SifreKasaRepository;
import com.raspel.erp.repository.sistem.KitaplikRepository;
import com.raspel.erp.entity.sistem.AdresDefteri;
import com.raspel.erp.entity.sistem.SifreKasa;
import com.raspel.erp.entity.sistem.Kitaplik;
import com.raspel.erp.util.AramaTemizleyici;
import com.raspel.erp.repository.sistem.SirketRepository;
import com.raspel.erp.entity.sistem.Sirket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Gercek PostgreSQL uzerinde Flyway migration'lari ve tenant-scoped
 * repository sorgularinin dogrulugunu test eder.
 * Docker yoksa otomatik olarak atlanir (CI'da calisir).
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@ActiveProfiles("test")
class PostgresEntegrasyonTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("raspelerp")
            .withUsername("postgres")
            .withPassword("postgres");

    @DynamicPropertySource
    static void veritabaniAyarlari(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        // Gercek PostgreSQL uzerinde tablolari Flyway olusturur (H2 profili flyway'i kapatir)
        registry.add("spring.flyway.enabled", () -> "true");
        // H2 icin yazilmis schema.sql PostgreSQL'de calismaz; devre disi birakilir
        registry.add("spring.sql.init.mode", () -> "never");
        // V123 least-privilege rol olusturma migrasyonu placeholder'i (testte bos).
        registry.add("spring.flyway.placeholders.app-db-password", () -> "");
    }

    @Autowired
    private CariHesapRepository cariHesapRepository;
    @Autowired
    private com.raspel.erp.repository.finans.HareketRepository hareketRepository;
    @Autowired
    private com.raspel.erp.service.finans.HareketService hareketService;
    @Autowired
    private StokRepository stokRepository;
    @Autowired
    private com.raspel.erp.repository.envanter.StokSeriRepository stokSeriRepository;
    @Autowired
    private FaturaRepository faturaRepository;
    @Autowired
    private FaturaKalemRepository faturaKalemRepository;
    @Autowired
    private IadeRepository iadeRepository;
    @Autowired
    private IadeKalemRepository iadeKalemRepository;
    @Autowired
    private SirketRepository sirketRepository;
    @Autowired
    private AdresDefteriRepository adresDefteriRepository;
    @Autowired
    private SiparisRepository siparisRepository;
    @Autowired
    private MaasBordroRepository maasBordroRepository;
    @Autowired
    private SifreKasaRepository sifreKasaRepository;
    @Autowired
    private KitaplikRepository kitaplikRepository;
    @Autowired
    private JdbcTemplate jdbc;

    /** Tenant FK nedeniyle cari/stok kaydetmeden once sirket satiri gerekir. */
    private Long sirketOlustur(String ad) {
        String kod = "test-" + java.util.UUID.randomUUID().toString().substring(0, 8);
        return sirketRepository.save(Sirket.builder().ad(ad).kod(kod).aktif(true).build()).getId();
    }

    @Test
    void flywayMigrasyonlariBasarili() {
        assertTrue(postgres.isRunning());
    }

    /** V172: birleşik onay karar tablosu, indeksleri ve varsayılanları. */
    @Test
    void v172OnayKararTablosuVeIndeksleriOlusur() {
        Integer kolonSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.columns " +
                        "WHERE table_schema = 'sistem' AND table_name = 'onay_karar'",
                Integer.class);
        assertEquals(11, kolonSayisi);

        Integer indeksSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE schemaname = 'sistem' AND tablename = 'onay_karar' " +
                        "AND indexname IN ('idx_onay_karar_sirket_tarih', 'idx_onay_karar_tur_kaynak')",
                Integer.class);
        assertEquals(2, indeksSayisi);

        jdbc.update("DELETE FROM sistem.onay_karar WHERE sirket_id = 987654");
        jdbc.update("INSERT INTO sistem.onay_karar (sirket_id, tur, kaynak_id, karar, gerekce) " +
                        "VALUES (?, ?, ?, ?, ?)",
                987654L, "IZIN", 5L, "ONAY", "entegrasyon testi");
        Integer kayitSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM sistem.onay_karar WHERE sirket_id = 987654", Integer.class);
        assertEquals(1, kayitSayisi);

        // olusturma_tarihi varsayılanı (NOW()) uygulanmış olmalı.
        Integer tarihDolu = jdbc.queryForObject(
                "SELECT count(*) FROM sistem.onay_karar WHERE sirket_id = 987654 " +
                        "AND olusturma_tarihi IS NOT NULL", Integer.class);
        assertEquals(1, tarihDolu);
        jdbc.update("DELETE FROM sistem.onay_karar WHERE sirket_id = 987654");
    }

    @Test
    void v173KategoriRegistryTablosuVeIndeksleriOlusur() {
        // Kolonlar (id, sirket_id, kapsam, ad, ust_kategori_id, renk, ikon, sira,
        // aktif, aciklama, olusturma_tarihi, guncelleme_tarihi = 12)
        Integer kolonSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.columns " +
                        "WHERE table_schema = 'sistem' AND table_name = 'kategori'",
                Integer.class);
        assertEquals(12, kolonSayisi);

        // Fonksiyonel unique index + sıralama + self-FK indeksi
        Integer indeksSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE schemaname = 'sistem' AND tablename = 'kategori' " +
                        "AND indexname IN ('uk_kategori_sirket_kapsam_ad', " +
                        "'idx_kategori_sirket_kapsam_aktif_sira', 'idx_kategori_ust')",
                Integer.class);
        assertEquals(3, indeksSayisi);

        // Bağlantı kolonları ve indeksleri
        Integer kategoriIdKolonu = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.columns WHERE column_name = 'kategori_id' AND (" +
                        "(table_schema='stok' AND table_name='stok') OR " +
                        "(table_schema='finans' AND table_name='masraf') OR " +
                        "(table_schema='finans' AND table_name='butce') OR " +
                        "(table_schema='ticaret' AND table_name='iskonto_kurali') OR " +
                        "(table_schema='muhasebe' AND table_name='kasa_hareket'))",
                Integer.class);
        assertEquals(5, kategoriIdKolonu);

        Integer kategoriIdIndeksi = jdbc.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE indexname IN ('idx_stok_kategori_id', " +
                        "'idx_masraf_kategori_id', 'idx_butce_kategori_id', 'idx_iskonto_kurali_kategori_id')",
                Integer.class);
        assertEquals(4, kategoriIdIndeksi);

        // Eski tablo düşürülmüş olmalı (id'ler yeni tabloya taşındı).
        String eskiTablo = jdbc.queryForObject(
                "SELECT COALESCE(to_regclass('sistem.gelir_gider_kategori')::text, 'YOK')", String.class);
        assertEquals("YOK", eskiTablo);
    }

    @Test
    void v173KapsamEslemesiVeAdNormalizasyonu() {
        Long sirket = sirketOlustur("Kategori Registry Firma");

        jdbc.update("INSERT INTO sistem.kategori (sirket_id, kapsam, ad) VALUES (?, 'MASRAF', ?)",
                sirket, "KIRA GIDERI");
        jdbc.update("INSERT INTO sistem.kategori (sirket_id, kapsam, ad) VALUES (?, 'KASA_GELIR', ?)",
                sirket, "Satış");

        // Aynı sirket + kapsam + lower(ad) tekrarında unique index devreye girer.
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO sistem.kategori (sirket_id, kapsam, ad) VALUES (?, 'MASRAF', ?)",
                        sirket, "kira gideri"));

        // Farklı kapsamda aynı ad serbesttir.
        jdbc.update("INSERT INTO sistem.kategori (sirket_id, kapsam, ad) VALUES (?, 'BUTCE', ?)",
                sirket, "KIRA GIDERI");

        Integer masraf = jdbc.queryForObject(
                "SELECT count(*) FROM sistem.kategori WHERE sirket_id = ? AND kapsam = 'MASRAF'",
                Integer.class, sirket);
        assertEquals(1, masraf);

        // Geçersiz kapsam reddedilir (CHECK kısıtı).
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO sistem.kategori (sirket_id, kapsam, ad) VALUES (?, 'YOK', 'X')", sirket));

        // Self-FK: üst kategori bağlanabilir, 2 seviye servis guard'ı ile korunur.
        Long ustId = jdbc.queryForObject(
                "SELECT id FROM sistem.kategori WHERE sirket_id = ? AND kapsam = 'MASRAF'",
                Long.class, sirket);
        jdbc.update("INSERT INTO sistem.kategori (sirket_id, kapsam, ad, ust_kategori_id) " +
                "VALUES (?, 'MASRAF', 'KIRA ALT', ?)", sirket, ustId);
        Integer alt = jdbc.queryForObject(
                "SELECT count(*) FROM sistem.kategori WHERE ust_kategori_id = ?", Integer.class, ustId);
        assertEquals(1, alt);

        jdbc.update("DELETE FROM sistem.kategori WHERE sirket_id = ?", sirket);
    }

    @Test
    void v173SequenceBackfillSonrasiHizalanir() {
        Long sirket = sirketOlustur("Kategori Sequence Firma");
        // Backfill'den sonra sequence max(id)'den devam etmeli (id çakışması olmamalı).
        Long mevcutMax = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM sistem.kategori", Long.class);
        Long yeniId = jdbc.queryForObject(
                "INSERT INTO sistem.kategori (sirket_id, kapsam, ad) " +
                        "VALUES (?, 'STOK', 'SEQUENCE TESTI') RETURNING id", Long.class, sirket);
        assertTrue(yeniId > mevcutMax, "Yeni id mevcut max'tan büyük olmalı: " + yeniId + " > " + mevcutMax);
        jdbc.update("DELETE FROM sistem.kategori WHERE id = ?", yeniId);
    }

    @Test
    void v174DashboardTercihTablosuVeIndeksleriOlusur() {
        // Kolonlar: id, kullanici_id, sirket_id, duzen, guncelleme_tarihi = 5
        Integer kolonSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.columns " +
                        "WHERE table_schema = 'sistem' AND table_name = 'dashboard_tercih'",
                Integer.class);
        assertEquals(5, kolonSayisi);

        // Unique (kullanici_id) + sirket indeksi
        Integer indeksSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE schemaname = 'sistem' AND tablename = 'dashboard_tercih' " +
                        "AND indexname IN ('uk_dashboard_tercih_kullanici', 'idx_dashboard_tercih_sirket')",
                Integer.class);
        assertEquals(2, indeksSayisi);

        jdbc.update("DELETE FROM sistem.dashboard_tercih WHERE kullanici_id = 987654");
        jdbc.update("INSERT INTO sistem.dashboard_tercih (kullanici_id, sirket_id, duzen) VALUES (?, ?, ?)",
                987654L, 987654L, "{\"versiyon\":1,\"sira\":[]}");
        Integer kayitSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM sistem.dashboard_tercih WHERE kullanici_id = 987654", Integer.class);
        assertEquals(1, kayitSayisi);

        // guncelleme_tarihi varsayılanı (NOW()) uygulanmış olmalı.
        Integer tarihDolu = jdbc.queryForObject(
                "SELECT count(*) FROM sistem.dashboard_tercih WHERE kullanici_id = 987654 " +
                        "AND guncelleme_tarihi IS NOT NULL", Integer.class);
        assertEquals(1, tarihDolu);

        // kullanici_id UNIQUE: aynı kullanıcı için ikinci satır reddedilir.
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                jdbc.update("INSERT INTO sistem.dashboard_tercih (kullanici_id, sirket_id, duzen) VALUES (?, ?, ?)",
                        987654L, 987655L, "{}"));

        jdbc.update("DELETE FROM sistem.dashboard_tercih WHERE kullanici_id = 987654");
    }

    @Test
    void veriButunluguFkVeNotNullKisitlariVar() {        Integer fkSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM pg_constraint WHERE contype = 'f' AND conname IN (" +
                        "'fk_fatura_cari','fk_fatura_sirket','fk_banka_hareketi_kaynak_fatura'," +
                        "'fk_kasa_hareket_fatura','fk_taksit_fatura','fk_siparis_cari','fk_irsaliye_cari'," +
                        "'fk_cari_hesap_sirket')", Integer.class);
        assertEquals(8, fkSayisi);

        Integer notNullSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.columns WHERE is_nullable = 'NO' AND (" +
                        "(table_schema='fatura' AND table_name='fatura' AND column_name='sirket_id') OR " +
                        "(table_schema='stok' AND table_name='stok' AND column_name='sirket_id') OR " +
                        "(table_schema='cari' AND table_name='cari_hesap' AND column_name='sirket_id'))",
                Integer.class);
        assertEquals(3, notNullSayisi);

        // V119 sonrasi dogrulanmamis (NOT VALID) FK kalmamali.
        Integer notValidSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM pg_constraint WHERE contype = 'f' AND NOT convalidated", Integer.class);
        assertEquals(0, notValidSayisi);

        // V120 + V121: iyimser kilitleme version kolonlari (20 tablo).
        Integer versionSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.columns WHERE column_name = 'version' AND (" +
                        "(table_schema='muhasebe' AND table_name='kasa_hareket') OR " +
                        "(table_schema='finans' AND table_name='banka_hareketi') OR " +
                        "(table_schema='cari' AND table_name='hareket') OR " +
                        "(table_schema='ticaret' AND table_name='iade') OR " +
                        "(table_schema='siparis' AND table_name='siparis') OR " +
                        "(table_schema='muhasebe' AND table_name='irsaliye') OR " +
                        "(table_schema='finans' AND table_name='taksit') OR " +
                        "(table_schema='stok' AND table_name='stok_hareket') OR " +
                        "(table_schema='fatura' AND table_name='fatura_kalem') OR " +
                        "(table_schema='ticaret' AND table_name='iade_kalem') OR " +
                        "(table_schema='siparis' AND table_name='siparis_kalem') OR " +
                        "(table_schema='muhasebe' AND table_name='irsaliye_kalem') OR " +
                        "(table_schema='envanter' AND table_name='stok_seri') OR " +
                        "(table_schema='envanter' AND table_name='stok_sayim') OR " +
                        "(table_schema='maliyet' AND table_name='stok_maliyet_hareket') OR " +
                        "(table_schema='stok' AND table_name='stok_fiyat') OR " +
                        "(table_schema='cari' AND table_name='cari_fiyat') OR " +
                        "(table_schema='muhasebe' AND table_name='cek_senet') OR " +
                        "(table_schema='finans' AND table_name='masraf') OR " +
                        "(table_schema='finans' AND table_name='butce'))", Integer.class);
        assertEquals(20, versionSayisi);

        // V122: sirket_id tasiyan tablolarin tamaminda tenant FK olmali.
        Integer tenantFkSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM pg_constraint WHERE contype = 'f' AND conname LIKE 'fk_%_sirket'",
                Integer.class);
        assertTrue(tenantFkSayisi >= 60, "tenant FK sayisi beklenenden az: " + tenantFkSayisi);

        // V124: satinalma tablolarinda sirket_id NOT NULL.
        Integer satinalmaNotNull = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.columns WHERE is_nullable='NO' AND (" +
                        "(table_schema='satinalma' AND table_name='satinalma_talep' AND column_name='sirket_id') OR " +
                        "(table_schema='satinalma' AND table_name='satinalma_siparis' AND column_name='sirket_id'))",
                Integer.class);
        assertEquals(2, satinalmaNotNull);
    }

    @Test
    void faturaAra_nullTarihParametreleriyleCalisir() {
        Long sirket = sirketOlustur("Ara Firma");
        CariHesap cari = cariHesapRepository.save(ornekCari(sirket, "Ara Cari"));
        faturaRepository.save(Fatura.builder()
                .faturaNumarasi("ARA-1").tarih(LocalDate.of(2026, 2, 1))
                .tur(Fatura.FaturaTur.SATIS).durum(Fatura.FaturaDurum.KESILDI)
                .cariHesap(cari)
                .araToplam(BigDecimal.valueOf(100)).kdv(BigDecimal.valueOf(20))
                .genelToplam(BigDecimal.valueOf(100)).kalanTutar(BigDecimal.valueOf(100))
                .sirketId(sirket).build());

        // Regresyon: null bas/bit parametreleri Postgres'te 42P18
        // ("could not determine data type of parameter") veriyordu.
        var sayfa = faturaRepository.ara(sirket, null, null, null,
                Fatura.FaturaTur.SATIS, null, null, null, null,
                LocalDate.of(2026, 6, 1), org.springframework.data.domain.PageRequest.of(0, 10));
        assertEquals(1, sayfa.getTotalElements());

        var sayfaFiltreli = faturaRepository.ara(sirket, null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI, null, Boolean.FALSE, null,
                LocalDate.of(2026, 6, 1), org.springframework.data.domain.PageRequest.of(0, 10));
        assertEquals(1, sayfaFiltreli.getTotalElements());
    }

    @Test
    void kokpitFaturaDurumDagilimiKesilmisFaturalariGruplar() {
        Long sirket = sirketOlustur("Kokpit Firma");
        CariHesap cari = cariHesapRepository.save(ornekCari(sirket, "Kokpit Cari"));
        faturaRepository.save(Fatura.builder()
                .faturaNumarasi("KOK-1").tarih(LocalDate.of(2026, 3, 1))
                .tur(Fatura.FaturaTur.SATIS).durum(Fatura.FaturaDurum.KESILDI)
                .cariHesap(cari)
                .araToplam(BigDecimal.valueOf(100)).kdv(BigDecimal.valueOf(20))
                .genelToplam(BigDecimal.valueOf(100))
                .odenenTutar(BigDecimal.valueOf(60)).kalanTutar(BigDecimal.valueOf(40))
                .odemeDurumu("KISMI").sirketId(sirket).build());
        faturaRepository.save(Fatura.builder()
                .faturaNumarasi("KOK-2").tarih(LocalDate.of(2026, 3, 2))
                .tur(Fatura.FaturaTur.SATIS).durum(Fatura.FaturaDurum.TASLAK)
                .cariHesap(cari)
                .araToplam(BigDecimal.valueOf(50)).kdv(BigDecimal.valueOf(10))
                .genelToplam(BigDecimal.valueOf(50)).kalanTutar(BigDecimal.valueOf(50))
                .sirketId(sirket).build());
        faturaRepository.save(Fatura.builder()
                .faturaNumarasi("KOK-3").tarih(LocalDate.of(2026, 3, 3))
                .tur(Fatura.FaturaTur.ALIS).durum(Fatura.FaturaDurum.KESILDI)
                .cariHesap(cari)
                .araToplam(BigDecimal.valueOf(999)).kdv(BigDecimal.ZERO)
                .genelToplam(BigDecimal.valueOf(999)).kalanTutar(BigDecimal.valueOf(999))
                .sirketId(sirket).build());

        var satirlar = faturaRepository.kokpitFaturaDurumDagilimi(sirket);

        assertEquals(2, satirlar.size(), "yalnızca satış faturaları gruplanmalı");
        var kesildi = satirlar.stream()
                .filter(s -> "KESILDI".equals(String.valueOf(s.get("durum"))))
                .findFirst().orElseThrow();
        assertEquals(1L, ((Number) kesildi.get("adet")).longValue());
        assertEquals(0, new BigDecimal(String.valueOf(kesildi.get("tutar")))
                .compareTo(BigDecimal.valueOf(100)));
        assertEquals(0, faturaRepository.toplamKalanKesilmisSatis(sirket)
                .compareTo(BigDecimal.valueOf(40)));
        assertEquals(0, faturaRepository.toplamOdenenKesilmisSatis(sirket)
                .compareTo(BigDecimal.valueOf(60)));
        assertEquals(0, faturaRepository.toplamTahsilEdilenKesilmisSatis(sirket)
                .compareTo(BigDecimal.ZERO));
        assertEquals(0, faturaRepository.countOdenenKesilmisSatis(sirket));
    }

    @Test
    void cariHesap_tenantFiltreliSorguCalisir() {
        Long firmaAId = sirketOlustur("Firma A");
        Long firmaBId = sirketOlustur("Firma B");
        cariHesapRepository.save(ornekCari(firmaAId, "Firma A Cari"));
        cariHesapRepository.save(ornekCari(firmaBId, "Firma B Cari"));

        var firmaA = cariHesapRepository.findBySirketId(firmaAId, org.springframework.data.domain.Pageable.unpaged());
        assertEquals(1, firmaA.getContent().size());
        assertEquals("Firma A Cari", firmaA.getContent().get(0).getAd());
    }

    @Test
    void cariHesap_aynıTenantlarKarismaz() {
        Long tenant10 = sirketOlustur("Tenant 10");
        Long tenant20 = sirketOlustur("Tenant 20");
        cariHesapRepository.save(ornekCari(tenant10, "Tenant 10 Cari"));
        cariHesapRepository.save(ornekCari(tenant20, "Tenant 20 Cari"));

        var firma10 = cariHesapRepository.findBySirketId(tenant10, org.springframework.data.domain.Pageable.unpaged());
        assertEquals(1, firma10.getContent().size());
        assertEquals("Tenant 10 Cari", firma10.getContent().get(0).getAd());
    }

    /**
     * V190 DEĞİŞMEZ: {@code cari.bakiye == SUM(hareket etkisi)}.
     *
     * <p>Fatura peşin tahsilatı gibi defter satırları kaynak bağıyla
     * ({@code kaynak_tip}/{@code kaynak_id}) yazılır; belge iptalinde satırlar
     * soft-iptal edilir, defter toplamı sıfırlanır ve kayıt denetim izinde kalır.
     * Yeni kolon/indeks varlığı da doğrulanır.
     */
    @Test
    void v190HareketKaynakBagiVeDefterMutabakati() {
        Integer kolonSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.columns WHERE table_schema = 'cari' " +
                        "AND table_name = 'hareket' AND column_name IN ('kaynak_tip', 'kaynak_id')",
                Integer.class);
        assertEquals(2, kolonSayisi);

        Integer indeksSayisi = jdbc.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE schemaname = 'cari' AND tablename = 'hareket' " +
                        "AND indexname = 'idx_hareket_kaynak'", Integer.class);
        assertEquals(1, indeksSayisi);

        Long sirket = sirketOlustur("Defter Mutabakat Firma");
        CariHesap cari = cariHesapRepository.save(ornekCari(sirket, "Defter Cari"));
        Long kaynakId = 900_000L + cari.getId();

        hareketRepository.save(Hareket.builder()
                .cariHesap(cari).tur(Hareket.HareketTuru.BORC)
                .tutar(new BigDecimal("1000")).hareketTarihi(LocalDate.of(2026, 3, 1))
                .aciklama("Satış faturası").kaynakTip(Hareket.KAYNAK_FATURA).kaynakId(kaynakId)
                .sirketId(sirket).build());
        hareketRepository.save(Hareket.builder()
                .cariHesap(cari).tur(Hareket.HareketTuru.TAHSILAT)
                .tutar(new BigDecimal("400")).hareketTarihi(LocalDate.of(2026, 3, 1))
                .aciklama("Peşin tahsilat").kaynakTip(Hareket.KAYNAK_FATURA).kaynakId(kaynakId)
                .sirketId(sirket).build());

        assertEquals(2, hareketRepository.findByKaynakTipAndKaynakId(Hareket.KAYNAK_FATURA, kaynakId).size());
        assertTrue(hareketRepository.existsByKaynakTipAndKaynakIdAndTur(
                Hareket.KAYNAK_FATURA, kaynakId, Hareket.HareketTuru.BORC));

        // Bakiyeye defterin işaretli toplamı yazılır: 400 (alacak) - 1000 (borç) = -600
        jdbc.update("UPDATE cari.cari_hesap SET bakiye = ? WHERE id = ?", new BigDecimal("-600"), cari.getId());
        BigDecimal bakiye = cariHesapRepository.findById(cari.getId()).orElseThrow().getBakiye();
        assertEquals(0, bakiye.compareTo(new BigDecimal("-600")));
        assertEquals(0, defterToplami(cari.getId()).compareTo(bakiye),
                "cari.bakiye == SUM(hareket etkisi) korunmalı");
        // Dönem başı bakiyesi de defter öncesi hareketlerden okunur.
        assertEquals(0, hareketRepository.sumTutarByCariHesapIdAndTurInAndHareketTarihiBefore(
                        cari.getId(), Hareket.BAKIYE_AZALTAN, LocalDate.of(2026, 4, 1))
                .compareTo(new BigDecimal("1000")));

        // Belge iptali: satırlar soft-iptal, defter sıfırlanır.
        BigDecimal etki = hareketService.kaynakHareketleriniIptalEt(Hareket.KAYNAK_FATURA, kaynakId);
        assertEquals(0, etki.compareTo(new BigDecimal("-600")));
        assertFalse(hareketRepository.existsByKaynakTipAndKaynakIdAndTur(
                Hareket.KAYNAK_FATURA, kaynakId, Hareket.HareketTuru.BORC));
        assertEquals(0, defterToplami(cari.getId()).compareTo(BigDecimal.ZERO));

        // Soft-iptal: iki satır denetim izi için iptal=true olarak saklanır.
        Integer iptalSatiri = jdbc.queryForObject(
                "SELECT count(*) FROM cari.hareket WHERE kaynak_tip = 'FATURA' AND kaynak_id = ? AND iptal = true",
                Integer.class, kaynakId);
        assertEquals(2, iptalSatiri);
    }

    /** Cari defterinin işaretli toplamı (bu testte tenant filtresi devre dışı). */
    private BigDecimal defterToplami(Long cariId) {
        BigDecimal artiran = hareketRepository.sumTutarByCariHesapIdAndTurIn(cariId, Hareket.BAKIYE_ARTIRAN);
        BigDecimal azaltan = hareketRepository.sumTutarByCariHesapIdAndTurIn(cariId, Hareket.BAKIYE_AZALTAN);
        return (artiran != null ? artiran : BigDecimal.ZERO)
                .subtract(azaltan != null ? azaltan : BigDecimal.ZERO);
    }

    private CariHesap ornekCari(Long sirketId, String ad) {
        // uk_cari_vergi_no_sirket benzersiz kisiti: ayni sirkette ayni vergi no olamaz.
        // sirket + ad kombinasyonundan deterministik ve benzersiz bir vergi no uret.
        String vergiNo = String.format("%010d", Math.abs((sirketId * 31L + ad.hashCode()) % 10_000_000_000L));
        return CariHesap.builder()
                .ad(ad)
                .vergiNumarasi(vergiNo)
                .bakiye(BigDecimal.ZERO)
                .sirketId(sirketId)
                .olusturmaTarihi(LocalDateTime.now())
                .guncellemeTarihi(LocalDateTime.now())
                .build();
    }

    // ---------- Ürün analizi repository sorguları (V82 index'leri ile) ----------

    @Test
    void stokAnalizSorgulariCalisir() {
        Long sirket = sirketOlustur("Analiz Firma");
        CariHesap tedarikci = cariHesapRepository.save(ornekCari(sirket, "Tedarikçi Test"));
        CariHesap musteri = cariHesapRepository.save(ornekCari(sirket, "Müşteri Test"));
        Stok stok = stokRepository.save(Stok.builder()
                .stokKodu("ANZ-777").ad("Analiz Ürünü").birim("ADET")
                .fiyat(BigDecimal.valueOf(100)).miktar(BigDecimal.valueOf(50))
                .sirketId(sirket).build());

        Fatura alis = Fatura.builder()
                .faturaNumarasi("ANZ-A-777").tarih(LocalDate.of(2026, 1, 10))
                .tur(Fatura.FaturaTur.ALIS).durum(Fatura.FaturaDurum.KESILDI)
                .cariHesap(tedarikci)
                .araToplam(BigDecimal.valueOf(1000)).kdv(BigDecimal.valueOf(200))
                .genelToplam(BigDecimal.valueOf(1200)).sirketId(sirket).build();
        alis.getKalemler().add(FaturaKalem.builder().fatura(alis)
                .aciklama("Alış kalemi").adet(java.math.BigDecimal.valueOf(10))
                .birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).iskontoOrani(BigDecimal.TEN)
                .tutar(BigDecimal.valueOf(990)).stokId(stok.getId())
                .build());
        faturaRepository.save(alis);

        Fatura satis = Fatura.builder()
                .faturaNumarasi("ANZ-S-777").tarih(LocalDate.of(2026, 3, 5))
                .tur(Fatura.FaturaTur.SATIS).durum(Fatura.FaturaDurum.KESILDI)
                .cariHesap(musteri)
                .araToplam(BigDecimal.valueOf(1500)).kdv(BigDecimal.valueOf(300))
                .genelToplam(BigDecimal.valueOf(1800)).sirketId(sirket).build();
        satis.getKalemler().add(FaturaKalem.builder().fatura(satis)
                .aciklama("Satış kalemi").adet(java.math.BigDecimal.valueOf(5))
                .birimFiyat(BigDecimal.valueOf(300))
                .kdvOrani(BigDecimal.valueOf(20)).iskontoOrani(BigDecimal.ZERO)
                .tutar(BigDecimal.valueOf(1800)).stokId(stok.getId())
                .build());
        faturaRepository.save(satis);

        Iade iade = iadeRepository.save(Iade.builder()
                .faturaId(alis.getId()).tur("ALIS").tarih(LocalDate.of(2026, 1, 25))
                .tutar(BigDecimal.valueOf(240)).durum("TAMAMLANDI").sirketId(sirket).build());
        iadeKalemRepository.save(IadeKalem.builder()
                .iadeId(iade.getId()).stokId(stok.getId())
                .miktar(new BigDecimal("2")).birimFiyat(BigDecimal.valueOf(100))
                .kdvOrani(BigDecimal.valueOf(20)).tutar(BigDecimal.valueOf(240)).build());

        var alislar = faturaKalemRepository.analizSatirlari(
                stok.getId(), sirket, Fatura.FaturaTur.ALIS, Fatura.FaturaDurum.KESILDI,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        assertEquals(1, alislar.size());
        assertEquals(Integer.valueOf(10), alislar.get(0).getAdet());
        assertEquals("Tedarikçi Test", alislar.get(0).getCariHesapAd());
        assertEquals("ANZ-A-777", alislar.get(0).getFaturaNumarasi());

        var satislar = faturaKalemRepository.analizSatirlari(
                stok.getId(), sirket, Fatura.FaturaTur.SATIS, Fatura.FaturaDurum.KESILDI,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        assertEquals(1, satislar.size());
        assertEquals("Müşteri Test", satislar.get(0).getCariHesapAd());

        var iadeler = iadeKalemRepository.analizSatirlari(
                stok.getId(), sirket, "ALIS", "TAMAMLANDI",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        assertEquals(1, iadeler.size());
        assertEquals(0, new BigDecimal("2").compareTo(iadeler.get(0).getMiktar()));
        // İade'nin cari bilgisi bağlantılı fatura üzerinden gelir (LEFT JOIN)
        assertEquals("Tedarikçi Test", iadeler.get(0).getCariHesapAd());
    }

    // ------------------------------------------------------------------
    // LIKE arama regresyonu (Postgres'e OZGU)
    //
    // DENETIM BULGUSU: `(:q IS NULL OR LOWER(col) LIKE LOWER(CONCAT('%', :q, '%')))`
    // kalibi PostgreSQL'de "function lower(bytea) does not exist" (SQLState 42883)
    // veriyordu; parametrenin tipi cozulemeyip bytea'ya dusuyordu ve bu q NULL
    // olsa bile olusuyordu. H2 bu kalibi tolere ettigi icin tum H2 testleri yesil
    // kaliyordu. Duzeltme: `LOWER(col) LIKE :desen ESCAPE '\\'` + deseni
    // `AramaTemizleyici.like(q)` ile uretmek.
    //
    // Bu testler GERCEK PostgreSQL uzerinde calisir; hata satir sayisindan
    // bagimsiz (prepare asamasinda) olustugu icin veri eklemeye gerek yoktur.
    // ------------------------------------------------------------------

    @Test
    void adresDefteri_filtreli_nullVeDoluAramaCalisir() {
        Long sirket = sirketOlustur("Adres Arama Firma");
        adresDefteriRepository.save(AdresDefteri.builder()
                .sirketId(sirket).ad("Ali Veli Elektrik").build());

        // null arama da (bytea hatasini tetikleyen yol) calismali
        var bos = adresDefteriRepository.filtreli(sirket, null, null, null,
                org.springframework.data.domain.PageRequest.of(0, 10));
        assertEquals(1, bos.getTotalElements());

        var dolu = adresDefteriRepository.filtreli(sirket, AramaTemizleyici.like("ali"), null, null,
                org.springframework.data.domain.PageRequest.of(0, 10));
        assertEquals(1, dolu.getTotalElements());
    }

    @Test
    void siparis_filtreliGetir_nullVeDoluAramaCalisir() {
        Long sirket = sirketOlustur("Siparis Arama Firma");
        // Veri eklemeye gerek yok; hata prepare asamasinda olusur.
        assertDoesNotThrow(() -> siparisRepository.filtreliGetir(sirket, null, null, null, false, false,
                java.time.LocalDate.now(), org.springframework.data.domain.PageRequest.of(0, 10)));
        assertDoesNotThrow(() -> siparisRepository.filtreliGetir(sirket, AramaTemizleyici.like("abc"), null, null, false, false,
                java.time.LocalDate.now(), org.springframework.data.domain.PageRequest.of(0, 10)));
    }

    @Test
    void maasBordro_filtreliVeOzet_nullVeDoluAramaCalisir() {
        Long sirket = sirketOlustur("Bordro Arama Firma");
        assertDoesNotThrow(() -> maasBordroRepository.filtreliGetir(sirket, null, null, null, null, null,
                org.springframework.data.domain.PageRequest.of(0, 10)));
        assertDoesNotThrow(() -> maasBordroRepository.filtreliGetir(sirket, null, null, null, null,
                AramaTemizleyici.like("ayse"), org.springframework.data.domain.PageRequest.of(0, 10)));
        assertDoesNotThrow(() -> maasBordroRepository.ozet(sirket, null, null, null, null, null));
        assertDoesNotThrow(() -> maasBordroRepository.ozet(sirket, null, null, null, null,
                AramaTemizleyici.like("ayse")));
    }

    @Test
    void sifreKasa_filtreli_nullVeDoluAramaCalisir() {
        Long sirket = sirketOlustur("Kasa Arama Firma");
        sifreKasaRepository.save(SifreKasa.builder()
                .sirketId(sirket).kapsam("GLOBAL").sifreGorunurlugu("SAHIS")
                .baslik("Netsis Muhasebe").sifreCipher("x").aktif(true).build());

        // Kasanin Sirket sekmesi bu sorguyu her zaman calistirir; eskiden 500 idi.
        var bos = sifreKasaRepository.filtreli(sirket, "GLOBAL", true, null, null);
        assertEquals(1, bos.size());

        var dolu = sifreKasaRepository.filtreli(sirket, "GLOBAL", true, null, AramaTemizleyici.like("net"));
        assertEquals(1, dolu.size());

        var eslesmeyen = sifreKasaRepository.filtreli(sirket, "GLOBAL", true, null, AramaTemizleyici.like("zzz"));
        assertEquals(0, eslesmeyen.size());
    }

    @Test
    void kitaplik_gorunurlukVeAramaCalisir() {
        Long sirket = sirketOlustur("Kitaplik Firma");
        // KISISEL (sahip=10), GLOBAL+TUMU, GLOBAL+SAHIS
        kitaplikRepository.save(Kitaplik.builder().sirketId(sirket).kullaniciId(10L)
                .tur("YER_IMI").kapsam("KISISEL").gorunurluk("SAHIS")
                .baslik("Netsis Panel").url("https://netsis.local").aktif(true).build());
        kitaplikRepository.save(Kitaplik.builder().sirketId(sirket).kullaniciId(null)
                .tur("SNIPPET").kapsam("GLOBAL").gorunurluk("TUMU")
                .baslik("Ortak Snippet").icerik("echo merhaba").aktif(true).build());
        kitaplikRepository.save(Kitaplik.builder().sirketId(sirket).kullaniciId(null)
                .tur("SNIPPET").kapsam("GLOBAL").gorunurluk("SAHIS")
                .baslik("Yonetici Notu").icerik("gizli").aktif(true).build());

        // Normal kullanici: kendi KISISEL + GLOBAL+TUMU = 2 (GLOBAL+SAHIS gorunmez)
        var kullanici = kitaplikRepository.gorunurKayitlar(sirket, 10L, false, null, true, null, null);
        assertEquals(2, kullanici.size());
        assertTrue(kullanici.stream().noneMatch(k -> "Yonetici Notu".equals(k.getBaslik())),
                "GLOBAL+SAHIS normal kullaniciya gorunmemeli");

        // ADMIN: GLOBAL+TUMU + GLOBAL+SAHIS = 2 (baskasinin KISISEL kaydini GORMEZ)
        var admin = kitaplikRepository.gorunurKayitlar(sirket, 99L, true, null, true, null, null);
        assertEquals(2, admin.size());
        assertTrue(admin.stream().anyMatch(k -> "Yonetici Notu".equals(k.getBaslik())),
                "ADMIN GLOBAL+SAHIS gormeli");
        assertTrue(admin.stream().noneMatch(k -> "Netsis Panel".equals(k.getBaslik())),
                "ADMIN baskasinin kisisel kaydini gormemeli");

        // Arama (LIKE deseni) Postgres'te calisir
        var arama = kitaplikRepository.gorunurKayitlar(sirket, 10L, false, null, true, null,
                AramaTemizleyici.like("ortak"));
        assertEquals(1, arama.size());
        assertEquals("Ortak Snippet", arama.get(0).getBaslik());

        // Tur filtresi: user10 icin SNIPPET -> GLOBAL+TUMU snippet = 1
        var snippetler = kitaplikRepository.gorunurKayitlar(sirket, 10L, false, "SNIPPET", true, null, null);
        assertEquals(1, snippetler.size());
    }

    @Test
    void aiCiroSorgusu_nullTarihlerleCalisir() {
        // Postgres'te null tarih parametreleri (? IS NULL OR ...) 42P18 verebiliyordu;
        // COALESCE deseni ile parametre tipi cozulur. Regresyon testi.
        var sonuc = faturaRepository.cariBazindaCiroTop(999L, null, null,
                org.springframework.data.domain.Pageable.ofSize(5));
        assertNotNull(sonuc);
        assertTrue(sonuc.isEmpty());
    }

    @Test
    void seriFiltresi_nullTarihlerleCalisir() {
        // SKT aralığı verilmediğinde (? IS NULL) deseni 42P18 verebiliyordu;
        // COALESCE deseni ile tip çözülür.
        var sayfa = stokSeriRepository.filtreliGetir(999L, null, null, null, null, null,
                org.springframework.data.domain.Pageable.ofSize(5));
        assertNotNull(sayfa);
        assertEquals(0, sayfa.getTotalElements());
    }
}
