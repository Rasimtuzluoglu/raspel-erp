package com.raspel.erp.repository.bakim;

import com.raspel.erp.entity.bakim.Ekipman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface EkipmanRepository extends JpaRepository<Ekipman, Long>, JpaSpecificationExecutor<Ekipman> {

    Optional<Ekipman> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countBySirketIdAndDurumAndSonrakiBakimTarihiBetween(
            Long sirketId, String durum, LocalDate bas, LocalDate bit);

    @Query("SELECT e.ekipmanKodu FROM Ekipman e WHERE e.sirketId = :sirketId AND e.ekipmanKodu LIKE CONCAT(:prefix, '%')")
    List<String> findEkipmanKoduByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
