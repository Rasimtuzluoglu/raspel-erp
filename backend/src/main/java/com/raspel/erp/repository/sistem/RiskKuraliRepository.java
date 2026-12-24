package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.RiskKurali;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RiskKuraliRepository extends JpaRepository<RiskKurali, Long> {
    List<RiskKurali> findBySirketIdOrderByKodAsc(Long sirketId);
    Optional<RiskKurali> findBySirketIdAndKod(Long sirketId, String kod);
    Optional<RiskKurali> findByIdAndSirketId(Long id, Long sirketId);
}
