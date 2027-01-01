package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.FaturaKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FaturaKalemRepository extends JpaRepository<FaturaKalem, Long> {
    List<FaturaKalem> findByFaturaId(Long faturaId);
    List<FaturaKalem> findByFaturaIdIn(java.util.Collection<Long> faturaIdler);

    /** CRM karlilik: cari bazinda COGS ve maliyet kapsami. */
    @Query("SELECT new map(f.cariHesap.id as cariId, " +
            "COALESCE(SUM(COALESCE(k.maliyetTutar, k.birimMaliyet * k.adet)), 0) as maliyet, " +
            "COUNT(k) as kalemSayisi, " +
            "COALESCE(SUM(CASE WHEN k.maliyetTutar IS NULL AND k.birimMaliyet IS NULL THEN 1 ELSE 0 END), 0) as maliyetsizKalem) " +
            "FROM FaturaKalem k JOIN k.fatura f " +
            "WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.cariHesap IS NOT NULL GROUP BY f.cariHesap.id")
    List<java.util.Map<String, Object>> crmMaliyetOzeti(@Param("sirketId") Long sirketId);

    @Query("SELECT new map(f.cariHesap.id as cariId, " +
            "COALESCE(SUM(COALESCE(k.maliyetTutar, k.birimMaliyet * k.adet)), 0) as maliyet, " +
            "COUNT(k) as kalemSayisi, " +
            "COALESCE(SUM(CASE WHEN k.maliyetTutar IS NULL AND k.birimMaliyet IS NULL THEN 1 ELSE 0 END), 0) as maliyetsizKalem) " +
            "FROM FaturaKalem k JOIN k.fatura f " +
            "WHERE f.sirketId = :sirketId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND f.cariHesap IS NOT NULL AND f.tarih BETWEEN :baslangic AND :bitis " +
            "GROUP BY f.cariHesap.id")
    List<java.util.Map<String, Object>> crmMaliyetOzetiBetween(@Param("sirketId") Long sirketId,
                                                               @Param("baslangic") java.time.LocalDate baslangic,
                                                               @Param("bitis") java.time.LocalDate bitis);

    /** Musterinin urun bazinda alis gecmisi (oneri motoru icin). */
    @Query("SELECT new map(k.stokId as stokId, MIN(f.tarih) as ilkTarih, MAX(f.tarih) as sonTarih, " +
            "COUNT(DISTINCT f.id) as faturaSayisi, SUM(k.adet) as toplamAdet) " +
            "FROM FaturaKalem k JOIN k.fatura f " +
            "WHERE f.sirketId = :sirketId AND f.cariHesap.id = :cariId " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND k.stokId IS NOT NULL GROUP BY k.stokId")
    List<java.util.Map<String, Object>> crmMusteriUrunGecmisi(@Param("sirketId") Long sirketId,
                                                              @Param("cariId") Long cariId);

    /** Populer urunler (cold-start onerileri). */
    @Query("SELECT new map(k.stokId as stokId, SUM(k.adet) as adet) " +
            "FROM FaturaKalem k JOIN k.fatura f " +
            "WHERE f.sirketId = :sirketId AND f.tarih >= :baslangic " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND k.stokId IS NOT NULL GROUP BY k.stokId ORDER BY SUM(k.adet) DESC")
    List<java.util.Map<String, Object>> crmPopulerUrunler(@Param("sirketId") Long sirketId,
                                                          @Param("baslangic") java.time.LocalDate baslangic,
                                                          org.springframework.data.domain.Pageable pageable);

    /** Birlikte alinan urunler icin fatura-urun ciftleri. */
    @Query("SELECT DISTINCT new map(f.id as faturaId, k.stokId as stokId) " +
            "FROM FaturaKalem k JOIN k.fatura f " +
            "WHERE f.sirketId = :sirketId AND f.tarih >= :baslangic " +
            "AND f.tur = com.raspel.erp.entity.ticaret.Fatura.FaturaTur.SATIS " +
            "AND f.durum = com.raspel.erp.entity.ticaret.Fatura.FaturaDurum.KESILDI " +
            "AND k.stokId IS NOT NULL")
    List<java.util.Map<String, Object>> crmUrunBirliktelikSatirlari(@Param("sirketId") Long sirketId,
                                                                    @Param("baslangic") java.time.LocalDate baslangic);

    /**
     * Bir cari hesabin son aldigi urunleri, en son alis tarihine gore
     * benzersiz (stokId) olarak dondurur. Sadece SATIS + KESILDI faturalar.
     */
    @Query("SELECT k.stokId AS stokId, MAX(f.tarih) AS sonAlisTarihi, " +
           "MAX(k.birimFiyat) AS sonBirimFiyat, COUNT(k) AS adet " +
           "FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE f.cariHesap.id = :cariId AND f.sirketId = :sirketId " +
           "AND f.tur = :tur AND f.durum = :durum " +
           "AND k.stokId IS NOT NULL " +
           "GROUP BY k.stokId ORDER BY MAX(f.tarih) DESC")
    List<CariSonUrunProjeksiyon> cariSonUrunler(@Param("cariId") Long cariId,
                                                @Param("sirketId") Long sirketId,
                                                @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum);

    /**
     * Bir cari icin her stogun EN SON (tarihe gore) satis fiyati. MAX(birimFiyat)
     * yanlis olur; burada tarihe gore en yeni kalem secilir.
     */
    @Query("SELECT k.stokId AS stokId, k.birimFiyat AS birimFiyat " +
           "FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE f.cariHesap.id = :cariId AND f.sirketId = :sirketId " +
           "AND f.tur = :tur AND f.durum = :durum AND k.stokId IS NOT NULL " +
           "AND f.tarih = (SELECT MAX(f2.tarih) FROM FaturaKalem k2 JOIN k2.fatura f2 " +
           "    WHERE k2.stokId = k.stokId AND f2.cariHesap.id = :cariId AND f2.sirketId = :sirketId " +
           "    AND f2.tur = :tur AND f2.durum = :durum) " +
           "ORDER BY f.tarih DESC, f.id DESC")
    List<CariUrunSonFiyatProjeksiyon> cariSonUrunFiyatlari(@Param("cariId") Long cariId,
                                                           @Param("sirketId") Long sirketId,
                                                           @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                           @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum);

    /**
     * Bir stogun son alis fiyatlarini (ALIS + KESILDI faturalardan) tarihe gore dondurur.
     */
    @Query("SELECT k.birimFiyat AS birimFiyat, f.tarih AS tarih, f.faturaNumarasi AS faturaNumarasi " +
           "FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE k.stokId = :stokId AND f.sirketId = :sirketId " +
           "AND f.tur = :tur AND f.durum = :durum " +
           "ORDER BY f.tarih DESC")
    List<StokFiyatGecmisiProjeksiyon> stokFiyatGecmisi(@Param("stokId") Long stokId,
                                                       @Param("sirketId") Long sirketId,
                                                       @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                       @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum);

    /**
     * Tedarikçi bazlı ürün raporu: hangi tedarikçiden hangi ürün, toplam miktar, son fiyat ve son tarih.
     * Yalnızca ALIS + KESILDI faturalar dikkate alınır.
     */
    @Query("SELECT f.cariHesap.id AS cariHesapId, f.cariHesap.ad AS cariHesapAd, " +
           "k.stokId AS stokId, SUM(k.adet) AS toplamMiktar, " +
           "MAX(k.birimFiyat) AS sonBirimFiyat, MAX(f.tarih) AS sonTarih " +
           "FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "AND k.stokId IS NOT NULL AND f.cariHesap IS NOT NULL " +
           "GROUP BY f.cariHesap.id, f.cariHesap.ad, k.stokId " +
           "ORDER BY f.cariHesap.ad ASC, MAX(f.tarih) DESC")
    List<TedarikciUrunProjeksiyon> tedarikciUrunler(@Param("sirketId") Long sirketId,
                                                    @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                    @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum);

    /**
     * Bir cari hesabın belirli bir ürünü geçmişte aldığı fiyatların listesi
     * (SATIS + KESILDI faturalar, tarihe göre en yeniden eskiye).
     */
    @Query("SELECT k.birimFiyat AS birimFiyat, f.tarih AS tarih, f.faturaNumarasi AS faturaNumarasi, k.adet AS adet " +
           "FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE f.cariHesap.id = :cariId AND k.stokId = :stokId AND f.sirketId = :sirketId " +
           "AND f.tur = :tur AND f.durum = :durum " +
           "ORDER BY f.tarih DESC")
    List<CariUrunFiyatProjeksiyon> cariUrunFiyatGecmisi(@Param("cariId") Long cariId,
                                                        @Param("stokId") Long stokId,
                                                        @Param("sirketId") Long sirketId,
                                                        @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                        @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum);

    /**
     * Pivot tablo için tarih aralığındaki kesilmiş fatura kalemlerini düz satır olarak döndürür.
     */
    @Query("SELECT c.id AS cariHesapId, c.ad AS cariAd, " +
           "k.stokId AS stokId, s.ad AS stokAd, s.kategori AS kategori, " +
           "f.tur AS tur, f.odemeDurumu AS odemeDurumu, f.tarih AS tarih, " +
           "k.tutar AS tutar, k.adet AS adet, f.subeId AS subeId " +
           "FROM FaturaKalem k JOIN k.fatura f LEFT JOIN f.cariHesap c LEFT JOIN Stok s ON s.id = k.stokId " +
           "WHERE f.sirketId = :sirketId AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis")
    List<PivotSatirProjeksiyon> pivotSatirlari(@Param("sirketId") Long sirketId,
                                               @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                                               @Param("baslangic") java.time.LocalDate baslangic,
                                               @Param("bitis") java.time.LocalDate bitis);

    /**
     * Kategori bazlı satış toplamları (SATIS + KESILDI faturalar), tutara göre azalan.
     */
    @Query("SELECT COALESCE(s.kategori, 'Kategorisiz') AS kategori, COALESCE(SUM(k.tutar), 0) AS tutar " +
           "FROM FaturaKalem k JOIN k.fatura f LEFT JOIN Stok s ON s.id = k.stokId " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "GROUP BY COALESCE(s.kategori, 'Kategorisiz') " +
           "ORDER BY COALESCE(SUM(k.tutar), 0) DESC")
    List<Object[]> kategoriSatislari(@Param("sirketId") Long sirketId,
                                     @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                     @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum);

    /** Sectigi donem araliginda kategori bazli satis toplamlari (SATIS + KESILDI). */
    @Query("SELECT COALESCE(s.kategori, 'Kategorisiz') AS kategori, COALESCE(SUM(k.tutar), 0) AS tutar " +
           "FROM FaturaKalem k JOIN k.fatura f LEFT JOIN Stok s ON s.id = k.stokId " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis " +
           "GROUP BY COALESCE(s.kategori, 'Kategorisiz') " +
           "ORDER BY COALESCE(SUM(k.tutar), 0) DESC")
    List<Object[]> kategoriSatislariDonem(@Param("sirketId") Long sirketId,
                                          @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                          @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                                          @Param("baslangic") java.time.LocalDate baslangic,
                                          @Param("bitis") java.time.LocalDate bitis);

    /**
     * Bir stogun tarih aralığındaki kesilmiş (ALIS/SATIS) fatura kalemlerini
     * ürün maliyet-kârlılık analizi için düz satır olarak döndürür.
     */
    @Query("SELECT f.tarih AS faturaTarihi, f.faturaNumarasi AS faturaNumarasi, " +
           "f.cariHesap.id AS cariHesapId, f.cariHesap.ad AS cariHesapAd, " +
           "k.adet AS adet, k.birimFiyat AS birimFiyat, k.iskontoOrani AS iskontoOrani " +
           "FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE k.stokId = :stokId AND f.sirketId = :sirketId " +
           "AND f.tur = :tur AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis " +
           "ORDER BY f.tarih ASC")
    List<FaturaAnalizSatirProjeksiyon> analizSatirlari(@Param("stokId") Long stokId,
                                                       @Param("sirketId") Long sirketId,
                                                       @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                       @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                                                       @Param("baslangic") java.time.LocalDate baslangic,
                                                       @Param("bitis") java.time.LocalDate bitis);

    /**
     * Yonetici kokpiti: en cok ciro yapan urunler (SQL GROUP BY + LIMIT).
     * Fatura kalemlerini tek tek yuklemekten (N+1) kacinir.
     */
    @Query("SELECT k.stokId AS stokId, s.stokKodu AS stokKodu, s.ad AS stokAdi, " +
           "MAX(k.aciklama) AS aciklama, COALESCE(SUM(k.adet), 0) AS satisMiktari, " +
           "COALESCE(SUM(k.tutar), 0) AS toplamCiro " +
           "FROM FaturaKalem k JOIN k.fatura f LEFT JOIN Stok s ON s.id = k.stokId " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis AND k.stokId IS NOT NULL " +
           "GROUP BY k.stokId, s.stokKodu, s.ad " +
           "ORDER BY COALESCE(SUM(k.tutar), 0) DESC, k.stokId ASC")
    List<TopUrunSatisProjeksiyon> topSatilanUrunler(@Param("sirketId") Long sirketId,
                                                    @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                    @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                                                    @Param("baslangic") java.time.LocalDate baslangic,
                                                    @Param("bitis") java.time.LocalDate bitis,
                                                    org.springframework.data.domain.Pageable pageable);

    /**
     * Kâr analizi dönem özeti. Ciro kalem tutarı, maliyet ise kalemin maliyet
     * anlık görüntüsüdür ({@code maliyetTutar}; yoksa {@code birimMaliyet × adet}).
     * Maliyeti olmayan kalemlerin maliyeti 0 kabul edilir (ciroya dahil edilir,
     * SUM null'ları atlar); bu kalemlerin sayısı {@link #maliyetsizKalemSayisi}
     * ile raporlanır ve UI'da uyarı olarak gösterilir.
     */
    @Query("SELECT SUM(k.tutar) AS ciro, " +
           "SUM(COALESCE(k.maliyetTutar, k.birimMaliyet * k.adet)) AS maliyet " +
           "FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis")
    KarAnalizOzetProjeksiyon karAnaliziOzet(@Param("sirketId") Long sirketId,
                                            @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                            @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                                            @Param("baslangic") java.time.LocalDate baslangic,
                                            @Param("bitis") java.time.LocalDate bitis);

    /**
     * Maliyet anlık görüntüsü hiç olmayan (ne {@code maliyetTutar} ne
     * {@code birimMaliyet}) kalem sayısı. Bu kalemler kâr hesabına 0 maliyetle
     * girer; UI'da uyarı olarak gösterilir.
     */
    @Query("SELECT COUNT(k) FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis " +
           "AND k.maliyetTutar IS NULL AND k.birimMaliyet IS NULL")
    long maliyetsizKalemSayisi(@Param("sirketId") Long sirketId,
                               @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                               @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                               @Param("baslangic") java.time.LocalDate baslangic,
                               @Param("bitis") java.time.LocalDate bitis);

    /**
     * Son 30 günün kategori bazlı ciro / maliyet / adet kırılımı (SATIS + KESILDI).
     * Maliyet anlık görüntüsü ({@code maliyetTutar}) yoksa {@code birimMaliyet * adet};
     * ikisi de yoksa 0 kabul edilir.
     */
    @Query("SELECT COALESCE(s.kategori, 'Kategorisiz') AS kategori, COALESCE(SUM(k.tutar), 0) AS ciro, " +
           "COALESCE(SUM(COALESCE(k.maliyetTutar, k.birimMaliyet * k.adet)), 0) AS maliyet, " +
           "COALESCE(SUM(k.adet), 0) AS adet " +
           "FROM FaturaKalem k JOIN k.fatura f LEFT JOIN Stok s ON s.id = k.stokId " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis " +
           "GROUP BY COALESCE(s.kategori, 'Kategorisiz') " +
           "ORDER BY COALESCE(SUM(k.tutar), 0) DESC")
    List<Object[]> kategoriKarliligi(@Param("sirketId") Long sirketId,
                                     @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                     @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                                     @Param("baslangic") java.time.LocalDate baslangic,
                                     @Param("bitis") java.time.LocalDate bitis);

    /**
     * En kârlı ürünler (kâr azalan). Ciro 0 olan gruplar atlanır; LIMIT
     * {@link org.springframework.data.domain.Pageable} ile verilir.
     */
    @Query("SELECT k.stokId AS id, s.ad AS ad, SUM(k.tutar) AS ciro, " +
           "SUM(COALESCE(k.maliyetTutar, k.birimMaliyet * k.adet)) AS maliyet " +
           "FROM FaturaKalem k JOIN k.fatura f LEFT JOIN Stok s ON s.id = k.stokId " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis " +
           "GROUP BY k.stokId, s.ad " +
           "HAVING SUM(k.tutar) <> 0 " +
           "ORDER BY COALESCE(SUM(k.tutar), 0) - COALESCE(SUM(COALESCE(k.maliyetTutar, k.birimMaliyet * k.adet)), 0) DESC, " +
           "SUM(k.tutar) DESC")
    List<KarAnalizSatirProjeksiyon> karAnaliziUrunler(@Param("sirketId") Long sirketId,
                                                      @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                      @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                                                      @Param("baslangic") java.time.LocalDate baslangic,
                                                      @Param("bitis") java.time.LocalDate bitis,
                                                      org.springframework.data.domain.Pageable pageable);

    /**
     * En kârlı cariler (kâr azalan). Cari hesabı olmayan faturalar atlanır;
     * LIMIT {@link org.springframework.data.domain.Pageable} ile verilir.
     */
    @Query("SELECT f.cariHesap.id AS id, f.cariHesap.ad AS ad, SUM(k.tutar) AS ciro, " +
           "SUM(COALESCE(k.maliyetTutar, k.birimMaliyet * k.adet)) AS maliyet " +
           "FROM FaturaKalem k JOIN k.fatura f " +
           "WHERE f.sirketId = :sirketId AND f.tur = :tur AND f.durum = :durum " +
           "AND f.tarih BETWEEN :baslangic AND :bitis AND f.cariHesap IS NOT NULL " +
           "GROUP BY f.cariHesap.id, f.cariHesap.ad " +
           "ORDER BY COALESCE(SUM(k.tutar), 0) - COALESCE(SUM(COALESCE(k.maliyetTutar, k.birimMaliyet * k.adet)), 0) DESC, " +
           "SUM(k.tutar) DESC")
    List<KarAnalizSatirProjeksiyon> karAnaliziCariler(@Param("sirketId") Long sirketId,
                                                      @Param("tur") com.raspel.erp.entity.ticaret.Fatura.FaturaTur tur,
                                                      @Param("durum") com.raspel.erp.entity.ticaret.Fatura.FaturaDurum durum,
                                                      @Param("baslangic") java.time.LocalDate baslangic,
                                                      @Param("bitis") java.time.LocalDate bitis,
                                                      org.springframework.data.domain.Pageable pageable);
}