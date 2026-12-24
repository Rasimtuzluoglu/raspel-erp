package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeNot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivBelgeNotRepository extends JpaRepository<ArsivBelgeNot, Long> {
    List<ArsivBelgeNot> findBySirketIdAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, Long belgeId);
    Optional<ArsivBelgeNot> findByIdAndSirketId(Long id, Long sirketId);
    void deleteByBelgeId(Long belgeId);
}
