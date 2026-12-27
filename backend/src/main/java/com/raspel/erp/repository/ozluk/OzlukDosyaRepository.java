package com.raspel.erp.repository.ozluk;

import com.raspel.erp.entity.ozluk.OzlukDosya;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface OzlukDosyaRepository extends JpaRepository<OzlukDosya, Long> {

    Optional<OzlukDosya> findByIdAndSirketId(Long id, Long sirketId);

    Optional<OzlukDosya> findByPersonelIdAndSirketId(Long personelId, Long sirketId);

    boolean existsByPersonelIdAndSirketId(Long personelId, Long sirketId);

    List<OzlukDosya> findBySirketIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countBySirketIdAndCikisTarihiBetween(Long sirketId, LocalDate baslangic, LocalDate bitis);

    @Query("SELECT d.dosyaNo FROM OzlukDosya d WHERE d.sirketId = :sirketId AND d.dosyaNo LIKE CONCAT(:prefix, '%')")
    List<String> findDosyaNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
