package com.raspel.erp.repository.abonelik;

import com.raspel.erp.entity.abonelik.Plan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlanRepository extends JpaRepository<Plan, Long> {
    List<Plan> findBySirketIdOrderByIdAsc(Long sirketId);
    Optional<Plan> findByIdAndSirketId(Long id, Long sirketId);
    long countBySirketId(Long sirketId);
}
