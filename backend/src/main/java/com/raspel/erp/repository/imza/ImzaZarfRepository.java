package com.raspel.erp.repository.imza;

import com.raspel.erp.entity.imza.ImzaZarf;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ImzaZarfRepository extends JpaRepository<ImzaZarf, Long>, JpaSpecificationExecutor<ImzaZarf> {
    Optional<ImzaZarf> findByIdAndSirketId(Long id, Long sirketId);
    long countBySirketId(Long sirketId);
    long countBySirketIdAndDurum(Long sirketId, String durum);
}
