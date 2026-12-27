package com.raspel.erp.repository.kalite;

import com.raspel.erp.entity.kalite.Ncr;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface NcrRepository extends JpaRepository<Ncr, Long>, JpaSpecificationExecutor<Ncr> {

    Optional<Ncr> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurumIn(Long sirketId, Collection<String> durumlar);

    @Query("SELECT n.ncrNo FROM Ncr n WHERE n.sirketId = :sirketId AND n.ncrNo LIKE CONCAT(:prefix, '%')")
    List<String> findNcrNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
