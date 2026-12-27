package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.SatinalmaSiparis;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SatinalmaSiparisRepository extends JpaRepository<SatinalmaSiparis, Long> {
    Page<SatinalmaSiparis> findBySirketIdOrderByTarihDesc(Long sirketId, Pageable pageable);
    List<SatinalmaSiparis> findByCariHesapId(Long cariHesapId);

    List<SatinalmaSiparis> findBySirketIdAndDurumIn(Long sirketId, java.util.Collection<String> durumlar);

    long countByCariHesapId(Long cariHesapId);

    /** Seri numarasi uretimi icin mevcut satinalma siparis numaralari. */
    @Query("SELECT s.siparisNo FROM SatinalmaSiparis s " +
            "WHERE s.sirketId = :sirketId AND s.siparisNo LIKE CONCAT(:prefix, '%')")
    List<String> findSiparisNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);

    List<SatinalmaSiparis> findBySirketId(Long sirketId);

    List<SatinalmaSiparis> findBySirketIdAndDurumNotOrderByTarihDescIdDesc(Long sirketId, String durum);
}