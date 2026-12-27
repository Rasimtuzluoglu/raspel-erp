package com.raspel.erp.repository.destek;

import com.raspel.erp.entity.destek.SlaPolitika;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SlaPolitikaRepository extends JpaRepository<SlaPolitika, Long> {
    List<SlaPolitika> findBySirketIdOrderByIdAsc(Long sirketId);
    Optional<SlaPolitika> findBySirketIdAndOncelik(Long sirketId, String oncelik);
    Optional<SlaPolitika> findByIdAndSirketId(Long id, Long sirketId);
}
