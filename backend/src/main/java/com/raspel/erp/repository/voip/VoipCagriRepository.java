package com.raspel.erp.repository.voip;

import com.raspel.erp.entity.voip.VoipCagri;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface VoipCagriRepository extends JpaRepository<VoipCagri, Long>, JpaSpecificationExecutor<VoipCagri> {

    Optional<VoipCagri> findByIdAndSirketId(Long id, Long sirketId);

    Optional<VoipCagri> findFirstBySirketIdAndSaglayiciCagriIdAndYonOrderByIdAsc(
            Long sirketId, String saglayiciCagriId, String yon);

    Optional<VoipCagri> findFirstBySirketIdAndSaglayiciCagriIdOrderByIdDesc(
            Long sirketId, String saglayiciCagriId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndYon(Long sirketId, String yon);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT COUNT(c) FROM VoipCagri c WHERE c.sirketId = :sirketId " +
            "AND (c.durum = 'TAMAMLANDI' OR c.cevaplanmaTarihi IS NOT NULL)")
    long countCevaplanan(@Param("sirketId") Long sirketId);

    @Query("SELECT COALESCE(SUM(c.sureSn), 0) FROM VoipCagri c WHERE c.sirketId = :sirketId")
    Long toplamSureSn(@Param("sirketId") Long sirketId);

    @Query("SELECT AVG(c.sureSn) FROM VoipCagri c WHERE c.sirketId = :sirketId AND c.sureSn > 0")
    Double ortalamaSureSn(@Param("sirketId") Long sirketId);

    @Query("SELECT COUNT(c) FROM VoipCagri c WHERE c.sirketId = :sirketId " +
            "AND c.baslangicTarihi >= :baslangic AND c.baslangicTarihi < :bitis")
    long countBaslangicAraligi(@Param("sirketId") Long sirketId,
                               @Param("baslangic") LocalDateTime baslangic,
                               @Param("bitis") LocalDateTime bitis);

    @Query("SELECT c FROM VoipCagri c WHERE c.sirketId = :sirketId AND c.yon = 'GELEN' " +
            "AND c.bitisTarihi IS NULL AND c.durum IN ('CALIYOR', 'CEVAPLANDI') " +
            "AND c.baslangicTarihi >= :baslangic ORDER BY c.baslangicTarihi ASC, c.id ASC")
    List<VoipCagri> gelenBekleyenler(@Param("sirketId") Long sirketId,
                                     @Param("baslangic") LocalDateTime baslangic);

    @Query("SELECT c.cagriNo FROM VoipCagri c WHERE c.sirketId = :sirketId AND c.cagriNo LIKE CONCAT(:prefix, '%')")
    List<String> findCagriNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
