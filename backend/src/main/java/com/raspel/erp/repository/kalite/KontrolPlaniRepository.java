package com.raspel.erp.repository.kalite;

import com.raspel.erp.entity.kalite.KontrolPlani;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KontrolPlaniRepository extends JpaRepository<KontrolPlani, Long>, JpaSpecificationExecutor<KontrolPlani> {

    Optional<KontrolPlani> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySirketIdAndPlanNo(Long sirketId, String planNo);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT p.planNo FROM KontrolPlani p WHERE p.sirketId = :sirketId AND p.planNo LIKE CONCAT(:prefix, '%')")
    List<String> findPlanNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
