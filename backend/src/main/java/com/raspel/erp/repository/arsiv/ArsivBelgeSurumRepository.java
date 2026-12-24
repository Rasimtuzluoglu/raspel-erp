package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeSurum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivBelgeSurumRepository extends JpaRepository<ArsivBelgeSurum, Long> {
    List<ArsivBelgeSurum> findBySirketIdAndBelgeIdOrderBySurumNoDesc(Long sirketId, Long belgeId);
    Optional<ArsivBelgeSurum> findByIdAndSirketId(Long id, Long sirketId);
    Optional<ArsivBelgeSurum> findFirstBySirketIdAndBelgeIdOrderBySurumNoDesc(Long sirketId, Long belgeId);
    long countByBelgeId(Long belgeId);
    void deleteByBelgeId(Long belgeId);
}
