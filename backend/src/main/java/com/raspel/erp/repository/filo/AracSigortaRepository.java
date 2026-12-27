package com.raspel.erp.repository.filo;

import com.raspel.erp.entity.filo.AracSigorta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AracSigortaRepository extends JpaRepository<AracSigorta, Long>, JpaSpecificationExecutor<AracSigorta> {

    Optional<AracSigorta> findByIdAndSirketId(Long id, Long sirketId);

    List<AracSigorta> findByAracIdAndSirketIdOrderByBitisTarihiDescIdDesc(Long aracId, Long sirketId);

    boolean existsByAracIdAndSirketId(Long aracId, Long sirketId);
}
