package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.SohbetMesaj;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Repository
public interface SohbetMesajRepository extends JpaRepository<SohbetMesaj, Long> {
    List<SohbetMesaj> findTop50BySirketIdOrderByOlusturmaTarihiDesc(Long sirketId);
    List<SohbetMesaj> findTop100ByOdaIdOrderByOlusturmaTarihiDesc(Long odaId);

    /** Faz 3.3: en yeni N oda mesaji (id azalan). */
    List<SohbetMesaj> findByOdaIdOrderByIdDesc(Long odaId, Pageable pageable);

    /** Faz 3.3: cursor'dan eski N mesaj (id < cursor, id azalan). */
    List<SohbetMesaj> findByOdaIdAndIdLessThanOrderByIdDesc(Long odaId, Long cursor, Pageable pageable);

    long countByOdaIdAndOlusturmaTarihiGreaterThan(Long odaId, Instant tarih);

    // --- Faz 8: genel sohbet (oda_id NULL) cursor sayfalamasi -----------------

    List<SohbetMesaj> findBySirketIdAndOdaIdIsNullOrderByIdDesc(Long sirketId, Pageable pageable);

    List<SohbetMesaj> findBySirketIdAndOdaIdIsNullAndIdLessThanOrderByIdDesc(Long sirketId, Long cursor, Pageable pageable);

    long countBySirketIdAndOdaIdIsNullAndIdGreaterThan(Long sirketId, Long id);

    /** Saklama suresi dolan sohbet mesajlari (retention job). */
    List<SohbetMesaj> findTop500ByOlusturmaTarihiBeforeAndIdGreaterThanOrderByIdAsc(Instant tarih, Long id);

    long countByOlusturmaTarihiBefore(Instant tarih);

    /**
     * Oda silinirken mesajlari da temizler. Onceden oda silinse bile mesajlar
     * `oda_id` ile oksuz kaliyordu (FK yok), zamanla cop veri birikiyordu.
     */
    @Modifying
    @Query("delete from SohbetMesaj m where m.odaId = :odaId")
    int deleteByOdaId(@Param("odaId") Long odaId);

    /**
     * Erisilebilir konusmalarda mesaj arama. `erisimliOdaIdler` bos olamaz;
     * cagiran taraf en az -1 gonderir. `odaId` verilirse yalniz o oda aranir;
     * `genelOnly` yalniz genel sohbeti; ikisi de yoksa genel + erisimli odalar.
     */
    @Query("""
            SELECT m FROM SohbetMesaj m
            WHERE m.sirketId = :sirketId
              AND m.id < :cursorEsik
              AND (
                    (:odaVar = true AND m.odaId = :odaId)
                 OR (:odaVar = false AND :genelOnly = true AND m.odaId IS NULL)
                 OR (:odaVar = false AND :genelOnly = false
                     AND (m.odaId IS NULL OR m.odaId IN :erisimliOdaIdler))
              )
              AND m.mesaj IS NOT NULL
              AND LOWER(m.mesaj) LIKE LOWER(CONCAT('%', :q, '%'))
              AND (:gonderenVar = false OR m.kullaniciId = :gonderenId)
              AND (:turVar = false OR m.tur = :tur)
              AND (:icNotVar = false OR m.icNot = :icNotDeger)
              AND (:baslangicVar = false OR m.olusturmaTarihi >= :baslangic)
              AND (:bitisVar = false OR m.olusturmaTarihi <= :bitis)
            ORDER BY m.id DESC
            """)
    List<SohbetMesaj> ara(@Param("sirketId") Long sirketId,
                          @Param("q") String q,
                          @Param("odaVar") boolean odaVar,
                          @Param("odaId") Long odaId,
                          @Param("genelOnly") boolean genelOnly,
                          @Param("erisimliOdaIdler") Collection<Long> erisimliOdaIdler,
                          @Param("gonderenVar") boolean gonderenVar,
                          @Param("gonderenId") Long gonderenId,
                          @Param("turVar") boolean turVar,
                          @Param("tur") String tur,
                          @Param("icNotVar") boolean icNotVar,
                          @Param("icNotDeger") boolean icNotDeger,
                          @Param("baslangicVar") boolean baslangicVar,
                          @Param("baslangic") Instant baslangic,
                          @Param("bitisVar") boolean bitisVar,
                          @Param("bitis") Instant bitis,
                          @Param("cursorEsik") Long cursorEsik,
                          Pageable pageable);

    @Query("""
            SELECT m FROM SohbetMesaj m
            WHERE m.id IN :ids
              AND m.sirketId = :sirketId
              AND ((:genel = true AND m.odaId IS NULL) OR (:genel = false AND m.odaId = :odaId))
            """)
    List<SohbetMesaj> findByIdInAndScope(@Param("ids") Collection<Long> ids,
                                         @Param("sirketId") Long sirketId,
                                         @Param("genel") boolean genel,
                                         @Param("odaId") Long odaId);
}
