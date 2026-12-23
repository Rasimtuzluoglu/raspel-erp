package com.raspel.erp.repository.sube;

import com.raspel.erp.entity.sube.DepoLokasyonStok;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepoLokasyonStokRepository extends JpaRepository<DepoLokasyonStok, Long> {
    Optional<DepoLokasyonStok> findByLokasyonIdAndStokId(Long lokasyonId, Long stokId);
    List<DepoLokasyonStok> findBySirketIdOrderByLokasyonIdAscStokIdAsc(Long sirketId);
    List<DepoLokasyonStok> findByLokasyonIdOrderByStokIdAsc(Long lokasyonId);
    List<DepoLokasyonStok> findBySirketIdAndStokIdOrderByMiktarDesc(Long sirketId, Long stokId);

    @Modifying
    @Query("DELETE FROM DepoLokasyonStok s WHERE s.lokasyonId = :lokasyonId")
    void deleteByLokasyonId(@Param("lokasyonId") Long lokasyonId);
}
