package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.ErisimKaydi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface ErisimKaydiRepository extends JpaRepository<ErisimKaydi, Long>, JpaSpecificationExecutor<ErisimKaydi> {
    java.util.List<ErisimKaydi> findBySirketIdAndCorrelationIdOrderByTarihAscIdAsc(Long sirketId, String correlationId);
    long deleteByTarihBefore(LocalDateTime tarih);
}
