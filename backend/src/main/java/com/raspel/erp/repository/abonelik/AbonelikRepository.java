package com.raspel.erp.repository.abonelik;

import com.raspel.erp.entity.abonelik.Abonelik;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AbonelikRepository extends JpaRepository<Abonelik, Long>, JpaSpecificationExecutor<Abonelik> {

    Optional<Abonelik> findByIdAndSirketId(Long id, Long sirketId);

    List<Abonelik> findBySirketId(Long sirketId);

    List<Abonelik> findBySirketIdAndDurum(Long sirketId, String durum);

    long countBySirketIdAndPlanId(Long sirketId, Long planId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countBySirketIdAndDurumInAndSonrakiFaturaTarihiBetween(
            Long sirketId, Collection<String> durumlar, LocalDate bas, LocalDate bit);

    List<Abonelik> findBySirketIdAndDurumAndOtomatikYenileTrueAndSonrakiFaturaTarihiLessThanEqual(
            Long sirketId, String durum, LocalDate tarih);

    List<Abonelik> findBySirketIdAndDurumAndOtomatikYenileFalseAndBitisTarihiLessThan(
            Long sirketId, String durum, LocalDate tarih);

    @Query("SELECT a.aboneNo FROM Abonelik a WHERE a.sirketId = :sirketId AND a.aboneNo LIKE CONCAT(:prefix, '%')")
    List<String> findAboneNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);

    @Query("SELECT a FROM Abonelik a WHERE a.sirketId = :sirketId AND a.durum = :durum " +
            "AND a.sonrakiFaturaTarihi IS NOT NULL AND a.sonrakiFaturaTarihi BETWEEN :bas AND :bit")
    List<Abonelik> yaklasanlar(@Param("sirketId") Long sirketId,
                               @Param("durum") String durum,
                               @Param("bas") LocalDate bas,
                               @Param("bit") LocalDate bit);
}
