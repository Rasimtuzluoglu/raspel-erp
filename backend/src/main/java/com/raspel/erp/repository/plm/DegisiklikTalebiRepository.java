package com.raspel.erp.repository.plm;

import com.raspel.erp.entity.plm.DegisiklikTalebi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DegisiklikTalebiRepository extends JpaRepository<DegisiklikTalebi, Long>, JpaSpecificationExecutor<DegisiklikTalebi> {

    Optional<DegisiklikTalebi> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT t.talepNo FROM DegisiklikTalebi t WHERE t.sirketId = :sirketId AND t.talepNo LIKE CONCAT(:prefix, '%')")
    List<String> findTalepNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
