package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivKlasor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivKlasorRepository extends JpaRepository<ArsivKlasor, Long> {
    List<ArsivKlasor> findBySirketIdOrderByAdAsc(Long sirketId);
    Optional<ArsivKlasor> findByIdAndSirketId(Long id, Long sirketId);
    Optional<ArsivKlasor> findFirstBySirketIdAndSistemKlasoruTrueAndAd(Long sirketId, String ad);
    boolean existsBySirketIdAndUstKlasorIdAndAdIgnoreCase(Long sirketId, Long ustKlasorId, String ad);
}
