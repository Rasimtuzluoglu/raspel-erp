package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.AiKullanim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Repository
public interface AiKullanimRepository extends JpaRepository<AiKullanim, Long> {

    long countBySirketIdAndOlusturmaTarihiGreaterThanEqual(Long sirketId, LocalDateTime bas);

    @Query("SELECT COALESCE(SUM(a.maliyetTahmini), 0) FROM AiKullanim a " +
            "WHERE a.sirketId = :sirketId AND a.olusturmaTarihi >= :bas")
    BigDecimal toplamMaliyet(@Param("sirketId") Long sirketId, @Param("bas") LocalDateTime bas);

    @Query("SELECT MAX(a.olusturmaTarihi) FROM AiKullanim a WHERE a.sirketId = :sirketId")
    LocalDateTime sonKullanim(@Param("sirketId") Long sirketId);
}
