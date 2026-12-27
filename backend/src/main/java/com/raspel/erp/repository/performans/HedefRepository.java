package com.raspel.erp.repository.performans;

import com.raspel.erp.entity.performans.Hedef;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HedefRepository extends JpaRepository<Hedef, Long>, JpaSpecificationExecutor<Hedef> {

    Optional<Hedef> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);
}
