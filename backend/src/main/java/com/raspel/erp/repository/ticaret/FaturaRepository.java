package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.Fatura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.raspel.erp.entity.finans.CariHesap;

@Repository
public interface FaturaRepository extends JpaRepository<Fatura, Long> {

    /** Cari bazli finans zekasi (tahsilat skoru / performans) listesi. */
    Page<Fatura> findBySirketIdAndCariHesapIdOrderByTarihDesc(Long sirketId, Long cariHesapId, Pageable pageable);

    /**
     * Kilitli fatura okuması.
     *
     * <p>REDTEAM (yarış koşulu): Ödeme uygulaması ({@code HareketService
     * .faturaOdemeUygula}) kilitsiz {@code findById} ile okuyordu. İki paralel
     * tahsilat isteğinde ikisi de aynı {@code odenenTutar} değerini görüp
     * kendi toplamını yazıyor; sonuç "ödenen = 1000" (fatura 600 TL) gibi
     * fazla ödeme kaydı oluşuyor ve {@code kalanTutar} sessizce 0'a
     * kırpılıyordu.
     *
     * <p>{@code PESSIMISTIC_WRITE} ile aynı faturaya eşzamanlı ödeme
     * serileştirilir: ikinci istek birincinin commit'ini bekler, güncel
     * {@code odenenTutar} üzerinden hesaplar.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Fatura f WHERE f.id = :id")
    java.util.Optional<Fatura> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Fatura> findBySirketIdOrderByTarihDesc(Long sirketId, Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Fatura> findBySirketId(Long sirketId, Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Fatura> findBySirketIdAndSubeId(Long sirketId, Long subeId, Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    @Query("SELECT f FROM Fatura f LEFT JOIN f.cariHesap c WHERE f.sirketId = :sirketId " +
            "AND (:q IS NULL OR lower(f.faturaNumarasi) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.ad) LIKE :q ESCAPE '\\') " +
            // Tarih filtresi COALESCE ile: null parametrelerde Postgres'in parametre tipini
            // cozememesi (42P18) hatasini onler.
            "AND f.tarih >= COALESCE(:bas, f.tarih) AND f.tarih <= COALESCE(:bit, f.tarih) " +
            "AND (:tur IS NULL OR f.tur = :tur) " +
            "AND (:durum IS NULL OR f.durum = :durum) " +
            "AND (:odemeDurumu IS NULL OR f.odemeDurumu = :odemeDurumu) " +
            "AND (:vadesiGecen IS NULL OR :vadesiGecen = false OR (f.kalanTutar > 0 AND f.vadeTarihi < :bugun)) " +
            "AND (:teslimatVar IS NULL OR (:teslimatVar = true AND EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id)) " +
            "     OR (:teslimatVar = false AND NOT EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id)))")
    Page<Fatura> ara(@Param("sirketId") Long sirketId, @Param("q") String q,
                     @Param("bas") java.time.LocalDate bas, @Param("bit") java.time.LocalDate bit,
                     @Param("tur") Fatura.FaturaTur tur, @Param("durum") Fatura.FaturaDurum durum,
                     @Param("odemeDurumu") String odemeDurumu,
                     @Param("vadesiGecen") Boolean vadesiGecen,
                     @Param("teslimatVar") Boolean teslimatVar,
                     @Param("bugun") java.time.LocalDate bugun,
                     Pageable pageable);

    /** Sube kapsamli fatura arama: ayni filtreler + (:subeId IS NULL veya f.subeId esit). */
    @EntityGraph(attributePaths = {"cariHesap"})
    @Query("SELECT f FROM Fatura f LEFT JOIN f.cariHesap c WHERE f.sirketId = :sirketId " +
            "AND (:subeId IS NULL OR f.subeId = :subeId) " +
            "AND (:q IS NULL OR lower(f.faturaNumarasi) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.ad) LIKE :q ESCAPE '\\') " +
            "AND f.tarih >= COALESCE(:bas, f.tarih) AND f.tarih <= COALESCE(:bit, f.tarih) " +
            "AND (:tur IS NULL OR f.tur = :tur) " +
            "AND (:durum IS NULL OR f.durum = :durum) " +
            "AND (:odemeDurumu IS NULL OR f.odemeDurumu = :odemeDurumu) " +
            "AND (:vadesiGecen IS NULL OR :vadesiGecen = false OR (f.kalanTutar > 0 AND f.vadeTarihi < :bugun)) " +
            "AND (:teslimatVar IS NULL OR (:teslimatVar = true AND EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id)) " +
            "     OR (:teslimatVar = false AND NOT EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id)))")
    Page<Fatura> araKapsamli(@Param("sirketId") Long sirketId, @Param("subeId") Long subeId,
                             @Param("q") String q,
                             @Param("bas") java.time.LocalDate bas, @Param("bit") java.time.LocalDate bit,
                             @Param("tur") Fatura.FaturaTur tur, @Param("durum") Fatura.FaturaDurum durum,
                             @Param("odemeDurumu") String odemeDurumu,
                             @Param("vadesiGecen") Boolean vadesiGecen,
                             @Param("teslimatVar") Boolean teslimatVar,
                             @Param("bugun") java.time.LocalDate bugun,
                             Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findBySirketIdOrderByTarihDesc(Long sirketId);

    @EntityGraph(attributePaths = {"kalemler"})
    List<Fatura> findBySirketIdAndTarihGreaterThanEqualOrderByTarihDesc(Long sirketId, java.time.LocalDate tarih);

    /** Liste ekranı KPI şeridi: adet / ciro / tahsil edilen / kalan toplamları (tek sorgu). */
    @Query("SELECT COUNT(f), COALESCE(SUM(f.genelToplam), 0), COALESCE(SUM(f.odenenTutar), 0), COALESCE(SUM(f.kalanTutar), 0) " +
            "FROM Fatura f WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
            "AND f.tarih >= COALESCE(:bas, f.tarih) AND f.tarih <= COALESCE(:bit, f.tarih)")
    Object[] ozet(@Param("sirketId") Long sirketId, @Param("tur") Fatura.FaturaTur tur,
                  @Param("durum") Fatura.FaturaDurum durum,
                  @Param("bas") java.time.LocalDate bas, @Param("bit") java.time.LocalDate bit);

    /** KPI şeridi: aktif liste filtrelerinin tamamını kapsayan tek agregasyon. */
    @Query("SELECT COUNT(f), COALESCE(SUM(f.genelToplam), 0), COALESCE(SUM(f.odenenTutar), 0), COALESCE(SUM(f.kalanTutar), 0) " +
            "FROM Fatura f LEFT JOIN f.cariHesap c WHERE f.sirketId = :sirketId " +
            "AND (:q IS NULL OR lower(f.faturaNumarasi) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.ad) LIKE :q ESCAPE '\\') " +
            "AND f.tarih >= COALESCE(:bas, f.tarih) AND f.tarih <= COALESCE(:bit, f.tarih) " +
            "AND (:tur IS NULL OR f.tur = :tur) " +
            "AND (:durum IS NULL OR f.durum = :durum) " +
            "AND (:odemeDurumu IS NULL OR f.odemeDurumu = :odemeDurumu) " +
            "AND (:vadesiGecen IS NULL OR :vadesiGecen = false OR (f.kalanTutar > 0 AND f.vadeTarihi < :bugun)) " +
            "AND (:teslimatVar IS NULL OR (:teslimatVar = true AND EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id)) " +
            "     OR (:teslimatVar = false AND NOT EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id)))")
    Object[] ozetFiltreli(@Param("sirketId") Long sirketId, @Param("q") String q,
                          @Param("bas") java.time.LocalDate bas, @Param("bit") java.time.LocalDate bit,
                          @Param("tur") Fatura.FaturaTur tur, @Param("durum") Fatura.FaturaDurum durum,
                          @Param("odemeDurumu") String odemeDurumu,
                          @Param("vadesiGecen") Boolean vadesiGecen,
                          @Param("teslimatVar") Boolean teslimatVar,
                          @Param("bugun") java.time.LocalDate bugun);

    /** KPI seridi: sube kapsamli tek agregasyon. */
    @Query("SELECT COUNT(f), COALESCE(SUM(f.genelToplam), 0), COALESCE(SUM(f.odenenTutar), 0), COALESCE(SUM(f.kalanTutar), 0) " +
            "FROM Fatura f LEFT JOIN f.cariHesap c WHERE f.sirketId = :sirketId " +
            "AND (:subeId IS NULL OR f.subeId = :subeId) " +
            "AND (:q IS NULL OR lower(f.faturaNumarasi) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.ad) LIKE :q ESCAPE '\\') " +
            "AND f.tarih >= COALESCE(:bas, f.tarih) AND f.tarih <= COALESCE(:bit, f.tarih) " +
            "AND (:tur IS NULL OR f.tur = :tur) " +
            "AND (:durum IS NULL OR f.durum = :durum) " +
            "AND (:odemeDurumu IS NULL OR f.odemeDurumu = :odemeDurumu) " +
            "AND (:vadesiGecen IS NULL OR :vadesiGecen = false OR (f.kalanTutar > 0 AND f.vadeTarihi < :bugun)) " +
            "AND (:teslimatVar IS NULL OR (:teslimatVar = true AND EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id)) " +
            "     OR (:teslimatVar = false AND NOT EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id)))")
    Object[] ozetFiltreliKapsamli(@Param("sirketId") Long sirketId, @Param("subeId") Long subeId,
                                  @Param("q") String q,
                                  @Param("bas") java.time.LocalDate bas, @Param("bit") java.time.LocalDate bit,
                                  @Param("tur") Fatura.FaturaTur tur, @Param("durum") Fatura.FaturaDurum durum,
                                  @Param("odemeDurumu") String odemeDurumu,
                                  @Param("vadesiGecen") Boolean vadesiGecen,
                                  @Param("teslimatVar") Boolean teslimatVar,
                                  @Param("bugun") java.time.LocalDate bugun);

    /**
     * Toplu yeniden hesaplama icin keyset (id > sonId) ID taramasi. OFFSET/COUNT yerine
     * keyset kullanildigi icin buyuk tablolarda dogrusal ve hizlidir.
     */
    @Query("SELECT f.id FROM Fatura f WHERE f.sirketId = :sirketId AND f.id > :sonId " +
            "AND f.tarih >= COALESCE(:bas, f.tarih) AND f.tarih <= COALESCE(:bit, f.tarih) " +
            "AND (:tur IS NULL OR f.tur = :tur) ORDER BY f.id")
    List<Long> faturaIdleriniGetir(@Param("sirketId") Long sirketId,
                                   @Param("sonId") Long sonId,
                                   @Param("bas") java.time.LocalDate bas,
                                   @Param("bit") java.time.LocalDate bit,
                                   @Param("tur") Fatura.FaturaTur tur,
                                   Pageable pageable);

    /** Toplu yeniden hesaplama icin kalemleriyle birlikte fatura yukleme. */
    @EntityGraph(attributePaths = {"kalemler", "cariHesap"})
    @Query("SELECT DISTINCT f FROM Fatura f WHERE f.id IN :ids ORDER BY f.id")
    List<Fatura> kalemlerleGetir(@Param("ids") java.util.Collection<Long> ids);

    /** Benzersiz fatura numarasından erişim (tenant bazlı). */
    Optional<Fatura> findFirstBySirketIdAndFaturaNumarasiIgnoreCase(Long sirketId, String faturaNumarasi);

    /** Bir siparişe bağlı faturalar. */
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findBySiparisId(Long siparisId);

    /**
     * Yalnızca fatura başlıklarının gerektiği raporlar için (KDV, BA-BS, nakit akışı):
     * kalemler lazy bırakılır, cari hesap eager yüklenir. N+1 ve gereksiz kalem yükü önlenir.
     */
    @EntityGraph(attributePaths = {"cariHesap"})
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId ORDER BY f.tarih DESC")
    List<Fatura> basliklariGetir(@Param("sirketId") Long sirketId);

    /** Yalnızca belirtilen tarih aralığındaki fatura başlıkları (kalemler lazy). */
    @EntityGraph(attributePaths = {"cariHesap"})
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId AND f.tarih BETWEEN :baslangic AND :bitis ORDER BY f.tarih DESC")
    List<Fatura> basliklariTarihAraligindaGetir(@Param("sirketId") Long sirketId,
                                                @Param("baslangic") java.time.LocalDate baslangic,
                                                @Param("bitis") java.time.LocalDate bitis);

    /** Genel raporlar icin baslik sorgusu; kalemler lazy (dashboard/rapor performansi). */
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findBySirketIdAndTarihBetween(Long sirketId, java.time.LocalDate baslangic, java.time.LocalDate bitis);

    /** Karlilik/360 gibi kalem bazli hesaplama yapan yerler icin: kalemler eager yuklenir. */
    @EntityGraph(attributePaths = {"cariHesap", "kalemler"})
    @Query("SELECT DISTINCT f FROM Fatura f WHERE f.sirketId = :sirketId AND f.tarih BETWEEN :baslangic AND :bitis ORDER BY f.tarih DESC")
    List<Fatura> findBySirketIdAndTarihBetweenKalemli(@Param("sirketId") Long sirketId,
                                                      @Param("baslangic") java.time.LocalDate baslangic,
                                                      @Param("bitis") java.time.LocalDate bitis);

    @EntityGraph(attributePaths = {"cariHesap"})
    Optional<Fatura> findTopByCariHesapIdAndSirketIdOrderByTarihDescIdDesc(Long cariHesapId, Long sirketId);

    /**
     * Verilen id'lerdeki faturaları cari hesaplarıyla birlikte tek sorguda getirir.
     * Iade kaynak faturaları rapor kırılımlarında kullanılır; findById ile iade
     * başına sorgu atmak (ve lazy cariHesap'ı ayrıca yüklemek) N+1 üretir.
     * Kalemler yüklenmez (bu yol yalnızca başlık bilgisi kullanır).
     */
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findAllByIdIn(java.util.Collection<Long> idler);

    @Override
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findAll();

    long count();
    long countBySirketId(Long sirketId);
    long countBySirketIdAndDurum(Long sirketId, Fatura.FaturaDurum durum);

    long countByCariHesapId(Long cariHesapId);

    long countBySirketIdAndCariHesapIdAndTurAndDurum(Long sirketId, Long cariHesapId,
                                                    Fatura.FaturaTur tur, Fatura.FaturaDurum durum);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Fatura> findByCariHesapIdAndSirketIdOrderByTarihDesc(Long cariHesapId, Long sirketId, Pageable pageable);

    /** Cari 360: tüm faturaları belleğe almadan adet/toplam/kalan agregasyonu. */
    @Query("SELECT new com.raspel.erp.dto.finans.CariFaturaOzet(" +
            "COUNT(f), COALESCE(SUM(f.genelToplam), 0), COALESCE(SUM(f.kalanTutar), 0)) " +
            "FROM Fatura f WHERE f.cariHesap.id = :cariId AND f.sirketId = :sirketId " +
            "AND f.durum <> com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.IPTAL")
    com.raspel.erp.dto.finans.CariFaturaOzet cariFaturaOzet(@Param("cariId") Long cariId,
                                                           @Param("sirketId") Long sirketId);

    /** Cari ekstre icin: kesilmis faturalar (tarih araliginda). */
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findByCariHesapIdAndDurumAndTarihBetweenOrderByTarihAscIdAsc(
            Long cariHesapId, Fatura.FaturaDurum durum, java.time.LocalDate baslangic, java.time.LocalDate bitis);

    @Query("SELECT f.faturaNumarasi FROM Fatura f WHERE f.faturaNumarasi LIKE :prefix% AND f.sirketId = :sirketId")
    List<String> findFaturaNumarasiByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);

    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findByTurAndOdemeDurumuNotIn(Fatura.FaturaTur tur, java.util.List<String> odemeDurumlari);

    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findBySirketIdAndDurumNotAndOdemeDurumuNotIn(Long sirketId, Fatura.FaturaDurum durum, java.util.List<String> odemeDurumlari);

