package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivEtiket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivEtiketRepository extends JpaRepository<ArsivEtiket, Long> {
    List<ArsivEtiket> findBySirketIdOrderByAdAsc(Long sirketId);
    Optional<ArsivEtiket> findByIdAndSirketId(Long id, Long sirketId);
    Optional<ArsivEtiket> findBySirketIdAndAdIgnoreCase(Long sirketId, String ad);
}
