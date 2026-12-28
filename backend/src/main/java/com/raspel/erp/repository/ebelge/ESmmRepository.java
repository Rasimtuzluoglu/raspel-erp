package com.raspel.erp.repository.ebelge;

import com.raspel.erp.entity.ebelge.ESmm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ESmmRepository extends JpaRepository<ESmm, Long>, JpaSpecificationExecutor<ESmm> {

    Optional<ESmm> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT COALESCE(SUM(e.tahsilEdilecek), 0) FROM ESmm e " +
            "WHERE e.sirketId = :sirketId AND (e.durum IS NULL OR e.durum <> 'IPTAL')")
    BigDecimal toplamTahsilEdilecek(@Param("sirketId") Long sirketId);

    @Query("SELECT e.smmNo FROM ESmm e WHERE e.sirketId = :sirketId AND e.smmNo LIKE CONCAT(:prefix, '%')")
    List<String> findSmmNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
