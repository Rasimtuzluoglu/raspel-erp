package com.raspel.erp.repository.envanter;

import com.raspel.erp.entity.envanter.StokIliskisi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StokIliskisiRepository extends JpaRepository<StokIliskisi, Long> {
    List<StokIliskisi> findBySirketIdAndKaynakStokIdAndTurAndAktifTrueOrderByOncelikAscIdAsc(
            Long sirketId, Long kaynakStokId, String tur);

    @Query("SELECT i FROM StokIliskisi i WHERE i.sirketId = :sirketId AND i.aktif = true " +
            "AND i.tur = 'ALTERNATIF' AND (i.kaynakStokId = :stokId OR i.hedefStokId = :stokId) " +
            "ORDER BY i.oncelik ASC, i.id ASC")
    List<StokIliskisi> alternatifler(@Param("sirketId") Long sirketId, @Param("stokId") Long stokId);

    List<StokIliskisi> findBySirketIdOrderByKaynakStokIdAscOncelikAscIdAsc(Long sirketId);

    List<StokIliskisi> findBySirketIdAndKaynakStokIdOrSirketIdAndHedefStokIdOrderByOncelikAscIdAsc(
            Long s1, Long kaynak, Long s2, Long hedef);

    boolean existsBySirketIdAndKaynakStokIdAndHedefStokIdAndTur(
            Long sirketId, Long kaynakStokId, Long hedefStokId, String tur);

    java.util.Optional<StokIliskisi> findByIdAndSirketId(Long id, Long sirketId);

    void deleteBySirketIdAndKaynakStokId(Long sirketId, Long kaynakStokId);
}
