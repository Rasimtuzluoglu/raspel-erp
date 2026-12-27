package com.raspel.erp.repository.bakim;

import com.raspel.erp.entity.bakim.BakimEmri;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BakimEmriRepository extends JpaRepository<BakimEmri, Long>, JpaSpecificationExecutor<BakimEmri> {

    Optional<BakimEmri> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketIdAndDurumNotIn(Long sirketId, Collection<String> durumlar);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT COUNT(e) FROM BakimEmri e WHERE e.sirketId = :sirketId "
            + "AND e.durum NOT IN :kapali AND e.planlananTarih IS NOT NULL AND e.planlananTarih < :bugun")
    long countGecikmis(@Param("sirketId") Long sirketId,
                       @Param("kapali") Collection<String> kapali,
                       @Param("bugun") LocalDate bugun);

    @Query("SELECT COALESCE(SUM(e.maliyet), 0) FROM BakimEmri e WHERE e.sirketId = :sirketId AND e.durum = 'TAMAMLANDI'")
    BigDecimal toplamTamamlananMaliyet(@Param("sirketId") Long sirketId);

    boolean existsByEkipmanIdAndSirketIdAndDurumNotIn(Long ekipmanId, Long sirketId, Collection<String> durumlar);

    List<BakimEmri> findByEkipmanIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(Long ekipmanId, Long sirketId);

    @Query("SELECT e.emirNo FROM BakimEmri e WHERE e.sirketId = :sirketId AND e.emirNo LIKE CONCAT(:prefix, '%')")
    List<String> findEmirNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
