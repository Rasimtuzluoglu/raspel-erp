package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.SohbetSabitleme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SohbetSabitlemeRepository extends JpaRepository<SohbetSabitleme, Long> {
    List<SohbetSabitleme> findByOdaIdOrderByOlusturmaTarihiAscIdAsc(Long odaId);

    Optional<SohbetSabitleme> findByOdaIdAndMesajId(Long odaId, Long mesajId);

    long countByOdaId(Long odaId);

    void deleteByOdaId(Long odaId);

    void deleteByMesajId(Long mesajId);
}
