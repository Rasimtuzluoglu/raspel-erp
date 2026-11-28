package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.Hareket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

/**
 * Hareket Repository
 * Hareket entity'si için veritabanı işlemlerini yönetir.
 */
@Repository
public interface HareketRepository extends JpaRepository<Hareket, Long> {

    @Query("SELECT COALESCE(SUM(h.tutar), 0) FROM Hareket h WHERE h.tur = :tur AND h.hareketTarihi = :tarih AND h.sirketId = :sirketId")
    BigDecimal sumTutarByTurAndHareketTarihi(@Param("tur") Hareket.HareketTuru tur, @Param("tarih") LocalDate tarih, @Param("sirketId") Long sirketId);

    /** Bütçe gerçekleşmesi: iptal edilmemiş hareketlerin tarih aralığındaki tür toplamı. */
    @Query("SELECT COALESCE(SUM(h.tutar), 0) FROM Hareket h WHERE h.sirketId = :sirketId " +
           "AND h.tur = :tur AND h.iptal = false AND h.hareketTarihi BETWEEN :baslangic AND :bitis")
    BigDecimal sumTutarBySirketIdAndTurAndTarihBetween(@Param("sirketId") Long sirketId,
                                                      @Param("tur") Hareket.HareketTuru tur,
                                                      @Param("baslangic") LocalDate baslangic,
                                                      @Param("bitis") LocalDate bitis);

    @Query(value = "SELECT TO_CHAR(h.hareket_tarihi, 'YYYY-MM') AS ay, " +
           "COALESCE(SUM(CASE WHEN h.tur = 'TAHSILAT' THEN h.tutar ELSE 0 END), 0) AS gelir, " +
           "COALESCE(SUM(CASE WHEN h.tur = 'ODEME' THEN h.tutar ELSE 0 END), 0) AS gider " +
           "FROM cari.hareket h WHERE h.hareket_tarihi >= :baslangic AND h.sirket_id = :sirketId AND h.iptal = false " +
           "GROUP BY ay ORDER BY ay", nativeQuery = true)
    List<Object[]> aylikGelirGider(@Param("baslangic") LocalDate baslangic, @Param("sirketId") Long sirketId);

    @Query(value = "SELECT TO_CHAR(h.hareket_tarihi, 'YYYY-MM-DD') AS gun, " +
           "COALESCE(SUM(CASE WHEN h.tur = 'TAHSILAT' THEN h.tutar ELSE 0 END), 0) AS gelir, " +
           "COALESCE(SUM(CASE WHEN h.tur = 'ODEME' THEN h.tutar ELSE 0 END), 0) AS gider " +
           "FROM cari.hareket h WHERE h.hareket_tarihi >= :baslangic AND h.sirket_id = :sirketId AND h.iptal = false " +
           "GROUP BY gun ORDER BY gun", nativeQuery = true)
    List<Object[]> gunlukNakitAkisi(@Param("baslangic") LocalDate baslangic, @Param("sirketId") Long sirketId);

