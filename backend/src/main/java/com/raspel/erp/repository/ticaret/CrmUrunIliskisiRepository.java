package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmUrunIliskisi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface CrmUrunIliskisiRepository extends JpaRepository<CrmUrunIliskisi, Long> {
    List<CrmUrunIliskisi> findBySirketIdAndUrunAIdInOrderByBirlikteAdetDesc(
            Long sirketId, Collection<Long> urunAIdleri);

    /** Musterinin aldigi urunlerin A veya B tarafinda yer aldigi tum birliktelikler. */
    @Query("SELECT i FROM CrmUrunIliskisi i WHERE i.sirketId = :sirketId " +
            "AND (i.urunAId IN :urunIdleri OR i.urunBId IN :urunIdleri) " +
            "ORDER BY i.birlikteAdet DESC")
    List<CrmUrunIliskisi> iliskileriGetir(@Param("sirketId") Long sirketId,
                                          @Param("urunIdleri") Collection<Long> urunIdleri);

    List<CrmUrunIliskisi> findBySirketIdOrderByBirlikteAdetDesc(Long sirketId);

    void deleteBySirketId(Long sirketId);
}
