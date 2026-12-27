package com.raspel.erp.repository.destek;

import com.raspel.erp.entity.destek.CanliOturum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface CanliOturumRepository extends JpaRepository<CanliOturum, Long>, JpaSpecificationExecutor<CanliOturum> {
    Optional<CanliOturum> findByIdAndSirketId(Long id, Long sirketId);
    Optional<CanliOturum> findByToken(String token);
}
