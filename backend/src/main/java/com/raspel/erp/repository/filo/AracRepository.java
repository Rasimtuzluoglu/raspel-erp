package com.raspel.erp.repository.filo;

import com.raspel.erp.entity.filo.Arac;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AracRepository extends JpaRepository<Arac, Long>, JpaSpecificationExecutor<Arac> {

    Optional<Arac> findByIdAndSirketId(Long id, Long sirketId);

    List<Arac> findBySirketIdOrderByPlakaAscIdAsc(Long sirketId);

    boolean existsBySirketIdAndPlaka(Long sirketId, String plaka);

    boolean existsBySirketIdAndPlakaAndIdNot(Long sirketId, String plaka, Long id);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);
}
