package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.SatinalmaSiparisKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SatinalmaSiparisKalemRepository extends JpaRepository<SatinalmaSiparisKalem, Long> {
    List<SatinalmaSiparisKalem> findBySiparisId(Long siparisId);
    List<SatinalmaSiparisKalem> findBySiparisIdIn(java.util.Collection<Long> siparisIdler);
    void deleteBySiparisId(Long siparisId);

    /**
     * Açık (teslim alınmamış/iptal/faturalanmamış) satınalma siparişlerindeki
     * kalan miktarlar; otomatik sipariş önerisinde mükerrer siparişi önler.
     */
    @Query("SELECT k.stokId, COALESCE(SUM(k.miktar - COALESCE(k.teslimAlinanMiktar, 0)), 0) " +
            "FROM SatinalmaSiparisKalem k, SatinalmaSiparis s " +
            "WHERE k.siparisId = s.id AND s.sirketId = :sirketId " +
            "AND s.durum IN ('SIPARIS_VERILDI', 'KISMI_TESLIM_ALINDI') " +
            "AND k.stokId IS NOT NULL GROUP BY k.stokId")
    List<Object[]> acikSiparisMiktarlari(@org.springframework.data.repository.query.Param("sirketId") Long sirketId);
}