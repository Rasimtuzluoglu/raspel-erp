package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.BankaHareketi;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BankaHareketiRepository extends JpaRepository<BankaHareketi, Long> {
    List<BankaHareketi> findByBankaIdOrderByTarihDesc(Long bankaId);

    Page<BankaHareketi> findByBankaId(Long bankaId, Pageable pageable);

    Page<BankaHareketi> findByBankaIdAndSirketId(Long bankaId, Long sirketId, Pageable pageable);
    List<BankaHareketi> findByBankaIdAndEslestirildiFalse(Long bankaId);
    long countByBankaId(Long bankaId);
    List<BankaHareketi> findByKaynakFaturaId(Long kaynakFaturaId);
    List<BankaHareketi> findByKaynakTipAndKaynakId(String kaynakTip, Long kaynakId);

    /** Aynı şirkette eşleşmiş (aktif) banka hareketlerinin fatura kimlikleri. */
    List<BankaHareketi> findBySirketIdAndEslestirildiTrueAndEslesenFaturaIdIsNotNull(Long sirketId);

    /** Bir fatura başka bir banka hareketiyle eşleşmiş mi? */
    boolean existsByEslesenFaturaIdAndEslestirildiTrueAndIdNot(Long eslesenFaturaId, Long id);

    /** KPI özeti: şirketin eşleşmemiş (mutabakat bekleyen) hareket sayısı. */
    long countBySirketIdAndEslestirildiFalse(Long sirketId);

    List<BankaHareketi> findBySirketIdAndTarihBetweenOrderByTarihAscIdAsc(Long sirketId, java.time.LocalDate bas, java.time.LocalDate bit);

    @Query("SELECT h FROM BankaHareketi h WHERE h.sirketId = :sirketId " +
           "AND h.tarih BETWEEN :bas AND :bit " +
           "AND (h.kaynak IS NULL OR h.kaynak <> 'EKSTRE') " +
           "ORDER BY h.tarih ASC, h.id ASC")
    List<BankaHareketi> defterHareketleri(@Param("sirketId") Long sirketId,
                                          @Param("bas") java.time.LocalDate bas,
                                          @Param("bit") java.time.LocalDate bit);

    List<BankaHareketi> findByTransferId(Long transferId);

    @Query("SELECT h FROM BankaHareketi h WHERE h.sirketId = :sirketId AND h.eslestirildi = false " +
           "AND h.kaynak = 'EKSTRE' ORDER BY h.tarih DESC, h.id DESC")
    List<BankaHareketi> ekstreEslesmeyenler(@Param("sirketId") Long sirketId);
}
