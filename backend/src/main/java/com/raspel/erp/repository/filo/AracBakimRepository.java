package com.raspel.erp.repository.filo;

import com.raspel.erp.entity.filo.AracBakim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AracBakimRepository extends JpaRepository<AracBakim, Long>, JpaSpecificationExecutor<AracBakim> {

    Optional<AracBakim> findByIdAndSirketId(Long id, Long sirketId);

    List<AracBakim> findByAracIdAndSirketIdOrderByTarihDescIdDesc(Long aracId, Long sirketId);

    List<AracBakim> findBySirketId(Long sirketId);

    boolean existsByAracIdAndSirketId(Long aracId, Long sirketId);
}
