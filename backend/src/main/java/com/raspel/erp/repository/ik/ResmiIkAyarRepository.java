package com.raspel.erp.repository.ik;

import com.raspel.erp.entity.ik.ResmiIkAyar;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResmiIkAyarRepository extends JpaRepository<ResmiIkAyar, Long> {
    Optional<ResmiIkAyar> findBySirketId(Long sirketId);
}
