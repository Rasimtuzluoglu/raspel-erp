package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.AvansMahsup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface AvansMahsupRepository extends JpaRepository<AvansMahsup, Long> {

    List<AvansMahsup> findBySirketIdOrderByTarihDescIdDesc(Long sirketId);

    List<AvansMahsup> findBySirketIdAndCariHesapIdOrderByTarihDescIdDesc(Long sirketId, Long cariHesapId);

    @Query("SELECT COALESCE(SUM(m.tutar), 0) FROM AvansMahsup m " +
            "WHERE m.sirketId = :sirketId AND m.avansHareketId = :avansHareketId")
    BigDecimal toplamTutarByAvans(@Param("sirketId") Long sirketId,
                                  @Param("avansHareketId") Long avansHareketId);

    @Query("SELECT m.avansHareketId, COALESCE(SUM(m.tutar), 0) FROM AvansMahsup m " +
            "WHERE m.sirketId = :sirketId GROUP BY m.avansHareketId")
    List<Object[]> toplamKullanimBySirketId(@Param("sirketId") Long sirketId);
}
