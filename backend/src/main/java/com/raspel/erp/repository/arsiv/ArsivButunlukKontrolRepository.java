package com.raspel.erp.repository.arsiv;

import com.raspel.erp.entity.arsiv.ArsivButunlukKontrol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArsivButunlukKontrolRepository extends JpaRepository<ArsivButunlukKontrol, Long> {
    List<ArsivButunlukKontrol> findTop20BySirketIdAndBelgeIdOrderByKontrolTarihiDescIdDesc(Long sirketId, Long belgeId);
    Optional<ArsivButunlukKontrol> findFirstBySirketIdAndBelgeIdOrderByKontrolTarihiDescIdDesc(Long sirketId, Long belgeId);
    List<ArsivButunlukKontrol> findTop50BySirketIdAndDurumOrderByKontrolTarihiDescIdDesc(Long sirketId, String durum);
    void deleteByBelgeId(Long belgeId);
}
