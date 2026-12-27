package com.raspel.erp.repository.kalite;

import com.raspel.erp.entity.kalite.KontrolKaydi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface KontrolKaydiRepository extends JpaRepository<KontrolKaydi, Long>, JpaSpecificationExecutor<KontrolKaydi> {

    Optional<KontrolKaydi> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsByPlanId(Long planId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndSonuc(Long sirketId, String sonuc);

    long countByPlanId(Long planId);
}
