package com.raspel.erp.repository.performans;

import com.raspel.erp.entity.performans.Degerlendirme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DegerlendirmeRepository extends JpaRepository<Degerlendirme, Long> {

    Optional<Degerlendirme> findByIdAndSirketId(Long id, Long sirketId);

    Optional<Degerlendirme> findByDonemIdAndPersonelIdAndSirketId(Long donemId, Long personelId, Long sirketId);

    List<Degerlendirme> findByDonemIdAndSirketIdOrderByIdAsc(Long donemId, Long sirketId);

    List<Degerlendirme> findBySirketIdAndDurum(Long sirketId, String durum);

    boolean existsByDonemIdAndSirketId(Long donemId, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countByDonemIdAndSirketId(Long donemId, Long sirketId);

    long countByDonemIdAndSirketIdAndDurum(Long donemId, Long sirketId, String durum);
}
