package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.VeriDegisikligi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface VeriDegisikligiRepository extends JpaRepository<VeriDegisikligi, Long>, JpaSpecificationExecutor<VeriDegisikligi> {
    List<VeriDegisikligi> findBySirketIdAndCorrelationIdOrderByOlusturmaTarihiAscIdAsc(Long sirketId, String correlationId);
    List<VeriDegisikligi> findBySirketIdAndVarlikTuruAndVarlikIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, String varlikTuru, String varlikId);
    List<VeriDegisikligi> findBySirketIdAndOlusturmaTarihiAfterOrderByOlusturmaTarihiDescIdDesc(Long sirketId, LocalDateTime tarih);
    long deleteByOlusturmaTarihiBefore(LocalDateTime tarih);
}
