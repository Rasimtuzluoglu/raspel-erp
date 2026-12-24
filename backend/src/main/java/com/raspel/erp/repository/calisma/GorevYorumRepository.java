package com.raspel.erp.repository.calisma;

import com.raspel.erp.entity.calisma.GorevYorum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GorevYorumRepository extends JpaRepository<GorevYorum, Long> {
    List<GorevYorum> findBySirketIdAndGorevIdOrderByOlusturmaTarihiAscIdAsc(Long sirketId, Long gorevId);
    Optional<GorevYorum> findByIdAndSirketId(Long id, Long sirketId);
    void deleteBySirketIdAndGorevId(Long sirketId, Long gorevId);
}
