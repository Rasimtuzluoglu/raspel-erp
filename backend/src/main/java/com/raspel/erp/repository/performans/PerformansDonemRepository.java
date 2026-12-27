package com.raspel.erp.repository.performans;

import com.raspel.erp.entity.performans.PerformansDonem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerformansDonemRepository extends JpaRepository<PerformansDonem, Long>, JpaSpecificationExecutor<PerformansDonem> {

    Optional<PerformansDonem> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySablonIdAndSirketId(Long sablonId, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countBySablonIdAndSirketId(Long sablonId, Long sirketId);

    @Query("SELECT d.donemNo FROM PerformansDonem d WHERE d.sirketId = :sirketId AND d.donemNo LIKE CONCAT(:prefix, '%')")
    List<String> findDonemNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
