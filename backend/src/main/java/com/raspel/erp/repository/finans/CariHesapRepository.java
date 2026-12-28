package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.CariHesap;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Cari Hesap Repository
 * CariHesap entity'si için veritabanı işlemlerini yönetir.
 */
@Repository
public interface CariHesapRepository extends JpaRepository<CariHesap, Long> {
    
    /**
     * İsme göre cari hesapları ara (büyük/küçük harf duyarsız)
     */

    @Query("SELECT COALESCE(SUM(c.bakiye), 0) FROM CariHesap c WHERE c.sirketId = :sirketId")
    BigDecimal toplamBakiyeHesaplaBySirketId(@Param("sirketId") Long sirketId);

    @Query("SELECT COALESCE(SUM(c.bakiye), 0) FROM CariHesap c WHERE c.bakiye > 0 AND c.sirketId = :sirketId")
    BigDecimal toplamPozitifBakiyeBySirketId(@Param("sirketId") Long sirketId);

    @Query("SELECT COALESCE(SUM(c.bakiye), 0) FROM CariHesap c WHERE c.bakiye < 0 AND c.sirketId = :sirketId")
    BigDecimal toplamNegatifBakiyeBySirketId(@Param("sirketId") Long sirketId);

    Page<CariHesap> findBySirketId(Long sirketId, Pageable pageable);

    /** Filtre çubuğundaki etiket autocomplete'i için şirket bazlı etiket havuzu. */
    @Query("SELECT DISTINCT c.etiketler FROM CariHesap c WHERE c.sirketId = :sirketId " +
            "AND c.etiketler IS NOT NULL AND c.etiketler <> ''")
    List<String> etiketleriGetir(@Param("sirketId") Long sirketId);

    List<CariHesap> findBySirketIdAndAdContainingIgnoreCase(Long sirketId, String query);

    /**
     * Faz 1.2: Aynı şirkette vergi numarası benzersiz olmalı (mükerrer cari
     * engeli). Boş/null vergi numaraları kapsam dışıdır.
     */
    Optional<CariHesap> findFirstBySirketIdAndVergiNumarasiIgnoreCase(Long sirketId, String vergiNumarasi);

    /**
     * Faz 1.5: Cari arama ucunun sınırsız liste döndürmesini engeller
     * (en fazla {@code limit} kayıt).
     */
    List<CariHesap> findTop50BySirketIdAndAdContainingIgnoreCaseOrderByAdAsc(Long sirketId, String query);

    /**
     * Toplu seçimden gelen dışa aktarma için tenant izolasyonlu id listesi.
     * findAllById kullanmıyoruz: o yol sirketId filtresi içermez ve başka
     * şirketin cari kayıtlarını döndürebilir.
     */
    List<CariHesap> findBySirketIdAndIdIn(Long sirketId, Collection<Long> ids);

    @Query("SELECT COUNT(c) FROM CariHesap c WHERE c.sirketId = :sirketId")
    long countBySirketId(@Param("sirketId") Long sirketId);

    long countBySirketIdAndOlusturmaTarihiBetween(Long sirketId, LocalDateTime baslangic, LocalDateTime bitis);

    List<CariHesap> findBySirketIdOrderByAdAsc(Long sirketId);

    List<CariHesap> findBySirketIdAndAktifTrueOrderByAdAsc(Long sirketId);

    /** En yüksek borçlu 5 cari (bakiye en negatiften başlayarak). */
    List<CariHesap> findTop5BySirketIdAndBakiyeLessThanOrderByBakiyeAsc(Long sirketId, BigDecimal bakiye);

    /** En yüksek alacaklı 5 cari (bakiye en yüksekten başlayarak). */
    List<CariHesap> findTop5BySirketIdAndBakiyeGreaterThanOrderByBakiyeDesc(Long sirketId, BigDecimal bakiye);

    /**
     * Finans kokpiti: bize borçlu ilk 8 cari (negatif bakiye = cari bize
     * borçlu). Tutar mutlak değere çevrilerek gösterilir.
     */
    List<CariHesap> findTop8BySirketIdAndBakiyeLessThanOrderByBakiyeAsc(Long sirketId, BigDecimal bakiye);

    /** Finans kokpiti: bizim borçlu olduğumuz ilk 8 cari (pozitif bakiye). */
    List<CariHesap> findTop8BySirketIdAndBakiyeGreaterThanOrderByBakiyeDesc(Long sirketId, BigDecimal bakiye);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CariHesap c WHERE c.id = :id")
    Optional<CariHesap> findByIdForUpdate(@Param("id") Long id);

