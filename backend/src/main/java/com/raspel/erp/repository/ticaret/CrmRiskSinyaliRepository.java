package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmRiskSinyali;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CrmRiskSinyaliRepository extends JpaRepository<CrmRiskSinyali, Long> {
    List<CrmRiskSinyali> findBySirketIdAndCariHesapIdAndDurumIn(
            Long sirketId, Long cariHesapId, Collection<String> durumlar);

    List<CrmRiskSinyali> findBySirketIdOrderByOlusturmaTarihiDesc(Long sirketId);

    List<CrmRiskSinyali> findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDesc(Long sirketId, Long cariHesapId);

    Optional<CrmRiskSinyali> findByIdAndSirketId(Long id, Long sirketId);

    List<CrmRiskSinyali> findBySirketIdAndDurumInOrderByTespitTarihiDesc(
            Long sirketId, Collection<String> durumlar);
}
