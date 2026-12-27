package com.raspel.erp.repository.performans;

import com.raspel.erp.entity.performans.PerformansSablon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PerformansSablonRepository extends JpaRepository<PerformansSablon, Long>, JpaSpecificationExecutor<PerformansSablon> {

    Optional<PerformansSablon> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySirketIdAndAd(Long sirketId, String ad);

    boolean existsBySirketIdAndAdAndIdNot(Long sirketId, String ad, Long id);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);
}
