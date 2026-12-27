package com.raspel.erp.repository.otomasyon;

import com.raspel.erp.entity.otomasyon.OtomasyonKuralCalisma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OtomasyonKuralCalismaRepository extends JpaRepository<OtomasyonKuralCalisma, Long>, JpaSpecificationExecutor<OtomasyonKuralCalisma> {

    Optional<OtomasyonKuralCalisma> findByIdAndSirketId(Long id, Long sirketId);

    Optional<OtomasyonKuralCalisma> findByIdempotencyKey(String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);

    boolean existsBySirketIdAndKuralId(Long sirketId, Long kuralId);

    List<OtomasyonKuralCalisma> findByOlayIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(Long olayId, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countBySirketIdAndOlusturmaTarihiAfter(Long sirketId, LocalDateTime tarih);
}

