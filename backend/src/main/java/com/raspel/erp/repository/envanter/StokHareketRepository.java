package com.raspel.erp.repository.envanter;

import com.raspel.erp.entity.envanter.StokHareket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.raspel.erp.entity.envanter.Stok;

@Repository
public interface StokHareketRepository extends JpaRepository<StokHareket, Long> {

    /** Hareket silme sırasında eşzamanlı işlemleri serileştirmek için kilitli okuma. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM StokHareket h WHERE h.id = :id")
    Optional<StokHareket> findByIdForUpdate(@Param("id") Long id);

    /** Kaynak belgeye ait çıkış hareketleri (seri tüketimini geri yüklemek için). */
    @Query("SELECT h.id FROM StokHareket h WHERE h.kaynakTip = :kaynakTip " +
            "AND h.kaynakId = :kaynakId AND h.tur = 'CIKIS'")
    List<Long> findCikisHareketIdleriByKaynak(@Param("kaynakTip") String kaynakTip,
                                              @Param("kaynakId") Long kaynakId);
    @EntityGraph(attributePaths = {"stok", "cariHesap"})
    List<StokHareket> findByStokIdOrderByHareketTarihiDesc(Long stokId);

    @EntityGraph(attributePaths = {"stok"})
    List<StokHareket> findTop5ByDepoIdOrderByOlusturmaTarihiDesc(Long depoId);

    @EntityGraph(attributePaths = {"stok"})
    Page<StokHareket> findByDepoIdOrderByOlusturmaTarihiDesc(Long depoId, Pageable pageable);

    @EntityGraph(attributePaths = {"stok"})
    Page<StokHareket> findByDepoIdAndTurOrderByOlusturmaTarihiDesc(Long depoId, String tur, Pageable pageable);

    @EntityGraph(attributePaths = {"stok", "cariHesap"})
    List<StokHareket> findByStokSirketIdOrderByHareketTarihiDesc(Long sirketId);

    @EntityGraph(attributePaths = {"stok", "cariHesap"})
    Page<StokHareket> findByStokSirketId(Long sirketId, Pageable pageable);

    @Query("SELECT h FROM StokHareket h WHERE h.stok.sirketId = :sirketId " +
            "AND (:subeId IS NULL OR EXISTS (SELECT 1 FROM Depo d WHERE d.id = h.depoId AND d.subeId = :subeId))")
    Page<StokHareket> findByStokSirketIdKapsamli(@Param("sirketId") Long sirketId, @Param("subeId") Long subeId, Pageable pageable);

    @Query("SELECT h FROM StokHareket h WHERE h.stok.id = :stokId " +
            "AND (:subeId IS NULL OR EXISTS (SELECT 1 FROM Depo d WHERE d.id = h.depoId AND d.subeId = :subeId)) " +
            "ORDER BY h.hareketTarihi DESC")
    List<StokHareket> findByStokIdKapsamli(@Param("stokId") Long stokId, @Param("subeId") Long subeId);

    @Query("SELECT h FROM StokHareket h WHERE h.stok.sirketId = :sirketId " +
            "AND (:subeId IS NULL OR EXISTS (SELECT 1 FROM Depo d WHERE d.id = h.depoId AND d.subeId = :subeId)) " +
            "ORDER BY h.hareketTarihi DESC")
    List<StokHareket> findByStokSirketIdKapsamliList(@Param("sirketId") Long sirketId, @Param("subeId") Long subeId);

    @Override
    @EntityGraph(attributePaths = {"stok", "cariHesap"})
    List<StokHareket> findAll();

    long countByStokId(Long stokId);
    long countByStokSirketIdAndTur(Long sirketId, String tur);

    /** Bir stok hareketi bu seriye bağlı mı? (silme koruması) */
    boolean existsBySeriId(Long seriId);

    /**
     * Bir kaynak belgeye (örn. irsaliye) bağlı hareketlerin net miktarı:
     * GIRIS - CIKIS. Sevk hareketi ile iptal ters kaydı birbirini götürür; sıfırdan
     * farklı değer belgenin stok etkisinin hâlâ geçerli olduğunu gösterir.
     * Kayıt yoksa {@code null} döner.
     */
    @Query("SELECT SUM(CASE WHEN h.tur = 'GIRIS' THEN h.miktar ELSE -h.miktar END) " +
            "FROM StokHareket h WHERE h.kaynakTip = :kaynakTip AND h.kaynakId = :kaynakId")
    BigDecimal netMiktarByKaynak(@Param("kaynakTip") String kaynakTip, @Param("kaynakId") Long kaynakId);

    @Query("SELECT new map(h.stok.ad as stokAd, h.stok.stokKodu as stokKodu, SUM(h.miktar) as satisMiktari) FROM StokHareket h WHERE h.tur = 'CIKIS' AND h.stok.sirketId = :sirketId GROUP BY h.stok.ad, h.stok.stokKodu ORDER BY SUM(h.miktar) DESC")
    List<Map<String, Object>> enCokSatanlar();

    @Query("SELECT new map(h.stok.ad as stokAd, h.stok.stokKodu as stokKodu, SUM(h.miktar) as satisMiktari) FROM StokHareket h WHERE h.tur = 'CIKIS' AND h.stok.sirketId = :sirketId GROUP BY h.stok.ad, h.stok.stokKodu ORDER BY SUM(h.miktar) DESC")
    List<Map<String, Object>> enCokSatanlarBySirket(Long sirketId);

    /** Secili donem araliginda en cok satan urunler (CIKIS hareketleri). */
    @Query("SELECT new map(h.stok.ad as stokAd, h.stok.stokKodu as stokKodu, SUM(h.miktar) as satisMiktari) " +
           "FROM StokHareket h WHERE h.tur = 'CIKIS' AND h.stok.sirketId = :sirketId " +
           "AND h.hareketTarihi BETWEEN :baslangic AND :bitis " +
           "GROUP BY h.stok.ad, h.stok.stokKodu ORDER BY SUM(h.miktar) DESC")
    List<Map<String, Object>> enCokSatanlarBySirketDonem(@Param("sirketId") Long sirketId,
                                                         @Param("baslangic") LocalDate baslangic,
                                                         @Param("bitis") LocalDate bitis);

    long countByCariHesap_Id(Long cariHesapId);

    // Talep tahmini icin: sirket genelinde son N gunun CIKIS toplamlari (stok bazli,
    // tek sorgu). N+1 ve sinirsiz gecmis yuklemesini ortadan kaldirir.
    @Query("SELECT new map(h.stok.id as stokId, COALESCE(SUM(h.miktar), 0) as toplam) " +
            "FROM StokHareket h WHERE h.tur = 'CIKIS' AND h.stok.sirketId = :sirketId " +
            "AND h.hareketTarihi >= :baslangic GROUP BY h.stok.id")
    List<Map<String, Object>> sonCikisToplamlari(@Param("sirketId") Long sirketId,
                                                 @Param("baslangic") LocalDate baslangic);
}
