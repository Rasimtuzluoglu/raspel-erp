package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.Masraf;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface MasrafRepository extends JpaRepository<Masraf, Long> {
    Page<Masraf> findBySirketIdOrderByTarihDesc(Long sirketId, Pageable pageable);
    List<Masraf> findBySirketIdAndTarihBetween(Long sirketId, LocalDate baslangic, LocalDate bitis);

    /** KPI özeti: toplam masraf kayıt sayısı. */
    long countBySirketId(Long sirketId);

    /** KPI özeti: tarih aralığındaki masraf tutarı toplamı. */
    @Query("SELECT COALESCE(SUM(m.tutar), 0) FROM Masraf m " +
            "WHERE m.sirketId = :sirketId AND m.tarih BETWEEN :baslangic AND :bitis")
    BigDecimal sumTutarBySirketIdAndTarihBetween(@Param("sirketId") Long sirketId,
                                                @Param("baslangic") LocalDate baslangic,
                                                @Param("bitis") LocalDate bitis);

    /** KPI özeti: tarih aralığındaki KDV tutarı toplamı. */
    @Query("SELECT COALESCE(SUM(m.kdvTutar), 0) FROM Masraf m " +
            "WHERE m.sirketId = :sirketId AND m.tarih BETWEEN :baslangic AND :bitis")
    BigDecimal sumKdvBySirketIdAndTarihBetween(@Param("sirketId") Long sirketId,
                                               @Param("baslangic") LocalDate baslangic,
                                               @Param("bitis") LocalDate bitis);

    /**
     * Masraf arama/filtreleme: kategori, tarih aralığı ve serbest metin
     * (kategori, açıklama, belge no).
     *
     * <p><b>{@code :q} HAM terim DEĞİL</b>, {@code AramaTemizleyici.like(q)}
     * ile üretilen küçük-harfli/joker-kaçışlı {@code %terim%} DESENİDİR.
     * {@code LOWER(CONCAT('%', :q, '%'))} PostgreSQL'de
     * {@code function lower(bytea) does not exist} hatası veriyordu
     * (parametre tipi çözülemeyip bytea'ya düşüyor); bu yüzden
     * {@code LOWER(sutun) LIKE CAST(:q AS string) ESCAPE '\\'} kullanılır. H2 bu hatayı
     * tolere ettiği için yalnızca servis parametre testleri yakalar.
     */
    @Query("SELECT m FROM Masraf m WHERE m.sirketId = :sirketId " +
            "AND (:kategori IS NULL OR m.kategori = :kategori) " +
            "AND m.tarih >= COALESCE(:baslangic, m.tarih) " +
            "AND m.tarih <= COALESCE(:bitis, m.tarih) " +
            "AND (:q IS NULL OR (LOWER(COALESCE(m.kategori,'')) LIKE CAST(:q AS string) ESCAPE '\\' " +
            "     OR LOWER(COALESCE(m.aciklama,'')) LIKE CAST(:q AS string) ESCAPE '\\' " +
            "     OR LOWER(COALESCE(m.belgeNo,'')) LIKE CAST(:q AS string) ESCAPE '\\')) " +
            "AND (:masrafMerkezi IS NULL OR m.masrafMerkezi = :masrafMerkezi) " +
            "AND (:projeId IS NULL OR m.projeId = :projeId)")
    Page<Masraf> filtrele(
            @Param("sirketId") Long sirketId,
            @Param("kategori") String kategori,
            @Param("baslangic") LocalDate baslangic,
            @Param("bitis") LocalDate bitis,
            @Param("q") String q,
            @Param("masrafMerkezi") String masrafMerkezi,
            @Param("projeId") Long projeId,
            Pageable pageable);

    // ---------- Kategori registry entegrasyonu ----------

    long countByKategoriId(Long kategoriId);

    @Query("SELECT m.kategoriId, COUNT(m) FROM Masraf m "
            + "WHERE m.sirketId = :sirketId AND m.kategoriId IS NOT NULL GROUP BY m.kategoriId")
    List<Object[]> kategoriKullanimSayilari(@Param("sirketId") Long sirketId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Masraf m SET m.kategori = :ad WHERE m.kategoriId = :kategoriId")
    int kategoriAdGuncelle(@Param("kategoriId") Long kategoriId, @Param("ad") String ad);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Masraf m SET m.kategoriId = :hedefId, m.kategori = :hedefAd "
            + "WHERE m.kategoriId = :kaynakId")
    int kategoriBirlestir(@Param("kaynakId") Long kaynakId,
                          @Param("hedefId") Long hedefId,
                          @Param("hedefAd") String hedefAd);
}
