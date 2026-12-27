package com.raspel.erp.repository.pazarlama;

import com.raspel.erp.entity.pazarlama.Otomasyon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OtomasyonRepository extends JpaRepository<Otomasyon, Long> {
    List<Otomasyon> findBySirketIdOrderByIdDesc(Long sirketId);
    List<Otomasyon> findBySirketIdAndAktifTrue(Long sirketId);
    Optional<Otomasyon> findByIdAndSirketId(Long id, Long sirketId);
    boolean existsBySirketIdAndSablonId(Long sirketId, Long sablonId);
    long countBySirketIdAndSablonId(Long sirketId, Long sablonId);
}