    /** Kalanı olan dövizli faturalar (dönem sonu kur değerlemesi için). */
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findBySirketIdAndDurumAndParaBirimiNotAndKalanTutarGreaterThan(
            Long sirketId, Fatura.FaturaDurum durum, String paraBirimi, java.math.BigDecimal kalanTutar);

    /** Temsilci bazlı satış performansı (cari kartındaki temsilciye göre). */
    @Query("SELECT f.cariHesap.temsilciId AS temsilciId, f.cariHesap.temsilciAd AS temsilciAd, "
            + "COUNT(f) AS faturaSayisi, COALESCE(SUM(f.genelToplam), 0) AS toplamSatis "
            + "FROM Fatura f WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum "
            + "AND f.tarih >= :baslangic AND f.tarih <= :bitis "
            + "GROUP BY f.cariHesap.temsilciId, f.cariHesap.temsilciAd "
            + "ORDER BY SUM(f.genelToplam) DESC")
    List<TemsilciPerformansProjeksiyon> temsilciPerformans(@Param("sirketId") Long sirketId,
                                                           @Param("tur") Fatura.FaturaTur tur,
                                                           @Param("durum") Fatura.FaturaDurum durum,
                                                           @Param("baslangic") java.time.LocalDate baslangic,
                                                           @Param("bitis") java.time.LocalDate bitis);

