package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.PosAyar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PosAyarRepository extends JpaRepository<PosAyar, Long> {
}
