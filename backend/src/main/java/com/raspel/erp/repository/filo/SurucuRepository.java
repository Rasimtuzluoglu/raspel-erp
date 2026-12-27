package com.raspel.erp.repository.filo;

import com.raspel.erp.entity.filo.Surucu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SurucuRepository extends JpaRepository<Surucu, Long>, JpaSpecificationExecutor<Surucu> {

    Optional<Surucu> findByIdAndSirketId(Long id, Long sirketId);

    List<Surucu> findByAracIdAndSirketIdOrderByAdAscIdAsc(Long aracId, Long sirketId);

    boolean existsByAracIdAndSirketId(Long aracId, Long sirketId);

    long countBySirketId(Long sirketId);
}