    /**
     * Son 30 günün günlük satış serisi (SATIS + KESILDI). Yalnız kayıt olan günler
     * döner; eksik günleri servis sıfırla tamamlar.
     */
    @Query("SELECT f.tarih, COALESCE(SUM(f.genelToplam), 0), COUNT(f) FROM Fatura f " +
            "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
            "AND f.tarih BETWEEN :baslangic AND :bitis " +
            "GROUP BY f.tarih ORDER BY f.tarih ASC")
    List<Object[]> gunlukSatisTrendi(@Param("sirketId") Long sirketId,
                                     @Param("tur") Fatura.FaturaTur tur,
                                     @Param("durum") Fatura.FaturaDurum durum,
                                     @Param("baslangic") java.time.LocalDate baslangic,
                                     @Param("bitis") java.time.LocalDate bitis);

    /** Son 30 günün ödeme yöntemi dağılımı (tutar azalan). */
    @Query("SELECT f.odemeYontemi, COALESCE(SUM(f.genelToplam), 0), COUNT(f) FROM Fatura f " +
            "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
            "AND f.tarih BETWEEN :baslangic AND :bitis " +
            "GROUP BY f.odemeYontemi ORDER BY COALESCE(SUM(f.genelToplam), 0) DESC")
    List<Object[]> odemeYontemiDagilimi(@Param("sirketId") Long sirketId,
                                        @Param("tur") Fatura.FaturaTur tur,
                                        @Param("durum") Fatura.FaturaDurum durum,
                                        @Param("baslangic") java.time.LocalDate baslangic,
                                        @Param("bitis") java.time.LocalDate bitis);