    /**
     * Bakiyeyi ATOMIK olarak arttirir/azaltir (okuma-degistirme-yazma yok). Es zamanli
     * tahsilat/satis islemlerinde @Version cakismasi olusmaz.
     *
     * <p><b>flushAutomatically/clearAutomatically:</b> JPQL bulk UPDATE'i
     * Hibernate'in birinci seviye (persistence context) cache'ini GUNCELLEMEZ.
     * Ayni transaction icinde daha once yuklenmis {@code CariHesap} nesnesi
     * eski bakiyesiyle bellekte kalir ve transaction sonunda flush edilirse
     * DUZENLENMEMIS bir bakiye veritabanina yazilir (kayip guncelleme). Bu
     * yuzden degisiklikten once bekleyen SQL yazilir (flush), sonra context
     * temizlenir (clear) ve sonraki okumalar guncel degeri gorur.
     */
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE CariHesap c SET c.bakiye = COALESCE(c.bakiye, 0) + :tutar WHERE c.id = :id")
    int bakiyeArttir(@Param("id") Long id, @Param("tutar") BigDecimal tutar);

    /**
     * Faz 2.1: Kredi limitini aşan cariler (borç = negatif bakiyenin mutlak değeri).
     * Yalnızca tanımlı limiti (>0) olan ve borcu limitini geçen cariler; borcu en
     * yüksek olan başta. Native/DB-bağımsız HQL.
     */
    @Query("SELECT c FROM CariHesap c WHERE c.sirketId = :sirketId " +
            "AND c.krediLimiti IS NOT NULL AND c.krediLimiti > 0 " +
            "AND c.bakiye < 0 AND (c.bakiye * -1) > c.krediLimiti " +
            "ORDER BY c.bakiye ASC")
    List<CariHesap> findKrediLimitiAsanlar(@Param("sirketId") Long sirketId);

    /**
     * Sunucu tarafında aranmış, filtrelenmiş ve sayfalanmış cari listesi.
     *
     * <p>Bakiye işareti kuralı: <b>negatif = cari bize borçlu</b>. Buna göre
     * {@code bakiyeYonu='alacak'} negatif (tahsil edilecek), {@code 'borc'} pozitif
     * (ödenecek) bakiyeleri seçer. Önceden işaretler ters uygulanıyordu:
     * "Alacaklı" filtresi bakiyesi pozitif olan carileri, yani bizim borçlarımızı
     * getiriyordu.
     *
     * <p><b>ESCAPE '\\':</b> {@code AramaTemizleyici.like(...)} joker karakterleri
     * (% ve _) ters çizgiyle kaçışlar. Kaçış dizisinin çalışması için her
     * LIKE ifadesinde ESCAPE bildirimi zorunludur; aksi halde kullanıcı
     * "%" yazarak tüm tabloyu getirebilirdi.
     */
    @Query("SELECT c FROM CariHesap c WHERE c.sirketId = :sirketId " +
            "AND (:q IS NULL OR lower(c.ad) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.vergiNumarasi) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.telefon) LIKE :q ESCAPE '\\') " +
            "AND (:tur IS NULL OR c.tur = :tur OR c.tur = 'Her Ikisi') " +
            "AND (:etiket IS NULL OR lower(c.etiketler) LIKE :etiket ESCAPE '\\') " +
            "AND (:bakiyeYonu IS NULL OR (:bakiyeYonu = 'alacak' AND c.bakiye < 0) OR (:bakiyeYonu = 'borc' AND c.bakiye > 0))")
    Page<CariHesap> filtreli(@Param("sirketId") Long sirketId,
                             @Param("q") String q,
                             @Param("tur") String tur,
                             @Param("etiket") String etiket,
                             @Param("bakiyeYonu") String bakiyeYonu,
                             Pageable pageable);

    /** e-Belge / VoIP cari arama: ad, vergi no, e-posta, telefon uzerinden (en fazla 50 kayit). */
    @Query("SELECT c FROM CariHesap c WHERE c.sirketId = :sirketId " +
            "AND (:q IS NULL OR lower(c.ad) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.vergiNumarasi) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.email) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.telefon) LIKE :q ESCAPE '\\') " +
            "ORDER BY c.ad ASC")
    List<CariHesap> aramaAdaylari(@Param("sirketId") Long sirketId, @Param("q") String q, Pageable pageable);

    /** Tedarik merkezi cari arama: aktif carilerde ad/e-posta/telefon aramasi (en fazla 50 kayit). */
    @Query("SELECT c FROM CariHesap c WHERE c.sirketId = :sirketId AND c.aktif = true " +
            "AND (:q IS NULL OR lower(c.ad) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.email) LIKE :q ESCAPE '\\' " +
            "            OR lower(c.telefon) LIKE :q ESCAPE '\\') " +
            "ORDER BY c.ad ASC")
    List<CariHesap> tedarikciAra(@Param("sirketId") Long sirketId, @Param("q") String q, Pageable pageable);
}
