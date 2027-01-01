package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.SohbetDosya;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Repository
public interface SohbetDosyaRepository extends JpaRepository<SohbetDosya, Long> {

    java.util.Optional<SohbetDosya> findFirstBySirketIdAndDosyaUrlAndMesajIdIsNullOrderByIdDesc(
            Long sirketId, String dosyaUrl);

    java.util.Optional<SohbetDosya> findFirstBySirketIdAndDosyaUrlOrderByIdDesc(
            Long sirketId, String dosyaUrl);

    void deleteByMesajId(Long mesajId);

    void deleteByOdaId(Long odaId);

    List<SohbetDosya> findByMesajId(Long mesajId);

    List<SohbetDosya> findByOdaId(Long odaId);

    List<SohbetDosya> findTop500ByMesajIdIsNullAndOlusturmaTarihiBeforeAndIdGreaterThanOrderByIdAsc(
            Instant tarih, Long id);

    long countByMesajIdIsNullAndOlusturmaTarihiBefore(Instant tarih);

    @Query("""
            SELECT d FROM SohbetDosya d
            WHERE d.sirketId = :sirketId
              AND d.id < :cursorEsik
              AND (
                    (:odaVar = true AND d.odaId = :odaId)
                 OR (:odaVar = false AND :genelOnly = true AND d.odaId IS NULL)
                 OR (:odaVar = false AND :genelOnly = false
                     AND (d.odaId IS NULL OR d.odaId IN :erisimliOdaIdler))
              )
              AND (:turVar = false OR d.tur = :tur)
              AND (:arsivVar = false OR d.arsivli = :arsivDeger)
              AND (:yukleyenVar = false OR d.yukleyenKullaniciId = :yukleyenId)
              AND (:qVar = false OR LOWER(d.dosyaAdi) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(d.dosyaUrl) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:baslangicVar = false OR d.olusturmaTarihi >= :baslangic)
              AND (:bitisVar = false OR d.olusturmaTarihi <= :bitis)
            ORDER BY d.id DESC
            """)
    List<SohbetDosya> ara(@Param("sirketId") Long sirketId,
                          @Param("odaVar") boolean odaVar,
                          @Param("odaId") Long odaId,
                          @Param("genelOnly") boolean genelOnly,
                          @Param("erisimliOdaIdler") Collection<Long> erisimliOdaIdler,
                          @Param("turVar") boolean turVar,
                          @Param("tur") String tur,
                          @Param("arsivVar") boolean arsivVar,
                          @Param("arsivDeger") boolean arsivDeger,
                          @Param("yukleyenVar") boolean yukleyenVar,
                          @Param("yukleyenId") Long yukleyenId,
                          @Param("qVar") boolean qVar,
                          @Param("q") String q,
                          @Param("baslangicVar") boolean baslangicVar,
                          @Param("baslangic") Instant baslangic,
                          @Param("bitisVar") boolean bitisVar,
                          @Param("bitis") Instant bitis,
                          @Param("cursorEsik") Long cursorEsik,
                          Pageable pageable);
}
