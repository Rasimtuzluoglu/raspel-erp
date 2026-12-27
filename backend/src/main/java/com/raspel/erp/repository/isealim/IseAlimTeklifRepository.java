package com.raspel.erp.repository.isealim;

import com.raspel.erp.entity.isealim.Teklif;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IseAlimTeklifRepository extends JpaRepository<Teklif, Long> {

    Optional<Teklif> findByIdAndSirketId(Long id, Long sirketId);

    Optional<Teklif> findByBasvuruIdAndSirketId(Long basvuruId, Long sirketId);

    List<Teklif> findByBasvuruIdInAndSirketId(List<Long> basvuruIdler, Long sirketId);

    boolean existsByBasvuruIdAndSirketId(Long basvuruId, Long sirketId);

    void deleteByBasvuruIdAndSirketId(Long basvuruId, Long sirketId);

    long countBySirketId(Long sirketId);
}
