package com.raspel.erp.repository.abonelik;

import com.raspel.erp.entity.abonelik.AbonelikFatura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AbonelikFaturaRepository extends JpaRepository<AbonelikFatura, Long> {

    List<AbonelikFatura> findBySirketIdAndAbonelikIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, Long abonelikId);

    long countBySirketIdAndOlusturmaTarihiBetween(Long sirketId, LocalDateTime bas, LocalDateTime bit);

    @Query("SELECT COALESCE(SUM(f.tutar), 0) FROM AbonelikFatura f WHERE f.sirketId = :sirketId " +
            "AND f.durum = 'OLUSTURULDU' AND f.olusturmaTarihi >= :bas AND f.olusturmaTarihi < :bit")
    BigDecimal buAyTutar(@Param("sirketId") Long sirketId,
                         @Param("bas") LocalDateTime bas,
                         @Param("bit") LocalDateTime bit);
}
