package com.raspel.erp.repository.sube;

import com.raspel.erp.entity.sube.DepoLokasyon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepoLokasyonRepository extends JpaRepository<DepoLokasyon, Long> {
    List<DepoLokasyon> findBySirketIdOrderByDepoIdAscKodAsc(Long sirketId);
    List<DepoLokasyon> findBySirketIdAndDepoIdOrderByKodAsc(Long sirketId, Long depoId);
    Optional<DepoLokasyon> findByIdAndSirketId(Long id, Long sirketId);
    Optional<DepoLokasyon> findFirstBySirketIdAndBarkod(Long sirketId, String barkod);
    Optional<DepoLokasyon> findBySirketIdAndDepoIdAndKod(Long sirketId, Long depoId, String kod);
    List<DepoLokasyon> findBySirketIdAndAktifTrueOrderByKodAsc(Long sirketId);
}
