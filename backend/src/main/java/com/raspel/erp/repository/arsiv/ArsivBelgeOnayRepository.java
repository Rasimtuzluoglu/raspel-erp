package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivBelgeOnay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivBelgeOnayRepository extends JpaRepository<ArsivBelgeOnay, Long> {
    List<ArsivBelgeOnay> findBySirketIdAndBelgeIdOrderByAdimNoAscIdAsc(Long sirketId, Long belgeId);
    List<ArsivBelgeOnay> findBySirketIdAndOnaylayiciKullaniciIdAndDurumOrderByIdAsc(Long sirketId, Long onaylayiciKullaniciId, String durum);
    List<ArsivBelgeOnay> findBySirketIdAndDurumOrderByTalepTarihiDescIdDesc(Long sirketId, String durum);
    Optional<ArsivBelgeOnay> findByIdAndSirketId(Long id, Long sirketId);
    void deleteByBelgeId(Long belgeId);
}
