package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeHatirlatma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ArsivBelgeHatirlatmaRepository extends JpaRepository<ArsivBelgeHatirlatma, Long> {
    boolean existsByBelgeIdAndTurAndGunOnceAndHedefTarih(Long belgeId, String tur, Integer gunOnce, java.time.LocalDate hedefTarih);
    void deleteByBelgeId(Long belgeId);
}
