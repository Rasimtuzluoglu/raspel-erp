package com.raspel.erp.repository.destek;

import com.raspel.erp.entity.destek.HazirYanit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HazirYanitRepository extends JpaRepository<HazirYanit, Long> {
    List<HazirYanit> findBySirketIdOrderByIdAsc(Long sirketId);
    Optional<HazirYanit> findByIdAndSirketId(Long id, Long sirketId);
}
