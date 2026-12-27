package com.raspel.erp.repository.servis;

import com.raspel.erp.entity.servis.IsEmri;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface IsEmriRepository extends JpaRepository<IsEmri, Long>, JpaSpecificationExecutor<IsEmri> {

    Optional<IsEmri> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countBySirketIdAndDurumNotIn(Long sirketId, Collection<String> durumlar);

    @Query("SELECT COUNT(i) FROM IsEmri i WHERE i.sirketId = :sirketId "
            + "AND i.durum NOT IN :kapali AND i.slaHedef IS NOT NULL AND i.slaHedef < :now")
    long countGecikmis(@Param("sirketId") Long sirketId,
                       @Param("kapali") Collection<String> kapali,
                       @Param("now") LocalDateTime now);

    @Query("SELECT COUNT(i) FROM IsEmri i WHERE i.sirketId = :sirketId "
            + "AND i.randevuBaslangic >= :bas AND i.randevuBaslangic < :bit")
    long countRandevuAralik(@Param("sirketId") Long sirketId,
                            @Param("bas") LocalDateTime bas,
                            @Param("bit") LocalDateTime bit);

    @Query("SELECT i.isEmriNo FROM IsEmri i WHERE i.sirketId = :sirketId AND i.isEmriNo LIKE CONCAT(:prefix, '%')")
    List<String> findIsEmriNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