    /**
     * Vadesi geçmiş faturaların kalan tutar toplamı (yalnızca toplam gerektiğinde;
     * entity listesi yüklenmez, bellek/OOM riski oluşmaz).
     */
    @Query("SELECT COALESCE(SUM(f.kalanTutar), 0) FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.durum = :durum AND f.odemeDurumu NOT IN :odemeDurumlari " +
            "AND f.kalanTutar > 0 AND f.vadeTarihi < :bugun")
    java.math.BigDecimal toplamVadesiGecenKalan(@Param("sirketId") Long sirketId,
                                                @Param("durum") Fatura.FaturaDurum durum,
                                                @Param("odemeDurumlari") java.util.List<String> odemeDurumlari,
                                                @Param("bugun") java.time.LocalDate bugun);

    /**
     * Belirtilen vade aralığındaki faturaların kalan tutar toplamı (aggregate; liste yüklenmez).
     */
    @Query("SELECT COALESCE(SUM(f.kalanTutar), 0) FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.durum = :durum AND f.odemeDurumu NOT IN :odemeDurumlari " +
            "AND f.kalanTutar > 0 AND f.vadeTarihi BETWEEN :baslangic AND :bitis")
    java.math.BigDecimal toplamKalanVadeAraliginda(@Param("sirketId") Long sirketId,
                                                   @Param("durum") Fatura.FaturaDurum durum,
                                                   @Param("odemeDurumlari") java.util.List<String> odemeDurumlari,
                                                   @Param("baslangic") java.time.LocalDate baslangic,
                                                   @Param("bitis") java.time.LocalDate bitis);

