package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeIndirme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ArsivBelgeIndirmeRepository extends JpaRepository<ArsivBelgeIndirme, Long> {
    List<ArsivBelgeIndirme> findTop50BySirketIdAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, Long belgeId);
    void deleteByBelgeId(Long belgeId);
}
