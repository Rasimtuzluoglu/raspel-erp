package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.AnomaliKuralAyar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AnomaliKuralAyarRepository extends JpaRepository<AnomaliKuralAyar, Long> {
    Optional<AnomaliKuralAyar> findBySirketId(Long sirketId);
}