    /**
     * Anasayfa vade takvimi: vadesi aralığa düşen, kesilmiş ve ödeme durumu
     * kapanmamış (ODENDI/IPTAL dışı) faturaların minimal projeksiyonu.
     *
     * <p>Entity grafiği yüklenmez; {@code LEFT JOIN} ile yalnızca cari adı
     * okunur. Sonuç vade tarihine göre artan sıralıdır ve {@code pageable} ile
     * sınırlandırılır (en fazla 200 satır).
     */
    @Query("SELECT f.id AS faturaId, f.faturaNumarasi AS faturaNumarasi, c.ad AS cariAd, " +
            "f.vadeTarihi AS vadeTarihi, f.genelToplam AS genelToplam, f.odenenTutar AS odenenTutar " +
            "FROM Fatura f LEFT JOIN f.cariHesap c " +
            "WHERE f.sirketId = :sirketId AND f.durum = :durum " +
            "AND f.odemeDurumu NOT IN :odemeDurumlari " +
            "AND f.vadeTarihi BETWEEN :baslangic AND :bitis " +
            "ORDER BY f.vadeTarihi ASC, f.id ASC")
    List<VadeTakvimProjeksiyon> vadeTakvimi(@Param("sirketId") Long sirketId,
                                            @Param("durum") Fatura.FaturaDurum durum,
                                            @Param("odemeDurumlari") java.util.List<String> odemeDurumlari,
                                            @Param("baslangic") java.time.LocalDate baslangic,
                                            @Param("bitis") java.time.LocalDate bitis,
                                            Pageable pageable);

