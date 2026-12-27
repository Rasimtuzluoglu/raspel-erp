package com.raspel.erp.repository.destek;

import com.raspel.erp.entity.destek.Talep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TalepRepository extends JpaRepository<Talep, Long>, JpaSpecificationExecutor<Talep> {
    Optional<Talep> findByIdAndSirketId(Long id, Long sirketId);
    Optional<Talep> findByPortalToken(String portalToken);
    List<Talep> findBySirketIdAndDurumIn(Long sirketId, Collection<String> durumlar);

    @Query("SELECT t.talepNo FROM Talep t WHERE t.sirketId = :sirketId AND t.talepNo LIKE CONCAT(:prefix, '%')")
    List<String> findTalepNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
