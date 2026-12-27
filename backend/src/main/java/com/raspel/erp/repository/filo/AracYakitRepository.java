package com.raspel.erp.repository.filo;

import com.raspel.erp.entity.filo.AracYakit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AracYakitRepository extends JpaRepository<AracYakit, Long>, JpaSpecificationExecutor<AracYakit> {

    Optional<AracYakit> findByIdAndSirketId(Long id, Long sirketId);

    List<AracYakit> findByAracIdAndSirketIdOrderByTarihDescIdDesc(Long aracId, Long sirketId);

    List<AracYakit> findBySirketId(Long sirketId);

    boolean existsByAracIdAndSirketId(Long aracId, Long sirketId);
}
