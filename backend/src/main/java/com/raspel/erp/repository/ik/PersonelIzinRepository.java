package com.raspel.erp.repository.ik;

import com.raspel.erp.entity.ik.PersonelIzin;
import com.raspel.erp.entity.ik.Personel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PersonelIzinRepository extends JpaRepository<PersonelIzin, Long> {
    List<PersonelIzin> findByPersonelIdOrderByBaslangicDesc(Long personelId);
    Page<PersonelIzin> findByPersonelIdIn(List<Long> personelIds, Pageable pageable);

    /**
     * İzin arama/filtreleme: durum, personel, tarih aralığı ve serbest metin
     * (personel adı, izin türü, açıklama). Tarih aralığı kesişimine göre çalışır.
     *
     * <p><b>{@code :q} HAM terim DEĞİL</b>, {@code AramaTemizleyici.like(q)}
     * ile üretilen küçük-harfli/joker-kaçışlı {@code %terim%} DESENİDİR.
     * {@code LOWER(CONCAT('%', :q, '%'))} PostgreSQL'de {@code lower(bytea)}
     * hatası verdiği için {@code LIKE CAST(:q AS string) ESCAPE '\\'} kullanılır.
     */
    @Query("SELECT i FROM PersonelIzin i JOIN Personel p ON i.personelId = p.id " +
            "WHERE p.sirketId = :sirketId " +
            "AND (:durum IS NULL OR i.durum = :durum) " +
            "AND (:personelId IS NULL OR i.personelId = :personelId) " +
            "AND i.bitis >= COALESCE(:baslangic, i.bitis) " +
            "AND i.baslangic <= COALESCE(:bitis, i.baslangic) " +
            "AND (:q IS NULL OR (LOWER(CONCAT(COALESCE(p.ad,''), ' ', COALESCE(p.soyad,''))) LIKE CAST(:q AS string) ESCAPE '\\' " +
            "     OR LOWER(i.izinTuru) LIKE CAST(:q AS string) ESCAPE '\\' " +
            "     OR LOWER(COALESCE(i.aciklama,'')) LIKE CAST(:q AS string) ESCAPE '\\'))")
    Page<PersonelIzin> filtrele(
            @Param("sirketId") Long sirketId,
            @Param("durum") String durum,
            @Param("personelId") Long personelId,
            @Param("baslangic") LocalDate baslangic,
            @Param("bitis") LocalDate bitis,
            @Param("q") String q,
            Pageable pageable);

    /**
     * Birleşik onay ekranı: bekleyen izinler (şirket + durum) ve isteğe bağlı
     * arama (personel adı, izin türü, açıklama). {@code q} ham terim değil,
     * {@link com.raspel.erp.util.AramaTemizleyici#like(String)} desenidir.
     */
    @Query("SELECT i FROM PersonelIzin i JOIN Personel p ON i.personelId = p.id " +
            "WHERE p.sirketId = :sirketId AND i.durum = :durum " +
            "AND (:q IS NULL OR (" +
            "     LOWER(CONCAT(COALESCE(p.ad,''), ' ', COALESCE(p.soyad,''))) LIKE CAST(:q AS string) ESCAPE '\\' " +
            "     OR LOWER(i.izinTuru) LIKE CAST(:q AS string) ESCAPE '\\' " +
            "     OR LOWER(COALESCE(i.aciklama,'')) LIKE CAST(:q AS string) ESCAPE '\\'))")
    Page<PersonelIzin> onayBekleyenler(
            @Param("sirketId") Long sirketId,
            @Param("durum") String durum,
            @Param("q") String q,
            Pageable pageable);

    @Query("SELECT COUNT(i) FROM PersonelIzin i JOIN Personel p ON i.personelId = p.id WHERE i.durum = :durum AND p.sirketId = :sirketId")
    long countByDurumAndSirketId(String durum, Long sirketId);

    /** Saha özeti: yalnız oturum kullanıcısının personel kaydına ait bekleyen izinler. */
    long countByPersonelIdAndDurum(Long personelId, String durum);

    @Query("SELECT COUNT(i) FROM PersonelIzin i JOIN Personel p ON i.personelId = p.id WHERE i.durum = 'ONAYLANDI' AND i.baslangic <= :bugun AND i.bitis >= :bugun AND p.sirketId = :sirketId")
    long countBugunIzinliAndSirketId(LocalDate bugun, Long sirketId);

    /**
     * Yillik izin bakiyesi icin gun toplami. {@code haric} verilen kayit (ornegin
     * onaylanacak izin) toplama katilmaz; yoksa -1 gonderilir.
     */
    @Query("SELECT COALESCE(SUM(i.gunSayisi), 0) FROM PersonelIzin i " +
            "WHERE i.personelId = :personelId AND i.durum = :durum AND i.yillik = TRUE " +
            "AND YEAR(i.baslangic) = :yil AND i.id <> :haric")
    long toplamGun(@Param("personelId") Long personelId,
                   @Param("durum") String durum,
                   @Param("yil") Integer yil,
                   @Param("haric") Long haric);
}
