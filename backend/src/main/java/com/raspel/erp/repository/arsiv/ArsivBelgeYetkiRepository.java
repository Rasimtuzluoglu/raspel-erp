package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeYetki;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivBelgeYetkiRepository extends JpaRepository<ArsivBelgeYetki, Long> {
    List<ArsivBelgeYetki> findBySirketIdAndHedefTurAndHedefId(Long sirketId, String hedefTur, Long hedefId);
    Optional<ArsivBelgeYetki> findByIdAndSirketId(Long id, Long sirketId);
    void deleteBySirketIdAndHedefTurAndHedefId(Long sirketId, String hedefTur, Long hedefId);
}
