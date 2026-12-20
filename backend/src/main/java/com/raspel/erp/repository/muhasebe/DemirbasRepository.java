package com.raspel.erp.repository.muhasebe;

import com.raspel.erp.entity.muhasebe.Demirbas;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DemirbasRepository extends JpaRepository<Demirbas, Long> {

    List<Demirbas> findBySirketIdOrderByAlisTarihiDescIdDesc(Long sirketId);

    Optional<Demirbas> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySirketIdAndDemirbasKoduIgnoreCase(Long sirketId, String demirbasKodu);

    boolean existsBySirketIdAndDemirbasKoduIgnoreCaseAndIdNot(Long sirketId, String demirbasKodu, Long id);

    @Query("SELECT DISTINCT d.sirketId FROM Demirbas d")
    List<Long> findDistinctSirketIds();

    @Query("SELECT d FROM Demirbas d WHERE d.sirketId = :sirketId AND d.durum = 'AKTIF' " +
            "AND d.alisTarihi <= :donemSonu")
    List<Demirbas> aktiflerBySirketIdAndAlisTarihiBefore(@Param("sirketId") Long sirketId,
                                                         @Param("donemSonu") java.time.LocalDate donemSonu);
}
