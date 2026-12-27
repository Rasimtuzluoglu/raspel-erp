package com.raspel.erp.repository.bilgi;

import com.raspel.erp.entity.bilgi.Makale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MakaleRepository extends JpaRepository<Makale, Long>, JpaSpecificationExecutor<Makale> {
    Optional<Makale> findByIdAndSirketId(Long id, Long sirketId);
}
