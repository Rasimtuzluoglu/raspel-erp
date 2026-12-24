package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.NakitPlanKalemi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface NakitPlanKalemiRepository extends JpaRepository<NakitPlanKalemi, Long> {
    List<NakitPlanKalemi> findBySirketIdOrderByTarihAscIdAsc(Long sirketId);
    List<NakitPlanKalemi> findBySirketIdAndAktifTrueAndTarihBetweenOrderByTarihAsc(Long sirketId, LocalDate bas, LocalDate bit);
    Optional<NakitPlanKalemi> findByIdAndSirketId(Long id, Long sirketId);
}
