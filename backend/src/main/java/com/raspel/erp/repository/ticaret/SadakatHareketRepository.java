package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.SadakatHareket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface SadakatHareketRepository extends JpaRepository<SadakatHareket, Long> {

    Page<SadakatHareket> findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDescIdDesc(
            Long sirketId, Long cariHesapId, Pageable pageable);

    Page<SadakatHareket> findBySirketIdAndCariHesapIdAndOlusturmaTarihiBetweenOrderByOlusturmaTarihiDescIdDesc(
            Long sirketId, Long cariHesapId, LocalDateTime bas, LocalDateTime bit, Pageable pageable);

    @Query("SELECT COALESCE(SUM(CASE WHEN h.puan > 0 THEN h.puan ELSE 0 END), 0), " +
            "COALESCE(SUM(CASE WHEN h.puan < 0 THEN -h.puan ELSE 0 END), 0), COUNT(h) " +
            "FROM SadakatHareket h WHERE h.sirketId = :sirketId AND h.cariHesapId = :cariHesapId")
    Object[] ozet(@Param("sirketId") Long sirketId, @Param("cariHesapId") Long cariHesapId);
}