    /**
     * Vadesi yaklaşan (bugün + ileriye dönük) ve kalan tutarı olan faturalar.
     */
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId AND f.durum = :durum " +
            "AND f.odemeDurumu NOT IN :odemeDurumlari AND f.kalanTutar > 0 " +
            "AND f.vadeTarihi BETWEEN :baslangic AND :bitis " +
            "ORDER BY f.vadeTarihi ASC")
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findVadesiYaklasan(@Param("sirketId") Long sirketId,
                                     @Param("durum") Fatura.FaturaDurum durum,
                                     @Param("odemeDurumlari") java.util.List<String> odemeDurumlari,
                                     @Param("baslangic") java.time.LocalDate baslangic,
                                     @Param("bitis") java.time.LocalDate bitis,
                                     Pageable pageable);

    /**
     * Vadesi geçmiş ve kalan tutarı olan faturalar.
     */
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId AND f.durum = :durum " +
            "AND f.odemeDurumu NOT IN :odemeDurumlari AND f.kalanTutar > 0 " +
            "AND f.vadeTarihi < :bugun " +
            "ORDER BY f.vadeTarihi ASC")
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findVadesiGecen(@Param("sirketId") Long sirketId,
                                  @Param("durum") Fatura.FaturaDurum durum,
                                  @Param("odemeDurumlari") java.util.List<String> odemeDurumlari,
                                  @Param("bugun") java.time.LocalDate bugun,
                                  Pageable pageable);

    /** Vadesi gecen fatura sayisi (tam kayit yuklemeden). */
    @Query("SELECT COUNT(f) FROM Fatura f WHERE f.sirketId = :sirketId AND f.durum = :durum " +
            "AND f.odemeDurumu NOT IN :odemeDurumlari AND f.kalanTutar > 0 AND f.vadeTarihi < :bugun")
    long countVadesiGecen(@Param("sirketId") Long sirketId,
                          @Param("durum") Fatura.FaturaDurum durum,
                          @Param("odemeDurumlari") java.util.List<String> odemeDurumlari,
                          @Param("bugun") java.time.LocalDate bugun);

    /**
     * Vadesi yaklaşan fatura sayısı (vade tarihi iki tarih arasında, kalan
     * tutarı olan). Sayfa yüklemeden yalnızca sayaç için kullanılır.
     */
    @Query("SELECT COUNT(f) FROM Fatura f WHERE f.sirketId = :sirketId AND f.durum = :durum " +
            "AND f.odemeDurumu NOT IN :odemeDurumlari AND f.kalanTutar > 0 " +
            "AND f.vadeTarihi BETWEEN :baslangic AND :bitis")
    long countVadesiYaklasan(@Param("sirketId") Long sirketId,
                             @Param("durum") Fatura.FaturaDurum durum,
                             @Param("odemeDurumlari") java.util.List<String> odemeDurumlari,
                             @Param("baslangic") java.time.LocalDate baslangic,
                             @Param("bitis") java.time.LocalDate bitis);

    /**
     * Tahsilat merkezi için ödenmemiş (kalan tutarı olan) faturalar.
     */
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId AND f.tur = :tur " +
            "AND f.durum = :durum AND f.odemeDurumu NOT IN :odemeDurumlari AND f.kalanTutar > 0 " +
            "ORDER BY f.vadeTarihi ASC")
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findTahsilatEdilecek(@Param("sirketId") Long sirketId,
                                      @Param("tur") Fatura.FaturaTur tur,
                                      @Param("durum") Fatura.FaturaDurum durum,
                                      @Param("odemeDurumlari") java.util.List<String> odemeDurumlari);

    /**
     * Tek bir cari için ödenmemiş (kalan tutarı olan) faturalar. Tahsilat tahsisi ve
     * hatırlatma akışlarında tüm şirket faturalarının belleğe yüklenmesini önler.
     */
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId AND f.cariHesap.id = :cariHesapId " +
            "AND f.tur = :tur AND f.durum = :durum AND f.odemeDurumu NOT IN :odemeDurumlari " +
            "AND f.kalanTutar > 0 ORDER BY f.vadeTarihi ASC")
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Fatura> findTahsilatEdilecekByCari(@Param("sirketId") Long sirketId,
                                            @Param("cariHesapId") Long cariHesapId,
                                            @Param("tur") Fatura.FaturaTur tur,
                                            @Param("durum") Fatura.FaturaDurum durum,
                                            @Param("odemeDurumlari") java.util.List<String> odemeDurumlari);

    /**
     * Vade yaşlandırması için açık satış faturalarının minimal projeksiyonu:
     * {@code [cariHesapId, vadeTarihi, kalanTutar]}.
     *
     * <p>Önceden kova gruplaması native sorguda {@code CASE ... GROUP BY} ile
     * yapılıyordu; Hibernate {@code :bugun} parametresini pozisyonel {@code ?}
     * olarak bağladığı için PostgreSQL "column must appear in the GROUP BY clause"
     * hatası veriyordu (H2'de yakalanmıyordu). Kovalama Java tarafına alındı:
     * sorgu artık taşınabilir ve H2 ile test edilebilir, tek satırda
     * {@code SELECT cari_id, vade_tarihi, kalan_tutar} döner.
     *
     * <p>Yalnızca üç kolon döndüğü için bellek yükü kabul edilebilir; satır
     * sayısı açık (ödenecek) fatura adediyle sınırlıdır.
     */
    @Query("SELECT f.cariHesap.id, f.vadeTarihi, f.kalanTutar FROM Fatura f " +
            "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
            "AND f.odemeDurumu NOT IN :odemeDurumlari AND f.kalanTutar > 0 " +
            "AND f.cariHesap.id IS NOT NULL")
    List<Object[]> acikFaturalarVadeIcin(@Param("sirketId") Long sirketId,
                                        @Param("tur") Fatura.FaturaTur tur,
                                        @Param("durum") Fatura.FaturaDurum durum,
                                        @Param("odemeDurumlari") java.util.List<String> odemeDurumlari);

    // Churn analizi icin cari bazli fatura ozeti (tam tabloyu belleğe yuklemeden).
    @Query("SELECT new map(f.cariHesap.id as cariId, MAX(f.tarih) as sonTarih, COUNT(f) as adet, " +
            "COALESCE(SUM(f.genelToplam), 0) as ciro) " +
            "FROM Fatura f WHERE f.sirketId = :sirketId AND f.cariHesap IS NOT NULL GROUP BY f.cariHesap.id")
    List<Map<String, Object>> cariFaturaOzeti(@Param("sirketId") Long sirketId);

    /** CRM musteri zekasi: kesilmis satis faturalarinin cari/tarih/tutar satirlari (hafif projeksiyon). */
    @Query("SELECT new map(f.cariHesap.id as cariId, f.tarih as tarih, f.genelToplam as tutar) " +
            "FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.cariHesap IS NOT NULL ORDER BY f.tarih ASC, f.id ASC")
    List<Map<String, Object>> crmFaturaSatirlari(@Param("sirketId") Long sirketId);

    @Query("SELECT new map(f.cariHesap.id as cariId, f.tarih as tarih, f.genelToplam as tutar) " +
            "FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.cariHesap IS NOT NULL AND f.tarih BETWEEN :baslangic AND :bitis " +
            "ORDER BY f.tarih ASC, f.id ASC")
    List<Map<String, Object>> crmFaturaSatirlariBetween(@Param("sirketId") Long sirketId,
                                                        @Param("baslangic") java.time.LocalDate baslangic,
                                                        @Param("bitis") java.time.LocalDate bitis);

    // Anomali: ayni cari + ayni tutar + ayni gun kesilmis faturalar.
    // Taslak/teklif/iptal faturalar haric tutulur; farkli gunlerdeki ayni
    // tutarli satislar "mukerrer" sayilmaz.
    @Query("SELECT new map(f.cariHesap.id as cariId, f.cariHesap.ad as cariAd, f.genelToplam as tutar, " +
            "f.tarih as tarih, COUNT(f) as adet, MIN(f.id) as ilkId, MIN(f.faturaNumarasi) as faturaNumarasi) " +
            "FROM Fatura f WHERE f.sirketId = :sirketId AND f.cariHesap IS NOT NULL AND f.genelToplam IS NOT NULL " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "GROUP BY f.cariHesap.id, f.cariHesap.ad, f.genelToplam, f.tarih HAVING COUNT(f) > 1")
    List<Map<String, Object>> mukerrerFaturaGruplari(@Param("sirketId") Long sirketId);

    // Anomali: esik ustu tutarli kesilmis faturalar (izleme seviyesi).
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId AND f.genelToplam > :esik " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "ORDER BY f.genelToplam DESC")
    List<Fatura> yuksekTutarliFaturalar(@Param("sirketId") Long sirketId, @Param("esik") BigDecimal esik);

    // Konsolide ciro: kesilmis satis faturalarinin toplam tutari.
    @Query("SELECT COALESCE(SUM(f.genelToplam), 0) FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI")
    BigDecimal sumKesilmisSatisCiro(@Param("sirketId") Long sirketId);

    /**
     * Sohbet/AI ozeti: en yuksek ciro yapan cariler. Ciro toplami veritabaninda
     * gruplanir; boylece sirketin tum faturalari bellege cekilmez.
     * {@code aralik} null ise tarih filtresi uygulanmaz.
     */
    @Query("SELECT new map(COALESCE(f.cariHesap.ad, 'Genel Satış') as cariAd, " +
            "COALESCE(SUM(f.genelToplam), 0) as ciro) " +
            "FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.tarih >= COALESCE(:baslangic, f.tarih) " +
            "AND f.tarih <= COALESCE(:bitis, f.tarih) " +
            "GROUP BY COALESCE(f.cariHesap.ad, 'Genel Satış') " +
            "ORDER BY COALESCE(SUM(f.genelToplam), 0) DESC, COALESCE(f.cariHesap.ad, 'Genel Satış') ASC")
    List<Map<String, Object>> cariBazindaCiroTop(@Param("sirketId") Long sirketId,
                                                @Param("baslangic") java.time.LocalDate baslangic,
                                                @Param("bitis") java.time.LocalDate bitis,
                                                Pageable pageable);

    /**
     * Sohbet/AI: vadesi (vade_tarihi yoksa fatura tarihi) verilen pencereye
     * dusen kesilmis faturalar. Onceki davranis tum faturalari cekip Java'da
     * filtreliyordu; burada filtre veritabaninda uygulanir.
     */
    @EntityGraph(attributePaths = {"cariHesap"})
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND COALESCE(f.vadeTarihi, f.tarih) IS NOT NULL " +
            "AND COALESCE(f.vadeTarihi, f.tarih) >= :baslangic " +
            "AND COALESCE(f.vadeTarihi, f.tarih) <= :bitis")
    List<Fatura> vadesiAraliktakiFaturalar(@Param("sirketId") Long sirketId,
                                           @Param("baslangic") java.time.LocalDate baslangic,
                                           @Param("bitis") java.time.LocalDate bitis);

    /**
     * Sohbet/AI ozeti: kesilmis faturalarin tur basinda adet ve ciro toplami.
     * Tum faturalari bellege cekmeden tek sorguda hesaplanir.
     */
    @Query("SELECT new map(f.tur as tur, COUNT(f) as adet, COALESCE(SUM(f.genelToplam), 0) as ciro) " +
            "FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "GROUP BY f.tur")
    List<Map<String, Object>> kesilmisFaturaOzetiByTur(@Param("sirketId") Long sirketId);

    /**
     * Sofor atanabilir faturalar: satis faturalari arasindan teslimati olmayanlar
     * (Faturalar "Sofor Ata" aramasi). Iptal faturalar haric tutulur.
     */
    @EntityGraph(attributePaths = {"cariHesap"})
    @Query("SELECT f FROM Fatura f LEFT JOIN f.cariHesap c WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum <> com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.IPTAL " +
            "AND NOT EXISTS (SELECT 1 FROM Teslimat t WHERE t.faturaId = f.id) " +
            "AND (:q IS NULL OR lower(f.faturaNumarasi) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.ad) LIKE :q ESCAPE '\\') " +
            "ORDER BY f.tarih DESC, f.id DESC")
    List<Fatura> atanabilirFaturalar(@Param("sirketId") Long sirketId, @Param("q") String q, Pageable pageable);

    // ------------------------------------------------------------------
    // Finans kokpiti: fatura pipeline ve tahsilat oranı agregasyonları
    // ------------------------------------------------------------------

    /**
     * Kokpit fatura pipeline'ı: satış faturalarını durum bazında adet ve
     * tutar olarak gruplar. Tüm fatura listesi belleğe alınmaz.
     *
     * <p>Dönen map anahtarları: {@code durum}, {@code adet}, {@code tutar}.
     */
    @Query("SELECT new map(f.durum as durum, COUNT(f) as adet, COALESCE(SUM(f.genelToplam), 0) as tutar) " +
            "FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "GROUP BY f.durum")
    List<Map<String, Object>> kokpitFaturaDurumDagilimi(@Param("sirketId") Long sirketId);

    /** Kesilmiş satış faturalarının kalan (tahsil edilecek) toplamı. */
    @Query("SELECT COALESCE(SUM(f.kalanTutar), 0) FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI")
    BigDecimal toplamKalanKesilmisSatis(@Param("sirketId") Long sirketId);

    /** Kesilmiş satış faturalarında tahsil edilmiş toplam. */
    @Query("SELECT COALESCE(SUM(f.odenenTutar), 0) FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI")
    BigDecimal toplamOdenenKesilmisSatis(@Param("sirketId") Long sirketId);

    /** Tamamen tahsil edilmiş kesilmiş satış fatura adedi. */
    @Query("SELECT COUNT(f) FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.odemeDurumu = 'ODENDI'")
    long countOdenenKesilmisSatis(@Param("sirketId") Long sirketId);

    /** Tamamen tahsil edilmiş kesilmiş satış faturalarının toplam tutarı. */
    @Query("SELECT COALESCE(SUM(f.genelToplam), 0) FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.odemeDurumu = 'ODENDI'")
    BigDecimal toplamTahsilEdilenKesilmisSatis(@Param("sirketId") Long sirketId);

    /**
     * Kokpit nakit takvimi: vadesi pencereye düşen açık faturaları gün bazında
     * adet ve kalan tutar olarak toplar. Tüm fatura listesi belleğe alınmaz.
     */
    @Query("SELECT f.vadeTarihi AS tarih, COUNT(f) AS adet, COALESCE(SUM(f.kalanTutar), 0) AS tutar " +
            "FROM Fatura f WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
            "AND f.odemeDurumu NOT IN :odemeDurumlari AND f.kalanTutar > 0 " +
            "AND f.vadeTarihi BETWEEN :baslangic AND :bitis " +
            "GROUP BY f.vadeTarihi ORDER BY f.vadeTarihi ASC")
    List<VadeGunProjeksiyon> kokpitVadeGunOzeti(@Param("sirketId") Long sirketId,
                                                @Param("tur") Fatura.FaturaTur tur,
                                                @Param("durum") Fatura.FaturaDurum durum,
                                                @Param("odemeDurumlari") List<String> odemeDurumlari,
                                                @Param("baslangic") java.time.LocalDate baslangic,
                                                @Param("bitis") java.time.LocalDate bitis);

    List<Fatura> findBySirketIdAndKalanTutarGreaterThanAndDurumNot(
            Long sirketId, BigDecimal kalanTutar, Fatura.FaturaDurum durum);

    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId AND f.kalanTutar > 0 " +
            "AND f.durum <> :iptal AND f.vadeTarihi IS NOT NULL")
    List<Fatura> vadesiGecenAdaylar(@Param("sirketId") Long sirketId,
                                    @Param("iptal") Fatura.FaturaDurum iptal);

    /** Proje karlilik raporu: tarih araligindaki proje bagli KESILDI faturalari. */
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tarih BETWEEN :baslangic AND :bitis " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.projeId IS NOT NULL")
    List<Fatura> projeFaturalari(@Param("sirketId") Long sirketId,
                                 @Param("baslangic") java.time.LocalDate baslangic,
                                 @Param("bitis") java.time.LocalDate bitis);

    /**
     * Yonetici kokpiti: donemdeki SATIS + KESILDI fatura adedi (tum fatura
     * satirlarini bellege almadan COUNT).
     */
    @Query("SELECT COUNT(f) FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.tur = :tur AND f.durum = :durum AND f.tarih BETWEEN :baslangic AND :bitis")
    long countSatisFaturalari(@Param("sirketId") Long sirketId,
                              @Param("tur") Fatura.FaturaTur tur,
                              @Param("durum") Fatura.FaturaDurum durum,
                              @Param("baslangic") java.time.LocalDate baslangic,
                              @Param("bitis") java.time.LocalDate bitis);

    /** Yonetici kokpiti: en cok ciro yapan musteriler (SQL GROUP BY + LIMIT). */
    @Query("SELECT f.cariHesap.id AS cariId, f.cariHesap.ad AS unvan, " +
            "COALESCE(SUM(f.genelToplam), 0) AS toplamCiro, COUNT(f) AS faturaSayisi " +
            "FROM Fatura f WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
            "AND f.tarih BETWEEN :baslangic AND :bitis AND f.cariHesap IS NOT NULL " +
            "GROUP BY f.cariHesap.id, f.cariHesap.ad " +
            "ORDER BY COALESCE(SUM(f.genelToplam), 0) DESC, f.cariHesap.id ASC")
    List<TopMusteriSatisProjeksiyon> topMusteriler(@Param("sirketId") Long sirketId,
                                                   @Param("tur") Fatura.FaturaTur tur,
                                                   @Param("durum") Fatura.FaturaDurum durum,
                                                   @Param("baslangic") java.time.LocalDate baslangic,
                                                   @Param("bitis") java.time.LocalDate bitis,
                                                   Pageable pageable);

    /** Yonetici kokpiti: gun bazinda satis cirosu (SQL GROUP BY). */
    @Query("SELECT DAY(f.tarih) AS gun, COALESCE(SUM(f.genelToplam), 0) AS ciro " +
            "FROM Fatura f WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
            "AND f.tarih BETWEEN :baslangic AND :bitis GROUP BY DAY(f.tarih)")
    List<GunlukSatisProjeksiyon> gunlukSatisCirosu(@Param("sirketId") Long sirketId,
                                                   @Param("tur") Fatura.FaturaTur tur,
                                                   @Param("durum") Fatura.FaturaDurum durum,
                                                   @Param("baslangic") java.time.LocalDate baslangic,
                                                   @Param("bitis") java.time.LocalDate bitis);

    /**
     * Nakit akisi projeksiyonu: yalnizca kalan tutari olan SATIS/ALIS faturalari
     * ve projeksiyon penceresine giren (vadesi bitisten once olan) satirlar.
     * Tum fatura basliklarini bellege yuklemek yerine DB tarafinda suzulur.
     */
    @Query("SELECT f.tur AS tur, f.vadeTarihi AS vadeTarihi, f.tarih AS tarih, f.kalanTutar AS kalanTutar " +
            "FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.tur IN :turler AND f.kalanTutar > 0 " +
            "AND COALESCE(f.vadeTarihi, f.tarih) <= :bitis")
    List<NakitAkisSatirProjeksiyon> nakitAkisAdaylari(@Param("sirketId") Long sirketId,
                                                      @Param("turler") List<Fatura.FaturaTur> turler,
                                                      @Param("bitis") java.time.LocalDate bitis);

    /** 3'lu eslesme: secili satinalma siparislerine bagli, iptal olmayan ALIS faturalari. */
    @Query("SELECT f FROM Fatura f WHERE f.sirketId = :sirketId " +
            "AND f.satinalmaSiparisId IN :siparisIds AND f.tur = :tur AND f.durum <> :durum " +
            "ORDER BY f.tarih ASC, f.id ASC")
    List<Fatura> eslesmeFaturalari(@Param("sirketId") Long sirketId,
                                   @Param("siparisIds") java.util.Collection<Long> siparisIds,
                                   @Param("tur") Fatura.FaturaTur tur,
                                   @Param("durum") Fatura.FaturaDurum durum);
}
