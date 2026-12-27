package com.raspel.erp.repository.bilgi;

import com.raspel.erp.entity.bilgi.MakaleRevizyon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MakaleRevizyonRepository extends JpaRepository<MakaleRevizyon, Long> {
    List<MakaleRevizyon> findByMakaleIdOrderBySurumNoDescIdDesc(Long makaleId);
    Optional<MakaleRevizyon> findTopByMakaleIdOrderBySurumNoDescIdDesc(Long makaleId);
}
