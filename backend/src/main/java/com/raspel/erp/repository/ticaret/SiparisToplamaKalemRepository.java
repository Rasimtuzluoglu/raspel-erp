package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.SiparisToplamaKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SiparisToplamaKalemRepository extends JpaRepository<SiparisToplamaKalem, Long> {
    List<SiparisToplamaKalem> findByToplamaIdOrderByIdAsc(Long toplamaId);
    Optional<SiparisToplamaKalem> findByIdAndToplamaId(Long id, Long toplamaId);
}
