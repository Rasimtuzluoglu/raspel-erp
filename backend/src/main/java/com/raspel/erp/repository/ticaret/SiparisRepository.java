package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.Siparis;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SiparisRepository extends JpaRepository<Siparis, Long> {
    Page<Siparis> findBySirketIdOrderByTarihDesc(Long sirketId, Pageable pageable);
    /** Faz 0.4: DRIVER rolu yalnizca kendine atanan siparisleri gorur. */
    Page<Siparis> findBySirketIdAndDriverIdOrderByTarihDesc(Long sirketId, Long driverId, Pageable pageable);
    List<Siparis> findByCariHesapId(Long cariHesapId);

    List<Siparis> findBySirketIdAndDurumIn(Long sirketId, java.util.Collection<String> durumlar);

    /** Cari 360: sipariş adet/toplam agregasyonu. */
    @Query("SELECT new com.raspel.erp.dto.finans.CariTutarOzet(COUNT(s), COALESCE(SUM(s.genelToplam), 0)) " +
            "FROM Siparis s WHERE s.cariHesapId = :cariId AND s.sirketId = :sirketId")
    com.raspel.erp.dto.finans.CariTutarOzet cariSiparisOzet(@Param("cariId") Long cariId,
                                                            @Param("sirketId") Long sirketId);

    List<Siparis> findTop5ByCariHesapIdAndSirketIdOrderByTarihDescIdDesc(Long cariHesapId, Long sirketId);
    long countByTarih(LocalDate tarih);
    long countBySirketIdAndTarih(Long sirketId, LocalDate tarih);
    long countBySirketIdAndDurumNot(Long sirketId, String durum);
    long countBySirketIdAndDurum(Long sirketId, String durum);
    long countBySirketIdAndDurumIn(Long sirketId, java.util.Collection<String> durumlar);
    long countBySirketIdAndDurumNotIn(Long sirketId, java.util.Collection<String> durumlar);

    @Query("SELECT s.siparisNo FROM Siparis s WHERE s.siparisNo LIKE :prefix% AND s.sirketId = :sirketId")
    List<String> findSiparisNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);

    // Siparis takip: sunucu tarafli filtre + sayfalama. ONCEDEN sabit ilk 200
    // siparis cekiliyordu; daha eski kayitlar gorunmuyor ve filtre yoktu.
    // LDESTEK: `:q` ham terim DEGIL, `AramaTemizleyici.like(q)` desenidir.
    // `geciken`: beklenen teslim tarihi gecmis siparisler.
    // `uretimde`: tamamlanmamis uretim emri bulunan siparisler.
    @Query("SELECT s FROM Siparis s WHERE s.sirketId = :sirketId " +
           "AND (:durum IS NULL OR s.durum = :durum) " +
           "AND (:sofor IS NULL OR s.driverAd = :sofor) " +
           "AND (:q IS NULL OR LOWER(s.siparisNo) LIKE :q ESCAPE '\\') " +
           "AND (:geciken = false OR EXISTS (SELECT t.id FROM Teslimat t WHERE t.siparisId = s.id " +
           "  AND t.beklenenTeslimTarihi IS NOT NULL AND t.beklenenTeslimTarihi < :bugun " +
           "  AND t.durum NOT IN ('TESLIM_EDILDI', 'IPTAL'))) " +
           "AND (:uretimde = false OR EXISTS (SELECT e.id FROM UretimEmri e WHERE e.siparisId = s.id " +
           "  AND e.durum <> 'TAMAMLANDI'))")
    Page<Siparis> filtreliGetir(@Param("sirketId") Long sirketId,
                                @Param("q") String q,
                                @Param("durum") String durum,
                                @Param("sofor") String sofor,
                                @Param("geciken") Boolean geciken,
                                @Param("uretimde") Boolean uretimde,
                                @Param("bugun") LocalDate bugun,
                                Pageable pageable);

    /**
     * Birleşik onay ekranı: bekleyen siparişler (şirket + durum kümesi).
     * Arama; sipariş no, cari adı ve açıklamada yapılır. {@code q} ham terim
     * değil, {@link com.raspel.erp.util.AramaTemizleyici#like(String)} desenidir.
     */
    @Query("SELECT s FROM Siparis s LEFT JOIN CariHesap c ON s.cariHesapId = c.id " +
           "WHERE s.sirketId = :sirketId AND s.durum IN :durumlar " +
           "AND (:q IS NULL OR (" +
           "     LOWER(COALESCE(s.siparisNo,'')) LIKE :q ESCAPE '\\' " +
           "     OR LOWER(COALESCE(c.ad,'')) LIKE :q ESCAPE '\\' " +
           "     OR LOWER(COALESCE(s.aciklama,'')) LIKE :q ESCAPE '\\'))")
    Page<Siparis> onayBekleyenler(@Param("sirketId") Long sirketId,
                                  @Param("durumlar") java.util.Collection<String> durumlar,
                                  @Param("q") String q,
                                  Pageable pageable);

    @Query("SELECT DISTINCT s.driverAd FROM Siparis s WHERE s.sirketId = :sirketId " +
           "AND s.driverAd IS NOT NULL AND s.driverAd <> '' ORDER BY s.driverAd")
    List<String> findDistinctDriverAd(@Param("sirketId") Long sirketId);

    long countByCariHesapId(Long cariHesapId);

    /** KPI özeti: şirketin toplam sipariş sayısı. */
    long countBySirketId(Long sirketId);

    /**
     * Bekleyen siparişlerin toplam tutarı (görev merkezi kartı için tek
     * sorgu; liste yüklenmez).
     */
    @Query("SELECT COALESCE(SUM(s.genelToplam), 0) FROM Siparis s " +
           "WHERE s.sirketId = :sirketId AND s.durum IN :durumlar")
    java.math.BigDecimal sumTutarBySirketIdAndDurumIn(@Param("sirketId") Long sirketId,
                                                      @Param("durumlar") java.util.Collection<String> durumlar);

    /**
     * Anasayfa finans masası: sipariş durum dağılımı (adet azalan).
     *
     * <p>Durumu boş kayıtlar tek "DIGER" diliminde toplanır; bu eşleme servis
     * tarafında yapılır ki sorgu tek gruplama ile kalsın.
     */
    @Query("SELECT s.durum, COUNT(s) FROM Siparis s WHERE s.sirketId = :sirketId " +
           "GROUP BY s.durum ORDER BY COUNT(s) DESC")
    List<Object[]> durumDagilimi(@Param("sirketId") Long sirketId);
}
