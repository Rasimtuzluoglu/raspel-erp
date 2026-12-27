package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeOcr;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ArsivBelgeOcrRepository extends JpaRepository<ArsivBelgeOcr, Long> {
    Optional<ArsivBelgeOcr> findBySirketIdAndBelgeId(Long sirketId, Long belgeId);
    Optional<ArsivBelgeOcr> findByBelgeId(Long belgeId);
    void deleteByBelgeId(Long belgeId);
}
