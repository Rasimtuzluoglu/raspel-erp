package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.KasaHareket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface KasaHareketRepository extends JpaRepository<KasaHareket, Long> {
    List<KasaHareket> findByKasaIdOrderByHareketTarihiDesc(Long kasaId);
    long countByKasaId(Long kasaId);
    List<KasaHareket> findByFaturaId(Long faturaId);
    List<KasaHareket> findByKaynakTipAndKaynakId(String kaynakTip, Long kaynakId);

    @Query("SELECT h FROM KasaHareket h WHERE h.kasa.sirketId = :sirketId " +
           "AND h.hareketTarihi BETWEEN :bas AND :bit ORDER BY h.hareketTarihi ASC, h.id ASC")
    List<KasaHareket> findBySirketIdAndTarihBetween(@Param("sirketId") Long sirketId,
                                                     @Param("bas") LocalDate bas,
                                                     @Param("bit") LocalDate bit);

    List<KasaHareket> findByKasaSirketIdOrderByHareketTarihiDesc(Long sirketId);

    // ---------- Kategori registry entegrasyonu ----------

    long countByKategoriId(Long kategoriId);

    /** Kategori başına kasa hareketi sayısı (tek sorgu). */
    @Query("SELECT kh.kategori.id, COUNT(kh) FROM KasaHareket kh " +
           "WHERE kh.kasa.sirketId = :sirketId AND kh.kategori IS NOT NULL GROUP BY kh.kategori.id")
    List<Object[]> kategoriKullanimSayilari(@Param("sirketId") Long sirketId);

    /** Birleştirme: kaynağa bağlı kasa hareketleri hedef kategoriye taşınır. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE KasaHareket kh SET kh.kategori = :hedef WHERE kh.kategori.id = :kaynakId")
    int kategoriBirlestir(@Param("kaynakId") Long kaynakId, @Param("hedef") com.raspel.erp.entity.sistem.Kategori hedef);

    /** KPI özeti: şirketin belirli gün + türdeki kasa hareketleri toplamı. */
    @Query("SELECT COALESCE(SUM(kh.tutar), 0) FROM KasaHareket kh " +
           "WHERE kh.kasa.sirketId = :sirketId AND kh.tur = :tur AND kh.hareketTarihi = :tarih")
    BigDecimal sumBySirketVeTurVeTarih(@Param("sirketId") Long sirketId,
                                       @Param("tur") String tur,
                                       @Param("tarih") LocalDate tarih);

    /** Sube kapsamli gunluk kasa hareket toplami (subeId null ise sirket geneli). */
    @Query("SELECT COALESCE(SUM(kh.tutar), 0) FROM KasaHareket kh " +
           "WHERE kh.kasa.sirketId = :sirketId AND kh.tur = :tur AND kh.hareketTarihi = :tarih " +
           "AND (:subeId IS NULL OR kh.kasa.subeId = :subeId)")
    BigDecimal sumBySirketVeTurVeTarihKapsamli(@Param("sirketId") Long sirketId,
                                               @Param("tur") String tur,
                                               @Param("tarih") LocalDate tarih,
                                               @Param("subeId") Long subeId);

    /** Kasiyer vardiyasi araligindaki kasa hareketleri (olusturma zamanina gore, kapanis dahil). */
    @Query("SELECT kh FROM KasaHareket kh WHERE kh.kasa.id = :kasaId " +
           "AND kh.olusturmaTarihi >= :bas " +
           "AND kh.olusturmaTarihi < :bit " +
           "ORDER BY kh.olusturmaTarihi ASC, kh.id ASC")
    List<KasaHareket> vardiyaHareketleri(@Param("kasaId") Long kasaId,
                                         @Param("bas") java.time.LocalDateTime bas,
                                         @Param("bit") java.time.LocalDateTime bit);

    /** Acik vardiyanin baslangictan itibaren tum kasa hareketleri. */
    @Query("SELECT kh FROM KasaHareket kh WHERE kh.kasa.id = :kasaId " +
           "AND kh.olusturmaTarihi >= :bas " +
           "ORDER BY kh.olusturmaTarihi ASC, kh.id ASC")
    List<KasaHareket> vardiyaHareketleriAcik(@Param("kasaId") Long kasaId,
                                             @Param("bas") java.time.LocalDateTime bas);
}