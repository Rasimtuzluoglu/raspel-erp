package com.raspel.erp.repository.pazarlama;

import com.raspel.erp.entity.pazarlama.Sablon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SablonRepository extends JpaRepository<Sablon, Long> {
    List<Sablon> findBySirketIdOrderByIdDesc(Long sirketId);
    List<Sablon> findBySirketIdAndTurOrderByIdDesc(Long sirketId, String tur);
    Optional<Sablon> findByIdAndSirketId(Long id, Long sirketId);
}
