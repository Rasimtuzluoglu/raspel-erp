package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeBaglanti;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivBelgeBaglantiRepository extends JpaRepository<ArsivBelgeBaglanti, Long> {
    List<ArsivBelgeBaglanti> findBySirketIdAndBelgeIdOrderByIdAsc(Long sirketId, Long belgeId);
    Optional<ArsivBelgeBaglanti> findByIdAndSirketId(Long id, Long sirketId);
    List<ArsivBelgeBaglanti> findBySirketIdAndVarlikTuruAndVarlikIdInAndDurum(
            Long sirketId, String varlikTuru, Collection<Long> varlikIds, String durum);
    boolean existsByBelgeIdAndVarlikTuruAndVarlikId(Long belgeId, String varlikTuru, Long varlikId);
    void deleteByBelgeId(Long belgeId);
}
