package com.raspel.erp.repository.pazarlama;

import com.raspel.erp.entity.pazarlama.Segment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SegmentRepository extends JpaRepository<Segment, Long> {
    List<Segment> findBySirketIdOrderByIdAsc(Long sirketId);
    Optional<Segment> findByIdAndSirketId(Long id, Long sirketId);
}
