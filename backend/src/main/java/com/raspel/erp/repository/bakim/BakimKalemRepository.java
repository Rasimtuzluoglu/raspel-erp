package com.raspel.erp.repository.bakim;

import com.raspel.erp.entity.bakim.BakimKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BakimKalemRepository extends JpaRepository<BakimKalem, Long> {

    List<BakimKalem> findByEmirIdOrderByIdAsc(Long emirId);

    Optional<BakimKalem> findByIdAndEmirIdAndSirketId(Long id, Long emirId, Long sirketId);
}
