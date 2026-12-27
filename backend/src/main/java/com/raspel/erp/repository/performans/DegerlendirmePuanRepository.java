package com.raspel.erp.repository.performans;

import com.raspel.erp.entity.performans.DegerlendirmePuan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DegerlendirmePuanRepository extends JpaRepository<DegerlendirmePuan, Long> {

    List<DegerlendirmePuan> findByDegerlendirmeIdAndSirketId(Long degerlendirmeId, Long sirketId);

    Optional<DegerlendirmePuan> findByDegerlendirmeIdAndKriterIdAndSirketId(Long degerlendirmeId, Long kriterId, Long sirketId);

    boolean existsByKriterId(Long kriterId);

    boolean existsByKriterIdAndPuanIsNotNull(Long kriterId);

    void deleteByDegerlendirmeIdAndSirketId(Long degerlendirmeId, Long sirketId);
}
