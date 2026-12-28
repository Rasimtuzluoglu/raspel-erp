package com.raspel.erp.repository.ebelge;

import com.raspel.erp.entity.ebelge.EDefter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EDefterRepository extends JpaRepository<EDefter, Long>, JpaSpecificationExecutor<EDefter> {

    Optional<EDefter> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySirketIdAndDonemYilAndDonemAyAndDefterTuru(Long sirketId, Integer donemYil,
                                                              Integer donemAy, String defterTuru);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT d.defterNo FROM EDefter d WHERE d.sirketId = :sirketId AND d.defterNo LIKE CONCAT(:prefix, '%')")
    List<String> findDefterNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
