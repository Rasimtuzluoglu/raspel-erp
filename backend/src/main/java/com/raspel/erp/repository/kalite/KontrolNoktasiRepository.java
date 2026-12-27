package com.raspel.erp.repository.kalite;

import com.raspel.erp.entity.kalite.KontrolNoktasi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface KontrolNoktasiRepository extends JpaRepository<KontrolNoktasi, Long> {

    List<KontrolNoktasi> findByPlanIdOrderBySiraAscIdAsc(Long planId);

    List<KontrolNoktasi> findByPlanIdAndSirketIdOrderBySiraAscIdAsc(Long planId, Long sirketId);

    Optional<KontrolNoktasi> findByIdAndPlanIdAndSirketId(Long id, Long planId, Long sirketId);

    List<KontrolNoktasi> findByPlanIdIn(Collection<Long> planIds);

    long countByPlanId(Long planId);

    long countByPlanIdAndAktifTrue(Long planId);
}
