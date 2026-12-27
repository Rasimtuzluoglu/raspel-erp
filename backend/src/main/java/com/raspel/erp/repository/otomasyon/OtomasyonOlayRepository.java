package com.raspel.erp.repository.otomasyon;

import com.raspel.erp.entity.otomasyon.OtomasyonOlay;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OtomasyonOlayRepository extends JpaRepository<OtomasyonOlay, Long>, JpaSpecificationExecutor<OtomasyonOlay> {

    Optional<OtomasyonOlay> findByIdAndSirketId(Long id, Long sirketId);

    Optional<OtomasyonOlay> findByIdempotencyKey(String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);

    List<OtomasyonOlay> findBySirketIdAndDurumOrderByOlusturmaTarihiAscIdAsc(Long sirketId, String durum, Pageable pageable);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);
}
