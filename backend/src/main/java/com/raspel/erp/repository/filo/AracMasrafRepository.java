package com.raspel.erp.repository.filo;

import com.raspel.erp.entity.filo.AracMasraf;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AracMasrafRepository extends JpaRepository<AracMasraf, Long>, JpaSpecificationExecutor<AracMasraf> {

    Optional<AracMasraf> findByIdAndSirketId(Long id, Long sirketId);

    List<AracMasraf> findByAracIdAndSirketIdOrderByTarihDescIdDesc(Long aracId, Long sirketId);

    List<AracMasraf> findBySirketId(Long sirketId);

    boolean existsByAracIdAndSirketId(Long aracId, Long sirketId);
}
