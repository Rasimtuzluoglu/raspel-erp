package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeEtiket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ArsivBelgeEtiketRepository extends JpaRepository<ArsivBelgeEtiket, Long> {
    List<ArsivBelgeEtiket> findByBelgeId(Long belgeId);
    List<ArsivBelgeEtiket> findByBelgeIdIn(Collection<Long> belgeIds);
    void deleteByBelgeId(Long belgeId);
    void deleteByBelgeIdAndEtiketId(Long belgeId, Long etiketId);
}
