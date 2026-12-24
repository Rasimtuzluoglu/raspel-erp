package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeMetin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivBelgeMetinRepository extends JpaRepository<ArsivBelgeMetin, Long> {
    List<ArsivBelgeMetin> findBySirketId(Long sirketId);
    Optional<ArsivBelgeMetin> findBySurumId(Long surumId);
    void deleteByBelgeId(Long belgeId);
}