    @EntityGraph(attributePaths = {"cariHesap"})
    List<Hareket> findBySirketIdOrderByHareketTarihiDescOlusturmaTarihiDesc(Long sirketId, Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    List<Hareket> findByCariHesapIdOrderByHareketTarihiDesc(Long cariHesapId);

    /**
     * Faz 1.3: Tenant filtreli cari hareketleri (defense-in-depth). Çağıran sirketId
     * verir; sorgu katmanında da izolasyon sağlanır.
     */
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Hareket> findBySirketIdAndCariHesapIdOrderByHareketTarihiDesc(Long sirketId, Long cariHesapId);

    /** Cari 360: yalnızca tahsilat toplamı. */
    @Query("SELECT COALESCE(SUM(h.tutar), 0) FROM Hareket h " +
            "WHERE h.cariHesap.id = :cariId AND h.sirketId = :sirketId " +
            "AND h.tur = com.raspel.erp.entity.finans.Hareket.HareketTuru.TAHSILAT")
    BigDecimal cariTahsilatToplam(@Param("cariId") Long cariId, @Param("sirketId") Long sirketId);

    List<Hareket> findTop5BySirketIdAndCariHesapIdOrderByHareketTarihiDescIdDesc(Long sirketId, Long cariHesapId);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Hareket> findByCariHesapId(Long cariHesapId, Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Hareket> findBySirketIdAndTurOrderByHareketTarihiDescOlusturmaTarihiDesc(
            Long sirketId, Hareket.HareketTuru tur, Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Hareket> findBySirketIdOrderByHareketTarihiDesc(Long sirketId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"cariHesap"})
    List<Hareket> findAll();

    long countByCariHesapId(Long cariHesapId);

    long countByFaturaId(Long faturaId);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Hareket> findBySirketIdAndHareketTarihiBetween(Long sirketId, LocalDate baslangic, LocalDate bitis, Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    Page<Hareket> findBySirketIdAndCariHesapIdAndHareketTarihiBetween(Long sirketId, Long cariHesapId, LocalDate baslangic, LocalDate bitis, Pageable pageable);

    @EntityGraph(attributePaths = {"cariHesap"})
    List<Hareket> findByCariHesapIdAndHareketTarihiBetweenOrderByHareketTarihiAsc(Long cariHesapId, LocalDate baslangic, LocalDate bitis);

    @EntityGraph(attributePaths = {"cariHesap"})
    List<Hareket> findBySirketIdAndHareketTarihiBetweenOrderByHareketTarihiAsc(Long sirketId, LocalDate baslangic, LocalDate bitis);

    @EntityGraph(attributePaths = {"cariHesap"})
    List<Hareket> findBySirketIdAndPosTerminaliIdOrderByHareketTarihiDesc(Long sirketId, Long posTerminaliId);

    // Churn analizi icin cari bazli ozet (tam tabloyu belleğe yuklemeden).
    @Query("SELECT new map(h.cariHesap.id as cariId, MAX(h.hareketTarihi) as sonTarih, COUNT(h) as adet) " +
            "FROM Hareket h WHERE h.sirketId = :sirketId AND h.cariHesap IS NOT NULL GROUP BY h.cariHesap.id")
    List<Map<String, Object>> cariIslemOzeti(@Param("sirketId") Long sirketId);

    // Anomali: ayni cari + ayni tutar + ayni tur + ayni gun + ayni fatura.
    // Farkli faturalara bagli ayni tutarli tahsilatlar mukerrer sayilmaz.
    @Query("SELECT new map(h.cariHesap.id as cariId, h.cariHesap.ad as cariAd, h.tutar as tutar, " +
            "h.tur as tur, h.hareketTarihi as tarih, h.faturaId as faturaId, COUNT(h) as adet, MIN(h.id) as ilkId) " +
            "FROM Hareket h WHERE h.sirketId = :sirketId AND h.cariHesap IS NOT NULL AND h.tutar IS NOT NULL " +
            "GROUP BY h.cariHesap.id, h.cariHesap.ad, h.tutar, h.tur, h.hareketTarihi, h.faturaId HAVING COUNT(h) > 1")
    List<Map<String, Object>> mukerrerHareketGruplari(@Param("sirketId") Long sirketId);

    /**
     * Tahsilat işlemine bağlı (iptal edilmemiş) hareket id'leri. İptal akışında
     * her satır için {@code HareketService.hareketIptal} çağrılır.
     */
    @Query("SELECT h.id FROM Hareket h WHERE h.tahsilatIslemId = :islemId ORDER BY h.id")
    List<Long> findIdByTahsilatIslemId(@Param("islemId") Long islemId);

    /**
     * Tahsilat işlemlerinin dağıtım satırları. {@code @SQLRestriction("iptal = false")}
     * iptal edilmiş hareketleri gizlediği için native sorgu kullanılır; geçmişte
     * iptal edilen işlemlerin orijinal dağıtımları salt-okunur gösterilebilmelidir.
     *
     * <p>Dönen kolonlar: islem_id, hareket_id, fatura_id, fatura_numarasi,
     * tutar, aciklama, iptal.
     */
    @Query(value = "SELECT h.tahsilat_islem_id, h.id, h.fatura_id, f.fatura_numarasi, " +
                   "h.tutar, h.aciklama, h.iptal " +
                   "FROM cari.hareket h " +
                   "LEFT JOIN fatura.fatura f ON f.id = h.fatura_id " +
                   "WHERE h.tahsilat_islem_id IN (:islemIds) " +
                   "ORDER BY h.tahsilat_islem_id, h.id", nativeQuery = true)
    List<Object[]> tahsilatDagilimlariniGetir(@Param("islemIds") java.util.Collection<Long> islemIds);
}
